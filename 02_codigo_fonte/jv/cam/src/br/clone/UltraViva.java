package br.clone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.hardware.HardwareBuffer;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.OutputConfiguration;
import android.hardware.camera2.params.SessionConfiguration;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.Surface;

import java.util.ArrayList;

/**
 * Ultrawide sempre ligada como camada de baixo do Camera UltraFusion (pedido do Ique): um fluxo pequeno da lente fisica
 * "2" na sessao do Foto, desenhado em volta do quadro no zoom out, ao vivo. Desligada por padrao (travou o provedor de camera em 31/12); debug.clone.ultraviva=1 liga
 * desliga. Regra da camera: todo pedido de um builder que cita a lente "2" precisa do alvo do fluxo dela. Se a camera recusar a sessao, volta a sessao do app; apos 3 aberturas seguidas sem
 * quadro, fica desligada.
 * debug.clone.uvmodo=1 (com ultraviva=1): nenhum pedido cita a lente; o fluxo so entra como alvo na previa, com o zoom
 * dele fixo em 600, e a sessao e conferida antes. Se o app ou o provedor de camera morrer com o fluxo ativo, fica
 * desligada ate debug.clone.uvlimpa=1. debug.clone.uvtam=LxA troca o tamanho (vale ao abrir o app).
 */
public final class UltraViva {
  private UltraViva() {}

  private static final String FISICA = "2";
  private static ImageReader leitor;
  private static Handler fio;
  private static volatile Image ultima;
  private static Bitmap quadro;
  private static volatile long quadroEm, contados;
  private static volatile Surface superficie;   // so da sessao que aceitou o fluxo
  private static boolean recusada, avisou;
  private static volatile boolean comFluxo;   // a sessao mais nova leva o fluxo
  private static volatile int zoomDoFluxo = 600;   // abaixo de 1x o fluxo vem recortado junto com a camera

  private static boolean ligada() { return Fx.prop("debug.clone.ultraviva", 1f) != 0f && !recusada; }   // so pede quadros abaixo de uvmax (2,5x)

  private static boolean semChaves() { return Fx.prop("debug.clone.uvmodo", 1f) == 1f; }   // o modo com chaves derrubou o provedor
  private static volatile boolean sessaoSemChaves;   // modo com que a sessao atual foi montada

  private static Boolean desistiu, caiu;

  /** Morreu (app ou provedor) com o fluxo ativo? A marca fica no disco: sobrou na abertura seguinte = desistir. */
  private static boolean caiu(android.content.SharedPreferences p) {
    if (caiu == null) {
      if (Fx.prop("debug.clone.uvlimpa", 0f) == 1f) p.edit().remove("uv_ativa").remove("uv_caiu").commit();
      caiu = p.contains("uv_ativa") || p.contains("uv_caiu");
      if (caiu) {
        p.edit().remove("uv_ativa").putString("uv_caiu", "1").commit();
        Fx.log("ultraviva: desligada, o app ou a camera morreu com o fluxo ativo (debug.clone.uvlimpa=1 religa)");
      }
    }
    return caiu;
  }

  private static void ativa(boolean sim) {
    android.content.SharedPreferences p = Fx.prefs();
    if (p == null || !sim && !p.contains("uv_ativa")) return;
    if (sim) p.edit().putString("uv_ativa", "1").commit(); else p.edit().remove("uv_ativa").commit();
  }

  /** onError / onDisconnected do CameraDevice (CamDeviceImpl). */
  static void erro() {
    android.content.SharedPreferences p = Fx.prefs();
    if (p == null || !p.contains("uv_ativa")) return;
    caiu = true;
    superficie = null;
    p.edit().remove("uv_ativa").putString("uv_caiu", "1").commit();
    Fx.log("ultraviva: erro da camera com o fluxo ativo, desligada (debug.clone.uvlimpa=1 religa)");
  }

