# Estudo estático: MGC 9.8.102 e AGC 11.1.19 (2026-12-26)

Só leitura (lista do APK, strings, manifest e recursos). Nada foi executado nem instalado. APKs de fonte não oficial.
Marcas: **[V]** visto no arquivo, **[S]** suposição, **[N]** não achado.

## 1. Visão geral

| | MGC 9.8.102 | AGC 11.1.19 |
|---|---|---|
| Pacote [V] | `com.samsung.android.scan3d` | `com.agc.gcam111` |
| minSdk / target [V] | 30 / 35 | 29 / 35 |
| Base [V/S] | Pixel Camera 9.8, mod da família BSG | Pixel Camera 11.1, mod AGC |
| Motor | `libgcastartup.so` (~133 MB) + libs `libgcam_*` em assets | `libgcastartup.so` (~203 MB) + `libagc.so` (Go) |
| Proteção [V] | PairIP (`libpairipcore.so`, `com.pairip.VMRunner`) | falsificação de assinatura (ver seção 8) |

**"scan3d" é só o nome do pacote.** [N] Nenhuma função de escaneamento 3D; há apenas ARCore padrão (`libarcore_sdk_*`, nuvem de pontos).
[S] O mod usa o nome de um pacote Samsung para entrar em lista de permissão do HAL (câmeras/streams escondidos). Não foi testado.

**Para a lista de testes:** quando for testar nome de pacote no S25 Ultra, incluir `com.samsung.android.scan3d`. Antes, ver se o aparelho já tem um app de sistema com esse nome (a instalação falharia por assinatura). Comparar a lista de câmeras e as configurações de stream com o pacote atual.

## 2. Captura

- [V] ZSL e não-ZSL: parâmetros `max_zsl_payload_frames`, `zsl_base_frame_index_hint`, `max_post_capture_gain_zsl/non_zsl`, erro "AE on ZSL base frame failed" (`libgcastartup.so`).
- [V] Entrada RAW escolhível: RAW10, RAW16, RAW_PRIVATE (MGC tem também RAW_YUV). Nas strings do motor aparecem `kRaw10`, `RAW12`, `kRaw16`.
- [V] Há quadros curtos, longos e de bracketing separados (ajustes `lib_min/max_short_frames`, `..._bracketing_frames`, `..._frame_count`, `..._frame_count_ns`, `..._frame_count_zsl` no AGC). Faixa oferecida: 0 a 35 quadros.
- [V] O número de quadros escala com a cena (`merge_frame_count_factor_per_log_sb...`, `base_frame_snr_to_hdr_ratio`).
- [V] Astro: texto de "até 4 min"; o AGC oferece tempo por quadro a partir de 1 s (`expastro_*`) e contagem de quadros astro. Teto de exposição: 0,3 / 0,5 / 1 / 3 s / 0,6 x máximo / máximo (`exposure_max_time_*`).
- [N] Tabela padrão de ISO/tempo/quadros por cena: está no binário, não foi extraída.

## 3. Onde funde

- [V] Tudo no processo do app, em `libgcastartup.so` (código `googlex/gcam/hdrplus`, Halide).
- [V] Quatro métodos escolhíveis: 0 Wiener, 1 Sabre, 2 Spatial Bayer, 3 Spatial RGB (mais Auto). Fontes citadas no binário do AGC: `sabre/spatial_merge.cc`, `sabre/demosaic_raw.cc`, `sabre/find_block_tiles.cc`, `merge_multires_rgb_halide.h`, `wiener_filter.h`.
- [V] Fluxo de ideia: alinhar por blocos, escolher quadro base, fundir em multirresolução, acabamento (tom, HDRnet, nitidez).
- [V] MGC guarda `libgcam_ae`, `libgcam_awb`, `libgcam_face_for_af`, `libgxp` e uma lib de 40 MB em `assets/` com nomes aleatórios e início do ELF alterado. [S] Carregadas pelo PairIP ou pelo mod; `libgxp` é do acelerador dos Pixel.
- [V] `libtonemap.so` (AGC) converte YUV com tone map (vídeo de microfoto); não é motor de fusão.

## 4. Ajustes por lente que valem como ideia

[V] no AGC (`res/values/arrays.xml`, prefixos `lib_*` e `lib_hex_*`), aplicados por patch hexadecimal na biblioteca, em disco ou na memória (`librampatcher.so`, `ramPatcher`), com perfis por lente:

| Grupo | Controles | Faixa / padrão visto |
|---|---|---|
| Ruído | modelo de ruído por sensor (cerca de 100 predefinidos) ou manual; `computeNoiseModelEntryS/O` (termos S e O); ISO de referência fixo ou dinâmico | força 0 a 10, padrão 3 |
| Sabre | força, nitidez, suavização, ruído artificial, textura | força -5 a 0, padrão -1; nitidez -1 a 1,9 |
| Luma / croma | ruído de luminância, denoise temporal, denoise espacial | temporal 0 a 30; espacial -10 a 10, padrão 1 |
| Seleção de quadros | limiar de nitidez do quadro base e dos quadros com bracketing | 0 a 100 |
| Cor e tom | curvas de gama nomeadas (Google, linear, variantes), nível de preto (auto, dinâmico, 16 a 1024), correção de hot pixel, matriz de cor, AWB por sensor | |

