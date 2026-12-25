# Lista de prioridades — Camera Ultra (`br.camera.ultra` + `br.camera.ultraassistant`)

Atualizada em 25/12/2026, já com os itens da `lista_unica_consolidada_camera_app.md` (que ficou como estava).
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

> **Passagem de bastão (25/12): ler [PASSAGEM_DE_BASTAO.md](PASSAGEM_DE_BASTAO.md).** O Ique mandou continuar em 25/12
> (nova sessão), seguindo os próximos passos desse arquivo.

### Ordem de trabalho (25/12; o Ique deixou por minha conta e pediu os perfis de cor nas prioridades)

1. **(feito) fix86:** voz sem gastar CPU, frases à escolha, Câmera lenta escondida e proteção do modo salvo.
2. **Testes do que já está pronto, sem código:** trocar de lente gravando a 120; taxa de bits pelo `flags.txt`; FPS automático no
   escuro; zoom 30x e 100x no vídeo; 8K com HDR; Timelapse 5x; Simultânea em LOG; limites do Auto com flash; um DNG por lente.
3. **Perfis de cor (prioridade do Ique):** um perfil (preto e branco) no JPG e no RAW, para provar que combinam no Lightroom;
   medir se a curva de tom e a matriz valem no vídeo gravando; LOG com cópia já com o LUT aplicado (SDR ou HDR), LUT próprio e embutidos;
   depois os seis estilos.
4. **Foto manual:** velocidade acima de 1 s sem RAW (ligar o RAW com aviso na traseira, parar em 1 s na frontal); balanço de branco
   da frontal nos extremos.
5. **Vídeo, o que falta pouco:** travar o balanço de branco gravando; tela de taxa de bits; "Tocar AF/AE" no Vídeo; FPS automático.
6. **Tela:** círculo preto no flash frontal, botão de brilho máximo, grades extras.
7. **Sessão de testes com o Ique** (girar, andar, varrer, folha impressa, algo distante) e conserto do que ela apontar.
8. **Barras, modos e zoom:** gerenciador de modos, Timelapse, esconder controles gravando, lente ao abrir, nomes em mm ou X.
9. Panorâmica, pastas, controles manuais no Vídeo, menu de áudio.
10. **Enquadramento automático próprio** com LOG e HDR em todas as lentes (antes, medir se a câmera aceita mover o recorte).
11. **Motor próprio de fusão RAW:** bracketing, HDR com RAW, Noturno com RAW, astrofotografia.
12. Gravação dupla, pesquisa e modos novos; visual Canon aos poucos.

- [x] **Comando de voz sem gastar CPU** (**fix86**, instalada em 25/12): o app ouve com um detector próprio e só manda ao
  reconhecedor do Google o trecho curto que parece comando. Reconhecedor de 38% para 0% de um núcleo em silêncio. Detalhes,
  chaves e backups no CHANGELOG.
  - [ ] O Ique confirma no uso, falando ("capturar" é a que ele mais usa). "Xis" curto passa perto do limite do detector.
- [x] **Frases de voz à escolha** (fix86): dois campos em "Ícones e modos" (foto e vídeo), separadas por vírgula. Testado com "olha
  o passarinho". Falta uma frase própria de vídeo.
- [x] **Esconder a Câmera lenta** (fix86): escondida por padrão; a chave "Modo Câmera lenta" em "Ícones e modos" traz de volta.
  Corrigido junto: o app não abria quando o modo salvo estava escondido.
  - [ ] O Ique confirma se fica assim.
- [ ] **Conferir na câmera oficial os itens pendentes** (pedido do Ique, 25/12; só olhar). Visto até agora:
  - Vídeo: no topo Flash, Superestável, Tamanho, Exposição, HDR e Log; no painel rápido, Proporção e Gravações duplas. Não tem
    ISO, velocidade, foco nem WB no Vídeo comum: isso só existe no Vídeo Pro.
  - Opções de áudio ficam nas Configurações, assim como "FPS automático" (30 e 60 fps) e "Salvar em arquivos separados".
  - Timelapse: Flash, Exposição, Velocidade e HDR; zooms 0,6/1/2/3/5. Sem Log, como o nosso hoje.
  - Retrato: Iluminação, Efeitos, zooms 1/2/3/5. Vídeo retrato: Tamanho, HDR, Efeitos, zooms 1/2. Panorâmica: só 0,6x e 1x, sem
    frontal.
  - Falta: Noturno, Gravação dupla e digitalização de documentos.
