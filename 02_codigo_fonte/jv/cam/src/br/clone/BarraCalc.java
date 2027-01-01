package br.clone;

/** Regras puras da barra de cima editavel. */
public final class BarraCalc {
  private BarraCalc() {}

  public static final int MAX_POR_FILEIRA = 8;
  public static final int MAX_TOTAL = 16;

  /** Nome do icone sem a camera e sem o sufixo; null = espaco vazio ou divisoria. */
  public static String chave(String item) {
    if (item == null || item.startsWith("EMPTY") || item.contains("DIVIDER")) return null;
    String s = item.startsWith("BACK_") ? item.substring(5) : item.startsWith("FRONT_") ? item.substring(6) : item;
    return s.endsWith("_MENU") ? s.substring(0, s.length() - 5) : s;
  }

  /** A lista de escondidos com o "ocultar interface" junto (padrao de fabrica e migracao). */
  public static String comOlho(String ocultos) {
    if (oculto("display_off_button", ocultos)) return ocultos;
    return ocultos == null || ocultos.length() == 0 ? "display_off_button" : ocultos + ",display_off_button";
  }

  public static boolean oculto(String item, String ocultos) {
    String c = chave(item);
    return c != null && ocultos != null && ("," + ocultos + ",").contains("," + c + ",");
  }

  /** Escondidos do modo: a lista propria; sem ela ainda, herda a geral de antes da separacao por modo. */
  public static String doModo(Object propria, String geral) {
    return propria != null ? String.valueOf(propria) : geral == null ? "" : geral;
  }

  /** Escondidos a gravar no modo: os listados no editor e nao marcados, mais os antigos que o editor nao mostrou. */
  public static String salvar(String antes, java.util.List<String> listados, java.util.List<String> marcados) {
    java.util.LinkedHashSet<String> r = new java.util.LinkedHashSet<String>();
    for (String c : (antes == null ? "" : antes).split(",")) if (c.length() > 0 && !listados.contains(c)) r.add(c);
    for (String c : listados) if (!marcados.contains(c)) r.add(c);
    StringBuilder s = new StringBuilder();
    for (String c : r) s.append(s.length() == 0 ? "" : ",").append(c);
    return s.toString();
  }

  /** A barra tem lugar para Configuracoes (obrigatorio)? Nunca gravando; nos modos de video (1, 12, 36) so na lista
   *  completa (as de gravando nao tem resolucao nem duracao). */
  public static boolean comEngrenagem(String itens, int modo, boolean gravando) {
    if (gravando) return false;
    if (itens.contains("RESOLUTION_MENU") || itens.contains("HYPERLAPSE_DURATION_MENU")) return true;
    if (modo == 1 || modo == 12 || modo == 36) return false;
    return itens.contains("_FLASH_MENU") || itens.contains("_TIMER_MENU") || itens.contains("_RATIO_MENU") || itens.contains("TORCH_MENU");
  }

  public static boolean podeAdicionar(int qtdAtual) {
    return qtdAtual >= 0 && qtdAtual < MAX_TOTAL;
  }

  public static int fileira(int indice) {
    return indice <= 0 ? 0 : indice / MAX_POR_FILEIRA;
  }

  public static int coluna(int indice) {
    return indice <= 0 ? 0 : indice % MAX_POR_FILEIRA;
  }

  public static int quantasFileiras(int total) {
    return total <= 0 ? 0 : (total + MAX_POR_FILEIRA - 1) / MAX_POR_FILEIRA;
  }

  /** Chave correspondente em Configuracoes -> Indicadores na barra (CameraSettingProvider), se houver. */
  public static String ajusteDe(String chave) {
    if (chave == null || chave.length() == 0) return null;
    String c = chave.toUpperCase(java.util.Locale.ROOT);
    if (c.contains("TORCH") || (c.contains("VIDEO") && c.contains("FLASH"))) return "customize_indicators_video_flash";
    if (c.contains("FLASH")) return "customize_indicators_photo_flash";
    if (c.contains("TIMER")) return "customize_indicators_photo_timer";
    if (c.contains("RATIO")) return "customize_indicators_photo_ratio";
    if (c.contains("FILTER")) return "customize_indicators_photo_filter";
    if (c.contains("MOTION_PHOTO")) return "customize_indicators_photo_motion_photo";
    if (c.contains("AUTO_FRAMING")) return "customize_indicators_video_auto_framing";
    if (c.contains("FACE")) return "customize_indicators_photo_face";
    if (c.contains("RESOLUTION")) return "customize_indicators_video_resolution";
    if (c.contains("EXPOSURE")) return "customize_indicators_video_exposure_value";
    return null;
  }

  private static final String[][] NOMES = {
    {"LAUNCH_SETTING_ACTIVITY", "Configurações"}, {"CLONE_BRILHO", "Brilho máximo"}, {"CLONE_GRADE", "Grades e guias"},
    {"CLONE_BARRAPRO", "Barra Pro"}, {"FLASH", "Flash"}, {"TORCH", "Lanterna"}, {"TIMER", "Temporizador"}, {"RATIO", "Proporção"},
    {"RESOLUTION", "Resolução"}, {"MOTION_PHOTO", "Foto em movimento"}, {"FILTER", "Filtros"}, {"EXPOSURE", "Exposição"},
    {"PICTURE_FORMAT", "RAW"}, {"COLOR_TUNE", "Cor (tom)"}, {"AUDIO", "Microfone"}, {"METERING", "Medição"}, {"MACRO", "Macro"},
    {"AEB", "Bracketing (AEB)"}, {"LOG", "Log"}, {"STABIL", "Estabilização"}, {"display_off_button", "Ocultar controles"},
    {"preset_button", "Ajustes do Pro"}, {"GRADE_BOTAO", "Botão de grades"}, {"BRILHO_BOTAO", "Brilho máximo"},
    {"PICTURE_SIZE_TOGGLE", "Resolução da foto"}};

  public static String nome(String chave) {
    for (String[] n : NOMES) if (chave.contains(n[0])) return n[1];
    String s = chave.replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
    return Character.toUpperCase(s.charAt(0)) + s.substring(1);
  }
}
