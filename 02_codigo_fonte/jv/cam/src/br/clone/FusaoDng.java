package br.clone;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.Deflater;

/**
 * Junta os DNG de um bracketing (mosaico 16 bits sem compressao, em faixas, mesmo enquadramento) num DNG de mosaico em
 * ponto flutuante de 16 bits, com os metadados do quadro de referencia e BaselineExposure ajustada.
 * Le os quadros em faixas: nunca ha mais de um arquivo inteiro na memoria. Sem nada de Android: testavel no PC.
 */
public final class FusaoDng {
    private FusaoDng() {
    }

    private static final int FOTOMETRICA = 262, CFA = 32803, BASELINE = 50730, RUIDO = 51041;
    /** tempo(s) x ISO da medicao da camera; 0 = o brilho e o do quadro de referencia (debug.clone.hdrbrilho=0). */
    public static volatile double medido;
    /** Grava no DNG o tom local do JPG (ProfileGainTableMap) e curva de perfil reta; false = sombras/realces no XMP. */
    public static volatile boolean mapa;
    /** Sugere reducao de ruido no XMP, calculada do perfil de ruido. */
    public static volatile boolean ruidoNoXmp = true;
    private static final int ZONAS_V = 24, ZONAS_H = 32, ENTRADAS = 513, MAPA = 52525, CURVA = 50940, PRETO_PADRAO = 51110;

    /** O que se le de cada quadro. */
    private static final class Info {
        int w, h, porFaixa, branco;
        long[] onde;
        float[] preto = new float[4];
        double tempo, iso;
        String mosaico; // padrao CFA e area ativa: tem de ser igual em todos
        byte[] cfa;
        double[] ruido; // NoiseProfile: pares (S, O), por cor ou um so
    }

    /** Quem sabe fazer JPEG (no aparelho, o Bitmap). */
    public interface Jpeg {
        byte[] jpeg(int[] argb, int w, int h) throws IOException;
    }

    public static byte[] funde(File[] arquivos, boolean comprimir, StringBuilder relato) throws IOException {
        return funde(arquivos, comprimir, relato, true, null, false);
    }

    /** alinhar = quadros tirados na mao; jpeg = grava previa no IFD0 (null = sem previa); ajustes = sombras e realces
     *  ja puxados no XMP. */
    public static byte[] funde(File[] arquivos, boolean comprimir, StringBuilder relato, boolean alinhar, Jpeg jpeg,
                               boolean ajustes) throws IOException {
        return funde(arquivos, comprimir, relato, alinhar, jpeg, ajustes, null);
    }

