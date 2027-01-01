package br.clone;

import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.ViewGroup;

/** Todas as vibracoes do app passam por aqui: um botao geral e um por tipo, em Mais ajustes > Vibracao.
 *  debug.clone.vibra=0 deixa o app vibrar como antes. */
public final class Vibra {
  public static final String GERAL = "clone_vibra";
  static final int DISPARO = 0, GRAVACAO = 1, ZOOM = 2, BARRAS = 3, NIVEL = 4, BOTOES = 5, LEITURA = 6, ESTILINGUE = 7;
  static final String[][] GRUPOS = {
    { "clone_vibra_disparo", "Disparo da foto" },
    { "clone_vibra_gravacao", "Início e fim da gravação" },
    { "clone_vibra_zoom", "Troca de lente e roda de zoom" },
    { "clone_vibra_barras", "Barras deslizantes (Pro, exposição, filtros)" },
    { "clone_vibra_nivel", "Nível, quando fica reto" },
    { "clone_vibra_botoes", "Botões, listas e menus" },
    { "clone_vibra_leitura", "Leitura de QR e documentos" },
    { "clone_vibra_estilingue", "Camera UltraFusion (lentes e milimetragens)" },
  };

  /** Tipos do app (l9/o) para o grupo. */
  static int grupo(String tipo) {
    if (tipo.startsWith("CAMERA_SHUTTER")) return DISPARO;
    if (tipo.equals("VIDEO_RECORD")) return GRAVACAO;
    if (tipo.startsWith("ZOOM_")) return ZOOM;
    if (tipo.contains("SLIDER") || tipo.equals("FOOD_COLOR_TUNE_DEFAULT_VALUE")) return BARRAS;
    if (tipo.startsWith("LEVELMETER")) return NIVEL;
    if (tipo.startsWith("QR_")) return LEITURA;
    return BOTOES;
  }

  static boolean pode(int g) {
    try {
      if (Fx.prop("debug.clone.vibra", 1f) == 0f) return true;
      android.content.SharedPreferences p = Fx.prefs();
      boolean sim = Pref.ligado(p, GERAL, true) && Pref.ligado(p, GRUPOS[g][0], true);
      if (!sim) android.util.Log.d("CloneFix", "vibra: sem " + GRUPOS[g][0]);
      return sim;
    } catch (Throwable t) { return true; }
  }

  // ---- chamados do smali, no lugar da chamada original ----
  public static boolean tipo(Enum<?> t) { return t == null || pode(grupo(t.name())); }
  public static boolean leitura() { return pode(LEITURA); }
  public static boolean barra(View v, int c) { return pode(BARRAS) && v.performHapticFeedback(c); }
  public static boolean menu(View v, int c) { return pode(BOTOES) && v.performHapticFeedback(c); }
  public static boolean menu(View v, int c, int f) { return pode(BOTOES) && v.performHapticFeedback(c, f); }
  public static void vibrar(Vibrator v, VibrationEffect e, VibrationAttributes a) { if (pode(BOTOES)) v.vibrate(e, a); }

  private static final java.util.WeakHashMap<View, Boolean> calados = new java.util.WeakHashMap<View, Boolean>();

  /** O toque longo vibra por conta do Android: com "Botoes, listas e menus" desligado, cala as vistas da tela
   *  (menos as barras deslizantes, que tem o botao delas). */
  static void tela(View raiz) {
    if (!pode(BOTOES)) { calar(raiz); return; }
    if (calados.isEmpty()) return;
    for (View v : calados.keySet()) if (v != null) v.setHapticFeedbackEnabled(true);   // so as que eu calei
    calados.clear();
  }

  private static void calar(View v) {
    if (v.isHapticFeedbackEnabled() && !v.getClass().getName().contains("SeekBar")) {
      v.setHapticFeedbackEnabled(false);
      calados.put(v, Boolean.TRUE);
    }
    if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) calar(((ViewGroup) v).getChildAt(i));
  }
}
