# Restauração local: preparar com o app aberto, aplicar na abertura (C-122, plano)

**Objetivo:** restaurar um backup local termina sempre no estado antigo inteiro ou no novo inteiro, ou para sem apagar
nada e sem abrir os dados.

**Arquitetura:** o preparo monta e confere o pacote em `no_backup/restauracao_local/preparando/`; uma renomeação para
`pronto/` decide; o processo termina; `MeuPontoApplication.attachBaseContext` aplica item a item antes de qualquer
leitura; um portão impede o Room de abrir enquanto houver aplicação parada.

**Spec:** `docs/superpowers/specs/2026-12-30-c122-restauracao-local-aplicar-na-abertura-design.md`, citada como "spec §n";
perguntas como P1 a P8, medições como M1 a M8, suposições como S1 a S13, resíduos como R1 a R8.

**Substitui** `2026-12-29-c122-restauracao-local-segura.md`. O PR 1 daquele plano (caracterização) já está na master e
continua valendo; os PRs 2 a 4 dele não serão feitos.

**Nenhum código de produção antes de:** (a) o dono aprovar a spec e responder P1 a P8; (b) o PR 0 confirmar M1, M2, M4 e
M6. O plano supõe as respostas recomendadas; resposta diferente muda as tarefas marcadas com a pergunta.

Caminhos de produção são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`; os de teste, a
`app/src/test/java/br/com/tlmacedo/meuponto/`. Linhas citadas valem para `3efdd2f2`; cada tarefa confere o trecho antes
de editar e, se divergir, para e relata.

## Restrições globais

- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`.
- Suíte completa em todo PR: `./gradlew :app:testDebugUnitTest`, 0 falhas. Falha instável conhecida (C-116, meia-noite):
  repetir isolada e registrar no PR, sem mascarar.
- **Sem mudança de esquema.** Banco na versão 80; nenhuma entidade, DAO ou migração é tocada.
- **Formato do backup intocado:** manifesto, nomes de entrada e constantes `ENTRY_*`.
- **Nuvem intocada:** `git diff origin/master -- <SubstituicaoSeguraBanco.kt> <SubstituicaoSeguraBancoTest.kt>` vazio em
  todo PR.
- **Revisão em todo PR de código:** `/codex:review` **e** `/codex:adversarial-review`, com a spec §4 colada no pedido.
  Achado fora do modelo vira resíduo na spec §13 e não bloqueia. Codex no limite: revisor Sonnet, registrado no PR.
- **Critério de parada:** defeito alto dentro do modelo em duas rodadas seguidas no mesmo PR: parar e perguntar ao dono.
- Testes com arquivos reais (`TemporaryFolder` ou contexto do Robolectric), `application = android.app.Application::class`
  quando o teste monta o próprio Room, toda thread com `join` limitado, nenhum dado real.
- Texto para a pessoa só em `strings*.xml`; falha de domínio por chave (`TextoBackupLocal`); técnico em `textoTecnico`.
- Catracas quando tocar `presentation/` ou texto: `check_tamanho_arquivos.sh`, `check_textos.sh`, `check_tokens.sh`,
  `check_icones.sh`. `BackupViewModel.kt` (1.278 linhas) e `OnboardingViewModel.kt` (928) **não podem crescer**.
- Um commit por tarefa, `tipo(backup): … (C-122)`.

## Mapa dos PRs

| PR | Conteúdo | Ligado ao app? | Adversária | Mockup | Aparelho | Depende de |
| --- | --- | --- | --- | --- | --- | --- |
| Docs | Spec e este plano | — | — | — | — | — |
| 0 | Medições M1 a M8; resultado escrito na spec | Sem código de produção | — | — | **Sim** | Aprovação da spec |
| 1 | Aplicação na abertura: estados, lista, retomada | Não | **Sim** | Não | Não | 0 |
| 2 | Preparo: extração, conferência, migração, `pronto/`; trava; limpeza na exclusão de conta | Só a limpeza na exclusão | **Sim** | Não | Não | 1 |
| 3 | Partida, portão, processo parado, telas e avisos | Ligado e **inerte**: nada cria `pronto/` | **Sim** | **Sim, antes do código** | Sim | 1 e mockup |
| 4 | Restauração local passa a usar o preparo; reinício; voltar bloqueado | **Sim** | **Sim** | Não | **Sim, roteiro completo** | 2 e 3 |

