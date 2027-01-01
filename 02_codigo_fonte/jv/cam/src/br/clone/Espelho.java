package br.clone;

import android.media.Image;

/**
 * Foto em movimento na frontal: com a selfie salva espelhada, o app espelha o JPG e mantem o mesmo giro; o video
 * precisa do mesmo espelhamento, senao sai de cabeca para baixo. BeautyPhotoMaker liga/desliga em volta de Motion.feed,
 * e Motion chama vira() no quadro de entrada do codificador.
 */
public final class Espelho {
    private static volatile boolean frente;
    private static Integer visto;

    public static void liga() {
        Integer a = Fx.ajusteApp("SAVE_AS_FLIPPED");
        if (a != null && !a.equals(visto)) {
            visto = a;
            android.util.Log.i("br.clone.Motion", "selfie espelhada (SAVE_AS_FLIPPED)=" + a);
        }
        frente = a != null && a == 1 && ("1".equals(Caps.cam) || "3".equals(Caps.cam));
    }

    public static void desliga() {
        frente = false;
    }

    public static void vira(Image img) {
        if (!frente) return;
        Image.Plane[] p = img.getPlanes();
        for (int i = 0; i < p.length && i < 3; i++) {
            int d = i == 0 ? 1 : 2;
            EspelhoPlano.vira(p[i].getBuffer(), img.getWidth() / d, img.getHeight() / d, p[i].getRowStride(), p[i].getPixelStride());
        }
    }
}
