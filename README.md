<div align="center">

# `>_` CoreExec

**Gerenciador de scripts Shell para Android com suporte a Root, ADB Wireless local (LADB), Shizuku, automação no boot e console de logs em tempo real.**

<p>
  🇧🇷 <strong>Português</strong> &nbsp;|&nbsp; <a href="README.en.md">🇺🇸 English</a>
</p>

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024--36)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Modo-Root%20%7C%20LADB%20%7C%20Shizuku-10B981?style=for-the-badge" alt="Execution Modes" />
  <img src="https://img.shields.io/badge/Vers%C3%A3o-1.0-0F172A?style=for-the-badge" alt="Version 1.0" />
</p>

</div>

---

## Sobre o Projeto

O **CoreExec** é um aplicativo Android nativo construído em **Kotlin + Jetpack Compose (Material 3)** com tema escuro estilo terminal, projetado para criar, organizar, agendar no boot e executar scripts shell diretamente no aparelho — **com ou sem root**.

Ele detecta e integra múltiplos motores de execução (Root via `libsu`, **ADB Wireless / LADB nativo embutido**, Shizuku e `ProcessBuilder` padrão), permitindo rodar desde comandos simples de diagnóstico até tweaks avançados de sistema (`wm size`, `wm density`, limpeza de cache, props e módulos).

---

## Capturas de Tela

| Tela Inicial | Pareamento LADB (Wi-Fi ADB) | Console de Execução |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home.png" width="260" alt="Tela Inicial CoreExec" /> | <img src="docs/screenshots/ladb_connect.png" width="260" alt="Diálogo LADB Connect" /> | <img src="docs/screenshots/console_logs.png" width="260" alt="Console de Logs" /> |

> *Nota: as imagens acima são prévias visuais ilustrativas baseadas fielmente nos componentes Jetpack Compose e na paleta do projeto (`docs/screenshots/`). Podem ser substituídas a qualquer momento por capturas reais do dispositivo.*

---

## Funcionalidades

