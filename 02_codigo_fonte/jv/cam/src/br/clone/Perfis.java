package br.clone;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Os perfis de cor na faixa de filtros da camera, no lugar dos filmes de fabrica. Cada um vira um filtro no formato da
 * Samsung (PNG 512x512 = cubo 64x64x64), gerado no aparelho com a mesma conta do PerfilCor. O motor de filtros do app
 * mostra ao vivo na previa; a foto recebe o perfil pelo PerfilCor (o servico do sistema nao conhece filtro nosso) e o
 * DNG pelo XMP. debug.clone.perfis 0 volta os filtros de fabrica.
 */
public final class Perfis {
  private static final int BASE = 200;      // id do filtro = BASE + estilo (os de fabrica comecam em 101)
  private static final int VERSAO = 1;      // mudou a conta = muda o nome do arquivo (e gravado de novo)
  private static final String PACOTE = "com.samsung.android.provider.filterprovider";
  private static volatile int estilo = PerfilCor.NENHUM, intensidade = 100;

  /** O perfil ligado na faixa de filtros (PerfilCor.NENHUM sem filtro ou com um filtro de fabrica). */
  static int estilo() { return estilo; }

  /** A posicao do controle de intensidade do filtro, de 0 a 1. */
  static float forca() { return intensidade / 100f; }

  public static boolean nosso(int id) { return id > BASE && id <= BASE + PerfilCor.PB || id > BASE_LUT && id <= BASE_LUT + MAIOR_LUT; }   // 301.. = LUTs da pessoa (a lista pode ainda nao ter sido pedida)

  static String arquivo(int e) { return "clone_perfil" + VERSAO + "_" + e + ".sel"; }

  private static int limita(int v, int max) { return v < 0 ? 0 : v > max ? max : v; }

  /** Uma cor (0 a 255) com a curva a no brilho e a saturacao do estilo: BT.601 de faixa cheia, como o JPG. */
  public static int cor(int e, float a, int r, int g, int b) {
    float y = 0.299f * r + 0.587f * g + 0.114f * b;
    float cb = -0.168736f * r - 0.331264f * g + 0.5f * b, cr = 0.5f * r - 0.418688f * g - 0.081312f * b;
    float x = y / 255f, s = x * x * (3 - 2 * x);
    y = (x + a * (s - x)) * 255f;
    float k = PerfilCor.ganhoCor(e, cb, cr);
    cb *= k;
    cr *= k;
    return 0xff000000 | limita(Math.round(y + 1.402f * cr), 255) << 16
        | limita(Math.round(y - 0.344136f * cb - 0.714136f * cr), 255) << 8 | limita(Math.round(y + 1.772f * cb), 255);
  }

  /** O cubo em 512x512, como os .sel de fabrica: no quadro de 64x64, x = vermelho e y = verde; 8x8 quadros = azul. */
  public static int[] cubo(int e, float a) {
    int[] nivel = new int[64], p = new int[512 * 512];
    for (int i = 0; i < 64; i++) nivel[i] = Math.round(i * 255f / 63f);
    for (int y = 0, i = 0; y < 512; y++)
      for (int x = 0; x < 512; x++, i++) p[i] = cor(e, a, nivel[x & 63], nivel[y & 63], nivel[(y / 64) * 8 + x / 64]);
    return p;
  }

  // ---- LUTs da pessoa: PNG 512x512 (formato .sel) numa pasta privada do app; nada vai no APK ----
  static final int BASE_LUT = 300, MAIOR_LUT = 99;   // 400 ja e o "sem filtro" do motor
  private static final java.util.Map<Integer, File> luts = new java.util.concurrent.ConcurrentHashMap<>();   // id -> copia no cache
  private static final java.util.Map<Integer, String> nomes = new java.util.concurrent.ConcurrentHashMap<>();
  private static int[] tabelaLut;
  private static String tabelaDe = "";

  /** "01_05 Sombras teal.png" -> "05 Sombras teal": o que vem antes de "_" so ordena. */
  public static String titulo(String arquivo) {
    String n = arquivo.substring(0, arquivo.lastIndexOf('.') < 0 ? arquivo.length() : arquivo.lastIndexOf('.'));
    int i = n.indexOf('_');
    return i >= 0 && i <= 3 ? n.substring(i + 1) : n;
  }

