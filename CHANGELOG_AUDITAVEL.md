# Changelog Auditável — Projeto Câmera Ultra (`br.camera.ultra`)

**Dispositivo alvo:** Samsung Galaxy S25 Ultra (`SM-S938B`, Android 17 / API 37, sem root)  
**Pacotes ativos:** `br.camera.ultra` + `br.camera.ultraassistant` (assinados com `clone.jks`)  
**Regra de auditoria:** Cada versão registra data/hora, objetivo, arquivos Java/Smali alterados, backups criados, chave de desligamento (`debug.clone.*`), APK gerado e **status real de verificação no aparelho** (separando o que foi medido do que ainda não foi).

---

## v0.13-fix4-fezoom — 23/12/2026 10:07 *(INSTALADO; abre sem erro; correção do congelamento ainda NÃO testada)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix4_fezoom.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Corrigir o congelamento da imagem (disparo sem resposta) com Aprimoramento de Foco em zoom de 1.5x ou maior. O usuário relatou que na 1x funciona.
- **Medido no logcat (fix3, 23/12):** 3 congelamentos (`09:59:23`, `10:01:00`, `10:01:50`), todos `RealTimeMCX: Waited for 3198 ms ... CHI PCR Timeout recovery`, com `adaptiveLensMode = 1` pedido antes. Zoom no 2º e 3º: `1.5`; no 1º o último `zoomRatio` registrado era `1.0` (não explicado).
- **Causa:** hipótese (troca automática de lente + zoom >= 1.5x travando o HAL), não provada.
- **Alterações:** `Fx.feReq` (novo) força `samsung.android.control.adaptiveLensMode = 0` quando o zoom >= `1.45x` no modo Foto e restaura abaixo disso; gancho em `u8/p.smali` (`c(Key,Object)`), após `Fx.wbReq`.
- **Backups:** `02_codigo_fonte/smali_patches/Fx.java.antes_fezoom.java` e `u8_p.smali.antes_fezoom.smali`.
- **Chave:** `debug.clone.fezoom` (`1` padrão; `0` desliga a trava).
- **Efeito colateral:** Aprimoramento de Foco não atua em zoom >= 1.45x (o botão ainda pode aparecer).
- **Não testado:** congelamento em 1.5x/3x/5x e retorno do recurso na 1x.

---

## v0.13-fix3-fe0x124 — 21/12/2026 16:40 *(substituído; o congelamento persistiu em 23/12)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix3_fe0x124.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Corrigir o crash (`SIGABRT out_of_range vector`) ao clicar a foto com Aprimoramento de Foco (Focus Enhancer) ativo.
- **Causa raiz medida no logcat (`16:38:51`):**
  - Com Aprimoramento de Foco ativo (`cond=1, state=1`), o `AutoBeautyPhotoMaker` recebia `runningPhysicalId = 58` (UW) com `dsMode = TETRA_SR_LOSSLESS_MERGE (0x124)`, disparando `FIRST_RAW` (`RAW_CAPTURE 4000x3000`, incompatível com a UW `58`) e derrubando `vendor.samsung.hardware.camera.provider-service_64`.
- **Alteração:**
  - `02_codigo_fonte/jv/Fx.java`: ampliado `Fx.nightPatch(Object dsInfo)` (chamado em `ProcessingPhotoMakerBase.takePostProcessingPicture`) para também zerar `dsInfo` (`SINGLE`, sem `FIRST_RAW`) quando `dsMode == 0x124` em lente não-`1x` (`phys != "56"`).
- **Status:** Compilado e instalado em `<SERIAL>`; pendente teste do usuário clicando a foto com Aprimoramento de Foco ativo e verificação da luazinha (Noturno automático) em cena escura sem objeto próximo.

---

## v0.13-fix2-noite-fe — 21/12/2026 16:34 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix2_noite_fe.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:**
  1. Corrigir o Modo Noturno dedicado nas lentes não-1x (`0.6x`, `3x`, `5x`) no ponto real de chamada (`ProcessingPhotoMakerBase.takePostProcessingPicture`), já que o gancho anterior em `SuperNightPhotoMaker.takePicture` não era atingido durante captura noturna multi-quadros no escuro (`runningPhysicalId=58` causando `SIGSEGV` em `vendor.samsung.hardware.camera.provider-service_64`).
  2. Remover o bloqueio `0.6f` em `Fx.macroReq` para `focusEnhancerActive`, que estava causando `SIGABRT (out_of_range vector)` ao fotografar com Aprimoramento de Foco ativo e desabilitando a luazinha (Modo Noturno automático) em cenas escuras próximas (`availablePhotoNightZoomRatioRange = [1.0, 9.9]`).
- **Alterações:**
  - `smali_classes2/com/samsung/android/camera/core2/maker/ProcessingPhotoMakerBase.smali` (backup `02_codigo_fonte/smali_patches/ProcessingPhotoMakerBase.smali.antes_nightfix.smali`): adicionado `Fx.nightPatch(DynamicShotInfo)` antes de `takeProcessingPictureInternal` em `takePostProcessingPicture` (`linha 5644`). Quando `dsMode` está em `0x50..0x5F` (SuperNight) e `runningPhysicalId` (`e`) != `"56"` (`0.6x`/`3x`/`5x`), zera `a/b/c` (`dsMode = SINGLE`) para evitar `RAW_CAPTURE` `4000x3000` incompatível com os sensores secundários.
  - `02_codigo_fonte/jv/Fx.java`: removido o desvio `0.6f` / `SCALER_CROP_REGION` de `focusEnhancerActive` dentro de `Fx.macroReq`; adicionado `Fx.nightPatch(Object)`.
- **Verificado no aparelho (`<SERIAL>`):**
  - Modo Foto automático inicia com `NightSceneDetectionCallbackManager` e `FocusEnhancerController` ativos sem forçar `0.6f`.
  - Modo Noturno dedicado em `0.6x` (`phys=58`), `3x` (`phys=52`) e `5x` (`phys=54`): capturas salvas na galeria (`20261221_HORA.jpg`, `20261221_HORA.jpg`, `20261221_HORA.jpg`, contagem `114 -> 117`). Pendente validação do usuário no escuro total (para acionar `dsMode=0x50` / luazinha) e com Aprimoramento de Foco ativo.

---

## v0.13-fix-noite-zoom15-fe — 21/12/2026 16:15 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_v013_fix_noite_zoom15_fe.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:**
  1. Remover o atalho `PRO` da barra superior do modo Foto automático (`s9/v.smali`, `s9/h1.smali`, `Fx.java`).
  2. Corrigir Modo Noturno nas lentes não-1x (`0.6x`, `3x`, `5x`), onde o `SuperNightPhotoMaker` configurava `RAW_CAPTURE` `4000x3000` e causava `SIGSEGV` no HAL (`ChiMemCpyNode::CopyImage`) por divergência de tamanho com os sensores secundários (`3648x2736` na 3x, etc.).
  3. Corrigir prévia do zoom acima de `15x` no modo Foto automático (HAL limita a prévia em `15x`, enquanto a foto final já sai > 15x).
  4. Corrigir Aprimoramento de Foco (Focus Enhancer, UW), que falhava porque `ChiX` ignorava `samsung.android.control.adaptiveLensMode` (`Failed to get adaptiveLensMode VendorTag`).
- **Alterações:**
  - `smali_classes2/s9/v.smali` e `smali_classes2/s9/h1.smali`: restaurados para o estado anterior ao botão `PRO`; `Fx.qsForceShow`/`qsFilter` ocultam `PICTURE_FORMAT_INDICATOR_MENU` em `Caps.appMode == 0`.
  - `smali_classes2/com/samsung/android/camera/core2/maker/SuperNightPhotoMaker.smali` (backup `SuperNightPhotoMaker.smali.antes_nightfix.smali`): gancho `Fx.nightSingle(DynamicShotInfo)` em `takePostProcessingPicture`; quando `runningPhysicalId` (`e`) != `"56"` (lentes `0.6x`, `3x`, `5x`), direciona para `takeSingleProcessingPicture` (sem `RAW_CAPTURE` 4000x3000), mantendo multi-frame completo na `1x` (`"56"`).
  - `smali_classes6/br/clone/Caps.smali` (backup `Caps.smali.antes_z15fix.smali`): gancho `Fx.previewZoom(float)` ao receber `zoomRatio` em `Caps.req`; em `Caps.appMode == 0` e `zoom > 15.0f`, escala a `SurfaceView` (`camera_preview`) por `zoom / 15.0f` com `setClipBounds` centralizado (e restaura `1.0f` / `null` abaixo de `15x` ou ao sair do modo Foto).
  - `smali_classes2/a8/s.smali` (backup `a8_s.smali.antes_fefix.smali`): gancho `Fx.focusEnhancerState(condition, state)` em `FocusEnhancerController` (`onAdaptiveLensModeInfoChanged`); quando `condition == 1 && state == 1` no modo Foto e zoom < `1.5x`, `Fx.macroReq` força `CONTROL_ZOOM_RATIO = 0.6f` (UW) + `SCALER_CROP_REGION` com recorte `2x` centralizado, mantendo AF ativo.
- **Verificado no aparelho (`<SERIAL>`):**
  - **Atalho PRO removido:** barra superior do modo Foto limpa (`12M | ±0.0 | WB`, sem `PRO`).
  - **Modo Noturno (`0.6x`, `3x`, `5x`):** capturas salvas na galeria sem crash (`20261221_HORA.jpg`, `20261221_HORA.jpg`, `20261221_HORA.jpg`, contagem `110 -> 113`), sem `onPostProcessingError` nem `SIGSEGV`.
  - **Zoom > 15x (prévia) e Aprimoramento de Foco (UW):** compilado e instalado com `Fx.previewZoom` (testado `setZoomLevel` até `35185` / `35.1x` sem erros) e `Fx.focusEnhancerState` ativo; validação visual em objeto próximo / zoom > 15x com cena real pendente de confirmação do usuário.

---

## v0.13-probtn-a20s — 21/12/2026 10:46 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_probtn_a20s.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Colocar um atalho direto **`PRO`** na barra superior do modo Foto automático (no lugar do antigo botão RAW) que leva imediatamente ao modo Pro (`SHOOTING_MODE_PRO`).
- **Alterações:**
  - `02_codigo_fonte/jv/Fx.java`: adicionados `getProBtnBmp`, `qsProButton` (ícone `PRO` desenhado no lugar do `RAW` + descrição `"Modo Pro"`) e `qsTapPro` (chama `Camera.x(3, false)` para abrir o modo Pro); mantido o `PICTURE_FORMAT_INDICATOR_MENU` na barra superior do Foto automático (`debug.clone.probtn`), mantendo o RAW desativado no modo automático (`rawPhysActive=false`, `rawZoomMode=false`, `Raw.plan` bloqueado).
  - `smali_classes2/s9/v.smali` (backup `s9_v.smali.antes_probtn.smali`): gancho `Fx.qsTapPro` no clique dos itens de configuração rápida.
  - `smali_classes2/s9/h1.smali` (backup `s9_h1.smali.antes_probtn.smali`): gancho `Fx.qsProButton` em `c(Ll8/p;)`.
- **Chave:** `debug.clone.probtn` (`0` oculta o atalho `PRO`).
- **Verificado no aparelho (`<SERIAL>`):**
  - Ícone `PRO` (`Modo Pro @ 172,116`) visível no canto superior da barra do modo Foto; ao tocar, abre o modo Pro (`changeShootingMode: shootingModeId=3`).

---

## v0.13-autoraw-off-a20r — 21/12/2026 10:34 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_autoraw_off_a20r.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Remover toda possibilidade de RAW no modo Foto automático (`Caps.appMode == 0`), deixando o RAW exclusivo do modo Pro.
- **Alterações:**
  - `02_codigo_fonte/jv/Fx.java`: removido `PICTURE_FORMAT_INDICATOR_MENU` / `PICTURE_FORMAT_INDICATOR` da barra superior e do `qsForceShow` em `Caps.appMode == 0` (traseira e frontal), zerando `PICTURE_FORMAT_INDICATOR = 0` se estivesse salvo como ativo; `rawPhysActive()` e `rawZoomMode()` desativados (`false`) para manter sempre a barra padrão `.6 | 1 | 1.5 | 2 | 3 | 5` e `BACK_SEAMLESS_ZOOM` em JPG.
  - `smali_classes6/br/clone/Raw.smali`: bloqueado o plano de captura RAW quando `Caps.auto` (`appMode == 0`) em `Raw.plan()`.
- **Verificado no aparelho (`<SERIAL>`):**
  - Modo Foto automático sem ícone `RAW`, barra padrão `.6 | 1 | 1.5 | 2 | 3 | 5`, capturando somente `.jpg` (`20261221_HORA.jpg`).

---

