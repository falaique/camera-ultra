# Estudo: ProShot 10.0.1, Mereframe 0.8.8 e MotionCam Pro Trial 5.0.8

25/12/2026. Só leitura de código; **nada foi testado no celular**.

## Resumo: o que vale aproveitar, em ordem

1. **Preto e branco no DNG e no JPG.** O MotionCam grava perfil de cor no DNG com os mesmos campos que já planejamos. Caminho confirmado (pergunta 1).
2. **Exposição de ~4 s.** Nenhum dos três acelera a medição. Medir quadro a quadro primeiro; depois testar uma chave da Qualcomm que o aparelho define, com chance baixa (pergunta 7).
3. **Fusão RAW própria.** Há uma receita completa: plano de captura do Mereframe, alinhamento e peso do MotionCam, e o nosso `Bkt.java` como base (pergunta 3).
4. **Noturno Máx.** Trocar um quadro longo por vários de ~4 s, com espera máxima = soma dos tempos + 15 s (pergunta 3).
5. **LOG onde a Samsung não dá.** Curva Samsung Log por `TONEMAP_CURVE`, 32 pontos, −2 EV. Os LUTs que já temos ficam aproveitáveis (pergunta 2).
6. **Travar exposição, foco e branco ao gravar,** guardando o estado anterior, como o MotionCam (pergunta 8).
7. **Pintura com luz e Água** com quadros da prévia na GPU, sem RAW (pergunta 6).
8. **Ultra HDR com visual:** mexer só na base e manter o mapa de ganho original (pergunta 1).
9. **Descartados pelo que o aparelho anuncia:** prioridade de tempo ou ISO do Android 16 e balanço de branco por temperatura do Android 16. O RAW acima de 12 MP também não ganhou caminho novo.

**Sinais usados.** "Visto no código" traz arquivo:linha. "Suposição" é interpretação minha. "Precisa testar" depende do aparelho. Caminhos do ProShot são de `S\ps10\java\sources`; do Mereframe, de `S\mrf\java\sources\defpackage`; do MotionCam, de `estudo\motioncam`. `media_camera.txt` é o dump do S25 Ultra em `estudo\camera_samsung_original`.

## Tabela de ideias

| Ideia | De onde vem | Item da nossa lista | Esforço | Risco | Como testar |
|---|---|---|---|---|---|
| Perfil preto e branco no DNG (`ProfileName`, curva, `LookTable`) | MotionCam | §0.3, §4 Picture Styles | médio | baixo: não altera os dados do sensor | abrir no Lightroom: o perfil aparece, e trocar por outro devolve a cor |
| Preto e branco no JPG pelo YUV | ProShot (ideia) | §0.3 | pequeno | baixo | comparar com o DNG aberto no Lightroom |
| LUT 3D na foto, em faixas, com o mapa de ganho mantido | ProShot | §0.3, §4 | grande | médio: memória e tempo por foto | foto de 12 MP e de 50 MP; conferir o HDR na Galeria |
| Registro da exposição quadro a quadro ao abrir | nosso | §1, exposição de 4 s | pequeno | nenhum | abrir para o chão e subir para a cena |
| `instant_aec_mode` nos primeiros quadros | chaves do aparelho | §1, exposição de 4 s | pequeno | baixo; pode ser ignorada | tempo até assentar, com e sem a chave |
| Curva Samsung Log por `TONEMAP_CURVE` | ProShot + MotionCam | §0.3, §7, LOG com enquadramento automático | médio | médio: a Samsung pode trocar a curva | gravar uma escala de cinza; ver se o cinza cai em 0,528 |
| Rajada de quadros iguais no `Bkt.java` | Mereframe | §0.11 | pequeno | baixo | 8 DNGs iguais no tripé, em cada lente |
| Fusão RAW com deslocamento global | Mereframe + MotionCam | §0.11, §5 Noturno com RAW | médio | médio: memória | ruído numa parede lisa deve cair perto de √N |
| Fluxo por blocos e peso por diferença | MotionCam | §0.11 | grande | médio | cena com gente andando, sem fantasma |
| Noturno próprio de vários quadros | Mereframe | §5 Noturno Máx, 30 s, astro | médio | médio | UW, 3x e 5x por 30 s, sem parar antes |
| HDR com RAW de tempos diferentes | MotionCam | §4 HDR com RAW | grande | médio | janela clara com sala escura |
| `NoiseProfile`, `OpcodeList2` e preto dinâmico no DNG | Mereframe | §4 metadados do DNG | pequeno | baixo | ver os campos no arquivo e a redução de ruído do Lightroom |
| Travas de exposição, foco e branco ao gravar | MotionCam | §0.5, §7 | pequeno | baixo | gravar passando de luz fria para quente |
| ISO automático com tempo fixo | Mereframe, MotionCam | §7 vídeo manual | médio | alto: o modo padrão não existe aqui | testar as chaves `iso_exp_priority`; se falhar, controle próprio |
| Ganho, AGC, entrada e medidor de áudio | ProShot | §7 menu de áudio | médio | médio: o áudio é gravado pela Samsung | gravar com −12, 0 e +12 dB |
| Pintura com luz e Água | ProShot | §4 pintura com luz | grande | médio: resolução da prévia | lanterna no escuro por 15 s; água corrente por 4 s |
| Véu na troca de lente até tudo assentar | ProShot | §1 e §9 | médio | baixo | filmar a tela trocando de lente |
| Painel de atalhos reordenável | ProShot | §10 | médio | baixo | uso do Ique |

## 1. Perfis de cor e LUT

### ProShot 10

