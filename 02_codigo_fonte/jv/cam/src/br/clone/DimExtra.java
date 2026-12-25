package br.clone;

/** Regras de esmaecimento que faltam no app da Samsung: o que mais tem de desligar quando uma opcao liga. */
public final class DimExtra {
  private DimExtra() {}

  /** Nomes (l9/f0) que a opcao dimmer tambem desliga quando vale valor. O enquadramento automatico ja desliga o
   *  HDR10+, mas nao o video HDR (HLG): com os 10 bits a camera recusa a sessao do clone ("Erro na camera"). */
  public static String[] alvos(String dimmer, int valor) {
    if (valor == 1 && "VIDEO_AUTO_FRAMING".equals(dimmer)) return new String[] { "HLG_INDICATOR" };
    return new String[0];
  }
}