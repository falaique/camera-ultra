package br.clone;

/** Contas do zoom estilingue (sem Android). Zooms em x1000; arrasto positivo = para cima. */
public final class EstilingueCalc {
  private static final float MORTO = 0.02f;

  private EstilingueCalc() {}

  private static final double RECORTE = 0.055, LEVE = 0.025;   // meia largura da trava das meias, em ln(zoom)

  /** Meia largura da trava de uma lente fisica, em ln(zoom): de 4,5% (devagar) a 21,5% (rapido). */
  private static double otica(float forca) {
    return 0.045 + 0.17 * Math.max(0f, Math.min(1f, (forca - 0.12f) / 1.23f));
  }

  /** Ja parado numa lente fisica (preso), o dedo (cru) ainda nao andou o bastante para soltar? Solta mais longe do que
   *  pega, sem passar de 60% do caminho ate a lente vizinha. */
  public static boolean presoNaOtica(int preso, int cru, int[] oticas, float forca) {
    boolean otica = false;
    double solta = otica(forca) * (1.35 + 0.25 * Math.max(0f, Math.min(1f, (forca - 0.12f) / 1.23f)));
    for (int m : oticas)
      if (m == preso) otica = true; else solta = Math.min(solta, 0.6 * Math.abs(Math.log(m / (double) preso)));
    return otica && Math.abs(Math.log(cru / (double) preso)) <= solta;
  }

  /**
   * Trava magnetica: cada marca segura o dedo num patamar (largo nas lentes oticas, curto nas milimetragens do meio) e o
   * trecho entre duas marcas e esticado para ir de uma a outra sem pulo.
   */
  public static int ima(int z, int[] fortes, int[] meias) {
    return ima(z, fortes, meias, 1f);
  }

  /** Quanto as travas seguram pela velocidade do dedo (dp/ms): devagar quase nada, para escolher o mm; rapido, forte. */
  public static float forcaIma(float v) {
    float t = Math.max(0f, Math.min(1f, (v - 0.08f) / 0.72f));
    return 0.12f + 1.23f * t * t * (3 - 2 * t);
  }

  public static int ima(int z, int[] fortes, int[] meias, float forca) {
    double x = Math.log(z), a = 0, b = 0, pa = 0, pb = 0;
    int za = 0, zb = 0;
    for (int[] l : new int[][] {fortes, meias}) for (int m : l) {
      double p = l == fortes ? otica(forca) : (recorteOtico(m) ? RECORTE : LEVE) * forca;
      if (l != fortes && coladaNaOtica(m, fortes, forca)) continue;   // 120 mm ao lado da 115 roubaria a trava
      if (m <= z && m > za) { za = m; a = Math.log(m); pa = p; }
      if (m > z && (zb == 0 || m < zb)) { zb = m; b = Math.log(m); pb = p; }
    }
    if (za > 0 && zb > 0) {
      double vao = b - a, k = Math.min(1.0, 0.75 * vao / (pa + pb));
      pa *= k; pb *= k;
      if (x - a <= pa) return za;
      if (b - x <= pb) return zb;
      return (int) Math.round(Math.exp(a + (x - a - pa) / (vao - pa - pb) * vao));
    }
    if (za == 0 && zb == 0) return z;
    int m = za > 0 ? za : zb;   // antes da primeira ou depois da ultima
    double p = za > 0 ? pa : pb, d = x - Math.log(m), f = Math.abs(d);
    if (f <= p) return m;
    return f < 2 * p ? (int) Math.round(m * Math.exp(Math.signum(d) * (f - p) * 2)) : z;
  }

  private static boolean coladaNaOtica(int m, int[] oticas, float forca) {
    for (int o : oticas) if (o != m && Math.abs(Math.log(m / (double) o)) < 0.6 * otica(forca)) return true;
    return false;
  }

