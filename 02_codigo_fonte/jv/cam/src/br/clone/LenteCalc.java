package br.clone;

import java.util.Locale;

/** Texto da abertura e da distancia focal (equivalente a 35 mm) mostrado abaixo do histograma. */
public final class LenteCalc {
  private LenteCalc() {}

  /** Distancia que vai para o EXIF. informado = valor da camera para este quadro (0 = nao veio); mm100 = focal real x 100. */
  public static int focal(int mm100, int informado, float zoom, boolean frontal) {
    if (informado > 0) return Limites.equivalente35(mm100, informado);
    if (zoom <= 0f) return 0;
    return Math.round((frontal ? 25f : 23f) * zoom);
  }

  /** Duas cameras entregando quadros alternados: a lente volta a que veio antes da ultima 3 vezes em menos de 1 s.
   *  Arrastar o zoom passa por lentes diferentes (A, B, C, D) sem voltar, entao nao conta. */
  public static final class Alternancia {
    private String ultima = "", penultima = "";
    private final long[] voltas = new long[3];

    public boolean quadro(String lente, long agora) {
      if (!lente.equals(ultima)) {
        if (lente.equals(penultima)) { voltas[0] = voltas[1]; voltas[1] = voltas[2]; voltas[2] = agora; }
        penultima = ultima;
        ultima = lente;
      }
      return voltas[0] != 0 && agora - voltas[0] < 1000;
    }
  }

  public static final String DIGITAL = "ZOOM DIGITAL";

  /**
   * Rotulo do zoom (regra do dono, 26/12), pela lente em uso e a distancia equivalente. No nativo, "ZOOM ÓPTICO"; recorte
   * de ate 2x na 0,6x, 1x, 5x e frontal, "RECORTE ÓPTICO"; acima disso, e em qualquer recorte da 3x (10 MP), "ZOOM DIGITAL"
   * dizendo qual sensor esta sendo recortado. A camera informa 13, 23, 69, 115 e, na frontal, 25 mm (medido).
   */
  public static String rotulo(int mm100, int focal, boolean frontal) {
    if (mm100 <= 0 || focal <= 0) return "";
    int nativo, limite = 2;
    String nome;
    if (frontal) { nativo = 25; nome = "frontal"; }
    else if (mm100 < 450) { nativo = 13; nome = "0,6x"; }
    else if (mm100 < 700) { nativo = 23; nome = "1x"; }
    else if (mm100 < 1300) { nativo = 69; nome = "3x"; limite = 1; }
    else { nativo = 115; nome = "5x"; }
    if (focal <= nativo + 1) return "ÓTICO NATIVO";                  // +1: arredondamento
    if (focal <= nativo * limite + 1) return "RECORTE ÓTICO";
    return DIGITAL + "\nrecorte da " + nome;
  }

  /** Macro (dono, 27/12): so o 2x da barra (46 mm) conta como otico; acima disso e zoom digital. A lente e sempre a
   *  0,6x. debug.clone.macrorotulo=0 volta ao rotulo comum (que no Macro e sempre "ZOOM DIGITAL"). */
  public static String rotuloMacro(int focal) {
    if (focal <= 0) return "";
    return focal <= 47 ? "MACRO\nRECORTE ÓTICO" : DIGITAL + "\nrecorte da 0,6x";
  }

  /** Mesmo formato do indicador do Pro ("F 1.7"), com a distancia embaixo. "" = nada a mostrar. */
  public static String texto(float abertura, int focal) {
    String a = abertura > 0f ? String.format(Locale.US, "F%.1f", abertura) : "";
    String f = focal > 0 ? focal + " mm" : "";
    return a.isEmpty() ? f : f.isEmpty() ? a : a + " · " + f;
  }

  /** Canto de cima a esquerda de uma vista de w x h, girada em torno do centro, posta EMBAIXO do histograma do ponto de
   *  vista de quem olha e alinhada a direita dele (e, t, d, b = esquerda, topo, direita e base dele na camada). A camada
   *  do app fica sempre em pe, entao "embaixo" muda com o giro: 0 = +y, 270 = +x, 90 = -x, 180 = -y. */
  public static float[] canto(int w, int h, int giro, float e, float t, float d, float b, float folga) {
    int g = ((giro % 360) + 360) % 360;
    boolean deitada = g % 180 != 0;
    float vw = deitada ? h : w, vh = deitada ? w : h;
    float esq, topo;
    if (g == 270) { esq = d + folga; topo = t; }
    else if (g == 90) { esq = e - folga - vw; topo = b - vh; }
    else if (g == 180) { esq = e; topo = t - folga - vh; }
    else { esq = d - vw; topo = b + folga; }
    return new float[] { esq + vw / 2f - w / 2f, topo + vh / 2f - h / 2f };
  }
}
