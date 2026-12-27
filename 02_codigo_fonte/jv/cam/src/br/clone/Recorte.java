package br.clone;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.graphics.SurfaceTexture;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLExt;
import android.opengl.EGLSurface;
import android.opengl.GLES11Ext;
import android.opengl.GLES30;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Surface;
import android.widget.Toast;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Simultanea, "a de baixo tambem no outro formato": depois de parar, faz do _B uma copia recortada no centro, em pe se
 *  o _B e deitado e deitada se ele e em pe, com o mesmo audio. A camera e a gravacao nao mudam. debug.clone.vh=0 desliga.
 *  O recorte e sempre a faixa central "em pe" do quadro do sensor; a rotacao do arquivo decide o formato que se ve. */
public final class Recorte {
  private static final String PREFS = "clone_dual", CHAVE = "vh";
  private static Handler fila;
  private static long inicioMs;
  private static final java.util.HashSet<String> feitos = new java.util.HashSet<String>();

  private static void log(String s) { Log.i("CloneFix", "recorte: " + s); }

  static boolean oferece() { return Fx.prop("debug.clone.vh", 1f) != 0f; }

  static boolean ligado() {
    try {
      Context c = Raw.app();
      return oferece() && c != null && c.getSharedPreferences(PREFS, 0).getBoolean(CHAVE, false);
    } catch (Throwable t) { return false; }
  }

  static void liga(boolean sim) {
    try { Raw.app().getSharedPreferences(PREFS, 0).edit().putBoolean(CHAVE, sim).apply(); } catch (Throwable t) { log("liga " + t); }
    log("copia no outro formato " + (sim ? "ligada" : "desligada"));
  }

  /** Estado da gravacao do app (RecordingManager.changeRecordingState). */
  static synchronized void estado(String n) {
    if (Caps.appMode == 42 && ligado()) log("estado " + n + (inicioMs != 0 ? " (gravando)" : ""));
    if (n.equals("STARTING") || n.equals("RECORDING")) {
      if (inicioMs == 0 && Caps.appMode == 42 && ligado()) inicioMs = System.currentTimeMillis();
    } else if (inicioMs != 0 && (n.equals("STOPPING") || n.equals("IDLE") || n.equals("CANCELLING"))) {
      final long ini = inicioMs;
      inicioMs = 0;
      if (n.equals("CANCELLING")) return;
      if (fila == null) {
        HandlerThread t = new HandlerThread("clone-recorte");
        t.start();
        fila = new Handler(t.getLooper());
      }
      fila.post(new Runnable() { public void run() { fazer(ini); } });
    }
  }

  private static void avisar(final String s) {
    new Handler(Looper.getMainLooper()).post(new Runnable() {
      public void run() {
        try { Toast.makeText(Raw.app(), s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) { }
      }
    });
  }

  private static int trilha(MediaExtractor x, String tipo) {
    for (int i = 0; i < x.getTrackCount(); i++) {
      String m = x.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
      if (m != null && m.startsWith(tipo)) return i;
    }
    return -1;
  }

  /** O _B desta gravacao, ja fechado pelo app (ate 90 s de espera); null se nao aparecer. */
  private static Uri achaB(Context ctx, long desde, String[] nome) throws InterruptedException {
    ContentResolver cr = ctx.getContentResolver();
    for (int i = 0; i < 90; i++) {
      Thread.sleep(1000);
      Cursor c = null;
      try {
        c = cr.query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            new String[] { MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME },
            MediaStore.Video.Media.DISPLAY_NAME + " LIKE '%\\_B.mp4' ESCAPE '\\' AND "
                + MediaStore.Video.Media.DATE_MODIFIED + " >= " + (desde / 1000),
            null, MediaStore.Video.Media.DATE_MODIFIED + " ASC");
        if (c == null || !c.moveToFirst()) continue;
        Uri u = Uri.withAppendedPath(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, String.valueOf(c.getLong(0)));
        MediaExtractor x = new MediaExtractor();
        try {
          x.setDataSource(ctx, u, null);
          if (trilha(x, "video/") >= 0) { nome[0] = c.getString(1); return u; }
        } catch (Throwable aindaAberto) {
        } finally {
          x.release();
        }
      } finally {
        if (c != null) c.close();
      }
    }
    return null;
  }

