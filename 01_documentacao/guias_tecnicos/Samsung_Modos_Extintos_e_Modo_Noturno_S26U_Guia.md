# Dossiê Técnico: Modos Extintos da Câmera Samsung e Novo Modo Noturno (`Off / Auto / Max`) no S26 Ultra / One UI 8.5

> Pesquisa consolidada a partir de fóruns de desenvolvedores, XDA Developers, Reddit, Samsung Members, GitHub e análises técnicas do One UI 8.5 / Galaxy S26 Ultra.

---

## Parte 1 — Modos de Câmera Extintos (ou Escondidos) pela Samsung: Dá para Trazer de Volta pelo Código?

Nem todo modo que "sumiu" morreu do mesmo jeito. No código da Samsung, eles se dividem em **3 categorias muito distintas** quanto à viabilidade de restauração:

### Categoria A — "Falsos Extintos" (100% vivos no código — só foram escondidos no One UI 8.5)
No **One UI 8.5**, a Samsung limpou o menu *Mais* (*More*) e ocultou modos inteiros que **continuam compilados no APK e no HAL**:
* **Single Take (Tomada Única)**
* **Dual Recording / antigo Director's View (Gravação Dupla)**
* **Modo Noturno separado (Night)**

**Viabilidade:** **100% — sem root e sem mexer em código.** Basta atualizar o módulo oficial **Camera Assistant** (Good Lock / Galaxy Store, v4.5.00.13+) → **Additional modes** e ativar as chaves de **Single Take**, **Dual Rec** e **Night**. Eles voltam imediatamente ao app nativo.

---

### Categoria B — Removidos do APK Nativo, Mas Recriáveis via Código (Camera2 / App Próprio)

| Modo extinto | O que fazia / ID histórico | Ainda dá para reativar via `camera-feature.xml`? | Viabilidade em código próprio (Camera2) |
| :--- | :--- | :--- | :--- |
| **Sports Mode** | Priorizava obturador rápido (menos borrão de movimento), ISO mais alto e AF contínuo (`SHOOTING_MODE_SPORTS`, `shootingmode=15`, `SportsPhotoMaker`) | **Não.** Adicionar `<local name="SHOOTING_MODE_SPORTS" back="SPORTS" enable="true" more="true" order="..."/>` em `/system/cameradata/camera-feature.xml` dá **Force Close ou botão morto** no One UI 6/7/8 porque a Samsung apagou a classe `SportsPhotoMaker`, layouts e recursos do APK. | **Alta (100% viável).** Você recria um Sports Mode melhor que o original travando teto de exposição (`SENSOR_EXPOSURE_TIME` curto, ex. ≤ 1/500s) + `AF_MODE_CONTINUOUS_PICTURE` + ZSL/burst escolhendo o frame mais nítido. *(Nota: no One UI 8.5 + Camera Assistant, a Samsung colocou "velocidade mínima do obturador" e "ISO máximo" no Modo Foto — o que na prática ressuscita o Sports Mode nativamente.)* |
| **Selective Focus** | Refoco após o clique (era S5–S9) | **Não** (removido do APK) | Substituído pelo Modo Retrato / depth map. |
| **Sound & Shot** | Foto + alguns segundos de áudio ambiente | **Não** (removido do APK) | **Alta:** trivial recriar no app próprio (JPEG + trilha AAC curta ou Motion Photo). |
| **Virtual Shot / Surround Shot (360°)** | Andar em volta de um objeto gerando visualização pseudo-3D | **Não** (bibliotecas `.so` e UI removidas) | Média/Baixa (exigiria pipeline próprio de optical flow/stitching). |
| **Instagram Mode (S10)** | Modo dedicado no carrossel para Stories | **Não** (removido do APK) | Substituído pelo **UniHAL+** integrado direto dentro de Instagram/TikTok/Snapchat. |
| **Animated GIF / Drama Shot / Eraser / Best Face** | Composições multi-frame antigas da era TouchWiz | **Não** (removido do APK) | **Alta** (burst Camera2 + processamento próprio em software). |

> **Resumo sobre `shootingmode=15` (`SPORTS`) no HAL:** embora a tabela histórica de `SemCameraParameter` mapeie `15 = SPORTS`, nos firmwares recentes (S23U–S26U) o APK não instancia mais `SportsPhotoMaker` e o HAL costuma ignorar ou cair no perfil `Auto`. Ou seja, **não compensa tentar ressuscitar via XML no app nativo** — o caminho real é implementar o controle de exposição/AE + ZSL no app Camera2 (ou usar o novo controle de obturador mínimo do Camera Assistant no One UI 8.5).

---

### Categoria C — Extintos por Mudança de Hardware (Inviável Reativar Só via Código)

1. **Super Slow-Mo 960fps nativo (`SHOOTING_MODE_SUPER_SLOW_MOTION`):**
   * **Por que morreu no S24 Ultra / S25 Ultra / S26 Ultra (One UI 6.1+):** o 960fps nativo da era S9/S10 dependia de **memória DRAM empilhada direto no sensor CMOS** (no S20–S23U já era 480fps interpolado para 960fps). Os sensores de 200MP (ISOCELL HP2) **não têm essa DRAM dedicada**, nem modo de readout nativo 960fps no driver.
   * **Ativar no `camera-feature.xml`?** **Inviável para 960fps real** (não existe suporte no sensor/HAL). A Samsung substituiu por **FHD 240fps / 4K 120fps** + **Instant Slow-Mo** (interpolação por IA na Galeria até 1/32x = equivalente a 960fps).
