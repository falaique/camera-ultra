package br.clone;

import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.ColorSpaceTransform;
import android.hardware.camera2.params.RggbChannelVector;
import android.util.Range;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Perfil de cor da foto (como os Picture Styles), escolhido na faixa de filtros da camera (br.clone.Perfis, que mostra
 * o mesmo perfil na previa). debug.clone.estilo 0 a 6 forca; debug.clone.pb 1 forca o preto e branco.
 * JPG/HEIC: curva de tom no brilho (Y) e saturacao da cor (por matiz no Retrato e no Paisagem), na imagem YUV.
 * DNG: o RAW fica intacto. Leva um XMP com os mesmos ajustes (contraste, saturacao e saturacao por cor), que o
 * Lightroom mostra nos controles e deixa mudar. O preto e branco leva o perfil "Camera Ultra P&B" (tabela que tira a
 * saturacao respeitando o brilho de cada cor).
 */
public final class PerfilCor {
  static final String NOME = "Camera Ultra P&B";
  private static final int MATIZES = 36, SATURACOES = 16;

  public static final int NENHUM = 0, RETRATO = 1, PAISAGEM = 2, NEUTRO = 3, FIEL = 4, VIVO = 5, PB = 6;
  public static final String[] ROTULOS = { "Nenhum", "Retrato", "Paisagem", "Neutro", "Fiel", "Vivo", "Preto e branco" };
  // {contraste (curva em S; negativo achata), saturacao geral}
  private static final float[][] FORMA = { { 0f, 1f }, { -0.05f, 1f }, { 0.22f, 1.15f }, { -0.22f, 0.86f }, { -0.08f, 0.95f }, { 0.25f, 1.30f }, { 0.35f, 0f } };
  // saturacao por matiz, de 30 em 30 graus:    verm   laranja amarelo lima  verde  mar    ciano  anil   azul   violeta magenta rosa
  private static final float[] PELE = { 0.94f, 0.88f, 0.94f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 0.98f, 0.96f };
  private static final float[] CAMPO = { 1f, 1f, 1f, 1.08f, 1.15f, 1.10f, 1.10f, 1.18f, 1.15f, 1f, 1f, 1f };

  /** Saturacao a mais ou a menos no matiz (graus), em cima da geral: pele suave no Retrato, ceu e folhas no Paisagem. */
  public static float porMatiz(int estilo, float grau) {
    float[] p = estilo == RETRATO ? PELE : estilo == PAISAGEM ? CAMPO : null;
    if (p == null) return 1f;
    float x = (grau % 360 + 360) % 360 / 30f;
    int i = (int) x;
    return p[i % 12] + (p[(i + 1) % 12] - p[i % 12]) * (x - i);
  }

  private static float grau(float r, float g, float b) {
    float max = Math.max(r, Math.max(g, b)), d = max - Math.min(r, Math.min(g, b));
    if (d == 0) return 0;
    float h = max == r ? (g - b) / d : max == g ? 2 + (b - r) / d : 4 + (r - g) / d;
    return (h * 60 + 360) % 360;
  }

  /** Saturacao do estilo para uma cor dada pelos desvios (U, V) do cinza. */
  static float ganhoCor(int estilo, float cu, float cv) {
    return FORMA[estilo][1] * porMatiz(estilo, grau(1.402f * cv, -0.344f * cu - 0.714f * cv, 1.772f * cu));
  }

  /** Fator de cor (x1024) de cada par (U, V) de 8 bits, no indice (u << 8) | v; forca de 0 a 1 (a intensidade). */
  public static int[] fatores(int estilo, float forca) {
    int[] t = new int[65536];
    for (int u = 0; u < 256; u++) for (int v = 0; v < 256; v++)
      t[u << 8 | v] = Math.round(1024 * (1 + forca * (ganhoCor(estilo, u - 128, v - 128) - 1)));
    return t;
  }

