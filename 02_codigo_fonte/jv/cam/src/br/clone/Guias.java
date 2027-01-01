package br.clone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.RectF;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Gravity;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

/** Grades e guias numa lista so (nenhuma, tercos 3x3, redes, aurea, mira) mais o nivel, com uma escolha para Foto e outra
 *  para Video. A grade e o nivel sao os da Samsung (GUIDE_LINE e GUIDE_LINE_TYPE); as guias sao desenhadas aqui. A lista
 *  abre na tela "Grades e guias" dos ajustes ou pelo botao da grade sobre a previa. Na Simultanea vai uma guia em cada
 *  video; com o aparelho de lado a guia acompanha a pessoa. debug.clone.grade=0 volta a tela antiga sem o botao. */
public final class Guias {
  static final String CHAVE = "clone_guia";   // escolha antiga (so guias), lida uma vez para nao perder a preferencia
  private static final String[] ROTULOS = { "Nenhuma", "Grade 3×3 (terços)", "Reels e TikTok", "Stories", "Feed 4:5", "Quadrado", "Proporção áurea", "Mira central", "Cinema 2,39:1", "Área segura (90% e 80%)" };
  private static final String[] GRUPOS = { "foto", "video" }, NOMES = { "Foto", "Vídeo" };
  private static final int TERCOS = 9;   // so na Simultanea, onde a grade da Samsung nao aparece (depois das de GuiasCalc)
  private static View botao;
  private static int lado = -1;   // para onde esta o "em cima" da pessoa; -1 ainda sem leitura
  private static View tela;
  private static String visto = "";
  private static SurfaceView ouvida;
  /** A previa mudou de tamanho ou de lugar sem sessao nova (tela girada, por exemplo): refaz a camada. */
  private static final View.OnLayoutChangeListener MUDOU = new View.OnLayoutChangeListener() {
    public void onLayoutChange(View v, int e, int t, int d, int b, int e0, int t0, int d0, int b0) {
      if (e == e0 && t == t0 && d == d0 && b == b0) return;
      v.post(new Runnable() { public void run() { Activity a = Fx.atividade(); if (a != null) conferir(a); } });
    }
  };

  private Guias() {}

  /** 0 = Foto e afins; 1 = modos que gravam (Video, Timelapse, Video Pro, Simultanea). */
  private static int grupo() {
    int m = Caps.appMode;
    return m == 1 || m == 12 || m == 36 || m == 42 ? 1 : 0;
  }

  private static boolean ligada() { return Fx.prop("debug.clone.grade", 1f) != 0f; }

  private static String ler(String chave) {
    SharedPreferences p = Fx.prefs();
    Object v = p == null ? null : p.getAll().get(chave);
    return v == null ? null : String.valueOf(v);
  }

  /** Posicao em ROTULOS; -1 se o grupo ainda nao tem escolha. */
  private static int lista(int grupo) {
    try { String v = ler("clone_grade_" + GRUPOS[grupo]); return v == null ? -1 : Integer.parseInt(v); }
    catch (Throwable t) { return -1; }
  }

  private static boolean nivel(int grupo) { return "1".equals(ler("clone_nivel_" + GRUPOS[grupo])); }

  private static void gravar(int grupo, int opcao, boolean comNivel) {
    SharedPreferences p = Fx.prefs();
    if (p == null) return;
    p.edit().putString("clone_grade_" + GRUPOS[grupo], String.valueOf(opcao)).putString("clone_nivel_" + GRUPOS[grupo], comNivel ? "1" : "0").apply();
    Fx.log("guias: " + GRUPOS[grupo] + " = " + ROTULOS[opcao] + (comNivel ? " + nivel" : ""));
  }

