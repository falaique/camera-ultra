package br.clone;

import android.app.Activity;
import android.graphics.RectF;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.TotalCaptureResult;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Abertura e distancia focal ao vivo no Foto, logo abaixo do histograma, com os mesmos numeros do EXIF da foto.
 *  A camera informa os dois em cada quadro da previa, inclusive com zoom digital. debug.clone.lenteinfo=0 desliga. */
public final class LenteInfo {
  private LenteInfo() {}

  private static final Handler ui = new Handler(Looper.getMainLooper());
  private static volatile TextView vista;
  private static volatile String texto = "";
  private static View histograma;      // tem o quadro aberto e o botao fechado: o texto encosta no que aparece
  private static int giro;
  private static String visto = "";
  // uma entrada por lente ({linha, hora}); na gravacao dupla os quadros das duas chegam aqui alternados
  private static final java.util.TreeMap<String, Object[]> lentes = new java.util.TreeMap<String, Object[]>();
  private static final LenteCalc.Alternancia alternancia = new LenteCalc.Alternancia();
  private static final java.util.HashMap<String, Boolean> frente = new java.util.HashMap<String, Boolean>();

  static volatile int mm100Agora;   // lente que esta entregando a previa (o estilingue espera a troca)
  static volatile int mmReal;       // focal equivalente do quadro (o CONTROL_ZOOM_RATIO vem sempre 1,0 no S25)
  static volatile long exposicaoMudouEm;
  private static double exposicaoBase;

  private static volatile String formatoAgora = "";
  private static volatile int estado;   // painel do Video: 0 completo, 1 so tamanho e fps, 2 desligado (alvo discreto)
  private static final String ESTADO = "clone_visor_estado";

  private static boolean video() { return Caps.appMode == 1; }

  private static void lerEstado() {
    android.content.SharedPreferences p = Fx.prefs();
    Object g = p == null ? null : p.getAll().get(ESTADO);
    try { estado = g == null ? 0 : Integer.parseInt(String.valueOf(g)) % 3; } catch (NumberFormatException x) { estado = 0; }
  }

  /** Toque no painel do Video: completo, simplificado, desligado; lembrado. */
  private static void proximo() {
    estado = (estado + 1) % 3;
    android.content.SharedPreferences p = Fx.prefs();
    if (p != null) p.edit().putString(ESTADO, String.valueOf(estado)).apply();
    log("painel do video: " + estado);
    modo();
    escrever();
  }

