package br.clone;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import java.lang.ref.WeakReference;

/**
 * Aviso 63 (fix225): micro-interacoes minimalistas estilo Apple.
 * - Micro-pulso no botao de disparo (~120 ms) + piscada rapida da previa (~60 ms) ao fotografar.
 * - Micro-haptica CLOCK_TICK nos passos dos sliders Pro (respeitando Vibra.BARRAS).
 * - Pulso suave (~180 ms) no quadrado de foco ao tocar na previa.
 * Rollback: debug.clone.pulso=0 (animacoes) e debug.clone.haptica=0 (CLOCK_TICK extra).
 */
final class Pulso {
  private static final Handler UI = new Handler(Looper.getMainLooper());
  private static final PathInterpolator CURVA = new PathInterpolator(0.2f, 0f, 0f, 1f);
  private static final int TAG_PISCA = 0x434C5053; // "CLPS"
  private static volatile long ultDisparo, ultBarra, ultFoco;
  private static WeakReference<View> piscaRef = new WeakReference<View>(null);

  private Pulso() {}

  /** Pulso ~120 ms no botao de disparo + piscada ~60 ms na previa ao fotografar. */
  static void disparo(final Object cam) {
    if (!(cam instanceof Activity) || Fx.prop("debug.clone.pulso", 1f) == 0f) return;
    long agora = SystemClock.uptimeMillis();
    if (agora - ultDisparo < 220L) return;
    ultDisparo = agora;
    final Activity a = (Activity) cam;
    UI.post(new Runnable() {
      public void run() {
        try {
          if (a.isDestroyed() || a.isFinishing()) return;
          String pk = a.getPackageName();
          View btn = acharPorNomes(a, pk, "normal_center_button", "center_button", "shutter_area");
          if (btn != null && btn.isShown()) {
            btn.animate().cancel();
            btn.animate().scaleX(0.90f).scaleY(0.90f).setDuration(45L).setInterpolator(CURVA)
                .withEndAction(new Runnable() {
                  public void run() {
                    btn.animate().scaleX(1f).scaleY(1f).setDuration(75L).setInterpolator(CURVA).start();
                  }
                }).start();
          }
          piscarPrevia(a);
          Log.d("CloneFix", "pulso: disparo" + (btn != null ? " + botao" : ""));
        } catch (Throwable t) { Log.d("CloneFix", "pulso: erro " + t); }
      }
    });
  }

  private static void piscarPrevia(Activity a) {
    SurfaceView sv = Histo.previa(a.getWindow().getDecorView());
    if (sv == null || !sv.isShown() || !(sv.getParent() instanceof ViewGroup)) return;
    ViewGroup pai = (ViewGroup) sv.getParent();
    View v = piscaRef.get();
    if (v == null || v.getParent() != pai) {
      View antiga = pai.findViewWithTag(Integer.valueOf(TAG_PISCA));
      if (antiga != null) v = antiga;
      else {
        v = new View(a);
        v.setTag(Integer.valueOf(TAG_PISCA));
        v.setBackgroundColor(0xFF000000);
        v.setAlpha(0f);
        v.setClickable(false);
        v.setFocusable(false);
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        pai.addView(v, pai.indexOfChild(sv) + 1, new ViewGroup.LayoutParams(sv.getWidth(), sv.getHeight()));
      }
      piscaRef = new WeakReference<View>(v);
    }
    ViewGroup.LayoutParams lp = v.getLayoutParams();
    if (lp.width != sv.getWidth() || lp.height != sv.getHeight()) {
      lp.width = sv.getWidth();
      lp.height = sv.getHeight();
      v.setLayoutParams(lp);
    }
    v.setX(sv.getX());
    v.setY(sv.getY());
    v.setVisibility(View.VISIBLE);
    final View fv = v;
    fv.animate().cancel();
    fv.setAlpha(0f);
    fv.animate().alpha(0.32f).setDuration(25L).setInterpolator(CURVA)
        .withEndAction(new Runnable() {
          public void run() {
            fv.animate().alpha(0f).setDuration(45L).setInterpolator(CURVA)
                .withEndAction(new Runnable() {
                  public void run() { fv.setVisibility(View.GONE); }
                }).start();
          }
        }).start();
  }

  /** Micro-haptica leve (CLOCK_TICK) nos passos da barra Pro, respeitando Vibra.BARRAS. */
  static void barraPro(final Object cam) {
    if (!(cam instanceof Activity) || Fx.prop("debug.clone.haptica", 1f) == 0f) return;
    if (!Vibra.pode(Vibra.BARRAS)) return;
    long agora = SystemClock.uptimeMillis();
    if (agora - ultBarra < 35L) return;
    ultBarra = agora;
    try {
      View d = ((Activity) cam).getWindow().getDecorView();
      if (d != null) d.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
    } catch (Throwable ignored) {}
  }

  /** Pulso suave (~180 ms) no quadrado de foco quando o usuario toca na previa. */
  static void foco(final Object cam) {
    if (!(cam instanceof Activity) || Fx.prop("debug.clone.pulso", 1f) == 0f) return;
    long agora = SystemClock.uptimeMillis();
    if (agora - ultFoco < 160L) return;
    ultFoco = agora;
    final Activity a = (Activity) cam;
    UI.post(new Runnable() {
      public void run() {
        try {
          if (a.isDestroyed() || a.isFinishing()) return;
          String pk = a.getPackageName();
          View af = acharPorNomes(a, pk, "ae_af_circle_group", "ae_af_group", "ae_af");
          if (af == null || !af.isShown()) return;
          af.animate().cancel();
          af.setScaleX(1.14f);
          af.setScaleY(1.14f);
          af.animate().scaleX(1f).scaleY(1f).setDuration(180L).setInterpolator(CURVA).start();
        } catch (Throwable ignored) {}
      }
    });
  }

  private static View acharPorNomes(Activity a, String pk, String... nomes) {
    for (String n : nomes) {
      int id = a.getResources().getIdentifier(n, "id", pk);
      if (id != 0) {
        View v = a.findViewById(id);
        if (v != null && v.isShown()) return v;
      }
    }
    return null;
  }
}
