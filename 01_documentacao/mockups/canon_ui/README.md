# Interface Visual Canon EOS R-Series — Mockups & Ícones para o Câmera Ultra (`br.camera.ultra`)

Documentação técnica da adaptação dos mockups do **Câmera Ultra** (`br.camera.ultra` + `br.camera.ultraassistant`, Galaxy S25 Ultra / One UI) para a **Identidade Visual Canon EOS R-Series**.

> **Visualizador interativo local:** abra [`index.html`](./index.html) no navegador para inspecionar as **6 telas SVG** e os **14 ícones exclusivos** lado a lado.  
> **Biblioteca completa de ícones (375 ícones + 22 telas + tokens):** `E:\Google Drive\Arquivos\Pessoal\Meu Drive\apks\Canon\canon-samsung-skin\`

---

## 1. Sistema Visual Canon EOS R-Series (Tokens)

| Token | Hex | Uso na Interface do Câmera Ultra |
|---|---|---|
| `canon_black` | `#000000` | Fundo OLED puro (visor, barras laterais, economia de bateria) |
| `canon_rail` | `#080808` | Trilhos superiores/inferiores e painéis laterais |
| `canon_surface` | `#141414` | Cartões de ajuste, menus, drawers e popovers (borda `1px` `#282828`) |
| `canon_red` | `#C4161C` | **Cor primária Canon** (substitui o amarelo Samsung): anel L-Series do obturador, lente ativa (`1x`/`3x`/`5x`), sublinhado de modo ativo, botão `MENU`, borda da roda radial Moto X |
| `canon_red_hi` | `#E63946` | Destaque de gravação (`REC`), texto de alerta e acento de foco |
| `canon_cyan` | `#4AB8FF` | **Parâmetros técnicos / manuais ativos** (sobre `#10273B`): `RAW`, `HDR`, `LOG`, `BKT DNG`, ISO/Velocidade manual, retículo AF/AE arrastável, agulha dos dials/arcos |
| `canon_green` | `#34D058` | Nível eletrônico alinhado, mãozinha Canon IS ativa, zona segura de áudio |
| `tab_photo` | `#C4161C` | Aba 1 — **Foto & RAW** (Vermelho Canon) |
| `tab_af` | `#B81D76` | Aba 2 — **AF / Foco** (Magenta Canon) |
| `tab_video` | `#0068B7` | Aba 3 — **Vídeo** (Azul Canon) |
| `tab_assistant` | `#C85A00` | Aba 4 — **Assistant / Pro** (Laranja Canon) |
| `tab_system` | `#B38B00` | Aba 5 — **Sistema** (Amarelo-Ouro Canon) |

**Regras ergonômicas mobile (One UI + Canon):**
- Alvos de toque mínimos de **44–48 dp** (substituindo seletores de botão físico por toques diretos e arcos/rodas arrastáveis).
- Grade de 24×24 dp (`stroke-width="1.65"`, `stroke-linecap="round"`, `stroke-linejoin="round"`) para todos os ícones vetoriais.
- Preservação integral dos mockups originais na pasta pai (`01_documentacao/mockups/`); todas as versões Canon ficam isoladas em `canon_ui/`.

---

## 2. Mapa de Telas (6 Mockups SVG)

| # | Arquivo Canon UI | Origem / Referência | Descrição e Adaptações Canon |
|---|---|---|---|
| **01** | [`mockup_01_pro_arcos_canon.svg`](./mockup_01_pro_arcos_canon.svg) | [`../mockup_pro_camera.svg`](../mockup_pro_camera.svg) | **Pro Arcos Concêntricos (Nokia Pro → Canon):** barra superior OLED com pílulas ciano (`WB`, `MF`, `ISO`, `S`, `EV`, `BKT 7`), arcos concêntricos ancorados no obturador com anel vermelho L-Series, agulhas em ciano `#4AB8FF` e grade de composição no visor. |
| **02** | [`mockup_02_smart_burst_editor_canon.svg`](./mockup_02_smart_burst_editor_canon.svg) | [`../mockup_smart_cam_editor.svg`](../mockup_smart_cam_editor.svg) | **Editor Smart Burst 10Q (Nokia Smart Cam → Canon):** pós-captura de 10 quadros com os 5 modos organizados nas **5 guias coloridas Canon** (`Best Shot`, `Action Shot`, `Motion Focus`, `Remover Objetos`, `Melhor Rosto`), filmstrip inferior com seleção de quadros em ciano e ação de salvar em vermelho Canon. |
| **03** | [`mockup_03_camera_ultra_canon.svg`](./mockup_03_camera_ultra_canon.svg) | [`../mockup_camera_ultra_adaptado.svg`](../mockup_camera_ultra_adaptado.svg) | **Tela Principal Câmera Ultra (Canon Edition):** HUD superior com mãozinha Canon IS, bateria 3 barras, cartão de salvamento, `RAW`/`BKT 7`, histograma RGB ao vivo, aviso Zebra, barra Pro horizontal (`fix82`), pílula unificada de lentes S25U (`0.6x · 1x · 3x · 5x`) com ativa em vermelho Canon e obturador L-Series. |
| **04** | [`mockup_04_gravacao_dupla_canon.svg`](./mockup_04_gravacao_dupla_canon.svg) | *Nova tela sugerida* | **Gravação Dupla / Simultânea:** controle de 2 traseiras ou traseira + frontal com alternância de layout (`PiP`, `Tela Dividida`, `2 Arquivos`), sincronização 3A espelhada, medidor de áudio estéreo e indicador `REC` duplo em vermelho Canon. |
| **05** | [`mockup_05_camera_ultra_assistant_canon.svg`](./mockup_05_camera_ultra_assistant_canon.svg) | *Nova tela sugerida* | **Câmera Ultra Assistant (`br.camera.ultraassistant`):** tela de configurações organizada no padrão **5 guias coloridas Canon** (Foto `#C4161C`, AF `#B81D76`, Vídeo `#0068B7`, Assistant `#C85A00`, Sistema `#B38B00`), com cartões `#141414`, toggles ciano/vermelho e controles avançados (teto de ISO, BKT 7 DNG, lentes reais a 120 fps, visor limpo). |
| **06** | [`mockup_06_motox_nokia_canon.svg`](./mockup_06_motox_nokia_canon.svg) | [`../mockup_motox_nokia_combinado.svg`](../mockup_motox_nokia_combinado.svg) | **Híbrido Moto X + Nokia Pro + Smart Cam (Canon Edition):** visor limpo anti-toque acidental, **roda radial esquerda** (estilo Moto X) com borda externa em vermelho Canon `#C4161C` e fatia ativa `Smart 10Q` em ciano `#4AB8FF` (demais fatias: Flash, Timer, Grade, BKT), **retículo AF/AE arrastável** em ciano no centro, **arcos concêntricos Pro** na direita, pílula de lentes S25U e obturador L-Series. |

