package br.clone;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.TotalCaptureResult;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

/** Crossfade na troca de lente (1x, 3x e 5x na traseira). A camera so troca bem depois do zoom pedido, entao, a partir
 *  da fronteira, o veu mostra a propria previa com um quadro de atraso (nada congela) ate um quadro informar outra lente
 *  fisica. Ai ele para na ultima imagem da lente antiga, compara com a nova (Alinhar) e desliza ate casar enquanto some.
 *  debug.clone.crossfade = ms do sumico (130; 0 desliga),
 *  debug.clone.crossatraso = ms entre o quadro informado e a imagem na tela (33), debug.clone.crossespera = ms no maximo esperando a troca
 *  (1200), debug.clone.crossres = tamanho das copias em % da previa (75). */
public final class Cruzar {
  private Cruzar() {}
  private static final int LP = 90, AP = 120;                   // copias pequenas usadas no alinhamento
  private static final Handler UI = new Handler(Looper.getMainLooper());
  private static Handler fundo;
  private static ImageView veu;
  private static final Bitmap[] copias = new Bitmap[3];         // a que esta na tela e a ultima pronta nao recebem copia
  private static final float[] copiaZef = new float[3];
  private static Bitmap foto, vivo, radialBmp;
  private static final int[] cinzaA = new int[LP * AP];
  private static volatile float zef;                            // zoom do ultimo quadro (focal equivalente em mm)
  private static volatile String lente;                         // lente fisica do ultimo quadro
  private static volatile boolean janela;                       // esperando a troca: cada quadro avisa a UI
  private static int ultimo, rodada, giro, dura, pronta = -1;
  private static float zFoto;
  private static float alvoK = 1f, alvoU, alvoV;               // correcao do alinhamento, chega no meio do sumico
  private static long alvoDesde;
  private static String lenteVelha;
  private static long desde, pedido;
  private static boolean copiando, casando, entra, naTela;
  private static SurfaceView previa;
  private static ValueAnimator sumico;

  /** Fx.dual3aResult / recResult: cada quadro da previa. */
  static void quadro(TotalCaptureResult r) {
    // no S25 o CONTROL_ZOOM_RATIO vem sempre 1,0: o zoom de cada quadro esta na focal equivalente da Samsung
    int mm = LenteInfo.informado(r);
    if (mm > 0) anotar(mm);
    String id = r.get(CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID);
    lente = id != null ? id : String.valueOf(r.get(CaptureResult.LENS_FOCAL_LENGTH));
    if (janela) UI.post(acompanhar);
  }

  /** O quadro informado chega antes de a imagem dele aparecer: o veu usa o zoom de debug.clone.crossatraso ms atras. */
  private static final float[] zefAntes = new float[32];
  private static final long[] zefQuando = new long[32];
  private static int zefPos;
  private static synchronized void anotar(float v) {
    zefPos = (zefPos + 1) % zefAntes.length;
    zefAntes[zefPos] = v; zefQuando[zefPos] = SystemClock.uptimeMillis();
    zef = v;
  }
  private static synchronized float naTelaAgora() {
    long ate = SystemClock.uptimeMillis() - (long) Fx.prop("debug.clone.crossatraso", 33f);
    for (int i = 0; i < zefAntes.length; i++) {
      int k = (zefPos - i + zefAntes.length) % zefAntes.length;
      if (zefAntes[k] > 0f && zefQuando[k] <= ate) return zefAntes[k];
    }
    return zef;
  }

  /** p8.n1.v: cada nivel de zoom que vai para a camera (arraste, botao e pinca). */
  public static void nivel(final int z) {
    UI.post(new Runnable() { public void run() {
      try { passo(z); } catch (Throwable t) { esconder(); Fx.log("crossfade " + t); }
    } });
  }

  private static void passo(int z) {
    int de = ultimo;
    ultimo = z;
    Fx.rodaVisto(z);
    if (de <= 0 || ZoomCalc.lente(de) == ZoomCalc.lente(z) || janela || casando) return;
    abrir(z > de);
  }

