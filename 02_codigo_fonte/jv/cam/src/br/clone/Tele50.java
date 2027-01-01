package br.clone;

public final class Tele50 {
  private Tele50() {}

  public static final int NADA = 0, BAIXAR = 1, VOLTAR = 2;

  /** zoom em milesimos; grande = resolucao atual e 50/200 MP; baixou = fomos nos que passamos a 12M. */
  public static int acao(int zoom, boolean grande, boolean baixou, boolean frontal) {
    if (frontal) return NADA;   // na frontal o botao de resolucao e outro
    boolean tele = zoom >= 2900 && zoom < 5000;
    if (tele) return grande ? BAIXAR : NADA;
    return baixou ? VOLTAR : NADA;
  }
}