## v0.13-rawphys-a20q — 21/12/2026 10:26 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_rawphys_a20q.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Unificar **todas as 4 lentes traseiras (`UW`, `W`, `T`, `ST`)** na barra única nativa (`UW | W | T | ST` no RAW ↔ `.6 | 1 | 1.5 | 2 | 3 | 5` no JPG), corrigir o DNG rosa da `T` (`3x`) e usar o sensor físico real da `ST` (`54` / `7`) além da `UW` (`2`) e `W` (`5`).
- **Arquitetura final por lente:**
  - `UW` (`lens=1`): `BACK_WIDE` (sensor `2`, `shootingMode=0`, `4080x3060 RAW_SENSOR`).
  - `W` (`lens=3`, `zoom=1000`): `BACK_TELE` (`device 0`, sensor `5`, `shootingMode=0`, `4080x3060 RAW_SENSOR`).
  - `T` (`lens=2`, `zoom=3000`): `BACK_TELE` (`device 0`, sensor `5` em `3x` como no Pro nativo porque o HAL bloqueia `52` para apps sem assinatura Samsung, `shootingMode=0`, `4080x3060 RAW_SENSOR` — elimina os DNGs rosa que ocorriam em `4000x3000 RAW12`).
  - `ST` (`lens=4`, `zoom=5000`): `BACK_SEAMLESS_ZOOM` (`device 0`, **sensor físico real `54`/`7`**, `4000x3000 RAW10` via `SECOND_RAW`, preservando `capturePhysicalId=54` em `rawPhysZero`).
  - Todas as trocas entre `UW | W | T | ST` fazem `smoothReopen` (animação fosca). `UW`, `W` e `T` ficam presas na lente sem troca automática ao dar zoom.
- **Chave:** `debug.clone.rawphys` (`0` desativa).
- **Verificado no aparelho (`<SERIAL>`):**
  - `UW`: `20261221_HORA.dng` (25,1 MB, `4080x3060`) + `.jpg` (3,0 MB)
  - `W`: `20261221_HORA.dng` (25,1 MB, `4080x3060`) + `.jpg` (3,4 MB)
  - `T`: `20261221_HORA.dng` (25,1 MB, `4080x3060`, `formato=32`, `preto [64,64,64,64]`, `boost=100 BaselineExposure=0.25 EV`) + `.jpg` (1,5 MB)
  - `ST`: `20261221_HORA.dng` (24,1 MB, `4000x3000`, `formato=37`, `capturePhysicalId=54`, `preto [64,64,64,64]`, `boost=100 BaselineExposure=0.25 EV`) + `.jpg` (1,8 MB)

---

## v0.13-rawphys-a20p — 21/12/2026 09:09 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_rawphys_a20p.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Consertar o RAW na `0.6x` (UW) e `3x` (Tele) e unificar **todas as 4 lentes traseiras (`0.6x`, `1x`, `3x`, `5x`)** no mesmo motor de RAW físico (como no modo Pro), alternando automaticamente a barra de zoom nativa entre JPG e RAW.
- **Causa raiz:** O `shootingmode=1` na câmera lógica `0` rejeita `THIRD_RAW`/`FOURTH_RAW` e aplica `boost`/`dynamicShot` diferente entre lentes; abrindo cada lente física diretamente (`BACK_WIDE`/`2`, `BACK`/`0`, `BACK_TELE`/`6`, `BACK_SECOND_TELE`/`7`) em `shootingmode=0` (`Caps.plain=true`) com `dynamicShot*` zerado e `capturePhysicalId` removido, todas entregam RAW+JPG com a mesma exposição (`boost=100 BaselineExposure=0.25 EV`).
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/Fx.java`: adicionados `rawPhysActive`, `isRawActive` (`PICTURE_FORMAT_INDICATOR != 0`), `rawPhysCam`, `rawPhysZero`, `rawPhysList`, `rawPhysSelect`, `rawZoomUiList`, `rawZoomSel`, `rawZoomBtnSel`, `rawZoomTap` e `rawZoomRefresh`.
  - `smali_classes2/te/l0.smali` (backup `te_l0.smali.antes_rawphys.smali`): gancho `Fx.rawPhysCam` em `g()`.
  - `smali_classes2/com/samsung/android/camera/core2/maker/PhotoMakerBase.smali` (backup `PhotoMakerBase.smali.antes_rawphys.smali`): gancho `Fx.rawPhysList` em `setRawPicStreamConfig`.
  - `smali_classes2/com/sec/android/app/camera/layer/keyscreen/zoom/lenslist/ZoomLensListView.smali` (backup `ZoomLensListView.smali.antes_rawzoom.smali`): ganchos `Fx.rawZoomUiList` em `t()`, `Fx.rawZoomTap` em `r()` e `Fx.rawZoomBtnSel` na seleção.
  - `smali_classes2/z9/b.smali` (backup `z9_b.smali.antes_rawzoom.smali`): gancho `Fx.rawZoomSel` em `a()`.
  - `smali_classes6/br/clone/Caps.smali` (backup `Caps.smali.antes_rawphys.smali`): ativa `Caps.plain` / `shootingmode=0` em `halPro` quando `Fx.rawPhysActive()`.
  - `smali_classes6/br/clone/Raw.smali`: libera `Raw.plan` (`FIRST_RAW`) quando `Fx.rawPhysActive()` e chama `Fx.rawPhysZero`.
- **Chave:** `debug.clone.rawphys` (`0` desativa e volta ao comportamento anterior).
- **Verificado no aparelho (`<SERIAL>`):**
  - **Alternância JPG ↔ RAW na barra nativa:** RAW desligado mostra `0.6, 1, 1.5, 2, 3, 5` (JPG padrão); ligar RAW muda para `0.6, 1, 3, 5`; desligar RAW restaura `0.6, 1, 1.5, 2, 3, 5` e volta para `BACK_SEAMLESS_ZOOM`.
  - **Capturas RAW+JPG com o mesmo motor/exposição (`boost=100 BaselineExposure=0.25 EV`):**
    - `1x` (`BACK`): `20261221_HORA.dng` (24,9 MB) + `.jpg` (3,6 MB).
    - `0.6x` (`BACK_WIDE`): `20261221_HORA.dng` (25,1 MB, `4080x3060`, fmt `32`) + `.jpg` (2,9 MB).
    - `3x` (`BACK_TELE`): `20261221_HORA.dng` (24,9 MB, `4000x3000`, fmt `38`) + `.jpg` (3,5 MB).
    - `5x` (`BACK_SECOND_TELE`): `20261221_HORA.dng` (24,9 MB, `4000x3000`, fmt `38`) + `.jpg` (3,5 MB).

---

## v0.13-photoratio-a20o — 20/12/2026 20:12 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_photoratio_a20o.apk` (= `camera_ultra_atual_instalado.apk`).
- **Objetivo:** Unificar Resolução (`12M`/`24M`/`50M`/`200M`) e Proporção (`3:4`/`9:16`/`1:1`/`Full`) em um único painel no modo Foto, seguindo o visual e a organização do painel "Tamanho do vídeo".
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/Fx.java`: ocultado `BACK_CAMERA_PICTURE_RATIO_MENU` da barra superior (`qsFilter` / `qsItems`), adicionado `photoMenuClick` / `dismissPhotoMenu` (painel "Tamanho da foto" com cabeçalho, botão fechar `✕`, linhas `Tamanho` e `Proporção`, pílulas com destaque amarelo `#FFD600` em fundo `#66000000`, divisor e descrição dinâmica) e fechamento automático em `onAppModeChanged`.
  - `smali_classes2/s9/v.smali` (backup `s9_v.smali.antes_photoratio.smali`): gancho em `A1(Ll8/p;)Z` chamando `Fx.photoMenuClick`.
- **Chave:** `debug.clone.photoratio` (`0` restaura os botões separados e o submenu nativo).
- **Verificado no aparelho (`<SERIAL>`):**
  - Barra superior da Foto traseira exibiu apenas `Resolução` (`12M`), sem o botão separado `Proporção`.
  - Toque em `Resolução` abriu o painel `Tamanho da foto` (`sizes=3 ratios=4`, sem `200M` porque `RAW` estava ligado).
  - Toques em `50M`, `12M`, `3:4`, `9:16`, `1:1`, `Full` e botão fechar `✕` funcionaram e atualizaram o destaque/descrição e a câmera sem erros (`FATAL`/`AndroidRuntime:E` limpo); captura de foto funcionando normalmente.

---

## v0.13-wbflash-a20n — 20/12/2026 20:02 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_wb_flash_a20n.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/cam/src/br/clone/Fx.java` (`flashBright(boolean)` ajustando `WindowManager.LayoutParams.screenBrightness = 1.0f` e restaurando após o flash)
  - `smali_classes2/vc/j.smali` (backup `vc_j.smali.antes_front_wb.smali`, removida trava de `FACING == 0` na tradução de `COLOR_TEMPERATURE`/`WHITE_BALANCE` para `BACK_PHOTO_*`)
  - `smali_classes2/com/sec/android/app/camera/layer/shootingmodeoverlay/ShootingModeOverlayLayerView.smali` (backup `ShootingModeOverlayLayerView.smali.antes_flash_bright.smali`, chama `Fx.flashBright(true/false)`)
  - `smali_classes2/ad/d.smali` (backup `ad_d.smali.antes_flash_bright.smali`, chama `Fx.flashBright(true/false)` no `NightScreenFlashPresenter`)
- **Chaves:** `debug.clone.frontwb` (padrão `1`), `debug.clone.flashbright` (padrão `1`).
- **Verificado no aparelho:**
  - **WB na Foto Frontal:** deslizar o slider dispara `BACK_PHOTO_KELVIN_VALUE` -> `AeAfController: setColorTemperature` -> `Fx.wbReq` (`wb: front kelvin=2300..10000 -> gains R=... B=...`).
  - **Brilho no Flash Frontal:** disparo com flash frontal maximiza o brilho da tela (`1.0f`) e restaura automaticamente (`flash: brilho tela restaurado=-1.0`).

---

## v0.13-raw-a20m — 20/12/2026 19:57 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_raw_a20m.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/cam/src/br/clone/Fx.java` (`dngBaselineEv` calculando `0xC62A BaselineExposure` a partir de `CONTROL_POST_RAW_SENSITIVITY_BOOST`)
  - `smali_classes6/br/clone/Dng.smali` (backup `Dng.smali.antes_baseline_ev.smali`, chama `Fx.dngBaselineEv` em `Dng.write`)
  - `smali_classes6/br/clone/Raw.smali` (pula `THIRD_RAW`/`FOURTH_RAW` em `0.6x`/`58` e `3x`/`52` no modo `1` lógico para não causar `error 4` / `SHUTDOWN`, mantendo JPG)
- **Chaves:** `debug.clone.dngbaseev` (padrão `1`), `debug.clone.dngev` (offset extra em EV, padrão `0.25`).
- **Verificado no aparelho:**
  - `1x` (`56`): `20261220_HORA.dng` (24,0 MB) + `.jpg`, `dng: boost=1181 BaselineExposure=3.81 EV` (corrige a subexposição severa em relação ao JPG).
  - `5x` (`54`): `20261220_HORA.dng` (24,1 MB) + `.jpg`, `dng: boost=177 BaselineExposure=1.07 EV`.
  - `0.6x` (`58`): `20261220_HORA.jpg` (3,0 MB) salvo sem `CameraDevice error 4` e sem `SHUTDOWN`.

---

## v0.13-fraw-a20l — 20/12/2026 19:33 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_fraw_a20l.apk` (= `camera_ultra_atual_instalado.apk`).
- **Smali alterados:**
  - `smali_classes6/br/clone/Caps.smali` (`Caps.auto = true` também no `modo 2` — Foto Frontal)
  - `smali_classes6/br/clone/Raw.smali` (backup `Raw.smali.antes_front_raw.smali`, `Raw.plan` aceita `SECOND_COMP` / `SECOND_UN_COMP` além de `FIRST_*`)
- **Mudanças aplicadas:**
  - **RAW na Foto Frontal (`modo 2` nativo, sem pipeline Pro):** mantido o pipeline Auto da frontal (`shootingmode=2;samsungcamera=true`) e liberada a injeção de `FIRST_RAW` em `Raw.plan` para a câmera `1` mesmo quando `AutoPhotoMaker` usa `SECOND_COMP`/`SECOND_UN_COMP` (9 MP).
- **Verificado no aparelho:** Foto Frontal no modo Auto salvou `20261220_HORA.dng` (24,1 MB, `4000x3000`, `RAW10` formato `37`) + `20261220_HORA.jpg` (1,9 MB), `br.clone.Raw: plan modo=0 lente=1 pedido=FIRST_RAW novo=true`, zero crashes.

---

## v0.13-simul-a20k — 20/12/2026 19:19 *(INSTALADO e verificado no aparelho)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20k.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`
  - `smali_classes2/u8/a.smali` (backup `u8_a.smali.antes_simul_exit.smali`, chama `Fx.dualOnDevClosed` em `onCameraDeviceClosed`)
  - `smali_classes6/br/clone/Caps.smali` (backup `Caps.smali.antes_simul_exit.smali`, chama `Fx.onAppModeChanged` em `appMode(I)`)
- **Chaves:** `debug.clone.simulblurms` (padrão `750`), `debug.clone.simulstabblurms` (padrão `1400`).
- **Mudanças aplicadas:**
  - **Saída da Gravação Simultânea (`42 -> 0`):** corrigido o travamento em `SHUTDOWN` causado por `ApplySettingsRequest` (`ssrmHint=0`) rodando ~5 ms após `Caps.appMode` mudar para `0` (o HAL falhava com `Invalid physical camera id` porque `isDualRear()` parava de injetar targets/keys da sessão ainda aberta). Criado `dualRearSessionActive()` (`dualRearAttached`), limpeza imediata via `Fx.dualOnDevClosed` no fechamento da câmera `0` e restauração imediata da UI via `Fx.onAppModeChanged(42, !=42)`.
  - **Blur na Gravação Simultânea:** estendido `simulstabblurms` para `1400 ms` em `smoothReopen` quando `Caps.appMode == 42` e `simulblurms` para `750 ms` na rotação.
