package br.clone;

import java.util.Locale;

/** Tempo restante de gravacao: taxa tipica de cada formato, trocada pela medida na ultima gravacao daquele formato. */
public final class TempoCalc {
  private TempoCalc() {}

  /** Mbps para antes de haver medida (no S25 Ultra o 4K 30 HDR mediu 94; na duvida, prometer menos tempo). */
  public static int taxa(int largura, int fps) {
    int base = largura >= 7000 ? 100 : largura >= 3800 ? 94 : largura >= 1900 ? 30 : 15;
    return fps > 90 ? base * 5 / 2 : fps > 45 ? base * 3 / 2 : base;
  }

  /** Bytes por segundo: o medido, se houver e for plausivel, senao o tipico. */
  public static long porSegundo(int largura, int fps, long medido) {
    long tipico = taxa(largura, fps) * 1000000L / 8;
    return medido > tipico / 4 && medido < tipico * 4 ? medido : tipico;
  }

  /** "1 h 23 min", "42 min" ou "50 s", deixando 500 MB livres (a camera para antes de encher). */
  public static String resta(long livres, long porSegundo) {
    long s = porSegundo <= 0 ? 0 : Math.max(0, livres - 500L * 1024 * 1024) / porSegundo;
    if (s >= 3600) return String.format(Locale.US, "%d h %02d min", s / 3600, s % 3600 / 60);
    return s >= 60 ? (s / 60) + " min" : s + " s";
  }
}
