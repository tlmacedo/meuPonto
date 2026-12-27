# C-100 — Privacidade: bloqueio do app e visibilidade — Plano de implementação

> **Para quem executa:** SUB-SKILL OBRIGATÓRIA: `superpowers:subagent-driven-development` (recomendada) ou
> `superpowers:executing-plans`, tarefa por tarefa. Os passos usam caixas (`- [ ]`) para acompanhamento.

**Objetivo:** fazer as chaves de Privacidade funcionarem: bloqueio por biometria, bloqueio automático com
"Bloquear depois de" e duas chaves de visibilidade.

**Arquitetura:** a decisão de bloquear é uma função pura do domínio (`PoliticaDeBloqueio`), com relógio injetado.
Um `ControleDeBloqueio` único no processo guarda o estado (`Carregando`, `Aberto`, `Bloqueado`). A tela de bloqueio
é uma `BloqueioActivity` opaca por cima da `MainActivity`, que continua composta por baixo, sem desenhar.

**Tecnologias:** Kotlin, Compose, Hilt, DataStore Preferences, `androidx.biometric` (já no projeto),
`androidx.lifecycle:lifecycle-process` (nova), Roborazzi, JUnit.

**Spec:** `docs/superpowers/specs/2026-12-27-c100-privacidade-bloqueio-design.md` (aprovada pelo dono em
2026-12-27). Quem executa lê a spec inteira antes da primeira tarefa.

## Restrições globais

- `minSdk` 26. Autenticadores do `BiometricPrompt`: sempre `BIOMETRIC_WEAK or DEVICE_CREDENTIAL`.
- `Activity.setRecentsScreenshotEnabled` só existe a partir da API 33; abaixo disso, ocultar dos recentes usa
  `FLAG_SECURE`.
- Sem migração de banco (Room fica na versão 80). `Usuario.biometriaHabilitada` não é lida nem alterada.
- Tempo: `SystemClock.elapsedRealtime()`, nunca `System.currentTimeMillis()` nem `LocalTime.now()`.
- Tolerância da saída esperando resultado: 5 minutos (300.000 ms).
- Opções de "Bloquear depois de": Imediatamente (0), 1 minuto (padrão), 5 minutos, 15 minutos.
- Textos visíveis só em `strings*.xml` (pt-BR); ícones só `IconesApp`; cores e raios só do tema; `.kt` de
  `presentation/` com no máximo 500 linhas. As quatro catracas de `tools/` saem 0.
- Comentários e KDoc em pt-BR. Nenhum texto promete cifrar dados.
- JDK 21; um Gradle por vez; `--no-build-cache`.
- Aparelho do dono: backup antes, `adb install -r`, restaurar e conferir hashes depois. **O Claude não digita a
  senha nem a digital do dono**: os passos que pedem desbloqueio são feitos com o dono presente.
- Tela nova ou linha nova: mostrar ao dono antes de codar (os dois ícones novos da tarefa 2 e da tarefa 10) e
  antes × depois ao final de cada PR.
- Revisão de cada PR: Codex normal e adversária.

## Foco de revisão

1. **Intent novo com o app bloqueado** (`singleTask` derruba a `BloqueioActivity`): o app deve continuar bloqueado
   e reabrir a tela de bloqueio. Teste: tarefa 6 (`intentNovoNaoAbreOApp`) e roteiro do aparelho da tarefa 8.
2. **Recriação da `BloqueioActivity` durante a confirmação** (girar a tela, tema): não abre duas janelas do
   Android e o estado segue `Bloqueado`. Teste: tarefa 7.
3. **Relógio que anda para trás ou instante de saída ausente** (`agora < saiuEm`, processo restaurado): tratar como
   bloqueado. Teste: tarefa 3.
4. **Chave ligada em aparelho sem bloqueio de tela** (credencial removida ou backup local restaurado): abre,
   desliga as chaves e avisa uma vez. Teste: tarefa 6.
5. **Sair pela tela de bloqueio e voltar** (voltar, início, recentes) não renova o tempo nem abre o app.
   Teste: tarefas 6 e 9.

