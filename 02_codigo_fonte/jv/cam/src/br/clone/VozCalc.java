package br.clone;

/**
 * Detector de som do comando de voz (16 kHz, mono, 16 bits). Separa trechos curtos com som, do tamanho de um comando
 * ("xis", "tirar foto"), para so eles irem ao reconhecedor. Conversa longa e barulho continuo sao descartados; com eles
 * ao fundo (TV, ventilador), vale a voz que se destaca por cima.
 * Sem Android: testado no PC (testes\VozCalcTest.java).
 */
public final class VozCalc {
  public static final int TAXA = 16000;
  public static final int QUADRO = 320; // 20 ms

  static final int ANTES = 20;      // quadros guardados antes do som (400 ms), para nao cortar o comeco da palavra
  static final int FIM = 15;        // quadros de silencio que encerram o trecho (300 ms)
  static final int MIN_ALTOS = 6;   // menos que 120 ms de som: estalo, toque na tela
  static final int MAX = 125;       // mais que 2,5 s: conversa, nao comando
  static final double SOBE = 8;     // dB acima do ruido de fundo para comecar
  static final double DESCE = 5;    // dB acima do ruido para continuar
  static final double CAI = 10;     // dB abaixo da media de quem falou: a voz acabou, mesmo com TV por baixo
  static final double PISO = -66;   // dBFS: abaixo disso nao ha fala
  static final int LIGANDO = 15;    // quadros ignorados ao abrir o microfone (300 ms de estalo ou silencio)
  static final int BARULHO = 200;   // depois de um som longo, o fundo fica alto por ate 4 s...
  static final int PAUSA = 22;      // ...ou ate uma pausa de verdade (440 ms), como quem fala e depois diz "xis"
  static final double POR_CIMA = 10; // dB acima de quem ja esta falando: outra voz, mais perto

  /** Menos quadros com tom de voz que isto: barulho, nao vai ao reconhecedor. */
  public static final int MIN_VOZ = 2;

  private static final int CAP = ANTES + MAX + FIM + 2;
  private final short[][] anel = new short[CAP][QUADRO];
  private final short[] parcial = new short[QUADRO];
  private int nParcial, pos, cheios;
  private short ultimo;
  private double fundo = Double.NaN;
  private boolean dentro;
  private int altos, baixos, desde, seguidos, ligando = LIGANDO, barulho, quietos, porCima;
  private double somaAltos;

  /** Quantos trechos longos demais foram descartados (para o registro). */
  public int descartados;

  public double fundo() { return fundo; }

  private double pico = -200;

  /** Som mais alto (dB) desde a ultima consulta; so para o registro de teste. */
  public double pico() { double p = pico; pico = -200; return p; }

  /** Entrega amostras; devolve um trecho pronto para o reconhecedor, ou null. */
  public short[] poe(short[] s, int n) {
    short[] r = null;
    for (int i = 0; i < n; i++) {
      parcial[nParcial++] = s[i];
      if (nParcial == QUADRO) { nParcial = 0; short[] t = quadro(); if (t != null) r = t; }
    }
    return r;
  }

  /** Recomeca a procura (ao voltar a ouvir); o ruido de fundo aprendido continua. */
  public void zera() { nParcial = 0; cheios = 0; dentro = false; altos = baixos = desde = seguidos = barulho = quietos = porCima = 0; ligando = LIGANDO; }

