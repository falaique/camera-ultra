package br.clone;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resumo de "Atalhos de zoom" no Camera Ultra Assistant: mostra todos os atalhos ligados.
 * Le a lista de ajustes que a camera aceita (f1.d.f) e pega os que se chamam ZOOM_X..., CROP_ZOOM_X... ou AI_ZOOM_X...
 * (1_5 = 1,5x). Atalho novo com esse padrao de nome aparece aqui sem mudar este codigo.
 */
public class AtalhosZoom {
  private static final Pattern NOME = Pattern.compile("(?:[A-Z]+_)?ZOOM_X(\\d+)(?:_(\\d+))?");

  /** Zoom do atalho, ou 0 se o nome nao for de um atalho de zoom. */
  static double zoom(String nome) {
    Matcher m = nome == null ? null : NOME.matcher(nome);
    if (m == null || !m.matches()) return 0;
    return Double.parseDouble(m.group(1) + "." + (m.group(2) == null ? "0" : m.group(2)));
  }

  /** Nomes dos atalhos ligados -> "1,5x, 2x, 10x": em ordem, sem repetir. */
  static String texto(List<String> ligados, char decimal) {
    TreeSet<Double> z = new TreeSet<Double>();
    for (String n : ligados) { double v = zoom(n); if (v > 0) z.add(v); }
    StringBuilder s = new StringBuilder();
    for (double v : z) {
      if (s.length() > 0) s.append(", ");
      s.append(v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v).replace('.', decimal)).append('x');
    }
    return s.toString();
  }

  /** Chamado pelo Assistant (a1.i) com o estado dos ajustes (f1.d). Se algo falhar, nao mostra resumo. */
  public static String resumo(Object estado) {
    try {
      List<?> aceitos = (List<?>) estado.getClass().getField("f").get(estado);
      List<String> ligados = new ArrayList<String>();
      for (Object a : aceitos) {
        String n = ((Enum<?>) a).name();
        if (zoom(n) == 0) continue;
        Object v = estado.getClass().getMethod("c", a.getClass()).invoke(estado, a);
        if (((Integer) v).intValue() == 1) ligados.add(n);
      }
      return texto(ligados, java.text.DecimalFormatSymbols.getInstance(Locale.getDefault()).getDecimalSeparator());
    } catch (Throwable t) {
      android.util.Log.w("CloneFix", "atalhos de zoom: " + t);
      return "";
    }
  }
}
