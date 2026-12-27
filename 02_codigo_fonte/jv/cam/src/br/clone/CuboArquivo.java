package br.clone;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Locale;

/**
 * Le um LUT que a pessoa escolheu (.cube 3D ou 1D, ou uma imagem HALD/8x8 quadros) e devolve o cubo da faixa de
 * filtros: 512x512 pixels, 64 niveis por cor (no quadro de 64x64, x = vermelho e y = verde; o azul escolhe o quadro).
 * A conta e a mesma do conversor do PC (ferramentas/cube_para_filtro.mjs). Nada aqui usa o Android.
 */
public final class CuboArquivo {
  private CuboArquivo() {}

  private static final int LADO = 512, MAIOR_3D = 129, MAIOR_1D = 65536;

  /** O LUT lido: n = niveis por eixo; um = curva por canal (1D). dados: r,g,b em sequencia, o vermelho varia mais rapido. */
  public static final class Lut {
    public int n;
    public boolean um;
    public float[] dados;
    public final float[] min = { 0, 0, 0 }, max = { 1, 1, 1 };
  }

  /** Erro com a explicacao para a pessoa. */
  public static final class Invalido extends IOException {
    Invalido(String m) { super(m); }
  }

  /** Quebra a linha em palavras (espacos e tabs), no maximo quantas couberem em p; devolve quantas achou. */
  private static int palavras(String s, String[] p) {
    int n = 0, i = 0, fim = s.length();
    while (n < p.length) {
      while (i < fim && s.charAt(i) <= ' ') i++;
      if (i >= fim || s.charAt(i) == '#') break;
      int ini = i;
      while (i < fim && s.charAt(i) > ' ') i++;
      p[n++] = s.substring(ini, i);
    }
    return n;
  }

  private static float numero(String s) throws Invalido {
    try {
      float v = (float) Double.parseDouble(s);
      if (Float.isNaN(v) || Float.isInfinite(v)) throw new Invalido("o arquivo tem um número inválido");
      return v;
    } catch (NumberFormatException e) {
      throw new Invalido("o arquivo tem um número inválido");
    }
  }

  private static int tamanho(String s, int maior) throws Invalido {
    int n;
    try { n = Integer.parseInt(s); } catch (NumberFormatException e) { throw new Invalido("o tamanho do LUT é inválido"); }
    if (n < 2 || n > maior) throw new Invalido("tamanho de LUT não suportado (" + n + ")");
    return n;
  }

  /** readLine com teto: um binario sem quebras nao vira uma String de dezenas de MB. null no fim. */
  private static String linha(Reader r, StringBuilder s) throws IOException {
    s.setLength(0);
    for (int c; (c = r.read()) >= 0; ) {
      if (c == '\n') return s.toString();
      if (c == 0 || s.length() >= 4096) throw new Invalido("isto não parece um arquivo .cube");
      if (c != '\r') s.append((char) c);
    }
    return s.length() > 0 ? s.toString() : null;
  }

  public static Lut ler(Reader r) throws IOException {
    BufferedReader b = r instanceof BufferedReader ? (BufferedReader) r : new BufferedReader(r, 65536);
    Lut l = new Lut();
    int i = 0, linhas = 0;
    String[] p = new String[4];
    StringBuilder linha = new StringBuilder(128);
    for (String s; (s = linha(b, linha)) != null; ) {
      if (linhas++ == 0 && s.length() > 0 && s.charAt(0) == 0xfeff) s = s.substring(1);
      int q = palavras(s, p);
      if (q == 0) continue;
      char c = p[0].charAt(0);
      if (c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z') {
        boolean tres = p[0].equals("LUT_3D_SIZE"), um = p[0].equals("LUT_1D_SIZE");
        if (tres || um) {
          if (l.dados != null) throw new Invalido("LUT com curva 1D e cubo 3D juntos não é suportado");
          if (q < 2) throw new Invalido("o tamanho do LUT é inválido");
          l.um = um;
          l.n = tamanho(p[1], um ? MAIOR_1D : MAIOR_3D);
          l.dados = new float[(um ? l.n : l.n * l.n * l.n) * 3];
        } else if ((p[0].equals("DOMAIN_MIN") || p[0].equals("DOMAIN_MAX")) && q >= 4) {
          float[] alvo = p[0].equals("DOMAIN_MIN") ? l.min : l.max;
          for (int k = 0; k < 3; k++) alvo[k] = numero(p[k + 1]);
        } else if ((p[0].equals("LUT_3D_INPUT_RANGE") || p[0].equals("LUT_1D_INPUT_RANGE")) && q >= 3) {
          float de = numero(p[1]), ate = numero(p[2]);
          for (int k = 0; k < 3; k++) { l.min[k] = de; l.max[k] = ate; }
        }   // TITLE e outras chaves: ignoradas
        continue;
      }
      if (l.dados == null) throw new Invalido("isto não parece um arquivo .cube");
      if (q < 3 || i >= l.dados.length) throw new Invalido("o arquivo .cube está fora do formato");
      for (int k = 0; k < 3; k++) l.dados[i++] = numero(p[k]);
    }
    if (l.dados == null) throw new Invalido("isto não parece um arquivo .cube");
    if (i != l.dados.length) throw new Invalido("o arquivo .cube está incompleto");
    for (int k = 0; k < 3; k++) if (!(l.max[k] > l.min[k])) throw new Invalido("o intervalo de entrada do LUT é inválido");
    return l;
  }

