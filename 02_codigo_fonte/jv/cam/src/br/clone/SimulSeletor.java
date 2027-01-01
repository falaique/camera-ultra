package br.clone;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.HashMap;

/**
 * Painel das lentes da Gravacao Simultanea, na parte de baixo da tela: um cartao por lente, com a imagem ao vivo.
 * Tudo e copiado da propria previa, sem abrir fluxo novo: as lentes em uso mostram a sua metade; as outras traseiras,
 * o enquadramento delas recortado de uma traseira em uso ({@link SimulCalc}); a frontal fora de uso e a traseira
 * mais aberta que as duas em uso, a ultima imagem vista nesta sessao (so na memoria). debug.clone.simulsel 0 volta ao dialogo antigo.
 * Na previa em pe a lente 1 (a) fica a direita e a 2 (b) a esquerda (visto no aparelho em 26/12); empilhadas, a em
 * cima (nao conferido com o aparelho deitado).
 */
final class SimulSeletor {
  interface Escolha {
    void par(Dialog d, TextView sub, String a, String b);
    void terceira(Dialog d, TextView sub, String c);
    void tudo(Dialog d, TextView sub, String a, String b, String c);
  }

  private static final String[] IDS = { "2", "5", "6", "7", "F" };
  private static final String[] NOMES = { "0,6x", "1x", "3x", "5x", "Frontal" };
  private static final String[] MM = { "13 mm", "23 mm", "69 mm", "115 mm", "26 mm" };
  private static final int AMARELO = 0xFFFFD500;
  private static final HashMap<String, Bitmap> VISTAS = new HashMap<String, Bitmap>();
  private static Dialog aberto;

  static boolean aberto() { return aberto != null && aberto.isShowing(); }

  static void fechar() {
    try { if (aberto()) aberto.dismiss(); } catch (Throwable ignored) { }
  }