  /** Thread da camera, a cada quadro da previa. */
  static synchronized void quadro(TotalCaptureResult r) {
    try { Float lf = r.get(CaptureResult.LENS_FOCAL_LENGTH); if (lf != null) mm100Agora = Math.round(lf * 100f); } catch (Throwable t) {}
    try {
      int eq = informado(r); mmReal = eq > 0 ? Limites.equivalente35(mm100Agora, eq) : 0;
      Long te = r.get(CaptureResult.SENSOR_EXPOSURE_TIME); Integer iso = r.get(CaptureResult.SENSOR_SENSITIVITY);
      if (te != null && iso != null) {
        double ev = (double) te * iso;
        if (Math.abs(ev - exposicaoBase) > 0.08 * exposicaoBase) { exposicaoBase = ev; exposicaoMudouEm = android.os.SystemClock.uptimeMillis(); }
      }
    } catch (Throwable t) {}
    if (vista == null) return;
    long agora = android.os.SystemClock.uptimeMillis();
    try {
      Float mm = r.get(CaptureResult.LENS_FOCAL_LENGTH), ab = r.get(CaptureResult.LENS_APERTURE), z = r.get(CaptureResult.CONTROL_ZOOM_RATIO);
      int mm100 = mm == null ? 0 : Math.round(mm * 100f), informado = informado(r);
      String id = r.getCameraId(), chave = id + ":" + mm100;
      boolean dupla = alternancia.quadro(chave, agora) && Fx.prop("debug.clone.lentedupla", 1f) != 0f;
      Object[] antes = lentes.get(chave);
      if (antes != null && agora - (Long) antes[1] < 80) return;
      boolean frontal = dupla ? frontal(id) : !"0".equals(Fx.camBase());
      int focal = LenteCalc.focal(mm100, informado, z == null ? 0f : z, frontal);
      String l = LenteCalc.texto(ab == null ? 0f : ab, focal), f = Caps.appMode == 1 ? Gravando.comTempo(Fx.visorFormato()) : "";
      String rot = Fx.prop("debug.clone.recorte", 1f) == 0f ? ""
          : Fx.macro && !frontal && Fx.prop("debug.clone.macrorotulo", 1f) != 0f ? LenteCalc.rotuloMacro(focal) : LenteCalc.rotulo(mm100, focal, frontal);   // 0 desliga
      if (!rot.isEmpty()) l = l.isEmpty() ? rot : l + "\n" + rot;
      boolean semLente = !Pref.ligado(Fx.prefs(), "clone_visor_lente", true);   // Mais ajustes > Zoom > Visor de lente
      lentes.put(chave, new Object[] { LenteCalc.texto(ab == null ? 0f : ab, focal).replace('\n', ' '), agora });
      if (dupla) {   // as duas, uma por linha, em ordem fixa
        StringBuilder duas = new StringBuilder();
        for (java.util.Iterator<Object[]> i = lentes.values().iterator(); i.hasNext(); ) {
          Object[] o = i.next();
          if (agora - (Long) o[1] > 1000) i.remove();
          else duas.append(duas.length() > 0 ? "\n" : "").append(o[0]);
        }
        l = duas.toString();
      }
      if (semLente) l = "";                                                     // o formato do Video fica
      final String t = f.isEmpty() ? l : l.isEmpty() ? f : f + "\n" + l;
      if (Fx.prop("debug.clone.reqlog", 0f) != 0f) {
        String s = "mm=" + mm + " abertura=" + ab + " equiv=" + informado + " zoom=" + z
            + " fisica=" + r.get(CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID) + " -> " + t.replace('\n', ' ');
        if (!s.equals(visto)) { visto = s; log(s); }
      }
      formatoAgora = f;
      if (t.equals(texto)) return;
      texto = t;
      ui.post(new Runnable() { public void run() { escrever(); } });
    } catch (Throwable t) { log("quadro " + t); }
  }

