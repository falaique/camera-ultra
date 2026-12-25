package br.clone;

/**
 * A sessao de alta velocidade (120 e 240 fps) exige previa e gravacao do mesmo tamanho (Fx.trim). No video 720p 240 a
 * previa vinha em 1920x1080 e a camera caia na sessao normal (~140 fps). Nesse caso a previa passa a 1280x720.
 */
public final class HfrCalc {
  private HfrCalc() {}

  /**
   * A partir de quantos fps a gravacao usa a sessao de alta velocidade (debug.clone.hsmin muda). Essa sessao so usa a
   * camera principal: na traseira o 0,6x, o 3x e o 5x viram a imagem da 1x. Por isso o 1080p 120 da traseira fica na
   * sessao normal, com as lentes de verdade (perde alguns quadros, como o 4K 120); a frontal, de uma lente so, usa desde 120.
   */
  public static int hsMinimo(boolean frontal) { return frontal ? HSMIN_PADRAO : 240; }

  /** Tamanhos em que so a camera principal trabalha (sessao de alta velocidade): os de 240 fps. */
  public static boolean soPrincipal(String resolucao) {
    return resolucao != null && resolucao.endsWith("_240FPS");
  }

  /** Zoom (x1000) nos tamanhos de soPrincipal: nunca abaixo de 1x e, ao entrar neles com 3x ou 5x, volta a 1x. */
  public static int zoomSoPrincipal(int zoom, boolean entrando) {
    return zoom < 1000 || (entrando && zoom > 2000) ? 1000 : zoom;
  }

  /**
   * Menor fps que aceita a sessao de alta velocidade. No 1080p 120 a sessao normal perde quadros. So vale com previa e
   * gravacao iguais: o 720p 120 (previa 1080p), o 1440p e o 4K continuam na sessao normal.
   */
  public static final int HSMIN_PADRAO = 120;

  public static boolean altaVelocidade(int fps, int hsmin, int previaW, int previaH, int gravW, int gravH, boolean misto) {
    if (fps < hsmin) return false;
    if ((previaW != 1920 && previaW != 1280) || (gravW != 1920 && gravW != 1280)) return false;
    return misto || (previaW == gravW && previaH == gravH);
  }

  /**
   * Tamanhos de video sem estabilizacao digital: os de 240 fps. O 720p 240 reaproveita a tabela do 720p 30, que a
   * libera; com ela ligada o 720p 240 gravava ~170 fps em cena clara (~231 desligada). O 1080p 240 ja nao a oferece.
   */
  public static boolean semEstabDigital(String resolucao) {
    return resolucao != null && resolucao.endsWith("_240FPS");
  }

  /**
   * Tamanhos em que a fileira de zoom deve trazer todas as lentes: os de 120 e 240 fps. A tabela da Samsung os marca sem
   * "seamless-zoom-support": a fileira ficava em 1/1,5/2, embora a camera aceite de 0,6x a 10x, e o app fechava ao entrar
   * neles em 0,6x.
   */
  public static boolean zoomTodasLentes(String id) {
    return id != null && (id.endsWith("_120FPS") || id.endsWith("_240FPS"));
  }

  public static int[] previa(int resW, int resH, int fps, int w, int h) {
    if (resW == 1280 && resH == 720 && fps >= 240 && w == 1920 && h == 1080) return new int[] { 1280, 720 };
    return new int[] { w, h };
  }
}