package br.clone;

import android.app.Activity;
import android.app.Application;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioRecordingConfiguration;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognitionSupport;
import android.speech.RecognitionSupportCallback;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Log;
import android.view.KeyEvent;
import android.widget.Toast;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Disparo por voz (substitui o SemSpeechRecognizer da Samsung, que exige captura de audio privilegiada).
 * Reescrito em 19/12 a partir do smali antigo. Servico escolhido por "debug.clone.vozsvc":
 * tts = Google (toca bipe a cada inicio/fim de escuta), asi = Android System Intelligence, dev = reconhecedor do aparelho.
 * Desde 25/12 quem ouve o microfone e o app (VozCalc): o reconhecedor so recebe trechos curtos com som, em vez de ficar
 * ligado o tempo todo (~48% de um nucleo). "debug.clone.vozvad" 0 volta ao modo antigo.
 */
public final class Voice implements RecognitionListener, Application.ActivityLifecycleCallbacks {
  private static final String T = "CloneFix";
  private static final String SVC_PADRAO = "tts";
  /** Frases do usuario, escritas na tela "Icones e modos" (Ocultos). */
  static final String PREFS = "clone_voz", FRASES_FOTO = "frases_foto", FRASES_VIDEO = "frases_video";
  private static Voice current;
  private static final List<Integer> VIDEO_MODES = Arrays.asList(3, 13, 16, 35);
  private static final ComponentName GOOGLE = new ComponentName("com.google.android.tts",
      "com.google.android.apps.speech.tts.googletts.service.GoogleTTSRecognitionService");
  private static final ComponentName ASI = new ComponentName("com.google.android.as",
      "com.google.android.apps.miphone.aiai.app.AiAiSpeechRecognitionService");

  private final Activity activity;
  private final Handler main = new Handler(Looper.getMainLooper());
  private SpeechRecognizer rec;
  private String recSvc;
  private boolean listening, resumed, warned, muted, musicPaused;
  private int failures;
  private long firedAt, notBefore, startedAt;
  private Ouvido ouvido;
  private boolean semOuvido;
  private ParcelFileDescriptor lado;
  private short[] espera;
  private long esperaEm;

  private final Runnable tick = new Runnable() {
    @Override public void run() {
      if (!resumed) return;
      try {
        boolean mp = musicPlaying();
        if (mp != musicPaused) {
          musicPaused = mp;
          Log.i(T, mp ? "voz: musica tocando -> escuta pausada (nao toma foco de audio)" : "voz: musica parou -> retomando escuta");
        }
        boolean on = enabled() && !recording() && !mp;
        boolean pode = on && SystemClock.uptimeMillis() >= notBefore, vad = vad();
        if (pode && vad) {
          if (ouvido == null) { stop(); ouvido = new Ouvido(); ouvido.start(); }
          if (listening && SystemClock.uptimeMillis() - startedAt > 6000L) { Log.w(T, "voz: reconhecedor nao respondeu"); release(); fim(); }
        } else if (ouvido != null) calaOuvido();
        if (pode && !vad && !listening) listen();
        else if (!on && listening) { stop(); unmuteLater(); }
        else if (!on && muted) unmuteLater();
      } catch (Throwable t) { Log.w(T, "voz", t); }
      main.postDelayed(this, 700L);
    }
  };

  // O reconhecedor do Google toca bipes (abrir/sucesso/falha) no som de NOTIFICACAO a cada sessao (~8 s).
  // Enquanto a escuta estiver ativa, o som de notificacao fica mudo; volta ao sair da camera, ao gravar ou ao desligar a voz.
  // "debug.clone.vozmudo" 0 desliga isso. Se o app morrer mudo, a proxima abertura restaura (preferencia "mudo").
  private final Runnable unmute = new Runnable() {
    @Override public void run() { if (!listening) mute(false); }
  };

  private void unmuteLater() {
    main.removeCallbacks(unmute);
    main.postDelayed(unmute, 900L);
  }

