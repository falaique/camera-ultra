package br.clone;

import android.content.SharedPreferences;

/**
 * Autor e direitos autorais gravados na foto (tags EXIF Artist 315 e Copyright 33432), com o texto que a pessoa escreveu
 * nos ajustes (clone_autor e clone_direitos; vazio = nada). No DNG, na montagem; no JPG e no HEIC, depois de gravado.
 * debug.clone.autoria=0 desliga.
 */
public final class Autor {
  private Autor() {}

  public static final int ARTIST = 0x013B, COPYRIGHT = 0x8298, MAXIMO = 64;

  /** Sem caracteres de controle, sem espacos nas pontas, no maximo 64 caracteres (sem cortar um par substituto). */
  public static String limpa(Object v) {
    if (v == null) return "";
    String s = v.toString().replaceAll("\\p{Cntrl}", " ").trim();
    if (s.length() > MAXIMO) {
      int fim = Character.isHighSurrogate(s.charAt(MAXIMO - 1)) ? MAXIMO - 1 : MAXIMO;
      s = s.substring(0, fim).trim();
    }
    return s;
  }

  /** Texto do EXIF: termina em zero. */
  public static byte[] ascii(String s) {
    byte[] b = s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    byte[] o = new byte[b.length + 1];
    System.arraycopy(b, 0, o, 0, b.length);
    return o;
  }

  /** br.clone.Dng (IFD principal). Qualquer falha deixa o DNG sem autor, nunca sem foto. */
  public static void dng(Object ifd0) {
    try {
      if (ifd0 == null || Fx.prop("debug.clone.autoria", 1f) == 0f) return;
      SharedPreferences p = Fx.prefs();
      if (p == null) return;
      String autor = limpa(p.getAll().get("clone_autor")), direitos = limpa(p.getAll().get("clone_direitos"));
      if (autor.length() == 0 && direitos.length() == 0) return;
      java.lang.reflect.Method raw = ifd0.getClass().getDeclaredMethod("raw", int.class, int.class, byte[].class);
      raw.setAccessible(true);
      if (autor.length() > 0) raw.invoke(ifd0, ARTIST, 2, ascii(autor));
      if (direitos.length() > 0) raw.invoke(ifd0, COPYRIGHT, 2, ascii(direitos));
      Fx.log("autoria no DNG");
    } catch (Throwable t) { Fx.log("autoria: " + t); }
  }

  // ---- JPG: as duas tags entram no EXIF depois que o arquivo foi gravado ----
  private static final int CABECALHO = 1 << 18;   // o EXIF e o MPF ficam nos primeiros 256 KB

  /** PostSavingModuleImageWrite: arquivo recem-gravado. So mexe em JPEG com EXIF; qualquer duvida, deixa como esta. */
  public static void jpg(java.io.File arquivo, android.content.ContentValues valores) {
    java.io.File novo = null;
    try {
      if (arquivo == null || Fx.prop("debug.clone.autoria", 1f) == 0f) return;
      SharedPreferences p = Fx.prefs();
      if (p == null) return;
      String autor = limpa(p.getAll().get("clone_autor")), direitos = limpa(p.getAll().get("clone_direitos"));
      if (autor.length() == 0 && direitos.length() == 0) return;
      boolean heif = ehHeic(arquivo);
      novo = new java.io.File(arquivo.getParentFile(), "." + arquivo.getName() + ".autor");
      if (!(heif ? heic(arquivo, novo, autor, direitos) : grava(arquivo, novo, autor, direitos))) return;
      long tamanho = novo.length();
      if (!novo.renameTo(arquivo)) { Fx.log("autoria: nao deu para trocar o arquivo"); return; }
      novo = null;
      if (valores != null && valores.containsKey("_size")) valores.put("_size", Long.valueOf(tamanho));
      Fx.log(heif ? "autoria no HEIC" : "autoria no JPG");
    } catch (Throwable t) { Fx.log("autoria: " + t); }
    finally { if (novo != null) novo.delete(); }
  }

