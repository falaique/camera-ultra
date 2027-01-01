package br.clone;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.OutputConfiguration;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Log;
import android.util.Size;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import java.io.File;
import java.nio.ByteBuffer;

/** Gravacao Simultanea, 3a lente (escolhida no seletor de lentes, ate 30 fps; debug.clone.simul3: 0 desliga, 2 forca em 60).
 *  A lente entra como mais uma saida da sessao, ligada a um codificador nosso. Durante a gravacao o video vai para um
 *  temporario; ao parar, o arquivo _C.mp4 e montado com o audio, a rotacao e o local do arquivo _A do app. */
public final class Simul3 {
  private static Enc enc;
  private static boolean foraPorFps;   // 3a lente escolhida, mas fora da sessao: acima de 30 fps

  private static void log(String s) { Log.i("CloneFix", "simul3: " + s); }

  private static void avisar(final String s) {
    new Handler(Looper.getMainLooper()).post(new Runnable() {
      public void run() {
        try { Toast.makeText(Raw.app(), s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) { }
      }
    });
  }

  static synchronized OutputConfiguration saida(Size z, String pA, String pB, long perfil, int fps) {
    fechar();
    limparSobras();
    retomar();
    String pC = Fx.getDualPhysC();
    if (z == null || pC.length() == 0 || Fx.prop("debug.clone.simul3", 1f) == 0f || pC.equals(pA) || pC.equals(pB)) return null;
    // medido no S25 Ultra: com os tres sensores em 60 fps a camera entrega so 44-52 quadros a TODAS as saidas
    if (fps > 30 && Fx.prop("debug.clone.simul3", 1f) != 2f) {
      foraPorFps = true;
      log("3a lente fora da sessao: " + fps + " fps (debug.clone.simul3=2 forca)");
      return null;
    }
    try {
      boolean hlg = perfil == android.hardware.camera2.params.DynamicRangeProfiles.HLG10;
      boolean emLog = !hlg && Fx.logLigado();   // LOG: 10 bits BT.2020 sem curva declarada, como o arquivo A
      enc = new Enc(z, fps, hlg, emLog);
      enc.nome = "2".equals(pC) ? "0,6x" : "5".equals(pC) ? "1x" : "6".equals(pC) ? "3x" : "5x";
      enc.pid = pC;
      OutputConfiguration oc = new OutputConfiguration(enc.entrada);
      oc.setPhysicalCameraId(pC);
      if (hlg) oc.setDynamicRangeProfile(perfil);
      log("3a saida " + z.getWidth() + "x" + z.getHeight() + " " + fps + " fps " + (hlg ? "HLG" : emLog ? "LOG" : "SDR") + " -> p" + pC);
      return oc;
    } catch (Throwable e) {
      log("nao criou " + e);
      fechar();
      return null;
    }
  }

  /** Temporarios de uma gravacao interrompida (app morto antes de montar o _C). */
  private static void limparSobras() {
    try {
      File[] fs = Raw.app().getCacheDir().listFiles();
      if (fs == null) return;
      for (File f : fs) {
        if (f.getName().startsWith("simul3_") && System.currentTimeMillis() - f.lastModified() > 600000L && f.delete())
          log("sobra apagada " + f.getName());
      }
    } catch (Throwable ignored) { }
  }

  /** Poe a 3a saida no pedido; devolve a superficie posta (para tirar depois) ou null. */
  static synchronized Surface alvo(CaptureRequest.Builder b) {
    if (enc == null || enc.morto) return null;   // codificador morto: a superficie dele ja foi solta
    b.addTarget(enc.entrada);
    return enc.entrada;
  }

  static synchronized void fechar() {
    soltarPrevia();
    if (enc != null) enc.encerrar();
    enc = null;
    foraPorFps = false;
    if (Caps.appMode != 42) prevRecusada = false;
  }

  // ---------- previa da 3a lente: um quadro ao lado dos dois do app. debug.clone.simul3prev=0 desliga ----------
  private static SurfaceTexture prevTex;
  private static Surface prevSup;
  private static TextureView prevView;
  private static volatile boolean prevNaSessao, prevPronta, prevRecusada;
  private static volatile long prevVisto;   // ultimo quadro que o TextureView mostrou

  /** Saida a mais da sessao, para ver a 3a lente; null = sem previa (a gravacao dela segue igual). */
  static synchronized OutputConfiguration saidaPrevia(String pC) {
    if (enc == null || prevRecusada || Fx.prop("debug.clone.simul3prev", 1f) == 0f) return null;
    try {
      prevTex = new SurfaceTexture(false);
      prevTex.setDefaultBufferSize(1280, 720);
      prevSup = new Surface(prevTex);
      OutputConfiguration oc = new OutputConfiguration(prevSup);
      oc.setPhysicalCameraId(pC);
      prevNaSessao = true;
      return oc;
    } catch (Throwable e) {
      log("previa nao criada " + e);
      soltarPrevia();
      return null;
    }
  }

  /** A camera nao aceita a saida a mais: segue sem previa ate o app ser fechado. */
  static synchronized void previaRecusada() {
    prevRecusada = true;
    soltarPrevia();
    log("previa da 3a lente recusada pela camera");
  }

  /** So entra no pedido com o quadro na tela, consumindo: uma superficie sem consumidor travaria o pedido inteiro. */
  static synchronized Surface alvoPrevia(CaptureRequest.Builder b) {
    if (!prevPronta || prevSup == null) return null;   // nao depende do gravador da 3a lente
    b.addTarget(prevSup);
    return prevSup;
  }

  static boolean temPrevia() { return prevNaSessao; }
  static View quadroPrevia() { return prevView; }

  /** Fim da sessao: tira o quadro e solta a superficie. */
  private static synchronized void soltarPrevia() {
    prevNaSessao = false;
    prevPronta = false;
    final TextureView v = prevView;
    final Surface s = prevSup;
    final SurfaceTexture tex = prevTex;
    prevView = null;
    prevSup = null;
    prevTex = null;
    if (v == null && s == null && tex == null) return;
    new Handler(Looper.getMainLooper()).post(new Runnable() {
      public void run() {
        try {
          if (v != null && v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
          if (s != null) s.release();
          if (tex != null) tex.release();
        } catch (Throwable e) { log("soltar previa " + e); }
      }
    });
  }

  /** UI: tira o quadro; a superficie fica ate a sessao acabar. Quadro tirado nao volta: ao sair da janela o TextureView
   *  solta a textura, entao o proximo desenho faz um novo. */
  static void tiraPrevia() {
    final TextureView v;
    synchronized (Simul3.class) {
      v = prevView;
      if (v == null) return;
      prevView = null;
      prevPronta = false;
    }
    if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).removeView(v);
    if (v.getContext() instanceof Activity) {   // o pedido sai sem a superficie que ficou sem quadro
      final Activity a = (Activity) v.getContext();
      new Handler(Looper.getMainLooper()).post(new Runnable() { public void run() { Fx.remontar(a); } });
    }
  }

  /** UI: poe ou reposiciona o quadro da 3a lente, a (dx, dy) do canto da previa do app, com w x h. */
  static void previaNaTela(final Activity a, final View base, final int dx, final int dy, final int w, final int h, int rot) {
    SurfaceTexture tex;
    synchronized (Simul3.class) { tex = prevNaSessao ? prevTex : null; }
    if (tex == null || w <= 0 || h <= 0 || !(base.getParent() instanceof ViewGroup)) return;
    try {
      ViewGroup pai = (ViewGroup) base.getParent();
      TextureView v = prevView;
      if (v != null && (v.getParent() != pai || v.getSurfaceTexture() != tex)) { tiraPrevia(); v = null; }   // de outra sessao ou fora do lugar
      if (v == null) {
        v = new TextureView(a);
        v.setSurfaceTexture(tex);
        v.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
          public void onSurfaceTextureAvailable(SurfaceTexture s, int x, int y) { }
          public void onSurfaceTextureSizeChanged(SurfaceTexture s, int x, int y) { }
          public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { return false; }   // quem solta e soltarPrevia
          public void onSurfaceTextureUpdated(SurfaceTexture s) { prevVisto = SystemClock.uptimeMillis(); }
        });
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
          public void onViewAttachedToWindow(View q) { prontidao(a, q, true); }
          public void onViewDetachedFromWindow(View q) { prontidao(a, q, false); }
        });
        v.setContentDescription("Prévia da 3ª lente");
        synchronized (Simul3.class) {
          if (!prevNaSessao || prevTex != tex) return;   // a sessao foi refeita enquanto o quadro era feito
          prevView = v;
        }
        pai.addView(v, pai.indexOfChild(base) + 1, new ViewGroup.LayoutParams(w, h));
      }
      ViewGroup.LayoutParams lp = v.getLayoutParams();
      if (lp.width != w || lp.height != h) { lp.width = w; lp.height = h; v.setLayoutParams(lp); }
      tex.setDefaultBufferSize(1280, 720);   // o TextureView troca pelo tamanho dele ao criar a camada
      v.setTransform(giro(w, h, rot));
      final TextureView fv = v;
      Runnable poe = new Runnable() {
        public void run() {
          float x = base.getLeft() + dx - fv.getLeft(), y = base.getTop() + dy - fv.getTop();
          if (fv.getTranslationX() == x && fv.getTranslationY() == y) return;
          fv.setTranslationX(x);
          fv.setTranslationY(y);
          Guias.conferir(a);   // as guias do 3o quadro vao junto
        }
      };
      poe.run();
      v.post(poe);   // de novo depois de o quadro ser medido
      vigiar(a, v);
    } catch (Throwable e) { log("previa na tela " + e); }
  }

  private static void prontidao(final Activity a, View q, boolean sim) {
    if (q != prevView) return;   // o quadro de uma sessao antiga saindo nao mexe na atual
    prevPronta = sim && prevNaSessao && ((TextureView) q).getSurfaceTexture() == prevTex;
    prevVisto = SystemClock.uptimeMillis();
    new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
      public void run() { Fx.remontar(a); }   // o pedido repetido e refeito com (ou sem) a superficie da previa
    }, 150);
  }

  /** Guarda: saida no pedido sem ninguem consumindo pode parar a gravacao inteira. 4 s sem imagem, com o app em foco,
   *  e a previa sai do pedido e a superficie e solta (volta na proxima sessao). */
  private static void vigiar(Activity a, TextureView v) {
    long agora = SystemClock.uptimeMillis();
    if (!prevPronta || !a.hasWindowFocus()) { prevVisto = agora; return; }
    if (agora - prevVisto < 4000) return;
    log("previa da 3a lente sem imagem (visivel=" + v.isShown() + "): saindo do pedido");
    prevPronta = false;
    Fx.remontar(a);
    final Surface parada = prevSup;
    new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
      public void run() {
        synchronized (Simul3.class) { if (parada != null && prevSup == parada) soltarPrevia(); }
      }
    }, 500);
  }

  /** Correcao de giro do TextureView quando a tela nao esta em pe (a imagem da camera vem na orientacao do aparelho). */
  private static Matrix giro(int w, int h, int rot) {
    Matrix m = new Matrix();
    float cx = w / 2f, cy = h / 2f;
    if (rot == Surface.ROTATION_90 || rot == Surface.ROTATION_270) {
      RectF tela = new RectF(0, 0, w, h), quadro = new RectF(0, 0, 720, 1280);
      quadro.offset(cx - quadro.centerX(), cy - quadro.centerY());
      m.setRectToRect(tela, quadro, Matrix.ScaleToFit.FILL);
      float e = Math.max(h / 720f, w / 1280f);
      m.postScale(e, e, cx, cy);
      m.postRotate(90 * (rot - 2), cx, cy);
    } else {
      float e = Math.max(w / 720f, h / 1280f);   // em pe a imagem e 9:16: enche o quadro sem esticar
      m.setScale(e * 720f / w, e * 1280f / h, cx, cy);
      if (rot == Surface.ROTATION_180) m.postRotate(180, cx, cy);
    }
    return m;
  }

  /** Estado da gravacao do app (RecordingManager.changeRecordingState). */
  static synchronized void estado(String n) {
    if (enc != null && !enc.morto) enc.estado(n);
    else if (enc != null) { if (Caps.appMode == 42 && n.equals("STARTING")) avisar("3ª lente parou por um erro: gravando as outras duas"); }
    else if (foraPorFps && Caps.appMode == 42 && n.equals("STARTING")) avisar("3ª lente só em 24 ou 30 fps: gravando as outras duas");
  }

  private static final class Enc extends Thread {
    final MediaCodec codec;
    final Surface entrada;
    final long quadroUs;
    String nome = "", pid = "";
    private MediaFormat formato;
    private MediaMuxer mux;
    private File temp;
    private int trilha;
    private boolean gravando, pausado, esperaChave, cancelado, vivo = true;
    volatile boolean morto;
    private long fimEm, base, ultimo, inicioMs, quadros, espera;
    private long c0, inicioUs, paradaUs, pausadoDesde, pausadoTotal;   // relogio monotonico, em microssegundos (o mesmo dos quadros)

    Enc(Size z, int fps, boolean hlg, boolean emLog) throws Exception {
      super("simul3");
      quadroUs = 1000000L / Math.max(1, fps);
      MediaFormat f = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_HEVC, z.getWidth(), z.getHeight());
      f.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
      f.setInteger(MediaFormat.KEY_BIT_RATE, (int) Math.max(8000000L, (long) (z.getWidth() * (double) z.getHeight() * fps * 0.14)));
      f.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
      f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
      f.setInteger(MediaFormat.KEY_PRIORITY, 0);            // tempo real, como o gravador do app
      f.setInteger(MediaFormat.KEY_OPERATING_RATE, fps);
      f.setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0);        // sem quadros B os tempos saem em ordem e o atraso e menor
      if (hlg || emLog) f.setInteger(MediaFormat.KEY_PROFILE, MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10);
      f.setInteger(MediaFormat.KEY_COLOR_STANDARD, hlg || emLog ? MediaFormat.COLOR_STANDARD_BT2020 : MediaFormat.COLOR_STANDARD_BT709);
      if (!emLog) f.setInteger(MediaFormat.KEY_COLOR_TRANSFER, hlg ? MediaFormat.COLOR_TRANSFER_HLG : MediaFormat.COLOR_TRANSFER_SDR_VIDEO);
      f.setInteger(MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED);
      codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_HEVC);
      codec.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
      entrada = codec.createInputSurface();
      codec.start();
      descartar(true);
      start();
    }

    /** A camera manda quadros o tempo todo (a lente tem de ficar ligada); fora da gravacao o codificador os joga fora. */
    private void descartar(boolean sim) {
      try {
        Bundle b = new Bundle();
        b.putInt(MediaCodec.PARAMETER_KEY_SUSPEND, sim ? 1 : 0);
        codec.setParameters(b);
      } catch (Throwable e) { log("descartar " + e); }
    }

    synchronized void estado(String n) {
      if (n.equals("STARTING") || n.equals("RECORDING") || n.equals("RESUMING")) {
        if (!gravando) {
          gravando = true; pausado = false; esperaChave = false; cancelado = false; fimEm = 0; quadros = 0;
          inicioMs = System.currentTimeMillis();
          inicioUs = System.nanoTime() / 1000;
          c0 = 0; paradaUs = 0; pausadoDesde = 0; pausadoTotal = 0;
          espera = 0;
          descartar(false);
          chave();
          avisar("Gravando também a " + nome + " (3ª lente" + (prevPronta ? ")" : ", sem prévia)"));
        } else if (pausado) {
          pausado = false; esperaChave = true;
          if (pausadoDesde != 0) { pausadoTotal += System.nanoTime() / 1000 - pausadoDesde; pausadoDesde = 0; }
          chave();
        }
      } else if (n.equals("PAUSING") || n.equals("PAUSED")) {
        if (!pausado) pausadoDesde = System.nanoTime() / 1000;
        pausado = true;
      } else if (gravando && n.equals("CANCELLING")) {
        cancelado = true;   // o app apaga o _A: nao ha o que publicar
        abandona();
      } else if (gravando && fimEm == 0 && (n.equals("STOPPING") || n.equals("IDLE"))) {
        fimEm = SystemClock.uptimeMillis() + 2500;   // prazo: o normal e fechar quando sair o 1o quadro pos-parada
        paradaUs = System.nanoTime() / 1000;
        if (pausadoDesde != 0) { pausadoTotal += paradaUs - pausadoDesde; pausadoDesde = 0; }
      }
    }

    private void chave() {
      try {
        Bundle b = new Bundle();
        b.putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME, 0);
        codec.setParameters(b);
      } catch (Throwable e) { log("chave " + e); }
    }

    synchronized void encerrar() {
      vivo = false;
    }

    @Override public void run() {
      MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
      try {
        while (true) {
          int i = codec.dequeueOutputBuffer(info, 10000);
          synchronized (this) {
            if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
              formato = codec.getOutputFormat();
            } else if (i >= 0) {
              ByteBuffer bb = codec.getOutputBuffer(i);
              if ((info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0) escreve(bb, info);
              codec.releaseOutputBuffer(i, false);
            }
            if (fimEm != 0 && SystemClock.uptimeMillis() > fimEm) fecharArquivo();
            if (!vivo) break;
          }
        }
      } catch (Throwable e) {
        log("codificador " + e);
        morto = true;
        if (vivo) avisar("A 3ª lente parou de gravar");
      }
      synchronized (this) {
        if (gravando) fecharArquivo();
      }
      try { codec.stop(); } catch (Throwable ignored) { }
      try { codec.release(); } catch (Throwable ignored) { }
      try { entrada.release(); } catch (Throwable ignored) { }
    }

    /** Falha ao gravar o temporario (espaco cheio, por exemplo): larga so este arquivo; o codificador segue vivo,
     *  porque a superficie dele faz parte da sessao. */
    private void escreve(ByteBuffer bb, MediaCodec.BufferInfo info) {
      try {
        grava(bb, info);
      } catch (Throwable e) {
        log("gravacao " + e);
        abandona();
        avisar("3ª lente: não deu para continuar gravando (espaço?)");
      }
    }

    private void abandona() {
      gravando = false;
      fimEm = 0;
      descartar(true);
      if (mux != null) {
        try { mux.stop(); } catch (Throwable ignored) { }
        try { mux.release(); } catch (Throwable ignored) { }
        mux = null;
      }
      if (temp != null && temp.delete()) log(cancelado ? "cancelada: temporario apagado" : "temporario apagado");
      temp = null;
    }

    private void grava(ByteBuffer bb, MediaCodec.BufferInfo info) throws Exception {
      if (!gravando || pausado || formato == null) return;
      if (fimEm != 0 && info.presentationTimeUs > paradaUs) { fimEm = 1; return; }
      boolean ehChave = (info.flags & MediaCodec.BUFFER_FLAG_KEY_FRAME) != 0;
      if (mux == null) {
        // o codificador ainda solta quadros capturados antes do toque em gravar
        if (info.presentationTimeUs < inicioUs) return;
        if (!ehChave) {
          if (++espera % 6 == 1) chave();   // o primeiro pedido as vezes se perde na retomada
          return;
        }
        temp = new File(Raw.app().getCacheDir(), "simul3_" + inicioMs + ".mp4");
        mux = new MediaMuxer(temp.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        trilha = mux.addTrack(formato);
        mux.start();
        base = info.presentationTimeUs;
        c0 = base;
        ultimo = -1;
        log("1o quadro +" + (c0 - inicioUs) / 1000 + "ms");
      }
      if (esperaChave) {
        if (!ehChave) return;
        esperaChave = false;
        base = info.presentationTimeUs - ultimo - quadroUs;
      }
      long t = info.presentationTimeUs - base;
      if (t <= ultimo) t = ultimo + 1;
      info.presentationTimeUs = t;
      bb.position(info.offset);
      bb.limit(info.offset + info.size);
      mux.writeSampleData(trilha, bb, info);
      ultimo = t;
      quadros++;
    }

    private void fecharArquivo() {
      gravando = false;
      fimEm = 0;
      descartar(true);
      if (mux == null) { log("sem quadros para gravar"); return; }
      final File antes = temp;
      temp = null;
      final long inicio = inicioMs, dur = ultimo + quadroUs, n = quadros;
      try { mux.stop(); } catch (Throwable e) { log("fim do temporario " + e); }
      try { mux.release(); } catch (Throwable ignored) { }
      mux = null;
      log("video pronto, quadros=" + n + " dur=" + dur / 1000 + "ms, parada +" + (paradaUs - inicioUs) / 1000 + "ms");
      final long primeiro = c0, parada = paradaUs != 0 ? paradaUs : System.nanoTime() / 1000, pausas = pausadoTotal, q = quadroUs;
      final String lente = pid;
      // guardado fora do cache ate o _C existir; o nome leva o que a montagem precisa, para tentar de novo depois
      File guardado = new File(Raw.app().getFilesDir(), PEND + inicio + "_" + primeiro + "_" + parada + "_" + pausas + "_" + q + "_" + lente + ".mp4");
      montarDepois(antes.renameTo(guardado) ? guardado : antes, inicio, primeiro, parada, pausas, q, lente);
    }
  }

  private static final String PEND = "simul3pend_";
  private static final java.util.HashSet<String> montando = new java.util.HashSet<String>();

  private static void montarDepois(final File video, final long inicioMs, final long primeiroUs, final long paradaUs,
      final long pausasUs, final long quadroUs, final String lente) {
    synchronized (montando) { if (!montando.add(video.getName())) return; }
    new Thread("simul3-final") {
      @Override public void run() {
        try {
          if (montar(video, inicioMs, primeiroUs, paradaUs, pausasUs, quadroUs, lente)) video.delete();
          else avisar("3ª lente: não deu para salvar agora. O vídeo fica guardado e tento de novo depois.");
        } finally {
          synchronized (montando) { montando.remove(video.getName()); }
        }
      }
    }.start();
  }

  /** Videos que nao viraram _C (falha ou app fechado no meio): tenta de novo por 7 dias. */
  private static void retomar() {
    try {
      File[] fs = Raw.app().getFilesDir().listFiles();
      if (fs == null) return;
      for (File f : fs) {
        String n = f.getName();
        if (!n.startsWith(PEND) || !n.endsWith(".mp4")) continue;
        if (System.currentTimeMillis() - f.lastModified() > 7 * 86400000L) { if (f.delete()) log("pendente vencido " + n); continue; }
        String[] p = n.substring(PEND.length(), n.length() - 4).split("_");
        if (p.length != 5 && p.length != 6) continue;
        log("retomando " + n);
        montarDepois(f, Long.parseLong(p[0]), Long.parseLong(p[1]), Long.parseLong(p[2]), Long.parseLong(p[3]), Long.parseLong(p[4]),
            p.length == 6 ? p[5] : "");
      }
    } catch (Throwable e) { log("retomar " + e); }
  }

  /** A Galeria da Samsung junta os arquivos da gravacao dupla pelo identificador de grupo que o app anexa ao _A e ao _B
   *  (campos SEF). Copia o mesmo identificador para o _C. debug.clone.simul3sef=0 desliga; falha aqui nao impede o _C. */
  private static void marcaGrupo(ContentResolver cr, Uri a, Uri c, String pid) {
    if (a == null || c == null || Fx.prop("debug.clone.simul3sef", 1f) == 0f) return;
    try {
      File fa = arquivo(cr, a), fc = arquivo(cr, c);
      if (fa == null || fc == null) { log("grupo: sem o caminho dos arquivos"); return; }
      java.lang.reflect.Method le = Class.forName("com.samsung.android.media.SemExtendedFormat").getMethod("getData", File.class, String.class);
      byte[] grupo = null;
      for (int i = 0; i < 20 && grupo == null; i++) {   // o app anexa o campo depois de parar
        if (i > 0) Thread.sleep(500);
        try { grupo = (byte[]) le.invoke(null, fa, "Dual_Recording_Group_Id"); }
        catch (Throwable t) { if (i == 19) log("grupo: " + t); }
      }
      if (grupo == null) { log("grupo: o _A nao tem o campo"); return; }
      java.lang.reflect.Method poe = Class.forName("te.e1").getMethod("a", File.class, String.class, byte[].class, int.class);   // o gravador de SEF do app
      poe.invoke(null, fc, "Dual_Recording_Info", grupo, Integer.valueOf(0xcf0));
      poe.invoke(null, fc, "Dual_Recording_Group_Id", grupo, Integer.valueOf(0xcf1));
      String nome = "2".equals(pid) ? "Ultra_Wide" : "5".equals(pid) ? "Wide" : "6".equals(pid) ? "Tele" : "7".equals(pid) ? "Super_Tele" : null;
      if (nome != null) {
        int tipo = "2".equals(pid) ? 0xcf9 : "5".equals(pid) ? 0xcfa : "6".equals(pid) ? 0xcfb : 0xcfc;
        poe.invoke(null, fc, "Dual_Recording_Info_Back_" + nome, grupo, Integer.valueOf(tipo));
      }
      log("grupo gravado no _C (" + nome + ")");
    } catch (Throwable t) { log("grupo: " + t); }
  }

  private static File arquivo(ContentResolver cr, Uri u) {
    Cursor c = null;
    try {
      c = cr.query(u, new String[] { MediaStore.MediaColumns.DATA }, null, null, null);
      return c != null && c.moveToFirst() && c.getString(0) != null ? new File(c.getString(0)) : null;
    } catch (Throwable t) {
      log("caminho " + t);
      return null;
    } finally {
      if (c != null) c.close();
    }
  }

  /** O _A desta gravacao: o primeiro modificado a partir do inicio (o app cria o arquivo antes, ao preparar o gravador). */
  private static Uri achaA(ContentResolver cr, long inicioMs, long ateS, String[] nome) {
    Cursor c = null;
    try {
      c = cr.query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
          new String[] { MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME },
          MediaStore.Video.Media.DISPLAY_NAME + " LIKE '%\\_A.mp4' ESCAPE '\\' AND "
              + MediaStore.Video.Media.DATE_MODIFIED + " >= " + (inicioMs / 1000) + " AND "
              + MediaStore.Video.Media.DATE_MODIFIED + " <= " + ateS,   // retomada dias depois: nao pegar outro _A
          null, MediaStore.Video.Media.DATE_MODIFIED + " ASC");
      if (c != null && c.moveToFirst()) {
        nome[0] = c.getString(1);
        return Uri.withAppendedPath(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, String.valueOf(c.getLong(0)));
      }
    } catch (Throwable e) {
      log("procura do A " + e);
    } finally {
      if (c != null) c.close();
    }
    return null;
  }

  /** {tempo do primeiro quadro de video, do primeiro ao ultimo}. A duracao do container inclui a sobra de audio; e o app
   *  comeca o video depois do audio (0,1 a 0,3 s), o que o extrator ja mostra no tempo do primeiro quadro. */
  private static long[] vaoDoVideo(Context ctx, Uri u) {
    MediaExtractor x = new MediaExtractor();
    long ini = -1, fim = 0;
    try {
      x.setDataSource(ctx, u, null);
      int v = trilha(x, "video/");
      if (v < 0) return new long[2];
      x.selectTrack(v);
      for (long t = x.getSampleTime(); t >= 0; t = x.getSampleTime()) {
        if (ini < 0 || t < ini) ini = t;
        if (t > fim) fim = t;
        if (!x.advance()) break;
      }
    } catch (Throwable e) {
      log("duracao do A " + e);
    } finally {
      x.release();
    }
    return ini < 0 ? new long[2] : new long[] { ini, fim - ini };
  }

  private static int trilha(MediaExtractor x, String tipo) {
    for (int i = 0; i < x.getTrackCount(); i++) {
      String m = x.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
      if (m != null && m.startsWith(tipo)) return i;
    }
    return -1;
  }

  /** Junta o video temporario com o audio do A e salva como _C em DCIM/Camera. */
  static boolean montar(File video, long inicioMs, long primeiroUs, long paradaUs, long pausasUs, long quadroUs, String lente) {
    Context ctx = Raw.app();
    ContentResolver cr = ctx.getContentResolver();
    MediaExtractor xv = new MediaExtractor(), xa = null;
    String[] nome = { null };
    Uri a = null, c = null;
    ParcelFileDescriptor fd = null;
    try {
      int ta = -1;
      long durA = 0, videoNoAudio = 0;
      for (int i = 0; i < 60 && ta < 0; i++) {
        Thread.sleep(500);
        a = achaA(cr, inicioMs, inicioMs / 1000 + Math.max(0L, paradaUs - primeiroUs) / 1000000L + 120, nome);
        if (a == null) continue;
        MediaExtractor x = new MediaExtractor();
        try {
          x.setDataSource(ctx, a, null);
          ta = trilha(x, "audio/");
          if (ta >= 0) {
            long[] vao = vaoDoVideo(ctx, a);
            durA = vao[1] + quadroUs;
            videoNoAudio = vao[0];
          }
        } catch (Throwable ignored) { }
        if (ta >= 0) xa = x; else x.release();
      }
      int rot = 0;
      String local = null;
      if (a != null) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
          r.setDataSource(ctx, a);
          String s = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
          if (s != null) rot = Integer.parseInt(s);
          local = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_LOCATION);
        } catch (Throwable ignored) { } finally { r.release(); }
      }
      // atraso do video da 3a lente em relacao ao do A: o video para junto com o A, e o audio anda para tras esse tanto
      // mais o que o video do A demora a comecar dentro do proprio audio
      // (o ultimo quadro do A e capturado uns 15 ms depois do toque em parar: medido com a lanterna, +-80 ms)
      long atraso = durA > quadroUs ? primeiroUs - (paradaUs - pausasUs - durA + 15000) : 0;
      if (Math.abs(atraso) > 2000000L) atraso = 0;
      long limite = durA > 0 ? durA - atraso + quadroUs / 2 : Long.MAX_VALUE;
      long corteAudio = atraso + videoNoAudio;
      String saida = nome[0] != null ? nome[0].replace("_A.mp4", "_C.mp4")
          : new java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(new java.util.Date(inicioMs)) + "_C.mp4";
      ContentValues v = new ContentValues();
      v.put(MediaStore.Video.Media.DISPLAY_NAME, saida);
      v.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
      v.put(MediaStore.Video.Media.RELATIVE_PATH, "DCIM/Camera");
      v.put(MediaStore.Video.Media.DATE_TAKEN, inicioMs);
      v.put(MediaStore.Video.Media.IS_PENDING, 1);
      c = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v);
      fd = cr.openFileDescriptor(c, "rw");
      MediaMuxer m = new MediaMuxer(fd.getFileDescriptor(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
      m.setOrientationHint(rot);
      if (local != null) {
        try {
          java.util.regex.Matcher g = java.util.regex.Pattern.compile("([+-][0-9.]+)([+-][0-9.]+)").matcher(local);
          if (g.find()) m.setLocation(Float.parseFloat(g.group(1)), Float.parseFloat(g.group(2)));
        } catch (Throwable ignored) { }
      }
      xv.setDataSource(video.getPath());
      int tv = trilha(xv, "video/");
      xv.selectTrack(tv);
      int mv = m.addTrack(xv.getTrackFormat(tv)), ma = -1;
      if (xa != null) {
        xa.selectTrack(ta);
        ma = m.addTrack(xa.getTrackFormat(ta));
      }
      m.start();
      ByteBuffer bb = ByteBuffer.allocateDirect(8 * 1024 * 1024);
      MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
      long fimVideo = 0;
      boolean temV = true, temA = xa != null;
      while (temV || temA) {
        long pv = temV ? xv.getSampleTime() : -1, pa = temA ? xa.getSampleTime() : -1;
        if (temV && (pv < 0 || pv > limite)) { temV = false; continue; }
        if (temA && pa >= 0 && pa < corteAudio) { xa.advance(); continue; }
        if (temA && (pa < 0 || (!temV && pa - corteAudio > fimVideo))) { temA = false; continue; }
        boolean video1 = temV && (!temA || pv <= pa - corteAudio);
        MediaExtractor x = video1 ? xv : xa;
        bb.clear();
        int n = x.readSampleData(bb, 0);
        if (n < 0) { if (video1) temV = false; else temA = false; continue; }
        info.set(0, n, x.getSampleTime() - (video1 ? 0 : corteAudio),
            (x.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0 ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0);
        m.writeSampleData(video1 ? mv : ma, bb, info);
        if (video1) fimVideo = x.getSampleTime();
        x.advance();
      }
      m.stop();
      m.release();
      marcaGrupo(cr, a, c, lente);   // com o _C ainda pendente
      v.clear();
      v.put(MediaStore.Video.Media.IS_PENDING, 0);
      cr.update(c, v, null, null);
      log("salvo " + saida + " rotacao=" + rot + " audio=" + (ma >= 0) + " atrasoMs=" + atraso / 1000 + " videoNoAudioMs=" + videoNoAudio / 1000 + " durA=" + durA / 1000);
      return true;
    } catch (Throwable e) {
      log("montar " + e);
      try { if (c != null) cr.delete(c, null, null); } catch (Throwable ignored) { }
      return false;
    } finally {
      try { if (fd != null) fd.close(); } catch (Throwable ignored) { }
      xv.release();
      if (xa != null) xa.release();
    }
  }
}