  /** Milimetros (equivalente a 35 mm) do zoom, como a camera informa: 13 na ultra-wide, 23 x zoom, 25 x zoom na frontal. */
  public static int mm(int z, boolean frontal) {
    if (frontal) return Math.round(25f * z / 1000f);
    if (z <= 605) return 13;
    if (z >= 1000) return Math.round(23f * z / 1000f);
    // ultrawide: os mesmos pontos do botao de fusao (0,74x = 16 mm, 0,8x = 18 mm)
    if (z <= 740) return Math.round(13f + (z - 600) * 3f / 140f);
    if (z <= 800) return Math.round(16f + (z - 740) * 2f / 60f);
    return Math.round(18f + (z - 800) * 5f / 200f);
  }

  /** Zoom escolhido ao arrastar: logaritmico, curso inteiro leva do inicial ao limite. */
  public static int alvo(int inicio, float arrasto, float curso, int min, int max) {
    float f = curso <= 0 ? 0f : Math.max(-1f, Math.min(1f, arrasto / curso));
    if (Math.abs(f) <= MORTO) return inicio;
    float a = (Math.abs(f) - MORTO) / (1f - MORTO);
    double lim = f > 0 ? max : min;
    int z = (int) Math.round(inicio * Math.pow(lim / inicio, a));
    z = Math.max(min, Math.min(max, z));
    return Math.abs(f) >= 1f ? (int) lim : z;
  }

  /** Arrasto do botao pela aresta longa: em pe, para cima aproxima; deitado, para a direita. O outro eixo nao conta. */
  public static float arrasto(boolean deitado, float x0, float y0, float x, float y) {
    return deitado ? x - x0 : y0 - y;
  }

  /** Pinca: o zoom segue o quadrado da abertura dos dedos, com as mesmas travas do botao; quase parada = o de antes. */
  public static int pinca(int inicio, float razao, int min, int max, int[] marcas, int[] meias) {
    if (razao <= 0f || Math.abs(Math.log(razao)) < 0.03) return inicio;
    double z = inicio * (double) razao * razao;
    int c = (int) Math.round(Math.max(min, Math.min((double) max, z)));
    return Math.max(min, Math.min(max, ima(c, marcas, meias, 0.6f)));
  }

  /** Zoom proprio da lente ultrawide: abaixo de 1x (zoom x1000) segue a camera, na escala da lente (base = 0,6 do app
   *  = 1,0 dela); de 1x para cima, ou zoom desconhecido, a lente inteira. */
  /** A ultrawide ao vivo so entra longe da troca para a tele (erro 4 da camera em 31/12): zoom do app e do pedido abaixo do limite. */
  public static boolean uvPede(int zoomApp, float razaoDoPedido, int limite) {
    return zoomApp < limite && razaoDoPedido * 1000f < limite;
  }

  public static float zoomUltra(int zoom, float base) {
    if (zoom <= 0 || zoom >= 1000 || base <= 0f) return 1f;
    return Math.max(0.6f, zoom / 1000f / base);
  }

  private static final float ALTURA_BOTAO = 0.715f;   // em pe: fracao da tela, logo acima do obturador

  /** Centro {x, y} do botao na janela. rot = Surface.ROTATION_*; q* = a previa na tela. Deitado fica no mesmo lugar
   *  fisico de quando em pe: junto do obturador (a direita no 90, a esquerda no 270), dentro da previa. */
  public static float[] centroBotao(int rot, int larg, int alt, float qEsq, float qTopo, float qDir, float qBase, float folga) {
    if (larg <= alt) return new float[] {larg / 2f, Math.min(qBase - folga, alt * ALTURA_BOTAO)};
    float x = rot == 3 ? Math.max(qEsq + folga, larg * (1f - ALTURA_BOTAO)) : Math.min(qDir - folga, larg * ALTURA_BOTAO);
    return new float[] {x, alt / 2f};
  }

  /** Onde desenhar, antes de girar -90 x rot em volta do centro, para a imagem em pe cobrir o retangulo da tela. */
  public static float[] antesDoGiro(int rot, float esq, float topo, float dir, float base) {
    if (rot % 2 == 0) return new float[] {esq, topo, dir, base};
    float cx = (esq + dir) / 2f, cy = (topo + base) / 2f, w = base - topo, h = dir - esq;
    return new float[] {cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f};
  }