    /** cheio = posicao 0 recebe o revelador do JPG em tamanho cheio (null = sem JPG). */
    static byte[] funde(File[] arquivos, boolean comprimir, StringBuilder relato, boolean alinhar, Jpeg jpeg,
                        boolean ajustes, FusaoJpg[] cheio) throws IOException {
        int n = arquivos.length;
        exige(n >= 2 && n <= 32, "quantidade de quadros");
        final Info[] info = new Info[n];
        final RandomAccessFile[] aberto = new RandomAccessFile[n];
        try {
            FusaoCalc.Quadro[] q = new FusaoCalc.Quadro[n];
            for (int i = 0; i < n; i++) {
                info[i] = analisa(tudo(arquivos[i]));
                exige(info[i].w == info[0].w && info[i].h == info[0].h && info[i].mosaico.equals(info[0].mosaico),
                        "quadros de tamanho ou mosaico diferentes");
                aberto[i] = new RandomAccessFile(arquivos[i], "r");
                q[i] = new FusaoCalc.Quadro(fonte(aberto[i], info[i]), info[i].preto, info[i].branco, info[i].tempo, info[i].iso);
                double[] np = info[i].ruido;
                if (np != null) {
                    q[i].ruidoS = np[verde(np)];
                    q[i].ruidoO = np[verde(np) + 1];
                }
            }
            final int w = info[0].w, h = info[0].h;
            if (alinhar) {
                FusaoAlinha.Resultado a = FusaoAlinha.alinha(q, w, h);
                q = a.quadros;
                for (int i = 0; relato != null && i < n; i++) {
                    relato.append("quadro ").append(i).append(" movimento ").append(Math.round(a.movimento[i][0] * 10) / 10.0)
                            .append(',').append(Math.round(a.movimento[i][1] * 10) / 10.0).append(" px, giro ")
                            .append(Math.round(Math.toDegrees(a.movimento[i][2]) * 100) / 100.0).append(" graus, ")
                            .append(a.blocos[i]).append(" blocos; ");
                }
            }
            final Escritor escritor = new Escritor(w, h, comprimir);
            final FusaoPrevia previa = jpeg == null ? null : new FusaoPrevia(w, h);
            final int[] cor = new int[4];
            final FusaoJpg revela = cheio == null ? null : new FusaoJpg(w, h);
            if (cheio != null) cheio[0] = revela;
            if (previa != null || revela != null) {
                exige(info[0].cfa != null && info[0].cfa.length == 4, "previa: padrao de cor"); for (int k = 0; k < 4; k++) cor[k] = info[0].cfa[k] % 3;
            }
            try {
            FusaoCalc.Resultado r = FusaoCalc.funde(q, w, h, (y, linhas, valores) -> {
                escritor.linhas(y, linhas, valores);
                if (previa != null) previa.linhas(y, linhas, valores, w, cor);
                if (revela != null) revela.linhas(y, linhas, valores);
            });
            if (relato != null) {
                for (int i = 0; i < n; i++) relato.append("mudou ").append(i).append(": ").append(Math.round(r.mudou[i] * 1000) / 10.0).append("%, ");
                relato.append("referencia ").append(r.referencia).append(", pico ").append(r.pico).append(", exposicoes medidas ")
                        .append(Arrays.toString(r.relativa)).append(", do EXIF ").append(Arrays.toString(r.informada));
            }
            // referencia mais escura que a medicao (ex.: 3 quadros, -3 EV): so o brilho sobe; os dados do DNG nao mudam
            double daRef = q[r.referencia].tempo * q[r.referencia].iso;
            double sobe = medido > daRef && daRef > 0 ? Math.log(medido / daRef) / Math.log(2) : 0;
            if (relato != null && sobe > 0) relato.append(", brilho +").append(Math.round(sobe * 10) / 10.0).append(" EV");
            return monta(tudo(arquivos[r.referencia]), escritor.faixas(), comprimir, r, previa, cor, jpeg, ajustes, revela, sobe);
            } finally {
                escritor.fecha();
            }
        } finally {
            for (RandomAccessFile f : aberto) {
                if (f != null) f.close();
            }
        }
    }

    // ---------------------------------------------------------------- leitura

    private static byte[] tudo(File f) throws IOException {
        long t = f.length();
        exige(t > 16 && t < 1 << 29, "tamanho do arquivo");
        byte[] d = new byte[(int) t];
        RandomAccessFile r = new RandomAccessFile(f, "r");
        try {
            r.readFully(d);
        } finally {
            r.close();
        }
        exige(d[0] == 'I' && d[1] == 'I' && DngPos.u16(d, 2) == 42, "nao e TIFF little-endian");
        return d;
    }

    private static DngPos.Ifd cru(List<DngPos.Ifd> todos) throws IOException {
        DngPos.Ifd achado = null;
        for (DngPos.Ifd i : todos) {
            DngPos.Valor v = i.entradas.get(FOTOMETRICA);
            if (v != null && v.tipo == 3 && DngPos.u16(v.d, 0) == CFA) {
                exige(achado == null, "mais de um mosaico");
                achado = i;
            }
        }
        exige(achado != null, "sem mosaico CFA");
        return achado;
    }

