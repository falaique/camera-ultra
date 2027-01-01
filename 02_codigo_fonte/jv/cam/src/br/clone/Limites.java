package br.clone;

/** Limites do Auto (ISO maximo e velocidade minima) escolhidos no Camera Assistant. */
public final class Limites {
  private Limites() {}

  // o indice e o que o Assistant grava: 0..4 (ISO) e 0..5 (velocidade) sao os da Samsung; os novos entram no fim
  private static final int[] ISO = {0, 50, 100, 200, 400, 800, 1600, 3200, 6400};
  private static final long[] TEMPO = {0, 1000000L /*1/1000*/, 2000000L /*1/500*/, 8333333L /*1/120*/,
      33333333L /*1/30*/, 16666667L /*1/60*/, 4000000L /*1/250*/, 66666667L /*1/15*/, 125000000L /*1/8*/,
      250000000L /*1/4*/};

  /** ISO maximo do indice (0 = sem limite). */
  public static int iso(int indice) { return indice >= 0 && indice < ISO.length ? ISO[indice] : 0; }

  /** Tempo maximo por quadro do indice, em ns (0 = sem limite). */
  public static long tempoNs(int indice) { return indice >= 0 && indice < TEMPO.length ? TEMPO[indice] : 0; }

  /** O Noturno (18) usa os proprios ISO e tempos. */
  public static boolean valeIso(int modo) { return modo != 18; }

  /** No Hyperlapse (16) o tempo longo faz parte do modo (trilhas de estrelas). */
  public static boolean valeTempo(int modo) { return modo != 18 && modo != 16; }

  public static long prender(long ns, long maximo) { return maximo > 0 && ns > maximo ? maximo : ns; }

  /** Teto da velocidade automatica quando so o ISO e manual, como a camera oficial no Pro (medido 25/12 com ISO 50):
   *  frontal 1/15, lente principal (sensor 5, ou zoom de 1x ate antes de 3x) 1/10, ultrawide e teles 1/30.
   *  sensorPreso = sensor ao qual o RAW prendeu a sessao (null = sessao normal, ai vale o zoom). */
  public static long tetoAuto(String cam, String sensorPreso, float zoom) {
    if ("1".equals(cam) || "3".equals(cam)) return 66666667L;
    boolean principal = sensorPreso != null ? "5".equals(sensorPreso) : !"2".equals(cam) && zoom >= 1f && zoom < 3f;
    return principal ? 100000000L : 33333333L;
  }

  /** Sensor que faz a foto, para o piso do ISO: frontal = a propria camera; com RAW o sensor preso; senao o sensor
   *  fisico que a camera informa no quadro (no escuro uma tele pode usar o sensor principal); sem informacao, a camera. */
  public static String sensorDaFoto(String cam, String sensorPreso, String sensorAtivo) {
    if ("1".equals(cam) || "3".equals(cam)) return cam;
    if (sensorPreso != null) return sensorPreso;
    return sensorAtivo != null ? sensorAtivo : cam;
  }

  /** ISO manual que a camera vai aplicar de fato (0 continua automatico). Abaixo do piso do sensor ela aplica o
   *  piso, entao a conta do tempo automatico tambem tem de usar o piso. */
  public static int isoEfetivo(int pedido, int piso, int teto) {
    return pedido <= 0 ? 0 : Math.max(piso, Math.min(teto, pedido));
  }

  /** Equivalente 35 mm do EXIF (focal real em mm x 100, valor informado pela camera). */
  public static int equivalente35(int mm100, int informado) {
    // Frontal (3,3 mm = 25 mm): com zoom a camera calcula sobre os 23 mm da principal (1,4x sai 32, o certo e 35). Em 1x informa 25;
    // o mesmo 25 aparece tambem entre 1,09x e 1,13x, sem como distinguir.
    if (mm100 >= 300 && mm100 <= 360) return informado < 23 || informado == 25 ? informado : (2 * informado + 1) * 25 / 46;
    if (mm100 >= 500 && mm100 < 700 && informado == 34) return 35;   // 1,5x na principal: 23 x 1,5 = 34,5
    int certo = mm100 >= 700 && mm100 <= 900 ? 69 : mm100 >= 1700 && mm100 <= 2000 ? 115 : 0;
    return certo == 0 || informado >= certo - 9 ? informado : certo;   // tele com RAW: a camera informa 23
  }

