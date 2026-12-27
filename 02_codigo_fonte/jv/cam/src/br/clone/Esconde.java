package br.clone;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.lang.ref.WeakReference;
import java.util.ArrayList;

/** Botao que esconde os controles e deixa so o disparo (pedido do Ique, 26/12): barra de cima, zoom, galeria, troca
 *  de camera, modos, histograma, abertura/distancia focal, barra manual e grade. O estado fica salvo.
 *  So muda a transparencia (setTransitionAlpha, que o app nao mexe): nada do estado da camera muda, e uma camada
 *  transparente engole os toques onde havia botao. Desligado por padrao desde 27/12 (o botao
 *  nativo de ocultar controles faz o mesmo e gira deitado); debug.clone.esconder=1 liga. */
public final class Esconde {
  private Esconde() {}

  static final String CHAVE = "clone_esconde";
  private static View olho, barreira;
  private static final ArrayList<WeakReference<View>> escondidas = new ArrayList<>(), livres = new ArrayList<>();
  private static final String[] FICAM = { "screen_flash", "night_screen_flash", "panorama_guide" };   // luz do flash de tela e guia da panoramica

  static boolean ligado() {
    SharedPreferences p = Fx.prefs();
    return p != null && Pref.ligado(p, CHAVE, false);
  }

  /** Thread principal, a cada sessao de previa nova. */
  static void conferir(Activity a) {
    try {
      if (Fx.prop("debug.clone.esconder", 0f) == 0f) { restaurar(); tirar(); return; }
      ViewGroup raiz = (ViewGroup) a.findViewById(android.R.id.content);
      if (raiz == null || raiz.getHeight() == 0) return;
      ArrayList<View> camadas = achaTodas(a, "shooting_mode_layer");
      if (camadas.isEmpty() || !(camadas.get(0) instanceof ViewGroup) || camadas.get(0).getHeight() == 0) return;
      ViewGroup camada = (ViewGroup) camadas.get(0);
      if (olho == null || olho.getParent() != camada || barreira == null || barreira.getParent() != raiz) criar(a, raiz, camada);
      aplicar(a);
    } catch (Throwable t) { log("conferir " + t); }
  }

