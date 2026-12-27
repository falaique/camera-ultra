package br.clone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.params.MeteringRectangle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.view.PixelCopy;
import android.view.SurfaceView;

/**
 * Toque para expor na frontal. O medidor da frontal quase ignora o ponto tocado (medido em 26/12: em Video nada muda,
 * em Foto muda pouco e de forma irregular; a traseira obedece), mas a compensacao de exposicao funciona. Depois do
 * toque, o brilho do ponto e lido na propria previa e a compensacao sobe ou desce ate ele chegar perto do cinza medio.
 * Some junto com o toque. debug.clone.toqueexp=0 desliga.
 */
public final class ToqueExpo {
  private static final int ALVO = 115, PASSOS = 7;                // luma buscado
  private static final int MINIMO = -40, MAXIMO = 40, AUTO_MAXIMO = 20;   // decimos de EV; a camera aceita -4 a +4 EV
  private static final int SEM = Integer.MIN_VALUE;
  private static volatile int pedido = SEM, doApp = SEM;          // o que foi no pedido e o EV que o app tinha nele
  private static volatile int vez;                                // muda a cada toque ou ajuste: leitura velha e descartada
  static volatile int doToque;                                    // parte do EV que vem do controle que aparece ao tocar (lida por Fx.manualApply)
  private static int[] pontoPedido;                               // ponto do ultimo pedido montado
  private static int anterior;                                    // ultimo passo do automatico, para nao ir e voltar
  private static long valendo;                                    // desde quando o resultado ja mostra o pedido
  private static volatile int ev, passos, base;                  // base: EV da pessoa quando o automatico foi medido
  private static volatile boolean medindo;
  private static volatile long proximaLeitura;
  private static int[] ponto;                                     // centro da regiao tocada, em pixels do sensor
  private static long sumiu;
  private static Handler fundo, tela;

  private ToqueExpo() {}

  /** Regra pura: a nova compensacao (decimos de EV) dado o brilho do ponto e a compensacao atual. */
  public static int proxima(float luma, int atual) { return proxima(luma, atual, 0); }

  /** Com um EV da pessoa (barra ou controle do toque), o ponto e levado ao cinza medio deslocado por esse EV, como a
   *  compensacao de uma camera: -2 EV procura um ponto mais escuro, e nao o mesmo cinza de sempre. */
  public static int proxima(float luma, int atual, int daPessoa) {
    double div = daPessoa < 0 ? 12.0 : 22.0;
    double alvo = Math.max(12.0, Math.min(225.0, ALVO * Math.pow(2, daPessoa / div)));   // decimos de EV, gama 2.2
    double falta = 2.2 * Math.log(alvo / Math.max(3.0, luma)) / Math.log(2);
    if (luma >= 245 && alvo < 200) falta = Math.min(falta, -1.8); // estourado: o brilho real e maior que o lido
    if (Math.abs(falta) < 0.35) return atual;
    return Math.max(MINIMO, Math.min(AUTO_MAXIMO, atual + (int) Math.round(falta * 7)));
  }

  /**
   * O que vai no pedido: o EV da pessoa (barra e controle do toque) mais o ajuste automatico. O automatico vale inteiro
   * no EV em que foi medido (base) e vai sumindo ate os extremos: em -4 ou +4 EV vale so o que a pessoa pediu. Sempre
   * continuo e nunca ao contrario: um passo do controle nao liga nem desliga o automatico de uma vez.
   */
  public static int soma(int doApp, int auto) { return soma(doApp, auto, 0); }

  public static int soma(int doApp, int auto, int base) {
    int c = Math.max(MINIMO - base, Math.min(MAXIMO - base, auto));
    float peso = doApp == base ? 1f
        : doApp > base ? (MAXIMO - doApp) / (float) (MAXIMO - base) : (doApp - MINIMO) / (float) (base - MINIMO);
    // a pessoa escurecendo: 2 EV abaixo da base ja tira todo o clareamento automatico (antes so em -4 EV)
    if (c > 0 && doApp < base) peso = Math.min(peso, 1f - (base - doApp) / 20f);
    return limita(doApp + Math.round(c * Math.max(0f, peso)));
  }

