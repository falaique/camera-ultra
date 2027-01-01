package br.clone;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;

/**
 * Zoom estilingue: um botao no lugar da barra de zoom. Arrastando, so uma moldura encolhe sobre a previa;
 * ao soltar, uma foto da previa "voa" ate o corte (com borrao) enquanto a camera aplica o zoom por baixo.
 * Ajuste "Zoom estilingue" (desligado por padrao); debug.clone.estilingue: 0 = nunca, 2 = forcar ligado.
 */
public final class Estilingue {
  private static final String[] ESCONDE = {"zoom_button_list_layout", "slider_layout", "shortcut_list", "zoom_text_view"};
  private static final Handler UI = new Handler(Looper.getMainLooper());
  private static final int AMARELO = 0xFFFFD500, VOO_MS = 600, VOO_TROCA_MS = 1100, SOME_MS = 220, ESPERA_MAX_MS = 1400, RASTROS = 12;   // trocando de lente o borrao dura mais

  private static Activity dono;
  private static Botao botao;
  private static View barreira, chipsGuardado;
  private static final View[] alvos = new View[4];
  private static Moldura moldura;
  private static Voo voo;
  private static boolean ligado, escondendo;
  private static Bitmap previsao, reserva;
  private static long previsaoEm, pedidoEm;
  private static boolean copiando;
  private static int previsaoZoom = 1000;   // zoom do que esta NA COPIA (acima de 15x ela e mais aberta que a tela)
  private static String ultDescarte = "";   // log do motivo so quando muda
  private static long mudouEm;
  private static boolean rodando;
  private static int copias;   // quadros ao vivo aceitos (diagnostico no log)
  // memoria da vista aberta: o "fora da moldura" ao abrir o zoom (foto parada; lentes continuam no padrao)
  private static Bitmap longe;
  private static int longeZoom;
  private static long longeEm;
  private static boolean longeFrente;
  private static int longeModo;
  private static long tentativaEm;
  private static final long LONGE_VALE_MS = 30000;
  private static final int[] OTICAS = {600, 1000, 3000, 5000}, OTICAS_FRENTE = {1000};

  private static final int[] MEIAS_FRENTE = {2000};
  private static int[] minhas;   // as distancias escolhidas nas Configuracoes (chave clone_focais)
  static void relerFocais() { minhas = null; }
  private static int[] focais() {
    if (minhas == null) {
      android.content.SharedPreferences p = Fx.prefs();
      Object v = p == null || Fx.prop("debug.clone.focais", 1f) == 0f ? null : p.getAll().get("clone_focais");
      minhas = EstilingueCalc.focais(v == null ? "" : String.valueOf(v));
    }
    return minhas;
  }
  private static final int[] PARADAS = {600, 1000, 3000, 5000, 10000}, PARADAS_FRENTE = {1000, 2000};   // 16 18 28 35 46 120 180 230 mm
  private static int[] meias() { return Fx.estiFrente() ? MEIAS_FRENTE : EstilingueCalc.semLentes(focais()); }
  private static int[] oticas() { return Fx.estiFrente() ? OTICAS_FRENTE : OTICAS; }
  private static String mm(int z) { return EstilingueCalc.mm(z, Fx.estiFrente()) + " mm"; }

  // ultimo quadro da ultrawide (copia feita em 600), em slot proprio: vistas mais fechadas nao o substituem.
  // debug.clone.uvmemoria=0 volta ao de antes. Toda vista guardada some se o aparelho virar ou andar, ou com sessao nova.
  private static Bitmap uw;
  private static int uwZoom, uwModo, uwSessao, longeSessao;
  private static long uwEm;
  private static String uwCam;
  private static float[] uwDir, longeDir, agoraDir;
  private static volatile int sessao;
  private static android.hardware.SensorManager sensores;
  private static android.hardware.SensorEventListener ouvinte;
  private static final long UW_VALE_MS = 5 * 60 * 1000;
  private static final float GIRO_MAX = 12f, SACODE_MAX = 3.5f;   // graus; m/s2

  private static boolean uwMem() { return Fx.prop("debug.clone.uvmemoria", 1f) != 0f; }

  private static boolean uwVale() {
    return uw != null && uwDir != null && uwMem() && !Fx.estiFrente() && uwSessao == sessao && uwModo == Caps.appMode
        && String.valueOf(Caps.cam).equals(uwCam) && android.os.SystemClock.uptimeMillis() - uwEm < UW_VALE_MS;
  }

  private static boolean longeVale() {
    return longe != null && longeFrente == Fx.estiFrente() && longeModo == Caps.appMode && android.os.SystemClock.uptimeMillis() - longeEm < LONGE_VALE_MS
        && (!uwMem() || longeDir != null && longeSessao == sessao);
  }

  private static Bitmap memoria() { return uwVale() ? uw : longeVale() ? longe : null; }

  private static int memoriaZoom() { return uwVale() ? uwZoom : longeZoom; }

  private static Bitmap copia(Bitmap dest, Bitmap b) {
    if (dest == null || dest.getWidth() != b.getWidth() || dest.getHeight() != b.getHeight()) return b.copy(Bitmap.Config.ARGB_8888, true);
    new Canvas(dest).drawBitmap(b, 0, 0, null);
    return dest;
  }

  /** dir = orientacao no pedido da copia; chegou = lente e zoom ja estavam na tela. */
  private static void lembrar(Bitmap b, int z, float[] dir, boolean chegou) {
    if (z <= 0) return;
    if (chegou && z <= 610 && dir != null && uwMem() && !Fx.estiFrente()) {
      uw = copia(uw, b);
      uwZoom = z; uwEm = android.os.SystemClock.uptimeMillis(); uwModo = Caps.appMode; uwSessao = sessao; uwCam = String.valueOf(Caps.cam); uwDir = dir;
    }
    if (!EstilingueCalc.trocaMemoria(longeVale(), z, longeZoom)) return;   // ja ha uma mais aberta
    longe = copia(longe, b);
    longeZoom = z; longeEm = android.os.SystemClock.uptimeMillis(); longeFrente = Fx.estiFrente(); longeModo = Caps.appMode;
    longeSessao = sessao; longeDir = dir;
  }

  private static void esquecer() { uw = null; uwDir = null; longe = null; longeDir = null; longeEm = 0; }

