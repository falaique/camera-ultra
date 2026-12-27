package br.clone;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.MessageDigest;
import java.util.zip.Deflater;

/**
 * O LUT dentro do DNG, no formato de "perfil" (tabela RGB) que o Lightroom e o Camera Raw leem do XMP: o RAW fica
 * intacto, a foto abre com o visual e da para desligar ou mudar a quantidade. Formato conferido nos perfis da Adobe
 * (dng_big_table do DNG SDK): fluxo {1, 1, 3, 32, amostras como diferenca da identidade, sRGB, gama sRGB, corta,
 * 0, 2}, comprimido com zlib (4 bytes de tamanho na frente) e escrito em base 85; o nome e o MD5 do fluxo.
 */
public final class TabelaDng {
  private static final String ALFA = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ.-:+=^!/*?`'|()[]{}@%$#";
  static final int N = 32;

  /** visual = cubo 512x512 do filtro (quadros de 64x64: x vermelho, y verde; 8x8 quadros, azul). */
  public static byte[] fluxo(int[] visual) {
    ByteBuffer d = ByteBuffer.allocate(16 + N * N * N * 6 + 28).order(ByteOrder.LITTLE_ENDIAN);
    d.putInt(1).putInt(1).putInt(3).putInt(N);
    float[] c = new float[3];
    for (int r = 0; r < N; r++)
      for (int g = 0; g < N; g++)
        for (int b = 0; b < N; b++) {
          amostra(visual, r * 63f / (N - 1), g * 63f / (N - 1), b * 63f / (N - 1), c);
          int[] eixo = { r, g, b };
          for (int k = 0; k < 3; k++) {
            int identidade = (eixo[k] * 0xFFFF + (N >> 1)) / (N - 1);
            d.putShort((short) (Math.round(c[k] * 257f) - identidade));
          }
        }
    d.putInt(0).putInt(1).putInt(0).putDouble(0).putDouble(2);
    return d.array();
  }

  private static void amostra(int[] p, float x, float y, float z, float[] saida) {
    int i = Math.min(62, (int) x), j = Math.min(62, (int) y), k = Math.min(62, (int) z);
    float fx = x - i, fy = y - j, fz = z - k;
    saida[0] = saida[1] = saida[2] = 0;
    for (int q = 0; q < 8; q++) {
      int di = q & 1, dj = q >> 1 & 1, dk = q >> 2 & 1, azul = k + dk;
      int c = p[((azul >> 3) * 64 + j + dj) * 512 + (azul & 7) * 64 + i + di];
      float peso = (di == 1 ? fx : 1 - fx) * (dj == 1 ? fy : 1 - fy) * (dk == 1 ? fz : 1 - fz);
      saida[0] += peso * (c >> 16 & 255);
      saida[1] += peso * (c >> 8 & 255);
      saida[2] += peso * (c & 255);
    }
  }

  public static String impressao(byte[] fluxo) {
    try {
      StringBuilder s = new StringBuilder();
      for (byte b : MessageDigest.getInstance("MD5").digest(fluxo)) s.append(String.format("%02X", b & 255));
      return s.toString();
    } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
  }

  public static String texto(byte[] fluxo) {
    Deflater z = new Deflater(Deflater.BEST_COMPRESSION);
    z.setInput(fluxo);
    z.finish();
    ByteArrayOutputStream o = new ByteArrayOutputStream();
    for (int i = 0; i < 4; i++) o.write(fluxo.length >>> 8 * i);
    byte[] pedaco = new byte[8192];
    while (!z.finished()) o.write(pedaco, 0, z.deflate(pedaco));
    z.end();
    byte[] b = o.toByteArray();
    StringBuilder s = new StringBuilder(b.length * 5 / 4 + 5);
    for (int i = 0; i < b.length; i += 4) {
      int quantos = Math.min(4, b.length - i);
      long v = 0;
      for (int k = 0; k < quantos; k++) v |= (b[i + k] & 255L) << 8 * k;
      for (int k = 0; k <= quantos; k++, v /= 85) s.append(ALFA.charAt((int) (v % 85)));
    }
    return s.toString();
  }

  private static String sinal(int n) { n = Math.max(-100, Math.min(100, n)); return n > 0 ? "+" + n : String.valueOf(n); }

  /** Os quatro ajustes nos controles do proprio Lightroom (atributos do XMP; vazio se todos zero). */
  public static String controles(int sombra, int realce, int contraste, int saturacao) {
    return (sombra == 0 ? "" : " crs:Shadows2012=\"" + sinal(sombra) + "\"")
        + (realce == 0 ? "" : " crs:Highlights2012=\"" + sinal(realce) + "\"")
        + (contraste == 0 ? "" : " crs:Contrast2012=\"" + sinal(contraste) + "\"")
        + (saturacao == 0 ? "" : " crs:Saturation=\"" + sinal(saturacao) + "\"");
  }

  private static String xml(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }

  /** O XMP inteiro do DNG com o LUT como perfil; intensidade de 0 a 100 vira a quantidade do perfil. */
  public static String xmp(String nome, int[] visual, int intensidade, int sombra, int realce, int contraste, int saturacao) {
    byte[] fluxo = fluxo(visual);
    String md5 = impressao(fluxo);
    return "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\"><rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">"
        + "<rdf:Description rdf:about=\"\" xmlns:crs=\"http://ns.adobe.com/camera-raw-settings/1.0/\" crs:ProcessVersion=\"11.0\""
        + controles(sombra, realce, contraste, saturacao) + " crs:HasSettings=\"True\">"
        + "<crs:Look><rdf:Description crs:Name=\"" + xml(nome) + "\" crs:Amount=\"" + Math.max(0, Math.min(100, intensidade)) / 100f
        + "\" crs:UUID=\"" + md5 + "\" crs:SupportsAmount=\"true\" crs:SupportsMonochrome=\"false\" crs:SupportsOutputReferred=\"false\">"
        + "<crs:Group><rdf:Alt><rdf:li xml:lang=\"x-default\">Camera Ultra</rdf:li></rdf:Alt></crs:Group>"
        + "<crs:Parameters><rdf:Description crs:Version=\"15.0\" crs:ProcessVersion=\"11.0\" crs:ConvertToGrayscale=\"False\""
        + " crs:RGBTable=\"" + md5 + "\" crs:Table_" + md5 + "=\"" + texto(fluxo) + "\"/></crs:Parameters>"
        + "</rdf:Description></crs:Look></rdf:Description></rdf:RDF></x:xmpmeta>";
  }
}