- [ ] **Próximos passos da passagem de bastão** (25/12, em andamento):
  - [x] 1. Restaurar o aparelho: Filtros desligados; Foto e Vídeo conferidos no fim dos testes (25/12).
  - [x] 3. Painel de estabilização no 240: "digital" apagada (**fix83**, instalada). Visto falhar antes; depois, apagada no
    720p 240 e 1080p 240, toque ignorado, e acesa e funcionando no 4K 30. Arquivo: `Fx.java` (`digitalApagada`, `stab`);
    backup `java_antes\Fx.java.antes_painel240.java`; chave `debug.clone.vdis240 1` volta ao anterior.
  - [~] 2. Zoom no 120 e no 240:
    - **fix84** (instalada): 120 e 240 passam a mostrar 0,6/1/1,5/2/3/5x (`seamless-zoom-support` na tabela da Samsung). O
      app fechava ao entrar em 1080p 120 ou 4K 120 com o zoom em 0,6x ("There is no selected child button"); não fecha mais.
      No 4K 120 não custa quadros (a frio: 20 perdidos em 468 com a mudança e 22 em 467 sem).
    - **Ótico ou recorte** (medido em 25/12 com `otico_ou_recorte.ps1`): 4K 30 e **4K 120 são óticos** em 0,6/1/3/5x.
      **1080p 240 usa só a principal**: 3x e 5x são recorte, e o 0,6x mostra a mesma imagem do 1x. O 1080p 120 também, desde
      a fix78 (sessão de alta velocidade); sem essa sessão ele é ótico nas três lentes.
    - [x] **fix85** (decisão do Ique, 25/12; instalada): 1080p 120 da traseira voltou à sessão normal e tem lente ótica em
      0,6/3/5x, também gravando (perde alguns quadros, como o 4K 120); no 240 ficam só 1x, 1,5x e 2x. Teste de fumaça do Foto
      completo, 0 fechamentos. Chaves: `debug.clone.hsmin 120` e `debug.clone.zoom240 1`. Detalhes no CHANGELOG.
    - [ ] Falta: trocar de lente durante a gravação a 120.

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
  - Aparelho: os Filtros do Assistant foram ligados para teste (estavam desligados): restaurar.

- [x] **ISO manual na foto e topo de cada lente no seletor = o que ela realmente aplica** (pedidos do Ique, 24/12).
  - O seletor não fecha mais o app no topo (fix57, conferido nas quatro traseiras e na frontal). Começa no piso de cada
    lente: 0,6x em 20, 1x em 12, 3x em 50, 5x em 32, frontal em 25. Hoje vai até 12800 em todas.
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
  - [ ] Se o Ique quiser: com RAW, parar o seletor no ganho de cada sensor, ou gravar no DNG a compensação de brilho.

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
  - [ ] **Acima de 1 s sem RAW** ainda sai com 1 s e ISO mais alto. Com RAW o tempo longo vale.
  - [ ] Visto uma vez, sem repetir: 1 foto na 0,6x saiu no automático apertando logo após mudar.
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
  - [ ] Se o Ique quiser um controle verde/magenta junto do Kelvin: a oficial não tem (o modo Pro deste aparelho só
    oferece o Kelvin). Na frontal é simples, porque o app já controla os ganhos; nas traseiras seria preciso sair do
    Kelvin da Samsung e usar ganhos próprios.
- [~] **Video Pro:** travamento e atraso ao entrar no modo: não reproduzido em 25/12. A primeira imagem chega em ~0,7 s
  (na oficial, 0,8 s), tanto logo depois de abrir o app quanto vindo do Vídeo, com os controles já na tela; a prévia
  entra a 30 fps sem engasgo (maior intervalo 50 ms). Se voltar, anotar o que estava ligado (HDR, LOG, resolução).
- [x] **Enquadramento automático** (aba de vídeo): o app fechava ao ativar com o vídeo HDR ligado. Corrigido na
  fix66 (o enquadramento desliga o HDR e o devolve ao sair). Falta conferir se ele acompanha bem uma pessoa.
- [~] **Primeira exposição ao abrir** travada até tocar na tela: não reproduzido em 24/12. Abrindo o app (traseira e
  frontal, com e sem RAW), o brilho da prévia foi igual antes e depois do toque, e o pedido sai com a exposição
  automática ligada e destravada. Testado só numa cena parada com pouca luz; se voltar, anotar a cena.
- [~] **Ícone de estabilização** mostrando "ligada" estando desligada: não reproduzido em 24/12 (desligada no painel,
  4K120, frontal depois do super estável e reabrir o app: o ícone acompanhou o estado). Ao reabrir, a estabilização
  volta para Suave de propósito. Se acontecer de novo, anotar o que foi feito antes.
- [ ] **Retrato:** desfoque não funciona na traseira (Foto) nem no Vídeo retrato; iluminação de estúdio quebrada na
  frontal. Em 18–19/12 o retrato traseiro chegou a aplicar desfoque (motor estéreo próprio, `Stereo.java`, lentes 1x+3x
  físicas 5+2): conferir no build atual. "Iluminação de estúdio" é a extensão `FACE_RETOUCH`.
- [ ] **Digitalização de documentos** na interface de foto não funciona.
- [x] **Live Photo** desliga sozinha ao ligar o RAW, e o contrário (24/12, traseira e frontal). O ícone ficava amarelo
  depois que o RAW a desligava: corrigido (fix67).
  - [ ] "Erro na câmera" visto uma vez nessa troca, na primeira abertura depois de instalar. Não voltou em mais de 10
    repetições; se acontecer de novo, anotar o que estava ligado.