**Quatro PRs de código, e não três.** A revisão estimou três, com a tela por último. Nessa ordem, a restauração ficaria
ligada sem tela para o caso parado. Aqui a tela e o portão entram antes da ligação, e as peças se dividem em duas para
caber numa revisão. Não há flag: até o PR 4, nenhum código de produção cria `pronto/`.

Ordem de mesclagem: 0, 1, 2 e 3 (podem ser feitos em paralelo depois do 1), 4.

---

## O que se aproveita do PR #320

Branch `feat/c122-pr2-pecas-troca-segura`, a partir de `be2fc2a6`. Os commits misturam peças que ficam e que saem, então
**não há `cherry-pick`**: copia-se com `git show feat/c122-pr2-pecas-troca-segura:<caminho>` e adapta-se.

| Arquivo no #320 | Destino | Como |
| --- | --- | --- |
| `data/repository/RestauracaoLocalSegura.kt`: `LocaisRestauracao` | PR 1, `PastasRestauracao.kt` | Cópia adaptada: caem marca, guarda, descarte, diário e marcadores; entram os cinco nomes |
| Idem: `copiarParaODisco`, `sincronizarPastaNoDisco`, `OperacoesArquivo` | PR 1, `OperacoesDisco.kt` | Cópia adaptada: renomeação passa a `Files.move(ATOMIC_MOVE)` e guarda o motivo da recusa; sincronização conforme M1 |
| Idem: `conferirPacote`, `exigirSemAuxiliarComDados` | PR 1 e PR 2 | Reescrita curta, com a mesma ideia |
| Idem: diário, fases, `trocarEstadoLocal`, `desfazerTroca`, marcadores, `recuperarRestauracaoInterrompida` | — | Não se aproveita |
| `data/repository/SubstituicaoSeguraBanco.kt`: `comprovadamenteAusente`, `tamanhoComprovado`, `comprovadamenteSemDados` | PR 1, `OperacoesDisco.kt` | **Copiar só as três funções**, trocando o log. O arquivo ainda traz o endurecimento da nuvem e não pode vir inteiro (decisão 5) |
| Idem: `fecharBancoParaTroca` e o resto do diff | C-132 | Fica na branch: aqui o banco nunca é fechado com o app vivo |
| `data/local/database/util/TrincoTrocaBanco.kt` e teste | — | Não se aproveita: o portão decide na partida. Da ideia fica "falhar na hora, nunca esperar" |
| `CenarioRestauracaoLocal.kt` (teste) | PR 1 | Cópia adaptada: retrato por hash, bancos reais, `-wal` órfão real |
| `TrocaEstadoLocalTest.kt`, `ProvaPositivaRestauracaoTest.kt`, `RecuperacaoRestauracaoTest.kt` | PR 1 e PR 2 | Reescrita: aproveitam-se as varreduras "queda em cada operação" e "operação que mente" e os casos de pacote inválido |
| `DiarioRestauracaoTest.kt` | PR 1, `ListaDoPacoteTest.kt` | Só os casos de arquivo truncado, com lixo e pasta no lugar do arquivo |
| `DevolucaoPastaNoDesfazerTest.kt` | — | Não se aproveita |
| `FechamentoBancoParaTrocaTest.kt`, `TransacaoDepoisDeFecharTest.kt`, mudança em `SubstituicaoSeguraBancoTest.kt` | C-132 | Ficam na branch |
| `2026-12-30-c122-revisao-de-desenho.md` | PR 0 | Copiar para a master: a spec nova a cita |

**Destino do #320:** fechar sem mesclar quando o dono aprovar a spec, com link para ela. **A branch fica**: a C-132
aponta para o commit `a570176d`, que só existe ali. Só é apagada depois da C-132 e com confirmação do dono.

