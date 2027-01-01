package br.clone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;

/**
 * As opcoes do Camera Ultra Assistant dentro da camera, agrupadas como no MENU_UNIFICADO. Le e grava pelas mesmas
 * chaves do Assistant (CameraSettingProvider, "get"/"set"), entao os dois mostram o mesmo valor. Opcao que o aparelho
 * nao devolve no "get" nao aparece. debug.clone.menuunico=0 volta a abrir o Assistant.
 */
@SuppressWarnings("deprecation")
public class Ajustes extends Activity {
  static final String AUT = "br.camera.ultra.setting.CameraSettingProvider";
  static final String ASSISTANT = "br.camera.ultraassistant";

  private LinearLayout box;
  private String secao;   // titulo ainda nao escrito: so entra se a secao tiver alguma linha
  private final ArrayList<String> faltam = new ArrayList<String>();
  private boolean soCopia;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    String so = getIntent().getStringExtra("so");
    if ("exportar".equals(so) || "restaurar".equals(so)) {
      soCopia = true;
      getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
      if (b == null) abreDocumento("exportar".equals(so) ? EXPORTAR : RESTAURAR);
      return;
    }
    monta();
  }

  // ---- LUTs da pessoa (br.clone.MeusLuts) ----
  private void secaoLuts() {
    secao(menusNovos() ? "Filtros e LUTs" : "LUTs");
    LinearLayout r = linha("Carregar LUT", "Arquivos .cube (ou imagem HALD) do celular; entram no fim da faixa de filtros. Para remover, segure a miniatura do LUT", seta());
    r.setContentDescription("Carregar LUT");
    r.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View x) { FaixaLut.escolhe(Ajustes.this); }
    });
    poe(r);
  }

  // ---- organizacao nova (01_documentacao/MENUS_ORGANIZACAO.md). debug.clone.menus=0 volta a tela anterior. ----
  static boolean menusNovos() { return Fx.prop("debug.clone.menus", 1f) != 0f; }

  private ScrollView rolagem;
  private boolean jaViu;

  private void monta() {
    final int y = rolagem == null ? 0 : rolagem.getScrollY();
    faltam.clear();
    secao = null;
    cartao = null;
    chaveSilencio = null;
    final String so = getIntent().getStringExtra("so");
    if ("zoom".equals(so)) montaZoom();
    else if ("indicadores".equals(so)) montaIndicadores();
    else if ("predefinicoes".equals(so)) montaPredefinicoes();
    else if (menusNovos()) montaNova(); else montaAntiga();
    if (y > 0) rolagem.post(new Runnable() { @Override public void run() { rolagem.scrollTo(0, y); } });
  }

  private void remonta() {
    rolagem.post(new Runnable() { @Override public void run() { monta(); } });
  }

  private void mostra() {
    rolagem = new ScrollView(this);
    rolagem.addView(box);
    setContentView(rolagem);
    Anim.layout(box);
    Anim.painel(box);
    if (cartoes()) {   // mesmo fundo das Configuracoes, sem faixa na barra
      android.graphics.drawable.ColorDrawable f = new android.graphics.drawable.ColorDrawable(cor(FUNDO));
      getWindow().setBackgroundDrawable(f);
      getWindow().setStatusBarColor(cor(FUNDO));
      getWindow().setNavigationBarColor(cor(FUNDO));
      rolagem.setBackgroundColor(cor(FUNDO));
      if (getActionBar() != null) { getActionBar().setBackgroundDrawable(f); getActionBar().setElevation(0); }
    }
    Log.i("CloneFix", "ajustes: tela pronta, sem valor: " + faltam);
  }

  @Override
  public boolean onOptionsItemSelected(android.view.MenuItem i) {
    if (i.getItemId() == android.R.id.home) { finish(); return true; }
    return super.onOptionsItemSelected(i);
  }

  /** Submenu "Otimizar zoom digital" (aviso 31): a mesma Activity com o extra so=zoom. debug.clone.menuzoom=0 volta as chaves soltas. */
  private void subTela(String titulo) {
    carrega();
    box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    int p = dp(cartoes() ? 10 : 20);
    box.setPadding(p, 0, p, dp(28));
    setTitle(titulo);
    if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
  }

  private void montaZoom() {
    subTela("Otimizar zoom digital");
    secao("Melhoria do zoom");
    linhasZoomDigital();
    nota("O reforço vale na traseira, no modo Foto, em JPG ou HEIF de 8 bits, sem RAW, acima de 3x.");
    mostra();
  }

  private void linhasZoomDigital() {
    swLocal("clone_zoomforte", "Reforço no zoom", "Acima de 3x, a foto ganha contraste, cor e nitidez, cada vez mais até 30x (só JPG/HEIF de 8 bits)", true);
    sw("digital_zoom_upscale", "Processamento da câmera no zoom (IA)");
  }

  /** "Personalizar indicadores", trazido do Assistant: so as chaves que ainda mudam a barra neste mod (mapa de 27/12). */
  private void montaIndicadores() {
    subTela("Indicadores na barra");
    nota("Ligado: o botão fica sempre na barra superior. Desligado: aparece só com a função em uso.");
    secao("Foto");
    sw("customize_indicators_photo_flash", "Flash");
    sw("customize_indicators_photo_timer", "Temporizador");
    sw("customize_indicators_photo_ratio", "Proporção e tamanho (desligado: sai da barra)");
    sw("customize_indicators_photo_filter", "Filtros");
    if (Ocultos.on("movimento")) sw("customize_indicators_photo_motion_photo", "Foto em movimento");
    if (Ocultos.on("beleza")) sw("customize_indicators_photo_face", "Efeitos de rosto");
    secao("Vídeo");
    sw("customize_indicators_video_flash", "Lanterna");
    sw("customize_indicators_video_resolution", "Resolução e quadros por segundo");
    sw("customize_indicators_video_exposure_value", "Exposição");
    if (Ocultos.on("enquadra")) sw("customize_indicators_video_auto_framing", "Enquadramento automático");
    mostra();
  }

  // ---- Predefinicoes do Pro pelo provedor da propria camera (o mesmo que o Assistant usa) ----
  private android.os.Bundle predefinicao(String metodo, String arg, String json) {
    android.os.Bundle e = null;
    if (json != null) { e = new android.os.Bundle(); e.putString("sharable_settings", json); }
    return getContentResolver().call(Uri.parse("content://" + AUT), metodo, arg, e);
  }

  private org.json.JSONObject lerPredefinicao(String metodo, String id) throws org.json.JSONException {
    android.os.Bundle b = predefinicao(metodo, id, null);
    String j = b == null ? null : b.getString("sharable_settings");
    return j == null ? null : new org.json.JSONObject(j);
  }

  private void montaPredefinicoes() {
    subTela("Predefinições do Pro");
    nota("Guardam os ajustes do modo Pro (os da última lente usada nele). Ajuste no Pro e volte aqui para salvar.");
    secao("Nova");
    LinearLayout nova = linha("Salvar os ajustes atuais do Pro", null, seta());
    nova.setContentDescription("Salvar os ajustes atuais do Pro");
    nova.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View x) {
        pedeNome("Nova predefinição", "", new Nome() { @Override public void escolhido(String n) { salvaAtual(n); } });
      }
    });
    poe(nova);
    secao("Salvas");
    int quantas = 0;
    try {
      android.os.Bundle r = predefinicao("command_preset_get_list", null, null);
      org.json.JSONArray ids = new org.json.JSONArray(r == null ? "[]" : r.getString("sharable_settings", "[]"));
      for (int i = 0; i < ids.length(); i++) {
        final String id = ids.getString(i);
        final org.json.JSONObject o = lerPredefinicao("command_preset_get", id);
        if (o == null) continue;
        final String nome = o.optString("key_preset_name", id);
        String lente = o.optString("key_preset_lens_name", ""), focal = o.optString("key_preset_focal_length", "");
        String resumo = lente.length() > 0 && focal.length() > 0 ? lente + " · " + focal : lente + focal;
        LinearLayout l = linha(nome, resumo.length() > 0 ? resumo : null, seta());
        l.setContentDescription(nome);
        l.setOnClickListener(new View.OnClickListener() {
          @Override public void onClick(View x) { opcoesDaPredefinicao(id, nome, o); }
        });
        poe(l);
        quantas++;
      }
      if (quantas == 0) nota("Nenhuma predefinição salva.");
    } catch (Throwable t) { Log.i("CloneFix", "ajustes: predefinicoes " + t); nota("Não foi possível ler as predefinições."); }
    mostra();
  }

  private interface Nome { void escolhido(String n); }

  private void pedeNome(String titulo, String atual, final Nome depois) {
    final android.widget.EditText c = new android.widget.EditText(this);
    c.setSingleLine(true);
    c.setText(atual);
    c.setSelectAllOnFocus(true);
    android.widget.FrameLayout f = new android.widget.FrameLayout(this);
    f.setPadding(dp(20), 0, dp(20), 0);
    f.addView(c);
    new AlertDialog.Builder(this).setTitle(titulo).setView(f)
        .setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
          @Override public void onClick(DialogInterface d, int w) {
            String n = c.getText().toString().trim();
            if (n.length() == 0) avisa("Dê um nome à predefinição"); else depois.escolhido(n);
          }
        }).setNegativeButton("Cancelar", null).show();
  }

  /** Grava e confere lendo de volta: o provedor ignora em silencio um JSON incompleto. */
  private void gravaPredefinicao(org.json.JSONObject o) throws org.json.JSONException {
    predefinicao("command_preset_save", null, o.toString());
    org.json.JSONObject v = lerPredefinicao("command_preset_get", o.optString("preset_ids"));
    boolean certo = v != null && o.optString("key_preset_name").equals(v.optString("key_preset_name"));
    avisa(certo ? "Predefinição salva" : "A câmera não aceitou a predefinição");
    remonta();
  }

  private void salvaAtual(String nome) {
    try {
      org.json.JSONObject o = lerPredefinicao("command_preset_get_current", null);
      if (o == null) { avisa("Abra o modo Pro na câmera uma vez e tente de novo"); return; }
      o.put("key_preset_name", nome);
      gravaPredefinicao(o);
    } catch (Throwable t) { Log.i("CloneFix", "ajustes: salvar predefinicao " + t); avisa("Não deu certo"); }
  }

  private void opcoesDaPredefinicao(final String id, final String nome, final org.json.JSONObject o) {
    new AlertDialog.Builder(this).setTitle(nome).setItems(new CharSequence[] { "Renomear", "Apagar" }, new DialogInterface.OnClickListener() {
      @Override public void onClick(DialogInterface d, int qual) {
        if (qual == 0) pedeNome("Renomear", nome, new Nome() {
          @Override public void escolhido(String n) {
            try { o.put("key_preset_name", n); gravaPredefinicao(o); }
            catch (Throwable t) { Log.i("CloneFix", "ajustes: renomear predefinicao " + t); avisa("Não deu certo"); }
          }
        });
        else new AlertDialog.Builder(Ajustes.this).setTitle("Apagar " + nome + "?").setMessage("Não dá para desfazer.")
            .setPositiveButton("Apagar", new DialogInterface.OnClickListener() {
              @Override public void onClick(DialogInterface d2, int w) {
                try { predefinicao("command_preset_remove", id, null); }
                catch (Throwable t) { Log.i("CloneFix", "ajustes: apagar predefinicao " + t); avisa("Não deu certo"); }
                remonta();
              }
            }).setNegativeButton("Cancelar", null).show();
      }
    }).show();
  }

  private void montaNova() {
    carrega();
    box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setFocusableInTouchMode(true);   // sem isto o campo de texto abre o teclado sozinho
    int p = dp(cartoes() ? 10 : 20);
    box.setPadding(p, 0, p, dp(28));
    setTitle("Mais ajustes");   // o titulo e o da barra: sem um segundo titulo na pagina
    if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);

    secao("Foto");
    sw("auto_hdr", "HDR automático");
    swLocal(Fx.CHAVE_LUA, "Noturno automático no Foto", "Mostra o ícone de lua em pouca luz usando o empilhamento do Noturno", true);
    lista("soften_picture_v2", "Suavização de fotos", "0,2,1", "Desativada,Média,Alta");
    tela("Ruído e nitidez das fotos", "br.clone.Tune", "foto");
    sw("distortion_correction", "Correção de distorção");
    sw("adaptive_pixel", "Pixel adaptável", "Menos ruído em pouca luz nas fotos de 50 e 200 MP, que ainda não voltaram a este app");
    lista("minimum_shutter_speed", "Velocidade mínima do obturador", "0,1,2,6,3,4,7,8,9", "Automático,1/1000,1/500,1/250,1/120,1/30,1/15,1/8,1/4");
    lista("maximum_iso", "ISO máximo", "0,1,2,3,4,5,6,7,8", "Sem limite,50,100,200,400,800,1600,3200,6400");
    sw("customize_indicators_photo_white_balance", "Controle de balanço de branco no Foto");
    sw("customize_indicators_photo_exposure_value", "Controle de exposição no Foto");

    secao("Vídeo");
    taxaDeBits();
    sw("optical_image_stabilization", "Estabilização óptica (OIS)");
    lista("video_softening", "Suavização de vídeos", "0,2,1", "Desativada,Média,Alta");
    tela("Ruído e nitidez dos vídeos", "br.clone.Tune", "video");
    swLocal(PerfilCor.CHAVE_VIDEO, "Preto e branco no vídeo (experimental)", "O balanço de branco fica fixo. Na foto, escolha na faixa de filtros", false);
    sw("recording_audio_monitoring", "Monitoramento de áudio no fone");
    sw("usb_storage", "Salvar vídeos no armazenamento externo");
    sw("recording_8k_when_mirroring", "Gravação 8K ao espelhar");
    if (Fx.prop("debug.clone.cap3d", 0f) != 0f) sw("stereo_capture", "Captura 3D");

    secao("Durante a gravação");
    swLocal(Fx.CHAVE_TRAVA_WB, "Travar o balanço de branco", true);
    swLocal(Gravando.BORDA, "Borda vermelha", true);
    swLocal(Gravando.RESTA, "Tempo restante no visor", true);
    lista("recording_inactivity_timer", "Escurecer a tela", "0,60,120,300,600", "Nunca,1 minuto,2 minutos,5 minutos,10 minutos");
    naoPerturbe();

    secao("Zoom e lentes");
    swLocal("clone_visor_lente", "Visor de lente", "Abertura, distância focal e tipo de zoom perto do histograma", true);
    rotuloZoomAntigo();
    listaLocal("clone_zoom_rotulo", "Rótulos da barra de zoom", new int[] { 1, 2, 3 },
        new String[] { "X (0,6x, 1x, 3x)", "Milímetros (13, 23, 69 mm)", "Híbrido (X; mm ao tocar)" });
    listaLocal(Fx.CHAVE_ZOOM_ABRIR, "Distância focal padrão (Foto)", new int[] { 0, 600, 1000, 1220, 1530, 2000, 3000, 5000, 10000 },
        new String[] { "Como ficou", "13 mm (0,6x)", "23 mm (1x)", "28 mm (1,2x)", "35 mm (1,5x)", "46 mm (2x)", "69 mm (3x)", "115 mm (5x)", "230 mm (10x)" });
    listaLocal(Fx.CHAVE_ZOOM_ABRIR_VIDEO, "Distância focal padrão (Vídeo)", new int[] { 0, 600, 1000, 1220, 1530, 2000, 3000, 5000, 10000 },
        new String[] { "Como ficou", "13 mm (0,6x)", "23 mm (1x)", "28 mm (1,2x)", "35 mm (1,5x)", "46 mm (2x)", "69 mm (3x)", "115 mm (5x)", "230 mm (10x)" });
    listaLocal(Fx.CHAVE_ZOOM_ABRIR_FRENTE, "Distância focal padrão (Frontal)", new int[] { 0, 1000, 1220, 1400 },
        new String[] { "Como ficou", "25 mm (1x)", "30 mm (1,2x)", "35 mm (1,4x)" });
    swLocal("clone_fusion_cam", "Fusion Cam", "Um botão para várias focais: tocar de novo no escolhido alterna 23, 28 e 35 mm (13/16/18, 115/230 e, na frontal, 25/30/35)", false);
    swLocal("clone_estilingue", "Camera UltraFusion", "Um botão de zoom no lugar da barra: arraste, veja a moldura e solte (sem RAW)", false);
    {
      View escolha = linha("Distâncias focais do UltraFusion", "Ligar, desligar ou acrescentar milimetragens", null);
      escolha.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Focais.escolher(Ajustes.this); } });
      poe((LinearLayout) escolha);
    }
    if (Fx.prop("debug.clone.menuzoom", 1f) != 0f) tela("Otimizar zoom digital", "Reforço do app e processamento da câmera", "br.clone.Ajustes", "zoom");
    else linhasZoomDigital();
    sw("auto_lens_switching", "Troca automática de lentes");
    lista("auto_zoom_style", "Zoom automático no modo Flex", "0,1", "Zoom no centro,Zoom nas pessoas");

    secao("Atalhos de zoom");
    sw("zoom_x1_5", "1,5x");
    sw("zoom_x2", "2x");
    sw("ai_zoom_x2", "2x com IA");
    sw("crop_zoom_x2", "2x de recorte");
    sw("crop_zoom_x10", "10x");
    sw("zoom_x100", "100x");

    secao("Foco");
    toqueVideo();
    lista("touch_af_ae_in_pro_video_mode", "Toque no Vídeo Pro, gravando", "0,1", "Foco e exposição,Só foco");
    sw("focus_priority_mode", "Priorizar foco sobre velocidade");
    sw("focus_peaking_always_on", "Pico de foco sempre ligado");
    lista("focus_peaking_color", "Cor do pico de foco", "0,1,2,3,4", "Verde,Vermelho,Amarelo,Azul,Branco");
    lista("focus_peaking_intensity", "Espessura do pico de foco", "0,1,2", "Fina,Média,Espessa");
    String passos = "-2,-1,0,1,2", rapidez = "Muito lenta,Lenta,Padrão,Rápida,Muito rápida", nivel = "Muito baixa,Baixa,Padrão,Alta,Muito alta";
    lista("af_transition_speed_photo", "Velocidade do foco automático (fotos)", passos, rapidez);
    lista("af_shift_sensitivity_photo", "Sensibilidade do foco automático (fotos)", passos, nivel);
    lista("af_transition_speed_video", "Velocidade do foco automático (vídeos)", passos, rapidez);
    lista("af_shift_sensitivity_video", "Sensibilidade do foco automático (vídeos)", passos, nivel);

    secao("Disparo");
    sw("capture_when_pressed", "Fotografar ao encostar no botão");
    sw("quick_take", "Gravar vídeo no modo Foto (segurar)");
    lista("swipe_shutter_button_to", "Arrastar o botão até a borda", "1,2", "Fotos contínuas,Criar GIF");
    lista("timer_shot_count", "Temporizador: número de fotos", "1,3,5,7", "1,3,5,7");
    lista("timer_shot_interval", "Temporizador: intervalo", new String[] { "1000", "1500", "2000", "2500", "3000" }, new String[] { "1 s", "1,5 s", "2 s", "2,5 s", "3 s" });
    tela("Frases dos comandos de voz", "Ligue o comando de voz em Métodos de disparo", "br.clone.Ocultos", "voz");

    secao("Câmera frontal");
    swPai("mirror_view", "Visão espelhada");
    if (ligadoOuAusente("mirror_view")) {
      sw("mirror_from_quick_launch", "Espelhar também na abertura rápida");
      sw("mirror_from_lock_screen", "Espelhar também na tela de bloqueio");
    }

    secao("Foto em movimento");
    if (!Ocultos.on("movimento")) tela("Mostrar Foto em movimento na câmera", "Está oculta: ligue em Ícones e modos visíveis", "br.clone.Ocultos", null);
    listaMs("clone_mp_antes", "Antes do clique");
    listaMs("clone_mp_depois", "Depois do clique");
    nota("Com o \"Som de disparo\" desligado nas Configurações, o aviso da foto em movimento também fica mudo.");

    secaoLuts();

    secao("Modos");
    tela("Ícones e modos visíveis", "br.clone.Ocultos", null);
    swLocal(Fx.CHAVE_LENTES_DUAL, "Simultânea: lentes ao vivo no seletor (teste)", "Usa a 0,6x e a frontal enquanto o seletor está aberto; a tela pisca ao abrir e fechar", false);
    if (Fx.prop("debug.clone.indicadores", 1f) != 0f) {
      tela("Indicadores na barra", "Quais botões ficam sempre na barra superior", "br.clone.Ajustes", "indicadores");
      tela("Predefinições do Pro", "Salvar, renomear e apagar", "br.clone.Ajustes", "predefinicoes");
    }
    sw("night_mode", "Noturno");
    sw("dual_recording_mode", "Gravação múltipla");
    sw("directors_view_mode", "Visão do diretor");
    sw("pro_mode_presets", "Mostrar predefinições no modo Pro");

    secao("Tela");
    swLocal(Brilho.CHAVE, "Brilho máximo da tela na câmera", false);
    sw("clean_hdmi", "Limpar a visualização em telas HDMI");

    secao("Vibração");
    swVibra();
    if (Pref.ligado(Fx.prefs(), Vibra.GERAL, true)) for (String[] g : Vibra.GRUPOS) swLocal(g[0], g[1], true);

    secao("Autor e direitos");
    campoTexto("clone_autor", "Autor");
    campoTexto("clone_direitos", "Direitos autorais");

    secao("Acessórios de lente");
    lista("dof_adapter", "Adaptador de profundidade de campo (DOF)", "0,1", "Desativado,Ativado");
    lista("anamorphic_lens_type", "Lente anamórfica", new String[] { "0", "1", "2", "3" }, new String[] { "Desativada", "1,33x", "1,55x", "2x" });
    sw("tilta_wireless_lens_controller", "Controlador de lente sem fio TILTA");

    secao("Geral");
    swPai("camera_timeout", "Fechar a câmera parada");
    if (ligadoOuAusente("camera_timeout")) lista("inactivity_timer", "Tempo até fechar", "60,120,300,600", "1 minuto,2 minutos,5 minutos,10 minutos");

    secao("Cópia e restauração");
    acao("Exportar ajustes", "Salva os ajustes desta câmera num arquivo que você escolhe", EXPORTAR);
    acao("Importar ajustes", "Lê um arquivo exportado e troca os ajustes atuais", RESTAURAR);
    redefinir();

    secao("Camera Ultra Assistant");
    assistant("Os indicadores e as predefinições do Pro também estão acima, em Modos");
    mostra();
  }

  private void nota(String s) {
    TextView t = texto(s, 13, false, 0.6f);
    if (cartoes()) t.setPadding(dp(18), dp(10), dp(18), dp(12)); else t.setPadding(0, dp(6), 0, dp(6));
    poe(t);
  }

  private boolean ligadoOuAusente(String chave) { return !todos.containsKey(chave) || todos.getInt(chave) != 0; }

  /** Interruptor que mostra ou esconde as linhas dependentes. */
  private void swPai(final String chave, String titulo) {
    Integer v = le(chave);
    if (v == null) return;
    Switch s = new Switch(this);
    s.setChecked(v.intValue() != 0);
    s.setContentDescription(titulo);
    s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      @Override public void onCheckedChanged(CompoundButton c, boolean on) { grava(chave, on ? 1 : 0); remonta(); }
    });
    poe(linha(titulo, null, s));
  }

  private interface Ao { void escolhe(int i); }

  private void escolha(final String titulo, final String[] rs, final int inicial, final Ao ao) {
    final int[] atual = { inicial };
    final LinearLayout r = linha(titulo, rs[inicial], null);
    valor(r);
    r.setContentDescription(titulo);
    r.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View x) {
        new AlertDialog.Builder(Ajustes.this).setTitle(titulo)
            .setSingleChoiceItems(rs, atual[0], new DialogInterface.OnClickListener() {
              @Override public void onClick(DialogInterface d, int i) {
                ao.escolhe(i);
                atual[0] = i;
                ((TextView) ((LinearLayout) r.getChildAt(0)).getChildAt(1)).setText(rs[i]);
                d.dismiss();
              }
            }).setNegativeButton("Cancelar", null).show();
      }
    });
    poe(r);
  }

  /** Foto em movimento: segundos guardados em milissegundos (inteiro); 1500 e o padrao e nao fica guardado. */
  private void listaMs(final String chave, String titulo) {
    final android.content.SharedPreferences p = Fx.prefs();
    if (p == null) return;
    final int[] vs = { 500, 1000, 1500, 2000, 2500, 3000 };
    String g = String.valueOf(p.getAll().get(chave));   // a camera pode regravar como texto
    int atual = 2;
    for (int i = 0; i < vs.length; i++) if (String.valueOf(vs[i]).equals(g)) atual = i;
    escolha(titulo, new String[] { "0,5 s", "1 s", "1,5 s", "2 s", "2,5 s", "3 s" }, atual, new Ao() {
      @Override public void escolhe(int i) {
        if (vs[i] == 1500) p.edit().remove(chave).apply(); else p.edit().putInt(chave, vs[i]).apply();
      }
    });
  }

  /** O mesmo par de opcoes do Video Pro, para o Video. */
  private void toqueVideo() {
    final android.content.SharedPreferences p = Fx.prefs();
    if (p == null) return;
    escolha("Toque no Vídeo", new String[] { "Foco e exposição", "Só foco" }, Pref.ligado(p, Fx.CHAVE_SO_AF, false) ? 1 : 0, new Ao() {
      @Override public void escolhe(int i) { Pref.grava(p, Fx.CHAVE_SO_AF, i == 1, false); }
    });
  }

  private void campoTexto(final String chave, String titulo) {
    final android.content.SharedPreferences p = Fx.prefs();
    if (p == null) return;
    Object v = p.getAll().get(chave);
    android.widget.EditText e = new android.widget.EditText(this);
    e.setSingleLine(true);
    e.setFilters(new android.text.InputFilter[] { new android.text.InputFilter.LengthFilter(64) });
    e.setText(v == null ? "" : v.toString());
    e.setHint("Se ficar vazio, não vai para a foto");
    e.setContentDescription(titulo);
    e.addTextChangedListener(new android.text.TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int i, int n, int d) {}
      @Override public void onTextChanged(CharSequence s, int i, int n, int d) {}
      @Override public void afterTextChanged(android.text.Editable s) {
        String t = s.toString().trim();
        if (t.isEmpty()) p.edit().remove(chave).apply(); else p.edit().putString(chave, t).apply();
      }
    });
    LinearLayout c = new LinearLayout(this);
    c.setOrientation(LinearLayout.VERTICAL);
    if (cartoes()) c.setPadding(dp(18), dp(12), dp(18), dp(8)); else c.setPadding(0, dp(14), 0, 0);
    c.addView(texto(titulo, 17, false, 1f));
    c.addView(e);
    poe(c);
  }

  private void redefinir() {
    final String titulo = "Redefinir ajustes avançados";
    LinearLayout r = linha(titulo, "Volta ao padrão os ajustes que vieram do Camera Ultra Assistant", seta());
    r.setContentDescription(titulo);
    r.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View x) {
        new AlertDialog.Builder(Ajustes.this).setTitle(titulo).setMessage("Voltar esses ajustes ao padrão?")
            .setPositiveButton("Redefinir", new DialogInterface.OnClickListener() {
              @Override public void onClick(DialogInterface d, int w) {
                try { getContentResolver().call(Uri.parse("content://" + AUT), "reset", null, null); }
                catch (Throwable t) { avisa("Não deu certo"); Log.i("CloneFix", "ajustes: redefinir " + t); }
                remonta();
              }
            }).setNegativeButton("Cancelar", null).show();
      }
    });
    poe(r);
  }

  private void montaAntiga() {
    carrega();
    box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    int p = dp(20);
    box.setPadding(p, dp(28), p, p);
    setTitle("Mais ajustes");
    box.addView(texto("Mais ajustes", 26, true, 1f));

    secao("Foto");
    sw("auto_hdr", "HDR automático");
    swLocal(Fx.CHAVE_LUA, "Noturno automático no Foto", "Mostra o ícone de lua em pouca luz usando o empilhamento do Noturno", true);
    lista("soften_picture_v2", "Suavização de fotos", "0,2,1", "Desativada,Média,Alta");
    tela("Ruído e nitidez das fotos", "br.clone.Tune", "foto");
    sw("distortion_correction", "Correção de distorção");
    sw("adaptive_pixel", "Pixel adaptável", "Menos ruído em pouca luz nas fotos de 50 e 200 MP, que ainda não voltaram a este app");
    sw("digital_zoom_upscale", "Otimizar zoom digital");
    sw("mirror_view", "Visão espelhada");
    sw("mirror_from_quick_launch", "Espelhar também na abertura rápida");
    sw("mirror_from_lock_screen", "Espelhar também na tela de bloqueio");
    lista("minimum_shutter_speed", "Velocidade mínima do obturador", "0,1,2,6,3,4,7,8,9", "Automático,1/1000,1/500,1/250,1/120,1/30,1/15,1/8,1/4");
    lista("maximum_iso", "ISO máximo", "0,1,2,3,4,5,6,7,8", "Sem limite,50,100,200,400,800,1600,3200,6400");
    sw("customize_indicators_photo_white_balance", "Controle de balanço de branco no Foto");
    sw("customize_indicators_photo_exposure_value", "Controle de exposição no Foto");

    secao("Vídeo");
    taxaDeBits();
    sw("optical_image_stabilization", "Estabilização óptica (OIS)");
    lista("video_softening", "Suavização de vídeo", "0,2,1", "Desativada,Média,Alta");
    tela("Ruído e nitidez dos vídeos", "br.clone.Tune", "video");
    swLocal(Fx.CHAVE_TRAVA_WB, "Travar o balanço de branco ao gravar", true);
    swLocal(Fx.CHAVE_SO_AF, "No Vídeo, o toque só foca (não muda a exposição)", false);
    swLocal(PerfilCor.CHAVE_VIDEO, "Preto e branco no vídeo (experimental; o balanço de branco fica fixo)", false);
    sw("recording_audio_monitoring", "Monitoramento de áudio no fone");
    sw("usb_storage", "Salvar vídeos no armazenamento externo");
    lista("recording_inactivity_timer", "Escurecer tela ao gravar", "0,60,120,300,600", "Nunca,1 minuto,2 minutos,5 minutos,10 minutos");
    sw("recording_8k_when_mirroring", "Gravação 8K ao espelhar");
    if (Fx.prop("debug.clone.cap3d", 0f) != 0f) sw("stereo_capture", "Captura 3D");

    secao("Lentes, zoom e foco");
    listaLocal(Fx.CHAVE_ZOOM_ABRIR, "Distância focal padrão (Foto)", new int[] { 0, 600, 1000, 1220, 1530, 2000, 3000, 5000, 10000 },
        new String[] { "Como ficou", "13 mm (0,6x)", "23 mm (1x)", "28 mm (1,2x)", "35 mm (1,5x)", "46 mm (2x)", "69 mm (3x)", "115 mm (5x)", "230 mm (10x)" });
    listaLocal(Fx.CHAVE_ZOOM_ABRIR_VIDEO, "Distância focal padrão (Vídeo)", new int[] { 0, 600, 1000, 1220, 1530, 2000, 3000, 5000, 10000 },
        new String[] { "Como ficou", "13 mm (0,6x)", "23 mm (1x)", "28 mm (1,2x)", "35 mm (1,5x)", "46 mm (2x)", "69 mm (3x)", "115 mm (5x)", "230 mm (10x)" });
    listaLocal(Fx.CHAVE_ZOOM_ABRIR_FRENTE, "Distância focal padrão (Frontal)", new int[] { 0, 1000, 1220, 1400 },
        new String[] { "Como ficou", "25 mm (1x)", "30 mm (1,2x)", "35 mm (1,4x)" });
    swLocal("clone_fusion_cam", "Fusion Cam", "Um botão para várias focais: tocar de novo no escolhido alterna 23, 28 e 35 mm (13/16/18, 115/230 e, na frontal, 25/30/35)", false);
    swLocal("clone_estilingue", "Camera UltraFusion", "Um botão de zoom no lugar da barra: arraste, veja a moldura e solte (sem RAW)", false);
    {
      View escolha = linha("Distâncias focais do UltraFusion", "Ligar, desligar ou acrescentar milimetragens", null);
      escolha.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Focais.escolher(Ajustes.this); } });
      poe((LinearLayout) escolha);
    }
    sw("zoom_x1_5", "Atalho de zoom 1,5x");
    sw("zoom_x2", "Atalho de zoom 2x");
    sw("ai_zoom_x2", "Atalho de zoom 2x com IA");
    sw("crop_zoom_x2", "Atalho de zoom de recorte 2x");
    sw("crop_zoom_x10", "Atalho de zoom 10x");
    sw("zoom_x100", "Atalho de zoom 100x");
    sw("auto_lens_switching", "Troca automática de lentes");
    lista("touch_af_ae_in_pro_video_mode", "Tocar AF/AE no Vídeo Pro", "0,1", "AF/AE durante a gravação,Só AF durante a gravação");
    sw("focus_priority_mode", "Priorizar foco sobre velocidade");
    sw("focus_peaking_always_on", "Pico de foco sempre ligado");
    lista("focus_peaking_color", "Cor do pico de foco", "0,1,2,3,4", "Verde,Vermelho,Amarelo,Azul,Branco");
    lista("dof_adapter", "Adaptador de profundidade de campo (DOF)", "0,1", "Desativado,Ativado");
    lista("anamorphic_lens_type", "Lente anamórfica", "0,1,2,3", "Desativada,x1.33,x1.55,x2.0");
    sw("tilta_wireless_lens_controller", "Controlador de lente sem fio TILTA");
    lista("auto_zoom_style", "Zoom automático no modo Flex", "0,1", "Zoom no centro,Zoom nas pessoas");

    secao("Disparo");
    sw("capture_when_pressed", "Fotografar ao encostar no botão");
    sw("quick_take", "Gravar vídeo no modo Foto (segurar)");
    lista("swipe_shutter_button_to", "Arrastar o botão até a borda", "1,2", "Fotos contínuas,Criar GIF");
    lista("timer_shot_count", "Temporizador: número de fotos", "1,3,5,7", "1,3,5,7");
    lista("timer_shot_interval", "Temporizador: intervalo", "1000,1500,2000,2500,3000", "1 s,1,5 s|x,2 s,2,5 s|x,3 s");
    lista("motion_photo_shutter_sound_type", "Foto em movimento: som", "0,1", "Gravação encerrada,Disparo");
    lista("motion_photo_shutter_sound_timing", "Foto em movimento: quando tocar", "0,1", "Ao terminar a gravação,Ao tirar a foto");

    secao("Modos e tela");
    swLocal(Brilho.CHAVE, "Brilho máximo da tela na câmera", false);
    swLocal(Gravando.BORDA, "Borda vermelha ao gravar", true);
    swLocal(Gravando.RESTA, "Tempo restante no visor do Vídeo", true);
    naoPerturbe();
    tela("Ícones e modos visíveis, comandos de voz", "br.clone.Ocultos", null);
    sw("night_mode", "Noturno");
    sw("single_take_mode", "Single Take");
    sw("dual_recording_mode", "Gravação múltipla");
    sw("directors_view_mode", "Visão do diretor");
    sw("camera_timeout", "Fechar a câmera parada");
    lista("inactivity_timer", "Tempo até fechar", "60,120,300,600", "1 minuto,2 minutos,5 minutos,10 minutos");
    sw("clean_hdmi", "Limpar a visualização em telas HDMI");

    secaoLuts();

    secao("Cópia dos ajustes");
    acao("Exportar ajustes", "Salva os ajustes desta câmera num arquivo que você escolhe", EXPORTAR);
    acao("Restaurar ajustes", "Lê um arquivo exportado e troca os ajustes atuais", RESTAURAR);

    secao("Ainda no Assistant");
    assistant("Predefinições do Pro, indicadores, velocidade do foco, intensidade do pico, restaurar");

    mostra();
  }

  private void secao(String t) { secao = t; }

  private Switch chaveSilencio;

  /** De volta da tela do sistema sem liberar: a chave nao pode ficar parecendo ligada. */
  @Override
  protected void onResume() {
    super.onResume();
    if (soCopia) return;
    if (jaViu) monta();   // o Assistant e as telas filhas podem ter mudado os valores
    jaViu = true;
    android.app.NotificationManager m = Gravando.avisos(this);
    if (chaveSilencio != null && chaveSilencio.isChecked() && m != null && !m.isNotificationPolicyAccessGranted()) chaveSilencio.setChecked(false);
  }

  /** A licenca de "Nao perturbe" so a pessoa da, na tela do sistema. */
  private void naoPerturbe() {
    final android.content.SharedPreferences p = Fx.prefs();
    if (p == null) return;
    final String titulo = "Não perturbe ao gravar";
    Switch s = chaveSilencio = new Switch(this);
    s.setChecked(Pref.ligado(p, Gravando.SILENCIO, false));
    s.setContentDescription(titulo);
    s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      @Override public void onCheckedChanged(CompoundButton c, boolean on) {
        Pref.grava(p, Gravando.SILENCIO, on, false);
        android.app.NotificationManager m = Gravando.avisos(Ajustes.this);
        if (!on || m == null || m.isNotificationPolicyAccessGranted()) return;
        avisa("Libere o Não perturbe para a Camera Ultra e volte");
        try { startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)); }
        catch (Throwable t) { Log.i("CloneFix", "ajustes: nao perturbe " + t); }
      }
    });
    poe(linha(titulo, "Só alarmes tocam enquanto grava", s));
  }

  // ---- copia dos ajustes (so as preferencias do app; as do Assistant ficam com ele) ----
  private static final int EXPORTAR = 41, RESTAURAR = 42;
  /** Os ajustes das telas proprias. clone_guarda fica de fora: e a marca de queda, nao um ajuste. */
  private static final String[] OUTROS = { "clone_hide", "clone_voz", "clone_noite", "clone_bkt", "clone_dual", "clone_sq", "clone_histo", "clone_tune" };

  private void abreDocumento(int pedido) {
    try {
      Intent i = new Intent(pedido == EXPORTAR ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT)
          .addCategory(Intent.CATEGORY_OPENABLE).setType(pedido == EXPORTAR ? "text/plain" : "*/*");
      if (pedido == EXPORTAR) i.putExtra(Intent.EXTRA_TITLE, "camera-ultra-ajustes.txt");
      startActivityForResult(i, pedido);
    } catch (Throwable t) {
      avisa("Não deu para abrir os arquivos");
      Log.i("CloneFix", "ajustes: copia " + t);
      if (soCopia) finish();
    }
  }

  private void acao(String titulo, String resumo, final int pedido) {
    LinearLayout r = linha(titulo, resumo, seta());
    r.setContentDescription(titulo);
    r.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View x) { abreDocumento(pedido); }
    });
    poe(r);
  }

  private void avisa(String t) { android.widget.Toast.makeText(this, t, android.widget.Toast.LENGTH_LONG).show(); }

  @Override
  protected void onActivityResult(int pedido, int resposta, Intent dados) {
    super.onActivityResult(pedido, resposta, dados);
    android.content.SharedPreferences p = Fx.prefs();
    if (resposta != RESULT_OK || dados == null || dados.getData() == null || p == null) {
      if (soCopia) finish();
      return;
    }
    try {
      if (pedido == EXPORTAR) {
        try (java.io.OutputStream o = getContentResolver().openOutputStream(dados.getData(), "wt")) {
          java.util.Map<String, java.util.Map<String, ?>> partes = new java.util.LinkedHashMap<String, java.util.Map<String, ?>>();
          partes.put("", p.getAll());
          for (String n : OUTROS) partes.put(n, getSharedPreferences(n, 0).getAll());
          o.write(AjustesArquivo.escreve(AjustesArquivo.junta(partes)).getBytes("UTF-8"));
        }
        avisa("Ajustes exportados");
        if (soCopia) finish();
      } else if (pedido == RESTAURAR) {
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        try (java.io.InputStream i = getContentResolver().openInputStream(dados.getData())) {
          byte[] pedaco = new byte[8192];
          for (int n; (n = i.read(pedaco)) > 0 && b.size() < 1 << 20;) b.write(pedaco, 0, n);
        }
        final java.util.Map<String, Object> novos = AjustesArquivo.le(b.toString("UTF-8"));
        if (novos == null || novos.isEmpty()) {
          avisa("Este não é um arquivo de ajustes da câmera");
          if (soCopia) finish();
          return;
        }
        final java.util.Map<String, java.util.Map<String, Object>> partes = AjustesArquivo.separa(novos);
        int quantos = 0;
        for (java.util.Map<String, Object> parte : partes.values()) quantos += parte.size();
        AlertDialog dlg = new AlertDialog.Builder(this).setTitle("Importar ajustes")
            .setMessage("Trocar os ajustes atuais pelos " + quantos + " do arquivo? A câmera fecha para aplicar.")
            .setPositiveButton("Importar", new DialogInterface.OnClickListener() {
              @Override public void onClick(DialogInterface d, int w) { restaurar(partes); }
            }).setNegativeButton("Cancelar", new DialogInterface.OnClickListener() {
              @Override public void onClick(DialogInterface d, int w) { if (soCopia) finish(); }
            }).create();
        dlg.setOnCancelListener(new DialogInterface.OnCancelListener() {
          @Override public void onCancel(DialogInterface d) { if (soCopia) finish(); }
        });
        dlg.show();
      }
    } catch (Throwable t) {
      avisa("Não deu certo");
      Log.i("CloneFix", "ajustes: copia " + t);
      if (soCopia) finish();
    }
  }

  @SuppressWarnings("unchecked")
  private void restaurar(java.util.Map<String, java.util.Map<String, Object>> partes) {
    int n = 0;
    for (java.util.Map.Entry<String, java.util.Map<String, Object>> parte : partes.entrySet()) {
      String nome = parte.getKey();
      if (!nome.isEmpty() && !java.util.Arrays.asList(OUTROS).contains(nome)) continue;
      troca(nome.isEmpty() ? Fx.prefs() : getSharedPreferences(nome, 0), parte.getValue());
      n += parte.getValue().size();
    }
    Log.i("CloneFix", "ajustes: " + n + " restaurados");
    android.os.Process.killProcess(android.os.Process.myPid());   // os valores em memoria regravariam os antigos
  }

  @SuppressWarnings("unchecked")
  private void troca(android.content.SharedPreferences destino, java.util.Map<String, Object> novos) {
    android.content.SharedPreferences.Editor e = destino.edit().clear();   // o que nao esta no arquivo volta ao padrao
    for (java.util.Map.Entry<String, Object> x : novos.entrySet()) {
      Object v = x.getValue();
      if (v instanceof Boolean) e.putBoolean(x.getKey(), (Boolean) v);
      else if (v instanceof Integer) e.putInt(x.getKey(), (Integer) v);
      else if (v instanceof Long) e.putLong(x.getKey(), (Long) v);
      else if (v instanceof Float) e.putFloat(x.getKey(), (Float) v);
      else if (v instanceof String) e.putString(x.getKey(), (String) v);
      else e.putStringSet(x.getKey(), (java.util.Set<String>) v);
    }
    e.commit();
  }

  // ---- visual das Configuracoes: um cartao por secao (medidas e cores lidas da tela nativa) ----
  private LinearLayout cartao;
  private static final int FUNDO = 0, CARTAO = 1, DIVISOR = 2, TITULO = 3, VALOR = 4;
  private static final int[] ESCURO = { 0xff010102, 0xff17171a, 0xff3a3a3d, 0xffa3a3a7, 0xff598fff };
  private static final int[] CLARO = { 0xfff2f2f4, 0xfffcfcff, 0xffe2e2e5, 0xff75757a, 0xff0b5cd5 };

  private boolean cartoes() { return menusNovos() && Fx.prop("debug.clone.cartoes", 1f) != 0f; }

  private int cor(int qual) {
    boolean escuro = (getResources().getConfiguration().uiMode & 0x30) == 0x20;
    return (escuro ? ESCURO : CLARO)[qual];
  }

  private void poe(View v) {
    if (!cartoes()) {
      if (secao != null) {
        TextView t = menusNovos() ? texto(secao, 14, true, 0.7f) : texto(secao, 22, true, 1f);
        t.setPadding(0, dp(28), 0, dp(4));
        box.addView(t);
        secao = null;
      }
      box.addView(v);
      return;
    }
    if (secao != null || cartao == null) {
      TextView t = texto(secao == null ? "" : secao, 14, true, 1f);
      t.setTextColor(cor(TITULO));
      t.setGravity(16);
      t.setMinHeight(dp(40));
      t.setPadding(dp(18), dp(6), dp(18), dp(4));
      box.addView(t);
      secao = null;
      cartao = new LinearLayout(this);
      cartao.setOrientation(LinearLayout.VERTICAL);
      android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
      g.setColor(cor(CARTAO));
      g.setCornerRadius(dp(26));
      cartao.setBackground(g);
      cartao.setClipToOutline(true);
      box.addView(cartao);
    } else if (cartao.getChildCount() > 0 && !(v instanceof TextView)) {   // nota: continuação da linha de cima
      View d = new View(this);
      d.setBackgroundColor(cor(DIVISOR));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, (int) (getResources().getDisplayMetrics().density * 0.8f)));
      lp.setMargins(dp(16), 0, dp(16), 0);
      cartao.addView(d, lp);
    }
    toque(v);
    cartao.addView(v);
  }

  /** Como na tela nativa: a linha toda responde ao toque (e vira o interruptor, se tiver um). */
  private void toque(View v) {
    if (v instanceof LinearLayout && !v.hasOnClickListeners()) {
      LinearLayout r = (LinearLayout) v;
      for (int i = 0; i < r.getChildCount(); i++) {
        if (r.getChildAt(i) instanceof Switch) {
          final Switch s = (Switch) r.getChildAt(i);
          r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { s.toggle(); } });
          break;
        }
      }
    }
    if (!v.hasOnClickListeners()) return;
    android.util.TypedValue tv = new android.util.TypedValue();
    if (!getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true)) return;
    int e = v.getPaddingLeft(), c = v.getPaddingTop(), dir = v.getPaddingRight(), b = v.getPaddingBottom();
    v.setBackgroundResource(tv.resourceId);
    v.setPadding(e, c, dir, b);
  }

  /** A seta das linhas que abrem outra tela: a tela nativa nao usa. */
  private View seta() { return cartoes() ? null : texto("›", 22, false, 0.7f); }

  /** Valor escolhido em azul, como nas Configuracoes. */
  private void valor(LinearLayout r) {
    if (!cartoes()) return;
    TextView t = (TextView) ((LinearLayout) r.getChildAt(0)).getChildAt(1);
    t.setTextColor(cor(VALOR));
    t.setAlpha(1f);
  }

  private TextView texto(String s, int sp, boolean forte, float alfa) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(2, sp);
    // sem cor propria o texto herdava o cinza do tema e as linhas pareciam desativadas (aviso 54)
    if (cartoes()) t.setTextColor((getResources().getConfiguration().uiMode & 0x30) == 0x20 ? 0xfffcfcff : 0xff010102);
    if (forte) t.setTypeface(Typeface.DEFAULT_BOLD);
    t.setAlpha(alfa);
    return t;
  }

  // ---- provider: as mesmas chamadas do Assistant ----
  private Bundle todos;   // o "get" ignora chaves pedidas: devolve tudo o que a versao do Assistant (argumento) suporta

  private void carrega() {
    try {
      todos = getContentResolver().call(Uri.parse("content://" + AUT), "get", Integer.toString(0x1dcd8058), null);
    } catch (Throwable t) { Log.i("CloneFix", "ajustes: ler " + t); }
    if (todos == null) todos = new Bundle();
    Log.i("CloneFix", "ajustes: o provider devolveu " + todos.size() + " chaves: " + todos.keySet());
  }

  private Integer le(String chave) {
    if (todos.containsKey(chave)) return Integer.valueOf(todos.getInt(chave));
    faltam.add(chave);
    return null;
  }

  private void grava(String chave, int v) {
    try {
      Bundle e = new Bundle();
      ArrayList<String> k = new ArrayList<String>();
      k.add(chave);
      e.putStringArrayList("SettingKeys", k);
      e.putInt(chave, v);
      getContentResolver().call(Uri.parse("content://" + AUT), "set", null, e);
      carrega();
      Log.i("CloneFix", "ajustes: " + chave + " = " + v + " (lido " + todos.getInt(chave, -1) + ")");
      if (todos.containsKey(chave) && todos.getInt(chave) != v) { avisa("A câmera não aceitou essa mudança"); remonta(); }
    } catch (Throwable t) { Log.i("CloneFix", "ajustes: gravar " + chave + " " + t); }
  }

  // ---- linhas ----
  private LinearLayout linha(String titulo, String resumo, View ponta) {
    LinearLayout r = new LinearLayout(this);
    r.setOrientation(LinearLayout.HORIZONTAL);
    r.setGravity(16);
    if (cartoes()) { r.setPadding(dp(18), dp(12), dp(18), dp(12)); r.setMinimumHeight(dp(52)); }
    else r.setPadding(0, dp(14), 0, dp(14));
    LinearLayout col = new LinearLayout(this);
    col.setOrientation(LinearLayout.VERTICAL);
    col.addView(texto(titulo, 17, false, 1f));
    if (resumo != null) col.addView(texto(resumo, 13, false, 0.7f));
    r.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
    if (ponta != null) r.addView(ponta);
    return r;
  }

  private void sw(final String chave, String titulo) { sw(chave, titulo, null); }

  private void sw(final String chave, String titulo, String resumo) {
    Integer v = le(chave);
    if (v == null) return;
    Switch s = new Switch(this);
    s.setChecked(v.intValue() != 0);
    s.setContentDescription(titulo);
    s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      @Override public void onCheckedChanged(CompoundButton c, boolean on) { grava(chave, on ? 1 : 0); }
    });
    poe(linha(titulo, resumo, s));
  }

  /** Opcao so da camera (nao existe no Assistant): fica nas preferencias do app. */
  /** Botao geral das vibracoes: mostra ou esconde os tipos. */
  private void swVibra() {
    final android.content.SharedPreferences p = Fx.prefs();
    if (p == null) return;
    Switch s = new Switch(this);
    s.setChecked(Pref.ligado(p, Vibra.GERAL, true));
    s.setContentDescription("Vibrações do app");
    s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      @Override public void onCheckedChanged(CompoundButton c, boolean on) { Pref.grava(p, Vibra.GERAL, on, true); remonta(); }
    });
    poe(linha("Vibrações do app", "Desligado: a câmera não vibra em nada", s));
  }

  private void swLocal(String chave, String titulo, boolean padrao) { swLocal(chave, titulo, null, padrao); }

  private void swLocal(final String chave, String titulo, String resumo, final boolean padrao) {
    final android.content.SharedPreferences p = Fx.prefs();
    if (p == null) return;
    Switch s = new Switch(this);
    s.setChecked(Pref.ligado(p, chave, padrao));
    s.setContentDescription(titulo);
    s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      @Override public void onCheckedChanged(CompoundButton c, boolean on) { Pref.grava(p, chave, on, padrao); }
    });
    poe(linha(titulo, resumo, s));
  }

  /** Lista guardada nas preferencias do app (nao existe no Assistant). Vai como TEXTO, que e como a Samsung regrava. */
  /** bps que o app usaria na resolucao de video traseira escolhida (tabela dele, d9.k0); 0 = desconhecido. */
  static long taxaDaResolucao(boolean alta) {
    try {
      Integer id = Fx.ajusteApp("BACK_CAMCORDER_RESOLUTION");
      if (id == null) return 0;
      Class<?> a2 = Class.forName("l9.a2"), h = Class.forName("d9.h");
      Object res = a2.getMethod("j", int.class).invoke(null, id);
      // a tabela da ultima gravacao (AVC, HEVC economico, HDR...); sem gravacao ainda, HEVC em qualidade
      String tabela = Fx.prefs().getString("clone_vbr_tabela", "HEVC_PRIORITY_VIDEO_QUALITY");
      Object var = h.getMethod("valueOf", String.class).invoke(null, alta ? "HIGH_BITRATE" : tabela);
      long r = (Long) Class.forName("d9.k0").getMethod("a", a2, h).invoke(null, res, var);
      return Fx.vfb((Enum) res, r);
    } catch (Throwable t) { Log.i("CloneFix", "ajustes: taxa " + t); return 0; }
  }

  /** Lista unica de taxa de bits, no lugar do interruptor "alta taxa de bits" do app, com os Mbps da resolucao atual. */
  private void taxaDeBits() {
    final android.content.SharedPreferences p = Fx.prefs();
    final Integer alta = p == null ? null : Fx.ajusteApp("HIGH_BITRATE_VIDEO");
    if (alta == null) { Log.i("CloneFix", "ajustes: taxa de bits sem a camera aberta"); return; }
    int nivel = Fx.vbrEfetivo(Fx.vbrNivel(p), alta.intValue() == 1);
    final int[] vs = { 1, 2, 0, 4, 5 };
    final String[] rs = { "Baixa", "Média", "Padrão", "Alta", "Máxima" };
    long base = taxaDaResolucao(false), cima = taxaDaResolucao(true);
    final int[] atual = { 2 };
    for (int i = 0; i < vs.length; i++) {
      if (vs[i] == nivel) atual[0] = i;
      long b = vs[i] >= 4 ? cima : base;
      if (b > 0) rs[i] += " · " + Math.round(Fx.vbrDoNivel(b, vs[i]) / 1000000.0) + " Mbps";
    }
    final LinearLayout r = linha("Taxa de bits do vídeo", rs[atual[0]], null);
    valor(r);
    r.setContentDescription("Taxa de bits do vídeo");
    r.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View x) {
        new AlertDialog.Builder(Ajustes.this).setTitle("Taxa de bits do vídeo")
            .setSingleChoiceItems(rs, atual[0], new DialogInterface.OnClickListener() {
              @Override public void onClick(DialogInterface d, int i) {
                if (vs[i] == 0) p.edit().remove("clone_vbr_nivel").apply();
                else p.edit().putString("clone_vbr_nivel", String.valueOf(vs[i])).apply();
                atual[0] = i;
                ((TextView) ((LinearLayout) r.getChildAt(0)).getChildAt(1)).setText(rs[i]);
                int quer = vs[i] >= 4 ? 1 : 0;
                Integer agora = Fx.ajusteApp("HIGH_BITRATE_VIDEO");
                if (agora != null && agora.intValue() != quer) Fx.ajusteApp("HIGH_BITRATE_VIDEO", quer);
                Log.i("CloneFix", "ajustes: taxa de bits nivel " + vs[i] + ", alta " + Fx.ajusteApp("HIGH_BITRATE_VIDEO"));
                d.dismiss();
              }
            }).setNegativeButton("Cancelar", null).show();
      }
    });
    poe(r);
  }

  /** Quem tinha ligado a chave antiga "Lentes em mm" passa a ter "Milímetros" na lista nova. */
  static void rotuloZoomAntigo() {
    android.content.SharedPreferences p = Fx.prefs();
    if (p != null && !p.contains("clone_zoom_rotulo") && Pref.ligado(p, "clone_zoom_mm", false))
      p.edit().putString("clone_zoom_rotulo", "2").apply();
  }

  private void listaLocal(final String chave, final String titulo, final int[] vs, final String[] rs) {
    final android.content.SharedPreferences p = Fx.prefs();
    if (p == null) return;
    final int[] atual = { 0 };
    for (int i = 0; i < vs.length; i++) if (String.valueOf(vs[i]).equals(String.valueOf(p.getAll().get(chave)))) atual[0] = i;
    final LinearLayout r = linha(titulo, rs[atual[0]], null);
    valor(r);
    r.setContentDescription(titulo);
    r.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View x) {
        new AlertDialog.Builder(Ajustes.this).setTitle(titulo)
            .setSingleChoiceItems(rs, atual[0], new DialogInterface.OnClickListener() {
              @Override public void onClick(DialogInterface d, int i) {
                if (vs[i] == 0) p.edit().remove(chave).apply();
                else p.edit().putString(chave, String.valueOf(vs[i])).apply();
                atual[0] = i;
                ((TextView) ((LinearLayout) r.getChildAt(0)).getChildAt(1)).setText(rs[i]);
                d.dismiss();
              }
            }).setNegativeButton("Cancelar", null).show();
      }
    });
    poe(r);
  }

  /** valores e rotulos separados por virgula; "1,5 s|x" junta a virgula decimal de volta. */
  private static String[] corta(String s) {
    ArrayList<String> o = new ArrayList<String>();
    for (String p : s.split(",")) {
      if (p.endsWith("|x")) o.set(o.size() - 1, o.get(o.size() - 1).replace(" s", "") + "," + p.substring(0, p.length() - 2));
      else o.add(p);
    }
    return o.toArray(new String[0]);
  }

  private void lista(String chave, String titulo, String valores, String rotulos) {
    lista(chave, titulo, corta(valores), "timer_shot_interval".equals(chave) ? new String[] { "1 s", "1,5 s", "2 s", "2,5 s", "3 s" } : rotulos.split(","));
  }

  private void lista(final String chave, final String titulo, final String[] vs, final String[] rs) {
    Integer v = le(chave);
    if (v == null) return;
    final int[] atual = { -1 };
    for (int i = 0; i < vs.length; i++) if (Integer.parseInt(vs[i]) == v.intValue()) atual[0] = i;
    final LinearLayout r = linha(titulo, atual[0] < 0 ? "valor " + v : rs[atual[0]], null);
    valor(r);
    r.setContentDescription(titulo);
    r.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View x) {
        new AlertDialog.Builder(Ajustes.this).setTitle(titulo)
            .setSingleChoiceItems(rs, atual[0], new DialogInterface.OnClickListener() {
              @Override public void onClick(DialogInterface d, int i) {
                grava(chave, Integer.parseInt(vs[i]));
                atual[0] = i;
                TextView t = (TextView) ((LinearLayout) r.getChildAt(0)).getChildAt(1);
                t.setText(rs[i]);
                d.dismiss();
              }
            }).setNegativeButton("Cancelar", null).show();
      }
    });
    poe(r);
  }

  private void tela(String titulo, String classe, String so) { tela(titulo, null, classe, so); }

  private void tela(String titulo, String resumo, final String classe, final String so) {
    LinearLayout r = linha(titulo, resumo, seta());
    r.setContentDescription(titulo);
    r.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View x) {
        try {
          Intent i = new Intent().setClassName(getPackageName(), classe);
          if (so != null) i.putExtra("so", so);
          startActivity(i);
        } catch (Throwable t) { Log.i("CloneFix", "ajustes: abrir " + classe + " " + t); }
      }
    });
    poe(r);
  }

  private void assistant(String resumo) {
    try { getPackageManager().getPackageInfo(ASSISTANT, 0); }
    catch (Throwable t) { return; }   // desinstalado: sem linha que nao abre nada
    LinearLayout r = linha("Abrir o Camera Ultra Assistant", resumo, seta());
    r.setContentDescription("Abrir o Camera Ultra Assistant");
    r.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View x) {
        try {
          startActivity(new Intent(Intent.ACTION_MAIN).setClassName(ASSISTANT, "com.samsung.android.app.cameraassistant.MainActivity"));
        } catch (Throwable t) { Log.i("CloneFix", "ajustes: Assistant " + t); }
      }
    });
    poe(r);
  }

  private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
}
