package br.clone;

import java.util.ArrayList;
import java.util.List;

/** Lista de rotulos do seletor de ISO (chamado por ge/r.t2).
 *  O seletor da Samsung cria uma posicao por rotulo e manda "posicao + minimo da lente" ao app. Com a tabela
 *  inteira e um minimo maior que zero os rotulos saem deslocados e o topo passa do fim da lista. */
public final class IsoDial {
  private IsoDial() {}

  /** Topo do ISO manual. sensor = teto que o sensor declara.
   *  fix220: no Foto traseiro (com ou sem RAW), libera ate 8000 (acima do teto nativo usa POST_RAW_SENSITIVITY_BOOST).
   *  Com debug.clone.iso8000=0 volta ao teto anterior (6400 sem RAW / 3200 com RAW). */
  public static int teto(int sensor, boolean foto, boolean frontal, boolean raw) {
    return teto(sensor, foto, frontal, raw, true);
  }
  public static int teto(int sensor, boolean foto, boolean frontal, boolean raw, boolean ate8000) {
    if (foto && !frontal && sensor >= 3200) {
      if (ate8000) return 8000;
      if (sensor == 3200 && !raw) return 6400;
    }
    return sensor;
  }

  /** Codigo (posicao em iso_value + 1) do maior ISO que nao passa de iso; 0 se nenhum. */
  public static int codigo(String[] nomes, int iso) {
    int codigo = 0, melhor = 0;
    for (int i = 0; i < nomes.length; i++) {
      String d = nomes[i].replaceAll("\\D", "");
      if (d.isEmpty()) continue;
      int v = Integer.parseInt(d);
      if (v <= iso && v > melhor) { melhor = v; codigo = i + 1; }
    }
    return codigo;
  }

  /** Posicao do valor mais perto de alvo em pontos de luz (razao), em qualquer ordem; -1 se a tabela for vazia. */
  public static int maisPerto(long[] valores, long alvo) {
    int melhor = -1;
    double dist = Double.MAX_VALUE;
    for (int i = 0; i < valores.length; i++) {
      if (valores[i] <= 0) continue;
      double d = dist(valores[i], alvo);
      if (d < dist) { dist = d; melhor = i; }
    }
    return melhor;
  }

  /** Passo mostrado na barra: so e escolhido de novo quando a medida se afasta, mais que a folga, da que o escolheu. */
  public static final class Estavel {
    private int passo = -1;
    private long medida;
    public void esquecer() { passo = -1; }
    public int passo(long[] valores, long alvo, double folga) {
      if (passo < 0 || passo >= valores.length || dist(alvo, medida) > folga) {
        passo = maisPerto(valores, alvo);
        medida = alvo;
      }
      return passo;
    }
  }

  private static double dist(long valor, long alvo) { return Math.abs(Math.log((double) valor / Math.max(1, alvo))); }

  /** Kelvin mostrado (multiplo de 100); so troca quando a medida andou 75 K ou mais. */
  public static int kelvinEstavel(int medido, int mostrado) {
    if (medido <= 0) return 0;
    return mostrado > 0 && Math.abs(medido - mostrado) < 75 ? mostrado : Math.round(medido / 100f) * 100;
  }

  /** Menor ISO da tabela que nao fica abaixo de piso; 0 se nenhum. */
  public static int acima(String[] nomes, int piso) {
    int melhor = 0;
    for (String nome : nomes) {
      String d = nome.replaceAll("\\D", "");
      if (d.isEmpty()) continue;
      int v = Integer.parseInt(d);
      if (v >= piso && (melhor == 0 || v < melhor)) melhor = v;
    }
    return melhor;
  }

  /** min = indice do menor ISO da lente; max = indice do maior + 1. tipo 1 = ISO; os outros ficam iguais. */
  public static List<String> faixa(List<String> rotulos, int tipo, int min, int max) {
    if (tipo != 1 || rotulos.isEmpty()) return rotulos;
    int fim = max > 0 ? Math.min(max, rotulos.size()) : rotulos.size();
    int ini = Math.max(0, Math.min(min, fim - 1));
    return new ArrayList<>(rotulos.subList(ini, fim));
  }
}
