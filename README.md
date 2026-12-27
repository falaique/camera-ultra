# Camera Ultra | Mod - S25 Ultra camera (`br.camera.ultra` + `br.camera.ultraassistant`)

Pasta autossuficiente com **toda a documentação, fontes Java/Smali, scripts de build, APKs de referência e evidências de teste** para retomar o desenvolvimento contínuo em qualquer máquina ou sessão.

---

## 1. Mapa da Pasta

| Pasta / Arquivo | Conteúdo |
| :--- | :--- |
| [CHANGELOG_AUDITAVEL.md](CHANGELOG_AUDITAVEL.md) | Histórico cronológico versionado (`v0.5` → `v0.13`) com arquivos tocados, chaves `debug.clone.*` e evidências reais no S25 Ultra. |
| `01_documentacao/` | `CONTINUAR_HISTORICO.md`, `lista_prioridades_camera_app.md`, `Camera_3A_AE_AF_Spec.md`, `S25U_Lentes_SuperBinning.md`, `calibracao.md` e `guias_tecnicos/`. |
| `02_codigo_fonte/jv/` | `compile.ps1` + **fontes Java só em `jv/cam/src/br/clone/`** (é a pasta que o build compila; não deixar cópias soltas em `jv/`) (`Fx.java`, `PassiveCamDevice.java`, `Voice.java`, `Ocultos.java`, `Reapply.java`, `Tune.java`, stubs `Caps`/`Raw`) + `compile.ps1`. |
| `02_codigo_fonte/smali_patches/` | Backups `.antes_*.smali` e cópias editadas de todos os `.smali` modificados por funcionalidade. |
| `02_codigo_fonte/icone/` | SVGs originais (claro/escuro) e XMLs do ícone adaptativo. |
| `03_scripts_build/` | `build_agy.ps1` (o que se usa), `build_ultra.ps1`, `build2.ps1` e `publicar.ps1` (GitHub). |
| `04_apks_e_chave/` | `camera_ultra_atual_instalado.apk` (`v0.13-fix87`), `camera_ultra_assistant_v013_fix87.apk` (Assistant atual), `assistente_ultra_limites.apk` e `assistente_ultra.apk` (antigos), `camera_ultra_estavel_sq1088.apk` (baseline) e `chave_info.txt`. |
| `05_testes_e_evidencias/` | CSVs, logs e recortes de comparação (`probemax_20261220.csv/.log`, `crop_8k_vs_4k.png`). |

---

## 2. Regras Inegociáveis do Projeto
1. **Pacotes ativos:** `br.camera.ultra` + `br.camera.ultraassistant`. **Nunca** mexer em `br.clone.camera`, `br.clone.camer2` (backup) ou na câmera original da Samsung.
2. **Assinatura:** Sempre assinar câmera e assistente com `clone.jks`. Nunca imprimir a senha. Nunca desinstalar sem perguntar (zera ajustes).
3. **Sem root:** `SYSTEM_CAMERA` não é concedível.
4. **Smali + Java:** Antes de editar qualquer `.smali`, copiar para `<arquivo>.antes_<tema>.smali`. Preferir lógica nova em Java (`02_codigo_fonte/jv/`) e gancho mínimo (`invoke-static`) no smali.
5. **Verificação:** Após cada build, instalar, abrir e checar `logcat` por `FATAL EXCEPTION|VerifyError`. Só declarar "funciona" com evidência real do aparelho.
6. **Privacidade:** Não instalar/tocar na tela com o usuário usando a câmera; apagar capturas temporárias após inspecionar. Vídeos de teste ficam em `DCIM/Camera`.
7. **Publicação no GitHub:** somente quando o usuário pedir, e só pelo `publicar.ps1`, seguindo [PUBLICAR_NO_GITHUB.md](01_documentacao/PUBLICAR_NO_GITHUB.md).

---

## 3. Como Retomar o Trabalho Agora
> **25/12: o estado atual e como continuar estão em [PASSAGEM_DE_BASTAO.md](01_documentacao/PASSAGEM_DE_BASTAO.md).**
> O item 1 abaixo é de 20/12.

1. **Estado atual (`v0.12-dualrear-a17`, verificado no S25 Ultra):**
   - Gravação Dupla com 2 traseiras (1 `CameraDevice("0")` + 2 fluxos físicos) ou traseira + Frontal: prévia e gravação salvando na Galeria, vídeo B sem inversão (`semSetVideoFlip=0`) e tags SEF reais por lente.
   - Troca de lentes ao vivo pelo painel (Principal / Janela PiP), sem `Reapply` nem flash branco (`reconnectMaker` ou `switchCamera` nativo atrás do efeito fosco), com `clearMakerBuilders` antes de cada troca.
   - Expansão do PiP corrigida (gancho SEF só em `Lfd/e;->c`). 3A espelhado para a lente física principal (`debug.clone.dual3a`) — AF/AE ao toque na lente principal funcionando desde o a17 (o modo desligava a interface de toque). Foco por lente independente testado no a18/a18b e **não suportado** pelo HAL nessa sessão (as chaves físicas de AF são ignoradas); no a18c o botão fica desligado por padrão (`debug.clone.dualsel`).
   - Chaves: `debug.clone.dualrear`, `debug.clone.dualphys`, `debug.clone.dualrecb`, `debug.clone.dual3a` (`0` desliga cada uma).
2. **Próximos itens da fila:** Gravação Simultânea feita no a19 (falta: LOG e proporção na Gravação Simultânea, etiqueta da Galeria); 8K (W) + Frontal 1080p; 3 lentes simultâneas em 4K30.
3. **Para recompilar do zero em outro PC:**
   - Descompactar `04_apks_e_chave/camera_ultra_atual_instalado.apk` e `camera_ultra_assistant_v013_fix87.apk` com `apktool d -f`.
   - Compilar `02_codigo_fonte/jv/compile.ps1` e rodar `03_scripts_build/build_agy.ps1` (ajustando o caminho do `apktool.jar` e da keystore `clone.jks`).
   - Ao final de cada entrega, atualizar `CHANGELOG_AUDITAVEL.md`.