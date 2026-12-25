# Análise Nokia Pro Camera, Smart Cam & Action Shot → Viabilidade no Camera Ultra

Baseado nos 4 vídeos analisados (`XDCD7u_rrtM`, `Tj0c1qUZUEc`, `GyPGeNsNoKs`, `J7ViQ95lQME`) e na arquitetura atual do **Camera Ultra** (`br.camera.ultra`, Galaxy S25 Ultra, Android 17, sem root).

---

## 1. Mockups SVG da Interface

### Nokia Pro Camera (Arcos concêntricos + Grade + Barra superior)
![Mockup Nokia Pro Camera](./mockups/mockup_pro_camera.svg)

### Nokia Smart Cam (Rajada de 10 quadros + Editor pós-captura)
![Mockup Nokia Smart Cam](./mockups/mockup_smart_cam_editor.svg)

### Proposta Adaptada para o Camera Ultra
![Mockup Camera Ultra Adaptado](./mockups/mockup_camera_ultra_adaptado.svg)

---

## 2. Lista Completa de Funções Vistas nos Vídeos & Viabilidade no Camera Ultra

### A) Nokia Pro Camera (Controles Manuais & Visor)

| Função vista nos vídeos | Já existe no Camera Ultra? | Dá para implementar? | Viabilidade e como fazer no nosso app |
|---|---|---|---|
| **WB, Foco Manual, ISO, Obturador e EV no Foto** | **Sim** (barra horizontal na `fix82`) | **Sim (já feito)** | Já integrado ao Foto automático com travas AF/AE separadas. |
| **Seletor em arcos concêntricos** (puxar o obturador para abrir os 5 controles juntos) | Não (hoje é barra inferior) | **Sim (médio esforço)** | View customizada (`Canvas` em Java dentro de `br.clone`) ancorada no obturador. Viável, mas é escolha puramente visual (a barra atual já é rápida). |
| **Grades extras no visor** (Terços, Proporção Áurea, Mira/Crosshair, Quadrado 1:1) | Parcial (Terços nativa) | **Sim (baixo esforço)** | Overlay leve em `View.onDraw` sobre a prévia; zero risco no HAL. |
| **Bracketing de exposição** (3 ou 5 quadros em EV) | **Sim** (até 7 quadros DNG na `fix75`/`79`) | **Sim (já feito)** | Já superamos o Nokia (fazemos 3, 5 ou 7 quadros em DNG linear com até 15 EV reais). |
| **Modos de cena rápidos** (Auto, Noite, Esporte) | Parcial (Noite dedicado existe; Esporte não) | **Sim (médio esforço)** | Modo Esporte pode ser feito travando velocidade mínima `>= 1/500 s` + AF contínuo (sem depender de modo oculto do HAL). |
| **App único unificado** (Vídeo + Foto/Pro + Smart no mesmo visor) | **Sim** (já unificamos Pro no Foto) | **Sim** | Falta apenas levar os controles manuais para o **Vídeo normal** (já na fila). |
| **Slide-to-zoom** (deslizar na tela para dar zoom) e **Reenquadrar** direto da bolha da galeria | Parcial (barra/pinça) | **Parcial** | Slide-to-zoom é trivial em `OnTouchListener`. Já o "reenquadrar não-destrutivo de 41 MP" exigiria salvar um arquivo extra/alta resolução (hoje o Foto é 12 MP). |
| **Obturador até 1/16.000 s** | Depende do sensor | **Parcial (hardware)** | O S25 Ultra já atinge ~1/12.000 s na UW em cena clara (medido no bracketing). O limite físico vem do sensor/HAL. |

---

### B) Nokia Smart Cam & Action Shot (Rajada de 10 quadros + Edição pós-clique)

A base do Smart Cam é capturar **10 fotos consecutivas em ~3 segundos** e abrir um editor pós-captura. No Camera Ultra, **a captura rápida sem limite de rajada já funciona**. O que muda é o **motor de processamento em Java/Bitmap** depois da captura:

