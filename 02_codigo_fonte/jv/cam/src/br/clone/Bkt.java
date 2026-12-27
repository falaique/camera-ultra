package br.clone;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.ImageFormat;
import android.graphics.SurfaceTexture;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureFailure;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.DngCreator;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.OutputConfiguration;
import android.hardware.camera2.params.SessionConfiguration;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Range;
import android.util.Size;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.OrientationEventListener;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

/**
 * Tela propria de bracketing em DNG: uma rajada RAW com exposicao manual, um sensor por vez.
 * Traseiras pela camera 0 com as saidas presas ao sensor fisico (2, 5, 6, 7), como o ProShot; frontal pela camera 1.
 */
public final class Bkt extends Activity implements TextureView.SurfaceTextureListener {
  private static final String TAG = "CloneBkt";
  private static final String[] LENTES = {"2", "5", "6", "7", "frontal"};
  private static final String[] LENTES_NOME = {"0,6x", "1x", "3x", "5x", "Frontal"};
  private static final int[] QUADROS = {3, 5, 7};
  private static final float[] PASSOS = {0f, 0.5f, 1f, 1.5f, 2f, 3f};   // 0 = escada automatica
  private static final long[] TEMPOS = {0, 83_333L, 250_000L, 1_000_000L, 4_000_000L, 16_666_667L, 33_333_333L,
      66_666_667L, 125_000_000L, 250_000_000L, 500_000_000L, 1_000_000_000L, 2_000_000_000L, 4_000_000_000L,
      8_000_000_000L, 15_000_000_000L, 30_000_000_000L, 50_000_000_000L};
  private static final int[] ISOS = {0, -1, 50, 100, 200, 400, 800, 1600, 3200};   // 0 = auto, -1 = minimo do sensor
  private static final int[] ATRASOS = {0, 2, 5};
  private static final int AMARELO = 0xFFFFD400;

  // escolhas (guardadas)
  private volatile String lente = "5";
  private volatile int quadros = 3, isoEscolhido = 0, atraso = 0;
  private volatile float passo = 0f;
  private volatile long tempoEscolhido = 0;

  // camera (so na thread h)
  private CameraManager mgr;
  private HandlerThread hilo, hiloGrava;
  private Handler h, grava;
  private CameraDevice dev;
  private boolean abrindo;
  private CameraCaptureSession sessao;
  private ImageReader leitor;
  private Surface previa;
  private CameraCharacteristics chars;
  private String fisica;
  private volatile CaptureResult medicao;
  private volatile int boost = 100;

  // captura
  private volatile boolean ocupado;
  private int esperados, completos, falhas, gravados, enfileirados, salvos, series;
  private boolean capturaTerminada;
  private boolean interrompido;
  private float[] passosCaptura;
  private String prefixo;
  private int exifCaptura = 1;
  private final TreeMap<Long, Image> imagens = new TreeMap<Long, Image>();
  private final TreeMap<Long, Object[]> resultados = new TreeMap<Long, Object[]>();   // {CaptureResult, indice}
  private volatile int aparelho;

  // tela
  private TextureView textura;
  private TextView info, estado, contagem;
  private View disparo;
  private OrientationEventListener giro;
  private CameraManager.AvailabilityCallback livre;
  private long infoEm;