  /** q8/v: o JPG que acompanha o DNG e gravado fora do PostSaving. */
  public static void jpgGravado(String pasta, String nome) {
    if (pasta != null && nome != null) jpg(new java.io.File(pasta, nome), null);
  }

  static boolean ehHeic(java.io.File arquivo) throws java.io.IOException {
    java.io.FileInputStream in = new java.io.FileInputStream(arquivo);
    try {
      byte[] c = new byte[12];
      new java.io.DataInputStream(in).readFully(c);
      return igual(c, 4, "ftypheic") || igual(c, 4, "ftypheix") || igual(c, 4, "ftypmif1") || igual(c, 4, "ftypheif");
    } catch (java.io.EOFException e) { return false; }
    finally { in.close(); }
  }

  /** Escreve em destino a foto de origem com autor e direitos no EXIF. false = nao era um JPEG que se possa alterar. */
  public static boolean grava(java.io.File origem, java.io.File destino, String autor, String direitos) throws java.io.IOException {
    java.io.FileInputStream in = new java.io.FileInputStream(origem);
    try {
      byte[] inicio = new byte[(int) Math.min(CABECALHO, origem.length())];
      new java.io.DataInputStream(in).readFully(inicio);
      int[] fim = new int[1];
      byte[] cabeca = cabecalho(inicio, autor.length() == 0 ? null : ascii(autor), direitos.length() == 0 ? null : ascii(direitos), fim);
      if (cabeca == null) return false;
      java.io.FileOutputStream out = new java.io.FileOutputStream(destino);
      try {
        out.write(cabeca);
        out.write(inicio, fim[0], inicio.length - fim[0]);
        byte[] b = new byte[1 << 16];
        for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
        out.getFD().sync();
      } finally { out.close(); }
      return true;
    } finally { in.close(); }
  }

  /**
   * Novo comeco do arquivo, que substitui inicio[0 .. fim[0]). O IFD0 e copiado para o fim do bloco EXIF com as duas
   * tags (nada do que ja existia muda de lugar) e o tamanho da primeira imagem no MPF (mapa de ganho do HDR) cresce
   * junto. null = sem EXIF, estrutura inesperada ou EXIF cheio.
   */
  public static byte[] cabecalho(byte[] d, byte[] autor, byte[] direitos, int[] fim) {
    try {
      if (d.length < 4 || (d[0] & 0xff) != 0xFF || (d[1] & 0xff) != 0xD8 || (autor == null && direitos == null)) return null;
      int exif = -1, fimExif = 0, mpf = -1, fimMpf = 0, i = 2;
      while (i + 4 <= d.length && (d[i] & 0xff) == 0xFF) {
        int marca = d[i + 1] & 0xff;
        if (marca == 0xDA || marca == 0xD9) break;
        int n = (d[i + 2] & 0xff) << 8 | (d[i + 3] & 0xff), prox = i + 2 + n;
        if (n < 2 || prox > d.length) break;
        if (marca == 0xE1 && exif < 0 && n >= 16 && igual(d, i + 4, "Exif\0\0")) { exif = i; fimExif = prox; }
        if (marca == 0xE2 && mpf < 0 && n >= 16 && igual(d, i + 4, "MPF\0")) { mpf = i; fimMpf = prox; }
        i = prox;
      }
      if (exif < 0) return null;
      if (mpf >= 0 && mpf < exif) return null;                        // ordem que nao se conhece

      int base = exif + 10, tam = fimExif - base;                     // inicio do TIFF
      byte[] tiff = tiff(d, base, tam, autor, direitos);
      if (tiff == null) return null;
      int novoTam = tiff.length, segmento = 2 + 6 + novoTam;   // campo de tamanho + "Exif" + TIFF
      if (segmento > 0xFFFF) return null;
      int cresce = segmento - ((fimExif - exif) - 2);

      int ate = mpf >= 0 ? fimMpf : fimExif;
      byte[] meio = java.util.Arrays.copyOfRange(d, fimExif, ate);
      if (mpf >= 0 && !primeiraImagem(meio, mpf - fimExif, cresce)) return null;

      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(ate + cresce);
      out.write(d, 0, exif);
      out.write(0xFF); out.write(0xE1); out.write(segmento >> 8); out.write(segmento & 0xff);
      out.write(d, exif + 4, 6);
      out.write(tiff);
      out.write(meio);
      fim[0] = ate;
      return out.toByteArray();
    } catch (Exception e) { return null; }
  }

