package br.clone;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;

/**
 * JPEG sem perdas (SOF3, preditor 1, 2 componentes) para o mosaico dos DNG do br.clone.Dng.
 * Trabalha linha a linha (a foto nunca fica inteira na memória). Sem nada de Android: testável no PC
 * (conferido bit a bit com o Adobe DNG Converter).
 */
public final class Ljpeg {
    private Ljpeg() {
    }

    /**
     * Lê de {@code in} um DNG (TIFF little-endian, mosaico 16 bits numa faixa única no fim) e grava em
     * {@code out}, desde a posição 0, o mesmo DNG com o mosaico comprimido.
     * false = formato inesperado ou não compensa (nesses casos nada foi gravado em {@code out}).
     */
    public static boolean compacta(FileChannel in, FileChannel out) throws IOException {
        long total = in.size();
        if (total < 1024 || total > Integer.MAX_VALUE) return false;
        int len = (int) total;
        byte[] topo = new byte[Math.min(len, 65536)];
        ler(in, 0, topo, topo.length);
        if (topo[0] != 'I' || topo[1] != 'I' || u16(topo, 2) != 42) return false;
        int sub = subIfd(topo, u32(topo, 4));
        if (sub < 0) return false;
        int w = valor(topo, sub, 256), h = valor(topo, sub, 257);
        int eComp = entrada(topo, sub, 259), eOff = entrada(topo, sub, 273);
        int eRows = entrada(topo, sub, 278), eBytes = entrada(topo, sub, 279);
        if (eComp < 0 || eOff < 0 || eRows < 0 || eBytes < 0) return false;
        if (valor(topo, sub, 258) != 16 || valor(topo, sub, 259) != 1 || valor(topo, sub, 262) != 32803) return false;
        if (u16(topo, eComp + 2) != 3) return false;
        if (u32(topo, eOff + 4) != 1 || u32(topo, eBytes + 4) != 1 || u16(topo, eBytes + 2) != 4) return false;
        int ini = valor(topo, sub, 273), bytes = valor(topo, sub, 279), rows = valor(topo, sub, 278);
        if (w < 4 || h < 2 || (w & 1) != 0 || w > 65534 || h > 65535 || rows < h) return false;
        if (ini <= 0 || ini > 16000000 || (long) w * h * 2 != bytes || (long) ini + bytes != len) return false;

        // 1a passagem: histograma das categorias
        final int lb = w * 2;
        byte[] linha = new byte[lb], acima = new byte[lb];
        int[] freq = new int[17];
        for (int y = 0; y < h; y++) {
            ler(in, ini + (long) y * lb, linha, lb);
            for (int x = 0; x < w; x++) freq[categoria(diferenca(linha, acima, x, y))]++;
            byte[] t = acima;
            acima = linha;
            linha = t;
        }
        int[] bits = new int[33], vals = new int[17];
        int nVals = tabela(freq, bits, vals);
        int[] codigo = new int[17], tam = new int[17];
        for (int l = 1, c = 0, k = 0; l <= 16; l++, c <<= 1) {
            for (int i = 0; i < bits[l]; i++, k++, c++) {
                codigo[vals[k]] = c;
                tam[vals[k]] = l;
            }
        }
        long nBits = 0;
        for (int c = 0; c < 17; c++) nBits += (long) freq[c] * (tam[c] + (c < 16 ? c : 0));
        if (nBits / 8 > bytes * 9L / 10) return false; // ganho pequeno: fica o original

        // cabeçalho do DNG (tudo antes do mosaico), já marcando Compression=7
        byte[] cab = new byte[ini];
        ler(in, 0, cab, ini);
        le16(cab, eComp + 8, 7);
        out.position(0);
        gravar(out, cab, ini);

        byte[] z = new byte[1 << 16];
        int p = 0;
        p = marca(z, p, 0xD8);
        p = marca(z, p, 0xC4);
        p = be16(z, p, 2 + 1 + 16 + nVals);
        z[p++] = 0;
        for (int l = 1; l <= 16; l++) z[p++] = (byte) bits[l];
        for (int i = 0; i < nVals; i++) z[p++] = (byte) vals[i];
        p = marca(z, p, 0xC3);
        p = be16(z, p, 14);
        z[p++] = 16;
        p = be16(z, p, h);
        p = be16(z, p, w / 2);
        z[p++] = 2;
        for (int c = 0; c < 2; c++) {
            z[p++] = (byte) c;
            z[p++] = 0x11;
            z[p++] = 0;
        }
        p = marca(z, p, 0xDA);
        p = be16(z, p, 10);
        z[p++] = 2;
        for (int c = 0; c < 2; c++) {
            z[p++] = (byte) c;
            z[p++] = 0;
        }
        z[p++] = 1; // preditor: vizinho da mesma cor à esquerda
        z[p++] = 0;
        z[p++] = 0;

        // 2a passagem: codificar
        long acc = 0, fluxo = 0;
        int n = 0;
        for (int y = 0; y < h; y++) {
            ler(in, ini + (long) y * lb, linha, lb);
            for (int x = 0; x < w; x++) {
                int df = diferenca(linha, acima, x, y);
                int cat = categoria(df);
                acc = (acc << tam[cat]) | codigo[cat];
                n += tam[cat];
                if (cat > 0 && cat < 16) {
                    int extra = (df < 0 ? df - 1 : df) & ((1 << cat) - 1);
                    acc = (acc << cat) | extra;
                    n += cat;
                }
                while (n >= 8) {
                    n -= 8;
                    int b = (int) (acc >>> n) & 0xFF;
                    z[p++] = (byte) b;
                    if (b == 0xFF) z[p++] = 0;
                }
                if (p > z.length - 32) {
                    gravar(out, z, p);
                    fluxo += p;
                    p = 0;
                }
            }
            byte[] t = acima;
            acima = linha;
            linha = t;
        }
        if (n > 0) {
            int b = (int) ((acc << (8 - n)) | ((1 << (8 - n)) - 1)) & 0xFF;
            z[p++] = (byte) b;
            if (b == 0xFF) z[p++] = 0;
        }
        p = marca(z, p, 0xD9);
        gravar(out, z, p);
        fluxo += p;

        byte[] quanto = new byte[4];
        le32(quanto, 0, (int) fluxo);
        ByteBuffer q = ByteBuffer.wrap(quanto);
        while (q.hasRemaining()) out.write(q, eBytes + 8 + q.position());
        out.truncate(ini + fluxo);
        return true;
    }

