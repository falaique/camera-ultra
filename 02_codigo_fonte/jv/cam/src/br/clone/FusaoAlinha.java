package br.clone;

import java.io.IOException;

/**
 * Alinha os quadros do bracketing na mao antes da juncao. Sem Android: testes/FusaoAlinhaTest.java.
 * Modelo por quadro: {dx, dy, giro} tal que o ponto p da referencia esta no quadro em
 * p + (dx - giro*(y-cy), dy + giro*(x-cx)). Estima com blocos sobre uma luminancia reduzida (cada quadro contra o
 * vizinho mais proximo da referencia) e reamostra cada quadro dentro da propria cor do mosaico.
 * Objetos que se mexem na cena nao sao tratados.
 */
public final class FusaoAlinha {
    private FusaoAlinha() {
    }

    private static final int RED = 4, COLUNAS = 8, LINHAS = 6, BUSCA = 6, GROSSO = 4, BUSCA_GROSSA = 16;
    private static final float ESTOURADO = 0.90f;

    public static final class Resultado {
        /** Quadros prontos para a juncao (o de referencia vem intocado). */
        public FusaoCalc.Quadro[] quadros;
        public double[][] movimento;
        /** Blocos usados no ajuste de cada quadro; 0 = sem medida (herdou o do vizinho). */
        public int[] blocos;
        public int referencia;
    }

    /** Luminancia reduzida: media de 4x4 pixels, 0 a 1; negativo = estourado. */
    private static final class Luz {
        final int w, h;
        final float[] v;

        Luz(int w, int h) {
            this.w = w;
            this.h = h;
            v = new float[w * h];
        }
    }

    public static Resultado alinha(FusaoCalc.Quadro[] q, int w, int h) throws IOException {
        int n = q.length;
        Resultado r = new Resultado();
        r.quadros = q.clone();
        r.movimento = new double[n][3];
        r.blocos = new int[n];
        if (((w | h) & 1) != 0) return r; // mosaico impar: nao e Bayer inteiro; a juncao recusa adiante
        int[] ordem = new int[n];
        for (int i = 0; i < n; i++) { // insercao, do mais escuro para o mais claro (mesma ordem da juncao)
            int k = i;
            while (k > 0 && q[ordem[k - 1]].tempo * q[ordem[k - 1]].iso > q[i].tempo * q[i].iso) {
                ordem[k] = ordem[k - 1];
                k--;
            }
            ordem[k] = i;
        }
        int meio = (n - 1) / 2;
        r.referencia = ordem[meio];
        Luz[] luz = new Luz[n];
        for (int i = 0; i < n; i++) luz[i] = reduz(q[i], w, h);
        for (int lado = -1; lado <= 1; lado += 2) {
            for (int k = meio + lado; k >= 0 && k < n; k += lado) {
                int i = ordem[k], perto = ordem[k - lado];
                double[] passo = new double[3];
                r.blocos[i] = mede(luz[perto], luz[i], passo);
                for (int c = 0; c < 3; c++) r.movimento[i][c] = r.movimento[perto][c] + passo[c];
            }
        }
        for (int i = 0; i < n; i++) {
            double[] m = r.movimento[i];
            // menos de meio pixel no canto: nao vale a pena reamostrar
            double canto = Math.max(Math.abs(m[0]) + Math.abs(m[2]) * h / 2, Math.abs(m[1]) + Math.abs(m[2]) * w / 2);
            if (i != r.referencia && canto > 0.5) {
                // so e "escuro" se expoe menos que a referencia (no modo Noite todos sao iguais)
                boolean escuro = i == ordem[0] && q[i].tempo * q[i].iso < q[r.referencia].tempo * q[r.referencia].iso * 0.9;
                r.quadros[i] = new FusaoCalc.Quadro(movida(q[i], w, h, m, escuro), q[i].preto, q[i].branco, q[i].tempo, q[i].iso);
                r.quadros[i].ruidoS = q[i].ruidoS;
                r.quadros[i].ruidoO = q[i].ruidoO;
                r.quadros[i].leituraMinima = q[i].leituraMinima;
                if (!escuro) { // o mais escuro repete a borda em vez de preencher
                    r.quadros[i].margemX = (int) Math.ceil(Math.abs(m[0]) + Math.abs(m[2]) * h / 2) + 2;
                    r.quadros[i].margemY = (int) Math.ceil(Math.abs(m[1]) + Math.abs(m[2]) * w / 2) + 2;
                }
            }
        }
        return r;
    }

    private static Luz reduz(FusaoCalc.Quadro q, int w, int h) throws IOException {
        Luz l = new Luz(w / RED, h / RED);
        short[] faixa = new short[w * RED];
        float preto = (q.preto[0] + q.preto[1] + q.preto[2] + q.preto[3]) / 4f, escala = 1f / (q.branco - preto);
        for (int y = 0; y < l.h; y++) {
            q.fonte.le(y * RED, RED, faixa);
            for (int x = 0; x < l.w; x++) {
                float soma = 0, maior = 0;
                for (int j = 0; j < RED; j++) {
                    for (int i = 0; i < RED; i++) {
                        float v = ((faixa[j * w + x * RED + i] & 0xFFFF) - preto) * escala;
                        soma += v;
                        if (v > maior) maior = v;
                    }
                }
                l.v[y * l.w + x] = maior >= ESTOURADO ? -1f : Math.max(0f, soma / (RED * RED));
            }
        }
        return l;
    }