  /** O bloco TIFF d[base .. base+tam] com o IFD0 copiado para o fim, ja com as duas tags. null = nao mexer. */
  static byte[] tiff(byte[] d, int base, int tam, byte[] autor, byte[] direitos) throws java.io.IOException {
    if (tam < 8) return null;
    boolean le = d[base] == 0x49 && d[base + 1] == 0x49;
    if (!le && !(d[base] == 0x4D && d[base + 1] == 0x4D)) return null;
    if (ler16(d, base + 2, le) != 42) return null;
    int ifd = ler32(d, base + 4, le);
    if (ifd < 8 || ifd + 2 > tam) return null;
    int n = ler16(d, base + ifd, le);
    if (n < 1 || n > 500 || ifd + 2 + 12 * n + 4 > tam) return null;

    java.util.TreeMap<Integer, byte[]> entradas = new java.util.TreeMap<Integer, byte[]>();
    for (int k = 0; k < n; k++) {
      byte[] e = java.util.Arrays.copyOfRange(d, base + ifd + 2 + 12 * k, base + ifd + 14 + 12 * k);
      entradas.put(Integer.valueOf(ler16(e, 0, le)), e);
    }
    byte[] proximo = java.util.Arrays.copyOfRange(d, base + ifd + 2 + 12 * n, base + ifd + 6 + 12 * n);
    int[] tags = { ARTIST, COPYRIGHT };
    byte[][] textos = { autor, direitos };
    int total = entradas.size();
    for (int k = 0; k < 2; k++) if (textos[k] != null && !entradas.containsKey(Integer.valueOf(tags[k]))) total++;

    int novoIfd = tam + (tam & 1), depois = novoIfd + 2 + 12 * total + 4;
    java.io.ByteArrayOutputStream dados = new java.io.ByteArrayOutputStream();
    for (int k = 0; k < 2; k++) {
      if (textos[k] == null) continue;
      byte[] e = new byte[12];
      por16(e, 0, tags[k], le);
      por16(e, 2, 2, le);
      por32(e, 4, textos[k].length, le);
      if (textos[k].length <= 4) System.arraycopy(textos[k], 0, e, 8, textos[k].length);
      else {
        por32(e, 8, depois + dados.size(), le);
        dados.write(textos[k]);
        if ((textos[k].length & 1) != 0) dados.write(0);
      }
      entradas.put(Integer.valueOf(tags[k]), e);
    }
    int novoTam = depois + dados.size();
    byte[] tiff = new byte[novoTam];
    System.arraycopy(d, base, tiff, 0, tam);
    por32(tiff, 4, novoIfd, le);
    por16(tiff, novoIfd, total, le);
    int o = novoIfd + 2;
    for (byte[] e : entradas.values()) { System.arraycopy(e, 0, tiff, o, 12); o += 12; }
    System.arraycopy(proximo, 0, tiff, o, 4);
    System.arraycopy(dados.toByteArray(), 0, tiff, depois, dados.size());
    return tiff;
  }

