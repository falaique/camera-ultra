package br.clone;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Tela "Icones e modos" (aberta pelo Assistente de camera): cada chave reativa um icone ou modo
 * que o clone esconde e desliga por padrao. Preferencias em "clone_hide"; falso (padrao) = oculto. So o de filtros
 * vem visivel: e onde ficam os perfis de cor (br.clone.Perfis).
 * Ao sair com mudancas o processo da camera e encerrado para a lista de icones/modos ser refeita.
 */
@SuppressWarnings("deprecation")
public class Ocultos extends Activity {
  static final String PREFS = "clone_hide";
  /** chave, titulo, descricao */
  static final String[][] ITENS = {
    { "filtros", "Filtros (perfis de cor)", "Ícone de filtros na barra da câmera, com os perfis de cor. Oculto: sem perfil." },
    { "beleza", "Beleza", "Ícone de beleza / efeitos de rosto. Oculto: beleza desligada." },
    { "enquadra", "Enquadramento automático", "Ícone do vídeo. Oculto: enquadramento automático desligado." },
    { "movimento", "Foto em movimento", "Ícone da foto. Oculto: foto em movimento desligada." },
    { "retrato", "Modo Retrato", "Modo Retrato na lista de modos." },
    { "vretrato", "Modo Vídeo retrato", "Modo Vídeo retrato na lista de modos." },
    { "beta", "Modo BETA", "Modo experimental de retrato com uma só lente, na lista de modos." },
    { "comida", "Modo Comida", "Modo Comida na lista de modos." },
    { "pro", "Modo Pro", "Modo Pro na lista de modos (tem as predefinições salvas). Oculto: os controles manuais ficam no Foto." },
    { "lenta", "Modo Câmera lenta", "Modo Câmera lenta na lista de modos: grava a 120 e já salva devagar. Oculto: use o Vídeo em 120 ou 240." },
    { "single", "Modo Single Take", "Quebrado neste app; oculto por padrão." },
  };

  static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, 0); }

  static boolean visivelDeFabrica(String k) { return "filtros".equals(k); }

  /** true = item a mostrar; false = oculto e desligado. Sem escolha do usuario vale visivelDeFabrica. */
  static boolean on(String k) {
    if ("tom".equals(k)) return false;   // tom de selfie removido (pedido do Ique): sempre natural, sem chave
    try {
      Context c = Raw.app();
      return c == null ? visivelDeFabrica(k) : prefs(c).getBoolean(k, visivelDeFabrica(k));
    } catch (Throwable t) { return visivelDeFabrica(k); }
  }

  private boolean mudou = false;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    // A tela e aberta a outros apps (o Assistant entra por ela): os comandos de teste so valem com debug.clone.probe=1.
    Intent teste = Fx.prop("debug.clone.probe", 0f) != 0f ? getIntent() : null;
    if (teste != null && teste.getBooleanExtra("probe0", false)) {
      Fx.probeCam0(getApplicationContext());
      finish();
      return;
    }
    if (teste != null && teste.getBooleanExtra("probeReal", false)) {
      Fx.probeCam0Real(getApplicationContext());
      finish();
      return;
    }
    if (teste != null && teste.getBooleanExtra("probeRear2", false)) {
      Fx.probeRear2(getApplicationContext());
      finish();
      return;
    }
    if (teste != null && teste.hasExtra("probeMax")) {
      int ph = teste.getIntExtra("probeMax", 0);
      Fx.probeMax(getApplicationContext(), ph);
      finish();
      return;
    }
    // organizacao nova (debug.clone.menus): sem titulo repetido; so=voz abre apenas as frases de voz
    boolean novo = Ajustes.menusNovos(), soVoz = novo && "voz".equals(getIntent().getStringExtra("so"));
    setTitle(soVoz ? "Frases dos comandos de voz" : "Ícones e modos visíveis");
    if (novo && getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    int p = dp(20);
    box.setPadding(p, novo ? 0 : dp(28), p, p);
    box.setFocusableInTouchMode(true);
    TextView t = new TextView(this);
    t.setText("Ícones e modos visíveis");
    t.setTextSize(2, 26f);
    t.setTypeface(Typeface.DEFAULT_BOLD);
    if (!novo) box.addView(t);
    TextView d = new TextView(this);
    d.setText("Ligue a chave para mostrar de novo o ícone ou o modo na câmera. Desligado (padrão): escondido e com a função desligada. A câmera reinicia ao sair desta tela para aplicar.");
    d.setTextSize(2, 14f);
    d.setPadding(0, dp(8), 0, dp(20));
    if (!soVoz) {
      box.addView(d);
      for (String[] it : ITENS) box.addView(row(it[1], it[2], it[0]));
    }
    TextView v = new TextView(this);
    v.setText("Frases dos comandos de voz");
    v.setTextSize(2, 22f);
    v.setTypeface(Typeface.DEFAULT_BOLD);
    v.setPadding(0, dp(28), 0, 0);
    if (!soVoz) box.addView(v);
    TextView vd = new TextView(this);
    vd.setText("Suas frases, separadas por vírgula. Use frases curtas, de até 2 segundos. \"Xis\", \"foto\", \"sorria\", \"capturar\", \"gravar\" e \"filmar\" continuam valendo. O comando de voz precisa estar ligado nas configurações da câmera.");
    vd.setTextSize(2, 14f);
    vd.setPadding(0, dp(8), 0, dp(8));
    box.addView(vd);
    box.addView(campo("Frases para tirar foto", "olha o passarinho, família", Voice.FRASES_FOTO));
    box.addView(campo("Frases para começar a gravar", "ação, valendo", Voice.FRASES_VIDEO));
    ScrollView sv = new ScrollView(this);
    sv.addView(box);
    setContentView(sv);
  }

  private LinearLayout campo(String titulo, String exemplo, final String key) {
    LinearLayout c = new LinearLayout(this);
    c.setOrientation(LinearLayout.VERTICAL);
    c.setPadding(0, dp(14), 0, dp(14));
    TextView a = new TextView(this);
    a.setText(titulo);
    a.setTextSize(2, 18f);
    EditText e = new EditText(this);
    e.setText(getSharedPreferences(Voice.PREFS, 0).getString(key, ""));
    e.setHint("Ex.: " + exemplo);
    e.setContentDescription(titulo);
    e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    e.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int i, int n, int d) {}
      @Override public void onTextChanged(CharSequence s, int i, int n, int d) {}
      @Override public void afterTextChanged(Editable s) {
        getSharedPreferences(Voice.PREFS, 0).edit().putString(key, s.toString()).apply();
      }
    });
    c.addView(a);
    c.addView(e);
    return c;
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
    s.setChecked(prefs(this).getBoolean(key, visivelDeFabrica(key)));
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
  public boolean onOptionsItemSelected(android.view.MenuItem i) {
    if (i.getItemId() == android.R.id.home) { finish(); return true; }
    return super.onOptionsItemSelected(i);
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