  /** Tempo automatico para um ISO: o que mantem o brilho medido, entre 1/8000 e o teto. */
  public static long tempoAuto(double total, int iso, long teto) {
    return (long) Math.max(125000, Math.min((double) teto, total / iso));
  }

  /** A frontal ignora a chave de tempo maximo: la a velocidade minima vai por uma faixa de fps de 15, 30 ou 60
   *  (0 = nao mexer). O automatico da frontal ja para em 1/10, e 60 fps e o mais rapido que ela aceita. */
  public static int fpsFrontal(long ns) {
    if (ns <= 0 || ns >= 100000000L) return 0;
    if (ns >= 66000000L) return 15;
    if (ns >= 33000000L) return 30;
    return 60;
  }

  /** Faixa {minimo, maximo} a pedir, partindo da faixa do app. So no Foto o maximo sobe (ate 60); nos modos de
   *  video o ritmo da gravacao e do app, e so o minimo sobe. */
  public static int[] faixaFps(int fps, int baixo, int alto, boolean foto) {
    int min = Math.max(baixo, foto ? fps : Math.min(fps, alto));
    return new int[] { min, Math.max(alto, min) };
  }

  /** {tempo, iso} dentro dos limites com a mesma luz (ou menos, quando os dois batem); null = nao muda nada.
   *  nsAuto = o tempo mais longo que o automatico usa, para nao passar dele ao baixar o ISO. */
  public static long[] prenderExposicao(long ns, int iso, long maxNs, int maxIso, int isoMin, int isoMax, long nsAuto) {
    if (ns <= 0 || iso <= 0 || !((maxNs > 0 && ns > maxNs) || (maxIso > 0 && iso > maxIso))) return null;
    double total = (double) ns * iso;
    long n = ns;
    if (maxIso > 0 && iso > maxIso) n = Math.min((long) (total / maxIso), Math.max(ns, nsAuto));
    n = prender(n, maxNs);
    double i = total / n;
    if (maxIso > 0 && i > maxIso) i = maxIso;
    return new long[] { n, Math.max(isoMin, Math.min(isoMax, Math.round(i))) };
  }

  /** Ha limite: escreve. Sem limite: so zera o valor que este gancho pos no pedido (nao o que o app pos). */
  public static boolean deveEscrever(long limite, Long atual, boolean nosso) {
    return limite > 0 || (nosso && atual != null && atual != 0);
  }

  /** Acrescenta a lista de valores aceitos pela camera os indices novos (os da Samsung ja estao nela). */
  public static void maisIso(java.util.List<String> lista) {
    for (int i = 5; i < ISO.length; i++) lista.add(String.valueOf(i));
  }

  public static void maisVelocidades(java.util.List<String> lista) {
    for (int i = 6; i < TEMPO.length; i++) lista.add(String.valueOf(i));
  }

  /** Foco manual do Foto: posicao do seletor (4096 = mais perto, 0 = infinito) em dioptrias. A curva e quadratica
   *  para sobrar curso nas distancias longas: metade do seletor ja esta a um quarto do foco mais perto. */
  public static float focoDioptrias(int pos, float minimo) {
    float f = Math.max(0, Math.min(pos, 4096)) / 4096f;
    return Math.max(0f, minimo) * f * f;
  }

  /** Luz pedida depois de aplicar o EV: a medicao ja traz o EV que valia quando foi feita (em decimos). */
  public static double totalComEv(double total, int evPedido, int evMedido) {
    return total * Math.pow(2, (evPedido - evMedido) / 10.0);
  }

  /** ISO depois de cortar o tempo n para o teto do quadro: a luz que falta vai em ISO, menos no Video com ISO escolhido. */
  public static int isoCortado(int iso, long n, long teto, int isoMax, boolean video, boolean isoManual) {
    if (n <= teto || video && isoManual) return iso;
    return (int) Math.min(isoMax, (double) iso * n / teto);
  }
}
