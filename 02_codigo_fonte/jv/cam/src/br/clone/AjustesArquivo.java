package br.clone;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Os ajustes da camera em texto (uma linha por chave: tipo|chave|valor), para exportar e restaurar. */
public final class AjustesArquivo {
  private AjustesArquivo() {}

  static final String CABECALHO = "camera-ultra-ajustes 1";

  private static String protege(String s) {
    return s.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r").replace("|", "\\p").replace(",", "\\v");
  }

  private static String solta(String s) {
    StringBuilder r = new StringBuilder();
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c != '\\' || i + 1 == s.length()) { r.append(c); continue; }
      char d = s.charAt(++i);
      r.append(d == 'n' ? '\n' : d == 'r' ? '\r' : d == 'p' ? '|' : d == 'v' ? ',' : d);
    }
    return r.toString();
  }

  private static final char ENTRE = '\u001f';

  /** Junta varios arquivos de ajustes num so mapa: "" e o principal; os outros entram como arquivo + ENTRE + chave, com
   *  uma marca (chave vazia) dizendo que o arquivo veio inteiro. */
  public static Map<String, Object> junta(Map<String, ? extends Map<String, ?>> partes) {
    Map<String, Object> r = new LinkedHashMap<String, Object>();
    for (Map.Entry<String, ? extends Map<String, ?>> p : partes.entrySet()) {
      String antes = p.getKey().isEmpty() ? "" : p.getKey() + ENTRE;
      if (!antes.isEmpty()) r.put(antes, Boolean.TRUE);
      for (Map.Entry<String, ?> e : p.getValue().entrySet()) r.put(antes + e.getKey(), e.getValue());
    }
    return r;
  }

  /** O contrario de junta. Arquivo sem marca (copia antiga) nao aparece: quem restaura nao mexe nele. */
  public static Map<String, Map<String, Object>> separa(Map<String, Object> tudo) {
    Map<String, Map<String, Object>> r = new LinkedHashMap<String, Map<String, Object>>();
    r.put("", new LinkedHashMap<String, Object>());
    for (Map.Entry<String, Object> e : tudo.entrySet()) {
      int i = e.getKey().indexOf(ENTRE);
      String arquivo = i < 0 ? "" : e.getKey().substring(0, i), chave = i < 0 ? e.getKey() : e.getKey().substring(i + 1);
      if (!r.containsKey(arquivo)) r.put(arquivo, new LinkedHashMap<String, Object>());
      if (i < 0 || !chave.isEmpty()) r.get(arquivo).put(chave, e.getValue());
    }
    return r;
  }

  public static String escreve(Map<String, ?> ajustes) {
    StringBuilder r = new StringBuilder(CABECALHO).append('\n');
    for (Map.Entry<String, ?> e : new TreeMap<String, Object>(ajustes).entrySet()) {
      Object v = e.getValue();
      String tipo = v instanceof Boolean ? "B" : v instanceof Integer ? "I" : v instanceof Long ? "L" : v instanceof Float ? "F"
          : v instanceof String ? "S" : v instanceof Set ? "T" : null;
      if (tipo == null) continue;
      StringBuilder valor = new StringBuilder();
      if (v instanceof Set) for (Object o : (Set<?>) v) valor.append(valor.length() == 0 ? "" : ",").append(protege(String.valueOf(o)));
      else valor.append(protege(String.valueOf(v)));
      r.append(tipo).append('|').append(protege(e.getKey())).append('|').append(valor).append('\n');
    }
    return r.toString();
  }

  /** null se o texto nao e um arquivo de ajustes inteiro (cabecalho errado ou linha estragada). */
  public static Map<String, Object> le(String texto) {
    String[] linhas = texto.replace("\r\n", "\n").split("\n");
    if (linhas.length == 0 || !linhas[0].replace("\uFEFF", "").equals(CABECALHO)) return null;
    Map<String, Object> r = new LinkedHashMap<String, Object>();
    try {
      for (int i = 1; i < linhas.length; i++) {
        if (linhas[i].isEmpty()) continue;
        String[] p = linhas[i].split("\\|", -1);
        if (p.length != 3) return null;
        String chave = solta(p[1]), v = p[2];
        Object o;
        switch (p[0]) {
          case "B": o = Boolean.valueOf(v); break;
          case "I": o = Integer.valueOf(v); break;
          case "L": o = Long.valueOf(v); break;
          case "F": o = Float.valueOf(v); break;
          case "S": o = solta(v); break;
          case "T": {
            Set<String> s = new HashSet<String>();
            if (!v.isEmpty()) for (String x : v.split(",", -1)) s.add(solta(x));
            o = s;
            break;
          }
          default: return null;
        }
        r.put(chave, o);
      }
    } catch (NumberFormatException e) { return null; }
    return r;
  }
}