**Destino da spec e do plano antigos:** levam no topo o aviso de substituídos (feito junto com este plano). Continuam no
repositório até o PR 4, porque registram o que o PR 1 mediu (`-wal` órfão, Room depois de fechar). No fechamento, o
resumo vai para o `PLANEJAMENTO.md` e os quatro documentos são apagados.

---

## PR 0 — Medições no aparelho

Uma branch só, `docs/c122-medicoes`, mesclada na master: resultado na spec e o app de medição em `tools/medicao-c122/`, fora
do build do app. Assim nenhuma branch fica solta. O diretório é apagado no fechamento (Tarefa 4.5).

### Tarefa 0.1: app de medição

- Projeto Android mínimo em `tools/medicao-c122/`, fora do `settings.gradle.kts`, `applicationId`
  `br.com.tlmacedo.medicao.c122`, `minSdk` 26, sem Firebase nem permissões. Escreve JSON em `files/resultado.json`.
- [ ] `ApplicationMedicao` registra `attachBaseContext`, provedor (`initOrder="200"`) e `onCreate` (M6).
- [ ] M1, M2, M3, M4, M5 e M8 como na spec §15, cinco repetições de cada tempo, com mediana e pior caso.
- [ ] Rodar no emulador API 26 antes de ir ao aparelho.

### Tarefa 0.2: aparelho do dono (depende da P8)

- [ ] `adb devices`; confirmar com o dono; espaço livre de pelo menos 2 GB.
- [ ] Backup, com o app parado: `adb shell am force-stop <pacote>` e depois
  `adb exec-out run-as <pacote> tar -cf - databases files no_backup > <arquivo>`; conferir o tar e anotar os hashes de
  `meuponto.db` e `-wal`. `<pacote>` é o da instalação do dia a dia (debug: `br.com.tlmacedo.meuponto.debug`).
- [ ] M7, só leitura. Forçar parada e abrir o app muda arquivos dele por uso normal; anotar.
- [ ] Instalar o app de medição, rodar, trazer o resultado e desinstalar **só ele**.
- [ ] Conferir que o Meu Ponto abre, com o mesmo `user_version`. Restaurar só se algo mudou fora do uso normal.

### Tarefa 0.3: resultado

- [ ] Ler o manifesto mesclado de **release** e comparar os provedores (S5).
- [ ] Escrever os números na spec §15 e atualizar a §16. Copiar a revisão de desenho para a master.
- [ ] M1, M2, M4 ou M6 derrubados: **parar** e levar ao dono com a mudança prevista na spec §15.

---

## PR 1 — Aplicação na abertura (não ligada)

Branch `feat/c122-aplicacao-na-abertura`. Pacote novo `data/local/restauracao/`. Nada é chamado pelo app. O código não
usa Hilt, Timber, SQLite nem DataStore (spec §7.1).

**Criar:** `PastasRestauracao.kt`, `OperacoesDisco.kt`, `ListaDoPacote.kt`, `AplicacaoNaAbertura.kt`, `RegistroAplicacao.kt`.
**Criar (teste):** `CenarioRestauracao.kt`, `OperacoesDiscoTest.kt`, `ListaDoPacoteTest.kt`, `DecisaoNaAberturaTest.kt`,
`AplicacaoDeItemTest.kt`, `QuedaNaAplicacaoTest.kt`.

### Tarefa 1.1: pastas e operações de disco

```kotlin
/** O nome da pasta de trabalho é o estado (spec §5). */
internal enum class EstadoRestauracao(val pasta: String) { PREPARANDO, PRONTO, APLICANDO, APLICADO, DESCARTADO }

internal class PastasRestauracao(val banco: File, val arquivos: File, val trabalho: File) {
    fun de(estado: EstadoRestauracao): File
    companion object { fun de(context: Context): PastasRestauracao }
}

/** Trocável nos testes: cada operação é um ponto de queda e de recusa. */
internal interface OperacoesDisco {
    /** Atômica; lança com o motivo. Nunca copia. Sincroniza destino e origem. */
    fun renomear(origem: File, destino: File)
    fun criarPasta(pasta: File)
    fun apagarTudo(alvo: File): Boolean
    fun sincronizarArquivo(arquivo: File)
    fun sincronizarPasta(pasta: File)
}
```