    private static void ler(FileChannel in, long de, byte[] d, int n) throws IOException {
        ByteBuffer b = ByteBuffer.wrap(d, 0, n);
        while (b.hasRemaining()) {
            if (in.read(b, de + b.position()) < 0) throw new IOException("arquivo acabou antes da hora");
        }
    }

    private static void gravar(FileChannel out, byte[] d, int n) throws IOException {
        ByteBuffer b = ByteBuffer.wrap(d, 0, n);
        while (b.hasRemaining()) out.write(b);
    }

    /** Diferença para o preditor, módulo 65536, em -32768..32767. */
    private static int diferenca(byte[] linha, byte[] acima, int x, int y) {
        int v = u16(linha, x * 2);
        int p = x >= 2 ? u16(linha, (x - 2) * 2) : y > 0 ? u16(acima, x * 2) : 32768;
        return (short) (v - p);
    }

    private static int categoria(int df) {
        return df == -32768 ? 16 : 32 - Integer.numberOfLeadingZeros(df < 0 ? -df : df);
    }

    /** Tabela de Huffman ótima com no máximo 16 bits (ITU T.81, anexo K.2). Devolve o número de símbolos. */
    private static int tabela(int[] freq, int[] bits, int[] vals) {
        long[] f = new long[18];
        int[] tam = new int[18], outro = new int[18];
        for (int i = 0; i < 17; i++) f[i] = freq[i];
        f[17] = 1; // reserva o código só de uns
        java.util.Arrays.fill(outro, -1);
        for (;;) {
            int a = -1, b = -1;
            for (int i = 0; i < 18; i++) if (f[i] > 0 && (a < 0 || f[i] <= f[a])) a = i;
            for (int i = 0; i < 18; i++) if (i != a && f[i] > 0 && (b < 0 || f[i] <= f[b])) b = i;
            if (b < 0) break;
            f[a] += f[b];
            f[b] = 0;
            tam[a]++;
            while (outro[a] >= 0) {
                a = outro[a];
                tam[a]++;
            }
            outro[a] = b;
            tam[b]++;
            while (outro[b] >= 0) {
                b = outro[b];
                tam[b]++;
            }
        }
        for (int i = 0; i < 18; i++) if (tam[i] > 0) bits[tam[i]]++;
        for (int i = 32; i > 16; i--) {
            while (bits[i] > 0) {
                int j = i - 2;
                while (bits[j] == 0) j--;
                bits[i] -= 2;
                bits[i - 1]++;
                bits[j + 1] += 2;
                bits[j]--;
            }
        }
        int i = 16;
        while (bits[i] == 0) i--;
        bits[i]--;
        int k = 0;
        for (int l = 1; l <= 32; l++) for (int s = 0; s < 17; s++) if (tam[s] == l) vals[k++] = s;
        return k;
    }

    private static int subIfd(byte[] d, int ifd0) {
        int e = entrada(d, ifd0, 330);
        if (e < 0 || u32(d, e + 4) != 1) return -1;
        return u32(d, e + 8);
    }

    private static int entrada(byte[] d, int ifd, int tag) {
        if (ifd <= 0 || ifd > d.length - 2) return -1;
        int n = u16(d, ifd);
        if (ifd + 2 + n * 12L > d.length) return -1;
        for (int i = 0; i < n; i++) if (u16(d, ifd + 2 + i * 12) == tag) return ifd + 2 + i * 12;
        return -1;
    }

    /** Primeiro valor de uma etiqueta SHORT ou LONG que cabe na própria entrada; -1 se não houver. */
    private static int valor(byte[] d, int ifd, int tag) {
        int e = entrada(d, ifd, tag);
        if (e < 0) return -1;
        int tipo = u16(d, e + 2);
        if (tipo == 3 && u32(d, e + 4) <= 2) return u16(d, e + 8);
        if (tipo == 4 && u32(d, e + 4) == 1) return u32(d, e + 8);
        return -1;
    }

    private static int u16(byte[] d, int o) {
        return (d[o] & 0xFF) | (d[o + 1] & 0xFF) << 8;
    }

    private static int u32(byte[] d, int o) {
        return u16(d, o) | u16(d, o + 2) << 16;
    }

    private static void le16(byte[] d, int o, int v) {
        d[o] = (byte) v;
        d[o + 1] = (byte) (v >>> 8);
    }

    private static void le32(byte[] d, int o, int v) {
        le16(d, o, v);
        le16(d, o + 2, v >>> 16);
    }

    private static int be16(byte[] d, int o, int v) {
        d[o] = (byte) (v >>> 8);
        d[o + 1] = (byte) v;
        return o + 2;
    }

    private static int marca(byte[] d, int o, int m) {
        d[o] = (byte) 0xFF;
        d[o + 1] = (byte) m;
        return o + 2;
    }
}
