package br.clone;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Log;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Tela "Icones e modos" (aberta pelo Assistente de camera): cada chave reativa um icone ou modo
 * que o clone esconde e desliga por padrao. Preferencias em "clone_hide"; falso (padrao) = oculto.
 * Ao sair com mudancas o processo da camera e encerrado para a lista de icones/modos ser refeita.
 */
@SuppressWarnings("deprecation")
public class Ocultos extends Activity {
  static final String PREFS = "clone_hide";
  /** chave, titulo, descricao */
  static final String[][] ITENS = {
    { "filtros", "Filtros", "Ícone de filtros na barra da câmera. Oculto: filtro desligado." },
    { "beleza", "Beleza", "Ícone de beleza / efeitos de rosto. Oculto: beleza desligada." },
    { "tom", "Tom de cor da selfie", "Ícone quente / natural da câmera frontal. Oculto: fica no natural." },
    { "enquadra", "Enquadramento automático", "Ícone do vídeo. Oculto: enquadramento automático desligado." },
    { "movimento", "Foto em movimento", "Ícone da foto. Oculto: foto em movimento desligada." },
    { "retrato", "Modo Retrato", "Modo Retrato na lista de modos." },
    { "vretrato", "Modo Vídeo retrato", "Modo Vídeo retrato na lista de modos." },
    { "beta", "Modo BETA", "Modo BETA (retrato de uma lente) na lista de modos." },
    { "comida", "Modo Comida", "Modo Comida na lista de modos." },
    { "pro", "Modo Pro", "Modo Pro na lista de modos (tem as predefinições salvas). Oculto: os controles manuais ficam no Foto." },
  };

  static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, 0); }

  /** true = item reativado pelo usuario; false (padrao) = oculto e desligado. */
  static boolean on(String k) {
    try {
      Context c = Raw.app();
      return c != null && prefs(c).getBoolean(k, false);
    } catch (Throwable t) { return false; }
  }

  private boolean mudou = false;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (getIntent() != null && getIntent().getBooleanExtra("probe0", false)) {
      Fx.probeCam0(getApplicationContext());
      finish();
      return;
    }
    if (getIntent() != null && getIntent().getBooleanExtra("probeReal", false)) {
      Fx.probeCam0Real(getApplicationContext());
      finish();
      return;
    }
    if (getIntent() != null && getIntent().getBooleanExtra("probeRear2", false)) {
      Fx.probeRear2(getApplicationContext());
      finish();
      return;
    }
    if (getIntent() != null && getIntent().hasExtra("probeMax")) {
      int ph = getIntent().getIntExtra("probeMax", 0);
      Fx.probeMax(getApplicationContext(), ph);
      finish();
      return;
    }
    setTitle("Ícones e modos");
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    int p = dp(20);
    box.setPadding(p, dp(28), p, p);
    TextView t = new TextView(this);
    t.setText("Ícones e modos");
    t.setTextSize(2, 26f);
    t.setTypeface(Typeface.DEFAULT_BOLD);
    box.addView(t);
    TextView d = new TextView(this);
    d.setText("Ligue a chave para mostrar de novo o ícone ou o modo na câmera. Desligado (padrão): escondido e com a função desligada. A câmera reinicia ao sair desta tela para aplicar.");
    d.setTextSize(2, 14f);
    d.setPadding(0, dp(8), 0, dp(20));
    box.addView(d);
    for (String[] it : ITENS) box.addView(row(it[1], it[2], it[0]));
    ScrollView sv = new ScrollView(this);
    sv.addView(box);
    setContentView(sv);
  }

  private LinearLayout row(String titulo, String desc, final String key) {
    LinearLayout r = new LinearLayout(this);
    r.setOrientation(LinearLayout.HORIZONTAL);
    r.setGravity(16);
    r.setPadding(0, dp(14), 0, dp(14));
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    TextView a = new TextView(this);
    a.setText(titulo);
    a.setTextSize(2, 18f);
    TextView b = new TextView(this);
    b.setText(desc);
    b.setTextSize(2, 13f);
    b.setAlpha(0.7f);
    col.addView(a);
    col.addView(b);
    r.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
    Switch s = new Switch(this);
    s.setChecked(prefs(this).getBoolean(key, false));
    s.setContentDescription(titulo);
    s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      @Override public void onCheckedChanged(CompoundButton c, boolean v) {
        prefs(Ocultos.this).edit().putBoolean(key, v).commit();
        mudou = true;
        Log.i("CloneFix", "ocultos: " + key + " = " + (v ? "mostrar" : "oculto"));
      }
    });
    r.addView(s);
    return r;
  }

  @Override
  protected void onStop() {
    super.onStop();
    if (mudou) {
      Log.i("CloneFix", "ocultos: mudou -> reinicia o processo da camera para refazer icones e modos");
      mudou = false;
      android.os.Process.killProcess(android.os.Process.myPid());
    }
  }

  private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
}
