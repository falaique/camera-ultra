package br.clone;

import android.util.Log;
import android.util.Size;

/** Gancho em vb.c.k (tamanho da previa): aplica HfrCalc com a resolucao de gravacao (enum l9.a2: m=largura, d=altura, g=fps). */
public final class Hfr {
  private Hfr() {}

  public static Size previa(Size s, Object res) {
    if (s == null || res == null) return s;
    try {
      Class<?> k = res.getClass();
      int w = (Integer) k.getMethod("m").invoke(res);
      int h = (Integer) k.getMethod("d").invoke(res);
      int fps = (Integer) k.getMethod("g").invoke(res);
      int[] r = HfrCalc.previa(w, h, fps, s.getWidth(), s.getHeight());
      if (r[0] != s.getWidth() || r[1] != s.getHeight()) {
        Log.i("CloneFix", "hfr: previa " + s + " -> " + r[0] + "x" + r[1] + " (" + res + ")");
        return new Size(r[0], r[1]);
      }
    } catch (Throwable t) { Log.w("CloneFix", "hfr: " + t); }
    return s;
  }
}