- [ ] **Prévia diferente da foto:** estouro e oscilação de exposição, principalmente na frontal; alinhar o HDR ao vivo e
  a nitidez do visor com o arquivo.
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
- [ ] **Câmera lenta 3x/5x usa recorte digital da 1x**, não as lentes nativas (ver seção 15). O Ique pensa em **tirar o modo
  Câmera lenta** (25/12), já que o Vídeo grava em 120 e 240. Diferença: a Câmera lenta captura a 120 e salva já devagar (2,5 s
  viram 10,3 s a 30); o Vídeo a 240 sai em velocidade normal e se desacelera na edição. Dá para só esconder em Ícones e modos.
- [x] **Comando de voz gasta bateria e esquenta** (resolvido na fix86, ver "0. Em andamento"; medido em 25/12): com a câmera aberta, o reconhecedor do Google fica
  em ~48% de um núcleo, reiniciando a cada ~8 s; na tela inicial, 0%. A oficial usa o motor da Samsung
  (`com.sec.facatfunction`), que o nosso app não alcança (pede captura de áudio privilegiada). Os outros reconhecedores do
  aparelho (`asi`, `dev`) não têm português (erro 13). Opções: desligar o comando de voz nas configurações da câmera;
  ou escutar só quando houver som, mandando o áudio ao reconhecedor (precisa testar falando).
  - **Pedido do Ique (25/12), prioridade:** resolver esse consumo contínuo de CPU. Afeta bateria e temperatura, e o
    aquecimento derruba os quadros em 120/240 (visto no 1080p 120 em estado térmico 3). Só escutar quando houver áudio,
    ou otimizar o ciclo, evita esquentar o aparelho durante qualquer uso da câmera.

## 2. Fundir o Pro no Foto e tirar o modo Pro (objetivo principal)

Já no Foto: barra ISO/velocidade/EV/foco/WB, travas de AF e AE separadas (só na traseira), RAW e bracketing.

- [x] Trazer o **histograma** para o Foto (fix69; no canto de cima à direita, onde fica no Pro). Um toque abre e
  fecha; começa fechado e lembra a escolha. Conferido nas quatro traseiras (com e sem RAW), na frontal e no vídeo.
  - [ ] Conferir o giro do quadro com o celular deitado.
- [x] Trazer **zebra** e **false color** (fix70; o app desenha por cima da prévia, igual à câmera oficial). False color
  conferido em todas as lentes, com e sem RAW, e na frontal; zebra na 1x.
  - [x] Zebra conferido em cena clara (25/12, fix79, EV +4) nas quatro traseiras e na frontal: listras nas áreas
    estouradas.
  - [ ] Zebra com o celular deitado (precisa girar o aparelho).
- [x] Trazer os **modos de medição:** pontual, matricial e centro ponderada (fix68; ícone no topo da Foto). Conferido
  nas quatro traseiras e na frontal; com RAW, só na 1x. Tocar na tela continua medindo no ponto tocado.
  - [x] Conferido em cena clara (25/12, fix79), sem toque na prévia, nas quatro traseiras sem RAW e na frontal: pedido
    e EXIF certos nos três (matriz 2/1, centro 0/2, ponto 1/3). O ponto muda a exposição na 0,6x (+0,3 EV), 1x (+0,6),
    5x (−0,4) e frontal (+2); na 3x não mudou. Matriz e centro deram igual nesta sala.
  - A escolha se mantém ao reabrir o app (conferido). O ponto tocado continua valendo ao trocar o modo, até o brilho
    da cena mudar: a câmera oficial faz igual.
- [x] Esconder o modo Pro e não reabrir nele (fix70). Volta pela chave "Modo Pro" em "Ícones e modos".
  - [ ] As "predefinições salvas" do Pro não existem no Foto: trazer, se fizer falta.

## 3. Camera Assistant: limites no modo Auto

Vale para a câmera inteira (foto e vídeo), menos nos modos que precisam de tempos especiais, como o Noturno.
Já existe algo parecido no Assistant; melhorar.

- [~] ISO mínimo e máximo quando está em Auto. **ISO máximo feito na fix72** (50 a 6400, com e sem RAW, nas
  traseiras). ISO mínimo: o aparelho não tem essa chave.
- [~] Obturador mínimo e máximo quando está em Auto (velocidade mínima e ISO máximo em todos os modos, inclusive na
  frontal). **Velocidade mínima feita na fix72** (1/1000 a 1/4). Velocidade máxima: não tem chave.
  - [x] Frontal: velocidade mínima vale (até 1/60).
  - [-] Frontal: ISO máximo não tem como (a foto sai com a exposição da prévia).
  - [-] Vídeo: o aparelho ignora os limites (medido na gravação). Só haveria com exposição manual, como no Vídeo Pro.
  - [ ] Com RAW a prévia não mostra o limite (a foto aplica); em cena muito escura o JPG sai mais escuro que a prévia,
    porque o manual com RAW para em ISO 3200.
  - [ ] Conferir com o flash automático/ligado e em 24 MP.

