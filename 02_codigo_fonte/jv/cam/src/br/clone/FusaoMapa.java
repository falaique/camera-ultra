package br.clone;

/**
 * ProfileGainTableMap (DNG 1.6, tag 52525): o tom local do JPG gravado dentro do DNG, por zona. O leitor faz
 * peso = pesos.RGB (ProPhoto linear) x 2^BaselineExposure, cortado em 1; indice = peso x N; ganho no RGB, antes da
 * exposicao. Por isso os pesos vem divididos pela exposicao: senao tudo acima de 1 cairia na ultima entrada. Sem Android.
 */
final class FusaoMapa {
    private static final double[] LUZ = {0.2880, 0.7119, 0.0001}; // Y no ProPhoto

    private static void real(byte[] d, int onde, double v) {
        long bits = Double.doubleToLongBits(v);
        DngPos.le32(d, onde, (int) bits);
        DngPos.le32(d, onde + 4, (int) (bits >>> 32));
    }

    /** base = luminancia exposta da vizinhanca de cada zona (v x h, por linhas); n entradas; e = 2^BaselineExposure. */
    static byte[] monta(float[] base, int v, int h, int n, double e) {
        byte[] d = new byte[64 + 4 * v * h * n];
        DngPos.le32(d, 0, v);
        DngPos.le32(d, 4, h);
        real(d, 8, 1.0 / v);
        real(d, 16, 1.0 / h);
        real(d, 24, 0.5 / v);
        real(d, 32, 0.5 / h);
        DngPos.le32(d, 40, n);
        for (int i = 0; i < 3; i++) DngPos.le32(d, 44 + 4 * i, Float.floatToIntBits((float) (LUZ[i] / e)));
        for (int c = 0, p = 64; c < v * h; c++) {
            for (int k = 0; k < n; k++, p += 4) {
                double luz = e * Math.max(k, 0.25) / n; // a entrada 0 vale o ganho do quase preto
                double g = FusaoPrevia.Tom.local(luz, base[c]) / luz;
                DngPos.le32(d, p, Float.floatToIntBits((float) Math.max(1.0 / 64, Math.min(64, g))));
            }
        }
        return d;
    }
}