  /** Comeca a acompanhar a previa ate a lente trocar. */
  private static void abrir(boolean entrando) {
    final int ms = (int) Fx.prop("debug.clone.crossfade", 110f);
    Activity a = Fx.atividade();
    if (ms <= 0 || a == null || !Fx.traseira() || !a.hasWindowFocus() || zef <= 0f || lente == null) return;
    // so na Foto e no Noturno: no Video o efeito nao entra no arquivo e a copia a cada quadro pesa na gravacao
    if (Caps.appMode != 0 && Caps.appMode != 18 && Fx.prop("debug.clone.crossvideo", 0f) == 0f) return;
    if (indice(lente) == ZoomCalc.lente(ultimo)) return;           // ja esta na lente pedida
    SurfaceView sv = Monitor.previa(a.getWindow().getDecorView(), null);
    if (sv == null || sv.getWidth() < 2 || !sv.getHolder().getSurface().isValid()) return;
    if (!(sv.getParent() instanceof ViewGroup) || sv.getParent() instanceof android.widget.LinearLayout) return;
    android.view.Display d = sv.getDisplay();
    giro = d == null ? 0 : d.getRotation();
    previa = sv; dura = ms; entra = entrando; lenteVelha = lente;
    pronta = -1; copiando = false; naTela = false; janela = true;
    desde = SystemClock.uptimeMillis();
    final int g = ++rodada;
    copiar();
    // sem quadros (camera fechando), o veu nao pode ficar preso
    UI.postDelayed(new Runnable() { public void run() { if (g == rodada && janela) semTroca(); } }, limite() + 200);
  }

  private static long limite() { return (long) Fx.prop("debug.clone.crossespera", 1200f); }

  private static void copiar() {
    if (copiando && SystemClock.uptimeMillis() - pedido < 500) return;
    final SurfaceView sv = previa;
    if (sv == null || !sv.getHolder().getSurface().isValid()) { esconder(); return; }
    // o PixelCopy entrega a previa em pe mesmo com a tela deitada (ver Monitor): copia em pe e gira no desenho
    float f = Math.max(0.25f, Math.min(1f, Fx.prop("debug.clone.crossres", 75f) / 100f));
    boolean deitada = giro % 2 != 0;
    int w = Math.round((deitada ? sv.getHeight() : sv.getWidth()) * f), h = Math.round((deitada ? sv.getWidth() : sv.getHeight()) * f);
    int livre = 0;
    while (livre < 2 && (livre == pronta || (copias[livre] != null && copias[livre] == foto))) livre++;
    final int q = livre;
    if (copias[q] == null || copias[q].getWidth() != w || copias[q].getHeight() != h)
      copias[q] = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    final float z = naTelaAgora();
    final int g = rodada;
    copiando = true; pedido = SystemClock.uptimeMillis();
    PixelCopy.request(sv, copias[q], new PixelCopy.OnPixelCopyFinishedListener() {
      public void onPixelCopyFinished(int res) {
        if (g != rodada) return;
        copiando = false;
        if (!janela || res != PixelCopy.SUCCESS) return;
        copiaZef[q] = z;
        int anterior = pronta;
        pronta = q;
        try { if (anterior >= 0) mostrar(anterior); } catch (Throwable t) { esconder(); Fx.log("crossfade " + t); }
      }
    }, UI);
  }

  /** Poe (ou atualiza) no veu a copia i, logo acima da previa. */
  private static void mostrar(int i) {
    SurfaceView sv = previa;
    ViewGroup pai = (ViewGroup) sv.getParent();
    if (pai == null) return;
    if (!naTela && sumico != null) sumico.cancel();
    if (veu == null || veu.getParent() != pai) {
      if (veu != null && veu.getParent() instanceof ViewGroup) ((ViewGroup) veu.getParent()).removeView(veu);
      veu = new ImageView(sv.getContext());
      veu.setScaleType(ImageView.ScaleType.MATRIX);
      veu.setVisibility(View.GONE);
      pai.addView(veu, pai.indexOfChild(sv) + 1, new ViewGroup.LayoutParams(sv.getWidth(), sv.getHeight()));
    }
    ViewGroup.LayoutParams lp = veu.getLayoutParams();
    if (lp.width != sv.getWidth() || lp.height != sv.getHeight()) {
      lp.width = sv.getWidth(); lp.height = sv.getHeight(); veu.setLayoutParams(lp);
    }
    veu.setX(sv.getX()); veu.setY(sv.getY());
    veu.setClipBounds(new Rect(0, 0, sv.getWidth(), sv.getHeight()));
    foto = copias[i]; zFoto = copiaZef[i]; naTela = true;
    veu.setImageBitmap(foto);
    aplicar(Math.max(1f, ampliacao()), 0f, 0f, 1f);
    veu.setVisibility(View.VISIBLE);
  }