| Função vista nos vídeos | Dá para implementar? | Esforço | Como funcionaria no Camera Ultra (viabilidade real) |
|---|---|---|---|
| **1. Best Shot** (escolher o melhor quadro da rajada) | **Sim (100% viável)** | **Baixo** | Captura 8–10 JPEGs em pasta temporária, calcula nitidez (variância do Laplaciano em miniatura) para sugerir o melhor quadro e salva só o escolhido na galeria. |
| **2. Action Shot** (sequência de movimento na mesma foto, ligando/desligando quadros) | **Sim (viável)** | **Médio** | 1) Alinhar os 8–10 quadros pelo fundo (deslocamento X/Y/rotação simples, como no `EB CAMERA` já estudado); 2) Detectar blocos com diferença de cor/luminância em relação à mediana; 3) Compor em `Bitmap` os quadros marcados pelo usuário (com opção de fade/opacidade). Funciona melhor em cena de dia/média luz com celular firme. |
| **3. Remover Objetos Móveis / Apagador** (tirar *photobomb*) | **Sim (viável)** | **Médio** | Com 8–10 quadros alinhados, a **mediana pixel a pixel** (ou votação por blocos) já elimina automaticamente quem atravessou a cena; ou deixa o usuário tocar na região detectada como móvel para substituir pelo fundo dos outros quadros. |
| **4. Motion Focus** (efeito de movimento no fundo acompanhando o assunto) | **Sim (viável, qualidade média)** | **Médio/Alto** | Isola o assunto que se moveu entre quadros e aplica *directional blur* no fundo ao redor dele. Sem mapa de profundidade preciso, as bordas podem ficar suaves/artificiais, mas funciona em Java. |
| **5. Change Faces / Melhor Rosto** (trocar expressão tocando no rosto) | **Sim (com ML Kit / FaceDetector)** | **Alto** | Exige detectar rostos nos 10 quadros (`android.media.FaceDetector` nativo ou TFLite já presente no sistema), alinhar o recorte do rosto escolhido e mesclar as bordas (feathering) sobre o quadro base. Mais sensível a iluminação e ângulo da cabeça. |

---

### C) O que NÃO compensa ou NÃO dá para replicar igualzinho ao Lumia

1. **Pós-processamento "não-destrutivo" estilo Nokia 41 MP (Lumia 1020):** sem `SYSTEM_CAMERA`, o Camera Ultra está limitado a **12 MP** no pipeline padrão com RAW/HDR (50/200 MP foram descartados por incompatibilidade com RAW/bracketing).
2. **Alinhamento perfeito em cena escura ou câmera mexendo muito:** o Nokia usava OIS + tempo fixo curto dedicado no driver. Se o usuário mexer demais nos 3 segundos em baixa luz, o alinhamento 2D em Java não corrige rotação/perspectiva 3D pesada (vai exigir aviso *"Segure o celular firme"*, exatamente como no vídeo).
3. **Lenses (atalhos para apps externos antigos como 6tag/Cinemagraph):** irrelevante no Android atual — no Camera Ultra é muito melhor integrar os modos direto na barra do app.

---

## 3. Alternativa / Complemento: Usar **Foto em Movimento (Live Photo / Motion Photo)** além da Rajada

Além da rajada de 8–10 JPEGs, o próprio aparelho já gera (quando a opção **Foto em Movimento** está ligada no Foto sem RAW) um **clipe MP4 embutido dentro do `.jpg`** via metadado SEF (`MotionPhoto_Data`, ~1,5 a 3 s a ~30 fps, ~45–90 quadros).

| Critério | Rajada (*Burst*) | Foto em Movimento (*Live Photo / Motion Photo*) |
|---|---|---|
| **Viabilidade no Camera Ultra** | **Sim (alta)** — rajada sem limite já funciona | **Sim (alta)** — extrair o MP4 do SEF com `MediaExtractor`/`MediaCodec` em Java |
| **Resolução dos quadros** | **12 MP (`4000×3000`)** em todos os quadros | **~2–3 MP** (resolução de vídeo no MP4; só o quadro principal tem 12 MP) |
| **Captura antes do clique** | Não (só após apertar o obturador) | **Sim (~1,5–3 s antes do clique)** — captura contínua em anel |
| **Funciona com RAW ligado?** | **Sim** (inclusive sem limite na `fix51`) | **Não** (na `fix67`, RAW e Live Photo são mutuamente exclusivos) |
| **Edição depois (fotos antigas)** | Só se guardar os 10 arquivos da rajada | **Sim** — o clipe fica dentro do próprio `.jpg` na Galeria |
| **Melhor uso** | **Action Shot, Apagador e Motion Focus** em 12 MP reais | **Best Shot / Melhor Rosto retroativos** e edição de fotos já salvas |

