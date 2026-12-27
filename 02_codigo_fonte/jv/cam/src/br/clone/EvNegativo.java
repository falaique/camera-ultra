package br.clone;

import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.os.SystemClock;
import android.util.Log;
import android.util.Range;

/**
 * EV negativo de verdade na frontal. O automatico da camera comprime o lado negativo (medido em 26/12: pedindo -4 EV o
 * ISO so foi de 320 a 125), entao, a partir de -0,7 EV, a exposicao passa a ser manual, calculada da ultima medida do
 * automatico daquela camera; volta ao automatico a partir de -0,3 EV. Nao acompanha mudanca de luz enquanto manual;
 * se a camera fica mais de 3 s sem entregar quadros (app em segundo plano, outra camera), a medida e jogada fora.
 * Ligado por padrao (medido em 27/12: com -4 EV o brilho caiu de 24 para 6; so pelo automatico ficava em 12).
 * debug.clone.evneg=0 volta a deixar so o automatico.
 */
public final class EvNegativo {
  private EvNegativo() {}

  private static final long PASSO = 8333333L;            // 1/120 s: multiplos dele nao fazem faixas em luz de 60 Hz
  private static final int ISO_MIN = 25, ISO_MAX = 3200, ENTRA = -7, SAI = -4;
  private static final long VALE = 30000;                // ms que uma medida ainda serve para entrar no manual
  private static volatile double base;                   // tempo x ISO que o automatico usaria com EV 0
  private static volatile long tempoMedido, quando;
  private static volatile boolean ativo;
  private static volatile String camMedida = "";
  private static final long PAUSA = 3000;                // ms sem quadros da frontal que invalidam a medida
  private static volatile long ultimoQuadro;
  private static volatile long medindoDesde;             // != 0: medindo com EV 0 antes de voltar ao manual
  private static String visto = "";

  static boolean ativo() { return ativo; }
  /** Modos em que o EV nao passa por aqui. */
  static void solta() { ativo = false; medindoDesde = 0; }
  private static void parou(long agora) { if (ultimoQuadro != 0 && agora - ultimoQuadro > PAUSA) { base = 0; ativo = false; } }
  private static boolean frontal(String id) { return "1".equals(id) || "3".equals(id); }

  /** A cada quadro da frontal: guarda a medida do automatico enquanto o EV ainda nao e manual (de -0,6 a +0,3). */
  static void quadro(CaptureResult r) {
    if (r == null) return;
    String id = r.getCameraId();
    if (!frontal(id)) return;
    long agora = SystemClock.elapsedRealtime();
    parou(agora);
    ultimoQuadro = agora;
    Integer ae = r.get(CaptureResult.CONTROL_AE_MODE), iso = r.get(CaptureResult.SENSOR_SENSITIVITY);
    Integer comp = r.get(CaptureResult.CONTROL_AE_EXPOSURE_COMPENSATION);
    Long t = r.get(CaptureResult.SENSOR_EXPOSURE_TIME);
    int ev = comp == null ? 0 : comp;
    boolean medindo = medindoDesde != 0;
    if (medindo) {   // so serve o quadro que ja saiu com EV 0 e com o automatico assentado
      Integer st = r.get(CaptureResult.CONTROL_AE_STATE);
      boolean assentou = st != null && (st == CaptureResult.CONTROL_AE_STATE_CONVERGED || st == CaptureResult.CONTROL_AE_STATE_FLASH_REQUIRED);
      long ha = agora - medindoDesde;
      if (ev != 0 || !(assentou && ha > 400 || ha > 2000)) return;
    }
    if (ae == null || ae == CaptureRequest.CONTROL_AE_MODE_OFF || t == null || iso == null || ev < ENTRA + 1 || ev > 3) return;
    base = base(t, iso, ev);
    tempoMedido = t;
    camMedida = id;
    quando = SystemClock.elapsedRealtime();
    if (medindo) { medindoDesde = 0; Log.i("CloneFix", "evneg: medida refeita t=" + t + " iso=" + iso); Fx.reenvia(0); }
  }

  public static double base(long tempo, int iso, int ev) { return tempo * (double) iso * Math.pow(2, -ev / 10.0); }

