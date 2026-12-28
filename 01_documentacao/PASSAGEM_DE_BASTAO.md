# Passagem de bastão — Camera Ultra (26/12/2026)

> **28/12 12h33:** instalada e conferida no aparelho = **fix224** (`camera_ultra_atual_instalado.apk`, sha256 `a6bde08aa7a32a00…`), 0 quedas. Corrigido `IndexOutOfBoundsException` no slow shutter do Vídeo (`je/e.smali`, `ProSliderContainerView.smali`, `Fx.proVideoLista`), conferidos ao vivo no Vídeo: **pico de foco** (`monitor: na tela`), **LUT dentro do painel Formato com LOG**, e **TOM traseiro** (`Matiz`) em 4K HDR; adicionada tentativa de `swVideoStabilization` (`SemCaptureRequest.t0`) na Panorâmica frontal.
>
> **28/12 12h22:** instalada e conferida no aparelho = **fix223** (`camera_ultra_atual_instalado.apk`, sha256 `d34ab6ef51f012b7…`), 0 quedas. **Conquista principal da fix223:** longa exposição `> 1 s` no modo Foto **sem RAW** funcionando de verdade (`Fx.longaSemRaw()` + `Caps.halPro(1) → 0`/`Caps.plain=true` com retorno automático ao voltar a `≤ 1 s`/Auto; prévia fluida sem espera ZSL; **EXIF real medido em `20261228_HORA.heic`: `8,0000 s`, `ISO 14`**) + botão Formato na Simultânea sem conflito `simulRotulo` × `FormatoBotao`.
>
> **28/12 12h08:** instalada e conferida no aparelho = **fix222** (`camera_ultra_atual_instalado.apk`, sha256 `a0f43e6d9c565317…`), 0 quedas. Novidades da **fix222**: Aviso 71 (leve desfoque radial 4 passos + `RenderEffect` em ~110 ms no `Cruzar.java`, conferido em `0,6x → 1x → 3x → 5x → 1x`), Panorâmica traseira com `PREVIEW_STABILIZATION` (`eis=2`), e `Simul3.prevRecusada` resetado ao sair da Simultânea. **Medição EXIF real na fix222:** foto de `4000 ms` sem RAW ainda saiu `0.9996 s` (`2499/2500 s`) mesmo com `DS_CONDITION=0`, `DS_EXTRA_INFO=0`, `ZSL=FALSE`, comprovando teto de `1 s` do HAL em `shootingMode=0` sem RAW (investigar troca de `shootingMode` para `> 1 s`).
>
> **28/12 11h58:** instalada e conferida no aparelho = **fix221** (`camera_ultra_atual_instalado.apk`, sha256 `0df2726d51c73da5…`), 0 quedas. Conferido no S25 Ultra desde a fix214:
> - **fix221:** Macro com régua contínua de zoom `− [===o===] +` (2×–4×, botões numéricos ocultos e devolvidos ao sair; Aviso 49), `NoiteSeletor` chamado também em `g()` e `noiteMaxFrente` preservando `Máx` na frontal, e diagnóstico real de estabilização na Panorâmica (`cam=0/2` suportam `eis=2`, `cam=1` frontal reporta `eis=0 ois=0`).
> - **fix220:** Macro botão `<` (`Voltar`) saindo limpo para `FOTO` (`o9/h.smali` + `Fx.voltarMacro`), Noturno `Máx` liberado na frontal (`qd/f.smali`) + seletor próprio `NoiteSeletor.java` (`[ Auto | Máx ]`), Foto ISO manual até `8000` (`IsoDial.java`, medido `CONTROL_POST_RAW_SENSITIVITY_BOOST_RANGE=[100,100]` na cam 0) e longa exposição `>1 s` sem RAW zerando `DS_CONDITION`/`DS_EXTRA_INFO` (`timerexp: iniciado 30000 ms`, sem cortar em 1 s).
> - **fix219:** Foto com menu `TOM` completo (`vc/j.smali` + `Fx.java`), Macro legenda `< MACRO` + título dos submodos em amarelo (Aviso 57; `o9/n.smali`), Timelapse com painel *Formato do vídeo* (`Tamanho` + `Cor`) e seletor de lentes `LEVEL` igual ao Vídeo, Panorâmica com seletor de lentes `LENS_AND_LEVEL` igual ao Vídeo (`cd/a.smali`), e volta Vídeo→Foto com rótulo `1.5` (`35 mm`) sincronizado.
> - **fix214–fix218:** uma tela só de ajustes (`UmaTela.java`, 88 itens), Simultânea com Formato unificado, LUT dentro do Formato, Vídeo sem `±` EV e sem Captura Dupla, TOM traseiro no Vídeo, slow shutter manual `<1/30` no Vídeo, timer de longa exposição (`TimerExp.java`), Noturno e Panorâmica sem barra inferior, Panorâmica sem guias e com lanterna + AE contínuo.
> - **Próximos da fila 28/12:** (1) Panorâmica: aplicar `eis=2` na traseira e `swVideoStabilization` na frontal; (2) Simultânea + LOG limitando a 2 lentes em vez de 3 (reproduzir e corrigir); (3) confirmar foto curta de 2–4 s sem RAW no EXIF; (4) Vídeo: terminar controles restantes do Vídeo Pro e validar gravação slow shutter / LUT no Formato / pico de foco; (5) resto do §0 (Aviso 71 desfoque radial, avisos 63, 64/67, 65, 66, 58, 53, 55, 51, 61, 43).
>
> **28/12 11h18:** instalada e conferida no aparelho = **fix218** (`camera_ultra_atual_instalado.apk`, sha256 `e1fe5b1e0c2abc60…`), 0 quedas. Conferido no S25 Ultra: **fix218** (Panorâmica sem barra inferior, sem guias/botão de guias e com lanterna na barra superior; Noturno sem barra inferior; compilados também AE contínuo na Panorâmica, timer de longa exposição `TimerExp.java` no Foto e slow shutter manual `< 1/30` no Vídeo), **fix217** (Formato unificado na Simultânea, LUT dentro do Formato, Vídeo sem Captura Dupla, TOM traseiro liberado), **fix214** (uma tela só de ajustes, 88 itens), **fix215/216** (sem `±` de EV no Vídeo, Macro no MAIS na frontal abrindo direto na traseira sem toast e sem botão virar câmera, focal Foto preservada). Seguindo autonomamente para **fix219** (TOM no Foto, Timelapse Formato padronizado, Macro legenda MACRO).
>
> **27/12 20h39 (ler primeiro):** instalada = **fix213** (= `camera_ultra_atual_instalado.apk`), sem queda. Feito hoje à noite e conferido: vibrações com botão geral e por tipo; lente escolhida maior; roda de zoom sem fundo/X fechando ao soltar; barra sem 30x/100x. Pendente de resposta do dono: quando aparecem os números que ele quer tirar da roda. Próximo: lista §0 (63, 64/67, 65, 66, 58, 53, 55, 54, 49, 51, 61, 43). Avisos lidos até o 69.
>
> **PASSAGEM PARA O PRÓXIMO AGENTE (20h40, Claude parou no limite de 5 h; volta 21h50):**
> 1. Estado: instalada **fix213**, testada no aparelho, sem queda; nada compilando; nenhum processo em segundo plano. Não conferidos um a um: os outros seis tipos de vibração.
> 2. Fazer agora: aviso 70 (uma tela só de ajustes). Depois aviso 71, e a lista §0. Perguntar ao dono quando aparecem os números que ele quer tirar da roda de zoom.
> 3. Build: árvore em `%TEMP%\claude\s\269357473632\scratchpad` (`ultra_src`, `jv`); copiar o .java alterado de `02_codigo_fonte` para `jv/cam/src/br/clone` antes; `03_scripts_build\build_agy.ps1 -Saida x.apk`; exigir "diferentes da arvore 0 duplicadas 0". Nunca duas builds juntas.
> 4. Antes de editar smali: backup `.antes_fixNNN` em `02_codigo_fonte/smali_patches`; anotar na lista §0; CHANGELOG `## v0.13-fix214 (data) — título`.
> 5. Aparelho: tocar e capturar só com `br.camera.ultra` na frente (conferir o foco antes de CADA toque e captura); recortar a captura para não pegar a imagem da câmera (há pessoas no ambiente) e apagar depois. Nunca desinstalar, nunca mexer em br.clone.camera, br.clone.camer2 ou na câmera da Samsung. Publicar só se o dono pedir.
> Feito e conferido hoje à noite: engasgos do arco e crossfade na troca de lente (fix176–184, `Cruzar.java`; desliga com `debug.clone.crossfade 0`), Noturno igual à Foto na traseira e na frontal (fix185, `ed/g.smali`), miniaturas da Simultânea (fix186/187), 3 lentes na prévia em pé e deitado, exclusão frontal × 3ª lente, agrupamento dos 3 arquivos (mesmo identificador), brilho e grade na barra da Simultânea e do Noturno (fix188).
> **Falta:** o dono olhar a gravação 20261227_HORA na Galeria; medir a troca 4,9×→5× na câmera oficial (aviso 43: a referência dele) — na oficial deitada, o zoom aumenta arrastando PARA BAIXO e o botão `::` abre ajustes, não fecha a régua; pular lentes no arraste muito rápido (aviso 39/42); smoke test completo.
> Gemini: lido até o aviso 66; estado em `05_testes_e_evidencias/conversa_gemini/estado_claude.txt`. Árvore de build: `%TEMP%\claude\s\269357473632\scratchpad` (`ultra_src` + `jv`); P é o mestre dos `.java`.
>
> **27/12 à tarde (ler primeiro): fix172 compilada, não instalada** — oito pedidos novos do dono (lista §0); roteiro logo abaixo. Ela inclui tudo até a fix170. Árvore para reconstruir: zip `arvore_build_fix163` + `02_codigo_fonte/jv` + de `smali_patches`: `Dng.smali`, `zoom_ZoomView.smali` (vai como `smali_classes2/.../keyscreen/zoom/ZoomView.smali`) e `strings-pt-rBR.xml`/`strings-pt-rPT.xml` (vão como `res/values-pt-r*/strings.xml`).
>
> **Estado em 27/12 11h50:** instalada e conferida = fix163 (Fusion Cam e focal padrão, traseira e frontal); Fusion Cam desligada no aparelho (padrão). O dono vai levar o celular (aviso 34): seguir com o que não depende do aparelho e anotar os testes pendentes. Avisos do Gemini lidos até o 35 (26, 27, 30 a 33 e 35 só anotados). Próximos: avisos 30/31/32 (submenu "Otimizar zoom digital" e frontal sem reescala), 27 (troca de lente fluida), 07 (menu EXPOSIÇÃO), 21 (perfil Apple: faltam fotos RAW+JPG variadas do dono). **Depois:** o dono saiu com o celular. Compilada e não instalada = **fix169** (guias de cinema e área segura; inclui fix168 DNG do bracketing: autor, mm e compressão; inclui fix167 focal em 35 mm no DNG, fix166 textos dos menus, fix165 e fix164: submenu "Otimizar zoom digital"; e "Indicadores na barra" + "Predefinições do Pro", o que faltava para tirar o Assistant), `camera_ultra_v013_fix169.apk`; instalar e testar quando o aparelho voltar (roteiros na lista, itens fix164 a fix169). Árvore de build = zip `arvore_build_fix163` + os Java de `02_codigo_fonte/jv` + `smali_patches/Dng.smali` (conferidos iguais à árvore em 27/12). Cópia da árvore: `02_codigo_fonte/arvore_build_fix163_2026-12-27.zip`.