  public static int[] fatores(int estilo) { return fatores(estilo, 1f); }

  private static int[] guardados;
  private static int doEstilo;
  private static float daForca;
  private static synchronized int[] guardado(int estilo, float forca) {
    if (guardados == null || doEstilo != estilo || daForca != forca) { guardados = fatores(estilo, forca); doEstilo = estilo; daForca = forca; }
    return guardados;
  }

  /** debug.clone.estilo / debug.clone.pb forcam; sem eles, o perfil ligado na faixa de filtros. */
  static int escolhido() {
    int d = (int) Fx.prop("debug.clone.estilo", -1f);
    if (d >= 0) return d <= PB ? d : NENHUM;
    return Fx.prop("debug.clone.pb", -1f) > 0f ? PB : Perfis.estilo();
  }

  /** A intensidade vale para o perfil da faixa; forcado por prop, vale inteiro. */
  private static float forca() {
    return Fx.prop("debug.clone.estilo", -1f) >= 0f || Fx.prop("debug.clone.pb", -1f) > 0f ? 1f : Perfis.forca();
  }

  /** A curva de tom de cada estilo (o preto e branco aceita debug.clone.pbcontraste). */
  static float contraste(int estilo) {
    return estilo == PB ? Math.max(0f, Math.min(1f, Fx.prop("debug.clone.pbcontraste", FORMA[PB][0]))) : FORMA[estilo][0];
  }

  /** Curva em S de 0 a max: mistura da reta com 3x2 - 2x3 na proporcao a. */
  public static int[] curva(int max, float a) {
    int[] t = new int[max + 1];
    for (int v = 0; v <= max; v++) {
      double x = v / (double) max, s = x * x * (3 - 2 * x);
      t[v] = (int) Math.round((x + a * (s - x)) * max);
    }
    return t;
  }

  /** Tabela do perfil DNG: para cada (matiz, saturacao), sem mudar o matiz, saturacao 0 e brilho = luminancia da
   *  cor. Ordem do DNG: matiz por fora, saturacao por dentro; trincas de float little-endian. */
  public static byte[] tabela() { return tabela(1f); }

  public static byte[] tabela(float forca) {
    ByteBuffer b = ByteBuffer.allocate(MATIZES * SATURACOES * 3 * 4).order(ByteOrder.LITTLE_ENDIAN);
    for (int h = 0; h < MATIZES; h++) {
      double sexto = h * 6.0 / MATIZES;                  // 0..6
      double x = 1 - Math.abs(sexto % 2 - 1);
      double r = 0, g = 0, bl = 0;
      switch ((int) sexto) {
        case 0: r = 1; g = x; break;
        case 1: r = x; g = 1; break;
        case 2: g = 1; bl = x; break;
        case 3: g = x; bl = 1; break;
        case 4: r = x; bl = 1; break;
        default: r = 1; bl = x; break;
      }
      double luz = 0.30 * r + 0.59 * g + 0.11 * bl;      // da cor pura
      for (int s = 0; s < SATURACOES; s++) {
        double sat = s / (double) (SATURACOES - 1);
        b.putFloat(0f);                                  // matiz: sem mudanca
        b.putFloat(1f - forca);                          // saturacao: zero na intensidade cheia
        b.putFloat((float) (1 - forca * sat * (1 - luz)));   // brilho (1 no cinza, como o DNG exige)
      }
    }
    return b.array();
  }

  public static String xmp() { return xmp(""); }

  private static String xmp(String controles) {
    return "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\"><rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">"
        + "<rdf:Description rdf:about=\"\" xmlns:crs=\"http://ns.adobe.com/camera-raw-settings/1.0/\""
        + " crs:CameraProfile=\"Camera Ultra P&amp;B\"" + controles + " crs:HasSettings=\"True\"/></rdf:RDF></x:xmpmeta>";
  }

  private static float cem(float v) { return Math.max(-100f, Math.min(100f, v)); }

