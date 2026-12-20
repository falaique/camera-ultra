package br.clone;

import android.app.Activity;
import android.app.Application;
import android.content.ComponentName;
import android.content.Intent;
import android.media.AudioManager;
import android.media.AudioRecordingConfiguration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognitionSupport;
import android.speech.RecognitionSupportCallback;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Log;
import android.view.KeyEvent;
import android.widget.Toast;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Disparo por voz (substitui o SemSpeechRecognizer da Samsung, que exige captura de audio privilegiada).
 * Reescrito em 19/12 a partir do smali antigo. Servico escolhido por "debug.clone.vozsvc":
 * tts = Google (toca bipe a cada inicio/fim de escuta), asi = Android System Intelligence, dev = reconhecedor do aparelho.
 */
public final class Voice implements RecognitionListener, Application.ActivityLifecycleCallbacks {
  private static final String T = "CloneFix";
  private static final String SVC_PADRAO = "tts";
  private static Voice current;
  private static final List<String> PHOTO = Arrays.asList("capturar", "captura", "sorria", "sorriso", "foto", "xis", "giz", "cheese");
  private static final List<String> VIDEO = Arrays.asList("gravar", "grava", "filmar", "filma");
  private static final List<String> FILLER = Arrays.asList("tirar", "tira", "a", "agora", "video");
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
        if (on && !listening && SystemClock.uptimeMillis() >= notBefore) listen();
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
    if (v != null) v.heard(s);
  }

  private boolean enabled() {
    return "1".equals(String.valueOf(Caps.pref("VOICE_CONTROL", "0")));
  }

  private boolean recording() {
    AudioManager am = (AudioManager) activity.getSystemService(AudioManager.class);
    for (AudioRecordingConfiguration c : am.getActiveRecordingConfigurations()) if (c.getClientAudioSource() == 5) return true;
    return false;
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

  private void listen() {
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
    mute(true);
    rec.startListening(i);
    listening = true;
    startedAt = SystemClock.uptimeMillis();
  }

  private void stop() {
    listening = false;
    if (rec != null) rec.cancel();
  }

  private void release() {
    listening = false;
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
    String n = Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "").trim();
    String[] w = n.split("[^a-z]+");
    if (Log.isLoggable("clvoz", Log.DEBUG)) Log.d(T, "voz: ouviu \"" + n + "\"");
    if (w.length == 0 || w.length > 3) return;
    for (String x : w) if (!PHOTO.contains(x) && !VIDEO.contains(x) && !FILLER.contains(x)) return;
    long now = SystemClock.uptimeMillis();
    if (now - firedAt < 2500) return;
    boolean video = VIDEO_MODES.contains(Caps.lastMode);
    boolean foto = false, grava = false;
    for (String x : w) { if (PHOTO.contains(x)) foto = true; if (VIDEO.contains(x)) grava = true; }
    int key = 0;
    if (video) { if (grava) key = KeyEvent.KEYCODE_MEDIA_RECORD; }
    else if (foto && !grava) key = KeyEvent.KEYCODE_CAMERA;
    if (key == 0) return;
    firedAt = now;
    Log.i(T, "voz: \"" + n + "\" -> " + (video ? "gravar" : "foto"));
    stop();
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
  @Override public void onResults(Bundle b) { listening = false; all(b); }
  @Override public void onPartialResults(Bundle b) { all(b); }

  @Override public void onError(int e) {
    if (!listening) return;
    listening = false;
    long dur = SystemClock.uptimeMillis() - startedAt;
    if (e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || e == SpeechRecognizer.ERROR_NO_MATCH) {
      if (Log.isLoggable("clvoz", Log.DEBUG)) Log.d(T, "voz: fim sem fala, erro " + e + " apos " + dur + " ms");
      return;
    }
    Log.w(T, "voz: erro " + e + " (" + recSvc + ") apos " + dur + " ms");
    if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) { give("sem permissão de microfone"); return; }
    if ((e == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED || e == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE) && "tts".equals(recSvc)) {
      give("falta o português no reconhecimento de voz do aparelho");
      return;
    }
    release();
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
    release();
    unmuteLater();
  }
  @Override public void onActivityDestroyed(Activity a) {
    if (a != activity) return;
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
