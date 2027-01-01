package br.clone;

import android.graphics.Bitmap;
import android.os.HandlerThread;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Gravity;
import android.view.OrientationEventListener;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;
import android.content.SharedPreferences;
import java.lang.ref.WeakReference;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Histograma do Pro no modo Foto: a mesma view (HistogramView) e o mesmo motor (HistogramPreviewCallback).
 *  Fica no canto de cima a direita, a 7,7% da altura como no Pro. Tocar abre e fecha o quadro; a escolha e salva.
 *  Com o quadro aberto, o toque percorre histograma, waveform e desligado (lembrado); segurar fecha.
 *  debug.clone.histo=0 desliga; debug.clone.waveform=0 volta ao toque de antes. */
public final class Histo {
  private Histo() {}

  private static final Handler ui = new Handler(Looper.getMainLooper());
  private static final AtomicBoolean pendente = new AtomicBoolean();
  private static volatile WeakReference<Activity> alvo = new WeakReference<Activity>(null);
  private static volatile boolean desligado, aberto, limitada, pintando, onda;
  private static Onda desenhoOnda;
  private static final int[] ondaCores = new int[OndaCalc.COLUNAS * OndaCalc.NIVEIS], ondaConta = new int[OndaCalc.COLUNAS * OndaCalc.NIVEIS];
  private static volatile View vista;
  private static WeakReference<Activity> dono = new WeakReference<Activity>(null);
  private static OrientationEventListener sensor;
  private static int giro;
  private static Object ouvinteVista, ouvinteDados, ouvinteFaixa;

  /** v8/w.isEnabled(): no Foto o motor do histograma vale pelo liga/desliga, sem a condicao do modo Pro. */
  public static boolean noFoto() { return Caps.appMode == 0 && !desligado; }
  // No Video o motor NAO liga: a sessao nao tem a superficie dele e a previa quebra ("unconfigured Surface"). Ver amostrar().
  /** Foto e Video (1): no Video as informacoes do visor ficam junto. debug.clone.visor=0 deixa so no Foto. */
  static boolean vale() { return Caps.appMode == 0 || Caps.appMode == 1 && Fx.prop("debug.clone.visor", 1f) != 0f; }

  private static final Runnable CONFERIR = new Runnable() { public void run() { pendente.set(false); conferir(); } };
  private static final Runnable REFORCO = new Runnable() { public void run() { conferir(); } };

  /** Cada pedido de previa remontado (troca de modo, de camera, reinicio): confere se o histograma esta certo. */
  public static void pedido(Object cam) {
    if (!(cam instanceof Activity)) return;
    alvo = new WeakReference<Activity>((Activity) cam);
    if (pendente.compareAndSet(false, true)) ui.postDelayed(CONFERIR, 600);
    ui.removeCallbacks(REFORCO);
    ui.postDelayed(REFORCO, 2500);
  }

