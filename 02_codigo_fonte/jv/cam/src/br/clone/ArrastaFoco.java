package br.clone;

import android.graphics.Rect;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** Arrastar o anel de foco/exposicao (fase 1): o anel segue o dedo e, ao soltar, o app recebe um toque no ponto novo e
 *  refaz foco, medicao e EV como sempre. Entra em PreviewOverlayLayerView.C0, por onde passa o toque no anel que nenhum
 *  filho consumiu (o cadeado continua com o clique dele). So vira arrasto depois de 180 ms: deslize rapido segue trocando
 *  de modo. Com AE/AF travado nao arrasta. debug.clone.arrastafoco=0 desliga. */
public final class ArrastaFoco {
  private ArrastaFoco() {}

  private static final long ESPERA_MS = 180;
  private static final int NADA = 0, CANDIDATO = 1, ARRASTANDO = 2, ENGOLIR = 3;
  private static int estado = NADA;
  private static View grupo;
  private static float x0, y0, cx, cy, tx0, ty0, dx, dy;

  /** true = o evento e do arrasto e nao segue para o detector do app. */
  public static boolean toque(View aeaf, MotionEvent ev) {
    try {
      int a = ev.getActionMasked();
      if (a == MotionEvent.ACTION_DOWN) { comecar(aeaf, ev); return false; }
      if (estado == NADA) return false;
      if (estado == ENGOLIR) {
        if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) estado = NADA;
        return true;
      }
      if (a == MotionEvent.ACTION_POINTER_DOWN) {             // pinca: o anel volta
        if (estado == CANDIDATO) { estado = NADA; return false; }
        largar(aeaf, cx, cy);
        estado = ENGOLIR;
        return true;
      }
      if (a == MotionEvent.ACTION_MOVE) {
        float mx = ev.getX() - x0, my = ev.getY() - y0;
        if (estado == CANDIDATO) {
          float folga = ViewConfiguration.get(aeaf.getContext()).getScaledTouchSlop();
          if (mx * mx + my * my <= folga * folga || ev.getEventTime() - ev.getDownTime() < ESPERA_MS) return false;
          if (!livre(aeaf, grupo)) { estado = NADA; return false; }    // toque longo travou enquanto esperava
          MotionEvent c = MotionEvent.obtain(ev);
          c.setAction(MotionEvent.ACTION_CANCEL);
          detector(aeaf).onTouchEvent(c);
          c.recycle();
          semTempo(aeaf);
          tx0 = grupo.getTranslationX();
          ty0 = grupo.getTranslationY();
          estado = ARRASTANDO;
        }
        Rect g = limite(aeaf);
        dx = mx;
        dy = my;
        if (g != null && !g.isEmpty()) {
          dx = Math.max(g.left, Math.min(g.right - 1, cx + mx)) - cx;
          dy = Math.max(g.top, Math.min(g.bottom - 1, cy + my)) - cy;
        }
        grupo.setTranslationX(tx0 + dx);
        grupo.setTranslationY(ty0 + dy);
        return true;
      }
      if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
        boolean arrastava = estado == ARRASTANDO;
        estado = NADA;
        if (!arrastava) return false;
        boolean soltou = a == MotionEvent.ACTION_UP;
        largar(aeaf, soltou ? cx + dx : cx, soltou ? cy + dy : cy);
        return true;
      }
      return estado == ARRASTANDO;
    } catch (Throwable t) {
      estado = NADA;
      Fx.log("arrastafoco: " + t);
      return false;
    }
  }

  private static void comecar(View aeaf, MotionEvent ev) throws Exception {
    estado = NADA;
    grupo = null;
    if (Fx.prop("debug.clone.arrastafoco", 1f) == 0f) return;
    View g = aeaf.findViewById(0x7f0a006f);                          // @id/ae_af_group (res/values/public.xml)
    if (g == null || !livre(aeaf, g)) return;
    View anel = (View) g.getClass().getMethod("getAeAfCircle").invoke(g);
    if (anel == null || anel.getVisibility() != View.VISIBLE || anel.getWidth() == 0) return;
    float[] p = {anel.getWidth() / 2f, anel.getHeight() / 2f};        // centro, nas coordenadas do AeAfView (as do evento)
    for (View v = anel; v != aeaf; v = (View) v.getParent()) {
      v.getMatrix().mapPoints(p);
      View pai = (View) v.getParent();
      p[0] += v.getLeft() - pai.getScrollX();
      p[1] += v.getTop() - pai.getScrollY();
    }
    float r = anel.getWidth() / 2f * 1.1f, ex = ev.getX() - p[0], ey = ev.getY() - p[1];
    if (ex * ex + ey * ey > r * r) return;
    grupo = g;
    x0 = ev.getX();
    y0 = ev.getY();
    cx = p[0];
    cy = p[1];
    dx = dy = 0;
    estado = CANDIDATO;
  }

  /** Anel na tela e sem trava de AE/AF. Se nao der para saber o estado, nao arrasta. */
  private static boolean livre(View aeaf, View g) throws Exception {
    if (g.getVisibility() != View.VISIBLE || g.getAlpha() < 0.5f || !g.isShown() || g.isSelected()) return false;
    Object gerente = campo(campo(aeaf, "d"), "a");                  // kb/m.a = p8/p (AeAfManager)
    return !String.valueOf(campo(gerente, "j")).contains("LOCK");
  }

  /** Volta o anel ao lugar e da ao app um toque em (x, y): ele reposiciona e religa o tempo de sumir. */
  private static void largar(View aeaf, float x, float y) throws Exception {
    grupo.setTranslationX(tx0);
    grupo.setTranslationY(ty0);
    GestureDetector d = detector(aeaf);
    long t = SystemClock.uptimeMillis();
    for (int acao : new int[] {MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
      MotionEvent e = MotionEvent.obtain(t, t, acao, x, y, 0);
      d.onTouchEvent(e);
      e.recycle();
    }
    Fx.log("arrastafoco: " + Math.round(cx) + "," + Math.round(cy) + " -> " + Math.round(x) + "," + Math.round(y));
  }

  /** O anel nao some no meio do arrasto (as mensagens 1 e 2 do presenter, as mesmas que a trava de AE/AF cancela). */
  private static void semTempo(View aeaf) {
    try {
      android.os.Handler h = (android.os.Handler) campo(campo(aeaf, "d"), "b");
      h.removeMessages(1);
      h.removeMessages(2);
    } catch (Throwable t) { Fx.log("arrastafoco: tempo " + t); }
  }

  private static GestureDetector detector(View aeaf) throws Exception { return (GestureDetector) campo(aeaf, "a"); }

  private static Rect limite(View aeaf) {
    try { return (Rect) campo(aeaf, "g"); } catch (Throwable t) { return null; }
  }

  private static Object campo(Object o, String nome) throws Exception {
    java.lang.reflect.Field f = o.getClass().getDeclaredField(nome);
    f.setAccessible(true);
    return f.get(o);
  }
}