  /** Orientacao (sem bussola) e aceleracao enquanto ha vista guardada. Sem sensor, nada e mostrado (uvmemoria=1). */
  private static void ouvir() {
    if (ouvinte != null || dono == null) return;
    sensores = (android.hardware.SensorManager) dono.getSystemService(Context.SENSOR_SERVICE);
    if (sensores == null) return;
    android.hardware.Sensor giro = sensores.getDefaultSensor(android.hardware.Sensor.TYPE_GAME_ROTATION_VECTOR),
        acel = sensores.getDefaultSensor(android.hardware.Sensor.TYPE_LINEAR_ACCELERATION);
    if (giro == null) return;
    ouvinte = new android.hardware.SensorEventListener() {
      public void onSensorChanged(android.hardware.SensorEvent e) {
        float[] v = e.values;
        if (e.sensor.getType() == android.hardware.Sensor.TYPE_LINEAR_ACCELERATION) {
          if (v[0] * v[0] + v[1] * v[1] + v[2] * v[2] > SACODE_MAX * SACODE_MAX) esquecer();   // andou
          return;
        }
        float[] q = new float[4];
        android.hardware.SensorManager.getQuaternionFromVector(q, v);
        agoraDir = q;
        if (uwDir != null && EstilingueCalc.angulo(uwDir, q) > GIRO_MAX) { uw = null; uwDir = null; }
        if (longeDir != null && uwMem() && EstilingueCalc.angulo(longeDir, q) > GIRO_MAX) { longe = null; longeDir = null; longeEm = 0; }
      }
      public void onAccuracyChanged(android.hardware.Sensor s, int a) {}
    };
    sensores.registerListener(ouvinte, giro, android.hardware.SensorManager.SENSOR_DELAY_UI, UI);
    if (acel != null) sensores.registerListener(ouvinte, acel, android.hardware.SensorManager.SENSOR_DELAY_UI, UI);
  }

  /** Sem sensor ligado nao da para saber se o aparelho virou: tudo que foi guardado sai junto. */
  private static void surdo() {
    if (ouvinte != null && sensores != null) sensores.unregisterListener(ouvinte);
    ouvinte = null; agoraDir = null;
    esquecer();
  }

  /** Fx, a cada sessao de camera nova (outra camera, outro modo, volta do segundo plano). */
  static void sessaoNova() {
    sessao++;
    UI.post(new Runnable() { public void run() { if (uwMem()) surdo(); } });
  }

  /** Quartos de volta da tela. A copia da previa vem em pe (como a lente entrega): com a tela deitada, gira no desenho.
   *  debug.clone.estigiro=0 volta ao desenho sem giro. */
  private static int giroTela() {
    android.view.Display d = dono == null ? null : dono.getDisplay();
    return d == null || Fx.prop("debug.clone.estigiro", 1f) == 0f ? 0 : d.getRotation();
  }

  private static void girado(Canvas c, Bitmap b, RectF r, Paint p) {
    int rot = giroTela();
    if (rot == 0) { c.drawBitmap(b, null, r, p); return; }
    float[] q = EstilingueCalc.antesDoGiro(rot, r.left, r.top, r.right, r.bottom);
    c.save();
    c.rotate(-90f * rot, r.centerX(), r.centerY());
    c.drawBitmap(b, null, new RectF(q[0], q[1], q[2], q[3]), p);
    c.restore();
  }

  /** Desenha uma imagem feita em zoomImagem numa tela que representa zoomTela. */
  private static void quadro(Canvas c, Bitmap b, int zoomImagem, int zoomTela, int w, int h, Paint p, RectF r) {
    float[] q = EstilingueCalc.dentro(zoomImagem, zoomTela, w, h);
    r.set(q[0], q[1], q[2], q[3]);
    girado(c, b, r, p);
  }
  private static ViewTreeObserver.OnPreDrawListener vigia;

  private Estilingue() {}

  static void conferir(Activity a) {
    try {
      int p = (int) Fx.prop("debug.clone.estilingue", 1f);
      ligado = p == 2 || (p != 0 && Pref.ligado(Fx.prefs(), "clone_estilingue", false));
      if (dono != a) { tirar(); dono = a; }
      if (ligado && vigia == null) {
        vigia = new ViewTreeObserver.OnPreDrawListener() {
          public boolean onPreDraw() {
            try { acompanhar(); } catch (Throwable t) { Fx.log("estilingue: " + t); }
            return true;
          }
        };
        a.getWindow().getDecorView().getViewTreeObserver().addOnPreDrawListener(vigia);
        Fx.log("estilingue: ligado");
      }
      if (!ligado) tirar(); else acompanhar();
    } catch (Throwable t) { Fx.log("estilingue: " + t); }
  }

  private static View achar(int i) {
    View v = alvos[i];
    if (v != null && v.isAttachedToWindow()) return v;
    int id = dono.getResources().getIdentifier(ESCONDE[i], "id", dono.getPackageName());
    return alvos[i] = id == 0 ? null : dono.findViewById(id);
  }

  /** A barra e tudo acima dela aparecem na tela? (o "esconder controles" zera o alpha de um pai) */
  private static boolean aparece(View chips) {
    if (!chips.isShown() || chips.getAlpha() <= 0.5f || chips.getHeight() <= 0) return false;
    for (Object p = chips.getParent(); p instanceof View; p = ((View) p).getParent())
      if (((View) p).getAlpha() <= 0.5f || ((View) p).getTransitionAlpha() <= 0.5f) return false;
    return true;
  }

  /** Camada onde a ZoomView vive: o botao fica ali, abaixo dos menus e popups da camera. */
  private static ViewGroup camada(View chips) {
    for (Object p = chips.getParent(); p instanceof View; p = ((View) p).getParent())
      if (p.getClass().getName().endsWith(".ZoomView")) {
        Object pai = ((View) p).getParent();
        return pai instanceof ViewGroup ? (ViewGroup) pai : null;
      }
    return null;
  }

  private static void colocar(View v, ViewGroup pai, int x, int y, int w, int h) {
    if (v.getParent() != pai) { remover(v); pai.addView(v, new ViewGroup.LayoutParams(w, h)); }
    ViewGroup.LayoutParams lp = v.getLayoutParams();
    if (lp.width != w || lp.height != h) { lp.width = w; lp.height = h; v.setLayoutParams(lp); }
    if (v.getX() != x) v.setX(x);
    if (v.getY() != y) v.setY(y);
    if (v.getVisibility() != View.VISIBLE) v.setVisibility(View.VISIBLE);
  }

