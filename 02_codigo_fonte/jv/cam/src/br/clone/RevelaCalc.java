package br.clone;

/**
 * Contas puras da revelacao ao vivo no Noturno (aviso 67, fix238/fix240): sem Android, testavel no PC.
 * Desempacota pares MIPI RAW12, mapeia CFA (RGGB/GRBG/GBRG/BGGR), acumula media RGB com preto/branco reais e gama.
 */
final class RevelaCalc {
  // Codigos Android CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT
  static final int CFA_RGGB = 0;
  static final int CFA_GRBG = 1;
  static final int CFA_GBRG = 2;
  static final int CFA_BGGR = 3;

  private RevelaCalc() {}

  /** Desempacota 2 pixels MIPI RAW12 (3 bytes: b0=p0[11:4], b1=p1[11:4], b2=p1[3:0]|p0[3:0]). */
  static int p0Raw12(byte b0, byte b2) { return ((b0 & 0xFF) << 4) | (b2 & 0x0F); }
  static int p1Raw12(byte b1, byte b2) { return ((b1 & 0xFF) << 4) | ((b2 & 0xF0) >>> 4); }

  /** Subtrai nivel de preto sem ficar negativo. */
  static int semPreto(int raw, int preto) {
    int v = raw - preto;
    return v > 0 ? v : 0;
  }

  /** Mapeia um quadrado Bayer 2x2 (c00,c01,c10,c11 ja sem preto) para RGB conforme o arranjo CFA. */
  static void cfaParaRgb(int c00, int c01, int c10, int c11, int cfa, int[] out, int off) {
    switch (cfa) {
      case CFA_GRBG: // G R / B G
        out[off] = c01;
        out[off + 1] = (c00 + c11) >>> 1;
        out[off + 2] = c10;
        break;
      case CFA_GBRG: // G B / R G
        out[off] = c10;
        out[off + 1] = (c00 + c11) >>> 1;
        out[off + 2] = c01;
        break;
      case CFA_BGGR: // B G / G R
        out[off] = c11;
        out[off + 1] = (c01 + c10) >>> 1;
        out[off + 2] = c00;
        break;
      case CFA_RGGB:
      default:       // R G / G B
        out[off] = c00;
        out[off + 1] = (c01 + c10) >>> 1;
        out[off + 2] = c11;
        break;
    }
  }

  /** Acumula uma amostra RGB (3 ints por pixel, ja sem nivel de preto) no acumulador float. */
  static void acumular(float[] soma, int[] amostraRgb, int pixels) {
    int n = Math.min(pixels * 3, Math.min(soma.length, amostraRgb.length));
    for (int i = 0; i < n; i++) soma[i] += amostraRgb[i];
  }

  /** Converte media acumulada para ARGB 0xFFRRGGBB com faixa (branco - preto), ganho e gama sRGB suave. */
  static void paraArgb(float[] soma, int quadros, int[] argb, int pixels, float ganho, int faixa) {
    paraArgb(soma, quadros, argb, pixels, ganho, faixa, 1f, 1f, 1f);
  }

  /** Converte media acumulada com ganhos de balanco de branco por canal (gR, gG, gB), compressao de altas luzes
   *  (> 0,8, inspirado no Bulb do ProShot), curva opcional de tom (noiteTomLut 256 entradas) e gama sRGB suave. */
  static void paraArgb(float[] soma, int quadros, int[] argb, int pixels, float ganho, int faixa,
      float gR, float gG, float gB) {
    paraArgb(soma, quadros, argb, pixels, ganho, faixa, gR, gG, gB, null);
  }

  static void paraArgb(float[] soma, int quadros, int[] argb, int pixels, float ganho, int faixa,
      float gR, float gG, float gB, float[] tomLut) {
    if (quadros <= 0 || pixels <= 0) return;
    int n = Math.min(pixels, argb.length);
    float norm = faixa > 0 ? (float) faixa : 3839f;
    float esc = (ganho > 0f ? ganho : 1f) / (norm * quadros);
    double invGama = 1.0 / 2.2;
    for (int i = 0; i < n; i++) {
      int k = i * 3;
      if (k + 2 >= soma.length) break;
      int ri = para8(comprimirAltas(soma[k] * esc * gR), invGama, tomLut);
      int gi = para8(comprimirAltas(soma[k + 1] * esc * gG), invGama, tomLut);
      int bi = para8(comprimirAltas(soma[k + 2] * esc * gB), invGama, tomLut);
      argb[i] = 0xFF000000 | (ri << 16) | (gi << 8) | bi;
    }
  }

  /** Compressao suave acima de 0,8 (curva tipo soft-knee) para evitar estouro em lampadas. */
  static float comprimirAltas(float v) {
    if (v <= 0.8f) return v;
    float ex = v - 0.8f;
    return 0.8f + 0.2f * (ex / (ex + 0.2f));
  }

  /** Brilho e contraste da foto final do Noturno: pares {revelacao, foto} medidos na mesma cena (29/12). */
  private static final int[][] CURVA = {{0, 0}, {22, 0}, {27, 7}, {35, 13}, {45, 33}, {55, 59}, {65, 79}, {75, 94},
      {90, 110}, {120, 123}, {170, 181}, {220, 218}, {255, 255}};
  private static final int[] FINAL = new int[256];
  static {
    for (int k = 1; k < CURVA.length; k++) {
      int x0 = CURVA[k - 1][0], x1 = CURVA[k][0], y0 = CURVA[k - 1][1], y1 = CURVA[k][1];
      for (int x = x0; x <= x1; x++) FINAL[x] = y0 + Math.round((y1 - y0) * (x - x0) / (float) (x1 - x0));
    }
  }

  static void paraFinal(int[] argb, int n) {
    for (int i = 0; i < n; i++) {
      int c = argb[i];
      argb[i] = (c & 0xFF000000) | (FINAL[(c >> 16) & 255] << 16) | (FINAL[(c >> 8) & 255] << 8) | FINAL[c & 255];
    }
  }

  /** True se o quadro atual for ultracurto de altas luzes (ex.: idx=1 medRGB=2,3,1 vs base 84,141,64). */
  static boolean ehUltracurto(double medG, double baseMedG) {
    return baseMedG > 8.0 && medG < baseMedG * 0.25;
  }

  /** Calcula ganhos de mundo cinza a partir da media acumulada, limitados a [1..3]. */
  static void ganhosMundoCinza(float[] soma, int pixels, float[] out) {
    double sr = 0, sg = 0, sb = 0;
    int n = Math.min(pixels, soma.length / 3);
    for (int i = 0; i < n; i++) {
      int k = i * 3;
      sr += soma[k];
      sg += soma[k + 1];
      sb += soma[k + 2];
    }
    if (sr <= 0 || sg <= 0 || sb <= 0) {
      out[0] = 1f; out[1] = 1f; out[2] = 1f;
      return;
    }
    out[0] = lim((float) (sg / sr), 1f, 3f);
    out[1] = 1f;
    out[2] = lim((float) (sg / sb), 1f, 3f);
  }

  private static float lim(float v, float min, float max) {
    return v < min ? min : (v > max ? max : v);
  }

  private static int para8(float v, double invGama, float[] tomLut) {
    if (v <= 0f) return 0;
    float g = v >= 1f ? 1f : (float) Math.pow(v, invGama);
    if (tomLut != null && tomLut.length == 256) {
      int idx = Math.round(g * 255f);
      if (idx < 0) idx = 0;
      else if (idx > 255) idx = 255;
      g = tomLut[idx];
    }
    int c = Math.round(g * 255f);
    return c < 0 ? 0 : (c > 255 ? 255 : c);
  }
}