    private static Info analisa(byte[] d) throws IOException {
        List<DngPos.Ifd> todos = new ArrayList<DngPos.Ifd>();
        DngPos.ler(d, DngPos.u32(d, 4), 0, new ArrayList<Integer>(), todos);
        DngPos.Ifd i = cru(todos);
        Info x = new Info();
        x.w = (int) DngPos.um(i, 256, -1);
        x.h = (int) DngPos.um(i, 257, -1);
        exige(x.w >= 8 && x.h >= 8 && x.w <= 65534 && x.h <= 65534, "medidas");
        exige(DngPos.um(i, 259, 1) == 1 && DngPos.um(i, 258, -1) == 16 && DngPos.um(i, 277, 1) == 1 && i.tagBlocos == 273,
                "mosaico precisa ser de 16 bits, sem compressao, em faixas");
        exige(!i.entradas.containsKey(50712) && !i.entradas.containsKey(50715) && !i.entradas.containsKey(50716),
                "linearizacao ou preto por linha nao tratados");
        x.porFaixa = (int) Math.min(DngPos.um(i, 278, x.h), x.h);
        exige(x.porFaixa >= 1 && i.blocos.length == (x.h + x.porFaixa - 1) / x.porFaixa, "faixas");
        x.onde = new long[i.blocos.length];
        for (int k = 0; k < i.blocos.length; k++) {
            exige(i.blocos[k].n == (long) Math.min(x.porFaixa, x.h - k * x.porFaixa) * x.w * 2, "tamanho de faixa");
            x.onde[k] = i.blocos[k].de;
        }
        // preto: valores na ordem da repeticao, a partir do canto da area ativa
        int topo = 0, esquerda = 0;
        DngPos.Valor area = i.entradas.get(50829);
        if (area != null) {
            double[] a = reais(area);
            exige(a.length == 4, "area ativa");
            topo = (int) a[0];
            esquerda = (int) a[1];
        }
        int linhas = 1, colunas = 1;
        if (i.entradas.containsKey(50713)) {
            double[] r = reais(i.entradas.get(50713));
            exige(r.length == 2, "repeticao do preto");
            linhas = (int) r[0];
            colunas = (int) r[1];
            exige((linhas == 1 || linhas == 2) && (colunas == 1 || colunas == 2), "repeticao do preto");
        }
        if (i.entradas.containsKey(50714)) {
            double[] p = reais(i.entradas.get(50714));
            exige(p.length == linhas * colunas, "preto");
            for (int y = 0; y < 2; y++) {
                for (int c = 0; c < 2; c++) {
                    x.preto[y * 2 + c] = (float) p[(Math.abs(y - topo) % linhas) * colunas + Math.abs(c - esquerda) % colunas];
                }
            }
        }
        x.branco = i.entradas.containsKey(50717) ? (int) reais(i.entradas.get(50717))[0] : 65535;
        for (DngPos.Ifd o : todos) {
            if (x.tempo <= 0 && o.entradas.containsKey(33434)) x.tempo = reais(o.entradas.get(33434))[0];
            if (x.iso <= 0 && o.entradas.containsKey(34855)) x.iso = reais(o.entradas.get(34855))[0];
            DngPos.Valor np = o.entradas.get(RUIDO);
            if (x.ruido == null && np != null && np.tipo == 12 && np.n >= 2 && np.n % 2 == 0) x.ruido = reais(np);
        }
        exige(x.tempo > 0 && x.iso > 0, "sem tempo de exposicao ou ISO no EXIF");
        DngPos.Valor padrao = i.entradas.get(33422);
        x.cfa = padrao == null ? null : padrao.d;
        x.mosaico = (padrao == null ? "" : Arrays.toString(padrao.d)) + " " + topo + " " + esquerda;
        return x;
    }

    /** Posicao do par (S, O) do verde: o segundo quando ha um por cor. */
    private static int verde(double[] perfil) {
        return perfil.length >= 6 ? 2 : 0;
    }

    /** BYTE, SHORT, LONG, RATIONAL, SRATIONAL ou DOUBLE como double. */
    private static double[] reaisOu(DngPos.Ifd i, int tag) throws IOException {
        DngPos.Valor v = i.entradas.get(tag);
        return v == null ? null : reais(v);
    }

    private static int inteiro(DngPos.Ifd i, int tag) throws IOException {
        DngPos.Valor v = i.entradas.get(tag);
        return v == null ? 0 : (int) reais(v)[0];
    }

    private static double[] reais(DngPos.Valor v) throws IOException {
        double[] r = new double[v.n];
        for (int k = 0; k < v.n; k++) {
            if (v.tipo == 1) r[k] = v.d[k] & 0xFF;
            else if (v.tipo == 3) r[k] = DngPos.u16(v.d, k * 2);
            else if (v.tipo == 4) r[k] = DngPos.u32(v.d, k * 4) & 0xFFFFFFFFL;
            else if (v.tipo == 5 || v.tipo == 10) {
                long a = DngPos.u32(v.d, k * 8), b = DngPos.u32(v.d, k * 8 + 4);
                if (v.tipo == 5) {
                    a &= 0xFFFFFFFFL;
                    b &= 0xFFFFFFFFL;
                }
                exige(b != 0, "racional com zero");
                r[k] = (double) a / b;
            } else if (v.tipo == 12) {
                long bits = (DngPos.u32(v.d, k * 8) & 0xFFFFFFFFL) | (long) DngPos.u32(v.d, k * 8 + 4) << 32;
                r[k] = Double.longBitsToDouble(bits);
            } else exige(false, "tipo de etiqueta");
        }
        return r;
    }

