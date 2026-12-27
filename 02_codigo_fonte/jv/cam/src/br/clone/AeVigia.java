package br.clone;

import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.params.MeteringRectangle;

/**
 * Exposicao presa: o medidor da Samsung as vezes fica "procurando" sem mudar nada (medido em 26/12: 1/60 e ISO 8000
 * numa cena escura logo depois de uma clara, ate um toque na tela). Um empurrao no pedido da previa destrava sem
 * mexer no foco. debug.clone.aevigia=0 desliga; debug.clone.aekick=NT forca o empurrao T (N muda para repetir).
 */
public final class AeVigia {
  private static volatile int empurrao;      // tipo em aplicacao no pedido (0 = nenhum)
  private static int[] tela;                 // area inteira de medicao, do proprio resultado
  private static long mudou, lido, ultimo;
  private static long passo = Long.MIN_VALUE;
  private static int tentativas;
  private static String comando = "";
  private static int evVisto, evAntes, cancelas, ultIso;
  private static long ultNs;                        // exposicao do ultimo quadro: o empurrao 8 a repete no manual
  private static boolean conferirEv;
  private static long evPasso;                      // exposicao de antes do ajuste
  private static long evMudou, semPre, nosso, anterior, cancelado;   // nosso = hora do ultimo empurrao PRECAPTURE

  private static final int SEM_EV = Integer.MIN_VALUE;

  private AeVigia() {}

  /** Regra pura: ha quanto tempo o medidor procura sem mudar, e se a velocidade ainda tem para onde ir. */
  public static boolean presa(int estado, boolean automatico, boolean travado, long expNs, boolean video, long paradoMs,
      int tentativas, long desdeUltimoMs) {
    if (estado != 1 || !automatico || travado || tentativas >= 3) return false;
    if (paradoMs < 1500 || desdeUltimoMs < 2000) return false;   // trava de verdade nao sai sozinha: pode esperar
    return expNs < (video ? 30000000L : 60000000L);   // a partir de 30 ms o video ja esta no maximo (1/30)
  }

  static void quadro(CaptureResult r) {
    Integer estado = r.get(CaptureResult.CONTROL_AE_STATE), modo = r.get(CaptureResult.CONTROL_AE_MODE);
    Long ns = r.get(CaptureResult.SENSOR_EXPOSURE_TIME);
    Integer iso = r.get(CaptureResult.SENSOR_SENSITIVITY);
    if (estado == null || ns == null || iso == null) return;
    if (empurrao != 8) { ultNs = ns; ultIso = iso; }
    long agora = android.os.SystemClock.elapsedRealtime();
    MeteringRectangle[] rg = r.get(CaptureResult.CONTROL_AE_REGIONS);
    if (rg != null && rg.length > 0 && rg[0] != null && rg[0].getMeteringWeight() == 0)
      tela = new int[] {rg[0].getX(), rg[0].getY(), rg[0].getWidth(), rg[0].getHeight()};
    if (agora - lido > 400) { lido = agora; teste(); }
    long p = Math.round(6.0 * Math.log((double) ns * iso) / Math.log(2));
    if (p != passo || estado.intValue() != 1) { passo = p; mudou = agora; }
    if (estado.intValue() == 2 || estado.intValue() == 4) tentativas = 0;
    if (Fx.prop("debug.clone.aevigia", 1f) == 0f) return;
    if (agora - anterior > 1000) { semPre = mudou = agora; nosso = 0; cancelas = tentativas = 0; conferirEv = false; evVisto = SEM_EV; }   // sessao nova: nada vem da anterior
    anterior = agora;
    // Enquanto o EV esta mudando (arrasto do seletor) o medidor "procura" de proposito: empurrar nessa hora o deixava
    // preso em PRECAPTURE, com a exposicao congelada no valor antigo (medido em 27/12: voltar de +2 a 0 ficava claro).
    Integer comp = r.get(CaptureResult.CONTROL_AE_EXPOSURE_COMPENSATION);
    if (comp != null && (modo == null || modo.intValue() != 0) && comp.intValue() != evVisto) {   // no manual o quadro informa outro EV
      if (evVisto == SEM_EV) evVisto = comp.intValue();          // primeiro quadro da sessao: nada mudou
      else {
        if (!conferirEv) { evPasso = passo; evAntes = evVisto; }
        evVisto = comp.intValue(); evMudou = agora; conferirEv = true;
      }
    }
    // EV mudou e a exposicao ficou onde estava (na frontal o medidor as vezes se declara assentado no valor antigo):
    // reinicia o medidor uma vez. No manual, com o automatico travado ou com ponto tocado nao mexe.
    if (conferirEv && agora - evMudou > 1500) {
      conferirEv = false;
      Boolean presoPeloDono = r.get(CaptureResult.CONTROL_AE_LOCK);
      if (Math.abs(evVisto - evAntes) >= 3 && p == evPasso && estado.intValue() != 5 && (modo == null || modo.intValue() != 0) && (presoPeloDono == null || !presoPeloDono)
          && !ToqueExpo.tocado(r.get(CaptureResult.CONTROL_AE_REGIONS))) {
        Fx.log("aevigia: EV mudou e a exposicao nao, reinicia o medidor");
        empurra((int) Fx.prop("debug.clone.aetipo", 3f));
        return;
      }
    }
    // Preso em PRECAPTURE por causa do nosso empurrao: cancela. O de uma foto com flash (que nao comecou nele) fica.
    if (estado.intValue() != 5) semPre = agora;
    if (estado.intValue() == 2 || estado.intValue() == 4) cancelas = 0;
    if (estado.intValue() == 5 && agora - semPre > 2500 && nosso > 0 && semPre - nosso < 1500 && agora - cancelado > 2500 && cancelas < 3) {
      cancelas++; cancelado = agora;
      Fx.log("aevigia: presa em precapture, cancela " + cancelas);
      empurra(7);
      return;
    }
    if (agora - evMudou < 2000) { mudou = agora; return; }
    Boolean trava = r.get(CaptureResult.CONTROL_AE_LOCK);
    if (!presa(estado, modo == null || modo.intValue() != 0, trava != null && trava, ns, Caps.appMode != 0,
        agora - mudou, tentativas, agora - ultimo)) return;
    tentativas++;
    Fx.log("aevigia: presa em " + (ns / 1000) + "us iso " + iso + ", empurrao " + tentativas);
    // Tipo 3: a area de medicao muda por 0,3 s (a tela toda, com peso). Foi o unico empurrao que soltou a frontal com o
    // medidor congelado no meio da descida de EV (medido em 27/12: 8, 5, 1, 2, 7 e ate 2 s no manual nao soltaram).
    // A segunda tentativa e o 8 (automatico desligado por 0,3 s com a mesma exposicao).
    empurra((int) Fx.prop("debug.clone.aetipo", tentativas == 2 ? 8f : 3f));
    mudou = agora;
  }

