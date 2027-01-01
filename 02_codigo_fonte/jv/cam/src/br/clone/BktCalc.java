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
  private static final long LONGO = 1_000_000_000L;      // tempo mais longo sem o usuario pedir mais
  /** Obturador automatico nunca passa disto (dono, 29/12: melhor ISO alto que foto tremida). */
  static final long TETO_AUTO = 300_000_000L;

  /**
   * Teto do quadro mais longo pelo movimento medido antes do disparo (RMS do giroscopio em rad/s e da aceleracao linear
   * em m/s2; focal em pixels). Parado (tripe): 1 s. Na mao: ate 2,5 pixels de borrao, contando ~2 pontos de folga do
   * estabilizador optico, entre 1/125 e 1/2 s. giro < 0 = sem sensor: 1/8 s.
   */
  public static long teto(double giro, double acel, double focalPx) {
    if (giro < 0 || focalPx <= 0) return 125_000_000L;
    if (giro < 0.004 && acel < 0.08) return TETO_AUTO;
    double s = 2.5 / (Math.max(giro, 1e-4) / 4 * focalPx);
    if (acel > 1.0) s /= 2;                      // chacoalhando ou andando: o estabilizador nao segura translacao
    return prende(Math.round(s * 1e9), 8_000_000L, TETO_AUTO);
  }

  /** Passo "Noite": nada de escada, todos os quadros na exposicao medida; a fusao soma e o ruido cai. */
  public static final float NOITE = -1f;

  private static float passoAuto(int quadros) { return quadros >= 7 ? 2.5f : 3f; }

  /**
   * Passos em EV em relacao a medicao, do escuro para o claro, sempre dentro de [baixo, alto] e sem repetir.
   * Passo 0 = escada automatica (3 EV; 7 quadros 2,5 EV), que comeca 6 EV abaixo para guardar as altas luzes.
   * Se os quadros nao couberem, o alcance e redistribuido entre eles.
   */
  public static float[] escada(int quadros, float passo, double baixo, double alto) {
    if (passo == NOITE) return new float[quadros];
    double s = passo > 0 ? passo : passoAuto(quadros);
    if ((quadros - 1) * s > alto - baixo) s = (alto - baixo) / (quadros - 1);
    double inicio = passo > 0 ? -(quadros - 1) * s / 2 : -6;
    inicio = Math.min(Math.max(inicio, baixo), alto - (quadros - 1) * s);
    float[] e = new float[quadros];
    for (int i = 0; i < quadros; i++) e[i] = Math.round((inicio + i * s) * 10) / 10f;
    return e;
  }

  /** {ns, iso} de um quadro automatico: ISO minimo ate 1/15 s, depois um degrau; so sobe mais para nao passar de 1 s. */
  public static long[] automatico(double luz, long tMin, long tMax, int isoMin, int isoMax) {
    return automatico(luz, tMin, tMax, isoMin, isoMax, LONGO);
  }

  /** O mesmo, com o teto do tempo dado (movimento): o ISO sobe no lugar do tempo. */
  public static long[] automatico(double luz, long tMin, long tMax, int isoMin, int isoMax, long teto) {
    long iso = isoMin;
    if (luz / iso > BORRAO) iso = Math.min(isoMin * 2L, isoMax);
    while (luz / iso > teto && iso < isoMax) iso = Math.min(iso * 2, isoMax);
    return new long[] {prende(Math.round(luz / iso), tMin, tMax), iso};
  }

  /**
   * Quadros do bracketing, do mais escuro para o mais claro: {ns, iso, EV x 10 em relacao a medicao}.
   * base = {ns, iso} ja com o que o usuario escolheu (ver base()).
   * teto = tempo mais longo pelo movimento (teto()); so vale com obturador e ISO no automatico. Sem o usuario escolher
   * mais de 1 s, nenhum quadro passa de 1 s.
   */
  public static long[][] plano(long[] base, int quadros, float passo, boolean tempoAuto, boolean isoAuto,
      long tMin, long tMax, int isoMin, int isoMax) {
    return plano(base, quadros, passo, tempoAuto, isoAuto, tMin, tMax, isoMin, isoMax, LONGO);
  }

  public static long[][] plano(long[] base, int quadros, float passo, boolean tempoAuto, boolean isoAuto,
      long tMin, long tMax, int isoMin, int isoMax, long teto) {
    return plano(base, quadros, passo, tempoAuto, isoAuto, tMin, tMax, isoMin, isoMax, teto, isoMax);
  }

  /**
   * isoAnalogico = maior ISO que o RAW de fato recebe (acima disso o ganho e digital e nao entra no DNG). O automatico
   * sobe o ISO ate ele; so o que faltar vira tempo alem do teto do movimento, e nunca mais que TETO_AUTO.
   */
  public static long[][] plano(long[] base, int quadros, float passo, boolean tempoAuto, boolean isoAuto,
      long tMin, long tMax, int isoMin, int isoMax, long teto, int isoAnalogico) {
    double luz = (double) base[0] * base[1];
    boolean auto = tempoAuto && isoAuto;
    long longo = tempoAuto ? Math.min(Math.min(teto, TETO_AUTO), tMax) : base[0] > LONGO ? tMax : Math.min(LONGO, tMax);
    int analogico = Math.max(isoMin, Math.min(isoAnalogico, isoMax));
    long duro = auto ? Math.min(TETO_AUTO, tMax) : longo;
    long menorIso = isoAuto ? isoMin : base[1], maiorIso = isoAuto ? analogico : base[1];
    float p = passo == 0 && !tempoAuto && !isoAuto ? passoAuto(quadros) : passo;   // os dois manuais: centrado
    float[] ev = escada(quadros, p, log2(tMin * (double) menorIso / luz), log2(duro * (double) maiorIso / luz));
    long[][] r = new long[quadros][];
    for (int i = 0; i < quadros; i++) {
      double alvo = luz * Math.pow(2, ev[i]);
      long[] q = auto ? automatico(alvo, tMin, duro, isoMin, analogico, longo)
          // ISO escolhido pelo usuario fica exato em todos os quadros
          : dividir(alvo, (int) base[1], tMin, longo, isoAuto ? isoMin : (int) base[1], isoAuto ? analogico : (int) base[1]);
      r[i] = new long[] {q[0], q[1], Math.round(ev[i] * 10)};
    }
    return r;
  }

  /** ZSL: indices do plano que ainda precisam de disparo; evAnel = EV dos guardados, tempoAnel = soma dos tempos (ns). */
  public static int[] semAnel(long[][] plano, double evAnel, long tempoAnel) {
    int[] r = new int[plano.length];
    int n = 0;
    for (int i = 0; i < plano.length; i++) if (Math.abs(plano[i][2] / 10.0 - evAnel) >= 1 || tempoAnel < plano[i][0]) r[n++] = i;   // menos tempo = mais ruido
    if (n == 0) r[n++] = plano.length - 1;
    return java.util.Arrays.copyOf(r, n);
  }

  /** ZSL: o RAW so recebe ISO ate o teto analogico; um quadro da previa acima dele e mais escuro do que o AE diz. */
  public static boolean anelVale(int iso, int isoAnalogico) { return iso <= isoAnalogico; }

  /** Juntar HDR efetivo. forca = debug.clone.juntahdr (-1 = sem); soltoLiberado = debug.clone.bktsolto.
   *  Vindo do Foto sempre junta; os quadros soltos sao do Pro. */
  public static boolean juntaHdr(boolean pro, boolean escolha, float forca, boolean noite, boolean soltoLiberado) {
    if (forca >= 0) return forca != 0;
    return noite || escolha || !pro && !soltoLiberado;
  }

  /** Sensor da lente escolhida no Pro, pelo nome do comando da camera (l9/x). */
  public static String lenteDoPro(String camera) {
    return "BACK_WIDE".equals(camera) ? "2" : "BACK_TELE".equals(camera) ? "6" : "BACK_SECOND_TELE".equals(camera) ? "7" : "5";
  }

  /** Lente pelo zoom da tela (sem RAW nao ha lente fisica escolhida). */
  public static String lenteDoZoom(int zoom) {
    return zoom > 0 && zoom < 1000 ? "2" : zoom >= 5000 ? "7" : zoom >= 3000 ? "6" : "5";
  }

  /** Recorte com que o AEB abre: o da camera se ela estiver num recorte; no zoom nativo fica o ultimo escolhido. */
  public static int corteInicial(String lente, int zoom, int salvo) {
    int daTela = focalDoZoom(lente, zoom);
    return daTela != 0 && daTela != focal(lente, 0) ? daTela : salvo;
  }

  /** Focais de cada lente; a primeira e a lente inteira, as outras sao recorte. */
  public static int[] focais(String lente) {
    if ("2".equals(lente)) return new int[] {13, 16, 18};
    if ("6".equals(lente)) return new int[] {69};
    if ("7".equals(lente)) return new int[] {115, 230};
    if ("frontal".equals(lente)) return new int[] {25, 30, 35};
    return new int[] {23, 28, 35, 46};
  }

  /** Focal (35 mm) do zoom da camera (milesimos, escala da principal; na frontal, a dela), pela lista nominal. 0 = desconhecido. */
  public static int focalDoZoom(String lente, int zoom) {
    if (zoom <= 0) return 0;
    int[] z = "2".equals(lente) ? new int[] {600, 740, 800} : "6".equals(lente) ? new int[] {3000} : "7".equals(lente) ? new int[] {5000, 10000}
        : "frontal".equals(lente) ? new int[] {1000, 1200, 1400} : new int[] {1000, 1220, 1500, 2000};
    int i = 0;
    for (int k = 1; k < z.length; k++) if (Math.abs(z[k] - zoom) < Math.abs(z[i] - zoom)) i = k;
    return focais(lente)[i];
  }

  /** A focal da lente mais perto do pedido (0 = a lente inteira). */
  public static int focal(String lente, int pedido) {
    int[] f = focais(lente);
    int melhor = f[0];
    for (int mm : f) if (pedido > 0 && Math.abs(mm - pedido) < Math.abs(melhor - pedido)) melhor = mm;
    return melhor;
  }

  public static double fator(String lente, int mm) { return focal(lente, mm) / (double) focais(lente)[0]; }

  private static double log2(double v) { return Math.log(v) / Math.log(2); }

  private static long prende(long v, long min, long max) { return v < min ? min : v > max ? max : v; }
  /** Zoom que o AEB deve usar: fora do Foto (0) e do Pro (3) vale o ultimo do Foto, se houver. */
  public static int zoomDaEntrada(int modo, int zoomTela, int ultimoFoto) {
    return modo != 0 && modo != 3 && ultimoFoto > 0 ? ultimoFoto : zoomTela;
  }
}
