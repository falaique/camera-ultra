# Planos dos itens restantes (31/12, so leitura, nada implementado)

---

**Fatos (código/CHANGELOG)**
- `UltraViva.anexar` soma à sessão do Foto um fluxo `PRIVATE` 640x480 preso à física "2", sem `isSessionConfigurationSupported`. `ids()` cria o builder de prévia com o id físico e `alvo()` põe zoom físico nele e o alvo em todo build.
- O `camera.provider` caiu cerca de 36 s depois (MCTFENode). Não achei logcat dessa queda no projeto, então a causa é desconhecida.
- `Estilingue.memoria()` já guarda a vista mais aberta vista por PixelCopy (vale 30 s).

**Ordem recomendada**
1. **Último quadro guardado da UW (maior chance, único sem risco novo ao HAL).** Em `Estilingue.java`, um slot próprio para a cópia feita em 600 (quando o usuário já está em 0,6x).
   - Esse slot não é substituído por vistas mais fechadas. Validade maior (ex.: 5 min), descartado se o giroscópio indicar que o aparelho mudou muito de direção (ver se `Movimento.java` serve), ou ao trocar câmera ou modo.
   - Desenho nos pontos que já usam `memoria()` (cerca das linhas 632 e 740). Chave `debug.clone.uvmemoria` (padrão 1, 0 = como hoje).
   - Limite: não é ao vivo, e só existe depois que o usuário passou por 0,6x.
2. **Melhor tentativa ao vivo: fluxo físico sem nenhuma chave física no pedido** (`debug.clone.uvmodo=1`, com `ultraviva=1`).
   - `ids()` devolve null. `alvo()` deixa de usar `cita()`/`setPhysicalCameraKey`: se `superficie != null` e o modo é Foto, faz `addTarget(s)`, e `zoomDoFluxo=600` fixo.
   - Alvo só nos pedidos de prévia (conferir `CONTROL_CAPTURE_INTENT`), nunca na foto.
   - Em `anexar()`, chamar `dev.isSessionConfigurationSupported(novo)` depois dos session parameters (há `Fx.sessaoAceita`). Se der false, devolver `sc` sem reabrir, já que os builders não citam mais a "2".
   - Elimina o "Invalid physical camera id" por construção. **Não há prova** de que evite a queda no MCTFENode, e o "suportado" do Android também não garante isso.
3. **Variante, se 2 cair:** trocar o tamanho para um 4:3 listado no `StreamConfigurationMap` da câmera "2", um eixo por vez (`debug.clone.uvtam=LxA`). `YUV_420_888` só depois, porque exige conversão para desenhar. Não sei se algum deles muda o resultado.
4. **Ligar só no gesto:**
   - (a) Fluxo configurado sempre e alvo só durante o gesto (`uvmodo=2`). Precisa reenviar o repeating (`engineApply`; `remontar()` hoje só atende o modo 42). Sem reconfiguração, mas a latência do primeiro quadro é desconhecida.
   - (b) Reconfigurar a sessão a cada gesto: não recomendo. A prévia interrompe no começo do zoom, que é curto.
- Abrir a "2" como segundo `CameraDevice`: não recomendo sem antes ver `getConcurrentCameraIds`.
- Pista, não conclusão: o modo 42 já usa fluxos físicos nesta câmera, mas com as duas saídas físicas e zoom fixo em 1.0. O Foto mistura fluxos lógicos com um físico.

**Riscos**
- Uma queda depois do primeiro quadro não conta: `marcar(false)` zera o contador, então a proteção de 3 tentativas nunca desliga. Manter o padrão 0 até provar.
- Se quiser proteção, gravar a marca `uv_ativa` ao aceitar a sessão e limpar em `onClosed`. Se ela sobrar na abertura seguinte, desistir (pode dar falso positivo quando o app é morto).
- `soltar()` e o listener fecham a `Image` cujo bitmap de hardware ainda pode estar sendo desenhado. Isso pode dar rasgo de imagem; não tenho indício de que derrube o HAL.
- A queda do provider afeta todos os apps de câmera até ele voltar.

**Como testar (depois que o outro agente terminar)**
1. Antes de cada rodada: `adb logcat -b all -c`, depois gravar `adb logcat -b all -v threadtime` em arquivo. Se cair, guardar o log e rodar `adb bugreport` para capturar a pilha do CamX, que hoje falta.
2. `setprop debug.clone.ultraviva 1` e `debug.clone.uvmodo 1`, fechar e reabrir a câmera.
3. Procurar `ultraviva: sessao aceita` e `primeiro quadro`. Deixar 5 min parado no Foto 1x (bem além dos 36 s).
4. Depois: zoom 0,6x a 10x repetido, 20 fotos, ida e volta para vídeo, retrato, frontal e simultânea.
5. Passa só com zero `died`/`MCTFENode`/`Invalid physical` em 3 rodadas. Ao fim, voltar `ultraviva=0`.
6. Para a opção 1: ir a 0,6x, voltar a 1x, abrir o zoom e ver a moldura preenchida; virar o aparelho e confirmar que a memória é descartada.