  private static boolean deitado() {
    View d = dono.getWindow().getDecorView();
    return d.getWidth() > d.getHeight();
  }

  private static long assinada() {
    return ((long) Fx.zoomAtual() * 100000 + LenteInfo.mm100Agora) * 31 + Caps.appMode * 7 + String.valueOf(Caps.cam).hashCode();
  }

  private static long vistaChave;
  private static String ultMotivo = "";

  /** Camera, modo, lente ou zoom mudaram: a previa na tela ainda pode ser a antiga por um instante. */
  private static void vigiarMudanca() {
    long k = assinada();
    if (k != vistaChave) { vistaChave = k; mudouEm = android.os.SystemClock.uptimeMillis(); }
  }

  private static void descarte(String motivo, String detalhe) {
    if (motivo.equals(ultDescarte)) return;
    ultDescarte = motivo;
    Fx.log("estilingue: quadro descartado: " + motivo + " " + detalhe);
  }

  /** Lugar na janela sem a ampliacao da propria view (acima de 15x a previa e ampliada), com o giro da camada. */
  private static RectF lugar(View v) {
    if (!(v.getParent() instanceof View)) return Desvia.naTela(v);
    View pai = (View) v.getParent();
    android.graphics.Matrix m = new android.graphics.Matrix();
    pai.transformMatrixToGlobal(m);
    RectF r = new RectF(v.getLeft(), v.getTop(), v.getRight(), v.getBottom());
    r.offset(-pai.getScrollX(), -pai.getScrollY());
    m.mapRect(r);
    return r;
  }

  /** Camera, modo ou zoom mudados por outro caminho durante o voo: a imagem antiga sai na hora. */
  private static void conferirVoo() {
    Voo v = voo;
    if (v == null) return;
    int z = Fx.zoomAtual();
    boolean outro = v.modo != Caps.appMode || !String.valueOf(v.cam).equals(String.valueOf(Caps.cam)) || !Fx.estiVale()
        || v.aplicado > 0 && android.os.SystemClock.uptimeMillis() - v.aplicado > 500 && z > 0 && Math.abs(z - v.para) > v.para * 0.03f;
    if (outro) { remover(v); voo = null; Fx.log("estilingue: voo cancelado, zoom " + z + " modo " + Caps.appMode); }
  }

  /** Enquanto a barra de zoom da Samsung apareceria: esconde-a e poe o botao na borda de baixo da previa. */
  private static void acompanhar() {
    if (dono == null) return;
    vigiarMudanca();
    conferirVoo();
    android.view.Display tela = dono.getDisplay();
    if (tela != null) UltraViva.giroTela = tela.getRotation() * 90;
    View chips = achar(0);
    boolean puxando = botao != null && botao.puxando;
    SurfaceView svPre = ligado && Fx.estiVale() ? Monitor.previa(dono.getWindow().getDecorView(), null) : null;
    ViewGroup pai = ligado && chips != null && aparece(chips) ? camada(chips) : null;
    // deitado a camada do app e a de retrato girada: o botao vai direto na janela, em pe e sem girar
    if (svPre != null && deitado() && (pai != null || !Esconde.ligado())) pai = (ViewGroup) dono.getWindow().getDecorView();
    SurfaceView sv = pai != null ? svPre : null;
    if (sv == null) {
      String mot = "lig=" + ligado + " vale=" + Fx.estiVale() + " mode=" + Caps.appMode + " chips=" + (chips != null) + " ap=" + (chips != null && aparece(chips)) + " pai=" + (pai != null) + " deit=" + deitado() + " esc=" + Esconde.ligado() + " sv=" + (svPre != null);
      if (!mot.equals(ultMotivo)) { ultMotivo = mot; Fx.log("estilingue: oculto " + mot); }
      if (puxando) return;
      if (botao != null && botao.getVisibility() != View.GONE) botao.setVisibility(View.GONE);
      if (barreira != null && barreira.getVisibility() != View.GONE) barreira.setVisibility(View.GONE);
      if (escondendo) mostrarBarra();
      return;
    }
    for (int i = 0; i < ESCONDE.length; i++) { View v = achar(i); if (v != null && v.getTransitionAlpha() != 0f) v.setTransitionAlpha(0f); }
    escondendo = true;
    if (botao == null) {
      barreira = new View(dono) {   // nada de toque passa para a barra invisivel
        @Override public boolean onTouchEvent(MotionEvent e) { return true; }
      };
      botao = new Botao(dono);
      botao.setContentDescription("Camera UltraFusion");
    }
    float d = dono.getResources().getDisplayMetrics().density;
    RectF o = Desvia.naTela(pai), q = lugar(sv);   // o decor comeca em 0,0
    if (chips != null && aparece(chips)) {
      RectF c = Desvia.naTela(chips);
      colocar(barreira, pai, Math.round(c.left - o.left), Math.round(c.top - o.top), Math.round(c.width()), Math.round(c.height()));
    } else if (barreira.getVisibility() != View.GONE) barreira.setVisibility(View.GONE);
    View decor = dono.getWindow().getDecorView();
    // em pe, perto do obturador; deitado, no mesmo lugar fisico, com a area de toque em pe ao lado dele
    int w = Math.round((deitado() ? 64 : 120) * d), h = Math.round((deitado() ? 120 : 64) * d);
    float[] centro = EstilingueCalc.centroBotao(giroTela(), decor.getWidth(), decor.getHeight(), q.left, q.top, q.right, q.bottom, 32 * d);
    colocar(botao, pai, Math.round(centro[0] - w / 2f - o.left), Math.round(centro[1] - h / 2f - o.top), w, h);
    int z = Fx.zoomAtual();
    if (voo == null && z > 0 && z != botao.zoom) { botao.zoom = z; botao.invalidate(); }
    // no 1x (ou mais aberto), guarda a vista de tempos em tempos para o fora-da-moldura
    if (uwMem()) ouvir();
    // em 0,6x a copia e mais frequente: o slot da ultrawide pega mesmo numa passada curta
    // recem-ligado, o sensor ainda nao deu a direcao: a copia seria jogada fora, espera o proximo quadro
    if (voo == null && !botao.puxando && z > 0 && z <= 1050 && (!uwMem() || ouvinte == null || agoraDir != null) &&android.os.SystemClock.uptimeMillis() - tentativaEm > (z <= 610 && uwMem() ? 1000 : 4000)) { tentativaEm = android.os.SystemClock.uptimeMillis(); fotografar(null); }
  }

