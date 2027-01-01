package br.clone;

/** Contas do controle de zoom em arco e da rampa do toque, sem Android: testaveis no PC (testes/ZoomCalcTest.java). */
final class ZoomCalc {
  private ZoomCalc() {}

  /** Quantas vezes o arraste vale mais: a medida do trilho cabe em 27% da tela; entre 1 e 9. Assim uma passada
   *  curta de dedo (~1/4 da tela) percorre de 0,6x a 100x. forcado > 0 fixa o valor (debug.clone.rodaganho). */
  static float ganho(int trilho, int tela, float forcado) {
    if (forcado > 0f) return Math.min(10f, forcado);
    if (trilho <= 0 || tela <= 0) return 1f;
    return Math.max(1f, Math.min(9f, trilho / (0.27f * tela)));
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

  /** Duracao em ms pela distancia do salto: 180 ms mais 90 por "vez e (2,7x)" de zoom, ate 380. */
  static int duracao(int de, int para) {
    if (de <= 0 || para <= 0) return 180;
    return (int) Math.min(380.0, 180 + 90 * Math.abs(Math.log((double) para / de)));
  }

  /** Roda de zoom, entre duas marcas grossas: z0..z1 (zoom x1000) ocupam os pixels p0..p1 do trilho. Com geo=true cada
   *  pixel multiplica o zoom pela mesma razao (antes: passos iguais de zoom, com degrau de velocidade em cada marca). */
  static int posicao(int z, int z0, int z1, int p0, int p1, boolean geo) {
    if (z1 == z0 || z <= z0) return p0;
    if (z >= z1) return p1;
    double t = geo && z0 > 0 && z1 > 0 ? Math.log((double) z / z0) / Math.log((double) z1 / z0) : (double) (z - z0) / (z1 - z0);
    return p0 + (int) Math.round(t * (p1 - p0));
  }

  /** Inversa de posicao(): o zoom no pixel p. */
  static int zoomNa(int p, int p0, int p1, int z0, int z1, boolean geo) {
    if (p1 == p0 || p <= p0) return z0;
    if (p >= p1) return z1;
    float t = (float) (p - p0) / (float) (p1 - p0);
    return geo && z0 > 0 && z1 > 0 ? rampa(t, z0, z1) : z0 + (int) Math.round((double) t * (z1 - z0));
  }
}