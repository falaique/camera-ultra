package br.clone;

/** De onde sai a miniatura de cada lente no painel da Simultanea (regra pura, testavel no PC). */
public final class SimulCalc {
  private SimulCalc() {}

  /** Focal equivalente de cada lente traseira; 0 para a frontal. */
  public static int mm(String id) {
    return "2".equals(id) ? 13 : "5".equals(id) ? 23 : "6".equals(id) ? 69 : "7".equals(id) ? 115 : 0;
  }

  /**
   * Previa com tres lentes dentro de W x H: {largura e altura do par do app, esquerda, cima, e o 3o quadro: dx, dy,
   * largura, altura}. ladoALado = quadros 9:16 um ao lado do outro; senao 16:9 um em cima do outro. O par ocupa dois
   * terços e o 3o quadro vem logo depois (dx, dy a partir do canto do par). null sem area.
   */
  public static int[] trio(int W, int H, boolean ladoALado) {
    if (W <= 0 || H <= 0) return null;
    if (ladoALado) {
      int w = Math.min(W / 3, Math.round(H * 9 / 16f)), h = Math.round(w * 16 / 9f);
      return new int[] { 2 * w, h, (W - 3 * w) / 2, (H - h) / 2, 2 * w, 0, w, h };
    }
    int h = Math.min(H / 3, Math.round(W * 9 / 16f)), w = Math.round(h * 16 / 9f);
    return new int[] { w, 2 * h, (W - w) / 2, (H - 3 * h) / 2, 0, 2 * h, w, h };
  }

  /**
   * {metade, escala} para a lente id com o par a + b na tela: metade 0 e a imagem de a, 1 a de b; escala e quanto a
   * lente e mais fechada que a da imagem (maior que 1 recorta o centro; menor que 1 a lente ve mais do que ha na
   * imagem). Lente em uso: a propria imagem. Outra traseira: a traseira em uso mais fechada que ainda a contem.
   * null = nao ha de onde tirar (frontal fora de uso).
   */
  public static float[] fonte(String id, String a, String b) {
    if (id.equals(a)) return new float[] { 0, 1 };
    if (id.equals(b)) return new float[] { 1, 1 };
    int alvo = mm(id), ma = mm(a), mb = mm(b);
    if (alvo == 0) return null;
    boolean cabeA = ma > 0 && ma <= alvo, cabeB = mb > 0 && mb <= alvo;
    int metade;
    if (cabeA || cabeB) metade = cabeA && (!cabeB || ma >= mb) ? 0 : 1;
    else if (ma > 0 || mb > 0) metade = ma > 0 && (mb == 0 || ma <= mb) ? 0 : 1;     // so ha mais fechadas: a mais aberta
    else return null;
    return new float[] { metade, (float) alvo / (metade == 0 ? ma : mb) };
  }
}
