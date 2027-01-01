package br.clone;

import java.util.List;

/**
 * Previa do DNG fundido: metade do tamanho, com sombreamento da lente, balanco de branco, matriz de cor, sombras
 * levantadas e altas luzes comprimidas. Recebe o mosaico fundido em faixas. Sem Android.
 */
final class FusaoPrevia {
    final int w, h;
    private final float[] rgb; // camera linear, antes do sombreamento

    FusaoPrevia(int largura, int altura) {
        w = largura / 2;
        h = altura / 2;
        rgb = new float[w * h * 3];
    }

    /** Faixa do mosaico (linhas pares); "cor" diz a cor (0 R, 1 G, 2 B) de cada posicao 2x2. */
    void linhas(int y, int n, float[] v, int largura, int[] cor) {
        for (int l = 0; l < n; l++) {
            int py = (y + l) / 2;
            if (py >= h) break;
            for (int x = 0; x < w * 2; x++) {
                int c = cor[((y + l) & 1) * 2 + (x & 1)];
                rgb[(py * w + x / 2) * 3 + c] += v[l * largura + x] * (c == 1 ? 0.5f : 1f);
            }
        }
    }

    /** Mapa de ganho do DNG (opcode 9) de uma posicao do mosaico. */
    private static final class Mapa {
        int topo, esquerda, pv, ph;
        double esp_v, esp_h, orig_v, orig_h;
        float[] g;

        /** u, v = posicao relativa na imagem (0 a 1). */
        float em(double u, double v) {
            double j = Math.max(0, Math.min(ph - 1, (u - orig_h) / esp_h)), i = Math.max(0, Math.min(pv - 1, (v - orig_v) / esp_v));
            int j0 = (int) j, i0 = (int) i, j1 = Math.min(ph - 1, j0 + 1), i1 = Math.min(pv - 1, i0 + 1);
            double fj = j - j0, fi = i - i0;
            return (float) ((g[i0 * ph + j0] * (1 - fj) + g[i0 * ph + j1] * fj) * (1 - fi)
                    + (g[i1 * ph + j0] * (1 - fj) + g[i1 * ph + j1] * fj) * fi);
        }
    }

    private static long be32(byte[] d, int p) {
        return ((d[p] & 0xFFL) << 24) | ((d[p + 1] & 0xFF) << 16) | ((d[p + 2] & 0xFF) << 8) | (d[p + 3] & 0xFF);
    }

    private static double be64(byte[] d, int p) {
        return Double.longBitsToDouble(be32(d, p) << 32 | be32(d, p + 4));
    }

    /** OpcodeList2 (big-endian): os GainMap. Qualquer coisa fora do esperado e ignorada. */
    private static java.util.List<Mapa> mapas(byte[] d) {
        java.util.List<Mapa> r = new java.util.ArrayList<Mapa>();
        if (d == null || d.length < 4) return r;
        long n = be32(d, 0);
        int p = 4;
        for (long k = 0; k < n && p + 16 <= d.length; k++) {
            long id = be32(d, p), tam = be32(d, p + 12);
            int q = p + 16;
            if (tam < 0 || q + tam > d.length) break;
            if (id == 9 && tam >= 76) {
                Mapa m = new Mapa();
                m.topo = (int) be32(d, q);
                m.esquerda = (int) be32(d, q + 4);
                m.pv = (int) be32(d, q + 32);
                m.ph = (int) be32(d, q + 36);
                m.esp_v = be64(d, q + 40);
                m.esp_h = be64(d, q + 48);
                m.orig_v = be64(d, q + 56);
                m.orig_h = be64(d, q + 64);
                int planos = (int) be32(d, q + 72);
                if (m.pv > 0 && m.ph > 0 && planos >= 1 && m.esp_v > 0 && m.esp_h > 0 && 76L + 4L * m.pv * m.ph * planos <= tam) {
                    m.g = new float[m.pv * m.ph];
                    for (int i = 0; i < m.g.length; i++) m.g[i] = Float.intBitsToFloat((int) be32(d, q + 76 + 4 * planos * i));
                    r.add(m);
                }
            }
            p = q + (int) tam;
        }
        return r;
    }

