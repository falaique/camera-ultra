### P0 — CRÍTICO (Crashes, Travamentos e Core Quebrado)



usar motor do proshot para fotos raw, AEB bracketing raw e exposições acima de 30s.

- **Enquadramento Automático:**
  - Corrigir crash ao tentar ativar esse modo na barra inferior de controles dentro da aba vídeos.
- **Potencializador de Foco (Foto):**
  - O potencializador de foco que faz a câmera ultrawide fazer a foto no modo automático, quando clica uma foto com ele ligado, a câmera crasha. No modo vídeo o potencializador de foco funciona normalmente.
- **RAW / RAW+JPG no Modo Auto & Crash na 3x:**
  - Ao fotografar em RAW ou RAW + JPG no modo auto, a câmera ainda está quebrada, registra somente a foto em JPG de forma correta. Ao atingir a lente de 3x e clicar a câmera crasha na hora. Ao fotografar em 5x volta a funcionar com o comportamento normal, mas o RAW é subexposto ainda. Câmera de 1x e 5x apresentando comportamento semelhante: salva JPG sem esforço e RAW com subexposição extrema. Câmera UW 0.6x salva apenas o JPG sem RAW e câmera T 3x crasha ao clicar. RAW também não aparece na frontal e nem aparece o botão RAW na frontal.
  - Precisa corrigir:
    - RAW não é salvo na UW e nem na frontal.
    - Lente de 3x crashando.
    - Subexposição dos RAW em relação ao JPG salvo.
- **Primeira Exposição (3A) ao Abrir o App:**
  - A primeira exposição da câmera em modo foto, assim que ela abre está ficando travada até que o usuário tenha que clicar na tela para fazer exposição, o que acaba deixando o preview super/sub exposto até o usuário clicar. Ler documento `'Camera 3A'` na pasta `raw` para mais detalhes.
- **Video Pro:**
  - Corrigir travamento e delay ao entrar no modo.
- **Preview de Zoom Quebrado (Modo Foto):**
  - A partir de 15x o zoom trava no preview. Mesmo que dê mais zoom, ele mostra somente até 15x na tela; quando atinge 30x ele liga a visualização em miniatura e essa mostra onde está o zoom, mas ainda assim sem reproduzir o recorte de zoom em tela cheia.
- **Ícone de Estabilização:**
  - Corrigir o ícone de estabilização: mesmo quando está desligada, fica mostrando estabilização digital ligada em amarelo e não o boneco cortado.
- Fundir modo video duplo com modo video normal, porque quando eu fundir o modo video pro dentro do modo video eu quero poder gravar com 2 cameras ao mesmo tempo e também controlar os parametros delas com as funções do pro. quando ativado modo gravação dupla, os controles do modo pro também precisam duplicar lente 1 lente 2 para comandar as coisas separadamente.
- ao mostrar a palma para a camera selfie, antes de iniciar o trigger automatico, verifique se a palma permanece por pelo menos 1 segundoantes de começar o timer e disparo.
---

### P1 — ALTA (Qualidade de Imagem, Modos Quebrados e Exposição/HDR)

- **Modos Quebrados / Indisponíveis:**
  - Resolução de 200mpx não está disponível no modo foto como deveria.
  - Modo Pro (50MP): ultrawide não abre; principal gera JPG de 50MP mas RAW de apenas 12MP; 5x cai na 1x.
  - Alta Resolução: 24MP na lente 3x quebrado (usar principal de 200MP para fazer a foto ou tirar em 12mpx no 3x óptico mesmo); liberar 200MP apenas na lente 1x.
  - Live Photo: desabilitar automaticamente ao ativar RAW (e vice-versa).
- **Processamento de 24MP e 50MP:**
  - O processamento de imagens de 24 e 50mpx está quebrado, resultando em fotos de resolução elevada mas com cores destoantes da foto de 12mpx, inclusive em grau de detalhamento insuficiente, não mostrando texturas reais e superiores à imagem de 12mpx.
- **Modo Retrato (Foto):**
  - Corrigir desfoque artificial na câmera traseira (funcionando apenas na frontal, onde só a iluminação de estúdio está quebrada).
- **Video Retrato:**
  - Corrigir desfoque artificial que não está ativando.
- **Disparos e Ferramentas (Scanner):**
  - Corrigir digitalização de documentos na interface de foto.
- **Preview vs. Resultado Final:**
  - Corrigir estouro/superexposição e oscilação de exposição no preview (principalmente na frontal). Alinhar HDR ao vivo e nitidez do viewfinder com o arquivo final.
- **Processamento HDR e Alta Resolução:**
  - Melhorar HDR em fotos de 24MP+ (ainda saindo estouradas).
  - Reduzir o delay de processamento/preview em fotos de alta resolução.
