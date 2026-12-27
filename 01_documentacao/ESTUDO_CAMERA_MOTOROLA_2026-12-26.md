# Estudo estático — câmeras Motorola (2026-12-26)

Nada foi executado, instalado ou copiado. Versões: 3.2.51 / 3.2.54.1 (Android 4.x), 5.0.10 (Android 4.4+), Camera3 9.1 e Camera5 10.0.
- 3.2.x e 5.0.10: Java descompilado.
- 9.1 e 10.0: **só textos, layouts, XMLs, assets e nomes de libs**. Nelas, "como funciona" é suposição, salvo indicação.
- 3.2.54.1 x 3.2.51: nos textos, a única diferença é a remoção do upload automático de fotos de diagnóstico.

Custo: P (dias), M (1 a 2 semanas), G (mais que isso ou incerto). Libs Motorola/ArcSoft/Morpho são proprietárias: só servem de referência.

## 1. Gestos e toque (o mais aproveitável)

| Recurso | Versão | O que faz / implementação | No nosso app | Custo |
|---|---|---|---|---|
| Arrastar o quadro de foco/exposição | 3.2, 5.0.10 | **Visto** (Java). Quadro arrastável; cada movimento manda o centro como área de medição; o flash é desligado e a detecção de rosto parada durante o arraste (`TouchRoiComponent`, `ExposureActions`). Opções: toque para focar, automático com "arraste para compor", só exposição, foco + exposição. | Overlay próprio + `CONTROL_AE_REGIONS`/`AF_REGIONS` (Camera2), limitado a ~10-15 atualizações/s; AE travado ao soltar é ideia nossa. Fallback por `debug.clone.*`. | P/M |
| Tocar em qualquer lugar fotografa; segurar = rajada; arrastar para cima/baixo = zoom | 3.2, 5.0.10 | **Visto** nos textos de ajuda. | Opção nos ajustes; conferir conflito com os gestos da Samsung. | P |
| Torcer o pulso 2x (abre a câmera e alterna frontal/traseira) | 5.0.10, 9.1, 10.0 | **Visto**: 5.0.10 usa um sensor do fabricante obtido por reflexão (`TYPE_CAMERA_ACTIVATE`), não um algoritmo no app. | Alternar câmera com o app aberto: detectar 2 torções no giroscópio. Abrir o app de fora exige serviço permanente e o Android restringe abrir tela em segundo plano: não recomendado. | P (dentro) / G (abrir) |
| Detector de bolso | 5.0.10 | **Visto**: sensores de proximidade/luz/bolso, para evitar disparo acidental. | Proximidade + luz no lançamento por atalho. | P |
| Palma para foto; punho/pinça para pausar e parar vídeo | 10.0 (foto também na 9.1) | **Visto**: textos; `gesture_recognizer.task` + `libmediapipe_tasks_vision_jni` (MediaPipe). Gestos ligados a cada ação conforme os textos. | MediaPipe Gesture Recognizer (aberto) sobre quadros da prévia. A Samsung já tem palma para foto; o ganho é controlar o vídeo. | M |

## 2. Modos criativos

| Recurso | Versão | O que faz / implementação | No nosso app | Custo |
|---|---|---|---|---|
| Cor isolada (Spot Color), foto e vídeo | 9.1, 10.0 | **Visto**: seletor de cor + barra de intensidade; no vídeo a cor pode ser trocada gravando. Há modo próprio `MODE_SELECT_COLOR`. **Suposição**: máscara por matiz na GPU. | Shader: matiz dentro da tolerância fica, resto em cinza; conta-gotas no toque. Foto primeiro (pós-processo), vídeo depois. | P foto / M vídeo |
| Cinemagraph | 9.1 (**não achado** nos textos da 10.0) | **Visto**: segurar para gravar, dicas de manter parado, tela para pintar/apagar a área animada, laço normal ou vai-e-volta, salva GIF ou MP4; lib `libmot-cinemagraph-engine`. | Gravar 3 s, alinhar quadros (giroscópio/imagem), congelar um e compor pela máscara; exportar com `MediaCodec`. Exige boa estabilização ou tripé. | M |
| Tilt-shift (miniatura) | 9.1 (nome de modo), 10.0 (tutorial) | **Visto**: faixa de foco move com um dedo, largura e rotação com dois; `libminiaturebokeh.arcsoft`. | Shader de desfoque em faixa (linear/radial). | P |
| Frame Match (foto "tirada por outra pessoa") | 10.0 | **Visto**: 1º disparo guarda a cena como sobreposição transparente (com barra de opacidade); a outra pessoa alinha e dispara. | Só um overlay semitransparente do quadro de referência. | P |
| Cabine de fotos | 9.1, 10.0 | **Visto**: 4 fotos, 3 s entre elas, montagem. | Temporizador + colagem. | P |
| Longa exposição guiada (luz, água, trânsito, estrelas) | textos `lp_*` na 9.1; modo também na 10.0 | **Visto**: presets; estrelas pede 30 min ou mais; config cita `libarcsoft_stellartrack` e as libs `libas-stellar-track`. | Acumular quadros (máximo para luzes, média para água). Estrelas: depende de temperatura e bateria. | M |
| Recorte (Cutout) e troca de fundo | 9.1 | **Visto**: textos ("nenhum rosto"; editor para adicionar fundo). | ML Kit / MediaPipe segmentação no pós. | M |
| Action Shot | 10.0 | **Visto**: botão liga/desliga; texto fala em pessoas, cães e gatos em movimento. **Suposição**: obturador curto com escolha automática de quadro. | Teto de tempo de exposição + ISO auto + escolha do quadro mais nítido. | M |
| Foto em grupo | 9.1 (selfie girando o aparelho), 10.0 (corrige piscadas depois) | **Visto**: textos. | Trocar rostos entre quadros da rajada é difícil. | G |
| Melhor disparo / composição automática | 9.1 | **Visto**: "Best shot"; nivelamento + regra dos terços automáticos ("AI shot"). Método **não achado**. | Pontuar rajada (nitidez, olhos abertos, sorriso via ML Kit); salvar recorte nivelado como cópia. | M |
| Sorriso automático | 9.1, 10.0 | **Visto**: dispara quando todos sorriem (modelo TFLite na 10.0). | ML Kit Face Detection. | P |
| Cartoon para crianças; estilo próprio ("Signature Style"); filtros LUT | 10.0 / 9.1 | **Visto**: textos e 14 LUTs em `assets/msluts` (formato próprio). | Cartoon: imagem sobre a prévia. LUTs só com tabelas nossas. | P |

