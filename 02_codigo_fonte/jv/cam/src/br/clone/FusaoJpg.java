package br.clone;

import java.util.Arrays;

/**
 * JPG em tamanho cheio do DNG fundido: guarda o mosaico em meio float (2 bytes por ponto, o mesmo do arquivo), recria as
 * cores (Malvar-He-Cutler) uma linha por vez e usa o mesmo tom da previa. Sem Android.
 */
final class FusaoJpg {
    private final int w, h;
    private final short[] m;
    private int esquerda, topo, largura, altura;
    private FusaoPrevia.Tom tom;
    private int[] cor;
    // vizinhanca (log) em quadros de lado "bloco": ln(vizinhanca) = inclina * ln(ponto) + base; base null = tom igual ao da previa
    private float[] base, inclina;
    private float[] luzes; // ln da luminancia de cada quadro, antes do filtro
    /** false = media borrada, como antes (debug.clone.hdrhalo=0). */
    static volatile boolean contorno = true;
    /** Demosaico com balanco de branco (menos franja colorida na borda); false = antes (debug.clone.hdrfranja=0). */
    static volatile boolean equilibra = true;
    private static final double BORDA = 0.02; // variancia do log a partir da qual e contorno, nao textura
    private int bloco, bw, bh;

    FusaoJpg(int l, int a) {
        w = l;
        h = a;
        m = new short[w * h];
        largura = w;
        altura = h;
    }

    void linhas(int y, int n, float[] v) {
        for (int k = 0, fim = w * Math.min(n, h - y); k < fim; k++) m[y * w + k] = (short) FusaoDng.meio(v[k]);
    }

    /** origem/tamanho = DefaultCropOrigin/Size (x, y); null ou fora da imagem = imagem inteira. */
    void prepara(FusaoPrevia.Tom t, int[] padrao, double[] origem, double[] tamanho, boolean local) {
        tom = t;
        cor = padrao;
        base = local ? vizinhanca() : null;
        if (origem == null || tamanho == null || origem.length < 2 || tamanho.length < 2) return;
        int x = (int) origem[0], y = (int) origem[1], l = (int) tamanho[0], a = (int) tamanho[1];
        if (x < 0 || y < 0 || l < 1 || a < 1 || x + l > w || y + a > h) return;
        esquerda = x;
        topo = y;
        largura = l;
        altura = a;
    }

    private float[] vizinhanca() {
        bloco = Math.max(2, (w / 256) & ~1);
        bw = (w + bloco - 1) / bloco;
        bh = (h + bloco - 1) / bloco;
        float[] l = new float[bw * bh];
        double[] soma = new double[3];
        int[] n = new int[3];
        for (int j = 0; j < bh; j++) {
            for (int i = 0; i < bw; i++) {
                Arrays.fill(soma, 0);
                Arrays.fill(n, 0);
                for (int y = j * bloco; y < Math.min(h, (j + 1) * bloco); y++) {
                    for (int x = i * bloco; x < Math.min(w, (i + 1) * bloco); x++) {
                        int c = cor[(y & 1) * 2 + (x & 1)];
                        soma[c] += em(x, y);
                        n[c]++;
                    }
                }
                for (int c = 0; c < 3; c++) soma[c] /= Math.max(1, n[c]);
                double luz = tom.luz(soma[0], soma[1], soma[2], (i + 0.5) / bw, (j + 0.5) / bh);
                l[j * bw + i] = (float) Math.log(Math.max(1e-6, luz));
            }
        }
        luzes = l;
        if (!contorno) return borra(borra(l));
        // filtro guiado: perto de um contorno (nuvem, telhado) a vizinhanca segue o ponto, e nao mistura os dois lados
        float[] ll = new float[l.length];
        for (int k = 0; k < l.length; k++) ll[k] = l[k] * l[k];
        float[] media = borra(borra(l)), quad = borra(borra(ll));
        float[] a = new float[l.length], b = new float[l.length];
        for (int k = 0; k < l.length; k++) {
            double var = Math.max(0, quad[k] - media[k] * media[k]);
            a[k] = (float) (var / (var + BORDA));
            b[k] = media[k] * (1 - a[k]);
        }
        inclina = borra(a);
        return borra(b);
    }

    /** Luminancia media (exposta) da vizinhanca em cada zona de uma grade v x h sobre a imagem inteira. */
    float[] zonas(int v, int h) {
        float[] s = borra(borra(luzes)), z = new float[v * h];
        int[] n = new int[v * h];
        for (int j = 0; j < bh; j++) {
            for (int i = 0; i < bw; i++) {
                int k = Math.min(v - 1, j * v / bh) * h + Math.min(h - 1, i * h / bw);
                z[k] += s[j * bw + i];
                n[k]++;
            }
        }
        for (int k = 0; k < z.length; k++) z[k] = (float) Math.exp(z[k] / Math.max(1, n[k]));
        return z;
    }

    /** Media 3x3. */
    private float[] borra(float[] l) {
        float[] s = new float[l.length];
        for (int j = 0; j < bh; j++) {
            for (int i = 0; i < bw; i++) {
                float t = 0;
                for (int dj = -1; dj <= 1; dj++)
                    for (int di = -1; di <= 1; di++)
                        t += l[Math.max(0, Math.min(bh - 1, j + dj)) * bw + Math.max(0, Math.min(bw - 1, i + di))];
                s[j * bw + i] = t / 9;
            }
        }
        return s;
    }

