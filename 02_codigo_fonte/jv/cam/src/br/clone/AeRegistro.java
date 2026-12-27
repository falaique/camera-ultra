package br.clone;

import android.content.Context;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.params.MeteringRectangle;
import android.os.Handler;
import android.os.HandlerThread;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Registro da exposicao nos primeiros 8 s de cada abertura (ou troca de sessao), para a demora ao abrir que so aparece
 * quando a luz muda logo depois: so escreve quando algo muda (estado do AE, exposicao em passos de 1/3 EV, regiao).
 * Arquivo: files/ae_abertura.txt do app (recomeca acima de 200 KB). debug.clone.aelog=0 desliga.
 */
public final class AeRegistro {
  private static long inicio, ultimo;
  private static String visto = "";
  private static int linhas, modoVisto = -1;
  private static String camVista = "";
  private static Handler gravador;
  private static File arquivo;

  private AeRegistro() {}

  public static synchronized void quadro(CaptureResult r) {
    if (r == null) return;
    long agora = android.os.SystemClock.elapsedRealtime();
    // abriu ou refez a sessao (sem quadros por um tempo), ou trocou de camera ou de modo
    boolean nova = agora - ultimo > 700 || !String.valueOf(Caps.cam).equals(camVista) || Caps.appMode != modoVisto;
    camVista = String.valueOf(Caps.cam); modoVisto = Caps.appMode;
    ultimo = agora;
    if (nova) {
      if (Fx.prop("debug.clone.aelog", 1f) == 0f) { inicio = 0; return; }
      inicio = agora; visto = ""; linhas = 0;
      escreve("---- " + new SimpleDateFormat("dd/MM HH:mm:ss", Locale.US).format(new Date()) + " modo=" + Caps.appMode + " cam=" + Caps.cam);
    }
    if (inicio == 0 || (agora - inicio > 8000 || linhas > 60) && Fx.prop("debug.clone.reqlog", 0f) == 0f) return;
    Integer estado = r.get(CaptureResult.CONTROL_AE_STATE), modo = r.get(CaptureResult.CONTROL_AE_MODE);
    Long ns = r.get(CaptureResult.SENSOR_EXPOSURE_TIME);
    Integer iso = r.get(CaptureResult.SENSOR_SENSITIVITY);
    Boolean trava = r.get(CaptureResult.CONTROL_AE_LOCK);
    MeteringRectangle[] rg = r.get(CaptureResult.CONTROL_AE_REGIONS);
    String regiao = rg == null || rg.length == 0 || rg[0] == null ? "-"
        : rg[0].getX() + "," + rg[0].getY() + " " + rg[0].getWidth() + "x" + rg[0].getHeight() + " peso " + rg[0].getMeteringWeight();
    long passo = ns == null || iso == null ? 0 : Math.round(3.0 * Math.log((double) ns * iso) / Math.log(2));
    String chave = estado + "|" + modo + "|" + passo + "|" + regiao + "|" + trava;
    if (chave.equals(visto)) return;
    visto = chave; linhas++;
    escreve("t=" + (agora - inicio) + "ms ae=" + estado + " modo=" + modo + " exp=" + (ns == null ? "?" : (ns / 1000) + "us") + " iso=" + iso
        + " trava=" + trava + " regiao=" + regiao + " fps=" + r.get(CaptureResult.CONTROL_AE_TARGET_FPS_RANGE)
        + " ev=" + r.get(CaptureResult.CONTROL_AE_EXPOSURE_COMPENSATION));
  }

  private static void escreve(final String linha) {
    if (gravador == null) {
      HandlerThread t = new HandlerThread("aeregistro");
      t.start();
      gravador = new Handler(t.getLooper());
    }
    gravador.post(new Runnable() {
      @Override public void run() {
        try {
          if (arquivo == null) {
            Context c = (Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
            if (c == null) return;
            arquivo = new File(c.getExternalFilesDir(null), "ae_abertura.txt");
          }
          FileWriter w = new FileWriter(arquivo, arquivo.length() < 200000);
          try { w.write(linha + "\n"); } finally { w.close(); }
        } catch (Throwable ignored) {}
      }
    });
  }
}
