package br.clone;

/** O que um modo escondido em "Ícones e modos" informa ao app. */
public final class ModoOculto {
  private ModoOculto() {}

  public static java.util.HashMap<String, String> atributos(String nome) {
    // O Pro escondido continua registrado (back/front): a barra ISO/velocidade/EV/foco/WB do Foto pede ao app o
    // comando do modo 3; sem ele a barra montava pela metade e o app fechava ao tocar num controle.
    String tela = "SHOOTING_MODE_PRO".equals(nome) ? "PRO" : "";
    java.util.HashMap<String, String> m = new java.util.HashMap<String, String>();
    m.put("back", tela); m.put("front", tela); m.put("enable", "false"); m.put("more", "false");
    m.put("order", "-1"); m.put("info", "-1"); m.put("big-info", "false");
    return m;
  }
}