---

## Mapa de arquivos

Base: `app/src/main/java/br/com/tlmacedo/meuponto/` (testes em `app/src/test/java/...`, mesmo pacote).

| Arquivo | Responsabilidade |
| --- | --- |
| `domain/model/privacidade/TempoParaBloquear.kt` (novo) | Enum das quatro opções e seus milissegundos |
| `domain/model/privacidade/ConfiguracaoBloqueio.kt` (novo) | Biometria, automático e tempo, juntos |
| `domain/model/privacidade/ConfiguracaoVisibilidade.kt` (novo) | Ocultar dos recentes e bloquear captura |
| `domain/usecase/privacidade/PoliticaDeBloqueio.kt` (novo) | Decisão pura: bloquear ou não |
| `domain/usecase/privacidade/RegraDeVisibilidade.kt` (novo) | Decisão pura: `FLAG_SECURE` e miniatura dos recentes |
| `domain/util/RelogioMonotonico.kt` (novo) | `fun interface` do relógio |
| `domain/repository/PreferenciasRepository.kt` + `data/repository/PreferenciasRepositoryImpl.kt` | Chaves novas; apagar as antigas |
| `presentation/bloqueio/EstadoBloqueio.kt`, `ControleDeBloqueio.kt` (novos) | Estado do processo |
| `presentation/bloqueio/AutenticadorDoAparelho.kt` (novo) | Envolve `BiometricManager` e `BiometricPrompt` |
| `presentation/bloqueio/BloqueioActivity.kt`, `BloqueioScreen.kt` (novos) | Tela "MeuPonto bloqueado" |
| `presentation/bloqueio/AplicadorDeVisibilidade.kt` (novo) | Aplica a regra na janela de uma Activity |
| `presentation/MainActivity.kt`, `presentation/widget/WidgetConfigActivity.kt` | Integração |
| `presentation/screen/settings/design/PrivacidadeScreen.kt`, `PrivacidadeViewModel.kt` | Linhas novas e confirmação |
| `di/` (módulo existente de preferências ou `PrivacidadeModule.kt` novo) | Relógio e autenticador |

---

## PR 1 — Visibilidade

### Tarefa 1: preferências novas e apagar as antigas

**Arquivos:** `PreferenciasRepository.kt`, `PreferenciasRepositoryImpl.kt`, `ConfiguracaoVisibilidade.kt`;
teste `data/repository/PreferenciasPrivacidadeTest.kt` (Robolectric, mesmo padrão dos testes que usam `Context`).

**Interfaces — produz:**

```kotlin
data class ConfiguracaoVisibilidade(val ocultarRecentes: Boolean = false, val bloquearCaptura: Boolean = false)

// PreferenciasRepository
fun observarConfiguracaoVisibilidade(): Flow<ConfiguracaoVisibilidade>
suspend fun definirOcultarRecentes(habilitado: Boolean)
suspend fun definirBloquearCaptura(habilitado: Boolean)
/** Apaga as chaves antigas já substituídas; se alguma estava ligada, deixa o aviso pendente. Idempotente. */
suspend fun migrarChavesAntigasDePrivacidade(): Boolean
fun observarAvisoChavesAntigasPendente(): Flow<Boolean>
suspend fun marcarAvisoChavesAntigasVisto()
```

Chaves do DataStore: `privacidade_ocultar_recentes`, `privacidade_bloquear_captura`,
`privacidade_aviso_chaves_antigas` (todas booleanas, padrão `false`).

**Neste PR a migração apaga só `ocultar_preview_habilitada`** e remove só os três métodos antigos de ocultar preview.
As chaves e os métodos antigos de biometria e de bloqueio automático **ficam como estão** (gravam sem efeito, como
hoje) até a tarefa 4, no PR 2, que estende a mesma migração para apagá-las. Motivo: uma chave nova de biometria
gravada sem confirmação no PR 1 trancaria o app na primeira abertura depois do PR 2. O diálogo do aviso só aparece
na tarefa 8; aqui o aviso só fica gravado como pendente.

