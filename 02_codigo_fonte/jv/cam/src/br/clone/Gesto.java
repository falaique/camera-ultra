package br.clone;

import android.content.Context;
import android.graphics.PointF;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Display;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Botao de disparo: deslizar para a esquerda, a direita ou para baixo faz o que estiver escolhido para cada lado (nada,
 * rajada ou video rapido travado), e o toque longo e configuravel (padrao: nada). debug.clone.gesto=0 volta ao antigo
 * (so os lados).
 * Os lados sao do aparelho, como o "para baixo" da Samsung, entao valem tambem deitado.
 *
 * Chamado pelo smali de p9/g (deslize), p9/e e p9/c (toque longo) e CenterButtonView.
 * Campos ofuscados do CenterButtonView: i=views (a=contador, c=icone), j=ajudante (d=ponte, b=presenter),
 * l=estado do video rapido, t=contador visivel, u=rajada em curso, v=ignorar o proximo clique, z=ouvinte da trava.
 */
public final class Gesto {
  private static final String TAG = "CloneGesto";
  public static final int NADA = 0, RAJADA = 1, VIDEO = 2, AEB = 3;   // AEB: abre o bracketing (so no Foto)
  public static final String CHAVE_DESLIZAR = "clone_gesto_deslizar"; // 0: esquerda rajada, direita video; 1: invertido
  public static final String CHAVE_SEGURAR = "clone_gesto_segurar";   // 0: nada; 1: video enquanto segura; 2: rajada
  // uma acao por lado (0 nada, 1 rajada, 2 video); sem valor gravado, sai do antigo clone_gesto_deslizar
  public static final String CHAVE_ESQUERDA = "clone_gesto_esquerda", CHAVE_DIREITA = "clone_gesto_direita", CHAVE_BAIXO = "clone_gesto_baixo";
  public static final int PARA_BAIXO = 2;   // "sentido" do arrasto para baixo (os lados sao -1 e +1)

  private static int acao = NADA;          // o que o deslize atual faz
  private static int sentido;              // +1 direita do aparelho, -1 esquerda, PARA_BAIXO
  private static Object botaoGravar;       // video rapido esperando a camera liberar
  private static Object botaoTravar;       // video rapido esperando a gravacao para travar
  private static int tentativas;
  private static Object botaoSegurando;    // toque longo em rajada, dedo ainda no botao
  private static Handler ui;

  // ------------------------------------------------ parte sem Android (testada no PC)

  /** Deslocamento na tela -> {lado, baixo} do aparelho, pela rotacao do display. */
  public static float[] gira(int rot, float dx, float dy) {
    if (rot == 1) return new float[] {-dy, dx};
    if (rot == 2) return new float[] {-dx, -dy};
    if (rot == 3) return new float[] {dy, -dx};
    return new float[] {dx, dy};
  }

  /** Volta: deslocamento na tela que anda "lado" no aparelho. */
  public static float[] tela(int rot, float lado) {
    if (rot == 1) return new float[] {0, -lado};
    if (rot == 2) return new float[] {-lado, 0};
    if (rot == 3) return new float[] {0, lado};
    return new float[] {lado, 0};
  }

  /** Volta completa: deslocamento na tela que anda (lado, baixo) no aparelho. */
  public static float[] tela(int rot, float lado, float baixo) {
    if (rot == 1) return new float[] {baixo, -lado};
    if (rot == 2) return new float[] {-lado, -baixo};
    if (rot == 3) return new float[] {-baixo, lado};
    return new float[] {lado, baixo};
  }

  public static int sentidoDe(float lado, float baixo, float limiar) {
    if (baixo > limiar && baixo > Math.abs(lado)) return PARA_BAIXO;
    if (Math.abs(lado) <= limiar || Math.abs(lado) <= Math.abs(baixo)) return 0;
    return lado > 0 ? 1 : -1;
  }