    /** Movimento de b em relacao a a, somado em "passo" (pixels do mosaico). Devolve os blocos usados. */
    private static int mede(Luz a, Luz b, double[] passo) {
        // 1) deslocamento grosso, na imagem reduzida mais 4x
        Luz ag = menor(a), bg = menor(b);
        int gx = 0, gy = 0;
        double melhor = 0.3;
        for (int dy = -BUSCA_GROSSA; dy <= BUSCA_GROSSA; dy++) {
            for (int dx = -BUSCA_GROSSA; dx <= BUSCA_GROSSA; dx++) {
                double c = correlacao(ag, bg, 0, 0, ag.w, ag.h, dx, dy);
                if (c > melhor) {
                    melhor = c;
                    gx = dx;
                    gy = dy;
                }
            }
        }
        // 2) blocos, em volta do deslocamento grosso
        int bw = a.w / COLUNAS, bh = a.h / LINHAS, achados = 0;
        double[][] p = new double[COLUNAS * LINHAS][];
        double[][] c = new double[2 * BUSCA + 1][2 * BUSCA + 1];
        for (int j = 0; j < LINHAS; j++) {
            for (int i = 0; i < COLUNAS; i++) {
                int mx = 0, my = 0;
                double pico = -2;
                for (int dy = -BUSCA; dy <= BUSCA; dy++) {
                    for (int dx = -BUSCA; dx <= BUSCA; dx++) {
                        double v = correlacao(a, b, i * bw, j * bh, bw, bh, gx * GROSSO + dx, gy * GROSSO + dy);
                        c[dy + BUSCA][dx + BUSCA] = v;
                        if (v > pico) {
                            pico = v;
                            mx = dx;
                            my = dy;
                        }
                    }
                }
                if (pico < 0.6 || Math.abs(mx) == BUSCA || Math.abs(my) == BUSCA) continue;
                double ex = vertice(c[my + BUSCA][mx + BUSCA - 1], pico, c[my + BUSCA][mx + BUSCA + 1]);
                double ey = vertice(c[my + BUSCA - 1][mx + BUSCA], pico, c[my + BUSCA + 1][mx + BUSCA]);
                p[achados++] = new double[] {(i * bw + bw / 2.0 - a.w / 2.0) * RED, (j * bh + bh / 2.0 - a.h / 2.0) * RED,
                        (gx * GROSSO + mx + ex) * RED, (gy * GROSSO + my + ey) * RED};
            }
        }
        if (achados < 4) return 0;
        // 3) ajusta {dx, dy, giro} jogando fora os blocos que discordam (coisa se mexendo, repeticao)
        double[] m = {mediana(p, achados, 2), mediana(p, achados, 3), 0};
        boolean[] usa = new boolean[achados];
        int usados = 0;
        for (double limite : new double[] {24, 10, 5, 3, 3}) {
            double sx = 0, sy = 0, sr = 0, srr = 0;
            usados = 0;
            for (int k = 0; k < achados; k++) {
                double x = p[k][0], y = p[k][1];
                double ex = p[k][2] - (m[0] - m[2] * y), ey = p[k][3] - (m[1] + m[2] * x);
                usa[k] = Math.hypot(ex, ey) <= limite;
                if (usa[k]) usados++;
            }
            if (usados < 4) return 0;
            double cx = 0, cy = 0;
            for (int k = 0; k < achados; k++) {
                if (!usa[k]) continue;
                cx += p[k][0] / usados;
                cy += p[k][1] / usados;
                sx += p[k][2] / usados;
                sy += p[k][3] / usados;
            }
            for (int k = 0; k < achados; k++) {
                if (!usa[k]) continue;
                double x = p[k][0] - cx, y = p[k][1] - cy;
                sr += x * (p[k][3] - sy) - y * (p[k][2] - sx);
                srr += x * x + y * y;
            }
            m[2] = srr > 0 && usados >= 8 ? sr / srr : 0; // com poucos blocos o giro e chute
            m[0] = sx + m[2] * cy;
            m[1] = sy - m[2] * cx;
        }
        System.arraycopy(m, 0, passo, 0, 3);
        return usados;
    }

    private static double mediana(double[][] p, int n, int coluna) {
        double[] v = new double[n];
        for (int k = 0; k < n; k++) v[k] = p[k][coluna];
        java.util.Arrays.sort(v);
        return v[n / 2];
    }

    private static double vertice(double antes, double pico, double depois) {
        double d = antes - 2 * pico + depois;
        if (antes <= -2 || depois <= -2 || d >= 0) return 0;
        return Math.max(-0.5, Math.min(0.5, 0.5 * (antes - depois) / d));
    }

