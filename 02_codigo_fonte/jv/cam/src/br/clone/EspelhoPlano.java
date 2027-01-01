package br.clone;

/** Espelha um plano de imagem no lugar (linha a linha). Sem Android, para testar no PC. */
public final class EspelhoPlano {
    public static void vira(java.nio.ByteBuffer b, int w, int h, int linha, int pixel) {
        int ini = b.position();
        for (int y = 0; y < h; y++) {
            for (int a = ini + y * linha, z = a + (w - 1) * pixel; a < z; a += pixel, z -= pixel) {
                byte t = b.get(a);
                b.put(a, b.get(z));
                b.put(z, t);
            }
        }
    }
}