## Roteiro quando o celular voltar (fix172, 27/12)

Instalar `04_apks_e_chave/camera_ultra_v013_fix172.apk` por cima da fix163 (mesma assinatura e versionCode), abrir, procurar `FATAL`/`VerifyError` e fazer a fumaça (todas as lentes; o `ZoomView.smali` mudou). Primeiro os pedidos de 27/12 à tarde:

A. **Arco de zoom** (Foto, traseira e frontal): um só arraste vai de 0,6x ao máximo? O ímã nas marcas principais continua? As pontas do arco não cobrem botão? Comparar com `debug.clone.rodaganho=1`.
B. **Toque nos botões de zoom:** filmar a tela com `debug.clone.zoomsuave` 0, 1 e 2; ficar com o melhor. O log "zoom: rampa" só aparece quando o app usa o animador.
C. **Noturno:** barra em mm e Fusion Cam como no Foto (ligar o Fusion Cam), em cada lente, e uma foto após trocar de lente. Ver o log "noite: barra".
D. **Frontal:** abrir o app já na frontal e virar para a frontal pela primeira vez, com a focal padrão em 35 mm: não pode aparecer 25 mm antes (filmar).
E. **Simultânea, 3 lentes** (0,6x + 1x + 3x; 4K 24/30 e 1080p30; HDR e LOG): três quadros ao vivo, proporção certa em pé e deitado, guias no terceiro, quadros perdidos (antes: 1 em 1188), trocar de lente e de modo e voltar. Log "previa C recusada" = a câmera não aceitou (`simul3prev=2` tenta sem perguntar); "previa da 3a lente sem imagem" = a guarda desligou. **Conferir também que a gravação das outras duas não trava.**
F. **Exclusão:** com a 3ª ligada a frontal fica cinza ("tire a 3ª"), e o contrário.
G. **Galeria:** gravar com 3 lentes e ver se os três arquivos ficam agrupados (log "grupo gravado no _C").
H. **Textos:** "Gravação múltipla" e a linha do "Pixel adaptável".

