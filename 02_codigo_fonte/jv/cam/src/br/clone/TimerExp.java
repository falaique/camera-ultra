package br.clone;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

/**
 * fix218: contagem de tempo visivel durante exposicoes longas no modo Foto (> 1 s),
 * como no modo Pro, para nao parecer que o app travou. debug.clone.timerexp=0 desliga.
 */
public final class TimerExp {
  private TimerExp() {}
  private static final Handler UI = new Handler(Looper.getMainLooper());
  private static View caixa;
  private static int geracao;

  public static void iniciar(final Object cam, final long duracaoMs) {
    if (duracaoMs <= 1000L || !(cam instanceof Activity) || Fx.prop("debug.clone.timerexp", 1f) == 0f) return;
    final Activity a = (Activity) cam;
    final int g = ++geracao;
    final long inicio = SystemClock.uptimeMillis();
    UI.post(new Runnable() {
      @Override public void run() {
        if (g != geracao || a.isDestroyed()) return;
        fecharAtual();
        try {
          float d = a.getResources().getDisplayMetrics().density;
          LinearLayout box = new LinearLayout(a);
          box.setOrientation(LinearLayout.VERTICAL);
          box.setGravity(Gravity.CENTER_HORIZONTAL);
          GradientDrawable bg = new GradientDrawable();
          bg.setColor(0xCC111114);
          bg.setCornerRadius(20f * d);
          bg.setStroke(Math.max(1, Math.round(d)), 0x44FFD500);
          box.setBackground(bg);
          int ph = Math.round(18 * d), pv = Math.round(10 * d);
          box.setPadding(ph, pv, ph, pv);

          final TextView txt = new TextView(a);
          txt.setTextColor(0xFFFFFFFF);
          txt.setTextSize(14f);
          txt.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
          box.addView(txt);

          final int larg = Math.round(160 * d), alt = Math.max(2, Math.round(3 * d));
          FrameLayout trilho = new FrameLayout(a);
          GradientDrawable trBg = new GradientDrawable();
          trBg.setColor(0x33FFFFFF);
          trBg.setCornerRadius(alt);
          trilho.setBackground(trBg);
          final View barra = new View(a);
          GradientDrawable bBg = new GradientDrawable();
          bBg.setColor(0xFFFFD500);
          bBg.setCornerRadius(alt);
          barra.setBackground(bBg);
          trilho.addView(barra, new FrameLayout.LayoutParams(1, alt));
          LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(larg, alt);
          tlp.topMargin = Math.round(6 * d);
          box.addView(trilho, tlp);

          boolean deitado = a.getResources().getConfiguration().orientation == 2;
          FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
              FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
              Gravity.TOP | Gravity.CENTER_HORIZONTAL);
          lp.topMargin = Math.round(a.getResources().getDisplayMetrics().heightPixels * (deitado ? 0.14f : 0.22f));
          ((ViewGroup) a.getWindow().getDecorView()).addView(box, lp);
          caixa = box;

          final String totalStr = formatar(duracaoMs);
          Runnable tick = new Runnable() {
            @Override public void run() {
              if (g != geracao || caixa != box || a.isDestroyed()) return;
              long decorrido = SystemClock.uptimeMillis() - inicio;
              if (decorrido >= duracaoMs + 400L) { fecharAtual(); return; }
              long cl = Math.min(decorrido, duracaoMs);
              txt.setText("Expondo " + formatar(cl) + " / " + totalStr);
              ViewGroup.LayoutParams blp = barra.getLayoutParams();
              blp.width = Math.max(1, (int) (larg * cl / duracaoMs));
              barra.setLayoutParams(blp);
              UI.postDelayed(this, 80L);
            }
          };
          tick.run();
          Log.i("CloneFix", "timerexp: iniciado " + duracaoMs + " ms");
        } catch (Throwable t) { Log.i("CloneFix", "timerexp: " + t); }
      }
    });
  }

  public static void cancelar() {
    geracao++;
    UI.post(new Runnable() { @Override public void run() { fecharAtual(); } });
  }

  private static void fecharAtual() {
    View v = caixa;
    caixa = null;
    if (v != null && v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
  }

  private static String formatar(long ms) {
    if (ms >= 10000L) return Math.round(ms / 1000.0) + " s";
    return String.format(Locale.US, "%.1f s", ms / 1000.0).replace('.', ',');
  }
}