  private static String sinal(float v) { int n = Math.round(v); return n > 0 ? "+" + n : String.valueOf(n); }

  /** Os ajustes do estilo na forma que o Lightroom le de dentro do DNG (1 a 5; o preto e branco usa o perfil). */
  public static String xmpEstilo(int estilo) { return xmpEstilo(estilo, 1f); }

  public static String xmpEstilo(int estilo, float forca) { return xmpEstilo(estilo, forca, 0, 0, 0, 0); }

  /** Com os ajustes da faixa (-100 a 100), somados ao que o estilo ja pede. */
  public static String xmpEstilo(int estilo, float forca, int sombra, int realce, int contraste, int saturacao) {
    String[] cores = { "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Magenta" };
    float[] graus = { 0, 30, 60, 120, 180, 240, 270, 300 };
    StringBuilder s = new StringBuilder("<x:xmpmeta xmlns:x=\"adobe:ns:meta/\"><rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">"
        + "<rdf:Description rdf:about=\"\" xmlns:crs=\"http://ns.adobe.com/camera-raw-settings/1.0/\" crs:ProcessVersion=\"11.0\"");
    s.append(" crs:Contrast2012=\"").append(sinal(cem(FORMA[estilo][0] * forca * 100 + contraste))).append('"');
    s.append(" crs:Saturation=\"").append(sinal(cem((FORMA[estilo][1] - 1) * forca * 100 + saturacao))).append('"');
    s.append(TabelaDng.controles(sombra, realce, 0, 0));
    for (int i = 0; i < cores.length; i++)
      s.append(" crs:SaturationAdjustment").append(cores[i]).append("=\"").append(sinal((porMatiz(estilo, graus[i]) - 1) * forca * 100)).append('"');
    return s.append(" crs:HasSettings=\"True\"/></rdf:RDF></x:xmpmeta>").toString();
  }

  public static final String CHAVE_VIDEO = "clone_video_pb";
  private static volatile float[] ganhos, cores;   // ultimo balanco de branco e matriz do automatico

  /** debug.clone.videopb: 0 desliga, 1 liga; sem a chave vale o interruptor. */
  static boolean videoLigado() {
    float p = Fx.prop("debug.clone.videopb", -1f);
    if (p == 0f) return false;
    if (p > 0f) return true;
    try {
      return Pref.ligado(Fx.prefs(), CHAVE_VIDEO, false);
    } catch (Throwable t) { Fx.log("pb: preferencia video " + t); return false; }
  }

  /** Guarda o que o automatico esta usando, para o preto e branco no video partir dai (chamado a cada quadro). */
  static void visto(TotalCaptureResult r) {
    try {
      if (r == null || Caps.appMode != 0 && Caps.appMode != 1) return;
      Integer awb = r.get(CaptureResult.CONTROL_AWB_MODE);
      if (awb == null || awb.intValue() != CaptureRequest.CONTROL_AWB_MODE_AUTO) return;
      RggbChannelVector g = r.get(CaptureResult.COLOR_CORRECTION_GAINS);
      ColorSpaceTransform m = r.get(CaptureResult.COLOR_CORRECTION_TRANSFORM);
      if (g == null || m == null || g.getGreenEven() <= 0f) return;
      float[] c = new float[9];
      for (int l = 0; l < 3; l++) for (int k = 0; k < 3; k++) c[l * 3 + k] = m.getElement(k, l).floatValue();
      ganhos = new float[] { g.getRed() / g.getGreenEven(), g.getBlue() / g.getGreenEven() };
      cores = c;
    } catch (Throwable t) { Fx.log("pb: visto " + t); }
  }