  public static int acaoDe(int sentido, int opcao) {
    if (sentido == 0) return NADA;
    boolean esquerda = sentido < 0;
    return esquerda == (opcao == 0) ? RAJADA : VIDEO;
  }

  public static int acaoDe(int sentido, int esquerda, int direita, int baixo) {
    if (sentido == -1) return esquerda;
    if (sentido == 1) return direita;
    return sentido == PARA_BAIXO ? baixo : NADA;
  }

  // ------------------------------------------------ deslize (p9/g)

  public static boolean direcao(Context c, MotionEvent ev, PointF inicio, float limiar) {
    float[] p = aparelho(c, ev, inicio);
    int s = sentidoDe(p[0], p[1], limiar);
    if (s == 0) return false;
    int invertido = opcao(c, CHAVE_DESLIZAR);
    int a = acaoDe(s, invertido);
    if (Fx.prop("debug.clone.gesto", 1f) != 0f)
      a = acaoDe(s, opcao(c, CHAVE_ESQUERDA, acaoDe(-1, invertido)), opcao(c, CHAVE_DIREITA, acaoDe(1, invertido)), opcao(c, CHAVE_BAIXO, NADA));
    else if (s == PARA_BAIXO) return false;
    if (a == NADA || (a == AEB && Caps.appMode != 0 && Caps.appMode != 3)) return false;
    sentido = s;
    acao = a;
    return true;
  }

  /** p9/g.b(): quanto andou no lado escolhido, com o mesmo fator 1,5 da Samsung. */
  public static float distancia(Context c, MotionEvent ev, PointF inicio) {
    float[] p = aparelho(c, ev, inicio);
    return (sentido == PARA_BAIXO ? p[1] : p[0] * sentido) * 1.5f;
  }

  /** No lugar do n2() (que so descia o botao): leva icone e contador para o lado. */
  public static void arrasta(View botao, float g) {
    try {
      Object views = campo(botao, "i");
      View icone = (View) campo(views, "c");
      TextView contador = (TextView) campo(views, "a");
      float tam = (Float) campo(botao, "a");
      float d = Math.max(0f, g);
      semCorte(icone, botao);   // o disco saia cortado pela borda do botao
      if (acao == VIDEO || acao == AEB) contador.setVisibility(View.INVISIBLE);   // o "0" da rajada aparecia no gesto
      else if (tam * 0.5f < d)
        contador.setVisibility(Boolean.TRUE.equals(campo(botao, "t")) ? View.VISIBLE : View.INVISIBLE);
      if (Boolean.TRUE.equals(campo(botao, "u"))) return;   // rajada em curso: o icone fica
      int rot = rotacao(botao.getContext());
      boolean desce = sentido == PARA_BAIXO;
      float[] t = desce ? tela(rot, 0f, d) : tela(rot, sentido * d);
      icone.setTranslationX(t[0]);
      icone.setTranslationY(t[1]);
      float dc = d - tam * 0.5f - contador.getWidth() * 0.5f;
      float[] tc = desce ? tela(rot, 0f, dc) : tela(rot, sentido * dc);
      contador.setTranslationX(tc[0]);
      contador.setTranslationY(tc[1]);
    } catch (Throwable e) { Log.w(TAG, "arrasta", e); }
  }

  private static void semCorte(View v, View ate) {
    for (android.view.ViewParent p = v.getParent(); p instanceof android.view.ViewGroup; p = p.getParent()) {
      android.view.ViewGroup g = (android.view.ViewGroup) p;
      g.setClipChildren(false);
      g.setClipToPadding(false);
      g.setClipToOutline(false);
      if (g == ate.getParent()) break;
    }
  }

  public static void solta(View botao) {
    try {
      Object views = campo(botao, "i");
      for (String nome : new String[] {"c", "a"}) {
        View v = (View) campo(views, nome);
        v.animate().translationX(0f).translationY(0f).setDuration(150).start();
      }
    } catch (Throwable e) { Log.w(TAG, "solta", e); }
  }

