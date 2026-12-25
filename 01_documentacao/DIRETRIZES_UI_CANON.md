# Diretrizes de Repaginação Visual & UX — Padrão Canon EOS R-Series (`br.camera.ultra` + `br.camera.ultraassistant`)

> **Prioridade: BAIXÍSSIMA (incremental e não-bloqueante).** Esta repaginação visual **não** deve atrasar nem competir com os itens funcionais principais (`fix84`, estabilidade do HAL, vídeo manual, fusão DNG/RAW, consumo de voz, etc.). Deve ser aplicada **aos poucos**, em pequenas entregas ao longo do desenvolvimento dos itens mais importantes.
>
> **Objetivo:** Repaginar a interface do **Câmera Ultra** e do **Câmera Ultra Assistant** seguindo a identidade visual **Canon EOS R-Series** (OLED puro + Vermelho L-Series + Ciano técnico + 5 guias coloridas), integrada de forma **paralela e segura** ao desenvolvimento funcional em andamento.

---

## 1. Fontes Oficiais de Design e Assets
- **Mockups e 14 ícones exclusivos:** `01_documentacao/mockups/canon_ui/` (`README.md`, `index.html`, `mockup_01` a `mockup_06`, `icons/android-vector/ic_canon_ultra_*.xml`).
- **Biblioteca base (375 ícones + 22 telas + tokens XML):** `E:\Google Drive\Arquivos\Pessoal\Meu Drive\apks\Canon\canon-samsung-skin\`:
  - Cores e dimensões: `identity/android-colors.xml` e `identity/android-dimens.xml`.
  - Ícones Android: `icons/android-vector/`.
- **Mockups originais (preservar sem apagar):** `01_documentacao/mockups/mockup_*.svg`.

---

## 2. Tokens Visuais Obrigatórios (Não improvisar cores)
| Token | Hex | Uso obrigatório |
|---|---|---|
| `canon_black` | `#000000` | Fundo OLED puro (visor, telas do Assistant, economia de bateria) |
| `canon_rail` | `#080808` | Trilhos superior/inferior e painéis laterais |
| `canon_surface` | `#141414` | Cartões, drawers, popovers e barra Pro (borda `1px` `#282828`) |
| `canon_red` | `#C4161C` | **Primária Canon** (substitui o amarelo Samsung): anel L-Series do obturador, lente ativa (`0.6x`/`1x`/`3x`/`5x`), modo ativo, botão `MENU`/salvar, borda da roda radial |
| `canon_red_hi` | `#E63946` | Indicador `REC` gravando, alertas e acento de foco |
| `canon_cyan` | `#4AB8FF` | **Parâmetros técnicos/manuais ativos** (sobre `#10273B`): `RAW`, `HDR`, `LOG`, `BKT DNG`, valores manuais de ISO/Velocidade/EV/Foco/WB, retículo AF/AE arrastável, agulha dos arcos |
| `canon_green` | `#34D058` | Nível eletrônico alinhado, mãozinha Canon IS ativa, zona segura de áudio |
| **5 Guias Coloridas** | `#C4161C` / `#B81D76` / `#0068B7` / `#C85A00` / `#B38B00` | Foto & RAW / AF & Foco / Vídeo / Assistant & Pro / Sistema (usadas no Assistant e nas 5 ferramentas do Smart Burst) |

---

## 3. Regras de Implementação Segura (Obrigatórias para o Agente Principal)

1. **NUNCA quebrar DataBinding ou `public.xml` da Samsung:**
   - **Proibido** apagar, renomear ou trocar hierarquia de views nos XMLs nativos que possuem `DataBinding` (`layout/*` da Samsung).
   - Para trocar ícones nativos, substituir o conteúdo do `VectorDrawable` mantendo **exatamente o mesmo nome de arquivo** em `res/drawable/` (com `android:tint` via código/tema quando necessário) e validar `apktool b` sem erros.
   - Para tudo que for **UI nova ou repaginada** (barra Pro `fix82`, HUD superior, grades extras, nível eletrônico, roda radial Moto X, arcos concêntricos Nokia Pro, painel da Gravação Dupla, `SmartBurstActivity`), implementar em **Java puro (`br.clone.*`)** como overlay/view customizada.
