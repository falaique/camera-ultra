package br.clone;

/** Contas do bracketing DNG. Sem Android: testadas no PC. */
public final class BktCalc {
  private BktCalc() {}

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

  private static final long BORRAO = 66_666_667L;       // 1/15 s: ate aqui o automatico fica no ISO minimo
  private static final long LONGO = 2_000_000_000L;      // tempo mais longo do automatico

  private static float passoAuto(int quadros) { return quadros >= 7 ? 2.5f : 3f; }

  /**
   * Passos em EV em relacao a medicao, do escuro para o claro, sempre dentro de [baixo, alto] e sem repetir.
   * Passo 0 = escada automatica (3 EV; 7 quadros 2,5 EV), que comeca 6 EV abaixo para guardar as altas luzes.
   * Se os quadros nao couberem, o alcance e redistribuido entre eles.
   */
  public static float[] escada(int quadros, float passo, double baixo, double alto) {
    double s = passo > 0 ? passo : passoAuto(quadros);
    if ((quadros - 1) * s > alto - baixo) s = (alto - baixo) / (quadros - 1);
    double inicio = passo > 0 ? -(quadros - 1) * s / 2 : -6;
    inicio = Math.min(Math.max(inicio, baixo), alto - (quadros - 1) * s);
    float[] e = new float[quadros];
    for (int i = 0; i < quadros; i++) e[i] = Math.round((inicio + i * s) * 10) / 10f;
    return e;
  }

  /** {ns, iso} de um quadro automatico: ISO minimo ate 1/15 s, depois um degrau; so sobe mais para nao passar de 2 s. */
  public static long[] automatico(double luz, long tMin, long tMax, int isoMin, int isoMax) {
    long iso = isoMin;
    if (luz / iso > BORRAO) iso = Math.min(isoMin * 2L, isoMax);
    while (luz / iso > LONGO && iso < isoMax) iso = Math.min(iso * 2, isoMax);
    return new long[] {prende(Math.round(luz / iso), tMin, tMax), iso};
  }

  /**
   * Quadros do bracketing, do mais escuro para o mais claro: {ns, iso, EV x 10 em relacao a medicao}.
   * base = {ns, iso} ja com o que o usuario escolheu (ver base()).
   */
  public static long[][] plano(long[] base, int quadros, float passo, boolean tempoAuto, boolean isoAuto,
      long tMin, long tMax, int isoMin, int isoMax) {
    double luz = (double) base[0] * base[1];
    boolean auto = tempoAuto && isoAuto;
    long longo = auto ? Math.min(LONGO, tMax) : tMax;
    long menorIso = isoAuto ? isoMin : base[1], maiorIso = isoAuto ? isoMax : base[1];
    float p = passo == 0 && !tempoAuto && !isoAuto ? passoAuto(quadros) : passo;   // os dois manuais: centrado
    float[] ev = escada(quadros, p, log2(tMin * (double) menorIso / luz), log2(longo * (double) maiorIso / luz));
    long[][] r = new long[quadros][];
    for (int i = 0; i < quadros; i++) {
      double alvo = luz * Math.pow(2, ev[i]);
      long[] q = auto ? automatico(alvo, tMin, tMax, isoMin, isoMax)
          : dividir(alvo, (int) base[1], tMin, tMax, isoMin, isoMax);
      r[i] = new long[] {q[0], q[1], Math.round(ev[i] * 10)};
    }
    return r;
  }

  private static double log2(double v) { return Math.log(v) / Math.log(2); }

  private static long prende(long v, long min, long max) { return v < min ? min : v > max ? max : v; }
}