  private static void mostrarBarra() {
    for (int i = 0; i < ESCONDE.length; i++) { View v = achar(i); if (v != null) v.setTransitionAlpha(1f); }
    escondendo = false;
  }

  private static void remover(View v) {
    if (v != null && v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
  }

  private static void tirar() {
    if (dono != null) {
      try {
        if (vigia != null) dono.getWindow().getDecorView().getViewTreeObserver().removeOnPreDrawListener(vigia);
        if (escondendo) mostrarBarra();
      } catch (Throwable t) { Fx.log("estilingue: " + t); }
    }
    vigia = null;
    remover(botao); remover(barreira); remover(moldura); remover(voo);
    botao = null; barreira = null; moldura = null; voo = null;
    previsao = null; reserva = null; copiando = false;
    surdo();
    java.util.Arrays.fill(alvos, null);
  }

  /** Poe v logo acima da previa, no mesmo lugar: os controles da camera continuam por cima. */
  private static boolean sobre(View v, SurfaceView sv) {
    if (!(sv.getParent() instanceof ViewGroup) || sv.getParent() instanceof android.widget.LinearLayout) return false;
    ViewGroup pai = (ViewGroup) sv.getParent();
    android.graphics.Matrix m = new android.graphics.Matrix();
    pai.transformMatrixToGlobal(m);
    float[] f = new float[9];
    m.getValues(f);
    float giro = (float) Math.toDegrees(Math.atan2(f[android.graphics.Matrix.MSKEW_Y], f[android.graphics.Matrix.MSCALE_X]));
    // camada de retrato girada: a nossa view desfaz o giro e tem as medidas da tela, no mesmo centro
    boolean cruzada = Math.abs(Math.abs(giro) - 90f) < 1f;
    int lw = cruzada ? sv.getHeight() : sv.getWidth(), lh = cruzada ? sv.getWidth() : sv.getHeight();
    pai.addView(v, pai.indexOfChild(sv) + 1, new ViewGroup.LayoutParams(lw, lh));
    v.setRotation(Math.abs(giro) < 1f ? 0f : -giro);
    v.setX(sv.getX() + (sv.getWidth() - lw) / 2f + EstilingueCalc.desloca(sv.getPivotX(), sv.getWidth(), sv.getScaleX()));
    v.setY(sv.getY() + (sv.getHeight() - lh) / 2f + EstilingueCalc.desloca(sv.getPivotY(), sv.getHeight(), sv.getScaleY()));
    return true;
  }

  private static int minimo() { return Fx.estiFrente() ? 1000 : Fx.zoomMinimo(600); }

  private static int maximo() {
    try {
      java.lang.reflect.Field f = Caps.class.getDeclaredField("lastMax");
      f.setAccessible(true);
      int m = f.getInt(null);
      if (m > 0) return m >= 10000 ? 100000 : m;
    } catch (Throwable t) { Fx.log("estilingue: maximo " + t); }
    return 10000;
  }

  /**
   * Copia a previa (sem as nossas views) enquanto o dedo puxa e enquanto a imagem voa, para nada ficar parado. Logo depois
   * de o zoom ou a lente mudarem, o quadro da tela ainda pode ser o antigo: essas copias sao descartadas por 150 ms.
   * No arrasto e na soltura o zoom real nao muda: o quadro vale com o zoom em que foi tirado.
   */
  private static void fotografar(final Runnable depois) {
    if (dono == null || copiando && android.os.SystemClock.uptimeMillis() - pedidoEm < 400) return;
    final SurfaceView sv = Monitor.previa(dono.getWindow().getDecorView(), null);
    if (sv == null || sv.getWidth() < 2 || !sv.getHolder().getSurface().isValid()) { if (depois != null) depois.run(); return; }
    RectF naJanela = lugar(sv);
    boolean cruzado = giroTela() % 2 != 0;
    int w = Math.max(1, Math.round((cruzado ? naJanela.height() : naJanela.width()) / 2)), h = Math.max(1, Math.round((cruzado ? naJanela.width() : naJanela.height()) / 2));
    if (reserva == null || reserva == previsao || reserva.getWidth() != w || reserva.getHeight() != h)
      reserva = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    final Bitmap b = reserva;
    final int zoomDaFoto = Math.round(Fx.zoomAtual() / Math.max(1f, sv.getScaleX()));
    final String chave = chave(sv);
    final long agora = android.os.SystemClock.uptimeMillis();
    vigiarMudanca();
    final boolean firme = agora - mudouEm >= 150;
    final boolean noDedo = depois != null || botao != null && botao.puxando;
    // parado, o quadro so vale depois de o zoom chegar de verdade na tela (a troca de lente demora)
    final boolean chegou = agora - mudouEm >= 400 && EstilingueCalc.zoomNaTela(LenteInfo.mmReal, Fx.zoomAtual(), Fx.estiFrente());
    copiando = true; pedidoEm = agora;
    final float[] direcao = agoraDir;
    final int daSessao = sessao;
    PixelCopy.request(sv, b, new PixelCopy.OnPixelCopyFinishedListener() {
      public void onPixelCopyFinished(int res) {
        copiando = false;
        // no voo nenhum quadro novo entra: a tela ainda mostra a lente/zoom antigos e mudava a escala (vai-e-volta)
        boolean serve = res == PixelCopy.SUCCESS && dono != null && zoomDaFoto > 0 && chave.equals(chave(sv))
            && voo == null && (noDedo ? firme : chegou);
        if (!serve && dono != null && voo == null) {
          String motivo = res != PixelCopy.SUCCESS ? "pixelcopy res=" + res : zoomDaFoto <= 0 ? "zoom desconhecido"
              : !chave.equals(chave(sv)) ? "previa mudou durante a copia" : noDedo ? "mudanca recente" : "zoom ainda nao chegou";
          descarte(motivo, "zoom " + zoomDaFoto + " mm " + LenteInfo.mmReal + " chave " + chave);
        }
        if (serve) {
          copias++;
          reserva = previsao; previsao = b; previsaoZoom = zoomDaFoto; previsaoEm = android.os.SystemClock.uptimeMillis();
          if (daSessao == sessao) lembrar(b, zoomDaFoto, direcao, chegou);
        }
        if (depois != null) depois.run();
      }
    }, UI);
  }

  private static String chave(SurfaceView sv) { return Fx.zoomAtual() + "/" + sv.getScaleX() + "/" + LenteInfo.mm100Agora + "/" + giroTela(); }

  private static final Runnable VIVO = new Runnable() {
    public void run() {
      try {
        if (dono == null || voo == null && (botao == null || !botao.puxando || moldura == null)) { rodando = false; return; }
        if (voo == null) fotografar(null);
        if (moldura != null &&moldura.para < moldura.de) moldura.invalidate();
        UI.postDelayed(this, 33);
      } catch (Throwable t) { rodando = false; Fx.log("estilingue: " + t); }
    }
  };

  private static void viver() {
    if (!rodando) { rodando = true; UI.post(VIVO); }
  }

  /** Soltou: a previa voa ate o corte (ao vivo) enquanto a camera aplica o zoom por baixo. */
  private static void soltar(final int inicio, final int alvo, final float vista) {
    final Activity a = dono;
    Fx.log("estilingue: " + inicio + " -> " + alvo + " (ao vivo no arrasto: " + copias + " quadros)");
    copias = 0;
    Runnable voar = new Runnable() {
      public void run() {
        try {
          SurfaceView sv = Monitor.previa(a.getWindow().getDecorView(), null);
          if (dono != a || sv == null || previsao == null || android.os.SystemClock.uptimeMillis() - previsaoEm > 600) {
            Fx.log("estilingue: sem voo, sem quadro da previa (sv=" + (sv != null) + ")"); Fx.irZoom(a, alvo); return;
          }
          remover(voo);
          voo = new Voo(a, inicio, alvo, vista, lente(inicio) == lente(alvo) ? VOO_MS : VOO_TROCA_MS);
          if (!sobre(voo, sv)) { voo = null; Fx.log("estilingue: sem voo, previa em " + sv.getParent()); Fx.irZoom(a, alvo); return; }
          final Voo este = voo;
          UI.postDelayed(new Runnable() { public void run() {
            if (voo != este) return;   // cancelado (outra camera ou modo): o alvo nao vale mais
            Fx.irZoom(a, alvo); este.aplicado = android.os.SystemClock.uptimeMillis();
          } }, 16);   // o voo ja esta na tela
          UI.postDelayed(new Runnable() { public void run() { remover(este); if (voo == este) voo = null; } }, 5000);   // garantia
          viver();
        } catch (Throwable t) { Fx.log("estilingue: " + t); Fx.irZoom(a, alvo); }
      }
    };
    if (previsao != null && android.os.SystemClock.uptimeMillis() - previsaoEm < 250) voar.run();
    else { copiando = false; fotografar(voar); }
  }

  /** Toque no botao. Com "percorre todas" (clone_toque_todas) roda por todas as distancias marcadas; na frontal, nao muda. */
  private static int proximaNoToque(int atual) {
    android.content.SharedPreferences p = Fx.prefs();
    if (!Fx.estiFrente() && Pref.ligado(p, "clone_toque_todas", false)) {
      Object v = p.getAll().get("clone_focais");
      return EstilingueCalc.toqueTodas(atual, v == null ? "" : String.valueOf(v), minimo(), maximo());
    }
    return EstilingueCalc.toque(atual, Fx.focalPadrao(), Fx.estiFrente(), focais());
  }

  /** O zoom mais aberto de que existe imagem parada: a vista guardada; sem ela, o de antes. */
  private static int piso(int de) {
    return memoria() != null ? Math.min(memoriaZoom(), de) : de;
  }

  private static void escurecerFora(Canvas c, float[] q, int w, int h, Paint p) {
    Paint.Style antes = p.getStyle();
    int cor = p.getColor();
    p.setStyle(Paint.Style.FILL); p.setColor(0x90000000);
    c.drawRect(0, 0, w, q[1], p); c.drawRect(0, q[3], w, h, p);
    c.drawRect(0, q[1], q[0], q[3], p); c.drawRect(q[2], q[1], w, q[3], p);
    p.setStyle(antes); p.setColor(cor);
  }

  private static int lente(int z) { return z < 1000 ? 0 : z < 3000 ? 1 : z < 5000 ? 2 : 3; }

  private static boolean tem(int[] l, int z) {
    for (int m : l) if (m == z) return true;
    return false;
  }

  /** Estalo ao entrar numa marca: forte nas lentes, leve nas milimetragens. Chave em Vibracao. */
  private static void estalo(int z) {
    boolean otica = ehOtica(z);
    if (botao == null || !otica && !tem(meias(), z) || !Vibra.pode(Vibra.ESTILINGUE)) return;
    botao.performHapticFeedback(otica ? android.view.HapticFeedbackConstants.LONG_PRESS
            : EstilingueCalc.recorteOtico(z) ? android.view.HapticFeedbackConstants.CONTEXT_CLICK : android.view.HapticFeedbackConstants.CLOCK_TICK,
        android.view.HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
  }

  private static boolean ehOtica(int z) {
    for (int m : oticas()) if (m == z) return true;
    return false;
  }

  private static void soltarMoldura(int ms) {
    final Moldura saindo = moldura;
    if (saindo != null) saindo.animate().alpha(0f).setDuration(ms).withEndAction(new Runnable() { public void run() { remover(saindo); } });
    moldura = null;
  }

  // ---- pinca (m9/l.smali): os mesmos quadros em mm do botao e, ao soltar, o mesmo voo ----
  private static boolean pincando, pincaMoveu;
  private static float pincaVao;
  private static int pincaDe, pincaPara;

  /** onScaleBegin: true = a pinca e nossa e o app nao mexe no zoom. debug.clone.pinca=0 desliga. */
  public static boolean pincaInicio(android.view.ScaleGestureDetector det) {
    try {
      pincando = false;
      if (!ligado || dono == null || botao == null || botao.getVisibility() != View.VISIBLE || botao.puxando
          || Fx.prop("debug.clone.pinca", 1f) == 0f || !Fx.estiVale() || det.getCurrentSpan() <= 0f) return false;
      int z = Fx.zoomAtual();
      if (z <= 0) return false;
      relerFocais();
      remover(voo); voo = null;
      pincaVao = det.getCurrentSpan();
      pincaDe = pincaPara = z;
      pincaMoveu = false;
      previsaoEm = 0; copias = 0;
      pincando = true;
      botao.puxando = true;
      return true;
    } catch (Throwable t) { Fx.log("pinca: " + t); return false; }
  }

  /** onScale: true = consumido. */
  public static boolean pincaMove(android.view.ScaleGestureDetector det) {
    if (!pincando) return false;
    try {
      if (botao == null) return true;
      int novo = EstilingueCalc.pinca(pincaDe, det.getCurrentSpan() / pincaVao, minimo(), maximo(), oticas(), meias());
      if (novo != pincaPara) estalo(novo);
      pincaPara = novo;
      if (novo != pincaDe) pincaMoveu = true;
      botao.mira(pincaDe, novo, pincaMoveu);
    } catch (Throwable t) { Fx.log("pinca: " + t); }
    return true;
  }

  /** onScaleEnd: true = consumido. */
  public static boolean pincaFim() {
    if (!pincando) return false;
    pincando = false;
    try {
      if (botao != null) botao.puxando = false;
      float vista = moldura != null ? moldura.vista : pincaDe;
      soltarMoldura(60);
      if (dono != null && pincaPara != pincaDe) soltar(pincaDe, pincaPara, vista);
    } catch (Throwable t) { Fx.log("pinca: " + t); }
    return true;
  }

  /** Cobre a area da barra de zoom (nada passa para a barra escondida) e desenha o botao no meio. */
  private static final class Botao extends View {
    int zoom = 1000;
    boolean puxando;
    private float x0, y0, cursoAtual;
    private long t0;
    private float aAntes, vel;
    private long tAntes;
    private boolean arrastou;
    private int inicio, alvo;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;

    Botao(Context c) { super(c); d = c.getResources().getDisplayMetrics().density; }

    @Override protected void onDraw(Canvas c) {
      float x = getWidth() / 2f, y = getHeight() / 2f, raio = Math.min(26 * d, y - 1);
      p.setStyle(Paint.Style.FILL); p.setColor(0x80000000); c.drawCircle(x, y, raio, p);
      p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * d); p.setColor(EstilingueCalc.cor(zoom)); c.drawCircle(x, y, raio - d, p);
      p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(15 * d); p.setFakeBoldText(true);
      c.drawText(String.valueOf(EstilingueCalc.mm(zoom, Fx.estiFrente())), x, y + d, p);
      p.setTextSize(10 * d); p.setFakeBoldText(false);
      c.drawText("mm", x, y + 13 * d, p);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
      try {
        int acao = e.getActionMasked();
        if (acao == MotionEvent.ACTION_DOWN) {
          x0 = e.getRawX(); y0 = e.getRawY();
          aAntes = 0f; tAntes = e.getEventTime(); vel = 0f;
          relerFocais();
          t0 = e.getEventTime();
          cursoAtual = 1f;
          inicio = alvo = Math.max(1, Fx.zoomAtual() > 0 ? Fx.zoomAtual() : 1000);
          puxando = true;
          arrastou = false;
          previsaoEm = 0;
          copias = 0;
          remover(voo); voo = null;
          animate().scaleX(1.18f).scaleY(1.18f).setDuration(110);
          getParent().requestDisallowInterceptTouchEvent(true);
        } else if (acao == MotionEvent.ACTION_MOVE && puxando) {
          float arrasto = EstilingueCalc.arrasto(deitado(), x0, y0, e.getRawX(), e.getRawY());
          int min = minimo(), max = maximo();
          android.util.DisplayMetrics tela = getResources().getDisplayMetrics();
          float curso = EstilingueCalc.curso(inicio, arrasto > 0 ? max : min, Math.max(tela.heightPixels, tela.widthPixels));
          cursoAtual = curso;
          long dt = Math.max(1, e.getEventTime() - tAntes);
          vel += 0.35f * (Math.abs(arrasto - aAntes) / d / dt - vel);   // velocidade suavizada, em dp/ms
          aAntes = arrasto; tAntes = e.getEventTime();
          int novo = EstilingueCalc.gesto(inicio, arrasto, curso, min, max, oticas(), meias(), EstilingueCalc.forcaIma(vel), alvo);
          if (novo != alvo) estalo(novo);
          alvo = novo;
          if (Math.abs(arrasto) > 12 * d) arrastou = true;   // voltar ao ponto de partida = desistir
          mira(inicio, alvo, arrastou);
        } else if ((acao == MotionEvent.ACTION_UP || acao == MotionEvent.ACTION_CANCEL) && puxando) {
          puxando = false;
          animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(2.5f));
          float vista = moldura != null ? moldura.vista : inicio;
          soltarMoldura(acao == MotionEvent.ACTION_UP ? 60 : 120);
          if (acao == MotionEvent.ACTION_UP) {
            int para = !arrastou ? proximaNoToque(inicio) :EstilingueCalc.lance(inicio, alvo, EstilingueCalc.arrasto(deitado(), x0, y0, e.getRawX(), e.getRawY()), cursoAtual, e.getEventTime() - t0,
                    Fx.estiFrente() ? PARADAS_FRENTE : PARADAS, 130 * d);   // toque: proxima focal; arrasto rapido: so a proxima lente
            if (para != inicio) soltar(inicio, para, vista);
          }
        }
      } catch (Throwable t) { puxando = false; remover(moldura); moldura = null; Fx.log("estilingue: " + t); }
      return true;
    }

    void mira(int de, int para, boolean mostrar) {
      if (!mostrar && moldura == null) return;
      if (moldura == null) {
        SurfaceView sv = Monitor.previa(dono.getWindow().getDecorView(), null);
        if (sv == null) return;
        Moldura m = new Moldura(dono);
        if (!sobre(m, sv)) return;
        moldura = m;
        m.de = m.para = de;
        m.vista = de;
        m.setAlpha(0f);
        m.animate().alpha(1f).setDuration(90);
      }
      moldura.de = de; moldura.para = para;
      moldura.invalidate();
      viver();
    }
  }

