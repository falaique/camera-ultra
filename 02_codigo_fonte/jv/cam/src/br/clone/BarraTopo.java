package br.clone;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashSet;

/**
 * Barra de cima editavel pela propria camera (pedido do Ique):
 * - ate 8 icones por fileira, maximo 16 no total;
 * - seletor interativo animado (no estilo do seletor de lentes da Simultanea);
 * - chaves de indicador sincronizadas nos dois sentidos com Configuracoes (CameraSettingProvider).
 */
public final class BarraTopo {
  private BarraTopo() {}

  private static final String AJUSTES = "LAUNCH_SETTING_ACTIVITY";
  private static final int AMARELO = 0xFFFFD500, AMBAR = 0xFFFF9800;
  private static final java.util.HashMap<Integer, LinkedHashSet<String>> porModo = new java.util.HashMap<Integer, LinkedHashSet<String>>();   // icones que a barra ja teve, por modo
  private static String ultimo = "";

  private static String texto(String chave) {
    SharedPreferences p = Fx.prefs();
    Object v = p == null ? null : p.getAll().get(chave);
    return v == null ? "" : String.valueOf(v);
  }

  /** O "ocultar interface" nasce escondido; a migracao roda uma vez e o lapis religa. */
  static String ocultos() {
    SharedPreferences p = Fx.prefs();
    if (p == null) return "display_off_button";
    if (!p.getAll().containsKey("clone_barra_olho"))
      p.edit().putString("clone_barra_ocultos", BarraCalc.comOlho(texto("clone_barra_ocultos"))).putString("clone_barra_olho", "1").apply();
    if (!p.getAll().containsKey("clone_barra_volta1")) {   // uma vez (pedido do Ique, 31/12): volta flash, timer, proporcao, resolucao e Configuracoes
      StringBuilder s = new StringBuilder();
      for (String c : texto("clone_barra_ocultos").split(","))
        if (c.length() > 0 && !",LAUNCH_SETTING_ACTIVITY,FLASH,TIMER,CAMERA_PICTURE_RATIO,CAMERA_PICTURE_SIZE_TOGGLE,".contains("," + c + ","))
          s.append(s.length() == 0 ? "" : ",").append(c);
      p.edit().putString("clone_barra_ocultos", s.toString()).putString("clone_barra_ajustes", "true").putString("clone_barra_volta1", "1").apply();
    }
    if (!p.getAll().containsKey("clone_barra_volta2")) {   // a lista foi regravada depois da volta1: repete, tambem nas listas por modo
      SharedPreferences.Editor e = p.edit();
      for (java.util.Map.Entry<String, ?> it : p.getAll().entrySet()) {
        if (!it.getKey().startsWith("clone_barra_ocultos")) continue;
        StringBuilder s = new StringBuilder();
        for (String c : String.valueOf(it.getValue()).split(","))
          if (c.length() > 0 && !",FLASH,TIMER,CAMERA_PICTURE_RATIO,CAMERA_PICTURE_SIZE_TOGGLE,CAMCORDER_RESOLUTION,".contains("," + c + ","))
            s.append(s.length() == 0 ? "" : ",").append(c);
        e.putString(it.getKey(), s.toString());
      }
      e.putString("clone_barra_volta2", "1").apply();
    }
    return BarraCalc.doModo(p.getAll().get("clone_barra_ocultos_"+ Caps.appMode), texto("clone_barra_ocultos"));   // vale so no modo em que foi feito
  }

  static boolean querEngrenagem() { return true; }   // Configuracoes e icone obrigatorio (pedido do Ique, 31/12)

  private static Bundle lerAjustes(Activity a) {
    try {
      Bundle b = a.getContentResolver().call(Uri.parse("content://" + Ajustes.AUT), "get", Integer.toString(0x1dcd8058), null);
      if (b != null) return b;
    } catch (Throwable t) { Fx.log("barra topo: ler ajustes " + t); }
    return new Bundle();
  }