- [ ] Testes: renomeia arquivo e pasta; recusa sobre pasta com arquivos e nada muda; origem ausente lança; "não dá para
  ver" não é "não existe"; falha ao sincronizar é registrada e não vira falha da renomeação.
- [ ] Falham → implementar → passam → commit.

### Tarefa 1.2: lista do pacote

```kotlin
internal data class ListaDoPacote(
    val tipo: TipoPacote,                      // COMPLETO, SO_BANCO
    val app: Int,
    val banco: BancoDaLista,                   // tamanho, sha256, userVersion
    val arquivos: Map<String, Long>,           // "comprovantes/2026/a.jpg" -> tamanho
    val aoConcluir: Set<AcaoAoConcluir>        // ONBOARDING_CONCLUIDO, LIMPAR_REFERENCIAS, REFAZER_RECALCULOS
)
internal sealed interface LeituraDaLista { data class Lida(val lista: ListaDoPacote) : LeituraDaLista; data class Ilegivel(val motivo: String) : LeituraDaLista }
```

- [ ] Testes: ida e volta; nome com espaço, acento, `;`, `%` e quebra de linha; cortada em **cada** byte é ilegível;
  linha trocada é ilegível; `formato` desconhecido; `total` errado; caminho com `..`, absoluto ou fora das quatro pastas
  é recusado; arquivo ausente; pasta no lugar do arquivo.
- [ ] Implementar → commit.

### Tarefa 1.3: decisão pelo nome

```kotlin
internal sealed interface ResultadoDaPartida {
    data object NadaAFazer : ResultadoDaPartida
    data object Aplicada : ResultadoDaPartida
    data object Descartada : ResultadoDaPartida
    data class Parada(val motivo: MotivoParada, val item: ItemRestaurado?, val detalhe: String) : ResultadoDaPartida
}

/** Nunca lança. [versaoMaxima]: maior versão de banco que este app abre. */
internal fun aplicarRestauracaoPendente(
    pastas: PastasRestauracao, versaoMaxima: Int, disco: OperacoesDisco, registro: RegistroAplicacao
): ResultadoDaPartida
```

- [ ] `DecisaoNaAberturaTest`: a tabela da spec §7.2 escrita à mão, com as 32 combinações dos cinco nomes e, nas que têm
  `antigo/` onde não deveria, Parada sem nada apagado (retrato por hash).
- [ ] `pronto/` recusado por: lista ilegível, foto a menos, a mais ou cortada, hash do banco, auxiliar ao lado, versão
  maior. Todos: `descartado/`, estado antigo idêntico.
- [ ] Recusa ao renomear `pronto/` para `descartado/` é **Parada**, não abertura.
- [ ] Sem pasta de trabalho: nenhuma criação de arquivo.
- [ ] Implementar → commit.

### Tarefa 1.4: um item de cada vez

- [ ] `AplicacaoDeItemTest`: as 12 combinações da spec §7.3 para cada pasta e para o banco; no banco, também cada
  subconjunto de auxiliares, no lugar oficial e em `antigo/banco/`.
- [ ] Casos próprios: item que não existia; arquivo no lugar de pasta vai para `antigo/`; pasta recriada vai para
  `deixado/` e nada se perde; duas recriações seguidas; `SO_BANCO` não toca nas pastas; `datastore` com arquivo regravado
  e arquivo a mais é aceita; foto cortada é Parada; `-wal` real com dados fica em `antigo/` e o banco antigo abre dali
  com eles.
- [ ] Implementar → commit.

### Tarefa 1.5: queda e recusa em todos os pontos

- [ ] `QuedaNaAplicacaoTest`: conta as operações de uma aplicação inteira e, para cada uma, cai **antes** e **depois**;
  chama de novo; exige estado novo inteiro e estado antigo inteiro em `aplicado/antigo/`.
- [ ] Queda dupla em todos os pares. Recusa em cada operação: Parada ou descarte, nada apagado; sem a recusa, conclui.
- [ ] Repetir em `COMPLETO`, `SO_BANCO`, sem banco antigo e sem pastas antigas.
- [ ] Suíte completa → commit → PR.