  private static synchronized void achaLuts(Context c, File cache, List<Object[]> l) throws IOException {
    luts.clear();
    nomes.clear();
    visualGuardado = null;
    tabelaDe = "";
    File pasta = MeusLuts.pasta(c);
    if (pasta == null) return;
    java.util.Set<String> usadas = new java.util.HashSet<>();
    for (LutIndice.Item item : MeusLuts.lista(c)) {   // o numero de cada LUT e fixo (ids.txt)
      if (item.n > MAIOR_LUT) continue;
      File f = new File(pasta, item.arquivo);
      File copia = new File(cache, "clone_lut" + item.n + "_" + f.length() + "_" + f.lastModified() + ".sel");
      try {
        if (copia.length() != f.length()) copia(f, copia);
      } catch (IOException x) {
        Fx.log("lut: copiar " + item.n + " " + x);
        copia.delete();
        continue;
      }
      int id = BASE_LUT + item.n;
      luts.put(id, copia);
      nomes.put(id, MeusLuts.titulo(item));
      usadas.add(copia.getName());
      motorDe.put("[TEMP]" + copia.getName(), id);
      l.add(new Object[] { id, nomes.get(id), PACOTE + ".[TEMP]" + copia.getName(), 1, "Single", "Samsung", PACOTE, 1, 0, 1, null,
          "min=0,max=100,default=100,step=2", AJUSTE, AJUSTE, AJUSTE, AJUSTE, id });
    }
    File[] velhas = cache.listFiles();
    if (velhas != null) for (File f : velhas) if (f.getName().startsWith("clone_lut") && !usadas.contains(f.getName())) f.delete();
  }

  private static void copia(File de, File para) throws IOException {
    try (java.io.FileInputStream e = new java.io.FileInputStream(de); FileOutputStream s = new FileOutputStream(para)) {
      byte[] b = new byte[65536];
      for (int n; (n = e.read(b)) > 0;) s.write(b, 0, n);
    }
  }

  /** A tabela pronta para a foto em YUV: LUT ligado, ou perfil com sombras/realces/contraste/saturacao mexidos.
   *  null = sem isso (o perfil puro segue pela curva do PerfilCor). */
  static synchronized int[] tabelaDaFoto() {
    int id = atual;
    if (!nosso(id)) return null;
    int[] v = valores(id);
    boolean lut = id > BASE_LUT;
    if (!lut && !ajustado(v)) return null;
    String chave = id + " " + java.util.Arrays.toString(v);
    if (!chave.equals(tabelaDe)) {
      int[] visual = visual(id);
      if (visual == null) return null;
      tabelaLut = tabelaYuv(cubo(visual, v), 1f);
      tabelaDe = chave;
    }
    return tabelaLut;
  }

  static String lutNome() { return nome(atual); }

  private static String nome(int id) {
    if (id > BASE_LUT) { String n = nomes.get(id); return n != null ? n : "?"; }
    return nosso(id) ? PerfilCor.ROTULOS[id - BASE] : "?";
  }

  // ---- sombras, realces, contraste e saturacao (br.clone.Tom): o motor recebe um cubo ja com eles ----
  private static final String AJUSTE = "min=-100,max=100,default=0,step=2";
  private static final java.util.Map<String, Integer> motorDe = new java.util.concurrent.ConcurrentHashMap<>();   // "[TEMP]arquivo.sel" -> id
  private static final java.util.Map<Integer, int[]> guardados = new java.util.concurrent.ConcurrentHashMap<>();   // id -> {intensidade, s, r, c, sat}
  private static final java.util.Map<Integer, String> noMotor = new java.util.concurrent.ConcurrentHashMap<>();   // o nome que o motor tem, por id
  private static volatile int atual, pedido;
  private static volatile String ultimoTexto = "";
  private static volatile Object[] fila;                     // o ultimo cubo pedido {controlador, id, valores}
  private static android.os.Handler forno, principal;
  private static File pastaCache;
  private static int[] visualGuardado;
  private static int visualDe;

  /** "intensity=60,temperature=-10,contrast=0,saturation=4,grain_power=0" -> {60,-10,0,4,0}; null se nao for isso. */
  public static int[] le(String p) {
    if (p == null || p.indexOf("intensity=") < 0) return null;
    String[] chaves = { "intensity=", "temperature=", "contrast=", "saturation=", "grain_power=" };
    int[] v = { 100, 0, 0, 0, 0 };
    for (int k = 0; k < chaves.length; k++) {
      int i = p.indexOf(chaves[k]);
      if (i < 0) continue;
      i += chaves[k].length();
      int sinal = i < p.length() && p.charAt(i) == '-' ? -1 : 1, n = 0, x = 0;
      if (sinal < 0) i++;
      for (; i < p.length() && p.charAt(i) >= '0' && p.charAt(i) <= '9' && n < 4; i++, n++) x = x * 10 + p.charAt(i) - '0';
      if (n > 0) v[k] = Math.max(k == 0 ? 0 : -100, Math.min(100, sinal * x));
    }
    return v;
  }

