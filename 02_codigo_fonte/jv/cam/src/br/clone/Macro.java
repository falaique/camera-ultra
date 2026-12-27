package br.clone;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Modo Macro (o antigo Comida). Ao entrar, 2,5x na barra do modo; um controle sempre a mao com a lanterna e o foco
 * manual. debug.clone.macrobarra=0 tira o controle, debug.clone.macrozoom muda o zoom inicial,
 * debug.clone.macroblur=1 devolve o desfoque do modo antigo.
 */
public final class Macro {
  private Macro() {}
  private static volatile float foco = -1f;             // dioptrias escolhidas; -1 = o mais perto que a lente faz
  private static volatile boolean lanterna;
  private static boolean zoomPendente, ajustesPendentes;
  private static int zoomAntes, voltarZoom;              // o FOTO recebe de volta o zoom que tinha
  private static View barra;

  static void entrou() { zoomAntes = Fx.zoomAtual(); voltarZoom = 0; foco = -1f; lanterna = false; zoomPendente = true; ajustesPendentes = true; }
  static void saiu(int modo) {
    voltarZoom = modo == 0 ? (zoomAntes > 0 ? zoomAntes : 1000) : 0;   // nos outros modos o app ja repoe o zoom
    lanterna = false; zoomPendente = false; ajustesPendentes = false;
  }
  static boolean lanterna() { return lanterna && Fx.macro && "0".equals(Fx.camBase()); }
  /** Distancia de foco do pedido, sem passar do limite da lente. */
  static float foco(float maisPerto) { return foco < 0f ? maisPerto : Math.min(foco, maisPerto); }
  /** Controle de 0 (perto) a 1000 (infinito) para dioptrias. */
  public static float dioptrias(int passo, float maisPerto) {
    return maisPerto * (1000 - Math.max(0, Math.min(1000, passo))) / 1000f;
  }
  /** Menor zoom do Macro (x1000, o numero da barra). debug.clone.macromin muda. So na traseira. */
  public static int minimo(int v) {
    if (!Fx.macro || !"0".equals(Fx.camBase())) return v;
    return Math.max(v, Math.round(Fx.prop("debug.clone.macromin", 2f) * 1000));
  }
  private static int campo(Object o, String n) throws Exception { return ((Integer) o.getClass().getField(n).get(o)).intValue(); }

  /**
   * ZoomLensListView.t: a fileira do Macro pode ser montada antes de o 2,5x entrar; o zoom atual que ela recebe
   * (w9.d: a = zoom, b = lente) nunca fica abaixo do minimo.
   */
  public static Object atual(Object d) {
    if (d == null || !Fx.macro || !"0".equals(Fx.camBase())) return d;
    try {
      if (campo(d, "a") >= minimo(0)) return d;
      Integer z = Math.round(Fx.prop("debug.clone.macrozoom", 2.5f) * 1000);
      return d.getClass().getConstructor(int.class, int.class).newInstance(z, campo(d, "b"));
    } catch (Throwable t) { log("zoom atual " + t); return d; }
  }

