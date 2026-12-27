package br.clone;

import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Log;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import java.lang.ref.WeakReference;

/** Zebra, false color e pico de foco desenhados pelo app por cima da previa. A camera da Samsung so desenha o
 *  efeito no sensor separado que o app oficial abre; na traseira geral o pedido chega e e ignorado. A escolha e o
 *  nivel vem do menu "Monitor de exposicao" do Pro. debug.clone.monitor=0 desliga. */
public final class Monitor {
  private Monitor() {}

  private static final int LARGURA = 360;     // a previa e reduzida antes da conta (1:4 na tela)
  private static final Handler ui = new Handler(Looper.getMainLooper());
  private static volatile WeakReference<Activity> alvo = new WeakReference<Activity>(null);
  private static Handler fundo;
  private static int geracao;                 // thread principal: so o laco mais novo continua
  private static Tela tela;
  /** A camada do monitor (zebra, false color), para as guias ficarem por cima dela. */
  static View camada() { return tela; }
  private static volatile Bitmap copia;
  // thread de fundo: dois quadros prontos, um na tela enquanto o outro e pintado
  private static final Bitmap[] pronto = new Bitmap[2];
  private static int vez;
  private static int[] pix, out, luma;

  /** Sessao nova da camera: guarda a tela e confere se ha efeito para desenhar. */
  public static void pedido(Object cam) {
    if (cam instanceof Activity) alvo = new WeakReference<Activity>((Activity) cam);
    acordar();
  }

  /** O app acabou de aplicar a escolha do menu (p8/p.H) ou abriu uma sessao. */
  public static void acordar() {
    ui.post(new Runnable() { public void run() {
      ui.removeCallbacksAndMessages(Monitor.class);
      depois(++geracao, 200);
    } });
  }

  private static void depois(final int g, long ms) {
    ui.postAtTime(new Runnable() { public void run() { passo(g); } }, Monitor.class,
        android.os.SystemClock.uptimeMillis() + ms);
  }

  private static void passo(final int g) {
    if (g != geracao) return;
    try {
      Activity a = alvo.get();
      if (a == null || a.isDestroyed() || a.getWindow().getDecorView().getWindowVisibility() != View.VISIBLE) { tirar(); return; }
      final int efeito = Fx.monitorEfeito();
      final int[] pico = Fx.pico(a.getWindow().getDecorView());    // {cor, limiar}; null fora do foco manual
      if (efeito == 0 && pico == null) { tirar(); if (Fx.picoPossivel()) depois(g, 300); return; }
      SurfaceView sv = previa(a.getWindow().getDecorView(), null);
      if (sv == null || !sv.getHolder().getSurface().isValid()) { tirar(); depois(g, 300); return; }
      por(sv);
      // PixelCopy entrega a previa como ela sai da camera, em pe, mesmo com a tela deitada: copia em pe e gira no desenho
      final int rot = prop90(sv);
      boolean deitada = rot % 2 != 0;
      int vw = deitada ? sv.getHeight() : sv.getWidth(), vh = deitada ? sv.getWidth() : sv.getHeight();
      // o pico de foco precisa ver a borda fina: cerca de 1 milhao de pontos
      int larg = pico == null ? LARGURA : Math.max(LARGURA, Math.min(vw, (int) Math.sqrt(1e6 * vw / vh)));
      int alt = Math.max(1, larg * vh / vw);
      if (copia == null || copia.getWidth() != larg || copia.getHeight() != alt) copia = Bitmap.createBitmap(larg, alt, Bitmap.Config.ARGB_8888);
      final Bitmap destino = copia;
      final int limiar = efeito == 1 ? Fx.zebraIre() : 0;
      final Drawable legenda = efeito == 2 ? legenda(a) : null;
      PixelCopy.request(sv, destino, new PixelCopy.OnPixelCopyFinishedListener() {
        public void onPixelCopyFinished(int r) {
          final Bitmap b = r == PixelCopy.SUCCESS ? pintar(destino, efeito, limiar, pico) : null;
          ui.post(new Runnable() { public void run() {
            if (g != geracao) return;
            if (b != null && tela != null) tela.mostrar(b, legenda, rot);
            depois(g, b != null ? 40 : 300);
          } });
        }
      }, fundo());
    } catch (Throwable t) { log("passo " + t); tirar(); }
  }

  /** Giro da tela em quartos de volta (Surface.ROTATION_*). debug.clone.monitorgiro=0 volta ao desenho sem giro. */
  private static int prop90(View v) {
    android.view.Display d = v.getDisplay();
    return d == null || Fx.prop("debug.clone.monitorgiro", 1f) == 0f ? 0 : d.getRotation();
  }

  private static Handler fundo() {
    if (fundo == null) {
      HandlerThread t = new HandlerThread("monitor");
      t.start();
      fundo = new Handler(t.getLooper());
    }
    return fundo;
  }