    /** false = como antes: sempre a ForwardMatrix2 (debug.clone.hdrcor=0). */
    static volatile boolean porIluminante = true;

    /**
     * ForwardMatrix para a luz da cena, como manda a norma DNG: mistura as duas pelo inverso da temperatura do branco
     * (neutro = AsShotNeutral), achada com as ColorMatrix. No S25U a 1 e D65 e a 2 e lampada: usar sempre a 2 na luz do
     * dia quase zerava o azul e a pele saia laranja.
     */
    static double[] matrizFrente(double[] neutro, double[] cm1, double[] cm2, double[] fm1, double[] fm2, int il1, int il2) {
        if (fm1 == null || fm2 == null) return fm1 != null ? fm1 : fm2;
        if (!porIluminante) return fm2;
        double t1 = temperatura(il1), t2 = temperatura(il2);
        if (cm1 == null || cm2 == null || t1 == 0 || t2 == 0 || t1 == t2) return t2 > t1 ? fm2 : fm1;
        double[] m = new double[9];
        double t = 5000, g = 0.5;
        for (int volta = 0; volta < 30; volta++) {
            g = Math.max(0, Math.min(1, (1 / t - 1 / t2) / (1 / t1 - 1 / t2)));
            for (int i = 0; i < 9; i++) m[i] = g * cm1[i] + (1 - g) * cm2[i];
            double[] c = {m[4] * m[8] - m[5] * m[7], m[5] * m[6] - m[3] * m[8], m[3] * m[7] - m[4] * m[6]}; // cofatores
            double[] xyz = {
                c[0] * neutro[0] + (m[2] * m[7] - m[1] * m[8]) * neutro[1] + (m[1] * m[5] - m[2] * m[4]) * neutro[2],
                c[1] * neutro[0] + (m[0] * m[8] - m[2] * m[6]) * neutro[1] + (m[2] * m[3] - m[0] * m[5]) * neutro[2],
                c[2] * neutro[0] + (m[1] * m[6] - m[0] * m[7]) * neutro[1] + (m[0] * m[4] - m[1] * m[3]) * neutro[2]};
            double soma = xyz[0] + xyz[1] + xyz[2]; // o determinante se cancela na cromaticidade
            if (soma == 0) return fm1;
            double n = (xyz[0] / soma - 0.3320) / (0.1858 - xyz[1] / soma); // McCamy
            double novo = Math.max(2000, Math.min(25000, 449 * n * n * n + 3525 * n * n + 6823.3 * n + 5520.33));
            t = (t + novo) / 2;
        }
        for (int i = 0; i < 9; i++) m[i] = g * fm1[i] + (1 - g) * fm2[i];
        return m;
    }

    /** Temperatura de um CalibrationIlluminant do DNG (0 = desconhecido). */
    private static double temperatura(int il) {
        switch (il) {
            case 17: return 2856;
            case 1: case 20: return 5500;
            case 21: return 6504;
            case 22: return 7504;
            case 23: return 5003;
            default: return 0;
        }
    }

    // XYZ D50 para sRGB linear (com adaptacao de Bradford)
    private static final double[] SRGB = {3.1338561, -1.6168667, -0.4906146, -0.9787684, 1.9161415, 0.0334540,
            0.0719453, -0.2289914, 1.4052427};