- [ ] Teste que falha: `chavesNovasComecamDesligadas`; `migrarComChaveAntigaLigadaApagaEMarcaAviso` (grava
  `ocultar_preview_habilitada = true`, chama, espera `true`, chave ausente, aviso pendente `true`);
  `migrarNaoTocaNasChavesDeBiometriaNestePr`;
  `migrarSemChaveAntigaNaoMarcaAviso` (`false`); `migrarDuasVezesNaoRemarcaAvisoJaVisto`.
- [ ] Rodar: `./gradlew :app:testDebugUnitTest --no-build-cache --tests '*PreferenciasPrivacidadeTest'` → falha.
- [ ] Implementar. **A migração não é chamada neste PR** (revisão do Codex, 2026-12-27): apagar a chave antes de
  existir o diálogo de aviso seria uma mudança silenciosa. A chamada na inicialização (`MainViewModel.init`) entra
  na tarefa 8, junto do diálogo.
- [ ] Rodar o teste → passa. Conferir que `ImpressaoDigitalDadosBackup` não precisa mudar (o arquivo
  `meu_ponto_preferences` já está em `DATASTORES_INCLUIDOS`) e que `limparTudo()` cobre as chaves novas.
- [ ] Commit: `feat(privacidade): chaves novas de visibilidade e remoção das antigas (C-100)`.

### Tarefa 2: regra de visibilidade, aplicação nas janelas e a segunda chave na tela

**Arquivos:** `RegraDeVisibilidade.kt`, `AplicadorDeVisibilidade.kt`, `MainActivity.kt`, `WidgetConfigActivity.kt`,
`PrivacidadeScreen.kt`, `PrivacidadeViewModel.kt`, `SettingsSearchIndexSecoes.kt`, `strings_configuracoes_*.xml`,
`tools/gerar_icones.py` + `IconesApp.kt` (ícone novo); testes `RegraDeVisibilidadeTest`, `PrivacidadeViewModelTest`,
`PrivacidadeCapturaTest`.

**Interfaces — produz:**

```kotlin
data class VisibilidadeDaJanela(val flagSecure: Boolean, val miniaturaNosRecentes: Boolean)

object RegraDeVisibilidade {
    /** [biometriaLigada] só passa a ser `true` a partir da tarefa 8. */
    fun calcular(sdk: Int, config: ConfiguracaoVisibilidade, biometriaLigada: Boolean): VisibilidadeDaJanela
}

object AplicadorDeVisibilidade { fun aplicar(activity: Activity, visibilidade: VisibilidadeDaJanela) }
```

Regra: `flagSecure = bloquearCaptura || (sdk < 33 && ocultarRecentes)`;
`miniaturaNosRecentes = !(sdk >= 33 && (ocultarRecentes || biometriaLigada))`. O aplicador liga ou limpa
`WindowManager.LayoutParams.FLAG_SECURE` e, na API 33+, chama `setRecentsScreenshotEnabled`. As duas Activities
coletam `observarConfiguracaoVisibilidade()` com o ciclo de vida e aplicam a cada mudança.

Tela: no grupo "Visibilidade", segunda `ItemDeChave` "Bloquear captura de tela" / "Impede prints e gravação dentro
do app". Na API < 33, a descrição de "Ocultar na tela de recentes" ganha "Neste aparelho também bloqueia capturas
de tela". O resumo do grupo fechado passa a citar as duas chaves. Ícone novo `CapturaBloqueada` (Phosphor
`camera-slash`), mostrado ao dono antes de entrar.

- [ ] Mostrar ao dono o ícone `CapturaBloqueada` (e já o da tarefa 10) num mockup pequeno; seguir após o ok.
- [ ] Teste que falha, `RegraDeVisibilidadeTest`: tabela com `sdk` 32 e 33 × as duas chaves × biometria
  (ex.: `sdk 33, ocultar` → `flagSecure=false, miniatura=false`; `sdk 32, ocultar` → `flagSecure=true`;
  `sdk 33, biometria` → `miniatura=false`; `sdk 32, biometria` sozinha → `flagSecure=false, miniatura=true`).