    private static FusaoCalc.Fonte fonte(final RandomAccessFile f, final Info x) {
        return new FusaoCalc.Fonte() {
            private byte[] bytes = new byte[0];

            @Override
            public void le(int y, int n, short[] destino) throws IOException {
                if (bytes.length < x.w * 2) bytes = new byte[x.w * 2];
                for (int l = 0; l < n; l++) {
                    int linha = y + l, faixa = linha / x.porFaixa;
                    f.seek(x.onde[faixa] + (long) (linha - faixa * x.porFaixa) * x.w * 2);
                    f.readFully(bytes, 0, x.w * 2);
                    for (int c = 0; c < x.w; c++) destino[l * x.w + c] = (short) ((bytes[2 * c] & 0xFF) | bytes[2 * c + 1] << 8);
                }
            }
        };
    }

    // ---------------------------------------------------------------- escrita

    /** Cada faixa do calculo vira uma faixa do arquivo: meio float, com preditor e Deflate se pedido. */
    private static final class Escritor implements FusaoCalc.Saida {
        private final List<java.util.concurrent.Future<byte[]>> pendentes = new ArrayList<java.util.concurrent.Future<byte[]>>();
        private final java.util.concurrent.ExecutorService fundo = java.util.concurrent.Executors.newFixedThreadPool(2);
        private final int w;
        private final boolean comprimir;

        Escritor(int w, int h, boolean comprimir) {
            this.w = w;
            this.comprimir = comprimir;
        }

        @Override
        public void linhas(int y, int n, float[] valores) {
            final byte[] d = new byte[w * n * 2];
            for (int l = 0; l < n; l++) {
                int base = l * w * 2;
                for (int c = 0; c < w; c++) {
                    int m = meio(valores[l * w + c]);
                    if (comprimir) { // preditor 34894: primeiro os bytes altos da linha, depois os baixos
                        d[base + c] = (byte) (m >>> 8);
                        d[base + w + c] = (byte) m;
                    } else {
                        d[base + 2 * c] = (byte) m;
                        d[base + 2 * c + 1] = (byte) (m >>> 8);
                    }
                }
                if (comprimir) {
                    for (int k = base + 2 * w - 1; k >= base + 2; k--) d[k] -= d[k - 2];
                }
            }
            // o Deflate corre em paralelo com a fusao da faixa seguinte; a ordem vem da lista
            pendentes.add(fundo.submit(new java.util.concurrent.Callable<byte[]>() {
                @Override
                public byte[] call() {
                    return comprimir ? esvazia(d) : d;
                }
            }));
        }

        /** Faixas prontas, na ordem; encerra as threads. */
        List<byte[]> faixas() throws IOException {
            List<byte[]> r = new ArrayList<byte[]>();
            try {
                for (java.util.concurrent.Future<byte[]> f : pendentes) r.add(f.get());
            } catch (Exception e) {
                throw new IOException("deflate: " + e);
            } finally {
                fecha();
            }
            return r;
        }

        void fecha() {
            fundo.shutdown();
        }

        private static byte[] esvazia(byte[] d) {
            Deflater z = new Deflater(4);
            try {
                z.setInput(d);
                z.finish();
                ByteArrayOutputStream s = new ByteArrayOutputStream(d.length / 2);
                byte[] b = new byte[1 << 15];
                while (!z.finished()) s.write(b, 0, z.deflate(b));
                return s.toByteArray();
            } finally {
                z.end();
            }
        }
    }

    /** float para meio float (IEEE 754 de 16 bits), com arredondamento. */
    static int meio(float f) {
        int b = Float.floatToIntBits(f);
        int sinal = (b >>> 16) & 0x8000, e = ((b >>> 23) & 0xFF) - 112, m = b & 0x7FFFFF;
        if (e >= 31) return sinal | 0x7C00;
        if (e <= 0) {
            if (e < -10) return sinal;
            m |= 0x800000;
            int desloca = 14 - e;
            return sinal | ((m >> desloca) + ((m >> (desloca - 1)) & 1));
        }
        return sinal | (((e << 10) | (m >> 13)) + ((m >> 12) & 1));
    }

