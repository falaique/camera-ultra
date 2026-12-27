package br.clone;

/** Distancia focal equivalente em 35 mm das lentes do S25 Ultra, com a mesma conta do rotulo "mm" da barra. */
public final class DngFocalCalc {
  private DngFocalCalc() {}

  /** Lente pela focal fisica (mm); 0 = desconhecida. */
  public static int daLente(float f) {
    if (f > 2.0f && f < 2.4f) return 13;
    if (f > 3.1f && f < 3.5f) return 25;   // frontal
    if (f > 6.0f && f < 6.6f) return 23;
    if (f > 7.6f && f < 8.2f) return 69;
    if (f > 18.2f && f < 19.0f) return 115;
    return 0;
  }

  /** O mosaico do RAW ja vem cortado pelo zoom (medido a 35 mm): conta o zoom, nunca abaixo da propria lente. */
  public static int em35(float fisica, int zoom) {
    int lente = daLente(fisica);
    if (lente == 0) return 0;
    if (zoom <= 600) return lente;
    int mm = (int) Math.round(zoom * (lente == 25 ? 25 : 23) / 1000.0);
    return mm > lente + 1 ? mm : lente;
  }
}
