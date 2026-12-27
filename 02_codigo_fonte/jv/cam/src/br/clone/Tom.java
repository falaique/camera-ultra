package br.clone;

/**
 * Sombras, realces, contraste e saturacao da faixa de filtros. Entram no mesmo cubo de cor do filtro, entao a previa
 * (motor de filtros) e a foto (PerfilCor) saem iguais. Valores de -1 a 1.
 */
public final class Tom {
  private static float limita(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

  private static final float FAIXA = 0.6f;   // as sombras vao de 0 a 0,6; os realces, de 0,4 a 1

  /** Quanto muda uma ponta: d = distancia ao preto (sombras) ou ao branco (realces), de 0 a 1; abrir afasta da
   *  ponta, fechar aproxima. Fora da faixa nao mexe, e a ordem dos tons nunca inverte. */
  private static float ponta(float d, float forca) {
    if (d >= FAIXA) return d;
    float q = 1 - d / FAIXA, peso = q * q;
    return d * (1 + (forca > 0 ? 2f : 1f) * forca * peso);
  }

  /** Um canal (0 a 1): sombras levantam (+) ou endurecem (-), realces clareiam (+) ou recuperam (-), depois o contraste. */
  public static float curva(float x, float sombra, float realce, float contraste) {
    float y = x;
    if (sombra != 0) y = limita(ponta(y, sombra));
    if (realce != 0 && y > 1 - FAIXA) {
      float d = 1 - y;
      d = ponta(d, -realce);
      if (realce < 0 && 1 - y < FAIXA) { float q = 1 - (1 - y) / FAIXA; d -= realce * 0.03f * q * q; }   // baixa um pouco o branco puro
      y = limita(1 - d);
    }
    if (contraste != 0) y = limita(y - contraste * 0.127f * (float) Math.sin(2 * Math.PI * y));
    return y;
  }

  private static float luz(float r, float g, float b) { return 0.299f * r + 0.587f * g + 0.114f * b; }

  /**
   * O cubo final em 512x512 (formato .sel): cor = entrada + forca * (visual - entrada). Sombras e realces escolhem o
   * ponto pela luminosidade (um ceu claro nao muda so porque o vermelho dele e baixo) e mantem a proporcao das cores;
   * depois o contraste por canal e a saturacao.
   * visual = cubo do filtro no mesmo formato (null = sem visual nenhum).
   */
  public static int[] compor(int[] visual, float forca, float sombra, float realce, float contraste, float saturacao) {
    float[] tl = new float[4097], tc = new float[4097];
    for (int i = 0; i <= 4096; i++) {
      tl[i] = 255f * curva(i / 4096f, sombra, realce, 0);
      tc[i] = 255f * curva(i / 4096f, 0, 0, contraste);
    }
    boolean pontas = sombra != 0 || realce != 0;
    int[] nivel = new int[64], p = new int[512 * 512];
    for (int i = 0; i < 64; i++) nivel[i] = Math.round(i * 255f / 63f);
    float s = 1 + saturacao, k = 4096f / 255f;
    for (int y = 0, i = 0; y < 512; y++)
      for (int x = 0; x < 512; x++, i++) {
        int r0 = nivel[x & 63], g0 = nivel[y & 63], b0 = nivel[(y / 64) * 8 + x / 64];
        float r = r0, g = g0, b = b0;
        if (visual != null) {
          int c = visual[i];
          r += forca * ((c >> 16 & 255) - r0);
          g += forca * ((c >> 8 & 255) - g0);
          b += forca * ((c & 255) - b0);
        }
        if (pontas) {
          float antes = luz(r, g, b), depois = tl[(int) (antes * k + 0.5f)];
          if (antes > 0.01f && depois != antes) {
            // multiplica para manter a cor; se um canal estouraria, o que falta de luz vai em direcao ao branco
            float ganho = depois / antes, teto = 255f / Math.max(r, Math.max(g, b));
            float usa = Math.min(ganho, teto);
            r *= usa;
            g *= usa;
            b *= usa;
            float falta = 255f - antes * usa;
            if (ganho > usa && falta > 0.01f) {
              float q = (depois - antes * usa) / falta;
              r += (255f - r) * q;
              g += (255f - g) * q;
              b += (255f - b) * q;
            }
          }
        }
        if (contraste != 0) {
          r = tc[(int) (r * k + 0.5f)];
          g = tc[(int) (g * k + 0.5f)];
          b = tc[(int) (b * k + 0.5f)];
        }
        if (saturacao != 0) {
          float cinza = luz(r, g, b);
          r = cinza + s * (r - cinza);
          g = cinza + s * (g - cinza);
          b = cinza + s * (b - cinza);
        }
        p[i] = 0xff000000 | byte8(r) << 16 | byte8(g) << 8 | byte8(b);
      }
    return p;
  }

  private static int byte8(float v) { return v <= 0 ? 0 : v >= 255 ? 255 : (int) (v + 0.5f); }
}