  private static final Runnable acompanhar = new Runnable() {
    public void run() {
      if (!janela) return;
      try {
        if (lente != null && !lente.equals(lenteVelha)) {
          janela = false;
          if (!naTela) return;
          casando = true;
          final int g = rodada;
          sumir();                                             // ja comeca a sumir, sem parar o zoom
          UI.postDelayed(new Runnable() { public void run() { if (g == rodada && casando) olhar(g); } }, 33);   // a imagem nova chegar a tela
        } else if (SystemClock.uptimeMillis() - desde > limite()) semTroca();
        else {
          if (naTela) aplicar(Math.max(1f, ampliacao()), 0f, 0f, 1f);
          copiar();
        }
      } catch (Throwable t) { esconder(); Fx.log("crossfade " + t); }
    }
  };

  private static void semTroca() {
    janela = false;
    Fx.log("crossfade: sem troca de lente (" + lenteVelha + ") no zoom " + ultimo);
    if (naTela) sumir(); else esconder();
  }

  /** Copia o quadro novo (debaixo do veu) e procura nele o desvio em relacao a foto. */
  private static void olhar(final int g) {
    final SurfaceView sv = previa;
    if (sv == null || !sv.getHolder().getSurface().isValid()) { esconder(); return; }
    if (vivo == null) vivo = Bitmap.createBitmap(LP, AP, Bitmap.Config.ARGB_8888);
    final float s0 = ampliacao();
    final long t0 = SystemClock.uptimeMillis();
    PixelCopy.request(sv, vivo, new PixelCopy.OnPixelCopyFinishedListener() {
      public void onPixelCopyFinished(int res) {
        if (g != rodada || !casando) return;
        if (res != PixelCopy.SUCCESS) { casando = false; return; }
        cinza(Bitmap.createScaledBitmap(foto, LP, AP, true), cinzaA);
        final int[] cinzaB = new int[LP * AP];
        cinza(vivo, cinzaB);
        fundo().post(new Runnable() { public void run() {
          final float[] m = Alinhar.melhor(cinzaA, cinzaB, LP, AP, s0);
          UI.post(new Runnable() { public void run() { decidir(g, s0, m, SystemClock.uptimeMillis() - t0); } });
        } });
      }
    }, UI);
  }

  private static void decidir(int g, float s0, float[] m, long calc) {
    if (g != rodada || !casando) return;
    casando = false;
    float k = s0 > 0f ? m[1] / s0 : 1f;
    // na borda da busca (escala ou desvio) o casamento nao vale
    boolean bom = m[0] > 0.55f && Math.abs(m[2]) < 0.095f && Math.abs(m[3]) < 0.095f && k > 0.88f && k < 1.12f;
    String nova = lente;
    Fx.log("crossfade " + lenteVelha + "->" + nova + " zoom " + ultimo + (bom ? " casado" : " sem casar") + " escala x" + k
        + " desloc " + m[2] + "," + m[3] + " corr " + m[0] + " em " + (SystemClock.uptimeMillis() - desde) + " ms, conta " + calc + " ms");
    if (bom) { alvoK = k; alvoU = m[2]; alvoV = m[3]; alvoDesde = SystemClock.uptimeMillis(); }
    // ainda ha outra troca pela frente (1x -> 3x -> 5x num arraste, ou o dedo voltou)
    int agora = indice(nova);
    if (agora >= 0 && agora != ZoomCalc.lente(ultimo)) abrir(agora < ZoomCalc.lente(ultimo));
  }

  /** IDs fisicos da traseira do S25 Ultra na ordem de ZoomCalc.lente. */
  private static int indice(String id) { return "2".equals(id) ? 0 : "5".equals(id) ? 1 : "6".equals(id) ? 2 : "7".equals(id) ? 3 : -1; }

