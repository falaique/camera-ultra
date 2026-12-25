package br.clone;

/** Em que modo a camera abre, a partir do modo salvo. */
public final class ModoInicial {
  private ModoInicial() {}

  /** Gravacao Simultanea (42) e, com o modo Pro escondido, o Pro (3) voltam ao Foto (0). */
  public static int de(int salvo, boolean proVisivel) {
    return salvo == 42 || salvo == 3 && !proVisivel ? 0 : salvo;
  }
}
