package br.clone;

import java.nio.ByteBuffer;

/**
 * "Reforco no zoom" (pedido de 26/12): quanto maior o zoom, mais forte o tratamento da foto, para o quadro ampliado
 * nao sair lavado: ponto preto (desembacar), contraste, saturacao e nitidez. Comeca acima de 3x e chega ao maximo em 30x.
 * So a foto traseira de 8 bits no modo Foto, sem RAW. Liga/desliga: clone_zoomforte (padrao ligado);
 * debug.clone.zoomforte = multiplicador (0 desliga, 1 padrao).
 */
public final class ZoomForte {
  private ZoomForte() {}

  public static final float INICIO = 3f, CHEIO = 30f;
  /** Quanto do preto do quadro pode ser puxado, no maximo (0-255). */
  public static final int TETO_PRETO = 36;

  /** 0 ate 3x, 1 de 30x para cima, crescendo em escala logaritmica. */
  public static float forca(float zoom) {
    if (!(zoom > INICIO)) return 0f;
    return (float) Math.min(1.0, Math.log(zoom / INICIO) / Math.log(CHEIO / INICIO));
  }

  /** Nivel abaixo do qual esta 1% do quadro, limitado ao teto. */
  public static int preto(int[] histograma, int total) {
    int alvo = total / 100, soma = 0;
    for (int v = 0; v < 256; v++) {
      soma += histograma[v];
      if (soma > alvo) return Math.min(v, TETO_PRETO);
    }
    return 0;
  }

  /** Curva do brilho: tira t x preto, reabre ate 255 e aplica um S leve proporcional a t. */
  public static byte[] curvaY(int preto, float t) {
    int b = Math.round(t * preto);
    float a = 0.25f * t;
    byte[] c = new byte[256];
    for (int v = 0; v < 256; v++) {
      double x = Math.max(0, v - b) / (double) (255 - b), s = x * x * (3 - 2 * x);
      c[v] = (byte) Math.round((x + a * (s - x)) * 255);
    }
    return c;
  }

  /** Brilho e cor de um quadro YUV 4:2:0 de 8 bits (cor depois de linha x faixa). false = tamanho inesperado, nada muda. */
  public static boolean tom(ByteBuffer bb, int w, int h, int linha, int faixa, float t) {
    long cor = (long) linha * faixa, fim = cor + (long) linha * (h / 2);
    if (w < 16 || h < 16 || linha < w || faixa < h || bb.capacity() < fim) return false;
    ByteBuffer d = bb.duplicate();
    d.clear();
    byte[] l = new byte[w];
    int[] histograma = new int[256];
    int total = 0;
    for (int y = 0; y < h; y += 8) {
      d.position(y * linha);
      d.get(l, 0, w);
      for (int x = 0; x < w; x += 8) { histograma[l[x] & 0xff]++; total++; }
    }
    byte[] c = curvaY(preto(histograma, total), t);
    for (int y = 0; y < h; y++) {
      d.position(y * linha);
      d.get(l, 0, w);
      for (int x = 0; x < w; x++) l[x] = c[l[x] & 0xff];
      d.position(y * linha);
      d.put(l, 0, w);
    }
    int sat = Math.round((1f + 0.18f * t) * 1024);
    byte[] cores = new byte[256];
    for (int v = 0; v < 256; v++) cores[v] = (byte) Math.max(0, Math.min(255, 128 + (((v - 128) * sat) >> 10)));
    for (int y = 0; y < h / 2; y++) {
      d.position((int) cor + y * linha);
      d.get(l, 0, w);
      for (int x = 0; x < w; x++) l[x] = cores[l[x] & 0xff];
      d.position((int) cor + y * linha);
      d.put(l, 0, w);
    }
    return true;
  }

  /** Forca da nitidez (a mesma mascara do Noturno; 1,6 ja deixa halo). */
  public static float nitidez(float t) { return 1.2f * t; }
}
