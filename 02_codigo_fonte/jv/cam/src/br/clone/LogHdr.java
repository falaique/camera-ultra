package br.clone;

/** Botao unico da barra de video: SDR -> HDR -> LOG -> SDR, pulando o que o tamanho atual nao aceita. */
public final class LogHdr {
  private LogHdr() {}
  public static final int SDR = 0, HDR = 1, LOG = 2;

  public static int estado(boolean log, boolean hdr) { return log ? LOG : hdr ? HDR : SDR; }

  public static int proximo(int atual, boolean temHdr, boolean temLog) {
    for (int i = 1; i <= 3; i++) {
      int n = (atual + i) % 3;
      if (n == SDR || n == HDR && temHdr || n == LOG && temLog) return n;
    }
    return SDR;
  }
}