  /** Retangulo {esq, topo, dir, base} do corte sobre a previa; abrindo o zoom e a previa toda. */
  public static float[] moldura(int inicio, int alvo, int larg, int alt) {
    float f = Math.min(1f, inicio / (float) Math.max(1, alvo));
    float w = Math.max(larg * f, 36f), h = Math.max(alt * f, 48f);
    w = Math.min(w, larg); h = Math.min(h, alt);
    float x = (larg - w) / 2f, y = (alt - h) / 2f;
    return new float[] {x, y, x + w, y + h};
  }

  private static final float TAU_MS = 40f;
  private static final double OMEGA = 9, ZETA = 0.8;   // mola: rapidez e amortecimento

  /** Mola solta do repouso: parte com inercia e assenta. */
  private static double mola(float t) {
    if (t <= 0f) return 0;
    if (t >= 1f) return 1;
    double wd = OMEGA * Math.sqrt(1 - ZETA * ZETA);
    double resto = Math.exp(-ZETA * OMEGA * t) * (Math.cos(wd * t) + ZETA * OMEGA / wd * Math.sin(wd * t));
    return 1 - resto * suave((1f - t) / 0.15f);   // no ultimo trecho fecha exatamente no alvo
  }

  /** Escala da imagem durante a soltura (t de 0 a 1); fator = alvo/inicio. Sem quique: chega no alvo e fica, a imagem
   *  nunca inverte o sentido. */
  public static float escala(float t, float fator) {
    return (float) Math.exp(Math.log(fator) * Math.min(1.0, mola(t)));
  }

  /** Borrao de movimento: sobe junto com o disparo e fica cheio ate a lente nova chegar, saindo no fim. */
  public static float borrao(float t) {
    float sobe = suave((t - 0.01f) / 0.2f), desce = suave((1f - t) / 0.25f);
    return Math.min(sobe, desce);
  }

  private static float suave(float x) {
    float v = Math.max(0f, Math.min(1f, x));
    return v * v * (3f - 2f * v);
  }

  /** A moldura persegue o dedo: aproximacao exponencial em escala logaritmica, dtMs desde o ultimo quadro. */
  public static float seguir(float atual, float alvo, float dtMs) {
    if (atual <= 0f || alvo <= 0f) return alvo;
    double k = 1.0 - Math.exp(-Math.max(0f, dtMs) / TAU_MS);
    return (float) (atual * Math.pow(alvo / atual, k));
  }

  /** Quanto arrastar ate o limite: para baixo curto (1x a 0,6x em ~7% da tela), para cima 35% da tela. */
  public static float curso(int inicio, int limite, int altura) {
    if (limite >= inicio) return altura * 0.35f;
    double oitavas = Math.log(inicio / (double) Math.max(1, limite)) / Math.log(2);
    return altura * (float) Math.min(0.2, 0.048 + 0.03 * oitavas);
  }

  /** Onde fica, numa tela que representa zoomTela, uma imagem feita em zoomImagem: {esq, topo, dir, base}. */
  public static float[] dentro(int zoomImagem, int zoomTela, int larg, int alt) {
    float f = zoomTela / (float) Math.max(1, zoomImagem);
    float x = (larg - larg * f) / 2f, y = (alt - alt * f) / 2f;
    return new float[] {x, y, x + larg * f, y + alt * f};
  }

  /** Quanto mover a camada (do tamanho da previa) para o centro dela coincidir com o da previa ampliada. */
  public static float desloca(float pivo, int tamanho, float escala) {
    return (tamanho / 2f - pivo) * (escala - 1f);
  }

  /** Alvo do arrasto com a trava das lentes; de volta ao ponto de partida, e exatamente o zoom de antes (desistir). */
  public static int gesto(int inicio, float arrasto, float curso, int min, int max, int[] marcas, int[] meias) {
    return gesto(inicio, arrasto, curso, min, max, marcas, meias, 1f);
  }

  public static int gesto(int inicio, float arrasto, float curso, int min, int max, int[] marcas, int[] meias, float forca) {
    int cru = alvo(inicio, arrasto, curso, min, max);
    return cru == inicio ? inicio : Math.max(min, Math.min(max, ima(cru, marcas, meias, forca)));
  }