  /** {tempo em ns, ISO} para a medida deslocada de ev/10 EV; so encurta abaixo de 1/120 s com o ISO no piso. */
  public static long[] calcula(double base, int ev, long medido, long tempoMax) {
    double total = base * Math.pow(2, ev / 10.0);
    long teto = Math.min(tempoMax, Math.min(medido, (long) (total / ISO_MIN)));
    long t = teto / PASSO * PASSO;
    if (t == 0) t = Math.max(10000L, teto);
    long iso = Math.max(ISO_MIN, Math.min(ISO_MAX, Math.round(total / t)));
    return new long[] { t, iso };
  }

  /** Por ultimo em Fx.aeEmpurrao: enxerga o EV final do pedido. */
  static void aplica(CaptureRequest.Builder b, java.util.ArrayList<Object[]> prev, boolean livre) {   // livre: sem ISO/tempo manual
    if (Fx.prop("debug.clone.evneg", 1f) == 0f) { ativo = false; return; }
    Integer comp = b.get(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION), flash = b.get(CaptureRequest.FLASH_MODE);
    int ev = comp == null ? 0 : comp;
    Integer modo = b.get(CaptureRequest.CONTROL_AE_MODE);   // modo com flash: deixar como o app pediu
    String cam = Caps.cam;
    long agora = SystemClock.elapsedRealtime();
    parou(agora);
    // Sem medida que sirva e o EV ja negativo (voltou ao app, trocou de camera): o automatico comprime o lado
    // negativo, entao mede com EV 0 por um instante e so depois passa ao manual.
    if (!ativo && ev <= ENTRA && frontal(cam) && livre && (modo == null || modo == CaptureRequest.CONTROL_AE_MODE_ON)
        && (flash == null || flash == CaptureRequest.FLASH_MODE_OFF)
        && (base <= 0 || !cam.equals(camMedida) || agora - quando >= VALE)) {
      if (medindoDesde == 0 || agora - medindoDesde > 5000) medindoDesde = agora;
      Fx.mset(b, prev, CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, Integer.valueOf(0));
      return;
    }
    medindoDesde = 0;
    boolean quer = ev <= (ativo ? SAI : ENTRA) && frontal(cam) && cam.equals(camMedida) && base > 0
        && (modo == null || modo == CaptureRequest.CONTROL_AE_MODE_ON)
        && (ativo || SystemClock.elapsedRealtime() - quando < VALE)
        && (flash == null || flash == CaptureRequest.FLASH_MODE_OFF) && livre;
    if (!quer) { ativo = false; return; }
    Range<Integer> fps = b.get(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE);
    long quadro = 1000000000L / Math.max(1, fps == null ? 30 : fps.getUpper());
    // Na Foto (so nela: nos modos de video o tempo longo derrubaria os quadros por segundo) o manual pode ficar com o tempo que o automatico usava (no escuro, ~1/10 s): preso em 1/30 s o ISO
    // batia no teto e de -0,7 a -2 EV a imagem quase nao mudava. debug.clone.evnegtempo=0 volta.
    long maximo = Caps.appMode == 0 && Fx.prop("debug.clone.evnegtempo", 1f) != 0f ? Math.max(quadro, tempoMedido) : quadro;
    long[] m = calcula(base, ev, tempoMedido, maximo);
    Fx.mset(b, prev, CaptureRequest.CONTROL_AE_MODE, Integer.valueOf(CaptureRequest.CONTROL_AE_MODE_OFF));
    Fx.mset(b, prev, CaptureRequest.SENSOR_EXPOSURE_TIME, Long.valueOf(m[0]));
    Fx.mset(b, prev, CaptureRequest.SENSOR_SENSITIVITY, Integer.valueOf((int) m[1]));
    if (Caps.appMode == 1) Fx.mset(b, prev, CaptureRequest.SENSOR_FRAME_DURATION, Long.valueOf(maximo));
    else if (m[0] > quadro) Fx.mset(b, prev, CaptureRequest.SENSOR_FRAME_DURATION, Long.valueOf(m[0]));
    ativo = true;
    String s = "ev=" + ev + " t=" + m[0] + " iso=" + m[1] + " (auto t=" + tempoMedido + ")";
    if (!s.equals(visto)) { visto = s; Log.i("CloneFix", "evneg: " + s); }
  }
}