- [ ] Implementar regra, aplicador e integração nas duas Activities.
- [ ] `PrivacidadeViewModelTest`: alternar cada chave grava a preferência certa.
- [ ] Tela, strings, índice da busca; regravar `*PrivacidadeCapturaTest` e conferir as imagens (normal e 2,0×).
- [ ] Catracas e suíte completa: `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-build-cache -q`.
- [ ] Commit: `feat(privacidade): ocultar dos recentes e bloquear captura passam a valer (C-100)`.

### Fechamento do PR 1

- [ ] Codex normal e adversária; corrigir o que for importante; registrar os descartes no PR.
- [ ] Aparelho (sem precisar da senha): ligar "Bloquear captura de tela" → `adb exec-out screencap -p` sai preto;
  desligar → volta; ligar "Ocultar na tela de recentes" → miniatura dos recentes sem conteúdo e print funcionando
  (Android 13+). Restaurar o backup e conferir hashes.
- [ ] PR, antes × depois ao dono, merge.

---

## PR 2 — Porta de bloqueio

### Tarefa 3: modelos e `PoliticaDeBloqueio`

**Arquivos:** `TempoParaBloquear.kt`, `ConfiguracaoBloqueio.kt`, `RelogioMonotonico.kt`, `PoliticaDeBloqueio.kt`;
teste `PoliticaDeBloqueioTest`.

```kotlin
enum class TempoParaBloquear(val millis: Long) {
    IMEDIATAMENTE(0), UM_MINUTO(60_000), CINCO_MINUTOS(300_000), QUINZE_MINUTOS(900_000);
    companion object { val PADRAO = UM_MINUTO }
}
data class ConfiguracaoBloqueio(
    val biometria: Boolean = false,
    val automatico: Boolean = false,
    val tempo: TempoParaBloquear = TempoParaBloquear.PADRAO,
)
fun interface RelogioMonotonico { fun agora(): Long }

object PoliticaDeBloqueio {
    const val TOLERANCIA_SAIDA_ESPERANDO_RESULTADO_MS = 300_000L
    fun bloquearAoAbrirProcesso(config: ConfiguracaoBloqueio): Boolean
    /** [saiuEm] nulo = instante desconhecido. */
    fun bloquearAoVoltar(config: ConfiguracaoBloqueio, saiuEm: Long?, agora: Long, esperandoResultado: Boolean): Boolean
}
```

- [ ] Teste que falha, cobrindo a tabela 4.2 da spec e: biometria desligada nunca bloqueia; automático desligado
  nunca bloqueia ao voltar; `IMEDIATAMENTE` bloqueia com 0 ms; `UM_MINUTO` não bloqueia com 59.999 ms e bloqueia
  com 60.000 ms; `esperandoResultado` com `IMEDIATAMENTE` não bloqueia até 299.999 ms e bloqueia com 300.000 ms;
  `saiuEm = null` bloqueia; `agora < saiuEm` bloqueia.
- [ ] Rodar → falha. Implementar. Rodar → passa.
- [ ] Commit: `feat(privacidade): política de bloqueio do app (C-100)`.

### Tarefa 4: preferências do bloqueio e fim das chaves antigas de biometria

Estende `migrarChavesAntigasDePrivacidade()` para apagar também `biometria_habilitada` e
`bloqueio_automatico_habilitada` (ligada → aviso pendente) e remove os seis métodos antigos correspondentes. As
chaves novas só são gravadas pelo caminho com confirmação da tarefa 8. Até lá, neste mesmo PR, o
`PrivacidadeViewModel` lê as chaves novas e não grava nada sem confirmação.

**Arquivos:** `PreferenciasRepository.kt`, `PreferenciasRepositoryImpl.kt`; amplia `PreferenciasPrivacidadeTest`.

```kotlin
fun observarConfiguracaoBloqueio(): Flow<ConfiguracaoBloqueio>
suspend fun definirBloqueioPorBiometria(habilitado: Boolean)   // false também desliga o automático
suspend fun definirBloqueioAutomatico(habilitado: Boolean)
suspend fun definirTempoParaBloquear(tempo: TempoParaBloquear)
fun observarAvisoBloqueioDesligadoPendente(): Flow<Boolean>
suspend fun definirAvisoBloqueioDesligadoPendente(pendente: Boolean)
```

