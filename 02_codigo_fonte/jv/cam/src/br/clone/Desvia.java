package br.clone;

import android.app.Activity;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import java.lang.ref.WeakReference;
import java.util.ArrayList;

/** Deitado, a barra manual passa por baixo dos botoes flutuantes (brilho e esconder) e eles cobriam o ISO. Antes de cada
 *  desenho, se um deles cai em cima da barra (ou do seletor aberto), sobe para logo acima dela; em pe volta ao lugar.
 *  A camada do app e a de retrato girada: as contas sao feitas em coordenadas da tela. debug.clone.desvia=0 desliga. */
final class Desvia {
  private Desvia() {}

  private static final ArrayList<WeakReference<View>> botoes = new ArrayList<>(), pecas = new ArrayList<>();
  private static WeakReference<View> instaladoEm;
  private static long procurado;

  static void registra(Activity a, View botao) {
    for (int i = botoes.size() - 1; i >= 0; i--) if (botoes.get(i).get() == null || !botoes.get(i).get().isAttachedToWindow()) botoes.remove(i);
    botoes.add(new WeakReference<>(botao));
    final View decor = a.getWindow().getDecorView();
    if (instaladoEm != null && instaladoEm.get() == decor) return;
    instaladoEm = new WeakReference<>(decor);
    decor.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
      public boolean onPreDraw() {
        try { ajusta(decor); } catch (Throwable t) { Log.i("CloneFix", "desvia: " + t); }
        return true;
      }
    });
  }

  private static void procura(View v) {
    if (v instanceof ViewGroup) {
      if (v.getClass().getName().endsWith(".ProSliderContainerView")) pecas.add(new WeakReference<>(v));
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) procura(g.getChildAt(i));
    }
    if (v.getId() != View.NO_ID && v.getId() == idItem) pecas.add(new WeakReference<>(v));
  }

  private static int idItem;

  private static void ajusta(View decor) {
    if (idItem == 0) idItem = decor.getResources().getIdentifier("pro_collapsed_item", "id", decor.getContext().getPackageName());
    long agora = SystemClock.uptimeMillis();
    if (agora - procurado > 700) {   // a barra e recriada a cada troca de modo
      procurado = agora;
      pecas.clear();
      procura(decor);
    }
    boolean ligado = Fx.prop("debug.clone.desvia", 1f) != 0f;
    float d = decor.getResources().getDisplayMetrics().density;
    RectF barra = null;
    if (ligado) for (WeakReference<View> w : pecas) {
      View v = w.get();
      if (v == null || !v.isShown() || v.getAlpha() == 0f || v.getWidth() == 0 || v.getHeight() == 0) continue;
      RectF r = naTela(v);
      if (r.height() > decor.getHeight() * 0.35f) continue;   // caixa que cobre a tela nao e a barra
      if (barra == null) barra = r; else barra.union(r);
    }
    for (WeakReference<View> w : botoes) {
      View b = w.get();
      if (b == null || !b.isAttachedToWindow() || b.getWidth() == 0 || !(b.getParent() instanceof View)) continue;
      View pai = (View) b.getParent();
      Matrix doPai = new Matrix();
      pai.transformMatrixToGlobal(doPai);
      // onde o botao estaria sem o desvio
      RectF r = new RectF(b.getLeft(), b.getTop(), b.getRight(), b.getBottom());
      r.offset(-pai.getScrollX(), -pai.getScrollY());
      doPai.mapRect(r);
      float sobe = 0;
      if (barra != null && RectF.intersects(r, barra)) sobe = Math.max(barra.top - 6 * d - r.bottom, -r.top);
      float[] v = { 0, sobe };
      Matrix volta = new Matrix();
      if (sobe != 0 && doPai.invert(volta)) volta.mapVectors(v); else { v[0] = 0; v[1] = 0; }
      if (Math.abs(b.getTranslationX() - v[0]) > 0.5f) b.setTranslationX(v[0]);
      if (Math.abs(b.getTranslationY() - v[1]) > 0.5f) b.setTranslationY(v[1]);
    }
  }

  static RectF naTela(View v) {
    Matrix m = new Matrix();
    v.transformMatrixToGlobal(m);
    RectF r = new RectF(0, 0, v.getWidth(), v.getHeight());
    m.mapRect(r);
    return r;
  }
}
