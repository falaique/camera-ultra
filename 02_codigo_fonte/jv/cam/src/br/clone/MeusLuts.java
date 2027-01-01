package br.clone;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A pasta de LUTs da pessoa (Android/data/.../files/luts, PNG 512x512 no formato dos filtros): quais existem e com que
 * numero, carregar um arquivo escolhido no celular e remover um (o arquivo vai para luts/removidos, nada se perde).
 */
public final class MeusLuts {
  private MeusLuts() {}

  static final String INDICE = "ids.txt";
  private static final long MAIOR_ARQUIVO = 80L << 20;
  private static final int MAIOR_IMAGEM = 1728;   // HALD de nivel 12

  static File pasta(Context c) { return c.getExternalFilesDir("luts"); }

  private static String leTexto(File f) {
    if (!f.isFile()) return "";   // sem lista ainda; null = existe mas nao deu para ler
    try (FileInputStream e = new FileInputStream(f)) {
      byte[] b = new byte[(int) Math.min(f.length(), 1 << 20)];
      int n = 0;
      for (int r; n < b.length && (r = e.read(b, n, b.length - n)) > 0; ) n += r;
      return new String(b, 0, n, "UTF-8");
    } catch (IOException x) {
      Fx.log("lut: ler lista " + x);
      return null;
    }
  }

  private static void gravaTexto(File f, String t) throws IOException {
    File parcial = new File(f.getPath() + ".parcial");
    try (FileOutputStream s = new FileOutputStream(parcial)) {
      s.write(t.getBytes("UTF-8"));
      s.getFD().sync();   // uma lista vazia por queda de energia renumeraria tudo
    }
    if (!parcial.renameTo(f)) throw new IOException("não deu para gravar a lista");
  }

  private static String[] imagens(File pasta) {
    String[] todos = pasta.list();
    List<String> l = new ArrayList<>();
    if (todos != null)
      for (String n : todos) {
        File f = new File(pasta, n);
        if (n.toLowerCase(Locale.ROOT).endsWith(".png") && f.isFile() && f.length() > 0) l.add(n);
      }
    return l.toArray(new String[0]);
  }

  /** Os LUTs que estao na pasta, na ordem da faixa, cada um com o seu numero (anota os novos). */
  static synchronized List<LutIndice.Item> lista(Context c) {
    File pasta = pasta(c);
    if (pasta == null) return new ArrayList<>();
    File indice = new File(pasta, INDICE);
    String antes = leTexto(indice);
    Map<String, LutIndice.Item> m = LutIndice.le(antes == null ? "" : antes);
    List<LutIndice.Item> l = LutIndice.presentes(m, imagens(pasta), Perfis.MAIOR_LUT);
    String depois = LutIndice.texto(m);
    if (antes != null && !depois.equals(antes)) {   // sem ler a lista, nao grava por cima dela
      try { gravaTexto(indice, depois); } catch (IOException x) { Fx.log("lut: indice " + x); }
    }
    return l;
  }

  /** O nome que aparece na faixa: o dos carregados pela camera vai inteiro; o dos outros perde o "NN_" de ordem. */
  static String titulo(LutIndice.Item i) {
    String n = i.arquivo.substring(0, i.arquivo.length() - 4);
    return i.carregado ? n : Perfis.titulo(i.arquivo);
  }

  private static String nomeDe(Context c, Uri u) {
    try (Cursor q = c.getContentResolver().query(u, new String[] { OpenableColumns.DISPLAY_NAME }, null, null, null)) {
      if (q != null && q.moveToFirst() && q.getString(0) != null) return q.getString(0);
    } catch (Throwable t) { Fx.log("lut: nome " + t); }
    String p = u.getLastPathSegment();
    return p == null ? "LUT" : p;
  }

  /** Corta a leitura de um arquivo grande demais. */
  private static InputStream comTeto(InputStream e) {
    return new FilterInputStream(e) {
      private long lido;
      private void conta(int n) throws IOException {
        if (n > 0 && (lido += n) > MAIOR_ARQUIVO) throw new CuboArquivo.Invalido("arquivo grande demais");
      }
      @Override public int read() throws IOException {
        int b = super.read();
        if (b >= 0) conta(1);
        return b;
      }
      @Override public int read(byte[] b, int o, int t) throws IOException {
        int n = super.read(b, o, t);
        conta(n);
        return n;
      }
    };
  }

  private static InputStream abre(Context c, Uri u) throws IOException {
    InputStream e = c.getContentResolver().openInputStream(u);
    if (e == null) throw new CuboArquivo.Invalido("não deu para abrir o arquivo");
    return comTeto(e);
  }