Chaves: `privacidade_bloqueio_biometria`, `privacidade_bloqueio_automatico` (booleanas),
`privacidade_tempo_para_bloquear` (texto com o nome do enum; valor desconhecido → `PADRAO`),
`privacidade_aviso_bloqueio_desligado`.

- [ ] Teste que falha: padrões; desligar a biometria desliga o automático; tempo inválido gravado vira `PADRAO`;
  `migrarComBiometriaAntigaLigadaNaoLigaAChaveNova` (chave nova segue `false`, aviso pendente `true`).
- [ ] Implementar, rodar, commit: `feat(privacidade): preferências do bloqueio (C-100)`.

### Tarefa 5: `AutenticadorDoAparelho`

**Arquivos:** `AutenticadorDoAparelho.kt`, módulo Hilt; sem teste JVM próprio (envolve a API do sistema; é coberto
por falsos nas tarefas 6 a 8 e pelo aparelho).

```kotlin
enum class ResultadoAutenticacao { CONFIRMADO, CANCELADO, FALHOU }
interface AutenticadorDoAparelho {
    /** true se o aparelho tem digital, rosto ou bloqueio de tela que o BiometricPrompt aceite. */
    fun temCredencial(): Boolean
    fun pedir(activity: FragmentActivity, titulo: String, subtitulo: String, aoTerminar: (ResultadoAutenticacao) -> Unit)
}
```

Implementação `AutenticadorDoAparelhoImpl`: `BiometricManager.canAuthenticate(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
== BIOMETRIC_SUCCESS`; `PromptInfo` sem botão negativo (proibido com `DEVICE_CREDENTIAL`). Erros de cancelamento
(`ERROR_USER_CANCELED`, `ERROR_CANCELED`, `ERROR_NEGATIVE_BUTTON`) → `CANCELADO`; os demais → `FALHOU`;
`onAuthenticationFailed` (tentativa não reconhecida) não encerra. Registrar no log esperado × recebido (código do
erro, sem dados pessoais).

- [ ] Implementar, compilar, commit: `feat(privacidade): autenticador do aparelho (C-100)`.

### Tarefa 6: `ControleDeBloqueio`

**Arquivos:** `EstadoBloqueio.kt`, `ControleDeBloqueio.kt`; teste `ControleDeBloqueioTest` (JVM, com repositório,
relógio e autenticador falsos).

```kotlin
enum class EstadoBloqueio { CARREGANDO, ABERTO, BLOQUEADO }

@Singleton class ControleDeBloqueio @Inject constructor(
    preferencias: PreferenciasRepository, autenticador: AutenticadorDoAparelho, relogio: RelogioMonotonico,
) {
    val estado: StateFlow<EstadoBloqueio>
    suspend fun iniciar()                       // uma vez por processo; chamadas repetidas não mudam o estado
    fun confirmarDesbloqueio()                  // BLOQUEADO -> ABERTO
    fun aoIrParaSegundoPlano()                  // grava o instante só se ABERTO
    fun aoVoltarAoPrimeiroPlano()               // aplica PoliticaDeBloqueio.bloquearAoVoltar, na hora
    fun marcarSaidaEsperandoResultado()         // consumida na volta seguinte
}
```

`iniciar()`: lê a configuração; biometria desligada → `ABERTO`; ligada com credencial → `BLOQUEADO`; ligada sem
credencial → desliga biometria e automático, marca `AvisoBloqueioDesligadoPendente` e vai para `ABERTO`.
Depois de `iniciar()`, o controle **guarda a configuração em memória** (coleta `observarConfiguracaoBloqueio()` no
próprio escopo) e `aoIrParaSegundoPlano`/`aoVoltarAoPrimeiroPlano` **não suspendem**: o estado muda para `BLOQUEADO`
dentro da própria chamada de `ON_START`, antes de qualquer `onResume` desenhar. Com estado `CARREGANDO`, voltar ao
primeiro plano não muda nada. No PR 2,
`aoIrParaSegundoPlano` e `aoVoltarAoPrimeiroPlano` existem e são testados, mas só são ligados ao ciclo do processo
na tarefa 9.

