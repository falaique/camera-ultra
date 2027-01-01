package br.clone;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.params.BlackLevelPattern;
import android.hardware.camera2.params.RggbChannelVector;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Log;
import android.util.Rational;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;

/**
 * Aviso 67 (fix238/240/241/242/244): revelacao ao vivo no modo Noturno (ligada por padrao desde a fix297: debug.clone.revela=0 desliga).
 * fix244:
 * - Duas camadas/bitmaps alternados (bmpA/bmpB em ivA/ivB) com crossfade suave de 650 ms (curva One UI) a cada
 *   novo quadro, somando e aumentando a opacidade progressivamente (0,15 -> 0,92) sem "pular" seco.
 * - Alinhamento 1:1 com a SurfaceView (x/y/w/h + SENSOR_ORIENTATION real da lente).
 */
public final class Revela {
  private static final int STEP = 8; // 4000x3000 -> 500x375
  private static final int TAG_VIEW_A = 0x434C5256; // "CLRV"
  private static final int TAG_VIEW_B = 0x434C5257; // "CLRW"
  private static final long VIGIA_MS = 3500L;
  private static final long FADE_MS = 650L;
  private static final PathInterpolator CURVA = new PathInterpolator(0.22f, 0.25f, 0f, 1f);

  private static HandlerThread thread;
  private static Handler worker;
  private static final Handler ui = new Handler(Looper.getMainLooper());
  private static final Runnable vigiaLimpar = new Runnable() {
    public void run() {
      Log.i("CloneFix", "revela: vigia escondeu camada");
      limpar();
    }
  };

  private static float[] soma;
  private static int[] argb;
  private static Bitmap bmpA, bmpB;
  private static boolean usarA = true;
  private static int outW, outH, quadros, ultimoIdx = -1;
  private static double baseMedG;
  private static volatile boolean ativo;
  private static volatile boolean encerrado;
  private static volatile boolean acabou;   // ultimo quadro ja capturado: o efeito para onde esta
  private static View ultimaCamada;   // a que mostra o quadro mais novo (so na thread da tela)
  private static boolean animando;
  private static Bitmap pendBmp;
  private static boolean pendParaA;
  private static int pendQ, pendIdx, pendTot, pendOri;
  private static boolean pendFrente;

  private static String cfaCam = "";
  private static int cfaCache = RevelaCalc.CFA_GBRG;
  private static int pretoCache = 256;
  private static int brancoCache = 4095;
  private static int faixaCache = 3839;
  private static int orientCache = 90;
  private static Rect activeCache;

  private Revela() {}

  private static boolean ligada() {
    return Caps.appMode == 18 && Fx.prop("debug.clone.revela", 1f) != 0f;
  }

  private static synchronized Handler worker() {
    if (worker == null) {
      thread = new HandlerThread("CloneRevela");
      thread.start();
      worker = new Handler(thread.getLooper());
    }
    return worker;
  }

  private static void lerSensor(String camId) {
    if (camId == null || camId.equals(cfaCam)) return;
    cfaCam = camId;
    cfaCache = "1".equals(camId) ? RevelaCalc.CFA_RGGB : RevelaCalc.CFA_GBRG;
    pretoCache = 256;
    brancoCache = 4095;
    faixaCache = 3839;
    orientCache = "1".equals(camId) ? 270 : 90;
    try {
      Activity a = Fx.atividade();
      if (a == null) return;
      CameraManager cm = (CameraManager) a.getSystemService(Context.CAMERA_SERVICE);
      if (cm == null) return;
      CameraCharacteristics cc = cm.getCameraCharacteristics(camId);
      Integer arr = cc.get(CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT);
      if (arr != null) cfaCache = arr.intValue();
      Integer ori = cc.get(CameraCharacteristics.SENSOR_ORIENTATION);
      if (ori != null) orientCache = ori.intValue();
      activeCache = cc.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
      Integer wl = cc.get(CameraCharacteristics.SENSOR_INFO_WHITE_LEVEL);
      BlackLevelPattern blp = cc.get(CameraCharacteristics.SENSOR_BLACK_LEVEL_PATTERN);
      if (blp != null) pretoCache = Math.max(0, blp.getOffsetForIndex(0, 0));
      if (wl != null) brancoCache = wl.intValue();
      if (brancoCache > pretoCache) faixaCache = brancoCache - pretoCache;
      Log.i("CloneFix", "revela: cam=" + camId + " cfa=" + cfaCache + " ori=" + orientCache
          + " preto=" + pretoCache + " branco=" + brancoCache + " faixa=" + faixaCache);
    } catch (Throwable t) {
      Log.i("CloneFix", "revela sensor erro: " + t);
    }
  }