- **Verificado no aparelho:** `adb install -r` com sucesso; entrar em Gravação Simultânea (`42`) e sair com Voltar para Foto (`0`) concluiu `PREVIEWING -> PREVIEW_STOPPING -> CLOSING -> CLOSED -> OPENING -> PREVIEWING` sem `Invalid physical camera id`, sem `SHUTDOWN` e sem `FATAL EXCEPTION` / `VerifyError`.

---

## v0.13-simul-a20j — 20/12/2026 19:04 *(INSTALADO — pronto para teste do usuário)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20j.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes / Smali alterados:**
  - `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`
  - `smali_classes2/s9/v.smali` (backup `s9_v.smali.antes_simul_qs.smali`, `qsIsMain` para `LAUNCH_SETTING_ACTIVITY`)
  - `smali_classes2/m8/s0.smali` (backup `m8_s0.smali.antes_simul_btns.smali`, `Fx.simulSwitchIntercept()` no DataBinding do `switch_camera_button`)
  - `smali_classes2/a8/h.smali` (backup `a8_h.smali.antes_simul_btns.smali`, `Fx.simulSwitchIntercept()` em `:pswitch_7`)
  - `smali_classes4/fd/k.smali` (backup `fd_k.smali.antes_simul_btns.smali`, troca `dualBlockLens` por `Fx.dualSwapBtn(View)`)
  - `smali_classes2/gd/i.smali` (backup `gd_i.smali.antes_front_raw.smali`, `R(I)Z` retorna `true` na frontal)
  - `smali_classes2/u8/p.smali` (backup `u8_p.smali.antes_front_wb.smali`, `Fx.wbReq` após `Caps.req`)
- **Chaves:** `debug.clone.hideqsbtn` (padrão `1`), `debug.clone.frontwb` (padrão `1`), `debug.clone.simulblurms` (padrão `450`).
- **Mudanças consolidadas (`a20e` → `a20j`):**
  - **Engrenagem de Configurações (`LAUNCH_SETTING_ACTIVITY`) no topo:** corrigida a condição em `Fx.qsFilter` (removido `all.indexOf("EMPTY") < 0`) e `Fx.qsIsMain` + `Fx.qsForceShow`. Confirmado via `uiautomator dump` na Foto traseira e frontal (`Ir para Configurações`).
  - **Gravação Simultânea — troca de ação dos botões:**
    - Botão de girar (`m8/s0.smali` -> `Fx.simulSwitchIntercept()`) mantém o ícone original de setas e passa a abrir o seletor de lentes (`Fx.dualBlockLens`).
    - Botão antigo de seleção de lentes (`fd/k.smali:512` -> `Fx.dualSwapBtn`) passa a inverter posição Cam 1 ↔ Cam 2 (`isDualRear()` troca `pA <-> pB` e reabre; Rear+Front dispara `SWITCH_CAMERA` nativo).
  - **Gravação Simultânea — restauração do blur nativo no momento exato do giro:** `Fx.simulBlurStart` voltou a usar `PreviewAnimationLayerView.v(PREVIEW_CHANGE)` (sem overlay cinza) e agora só dispara dentro de `simulResizeUi` quando `mode >= 0 && rotChanged` no bloco de redimensionamento (`!same`), nunca em `mode < 0` (saída do modo).
  - **Câmera frontal — WB manual (`Fx.wbReq`):** intercepta `samsung.android.control.colorTemperature` / `android.control.awbMode` na câmera `"1"` e aplica `CONTROL_AWB_MODE=0`, `COLOR_CORRECTION_MODE=0` e `COLOR_CORRECTION_GAINS` (`RggbChannelVector`). *(Aguarda validação visual com o slider no aparelho.)*
  - **Câmera frontal — RAW (`PICTURE_FORMAT_INDICATOR_MENU`):** adicionado na barra superior da frontal e liberado em `gd/i.smali:R(I)Z`. Teste na `a20i` provou que forçar `Caps.plain` (`sessão padrão`) na `camera 1` causa `CONNECTING -> SHUTDOWN` no HAL da Samsung; `Caps.smali` foi revertido (`Caps.smali.antes_front_raw.smali`) e a foto frontal em `modo 2` continua salvando apenas `.jpg` (limitação do HAL da câmera frontal no modo Foto).
  - **Câmera frontal 9 MP vs 12 MP:** confirmado no `logcat` da `camera 1` (`4000x3000` = 12 MP vs `3392x2544` = ~8,6 MP / 9 MP) devido à alternância automática de ângulo de selfie (1 pessoa ↔ grupo).
- **Verificado no aparelho:** `adb install -r` com sucesso, abertura sem `FATAL EXCEPTION` ou `VerifyError`; engrenagem, WB e RAW visíveis na barra superior frontal via `uiautomator dump`.
- **Não testado ainda após a `a20j`:** giro/saída da Gravação Simultânea, toque no `switch_camera_button` com `m8/s0.smali`, e efeito visual do `Fx.wbReq` na frontal.

---

## v0.13-simul-a20d — 20/12/2026 18:31 *(INSTALADO — aguardando validação visual/toque)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20d.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Chaves:** `debug.clone.hideqsbtn` (padrão `1`).
- **Mudanças aplicadas:**
  - **WB nas selfies (`Fx.qsFilter` + `qsForceShow`):** quando `Caps.appMode == 0` e a lista é da câmera frontal (`FRONT_FLASH_MENU`), adiciona `BACK_PHOTO_WHITE_BALANCE_MENU` (`WB`) na barra superior.
  - **Engrenagem de configurações na barra superior (`Fx.qsFilter` + `qsForceShow`):** adiciona `LAUNCH_SETTING_ACTIVITY` no início da barra superior nos modos Foto (`0`) e Gravação Simultânea (`42`).
  - **Remoção garantida do botão/círculo expansível inferior (`Fx.qsPres`):** oculta `quick_setting_list_area` imediatamente e também após `120 ms` (depois do `QuickSettingView` atualizar).
  - **Volta `paisagem → retrato` sem atraso (`Fx.simulResizeUi`):** removido `displayPortrait &&` da leitura do acelerômetro.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.

---

## v0.13-simul-a20c — 20/12/2026 18:27 *(substituída pela a20d antes de testes do usuário)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20c.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Chave:** `debug.clone.hideqsbtn` (padrão `1`; `0` restaura).
- **Mudanças aplicadas:**
  - **Remoção do menu expansível inferior no modo Foto e Simultânea (`Fx.qsPres` + `simulBtnHook`):** oculta `br.camera.ultra:id/quick_setting_list_area` (`GONE`) quando `Caps.appMode == 0 || Caps.appMode == 42` e restaura (`VISIBLE`) nos demais modos.
  - **Volta `paisagem → retrato` sem atraso (`Fx.simulResizeUi`):** removido `displayPortrait &&` da leitura do acelerômetro para que `portrait` volte a `true` imediatamente ao inclinar o aparelho de volta para vertical, sem esperar `Display.getRotation()` do sistema.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda pelo usuário:** giro de volta `paisagem → retrato` na Gravação Simultânea.

---

## v0.13-simul-a20b — 20/12/2026 18:23 *(ida vertical→horizontal perfeita; volta atrasada por displayPortrait && acc)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20b.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Ajuste instantâneo atrás do blur (`Fx.simulResizeUi`):** removido o `postDelayed` de `100 ms`; `simulBlurStart` inicia primeiro e o `setLayoutParams` executa imediatamente na mesma chamada.
  - **Acelerômetro mais responsivo (`Fx.simulAccelInit`):** trocado `SENSOR_DELAY_UI` para `SENSOR_DELAY_GAME`.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** giro físico na Gravação Simultânea.

---

## v0.13-simul-a20a — 20/12/2026 18:20 *(INSTALADO — aguardando teste de rotação só com blur e ausência do círculo cinza)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a20a.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Só o blur na rotação (`Fx.simulResizeUi`):** removido o `ValueAnimator` (`simulAnim`) que conflitava com o `PREVIEW_CHANGE`; agora o `LayoutParams` muda direto em um passo atrás do blur de `700 ms`.
  - **Remoção do círculo cinza (`Fx.simulSetVisById`):** identificado via `uiautomator dump` como `br.camera.ultra:id/quick_setting_list_background` (`128x128`); ocultado (`GONE`) no modo 42 e restaurado (`VISIBLE`) ao sair.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** rotação ida/volta e ausência visual do círculo cinza.

---

## v0.13-simul-a19z — 20/12/2026 18:16 *(INSTALADO — aguardando teste na paisagem e remoção do círculo cinza)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19z.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Chave:** `debug.clone.simulbuf` (padrão agora `0` — antes `1`).
- **Mudanças aplicadas:**
  - **Correção da paisagem cortada em 1/4 (`Fx.simulResizeUi`):** no print `s_rot.png`, `setFixedSize(1920, 2160)` em paisagem cortava a prévia do `SecMultiProcessor` para apenas 1 lente no canto inferior esquerdo. Desativada a troca do buffer (`debug.clone.simulbuf = 0` por padrão), mantendo `1920x1080` também na horizontal.
  - **Círculo cinza residual (`Fx.simulHideDesc`):** ampliado o limite do `ViewGroup` pai de `< 300 px` para `< 500 px` (com `getChildCount() <= 2`), pois em `1440w` (`density ~3.5-4x`) o contêiner circular passa de `300 px`.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** prévia na horizontal com `simulbuf=0` e ausência do círculo cinza.

---

## v0.13-simul-a19y — 20/12/2026 18:13 *(paisagem cortada em 1/4 por setFixedSize 1920x2160; círculo cinza ainda visível)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19y.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Chaves:** `debug.clone.stabblurms` (padrão `700` ms) e `debug.clone.simulblurms` (padrão `700` ms).
- **Mudanças aplicadas:**
  - **Blur mais longo na estabilização (`Fx.smoothReopen`):** aumentada a espera antes de `pal.n()` de `350 ms` para `700 ms`, evitando que o blur feche antes da câmera concluir a reabertura no modo Vídeo.
  - **Duração mínima do blur na rotação (`Fx.simulBlurStart` / `simulBlurMaybeEnd`):** garante pelo menos `700 ms` de blur mesmo quando `simulAnim` termina em `280 ms` (ex.: retrato sem `useBuf`), fechando só após `simulAnim` + `simulOutResend` + tempo mínimo.
  - **Proteção na saída do modo (`Fx.simulResizeUi`):** não chama `simulDiag()` quando `mode < 0`, evitando acesso nativo a `SecMultiProcessor` já liberado (`2.0342308E26` / possível crash nativo ao sair do modo).
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** troca de estabilização no Vídeo, rotação na Simultânea e saída do modo.

---

## v0.13-simul-a19x — 20/12/2026 18:09 *(blur de estabilização/rotação curto demais; possível crash nativo em simulDiag ao sair)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19x.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Ícone de estabilização no modo Vídeo (`Fx.compSel`):** ao selecionar Desligado/Suave/Super/Trava no painel do modo Vídeo, sincroniza `CLONE_STAB` e chama `qsUpdate("CLONE_STAB_MENU", v, v != 0)` e `qsUpdate("CLONE_STAB_FMENU", v, v != 0)` para atualizar imediatamente o ícone (cortado ↔ amarelo).
  - **Sem reenvio/animação redundante (`Fx.simulResizeUi`):** quando `fw0 == fw1 && fh0 == fh1 && fl0 == fl1 && ft0 == ft1`, pula `simulAnim` e `simulOutResend` (e só chama `simulOutResend` quando `useBuf` é verdadeiro), evitando reenvio atrasado depois que o blur já fechou.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** alternância visual do ícone no modo Vídeo e rotação ida/volta na Gravação Simultânea.

---

## v0.13-simul-a19w — 20/12/2026 18:06 *(blur fechava antes de reenvio redundante em retrato)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19w.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Ordem garantida do blur de rotação (`simulBlurStart` / `simulBlurMaybeEnd`):**
    1. Ao detectar `rotChanged`, chama `simulBlurStart(a)` **antes** de qualquer alteração de layout/buffer e agenda o `simulResizeUi` para `100 ms` depois (garantindo que o `PREVIEW_CHANGE` já esteja na tela antes do redimensionamento iniciar).
    2. Rastreia `simulAnimBusy` (`AnimatorListenerAdapter` em `simulAnim`) e `simulOutPending` (limpo 80 ms após `setOutputSurface` concluir em `simulOutResend`). O blur só fecha (`pal.n()`) quando **ambos** terminam (com timeout máximo de segurança de `1500 ms`).
    3. Em giros rápidos consecutivos, o blur permanece ativo sem re-disparar e o timeout é estendido até a última animação finalizar.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** giro rápido ida/volta na Gravação Simultânea.

---

