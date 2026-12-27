package br.clone;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.util.Log;

import java.util.concurrent.atomic.AtomicBoolean;

/** Monitor de audio do visor: duas barras (esquerda em cima, direita embaixo). Ouve o microfone do video em paralelo com a
 *  gravacao, como o medidor do Video Pro (a8/v: fonte 5, 48 kHz, estereo, semAllowConcurrentCapture). Nada e guardado. */
final class VisorAudio extends Drawable {
  private static volatile VisorAudio vivo;
  /** O medidor abriu o microfone do video? O comando de voz desconta esta escuta ao decidir se ha gravacao. */
  static boolean ouvindo() { return vivo != null; }

  private final Paint fundo = new Paint(), cor = new Paint();
  private final float d;
  private volatile float e, r;
  private volatile boolean mudo;                              // 3 s so de zeros: avisa antes de gravar sem audio
  private AtomicBoolean vez;                                  // cada escuta tem a sua chave: desligar e religar depressa nao deixa duas

  VisorAudio(float densidade) {
    d = densidade;
    fundo.setColor(0x59FFFFFF);
    setBounds(0, 0, Math.round(44 * d), Math.round(10 * d));
  }

  synchronized void ligar() {
    if (vez != null && vez.get()) return;
    final AtomicBoolean minha = vez = new AtomicBoolean(true);
    Thread t = new Thread(new Runnable() { public void run() { ouvir(minha); } }, "clone-visor-audio");
    t.setDaemon(true);
    t.start();
  }
  synchronized void desligar() { if (vez != null) vez.set(false); }

  private void ouvir(AtomicBoolean minha) {
    AudioRecord a = null;
    try {
      int min = AudioRecord.getMinBufferSize(48000, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT);
      AudioRecord.Builder b = new AudioRecord.Builder().setAudioSource(5)
          .setAudioFormat(new AudioFormat.Builder().setSampleRate(48000).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build())
          .setBufferSizeInBytes(Math.max(min, 19200));
      try { b.getClass().getMethod("semAllowConcurrentCapture", boolean.class).invoke(b, true); } catch (Throwable t) { Log.i("CloneFix", "visor: sem captura em paralelo " + t); }
      vivo = this;
      a = b.build();
      a.startRecording();
      short[] s = new short[4800];                              // 50 ms
      int zeros = 0;
      mudo = false;
      final boolean avisa = Fx.prop("debug.clone.semsom", 1f) != 0f;
      while (minha.get()) {
        int n = a.read(s, 0, s.length);
        if (n <= 0) { Log.i("CloneFix", "visor: microfone devolveu " + n); break; }
        e = VisorCalc.queda(e, VisorCalc.barra(VisorCalc.db(s, n, 0)));
        r = VisorCalc.queda(r, VisorCalc.barra(VisorCalc.db(s, n, 1)));
        zeros = VisorCalc.zerado(s, n) ? zeros + n : 0;
        boolean agora = avisa && zeros >= 48000 * 2 * 3;
        if (agora != mudo) Log.i("CloneFix", "visor: microfone " + (agora ? "mudo" : "voltou"));
        mudo = agora;
        scheduleSelf(PINTAR, 0);
      }
    } catch (Throwable t) { Log.i("CloneFix", "visor: audio " + t); }
    finally {
      if (vivo == this) vivo = null;
      if (a != null) { try { a.stop(); } catch (Throwable ignored) {} a.release(); }
      minha.set(false);
    }
  }
  private final Runnable PINTAR = new Runnable() { public void run() { invalidateSelf(); } };

  private void linha(Canvas c, float y, float v) {
    float w = getBounds().width(), h = 3 * d;
    c.drawRect(0, y, w, y + h, fundo);
    cor.setColor(v > 0.95f ? 0xFFFF4B3E : v > 0.8f ? 0xFFFFC62E : 0xFF34D058);
    c.drawRect(0, y, w * v, y + h, cor);
  }
  @Override public void draw(Canvas c) {
    int s = c.save();
    c.translate(getBounds().left, getBounds().top);
    linha(c, 2 * d, e);
    linha(c, 7 * d, r);
    if (mudo) {
      cor.setColor(0xFFFF4B3E);
      cor.setTextSize(9.5f * d);
      cor.setFakeBoldText(true);
      cor.setTextAlign(Paint.Align.CENTER);
      c.drawText("SEM SOM", getBounds().width() / 2f, 9 * d, cor);
    }
    c.restoreToCount(s);
  }
  @Override public int getIntrinsicWidth() { return Math.round(44 * d); }
  @Override public int getIntrinsicHeight() { return Math.round(10 * d); }
  @Override public void setAlpha(int a) {}
  @Override public void setColorFilter(ColorFilter f) {}
  @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