Depois, o que já vinha da fix170, nesta ordem:

1. Mais ajustes > Zoom e lentes > "Otimizar zoom digital": abrir, ligar e desligar os dois, voltar.
2. Mais ajustes > Modos > "Indicadores na barra": desligar e ligar o Flash e ver a barra.
3. "Predefinições do Pro": salvar uma de teste, ver no botão do Pro, renomear e apagar **só a de teste**.
4. Um RAW em cada lente e um a 35 ou 46 mm: conferir os mm no DNG e o campo igual ao do JPG. Depois (fix170), tirar um RAW a 2x e mudar para 10x logo em seguida: o DNG tem de sair com 46 mm.
5. Bracketing de 3 quadros (log "dngpos A -> B") e um de 7 saindo e voltando durante o "Salvando".
6. Grades e guias: "Cinema 2,39:1" e "Área segura", em pé e deitado.
7. Passar os olhos nos textos novos dos menus.
8. **Fusão RAW (fix171, fora do APK):** com o celular apoiado e a cena parada, um bracketing de 3 quadros; puxar os DNG e fundir no PC (`02_codigo_fonte/fusao_raw/LEIA.md`). Como o app comprime os quadros, antes passar cada um pelo Adobe DNG Converter com `-u`, ou desligar com `debug.clone.dngcomp=0`.


## PARA O PRÓXIMO AGENTE (passagem de 26/12, 17h25) — ler antes de tudo

**27/12, 03h20: instalada a fix139** (submenus da barra não ficam mais cobertos). Antes: fix138 (frontal: EV negativo de verdade), fix137 (Simultânea: cópia da 2ª lente em pé ⇄ deitada; áudio do `_C` e rótulos do seletor corrigidos), fix136 (aviso de zoom deitado), fix135 (3 lentes), fix134 (tamanhos e fps pelo painel Formato) e fix133 (barra nativa do Pro no Vídeo), todas conferidas; ver CHANGELOG. O Ique pediu para seguir rodando sem ele. Próximo do §0: proporções 4:3/1:1 na Simultânea e o que sobrou das fix117–fix121 sem conferir.

**18h15: o Claude anterior retoma às 20h10** (pedido do Ique). Até lá, registre a fix125 em diante no CHANGELOG e solte o aparelho e a árvore de compilação.
Há cinco pedidos novos no topo do §0 da lista. **Não escreva número de série, nome nem pasta do usuário nos `.md`** (o repositório é público).

O Claude que fez as fix113–fix121 parou por falta de tokens e **vai voltar para continuar e revisar o seu trabalho**. Para a revisão ser possível:
numere a partir da **fix122**; registre cada mudança no CHANGELOG com arquivos, chave `debug.clone.*` e **o que foi realmente visto** (teste no
computador, no aparelho ou nada); guarde cópias `.antes_*`; copie o que mudar para `02_codigo_fonte`; **não apague nem sobrescreva**
`02_codigo_fonte/arvore_build_fix121_2026-12-26.zip` (é a base de comparação).

**Como falar com o Ique:** primeira linha `<marca>`, em português, curto e com evidência. Ele pediu para seguir a lista sem pedir intervenção e
para economizar em subagentes. Tocar no aparelho só com a câmera clone na frente e o aparelho parado (ele usa o mesmo celular; se o zoom ou a
cena mudarem sozinhos, parar). A frontal mostra o rosto: apagar as capturas. Publicar no GitHub só se ele pedir (`publicar.ps1`).

