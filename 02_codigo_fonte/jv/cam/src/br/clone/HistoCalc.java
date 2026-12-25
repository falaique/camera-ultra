package br.clone;

/** A conta que o Pro faz no histograma antes de desenhar (xd/p): entram os 256 niveis de luma da previa. */
public final class HistoCalc {
  private HistoCalc() {}

  /** Rotacao do quadro na tela para o angulo do sensor de orientacao: sentido contrario, de 90 em 90.
   *  -1 = desconhecido (celular deitado na mesa): fica como estava. */
  public static int giroDaTela(int sensor) {
    return sensor < 0 ? -1 : (360 - (sensor + 45) / 90 % 4 * 90) % 360;
  }


  /** Tapa os buracos do histograma no proprio vetor e devolve o pico. -1 = vetor que nao da para usar. */
  public static int suavizar(int[] y) {
    if (y == null || y.length < 256) return -1;
    for (int i = 2; i < 254; i++) y[i] = (int) Math.max((long) y[i], ((long) y[i - 1] + y[i + 1]) / 2);
    int max = 0;
    for (int v : y) if (v > max) max = v;
    return max;
  }

  /** Dobra os pontos do desenho: 512, ou 440 quando a previa vem em faixa limitada (16..235). */
  public static int[] expandir(int[] y, boolean faixaLimitada) {
    if (y == null || y.length < 256) return null;
    int de = faixaLimitada ? 16 : 0, n = faixaLimitada ? 220 : 256;
    int[] o = new int[2 * n];
    o[0] = y[de];
    o[1] = o[2] = y[de + 1];
    for (int i = 4; i <= 2 * n - 4; i += 2) {
      o[i] = y[de + i / 2];
      o[i - 1] = (int) (((long) o[i - 2] + o[i]) / 2);
    }
    o[2 * n - 3] = o[2 * n - 2] = y[de + n - 2];
    o[2 * n - 1] = y[de + n - 1];
    return o;
  }
}