**Conclusão prática:**
- **Rajada** é o melhor caminho quando se quer **12 MP reais e nitidez uniforme** (especialmente *Action Shot* e *Remover Objetos*, onde recortes de vários quadros se misturam na mesma imagem).
- **Foto em Movimento** é um complemento excelente e viável para **Best Shot** (salvar um instante exato antes do clique), **Melhor Rosto** (trocar expressão usando o MP4 embutido sobre o JPEG de 12 MP) e para **reprocessar fotos antigas da Galeria** sem precisar entrar num modo especial antes de fotografar.

---

## 4. Motorola Moto X Camera (`wFED_jXdvr4`) + Combinação Unificada no Camera Ultra

Baseado no vídeo `Motorola Moto X Camera App` (`1:54`), que mostra a interface minimalista anti-toque acidental do Moto X.

### Mockup Combinado (Moto X + Nokia Pro + Smart Cam)
![Mockup Combinado Moto X + Nokia](./mockups/mockup_motox_nokia_combinado.svg)

### Versões na Identidade Visual Canon EOS R-Series (`mockups/canon_ui/`)
Todos os 4 mockups acima foram adaptados para a identidade visual Canon EOS R-Series (OLED `#000000`, Vermelho `#C4161C`, Ciano `#4AB8FF`, 5 guias coloridas), acompanhados de 2 telas sugeridas (**Gravação Dupla** e **Câmera Ultra Assistant**) e **14 ícones exclusivos** em SVG + Android VectorDrawable XML:
- Documentação completa: [`./mockups/canon_ui/README.md`](./mockups/canon_ui/README.md)
- Galeria interativa local: `./mockups/canon_ui/index.html`
- Telas: `mockup_01_pro_arcos_canon.svg`, `mockup_02_smart_burst_editor_canon.svg`, `mockup_03_camera_ultra_canon.svg`, `mockup_04_gravacao_dupla_canon.svg`, `mockup_05_camera_ultra_assistant_canon.svg`, `mockup_06_motox_nokia_canon.svg`.

### Funções do Moto X vistas no vídeo & Viabilidade no Camera Ultra

| Função do Moto X | Dá para implementar? | Como combina com o Nokia Pro / Smart Cam no Camera Ultra |
|---|---|---|
| **Visor limpo anti-toque acidental** (sem botões fixos espalhados pela tela) | **Sim (baixo esforço)** | Modo opcional **"Visor Limpo"** (ou ativado ao gravar, evitando toques acidentais nas lentes ao focar). |
| **Menu em roda radial na borda esquerda** (desliza da esquerda para abrir ajustes e some ao soltar) | **Sim (médio esforço)** | `View` semicircular em `Canvas` na borda esquerda para **Flash/Lanterna, Timer, Grade, HDR/BKT e Smart 10Q** — deixa a tela limpa e complementa os **arcos manuais da borda direita (Nokia Pro)**. |
| **Tocar em qualquer lugar da tela para fotografar** (+ segurar para rajada) | **Sim (baixo esforço)** | Já planejado na §10 da lista. Tocar dispara 1 foto; segurar dispara **Smart Burst (8–10 quadros)** ou rajada contínua. |
| **Retículo arrastável de AF/AE** | **Sim (já temos parecido)** | Nosso toque AF/AE separado já existe; pode ganhar o retículo arrastável quando estiver no modo Visor Limpo. |
| **Deslizar da borda direita para abrir a Galeria** | **Sim (baixo esforço)** | Gesto de swipe abrindo o visualizador de mídia (`Intent` da galeria do app), liberando espaço na barra. |
| **Alternar Foto ↔ Vídeo discreto no canto** | **Sim (já temos)** | Mantém a alternância rápida sem poluir o centro da tela. |

---

## 5. Veredito: o que realmente vale fazer

- **Viabilidade técnica geral:** **Alta** — tudo que o Smart Cam faz acontece **pós-captura em Java** sobre uma rajada comum de JPEGs, então **não depende de permissões de root nem briga com o HAL da Samsung**.
- **Ordem recomendada se você quiser trazer isso para o Camera Ultra:**
  1. **Fase 1 (rápida e útil):** **Grades extras** (Áurea, Mira, Quadrado) + modo **Smart Burst** capturando 8–10 JPEGs com tela de **Best Shot** + **Remover Objetos (mediana automática)**.
  2. **Fase 2 (efeito visual clássico):** **Action Shot** (ligar/desligar quadros do movimento na mesma tela do Smart Burst).
  3. **Fase 3 (opcional):** **Melhor Rosto** e **Motion Focus** (e arcos concêntricos no Pro se quiser substituir ou complementar a barra horizontal).
