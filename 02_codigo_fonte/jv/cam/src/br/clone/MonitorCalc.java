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

  // pico de foco: cores na ordem da lista do app (Verde, Vermelho, Amarelo, Azul, Branco) e limiar de contraste (0..255)
  // pela intensidade salva (quanto maior a intensidade, mais marcas)
  private static final int[] PICO_COR = { 0xFF00FF00, 0xFFFF0000, 0xFFFFFF00, 0xFF0090FF, 0xFFFFFFFF };
  private static final int[] PICO_LIMIAR = { 64, 44, 28 };

  public static int picoCor(int i) { return PICO_COR[i >= 0 && i < PICO_COR.length ? i : 0]; }

  public static int picoLimiar(int i) { return PICO_LIMIAR[Math.max(0, Math.min(i, PICO_LIMIAR.length - 1))]; }

  /** Pinta em out as bordas nitidas de pix; o resto de out fica como estava. luma e rascunho do mesmo tamanho.
   *  Nitida = a passagem de claro para escuro cabe em 2 px: uma borda forte mas desfocada nao conta. */
  public static void pintarPico(int[] pix, int[] out, int[] luma, int largura, int limiar, int cor) {
    int altura = pix.length / largura;
    for (int i = 0; i < pix.length; i++) {
      int c = pix[i];
      luma[i] = ((c >> 16 & 255) * 77 + (c >> 8 & 255) * 150 + (c & 255) * 29) >> 8;
    }
    for (int y = 3; y < altura - 3; y++)
      for (int x = 3, i = y * largura + 3; x < largura - 3; x++, i++)
        if (nitido(luma, i, 1, limiar) || nitido(luma, i, largura, limiar)) out[i] = out[i + 1] = out[i + largura] = cor;
  }

  private static boolean nitido(int[] l, int i, int passo, int limiar) {
    int a = l[i - passo], b = l[i + passo], d = Math.abs(b - a);
    if (d * 10 < limiar * 7) return false;      // a maioria dos pixels para aqui
    int c = l[i - 3 * passo], e = l[i + 3 * passo];
    int faixa = Math.max(Math.max(a, b), Math.max(c, e)) - Math.min(Math.min(a, b), Math.min(c, e));
    return faixa >= limiar && d * 10 >= faixa * 7;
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