**Um shader só para tudo (visto no código).** O visual é um programa OpenGL ES 3 (`C2/W.java:1760`) compilado em variantes: visor, foto, gravação SDR e gravação HDR. Por isso o visor, a foto e o vídeo saem iguais.

- Ordem: imagem → efeitos de lente → suavização → reflexo → rastro → redução de ruído só na cor (filmes P&B) → grão → LUT → halo → ajuste fino → vinheta → piso de preto → mistura com o original → redução que preserva o matiz quando um canal passa de 1.
- LUT de 65³ em textura 3D, sRGB na entrada e na saída, interpolação trilinear. Um `.cube` importado (3D, de 2 a 65 pontos) é reamostrado para 65³.
- Ajuste fino: ganhos de calor e matiz, sombras, meios-tons e luzes, contraste em torno de 0,46, vibração com máscara de pele, saturação.
- Grão com intensidade dada por cinco pontos de luminância (`C2/AbstractC0245p.java`).

**Foto (visto no código).**

- O JPEG da câmera é decodificado, passa pelo shader em resolução cheia e é comprimido de novo (`B2/M.java:379-470`, `C()`). A GPU recebe a foto em faixas de até 512 linhas (`C2/W.java:7533-7618`, `X1`), o que evita um pico grande de memória. Se a foto passa do tamanho máximo de textura, ela é salva sem visual (`C2/W.java:4187-4250`, `g2`).
- **Ultra HDR em JPEG:** o mapa de ganho do original é recolocado sem alteração no bitmap tratado (`C2/W.java:7620-7622`). O corte e a redução também recortam o mapa (`B2/M.java:1328-1422`). O visual só mexe na base SDR.
- **HEIC:** decodifica em sRGB, aplica e codifica de novo com um gravador HEIF. Se a foto é de 10 bits ou tem mapa de ganho, o app desiste do visual e salva o original (`B2/M.java:1306-1325`).
- EXIF copiado do original; miniatura refeita com o visual (`B2/M.java:466`).

**Vídeo (visto no código).** O visual é gravado no arquivo, e há uma escolha de LUT só no visor ou no visor e na gravação (textos `mk2_drive_lut_view` e `mk2_drive_lut_rec`). O quadro sai do shader para a superfície do `MediaCodec` (`C2/W.java:5971`). Em 10 bits:

- lê o YUV cru com `GL_EXT_YUV_target` (`C2/W.java:5235-5270`), decodifica HLG, converte BT.2020 para 709 linear e trabalha em sRGB estendido;
- como a LUT só cobre SDR, um ponto mais claro que o branco SDR é reduzido até o branco, tratado e ampliado de volta pelo mesmo fator;
- no fim volta para BT.2020 HLG ou PQ.

**DNG (visto no código).** Não há perfil, curva nem LUT no DNG. `DngCreator` grava o arquivo (`B2/M.java:226-275`) e o app corrige um campo: com balanço manual (`CONTROL_AWB_MODE` = 0), recalcula `AsShotNeutral` a partir dos ganhos do resultado (`B2/M.java:1639-1650`, `B2/AbstractC0211q.java`).

### Mereframe 0.8.8

As linhas de texto citadas como "txt" são de `S\mrf\txt.txt`. Os nomes de arquivo do código são de `S\mrf\java\sources\defpackage`.

- **O visual entra na revelação, não por cima do JPEG.** O app guarda os quadros RAW e revela de novo ao trocar de filme: "the photo is re-developed, not filtered" (txt 793). Por isso o visual parte de dados lineares, antes da curva de tom.
- **Ultra HDR (visto no código, `bn0.java:25-80`).** Ele não herda o mapa de ganho da câmera: cria um próprio na revelação. O mapa tem um só valor para os três canais (`setRatioMin` 1, `setRatioMax` igual ao ganho máximo da cena, `setGamma` 1, `setMinDisplayRatioForHdrTransition` 1) e é preso ao bitmap com `setGainmap`. Precisa de Android 14 ou mais novo.
- **HEIC** sai sempre em sRGB; Display P3 é opcional no JPEG.
- **DNG (visto no código, `uu0.java:1203-1392`).** Também **sem** curva, tabela de cor ou nome de perfil. O visual fica só no JPEG.

### MotionCam Pro 5.0.8

Fontes: Java em `estudo\motioncam\java\sources` e a biblioteca `estudo\motioncam\lib\libnative-camera-host.so` (texto extraído em `libnative-camera-host.strings.txt`, abreviado como "str").

- **É o único dos três que grava perfil de cor no DNG (visto na biblioteca).** O código nativo usa os números de `ProfileName`, `ProfileEmbedPolicy`, `ProfileToneCurve`, `ProfileHueSatMap`, `ProfileLookTable` e os campos de codificação das duas tabelas (posições 0xe16a18 a 0xe16c70 do arquivo; estruturas `DngWriteOptions::DcpToneCurve` em str:2954 e `DcpLookData` em str:606).
- O perfil vem de um arquivo DCP que a pessoa importa por lente (textos `settings_calibration_import` e `settings_dcp_look`). O app usa o mesmo DCP no DNG e na própria revelação, então a foto pronta e o DNG aberto no Lightroom partem da mesma receita.
- **Ultra HDR:** faz duas revelações do mesmo RAW, uma SDR e uma HDR, e a biblioteca pública `libultrahdr` calcula o mapa de ganho (`RenderUltraHdrPhotoResolves`; str:21290, 23991).

### O que levar para o Camera Ultra