  /** Gancho no topo de ProcessingPhotoMakerBase$MultiPictureCallback.onPictureTaken. */
  public static void quadro(Object imageBuffer, Object camCap, int requestIndex, int requestListSize) {
    try {
      if (!ligada() || imageBuffer == null) return;
      if (requestIndex <= 1) acabou = false;
      if (acabou) return;
      if (requestListSize > 2 && requestIndex >= requestListSize - 1) {   // ja limpo (erro, vigia): nao reacende a foto parada
        if (ativo) congelar(); else acabou = true;
        return;
      }
      if (encerrado) {
        if (requestIndex > 1) return;
        encerrado = false;
      }

      Method mInfo = imageBuffer.getClass().getMethod("getImageInfo");
      Object info = mInfo.invoke(imageBuffer);
      if (info == null) return;
      Object fmt = info.getClass().getMethod("getFormat").invoke(info);
      if (fmt == null || !String.valueOf(fmt).contains("RAW12")) return;

      Object sz = info.getClass().getMethod("getSize").invoke(info);
      Object st = info.getClass().getMethod("getStrideInfo").invoke(info);
      if (sz == null || st == null) return;
      int w = (Integer) sz.getClass().getMethod("getWidth").invoke(sz);
      int h = (Integer) sz.getClass().getMethod("getHeight").invoke(sz);
      int stride = (Integer) st.getClass().getMethod("getRowStride").invoke(st);
      if (w < 64 || h < 64 || stride < (w * 3) / 2) return;

      final String camId = String.valueOf(Caps.cam);
      lerSensor(camId);
      final int cfa = cfaCache;
      final int ori = orientCache;
      final boolean esc10a12 = brancoCache <= 1023;
      final int preto = esc10a12 ? pretoCache * 4 : pretoCache;
      final int faixa = esc10a12 ? faixaCache * 4 : faixaCache;
      int maxRaw = 0;

      final int nw = w / STEP;
      final int nh = h / STEP;
      final int pixels = nw * nh;
      final int[] amostra = new int[pixels * 3];

      ByteBuffer orig = null;
      Method mRent = imageBuffer.getClass().getMethod("rentByteBuffer");
      Method mRet = imageBuffer.getClass().getMethod("returnByteBuffer", ByteBuffer.class);
      Object o = mRent.invoke(imageBuffer);
      if (!(o instanceof ByteBuffer)) return;
      orig = (ByteBuffer) o;
      try {
        ByteBuffer dup = orig.duplicate();
        int cap = dup.capacity();
        if (cap < h * stride) return;
        for (int oy = 0; oy < nh; oy++) {
          int y0 = oy * STEP;
          int y1 = y0 + 1;
          int row0 = y0 * stride;
          int row1 = y1 * stride;
          for (int ox = 0; ox < nw; ox++) {
            int x0 = (ox * STEP) & ~1;
            int byteOff = (x0 / 2) * 3;
            int p0 = row0 + byteOff;
            int p1 = row1 + byteOff;
            if (p1 + 2 >= cap) continue;
            int r00 = RevelaCalc.p0Raw12(dup.get(p0), dup.get(p0 + 2));
            int r01 = RevelaCalc.p1Raw12(dup.get(p0 + 1), dup.get(p0 + 2));
            int r10 = RevelaCalc.p0Raw12(dup.get(p1), dup.get(p1 + 2));
            int r11 = RevelaCalc.p1Raw12(dup.get(p1 + 1), dup.get(p1 + 2));
            if (r00 > maxRaw) maxRaw = r00;
            if (r01 > maxRaw) maxRaw = r01;
            if (r10 > maxRaw) maxRaw = r10;
            if (r11 > maxRaw) maxRaw = r11;
            int c00 = RevelaCalc.semPreto(r00, preto);
            int c01 = RevelaCalc.semPreto(r01, preto);
            int c10 = RevelaCalc.semPreto(r10, preto);
            int c11 = RevelaCalc.semPreto(r11, preto);
            RevelaCalc.cfaParaRgb(c00, c01, c10, c11, cfa, amostra, (oy * nw + ox) * 3);
          }
        }
      } finally {
        try { mRet.invoke(imageBuffer, orig); } catch (Throwable ignored) { }
      }

      ativo = true;
      ui.removeCallbacks(vigiaLimpar);
      ui.postDelayed(vigiaLimpar, VIGIA_MS);
      final boolean ehFrente = "1".equals(camId);
      final int idx = requestIndex, tot = requestListSize;
      final float[] metaWb = lerWb(info);
      final String metaSrc = metaWb != null ? (metaWb[3] == 1f ? "neutral" : "gains") : "gray";
      final int maxR = maxRaw;
      final Rect cropRect = lerCrop(info);
      final Rect actRect = activeCache;
      worker().post(new Runnable() {
        public void run() {
          try {
            if (!ativo || acabou) return;
            if (soma == null || outW != nw || outH != nh || idx <= ultimoIdx) {
              outW = nw; outH = nh; quadros = 0; baseMedG = 0.0;
              soma = new float[pixels * 3];
              argb = new int[pixels];
              if (bmpA == null || bmpA.getWidth() != nw || bmpA.getHeight() != nh) {
                bmpA = Bitmap.createBitmap(nw, nh, Bitmap.Config.ARGB_8888);
                bmpB = Bitmap.createBitmap(nw, nh, Bitmap.Config.ARGB_8888);
              }
            }
            ultimoIdx = idx;
            // fix245: ignora quadro ultracurto de altas luzes (ex.: idx=1 medRGB=2,3,1) para nao escurecer a previa
            double sg = 0.0;
            for (int i = 0; i < pixels; i++) sg += amostra[i * 3 + 1];
            double medG = pixels > 0 ? sg / pixels : 0.0;
            if (quadros == 0) baseMedG = medG;
            else if (RevelaCalc.ehUltracurto(medG, baseMedG)) {
              Log.i("CloneFix", "revela: pulou ultracurto idx=" + idx + " medG=" + Math.round(medG) + " base=" + Math.round(baseMedG));
              return;
            }
            RevelaCalc.acumular(soma, amostra, pixels);
            quadros++;
            float[] wb = new float[3];
            if (metaWb != null) {
              wb[0] = metaWb[0]; wb[1] = metaWb[1]; wb[2] = metaWb[2];
            } else {
              RevelaCalc.ganhosMundoCinza(soma, pixels, wb);
            }
            float ganho = Fx.prop("debug.clone.revelaganho", 1.3f);
            int perfilN = Fx.noitePerfil();
            float[] tomLut = Fx.noiteTomLut(perfilN);
            RevelaCalc.paraArgb(soma, quadros, argb, pixels, ganho, faixa, wb[0], wb[1], wb[2], tomLut);
            if (Fx.prop("debug.clone.revelacurva", 1f) != 0f) RevelaCalc.paraFinal(argb, pixels);
            final boolean paraA = usarA;
            final Bitmap dest = paraA ? bmpA : bmpB;
            dest.setPixels(argb, 0, nw, 0, 0, nw, nh);
            final int q = quadros;
            if (q == 1 || q == 4 || q == 8) {
              Log.i("CloneFix", "revela wb: src=" + metaSrc + " gR=" + String.format("%.2f", wb[0])
                  + " gG=" + String.format("%.2f", wb[1]) + " gB=" + String.format("%.2f", wb[2]) + " maxRaw=" + maxR);
            }
            ui.post(new Runnable() {
              public void run() {
                mostrar(dest, paraA, q, idx, tot, ori, ehFrente, cropRect, actRect);
              }
            });
          } catch (Throwable t) {
            Log.i("CloneFix", "revela worker: " + t);
          }
        }
      });
    } catch (Throwable t) {
      Log.i("CloneFix", "revela erro: " + t);
    }
  }