  /**
   * So os botoes do minimo para cima (itens w9.e, valor no campo b). So na fileira de niveis (LEVEL), em que vale o
   * maior botao menor ou igual ao zoom atual; sem nenhum assim o app lanca excecao (caiu vindo da frontal).
   */
  public static java.util.List<?> botoes(Object lista, java.util.List<?> itens, Object d) {
    if (itens == null || itens.isEmpty() || d == null || !Fx.macro || !"0".equals(Fx.camBase())) return itens;
    try {
      java.lang.reflect.Field cat = lista.getClass().getDeclaredField("i");
      cat.setAccessible(true);
      if (!"LEVEL".equals(String.valueOf(cat.get(lista)))) return itens;
      int min = minimo(0), agora = campo(d, "a");
      java.util.ArrayList<Object> fica = new java.util.ArrayList<Object>(itens.size());
      boolean temAtual = false;
      for (Object o : itens) {
        int v = campo(o, "b");
        if (v >= min) { fica.add(o); if (v <= agora) temAtual = true; }
      }
      return temAtual ? fica : itens;
    } catch (Throwable t) { log("botoes " + t); return itens; }
  }
  /** Adaptador do menu MAIS (lld/g.onBindViewHolder): o MACRO so aparece na traseira. */
  public static void item(Object adaptador, Object dono, int pos) {
    try {
      Object id = ((java.util.List<?>) adaptador.getClass().getField("d").get(adaptador)).get(pos);
      final View v = (View) dono.getClass().getField("itemView").get(dono);
      final boolean some = String.valueOf(id).contains("FOOD") && !"0".equals(Fx.camBase());
      v.setAlpha(1f);
      v.setVisibility(some ? View.INVISIBLE : View.VISIBLE);
      if (!some) return;
      Runnable esconder = new Runnable() { public void run() { v.setVisibility(View.INVISIBLE); v.setAlpha(0f); } };
      v.post(esconder);                       // o app volta a mostrar o item depois de monta-lo
      v.postDelayed(esconder, 400);
    } catch (Throwable t) { log("menu " + t); }
  }
  /** hd/d.O1: o desfoque em circulo do modo antigo fica desligado. */
  public static boolean semDesfoque() { return Fx.prop("debug.clone.macroblur", 0f) == 0f; }

  /** Junto com o histograma, a cada pedido de previa remontado (thread principal). */
  static void conferir(Activity a) {
    if (!Fx.macro) {
      tirar();
      if (voltarZoom > 0) { int z = voltarZoom; voltarZoom = 0; voltar(a, z, 10); }
      return;
    }
    if (!"0".equals(Fx.camBase())) { lanterna = false; tirar(); return; }   // a frontal nao tem macro
    pendentes(a);
    if (Fx.prop("debug.clone.macrobarra", 1f) == 0f) { tirar(); return; }
    if (barra == null || barra.getContext() != a || !barra.isAttachedToWindow()) por(a);
  }

  private static void pendentes(Activity a) {
    if (ajustesPendentes && Fx.macroAjustes()) ajustesPendentes = false;
    if (zoomPendente && Fx.zoomPara(a, Math.round(Fx.prop("debug.clone.macrozoom", 2.5f) * 1000))) zoomPendente = false;
  }

  private static void voltar(final Activity a, final int zoom, final int vezes) {
    a.getWindow().getDecorView().postDelayed(new Runnable() { public void run() {
      if (Fx.macro || Caps.appMode != 0 || vezes <= 0 || !"0".equals(Fx.camBase())) return;
      if (!Fx.zoomPara(a, zoom)) voltar(a, zoom, vezes - 1);
    } }, 400);
  }