- [ ] Teste que falha: `comecaCarregando`; `biometriaDesligadaAbre`; `biometriaLigadaBloqueia`;
  `semCredencialAbreDesligaEAvisa`; `confirmarAbre`; `intentNovoNaoAbreOApp` (nenhum método além de
  `confirmarDesbloqueio` leva de `BLOQUEADO` a `ABERTO`, inclusive `aoVoltarAoPrimeiroPlano` e `iniciar` repetido);
  `sairBloqueadoNaoRenovaOTempo`; `voltarDepoisDoTempoBloqueia`; `voltarAntesDoTempoNaoBloqueia`;
  `saidaEsperandoResultadoEConsumidaUmaVez`; `voltarMudaOEstadoNaPropriaChamada` (sem avançar o despachante de
  teste, o estado já é `BLOQUEADO` logo depois de `aoVoltarAoPrimeiroPlano()`).
- [ ] Implementar, rodar, commit: `feat(privacidade): controle do estado de bloqueio (C-100)`.

### Tarefa 7: `BloqueioActivity`, `BloqueioScreen` e integração na `MainActivity`

**Arquivos:** `BloqueioActivity.kt`, `BloqueioScreen.kt`, `AndroidManifest.xml`, `MainActivity.kt`,
`strings_privacidade.xml` (novo); testes `BloqueioCapturaTest` (Roborazzi) e `BloqueioViewModel`/estado, se houver.

- `BloqueioScreen(erro: Boolean, onDesbloquear: () -> Unit)`: conforme o mockup aprovado
  (`docs/mockups/privacidade/bloqueio.html`): título "MeuPonto bloqueado", texto "Use sua digital, o rosto ou a
  senha do aparelho para abrir.", botão "Desbloquear"; com erro, "Não foi possível confirmar. Tente de novo." e o
  botão "Tentar de novo". Usa só componentes existentes (cartão e botão principal).
- `BloqueioActivity : FragmentActivity`, `exported=false`, mesmo tema da `MainActivity`, aplica
  `AplicadorDeVisibilidade`. Ao criar (só quando `savedInstanceState == null`) pede a confirmação; guarda
  "confirmação em andamento" em `rememberSaveable`/`onSaveInstanceState` para a recriação não abrir a segunda
  janela. `CONFIRMADO` → `controle.confirmarDesbloqueio()` e `finish()` sem animação. Voltar →
  `moveTaskToBack(true)`. Se o estado já for `ABERTO` ao retomar, `finish()`.
- `MainActivity`: `installSplashScreen().setKeepOnScreenCondition { estado == CARREGANDO }`; chama
  `controle.iniciar()`; **coleta `controle.estado`** (com o ciclo de vida, a partir de `STARTED`) e, a cada
  `BLOQUEADO`, e também em `onNewIntent`, abre a `BloqueioActivity`
  (`FLAG_ACTIVITY_NO_ANIMATION`, sem duplicar se já estiver no topo); o conteúdo dentro de `MeuPontoTheme` fica num
  `Box` que, com estado diferente de `ABERTO`, **não desenha** (`drawWithContent {}` sem `drawContent()`) e some
  para o leitor de tela (`clearAndSetSemantics {}`), mas **continua composto**; o `ConditionalSplashGate`, os dois
  `AlertDialog` da Activity e os diálogos de `RootNavGraph` só começam com `ABERTO` (os estados que os disparam
  não são consumidos antes disso). Diálogos, folhas e menus do Compose são janelas próprias, que esse `Box` não
  cobre: quem os cobre é a `BloqueioActivity` opaca por cima; conferir no aparelho (fechamento do PR 3).

- [ ] `BloqueioCapturaTest`: escuro normal, claro com erro, escuro com fonte 2,0× a 360dp; conferir as imagens
  contra o mockup.