---

**Plano (só leitura, nada editado nem testado)**

**Menor gancho: só Java, sem smali novo.** `Fx.rawZoomUiList(lv, list)` em `02_codigo_fonte\jv\cam\src\br\clone\Fx.java` (~9782) já é chamado por `ZoomLensListView.t` (`ZoomLensListView.smali:5235`). Ele recebe os botões `w9.e(a=l9.j0, b=zoom x1000)` e hoje já remove alguns (`semBotoesDaFusao`). Dá para inserir um botão ali, do mesmo modo que `Caps.zoomAdd` cria o 1,5x com um `j0` repetido.

**Protótipo (um botão), chave `debug.clone.focalbarra`** (0 = desligado, padrão; N = milimetragem):
1. No ramo `!rawZoomMode()` (depois de `rawZoomOrigList = ...`): `out = fusaoAtiva() ? semBotoesDaFusao(list) : list; return comFocalExtra(out);`.
2. `comFocalExtra` devolve sempre uma cópia e não altera a lista original:
   - calcula `z = EstilingueCalc.zoomDeMm(mm)`;
   - escolhe o `j0` pela lente: `BACK_CAMERA_ZOOM_WIDE` (<1000), `_NORMAL` (<3000), `_TELE` (<5000), `_SECOND_TELE`;
   - cria o item pelo construtor `w9.e(int, l9.j0)`, como o ramo RAW já faz, e insere em ordem crescente de `b`;
   - não insere se já houver botão a ±1,5%, em macro, ou acima do máximo do modo (`Caps.lastMax`, 8K).