  private static boolean frontal(String id) {
    Boolean b = frente.get(id);
    if (b == null) try {
      android.hardware.camera2.CameraManager m = (android.hardware.camera2.CameraManager) vista.getContext().getSystemService("camera");
      b = Integer.valueOf(0).equals(m.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.LENS_FACING));
      frente.put(id, b);
    } catch (Throwable t) { log("frente " + id + " " + t); return false; }
    return b;
  }

  private static CaptureResult.Key<Integer> chave;
  private static boolean semChave;
  /** O equivalente a 35 mm que a camera poe no EXIF (SemCaptureResult.p1 = focalLengthIn35mmFilm). */
  @SuppressWarnings("unchecked")
  static int informado(TotalCaptureResult r) {
    if (semChave) return 0;
    try {
      if (chave == null) chave = (CaptureResult.Key<Integer>) Class.forName("com.samsung.android.camera.core2.local.vendorkey.SemCaptureResult").getField("p1").get(null);
      Integer v = r.get(chave);
      return v == null ? 0 : v;
    } catch (Throwable t) { semChave = true; log("sem o equivalente da camera: " + t); return 0; }
  }

  /** Junto com o histograma (thread principal). */
  private static ViewTreeObserver.OnPreDrawListener submenu, segue;
  private static final int[] onde = new int[2];
  private static long lugar;

  /** O app muda o quadro do histograma de lugar (virar o aparelho, por exemplo) sem mexer no texto: vai atras. */
  private static void seguir(final TextView v) {
    lugar = 0;
    segue = new ViewTreeObserver.OnPreDrawListener() {
      public boolean onPreDraw() {
        View h = histograma;
        if (h == null) return true;
        View c = filho(h, "histogram");
        if (c == null || c.getVisibility() != View.VISIBLE) c = filho(h, "histogram_indicator_bg");
        if (c == null) return true;
        c.getLocationInWindow(onde);
        long agora = (((long) onde[0] << 40) ^ ((long) onde[1] << 24) ^ ((long) c.getWidth() << 12) ^ c.getHeight()) + 1;
        if (agora != lugar) { lugar = agora; posicionar(); }
        return true;
      }
    };
    v.getViewTreeObserver().addOnPreDrawListener(segue);
  }

  /** O submenu de um botao da barra (temporizador, gravacao dupla...) abre por baixo desta camada: o texto some
   *  enquanto ele esta aberto. */
  private static void cederAoSubmenu(Activity a, final TextView v) {
    final View area = a.findViewById(a.getResources().getIdentifier("quick_setting_indicator_sub_list_area", "id", a.getPackageName()));
    final int lista = a.getResources().getIdentifier("quick_setting_indicator_sub_list", "id", a.getPackageName());
    if (area == null || lista == 0) return;
    submenu = new ViewTreeObserver.OnPreDrawListener() {
      public boolean onPreDraw() {
        View x = area.findViewById(lista);
        float quer = x != null && x.isShown() ? 0f : 1f;
        if (v.getAlpha() != quer) v.setAlpha(quer);
        if (v.isClickable() != (quer == 1f && video())) v.setClickable(quer == 1f && video());
        return true;
      }
    };
    v.getViewTreeObserver().addOnPreDrawListener(submenu);
  }

  static void por(Activity a, ViewGroup camada, View quadroDoHistograma, int giroAtual) {
    tirar();
    if (Fx.prop("debug.clone.lenteinfo", 1f) == 0f) return;
    TextView v = new TextView(a) {
      @Override protected void onWindowVisibilityChanged(int x) { super.onWindowVisibilityChanged(x); naTela = x == View.VISIBLE; som(); }
    };
    v.setGravity(Gravity.CENTER);
    v.setTextColor(0xFFFCFCFC);
    v.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
    v.setIncludeFontPadding(false);
    v.setTypeface(android.graphics.Typeface.create("sec-600", android.graphics.Typeface.NORMAL));
    float d = a.getResources().getDisplayMetrics().density;
    v.setPadding(Math.round(5 * d), Math.round(3 * d), Math.round(5 * d), Math.round(3 * d));
    int fundo = a.getResources().getIdentifier("indicator_item_background", "drawable", a.getPackageName());
    if (fundo != 0) v.setBackgroundResource(fundo);
    v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    v.setVisibility(View.INVISIBLE);
    v.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
      public void onLayoutChange(View x, int l, int t, int r, int b, int ol, int ot, int or, int ob) { posicionar(); }
    });
    camada.addView(v, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));
    vista = v;
    cederAoSubmenu(a, v);
    seguir(v);
    naTela = true;
    modo();
    histograma = quadroDoHistograma;
    giro = giroAtual;
    escrever();
  }

  private static VisorAudio audio;
  private static boolean naTela;
  /** No Video entra o monitor de audio embaixo do texto; no Foto sai (thread principal). debug.clone.visoraudio=0 desliga. */
  static void modo() {
    TextView v = vista;
    if (v == null) return;
    lerEstado();
    if (video()) v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { proximo(); } });
    else { v.setOnClickListener(null); v.setClickable(false); }
    boolean quer = video() && estado == 0 && Fx.prop("debug.clone.visoraudio", 1f) != 0f;
    if (quer && audio == null) {
      float d = v.getResources().getDisplayMetrics().density;
      audio = new VisorAudio(d);
      v.setCompoundDrawablePadding(Math.round(2 * d));
      v.setCompoundDrawables(null, null, null, audio);
    } else if (!quer && audio != null) {
      audio.desligar();
      audio = null;
      v.setCompoundDrawables(null, null, null, null);
    }
    som();
  }
  private static void som() {
    VisorAudio x = audio;
    if (x == null) return;
    if (naTela && vista != null) x.ligar(); else x.desligar();
  }
  static void tirar() {
    if (audio != null) { audio.desligar(); audio = null; }
    TextView v = vista;
    vista = null;
    histograma = null;
    if (v != null && submenu != null) v.getViewTreeObserver().removeOnPreDrawListener(submenu);
    if (v != null && segue != null) v.getViewTreeObserver().removeOnPreDrawListener(segue);
    submenu = segue = null;
    if (v != null && v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
    synchronized (LenteInfo.class) { lentes.clear(); }
  }

  static void girar(int g) {
    giro = g;
    posicionar();
    ui.postDelayed(new Runnable() { public void run() { posicionar(); } }, 350);   // o quadro do app termina de girar depois
  }

  private static void escrever() {
    TextView v = vista;
    if (v == null) return;
    String t = texto;
    int ve = video() ? estado : 0;
    if (ve == 1) t = VisorCalc.curto(formatoAgora);
    if (ve == 2 || ve == 1 && t.isEmpty()) t = "\u24d8";   // desligado: so um alvo discreto para religar
    v.setTextColor(ve == 2 ? 0x80FCFCFC : 0xFFFCFCFC);
    android.text.SpannableString s = new android.text.SpannableString(t);
    int i = t.indexOf(LenteCalc.DIGITAL), tipo = i;
    for (String x : new String[] {"ÓTICO NATIVO", "RECORTE ÓTICO"}) if (tipo < 0) tipo = t.indexOf(x);
    if (tipo >= 0) s.setSpan(new android.text.style.RelativeSizeSpan(0.82f), tipo, t.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);   // o tipo de zoom em letra menor
    if (i >= 0) s.setSpan(new android.text.style.ForegroundColorSpan(0xFFFFC800), i, t.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);   // digital em amarelo, para saltar aos olhos
    v.setText(s);
    v.setVisibility(t.isEmpty() || texto.isEmpty() && ve == 0 ? View.INVISIBLE : View.VISIBLE);
    posicionar();
  }

  /** Encosta o texto no quadro (aberto) ou no botao (fechado) do histograma. */
  static void posicionar() {
    TextView v = vista;
    View h = histograma;
    if (v == null || h == null || v.getWidth() == 0) return;
    View c = filho(h, "histogram");
    if (c == null || c.getVisibility() != View.VISIBLE) c = filho(h, "histogram_indicator_bg");
    if (c == null || c.getWidth() == 0) return;
    RectF r = new RectF(0, 0, c.getWidth(), c.getHeight());
    for (View p = c; p != null && p != v.getParent(); p = p.getParent() instanceof View ? (View) p.getParent() : null) {
      p.getMatrix().mapRect(r);
      r.offset(p.getLeft(), p.getTop());
    }
    float d = v.getResources().getDisplayMetrics().density;
    afastarDoBrilho(h, c, r, 4 * d);
    float[] p = LenteCalc.canto(v.getWidth(), v.getHeight(), giro, r.left, r.top, r.right, r.bottom, 4 * d);
    v.setX(p[0]);
    v.setY(p[1]);
    v.setRotation(giro);
  }

  /** Deitado, o quadro do app desce pela mesma coluna do sol do brilho e encostava nele: desliza o quadro para longe. */
  private static void afastarDoBrilho(View h, View c, RectF r, float folga) {
    float antes = h.getTranslationY(), novo = 0f;
    View sol = Brilho.botao();
    if (giro % 180 != 0 && sol != null && sol.getWidth() > 0 && sol.getParent() == h.getParent()) {
      float base = r.bottom - antes, topo = r.top - antes;   // onde o quadro estaria sem o deslize
      if (r.left < sol.getRight() && r.right > sol.getLeft() && topo < sol.getTop() && base + folga > sol.getTop())
        novo = sol.getTop() - folga - base;
    }
    if (Math.abs(novo - antes) > 0.5f) h.setTranslationY(novo);
    r.offset(0f, h.getTranslationY() - antes);
  }

  private static View filho(View h, String nome) {
    return h.findViewById(h.getResources().getIdentifier(nome, "id", h.getContext().getPackageName()));
  }

  private static void log(String s) { Log.i("CloneFix", "lenteinfo: " + s); }
}