- **Redução de Ruído:**
  - Melhorar algoritmo (principalmente na câmera frontal no escuro, que ainda está inferior ao nativo).
- **Brilho da Tela:**
  - Aumentar brilho ao máximo na captura do Modo Noturno frontal e ao ativar o flash frontal, para iluminar as selfies.
  - Maximizar brilho apenas na área do viewfinder no modo foto (igual ao comportamento de HDR no vídeo).
- **Balanço de Branco Manual:**
  - Corrigir desvio esverdeado/magenta; adicionar slider de compensação Verde/Magenta junto ao Amarelo/Azul.
- **Modo Noturno (Correções por Lente):**
  - Night mode quebrado na 0.6x e 3x; na 5x não processa (foto continua escura).
- **Panorâmica (Estabilização e Exposição):**
  - O modo panorama com a câmera frontal está saindo tremido toda vez — verificar se é possível implementar alguma forma de estabilização.
  - Deixar exposição no automático (hoje trava no primeiro quadro).

---

### P2 — MÉDIA (UI/UX, Lentes, Novas Funcionalidades e Camera Assistant)

#### [UI, Controles e Métodos de Disparo]
- **Reorganização dos Menus (Superior vs. Inferior):**
  - Mover todos os controles que aparecem na barra inferior para o topo.
  - Assim, deixar somente o menu superior; o menu inferior poderia ser completamente removido ou, em vez de expandir horizontalmente, expandir na vertical. Dentro desse menu novo, vazio, abrigar os atalhos de zoom e lentes, para tirar da interface principal e assim deixá-la mais limpa.
- **Ocultar Controles na Gravação:**
  - Evitar toques acidentais nas lentes ao tocar para focar.
- **Controle Deslizante de Zoom mais Curto:**
  - O controle deslizante de zoom da câmera poderia ser mais curto, mesmo que fique menos preciso, para o usuário conseguir deslizar o dedo entre mínimo e máximo sem precisar scrollar (deixar mais curto entre mínimo e máximo, como no iOS é hoje). Agora tem que puxar o dedo todo até o final e não sai do 0.6x até o 100x.
- **Menu de Áudio no Topo (Vídeo):**
  - No menu de vídeo, criar um menu como se fosse o da resolução e fps lá no topo, só que para áudio. Um menu que abrisse todas as opções de microfone e monitoramento de áudio que já temos no modo pro.
- **Novos Métodos de Disparo:**
  - Tocar em qualquer lugar da tela para capturar (facilita o uso para tirar selfies enquanto a mão está esticada).
  - No menu métodos de disparo, adicionar opção de mostrar palma ou sorrir na câmera para capturar, ou algum modo inteligente que detecta a pessoa e dispara automaticamente após algum gesto.
- **Quick Record & Burst Mode:**
  - Quick Record: reduzir delay ao segurar o obturador no modo foto (ex: desativando estabilização nesse modo). Talvez trocar o gatilho: hoje modo burst/sequência é arrastando para baixo o botão do obturador e segurando grava; se fosse o contrário, apertar e segurar ativasse o burst/sequência e deslizar para baixo gravar quick take?
  - Burst Mode: remover limite de 100 fotos sequenciais.

#### [Lentes, Distância Focal e Presets]
- **Nomenclatura Opcional no Camera Assistant (mm vs. nºX):**
  - Permitir exibir em X ou mm (ex: 0.6x ou 13mm) e corrigir zoom para bater metadados EXIF (hoje 1.5x registra 34mm, então aumentar o 1.5x para o nível correto que registre 35mm).
  - Padrões: 13mm UW, 23mm W, 69mm T e 115mm ST.
  - Adicionar opções opcionais e selecionáveis nos menus de atalho da câmera assistente pelo usuário: 16mm, 20mm vindos da UW; 28mm, 35mm, 50mm vindos da W; 70mm vindos da T (como 69 é bem próximo, remove a opção de 69mm ao ativar os 70mm); se possível ativar 90mm vindos da W mesmo tendo já passado pela T; 120mm vindos da ST (remover os 115mm já que estão próximos também ao ativar nesse modo); 150mm, 200mm, 250mm, 300mm, 450mm, 500mm, 600mm e 2300mm sendo o máximo, todos vindo da ST.
- **Contador em Tempo Real:**
  - Mostrar distância focal equivalente em mm durante o pinch-to-zoom ou arraste.