2. **3D Scanner (`com.samsung.android.scan3d`) e Quick Measure (`com.samsung.android.ruler`):**
   * **Por que morreram:** dependiam do sensor físico **ToF (Time-of-Flight)**, abandonado desde o S21. *(Os nomes de pacote deles continuaram na whitelist do Camera HAL — exatamente o que a comunidade GCam explora até hoje.)*

---

## Parte 2 — O Novo Modo Noturno do Galaxy S26 Ultra / One UI 8.5 (Luazinha `Off / Auto / Max` no Modo Automático)

### 1. Como funciona na prática (S26 Ultra e rollout do One UI 8.5)
No **Galaxy S26 Ultra** com **One UI 8.5** (e chegando via update do One UI 8.5 para **S25 Ultra, S24 Ultra e S23 Ultra**), a Samsung redesenhou o Modo Noturno integrando-o **diretamente ao Modo Foto automático** (em vez de obrigar o usuário a ir até a aba *Mais → Noturno*):

* **Gatilho automático:** ao apontar o modo **Foto** para um ambiente escuro, aparece o **ícone de lua crescente** (*Night Shot*) no canto inferior direito do viewfinder. Em ambientes claros, ele some ou fica inativo.
* **Os 3 estados ao tocar na luazinha:**
  * **`Off`:** desativa **totalmente** o empilhamento noturno multi-frame e a exposição estendida. Tira foto padrão rápida (evita borrão em pessoas/pets em movimento e preserva sombras reais sem "transformar noite em dia").
  * **`Auto`:** a NPU avalia o nível de luz ambiente (lux) e decide dinamicamente se aplica empilhamento leve/médio ou se permanece desligado.
  * **`Max`:** força o **teto máximo do pipeline computacional** — empilhamento agressivo multi-frame no domínio RAW + tempo máximo de exposição adaptado dinamicamente ao quão escura está a cena e à estabilidade do aparelho (antes, o controle `Max` só existia dentro da aba separada "Noturno").
* **Diferença de hardware no S26 Ultra:** além do software do One UI 8.5, o S26 Ultra trouxe abertura física mais clara (**f/1.4** na principal contra **f/1.7** no S25 Ultra, captando ~30% a 47% mais luz óptica). Na prática, isso faz o **`Auto`** resolver muitas cenas sem precisar de exposição longa, deixando o **`Max`** para escuridão extrema.
* **E para quem prefere o jeito antigo:** em **Camera Assistant → Additional modes → Night**, dá para trazer o modo Noturno separado de volta ao menu *Mais*. *(O One UI 8.5 também liberou **modo 24MP** via Camera Assistant e **velocidade mínima de obturador / ISO máximo** direto no Modo Foto.)*

---

### 2. Como o `Off / Auto / Max` Funciona no HAL da Samsung (e Dá para Acionar em Apps de Terceiros?)

Por baixo dos panos (`com.samsung.android.camera.core2` / `UniHal`), o modo noturno da Samsung **não é apenas um `exposureTime` longo** — ele é controlado pela máquina de estados **Dynamic Shot** + **`SuperNight` (`shootingmode=31`)**:

1. **Detecção de cena (`lightCondition`):** o HAL envia callbacks/metadados no `CaptureResult` (`sendLightConditionCallback`, flags de baixa luz como `LLS_FLASH` / códigos hex como `0x21`) que dizem à UI para acender a luazinha.
2. **Controle de empilhamento (`dsMode` / `dsExtraInfo` / `dsDeviceInfo`):** alterna o motor **Dynamic Shot** entre:
   * `Off` → captura single-frame / HDR padrão sem stacking noturno;
   * `Auto` → `LLS` (Low Light Shot) / Auto Night multi-frame adaptativo;
   * `Max` → empilhamento máximo de frames RAW (`SuperNight Max`), aumentando o tempo de captura.
3. **Cálculo dinâmico do tempo (`dynamicShotCaptureDuration`):** o HAL retorna via `sendDynamicShotCaptureDurationCallback` exatamente quantos segundos a captura vai exigir (exibidos na tela como contagem regressiva / "Segure firme").

#### Acesso em Apps de Terceiros:
* **Via API pública (`Camera2` / `CameraX`):** apps terceiros só têm acesso ao **`ExtensionMode.NIGHT`** (CameraX / Camera2 Extensions), que aplica o pipeline noturno da Samsung de forma fixa — **ele NÃO expõe o seletor granular `Off / Auto / Max` nem o `dynamicShotCaptureDuration`**.
* **Via HAL proprietário (mesmo caminho das pesquisas anteriores):** com pacote `com.samsung.*` + `HiddenApiBypass` + `CustomInterfaceHelper.setSamsungParameter`, você consegue:
  * Acionar `shootingmode=31` (`SuperNight`) ou permanecer em `shootingmode=1` (`Auto`) passando as vendor tags de `dsMode` / `night` / `captureHint`.
  * **Como descobrir a vendor tag exata do botão `Off / Auto / Max` no One UI 8.5:** basta abrir o Modo Foto no escuro (com a luazinha acesa), alternar **Off → Auto → Max** e capturar:
    ```bash
    adb logcat -c
    adb logcat -v time | findstr /I "SuperNight night dsMode dsExtraInfo captureDuration lightCondition shootingmode setParameters"
    ```
    e comparar o `adb shell dumpsys media.camera` em `Off` vs. `Max` — isso mostra a chave exata sob `samsung.android.control.*` e o valor inteiro que o app nativo altera ao trocar a luazinha para `Max`.