  private static void teste() {
    String c = String.valueOf((int) Fx.prop("debug.clone.aekick", 0f));
    if (c.equals(comando)) return;
    boolean primeiro = comando.length() == 0;
    comando = c;
    if (!primeiro) empurra(Integer.parseInt(c) % 10);
  }

  private static void empurra(int tipo) {
    ultimo = android.os.SystemClock.elapsedRealtime();
    if (tipo == 1) nosso = ultimo;
    empurrao = tipo;
    Fx.log("aevigia: empurrao tipo " + tipo);
    Fx.reenvia(0);
    if (tipo != 4) Fx.reenvia(300);          // o 4 fica; os outros duram 0,3 s e o pedido volta ao normal
  }

  private static boolean previaOuVideo(CaptureRequest.Builder b) {
    Integer uso = b.get(CaptureRequest.CONTROL_CAPTURE_INTENT);
    if (uso != null && (uso == CaptureRequest.CONTROL_CAPTURE_INTENT_STILL_CAPTURE || uso == CaptureRequest.CONTROL_CAPTURE_INTENT_VIDEO_SNAPSHOT)) return false;
    android.util.Range<Integer> fps = b.get(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE);
    return Caps.appMode != 1 || fps == null || fps.getUpper() <= 60;      // sessao de alta velocidade nao aceita manual
  }

  static void solta() { if (empurrao != 4) empurrao = 0; }

  /** Chamado ao montar a previa; o que mudar aqui e desfeito depois do build. */
  static void aplica(CaptureRequest.Builder b, java.util.ArrayList<Object[]> antes) {
    int t = empurrao;
    if (t == 0) return;
    if (t != 4 && android.os.SystemClock.elapsedRealtime() - ultimo > 600) { empurrao = 0; return; }
    if (t == 1) Fx.mset(b, antes, CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER, CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER_START);
    else if (t == 2) Fx.mset(b, antes, CaptureRequest.CONTROL_AE_LOCK, Boolean.TRUE);
    else if (t == 3 && tela != null) Fx.mset(b, antes, CaptureRequest.CONTROL_AE_REGIONS,
        new MeteringRectangle[] {new MeteringRectangle(tela[0], tela[1], tela[2], tela[3], 1)});
    else if (t == 4) Fx.mset(b, antes, CaptureRequest.CONTROL_AE_ANTIBANDING_MODE, CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_60HZ);
    else if (t == 5 && !ToqueExpo.tocado(b.get(CaptureRequest.CONTROL_AE_REGIONS))) {   // com ponto tocado o toque ja destrava
      Integer ev = b.get(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION);
      Fx.mset(b, antes, CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, ev == null ? 1 : ev < 40 ? ev + 1 : ev - 1);
    }
    else if (t == 8 && ultNs > 0 && previaOuVideo(b)) {
      Fx.mset(b, antes, CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
      Fx.mset(b, antes, CaptureRequest.SENSOR_EXPOSURE_TIME, Long.valueOf(ultNs));
      Fx.mset(b, antes, CaptureRequest.SENSOR_SENSITIVITY, Integer.valueOf(ultIso));
      if (Caps.appMode == 1) {                 // sem o automatico a cadencia do video vem daqui
        android.util.Range<Integer> fps = b.get(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE);
        Fx.mset(b, antes, CaptureRequest.SENSOR_FRAME_DURATION, Long.valueOf(Math.max(ultNs, 1000000000L / Math.max(1, fps == null ? 30 : fps.getUpper()))));
      }
    }
    else if (t == 7) Fx.mset(b, antes, CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER, CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER_CANCEL);
    else if (t == 6) Fx.mset(b, antes, CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<Integer>(15, 30));
  }
}