## 4. RAW e recursos do ProShot

- [ ] **Redução de ruído e nitidez no RAW**, como no ProShot (editável depois). Chave no menu da câmera ou no
  Assistant, junto da nitidez/redução de ruído do JPG (que hoje só afeta o JPG). O ProShot faz isso com as chaves do
  pedido (`HOT_PIXEL_MODE`, `SHADING_MODE`, `COLOR_CORRECTION_ABERRATION_MODE`, `DISTORTION_CORRECTION_MODE`,
  `STATISTICS_LENS_SHADING_MAP_MODE`, `TONEMAP_MODE`): estender `br.clone.Tune`.
- [ ] **Perfis de cor no estilo Picture Styles da Canon** (pedido do Ique, 25/12): escolher um perfil (padrão, retrato,
  paisagem, neutro, fiel, preto e branco etc., com ajuste fino) que valha para o JPG **e também fique salvo no RAW**, não
  só como filtro do JPG. Caminho a testar: gravar no DNG um perfil embutido (`ProfileName`, `ProfileToneCurve`,
  `ProfileHueSatMap`/`ProfileLookTable`), sem alterar os dados do sensor, para poder trocar ou tirar na revelação. Só
  aparece em programas que leem o perfil do DNG (Lightroom/Camera Raw); outros podem ignorar. Conferir se o JPG e o DNG
  aberto no Lightroom ficam parecidos.
- [ ] **Os mesmos perfis de cor no vídeo** (pergunta do Ique, 25/12: usar o LOG ou o HDR com outro perfil). Viável; usar a mesma
  definição de estilo da foto. Visto no aparelho em 25/12: as câmeras anunciam curva de tom própria (512 pontos) e matriz de cor
  (`tonemap` 0, `colorCorrection` 0); o app já aplica tabela 3D na prévia do LOG (`Lut`). Ordem proposta:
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
  - Falta do Ique: os arquivos `.cube` que ele quer embutir.
- [ ] **"Melhorar automaticamente"** do ProShot (age no JPG capturado junto do RAW): ver o que faz e se serve.
- [ ] **Botão de brilho máximo** da tela durante o uso do app, ligado ou desligado pelo usuário. Há uma versão feita no
  outro PC a portar; soma-se ao brilho máximo no disparo frontal (fix50) e no Noturno frontal, como o original faz.
- [ ] **HDR junto do RAW:** um modo em que o alcance dinâmico do HDR da Samsung venha junto do RAW, mesmo que por outro
  caminho ou com captura mais lenta. Testar fundir 3 quadros do bracketing RAW num JPG final. (As tentativas fix41–43
  de juntar JPG com HDR e RAW não ficaram: erro -38 fecha o app, -32 *broken pipe*.)
- [ ] **Metadados do DNG:** `NoiseProfile`, `BaselineExposure` e níveis de preto/branco dinâmicos (corrigidos em parte em
  18/12; conferir no build atual). Teto do HAL sem permissão de sistema: 12 MP (4080×3060).
- [ ] **RAW de verdade (Bayer sem processamento)** em todo lugar em vez do RAW linear, juntando técnicas do Open
  Camera/ProShot com o bracketing.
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
- [ ] **Fusão dos quadros do bracketing:** ver como o `EB CAMERA.apk` (pasta `apks`) funde os quadros e aproveitar no
  HDR junto do RAW e no light painting.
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

## 5. Noturno e flash

- [ ] **Noturno com RAW** empilhado em longa exposição, sem mexer no que já funciona.
- [ ] **Testes de flash e lanterna no Noturno:**
  - primeiro quadro com flash + quadros longos sem flash, fundidos; ou flash só no último quadro;
  - intensidades da lanterna durante o Noturno;
  - lanterna fraca/média/forte em quadros do meio;
  - tempo de captura diferente em cada quadro.
- [ ] **Flash frontal:** círculo preto maior (pixels apagados) em volta da câmera frontal quando a tela acende, para a
  luz não vazar na lente e tirar nitidez.
- [ ] **Empilhamento no Noturno** em 0,6x, 3x e 5x: desde a fix46 essas lentes salvam com um quadro só.
- [ ] Novo Noturno dedicado como modo de **astrofotografia** (funções do Expert RAW). Para empilhar 20 a 60 quadros,
  considerar binning por software 2×2 (~3 MP, ~75% menos memória); não serve para 4K/8K nem para o Auto de dia.

## 6. Panorama

- [ ] **Estabilização**, principalmente na frontal, que sai sempre tremida.
- [~] **Exposição automática** durante a varredura, com opção de travar exposição/foco. A fix55 corrigiu só a medição
  da prévia na frontal.
- [ ] **Explicar ao Ique** como o panorama funciona hoje (vídeo cujos quadros são fundidos?) e se dá para usar
  8K, 4K ou HDR para ter mais resolução final.