  /** As 18 fracoes (num, den) da matriz que deixa so o brilho: 0,30 / 0,59 / 0,11 aplicados a matriz do
   *  automatico (linha a linha, 9 numeros). Sem ela, os tres pesos direto no sensor. */
  public static int[] matrizPB(float[] c) {
    float[] peso = { 0.30f, 0.59f, 0.11f };
    int[] linha = new int[6];
    for (int k = 0; k < 3; k++) {
      float v = c == null ? peso[k] : peso[0] * c[k] + peso[1] * c[3 + k] + peso[2] * c[6 + k];
      linha[2 * k] = Math.round(v * 10000f);
      linha[2 * k + 1] = 10000;
    }
    int[] m = new int[18];
    for (int l = 0; l < 3; l++) System.arraycopy(linha, 0, m, l * 6, 6);
    return m;
  }

  /** Preto e branco no VIDEO (so o modo Video): matriz de cor no pedido, vale para a previa e para o arquivo.
   *  A camera so aceita a matriz com o balanco de branco fora do automatico. Medido em 26/12: o efeito MONO e
   *  ignorado e a curva de tom propria grava preto. */
  static void video(CaptureRequest.Builder b, java.util.ArrayList<Object[]> prev) {
    if (b == null || Caps.appMode != 1 || !videoLigado()) return;
    Range<Integer> fps = b.get(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE);
    if (fps != null && fps.getUpper().intValue() > Fx.prop("debug.clone.videopbfps", 120f)) return;   // ate 120 medido: nao custa quadros
    float[] g = ganhos;
    Fx.mset(b, prev, CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_OFF);
    Fx.mset(b, prev, CaptureRequest.COLOR_CORRECTION_MODE, CaptureRequest.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX);
    Fx.mset(b, prev, CaptureRequest.COLOR_CORRECTION_GAINS,
        new RggbChannelVector(g == null ? 2.0f : g[0], 1f, 1f, g == null ? 1.7f : g[1]));
    Fx.mset(b, prev, CaptureRequest.COLOR_CORRECTION_TRANSFORM, new ColorSpaceTransform(matrizPB(cores)));
  }

  /** Quem vem primeiro no par de cor: 1 = V (NV21), 0 = U (NV12, P010), -1 = nao se sabe (planar). A Samsung trata o
   *  YUV_420_888 dela como NV21 (ImageUtils.convertNV21ToPackedNV21 so aceita esse formato). */
  public static int ordem(String formato) {
    if (formato.contains("NV21") || formato.contains("420_888")) return 1;
    return formato.contains("NV12") || formato.contains("P010") ? 0 : -1;
  }

  /** br.clone.Dng: acrescenta o estilo no IFD principal. */
  public static void dng(Object ifd0) {
    try {
      if (ifd0 == null) return;
      int estilo = escolhido();
      String doLut = estilo == NENHUM ? Perfis.xmpDoLut() : null;
      if (estilo == NENHUM && doLut == null) return;
      java.lang.reflect.Method raw = ifd0.getClass().getDeclaredMethod("raw", int.class, int.class, byte[].class);
      raw.setAccessible(true);
      int ascii = 2, longo = 4, real = 11;
      if (doLut != null) {
        raw.invoke(ifd0, 0x02BC, 1, doLut.getBytes("UTF-8"));
        Fx.log("lut: " + Perfis.lutNome() + " no DNG (" + doLut.length() / 1024 + " KB)");
        return;
      }
      int[] aj = Perfis.ajustes();
      if (estilo != PB) {
        raw.invoke(ifd0, 0x02BC, 1, xmpEstilo(estilo, forca(), aj[1], aj[2], aj[3], aj[4]).getBytes("UTF-8"));
        Fx.log("estilo: " + ROTULOS[estilo] + " no DNG");
        return;
      }
      raw.invoke(ifd0, 0xC6F8, ascii, (NOME + "\0").getBytes("UTF-8"));                       // ProfileName
      raw.invoke(ifd0, 0xC6FD, longo, inteiros(0));                                          // ProfileEmbedPolicy
      raw.invoke(ifd0, 0xC725, longo, inteiros(MATIZES, SATURACOES, 1));                     // ProfileLookTableDims
      raw.invoke(ifd0, 0xC726, real, tabela(forca()));                                              // ProfileLookTableData
      raw.invoke(ifd0, 0x02BC, 1, xmp(TabelaDng.controles(aj[1], aj[2], aj[3], aj[4])).getBytes("UTF-8"));   // XMP
      Fx.log("pb: perfil no DNG");
    } catch (Throwable t) { Fx.log("pb: DNG " + t); }
  }

