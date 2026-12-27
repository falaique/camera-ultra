# Estudo estático: Câmera Samsung 9.0.04.13 e 10.0.02.7 (26/12/2026)

Versões 7.5.86, 8.0.18.16 e 8.5.06.45 também consultadas para os itens prioritários. Nada foi executado; nenhum código ou arte foi copiado.

Legenda: **[V]** visto no APK; **[S]** suposição. "Base" = câmera atual descompilada (clone). "Não existe na base" = sem textos, tela ou classe de interface lá; não foi testado no aparelho. Custo: P, M, G.

## 1. Prioridades do dono

| Item | Versões | Na base atual | Voltar |
|---|---|---|---|
| Esporte | 7.5 a 10 [V] | Sem modo na tela; sobra o `SportsPhotoMaker` [V] | P/M, viável |
| Tour virtual | Nome não achado. O parecido é "Foto virtual": 7.5 e 8.0 [V] | Não existe [V] | G |
| Super slow-mo | Modo em 8.0 a 10 [V] | Classe e textos existem [V]; no S25U não confirmado | M (240 fps + interpolação) |
| Desfoques no Retrato | 10 [V] | Parte existe, parte saiu [V] | M |
| Vídeo retrato com Glitch | 10 [V] | Texto e chave existem [V]; não funciona no clone (lista do projeto) | M (shader) |
| Foco seletivo | 7.5 a 10 [V] | Não existe [V] | M, viável |

### 1.1 Foco seletivo (confirmado pelo dono como o retrato de uma lente)
- **O que fazia [V]:** depois da foto, escolher foco no objeto perto, no fundo ou em ambos. Exige tocar em objeto a **menos de 50 cm**.
- **Fotos [V]:** **2** (`MAX_IMAGE_COUNT = 2`), com barra de 2 passos.
- **Posições de foco (10) [V]:** a biblioteca devolve uma posição de lente a partir do último resultado do preview; a 1ª foto usa `samsung.android.lens.focusLensPosStall = essa posição`; o app espera a lente se mover (até 700 ms) e tira a 2ª com valor `0`. O significado físico do `0` (retorno ao foco do fundo) é [S]. Se a posição calculada for <= 0, sai foto normal com erro.
- **Fusão (10) [V]:** `libsrib_outfocus.camera.samsung.so` (do sistema, não vem no APK), chamada por `libnode-jni.so`. Aceita mapa de profundidade, mas é opcional. Originais e dados vão no contêiner SEF do JPEG para a Galeria refocar.
- **Na 7.5 [V]:** a captura era da API privada `SemCamera`; o app só mostrava o progresso.
- **Erros [V]:** sem foco, objeto longe demais, objeto não detectado.
- **Refazer com Camera2 (M):**
  1. Só oferecer com objeto perto (ler `LENS_FOCUS_DISTANCE` após o AF; limite de 0,5 m, ou seja, >= 2 dioptrias).
  2. Travar AE e AWB; foto 1 com AF no toque, foto 2 com foco manual no fundo (distância menor em dioptrias). Esperar `LENS_STATE` parar. Opcional: 3ª foto intermediária.
  3. Alinhar (o foco muda o enquadramento: corrigir escala e tremor), medir nitidez local (Laplaciano) e gerar "perto", "fundo" e "tudo nítido".
  4. Salvar as três e os originais (sem depender do SEF).
- **Limites [S]:** mover o motivo ou o celular gera halos; a biblioteca Samsung provavelmente não é carregável por app comum. A chave `focusLensPosStall` aparece no HAL do S25U [V no dump do projeto], mas o foco manual Camera2 dispensa essa chave.

### 1.2 Modo Esporte
- 7.5 a 10: "fotos nítidas de pessoas ou objetos em movimento" [V].
- 10 [V]: maker próprio com dicas de "dynamic shot" por foto, AF de rastreamento, zoom só na traseira; identificador `SPORTS_SCENE` (20). 7.5/8.x: modo do HAL (feature `..._SPORTS_SCENE`).
- Base [V]: a fábrica ainda cria `SportsPhotoMaker`, mas não há modo na interface. Se o HAL do S25U atende o identificador 20 é desconhecido.
- Voltar (P/M): Camera2 próprio com obturador 1/500 s ou mais rápido, ISO automático, AF contínuo e rajada. Já está no §10 da lista do projeto. Testar antes o maker existente é barato [S].

### 1.3 Foto virtual (o "Tour virtual")
- "Tour virtual": **não achado** nos cinco APKs. "Foto virtual" (Virtual shot), 7.5 e 8.0: série de fotos girando em volta de um objeto [V].
- Como funcionava (7.5) [V]: captura pelo framework (`setInteractiveEventListener`); o app mostrava direção (cima, baixo, esquerda, direita), avisos de direção errada ou fora de alcance, mínimo de 5 quadros, limite de tempo de 7 s.
- Voltar (G): sem código de captura/montagem no app. Versão simples (M/G): guiar pelo giroscópio, guardar quadros a cada N graus e exibir num visor que gira com o dedo [S].

### 1.4 Super câmera lenta
- 9 e 10 [V]: tomada única ou várias, início manual ou por **detecção de movimento** num quadrado; trechos de 0,2/0,4/0,8 s (há texto de 960 fps); variante por interpolação (`FRC_SUPER_SLOW_MOTION`) quando o HAL não faz nativo.
- Base [V]: `SuperSlowMotionVideoMaker`, textos e chaves `samsung.android.control.superSlowMotion{Mode,Trigger,AutoDetectRegions}` continuam. Se o modo aparece no S25U: não verificado. A lista do projeto registra que 960 fps não existe no hardware.
- Voltar (M): gravar 1080p240 ou 4K120, detecção de movimento própria (diferença entre quadros na área) para marcar o trecho e interpolar depois.

