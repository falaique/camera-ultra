package br.clone;

/** Distancia focal equivalente em 35 mm das lentes do S25 Ultra, com a mesma conta do rotulo "mm" da barra. */
public final class DngFocalCalc {
  private DngFocalCalc() {}

  /** Com a ultrawide aberta direto (camera 2, caso do RAW), o zoom 1,0 e o dela: converte para a escala da principal. */
  public static int zoomNaPrincipal(String camera, int zoom) {
    return "2".equals(camera) ? (int) Math.round(zoom * 13 / 23.0) : zoom;
  }

  /** Lente pela focal fisica (mm); 0 = desconhecida. */
  public static int daLente(float f) {
    if (f > 2.0f && f < 2.4f) return 13;
    if (f > 3.1f && f < 3.5f) return 25;   // frontal
    if (f > 6.0f && f < 6.6f) return 23;
    if (f > 7.6f && f < 8.2f) return 69;
    if (f > 18.2f && f < 19.0f) return 115;
    return 0;
  }

  /** O mosaico do RAW ja vem cortado pelo zoom (medido a 35 mm): conta o zoom, nunca abaixo da propria lente. */
  public static int em35(float fisica, int zoom) {
    int lente = daLente(fisica);
    if (lente == 0) return 0;
    if (zoom <= 600) return lente;
    int mm = (int) Math.round(zoom * (lente == 25 ? 25 : 23) / 1000.0);
    return mm > lente + 1 ? mm : lente;
  }

  /** Orientacao do DNG da frontal: com a selfie salva espelhada o JPEG_ORIENTATION vem ao contrario (90 em vez de 270). */
  public static int giroDng(int exif, boolean frontalEspelhada) {
    return !frontalEspelhada ? exif : exif == 6 ? 8 : exif == 8 ? 6 : exif;
  }

  /** Zoom (na escala da principal, 1000 = 23 mm) em que cada lente aparece sem recorte; a frontal conta como 1x. */
  public static int baseDaLente(float f) {
    int mm = daLente(f);
    return mm == 13 ? 600 : mm == 69 ? 3000 : mm == 115 ? 5000 : 1000;
  }

  /** {x, y, largura, altura} do recorte central do DNG, ja com a borda de 8 px que o gravador deixa de cada lado. */
  public static int[] janela(int w, int h, float recorte) {
    int cw = Math.round(w / recorte) & ~1, ch = Math.round(h / recorte) & ~1;
    int x = ((w - cw) / 2) & ~1, y = ((h - ch) / 2) & ~1;
    return new int[] {x + 8, y + 8, cw - 16, ch - 16};
  }

  /** Hora do DNG: o carimbo yyyyMMdd_HHmmss do nome, igual ao do HEIC; sem carimbo, agora. */
  public static java.util.Date data(String nome) {
    try {
      java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d{8}_\\d{6}").matcher(nome);
      if (m.find()) return new java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).parse(m.group());
    } catch (Exception ignored) {}
    return new java.util.Date();
  }
}