- **Slider Contínuo (13mm a 285mm) / Atalhos Personalizáveis:**
  - Substituir botões fixos por atalhos configuráveis ou slider marcando cortes sem perda:
    - 0.6x (50MP): 13mm, 18mm (1.4x)
    - 1x (200MP): 23mm, 35mm (1.5x / ~88MP), 46mm (2x / 50MP), 92mm (4x / 12.5MP)
    - 3x (10-12MP): 69mm (ou crop da 1x em baixa luz)
    - 5x (50MP): 115mm, 230mm (10x / 12.5MP), ~285mm (12.5x / 8MP)
- **Presets de Ruído / Nitidez / Suavização (Topo da UI):**
  - 0 - Sem redutor, sem nitidez, sem suavização
  - 1 - Sem redutor, nitidez ligada, sem suavização
  - 2 - Redutor ligado, nitidez ligada, suavização média
  - 3 - Redutor ligado, nitidez ligada, suavização alta

#### [Vídeo, Foto e Modo Noturno]
- **Unificação da Gravação Dupla:**
  - Existe modo de gravação dupla pelo menu inferior da tela, e outro via modo dedicado. Seria bom se os dois fossem unificados em uma coisa só. O modo que existe hoje pelo menu inferior limita a gravação em apenas 1080p e não permite escolher proporção 4:3 ou 1:1. Porém, a forma como ele permite escolher o layout de visualização (pic-in-pic flutuante ou lado a lado vertical e horizontal) é útil (última opção do menu). O padrão verticalmente é super interessante pois permite visualizar os 2 quadros inteiros sem cortes no enquadramento.
  - Liberar gravar perfil LOG no modo câmera dupla.
- **Dual Rec Avançado:**
  - Opção de gravar simultaneamente em horizontal e vertical (em arquivos separados, usando guia central de enquadramento).
- **FPS Automático (Vídeo):**
  - Consertar para suportar FPS mais altos em baixa luz — hoje não está sendo adaptado para menos fps caso tenha pouca luz. Ao ser ativado, se o celular detectar pouca luz para a cena ele deve automaticamente abaixar os fps para 24fps para ganhar mais luz, e ao ficar disponível mais luz a gravação volta para o fps original.
- **Slow Shutter em Video Pro:**
  - Permitir obturador mais lento que 1/30.
- **Controles Pro no Vídeo Padrão:**
  - Fundir controles do Video Pro (foco, WB, shutter etc.) ao modo Vídeo normal.
- **Modo Noturno Integrado no Automático (estilo S26 Ultra/iPhone):**
  - Seletor direto no ícone de lua (Off / Auto / Max) sem precisar trocar de modo.
- **Novo Modo Noturno Dedicado:**
  - Ao mover o noturno básico para o automático, transformar o dedicado em modo de Astrofotografia (puxando as funções do Expert RAW).
- **Foto e Modos Gerais:**
  - Timelapse em LOG: permitir gravação com perfil de cor LOG.
  - Frontal: liberar Panorâmica e pinch-to-zoom.
  - Flash: adicionar opção Torch (lanterna contínua antes do clique).
  - Sliders Rápidos: saturação, nitidez e contraste no modo foto e vídeo; toggle rápido de HDR no modo foto.
  - RAW no Automático: permitir captura em RAW fora do modo Pro.
  - Retrato na 0.6x: liberar modo retrato na ultrawide.
  - Modo Macro Dedicado: zoom 2x na ultrawide com foco manual.
  - Modo Esporte: travar velocidade mínima do obturador em 1/500 ou mais rápida.

#### [Camera Assistant e Configurações Avançadas]
- **Lentes e Zoom:**
  - Definir lente/zoom padrão ao abrir o app (ex: abrir direto em 1.5x).
  - Opção para travar a lente atual (evitar troca automática ao dar zoom).
  - Atalhos de zoom personalizados.
- **Parâmetros por Lente:**
  - Ajustar nitidez, suavização e redução de ruído individualmente para 0.6x, 1x, 3x, 5x e Frontal (foto e vídeo).
- **Limites Globais:**
  - Velocidade mínima do obturador e ISO máximo aplicáveis em todos os modos (incluindo câmera frontal).
- **Foco:**
  - Chave "Tocar AF/AE no modo vídeo" (fora do Video Pro).
- **HDR Avançado:**
  - Opções Auto, Off, On (agressivo) e Max (bracketing de exposição -3 / 0 / +3, inclusive fusão em 200MP para paisagem).
- **Gerenciador de Modos (Aba Mais):**
  - Chaves liga/desliga para habilitar/desativar: Retrato, Video Retrato, Pro, Video Pro, Panorama, Food, Live Photo, Filtros/Suavização, Gravação Dupla, Noturno, Timelapse e Câmera Lenta (fundir Câmera Lenta ao Vídeo padrão, mantendo opção de reativar no Assistant).
