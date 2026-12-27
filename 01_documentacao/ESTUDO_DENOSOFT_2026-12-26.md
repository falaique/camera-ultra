# Estudo estático: "Dual Camera: Front & Back" (DenoSoft, com.denosoft.multicamera)

Data: 2026-12-26. Só leitura do APK (jadx, com textos pt-BR). Nada executado nem instalado; nenhum código ou arte copiado.
Legenda: **[V]** visto no APK; **[S]** suposição/inferência; **[NA]** não achado.
"Chaves" citadas são nomes de `res/values*/strings.xml` (split pt). Classes são nomes ofuscados do jadx e valem só para esta versão.

Base técnica [V]: Jetpack Compose (não há XML de layout das telas, só widget e anúncios), CameraX + Camera2, GL ES, MediaCodec, ML Kit/MediaPipe (rosto e segmentação), AdMob, Play Billing, proteção `pairip`. Por ser Compose ofuscado, a **posição exata** dos elementos na tela não é verificável estaticamente.

## 1. Telas e organização

- **Câmera** (principal). **Configurações**. **Biblioteca**. Editor de foto e de vídeo. Informações da câmera. Premium. Editor do widget "Foto favorita". [V]
- **Barra de ferramentas** em 4 grupos semânticos (enum `qq6`, itens em `xr0`) [V]:
  - Sobreposição: filtro, ocultar áreas (censura), carimbo.
  - Dupla: recorte de pessoa (cutout), avatar, layout.
  - Captura: microfone, exposição, flash.
  - Sistema: configurações.
- Posição da barra escolhível: **Em cima, Esquerda ou Direita** (vertical, ao alcance do polegar), `settings_hud_position*`. [V]
- **Modos**: dois eixos separados. Foto/Vídeo (`capture_mode_*`) e **Dupla / Dividida / Simples** (`shoot_mode_*`, nessa ordem no enum `d16`). [V]
- Outros controles: trocar câmeras, chips de zoom com ajuste fino por arraste (`zoom_scrub_a11y`), chip Vertical+Horizontal, timelapse, captura inteligente ao lado do obturador, bloquear gravação, foto durante gravação, marcador durante gravação, contador de rajada. [V] Obturador embaixo com miniatura e troca ao lado: [S].
- **Modo "Ajustando o layout"** (`arrange_mode_title`, botão "Voltar à câmera"): estado próprio para mover e redimensionar elementos sobre a prévia. [V]

## 2. Layouts de câmera dupla

- **Dupla (PiP)** [V]: janela secundária arrastável; tamanho e posição salvos separados para retrato e paisagem (`pip_*_landscape`); proporção própria, "Personalizado" redimensiona na tela.
  - Molduras (`pip_frame_*`): sem borda, quadrada, arredondada, suave, desfoque, círculo, cápsula, dupla, tracejada, espessa, recorte.
  - Cores: transparente, branco, preto, dourado, prateado, coral, personalizada.
  - Rótulo na janela (`pip_label_*`): desligado, Vista, Eu, data, texto próprio.
  - Avatar no lugar da pessoa recortada: Real, Fox, Mint, Robô.
- **Dividida** (enum `u66`) [V]: auto, cima/baixo, esquerda/direita, diagonal e diagonal invertida; fração da divisão ajustável (`split_top_fraction`). Sempre preenche a tela.
- **Vertical e horizontal** (`tall_wide_*`) [V]: uma captura salva dois arquivos, com quadros de corte desenhados na prévia; chips "Vertical" e "Horizontal". Opção de capturar maior para os dois manterem a resolução. Se o aparelho não sustentar no vídeo, grava um 4:3 sem coberturas nem carimbo e avisa. Recorte a partir de 4:3: [S] forte.
- **Presets de layout** [V]: seção "Padrão" (só muda a disposição) e "Meus conjuntos" (restaura o visual inteiro); salvar, renomear, "(editado)", atualizar. 1 espaço grátis.
- **Depois da captura** [V]: com "salvar originais", o editor refaz o layout; no vídeo há troca de câmera por trecho e "troca automática segue quem está falando" (análise de rosto).

## 3. Textos e apresentação dos recursos

Padrões que funcionam [V]:
- Cada ajuste tem subtítulo que diz o efeito e o limite, por exemplo "Não é salva em fotos ou vídeos" (grade, nível) ou "Apenas no modo simples" (HDR).
- Recurso indisponível tem diálogo próprio dizendo o que não funciona, por quê (limite do aparelho, não do app) e o que continua funcionando (`dual_unavailable_*`).
- Timelapse mostra a conta: "1 min de gravação vira cerca de N s. Salvo sem som".
- Microfone: aviso ao conectar, com "Toque para trocar"; avisa que não dá para trocar gravando.
- Captura inteligente com estados falados: "Pronto", "Esperando a pose", "mude de pose".
- Redimensionar vídeo mostra largura, altura e tamanho estimado.

## 4. Ajustes