    private double quadro(float[] g, int x, int y) {
        double i = Math.max(0, Math.min(bw - 1, (x + 0.5) / bloco - 0.5)), j = Math.max(0, Math.min(bh - 1, (y + 0.5) / bloco - 0.5));
        int i0 = (int) i, j0 = (int) j, i1 = Math.min(bw - 1, i0 + 1), j1 = Math.min(bh - 1, j0 + 1);
        double fi = i - i0, fj = j - j0;
        return (g[j0 * bw + i0] * (1 - fi) + g[j0 * bw + i1] * fi) * (1 - fj) + (g[j1 * bw + i0] * (1 - fi) + g[j1 * bw + i1] * fi) * fj;
    }

    int largura() {
        return largura;
    }

    int altura() {
        return altura;
    }

    /** Fora da borda espelha de dois em dois, para cair numa posicao da mesma cor. */
    private float em(int x, int y) {
        if (x < 0) x = -x;
        if (x >= w) x = 2 * w - 2 - x;
        if (y < 0) y = -y;
        if (y >= h) y = 2 * h - 2 - y;
        int s = m[y * w + x] & 0xFFFF, e = (s >>> 10) & 31, f = s & 1023;
        if (e == 0) return (s & 0x8000) != 0 ? 0 : f / 16777216f;
        return Float.intBitsToFloat((s & 0x8000) << 16 | (e + 112) << 23 | f << 13);
    }

    private float bal(float[] eq, int x, int y) {
        return em(x, y) * eq[cor[(y & 1) * 2 + (x & 1)]];
    }

    /** Linha y (ja dentro do recorte) em ARGB. */
    void linha(int y, int[] argb) {
        linha(tom, y, argb, 0);
    }

    /** Linhas y a y+n-1 em "threads" threads; destino recebe n linhas seguidas, iguais as de linha(). */
    void faixa(int y, int n, int[] destino, int threads) {
        if (!suave) {
            crua(y, n, destino, threads);
            return;
        }
        int de = Math.max(0, y - FusaoSuave.MARGEM), ate = Math.min(altura, y + n + FusaoSuave.MARGEM);
        int[] com = new int[largura * (ate - de)];
        crua(de, ate - de, com, threads);
        FusaoSuave.filtra(com, largura, ate - de, y - de, n, destino);
    }

    /** Reduz o ruido do JPG; o app liga (debug.clone.hdrsuave=0 desliga), os testes ligam quando querem. */
    static volatile boolean suave;

    private void crua(final int y, final int n, final int[] destino, final int threads) {
        Thread[] t = new Thread[Math.max(1, Math.min(threads, n))];
        final Throwable[] falha = new Throwable[1];
        for (int k = 0; k < t.length; k++) {
            final int primeira = k, passo = t.length;
            t[k] = new Thread() {
                @Override
                public void run() {
                    FusaoPrevia.Tom proprio = new FusaoPrevia.Tom(tom);
                    for (int i = primeira; i < n; i += passo) linha(proprio, y + i, destino, i * largura);
                }
            };
            t[k].setUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
                @Override
                public void uncaughtException(Thread quem, Throwable e) {
                    falha[0] = e;
                }
            });
            t[k].start();
        }
        boolean interrompida = false;
        for (Thread x : t) {
            while (true) {
                try {
                    x.join();
                    break;
                } catch (InterruptedException e) {
                    interrompida = true;
                }
            }
        }
        if (interrompida) Thread.currentThread().interrupt();
        if (falha[0] != null) throw new IllegalStateException(falha[0]);
    }

    private void linha(FusaoPrevia.Tom tom, int y, int[] argb, int onde) {
        int my = y + topo;
        float[] rgb = new float[3], eq = {1, 1, 1};
        for (int i = 0; i < largura; i++) {
            int x = i + esquerda;
            if (equilibra) for (int k = 0; k < 3; k++) eq[k] = tom.equil(k, (x + 0.5) / w, (my + 0.5) / h);
            int aqui = cor[(my & 1) * 2 + (x & 1)];
            float c = bal(eq, x, my);
            float le = bal(eq, x - 1, my) + bal(eq, x + 1, my), cb = bal(eq, x, my - 1) + bal(eq, x, my + 1);
            float le2 = bal(eq, x - 2, my) + bal(eq, x + 2, my), cb2 = bal(eq, x, my - 2) + bal(eq, x, my + 2);
            float diag = bal(eq, x - 1, my - 1) + bal(eq, x + 1, my - 1) + bal(eq, x - 1, my + 1) + bal(eq, x + 1, my + 1);
            if (aqui == 1) {
                int lado = cor[(my & 1) * 2 + ((x + 1) & 1)]; // a cor dos vizinhos da mesma linha
                rgb[1] = c;
                rgb[lado] = (5 * c + 4 * le - le2 - diag + 0.5f * cb2) / 8;
                rgb[2 - lado] = (5 * c + 4 * cb - cb2 - diag + 0.5f * le2) / 8;
            } else {
                rgb[aqui] = c;
                rgb[1] = (4 * c + 2 * (le + cb) - (le2 + cb2)) / 8;
                rgb[2 - aqui] = (6 * c + 2 * diag - 1.5f * (le2 + cb2)) / 8;
            }
            double r = Math.max(0, rgb[0]) / eq[0], g = Math.max(0, rgb[1]) / eq[1], b = Math.max(0, rgb[2]) / eq[2], u = (x + 0.5) / w, v = (my + 0.5) / h;
            if (base != null && inclina != null) tom.segue = quadro(inclina, x, my);
            argb[onde + i] = base == null ? tom.argb(r, g, b, u, v) : tom.tratado(r, g, b, u, v, Math.exp(quadro(base, x, my)));
        }
    }
}
