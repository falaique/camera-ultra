# Estudo: Noturno em 0,6x, 3x e 5x (26/12)

Só leitura (fontes, smali, logs já salvos). Nada testado no aparelho. **[V]** visto, **[S]** suposição, **[NA]** não achado.
Sensores: 58 = 0,6x, 56 = 1x, 52 = 3x, 54 = 5x.

## Resumo

- A Samsung faz o Noturno na **câmera oculta 20**, com rajada RAW12 fundida dentro do próprio app. O nosso usa a **câmera 0**.
- Só há log do original na **1x** [V]. O que ele faz em 0,6x, 3x e 5x é **[NA]**: capturar esse log é o passo mais barato.
- A queda tem duas explicações principais (tamanho do RAW e falta do pipeline na câmera 0), nenhuma comprovada.
- O tempo do botão vem do HAL e dá para corrigir com um gancho pequeno.

## 1. Original x clone

### Original, 1x (`estudo/camera_samsung_original/logcat_noturno_ATIVADO.txt`) [V]

| Item | Valor |
|---|---|
| Classe | `RearPhotoMaker.takePostProcessingPicture` |
| Câmera | lógica oculta **20**, `capturePhysicalId` 56 |
| Modo | `SUPER_NIGHT_HANDHELD` (0x50), `dynamicShotHint` 0x50000B, `dynamicShotExtraInfo` 0x800000 |
| Chaves | `samsung.android.control.dynamicShotHint`, `...dynamicShotExtraInfo`, `...dynamicShotDeviceInfo`, `...capturePhysicalId` |
| Sequência | 1 lista com **11 pedidos**: o 1º com JPEG + RAW + miniatura, os outros só RAW; cerca de 66,8 ms entre quadros nessa cena |
| Streams | `RAW_CAPTURE` 4000x3000 **RAW12** (18 MB), `CAPTURE` 4000x3000, `THUMBNAIL` 512x384, prévia |
| Quem funde | o app: quadros em arquivo temporário, `SuperNightNodeBase` (`V2/MpiSuperNightNode`, nativo), depois codificador e SEF |
| Saída | JPEG_R 4000x3000 |

Número da sessão (operation mode) e lista completa de streams configurados: **[NA]** nesse log.

### O que o clone faz diferente [V]

- Abre a câmera 0 (pacote `br.camera.ultra`; a 20 responde "Unknown camera ID" a pacote comum).
- `Fx.noturnoNaMao`: tripé 0x51 e recortes (0x140/0x141) viram 0x50 (máximo 0x54).
- Fora do sensor 56/5 (`Fx.noiteForaDo1x`): foto simples (`q8/o` chama `Fx.rawSimple`; `SuperNightPhotoMaker.takePicture` chama `Fx.nightSingle` e cai em `takeSingleProcessingPicture`). Chave `debug.clone.noitesimples`.
- `CamCapability.v()`: nessa foto o obturador é avisado no início.
- Saneamento de metadados, nitidez no Y, lanterna própria.
- `SuperNightPhotoMaker.prepareRawPicStreamConfig` pede o RAW pela lista da câmera lógica; `PhotoMakerBase` tem os ganchos `Fx.rawPhysList` e `Caps.rawFit`/`rawSize`/`rawFormat`. Tamanho e formato que o Noturno do clone configura de fato: **[NA]**.

A frontal (câmera 1) empilha 11 quadros normalmente; 1x, 1,5x e 2x também.

## 2. Hipóteses da queda (`SIGSEGV` em `ChiMemCpyNode::CopyImage`), em ordem

### Passo 0 (antes de tudo, sem código)
- Noturno do **app oficial** em 0,6x, 3x e 5x com logcat: câmera, id físico, nº de pedidos, tamanho e formato do RAW.
- No clone, 1x e 3x: `dumpsys media.camera` com o modo aberto (streams) e logcat filtrando `samsungCamera(`, `takeMultiPicture`, `RAW_CAPTURE`.
- Isso confirma ou derruba H1 e H2.

