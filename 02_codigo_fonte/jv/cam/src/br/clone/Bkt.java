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
  private static final float[] PASSOS = {0f, 0.5f, 1f, 1.5f, 2f, 3f, BktCalc.NOITE};   // 0 = escada automatica
  private static final long[] TEMPOS = {0, 83_333L, 250_000L, 1_000_000L, 4_000_000L, 16_666_667L, 33_333_333L,
      66_666_667L, 125_000_000L, 250_000_000L, 500_000_000L, 1_000_000_000L, 2_000_000_000L, 4_000_000_000L,
      8_000_000_000L, 15_000_000_000L, 30_000_000_000L, 50_000_000_000L};
  private static final int[] ISOS = {0, -1, 50, 100, 200, 400, 800, 1600, 3200};   // 0 = auto, -1 = minimo do sensor
  private static final int[] ATRASOS = {0, 2, 5};
  private static final int AMARELO = 0xFFFFD500;   // o dos modos de MAIS

  // escolhas (guardadas)
  private volatile String lente = "5";
  private volatile int quadros = 3, isoEscolhido = 0, atraso = 0;
  private volatile float passo = 0f;
  private volatile long tempoEscolhido = 0;
  private boolean soJpg;                     // com Juntar HDR: no fim fica so o _HDR.jpg
  private boolean pro;                       // aberto pelo modo Pro: la o bracketing pode sair solto
  private boolean soltoLiberado() { return pro || Fx.prop("debug.clone.bktsolto", 0f) != 0f; }
  private boolean junta() {
    return BktCalc.juntaHdr(pro, juntar, Fx.prop("debug.clone.juntahdr", -1f), passo == BktCalc.NOITE, soltoLiberado() && !pro);
  }
  private static final java.util.Set<String> SO_JPG =   // series disparadas com "So JPG": vale o ajuste do disparo
      java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<String, Boolean>());
  private static final java.util.Map<String, java.util.Queue<Uri>> DNGS =   // DNG de cada serie, para apagar no so-JPG
      new java.util.concurrent.ConcurrentHashMap<String, java.util.Queue<Uri>>();
  private volatile boolean juntar;          // Juntar HDR (alinha a mao; o que se mexe na cena sai com rastro)
  // fila de fundo: series com copias sendo gravadas (PENDENTES) ou esperando/fazendo a fusao (NA_FILA)
  private static final java.util.Set<String> PENDENTES =
      java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
  private static final java.util.Set<String> NA_FILA =
      java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
  private static Handler funde;             // uma fusao por vez, no processo inteiro
  private static String ultimoNome;
  private static volatile Bkt naTela;       // quem mostra o andamento da fila
  private BktFila.Serie atual;              // o disparo em captura (thread h)
  // quadros RAW emprestados e ainda nao fechados, de todos os leitores e telas: o teto e de memoria do processo
  private static final java.util.concurrent.atomic.AtomicInteger PRESOS =
      new java.util.concurrent.atomic.AtomicInteger();

  private static synchronized Handler filaDeFusao() {
    if (funde == null) {
      HandlerThread t = new HandlerThread("bkt-funde"); t.start(); funde = new Handler(t.getLooper());
    }
    return funde;
  }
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
  private int esperados, completos, falhas, enfileirados, series;
  private boolean capturaTerminada;
  private boolean interrompido;
  private float[] passosCaptura;
  // sonda ZSL (debug.clone.zsl: -1 desligada; 0 = so mede; N = anel com os N ultimos RAW da previa)
  private final java.util.ArrayDeque<Image> anel = new java.util.ArrayDeque<Image>();
  private int zsl = -1, rawVistos, previaVistos;
  private long medidoEm, primeiroDisparo = -1;
  private final java.util.TreeMap<Long, CaptureResult> daPrevia = new java.util.TreeMap<Long, CaptureResult>();  // ultimos resultados
  private double luzMedida;   // ns x ISO da medicao usada no ultimo planejar()
  private static final java.util.Map<String, Double> MEDIDO = new java.util.concurrent.ConcurrentHashMap<String, Double>(); // por serie, s x ISO
  private String prefixo;
  private int exifCaptura = 1;
  private final int[] cortes = new int[5];  // focal escolhida por lente (ordem de LENTES), 0 = lente inteira
  private double corteCaptura = 1;          // o da serie disparada
  private View moldura;                     // enquadramento do recorte sobre a previa
  private int iLente() { return Math.max(0, java.util.Arrays.asList(LENTES).indexOf(lente)); }
  private double fatorCorte() {
    return Fx.prop("debug.clone.bktcorte", 1f) != 0f ? BktCalc.fator(lente, cortes[iLente()]) : 1;
  }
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

  // movimento: ultimas leituras do giroscopio (rad/s) e da aceleracao linear (m/s2), ao quadrado, so na thread h
  private final long[][] movT = new long[2][256];
  private final float[][] movV = new float[2][256];
  private final int[] movI = new int[2];
  private volatile long apertoEm;
  private final android.hardware.SensorEventListener movimento = new android.hardware.SensorEventListener() {
    @Override public void onSensorChanged(android.hardware.SensorEvent e) {
      int q = e.sensor.getType() == android.hardware.Sensor.TYPE_GYROSCOPE ? 0 : 1, i = movI[q]++ & 255;
      movT[q][i] = e.timestamp;
      movV[q][i] = e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2];
    }
    @Override public void onAccuracyChanged(android.hardware.Sensor s, int a) {}
  };

  /** RMS entre fim-700 ms e fim; -1 sem leituras. */
  private double rms(int q, long fim) {
    double soma = 0;
    int n = 0;
    for (int i = 0; i < 256; i++) if (movT[q][i] > fim - 700_000_000L && movT[q][i] <= fim) { soma += movV[q][i]; n++; }
    return n < 5 ? -1 : Math.sqrt(soma / n);
  }

  /** Maior ISO que chega ao RAW (acima disso o ganho e digital). */
  private int isoAnalogico(int maximo) {
    Integer a = chars.get(CameraCharacteristics.SENSOR_MAX_ANALOG_SENSITIVITY);
    return a == null ? maximo : a;
  }

  /** Teto do quadro mais longo. No disparo imediato, mede antes do toque (que sacode o aparelho). */
  private long tetoMovimento(boolean disparo) {
    float forca = Fx.prop("debug.clone.tetomov", -1f);          // >0 = teto fixo em ms
    if (forca > 0) return (long) (forca * 1_000_000L);
    long agora = android.os.SystemClock.elapsedRealtimeNanos();
    long fim = disparo && atraso == 0 ? apertoEm - 120_000_000L : agora;
    double giro = rms(0, fim), acel = rms(1, fim);
    float[] f = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
    android.util.SizeF s = chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
    android.graphics.Rect a = chars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
    double fpx = f == null || s == null || a == null ? 0 : f[0] / s.getWidth() * a.width();
    int[] ois = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION);
    boolean temOis = false;
    if (ois != null) for (int m : ois) temOis |= m == 1;
    if (!temOis) fpx *= 4;                                       // sem estabilizador nao ha a folga de 2 pontos
    long t = BktCalc.teto(giro, acel, fpx);
    if (disparo) log(String.format(Locale.US, "movimento giro=%.4f acel=%.3f focalPx=%.0f ois=%b teto=%s",
        giro, acel, fpx, temOis, BktCalc.tempo(t)));
    return t;
  }

  private static void log(String s) { android.util.Log.i(TAG, s); }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    hiloGrava = new HandlerThread("bkt-grava"); hiloGrava.start(); grava = new Handler(hiloGrava.getLooper());
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    getWindow().setNavigationBarColor(0xFF000000);
    mgr = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
    carregar();
    java.io.File[] sobras = new java.io.File(getCacheDir(), "hdr").listFiles();
    if (sobras != null) for (java.io.File s : sobras)
      if (!PENDENTES.contains(s.getName()) && !NA_FILA.contains(s.getName())) apagar(s);
    pro = getIntent() != null && getIntent().getBooleanExtra("pro", false);
    String pedida = getIntent() == null ? null : getIntent().getStringExtra("lente");
    if (pedida != null) for (String l : LENTES) if (l.equals(pedida)) lente = l;
    int zoom = getIntent() == null ? 0 : getIntent().getIntExtra("zoom", 0);   // abre na focal escolhida na camera
    cortes[iLente()] = BktCalc.corteInicial(lente, zoom, cortes[iLente()]);
    montarTela();
    giro = new OrientationEventListener(this) {
      @Override public void onOrientationChanged(int o) { if (o != ORIENTATION_UNKNOWN) aparelho = o; }
    };
  }

  @Override protected void onDestroy() {
    if (naTela == this) naTela = null;
    hiloGrava.quitSafely();   // termina de gravar o que ja chegou
    super.onDestroy();
  }

  @Override protected void onResume() {
    super.onResume();
    hilo = new HandlerThread("bkt-camera"); hilo.start(); h = new Handler(hilo.getLooper());
    naTela = this;
    ocupado = false;
    contagem.setText("");
    estado.setText(interrompido ? "Sequência interrompida" : NA_FILA.isEmpty() ? "" : "Processando HDR…");
    interrompido = false;
    pintarDisparo();
    giro.enable();
    android.hardware.SensorManager sm = (android.hardware.SensorManager) getSystemService(Context.SENSOR_SERVICE);
    for (int tipo : new int[] {android.hardware.Sensor.TYPE_GYROSCOPE, android.hardware.Sensor.TYPE_LINEAR_ACCELERATION}) {
      android.hardware.Sensor s = sm.getDefaultSensor(tipo);
      if (s != null) sm.registerListener(movimento, s, 10_000, h);
    }
    livre = new CameraManager.AvailabilityCallback() {
      @Override public void onCameraAvailable(String id) { if (id.equals(idCamera())) abrir(); }
    };
    mgr.registerAvailabilityCallback(livre, h);
    if (textura.isAvailable()) h.post(new Runnable() { public void run() { abrir(); } });
  }

  @Override protected void onPause() {
    interrompido = ocupado;
    giro.disable();
    ((android.hardware.SensorManager) getSystemService(Context.SENSOR_SERVICE)).unregisterListener(movimento);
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
      leitor = ImageReader.newInstance(raw.getWidth(), raw.getHeight(), ImageFormat.RAW_SENSOR, BktFila.MAX_IMAGENS);
      leitor.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
        @Override public void onImageAvailable(ImageReader r) {
          if (r != leitor) return;   // leitor antigo: o close() dele libera o que sobrar
          Image img;
          try { img = r.acquireNextImage(); } catch (IllegalStateException e) { log("leitor cheio " + e.getMessage()); return; }
          if (img == null) return;
          if (atual == null) {
            if (zsl <= 0) { img.close(); return; }   // sobra de uma serie ja encerrada
            rawVistos++;
            anel.add(img);
            while (!anel.isEmpty() && anel.size() > Math.min(zsl + 2, BktFila.MAX_IMAGENS - PRESOS.get() - 2)) anel.poll().close();   // +2: os ultimos ainda sem resultado
            return;
          }
          if (zsl > 0 && (primeiroDisparo < 0 || img.getTimestamp() < primeiroDisparo)) { img.close(); return; }  // da previa
          imagens.put(img.getTimestamp(), img);
          PRESOS.incrementAndGet();
          parear(false);
          verificarFim();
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
    // saiu no meio do disparo: encerra a serie antes de fechar a camera, para avisar quantos quadros foram salvos,
    // desistir do HDR incompleto e nao deixar quadro atrasado preso
    if (atual != null) {
      series++;
      capturaTerminada = false;
      fecharSerie();
    }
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
    final String serieNome = prefixo;
    fecharSobras();
    soltarAnel();
    daPrevia.clear();
    if (velho != null) grava.post(new Runnable() { public void run() {
      velho.close();
      desistirHdr(serieNome);   // nada mais chega deste leitor: se a juncao nao rodou, nao vai rodar
    }});
  }

  /** Quadros sem par (ex.: captura falhou): fecha e devolve a vaga. Na thread h. */
  private void fecharSobras() {
    for (Image sobra : imagens.values()) { sobra.close(); PRESOS.decrementAndGet(); }
    imagens.clear();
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
      zsl = Math.min(6, (int) Fx.prop("debug.clone.zsl", 2f));   // 2 = padrao; -1 desliga
      // com a fila de gravacao cheia nao sobra Image para o anel: a previa fica sem RAW ate abrir vaga
      if (zsl > 0 && atual == null && PRESOS.get() + zsl + 3 <= BktFila.MAX_IMAGENS) {
        b.addTarget(leitor.getSurface());
        b.set(CaptureRequest.STATISTICS_LENS_SHADING_MAP_MODE, CaptureRequest.STATISTICS_LENS_SHADING_MAP_MODE_ON);
      }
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
          if (zsl >= 0 && Fx.prop("debug.clone.zslmede", 0f) != 0f) medirZsl(agora);
          Long ts = medicao.get(CaptureResult.SENSOR_TIMESTAMP);
          if (zsl > 0 && ts != null) { daPrevia.put(ts, medicao); while (daPrevia.size() > 16) daPrevia.pollFirstEntry(); }
        }
      }, h);
    } catch (Throwable t) {
      log("previa " + t);
    }
  }

  private void medirZsl(long agora) {
    previaVistos++;
    if (medidoEm == 0) { medidoEm = agora; previaVistos = rawVistos = 0; return; }
    long passou = agora - medidoEm;
    if (passou < 2000) return;
    android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
    log("zsl=" + zsl + " previa " + Math.round(previaVistos * 10000f / passou) / 10f + " q/s, raw "
        + Math.round(rawVistos * 10000f / passou) / 10f + " q/s, anel " + anel.size() + ", pss "
        + android.os.Debug.getPss() / 1024 + " MB, termico " + pm.getCurrentThermalStatus());
    medidoEm = agora; previaVistos = rawVistos = 0;
  }

  private void soltarAnel() { while (!anel.isEmpty()) anel.poll().close(); }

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
  private long[][] planejar(boolean disparo) {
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
    luzMedida = (double) base[0] * base[1];
    return BktCalc.plano(base, quadros, passo, tempoEscolhido == 0, isoEscolhido == 0, tMin, tMax, ri.getLower(), ri.getUpper(),
        tetoMovimento(disparo), isoAnalogico(ri.getUpper()));
  }

  private void disparar() {
    if (ocupado || h == null) return;
    String espera = BktFila.motivo(Fx.prop("debug.clone.bktfila", 1f) != 0f, PRESOS.get(),
        PENDENTES.size() + NA_FILA.size(), quadros, junta());
    if (espera != null) { mostrar(espera); return; }
    ocupado = true;
    apertoEm = android.os.SystemClock.elapsedRealtimeNanos();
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
      long[][] plano = planejar(true);
      if (plano == null) { liberar("Sem medição de luz"); return; }
      boolean juntarSerie = junta();   // Noite so existe somada
      // original + copia solta (25 MB cada) por quadro, mais o HDR: se nao couber, a serie sai sem HDR
      // as series ainda na fila tambem vao gravar: reserva o mesmo para cada uma
      long reserva = ((plano.length + Math.max(0, zsl)) * 60L + 100) * (1 + PENDENTES.size() + NA_FILA.size());
      boolean semEspaco = juntarSerie && getCacheDir().getUsableSpace() < reserva << 20;
      if (semEspaco) juntarSerie = false;
      // ZSL: os RAW mais novos da previa entram na serie; so os passos que eles nao cobrem sao disparados
      List<Image> prontas = new ArrayList<Image>();
      List<CaptureResult> dados = new ArrayList<CaptureResult>();
      int[] tirar = new int[plano.length];
      for (int i = 0; i < plano.length; i++) tirar[i] = i;
      double evAnel = 0;
      if (zsl > 0 && juntarSerie && passo != BktCalc.NOITE && tempoEscolhido == 0 && isoEscolhido == 0) {   // bracketing sem HDR fica exato
        int teto = isoAnalogico(chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE).getUpper());
        for (java.util.Iterator<Image> it = anel.descendingIterator(); it.hasNext() && prontas.size() < zsl; ) {
          Image img = it.next();
          CaptureResult r = daPrevia.get(img.getTimestamp());
          if (r == null || r.get(CaptureResult.SENSOR_EXPOSURE_TIME) == null) continue;
          if (!BktCalc.anelVale(r.get(CaptureResult.SENSOR_SENSITIVITY), teto)) continue;   // valeria menos que o EV dito
          if (prontas.isEmpty()) evAnel = Math.log((double) r.get(CaptureResult.SENSOR_EXPOSURE_TIME)
              * r.get(CaptureResult.SENSOR_SENSITIVITY) / luzMedida) / Math.log(2);
          prontas.add(img);
          dados.add(r);
        }
        long somado = 0;
        for (CaptureResult r : dados) somado += r.get(CaptureResult.SENSOR_EXPOSURE_TIME);
        if (Fx.prop("debug.clone.zslluz", 0f) == 0f) somado = Long.MAX_VALUE;   // ruido fica para depois (29/12)
        if (!prontas.isEmpty()) tirar = BktCalc.semAnel(plano, evAnel, somado);
        if (tirar.length == plano.length) { prontas.clear(); dados.clear(); }   // nao poupa disparo: nao entram
        while (!prontas.isEmpty() && PRESOS.get() + prontas.size() + tirar.length > BktFila.MAX_IMAGENS) {
          prontas.remove(prontas.size() - 1);
          dados.remove(dados.size() - 1);
        }
        if (prontas.isEmpty()) { tirar = new int[plano.length]; for (int i = 0; i < plano.length; i++) tirar[i] = i; }
      }
      final int guardados = prontas.size();
      float[] ev = new float[guardados + tirar.length];
      for (int i = 0; i < guardados; i++) ev[i] = Math.round(evAnel * 10) / 10f;
      for (int i = 0; i < tirar.length; i++) ev[guardados + i] = plano[tirar[i]][2] / 10f;
      CaptureResult m = medicao;
      Float foco = m.get(CaptureResult.LENS_FOCUS_DISTANCE);
      List<CaptureRequest> pedidos = new ArrayList<CaptureRequest>();
      StringBuilder desc = new StringBuilder();
      long soma = 0;
      for (int i : tirar) {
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
        b.setTag(Integer.valueOf(guardados + pedidos.size()));
        pedidos.add(b.build());
        soma += plano[i][0];
        desc.append(pedidos.size() > 1 ? " · " : "").append(BktCalc.tempo(plano[i][0])).append(" ISO ").append(plano[i][1]);
      }
      esperados = guardados + pedidos.size();
      completos = falhas = enfileirados = 0;
      capturaTerminada = false;
      passosCaptura = ev;
      prefixo = BktFila.nome(new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()), ultimoNome);
      ultimoNome = prefixo;
      MEDIDO.put(prefixo, luzMedida / 1e9);
      corteCaptura = fatorCorte();
      exifCaptura = BktCalc.exif(chars.get(CameraCharacteristics.SENSOR_ORIENTATION), aparelho,
          chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT);
      fecharSobras();
      resultados.clear();
      log("disparo lente=" + lente + " " + desc + " foco=" + foco);
      mostrar("Capturando 1/" + esperados);
      sessao.stopRepeating();
      for (Image img : prontas) anel.remove(img);
      soltarAnel();
      primeiroDisparo = -1;
      atual = new BktFila.Serie(prefixo, esperados, juntarSerie, semEspaco);
      if (juntarSerie && soJpg) SO_JPG.add(prefixo);
      for (int j = 0; j < guardados; j++) {
        long quando = prontas.get(j).getTimestamp();
        imagens.put(quando, prontas.get(j));
        resultados.put(quando, new Object[] {dados.get(j), j});
        PRESOS.incrementAndGet();
        completos++;
      }
      if (guardados > 0) log("zsl: " + guardados + " quadros da previa em EV " + Math.round(evAnel * 10) / 10f);
      parear(false);
      final int serie = ++series;
      sessao.captureBurst(pedidos, new CameraCaptureSession.CaptureCallback() {
        @Override public void onCaptureStarted(CameraCaptureSession s, CaptureRequest q, long quando, long quadro) {
          if (serie == series && primeiroDisparo < 0) primeiroDisparo = quando;
        }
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
          fecharSerie();
          liberar("A captura não completou (" + completos + "/" + esperados + ")");
          ligarPrevia();
        }
      }}, soma / 1_000_000 * 2 + 15_000);
    } catch (Throwable t) {
      log("capturar " + t);
      fecharSerie();
      liberar("Falha no disparo");
      ligarPrevia();
    }
  }

  private void terminarCaptura() {
    capturaTerminada = true;
    ligarPrevia();
    if (completos == 0) { capturaTerminada = false; fecharSerie(); liberar("Falhou: nenhum quadro"); return; }
    final int serie = series;
    h.postDelayed(new Runnable() { public void run() {   // imagem com timestamp diferente ou que nao chegou
      if (serie != series || !capturaTerminada) return;
      parear(true);
      if (enfileirados < completos) { log("sem imagem: " + (completos - enfileirados)); completos = enfileirados; }
      verificarFim();
    }}, 4000);
    verificarFim();
  }

  /** Todos os quadros ja estao na fila de gravacao: o botao fica livre; salvar e juntar seguem sozinhos. */
  private void verificarFim() {
    if (!capturaTerminada || enfileirados < completos) return;
    capturaTerminada = false;
    log("captura livre " + enfileirados + "/" + esperados);
    boolean juntando = atual != null && atual.juntar;
    fecharSerie();
    liberar(juntando ? "Salvando e juntando HDR… pode disparar" : "Salvando…");
  }

  /** Depois das gravacoes desta serie (mesma fila): manda juntar ou avisa o resultado. */
  private void fecharSerie() {
    final BktFila.Serie s = atual;
    atual = null;
    fecharSobras();
    if (zsl > 0) ligarPrevia();   // o RAW volta a encher o anel
    if (s == null) return;
    grava.post(new Runnable() { public void run() {
      log("fim: salvos " + s.salvos + "/" + s.total);
      if (s.funde()) {
        NA_FILA.add(s.nome);          // antes de sair de PENDENTES: a contagem nunca cai no meio
        PENDENTES.remove(s.nome);
        filaDeFusao().post(new Runnable() { public void run() { juntarHdr(s.nome, s.total); } });
      } else {
        if (s.juntar) { desistirHdr(s.nome); DNGS.remove(s.nome); SO_JPG.remove(s.nome); }   // nao vai haver fusao
        if (s.salvos != s.total || s.juntar) avisarFalha(s.aviso());
        avisoDeFundo(s.aviso());
      }
    }});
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
    final BktFila.Serie s = atual;
    final String nome = prefixo + "_BKT" + (i + 1) + "_" + BktCalc.ev(passosCaptura[i]).replace(',', '.') + "EV.dng";
    final int exif = exifCaptura;
    final double fator = corteCaptura;
    final java.io.File copia = s != null && s.juntar ? new java.io.File(pastaHdr(s.nome), "q" + i + ".dng") : null;
    if (copia != null) PENDENTES.add(s.nome);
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
        byte[] solto = null;
        try {
          solto = escreverDng(c, r, exif, img, os, copia != null, fator);
        } finally {
          os.close();
        }
        ContentValues p = new ContentValues();
        p.put(MediaStore.Images.Media.IS_PENDING, 0);
        getContentResolver().update(u, p, null, null);
        ok = true;
        log("salvo " + nome);
        if (copia != null) {
          DNGS.putIfAbsent(s.nome, new java.util.concurrent.ConcurrentLinkedQueue<Uri>());
          DNGS.get(s.nome).add(u);
        }
        if (copia != null) guardar(r, solto, copia, fator);   // so depois do original salvo
      } catch (Throwable t) {
        log("gravar " + nome + " " + t);
        if (u != null) try { getContentResolver().delete(u, null, null); } catch (Throwable ignored) {}
      } finally {
        img.close();
        PRESOS.decrementAndGet();
        if (zsl > 0 && PRESOS.get() + zsl + 3 == BktFila.MAX_IMAGENS && h != null)   // abriu vaga: o RAW volta a previa
          h.post(new Runnable() { public void run() { if (atual == null && !ocupado) ligarPrevia(); } });
      }
      if (s != null) s.quadro(ok, copia != null && copia.isFile());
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
  private static byte[] escreverDng(CameraCharacteristics c, CaptureResult r, int exif, Image img, OutputStream os,
      boolean querSolto, double fator) throws IOException {
    byte[] solto = null;
    byte[] pronto = null;
    try {
      long mosaico = 2L * img.getWidth() * img.getHeight();
      if (Fx.prop("debug.clone.dngpos", 1f) != 0f && mosaico <= 64 << 20) {
        ByteArrayOutputStream memoria = new ByteArrayOutputStream((int) mosaico + (1 << 18));
        dngCreator(c, r, exif, img, memoria);
        pronto = memoria.toByteArray();
        memoria = null;
        if (querSolto) solto = pronto;
        byte[] novo = acabar(r, pronto, Fx.prop("debug.clone.dngcomp", 1f) != 0f, fator);
        if (novo != null) {
          log("dngpos " + pronto.length + " -> " + novo.length);
          pronto = novo;
        }
      }
    } catch (Throwable t) {
      log("dngpos: " + t);
    }
    if (pronto != null) { os.write(pronto); return solto; }
    img.getPlanes()[0].getBuffer().rewind();
    dngCreator(c, r, exif, img, os);
    return null;
  }

  /** Copia sem compressao para a fusao (o FusaoDng so le mosaico solto). Se falhar, a serie fica sem HDR. */
  private static void guardar(CaptureResult r, byte[] dng, java.io.File destino, double fator) {
    if (dng == null) return;
    try {
      byte[] solto = acabar(r, dng, false, fator);
      destino.getParentFile().mkdirs();
      java.io.FileOutputStream f = new java.io.FileOutputStream(destino);
      try { f.write(solto != null ? solto : dng); } finally { f.close(); }
    } catch (Throwable t) {
      log("hdr: copia " + t);
      destino.delete();
    }
  }

  private java.io.File pastaHdr(String serieNome) {
    return new java.io.File(new java.io.File(getCacheDir(), "hdr"), serieNome);
  }

  private static void apagar(java.io.File f) {
    java.io.File[] dentro = f.listFiles();
    if (dentro != null) for (java.io.File x : dentro) apagar(x);
    f.delete();
  }

  private void desistirHdr(String serieNome) {
    if (BktFila.desiste(serieNome, PENDENTES, DNGS, SO_JPG)) apagar(pastaHdr(serieNome));
  }

  /** Na thread de fusao: junta as copias num DNG de 16 bits em ponto flutuante e revela o JPG. */
  private void juntarHdr(String serieNome, int n) {
    java.util.Queue<Uri> dngs = DNGS.remove(serieNome);
    java.io.File pasta = pastaHdr(serieNome);
    Uri u = null;
    String feito = n + " DNG";
    String aviso = feito + " salvos; o HDR falhou";
    try {
      avisoDeFundo("Juntando HDR… mantenha o app aberto");
      java.io.File[] q = new java.io.File[n];
      for (int i = 0; i < n; i++) q[i] = new java.io.File(pasta, "q" + i + ".dng");
      long ini = android.os.SystemClock.elapsedRealtime();
      StringBuilder relato = new StringBuilder();
      boolean previa = Fx.prop("debug.clone.hdrprevia", 1f) != 0f;
      br.clone.FusaoCalc.fantasma = Fx.prop("debug.clone.hdrfantasma", 1f) != 0f;
      br.clone.FusaoCalc.teto = Fx.prop("debug.clone.hdrteto", 128f);
      br.clone.FusaoCalc.area = Fx.prop("debug.clone.hdrarea", 0.001f);
      br.clone.FusaoPrevia.porIluminante = Fx.prop("debug.clone.hdrcor", 1f) != 0f;
      br.clone.FusaoJpg.contorno = Fx.prop("debug.clone.hdrhalo", 1f) != 0f;
      br.clone.FusaoJpg.equilibra = Fx.prop("debug.clone.hdrfranja", 1f) != 0f;
      br.clone.FusaoDng.mapa = Fx.prop("debug.clone.hdrmapa", 0f) != 0f;   // tom local dentro do DNG
      br.clone.FusaoDng.ruidoNoXmp = Fx.prop("debug.clone.hdrnr", 1f) != 0f;   // NR reversivel no XMP
      br.clone.FusaoPrevia.lampada = Fx.prop("debug.clone.hdrlampada", 0f) != 0f;
      br.clone.FusaoPrevia.sombra = Fx.prop("debug.clone.hdrsombra", 0.5f);   // contraste forte; antigo: 1.5 e 0
      br.clone.FusaoPrevia.preto = Fx.prop("debug.clone.hdrpreto", 0.35f);
      br.clone.FusaoJpg.suave = Fx.prop("debug.clone.hdrsuave", 1f) != 0f;   // ruido do _HDR.jpg (aviso 124)
      br.clone.FusaoCalc.threads = (int) Fx.prop("debug.clone.hdrthreads", 4f); // 1 = em serie, como antes
      br.clone.FusaoPrevia.realce = Fx.prop("debug.clone.hdrrealce", 1f);
      Double medido = MEDIDO.remove(serieNome);   // brilho da medicao quando a referencia e mais escura que ela
      br.clone.FusaoDng.medido = medido != null && Fx.prop("debug.clone.hdrbrilho", 1f) != 0f ? medido : 0;
      br.clone.FusaoJpg[] cheio = Fx.prop("debug.clone.hdrjpg", 1f) != 0f ? new br.clone.FusaoJpg[1] : null;
      byte[] junto = br.clone.FusaoDng.funde(q, true, relato, Fx.prop("debug.clone.hdralinha", 1f) != 0f,
          previa ? new br.clone.FusaoDng.Jpeg() {
            @Override public byte[] jpeg(int[] argb, int w, int alt) throws IOException {
              android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(argb, w, alt, android.graphics.Bitmap.Config.ARGB_8888);
              ByteArrayOutputStream s = new ByteArrayOutputStream(1 << 20);
              if (!b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, s)) throw new IOException("jpeg");
              b.recycle();
              return s.toByteArray();
            }
          } : null, Fx.prop("debug.clone.hdrxmp", 1f) != 0f, cheio);
      boolean so = SO_JPG.remove(serieNome) && cheio != null && cheio[0] != null;
      if (so) {   // so apaga os DNG depois do JPG salvo; se o JPG falhar, segue o caminho normal
        avisoDeFundo("Revelando o JPG do HDR… mantenha o app aberto");
        if (gravarJpg(cheio[0], serieNome, junto)) {
          if (dngs != null) for (Uri d : dngs) try { getContentResolver().delete(d, null, null); } catch (Throwable e) { log("sojpg: " + e); }
          log("hdr: " + serieNome + " so JPG, " + (dngs == null ? 0 : dngs.size()) + " DNG apagados");
          avisoDeFundo("HDR salvo em DCIM/Camera (só JPG)");
          return;
        }
        avisarFalha("O JPG falhou; guardando os DNG");
      }
      ContentValues v = new ContentValues();
      v.put(MediaStore.Images.Media.DISPLAY_NAME, serieNome + "_HDR.dng");
      v.put(MediaStore.Images.Media.MIME_TYPE, "image/x-adobe-dng");
      v.put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/Camera");
      v.put(MediaStore.Images.Media.IS_PENDING, 1);
      u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
      OutputStream os = getContentResolver().openOutputStream(u);
      try { os.write(junto); } finally { os.close(); }
      ContentValues p = new ContentValues();
      p.put(MediaStore.Images.Media.IS_PENDING, 0);
      getContentResolver().update(u, p, null, null);
      log("hdr: " + serieNome + " " + junto.length + " bytes em " + (android.os.SystemClock.elapsedRealtime() - ini)
          + " ms; " + relato);
      aviso = feito + " + HDR salvos em DCIM/Camera";
      if (cheio != null && cheio[0] != null) {
        avisoDeFundo("Revelando o JPG do HDR… mantenha o app aberto");
        boolean jpg = gravarJpg(cheio[0], serieNome, junto);
        aviso = feito + (jpg ? " + HDR (DNG e JPG) salvos em DCIM/Camera" : " + HDR salvos; o JPG falhou");
        if (!jpg) avisarFalha(aviso);
      }
    } catch (Throwable t) {
      log("hdr: " + t);
      avisarFalha(aviso);
      if (u != null) try { getContentResolver().delete(u, null, null); } catch (Throwable ignored) {}
    } finally {
      apagar(pasta);
      NA_FILA.remove(serieNome);
    }
    avisoDeFundo(aviso);
  }

  /** A linha de estado some se outra captura estiver em curso; o aviso de falha vai tambem por Toast. */
  private void avisarFalha(final String s) {
    final Context app = getApplicationContext();
    new Handler(android.os.Looper.getMainLooper()).post(new Runnable() { public void run() {
      android.widget.Toast.makeText(app, s, android.widget.Toast.LENGTH_LONG).show();
    }});
  }

  /** Andamento da fila na tela que estiver aberta; nunca por cima da captura em curso. */
  private void avisoDeFundo(String s) {
    Bkt t = naTela != null ? naTela : this;
    int fila = NA_FILA.size();
    if (!t.ocupado) t.mostrar(fila > 1 ? s + " · " + fila + " na fila" : s);
  }
  /** JPG em tamanho cheio do HDR, ja com sombras e realces tratados, ao lado do _HDR.dng. */
  private boolean gravarJpg(br.clone.FusaoJpg j, String serieNome, byte[] dng) {
    Uri u = null;
    android.graphics.Bitmap b = null;
    try {
      long ini = android.os.SystemClock.elapsedRealtime();
      int l = j.largura(), a = j.altura();
      b = android.graphics.Bitmap.createBitmap(l, a, android.graphics.Bitmap.Config.ARGB_8888);
      int[] faixa = new int[l * 64];
      int nucleos = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
      for (int y = 0; y < a; y += 64) {
        int n = Math.min(64, a - y);
        j.faixa(y, n, faixa, nucleos);
        b.setPixels(faixa, 0, l, 0, y, l, n);
      }
      ContentValues v = new ContentValues();
      v.put(MediaStore.Images.Media.DISPLAY_NAME, serieNome + "_HDR.jpg");
      v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
      v.put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/Camera");
      v.put(MediaStore.Images.Media.IS_PENDING, 1);
      u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
      OutputStream os = getContentResolver().openOutputStream(u);
      try {
        if (!b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, os)) throw new IOException("jpeg");
      } finally { os.close(); }
      android.os.ParcelFileDescriptor arq = getContentResolver().openFileDescriptor(u, "rw");
      try {
        android.media.ExifInterface para = new android.media.ExifInterface(arq.getFileDescriptor());
        for (java.util.Map.Entry<String, String> e : br.clone.FusaoDng.exif(dng).entrySet()) para.setAttribute(e.getKey(), e.getValue());
        para.saveAttributes();
      } finally { arq.close(); }
      ContentValues p = new ContentValues();
      p.put(MediaStore.Images.Media.IS_PENDING, 0);
      getContentResolver().update(u, p, null, null);
      log("hdr: jpg " + l + "x" + a + " em " + (android.os.SystemClock.elapsedRealtime() - ini) + " ms");
      return true;
    } catch (Throwable t) {
      log("hdr: jpg " + t);
      if (u != null) try { getContentResolver().delete(u, null, null); } catch (Throwable ignored) {}
      return false;
    } finally {
      if (b != null) b.recycle();
    }
  }

  private static byte[] acabar(CaptureResult r, byte[] dng, boolean comprimir, double fator) {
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
      f35 = DngFocalCalc.em35(focal, 0);   // o quadro inteiro da lente; o recorte entra abaixo
    byte[] cortado = fator > 1 ? DngPos.recorta(dng, fator) : null;
    if (cortado != null) f35 = (int) Math.round(f35 * fator);
    byte[] pronto = DngPos.processa(cortado != null ? cortado : dng, autor, direitos, f35, comprimir);
    return pronto != null ? pronto : cortado;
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

  @Override public void finish() {
    super.finish();
    overridePendingTransition(0, 0);
  }

  private void montarTela() {
    LinearLayout coluna = new LinearLayout(this);
    coluna.setOrientation(LinearLayout.VERTICAL);
    coluna.setBackgroundColor(0xFF000000);

    FrameLayout topo = new FrameLayout(this);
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
    moldura = new View(this) {   // escurece o que fica fora do recorte
      private final android.graphics.Paint tinta = new android.graphics.Paint();
      protected void onDraw(android.graphics.Canvas c) {
        float f = (float) fatorCorte();
        if (f <= 1f) return;
        float w = getWidth(), a = getHeight(), x = w * (1 - 1 / f) / 2, y = a * (1 - 1 / f) / 2;
        tinta.setStyle(android.graphics.Paint.Style.FILL); tinta.setColor(0x99000000);
        c.drawRect(0, 0, w, y, tinta); c.drawRect(0, a - y, w, a, tinta);
        c.drawRect(0, y, x, a - y, tinta); c.drawRect(w - x, y, w, a - y, tinta);
        tinta.setStyle(android.graphics.Paint.Style.STROKE); tinta.setStrokeWidth(dp(1)); tinta.setColor(0xCCFFFFFF);
        c.drawRect(x, y, w - x, a - y, tinta);
      }
    };
    quadro.addView(moldura, new FrameLayout.LayoutParams(1, 1, Gravity.CENTER));
    quadro.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {   // o maior 3:4 que couber
      public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
        final int pw = Math.min(r - l, (b - t) * 3 / 4), ph = pw * 4 / 3;
        final FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) textura.getLayoutParams();
        if (p.width != pw || p.height != ph) v.post(new Runnable() { public void run() {
          p.width = pw; p.height = ph; textura.setLayoutParams(p); if (moldura != null) moldura.setLayoutParams(new FrameLayout.LayoutParams(pw, ph, Gravity.CENTER));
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
      mostrarCorte();
      if (h != null) h.post(new Runnable() { public void run() { medicao = null; fechar(); abrir(); } });
      return true;
    }});
    if (Fx.prop("debug.clone.bktcorte", 1f) != 0f) {
      for (int i = 0; i < LENTES.length; i++) {
        final String l = LENTES[i];
        final int[] f = BktCalc.focais(l);
        if (f.length < 2) continue;
        final int li = i;
        String[] nomes = new String[f.length];
        int marcado = 0;
        for (int k = 0; k < f.length; k++) { nomes[k] = f[k] + " mm"; if (f[k] == BktCalc.focal(l, cortes[i])) marcado = k; }
        fila(coluna, "Recorte", nomes, marcado, new Escolha() { public boolean escolheu(int k) {
          if (ocupado) return false;
          cortes[li] = f[k]; salvar(); mostrarCorte(); return true;
        }});
        linhasCorte[i] = coluna.getChildAt(coluna.getChildCount() - 1);
      }
      mostrarCorte();
    }
    fila(coluna, "Quadros", new String[] {"3", "5", "7"}, indice(QUADROS, quadros), new Escolha() { public boolean escolheu(int i) {
      if (ocupado) return false;
      quadros = QUADROS[i]; salvar(); atualizarInfo(); return true;
    }});
    fila(coluna, "Passo EV", new String[] {"Auto", "0,5", "1", "1,5", "2", "3", "Noite (soma)"}, indice(PASSOS, passo), new Escolha() { public boolean escolheu(int i) {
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

    if (soltoLiberado()) fila(coluna, "Juntar HDR", new String[] {"Não", "Sim"}, juntar ? 1 : 0, new Escolha() { public boolean escolheu(int i) {
      if (ocupado) return false;
      juntar = i == 1; salvar(); return true;
    }});

    fila(coluna, "Salvar HDR", new String[] {"DNG + JPG", "Só JPG"}, soJpg ? 1 : 0, new Escolha() { public boolean escolheu(int i) {
      if (ocupado) return false;
      soJpg = i == 1; salvar(); return true;
    }});

    FrameLayout base = new FrameLayout(this);
    disparo = new View(this);
    disparo.setContentDescription("Disparar bracketing");
    disparo.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { disparar(); } });
    base.addView(disparo, new FrameLayout.LayoutParams(dp(68), dp(68), Gravity.CENTER));
    TextView voltar = texto("‹  AEB", 16f, AMARELO);   // como o "< MACRO" dos modos de MAIS
    voltar.setContentDescription("Sair do AEB");
    voltar.setGravity(Gravity.CENTER);
    voltar.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
    base.addView(voltar, new FrameLayout.LayoutParams(dp(96), dp(56), Gravity.START | Gravity.CENTER_VERTICAL));
    pintarDisparo();
    coluna.addView(base, new LinearLayout.LayoutParams(-1, dp(84)));
    setContentView(coluna);
  }

  private final View[] linhasCorte = new View[5];
  private void mostrarCorte() {   // so a linha da lente em uso
    for (int i = 0; i < linhasCorte.length; i++) if (linhasCorte[i] != null) linhasCorte[i].setVisibility(i == iLente() ? View.VISIBLE : View.GONE);
    if (moldura != null) moldura.invalidate();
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

  private final Runnable limpar = new Runnable() { public void run() { if (!ocupado && NA_FILA.isEmpty()) estado.setText(""); } };

  private void mostrar(final String s) {
    runOnUiThread(new Runnable() { public void run() {
      estado.removeCallbacks(limpar);
      estado.setText(s);
      if (!ocupado && NA_FILA.isEmpty()) estado.postDelayed(limpar, 6000);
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
      final long[][] p = planejar(false);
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
    juntar = p.getBoolean("juntar", false);
    soJpg = p.getBoolean("sojpg", false);
    for (int i = 0; i < LENTES.length; i++) cortes[i] = p.getInt("corte_" + LENTES[i], 0);
  }

  private void salvar() {
    prefs().edit().putString("lente", lente).putInt("quadros", quadros).putFloat("passo2", passo)
        .putInt("corte_" + lente, cortes[iLente()])
        .putLong("tempo", tempoEscolhido).putInt("iso", isoEscolhido).putInt("atraso", atraso).putBoolean("juntar", juntar).putBoolean("sojpg", soJpg).apply();
  }

  private static int indice(String[] v, String x) { for (int i = 0; i < v.length; i++) if (v[i].equals(x)) return i; return 0; }
  private static int indice(int[] v, int x) { for (int i = 0; i < v.length; i++) if (v[i] == x) return i; return 0; }
  private static int indice(long[] v, long x) { for (int i = 0; i < v.length; i++) if (v[i] == x) return i; return 0; }
  private static int indice(float[] v, float x) { for (int i = 0; i < v.length; i++) if (v[i] == x) return i; return 0; }
}