  /**
   * O quadro do arrasto, em mm. Aproximando: a imagem nao muda, a moldura encolhe. Abrindo: a imagem atual encolhe ao vivo
   * no centro e em volta aparece a ultima vista aberta. Os quadros das lentes oticas ficam marcados em amarelo.
   */
  private static final class Moldura extends View {
    int de = 1000, para = 1000;
    float vista = 1000f;   // o que esta desenhado, correndo atras de para
    private long antes;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    private final android.graphics.Rect visivel = new android.graphics.Rect();
    private final float d;

    private float nx(float x, float folga) { return Math.max(visivel.left + 4 * d, Math.min(x, visivel.right - folga)); }
    private float ny(float y, float topo) { return Math.max(visivel.top + topo, Math.min(y, visivel.bottom - 4 * d)); }

    Moldura(Context c) { super(c); d = c.getResources().getDisplayMetrics().density; }

    @Override protected void onDraw(Canvas c) {
      int w = getWidth(), h = getHeight();
      // a parte desta camada que aparece na tela: os textos ficam dentro dela (deitado a previa passa das bordas)
      if (!getLocalVisibleRect(visivel)) visivel.set(0, 0, w, h);
      long agora = android.os.SystemClock.uptimeMillis();
      vista =EstilingueCalc.seguir(vista, para, antes == 0 ? 16f : Math.min(50, agora - antes));
      antes = agora;
      if (Math.abs(vista - para) > para * 0.004f) postInvalidateOnAnimation(); else { vista = para; antes = 0; }
      int z = Math.round(vista), tela = Math.min(de, z);
      c.clipRect(0, 0, w, h);
      float[] q;
      if (z < de && previsao != null && android.os.SystemClock.uptimeMillis() - previsaoEm < 1000) {   // abrindo
        c.drawColor(0xFF101010);
        float a = EstilingueCalc.principal(z);
        p.setAlpha(Math.round(255 - 170 * a));   // so a lente ativa na exposicao certa; abaixo de 23 mm ela e a ultrawide
        boolean viva = UltraViva.desenhar(c, z, w, h, p);
        int zt = viva ? z : EstilingueCalc.zoomTela(z, piso(de));   // sem imagem mais aberta, nao encolhe (nada de borda preta)
        Bitmap m = viva ? null : memoria();
        if (m != null) { p.setAlpha(85); quadro(c, m, memoriaZoom(), zt, w, h, p, r); }
        p.setAlpha(viva ? Math.round(255 * a) : 255);
        quadro(c, previsao, previsaoZoom, zt, w, h, p, r);
        p.setAlpha(255);
        q = EstilingueCalc.dentro(de, z, w, h);
        if (!viva && m == null) escurecerFora(c, q, w, h, p);
      } else {
        q = EstilingueCalc.moldura(de, z, w, h);
        p.setStyle(Paint.Style.FILL); p.setColor(0xB0000000);
        c.drawRect(0, 0, w, q[1], p); c.drawRect(0, q[3], w, h, p);
        c.drawRect(0, q[1], q[0], q[3], p); c.drawRect(q[2], q[1], w, q[3], p);
        p.setColor(0xFFFFFFFF);
      }
      boolean naLente = ehOtica(para) && Math.abs(vista - para) <= para * 0.02f;
      // os quadros das lentes: finos, amarelos, com os mm no canto
      p.setTextAlign(Paint.Align.LEFT); p.setTextSize(12 * d); p.setFakeBoldText(true);
      for (int m : oticas()) {
        if (m < (z < de ? z : de) || m == de && z >= de || naLente && m == para) continue;
        float[] g = EstilingueCalc.dentro(m, tela, w, h);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d); p.setColor(0xB0FFD500);
        c.drawRect(g[0], g[1], g[2], g[3], p);
        p.setStyle(Paint.Style.FILL);
        c.drawText(mm(m), nx(g[0] + 5 * d, 48 * d), ny(g[1] + 15 * d, 15 * d), p);
      }
      boolean naMeia = tem(meias(), para) && Math.abs(vista - para) <= para * 0.015f;
      p.setTextSize(10 * d); p.setFakeBoldText(false);
      for (int m : meias()) {
        if (m < (z < de ? z : de) || m == de && z >= de || naMeia && m == para) continue;
        float[] g = EstilingueCalc.dentro(m, tela, w, h);
        if (g[2] - g[0] < 40 * d) continue;   // pequeno demais para ler
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.6f * d); p.setColor(0x60FFE680);
        c.drawRect(g[0], g[1], g[2], g[3], p);
        p.setStyle(Paint.Style.FILL); p.setColor(0x90FFE680);
        c.drawText(mm(m), nx(g[2] - 34 * d, 36 * d), ny(g[3] - 5 * d, 12 * d), p);   // embaixo a direita: nao briga com os rotulos das lentes
      }
      p.setFakeBoldText(true);
      p.setStyle(Paint.Style.STROKE); p.setStrokeWidth((naLente ? 3.5f : 2f) * d); p.setColor(naLente ? AMARELO : naMeia && z <= 10000 ? 0xFFFFE680 : EstilingueCalc.cor(z));
      c.drawRect(q[0], q[1], q[2], q[3], p);
      p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER); p.setTextSize((naLente ? 34 : 28) * d);
      p.setShadowLayer(4 * d, 0, 0, 0xFF000000);
      float y = q[1] > visivel.top + 44 * d ? q[1] - 10 * d : visivel.top + 44 * d;
      c.drawText(mm(para == z ? para : z), visivel.exactCenterX(), y, p);
      p.clearShadowLayer();
    }
  }

  /**
   * A previa sendo "catapultada" ate o corte, com borrao de zoom e ao vivo. Trocando de lente, segura o borrao ate a lente
   * nova entregar quadros e so entao sai, para o tranco da troca nao aparecer.
   */
  private static final class Voo extends View {
    private final float fator;
    private final int de, para, desde, dura, esperaLente;   // desde = zoom desenhado no comeco; esperaLente -1 = nao troca
    private final long t0 = android.os.SystemClock.uptimeMillis();
    private long chegada = -1, certoDesde = -1;
    private boolean sumindo;
    final String cam = String.valueOf(Caps.cam);
    final int modo = Caps.appMode;
    long aplicado;   // quando o zoom foi pedido a camera
    private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG), linha = new Paint(Paint.ANTI_ALIAS_FLAG), linhaCheia = new Paint();
    private final RectF r = new RectF();

    Voo(Context c, int de, int para, float vista, int dura) {
      super(c);
      this.de = de; this.para = para; this.dura = dura;
      desde = EstilingueCalc.partida(de, para, vista);
      fator = para / (float) de;
      esperaLente = Fx.estiFrente() || lente(de) == lente(para) || LenteInfo.mm100Agora == 0 ? -1 : lente(para);
      linha.setStyle(Paint.Style.STROKE);
      linha.setColor(AMARELO);
      linha.setStrokeWidth(2 * c.getResources().getDisplayMetrics().density);
    }

    private float tempo() {
      long d = android.os.SystemClock.uptimeMillis() - t0;
      int mm = LenteInfo.mm100Agora;
      // o borrao sai com a lente nova e o zoom na tela; a exposicao so segura um pouco mais. Pouca luz ou foco perto:
      // a camera fica na lente de antes e vale o teto
      boolean naLente = esperaLente < 0 || (mm < 450 ? 0 : mm < 700 ? 1 : mm < 1300 ? 2 : 3) == esperaLente;
      long agora = android.os.SystemClock.uptimeMillis(), parada = agora - LenteInfo.exposicaoMudouEm;
      if (!naLente || !EstilingueCalc.zoomNaTela(LenteInfo.mmReal, para, Fx.estiFrente())) certoDesde = -1;
      else if (certoDesde < 0) certoDesde = agora;
      if (chegada < 0 && EstilingueCalc.chegou(d, certoDesde < 0 ? -1 : agora - certoDesde, parada, ESPERA_MAX_MS)) {
        chegada = d;
        Fx.log("estilingue: chegada aos " + d + " ms (lente " + naLente + ", mm " + LenteInfo.mmReal + " de " + EstilingueCalc.mm(para, Fx.estiFrente())
            + ", exposicao parada ha " + parada + " ms)");
      }
      return EstilingueCalc.tempo(d, dura, chegada);
    }

    @Override protected void onDraw(Canvas c) {
      float t = tempo(), forca = EstilingueCalc.forca(fator), b = EstilingueCalc.borrao(t) * forca;   // proporcional ao salto
      int w = getWidth(), h = getHeight(), z = EstilingueCalc.quadroZoom(t, desde, para);
      float e = z / (float) de;
      c.clipRect(0, 0, w, h);
      c.drawColor(0xFF000000);
      boolean viva = false;
      int zt = z;   // o zoom desenhado: abrindo, nunca mais aberto do que a imagem que existe
      Bitmap m = null;
      if (fator < 1f) {   // abrindo: a volta vem da ultrawide ao vivo; sem ela, da memoria; sem as duas, segura a soltura
        p.setAlpha(Math.round(255 - 105 * EstilingueCalc.principal(z)));
        viva = UltraViva.segurar(c, z, w, h, p);
        if (viva && b > 0.03f) for (int i = 1; i <= RASTROS; i++) {   // a ultrawide tambem borra ate a lente chegar
          p.setAlpha(Math.round((255 - 105 * EstilingueCalc.principal(z)) / (i + 1f)));
          UltraViva.segurar(c, Math.round(Math.max(600, z) * (1f + 0.5f * b * i / RASTROS)), w, h, p);
        }
        if (!viva) {
          zt = EstilingueCalc.zoomTela(z, piso(de));
          m = memoria();
          if (m != null) { p.setAlpha(85 + Math.round(170 * Math.min(1f, t / 0.8f))); quadro(c, m, memoriaZoom(), zt, w, h, p, r); }
        }
        p.setAlpha(255);
      }
      if (previsao != null) {
        float s = zt / (float) previsaoZoom;
        int alfa = viva ? Math.round(255 * EstilingueCalc.principal(z)) : 255;   // abaixo de 23 mm, so a ultrawide
        desenha(c, s, alfa);
        // sem imagem mais aberta a composicao da soltura fica segura, borrada, ate a lente nova; dai so o crossfade
        if (fator < 1f && !viva && zt > para * 1.02f) b = EstilingueCalc.borrao(Math.min(t, 0.75f)) * forca;
        // media igual das camadas (alfa 1/(i+1)): borrao de zoom de verdade, ate 50% de raio; so para fora, sem abrir bordas
        if (b > 0.03f) for (int i = 1; i <= RASTROS; i++) desenha(c, s * (1f + 0.5f * b * i / RASTROS), Math.round(alfa / (i + 1f)));
        if (fator < 1f && !viva && m == null) escurecerFora(c, EstilingueCalc.dentro(de, z, w, h), w, h, linhaCheia);
      }
      if (fator > 1f) {   // a moldura cresce com a imagem e some ao chegar na borda
        float[] q = EstilingueCalc.moldura(de, para, w, h);
        float mw = (q[2] - q[0]) * e, mh = (q[3] - q[1]) * e;
        linha.setColor(EstilingueCalc.cor(z));
        linha.setAlpha(Math.max(0, Math.round(255 * (1f - (float) Math.log(e) / (float) Math.log(Math.max(1.01f, Math.min(8f, fator)))))));
        c.drawRect((w - mw) / 2f, (h - mh) / 2f, (w + mw) / 2f, (h + mh) / 2f, linha);
      }
      int mostra = Math.max(Math.min(de, para), Math.min(Math.max(de, para), z));   // o numero nao passa do alvo no quique
      if (botao != null && mostra != botao.zoom) { botao.zoom = mostra; botao.invalidate(); }
      if (t >= 1f && !sumindo) {
        sumindo = true;
        Fx.log("estilingue: voo " + (android.os.SystemClock.uptimeMillis() - t0) + " ms, " + copias + " quadros ao vivo");
        final Voo este = this;
        animate().alpha(0f).setDuration(SOME_MS).setInterpolator(new android.view.animation.DecelerateInterpolator())
            .withEndAction(new Runnable() { public void run() { remover(este); if (voo == este) voo = null; } });
      }
      postInvalidateOnAnimation();
    }

    private void desenha(Canvas c, float s, int alfa) {
      float w = getWidth() * s, h = getHeight() * s;
      r.set((getWidth() - w) / 2f, (getHeight() - h) / 2f, (getWidth() + w) / 2f, (getHeight() + h) / 2f);
      p.setAlpha(alfa);
      girado(c, previsao, r, p);
    }
  }
}