  private static byte[] inteiros(int... v) {
    ByteBuffer b = ByteBuffer.allocate(4 * v.length).order(ByteOrder.LITTLE_ENDIAN);
    for (int x : v) b.putInt(x);
    return b.array();
  }

  /** SecImageCodecNodeBase.processPictureYuv (por noiteNitidez): a foto em YUV antes do JPEG. */
  public static void jpg(Object img) {
    ByteBuffer bb = null;
    try {
      int estilo = img == null ? NENHUM : escolhido();
      int[] lut = img == null ? null : Perfis.tabelaDaFoto();
      if (estilo == NENHUM && lut == null) return;
      Object info = img.getClass().getMethod("getImageInfo").invoke(img);
      String formato = String.valueOf(info.getClass().getMethod("getFormat").invoke(info));
      android.util.Size tam = (android.util.Size) info.getClass().getMethod("getSize").invoke(info);
      Object passo = info.getClass().getMethod("getStrideInfo").invoke(info);
      int w = tam.getWidth(), h = tam.getHeight(), linha = 0, faixa = 0;
      if (passo != null) {
        linha = (Integer) passo.getClass().getMethod("getRowStride").invoke(passo);
        faixa = (Integer) passo.getClass().getMethod("getHeightSlice").invoke(passo);
      }
      boolean dez = formato.contains("P010");
      if (!dez && !(formato.contains("420") || formato.contains("NV21") || formato.contains("NV12") || formato.contains("YV12"))) {
        Fx.log("estilo: formato nao tratado " + formato); return;
      }
      if (linha <= 0) linha = dez ? 2 * w : w;
      if (faixa < h) faixa = h;
      bb = (ByteBuffer) img.getClass().getMethod("rentByteBuffer").invoke(img);
      long t = android.os.SystemClock.uptimeMillis();
      // saber qual byte e U e qual e V so importa para a saturacao por matiz; sem certeza, fica so a geral
      int ordem = ordem(formato);
      if (lut != null) {
        if (ordem < 0 || !Perfis.aplicaLut(bb, w, h, linha, faixa, dez, lut, ordem == 1)) Fx.log("lut: foto sem LUT, formato " + formato + " " + w + "x" + h);
        else Fx.log("lut: " + Perfis.lutNome() + " " + formato + " " + w + "x" + h + " (" + (android.os.SystemClock.uptimeMillis() - t) + " ms)");
        return;
      }
      float forca = forca();
      int[] porCor = ordem >= 0 && (estilo == RETRATO || estilo == PAISAGEM) ? guardado(estilo, forca) : null;
      if (!aplica(bb, w, h, linha, faixa, dez, contraste(estilo) * forca, 1 + forca * (FORMA[estilo][1] - 1), porCor, ordem == 1)) {
        Fx.log("estilo: tamanho inesperado " + formato + " " + w + "x" + h + " linha " + linha + " faixa " + faixa + " cap " + bb.capacity());
        return;
      }
      Fx.log("estilo: " + ROTULOS[estilo] + " " + formato + " " + w + "x" + h + (porCor != null ? " por matiz" : "")
          + " (" + (android.os.SystemClock.uptimeMillis() - t) + " ms)");
    } catch (Throwable t) { Fx.log("estilo: JPG " + t); }
    finally {
      if (bb != null) try { img.getClass().getMethod("returnByteBuffer", ByteBuffer.class).invoke(img, bb); } catch (Throwable ignored) { }
    }
  }

