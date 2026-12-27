package br.clone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.ContentObserver;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Os LUTs da pessoa na faixa de filtros: o "+" no fim dela, o aviso enquanto converte, a lista que se refaz sem
 * reiniciar o app (pelo mesmo caminho da Samsung para "filtro instalado/removido"), a faixa que rola ate o LUT novo e o
 * aplica. Segurar um LUT e soltar sem arrastar pergunta se o remove (arrastar continua reordenando).
 * debug.clone.meuslut=0 tira o "+" e a remocao.
 */
public final class FaixaLut {
  private FaixaLut() {}

  private static final Handler MAO = new Handler(Looper.getMainLooper());

  // tudo daqui para baixo so no fio principal
  private static WeakReference<Activity> camera = new WeakReference<Activity>(null);
  private static int faltam, pedidos;                       // arquivos convertendo / escolhidos nesta leva
  private static boolean entrou, saiu;                      // a lista mudou e a faixa ainda nao se refez
  private static final List<String> bons = new ArrayList<String>(), ruins = new ArrayList<String>();
  private static String recado;                             // o que dizer quando a camera voltar para a frente
  private static String mostrar;                            // LUT novo: rolar ate ele e aplicar
  private static String voltar;                             // apos remover: o filtro em que a faixa deve ficar
  private static String pego;                               // o item da faixa sob o dedo
  private static float andou;                               // quanto ele foi arrastado
  private static String antes;                              // o filtro escolhido antes de segurar (segurar escolhe o item)
  private static WeakReference<View> aviso = new WeakReference<View>(null);

  private static boolean ligado() { return Fx.prop("debug.clone.meuslut", 1f) != 0f && Fx.prop("debug.clone.perfis", 1f) != 0f; }

  static void escolhe(Context c) {
    try {
      c.startActivity(new Intent(c, ImportaLut.class));
    } catch (Throwable t) { Fx.log("lut: abrir " + t); }
  }

  // ---- carregar ----