**Aceite:** enumerações verdes; `rg "aplicarRestauracaoPendente" app/src/main` só acha a definição.

---

## PR 2 — Preparo (não ligado) e limpeza na exclusão de conta

Branch `feat/c122-preparo`.

**Criar:** `data/local/restauracao/LeitorDeZipConferido.kt`, `PreparoRestauracao.kt`, `MigracaoDoPacote.kt`,
`TravaRestauracao.kt`.
**Alterar:** `data/repository/BackupRepositoryImpl.kt` (extrair, sem mudar comportamento, validação de nome e manifesto e
`normalizarStatusLegadosChamados`), `data/service/LimpezaDadosUsuario.kt`, `domain/usecase/backup/TextoBackupLocal.kt`,
a tabela de textos do assunto e `res/values/strings_dom_backup_local.xml`.
**Criar (teste):** `LeitorDeZipConferidoTest.kt`, `PreparoRestauracaoTest.kt`, `QuedaNoPreparoTest.kt`,
`MigracaoDoPacoteTest.kt`, `TravaRestauracaoTest.kt`. **Alterar (teste):** `LimpezaDadosUsuarioTest.kt`.

### Tarefa 2.1: ZIP cortado

- [ ] Caracterizar (S10): ZIP cortado em cada fronteira de entrada lido por `ZipInputStream`. Se o corte **for**
  percebido, relatar e dispensar o leitor.
- [ ] Testes do leitor: inteiro; cortado em cada fronteira, no índice e no registro final; com comentário; quantidade
  divergente; ZIP64.
- [ ] Implementar → commit.

### Tarefa 2.2: extração direta e espaço

- [ ] Testes: banco e fotos chegam idênticos; nenhuma cópia do pacote em `cache/` ou na pasta de trabalho; caminho
  inseguro, manifesto errado, vazio, sem banco; `.db` solto vira `SO_BANCO`; pouco espaço antes e durante; cancelamento no
  meio apaga `preparando/`. Em todos os erros, hashes oficiais iguais e **banco ainda aberto e consultável**.
- [ ] Implementar; `ensureActive()` no laço de cópia → commit.

### Tarefa 2.3: migração do banco do pacote (P3)

- [ ] Provar S6: `Room.databaseBuilder` com caminho absoluto abre, migra e não toca em `databases/meuponto.db`.
- [ ] Testes: banco de versões antigas com schema versionado chega à 80; migração que falha é falha do preparo; depois de
  fechar não há auxiliar com dados; instância do pacote e instância do app abertas juntas não se misturam.
- [ ] Usar o mesmo `addMigrations(*MeuPontoDatabase.MIGRATIONS)`, **sem** `fallbackToDestructiveMigrationOnDowngrade`.
- [ ] Se a P3 for "na primeira abertura": cai esta tarefa e R8 sobe de gravidade na spec. → commit.

### Tarefa 2.4: lista, confirmação e queda

```kotlin
@Singleton
class PreparoRestauracao @Inject constructor(...) {
    /** Passos 1 a 9 da spec §6. Falha: nada mudou e a trava foi solta. */
    suspend fun preparar(origem: InputStream, tamanho: Long?, primeiroUso: Boolean): Result<Unit>
    /** Passo 10, só a renomeação. Sucesso: a trava NÃO é solta; quem chama encerra o processo. */
    suspend fun confirmar(): Result<Unit>
    suspend fun descartar()
}
```

- [ ] Testes: lista bate com os bytes finais; impressões digitais saem antes da lista; `aoConcluir` conforme tipo e
  primeiro uso; pasta ausente vira vazia; recusa com `pronto/`, `aplicando/` e exclusão de conta em andamento; sobras de
  outros nomes são apagadas antes, e `aplicado/antigo/` só com o banco abrindo.
- [ ] `QuedaNoPreparoTest`: queda antes e depois de cada operação, seguida de `aplicarRestauracaoPendente` (PR 1): antigo
  inteiro até `pronto/`, novo inteiro depois.
