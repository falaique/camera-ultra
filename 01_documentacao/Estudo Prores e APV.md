# Viabilidade Técnica: APV e Apple ProRes no Galaxy S25 Ultra

Este documento consolida as especificações técnicas, fontes de documentação oficial, análise de viabilidade de implementação baseada no fluxo do **MotionCam Pro** (RAW/DNG) e as respostas sobre a implementação prática de **APV (Advanced Professional Video)** e **Apple ProRes** no **Samsung Galaxy S25 Ultra**.

---

## 1. Comparativo Técnico dos Codecs

### APV (Advanced Professional Video)
Desenvolvido inicialmente pela Samsung e padronizado de forma aberta pela IETF (**RFC 9924**), o APV na Academy Software Foundation é um codec intermediário livre de royalties projetado para entrega visualmente sem perdas (*perceptually lossless*) e alta paralelizabilidade.

* **Arquitetura e codificação:** Opera estritamente em modo intra-frame (sem predição temporal ou no domínio de pixel), utilizando transformadas baseadas em blocos e codificação de entropia leve para atingir altíssimo throughput com baixa complexidade computacional.
* **Tiling paralelo:** Divide cada quadro em *tiles* independentes, permitindo codificação e decodificação simultânea em múltiplas threads de CPU/GPU e isolando erros de bitstream.
* **Profundidade de bits e subamostragem:** A especificação técnica suporta de 10 a 16 bits por componente e subamostragens `4:0:0`, `4:2:2`, `4:4:4` e `4:4:4:4` (com canal alfa).
* **Perfis padronizados (IETF):** `400-10`, `422-10`, `422-12`, `444-10`, `444-12`, `4444-10` e `4444-12`.
* **Contêiner e metadados:** Encapsulado em arquivos MP4 seguindo o padrão ISOBMFF (ISO Base Media File Format), com suporte nativo a metadados dinâmicos de HDR10/HDR10+, perfis Log e imagens auxiliares (como mapas de profundidade).
* **Implementação prática (ex.: Galaxy S26 Ultra):** Conforme a documentação do APV para desenvolvedores Samsung, a implementação mobile utiliza o perfil `422-10` (10 bits, 4:2:2) em modo HDR ou Log, dividido em **APV 422 HQ** (qualidade máxima) e **APV 422 LQ** (aproximadamente metade da taxa de bits do HQ), gravando áudio em PCM de 16 bits e suportando até 4K a 120 fps ou 8K a 30 fps.

### Apple ProRes
Introduzido pela Apple em 2007, o Apple ProRes é o codec intermediário proprietário consolidado como padrão da indústria audiovisual, baseado em transformada discreta de cosseno (DCT) intra-frame com taxa de bits variável (VBR).

