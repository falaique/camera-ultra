package br.clone;

/** Geometria das guias do visor (regra pura): {esquerda, topo, direita, base} em pixels da previa de w x h. */
public final class GuiasCalc {
  private GuiasCalc() {}

  public static final int REELS = 1, STORIES = 2, FEED = 3, QUADRADO = 4, AUREA = 5, MIRA = 6, CINEMA = 7, SEGURA = 8;

  /** As imagens dentro da previa: uma so, ou duas na Simultanea (lado a lado se ela e mais larga que alta, senao
   *  empilhadas). Cada uma e {esquerda, topo, direita, base}. */
  public static float[][] imagens(boolean dupla, float w, float h) {
    if (!dupla) return new float[][] { { 0, 0, w, h } };
    return metades(w > h, w, h);
  }

  /** A previa dividida em duas imagens, lado a lado ou uma em cima da outra. */
  public static float[][] metades(boolean ladoALado, float w, float h) {
    return ladoALado ? new float[][] { { 0, 0, w / 2, h }, { w / 2, 0, w, h } } : new float[][] { { 0, 0, w, h / 2 }, { 0, h / 2, w, h } };
  }

  /** Gravacao dupla do Video: o valor 3 do ajuste poe lado a lado com a tela em pe; o 2, um em cima do outro. */
  public static boolean ladoALado(int valor, int rotacao) { return (valor == 3) ^ (rotacao % 2 != 0); }

  /** Para que lado esta o "em cima" da pessoa, em graus no sentido do relogio a partir do topo do aparelho: 0 em pe,
   *  90 quando o topo foi para a esquerda (o em cima fica na borda direita), 270 o contrario. gx e gy vem do sensor de
   *  gravidade; deitado de costas ou na diagonal fica o que estava. */
  public static int lado(float gx, float gy, int atual) {
    float ax = Math.abs(gx), ay = Math.abs(gy);
    if (Math.max(ax, ay) < 4f) return atual;
    if (ax > ay * 1.4f) return gx > 0 ? 90 : 270;
    if (ay > ax * 1.4f) return gy > 0 ? 0 : 180;
    return atual;
  }

  /** Quanto girar o desenho: o lado da pessoa menos o quanto a tela ja girou (Display.getRotation, 0 a 3). */
  public static int giro(int lado, int rotacao) {
    return lado < 0 ? 0 : (lado - rotacao * 90 + 360) % 360;
  }

  /** O maior retangulo na proporcao pl:pa (largura:altura), no centro. */
  public static float[] recorte(float w, float h, float pl, float pa) {
    float cw = Math.min(w, h * pl / pa), ch = Math.min(h, w * pa / pl);
    return new float[] { (w - cw) / 2, (h - ch) / 2, (w + cw) / 2, (h + ch) / 2 };
  }

  /** A parte que vai no arquivo para a rede; null nas guias que nao recortam. */
  public static float[] quadro(int guia, float w, float h) {
    return guia == REELS || guia == STORIES ? recorte(w, h, 9, 16) : guia == FEED ? recorte(w, h, 4, 5)
        : guia == QUADRADO ? recorte(w, h, 1, 1) : guia == CINEMA ? recorte(w, h, 239, 100) : null;
  }

  /** Area segura de transmissao: o retangulo central com essa fracao da largura e da altura (0,9 acao, 0,8 titulos). */
  public static float[] segura(float fracao, float w, float h) {
    float x = w * (1 - fracao) / 2, y = h * (1 - fracao) / 2;
    return new float[] { x, y, w - x, h - y };
  }

  /** Onde nada da rede cobre a imagem (botoes e legenda); null nas guias sem essa area. */
  public static float[] livre(int guia, float w, float h) {
    if (guia != REELS && guia != STORIES) return null;
    float[] q = quadro(guia, w, h);
    float l = q[2] - q[0], a = q[3] - q[1];
    float direita = guia == REELS ? 0.15f : 0.06f, base = guia == REELS ? 0.35f : 0.20f;
    return new float[] { q[0] + 0.06f * l, q[1] + 0.14f * a, q[2] - direita * l, q[3] - base * a };
  }
}