  /** Primeira vez: os dois grupos nascem iguais ao que a pessoa ja usava. */
  private static void semear() {
    if (lista(0) >= 0 && lista(1) >= 0) return;
    int[] s = Fx.gradeLer();
    if (s == null) return;   // ajustes da Samsung ainda nao disponiveis
    int antiga = escolhidaAntiga();
    boolean grade = s[0] != 0 && s[1] != 2, comNivel = s[0] != 0 && s[1] != 1;
    int opcao = antiga > 0 && antiga < ROTULOS.length - 1 ? antiga + 1 : grade ? 1 : 0;
    for (int k = 0; k < 2; k++) if (lista(k) < 0) gravar(k, opcao, comNivel);
  }

  private static boolean panoDesligouGrade;

  /** Poe na Samsung a grade e o nivel do grupo atual. O que foi gravado fica anotado: se o valor da Samsung aparecer
   *  diferente, a pessoa mexeu no interruptor dos ajustes dela, e a mudanca entra na escolha do grupo. */
  private static void aplicarSamsung() {
    int k = grupo();
    int[] tem = Fx.gradeLer();
    if (tem == null || lista(k) < 0) return;   // ajustes ainda nao lidos, ou modo que trava a grade
    String anotado = ler("clone_grade_escrito");
    if (panoDesligouGrade) panoDesligouGrade = false;
    else if (anotado != null && !anotado.equals(marca(tem))) adotar(k, tem);
    int opcao = lista(k);
    boolean grade = opcao == 1, comNivel = nivel(k);
    Fx.gradePor(grade || comNivel ? 1 : 0, grade && comNivel ? 0 : grade ? 1 : 2);
    int[] ficou = Fx.gradeLer();
    SharedPreferences p = Fx.prefs();
    if (ficou != null && p != null && !marca(ficou).equals(anotado)) p.edit().putString("clone_grade_escrito", marca(ficou)).apply();
  }

  private static String marca(int[] s) { return s[0] == 0 ? "0" : "1," + s[1]; }

  private static void adotar(int k, int[] s) {
    boolean grade = s[0] != 0 && s[1] != 2, comNivel = s[0] != 0 && s[1] != 1;
    int opcao = lista(k);
    gravar(k, grade ? 1 : opcao == 1 ? 0 : opcao, comNivel);
  }

  private static int escolhida() {
    int f = (int) Fx.prop("debug.clone.guia", -1f);
    if (f >= 0) return f;
    if (!ligada()) return escolhidaAntiga();
    int o = lista(grupo());
    return o < 0 ? escolhidaAntiga() : o >= 2 ? o - 1 : o == 1 && Caps.appMode == 42 ? TERCOS : 0;
  }

  static void conferir(Activity a) {
    try {
      // fix218: Panoramica nao usa guias de enquadramento (debug.clone.panograde=1 devolve)
      if (Caps.appMode == 5 && Fx.prop("debug.clone.panograde", 0f) == 0f) {
        tirarBotao();
        tirar();
        tirar3();
        panoDesligouGrade = true;
        Fx.gradePor(0, 0);
        return;
      }
      if (ligada()) { semear(); aplicarSamsung(); if (Fx.naBarra("CLONE_GRADE_MENU")) tirarBotao(); else botao(a); } else tirarBotao();
      int g = escolhida();
      boolean recorte = Caps.appMode == 42 && Recorte.ligado();   // linhas da copia no outro formato
      SurfaceView sv = g == 0 && !recorte ? null : Monitor.previa(a.getWindow().getDecorView(), null);   // a maior que aparece
      if (sv == null) {
        if (ouvida != null) { ouvida.removeOnLayoutChangeListener(MUDOU); ouvida = null; }   // nao segurar a tela antiga
        tirar();
        tirar3();
        return;
      }
      ViewGroup pai = (ViewGroup) sv.getParent();
      if (ouvida != sv) {
        if (ouvida != null) ouvida.removeOnLayoutChangeListener(MUDOU);
        (ouvida = sv).addOnLayoutChangeListener(MUDOU);
      }
      if (tela == null || tela.getParent() != pai) {
        tirar();
        tela = new Tela(sv.getContext());
        View m = Monitor.camada();   // false color e opaco: a guia vai por cima dele
        int lugar = Math.max(pai.indexOfChild(sv), m != null && m.getParent() == pai ? pai.indexOfChild(m) : 0) + 1;
        pai.addView(tela, lugar, new ViewGroup.LayoutParams(sv.getWidth(), sv.getHeight()));
      }
      // o mesmo objeto de parametros que o pai criou: trocar por um simples derruba a medida (FrameLayout quer margens)
      ViewGroup.LayoutParams lp = tela.getLayoutParams();
      if (lp.width != sv.getWidth() || lp.height != sv.getHeight()) {
        lp.width = sv.getWidth();
        lp.height = sv.getHeight();
        tela.setLayoutParams(lp);
      }
      String como = g + (recorte ? " +copia " : " ") + sv.getWidth() + "x" + sv.getHeight();
      if (!como.equals(visto)) Fx.log("guias: " + (visto = como));
      ((Tela) tela).guia = g;
      ((Tela) tela).recorte = recorte;
      ((Tela) tela).dona = a;
      tela.setX(sv.getX());
      tela.setY(sv.getY());
      tela.invalidate();
      terceira(a, pai, g);
    } catch (Throwable t) { Fx.log("guias: " + t); }
  }