### H1. Tamanho do RAW não bate com o sensor [S, a mais provável]
- A favor: `RAW_CAPTURE` 4000x3000 na queda (CHANGELOG, seção anterior à fix44); o nó que cai é uma **cópia de imagem**; o que funciona é o sensor cujo RAW é 4000x3000 (56).
- Tamanhos: 0,6x e 5x anunciam 4080x3060 (`probemax` para o id 7; lente 2 no `keytest`); a 3x anuncia 4000x3000, mas há DNG dela em 3648x2736.
- Contra: a 3x anunciar 4000x3000; o original pedir 4000x3000 na 1x (nas outras, [NA]).
- Teste: chave nova `debug.clone.noiterawfis=1` junto com `noitesimples=0`: no Noturno, trocar o stream RAW pelo tamanho nativo do sensor, preso à lente física, reaproveitando o mecanismo de `Fx.rawPhysList`. A sessão é montada ao entrar no modo, então escolher a lente e **reentrar**. Primeiro 0,6x (4080x3060). Volta: `setprop` 0.

### H2. A câmera 0 não tem o pipeline multiquadro dos sensores secundários (filtro por pacote) [S]
- A favor: o original usa a 20 [V]; um app de teste com pacote `com.samsung.probe200cl`, sem root, abriu 20, 21, 23, 52, 54, 56, 58; com pacote comum, não [V] (`keytest_spoof_pacote.txt`); na câmera 0, os modos 0x51 e 0x140 já falhavam (fix46). O original registra `samsungCamera(1)`; o valor do clone é [NA].
- Contra: a 1x empilha bem na câmera 0. Na única captura de 200 MP já tentada na 20 com o pacote de teste, veio erro (sem derrubar o serviço).
- Teste (não cabe em `debug.clone.*`): no app descartável `keytest`, abrir a 20, sessão prévia + RAW12 4000x3000, física 52, 3 a 5 quadros com as chaves da tabela. Mesmo que funcione, usar no clone exige **renomear o pacote** (reinstalação, perda de ajustes, risco de colisão e de mudança numa atualização): decisão de produto.

### H3. Formato do RAW diferente de RAW12 [S, fraca]
- Cópia com passo de linha errado. Teste: o `dumpsys` do passo 0; se não for RAW12, chave `debug.clone.noiterawfmt=12`.

### H4. Parâmetros de sessão ou modo de operação [S, fraca]
- `Fx.trim` só corta saídas em vídeo de 120 fps ou mais; `Caps.session` não foi lida por inteiro. Teste: comparar os parâmetros de sessão do log oficial com os do clone (`debug.clone.reqlog=2` registra o pedido da foto).

### H5. `capturePhysicalId` errado [S, muito fraca]
- É o mesmo código do original. Conferir no `takeMultiPicture` do passo 0 (deve ser 52 na 3x).

Cada teste com queda derruba o serviço de câmera: um por vez, voltando a chave e rodando a fumaça.

## 3. Plano B: Noturno próprio

Base pronta: `br.clone.Bkt` (sessão própria, lente física 2/5/6/7 pela câmera 0, `ImageReader`, `captureBurst` manual, foco e balanço de branco travados, pareamento por timestamp, espera = 2x a soma + 15 s, `DngCreator`), `BktCalc` (exposição e EXIF), `Fx.noiteNitidez`, lanterna do Noturno.
Atenção: `br.clone.Motion` é a **foto em movimento**, não serve para rejeitar movimento. `Dng` só existe em smali.

### Passos (cada um testável sozinho, atrás de `debug.clone.noiteb`)

| # | Passo | Aceite |
|---|---|---|
| B1 | Tela própria (cópia enxuta do `Bkt`): 8 quadros **YUV** 4000x3000 na lente escolhida, mesma exposição e ISO, salvar quadro 1 e a média simples | 3x, tripé: ruído em área lisa cai perto de raiz de N; brilho igual ao do quadro 1 |
| B2 | Exposição: partir do último resultado da prévia (AE ligado); registrar tempo e ISO **do resultado** de cada quadro | brilho não fica abaixo da foto automática |
| B3 | Alinhamento global: pirâmide do Y, busca grossa e fina (só translação, passos pares) | na mão, bordas continuam nítidas |
| B4 | Rejeição de movimento: diferença por bloco contra o quadro 1, com limiar pelo ruído; bloco diferente pesa 0 | pessoa passando não vira fantasma |
| B5 | Tom: curva suave nas sombras depois da média; nitidez já existente; JPEG/HEIC com orientação e EXIF | comparação lado a lado com o oficial |
| B6 | Ligar ao disparo do Noturno em 0,6x, 3x e 5x, com progresso "n/N" | fumaça nas 5 câmeras |
| B7 | RAW: mesma rajada em `RAW_SENSOR` no tamanho nativo, média por plano CFA, um DNG (preto e `BaselineExposure` certos) | abre no Lightroom |

