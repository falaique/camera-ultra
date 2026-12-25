package br.clone;

import java.util.ArrayList;
import java.util.List;

/** Lista de rotulos do seletor de ISO (chamado por ge/r.t2).
 *  O seletor da Samsung cria uma posicao por rotulo e manda "posicao + minimo da lente" ao app. Com a tabela
 *  inteira e um minimo maior que zero os rotulos saem deslocados e o topo passa do fim da lista. */
public final class IsoDial {
  private IsoDial() {}

  /** Topo do ISO manual. sensor = teto que o sensor declara. Medido em 24/12: a foto SEM RAW na traseira aceita o
   *  dobro (pedindo 12800 a foto sai 6400); com RAW, na frontal e nos outros modos vale o teto do sensor. */
  public static int teto(int sensor, boolean foto, boolean frontal, boolean raw) {
    return sensor == 3200 && foto && !frontal && !raw ? 6400 : sensor;
  }

  /** min = indice do menor ISO da lente; max = indice do maior + 1. tipo 1 = ISO; os outros ficam iguais. */
  public static List<String> faixa(List<String> rotulos, int tipo, int min, int max) {
    if (tipo != 1 || rotulos.isEmpty()) return rotulos;
    int fim = max > 0 ? Math.min(max, rotulos.size()) : rotulos.size();
    int ini = Math.max(0, Math.min(min, fim - 1));
    return new ArrayList<>(rotulos.subList(ini, fim));
  }
}
