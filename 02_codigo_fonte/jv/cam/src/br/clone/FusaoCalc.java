package br.clone;

import java.io.IOException;
import java.util.Arrays;

/**
 * Fusao dos quadros RAW do bracketing, direto no mosaico (sem demosaico). Onde a cena mudou em relacao a referencia,
 * fica a referencia (anti-fantasma).
 * Peso = tempo de exposicao, com descarte suave do quase estourado; o quadro mais escuro e a referencia tem piso,
 * para nunca faltar valor. A exposicao relativa de cada quadro e medida na propria imagem; o EXIF e so o ponto de partida.
 * Trabalha em faixas de linhas. Sem nada de Android: testavel no PC.
 */
public final class FusaoCalc {
    private FusaoCalc() {
    }

    public static final int BANDA = 64;
    /** Anti-fantasma (debug.clone.hdrfantasma=0 desliga). */
    public static volatile boolean fantasma = true;
    /** Maior pico (alta luz acima do branco da referencia) que se guarda (debug.clone.hdrteto). */
    public static volatile double teto = 128;
    /** Quantidade de threads para as faixas de 64 linhas (1 = serie). */
    public static volatile int threads = 4;
    /** Fracao do quadro que uma luz precisa ocupar para levar o pico alem de FOLGA (debug.clone.hdrarea; 0 = antes). */
    public static volatile double area = 0.001;
    /** Pico da juncao em curso, ja valido quando a primeira faixa chega a Saida. */
    static volatile double picoAtual = 1;
    private static final double FOLGA = 8;
    private static final int MARGEM = 4; // 1 do maximo 3x3 + 3 da mascara 7x7 do anti-fantasma
    private static final double PISO_ESCURO = 1e-12, PISO_REF = 1e-17;
    private static final float CHEIO = 0.797f, ZERO = 0.946f; // peso 1 ate CHEIO, 0 a partir de ZERO

    /** Linhas do mosaico de um quadro. */
    public interface Fonte {
        /** Copia n linhas a partir de y para destino (n * largura valores de 16 bits sem sinal). */
        void le(int y, int n, short[] destino) throws IOException;
    }

    /** Recebe o resultado, faixa a faixa, na ordem. Valores de 0 a 1. */
    public interface Saida {
        void linhas(int y, int n, float[] valores) throws IOException;
    }

    /** Um quadro: mosaico, preto por posicao 2x2 ((y&1)*2 + (x&1)), branco, tempo em segundos e ISO. */
    public static final class Quadro {
        final Fonte fonte;
        final float[] preto;
        float leitura = 1; // DN, medido na fusao
        /** Piso da leitura em DN, quando o sensor informa o ruido e a cena pode nao ter preto para medir (0 = so medir). */
        float leituraMinima;
        final int branco;
        final double tempo, iso;
        /** Perfil de ruido do quadro (var = ruidoS*x + ruidoO, x de 0 a 1); 0 e 0 = desconhecido. */
        double ruidoS, ruidoO;
        /** Borda que o alinhamento preencheu (nao e cena): colunas de cada lado, linhas em cima e embaixo. */
        int margemX, margemY;

        public Quadro(Fonte fonte, float[] preto, int branco, double tempo, double iso) {
            this.fonte = fonte;
            this.preto = preto;
            this.branco = branco;
            this.tempo = tempo;
            this.iso = iso;
        }
    }

    public static final class Resultado {
        /** O valor 1.0 da saida vale "pico" vezes o branco da referencia. */
        public double pico;
        /** Exposicao de cada quadro em relacao a referencia: a usada e a do EXIF. */
        public double[] relativa, informada;
        public int referencia;
        /** Parte de cada quadro descartada por ter mudado em relacao a referencia (0 a 1). */
        public double[] mudou;
        /** Perfil de ruido do resultado (valores de saida); NaN = desconhecido. */
        public double ruidoS = Double.NaN, ruidoO = Double.NaN;
    }