### 1.5 Tipos de desfoque no Retrato
Códigos do app 10 [V]: 0 lente, 1 girar, 2 zoom, 3 vintage, 4 luz lateral/palco, 5 mono, 6 ponto de cor, 8 glitch, 9 artístico (Picasso), 10 círculo grande. Chave: `samsung.android.control.bokehSpecialEffectInfo` (par efeito, nível).

| Efeito | Textos na base [V] |
|---|---|
| Desfocar, girar, zoom, círculo grande, ponto de cor, glitch | sim |
| Estúdio, fundo, monocromático alto e baixo | sim (são novos) |
| Vintage, luz lateral, artístico, mono simples | não |

Texto presente não prova que o efeito aparece na tela do S25U. Voltar os ausentes (M): máscara de pessoa (segmentação própria) + shader. Pela chave do HAL depende do que ele aceita de um app sem assinatura [S].

### 1.6 Vídeo retrato com Glitch
- 10 [V]: "Live focus video" com lente, ponto de cor, círculo grande, **glitch** e artístico, frontal e traseira, com nível ajustável; o efeito é o código 8 aplicado pelo HAL.
- Base: texto "Distorção" e chave existem [V]. A lista do projeto registra que as chaves nativas não funcionam neste app.
- Voltar (M): shader no preview e no vídeo (separação de canais RGB, fatias deslocadas, ruído) só no fundo, com máscara de pessoa.

## 2. Detecção de cena (otimizador)
- **Como era (9/10) [V]:** `SribSceneDetectionNode` roda um classificador nativo (`libSceneDetectorJNI`, pacote `vizinsight...vzimageclassifier`) sobre o preview, recebendo rostos (olhos e boca), distância de foco, brilho, recorte e orientação; há um segundo classificador "Lite" de reserva. O app mostrava **o ícone e o nome da cena** (animal, comida, neve, pôr do sol, cachoeira etc.) e filtrava ícones por horário (ex.: algumas cenas de céu são ocultas de madrugada ou no meio do dia).
- **Base [V]:** o nó continua, agora com um gerenciador de estados que condiciona a análise (inclui checagem de AF); restam só textos genéricos "Otimizador de cena: ligado/desligado". Os nomes por cena saíram.
- **Ideias de conserto (P/M):** mostrar o resultado bruto de `sceneDetectionInfo` num overlay de depuração; nome da cena visível; botão para recusar/fixar a cena; histerese (só trocar após N resultados iguais). Antes, medir no aparelho onde falha; este estudo não testou o comportamento atual.

## 3. Outros recursos

| Recurso | Versão | O que fazia / como [V] | Na base | Voltar |
|---|---|---|---|---|
| Detecção de piscada | 9, 10 | `IntelligentGuideNode` + `libBlinkDetection` após a foto | não existe | M: detector de rosto próprio (olhos) |
| Rosto borrado / tremida | 9, 10 | mesmo nó; `libFaceBlurDetection` (sistema) | não existe | P/M: Laplaciano + giroscópio |
| Contraluz | 9, 10 | análise de luminância; sugeria HDR | não existe | P: histograma |
| Lente suja | 9, 10 | resultado HAL `lensDirtyDetect` | **existe** (callback e dica) | P: só tornar o aviso mais visível |
| Sugestão de enquadramento | 9, 10 | SDK Polarr (`PolarrCompositionGuideNode`) | **existe** | nada a trazer |
| Nomes das cenas | 9, 10 | ver §2 | só genérico | P |
| Foto e mais / Som e foto / GIF animado | 7.5, 8.0 | melhor foto, apagador, drama; áudio junto da foto | sem textos | M cada; só Camera2 e processamento próprio |
| Selfie ampla | 7.5 a 10 | panorama frontal | sem textos | M |
| Tom da selfie, starburst ao vivo | 10 | ajuste quente/frio; brilho em estrela em cena escura | sem textos | P (shader) |
| Tocar na tela para selfie | 10 | opção de disparo | sem a opção | P |
| Antineblina, Aqua | 7.5 (modos); textos na 9 | correção de névoa; subaquático | sem textos | P/M (shader); Aqua depende de capa |
| Sensor de batimento como obturador | 9, 10 | sensor HRM | sem textos | inviável: sem o sensor [S] |
| AR Doodle / AR Emoji | 9, 10 | ARCore e bibliotecas próprias | fora do app [S: AR Zone] | G, não vale |

Já presentes na base (não são remoções) [V]: hiperlapso com opção noturna, palma da mão, comando de voz, botão flutuante, enquadramento automático, fotos com movimento, Vista do Diretor.

Itens "sem textos" foram comparados por nome e por texto em inglês; um recurso renomeado pode escapar.

## 4. Dependências
- **Viável só no app:** Foco seletivo, Esporte, avisos de piscada/borrão/contraluz, efeitos por shader, câmera lenta por interpolação, Som e foto, GIF, nomes de cena.
- **Depende do HAL aceitar chave de um app sem assinatura:** super slow nativo, `bokehSpecialEffectInfo`, modo de cena Esporte.
- **Depende de biblioteca do sistema ou serviço Samsung:** fusão original do Foco seletivo, rosto borrado original, Foto virtual original (API privada antiga).

## 5. Ordem sugerida
1. Foco seletivo. 2. Esporte. 3. Cenas com nome e estabilidade. 4. Piscada/borrão/contraluz. 5. Glitch e desfoques extras por shader. 6. Super lenta por movimento. 7. Som e foto/GIF. 8. Foto virtual (por último).
