package br.clone;

import java.util.concurrent.ConcurrentHashMap;

/** Guarda por meio segundo o valor das chaves debug.clone.*: varias sao lidas a cada quadro, por reflexao. */
public final class PropCache {
  public interface Leitor { String ler(String chave); }
  private static final long VALE_MS = 500;
  private static final ConcurrentHashMap<String, Object[]> LIDAS = new ConcurrentHashMap<String, Object[]>();

  private PropCache() {}

  public static String get(String chave, long agoraMs, Leitor leitor) {
    Object[] g = LIDAS.get(chave);
    if (g != null && agoraMs - (Long) g[1] < VALE_MS) return (String) g[0];
    String v = leitor.ler(chave);
    LIDAS.put(chave, new Object[] {v, agoraMs});
    return v;
  }
}
