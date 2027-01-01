package br.clone;

public final class PreviaCalc {
  private PreviaCalc() {}

  /** Novo topo do preview em retrato: so 1:1 e 3:4 (altura ate 1,35 da largura), descendo no maximo 300 px. */
  public static int y(int y, int h, int w, int desce) {
    if (w <= 0 || y <= 0 || h < w * 99 / 100 || h > w * 135 / 100) return y;
    return y + Math.max(0, Math.min(desce, 300));
  }
}