  private static Rect lerCrop(Object imageInfo) {
    try {
      Object res = imageInfo.getClass().getMethod("getCaptureResult").invoke(imageInfo);
      if (!(res instanceof CaptureResult)) return null;
      return ((CaptureResult) res).get(CaptureResult.SCALER_CROP_REGION);
    } catch (Throwable ignored) { return null; }
  }

  private static float[] lerWb(Object imageInfo) {
    try {
      Object res = imageInfo.getClass().getMethod("getCaptureResult").invoke(imageInfo);
      if (!(res instanceof CaptureResult)) return null;
      CaptureResult cr = (CaptureResult) res;
      Rational[] np = cr.get(CaptureResult.SENSOR_NEUTRAL_COLOR_POINT);
      if (np != null && np.length >= 3 && np[0].floatValue() > 0f && np[1].floatValue() > 0f && np[2].floatValue() > 0f) {
        float g = np[1].floatValue();
        return new float[] { g / np[0].floatValue(), 1f, g / np[2].floatValue(), 1f };
      }
      RggbChannelVector cv = cr.get(CaptureResult.COLOR_CORRECTION_GAINS);
      if (cv != null && cv.getRed() > 0f && cv.getBlue() > 0f) {
        float g = Math.max(0.01f, (cv.getGreenEven() + cv.getGreenOdd()) * 0.5f);
        return new float[] { cv.getRed() / g, 1f, cv.getBlue() / g, 2f };
      }
    } catch (Throwable ignored) { }
    return null;
  }