---

## 3. Biblioteca de 14 Novos Ícones Exclusivos do Câmera Ultra

Todos os 14 ícones foram gerados em **duplo formato** (`24×24`, `currentColor` no SVG e `#FFFFFF` tintável no Android VectorDrawable) e validados com **0 erros XML**:

- **SVG:** [`icons/svg/`](./icons/svg/)
- **Android VectorDrawable XML:** [`icons/android-vector/`](./icons/android-vector/)

| # | Nome do Ícone (SVG) | Android VectorDrawable (`res/drawable/`) | Uso na Interface |
|---|---|---|---|
| 1 | `ultra-pro-arcs.svg` | `ic_canon_ultra_pro_arcs.xml` | Alternar / abrir arcos concêntricos Pro |
| 2 | `ultra-smart-burst-10q.svg` | `ic_canon_ultra_smart_burst_10q.xml` | Modo rajada Smart Burst (10 quadros) |
| 3 | `ultra-best-shot.svg` | `ic_canon_ultra_best_shot.xml` | Guia Best Shot (melhor nitidez) |
| 4 | `ultra-action-shot.svg` | `ic_canon_ultra_action_shot.xml` | Guia Action Shot (sequência de movimento) |
| 5 | `ultra-motion-focus.svg` | `ic_canon_ultra_motion_focus.xml` | Guia Motion Focus (desfoque direcional) |
| 6 | `ultra-remove-objects.svg` | `ic_canon_ultra_remove_objects.xml` | Guia Remover Objetos Móveis / Apagador |
| 7 | `ultra-best-face.svg` | `ic_canon_ultra_best_face.xml` | Guia Melhor Rosto / Change Faces |
| 8 | `ultra-dual-pip.svg` | `ic_canon_ultra_dual_pip.xml` | Gravação Dupla — layout Picture-in-Picture |
| 9 | `ultra-dual-split.svg` | `ic_canon_ultra_dual_split.xml` | Gravação Dupla — layout Tela Dividida |
| 10 | `ultra-dual-rear.svg` | `ic_canon_ultra_dual_rear.xml` | Gravação Dupla — 2 câmeras traseiras |
| 11 | `ultra-reframe.svg` | `ic_canon_ultra_reframe.xml` | Reenquadrar direto da prévia/galeria |
| 12 | `ultra-bkt-7.svg` | `ic_canon_ultra_bkt_7.xml` | Bracketing de exposição 7 quadros DNG |
| 13 | `ultra-radial-wheel.svg` | `ic_canon_ultra_radial_wheel.xml` | Menu em roda radial na borda esquerda (Moto X) |
| 14 | `ultra-reticle-drag.svg` | `ic_canon_ultra_reticle_drag.xml` | Retículo AF/AE arrastável no visor limpo |

---

## 4. Como Integrar no Projeto Android (`br.camera.ultra`)

1. **Ícones:** copiar os arquivos `icons/android-vector/ic_canon_ultra_*.xml` (e os ícones base desejados de `apks\Canon\canon-samsung-skin\icons\android-vector\`) para `res/drawable/` e aplicar `android:tint` conforme o estado (`#FFFFFF` padrão, `#4AB8FF` manual ativo, `#C4161C` destaque/ação).
2. **Cores e Dimensões:** usar `android-colors.xml` e `android-dimens.xml` de `apks\Canon\canon-samsung-skin\identity\`.
3. **Telas:** os 6 SVGs em `canon_ui/` servem de referência visual direta (dimensões `390×844` / `9:19.5` proporcional ao S25 Ultra) para implementar as views customizadas em Java (`br.clone`) sem alterar o pipeline de captura do HAL.