  static void carrega(final Context app, final List<Uri> arquivos) {
    if (faltam == 0) { bons.clear(); ruins.clear(); pedidos = 0; }
    faltam += arquivos.size();
    pedidos += arquivos.size();
    recado = null;
    new Thread("clone-lut") {
      @Override public void run() {
        for (Uri u : arquivos) {
          String nome = null, erro = null;
          try {
            nome = MeusLuts.carrega(app, u);
          } catch (Throwable t) {
            Fx.log("lut: carregar " + t);
            erro = t instanceof CuboArquivo.Invalido ? t.getMessage()
                : t instanceof OutOfMemoryError ? "sem memória para este arquivo" : "não deu para ler o arquivo";
          }
          try { app.getContentResolver().releasePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
          catch (Throwable t) { Fx.log("lut: permissao " + t); }
          final String n = nome, e = erro;
          MAO.post(new Runnable() {
            @Override public void run() { terminou(app, n, e); }
          });
        }
      }
    }.start();
    mostraProgresso();
  }

  private static void terminou(Context app, String nome, String erro) {
    faltam--;
    if (nome != null) {
      bons.add(nome);
      entrou = true;
      if (mostrar == null) mostrar = nome;
    } else ruins.add(erro);
    if (faltam > 0) { mostraProgresso(); return; }
    Fx.log("lut: carregados " + bons.size() + " de " + pedidos);
    StringBuilder t = new StringBuilder();
    if (bons.size() == 1) t.append("✓  ").append(bons.get(0));
    else if (bons.size() > 1) t.append("✓  ").append(bons.size()).append(" LUTs adicionados");
    for (String r : ruins) t.append(t.length() > 0 ? "\n" : "").append("Não carregado: ").append(r);
    recado = t.toString();
    Activity a = camera.get();
    if (a == null || a.isDestroyed() || !a.hasWindowFocus()) {   // veio dos ajustes (ou ha algo por cima da camera)
      Toast.makeText(app, recado, Toast.LENGTH_LONG).show();
      recado = null;
      View v = aviso.get();
      if (v != null) SOME.run();
    }
    insiste(0);
  }

  /** A camera so se refaz com ela na frente: se ha algo por cima (cortina, janela), tenta de novo por um tempo. */
  private static void insiste(final int vez) {
    if (!entrou && !saiu && recado == null) return;
    Activity a = camera.get();
    if (a != null && !a.isDestroyed() && a.hasWindowFocus()) { confere(a); return; }
    if (vez < 30) MAO.postDelayed(new Runnable() {
      @Override public void run() { insiste(vez + 1); }
    }, 700);
  }

  // ---- remover ----

  static void removido(String nome) {
    saiu = true;
    recado = nome + " removido";
    insiste(0);
  }

  // ---- a camera na frente ----

  /** Chamado a cada pedido de previa (Perfis.vigia) e quando a lista muda. */
  static void confere(final Activity a) {
    try {
      camera = new WeakReference<Activity>(a);
      if (a.isDestroyed()) return;
      if (faltam > 0) { mostraProgresso(); return; }
      if (entrou || saiu) {
        if (!recarrega(a, saiu)) return;   // tenta de novo no proximo pedido
        entrou = saiu = false;
        final boolean novo = mostrar != null;
        final String alvo = novo ? mostrar : voltar;
        mostrar = voltar = null;
        // a faixa e uma roleta: refeita, puxa sozinha um vizinho; espera e volta ao filtro certo
        if (alvo != null) MAO.postDelayed(new Runnable() {
          @Override public void run() { leva(a, alvo, novo, 0); }
        }, 300);
      }
      if (recado != null) {
        String t = recado;
        recado = null;
        avisa(a, t, false, ruins.isEmpty() ? 2200 : 6000);
        ruins.clear();
      }
    } catch (Throwable t) { Fx.log("lut: confere " + t); }
  }

  /** Refaz a lista de filtros na propria camera: zera a nossa copia e chama o aviso de "filtro instalado/removido". */
  private static boolean recarrega(Activity a, boolean removeu) {
    try {
      Field linhas = Class.forName("br.clone.Fix").getDeclaredField("rows");
      linhas.setAccessible(true);
      linhas.set(null, null);
      Object filtros = a.getClass().getField("x").get(a);
      Object carregador = filtros == null ? null : filtros.getClass().getField("a").get(filtros);
      if (carregador == null) return true;   // a lista ainda nao foi pedida: quando for, ja vem certa
      ContentObserver ouvinte = (ContentObserver) carregador.getClass().getField("c").get(carregador);
      ouvinte.onChange(false, Uri.parse("content://br.clone.lut/" + (removeu ? "notifyDelete" : "notifyAdd")));
      return true;
    } catch (Throwable t) {
      Fx.log("lut: recarregar " + t);
      return false;
    }
  }

  // ---- rolar ate o LUT novo ----

  private static View acha(View raiz, String nome) {
    int id = raiz.getResources().getIdentifier(nome, "id", raiz.getContext().getPackageName());
    return id == 0 ? null : raiz.findViewById(id);
  }

  private static View item(ViewGroup lista, String nome) {
    for (int i = 0; i < lista.getChildCount(); i++) {
      View v = lista.getChildAt(i);
      if (nome.contentEquals(v.getContentDescription() == null ? "" : v.getContentDescription())) return v;
    }
    return null;
  }

  /** O nome do filtro escolhido, escrito ao lado da faixa aberta (null = faixa fechada). */
  private static String selecionado(Activity a) {
    View t = acha(a.getWindow().getDecorView(), "filter_title_text");
    return t instanceof TextView && t.isShown() ? ((TextView) t).getText().toString() : null;
  }

  private static ViewGroup faixaAberta(Activity a) {
    View faixa = acha(a.getWindow().getDecorView(), "menu_effects_filter_list_container");
    View l = faixa == null ? null : acha(faixa, "list");
    return l instanceof ViewGroup && l.isShown() && l.getHeight() > 0 && l.getAlpha() > 0f && faixa.getAlpha() > 0f
        && ((ViewGroup) l).getChildCount() > 0 ? (ViewGroup) l : null;
  }

  /** O toque que abre a faixa: o botao "Filtros" da barra de atalhos (com ela aberta, ele nao faz nada). */
  private static void abreFaixa(Activity a) {
    View botao = botaoFiltros(acha(a.getWindow().getDecorView(), "quick_setting_indicator_list"));
    if (botao != null) botao.performClick();
  }

  /**
   * Poe a faixa no filtro pedido e confere depois se ficou. LUT novo: abre a faixa (a camera a fecha ao sair para o
   * seletor) e faz a miniatura surgir.
   */
  private static void leva(final Activity a, final String nome, final boolean novo, final int tentativa) {
    try {
      if (a.isDestroyed() || tentativa >= 6) return;
      ViewGroup l = faixaAberta(a);
      int espera = 700;
      if (l == null) {
        if (!novo) return;   // a pessoa fechou a faixa: nada a ajeitar
        if (tentativa == 0 || tentativa == 3) abreFaixa(a);
        espera = 300;
      } else if (!nome.equals(selecionado(a))) {
        rola(a, l, nome, novo);
        espera = 1100;
      } else if (tentativa > 0) return;
      MAO.postDelayed(new Runnable() {
        @Override public void run() { leva(a, nome, novo, tentativa + 1); }
      }, espera);
    } catch (Throwable t) { Fx.log("lut: mostrar " + t); }
  }

  /** O botao "Filtros" da barra de atalhos (achado pelo texto de acessibilidade). */
  private static View botaoFiltros(View v) {
    if (v == null) return null;
    CharSequence d = v.getContentDescription();
    if (d != null && v.isClickable() && v.isShown() && d.toString().toLowerCase(java.util.Locale.ROOT).contains("filt")) return v;
    if (v instanceof ViewGroup)
      for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
        View r = botaoFiltros(((ViewGroup) v).getChildAt(i));
        if (r != null) return r;
      }
    return null;
  }

