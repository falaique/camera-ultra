package br.clone;

import android.app.Activity;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

/** Botao do formato de video na barra (aviso 50): "4K 30" em cima; cor e proporcao embaixo, LOG/HDR em amarelo.
 *  debug.clone.formatobotao=0 volta ao icone do app. */
final class FormatoBotao {
  private static java.lang.ref.WeakReference<Activity> de;

  /** Chamado quando a barra e montada. Confere a cada meio segundo, porque o app redesenha o icone ao mudar o ajuste. */
  static void seguir(final Activity a) {
    if (a == null || (de != null && de.get() == a)) return;
    de = new java.lang.ref.WeakReference<Activity>(a);
    final View decor = a.getWindow().getDecorView();
    decor.post(new Runnable() {
      public void run() {
        if (de == null || de.get() != a || a.isDestroyed()) return;
        try { aplicar(a); } catch (Throwable t) { android.util.Log.i("CloneFix", "formato botao: " + t); }
        try { Vibra.tela(decor); } catch (Throwable t) { android.util.Log.i("CloneFix", "vibra tela: " + t); }
        decor.postDelayed(this, 500L);
      }
    });
  }

  private static void aplicar(Activity a) {
    if (Fx.prop("debug.clone.formatobotao", 1f) == 0f) return;
    // Video, Video Pro, Timelapse e Gravacao Simultanea (fix217/219): usam o mesmo painel Formato do video
    if (Caps.appMode != 1 && Caps.appMode != 12 && Caps.appMode != 36 && Caps.appMode != 42) return;
    Resources r = a.getResources();
    String pk = a.getPackageName();
    int nome = r.getIdentifier("Title_VideoSize", "string", pk);
    View lista = a.findViewById(r.getIdentifier("quick_setting_indicator_list", "id", pk));
    if (nome == 0 || !(lista instanceof ViewGroup) || !lista.isShown()) return;
    ViewGroup g = (ViewGroup) lista;
    for (int i = 0; i < g.getChildCount(); i++) {
      View c = g.getChildAt(i);
      if (!r.getString(nome).equals(String.valueOf(c.getContentDescription()))) continue;
      View v = c.findViewById(r.getIdentifier("quick_setting_button_image", "id", pk));
      if (!(v instanceof ImageView)) return;
      String[] t = Fx.visorFormato().split("\n");
      if (t.length < 2) return;                                    // sem o tamanho, fica o icone do app
      String prop = Fx.proporcaoVideo();
      String chave = t[0] + "|" + t[1] + "|" + prop;
      Drawable atual = ((ImageView) v).getDrawable();
      if (atual instanceof Icone && ((Icone) atual).chave.equals(chave)) return;
      ((ImageView) v).setImageDrawable(new Icone(t[0], t[1], prop, r.getDisplayMetrics().density, chave));
      return;
    }
  }

  private static final class Icone extends Drawable {
    final String chave;
    private final String cima, cor, prop;
    private final float dp;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Icone(String cima, String cor, String prop, float dp, String chave) {
      this.cima = cima; this.cor = cor; this.prop = prop; this.dp = dp; this.chave = chave;
      p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
    }

    @Override public int getIntrinsicWidth() { return Math.round(36 * dp); }
    @Override public int getIntrinsicHeight() { return Math.round(36 * dp); }

    @Override public void draw(Canvas c) {
      Rect b = getBounds();
      float largura = b.width(), cx = b.exactCenterX(), cy = b.exactCenterY(), k = b.height() / (36f * dp);
      p.setTextAlign(Paint.Align.CENTER);
      p.setColor(0xFFFCFCFF);
      p.setTextSize(11.5f * dp * k);
      caber(cima, largura);
      c.drawText(cima, cx, cy - 1.5f * dp * k, p);
      String resto = prop.isEmpty() ? "" : " " + prop;
      p.setTextAlign(Paint.Align.LEFT);
      p.setTextSize(9f * dp * k);
      caber(cor + resto, largura);
      float x = cx - p.measureText(cor + resto) / 2f, y = cy + 9.5f * dp * k;
      p.setColor("SDR".equals(cor) ? 0xFFC8C8CC : 0xFFFFD500);
      c.drawText(cor, x, y, p);
      p.setColor(0xFFC8C8CC);
      c.drawText(resto, x + p.measureText(cor), y, p);
    }

    private void caber(String s, float largura) {
      float l = p.measureText(s);
      if (l > largura && l > 0) p.setTextSize(p.getTextSize() * largura / l);
    }

    @Override public void setAlpha(int alfa) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
  }
}