## v0.13-simul-a19v — 20/12/2026 18:02 *(INSTALADO — aguardando teste de rotação rápida e retorno 4:3)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19v.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Saída para Foto 4:3 (`mode < 0`):** movido o bloco `if (mode < 0)` para fora de `if (simulSv != best || simulSvOrig == null || (mode >= 0 && appChanged))` (antes nunca entrava quando `mode == -1`, sobrescrevendo `1440x1920` com `1440x2560`).
  - **Proteção contra corrupção de `simulSvOrig` durante `ValueAnimator` (`animBusy`):** se `simulAnim.isRunning()`, não trata o tamanho intermediário como `appChanged` (antes sobrescrevia `simulSvOrig` com `1469x1440` no meio da animação).
  - **Orientação com `rot=1/3`:** quando `!displayPortrait`, usa `displayPortrait` (`false`) sem deixar o acelerômetro atrasado forçar "retrato rot=1".
  - **Corrida de `simulOutResend` (`simulOutGen`):** cada chamada incrementa `simulOutGen`; threads antigas abortam após o `sleep` se já houver chamada mais nova.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** giro rápido ida/volta na horizontal e entrada/saída rápida para Foto 4:3.

---

## v0.13-simul-a19u — 20/12/2026 17:57 *(blur 750 ms ok; quebra na horizontal ao girar/voltar rápido e Foto 9:16 ao sair)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19u.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Chave:** `debug.clone.simulblurms` (padrão `750` ms).
- **Mudanças aplicadas:**
  - **Blur de rotação em tela cheia por 750 ms (`Fx.simulBlur`):** expandido o `Rect` do `PREVIEW_CHANGE` para toda a `DecorView` (`0, 0, W, H`), aumentado o tempo para `750 ms` (cobrindo o `ValueAnimator` de 280 ms + `simulOutResend` de 350 ms em segundo plano) e cancelando callbacks pendentes se houver giro rápido consecutivo.
  - **Remoção do círculo cinza residual (`Fx.simulHideDesc`):** além da view com `contentDescription="Controles rápidos"`, oculta também o `ViewGroup` pai quando for pequeno (`< 300 px`), removendo o fundo circular cinza vazio.
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda pelo agente:** captura visual do círculo removido e giro físico com o blur de 750 ms.

---

## v0.13-simul-a19t — 20/12/2026 17:52 *(Modo Foto 4:3 ok; glitch na rotação por blur curto/parcial)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19t.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Fechamento do blur de rotação (`Fx.simulBlur`):** após iniciar `PreviewAnimationLayerView.v(PREVIEW_CHANGE, ...)`, agenda `pal.n()` (`hidePreviewAnimation`) em 350 ms para encerrar o blur suavemente (antes o blur ficava travado na tela porque `simulBlur` não reiniciava a câmera).
  - **Retorno ao modo Foto 4:3 (`Fx.simulResizeUi`):** quando `mode < 0` (saindo da Gravação Simultânea), `appChanged` agora também compara `best.getWidth() != simulSvSet[0] || best.getHeight() != simulSvSet[1]`. Se o app já redimensionou a `SurfaceView` para 4:3 (`1440x1920`), apenas restaura o buffer e retorna sem sobrescrever para `1440x2560` (9:16).
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda:** giro físico na Gravação Simultânea e saída para o modo Foto 4:3.

---

## v0.13-simul-a19s — 20/12/2026 17:48 *(blur de rotação travou aberto; Foto ficou 9:16 ao sair)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19s.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte alterado:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Mudanças aplicadas:**
  - **Correção da rotação horizontal (`Fx.simulResizeUi` / `simulAccelInit`):** a Activity da câmera é travada em retrato (`displayPortrait` sempre `true`), então `disagree` (`portrait != displayPortrait`) ficava `true` o tempo todo na horizontal e fazia `simulResizeUi` dar `return` antecipado sem nunca aplicar a geometria de paisagem (deixando o vídeo esticado). Removido o bloqueio `disagree`; agora `rotChanged` dispara `simulBlur` e segue para a animação/redimensionamento, além de acionar `simulResize` imediatamente no `onSensorChanged` do acelerômetro.
- **Nota sobre LOG + Gravação Dupla (`a19r`):** confirmado pelo usuário que os vídeos já aparecem como LOG na Galeria para colorização. Como o MP4/Galeria usa um único `RecordingMode` (`26` = LOG vs `34` = Gravação Dupla), é um ou outro; com LOG ativo, grava `26` para liberar colorização.
- **Verificado no aparelho:** aguardando resultado do `adb install -r` e teste físico de rotação.

---

## v0.13-simul-a19r — 20/12/2026 17:41 *(LOG na Galeria confirmado pelo usuário; rotação horizontal falhou)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19r.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes alteradas:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`, `smali_classes2/d9/f.smali`, `smali_classes2/d9/v.smali`.
- **Backups smali:** `02_codigo_fonte/smali_patches/d9_f.smali.antes_simul_logmeta.smali`, `02_codigo_fonte/smali_patches/d9_v.smali.antes_simul_logmeta.smali`.
- **Mudanças aplicadas (inclui a19q):**
  - **Metadados LOG na gravação (`RecordingMode = 26` / `0x1a`):** em `d9/v.smali` (antes de `if-eqz v16` que forçava `0x22` = 34 Dual Recording) e em `d9/f.smali` (`:goto_7`), quando `Fx.simulLogOn()` é verdadeiro no modo 42, força `Ld9/i;->m = 0x1a` (26 = Vídeo LOG) para o `MediaRecorder.semSetRecordingMode(26)` gravar os metadados LOG reconhecidos pela Galeria para colorização.
  - **Animação de rotação (`Fx.simulBlur`):** removido o esticamento para `-1 x -1` em tela toda; durante `rotChanged` dispara o blur `PREVIEW_CHANGE` via `PreviewAnimationLayerManager.v` contido apenas no retângulo atual da prévia (`best.getLocationInWindow` + `width/height`).
- **Verificado no aparelho:** `adb install -r` com sucesso, sem `FATAL EXCEPTION` ou `VerifyError`.
- **Não testado ainda (usuário estava em outro app):** gravação real em LOG na Gravação Simultânea para confirmar colorização na Galeria e animação de rotação.

---

## v0.13-simul-a19p — 20/12/2026 17:33 *(INSTALADO — LOG e STAB verificados; rotação pendente de teste físico)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19p.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes alteradas:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`, `smali_classes2/a9/k.smali`, `smali_classes2/s9/v.smali`.
- **Backup smali:** `02_codigo_fonte/smali_patches/a9_k.smali.antes_simul_log.smali`.
- **Mudanças aplicadas:**
  - **Ativação real do LOG (`recording_dr_mode=log10`):**
    - Em `a9/k.smali` (`z()Z`), quando `camera.q.c.B(facing)` retorna `false` no modo 42, consulta `Fx.simulLogOn()` (`LOG_VIDEO_INDICATOR == 1` no modo 42) para habilitar `Lw8/j.LOG` (`MODE_LOG10`).
    - Em `Fx.stab`, o toque em `LOG_VIDEO_INDICATOR_MENU` no modo 42 alterna `LOG_VIDEO_INDICATOR`, zera `HLG_INDICATOR` quando LOG liga (mutuamente exclusivos em `x8/r.smali`), garante `LOG_VIDEO = 1`, atualiza os ícones via `qsUpdate` (`s9/v.D`) e chama `reopenSmooth`.
  - **Botão Estabilização OFF/ON (`CLONE_STAB_FMENU`):** `Fx.qsPres` guarda a referência do `QuickSettingPresenter` (`s9/v.h`) e `qsUpdate` chama `s9/v.D(...)` para alternar visualmente o ícone entre cortado (`OFF`) e amarelo (`ON`).
  - **Animação de rotação (`Fx.simulResizeUi`):** durante `disagree || rotChanged` estica a prévia para 9:16 completo (`-1 x -1`) e depois anima de `W x H` (corrigido `fw0`/`fh0` quando `lp.width <= 0`, que antes animava a partir de `-1`) para o tamanho adaptado.
- **Verificado no S25 Ultra (`<SERIAL>`):**
  - `adb install -r`: sucesso, sem `FATAL EXCEPTION` ou `VerifyError` no `logcat`.
  - Estabilização: toque alternou `CLONE_STAB=0` (`sw-vdis=false`) com ícone cortado na captura de tela (`s5.png`).
  - LOG: toque em `LOG` definiu `HLG_INDICATOR=0`, `LOG_VIDEO=1`, `LOG_VIDEO_INDICATOR=1` e `SessionConfig`/`Unihal` recebeu `recording_dr_mode=log10`.
- **Não testado pelo agente:** giro físico do aparelho na Gravação Simultânea para validar a animação 9:16 → normal → adaptado e gravação real em LOG.

---

## v0.13-simul-a19o — 20/12/2026 17:20 *(INSTALADO E VERIFICADO NO S25 ULTRA)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19o.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fontes alteradas:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`, `smali_classes2/s9/v.smali`, `smali_classes2/vc/r.smali`, `03_scripts_build/build_agy.ps1` (empacotamento `cls.jar` para evitar erro de linha de comando longa no `d8.bat`).
- **Backups smali:** `02_codigo_fonte/smali_patches/s9_v.smali.antes_simul_qs.smali`, `02_codigo_fonte/smali_patches/vc_r.smali.antes_simul_qs.smali`.
- **Chave:** `debug.clone.simul` (padrão `1`; `0` desliga).
- **Mudanças aplicadas:**
  - **Estabilização só Desligado/Suave (`CLONE_STAB_FMENU`):** `Fx.SIMUL_VIDEO_ADD` trocou `CLONE_STAB_MENU` por `CLONE_STAB_FMENU` (que tem apenas `CLONE_STAB_FOFF` e `CLONE_STAB_FDIG`, alternando em 1 toque sem abrir Super Estável / Trava de Horizonte) e agora sincroniza `CLONE_STAB` com `VIDEO_STABILISATION`.
  - **Exposição (`EXPOSURE_VALUE_MENU`) visível na barra:** adicionado `EXPOSURE_VALUE_MENU` em `Fx.SIMUL_VIDEO_ADD`, criado `Fx.qsForceShow(j0)` e gancho em `s9/v.smali` (ramos MAIN e INDICATOR) para não ocultar o ícone quando `EXPOSURE_VALUE == 0` no modo 42.
  - **Lanterna (`BACK_TORCH`) e LOG (`LOG_VIDEO_INDICATOR`) habilitados:** `DimController` (`vc/r.smali` método `d`) agora retorna antes de esmaecer quando `Fx.allowInSimul(f0)` é verdadeiro no modo 42.
- **Verificado no S25 Ultra (`<SERIAL>`):**
  - `adb install -r`: sucesso, sem `FATAL EXCEPTION` ou `VerifyError` no `logcat`.
  - Captura de tela no modo 42 (`GRAVAÇÃO SIMULTÂNEA`): barra superior exibe `UHD 30`, `±0.0`, `HDR`, Lanterna (`BACK_TORCH_MENU`), Estabilização (`CLONE_STAB_FMENU`) e `LOG` (`LOG_VIDEO_INDICATOR_MENU`), todos habilitados (não esmaecidos).
  - Toques testados no `logcat`: `BACK_TORCH_MENU` (`ON`/`AUTO`/`OFF`), `LOG_VIDEO_INDICATOR_MENU` (toggle), `CLONE_STAB_FMENU` (`CLONE_STAB=0` ↔ `1`), `EXPOSURE_VALUE_MENU` (abriu `exposure_value_slider` visível).
  - **Não testado nesta rodada:** gravação real de vídeo com LOG/Lanterna/EV ativos e rotação física do aparelho durante a gravação.

---

## v0.13-simul-a19n — 20/12/2026 17:00 *(INSTALADO — NAO VERIFICADO NA TELA PELO AGENTE; APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19n.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Correcoes sobre a a19m:**
  - A resolucao da Gravacao Simultanea (`DUAL_RECORDING_V2_RESOLUTION_MENU`) tinha sido removida por um filtro `DUAL_RECORDING*` em `Fx.qsFilter`. Filtro retirado. Log antes: `tirados: DUAL_RECORDING_V2_RESOLUTION_MENU`.
  - `Fx.qsFilter` na Simultanea passou a usar a propria lista do modo e acrescentar por nome os controles do video (`Fx.simulVideoControls`, `SIMUL_VIDEO_ADD`): `BACK_TORCH_MENU`, `CLONE_STAB_MENU`, `LOG_VIDEO_INDICATOR_MENU`, `HLG_INDICATOR_MENU`. Antes dependia de a lista do video ter sido aberta antes no mesmo processo (`qsVideoBar`), que foi removida.
  - Diagnostico `Fx.diagState` (chave `debug.clone.diag`, padrao 1): registra por modo cada controle da barra com seu `f0` e o valor lido do estado (`sget`). Log: `CloneFix: diag: modo <n> <CONTROLE> f0=<F0> valor=<v>`.
