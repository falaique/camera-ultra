# Assistant -> tela própria na câmera (pesquisa somente leitura)

Caminhos: U = uast_src, C = ultra_src. LIDO salvo quando marcado "suposição".
Chave gravada/enviada = nome do enum `c1/f` em minúsculas (LIDO: U smali/c1/f.smali <init>(String,I): d = name().toLowerCase()).

## 1. Opções (U res/xml/root_preferences.xml + subtelas; textos values-pt-rBR)
T: sw = liga/desliga (0/1, suposição para os valores), lista, sub = subtela. Dep = `dependency` do XML; em quase tudo é só a categoria (dep_category_N).
"Padrão": não extraído (ver 6). Entre colchetes = valores gravados.

| Tela | Título | Chave | Tipo / valores |
|---|---|---|---|
|1|(atalho de zoom, linha com chave; título posto em código)|zoom_x2 (suposição)|sw|
|1|Atalhos de zoom|zoom_two_depth_shortcut -> ZoomShortcutsActivity: ai_zoom_x2, crop_zoom_x2, crop_zoom_x10, zoom_x2, zoom_x100, zoom_x1_5|sub, vários sw|
|1|Zoom automático no modo Flex|auto_zoom_style|sub rádio: 0 Zoom no centro, 1 Zoom nas pessoas|
|1|Troca automática de lentes|auto_lens_switching|sw|
|2|Prioriz. foco sobre velocidade|focus_priority_mode|sw|
|2|Tocar AF/AE no Vídeo Pro|touch_af_ae_in_pro_video_mode|lista 0 AF/AE ao gravar, 1 só AF ao gravar|
|2|Pico de foco nos modos Pro|focus_peaking_always_on, focus_peaking_intensity, focus_peaking_color|sub: sempre 0/1; cor 0 verde,1 verm,2 amarelo,3 azul,4 branco; intensidade: faixa não lida|
|2|Velocidade e sensibilidade do AF|af_transition_speed_photo/_video, af_shift_sensitivity_photo/_video|sub com seekbars; faixa não lida|
|3|Obturador de toque rápido|capture_when_pressed|sw|
|3|Som disparo foto em movimento|motion_photo_shutter_sound_type, ..._timing|sub: tipo 0 som de gravação encerrada,1 disparo; momento 0 ao terminar gravação,1 ao tirar|
|3|Desliz. botão até a borda para|swipe_shutter_button_to|lista 1 Disparo contínuo, 2 Criar GIF|
|3|Opções multifotos do temporizador|timer_shot_count, timer_shot_interval (há array timer_interval 1/3/5/7)|sub: fotos 1,3,5,7; intervalo 1000,1500,2000,2500,3000 ms|
|3|Gravação de vídeo em modo Foto|quick_take|sw|
|4|Resolução de 24 MP|picture_resolution_24mp, keep_24mp_resolution|sub 2 sw; keep depende de picture_resolution_24mp|
|4|HDR automático|auto_hdr|sw|
|4|Suavização de fotos|soften_picture (sw) e soften_picture_v2 (lista 0 desativada, 2=50, 1=100)|duas linhas; o código esconde uma (suposição)|
|4|Ruído e nitidez das fotos|(clone) intent br.clone.Tune so=foto|sub nossa|
|4|Correção de distorção|distortion_correction|sw|
|4|Controles avançados do modo Foto|minimum_shutter_speed, maximum_iso, customize_indicators_photo_white_balance, ..._photo_exposure_value|sub: obturador [0,1,2,6,3,4,7,8,9]=auto,1/1000,1/500,1/250,1/120,1/30,1/15,1/8,1/4 (v2 inclui 5=1/60: [0,1,2,6,3,5,4,7,8,9]); ISO [0..8]=auto,50,100,200,400,800,1600,3200,6400; 2 sw|
|4|Opções avançadas de resolução|adaptive_pixel, digital_zoom_upscale (linha key adaptive_pixel_two_depth)|sub 2 sw|
|4|Pixel adaptável (linha solta)|adaptive_pixel|sw|
|4|Visão espelhada|mirror_view, mirror_from_quick_launch, mirror_from_lock_screen|sw+sub; filhos dependem de mirror_view|
|5|Estabilização óptica (OIS)|optical_image_stabilization|sw|
|5|Suavização de vídeo|video_softening|lista 0 desativada, 2 média, 1 alta|
|5|Ruído e nitidez dos vídeos|(clone) br.clone.Tune so=video|sub nossa|
|5|Escurecer tela ao gravar|recording_inactivity_timer|lista s: 0,60,120,300,600|
|5|Gravação 8K ao espelhar|recording_8k_when_mirroring|sw|
|10|Predefinições no modo Pro|pro_mode_presets|sw+sub (CRUD de presets)|
|6|Captura 3D|stereo_capture|sw|
|7|Noturno|night_mode|sw|
|7|Single Take|single_take_mode|sw|
|7|Gravação dupla|dual_recording_mode|sw|
|7|Visão do diretor|directors_view_mode|sw|
|8|Tempo limite da câmera|camera_timeout (linha SwitchList) + inactivity_timer (lista 60,120,300,600 s)|sw/sub e lista|
|8|Limpar visualização em telas HDMI|clean_hdmi|sw|
|8|Personalizar indicadores|customize_indicators_photo_{flash,timer,ratio,resolution,motion_photo,exposure_value,filter,face}, _video_{flash,super_steady,ratio,resolution,exposure_value,filter,auto_framing}|sub com prévia visual|
|9|Correção do adaptador DOF|dof_adapter|sub: 0 off, 1 on|
|9|Correção de lente anamórfica|anamorphic_lens_type|sub rádio: desativada, 1.33x, 1.55x, 2x (valores gravados não lidos)|
|9|Controlador lente sem fio TILTA|tilta_wireless_lens_controller|sw|
|9|Monitoramento de áudio|recording_audio_monitoring|sw|
|9|Salvar vídeos no armaz. externo|usb_storage|sw|
|11|Ícones e modos|(clone) br.clone.Ocultos|sub nossa|
|11|Restaurar configurações do Assistant|reset_camera_assistant_settings|ação (comando reset)|

