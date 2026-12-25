package br.clone;

import android.graphics.Rect;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.util.Log;

public final class Fx {
  private static String last = "";
  private static void log(String s) {
    if (!s.equals(last)) { last = s; Log.i("CloneFix", s); }
  }

  /** true no modo Video com sessao 8K: o atalho 1.5x fica indisponivel. */
  public static boolean no15() {
    try {
      boolean r = Caps.appMode == 1 && Caps.last8k;
      log("1.5x: modo=" + Caps.appMode + " 8k=" + Caps.last8k + " -> " + (r ? "oculto" : "visivel"));
      return r;
    } catch (Throwable t) {
      log("1.5x: erro " + t);
      return false;
    }
  }

  // ---------- modo Macro (entrada FOOD do menu MAIS) + Focus Enhancer ----------
  public static volatile boolean macro = false;
  public static volatile boolean focusEnhancerActive = false;
  private static volatile float lastFeZoom = 1.0f;
  private static final ThreadLocal<Boolean> busy = new ThreadLocal<Boolean>();
  private static Float minFocus = null;
  private static Rect half = null;

  /** Primeira chamada de vc.j.Z(modo), ao abrir: Simultanea e Pro escondido nao reabrem (br.clone.ModoInicial). */
  private static boolean booted = false;
  public static int boot(int m) {
    if (booted) return m;
    booted = true;
    int n = ModoInicial.de(m, Ocultos.on("pro"));
    if (n != m) log("boot: modo " + m + " salvo -> Foto");
    return n;
  }
  /** Chamado em vc.j.Z(modo): FOOD (13) vira Foto (0) com a flag macro ligada. */
  public static int mode(int m) {
    if (m != 0) { manualIso = 0; manualNs = 0; manualEv = null; manualFocus = -1; manualKelvin = 0; lenteEsquecer(); }
    focusEnhancerActive = false;
    if (m != 0) previewZoom(1.0f);
    if (m == 13) { macro = true; log("macro: ligado (FOOD -> Foto)"); return 0; }
    if (macro) log("macro: desligado (modo " + m + ")");
    macro = false;
    return m;
  }

  // ---------- Aprimoramento de Foco REMOVIDO (23/12/2026) ----------
  // A troca automatica do HAL (adaptiveLensMode=1) congela a camera no clone. debug.clone.fe=1 devolve o recurso.
  /** Gancho em xc.e.b(int): sem faixa de zoom valida, o botao nunca aparece. */
  public static boolean feRemoved() { return prop("debug.clone.fe", 0f) == 0f; }

  /** Chamado em u8.p.c: nunca envia o pedido de troca automatica ao HAL. */
  public static Object feReq(Object self, Object key, Object val) {
    if (val instanceof Float && key instanceof CaptureRequest.Key && ((CaptureRequest.Key<?>) key).getName().equals("samsung.android.scaler.zoomRatio")) manualZoom = (Float) val;
    if (feRemoved() && key instanceof CaptureRequest.Key && val instanceof Integer && (Integer) val != 0
        && ((CaptureRequest.Key<?>) key).getName().equals("samsung.android.control.adaptiveLensMode")) {
      log("fe: removido, pedido " + val + " -> 0");
      return Integer.valueOf(0);
    }
    return val;
  }

  public static void focusEnhancerState(int cond, int state) {
    boolean on = (Caps.appMode == 0 && cond == 1 && state == 1);
    if (on != focusEnhancerActive) {
      focusEnhancerActive = on;
      log("focusEnhancer: cond=" + cond + " state=" + state);
    }
  }

  /** Sensor que o driver esta usando na camera 0 (56 = 1x; 58 = 0,6x; 52 = 3x; 54 = 5x). */
  private static volatile String sensorAtual;
  public static void noteSensor(String id) { sensorAtual = id; }

  /** Noturno fora do sensor 1x: foto comum, porque o processamento noturno nao salva nada nesses sensores. */
  private static boolean noiteSimples() {
    boolean r = noiteForaDo1x();
    if (r) log("noite: sensor " + sensorAtual + " -> foto comum");
    return r;
  }

  /** Sem log: CamCapability.v() tambem usa, para avisar o obturador no inicio da captura. */
  public static boolean noiteForaDo1x() {
    if (noiteExpNs() > 0) return true;   // teste de noturno longo: quadro unico em qualquer camera
    String s = sensorAtual;
    return Caps.appMode == 18 && "0".equals(Caps.cam) && s != null && !"56".equals(s) && !"5".equals(s) && prop("debug.clone.noitesimples", 1f) != 0f;
  }

  /** Modo Noturno / Focus Enhancer: lentes nao-1x (0.6x/3x/5x) com SuperNight (0x50..0x5F) ou Tetra SR (0x124) usam quadro unico para evitar SIGSEGV/SIGABRT no RAW_CAPTURE 4000x3000. */
  public static void nightPatch(Object dsInfo) {
    if (dsInfo == null) return;
    try {
      Class<?> c = dsInfo.getClass();
      int a = c.getField("a").getInt(dsInfo);
      int b = c.getField("b").getInt(dsInfo);
      int mode = b & 0xFFFF;
      int modeA = a & 0xFFFF;
      boolean isNight = (mode >= 0x50 && mode <= 0x5F) || (modeA >= 0x50 && modeA <= 0x5F);
      boolean isTetraSr = (mode == 0x124 || modeA == 0x124);
      if (!isNight && !isTetraSr) return;
      // O quadro unico deixava o Noturno sem salvar nada em 0,6x, 3x e 5x. debug.clone.noiteunico=1 volta.
      if (isNight && !isTetraSr && Caps.appMode == 18 && prop("debug.clone.noiteunico", 0f) == 0f) return;
      Object phys = c.getField("e").get(dsInfo);
      if (phys != null && !"56".equals(phys.toString())) {
        c.getField("a").setInt(dsInfo, 0);
        c.getField("b").setInt(dsInfo, 0);
        c.getField("c").setInt(dsInfo, 0);
        log("noite/macro: lente nao-1x (phys=" + phys + ", mode=0x" + Integer.toHexString(mode) + ") -> quadro unico");
      }
    } catch (Throwable ignored) {}
  }

  public static boolean nightSingle(Object dsInfo) {
    noturnoNaMao(dsInfo);
    // longa: sem o modo noturno no pedido, senao o sensor troca o tempo pelo da tabela dele
    if (noiteExpNs() > 0 && dsInfo != null) {
      try { for (String f : new String[] {"a", "b", "c"}) dsInfo.getClass().getField(f).setInt(dsInfo, 0); }
      catch (Exception e) { log("noite: longo ds " + e); }
    }
    return noiteSimples();
  }

  /** Camera 0: o noturno no tripe (0x51) sai preto e os de recorte no sensor (2x: 0x140, 0x141) falham no driver.
   *  Pede o equivalente na mao (0x50) ou na mao maximo (0x54); 0x57/0x58 sao o mesmo recorte, nao observados.
   *  O modo vai nos bits altos da condicao (b) e baixos do processamento (a). debug.clone.noitemao=0 desliga. */
  public static void noturnoNaMao(Object dsInfo) {
    quadroTeste = 0;   // disparo novo (usado pelo teste debug.clone.noitezerar)
    if (Caps.appMode != 18 || dsInfo == null || prop("debug.clone.noitemao", 1f) == 0f) return;
    try {
      java.lang.reflect.Field fa = dsInfo.getClass().getField("a"), fb = dsInfo.getClass().getField("b");
      int b = fb.getInt(dsInfo), m = b >>> 16;
      int n = (m == 0x51 || m == 0x140 || m == 0x57) ? 0x50 : (m == 0x141 || m == 0x58) ? 0x54 : m;
      // Teste: debug.clone.noiteforca obriga um modo (84 = 0x54, 86 = 0x56) e noitequadros o numero de quadros,
      // para reproduzir com o celular parado o que a cena escura pede.
      boolean noite = m >= 0x50 && m <= 0x5f;
      int forca = (int) prop("debug.clone.noiteforca", 0f), quadros = (int) prop("debug.clone.noitequadros", 0f);
      if (forca > 0 && noite) n = forca;
      int baixo = quadros > 0 && noite ? quadros : b & 0xffff;
      if (n == m && baixo == (b & 0xffff)) return;
      fb.setInt(dsInfo, (n << 16) | baixo);
      int a = fa.getInt(dsInfo);
      if ((a & 0xffff) == m) fa.setInt(dsInfo, (a & 0xffff0000) | n);
      log("noite: modo " + m + " -> " + n);
    } catch (Exception e) { log("noite: modo nao lido " + e); }
  }

  /** Noturno: a escolha Maximo/Automatico fica guardada; sem isto o modo voltava ao automatico a cada entrada. */
  public static void noiteSalvar(Object opcao) {
    try { Raw.app().getSharedPreferences("clone_noite", 0).edit().putBoolean("max", "MAX".equals(String.valueOf(opcao))).apply(); }
    catch (Throwable t) { log("noite: opcao nao salva " + t); }
  }

  public static boolean noiteMaxSalvo() {
    try { return Raw.app().getSharedPreferences("clone_noite", 0).getBoolean("max", false); }
    catch (Throwable t) { return false; }
  }

  // ---- Quadro noturno com metadados zerados: o sensor as vezes entrega o 1o quadro com balanco de branco, nivel de
  //      preto e mapa de sombra em zero; e a referencia da fusao, entao a foto inteira saia preta (24/12, 02:55).
  private static volatile float[] ganhoBom, pretoBom;
  private static volatile android.hardware.camera2.params.LensShadingMap sombraBoa;
  private static volatile boolean quadroZerado;
  private static long noiteVistoEm;
  private static volatile int quadroTeste;

  private static boolean noiteChavesVistas;
  private static String arr(Object a) {
    StringBuilder b = new StringBuilder("[");
    for (int i = 0, n = Math.min(8, java.lang.reflect.Array.getLength(a)); i < n; i++) b.append(i > 0 ? "," : "").append(java.lang.reflect.Array.get(a, i));
    return b.append(']').toString();
  }

  /** Previa do Noturno: guarda balanco de branco e mapa de sombra validos para o caso acima. */
  private static void noiteVisto(android.hardware.camera2.TotalCaptureResult r) {
    long agora = android.os.SystemClock.uptimeMillis();
    if (Caps.appMode != 18 || agora - noiteVistoEm < 500) return;
    noiteVistoEm = agora;
    noiteBotao();
    if (prop("debug.clone.noitelog", 0f) != 0f) {
      Long pe = r.get(android.hardware.camera2.CaptureResult.SENSOR_EXPOSURE_TIME);
      Integer pi = r.get(android.hardware.camera2.CaptureResult.SENSOR_SENSITIVITY);
      Integer ae = r.get(android.hardware.camera2.CaptureResult.CONTROL_AE_MODE);
      log("noite: previa sensor=" + sensorAtual + " t=" + pe + " iso=" + pi + " ae=" + ae);
      if (prop("debug.clone.noitelog", 0f) >= 2f && !noiteChavesVistas) {
        noiteChavesVistas = true;
        for (android.hardware.camera2.CaptureResult.Key<?> k : r.getKeys()) {
          String n = k.getName();
          if (!n.toLowerCase(java.util.Locale.ROOT).matches(".*(lux|bright|bv|aec|light|tripod|motion|shake|stable).*")) continue;
          try { Object v = r.get(k); log("noite: chave " + n + " = " + (v != null && v.getClass().isArray() ? arr(v) : v)); }
          catch (Throwable t) { log("noite: chave " + n + " " + t); }
        }
      }
    }
    try {
      android.hardware.camera2.params.RggbChannelVector g = r.get(android.hardware.camera2.CaptureResult.COLOR_CORRECTION_GAINS);
      if (g != null && g.getGreenEven() > 0f) ganhoBom = new float[] {g.getRed(), g.getGreenEven(), g.getGreenOdd(), g.getBlue()};
    } catch (Throwable ignored) {}
    try {
      android.hardware.camera2.params.LensShadingMap m = r.get(android.hardware.camera2.CaptureResult.STATISTICS_LENS_SHADING_CORRECTION_MAP);
      if (m != null) sombraBoa = m;
    } catch (Throwable ignored) {}
  }

  /** ExtraCaptureInfo: ganhos de cada quadro. Teste: debug.clone.noitezerar=1 zera o 1o quadro de cada disparo, como o
   *  sensor fez; debug.clone.noitesanear=0 deixa zerado. */
  public static void noiteGanhos(float[] g) {
    if (g == null || g.length < 4) return;
    if (Caps.appMode == 18 && quadroTeste++ == 0 && prop("debug.clone.noitezerar", 0f) != 0f) java.util.Arrays.fill(g, 0f);
    quadroZerado = !(g[1] > 0f);
    if (!quadroZerado) { ganhoBom = g.clone(); return; }
    if (prop("debug.clone.noitesanear", 1f) == 0f) return;
    float[] b = ganhoBom != null ? ganhoBom : new float[] {2f, 1f, 1f, 2f};
    System.arraycopy(b, 0, g, 0, 4);
    log("noite: quadro sem balanco de branco, usado o ultimo valido " + java.util.Arrays.toString(b));
  }

  public static float[] noitePreto(float[] p) {
    if (p == null || p.length == 0) return p;
    if (quadroZerado && prop("debug.clone.noitezerar", 0f) != 0f) p = new float[p.length];
    if (p[0] > 0f) { pretoBom = p.clone(); return p; }
    if (!quadroZerado || prop("debug.clone.noitesanear", 1f) == 0f) return p;
    float[] b = pretoBom != null ? pretoBom.clone() : new float[] {256f, 256f, 256f, 256f};   // RAW de 12 bits
    log("noite: quadro sem nivel de preto, usado " + java.util.Arrays.toString(b));
    return b;
  }

  public static Object noiteSombra(Object m) {
    if (quadroZerado && prop("debug.clone.noitezerar", 0f) != 0f) m = null;
    if (m instanceof android.hardware.camera2.params.LensShadingMap) {
      if (!quadroZerado) sombraBoa = (android.hardware.camera2.params.LensShadingMap) m;
      return m;
    }
    if (!quadroZerado || sombraBoa == null || prop("debug.clone.noitesanear", 1f) == 0f) return m;
    log("noite: quadro sem mapa de sombra, usado o ultimo valido");
    return sombraBoa;
  }

  // ---- Nitidez so do Noturno: reforco no brilho (Y) da foto ja fundida, antes de virar JPEG.
  /** SecImageCodecNodeBase.processPictureYuv: so fotos tiradas no modo Noturno (shooting mode 31 no proprio quadro).
   *  debug.clone.noitenitidez = forca (padrao 1,2; 0 desliga; 1,6 ja deixa halo nas bordas). */
  public static void noiteNitidez(Object img) {
    float forca = prop("debug.clone.noitenitidez", 1.2f);
    if (img == null || forca <= 0f) return;
    java.nio.ByteBuffer bb = null;
    try {
      Object info = img.getClass().getMethod("getImageInfo").invoke(img);
      if (!fotoNoturna(info)) return;
      android.util.Size tam = (android.util.Size) info.getClass().getMethod("getSize").invoke(info);
      Object passo = info.getClass().getMethod("getStrideInfo").invoke(info);
      int w = tam.getWidth(), h = tam.getHeight();
      int linha = passo == null ? w : (Integer) passo.getClass().getMethod("getRowStride").invoke(passo);
      bb = (java.nio.ByteBuffer) img.getClass().getMethod("rentByteBuffer").invoke(img);
      if (linha < w || w < 16 || h < 16 || bb.capacity() < (long) linha * h) { log("noite: nitidez pulada " + w + "x" + h + " linha " + linha); return; }
      long t = android.os.SystemClock.uptimeMillis();
      nitidezY(bb, w, h, linha, forca);
      log("noite: nitidez " + forca + " em " + w + "x" + h + " (" + (android.os.SystemClock.uptimeMillis() - t) + " ms)");
    } catch (Throwable t) { log("noite: nitidez " + t); }
    finally {
      if (bb != null) try { img.getClass().getMethod("returnByteBuffer", java.nio.ByteBuffer.class).invoke(img, bb); } catch (Throwable ignored) {}
    }
  }

  /** Quadro de uma foto do modo Noturno? Le o modo de disparo gravado no resultado da propria captura. */
  private static boolean fotoNoturna(Object info) throws Exception {
    Object md = info.getClass().getMethod("getCaptureMetadata").invoke(info);
    if (md == null) return false;
    Class<?> sem = Class.forName("com.samsung.android.camera.core2.local.vendorkey.SemCaptureResult");
    Object chave = sem.getField("J0").get(null);
    Object v = sem.getMethod("b", Class.forName("com.samsung.android.camera.core2.local.vendorkey.CaptureMetadata"),
        android.hardware.camera2.CaptureResult.Key.class).invoke(null, md, chave);
    return v instanceof Integer && ((Integer) v).intValue() == 31;
  }

  /** Mascara de nitidez 5x5 no plano Y, em 4 faixas. Diferencas pequenas (ruido) quase nao sao reforcadas e as
   *  grandes sao limitadas para nao criar halo. */
  private static void nitidezY(final java.nio.ByteBuffer bb, final int w, final int h, final int linha, float forca) throws InterruptedException {
    final byte[] orig = new byte[linha * h];
    java.nio.ByteBuffer d0 = bb.duplicate(); d0.clear(); d0.get(orig);
    final int k = Math.round(forca * 256f);
    final int n = 4;
    Thread[] ts = new Thread[n];
    for (int i = 0; i < n; i++) {
      final int y0 = 2 + (h - 4) * i / n, y1 = 2 + (h - 4) * (i + 1) / n;
      ts[i] = new Thread(new Runnable() { public void run() {
        java.nio.ByteBuffer d = bb.duplicate(); d.clear();
        int[][] s = new int[5][w];
        byte[] saida = new byte[w];
        for (int r = y0 - 2; r < y0 + 2; r++) somaLinha(orig, r * linha, w, s[r % 5]);
        for (int r = y0; r < y1; r++) {
          somaLinha(orig, (r + 2) * linha, w, s[(r + 2) % 5]);
          int[] a = s[(r - 2) % 5], b = s[(r - 1) % 5], c = s[r % 5], e = s[(r + 1) % 5], f = s[(r + 2) % 5];
          int o = r * linha;
          System.arraycopy(orig, o, saida, 0, w);
          for (int x = 2; x < w - 2; x++) {
            int borrado = (a[x] + f[x] + 4 * (b[x] + e[x]) + 6 * c[x] + 128) >> 8;
            int v = orig[o + x] & 0xff, dif = v - borrado, m = dif < 0 ? -dif : dif;
            if (m < 4) dif = dif * m / 4; else if (dif > 24) dif = 24; else if (dif < -24) dif = -24;
            int q = v + ((dif * k) >> 8);
            saida[x] = (byte) (q < 0 ? 0 : q > 255 ? 255 : q);
          }
          d.position(o); d.put(saida, 0, w);
        }
      }});
      ts[i].start();
    }
    for (Thread t : ts) t.join();
  }

  private static void somaLinha(byte[] s, int o, int w, int[] out) {
    for (int x = 2; x < w - 2; x++)
      out[x] = (s[o + x - 2] & 0xff) + (s[o + x + 2] & 0xff) + 4 * ((s[o + x - 1] & 0xff) + (s[o + x + 1] & 0xff)) + 6 * (s[o + x] & 0xff);
  }

  private static volatile float lastPreviewZoom = 1.0f;
  private static java.lang.ref.WeakReference<android.view.View> previewSvRef;
  /** Zoom > 15x no modo Foto: o HAL limita a previa em 15x; escala a SurfaceView proporcionalmente. */
  public static void previewZoom(final float zoom) {
    final float target = (Caps.appMode == 0 && zoom > 15.0f) ? (zoom / 15.0f) : 1.0f;
    if (Math.abs(target - lastPreviewZoom) < 0.005f) return;
    lastPreviewZoom = target;
    simulBlurH.post(new Runnable() { public void run() {
      try {
        android.app.Activity act = (lastCam instanceof android.app.Activity) ? (android.app.Activity) lastCam : null;
        if (act == null) return;
        android.view.View sv = previewSvRef == null ? null : previewSvRef.get();
        if (sv == null || !sv.isAttachedToWindow()) {
          int id = act.getResources().getIdentifier("camera_preview", "id", act.getPackageName());
          sv = id != 0 ? act.findViewById(id) : null;
          if (sv == null) {
            java.util.ArrayList<android.view.View> list = new java.util.ArrayList<android.view.View>();
            svFind(act.getWindow().getDecorView(), list);
            if (!list.isEmpty()) sv = list.get(0);
          }
          if (sv != null) previewSvRef = new java.lang.ref.WeakReference<android.view.View>(sv);
        }
        if (sv == null) return;
        if (target > 1.001f) {
          int w = sv.getWidth(), h = sv.getHeight();
          sv.setScaleX(target);
          sv.setScaleY(target);
          if (w > 0 && h > 0) {
            int cw = Math.max(1, (int) (w / target)), ch = Math.max(1, (int) (h / target));
            sv.setClipBounds(new android.graphics.Rect((w - cw) / 2, (h - ch) / 2, (w + cw) / 2, (h + ch) / 2));
          }
        } else {
          sv.setScaleX(1.0f);
          sv.setScaleY(1.0f);
          sv.setClipBounds(null);
        }
      } catch (Throwable ignored) {}
    }});
  }

  private static void probe() {
    if (minFocus != null && half != null) return;
    try {
      CameraManager cm = (CameraManager) Raw.app().getSystemService("camera");
      CameraCharacteristics lc = cm.getCameraCharacteristics("0");
      Rect a = lc.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
      if (a != null) {
        int w = a.width() / 2, h = a.height() / 2;
        int l = a.left + (a.width() - w) / 2, t = a.top + (a.height() - h) / 2;
        half = new Rect(l, t, l + w, t + h);
      }
      float best = -1f, bestFl = 1e9f;
      for (String id : lc.getPhysicalCameraIds()) {
        CameraCharacteristics pc = cm.getCameraCharacteristics(id);
        float[] fl = pc.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
        Float mf = pc.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
        Log.i("CloneFix", "macro: fisica " + id + " focal=" + (fl != null && fl.length > 0 ? fl[0] : -1) + " minFoco=" + mf);
        if (fl != null && fl.length > 0 && mf != null && fl[0] < bestFl) { bestFl = fl[0]; best = mf; }
      }
      minFocus = best > 0 ? best : 10f;
      Log.i("CloneFix", "macro: foco manual em " + minFocus + " dioptrias, recorte " + half);
    } catch (Throwable t) {
      Log.w("CloneFix", "macro: sonda " + t);
      if (minFocus == null) minFocus = 10f;
    }
  }

  // ---- Timelapse 5x nativo ----
  // No modo Timelapse (HAL 16) a 5x usa recorte da principal (fisica 56); a tele 5x (fisica 54) so existe no HAL de video.
  // Com zoom >= 5x (sem noturno): sessao em HAL video (Caps.halPro -> 3) e a aceleracao vem do
  // MediaRecorder.setCaptureRate (descarta quadros). Abaixo de 5x continua o hyperlapse do HAL.
  private static volatile java.lang.ref.WeakReference<Object> stRef = new java.lang.ref.WeakReference<Object>(null);
  private static volatile boolean tlVid = false, lcReg = false;
  public static void keepSt(Object st) { if (st != null && stRef.get() != st) stRef = new java.lang.ref.WeakReference<Object>(st); }
  private static void regLife() {
    if (lcReg) return;
    try {
      android.app.Application app = (android.app.Application) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
      app.registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() {
        private void k(android.app.Activity a) { if (a.getClass().getName().equals("com.sec.android.app.camera.Camera")) lastCam = a; }
        public void onActivityCreated(android.app.Activity a, android.os.Bundle b) { k(a); }
        public void onActivityStarted(android.app.Activity a) { k(a); }
        public void onActivityResumed(android.app.Activity a) { k(a); }
        public void onActivityPaused(android.app.Activity a) { }
        public void onActivityStopped(android.app.Activity a) { }
        public void onActivitySaveInstanceState(android.app.Activity a, android.os.Bundle b) { }
        public void onActivityDestroyed(android.app.Activity a) { if (lastCam == a) lastCam = null; }
      });
      lcReg = true;
    } catch (Throwable t) { log("timelapse: erro lifecycle " + t); }
  }
  private static int tlGet(Object st, String k, int d) { try { return sget(st, fenum(k)); } catch (Throwable t) { return d; } }
  private static final String TLZ = "ZOOM_VALUE", TLN = "HYPER_LAPSE_NIGHT", TLS = "BACK_HYPERLAPSE_MOTION_SPEED";
  /** 5x nativa: zoom >= 5x e sem noturno/estrelas (velocidade >= 98 ou HYPER_LAPSE_NIGHT precisam do HAL hyperlapse). */
  private static boolean tlWant(int zoom, int night, int speed) { return zoom >= 5000 && night == 0 && speed < 98; }
  private static boolean tlWantSt(Object st, String k, int v) {
    if (st == null) return false;
    int z = TLZ.equals(k) ? v : tlGet(st, TLZ, -1);
    int nt = TLN.equals(k) ? v : tlGet(st, TLN, 0);
    int sp = TLS.equals(k) ? v : tlGet(st, TLS, 10);
    return tlWant(z, nt, sp);
  }
  private static String tlDesc(Object st) { return st == null ? "?" : "zoom=" + tlGet(st, TLZ, -1) + " noturno=" + tlGet(st, TLN, 0) + " vel=" + tlGet(st, TLS, -1); }
  /** Caps.halPro(16), traseira: true = sessao do Timelapse em HAL video (lente 5x nativa). */
  public static boolean tl5() {
    Object st = stRef.get();
    boolean r = tlWantSt(st, null, 0);
    tlVid = r; tlGoing = false;
    log("timelapse: sessao " + tlDesc(st) + " -> " + (r ? "HAL video, lente 5x nativa" : "HAL hyperlapse"));
    return r;
  }
  // tlGoing: reabertura para a 5x nativa ja pedida (o gravador e preparado antes de tl5 rodar)
  private static volatile boolean recBusy = false, tlPending = false, tlGoing = false;
  /** a9/k.c (RecordingManager.changeRecordingState): durante a gravacao nao reabre a sessao; aplica ao parar. */
  public static void recState(Object e) {
    try {
      String n = String.valueOf(e);
      boolean busy = !(n.equals("IDLE") || n.equals("PREPARING") || n.equals("PREPARED"));
      boolean was = recBusy;
      recBusy = busy;
      if (was && !busy && tlPending) {
        tlPending = false;
        log("timelapse: gravacao parou (" + n + ") -> aplicando troca adiada");
        tlReopen(false, 400);
      }
    } catch (Throwable t) { }
  }
  /** vc/j.V (via blockRes), antes de gravar o valor: se a troca muda o caminho (5x nativa x hyperlapse), reabre a sessao.
   *  Na 5x nativa, mudar a velocidade tambem reabre: o gravador ja foi preparado com a velocidade antiga. */
  private static void tlCheck(Object st, String n, int v) {
    if (Caps.lastMode != 16 || !"0".equals(Caps.cam)) return;
    boolean want = tlWantSt(st, n, v);
    boolean spd = TLS.equals(n) && want && tlVid && tlGet(st, TLS, -1) != v;
    if (want == tlVid && !spd) return;
    if (recBusy) { tlPending = true; log("timelapse: " + n + "=" + v + " durante a gravacao -> troca adiada ate parar"); return; }
    log("timelapse: " + n + "=" + v + " -> reabrindo sessao (" + (spd ? "nova velocidade na 5x nativa" : tlVid ? "volta ao hyperlapse" : "lente 5x nativa") + ")");
    tlReopen(spd, 350);
  }
  private static void tlReopen(final boolean spd, long ms) {
    final Object cam = lastCam;
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
      Object s2 = stRef.get();
      if (s2 == null || Caps.lastMode != 16 || !"0".equals(Caps.cam)) return;
      if (recBusy) { tlPending = true; return; }
      boolean w2 = tlWantSt(s2, null, 0);
      if (w2 == tlVid && !(spd && w2)) return;
      Object c = lastCam != null ? lastCam : cam;
      if (c == null) { log("timelapse: sem activity para reabrir"); return; }
      tlGoing = w2;
      if (!smoothReopen(c)) { lastCam = c; reopenLater(0); }
    } }, ms);
  }  /** MakerBase.createRequestBuilder: o builder fica em cache com samsung shootingMode da 1a sessao.
   *  No Timelapse (maker em modo 16) acerta o valor para a sessao atual: 3 (HAL video, 5x nativa) ou 16. */
  private static java.lang.reflect.Method msMode;
  private static volatile java.lang.ref.WeakReference<Object> tlMaker = new java.lang.ref.WeakReference<Object>(null);
  /** Acerta shootingMode em todos os builders em cache do maker (previa/foto/gravacao): se ficarem diferentes
   *  do parametro de sessao, o cameraserver reconfigura a sessao no meio da gravacao ("Erro na camera"). */
  private static void tlMaps(int want) {
    Object mk = tlMaker.get();
    if (mk == null) { log("timelapse: maker desconhecido"); return; }
    try {
      Class<?> sc = Class.forName("com.samsung.android.camera.core2.local.vendorkey.SemCaptureRequest");
      CaptureRequest.Key<?> k = (CaptureRequest.Key<?>) sc.getField("j0").get(null);
      java.lang.reflect.Method d = sc.getMethod("d", android.hardware.camera2.CaptureRequest.Builder.class, java.util.Set.class, CaptureRequest.Key.class, Object.class);
      int n = 0;
      for (String f : new String[] { "mPreviewRequestBuilderMap", "mPictureRequestBuilderMap", "mRecordRequestBuilderMap" }) {
        Object mo = dfield(mk, f);
        if (!(mo instanceof java.util.Map)) continue;
        java.util.Map<?, ?> m = (java.util.Map<?, ?>) mo;
        synchronized (m) {
          for (java.util.Map.Entry<?, ?> e : m.entrySet()) {
            if (!(e.getValue() instanceof android.hardware.camera2.CaptureRequest.Builder)) continue;
            android.hardware.camera2.CaptureRequest.Builder b = (android.hardware.camera2.CaptureRequest.Builder) e.getValue();
            Object cur = b.get(k);
            if (cur instanceof Integer && ((Integer) cur).intValue() == want) continue;
            Object ph = (e.getKey() instanceof android.util.Pair) ? ((android.util.Pair<?, ?>) e.getKey()).second : null;
            d.invoke(null, b, ph, k, Integer.valueOf(want));
            n++;
          }
        }
      }
      log("timelapse: builders do maker -> shootingMode " + want + " (" + n + " trocados)");
    } catch (Throwable t) { log("timelapse: erro builders " + t); }
  }
  public static void tlBuilder(Object maker, Object b, Object phys) {
    try {
      if (Caps.lastMode != 16 || !"0".equals(Caps.cam) || b == null) return;
      if (msMode == null) msMode = maker.getClass().getMethod("getMakerShootingMode");
      if (((Integer) msMode.invoke(maker)).intValue() != 16) return;
      tlMaker = new java.lang.ref.WeakReference<Object>(maker);
      Class<?> sc = Class.forName("com.samsung.android.camera.core2.local.vendorkey.SemCaptureRequest");
      CaptureRequest.Key<?> k = (CaptureRequest.Key<?>) sc.getField("j0").get(null);
      int want = tlVid ? 3 : 16;
      Object cur = ((android.hardware.camera2.CaptureRequest.Builder) b).get(k);
      if (cur instanceof Integer && ((Integer) cur).intValue() == want) return;
      sc.getMethod("d", android.hardware.camera2.CaptureRequest.Builder.class, java.util.Set.class, CaptureRequest.Key.class, Object.class).invoke(null, b, phys, k, Integer.valueOf(want));
      log("timelapse: builder " + k.getName() + " " + cur + " -> " + want);
    } catch (Throwable t) { log("timelapse: erro builder " + t); }
  }
  /** CamDeviceImpl (d0, antes de setSessionParameters): parametros de sessao do Timelapse com shootingMode 3 ou 16. */
  @SuppressWarnings("unchecked")
  public static void tlSess(android.hardware.camera2.CaptureRequest.Builder b) {
    try {
      if (Caps.lastMode != 16 || !"0".equals(Caps.cam) || b == null) return;
      Class<?> sc = Class.forName("com.samsung.android.camera.core2.local.vendorkey.SemCaptureRequest");
      CaptureRequest.Key<Integer> k = (CaptureRequest.Key<Integer>) sc.getField("j0").get(null);
      Integer cur = b.get(k);
      if (cur == null || (cur.intValue() != 16 && cur.intValue() != 3)) return;
      int want = tlVid ? 3 : 16;
      tlMaps(want);
      if (cur.intValue() == want) return;
      b.set(k, Integer.valueOf(want));
      log("timelapse: sessao " + k.getName() + " " + cur + " -> " + want);
    } catch (Throwable t) { log("timelapse: erro sessao " + t); }
  }
  /** d9/s.g(): depois de setVideoFrameRate/setCaptureRate. No Timelapse em HAL video aplica a aceleracao. */
  public static void tlRate(android.media.MediaRecorder mr, Object rec) {
    try {
      if (Caps.lastMode != 16 || !"0".equals(Caps.cam)) return;
      Object st0 = stRef.get();
      // o gravador e preparado antes da sessao (halPro/tl5): decide pelo ajuste atual, nao por tlVid
      if (!tlWantSt(st0, null, 0) || !(tlVid || tlGoing)) { log("timelapse: gravador sem captureRate (" + tlDesc(st0) + " sessao5x=" + tlVid + " indo=" + tlGoing + ")"); return; }
      int fps = 30;
      try { Object p = dfield(rec, "l"); int g = ((Integer) dfield(p, "g")).intValue(); if (g > 0) fps = g; } catch (Throwable t) { }
      Object st = stRef.get();
      int sp = st == null ? 10 : tlGet(st, "BACK_HYPERLAPSE_MOTION_SPEED", 10);
      int x;
      switch (sp) { case 11: x = 5; break; case 12: x = 10; break; case 13: x = 15; break; case 14: x = 30; break; case 15: x = 60; break; default: x = 15; }
      double rate = (double) fps / x;
      mr.setCaptureRate(rate);
      log("timelapse: lente 5x nativa, velocidade " + sp + " -> " + x + "x (captura " + rate + " qps, video " + fps + " qps)");
    } catch (Throwable t) { log("timelapse: erro captureRate " + t); }
  }
  static float prop(String k, float d) { try { Class<?> sp = Class.forName("android.os.SystemProperties"); String s = (String) sp.getMethod("get", String.class, String.class).invoke(null, k, ""); return s.isEmpty() ? d : Float.parseFloat(s); } catch (Throwable t) { return d; } }
  private static void put(Object self, Object key, Object val) {
    try {
      java.lang.reflect.Method m = self.getClass().getMethod("c", CaptureRequest.Key.class, Object.class);
      m.invoke(self, key, val);
    } catch (Throwable t) { log("macro: set " + t); }
  }

  private static volatile boolean frontWbManual = false;
  private static volatile int frontWbKelvin = 4500;
  private static final ThreadLocal<Boolean> wbBusy = new ThreadLocal<Boolean>();

  // A frontal ignora o Kelvin da Samsung: o manual vai por ganhos E matriz. Sem a matriz o aparelho usava a
  // identidade (cor crua do sensor), que puxa para verde/magenta. Ganhos: ultimo automatico levado ao Kelvin pedido.
  private static final java.util.concurrent.ConcurrentHashMap<String, Object[]> wbAutomatico =
      new java.util.concurrent.ConcurrentHashMap<String, Object[]>();   // camera -> {R, B, Kelvin, matriz}
  private static final java.util.concurrent.ConcurrentHashMap<String, double[][]> wbSensor =
      new java.util.concurrent.ConcurrentHashMap<String, double[][]>();

  private static boolean frontal(String cam) { return "1".equals(cam) || "3".equals(cam); }

  private static double[] nove(android.hardware.camera2.params.ColorSpaceTransform t) {
    double[] r = new double[9];
    for (int l = 0; l < 3; l++) for (int c = 0; c < 3; c++) r[3 * l + c] = t.getElement(c, l).doubleValue();
    return r;
  }

  /** {matriz 1, matriz 2, calibracao, forward 1, forward 2, {Kelvin das duas luzes}} do sensor. */
  private static double[][] sensorCor(String cam) throws Exception {
    double[][] s = wbSensor.get(cam);
    if (s != null) return s;
    android.hardware.camera2.CameraCharacteristics c = ((android.hardware.camera2.CameraManager)
        Raw.app().getSystemService(android.content.Context.CAMERA_SERVICE)).getCameraCharacteristics(cam);
    s = new double[][] {
        nove(c.get(android.hardware.camera2.CameraCharacteristics.SENSOR_COLOR_TRANSFORM1)),
        nove(c.get(android.hardware.camera2.CameraCharacteristics.SENSOR_COLOR_TRANSFORM2)),
        nove(c.get(android.hardware.camera2.CameraCharacteristics.SENSOR_CALIBRATION_TRANSFORM1)),
        nove(c.get(android.hardware.camera2.CameraCharacteristics.SENSOR_FORWARD_MATRIX1)),
        nove(c.get(android.hardware.camera2.CameraCharacteristics.SENSOR_FORWARD_MATRIX2)),
        { WbCalc.iluminanteK(c.get(android.hardware.camera2.CameraCharacteristics.SENSOR_REFERENCE_ILLUMINANT1)),
          WbCalc.iluminanteK(c.get(android.hardware.camera2.CameraCharacteristics.SENSOR_REFERENCE_ILLUMINANT2)) } };
    wbSensor.put(cam, s);
    return s;
  }

  /** {ganhos, matriz} do WB manual da frontal a k K. */
  private static Object[] wbFrontal(int k) {
    float r = 1.65f * (k / 4500f), b = 1.85f * (4500f / k);              // reserva, se o sensor nao informar nada
    android.hardware.camera2.params.ColorSpaceTransform matriz = null;
    try {
      double[][] s = sensorCor(Caps.cam);
      Object[] a = wbAutomatico.get(Caps.cam);
      if (a != null) {
        float[] g = WbCalc.ajustar((Float) a[0], (Float) a[1], (Integer) a[2], k, s[0], s[5][0], s[1], s[5][1], s[2]);
        r = g[0]; b = g[1];
        matriz = (android.hardware.camera2.params.ColorSpaceTransform) a[3];
      } else {                                                            // nenhum quadro automatico visto nesta camera
        double[] g = WbCalc.ganhos(k, s[0], s[5][0], s[1], s[5][1], s[2]);
        r = (float) g[0]; b = (float) g[1];
        double[] m = WbCalc.matriz(k, s[3], s[5][0], s[4], s[5][1]);
        int[] e = new int[18];
        for (int i = 0; i < 9; i++) { e[2 * i] = (int) Math.round(m[i] * 10000); e[2 * i + 1] = 10000; }
        matriz = new android.hardware.camera2.params.ColorSpaceTransform(e);
      }
    } catch (Throwable t) { log("wb: front sensor " + t); }
    r = Math.max(1f, Math.min(4f, r)); b = Math.max(1f, Math.min(4f, b));
    log("wb: front kelvin=" + k + " -> gains R=" + r + " B=" + b + (matriz == null ? " sem matriz" : ""));
    return new Object[] { new android.hardware.camera2.params.RggbChannelVector(r, 1.0f, 1.0f, b), matriz };
  }

  public static Object wbReq(Object self, Object key, Object val) {
    if (Caps.appMode != 0 || !frontal(Caps.cam) || !(key instanceof CaptureRequest.Key)
        || Boolean.TRUE.equals(wbBusy.get()) || prop("debug.clone.frontwb", 1f) == 0f) return val;
    String n = ((CaptureRequest.Key<?>) key).getName();
    try {
      wbBusy.set(Boolean.TRUE);
      if (n.equals("samsung.android.control.colorTemperature") && val instanceof Integer) {
        int k = ((Integer) val).intValue();
        if (k >= 1500 && k <= 12000) {
          frontWbManual = true;
          frontWbKelvin = k;
          Object[] w = wbFrontal(k);
          put(self, CaptureRequest.CONTROL_AWB_MODE, Integer.valueOf(0));
          put(self, CaptureRequest.COLOR_CORRECTION_MODE, Integer.valueOf(0));
          put(self, CaptureRequest.COLOR_CORRECTION_GAINS, w[0]);
          if (w[1] != null) put(self, CaptureRequest.COLOR_CORRECTION_TRANSFORM, w[1]);
        }
      } else if (n.equals("android.control.awbMode") && val instanceof Integer) {
        int m = ((Integer) val).intValue();
        if (m == 1) {
          frontWbManual = false;
          put(self, CaptureRequest.COLOR_CORRECTION_MODE, Integer.valueOf(1));
          log("wb: front auto");
        } else if (m == 101 || m == 0) {
          frontWbManual = true;
          return Integer.valueOf(0);
        }
      } else if (frontWbManual && n.equals("android.colorCorrection.mode")) {
        return Integer.valueOf(0);
      }
    } catch (Throwable t) {
      log("wb: front erro " + t);
    } finally {
      wbBusy.set(Boolean.FALSE);
    }
    return val;
  }

  /** Chamado em Caps.req (u8.p.c): no modo macro forca UW, recorte 2x e foco manual. */
  public static Object macroReq(Object self, Object key, Object val) {
    if (!macro && key instanceof CaptureRequest.Key) { String k = ((CaptureRequest.Key<?>) key).getName().toLowerCase(); if (k.contains("lens") || k.contains("zoom") || k.contains("crop") || k.contains("awb") || k.contains("color")) Log.i("CloneFix", "dbg: " + ((CaptureRequest.Key<?>) key).getName() + " = " + (val instanceof float[] ? java.util.Arrays.toString((float[]) val) : String.valueOf(val))); }
    if (!macro || !(key instanceof CaptureRequest.Key) || Boolean.TRUE.equals(busy.get())) return val;
    String n = ((CaptureRequest.Key<?>) key).getName();
    try {
      busy.set(Boolean.TRUE);
      probe();
      if (n.toLowerCase().contains("zoom") || n.toLowerCase().contains("crop") || n.toLowerCase().contains("physical")) Log.i("CloneFix", "macro: chave " + n + " = " + (val instanceof float[] ? java.util.Arrays.toString((float[]) val) : String.valueOf(val)));
      if (n.equals("android.control.afMode")) {
        put(self, CaptureRequest.LENS_FOCUS_DISTANCE, minFocus);
        put(self, CaptureRequest.CONTROL_ZOOM_RATIO, Float.valueOf(0.6f));
        if (half != null) put(self, CaptureRequest.SCALER_CROP_REGION, half);
        log("macro: AF desligado, foco " + minFocus);
        return Integer.valueOf(0);
      }
      if (n.equals("android.control.zoomRatio")) {
        if (half != null) put(self, CaptureRequest.SCALER_CROP_REGION, half);
        log("macro: zoomRatio " + val + " -> 0.6 + recorte 2x");
        return Float.valueOf(0.6f);
      }
      if (n.equals("samsung.android.scaler.zoomRatio")) {
        float z = prop("debug.clone.zr", 0.6f);
        int alm = (int) prop("debug.clone.alm", -1f);
        if (alm >= 0) put(self, new CaptureRequest.Key<Integer>("samsung.android.control.adaptiveLensMode", Integer.class), Integer.valueOf(alm));
        log("macro: samsung zoom " + val + " -> " + z + " alm=" + alm);
        return (val instanceof float[]) ? (Object) new float[] { z } : (Object) Float.valueOf(z);
      }
      if (n.equals("android.scaler.cropRegion") && half != null) {
        float z = prop("debug.clone.zr", 0.6f); if (z < 1f) z = 1f; int cw = (int) (4080 / z), ch = (int) (3060 / z);
        Rect r = new Rect((4080 - cw) / 2, (3060 - ch) / 2, (4080 + cw) / 2, (3060 + ch) / 2);
        log("macro: recorte " + r);
        return r;
      }
    } catch (Throwable t) {
      log("macro: erro " + t);
    } finally { busy.set(Boolean.FALSE); }
    return val;
  }

  private static final java.util.Set<String> VID = new java.util.HashSet<>(java.util.Arrays.asList(
      "7680X4320_24FPS",
      "3840X2160_24FPS", "3840X2160_120FPS",
      "1920X1080_24FPS", "1920X1080_120FPS", "1920X1080_240FPS",
      "3840X2880", "1920X1440"));

  /** 4:3 (Open Gate): a lista de tamanhos do modo Video (te/c0.k0) so aceita ids presentes em te/f0.i; registra o 4:3. */
  @SuppressWarnings({"rawtypes", "unchecked"})
  private static void ogReg(String id) {
    try {
      Class<?> a2c = Class.forName("l9.a2");
      Object a2 = Enum.valueOf((Class) a2c, "RESOLUTION_" + id);
      java.lang.reflect.Field fi = Class.forName("te.f0").getDeclaredField("i"); fi.setAccessible(true);
      java.util.HashMap hm = (java.util.HashMap) fi.get(null);
      Object k = a2c.getMethod("e").invoke(a2);
      if (!hm.containsKey(k)) { hm.put(k, Integer.valueOf(0)); log("opengate: " + a2 + " liberado na lista de video"); }
    } catch (Throwable t) { log("opengate: erro registro " + id + " " + t); }
  }

  private static boolean sqDone = false;
  /** 1:1 menor: o HAL tem saida 1088x1088 (nao existe 1080x1080). O app nao tem mapa de recursos para ela;
   *  usa o do 1440x1440 (te/f0.a) e libera o id na lista de video. Rotulo "1080p" em lbl(). Chave debug.clone.sq1088 (padrao 1). */
  @SuppressWarnings({"rawtypes", "unchecked"})
  private static void sq1088() {
    if (sqDone) return; sqDone = true;
    try {
      if (prop("debug.clone.sq1088", 1f) == 0f) { log("1:1: 1088x1088 desligado (debug.clone.sq1088=0)"); return; }
      Class<?> a2c = Class.forName("l9.a2"), lc = Class.forName("e5.l"), ec = Class.forName("te.e0");
      java.lang.reflect.Field fa = Class.forName("te.f0").getDeclaredField("a"); fa.setAccessible(true);
      java.util.Map em = (java.util.Map) fa.get(null);
      Object k = Enum.valueOf((Class) a2c, "RESOLUTION_1088X1088");
      if (!em.containsKey(k)) {
        Object v = ec.getDeclaredConstructor(lc, lc).newInstance(
            Enum.valueOf((Class) lc, "BACK_CAMCORDER_RESOLUTION_FEATURE_MAP_1440X1440"),
            Enum.valueOf((Class) lc, "FRONT_CAMCORDER_RESOLUTION_FEATURE_MAP_1440X1440"));
        em.put(k, v);
      }
      ogReg("1088X1088");
      log("1:1: RESOLUTION_1088X1088 liberado (mapa do 1440x1440), rotulo 1080p");
    } catch (Throwable t) { log("1:1: erro 1088 " + t); }
  }

  /** VideoMakerBase.checkAvailableDeviceConfiguration: o gravador so aceita tamanhos da lista de video do HAL;
   *  1088x1088 existe como saida do HAL mas nao nessa lista. true = aceitar. */
  public static boolean vsizeOk(android.util.Size s) {
    try {
      if (s != null && s.getWidth() == 1088 && s.getHeight() == 1088 && prop("debug.clone.sq1088", 1f) != 0f) {
        log("1:1: gravador 1088x1088 aceito (fora da lista de video do HAL)");
        return true;
      }
    } catch (Throwable t) { }
    return false;
  }

  // ---- Panorama na frontal ----
  // 1) vmap: o mapa do SHOOTING_MODE_PANORAMA ganha front="PANORAMA" (camera-feature.xml so tem back).
  // 2) te/f1.<clinit> (apos montar te/f1.c): panoFront copia a lista frontal do modo Foto para o Panorama.
  // 3) rd/q.o1: panoLens forca o tipo de lente do Panorama para 1x (0) na frontal.
  // Chave debug.clone.frontpano=0 desliga tudo.
  private static java.util.Map panoSrc = null, panoOut = null;
  private static boolean panoOn() { return prop("debug.clone.frontpano", 1f) != 0f; }
  @SuppressWarnings({"rawtypes", "unchecked"})
  private static java.util.Map panoMap(java.util.Map m) {
    if (m == null || !panoOn()) return m;
    Object f = m.get("front");
    if (f != null && !"".equals(f)) return m;
    if (panoSrc != m || panoOut == null) {
      java.util.HashMap r = new java.util.HashMap(m);
      r.put("front", "PANORAMA");
      panoSrc = m; panoOut = r;
      log("panorama: mapa do modo com front=PANORAMA (" + r + ")");
    }
    return panoOut;
  }
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static void panoFront(java.util.HashMap c, Object photoKey, Object panoKey) {
    try {
      if (!panoOn() || c == null || photoKey == null || panoKey == null) return;
      if (c.containsKey(panoKey)) { Log.i("CloneFix", "panorama: te/f1.c ja tem " + panoKey + " = " + c.get(panoKey)); return; }
      Object src = c.get(photoKey);
      if (!(src instanceof android.util.SparseArray)) { Log.w("CloneFix", "panorama: modo Foto (" + photoKey + ") sem lista frontal; chaves=" + c.keySet()); return; }
      android.util.SparseArray cp = ((android.util.SparseArray) src).clone();
      c.put(panoKey, cp);
      Log.i("CloneFix", "panorama: lista frontal do Foto(" + photoKey + ") copiada para Panorama(" + panoKey + ") = " + cp);
    } catch (Throwable t) { Log.w("CloneFix", "panorama: erro panoFront " + t); }
  }
  public static int panoLens(int t, Object camId) {
    try {
      boolean fr = camId != null && String.valueOf(camId).contains("FRONT");
      log("panorama: previa camId=" + camId + " tipoLente=" + t + (fr && t != 0 && panoOn() ? " -> 0 (1x, frontal)" : ""));
      if (fr && panoOn()) return 0;
    } catch (Throwable x) { }
    return t;
  }
  /** oe/t.i(): no Panorama frontal, nao monta a barra de lentes traseiras (evita crash no ZoomLensListView). */
  public static boolean panoIsFront(Object presenter) {
    try {
      if (!panoOn() || presenter == null) return false;
      Object st = dfield(presenter, "d");
      if (st == null) return false;
      int facing = ((Integer) st.getClass().getMethod("f").invoke(st)).intValue();
      if (facing == 1) { log("panorama: barra de lentes traseiras oculta na frontal"); return true; }
    } catch (Throwable x) { log("panorama: erro panoIsFront " + x); }
    return false;
  }
  /** v8/q: a previa pequena do Panorama gira o bitmap em 90 graus (sensor traseiro).
   *  Na frontal (sensor 270 + espelhamento), inverter verticalmente (scaleY=-1) deixa em pe e espelhado igual a previa.
   *  Chave debug.clone.panomode: 1=scaleY -1 (padrao), 2=rotacao +180 (sem espelho), 0=desligado. */
  public static void panoMatrix(Object rdO, android.graphics.Matrix m) {
    try {
      if (!panoOn() || rdO == null || m == null) return;
      Object pres = dfield(rdO, "d");
      if (pres == null) return;
      Object st = dfield(pres, "d");
      if (st == null) return;
      int facing = ((Integer) st.getClass().getMethod("f").invoke(st)).intValue();
      if (facing != 1) return;
      int mode = (int) prop("debug.clone.panomode", 1f);
      if (mode == 1) m.postScale(1f, -1f);
      else if (mode == 2) m.postRotate(180f);
      log("panorama: matriz previa frontal ajustada (modo=" + mode + ")");
    } catch (Throwable x) { log("panorama: erro panoMatrix " + x); }
  }

  /** Libera fps extras no modo Video: forca value=true e supported-mode com "video". */
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static java.util.Map vmap(Enum e, java.util.Map m) {
    try {
      if (e == null) return m;
      String n = e.name();
      if (n.equals("SHOOTING_MODE_PANORAMA")) return panoMap(m);
      String p = "BACK_CAMCORDER_RESOLUTION_FEATURE_MAP_";
      if (n.startsWith("FRONT_CAMCORDER_RESOLUTION_FEATURE_MAP_")) { p = "FRONT_CAMCORDER_RESOLUTION_FEATURE_MAP_"; }
      if (!n.startsWith(p)) return m;
      String id = n.substring(p.length());
      if (id.equals("1440X1440")) sq1088();
      if (!VID.contains(id)) return m;
      if (p.startsWith("FRONT") && !(id.equals("1920X1080_120FPS") || id.equals("1920X1080_24FPS") || id.equals("3840X2160_24FPS") || id.equals("1920X1440") || id.equals("3840X2880"))) return m;
      java.util.LinkedHashMap r = new java.util.LinkedHashMap();
      if (m != null) r.putAll(m);
      else {
        r.put("hdr", "true"); r.put("snapshot-support", "true"); r.put("external-storage-support", "true");
      }
      r.put("value", "true");
      if (p.startsWith("BACK") && HfrCalc.zoomTodasLentes(id) && prop("debug.clone.zoom120", 1f) != 0f) r.put("seamless-zoom-support", "true");
      Object o = r.get("supported-mode");
      String sm = o == null ? "" : o.toString();
      if (!(("," + sm + ",").contains(",video,"))) r.put("supported-mode", sm.isEmpty() ? "video" : "video," + sm);
      if (id.equals("3840X2880") || id.equals("1920X1440")) ogReg(id);
      log("fps: " + id + " -> " + r.get("supported-mode"));
      return r;
    } catch (Throwable t) {
      log("fps: erro " + t);
      return m;
    }
  }

  private static long vbrMod = -1;
  private static int vbrVal = 0;

  /** Bitrate de video: se flags.txt tiver "vbr=<Mbps>", substitui o valor do app. */
  public static int vbr(int orig) {
    try {
      String pk = "br.clone.camer2";
      try { android.content.Context cx = Raw.app(); if (cx != null) pk = cx.getPackageName(); } catch (Throwable t) { }
      java.io.File f = new java.io.File("/storage/emulated/0/Android/data/" + pk + "/files/flags.txt");
      long m = f.exists() ? f.lastModified() : 0;
      if (m != vbrMod) {
        vbrMod = m; vbrVal = 0;
        if (m != 0) {
          java.io.BufferedReader br = new java.io.BufferedReader(new java.io.FileReader(f));
          String ln;
          while ((ln = br.readLine()) != null) {
            ln = ln.replace("\ufeff", "").trim();
            if (ln.startsWith("vbr=")) { vbrVal = (int) (Double.parseDouble(ln.substring(4).trim()) * 1000000.0); }
          }
          br.close();
        }
      }
      if (vbrVal > 0) { log("vbr: " + orig + " -> " + vbrVal); return vbrVal; }
    } catch (Throwable t) { log("vbr: erro " + t); }
    return orig;
  }

  /** Bitrate de reserva para resolucoes/fps novos que o app nao conhece (b==0). */
  public static long vfb(Enum e, long b) {
    try {
      if (b != 0 || e == null) return b;
      String n = e.name();
      java.util.regex.Matcher m = java.util.regex.Pattern.compile("RESOLUTION_(\\d+)X(\\d+)(?:_(\\d+)FPS)?").matcher(n);
      if (!m.matches()) return b;
      long w = Long.parseLong(m.group(1)), h = Long.parseLong(m.group(2));
      long fps = m.group(3) == null ? 30 : Long.parseLong(m.group(3));
      long r = (long) (w * h * fps * 0.12);
      if (w == 1088 && h == 1088) r = (long) (prop("debug.clone.sqmbps", 12f) * 1000000f); // 1:1 "1080p"
      if (r < 4000000L) r = 4000000L;
      log("vfb: " + n + " -> " + r); StackTraceElement[] st = new Throwable().getStackTrace(); StringBuilder sb = new StringBuilder(); for (int k = 1; k < st.length && k < 9; k++) sb.append(st[k].getClassName()).append(".").append(st[k].getMethodName()).append(":").append(st[k].getLineNumber()).append(" "); log("vfb-pilha: " + sb);
      return r;
    } catch (Throwable t) { log("vfb: erro " + t); }
    return b;
  }

  /** Rotulo do tamanho de video para resolucoes criadas pelo clone (null = usar o original). */
  public static String lbl(Enum e) {
    try {
      if (e == null) return null;
      String n = e.name();
      if (n.startsWith("RESOLUTION_1280X720")) return "720p";
      if (n.startsWith("RESOLUTION_720X480")) return "480p";
      if (n.startsWith("RESOLUTION_2560X1440")) return "1440p";
      if (n.equals("RESOLUTION_1920X1440")) return "1080p";
      if (n.equals("RESOLUTION_1440X1440")) return "1440p";
      if (n.equals("RESOLUTION_1088X1088")) return "1080p";
      if (n.equals("RESOLUTION_2336X1080")) return "1080p";
    } catch (Throwable t) { }
    return null;
  }

  private static long rsvT0 = 0;

  /** Recuperacao: nos primeiros 8 s do processo, ids de resolucao do clone (2001-2007) salvos viram 1080p. */
  public static int rsv(int id) {
    try {
      if (id == 2006) return 13; long now = System.currentTimeMillis();
      if (rsvT0 == 0) rsvT0 = now;
      if (id >= 2001 && id <= 2007 && now - rsvT0 < 8000) { log("rsv: " + id + " -> 13"); return 13; }
    } catch (Throwable t) { }
    return id;
  }

  /** Icone do botao de tamanho de video para ids sem comando proprio (mais proximo por fps). */
  public static String cmd(int id) {
    String r = "BACK_CAMCORDER_RESOLUTION_FHD_30";
    try {
      if (id == 117 || id == 2002) r = "BACK_CAMCORDER_RESOLUTION_FHD_60";
      else if (id == 2001) r = "BACK_CAMCORDER_RESOLUTION_FHD_24";
      else if (id >= 2003 && id <= 2005) r = "BACK_CAMCORDER_RESOLUTION_FHD_120";
      else if (id == 2007) r = "BACK_CAMCORDER_RESOLUTION_FHD_120";
      else if (id == 2006) r = "BACK_CAMCORDER_RESOLUTION_HD_30";
      else if (id == 202) r = "BACK_CAMCORDER_RESOLUTION_UHD_30";
    } catch (Throwable t) { }
    return r;
  }

  // ---- Proporcao (16:9 / 4:3 Open Gate / 1:1 / Full) no painel "Tamanho do video" (traseira e frontal) ----
  // A linha PAL (25/50 qps) do painel fica vazia neste aparelho; ela vira a linha "Proporcao".
  // Cada item e um l8/v tipo 2 com uma resolucao daquela proporcao. Ao tocar:
  //  16:9 <-> 4:3 (proporcao do app = larga): troca a resolucao direto (mesma largura/fps quando existir);
  //  1:1 e Full: executa o comando do app <LADO>_CAMCORDER_RATIO_SQUARE/FULL (o mesmo do botao de baixo, que foi tirado);
  //  saindo de 1:1/Full: executa <LADO>_CAMCORDER_RATIO_WIDE e, se o alvo for 4:3, troca a resolucao depois.
  private static final String[] RATIOS = { "RATIO_16x9", "RATIO_4x3", "RATIO_1x1", "RATIO_19DOT5x9" };
  private static String rName(Object a2) {
    try { return String.valueOf(a2.getClass().getMethod("c").invoke(a2)); } catch (Throwable t) { return ""; }
  }
  private static int[] rDim(Object a2) {
    java.util.regex.Matcher m = java.util.regex.Pattern.compile("RESOLUTION_(\\d+)X(\\d+)(?:_(\\d+)FPS)?").matcher(String.valueOf(a2));
    if (!m.find()) return new int[] { 0, 0, 30 };
    return new int[] { Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), m.group(3) == null ? 30 : Integer.parseInt(m.group(3)) };
  }
  /** "BACK" / "FRONT" para o painel de video; null para outros (pro, super estavel...). */
  private static String rSide(Object key) {
    if (!(key instanceof Enum)) return null;
    String n = ((Enum) key).name();
    if (n.equals("BACK_CAMCORDER_RESOLUTION")) return "BACK";
    if (n.equals("FRONT_CAMCORDER_RESOLUTION")) return "FRONT";
    return null;
  }
  /** Texto do item da linha Proporcao (l8/v tipo 2). */
  public static String ratioLabel(Object a2) {
    String n = rName(a2);
    if (n.equals("RATIO_16x9")) return "16:9";
    if (n.equals("RATIO_4x3")) return "4:3";
    if (n.equals("RATIO_1x1")) return "1:1";
    if (n.equals("RATIO_19DOT5x9")) return "Full";
    if (n.equals("RATIO_21x9")) return "21:9";
    return n.replace("RATIO_", "").replace("DOT", ".").replace('x', ':');
  }
  /** Chamado em ha/h0.n() no lugar do adaptador da linha PAL: devolve o adaptador da linha Proporcao (ou o original). */
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static Object ratioRow(Object h0, Object pal) {
    try {
      Object key = dfield(h0, "g");
      java.util.List pl = pal == null ? null : (java.util.List) dfield(pal, "b");
      String ent = "proporcao: entrada key=" + key + " pal=" + (pl == null ? "null" : String.valueOf(pl.size()));
      if (!ent.equals(ratioEnt)) { ratioEnt = ent; log(ent); }
      if (rSide(key) != null && (pl == null || pl.isEmpty())) {
        Object st = dfield(h0, "b");
        Class<?> a2c = Class.forName("l9.a2"), bc = Class.forName("l9.b");
        Object cur = a2c.getMethod("j", int.class).invoke(null, sget(st, key));
        Object g0 = ((java.util.Map) dfield(h0, "i")).get(key);
        java.lang.reflect.Method ga = g0.getClass().getMethod("a", bc);
        String cr = rName(cur); int[] cd = rDim(cur);
        Class<?> vc = Class.forName("l8.v");
        java.lang.reflect.Constructor<?> vk = vc.getConstructor(int.class, a2c);
        java.util.ArrayList items = new java.util.ArrayList();
        StringBuilder sb = new StringBuilder();
        for (String r : RATIOS) {
          Object[] lst;
          try { lst = (Object[]) ga.invoke(g0, Enum.valueOf((Class) bc, r)); } catch (Throwable t) { lst = null; }
          Object best = null; int bs = -1;
          if (r.equals(cr)) best = cur;
          else if (lst != null) for (Object a : lst) {
            if (!rName(a).equals(r)) continue;
            int[] d = rDim(a);
            int s = (d[0] == cd[0] ? 4 : 0) + (d[2] == cd[2] ? 2 : 0) + (d[0] <= cd[0] ? 1 : 0);
            if (best == null || s > bs || (s == bs && d[0] > rDim(best)[0])) { best = a; bs = s; }
          }
          if (best == null) continue;
          Object it = vk.newInstance(2, best);
          if (r.equals(cr)) vc.getField("c").setBoolean(it, true);
          items.add(it);
          sb.append(ratioLabel(best)).append('=').append(best).append(' ');
        }
        String s = (items.size() >= 2 ? "linha " : "so " + items.size() + ": ") + sb + "(atual " + cur + ", " + key + ")";
        if (!s.equals(ratioLast)) { ratioLast = s; log("proporcao: " + s); }
        if (items.size() >= 2) {
          Object ctx = dfield(h0, "a");
          Object ad = Class.forName("ha.a0").getConstructor(android.content.Context.class, java.util.ArrayList.class).newInstance(ctx, items);
          ratioTitle(h0, true);
          return ad;
        }
      }
    } catch (Throwable t) { log("proporcao: erro " + t); }
    ratioTitle(h0, false);
    return pal;
  }
  private static String ratioLast = "", ratioEnt = "";
  /** Chamado no inicio de ha/k0.setResolution: se a proporcao mudou, refaz as linhas do painel. */
  public static void ratioSync(Object view, Object a2) {
    try {
      if (a2 == null) return;
      Object h0 = dfield(view, "h");
      if (rSide(dfield(h0, "g")) == null) return;
      Object nr = a2.getClass().getMethod("c").invoke(a2);
      java.lang.reflect.Field fk = h0.getClass().getDeclaredField("k"); fk.setAccessible(true);
      Object or = fk.get(h0);
      if (nr == null || nr.equals(or)) return;
      fk.set(h0, nr);
      log("proporcao: " + or + " -> " + nr + " (" + a2 + "), refazendo o painel");
      h0.getClass().getMethod("n").invoke(h0);
    } catch (Throwable t) { log("proporcao: erro sync " + t); }
  }
  /** Chamado no inicio de ha/h0.n(): a proporcao do painel (h0.k) passa a ser a da resolucao salva.
   *  Sem isso, depois de 1:1/Full -> 16:9 -> 4:3 com o painel fechado, h0.l() nao acha o rotulo e o app fecha (NPE). */
  public static void ratioFix(Object h0) {
    try {
      Object key = dfield(h0, "g");
      if (rSide(key) == null) return;
      Object st = dfield(h0, "b");
      Object cur = Class.forName("l9.a2").getMethod("j", int.class).invoke(null, sget(st, key));
      Object nr = cur.getClass().getMethod("c").invoke(cur);
      java.lang.reflect.Field fk = h0.getClass().getDeclaredField("k"); fk.setAccessible(true);
      Object or = fk.get(h0);
      if (nr != null && !nr.equals(or)) { fk.set(h0, nr); log("proporcao: painel " + or + " -> " + nr + " (" + cur + ")"); }
    } catch (Throwable t) { log("proporcao: erro fix " + t); }
  }
  // ---- Memoria do tamanho 1:1 (1440p ou 1080p=1088x1088) ----
  // O comando SQUARE do app usa REPRESENTATIVE_CAMCORDER_RESOLUTION_FOR_1_1_RATIO (sempre 1440).
  // Guardamos o ultimo 1:1 escolhido por lado (pref clone_sq) e, durante o nosso comando SQUARE, rep() troca o representativo.
  private static volatile String sqPending = null;
  private static void sqRemember(Object abh, Object item) throws Exception {
    Object a2 = dfield(item, "a");
    if (a2 == null) return;
    Object ty = dfield(item, "b");
    if (ty instanceof Integer && ((Integer) ty).intValue() == 2) return; // linha Proporcao: nao e escolha de tamanho
    String n = String.valueOf(a2);
    if (!n.equals("RESOLUTION_1088X1088") && !n.equals("RESOLUTION_1440X1440")) return;
    Object h0 = dfield(dfield(abh, "b"), "h");
    String side = rSide(dfield(h0, "g"));
    if (side == null) return;
    android.content.Context ctx = (android.content.Context) dfield(h0, "a");
    android.content.SharedPreferences sp = ctx.getSharedPreferences("clone_sq", 0);
    if (!n.equals(sp.getString(side, ""))) { sp.edit().putString(side, n).commit(); log("1:1: " + side + " lembra " + n); }
  }
  private static String sqWanted(Object h0, String side) {
    try {
      android.content.Context ctx = (android.content.Context) dfield(h0, "a");
      return ctx.getSharedPreferences("clone_sq", 0).getString(side, "RESOLUTION_1440X1440");
    } catch (Throwable t) { return "RESOLUTION_1440X1440"; }
  }
  /** Gancho em e5/g.m (depois de Mods.res): troca o representativo do 1:1 durante o nosso comando SQUARE. */
  public static String rep(Enum e, String v) {
    try {
      String w = sqPending;
      if (w == null || e == null || v == null || !e.name().equals("REPRESENTATIVE_CAMCORDER_RESOLUTION_FOR_1_1_RATIO")) return v;
      String id = w.replace("RESOLUTION_", ""); // ex. 1088X1088; o app devolve "1440x1440" (x minusculo)
      String r = v.replace("1440X1440", id).replace("1440x1440", id.toLowerCase());
      log("1:1: representativo " + v + " -> " + r);
      return r;
    } catch (Throwable t) { return v; }
  }

  /** Chamado no inicio de ab/h.d(l8/v) (toque num item do painel). true = o clone tratou o toque. */
  public static boolean ratioClick(Object abh, Object item) {
    try { sqRemember(abh, item); } catch (Throwable t) { }
    try {
      if (dfield(item, "b") == null || ((Integer) dfield(item, "b")).intValue() != 2) return false;
      Object view = dfield(abh, "b");
      Object h0 = dfield(view, "h");
      Object key = dfield(h0, "g");
      String side = rSide(key);
      if (side == null) return false;
      Object st = dfield(h0, "b");
      Object a2 = dfield(item, "a");
      String tr = rName(a2);
      int rv = sget(st, fenum(side + "_CAMCORDER_RATIO"));
      Object cur = Class.forName("l9.a2").getMethod("j", int.class).invoke(null, sget(st, key));
      String cr = rName(cur);
      String cmd = null;
      if (tr.equals("RATIO_1x1")) cmd = "_CAMCORDER_RATIO_SQUARE";
      else if (tr.equals("RATIO_19DOT5x9")) cmd = "_CAMCORDER_RATIO_FULL";
      else if (rv != 0) cmd = "_CAMCORDER_RATIO_WIDE";
      log("proporcao: toque " + ratioLabel(a2) + " (atual " + cur + ", proporcao do app=" + rv + ") -> " + (cmd == null ? "resolucao " + a2 : side + cmd));
      if (cmd == null) return false;
      if (tr.equals(cr) && !cmd.endsWith("WIDE")) return true;
      if (cmd.endsWith("WIDE") && (tr.equals("RATIO_4x3") || tr.equals("RATIO_16x9"))) {
        // O comando WIDE volta para <LADO>_CAMCORDER_WIDE_RESOLUTION (o ultimo 16:9). Gravando o 4:3 ali antes,
        // a camera vai direto para o 4:3, sem a animacao intermediaria em 16:9.
        try {
          Object wk = fenum(side + "_CAMCORDER_WIDE_RESOLUTION");
          int wid = sget(st, wk);
          Object wa = Class.forName("l9.a2").getMethod("j", int.class).invoke(null, wid);
          int want;
          if (tr.equals("RATIO_4x3")) { want = rDim(wa)[0] >= 3840 ? 202 : 53; if (rName(wa).equals("RATIO_4x3")) want = wid; }
          else { want = wid == 202 ? 40 : wid == 53 ? 13 : wid; } // 16:9: desfaz o 4:3 guardado pelo toque anterior
          // o setter do app recusa essa chave (UnsupportedOperationException): grava direto na preferencia que o getter le
          String pk = String.valueOf(wk.getClass().getMethod("b").invoke(wk));
          android.content.Context ctx = (android.content.Context) dfield(h0, "a");
          android.content.SharedPreferences sp = ctx.getSharedPreferences(ctx.getPackageName() + "_preferences", 0);
          String before = String.valueOf(sp.getAll().get(pk));
          sp.edit().putString(pk, String.valueOf(want)).commit();
          log("proporcao: " + side + "_CAMCORDER_WIDE_RESOLUTION " + wa + " (pref " + pk + "=" + before + ") -> " + want + " (4:3 direto)");
        } catch (Throwable t) { log("proporcao: erro 4:3 direto " + t); }
      }
      if (cmd.endsWith("SQUARE")) {
        final String sw = sqWanted(h0, side);
        sqPending = sw;
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
          public void run() { if (sw.equals(sqPending)) sqPending = null; } }, 2000);
      }
      boolean ok = ratioCmd(h0, side + cmd);
      if (ok && cmd.endsWith("WIDE") && tr.equals("RATIO_4x3")) ratioLater(abh, item, h0, key, st, a2, 0);
      return true;
    } catch (Throwable t) { log("proporcao: erro toque " + t); return false; }
  }
  /** Executa um comando do app (l9/j0) como o painel de baixo faz: d8/q.a(Camera.l, QUICK_SETTING_MENU, cmd).a(). */
  @SuppressWarnings({"rawtypes", "unchecked"})
  private static boolean ratioCmd(Object h0, String name) {
    try {
      Class j0 = Class.forName("l9.j0"), d9j = Class.forName("d9.j");
      Object cam = dfield(h0, "a");
      Object l = dfield(cam, "l");
      Object x = Class.forName("d8.q").getMethod("a", d9j, Object.class, j0)
          .invoke(null, l, Enum.valueOf(j0, "QUICK_SETTING_MENU"), Enum.valueOf(j0, name));
      Object r = x.getClass().getMethod("a").invoke(x);
      log("proporcao: comando " + name + " -> " + r);
      return true;
    } catch (Throwable t) { log("proporcao: erro comando " + name + " " + t); return false; }
  }
  /** Depois de voltar a proporcao larga, aplica a resolucao 4:3 escolhida (tenta por ate ~6 s). */
  private static void ratioLater(final Object abh, final Object item, final Object h0, final Object key, final Object st, final Object a2, final int n) {
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
      public void run() {
        try {
          String side = rSide(key);
          int rv = sget(st, fenum(side + "_CAMCORDER_RATIO"));
          Object cur = Class.forName("l9.a2").getMethod("j", int.class).invoke(null, sget(st, key));
          if (rName(cur).equals("RATIO_4x3")) { log("proporcao: 4:3 aplicado (" + cur + ")"); return; }
          Object it = item, tg = a2;
          if (rv == 0 && rName(cur).equals("RATIO_16x9")) {
            // o 4:3 segue o tamanho que o 16:9 recuperou (4K -> 3840x2880, resto -> 1920x1440), e nao o de quando estava em 1:1/Full
            String want = rDim(cur)[0] >= 3840 ? "RESOLUTION_3840X2880" : "RESOLUTION_1920X1440";
            Class a2c = Class.forName("l9.a2");
            if (!String.valueOf(a2).equals(want)) {
              tg = Enum.valueOf(a2c, want);
              it = Class.forName("l8.v").getConstructor(int.class, a2c).newInstance(2, tg);
              if (n == 0) log("proporcao: 4:3 ajustado para " + want + " (16:9 voltou em " + cur + ")");
            }
          }
          if (rv == 0) abh.getClass().getMethod("d", Class.forName("l8.v")).invoke(abh, it);
          if (n < 12) ratioLater(abh, it, h0, key, st, tg, n + 1);
          else log("proporcao: 4:3 nao aplicado (atual " + cur + ", proporcao do app=" + rv + ")");
        } catch (Throwable t) { log("proporcao: erro 4:3 depois " + t); }
      }
    }, 500);
  }
  // Palma: diagnostico de p8/e0.Z() (registro do callback de palma). Loga so quando muda.
  private static volatile int palmLast = -99;
  public static void palmDiag(int facing, int palm) {
    int k = facing * 10 + palm;
    if (k == palmLast) return;
    palmLast = k;
    log("palma: camera " + (facing == 1 ? "frontal" : "traseira(" + facing + ")") + ", ajuste PALM_DETECTION=" + palm
        + (facing == 1 && palm != 0 ? " -> detector deve ligar" : " -> detector desligado"));
  }
  private static volatile long palmAt;
  private static long palmStart, palmPrev;

  /** So libera o disparo por palma depois de 1 s com a mao na frente (avisos seguidos, sem falha maior que 500 ms). */
  public static Object palmHeld(Object rect) {
    if (rect == null) return null;
    long now = android.os.SystemClock.uptimeMillis();
    long gap = now - palmPrev;
    palmPrev = now;
    if (gap > 500) palmStart = now;
    if (prop("debug.clone.reqlog", 0f) != 0f) log("palma: aviso, intervalo=" + gap + " ms, segurando=" + (now - palmStart) + " ms");
    if (now - palmStart < 1000) return null;
    return rect;
  }
  public static void palmSeen(Object rect) {
    long now = android.os.SystemClock.uptimeMillis();
    if (now - palmAt < 1000) return;
    palmAt = now;
    log("palma: evento do detector, area=" + rect);
  }
  // u8/e (capacidades da camera): l/m = o HAL faz deteccao de mao (HAND_GESTURE_AVAILABLE_TYPES 0/1).
  // Com isso o app nao usa o ArcPalmNode (libhandgesture.arcsoft.so), mas o HAL nao manda o evento para o clone
  // (testado 19/12 17h40). Padrao: usa o ArcPalmNode (VERIFICADO 17h41: palma -> contagem -> foto). debug.clone.palmsw=0 volta ao HAL.
  public static void palmCaps(Object e) {
    try {
      java.lang.reflect.Field fl = e.getClass().getField("l"), fm = e.getClass().getField("m");
      boolean l = fl.getBoolean(e), m = fm.getBoolean(e);
      boolean sw = prop("debug.clone.palmsw", 1f) != 0f;
      if (sw) { fl.setBoolean(e, false); fm.setBoolean(e, false); }
      if (l || m) log("palma: HAL tem gesto de mao (foto=" + l + ", video=" + m + ")" + (sw ? " -> ignorado, usa ArcPalmNode" : " -> usa o HAL"));
    } catch (Throwable t) { log("palma: erro caps " + t); }
  }
  private static volatile long gestAt;
  public static void gestureSeen(Object type, Object list) {
    long now = android.os.SystemClock.uptimeMillis();
    if (now - gestAt < 1000) return;
    gestAt = now;
    log("palma: evento do HAL, tipo=" + type + ", itens=" + (list instanceof java.util.List ? ((java.util.List<?>) list).size() : list));
  }
  private static void ratioTitle(Object h0, boolean on) {
    try {
      Object v = dfield(h0, "c");
      Object b = dfield(v, "j");
      android.view.View rv = (android.view.View) dfield(b, "f");
      android.content.Context cx = rv.getContext();
      int id = cx.getResources().getIdentifier("clone_ratio_title", "id", cx.getPackageName());
      // procura no ancestral mais proximo (retrato e paisagem podem ter cada um o seu painel na mesma janela)
      android.view.View t = null, p = rv;
      while (id != 0 && t == null && p != null) {
        t = p.findViewById(id);
        p = p.getParent() instanceof android.view.View ? (android.view.View) p.getParent() : null;
      }
      if (t != null) t.setVisibility(on ? android.view.View.VISIBLE : android.view.View.GONE);
    } catch (Throwable t) { log("proporcao: erro titulo " + t); }
  }

  private static int curId = 0;

  /** Guarda o id de resolucao de video consultado por d8/r.b. */
  public static void note(int id) { curId = id; }

  /** Nivel do icone do botao de tamanho: para ids novos, troca pelo icone proprio. */
  public static int lvl(Object j0, int lv) {
    try {
      int m = 0;
      switch (curId) {
        case 2001: m = 100; break;
        case 2002: m = 101; break;
        case 2003: m = 102; break;
        case 2004: m = 103; break;
        case 2005: m = 103; break;
        case 2007: m = 104; break;
        case 12: m = 12; break;
        case 117: m = 11; break;
        default: m = 0;
      }
      if (m > 0 && j0 instanceof Enum && ((Enum) j0).name().equals(cmd(curId))) return m;
    } catch (Throwable t) { }
    return lv;
  }

  /** Nivel de icone (selector do botao de tamanho) para ids de resolucao novos; -1 = nao e novo. */
  public static int ilv(int id) {
    switch (id) {
      case 2001: return 15;
      case 2002: return 17;
      case 2003: return 18;
      case 2004: return 20;
      case 2005: return 20;
      case 2007: return 9;
      default: return -1;
    }
  }

  private static int fmtOf(android.view.Surface s) {
    try {
      Class<?> c = Class.forName("com.samsung.android.camera.core2.util.NativeUtils");
      Object r = c.getMethod("getSurfaceFormat", android.view.Surface.class).invoke(null, s);
      return ((Integer) r).intValue();
    } catch (Throwable t) { return -1; }
  }

  private static android.util.Size szOf(android.view.Surface s) {
    try {
      Class<?> c = Class.forName("com.samsung.android.camera.core2.util.NativeUtils");
      return (android.util.Size) c.getMethod("getSurfaceSize", android.view.Surface.class).invoke(null, s);
    } catch (Throwable t) { return null; }
  }

  static final java.util.IdentityHashMap<Object, Object> PX = new java.util.IdentityHashMap<Object, Object>();

  static String tg(android.hardware.camera2.CaptureRequest r) {
    StringBuilder sb = new StringBuilder();
    try {
      java.util.Collection<?> tc = (java.util.Collection<?>) android.hardware.camera2.CaptureRequest.class.getMethod("getTargets").invoke(r); for (Object so : tc) { android.view.Surface s = (android.view.Surface) so; sb.append(fmtOf(s)).append('/'); android.util.Size z = szOf(s); sb.append(z == null ? "?" : z.toString()).append(' '); }
      sb.append("fps=").append(r.get(android.hardware.camera2.CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE));
    } catch (Throwable t) { sb.append("erro ").append(t); }
    return sb.toString();
  }

  /** Callback de estado: entrega ao app um proxy da sessao (traduz pedidos quando a sessao e de alta velocidade). */
  static class Cb extends android.hardware.camera2.CameraCaptureSession.StateCallback {
    final android.hardware.camera2.CameraCaptureSession.StateCallback o;
    final boolean hs;
    Cb(android.hardware.camera2.CameraCaptureSession.StateCallback o, boolean hs) { this.o = o; this.hs = hs; }
    Sess px(android.hardware.camera2.CameraCaptureSession s) {
      synchronized (PX) {
        Sess p = (Sess) PX.get(s);
        if (p == null) { p = new Sess(s, hs); PX.put(s, p); }
        return p;
      }
    }
    @Override public void onConfigured(android.hardware.camera2.CameraCaptureSession s) { log("hs: onConfigured " + s.getClass().getSimpleName() + " hs=" + hs); o.onConfigured(px(s)); }
    @Override public void onConfigureFailed(android.hardware.camera2.CameraCaptureSession s) { log("hs: onConfigureFailed hs=" + hs); o.onConfigureFailed(px(s)); }
    @Override public void onReady(android.hardware.camera2.CameraCaptureSession s) { o.onReady(px(s)); }
    @Override public void onActive(android.hardware.camera2.CameraCaptureSession s) { o.onActive(px(s)); }
    @Override public void onCaptureQueueEmpty(android.hardware.camera2.CameraCaptureSession s) { o.onCaptureQueueEmpty(px(s)); }
    @Override public void onSurfacePrepared(android.hardware.camera2.CameraCaptureSession s, android.view.Surface sf) { o.onSurfacePrepared(px(s), sf); }
    @Override public void onClosed(android.hardware.camera2.CameraCaptureSession s) {
      Sess p = px(s);
      try { o.onClosed(p); } finally { synchronized (PX) { PX.remove(s); } }
    }
  }

  static class Sess extends android.hardware.camera2.CameraCaptureSession {
    final android.hardware.camera2.CameraCaptureSession s;
    final boolean hs;
    int n = 0;
    Sess(android.hardware.camera2.CameraCaptureSession s, boolean hs) { this.s = s; this.hs = hs; }
    private java.util.List<android.hardware.camera2.CaptureRequest> hl(android.hardware.camera2.CaptureRequest r) throws android.hardware.camera2.CameraAccessException {
      return ((android.hardware.camera2.CameraConstrainedHighSpeedCaptureSession) s).createHighSpeedRequestList(r);
    }
    private void lg(String m, android.hardware.camera2.CaptureRequest r) { if (n++ < 12) log("hs: " + m + " " + tg(r)); }
    @Override public void abortCaptures() throws android.hardware.camera2.CameraAccessException { s.abortCaptures(); }
    @Override public int capture(android.hardware.camera2.CaptureRequest r, CaptureCallback cb, android.os.Handler h) throws android.hardware.camera2.CameraAccessException {
      lg("capture", r);
      if (hs) return s.captureBurst(hl(r), cb, h);
      return s.capture(r, cb, h);
    }
    @Override public int captureBurst(java.util.List<android.hardware.camera2.CaptureRequest> l, CaptureCallback cb, android.os.Handler h) throws android.hardware.camera2.CameraAccessException {
      if (!l.isEmpty()) lg("captureBurst" + l.size(), l.get(0));
      if (hs && l.size() == 1) return s.captureBurst(hl(l.get(0)), cb, h);
      return s.captureBurst(l, cb, h);
    }
    @Override public void close() { s.close(); }
    @Override public void finalizeOutputConfigurations(java.util.List<android.hardware.camera2.params.OutputConfiguration> l) throws android.hardware.camera2.CameraAccessException { s.finalizeOutputConfigurations(l); }
    @Override public android.hardware.camera2.CameraDevice getDevice() { return s.getDevice(); }
    @Override public android.view.Surface getInputSurface() { return s.getInputSurface(); }
    @Override public boolean isReprocessable() { return s.isReprocessable(); }
    @Override public void prepare(android.view.Surface sf) throws android.hardware.camera2.CameraAccessException { s.prepare(sf); }
    @Override public int setRepeatingBurst(java.util.List<android.hardware.camera2.CaptureRequest> l, CaptureCallback cb, android.os.Handler h) throws android.hardware.camera2.CameraAccessException {
      if (!l.isEmpty()) lg("repBurst" + l.size(), l.get(0));
      if (hs && l.size() == 1) return s.setRepeatingBurst(hl(l.get(0)), cb, h);
      return s.setRepeatingBurst(l, cb, h);
    }
    @Override public int setRepeatingRequest(android.hardware.camera2.CaptureRequest r, CaptureCallback cb, android.os.Handler h) throws android.hardware.camera2.CameraAccessException {
      lg("repReq", r);
      if (hs) return s.setRepeatingBurst(hl(r), cb, h);
      return s.setRepeatingRequest(r, cb, h);
    }
    @Override public void stopRepeating() throws android.hardware.camera2.CameraAccessException { s.stopRepeating(); }
  }

  /** Sessao de camera: em video >=120 fps remove saidas que a gravacao nao usa e usa a sessao de alta velocidade quando HfrCalc.altaVelocidade permite (debug.clone.hs=0 desliga). */
  public static android.hardware.camera2.params.SessionConfiguration trim(
      android.hardware.camera2.params.SessionConfiguration sc, Object params) {
    try {
      String p = String.valueOf(params);
      int i = p.indexOf("recording-fps=");
      if (i < 0) return sc;
      int j = p.indexOf(';', i);
      int fps = Integer.parseInt(p.substring(i + 14, j).trim());
      if (fps < 120 || p.indexOf("shootingmode=3;") < 0) return sc;
      boolean hsOn = prop("debug.clone.hs", 1f) > 0f;
      java.util.ArrayList<android.hardware.camera2.params.OutputConfiguration> keep =
          new java.util.ArrayList<android.hardware.camera2.params.OutputConfiguration>();
      StringBuilder sb = new StringBuilder("trim fps=" + fps + " :");
      for (android.hardware.camera2.params.OutputConfiguration oc : sc.getOutputConfigurations()) {
        android.view.Surface s = oc.getSurface();
        int f = (s == null) ? -2 : fmtOf(s);
        if (f == 33) { sb.append(" -JPEG"); continue; }
        android.util.Size z = (s == null) ? null : szOf(s);
        sb.append(" ").append(f).append("/").append(z);
        keep.add(oc);
      }
      log(sb.toString());
      int type = sc.getSessionType();
      boolean hs = false;
      int hsmin = (int) prop("debug.clone.hsmin", HfrCalc.hsMinimo(frontalAgora()));
      if (hsOn && fps >= hsmin && keep.size() >= 2) {
        // alta velocidade: so 2 saidas (preview + gravacao), mesmo tamanho
        java.util.ArrayList<android.hardware.camera2.params.OutputConfiguration> two =
            new java.util.ArrayList<android.hardware.camera2.params.OutputConfiguration>();
        android.util.Size z0 = null;
        for (android.hardware.camera2.params.OutputConfiguration oc : keep) {
          android.view.Surface s = oc.getSurface();
          if (s != null && fmtOf(s) == 34 && two.size() < 2) { two.add(oc); if (z0 == null) z0 = szOf(s); }
        }
        android.util.Size z1 = two.size() == 2 ? szOf(two.get(1).getSurface()) : null;
        boolean okSz = z0 != null && z1 != null && HfrCalc.altaVelocidade(fps, hsmin,
            z0.getWidth(), z0.getHeight(), z1.getWidth(), z1.getHeight(), prop("debug.clone.hs720", 0f) > 0f);
        if (two.size() == 2 && okSz) {
          keep = two; type = 1; hs = true;
          log("hs: sessao de alta velocidade " + z0);
        } else log("hs: nao aplicavel (saidas/tamanho)");
      }
      android.hardware.camera2.params.SessionConfiguration n =
          new android.hardware.camera2.params.SessionConfiguration(
              type, keep, sc.getExecutor(), new Cb(sc.getStateCallback(), hs));
      if (!hs && sc.getSessionParameters() != null) n.setSessionParameters(sc.getSessionParameters());
      return n;
    } catch (Throwable t) {
      log("trim erro " + t);
      return sc;
    }
  }

  // ---- Menu ESTABILIZACAO (substitui o seletor super-estavel) ----
  private static Object fenum(String n) throws Exception {
    Class<?> c = Class.forName("l9.f0");
    return c.getMethod("valueOf", String.class).invoke(null, n);
  }
  private static int sget(Object st, Object f) throws Exception {
    java.lang.reflect.Method m = st.getClass().getMethod("d", Class.forName("l9.f0"));
    return ((Integer) m.invoke(st, f)).intValue();
  }
  private static void sset(Object st, Object f, int v) {
    try {
      java.lang.reflect.Method m = st.getClass().getMethod("V", int.class, Class.forName("l9.f0"));
      m.invoke(st, v, f);
      log("estab: set " + f + "=" + v);
    } catch (Throwable t) { log("estab: erro set " + t); }
  }

  // ---- Icones e modos ocultos (chaves em Ocultos / "clone_hide"; padrao = oculto e desligado) ----
  private static final String[][] QS_HIDE = {
    { "filtros", "BACK_PHOTO_FILTERS_MENU", "FRONT_PHOTO_FILTERS_MENU", "BACK_BOKEH_FILTERS_MENU", "SINGLE_BOKEH_FILTERS_MENU" },
    { "beleza", "BACK_PHOTO_BEAUTY_MENU", "FRONT_PHOTO_BEAUTY_MENU", "BACK_VIDEO_BEAUTY_MENU", "FRONT_VIDEO_BEAUTY_MENU",
      "BACK_BOKEH_BEAUTY_MENU", "BACK_VIDEO_BOKEH_BEAUTY_MENU", "FRONT_VIDEO_BOKEH_BEAUTY_MENU", "SINGLE_BOKEH_BEAUTY_MENU",
      "BACK_MANUAL_BEAUTY_MENU", "FRONT_MANUAL_BEAUTY_MENU" },
    { "tom", "SELFIE_TONE_MENU", "SELFIE_TONE_V2_MENU", "SELFIE_TONE_V3_MENU", "FRONT_PHOTO_COLOR_TONE_MENU" },
    { "enquadra", "VIDEO_AUTO_FRAMING_MENU", "BACK_AUTO_FRAMING_RESOLUTION_MENU", "FRONT_AUTO_FRAMING_RESOLUTION_MENU" },
    { "movimento", "MOTION_PHOTO_SELECT_MENU", "MOTION_PHOTO_TOGGLE_MENU" },
  };
  /** Proporcao do video (16:9, 1:1, Full) saiu da barra de baixo: fica na linha Proporcao do painel "Tamanho do video". */
  private static final String[] FOTO_SEM_TAMANHO = { "BACK_CAMERA_PICTURE_SIZE_MENU", "BACK_CAMERA_PICTURE_SIZE_TOGGLE_MENU",
      "BACK_CAMERA_PICTURE_SIZE_WITH_MEDIUM_MENU", "FRONT_CAMERA_PICTURE_SIZE_TOGGLE_MENU" };
  private static final String[] RATIO_BAR = { "BACK_CAMCORDER_RATIO_MENU", "BACK_CAMCORDER_RATIO_TOGGLE_MENU", "FRONT_CAMCORDER_RATIO_MENU", "FRONT_CAMCORDER_RATIO_TOGGLE_MENU" };
  /** Gravacao Simultanea: sem opcao de salvar (sempre 2 arquivos) e sem a Gravacao Dupla da barra do Video. */
  private static final String[] SIMUL_BAR = { "DUAL_RECORDING_V2_SAVE_OPTION_MENU", "INDICATOR_DUAL_RECORDING_V2_SAVE_OPTION", "DUAL_RECORDING_IN_VIDEO_MODE_MENU", "INDICATOR_DUAL_RECORDING_IN_VIDEO_MODE", "DUAL_RECORDING_V2_TYPE_TOGGLE_MENU" };
  private static final String[][] MODE_HIDE = {
    { "retrato", "SHOOTING_MODE_LIVE_FOCUS", "SHOOTING_MODE_PORTRAIT" },
    { "vretrato", "SHOOTING_MODE_LIVE_FOCUS_VIDEO", "SHOOTING_MODE_PORTRAIT_VIDEO" },
    { "beta", "SHOOTING_MODE_SELFIE_FOCUS" },
    { "comida", "SHOOTING_MODE_FOOD" },
    { "pro", "SHOOTING_MODE_PRO" },
    { "lenta", "SHOOTING_MODE_SLOW_MOTION" },
  };
  /** Comandos "desligado" de cada item (d8/r.c/d dao a configuracao f0 e o valor). */
  private static final String[][] OFF_CMD = {
    { "filtros", "FILTER_NONE" },
    { "beleza", "BACK_PHOTO_BEAUTY_TYPE_OFF", "FRONT_PHOTO_BEAUTY_TYPE_OFF" },
    { "tom", "SELFIE_TONE_V3_NATURAL", "SELFIE_TONE_V2_NATURAL", "SELFIE_TONE_ORIGINAL" },
    { "enquadra", "VIDEO_AUTO_FRAMING_DISABLED" },
    { "movimento", "MOTION_PHOTO_OFF" },
    { "simulvideo", "DUAL_RECORDING_IN_VIDEO_MODE_OFF" },
  };
  private static String qsLast = "";
  /** Controles do modo video que a Gravacao Simultanea mostra na barra de cima (lanterna, estabilizacao, LOG, HLG). */
  private static java.lang.ref.WeakReference<Object> qsPres;
  public static void qsPres(Object p) {
    qsPres = new java.lang.ref.WeakReference<Object>(p);
    try {
      java.lang.reflect.Field fc = p.getClass().getDeclaredField("c");
      fc.setAccessible(true);
      Object cam = fc.get(p);
      if (cam instanceof android.app.Activity && prop("debug.clone.hideqsbtn", 1f) != 0f) {
        final android.app.Activity a = (android.app.Activity) cam;
        final int vis = (Caps.appMode == 0 || Caps.appMode == 42) ? android.view.View.GONE : android.view.View.VISIBLE;
        Runnable r = new Runnable() { public void run() {
          simulSetVisById(a.getWindow().getDecorView(), "quick_setting_list_area", vis);
        }};
        a.runOnUiThread(r);
        a.getWindow().getDecorView().postDelayed(r, 120L);
      }
    } catch (Throwable ignored) {}
  }
  /** Ferramentas do Pro na barra do Foto (objetivo: o Foto substituir o Pro). Entram antes do divisor, nos dois
   *  lugares que estavam vagos na barra. debug.clone.medicao=0 desliga. */
  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void fotoFerramentas(java.util.ArrayList<Object> out) {
    try {
      java.util.ArrayList<String> nomes = new java.util.ArrayList<String>();
      for (Object o : out) nomes.add(String.valueOf(o));
      java.util.ArrayList<String> quero = new java.util.ArrayList<String>();
      if (prop("debug.clone.medicao", 1f) != 0f) quero.add("EXPOSURE_METERING_MENU");
      if (prop("debug.clone.monitor", 1f) != 0f)   // zebra e false color: mesmo icone e menu do Pro
        quero.add((nomes.contains("FRONT_FLASH_MENU") ? "FRONT" : "BACK") + "_PRO_EXPOSURE_MONITOR_MENU");
      Class j0 = Class.forName("l9.j0");
      for (String novo : quero) {
        if (nomes.contains(novo)) continue;
        int pos = nomes.indexOf("QUICK_SETTING_INDICATOR_DIVIDER");
        if (pos < 0) pos = nomes.indexOf("PICTURE_FORMAT_INDICATOR_MENU");
        if (pos < 0) pos = nomes.size();
        out.add(pos, Enum.valueOf(j0, novo));
        nomes.add(pos, novo);
      }
    } catch (Throwable t) { log("ferramentas: barra " + t); }
  }

  /** vc/r0 e vc/k0 so salvam e leem EXPOSURE_METERING e o monitor de exposicao (zebra, false color) no Pro
   *  (modo 3): o Foto conta como Pro nesses pontos. Com o ajuste salvo, o proprio app cuida do pedido da camera. */
  public static int modoMedicao(int modo) { return Caps.appMode == 0 ? 3 : modo; }

  /** Zebra / false color que o app desenha agora (br.clone.Monitor): a escolha do menu do Pro, por camera. */
  static int monitorEfeito() {
    try {
      Object st = stRef.get();
      if (st == null || prop("debug.clone.monitor", 1f) == 0f) return 0;
      return MonitorCalc.efeito(Caps.appMode, sget(st, fenum(monitorChave(""))));
    } catch (Throwable t) { return 0; }
  }

  /** Nivel do zebra em IRE (70..100), da lista do proprio app. */
  static int zebraIre() {
    try {
      android.content.Context c = Raw.app();
      String[] v = c.getResources().getStringArray(
          c.getResources().getIdentifier("exposure_monitor_zebra_pattern_value", "array", c.getPackageName()));
      return MonitorCalc.nivel(v, sget(stRef.get(), fenum(monitorChave("_ZEBRA_PATTERN"))));
    } catch (Throwable t) { return 100; }
  }

  private static String monitorChave(String fim) {
    return ("1".equals(Caps.cam) || "3".equals(Caps.cam) ? "FRONT" : "BACK") + "_PRO_EXPOSURE_MONITOR" + fim;
  }

  private static void qsUpdate(String cmdName, int val, boolean on) {
    try {
      Object p = qsPres == null ? null : qsPres.get();
      if (p == null) return;
      Class<?> j0 = Class.forName("l9.j0");
      Object cmd = Enum.valueOf((Class) j0, cmdName);
      p.getClass().getMethod("D", j0, Integer.class, Boolean.class, Boolean.class)
          .invoke(p, cmd, Integer.valueOf(val), Boolean.valueOf(on), null);
    } catch (Throwable t) { log("qsUpdate erro: " + t); }
  }
  /** Caps desliga a Foto em movimento direto na preferencia quando o RAW liga: o icone da barra nao fica
   *  sabendo e continuava amarelo. Aqui ele passa a "desligado". */
  public static void movimentoDesligado() {
    new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() { public void run() {
      qsUpdate("MOTION_PHOTO_SELECT_MENU", 0, false);
    } });
  }
  public static boolean simulLogOn() {
    try {
      Object st = stRef.get();
      return prop("debug.clone.simul", 1f) != 0f && Caps.appMode == 42
          && st != null && sget(st, fenum("LOG_VIDEO_INDICATOR")) == 1;
    } catch (Throwable t) { return false; }
  }
  private static final String[] SIMUL_VIDEO_ADD = { "BACK_TORCH_MENU", "CLONE_STAB_FMENU", "EXPOSURE_VALUE_MENU", "LOG_VIDEO_INDICATOR_MENU", "HLG_INDICATOR_MENU" };
  public static boolean qsIsMain(boolean orig, Object j0) {
    if (orig && (Caps.appMode == 0 || Caps.appMode == 42) && prop("debug.clone.hideqsbtn", 1f) != 0f
        && "LAUNCH_SETTING_ACTIVITY".equals(String.valueOf(j0))) return false;
    return orig;
  }
  private static boolean isRawSet() {
    try {
      java.lang.reflect.Method m = Caps.class.getDeclaredMethod("rawSet");
      m.setAccessible(true);
      return Boolean.TRUE.equals(m.invoke(null));
    } catch (Throwable ignored) { return true; }
  }
  public static boolean qsForceShow(Object j0) {
    if (j0 == null) return false;
    String n = String.valueOf(j0);
    if ((Caps.appMode == 0 || Caps.appMode == 42) && "LAUNCH_SETTING_ACTIVITY".equals(n) && prop("debug.clone.hideqsbtn", 1f) != 0f) return true;
    if (Caps.appMode == 0 && "BACK_PHOTO_WHITE_BALANCE_MENU".equals(n)) return true;
    if (prop("debug.clone.simul", 1f) == 0f || Caps.appMode != 42) return false;
    for (String s : SIMUL_VIDEO_ADD) if (s.equals(n)) return true;
    return false;
  }
  public static boolean allowInSimul(Object f0) {
    if (prop("debug.clone.simul", 1f) == 0f || Caps.appMode != 42 || f0 == null) return false;
    String n = String.valueOf(f0);
    return n.equals("BACK_TORCH") || n.equals("LOG_VIDEO_INDICATOR") || n.equals("HLG_INDICATOR")
        || n.equals("EXPOSURE_VALUE") || n.equals("VIDEO_STABILISATION") || n.equals("CLONE_STAB");
  }
  /** vc/r.h: regras de esmaecimento que faltam no app (DimExtra), pelo mecanismo dele: a opcao afetada guarda o
   *  valor e o recebe de volta quando quem a desligou e desligada. */
  public static void dimExtra(Object ctl, java.util.ArrayList lista, int valor, Object dimmer) {
    try {
      String[] alvos = DimExtra.alvos(String.valueOf(dimmer), valor);
      if (alvos.length == 0) return;
      Class<?> f0 = Class.forName("l9.f0");
      java.lang.reflect.Method d = ctl.getClass().getMethod("d", f0, boolean.class, int.class, java.util.ArrayList.class, f0);
      for (String a : alvos) d.invoke(ctl, f0.getMethod("valueOf", String.class).invoke(null, a), true, 0, lista, dimmer);
      log("dim: " + dimmer + " tambem desliga " + java.util.Arrays.toString(alvos));
    } catch (Throwable t) { log("dim: extra " + t); }
  }
  @SuppressWarnings({"rawtypes", "unchecked"})
  private static void simulVideoControls(java.util.List out) {
    try {
      Class j0 = Class.forName("l9.j0");
      java.util.HashSet<String> have = new java.util.HashSet<String>();
      for (Object o : out) have.add(String.valueOf(o));
      for (String n : SIMUL_VIDEO_ADD) if (!have.contains(n)) out.add(Enum.valueOf(j0, n));
    } catch (Throwable t) { log("simul: erro controles de video " + t); }
  }
  private static final java.util.HashSet<String> diagSeen = new java.util.HashSet<String>();
  private static void diagState(java.util.List l) {
    try {
      Object st = stRef.get();
      if (st == null) return;
      Class r = Class.forName("d8.r"), j0 = Class.forName("l9.j0");
      for (Object o : l) {
        String n = String.valueOf(o);
        if (!diagSeen.add(Caps.appMode + ":" + n)) continue;
        Object f = r.getMethod("c", j0).invoke(null, o);
        int cur = f == null ? -999 : sget(st, f);
        log("diag: modo " + Caps.appMode + " " + n + " f0=" + f + " valor=" + cur);
      }
    } catch (Throwable t) { log("diag: erro " + t); }
  }
  /** s9/v.h(List): tira da barra/painel os icones ocultos. */
  public static java.util.List qsFilter(java.util.List l) {
    try {
      if (l == null || l.isEmpty()) return l;
      if (prop("debug.clone.diag", 1f) != 0f) diagState(l);
      java.util.HashSet<String> hide = new java.util.HashSet<String>();
      for (String[] g : QS_HIDE) if (!Ocultos.on(g[0])) for (int i = 1; i < g.length; i++) hide.add(g[i]);
      for (String h : RATIO_BAR) hide.add(h);
      if (Caps.appMode == 0) for (String h : FOTO_SEM_TAMANHO) hide.add(h);
      if (prop("debug.clone.photoratio", 1f) != 0f && Caps.appMode != 0) hide.add("BACK_CAMERA_PICTURE_RATIO_MENU");
      if (Caps.appMode == 0 && prop("debug.clone.autoraw", 1f) == 0f) {   // RAW no Foto automatico
        hide.add("PICTURE_FORMAT_INDICATOR_MENU");
        hide.add("PICTURE_FORMAT_INDICATOR");
      }
      boolean simul = prop("debug.clone.simul", 1f) != 0f && Caps.appMode == 42;
      if (simul) for (String h : SIMUL_BAR) hide.add(h);
      StringBuilder all = new StringBuilder(), cut = new StringBuilder();
      java.util.ArrayList<Object> out = new java.util.ArrayList<Object>(l.size());
      for (Object o : l) {
        String n = String.valueOf(o);
        all.append(n).append(' ');
        if (hide.contains(n)) { cut.append(n).append(' '); continue; }
        out.add(o);
      }
      if (simul) simulVideoControls(out);
      if (Caps.appMode == 0 && all.indexOf("_FLASH_MENU") >= 0) fotoFerramentas(out);
      if (Caps.appMode == 0 && all.indexOf("FRONT_FLASH_MENU") >= 0) {
        try {
          Class j0 = Class.forName("l9.j0");
          if (all.indexOf("BACK_PHOTO_WHITE_BALANCE_MENU") < 0) out.add(Enum.valueOf(j0, "BACK_PHOTO_WHITE_BALANCE_MENU"));
          // a frontal tambem faz RAW: mesmo botao da traseira, no mesmo canto (debug.clone.rawfrente=0 desliga)
          if (all.indexOf("PICTURE_FORMAT_INDICATOR_MENU") < 0 && prop("debug.clone.autoraw", 1f) != 0f
              && prop("debug.clone.rawfrente", 1f) != 0f) out.add(Enum.valueOf(j0, "PICTURE_FORMAT_INDICATOR_MENU"));
        } catch (Throwable ignored) {}
      }
      if ((Caps.appMode == 0 || Caps.appMode == 42) && prop("debug.clone.hideqsbtn", 1f) != 0f
          && all.indexOf("LAUNCH_SETTING_ACTIVITY") < 0
          && (all.indexOf("MENU") >= 0)) {
        try {
          Class j0 = Class.forName("l9.j0");
          out.add(0, Enum.valueOf(j0, "LAUNCH_SETTING_ACTIVITY"));
        } catch (Throwable ignored) {}
      }
      boolean backPhoto = Caps.appMode == 0 && all.indexOf("BACK_FLASH_MENU") >= 0;
      boolean wantRawBar = backPhoto && isRawActive() && rawphys() != 0f;   // RAW ligado: uma lente por vez, como no Pro
      if (Caps.appMode == 0 && prop("debug.clone.autoraw", 1f) == 0f && isRawActive() && stRef.get() != null) {
        try { sset(stRef.get(), fenum("PICTURE_FORMAT_INDICATOR"), 0); } catch (Throwable ignored) {}
      }
      if (backPhoto && wantRawBar != rawPhysLastBar) {   // so a traseira manda na lente; a frontal nao zera
        rawPhysLastBar = wantRawBar;
        if (!wantRawBar && rawPhysLens != 0) {
          lenteAjustes(3);
          rawPhysLens = 0;
          if (lastCam != null) smoothReopen(lastCam);
        } else if (wantRawBar) {
          rawPhysLens = 0;
          rawPhysLastZoom = 1000;
          // religa a lente principal e leva o zoom ao nativo (o zoom continuo anterior nao pode sobrar no RAW)
          if (lastCam instanceof android.app.Activity) rawPhysSelect((android.app.Activity) lastCam, 3, 1000); else rawPhysLens = 3;
        }
        if (backPhoto) rawZoomRefresh();
      }
      String sig = all.toString();
      if (!sig.equals(qsLast)) { qsLast = sig; log("ocultos: barra " + sig + (cut.length() > 0 ? "| tirados: " + cut : "")); }
      return out;
    } catch (Throwable t) { log("ocultos: erro barra " + t); return l; }
  }
  private static java.util.ArrayList<Object> qsVideoItems;
  private static String qsItemName(Object o) {
    if (o instanceof Enum) return ((Enum) o).name();
    try {
      Object a = dfield(o, "a");
      return a == null ? String.valueOf(o) : String.valueOf(a);
    } catch (Exception e) { return String.valueOf(o); }
  }
  private static final java.util.HashSet<String> qsSeen = new java.util.HashSet<String>();
  /** s9/i1.b(ArrayList de l8/p): TODAS as listas de icones (barra, painel de baixo, indicadores) passam aqui. */
  public static java.util.ArrayList qsItems(java.util.ArrayList l) {
    try {
      if (l == null || l.isEmpty()) return l;
      boolean simul = prop("debug.clone.simul", 1f) != 0f && Caps.appMode == 42;
      if (!simul && l.toString().contains("HLG_INDICATOR_MENU") && !l.toString().contains("DUAL_RECORDING_V2")) qsVideoItems = new java.util.ArrayList<Object>(l);
      java.util.HashSet<String> hide = new java.util.HashSet<String>();
      for (String[] g : QS_HIDE) if (!Ocultos.on(g[0])) for (int i = 1; i < g.length; i++) hide.add(g[i]);
      for (String h : RATIO_BAR) hide.add(h);
      if (Caps.appMode == 0) for (String h : FOTO_SEM_TAMANHO) hide.add(h);
      if (prop("debug.clone.photoratio", 1f) != 0f && Caps.appMode != 0) hide.add("BACK_CAMERA_PICTURE_RATIO_MENU");
      if (Caps.appMode == 0 && prop("debug.clone.autoraw", 1f) == 0f) {   // RAW no Foto automatico
        hide.add("PICTURE_FORMAT_INDICATOR_MENU");
        hide.add("PICTURE_FORMAT_INDICATOR");
      }
      java.util.ArrayList<Object> out = null;
      StringBuilder all = new StringBuilder(), cut = new StringBuilder();
      for (int i = 0; i < l.size(); i++) {
        Object o = l.get(i);
        String n;
        if (o instanceof Enum) n = ((Enum) o).name();
        else { Object a = dfield(o, "a"); n = a == null ? String.valueOf(o) : String.valueOf(a); }
        all.append(n).append(' ');
        if (hide.contains(n)) {
          if (out == null) out = new java.util.ArrayList<Object>(l.subList(0, i));
          cut.append(n).append(' ');
          continue;
        }
        if (out != null) out.add(o);
      }
      java.util.ArrayList<Object> res = out != null ? out : new java.util.ArrayList<Object>(l);
      digitalApagada(res);
      if (simul && qsVideoItems != null) {
        java.util.HashSet<String> have = new java.util.HashSet<String>();
        for (Object o : res) have.add(qsItemName(o));
        for (Object o : qsVideoItems) {
          String n = qsItemName(o);
          if (have.contains(n) || n.contains("CAMCORDER") || n.startsWith("DUAL_RECORDING") || n.startsWith("FRONT_CAMCORDER") || hide.contains(n)) continue;
          res.add(o);
          have.add(n);
        }
      }
      boolean backPhoto = Caps.appMode == 0 && all.indexOf("BACK_FLASH_MENU") >= 0;
      boolean wantRawBar = backPhoto && isRawActive() && rawphys() != 0f;   // RAW ligado: uma lente por vez, como no Pro
      if (Caps.appMode == 0 && prop("debug.clone.autoraw", 1f) == 0f && isRawActive() && stRef.get() != null) {
        try { sset(stRef.get(), fenum("PICTURE_FORMAT_INDICATOR"), 0); } catch (Throwable ignored) {}
      }
      if (backPhoto && wantRawBar != rawPhysLastBar) {   // so a traseira manda na lente; a frontal nao zera
        rawPhysLastBar = wantRawBar;
        if (!wantRawBar && rawPhysLens != 0) {
          lenteAjustes(3);
          rawPhysLens = 0;
          if (lastCam != null) smoothReopen(lastCam);
        } else if (wantRawBar) {
          rawPhysLens = 0;
          rawPhysLastZoom = 1000;
          // religa a lente principal e leva o zoom ao nativo (o zoom continuo anterior nao pode sobrar no RAW)
          if (lastCam instanceof android.app.Activity) rawPhysSelect((android.app.Activity) lastCam, 3, 1000); else rawPhysLens = 3;
        }
        if (backPhoto) rawZoomRefresh();
      }
      String sig = all.toString();
      if (qsSeen.add(sig)) log("ocultos: lista " + sig + (cut.length() > 0 ? "| tirados: " + cut : ""));
      return res;
    } catch (Throwable t) { log("ocultos: erro lista " + t); return l; }
  }
  private static final java.util.HashSet<String> modeSeen = new java.util.HashSet<String>();
  /** e5/f.c1(nome): atributos do modo; modo oculto = os de ModoOculto (desligado; o Pro continua registrado). */
  public static java.util.Map modeAttr(String name) {
    try {
      for (String[] g : MODE_HIDE) {
        for (int i = 1; i < g.length; i++) {
          if (g[i].equals(name) && !Ocultos.on(g[0])) {
            if (modeSeen.add(name + "#h")) log("ocultos: modo " + name + " escondido (" + g[0] + ")");
            return ModoOculto.atributos(name);
          }
        }
      }
    } catch (Throwable t) { log("ocultos: erro modo " + t); }
    java.util.Map r = null;
    try { r = (java.util.Map) Class.forName("br.clone.Caps").getMethod("hideMode", String.class).invoke(null, name); }
    catch (Throwable t) { log("ocultos: erro Caps.hideMode " + t); }
    if (modeSeen.add(name)) log("ocultos: modo visto " + name + (r != null ? " (clone " + r.get("enable") + ")" : ""));
    return r;
  }
  /** Na abertura da camera: desliga a funcao de cada icone oculto (filtro, beleza, tom, enquadramento, foto em movimento). */
  public static void hideApply(Object st) {
    try {
      Class<?> r = Class.forName("d8.r"), j0 = Class.forName("l9.j0");
      java.lang.reflect.Method mc = r.getMethod("c", j0), md = r.getMethod("d", j0), vo = j0.getMethod("valueOf", String.class);
      for (String[] g : OFF_CMD) {
        if (Ocultos.on(g[0])) continue;
        for (int i = 1; i < g.length; i++) {
          try {
            Object cmd = vo.invoke(null, g[i]);
            Object f = mc.invoke(null, cmd);
            if (f == null) { log("ocultos: " + g[i] + " sem configuracao"); continue; }
            int v = ((Integer) md.invoke(null, cmd)).intValue();
            int o = sget(st, f);
            if (o != v) { sset(st, f, v); log("ocultos: " + g[0] + " desligado: " + f + " " + o + "->" + v); }
          } catch (Throwable t) { log("ocultos: sem " + g[i] + " " + t); }
        }
      }
    } catch (Throwable t) { log("ocultos: erro aplicar " + t); }
  }

  /** Gancho em te/c0.x ("vdis" do tamanho de video): nos tamanhos de 240 fps a estabilizacao digital nao e
   *  oferecida, como o app ja faz no 1080p 240 (HfrCalc.semEstabDigital). debug.clone.vdis240 1 volta ao anterior. */
  public static boolean semEstabDigital(Enum<?> res) {
    try { return res != null && HfrCalc.semEstabDigital(res.name()) && prop("debug.clone.vdis240", 0f) <= 0f; }
    catch (Throwable t) { return false; }
  }

  /** Painel Estabilizacao nos tamanhos de 240 fps: a opcao "digital" aparece apagada (l8/p.h = false), porque ali ela
   *  nao e aplicada (semEstabDigital). Troca o item por uma copia: o original volta aceso nos outros tamanhos. */
  private static void digitalApagada(java.util.List<Object> l) {
    try {
      Object st = stRef.get();
      if (st == null) return;
      for (int i = 0; i < l.size(); i++) {
        Object o = l.get(i);
        if (o instanceof Enum || !"CLONE_STAB_DIG".equals(qsItemName(o))) continue;
        Object r = Class.forName("l9.a2").getMethod("j", int.class).invoke(null, sget(st, fenum("CAMCORDER_RESOLUTION")));
        if (!semEstabDigital((Enum<?>) r)) return;
        Object c = o.getClass().getMethod("a").invoke(o);
        if (c == o) return;
        c.getClass().getField("h").setBoolean(c, false);
        l.set(i, c);
        log("estab: digital apagada em " + r);
        return;
      }
    } catch (Throwable t) { log("estab: erro digitalApagada " + t); }
  }

  /** Camera frontal em uso (vc/j.f() = 1); sem estado ainda, vale a traseira. */
  private static boolean frontalAgora() {
    try {
      Object st = stRef.get();
      return st != null && ((Integer) st.getClass().getMethod("f").invoke(st)).intValue() == 1;
    } catch (Throwable t) { log("frontalAgora: erro " + t); return false; }
  }

  /** Modo Video, traseira, num tamanho em que so a camera principal trabalha (240 fps). debug.clone.zoom240 1 desliga. */
  private static boolean videoSoPrincipal() {
    try {
      Object st = stRef.get();
      if (st == null || Caps.appMode != 1 || frontalAgora() || prop("debug.clone.zoom240", 0f) > 0f) return false;
      Object r = Class.forName("l9.a2").getMethod("j", int.class).invoke(null, sget(st, fenum("CAMCORDER_RESOLUTION")));
      return r != null && HfrCalc.soPrincipal(((Enum<?>) r).name());
    } catch (Throwable t) { log("zoom240: erro " + t); return false; }
  }

  /** p8/n1.b: zoom minimo (x1000). */
  public static int zoomMinimo(int min) { return min < 1000 && videoSoPrincipal() ? 1000 : min; }

  private static boolean eraSoPrincipal = false;
  /** re/q.r: tira da fileira de zoom do Video as lentes que nao funcionam no tamanho atual e acerta o zoom ao entrar. */
  public static void zoomFila(Object[] itens) {
    try {
      boolean so = videoSoPrincipal(), entrando = so && !eraSoPrincipal;
      eraSoPrincipal = so;
      if (!so || itens == null) return;
      for (int i = 0; i < itens.length; i++) {
        if (!(itens[i] instanceof Enum)) continue;
        String n = ((Enum<?>) itens[i]).name();
        if (n.startsWith("BACK_CAMERA_ZOOM_") && (n.endsWith("_WIDE") || n.contains("TELE"))) itens[i] = null;
      }
      Object st = stRef.get(), fz = fenum("ZOOM_VALUE");
      int z = sget(st, fz), novo = HfrCalc.zoomSoPrincipal(z, entrando);
      if (novo != z) { log("zoom240: " + z + " -> " + novo); sset(st, fz, novo); }
    } catch (Throwable t) { log("zoom240: erro fila " + t); }
  }

  /** Chamado no Camera.onCreate logo apos criar vc/j: a camera sempre abre com estabilizacao Suave (digital=1, super=0). */
  public static void bootStab(Object st) {
    keepSt(st); regLife();
    hideApply(st);
    try {
      Object fStd = fenum("VIDEO_STABILISATION"), fSup = fenum("SUPER_VIDEO_STABILIZATION");
      int oStd = sget(st, fStd), oSup = sget(st, fSup);
      log("estab: abertura std=" + oStd + " sup=" + oSup + " -> Suave");
      if (oSup != 0) sset(st, fSup, 0);
      if (oStd != 1) sset(st, fStd, 1);
    } catch (Throwable t) { log("estab: erro abertura " + t); }
    // (4:3 validado em 19/12 17h: fica salvo e abre direto; a volta automatica para 16:9 foi retirada)
  }

  /** Configuracao composta CLONE_STAB: 0=desligado 1=digital padrao 2=super estavel 3=trava de horizonte. */
  private static boolean inComp = false;
  public static void compSet(Object st, int v) {
    try {
      Object fStd = fenum("VIDEO_STABILISATION"), fSup = fenum("SUPER_VIDEO_STABILIZATION");
      int oStd = sget(st, fStd), oSup = sget(st, fSup);
      // 0=desligado 1=suave (digital padrao) 2=super estavel 3=trava de horizonte (= nivel do icone)
      if (v == 0) { sset(st, fStd, 0); sset(st, fSup, 0); }
      else if (v == 1) { sset(st, fSup, 0); sset(st, fStd, 1); }
      else if (v == 2) { sset(st, fStd, 0); sset(st, fSup, 1); }
      else { sset(st, fStd, 0); sset(st, fSup, 2); }
      int nStd = sget(st, fStd), nSup = sget(st, fSup);
      log("estab: comp=" + v + " std " + oStd + "->" + nStd + " sup " + oSup + "->" + nSup);
      // A estabilizacao digital (samsung.android.control.swVideoStabilization) e parametro de sessao
      // (DeviceConfiguration): so vale quando a camera reabre. Se so ela mudou, reabre a camera
      // (mesmo efeito de voltar da tela de Configuracoes).
      if (oStd != nStd && oSup == nSup) reopenSmooth(lastCam, 50);
    } catch (Throwable t) { log("estab: erro comp " + t); }
  }
  /**
   * Clique num item do painel Estabilizacao (chamado de d8/a com o QuickSettingCommandReceiver d0/i).
   * Super estavel / Trava de horizonte passam pelo caminho original onSuperSteadySelect (d0/i.t(I)),
   * que troca resolucao/proporcao/zoom do superestavel e reinicia a previa (animacao PREVIEW_CHANGE).
   * A estabilizacao digital e parametro de sessao: aplicada antes/depois desse reinicio, ou com pause/resume.
   */
  public static void compSel(Object recv, int v) {
    try {
      java.lang.reflect.Field fc = recv.getClass().getDeclaredField("c"); fc.setAccessible(true);
      java.lang.reflect.Field fa = recv.getClass().getDeclaredField("a"); fa.setAccessible(true);
      Object st = fc.get(recv);
      lastCam = fa.get(recv);
      Object fStd = fenum("VIDEO_STABILISATION"), fSup = fenum("SUPER_VIDEO_STABILIZATION");
      int oStd = sget(st, fStd), oSup = sget(st, fSup);
      int tStd = (v == 1) ? 1 : 0;
      int tSup = (v == 2) ? 1 : (v == 3) ? 2 : 0;
      int facing = 0;
      try { facing = ((Integer) st.getClass().getMethod("f").invoke(st)).intValue(); } catch (Throwable t) { }
      if (facing != 0) tSup = oSup; // frontal: painel so tem Desligado/Suave; nao mexe no superestavel
      log("estab: painel=" + v + " cam=" + facing + " std " + oStd + "->" + tStd + " sup " + oSup + "->" + tSup);
      if (tSup != oSup) {
        if (tStd == 0 && oStd != 0) sset(st, fStd, 0);
        Object ok = recv.getClass().getMethod("t", int.class).invoke(recv, tSup);
        log("estab: onSuperSteadySelect(" + tSup + ") -> " + ok);
        if (tStd == 1 && oStd != 1) {
          sset(st, fStd, 1); // aplicado pelo reconnectMaker da animacao do proprio t(0)
          if (!Boolean.TRUE.equals(ok)) reopenSmooth(lastCam, 50);
        }
      } else if (tStd != oStd) {
        sset(st, fStd, tStd);
        reopenSmooth(lastCam, 50);
      }
      sset(st, fenum("CLONE_STAB"), v);
      qsUpdate("CLONE_STAB_MENU", v, v != 0);
      qsUpdate("CLONE_STAB_FMENU", v, v != 0);
    } catch (Throwable t) { log("estab: erro painel " + t); }
  }
  /** Reaplica parametros de sessao (swVideoStabilization) com a MESMA transicao do Superestavel:
   *  animacao PREVIEW_CHANGE da camada de previa e, no callback (l9/r1.c), reconnectMaker igual a d0/i.v().
   *  Se nao der (animacao rodando, erro), cai no pause/resume (Reapply). */
  private static void reopenSmooth(final Object cam, long ms) {
    if (!(cam instanceof android.app.Activity)) return;
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
      if (!smoothReopen(cam)) { lastCam = cam; reopenLater(0); }
    } }, ms);
  }
  private static final BuildersVelhos builders = new BuildersVelhos();
  /** Gancho no inicio de MakerBase.createRequestBuilder: depois de uma troca de lente, o maker descarta os builders
   *  guardados (podem ter o physicalId antigo) antes de criar o primeiro novo. A regra esta em BuildersVelhos. */
  public static void antesDoBuilder(Object mk) {
    try {
      if (!builders.refazer(mk)) return;
      int n = 0;
      for (String fn : new String[] { "mPreviewRequestBuilderMap", "mPictureRequestBuilderMap", "mRecordRequestBuilderMap" }) {
        try {
          Object mo = dfield(mk, fn);
          if (mo instanceof java.util.Map) { ((java.util.Map<?, ?>) mo).clear(); n++; }
        } catch (Throwable ignored) {}
      }
      log("dualrear: builders do maker refeitos (n=" + n + ")");
    } catch (Throwable t) {
      log("dualrear: antesDoBuilder erro " + t);
    }
  }
  private static boolean smoothReopen(final Object cam) {
    try {
      android.app.Activity a = (android.app.Activity) cam;
      if (a.isFinishing() || a.isDestroyed()) return true;
      Class<?> cc = cam.getClass();
      final Object st = cc.getField("j").get(cam);
      final Object eng = cc.getField("n").get(cam);
      Object lmv = cc.getMethod("F").invoke(cam);
      Object pal = lmv.getClass().getMethod("getPreviewAnimationLayerManager").invoke(lmv);
      if (((Boolean) pal.getClass().getMethod("p").invoke(pal)).booleanValue()) { log("estab: animacao ja rodando"); return false; }
      Class<?> r1 = Class.forName("l9.r1");
      Object cb = java.lang.reflect.Proxy.newProxyInstance(r1.getClassLoader(), new Class<?>[] { r1 }, new java.lang.reflect.InvocationHandler() {
        public Object invoke(Object p, java.lang.reflect.Method m, Object[] args) {
          String n = m.getName();
          if (n.equals("c")) {
            if (dualReopenPending) {
              dualReopenPending = false; lastCam = cam;
              try {
                builders.trocou();
                Object cur = st.getClass().getMethod("h").invoke(st);
                eng.getClass().getMethod("E0", Class.forName("l9.x")).invoke(eng, cur);
                log("dualrear: transicao -> switchCamera nativo (sem Reapply)");
              } catch (Throwable t) {
                log("dualrear: switchCamera falhou (" + t + ") -> reopenLater(0)");
                reopenLater(0);
              }
            } else reconnect(cam, st, eng);
            return null;
          }
          if (n.equals("hashCode")) return Integer.valueOf(System.identityHashCode(p));
          if (n.equals("equals")) return Boolean.valueOf(args != null && p == args[0]);
          if (n.equals("toString")) return "CloneReopen";
          return null;
        }
      });
      Class<?> n1 = Class.forName("l9.n1");
      Object pc = n1.getMethod("valueOf", String.class).invoke(null, "PREVIEW_CHANGE");
      Class<?> a2 = Class.forName("l9.a2");
      Object a2v = a2.getMethod("j", int.class).invoke(null, sget(st, fenum("CAMCORDER_RESOLUTION")));
      Object vb = cc.getField("f").get(cam);
      Object rect = vb.getClass().getMethod("j", a2).invoke(vb, a2v);
      pal.getClass().getMethod("v", n1, r1, android.graphics.Rect.class).invoke(pal, pc, cb, rect);
      final Object fpal = pal;
      long blurMs = (long) (Caps.appMode == 42 ? prop("debug.clone.simulstabblurms", 1400f) : prop("debug.clone.stabblurms", 700f));
      new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
        try { fpal.getClass().getMethod("n").invoke(fpal); } catch (Throwable ignored) {}
      }}, blurMs);
      log("estab: transicao PREVIEW_CHANGE iniciada");
      return true;
    } catch (Throwable t) { log("estab: erro transicao " + t); return false; }
  }
  private static void reconnect(Object cam, Object st, Object eng) {
    try {
      builders.trocou();
      if (!((Boolean) cam.getClass().getMethod("h0").invoke(cam)).booleanValue()) { log("estab: reconnect: modo nao ativo"); return; }
      Class<?> ec = eng.getClass();
      Object x = ec.getMethod("E", boolean.class).invoke(eng, false);
      Object cur = st.getClass().getMethod("h").invoke(st);
      if (x != cur) {
        ec.getMethod("E0", Class.forName("l9.x")).invoke(eng, x);
      } else {
        Object g = ec.getField("g").get(eng);
        g.getClass().getMethod("s").invoke(g);
        ec.getMethod("k0").invoke(eng);
      }
      log("estab: reconnectMaker ok (" + x + ")");
    } catch (Throwable t) { log("estab: erro reconnect " + t); }
  }
  private static void reopenLater(long ms) {
    if (!(lastCam instanceof android.app.Activity)) return;
    final android.app.Activity a = (android.app.Activity) lastCam;
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
      try {
        if (!a.isFinishing() && !a.isDestroyed()) {
          log("estab: reabrindo camera para aplicar (pause/resume)");
          android.content.Intent i = new android.content.Intent();
          i.setClassName(a, "br.clone.Reapply");
          i.addFlags(android.content.Intent.FLAG_ACTIVITY_NO_ANIMATION);
          a.startActivity(i);
        }
      } catch (Throwable t) { log("estab: erro reabrir " + t); }
    } }, ms);
  }
  /** Botao 1,5x (Caps.zoomTap): em vez de gravar ZOOM_VALUE=1500 direto (pulo seco), usa o mesmo caminho dos
   *  outros botoes: ZoomView.C1(1500) -> v9/i.h(1500) -> p8/n1.e (transicao no HAL) + ZoomView.H2 (zoom animado). */
  public static boolean zoom15(Object lensList) {
    try {
      Object e = dfield(lensList, "e");
      Object zv = dfield(e, "a");
      zv.getClass().getMethod("C1", int.class).invoke(zv, 1500);
      log("1.5x: transicao suave (ZoomView.C1)");
      return true;
    } catch (Throwable t) { log("1.5x: erro transicao " + t); return false; }
  }
  private static Object dfield(Object o, String n) throws Exception {
    for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
      try { java.lang.reflect.Field f = c.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException x) { }
    }
    throw new NoSuchFieldException(n);
  }
  /** Zoom inicial ao ligar Superestavel/Trava (d0/i.t): o app usa a ultrawide (~0.6x); o clone comeca na wide principal (1x = 1000). */
  public static int ssZoom(int z) {
    log("superestavel: zoom inicial do app=" + z + " -> 1000 (wide)");
    return 1000;
  }
  /** re/e.k2 (getInitialBackZoomValue): com superestavel o app abre a sessao no zoom minimo (0.6x ultrawide).
   *  Troca pelo 1x real (initialZoomRatio=1.0 na sessao), nao so no mostrador. */
  public static int ssInit(int minZoom) {
    log("superestavel: zoom inicial da sessao min=" + minZoom + " -> 1000 (wide)");
    return minZoom > 1000 ? minZoom : 1000;
  }
  private static String ssLast = "";
  /**
   * Lista de resolucoes do painel "Tamanho do video" (ha/h0.j). No Superestavel/Trava de horizonte:
   * remove tudo >= 100 fps (120 quebrava o superestavel e abria o campo de visao) e acrescenta
   * 720p 60/30/24 e 1080p 24.
   */
  public static Object ssList(Object key, Object arr) {
    try {
      if (!(key instanceof Enum) || arr == null) return arr;
      if (!((Enum) key).name().equals("BACK_CAMCORDER_SUPER_STEADY_RESOLUTION")) return arr;
      int n = java.lang.reflect.Array.getLength(arr);
      java.util.ArrayList<Object> out = new java.util.ArrayList<>();
      java.util.regex.Pattern fp = java.util.regex.Pattern.compile("_(\\d+)FPS");
      StringBuilder orig = new StringBuilder();
      for (int i = 0; i < n; i++) {
        Object r = java.lang.reflect.Array.get(arr, i);
        String rn = String.valueOf(r);
        orig.append(rn).append(' ');
        java.util.regex.Matcher m = fp.matcher(rn);
        // >=100 fps quebra o superestavel; 24 fps e 720p abrem o campo de visao (superestavel nao ativa)
        if (m.find() && (Integer.parseInt(m.group(1)) >= 100 || Integer.parseInt(m.group(1)) == 24)) continue;
        if (rn.startsWith("RESOLUTION_1280X720") || rn.startsWith("RESOLUTION_720X")) continue;
        if (!out.contains(r)) out.add(r);
      }
      Class<?> ct = arr.getClass().getComponentType();
      Object res = java.lang.reflect.Array.newInstance(ct, out.size());
      for (int i = 0; i < out.size(); i++) java.lang.reflect.Array.set(res, i, out.get(i));
      String s = orig + "=> " + out;
      if (!s.equals(ssLast)) { ssLast = s; log("superestavel: lista " + s); }
      return res;
    } catch (Throwable t) { log("superestavel: erro lista " + t); return arr; }
  }
  /** Bloqueia resolucao de video >=100 fps (traseira) enquanto Super estavel / Trava de horizonte estiverem ligados. */
  public static boolean blockRes(Object st, int v, Object f) {
    try {
      if (!(f instanceof Enum)) return false;
      String n = ((Enum) f).name();
      keepSt(st);
      if (n.equals("ZOOM_VALUE") || n.equals("HYPER_LAPSE_NIGHT") || n.equals("BACK_HYPERLAPSE_MOTION_SPEED")) tlCheck(st, n, v);
      // Modos de estabilizacao sao exclusivos: ligar um desliga o outro (nao somam corte/processamento).
      if (v != 0 && n.equals("VIDEO_STABILISATION")) {
        Object fSup = fenum("SUPER_VIDEO_STABILIZATION");
        if (sget(st, fSup) != 0) { log("estab: digital ligado -> desliga super/trava"); sset(st, fSup, 0); }
        return false;
      }
      if (v != 0 && n.equals("SUPER_VIDEO_STABILIZATION")) {
        Object fStd = fenum("VIDEO_STABILISATION");
        if (sget(st, fStd) != 0) { log("estab: super/trava ligado -> desliga digital"); sset(st, fStd, 0); }
        return false;
      }
      if (!n.startsWith("BACK_CAMCORDER") || !n.contains("RESOLUTION")) return false;
      if (sget(st, fenum("SUPER_VIDEO_STABILIZATION")) == 0) return false;
      Object r = Class.forName("l9.a2").getMethod("j", int.class).invoke(null, v);
      String rn = String.valueOf(r);
      java.util.regex.Matcher m = java.util.regex.Pattern.compile("_(\\d+)FPS").matcher(rn);
      if (!m.find() || Integer.parseInt(m.group(1)) < 100) return false;
      log("estab: bloqueado " + n + "=" + v + " (" + rn + ") com super estavel ligado");
      toastMain("Indisponível com Superestável / Trava de horizonte ligados");
      return true;
    } catch (Throwable t) { log("estab: erro blockRes " + t); return false; }
  }
  private static void toastMain(final String s) {
    try {
      final android.content.Context c = (android.content.Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
      new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() { public void run() {
        try { android.widget.Toast.makeText(c, s, android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable t) { }
      } });
    } catch (Throwable t) { }
  }

  // ---- Foto sempre em 12 MP, e guarda contra sessao por lente que nao abre ----
  private static int[] resTam(Object r) throws Exception {
    return new int[] { (Integer) r.getClass().getMethod("m").invoke(r), (Integer) r.getClass().getMethod("d").invoke(r) };
  }
  private static boolean resGrande(int id) {
    try {
      int[] t = resTam(Class.forName("l9.a2").getMethod("j", int.class).invoke(null, id));
      return (long) t[0] * t[1] > 13000000L;
    } catch (Throwable e) { return false; }
  }
  /** Mesma proporcao em 12 MP: com 50/200 MP a sessao RAW e recusada e o app deixa de abrir. */
  private static int res12(int id) {
    try {
      Class<?> c = Class.forName("l9.a2");
      int[] atual = resTam(c.getMethod("j", int.class).invoke(null, id));
      double razao = (double) atual[0] / atual[1];
      int melhor = id; long area = 0;
      for (Object r : (Object[]) c.getMethod("values").invoke(null)) {
        if (!((Enum) r).name().matches("RESOLUTION_\\d+X\\d+")) continue;
        int[] t = resTam(r);
        long a = (long) t[0] * t[1];
        if ((t[0] == 4000 || t[0] == 3000) && a <= 12100000L && a > area && Math.abs((double) t[0] / t[1] - razao) < 0.02) {
          area = a; melhor = (Integer) r.getClass().getMethod("e").invoke(r);
        }
      }
      return melhor;
    } catch (Throwable e) { log("res: " + e); return id; }
  }
  /** vc/j.d: no Foto a resolucao e sempre 12 MP (o botao de resolucao saiu; 50 MP + RAW derrubava o app). */
  private static volatile boolean res12Gravando;
  public static int resRaw(final Object key, final int v) {
    if (Caps.appMode != 0 || !(key instanceof Enum) || !"BACK_CAMERA_RESOLUTION".equals(((Enum) key).name()) || !resGrande(v)) return v;
    final int novo = res12(v);
    final Object st = stRef.get();
    if (novo != v && st != null && !res12Gravando) {
      res12Gravando = true;   // grava uma vez, para quem le o ajuste por outro caminho
      new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() { public void run() {
        if (Caps.appMode == 0) { sset(st, key, novo); log("res: Foto voltou de " + v + " para " + novo); }
        res12Gravando = false;
      }});
    }
    return novo;
  }

  private static volatile int guarda = -1;
  private static volatile boolean guardaPendente;
  private static android.content.SharedPreferences guardaPrefs() { return Raw.app().getSharedPreferences("clone_guarda", 0); }
  /** true quando a ultima sessao RAW por lente nunca entregou previa (o app caiu): desta vez abre com zoom continuo. */
  private static boolean semLente() {
    if (guarda < 0) {
      try {
        int pid = guardaPrefs().getInt("lente_pid", 0);
        guarda = pid != 0 && pid != android.os.Process.myPid() ? 1 : 0;
        if (guarda == 1) {
          guardaPrefs().edit().remove("lente_pid").commit();
          log("guarda: a sessao RAW por lente nao abriu na ultima vez -> zoom continuo nesta");
          toastMain("O RAW por lente falhou na \u00faltima abertura. Usando zoom cont\u00ednuo desta vez.");
        }
      } catch (Throwable t) { return false; }
    }
    return guarda == 1;
  }
  private static float rawphys() { return semLente() ? 0f : prop("debug.clone.rawphys", 1f); }
  private static void guardaArmar() {
    try { guardaPrefs().edit().putInt("lente_pid", android.os.Process.myPid()).commit(); guardaPendente = true; } catch (Throwable t) { log("guarda: " + t); }
  }
  private static void guardaOk() {
    if (!guardaPendente) return;
    guardaPendente = false;
    try { guardaPrefs().edit().remove("lente_pid").apply(); } catch (Throwable ignored) {}
  }
  public static int compGet(Object st) {
    try {
      int sup = sget(st, fenum("SUPER_VIDEO_STABILIZATION"));
      if (sup == 2) return 3;
      if (sup == 1) return 2;
      return sget(st, fenum("VIDEO_STABILISATION")) == 1 ? 1 : 0;
    } catch (Throwable t) { return 0; }
  }

  /** Chamado no clique de um item do quick setting. true = consumido (abre o menu). */
  private static volatile Object lastCam = null;
  public static boolean stab(Object cam, Object item) {
    try {
      lastCam = cam;
      Object cmd = item.getClass().getField("a").get(item);
      String nm = String.valueOf(cmd);
      if (nm.equals("CLONE_STAB_DIG") && !item.getClass().getField("h").getBoolean(item)) {
        log("estab: digital apagada neste tamanho, toque ignorado");
        return true;
      }
      if (nm.equals("CLONE_STAB_FMENU")) {
        // Frontal / Simultanea: so Desligado/Suave -> um toque alterna, sem abrir a lista.
        Object stF = cam.getClass().getField("j").get(cam);
        Object fStdF = fenum("VIDEO_STABILISATION");
        int nv = sget(stF, fStdF) == 0 ? 1 : 0;
        log("estab: toque -> digital=" + nv);
        sset(stF, fStdF, nv);
        sset(stF, fenum("CLONE_STAB"), nv);
        qsUpdate("CLONE_STAB_FMENU", nv, nv != 0);
        reopenSmooth(cam, 50);
        return true;
      }
      if (nm.equals("LOG_VIDEO_INDICATOR_MENU") && Caps.appMode == 42 && prop("debug.clone.simul", 1f) != 0f) {
        Object stL = cam.getClass().getField("j").get(cam);
        Object fLog = fenum("LOG_VIDEO_INDICATOR");
        int nv = sget(stL, fLog) == 0 ? 1 : 0;
        log("simul: toque LOG -> " + nv);
        if (nv == 1) {
          sset(stL, fenum("HLG_INDICATOR"), 0);
          qsUpdate("HLG_INDICATOR_MENU", 0, false);
          sset(stL, fenum("LOG_VIDEO"), 1);
        }
        sset(stL, fLog, nv);
        qsUpdate("LOG_VIDEO_INDICATOR_MENU", nv, nv != 0);
        reopenSmooth(cam, 50);
        return true;
      }
      if (nm.equals("HLG_INDICATOR_MENU") && Caps.appMode == 42 && prop("debug.clone.simul", 1f) != 0f) {
        Object stH = cam.getClass().getField("j").get(cam);
        Object fLog = fenum("LOG_VIDEO_INDICATOR");
        if (sget(stH, fLog) != 0) {
          sset(stH, fLog, 0);
          qsUpdate("LOG_VIDEO_INDICATOR_MENU", 0, false);
        }
      }
      if (!nm.equals("CLONE_STAB_DIALOG_DISABLED")) return false;
      final android.app.Activity act = (android.app.Activity) cam;
      java.lang.reflect.Field fj = cam.getClass().getField("j");
      final Object st = fj.get(cam);
      final Object fStd = fenum("VIDEO_STABILISATION");
      final Object fSup = fenum("SUPER_VIDEO_STABILIZATION");
      final int[] sup = { sget(st, fSup) };
      int std = sget(st, fStd);
      float d = act.getResources().getDisplayMetrics().density;
      android.widget.LinearLayout box = new android.widget.LinearLayout(act);
      box.setOrientation(android.widget.LinearLayout.VERTICAL);
      int p = (int) (20 * d);
      box.setPadding(p, p / 2, p, p / 2);
      final android.widget.Switch s1 = new android.widget.Switch(act);
      final android.widget.Switch s2 = new android.widget.Switch(act);
      final android.widget.Switch s3 = new android.widget.Switch(act);
      s1.setText("Estabilização digital de vídeo");
      s2.setText("Super estável");
      s3.setText("Bloqueio horizontal (Horizon lock)");
      android.widget.Switch[] all = { s1, s2, s3 };
      for (android.widget.Switch s : all) {
        s.setTextSize(16);
        s.setPadding(0, (int) (10 * d), 0, (int) (10 * d));
        box.addView(s, new android.widget.LinearLayout.LayoutParams(-1, -2));
      }
      s1.setChecked(std == 1);
      s2.setChecked(sup[0] >= 1);
      s3.setChecked(sup[0] == 2);
      final boolean[] busy = { false };
      s1.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
        public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
          if (busy[0]) return;
          sset(st, fStd, on ? 1 : 0);
        }
      });
      s2.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
        public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
          if (busy[0]) return;
          busy[0] = true;
          if (!on) s3.setChecked(false);
          busy[0] = false;
          sup[0] = on ? 1 : 0;
          sset(st, fSup, sup[0]);
        }
      });
      s3.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
        public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
          if (busy[0]) return;
          busy[0] = true;
          if (on) s2.setChecked(true);
          busy[0] = false;
          sup[0] = on ? 2 : (s2.isChecked() ? 1 : 0);
          sset(st, fSup, sup[0]);
        }
      });
      android.app.AlertDialog.Builder b =
          new android.app.AlertDialog.Builder(act, android.R.style.Theme_DeviceDefault_Dialog_Alert);
      b.setTitle("ESTABILIZAÇÃO");
      b.setView(box);
      b.setPositiveButton("OK", null);
      b.show();
      log("estab: menu aberto std=" + std + " sup=" + sup[0]);
      return true;
    } catch (Throwable t) {
      log("estab: erro " + t);
      return false;
    }
  }

  // ---- Gravacao Dupla (Dual Rec) ----
  // No S25 Ultra, Camera 2 (BACK_WIDE) e Camera 1 (FRONT) estao em Conflicting devices
  // (cost 51+51=102 > 100, conflicting=true). Os pares concorrentes declarados pelo HAL
  // em Concurrent ID combinations sao {1, 0} (FRONT + BACK) e {3, 0}.
  // Chave debug.clone.dualrec (padrao 1): usa BACK (id 0) + FRONT (id 1).
  public static java.util.List dualPair(java.util.List list) {
    try {
      if (prop("debug.clone.dualrec", 1f) == 0f || list == null || list.size() != 2) return list;
      try {
        CameraManager cm = (CameraManager) Raw.app().getSystemService("camera");
        log("dualrec: concurrentIds=" + cm.getConcurrentCameraIds());
      } catch (Throwable ignored) { }
      Object a = list.get(0), b = list.get(1);
      String sa = String.valueOf(a), sb = String.valueOf(b);
      if ("BACK".equals(sa) && "FRONT".equals(sb)) {
        log("dualrec: mantendo par concorrente [BACK, FRONT]");
        return list;
      }
      Class<?> cls = a.getClass();
      Object back = Enum.valueOf((Class) cls, "BACK");
      Object front = Enum.valueOf((Class) cls, "FRONT");
      // Unihal do S25 Ultra trava o HAL (Camera id already in use) se FRONT(1) abrir antes de BACK(0).
      java.util.List out = java.util.Arrays.asList(back, front);
      log("dualrec: [" + sa + ", " + sb + "] -> " + out);
      return out;
    } catch (Throwable t) {
      log("dualrec: erro " + t);
      return list;
    }
  }

  private static final String[] DUAL_PHYS_IDS = { "2", "5", "6", "7" };
  private static final String[] DUAL_PHYS_LABELS = {
    "Ultra-wide (0.6x)", "Principal (1x)", "Teleobjetiva (3x)", "Teleobjetiva (5x)"
  };
  private static final String[] DUAL_SUB_IDS = { "F", "2", "5", "6", "7" };
  private static final String[] DUAL_SUB_LABELS = {
    "Frontal", "Ultra-wide (0.6x)", "Principal (1x)", "Teleobjetiva (3x)", "Teleobjetiva (5x)"
  };
  private static volatile String dualPhysCache = null;
  private static volatile String dualPhysBCache = null;

  private static volatile android.hardware.camera2.CameraDevice dualPendingCam = null;
  private static volatile android.hardware.camera2.params.SessionConfiguration dualPendingSc = null;
  private static volatile PassiveCamDevice dualSubDev = null;
  private static volatile android.view.Surface dualSubPrev = null;
  private static volatile android.view.Surface dualSubRec = null;
  private static volatile int dualLastIntent = -2;
  private static volatile boolean dualReopenPending = false;
  private static volatile boolean dualRearAttached = false;
  private static volatile android.view.Surface dualAttachedPrev = null;
  private static volatile android.view.Surface dualAttachedRec = null;
  private static final ThreadLocal<android.view.Surface[]> dualAddedTargets = new ThreadLocal<android.view.Surface[]>();

  private static String getDualPhys() {
    if (dualPhysCache != null) return dualPhysCache;
    String v = "5";
    try {
      android.content.Context c = Raw.app();
      if (c != null) v = c.getSharedPreferences("clone_dual", 0).getString("phys", "5");
    } catch (Throwable ignored) { }
    if (!("2".equals(v) || "5".equals(v) || "6".equals(v) || "7".equals(v))) v = "5";
    dualPhysCache = v;
    return v;
  }

  private static String getDualPhysB() {
    if (dualPhysBCache != null) return dualPhysBCache;
    String v = "F";
    try {
      android.content.Context c = Raw.app();
      if (c != null) v = c.getSharedPreferences("clone_dual", 0).getString("physB", "F");
    } catch (Throwable ignored) { }
    if (!("F".equals(v) || "2".equals(v) || "5".equals(v) || "6".equals(v) || "7".equals(v))) v = "F";
    if (v.equals(getDualPhys())) v = "F";
    dualPhysBCache = v;
    return v;
  }

  private static void setDualPairPrefs(String pidA, String pidB) {
    dualPhysCache = pidA;
    dualPhysBCache = pidB;
    try {
      android.content.Context c = Raw.app();
      if (c != null) c.getSharedPreferences("clone_dual", 0).edit()
          .putString("phys", pidA).putString("physB", pidB).apply();
    } catch (Throwable ignored) { }
  }

  /** true quando Gravacao Dupla esta configurada para 2 lentes traseiras (1 CameraDevice "0" + 2 fisicas).
   *  Chave debug.clone.dualrear (padrao 1; 0 volta ao comportamento atual de 1 traseira + Frontal). */
  public static boolean isDualRear() {
    return Caps.appMode == 42 && prop("debug.clone.dualrear", 1f) != 0f && !"F".equals(getDualPhys()) && !"F".equals(getDualPhysB());
  }
  private static boolean dualRearSessionActive() {
    return dualRearAttached && prop("debug.clone.dualrear", 1f) != 0f && !"F".equals(getDualPhys()) && !"F".equals(getDualPhysB());
  }
  public static void dualOnDevClosed(String id) {
    if (!"0".equals(id)) return;
    PassiveCamDevice old = dualSubDev;
    if (old != null && !old.isClosedSent()) {
      log("dualrear: dev 0 fechou -> fechando PassiveCamDevice");
      old.notifyClosed();
    }
    dualRearResetSession();
  }
  public static void onAppModeChanged(int oldM, int newM) {
    if (oldM == 42 && newM != 42) {
      final Object cam = lastCam;
      if (cam instanceof android.app.Activity) {
        final android.app.Activity a = (android.app.Activity) cam;
        a.runOnUiThread(new Runnable() { public void run() {
          simulBtnLoop = false;
          simulLastPortrait = null;
          if (simulSv != null && simulSvOrig != null && lastCam == a) {
            simulResizeUi(a, -1);
          }
          if (Caps.appMode != 0) simulSetVisById(a.getWindow().getDecorView(), "quick_setting_list_area", android.view.View.VISIBLE);
          simulSv = null; simulSvOrig = null;
        }});
      }
    }
    if (oldM != newM) dismissPhotoMenu();
    if (newM != 0 && rawPhysLens != 0) rawPhysLens = 0;
  }

  /** u8/a.g(Ll9/x): no modo 2 traseiras, abre apenas a camera 0 (this.e = 1) e arma a barreira para o Maker B. */
  public static void dualRearResetSession() {
    dualPendingCam = null;
    dualPendingSc = null;
    dualSubPrev = null;
    dualSubRec = null;
    dualRearAttached = false;
    dualAttachedPrev = null;
    dualAttachedRec = null;
    dual3aLastEv = Integer.MIN_VALUE; dual3aLastAfTrig = -1; dual3aLastLog = ""; dual3aLoggedErr = false;
  }
  public static java.util.List dualOpenList(java.util.List list) {
    try {
      // Reabertura: o Maker B do par anterior (passivo) nunca recebe o fechamento do device real e fica
      // CONNECTED -> "invalid state transition CONNECTED -> CONNECTING" -> SHUTDOWN. Fecha-o antes de abrir
      // (vale tambem quando o novo par tem a frontal e o Maker B volta a usar a camera 1 real).
      PassiveCamDevice old = dualSubDev;
      if (old != null && !old.isClosedSent()) {
        log("dualrear: fechando PassiveCamDevice anterior antes de reabrir");
        old.notifyClosed();
      }
      dualPendingCam = null;
      dualPendingSc = null;
      dualSubDev = null;
      dualSubPrev = null;
      dualSubRec = null;
      dualRearAttached = false; dualAttachedPrev = null; dualAttachedRec = null;
      if (!isDualRear() || list == null || list.size() < 2) return list;
      log("dualrear: abrindo somente camera 0 (par p" + getDualPhys() + " + p" + getDualPhysB() + ")");
      return java.util.Collections.singletonList(list.get(0));
    } catch (Throwable t) {
      log("dualrear: dualOpenList erro " + t);
      return list;
    }
  }

  /** u8/a.f(Ll9/x): quando o Maker B pede o CamDevice da camera 1 (sub), devolve PassiveCamDevice envolvendo CamDevice-0. */
  public static com.samsung.android.camera.core2.CamDevice dualRearSubDevice(int devId, java.util.HashMap map) {
    try {
      if (!isDualRear() || devId != 1 || map == null) return null;
      Object c0 = map.get(Integer.valueOf(0));
      if (c0 instanceof com.samsung.android.camera.core2.CamDevice) {
        if (dualSubDev != null && dualSubDev.getReal0() == c0) {
          return dualSubDev;
        }
        // reabertura (troca de par/pause-resume): o Maker B ainda acha que esta CONNECTED porque o passivo
        // anterior nunca recebeu o fechamento do device real. Fecha-o agora, antes de o Maker B conectar de novo.
        if (dualSubDev != null && !dualSubDev.isClosedSent()) {
          log("dualrear: fechando PassiveCamDevice anterior antes de reabrir");
          dualSubDev.notifyClosed();
        }
        PassiveCamDevice pd = new PassiveCamDevice((com.samsung.android.camera.core2.CamDevice) c0);
        dualSubDev = pd;
        log("dualrear: devolvendo PassiveCamDevice para Maker B (devId=1 -> passivo em 0)");
        return pd;
      }
    } catch (Throwable t) {
      log("dualrear: dualRearSubDevice erro " + t);
    }
    return null;
  }

  /** Chamado por PassiveCamDevice.f/h(SessionConfig) ao receber as superficies do Maker B. */
  public static void dualRearRegisterSub(PassiveCamDevice pd, android.view.Surface prev, android.view.Surface rec) {
    dualSubDev = pd;
    dualSubPrev = prev;
    dualSubRec = rec;
    android.hardware.camera2.CameraDevice cam = dualPendingCam;
    android.hardware.camera2.params.SessionConfiguration sc = dualPendingSc;
    if (cam != null && sc != null) {
      dualPendingCam = null;
      dualPendingSc = null;
      try {
        android.hardware.camera2.params.SessionConfiguration merged = dualPhysSession(cam, sc);
        if (merged != null) {
          log("dualrear: createCaptureSession adiado disparado apos Maker B");
          cam.createCaptureSession(merged);
        }
      } catch (Throwable t) {
        log("dualrear: erro ao disparar createCaptureSession adiado " + t);
      }
    }
  }

  /** x8/p.smali (SecMultiProcessor.setInputSurfaceWithId): no modo 2 traseiras, facing=0 (BACK) para ambos os fluxos (sem espelho). */
  public static int dualRearFacing(int facing) {
    if (isDualRear() && facing != 0) {
      log("dualrear: SecMultiProcessor facing " + facing + " -> 0 (sem espelhamento em B)");
      return 0;
    }
    return facing;
  }

  /** CamDeviceCaptureRequestGroup antes de build(): no modo 2 traseiras, adiciona superficies de B, fixa [30,30] e sem zoom logico. */
  public static int dualRearFlip(int flip) {
    if (isDualRear() && flip != 0) {
      log("dualrear: MediaRecorder.semSetVideoFlip " + flip + " -> 0");
      return 0;
    }
    return flip;
  }

  private static int mapPhysToSef(String pid) {
    if ("F".equals(pid)) return 1;
    if ("2".equals(pid)) return 2;
    if ("5".equals(pid)) return 3;
    if ("6".equals(pid)) return 4;
    if ("7".equals(pid)) return 5;
    return 3;
  }

  public static int dualSefLens(int orig) {
    if (Caps.appMode != 42) return orig;
    String pid = (orig == 1) ? getDualPhysB() : getDualPhys();
    int res = mapPhysToSef(pid);
    if (res != orig) {
      log("dualrear: SEF lens " + orig + " -> " + res + " (pid=" + pid + ")");
    }
    return res;
  }
  private static final java.util.HashMap<String, android.graphics.Rect> physRectCache =
      new java.util.HashMap<String, android.graphics.Rect>();
  private static volatile int dual3aLastEv = Integer.MIN_VALUE;
  private static volatile int dual3aLastAfTrig = -1;
  private static volatile String dual3aLastLog = "";
  private static volatile boolean dual3aLoggedErr = false;

  public static java.util.Set dualPhysReqIds(Object camDev, java.util.Set orig) {
    try {
      if ((Caps.appMode != 42 && !dualRearAttached) || prop("debug.clone.dual3a", 1f) == 0f) return orig;
      if (!(camDev instanceof com.samsung.android.camera.core2.CamDevice)) return orig;
      if (!"0".equals(((com.samsung.android.camera.core2.CamDevice) camDev).m())) return orig;
      if (isDualRear() || dualRearSessionActive()) {
        java.util.HashSet<String> set = new java.util.HashSet<String>();
        set.add(getDualPhys());
        set.add(getDualPhysB());
        if (!set.toString().equals(dual3aLastLog)) { dual3aLastLog = set.toString(); log("dual3a: createCaptureRequest physicalIds=" + set); }
        return set;
      }
      if (prop("debug.clone.dualphys", 1f) != 0f) {
        String pA = getDualPhys();
        if ("F".equals(pA)) pA = getDualPhysB();
        if (!"5".equals(pA) && !"F".equals(pA)) return java.util.Collections.singleton(pA);
      }
    } catch (Throwable t) {
      log("dual3a: dualPhysReqIds erro " + t);
    }
    return orig;
  }

  private static android.graphics.Rect physActiveRect(String pid) {
    synchronized (physRectCache) {
      android.graphics.Rect r = physRectCache.get(pid);
      if (r != null) return r;
      try {
        android.content.Context c = Raw.app();
        if (c != null) {
          android.hardware.camera2.CameraManager cm = (android.hardware.camera2.CameraManager) c.getSystemService("camera");
          if (cm != null) {
            r = cm.getCameraCharacteristics(pid).get(android.hardware.camera2.CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
          }
        }
      } catch (Throwable ignored) {}
      if (r == null) r = new android.graphics.Rect(0, 0, 4080, 3060);
      physRectCache.put(pid, r);
      return r;
    }
  }

  private static android.hardware.camera2.params.MeteringRectangle[] scaleRegions(
      android.hardware.camera2.params.MeteringRectangle[] src, android.graphics.Rect from, android.graphics.Rect to) {
    if (src == null || src.length == 0 || from.equals(to)) return src;
    int fw = Math.max(1, from.width()), fh = Math.max(1, from.height());
    int tw = Math.max(1, to.width()), th = Math.max(1, to.height());
    android.hardware.camera2.params.MeteringRectangle[] out =
        new android.hardware.camera2.params.MeteringRectangle[src.length];
    for (int i = 0; i < src.length; i++) {
      android.hardware.camera2.params.MeteringRectangle m = src[i];
      if (m == null || m.getMeteringWeight() == 0) { out[i] = m; continue; }
      int x = Math.max(0, Math.min(tw - 1, (int) ((long) m.getX() * tw / fw)));
      int y = Math.max(0, Math.min(th - 1, (int) ((long) m.getY() * th / fh)));
      int w = Math.max(1, Math.min(tw - x, (int) ((long) m.getWidth() * tw / fw)));
      int h = Math.max(1, Math.min(th - y, (int) ((long) m.getHeight() * th / fh)));
      out[i] = new android.hardware.camera2.params.MeteringRectangle(x, y, w, h, m.getMeteringWeight());
    }
    return out;
  }

  private static void applyDual3a(CaptureRequest.Builder b) {
    if ((Caps.appMode != 42 && !dualRearAttached) || b == null || prop("debug.clone.dual3a", 1f) == 0f) return;
    boolean dual = isDualRear() || dualRearSessionActive();
    String pA = getDualPhys();
    if ("F".equals(pA)) pA = getDualPhysB();
    if ("F".equals(pA)) return;
    if (!dual && "5".equals(pA)) return;
    try {
      if (dual && prop("debug.clone.dualsel", 0f) != 0f) { dualSelApply(b, pA, getDualPhysB()); return; }
      android.graphics.Rect r0 = physActiveRect("0");
      android.graphics.Rect rA = physActiveRect(pA);
      Integer afMode = b.get(CaptureRequest.CONTROL_AF_MODE);
      if (afMode != null) b.setPhysicalCameraKey(CaptureRequest.CONTROL_AF_MODE, afMode, pA);
      android.hardware.camera2.params.MeteringRectangle[] afReg = b.get(CaptureRequest.CONTROL_AF_REGIONS);
      if (afReg != null) b.setPhysicalCameraKey(CaptureRequest.CONTROL_AF_REGIONS, scaleRegions(afReg, r0, rA), pA);
      Integer afTrig = b.get(CaptureRequest.CONTROL_AF_TRIGGER);
      if (afTrig != null) b.setPhysicalCameraKey(CaptureRequest.CONTROL_AF_TRIGGER, afTrig, pA);
      Integer aeMode = b.get(CaptureRequest.CONTROL_AE_MODE);
      if (aeMode != null) b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_MODE, aeMode, pA);
      android.hardware.camera2.params.MeteringRectangle[] aeReg = b.get(CaptureRequest.CONTROL_AE_REGIONS);
      if (aeReg != null) b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_REGIONS, scaleRegions(aeReg, r0, rA), pA);
      Integer aeEv = b.get(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION);
      if (aeEv != null) b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, aeEv, pA);
      Boolean aeLock = b.get(CaptureRequest.CONTROL_AE_LOCK);
      if (aeLock != null) b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_LOCK, aeLock, pA);
      Integer aeTrig = b.get(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER);
      if (aeTrig != null) b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER, aeTrig, pA);
      if (dual) {
        String pB = getDualPhysB();
        android.util.Range<Integer> fps30 = new android.util.Range<Integer>(30, 30);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, fps30, pA);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_ZOOM_RATIO, Float.valueOf(1.0f), pA);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, fps30, pB);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_ZOOM_RATIO, Float.valueOf(1.0f), pB);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AF_MODE, Integer.valueOf(CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO), pB);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_MODE, Integer.valueOf(CaptureRequest.CONTROL_AE_MODE_ON), pB);
        // a17b: o gatilho de AF do toque (START) tambem chegava na lente da PiP e travava o foco dela
        // (af=FOCUSED_LOCKED preso perto). A PiP nunca recebe START: recebe CANCEL, que destrava o
        // foco continuo; e nunca herda o cadeado de AE nem o precapture. Chave debug.clone.dualpipaf (1 padrao).
        if (prop("debug.clone.dualpipaf", 1f) != 0f) {
          int tB = (afTrig != null && afTrig.intValue() != CaptureRequest.CONTROL_AF_TRIGGER_IDLE)
              ? CaptureRequest.CONTROL_AF_TRIGGER_CANCEL : CaptureRequest.CONTROL_AF_TRIGGER_IDLE;
          b.setPhysicalCameraKey(CaptureRequest.CONTROL_AF_TRIGGER, Integer.valueOf(tB), pB);
          b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_LOCK, Boolean.FALSE, pB);
          b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER, Integer.valueOf(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER_IDLE), pB);
          b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, Integer.valueOf(0), pB);
        }
      }
      int evNow = aeEv != null ? aeEv.intValue() : 0;
      int trigNow = afTrig != null ? afTrig.intValue() : 0;
      if (evNow != dual3aLastEv || trigNow != dual3aLastAfTrig) {
        dual3aLastEv = evNow;
        dual3aLastAfTrig = trigNow;
        String rStr = (afReg != null && afReg.length > 0 && afReg[0] != null) ? afReg[0].toString() : "null";
        log("dual3a: espelhado pA=" + pA + " afMode=" + afMode + " ev=" + evNow + " trig=" + trigNow + " reg=" + rStr);
      }
    } catch (IllegalArgumentException iae) { if (!dual3aLoggedErr) { dual3aLoggedErr = true; log("dual3a: IAE " + iae); }
    } catch (Throwable t) {
      log("dual3a: erro " + t);
    }
  }
  // ---- a19: Gravacao Simultanea (modo dedicado unico) ----
  // Sem PiP e sem arquivo unico: o tipo fica sempre em divisao e o salvamento sempre em arquivos separados.
  // O botao de tipo (que alternava PiP/divisao) passa a alternar a divisao entre empilhada (modo 0 do
  // SecMultiProcessor) e lado a lado (modo 2). Gancho antes dos SecMultiProcessor.changeViewMode em p8/r0 e x8/p.
  // Chave debug.clone.simul (1 padrao; 0 volta ao comportamento do app).
  private static volatile int simulLastView = -1;
  private static volatile long simulFixT = 0;

  /** a19j: orientacao fisica pelo sensor. Retrato (9:16) -> lado a lado; paisagem (16:9) -> empilhado. A decisao
   *  (quando trocar) fica em Giro. */
  private static volatile Boolean simulPortraitAccel;
  private static final Giro simulGiro = new Giro();
  private static volatile Boolean simulLastPortrait;
  private static volatile boolean simulAccelInit;
  private static void simulAccelInit(android.content.Context c) {
    if (simulAccelInit) return;
    simulAccelInit = true;
    try {
      android.hardware.SensorManager sm = (android.hardware.SensorManager) c.getSystemService(android.content.Context.SENSOR_SERVICE);
      if (sm == null) return;
      android.hardware.Sensor s = sm.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY);   // sem os trancos da mao
      if (s == null) s = sm.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER);
      if (s == null) return;
      sm.registerListener(new android.hardware.SensorEventListener() {
        public void onSensorChanged(android.hardware.SensorEvent e) {
          boolean mudou = simulGiro.ler(e.values[0], e.values[1], e.values[2], e.timestamp / 1000000L);
          simulPortraitAccel = simulGiro.retrato();
          if (mudou && Caps.appMode == 42 && lastCam instanceof android.app.Activity) {
            simulResize((android.app.Activity) lastCam, simulLastView);
          }
        }
        public void onAccuracyChanged(android.hardware.Sensor sensor, int accuracy) { }
      }, s, android.hardware.SensorManager.SENSOR_DELAY_GAME);
    } catch (Throwable t) { log("simul: acelerometro indisponivel " + t); }
  }

  public static int dualViewMode(int h) {
    try {
      if (Caps.appMode != 42 || prop("debug.clone.simul", 1f) == 0f) { simulLastView = -1; return h; }
      // divisao nao e mais escolhida pelo usuario. O modo 2 do SecMultiProcessor da:
      //   retrato  -> lado a lado (9:16 cada)
      //   paisagem -> empilhado  (16:9 cada)
      int r = 2;
      simulLastView = r;
      simulFix();
      log("simul: viewMode fixo " + h + " -> 2 (" + (simulPortraitAccel == null ? "?" : simulPortraitAccel ? "retrato" : "paisagem") + ")");
      return r;
    } catch (Throwable t) { log("simul: erro viewMode " + t); return h; }
  }

  /** Gancho no inicio de SecMultiProcessor.setPaddingOfSplitPreview: na divisao, encolhe cada metade para a
   *  proporcao do quadro (9:16 em pe) e assim as duas imagens aparecem inteiras, sem corte. A janela de previa e
   *  9:16: lado a lado cada metade e 9:32 -> 25% em cima e embaixo; empilhada cada metade e 9:8 -> 25% dos lados.
   *  Chave debug.clone.simulfit (1 padrao). */
  public static float[] simulPad(Object proc, int id, float l, float t, float r, float b) {
    float[] o = { l, t, r, b };
    try {
      if (Caps.appMode != 42 || prop("debug.clone.simul", 1f) == 0f || prop("debug.clone.simulfit", 1f) == 0f || prop("debug.clone.simulsize", 1f) != 0f) return o;
      int v = simulLastView;
      float k = prop("debug.clone.simulpad", 0.25f);
      if (v == 2) { o[1] = Math.min(t + k, 0.49f); o[3] = Math.min(b + k, 0.49f); }
      else if (v == 0) { o[0] = Math.min(l + k, 0.49f); o[2] = Math.min(r + k, 0.49f); }
    } catch (Throwable e) { }
    return o;
  }
  // a19d: corrige a posicao das metades no buffer quando ele muda de tamanho.
  // Modo 2 (empilhado): id0 em cima (pos=0.0), id1 embaixo (pos=0.5).
  // Modo 0 (lado a lado): id0 esquerda (pos=0.0), id1 direita (pos=0.5).
  public static void simulIn(Object tex, int id) {
    if (tex != null) log("simul: entrada id" + id + " tex=" + System.identityHashCode(tex));
  }
  // a19i: o app cria as SurfaceTexture de entrada com setDefaultBufferSize baseado no estado atual.
  // Na primeira entrada o tamanho e o correto; ao reentrar, depois de mexermos na previa, ele pode
  // recalcular com outra proporcao. Fixa o primeiro tamanho visto para todas as entradas seguintes.
  private static int[] simulTexOrig;
  public static void simulTexFixed(Object tex, int w, int h) {
    try {
      if (Caps.appMode != 42 || prop("debug.clone.simul", 1f) == 0f || prop("debug.clone.simultex", 0f) == 0f) return;
      if (simulTexOrig == null) {
        simulTexOrig = new int[] { w, h };
        log("simul: tex original " + w + "x" + h);
      } else if (simulTexOrig[0] != w || simulTexOrig[1] != h) {
        tex.getClass().getMethod("setDefaultBufferSize", int.class, int.class).invoke(tex, simulTexOrig[0], simulTexOrig[1]);
        log("simul: tex corrigida " + w + "x" + h + " -> " + simulTexOrig[0] + "x" + simulTexOrig[1]);
      }
    } catch (Throwable t) { log("simul: erro tex " + t); }
  }
  // a19j: nao interfere na posicao: o botao de setas do app troca video 1 e video 2 de lugar.
  public static float simulPos(Object proc, int id, float pos) { return pos; }
  // a19b: a margem (setPaddingOfSplitPreview) nao muda o recorte, so encolhe a area de desenho -> imagem esticada.
  // Agora a propria janela de previa (a SurfaceView onde o SecMultiProcessor desenha) muda de tamanho para cada
  // metade ficar exatamente 9:16: lado a lado = largura total x (largura/2*16/9); empilhada = (altura/2*9/16) x altura
  // total. Centralizada na area original. Chave debug.clone.simulsize (1 padrao).
  private static android.view.View simulSv;
  private static int[] simulSvOrig;   // largura, altura, margem esquerda, margem de cima (LayoutParams originais)
  private static String simulSvLog = "";
  private static int[] simulBufOrig;
  private static android.animation.ValueAnimator simulAnim;
  private static String simulGeoKey;
  private static final int[] simulSvSet = { Integer.MIN_VALUE, Integer.MIN_VALUE };

  private static void svFind(android.view.View v, java.util.List<android.view.View> out) {
    if (v instanceof android.view.SurfaceView || v instanceof android.view.TextureView) out.add(v);
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) svFind(g.getChildAt(i), out);
    }
  }

  private static volatile boolean simulBlurActive, simulAnimBusy, simulOutPending;
  private static long simulBlurStartAt;
  private static java.lang.ref.WeakReference<Object> simulPalRef;
  private static final android.os.Handler simulBlurH = new android.os.Handler(android.os.Looper.getMainLooper());
  private static Runnable simulBlurSafety;
  private static void simulOverlayHideNow() {
    simulBlurActive = false; simulAnimBusy = false; simulOutPending = false;
    if (simulBlurSafety != null) simulBlurH.removeCallbacks(simulBlurSafety);
    final Object pal = simulPalRef == null ? null : simulPalRef.get();
    simulPalRef = null;
    if (pal != null) {
      simulBlurH.post(new Runnable() { public void run() {
        try { pal.getClass().getMethod("n").invoke(pal); } catch (Throwable ignored) {}
      }});
    }
  }
  private static void simulBlurStart(android.app.Activity a) {
    try {
      if (simulBlurSafety == null) {
        simulBlurSafety = new Runnable() { public void run() { simulOverlayHideNow(); }};
      }
      simulBlurH.removeCallbacks(simulBlurSafety);
      simulBlurH.postDelayed(simulBlurSafety, 1600L);
      if (simulBlurActive) return;
      Object lmv = a.getClass().getMethod("F").invoke(a);
      Object pal = lmv.getClass().getMethod("getPreviewAnimationLayerManager").invoke(lmv);
      if (pal == null || ((Boolean) pal.getClass().getMethod("p").invoke(pal)).booleanValue()) return;
      Class<?> r1 = Class.forName("l9.r1");
      Object cb = java.lang.reflect.Proxy.newProxyInstance(r1.getClassLoader(), new Class<?>[] { r1 },
          new java.lang.reflect.InvocationHandler() {
            public Object invoke(Object p, java.lang.reflect.Method m, Object[] args) { return null; }
          });
      Class<?> n1 = Class.forName("l9.n1");
      Object pc = n1.getMethod("valueOf", String.class).invoke(null, "PREVIEW_CHANGE");
      Object st = a.getClass().getField("j").get(a);
      Class<?> a2 = Class.forName("l9.a2");
      Object a2v = a2.getMethod("j", int.class).invoke(null, sget(st, fenum("CAMCORDER_RESOLUTION")));
      Object vb = a.getClass().getField("f").get(a);
      Object rect = vb.getClass().getMethod("j", a2).invoke(vb, a2v);
      pal.getClass().getMethod("v", n1, r1, android.graphics.Rect.class).invoke(pal, pc, cb, rect);
      simulPalRef = new java.lang.ref.WeakReference<Object>(pal);
      simulBlurActive = true;
      simulBlurStartAt = android.os.SystemClock.uptimeMillis();
    } catch (Throwable t) { simulBlurActive = false; log("simul: erro blur rotacao " + t); }
  }
  private static void simulBlurMaybeEnd() {
    if (!simulBlurActive || simulAnimBusy || simulOutPending) return;
    long minMs = (long) prop("debug.clone.simulblurms", 750f);
    long rem = minMs - (android.os.SystemClock.uptimeMillis() - simulBlurStartAt);
    if (rem > 0L) {
      simulBlurH.postDelayed(new Runnable() { public void run() { simulBlurMaybeEnd(); } }, rem);
      return;
    }
    simulOverlayHideNow();
  }
  static void simulResize(final android.app.Activity a, final int mode) {
    a.runOnUiThread(new Runnable() { public void run() { simulResizeUi(a, mode); }});
  }

  /** a19d: geometria que leva a orientacao em conta.
   *  O compositor desenha num buffer (originalmente 1920x1080) e divide ESSE buffer: modo 2 = metades empilhadas no
   *  buffer, modo 0 = metades lado a lado no buffer. Dentro do buffer cada quadro de lente e sempre 16:9 deitado
   *  (em retrato o SurfaceFlinger gira o buffer 90 graus; em paisagem usa sem girar). Entao:
   *   - buffer: modo 2 = L x 2S, modo 0 = 2L x S  -> cada metade L x S (16:9, sem esticar);
   *   - view: mesma proporcao do buffer como ele aparece na tela (retrato: altura/largura trocadas). */
  static void simulResizeUi(android.app.Activity a, int mode) {
    try {
      java.util.ArrayList<android.view.View> l = new java.util.ArrayList<android.view.View>();
      svFind(a.getWindow().getDecorView(), l);
      android.view.View best = null; long area = 0;
      StringBuilder sb = new StringBuilder();
      for (android.view.View v : l) {
        sb.append(v.getClass().getName()).append(' ').append(v.getWidth()).append('x').append(v.getHeight())
          .append(v.getVisibility() == 0 ? "" : " oculto").append("; ");
        long ar = (long) v.getWidth() * v.getHeight();
        if (v.getVisibility() == 0 && ar > area) { area = ar; best = v; }
      }
      if (!sb.toString().equals(simulSvLog)) { simulSvLog = sb.toString(); log("simul: superficies " + sb); }
      if (best == null) return;
      simulAccelInit(a);
      int rot = a.getWindowManager().getDefaultDisplay().getRotation();
      boolean displayPortrait = rot == android.view.Surface.ROTATION_0 || rot == android.view.Surface.ROTATION_180;
      // Tela que gira junto com o aparelho: o layout segue a tela (uma troca so). Tela travada: o sensor.
      // debug.clone.simultela=0 volta a seguir o sensor mesmo com a tela girando.
      Boolean acc = prop("debug.clone.simulaccel", 1f) != 0f ? simulPortraitAccel : null;
      int pedido = prop("debug.clone.simultela", 1f) != 0f ? a.getRequestedOrientation() : 1;
      boolean portrait = Giro.previaEmPe(displayPortrait, pedido, acc);
      Boolean lastP = simulLastPortrait;
      boolean rotChanged = mode >= 0 && lastP != null && lastP.booleanValue() != portrait;
      simulLastPortrait = portrait;
      android.view.ViewGroup.LayoutParams lp = best.getLayoutParams();
      android.view.ViewGroup.MarginLayoutParams mp = lp instanceof android.view.ViewGroup.MarginLayoutParams ? (android.view.ViewGroup.MarginLayoutParams) lp : null;
      if (mode < 0) {
        simulOverlayHideNow();
        if (simulAnim != null) simulAnim.cancel();
        boolean exited = simulSv != best || simulSvOrig == null
            || best.getWidth() != simulSvSet[0] || best.getHeight() != simulSvSet[1];
        if (exited) {
          log("simul: previa ja ajustada pelo app, nada a desfazer");
          return;
        }
      }
      // o app mexeu na previa (girou a tela, trocou de modo) ou e outra superficie: o tamanho atual vira a "original"
      boolean animBusy = simulAnim != null && simulAnim.isRunning();
      boolean appChanged = !animBusy && (lp.width != simulSvSet[0] || lp.height != simulSvSet[1]);
      if (mode >= 0 && (simulSv != best || simulSvOrig == null || appChanged)) {
        simulSv = best;
        int ow = lp.width > 0 ? lp.width : best.getWidth(), oh = lp.height > 0 ? lp.height : best.getHeight();
        simulSvOrig = new int[] { ow, oh, mp == null ? 0 : mp.leftMargin, mp == null ? 0 : mp.topMargin, lp.width, lp.height };
      }
      int W = simulSvOrig[0], H = simulSvOrig[1];
      // buffer
      android.view.SurfaceHolder sh = best instanceof android.view.SurfaceView ? ((android.view.SurfaceView) best).getHolder() : null;
      // a19h: a19b/a19c foram verificados em retrato com o buffer original 1920x1080 (so a view mudava).
      // O a19d passou a trocar o buffer para corrigir paisagem e desde entao o retrato distorce.
      // Por padrao so troca o buffer em paisagem; em retrato mantem o original.
      boolean useBuf = sh != null && prop("debug.clone.simulbuf", 0f) != 0f
          && (!portrait || prop("debug.clone.simulbufport", 0f) != 0f);
      if (useBuf && simulBufOrig == null) {
        android.graphics.Rect fr = sh.getSurfaceFrame();
        if (fr != null && fr.width() > 0) simulBufOrig = new int[] { fr.width(), fr.height() };
      }
      int L = 1920, S = 1080;
      if (simulBufOrig != null) { L = Math.max(simulBufOrig[0], simulBufOrig[1]); S = Math.min(simulBufOrig[0], simulBufOrig[1]); }
      int bw = mode == 2 ? L : 2 * L, bh = mode == 2 ? 2 * S : S;
      // proporcao (largura/altura) na tela
      float ar = portrait ? (float) bh / bw : (float) bw / bh;
      int w, h;
      if (mode < 0) { w = simulSvOrig[4]; h = simulSvOrig[5]; }
      else {
        w = W; h = Math.round(W / ar);
        if (h > H) { h = H; w = Math.round(H * ar); }
      }
      String key = rot + "/" + mode + "/" + w + "x" + h + "/" + W + "x" + H;
      boolean same = !appChanged && key.equals(simulGeoKey);
      if (!same && mode < 0) {
        if (simulAnim != null) simulAnim.cancel();
        lp.width = w; lp.height = h;
        simulSvSet[0] = w; simulSvSet[1] = h;
        if (mp != null) { mp.leftMargin = simulSvOrig[2]; mp.topMargin = simulSvOrig[3]; }
        best.setLayoutParams(lp);
        simulGeoKey = null;
        log("simul: previa restaurada " + (lp.width) + "x" + (lp.height));
      } else if (!same) {
        final android.view.View fv = best;
        final android.view.ViewGroup.LayoutParams flp = lp;
        final android.view.ViewGroup.MarginLayoutParams fmp = mp;
        final int fw0 = lp.width > 0 ? lp.width : W, fh0 = lp.height > 0 ? lp.height : H;
        final int fl0 = mp == null ? 0 : mp.leftMargin, ft0 = mp == null ? 0 : mp.topMargin;
        final int fl1 = simulSvOrig[2] + (mode < 0 ? 0 : (W - w) / 2), ft1 = simulSvOrig[3] + (mode < 0 ? 0 : (H - h) / 2);
        final int fw1 = w, fh1 = h;
        simulSvSet[0] = w; simulSvSet[1] = h;
        simulGeoKey = mode < 0 ? null : key;
        if (fw0 == fw1 && fh0 == fh1 && fl0 == fl1 && ft0 == ft1) {
          simulBlurMaybeEnd();
        } else {
          // sem animacao ao girar (pedido do Ique, 24/12). debug.clone.simulblur=1 volta o desfoque de transicao.
          if (mode >= 0 && rotChanged && prop("debug.clone.simulblur", 0f) != 0f) simulBlurStart(a);
          if (simulAnim != null) { simulAnim.cancel(); simulAnim = null; }
          simulAnimBusy = false;
          flp.width = fw1; flp.height = fh1;
          if (fmp != null) { fmp.leftMargin = fl1; fmp.topMargin = ft1; }
          fv.setLayoutParams(flp);
          log("simul: previa " + (portrait ? "retrato" : "paisagem") + " rot=" + rot + " area " + W + "x" + H + " -> "
              + (mode < 0 ? "original" : w + "x" + h) + " (divisao " + (mode == 2 ? "2" : mode == 0 ? "0" : "-") + ")");
          if (mode >= 0 && useBuf) simulOutResend(bw, bh);
          simulBlurMaybeEnd();
        }
      }
      if (!useBuf) {
        // voltou para retrato com o buffer ainda modificado pela paisagem: devolve ao original
        if (simulBufOrig != null) simulBufRestore(best);
      } else if (mode < 0) simulBufRestore(best);
      else {
        android.graphics.Rect fr = sh.getSurfaceFrame();
        if (fr == null || fr.width() != bw || fr.height() != bh) {
          sh.setFixedSize(bw, bh);
          log("simul: buffer " + (fr == null ? "?" : fr.width() + "x" + fr.height()) + " -> " + bw + "x" + bh);
          simulOutResend(bw, bh);
        }
      }
      if (mode >= 0) simulDiag();
    } catch (Throwable t) { log("simul: erro redimensionar " + t); }
  }

  // a19d: o compositor so le o tamanho do buffer quando recebe a superficie de saida (log "setPreviewSize").
  // Guarda a ultima superficie/tipo para reenviar depois de trocar o tamanho do buffer.
  private static java.lang.ref.WeakReference<Object> simulOutProc;
  private static java.lang.ref.WeakReference<android.view.Surface> simulOutSurf;
  private static int simulOutType;
  private static volatile boolean simulOutBusy;
  public static void simulOut(Object proc, android.view.Surface s, int type) {
    if (simulOutBusy) return;
    simulOutProc = new java.lang.ref.WeakReference<Object>(proc);
    simulOutSurf = new java.lang.ref.WeakReference<android.view.Surface>(s);
    simulOutType = type;
  }
  private static volatile int simulOutGen;
  private static void simulOutResend(final int bw, final int bh) {
    if (prop("debug.clone.simulreout", 1f) == 0f) return;
    final int gen = ++simulOutGen;
    simulOutPending = true;
    new Thread(new Runnable() { public void run() {
      try {
        Thread.sleep((long) prop("debug.clone.simulreoutms", 350f));
        if (gen != simulOutGen) return;
        Object p = simulOutProc == null ? null : simulOutProc.get();
        android.view.Surface s = simulOutSurf == null ? null : simulOutSurf.get();
        if (p == null || s == null || !s.isValid()) { log("simul: sem superficie de saida para reenviar"); return; }
        simulOutBusy = true;
        try {
          p.getClass().getMethod("setOutputSurface", android.view.Surface.class, int.class).invoke(p, s, simulOutType);
        } finally { simulOutBusy = false; }
        log("simul: saida reenviada ao compositor (" + bw + "x" + bh + ", tipo " + simulOutType + ")");
      } catch (Throwable t) { log("simul: erro reenviar saida " + t); }
      finally {
        if (gen == simulOutGen) {
          simulBlurH.postDelayed(new Runnable() { public void run() {
            if (gen == simulOutGen) { simulOutPending = false; simulBlurMaybeEnd(); }
          }}, 80L);
        }
      }
    }}, "simulOut").start();
  }

  // diagnostico temporario: geometria interna do SecMultiProcessor
  private static void simulDiag() {
    try {
      Object p = simulProc == null ? null : simulProc.get();
      if (p == null && simulOutProc != null) p = simulOutProc.get();
      if (p == null) return;
      Class<?> c = p.getClass();
      java.lang.reflect.Method mw = c.getDeclaredMethod("native_getPreviewWindowWidth");
      java.lang.reflect.Method mh = c.getDeclaredMethod("native_getPreviewWindowHeight");
      mw.setAccessible(true); mh.setAccessible(true);
      Object w = mw.invoke(p), h = mh.invoke(p);
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < 2; i++) {
        try {
          java.lang.reflect.Method mp = c.getMethod("getPositionOfSplitPreview", int.class);
          java.lang.reflect.Method mr = c.getMethod("getPaddingOfSplitPreview", int.class);
          sb.append(" id").append(i).append(" pos=").append(mp.invoke(p, i)).append(" pad=").append(mr.invoke(p, i)).append(';');
        } catch (Throwable t) { sb.append(" id").append(i).append(" erro=").append(t); }
      }
      log("simul: diag janelaInterna=" + w + "x" + h + sb);
    } catch (Throwable t) { log("simul: diag erro " + t); }
  }

  private static void simulBufRestore(android.view.View v) {
    try {
      if (simulBufOrig != null && v instanceof android.view.SurfaceView) {
        ((android.view.SurfaceView) v).getHolder().setFixedSize(simulBufOrig[0], simulBufOrig[1]);
        simulOutResend(simulBufOrig[0], simulBufOrig[1]);
        log("simul: buffer devolvido " + simulBufOrig[0] + "x" + simulBufOrig[1]);
      }
    } catch (Throwable t) { log("simul: erro buffer " + t); }
    simulBufOrig = null; simulGeoKey = null;
  }
  /** Logo depois do changeViewMode: aplica o encaixe nas duas metades (ids 0 e 1). */
  public static void simulPadNow(Object proc) {
    try {
      if (proc == null || Caps.appMode != 42 || prop("debug.clone.simul", 1f) == 0f) return;
      if (prop("debug.clone.simulsize", 1f) != 0f && lastCam instanceof android.app.Activity) {
        simulProc = new java.lang.ref.WeakReference<Object>(proc);
        simulResize((android.app.Activity) lastCam, simulLastView);
        simulBtnHook();
        return;
      }
      java.lang.reflect.Method m = proc.getClass().getMethod("setPaddingOfSplitPreview", int.class, float.class, float.class, float.class, float.class);
      simulProc = new java.lang.ref.WeakReference<Object>(proc);
      for (int id = 0; id < 2; id++) m.invoke(proc, id, 0f, 0f, 0f, 0f);
      simulBtnHook();
      log("simul: encaixe aplicado (divisao " + (simulLastView == 2 ? "lado a lado" : "empilhada") + ")");
    } catch (Throwable e) { log("simul: erro encaixe " + e); }
  }

  // a19j: o botao de setas volta a ser o do app (trocar lentes / trocar a posicao dos videos).
  // Nao ha mais botao de alternar divisao nem icone proprio. Este laco so mantem a geometria.
  private static volatile java.lang.ref.WeakReference<Object> simulProc = new java.lang.ref.WeakReference<Object>(null);
  private static volatile boolean simulBtnLoop = false;
  // O app mexeu na previa (a tela girou): ajusta ANTES de desenhar. Ajustar depois mostrava um quadro com a previa
  // em tela cheia e esticada, um "flash" a cada giro.
  private static final android.view.ViewTreeObserver.OnPreDrawListener simulAntes = new android.view.ViewTreeObserver.OnPreDrawListener() {
    private int seguidos;   // nunca segura mais de 2 quadros: segurar sempre congelaria a tela
    public boolean onPreDraw() {
      android.view.View sv = simulSv;
      android.view.ViewGroup.LayoutParams lp = sv == null ? null : sv.getLayoutParams();
      if (lp == null || Caps.appMode != 42 || !(lastCam instanceof android.app.Activity) || seguidos >= 2
          || (lp.width == simulSvSet[0] && lp.height == simulSvSet[1])) { seguidos = 0; return true; }
      int w = lp.width, h = lp.height;
      simulResizeUi((android.app.Activity) lastCam, simulLastView);
      if (lp.width == w && lp.height == h) { seguidos = 0; return true; }
      seguidos++;
      return false;
    }
  };

  private static void simulSetVisById(android.view.View root, String idName, int vis) {
    try {
      int id = root.getResources().getIdentifier(idName, "id", root.getContext().getPackageName());
      if (id != 0) {
        android.view.View v = root.findViewById(id);
        if (v != null && v.getVisibility() != vis) v.setVisibility(vis);
      }
    } catch (Throwable ignored) {}
  }
  private static void simulHideDesc(android.view.View v, String d) {
    if (v == null) return;
    if (d.equals(String.valueOf(v.getContentDescription()))) {
      if (v.getVisibility() != android.view.View.GONE) v.setVisibility(android.view.View.GONE);
      android.view.ViewParent p = v.getParent();
      if (p instanceof android.view.ViewGroup) {
        android.view.ViewGroup pg = (android.view.ViewGroup) p;
        if (pg.getWidth() > 0 && pg.getWidth() < 500 && pg.getHeight() < 500 && pg.getChildCount() <= 2 && pg.getVisibility() != android.view.View.GONE) {
          pg.setVisibility(android.view.View.GONE);
        }
      }
      return;
    }
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) simulHideDesc(g.getChildAt(i), d);
    }
  }

  private static void simulBtnHook() {
    if (simulBtnLoop || prop("debug.clone.simulbtn", 1f) == 0f) return;
    final Object cam = lastCam;
    if (!(cam instanceof android.app.Activity)) return;
    simulBtnLoop = true;
    final android.app.Activity a = (android.app.Activity) cam;
    simulAccelInit(a);
    a.runOnUiThread(new Runnable() { public void run() {
      try {
        a.getWindow().getDecorView().getViewTreeObserver().removeOnPreDrawListener(simulAntes);
        if (Caps.appMode != 42 || lastCam != a || prop("debug.clone.simul", 1f) == 0f) {
          simulBtnLoop = false;
          simulLastPortrait = null;
          if (simulSv != null && simulSvOrig != null && lastCam == a) { simulResize(a, -1); }
          if (Caps.appMode != 0) simulSetVisById(a.getWindow().getDecorView(), "quick_setting_list_area", android.view.View.VISIBLE);
          simulSv = null; simulSvOrig = null; return;
        }
        a.getWindow().getDecorView().getViewTreeObserver().addOnPreDrawListener(simulAntes);
        simulHideDesc(a.getWindow().getDecorView(), "Controles r\u00e1pidos");
        simulSetVisById(a.getWindow().getDecorView(), "quick_setting_list_area", android.view.View.GONE);
        simulEnsure("DUAL_RECORDING_V2_SAVE_OPTION_MULTI_FILE");
        if (prop("debug.clone.simulsize", 1f) != 0f) simulResizeUi(a, simulLastView);
        a.getWindow().getDecorView().postDelayed(this, 700);
      } catch (Throwable t) { simulBtnLoop = false; log("simul: erro lint " + t); }
    }});
  }

  /** Devolve o tipo para divisao e o salvamento para arquivos separados (comandos do proprio app). */
  private static void simulFix() {
    long now = System.currentTimeMillis();
    if (now - simulFixT < 800) return;
    simulFixT = now;
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
      simulEnsure("DUAL_RECORDING_V2_TYPE_SPLIT");
      simulEnsure("DUAL_RECORDING_V2_SAVE_OPTION_MULTI_FILE");
    }}, 150);
  }

  /** Se a configuracao do comando nao estiver no valor dele, executa o comando como o painel faz. */
  @SuppressWarnings({"rawtypes", "unchecked"})
  private static void simulEnsure(String cmdName) {
    try {
      Object st = stRef.get();
      Object cam = lastCam;
      if (st == null || cam == null) { log("simul: sem estado para " + cmdName); return; }
      Class r = Class.forName("d8.r"), j0 = Class.forName("l9.j0"), d9j = Class.forName("d9.j");
      Object cmd = Enum.valueOf(j0, cmdName);
      Object f = r.getMethod("c", j0).invoke(null, cmd);
      int v = ((Integer) r.getMethod("d", j0).invoke(null, cmd)).intValue();
      int cur = f == null ? -999 : sget(st, f);
      if (cur == v) return;
      Object l = dfield(cam, "l");
      Object x = Class.forName("d8.q").getMethod("a", d9j, Object.class, j0)
          .invoke(null, l, Enum.valueOf(j0, "QUICK_SETTING_MENU"), cmd);
      Object res = x.getClass().getMethod("a").invoke(x);
      log("simul: " + f + " " + cur + " -> " + v + " (comando " + cmdName + " = " + res + ")");
    } catch (Throwable t) { log("simul: erro comando " + cmdName + " " + t); }
  }

  // ---- a18: foco/exposicao/trava separados por lente na Gravacao Dupla com 2 traseiras ----
  // Um botao na tela escolhe qual lente o toque controla (0 = tela cheia/pA, 1 = PiP/pB). A lente escolhida
  // segue o que o app pede (toque, cadeado, barra de EV); a outra fica congelada no ultimo estado dela
  // (mesmo modo de AF sem gatilho, mesmas regioes, mesmo EV, mesma trava). Logo depois da troca, a lente nova
  // continua no proprio estado salvo ate o usuario mexer (tocar/travar/EV), porque a interface do app ainda
  // mostra o estado da lente anterior. Chave debug.clone.dualsel (1 padrao; 0 volta ao a17b).
  static final class Lens3a {
    Integer afMode; android.hardware.camera2.params.MeteringRectangle[] afReg, aeReg; Integer ev; Boolean aeLock;
  }
  private static volatile int dualSel = 0;
  private static final Lens3a[] dualSt = new Lens3a[2];
  private static final String[] dualStIds = new String[2];
  private static volatile String dualBaseKey = null;   // null = lente escolhida segue o app; "PENDENTE" = capturar base
  private static volatile String dualSelLog = "";
  private static final java.util.concurrent.ConcurrentHashMap<String, Float> dualFd = new java.util.concurrent.ConcurrentHashMap<String, Float>();
  private static volatile long dualTrigT = 0;
  private static final String[] dualHoldLog = new String[2];

  private static String rk(android.hardware.camera2.params.MeteringRectangle[] m) {
    if (m == null) return "-";
    StringBuilder sb = new StringBuilder();
    for (android.hardware.camera2.params.MeteringRectangle x : m) sb.append(x).append(';');
    return sb.toString();
  }

  static String lensName(String pid) {
    if ("2".equals(pid)) return "0.6x";
    if ("5".equals(pid)) return "1x";
    if ("6".equals(pid)) return "3x";
    if ("7".equals(pid)) return "5x";
    return "p" + pid;
  }

  private static void dualSelApply(CaptureRequest.Builder b, String pA, String pB) {
    String[] ids = { pA, pB };
    synchronized (dualSt) {
      if (!pA.equals(dualStIds[0]) || !pB.equals(dualStIds[1])) {
        dualStIds[0] = pA; dualStIds[1] = pB; dualSt[0] = null; dualSt[1] = null; dualSel = 0; dualBaseKey = null;
        log("dual3a: par de lentes " + lensName(pA) + " + " + lensName(pB) + ", toque controla " + lensName(pA));
      }
    }
    dualBtnEnsure();
    android.graphics.Rect r0 = physActiveRect("0");
    Integer afMode = b.get(CaptureRequest.CONTROL_AF_MODE);
    android.hardware.camera2.params.MeteringRectangle[] afReg = b.get(CaptureRequest.CONTROL_AF_REGIONS);
    android.hardware.camera2.params.MeteringRectangle[] aeReg = b.get(CaptureRequest.CONTROL_AE_REGIONS);
    Integer afTrig = b.get(CaptureRequest.CONTROL_AF_TRIGGER);
    Integer aeEv = b.get(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION);
    Boolean aeLock = b.get(CaptureRequest.CONTROL_AE_LOCK);
    Integer aeTrig = b.get(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER);
    boolean trig = afTrig != null && afTrig.intValue() != CaptureRequest.CONTROL_AF_TRIGGER_IDLE;
    String key = afMode + "|" + rk(afReg) + "|" + rk(aeReg) + "|" + aeEv + "|" + aeLock + "|" + (trig ? afTrig : 0);
    String base = dualBaseKey;
    boolean follow;
    if ("PENDENTE".equals(base)) { dualBaseKey = key; follow = false; }
    else if (base == null) follow = true;
    else if (base.equals(key)) follow = false;
    else { dualBaseKey = null; follow = true; log("dual3a: " + lensName(ids[dualSel]) + " passou a seguir o toque/trava/EV"); }
    int sel = dualSel;
    android.util.Range<Integer> fps30 = new android.util.Range<Integer>(30, 30);
    android.hardware.camera2.params.MeteringRectangle[] none = { new android.hardware.camera2.params.MeteringRectangle(0, 0, 0, 0, 0) };
    for (int i = 0; i < 2; i++) {
      String id = ids[i];
      android.graphics.Rect ri = physActiveRect(id);
      b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, fps30, id);
      b.setPhysicalCameraKey(CaptureRequest.CONTROL_ZOOM_RATIO, Float.valueOf(1.0f), id);
      b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_MODE, Integer.valueOf(CaptureRequest.CONTROL_AE_MODE_ON), id);
      if (i == sel && follow) {
        Lens3a s = new Lens3a();
        s.afMode = afMode; s.afReg = afReg; s.aeReg = aeReg; s.ev = aeEv; s.aeLock = aeLock;
        dualSt[i] = s;
        if (afMode != null) b.setPhysicalCameraKey(CaptureRequest.CONTROL_AF_MODE, afMode, id);
        if (afReg != null) b.setPhysicalCameraKey(CaptureRequest.CONTROL_AF_REGIONS, scaleRegions(afReg, r0, ri), id);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AF_TRIGGER, Integer.valueOf(afTrig != null ? afTrig.intValue() : 0), id);
        if (aeReg != null) b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_REGIONS, scaleRegions(aeReg, r0, ri), id);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, Integer.valueOf(aeEv != null ? aeEv.intValue() : 0), id);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_LOCK, aeLock != null ? aeLock : Boolean.FALSE, id);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER, Integer.valueOf(aeTrig != null ? aeTrig.intValue() : 0), id);
      } else {
        Lens3a s = dualSt[i];
        int am = (s != null && s.afMode != null) ? s.afMode.intValue() : CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO;
        // a18b: o HAL aplica o gatilho de AF da requisicao logica em TODAS as lentes (o AF_TRIGGER fisico e ignorado).
        // Para a lente nao escolhida nao refocar: AF desligado na ultima distancia medida dela. Se ela estava
        // no foco continuo, fica desligada so ~1,5 s depois de cada gatilho; se estava tocada/travada, fica sempre.
        Float fd = dualFd.get(id);
        boolean cont = am == CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO || am == CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE;
        if (trig) dualTrigT = System.currentTimeMillis();
        boolean hold = fd != null && prop("debug.clone.dualfreeze", 2f) >= 1f
            && (!cont || System.currentTimeMillis() - dualTrigT < 1500);
        if (hold) {
          am = CaptureRequest.CONTROL_AF_MODE_OFF;
          b.setPhysicalCameraKey(CaptureRequest.LENS_FOCUS_DISTANCE, fd, id);
          // a lente "principal" do HAL (pA) segue a requisicao logica, nao as chaves fisicas
          if (i == 0 && prop("debug.clone.dualfreeze", 2f) >= 2f) {
            b.set(CaptureRequest.CONTROL_AF_MODE, Integer.valueOf(CaptureRequest.CONTROL_AF_MODE_OFF));
            b.set(CaptureRequest.LENS_FOCUS_DISTANCE, fd);
          }
        }
        String hk = id + ":" + hold;
        if (!hk.equals(dualHoldLog[i])) { dualHoldLog[i] = hk; log("dual3a: " + lensName(id) + (hold ? " congelada em " + fd + "D" : " livre (modo " + am + ")")); }
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AF_MODE, Integer.valueOf(am), id);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AF_REGIONS, (s != null && s.afReg != null) ? scaleRegions(s.afReg, r0, ri) : none, id);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AF_TRIGGER, Integer.valueOf(CaptureRequest.CONTROL_AF_TRIGGER_IDLE), id);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_REGIONS, (s != null && s.aeReg != null) ? scaleRegions(s.aeReg, r0, ri) : none, id);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, Integer.valueOf((s != null && s.ev != null) ? s.ev.intValue() : 0), id);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_LOCK, (s != null && s.aeLock != null) ? s.aeLock : Boolean.FALSE, id);
        b.setPhysicalCameraKey(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER, Integer.valueOf(CaptureRequest.CONTROL_AE_PRECAPTURE_TRIGGER_IDLE), id);
      }
    }
    String lg = "sel=" + lensName(ids[sel]) + " segue=" + follow + " afMode=" + afMode + " ev=" + aeEv + " trava=" + aeLock + " trig=" + (trig ? afTrig : 0)
        + " reg=" + ((afReg != null && afReg.length > 0) ? afReg[0] : "null");
    if (!lg.equals(dualSelLog)) { dualSelLog = lg; log("dual3a: " + lg); }
  }

  public static void dualSelToggle() {
    synchronized (dualSt) {
      dualSel = 1 - dualSel;
      dualBaseKey = "PENDENTE";
    }
    log("dual3a: botao -> toque controla agora " + lensName(dualStIds[dualSel]) + (dualSel == 1 ? " (PiP)" : " (tela cheia)"));
  }

  private static volatile android.widget.TextView dualBtn;
  private static volatile boolean dualBtnPosting = false;

  private static void dualBtnLabel(android.widget.TextView t) {
    String id = dualStIds[dualSel];
    t.setText("AF/AE  " + lensName(id == null ? "" : id) + (dualSel == 1 ? "  (PiP)" : ""));
    t.setTextColor(dualSel == 1 ? 0xFFFFD400 : 0xFFFFFFFF);
  }

  private static void dualBtnEnsure() {
    if (prop("debug.clone.dualselbtn", 1f) == 0f) return;
    final Object cam = lastCam;
    if (!(cam instanceof android.app.Activity)) return;
    android.widget.TextView cur = dualBtn;
    if ((cur != null && cur.isAttachedToWindow() && cur.getContext() == cam) || dualBtnPosting) return;
    dualBtnPosting = true;
    final android.app.Activity a = (android.app.Activity) cam;
    a.runOnUiThread(new Runnable() { public void run() {
      try {
        android.widget.TextView old = dualBtn;
        if (old != null && old.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) old.getParent()).removeView(old);
        final android.widget.TextView t = new android.widget.TextView(a);
        float d = a.getResources().getDisplayMetrics().density;
        int sh = a.getResources().getDisplayMetrics().heightPixels;
        t.setTextSize(14f);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setPadding((int) (14 * d), (int) (8 * d), (int) (14 * d), (int) (8 * d));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0x99000000); bg.setCornerRadius(20 * d);
        t.setBackground(bg);
        dualBtnLabel(t);
        t.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) {
          dualSelToggle(); dualBtnLabel(t);
        }});
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(-2, -2,
            android.view.Gravity.TOP | android.view.Gravity.END);
        lp.topMargin = (int) (sh * prop("debug.clone.dualselbtny", 0.20f));
        lp.rightMargin = (int) (16 * d);
        ((android.view.ViewGroup) a.getWindow().getDecorView()).addView(t, lp);
        dualBtn = t;
        log("dual3a: botao AF/AE criado");
        t.postDelayed(new Runnable() { public void run() {
          if (Caps.appMode != 42 || !isDualRear() || lastCam != a || prop("debug.clone.dualsel", 0f) == 0f) {
            if (t.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) t.getParent()).removeView(t);
            if (dualBtn == t) dualBtn = null;
            log("dual3a: botao AF/AE removido");
            return;
          }
          dualBtnLabel(t);
          t.postDelayed(this, 500);
        }}, 500);
      } catch (Throwable e) { log("dual3a: erro botao " + e); }
      finally { dualBtnPosting = false; }
    }});
  }

  /** Gancho em fd/g.q1() (modo Gravacao Dupla): o app desliga a interface de AE/AF do toque (supportUiSet=[NONE]),
   *  entao tocar na tela nao fazia nada. Devolve o mesmo conjunto do modo Video (circulo, cadeado, barra de EV).
   *  Chave debug.clone.dual3aui (1 padrao; 0 volta ao NONE do app). */
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static java.util.EnumSet dualAeAfUi(java.util.EnumSet orig) {
    try {
      if (prop("debug.clone.dual3aui", 1f) == 0f || prop("debug.clone.dual3a", 1f) == 0f) return orig;
      Class c = Class.forName("l9.x1");
      java.util.EnumSet r = java.util.EnumSet.of(Enum.valueOf(c, "CIRCLE"), Enum.valueOf(c, "LOCK_BUTTON"), Enum.valueOf(c, "EV_SLIDER"));
      log("dual3a: interface de toque AE/AF ligada na Gravacao Dupla " + orig + " -> " + r);
      return r;
    } catch (Throwable t) { log("dual3a: erro interface " + t); return orig; }
  }

  // ---- Prova do AF/AE por lente fisica (chamado em CamDevicePrevCaptureCallback.onCaptureCompleted) ----
  // Loga, so quando muda, o estado de AF, a distancia de foco (dioptrias) e a exposicao de cada lente fisica da
  // Gravacao Dupla. Serve para ver se o toque na tela move o foco/exposicao da lente principal (pA).
  private static final java.util.HashMap<String, String> dual3aResLast = new java.util.HashMap<String, String>();
  private static long dual3aResT = 0;
  public static void dual3aResult(android.hardware.camera2.TotalCaptureResult r) {
    guardaOk();
    try {
      boolean pro = r != null && proCru();
      if (r != null && (pro || Caps.appMode == 0 && isoPedido() == 0 && exposureNs() == 0)) {   // exposicao que a previa esta usando: completa o valor automatico na foto
        Integer ae = r.get(android.hardware.camera2.CaptureResult.CONTROL_AE_MODE);
        Long pe = r.get(android.hardware.camera2.CaptureResult.SENSOR_EXPOSURE_TIME);
        Integer pi = r.get(android.hardware.camera2.CaptureResult.SENSOR_SENSITIVITY);
        if (pe != null && pi != null && (!pro || ae == null || ae != CaptureRequest.CONTROL_AE_MODE_OFF)) {
          seenNs = pe;
          seenIso = pi;
          Integer ev = r.get(android.hardware.camera2.CaptureResult.CONTROL_AE_EXPOSURE_COMPENSATION);
          seenEv = ev == null ? 0 : ev;
          if (!medido) { medido = true; if (pro) manualResend(); }   // 1a medicao: remonta a previa do Pro com o manual
        }
      }
      if (r != null) { dofFeed(r); wbSeen(r); noiteVisto(r); bktVisto(); }
      if (r != null && (Caps.appMode == 0 || Caps.appMode == 1) && prop("debug.clone.reqlog", 0f) != 0f) {   // 1 = video
        Float fd = r.get(android.hardware.camera2.CaptureResult.LENS_FOCUS_DISTANCE);
        Integer am = r.get(android.hardware.camera2.CaptureResult.CONTROL_AF_MODE);
        String s = "af=" + am + " dist=" + (fd == null ? "?" : String.valueOf(Math.round(fd * 10f) / 10f))
            + " cam=" + Caps.cam + " exp_us=" + (seenResNs(r) / 1000) + " iso=" + r.get(android.hardware.camera2.CaptureResult.SENSOR_SENSITIVITY)
            + " wb=" + r.get(android.hardware.camera2.CaptureResult.CONTROL_AWB_MODE);
        if (!s.equals(focusSeen)) { focusSeen = s; log("probar: resultado foco " + s); }
      }
      if (r == null || Caps.appMode != 42 || prop("debug.clone.dual3a", 1f) == 0f) return;
      try {
        java.util.Map<String, android.hardware.camera2.CaptureResult> pm0 = r.getPhysicalCameraResults();
        if (pm0 != null) for (java.util.Map.Entry<String, android.hardware.camera2.CaptureResult> e : pm0.entrySet()) {
          Float f = e.getValue().get(android.hardware.camera2.CaptureResult.LENS_FOCUS_DISTANCE);
          Integer m = e.getValue().get(android.hardware.camera2.CaptureResult.CONTROL_AF_MODE);
          // so guarda a distancia enquanto a lente esta com AF ligado (congelada, o valor nao muda mesmo)
          if (f != null && (m == null || m.intValue() != 0)) dualFd.put(e.getKey(), f);
        }
      } catch (Throwable ignored) {}
      long now = System.currentTimeMillis();
      if (now - dual3aResT < 150) return;
      dual3aResT = now;
      java.util.Map<String, android.hardware.camera2.CaptureResult> pm = r.getPhysicalCameraResults();
      if (pm == null || pm.isEmpty()) return;
      String pA = getDualPhys(); if ("F".equals(pA)) pA = getDualPhysB();
      for (java.util.Map.Entry<String, android.hardware.camera2.CaptureResult> e : pm.entrySet()) {
        android.hardware.camera2.CaptureResult c = e.getValue();
        Integer af = c.get(android.hardware.camera2.CaptureResult.CONTROL_AF_STATE);
        Float fd = c.get(android.hardware.camera2.CaptureResult.LENS_FOCUS_DISTANCE);
        Integer ae = c.get(android.hardware.camera2.CaptureResult.CONTROL_AE_STATE);
        Long ex = c.get(android.hardware.camera2.CaptureResult.SENSOR_EXPOSURE_TIME);
        Integer iso = c.get(android.hardware.camera2.CaptureResult.SENSOR_SENSITIVITY);
        android.hardware.camera2.params.MeteringRectangle[] rg = c.get(android.hardware.camera2.CaptureResult.CONTROL_AF_REGIONS);
        // agrupa para so logar mudancas reais: foco em passos de 0,25 dioptria, exposicao em passos de ~1/3 EV
        String fdq = fd == null ? "?" : String.valueOf(Math.round(fd * 4f) / 4f);
        String exq = (ex == null || iso == null) ? "?" : String.valueOf(Math.round(3.0 * Math.log((double) ex * iso) / Math.log(2)));
        String rq = (rg == null || rg.length == 0 || rg[0] == null) ? "-" : (rg[0].getX() + "," + rg[0].getY() + " " + rg[0].getWidth() + "x" + rg[0].getHeight());
        String key = af + "|" + fdq + "|" + ae + "|" + exq + "|" + rq;
        String id = e.getKey();
        if (key.equals(dual3aResLast.get(id))) continue;
        dual3aResLast.put(id, key);
        log("dual3a: resultado p" + id + (id.equals(pA) ? " (principal)" : "") + " af=" + af + " foco=" + fdq + "D ae=" + ae
            + " exp=" + (ex == null ? "?" : (ex / 1000) + "us") + " iso=" + iso + " regiaoAF=" + rq);
      }
    } catch (Throwable t) { }
  }

  // ---------- ISO/velocidade manuais no modo Foto, comandados pela barra nativa do Pro ----------
  // Mesmo formato do modo Pro da Samsung: o automatico fica ligado, 0 = a camera calcula o valor.
  // Aplicado so durante o build() e desfeito depois: voltar para AUTO nao deixa estado preso.
  private static volatile long seenNs = 8333333L;
  private static volatile int seenIso = 100;
  private static String focusSeen = "";
  private static volatile int manualIso = 0;          // 0 = automatico
  private static volatile String shutterName;                   // rotulo do app para a velocidade escolhida
  private static volatile long manualNs = 0;          // 0 = automatico
  private static volatile Integer manualEv = null;     // passos de compensacao
  private static volatile int manualFocus = -1;        // posicao da lente; -1 = autofoco
  private static volatile int manualKelvin = 0;        // 0 = automatico
  private static volatile float manualZoom = 1.0f;
  /** Ultimo valor de cada controle (1 ISO, 2 velocidade, 3 EV, 4 foco, 5 Kelvin), no formato que o seletor espera. */
  private static final int[] lastVal = { 0, 4, -1, 0, 100, 50, 0 };
  private static final int[] lastValPadrao = lastVal.clone();
  // RAW por lente: cada lente volta com o ajuste que usou por ultimo
  private static final java.util.HashMap<Integer, Object[]> porLente = new java.util.HashMap<Integer, Object[]>();
  private static int ajusteLente = 3;      // dona dos valores atuais (0 e 3 sao a principal)
  private static void lenteAjustes(int lente) {
    int k = lente == 0 ? 3 : lente;
    if (k == ajusteLente) return;
    porLente.put(ajusteLente, new Object[]{ manualIso, manualNs, manualEv, manualFocus, manualKelvin, lastVal.clone(), shutterName });
    Object[] a = porLente.get(k);
    manualIso = a == null ? 0 : (Integer) a[0];
    manualNs = a == null ? 0L : (Long) a[1];
    manualEv = a == null ? null : (Integer) a[2];
    manualFocus = a == null ? -1 : (Integer) a[3];
    manualKelvin = a == null ? 0 : (Integer) a[4];
    System.arraycopy(a == null ? lastValPadrao : (int[]) a[5], 0, lastVal, 0, lastVal.length);
    shutterName = a == null ? null : (String) a[6];
    ajusteLente = k;
    log("lente " + k + ": iso=" + manualIso + " ns=" + manualNs + " ev=" + manualEv + " foco=" + manualFocus + " k=" + manualKelvin);
  }
  private static void lenteEsquecer() { porLente.clear(); ajusteLente = 3; }
  private static final ThreadLocal<java.util.ArrayList<Object[]>> manualPrev = new ThreadLocal<java.util.ArrayList<Object[]>>();


  private static final java.util.HashMap<String, Float> minFocusBy = new java.util.HashMap<String, Float>();

  /** Distancia minima de foco (dioptrias) da camera em uso. */
  private static float minFocus() {
    Float v = minFocusBy.get(Caps.cam);
    if (v != null) return v;
    float r = 10f;
    try {
      android.hardware.camera2.CameraManager cm = (android.hardware.camera2.CameraManager)
          ((android.content.Context) lastCam).getSystemService(android.content.Context.CAMERA_SERVICE);
      Float m = cm.getCameraCharacteristics(Caps.cam).get(android.hardware.camera2.CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
      if (m != null) r = m;
    } catch (Throwable t) { log("manual: foco minimo " + t); }
    minFocusBy.put(Caps.cam, r);
    log("manual: foco minimo cam " + Caps.cam + " = " + r);
    return r;
  }

  private static long seenResNs(android.hardware.camera2.TotalCaptureResult r) {
    Long v = r.get(android.hardware.camera2.CaptureResult.SENSOR_EXPOSURE_TIME);
    return v == null ? 0 : v;
  }

  /** "2" e a ultrawide fisica que o RAW por lente abre: continua sendo a traseira. */
  private static String camBase() { return "2".equals(Caps.cam) ? "0" : Caps.cam; }

  private static boolean manualCam() {
    String c = camBase();
    return Caps.appMode == 0 && ("0".equals(c) || "1".equals(c));
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void mset(CaptureRequest.Builder b, java.util.ArrayList<Object[]> prev, CaptureRequest.Key k, Object v) {
    try {
      Object old = b.get(k);
      b.set(k, v);
      prev.add(new Object[] { k, old });
    } catch (Throwable t) { log("manual: " + k.getName() + " " + t); }
  }

  private static CaptureRequest.Key<?> semKey(String field) throws Exception {
    java.lang.reflect.Field f = Class.forName("com.samsung.android.camera.core2.local.vendorkey.SemCaptureRequest").getDeclaredField(field);
    f.setAccessible(true);
    return (CaptureRequest.Key<?>) f.get(null);
  }

  // Tempo pedido no manual (0 = automatico). Vai inteiro na foto; a previa fica limitada a previaMax().
  private static long exposureNs() {
    float ms = prop("debug.clone.msforce", 0f);                       // teste: forca o tempo, em milissegundos
    if (ms > 0) return (long) (ms * 1000000L);
    float s = prop("debug.clone.expsec", 0f);                        // teste: forca a velocidade, em segundos
    return s > 0 ? Math.round(s * 1000d) * 1000000L : manualNs;
  }
  /** ISO pedido no manual do Foto (0 = automatico). debug.clone.isoforce forca um valor, para medir a faixa real de cada lente. */
  private static int isoPedido() { int f = (int) prop("debug.clone.isoforce", 0f); return f > 0 ? f : manualIso; }
  private static boolean fotoLonga() { return Caps.appMode == 0 && exposureNs() > 1000000000L; }
  /** Tempo e ISO do manual do Foto: o que ficou no automatico compensa o outro, pela ultima medicao automatica. */
  private static long[] manualExp() {
    int pedido = isoPedido();
    int iso = pedido <= 0 ? 0 : Limites.isoEfetivo(pedido, pisoIsoSeletor(), isoMax());   // abaixo do piso a camera aplica o piso
    long ns = exposureNs();
    double total = (double) seenNs * seenIso;
    long n = ns > 0 ? ns : Limites.tempoAuto(total, iso, Limites.tetoAuto(Caps.cam, rawBound, manualZoom));
    if (ns <= 0) n = Limites.prender(n, tempoLimite());             // o automatico respeita a velocidade minima
    int i = iso > 0 ? iso : (int) Math.max(isoMin(), Math.min(isoMax(), total / n));
    int teto = iso > 0 ? 0 : isoLimite();
    if (teto > 0 && i > teto) i = teto;                              // e o ISO maximo
    return new long[] { n, i };
  }

  // ---- Limites do Auto (Camera Assistant: "ISO maximo" e "velocidade minima") ----
  private static final CaptureRequest.Key<Integer> LIM_ISO = new CaptureRequest.Key<Integer>("samsung.android.sensor.maxSensitivity", Integer.class);
  private static final CaptureRequest.Key<Long> LIM_TEMPO = new CaptureRequest.Key<Long>("samsung.android.sensor.maxExposureTime", Long.class);
  private static String limUltimo = "";
  private static final java.util.WeakHashMap<Object, Boolean> limNossos = new java.util.WeakHashMap<Object, Boolean>();

  private static int ajuste(String nome) {
    try { Object st = stRef.get(); return st == null ? 0 : sget(st, fenum(nome)); } catch (Throwable t) { return 0; }
  }
  private static int isoLimite() {
    int d = (int) prop("debug.clone.isolimite", 0f);                 // teste: forca o ISO maximo
    return d > 0 ? d : Limites.iso(ajuste("MAXIMUM_ISO"));
  }
  private static long tempoLimite() {
    float ms = prop("debug.clone.tempolimite", 0f);                  // teste: forca a velocidade minima, em ms
    return ms > 0 ? (long) (ms * 1000000L) : Limites.tempoNs(ajuste("MINIMUM_SHUTTER_SPEED"));
  }

  private static final java.util.WeakHashMap<Object, android.util.Range<Integer>> limFpsAntes =
      new java.util.WeakHashMap<Object, android.util.Range<Integer>>();

  /** fps > 0: aperta a faixa do pedido (guardando a do app); 0: devolve a do app, se este gancho a mudou. */
  private static void limitesFps(CaptureRequest.Builder b, int fps, int modo) {
    if (fps <= 0) {
      if (limFpsAntes.containsKey(b)) b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, limFpsAntes.remove(b));
      return;
    }
    android.util.Range<Integer> app = limFpsAntes.containsKey(b) ? limFpsAntes.get(b) : b.get(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE);
    if (app == null) return;
    int[] f = Limites.faixaFps(fps, app.getLower(), app.getUpper(), modo == 0);
    limFpsAntes.put(b, app);
    b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<Integer>(f[0], f[1]));
  }

  /** Vale em todos os modos e cameras, menos onde o modo tem os proprios tempos; no manual valem os valores da
   *  pessoa. debug.clone.limites=0 desliga. */
  private static void limitesAuto(CaptureRequest.Builder b) {
    try {
      if (b == null || prop("debug.clone.limites", 1f) == 0f) return;
      Integer ae = b.get(CaptureRequest.CONTROL_AE_MODE);
      if (ae != null && ae.intValue() == CaptureRequest.CONTROL_AE_MODE_OFF) return;
      int m = Caps.appMode;
      int iso = Limites.valeIso(m) ? isoLimite() : 0;
      long ns = Limites.valeTempo(m) ? tempoLimite() : 0L;
      Integer antesIso = b.get(LIM_ISO);
      Long antesNs = b.get(LIM_TEMPO);
      boolean nosso = limNossos.containsKey(b);
      if (Limites.deveEscrever(iso, antesIso == null ? null : Long.valueOf(antesIso.longValue()), nosso))
        b.set(LIM_ISO, Integer.valueOf(iso));
      if (Limites.deveEscrever(ns, antesNs, nosso)) b.set(LIM_TEMPO, Long.valueOf(ns));
      if (iso > 0 || ns > 0) limNossos.put(b, Boolean.TRUE); else limNossos.remove(b);
      // a frontal ignora as duas chaves (testado): a velocidade minima vai pela faixa de fps; ISO nao tem como
      limitesFps(b, "1".equals(Caps.cam) || "3".equals(Caps.cam) ? Limites.fpsFrontal(ns) : 0, m);
      String s = "iso " + iso + ", tempo " + ns + " ns, modo " + m;
      if (!s.equals(limUltimo)) { limUltimo = s; log("limites do Auto: " + s); }
    } catch (Throwable t) { log("limites: " + t); }
  }

  /** Faixa de ISO 10-12800: completa a lista de passos do seletor com os codigos que a tabela do app ganhou
   *  (o app cria so 15). Chamado no fim da inicializacao de je.a. */
  public static void isoPassos(java.util.ArrayList<Integer> passos) {
    try {
      int[] tab = (int[]) Class.forName("te.u0").getField("b").get(null);
      for (int codigo = passos.size() + 1; codigo < tab.length; codigo++) passos.add(codigo);
    } catch (Throwable t) { log("iso: passos " + t); }
  }

  /** Teto do ISO manual do aparelho agora (modo, camera e RAW). A regra esta em IsoDial.teto. */
  public static int isoTeto(int sensor) {
    String c = camBase();
    int t = IsoDial.teto(sensor, Caps.appMode == 0, "1".equals(c) || "3".equals(c), isRawActive());
    String s = "iso: teto " + t + " (camera " + Caps.cam + " modo " + Caps.appMode + ")";
    if (!s.equals(tetoUltimo)) { tetoUltimo = s; log(s); }          // a barra consulta isto 4 vezes por segundo
    return t;
  }
  private static String tetoUltimo = "";

  /** Maior tempo por quadro na previa, em ns (a regra esta em PreviaTeto.ns). debug.clone.previamax em ms. */
  private static long previaMax() { return PreviaTeto.ns(isRawActive(), "1".equals(camBase()), prop("debug.clone.previamax", 0f)); }

  private static int isoMax() {
    try {
      String id = rawBound != null ? rawBound : Caps.cam;
      CameraManager cm = (CameraManager) Raw.app().getSystemService("camera");
      android.util.Range<Integer> r = cm.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
      if (r != null) return isoTeto(r.getUpper());
    } catch (Throwable ignored) {}
    return isoTeto(3200);
  }

  private static volatile String fisica;   // sensor fisico que a camera "0" informou no ultimo quadro

  private static String sensorIso() {
    return Limites.sensorDaFoto(Caps.cam, rawBound, "0".equals(Caps.cam) ? fisica : null);
  }

  /** Gancho em ge/h.t: piso do seletor de ISO = o do sensor que faz a foto, nao o da camera logica. */
  public static int isoPiso(int doApp) { return manualCam() ? pisoIsoSeletor() : doApp; }

  private static String[] nomesIso() {
    android.content.Context cx = (android.content.Context) lastCam;
    return cx.getResources().getStringArray(cx.getResources().getIdentifier("iso_value", "array", cx.getPackageName()));
  }

  /** Primeiro passo do seletor que o sensor aceita (a 5x declara 28 e a tabela pula de 25 para 32). */
  private static int pisoIsoSeletor() {
    int piso = isoMin();
    try { int v = IsoDial.acima(nomesIso(), piso); return v > 0 ? v : piso; } catch (Throwable t) { log("iso: piso " + t); return piso; }
  }

  /** ISO mais baixo do sensor que esta gerando a imagem (o ProShot chega a 12 na principal). */
  private static int isoMin() {
    try {
      String id = sensorIso();
      CameraManager cm = (CameraManager) Raw.app().getSystemService("camera");
      android.util.Range<Integer> r = cm.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
      if (r != null) return r.getLower();
    } catch (Throwable t) { log("manual: iso minimo " + t); }
    return 50;
  }

  /** Panorama na frontal (recurso do clone): o app manda a previa do panorama com intencao de FOTO e, com ela,
   *  a camera frontal para de medir a luz (exposicao congelada e EV sem efeito). Com a intencao de PREVIA ela
   *  volta a medir. A traseira nao precisa. debug.clone.panointent=0 desliga. */
  private static void panoFrontAe(CaptureRequest.Builder b) {
    try {
      if (b == null || Caps.appMode != 5 || !"1".equals(Caps.cam) || !panoOn()
          || prop("debug.clone.panointent", 1f) == 0f) return;
      Integer intent = b.get(CaptureRequest.CONTROL_CAPTURE_INTENT);
      if (intent == null || intent != CaptureRequest.CONTROL_CAPTURE_INTENT_STILL_CAPTURE) return;
      java.util.ArrayList<Object[]> prev = manualPrev.get();
      if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
      mset(b, prev, CaptureRequest.CONTROL_CAPTURE_INTENT, CaptureRequest.CONTROL_CAPTURE_INTENT_PREVIEW);
    } catch (Throwable t) { log("panorama: intencao " + t); }
  }

  private static void manualApply(CaptureRequest.Builder b) {    manualPrev.remove();
    if (b == null || !manualCam()) return;
    proBarEnsure();
    int iso = isoPedido(), pos = manualFocus, k = manualKelvin;
    long ns = exposureNs();
    Integer ev = manualEv;
    if (iso <= 0 && ns <= 0) troca.automatico();
    if (iso <= 0 && ns <= 0 && ev == null && pos < 0 && k <= 0 && focusMulti == 0) return;
    java.util.ArrayList<Object[]> prev = new java.util.ArrayList<Object[]>();
    if (iso > 0 || ns > 0) {
      // A foto leva o tempo pedido (stillApply). A previa fica fluida: no maximo previaMax() por quadro,
      // e o que falta de tempo vai em ISO, ate o limite do sensor.
      long[] e = manualExp();
      long n = e[0];
      int i = (int) e[1];
      long teto = previaMax();
      if (n > teto) { i = (int) Math.min(isoMax(), (double) i * n / teto); n = teto; }
      mset(b, prev, CaptureRequest.CONTROL_AE_MODE, aeManual());
      mset(b, prev, CaptureRequest.SENSOR_SENSITIVITY, i);
      mset(b, prev, CaptureRequest.SENSOR_EXPOSURE_TIME, n);
      troca.manual(n, i, android.os.SystemClock.elapsedRealtime());
      sentNs = n;
    }
    if (ev != null) mset(b, prev, CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, ev);
    if (focusMulti == 1 && pos < 0) {        // no Foto o app nao envia o Multiplo sozinho
      try { mset(b, prev, semKey("S"), Integer.valueOf(1)); } catch (Throwable t) { log("manual: multi " + t); }
    }
    try {
      if (pos >= 0) {
        mset(b, prev, CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF);
        mset(b, prev, CaptureRequest.LENS_FOCUS_DISTANCE, -1f);   // como o Pro: quem comanda e a focusLensPos   // chave da Samsung e ignorada no Foto
        mset(b, prev, semKey("E0"), Integer.valueOf(pos));    // posicao no formato Samsung (o peak nativo pode depender dela)
        mset(b, prev, semKey("w0"), Integer.valueOf(2));     // transientAction=2 liga a linha verde (valores lidos do Pro nativo)
        mset(b, prev, semKey("E"), Integer.valueOf(0));      // focusPeakingColor
        mset(b, prev, semKey("F"), Integer.valueOf(1));      // focusPeakingIntensity
      }
      if (k > 0 && frontal(Caps.cam)) {          // a frontal ignora Kelvin: ganhos e matriz, como em wbReq
        Object[] w = wbFrontal(k);
        mset(b, prev, CaptureRequest.CONTROL_AWB_MODE, 0);
        mset(b, prev, CaptureRequest.COLOR_CORRECTION_MODE, 0);
        mset(b, prev, CaptureRequest.COLOR_CORRECTION_GAINS, w[0]);
        if (w[1] != null) mset(b, prev, CaptureRequest.COLOR_CORRECTION_TRANSFORM, w[1]);
      } else if (k > 0) {
        mset(b, prev, CaptureRequest.CONTROL_AWB_MODE, 101);
        mset(b, prev, semKey("q"), Integer.valueOf(k));
      }
    } catch (Throwable t) { log("manual: chave " + t); }
    manualPrev.set(prev);
  }

  private static final PreviaTeto.Troca troca = new PreviaTeto.Troca();
  /** Antes de cada pedido do motor (x8/y, na thread da fila, antes das travas). No preparo do disparo sem RAW,
   *  espera os quadros do ajuste antigo sairem da memoria da camera (a regra esta em PreviaTeto.esperaZslMs). */
  public static void antesDoPedido(Enum<?> pedido) {
    try {
      if (pedido == null || !"PREPARE_TAKE_PICTURE".equals(pedido.name())) return;
      if (!manualCam() || exposureNs() <= 0 && isoPedido() <= 0 || PreviaTeto.rawHonra(isRawActive(), "1".equals(camBase()))) return;
      long ms = PreviaTeto.esperaZslMs(sentNs, troca.desde(android.os.SystemClock.elapsedRealtime()));
      if (ms > 0) { log("manual: espera " + ms + " ms pelos quadros novos"); Thread.sleep(ms); }
    } catch (Throwable t) { log("manual: espera " + t); }
  }

  /** Prazo dos pedidos bloqueantes do motor (o disparo tem 30 s, depois "Erro na camera"): nos tempos longos soma a exposicao. */
  public static int blockMs(int ms) {
    try {
      long ne = noiteExpNs();   // noturno longo: ate 6 quadros desse tempo, com folga
      if (ne > 0) return ms + (int) (ne / 1000000L) * 12;
      // quadro lento da previa: a velocidade escolhida, ou a automatica do ISO manual (ate 1/10), que foi no pedido
      long quadro = !manualCam() ? 0 : exposureNs() > 0 ? Math.min(exposureNs(), previaMax()) : isoPedido() > 0 ? sentNs : 0;
      ms += (int) PreviaTeto.folgaMs(quadro);
      long n = fotoLonga() ? exposureNs() : proLongaNs();
      if (n > 0) return ms + (int) (n / 1000000L) * 2;
    } catch (Throwable ignored) {}
    return ms;
  }

  /** Modo Pro com tempo acima de 30 s: o app monta o pedido sozinho, mas so espera 35 s pela foto. */
  private static long proLongaNs() throws Exception {
    Object cam = lastCam;
    if (Caps.appMode != 3 || cam == null) return 0;
    int us = sget(cam.getClass().getField("j").get(cam), fenum("SHUTTER_SPEED"));
    return us > 30000000 ? us * 1000L : 0;
  }

  // Pro com RAW: Caps.halPro abre a camera no modo normal, que ignora a exposicao manual da Samsung (AE ligado + tempo).
  private static boolean proCru() { return Caps.appMode == 3 && Caps.plain && prop("debug.clone.proman", 1f) != 0f; }
  private static volatile boolean medido, proFlush;
  private static volatile int seenEv;
  private static float evPasso;

  /** Tamanho de um passo do EV (em pontos de luz), lido da camera principal. */
  private static float evStep() {
    if (evPasso <= 0) {
      try {
        android.hardware.camera2.CameraManager m = (android.hardware.camera2.CameraManager) ((android.app.Activity) lastCam).getSystemService("camera");
        evPasso = m.getCameraCharacteristics("0").get(android.hardware.camera2.CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP).floatValue();
      } catch (Throwable t) { log("pro: passo do ev " + t); evPasso = 0.1f; }
    }
    return evPasso;
  }

  /** Como no ProShot: automatico desligado, tempo e ISO direto no pedido. Os valores vem dos ajustes do Pro
   *  (0 = automatico; o pedido da foto pode trazer um ISO que o app calculou). O que ficou em automatico
   *  compensa o outro com a ultima medicao, somando o EV mudado depois dela. A previa para em 1 s. */
  private static void proManual(CaptureRequest.Builder b, boolean foto) {
    try {
      if (b == null || !proCru() || lastCam == null) return;
      Object st = lastCam.getClass().getField("j").get(lastCam);
      long n = sget(st, fenum("SHUTTER_SPEED")) * 1000L;            // ajuste em microssegundos
      int idx = sget(st, fenum("ISO"));                             // posicao na tabela de ISO do app
      int[] tab = (int[]) Class.forName("te.u0").getField("b").get(null);
      int i = idx > 0 && idx < tab.length ? tab[idx] : 0;
      int forcaIso = (int) prop("debug.clone.isoforce", 0f);        // chaves de teste da faixa do sensor
      float forcaMs = prop("debug.clone.msforce", 0f);
      if (forcaIso > 0) i = forcaIso;
      if (forcaMs > 0) n = (long) (forcaMs * 1000000L);
      if (!foto) proDrain(n > 0 ? Math.min(n, 1000000000L) : 0);
      if (n <= 0 && i <= 0 || !foto && !medido) return;
      Integer ev = b.get(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION);
      double total = (double) seenNs * seenIso * Math.pow(2, ((ev == null ? 0 : ev) - seenEv) * evStep());
      Integer app = foto ? b.get(CaptureRequest.SENSOR_SENSITIVITY) : null;
      if (i <= 0) i = (int) Math.max(foto || n > 1000000000L ? isoMin() : 50, Math.min(isoMax(), total / n));
      if (n <= 0) n = (long) Math.max(125000, Math.min(33333333L, total / i));
      if (!foto) n = Math.min(n, 1000000000L);
      if (foto) {
        b.set(CaptureRequest.CONTROL_AE_MODE, aeManual());
        b.set(CaptureRequest.SENSOR_SENSITIVITY, i);
        b.set(CaptureRequest.SENSOR_EXPOSURE_TIME, n);
        log("pro: foto " + (n / 1000000.0) + " ms iso " + i + " (ajuste iso " + idx + ", pedido do app iso " + app + ", ev " + ev + ")");
        reqLog(b);
        return;
      }
      java.util.ArrayList<Object[]> prev = new java.util.ArrayList<Object[]>();
      mset(b, prev, CaptureRequest.CONTROL_AE_MODE, aeManual());
      mset(b, prev, CaptureRequest.SENSOR_SENSITIVITY, i);
      mset(b, prev, CaptureRequest.SENSOR_EXPOSURE_TIME, n);
      manualPrev.set(prev);
    } catch (Throwable x) { log("pro: manual " + x); }
  }

  /** Quando o tempo da previa do Pro cai muito, descarta os quadros lentos da fila, como no Foto. */
  private static void proDrain(final long next) {
    final Object cam = lastCam;
    if (proFlush || sentNs < 200000000L || next >= sentNs / 2 || !(cam instanceof android.app.Activity)) { if (!proFlush) sentNs = next; return; }
    proFlush = true;
    ((android.app.Activity) cam).getWindow().getDecorView().post(() -> {
      flushSlow(next);
      sentNs = next;
      proFlush = false;
      engineApply((android.app.Activity) cam);
    });
  }

  /** Pedido da foto (montado fora do gancho da previa). No Foto so nos tempos acima de 1 s ele leva o manual;
   *  no Pro com RAW, sempre que houver manual. O pedido e novo a cada disparo, entao nao ha o que desfazer. */
  public static void stillApply(CaptureRequest.Builder b) {
    try {
      if (b == null) return;
      fotoDesfaz(b);
      limitesAuto(b);          // o pedido da foto e montado aqui, fora do gancho da previa
      Integer intent = b.get(CaptureRequest.CONTROL_CAPTURE_INTENT);
      if (intent == null || intent.intValue() != CaptureRequest.CONTROL_CAPTURE_INTENT_STILL_CAPTURE) return;
      if (prop("debug.clone.reqlog", 0f) >= 2f) reqLog(b);      // diagnostico: o que o pedido da foto leva
      int flash = flashValor();
      if (Caps.appMode == 0 || Caps.appMode == 18) {
        // o pedido da foto e reaproveitado entre disparos: a lanterna posta por nos tem de sair quando desligada
        boolean lanterna = Caps.appMode == 0 ? flash == 3 : noiteLanterna() > 0;
        Integer fm = b.get(CaptureRequest.FLASH_MODE);
        if (lanterna) b.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH);
        else if (fm != null && fm.intValue() == CaptureRequest.FLASH_MODE_TORCH) b.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF);
      }
      if (Caps.appMode == 18) {
        log("noite: pedido lanterna=" + noiteLanterna() + " ae=" + b.get(CaptureRequest.CONTROL_AE_MODE)
            + " flash=" + b.get(CaptureRequest.FLASH_MODE) + " iso=" + b.get(CaptureRequest.SENSOR_SENSITIVITY)
            + " t=" + b.get(CaptureRequest.SENSOR_EXPOSURE_TIME));
        reqLog(b);
      }
      noiteLongo(b);
      boolean pro = proCru();
      if (!(pro || manualCam() && (exposureNs() > 0 || isoPedido() > 0))) { limitesRaw(b, flash); return; }
      if (pro) { proManual(b, true); return; }
      long[] e = manualExp();
      long n = e[0];
      int i = (int) e[1];
      java.util.ArrayList<Object[]> antes = new java.util.ArrayList<Object[]>();
      fotoSet(b, antes, CaptureRequest.CONTROL_AE_MODE, aeManual());
      fotoSet(b, antes, CaptureRequest.SENSOR_SENSITIVITY, i);
      fotoSet(b, antes, CaptureRequest.SENSOR_EXPOSURE_TIME, n);
      fotoSet(b, antes, CaptureRequest.CONTROL_ENABLE_ZSL, Boolean.FALSE);   // com ZSL o driver devolve um quadro da previa
      fotoAntes.put(b, antes);
      log("manual: foto " + (n / 1000000.0) + " ms iso " + i);
      reqLog(b);
    } catch (Throwable t) { log("longa: " + t); }
  }

  /** Com RAW os streams sao da lente fisica e o HAL ignora as chaves de limite (testado): a foto, que ja e de um
   *  quadro so, leva a exposicao da previa trazida para dentro do limite. So sem flash (senao a previa nao vale).
   *  So na traseira: a frontal tira a foto com a exposicao da previa, diga o pedido o que disser (testado). */
  private static void limitesRaw(CaptureRequest.Builder b, int flash) {
    if (Caps.appMode != 0 || !"0".equals(camBase()) || !Caps.rawOn() || prop("debug.clone.limites", 1f) == 0f) return;
    if (flash == 1 || flash == 2) return;
    long[] e = Limites.prenderExposicao(seenNs, seenIso, tempoLimite(), isoLimite(), isoMin(), isoMax(), 66666667L);
    if (e == null) return;
    java.util.ArrayList<Object[]> antes = new java.util.ArrayList<Object[]>();
    fotoSet(b, antes, CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
    fotoSet(b, antes, CaptureRequest.SENSOR_SENSITIVITY, (int) e[1]);
    fotoSet(b, antes, CaptureRequest.SENSOR_EXPOSURE_TIME, e[0]);
    fotoSet(b, antes, CaptureRequest.CONTROL_ENABLE_ZSL, Boolean.FALSE);
    fotoAntes.put(b, antes);
    log("limites com RAW: foto " + (e[0] / 1000000.0) + " ms iso " + e[1] + " (previa " + (seenNs / 1000000.0) + " ms iso " + seenIso + ")");
    reqLog(b);
  }

  // O pedido da foto e reaproveitado entre disparos: o que o manual mudou e desfeito no disparo seguinte.
  private static final java.util.WeakHashMap<CaptureRequest.Builder, java.util.ArrayList<Object[]>> fotoAntes = new java.util.WeakHashMap<CaptureRequest.Builder, java.util.ArrayList<Object[]>>();
  private static void fotoSet(CaptureRequest.Builder b, java.util.ArrayList<Object[]> antes, CaptureRequest.Key k, Object v) {
    try { Object old = b.get(k); b.set(k, v); antes.add(new Object[] { k, old, v }); }
    catch (Throwable t) { log("manual: " + k.getName() + " " + t); }
  }
  private static void fotoDesfaz(CaptureRequest.Builder b) {
    java.util.ArrayList<Object[]> antes = fotoAntes.remove(b);
    if (antes == null) return;
    for (int i = antes.size() - 1; i >= 0; i--) {
      try {
        CaptureRequest.Key k = (CaptureRequest.Key) antes.get(i)[0];
        if (java.util.Objects.deepEquals(b.get(k), antes.get(i)[2])) b.set(k, antes.get(i)[1]);   // so se o app nao mudou depois
      } catch (Throwable ignored) {}
    }
  }

  // ---- Noturno longo (teste): debug.clone.noiteexp = segundos por quadro; debug.clone.noiteiso = ISO (0 = calcula a
  //      mesma luz do plano da 1x na cena escura, 1955 ISO.s, corrigida pela abertura da lente). O pedido e
  //      reaproveitado: o que mudamos volta ao original no disparo seguinte sem o teste.
  private static final java.util.WeakHashMap<CaptureRequest.Builder, Object[]> noiteAntes = new java.util.WeakHashMap<CaptureRequest.Builder, Object[]>();
  private static volatile int noiteQuadroN;

  private static long noiteExpNs() {
    if (Caps.appMode != 18) return 0;
    float s = prop("debug.clone.noiteexp", 0f);
    return s > 0 ? (long) (s * 1e9) : 0;
  }

  @SuppressWarnings("unchecked")
  private static void noiteLongo(CaptureRequest.Builder b) throws Exception {
    Object[] antes = noiteAntes.remove(b);
    long ns = noiteExpNs();
    if (antes == null && ns <= 0) return;
    // condicao e extra do modo noturno: com eles o sensor troca o tempo pedido pelo da tabela do noturno
    CaptureRequest.Key<Integer> cond = (CaptureRequest.Key<Integer>) semKey("y"), extra = (CaptureRequest.Key<Integer>) semKey("x");
    if (antes != null) {
      b.set(CaptureRequest.CONTROL_AE_MODE, (Integer) antes[0]);
      b.set(CaptureRequest.CONTROL_ENABLE_ZSL, (Boolean) antes[1]);
      b.set(cond, (Integer) antes[2]);
      b.set(extra, (Integer) antes[3]);
    }
    if (ns <= 0) return;
    int iso = (int) prop("debug.clone.noiteiso", 0f);
    if (iso <= 0) {
      float f = abertura();
      iso = (int) (1955f * (f / 1.7f) * (f / 1.7f) / (ns / 1e9f));
    }
    iso = Math.max(isoMin(), Math.min(3200, iso));
    noiteAntes.put(b, new Object[] {b.get(CaptureRequest.CONTROL_AE_MODE), b.get(CaptureRequest.CONTROL_ENABLE_ZSL), b.get(cond), b.get(extra)});
    b.set(cond, 0);
    b.set(extra, 0);
    b.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
    b.set(CaptureRequest.SENSOR_SENSITIVITY, iso);
    b.set(CaptureRequest.SENSOR_EXPOSURE_TIME, ns);
    b.set(CaptureRequest.CONTROL_ENABLE_ZSL, Boolean.FALSE);
    log("noite: longo " + (ns / 1000000L) + " ms iso " + iso + " pedido " + (++noiteQuadroN));
  }

  /** Abertura da lente em uso (os sensores fisicos nao aparecem no CameraManager: tabela do S25 Ultra). */
  private static float abertura() {
    if (!"0".equals(camBase())) return 2.2f;
    String s = sensorAtual;
    return "58".equals(s) ? 1.9f : "52".equals(s) ? 2.4f : "54".equals(s) ? 3.4f : 1.7f;
  }

  /** Ajuste de flash da camera traseira: 0 desligado, 2 ligado, 3 lanterna (0 na frontal). O video tem o ajuste dele. */
  private static int flashValor() {
    try {
      if (lastCam == null || !"0".equals(camBase())) return 0;
      return sget(lastCam.getClass().getField("j").get(lastCam), fenum("BACK_FLASH"));
    } catch (Throwable t) { return 0; }
  }

  /** Modo de exposicao do pedido manual. Com o flash ligado a Samsung usa um modo proprio (103, "manual com flash
   *  sempre", te.u0.c); o OFF comum nao dispara, e com FLASH_MODE SINGLE derruba o servico de camera. */
  private static int aeManual() { return flashValor() == 2 ? 103 : CaptureRequest.CONTROL_AE_MODE_OFF; }

  /** Noturno com lanterna (botao proprio, desligado por padrao): acesa na previa e no disparo, para a camera medir a
   *  cena ja iluminada. So na traseira. Teste: debug.clone.noitelanterna=1 so nos quadros (nao teve efeito), 2 forca. */
  private static int noiteLanterna() {
    if (!"0".equals(camBase())) return 0;
    int teste = (int) prop("debug.clone.noitelanterna", 0f);
    return teste > 0 ? teste : noitePref("lanterna") ? 2 : 0;
  }

  private static boolean noitePref(String chave) {
    try { return Raw.app().getSharedPreferences("clone_noite", 0).getBoolean(chave, false); }
    catch (Throwable t) { return false; }
  }

  // ---- Bracketing DNG: botao no Foto com RAW ligado; abre a tela propria br.clone.Bkt ----
  private static android.widget.TextView bktBtn;
  private static long bktVistoEm;

  private static void bktVisto() {
    long agora = android.os.SystemClock.uptimeMillis();
    if (agora - bktVistoEm < 500) return;
    bktVistoEm = agora;
    final Object cam = lastCam;
    if (!(cam instanceof android.app.Activity)) return;
    final android.app.Activity a = (android.app.Activity) cam;
    a.runOnUiThread(new Runnable() { public void run() { bktAtualiza(a); } });
  }

  /** Sensor da lente RAW em uso, no formato da tela de bracketing. */
  private static String bktLente() {
    if ("1".equals(Caps.cam) || "3".equals(Caps.cam)) return "frontal";
    return rawPhysLens == 1 ? "2" : rawPhysLens == 2 ? "6" : rawPhysLens == 4 ? "7" : "5";
  }

  private static void bktAtualiza(final android.app.Activity a) {
    try {
      android.widget.TextView t = bktBtn;
      if (t != null && (t.getContext() != a || !t.isAttachedToWindow())) { bktBtn = null; t = null; }
      if (Caps.appMode != 0 || !isRawActive() || prop("debug.clone.bkt", 1f) == 0f) {
        if (t != null) { ((android.view.ViewGroup) t.getParent()).removeView(t); bktBtn = null; }
        return;
      }
      if (t == null) {
        final android.widget.TextView n = new android.widget.TextView(a);
        float d = a.getResources().getDisplayMetrics().density;
        n.setText("BKT DNG");
        n.setContentDescription("Bracketing DNG");
        n.setTextSize(13f);
        n.setTextColor(0xFFFFFFFF);
        n.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        n.setPadding((int) (12 * d), (int) (7 * d), (int) (12 * d), (int) (7 * d));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0x99000000); bg.setCornerRadius(18 * d);
        n.setBackground(bg);
        n.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) {
          try {
            a.startActivity(new android.content.Intent(a, Bkt.class).putExtra("lente", bktLente()));
          } catch (Throwable e) { log("bkt: abrir " + e); }
        }});
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(-2, -2,
            android.view.Gravity.TOP | android.view.Gravity.START);
        lp.leftMargin = (int) (14 * d);
        ((android.view.ViewGroup) a.getWindow().getDecorView()).addView(n, lp);
        bktBtn = t = n;
      }
      int app = a.getResources().getIdentifier("quick_setting_button_main", "id", a.getPackageName());
      android.view.View ref = app == 0 ? null : a.findViewById(app);
      // Deitado, os atalhos viram uma coluna na borda esquerda e o chip caia em cima do botao RAW: vai para o lado dela.
      android.util.DisplayMetrics tela = a.getResources().getDisplayMetrics();
      float dp = tela.density;
      // abaixo da barra de atalhos, na altura do histograma: com os icones novos a barra chega ate o canto
      int esq = (int) (14 * dp), topo = (int) (tela.heightPixels * 0.087f);
      if (tela.widthPixels > tela.heightPixels && ref != null && ref.isShown()) {
        int[] p = new int[2];
        ref.getLocationInWindow(p);
        if (p[0] < tela.widthPixels / 4) esq = p[0] + ref.getWidth() + (int) (8 * dp);
      }
      android.widget.FrameLayout.LayoutParams onde = (android.widget.FrameLayout.LayoutParams) t.getLayoutParams();
      if (onde.leftMargin != esq || onde.topMargin != topo) { onde.leftMargin = esq; onde.topMargin = topo; t.setLayoutParams(onde); }
      t.setVisibility(ref == null || ref.isShown() ? android.view.View.VISIBLE : android.view.View.INVISIBLE);
    } catch (Throwable e) { log("bkt: botao " + e); }
  }

  private static android.widget.TextView noiteBtn;

  private static void noiteBotaoRotulo(android.widget.TextView t) {
    boolean ligada = noitePref("lanterna");
    t.setText(ligada ? "Lanterna: ligada" : "Lanterna: desligada");
    t.setTextColor(ligada ? 0xFFFFD400 : 0xFFFFFFFF);
  }

  /** Botao da lanterna no alto a esquerda do Noturno; some junto com os botoes do app (durante o disparo). */
  private static void noiteBotao() {
    final Object cam = lastCam;
    android.widget.TextView cur = noiteBtn;
    // So na traseira. Na frontal o botao era criado e a rotina abaixo o removia em seguida, sem parar: ficava piscando.
    if (!"0".equals(camBase())) return;
    if (!(cam instanceof android.app.Activity) || (cur != null && cur.isAttachedToWindow() && cur.getContext() == cam)) return;
    final android.app.Activity a = (android.app.Activity) cam;
    a.runOnUiThread(new Runnable() { public void run() {
      try {
        android.widget.TextView old = noiteBtn;
        if (old != null && old.isAttachedToWindow() && old.getContext() == a) return;
        final android.widget.TextView t = new android.widget.TextView(a);
        float d = a.getResources().getDisplayMetrics().density;
        t.setTextSize(13f);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setPadding((int) (12 * d), (int) (7 * d), (int) (12 * d), (int) (7 * d));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0x99000000); bg.setCornerRadius(18 * d);
        t.setBackground(bg);
        noiteBotaoRotulo(t);
        t.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) {
          try {
            Raw.app().getSharedPreferences("clone_noite", 0).edit().putBoolean("lanterna", !noitePref("lanterna")).apply();
            noiteBotaoRotulo(t);
            log("noite: lanterna=" + noitePref("lanterna"));
            engineApply(a);
          } catch (Throwable e) { log("noite: botao " + e); }
        }});
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(-2, -2,
            android.view.Gravity.TOP | android.view.Gravity.START);
        lp.topMargin = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.036f);
        lp.leftMargin = (int) (14 * d);
        ((android.view.ViewGroup) a.getWindow().getDecorView()).addView(t, lp);
        noiteBtn = t;
        final int app = a.getResources().getIdentifier("quick_setting_button_main", "id", a.getPackageName());
        t.post(new Runnable() { public void run() {
          if (Caps.appMode != 18 || lastCam != a || !"0".equals(camBase())) {
            if (t.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) t.getParent()).removeView(t);
            if (noiteBtn == t) noiteBtn = null;
            return;
          }
          android.view.View ref = app == 0 ? null : a.findViewById(app);
          t.setVisibility(ref == null || ref.isShown() ? android.view.View.VISIBLE : android.view.View.INVISIBLE);
          t.postDelayed(this, 300);
        }});
      } catch (Throwable e) { log("noite: botao " + e); }
    }});
  }

  /** Lanterna no Foto (e no Noturno com lanterna): acesa direto no pedido da previa (desfeito depois de montar). */
  private static void lanternaPrevia(CaptureRequest.Builder b) {
    if (b == null) return;
    if (!(Caps.appMode == 0 && flashValor() == 3 || Caps.appMode == 18 && noiteLanterna() >= 2)) return;
    java.util.ArrayList<Object[]> prev = manualPrev.get();
    if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
    mset(b, prev, CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void manualRestore(CaptureRequest.Builder b) {
    java.util.ArrayList<Object[]> prev = manualPrev.get();
    if (prev == null || b == null) return;
    manualPrev.remove();
    for (int i = prev.size() - 1; i >= 0; i--) {
      try { b.set((CaptureRequest.Key) prev.get(i)[0], prev.get(i)[1]); } catch (Throwable ignored) {}
    }
  }

  /** O app so remonta o pedido quando algo muda: mexe o zoom em 0,001x. Durante o arrasto envia a cada 60 ms
   *  (tempo real); parado, volta ao zoom exato. */
  private static boolean sendQueued, zoomNudged;
  private static String barCam = "0";
  private static Runnable zoomSettle;

  private static void manualResend() {
    Object cam = lastCam;
    if (!(cam instanceof android.app.Activity) || sendQueued) return;
    final android.view.View d = ((android.app.Activity) cam).getWindow().getDecorView();
    sendQueued = true;
    d.postDelayed(() -> {
      sendQueued = false;
      flushSlowFrames();
      if (engineApply((android.app.Activity) cam)) return;
      try {
        final android.view.View zv = findZoomView(d);
        if (zv == null) { log("manual: sem ZoomView"); return; }
        final int z = Math.round(manualZoom * 1000f);
        final java.lang.reflect.Method m = zv.getClass().getMethod("C1", int.class);
        zoomNudged = !zoomNudged;
        m.invoke(zv, zoomNudged ? z + 1 : z);
        if (zoomSettle != null) d.removeCallbacks(zoomSettle);
        zoomSettle = () -> {
          if (!zoomNudged) return;
          zoomNudged = false;
          try { m.invoke(zv, z); } catch (Throwable t) { log("manual: erro zoom " + t); }
        };
        d.postDelayed(zoomSettle, 400);
      } catch (Throwable t) { log("manual: erro reenvio " + t); }
    }, 33);
  }

  private static java.lang.ref.WeakReference<Object> engineRef;
  private static java.lang.ref.WeakReference<Object> engineOwner;

  static Object findEngine(Object o, int depth, java.util.IdentityHashMap<Object, Boolean> seen) {
    if (o == null || seen.put(o, Boolean.TRUE) != null) return null;
    if (o.getClass().getName().equals("p8.e0")) return o;
    if (depth <= 0) return null;
    for (Class<?> c = o.getClass(); c != null && !c.getName().startsWith("android."); c = c.getSuperclass())
      for (java.lang.reflect.Field f : c.getDeclaredFields()) {
        if (f.getType().isPrimitive() || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
        String n = f.getType().getName();
        if (n.startsWith("java.") || n.startsWith("android.")) continue;
        try {
          f.setAccessible(true);
          Object r = findEngine(f.get(o), depth - 1, seen);
          if (r != null) return r;
        } catch (Throwable ignored) {}
      }
    return null;
  }

  /** Caminho do modo Pro: grava um ajuste no motor da camera e manda aplicar; o pedido e remontado na hora. */
  @SuppressWarnings({"unchecked", "rawtypes"})
  private static boolean engineApply(android.app.Activity a) {
    try {
      Object e = engineRef == null ? null : engineRef.get();
      if (e == null || engineOwner.get() != a) {
        e = findEngine(a, 3, new java.util.IdentityHashMap<Object, Boolean>());
        log("manual: motor=" + e);
        if (e == null) return false;
        engineRef = new java.lang.ref.WeakReference<Object>(e);
        engineOwner = new java.lang.ref.WeakReference<Object>(a);
      }
      Class j1 = Class.forName("z8.j1");
      final Object w0 = semKey("w0");
      final Integer on = manualFocus >= 0 ? 2 : 0;
      Class<?> a1 = Class.forName("z8.a1");
      // o pedido do app devolve "nada mudou" quando o valor e igual; este sempre manda remontar
      Object set = java.lang.reflect.Proxy.newProxyInstance(a1.getClassLoader(), new Class<?>[]{a1}, (proxy, m, args) -> {
        if (m.getName().equals("a") && args != null && args.length == 1) {
          if (Caps.appMode == 0) args[0].getClass().getMethod("c", CaptureRequest.Key.class, Object.class).invoke(args[0], w0, on);
          return Boolean.TRUE;
        }
        return m.getName().equals("equals") ? (Object) (proxy == args[0]) : m.getName().equals("hashCode") ? (Object) 1 : "manualApply";
      });
      e.getClass().getMethod("b", j1, Object.class).invoke(e, Enum.valueOf(j1, "APPLY_SETTINGS"), set);
      return true;
    } catch (Throwable t) { log("manual: motor " + t); return false; }
  }

  private static int focusMulti = 0;      // 1 = varios pontos (Multiplo)
  private static Object proPresenter;

  /** Toque no menu de foco: 1 = Manual, 2 = Multiplo, 3 = Centro (numeros lidos no modo Pro). */
  public static void focusType(int type) {
    if (!manualCam()) return;
    log("probar: menu de foco tipo=" + type);
    appFocusType = type;
    if (type == 1) { if (manualFocus < 0) manualOn(4); }
    else manualFocus = -1;                 // Multiplo e Centro voltam ao automatico
    focusMulti = type == 2 ? 1 : 0;
    try {                                   // xd.i.A: o mesmo que o Pro faz (grade de pontos no Multiplo)
      if (proPresenter != null) {
        java.lang.reflect.Field d = Class.forName("xd.t").getField("D");
        Object helper = d.get(proPresenter);
        helper.getClass().getMethod("A", int.class).invoke(helper, type);
      }
    } catch (Throwable t) { log("manual: pontos de foco " + t); }
    manualChanged();
  }

  // ---- Pontos do AF multiplo no modo Foto ----
  // A camera manda a grade em cada quadro (dofMultiInfo/dofMultiData), mas no Foto o app nao a repassa a tela.
  // Aqui ela e entregue a mesma rotina do Pro (v8.q), que mantem as regras de quando mostrar ou esconder.
  private static java.lang.ref.WeakReference<Object> overlay = new java.lang.ref.WeakReference<Object>(null);   // jb.g
  private static long dofAt;
  private static int focusTapItem;
  private static boolean dofFailed;

  public static void overlayPresenter(Object p) { if (overlay.get() != p) overlay = new java.lang.ref.WeakReference<Object>(p); }

  private static void dofFeed(android.hardware.camera2.TotalCaptureResult r) {
    if (Caps.appMode != 0 || focusMulti != 1 || manualFocus >= 0 || overlay.get() == null || dofFailed) return;
    long now = android.os.SystemClock.uptimeMillis();
    if (now - dofAt < 100) return;
    dofAt = now;
    try {
      int[] info = null, data = null;
      for (android.hardware.camera2.CaptureResult.Key<?> k : r.getKeys()) {
        if (k.getName().equals("samsung.android.control.dofMultiInfo")) info = (int[]) r.get(k);
        else if (k.getName().equals("samsung.android.control.dofMultiData")) data = (int[]) r.get(k);
      }
      if (info == null || data == null || info.length < 2) return;
      int n = info[0] * info[1];
      if (n <= 0 || data.length < n * 4) return;
      byte[] on = new byte[n];
      boolean todas = prop("debug.clone.dofall", 0f) != 0f;                  // teste: acende todas
      for (int i = 0; i < n; i++) on[i] = (byte) (todas || data[i * 4] == 5 ? 1 : 0);   // estado 5 = zona em foco
      // o desenho final do app (o mesmo que v8.q chama); v8.q exige um ajuste que o app nao grava no Foto
      new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> dofDraw(on));    } catch (Throwable t) { dofFailed = true; log("manual: pontos do AF " + t); }
  }
  private static Object fld(Object o, String n) throws Exception {
    for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
      try { java.lang.reflect.Field f = c.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException e) { }
    }
    throw new NoSuchFieldException(n);
  }
  private static boolean dofSeenOnce;
  private static void dofDraw(byte[] on) {
    Object p = overlay.get();
    if (p == null || focusMulti != 1 || manualFocus >= 0) return;
    try {
      Object layer = fld(p, "d"), grid = fld(layer, "h");
      if (grid == null) return;
      if (!"IDLE".equals(String.valueOf(fld(fld(fld(p, "c"), "g"), "j")))) {       // foco por toque: sem pontos, como no Pro
        ((android.view.View) grid).setVisibility(android.view.View.INVISIBLE);
        return;
      }
      java.lang.reflect.Constructor<?> c = Class.forName("com.samsung.android.sum.core.controller.e")
          .getDeclaredConstructor(int.class, Object.class, Object.class);
      c.setAccessible(true);
      @SuppressWarnings("unchecked") java.util.function.Consumer<Object> draw = (java.util.function.Consumer<Object>) c.newInstance(0x11, layer, on);
      draw.accept(grid);

      if (!dofSeenOnce) { dofSeenOnce = true; log("manual: pontos do AF desenhados"); }
    } catch (Throwable t) { dofFailed = true; log("manual: pontos do AF " + t); }
  }
  // travas de AF e AE separadas (segurar e arrastar): so o Pro liberava; o Foto tambem
  public static boolean splitLock(int camera) { return Caps.appMode == 0 && camera == 0; }   // frontal: so a trava junta

  // RAW ligado no Foto: um quadro so. O processamento de varios quadros do automatico trava quando o RAW vai junto.
  public static void rawSingle(java.util.List list) {
    try {
      if (Caps.appMode != 0 || !(isRawActive() || fotoLonga()) || list == null || list.size() < 2 || prop("debug.clone.rawsingle", 1f) == 0f) return;
      int n = list.size();
      while (list.size() > 1) list.remove(list.size() - 1);
      log("raw: " + n + " quadros -> 1");
    } catch (Throwable t) { log("raw: um quadro " + t); }
  }
  public static boolean rawSimple() {
    boolean r = (((Caps.appMode == 0 || (Caps.appMode == 3 && !rawPlain())) && isRawActive()) || fotoLonga()) && prop("debug.clone.rawsingle", 1f) != 0f || noiteSimples();
    if (r) log("raw: captura simples");
    return r;
  }

  // teste: 0 = RAW sem o modo simples do HAL
  /** Foto sem o noturno automatico (a lua): noite so no modo dedicado. debug.clone.lua=1 volta. */
  public static boolean semLua() { return Caps.appMode == 0 && prop("debug.clone.lua", 0f) == 0f; }
  public static boolean noite(boolean visto) { if (visto && semLua()) { log("noite: cena escura ignorada no Foto"); return false; } return visto; }

  public static boolean rawPlain() { return prop("debug.clone.rawplain", 1f) != 0f; }

  // RAW no Foto: cada lente abre a camera propria do sensor (lente travada, RAW bruto)
  private static boolean rawSolo() { return prop("debug.clone.rawsolo", 0f) != 0f; }
  private static java.lang.reflect.Method mIdDaLente;
  public static int rawOpenId(Object x) {
    int id;
    try {
      if (mIdDaLente == null) { Class<?> c = Class.forName("l9.x"); java.lang.reflect.Method m = c.getDeclaredMethod("c", c); m.setAccessible(true); mIdDaLente = m; }
      id = ((Integer) mIdDaLente.invoke(null, x)).intValue();
    } catch (Exception e) { throw new RuntimeException(e); }
    rawLastLens = String.valueOf(x);
    if (!rawSolo() || !rawZoomMode() || !String.valueOf(x).startsWith("BACK")) return id;
    int l = rawPhysLens;
    int n = l == 1 ? 58 : l == 2 ? 52 : l == 3 ? 56 : l == 4 ? 54 : id;
    if (n != id) log("rawsolo: " + x + " abre a camera " + n + " (era " + id + ")");
    return n;
  }

  public static boolean rawKeepId(int n) {
    return (n == 52 || n == 54 || n == 56) && rawSolo() && rawZoomMode();
  }

  // RAW: como o ProShot, camera 0 com cada saida presa ao sensor fisico (2 UW, 5 principal, 6 3x, 7 5x)
  private static String rawLastLens = "";
  private static volatile String rawBound;   // sensor ao qual a sessao atual foi presa (null = sessao normal)
  private static boolean rawFisica() { return prop("debug.clone.rawfisica", 1f) != 0f; }
  /** Sensor que deve alimentar a sessao com RAW ligado: 5 principal, 6 3x, 7 5x (a ultra-wide ja abre a camera 2). */
  private static String rawSensor() {
    if (!rawFisica() || (Caps.appMode != 0 && Caps.appMode != 3) || !isRawActive()) return null;
    if (Caps.appMode == 0) return rawPhysLens == 2 ? "6" : rawPhysLens == 3 ? "5" : rawPhysLens == 4 ? "7" : null;
    return "BACK_TELE".equals(rawLastLens) ? "6" : "BACK_SECOND_TELE".equals(rawLastLens) ? "7" : "BACK".equals(rawLastLens) ? "5" : null;
  }
  private static void rawPhysStreams(android.hardware.camera2.CameraDevice dev, android.hardware.camera2.params.SessionConfiguration sc) {
    try {
      rawBound = null;
      if (dev != null) log("rawfisica: dev=" + dev.getId() + " modo=" + Caps.appMode + " cam=" + Caps.cam + " lente=" + rawPhysLens + " raw=" + isRawActive() + "/" + Caps.rawOn());
      if (dev == null || sc == null || !"0".equals(dev.getId())) return;
      String id = rawSensor();
      if (id == null) return;
      guardaArmar();
      for (android.hardware.camera2.params.OutputConfiguration oc : sc.getOutputConfigurations()) oc.setPhysicalCameraId(id);
      rawBound = id;
      log("rawfisica: sessao no sensor " + id + " (" + sc.getOutputConfigurations().size() + " saidas)");
    } catch (Throwable t) { log("rawfisica: erro " + t); }
  }
  public static boolean rawIsBound() { return rawBound != null; }
  /** Caracteristicas do sensor que gerou o RAW, achado pela distancia focal: traseiras e depois a frontal. */
  public static android.hardware.camera2.CameraCharacteristics rawLens(float focal) {
    try {
      CameraManager cm = (CameraManager) Raw.app().getSystemService("camera");
      for (String id : new String[] {"5", "7", "6", "2", "1", "3"}) {
        android.hardware.camera2.CameraCharacteristics c = cm.getCameraCharacteristics(id);
        float[] f = c.get(android.hardware.camera2.CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
        if (f != null && f.length > 0 && Math.abs(f[0] - focal) < 0.15f) return c;
      }
    } catch (Throwable t) { log("rawlens: erro " + t); }
    return null;
  }
  /** Compensacao extra no BaselineExposure do DNG, em centesimos de ponto. Padrao 0, como o ProShot. */
  public static long dngExtraEv() { return Math.round(prop("debug.clone.dngev", 0f) * 100f); }
  /** DNG: troca o resultado da camera logica pelo do sensor que gerou a imagem (lente, cor, ruido, sombreamento). */
  public static android.hardware.camera2.CaptureResult rawResult(android.hardware.camera2.CaptureResult r) {
    String id = rawBound;
    if (id == null) return r;
    try {
      if (r instanceof android.hardware.camera2.TotalCaptureResult) {
        android.hardware.camera2.CaptureResult p = ((android.hardware.camera2.TotalCaptureResult) r).getPhysicalCameraResults().get(id);
        log("rawfisica: dados do sensor " + id + (p == null ? " AUSENTES" : " ok"));
        if (p != null) return p;
      } else log("rawfisica: resultado sem dados fisicos (" + (r == null ? "nulo" : r.getClass().getName()) + ")");
    } catch (Throwable t) { log("rawfisica: erro resultado " + t); }
    return r;
  }

  // Disparo cancelado (arrastar para o burst, segurar para o video): o app joga o JPG fora, o DNG vai junto.
  private static volatile String rawPendente, rawEntregueNome, dngDescartado;
  public static void rawPlanejado(String carimbo) { rawPendente = carimbo; dngDescartado = null; }
  public static void rawEntregue() { if (rawPendente != null) rawEntregueNome = rawPendente; rawPendente = null; }
  public static void rawDescartar() {
    String n = rawPendente;
    rawPendente = null;
    if (n == null || n.equals(rawEntregueNome)) return;   // mesmo segundo de uma foto ja entregue: nao apaga nada
    dngDescartado = n;
    dngApagar(n);
  }
  public static boolean dngPode(String n) { return n == null || !n.equals(dngDescartado); }
  public static void dngGravado(String n) { if (!dngPode(n)) dngApagar(n); }
  private static void dngApagar(final String n) {
    new Thread(new Runnable() { @Override public void run() {
      try {
        int k = Raw.app().getContentResolver().delete(android.provider.MediaStore.Images.Media.getContentUri("external_primary"),
            "_display_name=? AND relative_path=?", new String[] {n + ".dng", "DCIM/Camera/"});
        log("raw: disparo cancelado " + n + ", DNG apagado=" + k);
      } catch (Throwable t) { log("raw: apagar " + t); }
    } }, "dng-cancelado").start();
  }
  private static void manualChanged() {
    log("manual: iso=" + manualIso + " ns=" + manualNs + " ev=" + manualEv + " foco=" + manualFocus + " k=" + manualKelvin);
    manualResend();
  }

  private static void manualAuto(int item) {
    if (item == 1) manualIso = 0;
    else if (item == 2) manualNs = 0;
    else if (item == 3) manualEv = null;
    else if (item == 4) manualFocus = -1;
    else if (item == 5 || item == 6) manualKelvin = 0;
    else return;
    manualChanged();
  }

  /** Gancho em a8/b: toque no botao AUTO/MANUAL (ou AF/MF) do seletor, antes de o app reposicionar. */
  public static void proToggle(int item, boolean auto) {
    if (!manualCam()) return;
    log("probar: toque item=" + item + " auto=" + auto);
    if (auto) manualAuto(item); else manualOn(item);
  }

  public static boolean proFocusMenu(boolean menu) { return menu; }

  /** Botao AUTO -> MANUAL (ou AF -> MF): fixa o valor que a camera esta usando agora. */
  private static void manualOn(int item) {
    try {
      if (item == 1 && manualIso <= 0) {
        android.content.Context cx = (android.content.Context) lastCam;
        String[] names = cx.getResources().getStringArray(cx.getResources().getIdentifier("iso_value", "array", cx.getPackageName()));
        for (int i = 0; i < names.length; i++) {
          String d = names[i].replaceAll("\\D", "");
          if (d.isEmpty()) continue;
          int v = Integer.parseInt(d);
          if (manualIso == 0 || Math.abs(v - seenIso) < Math.abs(manualIso - seenIso)) { manualIso = v; lastVal[1] = i + 1; }
        }
      } else if (item == 2 && manualNs <= 0) {
        int best = 1;
        for (int i = 2; i < 39; i++) if (Math.abs(shutterNs(i) - seenNs) < Math.abs(shutterNs(best) - seenNs)) best = i;
        lastVal[2] = best;
        manualNs = shutterNs(best);
      } else if (item == 4 && manualFocus < 0) {
        manualFocus = (int) Math.max(0, Math.round(4096 - lastVal[4] * 20.48));
      } else if (item == 5 && manualKelvin <= 0) {
        manualKelvin = lastVal[5] * 100;
      } else return;
      manualChanged();
    } catch (Throwable t) { log("probar: manual " + item + " " + t); }
  }

  private static Object jeAt(String field, int step) throws Exception {
    java.lang.reflect.Field fl = Class.forName("je.a").getDeclaredField(field);
    fl.setAccessible(true);
    return ((java.util.List<?>) fl.get(null)).get(step);
  }

  /** Lista de velocidades do Pro; o texto de cada item traz valueNanoSec e displayStringResId. */
  private static java.util.List<?> tabelaObturador() throws Exception {
    Class<?> h1 = Class.forName("te.h1");
    Object pro = null;
    for (Object c : h1.getEnumConstants()) if (((Enum<?>) c).name().equals("PRO")) pro = c;
    for (java.lang.reflect.Method m : Class.forName("te.i1").getDeclaredMethods())
      if (m.getName().equals("e") && m.getParameterTypes().length == 1 && m.getParameterTypes()[0] == h1) {
        m.setAccessible(true);
        return (java.util.List<?>) m.invoke(null, pro);
      }
    return null;
  }

  private static long itemNs(String it) {
    java.util.regex.Matcher mt = java.util.regex.Pattern.compile("valueNanoSec=(\\d+)").matcher(it);
    return mt.find() ? Long.parseLong(mt.group(1)) : 0;
  }

  private static String itemNome(String it) {
    java.util.regex.Matcher name = java.util.regex.Pattern.compile("displayStringResId=(\\d+)").matcher(it);
    return name.find() && lastCam instanceof android.content.Context
        ? ((android.content.Context) lastCam).getString(Integer.parseInt(name.group(1))) : null;
  }

  private static long shutterNs(int step) throws Exception {
    java.util.List<?> tab = tabelaObturador();
    if (tab == null) return 0;
    String it = String.valueOf(tab.get(step));
    String nome = itemNome(it);
    if (nome != null) shutterName = nome;
    log("probar: obturador " + step + " = " + shutterName);
    return itemNs(it);
  }

  // ---- Valores do automatico na barra (como a camera oficial), no passo do seletor mais perto ----
  private static long[] isoVals, tempoVals;
  private static String[] isoNomes, tempoNomes;
  private static final IsoDial.Estavel isoMostrado = new IsoDial.Estavel(), tempoMostrado = new IsoDial.Estavel();

  /** {tempo, iso} que valem agora para os controles em automatico; null = ainda sem medida. */
  private static long[] autoAgora() {
    if (!medido) return null;
    if (isoPedido() > 0 || exposureNs() > 0) return manualExp();   // o outro compensa: o que a foto vai levar
    if (Caps.rawOn() && "0".equals(camBase()) && (tempoLimite() > 0 || isoLimite() > 0)) {   // com RAW a foto aplica o limite
      long[] e = Limites.prenderExposicao(seenNs, seenIso, tempoLimite(), isoLimite(), isoMin(), isoMax(), 66666667L);
      if (e != null) return e;
    }
    return new long[] { seenNs, seenIso };
  }

  private static String autoIsoTexto(long[] e) {
    try {
      if (e == null) return "AUTO";
      if (isoVals == null) {
        android.content.Context cx = (android.content.Context) lastCam;
        String[] nomes = cx.getResources().getStringArray(cx.getResources().getIdentifier("iso_value", "array", cx.getPackageName()));
        long[] v = new long[nomes.length];
        for (int i = 0; i < nomes.length; i++) { String d = nomes[i].replaceAll("\\D", ""); v[i] = d.isEmpty() ? 0 : Long.parseLong(d); }
        isoNomes = nomes;
        isoVals = v;
      }
      int i = isoMostrado.passo(isoVals, e[1], 0.05);
      return i < 0 ? "AUTO" : isoNomes[i];
    } catch (Throwable t) { log("barra: iso " + t); return "AUTO"; }
  }

  private static String autoTempoTexto(long[] e) {
    try {
      if (e == null) return "AUTO";
      if (tempoVals == null) {
        java.util.List<?> tab = tabelaObturador();
        long[] v = new long[tab.size()];
        String[] n = new String[tab.size()];
        for (int i = 0; i < v.length; i++) { String it = String.valueOf(tab.get(i)); n[i] = itemNome(it); v[i] = n[i] == null ? 0 : itemNs(it); }
        tempoNomes = n;
        tempoVals = v;
      }
      int i = tempoMostrado.passo(tempoVals, e[0], 0.05);
      return i < 0 ? "AUTO" : comSegundos(tempoNomes[i]);
    } catch (Throwable t) { log("barra: velocidade " + t); return "AUTO"; }
  }

  private static String comSegundos(String tempo) { return tempo.endsWith("s") ? tempo : tempo + "s"; }   // como a oficial

  /** Gancho em xd.i.z: o seletor escolheu um passo (1 ISO, 2 velocidade, 3 EV, 4 foco, 5 Kelvin). */
  public static void proSlider(int item, int step) {
    try {
      if (!manualCam()) return;
      if (item == 1) {
        int code = (Integer) jeAt("d", step);
        android.content.Context cx = (android.content.Context) lastCam;
        String[] names = cx.getResources().getStringArray(cx.getResources().getIdentifier("iso_value", "array", cx.getPackageName()));
        String digits = names[code - 1].replaceAll("\\D", "");
        lastVal[1] = code;
        manualIso = digits.isEmpty() ? 0 : Integer.parseInt(digits);
      } else if (item == 2) {
        lastVal[2] = step + 1;                   // o app le a lista na posicao seguinte (xd.i.z)
        manualNs = shutterNs(step + 1);
      } else if (item == 3) {
        lastVal[3] = (Integer) jeAt("e", step);
        manualEv = lastVal[3];
      } else if (item == 4) {
        lastVal[4] = step;
        manualFocus = (int) Math.max(0, Math.round(4096 - step * 20.48));
      } else if (item == 5) {
        lastVal[5] = (Integer) jeAt("f", step);
        manualKelvin = lastVal[5] * 100;
      } else return;
      manualChanged();
    } catch (Throwable t) { log("probar: slider " + item + " " + step + " " + t); }
  }

  /** Gancho em xd.p0: D e o X que fecha o controle; v marca o item aberto ou fechado. So registra no log:
   *  fechar mantem o valor, como no Pro. Voltar ao automatico e o botao AUTO/AF ou o toque duplo no item. */
  public static void proButton(String which, int item, boolean flag) {
    if (!manualCam()) return;
    log("probar: botao " + which + " item=" + item + " flag=" + flag);
  }

  /** Gancho em ge.h.A: o app reposiciona o seletor com o valor salvo (no Foto nada e salvo); usa o nosso. */
  public static int proOpenStep(int item, int value, boolean auto) {
    if (!manualCam() || item < 1 || item > 5) return value;
    try {
      if (item == 2 && lastVal[2] < 0) {          // partida em 1/60
        int i = 0;
        while (shutterNs(i) < 16000000L) i++;
        lastVal[2] = i;
      }
      if (item == 1) return Math.max(lastVal[1], IsoDial.codigo(nomesIso(), pisoIsoSeletor()));   // comeca no piso da lente
    } catch (Throwable t) { log("probar: partida " + t); return value; }
    return lastVal[item];
  }

  public static boolean proOpenAuto(int item, int value, boolean auto) {
    if (!manualCam()) return auto;
    if ((item == 1 && manualIso > 0) || (item == 2 && manualNs > 0) || (item == 3 && manualEv != null)
        || (item == 4 && manualFocus >= 0) || (item == 5 && manualKelvin > 0)) return false;
    return auto;
  }

  // ---------- Barra nativa do Pro no modo Foto (debug.clone.probar=1) ----------
  private static java.lang.ref.WeakReference<android.view.View> proView;
  private static volatile java.lang.ref.WeakReference<Object> proOwner = new java.lang.ref.WeakReference<Object>(null);

  private static void proStep(String name, java.util.concurrent.Callable<?> c) {
    try { c.call(); log("probar: " + name + " ok"); }
    catch (java.lang.reflect.InvocationTargetException e) { Log.w("CloneFix", "probar: " + name + " falhou", e.getCause()); }
    catch (Throwable e) { Log.w("CloneFix", "probar: " + name + " falhou", e); }
  }

  /** A barra so aparece no modo Foto com a camera traseira; o botao de dicas do Pro fica escondido. */
  private static void proWatch(final android.app.Activity a, final android.view.View v) {
    if (a.isDestroyed()) return;
    try {
      if (!camBase().equals(barCam)) {          // trocou de camera: comeca no automatico
        barCam = camBase();
        focusMulti = 0;
        appFocusType = 0;
        manualIso = 0; manualNs = 0; manualEv = null; manualFocus = -1; manualKelvin = 0;
        lenteEsquecer();
      }
      proAttach(v);
      proPlace(a, v);
      if (manualCam()) { proLabels(v); focusUi(v); }
      topSlots(a.getWindow().getDecorView(), manualCam());
      hideQuickEntry(a.getWindow().getDecorView(), manualCam());
      zoomGuard(a.getWindow().getDecorView(), v);
      if (manualCam()) isoFaixa(v);
      int want = manualCam() ? android.view.View.VISIBLE : android.view.View.GONE;
      if (v.getVisibility() != want) v.setVisibility(want);
      android.view.View tips = v.findViewById(a.getResources().getIdentifier("tips_button", "id", a.getPackageName()));
      if (tips != null && tips.getVisibility() == android.view.View.VISIBLE) tips.setVisibility(android.view.View.GONE);
    } catch (Throwable t) {          // um erro nao pode parar o vigia: e ele que repoe a barra a cada volta ao app
      String e = String.valueOf(t);
      if (!e.equals(proErroVigia)) { proErroVigia = e; Log.w("CloneFix", "probar: vigia", t); }
    }
    a.getWindow().getDecorView().postDelayed(() -> proWatch(a, v), 250);
  }
  private static String proErroVigia = "";

  private static volatile Object proMgr;
  private static android.graphics.Rect proRect;

  /** Mesma camada em que o app poe a tela de cada modo; ele limpa a camada ao trocar de modo, entao repoe. */
  private static void proAttach(android.view.View v) {
    if (v.getParent() != null || Caps.appMode != 0 || proMgr == null) return;
    try {
      android.view.View photo = (android.view.View) dfield(dfield(proMgr, "g"), "a");
      android.view.ViewGroup layer = (android.view.ViewGroup) photo.getParent();
      if (layer == null) return;
      layer.addView(v, new android.view.ViewGroup.LayoutParams(-1, -1));
      proRect = null;
      log("probar: tela reposta");
    } catch (Throwable t) { Log.w("CloneFix", "probar: anexar", t); }
  }

  private static void proPlace(android.app.Activity a, android.view.View v) {
    try {
      if (proMgr == null) return;
      java.lang.reflect.Field fo = Class.forName("wc.n").getDeclaredField("i");
      fo.setAccessible(true);
      Object photo = dfield(dfield(proMgr, "g"), "a");
      int o = fo.getInt(photo);
      if (o != fo.getInt(v) || proGirando) {
        proGirando = true;           // wc.n.a guarda o valor antes de aplicar: sem isto um erro nao seria refeito
        Class.forName("wc.n").getMethod("a", int.class).invoke(v, o);
        proGirando = false;
        log("probar: orientacao " + o);
      }
      Object pm = dfield(a, "f");
      android.graphics.Rect r = (android.graphics.Rect) pm.getClass().getMethod("i").invoke(pm);
      if (r != null && !r.equals(proRect)) {
        v.getClass().getMethod("setPreviewRect", android.graphics.Rect.class).invoke(v, r);
        proRect = new android.graphics.Rect(r);       // so depois de aplicado: um erro e refeito no proximo passo
        log("probar: previa " + r);
      }
      proErroPosicao = "";
    } catch (Throwable t) {
      // Um erro passageiro (tela em transicao) nao pode desligar a barra: antes proMgr virava null e, na proxima
      // vez que o app remontava a camada (troca de modo), ela nunca mais voltava. Tenta de novo no proximo passo.
      String e = String.valueOf(t) + " / " + t.getCause();
      if (!e.equals(proErroPosicao)) { proErroPosicao = e; Log.w("CloneFix", "probar: posicao", t); }
    }
  }
  private static String proErroPosicao = "";
  private static boolean proGirando;

  /** O antigo menu inferior ("Controles rapidos", quatro pontos) nao tem uso no Foto com a barra: tamanho zero,
   *  que vale mesmo quando o app volta a mostra-lo, e nao recebe toque. */
  private static void hideQuickEntry(android.view.View root, boolean hide) {
    android.view.View b = byId(root, "quick_setting_entry_button");
    float s = hide ? 0f : 1f;
    if (b != null && b.getScaleX() != s) { b.setScaleX(s); b.setScaleY(s); }
  }

  private static boolean labelsLogged;

  private static android.view.View findByName(android.view.View v, String end) {
    if (v.getClass().getName().endsWith(end)) return v;
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        android.view.View r = findByName(g.getChildAt(i), end);
        if (r != null) return r;
      }
    }
    return null;
  }

  /** A barra mostraria os valores salvos do modo Pro; escreve nela o que vale agora no Foto ("A" so no automatico). */
  private static void proLabels(android.view.View root) {
    try {
      android.view.View panel = findByName(root, ".CollapsedPanelView");
      if (panel == null) return;
      Object ad = panel.getClass().getMethod("getViewAdapter").invoke(panel);
      java.lang.reflect.Field list = Class.forName("ce.c").getDeclaredField("b");
      list.setAccessible(true);
      java.util.List<?> items = (java.util.List<?>) list.get(ad);
      java.lang.reflect.Method changed = ad.getClass().getMethod("notifyItemChanged", int.class);
      Class<?> m = Class.forName("l8.m");
      java.lang.reflect.Field id = m.getDeclaredField("a"), auto = m.getDeclaredField("d"), text = m.getDeclaredField("f");
      id.setAccessible(true); auto.setAccessible(true); text.setAccessible(true);
      StringBuilder seen = new StringBuilder();
      long[] autoE = manualIso <= 0 || manualNs <= 0 ? autoAgora() : null;
      for (int i = 0; i < items.size(); i++) {
        Object it = items.get(i);
        int item = id.getInt(it);
        seen.append(item).append('=').append(text.get(it)).append(auto.getBoolean(it) ? "(A) " : " ");
        String s;
        boolean a;
        if (item == 1) { a = manualIso <= 0; s = a ? autoIsoTexto(autoE) : String.valueOf(Limites.isoEfetivo(manualIso, pisoIsoSeletor(), isoMax())); }
        else if (item == 2) {
          a = manualNs <= 0;
          s = a ? autoTempoTexto(autoE) : shutterName != null ? comSegundos(shutterName) : manualNs >= 300000000L ? new java.text.DecimalFormat("0.#").format(manualNs / 1e9) + "s" : "1/" + Math.round(1e9 / manualNs) + "s";
        } else if (item == 3) {
          a = manualEv == null;
          s = a || manualEv == 0 ? "\u00b10.0" : String.format(java.util.Locale.US, "%+.1f", manualEv / 10.0);
        } else if (item == 4) { a = manualFocus < 0; s = a ? "AF" : "MF"; }
        else if (item == 5) {                  // o que a camera aplica; "A" enquanto ninguem escolheu (nem o app guardou um manual)
          int k = manualKelvin > 0 ? manualKelvin : resKelvin;
          a = manualKelvin <= 0 && !resWbManual; s = k <= 0 ? "AUTO" : k + "K";
        }
        else continue;
        if (a != auto.getBoolean(it) || !s.equals(text.get(it))) {
          if (prop("debug.clone.reqlog", 0f) != 0f) log("probar: muda " + item + " " + text.get(it) + " -> " + s);
          auto.setBoolean(it, a);
          text.set(it, s);
          changed.invoke(ad, i);
        }
      }
      proHookReset(panel);
      proHookFocusTap(panel, panel);
      if (!labelsLogged) { labelsLogged = true; log("probar: itens " + seen); }
    } catch (Throwable t) { if (!labelsLogged) { labelsLogged = true; Log.w("CloneFix", "probar: rotulos", t); } }
  }

  /** O botao de restaurar da barra: volta todos os controles do Foto para automatico (o toque segue para o app). */
  private static void proHookReset(android.view.View panel) {
    int rid = panel.getResources().getIdentifier("collapsed_reset_item", "id", panel.getContext().getPackageName());
    android.view.View icon = rid == 0 ? null : panel.findViewById(rid);
    if (icon == null || !(icon.getParent() instanceof android.view.View)) return;
    ((android.view.View) icon.getParent()).setOnTouchListener((v, e) -> {
      if (e.getAction() == android.view.MotionEvent.ACTION_UP) {
        final android.view.View root = v.getRootView();
        for (int item : new int[]{1, 2, 3, 4, 5}) autoItem(item, root);
      }
      return true;                       // o reset do app tambem trocava a lente para 0,6x
    });
  }
  /** Botoes EV e WB da barra superior ficaram redundantes no Foto: invisiveis, a vaga fica reservada. */
  private static void topSlots(android.view.View v, boolean hide) {
    CharSequence d = v.getContentDescription();
    if (d != null) {
      String s = d.toString();
      if (s.equals("Exposi\u00e7\u00e3o") || s.equals("Balan\u00e7o de branco") || s.equals("Exposure") || s.equals("White balance")) {
        android.view.View p = v;                       // o botao da barra (nao o item da barra de baixo)
        int id = p.getId();
        if (id != android.view.View.NO_ID && "quick_setting_button_main".equals(p.getResources().getResourceEntryName(id))) {
          int want = hide ? android.view.View.INVISIBLE : android.view.View.VISIBLE;
          if (p.getVisibility() != want) p.setVisibility(want);
          return;
        }
      }
    }
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) topSlots(g.getChildAt(i), hide);
    }
  }

  private static android.view.View byId(android.view.View root, String name) {
    int id = root.getResources().getIdentifier(name, "id", root.getContext().getPackageName());
    return id == 0 ? null : root.findViewById(id);
  }

  private static int appFocusType = 0;      // ultimo tipo escolhido no menu do app (1 = Manual)
  private static long focusTapAt = 0;

  /** Mantem o botao do app (AF/MF nativo) de acordo: arrastar o seletor em AF passa o app para Manual. */
  private static void focusUi(android.view.View root) {
    if (manualFocus >= 0 && appFocusType != 1) { appFocusType = 1; focusMenu(root, 1); }
    if (manualFocus < 0) focusTitle(root);
  }

  private static String appString(android.view.View v, String name) {
    int id = v.getResources().getIdentifier(name, "string", v.getContext().getPackageName());
    return id == 0 ? null : v.getResources().getString(id);
  }

  /** Em AF o seletor mostra o modo escolhido ("AF multiplo" ou "AF centro") no lugar de "Foco automatico". */
  private static void focusTitle(android.view.View root) {
    android.view.View slider = byId(root, "focus_slider");
    if (slider == null || !slider.isShown()) return;
    android.view.View level = byId(slider, "dialer_level");
    if (!(level instanceof android.widget.TextView)) return;
    String now = String.valueOf(((android.widget.TextView) level).getText());
    String centro = java.util.Locale.getDefault().getLanguage().equals("pt") ? "AF centro" : appString(root, "focus_slider_title_center_af");
    String multi = appString(root, "focus_slider_title_multi_af");
    String want = focusMulti == 1 ? multi : centro;
    if (want == null || want.equals(now)) return;
    // so troca titulos de autofoco; numeros do foco manual ficam como estao
    if (!(now.equals(appString(root, "focus_slider_title_af")) || now.equals(appString(root, "focus_slider_title_center_af"))
        || now.equals(multi) || now.equals(centro))) return;
    android.view.View box = findByName(root, ".ProSliderContainerView");
    if (box == null) return;
    try { box.getClass().getMethod("w", int.class, String.class).invoke(box, 4, want); log("probar: titulo do foco " + want); }
    catch (Throwable t) { log("manual: titulo do foco " + t); }
  }

  /** Aciona a opcao do menu de foco do proprio app (1 Manual, 2 Multiplo, 3 Centro). */
  private static boolean focusMenu(android.view.View root, int type) {
    android.view.View menu = findByName(root, ".FocusControlPanelView");
    if (menu == null) return false;
    try { menu.getClass().getMethod("b", int.class).invoke(menu, type); return true; }
    catch (Throwable t) { log("manual: menu de foco " + t); return false; }
  }

  /** Volta um controle ao automatico, tanto o nosso valor quanto o ajuste guardado pelo app. */
  private static void autoItem(int item, android.view.View root) {
    if (item == 4) {
      int type = focusMulti == 1 ? 2 : 3;
      if (manualFocus >= 0 && !focusMenu(root, type)) focusType(type);
      if (root != null) root.postDelayed(() -> seletorNoAuto(4, root), 200);
      return;
    }
    android.view.View bar = proView == null ? null : proView.get();
    try {
      if (bar != null && item != 3) bar.getClass().getMethod("v", int.class, boolean.class).invoke(bar, item, true);
    } catch (Throwable t) { log("manual: auto do app " + item + " " + t); }
    if (item == 3) lastVal[3] = 0;
    if (item == 5) resKelvin = 0;
    manualAuto(item);
    seletorNoAuto(item, root);
  }

  /** Com o controle aberto, o seletor acompanha a volta ao automatico (botao AUTO e a roda). */
  private static void seletorNoAuto(int item, android.view.View root) {
    String[] nomes = {"iso_slider", "shutter_speed_slider", "exposure_slider", "focus_slider", "wb_slider"};
    android.view.View box = root == null ? null : findByName(root, ".ProSliderContainerView");
    if (box == null || item < 1 || item > nomes.length) return;
    android.view.View s = byId(box, nomes[item - 1]);
    if (s == null || !s.isShown()) return;
    try {
      java.lang.reflect.Field k = box.getClass().getDeclaredField("k");
      k.setAccessible(true);
      Object p = k.get(box);
      p.getClass().getMethod("A", int.class, int.class, boolean.class).invoke(p, item, 0, true);   // valor vem de proOpenStep
      log("probar: seletor " + item + " no auto");
    } catch (Throwable t) { log("probar: seletor " + item + " " + t); }
  }

  /** Dois toques num item da barra voltam ao automatico, como no Pro. */
  private static void proHookFocusTap(final android.view.View panel, android.view.View v) {
    CharSequence d = v.getContentDescription();
    String name = d == null ? "" : d.toString();
    final int item = java.util.Arrays.asList("ISO", "SPEED", "EV", "FOCUS", "WB").indexOf(name) + 1;
    if (item > 0) {
      v.setOnTouchListener((x, e) -> {
        if (e.getAction() == android.view.MotionEvent.ACTION_UP) {
          long now = android.os.SystemClock.uptimeMillis();
          boolean dois = item == focusTapItem && now - focusTapAt < 500;
          focusTapItem = item;
          focusTapAt = dois ? 0 : now;
          if (dois) {
            log("probar: toque duplo no item " + item);
            final android.view.View root = x.getRootView();
            x.postDelayed(() -> autoItem(item, root), 120);
          }
        }
        return false;
      });
      return;
    }
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) proHookFocusTap(panel, g.getChildAt(i));
    }
  }

  private static String isoFaixaFeita = "";
  /** O app calcula a faixa do seletor de ISO (ge/h.t) e monta os rotulos (ge/r.t2) so ao criar a barra, mas o topo
   *  muda com a camera e o RAW (IsoDial.teto). Quando mudam, refaz; um ISO escolhido acima do topo novo desce ao topo. */
  private static void isoFaixa(android.view.View bar) {
    try {
      android.view.View box = findByName(bar, ".ProSliderContainerView");
      if (box == null) return;
      java.lang.reflect.Field k = box.getClass().getDeclaredField("k");
      k.setAccessible(true);
      Object p = k.get(box);
      if (p == null) return;
      String chave = System.identityHashCode(p) + " " + camBase() + " " + rawPhysLens + " " + isRawActive() + " " + sensorIso();
      if (chave.equals(isoFaixaFeita)) return;
      isoMostrado.esquecer(); tempoMostrado.esquecer();   // lente ou camera nova: o rotulo do automatico recomeca
      p.getClass().getMethod("t").invoke(p);
      int teto = isoMax();
      if (manualIso > teto) {
        android.content.Context cx = (android.content.Context) lastCam;
        String[] nomes = cx.getResources().getStringArray(cx.getResources().getIdentifier("iso_value", "array", cx.getPackageName()));
        manualIso = teto;
        lastVal[1] = IsoDial.codigo(nomes, teto);
        manualChanged();
      }
      Object dial = box.getClass().getMethod("c", int.class).invoke(box, 1);
      if (dial == null) return;
      Class<?> r = Class.forName("ge.r");
      r.getMethod("t2", r, int.class).invoke(null, dial, 1);
      android.view.View s = byId(box, "iso_slider");
      if (s != null && s.isShown()) p.getClass().getMethod("A", int.class, int.class, boolean.class).invoke(p, 1, 0, true);
      isoFaixaFeita = chave;
      log("iso: faixa refeita (" + chave + ", teto " + teto + ")");
    } catch (Throwable t) { log("iso: faixa " + t); }
  }

  /** Com um controle aberto os botoes de zoom ficam escondidos (ao voltar ao app eles reapareciam por baixo). */
  private static boolean zoomHidden;
  private static void zoomGuard(android.view.View decor, android.view.View bar) {
    android.view.View zoom = byId(decor, "zoom_button_list_layout");
    if (zoom == null) return;
    boolean open = false;
    android.view.View box = findByName(bar, ".ProSliderContainerView");
    if (manualCam() && box instanceof android.view.ViewGroup && box.isShown()) {
      for (String n : new String[]{"iso_slider", "shutter_speed_slider", "exposure_slider", "focus_slider", "wb_slider", "focus_control_panel"}) {
        android.view.View s = byId(bar, n);
        if (s != null && s.isShown() && s.getAlpha() > 0f) { open = true; break; }
      }
    }
    if (open && zoom.getVisibility() == android.view.View.VISIBLE) { zoom.setVisibility(android.view.View.INVISIBLE); zoomHidden = true; }
    else if (!open && zoomHidden) { if (zoom.getVisibility() == android.view.View.INVISIBLE) zoom.setVisibility(android.view.View.VISIBLE); zoomHidden = false; }
  }

  // ---- WB que a camera esta aplicando (o ajuste manual do app sobrevive a troca de camera) ----
  private static android.hardware.camera2.CaptureResult.Key<Integer> chaveKelvin;
  /** A chave que o app usa (a enumeracao de getKeys nao traz o valor); 0 se a camera nao informar. */
  @SuppressWarnings("unchecked")
  private static int kelvinDoResultado(android.hardware.camera2.TotalCaptureResult r) {
    try {
      if (chaveKelvin == null)
        chaveKelvin = (android.hardware.camera2.CaptureResult.Key<Integer>) Class.forName("com.samsung.android.camera.core2.local.vendorkey.SemCaptureResult").getField("G").get(null);
      Integer v = r.get(chaveKelvin);
      return v == null ? 0 : v;
    } catch (Throwable t) { log("barra: kelvin " + t); return 0; }
  }

  private static volatile int resKelvin = 0;
  private static volatile boolean resWbManual;
  private static long wbSeenAt;
  private static void wbSeen(android.hardware.camera2.TotalCaptureResult r) {
    long now = android.os.SystemClock.uptimeMillis();
    if (Caps.appMode != 0 || now - wbSeenAt < 250) return;
    wbSeenAt = now;
    fisica = r.get(android.hardware.camera2.CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID);
    if (prop("debug.clone.reqlog", 0f) != 0f) log("probar: fisica " + fisica + " camera " + Caps.cam);
    Integer awb = r.get(android.hardware.camera2.CaptureResult.CONTROL_AWB_MODE);
    int k = kelvinDoResultado(r);
    if (prop("debug.clone.reqlog", 0f) != 0f) log("probar: wb modo " + awb + " kelvin " + k
        + " ganhos " + r.get(android.hardware.camera2.CaptureResult.COLOR_CORRECTION_GAINS)
        + " matriz " + r.get(android.hardware.camera2.CaptureResult.COLOR_CORRECTION_TRANSFORM));
    if (awb != null && awb == 1 && k > 0 && frontal(Caps.cam)) {       // referencia para o manual da frontal
      android.hardware.camera2.params.RggbChannelVector g = r.get(android.hardware.camera2.CaptureResult.COLOR_CORRECTION_GAINS);
      android.hardware.camera2.params.ColorSpaceTransform m = r.get(android.hardware.camera2.CaptureResult.COLOR_CORRECTION_TRANSFORM);
      if (g != null && m != null && g.getGreenEven() > 0)
        wbAutomatico.put(Caps.cam, new Object[] { g.getRed() / g.getGreenEven(), g.getBlue() / g.getGreenEven(), k, m });
    }
    resWbManual = awb != null && awb == 101;
    if (resWbManual && k <= 0) k = lastVal[5] * 100;
    resKelvin = IsoDial.kelvinEstavel(k, resKelvin);
  }

  // ---- Descarta os quadros lentos ja na fila quando a velocidade fica mais rapida ----
  private static java.lang.ref.WeakReference<Object> session = new java.lang.ref.WeakReference<Object>(null);
  private static volatile long sentNs = 0;
  public static void sessionSeen(Object s) { if (session.get() != s) session = new java.lang.ref.WeakReference<Object>(s); }
  private static void flushSlowFrames() { flushSlow(manualNs > 0 ? Math.min(manualNs, 1000000000L) : 0); }
  private static void flushSlow(long next) {
    if (sentNs < 200000000L || next >= sentNs / 2 || prop("debug.clone.flush", 1f) == 0f) return;
    Object s = session.get();
    if (!(s instanceof android.hardware.camera2.CameraCaptureSession)) return;
    try { ((android.hardware.camera2.CameraCaptureSession) s).abortCaptures(); log("manual: fila de quadros lentos descartada"); }
    catch (Throwable t) { log("manual: descarte " + t); }
    sentNs = next;
  }
  /** O modo Foto ja tem o controlador de que a barra precisa? */
  private static boolean proReady(android.app.Activity a) {
    try {
      for (Class<?> c = a.getClass(); c != null; c = c.getSuperclass())
        for (java.lang.reflect.Field fl : c.getDeclaredFields()) {
          if (java.lang.reflect.Modifier.isStatic(fl.getModifiers())) continue;
          fl.setAccessible(true);
          Object m = fl.get(a);
          if (m == null || !m.getClass().getName().equals("com.sec.android.app.camera.shootingmode.d")) continue;
          if (dfield(m, "m") == null || dfield(m, "f") == null) return false;
          Object photo = dfield(dfield(m, "g"), "b");
          Class<?> base = Class.forName("wc.m");
          return photo != null && base.getField("k").get(photo) != null && base.getField("l").get(photo) != null
              && dfield(dfield(m, "g"), "a") != null && ((android.view.View) dfield(dfield(m, "g"), "a")).getParent() != null;
        }
    } catch (Throwable ignored) { }
    return false;
  }

  private static void proBarEnsure() {
    if (prop("debug.clone.probar", 1f) == 0f) return;
    final Object cam = lastCam;
    if (!(cam instanceof android.app.Activity) || proOwner.get() == cam) return;
    proOwner = new java.lang.ref.WeakReference<Object>(cam);
    manualIso = 0; manualNs = 0; manualEv = null; manualFocus = -1; manualKelvin = 0; lenteEsquecer();     // tela nova comeca no automatico
    final android.app.Activity a = (android.app.Activity) cam;
    a.getWindow().getDecorView().postDelayed(new Runnable() { int tentativas = 0, falhas = 0; public void run() {
      try {
        if (a.isDestroyed()) return;
        if (!manualCam()) { proOwner = new java.lang.ref.WeakReference<Object>(null); return; }   // saiu do Foto antes de montar: o proximo pedido no Foto recomeca
        if (!proReady(a)) {                    // monta so com o app pronto (montada antes, a barra fica sem ligacao)
          if (tentativas++ == 60) log("probar: app demorando, continuo tentando");
          a.getWindow().getDecorView().postDelayed(this, tentativas < 60 ? 100 : 1000);
          return;
        }
        Class<?> vC = Class.forName("xd.p0"), pC = Class.forName("xd.t"), sC = Class.forName("l9.s"), gC = Class.forName("wc.g"), base = Class.forName("wc.m");
        Object[] pair = (Object[]) Class.forName("br.clone.ProBar").getMethod("create", Class.forName("com.sec.android.app.camera.Camera"), int.class)
            .invoke(null, a, (int) prop("debug.clone.probarid", 3f));
        final android.view.View v = (android.view.View) pair[0];
        final Object pr = pair[1];
        proView = new java.lang.ref.WeakReference<android.view.View>(v);
        proStep("setPresenter", () -> vC.getMethod("setPresenter", gC).invoke(v, pr));
        proStep("inflate", () -> vC.getMethod("y").invoke(v));
        proStep("initialize", () -> vC.getMethod("initialize").invoke(v));
        if (v.findViewById(a.getResources().getIdentifier("collapsed_panel", "id", a.getPackageName())) == null)
          throw new IllegalStateException("barra sem painel");       // o inflate falhou: monta outra

        Object mgr = null;
        for (Class<?> c = a.getClass(); c != null && mgr == null; c = c.getSuperclass())
          for (java.lang.reflect.Field fl : c.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(fl.getModifiers())) continue;
            fl.setAccessible(true);
            Object o = fl.get(a);
            if (o != null && o.getClass().getName().equals("com.sec.android.app.camera.shootingmode.d")) { mgr = o; break; }
          }
        log("probar: gerenciador=" + mgr);
        if (mgr == null) throw new IllegalStateException("sem gerenciador de modos");
        proMgr = mgr; proRect = null;
        proPresenter = pr;
        proAttach(v);
        log("probar: tela adicionada em " + v.getParent());
        final Object m = mgr;
        proStep("estado", () -> {
          base.getField("i").set(pr, dfield(m, "m"));
          Object photo = dfield(dfield(m, "g"), "b");   // controlador do modo Foto atual
          base.getField("k").set(pr, base.getField("k").get(photo));
          base.getField("l").set(pr, base.getField("l").get(photo));
          return null; });
        proStep("motor", () -> base.getMethod("V0", Class.forName("z8.v0")).invoke(pr, dfield(m, "f")));
        proStep("start", () -> pC.getMethod("b1").invoke(pr));
        
        // Pela janela, e nao pela propria barra: se ela ainda nao estiver encaixada, o postDelayed da view fica
        // parado ate ela ser encaixada, e quem encaixa (proWatch) so comeca aqui: a barra nunca apareceria.
        a.getWindow().getDecorView().postDelayed(() -> {
          proStep("mostrar", () -> {
            int id = a.getResources().getIdentifier("collapsed_panel", "id", a.getPackageName());
            android.view.View cp = v.findViewById(id);
            cp.setVisibility(android.view.View.VISIBLE); cp.setAlpha(1f);
            log("probar: painel " + cp.getWidth() + "x" + cp.getHeight() + " filhos=" + ((android.view.ViewGroup) cp).getChildCount());
            return null; });
          proWatch(a, v);        // fora do passo: um erro nele nao pode deixar a barra sem vigia
        }, 60);
      } catch (Throwable e) {
        Log.w("CloneFix", "probar: criar falhou", e);
        if (++falhas < 3) a.getWindow().getDecorView().postDelayed(this, 1000);       // tenta montar de novo
      }
    }}, 100);
  }

  private static final java.util.HashMap<Integer, String> reqSeen = new java.util.HashMap<Integer, String>();
  private static final java.util.regex.Pattern REQ_RE = java.util.regex.Pattern.compile("(?i)exposure|sensitiv|iso|shutter|aeMode|aeLock|afMode|afTrigger|focus|awb|colorTemp|whiteBalance|kelvin|wbLevel|wbColor|tint|frameDuration|aeTargetFps|lens|transient|peak|shootingMode|zsl|meter");

  /** Diagnostico (debug.clone.reqlog=1): o que vai em cada pedido de captura. */
  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void reqLog(CaptureRequest.Builder b) {
    if (b == null || prop("debug.clone.reqlog", 0f) == 0f) return;
    try {
      CaptureRequest r = b.build();
      java.util.TreeMap<String, String> m = new java.util.TreeMap<String, String>();
      boolean tudo = prop("debug.clone.reqlog", 0f) >= 2f;   // 2 = todas as chaves, para comparar pedidos
      for (CaptureRequest.Key k : r.getKeys()) {
        if (!tudo && !REQ_RE.matcher(k.getName()).find()) continue;
        Object v = r.get(k);
        String s = v instanceof int[] ? java.util.Arrays.toString((int[]) v) : v instanceof long[] ? java.util.Arrays.toString((long[]) v)
            : v instanceof float[] ? java.util.Arrays.toString((float[]) v) : String.valueOf(v);
        m.put(k.getName().replace("android.", "a.").replace("samsung.", "s."), s);
      }
      Integer intent = r.get(CaptureRequest.CONTROL_CAPTURE_INTENT);
      String s = m.toString();
      synchronized (reqSeen) {
        if (s.equals(reqSeen.get(intent))) return;
        reqSeen.put(intent, s);
      }
      for (int i = 0; i < s.length(); i += 900) log("req m=" + Caps.appMode + " i=" + intent + " " + s.substring(i, Math.min(s.length(), i + 900)));
    } catch (Throwable t) { log("req: " + t); }
  }

  public static void dualRearBuild(CaptureRequest.Builder b) {
    try {
      dualAddedTargets.remove();
      applyDual3a(b);
      manualApply(b);
      panoFrontAe(b);
      proManual(b, false);
      lanternaPrevia(b);
      limitesAuto(b);          // depois do manual: la o AE ja saiu do automatico e nada e imposto
      if ((!isDualRear() && !dualRearSessionActive()) || !dualRearAttached || b == null) return;
      android.view.Surface sp = dualAttachedPrev;
      android.view.Surface addedP = null;
      android.view.Surface addedR = null;
      if (sp != null) { b.addTarget(sp); addedP = sp; }
      Integer intent = b.get(CaptureRequest.CONTROL_CAPTURE_INTENT);
      boolean rec = intent != null && intent.intValue() == CaptureRequest.CONTROL_CAPTURE_INTENT_VIDEO_RECORD;
      android.view.Surface sr = dualAttachedRec;
      if (rec && sr != null && prop("debug.clone.dualrecb", 1f) != 0f) { b.addTarget(sr); addedR = sr; }
      if (addedP != null || addedR != null) {
        dualAddedTargets.set(new android.view.Surface[] { addedP, addedR });
      }
      if (intent == null || intent.intValue() != dualLastIntent) {
        dualLastIntent = intent == null ? -1 : intent.intValue();
        log("dualrear: requisicao intent=" + dualLastIntent + (addedR != null ? " -> +B_rec" : ""));
      }
      b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<Integer>(30, 30));
      b.set(CaptureRequest.CONTROL_ZOOM_RATIO, Float.valueOf(1.0f));
    } catch (Throwable t) {
      log("dualrear: dualRearBuild erro " + t);
    }
  }

  public static void dualRearAfterBuild(CaptureRequest.Builder b) {
    try {
      reqLog(b);
      manualRestore(b);
      android.view.Surface[] arr = dualAddedTargets.get();
      if (arr == null) return;
      dualAddedTargets.remove();
      if (b == null) return;
      if (arr[0] != null) b.removeTarget(arr[0]);
      if (arr[1] != null) b.removeTarget(arr[1]);
    } catch (Throwable t) {
      log("dualrear: dualRearAfterBuild erro " + t);
    }
  }

  /** CamDeviceImpl antes de createCaptureSession:
   *  - Em 2 traseiras (isDualRear): espera barreira CountDownLatch (1,5s, sem sleep), mescla saidas de A (physA) + B (physB) numa sessao unica.
   *  - Em 1 traseira + Frontal (dualphys=1): aplica setPhysicalCameraId(physA) na camera 0. */
  public static android.hardware.camera2.params.SessionConfiguration dualPhysSession(
      android.hardware.camera2.CameraDevice dev,
      android.hardware.camera2.params.SessionConfiguration sc) {
    try {
      Histo.pedido(lastCam);   // toda sessao nova (das quatro cameras e a cada troca de modo): o app zera o motor nela
      Monitor.pedido(lastCam); // zebra / false color desenhados pelo app: confere a escolha salva
      rawPhysStreams(dev, sc);
      if (Caps.appMode != 42 || dev == null || !"0".equals(dev.getId()) || sc == null) return sc;
      if (isDualRear()) {
        String pA = getDualPhys(), pB = getDualPhysB();
        if (dualSubPrev == null) {
          dualPendingCam = dev;
          dualPendingSc = sc;
          dualRearAttached = false; dualAttachedPrev = null; dualAttachedRec = null;
          log("dualrear: adiando createCaptureSession ate Maker B registrar superficies");
          return null;
        }
        java.util.List<android.hardware.camera2.params.OutputConfiguration> outsA = sc.getOutputConfigurations();
        if (outsA == null) return sc;
        java.util.ArrayList<android.hardware.camera2.params.OutputConfiguration> merged =
            new java.util.ArrayList<android.hardware.camera2.params.OutputConfiguration>();
        StringBuilder sb = new StringBuilder("dualrear: sessao unica pA=" + pA + " pB=" + pB + " saidas:");
        for (android.hardware.camera2.params.OutputConfiguration oc : outsA) {
          android.view.Surface s = oc.getSurface();
          int f = (s == null) ? -2 : fmtOf(s);
          android.util.Size z = (s == null) ? null : szOf(s);
          if (f == 33 && "6".equals(pA) && z != null && z.getWidth() > 3648) {
            sb.append(" [skipA-JPEG ").append(z).append("]");
          } else {
            oc.setPhysicalCameraId(pA);
            sb.append(" A(").append(f).append("/").append(z).append("->p").append(pA).append(")");
          }
          merged.add(oc);
        }
        if (dualSubPrev != null) {
          android.hardware.camera2.params.OutputConfiguration ocBp =
              new android.hardware.camera2.params.OutputConfiguration(dualSubPrev);
          ocBp.setPhysicalCameraId(pB);
          merged.add(ocBp);
          sb.append(" B_prev(").append(fmtOf(dualSubPrev)).append("/").append(szOf(dualSubPrev)).append("->p").append(pB).append(")");
        }
        if (dualSubRec != null) {
          android.hardware.camera2.params.OutputConfiguration ocBr =
              new android.hardware.camera2.params.OutputConfiguration(dualSubRec);
          ocBr.setPhysicalCameraId(pB);
          merged.add(ocBr);
          sb.append(" B_rec(").append(fmtOf(dualSubRec)).append("/").append(szOf(dualSubRec)).append("->p").append(pB).append(")");
        }
        final android.hardware.camera2.CameraCaptureSession.StateCallback origCb = sc.getStateCallback();
        final PassiveCamDevice pd = dualSubDev;
        android.hardware.camera2.CameraCaptureSession.StateCallback wrapCb =
            new android.hardware.camera2.CameraCaptureSession.StateCallback() {
              public void onConfigured(android.hardware.camera2.CameraCaptureSession s) {
                if (origCb != null) origCb.onConfigured(s);
                if (pd != null) pd.notifyConfigured();
              }
              public void onConfigureFailed(android.hardware.camera2.CameraCaptureSession s) {
                if (origCb != null) origCb.onConfigureFailed(s);
                if (pd != null) pd.notifyConfigureFailed();
              }
              public void onReady(android.hardware.camera2.CameraCaptureSession s) {
                if (origCb != null) origCb.onReady(s);
                if (pd != null) pd.notifyReady();
              }
              public void onActive(android.hardware.camera2.CameraCaptureSession s) {
                if (origCb != null) origCb.onActive(s);
              }
              public void onCaptureQueueEmpty(android.hardware.camera2.CameraCaptureSession s) {
                if (origCb != null) origCb.onCaptureQueueEmpty(s);
              }
              public void onClosed(android.hardware.camera2.CameraCaptureSession s) {
                if (origCb != null) origCb.onClosed(s);
              }
              public void onSurfacePrepared(android.hardware.camera2.CameraCaptureSession s, android.view.Surface sf) {
                if (origCb != null) origCb.onSurfacePrepared(s, sf);
              }
            };
        android.hardware.camera2.params.SessionConfiguration nsc =
            new android.hardware.camera2.params.SessionConfiguration(sc.getSessionType(), merged, sc.getExecutor(), wrapCb);
        if (sc.getSessionParameters() != null) nsc.setSessionParameters(sc.getSessionParameters());
        dualAttachedPrev = dualSubPrev; dualAttachedRec = dualSubRec; dualRearAttached = true;
        log(sb.toString());
        return nsc;
      }

      if (prop("debug.clone.dualphys", 1f) == 0f) return sc;
      String pid = getDualPhys();
      if ("5".equals(pid)) {
        log("dualphys: cam0 mantida em Principal 1x (logica 0)");
        return sc;
      }
      java.util.List<android.hardware.camera2.params.OutputConfiguration> outs = sc.getOutputConfigurations();
      if (outs == null) return sc;
      StringBuilder sb = new StringBuilder("dualphys: cam0 -> phys=" + pid + " saidas:");
      for (android.hardware.camera2.params.OutputConfiguration oc : outs) {
        android.view.Surface s = oc.getSurface();
        int f = (s == null) ? -2 : fmtOf(s);
        android.util.Size z = (s == null) ? null : szOf(s);
        if (f == 33 && "6".equals(pid) && z != null && z.getWidth() > 3648) {
          sb.append(" [skip-JPEG ").append(z).append("]");
          continue;
        }
        oc.setPhysicalCameraId(pid);
        sb.append(" ").append(f).append("/").append(z);
      }
      log(sb.toString());
      return sc;
    } catch (Throwable t) {
      log("dualphys: erro sessao " + t);
      return sc;
    }
  }

  /** Intercepta o clique em Selec. lentes na Gravacao Dupla (evita BACK_WIDE_AND_FRONT = 2+1 / erro 2).
   *  Permite escolher qualquer par: Lente 1 (UW/W/T3/T5) + Lente 2 (Frontal ou outra traseira diferente). */
  private static volatile long dualSwitchTs = 0L;
  private static final String[] UI_LENS_IDS = { "2", "5", "6", "7", "F" };
  private static final String[] UI_LENS_SHORT = { "0,6x", "1x", "3x", "5x", "Frontal" };

  private static String lensShortLabel(String id) {
    for (int i = 0; i < UI_LENS_IDS.length; i++) {
      if (UI_LENS_IDS[i].equals(id)) return UI_LENS_SHORT[i];
    }
    return "1x";
  }

  private static void applyDualChoice(android.app.AlertDialog dlg, android.widget.TextView tvSub, String pA, String pB) {
    if (System.currentTimeMillis() - dualSwitchTs < 1000L) return;
    String oldA = getDualPhys(), oldB = getDualPhysB();
    if (pA.equals(oldA) && pB.equals(oldB)) {
      try { if (dlg.isShowing()) dlg.dismiss(); } catch (Throwable ignored) {}
      return;
    }
    dualSwitchTs = System.currentTimeMillis();
    boolean wasDualRear = isDualRear();
    setDualPairPrefs(pA, pB);
    boolean topoChanged = (wasDualRear != isDualRear());
    tvSub.setText("Trocando para " + lensShortLabel(pA) + " + " + lensShortLabel(pB) + "...");
    log("dualrear: par escolhido -> pA=" + pA + " (" + lensShortLabel(pA) + ") + pB=" + pB + " (" + lensShortLabel(pB) + ") topoChanged=" + topoChanged);
    try { if (dlg.isShowing()) dlg.dismiss(); } catch (Throwable ignored) {}
    dualReopenPending = topoChanged;
    if (!smoothReopen(lastCam)) { dualReopenPending = false; reopenLater(40); }
    else if (topoChanged) {
      new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
        if (dualReopenPending) { dualReopenPending = false; log("dualrear: transicao sem retorno -> reabrindo"); reopenLater(0); }
      } }, 900L);
    }
  }

  public static boolean simulSwitchIntercept() {
    if (Caps.appMode == 42 && prop("debug.clone.simul", 1f) != 0f) {
      return dualBlockLens(null);
    }
    return false;
  }

  public static boolean dualSwapBtn(final android.view.View v) {
    try {
      if (prop("debug.clone.dualrec", 1f) == 0f) return false;
      if (System.currentTimeMillis() - dualSwitchTs < 1000L) return true;
      if (isDualRear()) {
        String oldA = getDualPhys(), oldB = getDualPhysB();
        dualSwitchTs = System.currentTimeMillis();
        setDualPairPrefs(oldB, oldA);
        log("dualrear: swap cam1<->cam2 -> p" + oldB + " + p" + oldA);
        if (!smoothReopen(lastCam)) reopenLater(40);
        return true;
      }
      Object cam = lastCam;
      if (cam != null) {
        Object recv = cam.getClass().getField("l").get(cam);
        Class<?> j0 = Class.forName("l9.j0");
        Class<?> pCls = Class.forName("l9.p");
        Object cmd = Class.forName("d8.q").getMethod("a", Class.forName("d9.j"), Object.class, j0)
            .invoke(null, recv, Enum.valueOf((Class) pCls, "VIEW_CLICK"), Enum.valueOf((Class) j0, "SWITCH_CAMERA"));
        if (cmd != null) cmd.getClass().getMethod("a").invoke(cmd);
        log("simul: swap cam1<->cam2 (nativo Rear+Front)");
        return true;
      }
    } catch (Throwable t) { log("simul: erro swap " + t); }
    return false;
  }

  public static boolean dualBlockLens(final android.view.View v) {
    try {
      if (prop("debug.clone.dualrec", 1f) == 0f) return false;
      if (prop("debug.clone.dualphys", 1f) == 0f) {
        log("dualrec: Selec. lentes bloqueado (dualphys=0)");
        if (v != null && v.getContext() != null) {
          android.widget.Toast.makeText(v.getContext(),
              "Gravação Dupla: apenas Traseira 1x + Frontal (dualphys=0)",
              android.widget.Toast.LENGTH_SHORT).show();
        }
        return true;
      }
      if (System.currentTimeMillis() - dualSwitchTs < 1000L) {
        log("dualrear: troca em andamento, ignorando toque");
        return true;
      }
      android.content.Context ctx = (v != null) ? v.getContext() : null;
      android.app.Activity act = null;
      if (ctx instanceof android.app.Activity) act = (android.app.Activity) ctx;
      else if (ctx instanceof android.content.ContextWrapper && ((android.content.ContextWrapper) ctx).getBaseContext() instanceof android.app.Activity)
        act = (android.app.Activity) ((android.content.ContextWrapper) ctx).getBaseContext();
      else if (lastCam instanceof android.app.Activity) act = (android.app.Activity) lastCam;
      if (act == null || act.isFinishing()) {
        log("dualphys: sem Activity para seletor de lentes");
        return true;
      }
      final android.app.Activity fAct = act;
      lastCam = fAct;
      final boolean rearEnabled = prop("debug.clone.dualrear", 1f) != 0f;
      final String curA = getDualPhys();
      final String curB = rearEnabled ? getDualPhysB() : "F";
      final float d = fAct.getResources().getDisplayMetrics().density;

      android.widget.LinearLayout root = new android.widget.LinearLayout(fAct);
      root.setOrientation(android.widget.LinearLayout.VERTICAL);
      int pad = (int) (18 * d);
      root.setPadding(pad, (int) (16 * d), pad, (int) (16 * d));
      android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
      bg.setColor(0xFF1E1E1E);
      bg.setCornerRadius(20 * d);
      root.setBackground(bg);

      android.widget.LinearLayout hdr = new android.widget.LinearLayout(fAct);
      hdr.setOrientation(android.widget.LinearLayout.HORIZONTAL);
      hdr.setGravity(android.view.Gravity.CENTER_VERTICAL);

      android.widget.LinearLayout titles = new android.widget.LinearLayout(fAct);
      titles.setOrientation(android.widget.LinearLayout.VERTICAL);
      titles.setLayoutParams(new android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

      android.widget.TextView tvTitle = new android.widget.TextView(fAct);
      tvTitle.setText("Lentes da Gravação Dupla");
      tvTitle.setTextColor(0xFFFFFFFF);
      tvTitle.setTextSize(17);
      tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
      titles.addView(tvTitle);

      final android.widget.TextView tvSub = new android.widget.TextView(fAct);
      tvSub.setText("Atual: " + lensShortLabel(curA) + " + " + lensShortLabel(curB));
      tvSub.setTextColor(0xFFFFD500);
      tvSub.setTextSize(13);
      tvSub.setPadding(0, (int) (2 * d), 0, 0);
      titles.addView(tvSub);
      hdr.addView(titles);

root.addView(hdr);

      final android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(fAct, android.R.style.Theme_DeviceDefault_Dialog_Alert)
          .setView(root)
          .create();
      if (dlg.getWindow() != null) {
        dlg.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
      }

      final String[] pair = { curA, curB };
for (int row = 0; row < 2; row++) {
        final boolean isMain = (row == 0);
        android.widget.TextView lbl = new android.widget.TextView(fAct);
        lbl.setText(isMain ? "Principal (Tela cheia)" : "Janela (PiP)");
        lbl.setTextColor(0xFFCCCCCC);
        lbl.setTextSize(13);
        lbl.setPadding(0, (int) (14 * d), 0, (int) (6 * d));
        root.addView(lbl);

        android.widget.LinearLayout rowLay = new android.widget.LinearLayout(fAct);
        rowLay.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        int cnt = isMain ? 4 : UI_LENS_IDS.length;
        for (int i = 0; i < cnt; i++) {
          final String lid = UI_LENS_IDS[i];
          final String ltxt = UI_LENS_SHORT[i];
          boolean selected = isMain ? lid.equals(curA) : lid.equals(curB);
          boolean sameAsOther = isMain ? lid.equals(curB) : lid.equals(curA);
          boolean disabled = sameAsOther || (!rearEnabled && !isMain && !"F".equals(lid));

          android.widget.TextView chip = new android.widget.TextView(fAct);
          chip.setText(ltxt);
          chip.setGravity(android.view.Gravity.CENTER);
          chip.setTextSize(12);
          chip.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
          chip.setTextColor(selected ? 0xFF000000 : 0xFFFFFFFF);
          android.graphics.drawable.GradientDrawable cbg = new android.graphics.drawable.GradientDrawable();
          cbg.setColor(selected ? 0xFFFFD500 : 0xFF333333);
          cbg.setCornerRadius(14 * d);
          chip.setBackground(cbg);
          chip.setPadding((int) (4 * d), (int) (9 * d), (int) (4 * d), (int) (9 * d));
          android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
          if (i > 0) lp.leftMargin = (int) (6 * d);
          chip.setLayoutParams(lp);
          if (disabled) {
            chip.setEnabled(false);
            chip.setAlpha(0.35f);
          } else {
            chip.setOnClickListener(new android.view.View.OnClickListener() {
              public void onClick(android.view.View view) {
                if (System.currentTimeMillis() - dualSwitchTs < 1000L) return;
                if (isMain) applyDualChoice(dlg, tvSub, lid, pair[1]); else applyDualChoice(dlg, tvSub, pair[0], lid);
              }
            });
          }
          rowLay.addView(chip);
        }
        root.addView(rowLay);
      }

      dlg.show();
      log("dualrear: seletor aberto (atual pA=" + curA + " pB=" + curB + ")");
      return true;
    } catch (Throwable t) {
      dualSwitchTs = 0L;
      log("dualphys: dualBlockLens erro " + t);
      return true;
    }
  }

  /** Sonda publica Camera2 (API oficial LOGICAL_MULTI_CAMERA): testa fluxos fisicos na camera 0 e concorrencia {0,1}. */
  public static void probeCam0(final android.content.Context ctx) {
    new Thread(new Runnable() {
      public void run() {
        android.os.HandlerThread ht = new android.os.HandlerThread("probe0");
        ht.start();
        final android.os.Handler h = new android.os.Handler(ht.getLooper());
        try {
          CameraManager cm = (CameraManager) ctx.getSystemService("camera");
          Log.i("CloneFix", "probe0: cameraIdList=" + java.util.Arrays.toString(cm.getCameraIdList()));
          Log.i("CloneFix", "probe0: concurrentIds=" + cm.getConcurrentCameraIds());
          CameraCharacteristics c0 = cm.getCameraCharacteristics("0");
          java.util.Set<String> phys = c0.getPhysicalCameraIds();
          Log.i("CloneFix", "probe0: cam0 physicalIds=" + phys);
          for (String pid : phys) {
            try {
              CameraCharacteristics pc = cm.getCameraCharacteristics(pid);
              float[] fl = pc.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
              Log.i("CloneFix", "probe0: phys " + pid + " focal=" + java.util.Arrays.toString(fl));
            } catch (Throwable t) {
              Log.i("CloneFix", "probe0: phys " + pid + " err=" + t);
            }
          }
          // Teste 1: Cam 0 com 2 saidas fisicas simultaneas: UW(2) + W(5)
          probeDualPhys(cm, h, "T1_UW2+W5", "2", "5");
          Thread.sleep(400);
          // Teste 2: Cam 0 com 2 saidas fisicas simultaneas: UW(2) + Tele3x(6)
          probeDualPhys(cm, h, "T2_UW2+T6", "2", "6");
          Thread.sleep(400);
          // Teste 3: Cam 0 (fisica UW 2) + Cam 1 (FRONT) concorrentes
          probeConcPhys(cm, h, "T3_0(UW2)+1(FRONT)", "2");
          Thread.sleep(400);
          // Teste 4: Cam 0 (fisica Tele 6) + Cam 1 (FRONT) concorrentes
          probeConcPhys(cm, h, "T4_0(T6)+1(FRONT)", "6");
          Log.i("CloneFix", "probe0: FIM");
        } catch (Throwable t) {
          Log.e("CloneFix", "probe0: erro geral " + t);
        } finally {
          ht.quitSafely();
        }
      }
    }, "probe0-main").start();
  }

  private static android.hardware.camera2.CameraDevice openSync(CameraManager cm, final String id, android.os.Handler h) throws Exception {
    final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
    final android.hardware.camera2.CameraDevice[] dev = new android.hardware.camera2.CameraDevice[1];
    final int[] err = { 0 };
    cm.openCamera(id, new android.hardware.camera2.CameraDevice.StateCallback() {
      public void onOpened(android.hardware.camera2.CameraDevice d) { dev[0] = d; latch.countDown(); }
      public void onDisconnected(android.hardware.camera2.CameraDevice d) { d.close(); latch.countDown(); }
      public void onError(android.hardware.camera2.CameraDevice d, int e) { err[0] = e; d.close(); latch.countDown(); }
    }, h);
    latch.await(5, java.util.concurrent.TimeUnit.SECONDS);
    if (dev[0] == null) Log.e("CloneFix", "probe0: open(" + id + ") falhou err=" + err[0]);
    return dev[0];
  }

  private static void probeDualPhys(CameraManager cm, android.os.Handler h, final String tag, final String pA, final String pB) {
    android.hardware.camera2.CameraDevice dev = null;
    android.hardware.camera2.CameraCaptureSession sess = null;
    android.media.ImageReader rA = null, rB = null;
    try {
      dev = openSync(cm, "0", h);
      if (dev == null) { Log.i("CloneFix", "probe0: " + tag + " -> open(0) null"); return; }
      rA = android.media.ImageReader.newInstance(1280, 720, android.graphics.ImageFormat.YUV_420_888, 3);
      rB = android.media.ImageReader.newInstance(1280, 720, android.graphics.ImageFormat.YUV_420_888, 3);
      final int[] cnt = { 0, 0 };
      rA.setOnImageAvailableListener(new android.media.ImageReader.OnImageAvailableListener() {
        public void onImageAvailable(android.media.ImageReader r) {
          android.media.Image im = r.acquireLatestImage(); if (im != null) { cnt[0]++; im.close(); }
        }
      }, h);
      rB.setOnImageAvailableListener(new android.media.ImageReader.OnImageAvailableListener() {
        public void onImageAvailable(android.media.ImageReader r) {
          android.media.Image im = r.acquireLatestImage(); if (im != null) { cnt[1]++; im.close(); }
        }
      }, h);
      android.hardware.camera2.params.OutputConfiguration oA = new android.hardware.camera2.params.OutputConfiguration(rA.getSurface());
      oA.setPhysicalCameraId(pA);
      android.hardware.camera2.params.OutputConfiguration oB = new android.hardware.camera2.params.OutputConfiguration(rB.getSurface());
      oB.setPhysicalCameraId(pB);
      final java.util.concurrent.CountDownLatch cl = new java.util.concurrent.CountDownLatch(1);
      final android.hardware.camera2.CameraCaptureSession[] sa = new android.hardware.camera2.CameraCaptureSession[1];
      final boolean[] failed = { false };
      android.hardware.camera2.params.SessionConfiguration sc = new android.hardware.camera2.params.SessionConfiguration(
          android.hardware.camera2.params.SessionConfiguration.SESSION_REGULAR,
          java.util.Arrays.asList(oA, oB),
          new java.util.concurrent.Executor() { public void execute(Runnable r) { h.post(r); } },
          new android.hardware.camera2.CameraCaptureSession.StateCallback() {
            public void onConfigured(android.hardware.camera2.CameraCaptureSession s) { sa[0] = s; cl.countDown(); }
            public void onConfigureFailed(android.hardware.camera2.CameraCaptureSession s) { failed[0] = true; cl.countDown(); }
          });
      dev.createCaptureSession(sc);
      cl.await(5, java.util.concurrent.TimeUnit.SECONDS);
      sess = sa[0];
      if (sess == null || failed[0]) {
        Log.i("CloneFix", "probe0: " + tag + " -> onConfigureFailed");
        return;
      }
      CaptureRequest.Builder rb = dev.createCaptureRequest(android.hardware.camera2.CameraDevice.TEMPLATE_PREVIEW);
      rb.addTarget(rA.getSurface());
      rb.addTarget(rB.getSurface());
      sess.setRepeatingRequest(rb.build(), null, h);
      Thread.sleep(1200);
      sess.stopRepeating();
      Thread.sleep(150);
      Log.i("CloneFix", "probe0: " + tag + " -> OK frames[" + pA + "]=" + cnt[0] + " frames[" + pB + "]=" + cnt[1]);
    } catch (Throwable t) {
      Log.i("CloneFix", "probe0: " + tag + " -> EXCECAO " + t);
    } finally {
      try { if (sess != null) sess.close(); } catch (Throwable ignored) { }
      try { if (dev != null) dev.close(); } catch (Throwable ignored) { }
      try { if (rA != null) rA.close(); } catch (Throwable ignored) { }
      try { if (rB != null) rB.close(); } catch (Throwable ignored) { }
    }
  }

  private static void probeConcPhys(CameraManager cm, android.os.Handler h, final String tag, final String phys0) {
    android.hardware.camera2.CameraDevice d0 = null, d1 = null;
    android.hardware.camera2.CameraCaptureSession s0 = null, s1 = null;
    android.media.ImageReader r0 = null, r1 = null;
    try {
      d0 = openSync(cm, "0", h);
      if (d0 == null) { Log.i("CloneFix", "probe0: " + tag + " -> open(0) null"); return; }
      d1 = openSync(cm, "1", h);
      if (d1 == null) { Log.i("CloneFix", "probe0: " + tag + " -> open(1) null"); return; }
      r0 = android.media.ImageReader.newInstance(1280, 720, android.graphics.ImageFormat.YUV_420_888, 3);
      r1 = android.media.ImageReader.newInstance(1280, 720, android.graphics.ImageFormat.YUV_420_888, 3);
      final int[] cnt = { 0, 0 };
      r0.setOnImageAvailableListener(new android.media.ImageReader.OnImageAvailableListener() {
        public void onImageAvailable(android.media.ImageReader r) {
          android.media.Image im = r.acquireLatestImage(); if (im != null) { cnt[0]++; im.close(); }
        }
      }, h);
      r1.setOnImageAvailableListener(new android.media.ImageReader.OnImageAvailableListener() {
        public void onImageAvailable(android.media.ImageReader r) {
          android.media.Image im = r.acquireLatestImage(); if (im != null) { cnt[1]++; im.close(); }
        }
      }, h);
      android.hardware.camera2.params.OutputConfiguration o0 = new android.hardware.camera2.params.OutputConfiguration(r0.getSurface());
      o0.setPhysicalCameraId(phys0);
      android.hardware.camera2.params.OutputConfiguration o1 = new android.hardware.camera2.params.OutputConfiguration(r1.getSurface());
      final java.util.concurrent.CountDownLatch l0 = new java.util.concurrent.CountDownLatch(1);
      final java.util.concurrent.CountDownLatch l1 = new java.util.concurrent.CountDownLatch(1);
      final android.hardware.camera2.CameraCaptureSession[] sa = new android.hardware.camera2.CameraCaptureSession[2];
      final boolean[] fail = { false, false };
      java.util.concurrent.Executor ex = new java.util.concurrent.Executor() { public void execute(Runnable r) { h.post(r); } };
      d0.createCaptureSession(new android.hardware.camera2.params.SessionConfiguration(
          android.hardware.camera2.params.SessionConfiguration.SESSION_REGULAR, java.util.Arrays.asList(o0), ex,
          new android.hardware.camera2.CameraCaptureSession.StateCallback() {
            public void onConfigured(android.hardware.camera2.CameraCaptureSession s) { sa[0] = s; l0.countDown(); }
            public void onConfigureFailed(android.hardware.camera2.CameraCaptureSession s) { fail[0] = true; l0.countDown(); }
          }));
      l0.await(5, java.util.concurrent.TimeUnit.SECONDS);
      d1.createCaptureSession(new android.hardware.camera2.params.SessionConfiguration(
          android.hardware.camera2.params.SessionConfiguration.SESSION_REGULAR, java.util.Arrays.asList(o1), ex,
          new android.hardware.camera2.CameraCaptureSession.StateCallback() {
            public void onConfigured(android.hardware.camera2.CameraCaptureSession s) { sa[1] = s; l1.countDown(); }
            public void onConfigureFailed(android.hardware.camera2.CameraCaptureSession s) { fail[1] = true; l1.countDown(); }
          }));
      l1.await(5, java.util.concurrent.TimeUnit.SECONDS);
      s0 = sa[0]; s1 = sa[1];
      if (s0 == null || fail[0] || s1 == null || fail[1]) {
        Log.i("CloneFix", "probe0: " + tag + " -> configFail c0=" + fail[0] + " c1=" + fail[1]);
        return;
      }
      CaptureRequest.Builder b0 = d0.createCaptureRequest(android.hardware.camera2.CameraDevice.TEMPLATE_PREVIEW);
      b0.addTarget(r0.getSurface());
      CaptureRequest.Builder b1 = d1.createCaptureRequest(android.hardware.camera2.CameraDevice.TEMPLATE_PREVIEW);
      b1.addTarget(r1.getSurface());
      s0.setRepeatingRequest(b0.build(), null, h);
      s1.setRepeatingRequest(b1.build(), null, h);
      Thread.sleep(1200);
      s0.stopRepeating(); s1.stopRepeating();
      Thread.sleep(150);
      Log.i("CloneFix", "probe0: " + tag + " -> OK frames[0/" + phys0 + "]=" + cnt[0] + " frames[1]=" + cnt[1]);
    } catch (Throwable t) {
      Log.i("CloneFix", "probe0: " + tag + " -> EXCECAO " + t);
    } finally {
      try { if (s1 != null) s1.close(); } catch (Throwable ignored) { }
      try { if (s0 != null) s0.close(); } catch (Throwable ignored) { }
      try { if (d1 != null) d1.close(); } catch (Throwable ignored) { }
      try { if (d0 != null) d0.close(); } catch (Throwable ignored) { }
      try { if (r1 != null) r1.close(); } catch (Throwable ignored) { }
      try { if (r0 != null) r0.close(); } catch (Throwable ignored) { }
    }
  }

  /** Sonda com saidas REAIS da Gravacao Dupla (previa 1080p + encoder 1080p/4K) em Cam0(phys 2/5/6/7) + Cam1(FRONT) + 30s sustentado. */
  public static void probeCam0Real(final android.content.Context ctx) {
    new Thread(new Runnable() {
      public void run() {
        android.os.HandlerThread ht = new android.os.HandlerThread("probeReal");
        ht.start();
        final android.os.Handler h = new android.os.Handler(ht.getLooper());
        try {
          CameraManager cm = (CameraManager) ctx.getSystemService("camera");
          String[] physIds = { "2", "5", "6", "7" };
          boolean uw4k = false;
          for (String pid : physIds) {
            boolean ok4k = probeConcDualOut(cm, h, "4K_p" + pid, pid, 1920, 1080, 3840, 2160, 2500);
            if ("2".equals(pid)) uw4k = ok4k;
            Thread.sleep(350);
            probeConcDualOut(cm, h, "1080p_p" + pid, pid, 1920, 1080, 1920, 1080, 2500);
            Thread.sleep(350);
          }
          // Soak 30s na UW (phys 2) + Frontal (1) na maior resolucao que passou
          int ew = uw4k ? 3840 : 1920, eh = uw4k ? 2160 : 1080;
          probeConcDualOut(cm, h, "SOAK30s_p2_" + (uw4k ? "4K" : "1080p"), "2", 1920, 1080, ew, eh, 30000);
          Log.i("CloneFix", "probeReal: FIM");
        } catch (Throwable t) {
          Log.e("CloneFix", "probeReal: erro geral " + t);
        } finally {
          ht.quitSafely();
        }
      }
    }, "probeReal-main").start();
  }

  private static boolean probeConcDualOut(CameraManager cm, android.os.Handler h,
      final String tag, final String phys0, int pw, int ph, int ew, int eh, long durMs) {
    android.hardware.camera2.CameraDevice d0 = null, d1 = null;
    android.hardware.camera2.CameraCaptureSession s0 = null, s1 = null;
    android.media.ImageReader p0 = null, e0 = null, p1 = null, e1 = null;
    try {
      d0 = openSync(cm, "0", h);
      if (d0 == null) { Log.i("CloneFix", "probeReal: " + tag + " -> open(0) null"); return false; }
      d1 = openSync(cm, "1", h);
      if (d1 == null) { Log.i("CloneFix", "probeReal: " + tag + " -> open(1) null"); return false; }
      p0 = android.media.ImageReader.newInstance(pw, ph, android.graphics.ImageFormat.PRIVATE, 3);
      e0 = android.media.ImageReader.newInstance(ew, eh, android.graphics.ImageFormat.PRIVATE, 3);
      p1 = android.media.ImageReader.newInstance(pw, ph, android.graphics.ImageFormat.PRIVATE, 3);
      e1 = android.media.ImageReader.newInstance(ew, eh, android.graphics.ImageFormat.PRIVATE, 3);
      final int[] cnt = { 0, 0, 0, 0 };
      final long[] lastTs = { 0, 0, 0, 0 };
      final long[] maxGap = { 0, 0, 0, 0 };
      android.media.ImageReader[] rds = { p0, e0, p1, e1 };
      for (int i = 0; i < 4; i++) {
        final int idx = i;
        rds[i].setOnImageAvailableListener(new android.media.ImageReader.OnImageAvailableListener() {
          public void onImageAvailable(android.media.ImageReader r) {
            android.media.Image im = r.acquireLatestImage();
            if (im != null) {
              long now = android.os.SystemClock.elapsedRealtime();
              if (lastTs[idx] > 0) {
                long g = now - lastTs[idx];
                if (g > maxGap[idx]) maxGap[idx] = g;
              }
              lastTs[idx] = now;
              cnt[idx]++;
              im.close();
            }
          }
        }, h);
      }
      android.hardware.camera2.params.OutputConfiguration op0 = new android.hardware.camera2.params.OutputConfiguration(p0.getSurface());
      op0.setPhysicalCameraId(phys0);
      android.hardware.camera2.params.OutputConfiguration oe0 = new android.hardware.camera2.params.OutputConfiguration(e0.getSurface());
      oe0.setPhysicalCameraId(phys0);
      android.hardware.camera2.params.OutputConfiguration op1 = new android.hardware.camera2.params.OutputConfiguration(p1.getSurface());
      android.hardware.camera2.params.OutputConfiguration oe1 = new android.hardware.camera2.params.OutputConfiguration(e1.getSurface());
      final java.util.concurrent.CountDownLatch l0 = new java.util.concurrent.CountDownLatch(1);
      final java.util.concurrent.CountDownLatch l1 = new java.util.concurrent.CountDownLatch(1);
      final android.hardware.camera2.CameraCaptureSession[] sa = new android.hardware.camera2.CameraCaptureSession[2];
      final boolean[] fail = { false, false };
      java.util.concurrent.Executor ex = new java.util.concurrent.Executor() { public void execute(Runnable r) { h.post(r); } };
      d0.createCaptureSession(new android.hardware.camera2.params.SessionConfiguration(
          android.hardware.camera2.params.SessionConfiguration.SESSION_REGULAR, java.util.Arrays.asList(op0, oe0), ex,
          new android.hardware.camera2.CameraCaptureSession.StateCallback() {
            public void onConfigured(android.hardware.camera2.CameraCaptureSession s) { sa[0] = s; l0.countDown(); }
            public void onConfigureFailed(android.hardware.camera2.CameraCaptureSession s) { fail[0] = true; l0.countDown(); }
          }));
      l0.await(5, java.util.concurrent.TimeUnit.SECONDS);
      d1.createCaptureSession(new android.hardware.camera2.params.SessionConfiguration(
          android.hardware.camera2.params.SessionConfiguration.SESSION_REGULAR, java.util.Arrays.asList(op1, oe1), ex,
          new android.hardware.camera2.CameraCaptureSession.StateCallback() {
            public void onConfigured(android.hardware.camera2.CameraCaptureSession s) { sa[1] = s; l1.countDown(); }
            public void onConfigureFailed(android.hardware.camera2.CameraCaptureSession s) { fail[1] = true; l1.countDown(); }
          }));
      l1.await(5, java.util.concurrent.TimeUnit.SECONDS);
      s0 = sa[0]; s1 = sa[1];
      if (s0 == null || fail[0] || s1 == null || fail[1]) {
        Log.i("CloneFix", "probeReal: " + tag + " -> configFail c0=" + fail[0] + " c1=" + fail[1]);
        return false;
      }
      CaptureRequest.Builder b0 = d0.createCaptureRequest(android.hardware.camera2.CameraDevice.TEMPLATE_RECORD);
      b0.addTarget(p0.getSurface()); b0.addTarget(e0.getSurface());
      b0.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<Integer>(30, 30));
      CaptureRequest.Builder b1 = d1.createCaptureRequest(android.hardware.camera2.CameraDevice.TEMPLATE_RECORD);
      b1.addTarget(p1.getSurface()); b1.addTarget(e1.getSurface());
      b1.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<Integer>(30, 30));
      long t0 = android.os.SystemClock.elapsedRealtime();
      s0.setRepeatingRequest(b0.build(), null, h);
      s1.setRepeatingRequest(b1.build(), null, h);
      Thread.sleep(durMs);
      s0.stopRepeating(); s1.stopRepeating();
      long dt = android.os.SystemClock.elapsedRealtime() - t0;
      Thread.sleep(150);
      float fps0 = cnt[1] * 1000f / Math.max(1L, dt);
      float fps1 = cnt[3] * 1000f / Math.max(1L, dt);
      Log.i("CloneFix", String.format(java.util.Locale.US,
          "probeReal: %s (%dx%d+%dx%d, %.1fs) -> OK cam0[p=%d e=%d %.1ffps maxGap=%dms] cam1[p=%d e=%d %.1ffps maxGap=%dms]",
          tag, pw, ph, ew, eh, dt / 1000f, cnt[0], cnt[1], fps0, maxGap[1], cnt[2], cnt[3], fps1, maxGap[3]));
      return cnt[1] > 10 && cnt[3] > 10;
    } catch (Throwable t) {
      Log.i("CloneFix", "probeReal: " + tag + " -> EXCECAO " + t);
      return false;
    } finally {
      try { if (s1 != null) s1.close(); } catch (Throwable ignored) { }
      try { if (s0 != null) s0.close(); } catch (Throwable ignored) { }
      try { if (d1 != null) d1.close(); } catch (Throwable ignored) { }
      try { if (d0 != null) d0.close(); } catch (Throwable ignored) { }
      try { if (e1 != null) e1.close(); } catch (Throwable ignored) { }
      try { if (p1 != null) p1.close(); } catch (Throwable ignored) { }
      try { if (e0 != null) e0.close(); } catch (Throwable ignored) { }
      try { if (p0 != null) p0.close(); } catch (Throwable ignored) { }
    }
  }

  /** Passo 2 (2 traseiras em 1 CameraDevice "0"): testa 2 saidas (prevA+prevB), 3 saidas, 4 saidas e soak 30s com sincronia de timestamp. */
  public static void probeRear2(final android.content.Context ctx) {
    new Thread(new Runnable() {
      public void run() {
        android.os.HandlerThread ht = new android.os.HandlerThread("probeRear2");
        ht.start();
        final android.os.Handler h = new android.os.Handler(ht.getLooper());
        try {
          CameraManager cm = (CameraManager) ctx.getSystemService("camera");
          String[][] pairs = {
            { "UW+W", "2", "5" },
            { "UW+T3", "2", "6" },
            { "W+T5", "5", "7" },
            { "T3+T5", "6", "7" }
          };
          // 1) 2 saidas fisicas (prevA + prevB, caminho arquivo unico mesclado)
          boolean uwW4k2 = false;
          for (String[] pr : pairs) {
            boolean ok1080 = probeSingleDevRear(cm, h, "2out_1080p_" + pr[0],
                new String[] { pr[1], pr[2] }, new int[][] { {1920,1080}, {1920,1080} }, 2500);
            Thread.sleep(300);
            boolean ok4k = probeSingleDevRear(cm, h, "2out_4K_" + pr[0],
                new String[] { pr[1], pr[2] }, new int[][] { {3840,2160}, {3840,2160} }, 2500);
            if ("UW+W".equals(pr[0])) uwW4k2 = ok4k;
            Thread.sleep(300);
          }
          // 2) 3 saidas fisicas (prevA + prevB + 1 encoder) em UW+W
          probeSingleDevRear(cm, h, "3out_1080p_UW+W",
              new String[] { "2", "5", "2" }, new int[][] { {1920,1080}, {1920,1080}, {1920,1080} }, 2500);
          Thread.sleep(300);
          probeSingleDevRear(cm, h, "3out_4Kenc_UW+W",
              new String[] { "2", "5", "2" }, new int[][] { {1920,1080}, {1920,1080}, {3840,2160} }, 2500);
          Thread.sleep(300);
          // 3) 4 saidas fisicas (prevA + encA + prevB + encB, arquivos separados)
          probeSingleDevRear(cm, h, "4out_1080p_UW+W",
              new String[] { "2", "2", "5", "5" }, new int[][] { {1920,1080}, {1920,1080}, {1920,1080}, {1920,1080} }, 2500);
          Thread.sleep(300);
          probeSingleDevRear(cm, h, "4out_4K_UW+W",
              new String[] { "2", "2", "5", "5" }, new int[][] { {1920,1080}, {3840,2160}, {1920,1080}, {3840,2160} }, 2500);
          Thread.sleep(300);
          // 4) Soak 30s no alvo principal (2 saidas UW+W na maior resolucao que passou) com medicao de sincronia
          int w = uwW4k2 ? 3840 : 1920, htPx = uwW4k2 ? 2160 : 1080;
          probeSingleDevRear(cm, h, "SOAK30s_2out_" + (uwW4k2 ? "4K" : "1080p") + "_UW+W",
              new String[] { "2", "5" }, new int[][] { {w,htPx}, {w,htPx} }, 30000);
          Log.i("CloneFix", "probeRear2: FIM");
        } catch (Throwable t) {
          Log.e("CloneFix", "probeRear2: erro geral " + t);
        } finally {
          ht.quitSafely();
        }
      }
    }, "probeRear2-main").start();
  }

  private static boolean probeSingleDevRear(CameraManager cm, android.os.Handler h,
      final String tag, final String[] physIds, final int[][] sizes, long durMs) {
    android.hardware.camera2.CameraDevice dev = null;
    android.hardware.camera2.CameraCaptureSession sess = null;
    final int n = physIds.length;
    android.media.ImageReader[] rds = new android.media.ImageReader[n];
    try {
      dev = openSync(cm, "0", h);
      if (dev == null) { Log.i("CloneFix", "probeRear2: " + tag + " -> open(0) null"); return false; }
      final int[] cnt = new int[n];
      final long[] lastWall = new long[n];
      final long[] maxGap = new long[n];
      final long[] lastImgTs = new long[n];
      final long[] syncSumUs = { 0 };
      final long[] syncMaxUs = { 0 };
      final int[] syncCnt = { 0 };
      // indice do 1o stream da lente B (diferente de physIds[0])
      int bIdxTmp = 1;
      for (int i = 1; i < n; i++) { if (!physIds[i].equals(physIds[0])) { bIdxTmp = i; break; } }
      final int bIdx = bIdxTmp;
      java.util.ArrayList<android.hardware.camera2.params.OutputConfiguration> outs =
          new java.util.ArrayList<android.hardware.camera2.params.OutputConfiguration>();
      for (int i = 0; i < n; i++) {
        final int idx = i;
        rds[i] = android.media.ImageReader.newInstance(sizes[i][0], sizes[i][1], android.graphics.ImageFormat.PRIVATE, 3);
        rds[i].setOnImageAvailableListener(new android.media.ImageReader.OnImageAvailableListener() {
          public void onImageAvailable(android.media.ImageReader r) {
            android.media.Image im = r.acquireLatestImage();
            if (im != null) {
              long now = android.os.SystemClock.elapsedRealtime();
              if (lastWall[idx] > 0) {
                long g = now - lastWall[idx];
                if (g > maxGap[idx]) maxGap[idx] = g;
              }
              lastWall[idx] = now;
              long ts = im.getTimestamp();
              lastImgTs[idx] = ts;
              cnt[idx]++;
              if (idx == bIdx && lastImgTs[0] > 0 && ts > 0) {
                long diffUs = Math.abs(ts - lastImgTs[0]) / 1000L;
                if (diffUs < 500000L) {
                  syncSumUs[0] += diffUs;
                  if (diffUs > syncMaxUs[0]) syncMaxUs[0] = diffUs;
                  syncCnt[0]++;
                }
              }
              im.close();
            }
          }
        }, h);
        android.hardware.camera2.params.OutputConfiguration oc =
            new android.hardware.camera2.params.OutputConfiguration(rds[i].getSurface());
        oc.setPhysicalCameraId(physIds[i]);
        outs.add(oc);
      }
      final java.util.concurrent.CountDownLatch cl = new java.util.concurrent.CountDownLatch(1);
      final android.hardware.camera2.CameraCaptureSession[] sa = new android.hardware.camera2.CameraCaptureSession[1];
      final boolean[] failed = { false };
      android.hardware.camera2.params.SessionConfiguration sc = new android.hardware.camera2.params.SessionConfiguration(
          android.hardware.camera2.params.SessionConfiguration.SESSION_REGULAR, outs,
          new java.util.concurrent.Executor() { public void execute(Runnable r) { h.post(r); } },
          new android.hardware.camera2.CameraCaptureSession.StateCallback() {
            public void onConfigured(android.hardware.camera2.CameraCaptureSession s) { sa[0] = s; cl.countDown(); }
            public void onConfigureFailed(android.hardware.camera2.CameraCaptureSession s) { failed[0] = true; cl.countDown(); }
          });
      boolean sup = false;
      try { sup = dev.isSessionConfigurationSupported(sc); } catch (Throwable t) { sup = false; }
      dev.createCaptureSession(sc);
      cl.await(5, java.util.concurrent.TimeUnit.SECONDS);
      sess = sa[0];
      if (sess == null || failed[0]) {
        Log.i("CloneFix", "probeRear2: " + tag + " supported=" + sup + " -> onConfigureFailed");
        return false;
      }
      java.util.HashSet<String> pset = new java.util.HashSet<String>(java.util.Arrays.asList(physIds));
      CaptureRequest.Builder rb = dev.createCaptureRequest(android.hardware.camera2.CameraDevice.TEMPLATE_RECORD, pset);
      for (int i = 0; i < n; i++) rb.addTarget(rds[i].getSurface());
      rb.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<Integer>(30, 30));
      long t0 = android.os.SystemClock.elapsedRealtime();
      sess.setRepeatingRequest(rb.build(), null, h);
      Thread.sleep(durMs);
      sess.stopRepeating();
      long dt = android.os.SystemClock.elapsedRealtime() - t0;
      Thread.sleep(150);
      StringBuilder sb = new StringBuilder();
      sb.append("probeRear2: ").append(tag).append(" supported=").append(sup)
        .append(String.format(java.util.Locale.US, " (%.1fs) -> OK", dt / 1000f));
      for (int i = 0; i < n; i++) {
        float fps = cnt[i] * 1000f / Math.max(1L, dt);
        sb.append(String.format(java.util.Locale.US, " s%d[p%s %dx%d n=%d %.1ffps gap=%dms]",
            i, physIds[i], sizes[i][0], sizes[i][1], cnt[i], fps, maxGap[i]));
      }
      if (syncCnt[0] > 0) {
        sb.append(String.format(java.util.Locale.US, " syncAvg=%.2fms syncMax=%.2fms",
            (syncSumUs[0] / (double) syncCnt[0]) / 1000.0, syncMaxUs[0] / 1000.0));
      }
      Log.i("CloneFix", sb.toString());
      return cnt[0] > 10 && cnt[bIdx] > 10;
    } catch (Throwable t) {
      Log.i("CloneFix", "probeRear2: " + tag + " -> EXCECAO " + t);
      return false;
    } finally {
      try { if (sess != null) sess.close(); } catch (Throwable ignored) { }
      try { if (dev != null) dev.close(); } catch (Throwable ignored) { }
      for (int i = 0; i < n; i++) { try { if (rds[i] != null) rds[i].close(); } catch (Throwable ignored) { } }
    }
  }

  // ---- Sonda de limite maximo de lentes simultaneas (Fx.probeMax, chave debug.clone.probemax) ----
  private static void pmLog(String s) { Log.i("ProbeMax", s); }

  private static float pmBatTemp(android.content.Context ctx) {
    try {
      android.content.Intent bi = ctx.registerReceiver(null, new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED));
      if (bi != null) return bi.getIntExtra("temperature", -1) / 10f;
    } catch (Throwable ignored) { }
    return -1f;
  }

  private static int pmThermalStatus(android.content.Context ctx) {
    try {
      android.os.PowerManager pm = (android.os.PowerManager) ctx.getSystemService("power");
      if (pm != null) return pm.getCurrentThermalStatus();
    } catch (Throwable ignored) { }
    return -1;
  }

  private static void pmCoolGuard(android.content.Context ctx) {
    try {
      for (int i = 0; i < 18; i++) {
        float bt = pmBatTemp(ctx);
        int th = pmThermalStatus(ctx);
        if (th < 2 && bt < 42.0f) return; // 2 = THERMAL_STATUS_MODERATE
        pmLog("COOLING: thermal=" + th + " bat=" + bt + "C -> aguardando 10s");
        Thread.sleep(10000);
      }
    } catch (Throwable ignored) { }
  }

  public static void probeMax(final android.content.Context ctx, final int phase) {
    if (prop("debug.clone.probemax", 1f) == 0f) { pmLog("desligado (debug.clone.probemax=0)"); return; }
    new Thread(new Runnable() {
      public void run() {
        android.os.HandlerThread ht = new android.os.HandlerThread("probemax");
        ht.start();
        final android.os.Handler h = new android.os.Handler(ht.getLooper());
        try {
          CameraManager cm = (CameraManager) ctx.getSystemService("camera");
          pmLog("=== PROBEMAX FASE " + phase + " INICIO (bat=" + pmBatTemp(ctx) + "C thermal=" + pmThermalStatus(ctx) + ") ===");
          if (phase == 0) pmPhase0(cm);
          else if (phase == 1) pmPhase1(ctx, cm, h);
          else if (phase == 2) pmPhase2(ctx, cm, h);
          else if (phase == 3) pmPhase3(ctx, cm, h);
          else if (phase == 4) pmPhase4(ctx, cm, h);
          else if (phase == 5) pmPhase5(ctx, cm, h);
          else if (phase == 6) pmPhase6(ctx, cm, h);
          else if (phase == 7) pmPhase7(ctx, cm, h);
          pmLog("=== PROBEMAX FASE " + phase + " FIM (bat=" + pmBatTemp(ctx) + "C thermal=" + pmThermalStatus(ctx) + ") ===");
        } catch (Throwable t) {
          pmLog("PROBEMAX ERRO GERAL FASE " + phase + ": " + t);
        } finally {
          ht.quitSafely();
        }
      }
    }, "probemax-p" + phase).start();
  }

  private static boolean hasSize(android.util.Size[] arr, int w, int h) {
    if (arr == null) return false;
    for (android.util.Size s : arr) if (s.getWidth() == w && s.getHeight() == h) return true;
    return false;
  }

  private static String maxSizeStr(android.util.Size[] arr) {
    if (arr == null || arr.length == 0) return "none";
    android.util.Size best = arr[0];
    for (android.util.Size s : arr) {
      if ((long) s.getWidth() * s.getHeight() > (long) best.getWidth() * best.getHeight()) best = s;
    }
    return best.getWidth() + "x" + best.getHeight();
  }

  /** Fase 0: leitura pura sem abrir camera. */
  private static void pmPhase0(CameraManager cm) {
    try {
      pmLog("P0 cameraIdList=" + java.util.Arrays.toString(cm.getCameraIdList()));
      pmLog("P0 concurrentIds=" + cm.getConcurrentCameraIds());
      String[] ids = { "0", "2", "5", "6", "7", "1", "3" };
      for (String id : ids) {
        try {
          CameraCharacteristics cc = cm.getCameraCharacteristics(id);
          float[] fl = cc.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
          android.hardware.camera2.params.StreamConfigurationMap map =
              cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
          android.util.Size[] priv = map != null ? map.getOutputSizes(android.graphics.ImageFormat.PRIVATE) : null;
          android.util.Size[] yuv = map != null ? map.getOutputSizes(android.graphics.ImageFormat.YUV_420_888) : null;
          android.hardware.camera2.params.MandatoryStreamCombination[] mand =
              cc.get(CameraCharacteristics.SCALER_MANDATORY_STREAM_COMBINATIONS);
          android.hardware.camera2.params.MandatoryStreamCombination[] mandC =
              cc.get(CameraCharacteristics.SCALER_MANDATORY_CONCURRENT_STREAM_COMBINATIONS);
          android.hardware.camera2.params.StreamConfigurationMap maxMap = null;
          try { maxMap = cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION); } catch (Throwable ignored) { }
          android.util.Size[] maxPriv = maxMap != null ? maxMap.getOutputSizes(android.graphics.ImageFormat.PRIVATE) : null;
          boolean uhr = false;
          int[] capsArr = cc.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
          if (capsArr != null) for (int cv : capsArr) if (cv == 16) uhr = true; // ULTRA_HIGH_RESOLUTION_SENSOR=16
          boolean sam8k = pmHasSamsung8k(cc);
          pmLog("P0_CAM id=" + id
              + " focal=" + java.util.Arrays.toString(fl)
              + " PRIV[max=" + maxSizeStr(priv)
              + " 720p=" + hasSize(priv, 1280, 720)
              + " 1080p=" + hasSize(priv, 1920, 1080)
              + " 4K=" + hasSize(priv, 3840, 2160)
              + " 8K=" + hasSize(priv, 7680, 4320) + "]"
              + " MAXRES[8K=" + hasSize(maxPriv, 7680, 4320) + " max=" + maxSizeStr(maxPriv) + "]"
              + " UHR=" + uhr + " samVid8K=" + sam8k
              + " YUV[max=" + maxSizeStr(yuv) + " 4K=" + hasSize(yuv, 3840, 2160) + "]"
              + " mand=" + (mand != null ? mand.length : 0)
              + " mandConc=" + (mandC != null ? mandC.length : 0));
        } catch (Throwable t) {
          pmLog("P0_CAM id=" + id + " ERRO=" + t);
        }
      }
      // MediaCodecList (encoders HEVC e AVC)
      android.media.MediaCodecList mcl = new android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS);
      String[] mimes = { "video/hevc", "video/avc" };
      for (android.media.MediaCodecInfo info : mcl.getCodecInfos()) {
        if (!info.isEncoder()) continue;
        for (String mime : mimes) {
          boolean match = false;
          for (String t : info.getSupportedTypes()) if (t.equalsIgnoreCase(mime)) match = true;
          if (!match) continue;
          try {
            android.media.MediaCodecInfo.CodecCapabilities caps = info.getCapabilitiesForType(mime);
            android.media.MediaCodecInfo.VideoCapabilities vc = caps.getVideoCapabilities();
            int maxInst = caps.getMaxSupportedInstances();
            boolean uhd60 = vc.areSizeAndRateSupported(3840, 2160, 60.0);
            boolean k8_30 = vc.areSizeAndRateSupported(7680, 4320, 30.0);
            java.util.List<android.media.MediaCodecInfo.VideoCapabilities.PerformancePoint> pps = vc.getSupportedPerformancePoints();
            pmLog("P0_CODEC name=" + info.getName()
                + " mime=" + mime
                + " hw=" + info.isHardwareAccelerated()
                + " maxInst=" + maxInst
                + " 4K60=" + uhd60
                + " 8K30=" + k8_30
                + " perfPts=" + (pps != null ? pps.toString() : "null"));
          } catch (Throwable t) {
            pmLog("P0_CODEC name=" + info.getName() + " mime=" + mime + " ERRO=" + t);
          }
        }
      }
    } catch (Throwable t) {
      pmLog("P0 ERRO=" + t);
    }
  }

  /** Testa N fluxos fisicos na camera 0 (+ opcionalmente camera concorrente concId=1 ou 3). Retorna true se abriu e entregou quadros em todos os fluxos. */
  private static boolean pmRunCase(android.content.Context ctx, CameraManager cm, android.os.Handler h,
      final String combo, final String resLabel, final String[] phys0, final int[][] sz0,
      final String concId, final int[] szConc, final long durMs, final boolean withEncoders) {
    pmCoolGuard(ctx);
    float bat0 = pmBatTemp(ctx);
    int th0 = pmThermalStatus(ctx);
    android.hardware.camera2.CameraDevice d0 = null, dC = null;
    android.hardware.camera2.CameraCaptureSession s0 = null, sC = null;
    final int n0 = phys0.length;
    final int nTot = n0 + (concId != null ? 1 : 0);
    android.media.ImageReader[] rds = new android.media.ImageReader[nTot];
    android.media.MediaCodec[] encs = new android.media.MediaCodec[nTot];
    android.view.Surface[] surfs = new android.view.Surface[nTot];
    final int[] cnt = new int[nTot];
    final long[] lastWall = new long[nTot];
    final long[] maxGap = new long[nTot];
    final long[] lastTs = new long[nTot];
    final long[] syncSumUs = { 0 };
    final long[] syncMaxUs = { 0 };
    final int[] syncCnt = { 0 };
    final boolean[] encFail = { false };
    final int[] encFrames = new int[nTot];
    final boolean[] stopFlag = { false };
    String fmtUsed = withEncoders ? "HEVC_SURFACE" : "PRIVATE";
    String supStr = "false";
    String errStr = "";
    try {
      d0 = openSync(cm, "0", h);
      if (d0 == null) { errStr = "open(0)_null"; return false; }
      if (concId != null) {
        dC = openSync(cm, concId, h);
        if (dC == null) { errStr = "open(" + concId + ")_null"; return false; }
      }
      for (int i = 0; i < nTot; i++) {
        final int idx = i;
        int w = (i < n0) ? sz0[i][0] : szConc[0];
        int htPx = (i < n0) ? sz0[i][1] : szConc[1];
        if (withEncoders) {
          try {
            android.media.MediaCodec mc = android.media.MediaCodec.createEncoderByType("video/hevc");
            android.media.MediaFormat mf = android.media.MediaFormat.createVideoFormat("video/hevc", w, htPx);
            mf.setInteger(android.media.MediaFormat.KEY_COLOR_FORMAT,
                android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
            int br = (w >= 7680) ? 45000000 : (w >= 3840) ? 20000000 : (w >= 1920) ? 8000000 : 4000000;
            mf.setInteger(android.media.MediaFormat.KEY_BIT_RATE, br);
            mf.setInteger(android.media.MediaFormat.KEY_FRAME_RATE, 30);
            mf.setInteger(android.media.MediaFormat.KEY_I_FRAME_INTERVAL, 2);
            mc.configure(mf, null, null, android.media.MediaCodec.CONFIGURE_FLAG_ENCODE);
            surfs[i] = mc.createInputSurface();
            mc.start();
            encs[i] = mc;
            new Thread(new Runnable() {
              public void run() {
                android.media.MediaCodec.BufferInfo bi = new android.media.MediaCodec.BufferInfo();
                while (!stopFlag[0]) {
                  try {
                    int out = encs[idx].dequeueOutputBuffer(bi, 50000);
                    if (out >= 0) {
                      if ((bi.flags & android.media.MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bi.size > 0) {
                        long now = android.os.SystemClock.elapsedRealtime();
                        if (lastWall[idx] > 0) { long g = now - lastWall[idx]; if (g > maxGap[idx]) maxGap[idx] = g; }
                        lastWall[idx] = now;
                        lastTs[idx] = bi.presentationTimeUs * 1000L;
                        encFrames[idx]++;
                        cnt[idx]++;
                        if (idx == nTot - 1) pmAccumSync(lastTs, syncSumUs, syncMaxUs, syncCnt);
                      }
                      encs[idx].releaseOutputBuffer(out, false);
                    }
                  } catch (Throwable ignored) { break; }
                }
              }
            }, "pm-enc-" + idx).start();
          } catch (Throwable t) {
            encFail[0] = true;
            errStr = "enc" + idx + "_fail:" + t.getClass().getSimpleName();
            return false;
          }
        } else {
          rds[i] = android.media.ImageReader.newInstance(w, htPx, android.graphics.ImageFormat.PRIVATE, 3);
          rds[i].setOnImageAvailableListener(new android.media.ImageReader.OnImageAvailableListener() {
            public void onImageAvailable(android.media.ImageReader r) {
              android.media.Image im = r.acquireLatestImage();
              if (im != null) {
                long now = android.os.SystemClock.elapsedRealtime();
                if (lastWall[idx] > 0) { long g = now - lastWall[idx]; if (g > maxGap[idx]) maxGap[idx] = g; }
                lastWall[idx] = now;
                lastTs[idx] = im.getTimestamp();
                cnt[idx]++;
                if (idx == nTot - 1) pmAccumSync(lastTs, syncSumUs, syncMaxUs, syncCnt);
                im.close();
              }
            }
          }, h);
          surfs[i] = rds[i].getSurface();
        }
      }
      java.util.ArrayList<android.hardware.camera2.params.OutputConfiguration> outs0 =
          new java.util.ArrayList<android.hardware.camera2.params.OutputConfiguration>();
      for (int i = 0; i < n0; i++) {
        android.hardware.camera2.params.OutputConfiguration oc = new android.hardware.camera2.params.OutputConfiguration(surfs[i]);
        oc.setPhysicalCameraId(phys0[i]);
        outs0.add(oc);
      }
      final java.util.concurrent.CountDownLatch l0 = new java.util.concurrent.CountDownLatch(1);
      final android.hardware.camera2.CameraCaptureSession[] sa = new android.hardware.camera2.CameraCaptureSession[2];
      final boolean[] fail = { false, false };
      java.util.concurrent.Executor ex = new java.util.concurrent.Executor() { public void execute(Runnable r) { h.post(r); } };
      android.hardware.camera2.params.SessionConfiguration sc0 = new android.hardware.camera2.params.SessionConfiguration(
          android.hardware.camera2.params.SessionConfiguration.SESSION_REGULAR, outs0, ex,
          new android.hardware.camera2.CameraCaptureSession.StateCallback() {
            public void onConfigured(android.hardware.camera2.CameraCaptureSession s) { sa[0] = s; l0.countDown(); }
            public void onConfigureFailed(android.hardware.camera2.CameraCaptureSession s) { fail[0] = true; l0.countDown(); }
          });
      boolean sup0 = false;
      try { sup0 = d0.isSessionConfigurationSupported(sc0); } catch (Throwable ignored) { }
      supStr = String.valueOf(sup0);
      d0.createCaptureSession(sc0);
      l0.await(5, java.util.concurrent.TimeUnit.SECONDS);
      s0 = sa[0];
      if (s0 == null || fail[0]) { errStr = "cam0_configFail"; return false; }

      if (concId != null) {
        android.hardware.camera2.params.OutputConfiguration ocC = new android.hardware.camera2.params.OutputConfiguration(surfs[n0]);
        final java.util.concurrent.CountDownLatch lC = new java.util.concurrent.CountDownLatch(1);
        android.hardware.camera2.params.SessionConfiguration scC = new android.hardware.camera2.params.SessionConfiguration(
            android.hardware.camera2.params.SessionConfiguration.SESSION_REGULAR, java.util.Arrays.asList(ocC), ex,
            new android.hardware.camera2.CameraCaptureSession.StateCallback() {
              public void onConfigured(android.hardware.camera2.CameraCaptureSession s) { sa[1] = s; lC.countDown(); }
              public void onConfigureFailed(android.hardware.camera2.CameraCaptureSession s) { fail[1] = true; lC.countDown(); }
            });
        boolean supC = false;
        try { supC = dC.isSessionConfigurationSupported(scC); } catch (Throwable ignored) { }
        supStr = sup0 + "+" + supC;
        dC.createCaptureSession(scC);
        lC.await(5, java.util.concurrent.TimeUnit.SECONDS);
        sC = sa[1];
        if (sC == null || fail[1]) { errStr = "cam" + concId + "_configFail"; return false; }
      }

      java.util.HashSet<String> pset = new java.util.HashSet<String>(java.util.Arrays.asList(phys0));
      CaptureRequest.Builder b0 = d0.createCaptureRequest(android.hardware.camera2.CameraDevice.TEMPLATE_RECORD, pset);
      for (int i = 0; i < n0; i++) b0.addTarget(surfs[i]);
      b0.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<Integer>(30, 30));
      CaptureRequest.Builder bC = null;
      if (concId != null) {
        bC = dC.createCaptureRequest(android.hardware.camera2.CameraDevice.TEMPLATE_RECORD);
        bC.addTarget(surfs[n0]);
        bC.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<Integer>(30, 30));
      }
      long runMs = (!sup0 && durMs > 5000) ? 5000 : durMs;
      long t0 = android.os.SystemClock.elapsedRealtime();
      s0.setRepeatingRequest(b0.build(), null, h);
      if (sC != null) sC.setRepeatingRequest(bC.build(), null, h);
      if (runMs >= 30000) {
        long rem = runMs;
        int sec = 0;
        while (rem > 0) {
          long step = Math.min(10000L, rem);
          Thread.sleep(step);
          rem -= step; sec += (int) (step / 1000L);
          StringBuilder pr = new StringBuilder("STAB_TICK " + combo + " " + resLabel + " t=" + sec + "s");
          for (int i = 0; i < nTot; i++) pr.append(" f").append(i).append("=").append(cnt[i]);
          pr.append(" bat=").append(pmBatTemp(ctx)).append("C th=").append(pmThermalStatus(ctx));
          pmLog(pr.toString());
        }
      } else {
        Thread.sleep(runMs);
      }
      try { s0.stopRepeating(); } catch (Throwable ignored) { }
      if (sC != null) try { sC.stopRepeating(); } catch (Throwable ignored) { }
      long dt = android.os.SystemClock.elapsedRealtime() - t0;
      Thread.sleep(150);
      boolean allOk = true;
      for (int i = 0; i < nTot; i++) if (cnt[i] < 5) allOk = false;
      float bat1 = pmBatTemp(ctx);
      int th1 = pmThermalStatus(ctx);
      StringBuilder fpsSb = new StringBuilder();
      StringBuilder gapSb = new StringBuilder();
      for (int i = 0; i < nTot; i++) {
        if (i > 0) { fpsSb.append("/"); gapSb.append("/"); }
        fpsSb.append(String.format(java.util.Locale.US, "%.1f(%d)", cnt[i] * 1000f / Math.max(1L, dt), cnt[i]));
        gapSb.append(maxGap[i]).append("ms");
      }
      String syncStr = syncCnt[0] > 0
          ? String.format(java.util.Locale.US, "%.1f/%.1fms", (syncSumUs[0] / (double) syncCnt[0]) / 1000.0, syncMaxUs[0] / 1000.0)
          : "-";
      pmLog("PROBEMAX_CSV|" + combo + "|" + resLabel + "|" + fmtUsed + "|" + supStr + "|" + (allOk ? "SIM" : "POUCOS_Q")
          + "|" + fpsSb + "|" + gapSb + "|" + syncStr + "|" + (withEncoders ? (encFail[0] ? "NAO" : "SIM") : "-")
          + "|" + bat0 + "C(t" + th0 + ")->" + bat1 + "C(t" + th1 + ")|" + errStr);
      return allOk;
    } catch (Throwable t) {
      errStr = t.getClass().getSimpleName() + ":" + t.getMessage();
      return false;
    } finally {
      stopFlag[0] = true;
      if (!errStr.isEmpty()) {
        float bat1 = pmBatTemp(ctx);
        int th1 = pmThermalStatus(ctx);
        pmLog("PROBEMAX_CSV|" + combo + "|" + resLabel + "|" + fmtUsed + "|" + supStr + "|NAO|-|-|-|"
            + (withEncoders ? "NAO" : "-") + "|" + bat0 + "C(t" + th0 + ")->" + bat1 + "C(t" + th1 + ")|" + errStr);
      }
      try { if (sC != null) sC.close(); } catch (Throwable ignored) { }
      try { if (s0 != null) s0.close(); } catch (Throwable ignored) { }
      try { if (dC != null) dC.close(); } catch (Throwable ignored) { }
      try { if (d0 != null) d0.close(); } catch (Throwable ignored) { }
      for (int i = 0; i < nTot; i++) {
        try { if (encs[i] != null) { encs[i].stop(); encs[i].release(); } } catch (Throwable ignored) { }
        try { if (rds[i] != null) rds[i].close(); } catch (Throwable ignored) { }
      }
    }
  }

  private static void pmAccumSync(long[] ts, long[] sumUs, long[] maxUs, int[] cnt) {
    long mn = Long.MAX_VALUE, mx = 0;
    for (long t : ts) { if (t <= 0) return; if (t < mn) mn = t; if (t > mx) mx = t; }
    long d = (mx - mn) / 1000L;
    if (d < 500000L) { sumUs[0] += d; if (d > maxUs[0]) maxUs[0] = d; cnt[0]++; }
  }

  private static int[][] repSz(int n, int w, int h) {
    int[][] r = new int[n][2]; for (int i = 0; i < n; i++) { r[i][0] = w; r[i][1] = h; } return r;
  }

  private static void pmPhase1(android.content.Context ctx, CameraManager cm, android.os.Handler h) throws Exception {
    String[][] combos = {
      { "UW+W+T3", "2", "5", "6" },
      { "UW+W+T5", "2", "5", "7" },
      { "UW+T3+T5", "2", "6", "7" },
      { "W+T3+T5", "5", "6", "7" }
    };
    int[][] ladder = { {1280,720}, {1920,1080}, {3840,2160} };
    String[] lnames = { "720p", "1080p", "4K" };
    for (String[] c : combos) {
      String[] p = { c[1], c[2], c[3] };
      for (int i = 0; i < ladder.length; i++) {
        boolean ok = pmRunCase(ctx, cm, h, "F1_" + c[0], lnames[i], p, repSz(3, ladder[i][0], ladder[i][1]), null, null, 10000, false);
        Thread.sleep(350);
        if (!ok) break;
      }
    }
  }

  private static void pmPhase2(android.content.Context ctx, CameraManager cm, android.os.Handler h) throws Exception {
    String[] p4 = { "2", "5", "6", "7" };
    int[][] ladder = { {1280,720}, {1920,1080}, {3840,2160} };
    String[] lnames = { "720p", "1080p", "4K" };
    int best = -1;
    for (int i = 0; i < ladder.length; i++) {
      boolean ok = pmRunCase(ctx, cm, h, "F2_UW+W+T3+T5", lnames[i], p4, repSz(4, ladder[i][0], ladder[i][1]), null, null, 10000, false);
      Thread.sleep(350);
      if (ok) best = i; else break;
    }
    if (best >= 0) {
      String[] p5 = { "2", "5", "6", "7", "5" };
      pmRunCase(ctx, cm, h, "F2_4TRAS+1ENC", lnames[best], p5, repSz(5, ladder[best][0], ladder[best][1]), null, null, 10000, false);
    }
  }

  private static void pmPhase3(android.content.Context ctx, CameraManager cm, android.os.Handler h) throws Exception {
    String[][] combos = {
      { "UW+W+F", "2", "5" },
      { "W+T5+F", "5", "7" },
      { "UW+T5+F", "2", "7" },
      { "UW+W+T5+F", "2", "5", "7" },
      { "UW+W+T3+T5+F", "2", "5", "6", "7" }
    };
    int[][] ladder = { {1280,720}, {1920,1080}, {3840,2160} };
    String[] lnames = { "720p", "1080p", "4K" };
    String bestCombo = null; String[] bestP = null; int bestIdx = -1;
    for (String[] c : combos) {
      String[] p = java.util.Arrays.copyOfRange(c, 1, c.length);
      for (int i = 0; i < ladder.length; i++) {
        boolean ok = pmRunCase(ctx, cm, h, "F3_" + c[0], lnames[i], p, repSz(p.length, ladder[i][0], ladder[i][1]), "1", ladder[i], 10000, false);
        Thread.sleep(400);
        if (ok) { if (p.length > (bestP != null ? bestP.length : 0) || (p.length == bestP.length && i > bestIdx)) { bestCombo = c[0]; bestP = p; bestIdx = i; } }
        else break;
      }
    }
    if (bestP != null) {
      pmRunCase(ctx, cm, h, "F3_CAM3_" + bestCombo, lnames[bestIdx], bestP, repSz(bestP.length, ladder[bestIdx][0], ladder[bestIdx][1]), "3", ladder[bestIdx], 10000, false);
    }
  }

  private static boolean pmHasSamsung8k(CameraCharacteristics cc) {
    try {
      for (CameraCharacteristics.Key<?> k : cc.getKeys()) {
        String nm = k.getName();
        if (nm != null && (nm.contains("availableVideoConfigurations") || nm.contains("availableStreamConfigurations") || nm.contains("Highres"))) {
          Object v = cc.get(k);
          if (v instanceof int[]) {
            int[] a = (int[]) v;
            for (int i = 0; i + 1 < a.length; i++) if (a[i] == 7680 && a[i + 1] == 4320) return true;
          }
        }
      }
    } catch (Throwable ignored) { }
    return false;
  }

  private static void pmPhase4(android.content.Context ctx, CameraManager cm, android.os.Handler h) throws Exception {
    java.util.ArrayList<String> k8 = new java.util.ArrayList<String>();
    for (String id : new String[] { "2", "5", "6", "7" }) {
      try {
        CameraCharacteristics cc = cm.getCameraCharacteristics(id);
        android.hardware.camera2.params.StreamConfigurationMap m = cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        android.hardware.camera2.params.StreamConfigurationMap mm = null;
        try { mm = cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION); } catch (Throwable ignored) { }
        boolean ok = (m != null && hasSize(m.getOutputSizes(android.graphics.ImageFormat.PRIVATE), 7680, 4320))
            || (mm != null && hasSize(mm.getOutputSizes(android.graphics.ImageFormat.PRIVATE), 7680, 4320))
            || pmHasSamsung8k(cc);
        if (ok) k8.add(id);
        else pmLog("PROBEMAX_CSV|F4_8K_p" + id + "|8K|PRIVATE|-|-|-|-|-|-|-|descartado pela Fase 0");
      } catch (Throwable ignored) { }
    }
    pmLog("F4_8K_CANDIDATES=" + k8);
    for (String id : k8) {
      pmRunCase(ctx, cm, h, "F4_1x8K_p" + id, "8K", new String[] { id }, new int[][] { {7680,4320} }, null, null, 10000, false);
      Thread.sleep(400);
    }
    String[][] pairs = { { "W+T5", "5", "7" }, { "W+UW", "5", "2" }, { "UW+T5", "2", "7" } };
    for (String[] pr : pairs) {
      if (k8.contains(pr[1]) && k8.contains(pr[2])) {
        pmRunCase(ctx, cm, h, "F4_2x8K_" + pr[0], "8K+8K", new String[] { pr[1], pr[2] }, new int[][] { {7680,4320}, {7680,4320} }, null, null, 10000, false);
        Thread.sleep(400);
      } else {
        pmLog("PROBEMAX_CSV|F4_2x8K_" + pr[0] + "|8K+8K|PRIVATE|-|-|-|-|-|-|-|descartado pela Fase 0");
      }
    }
    if (k8.contains("5")) {
      pmRunCase(ctx, cm, h, "F4_W8K+UW4K", "8K+4K", new String[] { "5", "2" }, new int[][] { {7680,4320}, {3840,2160} }, null, null, 10000, false);
      Thread.sleep(400);
      pmRunCase(ctx, cm, h, "F4_W8K+F1080p", "8K+1080p", new String[] { "5" }, new int[][] { {7680,4320} }, "1", new int[] {1920,1080}, 10000, false);
    }
  }

  private static void pmPhase5(android.content.Context ctx, CameraManager cm, android.os.Handler h) throws Exception {
    pmRunCase(ctx, cm, h, "F5_ENC_2x4K_UW+W", "4K", new String[] { "2", "5" }, repSz(2, 3840, 2160), null, null, 10000, true);
    Thread.sleep(400);
    pmRunCase(ctx, cm, h, "F5_ENC_3x1080p_UW+W+T5", "1080p", new String[] { "2", "5", "7" }, repSz(3, 1920, 1080), null, null, 10000, true);
    Thread.sleep(400);
    pmRunCase(ctx, cm, h, "F5_ENC_4x1080p_4TRAS", "1080p", new String[] { "2", "5", "6", "7" }, repSz(4, 1920, 1080), null, null, 10000, true);
    Thread.sleep(400);
    pmRunCase(ctx, cm, h, "F5_ENC_2T+F_1080p", "1080p", new String[] { "2", "5" }, repSz(2, 1920, 1080), "1", new int[] {1920,1080}, 10000, true);
    Thread.sleep(400);
    // Borda do orcamento HW (8K30 = 4K120 = 4x4K30):
    pmRunCase(ctx, cm, h, "F5_ENC_4x4K30_4TRAS", "4K", new String[] { "2", "5", "6", "7" }, repSz(4, 3840, 2160), null, null, 10000, true);
    Thread.sleep(400);
    pmRunCase(ctx, cm, h, "F5_ENC_3x4K+1080p", "3x4K+1080p", new String[] { "2", "5", "7", "6" },
        new int[][] { {3840,2160}, {3840,2160}, {3840,2160}, {1920,1080} }, null, null, 10000, true);
    Thread.sleep(400);
    pmRunCase(ctx, cm, h, "F5_ENC_1x8K30_W", "8K", new String[] { "5" }, new int[][] { {7680,4320} }, null, null, 10000, true);
    Thread.sleep(400);
    pmRunCase(ctx, cm, h, "F5_ENC_8K30+1080p_W+F", "8K+1080p", new String[] { "5" }, new int[][] { {7680,4320} }, "1", new int[] {1920,1080}, 10000, true);
  }

  private static void pmPhase6(android.content.Context ctx, CameraManager cm, android.os.Handler h) throws Exception {
    pmRunCase(ctx, cm, h, "F6_STAB60s_2x4K_UW+W", "4K", new String[] { "2", "5" }, repSz(2, 3840, 2160), null, null, 60000, true);
    Thread.sleep(1000);
    pmRunCase(ctx, cm, h, "F6_STAB60s_3x1080p_UW+W+T5", "1080p", new String[] { "2", "5", "7" }, repSz(3, 1920, 1080), null, null, 60000, true);
    Thread.sleep(1000);
    pmRunCase(ctx, cm, h, "F6_STAB60s_2T+F_1080p", "1080p", new String[] { "2", "5" }, repSz(2, 1920, 1080), "1", new int[] {1920,1080}, 60000, true);
  }

  /** Fase 7: confirmacoes rapidas (1: UW+W+T5 1080p PRIVATE [30,30]; 2: 3x4K30 HEVC 30s; 3: 8K vs 4K detalhe). */
  private static void pmPhase7(android.content.Context ctx, CameraManager cm, android.os.Handler h) throws Exception {
    // 1) UW+W+T5 1080p PRIVATE com [30,30] (ja setado em pmRunCase) + 10s
    pmRunCase(ctx, cm, h, "F7_1_UW+W+T5_PRIV_3030", "1080p", new String[] { "2", "5", "7" }, repSz(3, 1920, 1080), null, null, 10000, false);
    Thread.sleep(400);
    // 2) 3 lentes com 3 codificadores 4K30 por 30s
    pmRunCase(ctx, cm, h, "F7_2a_3x4K30_UW+W+T5", "4K", new String[] { "2", "5", "7" }, repSz(3, 3840, 2160), null, null, 30000, true);
    Thread.sleep(500);
    pmRunCase(ctx, cm, h, "F7_2b_3x4K30_UW+W+F", "4K", new String[] { "2", "5" }, repSz(2, 3840, 2160), "1", new int[] {3840,2160}, 30000, true);
    Thread.sleep(500);
    // 3) Gravar 10s em 8K (7680x4320) e 5s em 4K (3840x2160) no fisico 5 fora da DCIM + extrair recortes
    java.io.File dir = ctx.getExternalFilesDir(null);
    java.io.File f8k = new java.io.File(dir, "test_phys5_8k.mp4");
    java.io.File f4k = new java.io.File(dir, "test_phys5_4k.mp4");
    pmRecordPhys5(ctx, cm, h, 7680, 4320, 60000000, 10000, f8k);
    Thread.sleep(400);
    pmRecordPhys5(ctx, cm, h, 3840, 2160, 30000000, 5000, f4k);
    // Extrair frame + recorte central 1:1 (800x800 do 8K vs 400x400 ampliado 2x do 4K)
    pmCompareFrames(f8k, f4k, new java.io.File(dir, "crop_8k_vs_4k.png"));
  }

  private static void pmRecordPhys5(android.content.Context ctx, CameraManager cm, android.os.Handler h,
      int w, int htPx, int bitrate, long durMs, java.io.File outFile) {
    android.hardware.camera2.CameraDevice dev = null;
    android.hardware.camera2.CameraCaptureSession sess = null;
    android.media.MediaCodec mc = null;
    android.media.MediaMuxer mux = null;
    final boolean[] stop = { false };
    final int[] frames = { 0 };
    try {
      if (outFile.exists()) outFile.delete();
      mc = android.media.MediaCodec.createEncoderByType("video/hevc");
      android.media.MediaFormat mf = android.media.MediaFormat.createVideoFormat("video/hevc", w, htPx);
      mf.setInteger(android.media.MediaFormat.KEY_COLOR_FORMAT,
          android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
      mf.setInteger(android.media.MediaFormat.KEY_BIT_RATE, bitrate);
      mf.setInteger(android.media.MediaFormat.KEY_FRAME_RATE, 30);
      mf.setInteger(android.media.MediaFormat.KEY_I_FRAME_INTERVAL, 1);
      mc.configure(mf, null, null, android.media.MediaCodec.CONFIGURE_FLAG_ENCODE);
      android.view.Surface surf = mc.createInputSurface();
      mc.start();
      mux = new android.media.MediaMuxer(outFile.getAbsolutePath(), android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
      final android.media.MediaCodec fmc = mc;
      final android.media.MediaMuxer fmux = mux;
      final int[] track = { -1 };
      final boolean[] started = { false };
      Thread drain = new Thread(new Runnable() {
        public void run() {
          android.media.MediaCodec.BufferInfo bi = new android.media.MediaCodec.BufferInfo();
          while (!stop[0]) {
            try {
              int idx = fmc.dequeueOutputBuffer(bi, 50000);
              if (idx == android.media.MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                track[0] = fmux.addTrack(fmc.getOutputFormat());
                fmux.start();
                started[0] = true;
              } else if (idx >= 0) {
                java.nio.ByteBuffer buf = fmc.getOutputBuffer(idx);
                if (started[0] && (bi.flags & android.media.MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bi.size > 0 && buf != null) {
                  buf.position(bi.offset);
                  buf.limit(bi.offset + bi.size);
                  fmux.writeSampleData(track[0], buf, bi);
                  frames[0]++;
                }
                fmc.releaseOutputBuffer(idx, false);
              }
            } catch (Throwable ignored) { break; }
          }
        }
      }, "pm-mux");
      drain.start();
      dev = openSync(cm, "0", h);
      android.hardware.camera2.params.OutputConfiguration oc = new android.hardware.camera2.params.OutputConfiguration(surf);
      oc.setPhysicalCameraId("5");
      final java.util.concurrent.CountDownLatch cl = new java.util.concurrent.CountDownLatch(1);
      final android.hardware.camera2.CameraCaptureSession[] sa = new android.hardware.camera2.CameraCaptureSession[1];
      dev.createCaptureSession(new android.hardware.camera2.params.SessionConfiguration(
          android.hardware.camera2.params.SessionConfiguration.SESSION_REGULAR, java.util.Arrays.asList(oc),
          new java.util.concurrent.Executor() { public void execute(Runnable r) { h.post(r); } },
          new android.hardware.camera2.CameraCaptureSession.StateCallback() {
            public void onConfigured(android.hardware.camera2.CameraCaptureSession s) { sa[0] = s; cl.countDown(); }
            public void onConfigureFailed(android.hardware.camera2.CameraCaptureSession s) { cl.countDown(); }
          }));
      cl.await(5, java.util.concurrent.TimeUnit.SECONDS);
      sess = sa[0];
      if (sess == null) { pmLog("F7_REC " + w + "x" + htPx + " configFail"); return; }
      CaptureRequest.Builder rb = dev.createCaptureRequest(android.hardware.camera2.CameraDevice.TEMPLATE_RECORD,
          new java.util.HashSet<String>(java.util.Arrays.asList("5")));
      rb.addTarget(surf);
      rb.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<Integer>(30, 30));
      sess.setRepeatingRequest(rb.build(), null, h);
      Thread.sleep(durMs);
      sess.stopRepeating();
      Thread.sleep(200);
      stop[0] = true;
      drain.join(2000);
      if (started[0]) { try { fmux.stop(); } catch (Throwable ignored) { } }
      pmLog("F7_REC " + outFile.getName() + " " + w + "x" + htPx + " frames=" + frames[0] + " bytes=" + outFile.length());
    } catch (Throwable t) {
      pmLog("F7_REC " + w + "x" + htPx + " ERRO=" + t);
    } finally {
      stop[0] = true;
      try { if (sess != null) sess.close(); } catch (Throwable ignored) { }
      try { if (dev != null) dev.close(); } catch (Throwable ignored) { }
      try { if (mc != null) { mc.stop(); mc.release(); } } catch (Throwable ignored) { }
      try { if (mux != null) mux.release(); } catch (Throwable ignored) { }
    }
  }

  private static void pmCompareFrames(java.io.File f8k, java.io.File f4k, java.io.File outPng) {
    try {
      android.media.MediaMetadataRetriever r8 = new android.media.MediaMetadataRetriever();
      r8.setDataSource(f8k.getAbsolutePath());
      String w8 = r8.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
      String h8 = r8.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
      String d8 = r8.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);
      android.graphics.Bitmap b8 = r8.getFrameAtTime(3000000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
      r8.release();

      android.media.MediaMetadataRetriever r4 = new android.media.MediaMetadataRetriever();
      r4.setDataSource(f4k.getAbsolutePath());
      String w4 = r4.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
      String h4 = r4.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
      String d4 = r4.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);
      android.graphics.Bitmap b4 = r4.getFrameAtTime(2000000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
      r4.release();

      pmLog("F7_META 8K=" + w8 + "x" + h8 + " dur=" + d8 + "ms bmp=" + (b8 != null ? b8.getWidth() + "x" + b8.getHeight() : "null")
          + " | 4K=" + w4 + "x" + h4 + " dur=" + d4 + "ms bmp=" + (b4 != null ? b4.getWidth() + "x" + b4.getHeight() : "null"));
      if (b8 != null && b4 != null) {
        // Recorte central: 800x800 do 8K vs 400x400 do 4K escalado 2x (800x800) lado a lado + metrica de nitidez (gradiente medio)
        android.graphics.Bitmap c8 = android.graphics.Bitmap.createBitmap(b8, (b8.getWidth() - 800) / 2, (b8.getHeight() - 800) / 2, 800, 800);
        android.graphics.Bitmap c4raw = android.graphics.Bitmap.createBitmap(b4, (b4.getWidth() - 400) / 2, (b4.getHeight() - 400) / 2, 400, 400);
        android.graphics.Bitmap c4 = android.graphics.Bitmap.createScaledBitmap(c4raw, 800, 800, true);
        double s8 = pmSharpness(c8), s4 = pmSharpness(c4);
        pmLog(String.format(java.util.Locale.US, "F7_DETAIL sharp8K=%.2f sharp4K_up2x=%.2f ratio=%.2fx", s8, s4, s8 / Math.max(0.01, s4)));
        android.graphics.Bitmap side = android.graphics.Bitmap.createBitmap(1620, 840, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas cv = new android.graphics.Canvas(side);
        cv.drawColor(0xFF000000);
        cv.drawBitmap(c8, 0, 40, null);
        cv.drawBitmap(c4, 820, 40, null);
        android.graphics.Paint pt = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        pt.setColor(0xFFFFFFFF); pt.setTextSize(28f);
        cv.drawText("8K phys5 (100% crop 800x800) sharp=" + String.format(java.util.Locale.US, "%.1f", s8), 10, 30, pt);
        cv.drawText("4K phys5 (400x400 -> 2x) sharp=" + String.format(java.util.Locale.US, "%.1f", s4), 830, 30, pt);
        java.io.FileOutputStream fos = new java.io.FileOutputStream(outPng);
        side.compress(android.graphics.Bitmap.CompressFormat.PNG, 95, fos);
        fos.close();
        pmLog("F7_CROP salvo=" + outPng.getAbsolutePath() + " bytes=" + outPng.length());
        b8.recycle(); b4.recycle(); c8.recycle(); c4raw.recycle(); c4.recycle(); side.recycle();
      }
    } catch (Throwable t) {
      pmLog("F7_COMPARE ERRO=" + t);
    }
  }

  private static double pmSharpness(android.graphics.Bitmap b) {
    int w = b.getWidth(), h = b.getHeight();
    int[] px = new int[w * h];
    b.getPixels(px, 0, w, 0, 0, w, h);
    double sum = 0;
    for (int y = 0; y < h - 1; y++) {
      int row = y * w;
      for (int x = 0; x < w - 1; x++) {
        int c = px[row + x], r = px[row + x + 1], d = px[row + w + x];
        int l0 = ((c >> 16) & 255) + ((c >> 8) & 255) + (c & 255);
        int lr = ((r >> 16) & 255) + ((r >> 8) & 255) + (r & 255);
        int ld = ((d >> 16) & 255) + ((d >> 8) & 255) + (d & 255);
        sum += Math.abs(l0 - lr) + Math.abs(l0 - ld);
      }
    }
    return sum / ((double) (w - 1) * (h - 1));
  }

  public static void dngBaselineEv(Object ifd0, android.hardware.camera2.CaptureResult cr) {
    try {
      if (ifd0 == null || cr == null || prop("debug.clone.dngbaseev", 1f) == 0f) return;
      Integer boost = cr.get(android.hardware.camera2.CaptureResult.CONTROL_POST_RAW_SENSITIVITY_BOOST);
      int b = boost == null ? 100 : boost.intValue();
      double ev = (Math.log(Math.max(100, b) / 100.0) / Math.log(2.0)) + prop("debug.clone.dngev", 0f);
      long num = Math.round(ev * 100.0);
      java.lang.reflect.Method rm = ifd0.getClass().getDeclaredMethod("r", int.class, int.class, long[].class);
      rm.setAccessible(true);
      rm.invoke(ifd0, Integer.valueOf(10), Integer.valueOf(0xc62a), new long[] { num, 100L });
      log("dng: boost=" + b + " BaselineExposure=" + (num / 100.0) + " EV");
    } catch (Throwable t) {
      log("dng: erro BaselineExposure " + t);
    }
  }

  public static Object rawStreamFix(Object picType, Object streamInfo) {
    try {
      log("rawmap: " + picType + " -> " + streamInfo);
    } catch (Throwable ignored) {}
    return streamInfo;
  }

  public static int rawPhysLens = 0; // 0=normal(0), 1=UW(2), 2=T3(6), 3=1x(BACK_NORMAL), 4=5x(BACK_SECOND_TELE)
  private static boolean rawPhysLastBar = false;
  private static java.lang.ref.WeakReference<Object> rawZoomLv = new java.lang.ref.WeakReference<Object>(null);
  private static java.util.List rawZoomOrigList = null;
  private static android.graphics.Bitmap proBtnBmp = null;
  private static android.graphics.Bitmap getProBtnBmp() {
    if (proBtnBmp != null) return proBtnBmp;
    int s = 96;
    android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(s, s, android.graphics.Bitmap.Config.ARGB_8888);
    android.graphics.Canvas c = new android.graphics.Canvas(b);
    android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    p.setColor(0xFFFFFFFF);
    p.setStyle(android.graphics.Paint.Style.STROKE);
    p.setStrokeWidth(4.5f);
    c.drawRoundRect(new android.graphics.RectF(10f, 24f, s - 10f, s - 24f), 14f, 14f, p);
    p.setStyle(android.graphics.Paint.Style.FILL);
    p.setTextAlign(android.graphics.Paint.Align.CENTER);
    p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    p.setTextSize(28f);
    android.graphics.Paint.FontMetrics fm = p.getFontMetrics();
    float y = (s / 2f) - ((fm.ascent + fm.descent) / 2f);
    c.drawText("PRO", s / 2f, y, p);
    proBtnBmp = b;
    return b;
  }
  public static void qsProButton(Object holder) {
    try {
      if (Caps.appMode != 0 || prop("debug.clone.probtn", 0f) == 0f || holder == null) return;
      Object item = dfield(holder, "g");
      if (item == null || !"PICTURE_FORMAT_INDICATOR_MENU".equals(String.valueOf(dfield(item, "a")))) return;
      Object ivObj = dfield(holder, "b");
      if (ivObj instanceof android.widget.ImageView) {
        android.widget.ImageView iv = (android.widget.ImageView) ivObj;
        iv.setImageDrawable(new android.graphics.drawable.BitmapDrawable(iv.getResources(), getProBtnBmp()));
        iv.setColorFilter(null);
        iv.setContentDescription("Modo Pro");
      }
      Object rootObj = dfield(holder, "itemView");
      if (rootObj instanceof android.view.View) {
        android.view.View rv = (android.view.View) rootObj;
        rv.setContentDescription("Modo Pro");
        if (android.os.Build.VERSION.SDK_INT >= 30) rv.setStateDescription("");
      }
    } catch (Throwable ignored) {}
  }
  public static boolean qsTapPro(Object cam, Object j0) {
    try {
      if (Caps.appMode == 0 && j0 != null && "PICTURE_FORMAT_INDICATOR_MENU".equals(String.valueOf(j0))
          && prop("debug.clone.probtn", 0f) != 0f && cam != null) {
        log("probtn: abrindo modo Pro");
        cam.getClass().getMethod("x", int.class, boolean.class).invoke(cam, 3, false);
        return true;
      }
    } catch (Throwable t) { log("probtn: erro " + t); }
    return false;
  }
  public static boolean rawPhysActive() {
    if (Caps.appMode != 0 || rawphys() == 0f) return false;
    int l = rawPhysLens;
    return l == 1 || l == 2 || l == 3 || (l == 4 && (rawSolo() || rawFisica())) || prop("debug.clone.rawlens", 0f) != 0f;
  }
  private static boolean isRawActive() {
    try {
      Object st = stRef.get();
      if (st != null) return sget(st, fenum("PICTURE_FORMAT_INDICATOR")) != 0;
    } catch (Throwable ignored) {}
    return false;
  }
  private static boolean rawZoomMode() {
    if (Caps.appMode != 0 || rawphys() == 0f) return false;
    if ("1".equals(Caps.cam) || "3".equals(Caps.cam)) return false;
    return isRawActive();
  }
  private static void refreshZoomChildren(android.view.View v) {
    if (v == null) return;
    if ("com.sec.android.app.camera.layer.keyscreen.zoom.widget.ZoomLensTextButton".equals(v.getClass().getName())) {
      rawZoomBtnText(v);
      boolean sel = rawZoomBtnSel(v, v.isSelected());
      if (v.isSelected() != sel) v.setSelected(sel);
      return;
    }
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) refreshZoomChildren(g.getChildAt(i));
    }
  }
  public static void rawZoomRefresh() {
    try {
      final Object lv = rawZoomLv.get();
      final java.util.List orig = rawZoomOrigList;
      if (!(lv instanceof android.view.View) || orig == null) return;
      ((android.view.View) lv).postDelayed(new Runnable() { public void run() {
        try {
          Object ad = lv.getClass().getMethod("getAdapter").invoke(lv);
          if (ad != null) {
            java.util.List nl = rawZoomUiList(lv, orig);
            ad.getClass().getMethod("submitList", java.util.List.class).invoke(ad, nl);
            log("rawphys: barra zoom atualizada (" + nl.size() + " itens)");
          }
          refreshZoomChildren((android.view.View) lv);
        } catch (Throwable t) { log("rawphys: erro refresh " + t); }
      }}, 60L);
    } catch (Throwable ignored) {}
  }
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static java.util.List rawZoomUiList(Object lv, java.util.List list) {
    try {
      if (lv != null) rawZoomLv = new java.lang.ref.WeakReference<Object>(lv);
      if (list == null || list.isEmpty()) return list;
      boolean hasBackZoom = false;
      for (Object o : list) {
        Object a = dfield(o, "a");
        if (String.valueOf(a).startsWith("BACK_CAMERA_ZOOM_")) { hasBackZoom = true; break; }
      }
      if (!hasBackZoom) return list;
      rawZoomOrigList = new java.util.ArrayList(list);
      if (!rawZoomMode()) return list;
      Class<?> j0 = Class.forName("l9.j0");
      Class<?> w9e = Class.forName("w9.e");
      java.lang.reflect.Constructor<?> ctor = w9e.getConstructor(int.class, j0);
      java.util.ArrayList out = new java.util.ArrayList(4);
      out.add(ctor.newInstance(600, Enum.valueOf((Class) j0, "BACK_CAMERA_PRO_LENS_TYPE_WIDE")));
      out.add(ctor.newInstance(1000, Enum.valueOf((Class) j0, "BACK_CAMERA_PRO_LENS_TYPE_NORMAL")));
      out.add(ctor.newInstance(3000, Enum.valueOf((Class) j0, "BACK_CAMERA_PRO_LENS_TYPE_TELE")));
      out.add(ctor.newInstance(5000, Enum.valueOf((Class) j0, "BACK_CAMERA_PRO_LENS_TYPE_SECOND_TELE")));
      log("rawphys: barra unificada (4 lentes UW/W/T/ST, phys=" + rawPhysLens + ")");
      return out;
    } catch (Throwable t) { log("rawphys: erro uiList " + t); }
    return list;
  }
  public static boolean rawZoomBtnSel(Object z9b, boolean orig) {
    try {
      if (!rawZoomMode() || z9b == null) return orig;
      return rawZoomSel(z9b.getClass().getMethod("getCommandId").invoke(z9b), orig);
    } catch (Throwable ignored) { return orig; }
  }
  private static int rawPhysLastZoom = 1000;
  public static boolean rawZoomSel(Object j0, boolean orig) {
    if (!rawZoomMode() || j0 == null) return orig;
    String n = String.valueOf(j0);
    if (!n.startsWith("BACK_CAMERA_PRO_LENS_TYPE_")) return orig;
    if (rawPhysLens == 1) return "BACK_CAMERA_PRO_LENS_TYPE_WIDE".equals(n);
    if (rawPhysLens == 2) return "BACK_CAMERA_PRO_LENS_TYPE_TELE".equals(n);
    if (rawPhysLens == 4) return "BACK_CAMERA_PRO_LENS_TYPE_SECOND_TELE".equals(n);
    return "BACK_CAMERA_PRO_LENS_TYPE_NORMAL".equals(n);
  }
  public static boolean rawZoomTap(Object z9b) {
    try {
      if (!rawZoomMode() || z9b == null || !(lastCam instanceof android.app.Activity)) return false;
      String cmd = String.valueOf(z9b.getClass().getMethod("getCommandId").invoke(z9b));
      android.app.Activity cam = (android.app.Activity) lastCam;
      if ("BACK_CAMERA_PRO_LENS_TYPE_WIDE".equals(cmd)) { rawPhysSelect(cam, 1, 1000); return true; }
      if ("BACK_CAMERA_PRO_LENS_TYPE_NORMAL".equals(cmd)) { rawPhysSelect(cam, 3, 1000); return true; }
      if ("BACK_CAMERA_PRO_LENS_TYPE_TELE".equals(cmd)) { rawPhysSelect(cam, 2, (int) prop("debug.clone.rawz2", 1000f)); return true; }
      if ("BACK_CAMERA_PRO_LENS_TYPE_SECOND_TELE".equals(cmd)) { rawPhysSelect(cam, 4, (int) prop("debug.clone.rawz4", 1000f)); return true; }
    } catch (Throwable t) { log("rawphys: erro zoomTap " + t); }
    return false;
  }
  public static void rawZoomBtnText(Object btn) {
    try {
      if (!rawZoomMode() || btn == null) return;
      String cmd = String.valueOf(btn.getClass().getMethod("getCommandId").invoke(btn));
      String lbl = null;
      if ("BACK_CAMERA_PRO_LENS_TYPE_WIDE".equals(cmd)) lbl = "UW";
      else if ("BACK_CAMERA_PRO_LENS_TYPE_NORMAL".equals(cmd)) lbl = "W";
      else if ("BACK_CAMERA_PRO_LENS_TYPE_TELE".equals(cmd)) lbl = "T";
      else if ("BACK_CAMERA_PRO_LENS_TYPE_SECOND_TELE".equals(cmd)) lbl = "ST";
      if (lbl == null) return;
      Object k = dfield(btn, "k");
      if (k == null) return;
      Object c = dfield(k, "c");
      Object g = dfield(k, "g");
      if (c instanceof android.widget.TextView) ((android.widget.TextView) c).setText(lbl);
      if (g instanceof android.widget.TextView) ((android.widget.TextView) g).setText(lbl);
    } catch (Throwable ignored) {}
  }
  private static android.view.View findZoomView(android.view.View v) {
    if (v == null) return null;
    if ("com.sec.android.app.camera.layer.keyscreen.zoom.ZoomView".equals(v.getClass().getName())) return v;
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        android.view.View r = findZoomView(g.getChildAt(i));
        if (r != null) return r;
      }
    }
    return null;
  }
  /** RAW por lente: sem zoom digital. O valor pedido vira o nativo da lente travada. */
  public static int rawClampZoom(int v, Object f) {
    if (f != null && "BACK_FLASH".equals(String.valueOf(f))) flashMudou(v);
    return f != null && "ZOOM_VALUE".equals(String.valueOf(f)) ? rawClampZoom(v) : v;
  }
  private static int flashUltimo = -1;
  /** O app nao remonta a previa quando so a lanterna muda (o pedido dele fica igual): manda remontar. */
  private static void flashMudou(int v) {
    try {
      final Object cam = lastCam;
      if (v == flashUltimo || !(cam instanceof android.app.Activity)) return;
      flashUltimo = v;
      ((android.app.Activity) cam).getWindow().getDecorView().postDelayed(() -> engineApply((android.app.Activity) cam), 250);
    } catch (Throwable t) { log("flash: remontar " + t); }
  }
  public static int rawClampZoom(int v) {
    if (v == rawPhysLastZoom || !rawZoomMode()) return v;
    log("rawphys: zoom " + v + " recusado com RAW, lente nativa " + rawPhysLastZoom);
    return rawPhysLastZoom;
  }
  /** A roda de zoom continuo nao abre com RAW ligado. */
  public static boolean rawZoomBlocked() { return rawZoomMode(); }
  private static float rzX, rzY;
  private static boolean rzArrasto;
  /** Barra de lentes com RAW: o arrasto cancela o toque em vez de abrir o zoom continuo. null = engolir. */
  public static android.view.MotionEvent rawZoomTouch(android.view.View v, android.view.MotionEvent e) {
    int a = e.getActionMasked();
    if (a == android.view.MotionEvent.ACTION_DOWN) { rzX = e.getRawX(); rzY = e.getRawY(); rzArrasto = false; return e; }
    if (rzArrasto) return null;
    boolean gesto = a == android.view.MotionEvent.ACTION_POINTER_DOWN || a == android.view.MotionEvent.ACTION_MOVE
        && Math.hypot(e.getRawX() - rzX, e.getRawY() - rzY) > android.view.ViewConfiguration.get(v.getContext()).getScaledTouchSlop();
    if (!gesto || !rawZoomMode()) return e;
    rzArrasto = true;
    android.view.MotionEvent c = android.view.MotionEvent.obtain(e);
    c.setAction(android.view.MotionEvent.ACTION_CANCEL);
    return c;
  }
  /** EXIF: no RAW por lente o HAL informa o equivalente da principal (23 mm) tambem na 3x e na 5x, e 34 no 1,5x.
   *  A distancia focal real (mm x 100) ja gravada diz qual lente fotografou. */
  public static Integer equiv35(Object meta, Integer v) {
    try {
      java.lang.reflect.Field f = meta.getClass().getDeclaredField("focalLength");
      f.setAccessible(true);
      int mm100 = f.getInt(meta), n = v == null ? 0 : v;
      int certo = Limites.equivalente35(mm100, n);
      if (certo == n) return v;
      log("exif: equivalente " + n + " -> " + certo + " (focal " + mm100 / 100f + " mm)");
      return certo;
    } catch (Throwable t) { log("exif: equivalente " + t); return v; }
  }
  /** Com RAW ligado a previa nao tem HDR e o controle de exposicao do toque reage demais: vale a metade. */
  public static int evToque(int v) {
    return Caps.appMode == 0 && isRawActive() ? v / 2 : v;
  }
  private static void rawPhysSelect(final android.app.Activity cam, final int lens, final int zoomVal) {
    try {
      boolean needReopen = (lens != rawPhysLens);
      lenteAjustes(lens);
      rawPhysLens = lens;
      rawPhysLastZoom = zoomVal;
      log("rawphys: selecionar lens=" + lens + " zoom=" + zoomVal + " reopen=" + needReopen);
      if (needReopen) {
        if (!smoothReopen(cam)) reopenLater(0);
        android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        Runnable rz = new Runnable() { public void run() {
          try {
            android.view.View zv = findZoomView(cam.getWindow().getDecorView());
            if (zv != null) {
              zv.getClass().getMethod("C1", int.class).invoke(zv, zoomVal);
              log("rawphys: ZoomView.C1(" + zoomVal + ") ok");
            } else {
              log("rawphys: ZoomView null!");
            }
            rawZoomRefresh();
          } catch (Throwable t) { log("rawphys: erro C1 " + t); }
        }};
        h.postDelayed(rz, 950L);
        h.postDelayed(rz, 1350L);
      } else {
        android.view.View zv = findZoomView(cam.getWindow().getDecorView());
        if (zv != null) {
          zv.getClass().getMethod("C1", int.class).invoke(zv, zoomVal);
          log("rawphys: ZoomView.C1(" + zoomVal + ") direto ok");
        } else {
          log("rawphys: ZoomView direto null!");
        }
        rawZoomRefresh();
      }
    } catch (Throwable t) { log("rawphys: erro select " + t); }
  }
  public static void rawPhysTrim(java.util.List list) {
    try {
      if (rawZoomMode() && list != null && list.size() > 1) {
        int n = list.size();
        while (list.size() > 1) list.remove(list.size() - 1);
        log("rawphys: HDR " + n + " -> 1 quadro RAW");
      }
    } catch (Throwable ignored) {}
  }
  public static void rawPhysZero(Object reqOpts) {
    try {
      if (!(rawPhysActive() || rawZoomMode()) || reqOpts == null) return;
      java.lang.reflect.Field fa = reqOpts.getClass().getDeclaredField("a");
      fa.setAccessible(true);
      java.util.Map oldMap = (java.util.Map) fa.get(reqOpts);
      if (oldMap == null) return;
      java.util.HashMap newMap = new java.util.HashMap(oldMap);
      for (Object kObj : new java.util.ArrayList(newMap.keySet())) {
        String kn = ((android.hardware.camera2.CaptureRequest.Key) kObj).getName().toLowerCase();
        Object val = newMap.get(kObj);
        log("rawphys: key " + kn + "=" + val + " (" + (val == null ? "null" : val.getClass().getSimpleName()) + ")");
        if (kn.contains("dynamicshot")) {
          if (val instanceof Long) { newMap.put(kObj, Long.valueOf(0L)); log("rawphys: zeradoL " + kn); }
          else if (val instanceof Integer) { newMap.put(kObj, Integer.valueOf(0)); log("rawphys: zerado " + kn); }
        } else if (rawBound != null && kn.endsWith("capturehint")) {
          // O pipeline de burst do sensor nao aceita saidas presas a um sensor fisico (RAW): a camera caia com erro 4.
          newMap.remove(kObj);
          log("burst: removido " + kn);
        } else if (rawPhysActive() && kn.endsWith("capturephysicalid")) {
          newMap.remove(kObj);
          log("rawphys: removido " + kn);
        }
      }
      fa.set(reqOpts, newMap);
    } catch (Throwable t) { log("rawphys: erro zero " + t); }
  }
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static java.util.List rawPhysList(Object cap, java.util.List list) {
    try {
      if (rawPhysActive() && cap != null) {
        String cid = String.valueOf(cap.getClass().getMethod("a").invoke(cap));
        boolean force4080 = "2".equals(cid) || (("5".equals(cid) || "0".equals(cid)) && (rawPhysLens == 2 || rawPhysLens == 3 || (rawPhysLens == 4 && rawFisica())));
        if (force4080 || ((list == null || list.isEmpty()) && ("6".equals(cid) || "7".equals(cid)))) {
          android.util.Size sz = (force4080 && !(rawPhysLens == 2 && !"2".equals(cid) && rawFisica())) ? new android.util.Size(4080, 3060) : new android.util.Size(4000, 3000);
          Class<?> spmC = Class.forName("com.samsung.android.camera.core2.container.SensorPixelMode");
          Class<?> fmtC = Class.forName("com.samsung.android.camera.core2.util.SemImageFormat");
          Class<?> scC = Class.forName("com.samsung.android.camera.core2.container.SecStreamConfig");
          Object item = scC.getConstructor(int.class, android.util.Size.class, spmC, fmtC)
              .newInstance(Integer.parseInt(cid), sz, Enum.valueOf((Class) spmC, "MODE_DEFAULT"), Enum.valueOf((Class) fmtC, "RAW_SENSOR"));
          java.util.ArrayList out = new java.util.ArrayList();
          out.add(item);
          log("rawphys: injetado " + item);
          return out;
        }
      }
    } catch (Throwable t) { log("rawphys: erro list " + t); }
    return list;
  }
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static Object rawPhysCam(Object modeCmd, Object origCamId) {
    try {
      String orig = String.valueOf(origCamId);
      if (Caps.appMode == 0 && "SHOOTING_MODE_PHOTO".equals(String.valueOf(modeCmd))
          && ("BACK_SEAMLESS_ZOOM".equals(orig) || "BACK_NORMAL".equals(orig) || "BACK".equals(orig))
          && rawphys() != 0f) {
        int lens = rawPhysLens;
        if (lens == 0 && isRawActive()) {
          lens = 3;
          rawPhysLens = 3;
          rawPhysLastZoom = 1000;
          rawPhysLastBar = true;
        }
        int p = (int) prop("debug.clone.rawlens", 0f);
        if (p != 0) lens = p;
        if (lens >= 1 && lens <= 4) {
          Class xc = Class.forName("l9.x");
          String xn = lens == 1 ? "BACK_WIDE" : lens == 4 ? (rawSolo() ? "BACK_SECOND_TELE" : rawFisica() ? "BACK_TELE" : "BACK_SEAMLESS_ZOOM") : "BACK_TELE";
          Object res = Enum.valueOf(xc, xn);
          log("rawphys: " + origCamId + " -> " + res);
          return res;
        }
      }
    } catch (Throwable t) { log("rawphys: erro " + t); }
    return origCamId;
  }

  public static void rawMapLog(Object picType, Object streamInfo) {
    try {
      log("rawmap: " + picType + " -> " + streamInfo);
    } catch (Throwable ignored) {}
  }

  public static void rawListLog(java.util.List list) {
    try {
      if (list == null) return;
      for (int i = 0; i < list.size(); i++) log("rawlist[" + i + "]: " + list.get(i));
      android.content.Context ctx = Raw.app();
      if (ctx != null) {
        android.hardware.camera2.CameraManager cm = (android.hardware.camera2.CameraManager) ctx.getSystemService("camera");
        for (String pid : new String[]{"2", "5", "6", "7"}) {
          android.hardware.camera2.params.StreamConfigurationMap m = cm.getCameraCharacteristics(pid)
              .get(android.hardware.camera2.CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
          if (m == null) continue;
          for (int fmt : new int[]{32, 37, 38}) {
            android.util.Size[] sz = m.getOutputSizes(fmt);
            if (sz != null && sz.length > 0) log("phys " + pid + " fmt=" + fmt + ": " + java.util.Arrays.toString(sz));
          }
        }
      }
    } catch (Throwable ignored) {}
  }

  private static volatile float origBright = -2f;
  private static int origCor = -1;

  /** Branco do flash de tela com mapa de ganho: em janela HDR ele passa do branco comum (brilho de pico). */
  public static void flashHdr(android.view.View tela) {
    try {
      if (prop("debug.clone.flashhdr", 1f) == 0f || !(tela instanceof android.view.ViewGroup)) return;
      android.view.View branco = ((android.view.ViewGroup) tela).getChildAt(0);
      if (branco == null || branco.getBackground() instanceof android.graphics.drawable.BitmapDrawable) return;
      int cor = branco.getBackground() instanceof android.graphics.drawable.ColorDrawable
          ? ((android.graphics.drawable.ColorDrawable) branco.getBackground()).getColor() : 0xFFFFF0D2;
      android.graphics.Bitmap base = android.graphics.Bitmap.createBitmap(8, 8, android.graphics.Bitmap.Config.ARGB_8888);
      base.eraseColor(cor);
      android.graphics.Bitmap ganho = android.graphics.Bitmap.createBitmap(8, 8, android.graphics.Bitmap.Config.ALPHA_8);
      ganho.eraseColor(0xFF000000);
      android.graphics.Gainmap g = new android.graphics.Gainmap(ganho);
      g.setRatioMin(1f, 1f, 1f);
      g.setRatioMax(8f, 8f, 8f);
      g.setGamma(1f, 1f, 1f);
      g.setEpsilonSdr(0f, 0f, 0f);
      g.setEpsilonHdr(0f, 0f, 0f);
      g.setMinDisplayRatioForHdrTransition(1f);
      g.setDisplayRatioForFullHdr(8f);
      base.setGainmap(g);
      branco.setBackground(new android.graphics.drawable.BitmapDrawable(branco.getResources(), base));
      log("flash: tela em HDR");
    } catch (Throwable t) { log("flash: hdr " + t); }
  }
  public static void flashBright(final boolean on) {
    try {
      if (prop("debug.clone.flashbright", 1f) == 0f) return;
      final Object cam = lastCam;
      if (!(cam instanceof android.app.Activity)) return;
      final android.app.Activity a = (android.app.Activity) cam;
      a.runOnUiThread(new Runnable() { public void run() {
        try {
          android.view.Window w = a.getWindow();
          if (w == null) return;
          android.view.WindowManager.LayoutParams lp = w.getAttributes();
          if (on) {
            if (origBright < -1.5f) origBright = lp.screenBrightness;
            if (lp.screenBrightness != 1.0f) {
              lp.screenBrightness = 1.0f;
              w.setAttributes(lp);
              log("flash: brilho tela=1.0 (orig=" + origBright + ")");
            }
            if (prop("debug.clone.flashhdr", 1f) != 0f) {          // pico de brilho (HDR) enquanto o flash dura
              if (origCor < 0) origCor = w.getColorMode();
              w.setColorMode(android.content.pm.ActivityInfo.COLOR_MODE_HDR);
              if (android.os.Build.VERSION.SDK_INT >= 35) w.setDesiredHdrHeadroom(8f);
            }
          } else if (origBright >= -1.5f) {
            lp.screenBrightness = origBright;
            w.setAttributes(lp);
            origBright = -2f;
            if (origCor >= 0) {
              w.setColorMode(origCor);
              if (android.os.Build.VERSION.SDK_INT >= 35) w.setDesiredHdrHeadroom(0f);
              origCor = -1;
            }
            log("flash: brilho tela restaurado=" + lp.screenBrightness);
          }
        } catch (Throwable t) { log("flash: erro brilho " + t); }
      }});
    } catch (Throwable ignored) {}
  }

  // ---- Foto: menu unificado de Resolucao (MP) + Proporcao (3:4 / 9:16 / 1:1 / Full) ----
  private static android.widget.PopupWindow photoMenuPop = null;
  private static String photoMenuSide = "";
  public static void dismissPhotoMenu() {
    try {
      final android.widget.PopupWindow p = photoMenuPop;
      photoMenuPop = null;
      photoMenuSide = "";
      if (p != null && p.isShowing()) {
        android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        h.post(new Runnable() { public void run() { try { p.dismiss(); } catch (Throwable ignored) {} } });
      }
    } catch (Throwable ignored) {}
  }
  private static String photoLabel(String cmdName) {
    if (cmdName.endsWith("_NORMAL")) return cmdName.contains("_RATIO_") ? "3:4" : "12M";
    if (cmdName.endsWith("_MEDIUM")) return "24M";
    if (cmdName.endsWith("_HIGH")) return "50M";
    if (cmdName.endsWith("_ULTRA_HIGH")) return "200M";
    if (cmdName.endsWith("_WIDE")) return "9:16";
    if (cmdName.endsWith("_SQUARE")) return "1:1";
    if (cmdName.endsWith("_FULL")) return "Full";
    return cmdName;
  }
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static boolean photoMenuClick(final Object presenter, final Object item) {
    try {
      if (prop("debug.clone.photoratio", 1f) == 0f || Caps.appMode != 0) return false;
      if (presenter == null || item == null) return false;
      final String cmd = String.valueOf(dfield(item, "a"));
      final boolean isSize = "BACK_CAMERA_PICTURE_SIZE_WITH_MEDIUM_MENU".equals(cmd)
          || "BACK_CAMERA_PICTURE_SIZE_MENU".equals(cmd);
      if (!isSize) return false;
      if (photoMenuPop != null && photoMenuPop.isShowing() && cmd.equals(photoMenuSide)) {
        dismissPhotoMenu();
        return true;
      }
      dismissPhotoMenu();
      final Object camObj = dfield(presenter, "c");
      if (!(camObj instanceof android.app.Activity)) return false;
      final android.app.Activity cam = (android.app.Activity) camObj;
      final Object st = dfield(cam, "j");
      final Object d9l = dfield(cam, "l");
      if (st == null || d9l == null) return false;
      final Class j0 = Class.forName("l9.j0");
      final Class d8r = Class.forName("d8.r");
      final Class d8q = Class.forName("d8.q");
      final Class d9j = Class.forName("d9.j");
      final Object sizeMenuCmd = Enum.valueOf(j0, cmd);
      final Object ratioMenuCmd = Enum.valueOf(j0, "BACK_CAMERA_PICTURE_RATIO_MENU");
      java.util.List rawSizes = (java.util.List) d8r.getMethod("e", j0).invoke(null, sizeMenuCmd);
      if (rawSizes == null || rawSizes.isEmpty()) {
        rawSizes = (java.util.List) d8r.getMethod("e", j0).invoke(null, Enum.valueOf(j0, "BACK_CAMERA_PICTURE_SIZE_MENU"));
      }
      java.util.List rawRatios = (java.util.List) d8r.getMethod("e", j0).invoke(null, ratioMenuCmd);
      if (rawSizes == null || rawRatios == null) return false;
      java.lang.reflect.Method mp = presenter.getClass().getMethod("p", j0);
      final java.util.ArrayList<Object> sizes = new java.util.ArrayList<Object>();
      for (Object s : rawSizes) {
        try { if (Boolean.TRUE.equals(mp.invoke(presenter, s))) sizes.add(s); } catch (Throwable ignored) {}
      }
      if (sizes.isEmpty()) sizes.addAll(rawSizes);
      final java.util.ArrayList<Object> ratios = new java.util.ArrayList<Object>(rawRatios);
      final Object sizeKey = d8r.getMethod("c", j0).invoke(null, sizeMenuCmd);
      final Object ratioKey = d8r.getMethod("c", j0).invoke(null, ratioMenuCmd);
      final float den = cam.getResources().getDisplayMetrics().density;
      int cardW = cam.getResources().getDisplayMetrics().widthPixels - (int) (52 * den);
      android.widget.LinearLayout root = new android.widget.LinearLayout(cam);
      root.setOrientation(android.widget.LinearLayout.VERTICAL);
      root.setPadding((int) (20 * den), (int) (16 * den), (int) (20 * den), (int) (16 * den));
      android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
      bg.setColor(0xD61C1C1E);
      bg.setCornerRadius(26 * den);
      bg.setStroke((int) Math.max(1, den), 0x28FFFFFF);
      root.setBackground(bg);

      // Cabecalho: titulo "Tamanho da foto" + botao fechar "×"
      android.widget.LinearLayout hdr = new android.widget.LinearLayout(cam);
      hdr.setOrientation(android.widget.LinearLayout.HORIZONTAL);
      hdr.setGravity(android.view.Gravity.CENTER_VERTICAL);
      hdr.setPadding(0, 0, 0, (int) (12 * den));
      android.widget.TextView title = new android.widget.TextView(cam);
      title.setText("Tamanho da foto");
      title.setTextColor(0xFFFFFFFF);
      title.setTextSize(19f);
      title.setTypeface(null, android.graphics.Typeface.BOLD);
      title.setLayoutParams(new android.widget.LinearLayout.LayoutParams(0, -2, 1f));
      hdr.addView(title);
      android.widget.TextView closeBtn = new android.widget.TextView(cam);
      closeBtn.setText("\u2715");
      closeBtn.setTextColor(0xFFFFFFFF);
      closeBtn.setTextSize(13f);
      closeBtn.setGravity(android.view.Gravity.CENTER);
      android.graphics.drawable.GradientDrawable cbg = new android.graphics.drawable.GradientDrawable();
      cbg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
      cbg.setColor(0x2EFFFFFF);
      closeBtn.setBackground(cbg);
      int csz = (int) (28 * den);
      closeBtn.setLayoutParams(new android.widget.LinearLayout.LayoutParams(csz, csz));
      closeBtn.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) { dismissPhotoMenu(); } });
      hdr.addView(closeBtn);
      root.addView(hdr);

      final java.util.ArrayList<android.widget.TextView> sizeViews = new java.util.ArrayList<android.widget.TextView>();
      final java.util.ArrayList<android.widget.TextView> ratioViews = new java.util.ArrayList<android.widget.TextView>();
      final android.widget.TextView descTv = new android.widget.TextView(cam);
      final Runnable refresh = new Runnable() { public void run() {
        try {
          int curS = sget(st, sizeKey);
          int curR = sget(st, ratioKey);
          String actSizeLbl = "12M", actRatioLbl = "3:4";
          for (int i = 0; i < sizes.size() && i < sizeViews.size(); i++) {
            int v = (Integer) d8r.getMethod("d", j0).invoke(null, sizes.get(i));
            boolean act = (v == curS);
            android.widget.TextView tv = sizeViews.get(i);
            if (act) {
              actSizeLbl = tv.getText().toString();
              android.graphics.drawable.GradientDrawable pill = new android.graphics.drawable.GradientDrawable();
              pill.setCornerRadius(20 * den);
              pill.setColor(0x66000000);
              tv.setBackground(pill);
              tv.setTextColor(0xFFFFD600);
            } else {
              tv.setBackground(null);
              tv.setTextColor(0xFFFFFFFF);
            }
          }
          for (int i = 0; i < ratios.size() && i < ratioViews.size(); i++) {
            int v = (Integer) d8r.getMethod("d", j0).invoke(null, ratios.get(i));
            boolean act = (v == curR);
            android.widget.TextView tv = ratioViews.get(i);
            if (act) {
              actRatioLbl = tv.getText().toString();
              android.graphics.drawable.GradientDrawable pill = new android.graphics.drawable.GradientDrawable();
              pill.setCornerRadius(20 * den);
              pill.setColor(0x66000000);
              tv.setBackground(pill);
              tv.setTextColor(0xFFFFD600);
            } else {
              tv.setBackground(null);
              tv.setTextColor(0xFFFFFFFF);
            }
          }
          String desc = "Resolu\u00e7\u00e3o " + actSizeLbl + " \u2022 Propor\u00e7\u00e3o " + actRatioLbl;
          if ("200M".equals(actSizeLbl)) desc = "Resolu\u00e7\u00e3o ultra-alta de 200 MP (" + actRatioLbl + ")";
          else if ("50M".equals(actSizeLbl)) desc = "Resolu\u00e7\u00e3o alta de 50 MP (" + actRatioLbl + ")";
          else if ("24M".equals(actSizeLbl)) desc = "Resolu\u00e7\u00e3o m\u00e9dia de 24 MP (" + actRatioLbl + ")";
          else if ("12M".equals(actSizeLbl)) desc = "Resolu\u00e7\u00e3o padr\u00e3o de 12 MP (" + actRatioLbl + ")";
          descTv.setText(desc);
        } catch (Throwable ignored) {}
      }};

      int lblW = (int) (68 * den);
      int rowH = (int) (38 * den);
      // Linha 1: Tamanho
      android.widget.LinearLayout row1 = new android.widget.LinearLayout(cam);
      row1.setOrientation(android.widget.LinearLayout.HORIZONTAL);
      row1.setGravity(android.view.Gravity.CENTER_VERTICAL);
      row1.setPadding(0, (int) (4 * den), 0, (int) (4 * den));
      android.widget.TextView lbl1 = new android.widget.TextView(cam);
      lbl1.setText("Tamanho");
      lbl1.setTextColor(0x99FFFFFF);
      lbl1.setTextSize(13f);
      lbl1.setGravity(android.view.Gravity.CENTER_VERTICAL);
      lbl1.setLayoutParams(new android.widget.LinearLayout.LayoutParams(lblW, rowH));
      row1.addView(lbl1);
      for (final Object sc : sizes) {
        android.widget.TextView tv = new android.widget.TextView(cam);
        tv.setText(photoLabel(String.valueOf(sc)));
        tv.setTextSize(15f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setGravity(android.view.Gravity.CENTER);
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(0, rowH, 1f);
        tv.setLayoutParams(lp);
        tv.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) {
          try {
            Object qm = Enum.valueOf(j0, "QUICK_SETTING_MENU");
            Object x = d8q.getMethod("a", d9j, Object.class, j0).invoke(null, d9l, qm, sc);
            x.getClass().getMethod("a").invoke(x);
            log("photoratio: toque size=" + sc);
            v.post(refresh);
            v.postDelayed(refresh, 150L);
            v.postDelayed(refresh, 350L);
          } catch (Throwable t) { log("photoratio: erro size " + t); }
        }});
        sizeViews.add(tv);
        row1.addView(tv);
      }
      root.addView(row1);

      // Linha 2: Proporcao
      android.widget.LinearLayout row2 = new android.widget.LinearLayout(cam);
      row2.setOrientation(android.widget.LinearLayout.HORIZONTAL);
      row2.setGravity(android.view.Gravity.CENTER_VERTICAL);
      row2.setPadding(0, (int) (4 * den), 0, (int) (4 * den));
      android.widget.TextView lbl2 = new android.widget.TextView(cam);
      lbl2.setText("Propor\u00e7\u00e3o");
      lbl2.setTextColor(0x99FFFFFF);
      lbl2.setTextSize(13f);
      lbl2.setGravity(android.view.Gravity.CENTER_VERTICAL);
      lbl2.setLayoutParams(new android.widget.LinearLayout.LayoutParams(lblW, rowH));
      row2.addView(lbl2);
      for (final Object rc : ratios) {
        android.widget.TextView tv = new android.widget.TextView(cam);
        tv.setText(photoLabel(String.valueOf(rc)));
        tv.setTextSize(15f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setGravity(android.view.Gravity.CENTER);
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(0, rowH, 1f);
        tv.setLayoutParams(lp);
        tv.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) {
          try {
            Object qm = Enum.valueOf(j0, "QUICK_SETTING_MENU");
            Object x = d8q.getMethod("a", d9j, Object.class, j0).invoke(null, d9l, qm, rc);
            x.getClass().getMethod("a").invoke(x);
            log("photoratio: toque ratio=" + rc);
            v.post(refresh);
            v.postDelayed(refresh, 150L);
            v.postDelayed(refresh, 350L);
          } catch (Throwable t) { log("photoratio: erro ratio " + t); }
        }});
        ratioViews.add(tv);
        row2.addView(tv);
      }
      root.addView(row2);

      // Divisor + texto descritivo igual ao painel do Video
      android.view.View div = new android.view.View(cam);
      div.setBackgroundColor(0x26FFFFFF);
      android.widget.LinearLayout.LayoutParams dlp = new android.widget.LinearLayout.LayoutParams(-1, (int) Math.max(1, den));
      dlp.topMargin = (int) (10 * den);
      dlp.bottomMargin = (int) (10 * den);
      div.setLayoutParams(dlp);
      root.addView(div);

      descTv.setTextColor(0xDDFFFFFF);
      descTv.setTextSize(13f);
      root.addView(descTv);

      refresh.run();
      final android.widget.PopupWindow pop = new android.widget.PopupWindow(root, cardW, -2, false);
      pop.setOutsideTouchable(true);
      pop.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
      pop.setElevation(12 * den);
      int yOff = (int) (78 * den);
      try {
        int qsId = cam.getResources().getIdentifier("quick_setting_main_list", "id", cam.getPackageName());
        android.view.View anchor = qsId != 0 ? cam.findViewById(qsId) : null;
        if (anchor != null && anchor.getHeight() > 0 && anchor.getHeight() < (int) (180 * den)) {
          int[] loc = new int[2];
          anchor.getLocationInWindow(loc);
          yOff = loc[1] + anchor.getHeight() + (int) (6 * den);
        }
      } catch (Throwable ignored) {}
      pop.showAtLocation(cam.getWindow().getDecorView(), android.view.Gravity.TOP | android.view.Gravity.CENTER_HORIZONTAL, 0, yOff);
      photoMenuPop = pop;
      photoMenuSide = cmd;
      log("photoratio: abrir " + cmd + " sizes=" + sizes.size() + " ratios=" + ratios.size());
      return true;
    } catch (Throwable t) { log("photoratio: erro " + t); return false; }
  }

  // Botão "Restaurar" da barra de controles: fica sempre desligado no Foto (voltar ao automático é pelo toque
  // duplo ou pelo "A"), então sai da barra (largura zero, sem margem). Desligar: debug.clone.semreset=0
  public static boolean semReset() { return prop("debug.clone.semreset", 1f) != 0f; }
  public static int resetContador(int modificados) { return semReset() ? 0 : modificados; }
  public static void barraItem(android.view.View v, int tipo) {
    android.view.ViewGroup.LayoutParams lp = v.getLayoutParams();
    if (lp == null) return;
    if (tipo == 0 && semReset()) { lp.width = 0; v.setVisibility(android.view.View.GONE); }
    else if (lp.width == 0) { lp.width = android.view.ViewGroup.LayoutParams.WRAP_CONTENT; v.setVisibility(android.view.View.VISIBLE); }
    else return;
    v.setLayoutParams(lp);
  }
}