    /**
     * Pixels ARGB. ganho = valor linear que multiplica a saida da fusao (2 ^ BaselineExposure); neutro = AsShotNeutral;
     * frente = ForwardMatrix 3x3 (null = so balanco de branco); opcodes = OpcodeList2 (pode ser null).
     */
    int[] pinta(double ganho, double[] neutro, double[] frente, byte[] opcodes, int[] cor) {
        Tom tom = new Tom(ganho, neutro, frente, opcodes, cor);
        int[] sai = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int k = y * w + x;
                sai[k] = tom.argb(rgb[k * 3], rgb[k * 3 + 1], rgb[k * 3 + 2], (x + 0.5) / w, (y + 0.5) / h);
            }
        }
        return sai;
    }

    /** De camera linear para sRGB, igual na previa e no JPG em tamanho cheio (FusaoJpg). */
    static final class Tom {
        private final Mapa[] por = new Mapa[3];
        private final double[] mat = {1, 0, 0, 0, 1, 0, 0, 0, 1};
        private final float[] gama = new float[4097];
        private final double[] neutro, c = new double[3], o = new double[3];
        private final double ganho;
        /** Valor do mosaico fundido em que o sensor satura no quadro mais escuro. */
        double satura = 1;
        /** Quanto a vizinhanca segue o proprio ponto (0 a 1): base passada a tratado() vezes luz^segue. */
        double segue;

        /** Copia para outra thread: partilha o que so e lido; c[] e o[] sao proprios. */
        Tom(Tom a) {
            System.arraycopy(a.por, 0, por, 0, 3);
            System.arraycopy(a.mat, 0, mat, 0, 9);
            System.arraycopy(a.gama, 0, gama, 0, gama.length);
            neutro = a.neutro;
            ganho = a.ganho;
            satura = a.satura;
        }

        Tom(double ganho, double[] neutro, double[] frente, byte[] opcodes, int[] cor) {
            this.ganho = ganho;
            this.neutro = neutro;
            for (Mapa m : mapas(opcodes)) {
                int k = cor[(m.topo & 1) * 2 + (m.esquerda & 1)];
                if (por[k] == null) por[k] = m;
            }
            if (frente != null) {
                for (int i = 0; i < 3; i++) {
                    for (int j = 0; j < 3; j++) {
                        mat[i * 3 + j] = SRGB[i * 3] * frente[j] + SRGB[i * 3 + 1] * frente[3 + j] + SRGB[i * 3 + 2] * frente[6 + j];
                    }
                }
            }
            for (int i = 0; i < gama.length; i++) {
                double x = i / 4096.0;
                gama[i] = (float) (255 * (x <= 0.0031308 ? 12.92 * x : 1.055 * Math.pow(x, 1 / 2.4) - 0.055));
            }
        }

        /** u, v = posicao relativa na imagem (0 a 1), para o sombreamento da lente. */
        int argb(double r, double g, double b, double u, double v) {
            double luz = luz(r, g, b, u, v);
            return pinta(luz, luz > 1e-9 ? curva(luz) / luz : 0);
        }

        /** Sombras levantadas e realces recuados (JPG em tamanho cheio); base = luminancia da vizinhanca. */
        int tratado(double r, double g, double b, double u, double v, double base) {
            double luz = luz(r, g, b, u, v);
            // perto do maximo do sensor a cor ja nao vale: sobe suave ate o branco neutro
            double t = Math.max((g / satura - 0.94) / 0.06,
                    // R ou B sozinho no limite e cor viva (vermelho, neon), nao estouro: so vale com o verde alto tambem
                    (Math.max(r, b) / satura - 0.95) / 0.05 * Math.max(0, Math.min(1, (g / satura - 0.5) / 0.3)));
            t = Math.max(0, Math.min(1, t));
            t = t * t * (3 - 2 * t);
            if (t > 0) for (int i = 0; i < 3; i++) o[i] += (luz - o[i]) * t;
            if (!(luz > 1e-9)) return pinta(luz, 0);
            if (segue > 0) base *= Math.pow(luz, segue);
            double sai = local(luz, base);
            sai += (1 - sai) * t;
            // realce quase sem cor (nuvem, parede branca) fica neutro: comprimido, o pequeno desvio vira creme.
            // Pele, ceu e luzes coloridas tem saturacao bem maior e nao entram
            double teto = Math.max(o[0], Math.max(o[1], o[2]));
            if (teto > 0) {
                double sat = (teto - Math.min(o[0], Math.min(o[1], o[2]))) / teto;
                double branco = degrau((sai - 0.7) / 0.15) * (1 - degrau((sat - 0.10) / 0.15));
                for (int i = 0; i < 3; i++) o[i] += (luz - o[i]) * branco;
            }
            return pinta(luz, sai / luz);
        }

        /** Tom local: luminancia de saida para um ponto de luminancia luz numa vizinhanca de luminancia base. O ganho
         *  segue a vizinhanca (guarda o contraste local), com um pouco do proprio ponto para nao fazer halo; vizinhanca
         *  muito mais clara (rosto contra o ceu) conta no maximo 2x, para nao deixar faixa escura. */
        static double local(double luz, double base) {
            double guia = Math.exp(0.7 * Math.log(Math.max(1e-6, Math.min(base, 2 * luz))) + 0.3 * Math.log(Math.max(1e-6, luz)));
            double sai = luz * curvaTratada(guia) / guia;
            return sai > 0.8 ? 0.8 + 0.2 * (1 - Math.exp(-(sai - 0.8) / 0.2)) : FusaoPrevia.pe(sai);
        }

        /** Balanco de branco x lente da cor k: o demosaico roda com as cores equilibradas. */
        float equil(int k, double u, double v) {
            return (float) ((por[k] == null ? 1 : por[k].em(u, v)) / neutro[k]);
        }

        /** Luminancia linear antes da curva; deixa a cor em o[]. */
        double luz(double r, double g, double b, double u, double v) {
            c[0] = r;
            c[1] = g;
            c[2] = b;
            for (int i = 0; i < 3; i++) {
                double lente = por[i] == null ? 1 : por[i].em(u, v);
                // o que passa do branco vai para o ombro da curva, sem cortar um canal so
                c[i] = c[i] * lente * ganho / neutro[i];
            }
            for (int i = 0; i < 3; i++) o[i] = Math.max(0, mat[i * 3] * c[0] + mat[i * 3 + 1] * c[1] + mat[i * 3 + 2] * c[2]);
            return 0.2126 * o[0] + 0.7152 * o[1] + 0.0722 * o[2];
        }

        /** Aplica o ganho f ao ultimo ponto de luz() e passa para sRGB. */
        private int pinta(double luz, double f) {
            double maior = Math.max(o[0], Math.max(o[1], o[2])) * f;
            double mistura = maior > 1 ? Math.min(1, (maior - 1) / Math.max(1e-9, maior - luz * f)) : 0; // estoura para o branco
            int argb = 0xFF000000;
            for (int i = 0; i < 3; i++) {
                double s = o[i] * f;
                s += (luz * f - s) * mistura;
                argb |= (int) (gama[(int) (Math.max(0, Math.min(1, s)) * 4096)] + 0.5f) << (16 - 8 * i);
            }
            return argb;
        }
    }
    /** 0 a 1 suave (smoothstep). */
    private static double degrau(double x) {
        double t = Math.max(0, Math.min(1, x));
        return t * t * (3 - 2 * t);
    }

    /** Onde o ombro do JPG tratado termina (luz linear); 1 = como antes (debug.clone.hdrrealce). */
    static volatile double realce = 1;

    /** Acima do branco (x > 1) o ombro vira logaritmico ate 64x, para lampada nao virar disco branco (debug.clone.hdrlampada=1). Desligado: muda a cor de laranja estourado. */
    static volatile boolean lampada;

    /** Quanto as sombras sobem e quanto o pe da curva desce, para ter preto. Padrao: contraste forte, escolhido pelo Ique (antes: 1.5 e 0). */
    static volatile double sombra = 0.5, preto = 0.35;

    /** So abaixo de 0,6 (em gama 2.2): escurece as sombras sem tocar nos claros. */
    static double pe(double y) {
        double g = Math.pow(Math.max(0, y), 1 / 2.2);
        if (preto <= 0 || g >= 0.6) return y;
        double r = 1 - g / 0.6;
        return Math.pow(g * (1 - preto * r * r), 2.2);
    }

    /** Curva do JPG tratado: sombras ~+1,3 ponto e ombro longo a partir de 0,45, que nunca passa de 1. */
    static double curvaTratada(double x) {
        double s = x * (1 + sombra * Math.exp(-x / 0.12));
        double resto = Math.max(0.1, Math.min(1, realce) - 0.45);
        if (lampada && x > 1) return curvaTratada(1) + 0.225 * Math.min(1, Math.log(x) / Math.log(64));
        return s <= 0.45 ? s : 0.45 + resto * (s - 0.45) / (s - 0.45 + resto);
    }

    /** Sombras levantadas (ate ~+0,7 ponto) e ombro suave acima de 0,5, que nunca passa de 1. */
    static double curva(double x) {
        double s = x * (1 + 0.6 * Math.exp(-x / 0.08));
        return s <= 0.5 ? s : 0.5 + 0.5 * (1 - Math.exp(-(s - 0.5) / 0.5));
    }
}