  private static void tirar() {
    View v = barra;
    barra = null;
    if (v != null && v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
  }

  private static void icone(Activity a, ImageButton b) {
    int id = a.getResources().getIdentifier(lanterna ? "camera_quick_ic_torch_on" : "clone_torch_slash",
        "drawable", a.getPackageName());
    if (id != 0) b.setImageResource(id);
    if (lanterna) b.setColorFilter(0xFFFFD400); else b.clearColorFilter();
    b.setContentDescription(lanterna ? "Lanterna ligada" : "Lanterna desligada");
  }

  private static TextView rotulo(Activity a, String s) {
    TextView t = new TextView(a);
    t.setText(s);
    t.setTextColor(0xFFFFFFFF);
    t.setTextSize(13f);
    return t;
  }

  private static void por(final Activity a) {
    tirar();
    try {
      final float d = a.getResources().getDisplayMetrics().density;
      final LinearLayout l = new LinearLayout(a);
      l.setOrientation(LinearLayout.HORIZONTAL);
      l.setGravity(Gravity.CENTER_VERTICAL);
      GradientDrawable fundo = new GradientDrawable();
      fundo.setColor(0x99000000);
      fundo.setCornerRadius(24 * d);
      l.setBackground(fundo);
      l.setPadding((int) (4 * d), (int) (2 * d), (int) (14 * d), (int) (2 * d));
      final ImageButton b = new ImageButton(a);
      b.setBackground(null);
      b.setPadding(0, 0, 0, 0);                 // o estilo do ImageButton deixava o desenho minusculo
      b.setScaleType(ImageView.ScaleType.FIT_CENTER);
      icone(a, b);
      b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
        lanterna = !lanterna;
        icone(a, b);
        log("lanterna=" + lanterna);
        Fx.macroRefaz(a, false);
      } });
      l.addView(b, new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d)));
      TextView perto = rotulo(a, "Foco perto");
      perto.setPadding((int) (6 * d), 0, 0, 0);
      l.addView(perto);
      SeekBar s = new SeekBar(a);
      s.setMax(1000);
      s.setProgress(foco < 0f ? 0 : Math.round(1000f - 1000f * Math.min(1f, foco / Fx.minFoco())));
      s.setProgressTintList(ColorStateList.valueOf(0xFFFFFFFF));
      s.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
      s.setProgressBackgroundTintList(ColorStateList.valueOf(0x66FFFFFF));
      s.setContentDescription("Foco manual");
      s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
        public void onProgressChanged(SeekBar x, int passo, boolean pessoa) {
          if (!pessoa) return;
          foco = dioptrias(passo, Fx.minFoco());
          Fx.macroRefaz(a, true);
        }
        public void onStartTrackingTouch(SeekBar x) { }
        public void onStopTrackingTouch(SeekBar x) { log("foco=" + foco + " dioptrias"); }
      });
      l.addView(s, new LinearLayout.LayoutParams((int) (170 * d), LinearLayout.LayoutParams.WRAP_CONTENT));
      l.addView(rotulo(a, "∞"));
      FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT,
          FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
      boolean deitado = a.getResources().getConfiguration().orientation == 2;
      // embaixo da previa: no alto passava por cima do histograma e do rotulo da lente (debug.clone.macrobarra=0 volta)
      final boolean embaixo = Fx.prop("debug.clone.macrobarra", 1f) != 0f;
      p.topMargin = (int) (a.getResources().getDisplayMetrics().heightPixels
          * (embaixo ? (deitado ? 0.83f : 0.63f) : (deitado ? 0.04f : 0.11f)));
      ((ViewGroup) a.getWindow().getDecorView()).addView(l, p);
      barra = l;
      final int app = a.getResources().getIdentifier("quick_setting_button_main", "id", a.getPackageName());
      l.postDelayed(new Runnable() { public void run() {
        if (barra != l) return;
        if (!Fx.macro || !"0".equals(Fx.camBase())) { conferir(a); return; }
        pendentes(a);
        View ref = app == 0 ? null : a.findViewById(app);            // some junto com os botoes do app (no disparo)
        l.setVisibility(ref == null || ref.isShown() ? View.VISIBLE : View.INVISIBLE);
        View pv = embaixo ? Histo.previa(a.getWindow().getDecorView()) : null;
        if (pv != null && pv.getHeight() > 0 && l.getHeight() > 0) {
          int[] q = new int[2];
          pv.getLocationInWindow(q);
          boolean dt = a.getResources().getConfiguration().orientation == 2;
          // nunca abaixo da linha dos botoes de zoom (em pe, a previa alta vai por baixo deles)
          int baixo = Math.min(q[1] + pv.getHeight(), (int) (a.getWindow().getDecorView().getHeight() * (dt ? 0.97f : 0.70f)));
          FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) l.getLayoutParams();
          int y = baixo - l.getHeight() - (int) (12 * d);
          if (Math.abs(lp.topMargin - y) > 2) { lp.topMargin = y; l.setLayoutParams(lp); }
        }
        l.postDelayed(this, 300);
      } }, 300);
      log("controle no visor");
    } catch (Throwable t) { log("controle " + t); }
  }

  private static void log(String s) { Log.i("CloneFix", "macro: " + s); }
}
