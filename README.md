# Camera Ultra | Mod - S25 Ultra camera (`br.camera.ultra` + `br.camera.ultraassistant`)

Pasta autossuficiente com **toda a documentação, fontes Java/Smali, scripts de build, APKs de referência e evidências de teste** para retomar o desenvolvimento contínuo em qualquer máquina ou sessão.

---

## 1. Mapa da Pasta

| Pasta / Arquivo | Conteúdo |
| :--- | :--- |
| [CHANGELOG_AUDITAVEL.md](CHANGELOG_AUDITAVEL.md) | Histórico cronológico versionado (`v0.5` → `v0.12-wip`) com arquivos tocados, chaves `debug.clone.*` e evidências reais no S25 Ultra. |
| `01_documentacao/` | `CONTINUAR_HISTORICO.md`, `lista_prioridades_camera_app.md`, `Camera_3A_AE_AF_Spec.md`, `S25U_Lentes_SuperBinning.md`, `calibracao.md` e `guias_tecnicos/`. |
| `02_codigo_fonte/jv/` | Fontes Java dos ganchos (`Fx.java`, `PassiveCamDevice.java`, `Voice.java`, `Ocultos.java`, `Reapply.java`, `Tune.java`, stubs `Caps`/`Raw`) + `compile.ps1`. |
| `02_codigo_fonte/smali_patches/` | Backups `.antes_*.smali` e cópias editadas de todos os `.smali` modificados por funcionalidade. |
| `02_codigo_fonte/icone/` | SVGs originais (claro/escuro) e XMLs do ícone adaptativo. |
| `03_scripts_build/` | `build_agy.ps1`, `build_ultra.ps1`, `build2.ps1`. |
| `04_apks_e_chave/` | `camera_ultra_atual_instalado.apk` (`v0.11-dualrear-a2`), `assistente_ultra.apk`, `camera_ultra_estavel_sq1088.apk` (baseline) e `chave_info.txt`. |
| `05_testes_e_evidencias/` | CSVs, logs e recortes de comparação (`probemax_20261220.csv/.log`, `crop_8k_vs_4k.png`). |

---

## 2. Regras Inegociáveis do Projeto
1. **Pacotes ativos:** `br.camera.ultra` + `br.camera.ultraassistant`. **Nunca** mexer em `br.clone.camera`, `br.clone.camer2` (backup) ou na câmera original da Samsung.
2. **Assinatura:** Sempre assinar câmera e assistente com `clone.jks`. Nunca imprimir a senha. Nunca desinstalar sem perguntar (zera ajustes).
3. **Sem root:** `SYSTEM_CAMERA` não é concedível.
4. **Smali + Java:** Antes de editar qualquer `.smali`, copiar para `<arquivo>.antes_<tema>.smali`. Preferir lógica nova em Java (`02_codigo_fonte/jv/`) e gancho mínimo (`invoke-static`) no smali.
5. **Verificação:** Após cada build, instalar, abrir e checar `logcat` por `FATAL EXCEPTION|VerifyError`. Só declarar "funciona" com evidência real do aparelho.
6. **Privacidade:** Não instalar/tocar na tela com o usuário usando a câmera; apagar capturas temporárias após inspecionar. Vídeos de teste ficam em `DCIM/Camera`.
7. **Publicação automática no GitHub (`git commit` + `push`):** Após qualquer modificação no projeto, atualizar `CHANGELOG_AUDITAVEL.md` e rodar `03_scripts_build\publicar.ps1` (ou com `-UploadRelease` quando houver novo APK). Site: `https://falaique.github.io/camera-ultra/` | Repo: `https://github.com/falaique/camera-ultra`.

---

## 3. Como Retomar o Trabalho Agora
1. **Estado atual (`v0.12-dualrear-a3-wip`):**
   - `Fx.java` e `CamDeviceImpl.smali` já contêm a correção do deadlock da Gravação Dupla (adiamento de `createCaptureSession` sem `CountDownLatch`).
   - **Próximo passo imediato:** Compilar o APK (`a3`), instalar no S25 Ultra e rodar o teste de aceite de **20 trocas seguidas** de lentes na Gravação Dupla.
   - **Em seguida:** Implementar a nova UI do seletor de lentes (duas linhas `Principal` e `Janela (PiP)` com `0,6x | 1x | 3x | 5x | Frontal`, aplicar ao tocar, indicador do par atual) e mostrar um print ao usuário.
   - **Só depois:** Avançar para a **Etapa B (gravação de 2 lentes traseiras)**.
2. **Para recompilar do zero em outro PC:**
   - Descompactar `04_apks_e_chave/camera_ultra_atual_instalado.apk` e `assistente_ultra.apk` com `apktool d -f`.
   - Compilar `02_codigo_fonte/jv/compile.ps1` e rodar `03_scripts_build/build_agy.ps1` (ajustando o caminho do `apktool.jar` e da keystore `clone.jks`).
   - Ao final de cada entrega, atualizar `CHANGELOG_AUDITAVEL.md` e rodar `03_scripts_build\publicar.ps1` (para atualizar o site no GitHub Pages; use `-UploadRelease` quando houver novo APK).