1. **Preto e branco no DNG.** O caminho que já está em `PASSAGEM_DE_BASTAO.md` (próximo passo 3) é o mesmo do MotionCam. Regras da especificação do DNG, de memória, a conferir no arquivo gerado:
   - `ProfileToneCurve` é uma lista de pares (entrada, saída) em float, de 0,0 a 1,1;
   - `ProfileLookTable` tem dimensões matiz × saturação × valor e três floats por ponto (desvio de matiz, fator de saturação, fator de valor). Fator de saturação 0 dá preto e branco;
   - `ProfileName` precisa existir, senão o Lightroom não lista o perfil.
2. **Mesmo visual no JPG.** `Fx.noiteNitidez` (`Fx.java:249`) já recebe o YUV antes do JPEG. Preto e branco é só pôr 128 nos planos de cor e aplicar a curva no Y, sem LUT nem GPU. Os estilos coloridos precisam de LUT 3D; a divisão em faixas do ProShot evita o pico de memória.
3. **HDR da foto:** aplicar o visual só na base e não tocar no mapa de ganho, como o ProShot. Em preto e branco, conferir se o mapa da Samsung é de um canal; se tiver três, ele pode devolver cor nas luzes.
4. **Uma definição só.** Guardar cada estilo como curva + tabela e gerar dela o DNG, o JPG e o `.cube` do vídeo.

## 2. LOG por `TONEMAP_CURVE`

### ProShot 10

**Curvas (visto no código, `B2/w1.java`).**

| Perfil | Sinal de entrada | Curva | EV | Preto | Cinza 18% | Máximo do sensor |
|---|---|---|---|---|---|---|
| LOG | x · 4 | fórmula pública da S-Log3: (420 + 261,5·log10((x+0,01)/0,19)) / 1023, reta abaixo de 0,01125 | −2 | 0,093 | 0,411 | 0,749 |
| FLAT | x · 2 | Reinhard estendido com branco em 2, depois Rec.709 × 0,875 + 0,0625 | −1 | 0,0625 | 0,397 | 0,9375 |

As três últimas colunas são contas minhas a partir da fórmula, com o cinza já contado depois da compensação de EV.

- **Pontos:** x = 2^(−12·(n−1−i)/(n−2)), com o primeiro em 0 e o último em 1. Isso concentra pontos nas sombras.
- **Quantidade:** o menor valor entre 64 e o máximo do aparelho, mas **no máximo 32 em aparelhos Samsung** (`w1.g`; teste de marca em `B2/m1.java:2094`). Com menos de 16 pontos, o recurso some. *Suposição:* curvas longas deram problema em algum Samsung. As nossas câmeras anunciam 512.
- **Pedido:** `TONEMAP_MODE` = 0 (`CONTRAST_CURVE`) com a mesma curva nos três canais (`p019e2/X0.java:5098-5124`, `5212-5221`).
- **EV:** somado ao índice de compensação e limitado à faixa da câmera (`p019e2/X0.java:8416`).
- **Onde vale:** vídeo e timelapse em vídeo. Câmera lenta fica de fora (`ab()`, `p019e2/X0.java:6029`).
- O grão de filme é desligado com a curva ativa (`C2/W.java:2642`).

**Com 10 bits (visto no código).** O app permite a curva numa sessão de 10 bits. Nesse caso grava o arquivo com transferência SDR em vez de HLG (`B2/K0.java` ~206; `B2/C0221v0.java:677`), mas mantém o padrão de cor BT.2020 e a faixa limitada (`B2/C0208o0.java:171-173`). **Precisa testar no aparelho** se o S25 Ultra respeita a curva dentro de uma sessão HLG10.

### Mereframe

- **Não usa `TONEMAP_CURVE` para fazer LOG.** O LOG só existe no "Instant RAW" e na exportação de clipes RAW (txt 197-199, 1618-1620). A curva é aplicada na GPU a partir do RAW linear, e o vídeo processado pela câmera não tem LOG.
- Apple Log é o padrão e há outros perfis. O texto do app resume: "same 10-bit picture; only the curve and the colour space differ" (txt 1024).
- O visor continua com a imagem normal enquanto grava em LOG.
- Codec HEVC ou AV1 de 10 bits, alimentado por buffers P010 (`gl.java:355-400`).
- O HDR do vídeo comum é HEVC Main10, BT.2020, HLG, faixa limitada (`i21.java:43-49`), no máximo a 30 fps (txt 1535).

### MotionCam

- **Também não usa `TONEMAP_CURVE` para o LOG.** Aplica a curva na GPU sobre o RAW linear. Oferece S-Log3, Samsung Log, Apple Log, V-Log, Canon Log 3, F-Log, LogC3, ACEScct, DaVinci e Cineon, cada um com o seu espaço de cor.
- **Constantes da Samsung Log** (lidas da função `linearToSamsungLog`, str:86187), com x linear e cinza em 0,18:
  - x ≥ 0,01: `y = 0,2589849 · log10(x + 0,0003645) + 0,7205049`
  - −0,05 ≤ x < 0,01: `y = −0,20942 · log10(0,016904 − x) − 0,24597`

**Comparação (contas minhas, com as fórmulas acima e as da S-Log3 e da Apple Log).**

| x linear | S-Log3 (a do ProShot) | Samsung Log | Apple Log |
|---|---|---|---|
| 0 | 0,093 | 0,125 | 0,150 |
| 0,18 (cinza) | 0,411 | 0,528 | 0,488 |
| 0,9 (branco comum) | 0,584 | 0,709 | 0,682 |
| 4 | 0,749 | 0,876 | 0,865 |
| 12 | 0,871 | 1,000 | 1,000 |

As três são parecidas na forma, mas o cinza cai em lugares diferentes. Um LUT feito para uma não serve para outra.

