package br.clone;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Quais falas disparam a foto ou a gravacao: as palavras de fabrica e as frases escolhidas pelo usuario. Sem Android. */
public final class VozFrases {
  private VozFrases() {}
  public static final int FOTO = 1, VIDEO = 2;
  // "x" e como o reconhecedor do Google escreve "xis"
  private static final List<String> PHOTO = Arrays.asList("capturar", "captura", "sorria", "sorriso", "foto", "xis", "x", "giz", "cheese");
  private static final List<String> GRAVA = Arrays.asList("gravar", "grava", "filmar", "filma");
  private static final List<String> FILLER = Arrays.asList("tirar", "tira", "a", "agora", "video");

  /** minusculas, sem acento nem pontuacao, um espaco entre as palavras */
  public static String limpa(String s) {
    if (s == null) return "";
    return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "")
        .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
  }

  /** Texto do campo (frases separadas por virgula, ponto e virgula ou linha) em frases limpas. */
  public static List<String> lista(String campo) {
    List<String> r = new ArrayList<>();
    if (campo == null) return r;
    for (String p : campo.split("[,;\\n]")) { String f = limpa(p); if (f.length() >= 2 && !r.contains(f)) r.add(f); }
    return r;
  }

  /** FOTO, VIDEO, os dois ou 0. */
  public static int acao(String ouvido, List<String> foto, List<String> video) {
    String n = limpa(ouvido);
    if (n.isEmpty()) return 0;
    int r = 0;
    if (tem(n, foto)) r |= FOTO;
    if (tem(n, video)) r |= VIDEO;
    if (r != 0) return r;
    String[] w = n.split(" ");
    if (w.length > 3) return 0;
    for (String x : w) {
      if (PHOTO.contains(x)) r |= FOTO;
      else if (GRAVA.contains(x)) r |= VIDEO;
      else if (!FILLER.contains(x)) return 0;
    }
    return r;
  }

  /** A fala e a frase, com no maximo uma palavra a mais (o reconhecedor as vezes junta um "e" ou um "o"). */
  private static boolean tem(String n, List<String> frases) {
    for (String f : frases)
      if ((" " + n + " ").contains(" " + f + " ") && n.split(" ").length <= f.split(" ").length + 1) return true;
    return false;
  }
}
