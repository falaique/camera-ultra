package br.clone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.EditText;

import java.util.ArrayList;
import java.util.TreeSet;

/** Escolha das distancias focais da Camera UltraFusion (pedido do Ique): ligar, desligar e acrescentar. Chave clone_focais. */
final class Focais {
  private Focais() {}

  private static final int[] PADRAO = {13, 16, 18, 23, 28, 35, 46, 69, 115, 120, 180, 230};

  static void escolher(final Activity a) {
    final SharedPreferences p = Fx.prefs();
    if (p == null) return;
    Object v = p.getAll().get("clone_focais");
    TreeSet<Integer> ligadas = lidas(v == null ? "" : String.valueOf(v));
    TreeSet<Integer> todas = new TreeSet<Integer>(ligadas);
    for (int mm : PADRAO) todas.add(mm);
    if (ligadas.isEmpty()) for (int mm : PADRAO) ligadas.add(mm);
    mostrar(a, p, new ArrayList<Integer>(todas), ligadas);
  }

  private static TreeSet<Integer> lidas(String csv) {
    TreeSet<Integer> s = new TreeSet<Integer>();
    for (String t : csv.split(",")) try { s.add(Integer.parseInt(t.trim())); } catch (NumberFormatException ignorado) {}
    return s;
  }

  private static void mostrar(final Activity a, final SharedPreferences p, final ArrayList<Integer> mms, final TreeSet<Integer> ligadas) {
    CharSequence[] nomes = new CharSequence[mms.size()];
    final boolean[] marcados = new boolean[mms.size()];
    for (int i = 0; i < nomes.length; i++) {
      int mm = mms.get(i);
      nomes[i] = mm + " mm" + (mm == 13 || mm == 23 || mm == 69 || mm == 115 ? "  (lente, sempre ligada)" : "");
      marcados[i] = ligadas.contains(mm) || mm == 13 || mm == 23 || mm == 69 || mm == 115;
    }
    new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        .setCustomTitle(titulo(a, p))
        .setMultiChoiceItems(nomes, marcados, new DialogInterface.OnMultiChoiceClickListener() {
          public void onClick(DialogInterface d, int i, boolean v) {
            if (!v) ligadas.remove(mms.get(i));
            else if (EstilingueCalc.cabeFocal(ligadas, mms.get(i))) ligadas.add(mms.get(i));
            else { ((AlertDialog) d).getListView().setItemChecked(i, false); marcados[i] = false; cheio(a); }
          }
        })
        .setNeutralButton("Adicionar", new DialogInterface.OnClickListener() {
          public void onClick(DialogInterface d, int w) { adicionar(a, p, mms, ligadas); }
        })
        .setNegativeButton("Padrão", new DialogInterface.OnClickListener() {
          public void onClick(DialogInterface d, int w) { p.edit().remove("clone_focais").commit(); Estilingue.relerFocais(); }
        })
        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
          public void onClick(DialogInterface d, int w) { gravar(p, ligadas); }
        })
        .show();
  }

  private static void cheio(Activity a) {
    android.widget.Toast.makeText(a, "No máximo " + EstilingueCalc.MAX_FOCAIS + " distâncias (as 4 lentes contam)", android.widget.Toast.LENGTH_SHORT).show();
  }

  /** Titulo com a chave "o toque percorre todas". */
  private static android.view.View titulo(Activity a, final SharedPreferences p) {
    float d = a.getResources().getDisplayMetrics().density;
    android.widget.LinearLayout l = new android.widget.LinearLayout(a);
    l.setOrientation(android.widget.LinearLayout.VERTICAL);
    l.setPadding(Math.round(22 * d), Math.round(18 * d), Math.round(22 * d), Math.round(4 * d));
    android.widget.TextView t = new android.widget.TextView(a);
    t.setText("Distâncias focais (até " + EstilingueCalc.MAX_FOCAIS + ")");
    t.setTextSize(20);
    t.setTextColor(0xFFFCFCFF);
    l.addView(t);
    final android.widget.Switch s = new android.widget.Switch(a);
    s.setText("Tocar no botão percorre todas as marcadas");
    s.setTextColor(0xFFFCFCFF);
    s.setPadding(0, Math.round(10 * d), 0, Math.round(4 * d));
    s.setChecked(Pref.ligado(p, "clone_toque_todas", false));
    s.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
      public void onCheckedChanged(android.widget.CompoundButton b, boolean v) { p.edit().putBoolean("clone_toque_todas", v).commit(); }
    });
    l.addView(s);
    return l;
  }

  private static void adicionar(final Activity a, final SharedPreferences p, final ArrayList<Integer> mms, final TreeSet<Integer> ligadas) {
    final EditText e = new EditText(a);
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setHint("de 14 a 2300 mm");
    new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        .setTitle("Nova distância focal")
        .setView(e)
        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
          public void onClick(DialogInterface d, int w) {
            try {
              int mm = Integer.parseInt(e.getText().toString().trim());
              if (mm >= 14 && mm <= 2300) {
                if (!mms.contains(mm)) mms.add(mm);
                java.util.Collections.sort(mms);
                if (EstilingueCalc.cabeFocal(ligadas, mm)) ligadas.add(mm); else cheio(a);
                gravar(p, ligadas);
              }
            } catch (NumberFormatException ignorado) {}
            mostrar(a, p, mms, ligadas);
          }
        })
        .show();
  }

  private static void gravar(SharedPreferences p, TreeSet<Integer> ligadas) {
    StringBuilder s = new StringBuilder();
    for (int mm : ligadas) s.append(s.length() == 0 ? "" : ",").append(mm);
    p.edit().putString("clone_focais", s.toString()).commit();
    Estilingue.relerFocais();
  }
}