- **Armazenamento:**
  - Selecionar pasta específica no Android para fotos e vídeos separadamente (+ suporte a armazenamento externo).

---

### P3 — BAIXA / PESQUISA, FUSÕES E SEM URGÊNCIA

- **Modo Margem de Segurança:**
  - Ao ativar, toda vez que estiver fotografando ou gravando com uma lente acima da 0.6x, usar a 0.6x como um backup (Ex: gravou usando a 1x ou 5x, terá outro vídeo sendo salvo em gravação dupla com a 0.6x para garantir que se algo fugir do enquadramento principal possa usar a 0.6x como backup).
  - Talvez até substituir o modo enquadramento automático por essa função ou fundir os 2 (gravar com o enquadramento automático mas ainda salvar o vídeo original, ou usar os 2 simultaneamente).
  - Lembrando que hoje o enquadramento automático é inútil porque usa apenas zoom digital — implementar de forma que use zoom digital + óptico, trocando de lente quando for possível ou necessário para continuar enquadrando.
- **Super Estável e Trava de Horizonte:**
  - Ver se é possível liberar modo super estável e trava de horizonte na câmera 3x, 5x e frontal. Ou até liberar o mesmo nível de zoom da câmera de vídeo padrão que vai até 100x.
- **Arquitetura de Resolução & Investigação de Binning:**
  - Pensamento: usar sensor de alta resolução apenas para recortes ópticos e deixar todas as imagens finais serem entregues em 12mpx (ganho de alcance dinâmico e velocidade de processamento). Outra vantagem: os RAW já são entregues com Binning.
  - Investigar se é possível binning de 12mpx para 3mpx combinando 4 pixels em 1 para ganhar luz e alcance dinâmico. Hoje é possível no sensor de 200mpx binning 4/1 virando 50mpx e 16/1 virando 12.5mpx.
  - Investigar se seria possível binning de 64/1 resultando em 3.1mpx para uso específico.
- **Fusões e Recursos Portados:**
  - **Blackmagic Camera:**
    - Taxa de bits configurável (Max, Alta, Média, Baixa) + chave de acesso ao bitrate da câmera vinda do Blackmagic, fundida à config de alta taxa de bits já existente no câmera clone.
    - Resoluções e proporções (8K, 6K, Open Gate) integradas ao seletor da UI.
    - Seleção de perfil de cor (SDR, HDR, LOG).
    - Bloqueio de balanço de branco ao gravar.
    - Gerenciamento de LUTs (habilitar/desabilitar, importar personalizadas e opção de gravar LUT direto no clipe).
  - **Open Camera / ProShot:**
    - Motor de processamento RAW verdadeiro (Bayer demosaic sem processamento) em vez de RAW linear.
    - Bracketing de exposição nativo.
  - **Expert RAW:**
    - Fundir ao modo Pro nativo (permitindo alternar processamento entre RAW padrão e Expert RAW).
  - **Rare Vision:**
    - Adicionar modo VHS nativo na aba de modos do clone.
  - **Fusão de Apps:**
    - Integrar Camera Assistant diretamente dentro do app de câmera.
- **Consistência de Cor entre Foto e Vídeo (Sem Prioridade/Urgência):**
  - A cor entre modo foto e vídeo está inconsistente principalmente em tom de pele, estando mais natural no modo vídeo que no modo foto. Olhar fotos de comparação no relatório salvo na pasta `APKS` — salvo com nome `equalização de preview`.

---

### REFERÊNCIA TÉCNICA (Briefing — Galaxy S25U - Android 17 / API 37)

- **Restrições (sem root / sem chave Samsung):**
  - `SYSTEM_CAMERA`, injeção no HAL/cameraserver, Binder interno (`SCameraService`) e SDK v1 (descontinuado) estão bloqueados.
- **Arquitetura Híbrida (4 camadas com fallback):**
  - **Camada 1 (Camera2 API):** Mapear sensores físicos (0.6x/1x/3x/5x), logar tamanhos máximos (verificar se 50/200MP estão expostos), checar `HIGH_SPEED_VIDEO` (120/240fps) e capabilities (`RAW`, `ULTRA_HIGH_RESOLUTION_SENSOR`). Resolver câmera lenta via `MediaCodec`/`FFmpeg` e timelapse via loop de `CaptureRequest` + `MediaMuxer`.
  - **Camada 2 (Camera Extensions API - Android 17):** Inspecionar `CameraExtensionCharacteristics` (`BOKEH`, `HDR`, `NIGHT`, `FACE_RETOUCH`) e extensões vendor-defined para verificar acesso a 200MP e Super Night.
  - *[Nota: restante da Camada 2 e Camadas 3 e 4 foram cortados no envio original.]*