package br.clone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** O desenho do waveform, posto por cima do quadro do histograma (gira junto com ele). */
final class Onda extends Drawable {
  private final Bitmap imagem = Bitmap.createBitmap(OndaCalc.COLUNAS, OndaCalc.NIVEIS, Bitmap.Config.ARGB_8888);
  private final Paint fundo = new Paint(), linha = new Paint(), foto = new Paint(Paint.FILTER_BITMAP_FLAG);
  private final float raio, borda;
  private boolean temImagem;

  Onda(float densidade) {
    fundo.setColor(0xE6000000);
    fundo.setAntiAlias(true);
    linha.setColor(0x55FFFFFF);
    linha.setStrokeWidth(Math.max(1f, densidade * 0.5f));
    raio = densidade * 4f;
    borda = densidade * 2f;
  }

  /** Na thread principal. */
  void desenhar(int[] cores) {
    imagem.setPixels(cores, 0, OndaCalc.COLUNAS, 0, 0, OndaCalc.COLUNAS, OndaCalc.NIVEIS);
    temImagem = true;
    invalidateSelf();
  }

  @Override public void draw(Canvas c) {
    Rect b = getBounds();
    c.drawRoundRect(new RectF(b), raio, raio, fundo);
    RectF d = new RectF(b.left + borda, b.top + borda, b.right - borda, b.bottom - borda);
    for (int i = 0; i <= 2; i++) {                       // 100%, 50% e 0%
      float y = d.top + d.height() * i / 2f;
      c.drawLine(d.left, y, d.right, y, linha);
    }
    if (temImagem) c.drawBitmap(imagem, null, d, foto);
  }

  @Override public void setAlpha(int a) {}
  @Override public void setColorFilter(ColorFilter f) {}
  @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
