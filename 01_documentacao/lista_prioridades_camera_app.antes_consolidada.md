# Lista de prioridades — Camera Ultra (`br.camera.ultra`)

Atualizada em 24/12/2026. Versão anterior: `lista_prioridades_camera_app.antes_24-12.md`.

**Marcas:** `[ ]` aberto · `[~]` feito em parte ou falta confirmar · `[x]` feito · `[-]` descartado ou suspenso por decisão.
**Regra do Ique:** todo teste é feito em todas as lentes/câmeras (0,6x, 1x, 3x, 5x e frontal).

**Índice:** 0 Em andamento · 1 Defeitos · 2 Fundir o Pro no Foto · 3 Limites no Auto · 4 RAW e ProShot ·
5 Noturno e flash · 6 Panorama · 7 Vídeo e timelapse · 8 Gravação simultânea/dupla · 9 Zoom, ZSL e processamento ·
10 Interface, lentes e Assistant · 11 Pesquisa · 12 Feito · 13 Descartado · 14 Falta testar · 15 Perguntas · 16 Referência

---

## 0. Em andamento

- [~] **ISO de 10 a 12800** em todas as lentes. A fix56 estendeu a faixa para 12–6400, mas o seletor fecha o app no
  topo (defeito da própria fix56). Causa achada; correção em curso.

## 1. Defeitos abertos

- [ ] **Noturno, frontal:** o botão de lanterna aparece e fica piscando. Na frontal ele não deve aparecer. (24/12)
- [ ] **Gravação simultânea com LOG:** uma das imagens do preview fica na orientação errada. A gravação sai normal. (24/12)
- [ ] **Vídeo, frontal:** a pinça de zoom é recusada, embora o botão de zoom funcione. Liberar. (24/12)
- [ ] **Balanço de branco** puxa para verde/magenta. Corrigir e avaliar um controle verde/magenta junto do amarelo/azul.
- [ ] **Video Pro:** travamento e atraso ao entrar no modo.
- [ ] **Enquadramento automático** (aba de vídeo): o app fecha ao ativar. Não retestado desde o relato.
- [ ] **Primeira exposição ao abrir:** no Foto ela fica travada até tocar na tela (ver `Camera_3A_AE_AF_Spec.md`).
  Não retestado.
- [ ] **Ícone de estabilização:** mostra "ligada" (amarelo) mesmo desligada. Falta conferir.
- [ ] **Retrato:** desfoque não funciona na traseira (Foto) nem no Vídeo retrato; iluminação de estúdio quebrada na frontal.
- [ ] **Digitalização de documentos** na interface de foto não funciona.
- [ ] **Live Photo** deve desligar sozinho ao ligar o RAW (e o contrário).
- [ ] **Prévia diferente da foto:** estouro e oscilação de exposição, principalmente na frontal; alinhar o HDR ao vivo e
  a nitidez do visor com o arquivo.
- [ ] **Ruído na frontal no escuro** ainda pior que no app nativo.

## 2. Fundir o Pro no Foto e tirar o modo Pro (objetivo principal)

Já no Foto: barra ISO/velocidade/EV/foco/WB, travas de AF e AE separadas (só na traseira), RAW e bracketing.

- [ ] Trazer o **histograma** para o Foto.
- [ ] Trazer **zebra** e **false color**.
- [ ] Trazer os **modos de medição:** pontual, matricial e centro ponderada.
- [ ] Depois disso, esconder o modo Pro e garantir que o app não reabra nele.

## 3. Camera Assistant: limites no modo Auto

Vale para a câmera inteira (foto e vídeo), menos nos modos que precisam de tempos especiais, como o Noturno.
Já existe algo parecido no Assistant; melhorar.

- [ ] ISO mínimo e máximo quando está em Auto.
- [ ] Obturador mínimo e máximo quando está em Auto (antes: velocidade mínima e ISO máximo em todos os modos,
  inclusive na frontal).

## 4. RAW e recursos do ProShot

- [ ] **Redução de ruído e nitidez no RAW**, como no ProShot (editável depois). Chave no menu da câmera ou no
  Assistant, junto da nitidez/redução de ruído do JPG (que hoje só afeta o JPG).
- [ ] **"Melhorar automaticamente"** do ProShot (age no JPG capturado junto do RAW): ver o que faz e se serve.
- [ ] **Botão de brilho máximo** da tela durante o uso do app, ligado ou desligado pelo usuário.
- [ ] **HDR junto do RAW:** um modo em que o alcance dinâmico do HDR da Samsung venha junto do RAW, mesmo que por
  outro caminho ou com captura mais lenta. Testar usar o bracketing RAW e fundir 3 quadros de exposições diferentes
  num JPG final. (As tentativas fix41–43 de juntar JPG com HDR e RAW não ficaram.)
