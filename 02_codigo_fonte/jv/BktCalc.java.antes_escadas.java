package br.clone;

/** Contas do bracketing DNG. Sem Android: testadas no PC. */
public final class BktCalc {
  private BktCalc() {}

  /** Passos em EV, do escuro para o claro: 3 quadros com passo 2 = -2, 0, +2. */
  public static float[] deslocamentos(int quadros, float passo) {
    float[] e = new float[quadros];
    for (int i = 0; i < quadros; i++) e[i] = (i - (quadros - 1) / 2f) * passo;
    return e;
  }

  /** tempo x ISO = alvo, mantendo o ISO base; fora da faixa de tempo do sensor, ajusta o ISO. Retorna {ns, iso}. */
  public static long[] dividir(double alvo, int isoBase, long tMin, long tMax, int isoMin, int isoMax) {
    long iso = prende(isoBase, isoMin, isoMax);
    long t = Math.round(alvo / iso);
    if (t > tMax || t < tMin) {
      t = prende(t, tMin, tMax);
      iso = prende(Math.round(alvo / t), isoMin, isoMax);
    }
    return new long[] {t, iso};
  }

  /** Exposicao base: tNs/iso 0 = automatico, que usa o tempo x ISO medidos na previa. Retorna {ns, iso}. */
  public static long[] base(long aeNs, int aeIso, long tNs, int iso, long tMin, long tMax, int isoMin, int isoMax) {
    double luz = (double) aeNs * aeIso;
    if (tNs > 0 && iso > 0) return new long[] {tNs, prende(iso, isoMin, isoMax)};
    if (tNs > 0) return new long[] {tNs, prende(Math.round(luz / tNs), isoMin, isoMax)};
    if (iso > 0) return new long[] {prende(Math.round(luz / iso), tMin, tMax), iso};
    return dividir(luz, aeIso, tMin, tMax, isoMin, isoMax);
  }

  /** Previa de uma exposicao manual: 1/15 s quando o ISO compensa, nunca mais de 1 s por quadro. */
  public static long[] previa(long tNs, int iso, int isoMin, int isoMax) {
    final long SUAVE = 66_666_666L, TETO = 1_000_000_000L;
    if (tNs <= SUAVE) return new long[] {tNs, iso};
    double luz = (double) tNs * iso;
    long isoP = Math.round(luz / SUAVE);
    if (isoP <= isoMax) return new long[] {SUAVE, Math.max(isoP, isoMin)};
    return new long[] {Math.min(TETO, Math.round(luz / isoMax)), isoMax};
  }

  /** "1/30", "1/2", "0,4s", "2s", "1,3s"; abaixo de 0,3 s sempre em fracao, como nas cameras. */
  public static String tempo(long ns) {
    if (ns < 1_000_000_000L) {
      long d = Math.round(1e9 / ns);
      if (ns < 300_000_000L || d > 1 && Math.abs(1e9 / d - ns) / ns < 0.03) return "1/" + d;
    }
    double s = ns / 1e9;
    long r = Math.round(s);
    if (Math.abs(s - r) < 0.05) return r + "s";
    return String.valueOf(Math.round(s * 10) / 10.0).replace('.', ',') + "s";
  }

  /** "-2", "0", "+1,5". */
  public static String ev(float e) {
    if (e == 0) return "0";
    String n = e == Math.rint(e) ? String.valueOf((int) e) : String.valueOf(e).replace('.', ',');
    return e > 0 ? "+" + n : n;
  }

  /** Orientacao EXIF (1, 6, 3 ou 8) do DNG; aparelho = graus no sentido horario a partir do retrato. */
  public static int exif(int sensor, int aparelho, boolean frontal) {
    int d = ((aparelho + 45) / 90 * 90) % 360;
    int g = (sensor + (frontal ? 360 - d : d)) % 360;
    return g == 90 ? 6 : g == 180 ? 3 : g == 270 ? 8 : 1;
  }

  private static long prende(long v, long min, long max) { return v < min ? min : v > max ? max : v; }
}