  /** onClosed do CameraDevice sem erro antes: fechamento normal. */
  static void fechou() { ativa(false); }
  private static volatile int geracao;   // cada sessao nova invalida a resposta atrasada da anterior
  private static HardwareBuffer doQuadro;
  private static Image daImagem;
  private static final long ESQUECE_MS = 10 * 60 * 1000;
  static int giroTela;   // rotacao da tela em graus (Estilingue informa); o quadro da lente vem deitado

  /** Toda sessao nova, de qualquer modo ou camera: a Surface da anterior deixa de valer. */
  static synchronized void soltar() {
    geracao++;
    comFluxo = false;
    superficie = null;
    quadro = null;
    daImagem = null;
    if (ultima != null) { ultima.close(); ultima = null; }
  }

  /** A sessao do Foto traseiro deve levar a ultrawide? A mesma resposta vale para a sessao e para os pedidos. */
  private static boolean querer() {
    if (!ligada() || Caps.appMode != 0 || Fx.rawZoomMode()) return false;
    android.content.SharedPreferences p = Fx.prefs();
    if (p == null || !Pref.ligado(p, "clone_estilingue", false) && Fx.prop("debug.clone.estilingue", 0f) != 1f) return false;
    if (caiu(p)) return false;
    if (desistiu == null) {
      // a desistencia vence: depois de 10 minutos sem tentar, tenta de novo
      long quando = 0;
      try { quando = Long.parseLong(String.valueOf(p.getAll().get("uv_quando"))); } catch (NumberFormatException e) {}
      if (System.currentTimeMillis() - quando > ESQUECE_MS) marcar(false);
      desistiu = tentativas(p) >= 3;
      if (desistiu) Fx.log("ultraviva: desligada por 10 min, 3 aberturas sem quadro");
    }
    return !desistiu;
  }

  /** Antes de createCaptureSession: junta a saida da ultrawide, so no Foto traseiro sem RAW e com o UltraFusion. */
  public static SessionConfiguration anexar(final CameraDevice dev, final SessionConfiguration sc) {
    superficie = null;
    final boolean sem = semChaves();
    sessaoSemChaves = sem;
    try {
      if (dev == null || sc == null || !"0".equals(dev.getId()) || !querer()) return sc;
      preparar();
      ArrayList<OutputConfiguration> saidas = new ArrayList<OutputConfiguration>(sc.getOutputConfigurations());
      OutputConfiguration nossa = new OutputConfiguration(leitor.getSurface());
      nossa.setPhysicalCameraId(FISICA);
      saidas.add(nossa);
      final CameraCaptureSession.StateCallback app = sc.getStateCallback();
      final int g = geracao;
      SessionConfiguration novo = new SessionConfiguration(sc.getSessionType(), saidas, sc.getExecutor(), new CameraCaptureSession.StateCallback() {
        @Override public void onConfigured(CameraCaptureSession s) {
          if (g == geracao) superficie = leitor.getSurface();
          Fx.log("ultraviva: sessao aceita");
          app.onConfigured(s);
        }
        @Override public void onConfigureFailed(CameraCaptureSession s) {
          recusada = true;
          marcar(false);
          ativa(false);
          // os pedidos ja nasceram com a lente "2": reusar a sessao daria previa preta; reabrir remonta tudo sem ela
          Fx.log("ultraviva: sessao recusada, reabrindo sem a ultrawide");
          if (!Fx.reabrir()) app.onConfigureFailed(s);
        }
        @Override public void onReady(CameraCaptureSession s) { app.onReady(s); }
        @Override public void onActive(CameraCaptureSession s) { app.onActive(s); }
        @Override public void onCaptureQueueEmpty(CameraCaptureSession s) { app.onCaptureQueueEmpty(s); }
        // trocar para video etc. fecha esta sessao depois de soltar(): a marca sai se a nova nao leva o fluxo
        @Override public void onClosed(CameraCaptureSession s) { if (g == geracao || !comFluxo) ativa(false); app.onClosed(s); }
        @Override public void onSurfacePrepared(CameraCaptureSession s, Surface x) { app.onSurfacePrepared(s, x); }
      });
      if (sc.getInputConfiguration() != null) novo.setInputConfiguration(sc.getInputConfiguration());
      if (sc.getSessionParameters() != null) novo.setSessionParameters(sc.getSessionParameters());
      if (sem && !Fx.sessaoAceita(dev, novo)) {   // nenhum pedido cita a lente: a sessao do app segue como esta
        Fx.log("ultraviva: sessao com a ultrawide nao suportada");
        return sc;
      }
      marcar(true);   // limpo no primeiro quadro
      ativa(true);    // limpo no fechamento normal
      comFluxo = true;
      contados = 0;
      Fx.log("ultraviva: pedindo " + saidas.size() + " saidas, uvmodo " + (sem ? 1 : 0) + ", " + leitor.getWidth() + "x" + leitor.getHeight());
      return novo;
    } catch (Throwable t) {
      recusada = true; Fx.log("ultraviva: " + t);
      if (!sem) Fx.reabrir();   // no modo 0 os builders ja citam a "2"
      return sc;
    }
  }