  private static void gravarAjuste(Activity a, String chave, int v) {
    try {
      Bundle e = new Bundle();
      ArrayList<String> k = new ArrayList<String>();
      k.add(chave);
      e.putStringArrayList("SettingKeys", k);
      e.putInt(chave, v);
      a.getContentResolver().call(Uri.parse("content://" + Ajustes.AUT), "set", null, e);
    } catch (Throwable t) { Fx.log("barra topo: gravar ajuste " + chave + " " + t); }
  }

  /** Uma vez: o seletor anterior gravava "desligado" nos Indicadores na barra do app (flash, temporizador, proporcao
   *  sumiam da tela mesmo estando na lista). Religa; dai em diante o editor nunca mais grava desligado la. */
  static void restaurarIndicadores(Activity a) {
    SharedPreferences p = Fx.prefs();
    if (p == null || p.getAll().containsKey("clone_barra_ind1")) return;
    Bundle prov = lerAjustes(a);
    if (prov.isEmpty()) return;
    for (String k : new String[] {"customize_indicators_photo_flash", "customize_indicators_photo_timer",
        "customize_indicators_photo_ratio", "customize_indicators_video_flash", "customize_indicators_video_resolution"})
      if (prov.containsKey(k) && prov.getInt(k) == 0) { gravarAjuste(a, k, 1); Fx.log("barra topo: religado " + k); }
    p.edit().putString("clone_barra_ind1", "1").apply();
  }

  /** Depois de a barra estar montada: tira os escondidos do modo e garante a engrenagem (nunca nas de gravando). */
  static void filtrar(ArrayList<Object> out, boolean cheia, boolean gravando) {
    try {
      String fora = ocultos();
      synchronized (porModo) {
        LinkedHashSet<String> v = vistos();
        for (Object o : out) { String c = BarraCalc.chave(String.valueOf(o)); if (c != null) v.add(c); }
      }
      String itens = out.toString();
      if (BarraCalc.comEngrenagem(itens, Caps.appMode, gravando) && !itens.contains(AJUSTES))
        out.add(0, Enum.valueOf((Class) Class.forName("l9.j0"), AJUSTES));
      for (int i = out.size() - 1; i >= 0; i--) {
        String n = String.valueOf(out.get(i));
        if (!n.equals(AJUSTES) && BarraCalc.oculto(n, fora)) out.remove(i);
      }
      // respeita o teto de 16 icones visiveis na barra cheia
      if (cheia && out.size() > BarraCalc.MAX_TOTAL) {
        int vis = 0;
        for (int i = 0; i < out.size(); i++) {
          if (BarraCalc.chave(String.valueOf(out.get(i))) != null) {
            vis++;
            if (vis > BarraCalc.MAX_TOTAL) { out.remove(i); i--; }
          }
        }
      }
      String s = "modo " + Caps.appMode + " fora=" + fora + " sai " + out;
      if (!s.equals(ultimo)) { ultimo = s; Fx.log("barra topo: " + s); }
    } catch (Throwable t) { Fx.log("barra topo: " + t); }
  }