  // ---- HEIC: o bloco Exif novo vai num mdat no fim do arquivo e o iloc passa a apontar para ele ----
  /**
   * Escreve em destino o HEIC com o item Exif novo num mdat: so o endereco e o tamanho desse item mudam. O mdat entra
   * antes do sefd/mpvd finais (a Galeria le o bloco da Samsung pelo fim do arquivo). false = nao era um HEIC que se
   * possa alterar.
   */
  public static boolean heic(java.io.File origem, java.io.File destino, String autor, String direitos) throws java.io.IOException {
    java.io.RandomAccessFile f = new java.io.RandomAccessFile(origem, "r");
    try {
      long total = f.length(), o = 0, metaEm = -1, corte = -1;
      byte[] cab = new byte[16], meta = null;
      while (o + 8 <= total) {                                   // caixas do primeiro nivel
        f.seek(o); f.readFully(cab, 0, 8);
        long n = ler32(cab, 0, false) & 0xffffffffL;
        if (n == 1) { if (o + 16 > total) return false; f.readFully(cab, 8, 8); n = lerN(cab, 8, 8); }
        if (n < 8 || n > total - o) return false;
        if (igual(cab, 4, "meta")) {
          if (n > 1 << 20) return false;
          meta = new byte[(int) n]; f.seek(o); f.readFully(meta); metaEm = o;
        }
        if (!igual(cab, 4, "sefd") && !igual(cab, 4, "mpvd")) corte = -1;
        else if (corte < 0) corte = o;
        o += n;
      }
      if (meta == null || o != total) return false;
      if (corte < 0) corte = total;
      int[] onde = exifNoIloc(meta);                              // posicao do offset, do length, seus tamanhos, da base e tamanho
      if (onde == null) return false;
      long base = lerN(meta, onde[4], onde[5]), em = base + lerN(meta, onde[0], onde[2]), n = lerN(meta, onde[1], onde[3]);
      if (n < 12 || n > 1 << 20 || em < 0 || em > corte - n) return false;
      byte[] bloco = new byte[(int) n]; f.seek(em); f.readFully(bloco);
      int inicio = 4 + ler32(bloco, 0, false);                    // exif_tiff_header_offset
      if (inicio < 4 || inicio > bloco.length - 8) return false;
      byte[] t = tiff(bloco, inicio, bloco.length - inicio, autor.length() == 0 ? null : ascii(autor), direitos.length() == 0 ? null : ascii(direitos));
      if (t == null) return false;
      int novo = inicio + t.length;
      long desloc = corte + 8 - base;
      if (desloc < 0 || (onde[2] == 4 && desloc > 0xffffffffL)) return false;

      byte[] caixa = new byte[8 + novo];
      por32(caixa, 0, caixa.length, false);
      System.arraycopy("mdat".getBytes("US-ASCII"), 0, caixa, 4, 4);
      System.arraycopy(bloco, 0, caixa, 8, inicio);
      System.arraycopy(t, 0, caixa, 8 + inicio, t.length);
      porN(meta, onde[0], onde[2], desloc);
      porN(meta, onde[1], onde[3], novo);

      java.io.FileOutputStream out = new java.io.FileOutputStream(destino);
      try {
        copia(f, 0, metaEm, out);
        out.write(meta);
        copia(f, metaEm + meta.length, corte, out);
        out.write(caixa);
        copia(f, corte, total, out);
        out.getFD().sync();
      } finally { out.close(); }
      return true;
    } finally { f.close(); }
  }

  private static void copia(java.io.RandomAccessFile f, long de, long ate, java.io.OutputStream out) throws java.io.IOException {
    byte[] b = new byte[1 << 16];
    f.seek(de);
    while (de < ate) {
      int n = (int) Math.min(b.length, ate - de);
      f.readFully(b, 0, n); out.write(b, 0, n); de += n;
    }
  }

