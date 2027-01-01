package br.clone;

/**
 * Ruido do _HDR.jpg (aviso 124): a cor e limpa forte (em meia resolucao, sem atravessar borda de luz nem de cor) e a
 * luminancia leve (3x3, so entre vizinhos parecidos). O DNG nao passa por aqui. Sem nada de Android: testavel no PC.
 */
public final class FusaoSuave {
    private FusaoSuave() {
    }

    /** Linhas a mais acima e abaixo de uma faixa para ela sair igual a imagem inteira (par: nao muda a grade 2x2). */
    public static final int MARGEM = 8;
    private static final float LUZ_COR = 14, COR_COR = 40, COR_VOLTA = 30, LUZ_LUZ = 10, VIZINHO = 0.45f;

    private static final float[] PESO = new float[1024]; // exp(-x/32), x de 0 a 32

    static {
        for (int i = 0; i < PESO.length; i++) PESO[i] = (float) Math.exp(-i / 32.0);
    }

    private static float peso(float x) {
        int i = (int) (x * 32);
        return i < PESO.length ? PESO[i] : 0;
    }

    /**
     * Filtra as linhas de..de+n de uma imagem ARGB de w x h e grava em saida a partir do zero. A primeira linha da
     * entrada tem de ser par na imagem original.
     */
    public static void filtra(int[] entrada, int w, int h, int de, int n, int[] saida) {
        filtra(entrada, w, h, de, n, saida, 4);
    }

    interface Linha {
        void faz(int j);
    }

    private static void divide(final int de, final int ate, int threads, final Linha l) {
        Thread[] t = new Thread[Math.max(0, Math.min(threads, ate - de) - 1)];
        final int passo = t.length + 1;
        for (int k = 0; k < t.length; k++) {
            final int primeira = de + k + 1;
            t[k] = new Thread() {
                @Override
                public void run() {
                    for (int j = primeira; j < ate; j += passo) l.faz(j);
                }
            };
            t[k].start();
        }
        for (int j = de; j < ate; j += passo) l.faz(j);
        for (Thread x : t) {
            try {
                x.join();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    static void filtra(final int[] entrada, final int w, final int h, final int de, int n, final int[] saida, int threads) {
        final int mw = (w + 1) / 2, mh = (h + 1) / 2;
        final float[] y = new float[w * h], cb = new float[w * h], cr = new float[w * h];
        for (int k = 0; k < w * h; k++) {
            int c = entrada[k];
            int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
            float l = 0.299f * r + 0.587f * g + 0.114f * b;
            y[k] = l;
            cb[k] = b - l;
            cr[k] = r - l;
        }
        final float[] my = new float[mw * mh], mb = new float[mw * mh], mr = new float[mw * mh];
        for (int j = 0; j < mh; j++) {
            for (int i = 0; i < mw; i++) {
                int a = 2 * j * w + 2 * i, b = a + (2 * i + 1 < w ? 1 : 0);
                int baixo = 2 * j + 1 < h ? w : 0, k = j * mw + i;
                my[k] = (y[a] + y[b] + y[a + baixo] + y[b + baixo]) / 4;
                mb[k] = (cb[a] + cb[b] + cb[a + baixo] + cb[b + baixo]) / 4;
                mr[k] = (cr[a] + cr[b] + cr[a + baixo] + cr[b + baixo]) / 4;
            }
        }
        final float[] fb = new float[mw * mh], fr = new float[mw * mh];
        int primeira = Math.max(0, de / 2 - 1), ultima = Math.min(mh, (de + n + 1) / 2 + 1);
        divide(primeira, ultima, threads, new Linha() {
            @Override
            public void faz(int j) {
            for (int i = 0; i < mw; i++) {
                int k = j * mw + i;
                float sb = 0, sr = 0, s = 0;
                for (int v = Math.max(0, j - 2); v <= Math.min(mh - 1, j + 2); v++) {
                    for (int u = Math.max(0, i - 2); u <= Math.min(mw - 1, i + 2); u++) {
                        int q = v * mw + u;
                        float dy = my[q] - my[k], db = mb[q] - mb[k], dr = mr[q] - mr[k];
                        float p = peso(dy * dy / (LUZ_COR * LUZ_COR) + (db * db + dr * dr) / (COR_COR * COR_COR));
                        sb += p * mb[q];
                        sr += p * mr[q];
                        s += p;
                    }
                }
                float ob = sb / s, or = sr / s;
                float longe = (float) Math.sqrt((ob - mb[k]) * (ob - mb[k]) + (or - mr[k]) * (or - mr[k]));
                float a = longe <= 14 ? 0 : Math.min(1, (longe - 14) / 6);
                fb[k] = ob + (mb[k] - ob) * a;
                fr[k] = or + (mr[k] - or) * a;
            }
            }
        });
        divide(0, n, threads, new Linha() {
            @Override
            public void faz(int linha) {
            int j = de + linha;
            for (int i = 0; i < w; i++) {
                int k = j * w + i;
                // cor: das 4 celulas em volta, as que se parecem com este ponto
                float fx = (i - 0.5f) / 2, fy = (j - 0.5f) / 2;
                int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy);
                float tx = fx - x0, ty = fy - y0, sb = 0, sr = 0, s = 0;
                for (int v = 0; v < 2; v++) {
                    for (int u = 0; u < 2; u++) {
                        int q = Math.max(0, Math.min(mh - 1, y0 + v)) * mw + Math.max(0, Math.min(mw - 1, x0 + u));
                        float dy = my[q] - y[k], db = fb[q] - cb[k], dr = fr[q] - cr[k];
                        float p = (u == 0 ? 1 - tx : tx) * (v == 0 ? 1 - ty : ty)
                                * peso(dy * dy / (3 * LUZ_COR * LUZ_COR) + (db * db + dr * dr) / (COR_VOLTA * COR_VOLTA));
                        sb += p * fb[q];
                        sr += p * fr[q];
                        s += p;
                    }
                }
                float azul = s > 1e-4f ? sb / s : cb[k], verm = s > 1e-4f ? sr / s : cr[k];
                // longe demais da cor do proprio ponto nao e ruido, e borda de cor: fica a do ponto
                float dif = (float) Math.sqrt((azul - cb[k]) * (azul - cb[k]) + (verm - cr[k]) * (verm - cr[k]));
                if (dif > 45) {
                    float fica = Math.min(1, (dif - 45) / 30);
                    azul += (cb[k] - azul) * fica;
                    verm += (cr[k] - verm) * fica;
                }
                // luminancia: leve
                float vizinho = VIZINHO * Math.max(0, Math.min(1, (160 - y[k]) / 96));
                float soma = y[k], total = 1;
                for (int v = Math.max(0, j - 1); v <= Math.min(h - 1, j + 1); v++) {
                    for (int u = Math.max(0, i - 1); u <= Math.min(w - 1, i + 1); u++) {
                        if (u == i && v == j) continue;
                        float d = y[v * w + u] - y[k];
                        float p = vizinho * peso(d * d / (LUZ_LUZ * LUZ_LUZ));
                        soma += p * y[v * w + u];
                        total += p;
                    }
                }
                float l = soma / total, r = l + verm, b = l + azul, g = (l - 0.299f * r - 0.114f * b) / 0.587f;
                saida[linha * w + i] = 0xFF000000 | (byte8(r) << 16) | (byte8(g) << 8) | byte8(b);
            }
            }
        });
    }

    private static int byte8(float v) {
        return v <= 0 ? 0 : v >= 255 ? 255 : (int) (v + 0.5f);
    }
}
