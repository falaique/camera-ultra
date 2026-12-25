package br.clone;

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
import java.lang.ref.WeakReference;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Histograma do Pro no modo Foto: a mesma view (HistogramView) e o mesmo motor (HistogramPreviewCallback).
 *  Fica no canto de cima a direita, a 7,7% da altura como no Pro. Tocar abre e fecha o quadro; a escolha e salva.
 *  debug.clone.histo=0 desliga. */
public final class Histo {
  private Histo() {}

  private static final Handler ui = new Handler(Looper.getMainLooper());
  private static final AtomicBoolean pendente = new AtomicBoolean();
  private static volatile WeakReference<Activity> alvo = new WeakReference<Activity>(null);
  private static volatile boolean desligado, aberto, limitada, pintando;
  private static volatile View vista;
  private static WeakReference<Activity> dono = new WeakReference<Activity>(null);
  private static OrientationEventListener sensor;
  private static int giro;
  private static Object ouvinteVista, ouvinteDados, ouvinteFaixa;

  /** v8/w.isEnabled(): no Foto o motor do histograma vale pelo liga/desliga, sem a condicao do modo Pro. */
  public static boolean noFoto() { return Caps.appMode == 0 && !desligado; }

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
      desligado = Fx.prop("debug.clone.histo", 1f) == 0f;
      if (desligado || Caps.appMode != 0) { tirar(); return; }
      if (vista == null || !vista.isAttachedToWindow() || dono.get() != a) por(a);
      if (vista != null) motor(a, aberto);
    } catch (Throwable t) { log("conferir " + t); }
  }

  private static int id(Activity a, String nome) { return a.getResources().getIdentifier(nome, "id", a.getPackageName()); }
  private static int medida(Activity a, String nome) {
    return a.getResources().getDimensionPixelSize(a.getResources().getIdentifier(nome, "dimen", a.getPackageName()));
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
    lp.topMargin = Math.round(camada.getHeight() * 0.077f);
    camada.addView(h, lp);
    vista = h;
    dono = new WeakReference<Activity>(a);
    girar(a);
    log("na tela, aberto=" + aberto);
  }

  private static void tirar() {
    View h = vista;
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
      motor(a, aberto);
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

  private static void aplicarGiro() {
    View h = vista;
    if (h == null) return;
    try { h.getClass().getMethod("f", int.class).invoke(h, giro); } catch (Throwable t) { log("giro " + t); }
  }

  private static void log(String s) { Log.i("CloneFix", "histo: " + s); }
}