  private static int limita(int v) { return Math.max(MINIMO, Math.min(MAXIMO, v)); }

  /** Onde um ponto do sensor (frontal, 4000x3000) aparece na previa espelhada: x e y de 0 a 1. */
  public static float[] naPrevia(int sx, int sy, int largura, int altura) {
    float cropH = Math.min(3000f, 4000f * largura / altura), cropW = Math.min(4000f, 3000f * altura / largura);
    float u = 1 - (sy - (3000 - cropH) / 2) / cropH, v = 1 - (sx - (4000 - cropW) / 2) / cropW;
    return new float[] {Math.max(0f, Math.min(1f, u)), Math.max(0f, Math.min(1f, v))};
  }

  private static boolean vale() {
    return (Caps.appMode == 0 || Caps.appMode == 1) && ("1".equals(Caps.cam) || "3".equals(Caps.cam))
        && Fx.prop("debug.clone.toqueexp", 1f) != 0f;
  }

  static boolean tocado(MeteringRectangle[] rg) {
    return rg != null && rg.length > 0 && rg[0] != null && rg[0].getMeteringWeight() > 0;
  }

  static synchronized void quadro(CaptureResult r) {
    long agora = SystemClock.elapsedRealtime();
    MeteringRectangle[] rg = r.get(CaptureResult.CONTROL_AE_REGIONS);
    boolean tem = tocado(rg) && vale();
    if (!tem) {
      if (ponto == null && ev == 0) return;
      if (sumiu == 0) sumiu = agora;
      if (vale() && agora - sumiu < 600) return;                 // um reenvio pode pular alguns quadros
      ponto = null;
      sumiu = 0;
      pedido = doApp = SEM;
      pontoPedido = null;
      valendo = 0;
      vez++;
      base = 0;
      if (ev != 0) { ev = 0; Fx.reenvia(0); }
      return;
    }
    sumiu = 0;
    Integer comp = r.get(CaptureResult.CONTROL_AE_EXPOSURE_COMPENSATION);
    int x = rg[0].getX() + rg[0].getWidth() / 2, y = rg[0].getY() + rg[0].getHeight() / 2;
    if (ponto == null || Math.abs(ponto[0] - x) > 8 || Math.abs(ponto[1] - y) > 8) {
      ponto = new int[] {x, y};
      passos = 0;
      anterior = 0;
      valendo = 0;
      vez++;
      proximaLeitura = agora + (Caps.appMode == 1 ? 80 : 120);   // resposta rapida no Video e Foto frontal
      return;
    }
    Boolean trava = r.get(CaptureResult.CONTROL_AE_LOCK);
    Integer modo = r.get(CaptureResult.CONTROL_AE_MODE);
    if (medindo || passos >= PASSOS || agora < proximaLeitura || trava != null && trava
        || modo != null && modo.intValue() == 0) return;
    // Le o brilho so depois de o resultado mostrar o valor pedido: lendo antes, o ajuste passa do ponto e oscila.
    if (pedido != SEM && comp != null && comp.intValue() != pedido && agora - proximaLeitura < 900) { valendo = 0; return; }
    if (valendo == 0) valendo = agora;
    Integer estado = r.get(CaptureResult.CONTROL_AE_STATE);
    long esperaMin = Caps.appMode == 1 ? 80 : 140;
    if (agora - valendo < esperaMin || estado != null && estado.intValue() == 1 && agora - valendo < 250) return;
    valendo = 0;
    medir(x, y);
  }

