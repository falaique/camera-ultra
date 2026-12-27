# Estudo do DualShot Recorder (com.dual.cam.app 1.0.39): vertical e horizontal ao mesmo tempo

Data: 2026-12-26. Análise só estática (nada executado, instalado ou testado no aparelho).

Legenda: **[V]** visto no código, **[S]** suposição ou inferência, **[NA]** não achado. As referências são a classes do APK descompilado (`com/dual/cam/app/` e `p228r5/`, nomes ofuscados do jadx); os números de linha valem para essa descompilação.

## Onde está a lógica
- [V] Interface em Flutter (`libapp.so`, Dart compilado). O motor de câmera é Java nativo: `b.java` (motor, tag `DualCamEngine`), `l.java` (gravador de vídeo), `a.java` (áudio), `p228r5/r1` (shader GL), `p228r5/C0` (recorte e bitrate).
- [V] A descompilação em `estudo/dualshot/java` não tem o pacote `p228r5`; foi preciso redescompilar numa pasta temporária.

## Lentes
- [V] Modos "single", "dual" (uma câmera, dois arquivos) e "fb" (traseira + frontal).
- [V] "single" e "dual" abrem **uma** câmera: o primeiro ID com o lado pedido (`b.F0`, b.java:2616), isto é, a câmera lógica. Zoom por `CONTROL_ZOOM_RATIO`, limitado a 10x (`b.w1`, 4214).
- [V] "fb" usa `getConcurrentCameraIds` (b.java:3003; API 30+). Se falhar, cai para "dual" na mesma lente (`Z0`, 3634).
- [NA] Duas lentes traseiras juntas, ID físico, `setPhysicalCameraId`. Os nomes de arquivo "wide/ultra" são só rótulo: no "fb" um é a traseira e o outro a frontal.

## Streams
- [V] Por câmera, sessão simples com 2 superfícies: uma `SurfaceTexture` (vídeo) e um `ImageReader` JPEG (`b.R0`, 3024). Template de gravação (3).
- [V] Escolha do tamanho (`b.L0`, 2740):

| Caso | Stream de vídeo |
|---|---|
| 1080p, uma câmera | maior 4:3 até 1920x1440 (senão 16:9 até 1920x1080) |
| 4K (altura >= 2160) | 3840x2160 exato; se não houver, 4:3 até 1920x1440 |
| fb (duas câmeras) | 4:3 até 1920x1440 em cada |

- [V] JPEG: até 4032x3024 no modo 1080p; no 4K, o maior com área até a do stream.
- [V] Se a sessão não configurar, tenta tamanhos menores em até 3 passos (`b.C1`, 2506).

## Como sai 9:16 e 16:9
- [V] Recorte **em GL, ao vivo**: a textura da câmera é desenhada uma vez para cada prévia e cada codificador (`b.N1`, 2905), numa única thread.
- [V] Recorte central mantendo o máximo do quadro (`C0.b`): só escala e deslocamento de coordenadas no shader. O quadro em pé (lado longo na vertical) é a base.
- [S] Resultado, com o celular em pé:

| Stream | Arquivo vertical 9:16 | Arquivo horizontal 16:9 |
|---|---|---|
| 3840x2160 | 2160x3840 (quadro inteiro) | 2160x1216 (faixa central) |
| 1920x1440 | 1080x1920 | 1440x810 |

  Ou seja, um dos dois é sempre um recorte bem menor; o horizontal não é 4K nem 1080p cheio. Os valores dependem das proporções que o Dart envia (`windowAspect`, `frameAspect`: 9:16, 16:9, 4:3, 1:1).
- [V] Deitado, o app grava a orientação no MP4 e os papéis se invertem.
- [V] Resolução pedida abaixo de 1080 só reduz. Se o codificador não aceitar o tamanho, encolhe em passos de 8% (`l.a`, l.java:111).

## Codificadores, codec, bitrate
- [V] **2 codificadores H.264** (`video/avc`) por superfície, cada um com seu MP4, mais **1 AAC** compartilhado (l.java:193-208, `b.R2` 3105).
- [V] Bitrate = largura x altura x fps x 0,12, limitado a 4-40 Mbps (`C0.a`). I-frame a cada 1 s. Sem perfil, nível ou modo de bitrate.
  - 2160x3840 a 30 fps: cerca de 30 Mbps; a 60 fps bate o teto de 40.