Enum c1/f tem 80 constantes; fora da tela raiz: auto_lens_switching_temp, fast_shutter(_option), high_resolution_fast_shutter (FastShutterOptionActivity "Capturar velocidade"), hdr10_plus (Hdr10PlusActivity), night_video_menu, timer_interval.

## 2. Leitura e gravação
- Autoridade `br.camera.ultra.setting.CameraSettingProvider` (C AndroidManifest.xml:519, exported, permissão signature ...READ_WRITE). Classe C smali_classes2/com/sec/android/app/camera/setting/CameraSettingProvider.smali: call(String,String,Bundle) linha 196; começa com br.clone.Caps.provPre (l.199) e o ramo get passa por Caps.provGet (l.2490).
- Gravar (LIDO: U smali/e1/c.smali ~l.130-150; f1/d.b(c1/f) l.434): `resolver.call(AUT, "set", arg, extras)`; extras: "SettingKeys" = ArrayList<String>{chave}, putInt(chave, valor). O 3o argumento (arg) é o registrador v3 do Assistant (não identificado; o provider passa-o a te/c0.B1(ctx, arg, bool), que grava String "true/false" nas SharedPreferences padrão; é uma marca do tipo "configuração modificada", suposição).
- "set" no provider: case :pswitch_11 (~l.2220): lê getStringArrayList("SettingKeys"), e para cada uma (lambda em smali_classes4/com/samsung/android/camera/core2/node/d.smali, :pswitch_e ~l.2105): getInt(chave), HashMap a (chave->chave de sync), te/c0.y1(ctx, prefKey, int).
- "get": :pswitch_12 (~l.2296): extras "SettingKeys" -> Bundle com putInt por chave (lambda sc/n0: l9/f0.b() + ag/c.d, te/c0.k1(ctx, key, default)). MainActivity.l() (U l.125-160) usa assim.
- "reset": :pswitch_10 (~l.2173): percorre te/h0.e() (EnumSet) gravando o padrão (sc/o0) e remove 2 marcas (te/c0.v1).
- "remove": usado por MainActivity (l.186-236) com SettingKeys. Presets: command_preset_{get_list,get,get_current,save,remove,check_support,get_settings_from_image_uri}; também user_config_values, camera_features, camera_resource, get_resource.
- Mesmo processo: pode chamar `getContentResolver().call(Uri.parse("content://"+AUT) ou AUT, "set"/"get", null, extras)` direto; mesmo UID dispensa permissão, e o manifest ainda declara uses-permission (l.4). Recomendo essa via (mantém provPre/provGet e a sincronização) em vez de chamar te/c0.y1/k1 ofuscados. arg=null: suposição de que é aceito (verificar antes o uso em B1: chave null nas prefs). Fazer call fora da thread de UI. A câmera pode precisar reiniciar para aplicar (string camera_assistant_notice_message; w7/j registra REQUEST_NOTICE).