  private void mute(boolean on) {
    if (on && !"1".equals(sp("debug.clone.vozmudo", "1"))) on = false;
    if (on) main.removeCallbacks(unmute);
    if (on == muted) return;
    try {
      AudioManager am = activity.getSystemService(AudioManager.class);
      if (on && am.isStreamMute(AudioManager.STREAM_NOTIFICATION)) return; // ja estava mudo pelo usuario: nao mexe
      am.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, on ? AudioManager.ADJUST_MUTE : AudioManager.ADJUST_UNMUTE, 0);
      muted = on;
      activity.getSharedPreferences("clone_voz", 0).edit().putBoolean("mudo", on).commit();
      Log.i(T, "voz: som de notificacao " + (on ? "mudo enquanto ouve (bipes do Google)" : "restaurado"));
    } catch (Throwable t) { Log.w(T, "voz: mudo " + t); }
  }

  private Voice(Activity a) { activity = a; }

  public static void attach(Activity a) {
    try {
      Voice v = new Voice(a);
      a.registerActivityLifecycleCallbacks(v);
      current = v;
      if (a.getSharedPreferences("clone_voz", 0).getBoolean("mudo", false)) {
        AudioManager am = a.getSystemService(AudioManager.class);
        am.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, AudioManager.ADJUST_UNMUTE, 0);
        a.getSharedPreferences("clone_voz", 0).edit().putBoolean("mudo", false).commit();
        Log.i(T, "voz: som de notificacao restaurado (ficou mudo na sessao anterior)");
      }
    } catch (Throwable t) { Log.w(T, "voz", t); }
  }

  static String sp(String k, String d) {
    try {
      Object v = Class.forName("android.os.SystemProperties").getMethod("get", String.class, String.class).invoke(null, k, d);
      return v == null || ((String) v).isEmpty() ? d : (String) v;
    } catch (Throwable t) { return d; }
  }

  private SpeechRecognizer make(String svc) {
    if ("dev".equals(svc)) return SpeechRecognizer.createOnDeviceSpeechRecognizer(activity);
    if ("asi".equals(svc)) return SpeechRecognizer.createSpeechRecognizer(activity, ASI);
    return SpeechRecognizer.createSpeechRecognizer(activity, GOOGLE);
  }

  private static void languages(Activity a, final String nome, final SpeechRecognizer r) {
    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
    r.checkRecognitionSupport(i, a.getMainExecutor(), new RecognitionSupportCallback() {
      @Override public void onSupportResult(RecognitionSupport s) {
        Log.i(T, "voz: " + nome + " instalados=" + s.getInstalledOnDeviceLanguages() + " pendentes=" + s.getPendingOnDeviceLanguages()
            + " pt disponivel=" + s.getSupportedOnDeviceLanguages().contains("pt-BR") + " online pt=" + s.getOnlineLanguages().contains("pt-BR"));
        r.destroy();
      }
      @Override public void onError(int e) {
        Log.w(T, "voz: " + nome + " nao informa idiomas, erro " + e);
        r.destroy();
      }
    });
  }

  static void probe() {
    Voice v = current;
    if (v == null) return;
    for (String s : new String[] { "tts", "asi", "dev" }) {
      try { languages(v.activity, s, v.make(s)); } catch (Throwable t) { Log.w(T, "voz: " + s + " indisponivel " + t); }
    }
  }

  static void test(String s) {
    Voice v = current;
    if (v == null) return;
    if (s != null && s.startsWith("wav:")) v.arquivo(s.substring(4)); else v.heard(s);
  }

  /** Teste por cabo: passa um wav de 16 kHz mono pelo mesmo caminho do microfone. */
  private void arquivo(String nome) {
    try (FileInputStream f = new FileInputStream(nome)) {
      byte[] b = f.readAllBytes();
      short[] s = new short[(b.length - 44) / 2];
      for (int i = 0; i < s.length; i++) s[i] = (short) ((b[44 + 2 * i] & 255) | b[45 + 2 * i] << 8);
      VozCalc c = new VozCalc();
      short[] q = new short[VozCalc.TAXA], t = null;
      c.poe(q, q.length);
      short[] x = c.poe(s, s.length);
      if (x != null) t = x;
      x = c.poe(q, q.length);
      if (x != null) t = x;
      Log.i(T, "voz: arquivo " + nome + " trecho=" + (t == null ? 0 : t.length * 1000 / VozCalc.TAXA) + " ms");
      if (t != null) trecho(t);
    } catch (Throwable t) { Log.w(T, "voz: arquivo " + t); }
  }

  private boolean enabled() {
    return "1".equals(String.valueOf(Caps.pref("VOICE_CONTROL", "0")));
  }

  private boolean recording() {
    AudioManager am = (AudioManager) activity.getSystemService(AudioManager.class);
    int n = VisorAudio.ouvindo() ? -1 : 0;                    // o monitor de audio do visor usa a mesma fonte e nao e gravacao
    for (AudioRecordingConfiguration c : am.getActiveRecordingConfigurations()) if (c.getClientAudioSource() == 5) n++;
    return n > 0;
  }

  /** Evita que o reconhecedor (com.google.android.tts) peca AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE e pause a musica.
   *  Chave debug.clone.vozmusica=0 desliga a protecao. */
  private boolean musicPlaying() {
    if (!"1".equals(sp("debug.clone.vozmusica", "1"))) return false;
    try {
      AudioManager am = activity.getSystemService(AudioManager.class);
      return am != null && am.isMusicActive();
    } catch (Throwable t) { return false; }
  }

  private void listen() { listen(null); }

  /** trecho null: o reconhecedor ouve o microfone (modo antigo); senao, reconhece so o trecho dado. */
  private void listen(short[] trecho) {
    String svc = sp("debug.clone.vozsvc", SVC_PADRAO);
    if (rec == null || !svc.equals(recSvc)) {
      release();
      try { rec = make(svc); } catch (Throwable t) { Log.w(T, "voz: " + svc + " indisponivel, usando tts " + t); svc = "tts"; rec = make(svc); }
      recSvc = svc;
      rec.setRecognitionListener(this);
      Log.i(T, "voz: reconhecedor " + svc);
    }
    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
    i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
    i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
    i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
    if (trecho != null && !anexa(i, trecho)) return;
    mute(true);
    rec.startListening(i);
    listening = true;
    startedAt = SystemClock.uptimeMillis();
  }

  private boolean anexa(Intent i, short[] trecho) {
    fechaLado();
    try {
      ParcelFileDescriptor[] p = ParcelFileDescriptor.createPipe();
      lado = p[0];
      i.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, p[0]);
      i.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1);
      i.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT);
      i.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, VozCalc.TAXA);
      final byte[] b = VozCalc.bytes(trecho, 600);
      new Thread(() -> {
        try (OutputStream o = new ParcelFileDescriptor.AutoCloseOutputStream(p[1])) { o.write(b); } catch (Throwable t) { /* leitor fechou antes */ }
      }, "voz-envia").start();
      return true;
    } catch (Throwable t) { Log.w(T, "voz: envio " + t); return false; }
  }

  /** So depois da resposta: antes disso o pedido ainda pode estar indo para o servico. */
  private void fechaLado() {
    try { if (lado != null) lado.close(); } catch (Throwable t) { }
    lado = null;
  }

  private boolean vad() {
    return !semOuvido && "1".equals(sp("debug.clone.vozvad", "1"));
  }

  private void trecho(short[] s) {
    if (!resumed || ouvido == null || SystemClock.uptimeMillis() < notBefore) return;
    int v = VozCalc.vozeados(s);
    if (Log.isLoggable("clvoz", Log.DEBUG)) Log.d(T, "voz: tom de voz em " + v + " quadros de " + s.length / VozCalc.QUADRO);
    if (v < VozCalc.MIN_VOZ && !"0".equals(sp("debug.clone.vozton", "1"))) return;
    if (listening) { espera = s; esperaEm = SystemClock.uptimeMillis(); return; }
    Log.d(T, "voz: som de " + s.length * 1000 / VozCalc.TAXA + " ms -> reconhecedor");
    listen(s);
  }

  /** Terminou um reconhecimento: solta o som de notificacao e atende o trecho que chegou no meio. */
  private void fim() {
    fechaLado();
    if (ouvido == null) return;
    short[] s = espera;
    espera = null;
    if (s != null && SystemClock.uptimeMillis() - esperaEm < 2000L) trecho(s);
    else unmuteLater();
  }

  private void calaOuvido() {
    espera = null;
    if (ouvido != null) { ouvido.vivo = false; ouvido = null; }
  }

  private static int fonte() {
    try { return Integer.parseInt(sp("debug.clone.vozfonte", "")); } catch (Throwable t) { return MediaRecorder.AudioSource.VOICE_RECOGNITION; }
  }

  /** Ouve o microfone gastando pouco e entrega os trechos curtos com som. */
  private final class Ouvido extends Thread {
    volatile boolean vivo = true;
    Ouvido() { super("voz-ouve"); }

    @Override public void run() {
      AudioRecord r = null;
      try {
        r = new AudioRecord.Builder().setAudioSource(fonte())
            .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(VozCalc.TAXA).setChannelMask(AudioFormat.CHANNEL_IN_MONO).build())
            .setBufferSizeInBytes(VozCalc.TAXA * 2).build();
        r.startRecording();
        if (r.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) throw new IllegalStateException("microfone nao abriu");
        Log.i(T, "voz: ouvindo pelo app");
        VozCalc c = new VozCalc();
        short[] b = new short[VozCalc.TAXA / 5];
        for (int k = 1; vivo; k++) {
          if (k % 15 == 0 && Log.isLoggable("clvoz", Log.DEBUG)) Log.d(T, "voz: ruido " + Math.round(c.fundo()) + " dB, pico " + Math.round(c.pico()) + " dB");
          int n = r.read(b, 0, b.length);
          if (n < 0) throw new IllegalStateException("leitura " + n);
          final short[] s = c.poe(b, n);
          if (s != null && vivo) main.post(() -> trecho(s));
        }
        Log.i(T, "voz: parou de ouvir, ruido " + Math.round(c.fundo()) + " dB, conversas ignoradas " + c.descartados);
      } catch (Throwable t) {
        Log.w(T, "voz: microfone do app falhou, volta ao modo antigo: " + t);
        main.post(() -> { if (vivo) { semOuvido = true; calaOuvido(); } });
      } finally {
        if (r != null) r.release();
      }
    }
  }

  private void stop() {
    listening = false;
    if (rec != null) rec.cancel();
  }

  private void release() {
    listening = false;
    fechaLado();
    if (rec != null) { rec.destroy(); rec = null; }
  }

  private void give(String why) {
    Log.w(T, "voz: " + why);
    notBefore = Long.MAX_VALUE;
    unmuteLater();
    if (warned) return;
    warned = true;
    Toast.makeText(activity, "Disparo por voz indisponível: " + why + ".", Toast.LENGTH_LONG).show();
  }

  private void heard(String s) {
    if (s == null || !enabled()) return;
    String n = VozFrases.limpa(s);
    if (Log.isLoggable("clvoz", Log.DEBUG)) Log.d(T, "voz: ouviu \"" + n + "\"");
    SharedPreferences p = activity.getSharedPreferences(PREFS, 0);
    int acao = VozFrases.acao(n, VozFrases.lista(p.getString(FRASES_FOTO, "")), VozFrases.lista(p.getString(FRASES_VIDEO, "")));
    if (acao == 0) return;
    long now = SystemClock.uptimeMillis();
    if (now - firedAt < 2500) return;
    boolean video = VIDEO_MODES.contains(Caps.lastMode);
    int key = 0;
    if (video) { if ((acao & VozFrases.VIDEO) != 0) key = KeyEvent.KEYCODE_MEDIA_RECORD; }
    else if (acao == VozFrases.FOTO) key = KeyEvent.KEYCODE_CAMERA;
    if (key == 0) return;
    firedAt = now;
    Log.i(T, "voz: \"" + n + "\" -> " + (video ? "gravar" : "foto"));
    stop();
    fechaLado();
    calaOuvido();
    notBefore = now + 2000;
    press(key);
  }

  private void press(final int key) {
    final long t0 = SystemClock.uptimeMillis();
    activity.dispatchKeyEvent(new KeyEvent(t0, t0, KeyEvent.ACTION_DOWN, key, 0));
    main.postDelayed(() -> activity.dispatchKeyEvent(new KeyEvent(t0, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, key, 0)), 60L);
  }

  private void all(Bundle b) {
    ArrayList<String> r = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    if (r == null) return;
    for (String s : r) heard(s);
  }

  @Override public void onReadyForSpeech(Bundle b) {
    failures = 0;
    Log.d(T, "voz: ouvindo (" + recSvc + ")");
  }
  @Override public void onResults(Bundle b) {
    if (!listening) return;
    listening = false;
    if (ouvido != null) Log.d(T, "voz: resposta em " + (SystemClock.uptimeMillis() - startedAt) + " ms");
    all(b);
    fim();
  }
  @Override public void onPartialResults(Bundle b) { all(b); }

  @Override public void onError(int e) {
    if (!listening) return;
    listening = false;
    long dur = SystemClock.uptimeMillis() - startedAt;
    if (e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || e == SpeechRecognizer.ERROR_NO_MATCH) {
      if (Log.isLoggable("clvoz", Log.DEBUG)) Log.d(T, "voz: fim sem fala, erro " + e + " apos " + dur + " ms");
      fim();
      return;
    }
    Log.w(T, "voz: erro " + e + " (" + recSvc + ") apos " + dur + " ms");
    if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) { give("sem permissão de microfone"); return; }
    if ((e == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED || e == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE) && "tts".equals(recSvc)) {
      give("falta o português no reconhecimento de voz do aparelho");
      return;
    }
    release();
    calaOuvido();
    unmuteLater();
    int f = failures++;
    notBefore = SystemClock.uptimeMillis() + Math.min(30000L, 1000L << Math.min(5, f));
  }

  @Override public void onActivityResumed(Activity a) {
    if (a != activity) return;
    resumed = true;
    musicPaused = false;
    notBefore = 0;
    failures = 0;
    main.removeCallbacks(tick);
    main.postDelayed(tick, 1200L);
  }
  @Override public void onActivityPaused(Activity a) {
    if (a != activity) return;
    resumed = false;
    main.removeCallbacks(tick);
    calaOuvido();
    release();
    unmuteLater();
  }
  @Override public void onActivityDestroyed(Activity a) {
    if (a != activity) return;
    calaOuvido();
    release();
    mute(false);
    if (current == this) current = null;
  }

  @Override public void onActivityCreated(Activity a, Bundle b) {}
  @Override public void onActivityStarted(Activity a) {}
  @Override public void onActivityStopped(Activity a) {}
  @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
  @Override public void onBeginningOfSpeech() {}
  @Override public void onBufferReceived(byte[] b) {}
  @Override public void onEndOfSpeech() {}
  @Override public void onEvent(int t, Bundle b) {}
  @Override public void onRmsChanged(float r) {}
}
