package br.clone;

/** Contas das informacoes do visor no Video (sem Android, para testar no PC). */
public final class VisorCalc {
  private VisorCalc() {}

  /** Nome curto do tamanho: pelo lado maior em 8K e 4K (o 21:9 e mais baixo), pelo menor nos outros. */
  public static String tamanho(int largura, int altura) {
    int maior = Math.max(largura, altura), menor = Math.min(largura, altura);
    if (menor <= 0) return "";
    if (maior >= 7000 || menor >= 4000) return "8K";
    if (maior >= 3800 || menor >= 2000) return "4K";
    if (menor >= 1400) return "2K";
    if (menor >= 1000) return "1080";
    return menor >= 700 ? "720" : String.valueOf(menor);
  }

  /** Visor simplificado: so tamanho e fps da primeira linha ("4K 30" = "4K30", "1080 60" = "FHD60"); "" sem tamanho. */
  public static String curto(String formato) {
    if (formato == null) return "";
    String l = formato.split("\n", 2)[0].trim();
    if (l.equals("SDR") || l.equals("HDR") || l.equals("LOG")) return "";
    int e = l.indexOf(' ');
    String t = e < 0 ? l : l.substring(0, e), fps = e < 0 ? "" : l.substring(e + 1);
    return (t.equals("1080") ? "FHD" : t.equals("720") ? "HD" : t) + fps;
  }

  public static String cor(int estado) { return estado == LogHdr.LOG ? "LOG" : estado == LogHdr.HDR ? "HDR" : "SDR"; }

  /** "16:9", "4:3", "1:1", "21:9" (deitado) ou o inverso (em pe); vazio se nao for nenhuma delas. */
  public static String proporcao(int largura, int altura) {
    if (largura <= 0 || altura <= 0) return "";
    float x = (float) Math.max(largura, altura) / Math.min(largura, altura);
    String[] nome = { "1:1", "4:3", "16:9", "21:9" };
    float[] valor = { 1f, 4f / 3f, 16f / 9f, 21f / 9f };
    for (int i = 0; i < valor.length; i++)
      if (Math.abs(x - valor[i]) < 0.06f) {
        if (altura <= largura || i == 0) return nome[i];
        String[] p = nome[i].split(":");
        return p[1] + ":" + p[0];
      }
    return "";
  }

  /** "4K 30" e a cor na linha de baixo; sem tamanho conhecido, so a cor. */
  public static String formato(int largura, int altura, int fps, int estado) {
    String t = tamanho(largura, altura);
    if (!t.isEmpty() && fps > 0) t += " " + fps;
    return t.isEmpty() ? cor(estado) : t + "\n" + cor(estado);
  }

  /** Quanto da barra acende (0 a 1) para um nivel em dB (0 = maximo): a mesma escala do medidor do Video Pro. */
  public static float barra(float db) {
    if (Float.isNaN(db) || db <= -50f) return 0f;
    if (db >= 0f) return 1f;
    double curva = Math.log10(51.0 / (1.0 - db)) / Math.log10(51.0);
    return (float) Math.max(0, Math.min(1, 0.4 * curva + 0.6 * (1.0 + db / 50.0)));
  }

  /** Nivel (dB) de um canal do som estereo de 16 bits: canal 0 = esquerdo, 1 = direito. */
  public static float db(short[] s, int n, int canal) {
    double soma = 0;
    int c = 0;
    for (int i = canal; i < n; i += 2) { soma += (double) s[i] * s[i]; c++; }
    if (c == 0 || soma == 0) return -90f;
    return (float) (20 * Math.log10(Math.sqrt(soma / c) / 32768.0));
  }

  /** Microfone mudo de verdade (bloqueado ou tomado por outro app): so zeros. Sala quieta ainda tem ruido. */
  public static boolean zerado(short[] s, int n) {
    for (int i = 0; i < n; i++) if (s[i] > 2 || s[i] < -2) return false;
    return n > 0;
  }

  /** Sobe na hora e desce aos poucos, para dar tempo de ler. */
  public static float queda(float antes, float agora) { return agora >= antes ? agora : Math.max(agora, antes - 0.06f); }
}