    private static Luz menor(Luz a) {
        Luz l = new Luz(a.w / GROSSO, a.h / GROSSO);
        for (int y = 0; y < l.h; y++) {
            for (int x = 0; x < l.w; x++) {
                float soma = 0;
                int bons = 0;
                for (int j = 0; j < GROSSO; j++) {
                    for (int i = 0; i < GROSSO; i++) {
                        float v = a.v[(y * GROSSO + j) * a.w + x * GROSSO + i];
                        if (v >= 0) {
                            soma += v;
                            bons++;
                        }
                    }
                }
                // o quadro claro tem muito estouro salpicado: basta um quarto do quadrado bom
                l.v[y * l.w + x] = bons < GROSSO * GROSSO / 4 ? -1f : soma / bons;
            }
        }
        return l;
    }

    /** Correlacao normalizada (imune a diferenca de exposicao) entre o retangulo de a e o mesmo em b deslocado.
     *  -2 quando ha pouco pixel valido nos dois ou quase nenhum contraste. */
    private static double correlacao(Luz a, Luz b, int x0, int y0, int w, int h, int dx, int dy) {
        double sa = 0, sb = 0, saa = 0, sbb = 0, sab = 0;
        int n = 0, total = 0;
        for (int y = y0; y < y0 + h; y++) {
            int yb = y + dy;
            for (int x = x0; x < x0 + w; x++) {
                total++;
                int xb = x + dx;
                if (yb < 0 || yb >= b.h || xb < 0 || xb >= b.w) continue;
                double va = a.v[y * a.w + x], vb = b.v[yb * b.w + xb];
                if (va < 0 || vb < 0) continue;
                sa += va;
                sb += vb;
                saa += va * va;
                sbb += vb * vb;
                sab += va * vb;
                n++;
            }
        }
        if (n < total / 8 || n < 32) return -2; // no quadro claro sobra pouco bloco sem estouro
        double va = saa / n - sa * sa / n / n, vb = sbb / n - sb * sb / n / n;
        if (va < 2e-6 || vb < 2e-6) return -2; // liso: nao da para saber onde esta
        return (sab / n - sa * sb / n / n) / Math.sqrt(va * vb);
    }

    /** O quadro visto na posicao da referencia: interpolacao entre pixels da mesma cor (passo 2). Fora do quadro vira
     *  estourado (peso zero); no mais escuro, repete a borda, para nunca faltar valor. */
    private static FusaoCalc.Fonte movida(final FusaoCalc.Quadro q, final int w, final int h, final double[] m,
                                          final boolean escuro) {
        final double cx = w / 2.0, cy = h / 2.0;
        final int folga = (int) Math.ceil(Math.abs(m[1]) + Math.abs(m[2]) * cx) + 4;
        final float preto = (q.preto[0] + q.preto[1] + q.preto[2] + q.preto[3]) / 4f;
        final int cheio = (int) (preto + 0.946f * (q.branco - preto));
        return new FusaoCalc.Fonte() {
            private short[] origem = new short[0];

            @Override
            public void le(int y, int n, short[] destino) throws IOException {
                int de = Math.max(0, y + (int) Math.floor(m[1]) - folga) & ~1;
                int ate = Math.min(h, y + n + (int) Math.ceil(m[1]) + folga);
                if (ate - de < 4) {
                    de = de >= h - 4 ? h - 4 : de;
                    ate = de + 4;
                }
                if (origem.length < w * (ate - de)) origem = new short[w * (ate - de)];
                q.fonte.le(de, ate - de, origem);
                for (int l = 0; l < n; l++) {
                    int yy = y + l;
                    for (int x = 0; x < w; x++) {
                        double sx = x + m[0] - m[2] * (yy - cy), sy = yy + m[1] + m[2] * (x - cx);
                        boolean fora = sx < -0.5 || sx > w - 0.5 || sy < -0.5 || sy > h - 0.5;
                        if (fora && !escuro) {
                            destino[l * w + x] = (short) q.branco;
                            continue;
                        }
                        // coordenadas na grade da mesma cor
                        double u = (sx - (x & 1)) / 2, v = (sy - (yy & 1)) / 2;
                        u = Math.max(0, Math.min(w / 2 - 1.001, u));
                        v = Math.max(0, Math.min(h / 2 - 1.001, v));
                        int iu = (int) u, iv = (int) v;
                        double fu = u - iu, fv = v - iv;
                        int px = 2 * iu + (x & 1), py = 2 * iv + (yy & 1);
                        int l0 = Math.max(0, Math.min(ate - de - 1, py - de)), l1 = Math.max(0, Math.min(ate - de - 1, py + 2 - de));
                        int a = origem[l0 * w + px] & 0xFFFF, b = origem[l0 * w + px + 2] & 0xFFFF;
                        int c = origem[l1 * w + px] & 0xFFFF, d = origem[l1 * w + px + 2] & 0xFFFF;
                        int maior = Math.max(Math.max(a, b), Math.max(c, d));
                        // um vizinho estourado contamina a mistura: conta como estourado
                        double valor = maior >= cheio ? maior
                                : (a * (1 - fu) + b * fu) * (1 - fv) + (c * (1 - fu) + d * fu) * fv;
                        destino[l * w + x] = (short) Math.round(valor);
                    }
                }
            }
        };
    }
}