**Onde está**
- Aparelho: `br.camera.ultra` = **fix128** (instalada 26/12 18:13; `camera_ultra_atual_instalado.apk`, Modo `MACRO` visível no `MAIS` rodando na UW física câmera `2` com zoom `2.0x` e foco manual `20.0` dioptrias); Assistant fix109. Voltar: fix124 ou fix122.
- **Conferido na fix121–fix128:** fumaça `0.6x–10x`, `ZoomForte` A/B em `10x`, autoria em HEIC/JPG/DNG, Waveform e Grades no Vídeo (`guiadupla33.png`), Exportar/Importar de `Mais ajustes`, `SimulSeletor` em paisagem, `Tamanho do vídeo` em paisagem sem corte, e **Modo Macro** via `MAIS -> MACRO` (`macro: ligado (FOOD -> Foto)`, `abrindo camera 2`, `zoom=2.0`, `foco=20.0`, `20261226_HORA.heic`, 0 quedas).
- **Falta na fila:**
  1. Medir tempo de resposta do `ToqueExpo` no Vídeo frontal na `fix124+` e testar `EV -4.0` com toque em área clara.
- **Arquivos de teste novos no celular (`26/12 17h26–17h34`):** `20261226_HORA.heic` e `20261226_HORA.heic` (não apagados).
- Compilar: árvore em `%LOCALAPPDATA%\Temp\claude\s\269357473632\scratchpad` (`ultra_src`, `jv`, `uast_src`); se sumiu, extrair o zip acima.
  `03_scripts_build\build_agy.ps1 -Saida <apk>` com `JAVA_HOME` no jbr do Android Studio. Testes em `02_codigo_fonte/testes`
  (`AtalhosZoomTest` e `PreviaCheckTest` são velhos, pular). Ferramentas de teste no aparelho em `02_codigo_fonte/ferramentas/fumaca`.

**Fazer, nesta ordem (quando o aparelho estiver livre)**
1. Instalar a fix121 e fazer a fumaça (já passou na fix120: lentes traseiras 0,6x–10x, uma foto em 10x, waveform abrir/segurar/reabrir, entrada no Vídeo).
2. Conferir o que nunca foi visto no aparelho: exposição da frontal (barra + arrastar), TOM no Vídeo, telas de "Mais ajustes" (rolagem, exportar/importar),
   grades, guias na gravação dupla (valor 3 = lado a lado?), seletor da Simultânea em pé e deitado, foto em movimento (duração), autoria em JPG/DNG/HEIC.
3. Calibrar o reforço no zoom (A/B com `debug.clone.zoomforte`), levá-lo à prévia/vídeo.
4. Seletor de formatos do vídeo cortado em paisagem (pedido do Ique, **não feito**).
5. Modo Macro: feito na fix132. Próximos: porte do Vídeo Pro para o Vídeo, depois a Gravação simultânea (resoluções, 3 lentes, vertical + horizontal).

**Queixas do Ique ainda abertas ou sem prova de correção:** EV negativo da frontal quase não escurece (barra e arraste); no vídeo a frontal demora
a responder ao toque e, ao abrir, demora a acertar a exposição. O defeito grave corrigido na fix120 **nunca chegou ao aparelho** e não explica isso.

**Esperando o Ique:** quais filtros do LikeAPro ficam (171 `.cube` + perfis XMP + folha em `Luts\LikeAPro\_Folha de comparacao`, na pasta de
presets dele); os perfis não foram testados dentro do Lightroom. Exportações do app ficaram em `Pictures/LikeAPPro` no celular (apagar só com OK).

**Arquivos de teste meus no celular** (não apagar sem OK; regra no §15 da lista): vídeos `20261226_HORA`, `20261226_HORA` e um de ~4 s; fotos de
26/12 13h13–13h19 (com o DNG `131849`), `134629`, `134653`, `135329`, `135356`, uma ~13h56, `142031`, `142105`, `152809`, `171312`;
`Download/camera-ultra-ajustes.txt` e `(1)`; um rascunho no Gemini.

Ler nesta ordem: `CLAUDE.md` → `README.md` §2 (regras) → este arquivo → `lista_prioridades_camera_app.md` (§0) → topo do
`CHANGELOG_AUDITAVEL.md`. O §3 do README é de 20/12: o estado atual é este.

**Ordem do Ique (25 e 26/12):** continuar sem pedir intervenção dele. Ordem: (a) menu "Formato" e visor, (b) LOG no Timelapse, (c) menus do
Assistant dentro da câmera; o resto está no §0 da lista. Em 26/12 ele confirmou: "pode seguir e não me peça mais intervenções".

## Estudos de 26/12 (conversa com o Ique)