  private static boolean temCopia(Context ctx, String b) {
    Cursor c = null;
    try {
      c = ctx.getContentResolver().query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, new String[] { MediaStore.Video.Media._ID },
          MediaStore.Video.Media.DISPLAY_NAME + " IN (?, ?)",
          new String[] { b.replace("_B.mp4", "_B_vertical.mp4"), b.replace("_B.mp4", "_B_horizontal.mp4") }, null);
      return c != null && c.getCount() > 0;
    } catch (Throwable t) { log("conferir copia " + t); return false; }
    finally { if (c != null) c.close(); }
  }

  private static void fazer(long desde) {
    Context ctx = Raw.app();
    String[] nome = { null };
    try {
      Uri b = achaB(ctx, desde, nome);
      if (b == null) { log("sem _B para copiar"); return; }
      // uma copia por gravacao: o mesmo _B pode ser achado de novo (estado repetido do app)
      if (!feitos.add(nome[0]) || temCopia(ctx, nome[0])) { log("copia de " + nome[0] + " ja feita"); return; }
      long t0 = System.currentTimeMillis();
      String saida = converter(ctx, b, nome[0], desde);
      log("salvo " + saida + " em " + (System.currentTimeMillis() - t0) + "ms");
      avisar(saida.endsWith("_vertical.mp4") ? "Cópia vertical salva" : "Cópia horizontal salva");
    } catch (Throwable e) {
      log("falhou " + e + (e.getStackTrace().length > 0 ? " em " + e.getStackTrace()[0] : ""));
      avisar("Não consegui fazer a cópia no outro formato");
    }
  }

  private static int inteiro(MediaFormat f, String chave, int senao) {
    try { return f.containsKey(chave) ? f.getInteger(chave) : senao; } catch (Throwable t) { return senao; }
  }

  private static String converter(Context ctx, Uri origem, String nome, long desde) throws Exception {
    ContentResolver cr = ctx.getContentResolver();
    MediaExtractor xv = new MediaExtractor(), xa = new MediaExtractor();
    MediaCodec dec = null, enc = null;
    MediaMuxer mux = null;
    ParcelFileDescriptor fd = null;
    Tela tela = null;
    Uri destino = null;
    boolean pronto = false;
    try {
      xv.setDataSource(ctx, origem, null);
      xa.setDataSource(ctx, origem, null);
      int tv = trilha(xv, "video/"), ta = trilha(xa, "audio/");
      xv.selectTrack(tv);
      MediaFormat fe = xv.getTrackFormat(tv);
      int w = fe.getInteger(MediaFormat.KEY_WIDTH), h = fe.getInteger(MediaFormat.KEY_HEIGHT);
      int padrao = inteiro(fe, MediaFormat.KEY_COLOR_STANDARD, MediaFormat.COLOR_STANDARD_BT709);
      int curva = inteiro(fe, MediaFormat.KEY_COLOR_TRANSFER, 0);
      int faixa = inteiro(fe, MediaFormat.KEY_COLOR_RANGE, MediaFormat.COLOR_RANGE_LIMITED);
      int fps = inteiro(fe, MediaFormat.KEY_FRAME_RATE, 30);
      boolean dez = padrao == MediaFormat.COLOR_STANDARD_BT2020;   // HDR e LOG
      int rot = 0;
      String local = null;
      MediaMetadataRetriever r = new MediaMetadataRetriever();
      try {
        r.setDataSource(ctx, origem);
        String s = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
        if (s != null) rot = Integer.parseInt(s);
        local = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_LOCATION);
      } finally { r.release(); }

      // faixa central "em pe" do quadro: 9 de largura por 16 de altura, ate 1080x1920
      int alto = Math.min(1920, h), largo = (alto * 9 / 16 + 1) & ~1;
      float fracao = (float) (h * 9.0 / 16.0 / w);

      MediaFormat fs = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_HEVC, largo, alto);
      fs.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
      fs.setInteger(MediaFormat.KEY_BIT_RATE, (int) Math.max(6000000L, (long) (largo * (double) alto * fps * 0.2)));
      fs.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
      fs.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
      fs.setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0);
      if (dez) fs.setInteger(MediaFormat.KEY_PROFILE, MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10);
      fs.setInteger(MediaFormat.KEY_COLOR_STANDARD, padrao);
      if (curva != 0) fs.setInteger(MediaFormat.KEY_COLOR_TRANSFER, curva);
      fs.setInteger(MediaFormat.KEY_COLOR_RANGE, faixa);
      enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_HEVC);
      enc.configure(fs, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
      tela = new Tela(enc.createInputSurface(), largo, alto, dez, curva == MediaFormat.COLOR_TRANSFER_HLG, fracao);   // LOG nao declara curva
      enc.start();

      fe.setInteger("rotation-degrees", 0);   // o recorte e no quadro como esta guardado; a rotacao vai no arquivo
      dec = MediaCodec.createDecoderByType(fe.getString(MediaFormat.KEY_MIME));
      dec.configure(fe, tela.entrada, null, 0);
      dec.start();

      String saida = nome.replace("_B.mp4", rot % 180 == 0 ? "_B_vertical.mp4" : "_B_horizontal.mp4");
      ContentValues v = new ContentValues();
      v.put(MediaStore.Video.Media.DISPLAY_NAME, saida);
      v.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
      v.put(MediaStore.Video.Media.RELATIVE_PATH, "DCIM/Camera");
      v.put(MediaStore.Video.Media.DATE_TAKEN, desde);
      v.put(MediaStore.Video.Media.IS_PENDING, 1);
      destino = cr.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v);
      fd = cr.openFileDescriptor(destino, "rw");
      mux = new MediaMuxer(fd.getFileDescriptor(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
      mux.setOrientationHint(rot);
      if (local != null) {
        try {
          java.util.regex.Matcher g = java.util.regex.Pattern.compile("([+-][0-9.]+)([+-][0-9.]+)").matcher(local);
          if (g.find()) mux.setLocation(Float.parseFloat(g.group(1)), Float.parseFloat(g.group(2)));
        } catch (Throwable ignored) { }
      }

      MediaFormat fa = null;
      if (ta >= 0) { xa.selectTrack(ta); fa = xa.getTrackFormat(ta); }

      MediaCodec.BufferInfo de = new MediaCodec.BufferInfo(), co = new MediaCodec.BufferInfo();
      int trilhaV = -1, trilhaA = -1;
      boolean fimEntrada = false, fimDec = false, fim = false;
      long parado = System.currentTimeMillis(), quadros = 0;
      while (!fim) {
        if (System.currentTimeMillis() - parado > 15000) throw new IllegalStateException("conversao parada, quadros=" + quadros);
        if (!fimEntrada) {
          int i = dec.dequeueInputBuffer(2000);
          if (i >= 0) {
            int n = xv.readSampleData(dec.getInputBuffer(i), 0);
            if (n < 0) {
              dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
              fimEntrada = true;
            } else {
              dec.queueInputBuffer(i, 0, n, xv.getSampleTime(), 0);
              xv.advance();
            }
          }
        }
        if (!fimDec) {
          int o = dec.dequeueOutputBuffer(de, 2000);
          if (o >= 0) {
            boolean desenha = de.size > 0;
            dec.releaseOutputBuffer(o, desenha);
            if (desenha) {
              // os tempos do extrator ja vem como o tocador os mostra (o app comeca o video depois do audio): copiar iguais
              tela.desenha(de.presentationTimeUs);
              quadros++;
              parado = System.currentTimeMillis();
            }
            if ((de.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) { fimDec = true; enc.signalEndOfInputStream(); }
          }
        }
        while (true) {
          int o = enc.dequeueOutputBuffer(co, fimDec ? 2000 : 0);
          if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
            trilhaV = mux.addTrack(enc.getOutputFormat());
            if (fa != null) trilhaA = mux.addTrack(fa);
            mux.start();
          } else if (o >= 0) {
            if ((co.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && co.size > 0) mux.writeSampleData(trilhaV, enc.getOutputBuffer(o), co);
            enc.releaseOutputBuffer(o, false);
            parado = System.currentTimeMillis();
            if ((co.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) { fim = true; break; }
          } else break;
        }
      }
      if (trilhaA >= 0) {
        ByteBuffer bb = ByteBuffer.allocateDirect(1 << 20);
        MediaCodec.BufferInfo a = new MediaCodec.BufferInfo();
        while (true) {
          int n = xa.readSampleData(bb, 0);
          if (n < 0) break;
          a.set(0, n, Math.max(0, xa.getSampleTime()), MediaCodec.BUFFER_FLAG_KEY_FRAME);
          mux.writeSampleData(trilhaA, bb, a);
          xa.advance();
        }
      }
      mux.stop();
      v.clear();
      v.put(MediaStore.Video.Media.IS_PENDING, 0);
      cr.update(destino, v, null, null);
      pronto = true;
      return saida;
    } finally {
      xv.release();
      xa.release();
      if (dec != null) try { dec.stop(); } catch (Throwable ignored) { }
      if (dec != null) try { dec.release(); } catch (Throwable ignored) { }
      if (enc != null) try { enc.stop(); } catch (Throwable ignored) { }
      if (enc != null) try { enc.release(); } catch (Throwable ignored) { }
      if (tela != null) tela.fechar();
      if (mux != null) try { mux.release(); } catch (Throwable ignored) { }
      try { if (fd != null) fd.close(); } catch (Throwable ignored) { }
      if (!pronto && destino != null) try { cr.delete(destino, null, null); } catch (Throwable ignored) { }
    }
  }

  /** EGL na superficie do codificador: cada quadro do decodificador e desenhado recortado (10 bits em HDR e LOG, sem
   *  passar por 8 bits nem mudar a curva: le o YUV cru e converte com a matriz BT.2020). Usa a thread que chamou. */
  private static final class Tela implements SurfaceTexture.OnFrameAvailableListener {
    private static final int EXT_RECORDABLE = 0x3142, COR_EXT = 0x309D, COR_BT2020_HLG = 0x3540;
    private final EGLDisplay dpy;
    private final EGLContext ctx;
    private final EGLSurface alvo;
    private final Surface codificador;
    private final SurfaceTexture st;
    final Surface entrada;
    private final HandlerThread aviso = new HandlerThread("clone-recorte-quadro");
    private final Object trava = new Object();
    private boolean chegou;
    private final int programa, textura, uMatriz, uFracao;
    private final float[] matriz = new float[16];
    private final FloatBuffer quad;

    Tela(Surface codificador, int largo, int alto, boolean dez, boolean curvaHlg, float fracao) throws Exception {
      this.codificador = codificador;
      dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
      int[] ver = new int[2];
      if (!EGL14.eglInitialize(dpy, ver, 0, ver, 1)) throw new IllegalStateException("eglInitialize");
      int bits = dez ? 10 : 8;
      int[] pede = { EGL14.EGL_RED_SIZE, bits, EGL14.EGL_GREEN_SIZE, bits, EGL14.EGL_BLUE_SIZE, bits,
          EGL14.EGL_ALPHA_SIZE, dez ? 2 : 8, EGL14.EGL_RENDERABLE_TYPE, 0x40, EXT_RECORDABLE, 1, EGL14.EGL_NONE };
      EGLConfig[] cfg = new EGLConfig[1];
      int[] n = new int[1];
      if (!EGL14.eglChooseConfig(dpy, pede, 0, cfg, 0, 1, n, 0) || n[0] < 1) throw new IllegalStateException("sem configuracao EGL de " + bits + " bits");
      ctx = EGL14.eglCreateContext(dpy, cfg[0], EGL14.EGL_NO_CONTEXT, new int[] { EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE }, 0);
      String ext = EGL14.eglQueryString(dpy, EGL14.EGL_EXTENSIONS);
      boolean hlg = curvaHlg && ext != null && ext.contains("EGL_EXT_gl_colorspace_bt2020_hlg");
      int[] attr = hlg ? new int[] { COR_EXT, COR_BT2020_HLG, EGL14.EGL_NONE } : new int[] { EGL14.EGL_NONE };
      EGLSurface s = EGL14.eglCreateWindowSurface(dpy, cfg[0], codificador, attr, 0);
      if (s == null || s == EGL14.EGL_NO_SURFACE) throw new IllegalStateException("superficie EGL 0x" + Integer.toHexString(EGL14.eglGetError()));
      alvo = s;
      if (!EGL14.eglMakeCurrent(dpy, alvo, alvo, ctx)) throw new IllegalStateException("eglMakeCurrent");

      int[] t = new int[1];
      GLES30.glGenTextures(1, t, 0);
      textura = t[0];
      GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textura);
      GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR);
      GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR);
      GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE);
      GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);

      String vs = "#version 300 es\nin vec4 p; in vec2 c; uniform mat4 m; uniform float f; out vec2 v;\n"
          + "void main(){ gl_Position = p; v = (m * vec4(0.5 + (c.x - 0.5) * f, c.y, 0.0, 1.0)).xy; }";
      String fsDez = "#version 300 es\n#extension GL_EXT_YUV_target : require\nprecision highp float;\n"
          + "uniform __samplerExternal2DY2YEXT tex; in vec2 v; out vec4 cor;\n"
          + "void main(){ vec3 s = texture(tex, v).xyz;\n"
          + " float y = (s.x - 64.0/1023.0) * (1023.0/876.0);\n"
          + " float u = (s.y - 512.0/1023.0) * (1023.0/896.0);\n"
          + " float w = (s.z - 512.0/1023.0) * (1023.0/896.0);\n"
          + " cor = vec4(y + 1.4746*w, y - 0.16455*u - 0.57135*w, y + 1.8814*u, 1.0); }";
      String fsOito = "#version 300 es\n#extension GL_OES_EGL_image_external_essl3 : require\nprecision mediump float;\n"
          + "uniform samplerExternalOES tex; in vec2 v; out vec4 cor;\nvoid main(){ cor = texture(tex, v); }";
      programa = GLES30.glCreateProgram();
      GLES30.glAttachShader(programa, sombreador(GLES30.GL_VERTEX_SHADER, vs));
      GLES30.glAttachShader(programa, sombreador(GLES30.GL_FRAGMENT_SHADER, dez ? fsDez : fsOito));
      GLES30.glBindAttribLocation(programa, 0, "p");
      GLES30.glBindAttribLocation(programa, 1, "c");
      GLES30.glLinkProgram(programa);
      int[] ok = new int[1];
      GLES30.glGetProgramiv(programa, GLES30.GL_LINK_STATUS, ok, 0);
      if (ok[0] == 0) throw new IllegalStateException("programa: " + GLES30.glGetProgramInfoLog(programa));
      uMatriz = GLES30.glGetUniformLocation(programa, "m");
      uFracao = GLES30.glGetUniformLocation(programa, "f");
      GLES30.glUseProgram(programa);
      GLES30.glUniform1f(uFracao, fracao);
      GLES30.glViewport(0, 0, largo, alto);
      float[] q = { -1, -1, 0, 0, 1, -1, 1, 0, -1, 1, 0, 1, 1, 1, 1, 1 };
      quad = ByteBuffer.allocateDirect(q.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
      quad.put(q);

      st = new SurfaceTexture(textura);
      aviso.start();
      st.setOnFrameAvailableListener(this, new Handler(aviso.getLooper()));
      entrada = new Surface(st);
    }

    private static int sombreador(int tipo, String fonte) {
      int s = GLES30.glCreateShader(tipo);
      GLES30.glShaderSource(s, fonte);
      GLES30.glCompileShader(s);
      int[] ok = new int[1];
      GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0);
      if (ok[0] == 0) throw new IllegalStateException("sombreador: " + GLES30.glGetShaderInfoLog(s));
      return s;
    }

    public void onFrameAvailable(SurfaceTexture x) {
      synchronized (trava) { chegou = true; trava.notifyAll(); }
    }

    /** Espera o quadro que o decodificador acabou de soltar, desenha e manda ao codificador com o tempo dado. */
    void desenha(long us) throws Exception {
      synchronized (trava) {
        long ate = System.currentTimeMillis() + 3000;
        while (!chegou) {
          long falta = ate - System.currentTimeMillis();
          if (falta <= 0) throw new IllegalStateException("o quadro nao chegou");
          trava.wait(falta);
        }
        chegou = false;
      }
      st.updateTexImage();
      st.getTransformMatrix(matriz);
      GLES30.glUniformMatrix4fv(uMatriz, 1, false, matriz, 0);
      quad.position(0);
      GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 16, quad);
      GLES30.glEnableVertexAttribArray(0);
      quad.position(2);
      GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 16, quad);
      GLES30.glEnableVertexAttribArray(1);
      GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4);
      EGLExt.eglPresentationTimeANDROID(dpy, alvo, us * 1000);
      EGL14.eglSwapBuffers(dpy, alvo);
    }

    void fechar() {
      try { entrada.release(); } catch (Throwable ignored) { }
      try { st.release(); } catch (Throwable ignored) { }
      try {
        EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
        EGL14.eglDestroySurface(dpy, alvo);
        EGL14.eglDestroyContext(dpy, ctx);
        EGL14.eglReleaseThread();
      } catch (Throwable ignored) { }
      try { codificador.release(); } catch (Throwable ignored) { }
      aviso.quitSafely();
    }
  }
}