### LOG próprio onde a Samsung não dá

**Receita.** `TONEMAP_MODE` = 0, curva Samsung Log em vez da S-Log3, sinal × 4 e −2 EV. O cinza fica em 0,528 e o topo do sensor em 0,876, e os LUTs `SamsungLog_to_…` que o app já tem ficam aproveitáveis. São 32 pontos em x = 2^(−12·(31−i)/30), o primeiro em 0, com y = SamsungLog(4x).

**Limites.**

- A curva vem depois da redução de ruído e da cor da câmera. Ela distribui melhor as luzes, mas não recupera o que o sensor estourou; o ganho real vem dos −2 EV.
- O espaço de cor continua o da câmera (Rec.709), não o da Samsung Log. Os LUTs da Samsung podem errar a saturação. A matriz de cor pode corrigir isso, mas exige balanço de branco manual.
- Em 8 bits, LOG mostra faixas no céu.
- O S25 Ultra anuncia os modos de curva 0, 1 e 2 e 512 pontos (`estudo\camera_samsung_original\media_camera.txt:1157-1160`). **Precisa testar** se a curva vale gravando.

| Onde | Chance | Por quê |
|---|---|---|
| 120 fps em sessão comum | média | pedido Camera2 normal; em sessão de alta velocidade o ProShot nem oferece |
| Frontal | média | mesma chave anunciada |
| Enquadramento automático | baixa a média | passa pelo processamento da Samsung, que pode impor a própria curva |
| Simultânea | não precisa | já grava LOG |

## 3. Fusão RAW, Noturno e Astro

### Mereframe

**Limite deste estudo.** Os textos do Java estão cifrados e a `.so` também parece guardar os shaders cifrados (há uma constante de ChaCha nela). Não tentei decifrar nada. Dá para ver **como ele planeja e captura** a rajada, mas **não** o algoritmo de alinhamento e peso. A `.so` importa Vulkan (compute) e GLES 3; não há sinal de Halide, OpenCV ou outra biblioteca de fusão conhecida.

**Pedido de cada quadro (visto no código).**

- RAW: ruído, nitidez e correção de pixel quente desligados; sombreamento rápido; mapa de sombreamento ligado (`ps0.java:41-79`).
- `CONTROL_AE_MODE` desligado, `CONTROL_AE_TARGET_FPS_RANGE` = null, ISO e tempo fixos, `SENSOR_FRAME_DURATION` ≥ tempo e limitado por `SENSOR_INFO_MAX_FRAME_DURATION` (`es0.java:422-472`).
- Por quadro, guarda o mapa de sombreamento, o preto e o branco dinâmicos e o `SENSOR_NOISE_PROFILE`.
- A rajada vai por `captureBurst` (`ov0.java:982`).

**De onde vem a exposição.** Do último resultado da prévia: ISO × tempo × reforço pós-RAW (`es0.w`). Não há nova medição.

**Classe de movimento pelo giroscópio (`ms0.java:77-82`).** Acima de 0,01 rad/s, em movimento; até 0,0025, firme; no meio, na mão; e um quarto estado, tripé. Estou supondo rad/s, a unidade do giroscópio do Android.

**Teto de tempo por quadro (`ms0.i`).** Em movimento, 66 ms com OIS e 33 ms sem; na mão, 500 ms; firme ou tripé, 500 ms ou mais. Os textos falam em até 4 s por quadro no Astro, mas o S25 Ultra não anuncia isso (ver "Tempo máximo" abaixo).

**Limite pelo borrão (`ms0.g`, `ms0.java:135-165`).**

`tempo = borrão permitido em pixels ÷ (velocidade angular × 2912 × zoom × 0,25 se houver OIS)`

O borrão permitido é de 8 pixels no Night (`b8.java:579`) e 4 no Merge (`b8.java:658`). O 2912 deve ser a distância focal em pixels (suposição); para nós, o certo é calcular por lente.

**Tempos mínimos do Merge (`b8.java:624-665`), com e sem OIS.** Movimento 33/20 ms; mão 66/33; firme 66/50; tripé 100/66. O limite pelo borrão pode estender até 333 ms, ou 1 s no tripé.

**Luz extra no Night (`b8.java:397-408`).** `limite(0,006 ÷ velocidade, 1, 4)`, ou seja, até +2 EV com o celular firme. ISO de até 1600 (`b8.java:602`).

**Quantos quadros (`os0.java:3380-3400`, `os0.g`).** Pelo ganho efetivo: abaixo de 600, 8 quadros; abaixo de 2000, 10; abaixo de 6000, 12; acima, 16. Merge automático vai de 3 a 16 e mira cerca de 2,5 s no total; Night, de 2 a 16; Astro, de 2 a 12 quadros de até 4 s.

**Quadros longos misturados aos curtos (`ms0.l`, `ms0.java:265-345`).** Com 4 quadros ou mais e o celular sem se mexer, 1 quadro (até 3, se a rajada tem 10 ou mais) é mais longo: até 250 ms na mão com OIS, 500 ms firme, 1 s no tripé, dividido pelo zoom. Só vale se der pelo menos 1,45 vez o tempo base. É uma forma barata de limpar as sombras.

**"Takes in up to 1.5 stops more light" (txt 1491).** Expõe até 1,5 EV acima da medição e devolve o brilho na revelação. É exposição à direita com `BaselineExposure` negativo, não um truque de sensor.

**Resposta mais rápida.** "Fast Merge shutter" reaproveita a sessão da prévia e ganha cerca de 0,5 s (txt 1494-1495). O ZSL junta quadros de antes do toque; em cena escura, usa o caminho normal (txt 1788-1790).