    private static byte[] monta(byte[] ref, List<byte[]> faixas, boolean comprimir, FusaoCalc.Resultado res,
                                FusaoPrevia previa, int[] cor, Jpeg jpeg, boolean ajustes, FusaoJpg revela, double sobe) throws IOException {
        final double pico = res.pico;
        List<DngPos.Ifd> todos = new ArrayList<DngPos.Ifd>();
        DngPos.Ifd raiz = DngPos.ler(ref, DngPos.u32(ref, 4), 0, new ArrayList<Integer>(), todos);
        DngPos.Ifd i = cru(todos);
        i.blocos = new DngPos.Trecho[faixas.size()];
        for (int k = 0; k < i.blocos.length; k++) i.blocos[k] = new DngPos.Trecho(faixas.get(k), 0, faixas.get(k).length);
        i.entradas.put(258, curtos(16));
        i.entradas.put(259, curtos(comprimir ? 8 : 1));
        i.entradas.put(278, DngPos.longo(FusaoCalc.BANDA));
        i.entradas.put(339, curtos(3)); // ponto flutuante
        if (comprimir) i.entradas.put(317, curtos(34894));
        else i.entradas.remove(317);
        i.entradas.put(50713, curtos(2, 2));
        i.entradas.put(50714, curtos(0, 0, 0, 0));
        i.entradas.put(50717, DngPos.longo(1));
        i.entradas.remove(50830); // area mascarada: o preto agora e zero
        i.entradas.remove(51008); // OpcodeList1 vale para os valores do sensor, que ja nao existem

        double ruidoS = Double.NaN, ruidoO = 0; // perfil do verde na escala da referencia, para o XMP
        DngPos.Ifd comBase = raiz;
        for (DngPos.Ifd o : todos) {
            o.entradas.remove(50972); // resumos dos dados antigos
            o.entradas.remove(51111);
            if (o.entradas.containsKey(BASELINE)) comBase = o;
            DngPos.Valor r = o.entradas.get(RUIDO);
            if (r != null && r.tipo == 12 && r.n >= 2 && r.n % 2 == 0) { // var = S*x + O, x normalizado
                double[] v = reais(r), novo = new double[v.length];
                int g = verde(v);
                for (int k = 0; k < v.length; k += 2) {
                    if (Double.isNaN(res.ruidoS) || !(v[g] > 0)) { // sem medida: so a escala (x passou a valer x/pico)
                        novo[k] = v[k] / pico;
                        novo[k + 1] = v[k + 1] / (pico * pico);
                    } else { // o ruido medido na fusao, mantida a proporcao entre as cores
                        double cs = v[k] / v[g];
                        novo[k] = res.ruidoS * cs;
                        novo[k + 1] = res.ruidoO * (v[g + 1] > 0 ? v[k + 1] / v[g + 1] : cs);
                    }
                }
                byte[] d = new byte[v.length * 8];
                for (int k = 0; k < v.length; k++) {
                    long bits = Double.doubleToLongBits(novo[k]);
                    DngPos.le32(d, k * 8, (int) bits);
                    DngPos.le32(d, k * 8 + 4, (int) (bits >>> 32));
                }
                if (v[g] > 0) {
                    ruidoS = novo[g] * pico;
                    ruidoO = novo[g + 1] * pico * pico;
                }
                o.entradas.put(RUIDO, new DngPos.Valor(12, v.length, d));
            }
        }
        double base = comBase.entradas.containsKey(BASELINE) ? reais(comBase.entradas.get(BASELINE))[0] : 0;
        byte[] racional = new byte[8];
        DngPos.le32(racional, 0, (int) Math.round((base + Math.log(pico) / Math.log(2) + sobe) * 10000));
        DngPos.le32(racional, 4, 10000);
        comBase.entradas.put(BASELINE, new DngPos.Valor(10, 1, racional));
        raiz.entradas.put(50706, new DngPos.Valor(1, 4, new byte[] {1, 4, 0, 0}));
        raiz.entradas.put(50707, new DngPos.Valor(1, 4, new byte[] {1, 4, 0, 0}));
        raiz.entradas.put(50936, ascii("Camera Ultra HDR"));
        raiz.entradas.put(50941, DngPos.longo(0)); // perfil embutido: pode copiar
        String xmp = ruidoNoXmp ? FusaoXmp.comRuido(XMP, ruidoS, ruidoO) : XMP;
        if (ajustes) ajustes(raiz, xmp);
        if (previa != null || revela != null) {
            double[] neutro = raiz.entradas.containsKey(50728) ? reais(raiz.entradas.get(50728)) : new double[] {1, 1, 1};
            double[] frente = FusaoPrevia.matrizFrente(neutro, reaisOu(raiz, 50721), reaisOu(raiz, 50722), reaisOu(raiz, 50964),
                    reaisOu(raiz, 50965), inteiro(raiz, 50778), inteiro(raiz, 50779));
            DngPos.Valor op = i.entradas.get(51009);
            double total = Math.pow(2, base + Math.log(pico) / Math.log(2) + sobe);
            if (revela != null) { // antes de comPrevia, que muda o recorte de IFD
                DngPos.Valor origem = i.entradas.get(50719), tamanho = i.entradas.get(50720);
                FusaoPrevia.Tom tom = new FusaoPrevia.Tom(total, neutro, frente, op == null ? null : op.d, cor);
                double curto = 1; // exposicao do quadro mais escuro em relacao a referencia
                for (double e : res.relativa) curto = Math.min(curto, e);
                if (curto > 0) tom.satura = Math.max(1, 1 / (curto * pico));
                revela.prepara(tom, cor, origem == null ? null : reais(origem), tamanho == null ? null : reais(tamanho), true);
                if (mapa) {
                    byte[] m = FusaoMapa.monta(revela.zonas(ZONAS_V, ZONAS_H), ZONAS_V, ZONAS_H, ENTRADAS, total);
                    i.entradas.put(MAPA, new DngPos.Valor(7, m.length, m));
                    byte[] reta = new byte[16]; // (0,0) (1,1): o tom ja esta no mapa
                    DngPos.le32(reta, 8, Float.floatToIntBits(1f));
                    DngPos.le32(reta, 12, Float.floatToIntBits(1f));
                    raiz.entradas.put(CURVA, new DngPos.Valor(11, 4, reta));
                    if (ajustes) ajustes(raiz, xmp.replace(" crs:Shadows2012=\"+40\" crs:Highlights2012=\"-60\"", ""));
                    raiz.entradas.put(PRETO_PADRAO, DngPos.longo(1)); // sem preto automatico
                    raiz.entradas.put(50706, new DngPos.Valor(1, 4, new byte[] {1, 6, 0, 0}));
                }
            }
            if (previa == null) return DngPos.montar(raiz, todos);
            int[] pixels = previa.pinta(total, neutro, frente, op == null ? null : op.d, cor);
            int pw = previa.w, ph = previa.h;
            DngPos.Valor co = i.entradas.get(50719), ct = i.entradas.get(50720);
            if (co != null && ct != null) { // a previa sai no enquadramento do recorte (35/46 mm)
                double[] o = reais(co), t = reais(ct);
                int x = Math.max(0, Math.min(pw - 1, (int) (o[0] / 2))), y = Math.max(0, Math.min(ph - 1, (int) (o[1] / 2)));
                int cw = Math.max(1, Math.min(pw - x, (int) (t[0] / 2))), ch = Math.max(1, Math.min(ph - y, (int) (t[1] / 2)));
                pixels = DngPos.recortaPixels(pixels, pw, x, y, cw, ch);
                pw = cw;
                ph = ch;
            }
            byte[] j = jpeg.jpeg(pixels, pw, ph);
            exige(j != null && j.length > 4, "previa");
            comPrevia(raiz, i, todos, j, pw, ph);
        }
        return DngPos.montar(raiz, todos);
    }