  /** Seletor interativo animado (estilo SimulSeletor): 8 por fileira, ate 16 no total, sincronizado com Configuracoes. */
  static void editar(final Activity a) {
    final float d = a.getResources().getDisplayMetrics().density;
    final Bundle prov = lerAjustes(a);
    // so o que existe neste modo; Configuracoes vem primeiro e e fixo
    final ArrayList<String> chaves = new ArrayList<String>();
    chaves.add(AJUSTES);
    synchronized (porModo) { for (String c : vistos()) if (!chaves.contains(c)) chaves.add(c); }
    for (String c : Topo.presentes()) if (!chaves.contains(c)) chaves.add(c);
    final String fora = ocultos();
    final int modo = Caps.appMode;

    final ArrayList<String> sel = new ArrayList<String>();
    for (String c : chaves) {
      String aj = BarraCalc.ajusteDe(c);
      boolean ativo = c.equals(AJUSTES) || !BarraCalc.oculto(c, fora) && !(aj != null && prov.containsKey(aj) && prov.getInt(aj) == 0);
      if (ativo && BarraCalc.podeAdicionar(sel.size())) sel.add(c);
    }

    final int n = chaves.size();
    final LinearLayout[] chip = new LinearLayout[n];
    final TextView[] badge = new TextView[n];
    final TextView[] rotulo = new TextView[n];
    final GradientDrawable[] borda = new GradientDrawable[n];

    final Dialog dlg = new Dialog(a, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);
    final LinearLayout raiz = new LinearLayout(a);
    raiz.setOrientation(LinearLayout.VERTICAL);
    raiz.setPadding(px(d, 14), px(d, 18), px(d, 14), px(d, 22));
    GradientDrawable fundo = new GradientDrawable();
    fundo.setColor(0xFC141416);
    float r = px(d, 28);
    fundo.setCornerRadii(new float[] { r, r, r, r, r, r, r, r });
    raiz.setBackground(fundo);
    Anim.layout(raiz);
    Anim.painel(raiz);

    TextView titulo = textoView(a, "Ícones do topo", 0xFFFCFCFF, 18, true);
    titulo.setGravity(Gravity.CENTER_HORIZONTAL);
    raiz.addView(titulo);

    final TextView sub = textoView(a, "", AMARELO, 13, false);
    sub.setGravity(Gravity.CENTER_HORIZONTAL);
    sub.setPadding(0, px(d, 3), 0, px(d, 10));
    raiz.addView(sub);

    ScrollView scroll = new ScrollView(a);
    final LinearLayout miolo = new LinearLayout(a);
    miolo.setOrientation(LinearLayout.VERTICAL);
    scroll.addView(miolo);
    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, 0, 1f);
    raiz.addView(scroll, slp);

    final TextView titAtivos = textoView(a, "Na barra (toque para tirar)", 0xFFA3A3A7, 13, true);
    titAtivos.setPadding(px(d, 4), px(d, 6), 0, px(d, 6));
    miolo.addView(titAtivos);
    final LinearLayout caixaAtivos = new LinearLayout(a);
    caixaAtivos.setOrientation(LinearLayout.VERTICAL);
    miolo.addView(caixaAtivos);

    final TextView titDisp = textoView(a, "Disponíveis (toque para adicionar)", 0xFFA3A3A7, 13, true);
    titDisp.setPadding(px(d, 4), px(d, 14), 0, px(d, 6));
    miolo.addView(titDisp);
    final LinearLayout caixaDisp = new LinearLayout(a);
    caixaDisp.setOrientation(LinearLayout.VERTICAL);
    miolo.addView(caixaDisp);

    final TextView notaSync = textoView(a, "Vale só neste modo. • = também em Configurações → Indicadores na barra", 0xFF8E8E93, 11, false);
    notaSync.setPadding(px(d, 4), px(d, 10), px(d, 4), px(d, 6));
    raiz.addView(notaSync);

    LinearLayout rodape = new LinearLayout(a);
    rodape.setOrientation(LinearLayout.HORIZONTAL);
    rodape.setGravity(Gravity.CENTER);
    rodape.setPadding(0, px(d, 8), 0, 0);