  /** {pos. do offset, pos. do length, bytes do offset, bytes do length, pos. da base, bytes da base} do item Exif. */
  private static int[] exifNoIloc(byte[] m) {
    int p = (ler32(m, 0, false) == 1 ? 16 : 8) + 4;              // depois de version/flags da meta
    int iinf = -1, iloc = -1;
    while (p + 8 <= m.length) {
      int n = ler32(m, p, false);
      if (n < 8 || n > m.length - p) return null;
      if (igual(m, p + 4, "iinf")) iinf = p; else if (igual(m, p + 4, "iloc")) iloc = p;
      p += n;
    }
    if (iinf < 0 || iloc < 0) return null;
    int exif = -1, q = iinf + (m[iinf + 8] == 0 ? 14 : 16);
    for (int fimIinf = iinf + ler32(m, iinf, false); q + 20 <= fimIinf; ) {
      int n = ler32(m, q, false), v = m[q + 8];
      if (n < 20 || n > fimIinf - q) return null;
      if (v >= 2 && igual(m, q + (v == 2 ? 16 : 18), "Exif")) exif = v == 2 ? ler16(m, q + 12, false) : ler32(m, q + 12, false);
      q += n;
    }
    if (exif < 0) return null;
    int ver = m[iloc + 8], tOff = (m[iloc + 12] >> 4) & 15, tLen = m[iloc + 12] & 15;
    int tBase = (m[iloc + 13] >> 4) & 15, tInd = ver == 1 || ver == 2 ? m[iloc + 13] & 15 : 0;
    if (ver > 2 || (tOff != 4 && tOff != 8) || (tLen != 4 && tLen != 8)) return null;
    int itens = ver < 2 ? ler16(m, iloc + 14, false) : ler32(m, iloc + 14, false);
    q = iloc + (ver < 2 ? 16 : 18);
    for (int k = 0; k < itens && k < 4096; k++) {
      int id = ver < 2 ? ler16(m, q, false) : ler32(m, q, false);
      q += ver < 2 ? 2 : 4;
      int metodo = 0;
      if (ver > 0) { metodo = ler16(m, q, false) & 15; q += 2; }
      int ref = ler16(m, q, false), baseEm = q + 2;
      q = baseEm + tBase;
      int pedacos = ler16(m, q, false);
      q += 2;
      if (id == exif) {
        if (metodo != 0 || ref != 0 || pedacos != 1) return null;
        return new int[] { q + tInd, q + tInd + tOff, tOff, tLen, baseEm, tBase };
      }
      q += pedacos * (tInd + tOff + tLen);
    }
    return null;
  }

  private static long lerN(byte[] d, int o, int n) {
    long v = 0;
    for (int i = 0; i < n; i++) v = v << 8 | (d[o + i] & 0xff);
    return v;
  }
  private static void porN(byte[] d, int o, int n, long v) {
    for (int i = n - 1; i >= 0; i--) { d[o + i] = (byte) v; v >>>= 8; }
  }

  /** MPF: o tamanho da primeira imagem (a foto) passa a contar os bytes novos; as posicoes das outras sao relativas. */
  private static boolean primeiraImagem(byte[] m, int o, int cresce) {
    int base = o + 8;
    boolean le = m[base] == 0x49;
    int ifd = base + ler32(m, base + 4, le), n = ler16(m, ifd, le);
    for (int k = 0; k < n; k++) {
      int e = ifd + 2 + 12 * k;
      if (ler16(m, e, le) != 0xB002) continue;
      int lista = base + ler32(m, e + 8, le);
      por32(m, lista + 4, ler32(m, lista + 4, le) + cresce, le);
      return true;
    }
    return false;
  }

  private static boolean igual(byte[] d, int o, String s) {
    for (int i = 0; i < s.length(); i++) if (d[o + i] != (byte) s.charAt(i)) return false;
    return true;
  }
  private static int ler16(byte[] d, int o, boolean le) {
    return le ? (d[o] & 0xff) | (d[o + 1] & 0xff) << 8 : (d[o] & 0xff) << 8 | (d[o + 1] & 0xff);
  }
  private static int ler32(byte[] d, int o, boolean le) {
    return le ? ler16(d, o, true) | ler16(d, o + 2, true) << 16 : ler16(d, o, false) << 16 | ler16(d, o + 2, false);
  }
  private static void por16(byte[] d, int o, int v, boolean le) {
    d[o + (le ? 0 : 1)] = (byte) v; d[o + (le ? 1 : 0)] = (byte) (v >> 8);
  }
  private static void por32(byte[] d, int o, int v, boolean le) {
    if (le) { por16(d, o, v & 0xffff, true); por16(d, o + 2, v >>> 16, true); }
    else { por16(d, o, v >>> 16, false); por16(d, o + 2, v & 0xffff, false); }
  }
}