**Tempo máximo do disparo (`es0.f`).** Soma das exposições + 15 s, no mínimo 25 s e no máximo 600 s. *Serve ao nosso Noturno Máx:* quem desiste cedo é o tempo de espera, não o sensor, e uma conta assim evita os dois erros.

**"Match main camera on every lens" e "Longer manual shutter" não passam do limite da lente.**

- A primeira só usa o teto de tempo da câmera principal nas lentes sem OIS e na frontal (txt 1627). É uma regra do próprio app.
- A segunda só libera o máximo que a lente anuncia em `SENSOR_INFO_EXPOSURE_TIME_RANGE` (txt 1875-1915).
- O app não escreve chave de fabricante; só lê algumas para um relatório de diagnóstico (`y41.java:556-607`).

**DNG já juntado (`uu0.java:1203-1392`).** Pode sair como RAW linear de 3 canais em 16 bits (preto 4096, branco 65535) ou como mosaico. Leva `BaselineExposure` = log2 do ganho (`ar.java:430-445`), `NoiseProfile`, `OpcodeList2` com o sombreamento, `OpcodeList3`, matrizes de cor e de avanço, e `LensInfo`.

**Memória.** Cerca de 200 MB de quadros por foto (txt 1544, 1570).

**Tempo máximo no S25 Ultra.** O próprio aparelho explica por que esses apps não fazem foto longa nele: o limite padrão anunciado é 176 ms na UW e na câmera lógica, 255 ms na 1x, 350 ms na 3x, 274 ms na 5x e 417 ms na frontal (`media_camera.txt:1131`, `2792`, `4068`, `5279`, `6565`). A faixa de 30 s só aparece na chave da Samsung `samsung.android.sensor.info.exposureTimeRange` (`3404`). Quem respeita o limite padrão nunca passa de 0,35 s nas traseiras.

### MotionCam

**Passa do limite de propósito (visto na biblioteca).** O app avisa "Exposure time … out of advertised range … applying anyway" (str:27956) e faz o mesmo com o ISO e o foco: manda o valor e deixa o aparelho decidir. O nosso `Bkt.java:301` já faz isso, com teto de 50 s.

**Foto (`tp0.java:60-104`).** Junta até 32 quadros RAW, 16 por padrão (`settings\MotionCamSettings.java:173`, `200`). O último é o quadro de saída; os anteriores só "aquecem" o filtro.

**HDR.** `doCaptureHdr` recebe quantidade, ISO e tempo base, e ISO e tempo do quadro HDR (str:48476). São dois tempos, não uma escada.

**Alinhamento (visto nos shaders e nas constantes da biblioteca).** Fluxo óptico por blocos numa pirâmide de 5 níveis:

| | Nível 0 | 1 | 2 | 3 | 4 |
|---|---|---|---|---|---|
| Raio de busca (pixels) | 1 | 3 | 4 | 8 | 12 |
| Lado do bloco | 6 | 6 | 6 | 4 | 4 |
| Passo entre blocos | 2 | 2 | 4 | 2 | 2 |

Suponho que o nível 0 seja o mais fino. Cada nível parte do resultado do nível mais grosso, dá uma nota de confiança a cada vetor e passa por um filtro de mediana.

**Peso de cada ponto (shader `temporal_denoise`).** O mosaico é tratado como 4 canais (R, G1, G2, B) em meia resolução:

1. busca o quadro acumulado na posição dada pelo fluxo, com interpolação Catmull-Rom;
2. prende o valor entre o mínimo e o máximo da vizinhança do quadro atual, o que corta fantasmas;
3. mede a diferença média de luminância numa janela 3×3 e divide pela luminância atual;
4. `peso = força × confiança do fluxo ÷ (1 + diferença relativa)`;
5. `saída = atual · (1 − peso) + acumulado · peso`.

A força para N quadros é `(N − 1) ÷ (N + 1)` (`mt0.java:275-281`). Conta minha: numa cena parada, isso reduz o ruído tanto quanto a média de N quadros.

**Ruído dentro do quadro.** Depois vem uma redução por wavelet em 4 escalas, com corte proporcional ao ruído medido por canal.

### Receita para o nosso motor de fusão RAW

1. **Captura:** partir do `Bkt.java`, que já faz a rajada RAW manual por lente. Acrescentar o modo "N quadros iguais".
2. **Plano:** luz necessária = ISO × tempo do último resultado da prévia. Classe de movimento e limite pelo borrão como no Mereframe, com a distância focal em pixels de cada lente (`distância focal ÷ largura do sensor × largura da imagem`).
3. **Fusão:** começar com deslocamento global (tripé e firme), depois o fluxo por blocos. Peso como o do MotionCam. Trocar a divisão pela luminância pelo desvio esperado do `SENSOR_NOISE_PROFILE`, que se comporta melhor no escuro.
4. **Memória:** somar um quadro por vez num acumulador float. Não guardar os 16.
5. **HDR com RAW:** quadros com tempos diferentes divididos pelo tempo, ignorando pontos acima do branco do sensor. O acumulador é o mesmo.
6. **Saída:** DNG do mosaico em 16 bits com `BlackLevel`, `WhiteLevel`, `BaselineExposure`, `NoiseProfile` dividido pelo número efetivo de quadros e `OpcodeList2`. Manter o mosaico é mais simples que o RAW linear de 3 canais, que pede interpolação própria.