Alinhamento e pesos: ideias gerais descritas em `ESTUDO_RAWFUSE` e `ESTUDO_PROSHOT_MEREFRAME_MOTIONCAM`; escrever do zero.

### Exposição e o escurecimento
- O automático já dá, por quadro: 0,6x cerca de 0,9 s; 3x e 5x cerca de 0,25 s. **Começar por aí** e ganhar luz somando quadros.
- Por que o quadro forçado sai escuro [S]: `Fx.noiteLongo` calcula o ISO por uma fórmula fixa que ignora a cena, e desliga AE (pode tirar também o ganho e o tom que o automático aplica depois). Ou o sensor corta o tempo e o EXIF guarda o pedido (limite padrão anunciado: 3x 350 ms, 5x 274 ms, segundo o estudo dos apps).
- Contraprova existente: no Foto 1x, 0,3 e 2 s manuais saíram com o mesmo brilho do automático (fix47) [V].
- Regra: alongar um quadro só se o resultado confirmar o tempo **e** o brilho subir; manter tempo x ISO da prévia.

### Memória e tempo (estimativas [S])

| Caso | Memória | Captura | Fusão em Java |
|---|---|---|---|
| YUV, 8 quadros | 18 MB por quadro; acumulador ~40 MB; fundindo à medida que chegam, ~100 a 150 MB | 3x/5x: 2 s; 0,6x: 7 s | 2 a 6 s |
| YUV, 24 quadros | igual (não guardar todos) | 3x/5x: 6 s; 0,6x: 22 s | 6 a 18 s |
| RAW, 8 quadros | 24 MB por quadro; ~150 a 200 MB | como o YUV | 3 a 8 s |

Se o Java ficar lento: GPU ou NDK, só depois de B4. Limitar o `ImageReader` a 4 a 6 imagens e fechar cada uma ao acumular. Nada de streams paralelos de várias lentes.

Limite do YUV: cada quadro já vem com a redução de ruído do HAL, então o ganho fica abaixo de raiz de N; testar também `NOISE_REDUCTION_MODE` mínimo.

## 4. Curto prazo: tempo verdadeiro no botão

- Origem [V]: resultado da prévia `samsung.android.control.dynamicShotCaptureDuration` (ms), entregue por `DynamicShotCaptureDurationCallback`, lido em `p8/e0.y()`. `xe/f` (perto de `t0`) arredonda para cima em segundos e só mostra a partir de 1000 ms; `sd/i.W0` usa o mesmo valor ao iniciar a captura. O HAL calcula o plano multiquadro dele, sem saber que o clone tira um só.
- Correção: gancho `Fx.duracaoNoite(int)` no retorno de `p8/e0.y()`: se `noiteForaDo1x()`, devolver o real (começar com 2000 ms; melhor, o tempo medido do último disparo por lente, do toque ao salvar). Chave `debug.clone.noitetempo` (0 volta).
- Teste: 0,6x, 3x e 5x anunciam cerca de 2 s; 1x, 1,5x, 2x e frontal não mudam. Conferir se o número do botão antes do toque acompanha (se não, há outro leitor do valor) e a animação em `q8/m0` (`estimatedCaptureDuration`).
- Na 1x o anunciado (26 s) fica abaixo do real (32 s) pelo processamento; dá para somar a diferença medida, à parte.

## Ordem sugerida

1. Tempo verdadeiro (pequeno, sem risco de queda).
2. Passo 0 (logs do oficial e do clone).
3. H1 com chave.
4. Se H1 falhar: B1 e B2 (decidem se o Noturno próprio vale). H2 só se a troca de pacote for aceitável.