  /** Aberturas seguidas sem chegar quadro. Uma so nao condena: o app pode ter sido fechado no meio. */
  private static int tentativas(android.content.SharedPreferences p) {
    try { return Integer.parseInt(String.valueOf(p.getAll().get("uv_tentativas"))); } catch (NumberFormatException e) { return 0; }
  }

  private static void marcar(boolean tentando) {
    android.content.SharedPreferences p = Fx.prefs();
    if (p != null) p.edit().putString("uv_tentativas", String.valueOf(tentando ? tentativas(p) + 1 : 0))
        .putString("uv_quando", String.valueOf(System.currentTimeMillis())).commit();
  }

  private static void preparar() {
    if (leitor != null) return;
    HandlerThread h = new HandlerThread("ultraviva");
    h.start();
    fio = new Handler(h.getLooper());
    int[] t = EstilingueCalc.tamanho(PropCache.get("debug.clone.uvtam", android.os.SystemClock.uptimeMillis(), Fx.LEITOR));
    leitor = ImageReader.newInstance(t[0], t[1], ImageFormat.PRIVATE, 4, HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE);
    // drenar sempre: um fluxo parado prende a previa inteira
    leitor.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
      public void onImageAvailable(ImageReader r) {
        try {
          Image nova = r.acquireLatestImage();
          if (nova == null) return;
          synchronized (UltraViva.class) {
            if (superficie == null) { nova.close(); return; }   // sobra da sessao anterior: nao e desta camera/modo
            if (ultima != null) ultima.close();
            ultima = nova;
            quadroEm = android.os.SystemClock.uptimeMillis();
          }
          if (contados++ == 0) { marcar(false); Fx.log("ultraviva: primeiro quadro"); }
        } catch (Throwable t) { Fx.log("ultraviva: quadro " + t); }
      }
    }, fio);
  }

  /** Ids fisicos do pedido (createCaptureRequest): com eles a ultrawide aceita um zoom so dela. null = como estava. */
  static java.util.Set<String> ids(Object camDev, java.util.Set<?> orig) {
    // so quando a sessao vai ter o fluxo: citar a lente sem ele faz a camera recusar a previa inteira
    if (semChaves() || !querer() || orig != null && !orig.isEmpty() || !(camDev instanceof com.samsung.android.camera.core2.CamDevice)
        || !"0".equals(((com.samsung.android.camera.core2.CamDevice) camDev).m())) return null;
    return java.util.Collections.singleton(FISICA);
  }

  /**
   * Antes de cada build(): se o builder cita a lente "2", o pedido leva o alvo do fluxo dela, sempre (a camera recusa
   * com "Invalid physical camera id" pedido que cita lente fisica sem fluxo). O zoom dela acompanha o da camera abaixo
   * de 1x (la a principal ja e a propria ultrawide) e fica em 1x acima. Devolve a Surface para tirar depois, ou null.
   */
  static Surface alvo(CaptureRequest.Builder b) {
    if (b == null) return null;
    if (sessaoSemChaves) {   // nenhuma chave fisica; so na previa, nunca na foto
      Surface s = superficie;
      Integer intencao = s == null || Caps.appMode != 0 ? null : b.get(CaptureRequest.CONTROL_CAPTURE_INTENT);
      if (intencao == null || intencao.intValue() != CaptureRequest.CONTROL_CAPTURE_INTENT_PREVIEW) return null;
      Float razao = b.get(CaptureRequest.CONTROL_ZOOM_RATIO);
      if (!EstilingueCalc.uvPede(Fx.zoomAtual(), razao == null ? 0f : razao.floatValue(), (int) (Fx.prop("debug.clone.uvmax", 2.5f) * 1000))) return null;
      zoomDoFluxo = 600;
      b.addTarget(s);
      return s;
    }
    if (!cita(b)) return null;
    Surface s = superficie;
    if (s == null) { if (!avisou) { avisou = true; Fx.log("ultraviva: pedido cita a lente sem fluxo na sessao"); } return null; }
    int app = Fx.zoomAtual();
    zoomDoFluxo = app > 0 && app < 1000 ? app : 600;
    try {
      b.setPhysicalCameraKey(CaptureRequest.CONTROL_ZOOM_RATIO,
          Float.valueOf(EstilingueCalc.zoomUltra(app, Fx.prop("debug.clone.uvbase", 0.6f))), FISICA);
    } catch (Throwable t) { if (!avisou) { avisou = true; Fx.log("ultraviva: sem zoom proprio " + t); } }
    b.addTarget(s);
    return s;
  }

  private static boolean cita(CaptureRequest.Builder b) {
    try { b.getPhysicalCameraKey(CaptureRequest.CONTROL_ZOOM_RATIO, FISICA); return true; }
    catch (IllegalArgumentException semId) { return false; }
  }

  /** O quadro ao vivo (em pe), ou null se parado ha mais de 300 ms. */
  static synchronized Bitmap quadro() {
    return quadro(300);
  }

  static synchronized boolean viva() {
    return superficie != null && ultima != null && android.os.SystemClock.uptimeMillis() - quadroEm < 1000;
  }

  private static synchronized Bitmap quadro(long idade) {
    if (superficie == null || Caps.appMode != 0 || ultima == null || android.os.SystemClock.uptimeMillis() - quadroEm > idade) return null;
    try {
      if (daImagem == ultima && quadro != null) return quadro;   // o voo desenha 13 vezes por quadro
      HardwareBuffer hb = ultima.getHardwareBuffer();
      if (hb == null) return null;
      quadro = Bitmap.wrapHardwareBuffer(hb, null);
      hb.close();
      daImagem = ultima;
      return quadro;
    } catch (Throwable t) { Fx.log("ultraviva: desenho " + t); return null; }
  }

  /** Desenha a ultrawide cobrindo a tela no zoom z (600 = ela inteira), girada de 90 graus. */
  static boolean desenhar(Canvas c, int z, int w, int h, Paint p) {
    return pintar(quadro(), c, z, w, h, p);
  }

  /** Durante o voo: segura o ultimo quadro enquanto a camera troca de lente, em vez de cair numa foto antiga. */
  static boolean segurar(Canvas c, int z, int w, int h, Paint p) {
    return pintar(quadro(4000), c, z, w, h, p);
  }

  private static boolean pintar(Bitmap b, Canvas c, int z, int w, int h, Paint p) {
    if (b == null) return false;
    int giro = (90 - giroTela + 360) % 360;   // em pe 90; com a janela deitada 0 ou 180
    boolean cruzado = giro % 180 != 0;
    float em = Math.max(w / (float) (cruzado ? b.getHeight() : b.getWidth()), h / (float) (cruzado ? b.getWidth() : b.getHeight()))
        * Math.max(1f, z / (float) zoomDoFluxo);
    Matrix m = new Matrix();
    m.postTranslate(-b.getWidth() / 2f, -b.getHeight() / 2f);
    m.postRotate(giro);
    m.postScale(em, em);
    m.postTranslate(w / 2f, h / 2f);
    c.drawBitmap(b, m, p);
    return true;
  }
}
