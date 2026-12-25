package br.clone;

/** Balanco de branco manual pelas matrizes de calibracao do sensor (modelo DNG). Sem Android: testado no PC. */
public final class WbCalc {
  private WbCalc() {}

  /** XYZ (D50, adaptacao de Bradford) para sRGB linear. */
  private static final double[] XYZ_D50_SRGB = {3.1338561, -1.6168667, -0.4906146, -0.9787684, 1.9161415, 0.0334540,
      0.0719453, -0.2289914, 1.4052427};

  /** Temperatura dos iluminantes de referencia do sensor (codigos do EXIF/DNG). */
  public static double iluminanteK(int codigo) {
    switch (codigo) {
      case 17: return 2856;   // A (incandescente)
      case 18: return 4874;
      case 19: return 6774;
      case 20: return 5503;   // D55
      case 22: return 7504;   // D75
      case 23: return 5003;   // D50
      case 24: return 3200;
      default: return 6504;   // D65 (21) e o resto
    }
  }

  /** Cromaticidade (x, y) do corpo negro a k K (Kim et al., 1667 a 25000 K). */
  public static double[] planck(double k) {
    double t = Math.max(1667, Math.min(25000, k));
    double x = t <= 4000
        ? -0.2661239e9 / (t * t * t) - 0.2343589e6 / (t * t) + 0.8776956e3 / t + 0.179910
        : -3.0258469e9 / (t * t * t) + 2.1070379e6 / (t * t) + 0.2226347e3 / t + 0.240390;
    double x2 = x * x, x3 = x2 * x;
    double y = t <= 2222 ? -1.1063814 * x3 - 1.34811020 * x2 + 2.18555832 * x - 0.20219683
        : t <= 4000 ? -0.9549476 * x3 - 1.37418593 * x2 + 2.09137015 * x - 0.16748867
        : 3.0817580 * x3 - 5.87338670 * x2 + 3.75112997 * x - 0.37001483;
    return new double[] {x, y};
  }

  /** Peso da matriz 1 na interpolacao por 1/K entre as duas luzes de referencia (como no DNG). */
  private static double peso(double k, double t1, double t2) {
    if (t1 == t2) return 1;
    return Math.max(0, Math.min(1, (1 / k - 1 / t2) / (1 / t1 - 1 / t2)));
  }

  private static double[] mistura(double k, double[] m1, double t1, double[] m2, double t2) {
    double w = peso(k, t1, t2);
    double[] r = new double[9];
    for (int i = 0; i < 9; i++) r[i] = w * m1[i] + (1 - w) * m2[i];
    return r;
  }

  private static double[] vezes(double[] m, double[] v) {
    return new double[] {m[0] * v[0] + m[1] * v[1] + m[2] * v[2], m[3] * v[0] + m[4] * v[1] + m[5] * v[2],
        m[6] * v[0] + m[7] * v[1] + m[8] * v[2]};
  }

  /** Ganhos {R, B} (verde = 1) que neutralizam uma luz de k K. cm = XYZ -> sensor (linhas); cal = calibracao. */
  public static double[] ganhos(double k, double[] cm1, double t1, double[] cm2, double t2, double[] cal) {
    double[] xy = planck(k);
    double[] n = vezes(cal, vezes(mistura(k, cm1, t1, cm2, t2), new double[] {xy[0] / xy[1], 1, (1 - xy[0] - xy[1]) / xy[1]}));
    return new double[] {n[1] / n[0], n[1] / n[2]};
  }

  /** Ganhos do automatico (medidos a ka K) levados para k K; em k = ka devolve os proprios. */
  public static float[] ajustar(float r, float b, double ka, double k, double[] cm1, double t1, double[] cm2, double t2, double[] cal) {
    double[] de = ganhos(ka, cm1, t1, cm2, t2, cal), para = ganhos(k, cm1, t1, cm2, t2, cal);
    return new float[] {(float) (r * para[0] / de[0]), (float) (b * para[1] / de[1])};
  }

  /** Matriz do sensor ja balanceado para sRGB linear, das matrizes "forward" (sensor -> XYZ D50). */
  public static double[] matriz(double k, double[] fm1, double t1, double[] fm2, double t2) {
    double[] f = mistura(k, fm1, t1, fm2, t2), r = new double[9];
    for (int i = 0; i < 3; i++)
      for (int j = 0; j < 3; j++)
        r[3 * i + j] = XYZ_D50_SRGB[3 * i] * f[j] + XYZ_D50_SRGB[3 * i + 1] * f[3 + j] + XYZ_D50_SRGB[3 * i + 2] * f[6 + j];
    return r;
  }
}