  /** Botao da grade sobre a previa, abaixo do olho: abre a lista do modo em que se esta. */
  private static void botao(final Activity a) {
    ViewGroup camada = (ViewGroup) a.findViewById(a.getResources().getIdentifier("shooting_mode_layer", "id", a.getPackageName()));
    if (camada == null || camada.getHeight() == 0) return;
    if (botao != null && botao.getParent() == camada) return;
    tirarBotao();
    View v = new Icone(a);
    v.setContentDescription("Grades e guias");
    v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { janela(a); } });
    float d = a.getResources().getDisplayMetrics().density;
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.round(36 * d), Math.round(36 * d), Gravity.TOP | Gravity.START);
    lp.leftMargin = Math.round(10 * d);
    lp.topMargin = Math.round(camada.getHeight() * 0.19f + 88 * d);   // embaixo do olho
    camada.addView(v, lp);
    Desvia.registra(a, v);
    botao = v;
    v.post(new Runnable() { public void run() { Topo.conferir(a); } });
    if (Esconde.ligado()) Esconde.conferir(a);   // controles escondidos: o botao novo entra escondido
  }

  /** Toque no icone da barra de cima: a mesma lista do botao flutuante. */
  static void abrir(Activity a) { janela(a); }
  /** Ha grade, guia ou nivel no modo atual? (a 3x3 e desenhada pelo app, por isso nao vale so escolhida()) */
  static boolean temGrade() {
    try {
      int k = grupo(), o = lista(k);
      return o > 0 || nivel(k) || (o < 0 && escolhida() != 0);
    } catch (Throwable t) { return false; }
  }

  private static void tirarBotao() {
    if (botao != null && botao.getParent() instanceof ViewGroup) ((ViewGroup) botao.getParent()).removeView(botao);
    botao = null;
  }

  private static void janela(final Activity a) {
    final int k = grupo();
    float d = a.getResources().getDisplayMetrics().density;
    // as vistas com o tema do dialogo (escuro): com o contexto da tela clara o texto saia quase preto
    Context dc = new android.view.ContextThemeWrapper(a, android.R.style.Theme_DeviceDefault_Dialog_Alert);
    ScrollView rola = new ScrollView(dc);
    LinearLayout caixa = new LinearLayout(dc);
    caixa.setOrientation(LinearLayout.VERTICAL);
    caixa.setPadding((int) (16 * d), (int) (6 * d), (int) (16 * d), 0);
    opcoes(dc, caixa, k, new Runnable() { public void run() { aplicarSamsung(); conferir(a); Fx.icone("CLONE_GRADE_MENU", temGrade()); } });
    rola.addView(caixa);
    new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        .setTitle("Grades e guias — " + NOMES[k]).setView(rola).setPositiveButton("OK", null).show();
  }

  /** A lista de um grupo e a chave do nivel. */
  private static void opcoes(Context c, LinearLayout caixa, final int k, final Runnable depois) {
    float d = c.getResources().getDisplayMetrics().density;
    final RadioGroup grupo = new RadioGroup(c);
    final CheckBox comNivel = new CheckBox(c);
    int atual = Math.max(0, lista(k));
    for (int i = 0; i < ROTULOS.length; i++) {
      RadioButton b = new RadioButton(c);
      b.setId(View.generateViewId());
      b.setTag(Integer.valueOf(i));
      b.setText(ROTULOS[i]);
      b.setTextSize(17);
      b.setMinHeight((int) (46 * d));
      b.setPadding((int) (14 * d), 0, 0, 0);
      grupo.addView(b, new RadioGroup.LayoutParams(-1, -2));
      if (i == atual) grupo.check(b.getId());
    }
    comNivel.setText("Mostrar o nível (horizonte)");
    comNivel.setTextSize(17);
    comNivel.setMinHeight((int) (52 * d));
    comNivel.setPadding((int) (14 * d), 0, 0, 0);
    comNivel.setChecked(nivel(k));
    grupo.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
      public void onCheckedChanged(RadioGroup g, int id) {
        View b = g.findViewById(id);
        if (b == null) return;
        gravar(k, (Integer) b.getTag(), comNivel.isChecked());
        if (depois != null) depois.run();
      }
    });
    comNivel.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      public void onCheckedChanged(CompoundButton x, boolean sim) {
        gravar(k, Math.max(0, lista(k)), sim);
        if (depois != null) depois.run();
      }
    });
    caixa.addView(grupo, new LinearLayout.LayoutParams(-1, -2));
    caixa.addView(comNivel, new LinearLayout.LayoutParams(-1, -2));
  }

  /** CompositionGuideLinesActivity.onResume: no lugar do liga/desliga e da lista da Samsung, uma lista por grupo. */
  public static void naTela(final Activity a) {
    try {
      if (!ligada()) return;
      View lista = a.findViewById(a.getResources().getIdentifier("dragList", "id", a.getPackageName()));
      if (lista == null || !(lista.getParent() instanceof LinearLayout)) { Fx.log("guias: tela de grades sem lugar"); return; }
      final LinearLayout caixa = (LinearLayout) lista.getParent();
      lista.setVisibility(View.GONE);
      escondeChave(a.getWindow().getDecorView());
      View velho = caixa.findViewWithTag(CHAVE);
      if (velho != null) caixa.removeView(velho);
      semear();
      float d = a.getResources().getDisplayMetrics().density;
      int m = (int) (20 * d);
      ScrollView rola = new ScrollView(a);
      rola.setTag(CHAVE);
      LinearLayout nosso = new LinearLayout(a);
      nosso.setOrientation(LinearLayout.VERTICAL);
      int cor = a.getResources().getIdentifier("theme_list_color", "color", a.getPackageName());
      for (int k = 0; k < 2; k++) {
        TextView titulo = new TextView(a);
        titulo.setText(k == 0 ? "No modo Foto" : "Nos modos de vídeo");
        titulo.setTextSize(14);
        titulo.setAlpha(0.7f);
        titulo.setPadding(m + (int) (4 * d), m, m, (int) (8 * d));
        nosso.addView(titulo);
        LinearLayout cartao = new LinearLayout(a);
        cartao.setOrientation(LinearLayout.VERTICAL);
        cartao.setPadding(m, (int) (6 * d), m, (int) (6 * d));
        if (cor != 0) {
          GradientDrawable fundo = new GradientDrawable();
          fundo.setColor(a.getColor(cor));
          fundo.setCornerRadius(26 * d);
          cartao.setBackground(fundo);
        }
        opcoes(a, cartao, k, null);
        nosso.addView(cartao, new LinearLayout.LayoutParams(-1, -2));
      }
      TextView nota = new TextView(a);
      nota.setText("As guias não saem na foto nem no vídeo. Na gravação simultânea aparece uma em cada vídeo. O botão da grade sobre a prévia abre a lista do modo atual.");
      nota.setTextSize(13);
      nota.setAlpha(0.6f);
      nota.setPadding(m + (int) (4 * d), (int) (8 * d), m, m);
      nosso.addView(nota);
      rola.addView(nosso);
      caixa.addView(rola, new LinearLayout.LayoutParams(-1, 0, 1f));
    } catch (Throwable t) { Fx.log("guias: tela " + t); }
  }

  private static void escondeChave(View v) {
    if (v.getClass().getName().endsWith("SwitchBar")) { v.setVisibility(View.GONE); return; }
    if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) escondeChave(((ViewGroup) v).getChildAt(i));
  }

  private static int escolhidaAntiga() {
    try { String v = ler(CHAVE); return v == null ? 0 : Integer.parseInt(v); }
    catch (Throwable t) { return 0; }
  }

  private static final class Icone extends View {
    private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
    Icone(Context c) { super(c); }
    @Override protected void onDraw(Canvas c) {
      float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy);
      tinta.setStyle(Paint.Style.FILL);
      tinta.setColor(0x66000000);
      c.drawCircle(cx, cy, r, tinta);
      tinta.setColor(0xFFFCFCFC);
      tinta.setStrokeWidth(r * 0.08f);
      float l = r * 0.5f;
      for (float f : new float[] { -l / 3f, l / 3f }) {
        c.drawLine(cx + f, cy - l, cx + f, cy + l, tinta);
        c.drawLine(cx - l, cy + f, cx + l, cy + f, tinta);
      }
    }
  }

  private static void tirar() {
    if (tela != null && tela.getParent() != null) ((ViewGroup) tela.getParent()).removeView(tela);
    tela = null;
  }

  // Simultanea com a previa da 3a lente: o quadro dela tem a propria folha de guias
  private static View tela3;
  private static void tirar3() {
    if (tela3 != null && tela3.getParent() != null) ((ViewGroup) tela3.getParent()).removeView(tela3);
    tela3 = null;
  }
  private static void terceira(Activity a, ViewGroup pai, int g) {
    View q = Caps.appMode == 42 && g != 0 ? Simul3.quadroPrevia() : null;
    if (q == null || q.getParent() != pai || q.getWidth() <= 0) { tirar3(); return; }
    if (tela3 == null || tela3.getParent() != pai) {
      tirar3();
      tela3 = new Tela(q.getContext());
      pai.addView(tela3, pai.indexOfChild(q) + 1, new ViewGroup.LayoutParams(q.getWidth(), q.getHeight()));
    }
    ViewGroup.LayoutParams lp = tela3.getLayoutParams();
    if (lp.width != q.getWidth() || lp.height != q.getHeight()) {
      lp.width = q.getWidth();
      lp.height = q.getHeight();
      tela3.setLayoutParams(lp);
    }
    Tela t = (Tela) tela3;
    t.guia = g;
    t.dona = a;
    t.soUma = true;
    t.setX(q.getX());
    t.setY(q.getY());
    t.invalidate();
  }

  private static final class Tela extends View {
    int guia;
    boolean recorte, soUma;
    Activity dona;
    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG), fora = new Paint(), tracos = new Paint(Paint.ANTI_ALIAS_FLAG), masc = new Paint();

    Tela(Context c) {
      super(c);
      float d = c.getResources().getDisplayMetrics().density;
      linha.setStyle(Paint.Style.STROKE);
      linha.setStrokeWidth(d);
      linha.setColor(0xB3FFFFFF);
      tracos.set(linha);
      tracos.setColor(0xCC4AB8FF);
      tracos.setPathEffect(new DashPathEffect(new float[] { 8 * d, 6 * d }, 0));
      fora.setColor(0x66000000);
    }

    private SensorEventListener sensor;

    /** So escuta o sensor enquanto a camada aparece. */
    private void ouve(boolean sim) {
      SensorManager sm = (SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
      if (sm == null || sim == (sensor != null)) return;
      if (!sim) { sm.unregisterListener(sensor); sensor = null; return; }
      Sensor s = sm.getDefaultSensor(Sensor.TYPE_GRAVITY);
      if (s == null) s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
      if (s == null) return;
      sensor = new SensorEventListener() {
        public void onSensorChanged(SensorEvent e) {
          int n = GuiasCalc.lado(e.values[0], e.values[1], lado);
          if (n != lado) { lado = n; invalidate(); }
        }
        public void onAccuracyChanged(Sensor x, int y) { }
      };
      sm.registerListener(sensor, s, SensorManager.SENSOR_DELAY_UI);
    }

    @Override
    protected void onWindowVisibilityChanged(int v) {
      super.onWindowVisibilityChanged(v);
      ouve(v == VISIBLE);
    }

    @Override
    protected void onDetachedFromWindow() {
      ouve(false);
      super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas c) {
      boolean dupla = !soUma && Caps.appMode == 42 && Fx.prop("debug.clone.simul", 1f) != 0f;
      int rot = getDisplay() == null ? 0 : getDisplay().getRotation();
      int g = GuiasCalc.giro(lado, rot);
      // gravacao dupla do Video: 1 = janela pequena (PiP), 2 e 3 = tela dividida
      int duplo = dona == null || Fx.prop("debug.clone.guiadupla", 1f) == 0f ? 0 : Fx.duplaVideo(dona);
      RectF pip = duplo == 1 ? janelinha() : null;
      float[][] imagens = duplo >= 2 ? GuiasCalc.metades(GuiasCalc.ladoALado(duplo, rot), getWidth(), getHeight())
          : GuiasCalc.imagens(dupla, getWidth(), getHeight());
      for (float[] r : imagens) uma(c, r, g, pip);
      if (recorte && dupla && duplo < 2) faixaDaCopia(c, rot);
      if (pip != null) uma(c, new float[] { pip.left, pip.top, pip.right, pip.bottom }, g, null);
    }

    /** Na imagem da lente 2, o que vai para a copia no outro formato: a faixa central (81/256 do quadro 16:9) ao longo do
     *  lado comprido do sensor (na janela: vertical com a tela em pe, horizontal com a tela girada). A lente 2 fica
     *  embaixo, ou em cima na rotacao 3; com as imagens lado a lado, na esquerda.
     *  fix215: mascara escura forte sobre a area cortada (debug.clone.vhmascara=0..255, padrao 204; 0 = so linhas). */
    private void faixaDaCopia(Canvas c, int rot) {
      float w = getWidth(), h = getHeight();
      float[] r = w > h ? new float[] { 0, 0, w / 2, h } : rot == 3 ? new float[] { 0, 0, w, h / 2 } : new float[] { 0, h / 2, w, h };
      float largura = r[2] - r[0], altura = r[3] - r[1];
      int alfa = Math.max(0, Math.min(255, Math.round(Fx.prop("debug.clone.vhmascara", 204f))));
      if (alfa > 0) masc.setColor(alfa << 24);
      if (rot % 2 != 0) {
        float meia = Math.max(largura, altura * 16f / 9f) * 81f / 512f, meio = (r[0] + r[2]) / 2f;
        float x1 = Math.max(r[0], meio - meia), x2 = Math.min(r[2], meio + meia);
        if (alfa > 0) {
          if (x1 > r[0]) c.drawRect(r[0], r[1], x1, r[3], masc);
          if (x2 < r[2]) c.drawRect(x2, r[1], r[2], r[3], masc);
        }
        c.drawLine(x1, r[1], x1, r[3], tracos);
        c.drawLine(x2, r[1], x2, r[3], tracos);
      } else {
        float meia = Math.max(altura, largura * 16f / 9f) * 81f / 512f, meio = (r[1] + r[3]) / 2f;
        float y1 = Math.max(r[1], meio - meia), y2 = Math.min(r[3], meio + meia);
        if (alfa > 0) {
          if (y1 > r[1]) c.drawRect(r[0], r[1], r[2], y1, masc);
          if (y2 < r[3]) c.drawRect(r[0], y2, r[2], r[3], masc);
        }
        c.drawLine(r[0], y1, r[2], y1, tracos);
        c.drawLine(r[0], y2, r[2], y2, tracos);
      }
    }

    private void uma(Canvas c, float[] r, int g, RectF tirar) {
      float largura = r[2] - r[0], altura = r[3] - r[1];
      float w = g == 90 || g == 270 ? altura : largura, h = g == 90 || g == 270 ? largura : altura;
      c.save();
      c.clipRect(r[0], r[1], r[2], r[3]);
      if (tirar != null) c.clipOutRect(tirar);
      c.translate((r[0] + r[2]) / 2, (r[1] + r[3]) / 2);
      c.rotate(g);
      c.translate(-w / 2, -h / 2);
      desenha(c, w, h);
      c.restore();
    }

    /** O quadro pequeno da gravacao dupla, nas medidas desta camada; null se nao aparece. */
    private RectF janelinha() {
      int id = dona.getResources().getIdentifier("dual_view_recording_dual_pip_rect", "id", dona.getPackageName());
      View p = id == 0 ? null : dona.findViewById(id);
      if (p == null || !p.isShown() || p.getWidth() == 0) return null;
      try {
        Object estado = p.getClass().getMethod("getPipState").invoke(p);
        if (estado instanceof Integer && ((Integer) estado).intValue() == 2) return null;
      } catch (Exception ignored) { }
      RectF r = Desvia.naTela(p), eu = Desvia.naTela(this);
      r.offset(-eu.left, -eu.top);
      return r;
    }

    /** A guia de uma imagem de w x h, ja nas medidas de quem olha. */
    private void desenha(Canvas c, float w, float h) {
      float[] q = GuiasCalc.quadro(guia, w, h), l = GuiasCalc.livre(guia, w, h);
      if (q != null) {
        c.drawRect(0, 0, w, q[1], fora);
        c.drawRect(0, q[3], w, h, fora);
        c.drawRect(0, q[1], q[0], q[3], fora);
        c.drawRect(q[2], q[1], w, q[3], fora);
        c.drawRect(q[0], q[1], q[2], q[3], linha);
      }
      if (l != null) c.drawRect(l[0], l[1], l[2], l[3], tracos);
      if (guia == TERCOS) for (float f : new float[] { 1f / 3f, 2f / 3f }) {
        c.drawLine(w * f, 0, w * f, h, linha);
        c.drawLine(0, h * f, w, h * f, linha);
      }
      if (guia == GuiasCalc.AUREA) for (float f : new float[] { 0.382f, 0.618f }) {
        c.drawLine(w * f, 0, w * f, h, linha);
        c.drawLine(0, h * f, w, h * f, linha);
      }
      if (guia == GuiasCalc.SEGURA) {
        float[] acao = GuiasCalc.segura(0.9f, w, h), titulo = GuiasCalc.segura(0.8f, w, h);
        c.drawRect(acao[0], acao[1], acao[2], acao[3], linha);
        c.drawRect(titulo[0], titulo[1], titulo[2], titulo[3], tracos);
      }
      if (guia == GuiasCalc.MIRA) {
        float r = Math.min(w, h) / 20;
        c.drawLine(w / 2 - r, h / 2, w / 2 + r, h / 2, linha);
        c.drawLine(w / 2, h / 2 - r, w / 2, h / 2 + r, linha);
        c.drawCircle(w / 2, h / 2, r / 2, linha);
      }
    }
  }
}