  private static int[] imagem(Context c, Uri u) throws IOException {
    BitmapFactory.Options o = new BitmapFactory.Options();
    o.inJustDecodeBounds = true;
    try (InputStream e = abre(c, u)) { BitmapFactory.decodeStream(e, null, o); }
    if (o.outWidth <= 0 || o.outWidth != o.outHeight || o.outWidth > MAIOR_IMAGEM)
      throw new CuboArquivo.Invalido("essa imagem não é um filtro LUT válido");
    o.inJustDecodeBounds = false;
    o.inScaled = false;
    o.inPreferredConfig = Bitmap.Config.ARGB_8888;
    Bitmap b;
    try (InputStream e = abre(c, u)) { b = BitmapFactory.decodeStream(e, null, o); }
    if (b == null) throw new CuboArquivo.Invalido("não deu para ler a imagem");
    int w = b.getWidth(), h = b.getHeight();
    int[] p = new int[w * h];
    b.getPixels(p, 0, w, 0, 0, w, h);
    b.recycle();
    return CuboArquivo.deImagem(p, w, h);
  }

  /** Converte o arquivo escolhido e poe na pasta. Devolve o nome que vai aparecer na faixa. */
  static String carrega(Context c, Uri u) throws IOException {
    File pasta = pasta(c);
    if (pasta == null) throw new CuboArquivo.Invalido("sem acesso à pasta do app");
    String original = nomeDe(c, u), m = original.toLowerCase(Locale.ROOT);
    int[] quadros;
    if (m.endsWith(".png") || m.endsWith(".jpg") || m.endsWith(".jpeg")) quadros = imagem(c, u);
    else {
      try (InputStreamReader r = new InputStreamReader(abre(c, u), "UTF-8")) { quadros = CuboArquivo.quadros(CuboArquivo.ler(r)); }
    }
    return grava(c, pasta, CuboArquivo.nomeSeguro(original), quadros);
  }

  private static synchronized String grava(Context c, File pasta, String base, int[] quadros) throws IOException {
    lista(c);   // o que ja esta na pasta ganha numero antes do novo
    java.util.Set<String> emUso = new java.util.HashSet<>(java.util.Arrays.asList(PerfilCor.ROTULOS));   // nomes ja na faixa
    emUso.add("Original");
    for (LutIndice.Item i : lista(c)) emUso.add(titulo(i));
    String nome = base;
    for (int k = 2; new File(pasta, nome + ".png").exists() || emUso.contains(nome); k++) nome = base + " (" + k + ")";
    File f = new File(pasta, nome + ".png"), parcial = new File(f.getPath() + ".parcial");
    Bitmap b = Bitmap.createBitmap(quadros, 512, 512, Bitmap.Config.ARGB_8888);
    try (FileOutputStream s = new FileOutputStream(parcial)) {
      if (!b.compress(Bitmap.CompressFormat.PNG, 100, s)) throw new IOException("não deu para gravar o LUT");
    } finally { b.recycle(); }
    File indice = new File(pasta, INDICE);
    String antes = leTexto(indice);
    if (antes == null) { parcial.delete(); throw new IOException("não deu para ler a lista"); }
    Map<String, LutIndice.Item> m = LutIndice.le(antes);
    LutIndice.Item item = LutIndice.incluiAte(m, f.getName(), true, new java.util.HashSet<>(java.util.Arrays.asList(imagens(pasta))), Perfis.MAIOR_LUT);
    if (item == null) { parcial.delete(); throw new CuboArquivo.Invalido("limite de " + Perfis.MAIOR_LUT + " LUTs atingido"); }
    gravaTexto(indice, LutIndice.texto(m));
    if (!parcial.renameTo(f)) throw new IOException("não deu para gravar o LUT");
    Perfis.esquece(Perfis.BASE_LUT + item.n);   // com o limite atingido o numero pode ter sido de outro
    return nome;
  }

  /** O LUT que aparece na faixa com este nome, ou null (filtros da Samsung e perfis de cor). */
  static LutIndice.Item porNome(Context c, String nome) {
    for (LutIndice.Item i : lista(c)) if (titulo(i).equals(nome)) return i;
    return null;
  }

  /** Nome que ainda nao existe em "pasta": um LUT guardado nunca apaga outro. */
  static File livre(File pasta, String nome) {
    File f = new File(pasta, nome);
    int ponto = nome.lastIndexOf('.');
    String base = ponto < 0 ? nome : nome.substring(0, ponto), ext = ponto < 0 ? "" : nome.substring(ponto);
    for (int k = 2; f.exists(); k++) f = new File(pasta, base + " (" + k + ")" + ext);
    return f;
  }

  /** Tira um LUT da faixa (o numero dele fica reservado; o arquivo e guardado em luts/removidos). */
  static synchronized boolean remove(Context c, LutIndice.Item i) {
    File pasta = pasta(c);
    if (pasta == null) return false;
    File de = new File(pasta, i.arquivo), guarda = new File(pasta, "removidos");
    if (!guarda.isDirectory() && !guarda.mkdirs()) return false;
    File para = livre(guarda, i.arquivo);
    if (!de.renameTo(para)) return false;
    Perfis.esquece(Perfis.BASE_LUT + i.n);
    return true;
  }
}