- [~] **Panorâmica na 3x e 5x:** o botão existe no nosso app (conferido em 24/12); falta testar a varredura, que exige
  mover o aparelho.

## 7. Vídeo e timelapse

- [ ] **Controles manuais no vídeo normal** (consertar e trazer os do Video Pro; conferir sempre a câmera oficial).
- [ ] **Travar o balanço de branco** depois que a gravação começa.
- [ ] **Obturador mais lento que 1/30** no vídeo.
- [ ] **FPS automático:** em pouca luz baixar para 24 fps e voltar quando a luz aumentar (compilado em 19/12, nunca
  testado gravando).
- [ ] **Menu de áudio no topo** (todas as opções de microfone e monitoramento do Video Pro).
- [ ] **Chave "Tocar AF/AE"** no modo vídeo (aba Foco do Assistant).
- [ ] **Timelapse em LOG:** ver se já grava em LOG; se não, ativar.
- [ ] **Timelapse:** mover o botão de duração máxima para a barra superior e remover a barra inferior.
- [ ] **Seletor por resolução (8K / 4K / 1440p / 1080p / 720p) com os fps válidos de cada uma**, inclusive 8K 24/30 e
  30/60 nos demais. Hoje: 720p 24/60/120/240, 1080p 24/120/240, 1440p 30/60/120, 4K 24/120, 8K 24, frontal 24/120
  (25 fps saiu por quebrar). 8K só nas lentes 0,6x, 1x e 5x (não na 3x); o atalho 1,5x some no 8K.
- [ ] **Vídeo HDR 8K no modo Auto** (já gravou HLG 10 bits 8K num build anterior; falta expor no Auto e confirmar).
- [ ] **Enquadramento automático com LOG e HDR, na frontal e na traseira, e em todas as lentes** (pedido do Ique, 25/12):
  hoje faltam também a 3x e a 5x. O que já se sabe: com o HDR (10 bits) o aparelho recusa a configuração da câmera
  (erro -19), por isso a fix66 desliga o HDR enquanto o enquadramento está ligado; a câmera oficial não tem a função no
  vídeo, então não há o que copiar. Caminho a estudar: enquadramento próprio (achar a pessoa e mover o recorte da lente em
  uso), que não dependeria do modo da Samsung. Ainda falta conferir se o atual acompanha bem uma pessoa (§1).
- [ ] **Quick Record:** estabilização desligada e inversão dos gatilhos rajada ↔ segurar (ver seção 15).
- [ ] **Action Mode em 2,8K / 4K** (hoje para em 1440p; a tentativa `ss4k` de 18/12 deu 0 quadros e foi revertida).
- [ ] **Atalho rápido de estabilização com 4 níveis:** Desligada / Suave / Forte / Extrema. Já existe o painel único
  (Desligado / Suave / Super estável / Trava de horizonte); faltam o atalho e esses nomes. Conferir na 3x, 5x e frontal.
- [ ] **LUTs:** carregar LUTs próprias; escolher quais aparecem (inclusive as do Log); gravar o clipe com a LUT aplicada.
  Referência: curvas de tom do ProShot (`TONEMAP_MODE`) como perfil LOG sem processamento próprio.

## 8. Gravação simultânea / dupla

- [ ] **Seletor de lentes com as câmeras ao vivo**, como no app oficial da Samsung; se não der para reproduzir,
  deixar como está.
- [ ] **LUT na prévia em LOG das duas lentes** (opcional): hoje a Simultânea mostra o LOG cru, sem LUT (fix59).
- [ ] **Unificar** a gravação dupla do menu inferior com o modo dedicado (hoje a do menu só grava em 1080p, sem 4:3
  nem 1:1; o jeito de escolher o layout dela é bom).
- [ ] **Fundir o vídeo duplo no vídeo normal**, com os controles do Pro separados para lente 1 e lente 2.
- [ ] Gravar **horizontal e vertical** ao mesmo tempo, em arquivos separados, com guia central.
- [ ] Testar ligar **Single Take / Dual Recording** pelo Camera Assistant (estão como `enable="false"` no
  `camera-feature.xml`); é teste sem código.
- [ ] **Vídeo retrato em todas as lentes, inclusive 0,6x.** A extensão de bokeh não grava vídeo e o motor nativo fecha a
  câmera; o motor `unihal.videoBokeh*` aceita as chaves mas o teste saiu preto: repetir em cena iluminada com movimento.

## 9. Zoom, ZSL e processamento

- [ ] **Reativar o processamento de zoom de longa distância** e observar o pós-processamento do app padrão de 10x a 100x.
- [ ] Depois de 20x/30x o app padrão parece usar redução de ruído/multiframe com ZSL mais forte: conferir o algoritmo
  de zoom antes da captura e a **estabilização de zoom**.
- [ ] Observar o pós-processamento de fotos do app nativo em geral.
- [ ] **ZSL (Zero Shutter Lag):** estudar como funciona e em quais modos o usuário pode usar (ver o 1º defeito na
  seção 1).
