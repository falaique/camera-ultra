# Estudo estático — Google Camera (Pixel Camera) 11.3.038

Data: 2026-12-26. Só leitura do pacote (nada executado nem instalado; nenhum código, modelo ou arte copiado).

**Legenda:** [V] visto no pacote (texto, layout, nome de arquivo ou de símbolo) · [S] suposição/interpretação · [NA] não achado.
**Limite do método:** textos e nomes mostram que o recurso existe, não como ele se comporta. A tela não foi vista rodando.

## 1. O pacote

- [V] 85 entradas: `base.apk` (~56 MB) + módulos separados. Idioma pt-BR está dentro do `base.apk` (não há split de idioma).
- [V] Módulos por chip (`p22` a `p26`, e variantes por aparelho): `hdrplus`, `portrait`, `instant_night_sight`, `all_in_feature`, `deepmode`, `deeprestore`, `motion_blur`, `focus_stack`, `smartcapture`, `smartzoom`, `l2l`, `roi_tracking`, `geo_cal`, `lightcycle` (Photo Sphere), `imax`, `hotshot`, `made_you_look`.
- [V] `libgcastartup.so` (~200 MB) concentra o motor `gcam`.
- [V] Interface mista: XML (~405 layouts) com sliders em Compose.

## 2. Modos e recursos

| Recurso | O que faz | Apresentação e ajustes |
|---|---|---|
| Foto | HDR+ padrão; Ultra HDR opcional | [V] Ajustes rápidos em abas **Geral / Pro** (foto) e **Geral / Mais** (vídeo). Proporção, timer, resolução 12/50 MP (50 MP desliga se esquentar), RAW+JPEG |
| Controle duplo de exposição | Dois ajustes independentes: **Brilho** e **Sombras**, mais balanço de branco | [V] "Controles de acesso rápido": toca no visor e aparecem sliders; lados esquerdo/direito configuráveis, ordem por arrastar; botão de voltar ao automático em cada um. Com ISO/obturador manual, brilho e sombras ficam travados, com aviso e "Redefinir" |
| Pro (manual) | Foco, obturador, ISO, exposição, sombras, WB, seleção de lente | [V] Cada controle tem folha "saiba mais". Seleção de lente Automática/Manual. Foco manual com **realce de foco (peaking) e janela ampliada (PiP)**; o foco trava ao soltar |
| Estilos ("Estilos de Câmera") | Original, Sutil, Natural, Retrô, Digital, Clássico, Veludo, Baunilha, Sombras, Preto e branco | [V] Escolha no primeiro uso, opção de lembrar; ajustes finos de calor, tonalidade, contraste, altas luzes, sombras, vibração, nitidez, granulação; filtro P&B (vermelho, laranja, amarelo, verde, azul) |
| Visão noturna | Captura longa multiquadro | [V] Modo próprio e automático dentro do modo Foto/Retrato (Automática/Ativada/Desativada). Obturador vira lua |
| Astrofotografia | Até 4 min | [V] Opção dentro da Visão noturna: Automática/Desativada. Ativa com o aparelho estável, timer de 5 s automático, avisos "muito claro", "instável", "deixe o zoom em 1x", minutos restantes, som ao terminar, animação opcional, opção de exportar também o **time-lapse do céu** |
| Melhor Foto | Vídeo curto em volta do disparo; escolhe o melhor quadro | [V] Ligado/Automático/Desligado; escolha na galeria pela barra de quadros. Não funciona com flash, visão noturna, alta resolução ou macro. "Rostos conhecidos" prioriza pessoas frequentes (dado local) |
| Melhor foto automática / Smartburst | Junta as melhores expressões; sequência que mostra só as melhores | [V] Aviso "Melhores expressões capturadas" |
| Me adicione | Duas fotos combinadas para o fotógrafo aparecer | [V] Passo a passo: tirar a 1a deixando espaço, entregar o aparelho, o 2o fotógrafo alinha com a sobreposição e tira. Só 1 pessoa na 2a foto; há limite total de pessoas; pede cena parada e fundo com detalhe. Animações de ensino |
| Longa exposição | Borra o que se move (água, luzes) | [V] Modo próprio; salva também a "Original" |
| Panorâmica de movimento | Sujeito nítido, fundo borrado | [V] Modo próprio; salva também a "Original" |
| Foco macro | Foco de perto | [V] Automático/Ativado/Desativado, chip "Foco macro fixado", folha com a distância mínima em cm, desliga se esquentar; incompatível com visão noturna automática e foco travado |
| Retrato | Desfoque de fundo | [V] Controle de Desfoque (slider em %), retoque facial Desativado/Sutil/Suave com exemplos, visão noturna no retrato, opção de salvar profundidade para apps sociais. [V] No motor há profundidade por lente única (`monocular_processor`), por dual pixel (`pd_*`) e por duas lentes (`stereo`), além de iluminação de retrato (`relighting`). [NA] Controle de luz de retrato na interface |
| Panorama | Guiado por pontos, com direção | [V] Há versão noturna |
| Photo Sphere | 360 graus | [V] |
| Time Lapse | Velocidade automática ou fixa | [V] Visão noturna em time-lapse; mostra quanto gravar para quantos segundos de vídeo |
| Vídeo | 1080p, 4K, 8K, HDR 10 bits, HEVC | [V] Otimizar QPS (ajuste automático de fps), zoom de áudio, pausa, aviso de 100 GB, escurece a tela em gravação longa |
| Estabilização | Padrão / Ativa / Fixa (tipo tripé) | [V] Folha com vídeos comparativos; a Fixa avisa se o ângulo sair |
| Desfoque cinematográfico | Vídeo retrato a 24 fps | [V] Toque no assunto para focar |
| Efeito cinema | Deixa a panorâmica lenta e suave | [V] |
| Câmera lenta | — | [V] Fator mostrado como fração |
| Visão noturna de vídeo / Otimização de vídeo | Melhora luz, cor, estabilidade e zoom | [V] Vídeo comparativo; incompatível com Pasta trancada e economia de armazenamento. [S] A Otimização depende de processamento na nuvem |
| Captura Mágica | Grava vídeo e extrai as melhores fotos | [V] O próprio texto diz que partes vão para servidores |
| Assistente de Fotografia | Olha a cena, sugere ideias e guia passo a passo | [V] Precisa de rede |
| Enquadramento Assistido | Som, vibração e descrição para baixa visão | [V] |
| Outros | Teleprompter; selfie com a câmera traseira e "Foco no olhar" (dobráveis); zoom com IA ("Zoom Profissional"); modo subaquático; Credenciais de conteúdo | [V] |