**Noturno Máx (UW, 3x e 5x param antes do fim).** O estudo não mostra a causa, que está no motor da Samsung. Mostra uma saída: rajada própria. Exemplo para 30 s: 8 quadros de cerca de 4 s, com espera máxima = soma dos tempos + 15 s. Isso fica longe do beco conhecido do quadro único de 30 s, que para em ~21 s.

## 4. Lentes

### ProShot (visto no código)

- Abre a câmera lógica e fixa a lente com `setPhysicalCameraId` na saída (`p019e2/X0.java:9005-9025`). O pedido também é criado com o conjunto de ids físicos (`9210-9218`), o que permite ajustes por lente física.
- Confere a lente ativa por `LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID` (`3634`, `3688`).
- **Troca sem piscar:** o véu da pergunta 7. Só some quando o id físico ativo é o pedido há 200 ms. Fechar a câmera acontece fora da linha principal (`5176-5200`).
- Distância focal e tamanho do sensor vêm de `LENS_INFO_AVAILABLE_FOCAL_LENGTHS` e `SENSOR_INFO_PHYSICAL_SIZE` (~`8010-8070`); com os dois se calcula o equivalente em mm.

### Mereframe (visto no código)

- Prévia e RAW na mesma sessão, com `setPhysicalCameraId` nas duas saídas (`ov0.java:588-608`, `a8.java:105-131`).
- Antes de usar, pergunta ao aparelho com `isSessionConfigurationSupported` quantas lentes físicas podem rodar ao mesmo tempo, de 2 a 4 (`ez0.java:193-235`).
- "Instant shutter on auto lens": quando o zoom assenta, já prepara a lente real para o disparo (txt 1541-1542).
- Lê a abertura de `LENS_INFO_AVAILABLE_APERTURES` (`fb.java:656`).

### MotionCam (visto no código)

- Procura câmeras escondidas e testa cada saída RAW: captura uma amostra, confere se vieram quadros e a que taxa, e só então cria o perfil da lente (textos `lens_discovery_*`).
- `setPhysicalCameraId` por saída (`camera\JavaCameraCaptureSessionBridge.java:108`).
- Mostra a lente em mm e guarda abertura, distância focal e tamanho do sensor (`camera\NativeCameraManager.java:84`, `132`, `137`).

**Para nós:** os três apps usam a mesma técnica que o nosso bracketing já usa. O que falta aproveitar é a condição do ProShot para tirar o véu: esperar o id físico **e** a exposição assentarem, e não um tempo fixo.

## 5. Resolução cheia ("unbinned")

**O que o ProShot exige (visto no código, `B2/C0203m.java:3053-3093`, `A()`).** Todas as condições juntas:

1. Android 12 ou mais novo.
2. `SENSOR_PIXEL_MODE` na lista de chaves de pedido da câmera.
3. `SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION` presente, com RAW16, RAW10 ou RAW12 exatamente do tamanho máximo do sensor.
4. Sensor Bayer comum (`COLOR_FILTER_ARRANGEMENT` até 3).
5. Esse tamanho maior que 1,5 vez o maior RAW normal.

Só vale para foto em RAW, sem extensões (`C()`, logo abaixo no mesmo arquivo). O app registra no log, por lente, os valores de cada condição (`o()`, etiqueta `ProShotUltraRes`).

**Como grava.** `DngCreator` não serve, então ele escreve o DNG à mão (`B2/M.java:508-1118`): área ativa, matrizes, níveis e sombreamento da resolução máxima, uma nota que indica se o mosaico veio como quad-Bayer e uma prévia JPEG.

**Chance no S25 Ultra.** As nossas medições dizem que o teto de RAW para app comum é 12 MP (4080×3060). Isso é o mesmo que falhar nas condições 2 ou 3, e o ProShot não tem atalho para contornar. **Não há aqui um caminho novo.** Para fechar o assunto sem escrever código, basta abrir o ProShot com o log filtrado por `ProShotUltraRes` e ler as linhas `lens …`.

## 6. Pintura com luz e Água (ProShot)

Tudo aqui foi visto no código.

**De onde vêm os quadros.** Da prévia, na GPU. Não usa YUV, JPEG nem RAW. O tamanho da prévia sobe conforme o ajuste: pelo menos 2,5 MP, pelo menos 7,5 MP ou o maior disponível; Água usa sempre o maior (`p019e2/X0.java:~6769-6800`).

**Acumulação.** Dois buffers RGBA16F que se alternam; se faltar memória, cai para RGBA8 (`C2/W.java:5042-5094`, shader em `C2/W.java:1396`).

| Modo | Conta por ponto | Observação |
|---|---|---|
| Luz | fica o ponto inteiro de maior luminância (0,299 / 0,587 / 0,114) | troca o ponto todo, então a cor não se mistura |
| Água | média corrente em luz linear | dá o efeito de seda sem filtro ND |
| Estrelas | 1 − (1−a)(1−b) | sem estabilização |
| Bulb | soma em luz linear, com a contagem no alfa | na hora de mostrar e salvar, comprime as luzes a partir de 0,8 |

**Tempos.** 1, 2, 4, 8, 15, 30, 60, 120, 300, 600, 1800 e 3600 s, ou sem limite (`B2/m1.java:153`). Água: 1, 2, 4, 8, 15, 30 e 60 s.

**Trava de exposição na Água** (`p019e2/X0.java:8556-8595`). Pega ISO × tempo do automático e fixa 1/8 s por quadro, com o ISO que mantém o brilho. Claro demais: encurta o tempo. Escuro demais: ISO máximo mais `POST_RAW_SENSITIVITY_BOOST`. Só começa a somar quando um resultado chega com os valores pedidos, com tolerância de 10%.

