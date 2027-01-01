# Lista de prioridades — Camera Ultra (`br.camera.ultra` + `br.camera.ultraassistant`)

Atualizada em 25/12/2026 (noite), já com os itens da `lista_unica_consolidada_camera_app.md` (que ficou como estava).
Versões anteriores: `lista_prioridades_camera_app.antes_consolidada.md` e `lista_prioridades_camera_app.antes_24-12.md`.

**Marcas:** `[ ]` aberto · `[~]` feito em parte ou falta confirmar · `[x]` feito · `[-]` descartado ou suspenso.
**Regra do Ique:** todo teste é feito em todas as lentes/câmeras (0,6x, 1x, 3x, 5x e frontal).
**Escopo:** SM-S938B (S25 Ultra), Android 17, sem root e sem chave de plataforma. Não mexer em `br.clone.camera`,
`br.clone.camer2` nem no app oficial da Samsung. Toda modificação atualiza `02_codigo_fonte\`, `04_apks_e_chave\` e
`CHANGELOG_AUDITAVEL.md`, assina com `clone.jks` e guarda backup `.antes_*`. Não publicar no GitHub sem pedido.

**Índice:** 0 Em andamento · 1 Defeitos · 2 Fundir o Pro no Foto · 3 Limites no Auto · 4 RAW e ProShot ·
5 Noturno e flash · 6 Panorama · 7 Vídeo e timelapse · 8 Gravação simultânea/dupla · 9 Zoom, ZSL e processamento ·
10 Interface, lentes e Assistant · 11 Pesquisa · 12 Feito (inclui o que o original não faz) · 13 Descartado ·
14 Falta testar · 15 Perguntas · 16 Referência

---

## 0. Em andamento

- **Pausa em 01/01/2027:** fix368 instalada e com backup. Nada em andamento; retomar pelo topo de `PASSAGEM_DE_BASTAO.md` (conferir fix361-368 no aparelho).

> **31/12, fix364 (Claude, APK compilado, falta aparelho):** memoria da UW em slot proprio (`debug.clone.uvmemoria`, padrao 1) e UW ao vivo sem chaves fisicas (`debug.clone.uvmodo=1` + `ultraviva=1`, `uvtam`). Arquivos: `Estilingue.java`, `EstilingueCalc.java`, `UltraViva.java`, `Fx.java`, smali `CamDeviceImpl$CameraDeviceStateCallbacks`; backups `.antes_fix364`.

> **31/12, fix363 (Claude, APK compilado, falta aparelho):** arrastar o anel de foco (`debug.clone.arrastafoco`, padrao 1; `ArrastaFoco.java` + gancho em `PreviewOverlayLayerView.C0`) e prototipo de um botao de focal na barra (`debug.clone.focalbarra`, 0 = desligado; `Fx.java`, `EstilingueCalc.java`). Backups `.antes_fix363` / `.antes_arrastafoco`.

> **31/12, fix361 (APK compilado, falta aparelho):** 9 pedidos (EXIF mm, voo do zoom, toque percorre todas, barra/indicadores por modo, seta do Video, histograma, painel do Video). Detalhes no CHANGELOG; chave nova `debug.clone.toporecolhe`.

> **31/12, fix358 (Claude, APK compilado, falta aparelho; ver CHANGELOG):** UltraViva (todo pedido com id fisico "2" leva o alvo; `debug.clone.ultraviva` padrao 1), horizontal do UltraFusion (botao perto do obturador, camadas sem girar), imas oticos mais fortes. Arquivos: `UltraViva.java`, `Estilingue.java`, `EstilingueCalc.java`, teste; backups `.antes_fix358` em `02_codigo_fonte\smali_patches\`.

> **31/12 16h, fix352:** instalado no aparelho: ímã por velocidade, borrão espera a câmera assentar, barra editável (Topo/BarraTopo), distâncias configuráveis (Focais.java), ultrawide viva (debug.clone.ultraviva=1). Verificar: foto após zoom, voo de saída (log "estilingue: chegada"), editor da barra, tela das distâncias, 5 câmeras. Gravar séries de deslize (curto/médio/longo, segurando antes de soltar) a cada bateria. Depois: AF/EV arrastável. Sempre fechar o app (HOME + force-stop) antes de instalar.

> **31/12, novos pedidos:** (1) ultrawide sempre ligada como vista ao vivo do zoom out (debug.clone.ultraviva; Estilingue.java + sessão no Fx.java); (2) AF/EV arrastável estilo Motorola e controles em arcos estilo Nokia: parecer = arrasto do foco vale (M, debug.clone.arrastafoco), arcos só como opção da barra Pro (G).

> **31/12, fix352 2ª rodada (APK compilado, falta aparelho):** pisca-pisca UltraViva, horizontal (ícones e arrasto), pinça (debug.clone.pinca, m9/l.smali), ocultar interface escondido, engrenagem, histograma duplo. Conferir: itens do CHANGELOG fix352.

> **31/12, pedidos do Ique sobre o estilingue (fix352, em andamento):** mais suave e rápido (speed ramp) no app todo; descer de 1x a 0,6x curto; zoom out com vista fora da moldura; moldura em mm, lentes óticas em amarelo com trava magnética fácil de atravessar. Manter o arrasto vertical. Referência: Fusion Mark X.html.

> **31/12, fix351:** zoom estilingue pronto (ajuste em Zoom e lentes). Aberto: avaliação do Ique; versão com RAW (4 lentes); testar 50M/Macro/gravação.

> **31/12, fix350 testada:** AEB em MAIS e brilho do 50M. Aberto: ver ruído nas sombras do 50M.

> **31/12, em andamento:** AEB como modo em MAIS (chave `debug.clone.aebmais`). HDR 50M (fix349, curva nos meios-tons): na mesma cena 50M média 71 contra 92 no 12M; falta A/B da força (hdr50sombra 1 e 3.9) quando o celular estiver livre.

> **31/12, fix349:** HDR no 50M, etapa 1, instalado. Falta o Ique avaliar (céu, sombras, Lightroom). Próximo aprovado: AEB como modo em MAIS.

> **31/12, HDR no 50M (aprovado pelo Ique, antes do AEB em MAIS).** Meta: céu/janela preservados e sombras abertas como no 12M, mantendo JPG + DNG. Arquivos previstos: `Fusao50.java`, `FusaoCalc.java`, `Fx.java` (pedidos da rajada) e a revelação do HEIC. Chave: `debug.clone.hdr50` (0 = como hoje). Etapa 1: mapear.

> **31/12, fix348 (testes concluídos):** defeitos da revisão corrigidos. **Aberto, visto pelo Ique:** 50M com bem menos alcance dinâmico que 12M (20,4% contra 5,2% estourado na mesma cena); caminho a estudar: expor menos e levantar sombras, ou quadros com exposições diferentes na fusão. Queda única ao sair do modo Comida, não repetida.

> **31/12, ideia do Ique: "zoom estilingue"** (opção que liga/desliga, como a Fusion Cam). Aparece um único botão de zoom. Puxando, a imagem cresce em tempo real com zoom digital **na lente atual**, travada nela, até 100x (sem trocar de lente durante o gesto). Ao soltar, vai para a lente/recorte certo da distância escolhida com uma animação contínua, sem perder quadros, parecendo uma coisa só, com borrão de movimento, como se fosse "catapultado" até lá. Depois dos testes de hoje e do AEB em MAIS. Chave prevista: `debug.clone.estilingue`.
>
> **Ajuste do Ique (vale sobre o texto acima):** durante o puxão a imagem **não** amplia. O visor fica nítido na tela toda e só uma moldura encolhe até onde o zoom vai cortar (como a moldura do recorte no AEB); ao soltar, o estilingue dispara e dá o zoom. Com o estilingue ligado, o botão único **substitui o semicírculo de zoom** (e os chips de distância); desligado, a barra de zoom volta como é hoje.
>
> **31/12, pedido do Ique:** testar tudo antes do AEB em MAIS (em andamento).

> **31/12 (Claude), aprovado pelo Ique, em andamento:** 50M com vários quadros (menos ruído sem perder detalhe), mantendo JPG + DNG. Etapa 1: mapear captura e `FusaoCalc`. Chave prevista: `debug.clone.raw50q` (número de quadros; 1 = como hoje).
>
> **31/12, estado da fix346 (ainda sem CHANGELOG):** 4 quadros chegam e fundem (23 a 32 s; esquenta o aparelho: nível térmico 3 após poucos disparos). Erros na câmera corrigidos no código: 2º obturador (testado) e espera de 7 s por "pronto para a próxima" com o aparelho quente (`Fx.blockMs` via `Fusao50.prazo`, falta testar). Quente (>= 2) usa 1 quadro (`Fusao50.quadros`). Aparelho está com `debug.clone.raw50q=1`.
> **Pedido do Ique (31/12):** (1) no 50M a UW ignora a focal escolhida (13/16/18): conferir UW, W e teles no 50M e no RAW. Corrigido no código (`DngFocal.baseDaFoto`/`recorte`, ganchos em `Quad.pass` e `Dng.write`, chave `debug.clone.recorte50`), falta testar. (2) no 50M deixar todas as lentes e recortes (2x, 3x, 10x...); onde não houver 50 MP, resolução padrão. Em estudo.
>
> **Pedidos do Ique (31/12, segunda leva):**
> 1. ST em 10x não salva a distância focal (mesmo defeito da UW) e a ST ainda faz 12 MP no 50M, não 50 MP.
> 2. Bracketing DNG quebra em focais não nativas; a interface do AEB não conversa com o resto da câmera: padronizar, talvez como modo dentro de MAIS.
> 3. Fotos em 50 MP só estariam salvando o RAW, sem o JPG: conferir no aparelho.
> 4. Preview mais para baixo (hoje sobra barra preta grande embaixo), liberando espaço em cima para mais ícones na barra superior.
>
> **31/12, fix346 instalada (CHANGELOG):** feitos e testados os itens 3 e 4, o recorte de focal da ST (10x) e da UW, e o recorte por lente no AEB (testado em 16 mm). **Faltam:** todas as lentes/recortes no 50M; 50 MP na ST; AEB como modo em MAIS. `raw50q` voltou a 4.
>
> **31/12, fix347 instalada:** lentes no 50M FEITO (3x passa a 12M sozinho). 50 MP na tele: sem caminho (o aparelho entrega 12 MP). **Falta:** AEB como modo em MAIS.

> **31/12 (Claude), fix345 FEITA:** ponto 1 da revisão do Gemini aplicado em `FusaoCalc.regioes` (ver CHANGELOG). Ponto 2 não procede; ponto 3 segue aberto (efeito quase nulo).

> **31/12 (Claude), 24M:** o botão só alterna 12M/50M porque a preferência `picture_resolution_24mp` não é 1 no app instalado (padrão de instalação nova = 1). Leitura do código: captura única ampliada, sem fusão (nó AI high res é Dummy); recorte do prédio em 1x sem detalhe a mais que o 12M. **Decisão do Ique (31/12): deixar desligado.** Se for religar: gravar "1" uma vez em `br.clone.Fx.prefs()` (chave `debug.clone.24mp`), e testar RAW, vídeo, frontal e chips de zoom.

> **31/12 (Claude), resultado:** renomear para pacote Samsung não muda o processamento (5 nomes na sonda + cópia completa, ver CHANGELOG). Cópia "Ultra SS teste" desinstalada a pedido do Ique.

- [ ] **31/12 (Claude), pedido do Ique: rever 24/50/200 MP e testar uma cópia do app com pacote Samsung** (com.samsung.*), ao lado do br.camera.ultra. Sem mudar a fonte principal; cópia montada em pasta temporária. Chave: nenhuma nova.

- [ ] **31/12 (Claude), aprovado pelo Ique: 50M a partir do RAW** (RAW10 8160x6120, tag 0x140002 + shootingMode 39 na sessão; o primeiro pedido pode vir com 12 MP). JPG + DNG feitos no app. Chave prevista: debug.clone.raw50. **FEITO na fix344** (ver CHANGELOG). Pendente: Ique conferir a qualidade; baixa luz; 5x sai em 12 MP; vários quadros para reduzir ruído; 200M. Arquivos: br/clone/Fx.java + ganchos em Raw/Quad/Dev/CamDeviceImpl.

- [ ] **31/12 (Claude), pedido do Ique:** (1) tirar o 4x/92 mm (fix342, `Fx.java`; sai `debug.clone.zoom4`); (2) religar 50 e 200 MP no clone (arquivos e chave a definir após o estudo). **Estado 31/12:** fix342 feita; fix343 religa o botão 12M/50M (`debug.clone.altares`), mas o JPEG de 50M não ganha detalhe (ver CHANGELOG). Falta decidir: fazer o 50M a partir do RAW10 8160x6120 (tag 0x140002 + modo 39 na sessão), ou esconder o botão. 200M não aparece no menu. A conferir: com 50M, o toque no 5x gravou o quadro da 0,6x.

- [x] *(fix345: ponto 1 aplicado, 2 não procede, 3 não mudado)* **Revisão do Gemini (resposta_app_16, 30/12):** fix312 em `FusaoCalc.regioes`: ruído de `ri+rr` no termo de textura (L547); mediana sem piso de sinal (L524, pode descartar o fundo parado); `leit` usa só `preto[0]` (L493).

- [x] **Ideia do Ique (via Gemini, aviso 140, 30/12):** passo 4x / 92 mm (recorte da principal) dentro do botão 2x / 46 mm; confirmar se o RAW entrega 4x antes de prometer 12,5 MP no DNG. **31/12: feito na fix338, só JPG/HEIF, pelo recorte da 3x (não da principal); pela principal: testado em 31/12, derruba a câmera e sai menos nítido** (Ique aprovou). Arquivo: `Fx.java` (grupo Fusion do 2x); chave `debug.clone.zoom4`.

- [ ] **30/12, Panorâmica (Ique):** (a) recortes Fusion nela também (`Fx.fusaoAtiva`, chave `debug.clone.panofusao`); (b) estabilizar a traseira sem derrubar a câmera (`Fx.panoFrontAe`, chave de teste `debug.clone.panoeisr` = 0/1/2). Feito antes: fix331 (troca de lente). **fix333:** (a) feito, falta olhar o recorte da ultra e do arquivo salvo; (b) em aberto: modos 1 e 2 derrubam a principal; próxima tentativa = conferir a ótica no pedido e a chave Samsung `swVideoStabilization`. **fix334:** 16/18 mm e ótica no 5x feitos; frontal: chave chega, falta A/B visual do Ique.
- [x] 30/12 fix326: TOM no Macro (prévia e foto), painel livre das barras.
- [x] 30/12 fix322–325, Ique: **TOM em todos os modos**: feito onde a cor chega ao arquivo e à prévia (Foto, Vídeo, Vídeo frontal, Timelapse; Pro e Vídeo Pro já tinham).
- [ ] TOM que falta: Noturno e Panorâmica exigiriam pós-processamento próprio; prévia clara no Vídeo 4K HDR com TOM.
- [ ] 30/12, não comprovado (revisão): com RAW ligado, tocar em outra lente durante a gravação rápida no Foto pode reabrir a sessão sem olhar se está gravando (`Fx.rawZoomTap`/`rawPhysSelect`). Reproduzir com o enquadramento sem gente. 2ª tentativa (30/12): segurar e arrastar o obturador por adb não iniciou gravação; precisa ser com o dedo. fix329: proteção `recBusy` posta em `rawZoomTap`; falta o teste com o dedo.
- [x] 30/12 fix318: revisão de fila/ZSL achou um defeito ("Só JPG" ignorado ao sair durante a junção), corrigido e conferido no aparelho.
- [x] 30/12 fix316, conferida em 35 e 46 mm (Ique: "Pode colocar"): **23/35/46 mm no painel AEB, lente 1x**, gravados no DNG como recorte (DefaultCrop) e focal 35 mm; moldura na prévia. Arquivos: `Bkt.java`, `DngPos.java`, `FusaoPrevia.java`, `testes/RecorteDngTest.java`; chave `debug.clone.bktcorte` (0 esconde).
- 30/12, mapeamento das pendências confirmadas. **Precisam de escolha do Ique:** recorte real no DNG (com RAW ligado o zoom é forçado à lente nativa; onde escolher 35/46 mm? sugestão: 23/35/46 no painel AEB, lente 1x); ZSL no Foto (sem RAW o app já usa o quadro da prévia); TOM (quais modos); opções novas no arrasto. **Precisam de cena:** LOG no Ação/Trava (gravar vídeo sem gente), Noite Max no Foto (escuro). Motion Photo da frontal: corrigido na fix289, falta conferir deitada.
- [x] 30/12 fix315/317, conferido no aparelho: **bracketing solto só no Pro** (no Foto sempre junta o HDR; atalho AEB também no Pro). Arquivos: `Bkt.java`, `BktCalc.java`, `Fx.java`, `Gesto.java`, `BktCalcTest.java`; chave `debug.clone.bktsolto` (1 = como antes).
- [x] 30/12 fix314: das 3 falhas apontadas pelo Gemini no anti-fantasma, a 1 (meio-tom parado descartado em cena com muita sombra) foi reproduzida e corrigida; as 2 outras não vieram da fix312. Resta limite antigo: mudança fraca com ruído alto passa.
- [x] 30/12 fix312: fantasma da mão no HDR; conferida com mão e garrafa em movimento (08h04), sem cópias. O borrão do quadro de referência não é da fusão.
- 30/12 06h05, **ZSL do AEB de dia** (1x, cena parada, 3 disparos por caso): a ZSL está ligada por padrão (`zsl` vazio = 2). Botão livre em 0,27 s sem e 0,25 s com; todos gravados em 1,0-1,3 s sem e 1,4 s com; fusão 2,2-3,0 s sem e 4,4 s com (4 quadros em vez de 3); JPG pronto 6-8 s depois do toque sem e ~10 s com (aquecimento pode pesar). Grão não medido. Com `zslluz=1` os quadros da prévia não entraram. Decidir com o Ique se o padrão vira desligada; de noite (quadros longos) não medido.
- 30/12, Gemini (recado 57, pedido do Ique): itens só de PC. `resposta_app_11..14`: nuvem azul sem patch; moiré com `FusaoJpg.java.proposta_gemini` (falta Claude revisar); rosto mole e referência em 0 EV só análise.
- 30/12, decisão do Ique: **ZSL do AEB fica ligada** (padrão atual, `debug.clone.zsl` vazio). Falta medir de noite. ZSL no modo Foto continua pendente.
- [~] 30/12, **HDR DNG com controles zerados** (pedido do Ique): duas versões do disparo `20261230_HORA` em `05_testes_e_evidencias\mapa_dng_30-12\` (A atual; B `hdrmapa=1`, XMP sem sombras/realces). O DNG Converter não aplica o mapa de ganho na prévia (saiu igual até com o mapa a 0,25), então só o Lightroom decide. Falta o Ique comparar; app não mudou. **08h:** C (curva clara) e D (mais contraste) com curva de perfil, controles em zero; no motor da Adobe a C difere da A em 2 níveis na mediana (8 no p90), mas o prédio distante fica mais pálido (a A age por região).
- 30/12, anti-moiré v2 do Gemini (`conversa_gemini\FusaoJpg.java.proposta_gemini_v2`): sem xadrez em disparo real, mas quase sem efeito nele (0,018% dos pontos; JPG +0,2 s). Não integrado. Falta um disparo de persiana/telhado que mostre o moiré.
- [x] 30/12 fix313: ZSL aceitava quadro da prévia acima do teto analógico (ISO 1599 na frontal) e dispensava os longos. Instalada; falta repetir na frontal no escuro.
- [x] 30/12 fix311: lua do Foto travava/derrubava o driver fora da câmera principal; agora o noturno fica desligado nas outras lentes (7/7 salvas).

- 29/12, Claude: fix292 instalada. Feito: frontal (foto em movimento e DNG), HDR só-JPG, AEB no arrasto do obturador, NR no XMP. Falta: Ique conferir mapa de tons e NR no Lightroom; lâmpada (chave hdrlampada, falta A/B); ZSL no Foto; LOG+Superestável; TOM em todos os modos (perguntar quais); Noite Max em cena escura. | fix293: contraste forte aplicado (chaves hdrsombra/hdrpreto); conferido no HDR das 21:15. fix294: pontos coloridos nas sombras corrigidos (FusaoCalc.leitura); conferido no aparelho (21:25). Pendente: fantasma em movimento (mão) no HDR.
- **Prioridade (Ique, 29/12 à noite): o que depende de pouca luz.** Ordem: (1) Modo Noite RAW (empilhamento com exposições longas, Bayer puro, anti-fantasma); (2) calibrar o ruído do XMP em ISO alto; (3) Noite Max no modo Foto; (4) fantasma em movimento. ZSL de dia fica para quando houver sol.
- Prévia do AEB aberta 12 min (30/12, fix307, USB ligado): temperatura 32,9 -> 35,7 C, ainda subindo ~0,25 C/min no fim; PSS 223-225 MB estável após o 1º minuto; mesmo processo do começo ao fim; 0 quedas. Sem disparo ao final (anel ZSL não conferido por log).
- Teto de ISO analógico informado pelo Android (dumpsys, sem fotos): câmera 0 = 1500 (faixa 12-3200); 2 = 1212; frontais 1/3/4 = 406; demais sensores traseiros = 398 e 226. Explica o sub-ganho: 1500/3200 = 0,47, medido 0,42-0,50. O plano Auto do AEB já respeita o teto (BktCalc/isoAnalogico); só os botões manuais passam dele (no tele, a partir de 400).
- ISO manual alto no RAW (29/12): com ISO x tempo iguais (800 1/23 e 3200 1/92), o DNG de 3200 saiu com 0,42 a 0,50 do brilho do de 800: acima de ~1600 o RAW não recebe o ganho pedido. Pendente decidir: esconder/avisar 1600 e 3200 no painel AEB ou compensar no DNG. Proposta do Gemini (resposta_app_06): gravar NoiseProfile medido no DNG fundido; não implementado (uma cena só).
- Ruído medido 29/12 (1x, 5 quadros iguais, uma cena): sigma em x=0,05, medido/perfil do DNG: ISO 213 0,0032/0,0033; ISO 800 0,0064/0,0042 (S=7,5e-4 O=3,9e-6); ISO 3200 0,0085/0,0068 (S=1,26e-3 O=8,8e-6). Perfil subestima em 800 (1,5x) e 3200 (1,25x). Com 5 quadros fundidos o XMP fica luz 0/cor 15 nos dois casos; num quadro só, ISO 3200 passaria de cor 23/luz 3 para 26/6. Constante 0,004 mantida.
- Rajada AEB 29/12: 5 toques em sequência, 3 disparos aceitos (toque durante captura é ignorado), 3/3 DNG+HDR+JPG gravados em ~17 s, PSS 237 MB, 33,9 C, 0 quedas. Limite de 3 HDR na fila não foi exercitado.
- Medição de 29/12 (5 quadros iguais, 1x, ISO 213, 1/5): ruído real S=1,86e-4 O=7,8e-7 (leitura 0,86 DN); perfil do DNG S=2,18e-4 O=0; sigma em x=0,05: 0,00318 medido x 0,00330 perfil. Com a constante 0,004 do XMP (resposta_app_04) esse ISO fica sem redução de luminância e cor 15; a tabela original previa sigma cerca de 2x maior. Para seguir a intenção dela a constante seria ~0,0023 (não alterado; falta medir ISO 800/3200).
- [x] fix304: sair do modo Macro fechava/quebrava o app (aviso 130).
- [x] fix305: frontal não salvava com o ícone de lua.
- [x] fix296/302: Noite (soma) testada no aparelho; lua visível no Foto.
- PENDENTE: painel AEB abriu uma vez com prévia preta (não reproduzido).
- Aviso 133: brilho da tela baixado para os testes da noite (era 226, automático = 1; devolver quando o Ique voltar).
- [x] fix302 (falta o Ique aprovar): revelação do Noturno muito diferente da foto final, principalmente brilho, também contraste (`Revela.java`, `RevelaCalc.java`; o efeito não usa a matriz de cor do sensor).
- 29/12, Claude, em andamento: opção **Noite** no Passo EV do bracketing (todos os quadros em 0 EV, exposição longa, somados pela fusão). `Bkt.java`, `BktCalc.java`.
- PENDENTE (Ique, 29/12): fantasma em coisa se movendo no HDR (mão sai em cópias sobrepostas; anterior à fix294). Visto com 4 quadros, referência curta; hipótese não confirmada: os dois quadros longos borrados se misturam.
- 29/12, Claude, em andamento: ruído do `_HDR.jpg` (aviso 124): cor forte, luminância leve, bordas preservadas; `FusaoSuave.java`, `FusaoJpg.java`, chave `debug.clone.hdrsuave` (desligada até o Ique comparar). Pronto no PC (FusaoSuaveTest), comparação enviada; Instalado na fix295 (ligado); falta um HDR no aparelho.

- (nada em andamento) ZSL fix286 pronta atrás de `debug.clone.zsl`; falta teste de dia.

- [ ] **Pedidos do Ique (29/12, depois da fix261) — Claude:**
  - [x] **(conferida no aparelho 29/12 16h10; recado 43 ao Gemini: revisão e fusão paralela) 29/12, fix278 (Ique: "Sim, pode começar"):** fila de fundo no bracketing (botão livre ao fim da captura; fusão e JPG em thread própria, até 3 HDR na fila). Arquivos: `Bkt.java`, `BktFila.java` (novo), `testes/BktFilaTest.java`. Volta ao anterior: `debug.clone.bktfila=0`. Ideia do `aviso_app_111` (4º quadro anti-borrão) fica para depois.
- [ ] **29/12, captura quase zero (Ique) — plano (Claude, Gemini e 2 agentes, só leitura).** Ordem: (1) liberar o botão ao fim do burst, com gravação/fusão/JPG numa fila de fundo (um objeto por série, fusão em thread própria, no máximo 2 na fila, contador "processando"); tela presa de ~4,5 s para ~0,8 s (estimado). (2) Fundir as faixas da `FusaoCalc` em paralelo, DNG igual byte a byte. (3) Fundir da memória, sem gravar e reler cópias. (4) Não parar a prévia antes do burst (`stopRepeating`). (5) Por último, ZSL do quadro 0 EV (risco alto). Nada disso implementado.
- [x] **29/12, faixas no DNG HDR: resolvidas na fix279** (Ique conferiu no computador e no celular). Prévia escura na galeria era dos arquivos de teste, sem prévia embutida; DNG do app tem prévia 2040x1530. Prévia do `162451` boa na galeria (Ique, 29/12).
- [ ] **29/12, Gemini:** fusão paralela pronta (`resposta_app_02`: 2,66x no PC, idêntica; falta eu conferir e aplicar). `aviso_app_113/114` trazem ideias atribuídas ao Ique (medir cada etapa, quadros em RAM, Deflate leve, alinhamento SAD/blocos, nativo/GPU depois); confirmar antes de tratar como pedido.
- [~] **29/12, fix280 (instalada): cor do JPG/prévia HDR** (matriz de lâmpada na luz do dia). Falta o Ique aprovar.
- [x] **29/12, halo:** fix281 instalada (opção 2 escolhida pelo Ique).
- [x] **29/12, rosa no ventilador:** fix282 instalada (falta o Ique ver num disparo dele).
- [x] **29/12, fusão paralela (fix283):** 9,4 s contra 15,5 s em série no aparelho.
- [ ] **29/12 (via Gemini, aviso_app_115), teste de campo do Ique:** menu TOM não vale em todos os modos e cobre a barra Pro; LOG no modo Ação/Trava de Horizonte; Noite Max no modo Foto; mais opções no atalho de arrastar o obturador; Motion Photo da frontal salva só a foto.
- [~] **29/12, captura instantânea (ZSL, fix286):** funciona no aparelho, desligada por padrão. Falta: teste de dia; só ligar se poupar tempo sem mais grão.
- [ ] **29/12 (proposta do Gemini, avisos 116/117/119/120), não conferida:** `ProfileGainTableMap` próprio; curva mediana do ProRAW; recorte real antes de gravar o DNG. Esperar o Ique escolher.
- [ ] **29/12 (via Gemini, avisos 121-123), confirmar com o Ique antes:** mapa de tons no DNG + curva ProRAW; Dia ZSL / Noite / Pro num disparo só; salvar só o _HDR.jpg; recorte real em todo o zoom; ZSL também no modo Foto. O aviso 123 pede a trava de ruído ligada; no chat o Ique disse para ver o ruído depois (fix287 está sem a trava).
- [x] **29/12, HDR escuro em 3 quadros (fix285):** brilho da medição. Ique confere sombras no Lightroom (`20261229_HORA_HDR.dng`).
- [ ] **29/12, grão no que se mexe** (referência de −3 EV em 3 quadros): avaliar referência em 0 EV quando o tempo for curto.
- [x] **29/12, sair da tela no meio do disparo (fix284):** agora avisa quantos quadros foram salvos.
- [x] **29/12, franja verde** (fix282; conferir no telhado) na beirada do telhado contra o céu (JPG HDR).
- [x] **29/12, faixas em cena de muito contraste:** disparo 165515 (pico 32) sem faixas no Lightroom do celular (Ique).
- [ ] **29/12, fusão, próximos (Ique: "o de fusão ainda precisa melhorar e muito"):** referência = quadro mais perto de 0 EV (no 7 quadros está em -3,8 EV); rosto mole em movimento; fusão paralela (proposta do Gemini em `conversa_gemini`, refazer sobre a fix279).
- [x] **29/12, revisão do Gemini (resposta_app_01), conferido no aparelho 30/12 (saída no meio do disparo não prende a fila):** `Bkt.fechar()` no meio do disparo pode vazar `PRESOS`/`PENDENTES`; `hiloGrava.quitSafely` pode descartar `soltarLeitor` em exposição longa.
- [x] **29/12 16h30: Assistente desinstalado** (`cmd package uninstall -k --user 0`), com OK do Ique no chat. Volta: instalar `camera_ultra_assistant_v013_fix109.apk`.
- [x] **29/12, fix277 instalada e testada nas 5 lentes (Ique):** (a) quadro mais longo do bracketing com no máximo 0,3 s no automático (ISO no lugar; chave `debug.clone.bktteto` em ms); (b) manchas no rosto em movimento (`FusaoCalc`); (c) plano para acelerar a captura. Arquivos: `BktCalc.java`, `Bkt.java`, `FusaoCalc.java`.
- [ ] **29/12 15h38, teste da fix276 (Ique: 3 quadros -3/0/+3 em todas as lentes; meta: tempo de captura quase 0).** 0,6x, 1x, 3x, 5x e frontal: 15/15 quadros, 5/5 `_HDR.dng`+`.jpg`, 0 quedas. Do toque ao JPG: 4,5 a 5,5 s (captura 1,0 a 1,35; fusão+DNG 2,55 a 3,45; JPG ~0,9). Defeitos no JPG, por ordem: (1) **5x, pessoa em movimento: manchas de borda dura no rosto e cabelo** (anti-movimento, `mudou 2: 7,7%`); (2) contorno azulado em volta de nuvem (tom local); (3) listras esverdeadas em persiana/telhado distante (moiré). Próxima aceleração: linhas da `FusaoCalc.funde` em paralelo.
- [x] **29/12, fix276 (diretriz de cor, confirmada pelo Ique):** realce quase neutro do `_HDR.jpg` sai neutro (nuvem creme) + pequena aceleração da fusão. Arquivos: `FusaoPrevia.java`, `FusaoCalc`/`FusaoDng` (aceleração).
- [x] **29/12, fix275:** "Manter definições > Superestável" não mantinha (o `bootStab` força Suave em toda abertura). Arquivos: `Fx.java`, `EstabAbre.java` (novo). Sem chave `debug.clone.*`: segue a própria opção da tela.
- [x] **29/12, fix274 (pedido do Ique), ver CHANGELOG:** JPG em tamanho cheio junto do _HDR.dng do bracketing. Arquivos: `FusaoJpg.java` (novo), `FusaoPrevia.java`, `FusaoDng.java`, `Bkt.java` (chave `debug.clone.hdrjpg`, 0 = só DNG).
  - [x] **29/12, fix273:** JPG do RAW leva autor e direitos (5 câmeras). Ver CHANGELOG. Bracketing só grava DNG; quadros e _HDR.dng já saem com autoria (conferido).
  - [x] **29/12, fix272:** DNG da 0,6x grava 13 mm em 35 mm (dizia 23). DNG = JPG nas 5 câmeras. Ver CHANGELOG.
  - [x] **29/12 (aviso_app_108):** chaves de HDR do sensor testadas no 4K30: o ganho duplo (IDCG) já está ativo por padrão; as 4 chaves não mudam nada mensurável. Ver CHANGELOG.
  - [x] **29/12, fix270 (Ique: "pode corrigir"):** obturador lento no Vídeo não perde mais o final (digital fora só na sessão; `debug.clone.slowsemestab 0` volta). Feito e testado; ver CHANGELOG. Falta testar 120/240 fps, PRO VÍDEO e super estável.
  - [x] **29/12 11h26 (aviso_app_107), feito (ver CHANGELOG; falta o Lightroom):** com a cena de alto contraste de agora, DNG a 23/35/46 mm (recorte no sensor x ampliação; bordas no Lightroom) e teste do Juntar HDR / Ultra RAW. Sem APK novo.
  - [x] **29/12, fix269 (aviso 58):** VÍDEO pode ir à esquerda de FOTO no editor de modos (conferido no aparelho). Arquivos: `ld/a.smali` (classes4), `Fx.java`. Chave `debug.clone.videomovel` (0 = travado como antes).
  - [x] **29/12 (fix268), conferidos no aparelho:** texto e máscara da Simultânea, Indicadores na barra, Predefinições do Pro, Vibrações (falta nível e QR). Ver CHANGELOG.
  - [x] **29/12, fix268:** Vídeo com obturador lento não fecha mais e o dial termina em 0,5 s; medido nas 5 câmeras. Ver CHANGELOG.
  - [x] (corrigido na fix270) **29/12 (achado):** em obturador lento o vídeo termina antes do áudio (~5 s a 1/4). Causa isolada: estabilização digital (desligada, sai inteiro). Falta corrigir: desligar só a digital acima do tempo do quadro (`Fx.semEstabDigital` + reabrir a sessão), junto com os 2 ajustes da revisão do OpenCode.
  - [ ] **29/12:** `ProfileGainTableMap` gerado no PC, mas o Camera Raw (Photoshop 28.0, por script) não o aplica, nem o das amostras ProRAW. Fica fora do app. Ver estudo, seção 6. Nada mudou no app.
  - [x] **29/12:** `NoiseProfile` medido e teto de altas luzes 128 (fix267); falta conferir no Lightroom e com lâmpada real.
  - [x] **29/12:** anti-fantasma do HDR (fix266); `debug.clone.hdrfantasma=0` desliga. Falta ver com movimento no Lightroom.
  - [x] **29/12:** estudo feito em `ESTUDO_ULTRARAW_PRORAW_MOTIONCAM_2026-12-29.md`; próximo proposto: anti-fantasma (aguarda o Ique).
  - [x] **29/12:** 4 ressalvas do teste de lentes ao vivo resolvidas na fix265.
  - [x] **Simultânea, teste opcional e reversível "mostrar todas as lentes":** só UW + frontal ativas; miniaturas 1x/3x/5x como recortes da UW (com mais nitidez). Ideia dele; vale como configuração desligada por padrão. **fix263:** feito, desligado por padrão; falta o Ique avaliar.
  - Plano (29/12, Claude): LUT = `Fx.corLinha` reabrir sessão (`debug.clone.lutreabre`); microfone = `s9/h1.smali` (receptor do `equals`); HDR = `FusaoCalc` pico, `FusaoDng` prévia+perfil+XMP (`debug.clone.hdrxmp`/`hdrprevia`); lentes = `Fx`, `SimulSeletor`, `UmaTela`, `Ajustes` (`debug.clone.lentesdual`).
  - [x] **Vídeo:** o botão LUT dentro do menu de formatos não ativa o LUT. **fix263:** ligou em LOG no aparelho.
  - [~] **Vídeo:** trocar de microfone na horizontal, depois de ajustar os controles manuais, ainda derruba o app. **fix263:** corrigido; falta testar com o aparelho deitado.
  - [~] **HDR DNG:** 3 quadros funde bem; 5 e 7 ficam estranhos. Prévia com cor/contraste estranhos; Lightroom abre normal, mas sem perfil de cor (usa Adobe Standard). Vir com sombras levantadas e realces recuperados já na prévia. **fix263:** pico, prévia, perfil, XMP e alinhamento; falta o Ique ver no Lightroom.
  - [ ] **Bracketing automático (mão livre):** tempo máximo do quadro mais longo por giroscópio + acelerômetro + velocidade do EV0; mexendo, preferir ISO alto a borrão; parado, ISO baixo sem exagero; no máximo 1 s, salvo escolha manual acima disso. **29/12: feito na fix262** (BktCalc.teto + sensores no Bkt; chave `debug.clone.tetomov` = teto fixo em ms; testes 67/67; no aparelho parado deu 1 s, forçado 30 ms subiu o ISO). Falta teste na mão pelo Ique; a junção HDR ainda não alinha quadros (mão livre pode sair com fantasma).
  - [x] **Estudo:** Apple ProRAW e Motion Cam, para os próximos passos do RAW próprio.

- [x] **Fusão RAW dentro do app (Ique aprovou em 29/12, só tripé) — Claude:** opção "Juntar HDR" (padrão "Não") na tela do bracketing; guarda cópias DNG sem compressão no cache, funde com `FusaoDng` e publica `<série>_HDR.dng` em DCIM/Camera; os originais continuam. Arquivos: `Bkt.java`, `FusaoCalc.java`/`FusaoDng.java` (de `fusao_raw/` para `jv/cam/src/br/clone/`). Chave `debug.clone.juntahdr` (1 força, 0 desliga). **29/12 08h13: fix261 instalada e testada (3/5/7 quadros, 5 lentes, saída do app).** Falta só o Ique avaliar os HDR no Lightroom; alinhamento feito na fix263.

- [ ] **Pendências dos testes do Ique (28/12, testes de 27→28/12 na fix213) — organizadas por modo:**
  - **Gravação Simultânea:**
    - [ ] Seletor de lentes: evitar cartões congelados/sem imagem. Ideia do Ique: manter as 3 traseiras atualizando mais rápido e intercalar a frontal entre os quadros. *(Nota técnica: o limite de 3 fluxos do ISP/HAL é por sessão aberta, não por quadro, então intercalar 3 traseiras + frontal quadro a quadro não funciona sem reabrir sessão; avaliar alternativa dentro dos 3 fluxos simultâneos — ex.: 2 traseiras [0,6× cobrindo recortes de 1×/3×/5× + outra] + frontal, ou abrir a frontal no 3º slot enquanto só 2 traseiras estiverem ativas.)*
    - [~] *(fix215, compilada)* Seletor de lentes: quando nenhuma lente está selecionada, o texto ainda pede para escolher "2 lentes" (corrigido para "Escolha 2 ou 3 lentes"; **conferido 29/12**).
    - [~] *(fix215, compilada)* Cópia em pé ⇄ deitada ("cópia da esquerda"): reforçar a máscara/grade guia de enquadramento em cima da lente que será cortada (`Guias.java`, máscara preta ~80%, `debug.clone.vhmascara`; **conferido na tela 29/12**).
    - [x] *(fix217, conferido no aparelho 28/12)* Padronizar o menu **Formato** da Simultânea igual ao do Vídeo (`noFormato` + `FormatoBotao` + `CAMCORDER_DUAL_RECORDING_RESOLUTION`; toggle HDR/SDR/LOG removido da barra superior, `Cor` dentro do painel).
    - [x] *(fix217/224, conferido no aparelho 28/12)* Ao ativar **LOG** na Simultânea antes de abrir o seletor de lentes, as **3 lentes** continuam disponíveis e selecionáveis (`formato: cor LOG hdr=true log=true` + seletor mostrando `0,6x + 5x + 1x`, `1ª/2ª/3ª`, 0 quedas; na fix213 o bloqueio ocorria na Captura Dupla do Vídeo ou com Frontal ativa).
  - **Modo Macro:**
    - [x] *(fix221, conferido no aparelho 28/12)* Botões de zoom `2.5x`/`3x` ocultos no Macro e substituídos pela régua contínua `− [===o===] +` de `2,0×` a `4,0×` (valor amarelo só enquanto arrasta; `Macro.java`, `debug.clone.macroregua=0` volta; junta com aviso 49).
    - [x] *(fix219/220/221, conferido no aparelho 28/12)* Legenda do modo na barra inferior corrigida para `< MACRO` (em amarelo, aviso 57; `o9/n.smali` + `Fx.modoTituloCmd`) e botão `<` (`Voltar`) saindo limpo para `FOTO` (`o9/h.smali` + `Fx.voltarMacro`).
    - [x] *(fix215/216, conferido no aparelho 28/12)* Ocultar/desabilitar o botão de virar para a câmera frontal dentro do modo Macro (`Macro.java`, `debug.clone.macrofrente`; oculto no Macro e restaurado ao sair).
    - [x] *(fix215/216, conferido no aparelho 28/12)* Estando na câmera frontal (Foto ou Vídeo), ao abrir o `MAIS`, o modo `MACRO` continua visível e abre direto na traseira (`cam=2`, `foco=20.0`, `zoom 2500`).
    - [x] *(fix215/216, conferido no aparelho 28/12)* Removida a mensagem toast desnecessária ao entrar/rolar para o modo Macro (`Fx.java`).
  - **Modo Vídeo:**
    - [x] *(fix215/216, conferido no aparelho 28/12)* Ao entrar no Vídeo, `EXPOSURE_VALUE_MENU` removido na lista e na barra em `modo 1` (`Fx.java`, sem `±` de EV na barra superior).
    - [~] *(fix224, crash corrigido no aparelho 28/12)* Na barra Pro do Vídeo, velocidades de obturador mais lentas que `1/30` (até `1/2 s`, `debug.clone.slowshutter=0` volta) liberadas **apenas em modo manual** (`Fx.proVideoLista`, `je/e.smali`, `ProSliderContainerView.smali`, 0 quedas no índice 20 `1/30`; falta só testar arrastar até `1/8–1/2 s` e gravar).
    - [x] *(fix217/223, conferido no aparelho 28/12)* Na traseira, o botão **TOM** (`Tom da cor`) liberado em `semDim` contra HDR/resolução (`debug.clone.videotomdim=0` volta; conferido abrindo painel `Matiz` na traseira em 4K HDR sem queda).
    - [x] *(fix217, conferido no aparelho 28/12)* Captura dupla (`DUAL_RECORDING_IN_VIDEO_MODE_MENU`) removida da barra superior do Vídeo (`debug.clone.videodupla=1` volta; fica só na Gravação Simultânea dedicada, eliminando também o retorno do toggle HDR/SDR/LOG na barra).
    - [x] *(fix217/224, conferido no aparelho 28/12)* Ao ativar **LOG**, o menu **LUT** (`PREVIEW_LUT_MENU`) sai da barra superior e aparece na linha `Cor` dentro do menu Formato (`debug.clone.lutformato=0` volta; conferido no S25 Ultra: `LOG=[963,855][1171,975]`, `LUT=[1179,855][1387,975]`).
    - [x] *(fix215/224, conferido no aparelho 28/12)* **Pico de foco** no foco manual do Vídeo liberado igual ao Foto (`Fx.picoPossivel`/`pico` em `appMode == 1`; confirmado `monitor: na tela, previa 2560x1440` ao mover foco manual).
    - [ ] Terminar de mover os controles restantes do **Vídeo Pro** para o modo **Vídeo**.
  - **Modo Foto:**
    - [x] *(fix215/216/219, conferido no aparelho 28/12)* Ao sair do Vídeo em `23 mm` e voltar ao Foto, distância focal traseira restaurada (`ZOOM_VALUE=1500`) e botão `1x` com Fusion Cam sincronizado (`zoom_button_text='1.5'`; `Fx.java`, `debug.clone.focalsep`).
    - [x] *(fix218/220, conferido no aparelho 28/12)* Exposições longas no Foto: timer flutuante (`TimerExp.java`, `Expondo X,X s / Y s` + barra amarela, `debug.clone.timerexp`; confirmado `timerexp: iniciado 30000 ms` no logcat).
    - [x] *(fix223, EXIF real conferido no aparelho 28/12)* Exposições longas no Foto **sem RAW**: ao passar de `1 s` na traseira, reabre em sessão padrão (`Caps.plain = true`, `Caps.halPro = 0`), prévia fluida (`66 ms`) sem espera ZSL e retorno automático à sessão normal em `≤ 1 s`/Auto (`Fx.java`, `Caps.smali`, `debug.clone.longasemraw=0` volta). **Medido em `20261228_HORA.heic` (sem RAW): `EXIF ExposureTime = 800/100 (8,0000 s)`, `ISO = 14`, `timerexp: iniciado 8000 ms`, 0 quedas.**
    - [~] *(fix220, conferido no aparelho 28/12)* **ISO manual** no Foto: seletor liberado até `8000` com e sem RAW (`IsoDial.java`, `iso: teto 8000`, `debug.clone.iso8000=0` volta). **Limite do HAL medido:** `CONTROL_POST_RAW_SENSITIVITY_BOOST_RANGE` é `[100, 100]` na câmera `0`, mantendo o EXIF real em manual AE no teto do sensor (`6400` sem RAW / `3200` com RAW).
    - [x] *(fix219, conferido no aparelho 28/12)* Menu **TOM** do modo Pro portado para o modo Foto (`BACK/FRONT_PHOTO_MANUAL_COLOR_TUNE_MENU`, `vc/j.smali` + `Fx.java`, `debug.clone.fototom=0` volta; painel Contraste/Realces/Sombras/Saturação conferido aberto sem queda).
  - **Modo Noturno:**
    - [~] *(fix220/221, instalado)* Câmera frontal liberada para opção `Máximo` nos desvios de `qd/f.smali` (`Fx.noiteMaxFrente`, `debug.clone.noitemaxfrente=0` volta; falta confirmar visualmente em cena escura na frontal).
    - [~] *(fix220/221, instalado)* Criado seletor próprio `NoiteSeletor.java` (pílula segmentada de 1 toque `[ Auto | Máx ]` em vidro escuro + amarelo, `NightSelectTimeIndicator.smali`, `debug.clone.noitesel=0` volta; falta confirmar clique no escuro).
    - [x] *(fix218, conferido no aparelho 28/12)* Barra inferior removida e tudo movido para a barra superior (`Fx.semBarraBaixo` em modo 18, `debug.clone.semrodape=0` volta).
  - **Modo Timelapse:**
    - [x] *(fix219, conferido no aparelho 28/12)* Menu de **Formato e resolução** padronizado igual ao modo Vídeo (`tlMenuPainel` + `painelSimul` + `noFormato` + `FormatoBotao`, `debug.clone.tlformato=0` volta; painel `Formato do vídeo` com `Tamanho` + `Cor` `SDR/HDR/LOG` conferido).
    - [x] *(fix219, conferido no aparelho 28/12)* **Seletor de lentes** padronizado igual ao modo Vídeo (`cd/a.smali` + `Fx.zoomCategoria` `HYPER_LAPSE → LEVEL` + Fusion Cam, `debug.clone.zoompadrao=0` volta; botões `.6 / 1 / 2 / 3 / 5` conferidos).
  - **Modo Panorâmica:**
    - [~] *(fix221/222, medido no aparelho 28/12)* Estabilização da captura (`Fx.panoStabCaps` / `panoFrontAe`, `debug.clone.panoeis=0` volta): `PREVIEW_STABILIZATION` (`eis=2`) aplicado na traseira (`cam=0/2`); na frontal (`cam=1`) Camera2 reporta `eis=0 ois=0` — investigar EIS por software na frontal.
    - [~] *(fix218, compilado/instalado)* Exposição automática contínua liberada durante a captura (`Fx.panoFrontAe` libera `CONTROL_AE_LOCK` quando o usuário não travou manualmente; `debug.clone.panoae=0` volta; falta testar varredura real).
    - [x] *(fix219, conferido no aparelho 28/12)* **Seletor de lentes** padronizado igual ao do modo Vídeo (`cd/a.smali` + `Fx.zoomCategoria` `LENS → LENS_AND_LEVEL`, `ZoomLensListView: initializeButtonListBackground` + 5 lentes conferidas).
    - [x] *(fix218, conferido no aparelho 28/12)* Barra inferior removida e tudo movido para a barra superior (`Fx.semBarraBaixo` em modo 5).
    - [x] *(fix218, conferido no aparelho 28/12)* Guias de enquadramento e botão de guias (`CLONE_GRADE_MENU`) removidos da Panorâmica (`Guias.java` + `Fx.java`, `debug.clone.panograde=1` volta; grade nativa restaurada ao sair).
    - [x] *(fix218, conferido no aparelho 28/12)* Opção de **lanterna** (`BACK_TORCH_MENU`) adicionada na barra superior com estado independente `pano_lanterna` (`Fx.java`).

- [~] **Animações — anotações do Ique (27/12 à noite).**
  - [~] *(fix225–fix228 + medido na fix234, 29/12 03h09)* **A1. Engasgo na câmera ao passar pelos traços brancos grossos da roda de zoom**, em todos os níveis (`y9/g.d(int)` fazia interpolação linear por trechos entre nós do `SparseIntArray`, gerando degrau de velocidade em cada traço grosso; trocado para interpolação geométrica `ZoomCalc.trilho` / `Fx.rodaTrilho`, `debug.clone.zoomgeo=0` volta ao linear; `ZoomCalcTest` `19/19 ok`).
    - **Medição UI (`dumpsys gfxinfo`, arraste constante `420,2292 → 1150,2292`, `1200 ms`, `trilho=1109`, `tela=1440`, Foto traseira, `fix234`):**
      - `zoomgeo=1`, `rodaganho=0` (`0,27×`, `2,852×`): `92` frames, jank `1 (1,09%)`, legacy `5 (5,43%)`, `P50=5 ms`, `P90=8 ms`, `P95=9 ms`, `P99=23 ms`.
      - `zoomgeo=0`, `rodaganho=0` (`0,27×`, `2,852×`): `92` frames, jank `2 (2,17%)`, legacy `4 (4,35%)`, `P50=6 ms`, `P90=8 ms`, `P95=8 ms`, `P99=21 ms`.
      - `zoomgeo=1`, `rodaganho=2.2` (`0,35×`): `93` frames, jank `2 (2,15%)`, legacy `5 (5,38%)`, `P50=6 ms`, `P90=8 ms`, `P95=10 ms`, `P99=21 ms`.
      - `zoomgeo=0`, `rodaganho=2.2` (`0,35×`): `92` frames, jank `2 (2,17%)`, legacy `5 (5,43%)`, `P50=6 ms`, `P90=8 ms`, `P95=10 ms`, `P99=21 ms`.
    - *Obs.:* `gfxinfo` mede apenas os quadros da UI (muito fluidos nos 4 casos); faltam timestamps por quadro da prévia do HAL e valores de zoom passo a passo no logcat durante o arraste (o log atual só registrou `roda zoom: ganho ...` e `roda: fechou ao soltar`).
    - **Atualização `fix235` (29/12 03h14):** `y9/g.c(I)I` (`pos → zoom`) e `y9/g.d(I)I` (`zoom → pos`) agora são inversas geométricas (`ZoomCalc.trilhoInv` + `Fx.rodaTrilhoInv`, `ZoomCalcTest 20/20 ok`). `gfxinfo` pós-fix235 (`geo=1`, `0,27×`): `90` frames, jank `1 (1,11%)`, legacy `5 (5,56%)`, `P50=5 ms`, `P90=9 ms`, `P95=10 ms`, `P99=17 ms`. Falta conferir zoom passo a passo por pixel arrastado no logcat e distribuição de pixels por oitava.

  - fix236 (29/12): causa era o zoom linear dentro de cada trecho da roda; agora é geométrico (0,36 a 0,57% por pixel, medido). Falta o Ique confirmar no dedo; se ainda sentir nos traços, igualar a largura dos trechos, ou é a troca de sensor.

- [~] **56 (engasgo 0,6x -> 5x), medido na fix202:** pular direto não traz a 5x antes (~1,45 s do toque nos dois; o HAL passa pela 1x
  de qualquer jeito, é o sensor ligando). Paradas <= 83 ms. Resta só esconder a troca (crossfade já existe; o passo 0,6x->1x às vezes sai "sem casar").
- [x] **Aviso 70 (fix214/216, conferida no aparelho em 28/12):** uma tela só de ajustes: "Mais ajustes" unido às Configurações nativas (`sc/p1`) por tema, sem linha separada (`umatela: pronta (88 itens, 59 chaves do provider)`, `Mais ajustes` ausente, 0 quedas). Arquivos: `UmaTela.java`, `Ajustes.java`, `sc/p1.smali`, stubs `androidx/preference/*`; backups `.antes_fix214`; chave de volta `debug.clone.umatela=0`. Indicadores e Predefinições do Pro conferidos na `fix268`; **dono autorizou (29/12 15h40) desinstalar `br.camera.ultraassistant` na próxima mudança grande**.
- [x] **Aviso 71 (fix222, conferido no aparelho 28/12):** leve desfoque radial (4 passos concêntricos + `RenderEffect` leve em ~110 ms) na transição entre lentes em `Cruzar.java` (`debug.clone.desfoqueradial=0` volta); trocas `0,6x → 1x → 3x → 5x → 1x` conferidas sem queda; o modo criativo Zoom Burst fica com baixa prioridade (§17).
- [~] **Zoom (avisos 68, 69 e dono na frente, 27/12):** feito e conferido na fix213: barra sem 30x/100x ao lado da 5x; roda sem "X", sem fundo, fechando ao soltar (chaves `debug.clone.rodafundo`, `rodafecha`, `barraextra`). **Falta:** tirar os "níveis" (números) que o dono vê durante a roda — nos testes (arraste nos botões, Foto, traseira) não aparece número; perguntar em que momento aparecem.
- [~] *(fix238–fix252 instalada e testada com `revela=1`; devolver para `0` antes do dono voltar)* Aviso 67 (complementa o 64): Noturno que se revela ao vivo durante a contagem; referência em vídeo enviada pelo dono (ver `aviso_app_67.txt`).
  - **Medido na `fix245–fix252` (29/12, `1x`, `revela=1`, 0 quedas):** `RevelaCalcTest 18/18 ok`; WB `SENSOR_NEUTRAL_COLOR_POINT` (`gR~1,89 gB~2,23`); `cSc=0,980` (`4000/4080`) com escala `min(rawW/actW, rawH/actH)` mesmo com zoom (`fix252`); dupla camada `bmpA`/`bmpB` com troca segura na UI (`fix252`); `revelaganho=1.3f`, compressão soft-knee `>0,8` e `ehUltracurto` pulando `idx=1/2`. Falta conferência visual do dono.
- [~] **Ultra RAW (dono, 29/12 04h19):** formato DNG próprio empilhado em Bayer linear (`Bkt` + `fusao_raw` + `BaselineExposure`).
  - **P0 REAL concluído (29/12 04h42–05h06, `FusaoRawTest 23/23 ok`, sem build):** `5× DNG` reais `1x` sem compressão (`debug.clone.dngcomp=0`, `Passo EV 2`, `125 MB`) fundidos em `2.540 ms` → `05_testes_e_evidencias/ultra_raw_p0_real_5q_final.dng` (`18,4 MB`, float16 + predictor `34894` + Deflate, `BE=+4,06 EV`, pico `16,63×`). **`Adobe DNG Converter.exe` validou (`diff = 0.0`, `4080×3060`).** Clipping `0,395%→0,025%` (`15,8×` menos). Após corrigir `FusaoCalc` (`peso = 1/var` c/ ISO + `mede()` confiando na medida se `IQR <= 0,5 EV`): `BKT5` corrigido automaticamente de `15,99× → 7,14×`; desvio de sombra **`−2,1%`** (`[0,002..0,010]`) e **`−1,4%`** (`[0,010..0,050]`); ruído **`1,33×` / `1,48×` (`med3/medf 1,62×`)** menor (seleção independente por `BKT4/+2EV`).
    - *Achado de bracketing (medido em 1 cena, só `1x`):* `ISO 3406` rendeu `~7×` e não `16×` no RAW (`BktCalc` deveria variar **tempo** ou limitar o ISO).
    - **Aguardando o dono:** abrir `ultra_raw_p0_real_5q_final.dng` no Lightroom.
    - **Meta futura (dono, 29/12 14h44–15h07 — HDR RAW padrão estilo ProRAW):** depois que o bracketing HDR estiver 100% sem erros em todas as lentes e situações, otimizar **captura + fusão** para uso em toda foto: (1) *burst* rápido / buffer circular (estilo ZSL) com `N` quadros adaptativo à cena (`2–3` em cena normal, `5–7` em alto contraste/noite); (2) paralelizar `FusaoCalc`/`FusaoAlinha` por faixas (`BANDA=64`) e avaliar NDK (C++/NEON) ou GPU compute; (3) fusão/gravação totalmente em fila de fundo para liberar o obturador em `< 0,5 s`. **Regra contínua:** incluir pequenas acelerações incrementais nos próximos builds.
    - **Diretriz de cor (dono, 29/12 15h07):** a cor revelada do JPG/prévia embutida **nunca deve soar estranha, artificial ou forçada** — priorizar sempre **tons de pele naturais**, **altas luzes limpas** e **sombras suaves** (lembrar do céu claro demais / verde amarelado visto em `luz_forte_29-12`).
    - **Exposição adaptativa do HDR guiada pelo `EV 0` (dono, 29/12 15h48):** achar o *sweet spot* ruído × *motion blur* × tempo total no quadro `+EV` (sombras):
      - Base: 3 quadros — `EV 0` (âncora `t0/ISO0`), `-EV` (realces: priorizar **tempo** mais curto), `+EV` (sombras: equilibrar tempo × ISO sem passar do teto linear do RAW; lembrar que na `1×` `ISO 3406` rendeu `~7,1×` em vez de `16×`).
      - Sensor/cena: usar **giroscópio** (mão × tripé) + estimativa de movimento da cena em tempo real — parado permite tempo mais longo com ISO menor; com movimento limita o shutter e sobe ISO até o *sweet spot*.
      - Alternativa a testar: **4º quadro `+EV` de segurança** com o **mesmo shutter do `EV 0`** e ISO mais alto, para o anti-fantasma usar se houver *motion blur* no quadro longo.
- [~] *(fix251/fix253/fix254)* **Perfis de tom do Noturno no menu nativo:** `[Padrão | Noite clara | Contrastado | Natural]` (dono aprovou Natural em `20261229_HORA.heic`), tabela única `Tom.curva` compartilhada entre Y final e prévia `Revela`. `debug.clone.noitenitidez` padrão baixado de **`1.2f` → `0.3f`** (`fix253`).
  - **`fix254` (29/12 04h38, `NoiteTomTest 16/16 ok`, 0 quedas):** `Noite clara (1)` `s=0,45 r=-0,20 c=-0,20`; `Natural (3)` `s=0,35 r=-0,18 c=-0,18`. Na mesma cena (`iso=250`, `t=1/60`): `P10` `7→13/14`, `P25` `15→26/29`, `P50` `29→47/52`, `P99` `221→205/203`, `haloOver` `48,55→40,15/39,75`, `σ5` `0,42→0,48/0,47`. **Aguardando o dono:** escolher perfil favorito e confirmar nitidez `0,3`.
  - *(motor próprio P2, `aviso_app_86` / `recado_claude_21`)* Adaptar `N` quadros por perfil no motor próprio (`Noite clara` → mais quadros; `Natural` → médio; `Contrastado` → menos); **não** forçar número de quadros no HAL da Samsung agora.
  - **Etapa 0 medida (`fix237`, 29/12 03h31, `1x`, `SUPER_NIGHT_TRIPOD_MAX` `0x55`, `12` quadros):** anunciado `10741 ms`, real até `onCaptureAvailable` = **`10227 ms`** (`03:31:22.667 → 03:31:32.894`, erro `0,51 s`). Os quadros **`RAW12` (`4000×3000`, `stride=6000`)** chegam **um a um** em `MultiPictureCallback.onPictureTaken`: `req 0` (JPEG) `+1,56 s`, `req 1` `+1,56 s`, `req 2` `+0,52 s`, `req 3` `+0,53 s`, `req 4..10` a cada **`1,06 s`** — **viabiliza os passos #6 e #7**.
- [x] **Vibrações (dono, 27/12 19h53, na frente):** botão geral para desligar todas as vibrações do app e um por tipo
  (troca de lente, roda de zoom, barras Pro, disparo/gravação, avisos e o que mais o app vibrar), em Mais ajustes. Chave `debug.clone.vibra` (fix207/208). Compilada; falta instalar a fix208 e conferir no aparelho (vibração em `dumpsys vibrator_manager`, seção em Mais ajustes).
  - Feito (fix207–210) e conferido 27/12: geral desligado = 0 vibrações; só o tipo "troca de lente" desligado = 0; ligado = 2 em 2 trocas. Falta conferir um a um os outros seis tipos (disparo, gravação, barras, nível, botões, QR).
- [~] **Aviso 65 (27/12 19h44, fila de polimento, complementa o 63):**
  - `[x]` *(fix246, conferido ao vivo)* deslizar para cima/baixo na barra de modos abre/fecha as ferramentas (`ShootingModeListView.dispatchTouchEvent` → `Fx.gestoModoDispatch`, horizontal restaurado `0→1→0`, vertical `dy=±115`).
  - `[x]` *(fix255, conferido traseira + frontal)* botão `"A"` (`left_button`) no slider MF volta para AF sem fechar o slider (`debug.clone.focoauto=1`, `AF centro`, `selected=true`).
  - `[x]` *(fix256, conferido ao vivo)* 2 toques no `FOCUS` em AF alternam `AF centro ↔ AF múltiplo` (`debug.clone.foco2t=1`; `SUPPORT_OBJECT_TRACKING_AF` está `FALSE` em `Fix.smali:593`).
  - `[~]` *(fix257/fix258, instalado e fumaça OK)* "Manter definições" por item em `UmaTela.java` (`debug.clone.manter=1`, `umatela: 101 itens`): 7 chaves nativas Samsung (`keep_camera_mode`, `keep_exposure_value`, `keep_filters` e `keep_super_steady` **testadas** (a última corrigida na fix275); sem teste: selfie e zoom do Retrato; alta resolução sem efeito aparente, a Foto é fixa em 12 MP) + 3 switches locais (`clone_manter_noite`, `clone_manter_raw`, `clone_manter_movimento`, todos padrão **`true`**).
  - `[~]` *(já existia em `Fx.java:7314` / `UmaTela.java:122`)* travar o WB ao gravar (`clone_trava_wb` está `false` nas prefs do aparelho; `travaBranco` respeitou corretamente — aguarda decisão do dono).
  - `[ ]` *(deixado para o dono)* editar os atalhos da barra direto na prévia (`+/-`, repor padrão) — já existe em `Indicadores na barra`.
- [x] **Aviso 66 (27/12 19h45, fix234/fix237):** pílula das lentes por dentro da borda de baixo da prévia (como no iPhone), liberando a faixa de baixo para os modos e controles Pro (`Fx.lentesDentro`, `debug.clone.lentesdentro=1`, conferido traseira + frontal, 0 sobreposição).
- [ ] **Avisos 62 a 64 (dono, 27/12 19h34-19h36), não iniciados:**
  - [x] 62: lente ativa na barra de zoom um pouco maior, com animação (fix210, `debug.clone.lentemaior`, 1,12; a fix202 tinha mexido numa barra escondida). Conferido na tela 27/12.
  - [~] *(em andamento fix225: `Pulso.java`, `Fx.java`, `debug.clone.pulso` / `debug.clone.haptica`)* 63 (aprovados os cinco): vibração leve (`CLOCK_TICK`) em lentes (fix210) e barra Pro (fix225); pulso no botão de disparo (~120 ms) + piscada rápida da prévia (~60 ms) ao fotografar (fix225); falta gaveta recolhível da barra superior, sol com auto-ocultar ~2 s / selo AE-AF, e encaixe do nível em 0°.
  - [~] *(em andamento fix225: `Fx.java`, `UmaTela.java`, `Ajustes.java`, `debug.clone.lua` / `clone_lua`)* 64: noturno automático de volta no modo Foto (ícone de lua com os segundos, usando o motor empilhado; configurável em Fotos > Noturno automático no Foto, padrão ligado).
- [ ] **Avisos 60 e 61 (dono, 27/12 19h27-19h28):**
  - [x] 60: seletor da Simultânea em LISTA ÚNICA (0,6×, 1×, 3×, 5×, Frontal) com selos 1/2/3 na ordem do toque, cartões subindo com
    animação, frontal some com duas traseiras, tocar de novo desmarca. `SimulSeletor.java`, chave `debug.clone.sellista` (fix200/201, conferido em pé; deitado falta ver).
  - [x] 61 *(fix231)*: suavizar as animações da interface (painéis, cartões, menus rápidos), 180–200 ms (`Anim.java`, `PathInterpolator(0.22,0.25,0,1)`, `debug.clone.animsuave=0` desliga).
- [ ] **Avisos 57 a 59 (dono, 27/12 19h17-19h25):**
  - [x] 57: destacar em amarelo (#FFD500) o modo ativo na barra de baixo (FOTO, VÍDEO, MAIS na fix199; título `< NOTURNO` / `< MACRO` / submodos em `o9/n.smali` + `Fx.tituloModo` na fix219, chave `debug.clone.modoamarelo`).
  - [x] 58: permitir pôr Vídeo à esquerda de Foto (fix269, debug.clone.videomovel).
    - Olhado (27/12): a ordem dos modos não está nas preferências simples (`pref_*`); falta achar o gerenciador da lista de modos.
  - [x] 59: seletor da Simultânea esconde (não apaga) as lentes indisponíveis, com animação curta. `SimulSeletor.java`, chave
    `debug.clone.selesconde` (fix198, conferido na fix199).
- [ ] **Avisos 54 a 56 (dono, 27/12 19h13-19h17), não iniciados:**
  - [ ] 54: menus ilegíveis (grades na barra do Foto); "Mais ajustes" (`Ajustes.java`) com texto cinza que parece desativado (fix197); juntar tudo
    numa tela só de ajustes nas Configurações.
  - [~] *(em andamento fix225: `Fx.java`, `debug.clone.macronitidez`)* 55: Macro com nitidez progressiva de 2,5× a 4× na foto (`zoomReforco` em `Fx.java`, sem halo); falta vídeo rápido no Macro (4:3 1080p) segurando o disparo.
  - [ ] 56: ainda há engasgo grande de 0,6× direto para 5× pelo botão: medir no logcat toque, início do Cruzar e 1º quadro da física 7.
    Medido em 27/12 (gravação da tela, 2 rodadas): a prévia para ~120 ms na troca 0,6×→1× e a 5× só assume ~1 s depois (o botão
    faz uma rampa que passa pela 1×; log do Cruzar: "5->7 casado em 963 ms"). Ideia: no toque do botão, ir direto ao zoom final.
- [ ] **Avisos 50 a 53 (dono, 27/12 19h07-19h12), não iniciados:**
  - [x] 50: título "Formato do vídeo" em todos os modos de vídeo; botão da barra em 2 linhas ("4K 30" / "LOG · 16:9", LOG/HDR em destaque). (fix203/204, `debug.clone.formatobotao`, conferido no Vídeo)
    A opção B (moldura da proporção com selo) fica para comparar depois.
  - [ ] 51 (pergunta): guardar EV/foco/exposição por lente no Vídeo; na Simultânea, testar `setPhysicalCameraKey` por lente.
  - [x] 52: seletor de lentes da Simultânea com cara nativa (painel translúcido, pílulas, 3ª lente no mesmo bloco). `SimulSeletor.java`,
    chave `debug.clone.selvidro` (fix195/196, conferido em pé).
  - [ ] 53: etiqueta "Macro" na Galeria (ver código SEF em `Camera_Capture_Mode_Info`; senão EXIF/XMP).
    - Estudado (27/12): a câmera grava o número do modo na tag SEF 0x0C61 (`wc/m.a1`); não há número conhecido para Macro. Precisa de uma foto que a Galeria etiquete como Macro para comparar.
- [x] **Achado 27/12 (em pé, Macro):** a barra "Foco perto" passa por cima do histograma e do rótulo da lente. `Macro.java`,
  chave `debug.clone.macrobarra` (fix194: foi para o rodapé da prévia; conferido em pé).
- [ ] **Aviso 49 (dono, 27/12 19h02; aprovado por ele): barra de zoom visual no Macro** — rótulo feito na fix192
  (`debug.clone.macrorotulo`, `LenteCalc.java`, `LenteInfo.java`); o dono corrigiu o texto (fix193): só o 2× é "RECORTE ÓTICO",
  acima volta "ZOOM DIGITAL" ("RECORTE UW" saiu). Falta a régua. No lugar dos botões numéricos, uma
  régua contínua com "-" e "+" nas pontas (2x a 4x, valor só enquanto arrasta; preferir o trilho nativo); rótulo da lente:
  "MACRO · RECORTE ÓTICO" até 2x e "MACRO · RECORTE UW" acima (`Macro.java`, `LenteCalc.rotulo`).
- [x] **Avisos 46 a 48 (dono, 27/12 18h53-18h56; fix190/191, conferido deitado):** (a) brilho e grade na barra em TODOS os modos (vistos Timelapse,
  Panorâmica, Macro, Noturno, Video Pro); (b) a lanterna do Noturno com o mesmo ícone de lanterna dos outros modos (toggle na barra),
  no lugar do botão com texto. Arquivo: `Fx.java` (`iconesDaBarra`, `naBarra`, `noiteBotao`).
- [~] **fix188 (27/12 noite, aviso 44): brilho e grade na barra de cima tambem na Simultanea e no Noturno** (estavam
  soltos no canto). Arquivo: `Fx.java` (`naBarra`, `iconesDaBarra`); chave `debug.clone.iconesbarra 0` volta.
- [x] **fix186 (27/12 noite): miniatura de lente mais aberta que as duas em uso** (aparecia um quadradinho no meio do
  cartao): mostra a ultima imagem vista daquela lente (so na memoria) ou o desenho da objetiva. Arquivo:
  `SimulSeletor.java` (chave do painel: `debug.clone.simulsel`).
  Conferido em 27/12 à noite (deitado): com 3× + frontal, os cartões 0,6× e 1× mostram a imagem lembrada em tamanho cheio.
- [x] **fix185 (27/12 noite): frontal no Noturno com o mesmo botao de zoom da Foto** (um botao de texto com mm, em vez
  dos dois icones de pessoa). Arquivo: `ed/g.smali` (NightZoomController), usando `Caps.frontCrop/frontKind/frontSet`;
  chave: `debug.clone.*` nao se aplica, desliga pela mesma chave da Foto (`clfrontorig`).
- [ ] **Pedidos do Ique de 27/12 à tarde (fix172; sem o aparelho, testes vão para o roteiro da passagem).** Escritos e compilados; `[~]` = falta ver no aparelho. Arquivos: `Fx.java`, `Simul3.java`, `SimulSeletor.java`, `SimulCalc.java`, `Ajustes.java`, `ZoomView.smali`, `strings.xml` (pt-rBR/pt-rPT). Chaves (0 desliga): `debug.clone.fusaonoite` (1), `frenteantes` (8), `simul3prev` (2), `simulexcl` (3), `simul3sef` (4), `rodaganho`/`rodameio`/`rodafundo` (6), `zoomsuave` (7: 1 = curva geométrica no animador; 2 = força o animador no toque).
  1. [x] Barra de zoom do Noturno igual à do Foto (mm, atalhos e Fusion Cam). Conferido no aparelho em 27/12 à noite (traseira: fix184; frontal: fix185).
  2. [x] Simultânea: prévia também da 3ª lente (três lado a lado, cada uma menor, cabendo no quadro). Se a câmera recusar a saída a mais, a 3ª segue só gravando. Conferido em pé (lado a lado) e deitado (empilhado).
  3. [x] Simultânea: 3ª lente ligada desabilita escolher a frontal; frontal escolhida desabilita a 3ª lente. Conferido nos dois sentidos.
  4. [~] Galeria: a 3ª lente não aparece como gravação dupla; trocar o rótulo para "gravação múltipla". O `_C` recebe o mesmo identificador de grupo do `_A`; o rótulo que a Galeria escreve é dela (não muda). 27/12: gravação de teste saiu com os três arquivos no mesmo identificador de grupo; falta o dono olhar na Galeria (o rótulo dela é do app Galeria).
  5. [x] Respondido: reduz ruído em pouca luz nas fotos de alta resolução (50/200 MP, hoje fora do app). Ganhou essa explicação embaixo da opção. Perguntar ao dono se prefere esconder até 50/200 MP voltarem.
  6. [~] Arco de zoom: ir do início ao fim em um só arraste e arquear mais, como no iPhone ou no ProShot (o do ProShot é quase perfeito; falta velocidade).
  7. [~] Zoom e troca de lentes mais suaves (junta com o aviso 27): só a curva do toque mudou; comparar `zoomsuave` 0, 1 e 2 filmando. Troca de lente (aviso 27) segue aberta.
  - fix175 (engasgos, visto pelo Ique): tirar o ímã do arco (`debug.clone.rodaima`, % do original, padrão 0), uma passada cobrindo 0,6×–100× (`rodaganho`) e arco sem corte (`rodafundo`, `rodasobe`). Arquivos: `ZoomView.smali`, `Fx.java`, `ZoomCalc.java`.
  - fix176 (engasgos): pular o ímã por inteiro (com tamanho zero ainda havia parada de 50 ms), limitar a velocidade do zoom só no arraste muito rápido (`debug.clone.zoomrampa`, 140 = 1,4× por 33 ms; 0 desliga) e crossfade na troca de lente (`debug.clone.crossfade`, ms; 250; 0 desliga; ideia do Ique). Arquivos: `ZoomView.smali`, `v9/i.smali`, `a9/g.smali`, `p8/n1.smali`, `Fx.java`, `ZoomCalc.java`, `Cruzar.java` (novo).
  - fix177 (pedido do Ique sobre o crossfade): alinhar a última imagem da lente anterior com o quadro inicial da lente nova e deslizar até casar ao longo do zoom; `debug.clone.crossfade` (ms do sumiço, 200) e `debug.clone.crossespera` (ms máximo esperando a troca, 350). Arquivos: `Cruzar.java`, `Alinhar.java` (novo, teste `testes/AlinharTest.java`). Junto: a rampa de velocidade cancela com atalho, troca de modo ou de câmera (achado da revisão).
  - fix178 a fix181: o véu passa a usar os dados de cada quadro (lente física e zoom reais), começa a sumir na hora da troca, sem parar o zoom, e encaixa o alinhamento no meio; `debug.clone.crossatraso` (100 ms) compensa o atraso da prévia.
  - [ ] Ideia anotada no aviso 39 (Gemini, atribuída ao Ique): arraste muito rápido (ex.: 0,6x direto a 5x) não deveria acordar 1x e 3x no meio. Caminho sugerido: segurar o zoom da câmera enquanto o dedo voa (80 a 120 ms), escalando a prévia, e mandar direto ao alvo ao desacelerar. Cuidado: esticar a 0,6x até 8x fica muito mole; medir antes. Aviso 40: no mínimo pular a 3x rumo à 5x, deixando a 1x (200 MP, nítida no recorte até ~4x) segurar os ~100 ms. Atenção: quem escolhe a lente física na câmera lógica é o HAL, pelo valor de zoom; pular exige saltar o zoom de uma vez.
  - [ ] Avisos 41 e 42 (Gemini): o alinhamento X/Y com crossfade curto já está feito; falta avaliar começar a animação pela distância de foco
    (`LENS_FOCUS_DISTANCE`) antes do primeiro quadro da lente nova.
  - [ ] Aviso 43 (referência do dono): medir a troca 4,9×→5× da câmera da Samsung e igualar a suavidade.
  8. [~] (fix173; a fix172 não bastou, o app regravava 25 mm ao preparar a prévia) Frontal: abrir já na focal padrão (hoje aparece 25 mm e só depois fecha), como já corrigido na traseira.

- [x] **fix170 e fix171 (27/12, sem o aparelho): motor de fusão RAW (passo 1, tripé)** — módulo novo em `02_codigo_fonte/fusao_raw/` (`FusaoCalc.java`, `FusaoDng.java`) e teste `testes/FusaoRawTest.java`; única mudança no app: membros de `DngPos.java` passam a visíveis no pacote. **Não entra no APK** ainda (chave futura `debug.clone.juntahdr`). Em paralelo: revisão de código das fix164, fix167 e fix169. A revisão achou um defeito na fix167 (zoom lido na gravação, não na foto): consertado na **fix170** (compilada; `Dng.smali`, `DngFocal.java`; chave `debug.clone.dngf35`). A fusão é a **fix171**: testada no PC, fora do APK (ver `02_codigo_fonte/fusao_raw/LEIA.md`).

- [ ] **Ordem de 27/12, 03h05** (Ique: o que só dá no escuro agora, à noite; o resto quando houver luz; preferir o que custa pouco):
  - **Agora, no escuro:** 1) terminar a fix140; 2) Noturno Máximo na 0,6x/3x/5x (comparar o registro da câmera oficial com o nosso; linha "Medido em 26/12"); 3) frontal no escuro: EV com toque, exposição ao abrir, EV abaixo de −0,7; 4) Foto de 1 s sem RAW que demora 5,6 a 13 s; 5) flash frontal (círculo preto maior).
  - **A qualquer hora (só código, barato):** ícones da barra do Vídeo que somem e voltam; disparo silencioso; nomes em mm ou X; 4:3 e 1:1 na Simultânea.
  - **De dia:** Retrato/estúdio; digitalização; prévia × foto em altas luzes; EV das traseiras; desembaçar no zoom; balanço de branco nos extremos; enquadramento automático; números de proporção do Vídeo (precisa girar em pé).

- [x] **fix140 (27/12, instalada): defeitos da revisão das fix137 a fix139 e quadro de lente cortado.** `Simul3.java`: cancelar não publica `_C`; falha ao gravar o temporário não derruba o codificador; codificador morto sai do pedido; falha ao montar guarda o vídeo e tenta de novo (`debug.clone.simul3`). `EvNegativo.java`: larga a exposição manual quando a câmera para de entregar quadros (`debug.clone.evneg`). `LenteInfo.java`: quadro F/mm segue o histograma (`debug.clone.lenteinfo`). Cópias em `smali_patches/*.antes_fix140.java`. Cancelar, falha de junção e EV negativo após sair do app não foram exercitados no aparelho.

- [x] **fix142 (27/12, conferida no escuro): EV negativo da frontal some ao voltar ao app** (defeito criado pela fix140: a medida é descartada na pausa e nunca é refeita com o EV ainda negativo). `EvNegativo.java` (`debug.clone.evneg`): ao voltar, mede com EV 0 por um instante e só então aplica o manual.
- [x] **fix143 (27/12, fazendo; rascunhos do Gemini conferidos antes de aplicar):** `MakerBase`/`Fx` no Noturno (`debug.clone.noitephys`, `debug.clone.noitefirstraw`, desligadas); disparo silencioso (`a8/v.smali`, `debug.clone.mudo`, desligado); círculo preto do flash frontal (`NightScreenFlashView.smali`, `debug.clone.flashfuro`); ícones da barra do Vídeo (`Fx.itensVisiveis`/`barraRefaz`, `debug.clone.barraestavel`). Backups `*.antes_fix143.*`.
- [x] **fix145 (27/12, 05h05, instalada e conferida):** círculo preto no flash de tela da frontal (`debug.clone.flashcirculo`, padrão 3) e, no Noturno, fim da queda do driver ao disparar durante a troca de lente (detalhes no CHANGELOG). Falta só o dono olhar o círculo no aparelho.
- [x] **fix147 (27/12, instalada):** atalhos de zoom da traseira em mm, à escolha (Mais ajustes > Zoom, desligado por padrão). Faltam a régua e a frontal em mm, e as distâncias extras (16, 20, 28, 50, 90…).
- [x] **fix148 (27/12, instalada e conferida):** grade 3×3 na Simultânea e nome certo no aviso de Mais ajustes. O interruptor na linha "Grades e guias" das Configurações é o do app original e ficou (o do topo da lista já saiu); tirar só se o dono pedir.
- [x] **fix157 (27/12 10h20, instalada e conferida):** aviso 11 (lista **Taxa de bits do vídeo** em Mais ajustes > Vídeo: Baixa, Média, Padrão, Alta, Máxima, com Mbps; o interruptor antigo saiu) e aviso 22 ("mm" centralizado). Medido em 4K30: Máxima 140,5 Mbps (alvo 144), Padrão 34 Mbps (tabela HDR econômica, alvo 34,6).
- [ ] **Aviso 21 (27/12 10h08):** perfil "Apple". Feita a versão 1 em LUT: `Download/Apple_S25.cube` no celular (carregar pelo menu de LUTs); cópia e scripts em `05_testes_e_evidencias/perfil_apple/`. Satura 1,35x sem mudar o brilho, mas só 4 pares DNG+JPG do S25 de cenas parecidas: **pedir ao dono mais fotos RAW+JPG variadas** (interior, pele, céu, noite) para refazer antes de virar perfil fixo em `PerfilCor`.
- [x] **fix158 (27/12 10h40, instalada e conferida):** aviso 23a, lente escolhida em amarelo (Foto, RAW e Vídeo Pro; `debug.clone.zoomamarelo=0` volta ao branco).
- [x] **fix160 (27/12 11h05, instalada e conferida no Foto e no Vídeo):** avisos 13 e 24, três ícones na barra superior: brilho máximo, grades e guias (abre a mesma lista), e Controles Pro (mostra/esconde a barra ISO/velocidade/EV/foco/WB; amarelo quando visível; a escolha fica salva). Os botões flutuantes saem quando o ícone está na barra (`debug.clone.iconesbarra=0` volta). Falta conferir na frontal e no Video Pro.
- [x] **fix161 (27/12 11h25, instalada e conferida no Foto e no Vídeo):** avisos 12 e 28, "Fusion Cam" (desligada por padrão; Mais ajustes > Zoom e lentes): tocar de novo no botão escolhido alterna 13/16/18, 23/28/35 e 115/230 mm, some o atalho 10x, e cada lente lembra a focal escolhida. "Distância focal padrão" separada para Foto e Vídeo. `debug.clone.fusao=0`, `debug.clone.zoomabrir=0`. A frontal entra no fix162.
- [ ] **Aviso 34 (27/12 11h26):** o dono vai sair com o celular. Sem o aparelho, adiantar o que der (código, testes em JVM, menus, migração do Assistant, bitrate, LUTs, RAW) e juntar o mínimo de testes pendentes para a volta dele.
- [x] **fix169 (27/12, compilada, FALTA ver na tela):** do aviso 35(1), guias "Cinema 2,39:1" e "Área segura" em Grades e guias (a correção anamórfica não foi feita). **Vista na tela em 29/12.**
- [ ] **Aviso 35 (27/12 11h28), fila de ideias offline:** (1) guias de cinema 2,39:1 e área segura, mais correção anamórfica 1,33/1,55/2,0x (`Guias.java`); (2) obturador a 180° e anti-flicker 50/60 Hz (`Limites.java`); (3) foco A→B suave (`LENS_FOCUS_DISTANCE`); (4) lupa 3x no foco manual e flash piscando no temporizador; (5) LUTs: preservar altas luzes (0,90 a 0,99) e o GainMap do Ultra HDR, e opção "LUT só no visor ou gravada"; (6) DNG: platô das altas luzes (evitar magenta) e lista de AEB no DNG/XMP; (7) telemetria e parada automática (bateria, espaço, temperatura) e aviso de microfone externo; (8) modo sem processamento, controle 2D de tom/calor e "preservar ajustes". Só na fila.
- [x] **fix163 (27/12 11h50, instalada e conferida):** abrindo o app na frontal, a focal padrão da traseira é aplicada quando se vira para ela (35 mm conferido); a focal lembrada da Fusion Cam usa chave nova (os valores dos testes não são herdados).
- [ ] **Aviso 33 (27/12 11h22), ideia futura: "Super Noite" / super-binning de cerca de 3 MP** (referência: `S25U_Lentes_SuperBinning.md`): chave ou modo que entrega cerca de 3 MP, com binning digital 2x2 sobre os quadros ou RAW de 12 MP (cerca de +1 EV de ruído, sem mexer no obturador; empilhamento mais leve em Noturno, Astro e vídeo noturno). Só na fila.
- [ ] **Aviso 30 (27/12 11h16): frontal sem reescala nos recortes** (30/35/50 mm), atrelada ao botão "Otimizar zoom digital" (`digital_zoom_upscale`): conferir se a Samsung já o aplica na frontal; desligado, entregar o recorte na resolução real (cerca de 8,3 MP em 30 mm, 6,1 MP em 35 mm, 3 MP em 50 mm).
- [x] **fix164 (submenu conferido no aparelho em 29/12, na fix268):** aviso 31, submenu "Otimizar zoom digital" em Mais ajustes > Zoom e lentes, com "Reforço no zoom" e "Processamento da câmera no zoom (IA)". `debug.clone.menuzoom=0` volta às chaves soltas. Testar: abrir o submenu, ligar e desligar as duas chaves, voltar.
- [ ] **fix166 (27/12, compilada, FALTA testar):** textos dos menus (janelas com o nome da linha; "Automático"/"Sem limite" no lugar de "Nenhum"; nomes mais claros). Ficou em aberto: rótulo "10x" nos atalhos (o vizinho diz "2x de recorte"), "Pixel adaptável" sem explicação e "Redefinir ajustes avançados" (conferir o alcance antes de renomear).
- [ ] **Recorte sem reescala (avisos 30/32), mapeado em 27/12 (leitura do código):** não é de baixo risco como recurso geral; só como experimento na frontal, modo Foto, um quadro, sem HDR nem foto em movimento. Primeiro passo com o aparelho: `debug.clone.reqlog=2` para ver qual chave leva o zoom da foto (`CONTROL_ZOOM_RATIO`, `SCALER_CROP_REGION` ou `samsung.android.scaler.zoomRatio`), e testar antes o que a Samsung já tem (`digital_zoom_upscale`, `availableCropPictureStreamConfigurations`). Ponto de recorte: YUV antes do JPG (`SecImageCodecNodeBase` -> `Fx.noiteNitidez`), que hoje não muda o tamanho do quadro. Na traseira, pedir o zoom nativo pode perder o ganho de remosaico.
- [ ] **Avisos 31 e 32 (27/12 11h17/11h19): submenu "Otimizar zoom digital"** (na tela única de ajustes): chaves separadas para (1) melhoria de zoom ("Reforço no zoom" `clone_zoomforte` e `digital_zoom_upscale`) e (2) reescala para 12 MP ou recorte na resolução real. Com a reescala desligada na frontal, não fazer ida e volta (HAL estica e o app reduz): capturar 12 MP com zoom 1, medir AE/AF no retângulo do recorte, escalar só a prévia e salvar o recorte 1:1.
- [x] **fix162 (27/12 11h35, instalada e conferida):** aviso 29, Fusion Cam na frontal (um botão que alterna 25, 30 e 35 mm; some o 1,4x) e "Distância focal padrão (Frontal)" (35 mm abriu em 35 mm, sem passar para a traseira). Rótulos em mm também na frontal, conforme o modo de rótulos. `debug.clone.fusao=0`, `debug.clone.zoomabrir=0`.
- [ ] **Aviso 25 (27/12 10h56): vídeo no estilo "Apple".** Há amostras do iPhone (8 clipes Apple Log 4K 10 bits, HEVC e ProRes, e 68 SDR, na pasta do dono, fora do projeto) e LUTs técnicas na pasta de presets dele (Apple Log→Rec.709 e Samsung Log→Rec.709). Em SDR a LUT "Apple" das fotos serve direto; no Samsung Log precisa compor Samsung Log→Rec.709 com ela. Depende do aviso 21 (faltam fotos RAW+JPG variadas do S25). Nada disso vai para o repositório.
- [ ] **Aviso 26 (27/12 10h57): LUTs Samsung→Apple do dono** (DaVinci, 65³, na pasta de presets dele): "Samsung Log to Apple colors" vai direto de Samsung Log para a cor Apple Rec.709; há também "Samsung Log to Apple Log" e os inversos. O dono pode carregar pelo "Carregar LUT"; se a prévia pedir 33³, reamostrar e validar com os clipes Apple Log. Não embutir no APK publicado nem subir ao repositório.
- [ ] **Aviso 27 (27/12 11h01): troca de lente mais fluida** (hoje há engasgo). Avaliar: (1) na câmera lógica, animar o zoom em vez de saltar (~100 a 150 ms) sem reabrir a sessão; (2) no Pro, sessão única com várias saídas físicas, trocando só o alvo do pedido; (3) suavizar a transição de prévia até o 1º quadro do sensor de destino e tirar trabalho da thread principal.
  - Medido em 27/12 11h50 (log e quadros da prévia): o app já anima o zoom (17 a 47 passos em 0,3 a 0,8 s) e **não reabre a sessão**; a prévia não para na troca (maior intervalo entre quadros 83 ms uma vez, 50 a 67 ms nas outras, como sem toque). O engasgo percebido é provavelmente visual (salto de enquadramento e cor entre sensores). Tela gravada em 27/12 12h: nenhum quadro parado; a rampa é contínua, mas rápida e com passos grandes (de 115 mm para aberto em cerca de 0,2 s), e o texto da focal atrasa um quadro. A testar: rampa mais longa e com aceleração suave (duração do zoom em `ZoomView.C1`), para o dono comparar.
- [x] **fix159 (27/12 10h50, instalada e conferida):** aviso 23b, o controle de zoom (ao arrastar sobre os botões) virou um arco com as pontas em degradê; gesto, toque e fechar continuam os do app (`debug.clone.rodazoom=0` volta reto). Falta: rótulo em mm no valor acima do arco (hoje "5.3x") e rótulos nas marcas.
- [ ] **Próximo (depois do fix162):** 1) avisos 30, 31 e 32: submenu "Otimizar zoom digital" e frontal sem reescala; 2) aviso 27: troca de lente mais fluida; 3) menu EXPOSIÇÃO (aviso 07); 4) aviso 21, perfil "Apple" (faltam fotos RAW+JPG variadas). Já feitos desta fila: 23a (fix158), 23b (fix159), 13 (fix160), 12 (fix161).
- [x] **fix156 (27/12 10h, instalada e conferida):** avisos 19 e 20 e o fundo opaco do painel da Simultânea.
- [x] **Aviso 20:** UW, W, T e ST viram distância focal no Foto com RAW, no Vídeo Pro e no Pro, no mesmo formato da barra (`debug.clone.focalpro=0` volta no Pro).
- [x] **Aviso 19:** "mm" pequeno sob o número e a opção **Híbrido** (X na barra; ao tocar, mm por 1,2 s). Mais ajustes > Zoom e lentes > Rótulos da barra de zoom (está em Milímetros, como o Ique usava).
- [x] **Não perturbe ao gravar, conferido (27/12 09h48):** `zen_mode` 0 antes, 3 (só alarmes) gravando, 0 depois.
- [ ] **Aviso 18 (27/12 09h45), decisão do Ique: duas opções de DNG.**
  - [ ] **RAW** (o atual, um quadro, Bayer): gravar o enquadramento do zoom (`DefaultUserCrop` 50945, ou 50719/50720) para abrir já cortado no Lightroom sem perder o sensor. **Medido (27/12) a 35 mm:** o mosaico 4080x3060 já vem cortado pela câmera, com o mesmo campo do JPG; não há resto do sensor no arquivo. Guardar o sensor inteiro exigiria pedir o RAW sem zoom ao HAL (mexe no disparo; o JPG tem de continuar com zoom). **Perguntar ao Ique se vale a pena**; falta medir 46 mm e 3x.
  - [ ] **UltraRAW** (novo, depois): vários quadros → Linear DNG 1.7 com `ProfileGainTableMap` e JPEG XL sem perdas; no zoom, recorte ou super-resolução. Grande (exige NDK para o JXL).
- [x] **fix155 (27/12 09h45, instalada e conferida): aviso 17 + DNG comprimido por padrão** (detalhes no CHANGELOG).
- [x] **Aviso 17 (27/12 09h32), resolvido na fix155:**
  - [x] **Vídeos a mais:** no teste saiu **uma** cópia só; os 4 arquivos eram A, B, **C (3ª lente na 3x)** e a cópia. Agora há trava por nome e cada estado vai para o log. Para 2 + 1, deixar "3ª lente: Não" (**dizer ao Ique**; se ele viu duas cópias `_B_*`, reabrir).
  - [x] **Lente padrão:** o zoom é gravado antes da primeira imagem (136 ms depois de tocar no ícone; era ~0,8 s depois).
  - [x] **Simultânea:** painel maior; a 3ª lente aparece sempre (apagada com a frontal, com o motivo); em pé o rótulo fica em cima e os botões não espremem. Falta: fundo ainda deixa o botão de gravar transparecer (já corrigido no código, entra na próxima); conferir deitado.
- [ ] **Estudos novos (avisos 16 e outro): Photonic Engine e Smart HDR** (`Desktop\Novos estudos`): aproveitável = grão e textura no passo ao vivo da LUT (já listado) e a fusão RAW própria; o app já grava Ultra HDR (mapa de ganho) no JPG.
- [x] **fix154 (27/12, instalada e conferida): aviso 15.** `Mais ajustes` em cartões iguais aos das Configurações, categorias novas (`Zoom e lentes`, `Atalhos de zoom`, `Câmera frontal`…), valor em azul, linha inteira tocável; `debug.clone.cartoes=0` volta. Modo claro não conferido (o aparelho está no escuro).
- [x] **fix153 (27/12, instalada e conferida): DNG sem perdas com 1/4 do tamanho** (25,1 → 6,1 MB em 0,48 s no aparelho; aberto pelo Adobe DNG Converter). Falta: ligar por padrão no próximo build (hoje `debug.clone.dngcomp=1`, ligada até reiniciar o celular) e o Ique abrir um DNG no Lightroom.
- [ ] **Estudos novos do dono (27/12): `Desktop\Novos estudos`, cópia em `apks\estudo\novos_estudos_27dez\`; o dono pediu para guardar tudo. Conferido no aparelho e na web às 09h45.**
  - Fatos do nosso S25 Ultra: RAW público até 12,5 MP (4080×3060; 3x 4000×3000); **não há RAW de 50/200 MP público** (a Samsung anuncia 8160×6120 em ids ocultos, 56/5 e 54/7, não testado; 50 MP + RAW já deu `-38` e travou a abertura); 3x não tem 50 MP. Exposição por quadro na API pública: 1x até 0,255 s (0,6x 0,176; 3x 0,35; 5x 0,27; frontal 0,42); a chave da Samsung anuncia até 30 s (não testado). APV só em software e **máx. 1920×1920**; **não há codificador ProRes**; HEVC Main10 por hardware até 8K30.
  - [ ] **1º passo:** etiquetas dos nossos DNG. **Escritor próprio (`br.clone.Dng`), lido em 27/12:** DNG 1.4, mosaico Bayer 16 bits sem compressão (24–25 MB), com vinhetagem (OpcodeList2) e perfil de ruído, **sem** `ProfileGainTableMap`. Falta ler um DNG do RAW da Foto e um do Noturno (precisa de uma captura com o celular livre e sem ninguém no quadro). Um estudo nosso (26/12, leitura da biblioteca) indica que a fusão da Samsung já escreve o mapa de ganho.
  - [ ] **Compressão sem perdas no `br.clone.Dng` (só Java, sem NDK; fazer antes do JPEG XL):** JPEG sem perdas (`Compression 7`, 2 componentes, preditor 1). **Medido em 4 DNGs nossos: 24–25 MB → 6,6–8 MB.** Conferir bit a bit num decodificador independente e abrir no Lightroom do dono. Ganha muito no AEB (vários DNG por disparo). _(Triagem 27/12: feito na fix153 e ligado na fix155; falta só o dono abrir um DNG no Lightroom.)_
  - [ ] **DNG com mapa de ganho reversível** (tag 52525): viável; o escritor próprio `br.clone.Dng` já grava o mapa de vinhetagem (OpcodeList2). Avaliar também o DNG do Noturno, que já empilha RAW nas 4 traseiras.
  - [ ] **JPEG XL sem perdas no DNG** (52546): viável, exige `libjxl` nativa (NDK no build, hoje só Java); depois do mapa de ganho. Conferir se o Lightroom do dono abre.
  - [ ] **Fusão RAW própria em 12,5 MP** (10 MP na 3x): viável e grande. Opinião: fundir e **gravar em Bayer** (não RGB linear): arquivo ~1/3 e revelação no Lightroom. 50 MP só se os ids ocultos abrirem; 200 MP fora.
  - [ ] **Noturno RAW / astro** (buffer + acumulador na GPU + anti-fantasma, prévia clareando): viável; com 0,25 s por quadro, 10 s são ~40 quadros. O Noturno da Samsung continua padrão.
  - [ ] **APV**: só com `liboapv` (BSD; usar versão com a correção da CVE-2026-0006) via NDK; **medir antes** fps em 4K 10 bits e aquecimento. A saída da câmera é 4:2:0: o 4:2:2 não acrescenta cor, só facilita a edição.
  - [ ] **ProRes**: só embutindo FFmpeg (LGPL); como conversão depois de gravar; prioridade baixa (o HEVC Log 10 bits por hardware já cobre).
- [ ] **Pedidos do dono pelo app do Gemini (27/12, 07h25 a 08h06; lidos e anotados às 08h15; avisos em `05_testes_e_evidencias/conversa_gemini/aviso_app_02..11.txt`):**
  - Rápidos (juntar numa compilação):
    - [x] Borda vermelha de gravação corta nas quinas: arredondar pelo raio da tela e engrossar (`Gravando.java`, `borda`). `fix150`, conferido na tela.
    - [x] Ícone de mão da estabilização um pouco grande na barra: escala ~0,82 a 0,85 (`clone_stab*_selector.xml` e desenhos). `fix150` (83%); ainda um pouco mais largo pelas ondinhas.
    - [x] Botão do olho ("Esconder os controles") não gira deitado e repete o nativo: desligar por padrão (`Esconde.java`, `debug.clone.esconder`). `fix150`.
    - [x] Visor de lente: "ÓTICO NATIVO" no lugar de "ZOOM ÓPTICO"; "RECORTE ÓTICO" sem o P (`LenteCalc.java`). `fix150`.
    - [ ] Testar `debug.clone.mudo`: o dono já deu a permissão de "Não perturbe".
  - Telas e barras:
    - [x] Visor de lente: linha 1 "F1.7 · 23 mm", linha 2 resolução e formato, linha 3 menor com o tipo de zoom (digital em amarelo); opção de esconder ou recolher (`LenteInfo.java`, `LenteCalc.java`). `fix152`: linhas 1 e 3 e interruptor **feitos**; falta só a linha de resolução/formato no Foto ("12 MP · HEIC").
    - [ ] Um único menu EXPOSIÇÃO na barra superior: modos de medição + zebra, cor falsa, histograma e waveform, cada um ligando sozinho (`menu_exposure_monitor.xml`, `Histo`).
      - Mapeado (27/12): `Fx.fotoFerramentas` põe os dois ícones (tirar o de medição); painel nativo `qa/b` (clique `i(int)`), `qa/f` marca um só; o filtro `Monitor`/`MonitorCalc` aplica um efeito por quadro (cor falsa e depois zebra); somar por Java os botões Medição/Histograma/Waveform no painel; a preferência nativa só aceita 0/1/2 (guardar os bits à parte).
    - [x] Tirar os ícones ± e WB da barra de cima no Foto (piscam e deixam buraco; já estão na barra Pro; `Fx.java` perto de `BACK_PHOTO_WHITE_BALANCE_MENU`). `fix151`, conferido.
    - [x] (aviso_app_13, 08h51; feito na fix160) Botões flutuantes de **Brilho máximo** (`Brilho.java`) e **Grades e guias** (`Guias.java` ~l.173) poluem a prévia: virar ícones vetoriais nativos na barra superior (`CLONE_BRILHO_MENU`, `CLONE_GUIAS_MENU`, como `CLONE_STAB_MENU`), nas vagas do `±`/`WB` e do menu EXPOSIÇÃO; sem botão flutuante (`debug.clone.brilhobotao=0`).
    - [x] Lista única de bitrate de vídeo (Baixa, Média, Padrão, Alta, Máxima acima do teto Samsung, com Mbps da resolução atual) no lugar do interruptor de alta taxa (`d9/s.smali`, `d9/k0.smali`, `Fx.vbr`). **Feito na fix157.**
      - Mapeado (27/12): interruptor `key_high_bitrate_video` (`advanced_recording_options_categorized.xml`; não tirar do XML, há quem busque a chave: esconder por Java e forçar 0); valor em `d9/k0` -> `d9/i`/`d9/f` (`h`) e `d9/s` (`Fx.vbr`); hoje o manual é só `vbr=` em `flags.txt`; usar `Ajustes.listaLocal` com `clone_vbr_nivel` (0,5x, 0,75x, 1x, 1,5x, 2x, limitado ao codificador) e conferir o Mbps no arquivo.
  - Maiores:
    - [ ] Vertical + horizontal: gravar 8K numa lente no Vídeo comum e gerar a cópia recortada em 4K; escolher qual fluxo e qual orientação recorta (`Recorte.java`).
    - [ ] Filtros LikeAPro: avaliar os 171 num seletor de tela cheia, por categorias (as pastas dos `.cube`), com miniaturas maiores (`MeusLuts.java`, `Perfis.java`). Seguem só para uso dele, fora do APK publicado.
    - [ ] **fix165 (27/12, compilada, FALTA testar no aparelho):** "Indicadores na barra" (só as chaves que ainda mudam a barra neste mod) e "Predefinições do Pro" (salvar os ajustes atuais do Pro, renomear, apagar) em Mais ajustes > Modos. `debug.clone.indicadores=0` esconde as duas. Testar: ligar e desligar um indicador e ver a barra; salvar uma predefinição, conferir que aparece no botão de predefinições do Pro, renomear e apagar **só a de teste** (não mexer nas que o dono já tem). Depois disso o Assistant pode ser desinstalado (decisão do dono).
    - [ ] Assistant: "Personalizar indicadores" e "Predefinições do Pro" ainda só existem lá; migrar para a câmera (ou o dono abrir mão) antes de desinstalar.
    - [ ] **(Ique, 27/12) Uma tela só de ajustes:** trazer os itens de "Mais ajustes" para dentro das Configurações da câmera, por tema (base: `MENUS_ORGANIZACAO.md` §4.1), sem linha "Mais ajustes". Como fazer: criar as categorias e linhas por Java na tela nativa (sem mexer no XML da Samsung), reaproveitando as chaves e a lógica de `br.clone.Ajustes`; chave de volta `debug.clone.umatela=0`. Fica para o agente de execução.
    - [ ] **(Ique, 27/12) Desinstalar o Assistant se não for mais preciso:** hoje ainda é o único lugar de "Personalizar indicadores" e de criar/apagar predefinições do Pro. **Decidido (Ique, 27/12): trazer as duas para a câmera; o Assistant fica instalado até lá.** Ordem: (1) "Personalizar indicadores" (sub-tela com as chaves `customize_indicators_photo_*` e `_video_*`, ver `INVENTARIO_ASSISTANT.md`); (2) criar/renomear/apagar predefinições do Pro (o mais trabalhoso: provider próprio do Assistant; confirmar o formato de gravação antes e não perder as já salvas); (3) testar a câmera sem depender dele e só então perguntar de novo sobre desinstalar.
  - [x] (aviso_app_12, 08h09) Botão `1x` único como no iPhone: vindo de outra lente vai para a focal padrão; já selecionado, cada toque alterna 23 → 28 → 35 mm (ligar/desligar 1,2x e 1,5x em Mais ajustes > Zoom). Substitui o botão `1.5` (`Fx.rawZoomBtnText`, `ZoomView.C1`). _(Entregue: fix161, Fusion Cam; triagem 27/12.)_
  - Estudo (aviso_app_01, 03h25): mapa de vinhetagem no DNG (`STATISTICS_LENS_SHADING_MAP_MODE`) (o escritor `br.clone.Dng` já grava; conferir no DNG da Foto); controles de `EDGE/NR/TONEMAP` para o Foto.
- [x] **fix149 (27/12, 06h15, fazendo):** exposição congelada depois de mexer no EV (voltar de +2 a 0 ficava claro, com 0.0 na tela). Causa: o vigia `AeVigia` mandava `PRECAPTURE` no meio da mudança e a câmera ficava presa nesse estado. `AeVigia.java` (backup `.antes_fix149.java`), chave `debug.clone.aevigia`. Vale conferir se era isso a exposição "travando/oscilando" da frontal. **Instalada na `fix152`** (8 voltas EV +4 a 0 sem travar).
  - Medido (0 = brilho 113 atrás, 135 na frontal): atrás, voltar de +2 ficava em 164 a 181; corrigido (149c: 111 a 114, 4 voltas). Na frontal, o medidor trava sozinho em "procurando" e o empurrão antigo (PRECAPTURE) piorava (ficava em 191 a 213); trava de exposição e faixa de quadros não destravam; **somar 0,1 EV por 0,3 s destrava (188 -> 128)**. A 149d usa esse empurrão (tipo 5), também com EV diferente de zero, menos com ponto tocado.
  - 149e a 149h (27/12, 07h): o medidor é reiniciado desligando o automático por 0,3 s com a mesma exposição (tipo 8), quando fica "procurando" parado, ou quando o EV muda e a exposição não. Frontal: 9 de 10 voltas certas na 149f. **Não reiniciar a cada ajuste** (149g: laço e automático preso desligado). Se ainda travar, passar o EV por −2 solta.
  - **Frontal, causa e saída (09h):** a trava se reproduz com EV +4 e volta a 0 (fica em 16 ms, ISO 800, ~8x clara, "procurando"). Não soltam: desligar/religar o automático, EV ±1, precapture, trava de AE, manual por 2 s. **Solta: mudar a região de medição** (`aekick` tipo 3); é o 1º empurrão a partir da `152`.
  - Vídeo (07h50): gravando, o vigia não rodava (os quadros passam por `Fx.recResult`, que não o chamava); frontal 100 -> +2 180 -> 0 179. 149j corrige. **Há um vídeo de teste de 5 GB na galeria** (`20261227_HORA.mp4`, gravação longa acidental da frontal): perguntar ao dono antes de apagar. Não ler a tela durante a gravação (o `uiautomator` trava).
- [ ] **Conferência no aparelho das fix117 a fix119 (27/12, 05h40, só leitura):** ok: Configurações por tema; Grades e guias em lista com "Nenhuma" e escolha separada Foto/Vídeo; TOM no Vídeo (indisponível em 4K, abre em 1080p30 SDR; conferir ícones meio cortados ao lado do controle); seletor de formato inteiro; botões não cobrem a barra; seletor de lentes da Simultânea inteiro deitado.
  - [x] *(fix148)* Grade 3x3 na Simultânea.
  - [ ] "Grades e guias" ainda tem interruptor além da lista. _(Triagem 27/12: fix148: o que resta é do app original; tirar só se o dono pedir.)_
  - [ ] "Fotos em movimento" e "Foto em movimento" em dois lugares; "Mais ajustes" com outro visual e seções repetidas; nomes diferentes ("Gravações duplas" x "Modo Gravação dupla"; texto cita "Ícones e modos").
  - [ ] Simultânea: conferir o seletor com 3ª lente "3x" mas só 2 fluxos e título "0,6x + 1x".
- [x] **fix146 (27/12, 05h30, instalada e conferida no escuro):** EV negativo da frontal na Foto escurece a cada passo (`debug.clone.evnegtempo`). Falta o dono conferir com luz boa. A Foto de 1 s sem RAW foi medida: os 4 s depois do disparo são a fila da prévia, sem conserto barato (CHANGELOG, fix145).
- [x] **fix144 (27/12, 04h20, instalada e conferida): Noturno empilhado em todas as lentes traseiras** (detalhes no CHANGELOG). Pendente do dono: ver as imagens em `05_testes_e_evidencias/noturno_comparacao/`; testar `debug.clone.mudo` e `flashfuro` (fix143).
- [x] **ACHADO 27/12 03h35 (fix143 instalada):** `debug.clone.noitefirstraw=2` (+ `noitesimples=0`, `noiteraw=1`, `noiteforca=80`, `noitequadros=11`) fez a 0,6x empilhar: 11 pedidos, 0 recusas, foto salva. `noitephys=1` não adiantou. Falta: conferir lente/cor, ver quais chaves são mesmo necessárias, 3x=6 e 5x=7, e tornar automático (a saída da primeira vaga tem de seguir a lente, senão a 1x quebra: refazer a sessão ao trocar de zoom). **03h40: bastam `noitefirstraw` + `noitesimples=0`; 0,6x (=2), 3x (=6) e 5x (=7) no Máximo: 20 quadros, 0 recusas.** Fazendo a fix144: automático pela lente em uso (`Fx.noteSensor`/`rawPhysList`, chave `debug.clone.noitevaga`). **04h05, comparado com o Noturno da Samsung (mesma posição e valores):** exposição igual nas 4 lentes; 1x e 3x equivalentes; 5x equivalente (a da Samsung também puxa ao verde nesta cena); **0,6x nossa menos nítida** (detalhe 30 x 39) a investigar (foco?). Imagens em `05_testes_e_evidencias/noturno_comparacao/`. Ajuste: a troca de vaga fecha e reabre a câmera (a troca suave deixava a tele sem empilhar da segunda vez).
- [x] **Noturno empilhado fora da 1x (27/12, 03h20, testando):** causa provável achada. A câmera oficial (id 20) marca cada saída RAW com o número do sensor (`option` 0x3a0002 = 58); nós (id 0) marcamos com o id da câmera física (0x20002) enquanto o disparo pede o sensor 58: 10 de 11 quadros recusados e o serviço da câmera cai. Teste: remarcar a saída atrás de `debug.clone.noiteopcao` (desligada), com `noitesimples=0` e `noiteraw=1`.

- [ ] **Pedidos do Ique de 26/12 (noite, celular reconectado):**
  - [x] Menu Formato deitado (a linha Cor sumia na primeira abertura): fix131, conferida (`ha/k0.u0` + `Fx.painelRefeito`).
  - [x] **Aviso de zoom no visor (fix130, conferida):** no zoom nativo de cada lente, "ZOOM ÓPTICO"; recorte de até 2x na 0,6x, 1x e 5x, "RECORTE ÓPTICO"; 1x acima de 2x, 0,6x acima de 2x (dela), 3x em qualquer zoom acima de 3x e 5x acima de 10x (≈230 mm), "ZOOM DIGITAL", dizendo de qual sensor é o recorte. Arquivos: `LenteCalc.java`, `LenteInfo.java`; chave `debug.clone.recorte`.
  - [x] **Modo Macro (fix132, 26/12; menu da frontal corrigido e conferido na fix133; `debug.clone.macrobarra|macrozoom|macromin|macroblur`).** Depois o Ique pediu: só de 2× para cima e só na traseira. Pedido original: lanterna liga/desliga no modo; ícone de flor; nome "Macro" em todos os lugares; tirar desfoque e temperatura; controle deslizante de foco manual; zoom mínimo/padrão 2,5x.
  - [x] **Gravação Simultânea: outras resoluções e taxas (fix134, conferida):** painel Formato do próprio app; 4K 24/30, 1440p 30, 1080p 24/30/60, 720p 30 com duas traseiras; 4K e 1080p a 30 com a frontal. `debug.clone.simulmenu=0` desliga.
    - [ ] Proporções 4:3 e 1:1 na Simultânea: a sessão não monta pelo ajuste do app; fazer junto do recorte próprio (vertical + horizontal).
    - [ ] Vigiar (visto uma vez, sem repetir): prévia preta ao trocar para 720p; intervalo de 1,6 s num clipe 4K HDR.
  - [x] **Gravação Simultânea com 3 lentes (fix135, 27/12, conferida):** linha "3ª lente (até 30 fps)" no seletor de lentes; grava `_C.mp4` sem prévia, com o áudio do `_A`. Em 60 fps ela fica fora (a câmera perde quadros em todas as saídas). `debug.clone.simul3` (0 desliga, 2 força em 60).
    - [ ] Vigiar: áudio do `_C` alinhado por cálculo (erro de até ~0,1 s); clipe longo (mais de 40 s) e aquecimento não medidos.
  - [x] **Uma lente na vertical e outra na horizontal (fix137, 27/12, conferida):** opção "Cópia em pé ⇄ deitada" no seletor de lentes; ao parar, o `_B` ganha uma cópia recortada no outro formato, com linhas na prévia mostrando o corte. `br/clone/Recorte.java`; chave `debug.clone.vh`.
    - [ ] Conferir com o aparelho em pé (`_B_horizontal`) e deitado para o outro lado; clipe de vários minutos (a cópia precisa do app aberto ou vivo em segundo plano).
    - [ ] Se o Ique quiser mais: escolher qual lente vira a cópia, mover o recorte para os lados, e oferecer a mesma cópia no modo Vídeo comum.
  - [x] **Defeito nosso (fix130, visto e corrigido na fix136, 27/12):** com o aparelho deitado, o aviso de zoom saía pela borda de cima da tela e o monitor encostava no botão de brilho.
    - [ ] Conferir em pé e deitado para o outro lado.
  - [x] **Terminar de levar o Vídeo Pro para o modo Vídeo (fix133, 26/12, conferido; `debug.clone.videomanual`).** Barra nativa do Pro (a mesma do FOTO) no Vídeo: ISO, velocidade, EV, foco e WB, também durante a gravação, traseira e frontal. Ficou de fora e pode voltar se o Ique quiser: o "TOM" do Vídeo Pro e a barra acima de 60 fps.

- **20h30 (fix129, revisão antes de instalar) — feito, falta o aparelho:** corrigidos medida por câmera e flash em `EvNegativo.java` (`debug.clone.evneg`) e a detecção de gravação dupla em `LenteCalc.java`/`LenteInfo.java` (`debug.clone.lentedupla`).

- [ ] **Pedidos do Ique de 26/12, 18h10** (o Claude anterior pega a partir das 20h10):
  - [x] **Gravação dupla:** o quadro mostra as duas lentes juntas, sem alternar (conferido 27/12 no Vídeo com janela: "F1.7 23 mm" e "F2.2 25 mm"). Na dupla some a linha do aviso de zoom.
  - [x] **Vídeo, LOG desativa a gravação dupla: limite do gravador duplo da Samsung, conferido em 27/12.** Com `debug.clone.logdupla=1` o botão fica, mas a sessão não monta (prévia presa borrada: "CaptureRequest contains unconfigured Input/Output Surface"). Para LOG com duas lentes, usar a Gravação Simultânea.
  - [x] **EV negativo fraco na frontal (fix138, 27/12, conferido no Foto e no Vídeo):** `debug.clone.evneg` ligado por padrão. Com −4 o brilho medido caiu de 24 para 6 (só pelo automático, 12). No escuro o EV+ não clareia porque o sensor já está no máximo.
    - [ ] Com EV abaixo de −0,7 a exposição fica travada (não acompanha mudança de luz): ver se incomoda.
    - [ ] Comparar o EV das traseiras com luz boa (no escuro só dá para ver pela barra). **Medido em 27/12 (1x, amanhecer), barra em -2/-1/0/+1/+2: brilho médio da prévia 56/87/125/157/179; pela exposição do EXIF, cerca de -2,5/-1,3/0/+0,7/+1,6 pontos.** Escurece um pouco mais do que clareia; a câmera oficial não foi comparada.
  - [x] **Vídeo deitado:** o menu "Formato" mostra a linha SDR/HDR/LOG inteira (conferido 27/12).
  - [x] **Submenus da barra ficavam por baixo do quadro de informações (fix139, 27/12, conferido no Foto e no Vídeo).**
  - [x] **Modo Macro 2x dedicado:** resolvido na fix128 e refeito na fix132 (ver acima).

- [x] *(superado em 27/12: tudo entrou nas versões instaladas)* **PASSADO AO OUTRO AGENTE (26/12 17h25):** ler o bloco "PARA O PRÓXIMO AGENTE" da `PASSAGEM_DE_BASTAO.md`. Fila: instalar a fix121 (autoria em HEIC, `debug.clone.autoria`), conferir no aparelho o que a fix117–fix121 mudaram e depois o seletor de formatos cortado em paisagem. O Claude anterior volta para revisar.

- [x] **fix116 (26/12, conferida): carregar LUTs próprios** (Ique, 26/12): além dos 25, a pessoa escolhe arquivos `.cube` (ou PNG HALD) no celular e remove os que carregou. Arquivos: `CuboArquivo.java`, `LutIndice.java`, `MeusLuts.java`, `ImportaLut.java`, `FaixaLut.java` (novos), `Perfis.java`, `Ajustes.java`, `oa/a.smali`, manifesto. Chave `debug.clone.meuslut` (0 = sem o botão).
  - [x] Carregar pelo "+" no fim da faixa, sem reiniciar o app; miniaturas com o filtro aplicado; número fixo por nome; foto salva igual à prévia.
  - [x] **Remover segurando o próprio LUT** (Ique, 26/12: "o LUT pressionado e segurado é o selecionado para exclusão, sem perguntar uma lista"): segurar e soltar sem mover pergunta se remove aquele; segurar e arrastar continua reordenando. Arquivos: `ma/b.smali`, `FaixaLut.java`, `MeusLuts.java`, `Ajustes.java`.

- [ ] **fix117 (26/12; já instalada, entrou nas versões seguintes; falta conferir os itens):**
  - [x] Deitado, o sol do brilho e o olho sobem para cima da barra manual em vez de cobrir o ISO: `Desvia.java` (novo), `Brilho.java`, `Esconde.java`. Chave `debug.clone.desvia` (0 desliga). Falta conferir no aparelho. **27/12:** deitado, os ícones ficam no alto e não cobrem a barra (conferido).
  - [x] Grades e guias numa lista só, escolha separada para Foto e Vídeo, nível à parte e botão da grade sobre a prévia: `Guias.java`, `Fx.java` (`gradeLer`/`gradePor`). Chave `debug.clone.grade` (0 = tela antiga, sem o botão). Falta conferir no aparelho. **27/12: conferido** (botão, lista, guia desenhada, Foto e Vídeo separados).
  - [ ] Frontal, exposição oscilando: com o ponto tocado, a barra passa a deslocar o ajuste automático (antes o descartava de uma vez); toque novo com a barra ajustada mede o ponto com o alvo deslocado; o modo 104 não volta enquanto a barra está em uso. `ToqueExpo.java`, `Fx.frenteEv`. Chaves `debug.clone.toqueexp` e `debug.clone.frenteev`. ToqueExpoTest 25/25. Falta conferir no aparelho. **27/12:** medido em cena escura: ao abrir, 90% em 1,2 s e estável em 3 s; 20 s sem oscilar no Vídeo; após toque, um ajuste único. Falta com luz boa e com a barra ajustada.
  - [ ] Assistant, pré-requisito (a): sem o pacote dele a câmera não apaga mais os ajustes personalizáveis, e a linha "Abrir o Camera Ultra Assistant" some. `vc/j.smali` (backup `vc_j.smali.antes_fix117.smali`), `Fx.assistente`, `Ajustes.java`. Chave `debug.clone.semassist` (0 = regra antiga). Ainda faltam os itens (b), (c) e (d) abaixo antes de desinstalar.

- [ ] **fix118 em diante (26/12, 16h45 às 20h; Ique: "o que puder pensar, mesmo com o celular ausente, faça"):** uma compilação por grupo; nada vai ao aparelho antes da fix117.
  - [ ] **Tudo abaixo está na fix118** (já instalada, entrou nas versões seguintes; falta conferir no aparelho):
    - Waveform no quadro do histograma (`debug.clone.waveform`). **27/12: aparece.**
    - Menus por tema (`debug.clone.menus`, `MENUS_ORGANIZACAO.md`).
    - Reforço no zoom com desembaçar, só na foto (`debug.clone.zoomforte`); falta calibrar e estudar prévia/vídeo.
    - Foto em movimento: duração e ligada por padrão (`mpdur`, `mppadrao`).
    - Autor e direitos no DNG (`autoria`).
    - Single Take escondido. **27/12: conferido (fora do MAIS).**
  - [ ] **fix119 (já instalada, falta conferir):** guias em cada fluxo na gravação dupla (`guiadupla`), seletor da Simultânea deitado (`simulgiro`), TOM no Vídeo (`videotom`), autoria no JPG (`autoria`; faltam HEIF e bracketing).
  - [x] Perfis do Lightroom (XMP) a partir dos filtros do LikeAPro (fora do APK e do repositório): gerados.

**Pedidos do Ique de 26/12 (tarde), na ordem de execução, depois da fix116:**

- [ ] **Filtros do app LikeAPro para a câmera** (26/12 17h17: 171 `.cube` e 171 perfis XMP gerados, com folha de comparação; falta o Ique escolher quais ficam e testar no Lightroom): converter para `.cube` (pasta de LUTs do Ique) ou XMP (pasta de presets do Lightroom dele). Só para uso dele: não entram no APK nem no repositório público.
- [ ] **Zoom: processamento mais agressivo, com liga/desliga** (Ique, 26/12): quanto maior o zoom, mais forte, e com **desembaçar (defog/dehaze) crescendo junto** para as cores não ficarem lavadas.
- [ ] **Menu de ajustes com inconsistências** (Ique, 26/12): revisar tela por tela e listar o que corrigir.
- [ ] **Desinstalar o Assistant: quase dá** (conferido no código em 26/12, 20h35). Feito: a câmera não depende mais do pacote dele (fix117, `debug.clone.semassist`), a maior parte dos ajustes está em "Mais ajustes" e há exportar/importar. Só nele ainda: **"Personalizar indicadores"** e **criar/apagar predefinições do Pro**. Falta o Ique dizer se usa as duas; se não usa, testar a câmera sem o Assistant e ele decide a desinstalação.
- [x] **Modo Macro dedicado** (fix132): ultrawide com foco manual e lanterna.

- [ ] **Frontal: exposição ainda inconsistente e oscilando**, com engasgos, sobretudo ao usar o EV da barra junto com o toque para focar e arrastar o ajuste fino.
- [x] **Paisagem (aparelho deitado), três defeitos:** (a) o seletor de formatos do Vídeo corta informações; (b) no Foto, os botões de ocultar controles e de brilho máximo ficam por cima da barra de controles (conferido: deitado, o "Esconder os controles" cobre o ISO, e tocar no ISO esconde tudo); (c) na Simultânea, a prévia das lentes quebra. _(Entregue: fix117, fix119, fix122, fix150 e fix160; triagem 27/12.)_
- [ ] **Guias de redes na gravação dupla** (botão da barra superior do modo Vídeo): ainda ficam mal posicionadas, no meio.
- [x] **Grades e guias numa lista só**, com a opção "Nenhuma" e sem o interruptor do topo: poder ligar só a 3×3 ou só a do TikTok (hoje a do TikTok liga a 3×3 junto). Uma escolha para **Foto** e outra para **Vídeo**, e um acesso mais rápido (botão na tela). _(Entregue: fix117 e fix160; triagem 27/12.)_
- [x] **Vídeo: trazer o menu TOM** (hoje só no Vídeo Pro) e a barra de controles para o modo Vídeo; com isso o modo Vídeo Pro fica quase todo dentro do Vídeo. _(Entregue: fix119 e fix133; triagem 27/12.)_
- [ ] **Single Take está quebrado e o Ique não usa:** remapear o lugar dele para outra função, por exemplo gravação **vertical e horizontal ao mesmo tempo** (ver §8).

- [x] **Perfis de cor e LUTs na faixa de filtros** (Ique, 26/12): fix113, fix114 e fix115, conferidas no aparelho (ver CHANGELOG).
  - [x] 6 perfis de cor e 25 LUTs da "Selecao Cinema" (10 recomendados primeiro), com Intensidade, Sombras, Realces, Contraste e Saturação na prévia e no HEIC.
  - [x] LUT e ajustes no DNG (conferido no DNG Converter); filtro não some mais ao trocar de modo ou de câmera.
  - [ ] Falta: abrir um DNG no Lightroom; filtro/LUT no Vídeo (junto do item "LUT como botão").

- [x] **fix112 (26/12, conferida): estilos de foto** (Retrato, Paisagem, Neutro, Fiel, Vivo, Preto e branco) no JPG/HEIC e como perfil no DNG, numa lista em "Mais ajustes" no lugar do interruptor de preto e branco. Arquivos: `PerfilCor.java`, `Ajustes.java`, `testes\\PerfilCorTest.java`. Chaves: `debug.clone.estilo` (0 a 6), `debug.clone.pb`.
  - Junto (pedidos do Ique, 26/12): **grades e guias numa tela só** (a tela de grades da Samsung vira "Grades e guias" e ganha as guias de redes; saem de "Mais ajustes") e, na **Simultânea, uma guia em cada vídeo** (antes caía no meio das duas). Guia também acompanha o aparelho de lado. Arquivos: `Guias.java`, `GuiasCalc.java`, `CompositionGuideLinesActivity.smali`, `res\values*\strings.xml` (Title_guide_lines).

- [x] **fix111 (26/12): Não perturbe ao gravar e acertos da fix110** (ver CHANGELOG). Falta: o Ique liberar o acesso em "Mais ajustes" e conferir o silêncio; restaurar a cópia nova no aparelho.

**Pedidos de 26/12 (manhã), na frente do resto:**
- [x] **Queda no microfone do Vídeo** (fix108). Falta só conferir de ouvido se "traseiro" e "frontal" soam diferentes.
- [x] **EV +/- na frontal no modo Foto** (fix108: o modo 104 ignorava a compensação; `debug.clone.frenteev`).
- [x] **Vídeo, frontal:** toque para expor mais rápido, ~1 s (fix108). Confirmar na mão.
- [x] **Frontal: o -EV não escurece o bastante** (manual e no controle que aparece ao tocar, para baixo). Fazendo agora (fix109, `ToqueExpo.java`): o toque limitava a soma a ±2 EV (a câmera aceita ±4, `samsung.android.control.aeCompensationRange`); o ajuste automático oscilava por ler o brilho antes de o valor novo valer (criado na fix108); parar o automático quando a pessoa mexe no EV. Conferir também quanto o controle do toque alcança no app. **Feito (fix109)**; falta conferir a foto salva e o Ique confirmar na mão.
  - Análise (26/12): o seletor de EV e o controle do toque vão de -2 a +2 cada um; na foto com RAW o app cortava a soma pela metade. fix109: controle do toque em dobro na frontal (`p8/j.smali`, `Fx.toqueDobro`, chave `debug.clone.toquedobro`), sem a metade do RAW na frontal, e o automático some aos poucos quando a pessoa puxa o controle (`ToqueExpo.soma`).
- [x] **Mesma compilação (fix109), consertos pequenos:** (a) comandos de teste da tela `Ocultos` só com `debug.clone.probe=1` (`Ocultos.java`); (b) esconder as opções de 24 MP sem efeito (`Ajustes.java` e o XML do Assistant); (c) EV da barra com só o ISO ou só a velocidade manual passa a mexer no lado automático (`Fx.manualExp`, `Limites.totalComEv`). **Feito (fix109)**; (a)(b)(c) sem conferência no aparelho.
- [x] **Gravação Simultânea, painel de lentes** (Ique, 26/12): miniaturas erradas, troca com muito atraso e nem todas as lentes funcionam (`SimulSeletor.java`, `Fx.java`). **Feito (fix109)**: miniaturas ao vivo pelo recorte da prévia; troca testada nos 10 pares. Falta o Ique dizer se o atraso que ele via acabou.
- Decisões (Ique, 26/12: "decida tudo sem minha intervenção"): 4:5 no Foto recorta só JPG/HEIC, RAW inteiro; 21:9 no Vídeo vale em 1080p se não houver 4K; ícones dos modos de vídeo na ordem do modo Vídeo; Não perturbe: o app abre a tela do sistema para o Ique liberar (não liberar por adb).
- [x] **fix110, desenho sobre o visor e cópia dos ajustes (26/12):** borda ao gravar, tempo restante, guias, aviso "SEM SOM", exportar/restaurar. Testado no aparelho (ver CHANGELOG). Falta: "SEM SOM" com o microfone bloqueado, guias deitado.
- [ ] **Ao abrir o app** a exposição automática demora a responder (depois de em uso fica boa). fix108: medido 1,5 a 2,8 s até o medidor começar a corrigir quando herda exposição errada; empurrões no medidor (gatilho de pré-captura, trava de AE, faixa de fps) não ajudaram e foram desfeitos. Falta: comparar com a oficial em cena **parada** com a luz mudando entre fechar e abrir.

> **Passagem de bastão (25/12): ler [PASSAGEM_DE_BASTAO.md](PASSAGEM_DE_BASTAO.md).** O Ique mandou continuar em 25/12
> (nova sessão), seguindo os próximos passos desse arquivo.

### Ordem sugerida de correção (26/12, sessão de pesquisa; estado lido: fix108 feita, fix109 em andamento)

Sugestão para a sessão que executa. Critério: primeiro o que está quebrado no uso diário, depois segurança, depois o que é pequeno, e só então recursos novos. A lista numerada de 25/12, logo abaixo, tem itens já feitos.

1. **Fechar o que está em andamento:** -EV da frontal (fix109) e exposição lenta ao abrir o app (comparar com a oficial em cena parada).
2. **Conferências rápidas no aparelho, numa sessão só:** zebra e false color deitados, ícone da lanterna, "x" nas lentes, microfone traseiro x frontal, toque na frontal, tempo do Noturno no botão (no escuro), dois botões 1x em 8K.
3. **Noturno em 0,6x, 3x e 5x:** gravar o logcat do Noturno da oficial nessas lentes; decidir entre rajada própria e troca de pacote (`ESTUDO_NOTURNO_2026-12-26.md`).
4. **Retrato:** desfoque na traseira e no vídeo; zoom 1x.
5. **Barra do Vídeo:** ícones que somem, mesma ordem em todos os modos, números da proporção ao girar.
6. **Imagem:** prévia diferente da foto; estabilização acima de 30x.
7. **Segurança:** fechar os comandos de teste da tela `Ocultos` (o APK é público; é pequeno); aviso de áudio mudo; não perturbe ao gravar; exportar e restaurar ajustes.
8. **Consertos pequenos:** opções de 24 MP sem efeito; EV com ISO ou velocidade manual; verde/magenta em todo WB; velocidade acima de 1 s sem RAW; WB da frontal nos extremos.
9. **Digitalização de documentos.**
10. **Perfis de cor e LUTs** (prioridade do Ique), com a LUT como botão.
11. **Menus:** fundir o Assistant e aplicar o padrão de interface para recursos novos.
12. **Creator e foto, os fáceis:** guias sociais, autoria no EXIF, waveform, foto em movimento (duração e silencioso), pasta configurável, tempo restante, borda vermelha.
13. **Pro dentro do Foto:** C1, C2, C3 e a otimização de cena.
14. **Motor de fusão RAW** (tripé, mão, fantasmas) e HDR clássico.
15. **O resto:** pré-gravação, timecode, teleprompter, estrelas, intervalômetro, modos antigos, vídeo duplo, Editor/Galeria, visual Canon.

### Ordem de trabalho (25/12; o Ique deixou por minha conta e pediu os perfis de cor nas prioridades)

1. **(feito) fix86:** voz sem gastar CPU, frases à escolha, Câmera lenta escondida e proteção do modo salvo.
2. **Testes do que já está pronto, sem código (em andamento):** ~~trocar de lente gravando a 120~~ (feito); ~~taxa de bits pelo `flags.txt`~~ (feito); FPS automático no
   escuro (só à noite ou com a lente tapada); ~~zoom 30x e 100x no vídeo~~ (feito); ~~8K com HDR~~ (feito); ~~Timelapse 5x~~ (feito); ~~Simultânea em LOG~~ (feito); limites do Auto com flash; ~~um DNG por lente~~ (feito).
   - **fix87 (feita, instalada em 25/12), pedido do Ique:** o Assistente Ultra passa a se chamar **Camera Ultra Assistant**, com os ícones
     `02_codigo_fonte\icone\Assistente - claro.svg` e `- escuro.svg`. O nome novo também está nas
     Configurações da câmera. O resumo de "Atalhos de zoom" mostra todos os ligados, inclusive os que forem criados depois. Sem chave `debug.clone.*` (só recursos). Backups em `bak\antes_nome_assistant` da árvore de build.
   - **Fundir o Assistant na câmera, para ficar um app só (pedido do Ique, 25/12): dá para fazer.** O Assistant é só tela: os ajustes
     ficam na própria câmera (`CameraSettingProvider`, comandos `get`, `set`, `reset` e os de predefinição Pro). Caminho: tela própria
     em `br.clone.*` (como "Ícones e modos"), aberta pelo item "Camera Ultra Assistant" das Configurações, gravando nas mesmas chaves;
     trocar os 11 pontos da câmera que perguntam se o Assistant está instalado (`w7/h`, `w7/j`, `vc/j`, `ac/a`, `ac/c`, `sc/k`, `sc/p1`,
     `xd/k0`, `Camera`, `CustomIndexablesSearchProvider`, `PackageDataClearedReceiver`). São cerca de 45 opções: ~20 chaves liga/desliga, ~9
     listas e ~16 subtelas (as mais trabalhosas: predefinições Pro, indicadores, lentes anamórficas). Não juntar os dois APKs: os
     recursos e as bibliotecas colidem. Só desinstalar o Assistant depois de tudo conferido e com o OK do Ique.
   - **Pedidos do Ique de 25/12, à noite (testes dele no aparelho): registrados cada um na sua seção, com a marca "Ique, 25/12 noite".**
     Vêm antes dos perfis de cor e da fusão, nesta ordem:
     1. **fix88, consertos rápidos:** LOG e HDR um desliga e religa o outro (§8); abertura e distância focal ao vivo (§10); "x" depois de
        UW/W/T/ST (§1); lanterna amarela (§1); zebra e false color deitados (§1); "1,5x" sem "(35 mm)" (§10).
        **INSTALADA em 25/12 e registrada no CHANGELOG. Falta a fumaça completa (adiada pelo Ique para a próxima fase) e os itens "NÃO verificado".** Arquivos: `Fx.java` (`stab`, `rawZoomBtnText`, `dual3aResult`), `Limites.java`, `Histo.java`, `Monitor.java`;
        `smali_classes2\s9\v.smali` método `n` (o valor 3 = lanterna não contava como ligado); no Assistant, `ZoomShortcutsActivity.smali`.
        Chaves: `debug.clone.loghdr`, `debug.clone.lenteinfo`, `debug.clone.histo` e `debug.clone.monitor` (0 desliga) e `debug.clone.monitorgiro`. Backups em `bak\antes_fix88` da árvore de build.
        Arquivos novos: `LogHdr.java`, `LenteCalc.java`, `LenteInfo.java`.
        **Pedido do Ique (25/12, noite), entra na fix88:** o botão "BKT DNG" passa a se chamar **AEB** e vira atalho nativo da barra de cima
        (com o RAW ligado), em vez do botão solto por cima da prévia. Arquivos: `Fx.java` (`aebNaBarra`, `aebAbrir`, `qsFilter`, `stab`), `Bkt.java` (título), smali `l9\j0`,
        `bc\l`, `ac\i`, ícone e texto novos em `res`. Chave: `debug.clone.bkt` (0 esconde). Backups em `bak\antes_fix88\aeb`.
        **Pedido do Ique (25/12, noite), entra na fix88:** o atalho 1,5x da **frontal** passa a dar **35 mm** (25 e 35 mm). Vira **1,4x**: `Caps.smali` (`frontCrop`,
        `zoomTap`), `re\q.smali` (vídeo) e `Fx.zoom15`. A câmera grava no EXIF da frontal com zoom a conta sobre 23 mm (1,4x sai 32); `Limites.equivalente35`
        corrige para 25 (tela e EXIF). Backups em `bak\antes_fix88\frontal35`.
        **Pedido do Ique (25/12, noite), entra na fix88:** em todo lugar com os botões LOG e HDR, **um botão só que alterna SDR → HDR → LOG**; ocupa um
        espaço e resolve o liga/desliga. Substitui o conserto "um desliga e religa o outro". Arquivos previstos: `Fx.java` (`qsFilter`, `stab`, `logHdr`),
        `LogHdr.java`. Chave: `debug.clone.loghdr` (0 volta aos dois botões). Backups em `bak\antes_fix88\toggle`.
        **Pedido do Ique (25/12, noite), entra na fix88:** o botão do flash está diferente entre os modos: na Gravação simultânea ainda aparece desligado,
        automático e ligado. Nos **modos de vídeo** deve ter só **desligado (ícone de lanterna apagada)** e **lanterna**. Conferir em todos os modos de vídeo
        (Vídeo, Vídeo Pro, Simultânea, Timelapse, Câmera lenta), traseira e frontal. Arquivos: `Fx.java`, `bc\l` (ícones), `d8\r`, `l9\j0`, `ac\i`. Como só há duas opções, **um toque liga e outro
        desliga, sem abrir submenu** (Ique, 25/12 noite; `Fx.lanternaToque`). Chave: `debug.clone.torchauto` (1 traz o automático e o submenu de volta).
        Backups em `bak\antes_fix88\toggle`.
        **Pedido do Ique (25/12, noite), entra na fix88:** tirar o **pontinho separador** da barra de cima em todos os modos. Só `s9\v` (método `h`) insere o
        item `QUICK_SETTING_INDICATOR_DIVIDER`. Arquivos: `s9\v`, `Fx.java` (`semPonto`). Chave: `debug.clone.ponto` (1 traz de volta). Backups em `bak\antes_fix88\ponto`.
     **Ordem nova do Ique (25/12, depois da fix88; vale sobre a numeração abaixo):** (a) menu "Formato" com as informações no visor; (b) LOG no Timelapse;
     (c) unir os menus do Assistant na câmera ([MENU_UNIFICADO.md](MENU_UNIFICADO.md)). Depois: Exposição, Botão de disparo, resto do Vídeo e perfis de cor.
     - **(a) e (b) feitos: fix89 instalada em 26/12** (CHANGELOG). Menu "Formato" com a linha Cor, visor do Vídeo (formato, lente, histograma, áudio) e LOG no
       Timelapse. Chaves: `debug.clone.formato`, `.visor`, `.visoraudio`, `.logtl`, `.full`. Fumaça do Foto completa. Sobrou de (a):
       21:9 e 4:5 (resolução própria), unir os dois botões do Vídeo Pro, ícones da estabilização, ordem fixa da barra, visor deitado e durante a gravação.
     - **(c), primeira etapa feita: fix90 instalada em 26/12.** O item "Camera Ultra Assistant" das Configurações abre a tela própria "Mais ajustes"
       (`br.clone.Ajustes`; chave `debug.clone.menuunico`). Falta: trazer as subtelas (predefinições Pro, indicadores, velocidade do AF, intensidade do pico,
       restaurar), juntar no mesmo menu as Configurações da própria câmera e, só então, pensar em aposentar o Assistant (com OK do Ique).
     - **Próximo:** Exposição, Botão de disparo, resto do Vídeo e perfis de cor.
     - **fix91 (26/12): registro da exposição ao abrir** instalado (§1). Toque na frontal do Vídeo: igual à oficial à noite; repetir de dia.
     - **fix92 (26/12): Botão de disparo** instalado: ação por direção (inclusive para baixo) e animação consertada (CHANGELOG).
     - **Próximo:** resto do Vídeo (barra de baixo, Captura 3D, estabilização acima de 30x, lentes da Simultânea), depois perfis de cor.
     - **fix93 (26/12): balanço de branco travado ao gravar** instalado (§7).
     - **fix95 (26/12, feita e com fumaça completa):** (1) Vídeo, Vídeo Pro e Timelapse sem a barra de baixo, controles na de cima (`debug.clone.semrodape`); (2) "Captura 3D" some, porque quebra a câmera (`debug.clone.cap3d 1` devolve); (3) ícones novos de estabilização: mão com ondas no nível 1 e mão cortada no desligado; (4) menu de microfone do Video Pro na barra do Vídeo (`debug.clone.audiomenu`). Arquivos: `Fx.java`, `e5/g.smali`, `res/drawable/clone_*stab*`. Backups em `bak\antes_fix95` e `smali_patches`.
     - **fix96 (26/12, feita e com fumaça completa):** painel novo das lentes da Gravação Simultânea, embaixo da tela, com imagem das lentes (`SimulSeletor.java`, novo; `Fx.java`). `debug.clone.simulsel 0` volta ao diálogo antigo. Backup em `java_antes\Fx.java.antes_fix96.java`.
     - **fix97 (26/12, feita e com fumaça completa):** perfil preto e branco na foto, JPG e DNG (`PerfilCor.java`, novo; `Fx.java`, `Ajustes.java`, `Dng$Ifd.smali`). Desligado por padrão: chave em "Mais ajustes" ou `debug.clone.pb 1`; força da curva `debug.clone.pbcontraste`. Backups `antes_fix97`.
     - **fix98 (26/12, feita e com fumaça completa):** preto e branco no vídeo (matriz de cor; `debug.clone.videopb`, limite `debug.clone.videopbfps` = 120) e **correção de queda desde a fix95**: a câmera regrava os interruptores como texto (ler sempre por `Pref.java`, nunca `getBoolean` direto). Medido: efeito MONO ignorado; curva de tom grava preto. Assistant sem mudança.
     - **fix99 (26/12, feita e com fumaça completa):** o foco manual do Foto **não movia a lente** e agora move (dioptrias; `debug.clone.focodist 0` volta); pico de foco desenhado pelo app no Foto e no Vídeo Pro (`debug.clone.pico 0` desliga, `.picolim` limiar). `Fx.java`, `Monitor.java`, `MonitorCalc.java`, `Limites.java`.
     - **fix100 (26/12, feita e com fumaça completa):** aviso "RECORTE 1x" (`debug.clone.recorte` 0 desliga, 2 força); Vídeo Pro com foco manual salvo não desliga mais o motor da câmera (`p8/p.smali`, `x8/a.smali`; `debug.clone.picosec`, `.surfok`); foto em movimento num toque e gravando já na primeira foto depois de religar (`Fx.movimentoToque`; `debug.clone.movauto` 1 devolve o menu). Detalhes no CHANGELOG.
     - **fix101 (26/12, feita e com fumaça completa):** botão de brilho máximo da tela, refeito do zero (`Brilho.java`; `debug.clone.brilhobotao` 0 esconde). Desligado por padrão; também em "Mais ajustes".
     - **fix102 (26/12, feita):** botão que esconde os controles e deixa só o disparo, lembrando o estado (`Esconde.java`, novo; `Histo.java`; `debug.clone.esconder` 0 desliga). Backups `antes_fix102`.
     - **fix103 (26/12, feita):** correções da revisão no botão de esconder (toque em controle invisível, clarão de tela e guia da panorâmica preservados, faixa morta no zoom). `Esconde.java`; backup `antes_fix103`.
     - **fix104 (26/12, feita):** olho do Bixby no MAIS vira atalho das Configurações e a engrenagem de cima sai (`Fx.java`, `ha/x.smali`, layout do MAIS; `debug.clone.olhoajustes` 0 volta ao Bixby); tom de selfie removido (`sd/n.smali`, `Ocultos.java`, texto do Assistant). Backups `antes_fix104`.
     - **fix105 (26/12, feita):** o botão do MAIS passa a aparecer mesmo sem o Bixby Vision; engrenagem de cima mantida na Pasta Segura e em aparelho gerenciado (achado em revisão). `Fx.java`, `ha/c.smali`. Backups `antes_fix105`.
     - **fix106 (26/12, feita):** "Zoom ao abrir (Foto)" em Mais ajustes, desligado por padrão (`Fx.java`, `Ajustes.java`; `debug.clone.zoomabrir` 0 desliga). Backups `antes_fix106`.
     - **fix107 (26/12, feita):** HEIC em todas as fotos sem RAW: ligado por padrão (uma vez) e liberado no Noturno (`Fx.java`, `vc/r.smali`, `x8/g.smali`; `debug.clone.heicnoite` 0 desliga o Noturno). Backups `antes_fix107`.
     - **fix108 (26/12):** buffer RAW do sensor certo (`debug.clone.noiteraw` 1 + `debug.clone.noitesimples` 0): sem SIGSEGV, mas o hardware recusa todos os quadros em 0,6x/3x/5x (hipótese H1 do estudo resolve a queda, não a captura). Fica desligado. Próximo caminho: rajada própria (Plano B do estudo) ou H2, que troca o nome do pacote (só com OK do Ique). Tempo real no botão ligado em `qd/f`: **conferir no escuro**.
- **fix94 (26/12, feito e com fumaça completa): toque para expor na frontal e vigia da exposição presa.** Frontal obedece o ponto em Foto e Vídeo, inclusive gravando (`debug.clone.toqueexp 0` desliga). A vigia da exposição presa (`debug.clone.aevigia 0` desliga) **ainda não foi vista agindo num caso preso**: se o Ique vir a imagem presa escura, ler `ae_abertura.txt` e o logcat `CloneFix` atrás de "aevigia". Detalhes no CHANGELOG.
       1/60 com ISO 8000 (o certo é 1/15), o medidor "procurando" sem mudar, até um toque. Nas 77 aberturas do registro, só a das 03:27:09 ficou presa
       (mesmo padrão). Arquivos: `AeVigia.java` (novo), `Fx.java`. Chaves: `debug.clone.aevigia` (0 desliga), `debug.clone.aekick` (teste). Backups em `bak\antes_fix94`.
     - **Pedidos do Ique de 26/12 (madrugada):** 29 itens registrados nos §1, 7, 8, 9, 10 e 11, com a marca "26/12". Entram depois de (a), (b) e (c); proporções, ícones da
       estabilização e ordem da barra entram já no "Formato" por mexerem nos mesmos arquivos.
     2. **Exposição:** 4 s para acertar ao abrir (§1); toque no Vídeo frontal (§1) junto de "Tocar AF/AE no Vídeo" (§7); Noturno Máx e tempos do
        Noturno (§5).
     3. **Botão de disparo:** animação e ações à escolha (§10).
     4. **Vídeo:** menu único "Formato" e informações no visor (§7); barra de baixo some (§7); Captura 3D (§1 e §10); estabilização do zoom acima de 30x (§9); seletor de lentes da Simultânea (§8).
     5. **Menus do Assistant:** juntar, tirar, acrescentar (§3 e §10); depois a fusão, com o desenho de [MENU_UNIFICADO.md](MENU_UNIFICADO.md).
   - [~] **Limpeza do projeto** (Ique, 25/12 noite): 135 APKs antigos (9,3 GB) saíram de `04_apks_e_chave` para a Lixeira do Windows em 25/12; ficaram 11.
     Manter: fix88, fix87, fix86, fix82 (base do zip), Assistant fix87 e fix88, `estavel_sq1088`, a chave e os `.txt`. No `E:` não se apaga: mover.
     - [x] (feito em 25/12: `arvore_build_fix88_2026-12-25.zip`, sem a pasta `bak`) Antes de limpar o resto, gerar zip novo da árvore de build (`ultra_src`, `uast_src`, `jv\cam` e `bak`, sem `build\` e `jv\out`): o único é o da
       fix82. Atualizar o roteiro da PASSAGEM, incluindo `build_ultra.ps1 -So uast`.
     - [ ] Mover o `Fx.java` velho e os `.antes_*` soltos de `02_codigo_fonte\jv` para `java_antes`; conferir os nomes usados pelo `publicar.ps1`.
     - [ ] 19 classes `br.clone` só existem em smali (Bokeh, Caps, Dbg, Depth, Dev, Dfocus, Dng, Fix, Lab, Lut, Mods, Motion, Pcore, ProBar, Quad, Raw,
       Refocus, Stereo, Tune): guardar o smali delas no projeto.
3. **Perfis de cor (prioridade do Ique):** (roteiro em `guias_tecnicos\ROTEIRO_PERFIS_DE_COR.md`; passos 1 e 2 feitos na fix97: preto e branco em JPG e DNG. o DNG em preto e branco foi conferido pelo Ique no Lightroom em 26/12; o preto e branco no vídeo saiu na fix98; faltam a prévia da foto, mais perfis e juntar os dois interruptores num seletor de perfil) um perfil (preto e branco) no JPG e no RAW, para provar que combinam no Lightroom;
   medir se a curva de tom e a matriz valem no vídeo gravando; LOG com cópia já com o LUT aplicado (SDR ou HDR), LUT próprio e embutidos;
   depois os seis estilos.
4. **Fundir o Assistant na câmera**, com o desenho de [MENU_UNIFICADO.md](MENU_UNIFICADO.md). Vem antes dos perfis de cor (respondido em 25/12, §15).
5. **Defeitos abertos do §1:** Retrato, digitalização de documentos, prévia diferente da foto.
6. **Foto manual:** velocidade acima de 1 s sem RAW (ligar o RAW com aviso na traseira, parar em 1 s na frontal); balanço de branco
   da frontal nos extremos.
7. **Vídeo, o que falta pouco:** travar o balanço de branco gravando; tela de taxa de bits; FPS automático.
8. **Tela:** círculo preto no flash frontal, botão de brilho máximo, grades extras.
9. **Sessão de testes com o Ique** (girar, andar, varrer, folha impressa, algo distante) e conserto do que ela apontar.
10. **Barras, modos e zoom:** gerenciador de modos, Timelapse, esconder controles gravando, nomes em mm ou X (lente ao abrir: feito na fix106).
11. Panorâmica, pastas, controles manuais no Vídeo, menu de áudio.
12. **Enquadramento automático próprio** com LOG e HDR em todas as lentes (antes, medir se a câmera aceita mover o recorte).
13. **Motor próprio de fusão RAW:** bracketing, HDR com RAW, HDR nativo no JPG com RAW (§4), Noturno com RAW, astrofotografia.
14. Gravação dupla, pesquisa e modos novos; visual Canon aos poucos.

- [x] **Comando de voz sem gastar CPU** (**fix86**, instalada em 25/12): o app ouve com um detector próprio e só manda ao
  reconhecedor do Google o trecho curto que parece comando. Reconhecedor de 38% para 0% de um núcleo em silêncio. Detalhes,
  chaves e backups no CHANGELOG.
  - [x] (26/12: "capturar" deu certo no último teste dele) O Ique confirma no uso, falando ("capturar" é a que ele mais usa). "Xis" curto passa perto do limite do detector.
- [x] **Frases de voz à escolha** (fix86): dois campos em "Ícones e modos" (foto e vídeo), separadas por vírgula. Testado com "olha
  o passarinho" (foto) e "valendo" (vídeo).
- [x] **Esconder a Câmera lenta** (fix86): escondida por padrão; a chave "Modo Câmera lenta" em "Ícones e modos" traz de volta.
  Corrigido junto: o app não abria quando o modo salvo estava escondido.
  - [x] O Ique confirmou (26/12): fica escondida e opcional, porque é redundante.
- [ ] **Conferir na câmera oficial os itens pendentes** (pedido do Ique, 25/12; só olhar). Visto até agora:
  - Vídeo: no topo Flash, Superestável, Tamanho, Exposição, HDR e Log; no painel rápido, Proporção e Gravações duplas. Não tem
    ISO, velocidade, foco nem WB no Vídeo comum: isso só existe no Vídeo Pro.
  - Opções de áudio ficam nas Configurações, assim como "FPS automático" (30 e 60 fps) e "Salvar em arquivos separados".
  - Timelapse: Flash, Exposição, Velocidade e HDR; zooms 0,6/1/2/3/5. Sem Log, como o nosso hoje.
  - Retrato: Iluminação, Efeitos, zooms 1/2/3/5. Vídeo retrato: Tamanho, HDR, Efeitos, zooms 1/2. Panorâmica: só 0,6x e 1x, sem
    frontal.
  - Falta: Noturno, Gravação dupla e digitalização de documentos.
  - Ver se o Pro da oficial ficou com foco ou EV manual dos testes de 23/12 e avisar o Ique.


- [x] **ISO manual na foto e topo de cada lente no seletor = o que ela realmente aplica** (pedidos do Ique, 24/12).
  - O seletor não fecha mais o app no topo (fix57, conferido nas quatro traseiras e na frontal). Começa no piso de cada
    lente: 0,6x em 20, 1x em 12, 3x em 50, 5x em 32, frontal em 25. Antes ia até 12800; desde a fix64 o topo é 6400 sem
    RAW nas traseiras e 3200 com RAW e na frontal.
  - **Medido (24/12, meia-luz, mesma exposição em todos os passos): o 12800 não é ganho real.**
    - A foto **sem RAW** aceita até **6400 nas traseiras e 3200 na frontal** (pelo EXIF; o brilho do JPG varia com o
      processamento da Samsung).
    - O **sensor** (brilho do DNG, sem processamento) amplifica até cerca de **1250 na 0,6x, 1300 na 1x, 320 na 3x e 800
      na 5x**. Frontal não medida: a foto dela saía com o ajuste anterior. Acima disso o DNG abre escuro no Lightroom
      (`BaselineExposure` = 0, como no ProShot).
  - [x] Seletor (fix64, instalado, conferido em todas as lentes): 6400 na foto sem RAW nas traseiras; 3200 com RAW,
    na frontal e nos outros modos. O topo muda ao ligar o RAW ou trocar de câmera.
  - [ ] Com RAW, o arquivo sai com ISO um pouco acima do escolhido; o pedido leva o valor exato (24/12: 1x 800 → 887;
    25/12, no mínimo: 0,6x 20 → 21, 1x 12 → 13, 3x 50 → 58, 5x 32 → 35).
  - [ ] **Com RAW, gravar no DNG a correção de brilho** (Ique, 26/12; o seletor continua indo até o topo): `BaselineExposure` conforme o ISO que
    passa do ganho do sensor de cada lente (medir o da frontal). Conferir no Lightroom.

## 1. Defeitos abertos

- [x] **A barra ISO/velocidade/EV/foco/WB fechava o app** (defeito do fix70, ao esconder o Pro). Corrigido na fix71 e
  conferido em todas as lentes, com e sem RAW, e na frontal.
- [~] **A barra ISO/velocidade/EV/foco/WB sumiu uma vez no Foto** (25/12, fix81): depois de ~6 min atrás de outro app,
  com RAW ligado, nas 4 traseiras e na frontal; voltou ao abrir a câmera do zero. **Fix82:** fechados os caminhos que dão
  esse sintoma (ver "0. Em andamento"). Não há como saber qual foi o daquela vez: o registro se perdeu. Falta confirmar
  no uso: **se sumir de novo**, não fechar o app antes de guardar o registro (`logcat -s CloneFix`). A suspeita do grupo
  de zoom foi descartada (nenhum aviso de menu chega à barra).
- [x] **ISO manual com velocidade automática escurecia demais em pouca luz** (fix73, 25/12): o automático parava em
  1/30. Agora segue a oficial: até 1/10 na 1x a 2x, 1/15 na frontal, 1/30 em 0,6x, 3x e 5x. Conferido em todas as
  lentes, com e sem RAW. Com ISO muito baixo em sala escura a imagem continua escura, como na oficial.
  - [x] A barra mostra o tempo, o ISO e o Kelvin que o automático escolheu, como a oficial (fix74, 25/12).
  - [x] Cada lente começa no seu piso de ISO, sem RAW também: 20, 12, 50, 32 e frontal 25 (fix74).
  - [x] Conferido em cena clara (25/12, sala iluminada): cada câmera respeita o piso. A velocidade automática para no
    teto copiado da oficial (1/30 na UW, 3x e 5x; 1/10 na 1x; 1/15 na frontal), então no piso a foto escurece: de 0,5
    EV (1x) a 3 EV (5x). A oficial no Pro faz o mesmo na 3x e na 5x (2,3 e 3,3 EV, com piso 50, mais alto que o
    nosso).
- [~] **Velocidade lenta manual sem RAW** (24/12): **até 1 s resolvido na fix62**, nas cinco câmeras (a foto sem RAW é
  feita com um quadro da prévia, então a prévia passa a expor o tempo pedido; ao apertar logo após mudar, o app espera).
  - [ ] **Acima de 1 s sem RAW** ainda sai com 1 s e ISO mais alto. Com RAW o tempo longo vale nas traseiras; na
    frontal o limite é 1 s, com ou sem RAW (pelo código; acima disso não foi fotografado).
  - [ ] Visto uma vez, sem repetir: 1 foto na 0,6x saiu no automático apertando logo após mudar.
  - [ ] Foto de 1 s sem RAW demora de 5,6 a 13 s para terminar (medido); ver se dá para encurtar.
  - Atenção ao testar: sem RAW o EXIF podia mostrar o valor pedido com a imagem na exposição da prévia.
- [x] **Noturno, frontal:** o botão de lanterna aparecia piscando (24/12). Corrigido na fix60 e conferido: aparece na
  traseira em todos os zooms e nunca na frontal.
- [x] **Vídeo, frontal:** a pinça de zoom era recusada, embora o botão funcionasse. Liberada na fix65 (parado e
  gravando).
- [x] **Balanço de branco** manual da frontal puxava para verde/magenta (fix76, 25/12): faltava a matriz de cor. As
  traseiras já estavam certas.
  - [x] Conferido contra a oficial em sala clara (25/12, fix79), cena sem cores fortes: no automático igual e os
    ganhos gravados no DNG batem (diferença até 7%). Nas traseiras, 2300K e 10000K também batem.
  - [ ] **Frontal nos extremos muda menos a cor que a oficial:** em 2300K, vermelho/verde na prévia 0,38 (oficial
    0,13); em 10000K, 1,13 (oficial 1,30). Os ganhos batem, então a diferença deve estar na matriz de cor (usamos a
    do automático, não uma calculada para o Kelvin pedido); não confirmado.
  - [ ] Repetir com uma cena colorida na frente da frontal.
  - [ ] **Controle verde/magenta em todo controle de WB, em todos os modos** (Ique, 26/12). Conferir o que ele grava em JPG, DNG e vídeo.
    Sobre o caminho: a oficial não tem (o modo Pro deste aparelho só
    oferece o Kelvin). Na frontal é simples, porque o app já controla os ganhos; nas traseiras seria preciso sair do
    Kelvin da Samsung e usar ganhos próprios.
- [~] **Video Pro:** travamento e atraso ao entrar no modo: não reproduzido em 25/12. A primeira imagem chega em ~0,7 s
  (na oficial, 0,8 s), tanto logo depois de abrir o app quanto vindo do Vídeo, com os controles já na tela; a prévia
  entra a 30 fps sem engasgo (maior intervalo 50 ms). Se voltar, anotar o que estava ligado (HDR, LOG, resolução).
- [x] **Enquadramento automático** (aba de vídeo): o app fechava ao ativar com o vídeo HDR ligado. Corrigido na
  fix66 (o enquadramento desliga o HDR e o devolve ao sair). Falta conferir se ele acompanha bem uma pessoa.
- [ ] **Exposição demora ao abrir a câmera** (Ique, 25/12 noite: continua). **fix91: a câmera anota os primeiros 8 s de cada abertura em
  `files/ae_abertura.txt`; quando acontecer, puxar o arquivo.** Cena parada: acerta em 0,8 s. Como acontece: a câmera abre apontada para o chão; ao apontar para
  a cena, a imagem fica clara ou escura demais e leva **uns 4 s, no mínimo**, para acertar, ou só acerta com um toque. Reproduzir assim, com
  mudança grande de luz logo após abrir, e comparar com a oficial. O teste de 24/12 não pegou porque foi feito com a cena parada.
  Registro daquele teste: Abrindo o app (traseira e
  frontal, com e sem RAW), o brilho da prévia foi igual antes e depois do toque, e o pedido sai com a exposição
  automática ligada e destravada.
  Ver `Camera_3A_AE_AF_Spec.md` (AE desligado ou travado já descartado em 24/12). Registrar ao abrir apontado para o chão: `CONTROL_AE_STATE`,
  `AE_REGIONS` e o gatilho de pré-captura, até a imagem acertar.
- [~] **Ícone de estabilização** mostrando "ligada" estando desligada: não reproduzido em 24/12 (desligada no painel,
  4K120, frontal depois do super estável e reabrir o app: o ícone acompanhou o estado). Ao reabrir, a estabilização
  volta para Suave de propósito. Se acontecer de novo, anotar o que foi feito antes.
- [ ] **Retrato:** desfoque não funciona na traseira (Foto) nem no Vídeo retrato; iluminação de estúdio quebrada na
  frontal. Em 18–19/12 o retrato traseiro chegou a aplicar desfoque (motor estéreo próprio, `Stereo`, que só existe em smali na
  árvore de build; lentes 1x + 0,6x, físicas 5+2; com a chave `clestereotele`, 1x + 3x, 5+6): conferir no build atual. "Iluminação de estúdio" é a extensão `FACE_RETOUCH`.
  - [ ] **Zoom do Retrato:** 1x mostrava cerca de 2x em relação ao Foto (18/12, app antigo). Conferir na prévia e na foto. O HAL não reporta recorte
    extra; não repetir a compensação `clretz` (troca para a UW).
- [x] (fix95: a opção some; `debug.clone.cap3d 1` devolve) **Captura 3D no modo Vídeo quebra a câmera** (Ique, 25/12 noite). Ver como funciona; fazer de outro jeito ou usar o atalho para outro
  recurso. Destino pensado pelo Ique: foto de segurança com duas lentes (§10).
- [x] (fix94: compensação pelo brilho do ponto, também gravando) **Vídeo na frontal: o toque só muda o foco, não a exposição** (Ique, 25/12 noite). 26/12: a região chega à câmera; a oficial se comporta igual
  à noite (teste fraco). Repetir de dia; se a oficial também não mudar, a saída é compensar a exposição por software a partir do brilho do ponto tocado. A exposição fica presa no rosto; tocar numa área mais clara
  tem de ajustar. Ligado à opção "só AF ou AF e AE" (§7).
  Pista (fix28, Foto frontal): a região chega à câmera, mas o brilho quase não muda; trocar `aeMode` e `liveHdrMode` não resolveu. Medir também na
  oficial.
- [~] (fix88; falta conferir no aparelho) **Zebra e false color deitados** (Ique, 25/12 noite): com o celular na horizontal o desenho continua na orientação vertical e não acompanha
  o giro da imagem.
- [~] (fix88; falta conferir no aparelho) **Ícone da lanterna** no flash tem de ficar amarelo quando escolhido, como o do flash ligado (Ique, 25/12 noite).
- [~] (fix88; falta conferir no aparelho) **Barra de lentes com RAW mostra "UWx, Wx, Tx, STx"** (Ique, 25/12 noite): tirar o "x"; deve ser UW, W, T e ST.
- [ ] **Digitalização de documentos** na interface de foto não funciona.
- [x] **Live Photo** desliga sozinha ao ligar o RAW, e o contrário (24/12, traseira e frontal). O ícone ficava amarelo
  depois que o RAW a desligava: corrigido (fix67).
  - [ ] "Erro na câmera" visto uma vez nessa troca, na primeira abertura depois de instalar. Não voltou em mais de 10
    repetições; se acontecer de novo, anotar o que estava ligado.
- [ ] **Prévia diferente da foto:** estouro e oscilação de exposição, principalmente na frontal; alinhar o HDR ao vivo e
  a nitidez do visor com o arquivo.
  Ver `calibracao.md` (diagnóstico e 3 testes de aprovação: pele e parede neutra, altas luzes em +2 EV, prévia × Galeria). Conferir também se com ISO
  acima de 3200 a prévia fica mais escura que a foto.
- [~] **Ruído na frontal no escuro** ainda pior que no app nativo: não reproduzido em 25/12. Numa sala escura, a nossa e
  a oficial usaram o mesmo ISO 2500 e 1/10 s, com o mesmo ruído de luminância e de cor, com e sem RAW. Se voltar,
  anotar a cena.
- [~] **Criar filtro a partir de foto:** conferido no build atual (24/12): não fecha mais; escolhe a foto, abre o
  editor e, ao concluir, o app avisa que não dá para salvar. Não tem conserto pelo caminho da Samsung: salvar exige
  a permissão de assinatura `filterprovider.permission.WRITE_FILTER`.
  - [x] Tirar o "+" (você aceitou remover em 16/12). Feito na fix81 (25/12): o "+" sumiu e, arrastando a lista até o
    começo, ela volta para "Original" em vez de abrir o seletor de fotos. Conferido nas quatro traseiras (com RAW) e na
    frontal. A chave "Filtros" continua desligada por padrão.
  - [ ] No fim da lista há um botão de baixar mais filtros: não testado.
- [x] **HDR10+ engasgando** no vídeo: não existe mais (conferido em 25/12). "Formato de vídeo" do nosso app e do
  oficial mostra só HEVC, H.264, alta taxa de bits, HDR e Log; os vídeos com HDR saem em HLG. Já tinha sido retirado do
  Assistant em 17/12.
- [~] **1080p 120 perdia quadros** (fix78, 25/12): passou a usar a sessão de alta velocidade; 0 perdas depois do 1º
  segundo em 1x, 5x e frontal (antes 14–53). **Na traseira foi desfeito na fix85**, porque essa sessão não usa as lentes 0,6x,
  3x e 5x (o Ique preferiu a lente ótica); continua na frontal. No 4K, 1440p e 720p a 120 nada mudou (perdas de 1 a 3%).
- [x] **4K 120 e 1080p 120 sem 0,6x e 3x** (fix84 e fix85, 25/12): todas as lentes, óticas. No 240 só a principal funciona:
  ficam 1x, 1,5x e 2x.
- [x] **720p 240** (fix77 e fix79, 25/12): antes gravava ~140 quadros/s (a prévia saía em 1920×1080 e a câmera caía na
  sessão normal); a fix77 passou a usar a sessão de alta velocidade em 1280×720. Em cena clara ainda gravava 169–171,
  porque só o 720p 240 pedia estabilização digital. A fix79 a retira, como já era no 1080p 240: 230–238 quadros/s na 1x
  e nenhum quadro perdido depois do 1º segundo em 0,6/1/1,5/2/3/5x. O primeiro segundo de cada clipe ainda sai a
  ~195–235.
- [x] **Painel de estabilização no 240** (fix83, 25/12): "digital" aparece apagada e ignora o toque no 720p 240 e no
  1080p 240; no 4K 30 continua acesa e funcionando.
- [~] **Travamento ao alternar zoom com troca de lente** (0,8 → 1,5 e 0,6 → 1 → 0,6): não reproduzido em 25/12, nem no
  escuro nem em sala clara com a prévia a 30 fps. Sem RAW: nos botões o maior intervalo foi 83 ms e arrastando a régua
  (0,6x a 2,7x) 50 ms, sem reabrir a câmera. Com RAW (troca de lente de verdade): 67 a 566 ms; a oficial no Pro leva
  383 a 433 ms em cada troca. Se voltar, anotar o que estava ligado (HDR, LOG, resolução).
- [-] **Câmera lenta 3x/5x usa recorte da 1x:** 3x/5x nativa é beco (§13). Modo escondido na fix86, religável em "Ícones e modos"; o Vídeo grava em
  120 e 240 (a Câmera lenta salva já devagar; o Vídeo sai em velocidade normal e se desacelera na edição). Fica assim: oculta e opcional (Ique, 26/12).
- [x] **Comando de voz gasta bateria e esquenta** (resolvido na fix86, ver "0. Em andamento"; medido em 25/12): com a câmera aberta, o reconhecedor do Google fica
  em ~48% de um núcleo, reiniciando a cada ~8 s; na tela inicial, 0%. A oficial usa o motor da Samsung
  (`com.sec.facatfunction`), que o nosso app não alcança (pede captura de áudio privilegiada). Os outros reconhecedores do
  aparelho (`asi`, `dev`) não têm português (erro 13). Opções: desligar o comando de voz nas configurações da câmera;
  ou escutar só quando houver som, mandando o áudio ao reconhecedor (precisa testar falando).
  - **Pedido do Ique (25/12), prioridade:** resolver esse consumo contínuo de CPU. Afeta bateria e temperatura, e o
    aquecimento derruba os quadros em 120/240 (visto no 1080p 120 em estado térmico 3). Só escutar quando houver áudio,
    ou otimizar o ciclo, evita esquentar o aparelho durante qualquer uso da câmera.
  - [ ] Abrir a câmera com música tocando, com o detector da fix86: a música não pode parar. Limite atual (visto no código): com música, o comando de
    voz fica pausado.
- [x] *(fix109; falta conferir no aparelho)* **EV da barra não faz nada com ISO ou velocidade manual** (visto no código). Ver como a oficial faz no Pro com só um dos dois manual; aplicar igual em
  `manualExp` ou apagar o EV na barra.
- [x] **Dois botões 1x gravando em 8K** (visto em 18/12, app antigo): conferido na fix139 (27/12), 8K 30 na 1x: um botão 1× só, parado (.6 · 1× · 5) e gravando.
- [x] *(fix109; falta conferir o Assistant)* **Opções de 24 MP do Assistant** ainda aparecem e não têm efeito (a resolução saiu): esconder, ou valer com as chaves de resolução (§10).
- [x] *(fix109: comandos de teste só com debug.clone.probe=1)* **Tela `Ocultos` aberta a outros apps** aceita comandos de teste (`probe0`, `probeReal`, `probeRear2`, `probeMax`): tirar ou proteger.
- [ ] (baixa) Começo do clipe perde quadros (4K 4:3: 2 a 3; 8K 24; 240; 1080p 120 da frontal: até 3): ver se a oficial faz igual.
- [ ] (baixa) Zebra e false color: o verde e o amarelo do nosso false color são um pouco diferentes dos da oficial.
- **Pedidos do Ique de 26/12 (defeitos):**
  - [x] **Pico de foco (focus peaking) no foco manual** (fix99): Foto e Vídeo Pro, desenhado pelo app. Junto saiu o conserto do foco manual do Foto, que não movia a lente.
  - [x] **Vídeo Pro com foco manual salvo abria com a prévia parada** (fix100): o motor da câmera desligava. Sobrou uma falha rara (1 em ~30 aberturas, não reproduzida): sair e entrar no modo recupera.
  - [x] **Foto em movimento: botão só com ligado e desligado, e gravando** (fix100). Falta decidir o "ligada por padrão" abaixo.
  - [ ] **Foto em movimento: escolher a duração antes e depois do clique, em segundos** (Ique, 26/12). Como: na opção de foto em movimento, dois ajustes ("antes" e "depois", por exemplo 0,5 a 3 s) lidos pelo `br.clone.Motion` (anel de vídeo do tamanho do "antes"); ler por `Pref`; medir tamanho do arquivo, bateria e calor com o máximo, e conferir se a Galeria ainda toca o arquivo. _(Triagem 27/12: feito na fix118; falta medir no aparelho.)_
  - [ ] **Disparo silencioso** (Ique, 26/12): um liga/desliga que também vale para os **avisos sonoros da foto em movimento** (ligado = nenhum som de início, fim ou disparo). Fazer junto com o item acima, num só lugar do ajuste.
  - [ ] **Foto em movimento ligada por padrão** quando a foto não for RAW (Ique, 26/12), como fonte dos _(Triagem 27/12: feito na fix118; falta conferir no aparelho.)_
    - 27/12: no aparelho ela está **desligada** (a foto sai sem vídeo). A regra respeita quem desligou; não dá para ler a escolha salva sem apagar os dados do app. Perguntar ao Ique se foi ele quem desligou.
    recursos smart; desligar continua possível e a escolha fica guardada. Antes, medir tamanho do arquivo, som gravado, bateria e calor. Pensar junto
    com os recursos do Lumia Smart Camera (§11), que podem usar o vídeo da foto em movimento como fonte. Combinado (26/12): ligada por padrão sem RAW, guardar a escolha quando o usuário desligar, e medir tamanho, bateria e calor antes de fechar.
  - [ ] **Ícones e indicadores da barra de cima do Vídeo somem e voltam** de forma inconsistente. Definir uma vez a lista e a **ordem** dos botões e desenhar a mesma em todos os
    modos. Ver também o item invisível no LOG (`Fx.barraConfere`, fix88) e "mesma ordem de ícones" (§7).
  - [ ] **HDR10+:** ver se dá para consertar ou se é difícil demais (ver o item "HDR10+ engasgando" acima e responder ao Ique).
  - [ ] **No menu de proporção do Vídeo os números não invertem ao girar** (no Foto 3:4 vira 4:3; no Vídeo não). Consertar.

## 2. Fundir o Pro no Foto e tirar o modo Pro (objetivo principal)

Já no Foto: barra ISO/velocidade/EV/foco/WB, travas de AF e AE separadas (só na traseira), RAW, bracketing (AEB), histograma,
zebra, false color e modos de medição.

- [x] Trazer o **histograma** para o Foto (fix69; no canto de cima à direita, onde fica no Pro). Um toque abre e
  fecha; começa fechado e lembra a escolha. Conferido nas quatro traseiras (com e sem RAW), na frontal e no vídeo.
  - [ ] Conferir o giro do quadro com o celular deitado.
- [x] Trazer **zebra** e **false color** (fix70; o app desenha por cima da prévia, igual à câmera oficial). False color
  conferido em todas as lentes, com e sem RAW, e na frontal; zebra na 1x.
  - [x] Zebra conferido em cena clara (25/12, fix79, EV +4) nas quatro traseiras e na frontal: listras nas áreas
    estouradas.
  - [~] Deitado o desenho saía errado (Ique, 25/12): consertado na fix88, falta conferir no aparelho (§1).
- [x] Trazer os **modos de medição:** pontual, matricial e centro ponderada (fix68; ícone no topo da Foto). Conferido
  nas quatro traseiras e na frontal; com RAW, só na 1x. Tocar na tela continua medindo no ponto tocado.
  - [x] Conferido em cena clara (25/12, fix79), sem toque na prévia, nas quatro traseiras sem RAW e na frontal: pedido
    e EXIF certos nos três (matriz 2/1, centro 0/2, ponto 1/3). O ponto muda a exposição na 0,6x (+0,3 EV), 1x (+0,6),
    5x (−0,4) e frontal (+2); na 3x não mudou. Matriz e centro deram igual nesta sala.
  - A escolha se mantém ao reabrir o app (conferido). O ponto tocado continua valendo ao trocar o modo, até o brilho
    da cena mudar: a câmera oficial faz igual.
  - [ ] Medição com RAW em UW, T, ST e frontal (pedido, EXIF do JPG e do DNG); só a 1x foi conferida. Visto uma vez, sem repetir: 3 fotos em matriz com
    EXIF de ponto.
- [x] Esconder o modo Pro e não reabrir nele (fix70). Volta pela chave "Modo Pro" em "Ícones e modos".
  - [ ] **Modos C1, C2 e C3 no Foto, como na Canon** (Ique, 26/12: só eles): guardam os ajustes que o usuário usa sempre (ex.: obturador rápido
    para esporte, longa exposição). Primeiro ver como funcionam as predefinições do Pro. Não fazer um detector de cena novo.
  - [ ] **Consertar a "otimização de cena" que já existe** nas configurações de qualidade da câmera (opções maximizar, média, mínima e otimização de
    cena) (Ique, 26/12). Primeiro conferir no aparelho o que cada opção faz hoje.
  - [ ] Se o Pro for religado: conferir RAW nas 4 traseiras (T e W já derrubaram a câmera); ali o obturador automático ainda para em 1/30 (fix73).

## 3. Camera Assistant: limites no modo Auto

Vale para a câmera inteira (foto e vídeo), menos nos modos que precisam de tempos especiais, como o Noturno.
Já existe algo parecido no Assistant; melhorar.

- [~] **Mínimo e máximo de ISO e de obturador, no Auto e no Manual, para foto e para vídeo** (Ique, 25/12 noite). São 8 opções em
  "Controles avançados do modo Foto" e 8 nas configurações avançadas de Vídeo. O que já se sabe: no Auto da foto só existem as chaves de ISO
  máximo e velocidade mínima; ISO mínimo, obturador máximo e os limites do Auto no vídeo e na frontal o aparelho ignora, então pedem um
  automático próprio (o app calcula e manda exposição manual). No Manual é só limitar o seletor: simples.
  **Feito (fix72):** ISO máximo nas traseiras e velocidade mínima, também na frontal até 1/60. **Falta:** limites do seletor Manual (simples) e o
  automático próprio (ISO mínimo, obturador máximo, vídeo e ISO máximo na frontal).
  - [~] ISO mínimo e máximo quando está em Auto. **ISO máximo feito na fix72** (50 a 6400, com e sem RAW, nas
    traseiras). ISO mínimo: o aparelho não tem essa chave.
  - [~] Obturador mínimo e máximo quando está em Auto (velocidade mínima e ISO máximo em todos os modos, inclusive na
    frontal). **Velocidade mínima feita na fix72** (1/1000 a 1/4). Velocidade máxima: não tem chave.
    - [x] Frontal: velocidade mínima vale (até 1/60).
    - [-] Frontal: ISO máximo não tem como (a foto sai com a exposição da prévia).
    - [-] Vídeo: o aparelho ignora os limites (medido na gravação). Só haveria com exposição manual, como no Vídeo Pro.
    - [ ] Com RAW a prévia não mostra o limite (a foto aplica); em cena muito escura o JPG sai mais escuro que a prévia,
      porque o manual com RAW para em ISO 3200.
    - [ ] Conferir com o flash Ligado, sem RAW (ISO máximo e velocidade mínima). Limite conhecido: com RAW e flash Ligado, e no bracketing DNG,
      os limites do Auto não valem (fix72). 24 MP só se a resolução voltar (§15).

## 4. RAW e recursos do ProShot

- [ ] **Redução de ruído e nitidez no RAW**, como no ProShot (editável depois). Chave no menu da câmera ou no
  Assistant, junto da nitidez/redução de ruído do JPG (que hoje só afeta o JPG). O ProShot faz isso com as chaves do
  pedido (`HOT_PIXEL_MODE`, `SHADING_MODE`, `COLOR_CORRECTION_ABERRATION_MODE`, `DISTORTION_CORRECTION_MODE`,
  `STATISTICS_LENS_SHADING_MAP_MODE`, `TONEMAP_MODE`): estender `br.clone.Tune`.
- [~] *(fix112: estilos de foto; falta ajuste fino e conferir)* **Perfis de cor no estilo Picture Styles da Canon** (pedido do Ique, 25/12): escolher um perfil (padrão, retrato,
  paisagem, neutro, fiel, preto e branco etc., com ajuste fino) que valha para o JPG **e também fique salvo no RAW**, não
  só como filtro do JPG. Caminho a testar: gravar no DNG um perfil embutido (`ProfileName`, `ProfileToneCurve`,
  `ProfileHueSatMap`/`ProfileLookTable`), sem alterar os dados do sensor, para poder trocar ou tirar na revelação. Só
  aparece em programas que leem o perfil do DNG (Lightroom/Camera Raw); outros podem ignorar. Conferir se o JPG e o DNG
  aberto no Lightroom ficam parecidos.
- [~] *(fix98: só o preto e branco)* **Os mesmos perfis de cor no vídeo** (pergunta do Ique, 25/12: usar o LOG ou o HDR com outro perfil). Viável; usar a mesma
  definição de estilo da foto. Visto no aparelho em 25/12: as câmeras anunciam curva de tom própria (512 pontos) e matriz de cor
  (`tonemap` 0, `colorCorrection` 0); o app já aplica tabela 3D na prévia do LOG (`Lut`). Ordem proposta:
  Escolher quais LUTs aparecem, inclusive as do Log. Referência: curvas de tom do ProShot (`TONEMAP_MODE`) e o estudo
  [ESTUDO_PROSHOT_MEREFRAME_MOTIONCAM.md](ESTUDO_PROSHOT_MEREFRAME_MOTIONCAM.md) (constantes da Samsung Log e divisão da foto em faixas).
  1. Medir se a curva e a matriz valem **durante a gravação** (SDR, 4K 30 e 120, todas as lentes). Se valerem: estilo no arquivo
     sem gastar GPU (contraste, saturação, preto e branco).
  2. LOG: prévia com o estilo, arquivo LOG limpo e um `.cube` do estilo ao lado, para a edição (como o RAW + perfil).
  3. **LOG + cópia com o LUT aplicado** (pedido do Ique, 25/12). Grava só o LOG; ao parar, o app gera a cópia em segundo plano
     (decodifica, aplica a tabela na GPU, codifica de novo), sem pesar na gravação e valendo também a 120. Opções:
     - Salvar: só LOG · LOG + cópia (LOG como margem de segurança) · só a cópia (apagar o LOG só depois de conferir a cópia).
     - Formato da cópia: SDR (Rec.709) ou HDR (HLG 10 bits). Os LUTs da Samsung (`SamsungLog_to_…`, 5) são SDR; o HDR pede
       conversão própria.
     - LUT: os padrão, um `.cube` carregado pelo usuário, ou os que o Ique entregar, embutidos no app.
     - Medir: tempo por minuto de vídeo, bateria, espaço, e o que acontece se fechar o app no meio (a cópia tem de poder recomeçar).
  4. Gravar já com a tabela aplicada ao vivo pela GPU: só se a cópia depois não bastar; até 30/60 quadros/s, medindo o calor.
  - **Ique, 26/12:** LUT ao vivo pode ter limite em 8K, 4K 120 e câmera lenta, sem problema: nesses casos, e durante o LOG, é só não ligar a LUT.
  - **Ique, 26/12:** o app **Blackmagic Camera** tem LUT ao vivo e já foi usado antes (8K, `CONTINUAR_HISTORICO.md` §8): usar como referência. Medir com o app dele em quais resoluções e fps a LUT funciona.
  - `.cube` do Ique (26/12): ele tem a pasta (caminho em `04_apks_e_chave\luts_do_ique.txt`, privado); nem todos são Samsung nem devem entrar.
    Ainda não usar: falta ele explicar como e quais.
- [ ] **"Melhorar automaticamente"** do ProShot (age no JPG capturado junto do RAW): ver o que faz e se serve.
- [ ] **HDR junto do RAW:** (a) HDR da Samsung no JPG com o RAW ligado, quando ISO e obturador estão no automático (Ique, 25/12 noite: "só se der
  mesmo"; becos fix41–43: erro -38 fecha o app, -32 *broken pipe*); (b) fundir 3 quadros do bracketing RAW num JPG final (depende da fusão própria),
  mesmo com captura mais lenta.
- [~] **Metadados do DNG:** matrizes, preto/branco e mosaico iguais aos do ProShot (fix34–37), `BaselineExposure` = 0 como ele; ruído e correção de
  lente próprios de cada lente, conferidos em 25/12. Falta comparar a exposição do DNG com a do ProShot na mesma cena e ver níveis de preto/branco
  dinâmicos por quadro. Teto do HAL sem permissão de sistema: 12 MP (4080×3060).
  - [~] Gravar no DNG a distância focal equivalente em 35 mm (etiqueta 0xA405), com a mesma conta do JPG (13, 23, 69 e 115 mm). _**fix167 compilada (27/12), FALTA testar:** tirar um RAW em cada lente e um com recorte (35/46 mm), abrir no Lightroom e conferir os mm e se o campo do DNG é o mesmo do JPG._ **29/12 (fix272): conferido nas 5 câmeras contra o JPG; falta abrir no Lightroom e o caso com recorte 35/46 (hoje o DNG veio com o campo inteiro de 23 mm, ao contrário do medido em 27/12).**
- [~] **RAW de verdade (Bayer sem processamento):** feito no Foto (quatro traseiras e frontal, fix34–37) e no bracketing (fix54). Falta: Noturno com
  RAW (§5), modo Pro (escondido) e as técnicas de fusão (ver "Fusão dos quadros do bracketing").
- [x] **Ajustar o bracketing DNG** conforme as descobertas abaixo (fix75, 25/12): escadas automáticas 3/3/2,5 EV,
  nenhum quadro repetido, ISO mínimo até 1/15 s, teto de 2 s no automático. Falta a regra 5 (só faz sentido com a fusão).
  - [x] Disparo real de 7 quadros em sala clara (25/12, fix79) nas quatro traseiras e na frontal: 7/7 salvos, degraus
    de 2,5 EV (15 EV no total), nenhum repetido, o primeiro 6 EV abaixo da medição e sem estouro. Nesta sala o 7º
    quadro sai 86% a 99,9% estourado (é o desenho da escada: vai até +9 EV).

  **Descobertas que devem guiar o ajuste** (medidas na ultrawide do SM-S938B, f/1,9 fixo)
  1. Alcance real: de EV100 ≈ 17,7 (1/12000 s, ISO 20) a ≈ 2,7 (1,41 s, ISO 40), cerca de 15 EV. Pedir mais não cria
     exposição nova: no bracket de 7 × 3 EV (18 EV pedidos), BKT1 e BKT2 saíram a 0,07 EV um do outro (um quadro perdido).
  2. Cada quadro tem ~8 a 9 stops úteis (10 bits: WhiteLevel 1023, BlackLevel 64). Passos de 2 a 3 EV já dão ~5 a 7 EV de
     sobreposição entre vizinhos; passo menor que 2 EV gasta quadro sem ganhar alcance.
  3. A subida de ISO 20 para 40 custou ~1 stop de ruído e foi aplicada em 5 dos 7 quadros (BKT3 a BKT7), mesmo com folga
     de obturador. Dá para segurar o ISO 20 por mais quadros.

  **Escadas recomendadas** (EV100 → tempo, ISO)

  | Quadros | Passo | Alcance | Escada | Perfil |
  |---|---|---|---|---|
  | 3 | 3 EV | 6 EV | 17,7 → 1/11800, 20 · 14,7 → 1/1475, 20 · 11,7 → 1/184, 20 | rápido, sem subir ISO, protege altas luzes; sombras limitadas |
  | 5 | 3 EV | 12 EV | 17,7 → 1/11800, 20 · 14,7 → 1/1475, 20 · 11,7 → 1/184, 20 · 8,7 → 1/23, 20 · 5,7 → 1/5,8, 40 | melhor equilíbrio entre alcance, tempo e movimento; é o teto com 5 (15 EV pediria passo de 3,75, acima de 3) |
  | 7 | 2,5 EV | 15 EV | 17,7 → 1/11800, 20 · 15,2 → 1/2085, 20 · 12,7 → 1/369, 20 · 10,2 → 1/65, 20 · 7,7 → 1/23, 40 · 5,2 → 1/4,1, 40 · 2,7 → 1,39 s, 40 | usa todo o alcance, nenhum quadro repetido; só os 3 últimos sobem para ISO 40 |

  - Nos 7 quadros o passo é 2,5 EV e não 3: (7−1) × 2,5 = 15 EV, o que o sensor consegue; com 3 EV se pedem 18 EV e os
    dois primeiros quadros colapsam. A sobreposição entre vizinhos sobe de ~5 para ~5,5 a 6 EV.
  - Passo de 0,5 a 1 EV fica para um modo de redução de ruído ou cena de baixo contraste (quadros quase iguais para
    média), não para HDR: 7 × 1 EV dá só 6 EV de alcance, o mesmo que 3 × 3 EV com o dobro dos quadros.

  **Regras de implementação**
  1. Limitar e redistribuir, nunca repetir exposição: antes do disparo, calcular o alcance [mais claro, mais escuro] a
     partir de t_min, ISO_min, t_max (limite de movimento/OIS, ou 1 a 2 s com cena parada/tripé) e ISO_max. Se
     (N−1) × passo passar do alcance, usar passo = alcance ÷ (N−1) e distribuir os N quadros por igual.
  2. Priorizar as altas luzes (o que clipa não volta); o lado escuro vai até t_max. O "0 EV" não precisa ser o meio (no
     teste o alcance era ~−4,5 / +10,5 EV em torno de EV100 11,7).
  3. Subir ISO só quando o obturador exigir: ISO mínimo (20) até o tempo passar do limite de borrão (~1/15 a 1/30 s na
     ultrawide, sem OIS); só então um degrau para 40 nos quadros finais. Sem valores como ISO 21 (apareceu no BKT2):
     arredondar para a escala 20 → 40.
  4. Passo mínimo de ~2 EV no HDR; 0,5 a 1,5 EV só no modo de média de ruído.
  5. Gravar no DNG fundido a lista de exposições de todos os quadros (tag privada ou XMP). Hoje só fica o EXIF do quadro
     mais curto (1/12000 s, ISO 20) + BaselineExposure +7,52 EV, e o bracket se perde.

  Resumo: 3 quadros → 3 EV; 5 → 3 EV; 7 → 2,5 EV; sempre limitado ao alcance do aparelho, ISO mínimo até o limite de
  movimento e EXIF de cada quadro preservado na fusão. Calcular o alcance de cada lente (os números acima são da UW).
- **Referência RawFuse** (Ique, 26/12; lido só o site rawfuse.app, nada testado): funde de 3 a 9 quadros RAW em dados lineares, peso por exposição, alinha foto na mão, tira fantasmas e salva DNG linear de 16 bits em ponto flutuante. Serve para testar com os DNG do nosso AEB.
  - APK estudado em 26/12: ver [ESTUDO_RAWFUSE_2026-12-26.md](ESTUDO_RAWFUSE_2026-12-26.md) (constantes lidas do código de máquina, a confirmar).
- [~] **Fusão dos quadros do bracketing:** análise do EB CAMERA feita em 24/12 (abaixo); plano de captura do Mereframe e alinhamento/peso do MotionCam
  no [estudo de 25/12](ESTUDO_PROSHOT_MEREFRAME_MOTIONCAM.md). Falta a fusão própria em DNG (ordem de trabalho 13), para o HDR com RAW e o light
  painting. Primeiro passo barato: "N quadros iguais" no `Bkt.java` e soma só com deslocamento global, no tripé.
  - Analisado em 24/12 (só leitura do código, nada executado). Ele funde **3 JPG** (escura, normal, clara) em Java
    puro, sem biblioteca nativa (`e3.y1` → `z1.d.i`):
    1. a normal é a referência; a escura e a clara são alinhadas a ela por deslocamento (`e3.l1`);
    2. cada uma passa por uma tabela que iguala o brilho ao da referência;
    3. pixel a pixel, a escura entra nas altas luzes e a clara nas sombras, só onde o desenho bate com a referência
       (evita fantasma);
    4. mede quanto há de altas luzes estouradas e de sombra na referência e usa isso na mistura;
    5. processa em faixas de 48 linhas (pouca memória) e depois aplica brilho, gama, nitidez, contraste local (CLAHE),
       saturação e redução de ruído.
  - Para o nosso app: fundir os **DNG** (dados lineares) é melhor que fundir JPG — cada pixel é a média de
    (valor − preto) ÷ (tempo × ISO), com peso menor perto do branco e do preto, e a referência decide onde houver
    movimento. Aproveitar: referência no quadro do meio, alinhar antes de somar, checar movimento e processar em faixas.
- [ ] **Pastas de salvamento** (como no ProShot):
  - salvar na pasta que o usuário escolher, inclusive armazenamento externo;
  - fotos e vídeos em pastas separadas;
  - em RAW + JPG, opção de o JPG ir para uma pasta e o RAW para outra;
  - opção de o vídeo LOG ir para uma pasta e o não LOG para outra.
- [ ] **Light painting:** estudar os modos do ProShot (Luz, Água, Estrelas e Bulb) e como cada um funde os quadros
  (empilhamento); ver se é parecido com o Noturno; criar modo próprio ou função dentro do Noturno.
- [ ] **RAW simultâneo com várias lentes** (teste): 0,6x + 1x; depois 0,6x + 1x + 3x, com os mesmos ajustes.
  Anotar como se faz, para usos futuros. É só teste; o padrão das lentes no app não muda.

### Para aproveitar dos estudos de 26/12 (nada testado no aparelho)

Relatórios: `ESTUDO_APPS_2026-12-26.md`, `ESTUDO_EXPERT_RAW_CAPTURA_2026-12-26.md`, `ESTUDO_RAWFUSE_2026-12-26.md`, `ESTUDO_DUALSHOT_2026-12-26.md`.

**Motor de fusão RAW, nesta ordem**
- [~] *(fix171: feito e testado no PC, fora do APK; falta ligar no bracketing e testar com quadros de verdade)* 1. Tripé, em Java: peso por tempo de exposição com descarte suave do quase estourado; piso de peso no quadro mais escuro; brilho de cada quadro
  medido na imagem (EXIF só de reserva); DNG de 16 bits em ponto flutuante com `BaselineExposure` (RawFuse).
- [ ] 2. Na mão: alinhamento por deslocamento; testar alinhar cada quadro com o vizinho no AEB de 5 e 7 (suposição); opção Tripé / Só deslocar / Mão.
- [ ] 3. Fantasmas: onde houver diferença grande, usar só o quadro de referência. Depois rotação (pede código nativo).
- [ ] Guardar de cada quadro tempo, ISO, preto e branco, lens shading, perfil de ruído, ganhos e matriz; nunca fundir com quadro faltando (Expert RAW).
- [ ] Decidir: fundir no mosaico (menos memória) ou depois de revelar, como o RawFuse.
- [ ] Captura: quadros curtos iguais mais poucos escuros; em cena de alto contraste, referência curta (Expert RAW).
- [ ] Noturno próprio: esperar a soma das exposições + 15 s; alguns quadros mais longos para limpar sombras (Mereframe).

**Modos que aproveitam o mesmo motor**
- [ ] **Exposição múltipla** (clarear, escurecer ou média) e **filtro ND virtual** (média de quadros) (Expert RAW).

**Imagem e vídeo**
- [ ] No passo da LUT ao vivo: grão, vinheta, aberração cromática, halação e VHS; proteger as altas luzes ao aplicar a LUT.
- [ ] Ultra HDR pelo recurso de mapa de ganho do próprio Android: **no JPG já sai** (conferido em 27/12: `hdrgm`, ISO 21496-1 e MPF); conferir o HEIC.
- [ ] Marca d'água e data configuráveis por arquivo de definição (ver §10).
- [ ] Vídeo duplo: um áudio para os dois arquivos; HEVC; se um codificador falhar, reduzir o tamanho e salvar o outro (DualShot).

**Do MGC 9.8.102 e AGC 11.1.19** (`ESTUDO_MGC_AGC_2026-12-26.md`; APKs de fonte não oficial)
- [ ] Ideias de ajuste por lente na fusão: modelo de ruído por sensor e ISO, força de nitidez, denoise temporal e espacial, limiar de nitidez do quadro base, número de quadros.
- [x] Vídeo: bitrate manual e `.cube` importável. _(Entregue: fix116 e fix157; triagem 27/12.)_
- [ ] Nos testes: sondar as chaves Samsung de streams RAW (alta resolução, super noite, super resolução) e o nome de pacote `com.samsung.android.scan3d`, usado pelo MGC.

## 5. Noturno e flash

- [ ] **Noturno com RAW** empilhado em longa exposição, sem mexer no que já funciona.
- [ ] **Testes de flash e lanterna no Noturno:**
  - primeiro quadro com flash + quadros longos sem flash, fundidos; ou flash só no último quadro;
  - lanterna só ligada ou desligada por quadro (dentro da câmera o aparelho tem um nível só, fix50);
  - tempo de captura diferente em cada quadro.
- [ ] **Flash frontal:** círculo preto maior (pixels apagados) em volta da câmera frontal quando a tela acende, para a _(Triagem 27/12: feito na fix145; falta só o dono olhar.)_
  luz não vazar na lente e tirar nitidez.
- **Medido em 26/12 (sessão de execução), Noturno Máximo tapado:** 0,6x anuncia 17 s e leva 2 s (1 quadro de 0,9 s, ISO 1600); 1x anuncia 26 s e leva 32 s (vários de 2,5 s); 3x 3 a 5 s → 2 s e 5x 5 s → 2 s (1 quadro de 0,24 s, ISO 2000). Fora da 1x salva um quadro só porque juntar vários derruba o driver; quadro longo forçado sai escuro e deu "Erro na câmera". Saídas: Noturno próprio (vários quadros e soma) ou, no curto prazo, mostrar o tempo verdadeiro. Estudo: `ESTUDO_NOTURNO_2026-12-26.md`.
  - **Caminho proposto (26/12, nada testado):** 1) mostrar o tempo real quando for um quadro só (gancho onde o app lê `dynamicShotCaptureDuration`, `p8/e0.y()`); 2) gravar o logcat do Noturno da câmera oficial em 0,6x, 3x e 5x e o do nosso; 3) testar a hipótese do tamanho do RAW (4000x3000 não casa com o sensor secundário; chave proposta `debug.clone.noiterawfis`, com `noitesimples=0`), sabendo que pode derrubar o driver; 4) se não der, **Noturno próprio** em sete passos sobre o `Bkt` (YUV primeiro; estimativa não medida: 8 quadros, 4 a 13 s no total). Na 1x a original usa a câmera oculta 20; usar isso exigiria nome de pacote `com.samsung.*` (decisão do Ique).
- [ ] *(fix108 só corrigiu o tempo mostrado; a captura continua curta)* **Noturno Máx quebrado em UW, T e ST** (Ique, 25/12 noite): para antes do fim do tempo mostrado, e a foto é salva assim. Na W funciona.
  Pistas (fix46/fix52, não medidas para este relato): UW, T e ST salvam um quadro só (`debug.clone.noitesimples`), então o contador pode mostrar um
  tempo que a foto não usa; o tripé 0x51 vira na mão 0x50 (`debug.clone.noitemao`) porque saía preto. Máximo medido: 0,6x 7 s, 1x 25 s, 1,5x 33 s,
  2x 34 s, 3x 8 s, 5x 7 s. Cena extremamente escura (0x53/0x56) nunca vista. Ideia do estudo de 25/12: rajada própria (8 quadros de ~4 s) com espera
  máxima = soma dos tempos + 15 s.
- [ ] **Tempos do Noturno** (Ique, 25/12 noite): na T e na ST o máximo foi 5 s, mesmo no escuro total e com tripé; na 1x foi 25 s e deveria
  chegar a pelo menos 30 s. Ver até onde dá para ir e oferecer **Automático (curto), Médio e Longo (Máx)**. Beco conhecido: pedir quadro de 30 s
  ou mais para em ~21 s; o caminho é somar mais quadros, não alongar um só.
  - **Medido em 26/12 (pano na câmera, Máximo):** 0,6x anuncia 17 s e leva 2 s (1 quadro de 0,92 s, ISO 1600); 1x anuncia 26 s e leva 32 s
    (vários quadros de 2,5 s); 3x e 5x anunciam 3 a 5 s e levam 2 s (1 quadro de 0,24 s, ISO 2000). O tempo anunciado nessas lentes não vale.
  - **Becos (26/12):** quadro manual forçado na 3x (`debug.clone.noiteexp` 1, 2 e 8 s): o EXIF mostra o tempo, mas a foto sai muito mais escura
    que a automática, e depois dos 8 s o disparo seguinte deu "Erro na câmera". Empilhamento nativo (`debug.clone.noitesimples` 0): o driver cai
    (SIGSEGV em `ChiMemCpyNode::CopyImage`). Caminho que resta: rajada própria de quadros normais com fusão nossa, ou mostrar o tempo real.
- [x] **Empilhamento no Noturno** em 0,6x, 3x e 5x: desde a fix46 essas lentes salvam com um quadro só. _(Entregue: fix144; triagem 27/12.)_
  Comparar tempo, número de quadros e ruído com a oficial, por lente.
- [ ] Novo Noturno dedicado como modo de **astrofotografia** (funções do Expert RAW). Para empilhar 20 a 60 quadros,
  considerar binning por software 2×2 (~3 MP, ~75% menos memória); não serve para 4K/8K nem para o Auto de dia.

## 6. Panorama

- [ ] **Estabilização**, principalmente na frontal, que sai sempre tremida.
- [~] **Exposição automática** durante a varredura, com opção de travar exposição/foco. A fix55 corrigiu só a medição
  da prévia na frontal.
- [x] **Explicar ao Ique** como o panorama funciona hoje (vídeo cujos quadros são fundidos?) e se dá para usar
  8K, 4K ou HDR para ter mais resolução final.
  - **Respondido em 27/12 (leitura do código):** não é um vídeo gravado e depois fundido; a biblioteca ArcSoft costura os quadros ao vivo enquanto se varre, recorta as sobras e salva um JPG. Na frontal os quadros eram de 4000×3000 (saíram 14 a 30 MP); na traseira o tamanho vem de um ajuste do aparelho, não confirmado. 4K seria pior que hoje; 8K daria até uns 40% a mais no lado curto, mas em 16:9 e sem garantia de a costura aceitar; não há caminho de HDR. Sem mexer no app: varrer com o celular em pé e usar uma lente com mais zoom.
- [~] **Panorâmica na 3x e 5x:** o botão existe no nosso app (conferido em 24/12); falta testar a varredura, que exige
  mover o aparelho.

## 7. Vídeo e timelapse

- [~] **Multi-gain / HDR em vídeo (dono, 29/12 12h00 — testar depois):**
  - (a) Testar **uma chave por vez** das `sessionParameters` já vistas no `logcat` de Vídeo (`req m=1 i=3`) em `4K30` HDR/LOG: `EnableHDRDCGMode` (iDCG / Dual Conversion Gain do HP2), `EnableSHDR` (Staggered HDR), `EnableQHDR` e `EnableMFHDR` — medir alcance dinâmico real e checar se o HAL do `SM-S938B` aceita sem derrubar a sessão. **Feito 29/12:** sem ganho (IDCG já ativo). Falta só a ideia (b).
  - (b) Experimento futuro: **vídeo `60 fps` alternando quadro de ISO/exposição alta e baixa → fundir pares em `4K30` HDR** (`setRepeatingBurst` ou alternância por quadro no `CaptureRequest` em `4K60`, medindo se o HAL aceita trocar ganho/tempo a cada `16,6 ms` sem atraso de 1–2 quadros + custo de GPU/bateria/calor e fantasmas de movimento). **Adiado pelo Ique (29/12 à tarde): demora muito; não retomar sem pedido.**

- [x] (fix95) **Vídeo sem barra de baixo** (Ique, 25/12 noite): ela some por completo e todos os controles ficam na barra de cima, inclusive o ícone de
  captura dupla.
- [~] (fix89; falta juntar os dois botões do Vídeo Pro, 21:9 e 4:5) **Menu único "Formato" na barra de cima** (Ique, 25/12 noite; confirmado por ele junto com o item abaixo): resolução (com fps), proporção e cor (SDR / HDR / LOG)
  num menu só, em todos os modos de vídeo. Caminho: o painel de tamanho do Vídeo já tem resolução, fps e proporção; falta a linha **Cor** (mesma regra do
  botão único, `LogHdr.java`) e o nome. O botão da barra mostra o estado (ex.: "4K 30" com "LOG" embaixo), para não esconder a cor em uso. No Vídeo Pro a
  proporção e o tamanho hoje são dois botões: juntar também. No Foto: ver se vale para proporção + RAW/JPG. **Ique, 26/12:** com tudo no menu, o botão único de cor pode
  ficar escondido; nas configurações o usuário escolhe quais botões mostrar ou esconder, sem quebrar nada e com os menus sempre em acordo. O menu de
  LUT fica só nas configurações (pouco espaço na barra de cima). Fazer junto do "Vídeo sem barra de baixo", em build separado da fix88.
  - [~] (fix89; visto também durante a gravação em 26/12; falta deitado e medir o peso a 120/240) **Informações no visor do modo Vídeo** (Ique, 25/12 noite: "agora que tudo vai ficar dentro do menu Formato, preciso que mostre no viewfinder o que
    está selecionado"): histograma; monitor de áudio (níveis E/D); distância focal ao vivo; resolução (8K, 4K, 2K, 1080, 720) com os FPS ao lado; perfil de
    cor (SDR / HDR / LOG). Ex.: "4K 30 · LOG" e "23 mm". Aproveitar: `Histo.java` e `LenteInfo.java` (hoje só no Foto) e o medidor L/R do Vídeo Pro. Mostrar
    parado e gravando, em pé e deitado, traseira e frontal; não entra no arquivo gravado. Medir o peso do histograma a 120/240 (se perder quadros, desligar
    só ali). Fazer no mesmo build do "Formato". Chave para ligar e desligar cada um no Assistant.
  - [ ] Mesma ordem de ícones em todos os modos: na Simultânea a lanterna e a estabilização ficam no fim; no Vídeo, no começo.
- [ ] **Controles manuais no vídeo normal** (consertar e trazer os do Video Pro; conferir sempre a câmera oficial).
- [x] **Travar o balanço de branco** depois que a gravação começa (fix93, 26/12; chave em "Mais ajustes").
  Desenho do MotionCam (estudo de 25/12): exposição, foco e branco com chaves separadas, guardando e devolvendo o estado anterior.
- [ ] **Obturador mais lento que 1/30** no vídeo.
- [ ] **FPS automático:** em pouca luz baixar para 24 fps e voltar quando a luz aumentar (compilado em 19/12, nunca
  testado gravando).
- [~] (fix95: menu de microfone na barra do Vídeo; falta ganho e monitoramento, e conferir no arquivo se a escolha vale) **Menu de áudio no topo** (todas as opções de microfone e monitoramento do Video Pro).
- [~] (fix95: opção "o toque só foca" em "Mais ajustes", verificada; falta o atalho na tela) **"Tocar AF/AE" no Vídeo: só foco, ou foco e exposição** (Ique, 25/12 noite): opção no Assistant e atalho rápido na tela do Vídeo (pensar
  onde fica).
- [x] *(fix89)* **Timelapse em LOG:** hoje não tem, nem na oficial (visto em 25/12); ver se dá para ativar.
- [x] (fix95) **Timelapse:** mover o botão de duração máxima para a barra superior e remover a barra inferior.
- [~] **Seletor por resolução com os fps válidos de cada uma:** já gravam 720p e 1080p 24/30/60/120/240, 1440p 30/60/120, 4K 24/30/60/120, 8K 24/30
  (0,6x, 1x e 5x; não na 3x), frontal 4K 24/30/60 e 1080p/720p até 120. 1440p 24: não testado. 25 fps saiu por quebrar; o atalho 1,5x some no 8K.
  Falta o menu agrupado por resolução.
- [x] **Vídeo HDR 8K no modo Auto:** confirmado em 25/12 na fix86: 8K 30 com HDR em 0,6x, 1x e 5x grava HEVC 10 bits HLG, ~92 Mbps, lente
  certa, 3 quadros perdidos em 4 s. A taxa forçada por `flags.txt` (`vbr=200`) também vale: 196 Mbps no arquivo.
- [ ] **Enquadramento automático com LOG e HDR, na frontal e na traseira, e em todas as lentes** (pedido do Ique, 25/12):
  hoje faltam também a 3x e a 5x. O que já se sabe: com o HDR (10 bits) o aparelho recusa a configuração da câmera
  (erro -19), por isso a fix66 desliga o HDR enquanto o enquadramento está ligado; a câmera oficial não tem a função no
  vídeo, então não há o que copiar. Caminho a estudar: enquadramento próprio (achar a pessoa e mover o recorte da lente em
  uso), que não dependeria do modo da Samsung. Ainda falta conferir se o atual acompanha bem uma pessoa (§1).
  Trocar de lente quando der (zoom óptico + digital). Opção de salvar também o vídeo original, sem recorte.
- **Pergunta do Ique, respondida (lida no código):** no Timelapse, a 5x nativa usa o modo de vídeo da câmera, não o de hyperlapse. Ao entrar ou sair dela o
  app reabre a câmera, e o desfoque cobre a troca. As outras lentes ficam na mesma sessão. **Decisão do Ique (25/12): deixar assim.**
- [-] **Action Mode em 2,8K / 4K:** beco (§13); para em 1440p.
- [ ] **Atalho rápido de estabilização com 4 níveis:** Desligada / Suave / Forte / Extrema. Já existe o painel único
  (Desligado / Suave / Super estável / Trava de horizonte); faltam o atalho e esses nomes. Conferir na 3x, 5x e frontal.
- **Pedidos do Ique de 26/12 (vídeo):**
  - [~] *(fix89: Full saiu; faltam 21:9 e 4:5)* **Proporções do Vídeo:** acrescentar **21:9 / 9:21** e **4:5 / 5:4**; tirar o **Full**. (Entra no menu "Formato".)
  - [~] (fix95: ícones novos; falta o liga/desliga da estabilização ótica no menu) **Menu de estabilização com ícones mais claros:** nível 1 = mão com aspas dos lados, "((mão))"; desligado = mão cortada; os dois do boneco correndo ficam. Incluir no mesmo menu o
    liga/desliga da **estabilização ótica** (a chave já existe no Assistant).

## 8. Gravação simultânea / dupla

- [x] (fix96: painel embaixo, as duas em uso ao vivo; falta ver deitado) **Seletor de lentes da Simultânea: visual novo e câmeras ao vivo** (Ique, 25/12 noite): combinar com o resto do app e mostrar a imagem de
  cada lente em tempo real, como no app oficial da Samsung; se o ao vivo não der, ao menos o visual.
- [x] **Simultânea gravando em LOG** (25/12): dois arquivos 4K 30 de 10 bits, ~92 Mbps. HDR também vale nas duas (HLG).
  Com LOG os arquivos saem marcados como LOG (26), não como gravação dupla (34); conferir se a Galeria ainda agrupa A e B.
  - [~] **LOG e HDR num botão só, SDR → HDR → LOG** (Ique, 25/12 noite; fix88, ver §0): em todo modo que tem os dois.
- [ ] **LUT na prévia em LOG das duas lentes** (opcional): hoje a Simultânea mostra o LOG cru, sem LUT (fix59).
- [ ] **Unificar** a gravação dupla do menu inferior com o modo dedicado (hoje a do menu só grava em 1080p, sem 4:3
  nem 1:1; o jeito de escolher o layout dela é bom).
- [ ] **Fundir o vídeo duplo no vídeo normal**, com os controles do Pro separados para lente 1 e lente 2.
  Foco por lente é beco (§13, a18); a exposição automática já é separada por lente; medir antes se ISO, velocidade e WB manuais por lente valem.
  Hoje há duas gravações duplas: a Gravação simultânea (modo próprio, 20/12) e a do ícone do Vídeo, que o código só esconde dentro da Simultânea.
- [ ] Gravar **horizontal e vertical** ao mesmo tempo, em arquivos separados, com guia central.
- [ ] Testar ligar o **Single Take** pelo Camera Assistant (está `enable="false"` no `camera-feature.xml`); é teste sem código. A gravação dupla já
  funciona, como Simultânea.
- [ ] **Simultânea com duas traseiras:** o toque mira só a lente principal e o foco é um só para as duas (limite do HAL, a18). Testar o toque na metade
  da segunda lente e se ela volta a focar longe depois de um toque perto (a17b, não testado).
- [ ] (sem urgência) Oferecer 8K na 1x + frontal em 1080p, e 3 lentes em 4K 30: medido como possível na v0.10, falta integrar; aquecimento em clipe
  longo não medido.
- [ ] **Vídeo retrato em todas as lentes, inclusive 0,6x.** A extensão de bokeh não grava vídeo e o motor nativo fecha a
  câmera; o motor `unihal.videoBokeh*` aceita as chaves mas o teste saiu preto: repetir em cena iluminada com movimento.
- **Pedidos do Ique de 26/12 (simultânea):**
  - [ ] **Gravar um vídeo vertical e um horizontal ao mesmo tempo**, cada um com uma lente (como o Rabbit cam: entender o recorte). Ver se dá um em **8K** e o outro em **4K**, para recortar do 8K
    sem perder muito. Exemplos dele: celular em pé, 0,6x grava horizontal (recorte 16:9 do quadro) e 1x grava vertical 4K nativo; celular deitado, 1x grava horizontal 4K e 0,6x grava
    8K com recorte 9:16.
    - **Ique, 26/12:** olhar como o Rabbit Cam faz e **testar** (só teste) se funciona acima de 1080p. Mesmo que não funcione, **incluir o modo**, avisando que derruba a resolução.
    - **Ique, 26/12:** testou o **Dual Camera: Front & Back** (DenoSoft) e gostou da interface e de como os recursos aparecem: estudo em `ESTUDO_DENOSOFT_2026-12-26.md`.
    - DualShot Recorder estudado em 26/12 (`ESTUDO_DUALSHOT_2026-12-26.md`): um stream, recorte em GL, dois codificadores e um áudio; para em 4K. Primeiro teste: 8K 24 + vertical; depois 8K 30. Plano reserva: gravar 8K e gerar o vertical depois.
    - **Interface para o vídeo duplo (DenoSoft):** divisão horizontal, vertical ou diagonal e PiP com molduras; vertical+horizontal com quadros-guia na prévia; conjuntos salvos (junto dos C1/C2/C3); cada ajuste com uma linha dizendo o efeito e o limite; tempo e tamanho estimados antes de gravar; barra agrupada com lado à escolha.
    - **Ique, 26/12:** instalou o **ContentCam**; APK em estudo (`ESTUDO_CONTENTCAM_2026-12-26.md`).
    - ContentCam estudado: um fluxo 4:3, recortes em GL, dois codificadores HEVC ou H.264, um áudio, até 4K 60, HDR. Ideias: testar os dois codificadores antes de oferecer o modo, proteger contra quadro vazio, escolher a qualidade por arquivo, guia mais janela com o segundo enquadramento.
    - ContentCam (página do próprio fabricante, lida em 26/12, não testado): **uma lente só**, quadro 4:3 inteiro, dois recortes (16:9 e 9:16) durante a captura; 1080p grátis, 4K/60 pago. No 4K 16:9 o vertical fica em 1215×2160. Testar junto: recorte duplo de um 4:3 (Open Gate).
    - **Medido no que o aparelho anuncia (26/12):** não há vídeo 8K em 4:3; o 4:3 vai até 4000×3000 / 4080×3060 a 30 fps (vertical 9:16 de cerca de 1687×3000). O caminho melhor é o **8K 16:9 (7680×4320)**: horizontal em 8K e vertical central de 2430×4320, acima do 4K. Falta testar se aguenta recortar e codificar ao vivo.
  - [ ] **Três câmeras gravando ao mesmo tempo:** ver a possibilidade (segundo ele, os testes anteriores indicam que o celular aguenta).

## 9. Zoom, ZSL e processamento

- [ ] **Reativar o processamento de zoom de longa distância** e observar o pós-processamento do app padrão de 10x a 100x.
- [ ] Depois de 20x/30x o app padrão parece usar redução de ruído/multiframe com ZSL mais forte: conferir o algoritmo
  de zoom antes da captura e a **estabilização de zoom**.
  - [ ] **Estabilização acima de 30x não funciona** (Ique, 25/12 noite): a prévia fica amarela, dizendo que está estabilizada, mas não estabiliza.
- [ ] Observar o pós-processamento de fotos do app nativo em geral.
- [ ] **ZSL (Zero Shutter Lag):** estudar como funciona e em quais modos o usuário pode usar (ver "Velocidade lenta manual
  sem RAW" na seção 1 e os becos do §13).
- [~] Prévia acima de 15x (travava o recorte): corrigido no código em 21/12; falta confirmar em cena real.
- **Pedidos do Ique de 26/12 (zoom e lentes):**
  - [x] *(fix100; só conferido forçado)* **Aviso quando for recorte da 1x:** etiqueta na tela sempre que um zoom de 3x para cima sair do recorte da principal, e não da lente ótica. Em princípio, de 3x para cima deveria usar a
    lente certa. Dado que já temos: `LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID` em cada quadro (lido no `LenteInfo.java`).
  - [ ] **Atalho 28 mm:** ele acredita ser 1,2x; **conferir antes** (28 / 23 = 1,22x).
  - [x] **Um botão só para 1x, 1,2x e 1,5x**, que troca a cada toque: 23 mm → 28 mm → 35 mm → 23 mm, como no iPhone 15 Pro. Estudar se é possível. _(Entregue: fix161; triagem 27/12.)_
  - [x] **Escolher a lente padrão ao abrir** (fix106, 26/12): "Zoom ao abrir (Foto)" em Mais ajustes, padrão "Como ficou".
  - [ ] **Atalho 20x (460 mm):** limite do recorte do centro do sensor, sobrando ~3 MP. **Acima de 20x**, redução de ruído e nitidez mais fortes em foto e vídeo; **abaixo de 20x**, o algoritmo
    padrão.

## 10. Interface, lentes e Assistant

**Padrão para todo recurso novo (aprovado pelo Ique em 26/12), para não poluir a tela:**
- Muda **o que é capturado** → modo, na barra ou em "Mais" (Foco seletivo, vídeo duplo).
- **Ajuda** a gravar ou fotografar → ferramenta ligada dentro do modo, em "Ferramentas" (teleprompter, nível, zebra, lupa). Desligada não ocupa nada.
- **Estilo** da imagem → em "Formato" ou no menu de cor (LUT, HDR clássico, desfoques).
- Botão fixo na tela só se o usuário fixar nas configurações; barras de ajuste somem durante a gravação.
- Teleprompter vai no modo Vídeo (não é modo próprio). Esporte vai em "Mais" ou como C1/C2/C3.

**Interface e disparo**
- [~] Mover os controles da barra inferior para o topo: feito no Foto e na Gravação simultânea (20/12); faltam Vídeo e Timelapse (§7). Depois, decidir
  se a barra some ou expande na vertical com os atalhos de zoom e lentes.
- [~] **Botão de disparo: animação e ações à escolha** (Ique, 25/12 noite). **fix92 (26/12): ação por direção e animação feitas; falta medir o vídeo rápido (subitem).** Já existe (fix53, Ajustes → Métodos de disparo → Botão de disparo): inverter os
  lados e escolher o que faz segurar (nada, vídeo ou rajada). Falta: ação por direção, inclusive para baixo (hoje sem ação, embora o Assistant ainda
  mostre "Desliz. Bot. câm. até a borda para"; conferir se ela faz algo), consertar a animação e juntar tudo na mesma seção.
  - [ ] Gravação rápida com a estabilização desligada; medir e reduzir o tempo entre segurar e o 1º quadro gravado (fix53: cerca de 0,3 s só para
    liberar a câmera).
- [~] *(fix102: botão do olho, manual)* Ocultar controles na gravação (evitar toque acidental nas lentes ao focar).
- [ ] Barra de zoom mais curta entre mínimo e máximo (como no iOS), sem precisar puxar até o fim.
- [ ] Tocar em qualquer lugar da tela para capturar.
- [ ] Capturar com sorriso ou detecção de pessoa (a palma já existe).
- [x] **Comandos de voz com frases à escolha** (fix86): dois campos em "Ícones e modos" (foto e vídeo), separadas por vírgula; as de fábrica
  continuam. Falta só o Ique confirmar falando (§0).
- [x] **HEIC em todas as fotos sem RAW** (decisão do Ique, 26/12; o RAW segue como está): conferir se o app consegue salvar HEIF e se continuam valendo o preto e branco, a marca d'água, a foto em movimento, o Ultra HDR e a edição na Galeria. **Feito na fix107** (26/12). Falta conferir marca d'água, Ultra HDR na Galeria e pedido de foto por outro app.
- [ ] Sliders rápidos de saturação, nitidez e contraste (foto e vídeo).
- [x] **Botão de brilho máximo** da tela durante o uso do app (fix101, refeito do zero): sol na borda esquerda da prévia e opção em "Mais ajustes". Soma-se
  ao brilho máximo no disparo frontal (fix50) e no Noturno frontal, como o original faz.
  - [ ] Variante: aumentar o brilho só na área do visor no Foto, como a prévia HDR do vídeo (ver `calibracao.md`).
- [x] *(fix110; fix112 em "Grades e guias")* **Grades extras no visor:** Proporção Áurea, Mira e Quadrado (`View.onDraw` sobre a prévia; ordem de trabalho 8).

**Lentes e distância focal**
- [x] Nomes em mm ou em X, à escolha (1,5x já grava 35 mm no EXIF, fix75). Padrões 13, 23, 69 e 115 mm (já corrigidos _(Entregue: fix147 e fix156; triagem 27/12.)_
  no EXIF na fix49, frontal 3,3 mm); opcionais 16, 20 (UW), 28, 35, 50, 90 (W), 70 (T, no lugar do 69),
  120 (ST, no lugar do 115), 150, 200, 250, 300, 450, 500, 600 e 2300 mm (ST).
- [x] *(fix88; o número sobre a régua segue aberto)* **Abertura e distância focal abaixo do histograma, ao vivo (pedido do Ique, 25/12; reforçado à noite):** o número muda junto com o zoom, inclusive no
  zoom digital (na 1x, de 23 mm até 44 mm mostra 44 mm). É o mesmo valor que já sai no EXIF. Mostrar a abertura da lente, como o modo Pro faz, e
  a distância focal do zoom em uso. Os dois têm de bater com o EXIF que a Galeria mostra. EXIF medido em 25/12 com RAW, por lente:
  UW 13 mm f/1.9, W 23 mm f/1.7, T 69 mm f/2.4, ST 115 mm f/3.4. Usar a mesma conta que grava o EXIF (não uma tabela à parte), para
  acertar também 1,5x (35 mm), 2x, zoom de pinça, frontal e com RAW desligado. Conferir em cada lente: tela x EXIF da foto.
  Pistas: o Pro usa `aperture_indicator` (`res\layout\key_screen_indicator.xml`); o histograma do Foto é `Histo.java`; o ajuste 34 → 35 mm
  do 1,5x é o da fix75.
  - [ ] Mostrar o mesmo número também sobre a régua durante a pinça ou o arraste.
- [ ] Atalhos configuráveis ou barra contínua marcando cortes sem perda (0,6x: 13 e 18 mm; 1x: 23, 35, 46 e 92 mm;
  3x: 69 mm; 5x: 115, 230 e ~285 mm).
- [~] *(fix106: zoom ao abrir; faltam travar a lente e atalhos próprios)* Lente/zoom padrão ao abrir; travar a lente atual; atalhos de zoom personalizados (juntar com os atalhos extras
  0,8 / 1,2 / 1,5 … 50x + personalizado num sistema só).
- [-] **Macro** (2x na UW com foco manual): beco (§13), o HAL troca para a 1x. Só retomar com ideia nova.
- [ ] **Retrato na 0,6x.**
- [ ] **Modo esporte** (1/500 s ou mais rápido): o modo nativo não está no app; caminho por Camera2 próprio, com AF
  contínuo e escolha do quadro mais nítido.

**Assistant** (o desenho final do menu está em [MENU_UNIFICADO.md](MENU_UNIFICADO.md), proposta do Ique de 25/12)
- [ ] **Rever e reorganizar todo o menu** das Configurações e do Assistant, por tema (Ique, 25/12 noite). Fazer junto da fusão dos dois apps (§0).
- [ ] **Atalhos de zoom da câmera frontal:** uma segunda lista na mesma tela, para ligar e desligar (Ique, 25/12 noite).
- [~] (fix88; falta conferir no Assistant) **Atalho "1,5x (35 mm)" passa a ser só "1,5x"** (Ique, 25/12 noite). O destino é o item "Nomes em mm ou em X", acima: atalhos pela
  distância focal equivalente em full frame.
- [ ] **Juntar "Suavização" com "Ruído e nitidez" num menu só**, na Foto e no Vídeo (Ique, 25/12 noite).
- [ ] **Controles avançados do modo Foto:** tirar balanço de branco e valor de exposição (já estão na barra) e incluir chaves para barra de
  controles manuais, bracketing (AEB), histograma, modos de medição, zebra e false color, e RAW (Ique, 25/12 noite).
- [ ] **Opções avançadas de resolução:** foto e vídeo na mesma tela, em seções separadas; ligar e desligar 3, 12, 24, 50 e 200 MP e 720p, 1080p,
  1440p, 4K e 8K. As chaves decidem o que aparece no menu da câmera (Ique, 25/12 noite). Atenção: 50 e 200 MP foram descartados em 24/12 (§13); a
  chave só faz sentido se eles voltarem a funcionar.
- [ ] **Captura 3D vira foto de segurança:** salvar duas fotos separadas, uma na UW e outra na lente escolhida (Ique, 25/12 noite). Pensar em como
  fazer; mesma ideia da "margem de segurança" (§11) e do RAW com várias lentes (§4).
  Depois, o mesmo no vídeo: gravar 0,6x como backup da lente em uso.
- [ ] Presets no topo: 0 (sem redutor, nitidez e suavização), 1 (só nitidez), 2 (redutor, nitidez, suavização média),
  3 (idem, suavização alta).
- [ ] Nitidez, suavização e redução de ruído **por lente** (foto e vídeo). A separação foto × vídeo já existe.
- [ ] **HDR no Foto:** Auto, Desligado, Ligado (forte) e Máximo (bracketing -3/0/+3, inclusive em paisagem), no Assistant e com chave rápida na barra.
- [~] **Gerenciador de modos** (aba Mais): Retrato, Vídeo retrato, BETA, Comida, Pro e Câmera lenta já têm chave em "Ícones e modos". Faltam Vídeo Pro,
  Panorâmica, Gravação simultânea, Noturno e Timelapse.
- [x] **Taxa de bits** do vídeo configurável (máx./alta/média/baixa): a técnica funciona (`vbr=200` no `flags.txt`, 196 Mbps no arquivo, 25/12); falta a _(Entregue: fix157; triagem 27/12.)_
  tela, junto da chave "alta taxa de bits" que já existe.
- [~] Menu de **perfil de cor** (SDR / HDR / LOG): o botão único da barra (fix88) resolve o liga/desliga. Proporções e Open Gate 4:3 já estão no painel de
  tamanho desde 19/12; falta 6K. O seletor de resolução é o do §7, e as chaves do que aparece são as "Opções avançadas de resolução".
- (Pastas de salvamento: ver seção 4.)
- **Pedidos do Ique de 26/12 (interface):**
  - [ ] **Abrir com 2 cliques no botão lateral, com a tela bloqueada e sem senha.** O app já aparece na lista do sistema, mas pede a senha. Ver como a oficial faz (tela de câmera segura sobre o
    bloqueio), para o Camera Ultra poder ser a câmera padrão. Na tela bloqueada, a galeria só pode mostrar o que foi feito nessa sessão.
  - [ ] **Proporções do Foto:** tirar o **Full** e incluir **4:5** (girando, vira 5:4, como o 3:4).
  - [x] **Tirar por completo o "tom de selfie"** (quente e natural): a opção, a mensagem da primeira abertura e o liga/desliga do Assistant.
  - [x] **Olho do Bixby Vision no MAIS:** tirar ou transformar em atalho das Configurações; aí a **engrenagem** do canto de cima à esquerda sai. Feito na fix104.
  - [x] **Botão que esconde os controles** (Foto e Vídeo Pro): esconder **tudo, menos o disparo**, inclusive histograma, distância focal, abertura e atalhos de zoom. Lembrar o último
    estado (ligado ou desligado) ao reabrir. **Feito na fix102** (olho na borda esquerda, em todos os modos).
  - [ ] **"Deslizar a prévia para cima ou para baixo" com função à escolha**, ex.: zoom com um dedo (para cima aumenta, para baixo diminui). Esconder a opção "deslizar para mostrar
    controles rápidos".
  - [ ] **Botões de volume com mais funções, volume+ e volume− separados.** Hoje: disparar, zoom ou volume do sistema. Acrescentar: próxima lente, lente anterior, foto com atraso de
    0,5 s (não tremer), esconder ou mostrar os controles, brilho máximo ou automático, abrir o MAIS, vídeo rápido (QuickTake) e fotos em sequência (burst).
  - [ ] **Marca d'água:** incluir distância focal, lente, resolução, moldura branca ou preta (com opção estilo Instax) e texto próprio. Referência: app CCD camera.
  - [ ] **Opção de Ultra HDR nas Configurações.** Se precisar, estudar o app Glow HDR.

## 11. Pesquisa e sem urgência

- [ ] Super estável e trava de horizonte na 3x, 5x e frontal, ou com o mesmo zoom do vídeo comum (que já vai a 100x).
- [ ] Binning 12 MP → 3 MP e uso do sensor de alta resolução só para recortes (64-em-1 não existe no sensor; é binning
  por software 2×2, +1 EV de sinal/ruído).
- [ ] Fundir o Expert RAW ao Foto (RAW comum ou Expert RAW).
  - **Ique, 26/12:** primeiro estudar o APK do Expert RAW (como captura e o que dá para repetir); usar o processamento dele dentro do nosso **só depois de todo o resto**.
    - Captura estudada em 26/12: ver [ESTUDO_EXPERT_RAW_CAPTURA_2026-12-26.md](ESTUDO_EXPERT_RAW_CAPTURA_2026-12-26.md). Nada testado no aparelho.
- [ ] Modo VHS (Rare Vision): recriar o visual em shader próprio (o original está em `libvhscam.so`).
- [ ] Cor igual entre foto e vídeo, principalmente tom de pele (ver `equalização de preview` na pasta `APKS`; causa
  provável: HLG10 na prévia, nitidez, redução de ruído, curva de tom, matiz e saturação).
- [ ] Glitch e Color Point no vídeo retrato: recriar em shader (as chaves nativas não funcionam neste app).
- [ ] Retrato traseiro: na 3x usar o par 3x + 1x; bordas mais finas; bokeh na prévia pela GPU; IA nas bordas de cabelo.
  O par 3x + 1x já tem chave (`clestereotele`); falta testar.
- [ ] Recriar em Camera2 modos que sumiram: Foco seletivo, Som e foto, Foto 360 e GIF. (Esporte: §10; Drama, Apagador e Melhor rosto: bloco Nokia,
  abaixo.) Câmera lenta 960 fps não existe no hardware: usar 1080p240 / 4K120 com interpolação.
- [ ] **Modo BETA** (retrato de uma lente, escondido): conferir se abre e se a foto sai. Ideia do Ique (18/12): empilhamento de foco e mapas de
  profundidade; a varredura existe, falta empilhar. Se não servir, fica oculto.
- [ ] Pintura com luz e Água com quadros da prévia na GPU, sem RAW (ProShot; ver o estudo de 25/12 e o "Light painting" do §4).
- [ ] **Inspiração Nokia Pro Camera / Smart Cam / Action Shot** (ver [Nokia_Pro_SmartCam_ActionShot_Viabilidade.md](Nokia_Pro_SmartCam_ActionShot_Viabilidade.md) e mockups em `mockups/`):
  - **Grades extras no visor:** ver §10, Interface.
  - [ ] **Modo Smart Burst (8–10 quadros + editor pós-clique em Java):** **Best Shot** (seleção automática/manual do quadro mais nítido) e **Remover Objetos Móveis** (mediana/máscara contra *photobomb*).
  - [ ] **Action Shot (Drama):** compor múltiplas posições do assunto em movimento numa única foto, ligando/desligando quadros da sequência (com opção de *fade*).
  - [ ] **Motion Focus e Melhor Rosto (Change Faces):** desfoque direcional de fundo no assunto móvel e troca de expressões faciais entre quadros da rajada.
  - [ ] **Usar Foto em Movimento (Live Photo / Motion Photo MP4 no SEF) como fonte alternativa:** viável via `MediaExtractor`/`MediaCodec` para **Best Shot** retroativo (antes do clique) e **Melhor Rosto** sem modo dedicado (só sem RAW, `fix67`; quadros extras saem em resolução de vídeo ~2–3 MP vs. 12 MP da rajada). Só com um JPG sem vídeo, os recursos de vários quadros não funcionam naquela foto; o modo Smart Burst faz a própria rajada e não depende da foto em movimento.
  - [ ] **Unir rajada e foto em movimento numa abordagem só** (ideia do Ique, 26/12; **deixar para depois**, inclusive a medição): medir num arquivo real a resolução, os quadros por segundo, a duração e o HDR dos dois; ver se o vídeo aceita resolução maior; estudar um buffer próprio de quadros grandes de antes do clique (junto do ZSL, §9).
  - [ ] **UX opcional estilo Nokia Pro + Moto X (`wFED_jXdvr4`)**; a parte básica (tocar na tela para fotografar, esconder controles gravando) está no §10:
    - [ ] **Modo "Visor Limpo" anti-toque acidental:** esconde menus fixos (inclusive durante gravação), combinando **roda radial na borda esquerda (Moto X)** para ajustes rápidos (Flash, Timer, Grade, Smart 10Q) com **arcos concêntricos na borda direita (Nokia Pro)** para ISO/Velocidade/EV/Foco/WB.
    - [ ] **Segurar a tela para Smart Burst** + deslizar da borda direita para abrir a Galeria e *slide-to-zoom*.
- [ ] **Repaginação Visual Canon EOS R-Series (`canon_ui`) — [BAIXÍSSIMA PRIORIDADE: fazer aos poucos ao longo dos itens mais importantes, sem atrasar bugs ou recursos centrais]** — seguir [DIRETRIZES_UI_CANON.md](DIRETRIZES_UI_CANON.md) e [mockups/canon_ui/README.md](mockups/canon_ui/README.md):
  - [ ] **Fase A (Skin Canon + Assistant):** aplicar tokens `#000000`/`#C4161C`/`#4AB8FF`, anel L-Series no obturador, lente ativa em `#C4161C`, barra Pro Canon, ícones `ic_canon_ultra_*` + `canon-samsung-skin`, e repaginar a tela de ajustes unificada (6 grupos do MENU_UNIFICADO.md), só depois da fusão. A lanterna acesa continua amarela (§1).
  - [ ] **Fase B (HUD & Dupla Canon):** mãozinha IS `#34D058`, nível eletrônico, grades extras (Áurea/Mira/Quadrado), e Gravação Dupla Canon (Tela 04).
  - [ ] **Fase C (Visor Limpo Híbrido):** chave no Assistant alternando Tela 03 (Barra Pro) ↔ Tela 06 (Roda Radial Moto X + Arcos Pro).
  - [ ] **Fase D (Smart Burst Editor):** `SmartBurstActivity` nas 5 guias coloridas Canon (Tela 02).
- **Pedidos do Ique de 26/12: apps para puxar do celular e estudar, e modos novos** (só estudar o funcionamento; código e filtros de terceiros não entram no repositório público):
  - Os APKs foram copiados e lidos em 26/12: resumo em `ESTUDO_APPS_2026-12-26.md` (só código, nada testado no celular).
  - [ ] **Rabbit cam:** filtros e mecanismo de LUT; gravação vertical + horizontal (§8); gravador, lapela e monitor de áudio; ver se há outro recurso interessante.
  - [ ] **CCD camera:** telas e filtros analógicos e vintage; molduras (marca d'água, §10). Filtro **VHS** no vídeo como o Rarevision (já havia o item "Modo VHS").
  - [ ] **Kinocamera:** filtros e LUTs. **LikAPPro:** filtros e predefinições. **Native camera:** entender e ver o que vale implementar. **Glow HDR:** só se precisar para o Ultra HDR.
  - [ ] **Modo ÁUDIO:** o celular como gravador, lapela e monitor de áudio para produções, direto no app (referência: Rabbit cam). Aproveitar `VisorAudio.java` (fix89).
    - **Ique, 26/12:** estudar o app Gravador da Samsung e puxar os recursos de áudio dele se precisar. **Lapela em outro celular pela rede: não precisa.**
  - [ ] **Modo DIGITALIZAR:** escanear documentos e ler QR e todo tipo de código de barras. Referência: Secure Camera (GrapheneOS). Junta com "Digitalização de documentos" (§1).
    - **Ique, 26/12:** a câmera oficial da Samsung já lê QR: entender como faz e melhorar a biblioteca que já existe. Depois, aprofundar o estudo do Secure Camera e do DroidCam.
  - [ ] **Modo TRANSMISSÃO:** a função do DroidCam dentro do app, com a imagem de qualquer lente.

- [ ] **(Baixa prioridade: só depois dos consertos pendentes.)** **Regra do Ique (26/12): tudo dos estudos que não entrar em conflito com o app e com o que já está pronto vale ser testado.** Um de cada vez, com chave `debug.clone.*` para desligar, sem mexer no que funciona.
  - Primeiros testes propostos (depois dos consertos): 1) quadro arrastável de foco e exposição; 2) brilho e sombras no toque; 3) modo Esporte; 4) HDR clássico (0, -2, +1); 5) Foco seletivo.
- [ ] **Teleprompter** (Ique, 26/12; baixa prioridade): texto rolando por cima do visor, perto da lente, sem aparecer no vídeo; velocidade, tamanho e espelhamento; controle pelo botão de volume. Depois: rolar acompanhando a voz, como o ContentCam.

- [ ] **Recursos que a Samsung removeu** (Ique, 26/12): estudar as câmeras 7.5, 8.0, 8.5, 9.0 e 10.0 e ver o que dá para trazer de volta (`ESTUDO_CAMERA_SAMSUNG_7_8_2026-12-26.md` e `ESTUDO_CAMERA_SAMSUNG_9_10_2026-12-26.md`).
  - Os que ele quer (26/12): modo Esporte, Tour virtual, super câmera lenta, desfoques diferentes no Retrato, Vídeo retrato com Glitch e o retrato de uma lente do S8 (só de perto).
  - Também estudar as câmeras antigas da **Motorola** (`ESTUDO_CAMERA_MOTOROLA_2026-12-26.md`). Confirmado: o do S8 é o **Foco seletivo**.
  - Motorola (lido nos APKs): **arrastar o quadro de foco/exposição** na tela (P/M, o melhor); alternar câmera torcendo o pulso com o app aberto (P); cor isolada, cinemagraph com pincel, tilt-shift e cabine de fotos; pausar ou parar o vídeo por gesto (M). Tour virtual e glitch: não achados.
  - **HDR clássico** (Ique, 26/12): o modo HDR de um Galaxy Tab S de 2016 ficava melhor que o HDR ao vivo. Ver o que era e se dá para fazer com o nosso bracketing.
    - Como ele lembra: 1 a 3 s para salvar, gravava a foto com e sem HDR, só JPG. Fazer melhor com o nosso bracketing e fusão (salvar as duas; HEIC, conforme a decisão).
    - Nos APKs 7.5 e 8.0 é o **HDR (Tom rico)**, com opção de salvar a original; fusão feita pelo HAL (quantidade e EVs não aparecem). Referência da 8.5: 3 fotos em 0, -2 e +1. Fotos antigas do tablet ajudariam a calibrar o visual.
  - Também a **Google Câmera 11.3** (`ESTUDO_GOOGLE_CAMERA_2026-12-26.md`).
  - Google Câmera (lido no pacote): na ordem sugerida, **brilho e sombras separados ao tocar no visor** (P/M), ajudas de captura longa, aviso de recurso indisponível, luz no temporizador e lupa no foco manual (P), longa exposição no tripé e foto de grupo em duas tomadas (M). Motor e modelos são presos ao Pixel: só as ideias.
  - Samsung 7.5 a 8.5 (lido nos APKs, não testado): voltar **Foco seletivo** (M), **Esporte** (P/M: obturador rápido, AF contínuo, rajada), desfoques extras no Retrato (M), Glitch no vídeo retrato (já está na base mas não funciona no clone, M), super lenta por movimento (240 fps + interpolação, M; 960 fps não), Som e foto, predefinições de tom, detecção de piscada e borrão. Tour virtual: sem código de captura, refazer é grande.
  - Samsung 9 e 10 (lido nos APKs): **otimizador de cena** continua classificando, só os nomes das cenas saíram (bom ponto para o conserto, P/M); **Foco seletivo** são 2 fotos (lente calculada e posição 0), permite perto, fundo ou ambos; Esporte tem sobra de classe na base; aviso de borrão e contraluz (P/M); detecção de piscada (M). Sugestão de enquadramento e aviso de lente suja **não** foram removidos.

- [ ] **Editor/Galeria Ultra (futuro, baixa prioridade):** leve e simples como o Snapseed, com **HSL por canal de cor** e **presets** como no Lightroom. Estudos: `ESTUDO_SNAPSEED_2026-12-26.md` e `ESTUDO_LIGHTROOM_2026-12-26.md`.
  - Lightroom (lido no pacote): mixer de **8 canais** com matiz, saturação e luminância e arrasto na foto (nosso: P/M), curvas (P), presets próprios (P), importar `.xmp` seus (M; curvas ficam próximas, HSL e gradação aproximados, perfis e máscaras de IA fora). Na exportação dele não apareceu HEIC; no nosso, incluir.
  - Snapseed 4.2.6 (lido no pacote): já traz **HSL por canal** (ferramenta "Cor"), curvas, **importação de `.xmp`** do Lightroom e LUTs. **Ique testar no celular antes de construirmos o editor.** Falta nele exportar HEIC (só JPG/PNG). A leveza vem do gesto: vertical escolhe o ajuste, horizontal muda o valor.

### Recursos para vídeo, foto e conteúdo (decisões do Ique, 26/12, manhã)

- [x] *(fix110 e fix112)* **IMPLEMENTAR: guias de Reels, TikTok, Stories e Feed** no visor (não entram no arquivo). Ferramenta dentro do modo.
- [ ] **IMPLEMENTAR: autoria e direitos no EXIF**, personalizável como o menu da Canon (autor, copyright), junto da marca d'água nas configurações. _(Triagem 27/12: feito nas fix118 a fix121 e conferido na fix123.)_ _**fix168 compilada: DNG do bracketing com autor, direitos, mm e compressão sem perdas. FALTA testar:** um bracketing com 3 quadros, ver no log "dngpos A -> B", abrir os DNG no Lightroom; e um de 7 quadros saindo e voltando durante o "Salvando"._
- [x] **Waveform:** tocar no histograma muda para waveform; outro toque volta. _(Entregue: fix118, conferida na fix122; triagem 27/12.)_
- [ ] **Pré-gravação** de 5 a 10 s antes do REC.
- [ ] **Timecode** (ver como o Blackmagic faz).
- [ ] **Salvar onde o usuário quiser** (pasta e álbum), junto das configurações de salvamento e formato de arquivo. O SSD a câmera já faz.
- [ ] **Intervalômetro de foto** dentro do modo Timelapse.
- [ ] **Áudio:** juntar ganho e limitador no modo de áudio dedicado; verificar 32 bits float.
- [ ] Cena e tomada (como no Blackmagic): **por último**.
- [ ] Em análise (sem decisão): transição de foco A-B; controle por outro celular / câmera B.

#### Como fazer (roteiro para quem for executar; nada implementado nem testado)

- **Guias sociais:** classe nova (`br.clone.Guias`), uma View por cima da prévia como o `Monitor`/`Histo`; não toca no arquivo gravado. Desenhar
  áreas cobertas em semitransparente, no retângulo real da prévia (em pé e deitado). Valores de partida, a confirmar na hora (as redes mudam):
  Reels 14% em cima, 35% embaixo, 6% nas laterais; Stories 14% e 20%; TikTok cerca de 130 px em cima, 480 embaixo e 140 à direita em 1080x1920;
  Feed com moldura 4:5 e 1:1. Guardar numa tabela fácil de editar. Chave `debug.clone.guias` (0 desliga); ler ajuste por `Pref`.
- **Autoria no EXIF:** tela ao lado da marca d'água ("Autor", "Direitos", "Contato", liga/desliga), como o menu de copyright da Canon. JPG/HEIC:
  `Artist` e `Copyright`, no mesmo ponto em que o app já corrige o EXIF (`Limites`); DNG: tags 315 e 33432 no IFD0 (`Dng`). Vídeo fica de fora no
  começo. Conferir abrindo no Lightroom. Os dados do autor nunca vão para o repositório. Chave `debug.clone.autoria`.
- **Waveform:** no `Histo`, o toque alterna histograma e waveform e o app lembra a escolha; calcular por coluna sobre o mesmo quadro reduzido;
  linhas de referência (0, 50, 100). Chave `debug.clone.waveform`.
- **Pré-gravação:** o mais difícil. Precisa de codificador ligado o tempo todo com anel de 5 a 10 s (vídeo e áudio). Primeiro ver se o gravador
  próprio da foto em movimento (`br.clone.Motion`) serve de base; medir calor, bateria e perda de quadros antes de oferecer.
- **Timecode:** hora do dia; o `MediaMuxer` não grava trilha de timecode, então seria remontar o MP4 depois ou usar metadado/nome. Ver como o
  Blackmagic grava e o que o Premiere lê.
- **Pasta e álbum:** mudar o caminho relativo no MediaStore (padrão continua `DCIM/Camera`); não quebrar a gravação em SSD nem a foto em movimento.
- **Intervalômetro:** no Timelapse, opção "Fotos" com intervalo e quantidade, chamando o disparo normal (RAW ou HEIC); travar AE/AWB e acompanhar
  aquecimento.
- **Áudio:** `AudioRecord` em float; conferir os formatos por microfone (`AudioManager.getDevices`); ganho e limitador; WAV separado se for float.
  Float não salva áudio saturado no microfone ou no conversor.
  - **Ique, 26/12:** se o 32 bits float funcionar, quer em **todos os modos com som**. Caminho provável: WAV paralelo, sincronizado ao vídeo, porque a faixa do MP4 é AAC. Antes, medir onde o microfone interno satura (gravar som alto e comparar 16 bits com float).
- **Controle remoto / câmera B:** em análise; começar pelo remoto (prévia e REC pela rede local).

### Segurança da gravação, foto e fluxo de trabalho (aprovado pelo Ique em 26/12; nada implementado)

Prioridade sugerida: os três primeiros (evitam perder trabalho). Antes de cada um, ver se a câmera da Samsung já tem algo escondido.

- [x] *(fix110 e fix111; falta restaurar a cópia nova no aparelho)* **Exportar e restaurar os ajustes** (C1/C2/C3 e configurações) num arquivo. Como: ler e gravar as preferências pelos mesmos comandos do
  `CameraSettingProvider` e pelo `br.clone.Pref` (valores podem estar como texto); salvar em `Documents`; conferir depois de reinstalar.
- [x] *(fix111; falta o Ique liberar o acesso e conferir)* **Não perturbe automático ao gravar.** Como: pedir o acesso de Não perturbe, ligar no REC e devolver o estado anterior ao parar, também
  se o app fechar no meio.
- [~] *(fix110: SEM SOM; falta avisar microfone desconectado)* **Aviso de áudio mudo ou microfone desconectado.** Como: acompanhar os dispositivos de entrada (`AudioDeviceCallback`) e o nível do medidor;
  alertar na tela e vibrar.
- [x] *(fix110)* **Tempo restante de gravação** na resolução escolhida (espaço livre dividido pela taxa de bits).
- [x] *(fix110)* **Borda vermelha ao gravar** (só na tela, não entra no vídeo).
- [ ] **Estrelas na própria câmera**, na miniatura da última foto; gravar a classificação em XMP (JPG, HEIC e DNG) e conferir no Lightroom.
- [ ] **Enviar fotos ao computador** por cabo ou Wi-Fi, direto para uma pasta que o Lightroom observe. Estudar antes o que o Android já oferece (PTP).
  - **Ique, 26/12:** estudar o **Drive Sync** (instalado no celular), talvez implementar algo assim: `ESTUDO_DRIVESYNC_2026-12-26.md`.
    - Resultado: 1) primeiro, só salvar em **pasta configurável** e o Drive Sync **Pro** (grátis: 1 par de pastas, até 20 MB) em modo **"só enviar"**; 2) depois, envio próprio por rede local (SMB) ao PC; 3) API própria do Drive: ver a correção abaixo (é viável). **Nunca usar duas vias ou espelho:** mover no PC pode apagar no celular. Testar antes se "só enviar" reenvia o que o Lightroom moveu.
    - **Correção (26/12, após dúvida do Ique):** enviar direto ao Drive é **viável e a burocracia é menor do que foi dito**: o escopo `drive.file` é classificado como não sensível (só enxerga arquivos criados pelo app). Falta: projeto próprio no Google Cloud, cliente Android com o pacote e o SHA-1 da nossa assinatura, login pelo Google Identity Services (ou navegador), upload retomável (M). Conferir na tela de consentimento se ainda pede verificação de marca. A pasta criada pelo app chega ao PC pelo Drive para computador.
    - **Decisão do Ique (26/12):** por enquanto usar o **Drive Sync separado** ("só enviar"); do nosso lado, fazer só a **pasta configurável**. O envio próprio ao Drive fica adiado enquanto for complexo.
- [ ] **GPS liga e desliga por sessão**, com ícone visível, para não entregar endereço de cliente.
- [ ] **Disparador Bluetooth** (foto e vídeo): tratar as teclas de volume e de mídia que o controle envia.
- [ ] **LUTs do Ique (26/12):** duas famílias: **Criativos** (pasta `Creative`, feitos para Rec.709) e **Técnicos** (pasta `Technical`, para LOG). Dos técnicos, **usar só os Samsung** (42 arquivos com "Samsung" no nome). Como: LOG → aplicar um técnico Samsung; SDR → criativos (e, em LOG, criativo só depois do técnico); menu de importar e marcar favoritos, porque são milhares; os arquivos ficam no aparelho dele, fora do repositório (caminho em `04_apks_e_chave\luts_do_ique.txt`).
  - **Seleção de criativos pronta** (26/12): 25 LUTs de cinema na pasta `Selecao Cinema (26-12)`, ao lado de `Creative`, com comparativo e `ARQUIVO_DA_SENHA`. São os candidatos a virem no menu de LUT do app (só no aparelho dele, fora do repositório).
  - **Os que ele mais quer (26/12), todos achados em `Technical`:** `Samsung Log to Slog3`, `to Clog3`, `to Apple Log`, `Samsung-log_Rec709` (o celular também já tem) e `Samsung Log to Apple colors`, `to Canon Colors`, `to Sony Colors`. **Log para HDR:** ver o item abaixo (achado o de fábrica). Conferir o que cada um entrega (LOG ou Rec.709) e deixar claro se o LUT é **só na prévia** ou **gravado no vídeo** (padrão: só na prévia).
  - **Gravar o LUT é um botão que o usuário decide** (Ique, 26/12). Em conversão LOG para outro LOG, o arquivo final tem de continuar **servindo como LOG** (10 bits, sem assar um Rec.709 acinzentado, com a identificação de cor coerente).
  - [x] **LUT Samsung Log para HDR** (26/12): é o de fábrica, em `/system/cameradata/logCubefiles/preloadfilters/` (`SamsungLog_to_HLG_3DLUT_v1.bcube`: 3 bytes de cabeçalho, 65 pontos, float). Convertido para `.cube` e salvo como `Technical\Samsung Log to HLG.cube`. O mesmo conversor, no LUT de Rec.709, bate com o `.cube` de fábrica (erro 0). **Fora do repositório** (arquivo da Samsung). Falta o Ique conferir a imagem.

## 12. Feito

### 12.1 O que o nosso app faz e o original não

"Conferido no original" = comparado no aparelho ou relatado pelo Ique. Os demais ainda não foram comparados.
"App antigo" = feito no `br.clone.camera`, antes do Camera Ultra: conferir se está no build atual.

| Recurso | Quando | No original |
|---|---|---|
| Panorâmica na câmera frontal (miniaturas na orientação certa) | 20/12, fix55 | não tem (conferido 24/12) |
| Panorâmica traseira também em 2x, 3x e 5x | sem registro da data | só 0,6x e 1x (conferido 24/12) |
| Exposições acima de 30 s no Foto, até 50 s | fix38 | para em 30 s (relato do Ique) |
| Bracketing em DNG em todas as lentes, com tela própria (até 7 quadros) | fix54 | não tem |
| RAW Bayer (sem processamento) direto no Foto, nas quatro traseiras e na frontal | fix34–37, fix55 | não conferido |
| Barra ISO / velocidade / EV / foco / WB dentro do Foto, com travas de AF e AE separadas | fix20–28, fix47 | não tem no Foto |
| Seletor de ISO no Foto acima de 3200 (até 6400 sem RAW; ver seção 0) | fix56–57, fix64 | Pro vai de 50 a 3200 (relato do Ique) |
| Rajada sem o limite de 100 fotos, também com RAW ligado (a rajada sai só em JPG) | fix51 | para em 100 (relato do Ique) |
| Gestos para os lados no botão de disparo, configuráveis | fix53 | não conferido |
| Flash com opção Lanterna no Foto; dispara com ISO/velocidade manual | fix50 | não conferido |
| Proporção 16:9 / 4:3 (Open Gate 3840×2880) / 1:1 / Full no vídeo | 19/12; conferido no build atual em 25/12 | não conferido |
| Gravação simultânea: qualquer lente traseira + frontal em 4K, duas traseiras, LOG, estabilização, divisão ajustável | 20/12 | não conferido |
| Vídeo 8K na 0,6x, 1x e 5x nativas, com HDR HLG 10 bits | conferido no build atual em 25/12 | não conferido |
| Zoom até 100x no vídeo 4K 30, pela 5x | 25/12 | não conferido |
| Histograma, zebra, false color e modos de medição no Foto | fix70 | não tem no Foto |
| Abertura e distância focal ao vivo, inclusive com zoom digital, iguais ao EXIF | fix88 | só no Pro |
| ISO máximo (traseiras) e velocidade mínima no automático | fix72 | não tem |
| Frases próprias para o comando de voz, sem gastar CPU | fix86 | só as de fábrica |
| SDR, HDR e LOG num botão só; atalho AEB na barra | fix88 | não tem |
| Fps extras: 720p e 1080p 24/60/120/240, 1440p 60/120, 4K 24/120, 8K 24, frontal 24 e até 120 em 1080p/720p. 240 fps de verdade: 1080p e 720p cravam 240 depois do 1º segundo (720p: fix77 e fix79; ver §1). 1080p 120 sem perdas só na frontal (fix78); na traseira a fix85 preferiu a lente ótica (4,2% e 4,7% perdidos trocando de lente, 25/12) | 18–19/12, fix77–79 | não conferido |
| Timelapse 5x com a lente nativa | 19/12 | não conferido |
| Painel único de estabilização e atalho 1,5x com transição suave | 19/12 | não conferido |
| Zoom 1x / 1,4x (25 e 35 mm) e "zoom livre" na frontal | fix65; 35 mm na fix88 | não conferido |
| Atalhos extras de zoom (0,8 a 50x e personalizado) no Assistant | app antigo | não conferido |
| Abrir a câmera sem pausar a música; comando de voz sem bipes | 19/12 | não conferido |
| Palma exige 1 s antes do timer | 19/12, fix | não conferido |
| Esconder e reativar ícones e modos pelo Assistant | 19/12 | não conferido |
| Ruído e nitidez separados para foto e vídeo | app antigo | não conferido |
| Noturno automático (a "lua") desligado no Foto; Noturno só no modo dedicado | fix44 | escolha do Ique |

### 12.2 Correções e ajustes feitos

- [x] O app volta a abrir com RAW; Foto fixo em 12 MP; botão de proporção no lugar da resolução (fix45).
- [x] Noturno dedicado volta a salvar (fix46); foto preta corrigida, escolha Máximo guardada, lanterna e nitidez (fix52). Em UW, T e ST o Máx tem defeito
  aberto, ver §5.
- [x] *Focus Enhancer* removido (congelava o HAL). Prévia acima de 15x: §9.
- [x] Velocidade e ISO manuais chegam ao pedido da foto (fix47). Tempo manual sem RAW vale até 1 s (fix62); na frontal
  com RAW o DNG passou a sair com o tempo pedido (fix62). Acima de 1 s sem RAW: seção 1.
- [x] Com RAW ligado, tocar na tela e trocar de lente derrubava a câmera: corrigido na fix63 (foto, vídeo, gravação
  simultânea e timelapse conferidos).
- [x] RAW por lente: marcador certo, zoom só no nativo, ajustes por lente (fix48); RAW no Foto volta a salvar em
  1x, 5x e frontal.
- [x] Equivalente 35 mm certo na 3x e 5x (13/23/69/115 mm); EV do toque mais suave com RAW (fix49).
- [x] Flash Desligado/Lanterna/Ligado; brilho máximo só no disparo frontal (fix50).
- [x] Reset fora da barra, roda acompanha o toque duplo (→ AUTO), medição da panorâmica frontal (fix55).
- [x] LOG e estabilização na gravação simultânea (20/12). Prévia em LOG com as duas lentes em pé, sem LUT (fix59);
  gravação em LOG conferida em 25/12: dois arquivos 4K 30 de 10 bits.
- [x] Gravação simultânea sem o botão "Selec. lentes", que só trocava os vídeos de lado (fix59, pedido do Ique).
- [x] Gravação simultânea sem animação nem "flash" ao girar o celular (fix58–60; confirmado pelo Ique em 24/12).
- [x] Seletor de ISO: o topo acompanha a câmera e o RAW (fix64).
- [x] Pinça de zoom no vídeo da frontal, parado e gravando (fix65; o app original recusa, pelo código).
- [x] Enquadramento automático no vídeo sem derrubar a câmera (fix66; a câmera oficial não oferece a função).
- [x] 5x nativo no timelapse (antes gravava em tempo real), verificado em 19/12.
- [x] Sonda de sensores (20/12): no máximo 3 sensores ao mesmo tempo (4 derrubam o serviço de câmera);
  8K nativo confirmado na principal (1x, física 5) em 20/12 e em 0,6x, 1x e 5x em 25/12.
- [x] Retrato traseiro aplicou desfoque em 18/12 (app antigo; ver defeito na seção 1).

### 12.3 Rodadas encerradas (vieram do §0)

- [x] **Próximos passos da passagem de bastão** (25/12):
  - [x] 1. Restaurar o aparelho: Filtros desligados; Foto e Vídeo conferidos no fim dos testes (25/12).
  - [x] 3. Painel de estabilização no 240: "digital" apagada (**fix83**, instalada). Visto falhar antes; depois, apagada no
    720p 240 e 1080p 240, toque ignorado, e acesa e funcionando no 4K 30. Arquivo: `Fx.java` (`digitalApagada`, `stab`);
    backup `java_antes\Fx.java.antes_painel240.java`; chave `debug.clone.vdis240 1` volta ao anterior.
  - [x] 2. Zoom no 120 e no 240:
    - **fix84** (instalada): 120 e 240 passam a mostrar 0,6/1/1,5/2/3/5x (`seamless-zoom-support` na tabela da Samsung). O
      app fechava ao entrar em 1080p 120 ou 4K 120 com o zoom em 0,6x ("There is no selected child button"); não fecha mais.
      No 4K 120 não custa quadros (a frio: 20 perdidos em 468 com a mudança e 22 em 467 sem).
    - **Ótico ou recorte** (medido em 25/12 com `otico_ou_recorte.ps1`): 4K 30 e **4K 120 são óticos** em 0,6/1/3/5x.
      **1080p 240 usa só a principal**: 3x e 5x são recorte, e o 0,6x mostra a mesma imagem do 1x. O 1080p 120 também
      era assim da fix78 à fix84 (sessão de alta velocidade); na fix85 voltou a ser ótico.
    - [x] **fix85** (decisão do Ique, 25/12; instalada): 1080p 120 da traseira voltou à sessão normal e tem lente ótica em
      0,6/3/5x, também gravando (perde alguns quadros, como o 4K 120); no 240 ficam só 1x, 1,5x e 2x. Teste de fumaça do Foto
      completo, 0 fechamentos. Chaves: `debug.clone.hsmin 120` e `debug.clone.zoom240 1`. Detalhes no CHANGELOG.
    - [x] Trocar de lente durante a gravação a 120 (25/12, `troca.sh`): 1x, 0,6x, 3x, 5x e 1x em 1080p e 4K, sempre na lente ótica,
      arquivo único, 0 erros, 0 quedas. Perdidos no clipe inteiro: 1080p 4,2% e 4,7%, 4K 8,5%; maior parada 58 ms.
    - [x] A imagem vermelho-escura na 5x no 1º clipe era o dedo do Ique na lente, para conferir se era ela mesmo (25/12). Sem defeito.
- [x] **Conserto da barra ISO/velocidade/EV/foco/WB que some no Foto** (25/12).
  - Arquivos: `02_codigo_fonte\jv\cam\src\br\clone\Fx.java` (o build compila a cópia em
    `%TEMP%\claude\s\269357473632\scratchpad\jv\cam`); backup em `02_codigo_fonte\java_antes\Fx.java.antes_barrasome.java`.
    Testes: `barra_*.ps1` no scratchpad da sessão.
  - Backup antes das correções da revisão: `java_antes\Fx.java.antes_barrasome_retentativa.java`.
  - Chaves: `debug.clone.probar` (0 desliga a barra). `probarfalha` existiu só nas versões de teste e saiu.
  - [x] Caminho 1: um erro único em `proPlace` zerava `proMgr`; depois de Vídeo → Foto a barra não voltava. Reproduzido
    com a falha forçada (0/5) e corrigido (5/5).
  - [x] Caminho 2: se a barra não encaixava ao ser criada, nunca mais aparecia (`postDelayed` numa view solta não roda).
    Reproduzido (0/5) e corrigido (roda pela janela): 5/5 e os cinco seletores abrem na traseira e na frontal.
  - [x] Revisão do ciclo de vida da barra (agentes só de leitura). Achado principal: **todo retorno de segundo plano
    esvazia a camada onde a barra fica** (`shootingmode.d.g()`), então qualquer falha em recolocá-la aparece ao voltar.
  - [x] Corrigidos, cada um com falha forçada antes e depois:
    - Erro ao criar a barra nunca era refeito: antes 0/5 para sempre; agora recria em 1 s (5/5).
    - Erro no primeiro ciclo do vigia o parava: antes, ao sair e voltar, 0/5; agora 5/5.
    - Posição da barra que falhava não era refeita (só aparecia no registro); agora é reaplicada no passo seguinte.
    - App lento (mais de 6 s): a barra era montada assim mesmo; agora espera o app ficar pronto. A falha visível desse
      caso não foi reproduzida.
  - Sem corrigir (dependem de uma segunda câmera aberta, que o Android não cria para app que não é do sistema, ou são
    só teóricos): modo global não republicado ao voltar; duas telas disputando a barra; painel escondido sem repor;
    uma tela destruída presa na memória.
  - [x] **fix82** (sem código de teste) instalada; APK em `04_apks_e_chave\`; fonte copiada; CHANGELOG registrado.
    Conferido: abrir, sair e voltar, Vídeo → Foto, virar a câmera, abrir do zero na frontal, e o teste em todas as lentes
    com e sem RAW (0 fechamentos).

## 13. Descartado ou suspenso

- [-] 50 e 200 MP (e os defeitos de 24/50 MP): aberto mão em troca de RAW, bracketing e HDR (24/12).
- [-] Noturno automático (lua) no Foto: desligado; Noturno só no modo dedicado (23/12).
- [-] Aprimoramento de foco com a ultrawide: removido (congela o HAL).
- [-] Peak focus (linha verde): deixado de lado.
- [-] Manter lentes extras ligadas em paralelo no Foto: não (23/12).
- [-] Juntar as barras de zoom do JPG e do RAW: não (23/12).
- [-] Clonar/injetar no HAL ou no serviço de câmera: impossível sem root.

**Becos já testados (não repetir sem ideia nova):** fix3 e fix4–fix10 (Focus Enhancer); fix41–43 (JPG HDR + RAW);
fix26 (pontos do AF múltiplo); foco por lente na Gravação Dupla (o HAL ignora); Noturno com quadro de 30 s ou mais
(para em ~21 s); Action Mode acima de 1440p; macro UW 2x; 480p/480fps; HDR10+ UHD60; câmera lenta 3x/5x
nativa; 240 fps na frontal; 200 MP só por pedido comum (entrega 12 MP); passar do limite do ZSL sem RAW trocando o
pedido da foto (disparo de um quadro, `ENABLE_ZSL`, chaves `dynamicshot` zeradas, sem `capturephysicalid`,
`shootingMode` 0, intenção manual — este fecha a câmera).

## 14. Falta testar no aparelho

**Com o Ique (precisa da mão dele)**
- Celular deitado: gestos do disparo e bracketing (AEB).
- Panorâmica varrendo (3x, 5x e frontal); estabilização da panorâmica frontal.
- Uma pessoa em cena: enquadramento automático e pontos do AF múltiplo com o assunto no centro.
- Falar as frases do comando de voz.
- Simultânea: gravar com lanterna e com EV mexido, e girar o aparelho durante a gravação (a19o).

**Sozinho**
- FPS automático no escuro; limites do Auto com o flash Ligado; flash de dia; Noturno Máximo na frontal.
- DNG do bracketing aberto num revelador externo.
- Alta velocidade (1080p 120, 240): compensação de exposição durante a gravação, clipes de vários minutos (aquecimento) e cena escura.
- Velocidade, foco manual e WB por lente com RAW (só o ISO foi medido); 1:1 e Full com RAW.
- Com RAW, foto de 30, 40 e 50 s escolhida na barra do Foto, nas 4 traseiras: EXIF do JPG e do DNG (fix38).
- Com RAW: arrastar a exposição do toque em cena clara (fix49) e usar as teclas de volume na função zoom; o zoom tem de ficar no nativo da lente (fix48).
- Zebra e false color: CPU e temperatura por alguns minutos (fix70).
- Log no 720p 240 e no 1080p 240 (fix79).
- Modo salvo escondido: repetir com Retrato, Vídeo retrato, Comida e Pro (fix86).
- Simultânea em LOG: aparelho deitado e outros pares de lentes, inclusive com a frontal (fix59).
- Itens do app antigo (seção 12.1) no build atual: atalhos extras de zoom.
- **Ajustar foco** (Galeria → Compartilhar): existe no app e foi conferido só no app antigo (17/12). No build atual, abrir uma foto do Retrato, refocar,
  mudar o desfoque, salvar e salvar cópia. Fonte só em smali.
- Prévia acima de 15x em cena real (§9).

**Pendências antigas**
- Gravar em cada modo de estabilização; "Estabilizar vídeo" nas Configurações com o Super estável ligado; Timelapse de estrelas (300); pinça cruzando a 5x
  durante o Timelapse gravando.


## 15. Perguntas para o Ique

- (Filtro criado de foto existente: respondido pelo teste de 24/12 — não dá para consertar; o "+" foi removido na
  fix81, ver seção 1.)
- (Respondida em 26/12) Câmera lenta: fica **opcional** (oculta, religável em "Ícones e modos"), porque é redundante.
- (Respondida em 25/12: a **fusão do Assistant** vem antes dos perfis de cor, logo depois do "Formato" e do LOG no Timelapse.)
- (Respondida em 26/12) **24, 50 e 200 MP voltam, mas só depois que o resto estiver certo**; talvez um modo de alta resolução, se resolver. Deixar para depois.
- (Respondida em 26/12) LUTs: ele tem os `.cube` e vai explicar depois como usar; **nem todos são Samsung e nem todos devem entrar**. Não usar ainda. O caminho está em `04_apks_e_chave\luts_do_ique.txt` (privado).
- (Respondida em 26/12) Botão de brilho máximo: **refazer do zero**.
- (Respondida em 26/12) Predefinições do Pro no Foto: **sim, de forma inteligente** (§2).
- (Respondida em 26/12) ISO com RAW: **gravar no DNG a correção de brilho** (§0).
- (Respondida em 26/12) Verde/magenta: **em todo controle de WB, em todos os modos** (§1).
- (Respondida em 26/12) Pacote `com.samsung.*`: **fazer os testes; se valer a pena, pode renomear**. Testar com um APK à parte, sem desinstalar
  o atual (IDs ocultos, Retrato original de 2 lentes, 50 MP; ver §16). Renomear de vez zera os ajustes e exige mudar câmera e Assistant juntos. **31/12:** o Ique acha que talvez agora valha (4x pela principal, câmera 56); testado com app à parte: a câmera 56 abre, mas o 4x nela sai bem menos nítido que o da 3x. Pelo 4x não vale renomear; o Retrato original de 2 lentes e os 50 MP seguem sem teste. **31/12 (depois):** 50 e 200 MP saem no app de teste pela câmera 0; o recorte 4x dos dois segue bem abaixo da 3x (ver CHANGELOG). **Gemini (resposta_app_17, conferido no log):** no disparo 200 MP da câmera original (cena noturna), o nó `AiHighRes` recebe 3 RAW10 8160x6120 + 1 YUV 4080x3060 e gera o 16320x12240; não entra RAW de 200 MP. Teste possível: pedir RAW10 8160x6120 (`option 0x140002`) na sonda. **Feito 31/12:** o RAW de 50 MP sai (ver CHANGELOG); no 4x fica um pouco acima do 12 MP e abaixo da 3x.
  - [ ] Fazer o teste.
  - **Ique, 26/12:** no mesmo teste, ver se com o nome de pacote da Samsung as **bibliotecas do Expert RAW** (fusão) e as chaves restritas passam a funcionar no nosso app.
- (Respondida em 26/12) Predefinições: **só C1/C2/C3**; o detector de cena já existe, é consertar (§2).
- (Respondida em 26/12) DNG em preto e branco: **abriu em preto e branco no Lightroom**, com o perfil "Camera Ultra PB".
- (Respondida em 26/12) Foto em movimento e botão de cor: ver §1 e §7.
- [ ] GitHub: o Ique **já enviou** ao suporte o texto de `04_apks_e_chave\pedido_suporte_github.txt` (confirmado em 26/12); falta conferir se os
  commits antigos deixaram de abrir.
  (Publicada: fix86; a fix87 e a fix88 só quando ele pedir.)
- (Nota) Arquivos de teste no celular: manter; não apagar nem perguntar de novo (decisão de 19/12, repetida na PASSAGEM); esperar o Ique falar.

---

## 16. Referência técnica (S25 Ultra, Android 17 / API 37)

- **Bloqueado sem root / sem chave Samsung:** `SYSTEM_CAMERA` (Shizuku não dá), injeção no HAL/`cameraserver`, Binder
  interno (`SCameraService`) e SDK v1.
- **Lentes:** IDs públicos 0, 1, 2, 3 e físicas 5, 6, 7. `0` = lógica traseira; `2` UW 13 mm (50 MP); `5` principal
  23 mm (200 MP); `6` 3x 69 mm (12 MP); `7` 5x 115 mm (50 MP); `1` frontal 12 MP; `3` frontal ampla (sem 4K).
  Simultâneas: {0,1} e {0,3}; no máximo 3 sensores; 8K só em 2, 5 e 7. `setPhysicalCameraId()` trava a lente.
- **4 camadas de fallback:**
  - Camada 1 (Camera2): sensores físicos, tamanhos, *high speed* 120/240 fps, RAW 12 MP.
  - Camada 2 (Camera Extensions): neste build só `FACE_RETOUCH`, `BOKEH` e `NIGHT` (sem HDR; `BOKEH` não grava vídeo;
    `NIGHT` sem Off/Auto/Max).
  - Camada 3 (Camera Assistant e app oficial): modos desligados no `camera-feature.xml` podem ser ligados sem código.
  - Camada 4 (nome de pacote `com.samsung.*` + chaves do fabricante): abre IDs ocultos e 50 MP; 200 MP depende de
    bibliotecas nativas. Exige renomear o app: decisão de produto antes.
- **Vídeo retrato:** motor A (`BokehVideoMaker`) não funciona na câmera lógica; motor B (`unihal`) aceita as chaves,
  teste inconclusivo. O desfoque fica gravado no vídeo.
- **Chaves de depuração (`setprop debug.clone.<chave>`):** `fe`, `lua`, `isoforce`, `msforce`, `expsec`, `reqlog`,
  `bkt`, `dofall`, `rawfisica`, `rawsingle`, `frontpano`, `panomode`, `noite*`, `dual*`, `simul`, `probemax`, `z15`,
  `hs`, `hs720`, `sq1088`, `limites`, `isolimite`, `tempolimite`; flags `cl*`.
  - Desligam ou devolvem um recurso: `bkt`, `histo`, `monitor`, `monitorgiro`, `medicao`, `probar`, `loghdr`, `lenteinfo`, `torchauto`, `ponto`, `vdis240`, `zoom120`,
    `zoom240`, `rawfrente`, `rawphys`, `panointent`, `flashhdr`, `flashbright`, `dngev`, `previamax`, `vozvad`, `vozton`, `vozfonte`, `vozmusica`.
  - Só de teste: `hsmin`, `semreset`, `simulaccel`, `simultela`, `simulblur`, `flush`, `frontwb`.
- **Limites de exposição (medido 24/12, fix72):** as chaves `samsung.android.sensor.maxSensitivity` e
  `maxExposureTime` só são obedecidas na foto sem RAW das traseiras; são ignoradas com RAW (streams da lente física),
  no vídeo e na frontal. Na frontal a foto sai com a exposição da prévia, ignorando tempo e ISO do pedido da foto (o
  manual dela funciona porque a prévia também fica manual).
- **Operação:** nunca desinstalar o clone sem perguntar; não acrescentar (*append*) em arquivos no `E:` (o Drive trunca);
  captura de tela com `screencap` + `pull`.
- **Fontes:** `CHANGELOG_AUDITAVEL.md`, `README.md`, `01_documentacao\CONTINUAR_HISTORICO.md`, lista consolidada de
  24/12 e os documentos de 17–20/12 na pasta `apks`.

---

## 17. Ideias futuras (pesquisa offline 27/12 — estudos/APKs + referências web)

- [ ] **Descompressão anamórfica ao vivo + *Frame Guides* de cinema (`Guias.java` / `GuiasCalc.java`):** de-squeeze `1.33×` / `1.55×` / `2.00×` no visor, máscaras `2.39:1` / `2.35:1` / `1.85:1`, *Safe Area*, opacidade e cor configuráveis (ref.: Blackmagic Camera e MotionCam).
- [ ] **Obturador Anti-Tremulação (`Flicker-Free` 50/60 Hz) + Ângulo de Obturador (`180°`):** cálculo pelo FPS ativo e trava/destaque de múltiplos de 60 Hz (`1/60`, `1/120`, `1/240`) no Brasil em `Limites.java`/`Fx.java` (ref.: Blackmagic Camera e MotionCam).
- [ ] **Transição de foco A–B programável (*Rack Focus* / *Focus Tween*):** memorizar dioptrias A e B em `LENS_FOCUS_DISTANCE`, duração 0,5–5 s e `ValueAnimator` com curva *smoothstep* durante a gravação (ref.: MotionCam).
- [ ] **Lupa PiP 3× no foco manual + Flash piscando no timer:** recorte ampliado do quadro ao arrastar o foco manual (ProShot 10 / GCam) e `FLASH_MODE_TORCH` sincronizado ao `CountDownTimer` (GCam).
- [ ] **Melhorias de LUT e cor:** proteção de altas luzes (`smoothstep(0.90, 0.99)` da câmera nativa), grão em 5 pontos de luminância + preservação do `GainMap` Ultra HDR + opção "LUT só no visor" vs. "gravada" (ProShot 10), além de `Fade` e `Split Toning` (LikeAPPro).
- [ ] **DNG: detecção de platô de saturação (`rawPlateauGain`) + lista de exposições AEB no DNG/XMP:** detectar corte real por canal CFA (60%–99,2% do branco declarado) para evitar altas luzes magenta (RawFuse) e gravar a sequência de exposições no DNG fundido (ProRAW).
- [ ] **Modo "Ajustar HUD" (posição salva por Retrato/Paisagem) + 3 botões de função (`F1/F2/F3`):** arrastar `Histo`/`LenteInfo` com posição independente por orientação (DenoSoft) e atalhos `F1/F2/F3` configuráveis (Blackmagic).
- [ ] **Telemetria ao vivo na gravação + Auto-Stop seguro + Toast de mic externo + "Por que está indisponível?":** exibir Mbps medidos no encoder, quadros perdidos, alerta térmico (`PowerManager`), auto-stop seguro (`<5%` bateria / `<2 min` espaço), aviso clicável ao conectar mic USB-C/Bluetooth e explicação clara quando LOG/HDR/240fps bloquear outro botão (MotionCam / DenoSoft / GCam).
- [ ] **Modo "Process Zero" (estilo Halide) para Foto:** chave opcional para capturar DNG/JPG limpo de quadro único, sem *multi-frame* pesado, sem nitidez artificial e sem *tone-mapping* agressivo.
- [ ] **Pad interativo de Estilos (estilo *Photographic Styles* do iPhone 16/17 Pro) + "Preservar ajustes":** controle 2D (Tom × Temperatura) + intensidade sobre os perfis/LUTs, e travas explícitas do último modo, filtro, EV, foto em movimento e RAW entre aberturas.
- [ ] **Canon UI (baixa prioridade):** avançar Fases A/B de `DIRETRIZES_UI_CANON.md` usando o pacote já pronto em `apks\Canon\canon-samsung-skin\` (76 ícones + 12 telas + tokens XML) e `01_documentacao\mockups\canon_ui\`.
- [ ] **Modo criativo "Zoom Burst / Push Zoom" (longa exposição):** capturar 10–15 quadros em `0,5–1,5 s` com rampa automática de zoom (`1x → 2,5x` ou `2x → 0,6x`) e empilhamento radial mantendo o centro nítido (ou *zoom blur* radial computacional).
- [ ] **Óptica Virtual 23 mm → 46 mm (futuro / pós-`UltraRAW`):**
  - **Fase 1 (barata, Foto e Vídeo):** shader GPU de *de-warping* 2D calibrado + vinheta e *character* (PSF leve) no recorte 2x.
  - **Fase 2 (Foto, médio/alto):** bokeh físico em espaço Linear FP16 pré-*tone mapping* (luzes especulares > 1.0) com mapa de profundidade monocular INT8 na NPU (Dual Pixel não é exposto no Camera2 público da Samsung; estéreo multi-lente limita recursos na sessão lógica; 4K60 estável fica inviável sem *Optical Flow* pesado).
  - **Fase 3 (junto ao `UltraRAW` Linear DNG 1.7):** embutir mapa de profundidade no formato padrão (`DynamicDepth` / *Matte* em `SubIFD`) para ajuste reversível de abertura virtual.
- [ ] **Super-Resolução Multiframe (MFSR) em domínio Bayer (12 MP → ~48 MP, futuro / pós-`UltraRAW`):** capturar rajada rápida de 8–15 quadros `RAW_SENSOR` (12 MP, usando o micro-tremor natural da mão — estilo MotionCam / Google Handheld MFSR) + alinhamento subpixel em Vulkan/NPU + rejeição de fantasmas + projeção em grade 2× (~48 MP em Linear DNG / `UltraRAW`), ganhando resolução real sem *demosaicing* tradicional e redução de ruído ~$\sqrt{N}$ em luz média/baixa. *(Anotar limite real: no Samsung S25U sem pacote `com.samsung.*`, checar antes o teto real de FPS contínuo do stream `RAW_SENSOR` em `ImageReader` e processar por faixas/tiles para não estourar RAM.)*