  /** Deslize completo: o video roda aqui; a rajada segue o caminho da Samsung (J0). */
  public static boolean completo(View botao) {
    if (acao == AEB) return abreAeb(botao);
    if (acao != VIDEO) return false;
    try {
      sentido = 0;                  // o icone volta e nao segue mais o dedo
      setCampo(botao, "u", false);
      Object presenter = presenter(botao);
      presenter.getClass().getMethod("k1").invoke(presenter);   // cancela a foto preparada no toque
      botaoGravar = botao;
      tentativas = 0;
      ui().post(GRAVAR);
      solta(botao);
    } catch (Throwable e) { Log.w(TAG, "video", e); }
    return true;
  }

  private static boolean abreAeb(View botao) {
    try {
      sentido = 0;
      setCampo(botao, "u", false);
      Object presenter = presenter(botao);
      presenter.getClass().getMethod("k1").invoke(presenter);   // cancela a foto preparada no toque
      solta(botao);
      Context c = botao.getContext();
      while (!(c instanceof android.app.Activity) && c instanceof android.content.ContextWrapper) c = ((android.content.ContextWrapper) c).getBaseContext();
      Fx.aebAbrir(c);
    } catch (Throwable e) { Log.w(TAG, "aeb", e); }
    return true;
  }

  private static final Runnable GRAVAR = new Runnable() {
    @Override public void run() { tentaGravar(); }
  };

  /** A foto preparada no toque ainda ocupa a camera por alguns ms: grava quando ela liberar. */
  private static void tentaGravar() {
    Object botao = botaoGravar;
    if (botao == null) return;
    try {
      Object camera = campo(campo(botao, "j"), "a");
      if (Boolean.TRUE.equals(camera.getClass().getMethod("W").invoke(camera)) && ++tentativas < 100) {
        ui().postDelayed(GRAVAR, 20);
        return;
      }
      botaoGravar = null;
      Object presenter = presenter(botao), clique = clique(botao);
      setCampo(presenter, "h", clique);
      if (Boolean.TRUE.equals(metodo(presenter, "I0", clique).invoke(presenter, clique))) {
        Log.i(TAG, "video rapido por deslize, espera " + tentativas);
        botaoTravar = botao;
        tentativas = 0;
        ui().post(TRAVAR);
      } else {
        Log.i(TAG, "video rapido recusado, espera " + tentativas);
        botao.getClass().getMethod("q2").invoke(botao);
      }
    } catch (Throwable e) { botaoGravar = null; Log.w(TAG, "gravar", e); }
  }

  /** Dedo solto depois do deslize: devolve o icone; true = video, sem o fim de rajada. */
  public static boolean fimDoDeslize(View botao) {
    solta(botao);
    return acao == VIDEO || acao == AEB;
  }

  // ------------------------------------------------ trava do video rapido

  private static final Runnable TRAVAR = new Runnable() {
    @Override public void run() { tentaTravar(); }
  };

  private static void tentaTravar() {
    Object botao = botaoTravar;
    if (botao == null) return;
    try {
      String estado = String.valueOf(campo(botao, "l"));
      boolean ouvinte = campo(botao, "z") != null;
      tentativas++;
      if (ouvinte && "STARTING".equals(estado)) { travar(botao); return; }
      if ("STOPPING".equals(estado) || (tentativas > 10 && "IDLE".equals(estado))) {
        Log.i(TAG, "trava desistiu, estado " + estado);
        botaoTravar = null;
        return;
      }
      if (tentativas > 100) {
        Log.i(TAG, "trava no limite, estado " + estado + " ouvinte " + ouvinte);
        if (ouvinte) travar(botao);
        botaoTravar = null;
        return;
      }
      ui().postDelayed(TRAVAR, 30);
    } catch (Throwable e) { botaoTravar = null; Log.w(TAG, "travar", e); }
  }