**Começo e estabilização.** Espera o celular ficar parado (giroscópio até 0,08 rad/s) ou 500 ms. Depois calcula uma homografia por quadro sobre a luminância em 640 pontos (`C2/o0.java:1633`, `C2/h0.java`). Após três falhas seguidas, segue sem alinhar (`C2/W.java:2842`).

**Como salva.** Lê o resultado da GPU para um bitmap e grava JPEG de 8 bits (`p019e2/X0.java:8940-8975`). Não há RAW.

## 7. Exposição rápida ao abrir

### ProShot 10

**Não achei nada que faça a medição convergir mais rápido (visto no código).** O que ele faz é **esconder** a convergência:

- ao reabrir ou trocar de lente, congela e desfoca o último quadro (o "véu", `p019e2/X0.java:4245-4262`, uma cópia da prévia com 1/4 do tamanho);
- só tira o véu quando a imagem assenta (`p019e2/X0.java:3684-3719` e `10815-10837`): medição fora de `SEARCHING`/`PRECAPTURE`, ou ISO × tempo estável dentro de 10% por 300 ms; zoom a menos de 2% do pedido; mesma lente física por 200 ms;
- a espera pela exposição tem teto de **500 ms** (`p019e2/X0.java:6006-6027`); a espera total pelo véu, 2500 ms (`3676`);
- a troca é uma transição de 320 ms com o desfoque sumindo.

*Suposição:* boa parte da impressão de "abre melhor" vem disso.

O visor de foto do ProShot nem mexe em `CONTROL_AE_TARGET_FPS_RANGE`; só o vídeo fixa a faixa (`p019e2/X0.java:1671`, `1724-1762`). A pré-captura só é usada com flash (`3787`).

### Mereframe e MotionCam

- O Mereframe usa o último resultado da prévia para a foto (pergunta 3), então a foto não espera uma medição nova.
- O MotionCam manda os ajustes manuais já na abertura da câmera (`camera\cpp\NativeCameraStartupSettings.java`), mas só quando a pessoa escolheu ISO ou tempo.
- Nenhum dos dois acelera a medição automática.

### Os ~4 s do Ique: o que testar, em ordem

1. **Medir antes.** Registrar por quadro `CONTROL_AE_STATE`, ISO, tempo e faixa de fps, abrindo apontado para o chão e subindo para a cena. Se o estado fica em `CONVERGED` com a imagem errada, algo trava a medição, e as ideias abaixo não resolvem. O toque resolver na hora aponta para isso (suposição).
2. **Chaves de velocidade da Qualcomm.** O aparelho define `org.codeaurora.qcamera3.instant_aec.instant_aec_mode` (inteiro) e `org.codeaurora.qcamera3.aec_convergence_speed.aec_speed` (float) (`media_camera.txt:24004`, `23877`).
   - **Ressalva:** nenhuma das duas aparece na lista de chaves de pedido das câmeras no mesmo dump. O aparelho pode ignorá-las, e a chance é baixa.
   - Teste barato: pôr `instant_aec_mode` = 1 só nos primeiros quadros, com uma chave `debug.clone.*`, e comparar o tempo até a exposição assentar.
3. **Semente.** Guardar ISO e tempo do último resultado por lente e abrir com poucos quadros manuais nesses valores antes de ligar o automático. Risco: o automático pode recomeçar do zero. Não ajuda no caso do chão, porque a luz muda depois de abrir.
4. **Véu.** Só disfarça. O teto do ProShot é 500 ms, e os ~4 s passam muito disso.

### Duas ideias que o dump já descarta

- **`CONTROL_AE_PRIORITY_MODE` (Android 16):** o Mereframe (`ri0.java:755-785`) e o MotionCam (`JavaCameraCaptureSessionBridge.java:792`) usam, para fixar o tempo e deixar o ISO automático. O S25 Ultra anuncia só o modo 0, desligado (`media_camera.txt:2080`).
- **Balanço de branco por temperatura do Android 16:** o aparelho anuncia só os modos de cor 0, 1 e 2 (`media_camera.txt:2078`). Não serve para a frontal nos extremos.

**Plano B para tempo fixo com ISO automático:** as chaves `iso_exp_priority` da Qualcomm (`select_priority`, `use_iso_exp_priority`, `use_iso_value`; `media_camera.txt:23921-23923`), que o MotionCam procura quando a API padrão falta (`JavaCameraCaptureSessionBridge.java:657-684`). Também não estão na lista de chaves de pedido, e o próprio MotionCam as daria como indisponíveis aqui. Se falharem no teste, resta controlar o ISO por conta própria, quadro a quadro, com a medição da prévia.

## 8. Vídeo

### ProShot (visto no código)

- **Taxa de bits (`B2/v1.java`, `a()`).** Base de 3,75, 15, 30 ou 50 Mbps conforme a qualidade, para 1080p30 em H.264; multiplica por (pixels ÷ 2.073.600)^0,7 e por (fps ÷ 30)^0,6; × 0,7 em HEVC; × 1,2 em 10 bits. Conta minha: 4K30 HEVC de 10 bits na qualidade máxima dá cerca de 111 Mbps.
- **Quando o codificador recusa (`B2/u1.java`):** desce um degrau de qualidade, tenta de novo e lembra o que funcionou.
- **Codificador (`B2/C0208o0.java:185-203`):** entrada por superfície, taxa variável, um quadro-chave por segundo (`B2/C0221v0.java:489`), `MediaMuxer` próprio.
- **10 bits (`B2/K0.java`):** tenta HLG10, HDR10 e HDR10+, nessa ordem; o visor fica em SDR quando o aparelho permite (`p019e2/X0.java:3663-3669`). Se falhar, volta a 8 bits até fechar o app.
- **Áudio (`B2/F0.java:60-176`):** ganho de −12 a +12 dB feito por software; AGC desligado por `AutomaticGainControl`, ou trocando a fonte para `UNPROCESSED`; medidor de pico por canal; aviso com o nome do microfone externo; se o estéreo falha, grava mono.
- **Estabilização:** a do próprio aparelho (`p019e2/X0.java:6257-6300`). O giroscópio próprio só aparece na pintura com luz.
- **Foto durante o vídeo:** não confirmei no código.

