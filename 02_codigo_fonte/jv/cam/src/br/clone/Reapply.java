package br.clone;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

@SuppressWarnings("deprecation")
public class Reapply extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    overridePendingTransition(0, 0);
    if (getWindow() != null) {
      getWindow().setBackgroundDrawable(new ColorDrawable(0x00000000));
      getWindow().setDimAmount(0f);
    }
    new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
      try { finish(); overridePendingTransition(0, 0); } catch (Throwable t) { }
    } }, 20);
  }
}