- [ ] **Ajustar o bracketing DNG** (e o HDR que vier dele) conforme as descobertas abaixo (24/12).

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

  - Nos 7 quadros o passo é 2,5 EV e não 3: (7−1) × 2,5 = 15 EV, o que o sensor consegue; com 3 EV se pedem 18 EV e os dois
    primeiros quadros colapsam. A sobreposição entre vizinhos sobe de ~5 para ~5,5 a 6 EV.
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
- [ ] Novo Noturno dedicado como modo de **astrofotografia** (funções do Expert RAW).

## 6. Panorama

- [ ] **Estabilização**, principalmente na frontal, que sai sempre tremida.
- [~] **Exposição automática** durante a varredura, com opção de travar exposição/foco. A fix55 corrigiu só a medição
  da prévia na frontal.
- [ ] **Explicar ao Ique** como o panorama funciona hoje (vídeo cujos quadros são fundidos?) e se dá para usar
  8K, 4K ou HDR para ter mais resolução final.

## 7. Vídeo e timelapse

- [ ] **Controles manuais no vídeo normal** (consertar e trazer os do Video Pro; conferir sempre a câmera oficial).
- [ ] **Travar o balanço de branco** depois que a gravação começa.
- [ ] **Obturador mais lento que 1/30** no vídeo.
- [ ] **FPS automático:** em pouca luz baixar para 24 fps e voltar quando a luz aumentar.
- [ ] **Menu de áudio no topo** (todas as opções de microfone e monitoramento do Video Pro).
- [ ] **Chave "Tocar AF/AE"** no modo vídeo.
- [ ] **Timelapse em LOG:** ver se já grava em LOG; se não, ativar.
- [ ] **Timelapse:** mover o botão de duração máxima para a barra superior e remover a barra inferior.

## 8. Gravação simultânea / dupla

- [ ] **Seletor de lentes com as câmeras ao vivo**, como no app oficial da Samsung; se não der para reproduzir,
  deixar como está.
- [ ] **Unificar** a gravação dupla do menu inferior com o modo dedicado (hoje a do menu só grava em 1080p, sem 4:3
  nem 1:1; o jeito de escolher o layout dela é bom).
- [ ] **Fundir o vídeo duplo no vídeo normal**, com os controles do Pro separados para lente 1 e lente 2.
- [ ] Gravar **horizontal e vertical** ao mesmo tempo, em arquivos separados, com guia central.

## 9. Zoom, ZSL e processamento

- [ ] **Reativar o processamento de zoom de longa distância** e observar o pós-processamento do app padrão de 10x a 100x.
- [ ] Depois de 20x/30x o app padrão parece usar redução de ruído/multiframe com ZSL mais forte: conferir o algoritmo
  de zoom antes da captura e a **estabilização de zoom**.
- [ ] Observar o pós-processamento de fotos do app nativo em geral.
- [ ] **ZSL (Zero Shutter Lag):** estudar como funciona e em quais modos o usuário pode usar.
- [~] Prévia acima de 15x (travava o recorte): corrigido no código em 21/12; falta confirmar em cena real.

## 10. Interface, lentes e Assistant (lista anterior)

**Interface e disparo**
- [ ] Mover os controles da barra inferior para o topo; barra inferior removida ou expandindo na vertical com os atalhos
  de zoom e lentes.
- [ ] Ocultar controles na gravação (evitar toque acidental nas lentes ao focar).
- [ ] Barra de zoom mais curta entre mínimo e máximo (como no iOS), sem precisar puxar até o fim.
- [ ] Tocar em qualquer lugar da tela para capturar.
- [ ] Capturar com sorriso ou detecção de pessoa (a palma já existe).
- [ ] Sliders rápidos de saturação, nitidez e contraste (foto e vídeo); chave rápida de HDR no Foto.

**Lentes e distância focal**
- [ ] Nomes em mm ou em X, à escolha; 1,5x deve registrar 35 mm (hoje 34).
  Padrões 13, 23, 69 e 115 mm; opcionais 16, 20 (UW), 28, 35, 50, 90 (W), 70 (T, no lugar do 69),
  120 (ST, no lugar do 115), 150, 200, 250, 300, 450, 500, 600 e 2300 mm (ST).
- [ ] Mostrar a distância focal equivalente durante o pinça/arraste.
- [ ] Atalhos configuráveis ou barra contínua marcando cortes sem perda (0,6x: 13 e 18 mm; 1x: 23, 35, 46 e 92 mm;
  3x: 69 mm; 5x: 115, 230 e ~285 mm).
- [ ] Lente/zoom padrão ao abrir; travar a lente atual; atalhos de zoom personalizados.
- [ ] Macro dedicado (2x na UW com foco manual); retrato na 0,6x; modo esporte (obturador 1/500 ou mais rápido).

**Assistant**
- [ ] Presets no topo: 0 (sem redutor, nitidez e suavização), 1 (só nitidez), 2 (redutor, nitidez, suavização média),
  3 (idem, suavização alta).
- [ ] Nitidez, suavização e redução de ruído por lente (foto e vídeo).
- [ ] HDR: Auto, Desligado, Ligado (forte) e Máximo (bracketing -3/0/+3, inclusive em paisagem).
- [ ] Gerenciador de modos (aba Mais): ligar/desligar cada modo; câmera lenta fundida ao vídeo.
- (Pastas de salvamento: juntadas na seção 4.)