2. **Coexistência com o desenvolvimento funcional (`fix84`+):**
   - Toda alteração visual deve ter **chave de desligamento/fallback** (`debug.clone.canonui`, padrão `1` quando estabilizada, `0` volta ao visual anterior) ou opção no Assistant quando alterar ergonomia (ex.: alternar **Tela 03 Barra Pro** ↔ **Tela 06 Visor Limpo**).
   - Nunca misturar refatoração visual grande no mesmo commit/build de uma correção crítica de HAL/sessão (ex.: fechar `fix84` antes ou em build separado, testando sempre todas as 5 câmeras: `0.6x`, `1x`, `3x`, `5x` e frontal).
3. **Ergonomia obrigatória:**
   - Alvos de toque mínimos de **44–48 dp**;
   - Grade **24×24 dp** (`stroke-width="1.65"`, `round` caps/joins) para qualquer novo ícone;
   - **Zero bloqueio de toque no visor:** overlays informativos (mãozinha IS, nível eletrônico, grades, histograma, zebra) devem usar `clickable=false` / `focusable=false` para não roubar toque de AF/AE.
4. **Checklist por fase antes de declarar pronto:**
   - `javac` + `apktool b` + assinatura `clone.jks` sem `VerifyError`;
   - Abrir Foto (sem e com RAW, `0.6x/1x/3x/5x` e frontal), Vídeo, Gravação Dupla e Assistant (`br.camera.ultraassistant`);
   - Checar `logcat` por `FATAL EXCEPTION|VerifyError|Resources$NotFoundException|InflateException`;
   - Atualizar `CHANGELOG_AUDITAVEL.md` e `01_documentacao/lista_prioridades_camera_app.md`.

---

## 4. Plano em 4 Fases (Roadmap para o Agente Principal)

- **Fase A — Skin Canon Imediata (Menor risco, maior impacto visual):**
  1. **Assistant (`uast_src`, Tela 05):** repaginar para fundo `#000000`, cartões `#141414` (`#282828` border), **5 guias coloridas Canon** e switches ciano/vermelho.
  2. **Camera Ultra (`ultra_src` + `Fx.java`, Tela 03 base):** aplicar paleta Canon na barra Pro (`fix82`), pílula de lentes (ativa em `#C4161C`), anel vermelho L-Series ao redor do obturador, indicadores manuais em `#4AB8FF` e substituição gradual dos ícones base pelos `VectorDrawable` Canon.
- **Fase B — HUD Canon & Gravação Dupla (Telas 03 e 04):**
  1. HUD superior Canon: mãozinha IS (`#34D058`), badge `RAW`/`BKT 7` em `#4AB8FF`, indicador de bateria/armazenamento, histograma RGB e aviso Zebra.
  2. Nível eletrônico em `Canvas` (`#34D058` quando alinhado) + grades extras (Áurea, Mira, Quadrado).
  3. Painel da Gravação Dupla no visual `#141414` com ícones `ic_canon_ultra_dual_*`, `REC` `#E63946` e medidor de áudio estéreo.
- **Fase C — Modo Visor Limpo Híbrido (Telas 01 e 06):**
  1. Chave no Assistant para alternar entre **Barra Pro (Tela 03)** e **Visor Limpo (Tela 06)**.
  2. **Roda radial esquerda (Moto X)** em `Canvas` com borda `#C4161C` e fatia ativa `#4AB8FF` + **Arcos concêntricos direitos (Nokia Pro)** puxados do obturador + **retículo AF/AE arrastável** em ciano.
- **Fase D — Editor Smart Burst 10Q (Tela 02):**
  1. `SmartBurstActivity` em Java usando as **5 guias coloridas Canon** (*Best Shot, Action Shot, Motion Focus, Remover Objetos, Melhor Rosto*), consumindo rajada de 8–10 JPEGs (12 MP) ou MP4 embutido da Foto em Movimento (SEF `MotionPhoto_Data`).
