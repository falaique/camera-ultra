package br.clone;

/**
 * Waveform de luma: para cada coluna da imagem (como a pessoa ve, com o aparelho em pe ou deitado), quantos pontos
 * caem em cada nivel de brilho. Saida: imagem de colunas x niveis, com o branco em cima. Sem nada de Android.
 */
public final class OndaCalc {
  private OndaCalc() {}

  public static final int COLUNAS = 80, NIVEIS = 64;
  public static final int CLARO = 0xFF5A4A, ESCURO = 0x4AB8FF, NEUTRO = 0xE8FFE8;   // estourado, fechado e o resto

  /** Luma 0..255 (BT.709) de um ponto ARGB. */
  public static int luma(int argb) {
    return (54 * (argb >> 16 & 255) + 183 * (argb >> 8 & 255) + 19 * (argb & 255)) >> 8;
  }

  /**
   * @param pontos quadro ARGB de largura x altura, como esta na tela em pe
   * @param giro   giro dos desenhos na tela (0, 90, 180 ou 270, sentido horario)
   * @param saida  vetor de COLUNAS x NIVEIS, preenchido com as cores (0 = vazio)
   * @return false se a entrada nao serve
   */
  public static boolean imagem(int[] pontos, int largura, int altura, int giro, int[] saida, int[] conta) {
    if (pontos == null || largura <= 0 || altura <= 0 || pontos.length < largura * altura
        || saida == null || saida.length < COLUNAS * NIVEIS || conta == null || conta.length < COLUNAS * NIVEIS) return false;
    java.util.Arrays.fill(conta, 0, COLUNAS * NIVEIS, 0);
    int[] total = new int[COLUNAS];
    int g = ((giro % 360) + 360) % 360;
    for (int y = 0; y < altura; y++) {
      for (int x = 0; x < largura; x++) {
        int u, n;                                  // posicao na horizontal de quem olha, em n passos
        if (g == 90) { u = y; n = altura; }
        else if (g == 180) { u = largura - 1 - x; n = largura; }
        else if (g == 270) { u = altura - 1 - y; n = altura; }
        else { u = x; n = largura; }
        int c = u * COLUNAS / n;
        int linha = NIVEIS - 1 - luma(pontos[y * largura + x]) * NIVEIS / 256;
        conta[linha * COLUNAS + c]++;
        total[c]++;
      }
    }
    for (int linha = 0; linha < NIVEIS; linha++) {
      int cor = linha <= 0 ? CLARO : linha >= NIVEIS - 1 ? ESCURO : NEUTRO;
      for (int c = 0; c < COLUNAS; c++) {
        int k = linha * COLUNAS + c;
        saida[k] = conta[k] == 0 ? 0 : opacidade(conta[k], total[c]) << 24 | cor;
      }
    }
    return true;
  }

  /** Um ponto so ja aparece; um oitavo da coluna no mesmo nivel fica cheio. */
  static int opacidade(int n, int total) {
    if (n <= 0 || total <= 0) return 0;
    double f = Math.min(1.0, n * 8.0 / total);
    return 70 + (int) Math.round(185 * Math.sqrt(f));
  }
}