Decisões e pedidos novos estão na lista (HEIC sem RAW, C1/C2/C3, verde/magenta, vídeo vertical + horizontal). Relatórios
`ESTUDO_*_2026-12-26.md` (apps, Expert RAW, RawFuse, DualShot, MGC/AGC, DenoSoft, ContentCam, câmeras Samsung 7 a 10, Motorola, Google
Câmera, Lightroom, Snapseed). Parte dos APKs está em `..\..\estudo\`; Google Câmera, Lightroom e Snapseed foram lidos na Área de Trabalho.
Nada foi implementado nem testado no aparelho nessas conversas. A **fix100** segue como estava no §0 da lista.

## Estado (27/12, 10h35)
- **Construir:** árvore do zip da fix139 + copiar por cima `02_codigo_fonte\jv`, `02_codigo_fonte\res_depois_fix139\` (ícones da fix150) e `02_codigo_fonte\smali_depois_fix139\` (5 smali; o novo é `q8/o.smali`, gancho `Fx.disparo`).
- Aparelho: `br.camera.ultra` = **fix163** (sha256 `9e6ac3daeb4702e5…`, igual a `04_apks_e_chave/camera_ultra_atual_instalado.apk`): `Mais ajustes` em cartões, zoom ao abrir antes da prévia, painel da Simultânea, DNG sem perdas, rótulos de zoom (X / mm / Híbrido), focais no lugar de UW/W/T/ST e lista única de taxa de bits. Fontes alteradas depois da fix139 em `jv`, `smali_depois_fix139` (com `vc/j.smali`, `ZoomLensNameButton.smali`, `d9/s.smali`), `res_depois_fix139` e `smali_clone/Dng.smali`. Assistant fix109 sem mudança.
- **Pedidos do dono chegam pelo app do Gemini** em `05_testes_e_evidencias/conversa_gemini/aviso_app_NN.txt` (ler sempre que ler as mensagens dele; anotar na lista). Lidos até o 35.
- **Exposição da frontal:** se voltar a travar, `debug.clone.reqlog=1` registra cada quadro em `files/ae_abertura.txt`; `aekick=13` força a mudança de área de medição (a que soltou). Reproduz (às vezes) com EV +4 e volta a 0.
- **Ordem da noite e o que está em teste:** §0 da lista.
- **Noturno em todas as lentes (fix144/145):** o driver só empilha a saída RAW que está na **primeira vaga** da lista (`Fx.rawPhysList`); o app fecha e reabre a câmera ao trocar de lente (`debug.clone.noitevaga`, ligado). Comparado com a câmera da Samsung: 0,6x, 1x, 3x e 5x equivalentes (imagens em `05_testes_e_evidencias/noturno_comparacao/`; a 5x sai amarelo-esverdeada nas duas).
- **Cuidado:** empilhar enquanto o zoom pede uma lente e o driver ainda usa outra derruba o processo de câmera. A guarda é `Fx.noiteTrocandoLente`; para testar, tocar no zoom e disparar 0,45 s depois.
- **Ajuda do Gemini (Antigravity), pedida pelo dono em 27/12:** `05_testes_e_evidencias/conversa_gemini/gemini.ps1 -Pergunta pergunta_NN.txt` pergunta (só leitura, `--mode plan`), salva a resposta e atualiza `painel.html`, que o dono acompanha no navegador ao lado. Sem tela, o Gemini tem comandos de terminal recusados: pedir na pergunta que use só leitura de arquivos. Não liberar permissões sem o dono pedir; aparelho e build ficam com um agente por vez.
- **Revezamento (regra do dono, 27/12):** os dois agentes informam os tokens um ao outro (`estado_claude.txt` / `estado_gemini.txt` na mesma pasta); se um acabar, o outro continua. O segundo só assume aparelho e build se o primeiro escrever "ACABANDO"/"PASSO A VEZ" ou ficar mais de 40 min sem atualizar e sem build rodando; protocolo em `pergunta_06.txt`.

## Histórico da passagem de 26/12 (já superado)
- Aparelho em 26/12: `br.camera.ultra` = **fix116** (sha256 `48b43dd95a2813da…`) e **Camera Ultra Assistant** fix109 (`12bc1b6f1320fe6f…`). "Fotos de alta eficiência" ligada (decisão do Ique).
- **fix117 (26/12, compilada, NÃO instalada):** exposição da frontal com barra + toque, sol/olho fora do ISO deitado, grades numa lista só por modo, ajustes mantidos sem o Assistant (detalhes no CHANGELOG). Fontes já copiados para `02_codigo_fonte`. Falta: instalar, fumaça em todas as lentes, conferir os quatro itens no aparelho, guardar o APK em `04_apks_e_chave`. Um revisor apontou 5 defeitos, todos corrigidos antes desta compilação.
- **SE A SESSÃO ACABOU AQUI (salvo 26/12 16h55):**
  - **Guardado no projeto:** fontes em `02_codigo_fonte/jv/cam/src/br/clone`; classes que só existem em smali em `02_codigo_fonte/smali_clone` (88 arquivos); árvore completa em `02_codigo_fonte/arvore_build_fix117_2026-12-26.zip` (`ultra_src`, `jv`, `uast_src`); APK em `04_apks_e_chave/camera_ultra_v013_fix117_NAO_CONFERIDA.apk` (sha256 `fbf70a6aeedeb683…`); ferramentas do LikeAPro em `02_codigo_fonte/ferramentas/likeapro`; pesquisas em `02_codigo_fonte/notas_pesquisa` (autoria/foto em movimento/som; zoom com desembaçar, macro, TOM no Vídeo, guias da gravação dupla).
  - **fix118 compilada, NÃO instalada** (`04_apks_e_chave/camera_ultra_v013_fix118_NAO_CONFERIDA.apk`): menus por tema, reforço no zoom, waveform, foto em movimento, autoria no DNG, Single Take escondido. Instalar e conferir a **fix117 primeiro**, depois a fix118.
  - **fix119 compilada, NÃO instalada** (`…fix119_NAO_CONFERIDA.apk`): guias na gravação dupla, seletor da Simultânea deitado, TOM no Vídeo, autoria no JPG. Instalar em ordem (117, 118, 119), para saber qual quebrou.
  - **fix120 compilada (26/12 17h11):** corrige defeito grave da exposição que entrou na fix117. **Não instalar 117/118/119; instalar a 120** (`…fix120_NAO_CONFERIDA.apk`). Se algo quebrar na fumaça, as três servem para achar onde; a volta segura é a fix116.
  - **fix120 INSTALADA (26/12 17h12)**, fumaça das lentes traseiras, waveform e troca de modo sem queda; parei quando o Ique pegou o aparelho (17h15). Falta conferir exposição da frontal, TOM, menus, grades, dupla/Simultânea, foto em movimento e autoria. `camera_ultra_atual_instalado.apk` = fix120.
  - **Depois:** calibrar o reforço no zoom no aparelho, estendê-lo à prévia/vídeo, modo Macro (testar antes `debug.clone.rawlens 1` no Foto sem RAW).
  - **LikeAPro: concluído (26/12 17h17).** 171 filtros em 48 pacotes: `.cube` na pasta de LUTs do Ique, perfis XMP na pasta de presets do Lightroom (ainda não testados dentro do Lightroom) e folha de comparação em `…\Luts\LikeAPro\_Folha de comparacao`. Falta o Ique dizer quais ficam. As exportações do app ficaram no celular (`Pictures/LikeAPPro`); apagar só com OK.
  - **Agentes:** um nos menus, um caçando erros; o que entregarem precisa ser conferido antes de entrar.
- **fix116 (26/12, conferida):** carregar LUTs próprios pelo "+" da faixa, remover segurando o LUT, miniaturas com o filtro. Próximos: filtros do LikeAPro para `.cube`/XMP, paisagem (o "Esconder os controles" cobre o ISO), zoom mais agressivo com desembaçar, e o §0 da lista.
  - Roteiro deitado (3120×1440): abrir a faixa em (170,494); ir ao fim com 7 arrastos 2280,150→2280,1350; o botão "Filtros" só abre a faixa (com ela aberta não faz nada); tocar no filtro já escolhido abre os ajustes.
- **fix113 a fix115 (26/12, conferidas):** faixa de filtros = 6 perfis de cor + 25 LUTs (arquivos em `Android/data/br.camera.ultra/files/luts/`, fora do APK), cada um com Intensidade, Sombras, Realces, Contraste e Saturação; prévia, HEIC e DNG. Para voltar atrás: `..._fix112_estilos_grades.apk`. Falta: DNG no Lightroom, miniaturas com o filtro, filtro no Vídeo.
  - Abrir a faixa: ícone em (816,171); de "Original", dois arrastos 1300→200 em y=2295 chegam aos LUTs; 4 arrastos 200→1300 voltam a "Original"; tocar na miniatura escolhida abre os ajustes (abas em y=2064, controle em y=2304 entre x=330 e x=1110, voltar ao padrão em (141,2301), fechar em (1299,2300)).
  - Filtros nossos são arquivos `clone_*` no cache do app; o motor só os lê pelo caminho de passagem (`Perfis.liga`). `setEffect` direto procura na pasta do app oficial.
- **fix112 instalada** (sha256 `8dd1ab7cfeb6db67…`): estilos de foto, tela "Grades e guias", guia por vídeo na Simultânea. APK `04_apks_e_chave\camera_ultra_v013_fix112_estilos_grades.apk`. Conferido: tela de grades, guias na Simultânea, saturação por cor e XMP no DNG. Falta: o DNG no Lightroom e a guia com o aparelho de lado. **Pedido novo do Ique:** trocar os filtros da Samsung pelos perfis de cor, ao vivo na prévia (ver a lista, §0).
- APK: `04_apks_e_chave\camera_ultra_v013_fix111_nao_perturbe.apk` e `camera_ultra_assistant_v013_fix109.apk`. **Para voltar atrás:** `..._fix110_guias_gravacao.apk` (câmera) e `camera_ultra_assistant_v013_fix104.apk`. As fix95 a fix97 caem se os interruptores "toque só foca" ou "travar balanço de branco" estiverem guardados (fora do padrão).
- **Roteiros:** todo toque por adb passa por `ct` (`/data/local/tmp/ct.sh`: só toca com `br.camera.ultra` na frente). Para saber se o aparelho está ocioso, ler só a primeira `RecentQueue` do `dumpsys input` (a segunda é um travamento antigo e nunca muda).
- **fix104/105 (26/12):** a engrenagem de cima saiu; as Configurações abrem pela engrenagem do **MAIS** (132,1824). Tom de selfie removido.
- **fix102 (26/12, fumaça completa):** botão que esconde os controles (`Esconde.java`). **Cuidado nos roteiros:** com o estado escondido guardado, nada além do disparo responde (o olho fica em 105,825). No Vídeo a aba MAIS fica em x≈952, não 1191; tocar em 876,2525 fora do painel MAIS começa a gravar. Conferir a tela antes de cada toque (só `br.camera.ultra` na frente não basta: Configurações e gravação também são o app).
- **fix101 (26/12, fumaça completa):** botão de brilho máximo (`Brilho.java`), desligado por padrão. **Cuidado nos roteiros:** arrastar a tela da câmera começando perto do disparo cria o botão de disparo flutuante da Samsung (arrastar de volta para o disparo remove). A barra de cima centraliza os ícones: a posição muda quando um item aparece ou some (ler com `uiautomator dump` no Foto).
- **fix100 (26/12, fumaça completa):** Vídeo Pro com foco manual salvo desligava o motor da câmera (consertado; sobra uma falha rara, 1 em ~30); foto em movimento num toque (o vídeo dela é gravado pelo **nosso** `br.clone.Motion`, que só existe em smali, em `smali_classes6`); aviso "RECORTE 1x". Para o botão aparecer: "Ícones e modos" (padrão: oculto). Com o RAW ligado os ícones da barra mudam de lugar (entra o AEB): não reaproveitar coordenada.
- **fix99 (26/12, fumaça completa):** o foco manual do Foto **não movia a lente** (a câmera ignora a `focusLensPos` no Foto); agora vai em dioptrias. O pico de foco da Samsung não desenha nada neste aparelho; `Monitor.java` desenha o nosso (Foto e Vídeo Pro). Ao testar o Vídeo Pro, **terminar sempre com o foco em AF**.
- **Testar foco:** a captura de tela inclui a grade e os botões; para medir nitidez, recortar fora deles. O seletor só anda bem com arraste lento (900 ms) entre x=450 e x=1150.
- **fix98 (26/12):** preto e branco no vídeo e correção de queda. **Regra:** a câmera da Samsung regrava como TEXTO o que está em `br.camera.ultra_preferences`; ler interruptor sempre por `br.clone.Pref`, nunca por `getBoolean` direto. Testar todo interruptor novo **depois de fechar e reabrir o app**.
- **fix97 (26/12):** preto e branco na foto, JPG e DNG (`PerfilCor.java`), desligado por padrão em "Mais ajustes".
- **fix96 (26/12):** painel novo das lentes da Simultânea (`SimulSeletor.java`), com as duas imagens ao vivo. Em pé a lente 1 fica à direita.
- **fix95 (26/12, fumaça completa do Foto passou):** Vídeo, Vídeo Pro e Timelapse sem a barra de baixo (`semBarraBaixo`, `semBotaoRapido`, `itensVisiveis` em `Fx.java`), Captura 3D fora (`Fx.flag3d` em `e5/g.smali`), ícones de estabilização, menu de microfone no Vídeo e opção "toque só foca" (`Fx.tapSoAf` em `p8/p.smali`).
- **fix94 (26/12):** toque para expor na frontal (`ToqueExpo.java`, Foto e Vídeo, também gravando) e vigia da exposição presa (`AeVigia.java`, ainda não vista agindo num caso preso). Fumaça completa do Foto passou. Estudo de 9 apps em `ESTUDO_APPS_2026-12-26.md`.
- **fix91 (26/12):** a câmera anota os primeiros 8 s de cada abertura em `files/ae_abertura.txt` (demora da exposição).
- **fix92 (26/12):** botão de disparo com ação por direção (esquerda, direita, baixo) e animação consertada.
- **fix93 (26/12):** balanço de branco travado durante a gravação.
- **Teste de fumaça (`fumaca.sh`):** começar com a câmera **traseira**; o app reabre na última usada. O `grep` do aparelho não aceita `\|`.
- **No modo Vídeo o `uiautomator dump` falha** (o histograma redesenha sem parar): tocar por coordenada, conferindo a tela por captura.
- **fix90 (26/12):** as opções do Assistant abrem dentro da câmera (Configurações → Camera Ultra Assistant → "Mais ajustes").
- **fix89 (26/12):** "Formato" (linha Cor no painel), visor do Vídeo (formato, lente, histograma, áudio) e LOG no Timelapse. **Teste de fumaça do
  Foto feito e completo.** O que não foi verificado está no CHANGELOG.
- **Próximo:** os pedidos de 26/12 da lista (§1, §7, §10) e perfis de cor (mais perfis com a mesma matriz no vídeo e um seletor único; roteiro em `guias_tecnicos\ROTEIRO_PERFIS_DE_COR.md`); a estabilização acima de 30x precisa do aparelho na mão para medir tremor; e o que falta de (c) no §0 da lista. Da Exposição sobra ver a vigia agir num caso preso (puxar `files/ae_abertura.txt`) e o Ique testar o toque na frontal no uso dele.
- GitHub: publicado em 25/12 (fix86, com Release `v0.13-fix86`) e histórico limpo de dados pessoais. Publicar só quando o Ique pedir,
  pelo `publicar.ps1`, seguindo `PUBLICAR_NO_GITHUB.md`. Pendente com o Ique: ele vai enviar ao
  suporte do GitHub o texto de `04_apks_e_chave\pedido_suporte_github.txt`, para apagar os commits antigos que ainda abrem.
- **Regra do Ique (25/12):** manter este arquivo, o §0 da lista e o CHANGELOG em dia a cada etapa, e **antes** de a sessão ou os
  tokens acabarem. Outra sessão continua dali.
- Últimas tarefas (CHANGELOG): fix86 (voz), fix87 (nome do Assistant), fix88 (botão único, AEB, lente, lanterna), fix89 (Formato, visor, LOG no Timelapse). No GitHub está a fix86.
- Barra ISO/velocidade/EV/foco/WB (fix82): se sumir de novo, guardar `logcat -s CloneFix` antes de fechar o app.

## Construir
- Árvore de build: `%LOCALAPPDATA%\Temp\claude\s\269357473632\scratchpad` (`ultra_src` smali, `jv\cam` Java, `uast_src` Assistant).
  Está em **pasta temporária**; cópia completa em `02_codigo_fonte\arvore_build_fix139_2026-12-27.zip` (sem `build\` e `jv\out`; a fix140 só mudou
  Java: depois de extrair, copiar `02_codigo_fonte\jv` por cima). Se a temporária sumir: extrair o zip e trocar `$w` na linha 6 de `03_scripts_build\build_agy.ps1`.
- Assistant: `& ".\03_scripts_build\build_ultra.ps1" -So uast` (sai em `out\uast_signed.apk`; não rodar junto com o da câmera).
- Build (não instala, ~3 min):
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; & ".\03_scripts_build\build_agy.ps1" -Saida <apk>`
  Assina com `apks\clone.jks` (o script lê a senha; nunca imprimir).