  /** O mesmo, segurando a lente fisica que o botao ja mostra (preso) ate um arrasto claro. */
  public static int gesto(int inicio, float arrasto, float curso, int min, int max, int[] marcas, int[] meias, float forca, int preso) {
    int cru = alvo(inicio, arrasto, curso, min, max);
    if (cru != inicio && preso != inicio && presoNaOtica(preso, cru, marcas, forca)) return preso;
    return gesto(inicio, arrasto, curso, min, max, marcas, meias, forca);
  }

  /** A memoria da vista aberta so e trocada por outra tao aberta quanto ela ou mais (ela vence sozinha). */
  public static boolean trocaMemoria(boolean tem, int zoomNovo, int zoomGuardado) {
    return !tem || zoomNovo <= zoomGuardado;
  }

  /** Graus entre duas orientacoes do aparelho (quaternions unitarios): giro, inclinacao e rolagem juntos. */
  public static float angulo(float[] a, float[] b) {
    double d = Math.abs(a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3]);
    return (float) Math.toDegrees(2 * Math.acos(Math.min(1.0, d)));
  }

  /** "LxA" (debug.clone.uvtam); vazio ou invalido = 640x480. */
  public static int[] tamanho(String s) {
    try {
      String[] p = s.trim().toLowerCase(java.util.Locale.US).split("x");
      int w = Integer.parseInt(p[0]), h = Integer.parseInt(p[1]);
      if (p.length == 2 && w >= 64 && w <= 4096 && h >= 64 && h <= 4096) return new int[] {w, h};
    } catch (RuntimeException ignorado) {}
    return new int[] {640, 480};
  }

  private static final int SAIDA_MS = 200;   // da lente nova na tela ate o fim do voo

  /** Onde esta o voo (0..1). Espera em 0,8, com o borrao cheio, ate a lente nova chegar (chegada &lt; 0 = ainda nao);
   *  dai fecha em no maximo SAIDA_MS, a partir de onde estiver. */
  public static float tempo(long decorrido, int dura, long chegada) {
    if (chegada < 0 || decorrido < chegada) return Math.min(0.8f, decorrido / (float) dura);
    float t0 = Math.min(0.8f, chegada / (float) dura);
    float resto = Math.max(1f, Math.min((1f - t0) * dura, SAIDA_MS));
    return Math.min(1f, t0 + (1f - t0) * ((decorrido - chegada) / resto));
  }

  /** A focal que a camera informa (mm; 0 = nao informa) ja e a do alvo. No S25 o CONTROL_ZOOM_RATIO vem sempre 1,0. */
  public static boolean zoomNaTela(int mmReal, int alvo, boolean frontal) {
    if (mmReal <= 0 || frontal) return true;
    int m = mm(alvo, false);
    return Math.abs(mmReal - m) <= Math.max(1, Math.round(m * 0.05f));
  }

  /** Fim da espera do voo. certoHa = ha quantos ms lente e zoom estao certos (-1 = ainda nao): a exposicao so
   *  segura mais 400 ms. */
  public static boolean chegou(long d, long certoHa, long msSemMudarExposicao, int esperaMax) {
    return d > esperaMax || d >= 250 && certoHa >= 0 && (msSemMudarExposicao >= 150 || certoHa >= 400);
  }

  /** A copia ao vivo serve ao voo se for tao aberta quanto o que a tela deve mostrar (senao sobraria borda). */
  public static boolean aceita(int zoomFoto, int desejado) {
    return zoomFoto <= desejado * 1.02f;
  }

  /** Recorte com qualidade otica: o dobro de uma lente (2x da principal, 10x da tele de 5x). */
  public static boolean recorteOtico(int z) {
    return z == 2000 || z == 10000;
  }

  private static final int[] COR_Z = {10000, 15000, 30000, 50000, 70000, 90000};
  private static final int[] COR = {0xFFFFFFFF, 0xFFFFD500, 0xFFFFB000, 0xFFFF8A00, 0xFFFF5500, 0xFFFF1A1A};

  /** Cor do quadro e dos numeros: branco ate 10x e dai ate o vermelho conforme a imagem piora, em transicao continua. */
  public static int cor(int z) {
    if (z <= COR_Z[0]) return COR[0];
    for (int i = 1; i < COR_Z.length; i++) if (z <= COR_Z[i]) {
      float t = (z - COR_Z[i - 1]) / (float) (COR_Z[i] - COR_Z[i - 1]);
      int r = 0xFF000000;
      for (int d = 0; d <= 16; d += 8) {
        int a = (COR[i - 1] >> d) & 255, b = (COR[i] >> d) & 255;
        r |= Math.round(a + (b - a) * t) << d;
      }
      return r;
    }
    return COR[COR.length - 1];
  }

  private static final int[] MM_PADRAO = {13, 16, 18, 23, 28, 35, 46, 69, 115, 120, 180, 230};
  private static final int[] MM_LENTES = {13, 23, 69, 115};
  private static final int[] TOQUE_FRENTE = {1000, 1220, 1400};

  /** Zoom (x1000) de uma distancia em mm. A ultrawide tem os pontos do botao de fusao; de 23 mm para cima o zoom e
   *  arredondado PARA CIMA em passos de 10: o EXIF trunca 23 x zoom (180 mm em 7826 gravava 179). */
  public static int zoomDeMm(int mm) {
    switch (mm) {
      case 13: return 600;
      case 16: return 740;
      case 18: return 800;
      default: break;
    }
    if (mm < 16) return 600 + Math.round((mm - 13) * 140f / 3f);
    if (mm < 18) return 740 + Math.round((mm - 16) * 30f);
    if (mm < 23) return 800 + Math.round((mm - 18) * 40f);
    return (mm * 100 + 22) / 23 * 10;
  }

  public static final int MAX_FOCAIS = 15;

  /** Marcar mais uma distancia ainda cabe no limite? As 4 lentes sempre contam. */
  public static boolean cabeFocal(java.util.Collection<Integer> ligadas, int mm) {
    java.util.HashSet<Integer> s = new java.util.HashSet<Integer>(ligadas);
    for (int l : MM_LENTES) s.add(l);
    return s.contains(mm) || s.size() < MAX_FOCAIS;
  }

  /** Toque com "percorre todas": a proxima distancia marcada em ordem crescente, dentro do que o modo permite; da
   *  ultima volta a primeira. So para a traseira. */
  public static int toqueTodas(int atual, String csv, int min, int max) {
    int primeira = 0;
    for (int z : focais(csv)) {
      if (z < min || z > max) continue;
      if (primeira == 0) primeira = z;
      if (z > atual + atual / 66) return z;
    }
    return primeira == 0 ? atual : primeira;
  }

  /** Zoom que o voo desenha no comeco: aproximando a tela ainda mostra o de antes; abrindo, o que a moldura ja mostrava. */
  public static int partida(int de, int para, float vista) {
    return para >= de ? de : Math.max(para, Math.min(de, Math.round(vista)));
  }

  /** Zoom desenhado no instante t do voo: vai de "desde" ate "para" sem nunca voltar. */
  public static int quadroZoom(float t, int desde, int para) {
    if (desde == para) return para;
    return Math.max(1, Math.round(desde * escala(t, para / (float) desde)));
  }

  /** O zoom que a tela desenha: nunca mais aberto do que a imagem que existe (piso), para nao sobrar preto. */
  public static int zoomTela(int z, int piso) {
    return Math.max(z, piso);
  }

  /** A lista da pessoa ("16,28,50", em mm) em zoom, em ordem; as lentes fisicas sempre entram. Vazia = a padrao. */
  public static int[] focais(String csv) {
    java.util.TreeSet<Integer> s = new java.util.TreeSet<Integer>();
    for (String t : (csv == null ? "" : csv).split(",")) {
      try {
        int mm = Integer.parseInt(t.trim());
        if (mm >= 13) s.add(Math.min(100000, zoomDeMm(Math.min(2300, mm))));
      } catch (NumberFormatException ignorado) {}
    }
    for (int mm : s.isEmpty() ? MM_PADRAO : MM_LENTES) s.add(zoomDeMm(mm));
    int[] r = new int[s.size()];
    int i = 0;
    for (int z : s) r[i++] = z;
    return r;
  }

  /** As focais que nao sao uma lente fisica (travas leves e quadros finos). */
  public static int[] semLentes(int[] focais) {
    int n = 0;
    int[] r = new int[focais.length];
    for (int z : focais) if (z != 600 && z != 1000 && z != 3000 && z != 5000) r[n++] = z;
    return java.util.Arrays.copyOf(r, n);
  }

  /** Onde entra o botao extra z na barra (zooms x1000 em ordem): -1 se ja ha um a 1,5%, se z passa do maximo do modo
   *  (max 0 ou >= 10000 = sem limite) ou se fica abaixo do primeiro botao. */
  public static int posFocal(int[] zooms, int z, int max) {
    if (max > 0 && max < 10000 && z > max) return -1;
    int i = 0;
    for (int v : zooms) {
      if (Math.abs(v - z) * 1000L <= v * 15L) return -1;
      if (v < z) i++;
    }
    return i == 0 ? -1 : i;
  }

  /** O botao pos fica marcado se o zoom esta entre ele e o proximo (o ultimo, ate fim). -1 se o extra nao esta na barra. */
  public static int marcaFocal(int[] zooms, int pos, int extra, int zoom, int fim) {
    boolean tem = false;
    for (int v : zooms) tem |= v == extra;
    if (!tem || pos < 0 || pos >= zooms.length) return -1;
    int ate = pos + 1 < zooms.length ? zooms[pos + 1] - 1 : fim;
    return zoom >= zooms[pos] && zoom <= ate ? 1 : 0;
  }

  private static int faixa(int z) {
    return z < 1000 ? 0 : z < 3000 ? 1 : z < 5000 ? 2 : 3;
  }

  /** Toque no botao: a proxima focal da lente em uso; fora de uma delas, a padrao das Configuracoes. */
  public static int toque(int atual, int padrao, boolean frontal) {
    return toque(atual, padrao, frontal, focais(""));
  }

  public static int toque(int atual, int padrao, boolean frontal, int[] focais) {
    int[] g = TOQUE_FRENTE;
    if (!frontal) {
      int n = 0;
      int[] r = new int[focais.length];
      for (int z : focais) if (faixa(z) == faixa(atual)) r[n++] = z;
      if (n == 0) return atual;
      g = java.util.Arrays.copyOf(r, n);
    }
    for (int i = 0; i < g.length; i++) if (Math.abs(atual - g[i]) <= g[i] / 66) return g[(i + 1) % g.length];
    for (int m : g) if (m == padrao) return m;
    for (int m : g) if (m > atual) return m;
    return g[0];
  }

  /** Soltura com inercia: rapida vai so ate a proxima parada (subindo ou descendo); lenta vale onde soltou; esticada
   *  chega ao fim: quase todo o curso para cima, ou mais que "longo" px para baixo. */
  public static int lance(int inicio, int alvo, float arrasto, float curso, long ms, int[] paradas, float longo) {
    if (alvo == inicio) return alvo;
    boolean sobe = alvo > inicio;
    if (!sobe && -arrasto >= longo) return paradas[0];   // puxada longa para baixo: a vista mais aberta
    if (ms >= 260 || sobe && arrasto >= 0.85f * curso) return alvo;
    int r = 0;
    for (int m : paradas)
      if (sobe ? m > inicio * 1.02f && (r == 0 || m < r) : m < inicio * 0.98f && m > r) r = m;
    return r == 0 ? alvo : r;
  }

  /** Forca do borrao (0 a 1) pelo tamanho do salto: quase nada de 13 para 16 mm, inteira de 6x para cima. */
  public static float forca(float fator) {
    return (float) Math.min(1.0, Math.abs(Math.log(fator)) / Math.log(6.0));
  }

  /** Quanto da lente principal ainda aparece no zoom out: inteira de 1,15x para cima, nada de 23 mm para baixo. */
  public static float principal(int z) {
    return Math.max(0f, Math.min(1f, (z - 1000) / 150f));
  }

  public static String rotulo(int z) {
    if (z >= 20000 || z % 1000 < 50 || z % 1000 >= 950) return Math.round(z / 1000f) + "x";
    int d = Math.round(z / 100f);
    return d % 10 == 0 ? (d / 10) + "x" : (d / 10) + "," + (d % 10) + "x";
  }
}
