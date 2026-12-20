package br.clone;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/**
 * Atividade transparente e vazia: abrir e fechar faz a camera passar por onPause/onResume,
 * o mesmo caminho de ir as Configuracoes e voltar. Com isso a camera reabre e aplica
 * parametros de sessao (ex.: estabilizacao digital) sem trocar de modo.
 */
@SuppressWarnings("deprecation")
public class Reapply extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    overridePendingTransition(0, 0);
    new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
      try { finish(); overridePendingTransition(0, 0); } catch (Throwable t) { }
    } }, 150);
  }
}