  private static ImageView obterCamada(Activity a, ViewGroup pai, SurfaceView sv, int tag) {
    ImageView iv = pai.findViewWithTag(Integer.valueOf(tag));
    if (iv == null) {
      iv = new ImageView(a);
      iv.setTag(Integer.valueOf(tag));
      iv.setClickable(false);
      iv.setFocusable(false);
      iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      iv.setScaleType(ImageView.ScaleType.MATRIX);
      iv.setAlpha(0f);
      ViewGroup.LayoutParams lp = new FrameLayout.LayoutParams(sv.getWidth(), sv.getHeight());
      int pos = pai.indexOfChild(sv);
      pai.addView(iv, pos >= 0 ? pos + 1 : -1, lp);
    }
    // Mantem alinhamento 1:1 com a SurfaceView (mesmo left/top/width/height).
    ViewGroup.LayoutParams lp = iv.getLayoutParams();
    if (lp != null && (lp.width != sv.getWidth() || lp.height != sv.getHeight())) {
      lp.width = sv.getWidth();
      lp.height = sv.getHeight();
      iv.setLayoutParams(lp);
    }
    iv.setX(sv.getX());
    iv.setY(sv.getY());
    return iv;
  }

  private static Rect pendCrop, pendAct;
  private static void mostrar(Bitmap b, boolean paraA, int q, int idx, int tot, int ori, boolean ehFrente,
      Rect crop, Rect active) {
    try {
      if (!ativo || acabou || b == null || b.isRecycled()) return;
      Activity a = Fx.atividade();
      if (a == null) return;
      View decor = a.getWindow().getDecorView();
      SurfaceView sv = Monitor.previa(decor, null);
      if (sv == null || sv.getHeight() < 100 || !(sv.getParent() instanceof ViewGroup)) return;
      ViewGroup pai = (ViewGroup) sv.getParent();
      ImageView ivA = obterCamada(a, pai, sv, TAG_VIEW_A);
      ImageView ivB = obterCamada(a, pai, sv, TAG_VIEW_B);
      ImageView entra = paraA ? ivA : ivB;
      ImageView sai = paraA ? ivB : ivA;

      Matrix m = new Matrix();
      float bw = b.getWidth(), bh = b.getHeight();
      float sw = sv.getWidth(), sh = sv.getHeight();
      // Aplica SCALER_CROP_REGION relativo a SENSOR_INFO_ACTIVE_ARRAY_SIZE e compensa margem RAW/active (ex.: 4000/4080).
      float cxNorm = 0.5f, cyNorm = 0.5f, cropScale = 1f;
      if (crop != null && active != null && active.width() > 0 && active.height() > 0
          && crop.width() > 0 && crop.height() > 0) {
        cxNorm = crop.exactCenterX() / (float) active.width();
        cyNorm = crop.exactCenterY() / (float) active.height();
        float sx = active.width() / (float) crop.width();
        float sy = active.height() / (float) crop.height();
        cropScale = Math.max(1f, Math.min(sx, sy));
        float rawW = bw * STEP, rawH = bh * STEP;
        if (active.width() > rawW && active.height() > rawH) {
          cropScale *= Math.min(rawW / (float) active.width(), rawH / (float) active.height());
        }
      }
      boolean trocou = (ori == 90 || ori == 270);
      float dw = trocou ? bh : bw;
      float dh = trocou ? bw : bh;
      m.postTranslate(-bw * cxNorm, -bh * cyNorm);
      m.postRotate((float) ori);
      if (ehFrente) m.postScale(-1f, 1f);
      float esc = Math.max(sw / dw, sh / dh) * cropScale * Fx.prop("debug.clone.revelazoom", 1.0f);
      m.postScale(esc, esc);
      m.postTranslate(sw / 2f, sh / 2f);

      // Se um crossfade ainda estiver rodando, guarda apenas o ultimo quadro pendente e aplica no withEndAction.
      if (q > 1 && animando) {
        pendBmp = b; pendParaA = paraA; pendQ = q; pendIdx = idx; pendTot = tot; pendOri = ori; pendFrente = ehFrente;
        pendCrop = crop; pendAct = active;
        return;
      }
      animando = true;
      ultimaCamada = entra;
      usarA = !paraA; // alterna somente quando a UI realmente exibe o quadro (nunca sobrescreve o visivel)
      entra.setImageMatrix(m);
      entra.setImageBitmap(b);
      entra.setVisibility(View.VISIBLE);
      // Opacidade progressiva ao longo da rajada (0.15 -> 0.92), com crossfade suave de 650 ms (sem bringToFront
      // para nunca subir acima de controles irmaos no pai da SurfaceView).
      // q chega a tot - 3 (dois ultracurtos pulados e o ultimo so congela): opaco ali, sem salto no fim
      float alvoAlpha = Math.min(1f, 0.15f + 0.85f * (q / (float) Math.max(1, tot - 3)));
      entra.animate().cancel();
      sai.animate().cancel();
      if (q == 1) {
        entra.setAlpha(0f);
        sai.setAlpha(0f);
        sai.setVisibility(View.GONE);
      }
      entra.animate().alpha(alvoAlpha).setDuration(FADE_MS).setInterpolator(CURVA).withEndAction(new Runnable() {
        public void run() {
          animando = false;
          if (ativo && !acabou && pendBmp != null) {
            Bitmap pb = pendBmp; pendBmp = null;
            mostrar(pb, pendParaA, pendQ, pendIdx, pendTot, pendOri, pendFrente, pendCrop, pendAct);
          }
        }
      }).start();
      if (q > 1 && sai.getVisibility() == View.VISIBLE) {
        sai.animate().alpha(0f).setDuration(FADE_MS).setInterpolator(CURVA).start();
      }
      if (q == 1 || q % 3 == 0) {
        Log.i("CloneFix", "revela: idx=" + idx + " q=" + q + "/" + tot + " alpha=" + String.format("%.2f", alvoAlpha)
            + " sv=" + Math.round(sv.getX()) + "," + Math.round(sv.getY()) + " " + Math.round(sw) + "x" + Math.round(sh)
            + " ori=" + ori + " crop=" + crop + " act=" + active + " cSc=" + String.format("%.3f", cropScale));
      }
    } catch (Throwable t) {
      Log.i("CloneFix", "revela ui: " + t);
    }
  }