  private static void travar(Object botao) throws Exception {
    botaoTravar = null;
    Object ok = botao.getClass().getMethod("cloneTravar").invoke(botao);
    Log.i(TAG, "video rapido travado " + ok + " apos " + tentativas);
  }

  /** onTouch: soltou antes de a gravacao comecar; nao parar, travar. */
  public static boolean soltou(View botao) {
    if (botaoTravar != botao) return false;
    try {
      if (campo(botao, "z") != null && "STARTING".equals(String.valueOf(campo(botao, "l")))) travar(botao);
    } catch (Throwable e) { Log.w(TAG, "soltou", e); }
    return true;
  }

  // ------------------------------------------------ toque longo (p9/e, p9/c)

  public static boolean segurarDesligado(Context c) { return opcao(c, CHAVE_SEGURAR) == 0; }

  /** Toque longo disparou: se for rajada, faz aqui no lugar do video rapido. */
  public static boolean segurou(View botao) {
    if (opcao(botao.getContext(), CHAVE_SEGURAR) != 2) return false;
    try {
      Object presenter = presenter(botao), clique = clique(botao);
      setCampo(botao, "u", true);
      setCampo(presenter, "h", clique);
      if (Boolean.TRUE.equals(metodo(presenter, "J0", clique).invoke(presenter, clique))) {
        setCampo(botao, "t", true);
        botaoSegurando = botao;
      } else {
        botao.getClass().getMethod("q2").invoke(botao);
      }
    } catch (Throwable e) { Log.w(TAG, "segurou", e); }
    return true;
  }

  public static void soltouSegurar() {
    Object botao = botaoSegurando;
    if (botao == null) return;
    botaoSegurando = null;
    try {
      setCampo(botao, "v", true);   // o clique que vem em seguida nao fotografa
      Object presenter = presenter(botao), clique = clique(botao);
      setCampo(presenter, "h", clique);
      metodo(presenter, "K0", clique).invoke(presenter, clique);
    } catch (Throwable e) { Log.w(TAG, "soltar", e); }
  }

  // ------------------------------------------------ apoio

  private static Handler ui() {
    if (ui == null) ui = new Handler(Looper.getMainLooper());
    return ui;
  }

  private static int rotacao(Context c) {
    Display d = c.getDisplay();
    return d == null ? 0 : d.getRotation();
  }

  private static float[] aparelho(Context c, MotionEvent ev, PointF inicio) {
    return gira(rotacao(c), ev.getRawX() - inicio.x, ev.getRawY() - inicio.y);
  }

  private static int opcao(Context c, String chave) { return opcao(c, chave, 0); }

  private static int opcao(Context c, String chave, int semValor) {
    try {
      return Integer.parseInt(c.getSharedPreferences(c.getPackageName() + "_preferences", 0).getString(chave, String.valueOf(semValor)));
    } catch (Exception e) { return semValor; }
  }

  private static Object presenter(Object botao) throws Exception {
    return campo(campo(campo(botao, "j"), "d"), "b");
  }

  private static Object clique(Object botao) throws Exception {
    return Class.forName("l9.p", false, botao.getClass().getClassLoader()).getField("VIEW_CLICK").get(null);
  }

  private static Method metodo(Object alvo, String nome, Object arg) throws Exception {
    return alvo.getClass().getMethod(nome, ((Enum<?>) arg).getDeclaringClass());
  }

  private static Field acha(Class<?> c, String nome) throws NoSuchFieldException {
    for (; c != null; c = c.getSuperclass()) {
      try {
        Field f = c.getDeclaredField(nome);
        f.setAccessible(true);
        return f;
      } catch (NoSuchFieldException e) { /* sobe */ }
    }
    throw new NoSuchFieldException(nome);
  }

  private static Object campo(Object o, String nome) throws Exception { return acha(o.getClass(), nome).get(o); }

  private static void setCampo(Object o, String nome, Object v) throws Exception { acha(o.getClass(), nome).set(o, v); }
}