## 11. Pesquisa e sem urgência

- [ ] Modo margem de segurança: gravar 0,6x como backup da lente em uso; melhorar o enquadramento automático com zoom
  óptico + digital.
- [ ] Super estável e trava de horizonte na 3x, 5x e frontal; liberar zoom até 100x no vídeo.
- [ ] Binning (12 MP → 3 MP; 64/1) e uso do sensor de alta resolução só para recortes.
- [ ] Do Blackmagic: taxa de bits configurável, 8K/6K/Open Gate, perfis SDR/HDR/LOG, LUTs.
- [ ] Fundir o Expert RAW ao Foto (RAW comum ou Expert RAW).
- [ ] Modo VHS (Rare Vision).
- [ ] Integrar o Camera Assistant dentro do app de câmera.
- [ ] Cor igual entre foto e vídeo, principalmente tom de pele (ver `equalização de preview` na pasta `APKS`).

## 12. Feito

- [x] RAW verdadeiro (motor do ProShot) nas quatro traseiras e na frontal (fix34–37).
- [x] Exposições acima de 30 s no Foto, até 50 s (fix38).
- [x] O app volta a abrir com RAW; Foto fixo em 12 MP; botão de proporção no lugar da resolução (fix45).
- [x] Noturno dedicado volta a salvar (fix46).
- [x] Velocidade e ISO manuais valem na foto; prévia fluida nos tempos lentos (fix47).
- [x] RAW por lente: marcador certo, zoom só no nativo, ajustes por lente (fix48).
- [x] Equivalente 35 mm certo na 3x e 5x; EV do toque mais suave com RAW (fix49).
- [x] Flash Desligado/Lanterna/Ligado, dispara com ISO/velocidade manual; brilho máximo só no disparo frontal (fix50).
- [x] Rajada com RAW ligado e sem limite de 100 fotos (fix51).
- [x] Noturno: foto preta, escolha Máximo salva, lanterna, nitidez (fix52).
- [x] Gestos no botão de disparo (lados), com opções nos Ajustes (fix53).
- [x] Bracketing em DNG em todas as lentes, tela própria (fix54).
- [x] Reset fora da barra, roda acompanha o toque duplo, RAW na frontal, medição da panorâmica frontal (fix55).
- [x] Palma: exige 1 s antes do timer (confirmado pelo Ique).
- [x] LOG e estabilização na gravação simultânea (20/12; o defeito de orientação do preview está na seção 1).

## 13. Descartado ou suspenso por decisão do Ique

- [-] 50 e 200 MP (e os defeitos de 24/50 MP): aberto mão em troca de RAW, bracketing e HDR (24/12).
- [-] Noturno automático (lua) no Foto: desligado; Noturno só no modo dedicado (23/12).
- [-] Aprimoramento de foco com a ultrawide: removido até resolver.
- [-] Peak focus (linha verde): deixado de lado.
- [-] Manter lentes extras ligadas em paralelo no Foto: não (23/12).
- [-] Juntar as barras de zoom do JPG e do RAW: não (23/12).

## 14. Falta testar no aparelho

- Celular deitado: gestos do disparo e bracketing.
- DNG do bracketing aberto num revelador externo.
- Noturno Máximo na frontal.
- Flash de dia; lanterna durante a gravação de vídeo.
- Panorâmica com o aparelho em movimento.
- Velocidade, foco manual e WB por lente com RAW (só o ISO foi medido).
- Pontos do AF múltiplo desenhados com o assunto no centro.

## 15. Perguntas para o Ique

- Posso apagar os arquivos de teste que ficaram no celular (vários GB de DNG e rajadas)? Não apago sem o seu OK.

---

## 16. Referência técnica (S25 Ultra, Android 17 / API 37)

- **Restrições (sem root / sem chave Samsung):** `SYSTEM_CAMERA`, injeção no HAL/cameraserver, Binder interno
  (`SCameraService`) e SDK v1 (descontinuado) estão bloqueados.
- **Arquitetura híbrida (4 camadas com fallback):**
  - **Camada 1 (Camera2):** mapear sensores físicos (0,6x/1x/3x/5x), registrar tamanhos máximos (50/200 MP expostos?),
    `HIGH_SPEED_VIDEO` (120/240 fps) e capacidades (`RAW`, `ULTRA_HIGH_RESOLUTION_SENSOR`); câmera lenta via
    `MediaCodec`/`FFmpeg` e timelapse via `CaptureRequest` + `MediaMuxer`.
  - **Camada 2 (Camera Extensions, Android 17):** inspecionar `CameraExtensionCharacteristics` (`BOKEH`, `HDR`,
    `NIGHT`, `FACE_RETOUCH`) e extensões do fabricante, para 200 MP e Super Night.
  - *(O restante das camadas 2 a 4 foi cortado no envio original.)*
