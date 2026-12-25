package br.clone;

/** Contas do zebra / false color desenhados pelo app, sem Android (testadas em testes\MonitorCalcTest.java). */
public final class MonitorCalc {
  private MonitorCalc() {}

  /** Efeito a desenhar: so no Foto (0) e no Pro (3); 0 nada, 1 zebra, 2 false color. */
  public static int efeito(int modo, int salvo) {
    return (modo == 0 || modo == 3) && (salvo == 1 || salvo == 2) ? salvo : 0;
  }

  /** Nivel do zebra (IRE) para o indice salvo, sem sair da lista do app. */
  public static int nivel(String[] valores, int indice) {
    return Integer.parseInt(valores[Math.max(0, Math.min(indice, valores.length - 1))]);
  }

  /** Luma do pixel da previa, de 0 a 100 (pesos BT.601). */
  public static int ire(int argb) {
    return (299 * (argb >> 16 & 255) + 587 * (argb >> 8 & 255) + 114 * (argb & 255)) / 2550;
  }

  // faixas da legenda da Samsung (drawable falsecolor_index): a partir de quantos IRE vale cada cor.
  // Cores: as que, pintadas em sRGB, aparecem na tela (Display P3) como as que a camera oficial desenha na previa
  // (verde e amarelo ficam no limite do sRGB)
  private static final int[] DE = { 0, 8, 18, 34, 42, 50, 59, 81, 91 };
  private static final int[] COR = { 0xFFD712FF, 0xFF200776, 0xFF383838, 0xFF00F700, 0xFF808080, 0xFFEF9BCC,
      0xFFC0C0C0, 0xFFFAFF00, 0xFFC20000 };
  private static final int[] DO_IRE = new int[101];
  static {
    for (int i = 0, f = 0; i <= 100; i++) {
      if (f + 1 < DE.length && i >= DE[f + 1]) f++;
      DO_IRE[i] = COR[f];
    }
  }

  /** A previa inteira recolorida pela luma. */
  public static void pintarFalsa(int[] pix, int[] out) {
    for (int i = 0; i < pix.length; i++) out[i] = DO_IRE[ire(pix[i])];
  }

  /** Como na camera oficial: listras "\" brancas e pretas de 3 px onde a luma chega no nivel; o resto transparente. */
  public static void pintarZebra(int[] pix, int[] out, int largura, int limiar) {
    for (int i = 0, y = 0; i < pix.length; y++)
      for (int x = 0; x < largura && i < pix.length; x++, i++)
        out[i] = ire(pix[i]) < limiar ? 0 : Math.floorMod(x - y, 6) < 3 ? 0xFFFFFFFF : 0xFF000000;
  }
}