    TextView cancelar = textoView(a, "Cancelar", 0xFFA3A3A7, 14, false);
    cancelar.setGravity(Gravity.CENTER);
    cancelar.setPadding(px(d, 20), px(d, 10), px(d, 20), px(d, 10));
    cancelar.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) { try { dlg.dismiss(); } catch (Throwable ignored) {} }
    });
    rodape.addView(cancelar);

    final TextView pronto = textoView(a, "Pronto", 0xFFFCFCFF, 15, true);
    pronto.setGravity(Gravity.CENTER);
    pronto.setPadding(px(d, 28), px(d, 10), px(d, 28), px(d, 10));
    GradientDrawable pf = new GradientDrawable();
    pf.setColor(0x1FFFFFFF);
    pf.setCornerRadius(px(d, 100));
    pf.setStroke(px(d, 2), AMARELO);
    pronto.setBackground(pf);
    LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
    plp.leftMargin = px(d, 12);
    rodape.addView(pronto, plp);
    raiz.addView(rodape);

    final Runnable[] atualiza = new Runnable[1];
    final int maxLarg = Math.max(px(d, 280), Math.min(a.getResources().getDisplayMetrics().widthPixels - px(d, 56), px(d, 520)));

    for (int i = 0; i < n; i++) {
      final int idx = i;
      final String c = chaves.get(i);
      final boolean sync = BarraCalc.ajusteDe(c) != null;
      LinearLayout item = new LinearLayout(a);
      item.setOrientation(LinearLayout.HORIZONTAL);
      item.setGravity(Gravity.CENTER_VERTICAL);
      item.setPadding(px(d, 10), px(d, 8), px(d, 12), px(d, 8));
      GradientDrawable bg = new GradientDrawable();
      bg.setColor(0x1FFFFFFF);
      bg.setCornerRadius(px(d, 16));
      item.setBackground(bg);

      TextView b = textoView(a, "", 0xFF000000, 10, true);
      b.setGravity(Gravity.CENTER);
      GradientDrawable bola = new GradientDrawable();
      bola.setShape(GradientDrawable.OVAL);
      bola.setColor(AMARELO);
      b.setBackground(bola);
      LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(px(d, 18), px(d, 18));
      blp.rightMargin = px(d, 6);
      item.addView(b, blp);

      String label = BarraCalc.nome(c) + (c.equals(AJUSTES) ? " (fixo)" : sync ? " •" : "");
      TextView t = textoView(a, label, 0xFFFCFCFF, 12, true);
      t.setSingleLine(true);
      item.addView(t);

      // toque tatil com escala responsiva
      item.setOnTouchListener(new View.OnTouchListener() {
        public boolean onTouch(View v, MotionEvent ev) {
          int ac = ev.getActionMasked();
          if (ac == MotionEvent.ACTION_DOWN) v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(80L).start();
          else if (ac == MotionEvent.ACTION_UP || ac == MotionEvent.ACTION_CANCEL)
            v.animate().scaleX(1f).scaleY(1f).setDuration(140L).start();
          return false;
        }
      });
      item.setOnClickListener(new View.OnClickListener() {
        public void onClick(View v) {
          if (c.equals(AJUSTES)) return;
          if (sel.contains(c)) {
            sel.remove(c);
          } else if (BarraCalc.podeAdicionar(sel.size())) {
            sel.add(c);
          } else {
            sub.setText(sel.size() + " / " + BarraCalc.MAX_TOTAL + " · limite atingido");
            sub.setTextColor(AMBAR);
            sub.animate().scaleX(1.06f).scaleY(1.06f).setDuration(90L).withEndAction(new Runnable() {
              public void run() { sub.animate().scaleX(1f).scaleY(1f).setDuration(140L).start(); }
            }).start();
            return;
          }
          atualiza[0].run();
        }
      });

      chip[idx] = item;
      badge[idx] = b;
      rotulo[idx] = t;
      borda[idx] = bg;
    }

    atualiza[0] = new Runnable() {
      public void run() {
        final int[][] antes = new int[n][];
        for (int i = 0; i < n; i++) {
          if (chip[i].getParent() != null && chip[i].isLaidOut()) {
            antes[i] = new int[2];
            chip[i].getLocationInWindow(antes[i]);
          }
          if (chip[i].getParent() instanceof android.view.ViewGroup)
            ((android.view.ViewGroup) chip[i].getParent()).removeView(chip[i]);
        }
        caixaAtivos.removeAllViews();
        caixaDisp.removeAllViews();

        ArrayList<LinearLayout> ativosViews = new ArrayList<LinearLayout>();
        for (int p = 0; p < sel.size(); p++) {
          String c = sel.get(p);
          int idx = chaves.indexOf(c);
          if (idx < 0) continue;
          int pos = p + 1;
          badge[idx].setVisibility(View.VISIBLE);
          badge[idx].setText(String.valueOf(pos));
          borda[idx].setStroke(px(d, 2), AMARELO);
          borda[idx].setColor(0x2BFFD500);
          rotulo[idx].setTextColor(AMARELO);
          chip[idx].setAlpha(1f);
          chip[idx].setContentDescription(BarraCalc.nome(c) + ", na barra, posição " + pos);
          ativosViews.add(chip[idx]);
        }
        montarLinhas(a, d, caixaAtivos, ativosViews, maxLarg, true);

        boolean cheio = !BarraCalc.podeAdicionar(sel.size());
        ArrayList<LinearLayout> dispViews = new ArrayList<LinearLayout>();
        for (int i = 0; i < n; i++) {
          String c = chaves.get(i);
          if (sel.contains(c)) continue;
          badge[i].setVisibility(View.GONE);
          borda[i].setStroke(0, 0);
          borda[i].setColor(0x1FFFFFFF);
          rotulo[i].setTextColor(0xFFFCFCFF);
          chip[i].setAlpha(cheio ? 0.35f : 1f);
          chip[i].setContentDescription(BarraCalc.nome(c) + ", disponível");
          dispViews.add(chip[i]);
        }
        montarLinhas(a, d, caixaDisp, dispViews, maxLarg, false);

        int fileiras = BarraCalc.quantasFileiras(sel.size());
        sub.setText(sel.size() + " / " + BarraCalc.MAX_TOTAL + " · " + fileiras + (fileiras == 1 ? " fileira" : " fileiras") + " (até " + BarraCalc.MAX_POR_FILEIRA + "/fileira)");
        sub.setTextColor(cheio ? AMBAR : AMARELO);
        titDisp.setText(dispViews.isEmpty() ? "Todos os ícones estão na barra" : cheio ? "Limite de 16 atingido (toque em cima para tirar)" : "Disponíveis (toque para adicionar)");

        // animacao FLIP igual ao SimulSeletor
        raiz.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
          public boolean onPreDraw() {
            raiz.getViewTreeObserver().removeOnPreDrawListener(this);
            PathInterpolator curva = new PathInterpolator(0.4f, 0f, 0.2f, 1f);
            for (int i = 0; i < n; i++) {
              if (chip[i].getParent() == null) continue;
              chip[i].animate().cancel();
              if (antes[i] != null) {
                int[] agora = new int[2];
                chip[i].setTranslationX(0f);
                chip[i].setTranslationY(0f);
                chip[i].getLocationInWindow(agora);
                chip[i].setTranslationX(antes[i][0] - agora[0]);
                chip[i].setTranslationY(antes[i][1] - agora[1]);
              } else {
                chip[i].setTranslationX(0f);
                chip[i].setTranslationY(px(d, 8));
                chip[i].setAlpha(0f);
              }
              float alphaAlvo = sel.contains(chaves.get(i)) || BarraCalc.podeAdicionar(sel.size()) ? 1f : 0.35f;
              chip[i].setScaleX(0.95f);
              chip[i].setScaleY(0.95f);
              chip[i].animate().translationX(0f).translationY(0f).scaleX(1f).scaleY(1f).alpha(alphaAlvo)
                  .setDuration(220L).setInterpolator(curva).start();
            }
            return true;
          }
        });
      }
    };

    pronto.setOnClickListener(new View.OnClickListener() {
      public void onClick(View v) {
        int syncCount = 0;
        for (String c : sel) {
          String aj = BarraCalc.ajusteDe(c);
          // so liga: desligar aqui valeria em todos os modos (o ocultar fica na lista do modo)
          if (aj != null && prov.containsKey(aj) && prov.getInt(aj) == 0) { gravarAjuste(a, aj, 1); syncCount++; }
        }
        SharedPreferences p = Fx.prefs();
        // desligado so nas Configuracoes e nao tocado aqui: nao vira "oculto no modo" (senao religar la nao traria de volta)
        ArrayList<String> mexidos = new ArrayList<String>(chaves);
        for (String c : chaves) {
          String aj = BarraCalc.ajusteDe(c);
          if (!sel.contains(c) && aj != null && prov.containsKey(aj) && prov.getInt(aj) == 0) mexidos.remove(c);
        }
        if (p != null) p.edit().putString("clone_barra_ocultos_" + modo, BarraCalc.salvar(fora, mexidos, sel)).commit();
        Fx.log("barra topo: salvo ativos=" + sel.size() + " sync=" + syncCount + " modo=" + modo);
        try { dlg.dismiss(); } catch (Throwable ignored) {}
        a.recreate();
      }
    });

    atualiza[0].run();

    dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
    dlg.setContentView(raiz);
    Window w = dlg.getWindow();
    if (w != null) {
      w.setBackgroundDrawable(new ColorDrawable(0));
      int maxH = Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.72f);
      w.setLayout(-1, -2);
      w.setGravity(Gravity.BOTTOM);
      w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
      int folga = px(d, 8);
      w.getDecorView().setPadding(folga, 0, folga, folga);
      scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
      raiz.setMinimumHeight(px(d, 220));
      miolo.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
        public void onGlobalLayout() {
          miolo.getViewTreeObserver().removeOnGlobalLayoutListener(this);
          if (raiz.getHeight() > maxH) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) scroll.getLayoutParams();
            lp.height = maxH - px(d, 150);
            scroll.setLayoutParams(lp);
          }
        }
      });
    }
    dlg.setCanceledOnTouchOutside(true);
    dlg.show();
  }

  /** Distribui os chips em linhas que cabem na largura, separando visualmente Fileira 1 (1-8) e Fileira 2 (9-16) nos ativos. */
  private static void montarLinhas(Activity a, float d, LinearLayout caixa, ArrayList<LinearLayout> itens, int maxLarg, boolean ativos) {
    if (itens.isEmpty()) {
      TextView vazio = textoView(a, ativos ? "Nenhum ícone selecionado" : "—", 0xFF6E6E73, 12, false);
      vazio.setPadding(px(d, 6), px(d, 6), 0, px(d, 6));
      caixa.addView(vazio);
      return;
    }
    LinearLayout linha = null;
    int larguraLinha = 0;
    int gap = px(d, 6);
    int spec = View.MeasureSpec.makeMeasureSpec(maxLarg, View.MeasureSpec.AT_MOST);
    int hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
    for (int i = 0; i < itens.size(); i++) {
      LinearLayout item = itens.get(i);
      if (ativos && (i == 0 || i == BarraCalc.MAX_POR_FILEIRA)) {
        TextView f = textoView(a, i == 0 ? "Fileira 1 (até 8)" : "Fileira 2 (até 8)", 0xFF8E8E93, 11, false);
        f.setPadding(px(d, 4), i == 0 ? 0 : px(d, 8), 0, px(d, 4));
        caixa.addView(f);
        linha = null;
        larguraLinha = 0;
      }
      item.measure(spec, hSpec);
      int w = item.getMeasuredWidth() + gap;
      if (linha == null || larguraLinha + w > maxLarg) {
        linha = new LinearLayout(a);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.bottomMargin = gap;
        caixa.addView(linha, rlp);
        larguraLinha = 0;
      }
      LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-2, -2);
      ilp.rightMargin = gap;
      linha.addView(item, ilp);
      larguraLinha += w;
    }
  }

  private static LinkedHashSet<String> vistos() {
    LinkedHashSet<String> v = porModo.get(Caps.appMode);
    if (v == null) porModo.put(Caps.appMode, v = new LinkedHashSet<String>());
    return v;
  }

  private static TextView textoView(Activity a, String s, int cor, int sp, boolean negrito) {
    TextView t = new TextView(a);
    t.setText(s);
    t.setTextColor(cor);
    t.setTextSize(sp);
    if (negrito) t.setTypeface(null, Typeface.BOLD);
    return t;
  }

  private static int px(float d, float dp) { return Math.round(dp * d); }
}