- [V] Áudio AAC-LC mono, 128 kbps, 48 kHz (44,1 kHz se preciso) (a.java:221-226).
- [V] Exportação posterior (cortes, composição, teaser) recodifica em H.264 (`p228r5/G1`).

## Resolução, fps e decisão pelo aparelho
- [V] Pelas listas do Camera2: menor tamanho que cobre 1920x1080 ou 3840x2160, `getOutputMinFrameDuration` e o teto das faixas de AE (`b.u3`, 2284). O resultado vai para a interface.
- [V] fps fixado por `CONTROL_AE_TARGET_FPS_RANGE`; no "fb", no máximo 30.
- [V] Máximo no motor: 3840x2160; o fps é o que o aparelho declara (60 se houver). Sem sessão de alta velocidade.
- [V] Exige cerca de 800 MB livres para iniciar (500 MB + 300 MB de folga).
- [NA] **8K**: nenhum caminho para 7680x4320.
- [NA] Lista de modelos para liberar recurso.

## Estabilização, HDR, log
- [V] Só `CONTROL_VIDEO_STABILIZATION_MODE` ligado/desligado (`b.C0`, 2440). [NA] modo de prévia (2), controle de OIS, giroscópio próprio.
- [V] Há manual (ISO, obturador, foco, balanço de branco).
- [NA] **HDR, HLG, 10 bits, HEVC, log, perfil de tom**: nada no motor. A propaganda nos textos do app diz "4K 60 FPS HDR"; o código lido grava H.264 8 bits, sem pedir faixa dinâmica.

## O que é pago
- [V] Textos do app: versão grátis põe marca d'água, mostra prévia dos primeiros 10 s do clipe e pede Pro para salvar/exportar; há teste de 3 dias e plano semanal/anual.
- [V] O texto "nos modos de duas câmeras a traseira grava em 1080p; 4K completo só em câmera única" bate com o código.
- [NA] Regras exatas de bloqueio (estão no Dart compilado; não foram investigadas nem contornadas).

## Para o nosso objetivo (S25 Ultra: 8K 16:9 + vertical central ao vivo)
O app não faz 8K, mas a arquitetura serve. De 7680x4320, o recorte 9:16 de altura total dá exatamente **2430x4320**.

Ideias que valem (reescrever, sem copiar código):
1. **Um stream, dois destinos em GL**: textura externa e, para o vertical, apenas escala + deslocamento. Barato de escrever (poucos dias para um protótipo) [S].
2. **Variante melhor para 8K [S]**: a câmera entrega o 8K direto à superfície do codificador (sem GL) e um segundo stream menor alimenta o GL para o vertical (de 3840x2160 sai 1216x2160). Poupa a passagem de 8K pela GPU; o vertical não fica em 2430x4320. Depende de a combinação de streams ser aceita.
3. **Um AAC alimentando os dois muxers** e relógio comum (PTS do sensor, descontando pausas).
4. **Queda em degraus**: se um codificador ou sessão falhar, reduzir tamanho em vez de abortar; se um arquivo morrer, salvar o outro.
5. **Pós como plano B**: gravar só o 8K e gerar o vertical depois. Custo térmico quase nulo ao gravar; é o caminho mais seguro.
6. **Duas lentes**: `getConcurrentCameraIds` é o caminho padrão, mas aqui limitado a 1440 de altura; conflita com a regra do projeto de não abrir streams de lente em paralelo.

O que **não** copiar: H.264 com teto de 40 Mbps (para 8K usar HEVC e bitrate bem maior) e o horizontal feito de faixa pequena.

### Custo e riscos (suposições, medir no aparelho)
- 8K (33,2 MP) + 2430x4320 (10,5 MP) = 43,7 MP por quadro: cerca de 1,31 GP/s a 30 fps e 1,05 GP/s a 24 fps. Só o 8K30 já dá 1,0 GP/s, perto do limite anunciado do codificador; **2430x4320 junto a 30 fps provavelmente não cabe**. Alternativas: 24 fps, ou vertical em 1216x2160 (mais cerca de 0,08 GP/s).
- Verificar: se 7680x4320 aparece para `SurfaceTexture`/codificador no nosso caminho Samsung; instâncias HEVC simultâneas (`MediaCodecInfo` e teste real); largura 2430 aceita pelo codificador (alinhamento; talvez 2432 ou 2416); aquecimento em 5 a 10 min.
- Primeiro teste sugerido: 8K24 + vertical 1216x2160, com contagem de quadros perdidos nos dois arquivos.