- [ ] Teste Robolectric da `BloqueioActivity`: recriar a Activity com a confirmação em andamento não chama
  `autenticador.pedir` de novo; `CANCELADO` mostra o estado de erro e mantém `BLOQUEADO`.
- [ ] Implementar; suíte completa; commit: `feat(privacidade): tela de bloqueio na abertura do app (C-100)`.

### Tarefa 8: Privacidade liga e desliga com confirmação; avisos

**Arquivos:** `PrivacidadeScreen.kt`, `PrivacidadeViewModel.kt`, `MainActivity.kt`/`MainViewModel.kt` (avisos),
`RegraDeVisibilidade` (passa a receber a biometria real), strings; testes `PrivacidadeViewModelTest`,
`PrivacidadeCapturaTest`.

- ViewModel: `fun pedirAlternarBiometria(ligar: Boolean)` emite o evento `PedirConfirmacao`; a tela chama
  `autenticador.pedir(...)` com a Activity e devolve em `fun aoConfirmar(resultado: ResultadoAutenticacao)`. Só
  `CONFIRMADO` grava. `uiState.semBloqueioDeTela` (de `autenticador.temCredencial()`): chave desabilitada e
  descrição "Configure um bloqueio de tela no aparelho para usar".
- "Bloqueio automático" fica **desabilitado** neste PR (a chave nova só passa a ser gravável na tarefa 9, quando
  o tempo fora do app passa a valer); nada grava `true` nela antes disso.
- O onboarding não oferece biometria (conferido por busca em 2026-12-27): o único caminho que liga é esta tela.
- Com a biometria ligada na API 33+: "Ocultar na tela de recentes" aparece ligada e desabilitada; as três
  Activities passam `biometriaLigada = true` a `RegraDeVisibilidade`. Na API < 33 a descrição da linha da biometria
  ganha "Ligue também Ocultar na tela de recentes para esconder a miniatura".
- `MainViewModel.init` passa a chamar `migrarChavesAntigasDePrivacidade()` (falha de leitura só registra no log e
  tenta de novo na abertura seguinte).
- Aviso das chaves antigas (diálogo padrão, uma vez, com `ABERTO`, depois dos demais diálogos): título "Bloqueio
  do app agora funciona"; texto "As opções de Privacidade passaram a valer de verdade e começam desligadas. Ligue
  as que quiser."; botões "Abrir Privacidade" (navega e marca visto) e "Agora não" (marca visto).
- Aviso de bloqueio desligado (mesmo padrão, um botão "Entendi"): "O bloqueio do app foi desligado porque o
  aparelho está sem bloqueio de tela."

- [ ] Testes que falham no ViewModel: `ligarSemConfirmarNaoGrava`; `ligarConfirmadoGrava`;
  `desligarPedeConfirmacao`; `semBloqueioDeTelaNaoEmitePedido`.
- [ ] Implementar; regravar capturas de Privacidade (chave desabilitada sem bloqueio de tela, recentes travada);
  suíte completa e catracas; commit: `feat(privacidade): ligar e desligar o bloqueio com confirmação (C-100)`.

### Fechamento do PR 2

- [ ] Codex normal e adversária.
- [ ] Aparelho, **com o dono presente** (roteiro entregue a ele): ligar a biometria (confirma); fechar o app e
  abrir → tela de bloqueio → confirmar → app onde estava; cancelar a confirmação → mensagem de erro; voltar na tela
  de bloqueio → sai do app; bater ponto pelo widget com o app bloqueado; widget que precisa abrir o app → bloqueio
  antes; recentes sem conteúdo; desligar a biometria (confirma). Sem o dono: conferir por `adb` que a Activity do
  topo é a `BloqueioActivity` depois de `am start` com `ACTION_REGISTRAR_PONTO` (item 1 do foco de revisão).
  Restaurar o backup e conferir hashes.
- [ ] PR, antes × depois, merge.

---

## PR 3 — Bloqueio automático

### Tarefa 9: segundo plano e saída esperando resultado

