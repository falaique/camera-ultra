package br.clone;

import android.animation.LayoutTransition;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;

/**
 * Aviso 61 (fix231): animacoes suaves (150-250 ms, curva One UI) para paineis, menus e cartoes.
 * Chave de desligamento: debug.clone.animsuave=0 volta ao instantaneo.
 */
final class Anim {
  private Anim() {}

  private static final PathInterpolator CURVA = new PathInterpolator(0.22f, 0.25f, 0f, 1f);
  private static final long MS_PAINEL = 160L;
  private static final long MS_LAYOUT = 150L;

  static boolean ativa() { return Fx.prop("debug.clone.animsuave", 1f) != 0f; }

  /** Entrada suave de painel flutuante ou dialogo: fade + leve deslocamento vertical (200 ms). */
  static void painel(View v) {
    if (v == null || !ativa()) return;
    float dp = v.getResources().getDisplayMetrics().density;
    v.setAlpha(0f);
    v.setTranslationY(14f * dp);
    v.animate().alpha(1f).translationY(0f).setDuration(MS_PAINEL).setInterpolator(CURVA).start();
  }

  /** LayoutTransition suave (180 ms) para grupos de cartoes, menus e listas dinamicas. */
  static void layout(ViewGroup g) {
    if (g == null || !ativa()) return;
    LayoutTransition lt = new LayoutTransition();
    lt.setDuration(MS_LAYOUT);
    lt.setInterpolator(LayoutTransition.APPEARING, CURVA);
    lt.setInterpolator(LayoutTransition.DISAPPEARING, CURVA);
    lt.setInterpolator(LayoutTransition.CHANGE_APPEARING, CURVA);
    lt.setInterpolator(LayoutTransition.CHANGE_DISAPPEARING, CURVA);
    lt.enableTransitionType(LayoutTransition.CHANGING);
    lt.setDuration(LayoutTransition.CHANGING, MS_LAYOUT);
    lt.setInterpolator(LayoutTransition.CHANGING, CURVA);
    g.setLayoutTransition(lt);
  }
}
