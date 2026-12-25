package br.clone;

/** Teto do tempo de cada quadro da previa com tempo/ISO manual no Foto. */
public final class PreviaTeto {
  private PreviaTeto() {}

  /** O app da Samsung faz a foto com um quadro da previa (sensor em HDR), entao a previa tem de expor o tempo pedido:
   *  ate 1 s, o limite do Ique para a previa. So na traseira com RAW o pedido da foto e respeitado, e ai a previa fica
   *  fluida. forcado vem de debug.clone.previamax (teste); 0 ou negativo nao forca nada. */
  public static long ns(boolean raw, boolean frontal, float forcado) {
    float ms = forcado > 0 ? forcado : rawHonra(raw, frontal) ? 66f : 1000f;
    return (long) (ms * 1000000f);
  }

  /** O tempo do pedido da foto vale? So na traseira com RAW. */
  public static boolean rawHonra(boolean raw, boolean frontal) { return raw && !frontal; }

  /** Espera a mais (ms) nos pedidos bloqueantes do motor quando cada quadro da previa leva quadroNs: o motor espera
   *  varios quadros ate um ajuste novo chegar ao sensor. Com a previa fluida nao muda nada. */
  public static long folgaMs(long quadroNs) { return quadroNs >= 100_000_000L ? quadroNs / 1_000_000L * 12 : 0; }

  /** Sem RAW a foto funde 5 quadros que a camera ja guardou: logo apos uma troca de tempo/ISO, alguns ainda sao do
   *  ajuste antigo. Quanto falta esperar (ms) para passarem 8 quadros de quadroNs desde a troca. */
  /** Quando o tempo/ISO manual da previa mudou pela ultima vez (voltar ao automatico tambem conta). */
  public static final class Troca {
    private long ns = -1, em;
    private int iso;
    public synchronized void manual(long ns, int iso, long agoraMs) {
      if (ns != this.ns || iso != this.iso) { this.ns = ns; this.iso = iso; em = agoraMs; }
    }
    public synchronized void automatico() { ns = -1; }
    public synchronized long desde(long agoraMs) { return agoraMs - em; }
  }

  public static long esperaZslMs(long quadroNs, long desdeATrocaMs) {
    return quadroNs >= 100_000_000L ? Math.max(0, quadroNs / 1_000_000L * 8 - desdeATrocaMs) : 0;
  }
}