  private static void medir(final int x, final int y) {
    medindo = true;
    final int minha = vez;
    if (tela == null) tela = new Handler(Looper.getMainLooper());
    tela.post(() -> {
      try {
        Activity a = Fx.atividade();
        SurfaceView s = a == null || !a.hasWindowFocus() ? null : Histo.previa(a.getWindow().getDecorView());
        if (s == null || !s.getHolder().getSurface().isValid()) { fim(); return; }
        final Bitmap b = Bitmap.createBitmap(90, Math.max(1, Math.round(90f * s.getHeight() / s.getWidth())),
            Bitmap.Config.ARGB_8888);
        final float[] p = naPrevia(x, y, s.getWidth(), s.getHeight());
        if (fundo == null) { HandlerThread th = new HandlerThread("clone-toqueexp"); th.start(); fundo = new Handler(th.getLooper()); }
        PixelCopy.request(s, b, res -> {
          try { if (res == PixelCopy.SUCCESS) ajusta(media(b, p), minha); }
          catch (Throwable t) { Fx.log("toqueexp: " + t); }
          finally { fim(); }
        }, fundo);
      } catch (Throwable t) { Fx.log("toqueexp: " + t); fim(); }
    });
  }

  private static void fim() {
    proximaLeitura = SystemClock.elapsedRealtime() + 80;
    medindo = false;
  }

  private static float media(Bitmap b, float[] p) {
    int w = b.getWidth(), h = b.getHeight(), raio = 7, cx = Math.round(p[0] * (w - 1)), cy = Math.round(p[1] * (h - 1));
    long soma = 0;
    int n = 0;
    for (int y = Math.max(0, cy - raio); y <= Math.min(h - 1, cy + raio); y++)
      for (int x = Math.max(0, cx - raio); x <= Math.min(w - 1, cx + raio); x++) {
        int c = b.getPixel(x, y);
        soma += (54 * (c >> 16 & 255) + 183 * (c >> 8 & 255) + 19 * (c & 255)) >> 8;
        n++;
      }
    return n == 0 ? ALVO : (float) soma / n;
  }

  private static synchronized void ajusta(float luma, int minha) {
    if (ponto == null || minha != vez) return;
    int daPessoa = doApp == SEM ? 0 : doApp;
    if (base != daPessoa) {          // passa a contar do EV de agora, sem mudar o que esta na tela
      ev = soma(daPessoa, ev, base) - daPessoa;
      base = daPessoa;
    }
    // no extremo da faixa o que passa nao aparece: nao acumular escondido (saltava ao voltar a barra)
    int novo = Math.max(MINIMO - base, Math.min(MAXIMO - base, proxima(luma, ev, daPessoa)));
    Fx.log("toqueexp: ponto " + ponto[0] + "," + ponto[1] + " luma " + Math.round(luma) + " ev " + ev + " -> " + novo
        + (daPessoa == 0 ? "" : " (pessoa " + daPessoa + ")"));
    if (novo == ev) { passos = PASSOS; return; }
    if (anterior != 0 && (novo > ev) != (anterior > 0)) { novo = ev + (novo - ev) / 2; passos = PASSOS - 1; }  // passou: meio passo e para
    anterior = novo - ev;
    ev = novo;
    passos++;
    Fx.reenvia(0);
  }

  /** Chamado ao montar o pedido; enquanto houver ponto tocado, a compensacao sai de {@link #soma}. */
  static synchronized void aplica(CaptureRequest.Builder b, java.util.ArrayList<Object[]> antes) {
    MeteringRectangle[] rg = b.get(CaptureRequest.CONTROL_AE_REGIONS);
    if (!vale() || !tocado(rg)) return;
    Integer noPedido = b.get(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION);   // nao chamar de base: e o campo usado em soma()
    int agora = noPedido == null ? 0 : noPedido;
    int x = rg[0].getX() + rg[0].getWidth() / 2, y = rg[0].getY() + rg[0].getHeight() / 2;
    if (pontoPedido == null || Math.abs(pontoPedido[0] - x) > 8 || Math.abs(pontoPedido[1] - y) > 8) {
      pontoPedido = new int[] {x, y};
    } else if (agora != doApp) { passos = PASSOS; vez++; }          // a pessoa mexeu no EV: o automatico para
    doApp = agora;
    int total = soma(agora, ev, base);
    pedido = total;
    if (total != agora) Fx.mset(b, antes, CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, total);
  }
}
