package br.clone;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.util.Log;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreference;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.WeakHashMap;

/**
 * Aviso 70 (fix214): une "Mais ajustes" dentro da tela nativa de Configuracoes da camera (sc/p1),
 * por tema, sem linha "Mais ajustes" separada. debug.clone.umatela=0 volta ao menu separado.
 *
 * Gancho minimo no fim de sc/p1.onResume(), depois de a Samsung configurar as linhas dela:
 * cria as categorias/itens proprios uma unica vez por PreferenceScreen e, a cada onResume ou
 * mudanca, atualiza valores, visibilidade, cores de resumo e listeners (evitando sobrescrita).
 */
public final class UmaTela {
  private static final WeakHashMap<PreferenceScreen, WeakReference<UmaTela>> INST = new WeakHashMap<PreferenceScreen, WeakReference<UmaTela>>();

  private final Activity act;
  private final PreferenceScreen screen;
  private final ArrayList<Runnable> atualizadores = new ArrayList<Runnable>();
  private final ArrayList<PreferenceCategory> categoriasProprias = new ArrayList<PreferenceCategory>();
  private Bundle todos = new Bundle();
  private int seq = 0;

  private UmaTela(Activity act, PreferenceScreen screen) {
    this.act = act;
    this.screen = screen;
  }

  public static void aplicar(Object frag) {
    if (Fx.prop("debug.clone.umatela", 1f) == 0f) return;
    if (!(frag instanceof PreferenceFragmentCompat)) return;
    try {
      PreferenceFragmentCompat pf = (PreferenceFragmentCompat) frag;
      Activity a = pf.getActivity();
      PreferenceScreen sc = pf.getPreferenceScreen();
      if (a == null || sc == null) return;
      WeakReference<UmaTela> ref = INST.get(sc);
      UmaTela u = ref == null ? null : ref.get();
      if (u == null) {
        u = new UmaTela(a, sc);
        INST.put(sc, new WeakReference<UmaTela>(u));
        u.construir();
      }
      u.esconderMaisAjustes();
      u.atualizar();
    } catch (Throwable t) {
      Log.i("CloneFix", "umatela: " + t);
    }
  }

  private void esconderMaisAjustes() {
    Preference item = screen.findPreference("camera_assistant");
    if (item != null) item.setVisible(false);
    Preference cat = screen.findPreference("dep_camera_assistant");
    if (cat != null) cat.setVisible(false);
  }