  /** Y com a curva e o plano de cor neutro. false se o buffer nao tem o tamanho esperado (nada e mexido). */
  public static boolean pretoEBranco(ByteBuffer bb, int w, int h, int linha, int faixa, boolean dez, float a) {
    return aplica(bb, w, h, linha, faixa, dez, a, 0f, null, false);
  }

  private static int limita(int v, int max) { return v < 0 ? 0 : v > max ? max : v; }

  /** Curva a no brilho e saturacao na cor: a geral (sat) ou, com porCor, a de cada cor (vPrimeiro = NV21). */
  public static boolean aplica(ByteBuffer bb, int w, int h, int linha, int faixa, boolean dez, float a, float sat, int[] porCor, boolean vPrimeiro) {
    long cor = (long) linha * faixa, fim = cor + (long) linha * (h / 2);
    if (w < 2 || h < 2 || linha < (dez ? 2 * w : w) || bb.capacity() < fim) return false;
    ByteBuffer d = bb.duplicate();
    d.clear();
    int[] t = curva(dez ? 1023 : 255, a);
    int bytes = dez ? 2 * w : w;
    byte[] l = new byte[bytes];
    for (int y = 0; y < h; y++) {
      d.position(y * linha);
      d.get(l, 0, bytes);
      if (dez) for (int x = 0; x < bytes; x += 2) {      // 10 bits nos bits altos, little-endian
        int v = ((l[x] & 0xff) | (l[x + 1] & 0xff) << 8) >> 6;
        int n = t[v] << 6;
        l[x] = (byte) n; l[x + 1] = (byte) (n >> 8);
      }
      else for (int x = 0; x < bytes; x++) l[x] = (byte) t[l[x] & 0xff];
      d.position(y * linha);
      d.put(l, 0, bytes);
    }
    if (porCor == null && sat == 0f) {                   // sem cor nenhuma: nem precisa ler
      byte[] neutro = new byte[linha];
      if (dez) for (int x = 0; x + 1 < linha; x += 2) neutro[x + 1] = (byte) 0x80;
      else java.util.Arrays.fill(neutro, (byte) 128);
      d.position((int) cor);
      for (int y = 0; y < h / 2; y++) d.put(neutro);
      return true;
    }
    if (porCor == null && sat == 1f) return true;
    int geral = Math.round(sat * 1024), meio = dez ? 512 : 128, max = dez ? 1023 : 255, passo = dez ? 4 : 2;
    byte[] c = new byte[linha];
    for (int y = 0; y < h / 2; y++) {
      d.position((int) cor + y * linha);
      d.get(c, 0, linha);
      for (int x = 0; x + passo <= linha; x += passo) {   // um par de cor por vez
        int p = dez ? ((c[x] & 0xff) | (c[x + 1] & 0xff) << 8) >> 6 : c[x] & 0xff;
        int s = dez ? ((c[x + 2] & 0xff) | (c[x + 3] & 0xff) << 8) >> 6 : c[x + 1] & 0xff;
        int k = geral;
        if (porCor != null) {
          int p8 = dez ? p >> 2 : p, s8 = dez ? s >> 2 : s;
          k = porCor[vPrimeiro ? s8 << 8 | p8 : p8 << 8 | s8];
        }
        p = limita(meio + ((p - meio) * k + 512 >> 10), max);
        s = limita(meio + ((s - meio) * k + 512 >> 10), max);
        if (dez) { int n = p << 6, m = s << 6; c[x] = (byte) n; c[x + 1] = (byte) (n >> 8); c[x + 2] = (byte) m; c[x + 3] = (byte) (m >> 8); }
        else { c[x] = (byte) p; c[x + 1] = (byte) s; }
      }
      d.position((int) cor + y * linha);
      d.put(c, 0, linha);
    }
    return true;
  }
}
