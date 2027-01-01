package br.clone;

import android.graphics.Rect;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.util.Log;

public final class Fx {
  private static String last = "";
  static void log(String s) {
    if (!s.equals(last)) { last = s; Log.i("CloneFix", s); }
  }

  /** true no modo Video com sessao 8K: o atalho 1.5x fica indisponivel. */
  public static boolean no15() {
    try {
      boolean r = (Caps.appMode == 1 && Caps.last8k) || fusaoAtiva();   // Fusion Cam: o 1x ja passa pelo 1,5x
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
    int n = m;
    if (!booted) {
      booted = true;
      n = ModoInicial.de(m, Ocultos.on("pro"));
      if (n != m) log("boot: modo " + m + " salvo -> Foto");
    }
    if (zoomAbrirPendente) zoomAbrir(n);   // antes de Z recarregar o zoom guardado
    return mode(n);
  }
  /** vc/r.e: o modo Noturno voltava o HEIF para desligado e gravava JPG. true = fica como o usuario escolheu.
   *  debug.clone.heicnoite=0 volta ao comportamento da Samsung. */
  public static boolean heicNoNoturno() { return Caps.appMode == 18 && prop("debug.clone.heicnoite", 1f) != 0f; }

  /** Fotos em HEIC por padrao (pedido do Ique): liga uma vez em quem ja tinha o app instalado. Depois disso vale a
   *  chave "Fotos de alta eficiencia" das Configuracoes. */
  private static void heicLigarUmaVez(Object st) {
    try {
      android.content.SharedPreferences p = prefs();
      if (p == null || p.contains("clone_heic_ligado")) return;
      Object heif = fenum("HEIF");
      sset(st, heif, 1);
      // so marca se gravou mesmo; senao tenta de novo na proxima abertura
      if (sget(st, heif) == 1) p.edit().putString("clone_heic_ligado", "1").apply();
    } catch (Throwable t) { log("heic: " + t); }
  }

  /** "Zoom ao abrir (Foto)" em Mais ajustes: zoom x1000 guardado como texto; 0 = como a camera ficou. */
  // ---------- Fusion Cam (Mais ajustes > Zoom e lentes): um botao so para varias focais da mesma lente ----------
  private static final int[][] FUSAO = { {600, 740, 800}, {1000, 1220, 1530}, {5000, 10000} };   // 13/16/18, 23/28/35, 115/230 mm
  private static final int[] FUSAO_FRENTE = {1000, 1220, 1400};   // 25/30/35 mm
  private static boolean frente() { return "1".equals(camBase()); }
  static boolean fusaoLigada() {
    android.content.SharedPreferences p = prefs();
    return p != null && ("0".equals(camBase()) || frente()) && Pref.ligado(p, "clone_fusion_cam", false) && prop("debug.clone.fusao", 1f) != 0f;
  }
  /** Foto, Video, Timelapse e Noturno (fora do macro): nos outros modos os atalhos de sempre ficam. debug.clone.fusaonoite=0 tira o
   *  Noturno. */
  private static boolean fusaoAtiva() {
    return (Caps.appMode == 0 || Caps.appMode == 1
        || (Caps.appMode == 12 && prop("debug.clone.zoompadrao", 1f) != 0f)
        || (Caps.appMode == 18 && prop("debug.clone.fusaonoite", 1f) != 0f)
        || (Caps.appMode == 5 && prop("debug.clone.panofusao", 1f) != 0f))
        && !macro && fusaoLigada();
  }
  private static int[] grupoFusao(int z) {
    if (frente()) return z >= 1000 && z < 2000 ? FUSAO_FRENTE : null;
    if (z >= 600 && z < 1000) return FUSAO[0];
    if (z >= 1000 && z < 2000) return FUSAO[1];
    if (z >= 5000 && z < 20000) return FUSAO[2];
    return null;
  }
  /** Toque num botao de zoom: se ele ja e o escolhido, vai para a proxima focal do grupo. */
  private static boolean fusaoTap(Object z9b) {
    try {
      if (!fusaoAtiva() || rawZoomMode() || !(lastCam instanceof android.app.Activity)) return false;
      int botao = (Integer) z9b.getClass().getMethod("getZoomValue").invoke(z9b);
      if (botao == focalExtra && prop("debug.clone.focalbarra", 0f) != 0f) return false;   // o botao extra vai ao valor dele
      int[] g = grupoFusao(botao);
      if (g == null) return false;
      if (g == FUSAO[1] && Caps.appMode == 1 && Caps.last8k) return false;   // em 8K o app nao oferece o 1,5x
      int atual = zoomAtual();
      // Panoramica: cada botao e uma lente; vindo de outra, o app precisa trocar de lente (so o zoom ampliava a errada)
      // cada lente lembra a focal escolhida (Foto e Video separados)
      String lembranca = "clone_fusao_lente_" + Caps.appMode + "_" + (g == FUSAO_FRENTE ? "f" : g == FUSAO[0] ? "0" : g == FUSAO[1] ? "1" : "2");
      int alvo = g[0];
      if (Caps.appMode == 5 && grupoFusao(atual) != g) {   // o app troca a lente; a focal lembrada volta depois que ela abre
        panoVoltaFocal(lerFocal(lembranca), botao, g);
        return false;
      }
      if (grupoFusao(atual) == g) {                     // o botao ja escolhido: a proxima focal
        for (int v : g) if (v > atual + 50) { alvo = v; break; }
        prefs().edit().putString(lembranca, String.valueOf(alvo)).apply();
      } else {                                          // vindo de outra lente: a lembrada; sem ela, a focal padrao
        int volta = lerFocal(lembranca);
        if (grupoFusao(volta) != g) volta = lerFocal(frente() ? CHAVE_ZOOM_ABRIR_FRENTE : Caps.appMode == 1 ? CHAVE_ZOOM_ABRIR_VIDEO : CHAVE_ZOOM_ABRIR);
        if (grupoFusao(volta) == g) alvo = volta;
        if (alvo == botao) return false;                // o toque do app ja faz
      }
      android.view.View zv = findZoomView(((android.app.Activity) lastCam).getWindow().getDecorView());
      if (zv == null) return false;
      zv.getClass().getMethod("C1", int.class).invoke(zv, alvo);
      log("fusao: " + atual + " -> " + alvo);
      return true;
    } catch (Throwable t) { log("fusao: " + t); return false; }
  }
  /** Distancia focal padrao escolhida nas Configuracoes para o modo e a camera atuais (0 = como ficou). */
  static int focalPadrao() {
    return lerFocal(frente() ? CHAVE_ZOOM_ABRIR_FRENTE : Caps.appMode == 1 ? CHAVE_ZOOM_ABRIR_VIDEO : CHAVE_ZOOM_ABRIR);
  }
  private static void panoVoltaFocal(final int focal, final int botao, int[] grupo) {
    if (focal == botao || grupoFusao(focal) != grupo) return;
    final android.app.Activity a = (android.app.Activity) lastCam;
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
      try {
        if (Caps.appMode != 5 || a.isDestroyed() || zoomAtual() != botao) return;   // ja saiu ou mexeu de novo
        android.view.View zv = findZoomView(a.getWindow().getDecorView());
        if (zv == null) return;
        zv.getClass().getMethod("C1", int.class).invoke(zv, focal);
        log("fusao: volta a " + focal);
      } catch (Throwable t) { log("fusao: volta " + t); }
    } }, 1500L);
  }
  /** Com a fusao, os atalhos de 1,5x e 10x saem da barra (viram passos do 1x e do 5x). */
  private static java.util.List semBotoesDaFusao(java.util.List list) throws Exception {
    java.util.ArrayList<Object> out = new java.util.ArrayList<Object>(list.size());
    for (Object o : list) {
      int v = ((Integer) dfield(o, "b")).intValue();
      if (frente() ? v != 1400 : v != 1500 && v != 10000) out.add(o);
    }
    return out;
  }
  private static int lerFocal(String chave) {
    android.content.SharedPreferences p = prefs();
    Object g = p == null ? null : p.getAll().get(chave);
    try {
      int v = g == null ? 0 : Integer.parseInt(String.valueOf(g));
      if (v == 1500 && !CHAVE_ZOOM_ABRIR_FRENTE.equals(chave)) {   // 35 mm: o EXIF trunca 23 x 1,5 = 34
        if (p != null) { try { p.edit().putString(chave, "1530").apply(); } catch (Throwable t) { } }
        return 1530;
      }
      if (v == 1200) {
        if (p != null) { try { p.edit().putString(chave, "1220").apply(); } catch (Throwable t) { } }
        return 1220;
      }
      return v;
    } catch (Throwable t) { return 0; }
  }

  /** x9.c.a, barra por lente: o nivel do zoom atual. Com a fusao, o de 10x nao tem botao e cai no 5x. */
  public static int nivelDaBarra(Object atual, java.util.List itens) {
    int nivel = 0;
    try {
      nivel = (Integer) dfield(atual, "b");
      if (!fusaoAtiva() || itens == null) return nivel;
      int zoom = (Integer) dfield(atual, "a");
      int base = frente() ? 1000 : 5000;                  // o botao que absorve os outros
      if (zoom < base || zoom >= (frente() ? 2000 : 20000)) return nivel;
      java.lang.reflect.Method d = Class.forName("d8.r").getMethod("d", Class.forName("l9.j0"));
      int cinco = -1;
      for (Object o : itens) {
        int n = (Integer) d.invoke(null, dfield(o, "a"));
        if (n == nivel) return nivel;
        if ((Integer) dfield(o, "b") == base) cinco = n;
      }
      return cinco >= 0 ? cinco : nivel;
    } catch (Throwable t) { log("fusao: nivel " + t); return nivel; }
  }

  /** ZoomLensListView.z: o ultimo botao so fica marcado no valor exato dele; com a fusao o 5x vai ate 20x. */
  public static int fimDoUltimoBotao(int valor) {
    try {
      if (!fusaoAtiva()) return valor;
      if (frente()) return valor >= 1000 && valor < 2000 ? 1999 : valor;
      return valor >= 5000 && valor < 20000 ? 19999 : valor;
    } catch (Throwable t) { return valor; }
  }

  public static final String CHAVE_ZOOM_ABRIR = "clone_zoom_abrir";
  public static final String CHAVE_ZOOM_ABRIR_VIDEO = "clone_zoom_abrir_video";
  public static final String CHAVE_ZOOM_ABRIR_FRENTE = "clone_zoom_abrir_frente";
  private static volatile int focalFrente = 0, zoomAbrirFace = 0;   // focal da frontal ainda por aplicar; camera do valor pendente
  private static volatile int focalTraseira = 0;   // focal do Foto a aplicar quando o app abriu na frontal
  private static volatile int focalVideo = 0, zoomAbrirModo = 0;   // focal do Video ainda por aplicar; modo do valor pendente
  private static volatile int modoAnterior = -1, ultimoZoomFoto = 0, ultimoZoomVideo = 0;
  private static boolean zoomAbrirPendente = false;
  private static int zoomAbrirValor = 0;
  private static long zoomAbrirAte = 0, zoomAbrirDesde = 0;

  /** Uma vez por abertura (marcado em bootStab): guarda o zoom escolhido se o app abriu no Foto.
   *  debug.clone.zoomabrir=0 desliga. */
  private static void zoomAbrir(int modo) {
    zoomAbrirPendente = false;
    zoomAbrirValor = 0;
    zoomAbrirDesde = 0;
    focalVideo = 0;
    zoomAbrirModo = 0;
    focalFrente = 0;
    zoomAbrirFace = 0;
    focalTraseira = 0;
    ultimoZoomFoto = 0;
    ultimoZoomVideo = 0;
    modoAnterior = modo;
    try {
      if (prop("debug.clone.zoomabrir", 1f) == 0f) return;
      focalVideo = lerFocal(CHAVE_ZOOM_ABRIR_VIDEO);   // aplicada na primeira vez no Video
      focalFrente = lerFocal(CHAVE_ZOOM_ABRIR_FRENTE);   // aplicada na primeira vez na frontal
      if (modo != 0 && modo != 13) return;
      zoomAbrirValor = lerFocal(CHAVE_ZOOM_ABRIR);
      zoomAbrirAte = android.os.SystemClock.uptimeMillis() + 8000;
    } catch (Throwable t) { log("zoom ao abrir " + t); }
  }

  /** vc.j.Z, logo depois de o app restaurar o zoom do modo e antes de a previa abrir: ja grava o zoom escolhido, para a
   *  primeira imagem sair nele (so depois da previa, o quadro saltava cerca de 1 s depois). */
  public static void zoomAntes(Object st) {
    frenteAntes(st);
    int v = zoomAbrirValor;
    if (v <= 0) return;
    try {
      if (zoomAbrirFace != 0 || Caps.appMode != zoomAbrirModo || macro || android.os.SystemClock.uptimeMillis() > zoomAbrirAte) return;   // valor da frontal nao vai para a traseira
      if (((Integer) st.getClass().getMethod("f").invoke(st)).intValue() != 0) return;
      st.getClass().getMethod("a0", int.class, Class.forName("l9.f0")).invoke(st, v, fenum("ZOOM_VALUE"));
      log("zoom ao abrir, antes da previa: " + v);
    } catch (Throwable t) { log("zoom ao abrir " + t); }
  }

  /** O mesmo na frontal: abrindo nela, ou na primeira virada, a focal escolhida ja sai na primeira imagem (antes aparecia
   *  em 25 mm e fechava depois). Nao consome focalFrente: o zoomAbrirAplicar continua depois da previa, como reserva.
   *  debug.clone.frenteantes=0 volta ao anterior. */
  private static void frenteAntes(Object st) {
    int f = focalFrente;
    if (f <= 0) return;
    try {
      if ((Caps.appMode != 0 && Caps.appMode != 1) || macro || prop("debug.clone.frenteantes", 1f) == 0f) return;
      if (((Integer) st.getClass().getMethod("f").invoke(st)).intValue() != 1) return;
      st.getClass().getMethod("a0", int.class, Class.forName("l9.f0")).invoke(st, f, fenum("ZOOM_VALUE"));
      log("frontal, antes da previa: " + f);
    } catch (Throwable t) { log("frontal antes " + t); }
  }

  /** Caps.frontEnter: o zoom com que a previa da frontal comeca. O app o regrava ao preparar a previa (depois do
   *  zoomAntes), entao a focal escolhida tem de sair daqui; sem escolha, 25 mm como antes. */
  public static int frentePadrao() {
    try {
      if ((Caps.appMode != 0 && Caps.appMode != 1) || macro || prop("debug.clone.frenteantes", 1f) == 0f
          || prop("debug.clone.zoomabrir", 1f) == 0f) return 1000;
      int f = lerFocal(CHAVE_ZOOM_ABRIR_FRENTE);
      if (f <= 1000 || f > 4000) return 1000;
      log("frontal, previa comeca em " + f);
      return f;
    } catch (Throwable t) { log("frontal padrao " + t); return 1000; }
  }

  /** Chamado depois da previa (Histo.conferir). O vc.j.Z volta o zoom ao padrao do modo, entao a escolha entra aqui,
   *  pela ZoomView (o mesmo caminho do toque no botao). So na traseira. */
  public static void zoomAbrirAplicar(final android.app.Activity a) {
    if (zoomAbrirValor > 0 && zoomAbrirFace == 0 && zoomAbrirModo == 0 && frente()) {   // abriu na frontal: guarda para a traseira
      focalTraseira = zoomAbrirValor;
      zoomAbrirValor = 0;
    }
    if (focalTraseira > 0 && Caps.appMode == 0 && !macro && "0".equals(Caps.cam)) {
      zoomAbrirValor = focalTraseira;
      zoomAbrirModo = 0;
      zoomAbrirFace = 0;
      focalTraseira = 0;
      zoomAbrirAte = android.os.SystemClock.uptimeMillis() + 8000;
    }
    if (focalFrente > 0 && (Caps.appMode == 0 || Caps.appMode == 1) && !macro && frente()) {
      zoomAbrirValor = focalFrente;
      zoomAbrirModo = Caps.appMode;
      zoomAbrirFace = 1;
      focalFrente = 0;
      zoomAbrirAte = android.os.SystemClock.uptimeMillis() + 8000;
    }
    if (focalVideo > 0 && Caps.appMode == 1 && !macro && "0".equals(Caps.cam)) {   // na frontal a focal do Video espera
      zoomAbrirValor = focalVideo;
      zoomAbrirModo = 1;
      zoomAbrirFace = 0;
      focalVideo = 0;
      zoomAbrirAte = android.os.SystemClock.uptimeMillis() + 8000;
    }
    final int v = zoomAbrirValor;
    if (v <= 0) return;
    long agora = android.os.SystemClock.uptimeMillis();
    if (agora > zoomAbrirAte || Caps.appMode != zoomAbrirModo || macro) { zoomAbrirValor = 0; return; }
    if (agora < zoomAbrirDesde) {
      a.getWindow().getDecorView().postDelayed(new Runnable() { public void run() { zoomAbrirAplicar(a); } }, zoomAbrirDesde - agora + 60);
      return;
    }
    a.runOnUiThread(new Runnable() { public void run() {
      try {
        Object st = stRef.get();
        android.view.View zv = findZoomView(a.getWindow().getDecorView());
        if (st == null || zoomAbrirValor != v || zv == null || !zv.isShown()) return;   // tenta na proxima conferencia
        zoomAbrirValor = 0;
        if (((Integer) st.getClass().getMethod("f").invoke(st)).intValue() != zoomAbrirFace) return;
        zv.getClass().getMethod("C1", int.class).invoke(zv, v);
        sincronizarBotaoZoom(zv, v);
        zv.postDelayed(new Runnable() { public void run() { if (Caps.appMode == zoomAbrirModo && zoomAtual() == v) sincronizarBotaoZoom(zv, v); } }, 300L);
        zv.postDelayed(new Runnable() { public void run() { if (Caps.appMode == zoomAbrirModo && zoomAtual() == v) sincronizarBotaoZoom(zv, v); } }, 700L);
        log("zoom ao abrir: " + v);
      } catch (Throwable t) { log("zoom ao abrir " + t); }
    } });
  }

  /** fix217/219: quando zoomAntes ja deixou ZOOM_VALUE=v, C1(v) vira no-op e o botao 1x com Fusion Cam mantinha "23 mm".
   *  Forca o botao selecionado (ou o do grupo da focal v) a reescrever o rotulo com v. */
  private static void sincronizarBotaoZoom(android.view.View v, int zoom) {
    if (v == null) return;
    if ("com.sec.android.app.camera.layer.keyscreen.zoom.widget.ZoomLensTextButton".equals(v.getClass().getName())) {
      try {
        int btnZ = ((Integer) v.getClass().getMethod("getZoomValue").invoke(v)).intValue();
        boolean mesmoGrupo = fusaoAtiva() && grupoFusao(zoom) != null && grupoFusao(btnZ) == grupoFusao(zoom);
        if (v.isSelected() || mesmoGrupo) {
          Object q = dfield(v, "q");
          if (!(q instanceof Integer) || ((Integer) q).intValue() != zoom) v.getClass().getMethod("setText", int.class).invoke(v, zoom);
        }
      } catch (Throwable ignored) {}
      return;
    }
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) sincronizarBotaoZoom(g.getChildAt(i), zoom);
    }
  }

  /** Chamado em vc.j.Z(modo): FOOD (13) vira Foto (0) com a flag macro ligada. */
  public static int mode(int m) {
    // fix215: separa a distancia focal traseira de Foto e Video ao trocar de modo (debug.clone.focalsep=0 volta)
    if (prop("debug.clone.focalsep", 1f) != 0f && prop("debug.clone.zoomabrir", 1f) != 0f && "0".equals(Caps.cam)) {
      if (modoAnterior == 0 && !macro && m != 0 && m != 13) {
        int z = zoomAtual();
        if (z >= 600) ultimoZoomFoto = z;
      } else if (modoAnterior == 1 && m != 1) {
        int z = zoomAtual();
        if (z >= 600) ultimoZoomVideo = z;
      }
      if (m == 0 && !macro && modoAnterior >= 0 && modoAnterior != 0) {
        int z = ultimoZoomFoto > 0 ? ultimoZoomFoto : lerFocal(CHAVE_ZOOM_ABRIR);
        if (z > 0) {
          long now = android.os.SystemClock.uptimeMillis();
          zoomAbrirValor = z; zoomAbrirModo = 0; zoomAbrirFace = 0;
          zoomAbrirDesde = now + 700;
          zoomAbrirAte = now + 8000;
          log("focal foto ao voltar: " + z);
        }
      } else if (m == 1 && modoAnterior >= 0 && modoAnterior != 1) {
        int z = ultimoZoomVideo > 0 ? ultimoZoomVideo : lerFocal(CHAVE_ZOOM_ABRIR_VIDEO);
        if (z > 0) {
          long now = android.os.SystemClock.uptimeMillis();
          focalVideo = 0;
          zoomAbrirValor = z; zoomAbrirModo = 1; zoomAbrirFace = 0;
          zoomAbrirDesde = now + 700;
          zoomAbrirAte = now + 8000;
          log("focal video ao voltar: " + z);
        }
      }
    }
    modoAnterior = m;
    if (m != 18) Revela.limpar();
    if (m != 0) { longaSemRawAtiva = false; manualIso = 0; manualNs = 0; manualEv = null; manualFocus = -1; manualKelvin = 0; lenteEsquecer(); }
    focusEnhancerActive = false;
    if (m != 0) previewZoom(1.0f);
    if (m == 13) { if (!macro) Macro.entrou(); macro = true; log("macro: ligado (FOOD -> Foto)"); return 0; }
    if (macro) { log("macro: desligado (modo " + m + ")"); Macro.saiu(m); }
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
  public static void noteSensor(String id) { sensorAtual = id; noiteSegueLente(); }

  /* Noturno: o driver so empilha a saida RAW que esta na primeira vaga. A vaga e decidida quando a sessao abre,
   * entao rawPhysList poe nela a lente em uso e trocar de lente reabre a camera (conferido em 27/12: 0,6x e 3x com
   * 20 quadros e nenhuma recusa; 5x igual a camera oficial, que nesta cena tambem puxa ao verde).
   * debug.clone.noitevaga=0 desliga tudo; noitevaga5=0 tira so a 5x. */
  private static volatile int noiteVaga = 0, noiteTrocaPara = -1, noiteReabriuPara = -1;
  private static volatile long noiteReabriuEm, noiteDisparoEm, noiteJanela, noiteAdiadaEm;
  private static int noiteNaJanela;
  private static Runnable noiteTroca;
  private static int vagaPara(String s) {
    if (prop("debug.clone.noitevaga", 1f) == 0f) return 0;
    return "58".equals(s) ? 2 : "52".equals(s) ? 6 : "54".equals(s) && prop("debug.clone.noitevaga5", 1f) != 0f ? 7 : 0;
  }
  /** q8.o.x (requestCapture), foto ja aceita pelo app, de qualquer origem: o pedido pode levar mais de 1 s para chegar ao driver e a reabertura
   *  nesse intervalo perdia a foto. */
  public static void disparo() { noiteDisparoEm = android.os.SystemClock.elapsedRealtime(); }

  /** Obturador parado (nem capturando nem contando o timer); se nao der para saber, vale so o tempo desde o disparo. */
  private static boolean botaoParado(Object cam) {
    try {
      Object lmv = cam.getClass().getMethod("F").invoke(cam);
      Object ks = lmv.getClass().getMethod("getKeyScreenLayerManager").invoke(lmv);
      return "IDLE".equals(String.valueOf(ks.getClass().getMethod("getCenterButtonState").invoke(ks)));
    } catch (Throwable t) { log("noite: botao " + t); return true; }
  }
  private static synchronized void noiteSegueLente() {
    if (noiteTroca == null && (Caps.appMode != 18 || !"0".equals(Caps.cam))) return;
    final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
    int quer = Caps.appMode == 18 && "0".equals(Caps.cam) ? vagaPara(sensorAtual) : noiteVaga;
    if (quer == noiteVaga) { if (noiteTroca != null) { h.removeCallbacks(noiteTroca); noiteTroca = null; } return; }
    if (noiteTroca != null && noiteTrocaPara == quer) return;
    if (noiteTroca != null) h.removeCallbacks(noiteTroca);
    noiteTrocaPara = quer;
    noiteTroca = new Runnable() { private int semFoco; public void run() {
      int agora = vagaPara(sensorAtual);
      long t = android.os.SystemClock.elapsedRealtime();
      boolean precisa = Caps.appMode == 18 && "0".equals(Caps.cam) && agora != noiteVaga && lastCam instanceof android.app.Activity
          && !((android.app.Activity) lastCam).isDestroyed();
      // cortina, dialogo ou outro app por cima: espera o foco voltar (ate 2 min); sem foco nada e reaberto
      if (precisa && !((android.app.Activity) lastCam).hasWindowFocus()) {
        if (++semFoco < 240) { h.postDelayed(this, 500L); return; }
        precisa = false;
      }
      // nunca fecha a camera no meio de uma foto ou do timer: espera o obturador voltar ao normal
      if (precisa && (t - noiteDisparoEm < 4000L || !botaoParado(lastCam))) {
        if (t - noiteAdiadaEm > 5000L) { noiteAdiadaEm = t; log("noite raw: reabertura adiada, foto em andamento"); }
        h.postDelayed(this, 500L); return;
      }
      // no maximo 6 reaberturas em 30 s (driver alternando de sensor piscaria a previa): passado o limite, espera a janela
      if (precisa) {
        if (t - noiteJanela > 30000L) { noiteJanela = t; noiteNaJanela = 0; }
        if (noiteNaJanela >= 6) { h.postDelayed(this, noiteJanela + 30001L - t); return; }
      }
      synchronized (Fx.class) { noiteTroca = null; }
      if (!precisa) return;
      if (agora == noiteReabriuPara && t - noiteReabriuEm < 10000) return;   // sessao nao mudou: nao fica reabrindo
      noiteNaJanela++;
      noiteReabriuPara = agora; noiteReabriuEm = t;
      log("noite raw: lente " + sensorAtual + " pede a vaga " + agora + " (sessao com " + noiteVaga + "), reabrindo");
      // fechar e abrir de verdade: com a transicao suave, da segunda troca em diante o medidor do driver dizia "nao e noite" nas teles
      if (prop("debug.clone.noitesuave", 0f) == 0f || !smoothReopen(lastCam)) reopenLater(40);
    } };
    h.postDelayed(noiteTroca, 700L);
  }

  /** Noturno fora do sensor 1x: foto comum, porque o processamento noturno nao salva nada nesses sensores. */
  private static boolean noiteSimples() {
    boolean r = noiteForaDo1x();
    if (r) log("noite: sensor " + sensorAtual + " -> foto comum");
    return r;
  }

  /** Tempo que o botao do Noturno (qd.f) e o contador da captura (p8.e0.y) anunciam. Fora da 1x a foto e de um quadro so e termina em ~2 s,
   *  mas o HAL anuncia o plano de varios quadros dele. debug.clone.noitetempo=0 volta. */
  public static int duracaoNoite(int ms) {
    if (Caps.appMode == 18) log("noite: tempo " + ms + " ms, sensor " + sensorAtual);
    if (ms <= 0 || prop("debug.clone.noitetempo", 1f) == 0f || !noiteForaDo1x()) return ms;
    long longo = noiteExpNs();
    return Math.min(ms, longo > 0 ? (int) (longo / 1000000L) + 2000 : 2000);
  }

  private static volatile long zoomMudouEm;

  /** Troca de lente em andamento: o zoom ja pede um sensor e o driver ainda esta no outro. Empilhar assim derruba o processo
   *  de camera do driver (SIGSEGV visto em 3x -> 5x com o disparo 0,45 s depois). */
  private static boolean noiteTrocandoLente() {
    String s = sensorAtual;
    int z = zoomAtual();
    if (Caps.appMode != 18 || !"0".equals(Caps.cam) || s == null || z <= 0
        || android.os.SystemClock.elapsedRealtime() - zoomMudouEm > 2500L) return false;
    String quer = z < 1000 ? "58" : z < 3000 ? "56" : z < 5000 ? "52" : "54";
    return !quer.equals(s) && !("56".equals(quer) && "5".equals(s));
  }

  /** Sem log: CamCapability.v() tambem usa, para avisar o obturador no inicio da captura. */
  public static boolean noiteForaDo1x() {
    if (noiteExpNs() > 0) return true;   // teste de noturno longo: quadro unico em qualquer camera
    if (noiteTrocandoLente()) return true;
    String s = sensorAtual;
    // so empilha quando a saida RAW desta lente e a primeira da sessao (a 1x usa a ordem original, vaga 0)
    return Caps.appMode == 18 && "0".equals(Caps.cam) && s != null && prop("debug.clone.noitesimples", 1f) != 0f
        && (vagaPara(s) != noiteVaga || (vagaPara(s) == 0 && !"56".equals(s) && !"5".equals(s)));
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
      // so a frontal com a lua no Foto: na 0,6x traseira, sem o quadro unico, o driver de camera cai (SIGSEGV, 30/12)
      if (isNight && !isTetraSr && (Caps.appMode == 18 || Caps.appMode == 0 && !focusEnhancerActive && "1".equals(camBase())) && prop("debug.clone.noiteunico", 0f) == 0f) return;
      Object phys = c.getField("e").get(dsInfo);
      if (phys != null && !"56".equals(phys.toString())) {
        c.getField("a").setInt(dsInfo, 0);
        c.getField("b").setInt(dsInfo, 0);
        c.getField("c").setInt(dsInfo, 0);
        log("noite/macro: lente nao-1x (phys=" + phys + ", mode=0x" + Integer.toHexString(mode) + ") -> quadro unico");
      }
    } catch (Throwable ignored) {}
  }

  /** MakerBase.isPictureStreamSelected: ha um buffer RAW por sensor (nomes 5, 2, 6, 7), mas o app comparava com o
   *  sensor em uso (56, 58, 52, 54) e sempre caia no da 1x, o que derrubava o driver ao empilhar nas outras lentes.
   *  Teste: debug.clone.noiteraw=1. */
  public static String idRawNoite(String id, Object formato) {
    if (Caps.appMode != 18 || !"0".equals(Caps.cam) || !"RAW".equals(String.valueOf(formato)) || prop("debug.clone.noiteraw", 0f) == 0f) return id;
    String n = "58".equals(id) ? "2" : "52".equals(id) ? "6" : "54".equals(id) ? "7" : "56".equals(id) ? "5" : id;
    log("noite raw: sensor " + id + " -> buffer " + n);
    return n;
  }

  /** Noturno fora da 1x: a camera oficial marca cada saida RAW com o numero do sensor (58, 52, 54); na camera 0 a marca
   *  sai com o id fisico (2, 6, 7) e o driver recusa os quadros. Teste: debug.clone.noiteopcao=1 (com noitesimples=0 e noiteraw=1). */
  public static int noiteOpcaoRaw(int opcao) {
    if (Caps.appMode != 18 || !"0".equals(Caps.cam) || prop("debug.clone.noiteopcao", 0f) == 0f) return opcao;
    int id = opcao >>> 16;
    int n = id == 2 ? 58 : id == 6 ? 52 : id == 7 ? 54 : id == 5 ? 56 : id;
    if (n == id) return opcao;
    int nova = (n << 16) | (opcao & 0xffff);
    log("noite raw: opcao 0x" + Integer.toHexString(opcao) + " -> 0x" + Integer.toHexString(nova));
    return nova;
  }

  /** Teste (debug.clone.noitephys=1): no Noturno pede o disparo pelo id fisico da camera 0 (58->2, 52->6, 54->7, 56->5). */
  public static Integer noiteFisico(Integer id) {
    if (id == null || Caps.appMode != 18 || !"0".equals(Caps.cam) || prop("debug.clone.noitephys", 0f) == 0f) return id;
    int i = id.intValue(), n = i == 58 ? 2 : i == 52 ? 6 : i == 54 ? 7 : i == 56 ? 5 : i;
    if (n != i) log("noite: disparo pelo fisico " + i + " -> " + n);
    return Integer.valueOf(n);
  }

  /** Disparo silencioso: cala obturador, inicio e fim de video e os avisos da foto em movimento. Chave local ou debug.clone.mudo=1. */
  public static boolean mudo() {
    if (prop("debug.clone.mudo", 0f) != 0f) return true;
    try { return Pref.ligado(prefs(), "clone_mudo", false); } catch (Throwable t) { return false; }
  }

  /** Flash frontal: aumenta o circulo preto em volta da camera para a luz da tela nao vazar na lente.
   *  debug.clone.flashfuro = multiplicador (1 = como era). */
  public static void flashFuro(android.view.View dentro, android.view.View fora) {
    try {
      float e = prop("debug.clone.flashfuro", 1f);
      if (dentro != null) { dentro.setScaleX(e); dentro.setScaleY(e); }
      if (fora != null) { fora.setScaleX(e); fora.setScaleY(e); }
    } catch (Throwable t) { log("flashfuro: " + t); }
  }

  public static boolean nightSingle(Object dsInfo) {
    noiteDisparoEm = android.os.SystemClock.elapsedRealtime();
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
  public static final String CHAVE_NOITE_PERFIL = "clone_noite_perfil";
  public static final String CHAVE_MANTER_NOITE = "clone_manter_noite";
  public static final String CHAVE_MANTER_RAW = "clone_manter_raw";
  public static final String CHAVE_MANTER_MOVIMENTO = "clone_manter_movimento";
  /** Perfil do Noturno: 0=Padrao, 1=Noite clara, 2=Contrastado, 3=Natural.
   *  debug.clone.noitetom (1..3) sobrescreve para teste rapido; 0 = usa a preferencia salva. */
  static int noitePerfil() {
    float ov = prop("debug.clone.noitetom", 0f);
    if (ov >= 1f && ov <= 3f) return Math.round(ov);
    android.content.SharedPreferences p = prefs();
    if (p == null) return 0;
    try {
      Object v = p.getAll().get(CHAVE_NOITE_PERFIL);
      int n = v == null ? 0 : Integer.parseInt(String.valueOf(v));
      return (n >= 0 && n <= 3) ? n : 0;
    } catch (Throwable t) { return 0; }
  }
  /** Tabela unica de curva do Noturno (compartilhada entre Y final e previa Revela). null = Padrao. */
  static float[] noiteTomLut(int perfil) {
    float s, r, c;
    if (perfil == 1) { s = 0.45f; r = -0.20f; c = -0.20f; }      // Noite clara (fix254)
    else if (perfil == 2) { s = 0f; r = 0f; c = 0.15f; }         // Contrastado
    else if (perfil == 3) { s = 0.35f; r = -0.18f; c = -0.18f; } // Natural (fix254)
    else return null;                                             // Padrao
    float[] lut = new float[256];
    for (int i = 0; i < 256; i++) lut[i] = Tom.curva(i / 255f, s, r, c);
    return lut;
  }
  static byte[] noiteTomBytes(int perfil) {
    float[] f = noiteTomLut(perfil);
    if (f == null) return null;
    byte[] b = new byte[256];
    for (int i = 0; i < 256; i++) {
      int v = Math.round(f[i] * 255f);
      b[i] = (byte) (v < 0 ? 0 : (v > 255 ? 255 : v));
    }
    return b;
  }
  /** SecImageCodecNodeBase.processPictureYuv: so fotos tiradas no modo Noturno (shooting mode 31 no proprio quadro).
   *  debug.clone.noitenitidez = forca (padrao 0,3 desde a fix253; antes 1,2; 0 desliga; 1,6 ja deixa halo nas bordas). */
  public static void noiteNitidez(Object img) {
    PerfilCor.jpg(img);   // preto e branco, se ligado (a foto ainda em YUV)
    zoomReforco(img);     // desembacar e nitidez crescendo com o zoom
    float forca = prop("debug.clone.noitenitidez", 0.3f);
    int perfil = noitePerfil();
    if (img == null || (forca <= 0f && perfil == 0)) return;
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
      // 10 bits (HEIC com HDR): nitidez e curva sao de 8 bits e estragariam o quadro
      if (String.valueOf(info.getClass().getMethod("getFormat").invoke(info)).contains("P010")) { log("noite: nitidez pulada (P010)"); return; }
      long t = android.os.SystemClock.uptimeMillis();
      if (perfil != 0) {
        byte[] lut = noiteTomBytes(perfil);
        if (lut != null) {
          java.nio.ByteBuffer dup = bb.duplicate();
          for (int y = 0; y < h; y++) {
            int row = y * linha;
            for (int x = 0; x < w; x++) {
              int p = row + x;
              dup.put(p, lut[dup.get(p) & 0xFF]);
            }
          }
          log("noite: tom perfil=" + perfil + " em " + w + "x" + h + " (" + (android.os.SystemClock.uptimeMillis() - t) + " ms)");
        }
      }
      if (forca > 0f) {
        long tn = android.os.SystemClock.uptimeMillis();
        nitidezY(bb, w, h, linha, forca);
        log("noite: nitidez " + forca + " em " + w + "x" + h + " (" + (android.os.SystemClock.uptimeMillis() - tn) + " ms)");
      }
    } catch (Throwable t) { log("noite: nitidez " + t); }
    finally {
      if (bb != null) try { img.getClass().getMethod("returnByteBuffer", java.nio.ByteBuffer.class).invoke(img, bb); } catch (Throwable ignored) {}
    }
  }

  /** "Reforco no zoom" (br.clone.ZoomForte) + Aviso 55 Macro nitidez progressiva 2,5x-4x (fix225): foto traseira de 8 bits no modo Foto, sem RAW. */
  private static void zoomReforco(Object img) {
    java.nio.ByteBuffer bb = null;
    try {
      float zoom = manualZoom;
      if (img == null || Caps.appMode != 0 || frontal(Caps.cam) || isRawActive()) return;
      boolean macroNit = macro && zoom >= 2.0f && prop("debug.clone.macronitidez", 1f) != 0f;
      float mult = prop("debug.clone.zoomforte", 1f), t = ZoomForte.forca(zoom) * mult;
      boolean temZoom = t > 0f && Pref.ligado(prefs(), "clone_zoomforte", true);
      if (!temZoom && !macroNit) return;
      t = Math.min(t, 1.5f);
      Object info = img.getClass().getMethod("getImageInfo").invoke(img);
      String formato = String.valueOf(info.getClass().getMethod("getFormat").invoke(info));
      if (formato.contains("P010") || PerfilCor.ordem(formato) < 0) {          // so o arranjo de cor que se conhece
        log("zoom: reforco pulado, formato " + formato); return;
      }
      android.util.Size tam = (android.util.Size) info.getClass().getMethod("getSize").invoke(info);
      Object passo = info.getClass().getMethod("getStrideInfo").invoke(info);
      int w = tam.getWidth(), h = tam.getHeight(), linha = w, faixa = h;
      if (passo != null) {
        linha = (Integer) passo.getClass().getMethod("getRowStride").invoke(passo);
        faixa = (Integer) passo.getClass().getMethod("getHeightSlice").invoke(passo);
      }
      if (linha <= 0) linha = w;
      if (faixa < h) faixa = h;
      bb = (java.nio.ByteBuffer) img.getClass().getMethod("rentByteBuffer").invoke(img);
      long ini = android.os.SystemClock.uptimeMillis();
      if (macroNit) {
        // Aviso 55: nitidez progressiva suave de 2,5x a 4x (evitando halo), combinando leve contraste
        float p = Math.max(0f, Math.min(1f, (zoom - 2.2f) / 1.8f));
        float mMult = prop("debug.clone.macronitidez", 1f);
        float tomF = Math.min(0.45f, (0.12f + 0.25f * p) * mMult);
        float nitF = Math.min(1.15f, (0.35f + 0.60f * p) * mMult);
        if (tomF > 0f) ZoomForte.tom(bb, w, h, linha, faixa, tomF);
        nitidezY(bb, w, h, linha, nitF);
        log("macro: nitidez " + nitF + " tom=" + tomF + " (zoom " + zoom + ") em " + w + "x" + h + " (" + (android.os.SystemClock.uptimeMillis() - ini) + " ms)");
      } else {
        if (!ZoomForte.tom(bb, w, h, linha, faixa, t)) { log("zoom: reforco pulado " + w + "x" + h + " linha " + linha); return; }
        nitidezY(bb, w, h, linha, ZoomForte.nitidez(t));
        log("zoom: reforco " + t + " (zoom " + zoom + ") em " + w + "x" + h + " (" + (android.os.SystemClock.uptimeMillis() - ini) + " ms)");
      }
    } catch (Throwable t) { log("zoom: reforco " + t); }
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
  static void nitidezY(final java.nio.ByteBuffer bb, final int w, final int h, final int linha, float forca) throws InterruptedException {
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
    Runnable r = new Runnable() { public void run() {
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
    }};
    if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) r.run();
    else simulBlurH.post(r);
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
  public static void keepSt(Object st) {
    if (st != null && stRef.get() != st) stRef = new java.lang.ref.WeakReference<Object>(st);
    if (lastCam instanceof android.app.Activity && manterOwner.get() != lastCam) manterAoAbrir((android.app.Activity) lastCam);
  }
  private static void regLife() {
    if (lcReg) return;
    try {
      android.app.Application app = (android.app.Application) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
      app.registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() {
        private void k(android.app.Activity a) { if (a.getClass().getName().equals("com.sec.android.app.camera.Camera")) lastCam = a; }
        public void onActivityCreated(android.app.Activity a, android.os.Bundle b) {
          k(a);
          if (b == null && a.getClass().getName().equals("com.sec.android.app.camera.Camera")) manterAoAbrir(a);
        }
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
      if (was && !busy) { estabAvisou = false; estabLentaConfere(); }
      Gravando.estado(n);
      Simul3.estado(n);
      Recorte.estado(n);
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
      if (b != null && hi50 && Caps.appMode == 0) {
        CaptureRequest.Key<Integer> sm = (CaptureRequest.Key<Integer>) Class.forName("com.samsung.android.camera.core2.local.vendorkey.SemCaptureRequest").getField("j0").get(null);
        b.set(sm, Integer.valueOf(39));
        log("raw50: modo 39 na sessao");
        return;
      }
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
  private static java.lang.reflect.Method lerProp;
  static final PropCache.Leitor LEITOR = new PropCache.Leitor() {
    public String ler(String k) {
      try {
        if (lerProp == null) lerProp = Class.forName("android.os.SystemProperties").getMethod("get", String.class, String.class);
        return (String) lerProp.invoke(null, k, "");
      } catch (Throwable t) { return ""; }
    }
  };
  static float prop(String k, float d) {
    try {
      String s = PropCache.get(k, android.os.SystemClock.uptimeMillis(), LEITOR);
      return s.isEmpty() ? d : Float.parseFloat(s);
    } catch (Throwable t) { return d; }
  }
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

  /** Chamado em Caps.req (u8.p.c): no modo macro (FOOD=13) usa UW fisica (cam 2) com zoom 2x e foco manual perto. */
  public static Object macroReq(Object self, Object key, Object val) {
    boolean on = macro || Caps.appMode == 13 || prop("debug.clone.macro", 0f) != 0f;
    if (!on || !(key instanceof CaptureRequest.Key) || Boolean.TRUE.equals(busy.get())) return val;
    String n = ((CaptureRequest.Key<?>) key).getName();
    try {
      busy.set(Boolean.TRUE);
      probe();
      if (prop("debug.clone.macroaf", 0f) == 0f && manualFocus < 0) {   // foco escolhido na barra: nao mexer
        if (n.equals("android.control.afMode")) {
          float fd = Macro.foco(minFoco());
          put(self, CaptureRequest.LENS_FOCUS_DISTANCE, Float.valueOf(fd));
          return Integer.valueOf(0);
        }
        if (n.equals("android.lens.focusDistance")) {
          float fd = Macro.foco(minFoco());
          return Float.valueOf(fd);
        }
      }
      float mz = prop("debug.clone.macrozoom", 2.5f);
      if (n.equals("android.control.zoomRatio") && val instanceof Float && ((Float) val).floatValue() < mz - 0.05f) {
        log("macro: zoomRatio " + val + " -> " + mz + " (UW fisica)");
        return Float.valueOf(mz);
      }
      if (n.equals("samsung.android.scaler.zoomRatio")) {
        float cur = (val instanceof float[] && ((float[]) val).length > 0) ? ((float[]) val)[0]
            : (val instanceof Float ? ((Float) val).floatValue() : 1f);
        if (cur < mz - 0.05f) {
          log("macro: samsung zoom " + cur + " -> " + mz);
          return (val instanceof float[]) ? (Object) new float[] { mz } : (Object) Float.valueOf(mz);
        }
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
  /** gd/h.D (camera do Panorama, por qualquer caminho): a ultra aberta a parte (camera 2) ignora zoom e recorte; na Panoramica ela abre pela camera logica,
   *  que usa o sensor ultra abaixo de 1x e aceita 16 e 18 mm (fix335). debug.clone.panoultra=0 volta. */
  public static int panoLenteCamera(int lado, int tipo) {
    int t = lado != 1 && tipo == 1 && prop("debug.clone.panoultra", 1f) != 0f ? 2 : tipo;
    if (t != tipo) log("panorama: ultra pela camera logica");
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
      android.content.SharedPreferences p = prefs();
      if (p != null && orig > 0 && !vbrTabela.startsWith("APV")) {   // APV tem taxa propria do codificador
        int nivel = vbrNivel(p);
        Object st = stRef.get();
        if (st != null) nivel = vbrEfetivo(nivel, sget(st, fenum("HIGH_BITRATE_VIDEO")) == 1);
        int v = (int) vbrDoNivel(orig, nivel);
        log("vbr: nivel " + nivel + ", tabela " + vbrTabela + ", " + orig + " -> " + v);
        return v;
      }
    } catch (Throwable t) { log("vbr: erro " + t); }
    return orig;
  }

  /** "Taxa de bits do video" em Mais ajustes: 0 padrao, 1 baixa, 2 media, 4 alta, 5 maxima.
   *  Alta e a tabela "alta taxa" do proprio app (o ajuste dele ligado); maxima passa 1,5x dela. */
  static int vbrNivel(android.content.SharedPreferences p) {
    try { return Integer.parseInt(p.getString("clone_vbr_nivel", "0")); } catch (Throwable t) { return 0; }
  }
  static long vbrDoNivel(long tabela, int nivel) {
    double f = nivel == 1 ? 0.5 : nivel == 2 ? 0.75 : nivel == 5 ? 1.5 : 1.0;
    if (f == 1.0) return tabela;
    return Math.min(Math.max(200000000L, tabela), Math.round(tabela * f));
  }
  /** O ajuste "alta taxa" do app manda: ligado vale Alta/Maxima, desligado vale Padrao para essas duas. */
  static int vbrEfetivo(int nivel, boolean alta) {
    if (alta) return nivel == 5 ? 5 : 4;
    return nivel == 4 || nivel == 5 ? 0 : nivel;
  }

  /** Ajuste do app lido/gravado direto no objeto de ajustes (o provedor de ajustes nao entrega todos); null = sem a camera. */
  static Integer ajusteApp(String nome) {
    try { Object st = stRef.get(); return st == null ? null : Integer.valueOf(sget(st, fenum(nome))); }
    catch (Throwable t) { log("ajuste " + nome + ": " + t); return null; }
  }
  static void ajusteApp(String nome, int v) {
    try { Object st = stRef.get(); if (st != null) sset(st, fenum(nome), v); }
    catch (Throwable t) { log("ajuste " + nome + ": " + t); }
  }

  private static volatile String vbrTabela = "";
  /** d9/s, logo antes da taxa: qual tabela (d9.h) o app escolheu para esta gravacao. */
  public static void vbrVariante(Object info) {
    try {
      Object h = dfield(info, "b");
      vbrTabela = h instanceof Enum ? ((Enum) h).name() : "";
      android.content.SharedPreferences p = prefs();
      if (p != null && vbrTabela.length() > 0 && !"HIGH_BITRATE".equals(vbrTabela) && !vbrTabela.startsWith("APV"))
        p.edit().putString("clone_vbr_tabela", vbrTabela).apply();   // os Mbps de Mais ajustes usam a mesma
    } catch (Throwable t) { vbrTabela = ""; log("vbr: tabela " + t); }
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
  private static final String[] RATIOS = { "RATIO_16x9", "RATIO_4x3", "RATIO_1x1", "RATIO_21x9", "RATIO_19DOT5x9" };   // a ultima (Full) so aparece se for a atual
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
    boolean pe = Histo.emPe();
    if (n.equals("RATIO_16x9")) return pe ? "9:16" : "16:9";
    if (n.equals("RATIO_4x3")) return pe ? "3:4" : "4:3";
    if (n.equals("RATIO_1x1")) return "1:1";
    if (n.equals("RATIO_19DOT5x9")) return "Full";
    if (n.equals("RATIO_21x9")) return pe ? "9:21" : "21:9";
    return n.replace("RATIO_", "").replace("DOT", ".").replace('x', ':');
  }
  /** Chamado em ha/h0.n() no lugar do adaptador da linha PAL: devolve o adaptador da linha Proporcao (ou o original). */
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static Object ratioRow(Object h0, Object pal) {
    corLinha(h0);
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
          if (r.equals("RATIO_19DOT5x9") && !r.equals(cr) && prop("debug.clone.full", 0f) == 0f) continue;   // pedido do Ique, 26/12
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

  /** Gravacao dupla do modo Video: 0 desligada, 1 janela pequena, 2 e 3 tela dividida. */
  static int duplaVideo(android.app.Activity a) {
    if (Caps.appMode != 1) return 0;
    try {
      return sget(a.getClass().getField("j").get(a), fenum("DUAL_RECORDING_IN_VIDEO_MODE"));
    } catch (Throwable t) { return 0; }
  }

  /** {linhas de grade ligadas (0/1), tipo: 0 grade e nivel, 1 so grade, 2 so nivel} dos ajustes da Samsung; null antes deles. */
  static int[] gradeLer() {
    Object st = stRef.get();
    if (st == null) return null;
    try {
      Object linha = fenum("GUIDE_LINE"), tipo = fenum("GUIDE_LINE_TYPE");
      if (preso(st, linha) || preso(st, tipo)) return null;   // o modo trava a grade: nao ler nem gravar
      return new int[] { sget(st, linha), sget(st, tipo) };
    } catch (Throwable t) { log("guias: ler " + t); return null; }
  }
  private static boolean preso(Object st, Object f) throws Exception {
    return ((Integer) st.getClass().getMethod("x", Class.forName("l9.f0")).invoke(st, f)).intValue() != Integer.MIN_VALUE;
  }

  static void gradePor(int ligada, int tipo) {
    Object st = stRef.get();
    int[] tem = gradeLer();
    if (st == null || tem == null) return;
    try {
      if (ligada != 0 && tem[1] != tipo) sset(st, fenum("GUIDE_LINE_TYPE"), tipo);
      if (tem[0] != ligada) sset(st, fenum("GUIDE_LINE"), ligada);
    } catch (Throwable t) { log("guias: gravar " + t); }
  }

  /** vc/j.b: sem o Camera Assistant a camera apagava os ajustes personalizaveis e voltava tudo ao padrao. Eles agora
   *  tambem sao feitos em "Mais ajustes", entao ficam como estao. debug.clone.semassist=0 volta a regra antiga. */
  public static boolean assistente(android.content.Context c, String pacote) {
    if (prop("debug.clone.semassist", 1f) != 0f) return true;
    try { c.getPackageManager().getPackageInfo(pacote, 0); return true; }
    catch (Throwable t) { return false; }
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
    { "pro", "SHOOTING_MODE_PRO" },
    { "lenta", "SHOOTING_MODE_SLOW_MOTION" },
    { "single", "SHOOTING_MODE_SINGLE_TAKE", "SHOOTING_MODE_SINGLE_TAKE_VIDEO" },   // quebrado neste app (26/12)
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
  public static final String CHAVE_SO_AF = "clone_toque_so_af";
  /** Video: o toque acerta so o foco, a exposicao fica como estava (o mesmo caminho do "toque AF/AE" do Video Pro).
   *  Opcao em "Mais ajustes"; debug.clone.afae=0 desliga. */
  public static boolean tapSoAf() {
    if (Caps.appMode != 1 || prop("debug.clone.afae", 1f) == 0f) return false;
    return Pref.ligado(prefs(), CHAVE_SO_AF, false);
  }

  private static volatile Boolean cap3d;
  /** A "Captura 3D" do Video (estereo da Samsung) quebra a camera neste pacote: a opcao some do app.
   *  debug.clone.cap3d=1 devolve. */
  public static boolean flag3d(Enum<?> f, boolean v) {
    if (!v || f == null) return v;
    String n = f.name();
    if (!"SUPPORT_STEREO_CAPTURE".equals(n) && !"SUPPORT_STEREO_CAPTURE_UHD_30".equals(n)
        && !"SUPPORT_CAMERA_ASSISTANT_STEREO_CAPTURE".equals(n)) return v;
    if (cap3d == null) cap3d = prop("debug.clone.cap3d", 0f) == 1f;
    return cap3d;
  }

  private static Runnable reexibir;
  /** A barra de cima reaproveita views, e depois de gravar uma delas ficava invisivel (o icone de gravacao dupla
   *  sumia e sobrava um buraco). Um pouco depois de a barra ser montada, nos modos sem a barra de baixo, todo item
   *  dela volta a aparecer. */
  private static void itensVisiveis(final android.view.View decor) {
    if (decor == null) return;
    if (reexibir != null) decor.removeCallbacks(reexibir);
    reexibir = new Runnable() {
      private int vezes;
      public void run() {
        if (!semBarraBaixo()) return;
        android.view.View lista = byId(decor, "quick_setting_indicator_list");
        if (lista instanceof android.view.ViewGroup) {
          android.view.ViewGroup g = (android.view.ViewGroup) lista;
          for (int k = 0; k < g.getChildCount(); k++) {
            android.view.View c = g.getChildAt(k);
            if (c.getVisibility() == android.view.View.INVISIBLE) {
              if (prop("debug.clone.barraestavel", 1f) != 0f) { c.animate().cancel(); c.setAlpha(1f); }
              c.setVisibility(android.view.View.VISIBLE);
            }
          }
          if (prop("debug.clone.barraestavel", 1f) != 0f) { StringBuilder sb = new StringBuilder(); barraItem(g, sb, false); if (sb.length() > 0) log("barra: " + sb); }
        }
        if (++vezes < 3) decor.postDelayed(this, 1000L);
      }
    };
    decor.postDelayed(reexibir, 600L);
  }

  private static java.lang.ref.WeakReference<android.view.View> flashEm;
  /** Flash frontal da Foto: a tela acende branca ate a borda do furo da camera e a luz vaza na lente. Poe um circulo
   *  preto (pixels apagados) em volta do furo. debug.clone.flashcirculo = diametro em vezes o do furo (padrao 3; 0 desliga). */
  private static void flashCirculo(final android.view.View decor) {
    if (decor == null || (flashEm != null && flashEm.get() == decor)) return;
    flashEm = new java.lang.ref.WeakReference<android.view.View>(decor);
    decor.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      private android.view.View icone, bola;
      private boolean aceso;
      public boolean onPreDraw() {
        try {
          if (icone == null) icone = byId(decor, "screen_flash_icon");
          if (icone == null || !(icone.getParent() instanceof android.view.ViewGroup)) return true;
          android.view.ViewGroup tela = (android.view.ViewGroup) icone.getParent();
          if (!tela.isShown()) { aceso = false; return true; }
          float vezes = prop("debug.clone.flashcirculo", 3f);
          android.view.DisplayCutout corte = decor.getRootWindowInsets() == null ? null : decor.getRootWindowInsets().getDisplayCutout();
          if (vezes <= 0f || corte == null) { if (bola != null) bola.setVisibility(android.view.View.GONE); return true; }
          android.graphics.RectF furo = new android.graphics.RectF();
          android.graphics.Path forma = android.os.Build.VERSION.SDK_INT >= 31 ? corte.getCutoutPath() : null;
          if (forma != null) forma.computeBounds(furo, true);
          else if (!corte.getBoundingRects().isEmpty()) furo.set(corte.getBoundingRects().get(0));
          if (furo.isEmpty()) return true;
          // o recorte declarado vai da borda ate passar do furo: o lado menor e o diametro
          int d = Math.round(vezes * Math.min(furo.width(), furo.height()));
          if (bola == null) {
            bola = new android.view.View(tela.getContext());
            android.graphics.drawable.GradientDrawable preto = new android.graphics.drawable.GradientDrawable();
            preto.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            preto.setColor(0xff000000);
            bola.setBackground(preto);
          }
          if (bola.getParent() != tela) tela.addView(bola, new android.view.ViewGroup.LayoutParams(d, d));
          bola.setVisibility(android.view.View.VISIBLE);
          // o app desenha numa camada girada: leva o centro do furo (coordenadas da tela) para as coordenadas dela
          android.graphics.Matrix ida = new android.graphics.Matrix(), volta = new android.graphics.Matrix();
          tela.transformMatrixToGlobal(ida);
          if (!ida.invert(volta)) return true;
          float[] centro = {furo.centerX(), furo.centerY()};
          volta.mapPoints(centro);
          float x = centro[0] - d / 2f, y = centro[1] - d / 2f;
          if (bola.getX() != x) bola.setX(x);
          if (bola.getY() != y) bola.setY(y);
          if (!aceso) { aceso = true; log("flash: furo " + furo.toShortString() + ", circulo " + d + " em " + Math.round(centro[0]) + "," + Math.round(centro[1]) + " de " + tela.getWidth() + "x" + tela.getHeight()); }
        } catch (Throwable t) { log("flash: " + t); }
        return true;
      }
    });
  }
  private static java.lang.ref.WeakReference<android.view.View> semBotaoEm;
  /** O app reexibe o botao de quatro pontos (com animacao) ao fechar um submenu: antes de cada desenho, nos modos sem
   *  a barra de baixo, ele fica invisivel; nos outros modos volta. Instalado uma vez por janela. */
  private static void semBotaoRapido(final android.view.View decor) {
    if (decor == null || semBotaoEm != null && semBotaoEm.get() == decor) return;
    semBotaoEm = new java.lang.ref.WeakReference<android.view.View>(decor);
    // o botao e o circulo de fundo dele sao views separadas
    final String[] nomes = { "quick_setting_entry_button", "quick_setting_list_background" };
    decor.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      private final android.view.View[] v = new android.view.View[nomes.length];
      private final boolean[] escondido = new boolean[nomes.length];
      private long procurado;
      public boolean onPreDraw() {
        boolean sem = semBarraBaixo();
        for (int k = 0; k < nomes.length; k++) {
          if (v[k] == null || !v[k].isAttachedToWindow()) {
            long t = android.os.SystemClock.uptimeMillis();
            if (t - procurado < 500) continue;
            if (k == nomes.length - 1) procurado = t;
            v[k] = byId(decor, nomes[k]);
            if (v[k] == null) continue;
          }
          if (sem) {
            if (v[k].getVisibility() == android.view.View.VISIBLE) {
              v[k].setVisibility(android.view.View.INVISIBLE);
              escondido[k] = true;
            }
          } else if (escondido[k]) {
            escondido[k] = false;
            if (v[k].getVisibility() == android.view.View.INVISIBLE) v[k].setVisibility(android.view.View.VISIBLE);
          }
        }
        return true;
      }
    });
  }

  /** Modos sem a barra de baixo, com os controles na de cima: Foto e Simultanea; Video, Video Pro, Timelapse,
   *  Noturno e Panoramica (estes saem com debug.clone.semrodape=0). debug.clone.hideqsbtn=0 desliga tudo. */
  static boolean semBarraBaixo() {
    if (prop("debug.clone.hideqsbtn", 1f) == 0f) return false;
    int m = Caps.appMode;
    return m == 0 || m == 42 || (m == 1 || m == 36 || m == 12 || m == 18 || m == 5) && prop("debug.clone.semrodape", 1f) != 0f;
  }
  public static void qsPres(Object p) {
    qsPres = new java.lang.ref.WeakReference<Object>(p);
    try {
      java.lang.reflect.Field fc = p.getClass().getDeclaredField("c");
      fc.setAccessible(true);
      Object cam = fc.get(p);
      if (cam instanceof android.app.Activity && prop("debug.clone.hideqsbtn", 1f) != 0f) {
        final android.app.Activity a = (android.app.Activity) cam;
        final int vis = semBarraBaixo() ? android.view.View.GONE : android.view.View.VISIBLE;
        Runnable r = new Runnable() { public void run() {
          simulSetVisById(a.getWindow().getDecorView(), "quick_setting_list_area", vis);
          semBotaoRapido(a.getWindow().getDecorView());
          itensVisiveis(a.getWindow().getDecorView());
          flashCirculo(a.getWindow().getDecorView());
          FormatoBotao.seguir(a);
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

  static boolean picoPossivel() {
    int m = Caps.appMode;
    return (m == 0 || m == 1 || m == 3 || m == 36) && prop("debug.clone.pico", 1f) != 0f;
  }

  /** Pico de foco desenhado pelo app (br.clone.Monitor): a camera recebe o pedido da Samsung e nao desenha nada.
   *  Vale no foco manual (Foto, Video, Pro, Video Pro), com o seletor de foco aberto ou "sempre ligado". {cor, limiar}. */
  static int[] pico(android.view.View raiz) {
    try {
      Object st = stRef.get();
      if (st == null || !picoPossivel()) return null;
      if ((Caps.appMode == 0 || Caps.appMode == 1) ? manualFocus < 0 : sget(st, fenum("FOCUS_TYPE")) != 1) return null;
      if (sget(st, fenum("FOCUS_PEAKING_ALWAYS_ON")) == 0) {
        android.view.View s = byId(raiz, "focus_slider");
        if (s == null || !s.isShown()) return null;
      }
      int limiar = (int) prop("debug.clone.picolim", 0f);
      if (limiar <= 0) limiar = MonitorCalc.picoLimiar(sget(st, fenum("FOCUS_PEAKING_INTENSITY")));
      return new int[]{ MonitorCalc.picoCor(sget(st, fenum("FOCUS_PEAKING_COLOR"))), limiar };
    } catch (Throwable t) { return null; }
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
    try { android.content.SharedPreferences p = prefs(); if (p != null) p.edit().putString("clone_mp_visto", "raw").apply(); }  // foi o RAW, nao a pessoa
    catch (Throwable ignored) { }
    new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() { public void run() {
      qsUpdate("MOTION_PHOTO_SELECT_MENU", 0, false);
    } });
  }
  /** Foto em movimento: um toque liga/desliga, sem abrir o menu de tres (pedido do Ique, 26/12). O recurso da
   *  Samsung nao muda: trocar o botao pelo de dois estados (SUPPORT_..._AUTO_TRIM_MODE) deixava a foto sair sem o
   *  video. debug.clone.movauto=1 devolve o menu (desligado, automatico, ligado). */
  private static boolean movimentoToque(Object cam, Object item) throws Exception {
    if (prop("debug.clone.movauto", 0f) != 0f || !item.getClass().getField("h").getBoolean(item)) return false;
    Object st = cam.getClass().getField("j").get(cam), f = fenum("MOTION_PHOTO");
    int nv = sget(st, f) == 0 ? 1 : 0;
    log("foto em movimento: toque -> " + nv);
    // Gravar so o ajuste muda o icone mas nao liga o gravador do video: vai o comando do proprio app (o da voz).
    Class<?> j0 = Class.forName("l9.j0");
    Object id = j0.getMethod("valueOf", String.class).invoke(null, nv == 1 ? "MOTION_PHOTO_ON" : "MOTION_PHOTO_OFF");
    Object motor = cam.getClass().getField("l").get(cam);
    Object cmd = Class.forName("d8.q").getMethod("a", Class.forName("d9.j"), Object.class, j0).invoke(null, motor, null, id);
    cmd.getClass().getMethod("a").invoke(cmd);
    // O gravador da previa (br.clone.Motion) so era ligado na hora do disparo: a primeira foto depois de religar
    // saia sem o video. Ligado aqui, ele junta o trecho antes do clique.
    Class.forName("br.clone.Motion").getMethod("enable", boolean.class).invoke(null, nv == 1);
    movimentoEscolha(nv == 1);
    return true;
  }
  /** A escolha da pessoa: ligada por padrao ate ela desligar. */
  private static void movimentoEscolha(boolean quer) {
    android.content.SharedPreferences p = prefs();
    if (p != null) p.edit().putString("clone_mp_quer", quer ? "1" : "0").putString("clone_mp_visto", quer ? "1" : "0").apply();
  }
  private static boolean movimentoTentou;
  /**
   * Foto em movimento ligada por padrao no Foto sem RAW (pedido de 26/12). Ligar o RAW desliga (o app faz); ao voltar
   * sem RAW, religa. Se a pessoa desligar por qualquer caminho, fica desligada. debug.clone.mppadrao=0 desliga a regra.
   */
  static void movimentoPadrao(Object cam) {
    try {
      if (Caps.appMode != 0 || prop("debug.clone.mppadrao", 1f) == 0f) return;
      Object st = cam.getClass().getField("j").get(cam), f = fenum("MOTION_PHOTO");
      android.content.SharedPreferences p = prefs();
      if (st == null || p == null || preso(st, f)) return;                          // o modo trava: nao mexer
      String visto = p.getAll().get("clone_mp_visto") == null ? null : String.valueOf(p.getAll().get("clone_mp_visto"));
      if (isRawActive()) {                                                          // o app desliga sozinho: nao e escolha
        movimentoTentou = false;
        if (!"raw".equals(visto)) p.edit().putString("clone_mp_visto", "raw").apply();
        return;
      }
      if (sget(st, f) != 0) {
        if (!"1".equals(visto)) movimentoEscolha(true);
        return;
      }
      if ("1".equals(visto)) { movimentoEscolha(false); return; }                   // estava ligada e a pessoa desligou
      if ("0".equals(String.valueOf(p.getAll().get("clone_mp_quer"))) || movimentoTentou) return;
      movimentoTentou = true;
      log("foto em movimento: ligada por padrao");
      Class<?> j0 = Class.forName("l9.j0");
      Object id = j0.getMethod("valueOf", String.class).invoke(null, "MOTION_PHOTO_ON");
      Object motor = cam.getClass().getField("l").get(cam);
      Object cmd = Class.forName("d8.q").getMethod("a", Class.forName("d9.j"), Object.class, j0).invoke(null, motor, null, id);
      cmd.getClass().getMethod("a").invoke(cmd);
      Class.forName("br.clone.Motion").getMethod("enable", boolean.class).invoke(null, true);
    } catch (Throwable t) { log("foto em movimento: padrao " + t); }
  }
  /** p8/p.d e manualApply: o pedido do pico de foco da Samsung (transientAction=2) nao desenha nada neste aparelho
   *  (o pico e o do Monitor) e, mandado logo que a previa abre com foco manual salvo, derrubava o motor da camera
   *  (PREVIEWING -> SHUTDOWN, previa parada). debug.clone.picosec=1 devolve. */
  public static boolean picoSamsung() { return prop("debug.clone.picosec", 0f) != 0f; }
  /** x8/a (aplicar ajuste e reiniciar a previa): logo depois de abrir, a superficie do histograma da previa ainda
   *  nao esta configurada; o app desligava o motor da camera por isso (PREVIEWING -> SHUTDOWN) e nada mais tinha
   *  efeito. O ajuste fica guardado e entra no proximo reinicio. debug.clone.surfok=0 volta ao desligamento. */
  public static boolean superficieNaoPronta(Throwable t) {
    if (prop("debug.clone.surfok", 1f) == 0f) return false;
    for (Throwable c = t; c != null; c = c.getCause()) {
      String m = c.getMessage();
      if (m != null && m.contains("unconfigured Input/Output Surface")) { log("previa: superficie ainda nao pronta, ajuste adiado"); return true; }
    }
    return false;
  }
  private static volatile int tlModo = 12;      // id do modo Timelapse (confirmado no aparelho; a barra dele atualiza)
  /** LOG tambem no Timelapse (pedido do Ique, 25/12). debug.clone.logtl=0 tira. */
  private static boolean logTimelapse() { return tlModo >= 0 && Caps.appMode == tlModo && prop("debug.clone.logtl", 1f) != 0f; }
  /** sc/p1: o item do Assistant nas Configuracoes abre a tela da propria camera. false = segue para o Assistant. */
  public static boolean menuUnico(android.content.Context c) {
    if (prop("debug.clone.menuunico", 1f) == 0f) return false;
    try { c.startActivity(new android.content.Intent().setClassName(c.getPackageName(), "br.clone.Ajustes")); return true; }
    catch (Throwable t) { log("ajustes: " + t); return false; }
  }
  public static boolean simulLogOn() {
    try {
      Object st = stRef.get();
      return (prop("debug.clone.simul", 1f) != 0f && Caps.appMode == 42 || logTimelapse())
          && st != null && sget(st, fenum("LOG_VIDEO_INDICATOR")) == 1;
    } catch (Throwable t) { return false; }
  }
  private static final String[] SIMUL_VIDEO_ADD = { "BACK_TORCH_MENU", "CLONE_STAB_FMENU", "EXPOSURE_VALUE_MENU", "LOG_VIDEO_INDICATOR_MENU", "HLG_INDICATOR_MENU" };
  /** Olho do Bixby Vision no MAIS vira atalho das Configuracoes, e a engrenagem de cima sai (pedido do Ique).
   *  debug.clone.olhoajustes=0 volta ao Bixby (o desenho continua o da engrenagem). */
  private static boolean olhoLigado() { return prop("debug.clone.olhoajustes", 1f) != 0f; }

  /** ha/x.onClick, antes de abrir o Bixby. true = ja abriu as Configuracoes. */
  public static boolean olhoAjustes(android.view.View v) {
    if (!olhoLigado()) return false;
    try {
      android.content.Context c = v.getContext();
      while (c instanceof android.content.ContextWrapper && !(c instanceof android.app.Activity)) c = ((android.content.ContextWrapper) c).getBaseContext();
      c.getClass().getMethod("x0").invoke(c);   // Camera.x0() = abrir as Configuracoes
      log("olho: configuracoes");
      return true;
    } catch (Throwable t) { log("olho " + t); return false; }
  }

  /** ha/c.start: o botao do MAIS so aparecia com o Bixby Vision instalado. Como agora ele abre as Configuracoes,
   *  aparece sempre (menos na tela bloqueada, na Pasta Segura e em aparelho gerenciado, onde a engrenagem de cima fica). */
  public static void olhoMostrar(Object menuMais) {
    if (!olhoLigado()) return;
    try {
      java.lang.reflect.Field f = menuMais.getClass().getDeclaredField("s");
      f.setAccessible(true);
      f.setBoolean(menuMais, true);
    } catch (Throwable t) { log("olho mostrar " + t); }
  }

  /** Tela bloqueada ou pedido de foto de outro app: ali nao ha o botao do MAIS, entao a engrenagem fica. */
  private static boolean semMais() {
    try {
      Object p = qsPres == null ? null : qsPres.get();
      if (p == null) return false;
      java.lang.reflect.Field fc = p.getClass().getDeclaredField("c");
      fc.setAccessible(true);
      Object cam = fc.get(p);
      if (!(cam instanceof android.app.Activity)) return false;
      android.app.Activity a = (android.app.Activity) cam;
      String ac = a.getIntent() == null ? null : a.getIntent().getAction();
      if (ac != null && ac.contains("CAPTURE")) return true;
      // as mesmas condicoes em que ha/c esconde o botao do MAIS: Knox, Pasta Segura, aparelho gerenciado
      Class<?> o1 = Class.forName("te.o1");
      if (Boolean.TRUE.equals(o1.getMethod("O").invoke(null)) || Boolean.TRUE.equals(o1.getMethod("F").invoke(null))) return true;
      Object st = a.getClass().getField("j").get(a);
      if (Boolean.TRUE.equals(st.getClass().getMethod("H").invoke(st))) return true;
      android.app.KeyguardManager k = (android.app.KeyguardManager) a.getSystemService(android.content.Context.KEYGUARD_SERVICE);
      return k != null && k.isKeyguardLocked();
    } catch (Throwable t) { return false; }
  }

  private static boolean semEngrenagem() { return olhoLigado() && !semMais() && !BarraTopo.querEngrenagem(); }

  public static boolean qsIsMain(boolean orig, Object j0) {
    if (orig && semBarraBaixo() && !BarraTopo.querEngrenagem() && "LAUNCH_SETTING_ACTIVITY".equals(String.valueOf(j0))) return false;
    return orig;
  }
  private static boolean isRawSet() {
    try {
      java.lang.reflect.Method m = Caps.class.getDeclaredMethod("rawSet");
      m.setAccessible(true);
      return Boolean.TRUE.equals(m.invoke(null));
    } catch (Throwable ignored) { return true; }
  }
  // ---- TOM (roda de cor do Pro / Video Pro) nos modos Foto e Video (debug.clone.fototom=0 / videotom=0 volta) ----
  static boolean tomVideo() { return tomModoVideo(Caps.appMode); }
  static boolean tomFoto() { return tomModoFoto(Caps.appMode); }
  // Video (1) e Timelapse (12, debug.clone.tomtl=0 tira); Foto (0) e Macro (0 com "macro", debug.clone.tommacro=0 tira)
  private static boolean tomModoVideo(int m) { return (m == 1 || (m == 12 && prop("debug.clone.tomtl", 1f) != 0f)) && prop("debug.clone.videotom", 1f) != 0f; }
  private static boolean tomModoFoto(int m) { return m == 0 && (!macro || prop("debug.clone.tommacro", 1f) != 0f) && prop("debug.clone.fototom", 1f) != 0f; }
  /** vc/j.p: no Foto (0), trata como Pro (3) para retornar o indice de tabela de cor de foto (0 traseira / 2 frontal). */
  public static int modoTomFoto(int m) { return tomModoFoto(m) ? 3 : m; }
  /** vc/n0 e vc/j.p: Video (1) e Foto (0) entram na leitura do MANUAL_COLOR_TUNE (vc/j.t separa foto/video por isRecordingMode). */
  public static int modoTom(int m) {
    return tomModoVideo(m) || tomModoFoto(m) ? 36 : m;
  }
  /** p8/e0.p0, hd/d.J1 e U1: no Macro com TOM a sessao Comida nao grava o filtro dela por cima da cor. */
  public static boolean macroComTom() {
    try {
      return macro && tomFoto();
    } catch (Throwable t) { return false; }
  }
  /** x8/r: antes de ligar o motor de filtros, no Video ou Foto com cor escolhida ele precisa do tipo 4 (roda de cor). */
  public static void tomMotor(Object k) {
    try {
      Object st = stRef.get();
      if ((!tomVideo() && !tomFoto()) || st == null || (!macro && sget(st, fenum("MANUAL_COLOR_TUNE")) == 0)) return;
      java.lang.reflect.Field f = k.getClass().getField("m");
      int m = f.getInt(k);
      // o Macro entra pela sessao Comida (motor 5, com o efeito dela neutro): la o motor de cor fica sempre montado, para mudar ao vivo
      if (m == 0 || (macro && m == 5)) f.setInt(k, 4);
    } catch (Throwable t) { log("tom motor: " + t); }
  }

  // ± e WB ja estao na barra de ajustes do Foto; em cima eles piscavam e deixavam buraco (pedido do dono, 27/12)
  private static boolean evWbEmCima() { return Caps.appMode == 0 && prop("debug.clone.evwbcima", 0f) != 0f; }

  public static boolean qsForceShow(Object j0) {
    if (j0 == null) return false;
    String n = String.valueOf(j0);
    if (semBarraBaixo() && "LAUNCH_SETTING_ACTIVITY".equals(n)) return true;
    // o que so existia na barra de baixo sobe: captura dupla no Video (fix217: oculta por padrao, debug.clone.videodupla=1 volta), duracao no Timelapse
    if (Caps.appMode == 1 && semBarraBaixo() && "DUAL_RECORDING_IN_VIDEO_MODE_MENU".equals(n) && prop("debug.clone.videodupla", 0f) != 0f) return true;
    if (Caps.appMode == 12 && semBarraBaixo() && n.endsWith("_HYPERLAPSE_DURATION_MENU")) return true;
    if (Caps.appMode == 36 && semBarraBaixo() && n.endsWith("_VIDEO_MANUAL_COLOR_TUNE_MENU")) return true;   // roda de cor do Video Pro
    if (Caps.appMode == 1 && "PRO_AUDIO_INPUT_MENU".equals(n) && prop("debug.clone.audiomenu", 1f) != 0f) return true;
    if (tomVideo() && n.endsWith("_VIDEO_MANUAL_COLOR_TUNE_MENU")) return true;
    if (tomFoto() && n.endsWith("_PHOTO_MANUAL_COLOR_TUNE_MENU")) return true;
    if (evWbEmCima() && "BACK_PHOTO_WHITE_BALANCE_MENU".equals(n)) return true;
    if (prop("debug.clone.simul", 1f) == 0f || Caps.appMode != 42) return false;
    for (String s : SIMUL_VIDEO_ADD) if (s.equals(n)) return true;
    return false;
  }
  /** vc/r.d: a Samsung pode apagar "alvo" por causa de "quem"? true = nao apagar. O LOG apaga a gravacao dupla do Video;
   *  debug.clone.logdupla=1 deixa as duas ligadas (teste: nao se sabe se o aparelho grava). */
  public static boolean semDim(Object alvo, Object quem) {
    if (allowInSimul(alvo)) return true;
    // Noturno e Panoramica: o app apagava a lanterna; o icone da barra e o mesmo dos modos de video (aviso 48 / fix218)
    if ((Caps.appMode == 18 || Caps.appMode == 5) && "BACK_TORCH".equals(String.valueOf(alvo)) && prop("debug.clone.iconesbarra", 1f) != 0f) return true;
    // fix217: TOM na traseira do Video (nao apagar por HDR/resolucao; so LOG continua desligando). debug.clone.videotomdim=0 volta.
    if (tomVideo() && String.valueOf(alvo).endsWith("_NORMAL_VIDEO_MANUAL_COLOR_TUNE")
        && !"LOG_VIDEO_INDICATOR".equals(String.valueOf(quem)) && prop("debug.clone.videotomdim", 1f) != 0f) return true;
    // fix219: TOM no Foto (nao apagar por resolucao/outros dimmers do modo normal). debug.clone.fototom=0 volta.
    if (tomFoto() && String.valueOf(alvo).endsWith("_NORMAL_PHOTO_MANUAL_COLOR_TUNE")) return true;
    // teste: LOG sem derrubar Superestavel/Trava de horizonte. Desligado ate o HAL ser conferido (debug.clone.logsuper=1)
    if ("LOG_VIDEO_INDICATOR".equals(String.valueOf(quem)) && "SUPER_VIDEO_STABILIZATION".equals(String.valueOf(alvo))
        && prop("debug.clone.logsuper", 0f) != 0f) return true;
    return "LOG_VIDEO_INDICATOR".equals(String.valueOf(quem)) && "DUAL_RECORDING_IN_VIDEO_MODE".equals(String.valueOf(alvo))
        && prop("debug.clone.logdupla", 0f) != 0f;
  }
  public static boolean allowInSimul(Object f0) {
    // no Timelapse o modo desliga o LOG (MODE_CUSTOM_SETTING em vc/r.d): la quem liga a sessao e o nosso simulLogOn
    if (f0 != null && logTimelapse() && String.valueOf(f0).equals("LOG_VIDEO_INDICATOR")) return true;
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
      if (Caps.appMode == 0 && !altaRes()) for (String h : FOTO_SEM_TAMANHO) hide.add(h);
      if (prop("debug.clone.photoratio", 1f) != 0f && Caps.appMode != 0) hide.add("BACK_CAMERA_PICTURE_RATIO_MENU");
      if (Caps.appMode == 0 && prop("debug.clone.autoraw", 1f) == 0f) {   // RAW no Foto automatico
        hide.add("PICTURE_FORMAT_INDICATOR_MENU");
        hide.add("PICTURE_FORMAT_INDICATOR");
      }
      if (semEngrenagem() && l.size() > 1) hide.add("LAUNCH_SETTING_ACTIVITY");
      if ((Caps.appMode == 0 || Caps.appMode == 1) && !evWbEmCima()) { hide.add("EXPOSURE_VALUE_MENU"); if (Caps.appMode == 0) hide.add("BACK_PHOTO_WHITE_BALANCE_MENU"); }
      if (Caps.appMode == 1 && prop("debug.clone.videodupla", 0f) == 0f) { hide.add("DUAL_RECORDING_IN_VIDEO_MODE_MENU"); hide.add("INDICATOR_DUAL_RECORDING_IN_VIDEO_MODE"); }
      if ((Caps.appMode == 1 || Caps.appMode == 12 || Caps.appMode == 36 || Caps.appMode == 42) && prop("debug.clone.formato", 1f) != 0f && prop("debug.clone.lutformato", 1f) != 0f) hide.add("PREVIEW_LUT_MENU");
      if (Caps.appMode == 12) { try { tlMenuPainel(prop("debug.clone.tlformato", 1f) != 0f && prop("debug.clone.formato", 1f) != 0f); } catch (Throwable t) { log("tl painel: " + t); } }
      boolean simul = prop("debug.clone.simul", 1f) != 0f && Caps.appMode == 42;
      if (simul) for (String h : SIMUL_BAR) hide.add(h);
      if (macro) { hide.add("FOOD_COLOR_TUNE_MENU"); hide.add("FOOD_BLUR_EFFECT_MENU"); }
      StringBuilder all = new StringBuilder(), cut = new StringBuilder();
      java.util.ArrayList<Object> out = new java.util.ArrayList<Object>(l.size());
      for (Object o : l) {
        String n = String.valueOf(o);
        all.append(n).append(' ');
        if (hide.contains(n)) { cut.append(n).append(' '); continue; }
        out.add(o);
      }
      if (simul) simulVideoControls(out);
      lanternaSemAuto(out);
      umSoHdrLog(out);
      if (Caps.appMode == 0 && all.indexOf("_FLASH_MENU") >= 0) fotoFerramentas(out);
      if (Caps.appMode == 0 && all.indexOf("FRONT_FLASH_MENU") >= 0) {
        try {
          Class j0 = Class.forName("l9.j0");
          if (evWbEmCima() && all.indexOf("BACK_PHOTO_WHITE_BALANCE_MENU") < 0) out.add(Enum.valueOf(j0, "BACK_PHOTO_WHITE_BALANCE_MENU"));
          // a frontal tambem faz RAW: mesmo botao da traseira, no mesmo canto (debug.clone.rawfrente=0 desliga)
          if (all.indexOf("PICTURE_FORMAT_INDICATOR_MENU") < 0 && prop("debug.clone.autoraw", 1f) != 0f
              && prop("debug.clone.rawfrente", 1f) != 0f) out.add(Enum.valueOf(j0, "PICTURE_FORMAT_INDICATOR_MENU"));
        } catch (Throwable ignored) {}
      }
      if ((Caps.appMode == 0 || Caps.appMode == 3) && all.indexOf("_FLASH_MENU") >= 0) aebNaBarra(out);
      // Foto: a roda de cor (TOM) do Pro tambem na barra de cima (fix219, debug.clone.fototom=0 tira)
      if (tomFoto() && (all.indexOf("_FLASH_MENU") >= 0 || (macro && all.indexOf("FOOD_COLOR_TUNE_MENU") >= 0)) && all.indexOf("MANUAL_COLOR_TUNE_MENU") < 0) {
        try {
          out.add(Enum.valueOf((Class) Class.forName("l9.j0"), (frontalAgora() ? "FRONT" : "BACK") + "_PHOTO_MANUAL_COLOR_TUNE_MENU"));
        } catch (Throwable t) { log("tom foto: " + t); }
      }
      // Video: a roda de cor (TOM) do Video Pro tambem na barra de cima, antes do microfone (debug.clone.videotom=0 tira)
      if (tomVideo() && (all.indexOf("RESOLUTION_MENU") >= 0 || all.indexOf("HYPERLAPSE_DURATION_MENU") >= 0) && all.indexOf("MANUAL_COLOR_TUNE_MENU") < 0) {
        try {
          out.add(Enum.valueOf((Class) Class.forName("l9.j0"), (frontalAgora() ? "FRONT" : "BACK") + "_VIDEO_MANUAL_COLOR_TUNE_MENU"));
        } catch (Throwable t) { log("tom video: " + t); }
      }
      // Video: o menu de microfone do Video Pro tambem na barra de cima (debug.clone.audiomenu=0 esconde)
      if (Caps.appMode == 1 && all.indexOf("RESOLUTION_MENU") >= 0 && all.indexOf("PRO_AUDIO_INPUT_MENU") < 0
          && prop("debug.clone.audiomenu", 1f) != 0f) {
        try { out.add(Enum.valueOf((Class) Class.forName("l9.j0"), "PRO_AUDIO_INPUT_MENU")); } catch (Throwable ignored) {}
      }
      // nos modos de video, so na lista completa (a que tem a resolucao): nada de engrenagem nas listas de gravando
      if (semBarraBaixo() && !semEngrenagem() && all.indexOf("LAUNCH_SETTING_ACTIVITY") < 0 && all.indexOf("MENU") >= 0
          && (Caps.appMode == 0 || Caps.appMode == 42 || all.indexOf("RESOLUTION_MENU") >= 0
              || all.indexOf("HYPERLAPSE_DURATION_MENU") >= 0)) {
        try {
          Class j0 = Class.forName("l9.j0");
          out.add(0, Enum.valueOf(j0, "LAUNCH_SETTING_ACTIVITY"));
        } catch (Throwable ignored) {}
      }
      // o que a pessoa escondeu pelo lapis do topo sai ANTES de contar as vagas, e de novo para os nossos
      // a engrenagem so entra na lista completa, nunca nas de gravando
      boolean cheia = all.indexOf("MENU") >= 0 && (Caps.appMode == 0 || Caps.appMode == 42 || all.indexOf("RESOLUTION_MENU") >= 0
          || all.indexOf("HYPERLAPSE_DURATION_MENU") >= 0);
      BarraTopo.filtrar(out, cheia, recBusy || Gravando.ativa());
      iconesDaBarra(out, all.toString());   // depois de tudo que ainda entra na barra (roda de cor, microfone, engrenagem)
      BarraTopo.filtrar(out, cheia, recBusy || Gravando.ativa());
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
  // ---------- brilho maximo, grades e controles Pro na barra de cima ----------
  private static final java.util.Set<String> semVaga = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
  /** O icone esta na barra de cima neste modo? (o botao flutuante dele sai) */
  static boolean naBarra(String nome) {
    int m = Caps.appMode;
    return (m == 0 || m == 1 || m == 36 || comIcones.contains(m)) && prop("debug.clone.iconesbarra", 1f) != 0f && !semVaga.contains(m + nome);
  }
  private static String barraVista = "";
  private static final java.util.Set<Integer> comIcones = java.util.Collections.synchronizedSet(new java.util.HashSet<Integer>());
  static void icone(String nome, boolean ligado) { qsUpdate(nome, ligado ? 1 : 0, ligado); }
  static boolean barraProVisivel() {
    android.content.SharedPreferences p = prefs();
    return Pref.ligado(p, "clone_barra_pro", true);   // o app as vezes devolve a chave como texto
  }
  private static void iconesDaBarra(java.util.ArrayList<Object> out, String todos) {
    try {
      if (prop("debug.clone.iconesbarra", 1f) == 0f) return;
      int m = Caps.appMode;
      // qualquer modo com barra (avisos 44 a 46): Foto, Video, Noturno, Simultanea, Timelapse, Panoramica, Macro
      if (todos.indexOf("_FLASH_MENU") < 0 && todos.indexOf("RESOLUTION_MENU") < 0 && todos.indexOf("_TIMER_MENU") < 0
          && todos.indexOf("EXPOSURE_VALUE_MENU") < 0 && todos.indexOf("_RATIO_MENU") < 0) return;
      // Noturno e Panoramica: a lanterna e o mesmo icone dos modos de video (aviso 48 / fix218)
      if ((m == 18 || m == 5) && "0".equals(camBase()) && !out.toString().contains("BACK_TORCH_MENU"))
        out.add(0, Enum.valueOf((Class) Class.forName("l9.j0"), "BACK_TORCH_MENU"));
      Class j0 = Class.forName("l9.j0");
      java.util.ArrayList<Object> novos = new java.util.ArrayList<Object>();
      novos.add(Enum.valueOf(j0, "CLONE_BRILHO_MENU"));
      if ((m != 5 || prop("debug.clone.panograde", 0f) != 0f) && prop("debug.clone.grade", 1f) != 0f) novos.add(Enum.valueOf(j0, "CLONE_GRADE_MENU"));
      if ((m == 0 || m == 1) && manualCam() && prop("debug.clone.probar", 1f) != 0f) novos.add(Enum.valueOf(j0, "CLONE_BARRAPRO_MENU"));
      int usados = 0;
      for (Object o : out) if (!"EMPTY".equals(String.valueOf(o)) && !String.valueOf(o).contains("DIVIDER")) usados++;
      int vagas = Math.max(0, 11 - usados);   // 11 x 127 px = a largura da tela
      for (Object o : novos) semVaga.remove(m + String.valueOf(o));
      while (novos.size() > vagas) semVaga.add(m + String.valueOf(novos.remove(novos.size() - 1)));
      String sig = m + ": " + usados + " + " + novos;
      if (!sig.equals(barraVista)) log("icones na barra " + (barraVista = sig));
      int tirar = novos.size();
      for (int i = out.size() - 1; i >= 0 && tirar > 0; i--) if ("EMPTY".equals(String.valueOf(out.get(i)))) { out.remove(i); tirar--; }
      int pos = out.size();
      for (int i = 0; i < out.size(); i++) if (String.valueOf(out.get(i)).startsWith("PICTURE_FORMAT_INDICATOR")) { pos = i; break; }
      out.addAll(pos, novos);
      if (comIcones.add(m) && lastCam instanceof android.app.Activity) {   // se o botao flutuante ja saiu na tela, tira
        final android.app.Activity a = (android.app.Activity) lastCam;
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
          Brilho.conferir(a);
          Guias.conferir(a);
        } }, 400L);
      }
    } catch (Throwable t) { log("icones na barra: " + t); }
  }
  /** Ligado/desligado dos icones nossos a cada vez que a barra e remontada (o app nao os calcula). */
  private static void estadoDosIcones(java.util.List res) {
    try {
      for (Object o : res) {
        if (o instanceof Enum) continue;
        String n = qsItemName(o);
        boolean on;
        if ("CLONE_BRILHO_MENU".equals(n)) on = Brilho.ligado();
        else if ("CLONE_GRADE_MENU".equals(n)) on = Guias.temGrade();
        else if ("CLONE_BARRAPRO_MENU".equals(n)) on = barraProVisivel();
        else continue;
        o.getClass().getField("g").setBoolean(o, on);
        o.getClass().getField("e").setInt(o, on ? 1 : 0);
      }
    } catch (Throwable t) { log("icones: estado " + t); }
  }
  /** Mostra ou esconde a barra ISO/velocidade/EV/foco/WB. Ao esconder, o que estava no manual volta ao automatico. */
  private static void mostrarBarraPro(boolean ver) {   // chamado pelo toque em iconeToque
    android.view.View bar = proView == null ? null : proView.get();
    if (bar == null) return;
    if (!ver) {
      android.view.View raiz = bar.getRootView();
      try {
        if (manualIso != 0) autoItem(1, raiz);
        if (manualNs != 0) autoItem(2, raiz);
        if (manualEv != null) autoItem(3, raiz);
        if (manualFocus >= 0) autoItem(4, raiz);
        if (manualKelvin != 0) autoItem(5, raiz);
      } catch (Throwable t) { log("barra pro: auto " + t); }
    }
    bar.setVisibility(ver ? android.view.View.VISIBLE : android.view.View.GONE);
  }

  /** Toque num icone nosso. Sempre consome: estes comandos nao tem submenu, e devolver false derruba o app (d8.r.e). */
  private static boolean iconeToque(android.app.Activity cam, String nm) {
    try {
      if (nm.equals("CLONE_BRILHO_MENU")) icone(nm, Brilho.alternar(cam));
      else if (nm.equals("CLONE_GRADE_MENU")) Guias.abrir(cam);
      else {
        boolean ver = !barraProVisivel();
        Pref.grava(prefs(), "clone_barra_pro", ver, true);
        mostrarBarraPro(ver);
        icone(nm, ver);
        log("barra pro: " + (ver ? "visivel" : "escondida"));
      }
    } catch (Throwable t) { log("icone " + nm + ": " + t); }
    return true;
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
      if (!simul && (l.toString().contains("HLG_INDICATOR_MENU") || l.toString().contains("CLONE_SDR_MENU") || l.toString().contains("LOG_VIDEO_INDICATOR_MENU")) && !l.toString().contains("DUAL_RECORDING_V2")) qsVideoItems = new java.util.ArrayList<Object>(l);
      java.util.HashSet<String> hide = new java.util.HashSet<String>();
      for (String[] g : QS_HIDE) if (!Ocultos.on(g[0])) for (int i = 1; i < g.length; i++) hide.add(g[i]);
      for (String h : RATIO_BAR) hide.add(h);
      if (Caps.appMode == 0 && !altaRes()) for (String h : FOTO_SEM_TAMANHO) hide.add(h);
      if (prop("debug.clone.photoratio", 1f) != 0f && Caps.appMode != 0) hide.add("BACK_CAMERA_PICTURE_RATIO_MENU");
      if (Caps.appMode == 0 && prop("debug.clone.autoraw", 1f) == 0f) {   // RAW no Foto automatico
        hide.add("PICTURE_FORMAT_INDICATOR_MENU");
        hide.add("PICTURE_FORMAT_INDICATOR");
      }
      if (semEngrenagem() && l.size() > 1) hide.add("LAUNCH_SETTING_ACTIVITY");
      if ((Caps.appMode == 0 || Caps.appMode == 1) && !evWbEmCima()) { hide.add("EXPOSURE_VALUE_MENU"); if (Caps.appMode == 0) hide.add("BACK_PHOTO_WHITE_BALANCE_MENU"); }
      if (Caps.appMode == 1 && prop("debug.clone.videodupla", 0f) == 0f) { hide.add("DUAL_RECORDING_IN_VIDEO_MODE_MENU"); hide.add("INDICATOR_DUAL_RECORDING_IN_VIDEO_MODE"); }
      if ((Caps.appMode == 1 || Caps.appMode == 12 || Caps.appMode == 36 || Caps.appMode == 42) && prop("debug.clone.formato", 1f) != 0f && prop("debug.clone.lutformato", 1f) != 0f) hide.add("PREVIEW_LUT_MENU");
      if (Caps.appMode == 12) { try { tlMenuPainel(prop("debug.clone.tlformato", 1f) != 0f && prop("debug.clone.formato", 1f) != 0f); } catch (Throwable t) { log("tl painel: " + t); } }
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
          if (logUnico != null && (n.equals("CLONE_SDR_MENU") || n.equals("HLG_INDICATOR_MENU") || n.equals("LOG_VIDEO_INDICATOR_MENU"))) continue;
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
      { estadoDosIcones(res); return res; }
    } catch (Throwable t) { log("ocultos: erro lista " + t); return l; }
  }
  private static final java.util.HashSet<String> modeSeen = new java.util.HashSet<String>();
  /** e5/f.c1(nome): atributos do modo; modo oculto = os de ModoOculto (desligado; o Pro continua registrado). */
  public static java.util.Map modeAttr(String name) {
    if ("SHOOTING_MODE_EXPERT_RAW".equals(name) && aebMais()) return null;   // a vaga do Expert RAW em MAIS vira o AEB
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

  /** fix270: Video com obturador mais lento que o quadro: a digital fica de fora (a otica continua). */
  private static boolean estabLenta() {
    return slowShutterAtivo() && manualCam() && manualNs > quadroNs() && prop("debug.clone.slowsemestab", 1f) != 0f;
  }
  private static volatile boolean estabLentaAtiva;   // a ultima sessao montada saiu sem a digital por causa do obturador
  /** x8/r (PrepareVideoMakerRequest), logo depois de te/c0.x: a fila da digital descartava os ultimos ~20 quadros no
   *  obturador lento. So aqui, para nao mexer no ajuste salvo nem nos bloqueios da tela (vc/u, vc/v usam c0.x). */
  public static boolean vdisSessao(boolean suporta) {
    try {
      Object st = stRef.get();
      boolean fora = estabLenta() && st != null && sget(st, fenum("VIDEO_STABILISATION")) != 0;
      if (fora != estabLentaAtiva) log("estab: sessao montada " + (fora ? "sem a digital (obturador lento)" : "com a regra normal"));
      estabLentaAtiva = fora;
      return suporta && !fora;
    } catch (Throwable t) { log("estab: erro sessao " + t); return suporta; }
  }
  private static final Runnable estabLentaRun = new Runnable() {
    public void run() {
      try {
        if (recBusy) return;   // nunca reabre gravando; recState confere de novo ao parar
        Object st = stRef.get();
        boolean quer = estabLenta() && st != null && sget(st, fenum("VIDEO_STABILISATION")) != 0;
        if (quer == estabLentaAtiva) return;
        log("estab: obturador lento -> digital " + (quer ? "fora" : "de volta"));
        if (lastCam instanceof android.app.Activity && !smoothReopen(lastCam)) reopenLater(60);
      } catch (Throwable t) { log("estab: erro lento " + t); }
    }
  };
  private static volatile boolean estabAvisou;
  /** Gravando com a digital ja na sessao (nao da para reabrir): o obturador lento espera a gravacao parar, senao a fila
   *  da digital come o fim do video. O tempo fica no do quadro e a diferenca vai no ISO. */
  private static boolean estabSegura() {
    try {
      if (!recBusy || estabLentaAtiva || !estabLenta()) return false;
      Object st = stRef.get();
      if (st == null || sget(st, fenum("VIDEO_STABILISATION")) == 0) return false;
      if (!estabAvisou && lastCam instanceof android.app.Activity) {
        estabAvisou = true;
        log("estab: obturador lento adiado, gravando com a digital");
        final android.app.Activity a = (android.app.Activity) lastCam;
        simulBlurH.post(new Runnable() { public void run() {
          android.widget.Toast.makeText(a, "Obturador lento vale depois de parar a gravação (estabilização digital ligada)", android.widget.Toast.LENGTH_LONG).show();
        } });
      }
      return true;
    } catch (Throwable t) { log("estab: erro segura " + t); return false; }
  }
  private static void estabLentaConfere() {
    simulBlurH.removeCallbacks(estabLentaRun);
    if (Caps.appMode != 1) return;   // fora do Video nao ha o que reabrir
    simulBlurH.postDelayed(estabLentaRun, 450L);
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
  public static int zoomMinimo(int min) { return Macro.minimo(min < 1000 && videoSoPrincipal() ? 1000 : min); }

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
    zoomAbrirPendente = true;
    keepSt(st); regLife();
    heicLigarUmaVez(st);
    hideApply(st);
    try {
      Object fStd = fenum("VIDEO_STABILISATION"), fSup = fenum("SUPER_VIDEO_STABILIZATION");
      int oStd = sget(st, fStd), oSup = sget(st, fSup);
      boolean manter = false;
      try { manter = sget(st, fenum("KEEP_SUPER_STEADY")) != 0; } catch (Throwable t) { log("estab: manter " + t); }
      int[] abre = EstabAbre.abre(oStd, oSup, manter);
      log("estab: abertura std=" + oStd + " sup=" + oSup + " manter=" + manter + " -> " + abre[0] + "," + abre[1]);
      if (oSup != abre[1]) sset(st, fSup, abre[1]);
      if (oStd != abre[0]) sset(st, fStd, abre[0]);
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
      estabLentaConfere();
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
      estabLentaConfere();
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
  /** Pausa e retoma a camera (UltraViva, sessao recusada). false = nao havia camera para reabrir. */
  static boolean reabrir() {
    if (!(lastCam instanceof android.app.Activity)) return false;
    reopenLater(300);
    return true;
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
  public static boolean zoom15(Object lensList, int valor) {
    try {
      Object e = dfield(lensList, "e");
      Object zv = dfield(e, "a");
      zv.getClass().getMethod("C1", int.class).invoke(zv, valor == 1500 && !frente() ? 1530 : valor);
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
  /** Toca o botao de resolucao da barra (e o caminho que reconfigura a sessao; gravar o ajuste nao basta). */
  private static boolean botaoResolucao() {
    android.app.Activity a = atividade();
    return a != null && tocarResolucao(a.getWindow().getDecorView());
  }
  /** Toque de verdade (performClick nao aciona o botao da Samsung). */
  private static void tocar(final android.view.View v) {
    final long t = android.os.SystemClock.uptimeMillis();
    final float x = v.getWidth() / 2f, y = v.getHeight() / 2f;
    android.view.MotionEvent d = android.view.MotionEvent.obtain(t, t, android.view.MotionEvent.ACTION_DOWN, x, y, 0);
    log("tele50: toque " + v.getWidth() + "x" + v.getHeight() + " aceito=" + v.dispatchTouchEvent(d));
    d.recycle();
    v.postDelayed(new Runnable() { public void run() {
      android.view.MotionEvent u = android.view.MotionEvent.obtain(t, android.os.SystemClock.uptimeMillis(), android.view.MotionEvent.ACTION_UP, x, y, 0);
      v.dispatchTouchEvent(u);
      u.recycle();
    }}, 60);
  }
  private static boolean tocarResolucao(android.view.View v) {
    CharSequence d = v.getContentDescription();
    if (d != null && v.isClickable() && v.isShown() && (d.toString().startsWith("Resolu"))) { tocar(v); return true; }
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) if (tocarResolucao(g.getChildAt(i))) return true;
    }
    return false;
  }
  /** 50M: a tele de 3x so preenche parte do quadro; ali o app usa 12M e volta ao sair. debug.clone.tele50=0 desliga. */
  private static android.os.Handler tele50H;
  private static final Object TELE50 = new Object();
  private static int tele50Toques;
  /** Chamado quando o zoom ou a resolucao mudam, e quando a sessao de 50 MP sobe. Espera tudo parar antes de agir. */
  private static void tele50() {
    if (tele50H == null) tele50H = new android.os.Handler(android.os.Looper.getMainLooper());
    tele50H.removeCallbacksAndMessages(TELE50);
    tele50H.postAtTime(new Runnable() { public void run() {
      try {
        Object st = stRef.get();
        android.app.Activity a = atividade();
        if (st == null || a == null || Caps.appMode != 0 || prop("debug.clone.tele50", 1f) == 0f || !a.hasWindowFocus()) return;
        if (!botaoParado(a)) { tele50(); return; }   // disparando ou contando o timer: tenta de novo
        Object key = fenum("BACK_CAMERA_RESOLUTION");
        int atual = sget(st, key), zoom = sget(st, fenum("ZOOM_VALUE"));
        android.content.SharedPreferences guarda = a.getSharedPreferences("clone_tele50", 0);   // nas do app o valor vira texto
        int volta = guarda.getInt("volta", -1);   // guardado: fechar o app em 3x nao prende em 12M
        int acao = Tele50.acao(zoom, resGrande(atual), volta >= 0, frontal(Caps.cam));
        if (acao == Tele50.VOLTAR && resGrande(atual)) { guarda.edit().remove("volta").apply(); tele50Toques = 0; log("tele50: em 50M"); return; }
        if (acao == Tele50.NADA) { tele50Toques = 0; return; }
        if (tele50Toques >= 4) { log("tele50: o botao nao trocou"); return; }
        if (!botaoResolucao()) return;
        tele50Toques++;
        if (acao == Tele50.BAIXAR) guarda.edit().putInt("volta", atual).apply();
        log("tele50: toque " + tele50Toques + " no zoom " + zoom);
        tele50();   // confere se trocou; a Samsung ignora toques logo depois de mexer no zoom
      } catch (Throwable t) { StackTraceElement[] p = t.getStackTrace(); log("tele50: " + t + (p.length > 1 ? " em " + p[0] + " <- " + p[1] : "")); }
    }}, TELE50, android.os.SystemClock.uptimeMillis() + 900);
  }

  /** Bloqueia resolucao de video >=100 fps (traseira) enquanto Super estavel / Trava de horizonte estiverem ligados. */
  public static boolean blockRes(Object st, int v, Object f) {
    try {
      if (!(f instanceof Enum)) return false;
      String n = ((Enum) f).name();
      keepSt(st);
      if (n.equals("ZOOM_VALUE")) zoomMudouEm = android.os.SystemClock.elapsedRealtime();
      if (n.equals("ZOOM_VALUE") || n.equals("BACK_CAMERA_RESOLUTION")) tele50();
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
  /** d8.q.a: as opcoes de microfone do Video Pro nao tem comando no app (o painel proprio daquele modo e que as
   *  trata), e no Video o toque caia no "abrir submenu" e fechava o app. Aqui grava a escolha; quem chamou fecha
   *  o menu como em qualquer item. */
  public static boolean micEscolher(Object j0) {
    String n = String.valueOf(j0);
    if (!n.startsWith("PRO_AUDIO_INPUT_TYPE_")) return false;
    try {
      Object st = stRef.get();
      Class<?> ids = Class.forName("l9.j0");
      int v = (Integer) Class.forName("d8.r").getMethod("d", ids).invoke(null, j0);
      boolean fio = n.endsWith("WIRED"), bt = n.contains("BLUETOOTH");
      if ((fio || bt) && !temMicrofone(bt)) {
        toastMain(bt ? "Nenhum microfone Bluetooth conectado" : "Nenhum microfone com fio conectado");
        return true;
      }
      if (st != null && v >= 0) sset(st, fenum("AUDIO_INPUT_TYPE"), v);
      log("mic: " + n + " = " + v + (st == null ? " (sem estado)" : ""));
    } catch (Throwable t) { log("mic: erro " + t); }
    return true;
  }
  private static boolean temMicrofone(boolean bt) {
    try {
      android.content.Context c = (android.content.Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
      android.media.AudioManager am = (android.media.AudioManager) c.getSystemService(android.content.Context.AUDIO_SERVICE);
      for (android.media.AudioDeviceInfo d : am.getDevices(android.media.AudioManager.GET_DEVICES_INPUTS)) {
        int t = d.getType();
        if (bt ? (t == 7 || t == 26) : (t == 3 || t == 11 || t == 22)) return true;
      }
    } catch (Throwable t) { return true; }
    return false;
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
  /** 50 e 200 MP no Foto (pedido do Ique, 31/12): sem RAW. debug.clone.altares=0 volta ao 12 MP fixo. */
  /** 50M pelo RAW: a sessao atual tem RAW10 8160x6120 no Foto (CamDeviceImpl.m0). */
  static volatile boolean hi50;
  /** CamDeviceImpl.m0: cada saida de foto. RAW10 8160x6120 no Foto leva a tag 0x140002 (50 MP reais). */
  public static int hi50Stream(int opt, android.util.Size sz, int fmt, Object tipo) {
    try {
      boolean full = sz != null && sz.getWidth() == 8160 && sz.getHeight() == 6120;
      if ("FIRST_RAW".equals(String.valueOf(tipo))) {   // as outras saidas RAW (4080x3060...) nao decidem
        hi50 = full && Caps.appMode == 0 && "0".equals(Caps.cam) && !isRawActive() && prop("debug.clone.raw50", 1f) != 0f;
        log("raw50: saida RAW " + sz + (hi50 ? " com tag 0x140002" : " normal"));
        if (hi50) { tele50(); return 0x140002; }   // reabriu em 3x com 50M: corrige antes da primeira foto
      } else if ("FIRST_COMP".equals(String.valueOf(tipo)) && !full) hi50 = false;
    } catch (Throwable t) { log("raw50: erro " + t); }
    return opt;
  }
  /** CamDeviceImpl.A0, depois de Raw.plan: 50M com varios quadros. debug.clone.raw50q=N (1 a 6) repete o pedido N-1 vezes so
   *  com a saida RAW; o Fusao50 funde os N no Quad.pass. */
  private static volatile boolean rajada50;
  /** O disparo em curso e a rajada do 50M: um aviso de obturador so (o segundo dava "Erro na camera"). */
  public static boolean raw50Rajada() { return rajada50; }
  /** Prazo da Samsung entre o obturador e a foto: 7 s nao cobrem a fusao. */
  public static long raw50Prazo() { return rajada50 ? 90000L : 7000L; }
  private static int termico() {
    try {
      Object app = Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
      Object pm = ((android.content.Context) app).getSystemService("power");
      return (Integer) pm.getClass().getMethod("getCurrentThermalStatus").invoke(pm);
    } catch (Throwable t) { return 0; }
  }
  @SuppressWarnings({"unchecked", "rawtypes"})
  public static void raw50Quadros(java.util.List list) {
    rajada50 = false;
    try {
      int n = (int) prop("debug.clone.raw50q", 4f);
      zoomFotoV = Caps.zoomReq;   // o recorte e o do disparo, mesmo que o zoom mude durante a fusao
      if (!hi50 || Caps.appMode != 0 || list == null || list.size() != 1 || fotoLonga()) return;
      java.io.File cache = ((android.content.Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null)).getCacheDir();
      Fusao50.espera(1, cache);
      int quente = termico();
      if (quente >= 2 && n > 1) log("raw50q: aparelho quente (" + quente + "), um quadro so");
      n = Fusao50.quadros(n, quente);
      n = Fusao50.quadrosNaLente(n, Caps.zoomReq);
      if (n < 2) return;
      Object o = list.get(0);
      Class<?> c = o.getClass();
      java.util.EnumSet tipos = (java.util.EnumSet) c.getField("c").get(o);
      Object bruto = null;
      for (Object t : tipos) if ("FIRST_RAW".equals(String.valueOf(t))) bruto = t;
      if (bruto == null) return;
      java.lang.reflect.Constructor<?> k = c.getConstructor(java.util.Map.class, boolean.class, java.util.EnumSet.class, boolean.class, boolean.class);
      for (int i = 1; i < n; i++)
        list.add(k.newInstance(c.getField("a").get(o), c.getField("b").get(o), java.util.EnumSet.of((Enum) bruto), false, false));   // sem miniatura nem profundidade
      log("raw50q: " + list.size() + " pedidos");
      Fusao50.espera(list.size(), cache);
      rajada50 = true;
    } catch (Throwable t) { log("raw50q: " + t); }
  }
  private static volatile float zoomFotoV;
  /** Zoom com que a foto de 50 MP foi disparada (Quad.smali recorta por ele). */
  public static float zoomFoto() { return hi50 && zoomFotoV > 0 ? zoomFotoV : Caps.zoomReq; }
  public static boolean big50() {
    if (hi50 && Caps.appMode == 0) return true;
    try { java.lang.reflect.Field f = Caps.class.getDeclaredField("big"); f.setAccessible(true); return f.getBoolean(null); } catch (Throwable t) { return false; }
  }
  public static boolean dng50() { return Caps.rawOn() || (hi50 && Caps.appMode == 0); }
  /** Dev.match: quanto do ganho automatico vale. No 50M o padrao de 0,45 deixava a foto escura (luz 86 contra 137 da de 12M). */
  public static float ganho50(float f) { return hi50 && Caps.appMode == 0 ? prop("debug.clone.raw50ganho", 2.4f) : f; }
  /** Dev.match: redutor de ruido e nitidez da revelacao no 50M (o padrao 1,4/0,7, pensado para 12M, borrava o RAW). */
  public static void filtro50(Object dev) {
    if (!hi50 || Caps.appMode != 0 || dev == null) return;
    try {
      java.lang.reflect.Field n = dev.getClass().getField("denoise"), a = dev.getClass().getField("sharp");
      n.setFloat(dev, prop("debug.clone.raw50nr", 0.4f));
      a.setFloat(dev, prop("debug.clone.raw50nit", 0.9f));
      log("raw50: ruido " + n.getFloat(dev) + " nitidez " + a.getFloat(dev));
    } catch (Throwable t) { log("raw50: filtro " + t); }
  }
  private static boolean altaRes() { return prop("debug.clone.altares", 1f) != 0f && !isRawActive(); }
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
    if (Caps.appMode != 0 || !(key instanceof Enum) || !"BACK_CAMERA_RESOLUTION".equals(((Enum) key).name()) || !resGrande(v) || altaRes()) return v;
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

  private static volatile String logUnico;     // ajuste de LOG da barra que esta com o botao unico; null = botoes separados
  private static volatile int logUnicoModo = -1;
  /** Barra com HDR e LOG: os dois viram um botao so, que mostra o estado atual (SDR, HDR ou LOG). debug.clone.loghdr=0 volta aos dois. */
  @SuppressWarnings({"rawtypes", "unchecked"})
  private static void umSoHdrLog(java.util.List<Object> out) {
    try {
      int iH = -1, iL = -1;
      String log = null;
      for (int i = 0; i < out.size(); i++) {
        String n = String.valueOf(out.get(i));
        if (n.equals("HLG_INDICATOR_MENU")) iH = i;
        else if (n.equals("LOG_VIDEO_INDICATOR_MENU") || n.equals("LOG_PRO_VIDEO_INDICATOR_MENU")) { iL = i; log = n.substring(0, n.length() - 5); }
      }
      Object st = stRef.get();
      if (out.toString().contains("HYPER_LAPSE") && tlModo != Caps.appMode) { tlModo = Caps.appMode; log("timelapse: modo " + tlModo); }
      if (iH >= 0 && iL < 0 && logTimelapse()) {              // o app so poe HDR no Timelapse: entra o LOG, e o par vira o botao unico
        out.add(iH + 1, Enum.valueOf((Class) Class.forName("l9.j0"), "LOG_VIDEO_INDICATOR_MENU"));
        iL = iH + 1;
        log = "LOG_VIDEO_INDICATOR";
      }
      boolean um = iH >= 0 && iL >= 0 && st != null && prop("debug.clone.loghdr", 1f) != 0f;
      logUnico = um ? log : null;
      logUnicoModo = Caps.appMode;
      if (!um) return;
      int e = LogHdr.estado(sget(st, fenum(log)) != 0, sget(st, fenum("HLG_INDICATOR")) != 0);
      Object item = e == LogHdr.LOG ? out.get(iL) : e == LogHdr.HDR ? out.get(iH)
          : Enum.valueOf((Class) Class.forName("l9.j0"), "CLONE_SDR_MENU");
      out.set(Math.min(iH, iL), item);
      out.remove(Math.max(iH, iL));
      if (noFormato(out)) {
        out.remove(item);
        if (prop("debug.clone.lutformato", 1f) != 0f) {
          for (int k = out.size() - 1; k >= 0; k--) if ("PREVIEW_LUT_MENU".equals(String.valueOf(out.get(k)))) out.remove(k);
        }
      }
    } catch (Throwable t) { log("loghdr: barra " + t); }
  }
  /** Visor do Video / Simultanea / Timelapse: tamanho, quadros por segundo e cor em uso, lidos dos ajustes do app. */
  private static String chaveResVideo() {
    if (Caps.appMode == 42) return "CAMCORDER_DUAL_RECORDING_RESOLUTION";
    if (Caps.appMode == 12) return frontalAgora() ? "FRONT_CAMCORDER_HYPER_LAPSE_RESOLUTION" : "BACK_CAMCORDER_HYPER_LAPSE_RESOLUTION";
    return "CAMCORDER_RESOLUTION";
  }
  /** {largura, fps} da resolucao de video escolhida; null se ainda nao se sabe. */
  static int[] videoRes() {
    try {
      Object st = stRef.get();
      if (st == null) return null;
      Object r = Class.forName("l9.a2").getMethod("j", int.class).invoke(null, sget(st, fenum(chaveResVideo())));
      return new int[] { campoInt(r, "mWidth"), campoInt(r, "mMaxFps") };
    } catch (Throwable t) { log("visor: " + t); return null; }
  }

  static String proporcaoVideo() {
    try {
      Object st = stRef.get();
      if (st == null) return "";
      Object r = Class.forName("l9.a2").getMethod("j", int.class).invoke(null, sget(st, fenum(chaveResVideo())));
      int w = campoInt(r, "mWidth"), h = campoInt(r, "mHeight");
      // como o painel: 9:16 com o celular em pe, 16:9 deitado
      return Histo.emPe() ? VisorCalc.proporcao(Math.min(w, h), Math.max(w, h)) : VisorCalc.proporcao(Math.max(w, h), Math.min(w, h));
    } catch (Throwable t) { log("proporcao: " + t); return ""; }
  }
  static String visorFormato() {
    try {
      Object st = stRef.get();
      if (st == null) return "";
      Object r = Class.forName("l9.a2").getMethod("j", int.class).invoke(null, sget(st, fenum(chaveResVideo())));
      return VisorCalc.formato(campoInt(r, "mWidth"), campoInt(r, "mHeight"), campoInt(r, "mMaxFps"),
          LogHdr.estado(sget(st, fenum(Caps.appMode == 36 ? "LOG_PRO_VIDEO_INDICATOR" : "LOG_VIDEO_INDICATOR")) != 0, sget(st, fenum("HLG_INDICATOR")) != 0));
    } catch (Throwable t) { log("visor: " + t); return ""; }
  }
  private static int campoInt(Object o, String n) throws Exception {
    java.lang.reflect.Field f = o.getClass().getDeclaredField(n);
    f.setAccessible(true);
    return f.getInt(o);
  }
  // ---- Menu "Formato": o painel de tamanho do Video, Timelapse e Simultanea ganha a linha Cor (SDR / HDR / LOG [+ LUT]) e o botao de cor sai da barra ----
  // O estado em uso aparece no visor (LenteInfo) e no FormatoBotao. debug.clone.formato=0 volta ao botao de cor na barra.
  private static boolean noFormato(java.util.List<Object> barra) {
    if (prop("debug.clone.formato", 1f) == 0f || prop("debug.clone.visor", 1f) == 0f) return false;   // sem o visor, a cor ficaria escondida
    for (Object o : barra) {
      String n = String.valueOf(o);
      if (n.equals("BACK_CAMCORDER_RESOLUTION_MENU") || n.equals("FRONT_CAMCORDER_RESOLUTION_MENU")
          || n.equals("DUAL_RECORDING_V2_RESOLUTION_MENU")
          || (prop("debug.clone.tlformato", 1f) != 0f && (n.equals("BACK_HYPER_LAPSE_RESOLUTION_MENU") || n.equals("FRONT_HYPER_LAPSE_RESOLUTION_MENU")))
          || (Caps.appMode == 1 && n.endsWith("_RESOLUTION_MENU"))) return true;
    }
    return false;
  }
  private static java.lang.ref.WeakReference<Object> painel = new java.lang.ref.WeakReference<Object>(null);
  private static android.view.View noPainel(android.view.View de, String nome) {
    int id = de.getResources().getIdentifier(nome, "id", de.getContext().getPackageName());
    android.view.View t = null;
    for (android.view.View p = de; id != 0 && t == null && p != null; p = p.getParent() instanceof android.view.View ? (android.view.View) p.getParent() : null) t = p.findViewById(id);
    return t;
  }
  /** Cada vez que o painel monta as linhas (ha/h0.n): preenche a linha Cor com os itens iguais aos do app. */
  private static void corLinha(final Object h0) {
    try {
      painel = new java.lang.ref.WeakReference<Object>(h0);
      final android.view.View rv = (android.view.View) dfield(dfield(dfield(h0, "c"), "j"), "f");
      final android.view.ViewGroup linha = (android.view.ViewGroup) noPainel(rv, "clone_cor_item");
      android.view.View tit = noPainel(rv, "clone_cor_title");
      if (linha == null || tit == null) return;
      final Object st = stRef.get();
      android.view.View cabeca = noPainel(rv, "menu_title");          // "Formato do video" em todos os modos (aviso 50)
      if (cabeca instanceof android.widget.TextView && prop("debug.clone.formato", 1f) != 0f)
        ((android.widget.TextView) cabeca).setText(rv.getResources().getIdentifier("clone_formato_title", "string", rv.getContext().getPackageName()));
      boolean quer = logUnico != null && logUnicoModo == Caps.appMode && st != null && prop("debug.clone.formato", 1f) != 0f;
      linha.setVisibility(quer ? 0 : 8);
      tit.setVisibility(quer ? 0 : 8);
      if (!quer) return;
      android.content.res.Resources r = rv.getResources();
      String pk = rv.getContext().getPackageName();
      Object fLog = fenum(logUnico), fHdr = fenum("HLG_INDICATOR");
      int atual = LogHdr.estado(sget(st, fLog) != 0, sget(st, fHdr) != 0);
      boolean[] tem = { true, !apagada(st, fHdr, fLog), !apagada(st, fLog, fHdr) };
      linha.removeAllViews();
      for (int e = 0; e < 3; e++) {
        final int cor = e;
        android.view.View it = android.view.LayoutInflater.from(rv.getContext()).inflate(r.getIdentifier("video_resolution_item", "layout", pk), linha, false);
        android.widget.TextView t = (android.widget.TextView) it.findViewById(r.getIdentifier("video_resolution_list_item", "id", pk));
        t.setText(VisorCalc.cor(e));
        t.setSelected(e == atual);
        t.setTextColor(r.getColor(e == atual ? 0x7f0608e2 : 0x7f06017e, null));          // as cores e o fundo de ha/z
        it.setBackground(e == atual ? r.getDrawable(0x7f0809ea, null) : null);
        it.setAlpha(tem[e] ? 1f : 0.35f);
        t.setEnabled(tem[e]);
        t.setOnClickListener(!tem[e] ? null : new android.view.View.OnClickListener() { public void onClick(android.view.View v) {
          try { corMuda(lastCam, cor); } catch (Throwable x) { log("formato: toque " + x); }
          corDepois(h0, 250);
          corDepois(h0, 1200);
        } });
        linha.addView(it);
      }
      // fix217: com LOG ativo, o botao LUT aparece dentro do menu Formato (ao lado do LOG), fora da barra superior
      if (atual == LogHdr.LOG && Caps.appMode != 42 && prop("debug.clone.lutformato", 1f) != 0f) {   // na Simultanea o LUT nao se aplica
        final Object fLut = fenum("PREVIEW_LUT");
        final boolean lutOn = sget(st, fLut) != 0;
        android.view.View it = android.view.LayoutInflater.from(rv.getContext()).inflate(r.getIdentifier("video_resolution_item", "layout", pk), linha, false);
        android.widget.TextView t = (android.widget.TextView) it.findViewById(r.getIdentifier("video_resolution_list_item", "id", pk));
        t.setText("LUT");
        t.setSelected(lutOn);
        t.setTextColor(r.getColor(lutOn ? 0x7f0608e2 : 0x7f06017e, null));
        it.setBackground(lutOn ? r.getDrawable(0x7f0809ea, null) : null);
        t.setOnClickListener(new android.view.View.OnClickListener() { public void onClick(android.view.View v) {
          try {
            int novo = sget(st, fLut) != 0 ? 0 : 1;
            sset(st, fLut, novo);
            log("formato: LUT -> " + novo);
            // o LUT so e ligado na criacao da sessao: reabre como a troca de cor faz
            if (lastCam != null && prop("debug.clone.lutreabre", 1f) != 0f) {
              barraConfere(lastCam, 1500);
              reopenSmooth(lastCam, 50);
            }
          } catch (Throwable x) { log("formato: LUT " + x); }
          corDepois(h0, 250);
          corDepois(h0, 1200);
        } });
        linha.addView(it);
      }
      final android.view.View lt = noPainel(rv, "size_list");
      linha.post(new Runnable() { public void run() {                                    // mesmas colunas da linha Tamanho
        if (!(lt instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup g = (android.view.ViewGroup) lt;
        int fim = 0, ultW = 0, ultGap = 0;
        for (int i = 0; i < linha.getChildCount(); i++) {
          android.view.View it = linha.getChildAt(i);
          android.widget.LinearLayout.LayoutParams p = (android.widget.LinearLayout.LayoutParams) it.getLayoutParams();
          if (i < g.getChildCount()) {
            android.view.View m = g.getChildAt(i);
            ultW = m.getWidth();
            ultGap = Math.max(0, m.getLeft() - fim);
            p.width = ultW;
            p.setMarginStart(ultGap);
            fim = m.getRight();
          } else if (ultW > 0) {
            p.width = ultW;
            p.setMarginStart(ultGap);
          }
          it.setLayoutParams(p);
        }
        // ligada no meio de um desenho, a linha nao empurrava o traco e a descricao: recalcula o painel
        // o app ancora o traco na linha Proporcao (ha/k0.q2): passa para baixo da linha Cor
        corTraco(rv);
      } });
      log("formato: cor " + VisorCalc.cor(atual) + " hdr=" + tem[1] + " log=" + tem[2]);
    } catch (Throwable t) { log("formato: linha cor " + t); }
  }
  /** Tambem chamado no fim de ha/k0.q2, que reancora o traco acima da linha Cor ao girar ou trocar de resolucao. */
  public static void corTraco(android.view.View de) {
    try {
      android.view.View linha = noPainel(de, "clone_cor_item"), tr = noPainel(de, "border");
      if (linha == null || tr == null || linha.getVisibility() != 0) return;
      android.view.ViewGroup.LayoutParams q = tr.getLayoutParams();
      q.getClass().getField("topToBottom").setInt(q, linha.getId());
      tr.setLayoutParams(q);
    } catch (Throwable x) { log("formato: traco " + x); }
  }
  private static void corDepois(final Object h0, long ms) {
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() { if (aberto(h0)) corLinha(h0); } }, ms);
  }
  private static boolean aberto(Object h0) {
    try { return ((android.view.View) dfield(dfield(dfield(h0, "c"), "j"), "f")).isShown(); } catch (Throwable t) { return false; }
  }
  /** ha/k0.u0 inflou o painel de novo (deitado): as nossas linhas (Cor, rotulo Proporcao) ficaram nas views antigas. */
  public static void painelRefeito(final android.view.View k0) {
    k0.post(new Runnable() { public void run() {
      Object h0 = painel.get();
      try { if (h0 != null && dfield(h0, "c") == k0) { h0.getClass().getMethod("n").invoke(h0); marcarTamanho(h0); } }
      catch (Throwable t) { log("formato: refeito " + t); }
    } });
  }
  /** O painel marca o tamanho e os fps em uso em k0.setResolution; remontar as linhas (n) nao passa por la. */
  private static void marcarTamanho(Object h0) throws Exception {
    Class<?> a2 = Class.forName("l9.a2");
    Object k0 = dfield(h0, "c");
    k0.getClass().getMethod("setResolution", a2).invoke(k0, a2.getMethod("j", int.class).invoke(null, sget(dfield(h0, "b"), dfield(h0, "g"))));
  }
  /** O celular girou: com o painel aberto, os numeros da proporcao invertem (16:9 deitado, 9:16 em pe). */
  static void formatoGirou() {
    Object h0 = painel.get();
    if (h0 == null || !aberto(h0)) return;
    try { h0.getClass().getMethod("n").invoke(h0); marcarTamanho(h0); } catch (Throwable t) { log("formato: girou " + t); }
  }
  /** O app apagou esta opcao no tamanho atual? O par (LOG apaga HDR e vice-versa) nao conta: o botao troca os dois. */
  private static boolean apagada(Object st, Object f, Object par) {
    try {
      java.util.List<?> quem = (java.util.List<?>) st.getClass().getMethod("j", Class.forName("l9.f0")).invoke(st, f);
      if (quem != null) for (Object q : quem) if (q != par) return true;
    } catch (Throwable t) { log("loghdr: apagada " + t); }
    return false;
  }
  /** LOG ligado no modo atual (a chave do ajuste e a do botao unico de cor). */
  static boolean logLigado() {
    try {
      Object st = stRef.get();
      return logUnico != null && logUnicoModo == Caps.appMode && st != null && sget(st, fenum(logUnico)) != 0;
    } catch (Throwable t) { return false; }
  }

  private static boolean alternaHdrLog(Object cam) throws Exception {
    Object st = cam.getClass().getField("j").get(cam), fLog = fenum(logUnico), fHdr = fenum("HLG_INDICATOR");
    int atual = LogHdr.estado(sget(st, fLog) != 0, sget(st, fHdr) != 0);
    boolean temHdr = !apagada(st, fHdr, fLog), temLog = !apagada(st, fLog, fHdr);
    int novo = LogHdr.proximo(atual, temHdr, temLog);
    log("loghdr: modo " + Caps.appMode + " " + atual + " -> " + novo + " (temHdr=" + temHdr + " temLog=" + temLog + ")");
    corMuda(cam, novo);
    return true;
  }
  private static void corMuda(Object cam, int novo) throws Exception {
    final Object st = cam.getClass().getField("j").get(cam), fLog = fenum(logUnico), fHdr = fenum("HLG_INDICATOR");
    if (novo == LogHdr.estado(sget(st, fLog) != 0, sget(st, fHdr) != 0)) return;
    log("formato: cor -> " + VisorCalc.cor(novo) + " no modo " + Caps.appMode);
    // primeiro desliga (o app devolve sozinho a opcao que ele tinha apagado), depois liga
    if (novo != LogHdr.LOG && sget(st, fLog) != 0) sset(st, fLog, 0);
    if (novo != LogHdr.HDR && sget(st, fHdr) != 0) sset(st, fHdr, 0);
    if (novo == LogHdr.HDR && sget(st, fHdr) == 0) sset(st, fHdr, 1);
    if (novo == LogHdr.LOG) {
      if (Caps.appMode == 42 || logTimelapse()) sset(st, fenum("LOG_VIDEO"), 1);
      sset(st, fLog, 1);
    }
    barraRefaz();
    barraConfere(cam, 1500);
    reopenSmooth(cam, 50);
  }
  /** A barra troca de itens com animacao; duas trocas seguidas (o botao e a camera reabrindo) podem deixar um item preso
   *  invisivel (visto em 25/12: "LUT" e "UHD 30" em branco). Passado o tempo da animacao, quem ficou com alfa 0 volta a aparecer. */
  private static void barraConfere(final Object cam, final long ms) {
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
      try {
        android.app.Activity a = (android.app.Activity) cam;
        android.view.View v = a.findViewById(a.getResources().getIdentifier("quick_setting_indicator_list", "id", a.getPackageName()));
        if (!(v instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup g = (android.view.ViewGroup) v;
        boolean conta = prop("debug.clone.reqlog", 0f) != 0f;
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < g.getChildCount(); i++) barraItem(g.getChildAt(i), s, conta);
        if (s.length() > 0) log("barra: " + s);
      } catch (Throwable t) { log("barraConfere " + t); }
    } }, ms);
  }
  private static void barraItem(android.view.View v, StringBuilder s, boolean conta) {
    if (conta) s.append(v.getClass().getSimpleName()).append('[').append(v.getContentDescription()).append(" a=").append(v.getAlpha())
        .append(" v=").append(v.getVisibility()).append(" x=").append(v.getX()).append(" t=").append(v.getTranslationX()).append(" e=").append(v.getScaleX())
        .append(v instanceof android.widget.ImageView ? " d=" + ((android.widget.ImageView) v).getDrawable() : "").append("] ");
    if (v.getVisibility() == android.view.View.VISIBLE && v.getAlpha() < 0.02f) {
      s.append("PRESO ").append(v.getContentDescription()).append(' ');
      v.animate().cancel();
      v.setAlpha(1f);
    }
    if (v instanceof android.view.ViewGroup) for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) barraItem(((android.view.ViewGroup) v).getChildAt(i), s, conta);
  }
  /** s9.v.k(false): remonta a barra de cima com o estado atual. */
  private static void barraRefaz() {
    try {
      Object p = qsPres == null ? null : qsPres.get();
      if (p != null) p.getClass().getMethod("k", boolean.class).invoke(p, false);
      if (lastCam instanceof android.app.Activity && prop("debug.clone.barraestavel", 1f) != 0f) barraConfere(lastCam, 650);
    } catch (Throwable t) { log("barraRefaz " + t); }
  }
  /** Pontinho separador da barra de cima: s9.v.h so o insere se isto for false (pedido do Ique, 25/12). debug.clone.ponto=1 traz de volta. */
  public static boolean semPonto(boolean jaTem) { return jaTem || prop("debug.clone.ponto", 0f) == 0f; }
  /** Lanterna nos modos de video: so desligada e ligada, sem o automatico. debug.clone.torchauto=1 traz de volta. */
  public static void lanternaLista(java.util.ArrayList<?> l) {
    try {
      if (prop("debug.clone.torchauto", 0f) != 0f) return;
      for (int i = l.size() - 1; i >= 0; i--) if ("BACK_TORCH_AUTO".equals(String.valueOf(l.get(i)))) l.remove(i);
    } catch (Throwable t) { log("lanterna: lista " + t); }
  }
  /** So ha desligada e ligada: um toque alterna, sem abrir a lista (pedido do Ique, 25/12). A barra acompanha o ajuste. */
  private static boolean lanternaToque(Object cam, Object item) throws Exception {
    if (prop("debug.clone.torchauto", 0f) != 0f || !item.getClass().getField("h").getBoolean(item)) return false;
    Object st = cam.getClass().getField("j").get(cam), f = fenum("BACK_TORCH");
    if (Caps.appMode == 18 || Caps.appMode == 5) {   // Noturno e Panoramica: cada um tem sua lanterna (desligada por padrao)
      String chave = Caps.appMode == 5 ? "pano_lanterna" : "lanterna";
      boolean liga = !noitePref(chave);
      Raw.app().getSharedPreferences("clone_noite", 0).edit().putBoolean(chave, liga).apply();
      sset(st, f, liga ? 2 : 0);
      log((Caps.appMode == 5 ? "panorama" : "noite") + ": lanterna=" + liga);
      engineApply((android.app.Activity) cam);
      return true;
    }
    int nv = sget(st, f) == 0 ? 2 : 0;
    log("lanterna: toque -> " + nv);
    sset(st, f, nv);
    return true;
  }
  /** o9/h.g(): ao tocar no "<" (Voltar) dentro do Macro, sai do Macro de volta para o modo Foto normal (fix220). */
  /** Camera.onKeyUp: o gesto/tecla de voltar no Macro volta ao Foto, como o botao "<" (antes saia do app). */
  public static boolean teclaVoltar(int tecla) {
    return tecla == android.view.KeyEvent.KEYCODE_BACK && macro && voltarMacro(null);
  }

  public static boolean voltarMacro(Object h) {
    if (!macro) return false;
    try {
      Object cam = h != null ? dfield(h, "a") : null;
      if (!(cam instanceof android.app.Activity)) cam = lastCam;
      if (!(cam instanceof android.app.Activity)) return false;   // sem tela para reabrir: nada muda
      final android.app.Activity a = (android.app.Activity) cam;
      if (a.isFinishing() || a.isDestroyed()) return false;
      macro = false;
      Macro.saiu(0);
        // o app segue no modo FOOD por baixo (camera 2, controles do Macro): so a abertura limpa volta ao Foto
        a.runOnUiThread(new Runnable() { public void run() {
          try {
            a.startActivity(new android.content.Intent(a, a.getClass())
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK));
            a.overridePendingTransition(0, 0);
          } catch (Throwable t) { log("macro voltar: " + t); }
        } });
      log("macro: saiu pelo botao Voltar -> Foto");
      return true;
    } catch (Throwable t) { log("macro voltar: " + t); return false; }
  }
  /** qd/f: libera o seletor Auto/Max do Noturno tambem na camera frontal (fix220). debug.clone.noitemaxfrente=0 volta. */
  public static int noiteMaxFrente(int facing) {
    return facing == 1 && prop("debug.clone.noitemaxfrente", 1f) != 0f ? 0 : facing;
  }
  /** o9/n: no Macro (que roda em cima de Foto), devolve SHOOTING_MODE_FOOD para a barra de baixo mostrar "< MACRO" em vez de "MAIS" (fix219). */
  public static Object modoTituloCmd(Object cmd) {
    try {
      if (macro && prop("debug.clone.macrotitulo", 1f) != 0f) return simulEnum("l9.j0", "SHOOTING_MODE_FOOD");
    } catch (Throwable t) { log("macro titulo: " + t); }
    return cmd;
  }
  /** cd/a.j: padroniza o seletor de lentes no Timelapse (HYPER_LAPSE -> LEVEL) e Panoramica (LENS -> LENS_AND_LEVEL) igual ao Video (fix219).
   *  debug.clone.zoompadrao=0 volta ao original. */
  public static Object zoomCategoria(Object x2) {
    try {
      if (x2 == null || prop("debug.clone.zoompadrao", 1f) == 0f) return x2;
      String n = String.valueOf(x2);
      if (Caps.appMode == 12 && "HYPER_LAPSE".equals(n)) return simulEnum("l9.x2", "LEVEL");
      if (Caps.appMode == 5 && "LENS".equals(n)) return simulEnum("l9.x2", "LENS_AND_LEVEL");
    } catch (Throwable t) { log("zoom categoria: " + t); }
    return x2;
  }
  /** Titulo do submodo na barra de baixo ("< NOTURNO", "< MACRO"): na mesma cor do modo ativo (aviso 57). */
  public static void tituloModo(android.widget.TextView t) {
    try { if (t != null) t.setTextColor(modoAtivoCor(t.getCurrentTextColor())); } catch (Throwable x) { log("titulo do modo " + x); }
  }
  /** Modo ativo na barra de baixo em amarelo, como a lente escolhida (aviso 57). debug.clone.modoamarelo=0 volta. */
  public static int modoAtivoCor(int cor) { return prop("debug.clone.modoamarelo", 1f) == 0f ? cor : 0xFFFFD500; }
  /** Devolve aos videos a lanterna guardada ao entrar no Noturno ou Panoramica. */
  private static void lanternaDevolve() {
    try {
      Object st = stRef.get();
      if (st == null || Caps.appMode == 18 || Caps.appMode == 5) return;
      android.content.SharedPreferences p = Raw.app().getSharedPreferences("clone_noite", 0);
      int v = p.getInt("torchVideo", -1);
      if (v < 0) return;
      sset(st, fenum("BACK_TORCH"), v);
      p.edit().remove("torchVideo").apply();
      log("noite: lanterna dos videos devolvida " + v);
    } catch (Throwable t) { log("noite: lanterna " + t); }
  }
  /** Quem deixou a lanterna no automatico (opcao que saiu da lista) passa a desligada. */
  private static void lanternaSemAuto(java.util.List<Object> out) {
    try {
      lanternaDevolve();   // app reaberto depois de morrer no Noturno
      Object st = stRef.get();
      if (st == null || prop("debug.clone.torchauto", 0f) != 0f) return;
      for (Object o : out) if ("BACK_TORCH_MENU".equals(String.valueOf(o))) {
        Object f = fenum("BACK_TORCH");
        if (sget(st, f) == 1) sset(st, f, 0);
        return;
      }
    } catch (Throwable t) { log("lanterna: auto " + t); }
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
      if (nm.equals("CLONE_AEB_MENU")) return aebAbrir(cam);
      if (nm.equals("CLONE_BRILHO_MENU") || nm.equals("CLONE_GRADE_MENU") || nm.equals("CLONE_BARRAPRO_MENU")) return iconeToque((android.app.Activity) cam, nm);
      if (nm.equals("BACK_TORCH_MENU") || nm.equals("RESIZABLE_BACK_TORCH_MENU")) return lanternaToque(cam, item);
      if (nm.equals("MOTION_PHOTO_SELECT_MENU")) return movimentoToque(cam, item);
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
      if (logUnico != null && logUnicoModo == Caps.appMode && (nm.equals("CLONE_SDR_MENU") || nm.equals("HLG_INDICATOR_MENU")
          || nm.equals(logUnico + "_MENU"))) return alternaHdrLog(cam);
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
      // com o tema do dialogo (escuro): com o contexto da tela clara o texto saia quase preto
      android.content.Context dc = new android.view.ContextThemeWrapper(act, android.R.style.Theme_DeviceDefault_Dialog_Alert);
      android.widget.LinearLayout box = new android.widget.LinearLayout(dc);
      box.setOrientation(android.widget.LinearLayout.VERTICAL);
      int p = (int) (20 * d);
      box.setPadding(p, p / 2, p, p / 2);
      final android.widget.Switch s1 = new android.widget.Switch(dc);
      final android.widget.Switch s2 = new android.widget.Switch(dc);
      final android.widget.Switch s3 = new android.widget.Switch(dc);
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

  /** 3a lente da Simultanea (so grava): "" = nenhuma. */
  private static volatile String dualPhysCCache = null;

  static String getDualPhysC() {
    if (dualPhysCCache != null) return dualPhysCCache;
    String v = "";
    try {
      android.content.Context c = Raw.app();
      if (c != null) v = c.getSharedPreferences("clone_dual", 0).getString("physC", "");
    } catch (Throwable ignored) { }
    if (!("2".equals(v) || "5".equals(v) || "6".equals(v) || "7".equals(v))) v = "";
    dualPhysCCache = v;
    return v;
  }

  /** Lista unica do seletor: par e 3a lente de uma vez, com uma so reabertura. */
  static void escolherTudo(android.app.Dialog dlg, android.widget.TextView sub, String pA, String pB, String pC) {
    String atual = getDualPhysC(), a = getDualPhys(), b = getDualPhysB();
    boolean semEfeito = "F".equals(a) || "F".equals(b) || atual.equals(a) || atual.equals(b);
    if (pA.equals(a) && pB.equals(b)) {
      if (!pC.equals(semEfeito ? "" : atual)) escolherTerceira(dlg, sub, pC);
      return;
    }
    if (!pC.equals(atual)) {   // grava antes: a reabertura do par novo ja a usa
      dualPhysCCache = pC;
      try {
        android.content.Context c = Raw.app();
        if (c != null) c.getSharedPreferences("clone_dual", 0).edit().putString("physC", pC).apply();
      } catch (Throwable ignored) { }
    }
    applyDualChoice(dlg, sub, pA, pB);
  }

  static void escolherTerceira(android.app.Dialog dlg, android.widget.TextView sub, String pC) {
    if (System.currentTimeMillis() - dualSwitchTs < 1000L) return;
    try { if (dlg.isShowing()) dlg.dismiss(); } catch (Throwable ignored) {}
    if (pC.equals(getDualPhysC())) return;
    dualSwitchTs = System.currentTimeMillis();
    dualPhysCCache = pC;
    try {
      android.content.Context c = Raw.app();
      if (c != null) c.getSharedPreferences("clone_dual", 0).edit().putString("physC", pC).apply();
    } catch (Throwable ignored) { }
    log("dualrear: 3a lente escolhida -> " + (pC.length() == 0 ? "nenhuma" : "p" + pC));
    if (!smoothReopen(lastCam)) reopenLater(40);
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
    TimerExp.cancelar();
    try {   // Noturno e Panoramica usam o ajuste da lanterna dos videos para o icone: guarda na entrada e devolve na saida
      Object st = stRef.get();
      if (st != null && (newM == 18 || newM == 5) && oldM != newM && prop("debug.clone.iconesbarra", 1f) != 0f) {
        Object f = fenum("BACK_TORCH");
        android.content.SharedPreferences p = Raw.app().getSharedPreferences("clone_noite", 0);
        // em preferencia (nao na memoria): sobrevive ao app morto dentro do Noturno/Panoramica; um valor pendente nao e trocado
        if (!p.contains("torchVideo")) p.edit().putInt("torchVideo", sget(st, f)).apply();
        sset(st, f, noitePref(newM == 5 ? "pano_lanterna" : "lanterna") ? 2 : 0);
      } else if (newM != 18 && newM != 5) lanternaDevolve();
    } catch (Throwable t) { log("noite: lanterna " + t); }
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
          if (!semBarraBaixo()) simulSetVisById(a.getWindow().getDecorView(), "quick_setting_list_area", android.view.View.VISIBLE);
          simulSv = null; simulSvOrig = null;
        }});
      }
    }
    if (oldM != newM) dismissPhotoMenu();
    if (newM != 0 && rawPhysLens != 0) rawPhysLens = 0;
  }

  /** u8/a.g(Ll9/x): no modo 2 traseiras, abre apenas a camera 0 (this.e = 1) e arma a barreira para o Maker B. */
  public static void dualRearResetSession() {
    Simul3.fechar();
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

  /** Entrada do CamDeviceImpl: o mesmo de antes, mais a ultrawide viva no pedido de previa (nunca no de foto). */
  public static java.util.Set dualPhysReqIds(Object camDev, java.util.Set orig, int modelo) {
    try {
      if (modelo == android.hardware.camera2.CameraDevice.TEMPLATE_PREVIEW) {
        java.util.Set uv = UltraViva.ids(camDev, orig);
        if (uv != null) return uv;
      }
    } catch (Throwable t) { log("ultraviva: ids " + t); }
    return dualPhysReqIds(camDev, orig);
  }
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
    if ((v instanceof android.view.SurfaceView || v instanceof android.view.TextureView) && v != Simul3.quadroPrevia()) out.add(v);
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
        Simul3.tiraPrevia();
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
      // com a previa da 3a lente: tres quadros iguais (os dois do app e o nosso), menores, no mesmo espaco
      int[] trio = mode >= 0 && Simul3.temPrevia() ? SimulCalc.trio(W, H, (float) w / h > (portrait ? 9f / 16f : 16f / 9f)) : null;
      if (trio != null) { w = trio[0]; h = trio[1]; }
      String key = rot + "/" + mode + "/" + w + "x" + h + "/" + W + "x" + H + (trio != null ? "/3" : "");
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
        final int fl1 = simulSvOrig[2] + (mode < 0 ? 0 : trio != null ? trio[2] : (W - w) / 2),
            ft1 = simulSvOrig[3] + (mode < 0 ? 0 : trio != null ? trio[3] : (H - h) / 2);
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
      if (trio != null) Simul3.previaNaTela(a, best, trio[4], trio[5], trio[6], trio[7], rot);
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

  // ---- Formato da Gravacao Simultanea: o painel de tamanho do proprio app (debug.clone.simulmenu=0 volta ao UHD/FHD) ----
  // nome em l9/a2, rotulo do botao, "1" = so com duas traseiras (o que foi gravado e conferido nos dois arquivos).
  // 4:3 e 1:1 ficam de fora: o app aceita o ajuste, mas a sessao nao monta e o botao de gravar para de responder.
  private static final String[][] SIMUL_FMT = {
    { "RESOLUTION_3840X2160_24FPS", "UHD\n24", "1" },
    { "RESOLUTION_3840X2160", "UHD\n30", "0" },
    { "RESOLUTION_2560X1440", "QHD\n30", "1" },
    { "RESOLUTION_1920X1080_24FPS", "FHD\n24", "1" },
    { "RESOLUTION_1920X1080", "FHD\n30", "0" },
    { "RESOLUTION_1920X1080_60FPS", "FHD\n60", "1" },
    { "RESOLUTION_1280X720", "HD\n30", "1" },
  };
  /** Quadros por segundo do tamanho escolhido, lidos na hora de montar a sessao (o app a refaz assim que o ajuste muda). */
  private static int simulQuadros() {
    try {
      if (lastCam instanceof android.app.Activity && prop("debug.clone.simulmenu", 1f) != 0f) {
        int i = simulAtual((android.app.Activity) lastCam);
        if (i >= 0) return simulValor(SIMUL_FMT[i][0], "g");
      }
    } catch (Throwable t) { log("simul: quadros " + t); }
    return 30;
  }
  private static int simulReabrir;                 // tentativas que faltam de reabrir com a transicao suave

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static Object simulEnum(String classe, String nome) throws Exception { return Enum.valueOf((Class) Class.forName(classe), nome); }

  private static int simulValor(String nome, String campo) throws Exception {
    Object a2 = simulEnum("l9.a2", nome);
    return (Integer) a2.getClass().getMethod(campo).invoke(a2);
  }

  /** Posicao na lista do tamanho que esta no ajuste do app, ou -1. */
  private static int simulAtual(android.app.Activity a) throws Exception {
    Object ajustes = dfield(a, "j");
    int atual = (Integer) ajustes.getClass().getMethod("d", Class.forName("l9.f0")).invoke(ajustes, simulEnum("l9.f0", "CAMCORDER_DUAL_RECORDING_RESOLUTION"));
    for (int i = 0; i < SIMUL_FMT.length; i++) if (simulValor(SIMUL_FMT[i][0], "e") == atual) return i;
    return -1;
  }

  private static void simulGravar(android.app.Activity a, String nome) throws Exception {
    Object ajustes = dfield(a, "j");
    ajustes.getClass().getMethod("V", int.class, Class.forName("l9.f0"))
        .invoke(ajustes, simulValor(nome, "e"), simulEnum("l9.f0", "CAMCORDER_DUAL_RECORDING_RESOLUTION"));
    log("simul: formato " + nome);
  }

  /** Com a frontal no par, um formato que so vale para duas traseiras vira o parecido de 30 fps. */
  private static boolean simulAjustarPar(android.app.Activity a, boolean duasTraseiras) {
    try {
      int i = simulAtual(a);
      if (duasTraseiras || i < 0 || SIMUL_FMT[i][2].equals("0")) return false;
      simulGravar(a, SIMUL_FMT[i][0].startsWith("RESOLUTION_3840") ? "RESOLUTION_3840X2160" : "RESOLUTION_1920X1080");
      return true;
    } catch (Throwable t) { log("simul: formato do par " + t); return false; }
  }

  private static void simulFormato(final android.app.Activity a) {
    try {
      if (prop("debug.clone.simulmenu", 1f) == 0f) { simulMenuPainel(false); return; }
      simulMenuPainel(true);
      if (simulAjustarPar(a, isDualRear())) simulReabrir = 8;
      if (simulReabrir > 0) {          // a transicao recusa enquanto outra animacao roda; a pausa/retomada nao remonta a sessao
        if (smoothReopen(a)) simulReabrir = 0; else if (--simulReabrir == 0) log("simul: formato nao reabriu");
      }
      if (prop("debug.clone.formatobotao", 1f) != 0f) return;     // fix223: FormatoBotao desenha "4K 30 / HDR|LOG" sem brigar com simulRotulo
      int i = simulAtual(a);
      android.view.View botao = simulBotaoFormato(a.getWindow().getDecorView());
      if (botao == null || i < 0) return;
      simulRotulo(botao, SIMUL_FMT[i][1]);
    } catch (Throwable t) { log("simul: formato " + t); }
  }

  private static android.view.View simulBotaoFormato(android.view.View v) {
    if (v.getVisibility() != android.view.View.VISIBLE) return null;
    if (v.isClickable() && v.getContentDescription() != null) {
      android.view.accessibility.AccessibilityNodeInfo n = v.createAccessibilityNodeInfo();
      if (n != null && String.valueOf(n.getText()).contains("RESOLUTION")) return v;
    }
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        android.view.View r = simulBotaoFormato(g.getChildAt(i));
        if (r != null) return r;
      }
    }
    return null;
  }

  private static void simulRotulo(android.view.View botao, String texto) {
    android.widget.ImageView img = simulImagem(botao);
    if (img == null || texto.equals(img.getTag()) && img.getDrawable() instanceof android.graphics.drawable.BitmapDrawable) return;
    int lado = Math.max(96, Math.min(botao.getWidth(), botao.getHeight()));
    android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(lado, lado, android.graphics.Bitmap.Config.ARGB_8888);
    android.graphics.Canvas cv = new android.graphics.Canvas(b);
    android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    p.setColor(0xFFFFFFFF); p.setTextAlign(android.graphics.Paint.Align.CENTER); p.setFakeBoldText(true); p.setTextSize(lado * 0.30f);
    String[] linhas = texto.split("\n");
    cv.drawText(linhas[0], lado / 2f, lado * 0.45f, p);
    cv.drawText(linhas[1], lado / 2f, lado * 0.76f, p);
    img.setImageDrawable(new android.graphics.drawable.BitmapDrawable(img.getResources(), b));
    img.setTag(texto);
  }

  private static android.widget.ImageView simulImagem(android.view.View v) {
    if (v instanceof android.widget.ImageView) return v.getVisibility() == android.view.View.VISIBLE ? (android.widget.ImageView) v : null;
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        android.widget.ImageView r = simulImagem(g.getChildAt(i));
        if (r != null) return r;
      }
    }
    return null;
  }

  private static boolean simulNoMenu;
  private static Object simulAlternar;          // o comando original do botao (alternar UHD/FHD)

  /** Liga o botao de tamanho da Simultanea ao mesmo comando do botao do Video (abrir o painel), nas tabelas do app:
   *  d8/q.b = comando de cada botao; ba/i.f = painel que cada botao abre. */
  @SuppressWarnings({"rawtypes", "unchecked"})
  private static void simulMenuPainel(boolean por) throws Exception {
    if (simulNoMenu == por) return;
    java.util.Map comandos = simulTabela("d8.q", "b"), paineis = simulTabela("ba.i", "f");
    Object dual = simulEnum("l9.j0", "DUAL_RECORDING_V2_RESOLUTION_MENU"), video = simulEnum("l9.j0", "BACK_CAMCORDER_RESOLUTION_MENU");
    if (por) {
      if (simulAlternar == null) simulAlternar = comandos.get(dual);
      comandos.put(dual, comandos.get(video));
      paineis.put(dual, paineis.get(video));
    } else {
      comandos.put(dual, simulAlternar);
      paineis.remove(dual);
    }
    simulNoMenu = por;
    log("simul: botao de tamanho abre o painel = " + por);
  }

  private static java.util.Map<?, ?> simulTabela(String classe, String campo) throws Exception {
    java.lang.reflect.Field f = Class.forName(classe).getDeclaredField(campo);
    f.setAccessible(true);
    return (java.util.Map<?, ?>) f.get(null);
  }

  private static boolean tlNoMenu;
  private static Object tlOrigBack, tlOrigFront;

  /** Liga os botoes de resolucao do Timelapse ao mesmo painel Formato do Video (fix219). debug.clone.tlformato=0 volta. */
  @SuppressWarnings({"rawtypes", "unchecked"})
  private static void tlMenuPainel(boolean por) throws Exception {
    if (tlNoMenu == por) return;
    java.util.Map comandos = simulTabela("d8.q", "b"), paineis = simulTabela("ba.i", "f");
    Object tb = simulEnum("l9.j0", "BACK_HYPER_LAPSE_RESOLUTION_MENU"), vb = simulEnum("l9.j0", "BACK_CAMCORDER_RESOLUTION_MENU");
    Object tf = simulEnum("l9.j0", "FRONT_HYPER_LAPSE_RESOLUTION_MENU"), vf = simulEnum("l9.j0", "FRONT_CAMCORDER_RESOLUTION_MENU");
    if (por) {
      if (tlOrigBack == null) tlOrigBack = comandos.get(tb);
      if (tlOrigFront == null) tlOrigFront = comandos.get(tf);
      comandos.put(tb, comandos.get(vb)); paineis.put(tb, paineis.get(vb));
      comandos.put(tf, comandos.get(vf)); paineis.put(tf, paineis.get(vf));
    } else {
      if (tlOrigBack != null) comandos.put(tb, tlOrigBack);
      if (tlOrigFront != null) comandos.put(tf, tlOrigFront);
      paineis.remove(tb); paineis.remove(tf);
    }
    tlNoMenu = por;
    log("timelapse: botao de tamanho abre o painel Formato = " + por);
  }

  private static final java.util.WeakHashMap<Object, Object> painelChave = new java.util.WeakHashMap<Object, Object>();

  /** Comeco de ha/h0.start (o painel de tamanho do app): na Simultanea (42) e no Timelapse (12), le e grava o ajuste do modo
   *  e lista os tamanhos suportados; o agrupamento por resolucao e a linha Cor sao do proprio painel. */
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static void painelSimul(Object h0) {
    try {
      java.lang.reflect.Field fg = h0.getClass().getDeclaredField("g");
      fg.setAccessible(true);
      Object chave = fg.get(h0);
      Object dual = simulEnum("l9.f0", "CAMCORDER_DUAL_RECORDING_RESOLUTION");
      Object tlBack = simulEnum("l9.f0", "BACK_CAMCORDER_HYPER_LAPSE_RESOLUTION");
      Object tlFront = simulEnum("l9.f0", "FRONT_CAMCORDER_HYPER_LAPSE_RESOLUTION");
      boolean ehSimul = Caps.appMode == 42 && prop("debug.clone.simulmenu", 1f) != 0f;
      boolean ehTl = Caps.appMode == 12 && prop("debug.clone.tlformato", 1f) != 0f && prop("debug.clone.formato", 1f) != 0f;
      if (!ehSimul && !ehTl) {
        if ((chave == dual || chave == tlBack || chave == tlFront) && painelChave.get(h0) != null) fg.set(h0, painelChave.get(h0));
        return;
      }
      final Object alvo = ehSimul ? dual : (frontalAgora() ? tlFront : tlBack);
      if (chave != alvo) {
        if (chave != dual && chave != tlBack && chave != tlFront) painelChave.put(h0, chave);
        fg.set(h0, alvo);
      }
      java.util.Map lista = (java.util.Map) dfield(h0, "i");
      if (lista.containsKey(alvo)) return;
      Class<?> tipo = Class.forName("ha.g0");
      final boolean modoSimul = ehSimul;
      lista.put(alvo, java.lang.reflect.Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[] { tipo }, new java.lang.reflect.InvocationHandler() {
        public Object invoke(Object p, java.lang.reflect.Method met, Object[] args) throws Throwable {
          String n = met.getName();
          if (n.equals("hashCode")) return Integer.valueOf(System.identityHashCode(p));
          if (n.equals("equals")) return Boolean.valueOf(args != null && p == args[0]);
          if (n.equals("toString")) return modoSimul ? "CloneTamanhosSimul" : "CloneTamanhosTl";
          java.util.ArrayList<Object> t = new java.util.ArrayList<Object>();
          if (modoSimul) {
            boolean duas = isDualRear();
            for (String[] f : SIMUL_FMT) if (duas || f[2].equals("0")) t.add(simulEnum("l9.a2", f[0]));
          } else {
            t.add(simulEnum("l9.a2", "RESOLUTION_1920X1080"));
            t.add(simulEnum("l9.a2", "RESOLUTION_3840X2160"));
          }
          return t.toArray((Object[]) java.lang.reflect.Array.newInstance(Class.forName("l9.a2"), 0));
        }
      }));
    } catch (Throwable t) { log("painel modo: " + t); }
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
          Simul3.tiraPrevia();
          if (simulSv != null && simulSvOrig != null && lastCam == a) { simulResize(a, -1); }
          if (!semBarraBaixo()) simulSetVisById(a.getWindow().getDecorView(), "quick_setting_list_area", android.view.View.VISIBLE);
          simulSv = null; simulSvOrig = null; return;
        }
        a.getWindow().getDecorView().getViewTreeObserver().addOnPreDrawListener(simulAntes);
        simulHideDesc(a.getWindow().getDecorView(), "Controles r\u00e1pidos");
        simulSetVisById(a.getWindow().getDecorView(), "quick_setting_list_area", android.view.View.GONE);
        simulEnsure("DUAL_RECORDING_V2_SAVE_OPTION_MULTI_FILE");
        simulFormato(a);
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
  /** Durante a gravacao os resultados chegam por outro callback: so o que cuida da exposicao. */
  public static void recResult(android.hardware.camera2.TotalCaptureResult r) {
    try {
      if (r == null) return;
      Cruzar.quadro(r);
      AeRegistro.quadro(r);
      ToqueExpo.quadro(r);
      EvNegativo.quadro(r);
      if (Caps.appMode == 0 || Caps.appMode == 1) AeVigia.quadro(r);   // gravando, os quadros so passam por aqui
    } catch (Throwable t) { log("recResult " + t); }
  }

  public static void dual3aResult(android.hardware.camera2.TotalCaptureResult r) {
    guardaOk();
    try {
      boolean pro = r != null && proCru();
      if (r != null && (pro || (Caps.appMode == 0 || videoBarra()) && isoPedido() == 0 && exposureNs() == 0 && !EvNegativo.ativo())) {   // exposicao que a previa esta usando: completa o valor automatico na foto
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
      if (r != null) { dofFeed(r); wbSeen(r); noiteVisto(r); PerfilCor.visto(r); Cruzar.quadro(r); }
      if (r != null && Histo.vale()) LenteInfo.quadro(r);
      if (r != null) { EvNegativo.quadro(r); AeRegistro.quadro(r); ToqueExpo.quadro(r); if (Caps.appMode == 0 || Caps.appMode == 1) AeVigia.quadro(r); }
      if (r != null && (Caps.appMode == 0 || Caps.appMode == 1) && prop("debug.clone.reqlog", 0f) != 0f) {   // 1 = video
        Float fd = r.get(android.hardware.camera2.CaptureResult.LENS_FOCUS_DISTANCE);
        Integer am = r.get(android.hardware.camera2.CaptureResult.CONTROL_AF_MODE);
        String s = "af=" + am + " dist=" + (fd == null ? "?" : String.valueOf(Math.round(fd * 10f) / 10f))
            + " cam=" + Caps.cam + " exp_us=" + (seenResNs(r) / 1000) + " iso=" + r.get(android.hardware.camera2.CaptureResult.SENSOR_SENSITIVITY)
            + " wb=" + r.get(android.hardware.camera2.CaptureResult.CONTROL_AWB_MODE)
            + " wbtrava=" + r.get(android.hardware.camera2.CaptureResult.CONTROL_AWB_LOCK) + " wbestado=" + r.get(android.hardware.camera2.CaptureResult.CONTROL_AWB_STATE);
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
  static String camBase() { return "2".equals(Caps.cam) ? "0" : Caps.cam; }

  private static boolean manualCam() {
    String c = camBase();
    return (Caps.appMode == 0 || videoBarra()) && ("0".equals(c) || "1".equals(c));
  }

  private static volatile int videoCadencia = 30;
  /** A mesma barra do Pro no modo Video (debug.clone.videomanual=0 tira). Acima de 60 quadros a camera nao aceita manual. */
  private static boolean videoBarra() { return Caps.appMode == 1 && videoCadencia <= 60 && prop("debug.clone.videomanual", 1f) != 0f; }
  /** Seletor nativo do Pro (ge/h, je/e, ProSliderContainerView): fix218/224 libera slow shutter (< 1/30) no Video manual usando a tabela PRO (debug.clone.slowshutter=0 volta). */
  private static boolean slowShutterAtivo() { return Caps.appMode == 1 && prop("debug.clone.slowshutter", 1f) != 0f; }
/** fix269 (aviso 58): no editor de modos so o Foto continua travado; debug.clone.videomovel=0 trava o Video de novo. */
private static final Object SEM_TRAVA = new Object();   // nao e igual a modo nenhum, nem a null
 public static Object travaModo(Object video) { return prop("debug.clone.videomovel", 1f) != 0f ? SEM_TRAVA : video; }
/** fix268: com o obturador lento ativo, te/i1 entrega sempre a lista PRO (a mesma com que o dial e montado). */
public static boolean listaLonga() { return slowShutterAtivo(); }
/** fix268: no Video o dial para no obturador mais lento que e entregue (slowmaxms), para o numero nao mentir. */
public static int tetoObturador(int indice) {
    if (!slowShutterAtivo()) return indice;
    try {
        java.util.List<?> tab = tabelaObturador();
        long max = Math.max(quadroNs(), Math.round(prop("debug.clone.slowmaxms", 500f)) * 1_000_000L);   // nunca abaixo do quadro (igual a manualApply)
        while (tab != null && indice > 1 && indice < tab.size() && itemNs(String.valueOf(tab.get(indice))) > max) indice--;
    } catch (Throwable e) { log("teto do obturador: " + e); }
    return indice;
}
  public static boolean proVideoLista(boolean proVideo) { return Caps.appMode == 1 ? !slowShutterAtivo() : proVideo; }

  /** A faixa do seletor e montada uma vez; ao mudar de modo ou de cadencia ela precisa ser refeita. */
  private static void seletorRefazer() {
    if (Caps.appMode == 1 && videoCadencia > 60) return;      // barra escondida: a tabela do Video nao cobre essas cadencias
    int chave = Caps.appMode == 1 ? videoCadencia : 0;
    if (chave == seletorChave) return;
    try {
      Object origem = proPresenter == null ? null : dfield(proPresenter, "D");
      Object seletor = origem == null ? null : dfield(origem, "o");
      if (seletor != null) {
        Object caixa = dfield(seletor, "a");       // o mostrador guarda por conta propria se e gravacao (rotulos da velocidade)
        caixa.getClass().getMethod("setRecordingMode", boolean.class).invoke(caixa, Caps.appMode == 1);
        seletor.getClass().getMethod("u").invoke(seletor);
      }
      seletorChave = chave;                        // so quando deu certo: com a troca de modo pela metade, tenta de novo
    } catch (Throwable t) { log("probar: seletor " + t); }
  }
  private static int seletorChave;

  private static long quadroNs() { return 1_000_000_000L / Math.max(1, videoCadencia); }

  @SuppressWarnings({"unchecked", "rawtypes"})
  static void mset(CaptureRequest.Builder b, java.util.ArrayList<Object[]> prev, CaptureRequest.Key k, Object v) {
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
    Integer ev = manualEv;                                           // com um lado manual, o EV vai no que sobrou
    if (ev != null && (Caps.appMode == 0 || videoBarra()) && (pedido <= 0) != (ns <= 0)) total = Limites.totalComEv(total, ev, seenEv);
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

  /** Teto do ISO manual do aparelho agora (modo, camera e RAW). A regra esta em IsoDial.teto.
   *  fix220: debug.clone.iso8000=0 volta ao teto antigo (6400 sem RAW / 3200 com RAW). */
  public static int isoTeto(int sensor) {
    String c = camBase();
    int t = IsoDial.teto(sensor, Caps.appMode == 0, "1".equals(c) || "3".equals(c), isRawActive(), prop("debug.clone.iso8000", 1f) != 0f);
    String s = "iso: teto " + t + " (camera " + Caps.cam + " modo " + Caps.appMode + ")";
    if (!s.equals(tetoUltimo)) { tetoUltimo = s; log(s); }          // a barra consulta isto 4 vezes por segundo
    return t;
  }
  private static String tetoUltimo = "";

  /** Teto nativo do sensor atual em SENSOR_INFO_SENSITIVITY_RANGE (sem o boost). */
  private static int isoSensorUpper() {
    try {
      String id = rawBound != null ? rawBound : Caps.cam;
      CameraManager cm = (CameraManager) Raw.app().getSystemService("camera");
      android.util.Range<Integer> r = cm.getCameraCharacteristics(id).get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
      if (r != null) return r.getUpper();
    } catch (Throwable ignored) {}
    return 3200;
  }
  private static int isoBoostClamp(int boost) {
    try {
      String id = rawBound != null ? rawBound : Caps.cam;
      CameraManager cm = (CameraManager) Raw.app().getSystemService("camera");
      android.util.Range<Integer> r = cm.getCameraCharacteristics(id).get(CameraCharacteristics.CONTROL_POST_RAW_SENSITIVITY_BOOST_RANGE);
      if (r != null) return Math.max(r.getLower(), Math.min(r.getUpper(), boost));
    } catch (Throwable ignored) {}
    return Math.max(100, Math.min(800, boost));
  }
  /** Aplica ISO manual; acima do teto nativo do sensor (3200 em RAW ou 6400 sem RAW), complementa com
   *  CONTROL_POST_RAW_SENSITIVITY_BOOST para atingir ate 8000 (fix220). */
  private static void aplicarIso(CaptureRequest.Builder b, java.util.ArrayList<Object[]> lista, int iso, boolean still) {
    int nativo = isRawActive() ? isoSensorUpper() : Math.max(6400, isoSensorUpper());
    if (iso > nativo && prop("debug.clone.iso8000", 1f) != 0f) {
      int boost = isoBoostClamp(Math.round(100f * iso / Math.max(1, nativo)));
      if (still) {
        fotoSet(b, lista, CaptureRequest.SENSOR_SENSITIVITY, nativo);
        fotoSet(b, lista, CaptureRequest.CONTROL_POST_RAW_SENSITIVITY_BOOST, boost);
        log("iso: pedido=" + iso + " -> sensor=" + nativo + " boost=" + boost + "% (raw=" + isRawActive() + ")");
      } else {
        mset(b, lista, CaptureRequest.SENSOR_SENSITIVITY, nativo);
        mset(b, lista, CaptureRequest.CONTROL_POST_RAW_SENSITIVITY_BOOST, boost);
      }
    } else {
      if (still) fotoSet(b, lista, CaptureRequest.SENSOR_SENSITIVITY, iso);
      else mset(b, lista, CaptureRequest.SENSOR_SENSITIVITY, iso);
    }
  }

  /** Foto sem RAW na traseira com obturador > 1 s: abre sessao padrao (Caps.plain) para o HAL honrar > 1 s. debug.clone.longasemraw=0 desliga. */
  public static boolean longaSemRaw() {
    return Caps.appMode == 0 && !isRawActive() && !"1".equals(camBase()) && !"3".equals(camBase())
        && exposureNs() > 1000000000L && prop("debug.clone.longasemraw", 1f) != 0f;
  }
  private static volatile boolean longaSemRawAtiva;
  private static final Runnable longaSemRawRun = new Runnable() {
    public void run() {
      boolean quer = longaSemRaw();
      if (quer == longaSemRawAtiva) return;
      longaSemRawAtiva = quer;
      log("longa sem raw: sessao -> " + (quer ? "padrao (>1s)" : "normal"));
      if (lastCam instanceof android.app.Activity) {
        if (!smoothReopen(lastCam)) reopenLater(60);
      }
    }
  };
  private static void longaSemRawConfere() {
    if (Caps.appMode != 0 || isRawActive()) { longaSemRawAtiva = false; return; }
    boolean quer = longaSemRaw();
    if (quer == longaSemRawAtiva) { simulBlurH.removeCallbacks(longaSemRawRun); return; }
    simulBlurH.removeCallbacks(longaSemRawRun);
    simulBlurH.postDelayed(longaSemRawRun, 450L);
  }

  /** Maior tempo por quadro na previa, em ns (a regra esta em PreviaTeto.ns). debug.clone.previamax em ms. */
  private static long previaMax() { return PreviaTeto.ns(isRawActive() || Caps.plain, "1".equals(camBase()), prop("debug.clone.previamax", 0f)); }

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

  private static final java.util.HashMap<String, int[]> panoStabCache = new java.util.HashMap<String, int[]>();
  /** Retorna {eisMode, oisMode} suportados pela camera id para estabilizar a Panoramica. */
  private static int[] panoStabCaps(String id) {
    int[] c = panoStabCache.get(id);
    if (c != null) return c;
    int eis = 0, ois = 0;
    try {
      CameraManager cm = (CameraManager) Raw.app().getSystemService("camera");
      CameraCharacteristics ch = cm.getCameraCharacteristics(id);
      int[] em = ch.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES);
      if (em != null) for (int m : em) { if (m == 2) eis = 2; else if (m == 1 && eis == 0) eis = 1; }
      int[] om = ch.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION);
      if (om != null) for (int m : om) if (m == 1) ois = 1;
    } catch (Throwable ignored) {}
    c = new int[] { eis, ois };
    panoStabCache.put(id, c);
    log("panorama: estabilizacao cam=" + id + " eis=" + eis + " ois=" + ois);
    return c;
  }

  /** Panorama: (1) na frontal, intencao de PREVIA para o AE funcionar; (2) na traseira/frontal, nao travar AE no 1o
   *  quadro durante a captura, deixando o usuario tocar para focar/travar se quiser (fix218, debug.clone.panoae=0 volta);
   *  (3) estabilizacao na captura (EIS so na frontal, OIS na traseira; fix221/fix331, debug.clone.panoeis=0 volta). */
  private static void panoFrontAe(CaptureRequest.Builder b) {
    try {
      if (b == null || Caps.appMode != 5) return;
      java.util.ArrayList<Object[]> prev = manualPrev.get();
      if ("1".equals(Caps.cam) && panoOn() && prop("debug.clone.panointent", 1f) != 0f) {
        Integer intent = b.get(CaptureRequest.CONTROL_CAPTURE_INTENT);
        if (intent != null && intent == CaptureRequest.CONTROL_CAPTURE_INTENT_STILL_CAPTURE) {
          if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
          mset(b, prev, CaptureRequest.CONTROL_CAPTURE_INTENT, CaptureRequest.CONTROL_CAPTURE_INTENT_PREVIEW);
        }
      }
      if (prop("debug.clone.panoae", 1f) != 0f && Boolean.TRUE.equals(b.get(CaptureRequest.CONTROL_AE_LOCK))
          && !ToqueExpo.tocado(b.get(CaptureRequest.CONTROL_AE_REGIONS))) {
        if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
        mset(b, prev, CaptureRequest.CONTROL_AE_LOCK, Boolean.FALSE);
      }
      // ótica na traseira: o app deixava desligada no 5x (debug.clone.panoois=0 volta)
      if ("0".equals(Caps.cam) && prop("debug.clone.panoois", 1f) != 0f) {
        if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
        mset(b, prev, CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, Integer.valueOf(1));
      }
      if (prop("debug.clone.panoeis", 1f) != 0f && Caps.cam != null) {
        int[] cap = panoStabCaps(Caps.cam);
        // eletronica so na frontal: na traseira o HAL nao inicia a EIS na lente principal e a camera cai (erro 4)
        boolean frontal = "1".equals(Caps.cam) || "3".equals(Caps.cam);
        int modo = frontal ? cap[0] : (int) prop("debug.clone.panoeisr", 0f);
        if (modo > 0 && cap[0] > 0) {
          if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
          mset(b, prev, CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE, Integer.valueOf(modo));
        } else if (frontal) {
          // fix224: frontal (cam=1) reporta eis=0 na Camera2 padrao; tenta swVideoStabilization (SemCaptureRequest.t0)
          try {
            CaptureRequest.Key<?> sw = semKey("t0");
            if (sw != null) {
              if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
              mset(b, prev, sw, Byte.valueOf((byte) 1));
            }
          } catch (Throwable ignored) {}
        }
        if (cap[1] > 0) {
          if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
          mset(b, prev, CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, Integer.valueOf(1));
        }
      }
    } catch (Throwable t) { log("panorama: ae " + t); }
  }

  private static void manualApply(CaptureRequest.Builder b) {    manualPrev.remove();
    if (b != null && Caps.appMode == 1) {
      android.util.Range<Integer> fps = b.get(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE);
      if (fps != null && fps.getUpper() != videoCadencia) { videoCadencia = fps.getUpper(); estabLentaConfere(); }   // o quadro mudou
    }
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
      boolean slowVid = slowShutterAtivo() && manualNs > quadroNs() && !estabSegura();
      long slowMax = Math.max(quadroNs(), Math.round(prop("debug.clone.slowmaxms", 500f)) * 1_000_000L);
      long teto = Caps.appMode == 1 ? (slowVid ? slowMax : quadroNs()) : previaMax();      // no video: slow shutter so no manual
      if (n > teto) { i = Limites.isoCortado(i, n, teto, (int) isoMax(), Caps.appMode == 1, iso > 0); n = teto; }
      mset(b, prev, CaptureRequest.CONTROL_AE_MODE, aeManual());
      aplicarIso(b, prev, i, false);
      mset(b, prev, CaptureRequest.SENSOR_EXPOSURE_TIME, n);
      if (Caps.appMode == 1) {
        long dur = slowVid ? Math.max(quadroNs(), n) : quadroNs();
        mset(b, prev, CaptureRequest.SENSOR_FRAME_DURATION, dur);
        if (slowVid) {
          int minFps = Math.max(2, (int) (1_000_000_000L / dur));
          mset(b, prev, CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<Integer>(minFps, Math.max(minFps, videoCadencia)));
        }
      }
      troca.manual(n, i, android.os.SystemClock.elapsedRealtime());
      sentNs = n;
    }
    if (ev != null) {      // a barra substitui o seletor de EV; o controle que aparece ao tocar continua somando
      int toque = ToqueExpo.tocado(b.get(CaptureRequest.CONTROL_AE_REGIONS)) ? evToque(ToqueExpo.doToque) : 0;
      mset(b, prev, CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, Math.max(-40, Math.min(40, ev + toque)));
    }
    if (focusMulti == 1 && pos < 0) {        // no Foto o app nao envia o Multiplo sozinho
      try { mset(b, prev, semKey("S"), Integer.valueOf(1)); } catch (Throwable t) { log("manual: multi " + t); }
    }
    try {
      if (pos >= 0) {
        mset(b, prev, CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF);
        // no Foto a camera ignora a focusLensPos: a lente so anda com a distancia em dioptrias (debug.clone.focodist=0 volta ao -1)
        mset(b, prev, CaptureRequest.LENS_FOCUS_DISTANCE, prop("debug.clone.focodist", 1f) == 0f ? -1f : Limites.focoDioptrias(pos, minFocus()));
        mset(b, prev, semKey("E0"), Integer.valueOf(pos));    // posicao no formato Samsung (vale no Pro)
        if (picoSamsung()) {
          mset(b, prev, semKey("w0"), Integer.valueOf(2));   // transientAction=2: pico da Samsung (nao desenha neste aparelho)
          mset(b, prev, semKey("E"), Integer.valueOf(0));    // focusPeakingColor
          mset(b, prev, semKey("F"), Integer.valueOf(1));    // focusPeakingIntensity
        }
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
      if (!manualCam() || exposureNs() <= 0 && isoPedido() <= 0 || PreviaTeto.rawHonra(isRawActive() || Caps.plain, "1".equals(camBase()))) return;
      long ms = PreviaTeto.esperaZslMs(sentNs, troca.desde(android.os.SystemClock.elapsedRealtime()));
      if (ms > 0) { log("manual: espera " + ms + " ms pelos quadros novos"); Thread.sleep(ms); }
    } catch (Throwable t) { log("manual: espera " + t); }
  }

  /** sd/l (botoes de zoom em alta resolucao). debug.clone.chips50=0 volta a lista da Samsung. */
  public static Object chips50(Enum<?>[] botoes, Enum<?>[] todos) {
    return prop("debug.clone.chips50", 1f) == 0f ? botoes : Chips50.completar(botoes, todos);
  }

  /** PreviewManager (vb.c.c), retrato: desce o preview do Foto para abrir espaco na barra de cima. debug.clone.previadesce=px (0 desliga). */
  public static int previaY(int y, int h, int w) {
    return Caps.appMode != 0 ? y : PreviaCalc.y(y, h, w, (int) prop("debug.clone.previadesce", 180f));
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
    return Fusao50.prazo(ms, hi50 && Caps.appMode == 0, rajada50);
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
      aplicarIso(b, prev, i, false);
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
      if (Caps.appMode == 0 || Caps.appMode == 3 || Caps.appMode == 18) Pulso.disparo(lastCam);
      if (prop("debug.clone.reqlog", 0f) >= 2f) reqLog(b);      // diagnostico: o que o pedido da foto leva
      int flash = flashValor();
      if (Caps.appMode == 0 || Caps.appMode == 18) {
        // o pedido da foto e reaproveitado entre disparos: a lanterna posta por nos tem de sair quando desligada
        boolean lanterna = Caps.appMode == 0 ? flash == 3 || Macro.lanterna() : noiteLanterna() > 0;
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
      java.util.ArrayList<Object[]> antes = new java.util.ArrayList<Object[]>();
      if (macro && manualFocus < 0 && prop("debug.clone.macroaf", 0f) == 0f) {   // a foto leva o mesmo foco da previa
        fotoSet(b, antes, CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF);
        fotoSet(b, antes, CaptureRequest.LENS_FOCUS_DISTANCE, Macro.foco(minFoco()));
        fotoGuarda(b, antes);
      }
      noiteLongo(b);
      boolean pro = proCru();
      if (!(pro || manualCam() && (exposureNs() > 0 || isoPedido() > 0))) { if (!hdr50Foto(b, flash)) limitesRaw(b, flash); return; }
      if (pro) { proManual(b, true); return; }
      long[] e = manualExp();
      long n = e[0];
      int i = (int) e[1];
      // fix220: Foto sem RAW em exposicao longa (>1s): zera DS_CONDITION e DS_EXTRA_INFO (senao o HAL MFNR/HDR trava em 1/1s)
      if (Caps.appMode == 0 && !isRawActive() && n > 1000000000L && prop("debug.clone.longasemraw", 1f) != 0f) {
        try {
          CaptureRequest.Key<?> cond = semKey("y"), extra = semKey("x");
          if (cond != null) fotoSet(b, antes, cond, Integer.valueOf(0));
          if (extra != null) fotoSet(b, antes, extra, Integer.valueOf(0));
        } catch (Throwable t) { log("longa sem raw ds: " + t); }
        fotoSet(b, antes, CaptureRequest.SENSOR_FRAME_DURATION, Long.valueOf(n + 33333333L));
      }
      fotoSet(b, antes, CaptureRequest.CONTROL_AE_MODE, aeManual());
      aplicarIso(b, antes, i, true);
      fotoSet(b, antes, CaptureRequest.SENSOR_EXPOSURE_TIME, n);
      fotoSet(b, antes, CaptureRequest.CONTROL_ENABLE_ZSL, Boolean.FALSE);   // com ZSL o driver devolve um quadro da previa
      fotoGuarda(b, antes);
      if (Caps.appMode == 0 && n > 1000000000L) TimerExp.iniciar(lastCam, n / 1000000L);
      if (n > 0 && i > 0) Hdr50Calc.pedido(n, i, (double) n * i);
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
    fotoGuarda(b, antes);
    Hdr50Calc.pedido(e[0], e[1], (double) e[0] * e[1]);
    log("limites com RAW: foto " + (e[0] / 1000000.0) + " ms iso " + e[1] + " (previa " + (seenNs / 1000000.0) + " ms iso " + seenIso + ")");
    reqLog(b);
  }

  // O pedido da foto e reaproveitado entre disparos: o que o manual mudou e desfeito no disparo seguinte.
  private static final java.util.WeakHashMap<CaptureRequest.Builder, java.util.ArrayList<Object[]>> fotoAntes = new java.util.WeakHashMap<CaptureRequest.Builder, java.util.ArrayList<Object[]>>();
  private static void fotoSet(CaptureRequest.Builder b, java.util.ArrayList<Object[]> antes, CaptureRequest.Key k, Object v) {
    try { Object old = b.get(k); b.set(k, v); antes.add(new Object[] { k, old, v }); }
    catch (Throwable t) { log("manual: " + k.getName() + " " + t); }
  }
  private static void fotoGuarda(CaptureRequest.Builder b, java.util.ArrayList<Object[]> antes) {
    java.util.ArrayList<Object[]> v = fotoAntes.get(b);
    if (v == null) fotoAntes.put(b, antes); else if (v != antes) v.addAll(antes);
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

  // ---- AEB (bracketing DNG): atalho nativo da barra do Foto com RAW ligado; abre a tela propria br.clone.Bkt ----
  /** Sensor da lente RAW em uso, no formato da tela de bracketing. */
  private static int aebZoom() { return BktCalc.zoomDaEntrada(Caps.appMode, zoomAtual(), ultimoZoomFoto); }

  private static String bktLente() {
    if ("1".equals(Caps.cam) || "3".equals(Caps.cam)) return "frontal";
    if (Caps.appMode == 3) return BktCalc.lenteDoPro(rawLastLens);
    if (!isRawActive() || Caps.appMode != 0) return BktCalc.lenteDoZoom(aebZoom());
    return rawPhysLens == 1 ? "2" : rawPhysLens == 2 ? "6" : rawPhysLens == 4 ? "7" : "5";
  }

  /** Poe o AEB ao lado do botao RAW, so com o RAW ligado. debug.clone.bkt=0 esconde. */
  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void aebNaBarra(java.util.ArrayList<Object> out) {
    try {
      if (!isRawActive() || prop("debug.clone.bkt", 1f) == 0f) return;
      int raw = -1;
      for (int i = 0; i < out.size(); i++) {
        String n = String.valueOf(out.get(i));
        if (n.equals("CLONE_AEB_MENU")) return;
        if (n.equals("PICTURE_FORMAT_INDICATOR_MENU")) raw = i;
      }
      if (raw >= 0) out.add(raw, Enum.valueOf((Class) Class.forName("l9.j0"), "CLONE_AEB_MENU"));
    } catch (Throwable t) { log("aeb: barra " + t); }
  }

  /** AEB em MAIS (no lugar do Expert RAW, que o clone nao usa). debug.clone.aebmais=0 desliga. */
  private static boolean aebMais() { return prop("debug.clone.aebmais", 1f) != 0f; }
  public static boolean aebMaisEnable(boolean disponivel) { return disponivel || aebMais(); }
  /** Toque num item da grade de MAIS; true = tratado aqui. */
  public static boolean maisClique(Object cam, Object modo) {
    if (!"SHOOTING_MODE_EXPERT_RAW".equals(String.valueOf(modo)) || !aebMais()) return false;
    return aebAbrir(cam);
  }

  static boolean aebAbrir(Object cam) {
    try {
      android.app.Activity a = (android.app.Activity) cam;
      a.overridePendingTransition(0, 0);
      a.startActivity(new android.content.Intent(a, Bkt.class).putExtra("lente", bktLente()).putExtra("zoom", DngFocalCalc.zoomNaPrincipal(Caps.cam, aebZoom())).putExtra("pro", Caps.appMode == 3));
    } catch (Throwable e) { log("aeb: abrir " + e); }
    return true;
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
    if (!"0".equals(camBase()) || prop("debug.clone.iconesbarra", 1f) != 0f) return;   // o icone da barra substitui o botao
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
          // no canto da previa: no canto da tela tampava o primeiro icone da barra (brilho e grade entraram nela)
          android.view.View sv = Histo.previa(a.getWindow().getDecorView());
          if (sv != null && sv.getWidth() > 0) {
            int[] p = new int[2];
            sv.getLocationInWindow(p);
            android.widget.FrameLayout.LayoutParams l = (android.widget.FrameLayout.LayoutParams) t.getLayoutParams();
            int x = Math.max(0, p[0]) + (int) (10 * d), y = Math.max(0, p[1]) + (int) (10 * d);
            if (l.leftMargin != x || l.topMargin != y) { l.leftMargin = x; l.topMargin = y; t.setLayoutParams(l); }
          }
          t.postDelayed(this, 300);
        }});
      } catch (Throwable e) { log("noite: botao " + e); }
    }});
  }

  /** Lanterna no Foto (e no Noturno com lanterna): acesa direto no pedido da previa (desfeito depois de montar). */
  private static void lanternaPrevia(CaptureRequest.Builder b) {
    if (b == null) return;
    boolean luz = Macro.lanterna() || (Caps.appMode == 5 && "0".equals(camBase()) && noitePref("pano_lanterna"));
    if (!(luz || Caps.appMode == 0 && flashValor() == 3 || Caps.appMode == 18 && noiteLanterna() >= 2)) return;
    java.util.ArrayList<Object[]> prev = manualPrev.get();
    if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
    mset(b, prev, CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH);
    Integer ae = b.get(CaptureRequest.CONTROL_AE_MODE);   // com flash automatico a lanterna seria ignorada
    if (luz && ae != null && ae != CaptureRequest.CONTROL_AE_MODE_OFF) mset(b, prev, CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void aeEmpurrao(CaptureRequest.Builder b) {
    if (b == null) return;
    if (Caps.appMode != 0 && Caps.appMode != 1) { EvNegativo.solta(); return; }
    java.util.ArrayList<Object[]> prev = manualPrev.get();
    if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
    AeVigia.aplica(b, prev);
    ToqueExpo.aplica(b, prev);
    frenteEv(b, prev);
    EvNegativo.aplica(b, prev, isoPedido() == 0 && exposureNs() == 0);
  }

  /** Frontal no Foto em cena escura: o app pede o modo de exposicao 104 (o noturno da Samsung), que ignora a
   *  compensacao (medido em 26/12: brilho parado de -3,3 a +4 EV; no modo normal da traseira vai de 20 a 210).
   *  Com EV diferente de zero, barra de EV em uso (mesmo parada no zero) ou ponto tocado, pede o modo normal: assim a
   *  previa nao troca de modo (e engasga) quando a barra passa pelo zero. debug.clone.frenteev=0 volta. */
  private static void frenteEv(CaptureRequest.Builder b, java.util.ArrayList<Object[]> antes) {
    if (!"1".equals(Caps.cam) && !"3".equals(Caps.cam) || prop("debug.clone.frenteev", 1f) == 0f) return;
    Integer m = b.get(CaptureRequest.CONTROL_AE_MODE);
    if (m == null || m != 104) return;
    Integer ev = b.get(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION);
    if ((ev == null || ev == 0) && !((Caps.appMode == 0 || videoBarra()) && manualEv != null)
        && !ToqueExpo.tocado(b.get(CaptureRequest.CONTROL_AE_REGIONS))) return;
    mset(b, antes, CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
  }

  private static void corDeTeste(CaptureRequest.Builder b) {
    java.util.ArrayList<Object[]> prev = manualPrev.get();
    if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
    PerfilCor.video(b, prev);
  }

  static android.app.Activity atividade() {
    Object cam = lastCam;
    return cam instanceof android.app.Activity ? (android.app.Activity) cam : null;
  }

  /** Remonta a previa daqui a 'ms' (usado pela vigia da exposicao; o segundo envio solta o empurrao). */
  static void reenvia(final long ms) {
    final Object cam = lastCam;
    if (!(cam instanceof android.app.Activity)) return;
    ((android.app.Activity) cam).getWindow().getDecorView().postDelayed(() -> {
      if (ms > 0) AeVigia.solta();
      if (!engineApply((android.app.Activity) cam)) log("aevigia: sem motor");
    }, ms);
  }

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
  public static final String CHAVE_LUA = "clone_lua";
  /** Aviso 64 (fix225): noturno automatico (icone de lua) de volta no modo Foto, configuravel em Fotos (padrao ligado).
   *  debug.clone.lua=0 desliga a forca; debug.clone.lua=1 liga a forca; ausente segue a preferencia clone_lua. */
  public static boolean semLua() {
    if (Caps.appMode != 0) return false;
    float p = prop("debug.clone.lua", -1f);
    if (p == 0f) return true;
    if (p > 0f) return false;
    // ultrawide e teles: o noturno do Foto nao grava (e sem o quadro unico o driver cai na 0,6x, 30/12); foto comum
    int z = zoomAtual();
    boolean fora = "0".equals(camBase()) && z > 0 && (z < 1000 || z >= 3000);
    if (fora != luaFora) { luaFora = fora; reverCena(); }
    if (fora) return true;
    return !Pref.ligado(prefs(), CHAVE_LUA, true);
  }
  private static Object luaCena;               // yc/q e o ultimo "cena escura" que o HAL informou
  private static boolean luaVisto;
  private static volatile boolean luaFora;     // lente em que o noturno do Foto nao pode entrar
  public static boolean noite(Object cena, boolean visto) {
    luaCena = cena;
    luaVisto = visto;
    if (visto && semLua()) { log("noite: cena escura ignorada no Foto"); return false; }
    return visto;
  }
  private static Object superCena;             // yc/q e o ultimo pedido de Super Noite ao HAL
  private static boolean superPedido;
  /** yc/q.A: fora da camera principal o Super Noite vai desligado ao HAL, como na lua riscada (30/12). */
  public static boolean superNoite(Object cena, boolean ligar) {
    superCena = cena;
    superPedido = ligar;
    return ligar && !(Caps.appMode == 0 && luaFora);
  }
  /** O HAL so avisa quando a cena muda: ao trocar de lente, repete o ultimo aviso para o filtro valer (30/12). */
  private static void reverCena() {
    final Object cena = luaCena;
    if (cena == null) return;
    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
      try {
        if (superCena != null) superCena.getClass().getMethod("A", boolean.class).invoke(superCena, superPedido);
        cena.getClass().getMethod("d", boolean.class).invoke(cena, luaVisto);
      }
      catch (Throwable t) { log("noite: rever " + t); }
    } }, 300);
  }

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
  public static long dngExtraEv() { return Math.round(prop("debug.clone.dngev", 0f) * 100f) + Hdr50Calc.dngAtual(); }

  /** Dev.match: amostras da busca de ganho na escala da exposicao normal (HDR do 50 MP). */
  public static void hdr50Amostras(float[] s, int n) {
    float k = Hdr50Calc.atual();
    int topo = 0;
    for (int i = 0; i < n; i++) if (s[i] >= 0.98f) topo++;
    if (n > 0 && hi50) log("hdr50: k=" + k + " estourado no sensor=" + (100f * topo / n) + "%");
    Hdr50Calc.teto(Hdr50Calc.amostras(s, n, k));
    float b = 1f;
    if (hi50 && prop("debug.clone.hdr50", 1f) != 0f) {   // toda foto de 50 MP (o 12 MP da Samsung clareia os meios-tons)
      b = prop("debug.clone.hdr50sombra", -1f);
      if (b < 0f) b = Hdr50Calc.forca(s, n);
      log("hdr50: sombras x" + b);
    }
    Hdr50Calc.sombras(b);
  }
  /** Curva final do revelador: a de sempre e, no HDR, as sombras levantadas. */
  public static float hdr50Curva(float x, float g) { return Hdr50Calc.curva(x, g, Hdr50Calc.atual(), Hdr50Calc.teto(), Hdr50Calc.sombras()); }
  /** Dev.match: ganho final (o de uma foto normal vezes o quanto se subexpos). */
  public static float hdr50Ganho(float g) { return Hdr50Calc.ganho(g, Hdr50Calc.atual()); }

  /** 50 MP em cena clara: menos exposicao na foto, o ceu nao estoura; a revelacao devolve as sombras. */
  private static boolean hdr50Foto(CaptureRequest.Builder b, int flash) {
    if (!hi50 || Caps.appMode != 0 || prop("debug.clone.hdr50", 1f) == 0f) return false;
    if (flash == 1 || flash == 2 || flash == 3 || Macro.lanterna() || fotoLonga()) return false;
    double normal = (double) seenNs * seenIso;
    if (normal / 1e9 > prop("debug.clone.hdr50luz", 2f)) return false;   // pouca luz: baixar so traria ruido
    float ev = prop("debug.clone.hdr50ev", termico() >= 2 ? 1f : 1.5f);   // quente sai um quadro so
    long[] e = Hdr50Calc.exposicao(seenNs, seenIso, isoMin(), ev);
    java.util.ArrayList<Object[]> antes = new java.util.ArrayList<Object[]>();
    fotoSet(b, antes, CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
    fotoSet(b, antes, CaptureRequest.SENSOR_SENSITIVITY, (int) e[1]);
    fotoSet(b, antes, CaptureRequest.SENSOR_EXPOSURE_TIME, e[0]);
    fotoSet(b, antes, CaptureRequest.CONTROL_ENABLE_ZSL, Boolean.FALSE);
    fotoGuarda(b, antes);
    Hdr50Calc.pedido(e[0], e[1], normal);
    log("hdr50: foto " + (e[0] / 1000000.0) + " ms iso " + e[1] + " (-" + ev + " EV; previa " + (seenNs / 1000000.0) + " ms iso " + seenIso + ")");
    return true;
  }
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
    longaSemRawConfere();
    estabLentaConfere();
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
        for (int i = 2, n = tabelaObturador().size(); i < n; i++) if (Math.abs(shutterNs(i) - seenNs) < Math.abs(shutterNs(best) - seenNs)) best = i;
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
    String qual = Caps.appMode == 1 && !slowShutterAtivo() ? "PRO_VIDEO" : "PRO";     // fix218: PRO no Video libera slow shutter manual
    Class<?> h1 = Class.forName("te.h1");
    Object pro = null;
    for (Object c : h1.getEnumConstants()) if (((Enum<?>) c).name().equals(qual)) pro = c;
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
  private static int tempoModo = -1;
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
      if (tempoVals == null || tempoModo != Caps.appMode) {
        tempoModo = Caps.appMode;
        tempoMostrado.esquecer();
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
        Monitor.acordar();
      } else if (item == 5) {
        lastVal[5] = (Integer) jeAt("f", step);
        manualKelvin = lastVal[5] * 100;
      } else return;
      Pulso.barraPro(lastCam);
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
      if (item == 2 && (lastVal[2] < 1 || lastVal[2] >= tabelaObturador().size())) {          // partida em 1/60
        int perto = 1;
        for (int i = 2, n = tabelaObturador().size(); i < n; i++) if (Math.abs(shutterNs(i) - 16666667L) < Math.abs(shutterNs(perto) - 16666667L)) perto = i;
        lastVal[2] = perto;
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
        longaSemRawAtiva = false;
        manualIso = 0; manualNs = 0; manualEv = null; manualFocus = -1; manualKelvin = 0;
        lenteEsquecer();
        estabLentaConfere();
      }
      if ((Caps.appMode == 0 || Caps.appMode == 1) && Caps.appMode != barModo) {   // Foto e Video nao herdam o manual um do outro
        boolean havia = barModo >= 0 && (manualIso > 0 || manualNs > 0 || manualEv != null || manualFocus >= 0 || manualKelvin > 0);
        barModo = Caps.appMode;
        lastVal[2] = -1;
        shutterName = null;
        if (havia) { manualIso = 0; manualNs = 0; manualEv = null; manualFocus = -1; manualKelvin = 0; lenteEsquecer(); manualChanged(); }
      }
      proAttach(v);
      proFrente(v);
      proSemHisto(v);
      if (Caps.appMode == 0 || Caps.appMode == 1) seletorRefazer();
      proPlace(a, v);
      if (manualCam()) { proLabels(v); focusUi(v); }
      topSlots(a.getWindow().getDecorView(), manualCam());
      hideQuickEntry(a.getWindow().getDecorView(), manualCam());
      zoomGuard(a.getWindow().getDecorView(), v);
      if (manualCam()) isoFaixa(v);
      // com a roda TOM aberta a barra some, para nao cobrir o painel dela (debug.clone.tomesconde=0 volta)
      android.view.View tom = byId(a.getWindow().getDecorView(), "color_tune_panel");
      boolean tomAberto = tom != null && tom.isShown() && prop("debug.clone.tomesconde", 1f) != 0f;
      int want = manualCam() && barraProVisivel() && !tomAberto ? android.view.View.VISIBLE : android.view.View.GONE;   // icone Controles Pro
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
  private static int barModo = -1;

  private static volatile Object proMgr;
  private static android.graphics.Rect proRect;

  /** Mesma camada em que o app poe a tela de cada modo; ele limpa a camada ao trocar de modo, entao repoe. */
  private static void proAttach(android.view.View v) {
    if (v.getParent() != null || Caps.appMode != 0 && !videoBarra() || proMgr == null) return;
    try {
      android.view.View photo = (android.view.View) dfield(dfield(proMgr, "g"), "a");
      android.view.ViewGroup layer = (android.view.ViewGroup) photo.getParent();
      if (layer == null) return;
      layer.addView(v, new android.view.ViewGroup.LayoutParams(-1, -1));
      proRect = null;
      log("probar: tela reposta");
    } catch (Throwable t) { Log.w("CloneFix", "probar: anexar", t); }
  }

  private static String proCamadas = "";
  /** No Video a tela do modo entra depois da barra e fica por cima dela, comendo o toque: a barra volta para a frente. */
  private static void proFrente(android.view.View v) {
    if (Caps.appMode != 1 || !(v.getParent() instanceof android.view.ViewGroup)) return;
    android.view.ViewGroup g = (android.view.ViewGroup) v.getParent();
    int i = g.indexOfChild(v);
    if (i == g.getChildCount() - 1) return;
    StringBuilder s = new StringBuilder();
    for (int k = i + 1; k < g.getChildCount(); k++) s.append(g.getChildAt(k).getClass().getSimpleName()).append(' ');
    if (!s.toString().equals(proCamadas)) { proCamadas = s.toString(); log("probar: por cima da barra no video: " + proCamadas); }
    v.bringToFront();
  }

  /** A tela do Pro traz o proprio HistogramView, sem motor no Video: uma caixa escura vazia alem do nosso (Histo). */
  private static void proSemHisto(android.view.View v) {
    if (Caps.appMode != 1 || !Histo.vale() || prop("debug.clone.histo", 1f) == 0f) return;
    if ("HistogramView".equals(v.getClass().getSimpleName())) {
      if (v.getTransitionAlpha() != 0f || v.getVisibility() == android.view.View.VISIBLE) {
        v.setTransitionAlpha(0f);
        v.setVisibility(android.view.View.INVISIBLE);   // so transparente ele ficava por cima do nosso e engolia o toque
        log("probar: histograma vazio do Pro escondido");
      }
      return;
    }
    if (v instanceof android.view.ViewGroup)
      for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) proSemHisto(((android.view.ViewGroup) v).getChildAt(i));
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
      lentesDentroResetSePro(a.getWindow().getDecorView());
      posicionarLua(a.getWindow().getDecorView());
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

  private static java.lang.ref.WeakReference<android.view.View> focoAutoBtn = new java.lang.ref.WeakReference<android.view.View>(null);

  /** Mantem o botao do app (AF/MF nativo) de acordo: arrastar o seletor em AF passa o app para Manual. */
  private static void focusUi(android.view.View root) {
    if (manualFocus >= 0 && appFocusType != 1) { appFocusType = 1; focusMenu(root, 1); }
    if (manualFocus < 0) focusTitle(root);
    if (prop("debug.clone.focoauto", 1f) != 0f) hookFocusAutoBtn(root);
  }

  /** Garante que o toque no botao 'A' (left_button) do focus_slider em MF volte para AF sem fechar o slider. */
  private static void hookFocusAutoBtn(final android.view.View root) {
    try {
      android.view.View slider = byId(root, "focus_slider");
      if (slider == null || !slider.isShown()) return;
      final android.view.View btn = byId(slider, "left_button");
      if (btn == null || focoAutoBtn.get() == btn) return;
      focoAutoBtn = new java.lang.ref.WeakReference<android.view.View>(btn);
      android.view.View.OnClickListener orig = null;
      try {
        java.lang.reflect.Method m = android.view.View.class.getDeclaredMethod("getListenerInfo");
        m.setAccessible(true);
        Object info = m.invoke(btn);
        if (info != null) {
          java.lang.reflect.Field f = info.getClass().getDeclaredField("mOnClickListener");
          f.setAccessible(true);
          orig = (android.view.View.OnClickListener) f.get(info);
        }
      } catch (Throwable ignored) {}
      final android.view.View.OnClickListener origFinal = orig;
      btn.setOnClickListener(new android.view.View.OnClickListener() {
        public void onClick(android.view.View v) {
          if (manualFocus >= 0) {
            log("focoauto: toque A em MF -> voltando AF (slider permanece aberto)");
            autoItem(4, root);
            v.postDelayed(new Runnable() {
              public void run() {
                try {
                  btn.setSelected(true);
                  focusTitle(root);
                } catch (Throwable ignored) {}
              }
            }, 220);
            return;
          }
          if (origFinal != null) origFinal.onClick(v);
        }
      });
    } catch (Throwable t) { log("focoauto: hook " + t); }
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
            if (item == 4 && manualFocus < 0 && prop("debug.clone.foco2t", 1f) != 0f) {
              // Em AF, 2 toques no FOCUS alternam AF centro <-> AF multiplo (SUPPORT_OBJECT_TRACKING_AF esta FALSE em Fix.smali:593)
              final int novo = focusMulti == 1 ? 3 : 2;
              log("foco2t: AF " + (novo == 2 ? "multiplo" : "centro"));
              x.postDelayed(() -> {
                if (!focusMenu(root, novo)) focusType(novo);
                root.postDelayed(() -> focusTitle(root), 150);
              }, 100);
            } else {
              x.postDelayed(() -> autoItem(item, root), 120);
            }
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
    Revela.limpar(); longaSemRawAtiva = false; manualIso = 0; manualNs = 0; manualEv = null; manualFocus = -1; manualKelvin = 0; lenteEsquecer(); estabLentaConfere();     // tela nova comeca no automatico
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
        if (!barraProVisivel()) v.setVisibility(android.view.View.GONE);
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

  // ---------- balanco de branco travado durante a gravacao ----------
  public static final String CHAVE_TRAVA_WB = "clone_trava_wb";
  private static final ThreadLocal<Boolean> travaAntes = new ThreadLocal<Boolean>();
  private static android.content.SharedPreferences prefsApp;

  public static android.content.SharedPreferences prefs() {
    if (prefsApp == null) try {
      android.content.Context c = (android.content.Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
      if (c != null) prefsApp = c.getSharedPreferences(c.getPackageName() + "_preferences", 0);
      if (prefsApp != null) {
        Pref.esqueceSePadrao(prefsApp, CHAVE_SO_AF, false);
        Pref.esqueceSePadrao(prefsApp, CHAVE_TRAVA_WB, true);
      }
    } catch (Throwable ignored) {}
    return prefsApp;
  }

  private static long travaLogAt = 0;

  /** So no pedido de GRAVACAO: trava o branco no que a previa ja tinha acertado; desfeito depois do build. */
  private static void travaBranco(CaptureRequest.Builder b) {
    travaAntes.remove();
    if (b == null) return;
    Integer i = b.get(CaptureRequest.CONTROL_CAPTURE_INTENT);
    if (i == null || i.intValue() != CaptureRequest.CONTROL_CAPTURE_INTENT_VIDEO_RECORD) return;
    float pr = prop("debug.clone.travawb", 1f);
    android.content.SharedPreferences p = prefs();
    boolean pref = Pref.ligado(p, CHAVE_TRAVA_WB, true);
    Boolean antes = b.get(CaptureRequest.CONTROL_AWB_LOCK);
    long now = android.os.SystemClock.uptimeMillis();
    boolean vai = pr != 0f && pref;
    if (now - travaLogAt > 2000) {
      travaLogAt = now;
      log("travawb: i=3 prop=" + pr + " pref=" + pref + " antes=" + antes + " -> " + (vai ? "TRUE" : "ignorado"));
    }
    if (!vai) return;
    travaAntes.set(Boolean.valueOf(antes != null && antes.booleanValue()));
    b.set(CaptureRequest.CONTROL_AWB_LOCK, Boolean.TRUE);
  }

  private static void soltaBranco(CaptureRequest.Builder b) {
    Boolean antes = travaAntes.get();
    if (antes == null || b == null) return;
    travaAntes.remove();
    b.set(CaptureRequest.CONTROL_AWB_LOCK, antes);
  }

  private static volatile java.lang.ref.WeakReference<Object> manterOwner = new java.lang.ref.WeakReference<Object>(null);

  /** fix259: aplica os 3 switches locais de "Manter definicoes" UMA VEZ por Activity nova (savedInstanceState==null),
   *  em qualquer modo, com WeakReference propria. Padrao = true (igual hoje). */
  private static void manterAoAbrir(final android.app.Activity a) {
    if (a == null || prop("debug.clone.manter", 1f) == 0f || manterOwner.get() == a) return;
    manterOwner = new java.lang.ref.WeakReference<Object>(a);
    try {
      final android.content.SharedPreferences p = prefs();
      if (p == null) return;
      if (!Pref.ligado(p, CHAVE_MANTER_NOITE, true)) {
        p.edit().putString(CHAVE_NOITE_PERFIL, "0").apply();
        log("manter: perfil Noturno -> Padrao");
      }
      final boolean resetRaw = !Pref.ligado(p, CHAVE_MANTER_RAW, true);
      final boolean resetMov = !Pref.ligado(p, CHAVE_MANTER_MOVIMENTO, true);
      if (!resetRaw && !resetMov) return;
      final Runnable aplicaSt = new Runnable() {
        int tent = 0;
        public void run() {
          Object st = stRef.get();
          if (st == null && tent++ < 15) {
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this, 150);
            return;
          }
          if (st == null) return;
          try {
            if (resetRaw) {
              sset(st, fenum("PICTURE_FORMAT_INDICATOR"), 0);
              log("manter: RAW -> desligado");
            }
            if (resetMov) {
              // Marca que nao foi a pessoa (nao toca clone_mp_quer!) para movimentoPadrao nao travar em "0" para sempre
              p.edit().putString("clone_mp_visto", "raw").apply();
              movimentoTentou = true;   // senao movimentoPadrao religa nesta mesma abertura
              sset(st, fenum("MOTION_PHOTO"), 0);
              qsUpdate("MOTION_PHOTO_SELECT_MENU", 0, false);
              log("manter: foto em movimento -> desligada (clone_mp_visto=raw)");
            }
          } catch (Throwable t) { log("manter: erro st " + t); }
        }
      };
      new android.os.Handler(android.os.Looper.getMainLooper()).post(aplicaSt);
    } catch (Throwable t) { log("manter: erro " + t); }
  }

  private static volatile boolean macroLogged = false;
  static float minFoco() { return prop("debug.clone.macrofoco", minFocus != null && minFocus > 0f ? minFocus : 10f); }
  /** Lanterna ou foco mexidos no controle do Macro: refaz o pedido da previa. */
  static void macroRefaz(android.app.Activity a, boolean foco) {
    if (foco) manualFocus = -1;   // o controle do Macro passa a valer no lugar do AF/MF da barra
    engineApply(a);
  }
  // ---- zoom estilingue (Estilingue.java) ----
  static boolean estiVale() { return (Caps.appMode == 0 || Caps.appMode == 1) && !macro && !recBusy && !rawZoomMode(); }
  static boolean estiFrente() { return "1".equals(Caps.cam) || "3".equals(Caps.cam); }
  /** Vai ao zoom (x1000) pelo mesmo caminho do toque nos botoes: a Samsung troca de lente sozinha. */
  static void irZoom(android.app.Activity a, int v) {
    try {
      zoomAbrirValor = 0;
      semRampaAte = android.os.SystemClock.uptimeMillis() + 120;   // a foto do estilingue cobre: vai direto
      android.view.View zv = findZoomView(a.getWindow().getDecorView());
      if (zv != null) zv.getClass().getMethod("C1", int.class).invoke(zv, v);
    } catch (Throwable t) { log("estilingue: zoom " + t); }
  }

  static int zoomAtual() { Object st = stRef.get(); return st == null ? 0 : tlGet(st, "ZOOM_VALUE", 0); }
  /** Poe o zoom pela ZoomView (o mesmo caminho do toque); false = ainda nao esta na tela. */
  static boolean zoomPara(android.app.Activity a, int v) {
    try {
      android.view.View zv = findZoomView(a.getWindow().getDecorView());
      if (zv == null || !zv.isShown()) return false;
      zv.getClass().getMethod("C1", int.class).invoke(zv, v);
      log("macro: zoom " + v);
      return true;
    } catch (Throwable t) { log("macro: zoom " + t); return true; }
  }
  /** O modo nao tem mais os botoes de desfoque e temperatura: os dois voltam ao neutro. */
  static boolean macroAjustes() {
    try {
      Object st = stRef.get();
      if (st == null) return false;
      Object blur = fenum("FOOD_BLUR_EFFECT"), cor = fenum("FOOD_COLOR_TUNE_VALUE");
      int b = sget(st, blur), c = sget(st, cor);
      log("macro: desfoque=" + b + " temperatura=" + c);
      if (b != 0) sset(st, blur, 0);
      if (c != 4) sset(st, cor, 4);        // 9 posicoes (0 a 8): o meio e o neutro
      return true;
    } catch (Throwable t) { log("macro: ajustes " + t); return true; }
  }
  private static void macroApply(CaptureRequest.Builder b) {
    if (b == null) return;
    boolean on = macro || Caps.appMode == 13 || prop("debug.clone.macro", 0f) != 0f;
    if (!on) { macroLogged = false; return; }
    try {
      probe();
      java.util.ArrayList<Object[]> prev = manualPrev.get();
      if (prev == null) { prev = new java.util.ArrayList<Object[]>(); manualPrev.set(prev); }
      float fd = Macro.foco(minFoco());
      if (prop("debug.clone.macroaf", 0f) == 0f && manualFocus < 0) {
        mset(b, prev, CaptureRequest.CONTROL_AF_MODE, Integer.valueOf(CaptureRequest.CONTROL_AF_MODE_OFF));
        mset(b, prev, CaptureRequest.LENS_FOCUS_DISTANCE, Float.valueOf(fd));
      }
      if (!macroLogged) {
        macroLogged = true;
        log("macro: aplicado cam=" + Caps.cam + " foco=" + fd);
      }
    } catch (Throwable t) { log("macro: apply " + t); }
  }

  private static final ThreadLocal<android.view.Surface> ultraAlvo = new ThreadLocal<android.view.Surface>();
  public static void dualRearBuild(CaptureRequest.Builder b) {
    try {
      dualAddedTargets.remove();
      ultraAlvo.remove();
      applyDual3a(b);
      manualApply(b);
      macroApply(b);
      panoFrontAe(b);
      proManual(b, false);
      lanternaPrevia(b);
      travaBranco(b);
      aeEmpurrao(b);
      corDeTeste(b);
      limitesAuto(b);          // depois do manual: la o AE ja saiu do automatico e nada e imposto
      android.view.Surface uv = UltraViva.alvo(b);
      if (uv != null) ultraAlvo.set(uv);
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
        dualAddedTargets.set(new android.view.Surface[] { addedP, addedR, Simul3.alvo(b), Simul3.alvoPrevia(b) });
      }
      if (intent == null || intent.intValue() != dualLastIntent) {
        dualLastIntent = intent == null ? -1 : intent.intValue();
        log("dualrear: requisicao intent=" + dualLastIntent + (addedR != null ? " -> +B_rec" : ""));
      }
      b.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<Integer>(simulQuadros(), simulQuadros()));
      b.set(CaptureRequest.CONTROL_ZOOM_RATIO, Float.valueOf(1.0f));
    } catch (Throwable t) {
      log("dualrear: dualRearBuild erro " + t);
    }
  }

  public static void dualRearAfterBuild(CaptureRequest.Builder b) {
    try {
      reqLog(b);
      manualRestore(b);
      soltaBranco(b);
      android.view.Surface uv = ultraAlvo.get();
      if (uv != null) { ultraAlvo.remove(); if (b != null) b.removeTarget(uv); }
      android.view.Surface[] arr = dualAddedTargets.get();
      if (arr == null) return;
      dualAddedTargets.remove();
      if (b == null) return;
      if (arr[0] != null) b.removeTarget(arr[0]);
      if (arr[1] != null) b.removeTarget(arr[1]);
      if (arr.length > 2 && arr[2] != null) b.removeTarget(arr[2]);
      if (arr.length > 3 && arr[3] != null) b.removeTarget(arr[3]);
    } catch (Throwable t) {
      log("dualrear: dualRearAfterBuild erro " + t);
    }
  }

  /** CamDeviceImpl, CameraDevice.StateCallback: erro/desconexao e fechamento. */
  public static void camErro() {
    try { UltraViva.erro(); } catch (Throwable t) { log("ultraviva: erro " + t); }
  }
  public static void camFechou() {
    try { UltraViva.fechou(); } catch (Throwable t) { log("ultraviva: fechou " + t); }
    // camera fechada (segundo plano): solta o sensor e as vistas guardadas
    try { Estilingue.sessaoNova(); } catch (Throwable t) { log("estilingue: fechou " + t); }
  }

  static boolean sessaoAceita(android.hardware.camera2.CameraDevice dev, android.hardware.camera2.params.SessionConfiguration sc) {
    try { return dev.isSessionConfigurationSupported(sc); }
    catch (Throwable t) { log("sessao: sem como conferir " + t); return true; }   // a falha ao configurar ainda e tratada
  }

  /** O pedido repetido e remontado (passa de novo pelo dualRearBuild), sem reabrir a camera. */
  static void remontar(android.app.Activity a) {
    if (Caps.appMode != 42 || a == null || a != lastCam) return;
    try { if (!engineApply(a)) log("simul: pedido nao remontado"); }
    catch (Throwable t) { log("simul: remontar " + t); }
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
      UltraViva.soltar();   // qualquer modo: a Surface da sessao anterior nao pode entrar nos pedidos desta
      Estilingue.sessaoNova();   // as vistas guardadas sao de outra sessao
      if (Caps.appMode == 0) return UltraViva.anexar(dev, sc);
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
        long perfilA = 1L;   // o da maior saida de video do A (1 = SDR, 2 = HLG10): a 3a lente grava igual
        for (android.hardware.camera2.params.OutputConfiguration oc : outsA) {
          android.view.Surface s = oc.getSurface();
          int f = (s == null) ? -2 : fmtOf(s);
          android.util.Size z = (s == null) ? null : szOf(s);
          if (f == 34 && oc.getDynamicRangeProfile() != 1L) perfilA = oc.getDynamicRangeProfile();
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
        android.hardware.camera2.params.OutputConfiguration ocC =
            Simul3.saida(dualSubRec == null ? null : szOf(dualSubRec), pA, pB, perfilA, simulQuadros());
        if (ocC != null) { merged.add(ocC); sb.append(" +C"); }
        // previa da 3a lente: mais uma saida, so se a camera aceitar o conjunto; senao a 3a segue so gravando
        android.hardware.camera2.params.OutputConfiguration ocCp = ocC == null ? null : Simul3.saidaPrevia(getDualPhysC());
        if (ocCp != null) { merged.add(ocCp); sb.append(" +Cprev"); }
        final boolean[] comPrevia = { ocCp != null };
        sb.append(" perfil=").append(perfilA);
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
                if (comPrevia[0]) { comPrevia[0] = false; Simul3.previaRecusada(); reopenLater(400); }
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
        if (ocCp != null && prop("debug.clone.simul3prev", 1f) != 2f && !sessaoAceita(dev, nsc)) {   // 2 = nao conferir
          merged.remove(ocCp);
          comPrevia[0] = false;
          Simul3.previaRecusada();
          sb.append(" (previa C recusada)");
          nsc = new android.hardware.camera2.params.SessionConfiguration(sc.getSessionType(), merged, sc.getExecutor(), wrapCb);
          if (sc.getSessionParameters() != null) nsc.setSessionParameters(sc.getSessionParameters());
        }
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
  static volatile long dualSwitchTs = 0L;
  private static final String[] UI_LENS_IDS = { "2", "5", "6", "7", "F" };
  private static final String[] UI_LENS_SHORT = { "0,6x", "1x", "3x", "5x", "Frontal" };

  private static String lensShortLabel(String id) {
    for (int i = 0; i < UI_LENS_IDS.length; i++) {
      if (UI_LENS_IDS[i].equals(id)) return UI_LENS_SHORT[i];
    }
    return "1x";
  }

  private static void applyDualChoice(android.app.Dialog dlg, android.widget.TextView tvSub, String pA, String pB) {
    if (System.currentTimeMillis() - dualSwitchTs < 1000L) return;
    String oldA = getDualPhys(), oldB = getDualPhysB();
    if (pA.equals(oldA) && pB.equals(oldB)) {
      try { if (dlg.isShowing()) dlg.dismiss(); } catch (Throwable ignored) {}
      return;
    }
    dualSwitchTs = System.currentTimeMillis();
    boolean wasDualRear = isDualRear();
    setDualPairPrefs(pA, pB);
    if (lastCam instanceof android.app.Activity && prop("debug.clone.simulmenu", 1f) != 0f) simulAjustarPar((android.app.Activity) lastCam, isDualRear());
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

  // ---- Teste (pedido de 29/12): todas as lentes ao vivo no seletor da Simultanea ----
  // Enquanto o seletor esta aberto a sessao vira 0,6x + frontal e os cartoes sao recortes das duas. So na memoria: as
  // preferencias do par nao mudam. Desligado por padrao (Configuracoes > Modos, ou debug.clone.lentesdual 1/0).
  static final String CHAVE_LENTES_DUAL = "clone_lentes_dual";
  private static String[] provaAntes;            // par e 3a lente de antes; null = fora do teste
  private static int provaVez;                   // cancela uma reabertura de volta que ficou velha

  static boolean provaOpcao() {
    float v = prop("debug.clone.lentesdual", -1f);
    if (v >= 0) return v != 0f;
    android.content.SharedPreferences p = prefs();
    return p != null && Pref.ligado(p, CHAVE_LENTES_DUAL, false);
  }

  static boolean provaAtiva() { return provaAntes != null; }
  private static boolean provaVoltando;          // o par ja voltou na memoria, a sessao ainda e a do teste

  /** wc/e.X1 e id/d.X1 (inicio da gravacao): nao grava com o par do teste; fecha o seletor e o dono toca de novo.
   *  debug.clone.lentesbarra=1 forca a barragem, para conferir no aparelho. */
  public static boolean provaGravando() {
    if (provaAntes == null && !provaVoltando && prop("debug.clone.lentesbarra", 0f) == 0f) return false;
    log("lentesdual: gravacao pedida com o par do teste -> barrada, fecha o seletor");
    new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() { public void run() { SimulSeletor.fechar(); } });
    return true;
  }

  static boolean provaEntrar() {
    String[] antesDeTudo = null;
    try {
      if (!provaOpcao() || Caps.appMode != 42 || recBusy || prop("debug.clone.dualrear", 1f) == 0f) return false;
      String a = getDualPhys(), b = getDualPhysB(), c = getDualPhysC();
      if ("2".equals(a) && "F".equals(b)) return false;            // ja e o par do teste
      if (lastCam instanceof android.app.Activity) {               // formato so de duas traseiras: nao mexe
        int i = simulAtual((android.app.Activity) lastCam);
        if (i >= 0 && "1".equals(SIMUL_FMT[i][2])) return false;
      }
      boolean antes = isDualRear();
      provaVez++;
      antesDeTudo = provaAntes = new String[] { a, b, c };
      dualPhysCache = "2"; dualPhysBCache = "F"; dualPhysCCache = "";
      dualSwitchTs = System.currentTimeMillis();
      log("lentesdual: seletor ao vivo (0,6x + frontal), antes p" + a + " + p" + b);
      provaReabrir(antes);
      return true;
    } catch (Throwable t) {
      log("lentesdual: " + t);
      if (antesDeTudo != null) { provaVoltando = false; provaAntes = null; dualPhysCache = antesDeTudo[0]; dualPhysBCache = antesDeTudo[1]; dualPhysCCache = antesDeTudo[2]; }
      return false;
    }
  }

  /** Volta ao par de antes; a != null grava a escolha feita no seletor (uma reabertura so). */
  static void provaFim(String a, String b, String c) {
    final String[] antes = provaAntes;
    if (antes == null) return;
    provaAntes = null;
    boolean traseiras = isDualRear();
    dualPhysCache = antes[0]; dualPhysBCache = antes[1]; dualPhysCCache = antes[2];
    if (a != null) {
      setDualPairPrefs(a, b);
      dualPhysCCache = c;
      try {
        android.content.Context ctx = Raw.app();
        if (ctx != null) ctx.getSharedPreferences("clone_dual", 0).edit().putString("physC", c).apply();
      } catch (Throwable ignored) { }
      if (lastCam instanceof android.app.Activity && prop("debug.clone.simulmenu", 1f) != 0f) simulAjustarPar((android.app.Activity) lastCam, isDualRear());
    }
    log("lentesdual: fim, par p" + getDualPhys() + " + p" + getDualPhysB());
    final boolean era = traseiras;
    final int vez = ++provaVez;
    provaVoltando = true;
    final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    ui.postDelayed(new Runnable() {
      public void run() {
        if (vez != provaVez) return;
        if (recBusy) { ui.postDelayed(this, 1000L); return; }
        provaVoltando = false;   // fora da tela nao precisa reabrir: a volta ao app ja monta o par certo (conferido em 29/12)
        if (lastCam instanceof android.app.Activity && ((android.app.Activity) lastCam).getWindow().getDecorView().getWindowVisibility() != android.view.View.VISIBLE) return;
        dualSwitchTs = System.currentTimeMillis();
        provaReabrir(era);
      }
    }, Math.max(0L, dualSwitchTs + 1500L - System.currentTimeMillis()));
  }

  private static void provaReabrir(boolean eraTraseiras) {
    boolean topo = eraTraseiras != isDualRear();
    dualReopenPending = topo;
    if (!smoothReopen(lastCam)) { dualReopenPending = false; reopenLater(40); }
    else if (topo) {
      final int vez = provaVez;          // um temporizador velho nao mexe na troca seguinte
      new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
        if (vez == provaVez && dualReopenPending) { dualReopenPending = false; reopenLater(0); }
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
              "Gravação múltipla: apenas Traseira 1x + Frontal (dualphys=0)",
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
      if (prop("debug.clone.simulsel", 1f) != 0f) {
        SimulSeletor.abrir(fAct, curA, curB, rearEnabled, new SimulSeletor.Escolha() {
          public void par(android.app.Dialog dlg, android.widget.TextView sub, String pA, String pB) {
            applyDualChoice(dlg, sub, pA, pB);
          }
          public void terceira(android.app.Dialog dlg, android.widget.TextView sub, String pC) {
            escolherTerceira(dlg, sub, pC);
          }
          public void tudo(android.app.Dialog dlg, android.widget.TextView sub, String pA, String pB, String pC) {
            escolherTudo(dlg, sub, pA, pB, pC);
          }
        });
        log("dualrear: painel de lentes aberto (atual pA=" + curA + " pB=" + curB + ")");
        return true;
      }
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
      tvTitle.setText("Lentes da Gravação múltipla");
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
    Hdr50Calc.dng(0);
    try {
      Long instante = cr == null ? null : cr.get(android.hardware.camera2.CaptureResult.SENSOR_TIMESTAMP);
      if (instante != null) Hdr50Calc.dng(instante);
    } catch (Throwable t) { log("hdr50: dng " + t); }
    PerfilCor.dng(ifd0);   // preto e branco no DNG, se ligado
    Autor.dng(ifd0);       // autor e direitos, se preenchidos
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
    if ((Caps.appMode != 0 && Caps.appMode != 13) || rawphys() == 0f) return false;
    int l = rawPhysLens;
    return l == 1 || l == 2 || l == 3 || (l == 4 && (rawSolo() || rawFisica())) || prop("debug.clone.rawlens", 0f) != 0f || macro || Caps.appMode == 13 || prop("debug.clone.macro", 0f) != 0f;
  }
  /** x8/g.l: com o RAW ligado o arquivo ao lado do DNG continua JPG (pedido do Ique: HEIC so sem RAW). */
  public static boolean rawLigado() { return isRawActive(); }
  private static boolean isRawActive() {
    try {
      Object st = stRef.get();
      if (st != null) return sget(st, fenum("PICTURE_FORMAT_INDICATOR")) != 0;
    } catch (Throwable ignored) {}
    return false;
  }
  static boolean rawZoomMode() {
    if (Caps.appMode != 0 || rawphys() == 0f) return false;
    if ("1".equals(Caps.cam) || "3".equals(Caps.cam)) return false;
    return isRawActive();
  }
  private static void refreshZoomChildren(android.view.View v) {
    if (v == null) return;
    if ("com.sec.android.app.camera.layer.keyscreen.zoom.widget.ZoomLensTextButton".equals(v.getClass().getName())) {
      boolean sel = rawZoomBtnSel(v, v.isSelected());
      if (v.isSelected() != sel) v.setSelected(sel);
      rawZoomBtnText(v);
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
  /** Diagnostico da barra do Noturno (pedido de 27/12): botoes recebidos, camera e rotulo, para conferir no aparelho. */
  private static void logBarraNoite(java.util.List list) {
    try {
      StringBuilder sb = new StringBuilder("noite: barra cam=" + Caps.cam + " rotulo=" + zoomRotulo() + " fusao=" + fusaoAtiva() + " botoes=");
      for (Object o : list) sb.append(dfield(o, "b")).append(' ');
      log(sb.toString().trim());
    } catch (Throwable t) { log("noite: barra " + t); }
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
      if (Caps.appMode == 18) logBarraNoite(list);
      if (!hasBackZoom) return frente() && fusaoAtiva() ? semBotoesDaFusao(list) : list;
      rawZoomOrigList = new java.util.ArrayList(list);
      if (!rawZoomMode()) return comFocalExtra(fusaoAtiva() ? semBotoesDaFusao(list) : list);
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
  private static volatile int focalExtra;
  /** x9.c.a (barra por lente, que marca pelo ID do comando e o botao extra repete um): com o extra na lista, marca pela
   *  faixa de zoom. -1 = sem extra, segue a regra do app. */
  public static int focalSel(Object atual, java.util.List itens, int pos) {
    try {
      if (focalExtra == 0 || prop("debug.clone.focalbarra", 0f) == 0f) return -1;
      int[] v = new int[itens.size()];
      for (int i = 0; i < v.length; i++) v[i] = (Integer) dfield(itens.get(i), "b");
      return EstilingueCalc.marcaFocal(v, pos, focalExtra, (Integer) dfield(atual, "a"), fimDoUltimoBotao(v[v.length - 1]));
    } catch (Throwable t) { log("focalbarra: marca " + t); return -1; }
  }
  /** Prototipo: um botao a mais na barra com a distancia focal debug.clone.focalbarra (mm; 0 = desligado). */
  @SuppressWarnings({"rawtypes", "unchecked"})
  private static java.util.List comFocalExtra(java.util.List list) {
    try {
      int mm = (int) prop("debug.clone.focalbarra", 0f);
      if (mm < 13 || mm > 2300 || macro) return list;
      int z = EstilingueCalc.zoomDeMm(mm);
      focalExtra = z;
      int[] zooms = new int[list.size()];
      for (int i = 0; i < zooms.length; i++) zooms[i] = (Integer) dfield(list.get(i), "b");
      java.lang.reflect.Field f = Caps.class.getDeclaredField("lastMax");
      f.setAccessible(true);
      int pos = EstilingueCalc.posFocal(zooms, z, f.getInt(null));
      if (pos < 0) return list;
      Class<?> j0 = Class.forName("l9.j0");
      String nome = z < 1000 ? "WIDE" : z < 3000 ? "NORMAL" : z < 5000 ? "TELE" : "SECOND_TELE";
      Object item = Class.forName("w9.e").getConstructor(int.class, j0)
          .newInstance(z, Enum.valueOf((Class) j0, "BACK_CAMERA_ZOOM_" + nome));
      java.util.ArrayList out = new java.util.ArrayList(list);
      out.add(pos, item);
      log("focalbarra: " + mm + " mm = " + z + " na posicao " + pos + " de " + java.util.Arrays.toString(zooms));
      return out;
    } catch (Throwable t) { log("focalbarra: " + t); return list; }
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
      if (z9b != null && fusaoTap(z9b)) return true;
      // gravando (video rapido no Foto) o toque na lente nao tem efeito (rawClampZoom segura a atual): trocar reabriria a camera
      if (recBusy) return false;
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
  /** O "x" do botao selecionado e uma imagem a parte (zoom_button_x), que o app nunca esconde. */
  private static void xDoBotao(Object ligacao, boolean mostrar) throws Exception {
    Object x = ligacao == null ? null : dfield(ligacao, "d");
    if (!(x instanceof android.widget.ImageView)) return;
    int v = mostrar ? android.view.View.VISIBLE : android.view.View.GONE;
    if (((android.view.View) x).getVisibility() != v) ((android.view.View) x).setVisibility(v);
  }
  /** Atalhos de zoom da traseira, escolhido em Mais ajustes: 1 = X; 2 = mm (equivalente em 35 mm, com "mm" pequeno
   *  embaixo); 3 = hibrido (X, e mm por 1,2 s no botao escolhido). Sem escolha, vale a chave antiga clone_zoom_mm. */
  private static final java.util.WeakHashMap<Object, Integer> zoomBtns = new java.util.WeakHashMap<Object, Integer>();   // botao -> modo com que foi escrito
  private static int zoomRotulo() {
    android.content.SharedPreferences p = prefs();
    if (p == null || !("0".equals(camBase()) || frente())) return 1;
    try {
      String s = p.getString("clone_zoom_rotulo", null);
      if (s != null) return Integer.parseInt(s);
    } catch (Throwable t) { log("zoom rotulo: " + t); }
    return Pref.ligado(p, "clone_zoom_mm", false) ? 2 : 1;
  }
  /** Voltando das configuracoes o app nao reescreve a barra: quando a janela ganha o foco, reescreve o que mudou. */
  private static final android.view.ViewTreeObserver.OnWindowFocusChangeListener zoomFoco = new android.view.ViewTreeObserver.OnWindowFocusChangeListener() {
    @Override public void onWindowFocusChanged(boolean tem) {
      if (!tem) return;
      Integer quer = Integer.valueOf(zoomRotulo());
      for (Object b : new java.util.ArrayList<Object>(zoomBtns.keySet()))
        if (!quer.equals(zoomBtns.get(b))) reescrever(b);
    }
  };
  private static void reescrever(Object btn) {
    if (btn.getClass().getName().endsWith("ZoomLensNameButton")) { zoomNome(btn); return; }
    try { btn.getClass().getMethod("setText", int.class).invoke(btn, dfield(btn, "q")); }
    catch (Throwable t) { log("zoom mm: " + t); }
  }
  private static final java.util.WeakHashMap<Object, long[]> mmEstado = new java.util.WeakHashMap<Object, long[]>();   // botao -> {zoom, ate quando}
  /** Hibrido: true enquanto este botao, escolhido, deve mostrar mm (1,2 s depois de escolhido ou de mudar o zoom).
   *  Cada botao tem o seu prazo e a sua volta: um botao antigo guardado pelo app nao prende o rotulo de outro. */
  private static boolean piscaMm(Object btn, int z) {
    if (!(btn instanceof android.view.View)) return false;
    android.view.View v = (android.view.View) btn;
    if (!v.isSelected()) { mmEstado.remove(btn); return false; }
    long agora = android.os.SystemClock.uptimeMillis();
    long[] e = mmEstado.get(btn);
    if (e != null && e[0] == z) return agora < e[1];
    mmEstado.put(btn, new long[] { z, agora + 1200 });
    final java.lang.ref.WeakReference<Object> ref = new java.lang.ref.WeakReference<Object>(btn);
    v.postDelayed(new Runnable() { public void run() {
      Object b = ref.get();
      if (b != null) reescrever(b);
    } }, 1250);
    return true;
  }
  private static final int AMARELO = 0xFFFFD500;
  private static final java.util.WeakHashMap<android.widget.TextView, Integer> corDoNome = new java.util.WeakHashMap<android.widget.TextView, Integer>();
  /** Lente escolhida na barra em amarelo. No Foto/Video, o texto e o "x" do estado escolhido so aparecem no botao
   *  escolhido, entao ficam sempre amarelos; os outros botoes seguem com o texto branco deles. */
  private static void amarelo(Object btn) {
    if (prop("debug.clone.zoomamarelo", 1f) == 0f) return;
    try {
      Object k = dfield(btn, "k");
      if (k == null) return;
      Object c = dfield(k, "c"), x = dfield(k, "d");
      if (c instanceof android.widget.TextView) ((android.widget.TextView) c).setTextColor(AMARELO);
      if (x instanceof android.widget.ImageView) ((android.widget.ImageView) x).setColorFilter(AMARELO);
    } catch (Throwable t) { log("zoom amarelo: " + t); }
  }
  /** Nos botoes do Pro o mesmo texto serve aos dois estados: troca a cor conforme a escolha. */
  private static void amareloDoNome(Object btn, Object t) {
    if (!(t instanceof android.widget.TextView) || !(btn instanceof android.view.View)) return;
    if (prop("debug.clone.zoomamarelo", 1f) == 0f) return;
    android.widget.TextView tv = (android.widget.TextView) t;
    Integer base = corDoNome.get(tv);
    if (base == null) { base = Integer.valueOf(tv.getCurrentTextColor()); corDoNome.put(tv, base); }
    tv.setTextColor(((android.view.View) btn).isSelected() ? AMARELO : base.intValue());
  }
  /** Roda de zoom (aviso 23b): o controle que o app abre ao arrastar sobre os botoes, com as marcas curvadas num arco
   *  e esmaecidas nas pontas. O gesto, o toque tatil, os valores e o fechar ao soltar continuam os dele. */
  public static void rodaZoom(Object controle) {
    if (!(controle instanceof android.view.ViewGroup) || prop("debug.clone.rodazoom", 1f) == 0f) return;
    final android.view.ViewGroup s = (android.view.ViewGroup) controle;
    final android.view.ViewTreeObserver.OnPreDrawListener arco = new android.view.ViewTreeObserver.OnPreDrawListener() {
      public boolean onPreDraw() { curvar(s); rodaLimpa(s); return true; }
    };
    s.addOnAttachStateChangeListener(new android.view.View.OnAttachStateChangeListener() {
      public void onViewAttachedToWindow(android.view.View v) { v.getViewTreeObserver().addOnPreDrawListener(arco); }
      public void onViewDetachedFromWindow(android.view.View v) { v.getViewTreeObserver().removeOnPreDrawListener(arco); }
    });
    if (s.isAttachedToWindow()) s.getViewTreeObserver().addOnPreDrawListener(arco);
  }
  /** Roda sem fundo e sem o "X" (avisos 69 e 70); ela fecha sozinha ao soltar. debug.clone.rodafundo = 1 devolve os dois. */
  private static java.lang.ref.WeakReference<android.view.View> rodaCaixa, rodaBotao;
  private static void rodaLimpa(android.view.View controle) {
    try {
      android.view.View caixa = rodaCaixa == null ? null : rodaCaixa.get();
      if (caixa == null || !caixa.isAttachedToWindow()) {
        android.view.ViewParent p = controle.getParent();
        while (p instanceof android.view.View && !p.getClass().getName().endsWith("FloatingContainerWidget")) p = p.getParent();
        if (!(p instanceof android.view.View)) return;
        caixa = (android.view.View) p;
        rodaCaixa = new java.lang.ref.WeakReference<android.view.View>(caixa);
        rodaBotao = null;
      }
      if (prop("debug.clone.rodafundo", 0f) != 0f) return;
      if (caixa.getBackground() != null) caixa.setBackground(null);
      android.view.View x = rodaBotao == null ? null : rodaBotao.get();
      if (x == null) {
        x = botaoDaRoda(caixa);
        if (x != null) rodaBotao = new java.lang.ref.WeakReference<android.view.View>(x);
      }
      if (x != null && x.getVisibility() == android.view.View.VISIBLE) x.setVisibility(android.view.View.INVISIBLE);
    } catch (Throwable t) { log("roda limpa " + t); }
  }
  private static android.view.View botaoDaRoda(android.view.View caixa) throws Exception {
    return (android.view.View) caixa.getClass().getMethod("getRightButton").invoke(caixa);
  }
  private static final Runnable rodaFecha = new Runnable() {
    public void run() {
      try {
        android.view.View caixa = rodaCaixa == null ? null : rodaCaixa.get();
        if (caixa == null || !caixa.isShown()) return;
        android.view.View x = botaoDaRoda(caixa);
        if (x == null) return;
        x.performClick();                                        // o mesmo que o "X" fazia
        log("roda: fechou ao soltar");
      } catch (Throwable t) { log("roda fechar " + t); }
    }
  };
  /** ZoomView.o2/q2: soltar o dedo fecha a roda. debug.clone.rodafecha = espera em ms (500; 0 = como antes). */
  public static void rodaToque(android.view.View zoom, android.view.MotionEvent e) {
    try {
      zoom.removeCallbacks(rodaFecha);
      int a = e.getActionMasked();
      if (a != android.view.MotionEvent.ACTION_UP && a != android.view.MotionEvent.ACTION_CANCEL) return;
      int ms = (int) prop("debug.clone.rodafecha", 500f);
      if (ms > 0) zoom.postDelayed(rodaFecha, ms);
    } catch (Throwable t) { log("roda toque " + t); }
  }
  /** Barra de lentes: sem os atalhos de 30x e 100x que o app poe ao lado da 5x (aviso 68). O 100x fica se o
   *  interruptor "100x" de Atalhos de zoom estiver ligado. debug.clone.barraextra = 1 mostra os dois. */
  public static java.util.List semExtrasDeZoom(java.util.List list) {
    try {
      if (list == null || list.isEmpty() || prop("debug.clone.barraextra", 0f) != 0f) return list;
      java.util.ArrayList<Object> fica = new java.util.ArrayList<Object>(list.size());
      StringBuilder fora = new StringBuilder();
      for (Object o : list) {                                        // tipos de lente: ..._X30, ..._X100
        String nome = o instanceof Enum ? ((Enum<?>) o).name() : "";
        int k = nome.lastIndexOf("_X"), vezes = 0;
        if (k > 0 && nome.substring(k + 2).matches("[0-9]+")) vezes = Integer.parseInt(nome.substring(k + 2));
        if (vezes < 30 || (vezes == 100 && atalho100x())) fica.add(o);
        else fora.append(' ').append(vezes).append('x');
      }
      if (fora.length() == 0) return list;
      log("barra: sem" + fora);
      return fica;
    } catch (Throwable t) { log("barra extra " + t); return list; }
  }
  private static boolean atalho100x() {
    try {
      android.app.Activity a = atividade();
      if (a == null) return false;
      android.os.Bundle b = a.getContentResolver().call(android.net.Uri.parse("content://" + a.getPackageName()
          + ".setting.CameraSettingProvider"), "get", Integer.toString(0x1dcd8058), null);
      return b != null && b.getInt("zoom_x100", 0) != 0;
    } catch (Throwable t) { return false; }
  }
  // comprimento do trilho das marcas e largura da tela, medidos a cada desenho do arco (para o ganho do arraste)
  private static volatile int rodaTrilho, rodaTela;
  private static float rodaGanhoLog;
  private static float rodaGanho() {
    if (rodaTrilho <= 0) {   // primeiro arraste depois de abrir: vale a ultima medida, senao o ganho mudaria no meio do gesto
      android.content.SharedPreferences p = prefs();
      if (p != null) { rodaTela = p.getInt("clone_roda_tela", 0); rodaTrilho = p.getInt("clone_roda_trilho", 0); }
    }
    float k = ZoomCalc.ganho(rodaTrilho, rodaTela, prop("debug.clone.rodaganho", 0f));
    if (Math.abs(k - rodaGanhoLog) > 0.05f) { rodaGanhoLog = k; log("roda zoom: ganho " + k + " trilho " + rodaTrilho + " tela " + rodaTela); }
    return k;
  }
  /** ZoomView.o2: o arraste do dedo desde o toque, ja multiplicado. */
  public static int rodaDelta(int dedo) {
    try { return ZoomCalc.arraste(dedo, rodaGanho()); } catch (Throwable t) { log("roda zoom " + t); return dedo; }
  }
  /** ZoomView.o2: true = arco sem ima (padrao): pula o encaixe nas marcas. */
  public static boolean semIma() {
    try { return prop("debug.clone.rodaima", 0f) <= 0f; } catch (Throwable t) { return false; }
  }

  /** Arraste do arco (a9/g -> v9/i.clArrasto): a camera persegue o dedo com velocidade maxima, para um arraste muito
   *  rapido nao saltar (a 30 quadros/s sobravam poucas imagens de 0,6x a 100x). No arraste normal aplica direto, sem
   *  atraso. debug.clone.zoomrampa = vezes x100 por 33 ms (140 padrao; 0 = sem limite). */
  private static Object rodaObj;
  private static int rodaAlvo, rodaUltimo, rodaModo, rodaPos;
  private static final int[] rodaPassados = new int[6];
  private static long rodaQuando;
  private static boolean rodaCorre, rodaDaFrente;
  private static java.lang.reflect.Method rodaMetodo;
  public static void rodaZoom(Object v9i, int alvo) {
    try {
      if (rodaMetodo == null) rodaMetodo = v9i.getClass().getMethod("clArrasto", int.class);
      rodaObj = v9i; rodaAlvo = alvo;
      if (!rodaCorre) {
        rodaModo = Caps.appMode; rodaDaFrente = frente(); java.util.Arrays.fill(rodaPassados, 0);
        rodaDar(zoomAtual());
      }
    } catch (Throwable t) { rodaParar(); log("roda zoom " + t); }
  }
  private static void rodaDar(int de) throws Exception {
    float max = prop("debug.clone.zoomrampa", 0f) / 100f;
    long agora = android.os.SystemClock.uptimeMillis();
    float dt = Math.max(1f, Math.min(33f, agora - rodaQuando));
    int v = max <= 1f ? rodaAlvo : ZoomCalc.passo(de, rodaAlvo, (float) Math.pow(max, dt / 33f));
    rodaQuando = agora; rodaUltimo = v;
    rodaPassados[rodaPos = (rodaPos + 1) % rodaPassados.length] = v;
    rodaCorre = v != rodaAlvo;
    Object quem = rodaObj;
    if (!rodaCorre) rodaObj = null;                  // chegou: nao segura a activity
    rodaMetodo.invoke(quem, v);
    if (rodaCorre) android.view.Choreographer.getInstance().postFrameCallback(rodaQuadro);
  }
  private static void rodaParar() {
    rodaCorre = false; rodaObj = null;
    try { android.view.Choreographer.getInstance().removeFrameCallback(rodaQuadro); } catch (Throwable t) { log("roda parar " + t); }
  }
  /** Cruzar.passo: zoom que chegou a camera. Se nao saiu do arraste (atalho, pinca, comando), a rampa para. */
  static void rodaVisto(int z) {
    if (!rodaCorre) return;
    for (int p : rodaPassados) if (p == z) return;
    rodaParar();
  }
  private static final android.view.Choreographer.FrameCallback rodaQuadro = new android.view.Choreographer.FrameCallback() {
    public void doFrame(long nanos) {
      try {
        int atual = zoomAtual();
        android.app.Activity a = atividade();
        // troca de modo ou de camera, janela sem foco, ou outro caminho mudou o zoom: larga
        if (rodaObj == null || Caps.appMode != rodaModo || frente() != rodaDaFrente || a == null || !a.hasWindowFocus()
            || (atual > 0 && Math.abs(atual - rodaUltimo) > rodaUltimo / 20)) { rodaParar(); return; }
        rodaDar(rodaUltimo);
      } catch (Throwable t) { rodaParar(); log("roda zoom " + t); }
    }
  };
  /** Para Cruzar: a activity da camera e se a lente em uso e a traseira. */
  static boolean traseira() { return !frente(); }

  /** ZoomView.o2: o tamanho do ima (debug.clone.rodaima, % do original; 0 = sem ima, o padrao). */
  public static int rodaIma(int folga) {
    try { return ZoomCalc.ima(folga, prop("debug.clone.rodaima", 0f)); } catch (Throwable t) { log("roda zoom " + t); return folga; }
  }
  /** ZoomView.o2, ima das marcas principais: a folga, convertida para o dedo. */
  public static int rodaFolga(int noTrilho) {
    try { return ZoomCalc.folga(noTrilho, rodaGanho()); } catch (Throwable t) { log("roda zoom " + t); return noTrilho; }
  }

  /** y9/g.c(int): zoom -> pixel do trilho. debug.clone.zoomgeo=0 volta a conta linear da Samsung. */
  public static int rodaPos(int z, int z0, int z1, int p0, int p1) {
    try { return ZoomCalc.posicao(z, z0, z1, p0, p1, prop("debug.clone.zoomgeo", 1f) != 0f); }
    catch (Throwable t) { log("roda zoom " + t); return p0; }
  }
  /** y9/g.d(int): pixel do trilho -> zoom. debug.clone.rodalog=1 registra cada passo. */
  public static int rodaZoomNa(int p, int p0, int p1, int z0, int z1) {
    try {
      int z = ZoomCalc.zoomNa(p, p0, p1, z0, z1, prop("debug.clone.zoomgeo", 1f) != 0f);
      if (prop("debug.clone.rodalog", 0f) != 0f) log("roda p=" + p + " z=" + z + " trecho " + p0 + ".." + p1 + " " + z0 + ".." + z1);
      return z;
    } catch (Throwable t) { log("roda zoom " + t); return z0; }
  }

  /** ZoomView.H2: rampa do toque num botao de zoom, na curva geometrica (a mesma velocidade aparente de 0,6x a 10x).
   *  debug.clone.zoomsuave: 0 = como antes; 1 (padrao) = so a curva; 2 = tambem a duracao pela distancia e, no lugar
   *  da tabela de passos da Samsung, este animador (para comparar no aparelho). */
  private static long semRampaAte;
  public static void zoomRampa(android.animation.ValueAnimator a, int de, int para) {
    try {
      if (a != null && android.os.SystemClock.uptimeMillis() < semRampaAte) { a.setDuration(1L); return; }
      int modo = recBusy ? 1 : (int) prop("debug.clone.zoomsuave", 2f);   // gravando: como antes, sem quase-salto no video
      if (modo == 0 || a == null || de <= 0 || para <= 0) return;
      a.setEvaluator(new android.animation.TypeEvaluator<Integer>() {
        public Integer evaluate(float t, Integer ini, Integer fim) { return Integer.valueOf(ZoomCalc.rampa(t, ini.intValue(), fim.intValue())); }
      });
      if (modo == 2) {
        int dur = (int) prop("debug.clone.zoomdur", 0f);      // teste (aviso 56): 1 = ir direto ao valor final
        a.setDuration(dur > 0 ? dur : ZoomCalc.duracao(de, para));
        a.setInterpolator(new android.view.animation.PathInterpolator(0.65f, 0f, 0.15f, 1f));   // speed ramp
      }
      log("zoom: rampa " + de + " -> " + para + " modo " + modo);
    } catch (Throwable t) { log("zoom rampa " + t); }
  }
  /** Botoes de lente da barra de zoom (z9/b e filhos): a ativa fica um pouco maior (aviso 62). debug.clone.lentemaior =
   *  escala (1 desliga). */
  public static void lenteSelecionada(android.view.View v, boolean sel) {
    try {
      float e = sel ? prop("debug.clone.lentemaior", 1.12f) : 1f;
      if (e < 1f || e > 1.4f) e = 1f;
      v.animate().scaleX(e).scaleY(e).setDuration(180L)
          .setInterpolator(new android.view.animation.PathInterpolator(0.4f, 0f, 0.2f, 1f)).start();
      // aviso 63: clique leve quando a lente muda (toque ou roda). Nao na montagem da barra. Mais ajustes > Vibracao
      // o app recria os botoes a cada troca e os marca antes de entrarem na tela: decide depois, pela posicao
      if (sel) {
        final android.view.View b = v;
        v.post(new Runnable() {
          public void run() {
            try {
              if (!b.isSelected() || !b.isShown() || !(b.getParent() instanceof android.view.ViewGroup)) return;
              lentesDentro((android.view.View) b.getParent());
              int posicao = b.getLeft(), antes = lentePosicao;            // a lista recicla as vistas: o que vale e o lugar
              lentePosicao = posicao;
              if (antes < 0 || antes == posicao || !Vibra.pode(Vibra.ZOOM)) return;
              boolean foi = b.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK,
                  android.view.HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
              android.util.Log.d("CloneFix", "vibra: lente " + antes + " -> " + posicao + " " + foi);
            } catch (Throwable x) { log("tique " + x); }
          }
        });
      }
    } catch (Throwable t) { log("lente maior " + t); }
  }
  private static int lentePosicao = -1;
  /** Aviso 66 (fix232/fix234): pilula das lentes sobreposta por dentro da borda de baixo da previa (estilo iPhone),
   *  movendo zoom_button_list_layout inteiro (com fundo junto) e respeitando a barra Pro e o seletor Auto/Max do
   *  Noturno. Chave de desligamento: debug.clone.lentesdentro=0 volta a posicao original. */
  private static void lentesDentro(android.view.View lista) {
    try {
      android.content.res.Resources res = lista.getResources();
      String pkg = lista.getContext().getPackageName();
      int idContainer = res.getIdentifier("zoom_button_list_layout", "id", pkg);
      int idBg = res.getIdentifier("zoom_button_list_background_view", "id", pkg);
      int idList = res.getIdentifier("zoom_button_list", "id", pkg);

      // Reseta qualquer translationY antigo na ZoomLensListView para botoes e fundo nunca se separarem.
      android.view.View alvo = null;
      android.view.View cur = lista;
      for (int i = 0; i < 4 && cur != null; i++) {
        if (idList != 0 && cur.getId() == idList && cur.getTranslationY() != 0f) cur.setTranslationY(0f);
        if (idContainer != 0 && cur.getId() == idContainer) { alvo = cur; break; }
        android.view.ViewParent p = cur.getParent();
        cur = (p instanceof android.view.View) ? (android.view.View) p : null;
      }
      if (alvo == null) return;

      boolean ligar = prop("debug.clone.lentesdentro", 1f) != 0f
          && !macro
          && (Caps.appMode == 0 || (Caps.appMode == 1 && prop("debug.clone.lentesdentrovideo", 0f) != 0f));
      if (!ligar) { if (alvo.getTranslationY() != 0f) alvo.setTranslationY(0f); return; }

      android.app.Activity a = atividade();
      if (a == null) return;
      android.view.View decor = a.getWindow().getDecorView();
      if (decor.getWidth() >= decor.getHeight()) { if (alvo.getTranslationY() != 0f) alvo.setTranslationY(0f); return; }
      android.view.SurfaceView sv = Monitor.previa(decor, null);
      if (sv == null || sv.getHeight() < 100 || alvo.getHeight() <= 0) return;

      // Mede a pilula visivel (background view) dentro do container para alinhar certinho com a borda da previa.
      int[] pLoc = new int[2], aLoc = new int[2];
      sv.getLocationOnScreen(pLoc);
      alvo.getLocationOnScreen(aLoc);
      float d = res.getDisplayMetrics().density;
      float curTy = alvo.getTranslationY();
      int rawAlvoTop = Math.round(aLoc[1] - curTy);
      int rawPillTop = rawAlvoTop;
      int rawPillBot = rawAlvoTop + alvo.getHeight();
      android.view.View bg = idBg != 0 ? alvo.findViewById(idBg) : null;
      if (bg != null && bg.getHeight() > 0) {
        int[] gLoc = new int[2];
        bg.getLocationOnScreen(gLoc);
        rawPillTop = Math.round(gLoc[1] - curTy);
        rawPillBot = rawPillTop + bg.getHeight();
      }

      // Evita cobrir a barra Pro (Foto/Video/Pro) ou o seletor Auto/Max do Noturno.
      int idPro = res.getIdentifier("pro_collapsed_item", "id", pkg);
      android.view.View pro = idPro != 0 ? decor.findViewById(idPro) : null;
      if (pro != null && pro.isShown() && pro.getHeight() > 0) {
        if (alvo.getTranslationY() != 0f) {
          alvo.setTranslationY(0f);
          log("lentes dentro: ty=0 (barra Pro visivel)");
        }
        return;
      }
      int idNoite = res.getIdentifier("night_select_time_indicator", "id", pkg);
      android.view.View noite = idNoite != 0 ? decor.findViewById(idNoite) : null;
      if (noite != null && noite.isShown() && noite.getHeight() > 0) {
        if (alvo.getTranslationY() != 0f) {
          alvo.setTranslationY(0f);
          log("lentes dentro: ty=0 (seletor Noturno visivel)");
        }
        return;
      }

      int targetBottom = pLoc[1] + sv.getHeight() - Math.round(10f * d);
      int shift = rawPillBot - targetBottom;
      if (shift > 0 && shift <= Math.round(180f * d)) {
        float ty = -shift;
        if (Math.abs(curTy - ty) > 1f) {
          alvo.setTranslationY(ty);
          log("lentes dentro: ty=" + ty + " rawPillBot=" + rawPillBot + " target=" + targetBottom);
        }
      } else if (curTy != 0f) {
        alvo.setTranslationY(0f);
      }
    } catch (Throwable t) { log("lentes dentro " + t); }
  }
  /** Chamado em proPlace: se a barra Pro aparecer depois de lentesDentro (ex.: 14 ms apos abrir), devolve a pilula. */
  private static void lentesDentroResetSePro(android.view.View decor) {
    try {
      if (decor == null) return;
      android.content.res.Resources res = decor.getResources();
      String pkg = decor.getContext().getPackageName();
      int idContainer = res.getIdentifier("zoom_button_list_layout", "id", pkg);
      if (idContainer == 0) return;
      android.view.View alvo = decor.findViewById(idContainer);
      if (alvo == null || alvo.getTranslationY() == 0f) return;
      int idPro = res.getIdentifier("pro_collapsed_item", "id", pkg);
      android.view.View pro = idPro != 0 ? decor.findViewById(idPro) : null;
      if (pro != null && pro.isShown() && pro.getHeight() > 0) {
        alvo.setTranslationY(0f);
        log("lentes dentro: ty=0 (barra Pro apareceu)");
      }
    } catch (Throwable t) { }
  }
  /** fix239: evita que a lua do Foto (photo_night_button, [1208,1951][1400,2143]) cubra o WB da barra Pro
   *  ([955,1995][1260,2091]). Sobe a lua para 8dp acima da barra Pro quando ambas estao visiveis.
   *  Chave de desligamento: debug.clone.luapos=0. */
  private static void posicionarLua(android.view.View decor) {
    try {
      if (decor == null) return;
      android.content.res.Resources res = decor.getResources();
      String pkg = decor.getContext().getPackageName();
      int idLua = res.getIdentifier("photo_night_button", "id", pkg);
      if (idLua == 0) return;
      android.view.View lua = decor.findViewById(idLua);
      if (lua == null) return;
      if (prop("debug.clone.luapos", 1f) == 0f || decor.getWidth() >= decor.getHeight()) {
        if (lua.getTranslationY() != 0f) lua.setTranslationY(0f);
        return;
      }
      int idPro = res.getIdentifier("pro_collapsed_item", "id", pkg);
      android.view.View pro = idPro != 0 ? decor.findViewById(idPro) : null;
      if (lua.isShown() && lua.getHeight() > 0 && pro != null && pro.isShown() && pro.getHeight() > 0) {
        int[] lLoc = new int[2], pLoc = new int[2];
        lua.getLocationOnScreen(lLoc);
        pro.getLocationOnScreen(pLoc);
        float d = res.getDisplayMetrics().density;
        float curTy = lua.getTranslationY();
        int rawLuaBot = Math.round(lLoc[1] - curTy) + lua.getHeight();
        int targetBot = pLoc[1] - Math.round(8f * d);
        int shift = rawLuaBot - targetBot;
        if (shift > 0 && shift <= Math.round(140f * d)) {
          float ty = -shift;
          if (Math.abs(curTy - ty) > 1f) {
            lua.setTranslationY(ty);
            log("lua: pos ty=" + ty + " proTop=" + pLoc[1] + " rawBot=" + rawLuaBot);
          }
        }
      } else if (lua.getTranslationY() != 0f) {
        lua.setTranslationY(0f);
      }
    } catch (Throwable t) { }
  }
  private static float gestoModoX0, gestoModoY0;
  private static boolean gestoModoAtivo, gestoModoVertical;
  /** Aviso 65 item 2 (fix246): chamado em ShootingModeListView.dispatchTouchEvent SEM substituir o OnTouchListener
   *  da Samsung (m9/f). Retorno: 0 = repassar ao super; 1 = acabou de virar vertical (cancelar super + consumir);
   *  2 = consumir. Chave de desligamento: debug.clone.gestomodo=0. */
  public static int gestoModoDispatch(android.view.View v, android.view.MotionEvent ev) {
    try {
      if (v == null || ev == null || prop("debug.clone.gestomodo", 1f) == 0f) return 0;
      if (Caps.appMode != 0 && Caps.appMode != 1) { gestoModoAtivo = false; gestoModoVertical = false; return 0; }
      int act = ev.getActionMasked();
      if (act == android.view.MotionEvent.ACTION_DOWN) {
        gestoModoX0 = ev.getRawX();
        gestoModoY0 = ev.getRawY();
        gestoModoAtivo = true;
        gestoModoVertical = false;
        return 0;
      }
      if (act == android.view.MotionEvent.ACTION_POINTER_DOWN || act == android.view.MotionEvent.ACTION_CANCEL) {
        gestoModoAtivo = false;
        gestoModoVertical = false;
        return 0;
      }
      if (!gestoModoAtivo) return 0;
      float dx = ev.getRawX() - gestoModoX0;
      float dy = ev.getRawY() - gestoModoY0;
      float slop = android.view.ViewConfiguration.get(v.getContext()).getScaledTouchSlop();
      if (!gestoModoVertical && act == android.view.MotionEvent.ACTION_MOVE) {
        if (Math.abs(dy) > slop && Math.abs(dy) > Math.abs(dx) * 1.5f) {
          gestoModoVertical = true;
          android.view.ViewParent vp = v.getParent();
          if (vp != null) vp.requestDisallowInterceptTouchEvent(true);
          return 1;
        }
        return 0;
      }
      if (gestoModoVertical) {
        if (act == android.view.MotionEvent.ACTION_UP) {
          gestoModoAtivo = false;
          gestoModoVertical = false;
          float minDy = Math.max(slop, 24f * v.getResources().getDisplayMetrics().density);
          if (Math.abs(dy) >= minDy && Math.abs(dy) > Math.abs(dx) * 1.5f) {
            boolean abrir = dy < 0f;
            if (abrir != barraProVisivel()) {
              Pref.grava(prefs(), "clone_barra_pro", abrir, true);
              mostrarBarraPro(abrir);
              icone("CLONE_BARRAPRO_MENU", abrir);
              if (Vibra.pode(Vibra.BOTOES)) {
                v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK,
                    android.view.HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
              }
              log("gesto modo: barraPro -> " + abrir + " dy=" + Math.round(dy));
            }
          }
        }
        return 2;
      }
      if (act == android.view.MotionEvent.ACTION_UP) gestoModoAtivo = false;
    } catch (Throwable t) {
      gestoModoAtivo = false;
      gestoModoVertical = false;
      log("gesto modo " + t);
    }
    return 0;
  }
  /** ZoomView.H2: true = usar a tabela de passos da Samsung. */
  public static boolean zoomTabela(boolean temSuave) { return temSuave && (recBusy || (int) prop("debug.clone.zoomsuave", 2f) != 2); }

  private static void curvar(android.view.ViewGroup s) {
    try {
      if (!s.isShown() || s.getChildCount() == 0 || !(s.getChildAt(0) instanceof android.view.ViewGroup)) return;
      android.view.ViewGroup marcas = (android.view.ViewGroup) s.getChildAt(0);
      int largura = s.getResources().getDisplayMetrics().widthPixels;
      float dp = s.getResources().getDisplayMetrics().density;
      // a meia largura visivel e quanto as pontas descem (debug.clone.rodameio em % da tela, rodafundo em dp). A caixa
      // arredondada corta o que passa dela: as marcas e o ponteiro sobem rodasobe dp para o arco caber.
      float meio = largura * prop("debug.clone.rodameio", 44f) / 100f, fundo = prop("debug.clone.rodafundo", 26f) * dp;
      float sobe = prop("debug.clone.rodasobe", 10f) * dp;
      android.view.View ponteiro = s.getRootView().findViewById(
          s.getResources().getIdentifier("slider_center_bar", "id", s.getContext().getPackageName()));
      if (ponteiro != null && Math.abs(ponteiro.getTranslationY() + sobe) > 0.5f) ponteiro.setTranslationY(-sobe);
      float raio = (meio * meio + fundo * fundo) / (2f * fundo);
      int n = marcas.getChildCount();
      if (n > 1) {
        int trilho = Math.abs(marcas.getChildAt(n - 1).getRight() - marcas.getChildAt(0).getLeft());
        if (trilho > 0 && (trilho != rodaTrilho || largura != rodaTela)) {
          rodaTela = largura;
          rodaTrilho = trilho;
          android.content.SharedPreferences p = prefs();
          if (p != null) p.edit().putInt("clone_roda_tela", largura).putInt("clone_roda_trilho", trilho).apply();
        }
      }
      int[] em = new int[2];
      marcas.getLocationInWindow(em);
      float base = em[0] - marcas.getScrollX();
      for (int i = 0; i < marcas.getChildCount(); i++) {
        android.view.View m = marcas.getChildAt(i);
        float dx = base + m.getLeft() + m.getWidth() / 2f - largura / 2f;
        float d = Math.max(-meio, Math.min(meio, dx));
        float y = raio - (float) Math.sqrt(raio * raio - d * d) - sobe;
        float giro = (float) Math.toDegrees(Math.asin(d / raio));
        // somem em degrade nas pontas: sem o corte dos conteineres, passariam da faixa
        float alfa = Math.max(0f, Math.min(1f, 1f - (Math.abs(dx) - meio * 0.6f) / (meio * 0.55f)));
        if (Math.abs(m.getTranslationY() - y) > 0.5f) m.setTranslationY(y);
        if (Math.abs(m.getRotation() - giro) > 0.2f) m.setRotation(giro);
        if (Math.abs(m.getAlpha() - alfa) > 0.02f) m.setAlpha(alfa);
      }
      // as pontas do arco passam da faixa das marcas: nenhum contendor acima pode cortar
      android.view.ViewParent p = marcas;
      for (int k = 0; k < 6 && p instanceof android.view.ViewGroup; k++, p = p.getParent()) {
        android.view.ViewGroup g = (android.view.ViewGroup) p;
        if (g.getClipChildren()) { g.setClipChildren(false); g.setClipToPadding(false); g.invalidate(); }
      }
    } catch (Throwable t) { log("roda zoom: " + t); }
  }
  private static void registrar(Object btn, int modo) {
    zoomBtns.put(btn, Integer.valueOf(modo));
    if (btn instanceof android.view.View) {
      android.view.ViewTreeObserver o = ((android.view.View) btn).getViewTreeObserver();
      o.removeOnWindowFocusChangeListener(zoomFoco);
      o.addOnWindowFocusChangeListener(zoomFoco);
    }
  }
  /** "13" com "mm" pequeno embaixo, ou "0,6x" / "1x". */
  private static CharSequence rotuloZoom(int z, boolean emMm) {
    if (!emMm) return z == 600 ? "0,6x" : (z / 1000) + "x";
    String n = String.valueOf(z == 600 ? 13 : (int) Math.round(z * (frente() ? 25 : 23) / 1000.0));   // 1x = 23 mm (frontal 25 mm)
    android.text.SpannableStringBuilder s = new android.text.SpannableStringBuilder(n + "\nmm");
    s.setSpan(new android.text.style.RelativeSizeSpan(0.6f), n.length(), s.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    return s;
  }
  private static final java.util.WeakHashMap<android.widget.TextView, int[]> antesDoMm = new java.util.WeakHashMap<android.widget.TextView, int[]>();   // {gravidade, folga de fonte}
  /** Em mm, o texto do botao escolhido e o dos outros ficam iguais: no centro e sem folga de fonte
   *  (o do escolhido vinha so com gravidade vertical, e o "mm" saia torto). Em X, volta ao que o app tinha. */
  private static void escrever(Object t, CharSequence texto, boolean emMm) {
    if (!(t instanceof android.widget.TextView)) return;
    android.widget.TextView tv = (android.widget.TextView) t;
    int[] antes = antesDoMm.get(tv);
    if (emMm) {
      if (antes == null) antesDoMm.put(tv, new int[] { tv.getGravity(), tv.getIncludeFontPadding() ? 1 : 0 });
      tv.setGravity(android.view.Gravity.CENTER);
      tv.setIncludeFontPadding(false);
      tv.setSingleLine(false);
    } else if (antes != null) {
      tv.setGravity(antes[0]);
      tv.setIncludeFontPadding(antes[1] != 0);
      antesDoMm.remove(tv);
    }
    tv.setLineSpacing(0f, emMm ? 0.82f : 1f);
    if (texto != null) tv.setText(texto);
  }
  private static boolean zoomMm(Object btn) throws Exception {
    int modo = zoomRotulo();
    registrar(btn, modo);
    Object q = dfield(btn, "q"), k = dfield(btn, "k");   // q = o zoom que o botao esta mostrando
    int z = q instanceof Integer ? ((Integer) q).intValue() : 0;
    if (z <= 0 || k == null) return false;
    boolean emMm = modo == 2 || modo == 3 && piscaMm(btn, z);
    CharSequence mm = emMm ? rotuloZoom(z, true) : null;
    for (String campo : new String[] {"c", "g"}) escrever(dfield(k, campo), mm, emMm);
    if (!emMm) return false;
    xDoBotao(k, false);
    return true;
  }
  /** Lente de cada botao UW/W/T/ST, como zoom x1000; 0 = outro botao. */
  private static int lenteDoComando(String cmd) {
    if ("BACK_CAMERA_PRO_LENS_TYPE_WIDE".equals(cmd)) return 600;
    if ("BACK_CAMERA_PRO_LENS_TYPE_NORMAL".equals(cmd)) return 1000;
    if ("BACK_CAMERA_PRO_LENS_TYPE_TELE".equals(cmd)) return 3000;
    if ("BACK_CAMERA_PRO_LENS_TYPE_SECOND_TELE".equals(cmd)) return 5000;
    return 0;
  }
  /** ZoomLensNameButton (Pro e Video Pro): no lugar de UW/W/T/ST, a distancia focal como na barra do Foto. */
  public static void zoomNome(Object btn) {
    try {
      if (btn == null || !"0".equals(Caps.cam) || prop("debug.clone.focalpro", 1f) == 0f) return;
      int z = lenteDoComando(String.valueOf(btn.getClass().getMethod("getCommandId").invoke(btn)));
      Object h = z == 0 ? null : dfield(btn, "h");
      Object t = h == null ? null : dfield(h, "b");
      if (t == null) return;
      int modo = zoomRotulo();
      registrar(btn, modo);
      boolean emMm = modo == 2 || modo == 3 && piscaMm(btn, z);
      escrever(t, rotuloZoom(z, emMm), emMm);
      amareloDoNome(btn, t);
    } catch (Throwable t) { log("zoom nome: " + t); }
  }
  public static void rawZoomBtnText(Object btn) {
    try {
      if (btn == null) return;
      amarelo(btn);
      if (!rawZoomMode()) { if (!zoomMm(btn)) xDoBotao(dfield(btn, "k"), true); return; }
      int z = lenteDoComando(String.valueOf(btn.getClass().getMethod("getCommandId").invoke(btn)));
      Object k = z == 0 ? null : dfield(btn, "k");
      if (k == null) return;
      int modo = zoomRotulo();
      registrar(btn, modo);
      boolean emMm = modo == 2 || modo == 3 && piscaMm(btn, z);
      CharSequence lbl = rotuloZoom(z, emMm);
      for (String campo : new String[] {"c", "g"}) escrever(dfield(k, campo), lbl, emMm);
      xDoBotao(k, false);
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
    v = Macro.minimo(v);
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
  /** Com RAW ligado a previa nao tem HDR e o controle de exposicao do toque reage demais: vale a metade. Na frontal
   *  nao: com a metade, o -EV (manual ou do toque) nao escurece o bastante (26/12). */
  public static int evToque(int v) {
    if (frontal()) return Math.max(-40, Math.min(40, v));
    return Caps.appMode == 0 && isRawActive() ? v / 2 : v;
  }
  private static boolean frontal() { return "1".equals(Caps.cam) || "3".equals(Caps.cam); }
  /** Controle que aparece ao tocar: na frontal vale o dobro, porque de -2 a +2 EV nao escurecia o bastante (26/12).
   *  debug.clone.toquedobro=0 volta ao normal. */
  public static int toqueDobro(int v) {
    int r = frontal() && prop("debug.clone.toquedobro", 1f) != 0f ? 2 * v : v;
    ToqueExpo.doToque = r;
    return r;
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
      if (!(rawPhysActive() || rawZoomMode() || fotoLonga()) || reqOpts == null) return;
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
  /** Teste da cor da 5x no Noturno: debug.clone.noite5tam=4080 pede 4080x3060; noite5fmt=12 (RAW12) ou 32 (RAW_SENSOR). */
  @SuppressWarnings({"rawtypes", "unchecked"})
  private static Object noiteConfig5x(Object c) {
    try {
      int tam = (int) prop("debug.clone.noite5tam", 0f), fmt = (int) prop("debug.clone.noite5fmt", 0f);
      if (tam == 0 && fmt == 0) return c;
      Class<?> spmC = Class.forName("com.samsung.android.camera.core2.container.SensorPixelMode");
      Class<?> fmtC = Class.forName("com.samsung.android.camera.core2.util.SemImageFormat");
      Class<?> scC = Class.forName("com.samsung.android.camera.core2.container.SecStreamConfig");
      return scC.getConstructor(int.class, android.util.Size.class, spmC, fmtC).newInstance(7,
          tam == 4080 ? new android.util.Size(4080, 3060) : new android.util.Size(4000, 3000), Enum.valueOf((Class) spmC, "MODE_DEFAULT"),
          Enum.valueOf((Class) fmtC, fmt == 12 ? "RAW12" : fmt == 32 ? "RAW_SENSOR" : "RAW10"));
    } catch (Throwable t) { log("noite 5x: " + t); return c; }
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  public static java.util.List rawPhysList(Object cap, java.util.List list) {
    try {
      int primeiro = Caps.appMode == 18 && "0".equals(Caps.cam) ? vagaPara(sensorAtual) : 0;
      noiteVaga = 0;   // so vale depois de achar a saida na lista
      if (primeiro == 0) noiteReabriuPara = -1;
      if (primeiro != 0 && list != null) {
        java.util.ArrayList ordem = new java.util.ArrayList(list);
        for (int i = 0; i < ordem.size(); i++) {
          Object c = ordem.get(i);
          if (c.getClass().getField("a").getInt(c) != primeiro) continue;
          ordem.remove(i);
          if (primeiro == 7) c = noiteConfig5x(c);
          ordem.add(0, c);
          log("noite raw: saida " + primeiro + " na primeira vaga: " + c);
          noiteVaga = primeiro; noiteReabriuPara = -1;
          return ordem;
        }
      }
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
      boolean isMacro = Caps.appMode == 13 || "SHOOTING_MODE_FOOD".equals(String.valueOf(modeCmd)) || macro || prop("debug.clone.macro", 0f) != 0f;
      if (((Caps.appMode == 0 && "SHOOTING_MODE_PHOTO".equals(String.valueOf(modeCmd))) || isMacro)
          && ("BACK_SEAMLESS_ZOOM".equals(orig) || "BACK_NORMAL".equals(orig) || "BACK".equals(orig) || "BACK_WIDE".equals(orig))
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
        if (isMacro) lens = 1;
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