  /** Fim da captura: quadros atrasados sao descartados e o esmaecimento para, sem continuar clareando. */
  private static void congelar() {
    acabou = true;
    ui.post(new Runnable() {
      public void run() {
        pendBmp = null;
        animando = false;
        try {
          Activity a = Fx.atividade();
          if (a == null) return;
          View decor = a.getWindow().getDecorView();
          for (int tag : new int[] { TAG_VIEW_A, TAG_VIEW_B }) {
            View iv = decor.findViewWithTag(Integer.valueOf(tag));
            if (iv == null) continue;
            iv.animate().cancel();
            iv.setAlpha(iv == ultimaCamada ? 1f : 0f);   // imagem final de uma vez, sem continuar clareando
          }
        } catch (Throwable ignored) { }
      }
    });
    ui.postDelayed(new Runnable() { public void run() { if (acabou) limpar(); } }, 1200L);   // nao fica sobre a previa viva
    Log.i("CloneFix", "revela: fim da captura, parou");
  }

  /** Esconde e reseta ambas as camadas (onCaptureAvailable, onError, troca de modo/camera, pausa, vigia). */
  public static void limpar() {
    try {
      ui.removeCallbacks(vigiaLimpar);
      encerrado = true;
      if (!ativo && soma == null) return;
      ativo = false;
      ui.post(new Runnable() {
        public void run() {
          try {
            Activity a = Fx.atividade();
            if (a == null) return;
            View decor = a.getWindow().getDecorView();
            for (int tag : new int[] { TAG_VIEW_A, TAG_VIEW_B }) {
              View iv = decor.findViewWithTag(Integer.valueOf(tag));
              if (iv != null) {
                iv.animate().cancel();
                iv.animate().alpha(0f).setDuration(220L).start();
              }
            }
          } catch (Throwable ignored) { }
        }
      });
      if (worker != null) {
        worker.post(new Runnable() {
          public void run() { quadros = 0; ultimoIdx = -1; soma = null; animando = false; pendBmp = null; }
        });
      }
    } catch (Throwable t) {
      Log.i("CloneFix", "revela limpar: " + t);
    }
  }
}