  private short[] quadro() {
    System.arraycopy(parcial, 0, anel[pos], 0, QUADRO);
    pos = (pos + 1) % CAP;
    if (cheios < CAP) cheios++;
    double db = nivel(parcial);
    if (db > pico) pico = db;
    if (ligando > 0) { ligando--; return null; }
    if (Double.isNaN(fundo)) fundo = Math.max(db, PISO - 6);
    boolean alto = db > PISO && db > (dentro ? Math.max(fundo + DESCE, somaAltos / altos - CAI) : fundo + SOBE);
    // Fundo: desce rapido e sobe devagar. Depois de um som longo (barulho > 0) fica no nivel dele e desce devagar, para
    // as pausas da TV ou da conversa nao abrirem um trecho a cada frase.
    if (barulho > 0) {
      quietos = db < fundo - 10 ? quietos + 1 : 0;
      barulho = quietos >= PAUSA ? 0 : barulho - 1;
    }
    if (db >= fundo) fundo += dentro ? 0 : 0.02 * (db - fundo);
    else fundo = Math.max(PISO - 6, fundo + (barulho > 0 ? -0.03 : 0.2 * (db - fundo)));

    if (!dentro) {
      seguidos = alto ? seguidos + 1 : 0;
      if (seguidos < 2) return null;
      dentro = true; altos = 2; baixos = 0; desde = 2; somaAltos = 2 * db;
      return null;
    }
    desde++;
    porCima = desde >= 60 && db > somaAltos / altos + POR_CIMA ? porCima + 1 : 0;
    if (porCima == 2) { // alguem falou bem mais alto no meio da conversa: o trecho recomeca aqui
      fundo = somaAltos / altos; barulho = BARULHO; quietos = porCima = 0;
      altos = 2; baixos = 0; desde = 2; somaAltos = 2 * db;
      return null;
    }
    if (alto) { altos++; baixos = 0; somaAltos += db; } else baixos++;
    if (desde - baixos > MAX) {
      dentro = false; seguidos = 0; descartados++;
      fundo = somaAltos / altos; barulho = BARULHO; quietos = 0;
      return null;
    }
    if (baixos < FIM) return null;
    dentro = false; seguidos = 0;
    return altos < MIN_ALTOS ? null : copia(Math.min(cheios, desde + ANTES));
  }

  private short[] copia(int quadros) {
    short[] r = new short[quadros * QUADRO];
    for (int i = 0; i < quadros; i++) System.arraycopy(anel[(pos - quadros + i + 2 * CAP) % CAP], 0, r, i * QUADRO, QUADRO);
    return r;
  }

  /** Nivel em dBFS com reforco de agudos: tira ronco e vento e nao perde o "x" de "xis". */
  private double nivel(short[] q) {
    double e = 0;
    for (short v : q) { double d = v - 0.9 * ultimo; ultimo = v; e += d * d; }
    return 10 * Math.log10(e / QUADRO / (32768.0 * 32768.0) + 1e-12);
  }

  /**
   * Quantos quadros de 20 ms do trecho tem tom de voz (som que se repete de 80 a 400 vezes por segundo). Vento, batida e
   * chiado dao quase zero. Conta feita so no trecho pronto, a 4 kHz.
   */
  public static int vozeados(short[] s) {
    int n = s.length / 4;
    double[] x = new double[n];
    double ant = 0;
    for (int i = 0; i < n; i++) {
      double v = (s[4 * i] + s[4 * i + 1] + s[4 * i + 2] + s[4 * i + 3]) / 4.0;
      x[i] = v - 0.95 * ant; // tira o ronco
      ant = v;
    }
    int r = 0;
    for (int a = 0; a + 160 + 50 <= n; a += 80) {
      double melhor = 0;
      for (int d = 10; d <= 50; d++) {
        double c = 0, e1 = 1, e2 = 1;
        for (int i = a; i < a + 160; i++) { c += x[i] * x[i + d]; e1 += x[i] * x[i]; e2 += x[i + d] * x[i + d]; }
        melhor = Math.max(melhor, c / Math.sqrt(e1 * e2));
      }
      if (melhor > 0.6) r++;
    }
    return r;
  }

  /** Audio para o reconhecedor: o trecho mais um silencio no fim, em bytes little-endian. */
  public static byte[] bytes(short[] s, int silencioMs) {
    byte[] b = new byte[(s.length + TAXA * silencioMs / 1000) * 2];
    for (int i = 0; i < s.length; i++) { b[2 * i] = (byte) s[i]; b[2 * i + 1] = (byte) (s[i] >> 8); }
    return b;
  }
}