**Arquivos:** `gradle/libs.versions.toml` e `app/build.gradle.kts` (`androidx.lifecycle:lifecycle-process`, mesma
versão de `lifecycleRuntimeKtx`), `MeuPontoApplication.kt`, `MainActivity.kt`,
`presentation/screen/settings/backup/BackupEfeitos.kt`; amplia `ControleDeBloqueioTest`.

- `MeuPontoApplication`: observador de `ProcessLifecycleOwner` → `ON_STOP` chama `aoIrParaSegundoPlano()`,
  `ON_START` chama `aoVoltarAoPrimeiroPlano()`.
- `MainActivity.startActivityForResult(intent, requestCode, options)`: se `requestCode >= 0`, chama
  `controle.marcarSaidaEsperandoResultado()` antes do `super`.
- `BackupEfeitos`: marcar antes de cada `CustomTabsIntent.launchUrl` do login da nuvem.
- Privacidade: habilitar a chave "Bloqueio automático" (gravação direta, sem confirmação, só com a biometria
  ligada) e marcar a saída esperando resultado antes de `autenticador.pedir(...)` nesta tela (em Android antigo a
  tela de senha do sistema pode parar o app).
- Conferir no aparelho, por log (`ON_STOP` recebido ou não): pedido de permissão, cobrança da Play, avaliação da
  Play. Se algum parar o app e for fluxo de resultado, marcar também; registrar o achado no PR.

- [ ] Testes que faltarem em `ControleDeBloqueioTest`: `automaticoDesligadoNaoBloqueiaAoVoltar`;
  `imediatamenteBloqueiaACadaVolta`; `marcacaoNaoValeParaASaidaSeguinte`.
- [ ] Implementar; suíte; commit: `feat(privacidade): bloqueio automático por tempo fora do app (C-100)`.

### Tarefa 10: linha "Bloquear depois de"

**Arquivos:** `PrivacidadeScreen.kt`, `PrivacidadeViewModel.kt`, strings, `IconesApp` (ícone `Temporizador`,
Phosphor `timer`, se não houver equivalente; mostrado ao dono junto do da tarefa 2); testes de ViewModel e captura.

- `ItemDeGrupo` com o valor à direita ("Imediatamente", "1 minuto", "5 minutos", "15 minutos"); tocar abre a
  escolha em lista de rádio, com o mesmo componente de "Repetir" em
  `presentation/screen/settings/backup/BackupAgendamento.kt`. Habilitada só com biometria e automático ligados.
- Resumo do grupo "Proteção do app" fechado: "Biometria desligada"; "Biometria ligada · Sem bloqueio automático";
  "Biometria ligada · Bloqueia depois de 1 minuto" (ou "Bloqueia imediatamente").

- [ ] Testes do ViewModel: `escolherTempoGrava`; `linhaDesabilitadaSemAutomatico`.
- [ ] Implementar; regravar capturas (normal, 2,0×, seletor aberto); suíte e catracas; commit:
  `feat(privacidade): escolha do tempo para bloquear (C-100)`.

### Fechamento do PR 3 e da C-100

- [ ] Codex normal e adversária.
- [ ] Aparelho, **com o dono presente**: "Imediatamente" → sair e voltar bloqueia; tirar foto de comprovante e
  escolher arquivo → volta sem bloquear; sair e voltar com um diálogo, uma folha e um menu abertos → nada do conteúdo
  aparece antes do bloqueio; `adb exec-out screencap` com "Bloquear captura de tela" ligada e um diálogo, uma folha
  e um menu abertos → preto (se não sair preto, aplicar a marca também nessas janelas e registrar no PR); login do Google Drive completo com o bloqueio ligado; "1 minuto" → voltar
  em 30 s abre, em 70 s bloqueia; compartilhar o dia e voltar → bloqueia em "Imediatamente". Restaurar e conferir
  hashes.
- [ ] PR, antes × depois, merge.
- [ ] `plano-correcoes.md`: C-100 `Implementada` → `Revisada` → `OK`; resumir em `docs/PLANEJAMENTO.md`; apagar a
  spec e este plano conforme a regra do projeto; atualizar o arquivo de retomada.