    private static void ajustes(DngPos.Ifd raiz, String texto) throws IOException {
        byte[] x = texto.getBytes("UTF-8");
        raiz.entradas.put(700, new DngPos.Valor(1, x.length, x));
    }

    private static final String XMP = "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\">"
            + "<rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\"><rdf:Description rdf:about=\"\""
            + " xmlns:crs=\"http://ns.adobe.com/camera-raw-settings/1.0/\" crs:ProcessVersion=\"11.0\""
            + " crs:CameraProfile=\"Camera Ultra HDR\" crs:Shadows2012=\"+40\" crs:Highlights2012=\"-60\""
            + " crs:HasSettings=\"True\"/></rdf:RDF></x:xmpmeta>";

    /** Tags que descrevem a imagem: acompanham o mosaico quando o IFD0 passa a ser a previa. */
    private static final int[] DO_MOSAICO = {254, 256, 257, 258, 259, 262, 273, 277, 278, 279, 284, 317, 339, 33421, 33422,
            50710, 50711, 50713, 50714, 50717, 50718, 50719, 50720, 50829, 51009, 51022, 52525};

    private static void comPrevia(DngPos.Ifd raiz, DngPos.Ifd imagem, List<DngPos.Ifd> todos, byte[] j, int w, int h)
            throws IOException {
        exige(imagem == raiz && !raiz.filhos.containsKey(330), "previa: esperado o mosaico no IFD0");
        DngPos.Ifd cru = new DngPos.Ifd();
        for (int tag : DO_MOSAICO) {
            DngPos.Valor v = raiz.entradas.remove(tag);
            if (v != null) cru.entradas.put(tag, v);
        }
        cru.tagBlocos = raiz.tagBlocos;
        cru.blocos = raiz.blocos;
        raiz.tagBlocos = 273;
        raiz.blocos = new DngPos.Trecho[] {new DngPos.Trecho(j, 0, j.length)};
        raiz.entradas.put(254, DngPos.longo(1));
        raiz.entradas.put(256, DngPos.longo(w));
        raiz.entradas.put(257, DngPos.longo(h));
        raiz.entradas.put(258, curtos(8, 8, 8));
        raiz.entradas.put(259, curtos(7));
        raiz.entradas.put(262, curtos(6));
        raiz.entradas.put(277, curtos(3));
        raiz.entradas.put(278, DngPos.longo(h));
        raiz.entradas.put(284, curtos(1));
        raiz.entradas.put(330, new DngPos.Valor(4, 1, new byte[4]));
        List<DngPos.Ifd> filhos = new ArrayList<DngPos.Ifd>();
        filhos.add(cru);
        raiz.filhos.put(330, filhos);
        todos.add(cru);
    }