- [~] Prévia acima de 15x (travava o recorte): corrigido no código em 21/12; falta confirmar em cena real.

## 10. Interface, lentes e Assistant

**Interface e disparo**
- [ ] Mover os controles da barra inferior para o topo; barra inferior removida ou expandindo na vertical com os atalhos
  de zoom e lentes.
- [ ] Ocultar controles na gravação (evitar toque acidental nas lentes ao focar).
- [ ] Barra de zoom mais curta entre mínimo e máximo (como no iOS), sem precisar puxar até o fim.
- [ ] Tocar em qualquer lugar da tela para capturar.
- [ ] Capturar com sorriso ou detecção de pessoa (a palma já existe).
- [ ] **Comandos de voz com frases à escolha** (pedido do Ique, 25/12): cadastrar outras frases para foto e para vídeo (tela no
  Assistant), além das atuais ("xis", "foto", "capturar", "sorria"; "gravar", "filmar"). Fazer junto do comando de voz sem
  gastar CPU (§0 e §1).
- [ ] Sliders rápidos de saturação, nitidez e contraste (foto e vídeo); chave rápida de HDR no Foto.

**Lentes e distância focal**
- [ ] Nomes em mm ou em X, à escolha (1,5x já grava 35 mm no EXIF, fix75). Padrões 13, 23, 69 e 115 mm (já corrigidos
  no EXIF na fix49, frontal 3,3 mm); opcionais 16, 20 (UW), 28, 35, 50, 90 (W), 70 (T, no lugar do 69),
  120 (ST, no lugar do 115), 150, 200, 250, 300, 450, 500, 600 e 2300 mm (ST).
- [ ] Mostrar a distância focal equivalente durante o pinça/arraste.
- [ ] Atalhos configuráveis ou barra contínua marcando cortes sem perda (0,6x: 13 e 18 mm; 1x: 23, 35, 46 e 92 mm;
  3x: 69 mm; 5x: 115, 230 e ~285 mm).
- [ ] Lente/zoom padrão ao abrir; travar a lente atual; atalhos de zoom personalizados (juntar com os atalhos extras
  0,8 / 1,2 / 1,5 … 50x + personalizado num sistema só).
- [ ] **Macro** (2x na UW com foco manual): a tentativa de 18/12 falhou (o HAL troca para a 1x) e foi removida; só
  retomar com outro caminho.
- [ ] **Retrato na 0,6x.**
- [ ] **Modo esporte** (1/500 s ou mais rápido): o modo nativo não está no app; caminho por Camera2 próprio, com AF
  contínuo e escolha do quadro mais nítido.

**Assistant**
- [ ] Presets no topo: 0 (sem redutor, nitidez e suavização), 1 (só nitidez), 2 (redutor, nitidez, suavização média),
  3 (idem, suavização alta).
- [ ] Nitidez, suavização e redução de ruído **por lente** (foto e vídeo). A separação foto × vídeo já existe.
- [ ] HDR: Auto, Desligado, Ligado (forte) e Máximo (bracketing -3/0/+3, inclusive em paisagem).
- [ ] Gerenciador de modos (aba Mais): ligar/desligar cada modo; câmera lenta fundida ao vídeo.
- [~] Velocidade mínima de obturador e ISO máximo também na frontal: velocidade mínima feita (fix72); ISO máximo não
  tem como (seção 3).
- [ ] **Taxa de bits** do vídeo configurável (máx./alta/média/baixa); `Fx.vbr` compilado, nunca testado gravando.
- [ ] Menu de **perfil de cor** (SDR / HDR / LOG) e menu único de resoluções/proporções (8K, 6K, Open Gate).
- (Pastas de salvamento: ver seção 4.)

## 11. Pesquisa e sem urgência

- [ ] Modo margem de segurança: gravar 0,6x como backup da lente em uso; melhorar o enquadramento automático com zoom
  óptico + digital.
- [ ] Super estável e trava de horizonte na 3x, 5x e frontal; liberar zoom até 100x no vídeo.
- [ ] Binning 12 MP → 3 MP e uso do sensor de alta resolução só para recortes (64-em-1 não existe no sensor; é binning
  por software 2×2, +1 EV de sinal/ruído).
- [ ] Do Blackmagic (só a técnica, sem bibliotecas deles): taxa de bits, 8K/6K/Open Gate, perfis SDR/HDR/LOG, LUTs.
- [ ] Fundir o Expert RAW ao Foto (RAW comum ou Expert RAW).
- [ ] Modo VHS (Rare Vision): recriar o visual em shader próprio (o original está em `libvhscam.so`).
- [ ] Integrar o Camera Assistant dentro do app de câmera (hoje é APK separado).
- [ ] Cor igual entre foto e vídeo, principalmente tom de pele (ver `equalização de preview` na pasta `APKS`; causa
  provável: HLG10 na prévia, nitidez, redução de ruído, curva de tom, matiz e saturação).