Grupos (`settings_group_*`, classe `uv5`): **Captura, Qualidade da imagem, Tela e controles, Salvamento e biblioteca**, mais aplicativo/comunidade. [V]

| Ajuste | Opções [V] |
|---|---|
| Proporção (principal, secundária, foto, vídeo) | tela cheia, original, livre, 1:1, 4:5, 3:4, 9:16, 16:9 e outras (`pt4`); nem todas em todo lugar [S] |
| Resolução (frontal e traseira, separadas) | SD, HD, FHD, 4K (`i77`) |
| Taxa de quadros | Auto, 30, 24, 10 (`s57`). **Sem 60** |
| Temporizador | desligado, 3, 5, 10 s |
| Rajada | 3 ou "segurar" com limite 10/20/30/50/100; 3, 5, 10 fps ou máx.; prioridade velocidade/qualidade |
| Timelapse | 2, 5, 10, 15, 30x |
| Botões de volume | obturador, zoom, volume |
| Outros | som, vibração, espelho frontal, grade de terços, nível, estabilização, vídeo HDR, Ultra HDR, fotos 4K simultâneas, posição da barra, restaurar padrões |

## 5. Pago

Premium mensal, anual (teste de 7 dias) e vitalício (`c35`, `premium_plan_*`). Preços vêm da Play Store: **[NA]** no APK. Há anúncios no grátis. [V]

Pago [V]: sem anúncios; salvar originais separados; mais presets; rajada; carimbos avançados e logo; cor de moldura livre; microfone Bluetooth; timelapse dual; abrir na galeria do aparelho; música de fundo; troca automática de câmera; widgets extras. Várias podem ser testadas na prévia antes de pagar.

## 6. Técnica

- **Lentes** [V/S]: trabalha com uma traseira lógica e uma frontal. Não achei seleção própria de lente física (o `setPhysicalCameraId` presente é da biblioteca CameraX [S]). Ultra-wide só via zoom menor que 1x. Chips: mínimo (ex. 0,5/0,6), 1x, 2x e, em uma variante, o máximo (`ci7`).
- **Simultaneidade** [V]: CameraX concorrente. Sem suporte, há modo "híbrido" (traseira em CameraX e frontal em Camera2: `mc0`, `rc0`, `Camera2DualCtl`), com registro de falhas por aparelho. Sem nenhum, só "Simples".
- **Composição** [V]: GPU. `CompositionSettings` do CameraX (`jz1`) com shader de canto arredondado e borda (`iz5`); compositor e codificador próprios ao vivo (`LiveDualCompose`, `LiveDualEncoder`, `bt3`, `kt3`). Arquivos originais podem ser salvos em paralelo. Se a composição falha, cai para o arquivo da lente principal.
- **Fotos** [V]: JPEG. Em dupla, por padrão uma câmera depois da outra; 4K simultâneo é opção experimental com retorno automático. Ultra HDR só simples traseira. HEIC/HEIF: **[NA]**.
- **Vídeo** [V]: máximo 4K (lado maior 3840); lista de fps chega a 30. Codificadores próprios em **H.264** (`kt3`, `tka`): cerca de 1,5 Mbps até o teto da qualidade; no modo acelerado, 4 a 40 Mbps. HDR HLG 10 bits só no modo simples, provavelmente HEVC pelo CameraX [S].
- 4K nas duas câmeras ao vivo depende do aparelho; o próprio app avisa que pode usar qualidade inferior. Máximo real no S25 Ultra: **[NA]** (exigiria teste).

## 7. Ideias de interface para o nosso app

Custo: P (até 1 dia), M (2 a 4 dias), G (1 semana ou mais). Estimativa grosseira. Seguir `DIRETRIZES_UI_CANON.md`; sem mexer na hierarquia dos XMLs Samsung (views/overlays próprias).

1. **Barra agrupada por função, com lado escolhível** (topo, esquerda, direita), separadores finos; lembra a coluna de botões Canon. M.
2. **Meus conjuntos no estilo C1/C2/C3**: salvar o estado da tela (lente, formato, barras, sobreposições), com "(editado)" e "Atualizar". M a G, conforme quantos ajustes entram.
3. **Chip Vertical+Horizontal com quadros-guia na prévia**, nas cores das guias Canon. Só as guias: P. Salvar os dois recortes em foto: M. Em vídeo: G.
4. **Modo "Ajustando" para sobreposições**: arrastar histograma, guias e medidores, com botão "Voltar à câmera" e posição separada retrato/paisagem. M.
5. **Subtítulo de efeito em cada ajuste** ("não é salvo na foto", "só na lente principal"). P.
6. **Diálogo honesto de indisponível**: o que, por quê e o que continua funcionando; útil para os limites do HAL por lente. P.
7. **Selo de entrada de áudio no visor** com aviso ao conectar microfone e "toque para trocar". M.
8. **Conta antes de gravar**: tempo final do timelapse, tamanho estimado e tempo restante no visor. P.

Fora da prioridade: avatares, figurinhas, widget e carimbos decorativos.