3. Testar primeiro com **85 mm** (~3,7x, recorte da 3x). Fica fora dos grupos da Fusion Cam, e `fusaoTap` devolve false, então o toque segue o caminho normal do app.
4. A inserção em si fica em função pura (int[] de zooms → índice), com teste em `testes\`.

**Depois do protótipo**
- Trocar a chave de um só mm por `EstilingueCalc.semLentes(focais)`, lendo a pref `clone_focais`. Sem pref salva, não inserir nada; `focais("")` traria o padrão inteiro.
- Para isso, `Focais.gravar` e o botão "Padrão" também chamam `Fx.rawZoomRefresh()`.
- Decidir com o Ique se os extras **somam** ou **substituem** 2x e 10x. Somar 12 distâncias não cabe na pílula. Sugiro substituir os atalhos (não lentes) pelas marcadas, com teto de uns 6-7 botões.
- Com a Fusion Cam ligada, pular os valores que caem em `grupoFusao` (16/18/28/35/230 mm), que já são toques repetidos no mesmo botão.

**"Todos os modos" tem limite**
- O gancho só mexe em listas com `BACK_CAMERA_ZOOM_*`.
- Pro e Vídeo Pro usam botões UW/W/T/ST (`BACK_CAMERA_PRO_LENS_TYPE_*`), e o RAW unificado monta só 4 lentes. Ficam de fora e exigiriam outro caminho, porque o toque troca a câmera física.
- A frontal também não entra.
- Com o Estilingue ligado, a barra está escondida.

**Riscos (conferir no protótipo)**
- **Destaque duplo:** `x9.c.a` marca por nível `d8.r.d(j0)` em um dos casos, então o extra e o 3x podem acender juntos. Se acontecer, ajustar em `rawZoomBtnSel` ou `nivelDaBarra` pelo valor. Hoje `rawZoomBtnSel` só atua em RAW.
- **Índices:** não confirmei se o seletor usa a lista do adapter ou a do presenter. Se for a do presenter, um item a mais desloca a marcação.
- **DiffUtil:** não conferi como ele compara itens. Um `j0` repetido pode reciclar o rótulo errado.
- **Largura:** mais um botão pode cortar a pílula ou bater na lua e no seletor do Noturno.
- **Rótulo:** em modo "X", conferir se o app mostra "3,7". `rotuloZoom` (RAW) trunca para "3x".

**Como testar**
- `adb shell setprop debug.clone.focalbarra 85` e trocar de modo para remontar a barra. Registrar `log("focalbarra: ...")` com os valores da lista.
- Em Foto, Vídeo, Noturno e Timelapse: o botão aparece na ordem certa; um toque leva a 85 mm; só ele acende; roda e pinça passando por 3x–5x marcam o botão certo; voltar ao 1x funciona.
- Repetir com a Fusion Cam ligada e desligada, rótulos em mm, X e híbrido, deitado, 8K e macro.
- Tirar uma foto e conferir o EXIF (perto de 85 mm; arredondamento de 1 mm já foi observado em 180/179).
- Com `focalbarra 0`, a barra fica igual à de hoje. Fazer o teste de fumaça nas 5 lentes.

**Antes de codar:** anotar em "0. Em andamento" da `lista_prioridades_camera_app.md` e, ao concluir, atualizar CHANGELOG e PASSAGEM_DE_BASTAO.


---

PLANO: arrasto do alvo de foco/exposição (li só o código; nada editado nem testado no aparelho)
Estudo: ESTUDO_CAMERA_MOTOROLA_2026-12-26.md §1 linha 14 e §6 item 1; parecer de 31/12 na lista (~linha 25): M, `debug.clone.arrastafoco`; arcos ficam fora.
Já é nativo: tocar mostra o anel e o controle de EV ao lado (l9/x1: CIRCLE, LOCK_BUTTON, EV_SLIDER). Falta só arrastar o anel. Não criar controle de EV próprio.
Cadeia: AeAfView tem GestureDetector (campo `a`, listener kb/r; onScroll não faz nada). onSingleTapUp -> kb/m -> kb/u.k() faz setTouchAe/Af, mostra o anel e o EV.
O círculo tem OnClickListener próprio (AeAfGroup.setOnClickListener o põe no LottieAnimationView), então consome o toque. Um gancho em PreviewOverlayLayerView.C0 não o veria.

ARQUIVOS E GANCHO
1. Novo `02_codigo_fonte\jv\cam\src\br\clone\ArrastaFoco.java`: `ligar(View aeAfView)` põe OnTouchListener no círculo (getAeAfCircle()/getAeAfCircleGroup(), filhos clicáveis) do AeAfGroup. Não mexe no grupo Divide (AE/AF separados já têm arrasto nativo, kb/o).
2. `smali_classes2\com\sec\android\app\camera\layer\previewoverlay\aeaf\AeAfView.smali`: antes do return-void de `initialize()`, `invoke-static {p0}, Lbr/clone/ArrastaFoco;->ligar(Landroid/view/View;)V`. Fazer backup .antes_*.smali.
3. Listener:
   - DOWN: guarda ponto raw e centro do círculo (getGlobalVisibleRect); requestDisallowInterceptTouchEvent(true).
   - MOVE além do touchSlop: translationX/Y no círculo (e no EV, se forem irmãos). Sem tocar na câmera.
   - UP sem arrasto: performClick() (preserva o comportamento atual).
   - UP com arrasto: zera a translação e injeta DOWN+UP no GestureDetector `a`, no novo centro (coordenadas do AeAfView, limitadas à prévia). O app refaz foco, medição, anel, EV, filtros de "captura em andamento" e gravação.
   - CANCEL ou 2º dedo: volta ao lugar.
4. O anel some por tempo: no início do arrasto, cancelar o timer por reflexão (AeAfView.d -> kb/m.a -> p8/p.A(); C() religa). Nomes ofuscados: try/catch e log.
5. Chave `debug.clone.arrastafoco` (1 padrão; 0 = não consome nada). Sem XML novo.
Antes de editar: anotar em "0. Em andamento" da lista; depois CHANGELOG e PASSAGEM_DE_BASTAO.

FASE 2 (só se o dono quiser a exposição mudando durante o arrasto): reaplicar só AE a cada ~100 ms pelo caminho de kb/u "setTouchAe" (p8/g.o(point,size), p8/p.L()). Mais frágil; deixar fora da 1ª entrega.

RISCOS
- Coordenadas: supus AeAfView com a mesma origem do LayerManagerView. Conferir pelo log "updateAeAfPosition : x=, y=" contra o ponto solto, em retrato e paisagem (o anel gira).
- Anel já travado (AE/AF lock): o toque sintético destrava e marca outro ponto. Sugiro não arrastar quando Lp8/p.g() for true, ou confirmar com o dono.
- Estado TOUCH_AE: em kb/u alguns estados fazem x()/y() (reset) antes do novo ponto; conferir se o EV volta a zero ao soltar e se isso é aceitável.
- UltraFusion (Estilingue) fica na camada KeyScreen, acima: não deve ser afetado; o gancho só age sobre o círculo.
- Arrasto sobre o anel deixa de trocar de modo (desejado); fora dele nada muda.
- Frontal já tem exposição oscilando com toque + EV (lista ~linha 480): não atribuir ao arrasto sem comparar com a chave em 0.
- Outro agente está editando o código: conferir conflito em smali/AeAfView e Ajustes antes.

TESTE (aparelho, com o clone na frente)
1. Foto 1x: tocar, arrastar de área escura para clara e soltar: anel no ponto, foco e exposição mudam, EV visível e funcionando.
2. Tocar no círculo sem arrastar: igual à versão anterior. Arrastar fora dele: troca de modo/zoom como antes.
3. Todas as 5 câmeras, retrato e paisagem, soltar nas bordas.
4. Vídeo parado e gravando (mesmo arrasto; gravação contínua, sem queda), Gravação Dupla e Pro.
5. UltraFusion: arrastar o botão com o anel visível; pinça; obturador; segurar para travar AE/AF.
6. `setprop debug.clone.arrastafoco 0` e reabrir: comportamento original. logcat sem FATAL; teste de fumaça da tela Foto.

