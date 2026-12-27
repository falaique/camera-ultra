package br.clone;

/** Etiqueta 0xA405 (distancia focal em 35 mm) no EXIF do DNG. Chamado por Dng.write junto da focal fisica.
 *  O zoom e o do momento em que o mosaico chegou (captura, em Dng.save), nao o da hora de gravar.
 *  debug.clone.dngf35=0 desliga. */
public final class DngFocal {
  private DngFocal() {}

  private static final java.util.WeakHashMap<Object, Integer> ZOOM = new java.util.WeakHashMap<Object, Integer>();
  private static final ThreadLocal<Object> FOTO = new ThreadLocal<Object>();

  /** Chamado por Dng.save com o resultado da captura. */
  public static void captura(Object resultado) {
    try {
      int z = Fx.zoomAtual();
      synchronized (ZOOM) { ZOOM.put(resultado, z); }
    } catch (Throwable t) { Fx.log("dng f35 captura: " + t); }
  }

  /** Chamado por Dng.write (thread da gravacao) antes de grava: de qual foto se trata. */
  public static void deste(Object resultado) { FOTO.set(resultado); }

  private static int zoomDaFoto() {
    Integer z;
    synchronized (ZOOM) { z = ZOOM.get(FOTO.get()); }
    return z != null ? z : Fx.zoomAtual();
  }

  public static void grava(Object ifd, float fisica) {
    try {
      if (Fx.prop("debug.clone.dngf35", 1f) == 0f || !android.os.Build.MODEL.startsWith("SM-S938")) return;
      int mm = DngFocalCalc.em35(fisica, zoomDaFoto());
      if (mm == 0) return;
      java.lang.reflect.Method s = ifd.getClass().getDeclaredMethod("s", int.class, int[].class);
      s.setAccessible(true);
      s.invoke(ifd, Integer.valueOf(0xA405), new int[] { mm });
      Fx.log("dng f35=" + mm);
    } catch (Throwable t) { Fx.log("dng f35: " + t); }
  }
}