  private static void log(String s) { android.util.Log.i(TAG, s); }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    hiloGrava = new HandlerThread("bkt-grava"); hiloGrava.start(); grava = new Handler(hiloGrava.getLooper());
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    getWindow().setNavigationBarColor(0xFF000000);
    mgr = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
    carregar();
    String pedida = getIntent() == null ? null : getIntent().getStringExtra("lente");
    if (pedida != null) for (String l : LENTES) if (l.equals(pedida)) lente = l;
    montarTela();
    giro = new OrientationEventListener(this) {
      @Override public void onOrientationChanged(int o) { if (o != ORIENTATION_UNKNOWN) aparelho = o; }
    };
  }

  @Override protected void onDestroy() {
    hiloGrava.quitSafely();   // termina de gravar o que ja chegou
    super.onDestroy();
  }

  @Override protected void onResume() {
    super.onResume();
    hilo = new HandlerThread("bkt-camera"); hilo.start(); h = new Handler(hilo.getLooper());
    ocupado = false;
    contagem.setText("");
    estado.setText(interrompido ? "Sequência interrompida" : "");
    interrompido = false;
    pintarDisparo();
    giro.enable();
    livre = new CameraManager.AvailabilityCallback() {
      @Override public void onCameraAvailable(String id) { if (id.equals(idCamera())) abrir(); }
    };
    mgr.registerAvailabilityCallback(livre, h);
    if (textura.isAvailable()) h.post(new Runnable() { public void run() { abrir(); } });
  }

  @Override protected void onPause() {
    interrompido = ocupado;
    giro.disable();
    if (livre != null) mgr.unregisterAvailabilityCallback(livre);
    final CountDownLatch fim = new CountDownLatch(1);
    h.post(new Runnable() { public void run() { fechar(); fim.countDown(); } });
    try { fim.await(2, TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
    hilo.quitSafely();
    super.onPause();
  }

  @Override public boolean onKeyDown(int k, KeyEvent e) {
    if (k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_DOWN || k == KeyEvent.KEYCODE_CAMERA) {
      if (e.getRepeatCount() == 0) disparar();
      return true;
    }
    return super.onKeyDown(k, e);
  }

  @Override public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int alt) {
    if (h != null) h.post(new Runnable() { public void run() { abrir(); } });
  }
  @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int alt) {}
  @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { return true; }
  @Override public void onSurfaceTextureUpdated(SurfaceTexture st) {}

  // ---------------------------------------------------------------- camera (thread h)

  private String idCamera() { return "frontal".equals(lente) ? "1" : "0"; }

  private void abrir() {
    if (dev != null || abrindo || !textura.isAvailable() || isFinishing()) return;
    try {
      final String id = idCamera();
      fisica = "frontal".equals(lente) ? null : lente;
      chars = mgr.getCameraCharacteristics(fisica != null ? fisica : id);
      abrindo = true;
      mgr.openCamera(id, new CameraDevice.StateCallback() {
        @Override public void onOpened(CameraDevice d) { abrindo = false; dev = d; criarSessao(); }
        @Override public void onDisconnected(CameraDevice d) { abrindo = false; d.close(); if (dev == d) { dev = null; sessao = null; } }
        @Override public void onError(CameraDevice d, int erro) {
          abrindo = false; d.close(); if (dev == d) { dev = null; sessao = null; }
          log("erro da camera " + erro);
          mostrar("Câmera ocupada (" + erro + ")");
        }
      }, h);
    } catch (Throwable t) {
      abrindo = false;
      log("abrir " + t);
      mostrar("Câmera indisponível");
    }
  }

  private void criarSessao() {
    try {
      SurfaceTexture st = textura.getSurfaceTexture();
      if (st == null || dev == null) return;
      StreamConfigurationMap mapa = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
      Size p = tamanhoPrevia(mapa.getOutputSizes(SurfaceTexture.class));
      st.setDefaultBufferSize(p.getWidth(), p.getHeight());
      previa = new Surface(st);
      Size raw = maior(mapa.getOutputSizes(ImageFormat.RAW_SENSOR));
      soltarLeitor();
      leitor = ImageReader.newInstance(raw.getWidth(), raw.getHeight(), ImageFormat.RAW_SENSOR, 9);
      leitor.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
        @Override public void onImageAvailable(ImageReader r) {
          Image img = r.acquireNextImage();
          if (img == null) return;
          imagens.put(img.getTimestamp(), img);
          parear(false);
        }
      }, h);
      List<OutputConfiguration> saidas = new ArrayList<OutputConfiguration>();
      saidas.add(new OutputConfiguration(previa));
      saidas.add(new OutputConfiguration(leitor.getSurface()));
      if (fisica != null) for (OutputConfiguration o : saidas) o.setPhysicalCameraId(fisica);
      medicao = null;
      dev.createCaptureSession(new SessionConfiguration(SessionConfiguration.SESSION_REGULAR, saidas,
          new Executor() { @Override public void execute(Runnable r) { h.post(r); } },
          new CameraCaptureSession.StateCallback() {
            @Override public void onConfigured(CameraCaptureSession s) { sessao = s; ligarPrevia(); }
            @Override public void onConfigureFailed(CameraCaptureSession s) { mostrar("Falha ao configurar a lente"); }
          }));
      log("sessao lente=" + lente + " raw=" + raw + " previa=" + p);
    } catch (Throwable t) {
      log("sessao " + t);
      mostrar("Falha ao abrir a lente");
    }
  }

  private void fechar() {
    try { if (sessao != null) sessao.close(); } catch (Throwable ignored) {}
    sessao = null;
    try { if (dev != null) dev.close(); } catch (Throwable ignored) {}
    dev = null;
    abrindo = false;
    soltarLeitor();
  }

  /** Fecha o leitor depois dos quadros que ja estao na fila de gravacao (os Image deles sao dele). */
  private void soltarLeitor() {
    final ImageReader velho = leitor;
    leitor = null;
    if (velho != null) grava.post(new Runnable() { public void run() { velho.close(); } });
  }

  private boolean temFoco() {
    Float m = chars.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
    return m != null && m > 0f;
  }

  private void ligarPrevia() {
    try {
      if (sessao == null || dev == null) return;
      CaptureRequest.Builder b = dev.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
      b.addTarget(previa);
      if (temFoco()) b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
      if (tempoEscolhido > 0 && isoEscolhido != 0) {   // os dois manuais: a previa simula (no maximo 1 s por quadro)
        Range<Integer> r = chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
        long[] pv = BktCalc.previa(tempoEscolhido, isoAtual(), r.getLower(), r.getUpper());
        b.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
        b.set(CaptureRequest.SENSOR_EXPOSURE_TIME, pv[0]);
        b.set(CaptureRequest.SENSOR_SENSITIVITY, (int) pv[1]);
        b.set(CaptureRequest.SENSOR_FRAME_DURATION, pv[0]);
      }
      sessao.setRepeatingRequest(b.build(), new CameraCaptureSession.CaptureCallback() {
        @Override public void onCaptureCompleted(CameraCaptureSession s, CaptureRequest q, TotalCaptureResult t) {
          medicao = doSensor(t);
          Integer bo = t.get(CaptureResult.CONTROL_POST_RAW_SENSITIVITY_BOOST);
          boost = bo == null ? 100 : bo;
          long agora = SystemClock.uptimeMillis();
          if (agora - infoEm > 400) { infoEm = agora; atualizarInfo(); }
        }
      }, h);
    } catch (Throwable t) {
      log("previa " + t);
    }
  }

  private CaptureResult doSensor(TotalCaptureResult t) {
    if (fisica != null) {
      CaptureResult r = t.getPhysicalCameraResults().get(fisica);
      if (r != null) return r;
    }
    return t;
  }

  private int isoAtual() {
    if (isoEscolhido != -1) return isoEscolhido;
    Range<Integer> r = chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
    return r.getLower();
  }

  /** {ns, iso, EV x 10} de cada quadro, com a medicao atual da previa. */
  private long[][] planejar() {
    CaptureResult m = medicao;
    if (m == null || chars == null) return null;
    Long ae = m.get(CaptureResult.SENSOR_EXPOSURE_TIME);
    Integer ai = m.get(CaptureResult.SENSOR_SENSITIVITY);
    if (ae == null || ai == null) return null;
    Range<Long> rt = chars.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);
    Range<Integer> ri = chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
    long tMin = rt.getLower(), tMax = Math.max(rt.getUpper(), 50_000_000_000L);
    long[] base = BktCalc.base(ae, ai * boost / 100, tempoEscolhido, isoEscolhido == 0 ? 0 : isoAtual(),
        tMin, tMax, ri.getLower(), ri.getUpper());
    return BktCalc.plano(base, quadros, passo, tempoEscolhido == 0, isoEscolhido == 0, tMin, tMax, ri.getLower(), ri.getUpper());
  }

  private void disparar() {
    if (ocupado || h == null) return;
    ocupado = true;
    pintarDisparo();
    h.post(new Runnable() { public void run() { contar(atraso); } });
  }

  private void contar(final int falta) {
    if (sessao == null || medicao == null) { liberar("Aguarde a prévia"); return; }
    if (falta > 0) {
      mostrarContagem(String.valueOf(falta));
      h.postDelayed(new Runnable() { public void run() { contar(falta - 1); } }, 1000);
      return;
    }
    mostrarContagem("");
    capturar();
  }

  private void capturar() {
    try {
      long[][] plano = planejar();
      if (plano == null) { liberar("Sem medição de luz"); return; }
      float[] ev = new float[plano.length];
      for (int i = 0; i < plano.length; i++) ev[i] = plano[i][2] / 10f;
      CaptureResult m = medicao;
      Float foco = m.get(CaptureResult.LENS_FOCUS_DISTANCE);
      List<CaptureRequest> pedidos = new ArrayList<CaptureRequest>();
      StringBuilder desc = new StringBuilder();
      long soma = 0;
      for (int i = 0; i < plano.length; i++) {
        CaptureRequest.Builder b = dev.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
        b.addTarget(leitor.getSurface());
        b.set(CaptureRequest.CONTROL_ENABLE_ZSL, false);
        b.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF);
        b.set(CaptureRequest.SENSOR_EXPOSURE_TIME, plano[i][0]);
        b.set(CaptureRequest.SENSOR_SENSITIVITY, (int) plano[i][1]);
        b.set(CaptureRequest.SENSOR_FRAME_DURATION, plano[i][0]);
        if (temFoco() && foco != null) {   // o mesmo foco em todos os quadros
          b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF);
          b.set(CaptureRequest.LENS_FOCUS_DISTANCE, foco);
        }
        b.set(CaptureRequest.CONTROL_AWB_LOCK, true);
        b.set(CaptureRequest.STATISTICS_LENS_SHADING_MAP_MODE, CaptureRequest.STATISTICS_LENS_SHADING_MAP_MODE_ON);
        b.setTag(Integer.valueOf(i));
        pedidos.add(b.build());
        soma += plano[i][0];
        desc.append(i > 0 ? " · " : "").append(BktCalc.tempo(plano[i][0])).append(" ISO ").append(plano[i][1]);
      }
      esperados = pedidos.size();
      completos = falhas = gravados = enfileirados = salvos = 0;
      capturaTerminada = false;
      passosCaptura = ev;
      prefixo = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
      exifCaptura = BktCalc.exif(chars.get(CameraCharacteristics.SENSOR_ORIENTATION), aparelho,
          chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT);
      for (Image velha : imagens.values()) velha.close();
      imagens.clear();
      resultados.clear();
      log("disparo lente=" + lente + " " + desc + " foco=" + foco);
      mostrar("Capturando 1/" + esperados);
      sessao.stopRepeating();
      final int serie = ++series;
      sessao.captureBurst(pedidos, new CameraCaptureSession.CaptureCallback() {
        @Override public void onCaptureCompleted(CameraCaptureSession s, CaptureRequest q, TotalCaptureResult t) {
          if (serie != series) return;
          int i = (Integer) q.getTag();
          CaptureResult r = doSensor(t);
          Long quando = r.get(CaptureResult.SENSOR_TIMESTAMP);
          if (quando == null) quando = t.get(CaptureResult.SENSOR_TIMESTAMP);
          resultados.put(quando, new Object[] {r, i});
          completos++;
          log("quadro " + i + " t=" + r.get(CaptureResult.SENSOR_EXPOSURE_TIME) + " iso=" + r.get(CaptureResult.SENSOR_SENSITIVITY)
              + " ts=" + quando);
          if (completos + falhas < esperados) mostrar("Capturando " + (completos + falhas + 1) + "/" + esperados);
          parear(false);
          if (completos + falhas >= esperados) terminarCaptura();
        }
        @Override public void onCaptureFailed(CameraCaptureSession s, CaptureRequest q, CaptureFailure f) {
          if (serie != series) return;
          falhas++;
          log("quadro " + q.getTag() + " falhou razao=" + f.getReason());
          if (completos + falhas >= esperados) terminarCaptura();
        }
      }, h);
      h.postDelayed(new Runnable() { public void run() {   // a camera nunca devolveu os quadros
        if (serie == series && ocupado && completos + falhas < esperados) {
          series++;
          log("tempo esgotado " + completos + "/" + esperados);
          try { sessao.abortCaptures(); } catch (Throwable ignored) {}
          liberar("A captura não completou (" + completos + "/" + esperados + ")");
          ligarPrevia();
        }
      }}, soma / 1_000_000 * 2 + 15_000);
    } catch (Throwable t) {
      log("capturar " + t);
      liberar("Falha no disparo");
      ligarPrevia();
    }
  }

  private void terminarCaptura() {
    capturaTerminada = true;
    ligarPrevia();
    if (completos == 0) { capturaTerminada = false; liberar("Falhou: nenhum quadro"); return; }
    final int serie = series;
    h.postDelayed(new Runnable() { public void run() {   // imagem com timestamp diferente ou que nao chegou
      if (serie != series || !capturaTerminada) return;
      parear(true);
      if (enfileirados < completos) { log("sem imagem: " + (completos - enfileirados)); completos = enfileirados; }
      fimDaGravacao();
    }}, 4000);
    fimDaGravacao();
  }

  /** Junta imagem e resultado pelo timestamp; no fim, o que sobrar e pareado na ordem. */
  private void parear(boolean fim) {
    List<Long> usados = new ArrayList<Long>();
    for (Long ts : imagens.keySet()) {
      Object[] r = resultados.get(ts);
      if (r != null) { gravar(imagens.get(ts), (CaptureResult) r[0], (Integer) r[1]); usados.add(ts); }
    }
    for (Long ts : usados) { imagens.remove(ts); resultados.remove(ts); }
    while (fim && !imagens.isEmpty() && !resultados.isEmpty()) {
      Object[] r = resultados.pollFirstEntry().getValue();
      log("par pela ordem, quadro " + r[1]);
      gravar(imagens.pollFirstEntry().getValue(), (CaptureResult) r[0], (Integer) r[1]);
    }
  }

  private void gravar(final Image img, final CaptureResult r, final int i) {
    enfileirados++;
    final CameraCharacteristics c = chars;
    final String nome = prefixo + "_BKT" + (i + 1) + "_" + BktCalc.ev(passosCaptura[i]).replace(',', '.') + "EV.dng";
    final int exif = exifCaptura;
    grava.post(new Runnable() { public void run() {
      boolean ok = false;
      Uri u = null;
      try {
        ContentValues v = new ContentValues();
        v.put(MediaStore.Images.Media.DISPLAY_NAME, nome);
        v.put(MediaStore.Images.Media.MIME_TYPE, "image/x-adobe-dng");
        v.put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/Camera");
        v.put(MediaStore.Images.Media.IS_PENDING, 1);
        u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
        OutputStream os = getContentResolver().openOutputStream(u);
        try {
          escreverDng(c, r, exif, img, os);
        } finally {
          os.close();
        }
        ContentValues p = new ContentValues();
        p.put(MediaStore.Images.Media.IS_PENDING, 0);
        getContentResolver().update(u, p, null, null);
        ok = true;
        log("salvo " + nome);
      } catch (Throwable t) {
        log("gravar " + nome + " " + t);
        if (u != null) try { getContentResolver().delete(u, null, null); } catch (Throwable ignored) {}
      } finally {
        img.close();
      }
      final boolean deu = ok;
      h.post(new Runnable() { public void run() {
        gravados++;
        if (deu) salvos++;
        fimDaGravacao();
      }});
    }});
  }

  private static void dngCreator(CameraCharacteristics c, CaptureResult r, int exif, Image img, OutputStream os)
      throws IOException {
    DngCreator d = new DngCreator(c, r);
    try {
      d.setOrientation(exif);
      d.writeImage(os, img);
    } finally {
      d.close();
    }
  }

  /** DngCreator na memoria e acabamento (DngPos): autor, focal em 35 mm e mosaico sem perdas. Qualquer falha grava o
   *  original. debug.clone.dngpos=0 desliga tudo. */
  private static void escreverDng(CameraCharacteristics c, CaptureResult r, int exif, Image img, OutputStream os)
      throws IOException {
    byte[] pronto = null;
    try {
      long mosaico = 2L * img.getWidth() * img.getHeight();
      if (Fx.prop("debug.clone.dngpos", 1f) != 0f && mosaico <= 64 << 20) {
        ByteArrayOutputStream memoria = new ByteArrayOutputStream((int) mosaico + (1 << 18));
        dngCreator(c, r, exif, img, memoria);
        pronto = memoria.toByteArray();
        memoria = null;
        byte[] novo = acabar(r, pronto);
        if (novo != null) {
          log("dngpos " + pronto.length + " -> " + novo.length);
          pronto = novo;
        }
      }
    } catch (Throwable t) {
      log("dngpos: " + t);
    }
    if (pronto != null) { os.write(pronto); return; }
    img.getPlanes()[0].getBuffer().rewind();
    dngCreator(c, r, exif, img, os);
  }

  private static byte[] acabar(CaptureResult r, byte[] dng) {
    byte[] autor = null, direitos = null;
    SharedPreferences p = Fx.prop("debug.clone.autoria", 1f) == 0f ? null : Fx.prefs();
    if (p != null) {
      String a = Autor.limpa(p.getAll().get("clone_autor")), d = Autor.limpa(p.getAll().get("clone_direitos"));
      if (a.length() > 0) autor = Autor.ascii(a);
      if (d.length() > 0) direitos = Autor.ascii(d);
    }
    int f35 = 0;
    Float focal = r.get(CaptureResult.LENS_FOCAL_LENGTH);
    if (focal != null && Fx.prop("debug.clone.dngf35", 1f) != 0f && android.os.Build.MODEL.startsWith("SM-S938"))
      f35 = DngFocalCalc.em35(focal, 0);   // o bracketing captura o quadro inteiro da lente escolhida, sem zoom
    return DngPos.processa(dng, autor, direitos, f35, Fx.prop("debug.clone.dngcomp", 1f) != 0f);
  }

  private void fimDaGravacao() {
    if (!capturaTerminada) return;
    if (gravados < completos) { mostrar("Salvando " + (gravados + 1) + "/" + completos); return; }
    capturaTerminada = false;
    log("fim: salvos " + salvos + "/" + esperados);
    liberar(salvos == esperados ? salvos + " DNG salvos em DCIM/Camera" : "Salvos " + salvos + " de " + esperados + " DNG");
  }

  private void liberar(String mensagem) {
    ocupado = false;
    mostrarContagem("");
    mostrar(mensagem);
    runOnUiThread(new Runnable() { public void run() { pintarDisparo(); } });
  }

  private static Size tamanhoPrevia(Size[] s) {
    Size melhor = null;
    for (Size t : s) {
      if (t.getWidth() * 3 != t.getHeight() * 4 || t.getWidth() > 1920) continue;
      if (melhor == null || t.getWidth() > melhor.getWidth()) melhor = t;
    }
    return melhor != null ? melhor : new Size(1440, 1080);
  }

  private static Size maior(Size[] s) {
    Size m = s[0];
    for (Size t : s) if ((long) t.getWidth() * t.getHeight() > (long) m.getWidth() * m.getHeight()) m = t;
    return m;
  }

  // ---------------------------------------------------------------- tela

  private int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

  private void montarTela() {
    LinearLayout coluna = new LinearLayout(this);
    coluna.setOrientation(LinearLayout.VERTICAL);
    coluna.setBackgroundColor(0xFF000000);

    FrameLayout topo = new FrameLayout(this);
    TextView fechar = texto("✕", 20f, 0xFFFFFFFF);
    fechar.setContentDescription("Fechar bracketing");
    fechar.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
    topo.addView(fechar, new FrameLayout.LayoutParams(dp(52), -1, Gravity.START));
    topo.addView(texto("AEB (bracketing DNG)", 15f, 0xFFFFFFFF), new FrameLayout.LayoutParams(-2, -1, Gravity.CENTER));
    final TextView timer = texto("Timer " + atraso + "s", 13f, atraso > 0 ? AMARELO : 0xFFFFFFFF);
    timer.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
      int i = 0;
      while (i < ATRASOS.length && ATRASOS[i] != atraso) i++;
      atraso = ATRASOS[(i + 1) % ATRASOS.length];
      timer.setText("Timer " + atraso + "s");
      timer.setTextColor(atraso > 0 ? AMARELO : 0xFFFFFFFF);
      salvar();
    }});
    topo.addView(timer, new FrameLayout.LayoutParams(dp(96), -1, Gravity.END));
    LinearLayout.LayoutParams lt = new LinearLayout.LayoutParams(-1, dp(44));
    lt.topMargin = dp(4);
    coluna.addView(topo, lt);


    FrameLayout quadro = new FrameLayout(this);
    textura = new TextureView(this);
    textura.setSurfaceTextureListener(this);
    quadro.addView(textura, new FrameLayout.LayoutParams(1, 1, Gravity.CENTER));
    quadro.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {   // o maior 3:4 que couber
      public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
        final int pw = Math.min(r - l, (b - t) * 3 / 4), ph = pw * 4 / 3;
        final FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) textura.getLayoutParams();
        if (p.width != pw || p.height != ph) v.post(new Runnable() { public void run() {
          p.width = pw; p.height = ph; textura.setLayoutParams(p);
        }});
      }
    });
    contagem = texto("", 72f, AMARELO);
    quadro.addView(contagem, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
    estado = texto("", 14f, 0xFFFFFFFF);
    estado.setShadowLayer(4f, 0f, 0f, 0xFF000000);
    quadro.addView(estado, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
    coluna.addView(quadro, new LinearLayout.LayoutParams(-1, 0, 1f));

    info = texto("Medindo…", 12f, 0xFFCCCCCC);
    info.setMaxLines(2);                                  // 7 quadros com ISO por quadro nao cabem em uma linha
    info.setMinHeight(dp(22));
    coluna.addView(info, new LinearLayout.LayoutParams(-1, -2));

    fila(coluna, "Lente", LENTES_NOME, indice(LENTES, lente), new Escolha() { public boolean escolheu(int i) {
      if (ocupado) return false;
      lente = LENTES[i];
      salvar();
      if (h != null) h.post(new Runnable() { public void run() { medicao = null; fechar(); abrir(); } });
      return true;
    }});
    fila(coluna, "Quadros", new String[] {"3", "5", "7"}, indice(QUADROS, quadros), new Escolha() { public boolean escolheu(int i) {
      quadros = QUADROS[i]; salvar(); atualizarInfo(); return true;
    }});
    fila(coluna, "Passo EV", new String[] {"Auto", "0,5", "1", "1,5", "2", "3"}, indice(PASSOS, passo), new Escolha() { public boolean escolheu(int i) {
      passo = PASSOS[i]; salvar(); atualizarInfo(); return true;
    }});
    String[] tempos = new String[TEMPOS.length];
    for (int i = 0; i < tempos.length; i++) tempos[i] = TEMPOS[i] == 0 ? "Auto" : BktCalc.tempo(TEMPOS[i]);
    fila(coluna, "Obturador", tempos, indice(TEMPOS, tempoEscolhido), new Escolha() { public boolean escolheu(int i) {
      tempoEscolhido = TEMPOS[i]; salvar(); religarPrevia(); return true;
    }});
    String[] isos = new String[ISOS.length];
    for (int i = 0; i < isos.length; i++) isos[i] = ISOS[i] == 0 ? "Auto" : ISOS[i] == -1 ? "Mín" : String.valueOf(ISOS[i]);
    fila(coluna, "ISO", isos, indice(ISOS, isoEscolhido), new Escolha() { public boolean escolheu(int i) {
      isoEscolhido = ISOS[i]; salvar(); religarPrevia(); return true;
    }});

    FrameLayout base = new FrameLayout(this);
    disparo = new View(this);
    disparo.setContentDescription("Disparar bracketing");
    disparo.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { disparar(); } });
    base.addView(disparo, new FrameLayout.LayoutParams(dp(68), dp(68), Gravity.CENTER));
    pintarDisparo();
    coluna.addView(base, new LinearLayout.LayoutParams(-1, dp(84)));
    setContentView(coluna);
  }

  private interface Escolha { boolean escolheu(int i); }

  private void fila(LinearLayout coluna, String titulo, String[] nomes, int marcado, final Escolha e) {
    LinearLayout linha = new LinearLayout(this);
    linha.setOrientation(LinearLayout.HORIZONTAL);
    TextView t = texto(titulo, 11f, 0xFF999999);
    t.setGravity(Gravity.CENTER_VERTICAL);
    t.setPadding(dp(12), 0, 0, 0);
    linha.addView(t, new LinearLayout.LayoutParams(dp(72), -1));
    final HorizontalScrollView rolo = new HorizontalScrollView(this);
    rolo.setHorizontalScrollBarEnabled(false);
    LinearLayout itens = new LinearLayout(this);
    final TextView[] chips = new TextView[nomes.length];
    for (int i = 0; i < nomes.length; i++) {
      final int k = i;
      final TextView c = texto(nomes[i], 13f, 0xFFFFFFFF);
      c.setPadding(dp(11), 0, dp(11), 0);
      c.setContentDescription(titulo + " " + nomes[i]);
      c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
        if (e.escolheu(k)) marcar(chips, k);
      }});
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(26));
      lp.rightMargin = dp(4);
      lp.gravity = Gravity.CENTER_VERTICAL;
      itens.addView(c, lp);
      chips[i] = c;
    }
    rolo.addView(itens);
    linha.addView(rolo, new LinearLayout.LayoutParams(0, -1, 1f));
    coluna.addView(linha, new LinearLayout.LayoutParams(-1, dp(32)));
    marcar(chips, marcado);
    rolo.post(new Runnable() { public void run() { rolo.scrollTo(Math.max(0, chips[marcadoDe(chips)].getLeft() - dp(100)), 0); } });
  }

  private static void marcar(TextView[] chips, int k) {
    for (int i = 0; i < chips.length; i++) {
      boolean s = i == k;
      chips[i].setTag(s);
      chips[i].setSelected(s);
      chips[i].setTextColor(s ? AMARELO : 0xFFFFFFFF);
      GradientDrawable bg = new GradientDrawable();
      bg.setCornerRadius(100f);
      bg.setColor(s ? 0xFF2E2E2E : 0x00000000);
      chips[i].setBackground(bg);
    }
  }

  private static int marcadoDe(TextView[] chips) {
    for (int i = 0; i < chips.length; i++) if (Boolean.TRUE.equals(chips[i].getTag())) return i;
    return 0;
  }

  private TextView texto(String s, float sp, int cor) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(sp);
    t.setTextColor(cor);
    t.setGravity(Gravity.CENTER);
    return t;
  }

  private void pintarDisparo() {
    if (disparo == null) return;
    GradientDrawable d = new GradientDrawable();
    d.setShape(GradientDrawable.OVAL);
    d.setColor(ocupado ? 0xFF555555 : 0xFFFFFFFF);
    d.setStroke(dp(5), 0xFF888888);
    disparo.setBackground(d);
  }

  private final Runnable limpar = new Runnable() { public void run() { if (!ocupado) estado.setText(""); } };

  private void mostrar(final String s) {
    runOnUiThread(new Runnable() { public void run() {
      estado.removeCallbacks(limpar);
      estado.setText(s);
      if (!ocupado) estado.postDelayed(limpar, 6000);
    }});
  }

  private void mostrarContagem(final String s) {
    runOnUiThread(new Runnable() { public void run() { contagem.setText(s); } });
  }

  private void religarPrevia() {
    if (h != null) h.post(new Runnable() { public void run() { if (!ocupado) ligarPrevia(); atualizarInfo(); } });
  }

  private void atualizarInfo() {
    if (h == null) return;
    h.post(new Runnable() { public void run() {
      final long[][] p = planejar();
      if (p == null) return;
      StringBuilder b = new StringBuilder();
      boolean mesmoIso = true;
      for (long[] q : p) mesmoIso &= q[1] == p[0][1];
      for (int i = 0; i < p.length; i++) {
        b.append(i > 0 ? " · " : "").append(BktCalc.tempo(p[i][0]));
        if (!mesmoIso) b.append("@").append(p[i][1]);       // tempo@ISO
      }
      if (mesmoIso) b.append("   ISO ").append(p[0][1]);
      final String s = b.toString();
      runOnUiThread(new Runnable() { public void run() { info.setText(s); } });
    }});
  }

  // ---------------------------------------------------------------- preferencias

  private SharedPreferences prefs() { return getSharedPreferences("clone_bkt", MODE_PRIVATE); }

  private void carregar() {
    SharedPreferences p = prefs();
    lente = p.getString("lente", "5");
    quadros = p.getInt("quadros", 3);
    passo = p.getFloat("passo2", 0f);   // chave nova: a escada automatica vira o padrao (o antigo era sempre 2 EV)
    tempoEscolhido = p.getLong("tempo", 0);
    isoEscolhido = p.getInt("iso", 0);
    atraso = p.getInt("atraso", 0);
  }

  private void salvar() {
    prefs().edit().putString("lente", lente).putInt("quadros", quadros).putFloat("passo2", passo)
        .putLong("tempo", tempoEscolhido).putInt("iso", isoEscolhido).putInt("atraso", atraso).apply();
  }

  private static int indice(String[] v, String x) { for (int i = 0; i < v.length; i++) if (v[i].equals(x)) return i; return 0; }
  private static int indice(int[] v, int x) { for (int i = 0; i < v.length; i++) if (v[i] == x) return i; return 0; }
  private static int indice(long[] v, long x) { for (int i = 0; i < v.length; i++) if (v[i] == x) return i; return 0; }
  private static int indice(float[] v, float x) { for (int i = 0; i < v.length; i++) if (v[i] == x) return i; return 0; }
}