  private static void rola(final Activity a, final ViewGroup lista, final String nome, final boolean realca) {
    final boolean emPe = lista.getHeight() > lista.getWidth();   // camera deitada: a faixa fica na vertical
    View original = item(lista, "Original"), outro = null;
    for (int i = 0; original != null && i < lista.getChildCount(); i++)
      if (lista.getChildAt(i) != original) { outro = lista.getChildAt(i); break; }
    final int inicio = outro == null ? (emPe ? -1 : 1)
        : (emPe ? (outro.getTop() > original.getTop() ? 1 : -1) : (outro.getLeft() > original.getLeft() ? 1 : -1));
    if (item(lista, nome) == null && "Original".equals(nome)) salta(lista);
    lista.post(new Runnable() {
      private int sentido = inicio, voltas, quadros;
      @Override public void run() {
        if (a.isDestroyed() || !lista.isShown() || ++quadros > 400) return;
        final View v = item(lista, nome);
        if (v != null && (emPe ? v.getTop() >= 0 && v.getBottom() <= lista.getHeight()
            : v.getLeft() >= 0 && v.getRight() <= lista.getWidth())) {
          if (realca) surge(v);
          MAO.postDelayed(new Runnable() {   // a Samsung ainda esta montando o efeito da faixa: espera e so entao toca
            @Override public void run() { aplica(a, lista, nome); }
          }, 300);
          return;
        }
        int passo = (emPe ? lista.getHeight() : lista.getWidth()) / 6;
        if (v != null) passo /= 3;   // ja apareceu: chega devagar
        boolean da = emPe ? lista.canScrollVertically(sentido) : lista.canScrollHorizontally(sentido);
        if (!da) {
          if (++voltas > 1) return;
          sentido = -sentido;
        } else if (emPe) lista.scrollBy(0, sentido * passo);
        else lista.scrollBy(sentido * passo, 0);
        lista.postOnAnimation(this);
      }
    });
  }

  /** Vai direto ao comeco da faixa, com ela esmaecendo e voltando. */
  private static void salta(View lista) {
    try {
      lista.getClass().getMethod("scrollToPosition", int.class).invoke(lista, 0);
      lista.setAlpha(0.15f);
      lista.animate().alpha(1f).setDuration(320).start();
    } catch (Throwable t) { Fx.log("lut: saltar " + t); }   // sem o salto, rola normalmente
  }

  /** Toca no filtro para ele valer na previa (no ja escolhido o toque abriria os ajustes). */
  private static void aplica(Activity a, ViewGroup lista, String nome) {
    try {
      View v = item(lista, nome);
      if (v != null && lista.isShown() && !nome.equals(selecionado(a))) v.performClick();
    } catch (Throwable t) { Fx.log("lut: aplicar " + t); }   // o efeito da camera ainda em troca: fica so a miniatura
  }

  private static void surge(View v) {
    v.setAlpha(0.15f);
    v.setScaleX(0.6f);
    v.setScaleY(0.6f);
    v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(420).setInterpolator(new OvershootInterpolator(2.2f)).start();
  }

  // ---- o aviso sobre a camera ----