### Detalhes de interface que valem copiar a ideia

- [V] Estrela da casa: cada recurso tem uma **folha inferior** com o que é, exemplo antes/depois e o motivo quando está indisponível ("X não funciona com Y").
- [V] Chips de sugestão no visor ("Use o modo retrato", "Use a Astrofotografia", "lente suja").
- [V] Timer com a palma da mão; **luz traseira pisca na contagem regressiva**; som por etapa do timer.
- [V] Ação configurável das teclas de volume e comandos personalizados de teclado (disparo, zoom, trocar câmera e modo).
- [V] Grade 3x3, 4x4, proporção áurea; aviso de lente suja; dica de ângulo de selfie; dicas de rosto perto/longe.
- [V] Modo de abertura padrão configurável; "Economia de armazenamento".

## 3. Arquitetura do HDR+ (só o visível)

Fluxo montado a partir de caminhos de código e mensagens dentro de `libgcastartup.so`. A ordem é [S]; os nomes são [V].

1. **Exposição (AE):** banco de exemplos (`ae_exemplar`, `ae_training_database`), modelo `eclipse`, `tet_model` (TET = tempo total de exposição x ganho), `motion_model`. Preferências de brilho separadas para pessoas e geral.
2. **Plano da rajada:** quadros ZSL (antes do toque) + bracketing + quadro **ultracurto**. `base_frame_selector` escolhe a referência.
3. **Alinhamento:** pirâmide Lucas-Kanade, modelo (`align_ml`, `almond`), dados de giroscópio/OIS.
4. **Fusão:** `spatial_merge` / **Sabre** em OpenCL, para Bayer, Quad Bayer e PD; máscara de rejeição de movimento; `wiener_merge` como caminho alternativo [S].
5. **Bento** [V]: usa o quadro ultracurto para recuperar áreas estouradas (com "inpainting"); é pulado se o quadro estiver borrado ou não houver estouro.
6. **Cyclops** [V nomes, S função]: junta quadros com focos diferentes (parâmetros de distância em dioptrias, profundidade de campo, máscara de oclusão). Há também `focus_stack` próprio, com decisão automática de disparar.
7. **Acabamento (`finish_raw`):** preto, pixels ruins, demosaico, redução de ruído de luma/croma, AWB (inclusive por assunto), correção de luz difusa/névoa, tonemap global + local (`hdrnet`, grade bilateral), LUT 3D, nivelamento de sombras, máscara semântica, céu, nitidez variável por área, mapa de ganho Ultra HDR.
8. **Depois:** `Kepler` (super-resolução generativa para zoom, ligada a partir de um zoom mínimo), desfoque de rosto (`deblur`), `lasagna` [NA função].

**Parâmetros visíveis (nomes, sem valores):** `max_zsl_payload_frames`, `num_base_frame_candidates`, `max_exposure_time_ms`, `max_tet`/`min_tet`, `max_hdr_ratio_default`, `max_hdr_ratio_night_sight`, `night_sight_gain_scale_factor`, `max_post_capture_gain_zsl`, `bracketed_sharpness_threshold`, `portrait_hdr_gain_cap_at_max_hdr_ratio`.

