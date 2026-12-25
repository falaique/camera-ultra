package br.clone;

/** Orientacao do aparelho (retrato/paisagem) para a Gravacao Simultanea, a partir da gravidade.
 *  Comparar x com y a cada leitura trocava com qualquer tremor perto da diagonal ou com o aparelho quase deitado, e
 *  cada troca acendia o desfoque. Regras: quase deitado mantem; so troca quando passa bem da diagonal (60 graus) e
 *  continua assim por um instante. */
public final class Giro {
  private static final float PLANO_MIN = 5f;     // m/s2 no plano da tela; abaixo disso o aparelho esta quase deitado
  private static final long PERMANECE = 300;     // ms que a nova posicao precisa durar

  private Boolean retrato;   // null = ainda nao sei
  private long desde = -1;   // instante em que a outra posicao comecou (-1 = sem troca pendente)

  public Boolean retrato() { return retrato; }
  /** Orientacao usada no layout da previa. Se a propria tela gira com o aparelho (pedido por sensor: 4 ou 10), o
   *  layout segue a tela e muda uma vez so, junto com ela. So com a tela travada o sensor de gravidade decide. */
  public static boolean previaEmPe(boolean telaEmPe, int pedidoDaTela, Boolean sensorEmPe) {
    if (pedidoDaTela == 4 || pedidoDaTela == 10 || sensorEmPe == null) return telaEmPe;
    return sensorEmPe;
  }

  /** Nova leitura (m/s2, eixos do aparelho) no instante t (ms). Devolve true quando a orientacao muda. */
  public boolean ler(float x, float y, float z, long t) {
    if (Math.hypot(x, y) < PLANO_MIN) { desde = -1; return false; }
    double angulo = Math.toDegrees(Math.atan2(Math.abs(x), Math.abs(y)));   // 0 = em pe, 90 = de lado
    if (retrato == null) { retrato = angulo < 45; return false; }
    boolean outra = retrato ? angulo >= 60 : angulo <= 30;
    if (!outra) { desde = -1; return false; }
    if (desde < 0) desde = t;
    if (t - desde < PERMANECE) return false;
    retrato = !retrato;
    desde = -1;
    return true;
  }
}
