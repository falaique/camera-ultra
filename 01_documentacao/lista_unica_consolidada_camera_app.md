# Lista única consolidada — Camera Ultra (`br.camera.ultra` + `br.camera.ultraassistant`)

Consolidada em 24/12/2026. **Arquivo-base preservado (não alterado):** `01_documentacao\lista_prioridades_camera_app.md`.
Resultado do cruzamento do texto do usuário com a lista-base de 24/12, `CHANGELOG_AUDITAVEL.md` (v0.5 → fix57), `CONTINUAR.md`, `CONTINUAR_HISTORICO.md`, handoffs e guias técnicos.
Itens novos estão marcados com **[NOVO]**; itens que pareciam pendentes no texto do usuário mas já foram feitos estão marcados com **[JÁ FEITO]**.

**Marcas:** `[ ]` aberto · `[~]` feito em parte ou falta confirmar · `[x]` feito · `[-]` descartado ou inviável por decisão/limitação.
**Regra do Ique:** todo teste é feito em **todas as lentes/câmeras (0,6x, 1x, 3x, 5x e frontal)**.
**Escopo:** `br.camera.ultra` + `br.camera.ultraassistant`, SM-S938B (S25 Ultra), Android 17 / One UI 9.0, **sem root, sem chave de plataforma Samsung**. Não mexer em `br.clone.camera`, `br.clone.camer2`, no app oficial da Samsung nem no projeto Blackmagic (sessão separada). Toda modificação exige atualizar `02_codigo_fonte\`, `04_apks_e_chave\` e `CHANGELOG_AUDITAVEL.md`, assinar com `clone.jks`, guardar backups `.antes_*.smali` e verificar no aparelho. **Não publicar no GitHub sem pedido explícito.**

---

## Avisos críticos antes de começar (divergências do texto do usuário × estado atual)

1. **[JÁ FEITO, não refazer]** Timelapse 5x nativo, RAW na frontal, 1440p, 24/30/60/120/240 fps, música não pausar ao abrir, voz sem bipe, panorâmica frontal, gravação dupla 2 traseiras + frontal, LOG e estabilização na simultânea — todos implementados e verificados entre 17/12 e 20/12. Detalhes em §12.
2. **[CONFLITO DE DECISÃO]** **50/200 MP** (`[-]`, 24/12) e **Noturno automático/lua no Foto** (`[-]`, 23/12) foram descartados por decisão do Ique. Se ainda quiser lua Off/Auto/Max, confirmar antes: no S25U o seletor nativo é binário e o "Max" é do S26U (f/1,4); o caminho no clone é `SUPER_NIGHT_HANDHELD_MAX = 0x54` (`0x53` e `0x56` travam o clone). O Foto hoje é fixo em 12 MP com botão de proporção (fix45), incompatível com 50/200 MP.
3. **[-] "HAL de câmera transcrever ou clonar" é inviável neste escopo** — sem root não há `SYSTEM_CAMERA`, injeção no HAL/`cameraserver`, Binder `SCameraService`/`SCameraXService` nem SDK v1. O que é possível são as **4 camadas de fallback** (§16). Trancas reais: (1) `checkCameraClient()` filtra por **nome de pacote** (`com.samsung.*`), não assinatura; (2) `CameraDevice.setParameters(String)` via `HiddenApiBypass` sem root; (3) vendor tags + `shootingmode=39` + nós nativos `SecAiHighResNode`/`libTetraSR10` (200 MP real depende de JNI nos nós e ~300–400 MB/frame).
4. **Filtro a partir de foto existente:** no histórico houve patch (`receiver/b.smali` → `Caps.startService` captura `RuntimeException`) que evitava o crash, mas o efeito "não funciona, prioridade baixa". O texto do usuário pede "crash ao criar filtro com foto já existente (ou remover a função)" — decidir: confirmar crash no build atual, corrigir ou remover a função.

---

## 0. Em andamento

- [~] **ISO de 10 a 12800** em todas as lentes. A fix56 estendeu a faixa para 12–6400, mas o seletor fecha o app no topo (defeito da própria fix56). Causa achada; a fix57 (`camera_ultra_v013_fix57_iso.apk`, 24/12 08:17) passou `ge/r.smali` a usar `IsoDial.faixa` e validação por `IsoDialTest.java`/`iso_tabela.ps1` (10–12800; principal 12–12800, 3x 50–12800, frontal 25–6400), **sem confirmação no aparelho**. Sensor declara teto 3200 mas o HAL obedece 6400 (`Fx.isoTeto`); ISO mínimo real na principal é 12. **[NOVO] fix56/fix57 ainda não registradas no `CHANGELOG_AUDITAVEL.md`, e `IsoDial.java` não está na pasta oficial `02_codigo_fonte\`.**

## 1. Defeitos abertos

Itens da base:
- [ ] **Noturno, frontal:** o botão de lanterna aparece e fica piscando. Na frontal ele não deve aparecer. (24/12)
- [ ] **Gravação simultânea com LOG:** uma das imagens do preview fica na orientação errada. A gravação sai normal. (24/12)
- [ ] **Vídeo, frontal:** a pinça de zoom é recusada, embora o botão de zoom funcione. Liberar. (24/12) — **[NOVO]** botões 1x/1,5x e "zoom livre" já foram medidos em build anterior; falta especificamente a **pinça** (`FrontZoom`/patch `v9/a.b`).
- [ ] **Balanço de branco** puxa para verde/magenta. Corrigir e avaliar controle verde/magenta junto do amarelo/azul.
- [ ] **Video Pro:** travamento e atraso ao entrar no modo.
- [ ] **Enquadramento automático** (aba de vídeo): o app fecha ao ativar. Não retestado desde o relato.
- [ ] **Primeira exposição ao abrir:** no Foto fica travada até tocar na tela (`Camera_3A_AE_AF_Spec.md`: `AE_MODE`/`AE_LOCK`/`AE_REGIONS`). Não retestado.
- [ ] **Ícone de estabilização:** mostra "ligada" (amarelo) mesmo desligada. Falta conferir.
- [ ] **Retrato:** desfoque não funciona na traseira (Foto) nem no Vídeo retrato; iluminação de estúdio quebrada na frontal. **[NOVO — atualização]** no build de 18–19/12 o retrato traseiro já teve `bokeh effect is applied` medido e passou a usar motor estéreo de 2 lentes (`Stereo.java`, físicas 5+2, ~8 mapas/s, autocalibração); conferir no build atual e trocar a média em caixa da prévia (`Depth.previewBlur`, grade 360) por bokeh/GPU. "Iluminação de estúdio" = extensão `FACE_RETOUCH` (presente neste aparelho).
- [ ] **Digitalização de documentos** na interface de foto não funciona.
- [ ] **Live Photo** deve desligar sozinho ao ligar o RAW (e o contrário). **[NOVO]** só a direção RAW→movimento foi confirmada; falta confirmar movimento→RAW (`Caps.setting`/`rawOn`/`putPref`).
- [ ] **Prévia diferente da foto:** estouro e oscilação de exposição, principalmente na frontal.
- [ ] **Ruído na frontal no escuro** ainda pior que no app nativo.

**[NOVO] Defeitos do texto do usuário que não constam na base:**
- [ ] **Crash ao criar filtro com foto já existente** (ou remover a função). Ver aviso 4 acima.
- [ ] **HDR10+ engasgando** (em vídeo). Histórico: HDR10+ UHD60 perdeu 4 de 960 quadros; HDR10+ foi removido do Assistente. Corrigir ou retirar do vídeo HDR.
- [ ] **Travamento ao alternar zoom com troca de lente** (ex.: 0,8→1,5 e 0,6→1→0,6). Investigar `adaptiveLensMode` (o HAL congela o clone; `debug.clone.fe=0` devolve o recurso), `Caps.zoomAdd`/`zoomTap` e a troca de `physicalCameraId` na sessão.
- [ ] **Câmera lenta 3x/5x usa recorte digital da 1x**, não as lentes nativas. Histórico: high-speed só abre no sensor principal; "sem solução" em 18/12. Definir se aceita recorte com rótulo claro, se desativa o atalho 3x/5x no high-speed ou se tenta caminho alternativo.

## 2. Fundir o Pro no Foto (objetivo principal)

Já no Foto: barra ISO/velocidade/EV/foco/WB, travas de AF e AE separadas (só na traseira), RAW e bracketing.
- [ ] Trazer o **histograma** para o Foto.
- [ ] Trazer **zebra** e **false color**.
- [ ] Trazer os **modos de medição:** pontual, matricial e centro ponderada.
- [ ] Depois disso, esconder o modo Pro e garantir que o app não reabra nele.

## 3. Camera Assistant: limites no modo Auto

Vale para a câmera inteira (foto e vídeo), menos nos modos que precisam de tempos especiais, como o Noturno.
- [ ] ISO mínimo e máximo quando está em Auto.
- [ ] Obturador mínimo e máximo quando está em Auto (velocidade mínima e ISO máximo em todos os modos, inclusive na frontal).

## 4. RAW e recursos do ProShot

- [ ] **Redução de ruído e nitidez no RAW**, como no ProShot (editável depois); chave no menu da câmera ou no Assistant, junto da nitidez/redução de ruído do JPG (que hoje só afeta o JPG). **[NOVO]** o ganho do ProShot vem das chaves de request em volta do RAW (`HOT_PIXEL_MODE`, `SHADING_MODE`, `COLOR_CORRECTION_ABERRATION_MODE`, `DISTORTION_CORRECTION_MODE`, `STATISTICS_LENS_SHADING_MAP_MODE`, `TONEMAP_MODE`). Estender `br.clone.Tune` com essas chaves.
- [ ] **"Melhorar automaticamente"** do ProShot (age no JPG capturado junto do RAW): ver o que faz e se serve.
- [ ] **Botão de brilho máximo** da tela durante o uso do app, ligado ou desligado pelo usuário. **[NOVO]** implementado só em outro PC (`Sem`/brilho/flash de tela), a portar; complementa o fix50 (brilho máx só no disparo frontal) e o pedido histórico de "aumentar o brilho da tela ao máximo durante a captura no Noturno frontal, como o original faz".
- [ ] **HDR junto do RAW:** um modo em que o alcance dinâmico do HDR da Samsung venha junto do RAW, mesmo que por outro caminho ou com captura mais lenta. Testar fundir 3 quadros do bracketing RAW num JPG final. (`fix41–43` de juntar JPG+HDR e RAW não ficaram: `-38` fecha o app; `-32` Broken pipe; `fix43` JPG multiframe mas T/ST sem troca de lente e UW sem DNG.)
- [ ] **Ajustar o bracketing DNG** conforme as descobertas abaixo (24/12).
- [ ] **Fusão dos quadros do bracketing:** ver como o `EB CAMERA.apk` funde e aproveitar no HDR junto do RAW e no light painting.
- [ ] **Pastas de salvamento** (como no ProShot): pasta escolhida pelo usuário inclusive externa; fotos e vídeos separados; JPG e RAW em pastas distintas; LOG e não LOG em pastas distintas.
- [ ] **Light painting:** estudar Luz, Água, Estrelas e Bulb do ProShot (empilhamento), ver se é parecido com o Noturno; criar modo próprio ou função dentro do Noturno.
- [ ] **RAW simultâneo com várias lentes** (teste): 0,6x+1x; depois 0,6x+1x+3x com os mesmos ajustes. É só teste; o padrão das lentes no app não muda.
- **[NOVO] Metadados DNG:** escrever `NoiseProfile` (51041), `BaselineExposure` (50730) e usar `SENSOR_DYNAMIC_BLACK_LEVEL`/`SENSOR_BLACK_LEVEL_PATTERN` e `SENSOR_DYNAMIC_WHITE_LEVEL`/`SENSOR_INFO_WHITE_LEVEL` (parcialmente corrigidos em 18/12; conferir no build atual). Teto do HAL sem `SYSTEM_CAMERA`: **12 MP (4080×3060)** — o clone escreve TIFF/IFD manual, não usa `DngCreator`. WB zerado na UW corrigido por `Quad.seen`.

  **Descobertas que devem guiar o ajuste do bracketing** (medidas na UW do SM-S938B, f/1,9 fixo):
  1. Alcance real EV100 ≈ 17,7 (1/12000 s, ISO 20) → ≈ 2,7 (1,41 s, ISO 40), ~15 EV. Em 7×3 EV (18 EV pedidos), BKT1 e BKT2 saíram a 0,07 EV um do outro.
  2. Cada quadro tem ~8–9 stops úteis (10 bits: WhiteLevel 1023 / BlackLevel 64); passo ≥2 EV no HDR.
  3. ISO 20→40 custou ~1 stop de ruído e foi aplicado em 5 dos 7 quadros. Segurar ISO 20 até o obturador passar do limite de borrão (~1/15–1/30 s na UW sem OIS), só então subir para 40, arredondado (sem ISO 21).

  | Quadros | Passo | Alcance | Perfil |
  |---|---|---|---|
  | 3 | 3 EV | 6 EV | rápido, sem subir ISO, protege altas luzes; sombras limitadas |
  | 5 | 3 EV | 12 EV | melhor equilíbrio |
  | 7 | 2,5 EV | 15 EV | usa todo o alcance, só os 3 últimos sobem a ISO 40 |

  Regras: limitar e redistribuir, nunca repetir exposição; priorizar altas luzes; passo mínimo ~2 EV no HDR (0,5–1,5 EV só para média de ruído); **gravar no DNG fundido a lista de exposições de todos os quadros** (tag privada ou XMP) — hoje só fica o EXIF do quadro mais curto + `BaselineExposure +7,52 EV`. Calcular o alcance por lente.

## 5. Noturno e flash

- [ ] **Noturno com RAW** empilhado em longa exposição, sem mexer no que já funciona.
- [ ] **Testes de flash e lanterna no Noturno:** primeiro quadro com flash + quadros longos sem flash fundidos, ou flash só no último; intensidades da lanterna; lanterna fraca/média/forte nos quadros do meio; tempo de captura diferente por quadro.
- [ ] **Flash frontal:** círculo preto maior (pixels apagados) em volta da câmera frontal quando a tela acende, para a luz não vazar na lente.
- [ ] **Empilhamento no Noturno** em 0,6x, 3x e 5x: desde a fix46 essas lentes salvam com um quadro só.
- [ ] Novo Noturno dedicado como modo de **astrofotografia** (funções do Expert RAW). **[NOVO]** documento `S25U_Lentes_SuperBinning.md`: binning digital 2×2 → 3,00/3,12 MP permite empilhar 20–60 quadros com ~75% menos RAM/GPU; útil para astro/stacking, timelapse noturno e vídeo noturno 1080p/2K; não faz sentido em 4K/8K nem no Auto diurno.

## 6. Panorama

- [ ] **Estabilização**, principalmente na frontal, que sai sempre tremida.
- [~] **Exposição automática** durante a varredura, com opção de travar exposição/foco. A fix55 corrigiu só a medição da prévia na frontal.
- [ ] **Explicar ao Ique** como o panorama funciona hoje (vídeo cujos quadros são fundidos?) e se dá para usar 8K, 4K ou HDR para ter mais resolução final.

## 7. Vídeo e timelapse

Itens da base:
- [ ] **Controles manuais no vídeo normal** (consertar e trazer os do Video Pro; conferir sempre a câmera oficial).
- [ ] **Travar o balanço de branco** depois que a gravação começa.
- [ ] **Obturador mais lento que 1/30** no vídeo.
- [ ] **FPS automático:** em pouca luz baixar para 24 fps e voltar quando a luz aumentar. **[NOVO]** compilado em 19/12, nunca testado gravando.
- [ ] **Menu de áudio no topo** (todas as opções de microfone e monitoramento do Video Pro).
- [ ] **Chave "Tocar AF/AE"** no modo vídeo (aba Foco do Assistant).
- [ ] **Timelapse em LOG:** ver se já grava em LOG; se não, ativar.
- [ ] **Timelapse:** mover o botão de duração máxima para a barra superior e remover a barra inferior.

**[NOVO] Do texto do usuário (todos fora da base):**
- [ ] **Seletor de vídeo 8k / 4k / 1440p / 1080p / 720p, com fps por resolução.** Histórico: matriz de formatos/fps já implementada (720p 24/60/120/240, 1080p 24/120/240, 1440p 30/60/120, 4K 24/120, 8K 24, frontal 24/120; **25 fps foi removido por quebrar**); falta unificar num menu explícito por resolução com os fps válidos de cada uma, inclusive 8K 24/30 e 30/60 no comum. Atenção: 8K só nas físicas 2 (UW), 5 (W) e 7 (ST 5x) — **não na 6 (3x, 12 MP)**; todas as saídas da sessão 8K precisam ficar presas ao mesmo `physicalCameraId`; o atalho 1,5x fica oculto no 8K.
- [ ] **Vídeo HDR 8K no modo Auto.** Já provado em build anterior (`hlg=true 8k=true`, HEVC Main10 7680×4320 BT.2020/HLG transf 18, ~29,4 qps, 71 MB/6,23 s; `camera-feature.xml` marca 8K com `hlg="false"`, corrigido via `Mods.map`); falta expor no Auto e confirmar estabilidade no build atual.
- [ ] **Corrigir HDR10+ engasgando** (ver §1).
- [ ] **Câmera lenta 3x/5x com lentes nativas** (ver §1).
- [ ] **Quick Record: estabilização desligada e inversão dos gatilhos rajada ↔ segurar.** Relacionado aos gestos do obturador (fix53) e `CLONE_STAB`; definir comportamento do atalho rápido de gravação.
- [ ] **Action Mode liberado em ≥2,8K / 4K** (hoje travado em 1440p; `super-vdis` só ≤1440p; tentativa `debug.clone.ss4k` em 18/12 deu 0 quadros e foi revertida).
- [ ] **Atalho rápido de estabilização com 4 níveis: Desligada / Suave / Forte / Extrema.** Já existe painel único "Estabilização" v3 com `Desligado / Suave / Super estável / Trava de horizonte` (`CLONE_STAB`), mas falta o **atalho rápido** e a nomenclatura/4 níveis pedidos. Conferir também "superestável" e trava de horizonte na 3x, 5x e frontal.
- [ ] **LUTs:** (a) carregar **LUTs personalizadas**; (b) **escolher quais LUTs aparecem** na interface e ligar/desligar as da interface Log; (c) **gravar o LUT já aplicado no clipe (queimado)**. Base tem só "Do Blackmagic: ... LUTs" (§11). Referência: `VIDEO_TONE_CURVE` do ProShot (`TONEMAP_MODE=0` + curvas `log1p`, ou `TONEMAP_MODE=4` + `TONEMAP_PRESET_CURVE` sRGB/REC709) como perfil LOG sem processamento próprio; `linearToSamsungLog` no MotionCam.

## 8. Gravação simultânea / dupla

- [ ] **Seletor de lentes com as câmeras ao vivo**, como no app oficial da Samsung; se não der para reproduzir, deixar como está.
- [ ] **Unificar** a gravação dupla do menu inferior com o modo dedicado (hoje a do menu só grava em 1080p, sem 4:3 nem 1:1; o jeito de escolher o layout dela é bom).
- [ ] **Fundir o vídeo duplo no vídeo normal**, com os controles do Pro separados para lente 1 e lente 2.
- [ ] Gravar **horizontal e vertical** ao mesmo tempo, em arquivos separados, com guia central.
- **[NOVO] Single Take / Dual Recording via Camera Assistant:** `SHOOTING_MODE_SINGLE_TAKE` e `SHOOTING_MODE_DUAL_RECORDING_V2` estão com `enable="false"` no `camera-feature.xml`; reativar via Camera Assistant → *Additional modes* é teste de risco zero, sem código. (Atenção: não desinstalar o clone — câmera e Assistant compartilham a mesma chave.)
- **[NOVO] Vídeo retrato em todas as lentes, inclusive 0,6x (UW).** `EXTENSION_BOKEH` **não suporta `VideoCapture`** e `BOKEH_CONTINUOUS` retorna null/DISABLED. Motor A (`shootingmode=28`, `BokehVideoMaker`) fecha a câmera na lógica "0" (`bokehMode` dá `IllegalArgumentException`); Motor B (`samsung.android.unihal.videoBokehMode`/`videoBokehLevel`, `videoSegmentationMode`/`BlurLevel`/`RgbValue`, `videoBeautyLevel`, `videoAutoFramingMode`, `videoVdisMode`) tem as tags presentes e aceitas sem spoof, mas o teste ficou inconclusivo por frames pretos — repetir em cena iluminada com movimento.

## 9. Zoom, ZSL e processamento

- [ ] **Reativar o processamento de zoom de longa distância** e observar o pós-processamento do app padrão de 10x a 100x.
- [ ] Depois de 20x/30x o app padrão parece usar redução de ruído/multiframe com ZSL mais forte: conferir o algoritmo de zoom antes da captura e a **estabilização de zoom**.
- [ ] Observar o pós-processamento de fotos do app nativo em geral.
- [ ] **ZSL (Zero Shutter Lag):** estudar como funciona e em quais modos o usuário pode usar.
- [~] Prévia acima de 15x (travava o recorte): corrigido no código em 21/12; falta confirmar em cena real.
- **[NOVO] Travamento ao alternar zoom com troca de lente** (0,8→1,5 / 0,6→1→0,6) — ver §1.
- **[NOVO] Zoom frontal: 1x + 1,5x + pinça** — botões 1x/1,5x e "zoom livre" já medidos; falta a pinça (§1).
- **[NOVO] Atalhos extras `0,8 / 1,2 / 1,5 / … / 50x` + Personalizado e lentes virtuais personalizáveis** (do `ZoomSc`/`ZoomShort`; unificar num único sistema).

## 10. Interface, lentes e Assistant (lista anterior)

**Interface e disparo**
- [ ] Mover os controles da barra inferior para o topo; barra inferior removida ou expandindo na vertical com os atalhos de zoom e lentes.
- [ ] Ocultar controles na gravação (evitar toque acidental nas lentes ao focar).
- [ ] Barra de zoom mais curta entre mínimo e máximo (como no iOS), sem precisar puxar até o fim.
- [ ] Tocar em qualquer lugar da tela para capturar.
- [ ] Capturar com sorriso ou detecção de pessoa (a palma já existe).
- [ ] Sliders rápidos de saturação, nitidez e contraste (foto e vídeo); chave rápida de HDR no Foto.
- **[NOVO] Quick Record** (ver §7) e **filtro a partir de foto existente** (ver §1/aviso 4).

**Lentes e distância focal**
- [ ] Nomes em mm ou em X, à escolha; 1,5x deve registrar **35 mm** (hoje 34). Padrões 13, 23, 69 e 115 mm; opcionais 16, 20 (UW), 28, 35, 50, 90 (W), 70 (T), 120 (ST), 150, 200, 250, 300, 450, 500, 600 e 2300 mm. **[NOVO]** equivalentes corrigidos no fix49 para 13/23/69/115 mm e frontal 3,3 mm.
- [ ] Mostrar a distância focal equivalente durante o pinça/arraste.
- [ ] Atalhos configuráveis ou barra contínua marcando cortes sem perda (0,6x: 13 e 18 mm; 1x: 23, 35, 46 e 92 mm; 3x: 69 mm; 5x: 115, 230 e ~285 mm).
- [ ] Lente/zoom padrão ao abrir; travar a lente atual; atalhos de zoom personalizados.
- [ ] **Macro dedicado (2x na UW com foco manual)** — **[NOVO]** tentativa de 18/12 falhou: `ratio>1` faz o HAL trocar para 1x, `cropRegion` ignorado, `adaptiveLensMode` sem efeito; foi removida a pedido. Só retomar com nova via.
- [ ] **Retrato na 0,6x**; **modo esporte (obturador 1/500 ou mais rápido)**. **[NOVO]** para esporte: `SportsPhotoMaker` está compilada mas não há `SHOOTING_MODE_SPORTS` no `camera-feature.xml` e `shootingmode=15` é ignorado pelo HAL; caminho real é Camera2 próprio (`≤1/500 s` + AF contínuo + ZSL/burst escolhendo o frame mais nítido).

**Assistant**
- [ ] Presets no topo: 0 (sem redutor, nitidez e suavização), 1 (só nitidez), 2 (redutor, nitidez, suavização média), 3 (idem, suavização alta).
- [ ] Nitidez, suavização e redução de ruído **por lente** (foto e vídeo). **[NOVO]** separação foto × vídeo já feita e medida (`br.clone.Tune`; `nr`/`sharp`/`nr_foto`/`sharp_foto`); falta por lente e presets 0–3.
- [ ] HDR: Auto, Desligado, Ligado (forte) e Máximo (bracketing -3/0/+3, inclusive em paisagem).
- [ ] Gerenciador de modos (aba Mais): ligar/desligar cada modo; câmera lenta fundida ao vídeo.
- **[NOVO] Taxa de bits configurável** (máx/alta/média/baixa, do Blackmagic) fundida à config existente: `Fx.vbr` (`vbr=<Mbps>` em `flags.txt`) está compilada mas **nunca testada gravando**.
- **[NOVO] Menu de perfil de cor (SDR / HDR / LOG)** e **menu unificado de resoluções/proporções** (8K, 6K, Open Gate).
- **[NOVO] Aba "Modos adicionais": listar/ligar/desligar todos os modos de "Mais"**; velocidade mínima de obturador e ISO máximo também na frontal.

## 11. Pesquisa e sem urgência

- [ ] Modo margem de segurança: gravar 0,6x como backup da lente em uso; melhorar enquadramento automático com zoom óptico + digital.
- [ ] Super estável e trava de horizonte na 3x, 5x e frontal; liberar zoom até 100x no vídeo.
- [ ] **Binning 12 MP → 3 MP (equivalente 64/1)** e uso do sensor de alta resolução só para recortes. **[NOVO — correção técnica]** 64-em-1 **não existe em hardware no HP2** (só 200/50/12,5 MP); 3,00/3,12 MP é binning **digital em software** (2×2 sobre RAW 12 MP), +1 EV de SNR; implementar 2×2 plane-by-plane em C++/NDK com `rowStride` dinâmico, CFA dinâmico, DNG `LinearRaw 34892` (superpixel) ou CFA nativo, sem copiar `OpcodeList2` sem reamostrar.
- [ ] Do Blackmagic: taxa de bits configurável, 8K/6K/Open Gate, perfis SDR/HDR/LOG, LUTs. **[NOVO]** não há nenhuma lib do Blackmagic no clone — o que foi transplantado é a técnica (`[24,24]` fps em 8K, `EDGE`/`NR` crus); LUTs detalhadas em §7.
- [ ] Fundir o Expert RAW ao Foto (RAW comum ou Expert RAW).
- [ ] Modo VHS (Rare Vision). **[NOVO]** todo o efeito está em `libvhscam.so` (shaders `tracknoise_v/f.glsl` e uniforms `u_tracking`, `u_noiseamt`, `u_lift`/`u_gain`/`u_gamma` etc.); recomendado **recriar o look como shader GLES próprio**.
- [ ] Integrar o Camera Assistant dentro do app de câmera. **[NOVO]** hoje é APK separado (`br.clone.cameraassistant`), mesma chave, comunicação via `CameraSettingProvider`.
- [ ] Cor igual entre foto e vídeo, principalmente tom de pele (ver `equalização de preview` na pasta `APKS`). **[NOVO]** causa conhecida: HLG10 no preview, `EDGE_MODE`, `NOISE_REDUCTION_MODE`, `TONEMAP_MODE`, tint −2 a −4 e saturação −8 a −12%.
- **[NOVO] Glitch e Color Point no Vídeo Retrato:** a tag `samsung.android.control.bokehSpecialEffect` **não existe** nesta build; a real é `samsung.android.control.bokehMode` (e `bokehBlurStrength`, `bokehRelightLevel`, `bokehSpecialEffectInfo`), mas `bokehMode` dá `IllegalArgumentException` na lógica "0" e `shootingmode=28` fecha a câmera. Caminho mais garantido: **recriar em shader GLES/Vulkan** antes do `MediaCodec` (luma P&B, *slice jitter*, separação R/B, scanlines, máscara por ML Kit/MediaPipe/LiteRT).
- **[NOVO] Retrato traseiro (Foto) — refinamentos:** no **3x** usar o par tele 6 + principal 5 (hoje é recorte do mapa 5+2); bordas mais finas com refino do mapa guiado na resolução da foto; trocar a média em caixa da prévia pelo bokeh/GPU; fundir IA nas bordas de cabelo. Sem ToF/laser: profundidade vem de HAL depth map, dual-pixel e `libPortraitSolution.camera.samsung.so`; no 3x o oficial usa `DUAL_BOKEH` com físicas 52+56.
- **[NOVO] Modos extintos resuscitar em Camera2:** Sports (ver §10), Selective Focus, Sound & Shot (JPEG + AAC curto/Motion Photo), Virtual/Surround Shot 360°, Animated GIF / Drama / Eraser / Best Face (burst + software). **Super Slow-Mo 960 fps é impossível por hardware** (HP2 sem DRAM empilhada); substituto: 1080p240 / 4K120 + Instant Slow-Mo por IA.
- **[NOVO] RAW de verdade (Bayer sem processamento) em vez do RAW linear atual**, e fundir técnicas de Open Camera/ProShot com bracketing (já em discussão na §4).

## 12. Feito

**Da base (24/12):**
- [x] RAW verdadeiro nas quatro traseiras e na frontal (fix34–37) — *nota técnica: DNG escrito à mão em TIFF/IFD, não `DngCreator`; teto HAL 12 MP; melhoria do ProShot vem das chaves de request.*
- [x] Exposições acima de 30 s no Foto, até 50 s (fix38); fecha o controle mantendo o valor (fix39); Pro com RAW respeita ISO/velocidade manuais (fix40).
- [x] O app volta a abrir com RAW; Foto fixo em 12 MP; botão de proporção no lugar da resolução (fix45).
- [x] Noturno dedicado volta a salvar (fix46); foto preta, "Máximo" salva, lanterna, nitidez (fix52); lua desligada no Foto (fix44); prévia >15x por recorte próprio (`fix_noite_zoom15_fe`); Focus Enhancer no Noturno (`fix2_noite_fe`).
- [x] Velocidade e ISO manuais valem na foto; prévia fluida nos tempos lentos (fix47, `fix12-barra-manual`); barra Pro no Foto, travas AF/AE separadas, AF múltiplo (`fix20`–`fix28`), slider de foco só no Manual (`fix25`).
- [x] RAW por lente: marcador certo, zoom só no nativo, ajustes por lente (fix48); RAW no Foto volta a salvar em 1x/5x/frontal (`fix29`–`fix33`, `autoraw`).
- [x] Equivalente 35 mm certo na 3x e 5x (13/23/69/115 mm); EV do toque mais suave com RAW (fix49).
- [x] Flash Desligado/Lanterna/Ligado, dispara com ISO/velocidade manual; brilho máximo só no disparo frontal (fix50).
- [x] Rajada com RAW ligado e sem limite de 100 fotos (fix51).
- [x] Gestos no botão de disparo (lados), com opções nos Ajustes (fix53).
- [x] Bracketing em DNG em todas as lentes, tela própria, escadas 3×3 / 5×3 / 7×2,5 EV e EXIF por quadro (fix54).
- [x] Reset fora da barra, roda acompanha o toque duplo (→AUTO), RAW na frontal, medição da panorâmica frontal (fix55).
- [x] Palma: exige 1 s antes do timer (`ArcPalmNode` próprio, confirmado pelo Ique).
- [x] LOG e estabilização na gravação simultânea (20/12; defeito de orientação do preview na §1).

**[NOVO] Feitos históricos que não estão na §12 da base (não refazer):**
- [x] **Proporção / Open Gate:** `16:9`, `4:3`, `1:1`, `Full`; 4K 4:3 `3840×2880` @30 (~90–93 Mbps), 1080p 4:3 `1920×1440`, 1:1 = `1088×1088` @~30 fps (12 Mbps); `debug.clone.sq1088`, `clone_sq` (19/12).
- [x] **Matriz de vídeo e fps:** 720p 24/60/120/240, 1080p 24/120/240, 1440p 30/60/120, 4K 24/120, 8K 24, frontal 24/120; rótulos UHD/FHD/HD/QHD; 25 fps removido por quebrar; `Fx.trim` remove saída JPEG em ≥120 fps (causa da perda de fps); **1080p240 High-Speed real (~230 fps)** via `SessionConfiguration` tipo 1 + `Fx$Sess` (18–19/12).
- [x] **Estabilização v3** (painel único "Estabilização", padrão Suave: Desligado / Suave / Super estável / Trava de horizonte) e **atalho 1,5x** com transição suave (`CLONE_STAB`, `ZOOM_X1_5`, `Fx.zoom15`, 19/12 01:55–03:17).
- [x] **Música não pausa ao abrir a câmera** e **voz sem bipe**: `Voice.java` reescrito (`com.google.android.tts` pedia `AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE`), notificações mudas durante a escuta e restauradas depois; serviço selecionável (`debug.clone.vozmusica`/`vozmudo`/`vozsvc`, 19/12 17h30).
- [x] **"Ícones e modos" ocultos** configuráveis (`br.clone.Ocultos`, `clone_hide`, 19/12 07h45).
- [x] **Timelapse híbrido 5x nativo** (antes gravava em tempo real; agora taxa nativa via `Fx.tl5`/`tlSess`/`tlRate`, 19/12 08h45, **verificado no aparelho**).
- [x] **Panorâmica na frontal** (modo 5, `4000×3000`, `shootingmode=4` ArcSoft, miniaturas sem ponta-cabeça, barra de lentes oculta na frontal; `debug.clone.frontpano`, 20/12 06h12).
- [x] **Gravação Dupla** 2 lentes traseiras + frontal em 4K30 (`Fx.dualPair`, `Fx.dualPhysSession`, `PassiveCamDevice`, `SecMultiProcessor`, 3A espelhado `Fx.applyDual3a`, troca ao vivo, ~35 Mbps, 2 min sem superaquecimento; 20/12 06h34–19h19), e **Gravação Simultânea unificada** (modo 42: LOG, estabilização, barra superior de vídeo, divisão redimensionável, "Alternar divisão"; 20/12).
- [x] **Sonda `Fx.probeMax`** (20/12 07h40): teto de **3 sensores simultâneos** (4 ou 5 derrubam `ICameraProvider`); 3×4K30 cravados em 29,9 fps; **8K `7680×4320` nativo real na física 5** (29,2 fps sozinho e com 1080p30 frontal; nitidez 1,83× o 4K ampliado).
- [x] **8K ligado por padrão com HDR HLG 10-bit** (HEVC Main10, BT.2020/HLG transf 18, ~29,4 qps, 71 MB/6,23 s; 5x nativo via física 7 a partir de zoom ≥4,95; 3x e 1,5x fora do 8K; `clsem8k`, `cl8k3x`, `cl8ksemhdr`, `Mods.map`).
- [x] **Ruído e nitidez separados foto × vídeo** (`br.clone.Tune`, `clone_tune`, `clnosoft`) e **zoom frontal 1x/1,5x "zoom livre"** (`Caps.frontKind/frontSet`, `clfrontorig`, medido em 18/12).
- [x] **Retrato traseiro (Foto) com desfoque aplicado** (`captureBokehState=0, isSuccessState=true, bokeh effect is applied`, 18/12) + **motor estéreo próprio de 2 lentes** (`Stereo.java`, físicas 5+2, census + filtro guiado + autocalibração, ~8 mapas/s, foto `Depth.photo` 320×240 desfoque 4000×3000; flags `clsemestereo`, `clestereodump`, `clestereolog`, `clestereotele`).
- [x] **RAW na frontal** com ganhos WB corrigidos (`Quad.seen`), preto do DNG corrigido, black level por canal, `BaselineExposure`, Noturno 83/86 → 84 (`HANDHELD_MAX`), filtro a partir de foto sem crash (`receiver/b.smali`), `Pro50` opcional (`clpro50casa`) — portes de 18/12 (conferir presença no build atual).

## 13. Descartado ou suspenso

- [-] **50 e 200 MP (e os defeitos de 24/50 MP):** aberto mão em troca de RAW, bracketing e HDR (24/12). **[NOVO — contexto técnico]** 50 MP JPEG real é viável sem pacote Samsung via `semCreateOutputConfiguration(..., 2 ou 514)`; 200 MP aceita sessão com spoof `com.samsung.*`, mas 5 quadros de captura entregam só 4080×3060 e o preenchimento depende de `SecAiHighResNode`/JNI + `largeHeap`. RAW 50/200 MP não existe na API pública (teto 12 MP).
- [-] **Noturno automático (lua) no Foto:** desligado; Noturno só no modo dedicado (23/12). **[NOVO — se reativar]** usar `0x0` (Off), lógica atual (Auto) e `SUPER_NIGHT_HANDHELD_MAX = 0x54` (Max); `0x53`/`0x56` travam o clone (`std::length_error` em `libMultiFrameProcessing30`). No S25U o seletor nativo é binário (0x50 = 11–12 quadros, JPEG_R Ultra HDR 12 MP); `Max` é recurso do S26U f/1,4.
- [-] **Aprimoramento de foco com a ultrawide** (Focus Enhancer): congela o HAL (`CHI PCR Timeout recovery`, `debug.clone.fe=0`).
- [-] **Peak focus (linha verde):** deixado de lado.
- [-] **Manter lentes extras ligadas em paralelo no Foto:** não (23/12) — adotado só no Retrato (`Stereo.java`).
- [-] **Juntar as barras de zoom do JPG e do RAW:** não (23/12).
- **[-] [NOVO] "HAL transcrever/clonar" / injeção no HAL ou `cameraserver` / LSPosed / Xposed / patch de `SYSTEM_CAMERA`:** bloqueado sem root e fora do escopo. Substituir pelas 4 camadas de fallback (§16).
- **[-] [NOVO] Becos sem saída já testados (não repetir):** `fix3`, `fix4`–`fix10` (FE/zoom FE); `fix41`–`fix43` (JPG HDR + RAW); `fix26` (pontos AF múltiplo); `a18`/`a18b` (foco independente por lente na Gravação Dupla — HAL ignora chaves físicas de AF); `a20j` (`Caps.plain` na câmera 1); `fix52` (`noiteexp=1` para quadro ≥30 s no Noturno para em ~21 s); `debug.clone.ss4k` / `super-vdis` >1440p (0 quadros); macro UW 2x + MF; 480p/480fps (0 quadros); 720p240 (`hs720=1`, ~137–156 fps, mismatch de preview); HDR10+ UHD60 (perde quadros); 8K em 15/12 (`RECORDING → CANCELLING` sem salvar — resolver via áudio/encoder se retomar); câmera lenta 3x/5x nativa; `clretz` (zoom do Retrato original); refoco na Galeria para foto de 1 lente; 240 fps na frontal; `unihal.*` vídeo retrato (frames pretos, inconclusivo); `bokehSpecialEffect` (tag inexistente); `shootingmode=28` na lógica "0" (fecha câmera); 200 MP por `CaptureRequest` puro (só 4080×3060). **Não portar** `Hide8k`, `Hyper`, `Voice` antigo.
- **[-] [NOVO] Operação:** nunca desinstalar o clone sem perguntar (câmera e Assistant usam a mesma chave); não "acrescentar" (append) em arquivos no `E:` (Google Drive File Stream trunca) — reescrever inteiro ou usar disco local; `adb shell screencap -p` + `pull`, nunca `exec-out screencap -p` no PowerShell.

## 14. Falta testar no aparelho

- **fix57 (ISO 10–12800)** em 0,6x, 1x, 3x, 5x e frontal (principal 12–12800, 3x 50–12800, frontal 25–6400; teto real HAL 6400).
- Celular deitado: gestos do disparo e bracketing.
- DNG do bracketing aberto num revelador externo (com a lista de exposições de todos os quadros).
- Noturno Máximo na frontal; `0x54` no Noturno dedicado.
- Flash de dia; lanterna durante a gravação de vídeo; brilho máximo de tela no Noturno frontal.
- Panorâmica com o aparelho em movimento; estabilização da panorâmica frontal.
- Velocidade, foco manual e WB por lente com RAW (só o ISO foi medido); 1:1 e Full com RAW.
- Pontos do AF múltiplo (`dofall=1`) com assunto no centro; proteção de medição nula (`p8/g.d`).
- `Fx.vbr` (`vbr=<Mbps>`), FPS automático, timelapse em LOG, zoom até 100x no vídeo, superestável/trava de horizonte na 3x/5x/frontal, `debug.clone.z15` (1,5x = 35 mm), `debug.clone.reqlog=1`.
- Timelapse 5x nativo e RAW na frontal no build atual (confirmar regressão).
- 8K/HDR no Auto, vídeo retrato Motor B (`unihal.*`) em cena iluminada com movimento, filtro a partir de foto existente.

## 15. Perguntas para o Ique

- Posso apagar os arquivos de teste que ficaram no celular (vários GB de DNG e rajadas)? Não apago sem o seu OK.
- Confirmar reativação de **50/200 MP** e **lua Off/Auto/Max no Foto**, hoje marcados `[-]` (23–24/12).
- Filtro com foto existente: **corrigir ou remover a função**?
- Câmera lenta 3x/5x: aceitar recorte rotulado ou desativar atalho 3x/5x no high-speed?
- Quick Record: qual gesto deve virar rajada e qual deve virar segurar?

## 16. Referência técnica (S25 Ultra, Android 17 / One UI 9.0, API 37)

- **Restrições (sem root / sem chave Samsung):** `SYSTEM_CAMERA` (role-managed; `pm grant` e Shizuku/shell não funcionam), injeção no HAL/`cameraserver`, Binder interno (`SCameraService`/`SCameraXService`) e SDK v1 estão bloqueados. IDs físicos `20/21/23/24/52/54/56/58` dão `Unknown camera ID` sem pacote `com.samsung.*`; ID `4` é "system only device" mesmo com spoof. `getCameraIdList()` público = `["0","1","2","3"]` + físicas `5,6,7`. Vendor keys **são legíveis por nome** mesmo sem aparecerem em `getKeys()`.
- **Arquitetura híbrida (4 camadas com fallback):**
  - **Camada 1 (Camera2):** sensores físicos lógicos `0` = `2` UW 13 mm/2,2 mm (50 MP), `5` W 23 mm/6,3 mm (HP2 200 MP), `6` T3 69 mm/7,9 mm (12 MP, recorte ~10 MP), `7` T5 115 mm/18,6 mm (50 MP); frontal `1` (12 MP `4000×3000`, sem OIS/ToF) e `3` ampla `3392×2544` (sem 4K). `concurrentIds={{0,1},{0,3}}`; teto de **3 sensores simultâneos**; 8K só em `2`, `5`, `7`; `HIGH_SPEED_VIDEO` 120/240 fps; DNG 12 MP `4080×3060` (ou `4000×3000`). `setPhysicalCameraId()` para travar lente e evitar *Auto Lens Switching*.
  - **Camada 2 (Camera Extensions, Android 17):** nesta build as extensões disponíveis são `[1,2,4]` = `FACE_RETOUCH`, `BOKEH`, `NIGHT` — **sem `HDR` (3) e sem vendor**. `BOKEH` cobre só `Preview`/`ImageCapture` (foto), **não `VideoCapture`**; `NIGHT` não expõe Off/Auto/Max nem `dynamicShotCaptureDuration`.
  - **Camada 3 (Camera Assistant + orquestração do app oficial):** `camera-feature.xml` tem `SHOOTING_MODE_DUAL_RECORDING_V2` e `SHOOTING_MODE_SINGLE_TAKE` em `enable="false"`, `SHOOTING_MODE_NIGHT` e `SHOOTING_MODE_EXPERT_RAW` em `enable="true"`; ativar modos adicionais sem código; únicos caminhos para 200 MP/50 MP RAW e teles nativas do app oficial passam por acessibilidade (sem root).
  - **Camada 4 (spoof de `applicationId` + HiddenApiBypass + vendor tags, sem root):** `com.samsung.*` abre IDs ocultos `20, 52, 54, 56, 58, 21, 23`; `CameraDevice.setParameters(String)` (`scamera_sdk_util.jar`) aceita `shootingmode=0`/`39`; 50 MP JPEG real via `semCreateOutputConfiguration(..., 2 ou 514)`. 200 MP depende de `SecAiHighResNode`/`libTetraSR10`/`libai_fusion_high_resolution*` via JNI, remosaic Tetra²pixel 4×4, 5 quadros internos `LLS_HYBRID`, ~300–400 MB/frame e `android:largeHeap="true"`. **Decisão de produto pendente** antes de renomear o `applicationId` do clone.
- **Vídeo/retrato:** Motor A `BokehVideoMaker` (`shootingmode=28`, `bokehBlurStrength`, `bokehState`, `bokehRelightLevel`, `dofMultiInfo`, `21=DUAL_BOKEH`, `25=SINGLE_BOKEH`) não acionável na lógica "0"; Motor B `unihal_main.so` (`samsung.android.unihal.videoBokeh*`, `videoSegmentation*`, `videoBeautyLevel`, `videoAutoFramingMode`, `videoVdisMode`) em stream único — tags existem e aceitam valor, teste inconclusivo. Desfoque de vídeo é *baked-in*, sem mapa de profundidade no MP4. `super-vdis` só ≤1440p; HDR10+ perdeu quadros em UHD60.
- **Chaves de depuração úteis (`debug.clone.*`, via `setprop debug.clone.<chave> 1`):** `fe=0`, `lua`, `noitemao`, `noitesimples`, `noiteunico`, `noiteforca`, `noitequadros`, `noitezerar`, `noitenitidez`, `rawfrente`, `rawphys`, `rawsolo`, `rawlente`, `bkt`, `expsec`, `isoforce`, `dofall`, `reqlog`, `palmsw`, `frontpano`, `panomode`, `sq1088`, `hs`, `hsmin`, `hs720`, `z15`, `vbr` (via `flags.txt`), `dualrec`, `dualphys`, `dualrear`, `simul`, `diag`, `probemax`; flags `cl*` (`clsem8k`, `cl8k3x`, `cl8ksemhdr`, `cl8krecorte`, `clnosoft`, `clretz`, `clfrontorig`, `clsemestereo`, `clpro50casa`); prefs `clone_hide`, `clone_sq`, `clone_tune`, `clone_voz`, `CLONE_STAB`, `ZOOM_X1_5`.
- **Fontes do cruzamento:** `CHANGELOG_AUDITAVEL.md`, `README.md`, `AGENTS.md`, `CONTINUAR.md`, `01_documentacao\CONTINUAR_HISTORICO.md`, `01_documentacao\lista_prioridades_camera_app.antes_24-12.md`, `modificações na camera - lista_de_prioridades_camera_app.md`, `LEIA_PRIMEIRO_AMANHA.md`, `ACHADOS_17dez.md`, `HANDOFF_8K.md`, `HANDOFF_18dez.md`, `PROGRESSO_18dez_PC2.md`, `LEIA_PRIMEIRO_18dez.md`, `Camera_3A_AE_AF_Spec.md`, `calibracao.md`, `S25U_Lentes_SuperBinning.md` e os 5 guias em `01_documentacao\guias_tecnicos\`.