  private static boolean ajustado(int[] v) { return v[1] != 0 || v[2] != 0 || v[3] != 0 || v[4] != 0; }

  private static String texto(int intensidade) { return "intensity=" + intensidade + ",temperature=0,contrast=0,saturation=0,grain_power=0"; }

  private static int[] valores(int id) {
    int[] v = guardados.get(id);
    return v != null ? v : new int[] { intensidade, 0, 0, 0, 0 };
  }

  private static String assado(int id, int[] v) {
    File origem = luts.get(id);   // o nome da copia muda com o conteudo: um numero reaproveitado nao herda o cubo antigo
    return "clone_tom" + id + "_c2_" + v[0] + "_" + v[1] + "_" + v[2] + "_" + v[3] + "_" + v[4]
        + (origem == null ? "" : "_" + Integer.toHexString(origem.getName().hashCode())) + ".sel";
  }

  private static boolean temAssado(String motor) { return motor != null && motor.startsWith("[TEMP]clone_tom"); }

  /** O cubo do filtro sem intensidade nem ajuste (512x512). */
  private static synchronized int[] visual(int id) {
    if (visualGuardado != null && visualDe == id) return visualGuardado;
    int[] p;
    if (id <= BASE_LUT) p = cubo(id - BASE, PerfilCor.contraste(id - BASE));
    else {
      File arquivo = luts.get(id);
      if (arquivo == null) return null;
      Bitmap b = android.graphics.BitmapFactory.decodeFile(arquivo.getPath());
      if (b == null || b.getWidth() != 512 || b.getHeight() != 512) { Fx.log("lut: imagem invalida " + arquivo.getName()); return null; }
      p = new int[512 * 512];
      b.getPixels(p, 0, 512, 0, 0, 512, 512);
      b.recycle();
    }
    visualGuardado = p;
    visualDe = id;
    return p;
  }

  private static int[] cubo(int[] visual, int[] v) {
    return Tom.compor(visual, v[0] / 100f, v[1] / 100f, v[2] / 100f, v[3] / 100f, v[4] / 100f);
  }

  private static Object motorDe(Object controlador) throws Exception {
    java.lang.reflect.Field h = controlador.getClass().getDeclaredField("h");   // p8.j0.h = SecEffectProcessor
    h.setAccessible(true);
    return h.get(controlador);
  }

  private static void tres(Object motor, String metodo, String v) throws Exception {
    motor.getClass().getMethod(metodo, String.class, String.class, String.class).invoke(motor, v, v, v);
  }

  /**
   * p8.j0.setFilter e os nossos pedidos. setEffect(nome) trata arquivo temporario como "meu filtro" e o procura na
   * pasta do app OFICIAL (MyFilterImpl::onLoad: loadFromFile fail): a previa ficava sem o filtro. O caminho da
   * passagem entre filtros le o LUT da pasta certa, entao os nossos vao por ele (o mesmo arquivo nas tres posicoes).
   */
  public static void liga(Object motor, String nome) {
    try {
      if (motor == null) return;
      if (nome == null) {   // LUT removido que ainda estava escolhido: sem filtro, como o id 0 de fabrica
        motor.getClass().getMethod("setEffect", int.class).invoke(motor, 400);
        return;
      }
      if (!nome.startsWith("[TEMP]clone_")) {
        motor.getClass().getMethod("setEffect", String.class).invoke(motor, nome);
        return;
      }
      tres(motor, "setEffectForTransition", nome);
      tres(motor, "setEffectParameterForTransition", ultimoTexto.length() > 0 ? ultimoTexto : texto(100));
      motor.getClass().getMethod("setEffectParameter", String.class).invoke(motor, "transition_effect=0");
    } catch (Throwable t) { Fx.log("perfis: liga " + t); }
  }

  private static void parametros(Object controlador, String valor) throws Exception {
    Object motor = motorDe(controlador);
    if (motor == null) return;
    tres(motor, "setEffectParameterForTransition", valor);
    motor.getClass().getMethod("setEffectParameter", String.class).invoke(motor, valor);
  }

  private static void usa(Object controlador, int id, String arquivoMotor) throws Exception {
    if (arquivoMotor == null) return;
    liga(motorDe(controlador), arquivoMotor);
    noMotor.put(id, arquivoMotor);
  }

