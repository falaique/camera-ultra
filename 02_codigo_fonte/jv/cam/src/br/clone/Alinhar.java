package br.clone;

/** Alinhamento entre a ultima imagem de uma lente e a primeira da outra, em cinza (sem Android: testes/AlinharTest.java).
 *  Modelo: b(x) = a((x - centro - desloc) / escala + centro). */
final class Alinhar {
  private Alinhar() {}

  /** {correlacao, escala, u, v}: u e v sao o deslocamento em fracao da largura e da altura. Procura a escala a 15% de
   *  escala0 e o deslocamento a 9% da imagem, primeiro grosso e depois fino. */
  static float[] melhor(int[] a, int[] b, int w, int h, float escala0) {
    float[] m = {-2f, escala0, 0f, 0f};
    int mx = Math.max(2, Math.round(w * 0.09f)), my = Math.max(2, Math.round(h * 0.09f));
    for (int i = -5; i <= 5; i++) {
      float s = escala0 * (1f + 0.03f * i);
      for (int dx = -mx; dx <= mx; dx += 2) for (int dy = -my; dy <= my; dy += 2) provar(a, b, w, h, s, dx, dy, m);
    }
    float s0 = m[1], x0 = m[2], y0 = m[3];
    for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) for (int k = -3; k <= 3; k++)
      provar(a, b, w, h, s0 * (1f + 0.005f * i), x0 + 0.5f * j, y0 + 0.5f * k, m);
    m[2] /= w; m[3] /= h;
    return m;
  }

  private static void provar(int[] a, int[] b, int w, int h, float s, float dx, float dy, float[] m) {
    float v = correlacao(a, b, w, h, s, dx, dy);
    if (v > m[0]) { m[0] = v; m[1] = s; m[2] = dx; m[3] = dy; }
  }

  /** Correlacao normalizada no miolo (70%), imune a diferenca de brilho e contraste entre as lentes. */
  static float correlacao(int[] a, int[] b, int w, int h, float s, float dx, float dy) {
    float cx = (w - 1) / 2f, cy = (h - 1) / 2f, sa = 0, sb = 0, saa = 0, sbb = 0, sab = 0;
    int n = 0;
    for (int y = h * 3 / 20; y < h * 17 / 20; y += 2) {
      float ya = cy + (y - cy - dy) / s;
      int y0 = (int) ya;
      if (ya < 0 || y0 >= h - 1) continue;
      float fy = ya - y0;
      for (int x = w * 3 / 20; x < w * 17 / 20; x += 2) {
        float xa = cx + (x - cx - dx) / s;
        int x0 = (int) xa;
        if (xa < 0 || x0 >= w - 1) continue;
        float fx = xa - x0;
        int k = y0 * w + x0;
        float va = (a[k] * (1 - fx) + a[k + 1] * fx) * (1 - fy) + (a[k + w] * (1 - fx) + a[k + w + 1] * fx) * fy;
        float vb = b[y * w + x];
        sa += va; sb += vb; saa += va * va; sbb += vb * vb; sab += va * vb; n++;
      }
    }
    if (n < 50) return -1f;
    float c = sab - sa * sb / n, d = (saa - sa * sa / n) * (sbb - sb * sb / n);
    return d > 0 ? (float) (c / Math.sqrt(d)) : 0f;
  }
}