- [ ] Glitch e Color Point no vídeo retrato: recriar em shader (as chaves nativas não funcionam neste app).
- [ ] Retrato traseiro: na 3x usar o par 3x + 1x; bordas mais finas; bokeh na prévia pela GPU; IA nas bordas de cabelo.
- [ ] Recriar em Camera2 modos que sumiram: Esporte, Foco seletivo, Som e foto, Foto 360, GIF/Drama/Apagador/Melhor
  rosto. Câmera lenta 960 fps não existe no hardware: usar 1080p240 / 4K120 com interpolação.
- [ ] **Inspiração Nokia Pro Camera / Smart Cam / Action Shot** (ver [Nokia_Pro_SmartCam_ActionShot_Viabilidade.md](Nokia_Pro_SmartCam_ActionShot_Viabilidade.md) e mockups em `mockups/`):
  - [ ] **Grades extras no visor:** Proporção Áurea, Mira (*Crosshair*) e Quadrado (`View.onDraw` sobre a prévia).
  - [ ] **Modo Smart Burst (8–10 quadros + editor pós-clique em Java):** **Best Shot** (seleção automática/manual do quadro mais nítido) e **Remover Objetos Móveis** (mediana/máscara contra *photobomb*).
  - [ ] **Action Shot (Drama):** compor múltiplas posições do assunto em movimento numa única foto, ligando/desligando quadros da sequência (com opção de *fade*).
  - [ ] **Motion Focus e Melhor Rosto (Change Faces):** desfoque direcional de fundo no assunto móvel e troca de expressões faciais entre quadros da rajada.
  - [ ] **Usar Foto em Movimento (Live Photo / Motion Photo MP4 no SEF) como fonte alternativa:** viável via `MediaExtractor`/`MediaCodec` para **Best Shot** retroativo (antes do clique) e **Melhor Rosto** sem modo dedicado (só sem RAW, `fix67`; quadros extras saem em resolução de vídeo ~2–3 MP vs. 12 MP da rajada).
  - [ ] **UX opcional estilo Nokia Pro + Moto X (`wFED_jXdvr4`):**
    - [ ] **Modo "Visor Limpo" anti-toque acidental:** esconde menus fixos (inclusive durante gravação), combinando **roda radial na borda esquerda (Moto X)** para ajustes rápidos (Flash, Timer, Grade, Smart 10Q) com **arcos concêntricos na borda direita (Nokia Pro)** para ISO/Velocidade/EV/Foco/WB.
    - [ ] **Tocar na tela para fotografar / segurar para Smart Burst** + deslizar da borda direita para abrir a Galeria e *slide-to-zoom*.
- [ ] **Repaginação Visual Canon EOS R-Series (`canon_ui`) — [BAIXÍSSIMA PRIORIDADE: fazer aos poucos ao longo dos itens mais importantes, sem atrasar bugs ou recursos centrais]** — seguir [DIRETRIZES_UI_CANON.md](DIRETRIZES_UI_CANON.md) e [mockups/canon_ui/README.md](mockups/canon_ui/README.md):
  - [ ] **Fase A (Skin Canon + Assistant):** aplicar tokens `#000000`/`#C4161C`/`#4AB8FF`, anel L-Series no obturador, lente ativa em `#C4161C`, barra Pro Canon, ícones `ic_canon_ultra_*` + `canon-samsung-skin`, e repaginar `br.camera.ultraassistant` nas 5 guias coloridas (Tela 05).
  - [ ] **Fase B (HUD & Dupla Canon):** mãozinha IS `#34D058`, nível eletrônico, grades extras (Áurea/Mira/Quadrado), e Gravação Dupla Canon (Tela 04).
  - [ ] **Fase C (Visor Limpo Híbrido):** chave no Assistant alternando Tela 03 (Barra Pro) ↔ Tela 06 (Roda Radial Moto X + Arcos Pro).
  - [ ] **Fase D (Smart Burst Editor):** `SmartBurstActivity` nas 5 guias coloridas Canon (Tela 02).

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
| Rajada sem o limite de 100 fotos, também com RAW ligado | fix51 | para em 100 (relato do Ique) |
| Gestos para os lados no botão de disparo, configuráveis | fix53 | não conferido |
| Flash com opção Lanterna no Foto; dispara com ISO/velocidade manual | fix50 | não conferido |
| Proporção 16:9 / 4:3 (Open Gate 3840×2880) / 1:1 / Full no vídeo | 19/12, app antigo | não conferido |
| Gravação simultânea: qualquer lente traseira + frontal em 4K, duas traseiras, LOG, estabilização, divisão ajustável | 20/12 | não conferido |
| Vídeo 8K na 1x e na 5x nativa, com HDR HLG 10 bits | app antigo | não conferido |
| Fps extras: 720p 24/60/120/240, 1080p 24/120/240, 1440p 60/120, frontal 24/120. 240 fps de verdade: 1080p e 720p cravam 240 depois do 1º segundo (720p: fix77 e fix79; ver §1). 1080p 120 sem perdas desde a fix78 | 18–19/12, fix77–79 | não conferido |
| Timelapse 5x com a lente nativa | 19/12 | não conferido |
| Painel único de estabilização e atalho 1,5x com transição suave | 19/12 | não conferido |
| Zoom 1x / 1,5x e "zoom livre" na frontal | 18/12, app antigo | não conferido |
| Atalhos extras de zoom (0,8 a 50x e personalizado) no Assistant | app antigo | não conferido |
| Abrir a câmera sem pausar a música; comando de voz sem bipes | 19/12 | não conferido |
| Palma exige 1 s antes do timer | 19/12, fix | não conferido |
| Esconder e reativar ícones e modos pelo Assistant | 19/12 | não conferido |
| Ruído e nitidez separados para foto e vídeo | app antigo | não conferido |
| Noturno automático (a "lua") desligado no Foto; Noturno só no modo dedicado | fix44 | escolha do Ique |