  private static void mostraProgresso() {
    Activity a = camera.get();
    if (a == null || a.isDestroyed()) return;
    String t = pedidos == 1 ? "Carregando LUT…" : "Carregando LUTs… " + (pedidos - faltam + 1) + " de " + pedidos;
    avisa(a, t, true, 0);
  }

  private static final Runnable SOME = new Runnable() {
    @Override public void run() {
      final View v = aviso.get();
      if (v == null) return;
      v.animate().alpha(0f).translationY(-v.getHeight() / 3f).setDuration(260).withEndAction(new Runnable() {
        @Override public void run() {
          if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
        }
      }).start();
      aviso = new WeakReference<View>(null);
    }
  };

  private static void avisa(Activity a, String texto, boolean girando, int some) {
    try {
      FrameLayout raiz = (FrameLayout) a.findViewById(android.R.id.content);
      float d = a.getResources().getDisplayMetrics().density;
      View v = aviso.get();
      if (v == null || v.getParent() != raiz) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding((int) (16 * d), (int) (11 * d), (int) (18 * d), (int) (11 * d));
        GradientDrawable fundo = new GradientDrawable();
        fundo.setColor(0xf0141414);
        fundo.setCornerRadius(24 * d);
        c.setBackground(fundo);
        ProgressBar giro = new ProgressBar(a, null, android.R.attr.progressBarStyleSmall);
        giro.getIndeterminateDrawable().setTint(0xffffffff);
        LinearLayout.LayoutParams g = new LinearLayout.LayoutParams((int) (18 * d), (int) (18 * d));
        g.rightMargin = (int) (10 * d);
        c.addView(giro, g);
        TextView t = new TextView(a);
        t.setTextColor(0xffffffff);
        t.setTextSize(14);
        t.setMaxWidth((int) (260 * d));
        c.addView(t);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        p.topMargin = (int) (raiz.getHeight() * 0.14f);
        raiz.addView(c, p);
        c.setAlpha(0f);
        c.setTranslationY(-12 * d);
        c.animate().alpha(1f).translationY(0f).setDuration(220).start();
        aviso = new WeakReference<View>(c);
        v = c;
      }
      ((ViewGroup) v).getChildAt(0).setVisibility(girando ? View.VISIBLE : View.GONE);
      ((TextView) ((ViewGroup) v).getChildAt(1)).setText(texto);
      MAO.removeCallbacks(SOME);
      if (some > 0) MAO.postDelayed(SOME, some);
    } catch (Throwable t) { Fx.log("lut: aviso " + t); }
  }

  // ---- na faixa aberta (a cada quadro, por Perfis.arruma) ----

  static void maisLut(View botao) {
    if (!(botao instanceof ImageView)) return;   // o fim da faixa: era "baixar filtros", vira "+"
    boolean mostra = ligado();
    int quer = mostra ? View.VISIBLE : View.INVISIBLE;
    if (botao.getVisibility() != quer) botao.setVisibility(quer);
    if (!mostra) return;
    ImageView v = (ImageView) botao;
    if (!(v.getDrawable() instanceof Mais)) {
      v.setImageDrawable(new Mais(v.getResources().getDisplayMetrics().density));
      v.setContentDescription("Carregar LUT");
    }
    v.setOnClickListener(ABRE);   // a ligacao de dados da Samsung repoe o dela quando reaproveita a linha
  }

  private static final View.OnClickListener ABRE = new View.OnClickListener() {
    @Override public void onClick(View v) { escolhe(v.getContext()); }
  };

  // ---- segurar um LUT na faixa (ganchos em ma/b, o "arrastar para reordenar" da Samsung) ----

  private static View vista(Object linha) throws Exception {
    return (View) linha.getClass().getField("itemView").get(linha);
  }

  /** O dedo segurou um item (estado 2 = arrastando). */
  public static void pegou(Object linha, int estado) {
    try {
      if (estado != 2 || linha == null || !ligado()) return;
      CharSequence n = vista(linha).getContentDescription();
      pego = n == null ? null : n.toString();
      andou = 0;
      Activity a = camera.get();
      antes = a == null || a.isDestroyed() ? null : selecionado(a);
    } catch (Throwable t) { pego = null; Fx.log("lut: pegar " + t); }
  }

  public static void arrasta(float dx, float dy, int estado, boolean dedo) {
    if (pego != null && dedo) andou = Math.max(andou, Math.abs(dx) + Math.abs(dy));
  }

  /** Soltou: sem ter arrastado, e um LUT da pasta, pergunta se o remove. */
  public static void soltou(Object linha) {
    String nome = pego;
    pego = null;
    try {
      Activity a = camera.get();
      if (nome == null || a == null || a.isDestroyed()) return;
      if (andou > ViewConfiguration.get(a).getScaledTouchSlop() * 2) return;   // reordenou
      LutIndice.Item i = MeusLuts.porNome(a, nome);
      if (i != null) confirma(a, i, antes);   // filtros da Samsung e perfis de cor ficam como estao
    } catch (Throwable t) { Fx.log("lut: soltar " + t); }
  }

  private static void confirma(final Activity a, final LutIndice.Item i, final String estava) {
    new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        .setTitle("Remover “" + MeusLuts.titulo(i) + "”?")
        .setMessage("Ele sai da faixa de filtros. O arquivo original não é apagado.")
        .setPositiveButton("Remover", new DialogInterface.OnClickListener() {
          @Override public void onClick(DialogInterface d, int w) { apaga(a, i, estava); }
        }).setNegativeButton("Cancelar", new DialogInterface.OnClickListener() {
          @Override public void onClick(DialogInterface d, int w) { if (estava != null) leva(a, estava, false, 0); }
        }).setOnCancelListener(new DialogInterface.OnCancelListener() {
          @Override public void onCancel(DialogInterface d) { if (estava != null) leva(a, estava, false, 0); }
        }).show();
  }

  /**
   * Primeiro volta ao filtro que vai ficar (no "Original", se o removido era o escolhido), depois a miniatura encolhe e
   * a lista se refaz. Nessa ordem a camera nao precisa passar pela faixa inteira.
   */
  private static void apaga(Activity a, LutIndice.Item i, String estava) {
    String nome = MeusLuts.titulo(i);
    String fica = estava == null ? null : estava.equals(nome) ? "Original" : estava;
    if (fica != null) leva(a, fica, false, 0);
    quandoEm(a, fica, 0, i);
  }

  private static void quandoEm(final Activity a, final String fica, final int vez, final LutIndice.Item i) {
    if (a.isDestroyed()) return;
    if (fica != null && vez < 20 && faixaAberta(a) != null && !fica.equals(selecionado(a))) {
      MAO.postDelayed(new Runnable() {
        @Override public void run() { quandoEm(a, fica, vez + 1, i); }
      }, 120);
      return;
    }
    final String nome = MeusLuts.titulo(i);
    final Runnable tira = new Runnable() {
      @Override public void run() {
        if (MeusLuts.remove(a.getApplicationContext(), i)) {
          voltar = fica;
          removido(nome);
        } else avisa(a, "Não deu para remover", false, 3000);
      }
    };
    ViewGroup l = faixaAberta(a);
    final View linha = l == null ? null : item(l, nome);
    if (linha == null) { tira.run(); return; }
    linha.animate().alpha(0f).scaleX(0.4f).scaleY(0.4f).setDuration(200).withEndAction(new Runnable() {
      @Override public void run() {
        tira.run();
        MAO.postDelayed(new Runnable() {   // a linha e reaproveitada para outro filtro
          @Override public void run() {
            linha.setAlpha(1f);
            linha.setScaleX(1f);
            linha.setScaleY(1f);
          }
        }, 250);
      }
    }).start();
  }

  /** O desenho do "+". */
  private static final class Mais extends Drawable {
    private final Paint tinta = new Paint(1);
    private final int lado;
    Mais(float densidade) {
      lado = Math.round(24 * densidade);
      tinta.setColor(0xffffffff);
      tinta.setStrokeWidth(2 * densidade);
      tinta.setStrokeCap(Paint.Cap.ROUND);
    }
    @Override public void draw(Canvas c) {
      Rect r = getBounds();
      float x = r.exactCenterX(), y = r.exactCenterY(), m = Math.min(r.width(), r.height()) * 0.3f;
      c.drawLine(x - m, y, x + m, y, tinta);
      c.drawLine(x, y - m, x, y + m, tinta);
    }
    @Override public int getIntrinsicWidth() { return lado; }
    @Override public int getIntrinsicHeight() { return lado; }
    @Override public void setAlpha(int a) { tinta.setAlpha(a); }
    @Override public void setColorFilter(ColorFilter f) { tinta.setColorFilter(f); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
  }
}
