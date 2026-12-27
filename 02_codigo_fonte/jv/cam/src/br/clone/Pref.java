package br.clone;

import android.content.SharedPreferences;

/** Opcao de ligar/desligar guardada nas preferencias do app. A camera da Samsung regrava como TEXTO ("true"/"false")
 *  tudo o que esta nesse arquivo, entao NUNCA ler com getBoolean direto: foi o que derrubava o app (fix95 a fix97). */
public final class Pref {
  private Pref() {}

  public static boolean ligado(SharedPreferences p, String chave, boolean padrao) {
    if (p == null) return padrao;
    try {
      return p.getBoolean(chave, padrao);
    } catch (ClassCastException e) {
      return valor(p.getAll().get(chave), padrao);
    }
  }

  /** Interruptor no valor padrao nao precisa ficar guardado. Versoes ate a fix97 caem ao achar o texto, entao tirar a
   *  chave tambem protege quem voltar para uma delas. */
  public static void grava(SharedPreferences p, String chave, boolean ligado, boolean padrao) {
    if (ligado == padrao) p.edit().remove(chave).apply();
    else p.edit().putBoolean(chave, ligado).apply();
  }

  public static void esqueceSePadrao(SharedPreferences p, String chave, boolean padrao) {
    if (p.contains(chave) && ligado(p, chave, !padrao) == padrao) p.edit().remove(chave).apply();
  }

  public static boolean valor(Object v, boolean padrao) {
    if (v instanceof Boolean) return ((Boolean) v).booleanValue();
    if (v == null) return padrao;
    String s = v.toString().trim();
    if (s.equalsIgnoreCase("true") || s.equals("1")) return true;
    if (s.equalsIgnoreCase("false") || s.equals("0")) return false;
    return padrao;
  }
}
