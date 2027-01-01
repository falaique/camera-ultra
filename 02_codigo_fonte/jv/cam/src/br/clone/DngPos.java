package br.clone;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.WritableByteChannel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Acabamento do DNG do android.hardware.camera2.DngCreator (bracketing): autor e direitos, focal em 35 mm e mosaico em
 * JPEG sem perdas (Ljpeg). O TIFF e lido inteiro e remontado do zero, entao nenhum offset antigo sobra.
 * Qualquer coisa inesperada devolve null e quem chamou grava o original. Sem nada de Android: testavel no PC.
 */
public final class DngPos {
    private DngPos() {
    }

    private static final int ARTIST = 315, COPYRIGHT = 33432, FOCAL = 37386, FOCAL35 = 0xA405, EXIF = 34665, SUBIFDS = 330;
    private static final int[] TAMANHO = {0, 1, 1, 2, 4, 8, 1, 1, 2, 4, 8, 4, 8};

    static final class Valor {
        int tipo, n;
        byte[] d;

        Valor(int tipo, int n, byte[] d) {
            this.tipo = tipo;
            this.n = n;
            this.d = d;
        }
    }

    /** Pedaco de imagem: um trecho de um vetor. */
    static final class Trecho {
        final byte[] d;
        final int de, n;

        Trecho(byte[] d, int de, int n) {
            this.d = d;
            this.de = de;
            this.n = n;
        }
    }

    static final class Ifd {
        final TreeMap<Integer, Valor> entradas = new TreeMap<Integer, Valor>();
        final TreeMap<Integer, List<Ifd>> filhos = new TreeMap<Integer, List<Ifd>>();
        Ifd proximo;
        int tagBlocos; // 273 ou 324; 0 = sem imagem
        Trecho[] blocos;
        int em;
    }