  private void construir() {
    carrega();
    screen.setOrderingAsAdded(false);
    ordenarNativas();

    PreferenceCategory fotos = categoriaExistente("dep_pictures", "Fotos", 200);
    PreferenceCategory videos = categoriaExistente("dep_videos", "Vídeos", 300);
    PreferenceCategory geral = categoriaExistente("dep_useful_features", "Geral", 1000);

    // ---- Foto (unido a categoria nativa Fotos) ----
    swFotoHdr(fotos);
    swLocal(fotos, Fx.CHAVE_LUA, "Noturno automático no Foto", "Mostra o ícone de lua em pouca luz usando o empilhamento do Noturno", true, false);
    listaLocal(fotos, Fx.CHAVE_NOITE_PERFIL, "Perfil do Noturno",
        new int[] { 0, 1, 2, 3 },
        new String[] { "Padrão", "Noite clara", "Contrastado", "Natural" });
    lista(fotos, "soften_picture_v2", "Suavização de fotos", new String[] { "0", "2", "1" }, new String[] { "Desativada", "Média", "Alta" });
    tela(fotos, "Ruído e nitidez das fotos", null, "br.clone.Tune", "foto");
    sw(fotos, "distortion_correction", "Correção de distorção", null, false);
    sw(fotos, "adaptive_pixel", "Pixel adaptável", "Menos ruído em pouca luz nas fotos de 50 e 200 MP, que ainda não voltaram a este app", false);
    lista(fotos, "minimum_shutter_speed", "Velocidade mínima do obturador",
        new String[] { "0", "1", "2", "6", "3", "4", "7", "8", "9" },
        new String[] { "Automático", "1/1000", "1/500", "1/250", "1/120", "1/30", "1/15", "1/8", "1/4" });
    lista(fotos, "maximum_iso", "ISO máximo",
        new String[] { "0", "1", "2", "3", "4", "5", "6", "7", "8" },
        new String[] { "Sem limite", "50", "100", "200", "400", "800", "1600", "3200", "6400" });
    sw(fotos, "customize_indicators_photo_white_balance", "Controle de balanço de branco no Foto", null, false);
    sw(fotos, "customize_indicators_photo_exposure_value", "Controle de exposição no Foto", null, false);

    // ---- Video (unido a categoria nativa Videos) ----
    taxaDeBits(videos);
    sw(videos, "optical_image_stabilization", "Estabilização óptica (OIS)", null, false);
    lista(videos, "video_softening", "Suavização de vídeos", new String[] { "0", "2", "1" }, new String[] { "Desativada", "Média", "Alta" });
    tela(videos, "Ruído e nitidez dos vídeos", null, "br.clone.Tune", "video");
    swLocal(videos, PerfilCor.CHAVE_VIDEO, "Preto e branco no vídeo (experimental)", "O balanço de branco fica fixo. Na foto, escolha na faixa de filtros", false, false);
    sw(videos, "recording_audio_monitoring", "Monitoramento de áudio no fone", null, false);
    sw(videos, "usb_storage", "Salvar vídeos no armazenamento externo", null, false);
    sw(videos, "recording_8k_when_mirroring", "Gravação 8K ao espelhar", null, false);
    if (Fx.prop("debug.clone.cap3d", 0f) != 0f) sw(videos, "stereo_capture", "Captura 3D", null, false);

    // ---- Durante a gravacao ----
    PreferenceCategory grav = novaCategoria("ut_cat_gravacao", "Durante a gravação", 350);
    swLocal(grav, Fx.CHAVE_TRAVA_WB, "Travar o balanço de branco", null, true, false);
    swLocal(grav, Gravando.BORDA, "Borda vermelha", null, true, false);
    swLocal(grav, Gravando.RESTA, "Tempo restante no visor", null, true, false);
    lista(grav, "recording_inactivity_timer", "Escurecer a tela",
        new String[] { "0", "60", "120", "300", "600" },
        new String[] { "Nunca", "1 minuto", "2 minutos", "5 minutos", "10 minutos" });
    naoPerturbe(grav);

    // ---- Zoom e lentes ----
    PreferenceCategory zoom = novaCategoria("ut_cat_zoom", "Zoom e lentes", 400);
    swLocal(zoom, "clone_visor_lente", "Visor de lente", "Abertura, distância focal e tipo de zoom perto do histograma", true, false);
    Ajustes.rotuloZoomAntigo();
    listaLocal(zoom, "clone_zoom_rotulo", "Rótulos da barra de zoom", new int[] { 1, 2, 3 },
        new String[] { "X (0,6x, 1x, 3x)", "Milímetros (13, 23, 69 mm)", "Híbrido (X; mm ao tocar)" });
    int[] focais = { 0, 600, 1000, 1220, 1530, 2000, 3000, 5000, 10000 };
    String[] rotFocais = { "Como ficou", "13 mm (0,6x)", "23 mm (1x)", "28 mm (1,2x)", "35 mm (1,5x)", "46 mm (2x)", "69 mm (3x)", "115 mm (5x)", "230 mm (10x)" };
    listaLocal(zoom, Fx.CHAVE_ZOOM_ABRIR, "Distância focal padrão (Foto)", focais, rotFocais);
    listaLocal(zoom, Fx.CHAVE_ZOOM_ABRIR_VIDEO, "Distância focal padrão (Vídeo)", focais, rotFocais);
    listaLocal(zoom, Fx.CHAVE_ZOOM_ABRIR_FRENTE, "Distância focal padrão (Frontal)",
        new int[] { 0, 1000, 1220, 1400 },
        new String[] { "Como ficou", "25 mm (1x)", "30 mm (1,2x)", "35 mm (1,4x)" });
    swLocal(zoom, "clone_fusion_cam", "Fusion Cam",
        "Um botão para várias focais: tocar de novo no escolhido alterna 23, 28 e 35 mm (13/16/18, 115/230 e, na frontal, 25/30/35)", false, false);
    swLocal(zoom, "clone_estilingue", "Camera UltraFusion", "Um botão de zoom no lugar da barra: arraste, veja a moldura e solte (sem RAW)", false, false);
    {
      Preference escolha = new Preference(act);
      estiloBase(escolha, "clone_focais");
      escolha.setTitle("Distâncias focais do UltraFusion");
      escolha.setSummary("Ligar, desligar ou acrescentar milimetragens");
      escolha.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
        @Override public boolean onPreferenceClick(Preference x) { Focais.escolher(act); return true; }
      });
      zoom.addPreference(escolha);
    }
    if (Fx.prop("debug.clone.menuzoom", 1f) != 0f) {
      tela(zoom, "Otimizar zoom digital", "Reforço do app e processamento da câmera", "br.clone.Ajustes", "zoom");
    } else {
      swLocal(zoom, "clone_zoomforte", "Reforço no zoom", "Acima de 3x, a foto ganha contraste, cor e nitidez, cada vez mais até 30x (só JPG/HEIF de 8 bits)", true, false);
      sw(zoom, "digital_zoom_upscale", "Processamento da câmera no zoom (IA)", null, false);
    }
    sw(zoom, "auto_lens_switching", "Troca automática de lentes", null, false);
    lista(zoom, "auto_zoom_style", "Zoom automático no modo Flex", new String[] { "0", "1" }, new String[] { "Zoom no centro", "Zoom nas pessoas" });

    // ---- Atalhos de zoom ----
    PreferenceCategory atalhos = novaCategoria("ut_cat_atalhos", "Atalhos de zoom", 450);
    sw(atalhos, "zoom_x1_5", "1,5x", null, false);
    sw(atalhos, "zoom_x2", "2x", null, false);
    sw(atalhos, "ai_zoom_x2", "2x com IA", null, false);
    sw(atalhos, "crop_zoom_x2", "2x de recorte", null, false);
    sw(atalhos, "crop_zoom_x10", "10x", null, false);
    sw(atalhos, "zoom_x100", "100x", null, false);

    // ---- Foco ----
    PreferenceCategory foco = novaCategoria("ut_cat_foco", "Foco", 500);
    toqueVideo(foco);
    lista(foco, "touch_af_ae_in_pro_video_mode", "Toque no Vídeo Pro, gravando", new String[] { "0", "1" }, new String[] { "Foco e exposição", "Só foco" });
    sw(foco, "focus_priority_mode", "Priorizar foco sobre velocidade", null, false);
    sw(foco, "focus_peaking_always_on", "Pico de foco sempre ligado", null, false);
    lista(foco, "focus_peaking_color", "Cor do pico de foco", new String[] { "0", "1", "2", "3", "4" }, new String[] { "Verde", "Vermelho", "Amarelo", "Azul", "Branco" });
    lista(foco, "focus_peaking_intensity", "Espessura do pico de foco", new String[] { "0", "1", "2" }, new String[] { "Fina", "Média", "Espessa" });
    String[] passos = { "-2", "-1", "0", "1", "2" };
    String[] rapidez = { "Muito lenta", "Lenta", "Padrão", "Rápida", "Muito rápida" };
    String[] nivel = { "Muito baixa", "Baixa", "Padrão", "Alta", "Muito alta" };
    lista(foco, "af_transition_speed_photo", "Velocidade do foco automático (fotos)", passos, rapidez);
    lista(foco, "af_shift_sensitivity_photo", "Sensibilidade do foco automático (fotos)", passos, nivel);
    lista(foco, "af_transition_speed_video", "Velocidade do foco automático (vídeos)", passos, rapidez);
    lista(foco, "af_shift_sensitivity_video", "Sensibilidade do foco automático (vídeos)", passos, nivel);

    // ---- Disparo ----
    PreferenceCategory disp = novaCategoria("ut_cat_disparo", "Disparo", 550);
    swLocal(disp, "clone_mudo", "Disparo silencioso", "Cala som do obturador, início/fim de vídeo e avisos da foto em movimento", false, false);
    sw(disp, "capture_when_pressed", "Fotografar ao encostar no botão", null, false);
    sw(disp, "quick_take", "Gravar vídeo no modo Foto (segurar)", null, false);
    lista(disp, "swipe_shutter_button_to", "Arrastar o botão até a borda", new String[] { "1", "2" }, new String[] { "Fotos contínuas", "Criar GIF" });
    lista(disp, "timer_shot_count", "Temporizador: número de fotos", new String[] { "1", "3", "5", "7" }, new String[] { "1", "3", "5", "7" });
    lista(disp, "timer_shot_interval", "Temporizador: intervalo",
        new String[] { "1000", "1500", "2000", "2500", "3000" },
        new String[] { "1 s", "1,5 s", "2 s", "2,5 s", "3 s" });
    tela(disp, "Frases dos comandos de voz", "Ligue o comando de voz em Métodos de disparo", "br.clone.Ocultos", "voz");

    // ---- Camera frontal ----
    PreferenceCategory front = novaCategoria("ut_cat_frontal", "Câmera frontal", 600);
    sw(front, "mirror_view", "Visão espelhada", null, true);
    swDependente(front, "mirror_from_quick_launch", "Espelhar também na abertura rápida", "mirror_view");
    swDependente(front, "mirror_from_lock_screen", "Espelhar também na tela de bloqueio", "mirror_view");

    // ---- Foto em movimento ----
    PreferenceCategory mov = novaCategoria("ut_cat_movimento", "Foto em movimento", 650);
    avisoMovimentoOculto(mov);
    listaMs(mov, "clone_mp_antes", "Antes do clique");
    listaMs(mov, "clone_mp_depois", "Depois do clique");

    // ---- Filtros e LUTs ----
    PreferenceCategory luts = novaCategoria("ut_cat_luts", "Filtros e LUTs", 700);
    acaoDireta(luts, "Carregar LUT",
        "Arquivos .cube (ou imagem HALD) do celular; entram no fim da faixa de filtros. Para remover, segure a miniatura do LUT",
        new Runnable() { @Override public void run() { FaixaLut.escolhe(act); } });

    // ---- Modos ----
    PreferenceCategory modos = novaCategoria("ut_cat_modos", "Modos", 750);
    tela(modos, "Ícones e modos visíveis", null, "br.clone.Ocultos", null);
    if (Fx.prop("debug.clone.indicadores", 1f) != 0f) {
      tela(modos, "Indicadores na barra", "Quais botões ficam sempre na barra superior", "br.clone.Ajustes", "indicadores");
      tela(modos, "Predefinições do Pro", "Salvar, renomear e apagar", "br.clone.Ajustes", "predefinicoes");
    }
    sw(modos, "night_mode", "Noturno", null, false);
    sw(modos, "dual_recording_mode", "Gravação múltipla", null, false);
    swLocal(modos, Fx.CHAVE_LENTES_DUAL, "Simultânea: lentes ao vivo no seletor (teste)",
        "Usa a 0,6x e a frontal enquanto o seletor está aberto; a tela pisca ao abrir e fechar", false, false);
    sw(modos, "directors_view_mode", "Visão do diretor", null, false);
    sw(modos, "pro_mode_presets", "Mostrar predefinições no modo Pro", null, false);

    // ---- Manter definicoes (chaves nativas Samsung de settings_to_keep.xml) ----
    if (Fx.prop("debug.clone.manter", 1f) != 0f) {
      PreferenceCategory manter = novaCategoria("ut_cat_manter", "Manter definições", 775);
      sw(manter, "keep_camera_mode", "Modo da câmera", "Começar no último modo usado", false);
      sw(manter, "keep_exposure_value", "Valor de exposição (EV)", "Manter o ajuste de brilho", false);
      sw(manter, "keep_filters", "Filtros", "Manter o último filtro escolhido", false);
      sw(manter, "keep_high_picture_resolution", "Alta resolução", "Manter 50/200 MP ao reabrir", false);
      sw(manter, "keep_selfie_angle", "Ângulo da selfie", "Manter o enquadramento da frontal", false);
      sw(manter, "keep_portrait_zoom", "Zoom do Retrato", "Manter a lente usada no Retrato", false);
      sw(manter, "keep_super_steady", "Superestabilização", "Manter ativada no Vídeo", false);
      swLocal(manter, Fx.CHAVE_MANTER_NOITE, "Perfil do Noturno", "Manter o perfil escolhido ao reabrir", true, false);
      swLocal(manter, Fx.CHAVE_MANTER_RAW, "RAW", "Manter RAW ligado ao reabrir", true, false);
      swLocal(manter, Fx.CHAVE_MANTER_MOVIMENTO, "Foto em movimento", "Manter ligada ao reabrir", true, false);
    }

    // ---- Tela ----
    PreferenceCategory telaCat = novaCategoria("ut_cat_tela", "Tela", 800);
    swLocal(telaCat, Brilho.CHAVE, "Brilho máximo da tela na câmera", null, false, false);
    sw(telaCat, "clean_hdmi", "Limpar a visualização em telas HDMI", null, false);

    // ---- Vibracao ----
    PreferenceCategory vib = novaCategoria("ut_cat_vibracao", "Vibração", 850);
    swLocal(vib, Vibra.GERAL, "Vibrações do app", "Desligado: a câmera não vibra em nada", true, true);
    for (String[] g : Vibra.GRUPOS) swVibraGrupo(vib, g[0], g[1]);

    // ---- Autor e direitos ----
    PreferenceCategory autor = novaCategoria("ut_cat_autor", "Autor e direitos", 900);
    campoTextoDialogo(autor, "clone_autor", "Autor");
    campoTextoDialogo(autor, "clone_direitos", "Direitos autorais");

    // ---- Acessorios de lente ----
    PreferenceCategory acess = novaCategoria("ut_cat_acessorios", "Acessórios de lente", 950);
    lista(acess, "dof_adapter", "Adaptador de profundidade de campo (DOF)", new String[] { "0", "1" }, new String[] { "Desativado", "Ativado" });
    lista(acess, "anamorphic_lens_type", "Lente anamórfica", new String[] { "0", "1", "2", "3" }, new String[] { "Desativada", "1,33x", "1,55x", "2x" });
    sw(acess, "tilta_wireless_lens_controller", "Controlador de lente sem fio TILTA", null, false);

    // ---- Geral (unido a categoria nativa Geral) ----
    sw(geral, "camera_timeout", "Fechar a câmera parada", null, true);
    listaDependente(geral, "inactivity_timer", "Tempo até fechar", "camera_timeout",
        new String[] { "60", "120", "300", "600" },
        new String[] { "1 minuto", "2 minutos", "5 minutos", "10 minutos" });

    // ---- Copia e restauracao ----
    PreferenceCategory copia = novaCategoria("ut_cat_copia", "Cópia e restauração", 1100);
    tela(copia, "Exportar ajustes", "Salva os ajustes desta câmera num arquivo que você escolhe", "br.clone.Ajustes", "exportar");
    tela(copia, "Importar ajustes", "Lê um arquivo exportado e troca os ajustes atuais", "br.clone.Ajustes", "restaurar");
    redefinirAvancados(copia);

    // ---- Camera Ultra Assistant (so se instalado) ----
    PreferenceCategory assist = novaCategoria("ut_cat_assistant", "Camera Ultra Assistant", 1150);
    linhaAssistant(assist);

    screen.sortPreferences();
    Log.i("CloneFix", "umatela: pronta (" + atualizadores.size() + " itens, " + todos.size() + " chaves do provider)");
  }

  private void ordenarNativas() {
    for (int i = 0; i < screen.getPreferenceCount(); i++) {
      Preference p = screen.getPreference(i);
      String k = p.getKey();
      if ("dep_intelligence".equals(k)) p.setOrder(100);
      else if ("dep_pictures".equals(k)) p.setOrder(200);
      else if ("dep_videos".equals(k)) p.setOrder(300);
      else if ("dep_useful_features".equals(k)) p.setOrder(1000);
      else if ("dep_camera_assistant".equals(k)) p.setOrder(1190);
      else if ("dep_features".equals(k)) p.setOrder(1200);
      else if ("dep_privacy".equals(k)) p.setOrder(1300);
      else if ("dep_etc".equals(k)) p.setOrder(1400);
      else if (k == null) p.setOrder(1500);
    }
  }

  private PreferenceCategory categoriaExistente(String chave, String tituloFallback, int ordem) {
    Preference p = screen.findPreference(chave);
    if (p instanceof PreferenceCategory) {
      p.setOrder(ordem);
      return (PreferenceCategory) p;
    }
    return novaCategoria("ut_cat_" + chave, tituloFallback, ordem);
  }

  private PreferenceCategory novaCategoria(String chave, String titulo, int ordem) {
    PreferenceCategory c = new PreferenceCategory(act);
    c.setKey(chave);
    c.setTitle(titulo);
    c.setPersistent(false);
    c.setIconSpaceReserved(false);
    c.setOrder(ordem);
    screen.addPreference(c);
    categoriasProprias.add(c);
    return c;
  }

  private void atualizar() {
    carrega();
    for (int i = 0; i < atualizadores.size(); i++) {
      try { atualizadores.get(i).run(); }
      catch (Throwable t) { Log.i("CloneFix", "umatela: atualiza " + t); }
    }
    for (int i = 0; i < categoriasProprias.size(); i++) {
      PreferenceCategory c = categoriasProprias.get(i);
      boolean tem = false;
      for (int j = 0; j < c.getPreferenceCount(); j++) {
        if (c.getPreference(j).isVisible()) { tem = true; break; }
      }
      c.setVisible(tem);
    }
  }

  // ---- cores de resumo (azul para valor escolhido, cinza discreto para descricao) ----
  private boolean escuro() { return (act.getResources().getConfiguration().uiMode & 0x30) == 0x20; }

  private int corValor() {
    int id = act.getResources().getIdentifier("summarycolor", "color", act.getPackageName());
    if (id != 0) {
      try { return act.getResources().getColor(id, act.getTheme()); } catch (Throwable ignored) {}
    }
    return escuro() ? 0xff598fff : 0xff0b5cd5;
  }

  private int corSubtitulo() { return escuro() ? 0xffa3a3a7 : 0xff75757a; }

  private void estiloBase(Preference p, String chave) {
    p.setKey("ut_" + (++seq) + "_" + chave);
    p.setPersistent(false);
    p.setIconSpaceReserved(false);
    p.setSingleLineTitle(false);
    p.setOrder(500 + seq);
  }

  private void resumoDescricao(Preference p, String texto) {
    p.setSummary(texto);
    if (texto != null) p.seslSetSummaryColor(corSubtitulo());
  }

  private void resumoValor(Preference p, String texto) {
    p.setSummary(texto);
    p.seslSetSummaryColor(corValor());
  }

  // ---- provider ----
  private void carrega() {
    try {
      Bundle b = act.getContentResolver().call(Uri.parse("content://" + Ajustes.AUT), "get", Integer.toString(0x1dcd8058), null);
      if (b != null) { todos = b; return; }
    } catch (Throwable t) { Log.i("CloneFix", "umatela: ler " + t); }
    todos = new Bundle();
  }

  private boolean ligadoOuAusente(String chave) { return !todos.containsKey(chave) || todos.getInt(chave) != 0; }

  private boolean grava(String chave, int v) {
    try {
      Bundle e = new Bundle();
      ArrayList<String> k = new ArrayList<String>();
      k.add(chave);
      e.putStringArrayList("SettingKeys", k);
      e.putInt(chave, v);
      act.getContentResolver().call(Uri.parse("content://" + Ajustes.AUT), "set", null, e);
      carrega();
      Log.i("CloneFix", "umatela: " + chave + " = " + v + " (lido " + todos.getInt(chave, -1) + ")");
      if (todos.containsKey(chave) && todos.getInt(chave) != v) {
        avisa("A câmera não aceitou essa mudança");
        return false;
      }
      return true;
    } catch (Throwable t) {
      Log.i("CloneFix", "umatela: gravar " + chave + " " + t);
      return false;
    }
  }

  private void avisa(String s) { Toast.makeText(act, s, Toast.LENGTH_LONG).show(); }

  // ---- construtores de linhas ----
  private void swFotoHdr(PreferenceCategory cat) {
    final SwitchPreference p = new SwitchPreference(act);
    estiloBase(p, "auto_hdr");
    p.setTitle("HDR automático");
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        Preference nat = screen.findPreference("hdr_enabled");
        boolean tem = todos.containsKey("auto_hdr") && (nat == null || !nat.isVisible());
        p.setVisible(tem);
        if (!tem) return;
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(null);
        p.setChecked(todos.getInt("auto_hdr") != 0);
        p.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
          @Override public boolean onPreferenceChange(Preference pref, Object nv) {
            boolean on = Boolean.TRUE.equals(nv);
            if (!grava("auto_hdr", on ? 1 : 0)) { atualizar(); return false; }
            return true;
          }
        });
      }
    });
  }

  private void sw(PreferenceCategory cat, final String chave, String titulo, final String resumo, final boolean atualizaTudo) {
    final SwitchPreference p = new SwitchPreference(act);
    estiloBase(p, chave);
    p.setTitle(titulo);
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        boolean tem = todos.containsKey(chave);
        p.setVisible(tem);
        if (!tem) return;
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(null);
        resumoDescricao(p, resumo);
        p.setChecked(todos.getInt(chave) != 0);
        p.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
          @Override public boolean onPreferenceChange(Preference pref, Object nv) {
            boolean on = Boolean.TRUE.equals(nv);
            boolean ok = grava(chave, on ? 1 : 0);
            if (!ok || atualizaTudo) atualizar();
            return ok;
          }
        });
      }
    });
  }

  private void swDependente(PreferenceCategory cat, final String chave, String titulo, final String pai) {
    final SwitchPreference p = new SwitchPreference(act);
    estiloBase(p, chave);
    p.setTitle(titulo);
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        boolean tem = todos.containsKey(chave) && ligadoOuAusente(pai);
        p.setVisible(tem);
        if (!tem) return;
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(null);
        p.setChecked(todos.getInt(chave) != 0);
        p.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
          @Override public boolean onPreferenceChange(Preference pref, Object nv) {
            boolean on = Boolean.TRUE.equals(nv);
            if (!grava(chave, on ? 1 : 0)) { atualizar(); return false; }
            return true;
          }
        });
      }
    });
  }

  private void swLocal(PreferenceCategory cat, final String chave, String titulo, final String resumo, final boolean padrao, final boolean atualizaTudo) {
    final SwitchPreference p = new SwitchPreference(act);
    estiloBase(p, chave);
    p.setTitle(titulo);
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        final SharedPreferences sp = Fx.prefs();
        boolean tem = sp != null;
        p.setVisible(tem);
        if (!tem) return;
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(null);
        resumoDescricao(p, resumo);
        p.setChecked(Pref.ligado(sp, chave, padrao));
        p.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
          @Override public boolean onPreferenceChange(Preference pref, Object nv) {
            Pref.grava(sp, chave, Boolean.TRUE.equals(nv), padrao);
            if (atualizaTudo) atualizar();
            return true;
          }
        });
      }
    });
  }

  private void swVibraGrupo(PreferenceCategory cat, final String chave, String titulo) {
    final SwitchPreference p = new SwitchPreference(act);
    estiloBase(p, chave);
    p.setTitle(titulo);
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        final SharedPreferences sp = Fx.prefs();
        boolean tem = sp != null && Pref.ligado(sp, Vibra.GERAL, true);
        p.setVisible(tem);
        if (!tem) return;
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(null);
        p.setChecked(Pref.ligado(sp, chave, true));
        p.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
          @Override public boolean onPreferenceChange(Preference pref, Object nv) {
            Pref.grava(sp, chave, Boolean.TRUE.equals(nv), true);
            return true;
          }
        });
      }
    });
  }

  private void naoPerturbe(PreferenceCategory cat) {
    final SwitchPreference p = new SwitchPreference(act);
    estiloBase(p, Gravando.SILENCIO);
    p.setTitle("Não perturbe ao gravar");
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        final SharedPreferences sp = Fx.prefs();
        boolean tem = sp != null;
        p.setVisible(tem);
        if (!tem) return;
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(null);
        resumoDescricao(p, "Só alarmes tocam enquanto grava");
        boolean on = Pref.ligado(sp, Gravando.SILENCIO, false);
        NotificationManager m = Gravando.avisos(act);
        if (on && m != null && !m.isNotificationPolicyAccessGranted()) on = false;
        p.setChecked(on);
        p.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
          @Override public boolean onPreferenceChange(Preference pref, Object nv) {
            boolean novo = Boolean.TRUE.equals(nv);
            Pref.grava(sp, Gravando.SILENCIO, novo, false);
            NotificationManager nm = Gravando.avisos(act);
            if (novo && nm != null && !nm.isNotificationPolicyAccessGranted()) {
              avisa("Libere o Não perturbe para a Camera Ultra e volte");
              try { act.startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)); }
              catch (Throwable t) { Log.i("CloneFix", "umatela: nao perturbe " + t); }
            }
            return true;
          }
        });
      }
    });
  }

  private void lista(PreferenceCategory cat, final String chave, final String titulo, final String[] vs, final String[] rs) {
    listaInterna(cat, chave, titulo, null, vs, rs);
  }

  private void listaDependente(PreferenceCategory cat, final String chave, final String titulo, final String pai, final String[] vs, final String[] rs) {
    listaInterna(cat, chave, titulo, pai, vs, rs);
  }

  private void listaInterna(PreferenceCategory cat, final String chave, final String titulo, final String pai, final String[] vs, final String[] rs) {
    final Preference p = new Preference(act);
    estiloBase(p, chave);
    p.setTitle(titulo);
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        boolean tem = todos.containsKey(chave) && (pai == null || ligadoOuAusente(pai));
        p.setVisible(tem);
        if (!tem) return;
        final int v = todos.getInt(chave);
        int idx = -1;
        for (int i = 0; i < vs.length; i++) if (Integer.parseInt(vs[i]) == v) idx = i;
        final int atual = idx;
        resumoValor(p, atual < 0 ? "valor " + v : rs[atual]);
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
          @Override public boolean onPreferenceClick(Preference pref) {
            new AlertDialog.Builder(act).setTitle(titulo)
                .setSingleChoiceItems(rs, atual, new DialogInterface.OnClickListener() {
                  @Override public void onClick(DialogInterface d, int i) {
                    grava(chave, Integer.parseInt(vs[i]));
                    d.dismiss();
                    atualizar();
                  }
                }).setNegativeButton("Cancelar", null).show();
            return true;
          }
        });
      }
    });
  }

  private void listaLocal(PreferenceCategory cat, final String chave, final String titulo, final int[] vs, final String[] rs) {
    final Preference p = new Preference(act);
    estiloBase(p, chave);
    p.setTitle(titulo);
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        final SharedPreferences sp = Fx.prefs();
        boolean tem = sp != null;
        p.setVisible(tem);
        if (!tem) return;
        int idx = 0;
        String saved = String.valueOf(sp.getAll().get(chave));
        for (int i = 0; i < vs.length; i++) if (String.valueOf(vs[i]).equals(saved)) idx = i;
        final int atual = idx;
        resumoValor(p, rs[atual]);
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
          @Override public boolean onPreferenceClick(Preference pref) {
            new AlertDialog.Builder(act).setTitle(titulo)
                .setSingleChoiceItems(rs, atual, new DialogInterface.OnClickListener() {
                  @Override public void onClick(DialogInterface d, int i) {
                    if (vs[i] == 0) sp.edit().remove(chave).apply();
                    else sp.edit().putString(chave, String.valueOf(vs[i])).apply();
                    d.dismiss();
                    atualizar();
                  }
                }).setNegativeButton("Cancelar", null).show();
            return true;
          }
        });
      }
    });
  }

  private void taxaDeBits(PreferenceCategory cat) {
    final Preference p = new Preference(act);
    estiloBase(p, "clone_vbr_nivel");
    p.setTitle("Taxa de bits do vídeo");
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        final SharedPreferences sp = Fx.prefs();
        final Integer alta = sp == null ? null : Fx.ajusteApp("HIGH_BITRATE_VIDEO");
        boolean tem = alta != null;
        p.setVisible(tem);
        if (!tem) return;
        int nivel = Fx.vbrEfetivo(Fx.vbrNivel(sp), alta.intValue() == 1);
        final int[] vs = { 1, 2, 0, 4, 5 };
        final String[] rs = { "Baixa", "Média", "Padrão", "Alta", "Máxima" };
        long base = Ajustes.taxaDaResolucao(false), cima = Ajustes.taxaDaResolucao(true);
        int idx = 2;
        for (int i = 0; i < vs.length; i++) {
          if (vs[i] == nivel) idx = i;
          long b = vs[i] >= 4 ? cima : base;
          if (b > 0) rs[i] += " · " + Math.round(Fx.vbrDoNivel(b, vs[i]) / 1000000.0) + " Mbps";
        }
        final int atual = idx;
        resumoValor(p, rs[atual]);
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
          @Override public boolean onPreferenceClick(Preference pref) {
            new AlertDialog.Builder(act).setTitle("Taxa de bits do vídeo")
                .setSingleChoiceItems(rs, atual, new DialogInterface.OnClickListener() {
                  @Override public void onClick(DialogInterface d, int i) {
                    if (vs[i] == 0) sp.edit().remove("clone_vbr_nivel").apply();
                    else sp.edit().putString("clone_vbr_nivel", String.valueOf(vs[i])).apply();
                    int quer = vs[i] >= 4 ? 1 : 0;
                    Integer agora = Fx.ajusteApp("HIGH_BITRATE_VIDEO");
                    if (agora != null && agora.intValue() != quer) Fx.ajusteApp("HIGH_BITRATE_VIDEO", quer);
                    Log.i("CloneFix", "umatela: taxa de bits nivel " + vs[i] + ", alta " + Fx.ajusteApp("HIGH_BITRATE_VIDEO"));
                    d.dismiss();
                    atualizar();
                  }
                }).setNegativeButton("Cancelar", null).show();
            return true;
          }
        });
      }
    });
  }

  private void toqueVideo(PreferenceCategory cat) {
    final Preference p = new Preference(act);
    estiloBase(p, Fx.CHAVE_SO_AF);
    p.setTitle("Toque no Vídeo");
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        final SharedPreferences sp = Fx.prefs();
        boolean tem = sp != null;
        p.setVisible(tem);
        if (!tem) return;
        final String[] rs = { "Foco e exposição", "Só foco" };
        final int atual = Pref.ligado(sp, Fx.CHAVE_SO_AF, false) ? 1 : 0;
        resumoValor(p, rs[atual]);
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
          @Override public boolean onPreferenceClick(Preference pref) {
            new AlertDialog.Builder(act).setTitle("Toque no Vídeo")
                .setSingleChoiceItems(rs, atual, new DialogInterface.OnClickListener() {
                  @Override public void onClick(DialogInterface d, int i) {
                    Pref.grava(sp, Fx.CHAVE_SO_AF, i == 1, false);
                    d.dismiss();
                    atualizar();
                  }
                }).setNegativeButton("Cancelar", null).show();
            return true;
          }
        });
      }
    });
  }

  private void listaMs(PreferenceCategory cat, final String chave, final String titulo) {
    final Preference p = new Preference(act);
    estiloBase(p, chave);
    p.setTitle(titulo);
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        final SharedPreferences sp = Fx.prefs();
        boolean tem = sp != null;
        p.setVisible(tem);
        if (!tem) return;
        final int[] vs = { 500, 1000, 1500, 2000, 2500, 3000 };
        final String[] rs = { "0,5 s", "1 s", "1,5 s", "2 s", "2,5 s", "3 s" };
        String g = String.valueOf(sp.getAll().get(chave));
        int idx = 2;
        for (int i = 0; i < vs.length; i++) if (String.valueOf(vs[i]).equals(g)) idx = i;
        final int atual = idx;
        resumoValor(p, rs[atual]);
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
          @Override public boolean onPreferenceClick(Preference pref) {
            new AlertDialog.Builder(act).setTitle(titulo)
                .setSingleChoiceItems(rs, atual, new DialogInterface.OnClickListener() {
                  @Override public void onClick(DialogInterface d, int i) {
                    if (vs[i] == 1500) sp.edit().remove(chave).apply();
                    else sp.edit().putInt(chave, vs[i]).apply();
                    d.dismiss();
                    atualizar();
                  }
                }).setNegativeButton("Cancelar", null).show();
            return true;
          }
        });
      }
    });
  }

  private void campoTextoDialogo(PreferenceCategory cat, final String chave, final String titulo) {
    final Preference p = new Preference(act);
    estiloBase(p, chave);
    p.setTitle(titulo);
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        final SharedPreferences sp = Fx.prefs();
        boolean tem = sp != null;
        p.setVisible(tem);
        if (!tem) return;
        Object v = sp.getAll().get(chave);
        final String atual = v == null ? "" : v.toString().trim();
        if (atual.isEmpty()) resumoDescricao(p, "Se ficar vazio, não vai para a foto");
        else resumoValor(p, atual);
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
          @Override public boolean onPreferenceClick(Preference pref) {
            AlertDialog.Builder b = new AlertDialog.Builder(act);
            Context dc = b.getContext();
            final EditText e = new EditText(dc);
            e.setSingleLine(true);
            e.setFilters(new InputFilter[] { new InputFilter.LengthFilter(64) });
            e.setText(atual);
            e.setSelectAllOnFocus(true);
            e.setHint("Se ficar vazio, não vai para a foto");
            FrameLayout f = new FrameLayout(dc);
            int pad = (int) (20 * act.getResources().getDisplayMetrics().density + 0.5f);
            f.setPadding(pad, pad / 2, pad, 0);
            f.addView(e);
            b.setTitle(titulo).setView(f)
                .setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
                  @Override public void onClick(DialogInterface d, int w) {
                    String t = e.getText().toString().trim();
                    if (t.isEmpty()) sp.edit().remove(chave).apply();
                    else sp.edit().putString(chave, t).apply();
                    atualizar();
                  }
                })
                .setNeutralButton("Limpar", new DialogInterface.OnClickListener() {
                  @Override public void onClick(DialogInterface d, int w) {
                    sp.edit().remove(chave).apply();
                    atualizar();
                  }
                })
                .setNegativeButton("Cancelar", null).show();
            return true;
          }
        });
      }
    });
  }

  private void tela(PreferenceCategory cat, String titulo, final String resumo, final String classe, final String so) {
    final Preference p = new Preference(act);
    estiloBase(p, classe + (so == null ? "" : "_" + so));
    p.setTitle(titulo);
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        resumoDescricao(p, resumo);
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
          @Override public boolean onPreferenceClick(Preference pref) {
            try {
              Intent i = new Intent().setClassName(act.getPackageName(), classe);
              if (so != null) i.putExtra("so", so);
              act.startActivity(i);
            } catch (Throwable t) { Log.i("CloneFix", "umatela: abrir " + classe + " " + t); }
            return true;
          }
        });
      }
    });
  }

  private void avisoMovimentoOculto(PreferenceCategory cat) {
    final Preference p = new Preference(act);
    estiloBase(p, "movimento_oculto");
    p.setTitle("Mostrar Foto em movimento na câmera");
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        boolean oculto = !Ocultos.on("movimento");
        p.setVisible(oculto);
        if (!oculto) return;
        resumoDescricao(p, "Está oculta: ligue em Ícones e modos visíveis");
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
          @Override public boolean onPreferenceClick(Preference pref) {
            try { act.startActivity(new Intent().setClassName(act.getPackageName(), "br.clone.Ocultos")); }
            catch (Throwable t) { Log.i("CloneFix", "umatela: ocultos " + t); }
            return true;
          }
        });
      }
    });
  }

  private void acaoDireta(PreferenceCategory cat, String titulo, final String resumo, final Runnable acao) {
    final Preference p = new Preference(act);
    estiloBase(p, "acao");
    p.setTitle(titulo);
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        resumoDescricao(p, resumo);
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
          @Override public boolean onPreferenceClick(Preference pref) { acao.run(); return true; }
        });
      }
    });
  }

  private void redefinirAvancados(PreferenceCategory cat) {
    final String titulo = "Redefinir ajustes avançados";
    acaoDireta(cat, titulo, "Volta ao padrão os ajustes que vieram do Camera Ultra Assistant", new Runnable() {
      @Override public void run() {
        new AlertDialog.Builder(act).setTitle(titulo).setMessage("Voltar esses ajustes ao padrão?")
            .setPositiveButton("Redefinir", new DialogInterface.OnClickListener() {
              @Override public void onClick(DialogInterface d, int w) {
                try { act.getContentResolver().call(Uri.parse("content://" + Ajustes.AUT), "reset", null, null); }
                catch (Throwable t) { avisa("Não deu certo"); Log.i("CloneFix", "umatela: redefinir " + t); }
                atualizar();
              }
            }).setNegativeButton("Cancelar", null).show();
      }
    });
  }

  private void linhaAssistant(PreferenceCategory cat) {
    final Preference p = new Preference(act);
    estiloBase(p, "abrir_assistant");
    p.setTitle("Abrir o Camera Ultra Assistant");
    cat.addPreference(p);
    atualizadores.add(new Runnable() {
      @Override public void run() {
        boolean instalado;
        try { act.getPackageManager().getPackageInfo(Ajustes.ASSISTANT, 0); instalado = true; }
        catch (Throwable t) { instalado = false; }
        p.setVisible(instalado);
        if (!instalado) return;
        resumoDescricao(p, "Os indicadores e as predefinições do Pro também estão acima, em Modos");
        p.setOnPreferenceChangeListener(null);
        p.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
          @Override public boolean onPreferenceClick(Preference pref) {
            try {
              act.startActivity(new Intent(Intent.ACTION_MAIN)
                  .setClassName(Ajustes.ASSISTANT, "com.samsung.android.app.cameraassistant.MainActivity"));
            } catch (Throwable t) { Log.i("CloneFix", "umatela: Assistant " + t); }
            return true;
          }
        });
      }
    });
  }
}
