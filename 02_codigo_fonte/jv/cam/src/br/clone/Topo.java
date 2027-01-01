package br.clone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * Segunda fileira no topo (pedido do Ique): os botoes que ficavam soltos sobre a previa (grade, ocultar controles,
 * ajustes do Pro) sobem para a faixa preta, todos com o desenho do mesmo tamanho, mais o botao de editar a barra.
 * Respeita no maximo 8 icones por fileira (ate 2 fileiras = 16). O original nao muda de lugar na hierarquia: fica
 * invisivel onde esta e e desenhado numa copia la em cima; o toque na copia clica nele. debug.clone.topo=0 devolve tudo.
 */
public final class Topo {
  private Topo() {}

  private static final String[] IDS = {"desc:Grades e guias", "desc:Brilho máximo da tela", "display_off_button", "preset_button"};
  private static final String[] CHAVES = {"GRADE_BOTAO", "BRILHO_BOTAO", "display_off_button", "preset_button"};
  private static final Copia[] copias = new Copia[IDS.length];
  private static Lapis lapis;
  private static Seta seta;
  private static boolean expandida;   // Video: a fileira nasce recolhida atras da seta
  private static final long ABERTA_MS = 5000;
  private static final Runnable RECOLHER = new Runnable() { public void run() { expandida = false; refazer(); } };
  private static java.lang.ref.WeakReference<Activity> dono = new java.lang.ref.WeakReference<Activity>(null);

  static boolean semLapis;   // sem faixa preta nao ha lapis: a engrenagem nao pode ser escondida
  private static final View[] vistos = new View[IDS.length];
  private static SurfaceView previa;
  private static long assinado;
  private static boolean pendente;
  private static long ultimoBusca;

  private static boolean video() { return Caps.appMode == 1 || Caps.appMode == 36; }

  private static void refazer() {
    Activity a = dono.get();
    if (a != null && !a.isDestroyed()) conferir(a);
  }

  /** O gravador mudou de estado: gravando, a fileira do Video se recolhe. */
  static void gravando() {
    if (Gravando.ativa()) expandida = false;
    refazer();
  }

  /** (Re)conta os 5 s ate recolher. */
  private static void segurar(View v) {
    v.removeCallbacks(RECOLHER);
    v.postDelayed(RECOLHER, ABERTA_MS);
  }

  /** Os botoes da segunda fileira que existem no modo atual (para o editor). */
  static java.util.ArrayList<String> presentes() {
    java.util.ArrayList<String> r = new java.util.ArrayList<String>();
    for (int i = 0; i < CHAVES.length; i++) if (vistos[i] != null && vistos[i].isAttachedToWindow() && vistos[i].isShown()) r.add(CHAVES[i]);
    return r;
  }

  /** Barato, a cada desenho: mudou a tela, o lugar da previa ou a visibilidade de um original, confere de novo. */
  private static long assinatura(ViewGroup decor) {
    long s = decor.getWidth() * 31L + decor.getHeight();
    if (previa != null) {
      RectF p = Desvia.naTela(previa);   // deitado a camada do app e a de retrato girada
      s = ((s * 31 + Math.round(p.left)) * 31 + Math.round(p.top)) * 31 + Math.round(p.width());
      s = s * 31 + Math.round(p.height());
    }
    int cc = decor.getChildCount();
    s = s * 31 + cc;
    for (View v : vistos) s = s * 3 + (v == null ? 0 : v.isShown() ? 2 : 1);
    s = s * 131 + Caps.appMode * 4 + (expandida ? 1 : 0) + (Gravando.ativa() ? 2 : 0);
    return s;
  }