- **Achados do diagnostico (modo 42, 16:57):** `DUAL_RECORDING_V2_RESOLUTION_MENU` -> `CAMCORDER_DUAL_RECORDING_RESOLUTION` = 40; `DUAL_RECORDING_V2_SAVE_OPTION_MENU` -> `MULTI_RECORDING_SAVE_OPTION` = 1; `HLG_INDICATOR_MENU` -> `HLG_INDICATOR` = 1. O estado (`stRef`, metodos `d(f0)` e `V(valor,f0)`) e unico e compartilhado entre os modos. Nenhum log de modo 1 (video) apareceu: o video nao passou por `qsFilter` nessa sessao.
- **Observado pelo usuario antes desta versao (16:57):** so ficou HDR; EV nao aparece; flash aparece mas nao clica; log aparece mas nao habilita; estabilizacao mostra Super e Trava (deveriam sair; deve ficar so Desligado e Suave); resolucao sumiu.
- **Pendente:**
  1. Confirmar na tela: resolucao, EV, flash, log e estabilizacao apos esta versao.
  2. Ligar a Simultanea ao estado do video: EV (`EXPOSURE_VALUE`), flash (`BACK_FLASH`/torch), LOG e estabilizacao (`CLONE_STAB`) usando os `f0` do diagnostico.
  3. Estabilizacao: limitar a Desligado/Suave no modo 42.
  4. Animacao de rotacao: esticar a previa para 9:16 cheia, voltar ao tamanho normal, depois adaptar o formato. O blur nativo `PREVIEW_CHANGE` ainda nao foi usado.
- **Como ler o estado no aparelho:** `adb logcat -d -s CloneFix | findstr "diag:"`. Chaves: `debug.clone.simul` (0 desliga o modo), `debug.clone.simulanim` (ms da animacao), `debug.clone.diag` (0 desliga o diagnostico).
- **Nota:** o `publicar.ps1` de 16:49 fez um commit local `8cde121` no repo do site e o push falhou (erro 403). Nada foi publicado. Mantido como esta, a pedido.

## v0.13-simul-a19m — 20/12/2026 16:48 *(INSTALADO — NAO VERIFICADO NA TELA; APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19m.apk` (= `camera_ultra_atual_instalado.apk`).
- **Fonte:** `02_codigo_fonte/jv/cam/src/br/clone/Fx.java` (inclui as mudancas de a19e a19k feitas pelo outro agente, sem alterar a logica deles, mais as abaixo).
- **Alteracoes desta versao:**
  - Barra inferior de controles desligada na Gravacao Simultanea (`Fx.qsItems` nao filtra mais os itens do modo; icone "Controles rapidos" escondido por `Fx.simulHideDesc` no laco de 700 ms).
  - Barra superior: itens do modo video (lanterna, estabilizacao, LOG, HLG) incluidos quando existem na lista do video (`Fx.qsVideoItems`, `Fx.qsVideoBar`). Chave para desligar: `debug.clone.simul=0`.
  - Botao "Gravar como arquivo unico/separado" escondido (`SIMUL_BAR`); arquivos separados forcados a cada atualizacao (`simulEnsure(DUAL_RECORDING_V2_SAVE_OPTION_MULTI_FILE)`).
  - Restauracao ao sair do modo: tamanho e margem originais aplicados de forma imediata, sem animacao.
  - Rotacao: mudanca de tamanho da previa animada (ValueAnimator, `debug.clone.simulanim`, padrao 280 ms). Efeito NAO verificado.
  - Overlay cinza de rotacao (a19k) removido.
  - Restaurado o botao "Gravacao Dupla" na barra do video (`simulvideo` em OFF_CMD), que a a19l tinha liberado sem querer.
- **Verificacao:** compilado e instalado (16:48). **Nao verificado na tela** pelo agente. Observado pelo usuario antes desta versao: lanterna/estabilizacao/LOG aparecem mas nao respondem; estabilizacao mostra Super e Trava (deveriam sair); flash desabilitado; resolucao e EV sumiram (EV nao aparece); modo foto ficou com preview diferente depois de sair do modo (hipotese: restauracao da previa, corrigida nesta versao).
- **Pendente:** (1) ler o estado do video e ligar a Gravacao Simultanea a ele (log, flash, EV, resolucao); (2) limitar estabilizacao a Desligado/Suave; (3) animacao de rotacao: esticar a previa para 9:16 cheio, voltar ao tamanho normal e so entao adaptar o formato (blur nativo PREVIEW_CHANGE ainda nao usado).
- **Chaves:** `debug.clone.simulanim` (duracao da animacao, ms); `debug.clone.simul` (0 desliga o modo).

## v0.13-simul-a19d — 20/12/2026 15:00 *(PAISAGEM VERIFICADA; RETRATO NÃO VERIFICADO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19d.apk` (= `camera_ultra_atual_instalado.apk`).
- **Problema (relato do usuário 14:43):** a prévia ainda parecia esticada. O usuário também lembrou que a tela gira com o celular.
- **Causa medida (dumpsys SurfaceFlinger):**
  - O compositor (`SecMultiProcessor`) desenha num buffer fixo de 1920x1080 e divide ESSE buffer ao meio.
  - Em retrato, o SurfaceFlinger gira o buffer 90°; em paisagem, usa sem girar (a Activity gira: `ROTATION_90`, tela 3120x1440).
  - O a19b/a19c mudava só o tamanho da view, e só pensava em retrato. Em paisagem, o buffer 9:16 ou 16:9 era espremido numa área de outra proporção.
- **Correção (`Fx.simulResizeUi`):** dentro do buffer, cada quadro é sempre 16:9 deitado. Por isso:
  - **Buffer:** divisão 2 = 1920x2160 (metades empilhadas no buffer); divisão 0 = 3840x1080 (metades lado a lado). Muda via `SurfaceHolder.setFixedSize`.
  - **View:** mesma proporção do buffer na tela. Em retrato a altura e a largura trocam (1440x1280 / 720x2560); em paisagem ficam 1280x1440 / 2560x720. A view fica centralizada na área original.
  - **Reenvio da saída:** o compositor só lê o tamanho do buffer quando recebe a superfície de saída. Um hook em `SecMultiProcessor.setOutputSurface(Surface,I)` guarda a superfície e o tipo (`Fx.simulOut`), e `simulOutResend` reenvia 350 ms depois da troca. O log nativo confirma: `setPreviewSize : 3840, 1080` e `1920, 2160`.
  - **Giro da tela:** o laço de 700 ms reaplica quando a tela gira ou quando o app refaz a prévia.
  - **Ao sair do modo:** a view e o buffer voltam ao original, e a saída é reenviada.
  - **Chaves:** `debug.clone.simulbuf`, `debug.clone.simulreout`, `debug.clone.simulreoutms`.
- **Regra do usuário atendida:** a divisão 2 (padrão) mostra os quadros 9:16 lado a lado em retrato e os 16:9 um em cima do outro em paisagem. O botão troca para a outra divisão.
- **Verificado em paisagem (14:57–14:59):**
  - prints reduzidos (apagados): as duas lentes com o quadro 16:9 inteiro, proporção natural, nas duas divisões;
  - gravação gerou `20261220_HORA_A.mp4` / `_B.mp4`;
  - sem FATAL/SIGSEGV.
- **Smali:** `SecMultiProcessor.smali` (cópia em `02_codigo_fonte/smali_patches/smali_simul/`).
- **NÃO verificado:** retrato (a tela só gira com o aparelho fisicamente) e o giro com o modo aberto.
## v0.13-simul-a19c — 20/12/2026 14:42 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19c.apk` (= `camera_ultra_atual_instalado.apk`).
- **Ícone do botão "Alternar divisão" (`Fx.SplitIcon`):** o ícone de trocar câmera foi trocado por um desenhado no código. É um quadro arredondado com a linha da divisão que o toque vai aplicar: linha vertical = lado a lado, linha horizontal = empilhada. Fica dentro de um círculo escuro, como os outros botões. Desliga com `debug.clone.simulicon=0`.
- **Pedido do usuário (14:38): o ícone estava grande e demorava para mudar.**
  - O tamanho foi reduzido para cerca de 1/3 do botão.
  - O ícone agora muda no próprio toque (`simulToggle`), sem esperar a checagem de 0,7 s.
  - Verificado: o print 0,3 s após o toque já mostra o ícone novo.
- **Volta da prévia ao sair do modo:** verificado às 14:34 (log `previa SurfaceView ... -> original`, print do modo Vídeo em tela cheia e normal).
  - Proteção extra: só desfaz o tamanho se o app não tiver mudado a prévia por conta própria.
- **Verificado no S25 Ultra (14:41):**
  - log `icone de divisao aplicado em AppCompatImageButton`;
  - `botao -> divisao lado a lado`;
  - prints recortados (apagados) dos dois ícones;
  - sem FATAL/VerifyError.
## v0.13-simul-a19b — 20/12/2026 14:31 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19b.apk` (= `camera_ultra_atual_instalado.apk`).
- **Problema do a19:** as metades apareciam esticadas. A margem de `setPaddingOfSplitPreview` só encolhe a área de desenho; o recorte da imagem continua calculado para a metade inteira (720x2560 no lado a lado), então o quadro era espremido.
- **Correção (`Fx.simulResize`, Java):** a própria janela de prévia (a `SurfaceView` 1440x2560 onde o `SecMultiProcessor` desenha, pai `FrameLayout`) muda de tamanho e fica centralizada: **lado a lado = 1440x1280** (cada metade 720x1280 = 9:16) e **empilhada = 720x2560**. Assim cada metade tem a proporção do quadro e o campo de visão inteiro aparece, sem esticar e sem cortar. A margem do a19 fica desligada quando `debug.clone.simulsize=1` (padrão). Ao sair do modo, a prévia volta ao tamanho original.
- **Verificado no S25 Ultra (14:24–14:31):** log `simul: previa SurfaceView 1440x2560 -> 1440x1280` e `-> 720x2560` ao tocar "Alternar divisão". Prints temporários (apagados): proporções corretas nas duas divisões. Gravação com a prévia redimensionada: `20261220_HORA_A.mp4` e `_B.mp4` gerados normalmente.
- **Observação:** essa gravação ficou ~5 min ligada por engano do teste automático (o toque de parar não pegou), 1,36 GB cada arquivo.
- **Não verificado:** a volta da prévia ao tamanho original ao sair da Gravação Simultânea.
## v0.13-simul-a19 — 20/12/2026 14:20 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_simul_a19.apk` (= `camera_ultra_atual_instalado.apk`, assinado com clone.jks).
- **Pedido:** unir as duas Gravações Duplas num modo só, "Gravação Simultânea": sem PiP, sem arquivo único (sempre 2 arquivos), só divisão lado a lado/empilhada mostrando os dois quadros inteiros, e sem o botão de Gravação Dupla na barra do Vídeo.
- **Alterações:**
  - **Nome:** `res/values-pt-rBR` e `values-pt-rPT`, `SM_DUAL_RECORDING(_V2)` = "Gravação simultânea" (+ descrição). Backups `strings_values-pt-r*.antes_simul.xml`.
  - **Sem PiP:** gancho `Fx.dualViewMode` antes dos 2 `SecMultiProcessor.changeViewMode` (`p8/r0.smali` e `x8/p.smali`; backups `*.antes_simul.smali`). Pedido de PiP (modo 1) vira divisão; o tipo volta para `DUAL_RECORDING_V2_TYPE_SPLIT` pelo comando do app (`Fx.simulEnsure`).
  - **Quadros inteiros:** gancho `Fx.simulPad` em `SecMultiProcessor.setPaddingOfSplitPreview` (backup `SecMultiProcessor.antes_simul.smali`) + `Fx.simulPadNow` logo depois do `changeViewMode`: margem de 25% (em cima/embaixo no lado a lado; nos lados no empilhado) para cada metade ficar 9:16, sem corte (`debug.clone.simulfit`, `debug.clone.simulpad`).
  - **Lado a lado é o padrão** (pref `clone_simul/orient2` = 2). O botão "Trocar lentes visualizadas" (lugar do trocar câmera) virou "Alternar divisão" (`Fx.simulBtnHook`/`simulToggle`, `debug.clone.simulbtn`).
  - **Barras:** fora `DUAL_RECORDING_V2_SAVE_OPTION_MENU`, `DUAL_RECORDING_V2_TYPE_TOGGLE_MENU`, `DUAL_RECORDING_IN_VIDEO_MODE_MENU` e indicadores (`Fx.SIMUL_BAR`). Na abertura, `DUAL_RECORDING_IN_VIDEO_MODE_OFF` (`OFF_CMD`). Salvamento forçado em `DUAL_RECORDING_V2_SAVE_OPTION_MULTI_FILE`.
  - **Chave geral:** `debug.clone.simul=0` volta ao comportamento do app.
- **Verificado no S25 Ultra (14:10–14:19):** nome "GRAVAÇÃO SIMULTÂNEA" no MAIS e no modo. Opção de salvar e Tipo de exibição fora das barras. Log `DualCamera::setPaddingOfSplitPreview (id:0/1)` com 0,25. Prints temporários (apagados): lado a lado e empilhado com os dois quadros inteiros. Gravação de 6 s gerou `20261220_HORA_A.mp4` e `_B.mp4` (136 MB cada). Botão "Alternar divisão": log `simul: botao -> divisao empilhada`. Sem FATAL/VerifyError.
- **Não feito / limite:** a etiqueta "Gravação dupla" da Galeria vem do próprio app Galeria, a partir das marcas SEF `Dual_Recording_Info` / `Dual_Recording_Group_Id` gravadas no vídeo. Não dá para renomear pelo lado da câmera, só tirar a marca (o que também tira o agrupamento A/B na Galeria). Ícone do botão "Alternar divisão" continua o de trocar lentes.
## v0.12-dualrear-a18c — 20/12/2026 13:57 *(COMPILADO — INSTALAÇÃO PENDENTE)*
- **APK:** `04_apks_e_chave/camera_ultra_dualrear_a18c.apk` (assinado com clone.jks). Mesmo código do a18b, com o botão AF/AE e o foco por lente **desligados por padrão** (`debug.clone.dualsel` passou a valer 0). Com isso a Gravação Dupla volta ao comportamento do a17b: o toque foca e expõe na lente da tela cheia, e o HAL leva a outra lente para a mesma distância.
- **Para religar o experimento:** `adb shell setprop debug.clone.dualsel 1`.

