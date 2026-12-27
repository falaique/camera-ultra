package br.clone;

/** Contas do controle de zoom em arco e da rampa do toque, sem Android: testaveis no PC (testes/ZoomCalcTest.java). */
final class ZoomCalc {
  private ZoomCalc() {}

  /** Quantas vezes o arraste vale mais: uma passada de 3/4 da tela percorre o trilho inteiro; entre 1 e 5.
   *  forcado > 0 fixa o valor (debug.clone.rodaganho; 1 = como era antes). */
  static float ganho(int trilho, int tela, float forcado) {
    if (forcado > 0f) return Math.min(10f, forcado);
    if (trilho <= 0 || tela <= 0) return 1f;
    return Math.max(1f, Math.min(5f, trilho / (0.75f * tela)));
  }

  /** Arraste do dedo -> deslocamento do trilho. */
  static int arraste(int dedo, float ganho) { return ganho == 1f ? dedo : Math.round(dedo * ganho); }

  /** A folga do ima e medida no trilho; o app a aplica na origem do arraste, que e medida no dedo. */
  static int folga(int noTrilho, float ganho) { return ganho <= 1f ? noTrilho : Math.round(noTrilho / ganho); }

  /** Zoom no ponto t (0 a 1) da rampa geometrica: a mesma velocidade aparente em toda a faixa. */
  static int rampa(float t, int de, int para) {
    if (t == 0f) return de;
    if (t == 1f) return para;
    if (de <= 0 || para <= 0) return Math.round(de + t * (para - de));
    return (int) Math.round(de * Math.exp(t * Math.log((double) para / de)));
  }

  /** Duracao em ms pela distancia do salto: 250 ms mais 200 por "vez e (2,7x)" de zoom, ate 700. */
  static int duracao(int de, int para) {
    if (de <= 0 || para <= 0) return 250;
    return (int) Math.min(700.0, 250 + 200 * Math.abs(Math.log((double) para / de)));
  }
}