* **Arquitetura e multigeracionalidade:** Codifica cada quadro de forma independente utilizando *slices* para processamento paralelo em CPU/hardware dedicado (como os motores de mídia do Apple Silicon), mantendo fidelidade visual mesmo após dezenas de ciclos de decodificação e recodificação.
* **Família de perfis (6 variantes padrão + RAW):**
  * **ProRes 422 Proxy:** 10 bits, 4:2:2; taxa alvo de ~45 Mbps em 1080p/29.97p (edição offline).
  * **ProRes 422 LT:** 10 bits, 4:2:2; taxa alvo de ~102 Mbps em 1080p/29.97p (equilíbrio para broadcast/eng).
  * **ProRes 422:** 10 bits, 4:2:2; taxa alvo de ~147 Mbps em 1080p/29.97p (~589 Mbps em UHD 4K/30p).
  * **ProRes 422 HQ:** 10 bits, 4:2:2; taxa alvo de ~220 Mbps em 1080p/29.97p (~884 Mbps em UHD 4K/30p).
  * **ProRes 4444:** Até 12 bits para vídeo (RGB ou Y'CbCr) em 4:4:4 + canal alfa matematicamente sem perdas de até 16 bits; taxa alvo de ~330 Mbps em 1080p/29.97p.
  * **ProRes 4444 XQ:** Altíssimo bitrate para preservação extrema de alcance dinâmico em pós-produção de VFX/color grading; taxa alvo de ~500 Mbps em 1080p/29.97p.
  * **ProRes RAW / RAW HQ:** Aplica a compressão baseada em DCT diretamente sobre os dados do sensor antes do debayering (12 bits).
* **Contêiner e ecossistema:** Encapsulado nativamente em MOV (QuickTime), com suporte universal em NLEs (Premiere Pro, DaVinci Resolve, Final Cut Pro, Avid Media Composer), câmeras de cinema (ARRI, RED, Blackmagic) e gravadores externos (Atomos).

---

## 2. Onde Encontrar a Documentação Oficial

### APV (Aberta e Gratuita)
* **Especificação oficial do bitstream e decodificação:** **RFC 9924** no RFC Editor (publicada em fevereiro de 2026), definindo a sintaxe de access units, tiles, macroblocos, perfis (10 e 12 bits), níveis, bandas e metadados HDR10/HDR10+.
* **Implementação de referência (código aberto):** Repositório oficial do projeto **OpenAPV** na Academy Software Foundation (`github.com`), citado junto com AOSP e FFmpeg.
* **Guia de implementação mobile (Samsung):** Documentação voltada a desenvolvedores da Samsung (`samsung.com`), cobrindo perfis práticos usados em smartphones (`422-10` em variantes HQ e LQ).
* **Rascunhos de transporte em rede (RTP):** Histórico do grupo `avtcore` no rascunho `draft-ietf-avtcore-rtp-apv` no IETF Datatracker.

### Apple ProRes (White Papers Públicos + Norma SMPTE Paga)
* **White paper técnico oficial (gratuito):** *Apple ProRes White Paper* (abril de 2022) — propriedades do codec, comportamento de taxa de bits, desempenho, canal alfa nos perfis 4444 e tabelas de taxas alvo.
* **White paper do ProRes RAW (gratuito):** *Apple ProRes RAW White Paper* (maio de 2023) — variante aplicada aos dados do sensor antes do debayering.
* **Especificação formal de bitstream e decodificação (paga):** **SMPTE RDD 36:2022** (*Apple ProRes Bitstream Syntax and Decoding Process*, publicada em 9 de setembro de 2022, substituindo a edição de 2015), DOI `10.5594/SMPTE.RDD36.2022`. Não cobre o contêiner QuickTime (`.mov`).
* **Mapeamento em MXF e IMF:** Documentos complementares **SMPTE RDD 44:2022** (MXF Generic Container) e **SMPTE RDD 45:2022** (IMF).

---

## 3. Análise de Viabilidade no Galaxy S25 Ultra

**Conclusão geral:** **Sim, funcionaria** — mas com ressalvas importantes de engenharia.

* **Apenas por software (CPU/GPU):** O Snapdragon 8 Elite não tem codificador de hardware dedicado para APV nem para ProRes (o chip de APV só estreou no S26 Ultra). Tudo depende de seguir o modelo do MotionCam: capturar RAW 12 MP (`4080×3060`), revelar e aplicar a curva Log (ex.: Samsung Log) na GPU e passar os quadros para o codificador na CPU.
* **Resolução realista é 4K UHD:** O teto de 12 MP do RAW no S25 Ultra é ótimo para **4K 24/30 fps** (com pequena margem para corte), mas impede 8K RAW nativo. **4K 60 fps** pode funcionar, mas depende de teste real de aquecimento (*thermal throttling*).
* **APV (`liboapv` via NDK) para captura em tempo real:** É aberto, isento de royalties, otimizado com ARM NEON e *tiles* paralelos, e gera arquivos ~10% menores que o ProRes 422 HQ em 4K UHD:
  * **4K 24p:** ~637 Mbps (APV) vs. ~707 Mbps (ProRes 422 HQ)
  * **4K 30p:** ~796 Mbps (APV) vs. ~884 Mbps (ProRes 422 HQ)
  * *Atenção:* Não use o `c2.android.apv.encoder` do Android 16 porque ele tem teto de `1920×1920` no AOSP — embuta a `liboapv` direto no app (numa versão corrigida pós-`CVE-2026-0006`).
* **Armazenamento interno vs. SSD externo:**
  * **UFS 4.0 interno:** ~0,99–1,02 GB/s de escrita sequencial em blocos de 4 MB — segura 4K 24–60p com folga.
  * **USB 3.2 Gen 1 (5 Gbps):** Aguenta 4K 24/30p em SSD externo, mas fica apertada para 4K 60p HQ (~199–221 MB/s).
* **Próximo passo recomendado (benchmark):** Não existem benchmarks públicos da `liboapv` vs. `prores_ks`/`prores_aw` no Snapdragon 8 Elite. Antes de integrar na câmera, compile um teste simples da `liboapv` no NDK e meça quantos fps ela sustenta em 4K 10-bit 4:2:2 no S25 Ultra até o celular começar a esquentar.

---

## 4. É Possível Implementar Apple ProRes no S25 Ultra?

**Sim, é totalmente possível** — inclusive o próprio **MotionCam Pro** já faz isso no Android usando o codificador por software do FFmpeg (`prores_ks` ou `prores_aw`) em cima do fluxo RAW/DNG.

### Como funciona na prática
1. **Pipeline:** Captura RAW 12 MP via Camera2 → *debayer* e aplicação da curva Log (ex.: Samsung Log) na GPU → entrega dos quadros em 10 bits 4:2:2 (`yuv422p10le`) para o FFmpeg compilado no NDK → empacotamento em `.mov`.
2. **Desempenho e aquecimento:**
   * **4K 24p / 30p:** O Snapdragon 8 Elite e o UFS 4.0 (~1 GB/s) dão conta do recado (ProRes 422 LT a ~410 Mbps / 51 MB/s; ProRes 422 HQ a ~884 Mbps / 110 MB/s).
   * **4K 60p HQ:** Gargalo de ~1.768 Mbps (221 MB/s), causando aquecimento acumulado na CPU em gravações longas e deixando a porta USB 3.2 Gen 1 (5 Gbps) no limite para gravação externa.
3. **Escolha do encoder no FFmpeg:**
   * `prores_aw`: Mais simples e focado em velocidade (melhor para tempo real no celular).
   * `prores_ks`: Mais controle de perfil (`422 Proxy`, `LT`, `422`, `HQ`, `4444`) e ajuste de bits.
4. **Questão de licença (se distribuir o app):**
   * **Uso pessoal (*Camera Ultra*):** Zero problema.
   * **Publicação comercial de código fechado (Play Store):** O FFmpeg é **LGPL**, exigindo cuidados de ligação dinâmica (`.so` substituível) ou biblioteca separada para não violar a licença, além de ser um codec proprietário da Apple sem certificação oficial no FFmpeg.

### Recomendação Estratégica
* **Gravação em tempo real:** Priorize **APV** (`liboapv` via NDK), que esquenta menos, é livre de royalties e ocupa ~10% menos espaço.
* **Exportação opcional:** Utilize o FFmpeg para converter os clipes para **ProRes `.mov`** offline quando precisar entregar arquivos diretamente para clientes ou ilhas de edição que exijam ProRes.