- **Multi-motor de execução inteligente:**
  - **Root (`UID 0`)** via [`libsu`](https://github.com/topjohnwu/libsu) com `FLAG_MOUNT_MASTER`, timeout configurável e execução via script temporário em `/data/local/tmp/` codificado em Base64 (preserva `$0`, *heredocs* e funções shell).
  - **LADB / ADB Wireless local (`UID 2000`)** integrado diretamente no app — sem precisar de PC ou instalar outro aplicativo — utilizando binários nativos `libadb.so` (`arm64-v8a` e `armeabi-v7a`) + biblioteca [`dadb`](https://github.com/mobile-dev-inc/dadb).
  - **Shizuku (`UID 2000`)** para execução com privilégio de shell quando o serviço estiver ativo e autorizado.
  - **Usuário Padrão** via `ProcessBuilder("sh", "-c", ...)` para scripts que não exigem elevação.
- **UX de pareamento pensada para Android 11+:**
  - Permite inserir **porta e código de pareamento diretamente pela barra de notificações** (`RemoteInput`), evitando que a tela de *Depuração por Wi-Fi* seja fechada ao alternar aplicativos.
  - Suporte nativo a **Picture-in-Picture (PiP)**, **Tela Dividida** e **Janela Flutuante** com diálogo compacto rolável.
  - Atalho de **1 clique para ativar ADB TCP na porta 5555** quando há acesso root.
- **Automação no Boot:** `BootReceiver` executa automaticamente os scripts marcados para inicialização ao ligar o aparelho (`BOOT_COMPLETED` / `QUICKBOOT_POWERON`).
- **Console de logs em tempo real:** exibe `STDOUT`, `STDERR`, código de saída, filtros de log, tempo total de execução em milissegundos e botão para copiar ou reexecutar.
- **Organização & templates prontos:**
  - Persistência local em **Room** com busca instantânea e filtros (`Todos`, `Root`, `Boot`).
  - Scripts iniciais de exemplo criados na primeira abertura (*Informações do Sistema*, *Teste de Conectividade*, *Limpeza de Cache (Root)* e *Log de Inicialização (Boot)*).
  - Templates rápidos no editor (*Nubia SM8750 Thermal & Perf*, *Tela Esticada MC5*, *Resetar Resolução*, *Ping DNS* e *Informações de Hardware*).

---

## Como Usar

### Modo Root
1. Conceda permissão de superusuário (Magisk, KernelSU ou ReSukiSU) quando solicitado.
2. O selo **`ROOT`** aparecerá na barra superior.
3. Crie ou selecione um script marcado como **Root** e toque em **Executar**.

### Modo Sem Root (LADB / Depuração por Wi-Fi)
1. Toque no selo de status Wi-Fi (`WI-FI OFF`) na barra superior.
2. Toque em **Abrir Opções Dev** e ative **Depuração por Wi-Fi**.
3. Para digitar o código sem fechar o diálogo das Opções do Desenvolvedor, use uma das opções:
   - **Notificação:** toque em *Notificação* no CoreExec e informe porta e código pela barra de notificações.
   - **Tela Dividida / Janela Flutuante / PiP:** mantenha os dois apps abertos lado a lado.
4. Insira **Porta Parear**, **Código (6 dígitos)** e **Porta Conexão Principal**, depois toque em **PAREAR E ATIVAR VIA LADB**.
5. Quando conectado, o selo mudará para **`LADB ON` (`UID 2000`)**.

---

## Arquitetura e Estrutura do Projeto

O projeto segue o padrão **MVVM** com fluxo reativo via `StateFlow` e persistência local com **Room**:

```text
app/src/main/
├── jniLibs/
│   ├── arm64-v8a/libadb.so              # Binário ADB nativo para pareamento/conexão local
│   └── armeabi-v7a/libadb.so
└── java/com/example/
    ├── CoreExecApplication.kt           # Inicialização da aplicação e container local
    ├── MainActivity.kt                  # Edge-to-edge, tema e suporte a Picture-in-Picture
    ├── data/
    │   ├── local/                       # Room: AppDatabase, ScriptDao, ScriptEntity
    │   └── repository/                  # ScriptRepository
    ├── execution/
    │   ├── ExecutionResult.kt           # Modelo de resultado (stdout, stderr, exitCode, tempo)
    │   ├── LadbConnector.kt             # Pareamento/conexão e shell via libadb.so + dadb
    │   ├── ShellExecutor.kt             # Roteamento Root (libsu) / LADB / Shizuku / User
    │   └── ShizukuExecutor.kt           # Integração com serviço Shizuku
    ├── receiver/
    │   ├── BootReceiver.kt              # Execução automática no boot do Android
    │   ├── PairingNotificationHelper.kt # Notificação com RemoteInput para pareamento Wi-Fi
    │   └── PairingNotificationReceiver.kt
    └── ui/
        ├── CoreExecViewModel.kt         # Estado da UI, filtros, execução e logs
        ├── screens/HomeScreen.kt        # Tela principal, busca, filtros e badges de status
        ├── components/                  # ScriptCard, ScriptEditorDialog, WirelessAdbDialog,
        │                                # ExecutionLogsSheet e AboutDialog
        └── theme/                       # Paleta cyber-terminal (Color.kt, Theme.kt, Type.kt)
```

---

## Tecnologias e Dependências

| Categoria | Tecnologia / Biblioteca | Versão |
| :--- | :--- | :--- |
| Linguagem | Kotlin | `2.2.10` |
| UI & Tema | Jetpack Compose (BOM) + Material 3 | `2024.09.00` |
| Arquitetura | MVVM + Lifecycle + StateFlow | `2.8.7` |
| Banco Local | Room + KSP | `2.7.0` / `2.3.5` |
| Concorrência | Kotlin Coroutines | `1.10.2` |
| Root Shell | `com.github.topjohnwu.libsu:core` | `5.2.2` |
| ADB Local | `dev.mobile:dadb` + `libadb.so` (LADB) | `1.2.6` |
| Shizuku | `dev.rikka.shizuku:api` & `provider` | `13.1.5` |
| Build | Android Gradle Plugin / Java | `9.1.1` / `11` |

**Requisitos do app:** `minSdk 24` (Android 7.0) · `targetSdk 36` · `compileSdk 36.1` · `applicationId`: `com.aistudio.coreexec.rxmty`

**Permissões declaradas:**
- `RECEIVE_BOOT_COMPLETED` — executa scripts configurados para iniciar com o sistema.
- `POST_NOTIFICATIONS` — exibe a notificação interativa para pareamento ADB sem sair das Configurações.
- `SYSTEM_ALERT_WINDOW` — suporte a fluxos em janela flutuante durante o pareamento.

---

## Como Compilar

```bash
# 1. Clone o repositório
git clone https://github.com/<seu-usuario>/<seu-repositorio>.git
cd <seu-repositorio>

# 2. Gere o APK de debug via Gradle
./gradlew assembleDebug
```

O APK será gerado em `app/build/outputs/apk/debug/app-debug.apk`.
Você também pode abrir o projeto diretamente no **Android Studio** (JDK 11+ e SDK 36 configurados).

> **Observação sobre bibliotecas nativas:** o projeto utiliza `jniLibs { useLegacyPackaging = true }` em `app/build.gradle.kts` para garantir que o executável `libadb.so` seja extraído em tempo de instalação e possa ser invocado localmente pelo `LadbConnector`.

---

## Aviso de Segurança

Scripts executados em modo **Root (`UID 0`)** ou **ADB (`UID 2000`)** têm permissão para modificar configurações sensíveis do sistema (resolução, DPI, serviços e parâmetros de kernel). **Revise sempre o conteúdo de qualquer script antes de executá-lo** — especialmente ao ativar a opção de execução automática no boot.

---

## Créditos e Referências

- [`tytydraco/LADB`](https://github.com/tytydraco/LADB) — referência e binário `libadb.so` para pareamento ADB local.
- [`topjohnwu/libsu`](https://github.com/topjohnwu/libsu) — biblioteca de execução root.
- [`mobile-dev-inc/dadb`](https://github.com/mobile-dev-inc/dadb) — cliente ADB em Kotlin/JVM.
- [`RikkaApps/Shizuku`](https://github.com/RikkaApps/Shizuku) — API de shell privilegiado sem root.

---

<div align="center">
  Desenvolvido por <strong>Azeitão</strong> · v1.0
</div>
