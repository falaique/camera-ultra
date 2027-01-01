package br.clone;

/** Decisoes da fila de fundo do bracketing. Sem Android: testadas no PC. */
public final class BktFila {
  private BktFila() {}

  /** HDR esperando ou em fusao, no maximo (cada um guarda copias de 25 MB por quadro). */
  static final int MAX_HDR = 3;
  /** Quadros RAW que o ImageReader empresta ao mesmo tempo. */
  static final int MAX_IMAGENS = 12;

  /**
   * null = pode disparar; senao, o aviso. presos = quadros do leitor ainda nao gravados; hdr = series com HDR
   * pendente. filaLigada = false volta ao comportamento antigo: um disparo por vez, do inicio ao fim.
   */
  public static String motivo(boolean filaLigada, int presos, int hdr, int quadros, boolean juntar) {
    if (!filaLigada) return presos > 0 || hdr > 0 ? "Ainda processando o disparo anterior" : null;
    if (presos + quadros > MAX_IMAGENS) return "Salvando… aguarde um instante";
    if (juntar && hdr >= MAX_HDR) return hdr + " HDR na fila: aguarde";
    return null;
  }

  /** base = data e hora ate o segundo; anterior = ultimo nome usado. Nunca repete. */
  public static String nome(String base, String anterior) {
    if (anterior == null) return base;
    if (anterior.equals(base)) return base + "_2";
    if (anterior.startsWith(base + "_")) return base + "_" + (Integer.parseInt(anterior.substring(base.length() + 1)) + 1);
    return base;
  }

  /** Um disparo, do ponto de vista da gravacao (contadores usados so na thread de gravacao). */
  public static final class Serie {
    final String nome;
    final int total;
    final boolean juntar, semEspaco;
    int salvos, copias;

    public Serie(String nome, int total, boolean juntar, boolean semEspaco) {
      this.nome = nome;
      this.total = total;
      this.juntar = juntar;
      this.semEspaco = semEspaco;
    }

    public void quadro(boolean salvo, boolean copia) {
      if (salvo) salvos++;
      if (copia) copias++;
    }

    public boolean funde() { return juntar && total >= 2 && salvos == total && copias == total; }

    /** Aviso do fim da gravacao, quando nao ha fusao a fazer. */
    public String aviso() {
      if (salvos != total) return "Salvos " + salvos + " de " + total + " DNG" + (semEspaco ? "; sem HDR: pouco espaço" : "");
      if (juntar) return salvos + " DNG salvos; o HDR falhou";
      return salvos + " DNG salvos em DCIM/Camera" + (semEspaco ? "; sem HDR: pouco espaço" : "");
    }
  }

  /** Desiste da juncao so se a serie ainda esta copiando. Ja na fila da fusao, DNG e "So JPG" continuam valendo. */
  public static boolean desiste(String nome, java.util.Set<String> pendentes, java.util.Map<String, ?> dngs, java.util.Set<String> soJpg) {
    if (nome == null || !pendentes.remove(nome)) return false;
    dngs.remove(nome);
    soJpg.remove(nome);
    return true;
  }
}