  /** Aviso 71 (fix222): leve desfoque radial (4 passos concentricos) na troca de lente para disfarcar o engasgo.
   *  debug.clone.desfoqueradial=0 desliga (padrao 1; 2..4 aumenta a forca). */
  private static Bitmap desfoqueRadial(Bitmap src, float forca) {
    try {
      if (src == null || src.isRecycled()) return src;
      int w = src.getWidth(), h = src.getHeight();
      if (w < 8 || h < 8) return src;
      if (radialBmp == null || radialBmp.getWidth() != w || radialBmp.getHeight() != h) {
        radialBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
      }
      android.graphics.Canvas c = new android.graphics.Canvas(radialBmp);
      android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG);
      c.drawBitmap(src, 0f, 0f, null);
      float passo = (entra ? 0.014f : -0.012f) * Math.max(0.4f, Math.min(3f, forca));
      int[] alphas = { 105, 75, 50, 32 };
      android.graphics.Matrix mx = new android.graphics.Matrix();
      float cx = w / 2f, cy = h / 2f;
      for (int i = 0; i < alphas.length; i++) {
        float sc = 1f + passo * (i + 1);
        mx.reset();
        mx.postTranslate(-cx, -cy);
        mx.postScale(sc, sc);
        mx.postTranslate(cx, cy);
        p.setAlpha(alphas[i]);
        c.drawBitmap(src, mx, p);
      }
      return radialBmp;
    } catch (Throwable t) { return src; }
  }

  /** O veu some acompanhando o zoom; se o alinhamento chegar, ele desliza ate a correcao em 50 ms. */
  private static void sumir() {
    if (sumico != null) sumico.cancel();
    if (veu == null) return;
    final int g = rodada;
    alvoK = 1f; alvoU = 0f; alvoV = 0f; alvoDesde = 0;
    final float radForca = Fx.prop("debug.clone.desfoqueradial", 1f);
    if (radForca > 0f && foto != null) {
      Bitmap rad = desfoqueRadial(foto, radForca);
      if (rad != null) veu.setImageBitmap(rad);
    }
    sumico = ValueAnimator.ofFloat(0f, 1f);
    sumico.setDuration(dura);
    sumico.setInterpolator(new android.view.animation.LinearInterpolator());
    sumico.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
      public void onAnimationUpdate(ValueAnimator a) {
        float t = (Float) a.getAnimatedValue();
        float c = alvoDesde == 0 ? 0f : Math.min(1f, (SystemClock.uptimeMillis() - alvoDesde) / 50f);
        aplicar(ampliacao() * (1f + (alvoK - 1f) * c), alvoU * c, alvoV * c, 1f - t * t);   // opaco no comeco, some no fim
        if (radForca > 0f && android.os.Build.VERSION.SDK_INT >= 31 && veu != null) {
          float r = (float) (Math.sin(t * Math.PI) * 5.0 * Math.max(0.4f, Math.min(3f, radForca)));
          veu.setRenderEffect(r > 0.5f ? android.graphics.RenderEffect.createBlurEffect(r, r, android.graphics.Shader.TileMode.CLAMP) : null);
        }
      }
    });
    sumico.addListener(new AnimatorListenerAdapter() {
      private boolean cancelado;
      @Override public void onAnimationCancel(Animator a) { cancelado = true; }
      @Override public void onAnimationEnd(Animator a) {
        if (cancelado) return;
        if (g == rodada) esconder();
        else if (!naTela) { veu.setVisibility(View.GONE); veu.setImageBitmap(null); if (android.os.Build.VERSION.SDK_INT >= 31) veu.setRenderEffect(null); foto = null; }   // janela nova ainda sem imagem
      }
    });
    veu.setVisibility(View.VISIBLE);
    sumico.start();
  }

  private static void esconder() {
    janela = false; casando = false; naTela = false;
    if (veu != null) {
      if (android.os.Build.VERSION.SDK_INT >= 31) veu.setRenderEffect(null);
      veu.setVisibility(View.GONE);
      veu.setImageBitmap(null);
    }
    foto = null;
  }

  /** Quanto o zoom da previa andou desde a foto. */
  private static float ampliacao() { return zFoto > 0f ? Math.max(0.6f, Math.min(3f, naTelaAgora() / zFoto)) : 1f; }

  /** Matriz da foto (em pe) para o veu: escala e desvio em coordenadas da foto, depois o giro da tela. */
  private static void aplicar(float s, float u, float v, float alfa) {
    if (veu == null || foto == null) return;
    ViewGroup.LayoutParams lp = veu.getLayoutParams();
    boolean deitada = giro % 2 != 0;
    float dw = deitada ? lp.height : lp.width, dh = deitada ? lp.width : lp.height;
    float bw = foto.getWidth(), bh = foto.getHeight();
    Matrix m = new Matrix();
    m.setTranslate(-bw / 2f, -bh / 2f);
    m.postScale(s, s);
    m.postTranslate(u * bw, v * bh);
    m.postScale(dw / bw, dh / bh);
    m.postRotate(-90f * giro);
    m.postTranslate(lp.width / 2f, lp.height / 2f);
    veu.setImageMatrix(m);
    veu.setAlpha(alfa);
  }

  private static void cinza(Bitmap b, int[] para) {
    b.getPixels(para, 0, LP, 0, 0, LP, AP);
    for (int i = 0; i < para.length; i++) {
      int p = para[i];
      para[i] = (((p >> 16) & 255) * 77 + ((p >> 8) & 255) * 150 + (p & 255) * 29) >> 8;
    }
  }

  private static Handler fundo() {
    if (fundo == null) { HandlerThread t = new HandlerThread("clCruzar"); t.start(); fundo = new Handler(t.getLooper()); }
    return fundo;
  }
}
