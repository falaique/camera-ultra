package br.clone;

/**
 * HDR do 50 MP, etapa 1: a foto sai com menos exposicao (o ceu nao estoura) e a revelacao devolve o brilho das
 * sombras, comprimindo os realces. debug.clone.hdr50=0 desliga; hdr50ev = quanto subexpor; hdr50luz = ate quanta
 * luz (ISO x segundos da previa) conta como cena clara.
 */
public final class Hdr50Calc {
    private static final int N = 16;
    private static final double[] pedidos = new double[N], normais = new double[N];
    private static final long[] instantes = new long[N];
    private static final float[] fatores = new float[N];
    private static int np, nf;

    /** {tempo ns, ISO} com ev a menos que a previa: o ISO desce primeiro (mais luz guardada), depois o tempo. */
    public static long[] exposicao(long ns, int iso, int isoMin, float ev) {
        double alvo = (double) ns * iso / Math.pow(2, ev);
        long novoIso = Math.max(isoMin, Math.round(alvo / ns));
        return new long[] { Math.round(alvo / novoIso), novoIso };
    }

    private static final ThreadLocal<Float> quadro = new ThreadLocal<>();
    private static final ThreadLocal<Long> noDng = new ThreadLocal<>();

    /** k do quadro que esta sendo revelado nesta thread. */
    public static void atual(float k) { quadro.set(k); }
    private static final ThreadLocal<Float> sombras = new ThreadLocal<>();
    public static void sombras(float b) { sombras.set(b); }
    public static float sombras() { Float b = sombras.get(); return b == null ? 1f : b; }
    private static final ThreadLocal<Float> tetos = new ThreadLocal<>();
    public static void teto(float t) { tetos.set(t); }
    public static float teto() { Float t = tetos.get(); return t == null ? 1f : t; }
    public static float atual() { Float k = quadro.get(); return k == null ? 1f : k; }
    public static void dng(long instante) { noDng.set(centesimos(instante)); }
    public static long dngAtual() { Long c = noDng.get(); return c == null ? 0 : c; }

    public static synchronized void zera() {
        for (int i = 0; i < N; i++) { pedidos[i] = 0; normais[i] = 0; instantes[i] = 0; fatores[i] = 0; }
        np = nf = 0;
    }

    public static synchronized void pedido(long ns, long iso, double normal) {
        pedidos[np % N] = (double) ns * iso;
        normais[np % N] = normal;
        np++;
    }

    /** Quantas vezes o quadro ficou abaixo do normal, pelo que a camera diz que usou. 1 = nao foi um pedido nosso. */
    public static synchronized float fator(long ns, int iso) {
        double real = (double) ns * iso;
        double melhor = 0.2;
        float k = 1f;
        for (int j = 1; j <= Math.min(np, N); j++) {   // o mais parecido; no empate, o mais novo
            int i = (np - j) % N;
            double d = Math.abs(Math.log(real / pedidos[i]));
            if (d < melhor) { melhor = d; k = (float) Math.max(1, Math.min(8, normais[i] / real)); }
        }
        return k;
    }

    /**
     * Leva as amostras da busca de ganho para a escala da exposicao normal. Devolve ate onde a cena vai acima do
     * branco normal (1 = nada passou).
     */
    public static float amostras(float[] s, int n, float k) {
        if (k <= 1f || n == 0) return 1f;
        for (int i = 0; i < n; i++) s[i] *= k;
        float[] ordem = java.util.Arrays.copyOf(s, n);
        java.util.Arrays.sort(ordem);
        float teto = Math.max(1f, Math.min(k, ordem[(int) (0.999f * (n - 1))]));
        for (int i = 0; i < n; i++) s[i] = Math.min(1f, s[i]);
        return teto;
    }

    /**
     * Curva final. A foto volta a escala normal (x*k) e recebe o ganho de sempre; so o que passa do branco e
     * comprimido num ombro que comeca em 0,75. Sem HDR (k = 1) e a curva de sempre.
     */
    public static float curva(float x, float g, float k, float teto, float b) {
        float cheio = x * k, gn = g / k;
        float y = cheio >= 1f ? cheio : cheio * gn / (1f + (gn - 1f) * cheio);
        if (teto > 1f && y > 0.75f) {
            float t = Math.min(1f, (y - 0.75f) / (teto - 0.75f)), r = (teto - 0.75f) / 0.25f;
            y = 0.75f + 0.25f * r * t / (1f + (r - 1f) * t);
        }
        return sombra(Math.min(1f, y), b);
    }

    public static float ganho(float g, float k) { return g * k; }

    /** Levanta sombras e meios-tons (linear 0..1): perto de 0 multiplica por b; acima da metade quase nao mexe (nuvens ficam). Monotona ate b = 5,6. */
    public static float sombra(float y, float b) {
        if (b <= 1f || y <= 0f || y >= 1f) return y;
        float r = 1f - y;
        return y * (1f + (b - 1f) * r * r * r * r);
    }

    /** Forca das sombras pela fracao da cena abaixo de 2% do linear: ate 20% nao mexe; o teto e 4,5. */
    public static float forca(float[] s, int n) {
        int escuros = 0;
        for (int i = 0; i < n; i++) if (s[i] < 0.02f) escuros++;
        return n == 0 ? 1f : Math.max(1f, Math.min(4.5f, 1f + 12f * (escuros / (float) n - 0.2f)));
    }

    /** O DNG e escrito depois, em outra thread: o k vai pelo instante do quadro. */
    public static synchronized void guarda(long instante, float k) {
        instantes[nf % N] = instante;
        fatores[nf % N] = k;
        nf++;
    }

    public static synchronized long centesimos(long instante) {
        for (int i = 0; i < N; i++)
            if (instantes[i] == instante && fatores[i] > 1f) return Math.round(100 * Math.log(fatores[i]) / Math.log(2));
        return 0;
    }
}