## v0.12-dualrear-a18 / a18b — 20/12/2026 13:48–13:55 *(TESTADO NO APARELHO — FOCO POR LENTE NÃO FUNCIONA NESSE MODO)*
- **Pedido:** cada lente da Gravação Dupla com foco, exposição e trava próprios, escolhendo a lente por um botão de alternar.
- **a18 (`Fx.dualSelApply`, `Fx.dualBtnEnsure`, `Fx.dualSelToggle`):** botão "AF/AE 1x" / "AF/AE 5x (PiP)" sobreposto à tela (decorView, lado direito, 20% da altura; `debug.clone.dualselbtny`). A lente escolhida recebe o que o app pede (toque, cadeado, EV) por `setPhysicalCameraKey`; a outra recebe o último estado salvo dela, com gatilho IDLE.
  - **Observado (teste do usuário, 13:49–13:51):** o botão aparece, alterna e o log registra cada troca (`dual3a: botao -> toque controla agora ...`). Mas a lente **não** escolhida continuou refocando: com a 1x escolhida, a 5x (`p7`) foi para `af=3` e depois `af=4` a cada toque (13:50:56 e 13:51:00). Com a 5x escolhida, a região de AF da 1x (`p5`) seguia o ponto tocado.
- **a18b:** a lente não escolhida passa a ter `AF_MODE=OFF` + `LENS_FOCUS_DISTANCE` = última distância medida (`dualFd`, lida em `dual3aResult`). Na lente principal (pA) isso também vai para a requisição lógica (`debug.clone.dualfreeze`: 1 = só físico, 2 = também lógico, 0 = desliga).
  - **Observado (13:55:51 e 13:55:55, par 1x + 3x, 1x escolhida):** o log mostra `3x congelada em 0.72D`, mas a 3x (`p6`) varreu e travou do mesmo jeito (`af=3` → `af=4`). A região de AF que a 3x informou (`3999,0 1x637`, `366,0 1375x982`) não é a enviada: é a região do toque, convertida pelo próprio HAL.
- **Conclusão:** nesta sessão (1 `CameraDevice("0")` lógico + 2 fluxos físicos) o HAL do S25 Ultra **ignora as chaves físicas de AF** (`AF_MODE`, `AF_TRIGGER`, `AF_REGIONS`) e aplica o AF da requisição lógica nas duas lentes. A exposição automática já é calculada separadamente por lente (ISO diferente em cada uma), mas o toque e o cadeado são um só. Foco independente exigiria abrir as lentes como câmeras separadas, o que esta arquitetura não faz.
- **Outra alteração:** `02_codigo_fonte/jv/compile.ps1` agora empacota as classes num jar antes do d8 (com as classes internas novas, a lista de arquivos estourava a linha de comando: "Linha de comando muito longa").
## v0.12-dualrear-a17b — 20/12/2026 13:42 *(COMPILADO E INSTALADO — AINDA NÃO TESTADO NO APARELHO)*
- **APK:** `04_apks_e_chave/camera_ultra_dualrear_a17b.apk` (assinado com clone.jks, 74.154.113 bytes). Instalado com outro app em primeiro plano.
- **Problema relatado:** na Gravação Dupla, depois de focar perto (no dedo), a lente 5x não voltava a focar o fundo ao tocar de novo.
- **Causa (log do a17):** a 5x era a lente da PiP (`p7`). O gatilho de AF do toque (`CONTROL_AF_TRIGGER=START`) da requisição lógica também chegava nela; ela ia para `af=3` (varredura ativa) e depois `af=4` (FOCUSED_LOCKED), presa em ~3,5 dioptrias. Em foco contínuo, um START trava a lente até receber CANCEL, e ninguém mandava CANCEL para a PiP.
- **Alteração:** `Fx.applyDual3a` (Java, sem smali novo): a lente da PiP (`pB`) recebe `AF_TRIGGER=CANCEL` sempre que a requisição traz um gatilho (START/CANCEL), e `IDLE` no resto. Também recebe `AE_LOCK=false`, `PRECAPTURE=IDLE` e EV 0, para não herdar o cadeado nem a barra de EV da lente principal.
- **Chave de desligamento:** `debug.clone.dualpipaf=0`.
- **Verificação:** compilado, build ok, instalado. **Não testado no aparelho** (celular em uso). Teste esperado: `dual3a: resultado p<pB>` nunca com `af=4` depois de um toque.
## v0.12-dualrear-a17 — 20/12/2026 13:36 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_dualrear_a17.apk` (= `camera_ultra_atual_instalado.apk`, assinado com clone.jks, 74.154.113 bytes).
- **Causa raiz do toque sem efeito na Gravação Dupla:** o próprio modo (`fd/g.q1()`) mandava `supportUiSet=[NONE]` para a interface de AE/AF (`AeAfPresenter: onAeAfRefreshRequested : supportUiSet=[NONE]`). Com isso o toque na prévia nunca chegava ao `AeAfController`; o espelhamento `applyDual3a` do a14 estava pronto, mas nunca recebia uma região de toque.
- **Alterações:**
  - `smali_classes2/fd/g.smali` (backup `smali_patches/smali_dual3a/fd_g.antes_dual3aui.smali`): em `q1()`, depois de `EnumSet.of(NONE)`, chama `Fx.dualAeAfUi(EnumSet)`, que devolve `[CIRCLE, LOCK_BUTTON, EV_SLIDER]` (o mesmo conjunto do modo Vídeo). Chave `debug.clone.dual3aui` (1 padrão; 0 volta ao NONE).
  - `smali_classes2/com/samsung/android/camera/core2/device/CamDevicePrevCaptureCallback.smali` (backup `CamDevicePrevCaptureCallback.antes_dual3aprobe.smali`): `onCaptureCompleted` chama `Fx.dual3aResult(TotalCaptureResult)`, que registra (só quando muda) estado de AF, foco em dioptrias, AE, exposição/ISO e região de AF de cada lente física. Desliga junto com `debug.clone.dual3a`.
- **Evidência no S25 Ultra (par p5 principal + p7 PiP):**
  - Toque em (1080,1900): `setTouchAfWithAe`, `activeRegion=Rect(2390, 700 - 2900, 1210)`, `dual3a: espelhado pA=5 afMode=1 trig=1`; resultado da p5: região passou de 1779,1182 para 2390,700, AF fez varredura (estado 3) e travou (estado 4, FOCUSED_LOCKED) com o foco indo de ~5,0 D para 1,0 D; `TOUCH_AE_AF_FOCUSED`.
  - Toque durante a gravação: AF trava na região tocada; gravação `STARTED`/`STOPPED` normal (`20261220_HORA_A/B.mp4`). O usuário também gravou e tocou em vários pontos (13:35:04–13:35:15): cada toque gerou `setTouchAfWithAe` e a gravação parou normal.
  - Zero `FATAL EXCEPTION`, `VerifyError`, `Invalid physical camera id`.