    /**
     * autor/direitos = texto ASCII terminado em zero (null = nao gravar), f35 em mm (0 = nao gravar).
     * Devolve o DNG novo, ou null se nada mudou ou se algo saiu do esperado.
     */
    public static byte[] processa(byte[] dng, byte[] autor, byte[] direitos, int f35, boolean comprimir) {
        try {
            if (dng == null || dng.length < 16 || dng[0] != 'I' || dng[1] != 'I' || u16(dng, 2) != 42) return null;
            List<Ifd> todos = new ArrayList<Ifd>();
            Ifd raiz = ler(dng, u32(dng, 4), 0, new ArrayList<Integer>(), todos);
            boolean mudou = false;
            if (autor != null && autor.length > 1) {
                raiz.entradas.put(ARTIST, new Valor(2, autor.length, autor));
                mudou = true;
            }
            if (direitos != null && direitos.length > 1) {
                raiz.entradas.put(COPYRIGHT, new Valor(2, direitos.length, direitos));
                mudou = true;
            }
            if (f35 > 0 && f35 <= 0xFFFF) {
                Ifd onde = null;
                for (Ifd i : todos) if (i.entradas.containsKey(FOCAL)) {
                    onde = i;
                    break;
                }
                if (onde == null) onde = raiz.filhos.containsKey(EXIF) ? raiz.filhos.get(EXIF).get(0) : raiz;
                onde.entradas.put(FOCAL35, new Valor(3, 1, new byte[] {(byte) f35, (byte) (f35 >>> 8)}));
                mudou = true;
            }
            if (comprimir) {
                for (Ifd i : todos) mudou |= comprime(i);
            }
            if (!mudou) return null;
            byte[] novo = montar(raiz, todos);
            // conferencia: o que saiu tem de se ler de novo, com tudo dentro do arquivo
            List<Ifd> depois = new ArrayList<Ifd>();
            ler(novo, u32(novo, 4), 0, new ArrayList<Integer>(), depois);
            if (depois.size() != todos.size()) return null;
            return novo;
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- recorte (35/46 mm do AEB)

    /** Recorte centrado pelo fator (>1): muda so o DefaultCrop do mosaico, que continua inteiro. null = nao mexeu. */
    public static byte[] recorta(byte[] dng, double fator) {
        try {
            if (!(fator > 1) || dng == null || dng.length < 16 || dng[0] != 'I' || dng[1] != 'I' || u16(dng, 2) != 42) return null;
            List<Ifd> todos = new ArrayList<Ifd>();
            Ifd raiz = ler(dng, u32(dng, 4), 0, new ArrayList<Integer>(), todos);
            for (Ifd i : todos) {
                if (um(i, 262, 0) != 32803) continue;
                long[] base = {um(i, 256, 0), um(i, 257, 0)}, origem = {0, 0};
                if (i.entradas.containsKey(50719) && i.entradas.containsKey(50720)) {
                    origem = medidas(i.entradas.get(50719));
                    base = medidas(i.entradas.get(50720));
                }
                byte[] o = new byte[8], t = new byte[8];
                for (int k = 0; k < 2; k++) {
                    long novo = 2 * Math.round(base[k] / fator / 2);
                    exige(novo >= 16 && novo <= base[k]);
                    le32(t, k * 4, (int) novo);
                    le32(o, k * 4, (int) (origem[k] + (base[k] - novo) / 4 * 2));
                }
                i.entradas.put(50719, new Valor(4, 2, o));
                i.entradas.put(50720, new Valor(4, 2, t));
                return montar(raiz, todos);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /** SHORT, LONG ou RATIONAL (par). */
    private static long[] medidas(Valor v) throws IOException {
        exige(v.n == 2);
        if (v.tipo != 5) return numeros(v);
        long[] r = new long[2];
        for (int k = 0; k < 2; k++) r[k] = Math.round((u32(v.d, k * 8) & 0xFFFFFFFFL) / (double) Math.max(1, u32(v.d, k * 8 + 4)));
        return r;
    }

    /** Janela cw x ch a partir de (x, y) de uma imagem de largura w. */
    public static int[] recortaPixels(int[] px, int w, int x, int y, int cw, int ch) {
        int[] r = new int[cw * ch];
        for (int l = 0; l < ch; l++) System.arraycopy(px, (y + l) * w + x, r, l * cw, cw);
        return r;
    }

    // ---------------------------------------------------------------- leitura

    static Ifd ler(byte[] d, int em, int nivel, List<Integer> vistos, List<Ifd> todos) throws IOException {
        exige(nivel <= 4 && todos.size() < 32 && em >= 8 && em <= d.length - 2 && !vistos.contains(em));
        vistos.add(em);
        int n = u16(d, em);
        exige(n >= 1 && n <= 512 && em + 2L + 12L * n + 4 <= d.length);
        Ifd ifd = new Ifd();
        todos.add(ifd);
        for (int k = 0; k < n; k++) {
            int e = em + 2 + 12 * k, tag = u16(d, e), tipo = u16(d, e + 2), quantos = u32(d, e + 4);
            // tags com enderecos escondidos, que a remontagem quebraria
            exige(tag != 37500 && tag != 50740 && tag != 513 && tag != 514 && tag != 288 && tag != 289
                    && (tag < 519 || tag > 521));
            exige(tipo >= 1 && tipo <= 12 && quantos >= 0 && quantos <= d.length);
            long bytes = (long) TAMANHO[tipo] * quantos;
            exige(bytes <= d.length);
            int onde = bytes <= 4 ? e + 8 : u32(d, e + 8);
            exige(onde >= 8 && onde + bytes <= d.length);
            exige(ifd.entradas.put(tag, new Valor(tipo, quantos, Arrays.copyOfRange(d, onde, (int) (onde + bytes)))) == null);
        }
        for (int tag : new int[] {SUBIFDS, EXIF, 34853, 40965}) {
            Valor v = ifd.entradas.get(tag);
            if (v == null) continue;
            exige(v.tipo == 4 && v.n >= 1 && v.n <= 8);
            List<Ifd> l = new ArrayList<Ifd>();
            for (int k = 0; k < v.n; k++) l.add(ler(d, u32(v.d, k * 4), nivel + 1, vistos, todos));
            ifd.filhos.put(tag, l);
        }
        boolean faixas = ifd.entradas.containsKey(273) || ifd.entradas.containsKey(279);
        boolean ladrilhos = ifd.entradas.containsKey(324) || ifd.entradas.containsKey(325);
        exige(!(faixas && ladrilhos));
        if (faixas || ladrilhos) {
            ifd.tagBlocos = faixas ? 273 : 324;
            long[] o = numeros(ifd.entradas.get(ifd.tagBlocos)), t = numeros(ifd.entradas.get(faixas ? 279 : 325));
            exige(o.length == t.length && o.length >= 1);
            ifd.blocos = new Trecho[o.length];
            long soma = 0;
            for (int k = 0; k < o.length; k++) {
                exige(o[k] >= 8 && t[k] > 0 && o[k] + t[k] <= d.length);
                soma += t[k];
                exige(soma <= d.length); // blocos sobrepostos estourariam o arquivo novo
                ifd.blocos[k] = new Trecho(d, (int) o[k], (int) t[k]);
            }
        }
        int prox = u32(d, em + 2 + 12 * n);
        if (prox != 0) ifd.proximo = ler(d, prox, nivel + 1, vistos, todos);
        return ifd;
    }

    /** SHORT ou LONG. */
    static long[] numeros(Valor v) throws IOException {
        exige(v != null && (v.tipo == 3 || v.tipo == 4));
        long[] r = new long[v.n];
        for (int k = 0; k < v.n; k++) r[k] = v.tipo == 3 ? u16(v.d, k * 2) : u32(v.d, k * 4) & 0xFFFFFFFFL;
        return r;
    }

    static long um(Ifd i, int tag, long falta) throws IOException {
        Valor v = i.entradas.get(tag);
        if (v == null) return falta;
        long[] r = numeros(v);
        exige(r.length == 1);
        return r[0];
    }

    // ---------------------------------------------------------------- compressao

    /** Mosaico CFA 16 bits sem compressao vira uma faixa unica LJPEG. false = ficou como estava. */
    private static boolean comprime(Ifd i) throws IOException {
        if (i.tagBlocos != 273 || um(i, 262, -1) != 32803) return false;
        if (um(i, 259, 1) != 1 || um(i, 258, -1) != 16 || um(i, 277, 1) != 1 || um(i, 317, 1) != 1 || um(i, 266, 1) != 1) return false;
        long w = um(i, 256, -1), h = um(i, 257, -1), porFaixa = Math.min(um(i, 278, h), h);
        if (w < 4 || h < 2 || (w & 1) != 0 || w > 65534 || h > 65535 || porFaixa < 1) return false;
        if (i.blocos.length != (h + porFaixa - 1) / porFaixa) return false;
        for (int k = 0; k < i.blocos.length; k++) {
            if (i.blocos[k].n != Math.min(porFaixa, h - k * porFaixa) * w * 2) return false;
        }
        // Ljpeg.compacta le um DNG minimo (cabecalho + mosaico no fim): monta-se so o cabecalho, o mosaico nao e copiado
        int[][] e = {{254, 4, 0}, {256, 4, (int) w}, {257, 4, (int) h}, {258, 3, 16}, {259, 3, 1}, {262, 3, 32803},
                {273, 4, 0}, {278, 4, (int) h}, {279, 4, (int) (w * h * 2)}};
        int sub = 8 + 2 + 12 + 4, ini = Math.max(1024, sub + 2 + 12 * e.length + 4);
        byte[] cab = new byte[ini];
        cab[0] = 'I';
        cab[1] = 'I';
        le16(cab, 2, 42);
        le32(cab, 4, 8);
        le16(cab, 8, 1);
        entrada(cab, 10, SUBIFDS, 4, 1, sub);
        le16(cab, sub, e.length);
        for (int k = 0; k < e.length; k++) entrada(cab, sub + 2 + 12 * k, e[k][0], e[k][1], 1, e[k][0] == 273 ? ini : e[k][2]);
        Trecho[] tudo = new Trecho[i.blocos.length + 1];
        tudo[0] = new Trecho(cab, 0, ini);
        System.arraycopy(i.blocos, 0, tudo, 1, i.blocos.length);
        Memoria saida = new Memoria(null);
        if (!Ljpeg.compacta(new Memoria(tudo), saida)) return false;
        int tamanho = saida.total - ini;
        exige(tamanho > 4 && saida.d[ini] == (byte) 0xFF && saida.d[ini + 1] == (byte) 0xD8
                && saida.d[saida.total - 2] == (byte) 0xFF && saida.d[saida.total - 1] == (byte) 0xD9);
        i.blocos = new Trecho[] {new Trecho(saida.d, ini, tamanho)};
        i.entradas.put(259, new Valor(3, 1, new byte[] {7, 0}));
        i.entradas.put(278, longo((int) h));
        return true;
    }

    // ---------------------------------------------------------------- escrita

    static byte[] montar(Ifd raiz, List<Ifd> todos) throws IOException {
        for (Ifd i : todos) {
            if (i.blocos != null) { // os valores entram depois de saber as posicoes
                i.entradas.put(i.tagBlocos, new Valor(4, i.blocos.length, new byte[i.blocos.length * 4]));
                Valor t = new Valor(4, i.blocos.length, new byte[i.blocos.length * 4]);
                for (int k = 0; k < i.blocos.length; k++) le32(t.d, k * 4, i.blocos[k].n);
                i.entradas.put(i.tagBlocos == 273 ? 279 : 325, t);
            }
        }
        long p = 8;
        for (Ifd i : todos) {
            i.em = (int) p;
            p += 2 + 12L * i.entradas.size() + 4;
            for (Valor v : i.entradas.values()) if (v.d.length > 4) p += alinha(v.d.length);
            exige(p < 1 << 26);
        }
        for (Ifd i : todos) {
            if (i.blocos == null) continue;
            byte[] o = i.entradas.get(i.tagBlocos).d;
            for (int k = 0; k < i.blocos.length; k++) {
                le32(o, k * 4, (int) p);
                p += alinha(i.blocos[k].n);
                exige(p < 1 << 29);
            }
        }
        for (Ifd i : todos) {
            for (Map.Entry<Integer, List<Ifd>> f : i.filhos.entrySet()) {
                byte[] d = i.entradas.get(f.getKey()).d;
                for (int k = 0; k < f.getValue().size(); k++) le32(d, k * 4, f.getValue().get(k).em);
            }
        }
        byte[] out = new byte[(int) p];
        out[0] = 'I';
        out[1] = 'I';
        le16(out, 2, 42);
        le32(out, 4, raiz.em);
        for (Ifd i : todos) {
            int e = i.em, dados = i.em + 2 + 12 * i.entradas.size() + 4;
            le16(out, e, i.entradas.size());
            e += 2;
            for (Map.Entry<Integer, Valor> x : i.entradas.entrySet()) {
                Valor v = x.getValue();
                le16(out, e, x.getKey());
                le16(out, e + 2, v.tipo);
                le32(out, e + 4, v.n);
                if (v.d.length <= 4) System.arraycopy(v.d, 0, out, e + 8, v.d.length);
                else {
                    le32(out, e + 8, dados);
                    System.arraycopy(v.d, 0, out, dados, v.d.length);
                    dados += alinha(v.d.length);
                }
                e += 12;
            }
            le32(out, e, i.proximo == null ? 0 : i.proximo.em);
            if (i.blocos == null) continue;
            byte[] o = i.entradas.get(i.tagBlocos).d;
            for (int k = 0; k < i.blocos.length; k++) {
                System.arraycopy(i.blocos[k].d, i.blocos[k].de, out, u32(o, k * 4), i.blocos[k].n);
            }
        }
        return out;
    }

    private static int alinha(int n) {
        return (n + 3) & ~3;
    }

    static Valor longo(int v) {
        byte[] d = new byte[4];
        le32(d, 0, v);
        return new Valor(4, 1, d);
    }

    private static void entrada(byte[] d, int o, int tag, int tipo, int n, int v) {
        le16(d, o, tag);
        le16(d, o + 2, tipo);
        le32(d, o + 4, n);
        le32(d, o + 8, v); // SHORT: os dois bytes baixos vem primeiro
    }

    private static void exige(boolean ok) throws IOException {
        if (!ok) throw new IOException("DNG inesperado");
    }

    static int u16(byte[] d, int o) {
        return (d[o] & 0xFF) | (d[o + 1] & 0xFF) << 8;
    }

    static int u32(byte[] d, int o) {
        return u16(d, o) | u16(d, o + 2) << 16;
    }

    static void le16(byte[] d, int o, int v) {
        d[o] = (byte) v;
        d[o + 1] = (byte) (v >>> 8);
    }

    static void le32(byte[] d, int o, int v) {
        le16(d, o, v);
        le16(d, o + 2, v >>> 16);
    }

    /** O minimo de FileChannel que o Ljpeg.compacta usa: leitura de trechos emendados ou escrita num vetor que cresce. */
    private static final class Memoria extends FileChannel {
        private final Trecho[] trechos;
        byte[] d = new byte[0];
        int total;
        private long pos;

        Memoria(Trecho[] trechos) {
            this.trechos = trechos;
            if (trechos != null) for (Trecho t : trechos) total += t.n;
        }

        @Override
        public long size() {
            return total;
        }

        @Override
        public int read(ByteBuffer b, long de) {
            if (de >= total) return -1;
            long resto = de;
            for (Trecho t : trechos) {
                if (resto < t.n) {
                    int n = (int) Math.min(b.remaining(), t.n - resto);
                    b.put(t.d, t.de + (int) resto, n);
                    return n;
                }
                resto -= t.n;
            }
            return -1;
        }

        @Override
        public int write(ByteBuffer b, long em) throws IOException {
            int n = b.remaining();
            long fim = em + n;
            exige(em >= 0 && fim < 1 << 29);
            if (fim > d.length) d = Arrays.copyOf(d, (int) Math.max(fim, Math.min(1 << 29, d.length * 3L / 2 + (1 << 20))));
            b.get(d, (int) em, n);
            total = (int) Math.max(total, fim);
            return n;
        }

        @Override
        public int write(ByteBuffer b) throws IOException {
            int n = write(b, pos);
            pos += n;
            return n;
        }

        @Override
        public FileChannel position(long p) {
            pos = p;
            return this;
        }

        @Override
        public long position() {
            return pos;
        }

        @Override
        public FileChannel truncate(long n) {
            total = (int) Math.min(total, n);
            pos = Math.min(pos, n);
            return this;
        }

        @Override
        public int read(ByteBuffer b) {
            throw new UnsupportedOperationException();
        }

        @Override
        public long read(ByteBuffer[] b, int o, int n) {
            throw new UnsupportedOperationException();
        }

        @Override
        public long write(ByteBuffer[] b, int o, int n) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void force(boolean m) {
        }

        @Override
        public long transferTo(long p, long n, WritableByteChannel c) {
            throw new UnsupportedOperationException();
        }

        @Override
        public long transferFrom(ReadableByteChannel c, long p, long n) {
            throw new UnsupportedOperationException();
        }

        @Override
        public MappedByteBuffer map(MapMode m, long p, long n) {
            throw new UnsupportedOperationException();
        }

        @Override
        public FileLock lock(long p, long n, boolean s) {
            throw new UnsupportedOperationException();
        }

        @Override
        public FileLock tryLock(long p, long n, boolean s) {
            throw new UnsupportedOperationException();
        }

        @Override
        protected void implCloseChannel() {
        }
    }
}