    public static Resultado funde(Quadro[] q, int w, int h, Saida saida) throws IOException {
        if (q.length < 2 || q.length > 32 || w < 8 || h < 8 || (w & 1) != 0 || (h & 1) != 0) {
            throw new IOException("fusao: quadros ou medidas fora do esperado");
        }
        final int n = q.length;
        for (Quadro x : q) {
            boolean ok = x.tempo > 0 && x.iso > 0 && x.preto.length == 4;
            for (int k = 0; ok && k < 4; k++) ok = x.preto[k] >= 0 && x.preto[k] < x.branco;
            if (!ok) throw new IOException("fusao: quadro sem exposicao, preto ou branco validos");
        }
        Resultado r = new Resultado();
        // ordem de claridade; a referencia e o quadro do meio
        Integer[] ordem = new Integer[n];
        for (int i = 0; i < n; i++) ordem[i] = i;
        final Quadro[] qq = q;
        Arrays.sort(ordem, (a, b) -> Double.compare(qq[a].tempo * qq[a].iso, qq[b].tempo * qq[b].iso));
        int meio = (n - 1) / 2;
        r.referencia = ordem[meio];
        Quadro ref = q[r.referencia];
        r.informada = new double[n];
        for (int i = 0; i < n; i++) r.informada[i] = q[i].tempo * q[i].iso / (ref.tempo * ref.iso);
        // medida em cadeia: cada quadro contra o vizinho mais proximo da referencia (ha mais pixels bons em comum)
        r.relativa = new double[n];
        r.relativa[r.referencia] = 1;
        for (int lado = -1; lado <= 1; lado += 2) {
            for (int k = meio + lado; k >= 0 && k < n; k += lado) {
                int i = ordem[k], perto = ordem[k - lado];
                r.relativa[i] = r.relativa[perto] * mede(q[perto], q[i], w, h, r.informada[i] / r.informada[perto]);
            }
        }
        int escuro = 0;
        for (int i = 1; i < n; i++) if (r.relativa[i] < r.relativa[escuro]) escuro = i;
        // o pico e o topo da cena, nao o alcance do quadro mais escuro: com 5 e 7 quadros o mais escuro e quase so ruido,
        // e um pico de 64 a 512 destruia a revelacao (BaselineExposure 6 a 9)
        r.pico = Math.min(teto, 1 / r.relativa[escuro]);
        // o topo e a maior luz que algum quadro viu, com cada pixel confirmado pelo quadro seguinte, mais claro, na mesma
        // posicao (senao e ruido ou defeito). Um quadro so registra ate 1/relativa: acima do ja visto, para. Cena preta: 1
        // porArea = a maior luz que ocupa pelo menos "area" do quadro (reflexo minusculo fica de fora)
        double visto = 0, porArea = 0;
        for (int k = 0; k < n && 1 / r.relativa[ordem[k]] > porArea; k++) {
            Quadro claro = k < n - 1 ? q[ordem[k + 1]] : null;
            double[] topo = topo(q[ordem[k]], claro, claro == null ? 0 : r.relativa[ordem[k + 1]] / r.relativa[ordem[k]], w, h);
            visto = Math.max(visto, topo[0] / r.relativa[ordem[k]]);
            porArea = Math.max(porArea, topo[1] / r.relativa[ordem[k]]);
        }
        // acima de 8x, so a luz com area puxa a escala: o DNG guarda dividido pelo pico, e com pico 64 o celular (Lightroom,
        // inteiros) posterizava as sombras em faixas magenta e verde
        double achado = Math.min(potencia(visto), Math.max(FOLGA, potencia(porArea)));
        r.pico = Math.min(r.pico, achado);
        r.pico = Math.max(1, r.pico);

        final boolean usaFantasma = fantasma;
        final boolean perfil = perfilTodos(q);
        final double[] ajuste = new double[5];
        r.mudou = new double[n];
        final float[] escala = new float[n]; // ruido medido / ruido do modelo
        final float[][] regiao = new float[n][];
        if (usaFantasma) {
            for (Quadro x : q) x.leitura = Math.max(x.leituraMinima, leitura(x, w, h));
            for (int i = 0; i < n; i++) {
                if (i != r.referencia) escala[i] = escalaRuido(ref, q[i], r.relativa[i], w, h);
            }
            for (int i = 0; i < n; i++) {
                if (i != r.referencia) regiao[i] = regioes(ref, q[i], r.relativa[i], escala[i], w, h);
            }
        }
        final Object[] trancas = new Object[n];
        for (int i = 0; i < n; i++) trancas[i] = new Object();
        final float[][] rrCache = usaFantasma ? new float[n][] : null;
        if (usaFantasma) {
            for (int i = 0; i < n; i++) rrCache[i] = ruido(q[i], r.relativa[i], ref);
        }
        final int nBandas = (h + BANDA - 1) / BANDA;
        final int nThreads = Math.max(1, Math.min(Math.min(threads, Runtime.getRuntime().availableProcessors()), nBandas));
        final int refIdx = r.referencia;
        final int escuroIdx = escuro;
        final double picoVal = r.pico;
        picoAtual = r.pico;
        final double[] relVal = r.relativa;
        final ThreadLocal<EstadoFaixa> tl = new ThreadLocal<EstadoFaixa>() {
            @Override protected EstadoFaixa initialValue() {
                return new EstadoFaixa(w, BANDA + 2 * MARGEM, usaFantasma);
            }
        };
        if (nThreads == 1) {
            EstadoFaixa est = new EstadoFaixa(w, BANDA + 2 * MARGEM, usaFantasma);
            for (int b = 0; b < nBandas; b++) {
                int y0 = b * BANDA, linhas = Math.min(BANDA, h - y0);
                SaidaFaixa sf = processaFaixa(b, w, h, q, ordem, refIdx, ref, escuroIdx, picoVal, relVal,
                        usaFantasma, perfil, escala, regiao, rrCache, trancas, est);
                for (int i = 0; i < n; i++) r.mudou[i] += sf.mudou[i];
                for (int j = 0; j < sf.nTermos; j += 2) soma(ajuste, sf.termos[j], sf.termos[j + 1]);
                saida.linhas(y0, linhas, sf.out);
            }
        } else {
            final java.util.concurrent.ExecutorService pool =
                    java.util.concurrent.Executors.newFixedThreadPool(nThreads);
            try {
                final int janela = Math.min(nBandas, nThreads * 2);
                @SuppressWarnings("unchecked")
                final java.util.concurrent.Future<SaidaFaixa>[] emVoo = new java.util.concurrent.Future[nBandas];
                int prox = 0;
                for (; prox < janela; prox++) {
                    final int b = prox;
                    emVoo[b] = pool.submit(new java.util.concurrent.Callable<SaidaFaixa>() {
                        @Override public SaidaFaixa call() throws IOException {
                            return processaFaixa(b, w, h, q, ordem, refIdx, ref, escuroIdx, picoVal, relVal,
                                    usaFantasma, perfil, escala, regiao, rrCache, trancas, tl.get());
                        }
                    });
                }
                for (int b = 0; b < nBandas; b++) {
                    SaidaFaixa sf;
                    try {
                        sf = emVoo[b].get();
                    } catch (java.util.concurrent.ExecutionException e) {
                        Throwable c = e.getCause();
                        if (c instanceof IOException) throw (IOException) c;
                        if (c instanceof RuntimeException) throw (RuntimeException) c;
                        throw new IOException("fusao paralela: " + c, c);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IOException("fusao paralela interrompida", e);
                    }
                    emVoo[b] = null;
                    if (prox < nBandas) {
                        final int nb = prox++;
                        emVoo[nb] = pool.submit(new java.util.concurrent.Callable<SaidaFaixa>() {
                            @Override public SaidaFaixa call() throws IOException {
                                return processaFaixa(nb, w, h, q, ordem, refIdx, ref, escuroIdx, picoVal, relVal,
                                        usaFantasma, perfil, escala, regiao, rrCache, trancas, tl.get());
                            }
                        });
                    }
                    for (int i = 0; i < n; i++) r.mudou[i] += sf.mudou[i];
                    for (int j = 0; j < sf.nTermos; j += 2) soma(ajuste, sf.termos[j], sf.termos[j + 1]);
                    int y0 = b * BANDA, linhas = Math.min(BANDA, h - y0);
                    saida.linhas(y0, linhas, sf.out);
                }
            } finally {
                pool.shutdownNow();
                try { // nenhuma thread pode sobrar lendo quadros que quem chamou vai fechar
                    pool.awaitTermination(30, java.util.concurrent.TimeUnit.SECONDS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            }
        }
        for (int i = 0; i < n; i++) r.mudou[i] /= (double) w * h;
        if (perfil && ajuste[0] > 0) {
            double det = ajuste[0] * ajuste[2] - ajuste[1] * ajuste[1];
            double sn = det > 0 ? (ajuste[3] * ajuste[2] - ajuste[4] * ajuste[1]) / det : -1;
            double on = det > 0 ? (ajuste[0] * ajuste[4] - ajuste[1] * ajuste[3]) / det : -1;
            if (det <= 0 || on < 0) {
                sn = ajuste[3] / ajuste[0];
                on = 0;
            } else if (sn < 0) {
                sn = 0;
                on = ajuste[4] / ajuste[2];
            }
            r.ruidoS = sn / r.pico;
            r.ruidoO = on / (r.pico * r.pico);
        }
        return r;
    }

    private static void soma(double[] a, double sinal, double var) {
        double p = 1 / var;
        a[0] += sinal * sinal * p * p; a[1] += sinal * p * p; a[2] += p * p; a[3] += sinal * p; a[4] += p;
    }

    private static boolean perfilTodos(Quadro[] q) {
        for (Quadro x : q) if (!(x.ruidoS > 0 || x.ruidoO > 0)) return false;
        return true;
    }

    /** Buffers privados por thread de processamento de faixa. */
    private static final class EstadoFaixa {
        final short[] cru;
        final float[] claro; // claridade de cada ponto (da referencia), igual para todos os quadros e cores
        final float[] v, maxH, s, somaH, num, den;
        final double[] somaS, somaO;
        final float[] vr, sr, z, zp, fica, somaZ, somaP;

        EstadoFaixa(int w, int alt, boolean usaFantasma) {
            cru = new short[w * alt];
            claro = new float[w * alt];
            v = new float[w * alt];
            maxH = new float[w * alt];
            s = new float[w * alt];
            somaH = new float[w * alt];
            num = new float[w * BANDA];
            den = new float[w * BANDA];
            somaS = new double[w * BANDA];
            somaO = new double[w * BANDA];
            vr = usaFantasma ? new float[w * alt] : null;
            sr = usaFantasma ? new float[w * alt] : null;
            z = usaFantasma ? new float[w * alt] : null;
            zp = usaFantasma ? new float[w * alt] : null;
            fica = usaFantasma ? new float[w * alt] : null;
            somaZ = usaFantasma ? new float[w] : null;
            somaP = usaFantasma ? new float[w] : null;
        }
    }

    /** Saida isolada de uma faixa, reduzida na ordem exata b = 0, 1, 2... */
    private static final class SaidaFaixa {
        final float[] out;
        final double[] mudou;
        final double[] ajuste;
        double[] termos = new double[0];
        int nTermos;

        SaidaFaixa(int tamOut, int n) {
            out = new float[tamOut];
            mudou = new double[n];
            ajuste = new double[5];
        }
    }

    private static SaidaFaixa processaFaixa(int b, int w, int h, Quadro[] q, Integer[] ordem, int refIdx,
                                            Quadro ref, int escuro, double pico, double[] relativa,
                                            boolean usaFantasma, boolean perfil, float[] escala, float[][] regiao,
                                            float[][] rrCache, Object[] trancas, EstadoFaixa e) throws IOException {
        int n = q.length;
        int y0 = b * BANDA, linhas = Math.min(BANDA, h - y0);
        int de = Math.max(0, y0 - MARGEM), ate = Math.min(h, y0 + linhas + MARGEM), lidas = ate - de;
        SaidaFaixa sf = new SaidaFaixa(w * linhas, n);
        float[] num = e.num, den = e.den;
        double[] somaS = e.somaS, somaO = e.somaO;
        Arrays.fill(num, 0);
        Arrays.fill(den, 0);
        Arrays.fill(somaS, 0);
        Arrays.fill(somaO, 0);
        // com o valor do proprio ponto no peso, coisa em movimento sobre ceu estourado misturava os quadros em proporcao
        // diferente por cor (ventilador rosa, 29/12)
        synchronized (trancas[refIdx]) {
            ref.fonte.le(de, lidas, e.cru);
        }
        normaliza(e.cru, e.v, ref, w, de, lidas);
        pesos(e.v, e.maxH, e.s, e.somaH, w, lidas);
        for (int k = 0; k < w * lidas; k++) e.claro[k] = Math.max(0f, Math.min(1f, e.maxH[k]));
        if (usaFantasma) {
            synchronized (trancas[refIdx]) {
                ref.fonte.le(de, lidas, e.cru);
            }
            normaliza(e.cru, e.vr, ref, w, de, lidas);
            pesos(e.vr, e.maxH, e.sr, e.somaH, w, lidas);
        }
        for (int i : ordem) { // sempre na ordem de claridade: a soma nao depende da ordem de entrada
            Quadro x = q[i];
            synchronized (trancas[i]) {
                x.fonte.le(de, lidas, e.cru);
            }
            normaliza(e.cru, e.v, x, w, de, lidas);
            pesos(e.v, e.maxH, e.s, e.somaH, w, lidas);
            float ganho = (float) (1 / relativa[i]);
            float faixa = x.branco - (x.preto[0] + x.preto[1] + x.preto[2] + x.preto[3]) * 0.25f;
            float rLeit = (float) (1.0 / faixa / relativa[i]); // ruido de leitura fixo 1 DN em unidades da referencia
            float rLeit2 = rLeit * rLeit;
            float tFator = (float) (ref.tempo / x.tempo / (faixa * 6.0));
            float piso = (float) ((i == escuro ? PISO_ESCURO : 0) + (i == refIdx ? PISO_REF : 0));
            boolean compara = usaFantasma && i != refIdx;
            if (compara) {
                float[] rr = rrCache[refIdx];
                float[] ri = rrCache[i];
                for (int k = 0; k < w * lidas; k++) {
                    float d = e.v[k] * ganho - e.vr[k];
                    float peso = Math.min(e.s[k], e.sr[k]); // estourado num dos dois: nao da para comparar
                    e.z[k] = peso * Math.min(36f, d * d / (variancia(e.vr[k], ri) + variancia(e.vr[k], rr)) / escala[i]);
                    e.zp[k] = peso;
                }
                mascara(e.z, e.zp, e.fica, e.sr, e.somaZ, e.somaP, w, lidas);
                tiraRegioes(e.fica, e.sr, regiao[i], w, de, lidas);
            }
            for (int y = 0; y < linhas; y++) {
                int local = y + y0 - de;
                for (int c = 0; c < w; c++) {
                    float media = 0;
                    for (int j = -2; j <= 2; j++) media += e.somaH[preso(local + j, lidas) * w + c];
                    float sinal = e.v[local * w + c] * ganho;
                    if (sinal < 0f) sinal = 0f;
                    float var = e.claro[local * w + c] * tFator + rLeit2;
                    float peso = 1f / (var * 1e6f + 1e-6f);
                    float p = Math.min(e.s[local * w + c], media / 25f) * peso;
                    if (compara) {
                        float m = e.fica[local * w + c];
                        p *= m;
                        sf.mudou[i] += 1 - m;
                    }
                    p += piso;
                    if (perfil && (y + y0) % 5 == 0 && c % 7 == 0) {
                        double pg = (double) p * ganho;
                        somaS[y * w + c] += pg * p * x.ruidoS;
                        somaO[y * w + c] += pg * pg * x.ruidoO;
                    }
                    num[y * w + c] += p * e.v[local * w + c] * ganho;
                    den[y * w + c] += p;
                }
            }
        }
        if (perfil) {
            for (int y = 0; y < linhas; y++) {
                if ((y + y0) % 5 != 0) continue;
                for (int c = 0; c < w; c += 7) {
                    int k = y * w + c;
                    double d = den[k];
                    if (d <= 0) continue;
                    double sinal = num[k] / d;
                    if (sinal < 1e-4 || sinal >= pico * 0.98) continue;
                    double var = (sinal * somaS[k] + somaO[k]) / (d * d);
                    if (!(var > 0)) continue;
                    if (sf.termos.length == 0) sf.termos = new double[2 * (linhas / 5 + 1) * (w / 7 + 1)];
                    sf.termos[sf.nTermos++] = sinal;
                    sf.termos[sf.nTermos++] = var;
                }
            }
        }
        float inv = (float) (1 / pico);
        for (int k = 0; k < w * linhas; k++) {
            float x = den[k] > 0 ? num[k] / den[k] * inv : 0;
            sf.out[k] = x > 0 ? (x < 1 ? x : 1) : 0;
        }
        return sf;
    }

    /** Ruido de leitura do quadro, em DN, medido nos pontos escuros: o perfil do aparelho diz 0 na frontal e o real passa
     *  de 8 DN em ISO alto; com 1 DN fixo o ruido virava "movimento" e sobravam pontos coloridos nas sombras.
     *  Diferenca entre vizinhos da mesma cor, escolhidos por um terceiro ponto (nao vicia), limitada pelo que aparece
     *  abaixo do preto: textura nao desce abaixo do preto, so o ruido. Sem sombra ruidosa na cena: 1. */
    static float leitura(Quadro x, int w, int h) throws IOException {
        short[] l = new short[w * 2];
        int passo = Math.max(2, (h / 400) & ~1);
        int[] amostra = new int[(h / passo + 1) * 2 * (w / 9 + 2)];
        int total = 0, abaixo = 0;
        double claridade = 0, quadrados = 0;
        float faixa = x.branco - (x.preto[0] + x.preto[1] + x.preto[2] + x.preto[3]) * 0.25f;
        for (int y = 0; y + 1 < h && total + 2 * (w / 9 + 2) <= amostra.length; y += passo) {
            x.fonte.le(y, 2, l);
            for (int k = 0; k < 2; k++) {
                for (int c = 0; c + 4 < w; c += 9) { // passo impar: passa pelas duas colunas do mosaico
                    int pos = k * 2 + (c & 1);
                    float terceiro = (l[k * w + c + 4] & 0xFFFF) - x.preto[pos];
                    if (terceiro > 0.03f * faixa) continue;
                    amostra[total++] = Math.abs((l[k * w + c] & 0xFFFF) - (l[k * w + c + 2] & 0xFFFF));
                    claridade += Math.max(0f, terceiro);
                    if (terceiro < 0) {
                        quadrados += (double) terceiro * terceiro;
                        abaixo++;
                    }
                }
            }
        }
        if (total < 200 || abaixo < 20) return 1;
        Arrays.sort(amostra, 0, total);
        double s = amostra[(int) (total * 0.6827)] / Math.sqrt(2);
        double v = s * s - claridade / total / 6; // tira o ruido de tiro do proprio sinal
        double teto = 1.6 * Math.sqrt(quadrados / abaixo); // com sinal acima do preto, o "abaixo" mede menos que o real
        return (float) Math.max(1, Math.min(Math.min(teto, faixa / 30), Math.sqrt(Math.max(0, v))));
    }

    /** {tiro por unidade de sinal, leitura^2, tolerancia^2} do quadro, em unidades da referencia (mesmo modelo do peso). */
    private static float[] ruido(Quadro x, double relativa, Quadro ref) {
        float faixa = x.branco - (x.preto[0] + x.preto[1] + x.preto[2] + x.preto[3]) * 0.25f;
        float leit = (float) (x.leitura / faixa / relativa);
        // 8% de folga: borda reamostrada, medida da exposicao e luz que pisca nao sao movimento
        return new float[] {(float) (ref.tempo / x.tempo / (faixa * 6.0)), leit * leit, 0.0064f};
    }

    private static float variancia(float sinal, float[] r) {
        float a = sinal > 0 ? sinal : 0;
        return a * r[0] + r[1] + a * a * r[2] * 0.5f;
    }

    /** Quanto o ruido real passa do modelo (ISO alto): mediana da diferenca ao quadrado numa amostra; 1 ou mais. */
    private static float escalaRuido(Quadro ref, Quadro x, double relativa, int w, int h) throws IOException {
        float[] rr = ruido(ref, 1, ref), ri = ruido(x, relativa, ref);
        short[] la = new short[w * 2], lb = new short[w * 2];
        float[] amostra = new float[(h / 2 / Math.max(1, h / 400) + 2) * 2 * (w / 7 + 1)];
        int total = 0, passo = Math.max(2, (h / 200) & ~1);
        for (int y = 0; y + 1 < h && total + 2 * (w / 7 + 1) <= amostra.length; y += passo) {
            ref.fonte.le(y, 2, la);
            x.fonte.le(y, 2, lb);
            for (int l = 0; l < 2; l++) {
                for (int c = 0; c < w; c += 7) {
                    int pos = l * 2 + (c & 1);
                    float va = ((la[l * w + c] & 0xFFFF) - ref.preto[pos]) / (ref.branco - ref.preto[pos]);
                    float cru = ((lb[l * w + c] & 0xFFFF) - x.preto[pos]) / (x.branco - x.preto[pos]);
                    if (va > CHEIO || cru > CHEIO) continue;
                    float d = (float) (cru / relativa) - va;
                    amostra[total++] = d * d / (variancia(va, ri) + variancia(va, rr));
                }
            }
        }
        if (total < 500) return 1;
        Arrays.sort(amostra, 0, total);
        return Math.max(1f, amostra[total / 2] / 0.455f); // 0,455 = mediana do qui-quadrado de 1 grau
    }

    private static final int CELULA = 16;
    /** Diferenca de media (parte do sinal) que ainda e luz piscando ou erro da medida de exposicao. */
    private static final double MEDIA_FOLGA = 0.05;

    /**
     * Por celula de 16x16 px, quanto o quadro ainda vale (1) ou nao (0) por estar numa regiao em movimento. Pixel a
     * pixel, pedacos parecidos com a referencia dentro da area que se mexeu passam e viram remendos; aqui, se boa parte
     * da vizinhanca de 48x48 mudou, o quadro sai dela inteira. Amostra 1/4 dos pixels (um quadradinho 2x2 a cada 4 px).
     * Coisa de pouco contraste no escuro (mao, 29/12) muda menos que o ruido de um ponto: por isso tambem se compara a
     * media com sinal da vizinhanca, onde o ruido cai e a mudanca fica.
     */
    private static float[] regioes(Quadro ref, Quadro x, double relativa, float escala, int w, int h) throws IOException {
        int gw = (w + CELULA - 1) / CELULA, gh = (h + CELULA - 1) / CELULA;
        int[] mudaram = new int[gw * gh], validos = new int[gw * gh];
        float[] rr = ruido(ref, 1, ref), ri = ruido(x, relativa, ref);
        short[] la = new short[w * 2], lb = new short[w * 2];
        float ganho = (float) (1 / relativa);
        float[] q4 = new float[4];
        float[] somaD = new float[gw * gh], somaA = new float[gw * gh], somaN = new float[gw * gh], somaR = new float[gw * gh], somaQ = new float[gw * gh];
        float leit = (float) (ref.leitura / (ref.branco - ref.preto[0]));
        for (int y = 0; y + 1 < h; y += 4) {
            ref.fonte.le(y, 2, la);
            x.fonte.le(y, 2, lb);
            for (int c = 0; c + 1 < w; c += 4) {
                float sa = 0, soma = 0, sd = 0;
                boolean estourado = false;
                for (int k = 0; k < 4 && !estourado; k++) {
                    int l = k >> 1, col = c + (k & 1), pos = l * 2 + (col & 1);
                    float va = ((la[l * w + col] & 0xFFFF) - ref.preto[pos]) / (ref.branco - ref.preto[pos]);
                    float cru = ((lb[l * w + col] & 0xFFFF) - x.preto[pos]) / (x.branco - x.preto[pos]);
                    estourado = va > CHEIO || cru > CHEIO;
                    float d = cru * ganho - va;
                    q4[k] = Math.min(36f, d * d);
                    sa += va;
                    sd += d;
                }
                for (int k = 0; k < 4; k++) soma += q4[k];
                // variancia pelo sinal medio do quadradinho: a do pixel sozinho e ruidosa e acusava movimento onde nao ha
                soma /= (variancia(sa / 4, ri) + variancia(sa / 4, rr)) * escala;
                if (estourado) continue;
                int cel = y / CELULA * gw + c / CELULA;
                validos[cel]++;
                float a = Math.max(0, sa / 4);
                somaD[cel] += sd;
                somaA[cel] += sa;
                somaQ[cel] += sa * sa / 16;
                somaN[cel] += 4 * (a * (ri[0] + rr[0]) + ri[1] + rr[1]) * escala;
                somaR[cel] += 4 * (a * rr[0] + rr[1]) * escala; // so a referencia
                if (soma > 4 * 2.6f) mudaram[cel]++;
            }
        }
        float[] vale = new float[gw * gh], media = new float[gw * gh];
        // so celula com sinal claro: nas quase pretas a razao e ruido e vicia a mediana
        float[] razoes = new float[gw * gh];
        int nr = 0;
        for (int k = 0; k < gw * gh; k++) if (validos[k] >= 8 && somaA[k] > validos[k] * 4 * Math.max(0.02f, 3 * leit)) razoes[nr++] = somaD[k] / somaA[k];
        Arrays.sort(razoes, 0, nr);
        double geral = nr == 0 ? 0 : Math.max(-0.5, Math.min(0.5, razoes[nr / 2]));
        Arrays.fill(media, 1);
        for (int j = 0; j < gh; j++) {
            for (int i = 0; i < gw; i++) {
                int m = 0, v = 0;
                double sd = 0, sa = 0, sn = 0, sr = 0, sq = 0;
                for (int dj = -1; dj <= 1; dj++) {
                    for (int di = -1; di <= 1; di++) {
                        int cel = preso(j + dj, gh) * gw + preso(i + di, gw);
                        m += mudaram[cel];
                        v += validos[cel];
                        sd += somaD[cel];
                        sa += somaA[cel];
                        sn += somaN[cel];
                        sr += somaR[cel];
                        sq += somaQ[cel];
                    }
                }
                float t = v < 8 ? 0 : ((float) m / v - 0.12f) / 0.18f;
                float fica = t <= 0 ? 1 : t >= 1 ? 0 : 1 - t * t * (3 - 2 * t);
                if (v >= 8) {
                    int np = v * 4;
                    double tol = MEDIA_FOLGA * Math.max(0, sa / np), piso = 0.25 * leit;
                    // descontado o maior entre o ruido da referencia (quadro longo, mais limpo, passava fantasma) e a media dos
                    // dois (quadro curto, para nao afrouxar)
                    double text = Math.max(0, sq / v - (sa / np) * (sa / np) - Math.max(sn / v / 32, sr / v / 16));
                    double z = Math.abs((sd - geral * sa) / np) / Math.sqrt(sn / np / np + tol * tol + piso * piso + Math.pow(Math.max(0, Math.sqrt(text) - 0.5 * Math.max(0, sa / np)), 2));
                    float u = (float) ((z - 3) / 2);
                    if (u > 0) media[j * gw + i] = u >= 1 ? 0 : 1 - u * u * (3 - 2 * u);
                }
                vale[j * gw + i] = fica;
            }
        }
        // pela media, a celula da borda pega metade fora da coisa: a rejeicao avanca uma celula
        for (int j = 0; j < gh; j++) {
            for (int i = 0; i < gw; i++) {
                for (int dj = -1; dj <= 1; dj++) {
                    for (int di = -1; di <= 1; di++) {
                        vale[j * gw + i] = Math.min(vale[j * gw + i], media[preso(j + dj, gh) * gw + preso(i + di, gw)]);
                    }
                }
            }
        }
        return vale;
    }

    /** Aplica o mapa de regioes (interpolado entre os centros das celulas) sobre a mascara da faixa. */
    private static void tiraRegioes(float[] fica, float[] sr, float[] vale, int w, int de, int lidas) {
        int gw = (w + CELULA - 1) / CELULA, gh = vale.length / gw;
        for (int y = 0; y < lidas; y++) {
            float fy = (de + y + 0.5f) / CELULA - 0.5f;
            int j = (int) Math.floor(fy);
            float ty = fy - j;
            int cima = preso(j, gh) * gw, baixo = preso(j + 1, gh) * gw;
            for (int x = 0; x < w; x++) {
                float fx = (x + 0.5f) / CELULA - 0.5f;
                int i = (int) Math.floor(fx);
                float tx = fx - i;
                int a = preso(i, gw), b = preso(i + 1, gw);
                float m = (vale[cima + a] * (1 - tx) + vale[cima + b] * tx) * (1 - ty)
                        + (vale[baixo + a] * (1 - tx) + vale[baixo + b] * tx) * ty;
                if (m >= 1) continue;
                int k = y * w + x;
                fica[k] = Math.min(fica[k], 1 - (1 - m) * sr[k]);
            }
        }
    }

    /** fica = 1 onde a media 7x7 da diferenca (em desvios) e normal, 0 onde mudou. Referencia estourada: fica 1. */
    private static void mascara(float[] z, float[] zp, float[] fica, float[] sr, float[] somaZ, float[] somaP, int w, int lidas) {
        for (int y = 0; y < lidas; y++) {
            Arrays.fill(somaZ, 0);
            Arrays.fill(somaP, 0);
            for (int j = -3; j <= 3; j++) {
                int base = preso(y + j, lidas) * w;
                for (int x = 0; x < w; x++) {
                    somaZ[x] += z[base + x];
                    somaP[x] += zp[base + x];
                }
            }
            float a = 0, b = 0;
            for (int j = -3; j <= 3; j++) {
                a += somaZ[preso(j, w)];
                b += somaP[preso(j, w)];
            }
            for (int x = 0; x < w; x++) {
                float m = 1;
                if (b > 8) {
                    float t = (a / b - 1.6f) / 2.0f;
                    if (t > 0) m = t >= 1 ? 0 : 1 - t * t * (3 - 2 * t);
                }
                fica[y * w + x] = 1 - (1 - m) * sr[y * w + x];
                a += somaZ[preso(x + 4, w)] - somaZ[preso(x - 3, w)];
                b += somaP[preso(x + 4, w)] - somaP[preso(x - 3, w)];
            }
        }
    }

    /** Maior valor do quadro (0 a 1), ignorando os 16 pixels mais altos (defeituosos) e, com um quadro mais claro, os que
     *  ele desmente na mesma posicao. 0 = nao passa do ruido (menos de 4% acima do preto).
     *  [0] = o maior; [1] = o maior que ocupa pelo menos "area" do quadro. */
    private static double[] topo(Quadro x, Quadro claro, double razao, int w, int h) throws IOException {
        int[] quantos = new int[1025];
        short[] c = new short[w * 2], cc = new short[w * 2];
        // so o que o alinhamento preencheu fica de fora: luz de verdade na borda conta
        int bx = (Math.max(x.margemX, claro == null ? 0 : claro.margemX) + 1) & ~1;
        int by = (Math.max(x.margemY, claro == null ? 0 : claro.margemY) + 1) & ~1;
        for (int y = by; y + 1 < h - by; y += 2) {
            x.fonte.le(y, 2, c);
            if (claro != null) claro.fonte.le(y, 2, cc);
            for (int k = 0; k < 2 * w; k++) {
                if (k % w < bx || k % w >= w - bx) continue;
                int pos = (k / w) * 2 + (k % w & 1);
                float v = ((c[k] & 0xFFFF) - x.preto[pos]) / (x.branco - x.preto[pos]);
                if (claro != null && v >= 0.04f) {
                    float vc = ((cc[k] & 0xFFFF) - claro.preto[pos]) / (claro.branco - claro.preto[pos]);
                    // nao estourou no mais claro: a medida dele e a limpa. Estourou: vale o escuro, se for coerente
                    if (vc < 0.9f) v = (float) (vc / razao);
                    else if (v * razao < 0.6) continue;
                }
                quantos[v <= 0 ? 0 : v >= 1 ? 1024 : (int) (v * 1024)]++;
            }
        }
        int total = 0;
        for (int v : quantos) total += v;
        return new double[] {acima(quantos, 16), acima(quantos, Math.max(16, (int) (total * area)))};
    }

    private static double acima(int[] quantos, int ignora) {
        int soma = 0;
        for (int k = 1024; k > 0; k--) {
            soma += quantos[k];
            if (soma > ignora) return k < 41 ? 0 : (k + 1) / 1024.0;
        }
        return 0;
    }

    private static double potencia(double v) {
        return v > 0 ? Math.pow(2, Math.ceil(Math.log(v * 1.1) / Math.log(2))) : 1;
    }

    private static void normaliza(short[] cru, float[] v, Quadro q, int w, int de, int lidas) {
        for (int y = 0; y < lidas; y++) {
            int par = ((de + y) & 1) * 2;
            float p0 = q.preto[par], p1 = q.preto[par + 1];
            float e0 = 1f / (q.branco - p0), e1 = 1f / (q.branco - p1);
            for (int x = 0, k = y * w; x < w; x += 2, k += 2) {
                v[k] = ((cru[k] & 0xFFFF) - p0) * e0;
                v[k + 1] = ((cru[k + 1] & 0xFFFF) - p1) * e1;
            }
        }
    }

    /** s = peso de cada pixel pelo maior vizinho 3x3 (todas as cores do mosaico); somaH = soma horizontal de 5. */
    private static void pesos(float[] v, float[] maxH, float[] s, float[] somaH, int w, int lidas) {
        for (int y = 0; y < lidas; y++) {
            int base = y * w;
            for (int x = 0; x < w; x++) {
                float m = v[base + x];
                if (x > 0 && v[base + x - 1] > m) m = v[base + x - 1];
                if (x < w - 1 && v[base + x + 1] > m) m = v[base + x + 1];
                maxH[base + x] = m;
            }
        }
        for (int y = 0; y < lidas; y++) {
            int base = y * w, cima = y > 0 ? base - w : base, baixo = y < lidas - 1 ? base + w : base;
            for (int x = 0; x < w; x++) {
                float m = Math.max(maxH[base + x], Math.max(maxH[cima + x], maxH[baixo + x]));
                if (m <= CHEIO) s[base + x] = 1;
                else if (m >= ZERO) s[base + x] = 0;
                else {
                    float t = (m - CHEIO) / (ZERO - CHEIO);
                    s[base + x] = 1 - t * t * (3 - 2 * t);
                }
            }
        }
        for (int y = 0; y < lidas; y++) {
            int base = y * w;
            for (int x = 0; x < w; x++) {
                float soma = 0;
                for (int j = -2; j <= 2; j++) soma += s[base + preso(x + j, w)];
                somaH[base + x] = soma;
            }
        }
    }

    private static int preso(int i, int n) {
        return i < 0 ? 0 : i >= n ? n - 1 : i;
    }

    /**
     * Razao de exposicao de b sobre a, pela mediana dos pixels bons no quadro mais claro dos dois.
     * Devolve a esperada (EXIF) quando ha poucos pixels ou a medida foge mais de 1 ponto dela.
     */
    static double mede(Quadro a, Quadro b, int w, int h, double esperada) throws IOException {
        final int caixas = 4000;
        final double faixa = 8; // log2 de -8 a +8
        int[] hist = new int[caixas];
        short[] la = new short[w * 2], lb = new short[w * 2];
        boolean bClaro = esperada >= 1;
        int passo = Math.max(2, (h / 400) & ~1), total = 0;
        for (int y = 0; y + 1 < h; y += passo) {
            a.fonte.le(y, 2, la);
            b.fonte.le(y, 2, lb);
            for (int l = 0; l < 2; l++) {
                for (int x = 0; x < w; x += 7) { // passo impar: passa pelas duas colunas do mosaico
                    int pos = l * 2 + (x & 1);
                    float va = ((la[l * w + x] & 0xFFFF) - a.preto[pos]) / (a.branco - a.preto[pos]);
                    float vb = ((lb[l * w + x] & 0xFFFF) - b.preto[pos]) / (b.branco - b.preto[pos]);
                    // exposicoes iguais: escolher o pixel pela media dos dois, senao o ruido de um so lado puxa a razao
                    float claro = Math.abs(esperada - 1) < 0.05 ? (va + vb) / 2 : bClaro ? vb : va;
                    if (claro < 0.04f || claro > 0.70f) continue;
                    double razao = va <= 0 ? faixa : vb <= 0 ? -faixa : Math.log(vb / va) / Math.log(2);
                    hist[preso((int) ((razao + faixa) / (2 * faixa) * caixas), caixas)]++;
                    total++;
                }
            }
        }
        if (total < 500) return esperada;
        int soma = 0, k25 = -1, k50 = -1, k75 = -1;
        int alvo25 = (total + 3) / 4, alvo50 = (total + 1) / 2, alvo75 = (total * 3 + 3) / 4;
        for (int k = 0; k < caixas; k++) {
            soma += hist[k];
            if (k25 < 0 && soma >= alvo25) k25 = k;
            if (k50 < 0 && soma >= alvo50) k50 = k;
            if (k75 < 0 && soma >= alvo75) { k75 = k; break; }
        }
        double p25 = (k25 + 0.5) / caixas * 2 * faixa - faixa;
        double mediana = (k50 + 0.5) / caixas * 2 * faixa - faixa;
        double p75 = (k75 + 0.5) / caixas * 2 * faixa - faixa;
        double iqr = p75 - p25;
        // Se ha muitas amostras nao saturadas e dispersao pequena (<= 0.5 EV), confia na medida mesmo longe do EXIF
        if (iqr > 0.50 && Math.abs(mediana - Math.log(esperada) / Math.log(2)) > 1) return esperada;
        return Math.pow(2, mediana);
    }
}