[V] MGC expõe bem menos: método e processador de fusão, denoise piramidal (Max detail até Max Denoise), curva de tom (Default, sRGB, Rec709), resolução e formato RAW, modelo de Pixel a imitar, editor hexadecimal de libs.

**Ideia para nós:** perfil JSON por lente e sensibilidade com `S/O` do ruído, número de quadros, força de fusão, limiar de rejeição, nitidez e curva. O S25 Ultra já entrega `SENSOR_NOISE_PROFILE` pelo Camera2, então dá para partir do valor real do aparelho.

## 5. Vídeo

- [V] Bitrate manual no AGC: Auto, mínimo e de 4 a 120 Mbps (`pref_bitrate_*`); HEVC opcional; "optimized fps".
- [V] "OpMode" manual de sessão (lista de códigos de sessão Snapdragon: EIS, HDR, HSR60, 8K). Úteis só como pista para testar `SessionConfiguration` com tipo de fornecedor.
- [V] LUT: converte `.cube` em PNG (`formatCube2Png`); a lista embutida traz só "OFF", o usuário importa. [S] Aplicado em foto. LUT ao vivo no vídeo: [N].
- [N] Perfil Log próprio. Há menções a HLG, sem função de log identificada.
- [N] Vídeo do MGC: nada de bitrate manual visto nas listas.

## 6. Samsung e S25 Ultra

- [V] `IsSamsung*` no `libagc.so` vai até S23 Ultra. S22/S23 têm modelos de ruído predefinidos.
- [V] "S25 Ultra" aparece só em `assets/device_market_names.json` (nomes comerciais). [N] Ajuste específico de S24/S25.
- [V] Os dois APKs carregam no dex uma lista de cerca de 160 chaves `samsung.android.*`. Interessantes para o nosso app sondar (ter o nome não prova que o aparelho libera):
  - `scaler.availableHighresRawStreamConfigurations`
  - `scaler.availableProRawStreamConfigurations`
  - `scaler.availableExpertRawHighresRawStreamConfigurations`
  - `scaler.availableSuperNightRawStreamConfigurations`
  - `scaler.availableSuperResolutionRawStreamConfigurations`
  - `control.liveHdrMode` / `liveHdrLevel`, `control.adaptivePixelMode`, `control.adaptiveLensMode`
- [N] Carregamento de bibliotecas proprietárias Samsung (sem `uses-native-library` para elas).

## 7. O que um app comum pode reaproveitar (só ideia)

1. Anel ZSL de RAW + escolha do quadro base por nitidez.
2. Fusão por blocos com rejeição guiada pelo modelo de ruído (S/O); Wiener primeiro (mais simples), super-resolução tipo Sabre depois.
3. Contagem de quadros dinâmica pela luz e pelo movimento, com teto de exposição escolhido pelo usuário.
4. Noturno/Astro: quadros longos, base por segmento, descarte de quadros diferentes (`DiscardDissimilar...NightSight`), aviso de tripé e estimativa de tempo.
5. Perfis por lente exportáveis/importáveis.
6. LUT `.cube` convertido para textura; para LUT ao vivo, `sampler3D` em shader GL nosso (não vem destes APKs).

Não copiar binários, patches, modelos `.tflite` nem presets: são do Google e de terceiros.

## 8. Pontos suspeitos

**AGC**
- [V] `bin.mt.signature.KillerApplication` é a superclasse da classe de aplicação (`nwx` > `CameraApp`): forja a assinatura do Google para o app e o sistema interno de verificação (`killPM`, hook do caminho do APK, `assets/SignatureKiller/`).
- [V] Rede: `api.agccam.com`, `gapi.agccam.com`, `download.agccam.com`, `agcplayer.com`; atualização "online" de valores de cor/ruído; endpoints C2PA do Google (`libc2pajni.so`).
- [V] Patch de código em memória e importação de configurações cifradas.

**MGC**
- [V] PairIP executa bytecode cifrado: parte do comportamento não é auditável. `usesCleartextTraffic="true"`.
- [V] Endereço `asiafilm.org/4/<código>` no dex, fora do esperado num app de câmera. [S] Parece link de propaganda/monetização. Também links de Telegram e sites de GCam.
- [V] Nome de pacote de outra empresa (Samsung).

**Ambos**
- [V] Permissões amplas: internet, localização precisa, acesso a todos os arquivos (`MANAGE_EXTERNAL_STORAGE`), `WRITE_SETTINGS`, NFC, Wi-Fi, `INSTALL_PACKAGE_UPDATES`, `INTERACT_ACROSS_USERS` (as de sistema não são concedidas a app comum).
- [N] SDKs de anúncio ou rastreamento conhecidos (Firebase Analytics, Crashlytics, AppsFlyer, Adjust, Sentry etc.). Há endereços do Google Analytics. A busca por nome não cobre código ofuscado.

Se forem instalados para comparar fotos: sem conta, sem permissão de localização e de preferência sem rede.