**Modelos no módulo `hdrplus` p25 [V]:** `pecan` (3 versões), `walnut`, `almond`, `edamame`, `eclipse`, `hawk`, `gyrfalcon`, `lancet`, `kepler`, `deblur/pwcnet`, `mosaic`, LUTs de AWB (`awb_multi_cluts.bin`) e 5 arquivos de nome ofuscado.
**Visão noturna p26 [V]:** um `denoiser.tflite` de ~200 MB mais estado de codificador; [S] redução de ruído do tipo difusão, só no chip mais novo.
**Recursos de grupo (`all_in_feature`) [V]:** modelos de rosto, pose, segmentação panóptica, recorte (matting), profundidade, fluxo óptico, ordem de profundidade de pessoas, sombra e harmonização (`film_blender`).
**Retrato p25 [V]:** só arquivos de nome ofuscado (o maior ~200 MB).

## 4. O que dá para refazer no nosso app

**Depende do Pixel / não portar:** o motor `gcam` inteiro (ajustado por sensor e lente), modelos com operadores do TPU Tensor (`custom_op`, `p22`–`p26`), calibrações (`geo_cal`, dual pixel), Kepler, Otimização de vídeo e Captura Mágica (nuvem), recursos de tela dobrável. O pacote é proprietário: aproveitamos **ideias**, não arquivos.

No Galaxy, partes já existem na Samsung (noite, astro no Expert RAW, motion photo, longa exposição na Galeria, retrato, vídeo retrato): antes de fazer, conferir o que o clone já tem. Custos são estimativas [S]; P = pequeno, M = médio, G = grande.

| Ideia | Como faríamos | Custo | Observação |
|---|---|---|---|
| Sliders **Brilho + Sombras + WB** no toque | Brilho = compensação de exposição; sombras = curva de tom (`TONEMAP_CURVE`) ou parâmetro Samsung equivalente; botão "auto" por controle | P (brilho/WB) / M (sombras) | Testar se a HAL aplica a curva na foto salva, não só na prévia |
| Travar/avisar conflitos com manual | Desabilitar slider e mostrar "redefina ISO/obturador" | P | |
| Folha "por que está indisponível" | Texto por conflito de recurso | P | Evita "botão que não faz nada" |
| Luz/flash piscando no timer, sons por etapa | Lanterna durante a contagem | P | Desligar quando o flash atrapalhar |
| Foco manual com peaking + lupa PiP | Realce por gradiente na prévia; recorte ampliado | M (só a lupa: P) | |
| Macro automático com chip e distância | `LENS_FOCUS_DISTANCE` abaixo do limite → ultra-angular; chip para desligar; histerese e proteção térmica | P/M | Troca para lente real |
| Ajuda de astro (estável, muito claro, zoom 1x, timer 5 s, tempo restante, som) | Giroscópio + leitura de exposição, em cima do modo longo/intervalômetro | P | Serve a qualquer captura longa |
| Time-lapse do céu junto com a foto astro | Guardar os quadros e montar MP4 | M | |
| **Longa exposição** (água/luzes) | Rajada ou fluxo YUV: média (água) e máximo (rastros), salvando a original | M; com alinhamento à mão livre G | No tripé é simples |
| Empilhamento noturno/astro próprio | Média de RAW; alinhar estrelas | M (tripé) / G (à mão) | Ver estudos de RAW já feitos |
| **Me adicione** | 1a foto vira sobreposição translúcida; 2a foto; composição com máscara desenhada a dedo | M manual / G automático | A versão manual já é útil e não usa modelo |
| Melhor expressão na rajada | Pontuar nitidez e olhos abertos, sugerir o melhor quadro | M | Trocar rostos entre quadros: G |
| Panorâmica de movimento | Alinhar rajada no sujeito e borrar o fundo | G | Precisa de segmentação (modelo de licença livre) |
| Desfoque com lente única ("foco seletivo") | Profundidade monocular de licença livre ou duas fotos com focos diferentes | M (duas fotos) / G (modelo) | Liga com o interesse no antigo foco seletivo |
| Empilhamento de foco | 2–3 disparos variando o foco e fundir por nitidez | M | Útil em macro; exige alinhamento |
| Estilos + filtros P&B + granulação | LUT/matriz na prévia e no JPEG | M | Só P&B com filtro de cor: P |
| Teleprompter | Overlay rolante no vídeo | P | Útil com câmera frontal |
| Teclas de volume / obturador Bluetooth configuráveis | Mapear `KeyEvent` | P | |
| Grade áurea, dica de ângulo de selfie, rosto perto/longe | Overlays | P | |
| Aviso de lente suja | Heurística de baixo contraste/halo | M | Falso positivo é provável |
| Estabilização "Fixa" | Estabilizar por giroscópio com recorte forte | G | |
| Efeito cinema (pan lento) | Reprocessar o vídeo com o giroscópio | G | |

**Sugestão de ordem (mais valor por esforço):** brilho/sombras no toque; ajudas de captura longa; avisos de indisponibilidade; luz no timer; lupa no foco manual; longa exposição em tripé; "Me adicione" manual.

## 5. Não achado

- Valores dos parâmetros do HDR+ e pesos/arquitetura interna dos modelos (nomes apenas).
- Texto de interface para iluminação de retrato e para empilhamento de foco.
- Comportamento real das telas (nada foi executado).