  private static synchronized void preparaFornos() {
    if (forno != null) return;
    android.os.HandlerThread t = new android.os.HandlerThread("clone-cubo");
    t.start();
    forno = new android.os.Handler(t.getLooper());
    principal = new android.os.Handler(android.os.Looper.getMainLooper());
  }

  /** Grava o cubo com os ajustes fora da tela e entrega ao motor; so o ultimo pedido importa. */
  private static final Runnable ASSA = new Runnable() {
    @Override public void run() {
      final Object[] p = fila;
      if (p == null || pastaCache == null) return;
      fila = null;
      try {
        final int id = (Integer) p[1];
        final int[] v = (int[]) p[2];
        File f = new File(pastaCache, assado(id, v));
        if (f.length() == 0) {
          int[] visual = visual(id);
          if (visual == null) return;
          Bitmap b = Bitmap.createBitmap(cubo(visual, v), 512, 512, Bitmap.Config.ARGB_8888);
          File parcial = new File(f.getPath() + ".parcial");
          try (FileOutputStream o = new FileOutputStream(parcial)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
          finally { b.recycle(); }
          if (!parcial.renameTo(f)) return;
          limpaAssados(f.getName());
        }
        final String nomeMotor = "[TEMP]" + f.getName();
        principal.post(new Runnable() {
          @Override public void run() {
            try {
              if (atual != id || !java.util.Arrays.equals(guardados.get(id), v)) return;
              ultimoTexto = texto(100);
              usa(p[0], id, nomeMotor);
              parametros(p[0], ultimoTexto);
              Fx.log("perfis: " + nome(id) + " com ajustes " + java.util.Arrays.toString(v));
            } catch (Throwable t) { Fx.log("perfis: entrega " + t); }
          }
        });
      } catch (Throwable t) { Fx.log("perfis: cubo " + t); }
    }
  };

  /** O numero de um LUT removido pode passar a outro: nada do antigo fica guardado. */
  static void esquece(int id) {
    guardados.remove(id);
    noMotor.remove(id);
    visualGuardado = null;
    tabelaDe = "";
    File[] todos = pastaCache == null ? null : pastaCache.listFiles();
    if (todos != null) for (File f : todos) if (f.getName().startsWith("clone_tom" + id + "_")) f.delete();
  }

  private static void limpaAssados(String fica) {
    File[] todos = pastaCache.listFiles();
    if (todos == null) return;
    java.util.List<File> velhos = new ArrayList<>();
    for (File f : todos) if (f.getName().startsWith("clone_tom") && !f.getName().equals(fica)) velhos.add(f);
    java.util.Collections.sort(velhos, new java.util.Comparator<File>() {
      @Override public int compare(File a, File b) { return Long.compare(b.lastModified(), a.lastModified()); }
    });
    for (int i = 6; i < velhos.size(); i++) velhos.get(i).delete();   // o motor pode estar com um dos ultimos
  }

  /** p8.j0.setEffectParameter (filtro escolhido): guarda os valores e devolve o que o motor deve receber. */
  public static String ajuste(Object controlador, String p) {
    try {
      int[] v = le(p);
      if (v == null) return p;
      intensidade = v[0];
      int id = atual;
      if (!nosso(id)) return p;
      guardados.put(id, v);
      String motorAgora = noMotor.get(id), saida;
      if (!ajustado(v)) {
        if (temAssado(motorAgora)) usa(controlador, id, baseMotor(id));
        saida = texto(v[0]);
      } else {
        String quer = "[TEMP]" + assado(id, v);
        if (quer.equals(motorAgora)) saida = texto(100);
        else if (pastaCache != null && new File(pastaCache, assado(id, v)).length() > 0) {
          usa(controlador, id, quer);
          saida = texto(100);
        } else {
          preparaFornos();
          fila = new Object[] { controlador, id, v };
          forno.removeCallbacks(ASSA);
          forno.post(ASSA);
          saida = temAssado(motorAgora) ? texto(100) : texto(v[0]);
        }
      }
      ultimoTexto = saida;
      try { Object motor = motorDe(controlador); if (motor != null) tres(motor, "setEffectParameterForTransition", saida); }
      catch (Throwable t) { Fx.log("perfis: passagem " + t); }
      return saida;
    } catch (Throwable t) {
      Fx.log("perfis: ajuste " + t);
      return p;
    }
  }

  private static String baseMotor(int id) {
    for (java.util.Map.Entry<String, Integer> e : motorDe.entrySet()) if (e.getValue() == id) return e.getKey();
    return null;
  }

  /** na.e.setGradientColor: os controles dos nossos filtros ficam brancos (sem o azul-vermelho da temperatura). */
  public static int tipo(int deFabrica) { return Fx.prop("debug.clone.perfis", 1f) != 0f ? 0 : deFabrica; }

  /** p8.j0.c(id), usado na passagem entre filtros: qual filtro esta sendo pedido. */
  public static void pedindo(int id) { pedido = id; }

  public static String paraMotor(String p) {
    try {
      int id = pedido;
      int[] v = le(p);
      if (v == null || !nosso(id)) return p;
      guardados.put(id, v);
      return temAssado(noMotor.get(id)) ? texto(100) : texto(v[0]);
    } catch (Throwable t) {
      Fx.log("perfis: passagem " + t);
      return p;
    }
  }

  /** x8.p, logo depois de ligar o motor de filtros: o primeiro pedido chega antes de ele desenhar e se perde (a
   *  previa voltava sem o filtro ao trocar de modo, de camera ou voltar ao app). Repete quando ja esta desenhando. */
  public static void religa(final Object controlador) {
    preparaFornos();
    for (int espera : new int[] { 450, 1300 }) principal.postDelayed(new Runnable() {
      @Override public void run() {
        try {
          int id = atual;
          String motor = noMotor.get(id);
          if (!nosso(id) || motor == null) return;
          liga(motorDe(controlador), motor);
          if (ultimoTexto.length() > 0) parametros(controlador, ultimoTexto);
        } catch (Throwable t) { Fx.log("perfis: religa " + t); }
      }
    }, espera);
  }

  /** br.clone.PerfilCor.dng: os ajustes do filtro ligado, na escala do Lightroom (-100 a 100). */
  static int[] ajustes() { return nosso(atual) ? valores(atual) : new int[] { 100, 0, 0, 0, 0 }; }

  /** O XMP do DNG com o LUT ligado como perfil; null sem LUT. */
  static String xmpDoLut() {
    int id = atual;
    if (id <= BASE_LUT || !nosso(id)) return null;
    int[] visual = visual(id), v = valores(id);
    return visual == null ? null : TabelaDng.xmp(nome(id), visual, v[0], v[1], v[2], v[3], v[4]);
  }

  private static final int GRADE = 33;

  /** Cor do quadro 512x512 para r, g, b em 0..255, com interpolacao nos 8 vizinhos; devolve {r,g,b}. */
  private static void amostra(int[] p, float r, float g, float b, float[] saida) {
    float x = r * 63f / 255f, y = g * 63f / 255f, z = b * 63f / 255f;
    int i = Math.min(62, (int) x), j = Math.min(62, (int) y), k = Math.min(62, (int) z);
    float fx = x - i, fy = y - j, fz = z - k;
    saida[0] = saida[1] = saida[2] = 0;
    for (int q = 0; q < 8; q++) {
      int di = q & 1, dj = q >> 1 & 1, dk = q >> 2 & 1, azul = k + dk;
      int c = p[((azul >> 3) * 64 + j + dj) * 512 + (azul & 7) * 64 + i + di];
      float peso = (di == 1 ? fx : 1 - fx) * (dj == 1 ? fy : 1 - fy) * (dk == 1 ? fz : 1 - fz);
      saida[0] += peso * (c >> 16 & 255);
      saida[1] += peso * (c >> 8 & 255);
      saida[2] += peso * (c & 255);
    }
  }

  /** Quanto cada ponto (Y,U,V) muda (BT.601 de faixa cheia, como o JPG), em 1/16 de nivel: indice (y*33+u)*33+v. */
  public static int[] tabelaYuv(int[] quadros, float forca) {
    int[] t = new int[GRADE * GRADE * GRADE * 3];
    float[] s = new float[3];
    for (int yi = 0, o = 0; yi < GRADE; yi++)
      for (int ui = 0; ui < GRADE; ui++)
        for (int vi = 0; vi < GRADE; vi++, o += 3) {
          float y = yi * 8, u = ui * 8 - 128, v = vi * 8 - 128;
          float r = limitaF(y + 1.402f * v), g = limitaF(y - 0.344136f * u - 0.714136f * v), b = limitaF(y + 1.772f * u);
          amostra(quadros, r, g, b, s);
          float dr = s[0] - r, dg = s[1] - g, db = s[2] - b;
          t[o] = Math.round(16 * forca * (0.299f * dr + 0.587f * dg + 0.114f * db));
          t[o + 1] = Math.round(16 * forca * (-0.168736f * dr - 0.331264f * dg + 0.5f * db));
          t[o + 2] = Math.round(16 * forca * (0.5f * dr - 0.418688f * dg - 0.081312f * db));
        }
    return t;
  }

  private static float limitaF(float v) { return v < 0 ? 0 : v > 255 ? 255 : v; }

  /** A mudanca no canal c para (y,u,v) em 0..255, interpolada nos 8 vizinhos; em 1/8192 de nivel. */
  private static int muda(int[] t, int c, int y, int u, int v) {
    int yi = y >> 3, fy = y & 7, fu = u & 7, fv = v & 7;
    int o = ((yi * GRADE + (u >> 3)) * GRADE + (v >> 3)) * 3 + c, du = GRADE * 3, dy = GRADE * GRADE * 3;
    int a = (t[o] * (8 - fv) + t[o + 3] * fv) * (8 - fu) + (t[o + du] * (8 - fv) + t[o + du + 3] * fv) * fu;
    o += dy;
    int b = (t[o] * (8 - fv) + t[o + 3] * fv) * (8 - fu) + (t[o + du] * (8 - fv) + t[o + du + 3] * fv) * fu;
    return a * (8 - fy) + b * fy;
  }

  /** O LUT num buffer 4:2:0 com cor entrelacada (8 bits, ou P010 com dez). false = tamanho inesperado. */
  public static boolean aplicaLut(final java.nio.ByteBuffer bb, final int w, final int h, final int linha, final int faixa,
      final boolean dez, final int[] t, final boolean vPrimeiro) {
    long cor = (long) linha * faixa, fim = cor + (long) linha * (h / 2);
    if (w < 2 || h < 2 || linha < (dez ? 2 * w : w) || bb.capacity() < fim) return false;
    Thread[] fios = new Thread[4];
    final int pares = h / 2;
    for (int f = 0; f < fios.length; f++) {
      final int de = pares * f / fios.length, ate = pares * (f + 1) / fios.length;
      fios[f] = new Thread() { @Override public void run() { faixaLut(bb.duplicate(), w, linha, (long) linha * faixa, dez, t, vPrimeiro, de, ate); } };
      fios[f].start();
    }
    try { for (Thread f : fios) f.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    return true;
  }

  private static void faixaLut(java.nio.ByteBuffer d, int w, int linha, long cor, boolean dez, int[] t, boolean vPrimeiro, int de, int ate) {
    d.clear();
    int passo = dez ? 2 : 1, bytes = w * passo, max = dez ? 1023 : 255, escala = dez ? 4 : 1;
    byte[][] l = { new byte[bytes], new byte[bytes] };
    byte[] c = new byte[bytes];
    for (int par = de; par < ate; par++) {
      for (int k = 0; k < 2; k++) { d.position((2 * par + k) * linha); d.get(l[k], 0, bytes); }
      d.position((int) cor + par * linha);
      d.get(c, 0, bytes);
      for (int x = 0; x + 1 < w; x += 2) {
        int o = x * passo;
        int a = le(c, o, dez), b = le(c, o + passo, dez);
        int u = vPrimeiro ? b : a, v = vPrimeiro ? a : b, u8 = u / escala, v8 = v / escala, soma = 0;
        for (int k = 0; k < 2; k++)
          for (int p = 0; p < 2; p++) {
            int y = le(l[k], o + p * passo, dez), y8 = y / escala;
            soma += y8;
            grava(l[k], o + p * passo, limita(y + (muda(t, 0, y8, u8, v8) * escala + 4096 >> 13), max), dez);
          }
        int ym = soma >> 2;
        u = limita(u + (muda(t, 1, ym, u8, v8) * escala + 4096 >> 13), max);
        v = limita(v + (muda(t, 2, ym, u8, v8) * escala + 4096 >> 13), max);
        grava(c, o, vPrimeiro ? v : u, dez);
        grava(c, o + passo, vPrimeiro ? u : v, dez);
      }
      for (int k = 0; k < 2; k++) { d.position((2 * par + k) * linha); d.put(l[k], 0, bytes); }
      d.position((int) cor + par * linha);
      d.put(c, 0, bytes);
    }
  }

  private static int le(byte[] b, int i, boolean dez) { return dez ? ((b[i] & 0xff) | (b[i + 1] & 0xff) << 8) >> 6 : b[i] & 0xff; }

  private static void grava(byte[] b, int i, int v, boolean dez) {
    if (dez) { v <<= 6; b[i] = (byte) v; b[i + 1] = (byte) (v >> 8); } else b[i] = (byte) v;
  }

  private static void grava(File f, int e) throws IOException {
    Bitmap b = Bitmap.createBitmap(cubo(e, PerfilCor.contraste(e)), 512, 512, Bitmap.Config.ARGB_8888);
    File parcial = new File(f.getPath() + ".parcial");
    try (FileOutputStream o = new FileOutputStream(parcial)) {
      if (!b.compress(Bitmap.CompressFormat.PNG, 100, o)) throw new IOException("PNG " + f.getName());
    } finally { b.recycle(); }
    if (!parcial.renameTo(f)) throw new IOException("renomear " + f.getName());
  }

  /** Uma linha da tabela do provedor de filtros (mesmas colunas de br.clone.Fix). Titulo 0: aparece o nome. */
  private static Object[] linha(int e) {
    int id = BASE + e;
    return new Object[] { id, PerfilCor.ROTULOS[e], PACOTE + ".[TEMP]" + arquivo(e), 1, "Single", "Samsung", PACOTE, 1, 0, 1, null,
        "min=0,max=100,default=100,step=2", AJUSTE, AJUSTE, AJUSTE, AJUSTE, id };
  }

  /** br.clone.Fix.rows: os perfis no lugar dos filtros de fabrica. false = deixar os de fabrica. */
  public static boolean linhas(Context c, List<Object[]> l) {
    try {
      if (c == null || Fx.prop("debug.clone.perfis", 1f) == 0f) return false;
      File pasta = c.getExternalCacheDir();
      if (pasta == null) return false;
      pastaCache = pasta;
      motorDe.clear();
      long t = android.os.SystemClock.uptimeMillis();
      for (int e = PerfilCor.RETRATO; e <= PerfilCor.PB; e++) {
        File f = new File(pasta, arquivo(e));
        if (f.length() == 0) grava(f, e);
        motorDe.put("[TEMP]" + arquivo(e), BASE + e);
        l.add(linha(e));
      }
      achaLuts(c, pasta, l);
      Fx.log("perfis: " + l.size() + " filtros (" + (android.os.SystemClock.uptimeMillis() - t) + " ms)");
      return true;
    } catch (Throwable t) {
      Fx.log("perfis: " + t);
      l.clear();
      return false;
    }
  }

  /** p8.j0.setFilter: o filtro ligado na previa (parametro = FilterParameter, pode ser null). */
  public static void filtro(int id, Object parametro) {
    boolean lut = id > BASE_LUT && nosso(id);
    int e = !lut && nosso(id) ? id - BASE : PerfilCor.NENHUM, i = 100;
    try {
      if (parametro != null) i = limita((Integer) parametro.getClass().getMethod("intensity").invoke(parametro), 100);
    } catch (Throwable t) { Fx.log("perfis: intensidade " + t); }
    intensidade = i;
    estilo = e;
    atual = nosso(id) ? id : 0;
    nossoLigado = lut || e != PerfilCor.NENHUM;
    if (e != PerfilCor.NENHUM) Fx.log("perfis: " + PerfilCor.ROTULOS[e] + " " + i + "%");
    if (lut) Fx.log("perfis: " + lutNome() + " " + i + "%");
  }

  /** filter/c.g: o motor so le arquivo temporario quando o nome comeca por [TEMP] (com "pacote," na frente ele
   *  corta os 6 primeiros caracteres e nao acha nada). Os outros filtros passam como estao. */
  public static String motor(String nome) {
    int i = nome == null ? -1 : nome.indexOf("[TEMP]clone_");
    if (i < 0) return nome;
    String base = nome.substring(i);
    Integer id = motorDe.get(base);
    if (id == null) return base;
    int[] v = guardados.get(id);
    String usar = base;
    if (v != null && ajustado(v) && pastaCache != null && new File(pastaCache, assado(id, v)).length() > 0) usar = "[TEMP]" + assado(id, v);
    noMotor.put(id, usar);
    return usar;
  }

  /** oa.a: as miniaturas da faixa usam outro processador, com a mesma regra do [TEMP] (sem anotar nada no motor). */
  public static String miniatura(String nome) {
    int i = nome == null ? -1 : nome.indexOf("[TEMP]clone_");
    return i < 0 ? nome : nome.substring(i);
  }

  /** p8.j0.getFilterInfo (a foto): os nossos vao como "sem filtro", quem aplica e o PerfilCor. */
  public static int daFoto(int id) { return nosso(id) ? 0 : id; }

  // ---- a faixa de filtros aberta nao pode cair em cima dos controles (pedido do Ique, 26/12) ----
  private static View vigiado, faixa, lista, abas;
  private static volatile boolean nossoLigado;
  private static long procuradoAbas;
  private static long procurado;
  private static final ArrayList<View> escondidas = new ArrayList<>();
  private static final ViewTreeObserver.OnPreDrawListener VIGIA = new ViewTreeObserver.OnPreDrawListener() {
    @Override public boolean onPreDraw() {
      arruma();
      return true;
    }
  };

  /** Thread principal, a cada sessao de previa nova: passa a vigiar a tela da camera. */
  static void vigia(Activity a) {
    try {
      FaixaLut.confere(a);
      View d = a.getWindow().getDecorView();
      if (d == vigiado) return;
      vigiado = d;
      faixa = lista = null;
      escondidas.clear();
      d.getViewTreeObserver().addOnPreDrawListener(VIGIA);
    } catch (Throwable t) { Fx.log("perfis: vigia " + t); }
  }

  private static View acha(View raiz, String nome) {
    int id = raiz.getResources().getIdentifier(nome, "id", raiz.getContext().getPackageName());
    return id == 0 ? null : raiz.findViewById(id);
  }

  private static void arruma() {
    try {
      if (faixa == null || !faixa.isAttachedToWindow() || lista == null || !lista.isAttachedToWindow()) {
        long agora = android.os.SystemClock.uptimeMillis();
        if (agora - procurado >= 150) {
          procurado = agora;
          faixa = acha(vigiado, "menu_effects_filter_list_container");
          lista = faixa == null ? null : acha(faixa, "list");
        }
      }
      boolean aberta = faixa != null && lista != null && lista.isShown() && lista.getHeight() > 0 && lista.getAlpha() > 0f
          && faixa.getAlpha() > 0f;
      if (!aberta) {
        if (escondidas.isEmpty()) return;
        for (View v : escondidas) if (v.getVisibility() == View.INVISIBLE) v.setVisibility(View.VISIBLE);
        escondidas.clear();
        return;
      }
      FaixaLut.maisLut(acha(faixa, "download_filter"));
      rotulos();
      some(acha(vigiado, "display_off_button"));   // "Ocultar controles": desenhado por cima da faixa
      View item = acha(vigiado, "pro_collapsed_item");   // barra ISO / velocidade / EV / foco / WB: sob o nome do filtro
      if (item != null && item.getParent() instanceof ViewGroup) some((View) item.getParent());
    } catch (Throwable t) { Fx.log("perfis: arruma " + t); }
  }

  private static final String[] ABAS = { "Sombras", "Realces", "Contraste", "Satura\u00e7\u00e3o" };
  private static CharSequence[] abasDeFabrica;

  /** Nos nossos filtros as quatro abas ao lado da Intensidade sao Sombras, Realces, Contraste e Saturacao. */
  private static void rotulos() {
    if (!nossoLigado && abasDeFabrica == null) return;
    if (abas == null || !abas.isAttachedToWindow()) {
      long agora = android.os.SystemClock.uptimeMillis();
      if (agora - procuradoAbas < 300) return;
      procuradoAbas = agora;
      abas = porClasse(vigiado, "FilterDetailSliderLayout");
    }
    if (!(abas instanceof ViewGroup)) return;
    ViewGroup g = (ViewGroup) abas;
    if (g.getChildCount() < 5) return;
    if (abasDeFabrica == null) abasDeFabrica = new CharSequence[4];
    for (int i = 0; i < 4; i++) {
      android.widget.TextView t = texto(g.getChildAt(i + 1));
      if (t == null) continue;
      CharSequence agora = t.getText();
      if (nossoLigado && !ABAS[i].contentEquals(agora)) { abasDeFabrica[i] = agora; t.setText(ABAS[i]); }
      else if (!nossoLigado && abasDeFabrica[i] != null && ABAS[i].contentEquals(agora)) t.setText(abasDeFabrica[i]);
    }
  }

  private static android.widget.TextView texto(View v) {
    if (v instanceof android.widget.TextView) return (android.widget.TextView) v;
    if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
      android.widget.TextView r = texto(((ViewGroup) v).getChildAt(i));
      if (r != null) return r;
    }
    return null;
  }

  private static View porClasse(View v, String fim) {
    if (v.getClass().getName().endsWith(fim)) return v;
    if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
      View r = porClasse(((ViewGroup) v).getChildAt(i), fim);
      if (r != null) return r;
    }
    return null;
  }

  private static void some(View v) {
    if (v == null || v.getVisibility() != View.VISIBLE) return;
    v.setVisibility(View.INVISIBLE);
    escondidas.add(v);
  }
}