    /** Etiquetas do IFD0 do DNG (onde o DngCreator as poe) no formato do ExifInterface, para o JPG. */
    static java.util.Map<String, String> exif(byte[] dng) throws IOException {
        int[] tags = {271, 272, 306, 36867, 315, 33432, 33434, 33437, 37386, 34855, 0xA405, 274};
        String[] nomes = {"Make", "Model", "DateTime", "DateTimeOriginal", "Artist", "Copyright", "ExposureTime", "FNumber",
                "FocalLength", "ISOSpeedRatings", "FocalLengthIn35mmFilm", "Orientation"};
        DngPos.Ifd raiz = DngPos.ler(dng, DngPos.u32(dng, 4), 0, new ArrayList<Integer>(), new ArrayList<DngPos.Ifd>());
        java.util.Map<String, String> r = new java.util.LinkedHashMap<String, String>();
        for (int k = 0; k < tags.length; k++) {
            DngPos.Valor v = raiz.entradas.get(tags[k]);
            if (v == null || v.n < 1) continue;
            if (v.tipo == 2) {
                int fim = 0;
                while (fim < v.d.length && v.d[fim] != 0) fim++;
                r.put(nomes[k], new String(v.d, 0, fim, "UTF-8"));
            } else if (v.tipo == 5) {
                long a = DngPos.u32(v.d, 0) & 0xFFFFFFFFL, b = DngPos.u32(v.d, 4) & 0xFFFFFFFFL;
                if (b == 0) continue;
                // o ExifInterface quer tempo e abertura em decimal; as outras em fracao
                r.put(nomes[k], tags[k] == 33434 || tags[k] == 33437 ? Double.toString((double) a / b) : a + "/" + b);
            } else if (v.tipo == 3 || v.tipo == 4) {
                r.put(nomes[k], Long.toString((long) reais(v)[0]));
            }
        }
        return r;
    }

    private static DngPos.Valor ascii(String s) throws IOException {
        byte[] d = (s + "\0").getBytes("UTF-8");
        return new DngPos.Valor(2, d.length, d);
    }

    private static DngPos.Valor curtos(int... v) {
        byte[] d = new byte[v.length * 2];
        for (int k = 0; k < v.length; k++) DngPos.le16(d, k * 2, v[k]);
        return new DngPos.Valor(3, v.length, d);
    }

    private static void exige(boolean ok, String o) throws IOException {
        if (!ok) throw new IOException("fusao: " + o);
    }
}
