package br.clone;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

/**
 * O que acompanha a gravacao: borda vermelha na tela (nao entra no video; amarela na pausa) e o tempo restante no
 * visor do Video. debug.clone.borda=0 e debug.clone.resta=0 desligam; os dois tambem estao em "Mais ajustes".
 */
final class Gravando {
  static final String BORDA = "clone_borda", RESTA = "clone_resta", SILENCIO = "clone_dnd";
  private static final String ANTES = "clone_dnd_antes";   // fica salvo: se o app morrer gravando, desfaz na proxima abertura

  private static View borda;
  private static long desde, soma, livreAntes;          // tempo gravado e espaco livre quando comecou
  private static String formato = "", resta = "", destaVez = "";   // destaVez: formato da gravacao em curso (so no modo Video)
  private static long lido;

  private Gravando() {}

  private static boolean quer(String chave, String debug) {
    SharedPreferences p = Fx.prefs();
    return Fx.prop(debug, 1f) != 0f && (p == null || Pref.ligado(p, chave, true));
  }

  private static long livres() {
    try { return new StatFs(Environment.getExternalStorageDirectory().getPath()).getAvailableBytes(); }
    catch (Throwable t) { return 0; }
  }

  /** Ha uma gravacao em curso (ou em pausa). */
  static boolean ativa() { return desde != 0 || soma != 0; }

  /** Estado do gravador do app (z8/i1). */
  static synchronized void estado(String n) {
    long agora = SystemClock.elapsedRealtime();
    boolean grava = n.equals("RECORDING"), pausa = n.equals("PAUSING") || n.equals("PAUSED");
    if (grava && desde == 0) {
      // gravacao rapida do Foto, Timelapse e Video Pro nao contam: o "formato" lembrado e o do modo Video
      if (soma == 0) { livreAntes = livres(); destaVez = Caps.appMode == 1 ? formato : ""; silencia(true); }
      desde = agora;
    } else if (!grava && desde != 0) {
      soma += agora - desde;
      desde = 0;
    }
    if (n.equals("IDLE") || n.equals("PREPARED")) {
      if (soma > 20000 && !destaVez.isEmpty()) medido((livreAntes - livres()) * 1000 / soma);
      destaVez = "";
      soma = 0;
      lido = 0;
      silencia(false);
    }
    final int cor = grava || n.equals("RESUMING") ? 0xFFC4161C : pausa ? 0xFFFFB300 : 0;
    new Handler(Looper.getMainLooper()).post(() -> { borda(cor); Topo.gravando(); });
  }

  static NotificationManager avisos(Context c) {
    return c == null ? null : (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
  }

  /** Nao perturbe durante a gravacao (so alarmes). Se ja estava em algum nao perturbe, nao mexe. */
  private static void silencia(boolean liga) {
    try {
      SharedPreferences p = Fx.prefs();
      NotificationManager m = avisos(Fx.atividade() != null ? Fx.atividade() : Raw.app());
      if (p == null || m == null || !m.isNotificationPolicyAccessGranted()) return;
      if (liga) {
        if (!Pref.ligado(p, SILENCIO, false) || Fx.prop("debug.clone.naoperturbe", 1f) == 0f) return;
        int antes = m.getCurrentInterruptionFilter();
        if (antes != NotificationManager.INTERRUPTION_FILTER_ALL) return;
        p.edit().putString(ANTES, String.valueOf(antes)).commit();
        m.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS);
        Fx.log("gravando: nao perturbe ligado");
      } else if (p.contains(ANTES)) {
        // so desfaz o que e nosso: se a pessoa trocou de modo nesse meio tempo, fica o dela
        if (m.getCurrentInterruptionFilter() == NotificationManager.INTERRUPTION_FILTER_ALARMS) {
          m.setInterruptionFilter(Integer.parseInt(String.valueOf(p.getAll().get(ANTES))));
          Fx.log("gravando: nao perturbe desfeito");
        }
        p.edit().remove(ANTES).apply();
      }
    } catch (Throwable t) { Fx.log("gravando: " + t); }
  }

  /** A cada previa montada: sem gravacao em curso, nada de nao perturbe que tenha sobrado. */
  static synchronized void sobrou() { if (desde == 0 && soma == 0) silencia(false); }

  private static void medido(long porSegundo) {
    SharedPreferences p = Fx.prefs();
    if (p == null || porSegundo <= 0) return;
    p.edit().putString("clone_taxa_" + destaVez, String.valueOf(porSegundo)).apply();
    Fx.log("gravando: taxa medida " + porSegundo * 8 / 1000000 + " Mbps em " + destaVez);
  }

  private static void borda(int cor) {
    try {
      if (cor == 0 || !quer(BORDA, "debug.clone.borda")) {
        if (borda != null && borda.getParent() != null) ((ViewGroup) borda.getParent()).removeView(borda);
        borda = null;
        return;
      }
      Activity a = Fx.atividade();
      if (a == null) return;
      ViewGroup raiz = (ViewGroup) a.findViewById(android.R.id.content);
      if (borda == null || borda.getParent() != raiz) {
        if (borda != null && borda.getParent() != null) ((ViewGroup) borda.getParent()).removeView(borda);
        borda = new View(a);
        raiz.addView(borda, new ViewGroup.LayoutParams(-1, -1));
      }
      GradientDrawable g = new GradientDrawable();
      g.setColor(0);
      float dp = a.getResources().getDisplayMetrics().density;
      int traco = Math.round(5 * dp);
      g.setStroke(traco, cor);
      // acompanha o canto arredondado da tela (pedido do dono, 27/12): reta, a borda sumia nas quinas
      android.view.WindowInsets margens = raiz.getRootWindowInsets();
      android.view.RoundedCorner canto = margens == null ? null : margens.getRoundedCorner(android.view.RoundedCorner.POSITION_TOP_LEFT);
      g.setCornerRadius(Math.max(0f, (canto == null ? 14 * dp : canto.getRadius()) - traco / 2f));
      borda.setBackground(g);
    } catch (Throwable t) { Fx.log("gravando: " + t); }
  }

  /** O texto do formato do visor com uma linha "resta ..." embaixo. */
  static synchronized String comTempo(String visor) {
    if (visor.isEmpty() || !quer(RESTA, "debug.clone.resta")) return visor;
    long agora = SystemClock.elapsedRealtime();
    String f = visor.replace('\n', ' ');
    if (!f.equals(formato) || agora - lido > 5000) {
      formato = f;
      lido = agora;
      int[] r = Fx.videoRes();
      SharedPreferences p = Fx.prefs();
      long m = 0;
      try { if (p != null) m = Long.parseLong(p.getString("clone_taxa_" + formato, "0")); } catch (Throwable ignored) { }
      resta = r == null ? "" : "resta " + TempoCalc.resta(livres(), TempoCalc.porSegundo(r[0], r[1], m));
    }
    return resta.isEmpty() ? visor : visor + "\n" + resta;
  }
}