## 3. Retrato e profundidade

- **Retrato de uma lente**: a 10.0 traz `libarcsoft_singlecam_bokeh` (28 MB); a 9.1 usa dual cam (`libarcsoft_dualcam_refocus_*`) e o config tem `MODE_SINGLE_BOKEH`, que sem rosto cai em foto normal. **Visto**.
- **Seletor de "lentes de retrato"** (aberto, padrão, close): pares de zoom e nível de desfoque no config. **Visto**. No nosso app: atalhos 1x / 1,4x / 2x em retrato (P), respeitando a regra de usar lente real.
- **Editor depois da foto**: escolher o ponto de foco, fundo trocado ou em preto e branco. **Visto** nos textos; feito pelo app de galeria.
- **Vídeo retrato** com barra de desfoque: **visto** (9.1 e layout na 10.0). Prévia de profundidade limitada a 15 fps no config da 9.1 (`preview-rate-depth`).
- **Formatos de desfoque diferentes** (coração, estrela, giro, zoom): **não achado** em nenhuma versão.
- **Foco seletivo com uma lente, só de perto** (como o antigo da Samsung): **não achado** na Motorola. Ideia nossa: 2 a 3 fotos com `LENS_FOCUS_DISTANCE` diferentes e escolha/fusão depois (M). Isso usa só Camera2.

## 4. Vídeo, velocidade e esporte

| Recurso | Versão | O que faz / implementação | No nosso app | Custo |
|---|---|---|---|---|
| Super câmera lenta 960 fps | 9.1 (layouts também na 10.0) | **Visto**: grava, processa depois, tem editor, permite pular e salvar a lenta normal, avisa pouca luz; config aponta `libarcsoft_frc_8450` (nome indica interpolação de quadros, não 960 fps reais — **suposição**). | Interpolar um trecho do 240 fps (RIFE via TFLite/NCNN ou fluxo óptico). Copiar o fluxo de "cancelar mantém o original". | G |
| Câmera lenta 120/240/360 | 9.1 | **Visto**: textos; 5.0.10 já tinha SloMo simples. | Já coberto pelo nosso base. | — |
| Rastreamento de foco por toque (pessoas, cães, gatos, objetos) | 9.1, 10.0 | **Visto**: ajuste + `TrackingROIView`; texto cita suporte a 30 fps. | A Samsung já tem rastreio AF; só confirmar no clone. | — |
| Vídeo na horizontal dobrando/virando (DV) e girar para dar zoom | 10.0 (dobrável) | **Visto**: textos. | "Girar para zoom" via giroscópio é possível; utilidade baixa. | M |
| Cenas Esporte, Paisagem, Retrato noturno, Pôr do sol, Macro | 3.2 | **Visto**: nomes de cena passados ao HAL; efeitos sépia, solarizar, posterizar, quadro branco/negro. | Esporte = teto de exposição + AF contínuo (P). Efeitos = shaders (P). | P |
| Disparo por relógio (prévia, temporizador) | 5.0.10 | **Visto**: mensagens `/camera/*` do Wear. | A Samsung já tem controle pelo Galaxy Watch. | — |

**Não achado**: tour virtual, efeito glitch, modos de desfoque artísticos.

## 5. Ideias de interface
- Quadro de foco/exposição arrastável, sempre visível como opção.
- Tutorial de uma tela por modo, com título curto e exemplo.
- Barra única de intensidade para retrato, cor isolada e sobreposição.
- "Cancelar o processamento mantém o arquivo original" (super lenta).
- Aviso de HDR: ícone pisca quando há alto contraste (3.2).

## 6. Ordem sugerida
1. Arrastar foco/exposição (P/M).
2. Frame Match, tilt-shift e cabine de fotos (P cada).
3. Cor isolada em foto (P), depois em vídeo (M).
4. Cinemagraph (M).
5. Gestos para pausar/parar vídeo (M).
6. Interpolação para super lenta (G), só depois de medir desempenho e aquecimento.