- [ ] Implementar → commit.

### Tarefa 2.5: trava e exclusão de conta

- [ ] `TravaRestauracaoTest`: segunda falha na hora; confirmação bem-sucedida não solta; falha e cancelamento soltam.
- [ ] `LimpezaDadosUsuarioTest`: cada um dos cinco nomes some; falha ao apagar entra nas essenciais; pasta ausente não é
  falha; `exclusao_conta_em_andamento` continua lá.
- [ ] `apagarDados()` ganha o passo `pasta:restauracao_local`. É a única parte em uso neste PR → commit.
- [ ] Suíte completa → PR.

---

## PR 3 — Partida, portão, processo parado e telas

Branch `feat/c122-portao-e-parada`. Ligado e inerte.

### Tarefa 3.0: mockup (antes de qualquer código deste PR)

- [ ] Skill `/taste-skill:design-taste-frontend` e modelos de T1 a T4 (spec §14): claro, escuro, 360dp com fonte 2,0×.
  Mostrar ao dono, com a pergunta de aprovação. Vale a redação aprovada, não a proposta da spec.

**Criar:** `data/local/restauracao/PortaoDoBanco.kt`, `FabricaDeTarefasParada.kt`, `ConclusaoDaRestauracao.kt`,
`DiagnosticoRestauracao.kt`; `presentation/restauracao/RestauracaoParadaActivity.kt`, `RestauracaoParadaConteudo.kt`,
`AvisoRestauracao.kt`.
**Alterar:** `MeuPontoApplication.kt`, `di/DatabaseModule.kt:50-58`, `domain/service/MigracaoManager.kt` (desmarcar), `AndroidManifest.xml`, `presentation/MainActivity.kt`,
`presentation/widget/WidgetConfigActivity.kt`, `presentation/widget/MeuPontoWidget.kt` (os 8 receptores),
`presentation/widget/WidgetRegistrarPontoActionCallback.kt`, `data/service/wear/WearSyncListenerService.kt`,
`receiver/LembreteAlarmReceiver.kt`, `receiver/ReagendarLembretesReceiver.kt`, os dois receptores de debug,
`data/service/MeuPontoFirebaseMessagingService.kt` (só um teste que fixa que não muda), `res/values/strings_backup.xml`.

### Tarefa 3.1: portão

```kotlin
/** Decidido uma vez por processo, em attachBaseContext. Sem Hilt: existe antes dele. */
object PortaoDaPartida {
    val estado: EstadoDoPortao                 // Aberto, Fechado(motivo)
    internal fun decidir(resultado: ResultadoDaPartida)
    @VisibleForTesting internal fun redefinir()
}
class BancoBloqueadoException : IllegalStateException(...)
internal class FabricaComPortao(private val real: SupportSQLiteOpenHelper.Factory) : SupportSQLiteOpenHelper.Factory
```

- [ ] Testes com Room real e portão fechado: DAO, `withTransaction`, `Flow`, `DatabaseCheckpointManager` e
  `ImpressaoDigitalDadosBackup` falham em até 5 s e nenhum arquivo nasce em `databases/`. Portão aberto: Room igual ao de
  hoje (modo WAL, migrações e downgrade).
- [ ] Implementar → commit.

### Tarefa 3.2: partida

- [ ] Testes com a `MeuPontoApplication` real no Robolectric: `pronto/` montado antes de criar a aplicação termina
  aplicado; `aplicando/` impossível fecha o portão; em Parada, `super.onCreate()` não roda (S7) e `files/` não ganha
  arquivo; aparelho bloqueado fecha com `AGUARDANDO_DESBLOQUEIO`; exceção inesperada não derruba o processo.
- [ ] `attachBaseContext`: desbloqueio → `aplicarRestauracaoPendente` → `PortaoDaPartida.decidir`. `onCreate`: portão
  fechado retorna, com `@SuppressLint("MissingSuperCall")` e o motivo em comentário.
- [ ] `aplicacao.log` é enviado ao Timber na primeira partida com o portão aberto → commit.

### Tarefa 3.3: entradas com o portão fechado

