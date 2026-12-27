package br.clone;

import android.content.SharedPreferences;

/**
 * Duracao da foto em movimento escolhida pela pessoa (antes e depois do clique), lida pelo br.clone.Motion (so smali).
 * Chaves clone_mp_antes e clone_mp_depois em milissegundos; debug.clone.mpdur=0 volta aos 1,5 s de cada lado.
 * A camera pode regravar os ajustes como texto, entao aceita numero ou texto.
 */
public final class Movimento {
  private Movimento() {}

  public static final int PADRAO = 1500, MINIMO = 500, MAXIMO = 3000;

  /** Valor guardado (Integer, Long ou texto) dentro da faixa; o que nao for numero vira o padrao. */
  public static int limita(Object v) {
    long ms = PADRAO;
    if (v instanceof Number) ms = ((Number) v).longValue();
    else if (v != null) try { ms = Long.parseLong(v.toString().trim()); } catch (NumberFormatException e) { ms = PADRAO; }
    return (int) Math.max(MINIMO, Math.min(MAXIMO, ms));
  }

  private static volatile long lido;                       // o anel pergunta a cada quadro: reler no maximo 1x por segundo
  private static volatile int msAntes = PADRAO, msDepois = PADRAO;
  private static int ms(String chave) {
    long agora = System.nanoTime();
    if (lido == 0 || agora - lido > 1000000000L) {
      int a = PADRAO, d = PADRAO;
      try {
        SharedPreferences p = Fx.prop("debug.clone.mpdur", 1f) == 0f ? null : Fx.prefs();
        if (p != null) { java.util.Map<String, ?> t = p.getAll(); a = limita(t.get("clone_mp_antes")); d = limita(t.get("clone_mp_depois")); }
      } catch (Throwable ignored) { }
      msAntes = a; msDepois = d; lido = agora;
    }
    return "clone_mp_antes".equals(chave) ? msAntes : msDepois;
  }

  // nanossegundos, para a escolha dos quadros
  public static long antes() { return ms("clone_mp_antes") * 1000000L; }
  public static long depois() { return ms("clone_mp_depois") * 1000000L; }
  /** O anel so apara quando passa disto: antes + depois + um intervalo entre quadros-chave (1 s) com folga. */
  public static long guardar() { return antes() + depois() + 1500000000L; }
  /** E so tira o primeiro grupo se o seguinte ja for mais velho que isto. */
  public static long corte() { return antes() + depois() + 200000000L; }
  // milissegundos, para as esperas
  public static long espera() { return ms("clone_mp_depois") + 1500L; }
  public static long esperaTotal() { return ms("clone_mp_depois") + 4500L; }
}