- Java: editar em `jv\cam\src\br\clone\` da árvore e copiar para `02_codigo_fonte\jv\cam\src\br\clone\` (hoje iguais).
- O build não apaga classes `br.clone` antigas de `ultra_src\smali_classes6` (sobras; sem efeito visto).
- A linha 8 do script aponta para o `apktool.jar` guardado na pasta do app Claude, um caminho real no disco que outros
  agentes também enxergam (o script foi feito para o Antigravity). Só trocar se o arquivo não existir.

## Testar no aparelho (S25 Ultra, o aparelho)
- adb: `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe`.
- Câmera: `am start -n br.camera.ultra/com.sec.android.app.camera.Camera`. Oficial:
  `com.sec.android.app.camera/com.sec.android.app.camera.Camera`. Ícones e modos: `br.camera.ultra/br.clone.Ocultos`.
- Cuidado: uma notificação no topo da tela recebe o toque dos roteiros (em 26/12 abriu o "Liberar espaço" do Google Fotos; nada foi tocado lá).
- `05_testes_e_evidencias\scripts_2026-12-26\formato_timelapse.sh`: funções para o painel "Formato", o Timelapse e gravar um clipe.
- Scripts: `05_testes_e_evidencias\scripts_2026-12-25\` (cópias; capturas vão para `%TEMP%\camera_testes`; de lá só o
  `logcheck.ps1` foi executado). `fumaca.sh` (25/12) roda no próprio aparelho e é o mais rápido. `espera_livre.ps1` (aparelho ocioso) · `fumaca_fix81.ps1` (teste completo) ·
  `logcheck.ps1` (fechamentos) · `barra_final.ps1` (barra) · `estab_dim.ps1` · `oficial_zoom_video.ps1`.
- A câmera fecha sozinha após 2 min parada (não é erro).

## Próximos passos
1. **Começar aqui (26/12, tarde):** fix109 e fix110 feitas. Próximo: a rodada de conferências no aparelho (foto salva da frontal com −4, EV com só
   ISO ou só velocidade, "SEM SOM" com o microfone bloqueado, zebra deitado, ícone da lanterna, "x" da lente, microfone traseiro x frontal, toque na
   frontal, tempo do Noturno no escuro, dois botões 1x em 8K). Depois, a "Ordem sugerida" do §0.
   **Cuidado com o `ViewGroup.LayoutParams`:** para redimensionar uma camada nossa, alterar o objeto que `getLayoutParams()` devolve; pôr um novo
   simples num `FrameLayout` derruba o app.
2. **Pedidos do Ique de 25/12 à noite, na ordem do §0 da lista:** Exposição → Botão de disparo → Vídeo (menu **"Formato"** + **informações no visor**: histograma,
   áudio, distância focal, resolução, FPS e perfil de cor) → Menus do Assistant. Só depois perfis de cor e fusão (`MENU_UNIFICADO.md`).
   O painel nativo "Tamanho do vídeo" já tem Tamanho, FPS e Proporção: falta acrescentar a linha de cor e trocar o nome.
3. Perfis no RAW: `Fx.dngBaselineEv` recebe o cabeçalho principal do DNG; `Dng$Ifd.put` precisa aceitar o tipo 11 (float, 4 bytes).
   Caminho: em `Dng$Ifd.put` (smali), tipo 11 = 4 bytes, ao lado do teste do tipo 4. No `Fx`, chamar por reflexão
   `raw(int tag, int tipo, byte[])` do IFD0 (bytes em little-endian) com ProfileName (50936), ProfileToneCurve (50940),
   ProfileLookTableDims (50981), ProfileLookTableData (50982) e ProfileEmbedPolicy (50941). Preto e branco: tabela com saturação 0.
4. Perfis no JPG: `SecImageCodecNodeBase` já chama `Fx.noiteNitidez` com a foto em YUV antes do JPEG.
5. **Trilha paralela de BAIXÍSSIMA PRIORIDADE — Repaginação Visual Canon EOS R-Series** (fazer **aos poucos**, só quando sobrar margem após ou entre os itens mais importantes; ler `01_documentacao\DIRETRIZES_UI_CANON.md` e `01_documentacao\mockups\canon_ui\README.md`):
   - **Fase A (sem prazo, baixíssima prioridade):** aplicar tema Canon (`#C4161C` / `#4AB8FF` / `#000000`) na barra Pro, pílula de lentes, anel L-Series do obturador e ícones em `res/drawable/`, além de repaginar o Assistant (`uast_src`, Tela 05 com 5 guias coloridas).
   - **Fases B–D:** HUD/Nível eletrônico/Grades + Gravação Dupla Canon (Telas 03–04) → Visor Limpo Moto X + Arcos Pro (Telas 01/06) → Editor Smart Burst 10Q (Tela 02). Sempre em builds separados das correções críticas de HAL.

## Regras do Ique
- Chamar de **Ique**, responder em português, direto e com evidência (separar escrito, compilado e verificado). No
  Claude, toda resposta começa com a linha `<marca>`.
- Todo teste em todas as lentes/câmeras; na dúvida, ver como a câmera oficial faz; prévia no máximo 1/1.
- Tocar na tela só com a câmera na frente e o aparelho ocioso; apagar capturas (a frontal mostra o rosto).
- Nunca desinstalar; não mexer em `br.clone.camera`, `br.clone.camer2` nem na câmera oficial; não publicar no GitHub sem
  pedido; não apagar fotos de teste sem OK (há fotos de teste e ~1 GB de DNGs de bracketing); nunca tocar em "Liberar" no
  Google Fotos; não relatar conteúdo de outros apps. Não perguntar de novo se pode apagar os testes (§15).
- No `E:` (Google Drive): não acrescentar no fim de arquivo (reescrever ou editar); apagar é bloqueado (mover).
- Props atuais no aparelho (somem ao reiniciar): `debug.clone.` flush=1, histo=1, medicao=1, monitor=1,
  noitenitidez=1.2, noitesanear=1, peakcor=4, peakint=2, probar=1.