### 12.2 Correções e ajustes feitos

- [x] O app volta a abrir com RAW; Foto fixo em 12 MP; botão de proporção no lugar da resolução (fix45).
- [x] Noturno dedicado volta a salvar (fix46); foto preta, "Máximo" salva, lanterna e nitidez (fix52).
- [x] Prévia acima de 15x e *Focus Enhancer* no Noturno sem travar o HAL.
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
  gravação em LOG não repetida depois da mudança.
- [x] Gravação simultânea sem o botão "Selec. lentes", que só trocava os vídeos de lado (fix59, pedido do Ique).
- [x] Gravação simultânea sem animação nem "flash" ao girar o celular (fix58–60; confirmado pelo Ique em 24/12).
- [x] Seletor de ISO: o topo acompanha a câmera e o RAW (fix64).
- [x] Pinça de zoom no vídeo da frontal, parado e gravando (fix65; o app original recusa, pelo código).
- [x] Enquadramento automático no vídeo sem derrubar a câmera (fix66; a câmera oficial não oferece a função).
- [x] 5x nativo no timelapse (antes gravava em tempo real), verificado em 19/12.
- [x] Sonda de sensores (20/12): no máximo 3 sensores ao mesmo tempo (4 derrubam o serviço de câmera);
  8K nativo confirmado na 5x.
- [x] Retrato traseiro aplicou desfoque em 18/12 (app antigo; ver defeito na seção 1).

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

- Gravação simultânea: gravar em LOG depois do fix59.
- "BKT DNG" com o celular deitado (fix60).
- Celular deitado: gestos do disparo e bracketing.
- DNG do bracketing aberto num revelador externo.
- Noturno Máximo na frontal.
- Flash de dia; brilho máximo no Noturno frontal. (A lanterna durante a gravação liga e desliga: conferido em 25/12
  no 1080p 120.)
- Alta velocidade (1080p 120, 240): compensação de exposição durante a gravação, clipes de vários minutos
  (aquecimento) e cena escura.
- Panorâmica com o aparelho em movimento; estabilização da panorâmica frontal.
- Velocidade, foco manual e WB por lente com RAW (só o ISO foi medido); 1:1 e Full com RAW.
- Pontos do AF múltiplo desenhados com o assunto no centro.
- Itens do app antigo (seção 12.1) no build atual: atalhos extras e zoom frontal além de 1x/1,5x. (8K, HDR,
  proporções e fps extras conferidos em 25/12; ver CHANGELOG, "Testes de vídeo".)
- Timelapse 5x nativo no build atual.
- Taxa de bits (`Fx.vbr`), FPS automático, timelapse em LOG, zoom até 100x no vídeo.

## 15. Perguntas para o Ique

- Posso apagar os arquivos de teste que ficaram no celular (vários GB de DNG e rajadas)? Não apago sem o seu OK.
- 50/200 MP e Noturno automático (lua Off/Auto/Max) no Foto: continuam descartados? No S25U o seletor nativo é só
  ligado/desligado; o "Max" é do S26U.
- (Filtro criado de foto existente: respondido pelo teste de 24/12 — não dá para consertar; o "+" foi removido na
  fix81, ver seção 1.)
- Câmera lenta: escondida na fix86 (religável em "Ícones e modos"). Fica assim?
- Quick Record: qual gesto vira rajada e qual vira segurar?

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
- **Limites de exposição (medido 24/12, fix72):** as chaves `samsung.android.sensor.maxSensitivity` e
  `maxExposureTime` só são obedecidas na foto sem RAW das traseiras; são ignoradas com RAW (streams da lente física),
  no vídeo e na frontal. Na frontal a foto sai com a exposição da prévia, ignorando tempo e ISO do pedido da foto (o
  manual dela funciona porque a prévia também fica manual).
- **Operação:** nunca desinstalar o clone sem perguntar; não acrescentar (*append*) em arquivos no `E:` (o Drive trunca);
  captura de tela com `screencap` + `pull`.
- **Fontes:** `CHANGELOG_AUDITAVEL.md`, `README.md`, `01_documentacao\CONTINUAR_HISTORICO.md`, lista consolidada de
  24/12 e os documentos de 17–20/12 na pasta `apks`.