## 3. Item nas Configurações
- C res/xml/setting.xml:42-43: categoria dep_camera_assistant, SettingPreference key_camera_assistant, título Title_camera_assistant.
- Clique: smali_classes4/sc/p1.smali onPreferenceClick (~l.4461): se x0.e(ctx,"br.camera.ultraassistant") falso -> te/o1.Y (abre a loja); senão Intent MAIN, setClassName("br.camera.ultraassistant","com.samsung.android.app.cameraassistant.MainActivity") (há também setPackage("br.camera.ultra") antes, que vale como marca lida por MainActivity.onCreate: getPackage().equals("br.camera.ultra")), categoria LAUNCHER, flags conforme vc/j.L().
- Para a tela própria: trocar este ramo por Intent para br.clone.<Tela> (mesmo padrão de br.clone.Ocultos).

## 4. Pontos que perguntam pelo Assistant (teste = te/x0.e ou x0.f)
| Onde (C) | Método | Sem o Assistant (parte suposição onde dito) |
|---|---|---|
|Camera.smali:27610|onStop|resultado vai para te/c0.B1(ctx, chave, bool): grava "estava instalado?"|
|CustomIndexablesSearchProvider:3165|j()|adiciona "camera_assistant" às chaves não indexáveis (some da busca)|
|vc/j:9048|b(Context)|ramo ligado a pref_camera_assistant_version; sem ele provavelmente restaura/pula padrões (ramo não seguido)|
|w7/h:701|onReceive|trata broadcast br.camera.ultraassistant.REQUEST_NOTICE (aviso de reinício); não é teste de instalado|
|w7/j:727,900|onResume|registra REQUEST_NOTICE e, se não vc/j.H(), receiver de pacote do Assistant; não testa instalado nesse trecho|
|ac/a:2004, ac/c:1579|b(XmlSerializer)|backup/SmartSwitch: não exporta a parte do Assistant|
|PackageDataClearedReceiver:81|onReceive|dados do Assistant apagados -> chama o provider (reset, suposição pelo log); não testa instalado|
|sc/k:2285|onClick|te/o1.Y(ctx, pacote) = abrir na loja|
|sc/p1:2636|H()|x0.f(...) instalado p/ usuário; se não, ramo que ajusta/esconde a preferência (suposição)|
|sc/p1:4461|onPreferenceClick|ver 3|
|sc/p1:9892|t()|testa x0.e; controla a visibilidade do item (ramo não seguido)|
|xd/k0:381|onClick|sem ele: o1.Y (loja); com ele: abre MainActivity com data promodepreset://launch|
Atenção: com os pacotes fundidos, vc/j.b, ac/*, w7/j precisam ser forçados a "instalado" ou revisados, senão valores podem ser restaurados/ignorados.

## 5. Subtelas além de lista/sw
Personalizar indicadores (prévia gráfica, 1948 linhas); Predefinições Pro (lista, criar/renomear/apagar, galeria, compartilhar; 3246 linhas + provider próprio do Assistant ProModePresetProvider, o item mais caro); Pico de foco (sw+seekbar+cores); Velocidade/sensibilidade AF (4 seekbars, abas foto/vídeo); Temporizador (2 listas); Som da foto em movimento (2 grupos rádio); Atalhos de zoom (vários sw com descrição); Controles avançados (listas+sw); Ruído e nitidez e Ícones e modos já são br.clone.

## 6. Não achado
Padrões por chave: ficam em C smali_classes2/ag/c.smali e() (EnumMap l9/f0 -> lambdas vc/*, dependentes de recurso do aparelho); não decodificados (VIDEO_SOFTENING usa br.clone.Const(2), suposição: média). Melhor: a tela ler com "get" no aparelho.
Faixas dos seekbars; valores gravados da lente anamórfica; dependências impostas em código (Java/smali dos fragments, além do XML); 3o argumento exato do "set".