### Mereframe

- Prioridade de tempo ou de ISO no vídeo, por `CONTROL_AE_PRIORITY_MODE`; o S25 Ultra não anuncia esse modo (pergunta 7).
- "Steady night exposure": lê o giroscópio o tempo todo e escolhe o tempo de cada quadro (txt 271-273).
- Áudio com fonte sem processamento, sem AGC nem redução de ruído, 48 ou 44,1 kHz, e microfones que acompanham o zoom (txt 1452, 1708, 1756-1758).
- Sequência de DNG com `TimeCodes`, `FrameRate` e `ReelName` (`ar.java`).

### MotionCam

- **Travas ao gravar:** três opções separadas, exposição, foco e balanço de branco (`CameraController.java:5145-5170`). Ao começar, guarda o estado anterior e troca para manual ou travado. É o desenho certo para o nosso "travar o balanço de branco gravando".
- **Codecs (`settings\CameraSpecificSettings.java`, `LOG_CODEC`):** HEVC de 8 e 10 bits, H.264, AV1, VP9, ProRes por software e APV por software ou pelo chip.
- Modo de taxa, complexidade e perfil do codificador vêm do que o aparelho anuncia (`processor\cpp\ExportOptionsBuilder.java:159-195`).
- Troca sozinho para o microfone externo ao conectar e volta ao padrão ao desconectar, sempre com aviso (`audio_input_switched_*`).
- Mostra durante a gravação a velocidade de escrita, a taxa de bits e os quadros perdidos (`recording_debug_overlay_desc`).
- Grava o giroscópio num arquivo à parte, para estabilizar depois.

## 9. Interface do ProShot 10

Fonte: textos `mk2_*` de `S\ps10\java\resources\res\values\strings.xml`. São descrições de recurso; não rodei o app.

| Ideia do ProShot | Item da nossa lista |
|---|---|
| "Settings Pad": toque fixa um ajuste, arrastar reordena, e o que foi mudado sobe sozinho | §10, atalhos rápidos e menu de perfis |
| Escolha do que fazem o toque longo, o deslizar do disparador e as teclas de volume | §10, gestos no botão de disparo |
| Dial com "puxe para escolha livre" e lupa de 3x ao focar | §10, controles deslizantes |
| LUT só no visor ou também na gravação, em dois botões separados | §0.3, perfis de cor |
| Painel do microfone com ganho, AGC, entrada, canais e medidor pequeno ou grande | §7, menu de áudio |
| Triagem KEEP/TOSS com lixeira do sistema por 30 dias | ideia nova |
| Histograma em barra, ponto ou linha; zebra, cores falsas, bússola; realce de foco em 4 cores | §11, visor |
| Tirar a localização do JPEG ao compartilhar | ideia nova |
| Modo de baixo consumo | ideia nova |

## 10. O que mudou do ProShot 8.40.1 para o 10.0.1

A lista de textos tem 577 linhas que só existem na versão nova e 228 que só existem na antiga. O que é novo e aparece para o usuário:

- **Filmes por década (anos 30 a 90)** com grão, halo e reflexo, e "caráter" de lente (limpa, cinema ou antiga). Tudo passa pelo mesmo shader no visor, na foto e no vídeo.
- **LUT própria**: importa `.cube` de 2 a 65 pontos, até 100 arquivos (`p011c2/C0591j.java`).
- **LOG e FLAT**, 10 bits e Ultra HDR com o visual preservando o mapa de ganho.
- **Água** e Pintura com luz com alinhamento por giroscópio e homografia.
- **X-MODE**: usa as extensões de câmera do aparelho (HDR, Noite, Retrato, Beleza).
- **Troca de lente e abertura com véu**, em vez de tela preta ou exposição pulando.
- **Interface nova**: Settings Pad, dial, gestos configuráveis, painel de microfone, triagem de fotos.

*Suposição minha* sobre a impressão de "está MUITO melhor": pesam mais o véu (nada pisca) e o visor já mostrar o visual final. No código, a captura em si segue parecida: `DngCreator`, modelo 2 ou 6 do Camera2 e ZSL só quando o aparelho oferece (`p019e2/X0.java:9449`, `9838-9852`).

## O que ficou sem resposta

- **Mereframe:** algoritmo de alinhamento e peso, e as curvas exatas dos perfis LOG. O código está cifrado e eu não tentei abrir.
- **ProShot:** se há foto durante o vídeo, as faixas do toque AF/AE e a comparação linha a linha com o 8.40.1. A pergunta 10 se apoia nos textos do app e no código novo.
- **MotionCam:** a conta exata do quadro HDR em `doCaptureHdr` e a ordem dos níveis da pirâmide (supus o mais fino primeiro).
- **Causa dos ~4 s de exposição e do Noturno Máx:** depende de medir no aparelho.
- **Tudo marcado "precisa testar":** nada foi testado no celular. As capacidades do S25 Ultra citadas vêm de um dump salvo em dezembro; se o sistema foi atualizado depois, vale repetir.