- **Limites atuais:** o toque foca/expõe só a lente principal (tela cheia). A lente da PiP fica em AF contínuo/AE automático (forçado em `applyDual3a`) e tocar na PiP arrasta a janela. Barra de EV: espelhada por código (`CONTROL_AE_EXPOSURE_COMPENSATION` em pA), não testada arrastando.
## Manutenção da pasta — 20/12/2026 13:21 *(só documentação e organização; nenhum APK novo, nada instalado)*
- **Fontes Java num lugar só:** `Fx.java`, `PassiveCamDevice.java` e `Reapply.java` mais novos (13:06 / 11:49, iguais aos da pasta de trabalho que gerou o a16) estavam em `02_codigo_fonte/jv/`, mas o `compile.ps1` compila `02_codigo_fonte/jv/cam/src/`, onde havia cópias antigas (Fx.java das 10:55, sem `clearMakerBuilders`). Copiados para `jv/cam/src/br/clone/` e removidas as cópias da raiz de `jv/`. Entradas antigas que citam `02_codigo_fonte/jv/Fx.java` referem-se agora a `02_codigo_fonte/jv/cam/src/br/clone/Fx.java`.
- **Texto corrompido corrigido:** as crases das entradas a4–a16 e do `CONTINUAR_HISTORICO.md` foram tratadas como escapes do PowerShell (crase+0, a, b, f, v, t, r, n), virando caracteres de controle e apagando letras (ex.: "4_apks", "econnect()", "pplyDual3a"). As letras foram restauradas; as crases de formatação dessas entradas não voltam. **Ao escrever no changelog por PowerShell, use aspas simples ou here-string `@'...'@`.**
- **Privacidade:** removido o número de série do aparelho de `guias_tecnicos/HANDOFF_8K.md` e `CONTINUAR_HISTORICO.md`. O histórico foi limpo em 25/12/2026.
- **Espaço:** apagados `camera_ultra_dualrear_a4`…`a15.apk` (intermediários, ~880 MB) e a cópia `smali_frontpano/camera_ultra_1834_sq1088_BOM.apk` (idêntica a `camera_ultra_estavel_sq1088.apk`). Mantidos: `a16` (= `camera_ultra_atual_instalado.apk`), `estavel_sq1088` e `assistente_ultra`. A pasta foi de 1,2 GB para ~240 MB.
## v0.12-dualrear-a16 — 20/12/2026 13:07 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a16.apk (assinado com clone.jks, 74.154.113 bytes)
- **Causa raiz corrigida (13:05:02.823):** ao trocar lente mantendo a mesma topologia (topoChanged=false, ex.: 1x + 3x → 1x + 5x), Fx.reconnect() não limpava mPreviewRequestBuilderMap / mRecordRequestBuilderMap, fazendo o Maker A reaproveitar o builder com physicalId antigo (Invalid physical camera id → crash/SHUTDOWN).
- **Alteração (02_codigo_fonte/jv/Fx.java):** reconnect() agora chama clearMakerBuilders(eng) antes de reconectar.
- **Evidência no S25 Ultra (13:07:50–51):** dual3a: createCaptureRequest physicalIds=[5, 7], dual3a: espelhado pA=5 afMode=3 ev=0 trig=0 reg=(x:0, y:0, w:4080, h:3060, wt:0), zero Invalid physical camera id, zero dual3a: IAE, zero SHUTDOWN|FATAL EXCEPTION|VerifyError.
## v0.12-dualrear-a15 — 20/12/2026 13:01 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a15.apk (assinado com clone.jks, 74.154.113 bytes)
- **Correção da expansão do PiP:** no a12, edit_file havia aplicado Fx.dualSefLens em 3 lugares de fd/g.smali (incluindo Lfd/e;->b:[I, que controla o estado expandido do PiP). Restaurado fd/g.smali a partir de fd_g.smali.antes_dualrear_sef.smali e aplicado o gancho **apenas** em Lfd/e;->c:[I (1 ocorrência).
- **Diagnóstico de 3A (02_codigo_fonte/jv/Fx.java):** dualPhysReqIds e applyDual3a agora logam createCaptureRequest physicalIds=..., afMode/reg e qualquer IllegalArgumentException (sem engolir silenciosamente).
- **Evidência no S25 Ultra (13:01:11–13:01:21):** zero SEF lens disparado fora da gravação, AeAfManager: onTouchAeStateChanged : touchAeState=DONE(1) e zero FATAL EXCEPTION|VerifyError|SHUTDOWN.
## v0.12-dualrear-a14 — 20/12/2026 12:55 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a14.apk (assinado com clone.jks, 74.154.113 bytes)
- **Objetivo:** Ativar AF/AE ao toque e compensação de exposição nas lentes físicas da Gravação Dupla (p2/p6/p7).
- **Alterações:**
  - 02_codigo_fonte/smali_patches/CamDeviceImpl.smali (backup CamDeviceImpl.smali.antes_dualrear_3a.smali): adicionado Fx.dualPhysReqIds(p0, p1) antes de createCaptureRequest em CamDeviceImpl.i(Set, int).
  - 02_codigo_fonte/jv/Fx.java: implementado dualPhysReqIds, physActiveRect, scaleRegions e applyDual3a (espelha AF_MODE, AF_REGIONS reescalado, AF_TRIGGER, AE_MODE, AE_REGIONS reescalado, AE_EXPOSURE_COMPENSATION, AE_LOCK, AE_PRECAPTURE_TRIGGER para pA via setPhysicalCameraKey, e mantém pB em CONTINUOUS_VIDEO/AE_ON + [30,30]). Chave: debug.clone.dual3a (1 padrão; 0 desliga).
- **Evidência no S25 Ultra (12:54:57–12:54:59):**
  - Toque na prévia (720, 1200) + gravação de 3 s: AeAfManager: onTouchAeStateChanged : touchAeState=DONE(1), DualRecordingV2Presenter: onRecordingEvent : STOPPED, zero Invalid camera request settings, zero FATAL EXCEPTION|VerifyError|SHUTDOWN.
## v0.12-dualrear-a13 — 20/12/2026 12:26 *(INSTALADO — aguardando teste de troca para a Frontal)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a13.apk (assinado com clone.jks, 74.154.113 bytes)
- **Causa raiz corrigida (12:18:15.257):** MakerBase faz cache dos CaptureRequest.Builder em mPreviewRequestBuilderMap / mRecordRequestBuilderMap indexados por camDevice.m(). No modo 2 traseiras, PassiveCamDevice.m() retorna "1" mas o builder vem da câmera 0; ao trocar para a Frontal via eng.E0(cur), o Maker B reaproveitava esse builder da câmera 0 no CamDeviceImpl-1 real → submitRequestList: Camera 1: Invalid camera request settings → PREVIEW_STARTING -> SHUTDOWN.
- **Alteração (02_codigo_fonte/jv/Fx.java):** adicionado clearMakerBuilders(eng) (limpa mPreviewRequestBuilderMap, mPictureRequestBuilderMap, mRecordRequestBuilderMap dos makers antes de eng.E0(cur) em smoothReopen).
## v0.12-dualrear-a12 — 20/12/2026 12:04 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a12.apk (assinado com clone.jks, 74.137.729 bytes)
- **Correções:**
  1. **Vídeo B de cabeça para baixo:** d9/s.smali (backup d9_s.smali.antes_dualrear_flip.smali) + Fx.dualRearFlip(I)I força MediaRecorder.semSetVideoFlip(0) no modo 2 traseiras.
  2. **Rótulo "Frontal" na Galeria:** fd/g.smali (backup fd_g.smali.antes_dualrear_sef.smali) + Fx.dualSefLens(I)I grava a tag SEF exata de cada lente (Back_Ultra_Wide, Back_Wide, Back_Tele, Back_Super_Tele, Front_Wide).
  3. **Flash branco ao entrar/sair da Frontal:** Fx.smoothReopen agora chama eng.E0(cur) (CommonEngine.switchCamera(cur)) nativamente atrás do efeito fosco PREVIEW_CHANGE, sem abrir Reapply (mantido apenas como fallback de erro).
- **Evidências medidas no S25 Ultra (12:04:06–12:04:15):**
  - logcat: dualrear: MediaRecorder.semSetVideoFlip 2 -> 0, dualrear: SEF lens 1 -> 4 (pid=6), DualRecordingV2Presenter: onRecordingEvent : STOPPED, 0 FATAL EXCEPTION|VerifyError.
  - SEF dos arquivos gravados: 20261220_HORA_A.mp4 (Dual_Recording_Info_Back_Wide) e 20261220_HORA_B.mp4 (Dual_Recording_Info_Back_Tele).
  - - **Publicação online (20/12/2026 12:20):** Repositório https://github.com/falaique/camera-ultra, painel web https://falaique.github.io/camera-ultra/ e 3 APKs na Release v0.12-dualrear-a12 (publicar.ps1 com trava anti-vazamento).
- **Não testado ainda:** Troca cross-topologia (2 traseiras ↔ Frontal) via switchCamera nativo pelo toque do usuário e AF/AE ao toque.
## v0.12-dualrear-a11 — 20/12/2026 11:51 *(INSTALADO — aguardando teste do usuário no aparelho)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a11.apk (assinado com clone.jks, 74.137.729 bytes)
- **Alterações:**
  - 02_codigo_fonte/jv/Fx.java: removido botão **⇄ Inverter**; linha **Principal** restrita às 4 traseiras (0,6x | 1x | 3x | 5x); applyDualChoice agora diferencia **mesma topologia** (usa reconnectMaker direto atrás do efeito fosco, sem Reapply) de **topologia diferente** (usa Reapply com timeout de segurança de 900 ms); debounce reduzido para 1,0 s; adicionado dualRearResetSession().
  - 02_codigo_fonte/jv/PassiveCamDevice.java: captureSession zera closedSent=false para reutilização no reconnectMaker; notifyClosed() chama Fx.dualRearResetSession().
  - 02_codigo_fonte/jv/Reapply.java: atraso reduzido de 150 ms para 20 ms, fundo transparente (0x00000000) e dimAmount=0f para eliminar o pop/flash branco.
## v0.12-dualrear-a10 — 20/12/2026 11:45 *(INSTALADO — aguardando teste manual de trocas ao vivo)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a10.apk (assinado com clone.jks, 74.137.729 bytes)
- **Causa raiz corrigida:** CamDeviceCaptureRequestGroup.smali reutiliza o mesmo CaptureRequest.Builder (v4) entre requisições/sessões e só fazia removeTarget para as superfícies de A, deixando B_prev da sessão anterior preso em v4 → CaptureRequest contains unconfigured Input/Output Surface! → PREVIEW_STARTING -> SHUTDOWN.
- **Alterações:**
  - 02_codigo_fonte/jv/Fx.java: adicionado dualAddedTargets (ThreadLocal) e dualRearAfterBuild(CaptureRequest.Builder) para remover B_prev/B_rec logo após Stereo.build(v4); reset completo de estado em dualOpenList antes do retorno precoce de !isDualRear().
  - 02_codigo_fonte/smali_patches/CamDeviceCaptureRequestGroup.smali (backup CamDeviceCaptureRequestGroup.smali.antes_dualrear_cleanup.smali): adicionado invoke-static {v4}, Lbr/clone/Fx;->dualRearAfterBuild(...)V após Stereo.build(v4).
- **Pendente:** Testar trocas ao vivo pelo botão Selec. lentes no aparelho (o script automático tocou em (720, 2248) mas o botão não estava nessa coordenada) e testar AF/AE ao toque.
## v0.12-dualrear-a9 — 20/12/2026 11:37 *(INSTALADO — diagnóstico de PREVIEW_STARTING -> SHUTDOWN)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a9.apk (assinado com clone.jks, 74.137.729 bytes)
- **Alteração (02_codigo_fonte/jv/Fx.java):** dualRearBuild passou a usar dualAttachedPrev/dualAttachedRec (capturados no momento exato em que dualPhysSession monta merged), descartando a hipótese de dualSubPrev sobrescrito após a sessão.
- **Evidência no S25 Ultra (11:37:11.067):**
  - Erro exato entre PREVIEW_STARTING e SHUTDOWN:
    E/StartPreviewRequest: Exception : startPreviewRepeating fail, cause: Invalid operation, cause: CaptureRequest contains unconfigured Input/Output Surface!
  - Mesmo com dualrear: sessao unica pA=6 pB=5 saidas: A(34/1920x1080->p6) A(34/3840x2160->p6) B_prev(34/1920x1080->p5) B_rec(34/3840x2160->p5) na sessão, alguma Surface do CaptureRequest não está sendo aceita como configurada na CameraCaptureSession no StartPreviewRequest.
## v0.12-dualrear-a8 — 20/12/2026 11:35 *(feito pelo Claude; INSTALADO — teste de trocas em andamento, ver "Estado" abaixo)*
APK: `04_apks_e_chave/camera_ultra_dualrear_a8.apk`. Mudou `Fx.java` e `PassiveCamDevice.java` (árvore `...\scratchpad\jv\cam\src\br\clone\`; copiar ambos para `02_codigo_fonte\jv\`). Nenhum smali novo.

### VERIFICADO no a7 (11:25): gravação 2 traseiras SALVA
- Log: `dualrear: requisicao intent=3 -> +B_rec`, `onRecordingEvent : STOPPED` (antes era CANCELLED). Arquivos `DCIM/Camera/20261220_HORA_A.mp4` (31 MB) e `_B.mp4` (30 MB), par 1x+0,6x, opção arquivos separados. Falta conferir: lente certa em cada arquivo, e o modo arquivo único.

### VERIFICADO no a7: a transição fosca agora reabre (log `transicao -> reabrindo cameras para o novo par` + pause/resume)
- MAS a reabertura caía em SHUTDOWN. Causa real do "trava / só funciona fechando o app" (achada no log 11:25:39):
  `ConnectMakerRequest Exception: IllegalStateException: invalid state transition: current CONNECTED state -> next CONNECTING state` → `CommonEngine CONNECTING -> SHUTDOWN`.
  No fechamento, só o Maker A recebe `onDeviceClosed` (CamDeviceImpl-0 posta o callback). O **Maker B (PassiveCamDevice) nunca recebe o fechamento** e fica em `CONNECTED`; na reabertura não pode ir para CONNECTING. Fechando o app os makers são recriados, por isso "funciona depois de fechar".
- **Correção (a8):**
  1. `PassiveCamDevice.notifyClosed()` agora é SÍNCRONO (antes era `mainH.post`, que rodava depois da reabertura) e tem trava `closedSent`/`isClosedSent()` para não repetir.
  2. `Fx.dualOpenList` (gancho em u8/a.g, roda no início de toda abertura): antes de zerar `dualSubDev`, se o passivo anterior existe e não enviou o fechamento, chama `old.notifyClosed()` (log `dualrear: fechando PassiveCamDevice anterior antes de reabrir`). Vale também quando o novo par tem a Frontal (aí `dualSubDev = null`).
  3. (a8, inócuo) também em `dualRearSubDevice` antes de criar um passivo novo.
  - ATENÇÃO para quem continuar: `captureSession()` do PassiveCamDevice deve zerar `closedSent=false` quando receber sessão nova SE o mesmo objeto passivo for reutilizado (hoje cada abertura cria um passivo novo, então ok).

### Resultado do teste a8 (11:31) — PARCIAL, continuar daqui
- Troca para 5x+1x: `fechando PassiveCamDevice anterior` + `PassiveCamDevice onDeviceClosed entregue` OK e o erro `CONNECTED -> CONNECTING` SUMIU.
- Mas agora cai MAIS ADIANTE: `CommonEngine: PREVIEW_STARTING -> SHUTDOWN` (as trocas seguintes do script não fizeram nada porque a câmera já estava em SHUTDOWN).
- O log com a causa se perdeu (o script fazia `logcat -c` a cada troca). PRÓXIMO PASSO: repetir UMA troca sem limpar o log e procurar, entre `-> PREVIEW_STARTING` e `SHUTDOWN`, a exceção de `PrepareStartPreviewRequest`/`StartPreviewRequest`/`MultiTaskExecutor`/`DualRecordingVideoMaker`. Suspeitas: (1) o Maker B passivo não recebe `onConfigured`/`onReady` da sessão nova (o `wrapCb` em `dualPhysSession` usa `dualSubDev` capturado ANTES — conferir que é o passivo NOVO); (2) `getMakerPublicSettings: maker setting is not exist` (já visto antes com id errado em `PassiveCamDevice.m()`); (3) o caminho "Maker A chega antes do B" (adiar createCaptureSession) — ver se aparece `adiando createCaptureSession` e depois `createCaptureSession adiado disparado`.
- Para voltar ao comportamento anterior sem perder a gravação: `adb shell setprop debug.clone.dualrear 0` (desliga 2 traseiras) — a correção da gravação (+B_rec) e do fechamento do passivo continuam valendo.
### Estado / próximo passo (para o Gemini continuar)
- Rodar o teste de aceite de trocas (script: abrir Gravação Dupla, tocar "Selec. lentes" (720,2292), tocar chip: Principal y=2691 x=188/453/719/985/1251 = 0,6x/1x/3x/5x/Frontal; PiP y=2944) e conferir por troca: `fechando PassiveCamDevice anterior`, `PassiveCamDevice onDeviceClosed entregue`, `-> PREVIEWING`, e NENHUM `invalid state transition`/`SHUTDOWN`.
- Se ainda der `CONNECTED -> CONNECTING`: confirmar no log se o `onDeviceClosed` do passivo chegou ANTES do `connectCamDevice` do Maker B; se o passivo não tinha `sessCb` (cb null), o fechamento não é entregue — então guardar o callback também em `connectCamDevice`.
- Depois: gravar em cada par (2 traseiras e com frontal) e conferir os arquivos; botão Inverter; AF/AE ao toque (pendente: regiões/trigger via `setPhysicalCameraKey` da lente principal); refazer a interface do seletor (usuário não gostou).
- Testes desta sessão deixaram em DCIM/Camera: fotos 20261220_HORA/112404 (sem querer) e vídeos 20261220_HORA_A/_B.
## v0.12-dualrear-a7 — 20/12/2026 11:23 *(feito pelo Claude; INSTALADO — gravação e troca de lentes AINDA NÃO verificadas)*
APK: `04_apks_e_chave/camera_ultra_dualrear_a7.apk` (build_agy.ps1, clone.jks). Só `Fx.java` mudou (árvore de trabalho `...\scratchpad\jv\cam\src\br\clone\Fx.java`; nenhum smali novo).

### Bug 1 — vídeo da Gravação Dupla (2 traseiras) não salva
- **Causa (log 11:21, par p5+p2, opção arquivos separados):** o gravador da lente B recebeu **0 quadros de vídeo** (`MPEG4Writer: 0 frames ... Video track stopped. Status:-1007`), enquanto o de A gravou normal. Com um arquivo inválido o app **cancela a gravação inteira** (`DualRecordingV2Presenter: onRecordingEvent : CANCELLED`), por isso nada aparece na galeria.
- O motivo: `Fx.dualRearBuild` adicionava só `dualSubPrev` às requisições; a superfície de gravação de B (`dualSubRec`) estava na sessão mas nenhuma requisição a alimentava (comentário "reservado para Etapa B").
- **Correção:** `dualRearBuild` agora também faz `addTarget(dualSubRec)` quando a requisição é de gravação (`CONTROL_CAPTURE_INTENT == VIDEO_RECORD`). Na prévia não (o MediaRecorder de B ainda não começou). Log novo: `dualrear: requisicao intent=N [-> +B_rec]` (só quando muda).
- Chave nova: `debug.clone.dualrecb` (padrão 1; `0` = não alimenta B_rec, comportamento antigo).
- **A verificar:** gravar 5–10 s em 2 traseiras e conferir: log com `+B_rec`, nenhum `-1007`/`CANCELLED`, 2 arquivos em DCIM/Camera com a lente certa em cada. Se o intent da gravação não vier como VIDEO_RECORD (ver o log), trocar o critério.
- Também testar no modo arquivo único (SAVE_OPTION merged).

### Bug 2 — transição fosca "vai e não volta" ao trocar lentes
- **Causa:** `applyDualChoice` → `smoothReopen` (PREVIEW_CHANGE); ao fim da animação o callback chamava `reconnect()`, que só reinicia os makers nos MESMOS devices. Trocar o par muda quais câmeras abrem (só 0 em 2 traseiras; 0+1 com frontal), então a câmera não reabria e a tela ficava fosca.
- **Correção:** flag `dualReopenPending`; na troca de par, o callback da animação chama `reopenLater(0)` (Reapply = pause/resume, igual a fechar/abrir o app) em vez de `reconnect`. Segurança: se a animação não chamar de volta em 1,5 s, reabre mesmo assim. Logs: `dualrear: transicao -> reabrindo cameras para o novo par` / `transicao sem retorno -> reabrindo`.
- **A verificar:** trocar pares várias vezes (2 traseiras ↔ com frontal ↔ outro par de traseiras) e o botão Inverter; a tela tem de sair do fosco já na lente nova, sem fechar o app.

### Pendentes (não mexidos)
- Interface do seletor de lentes: usuário não gostou; refazer.
- AF/AE por toque não respondem na sessão de 2 físicas (provável: regiões/trigger precisam ir por `setPhysicalCameraKey` para a lente principal).
- Observação de teste: 2 fotos de teste foram tiradas sem querer às 11:23–11:24 (DCIM/Camera/20261220_HORA.jpg e 20261220_HORA.jpg/.dng) porque a câmera reabriu no modo Foto após instalar.
## v0.12-dualrear-a6 — 20/12/2026 11:16 *(Instalado — aguardando teste do usuário)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a6.apk (assinado com clone.jks, 74.137.729 bytes)
- **Alteração (02_codigo_fonte/jv/Fx.java):** applyDualChoice agora usa smoothReopen(lastCam) (PreviewAnimationLayerManager com PREVIEW_CHANGE, mesma animação fosca de troca de resolução) com fallback para reopenLater(80) se falhar.
## v0.12-dualrear-a5 — 20/12/2026 11:12 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a5.apk (assinado com clone.jks, 74.137.729 bytes)
- **Causa raiz corrigida:** Quando o usuário selecionava Frontal na linha **Principal** (ou invertia Frontal + traseira), pA ficava "F", mas isDualRear() só checava pB != "F", tentando abrir "F" como físico da câmera 0 → onCamDeviceConnectFailed → SHUTDOWN.
- **Alterações (02_codigo_fonte/jv/Fx.java):** isDualRear() agora exige !"F".equals(getDualPhys()) && !"F".equals(getDualPhysB()); dualPhysSession() usa pB quando pA for "F".
- **Evidência no S25 Ultra:** Teste com par pF + p5 salvo abriu ambos os fluxos sem SHUTDOWN (DualRecordingVideoMaker: onPrevRepeatingRequestApplied - 1stPrevRepeatingRequest : 0 em ambos os makers, 0 erros).
## v0.12-dualrear-a4 — 20/12/2026 11:05 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** 04_apks_e_chave/camera_ultra_dualrear_a4.apk (assinado com clone.jks, 74.137.729 bytes)
- **Objetivo:** Eliminar deadlock ao trocar lentes na Gravação Dupla e substituir os Spinners por painel One UI com aplicação ao tocar.
- **Arquivos alterados:**
  - 02_codigo_fonte/jv/Fx.java: removido dualRearLatch (CountDownLatch); dualPhysSession adia createCaptureSession via dualPendingCam/dualPendingSc e dualRearRegisterSub dispara após o Maker B; dualBlockLens redesenhado com painel escuro (#1E1E1E, destaque #FFD500), duas linhas (**Principal** e **Janela (PiP)** com 0,6x | 1x | 3x | 5x | Frontal), desabilitação da lente duplicada, botão **⇄ Inverter**, aplicação ao tocar e debounce por timestamp (2,5 s).
  - 02_codigo_fonte/smali_patches/CamDeviceImpl.smali (backup CamDeviceImpl.smali.antes_dualrear_defer.smali): if-eqz v5, :cond_dualrear_defer pulando createCaptureSession quando Fx.dualPhysSession retorna null.
- **Chaves:** debug.clone.dualrear (1 padrão; 0 desliga), debug.clone.dualphys (1 padrão; 0 desliga).
- **Evidências medidas no S25 Ultra:**
  - **Estresse (a3):** 10 ciclos pause/resume seguidos na Gravação Dupla com **0 SHUTDOWN**, **0 barreira expirou**, **0 ANR** e **0 FATAL EXCEPTION**.
  - **UI (a4):** Print do painel verificado no aparelho (e apagado em seguida): Atual: 5x + 0,6x, chips amarelos nos selecionados e chips opostos desabilitados.
  - - **Publicação online (20/12/2026 12:20):** Repositório https://github.com/falaique/camera-ultra, painel web https://falaique.github.io/camera-ultra/ e 3 APKs na Release v0.12-dualrear-a12 (publicar.ps1 com trava anti-vazamento).
- **Não testado ainda:** Gravação real de 2 lentes traseiras (**Etapa B**, aguardando aprovação do usuário).

---
## v0.11-dualrear-a2 — 20/12/2026 10:46 *(VERIFICADO NO APARELHO — APK atual instalado)*
- **APK:** `04_apks_e_chave/camera_ultra_atual_instalado.apk` (origem: `camera_ultra_dualrear_a2.apk`)
- **Objetivo:** Passo 3 — Etapa A (prévia simultânea de 2 lentes traseiras na Gravação Dupla usando 1 único `CameraDevice("0")` + `PassiveCamDevice`).
- **Causa raiz corrigida:** `PassiveCamDevice.m()` retornava `"0"` em vez de `"1"`, sobrescrevendo `MakerPublicSettings` do Maker A em `u8/n.d` e causando `NullPointerException` -> `SHUTDOWN`.
- **Arquivos alterados:** `PassiveCamDevice.java`, `Fx.java`, `u8/a.smali`, `CamDeviceImpl.smali`, `CamDeviceCaptureRequestGroup$Policy.smali`, `x8/p.smali` (backups em `02_codigo_fonte/smali_patches/smali_dualrear/`).
- **Chave:** `debug.clone.dualrear` (`1` padrão; `0` desliga).
- **Evidência no aparelho:**
  - `logcat`: `dualrear: abrindo somente camera 0 (par p7 + p5)`, `dualrear: sessao unica pA=7 pB=5 saidas: A(34/1920x1080->p7) A(34/3840x2160->p7) B_prev(34/1920x1080->p5) B_rec(34/3840x2160->p5)`, `DualRecordingVideoMaker: onPrevRepeatingRequestApplied`.
  - Zero `FATAL EXCEPTION`, `VerifyError`, `CameraError` ou `NullPointerException`.
  - Print temporário verificado (e apagado): prévia principal Tele 5x (`p7`) + PiP Principal 1x (`p5`), ao vivo, sem espelhamento.
- **Limitação observada pelo usuário:** Travamento intermitente ao aplicar nova seleção de lentes (corrigido em v0.12-wip) e UI de `Spinner` pouco prática.

---

## v0.10-probemax — 20/12/2026 07:40 *(SONDA DIAGNÓSTICA — nada integrado)*
- **Objetivo:** Mapear o limite máximo de lentes simultâneas e encoders no S25 Ultra (`Fx.probeMax`).
- **Evidências (`05_testes_e_evidencias/probemax_20261220.csv` e `.log`, `crop_8k_vs_4k.png`):**
  - Teto do Snapdragon 8 Elite (Triple-ISP): **3 sensores simultâneos** (`3 traseiras` ou `2 traseiras + Frontal` até `3x4K30` cravados em `29,9 fps`). 4 ou 5 sensores derrubam `ICameraProvider`.
  - **8K (`7680x4320`) nativo real** confirmado no físico `5` (`W`): `29,2 fps` sozinho e `8K30 (W) + 1080p30 (Frontal)`; nitidez medida `1,83x` superior ao 4K ampliado.

---

## v0.9-dualphys — 20/12/2026 07:10 *(VERIFICADO NO APARELHO)*
- **APK:** `camera_ultra_0706_dualphys.apk`
- **Objetivo:** Gravação Dupla com qualquer traseira (`UW 0.6x / W 1x / T3 3x / T5 5x`) + `Frontal` em **4K30** via `OutputConfiguration.setPhysicalCameraId()` na câmera lógica `0`.
- **Arquivos:** `Fx.java` (`dualPhysSession`, `dualBlockLens`), `CamDeviceImpl.smali`, `fd/k.smali` (backups em `smali_dualphys/`).
- **Chave:** `debug.clone.dualphys` (`1` padrão; `0` desliga).
- **Evidência no aparelho:** 4 lentes ativas em 4K; gravação real de 2 min em 4K (`UW + Frontal`): `3840x2160`, `30.0 fps`, 0 avisos térmicos (`BAT 36,0->37,3 °C`).

---

## v0.8-dualrec-fix — 20/12/2026 06:34 *(VERIFICADO NO APARELHO)*
- **APK:** `camera_ultra_0651_dualrec_safe.apk`
- **Objetivo:** Corrigir crash ao abrir Gravação Dupla (`BACK_WIDE` + `FRONT` excedia custo `102 > 100`, `ERROR_MAX_CAMERAS_IN_USE`).
- **Solução:** `Fx.dualPair` força o par concorrente `[BACK, FRONT]` (`0` antes de `1`) e `Fx.dualBlockLens` protege `Selec. lentes`.
- **Chave:** `debug.clone.dualrec` (`1` padrão; `0` desliga).

---

## v0.7-vozmusica — 20/12/2026 06:18 *(VERIFICADO NO APARELHO)*
- **APK:** `camera_ultra_0616_vozmusica.apk`
- **Objetivo:** Impedir que o reconhecimento de voz (`com.google.android.tts`) pause música em reprodução ao abrir a câmera.
- **Arquivos:** `Voice.java` (`AudioManager.isMusicActive()`, backup `smali_vozmusica/Voice.antes_musica.java`). Zero smali alterado.
- **Chave:** `debug.clone.vozmusica` (`1` padrão; `0` desliga).

---

## v0.6-frontpano — 20/12/2026 06:12 *(VERIFICADO NO APARELHO)*
- **APK:** `camera_ultra_0608_frontpano.apk`
- **Objetivo:** Habilitar modo Panorama (id `5`) na câmera frontal (`CameraDevice-1`, 4000x3000) com miniatura orientada corretamente.
- **Arquivos:** `Fx.java` (`vmap`, `panoFront`, `panoLens`, `panoIsFront`, `panoMatrix`), `te/f1.smali`, `rd/q.smali`, `oe/t.smali`, `v8/q.smali` (backups em `smali_frontpano/`).
- **Chave:** `debug.clone.frontpano` (`1` padrão; `0` desliga).

---

## v0.5-sq1088 — 19/12/2026 18:34 *(BASELINE ESTÁVEL)*
- **APK:** `04_apks_e_chave/camera_ultra_estavel_sq1088.apk` (origem: `camera_ultra_1834_sq1088.apk`)
- **Marcos acumulados até aqui:**
  - **Proporção / Open Gate:** linha `Proporção` (`16:9 | 4:3 | 1:1 | Full`) no painel de tamanho; 4K 4:3 (`3840x2880` 30fps ~92 Mbps) e 1080p 4:3 (`1920x1440`) traseira e frontal; `1:1 "1080p"` = `1088x1088` a `12 Mbps` com memória de tamanho.
  - **Palma frontal:** `ArcPalmNode` reativado (`Fx.palmCaps`), contagem regressiva e foto verificadas.
  - **Voz sem bipe:** `Voice.java` silencia `USAGE_NOTIFICATION_EVENT` durante a escuta e restaura ao sair.
  - **Estabilização v3:** painel único (`Desligado | Suave | Super estável | Trava de horizonte`), abertura padrão em Suave, 1x real no Super/Trava.
  - **Atalho 1,5x suave** + **Ícones/modos ocultos** (`br.clone.Ocultos` + `Assistente Ultra`).
  - **Timelapse 5x nativo** (híbrido HAL video + `setCaptureRate`, `a9/k.smali` adiando troca durante gravação).
  - **1080p240 High-Speed** (`Fx$Sess` / `SessionConfiguration` tipo 1, ~230 fps médios).
