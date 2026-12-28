package br.clone;

/** Contas do controle de zoom em arco e da rampa do toque, sem Android: testaveis no PC (testes/ZoomCalcTest.java). */
final class ZoomCalc {
  private ZoomCalc() {}

  /** Quantas vezes o arraste vale mais: a medida do trilho cabe em 53% da tela; entre 1 e 5. Medido no aparelho: o
   *  zoom vai um quarto alem dessa medida, entao uma passada de uns 2/3 da tela vai de 0,6x a 100x.
   *  forcado > 0 fixa o valor (debug.clone.rodaganho; 1 = como era antes). */
  static float ganho(int trilho, int tela, float forcado) {
    if (forcado > 0f) return Math.min(10f, forcado);
    if (trilho <= 0 || tela <= 0) return 1f;
    return Math.max(1f, Math.min(5f, trilho / (0.53f * tela)));
  }

  /** Arraste do dedo -> deslocamento do trilho. */
  static int arraste(int dedo, float ganho) { return ganho == 1f ? dedo : Math.round(dedo * ganho); }

  /** A folga do ima e medida no trilho; o app a aplica na origem do arraste, que e medida no dedo. */
  static int folga(int noTrilho, float ganho) { return ganho <= 1f ? noTrilho : Math.round(noTrilho / ganho); }

  /** Ima das marcas principais (segura o zoom em 1x, 2x, 3x...), em % do original: 0 = sem ima, o padrao. Com
   *  ele o zoom parava 166 ms em cada marca num arraste lento (os engasgos). */
  static int ima(int folga, float pct) { return pct <= 0f ? 0 : Math.round(folga * pct / 100f); }

  /** Proximo valor do arraste: no maximo 'fator' vezes para cima ou para baixo (fator ate 1 = sem limite). */
  static int passo(int de, int alvo, float fator) {
    if (de <= 0 || fator <= 1f) return alvo;
    if (alvo > de * fator) return Math.max(de + 1, Math.round(de * fator));
    if (alvo < de / fator) return Math.min(de - 1, Math.round(de / fator));
    return alvo;
  }

  /** Que lente atende o zoom na traseira: 0 ultra, 1 principal, 2 a de 3x, 3 a de 5x. */
  static int lente(int z) { return z < 1000 ? 0 : z < 3000 ? 1 : z < 5000 ? 2 : 3; }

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

  /** Interpolacao entre duas marcas grossas da roda de zoom: geometrica (sem degrau de velocidade ao cruzar cada traco)
   *  quando geo=true, ou linear original quando geo=false. Crava exatamente z0 em pos=0 e z1 em pos=span. */
  static int trilho(int pos, int span, int z0, int z1, boolean geo) {
    if (span <= 0 || pos <= 0) return z0;
    if (pos >= span) return z1;
    if (geo && z0 > 0 && z1 > 0) return rampa((float) pos / (float) span, z0, z1);
    return z0 + (int) ((long) pos * (z1 - z0) / span);
  }
}