  /** O cubo 512x512 (ARGB opaco) de um .cube, com interpolacao nos vizinhos. */
  public static int[] quadros(Lut l) {
    int n = l.n, m = n - 1;
    int[][] a = new int[3][64];
    double[][] f = new double[3][64];
    for (int c = 0; c < 3; c++)
      for (int v = 0; v < 64; v++) {
        double x = Math.min(m, Math.max(0, (v / 63.0 - l.min[c]) / ((double) l.max[c] - l.min[c]) * m));
        a[c][v] = (int) Math.min(m - 1, Math.floor(x));
        f[c][v] = x - a[c][v];
      }
    int[] img = new int[LADO * LADO];
    float[] d = l.dados;
    for (int bl = 0; bl < 64; bl++)
      for (int g = 0; g < 64; g++)
        for (int r = 0; r < 64; r++) {
          int cor = 0xff000000;
          for (int c = 0; c < 3; c++) {
            double soma = 0;
            if (l.um) {
              int v = c == 0 ? r : c == 1 ? g : bl;
              soma = d[a[c][v] * 3 + c] * (1 - f[c][v]) + d[(a[c][v] + 1) * 3 + c] * f[c][v];
            } else {
              for (int q = 0; q < 8; q++) {
                int dr = q & 1, dg = q >> 1 & 1, db = q >> 2 & 1;
                soma += d[(((a[2][bl] + db) * n + a[1][g] + dg) * n + a[0][r] + dr) * 3 + c]
                    * (dr == 1 ? f[0][r] : 1 - f[0][r]) * (dg == 1 ? f[1][g] : 1 - f[1][g]) * (db == 1 ? f[2][bl] : 1 - f[2][bl]);
              }
            }
            cor |= (int) Math.round(Math.min(1, Math.max(0, soma)) * 255) << (16 - 8 * c);
          }
          img[((bl >> 3) * 64 + g) * LADO + (bl & 7) * 64 + r] = cor;
        }
    return img;
  }

  /** L tal que L*L*L == lado (imagem HALD de nivel L), ou 0. */
  private static int nivelHald(int lado) {
    for (int l = 2; l <= 16; l++) if (l * l * l == lado) return l;
    return 0;
  }

  /** Quanto o verde muda de uma linha para a de baixo: nos 8x8 quadros e 1 passo; na HALD de nivel 8, 8 passos. */
  private static boolean pareceQuadros(int[] p) {
    long soma = 0;
    int n = 0;
    for (int y = 0; y < LADO - 1; y++) {
      if ((y & 63) == 63) continue;
      for (int x = 3; x < LADO; x += 7, n++) soma += Math.abs((p[(y + 1) * LADO + x] >> 8 & 255) - (p[y * LADO + x] >> 8 & 255));
    }
    return soma < 14L * n;
  }

  /** O cubo 512x512 de uma imagem-LUT (HALD quadrada de lado L^3, ou 512x512 em quadros). */
  public static int[] deImagem(int[] p, int largura, int altura) throws Invalido {
    int l = largura == altura ? nivelHald(largura) : 0;
    if (l == 0) throw new Invalido("a imagem não é um LUT (esperado HALD ou 512×512 em quadros)");
    if (largura == LADO && pareceQuadros(p)) {
      int[] c = p.clone();
      for (int i = 0; i < c.length; i++) c[i] |= 0xff000000;
      return c;
    }
    Lut lut = new Lut();
    lut.n = l * l;
    lut.dados = new float[lut.n * lut.n * lut.n * 3];
    for (int i = 0, o = 0; o < lut.dados.length; i++, o += 3) {
      lut.dados[o] = (p[i] >> 16 & 255) / 255f;
      lut.dados[o + 1] = (p[i] >> 8 & 255) / 255f;
      lut.dados[o + 2] = (p[i] & 255) / 255f;
    }
    return quadros(lut);
  }

  /** O nome que aparece na faixa, a partir do nome do arquivo: sem extensao, sem caracteres de caminho, curto. */
  public static String nomeSeguro(String arquivo) {
    String n = arquivo == null ? "" : arquivo;
    n = n.substring(Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\')) + 1);
    String m = n.toLowerCase(Locale.ROOT);
    for (String fim : new String[] { ".cube", ".png", ".txt" })
      if (m.endsWith(fim)) { n = n.substring(0, n.length() - fim.length()); m = m.substring(0, m.length() - fim.length()); }
    StringBuilder s = new StringBuilder();
    for (int i = 0; i < n.length() && s.length() < 40; i++) {
      char c = n.charAt(i);
      if (c < ' ' || "/\\:*?\"<>|".indexOf(c) >= 0) c = ' ';
      if (c == ' ' && (s.length() == 0 || s.charAt(s.length() - 1) == ' ')) continue;
      if (s.length() == 39 && Character.isHighSurrogate(c)) break;
      s.append(c);
    }
    String r = s.toString().trim();
    return r.length() == 0 || r.startsWith(".") ? "LUT" : r;
  }
}