- [ ] Um teste por linha da tabela da spec §8.2, cada um conferindo que nada foi criado em `files/` e `databases/`.
- [ ] `FabricaDeTarefasParada`: qualquer nome de classe devolve uma tarefa que responde `Result.retry()`. O projeto não
  tem `work-testing`; testar a tarefa direto e deixar a repetição real para o aparelho (S9).
- [ ] Os quatro receptores e `WearSyncListenerService` trocam `@AndroidEntryPoint` por `EntryPointAccessors`, depois de
  conferir o portão. Antes da troca, fixar em teste o comportamento de hoje com o portão aberto.
- [ ] S8: com o portão fechado, criar `MainActivity` e `WidgetConfigActivity` não cria arquivo nem abre o banco. Se criar,
  achar o `init` responsável e injetá-lo com `Lazy` → commit.

### Tarefa 3.4: depois de aplicar

- [ ] `ConclusaoDaRestauracaoTest`: ações rodam antes de a navegação decidir e de `executarMigracoesPendentes()`; em
  `SO_BANCO` os recálculos de ponto rodam de novo e o apelido do backup não muda (spec §12); repetir é inofensivo; falha numa ação mantém
  `aplicado/`; `antigo/` só sai depois de abrir o banco (P1); banco que não abre mantém tudo; `aplicado/` só some depois
  do aviso; aplicação em segundo plano ainda avisa na tela seguinte; limpeza que falha não impede a abertura.
- [ ] Implementar → commit.

### Tarefa 3.5: telas e avisos

- [ ] T1 a T4 aprovadas, com capturas Roborazzi (claro, escuro, 360dp a 2,0×) e TalkBack.
- [ ] Diagnóstico: teste que falha se aparecer nome de arquivo, emprego, e-mail ou caminho de foto.
- [ ] "Tentar de novo" reinicia o processo; não chama a aplicação no processo atual.
- [ ] Catracas, suíte completa → PR.

**Aparelho (PR 3):** backup; instalar por cima; conferir que o app abre normal, com widget, relógio e lembrete. A T1 é
forçada em **emulador**, não no aparelho do dono. Restaurar e conferir hashes.

---

## PR 4 — Ligação

Branch `feat/c122-liga-restauracao`.

**Alterar:** `domain/repository/BackupRepository.kt`, `data/repository/BackupRepositoryImpl.kt`,
`domain/usecase/backup/RestaurarBackupComIntegridadeUseCase.kt`, `presentation/screen/settings/backup/BackupViewModel.kt`
(importar, restaurar da lista e a trava em `restaurarDaNuvem`), `BackupScreen.kt`, `BackupTopo.kt`, `BackupEfeitos.kt`,
`presentation/screen/onboarding/OnboardingViewModel.kt:664-710`, `OnboardingScreen.kt`,
`data/repository/AuthRepositoryImpl.kt`, `presentation/util/AppRestartHelper.kt` (função nova; a atual não muda).
**Criar:** `presentation/screen/settings/backup/RestauracaoLocalFluxo.kt`, para os ViewModels não crescerem.
**Alterar (teste):** `BackupDocumentosFeriasTest`, `BackupSimulacaoVersaoTest`, `BackupJustificativasDiaTest`,
`RestauracaoLocalJanelaTest`, `RestaurarBackupComIntegridadeUseCaseTest`, `AuthRepositoryImplTest`.

### Tarefa 4.1: repositório

- [ ] Inverter primeiro os testes de `RestauracaoLocalJanelaTest`: durante o preparo, o caminho oficial tem banco, o DAO
  responde e uma queda deixa tudo igual. Falham com o código atual.
- [ ] Os outros três testes passam a fazer preparo, confirmação, aplicação e **só então** abrir o Room. Extrair um
  auxiliar de teste único. Não afrouxar asserção.
- [ ] `importarBanco` e `restaurarBackupLocal` passam a significar "preparado", com nome e KDoc que digam isso. Apagar
  `aplicarStaging`, `restaurarSnapshot`, `criarSnapshotAtual` e `limparDestinosAtuais`.
- [ ] `realizarBackupLocal` e `exportarBanco` esperam a trava → commit.