  static void abrir(final Activity act, final String curA, final String curB, boolean traseiras, final Escolha escolha) {
    if (aberto()) return;
    final float d = act.getResources().getDisplayMetrics().density;
    final View decor = act.getWindow().getDecorView();
    // duas metades 9:16 lado a lado dao uma previa mais larga que alta; empilhadas, mais alta que larga
    SurfaceView previa = Histo.previa(decor);
    final boolean empilhado = previa != null && previa.getHeight() > previa.getWidth();
    // com a tela deitada para um dos lados (rotacao 3) a previa poe a lente 2 em cima (ver Quadro.centro)
    final boolean trocado = empilhado && decor.getDisplay() != null && decor.getDisplay().getRotation() == 3;
    // cinco cartoes tem de caber na largura da tela
    final int largura = Math.min(px(d, 68), (Math.min(decor.getWidth(), decor.getHeight()) - px(d, 24 + 5 * 6)) / 5);
    // com a tela deitada a altura e curta: miniaturas quadradas, para caber tambem a linha da 3a lente
    final boolean curta = decor.getWidth() > decor.getHeight();
    final int altura = curta ? largura * 56 / 62 : largura * 84 / 62;   // a mesma proporcao do recorte em Quadro.centro
    final Dialog dlg = new Dialog(act, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);

    LinearLayout raiz = new LinearLayout(act);
    raiz.setOrientation(LinearLayout.VERTICAL);
    raiz.setPadding(px(d, 12), px(d, curta ? 12 : 20), px(d, 12), px(d, curta ? 18 : 30));
    // painel flutuante translucido, como os do app (aviso 52); debug.clone.selvidro=0 volta ao painel opaco
    final boolean vidro = Fx.prop("debug.clone.selvidro", 1f) != 0f;
    GradientDrawable fundo = new GradientDrawable();
    fundo.setColor(vidro ? 0xFC141416 : 0xFF17171A);   // mais transparente que isto, os botoes de tras vazavam
    float r = px(d, vidro ? 28 : 26), rb = vidro ? r : 0;
    fundo.setCornerRadii(new float[] { r, r, r, r, rb, rb, rb, rb });
    raiz.setBackground(fundo);
    Anim.layout(raiz);
    Anim.painel(raiz);

    TextView titulo = texto(act, "Lentes da Simultânea", 0xFFFCFCFF, curta ? 16 : 19, true);
    titulo.setGravity(Gravity.CENTER_HORIZONTAL);
    raiz.addView(titulo);
    // as duas na ordem em que aparecem na tela: em pe a lente 1 fica a direita; empilhadas, em cima
    final TextView sub = texto(act, empilhado && !trocado ? nome(curA) + " + " + nome(curB) : nome(curB) + " + " + nome(curA), AMARELO, curta ? 13 : 15, false);
    sub.setGravity(Gravity.CENTER_HORIZONTAL);
    raiz.addView(sub);

    // 3a lente ligada: a frontal fica de fora (pedido de 27/12; o sentido contrario ja valia). debug.clone.simulexcl=0 volta.
    final String terceira = Fx.getDualPhysC();
    final boolean tem3 = Fx.prop("debug.clone.simul3", 1f) != 0f && Fx.prop("debug.clone.simulexcl", 1f) != 0f
        && terceira.length() > 0 && !"F".equals(curA) && !"F".equals(curB) && !terceira.equals(curA) && !terceira.equals(curB);
    final Quadro quadro = new Quadro(curA, curB);
    // o que nao da para escolher nem aparece (aviso 59); debug.clone.selesconde=0 volta a mostrar apagado
    final boolean esconde = Fx.prop("debug.clone.selesconde", 1f) != 0f;
    final boolean lista = Fx.prop("debug.clone.sellista", 1f) != 0f;
    Runnable aplicar = null;
    if (!lista) for (int linha = 0; linha < 2; linha++) {
      final boolean primeira = empilhado ? (linha == 0) != trocado : linha == 1;
      final String onde = empilhado ? (linha == 0 ? "Em cima" : "Embaixo") : (linha == 0 ? "Esquerda" : "Direita");
      TextView rotulo = texto(act, onde, 0xFFA3A3A7, curta ? 12 : 14, true);
      rotulo.setPadding(px(d, 6), px(d, curta ? 10 : 20), 0, px(d, curta ? 6 : 10));
      raiz.addView(rotulo);
      LinearLayout fila = new LinearLayout(act);
      fila.setOrientation(LinearLayout.HORIZONTAL);
      fila.setGravity(Gravity.CENTER_HORIZONTAL);
      int quantas = primeira ? 4 : IDS.length;
      for (int i = 0; i < quantas; i++) {
        final String id = IDS[i];
        boolean marcada = id.equals(primeira ? curA : curB);
        boolean daOutra = id.equals(primeira ? curB : curA);
        final boolean presa = tem3 && "F".equals(id);
        boolean desligada = presa || daOutra || (!traseiras && !primeira && !"F".equals(id));
        if (esconde && desligada) continue;

        LinearLayout cartao = new LinearLayout(act);
        cartao.setOrientation(LinearLayout.VERTICAL);
        cartao.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout quadro_ = new FrameLayout(act);
        GradientDrawable borda = new GradientDrawable();
        borda.setColor(vidro ? 0x1FFFFFFF : 0xFF262626);
        borda.setCornerRadius(px(d, vidro ? 14 : 10));
        if (marcada) borda.setStroke(px(d, 2), AMARELO);
        quadro_.setBackground(borda);
        quadro_.setPadding(px(d, 3), px(d, 3), px(d, 3), px(d, 3));
        Miniatura img = new Miniatura(act, id, quadro);
        quadro_.addView(img, new FrameLayout.LayoutParams(-1, -1));
        quadro.minis.add(img);
        cartao.addView(quadro_, new LinearLayout.LayoutParams(largura, altura));

        TextView n = texto(act, NOMES[i], marcada ? AMARELO : 0xFFFCFCFF, curta ? 12 : 14, marcada);
        n.setGravity(Gravity.CENTER);
        n.setPadding(0, px(d, 3), 0, 0);
        cartao.addView(n);
        TextView mm = texto(act, presa ? "tire a 3ª" : MM[i], 0xFFA3A3A7, curta ? 10 : 12, false);
        mm.setGravity(Gravity.CENTER);
        cartao.addView(mm);
        cartao.setContentDescription(onde + " " + NOMES[i] + (marcada ? ", escolhida" : presa ? ", indisponível com a 3ª lente" : ""));

        if (desligada) cartao.setAlpha(0.3f);
        else cartao.setOnClickListener(new View.OnClickListener() {
          public void onClick(View v) {
            escolha.par(dlg, sub, primeira ? id : curA, primeira ? curB : id);
          }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = lp.rightMargin = px(d, 3);
        fila.addView(cartao, lp);
      }
      raiz.addView(fila);
    }

    // 3a lente: so com duas traseiras. Deitado, a opcao do outro formato vai na mesma linha.
    final boolean deitado = decor.getWidth() > decor.getHeight();
    LinearLayout fila = new LinearLayout(act);
    fila.setOrientation(LinearLayout.HORIZONTAL);
    fila.setGravity(Gravity.CENTER);
    fila.setPadding(0, px(d, 10), 0, 0);
    final boolean comFrontal = "F".equals(curA) || "F".equals(curB);
    if (!lista && Fx.prop("debug.clone.simul3", 1f) != 0f && !(esconde && comFrontal)) {
      // deitado vai na mesma linha; em pe o rotulo fica em cima (rotulo mais cinco botoes nao cabem na largura)
      final String motivo = comFrontal ? "só sem a frontal" : "até 30 fps";
      TextView rotulo = texto(act, deitado ? "3ª lente\n(" + motivo + ")" : "3ª lente · " + motivo, 0xFFA3A3A7, deitado ? 11 : 14, !deitado);
      if (deitado) { rotulo.setPadding(0, 0, px(d, 8), 0); fila.addView(rotulo); }
      else { rotulo.setPadding(px(d, 6), px(d, 14), 0, 0); raiz.addView(rotulo); }
      String atual = Fx.getDualPhysC();
      if (atual.equals(curA) || atual.equals(curB)) atual = "";
      for (int i = -1; i < 4; i++) {
        final String id = i < 0 ? "" : IDS[i];
        boolean marcada = id.equals(atual);
        boolean desligada = comFrontal || id.length() > 0 && (id.equals(curA) || id.equals(curB));
        if (esconde && desligada) continue;
        TextView c = texto(act, i < 0 ? "Não" : NOMES[i], marcada ? AMARELO : 0xFFFCFCFF, curta ? 13 : 15, marcada);
        c.setGravity(Gravity.CENTER);
        c.setPadding(0, px(d, curta ? 6 : 12), 0, px(d, curta ? 6 : 12));
        GradientDrawable borda = new GradientDrawable();
        borda.setColor(Fx.prop("debug.clone.selvidro", 1f) != 0f ? 0x1FFFFFFF : 0xFF262626);
        borda.setCornerRadius(px(d, Fx.prop("debug.clone.selvidro", 1f) != 0f ? 100 : 10));
        if (marcada) borda.setStroke(px(d, 2), AMARELO);
        c.setBackground(borda);
        c.setContentDescription("3ª lente " + (i < 0 ? "Não" : NOMES[i]) + (marcada ? ", escolhida" : ""));
        if (desligada) c.setAlpha(0.3f);
        else c.setOnClickListener(new View.OnClickListener() {
          public void onClick(View v) { escolha.terceira(dlg, sub, id); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(largura, -2);
        lp.leftMargin = lp.rightMargin = px(d, 3);
        fila.addView(c, lp);
      }
    }
    if (lista) aplicar = montarLista(act, d, raiz, fila, dlg, sub, quadro, curA, curB, traseiras, empilhado && !trocado, curta, largura, altura, escolha);
    final Runnable confirma = aplicar;
    if (Recorte.oferece()) {
      if (!deitado && fila.getChildCount() > 0) {
        raiz.addView(fila);
        fila = new LinearLayout(act);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setGravity(Gravity.CENTER);
        fila.setPadding(0, px(d, 8), 0, 0);
      }
      TextView rotulo = texto(act, (!empilhado ? "Cópia da esquerda" : trocado ? "Cópia da de cima" : "Cópia da de baixo") + "\nem pé ⇄ deitada", 0xFFA3A3A7, curta ? 11 : 13, false);
      rotulo.setPadding(fila.getChildCount() > 0 ? px(d, 18) : 0, 0, px(d, 8), 0);
      fila.addView(rotulo);
      final boolean copia = Recorte.ligado();
      for (int i = 0; i < 2; i++) {
        final boolean sim = i == 1;
        boolean marcada = sim == copia;
        TextView c = texto(act, sim ? "Sim" : "Não", marcada ? AMARELO : 0xFFFCFCFF, curta ? 13 : 15, marcada);
        c.setGravity(Gravity.CENTER);
        c.setPadding(0, px(d, curta ? 6 : 12), 0, px(d, curta ? 6 : 12));
        GradientDrawable borda = new GradientDrawable();
        borda.setColor(Fx.prop("debug.clone.selvidro", 1f) != 0f ? 0x1FFFFFFF : 0xFF262626);
        borda.setCornerRadius(px(d, Fx.prop("debug.clone.selvidro", 1f) != 0f ? 100 : 10));
        if (marcada) borda.setStroke(px(d, 2), AMARELO);
        c.setBackground(borda);
        c.setContentDescription("Cópia no outro formato " + (sim ? "Sim" : "Não") + (marcada ? ", escolhida" : ""));
        c.setOnClickListener(new View.OnClickListener() {
          public void onClick(View v) {
            if (sim != copia) Recorte.liga(sim);
            // nada no app avisa desta escolha: as linhas da copia sao refeitas aqui
            decor.postDelayed(new Runnable() { public void run() { Guias.conferir(act); } }, 300);
            if (confirma != null) confirma.run();
            else try { dlg.dismiss(); } catch (Throwable ignored) { }
          }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(largura, -2);
        lp.leftMargin = lp.rightMargin = px(d, 3);
        fila.addView(c, lp);
      }
    }
    if (fila.getChildCount() > 0) raiz.addView(fila);

    dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
    dlg.setContentView(raiz);
    Window w = dlg.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(0));
      w.setLayout(-1, -2);
      w.setGravity(Gravity.BOTTOM);
      w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
      int folga = vidro ? px(d, 8) : 0;
      w.getDecorView().setPadding(folga, 0, folga, folga);
    }
    dlg.setCanceledOnTouchOutside(true);
    if (confirma != null) dlg.setOnCancelListener(new DialogInterface.OnCancelListener() {
      public void onCancel(DialogInterface x) { confirma.run(); }
    });
    dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
      public void onDismiss(DialogInterface x) { if (aberto == dlg) aberto = null; Fx.provaFim(null, null, null); }
    });
    aberto = dlg;
    dlg.show();
    // teste das lentes ao vivo: os cartoes passam a ser recortados da 0,6x e da frontal
    final boolean aoVivo = lista && Fx.provaEntrar();
    if (aoVivo) { quadro.a = "2"; quadro.b = "F"; }

    final Handler ui = new Handler(Looper.getMainLooper());
    ui.post(new Runnable() {
      private final Bitmap[] copias = new Bitmap[2];             // uma aparece enquanto a outra recebe
      private int vez;
      private long guardada;
      private final Runnable este = this;
      public void run() {
        if (aberto != dlg || !dlg.isShowing()) return;
        if (act.isFinishing() || Caps.appMode != 42 || decor.getWindowVisibility() != View.VISIBLE) {
          try { dlg.dismiss(); } catch (Throwable ignored) { }
          return;
        }
        // logo depois de trocar, a previa ainda mostra o par antigo (a transicao leva 1,4 s)
        if (System.currentTimeMillis() - Fx.dualSwitchTs > 1500L) {
          try {
            final SurfaceView s = Histo.previa(decor);
            if (s != null && s.getHolder().getSurface().isValid()) {
              // PixelCopy entrega a previa em pe, mesmo com a tela deitada (ver Monitor): copia em pe e gira no desenho
              quadro.rot = decor.getDisplay() == null || Fx.prop("debug.clone.simulgiro", 1f) == 0f ? 0 : decor.getDisplay().getRotation();
              boolean deitada = quadro.rot % 2 != 0;
              int lw = aoVivo ? Math.max(720, Math.min(1440, s.getWidth())) : 720;   // recortes de 3x e 5x: copia maior
              int h = Math.max(2, deitada ? lw * s.getWidth() / s.getHeight() : lw * s.getHeight() / s.getWidth());
              if (copias[vez] == null || copias[vez].getHeight() != h) copias[vez] = Bitmap.createBitmap(lw, h, Bitmap.Config.ARGB_8888);
              final Bitmap copia = copias[vez];
              PixelCopy.request(s, copia, new PixelCopy.OnPixelCopyFinishedListener() {
                public void onPixelCopyFinished(int res) {
                  if (aberto != dlg) return;
                  if (res == PixelCopy.SUCCESS) {
                    vez ^= 1;
                    quadro.mostrar(copia);
                    long t = System.currentTimeMillis();
                    if (t - guardada > 700) { guardada = t; guardar(quadro); }
                  }
                  ui.postDelayed(este, 33L);                       // a proxima so depois desta: a previa e de 30 quadros
                }
              }, ui);
              return;
            }
          } catch (Throwable t) { Fx.log("simulsel: " + t); }
        }
        ui.postDelayed(este, 80L);
      }
    });
  }

  /** Frontal: no maximo com uma traseira. Traseiras: ate 3 (3a lente), 2 sem ela, 1 se o aparelho nao junta duas. */
  static boolean cabe(java.util.List<String> sel, String id, boolean traseiras, boolean tres) {
    boolean frontal = sel.contains("F");
    int atras = sel.size() - (frontal ? 1 : 0);
    if ("F".equals(id)) return !frontal && atras <= 1;
    if (frontal) return atras < 1;
    return atras < (tres ? 3 : traseiras ? 2 : 1);
  }

  /** Lista unica (aviso 60): o toque escolhe na ordem 1, 2, 3, as escolhidas sobem deslizando e o que nao pode mais
   *  some. Vale em "Pronto" ou ao tocar fora do painel. Devolve quem aplica. debug.clone.sellista=0 volta as linhas. */
  private static Runnable montarLista(final Activity act, final float d, final LinearLayout raiz, LinearLayout fila,
      final Dialog dlg, final TextView sub, Quadro quadro, String curA, String curB, final boolean traseiras,
      final boolean aPrimeiro, boolean curta, int largura, int altura, final Escolha escolha) {
    final java.util.ArrayList<String> sel = new java.util.ArrayList<String>();
    sel.add(aPrimeiro ? curA : curB);                    // 1 = a janela da esquerda (ou de cima)
    sel.add(aPrimeiro ? curB : curA);
    final boolean tres = traseiras && Fx.prop("debug.clone.simul3", 1f) != 0f;
    String c3 = Fx.getDualPhysC();
    if (tres && c3.length() > 0 && !sel.contains(c3) && !sel.contains("F")) sel.add(c3);
    final java.util.ArrayList<String> deInicio = new java.util.ArrayList<String>(sel);

    final LinearLayout[] cartao = new LinearLayout[IDS.length];
    final TextView[] selo = new TextView[IDS.length], nome = new TextView[IDS.length];
    final GradientDrawable[] borda = new GradientDrawable[IDS.length];
    final LinearLayout cima = new LinearLayout(act), baixo = new LinearLayout(act);
    final TextView pronto = texto(act, "Pronto", 0xFFFCFCFF, curta ? 13 : 15, true);
    final Runnable[] atualiza = new Runnable[1];

    for (int i = 0; i < IDS.length; i++) {
      final String id = IDS[i];
      cartao[i] = new LinearLayout(act);
      cartao[i].setOrientation(LinearLayout.VERTICAL);
      cartao[i].setGravity(Gravity.CENTER_HORIZONTAL);
      FrameLayout q = new FrameLayout(act);
      borda[i] = new GradientDrawable();
      borda[i].setColor(0x1FFFFFFF);
      borda[i].setCornerRadius(px(d, 14));
      q.setBackground(borda[i]);
      q.setPadding(px(d, 3), px(d, 3), px(d, 3), px(d, 3));
      Miniatura img = new Miniatura(act, id, quadro);
      q.addView(img, new FrameLayout.LayoutParams(-1, -1));
      quadro.minis.add(img);
      selo[i] = texto(act, "", 0xFF000000, 11, true);
      selo[i].setGravity(Gravity.CENTER);
      GradientDrawable bola = new GradientDrawable();
      bola.setShape(GradientDrawable.OVAL);
      bola.setColor(AMARELO);
      selo[i].setBackground(bola);
      q.addView(selo[i], new FrameLayout.LayoutParams(px(d, 18), px(d, 18), Gravity.TOP | Gravity.LEFT));
      cartao[i].addView(q, new LinearLayout.LayoutParams(largura, altura));
      nome[i] = texto(act, NOMES[i], 0xFFFCFCFF, curta ? 12 : 14, true);
      nome[i].setGravity(Gravity.CENTER);
      nome[i].setPadding(0, px(d, 3), 0, 0);
      cartao[i].addView(nome[i]);
      TextView mm = texto(act, MM[i], 0xFFA3A3A7, curta ? 10 : 12, false);
      mm.setGravity(Gravity.CENTER);
      cartao[i].addView(mm);
      cartao[i].setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) {
          if (sel.contains(id)) sel.remove(id);
          else if (cabe(sel, id, traseiras, tres)) sel.add(id);
          atualiza[0].run();
        }
      });
    }

    String[] titulos = { "Em uso (na ordem das janelas)", "Toque para escolher" };
    final TextView[] rotulos = new TextView[2];
    LinearLayout[] filas = { cima, baixo };
    for (int i = 0; i < 2; i++) {
      TextView r = texto(act, titulos[i], 0xFFA3A3A7, curta ? 12 : 14, true);
      rotulos[i] = r;
      r.setPadding(px(d, 6), px(d, curta ? 8 : 18), 0, px(d, curta ? 4 : 10));
      raiz.addView(r);
      filas[i].setOrientation(LinearLayout.HORIZONTAL);
      filas[i].setGravity(Gravity.CENTER_HORIZONTAL);
      filas[i].setMinimumHeight(altura + px(d, curta ? 34 : 44));      // o painel nao pula quando uma fila esvazia
      raiz.addView(filas[i]);
    }

    atualiza[0] = new Runnable() {
      public void run() {
        final int[][] antes = new int[IDS.length][];
        for (int i = 0; i < IDS.length; i++)
          if (cartao[i].getParent() != null && cartao[i].isLaidOut()) { antes[i] = new int[2]; cartao[i].getLocationInWindow(antes[i]); }
        cima.removeAllViews();
        baixo.removeAllViews();
        StringBuilder texto = new StringBuilder();
        for (String id : sel)
          for (int i = 0; i < IDS.length; i++)
            if (IDS[i].equals(id)) {
              LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
              lp.leftMargin = lp.rightMargin = px(d, 3);
              cima.addView(cartao[i], lp);
              texto.append(texto.length() == 0 ? "" : " + ").append(NOMES[i]);
            }
        for (int i = 0; i < IDS.length; i++) {
          int ordem = sel.indexOf(IDS[i]) + 1;
          selo[i].setVisibility(ordem > 0 ? View.VISIBLE : View.GONE);
          selo[i].setText(String.valueOf(ordem));
          borda[i].setStroke(ordem > 0 ? px(d, 2) : 0, AMARELO);
          nome[i].setTextColor(ordem > 0 ? AMARELO : 0xFFFCFCFF);
          cartao[i].setContentDescription(NOMES[i] + (ordem > 0 ? ", escolhida, " + ordem + "ª" : ""));
          if (ordem == 0 && cabe(sel, IDS[i], traseiras, tres)) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.leftMargin = lp.rightMargin = px(d, 3);
            baixo.addView(cartao[i], lp);
          }
        }
        sub.setText(sel.size() < 2 ? (tres ? "Escolha 2 ou 3 lentes" : "Escolha duas lentes") : texto.toString());
        rotulos[1].setText(baixo.getChildCount() > 0 ? "Toque para escolher" : "Toque numa em uso para tirá-la");
        pronto.setAlpha(sel.size() < 2 ? 0.35f : 1f);
        // cada cartao parte de onde estava (deslize); o que reaparece surge aos poucos
        raiz.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
          public boolean onPreDraw() {
            raiz.getViewTreeObserver().removeOnPreDrawListener(this);
            android.animation.TimeInterpolator curva = new android.view.animation.PathInterpolator(0.4f, 0f, 0.2f, 1f);
            for (int i = 0; i < IDS.length; i++) {
              if (cartao[i].getParent() == null) continue;
              cartao[i].animate().cancel();
              if (antes[i] != null) {
                int[] agora = new int[2];
                cartao[i].setTranslationX(0f);
                cartao[i].setTranslationY(0f);
                cartao[i].getLocationInWindow(agora);
                cartao[i].setAlpha(1f);
                cartao[i].setTranslationX(antes[i][0] - agora[0]);
                cartao[i].setTranslationY(antes[i][1] - agora[1]);
              } else {
                cartao[i].setTranslationX(0f);
                cartao[i].setTranslationY(0f);
                cartao[i].setAlpha(0f);
              }
              cartao[i].animate().translationX(0f).translationY(0f).alpha(1f).setDuration(220L).setInterpolator(curva).start();
            }
            return true;
          }
        });
      }
    };

    final Runnable aplicar = new Runnable() {
      public void run() {
        if (sel.size() >= 2 && !sel.equals(deInicio)) {          // sem mudanca, so fecha
          String v1 = sel.get(0), v2 = sel.get(1), a, b;
          if ("F".equals(v1)) { a = v2; b = v1; }               // a frontal e sempre a segunda da sessao
          else if ("F".equals(v2)) { a = v1; b = v2; }
          else { a = aPrimeiro ? v1 : v2; b = aPrimeiro ? v2 : v1; }
          if (Fx.provaAtiva()) Fx.provaFim(a, b, sel.size() > 2 ? sel.get(2) : "");
          else escolha.tudo(dlg, sub, a, b, sel.size() > 2 ? sel.get(2) : "");
        }
        try { if (dlg.isShowing()) dlg.dismiss(); } catch (Throwable ignored) { }
      }
    };

    pronto.setGravity(Gravity.CENTER);
    pronto.setPadding(px(d, 24), px(d, curta ? 6 : 12), px(d, 24), px(d, curta ? 6 : 12));
    GradientDrawable p = new GradientDrawable();
    p.setColor(0x1FFFFFFF);
    p.setCornerRadius(px(d, 100));
    p.setStroke(px(d, 2), AMARELO);
    pronto.setBackground(p);
    pronto.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { if (sel.size() >= 2) aplicar.run(); }
    });
    fila.addView(pronto);
    atualiza[0].run();
    return aplicar;
  }

  /** O ultimo quadro copiado da previa e os cartoes que desenham dele. */
  private static final class Quadro {
    String a, b;
    final java.util.ArrayList<View> minis = new java.util.ArrayList<View>();
    Bitmap imagem;
    int rot;                                                     // giro da tela, em quartos de volta
    Quadro(String a, String b) { this.a = a; this.b = b; }

    /** O centro da metade, desenhado em dst e em pe para quem olha a tela girada. */
    void desenha(Canvas c, int metade, float escala, Rect dst, Paint tinta) {
      if (rot == 0) { c.drawBitmap(imagem, centro(metade, escala), dst, tinta); return; }
      boolean deitada = rot % 2 != 0;
      int dw = deitada ? dst.height() : dst.width(), dh = deitada ? dst.width() : dst.height();
      c.save();
      c.translate(dst.exactCenterX(), dst.exactCenterY());
      c.rotate(-90f * rot);
      c.drawBitmap(imagem, centro(metade, escala), new Rect(-dw / 2, -dh / 2, dw - dw / 2, dh - dh / 2), tinta);
      c.restore();
    }
    void mostrar(Bitmap copia) { imagem = copia; for (View v : minis) v.invalidate(); }

    /** Centro, na proporcao do cartao (62 x 84), da metade da previa que mostra a lente a (0) ou b (1). */
    Rect centro(int metade, float escala) {
      int l = imagem.getWidth(), h = imagem.getHeight();
      if (rot == 3 && h > l) metade ^= 1;                         // tela virada para o outro lado: as lentes trocam
      int pl = rot % 2 != 0 ? 84 : 62, pa = rot % 2 != 0 ? 62 : 84;
      Rect m = h > l
          ? (metade == 0 ? new Rect(0, 0, l, h / 2) : new Rect(0, h / 2, l, h))
          : (metade == 0 ? new Rect(l / 2, 0, l, h) : new Rect(0, 0, l / 2, h));
      int cw = Math.min(m.width(), m.height() * pl / pa), ch = Math.min(m.height(), m.width() * pa / pl);
      if (escala > 1) { cw = Math.max(2, Math.round(cw / escala)); ch = Math.max(2, Math.round(ch / escala)); }
      int x = m.centerX() - cw / 2, y = m.centerY() - ch / 2;
      return new Rect(x, y, x + cw, y + ch);
    }
  }

  private static final class Miniatura extends View {
    private final String id;
    private final Quadro q;
    private final Paint tinta = new Paint(Paint.FILTER_BITMAP_FLAG), traco = new Paint(Paint.ANTI_ALIAS_FLAG);

    Miniatura(Activity a, String id, Quadro q) {
      super(a);
      this.id = id;
      this.q = q;
      traco.setStyle(Paint.Style.STROKE);
      traco.setStrokeWidth(px(a.getResources().getDisplayMetrics().density, 1.5f));
    }

    @Override
    protected void onDraw(Canvas c) {
      int w = getWidth(), h = getHeight();
      float[] f = SimulCalc.fonte(id, q.a, q.b);
      // so o que da para recortar de uma imagem em uso; lente mais aberta que todas fica com a ultima imagem vista
      if (f != null && f[1] >= 1 && q.imagem != null) {
        q.desenha(c, (int) f[0], f[1], new Rect(0, 0, w, h), tinta);
        return;
      }
      Bitmap vista = VISTAS.get(id);
      if (vista != null && w > 0 && h > 0) {                     // corta o centro: deitado o cartao e quase quadrado
        int vw = vista.getWidth(), vh = vista.getHeight(), cw = Math.min(vw, vh * w / h), ch = Math.min(vh, vw * h / w);
        c.drawBitmap(vista, new Rect((vw - cw) / 2, (vh - ch) / 2, (vw + cw) / 2, (vh + ch) / 2), new Rect(0, 0, w, h), tinta);
        return;
      }
      traco.setColor(0xFF5A5A5A);                                // sem imagem: o desenho de uma objetiva
      c.drawCircle(w / 2f, h / 2f, Math.min(w, h) / 5f, traco);
    }
  }

  /** Guarda (so na memoria) a imagem de cada lente que da para tirar do par em uso, para o cartao dela quando nao der. */
  private static void guardar(Quadro q) {
    for (String id : IDS) {
      float[] f = SimulCalc.fonte(id, q.a, q.b);
      if (f == null || f[1] < 1) continue;
      Bitmap mini = VISTAS.get(id);
      if (mini == null) VISTAS.put(id, mini = Bitmap.createBitmap(186, 252, Bitmap.Config.ARGB_8888));
      q.desenha(new Canvas(mini), (int) f[0], f[1], new Rect(0, 0, 186, 252), null);
    }
  }

  private static String nome(String id) {
    for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return NOMES[i];
    return "1x";
  }

  private static TextView texto(Activity a, String s, int cor, int sp, boolean negrito) {
    TextView t = new TextView(a);
    t.setText(s);
    t.setTextColor(cor);
    t.setTextSize(sp);
    if (negrito) t.setTypeface(null, Typeface.BOLD);
    return t;
  }

  private static int px(float d, float dp) { return Math.round(dp * d); }
}
