package br.clone;

/** Etiqueta 0xA405 (distancia focal em 35 mm) no EXIF do DNG. Chamado por Dng.write junto da focal fisica.
 *  O zoom e o do momento em que o mosaico chegou (captura, em Dng.save), nao o da hora de gravar.
 *  debug.clone.dngf35=0 desliga. */
public final class DngFocal {
  private DngFocal() {}

  private static final java.util.WeakHashMap<Object, Integer> ZOOM = new java.util.WeakHashMap<Object, Integer>();
  private static final ThreadLocal<Object> FOTO = new ThreadLocal<Object>();
  private static final java.util.WeakHashMap<Object, Boolean> ESPELHADA = new java.util.WeakHashMap<Object, Boolean>();

  /** Chamado por Dng.write com a orientacao tirada do JPEG_ORIENTATION. */
  public static int orientacao(int exif, Object resultado) {
    Boolean e;
    synchronized (ZOOM) { e = ESPELHADA.get(resultado); }
    return DngFocalCalc.giroDng(exif, e != null && e);
  }

  /** Chamado por Dng.save com o resultado da captura. */
  public static void captura(Object resultado) {
    try {
      int z = DngFocalCalc.zoomNaPrincipal(Caps.cam, Fx.zoomAtual());
      Integer flip = ("1".equals(Caps.cam) || "3".equals(Caps.cam)) ? Fx.ajusteApp("SAVE_AS_FLIPPED") : null;
      synchronized (ZOOM) { ZOOM.put(resultado, z); ESPELHADA.put(resultado, flip != null && flip == 1); }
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

  /** Quad.pass (50M): zoom em que a lente desta foto aparece inteira (0,6 na ultrawide). debug.clone.recorte50=0 volta a
   *  tratar a ultrawide como a principal. */
  public static float baseDaFoto(Float fisica) {
    if (fisica == null) return 1;
    if ("2".equals(Caps.cam)) return 1;   // ultrawide aberta direto: o zoom ja e o dela
    if (DngFocalCalc.daLente(fisica) == 13 && Fx.prop("debug.clone.recorte50", 1f) == 0f) return 1;
    return DngFocalCalc.baseDaLente(fisica) / 1000f;
  }

  /** Recorte que o Quad usou em cada foto; so os DNG dele levam DefaultCrop (o modo RAW de 12 MP nao passa por aqui). */
  private static final java.util.Map<Object, Float> CORTES = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<Object, Float>());

  public static void corteDaFoto(Object dev, float corte) { CORTES.put(dev, corte); }

  /** Dng.write, depois das etiquetas de recorte padrao. O mosaico do caminho 50M vem com o sensor inteiro (8160x6120, ou
   *  4000x3000 na tele), e o recorte do zoom vai como DefaultCrop, que o revelador aplica e deixa desfazer. */
  public static void recorte(Object ifd, Object dev) {
    try {
      Float corte = CORTES.get(dev);
      if (corte == null || corte < 1.02f || Fx.prop("debug.clone.recorte50", 1f) == 0f) return;
      java.lang.reflect.Field fw = dev.getClass().getDeclaredField("w"), fh = dev.getClass().getDeclaredField("h");
      fw.setAccessible(true);
      fh.setAccessible(true);
      int[] j = DngFocalCalc.janela(fw.getInt(dev), fh.getInt(dev), corte);
      java.lang.reflect.Method l = ifd.getClass().getDeclaredMethod("l", int.class, long[].class);
      l.setAccessible(true);
      l.invoke(ifd, Integer.valueOf(0xC61F), new long[] { j[0], j[1] });
      l.invoke(ifd, Integer.valueOf(0xC620), new long[] { j[2], j[3] });
      Fx.log("dng recorte " + corte + "x");
    } catch (Throwable t) { Fx.log("dng recorte: " + t); }
  }
}