  private static Bitmap pintar(Bitmap c, int efeito, int limiar, int[] pico) {
    int w = c.getWidth(), h = c.getHeight(), n = w * h;
    if (pix == null || pix.length != n) { pix = new int[n]; out = new int[n]; }
    c.getPixels(pix, 0, w, 0, 0, w, h);
    if (efeito == 1) MonitorCalc.pintarZebra(pix, out, w, limiar);
    else if (efeito == 2) MonitorCalc.pintarFalsa(pix, out);
    else java.util.Arrays.fill(out, 0);
    if (pico != null) {
      if (luma == null || luma.length != n) luma = new int[n];
      MonitorCalc.pintarPico(pix, out, luma, w, pico[1], pico[0]);
    }
    vez ^= 1;
    Bitmap b = pronto[vez];
    if (b == null || b.getWidth() != w || b.getHeight() != h) b = pronto[vez] = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    b.setPixels(out, 0, w, 0, 0, w, h);
    return b;
  }

  /** A legenda do false color (WC / MG / BC) e a do proprio app; nada se o app ja mostra a dele (Pro). */
  private static Drawable legenda(Activity a) {
    Resources r = a.getResources();
    View doApp = a.findViewById(r.getIdentifier("false_color_bar", "id", a.getPackageName()));
    if (doApp != null && doApp.isShown()) return null;
    int id = r.getIdentifier("falsecolor_index", "drawable", a.getPackageName());
    return id == 0 ? null : a.getDrawable(id);
  }

  /** A SurfaceView visivel de maior area: a previa da camera. */
  static SurfaceView previa(View v, SurfaceView melhor) {
    if (v instanceof SurfaceView && v.isShown() && v.getWidth() > 0) {
      SurfaceView s = (SurfaceView) v;
      if (melhor == null || (long) s.getWidth() * s.getHeight() > (long) melhor.getWidth() * melhor.getHeight()) melhor = s;
    }
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) melhor = previa(g.getChildAt(i), melhor);
    }
    return melhor;
  }

  /** O desenho entra logo acima da previa, por baixo dos botoes. */
  private static void por(SurfaceView sv) {
    ViewGroup pai = (ViewGroup) sv.getParent();
    if (tela == null || tela.getParent() != pai) {
      tirar();
      tela = new Tela(sv.getContext());
      pai.addView(tela, pai.indexOfChild(sv) + 1, new ViewGroup.LayoutParams(sv.getWidth(), sv.getHeight()));
      log("na tela, previa " + sv.getWidth() + "x" + sv.getHeight() + " em " + pai.getClass().getSimpleName());
    }
    ViewGroup.LayoutParams lp = tela.getLayoutParams();
    if (lp.width != sv.getWidth() || lp.height != sv.getHeight()) {
      lp.width = sv.getWidth();
      lp.height = sv.getHeight();
      tela.setLayoutParams(lp);
    }
    if (tela.getX() != sv.getX() || tela.getY() != sv.getY()) { tela.setX(sv.getX()); tela.setY(sv.getY()); }
  }

  private static void tirar() {
    Tela t = tela;
    if (t == null) return;
    tela = null;
    if (t.getParent() instanceof ViewGroup) ((ViewGroup) t.getParent()).removeView(t);
    log("fora da tela");
  }

  /** Nao e clicavel: o toque passa para a previa. */
  private static final class Tela extends View {
    private final Paint filtro = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect area = new Rect();
    private Bitmap quadro;
    private Drawable legenda;
    private int rot;
    Tela(Context c) { super(c); }
    void mostrar(Bitmap b, Drawable l, int r) { quadro = b; legenda = l; rot = r; invalidate(); }
    @Override protected void onDraw(Canvas c) {
      if (quadro == null) return;
      int w = getWidth(), h = getHeight();
      if (rot == 0) {
        area.set(0, 0, w, h);
        c.drawBitmap(quadro, null, area, filtro);
      } else {
        int dw = rot % 2 != 0 ? h : w, dh = rot % 2 != 0 ? w : h;
        c.save();
        c.translate(w / 2f, h / 2f);
        c.rotate(-90f * rot);
        area.set(-dw / 2, -dh / 2, dw - dw / 2, dh - dh / 2);
        c.drawBitmap(quadro, null, area, filtro);
        c.restore();
      }
      if (legenda == null) return;
      // no lugar onde a camera oficial poe a dela: 15dp da borda, a 35% da altura da previa, 43x182dp
      float d = getResources().getDisplayMetrics().density;
      int x = Math.round(15 * d), y = Math.round(0.351f * getHeight());
      legenda.setBounds(x, y, x + Math.round(43 * d), y + Math.round(182 * d));
      legenda.draw(c);
    }
  }

  private static void log(String s) { Log.i("CloneFix", "monitor: " + s); }
}
