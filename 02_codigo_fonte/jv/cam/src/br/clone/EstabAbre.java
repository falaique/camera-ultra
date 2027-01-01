package br.clone;

/** Estabilizacao com que a camera abre: Suave, salvo se "Manter definicoes > Superestavel" estiver ligada. */
final class EstabAbre {
  /** @return {digital padrao, super estavel (1) ou trava de horizonte (2)} */
  static int[] abre(int std, int sup, boolean manter) {
    if (manter && sup != 0) return new int[] {0, sup};
    return new int[] {1, 0};
  }
}
