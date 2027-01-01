package br.clone;

/**
 * Reducao de ruido sugerida ao Lightroom, so no XMP (reversivel: os pixels do DNG nao mudam). Vem do perfil de ruido
 * ja com o ganho da fusao: mais quadros, menos ruido, numeros menores. Formula da resposta_app_04; 0.004 e o ponto
 * zero a calibrar com medida no aparelho.
 */
final class FusaoXmp {
    /** s e o: var = s * x + o, com x linear na escala da referencia. */
    static String comRuido(String xmp, double s, double o) {
        double var = s * 0.05 + o;
        if (!(var > 0)) return xmp;
        double lv = Math.max(0, Math.log(Math.sqrt(var) / 0.004) / Math.log(2));
        long cor = Math.round(Math.min(50, 15 + 10 * lv));
        long luz = Math.round(Math.max(0, Math.min(32, 10 * (lv - 0.5))));
        return xmp.replace(" crs:HasSettings=", " crs:ColorNoiseReduction=\"" + cor + "\" crs:LuminanceSmoothing=\"" + luz
                + "\" crs:HasSettings=");
    }
}