  private static void criar(final Activity a, ViewGroup raiz, ViewGroup camada) {
    tirar();
    View b = new View(a) {
      @Override public boolean onTouchEvent(MotionEvent e) {
        return e.getActionMasked() != MotionEvent.ACTION_DOWN || emCima(e.getRawX(), e.getRawY());
      }
    };
    raiz.addView(b, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    barreira = b;
    View v = new Olho(a);
    v.setContentDescription("Esconder os controles");
    v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
      SharedPreferences p = Fx.prefs();
      if (p == null) return;
      boolean novo = !ligado();
      Pref.grava(p, CHAVE, novo, false);
      aplicar(a);
      x.invalidate();
      log("toque -> " + novo);
    } });
    float d = a.getResources().getDisplayMetrics().density;
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.round(36 * d), Math.round(36 * d), Gravity.TOP | Gravity.START);
    lp.leftMargin = Math.round(10 * d);
    lp.topMargin = Math.round(camada.getHeight() * 0.19f + 44 * d);   // embaixo do sol do brilho
    camada.addView(v, lp);
    Desvia.registra(a, v);
    olho = v;
  }

  /** Todas as visoes com este nome: a Samsung repete nomes (ha dois left_button, um deles invisivel). */
  private static ArrayList<View> achaTodas(Activity a, String nome) {
    ArrayList<View> r = new ArrayList<>();
    int id = a.getResources().getIdentifier(nome, "id", a.getPackageName());
    if (id != 0) junta(a.getWindow().getDecorView(), id, r);
    return r;
  }

  private static void junta(View v, int id, ArrayList<View> r) {
    if (v.getId() == id) r.add(v);
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) junta(g.getChildAt(i), id, r);
    }
  }

  private static boolean fica(View v) {
    if (v == olho) return true;
    if (v.getId() == View.NO_ID) return false;
    try {
      String n = v.getResources().getResourceEntryName(v.getId());
      for (String f : FICAM) if (f.equals(n)) return true;
    } catch (Throwable ignored) {}
    return false;
  }

  private static boolean temQueFicar(View v) {
    if (fica(v)) return true;
    if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (temQueFicar(((ViewGroup) v).getChildAt(i))) return true;
    return false;
  }

  private static void some(View v) {
    if (v == null || fica(v)) return;
    if (v instanceof ViewGroup && temQueFicar(v)) {   // ha flash ou guia la dentro: esconde so os outros
      for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) some(((ViewGroup) v).getChildAt(i));
      return;
    }
    v.setTransitionAlpha(0f);
    escondidas.add(new WeakReference<View>(v));
  }

  private static void aplicar(Activity a) {
    restaurar();
    if (olho != null) { olho.setAlpha(ligado() ? 0.45f : 1f); olho.invalidate(); }
    if (!ligado()) return;
    // Grupos inteiros (ocupam a tela toda, entao nao servem para barrar toque)
    for (String n : new String[] { "quick_setting_indicator_list_area", "zoom_button_list_layout" })
      for (View v : achaTodas(a, n)) if (v.getParent() instanceof View) some((View) v.getParent());
    for (String n : new String[] { "indicator", "left_button", "right_button", "shooting_mode_list_area", "guide_line_view" })
      for (View v : achaTodas(a, n)) some(v);
    // Camada do modo: tudo menos a area do disparo (contagem do temporizador)
    ArrayList<View> camadas = achaTodas(a, "shooting_mode_layer");
    View camada = camadas.isEmpty() ? null : camadas.get(0);
    int disparo = a.getResources().getIdentifier("shutter_area", "id", a.getPackageName());
    if (camada instanceof ViewGroup) {
      ViewGroup c = (ViewGroup) camada;
      for (int i = 0; i < c.getChildCount(); i++) {
        View f = c.getChildAt(i);
        if (f == olho) continue;
        if (f.getId() == disparo) continue;
        String nome = "";
        try { if (f.getId() != View.NO_ID) nome = a.getResources().getResourceEntryName(f.getId()); } catch (Throwable ignored) {}
        if (f instanceof ViewGroup && nome.startsWith("shooting_mode_")) {
          ViewGroup g = (ViewGroup) f;
          for (int j = 0; j < g.getChildCount(); j++) if (g.getChildAt(j).getId() != disparo) some(g.getChildAt(j));
        } else some(f);
      }
    }
    // Disparo, avisos e menus continuam respondendo mesmo que haja algo escondido embaixo
    for (String n : new String[] { "center_button", "shutter_area", "popup_layer_main", "menu_layer_main" })
      for (View v : achaTodas(a, n)) livres.add(new WeakReference<View>(v));
    if (olho != null) livres.add(new WeakReference<View>(olho));   // o olho nunca e barrado
  }

  /** O toque caiu onde havia um botao escondido? */
  private static boolean emCima(float x, float y) {
    if (!ligado()) return false;
    for (WeakReference<View> w : livres) { View v = w.get(); if (v != null && acerta(v, x, y)) return false; }
    for (WeakReference<View> w : escondidas) { View v = w.get(); if (v != null && acerta(v, x, y)) return true; }
    return false;
  }

  /** Ha um botao (ou peca pequena) desta arvore no ponto? Caixas grandes e faixas de largura inteira nao contam por si. */
  private static boolean acerta(View v, float x, float y) {
    if (!v.isShown() || v.getWidth() == 0 || v.getHeight() == 0) return false;
    if (!Desvia.naTela(v).contains(x, y)) return false;
    View raiz = v.getRootView();
    float fracao = (float) v.getWidth() * v.getHeight() / ((float) raiz.getWidth() * raiz.getHeight());
    if (v.isClickable() && fracao < 0.3f) return true;
    if (!(v instanceof ViewGroup)) return fracao < 0.1f && v.getWidth() < raiz.getWidth() * 0.9f;
    ViewGroup g = (ViewGroup) v;
    for (int i = 0; i < g.getChildCount(); i++) if (acerta(g.getChildAt(i), x, y)) return true;
    return false;
  }

  private static void restaurar() {
    for (WeakReference<View> w : escondidas) { View v = w.get(); if (v != null) v.setTransitionAlpha(1f); }
    escondidas.clear();
    livres.clear();
  }

  private static void tirar() {
    for (View v : new View[] { olho, barreira }) if (v != null && v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
    olho = null;
    barreira = null;
  }

  private static final class Olho extends View {
    private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
    Olho(Context c) { super(c); }
    @Override protected void onDraw(Canvas c) {
      float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy);
      tinta.setStyle(Paint.Style.FILL);
      tinta.setColor(0x66000000);
      c.drawCircle(cx, cy, r, tinta);
      tinta.setColor(0xFFFCFCFC);
      tinta.setStyle(Paint.Style.STROKE);
      tinta.setStrokeWidth(r * 0.09f);
      tinta.setStrokeCap(Paint.Cap.ROUND);
      Path o = new Path();
      o.moveTo(cx - r * 0.55f, cy);
      o.quadTo(cx, cy - r * 0.55f, cx + r * 0.55f, cy);
      o.quadTo(cx, cy + r * 0.55f, cx - r * 0.55f, cy);
      c.drawPath(o, tinta);
      c.drawCircle(cx, cy, r * 0.14f, tinta);
      if (ligado()) c.drawLine(cx - r * 0.45f, cy + r * 0.45f, cx + r * 0.45f, cy - r * 0.45f, tinta);   // riscado = escondido
    }
  }

  private static void log(String s) { Log.i("CloneFix", "esconde: " + s); }
}