### Tarefa 4.2: confirmação e reinício

- [ ] Testes: mensagem e espera **antes** da renomeação; recusa ao renomear não reinicia e diz que nada mudou; depois de
  `pronto/` o encerramento é chamado mesmo se abrir a tela lançar ou não houver tela inicial; escopo cancelado depois da
  renomeação ainda encerra.
- [ ] Implementar `reiniciarParaAplicar()`, com o encerramento injetável no teste → commit.

### Tarefa 4.3: três chamadores, trava e voltar

- [ ] Primeiro uso: não chama mais `marcarOnboardingConcluido()`; passa `primeiroUso = true`. Teste: pacote sem a
  preferência abre na Home depois de aplicado; pacote recusado continua no primeiro uso.
- [ ] Voltar (seta e gesto) bloqueado durante a restauração local, com a mesma aparência. Nuvem: C-132 (P7).
- [ ] Trava no chamador da nuvem (P6), nos dois sentidos, e em `AuthRepositoryImpl.executarExclusao`. Conferir se há outro
  chamador além de `restaurarDaNuvem`.
- [ ] Catracas, suíte completa → commit.

### Tarefa 4.4: aparelho (obrigatória antes do merge)

- [ ] `am force-stop` e só então backup por adb de `databases files no_backup`, hashes anotados. Backup do próprio app guardado **fora** do aparelho.
- [ ] Instalar por cima (`adb install -r`), `PRAGMA user_version` = 80.
- [ ] Restaurar um backup real da lista e um por "Importar": conferir contagens, fotos, logo, preferências e aviso.
- [ ] `am force-stop` durante o preparo: dados antigos e aviso.
- [ ] `am force-stop` logo depois da confirmação e, se possível, durante a aplicação: conclui ao abrir.
- [ ] Partida por lembrete com `pronto/` no disco: medir o tempo, procurar ANR no logcat, aviso na tela seguinte (S13).
- [ ] Backup antigo que exige migração; `.db` solto preserva fotos.
- [ ] Widget, relógio e backup automático depois de restaurar. Repetir uma restauração da nuvem, sem mudança.
- [ ] `no_backup/restauracao_local/` ausente no fim. **Devolver o backup do aparelho** com o app parado, removendo antes
  essa pasta se existir, e conferir hashes.

### Tarefa 4.5: fechamento

- [ ] `plano-correcoes.md`: C-122 `Implementada` → `Revisada` → `OK`. C-116: repetir a suíte sob carga e registrar.
- [ ] Resumo no `PLANEJAMENTO.md`; apagar as duas specs, os dois planos, a revisão de desenho e `tools/medicao-c122/`.
- [ ] Levar à C-132 o que ficou na branch do #320.

---

## Foco de revisão

| # | Caso | Por que escapa | Onde é provado |
| --- | --- | --- | --- |
| F1 | Aplicação chamada em `onCreate`, depois do Firebase | O teste JVM não inicia os provedores | 3.2, M6 |
| F2 | Pacote recusado que fica em `pronto/` e é aceito depois, por cima de pontos novos | A recusa parece inofensiva | 1.3 |
| F3 | Pasta recriada durante a parada bloqueia para sempre | Só aparece na segunda tentativa | 1.4 |
| F4 | Portão que derruba a tela de parada | Lançar na criação do Room parece mais simples | 3.1, 3.2 |
| F5 | Lista calculada antes de migrar ou limpar preferências | O preparo passa e toda abertura recusa | 2.4 |
| F6 | App vivo depois de `pronto/` | O reinício de hoje retorna sem encerrar | 4.2 |
| F7 | Primeiro uso marcado como concluído sem dados | A gravação vai para o estado errado | 4.3 |
| F8 | Conta excluída e cópia dos dados em `aplicado/antigo/` | A pasta é nova e está fora de `files/` | 2.5 |
| F9 | Teste de queda que fecha a conexão com educação | Fechar incorpora o `-wal` | 1.4, imagem copiada com conexão aberta |
| F10 | Mudança acidental na nuvem | O arquivo do #320 traz o endurecimento junto | Restrição global |
