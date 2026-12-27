package br.clone;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * O numero de cada LUT da pasta. Os ajustes de cada filtro sao guardados pelo numero, entao ele nao pode mudar quando
 * um LUT entra ou sai: fica anotado em ids.txt (uma linha por arquivo: numero, 1 = carregado pela camera, nome) e
 * numero de arquivo removido nao volta a ser usado. Nada aqui usa o Android.
 */
public final class LutIndice {
  private LutIndice() {}

  public static final class Item {
    public final int n;          // 1, 2, 3... (o id do filtro e a base + n)
    public boolean carregado;    // veio pelo botao da camera (pode ser removido por ele)
    public final String arquivo;
    Item(int n, boolean carregado, String arquivo) { this.n = n; this.carregado = carregado; this.arquivo = arquivo; }
  }

  public static Map<String, Item> le(String texto) {
    Map<String, Item> m = new LinkedHashMap<>();
    if (texto == null) return m;
    for (String linha : texto.split("\n")) {
      String[] p = linha.split("\t", 3);
      if (p.length < 3) continue;
      try {
        int n = Integer.parseInt(p[0]);
        String nome = p[2].endsWith("\r") ? p[2].substring(0, p[2].length() - 1) : p[2];
        if (n > 0 && nome.length() > 0) m.put(nome, new Item(n, "1".equals(p[1]), nome));
      } catch (NumberFormatException e) { /* linha estragada: ignorada */ }
    }
    return m;
  }

  public static String texto(Map<String, Item> m) {
    StringBuilder s = new StringBuilder();
    for (Item i : m.values()) s.append(i.n).append('\t').append(i.carregado ? '1' : '0').append('\t').append(i.arquivo).append('\n');
    return s.toString();
  }

  public static int maior(Map<String, Item> m) {
    int x = 0;
    for (Item i : m.values()) x = Math.max(x, i.n);
    return x;
  }

  /** Poe no indice um arquivo novo (ou devolve o que ja existe). */
  public static Item inclui(Map<String, Item> m, String arquivo, boolean carregado) {
    Item i = m.get(arquivo);
    if (i == null) {
      i = new Item(maior(m) + 1, carregado, arquivo);
      m.put(arquivo, i);
    } else if (carregado) {
      i.carregado = true;
    }
    return i;
  }

  /**
   * Como inclui, mas sem passar do numero maximo: so quando nao sobra numero novo, toma o de um arquivo que nao esta
   * mais na pasta. null = cheio.
   */
  public static Item incluiAte(Map<String, Item> m, String arquivo, boolean carregado, java.util.Set<String> naPasta, int maximo) {
    Item ja = m.get(arquivo);
    if (ja != null && ja.n > maximo) { m.remove(arquivo); carregado |= ja.carregado; ja = null; }   // numero fora da faixa
    if (ja != null || maior(m) < maximo) return inclui(m, arquivo, carregado);
    for (Item velho : new ArrayList<>(m.values())) {
      if (naPasta.contains(velho.arquivo) || velho.n > maximo) continue;
      m.remove(velho.arquivo);
      Item i = new Item(velho.n, carregado, arquivo);
      m.put(arquivo, i);
      return i;
    }
    return null;
  }

  /** Como presentes, sem passar do numero maximo: quem nao couber fica de fora. */
  public static List<Item> presentes(Map<String, Item> m, String[] arquivos, int maximo) {
    String[] a = arquivos.clone();
    Arrays.sort(a);
    java.util.Set<String> naPasta = new java.util.HashSet<>(Arrays.asList(a));
    List<Item> l = new ArrayList<>();
    for (String nome : a) {
      Item i = incluiAte(m, nome, false, naPasta, maximo);
      if (i != null) l.add(i);
    }
    java.util.Collections.sort(l, new java.util.Comparator<Item>() {
      @Override public int compare(Item x, Item y) { return x.n - y.n; }
    });
    return l;
  }

  /** Os arquivos que estao na pasta, com o numero de cada um, na ordem da faixa (por numero). */
  public static List<Item> presentes(Map<String, Item> m, String[] arquivos) {
    String[] a = arquivos.clone();
    Arrays.sort(a);   // arquivos ainda sem numero entram em ordem de nome
    List<Item> l = new ArrayList<>();
    for (String nome : a) l.add(inclui(m, nome, false));
    java.util.Collections.sort(l, new java.util.Comparator<Item>() {
      @Override public int compare(Item x, Item y) { return x.n - y.n; }
    });
    return l;
  }
}
