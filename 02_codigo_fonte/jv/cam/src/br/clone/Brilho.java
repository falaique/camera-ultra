package br.clone;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;

/** Botao de brilho maximo da tela enquanto a camera esta aberta: um sol na borda esquerda da previa, amarelo
 *  quando ligado. A escolha fica salva (tambem em "Mais ajustes"). Vale so para a janela da camera: fora dela o
 *  brilho volta ao do sistema. debug.clone.brilhobotao=0 esconde o botao (a escolha salva continua valendo). */
public final class Brilho {
  private Brilho() {}

  static final String CHAVE = "clone_brilho_max";
  private static View botao;
  static View botao() { return botao; }
  private static boolean aplicado;   // o brilho forcado foi posto por nos: so entao desfazer

  static boolean ligado() {
    SharedPreferences p = Fx.prefs();
    return p != null && Pref.ligado(p, CHAVE, false);
  }

  /** Toque no icone da barra de cima; devolve o novo estado. */
  static boolean alternar(Activity a) {
    SharedPreferences p = Fx.prefs();
    if (p == null) return false;
    boolean novo = !ligado();
    Pref.grava(p, CHAVE, novo, false);
    aplicar(a);
    log("barra -> " + novo);
    return novo;
  }

  /** Thread principal, a cada sessao de previa nova (troca de modo ou de camera, volta ao app). */
  static void conferir(Activity a) {
    try {
      aplicar(a);
      if (Fx.prop("debug.clone.brilhobotao", 1f) == 0f || Fx.naBarra("CLONE_BRILHO_MENU")) { tirar(); return; }
      ViewGroup camada = (ViewGroup) a.findViewById(a.getResources().getIdentifier("shooting_mode_layer", "id", a.getPackageName()));
      if (camada == null || camada.getHeight() == 0) return;
      if (botao != null && botao.getParent() == camada) { botao.invalidate(); return; }
      tirar();
      final Activity dona = a;
      View v = new Sol(a);
      v.setContentDescription("Brilho máximo da tela");
      v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
        SharedPreferences p = Fx.prefs();
        if (p == null) return;
        boolean novo = !ligado();
        Pref.grava(p, CHAVE, novo, false);
        aplicar(dona);
        x.invalidate();
        log("toque -> " + novo);
      } });
      float d = a.getResources().getDisplayMetrics().density;
      FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.round(36 * d), Math.round(36 * d), Gravity.TOP | Gravity.START);
      lp.leftMargin = Math.round(10 * d);
      lp.topMargin = Math.round(camada.getHeight() * 0.19f);   // abaixo do medidor de audio dos modos Pro
      camada.addView(v, lp);
      Desvia.registra(a, v);
      botao = v;
      v.post(new Runnable() { public void run() { Topo.conferir(dona); } });
    } catch (Throwable t) { log("conferir " + t); }
  }

  private static void aplicar(Activity a) {
    boolean on = ligado();
    if (!on && !aplicado) return;
    Window w = a.getWindow();
    if (w == null) return;
    WindowManager.LayoutParams lp = w.getAttributes();
    float quer = on ? WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
    if (lp.screenBrightness != quer) {
      lp.screenBrightness = quer;
      w.setAttributes(lp);
      log("tela=" + quer);
    }
    aplicado = on;
  }

  private static void tirar() {
    View v = botao;
    botao = null;
    if (v != null && v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
  }

  private static final class Sol extends View {
    private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
    Sol(Context c) { super(c); }
    @Override protected void onDraw(Canvas c) {
      boolean on = ligado();
      float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy);
      tinta.setStyle(Paint.Style.FILL);
      tinta.setColor(0x66000000);
      c.drawCircle(cx, cy, r, tinta);
      tinta.setColor(on ? 0xFFFFC800 : 0xFFFCFCFC);
      tinta.setStyle(on ? Paint.Style.FILL : Paint.Style.STROKE);
      tinta.setStrokeWidth(r * 0.09f);
      c.drawCircle(cx, cy, r * 0.22f, tinta);
      tinta.setStyle(Paint.Style.STROKE);
      tinta.setStrokeCap(Paint.Cap.ROUND);
      for (int i = 0; i < 8; i++) {
        double g = i * Math.PI / 4;
        c.drawLine(cx + (float) Math.cos(g) * r * 0.40f, cy + (float) Math.sin(g) * r * 0.40f,
            cx + (float) Math.cos(g) * r * 0.56f, cy + (float) Math.sin(g) * r * 0.56f, tinta);
      }
    }
  }

  private static void log(String s) { Log.i("CloneFix", "brilho: " + s); }
}