  private static void conferir() {
    try {
      Activity a = alvo.get();
      if (a == null || a.isFinishing() || a.isDestroyed()) return;
      Brilho.conferir(a);   // em todos os modos, com ou sem histograma
      Fx.zoomAbrirAplicar(a);
      Macro.conferir(a);
      Fx.movimentoPadrao(a);
      // um post por conferencia: o quadro da tela consegue entrar entre uma e outra
      ui.post(new Runnable() { public void run() { Activity x = alvo.get(); if (x != null) Estilingue.conferir(x); } });
      ui.post(new Runnable() { public void run() { Activity x = alvo.get(); if (x != null) Guias.conferir(x); } });
      ui.post(new Runnable() { public void run() { Activity x = alvo.get(); if (x != null) Esconde.conferir(x); } });
      ui.post(new Runnable() { public void run() { Activity x = alvo.get(); if (x != null) Topo.conferir(x); } });
      ui.post(new Runnable() { public void run() { Activity x = alvo.get(); if (x != null) { Perfis.vigia(x); Gravando.sobrou(); } } });   // depois do histograma posto
      desligado = Fx.prop("debug.clone.histo", 1f) == 0f;
      if (desligado || !vale()) { tirar(); return; }
      LenteInfo.modo();
      if (vista == null || !vista.isAttachedToWindow() || dono.get() != a) por(a);
      if (vista != null && vista.getParent() instanceof ViewGroup) {   // troca de modo ou de proporcao
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) vista.getLayoutParams();
        int topo = altura(a, (ViewGroup) vista.getParent());
        if (lp.topMargin != topo) { lp.topMargin = topo; vista.setLayoutParams(lp); }
      }
      if (vista != null) motor(a, aberto && Caps.appMode == 0);
      ui.removeCallbacks(AMOSTRA);
      if (vista != null && amostra()) ui.postDelayed(AMOSTRA, 300);
    } catch (Throwable t) { log("conferir " + t); }
  }

  /** Precisa de copia da previa: no Video para o histograma; no Foto so para o waveform. */
  private static boolean amostra() { return Caps.appMode != 0 || onda; }

  /** O toque no quadro aberto percorre histograma, waveform e desligado (fica o icone pequeno, que religa); segurar
   *  fecha direto. A escolha e lembrada. Vale no Foto e no Video. */
  private static void waveform(final Activity a, final View h) {
    onda = false;
    desenhoOnda = null;
    if (Fx.prop("debug.clone.waveform", 1f) == 0f) return;
    final View hist = h.findViewById(id(a, "histogram"));
    if (hist == null) return;
    onda = a.getSharedPreferences("clone_histo", 0).getBoolean("onda", false);
    desenhoOnda = new Onda(a.getResources().getDisplayMetrics().density);
    hist.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
      boolean desligar = onda;   // depois do waveform, fecha; o proximo que abrir e o histograma
      onda = !onda;
      SharedPreferences p = a.getSharedPreferences("clone_histo", 0);
      p.edit().putBoolean("onda", onda).apply();
      if (onda && !p.getBoolean("onda_dica2", false)) {
        p.edit().putBoolean("onda_dica2", true).apply();
        Toast.makeText(a, "Waveform. Toque de novo para desligar.", Toast.LENGTH_LONG).show();
      }
      aplicarOnda(hist);
      ui.removeCallbacks(AMOSTRA);
      if (desligar) fechar(h, v);
      else if (amostra()) ui.post(AMOSTRA);
    } });
    hist.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) {
      fechar(h, v);
      return true;
    } });
    aplicarOnda(hist);
  }

  private static void fechar(View h, View v) {
    try { h.getClass().getMethod("onClick", View.class).invoke(h, v); } catch (Throwable t) { log("fechar " + t); }
  }

  private static void aplicarOnda(View hist) {
    hist.setForeground(onda ? desenhoOnda : null);
    hist.setContentDescription(onda ? "Waveform" : "Histograma");
    log(onda ? "waveform" : "histograma");
  }

  private static int id(Activity a, String nome) { return a.getResources().getIdentifier(nome, "id", a.getPackageName()); }
  private static int medida(Activity a, String nome) {
    return a.getResources().getDimensionPixelSize(a.getResources().getIdentifier(nome, "dimen", a.getPackageName()));
  }

  /** Margem do topo: desce junto com o preview, pela altura real dele (em 9:16 e Cheia ele nao desce). */
  private static int altura(Activity a, ViewGroup camada) {
    SurfaceView s = previa(a.getWindow().getDecorView());
    int w = camada.getWidth(), h = s != null && s.getHeight() > 0 ? s.getHeight() : w * 4 / 3;
    return Fx.previaY(Math.round(camada.getHeight() * 0.077f), h, w);
  }

  private static void por(Activity a) throws Exception {
    tirar();
    ViewGroup camada = (ViewGroup) a.findViewById(id(a, "shooting_mode_layer"));
    if (camada == null || camada.getHeight() == 0) return;   // o REFORCO tenta de novo
    Class<?> c = Class.forName("com.sec.android.app.camera.shootingmode.pro.histogram.HistogramView");
    View h = (View) c.getConstructor(Context.class, AttributeSet.class).newInstance(a, null);
    c.getMethod("initialize").invoke(h);
    ouvintes();
    c.getMethod("setHistogramVisibilityChangedListener", Class.forName("ae.h")).invoke(h, ouvinteVista);
    c.getMethod("h").invoke(h);                               // fundos e visivel
    aberto = a.getSharedPreferences("clone_histo", 0).getBoolean("aberto", false);
    h.findViewById(id(a, "histogram")).setVisibility(aberto ? View.VISIBLE : View.INVISIBLE);
    View fundo = h.findViewById(id(a, "histogram_indicator_bg")), botao = h.findViewById(id(a, "histogram_indicator"));
    fundo.setVisibility(aberto ? View.INVISIBLE : View.VISIBLE);
    botao.setVisibility(aberto ? View.INVISIBLE : View.VISIBLE);
    if (!aberto) {
      // fechado como o Pro deixa: o fundo no tamanho pequeno e o icone, que e o ultimo quadro da animacao (lottie)
      ViewGroup.LayoutParams p = fundo.getLayoutParams();
      p.width = medida(a, "pro_histogram_indicator_background_width");
      p.height = medida(a, "pro_histogram_indicator_background_height");
      fundo.setLayoutParams(p);
      botao.getClass().getMethod("e").invoke(botao);           // LottieAnimationView.playAnimation
    }
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
        FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
    lp.topMargin = altura(a, camada);
    camada.addView(h, lp);
    vista = h;
    dono = new WeakReference<Activity>(a);
    waveform(a, h);
    LenteInfo.por(a, camada, h, giro);
    girar(a);
    log("na tela, aberto=" + aberto);
  }

  // ---- Video: histograma a partir de uma copia pequena da propria previa (5 vezes por segundo) ----
  private static Bitmap copia;
  private static Handler fundo;
  private static final int[] pixels = new int[160 * 90];
  private static volatile boolean copiando;
  private static volatile int falhaCopia;
  private static final Runnable AMOSTRA = new Runnable() { public void run() {
    Activity a = dono.get();
    if (vista == null || !aberto || !amostra() || a == null || a.isFinishing()) return;
    try { amostrar(a); } catch (Throwable t) { log("amostra " + t); }
    ui.postDelayed(this, 200);
  } };
  static SurfaceView previa(View v) {
    if (v instanceof SurfaceView) return v.getVisibility() == View.VISIBLE && v.getWidth() > 0 ? (SurfaceView) v : null;
    if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
      SurfaceView s = previa(((ViewGroup) v).getChildAt(i));
      if (s != null) return s;
    }
    return null;
  }
  private static void amostrar(Activity a) {
    if (copiando || !a.hasWindowFocus()) return;
    SurfaceView s = Monitor.previa(a.getWindow().getDecorView(), null);   // a maior: no Video pode haver mais de uma
    if (s == null || !s.getHolder().getSurface().isValid()) return;
    if (fundo == null) { HandlerThread th = new HandlerThread("clone-histo"); th.start(); fundo = new Handler(th.getLooper()); }
    if (copia == null) copia = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888);
    copiando = true;
    PixelCopy.request(s, copia, new PixelCopy.OnPixelCopyFinishedListener() { public void onPixelCopyFinished(int r) {
      try {
        if (r != PixelCopy.SUCCESS) { if (r != falhaCopia) log("copia da previa falhou: " + (falhaCopia = r)); return; }
        copia.getPixels(pixels, 0, 160, 0, 0, 160, 90);
        if (onda) {
          if (OndaCalc.imagem(pixels, 160, 90, giro, ondaCores, ondaConta)) {
            final int[] cores = ondaCores.clone();
            ui.post(new Runnable() { public void run() { Onda d = desenhoOnda; if (d != null && onda) d.desenhar(cores); } });
          }
        } else if (Caps.appMode != 0) {
          int[] y = new int[256];
          for (int p : pixels) y[OndaCalc.luma(p)]++;
          limitada = false;
          dados(y);
        }
      } catch (Throwable t) { log("copia " + t); } finally { copiando = false; }
    } }, fundo);
  }

  private static void tirar() {
    ui.removeCallbacks(AMOSTRA);
    View h = vista;
    LenteInfo.tirar();
    if (h == null) return;
    vista = null;
    if (sensor != null) { sensor.disable(); sensor = null; }
    if (h.getParent() instanceof ViewGroup) ((ViewGroup) h.getParent()).removeView(h);
    Activity a = dono.get();
    if (a != null) motor(a, false);
    log("fora da tela");
  }

  /** Liga ou desliga o motor do histograma do app (Camera.y0 ja cria a thread dele). Ao desligar so mexe se o
   *  ouvinte dos dados ainda e o nosso: se o Pro ja pos o dele, o motor e dele. */
  private static void motor(Activity a, boolean ligar) {
    try {
      Object e = Fx.findEngine(a, 3, new IdentityHashMap<Object, Boolean>());
      if (e == null) return;
      Object k = campo(e, "d"), w = campo(k, "s"), faixa = campo(k, "H");
      boolean nosso = ((List<?>) campo(w, "c")).contains(ouvinteDados);
      if (ligar) {
        if (!nosso) w.getClass().getMethod("B", Object.class).invoke(w, ouvinteDados);
        faixa(faixa, true);
        // Ao trocar de camera o app zera l0.d (callback de previa sem registro) e deixa w.h ligado: conferir os dois
        if (!(Boolean) campo(w, "h") || !(Boolean) campo(campo(k, "G"), "d")) {
          k.getClass().getMethod("b", boolean.class).invoke(k, true);
          log("motor ligado");
        }
      } else if (nosso) {
        k.getClass().getMethod("b", boolean.class).invoke(k, false);
        w.getClass().getMethod("B", Object.class).invoke(w, (Object) null);
        faixa(faixa, false);
        log("motor desligado");
      }
    } catch (Throwable t) { log("motor " + t); }
  }

  /** A previa diz se o luma vem em faixa limitada (16..235): muda a conta do desenho. A assinatura vale so para
   *  os makers que existem na hora (u8/n.h): refeita a cada conferencia porque a camera nova vem sem ela. */
  private static void faixa(Object m0, boolean ligar) throws Exception {
    boolean nosso = ((List<?>) campo(m0, "c")).contains(ouvinteFaixa);
    if (!ligar && !nosso) return;
    if (ligar != nosso) m0.getClass().getMethod("B", Object.class).invoke(m0, ligar ? ouvinteFaixa : null);
    Object n = campo(m0, "b");
    Object chave = Class.forName("w8.q").getField("PREVIEW_DATASPACE_RANGE_TYPE").get(null);
    n.getClass().getMethod("h", Class.forName("w8.q"), Class.forName("com.samsung.android.camera.core2.callback.MakerCallback"))
        .invoke(n, chave, ligar ? m0 : null);
  }

  private static Object campo(Object o, String nome) throws Exception { return o.getClass().getField(nome).get(o); }

  private static void ouvintes() throws Exception {
    if (ouvinteVista != null) return;
    ouvinteVista = ouvinte("ae.h", new Acao() { public void fazer(String m, Object[] x) {
      if (!m.equals("Z")) return;                              // Z = fim da animacao: true = aberto
      aberto = (Boolean) x[0];
      Activity a = dono.get();
      if (a == null) return;
      a.getSharedPreferences("clone_histo", 0).edit().putBoolean("aberto", aberto).apply();
      LenteInfo.posicionar();
      motor(a, aberto && Caps.appMode == 0);
      ui.removeCallbacks(AMOSTRA);
      if (aberto && amostra()) ui.post(AMOSTRA);
    } });
    ouvinteDados = ouvinte("z8.l", new Acao() { public void fazer(String m, Object[] x) {
      if (m.equals("a")) dados((int[]) x[0]);
    } });
    ouvinteFaixa = ouvinte("z8.t", new Acao() { public void fazer(String m, Object[] x) {
      if (m.equals("a")) limitada = (Integer) x[0] == 1;
    } });
  }

  private interface Acao { void fazer(String metodo, Object[] args); }

  private static Object ouvinte(String interfaceDoApp, final Acao acao) throws Exception {
    return Proxy.newProxyInstance(Histo.class.getClassLoader(), new Class<?>[] { Class.forName(interfaceDoApp) },
        new InvocationHandler() { public Object invoke(Object p, Method m, Object[] x) {
          if (m.getDeclaringClass() == Object.class) {         // a lista de ouvintes compara com equals
            if (m.getName().equals("equals")) return p == x[0];
            if (m.getName().equals("hashCode")) return System.identityHashCode(p);
            return "Histo";
          }
          try { acao.fazer(m.getName(), x); } catch (Throwable t) { log("ouvinte " + m.getName() + " " + t); }
          return null;
        } });
  }

  /** Na thread do histograma: a mesma conta do Pro e o desenho na thread principal (um quadro por vez). */
  private static void dados(int[] y) {
    final View h = vista;
    if (h == null || !aberto || pintando) return;
    final int pico = HistoCalc.suavizar(y);
    final boolean lim = limitada;
    final int[] pontos = HistoCalc.expandir(y, lim);
    if (pico < 0 || pontos == null) return;
    pintando = true;
    ui.post(new Runnable() { public void run() {
      try {
        Object g = h.getClass().getMethod("getHistogram").invoke(h);
        g.getClass().getMethod("a", int[].class, int.class, boolean.class).invoke(g, pontos, pico, lim);
      } catch (Throwable t) { log("desenho " + t); }
      pintando = false;
    } });
  }

  /** O quadro e o botao acompanham o celular deitado, como os icones do app. */
  private static void girar(Activity a) {
    sensor = new OrientationEventListener(a) {
      @Override public void onOrientationChanged(int o) {
        int g = HistoCalc.giroDaTela(o);
        if (g >= 0 && g != giro) { giro = g; aplicarGiro(); }
      }
    };
    sensor.enable();
    aplicarGiro();
  }

  static boolean emPe() { return giro % 180 == 0; }
  private static void aplicarGiro() {
    Fx.formatoGirou();
    View h = vista;
    if (h == null) return;
    try { h.getClass().getMethod("f", int.class).invoke(h, giro); } catch (Throwable t) { log("giro " + t); }
    LenteInfo.girar(giro);
  }

  private static void log(String s) { Log.i("CloneFix", "histo: " + s); }
}