  private static void vigiar(final Activity a, final ViewGroup decor) {
    decor.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      public boolean onPreDraw() {
        boolean falta = false;
        for (View vv : vistos) if (vv == null) { falta = true; break; }
        long agora = android.os.SystemClock.uptimeMillis();
        if (!pendente && dono.get() == a && (assinatura(decor) != assinado || (falta && agora - ultimoBusca > 600))) {
          ultimoBusca = agora;
          pendente = true;
          decor.post(new Runnable() { public void run() { pendente = false; conferir(a); } });
        }
        return true;
      }
    });
  }

  public static void conferir(final Activity a) {
    try {
      BarraTopo.restaurarIndicadores(a);
      ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
      if (dono.get() != a) {
        for (int i = 0; i < copias.length; i++) { copias[i] = null; vistos[i] = null; }
        lapis = null;
        seta = null;
        expandida = false;
        dono =new java.lang.ref.WeakReference<Activity>(a);
        vigiar(a, decor);
      }
      SurfaceView sv = previa = Monitor.previa(decor, null);
      float d = a.getResources().getDisplayMetrics().density;
      int lado = Math.round(40 * d);
      RectF na = sv == null ? new RectF() : Desvia.naTela(sv);
      int[] p = { Math.round(na.left), Math.round(na.top) };
      int pw = Math.round(na.width()), ph = Math.round(na.height());
      // deitado a faixa preta fica dos lados: usa a da barra principal (a menor margem) e empilha na vertical
      boolean deitado = decor.getWidth() > decor.getHeight();
      int topo = p[1] - lado - Math.round(6 * d);   // logo acima da previa
      int esq = p[0], dir = decor.getWidth() - p[0] - pw;
      boolean cabe = deitado ? Math.min(esq, dir) >= Math.round(48 * d) : topo >= Math.round(64 * d);
      // no Video os icones nunca ficam sobre a previa: recolhidos atras da seta (debug.clone.toporecolhe=0 volta)
      boolean recolhe = video() && Fx.prop("debug.clone.toporecolhe", 1f) != 0f;
      if (!recolhe || Gravando.ativa()) expandida = false;
      boolean recolhida = recolhe && !expandida;
      boolean liga = Fx.prop("debug.clone.topo", 1f) != 0f && sv != null && (cabe || recolhe);   // sem faixa preta, no Foto fica como era
      if (liga && !cabe && !deitado) topo = p[1] + Math.round(6 * d);   // sem faixa: no canto de cima da previa
      if (sv != null) semLapis = !liga;
      int xLado = esq <= dir ? Math.max(0, esq - lado - Math.round(4 * d)) : Math.min(decor.getWidth() - lado, p[0] + pw + Math.round(4 * d));
      int gap = Math.round(12 * d);
      int passo = lado + gap;
      int passoLinha = lado + Math.round(4 * d);
      // em pe garante que 8 icones cabem na largura da tela
      if (!deitado && decor.getWidth() > 0) {
        int disp = decor.getWidth() - Math.round(20 * d);
        int maxPasso = disp / BarraCalc.MAX_POR_FILEIRA;
        if (maxPasso < passo) passo = Math.max(lado, maxPasso);
      } else if (deitado) {   // e na altura, deitado
        passo = Math.min(passo, Math.max(lado, (decor.getHeight() - Math.round(20 * d)) / BarraCalc.MAX_POR_FILEIRA));
      }
      // deitado a barra principal do app fica na mesma faixa: pula os lugares ja ocupados por um botao dela
      java.util.ArrayList<RectF> ocupado = new java.util.ArrayList<RectF>();
      if (deitado && liga) botoesDoApp(decor, Math.round(90 * d), ocupado);
      int vaga = 0;
      // a seta ocupa a primeira vaga livre; fica mesmo com tudo oculto (e o unico caminho ate o lapis no Video)
      if (liga && recolhe && !Gravando.ativa()) {
        if (seta == null) {
          seta = new Seta(a);
          seta.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
            expandida = !expandida;
            x.removeCallbacks(RECOLHER);
            if (expandida) segurar(x);
            refazer();
          } });
          decor.addView(seta, new FrameLayout.LayoutParams(lado, lado));
        }
        seta.setContentDescription(expandida ? "Recolher ícones" : "Mostrar ícones");
        seta.aberta = expandida;
        float x = 0, y = 0;
        for (; vaga <= 4 * BarraCalc.MAX_POR_FILEIRA; vaga++) {
          int fil = BarraCalc.fileira(vaga), col = BarraCalc.coluna(vaga);
          x = deitado ? xLado + (esq <= dir ? fil * passoLinha : -fil * passoLinha) : Math.round(10 * d) + col * passo;
          y = deitado ? Math.round(10 * d) + col * passo : topo - fil * passoLinha;
          if (!colide(ocupado, x, y, lado)) break;
        }
        seta.setX(x);
        seta.setY(y);
        seta.invalidate();
        vaga++;
      } else if (seta != null) { decor.removeView(seta); seta = null; }
      String fora = BarraTopo.ocultos();
      int indice = 0;
      for (int i = 0; i < IDS.length; i++) {
        Copia c = copias[i];
        View v = c == null ? null : c.origem;
        if (v == null || !v.isAttachedToWindow() || !v.isShown()) v = procurar(a, decor, IDS[i], p[0], p[1], pw, ph);
        if (v != null) vistos[i] = v;
        boolean escondido = BarraCalc.oculto(CHAVES[i], fora);
        // o "ocultar interface" escondido some mesmo sem faixa preta (religa no lapis)
        boolean ehOlho = "display_off_button".equals(CHAVES[i]);
        if (!liga && escondido && ehOlho && v != null) { soltar(i); v.setTransitionAlpha(0f); v.setClickable(false); continue; }
        if (!liga || v == null) { soltar(i); if (v != null && ehOlho) { v.setTransitionAlpha(1f); v.setClickable(true); } continue; }
        if (c == null || c.origem != v) {
          soltar(i);
          c = copias[i] = new Copia(a, v);
          decor.addView(c, new FrameLayout.LayoutParams(lado, lado));
        }
        // some sem sair do lugar (outro trecho do app mexe na posicao) e deixa de receber toque; o clique vem da copia
        v.setTransitionAlpha(0f);
        v.setClickable(false);
        c.setVisibility(escondido || recolhida ? View.GONE : View.VISIBLE);
        if (escondido || recolhida || indice >= BarraCalc.MAX_TOTAL) continue;
        int fil = BarraCalc.fileira(vaga);
        int col = BarraCalc.coluna(vaga);
        float x = deitado ? xLado + (esq <= dir ? fil * passoLinha : -fil * passoLinha) : Math.round(10 * d) + col * passo;
        float y = deitado ? Math.round(10 * d) + col * passo : topo - fil * passoLinha;
        if (colide(ocupado, x, y, lado) && vaga < 4 * BarraCalc.MAX_POR_FILEIRA) { vaga++; i--; continue; }   // tenta a proxima vaga
        c.setX(x);
        c.setY(y);
        vaga++;
        indice++;
        c.setContentDescription(v.getContentDescription());
        c.medir();
      }
      if (liga && !recolhida) {
        if (lapis == null) {
          lapis = new Lapis(a);
          lapis.setContentDescription("Editar ícones do topo");
          lapis.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { BarraTopo.editar(a); } });
          decor.addView(lapis, new FrameLayout.LayoutParams(lado, lado));
        }
        float x = 0, y = 0;
        for (; vaga <= 4 * BarraCalc.MAX_POR_FILEIRA; vaga++) {
          int fil = BarraCalc.fileira(vaga);
          int col = BarraCalc.coluna(vaga);
          x = deitado ? xLado + (esq <= dir ? fil * passoLinha : -fil * passoLinha) : Math.round(10 * d) + col * passo;
          y = deitado ? Math.round(10 * d) + col * passo : topo - fil * passoLinha;
          if (!colide(ocupado, x, y, lado)) break;
        }
        lapis.setX(x);
        lapis.setY(y);
      } else if (lapis != null) { decor.removeView(lapis); lapis = null; }
      assinado = assinatura(decor);
    } catch (Throwable t) { Fx.log("topo: " + t); }
  }

  /** Os botoes pequenos do proprio app que estao na tela (os nossos e os originais escondidos nao contam). */
  private static void botoesDoApp(View v, int maior, java.util.ArrayList<RectF> saida) {
    if (v.getVisibility() != View.VISIBLE || v.getAlpha() == 0f || v.getTransitionAlpha() == 0f || v instanceof Copia || v instanceof Lapis || v instanceof Seta) return;
    if (v.isClickable() && v.getWidth() > 0 && v.getHeight() > 0 && v.getWidth() <= maior && v.getHeight() <= maior) saida.add(Desvia.naTela(v));
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) botoesDoApp(g.getChildAt(i), maior, saida);
    }
  }

  private static boolean colide(java.util.ArrayList<RectF> ocupado, float x, float y, int lado) {
    float folga = lado * 0.15f;   // a area de toque pode encostar, o desenho nao
    for (RectF r : ocupado) if (r.intersects(x + folga, y + folga, x + lado - folga, y + lado - folga)) return true;
    return false;
  }

  private static void soltar(int i) {
    Copia c = copias[i];
    if (c == null) return;
    c.origem.setTransitionAlpha(1f);
    c.origem.setClickable(true);
    if (c.getParent() instanceof ViewGroup) ((ViewGroup) c.getParent()).removeView(c);
    copias[i] = null;
  }

  /** O botao visivel que esta sobre a previa; a grade e reconhecida pela descricao. */
  private static View procurar(Activity a, View raiz, String id, int px, int py, int pw, int ph) {
    if (!raiz.isShown() || raiz instanceof Copia) return null;
    boolean e = id.startsWith("desc:") ? id.substring(5).contentEquals(String.valueOf(raiz.getContentDescription()))
        : raiz.getId() != View.NO_ID && raiz.getId() == a.getResources().getIdentifier(id, "id", a.getPackageName());
    if (e && raiz.getWidth() > 0) {
      RectF l = Desvia.naTela(raiz);
      float cx = l.centerX(), cy = l.centerY();   // pelo centro, dentro da previa
      if (cx >= px && cx <= px + pw && cy >= py && cy <= py + ph) return raiz;
    }
    if (!(raiz instanceof ViewGroup)) return null;
    ViewGroup g = (ViewGroup) raiz;
    for (int i = 0; i < g.getChildCount(); i++) {
      View r = procurar(a, g.getChildAt(i), id, px, py, pw, ph);
      if (r != null) return r;
    }
    return null;
  }

  /** O desenho do original, recortado no traco claro e posto sempre no mesmo tamanho. */
  private static final class Copia extends View {
    final View origem;
    private Bitmap traco;
    private final android.graphics.Rect claro = new android.graphics.Rect();
    private final RectF destino = new RectF();
    private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);

    Copia(Activity a, View v) {
      super(a);
      origem = v;
      setOnClickListener(new OnClickListener() { public void onClick(View x) {
        if (expandida && seta != null) segurar(seta);
        origem.performClick();
      } });
    }

    void medir() {
      int w = origem.getWidth(), h = origem.getHeight();
      if (w <= 0 || h <= 0) return;
      if (traco == null || traco.getWidth() != w || traco.getHeight() != h) traco = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
      traco.eraseColor(0);
      origem.draw(new Canvas(traco));
      int[] px = new int[w * h];
      traco.getPixels(px, 0, w, 0, 0, w, h);
      int x0 = w, y0 = h, x1 = -1, y1 = -1;
      for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
        int c = px[y * w + x];
        if (Color.alpha(c) < 140 || Color.red(c) + Color.green(c) + Color.blue(c) < 420) continue;   // fundo escuro nao conta
        if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y;
      }
      if (x1 < 0) claro.set(0, 0, w, h); else claro.set(x0, y0, x1 + 1, y1 + 1);
      invalidate();
    }

    @Override protected void onDraw(Canvas c) {
      if (traco == null || claro.isEmpty()) return;
      float alvo = 16f * getResources().getDisplayMetrics().density;   // a altura dos icones da barra de cima
      float s = alvo / Math.max(claro.width(), claro.height());
      float w = claro.width() * s, h = claro.height() * s;
      destino.set((getWidth() - w) / 2f, (getHeight() - h) / 2f, (getWidth() + w) / 2f, (getHeight() + h) / 2f);
      c.drawBitmap(traco, claro, destino, p);
    }
  }

  /** A seta que abre e fecha a fileira no Video. */
  private static final class Seta extends View {
    boolean aberta;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    Seta(Activity a) { super(a); }
    @Override protected void onDraw(Canvas c) {
      float d = getResources().getDisplayMetrics().density, x = getWidth() / 2f, y = getHeight() / 2f, m = 7 * d, a = aberta ? -3 * d : 3 * d;
      p.setColor(0x66000000);
      c.drawCircle(x, y, 13 * d, p);
      p.setColor(0xFFFFFFFF);
      p.setStrokeWidth(1.8f * d);
      p.setStrokeCap(Paint.Cap.ROUND);
      c.drawLine(x - m, y - a, x, y + a, p);
      c.drawLine(x, y + a, x + m, y - a, p);
    }
  }

  private static final class Lapis extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    Lapis(Activity a) { super(a); }
    @Override protected void onDraw(Canvas c) {
      float d = getResources().getDisplayMetrics().density, x = getWidth() / 2f, y = getHeight() / 2f, m = 8 * d;
      p.setColor(0xFFFFFFFF);
      p.setStrokeWidth(1.6f * d);
      p.setStrokeCap(Paint.Cap.ROUND);
      c.drawLine(x - m, y + m, x - m + 3 * d, y + m - 3 * d, p);        // ponta
      c.drawLine(x - m + 3 * d, y + m - 3 * d, x + m - 2 * d, y - m + 2 * d, p);
      c.drawLine(x - m + 3 * d, y + m, x + m, y + m, p);                // risco
    }
  }
}
