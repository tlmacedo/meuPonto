# Restauração de backup local segura — C-122 (plano de implementação)

**Objetivo:** restaurar um backup local termina sempre em um de dois estados inteiros, o do backup ou o de antes,
mesmo com erro, disco cheio, tela fechada ou app encerrado no meio.

**Arquitetura:** o repositório prepara e valida o pacote fora dos caminhos oficiais, fecha o banco com o protocolo
que a nuvem já usa (checkpoint TRUNCATE conferido, `-wal` vazio depois de fechar), troca o `.db` por renomeação e
as quatro pastas por renomeação para uma pasta de guarda, tudo sob um diário gravado em disco. Um único "desfazer"
serve ao erro e à partida do app. Na tela, os três chamadores tratam o resultado em `NonCancellable` e bloqueiam o
voltar.

**Tecnologias:** Kotlin, Room (esquema 80; runtime 2.7.0 no APK), Hilt, Coroutines, JUnit 4 + Robolectric (SDK 35)
+ MockK + Truth.

**Spec:** `docs/superpowers/specs/2026-12-29-c122-restauracao-local-segura-design.md`. Citada como "spec §n";
defeitos como D1 a D9, hipóteses como H1 a H3, perguntas ao dono como P1 a P5.

**Nenhum PR de código começa antes de o dono responder P1 a P4.** Este plano supõe a opção recomendada de cada
uma; a resposta diferente muda as tarefas marcadas com a pergunta.

Caminhos de produção são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`; os de teste, a
`app/src/test/java/br/com/tlmacedo/meuponto/`. As linhas citadas valem para a `master` em `4bffb6ba`; cada tarefa
confere o trecho antes de editar e, se divergir, para e relata.

## Restrições globais

- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`.
- Suíte completa em todo PR: `./gradlew :app:testDebugUnitTest`, 0 falhas (`ValidarIntegridadeDiaUseCaseTest` falha
  perto da meia-noite; conhecido). Os testes de backup da C-116 são instáveis sob carga: se um deles falhar, repetir
  isolado e registrar no PR; não mascarar.
- **Sem mudança de esquema.** Nenhuma entidade, DAO ou migração é tocada; o banco continua na versão 80. Teste de
  migração não se aplica. Se alguma tarefa pedir mudança em `data/local/database/`, pare e relate.
- **Formato do backup intocado:** manifesto, nomes das entradas, constantes `ENTRY_*` de `BackupRepositoryImpl`.
- **Nuvem intocada no comportamento:** `SubstituicaoSeguraBancoTest` passa **sem edição** em todo PR.
- **Revisão:** `/codex:review` em todo PR; `/codex:adversarial-review` **obrigatória** nos PRs 2, 3 e 4 (backup). Com
  o Codex no limite, revisor Sonnet, registrado no PR.
- Testes novos: arquivos reais em `TemporaryFolder` ou no contexto do Robolectric; **sem threads soltas** (toda
  thread de teste tem `join` com tempo limite); nenhum dado real, nome de empresa ou de pessoa.
- Textos visíveis só em recursos; texto do domínio usa `TextoBackupLocal`. KDoc e comentários em pt-BR.
- Catracas em PR que toca `presentation/` ou cria texto: `tools/check_tamanho_arquivos.sh`, `tools/check_textos.sh`,
  `tools/check_tokens.sh`, `tools/check_icones.sh`. `BackupViewModel.kt` tem 1.278 linhas e **não pode crescer**.
- Aparelho: backup antes, instalar por cima, restaurar depois e conferir hashes (roteiro na Tarefa 4.4).

## Foco de revisão

| # | Caso | Por que escapa | Tarefa e teste |
| --- | --- | --- | --- |
| F1 | Banco encoberto passa no `integrity_check` | A validação depois da troca parece suficiente | 1.1; 2.3: `auxiliar com dados ao lado do banco novo desfaz a troca` |
| F2 | Teste de "processo morto" que fecha a conexão com educação | Fechar incorpora e remove o `-wal`, e o teste passa em falso | 1.1 e 1.3: a imagem é copiada com a conexão aberta e sem `-shm` |
| F3 | Desfazer chamado duas vezes (queda durante o desfazer) | Só se testa a primeira | 2.3: `desfazer e idempotente` |
| F4 | Pasta que não existia antes da restauração | Desfazer deixaria a pasta do pacote no lugar | 2.3: `pasta que nao existia volta a nao ter arquivos` |
| F5 | Sem banco no destino (aparelho novo, primeiro uso) | A guarda fica vazia | 2.3 e 3.2: `restaura sem banco atual no destino` |
| F6 | `prepareForBackup()` devolve `true` com o checkpoint bloqueado | O Boolean parece dizer "deu certo" | 2.1: usa `checkpointWithStats`; 3.2: `checkpoint ocupado nao fecha o banco` |
| F7 | Recuperação rodando depois de o Hilt já ter lido preferências | `super.onCreate()` injeta antes | 3.3: chamada antes de `super.onCreate()` |
| F8 | Reinício perdido com o escopo cancelado | O disco fica certo e o teste de repositório passa | 4.1: `escopo cancelado no meio ainda conclui` |
| F9 | Terceiro chamador (primeiro uso) | O diagnóstico só citava dois | 4.3 |
| F10 | `.db` solto apagando as quatro pastas (P4) | Comportamento antigo, sem teste | 3.2: `pacote so com o banco preserva as pastas` |

## Mapa dos PRs

| PR | Conteúdo | Muda comportamento | Adversarial | Mockup | Aparelho | Depende de |
| --- | --- | --- | --- | --- | --- | --- |
| 0 | Spec e este plano | Não | Não | Não | Não | — |
| 1 | Caracterização: `-wal` órfão, Room depois de fechar, fluxo de hoje | Não (só testes) | Não | Não | Não | — |
| 2 | Fechamento extraído; diário, troca, desfazer, recuperação (não ligados) | Não | **Sim** | Não | Não | 1 |
| 3 | Repositório usa a troca nova; recuperação na partida; textos | Sim | **Sim** | Não | Sim | 2 |
| 4 | Três chamadores protegidos; voltar bloqueado | Sim | **Sim** | Não (P3 recomendada) | Sim (roteiro completo) | 3 |

O PR 1 é verde: afirma o comportamento de hoje. O PR 3 inverte as asserções da Tarefa 1.3. Os PRs 3 e 4 podem ir
ao aparelho juntos, mas são mesclados em ordem.

---

## PR 1 — Caracterização (só testes)

Branch `test/c122-caracterizacao`. Nenhum arquivo de produção.

### Tarefa 1.1: o `-wal` órfão encobre o banco restaurado (H2)

**Arquivos:**
- Criar (teste): `data/repository/WalOrfaoSobreBancoRestauradoTest.kt`

Porta para a JVM o experimento da spec §2.3. Usa `android.database.sqlite.SQLiteDatabase`, como
`SubstituicaoSeguraBancoTest.bancoReal` (linhas 53–64).

```kotlin
@RunWith(RobolectricTestRunner::class) @Config(sdk = [35])
class WalOrfaoSobreBancoRestauradoTest {
    @get:Rule val pasta = TemporaryFolder()

    /** Banco "restaurado": tabela empregos com [linhas] linhas, user_version 80, checkpoint TRUNCATE, fechado. */
    private fun bancoRestaurado(linhas: Int = 50): File
    /** Banco "vazio" em WAL com a mesma tabela sem linhas e user_version 80; devolve a conexão ABERTA. */
    private fun bancoVazioAberto(arquivo: File, incorporar: Boolean): SQLiteDatabase
    /** Pasta nova com o restaurado como meuponto.db e o -wal do vazio ao lado, sem -shm. */
    private fun imagemDeProcessoMorto(restaurado: File, walOrfao: File): File
    private fun linhas(db: File): Int        // abre, SELECT COUNT(*) FROM empregos, fecha
}
```

Testes e asserções:

- `wal orfao sem checkpoint encobre o banco restaurado` — pré-condições: `PRAGMA journal_mode` do vazio é `wal`; o
  `-wal` do vazio tem `length() > 0`; `linhas(restaurado) == 50`. Depois: `linhas(imagem) == 0`;
  `PRAGMA integrity_check(1)` da imagem é `ok`; `version == 80`.
- `depois de fechar o wal orfao ja destruiu os dados do arquivo` — após a primeira abertura e fechamento:
  o `-wal` não existe mais e `linhas(imagem) == 0` de novo.
- `wal ja incorporado mas nao truncado tambem encobre` — `incorporar = true` (roda `PRAGMA wal_checkpoint(PASSIVE)`
  no vazio antes de copiar o `-wal`); mesmas asserções do primeiro.
- `wal vazio ao lado nao encobre` — `-wal` de 0 byte: `linhas(imagem) == 50`.

- [ ] **Passo 1:** escrever o teste.
- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.WalOrfaoSobreBancoRestauradoTest"`. Esperado: 4
  passam. **Se algum dos três primeiros falhar** (o SQLite do Robolectric não aplica o `-wal`), ou se a pré-condição
  do `journal_mode` falhar, **pare e relate**: a spec §2.3 e §3 mudam de gravidade antes de seguir. Não ajuste a
  asserção para passar.
- [ ] **Passo 3:** commit `test(backup): caracteriza o -wal órfão sobre o banco restaurado (C-122)`.

### Tarefa 1.2: o que o Room faz com uma consulta depois de `close()` (H1)

**Arquivos:**
- Criar (teste): `data/repository/RoomDepoisDeFecharTest.kt`

O banco é montado como em `di/DatabaseModule.kt:51–58` (`addMigrations(*MeuPontoDatabase.MIGRATIONS)`,
`fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)`), sem `allowMainThreadQueries`.

```kotlin
enum class Desfecho { REABRIU, LANCOU, TRAVOU }
/** Roda [consulta] em outra thread, com join de 5 s. */
private fun medir(consulta: () -> Unit): Desfecho
```

Testes:

- `consulta suspensa do DAO depois de fechar` — uma consulta de leitura qualquer do `EmpregoDao`, via `runBlocking`
  dentro de `medir`.
- `consulta direta pelo openHelper depois de fechar` — `database.openHelper.writableDatabase.query("SELECT 1")`.
- `sem arquivo no caminho oficial a consulta cria banco vazio com wal` — fecha, apaga `.db`, `-wal` e `-shm`,
  consulta; afirma se o `.db` existe de novo e se o `-wal` existe.

- [ ] **Passo 1:** escrever os três testes afirmando `REABRIU` (e, no terceiro, que `.db` e `-wal` existem).
- [ ] **Passo 2:** rodar `--tests "*.RoomDepoisDeFecharTest"`. Se o desfecho real for outro, **pare e relate** o
  desfecho de cada teste; depois fixe a asserção no que foi observado, com comentário dizendo o que isso muda na
  spec §2.4 (H1) e que a Tarefa 1.3 perde o teste da consulta na janela.
- [ ] **Passo 3:** commit `test(backup): mede o Room depois de close() (C-122)`.

> **Resultado (29/12/2026):** DAO depois de `close()` = `NAO_TERMINOU` em 5 s (com e sem arquivo; não recria o banco);
> `openHelper.writableDatabase` = `REABRIU` (e cria banco novo se não houver arquivo). Os testes afirmam o medido e
> ganharam um quarto caso (openHelper sem arquivo). Na Tarefa 1.3 o teste da consulta na janela virou "consulta do
> DAO na janela trava e não recria o banco" e entrou "outra instância do Room na janela encobre o banco restaurado".
> Ver spec §2.4.1. No PR 3, a inversão das asserções vale para: caminho oficial sem banco, queda na janela e outra
> instância do Room (que passa a ser detectada pela pós-condição).
> **Tarefa nova nos PRs 2 e 3 (revisão do Codex):** `DatabaseCheckpointManager` e `ImpressaoDigitalDadosBackup`
> acessam `openHelper` direto e podem reabrir o banco na janela; auditar os usos, bloquear durante a troca e cobrir
> com teste concorrente usando os componentes reais (spec §2.4.1, "Exigência nova").

### Tarefa 1.3: o fluxo de hoje, na janela

**Arquivos:**
- Criar (teste): `data/repository/RestauracaoLocalJanelaTest.kt`

Costura sem tocar em produção: `aplicarStaging` chama `context.getDatabasePath` (linha 839) logo depois de
`limparDestinosAtuais()` (836). Um `ContextWrapper` dispara o gancho quando o caminho oficial não tem arquivo.

```kotlin
/** Dispara [naJanela] uma vez, na primeira consulta ao caminho do banco em que o arquivo não existe. */
class ContextoComGanchoNaJanela(base: Context, private val naJanela: () -> Unit) : ContextWrapper(base) {
    var janelaAberta = false; private set
    override fun getDatabasePath(name: String): File
}
class QuedaSimulada : Error()
```

`BackupRepositoryImpl` recebe o `ContextoComGanchoNaJanela`, um `MeuPontoDatabase` real (montado como na 1.2, com um
emprego "Atual"), `DatabaseCheckpointManager(database)` real e os dois de preferências em `mockk(relaxed = true)`.
O pacote é um zip no formato do backup (como `BackupJustificativasDiaTest.zipDeBackup`) com um banco v80 de um
emprego "Do backup" e uma entrada `files/comprovantes/a.jpg`. Antes: `files/comprovantes/atual.jpg` no aparelho.

Testes (nomes com o prefixo `hoje`, porque afirmam o defeito):

- `hoje a restauracao deixa o caminho oficial sem banco` — gancho vazio; afirma `janelaAberta == true` e o
  resultado `isSuccess`.
- `hoje consulta na janela encobre o banco restaurado depois de reiniciar` — gancho roda uma consulta do
  `EmpregoDao` em outra thread com `join(5_000)`. Depois de `importarBanco` devolver sucesso, monta a imagem de
  processo morto (cópia de `meuponto.db` e de `meuponto.db-wal` para pasta nova, **com o Room ainda aberto** e sem
  `-shm`) e afirma: `SELECT COUNT(*) FROM empregos` na imagem é 0. Só existe se a 1.2 deu `REABRIU`.
- `hoje queda na janela deixa o aparelho sem banco e sem fotos` — gancho lança `QuedaSimulada`; afirma que
  `importarBanco` propaga `QuedaSimulada`, que `databases/meuponto.db` não existe e que `files/comprovantes` não
  existe.

- [ ] **Passo 1:** escrever os testes.
- [ ] **Passo 2:** rodar `--tests "*.RestauracaoLocalJanelaTest"`. Esperado: passam (afirmam o defeito). Se o
  segundo não reproduzir em 20 execuções seguidas, **pare e relate**; não acrescente espera nem repetição.
- [ ] **Passo 3:** suíte completa.
- [ ] **Passo 4:** commit `test(backup): caracteriza a janela da restauração local (C-122)`.

---

## PR 2 — Peças da troca segura (não ligadas)

Branch `feat/c122-troca-segura`. Nada aqui é chamado pelo app ainda.

### Tarefa 2.1: fechamento do banco compartilhado com a nuvem

**Arquivos:**
- Modificar: `data/repository/SubstituicaoSeguraBanco.kt` (linhas 16 e 46–59)
- Criar (teste): `data/repository/FechamentoBancoParaTrocaTest.kt`
- **Não modificar:** `data/repository/SubstituicaoSeguraBancoTest.kt`

```kotlin
/** Arquivos que o SQLite mantém ao lado do banco. Passa de private a internal. */
internal val SUFIXOS_AUXILIARES: List<String>

internal enum class FechamentoBanco {
    /** Banco fechado e sem dado pendente em -wal nem -journal. */
    FECHADO_E_LIMPO,
    /** Checkpoint bloqueado por leitor ou escritor: o banco NÃO foi fechado. */
    OCUPADO,
    /** Banco fechado, mas sobrou dado em -wal ou -journal: nada pode ser apagado. */
    SOBROU_WAL
}

/**
 * Incorpora o WAL, fecha o banco e confere que não sobrou dado. Erro do checkpoint que não seja "ocupado" segue
 * adiante, e a conferência do WAL decide (regra que a nuvem já usava).
 */
internal suspend fun fecharBancoParaTroca(
    dbFile: File,
    checkpoint: suspend () -> CheckpointResult,
    fecharBanco: () -> Unit
): FechamentoBanco
```

`restaurarBancoDoZip` passa a chamar `fecharBancoParaTroca` no lugar das linhas 46–59, mantendo: a mesma mensagem
(`backup_restauracao_banco_ocupado`) nos dois desfechos de falha, e `bancoFechado = true` só quando o resultado não
é `OCUPADO`.

Testes (`FechamentoBancoParaTrocaTest`, arquivos em `TemporaryFolder`):

- `checkpoint bloqueado devolve OCUPADO e nao fecha` — `CheckpointResult(success = false)`; `fecharBanco` não
  chamado.
- `checkpoint com erro segue e fecha` — `CheckpointResult(success = false, error = "x")`, `-wal` vazio →
  `FECHADO_E_LIMPO`, `fecharBanco` chamado uma vez.
- `wal com dados depois de fechar devolve SOBROU_WAL` — `fecharBanco` grava bytes no `-wal`.
- `journal com dados depois de fechar devolve SOBROU_WAL`.
- `sem auxiliares devolve FECHADO_E_LIMPO`.

- [ ] **Passo 1:** escrever os testes; rodar; falham por função ausente.
- [ ] **Passo 2:** extrair a função e trocar o trecho da nuvem.
- [ ] **Passo 3:** `--tests "*.FechamentoBancoParaTrocaTest" --tests "*.SubstituicaoSeguraBancoTest"`. Esperado: 0
  falhas, e `git diff --stat` não lista `SubstituicaoSeguraBancoTest.kt`.
- [ ] **Passo 4:** commit `refactor(backup): fechamento do banco para troca vira função compartilhada (C-122)`.

### Tarefa 2.2: locais, operações de arquivo e diário

**Arquivos:**
- Criar: `data/repository/RestauracaoLocalSegura.kt`
- Criar (teste): `data/repository/DiarioRestauracaoTest.kt`

```kotlin
/** Pastas que a restauração local troca, relativas a filesDir. */
internal val PASTAS_RESTAURADAS: List<String>   // comprovantes, logos, chamados, datastore

/** Caminhos oficiais e a pasta de trabalho. */
internal data class LocaisRestauracao(val banco: File, val arquivos: File, val trabalho: File) {
    fun pastaDaMarca(marca: Long): File          // trabalho/<marca>
    fun guarda(marca: Long): File                // trabalho/<marca>/guarda
    fun descarte(marca: Long, pasta: String): File          // trabalho/<marca>/descarte/<pasta>
    fun marcadorGuardada(marca: Long, pasta: String): File  // trabalho/<marca>/<pasta>.guardada
    fun marcadorDevolvida(marca: Long, pasta: String): File // trabalho/<marca>/<pasta>.devolvida (só depois da volta)
    val diario: File                             // trabalho/diario
    companion object {
        /** banco = getDatabasePath(DATABASE_NAME); arquivos = filesDir; trabalho = noBackupFilesDir/restauracao_local. */
        fun de(context: Context): LocaisRestauracao
    }
}

/** Operações de arquivo, trocáveis nos testes para simular falha em cada ponto. */
internal class OperacoesArquivo(
    val copiar: (File, File) -> Unit = ::copiarParaODisco,          // copia e faz fsync do arquivo
    val apagar: (File) -> Boolean = File::delete,
    val apagarPasta: (File) -> Boolean = File::deleteRecursively,
    val renomear: (File, File) -> Boolean = File::renameTo,          // renomeação crua
    val sincronizarPasta: (File) -> Unit = ::sincronizarPastaNoDisco // fsync da pasta
) {
    /** Renomeia e sincroniza a pasta de destino e a de origem. É a que a troca usa. */
    fun renomearDuravel(origem: File, destino: File): Boolean
    /** Sincroniza em melhor esforço: `Exception` é registrada e a troca segue. */
    fun sincronizar(pasta: File)
}

/** PREPARANDO: antes da guarda, nada oficial tocado. DESFEITA: o desfazer devolveu tudo, falta a limpeza. */
internal enum class FaseRestauracao { PREPARANDO, TROCANDO, CONCLUIDA, DESFEITA }
/**
 * [haviaBanco]: existia banco no caminho oficial antes da troca. Sem isso, desfazer não apaga o banco oficial.
 * [arquivosDoBanco]: sufixo (`""`, `-wal`, `-shm`, `-journal`) → tamanho, só dos que existiam.
 * [trocaPastas]: a troca mexe nas pastas (`false` no pacote só com o banco, P4).
 * [pastasQueExistiam]: manifesto de presença, quais das PASTAS_RESTAURADAS existiam antes. Sem valor padrão.
 * [pastasGuardadas]: quais delas já foram para a guarda; gravado depois da ida e antes de a do pacote entrar.
 */
internal data class DiarioRestauracao(
    val marca: Long, val fase: FaseRestauracao, val haviaBanco: Boolean,
    val arquivosDoBanco: Map<String, Long>, val trocaPastas: Boolean, val pastasQueExistiam: Set<String>, val pastasGuardadas: Set<String>
)

/** Grava em arquivo temporário, força a ida ao disco, renomeia e sincroniza a pasta: nunca fica pela metade. */
internal fun gravarDiario(locais: LocaisRestauracao, diario: DiarioRestauracao, ops: OperacoesArquivo = OperacoesArquivo())
/** `null` se não existe ou não dá para ler. Para decidir o que apagar, `examinarDiario` (ausente ≠ ilegível). */
internal fun lerDiario(locais: LocaisRestauracao): DiarioRestauracao?
/** `true` só com prova de que o temporário e o diário saíram. */
internal fun apagarDiario(locais: LocaisRestauracao, ops: OperacoesArquivo = OperacoesArquivo()): Boolean
```

Formato do diário (revisão do Codex e conferência, 30/12/2026): dezesseis linhas, todas terminadas em `\n`: `marca=<número>`,
`fase=<nome>`, `haviaBanco=<true|false>`, `trocaPastas=<true|false>`, uma `banco.<arquivo>=<bytes|ausente>` para o banco e cada auxiliar e, para cada uma
das quatro pastas, uma `havia.<pasta>=<true|false>` e uma `guardada.<pasta>=<true|false>`. Faltou qualquer uma, sobrou
linha ou o valor não é exato: ilegível. Os formatos antigos, de três, de oito e de doze linhas, também são ilegíveis (nada foi
para produção com eles): diário incompleto nunca vira "nenhuma pasta existia" nem "nenhuma foi guardada".

Durabilidade (revisão do Codex, 30/12/2026): `fsync` só do arquivo não torna a renomeação durável. Toda
renomeação da troca e do desfazer passa por `renomearDuravel`; o diário `PREPARANDO` é sincronizado antes de a
guarda ser criada; a guarda do banco, antes do diário `TROCANDO`; as remoções do desfazer, antes do diário
`DESFEITA`; a saída de `<marca>/`, antes de o diário sair. É melhor esforço (há plataforma que não deixa abrir
pasta para isso): a recuperação continua tendo de tolerar qualquer estado intermediário.

Diário primeiro e por último (revisão do Codex, rodada 2, 30/12/2026): o diário é gravado antes de existir guarda
e só sai depois de `<marca>/` ter sido apagada inteira, em todos os caminhos. Guarda, marcador ou descarte sem
diário legível passa a ser diário perdido (falha que preserva tudo), nunca sobra. Os dois resíduos da rodada
anterior (guarda apagada sem diário; `.devolvida` gravado antes de a pasta voltar) deixaram de existir. Os que
sobraram, com a condição exata de cada um, estão na spec §6 ("Resíduos reais"): diário que volta no tempo antes
de alguma pasta que existia ter ido para a guarda; prova por descarte com guarda perdida e pasta recriada por
outro código; estados sem saída automática; e, desde a rodada 3, diário `TROCANDO` sem a pasta da guarda (o desfazer
exige `guarda/` como pasta mesmo sem banco nem pastas de antes; ausente ou arquivo é falha que preserva tudo). Continua valendo: pasta que aparece depois do retrato do diário é removida pelo desfazer.

Rodada 4 (revisão adversária, 30/12/2026): sem `<marca>/` o desfazer devolve falha grave haja ou não diário em disco (ausência não prova desfazer concluído; a única prova é o diário `DESFEITA`), e o que existe e não é pasta na guarda, no lugar oficial ou no descarte é "não fecha". Resíduo novo na spec §6: pasta de trabalho perdida inteira é falha grave na hora e `NADA` na abertura seguinte.

Conferência depois da rodada 4 (30/12/2026, os dois casos com decisão do dono): (1) `guarda/<pasta>` e o marcador
`.guardada` perdidos juntos eram lidos como "nunca saiu" e viravam sucesso com a pasta do pacote no lugar; agora quem
prova que a pasta não saiu é o diário (`guardada.<pasta>`). (2) Diário ilegível nunca é apagado, nem sozinho: a partida
devolve `FALHOU`. Junto: marcador que não é arquivo regular é "não fecha", e arquivo no lugar de uma pasta oficial
recusa a troca com nada mudado. Desenho e resíduos na spec §6.

Rodada 5 (revisão do Codex, 30/12/2026, decisão do dono: corrigir e varrer): (1) limpeza que não termina deixou de ser
sucesso no desfazer, na conclusão e na partida; (2) o diário leva o manifesto do banco e dos auxiliares, e a guarda tem
de bater com ele. A varredura de todos os sucessos, com a prova de cada um, está na spec §6.1; os testes dela são
`ProvaPositivaRestauracaoTest`.

Testes: `grava e le de volta`; `regravar troca a fase`; `arquivo ausente devolve null`;
`arquivo truncado ou com lixo devolve null`; `apagar remove o diario e o temporario`.

- [ ] Escrever testes → falham → implementar → `--tests "*.DiarioRestauracaoTest"` → commit
  `feat(backup): locais e diário da restauração local (C-122)`.

### Tarefa 2.3: troca e desfazer

**Arquivos:**
- Modificar: `data/repository/RestauracaoLocalSegura.kt`
- Criar (teste): `data/repository/TrocaEstadoLocalTest.kt`

```kotlin
/** Pacote já extraído e validado em trabalho/<marca>/novo. */
internal class PacotePreparado(
    val marca: Long,
    val banco: File,
    /** Nome da pasta (de PASTAS_RESTAURADAS) → pasta extraída. Só as que vieram no pacote. */
    val pastas: Map<String, File>,
    /** Pacote sem as pastas (arquivo .db solto): as pastas oficiais não são tocadas (P4). */
    val soBanco: Boolean
)

/** DIARIO_DE_PREPARO grava o diário PREPARANDO (antes da guarda); DIARIO grava o TROCANDO. */
internal enum class EtapaTroca {
    DIARIO_DE_PREPARO, GUARDA_DO_BANCO, DIARIO, TROCA_DO_BANCO, TROCA_DAS_PASTAS, CONFERENCIA, CONCLUSAO
}
internal enum class DesfechoFalha { NADA_MUDOU, DESFEITA, GRAVE }

/** A mensagem é só para log; quem chama escolhe a frase pelo [desfecho] e pela [etapa]. */
internal class FalhaTrocaLocal(val etapa: EtapaTroca, val desfecho: DesfechoFalha, cause: Throwable?) : Exception

/**
 * Etapas 3 a 8 da spec §6, com o banco já fechado e limpo. Em falha, desfaz o que fez e lança [FalhaTrocaLocal].
 * [antesDaEtapa] é chamado antes de cada etapa (e antes de cada pasta, em TROCA_DAS_PASTAS).
 */
internal fun trocarEstadoLocal(
    locais: LocaisRestauracao,
    pacote: PacotePreparado,
    ops: OperacoesArquivo = OperacoesArquivo(),
    validarBanco: (File) -> Unit = ::validarBancoSQLite,
    antesDaEtapa: (EtapaTroca) -> Unit = {}
)

/**
 * Devolve o estado guardado em trabalho/<marca>/guarda. Idempotente. `false` se algo não pôde ser devolvido.
 * Ordem do fim: devolve tudo, grava o diário DESFEITA, limpa trabalho/<marca> e só então apaga o diário.
 * Só apaga o banco oficial se `diario.haviaBanco == false`; guarda sem banco com `haviaBanco == true` é falha,
 * não "não havia banco".
 * Pastas: quem diz o que existia é o diário. Antes de tocar em qualquer coisa a guarda é conferida, só com
 * leitura; se não fecha com o diário, devolve `false` e nada é apagado.
 */
internal fun desfazerTroca(locais: LocaisRestauracao, diario: DiarioRestauracao, ops: OperacoesArquivo = OperacoesArquivo()): Boolean

/** Como está em disco uma pasta que o diário diz que existia; regra única da conferência e da devolução. */
internal enum class EstadoPastaNoDesfazer { NAO_MEXIDA, A_DEVOLVER, DEVOLVIDA_SEM_MARCADOR, DEVOLVIDA, NAO_FECHA }
internal fun estadoDaPastaNoDesfazer(locais: LocaisRestauracao, diario: DiarioRestauracao, nome: String): EstadoPastaNoDesfazer
```

Cenário comum dos testes: `TemporaryFolder` com `databases/meuponto.db` (banco real, emprego "Atual", fechado com
TRUNCATE), `-wal` de 0 byte, `-shm`, `files/comprovantes/atual.jpg`, `files/datastore/p.preferences_pb`, sem
`files/logos`; pacote com banco real "Do backup", `comprovantes/novo.jpg` e `logos/l.png`. Um auxiliar
`retrato(locais): Map<String, String>` devolve caminho relativo → SHA-256 de todo arquivo oficial.

Testes e asserções:

- `sucesso troca banco e pastas e nao deixa sobra` — banco tem "Do backup"; `comprovantes` só tem `novo.jpg`;
  `logos/l.png` existe; `datastore` não existe (o pacote não trouxe); em `databases/` nenhum `-wal` nem `-journal`
  com tamanho maior que zero, nenhum temporário e nenhuma cópia; `trabalho/` sem `<marca>` e sem diário.
- `pacote so com o banco preserva as pastas` — `soBanco = true`; retrato das pastas igual ao de antes.
- `restaura sem banco atual no destino` — sem `.db` antes; sucesso.
- `falha ao copiar o banco para a guarda nao muda nada` — `copiar` lança; `FalhaTrocaLocal(GUARDA_DO_BANCO,
  NADA_MUDOU)`; retrato igual; sem diário.
- `falha ao renomear o banco novo desfaz` — `renomear` devolve `false` na troca do banco; `(TROCA_DO_BANCO,
  DESFEITA)`; retrato igual.
- `falha na segunda pasta desfaz tudo` — `(TROCA_DAS_PASTAS, DESFEITA)`; retrato igual, inclusive o banco.
- `pasta que nao existia volta a nao ter arquivos` — falha depois de `logos` ter entrado; `files/logos` vazia ou
  ausente.
- `banco invalido na conferencia desfaz` — `validarBanco` lança; `(CONFERENCIA, DESFEITA)`.
- `auxiliar com dados ao lado do banco novo desfaz a troca` — `antesDaEtapa(CONFERENCIA)` grava bytes em
  `meuponto.db-wal`; `(CONFERENCIA, DESFEITA)`; retrato igual.
- `falha ao gravar o diario nao muda nada` — o diário `PREPARANDO` não entra: `(DIARIO_DE_PREPARO, NADA_MUDOU)`;
  `falha ao gravar o diario TROCANDO nao muda nada e nao deixa guarda sem diario` — `(DIARIO, NADA_MUDOU)`, e a
  guarda sai antes do diário.
- `falha ao gravar CONCLUIDA desfaz na hora e nao deixa diario nem guarda` — `(CONCLUSAO, DESFEITA)`; retrato igual
  ao de antes. (Antes da rodada 2 o diário era apagado e a restauração valia; isso deixava guarda sem diário.)
- `desfazer que falha preserva guarda e diario` — `renomear` falha também na volta; `desfecho == GRAVE`; a guarda
  e o diário `TROCANDO` existem.
- `guarda sem banco com haviaBanco verdadeiro nao apaga o banco oficial` — apaga `guarda/meuponto.db` à mão e
  chama `desfazerTroca`: devolve `false` e `databases/meuponto.db` continua existindo.
- `desfazer e idempotente` — queda simulada em `TROCA_DAS_PASTAS` (lança `Error` em `antesDaEtapa`), depois
  `desfazerTroca` duas vezes: as duas devolvem `true` e o retrato é o de antes.
- `diario fica PREPARANDO ate a guarda, TROCANDO ate a conferencia e CONCLUIDA antes da limpeza` — lido dentro de
  `antesDaEtapa`.

- [ ] Escrever testes → falham → implementar → `--tests "*.TrocaEstadoLocalTest"` → commit
  `feat(backup): troca do estado local com guarda e desfazer (C-122)`.

**Guarda de pasta perdida (revisão do Codex, 30/12/2026).** O desfazer não deduz mais "a pasta não existia" pela
falta dela na guarda. Regras, por pasta, quando `trocaPastas == true`:

"Saiu" = o diário diz `guardada.<pasta>=true` ou o marcador `.guardada` está em disco; "não" exige o `false` do diário.

| O diário diz | Guarda | Oficial | Descarte | Saiu | `.devolvida` | O desfazer |
| --- | --- | --- | --- | --- | --- | --- |
| existia | está | qualquer | não está | qualquer | não | devolve: renomeia a oficial (a do pacote) para `descarte/<pasta>` ou, se não há oficial, cria o descarte vazio; renomeia a guardada de volta; **só então** grava `.devolvida` |
| existia | está | não está | está | qualquer | não | continua a devolução (queda entre o descarte e a volta) |
| existia | não está | está | está | qualquer | não | já voltou (queda antes do marcador): grava `.devolvida` |
| existia | não está | está | qualquer | qualquer | sim | nada a fazer: já foi devolvida |
| existia | não está | está | não está | não | não | nada a fazer: a pasta ainda não tinha ido para a guarda |
| existia | não está | está | não está | sim | não | **falha grave**: a guarda se perdeu; nada é apagado |
| existia | não está | não está | qualquer | qualquer | qualquer | **falha grave**: a pasta não está em lugar nenhum |
| existia | está | qualquer | qualquer | qualquer | sim | **falha grave**: o marcador só é gravado depois da volta |
| existia | está | está | está | qualquer | qualquer | **falha grave**: outra pasta apareceu no lugar oficial no meio da devolução; as três ficam |
| não existia | não está | qualquer | — | — | — | remove a pasta que estiver no lugar oficial (a do pacote) |
| não existia | está | qualquer | — | — | — | **falha grave**: guarda e diário se contradizem |

Protocolo da rodada 2 do Codex (30/12/2026): a pasta do pacote não é mais apagada no desfazer, é renomeada para
`trabalho/<marca>/descarte/<pasta>`, e o descarte só sai na limpeza final, com o diário `DESFEITA` em disco.
"Guarda ausente" só é aceita com prova (descarte, `.devolvida` gravado depois da volta, ou o diário dizendo que a pasta não foi guardada).
O banco não tem janela equivalente: volta por cópia, a guarda dele fica inteira até a limpeza e é exigida em toda
tentativa.

Com `trocaPastas == false` nenhuma pasta é tocada; pasta na guarda é contradição e também falha. O marcador
`<pasta>.guardada` é criado logo depois de a oficial ir para a guarda e **antes** de a pasta do pacote entrar; fica
fora de `guarda/` para sobreviver à perda dela, e a falta dele não prova nada (quem prova é o diário). Desvio da regra pedida na revisão ("existia e a guarda está ausente
= falha"): ao pé da letra ela acusaria falha em dois estados sãos (pasta ainda não movida e pasta já devolvida), e
os marcadores existem para separar os três. Testes novos: `guarda de pasta sumida nao declara sucesso e nada e
apagado`, `guarda de pasta sumida durante a troca vira falha grave`, `pasta que existia e sumiu do lugar oficial e
da guarda e falha grave`, `pasta que nao existia antes some no desfazer`, `guarda com pasta que o diario diz que
nao existia e falha e nada e apagado`, `desfazer repetido depois de devolver uma pasta nao confunde devolvida com
perdida`, e os de sincronização (`cada renomeacao da troca e seguida da sincronizacao...`, `falha da sincronizacao
nao quebra a troca`).

Testes da rodada 2 (`DevolucaoPastaNoDesfazerTest`): `tabela de estados de uma pasta que existia`; `devolucao
renomeia a pasta do pacote para o descarte e so marca depois da volta`; `pasta que o pacote nao trouxe volta com
descarte vazio como prova`; `desfazer completo repetido e idempotente`; `marcador devolvida com a guarda perdida
nao encobre a perda`; `guarda, oficial e descarte juntos e falha e nada e apagado`; `banco da guarda apagado em
qualquer tentativa e falha, sem marcador que encubra`; `queda em qualquer operacao do desfazer termina no estado de
antes` (queda antes e depois de cada operação de arquivo do desfazer, seguida de recuperação e de nova repetição);
`guarda apagada em qualquer ponto do desfazer nunca vira sucesso com a pasta do pacote` (a mesma varredura, com a
guarda de `comprovantes` ou de `datastore` apagada depois da queda: ou falha preservando tudo, ou o estado de antes
íntegro).

### Tarefa 2.4: recuperação na partida

**Arquivos:**
- Modificar: `data/repository/RestauracaoLocalSegura.kt`
- Criar (teste): `data/repository/RecuperacaoRestauracaoTest.kt`

```kotlin
internal enum class Recuperacao { NADA, LIMPOU_SOBRAS, DESFEZ, CONCLUIU_LIMPEZA, FALHOU }

/** Chamada antes de qualquer abertura do banco. Nunca lança. */
internal fun recuperarRestauracaoInterrompida(
    locais: LocaisRestauracao,
    ops: OperacoesArquivo = OperacoesArquivo()
): Recuperacao
```

O que a partida faz com cada estado de `trabalho/` está na tabela da spec §6 ("Na partida"). Resumo: sem diário
só limpa quando não há guarda, marcador nem descarte; com eles, é diário perdido e devolve `FALHOU` sem apagar
nada; `PREPARANDO` limpa; `TROCANDO` desfaz; `DESFEITA` só limpa e devolve `DESFEZ`; `CONCLUIDA` só limpa; diário
ilegível, com ou sem pasta ao lado, devolve `FALHOU`.

Testes: `sem pasta de trabalho devolve NADA e nao cria nada`; `sobra sem diario e sem guarda e apagada`
(`LIMPOU_SOBRAS`); `guarda sem diario devolve FALHOU e nada e apagado`; `guarda, marcador ou descarte sozinhos sem
diario tambem devolvem FALHOU`; `diario PREPARANDO so limpa e o estado oficial fica intocado`; `diario PREPARANDO
com sinal de troca devolve FALHOU e preserva tudo`; `queda em cada etapa volta ao estado de antes` (parametrizado
por `EtapaTroca`: queda simulada em `antesDaEtapa`, depois recuperar; retrato igual ao de antes; resultado `DESFEZ`
de `TROCA_DO_BANCO` a `CONCLUSAO`, `LIMPOU_SOBRAS` antes disso); `queda em qualquer operacao da troca nunca deixa a
partida em FALHOU nem com estado misto` (queda antes e depois de cada operação de arquivo);
`diario CONCLUIDA so limpa e mantem o estado novo` (`CONCLUIU_LIMPEZA`); `diario DESFEITA so limpa e devolve
DESFEZ`; `diario ilegivel com guarda nao apaga nada e devolve FALHOU`; `falha ao desfazer devolve FALHOU e preserva
a guarda`; `queda depois de desfazer e antes de limpar a guarda nao apaga o banco` (queda simulada em
`ops.apagarPasta` na limpeza do desfazer; o diário fica `DESFEITA`; recuperar devolve `DESFEZ` e o banco "Atual"
está inteiro); `limpeza nao apaga a guarda de outra marca e ela vira guarda sem diario`;
`recuperar duas vezes devolve NADA na segunda`.

- [ ] Escrever testes → falham → implementar → `--tests "*.RecuperacaoRestauracaoTest"` → suíte completa → commit
  `feat(backup): recuperação de restauração local interrompida (C-122)`.

---

## PR 3 — Repositório e partida

Branch `fix/c122-restauracao-local`.

### Tarefa 3.1: falha com "banco fechado" e textos

**Arquivos:**
- Modificar: `domain/texto/FalhaDominio.kt:7` (a classe passa a `open`)
- Criar: `domain/usecase/backup/FalhaRestauracaoLocal.kt`
- Modificar: `domain/usecase/backup/TextoBackupLocal.kt`, `core/texto/tabelas/TabelaTextosBackupLocal.kt`,
  `app/src/main/res/values/strings_dom_backup_local.xml`, `app/src/main/res/values/strings_backup.xml`
- Modificar (teste): `core/texto/tabelas/TextosBackupLocalFidelidadeTest.kt`

```kotlin
/** Falha da restauração local. [bancoFechado]: o app só volta a funcionar depois de reiniciar. */
class FalhaRestauracaoLocal(texto: TextoDominio, val bancoFechado: Boolean, cause: Throwable? = null) :
    FalhaDominio(texto, cause)
```

Chaves novas em `TextoBackupLocal` e a frase de cada uma:

| Chave | Recurso |
| --- | --- |
| `RESTAURACAO_BANCO_OCUPADO` | `R.string.backup_restauracao_banco_ocupado` (existe) |
| `RESTAURACAO_COPIA_DE_SEGURANCA_FALHOU` | `R.string.backup_restauracao_copia_seguranca_falhou` (existe) |
| `RESTAURACAO_NAO_CONCLUIDA` | `R.string.backup_restauracao_troca_falhou` (existe) |
| `RESTAURACAO_FALHA_GRAVE` | `R.string.backup_restauracao_falha_grave` (existe) |
| `RESTAURACAO_JA_EM_ANDAMENTO` | novo `dom_backup_local_restauracao_ja_em_andamento`: "Já existe uma restauração em andamento. Aguarde ela terminar." |

Recurso novo fora do domínio, em `strings_backup.xml`: `backup_restauracao_interrompida_desfeita` = "A restauração
foi interrompida. Seus dados estão como antes. Repita a restauração." (texto a confirmar com o dono, P2).

Teste: `TextosBackupLocalFidelidadeTest` ganha as cinco chaves, no padrão do arquivo.

- [ ] Testes → implementar → `--tests "*.TextosBackupLocalFidelidadeTest"` + `tools/check_textos.sh` → commit
  `feat(backup): falha da restauração local diz se o banco foi fechado (C-122)`.

### Tarefa 3.2: `importarBackupCompleto` usa a troca nova

**Arquivos:**
- Modificar: `data/repository/BackupRepositoryImpl.kt` — `importarBackupCompleto` (486–623) e
  `exportarBackupCompleto` (442); remover `criarSnapshotAtual` (798), `aplicarStaging` (835), `restaurarSnapshot`
  (867) e `limparDestinosAtuais` (904)
- Modificar (teste): `data/repository/RestauracaoLocalJanelaTest.kt` (inverte), `BackupJustificativasDiaTest.kt`,
  `BackupSimulacaoVersaoTest.kt`, `BackupDocumentosFeriasTest.kt` (o `repo()` de cada um passa a responder
  `checkpointWithStats` com `CheckpointResult(success = true)` em vez de depender do mock relaxado)
- Criar (teste): `data/repository/RestauracaoLocalSeguraRepositorioTest.kt`
- Conferir e alinhar: `docs/superpowers/plans/teste-aparelho-backup/BackupDocumentosFeriasAparelhoTest.kt`

Contrato público sem mudança: `importarBanco(InputStream): Result<Unit>` e
`restaurarBackupLocal(String): Result<Unit>`. O que muda por dentro:

```kotlin
/** Uma restauração ou geração de backup local por vez. */
private val travaDoBanco = Mutex()
/** Segunda restauração simultânea é recusada na hora. */
private val restauracaoEmCurso = AtomicBoolean(false)

/** Etapa 1 da spec §6: copia, extrai, valida e prepara em trabalho/<marca>/. Não toca em nada oficial. */
private fun prepararPacote(inputStream: InputStream, locais: LocaisRestauracao, marca: Long): PacotePreparado

/** Converte as falhas da troca na frase e no "banco fechado" certos. */
private fun FalhaTrocaLocal.comoFalhaDeRestauracao(): FalhaRestauracaoLocal
```

Regras:

- Staging em `LocaisRestauracao.de(context).pastaDaMarca(marca)` (sai de `cacheDir`). O descarte das impressões
  digitais do pacote (hoje nas linhas 558–571) passa para o preparo; ele só mexe no arquivo extraído.
- Duas travas: `restauracaoEmCurso` (`AtomicBoolean`; `compareAndSet` falhou →
  `FalhaRestauracaoLocal(RESTAURACAO_JA_EM_ANDAMENTO, bancoFechado = false)`) e `travaDoBanco` (`Mutex`), que a
  restauração e `exportarBackupCompleto` tomam com `withLock`: a restauração espera um backup em geração, e o
  backup espera a restauração.
- Fechamento: `fecharBancoParaTroca(dbFile, { checkpointManager.checkpointWithStats(CheckpointMode.TRUNCATE) },
  { database.close() })`. `OCUPADO` → `RESTAURACAO_BANCO_OCUPADO`, `bancoFechado = false`; `SOBROU_WAL` → mesma
  frase, `bancoFechado = true`.
- Do fechamento ao fim de `trocarEstadoLocal`: `withContext(NonCancellable)`.
- Mapa de `FalhaTrocaLocal` (sempre `bancoFechado = true`): `GUARDA_DO_BANCO` →
  `RESTAURACAO_COPIA_DE_SEGURANCA_FALHOU`; `NADA_MUDOU` em outra etapa (`DIARIO_DE_PREPARO`, `DIARIO`) e `DESFEITA`
  → `RESTAURACAO_NAO_CONCLUIDA`; `GRAVE` → `RESTAURACAO_FALHA_GRAVE`. Desde a rodada 2 do Codex, `CONCLUSAO` também
  pode chegar com `DESFEITA` ou `GRAVE` (não deu para gravar `CONCLUIDA` e a troca foi desfeita na hora): a
  restauração só vale com `CONCLUIDA` em disco. Desde a rodada 5, `(CONCLUSAO, GRAVE)` também é o caso em que a
  restauração **valeu** e só a limpeza não terminou (diário `CONCLUIDA` em disco): o PR 3 decide se a frase é outra.
- Falha no preparo: como hoje (a `FalhaDominio` do motivo), `<marca>/` apagada. Banco de versão mais nova: mesma
  mensagem de hoje (linhas 536–542).
- `limparReferenciasBackup()` do ramo sem DataStore no pacote (590–594) continua, depois da troca.
- Logs `backup_local_restore_*` mantidos; acrescentar `backup_local_restore_etapa etapa=%s` e, em falha,
  `esperado=%s recebido=%s`.

Testes novos (`RestauracaoLocalSeguraRepositorioTest`, Room real como na 1.3):

- `restauracao completa troca banco e pastas` — Room novo aberto no caminho oficial lê "Do backup";
  `comprovantes/a.jpg` existe e `atual.jpg` não; `no_backup/restauracao_local` vazia ou ausente.
- `checkpoint ocupado nao fecha o banco` — `checkpointManager` em mock devolvendo `CheckpointResult(success =
  false)`; falha é `FalhaRestauracaoLocal` com `bancoFechado == false`; `database.isOpen`; retrato igual.
- `wal pendente depois de fechar pede reinicio e nao muda nada` — `bancoFechado == true`.
- `pacote invalido nao fecha o banco` — zip sem manifesto; `database.isOpen`.
- `pacote so com o banco preserva as pastas` — `.db` solto.
- `restaura sem banco atual no destino`.
- `segunda restauracao simultanea e recusada` — a primeira fica presa num `InputStream` que bloqueia até um
  `CountDownLatch`; a segunda devolve `RESTAURACAO_JA_EM_ANDAMENTO`; solta a primeira e ela conclui.
- `backup v76 continua abrindo em 80` já está em `BackupJustificativasDiaTest`; tem de seguir passando.

`RestauracaoLocalJanelaTest` invertido (renomear os testes, tirando o `hoje`):

- `a restauracao nunca deixa o caminho oficial sem banco` — `janelaAberta == false`.
- `consulta durante a restauracao nao encobre o banco restaurado` — a consulta passa a rodar em **toda** chamada de
  `getDatabasePath` depois do fechamento (o gancho muda de "arquivo ausente" para "banco fechado"); a imagem de
  processo morto tem "Do backup" e não tem `-wal` com dados.
- O teste da queda sai daqui: a queda em cada etapa já está na 2.4.

- [ ] **Passo 1:** escrever os testes novos e inverter os da 1.3; rodar; falham.
- [ ] **Passo 2:** implementar.
- [ ] **Passo 3:** `--tests "*.RestauracaoLocal*" --tests "*.Backup*Test" --tests "*.SubstituicaoSeguraBancoTest"`.
- [ ] **Passo 4:** suíte completa; `./gradlew :app:compileDebugKotlin`.
- [ ] **Passo 5:** commit `fix(backup): restauração local troca banco e pastas por renomeação, com desfazer (C-122)`.

### Tarefa 3.3: recuperação na partida

**Arquivos:**
- Criar: `data/repository/RecuperacaoNaPartida.kt`
- Modificar: `MeuPontoApplication.kt:125–126`
- Criar (teste): `data/repository/RecuperacaoNaPartidaTest.kt`

```kotlin
/**
 * Desfaz ou limpa uma restauração local interrompida. Chamada antes de `super.onCreate()`: nada do app leu banco
 * nem preferências ainda. Nunca lança; registra pelo `android.util.Log` (o Timber ainda não foi plantado).
 */
fun recuperarRestauracaoNaPartida(context: Context): Recuperacao
```

Em `MeuPontoApplication.onCreate`: a chamada vem antes de `super.onCreate()`; depois de `inicializarLogging()`,
resultado `DESFEZ` mostra `Toast` longo com `backup_restauracao_interrompida_desfeita`, e `FALHOU` mostra
`backup_restauracao_falha_grave`. Qualquer resultado diferente de `NADA` vai para o log.

Testes: `sem restauracao pendente devolve NADA`; `restauracao interrompida no meio das pastas e desfeita antes de
abrir o banco` (monta o estado com a 2.3 em queda simulada dentro do contexto do Robolectric, chama a função, abre
o Room e lê "Atual"); `excecao inesperada devolve FALHOU e nao propaga` (pasta de trabalho sem permissão de
leitura).

- [ ] Testes → implementar → `--tests "*.RecuperacaoNaPartidaTest"` → `tools/check_textos.sh` → commit
  `fix(backup): partida desfaz restauração local interrompida (C-122)`.

### Tarefa 3.4: o caso de uso repassa o pedido de reinício

**Arquivos:**
- Modificar: `domain/usecase/backup/RestaurarBackupComIntegridadeUseCase.kt:49–54`
- Modificar (teste): `domain/usecase/backup/RestaurarBackupComIntegridadeUseCaseTest.kt`

Ramo local: `Resultado.Erro(texto, exigeReinicio = (falha as? FalhaRestauracaoLocal)?.bancoFechado == true)`.

Testes novos: `falha local com banco fechado pede reinicio`; `falha local com banco aberto nao pede reinicio`. Os
oito que existem continuam passando.

- [ ] Testes → implementar → `--tests "*.RestaurarBackupComIntegridadeUseCaseTest"` → suíte completa → commit
  `fix(backup): falha local com banco fechado pede reinício (C-122)`.

### Tarefa 3.5: uma restauração por vez (CRITÉRIO DE BLOQUEIO do PR 3; revisão do Codex, 30/12/2026)

**Esta tarefa é critério de bloqueio do PR 3, e não só uma tarefa da lista:** o PR 3 não é mesclado sem a trava
implementada, com o teste de concorrência abaixo passando, e cobrindo a restauração **e a recuperação na partida**.
Sem ela, ligar as peças do PR 2 à produção é inseguro (confirmado como exigência na rodada 2 do Codex).

As peças do PR 2 **não** têm exclusão mútua: `trocarEstadoLocal`, `desfazerTroca` e
`recuperarRestauracaoInterrompida` supõem que só uma roda por vez, e o KDoc de `trocarEstadoLocal` diz que quem
garante é o chamador. Duas trocas ao mesmo tempo dividiriam o mesmo `diario` e moveriam as mesmas pastas. Esta
tarefa detalha e endurece as duas travas da Tarefa 3.2 (`restauracaoEmCurso` e `travaDoBanco`); não cria uma
terceira.

- **O bloqueio cobre a restauração inteira:** preparo (etapa 1), fechamento, guarda, diário, troca, conferência e
  limpeza, inclusive o desfazer em caso de falha. Só é solto depois de `trocarEstadoLocal` devolver ou lançar e de
  a pasta `<marca>/` do preparo ter sido tratada.
- **A segunda tentativa é recusada antes de tocar em qualquer estado:** o `compareAndSet` vem na primeira linha,
  antes de copiar o pacote, criar `trabalho/<marca>/`, ler o diário, fazer checkpoint ou fechar o banco. A recusa
  devolve `RESTAURACAO_JA_EM_ANDAMENTO` com `bancoFechado = false` e não espera.
- **Não confundir com o `TrincoTrocaBanco`:** o trinco só barra o acesso direto ao banco enquanto ele está
  fechado para a troca; não ordena restaurações entre si, não cobre o preparo nem a limpeza, e uma segunda
  restauração passaria por ele. As duas proteções existem juntas.
- **A trava cobre também a recuperação na partida.** `recuperarRestauracaoNaPartida` toma a mesma exclusão
  (`restauracaoEmCurso`) antes de ler o diário e só a solta depois de `recuperarRestauracaoInterrompida` devolver;
  uma restauração pedida enquanto a recuperação roda é recusada com `RESTAURACAO_JA_EM_ANDAMENTO`, e a recuperação
  não começa se houver restauração em curso. Hoje a chamada vem antes de `super.onCreate()`, quando nenhuma
  restauração é possível, mas a segurança não pode depender só da ordem de chamada: a recuperação lê e apaga o
  mesmo `diario`, a mesma guarda e o mesmo descarte que a troca escreve. Como a partida roda fora do Hilt, a
  exclusão tem de estar num lugar alcançável pelos dois (objeto do processo, não campo do repositório). Registrar
  no KDoc de `recuperarRestauracaoNaPartida`.
- O bloqueio é do processo. O app tem um processo só; se isso mudar, o bloqueio tem de virar arquivo de trava.

Teste de concorrência (em `RestauracaoLocalSeguraRepositorioTest`, amplia o `segunda restauracao simultanea e
recusada` da 3.2): a primeira restauração fica presa **depois** do diário `TROCANDO` (gancho na conferência) e
outra é disparada de outra thread; a segunda devolve `RESTAURACAO_JA_EM_ANDAMENTO`; enquanto a primeira está
presa, o retrato de `trabalho/` (diário, guarda, marcadores) e o do estado oficial são idênticos antes e depois da
segunda tentativa, e não existe segunda pasta `<marca>/`; solta a primeira e ela conclui com "Do backup". Repetir
com a primeira presa no preparo (antes do fechamento): a segunda também é recusada e `database.isOpen`. Terceiro
caso: com a recuperação da partida presa no meio do desfazer (gancho em `OperacoesArquivo`), uma restauração é
recusada sem tocar em nada; e com uma restauração presa, a recuperação não lê nem apaga nada.

- [ ] Testes → falham → implementar junto da 3.2 → `--tests "*.RestauracaoLocalSeguraRepositorioTest"` → commit
  `fix(backup): uma restauração local por vez, do preparo à limpeza (C-122)`.

### Pendências de decisão do dono (PR 3)

Levantadas na revisão do Codex do PR 2 (30/12/2026). **Não implementadas**; cada uma vira pergunta ao dono antes
de o PR 3 fechar.

- **(a) `withTransaction` reabre o banco na janela e o trinco não cobre.** `LogImportacaoRepositoryImpl` e
  `ConciliacaoRepositoryImpl` usam `withTransaction` do Room, que não passa pelo caminho que o `TrincoTrocaBanco`
  barra (o trinco só cobre quem abre por `seLiberado`: `DatabaseCheckpointManager` e
  `ImpressaoDigitalDadosBackup`). Apontamento do Codex: uma chamada dessas entre o fechamento (etapa 2) e a
  conferência (etapa 7) reabre o banco oficial e pode deixar `-wal` com dados. A etapa 7 foi desenhada para
  desfazer quando há auxiliar com dados, mas o caso com `withTransaction` **não foi medido**: o PR 3 começa por um
  teste de caracterização dele (padrão `RoomDepoisDeFecharTest`). A decidir: estender o trinco a esses dois repositórios, barrar as telas que os chamam enquanto a
  restauração roda, ou aceitar o limite (a restauração é desfeita e o usuário repete).
- **(b) Nova restauração com diário ou guarda pendente.** Se a partida devolveu `FALHOU` (desfazer que não fechou,
  diário ilegível com guarda ao lado), `trabalho/` continua com o diário e a guarda de antes, que podem ser a
  única cópia do estado anterior. Uma nova restauração hoje gravaria outro `diario` por cima e a recuperação
  perderia a referência à guarda antiga. A decidir: recusar a nova restauração enquanto houver pendência (com que
  texto e que saída para o usuário), tentar a recuperação de novo antes de começar, ou guardar a pendência antiga
  em outro lugar e seguir. Padrão provisório, sugerido por quem escreveu o plano e **não decidido pelo dono**:
  enquanto não houver resposta, o PR 3 recusa (não toca em nada) se `examinarDiario` não devolver `Ausente` ou se
  `trabalho/` tiver alguma pasta.
  Desde a rodada 2 do Codex há mais dois estados que devolvem `FALHOU` em toda abertura sem saída automática, e
  que entram nesta mesma decisão (e, desde a conferência de 30/12, também o **diário ilegível sozinho**): **guarda, marcador ou descarte sem diário** (diário perdido) e **guarda, oficial
  e descarte da mesma pasta ao mesmo tempo** (spec §6, resíduo 3). Em nenhum deles a partida apaga alguma coisa.

---

## PR 4 — Tela: resultado protegido e voltar bloqueado

Branch `fix/c122-restauracao-sem-interromper`. Supõe a P3 recomendada (sem componente novo). Se o dono escolher o
aviso em tela cheia, entra antes uma Tarefa 4.0 de mockup (skill de design, aprovação) e a 4.2 muda.

### Tarefa 4.1: função única para rodar a restauração

**Arquivos:**
- Modificar: `presentation/screen/settings/backup/BackupRestauracaoSemTela.kt`
- Criar (teste): `presentation/screen/settings/backup/RestaurarSemInterromperTest.kt`

```kotlin
/** A falha pede reinício? Vale para a nuvem (`RestauracaoNuvemException`) e para a local (`FalhaRestauracaoLocal`). */
internal fun Throwable.exigeReinicio(): Boolean

/**
 * Roda a restauração e trata o resultado sem depender do escopo de quem chamou: sair da tela não cancela.
 * [aoFalhar] recebe a falha só quando ela não foi tratada pelo reinício sem tela.
 */
internal suspend fun restaurarSemInterromper(
    context: Context,
    temTela: () -> Boolean,
    restaurar: suspend () -> Result<Unit>,
    aoConcluir: suspend () -> Unit,
    aoFalhar: suspend (Throwable) -> Unit,
    reiniciar: (Context) -> Unit = { it.reiniciarAplicativoAposRestauracao() }
)
```

`reiniciarSeFalhouComBancoFechadoSemTela` passa a usar `exigeReinicio()` e a receber `reiniciar`.

Testes:

- `sucesso chama aoConcluir`.
- `escopo cancelado no meio ainda conclui` — a função roda em `launch` de um escopo de teste; `restaurar` fica
  suspenso num `CompletableDeferred`; o escopo é cancelado; o `Deferred` é completado com sucesso; afirma que
  `aoConcluir` foi chamado.
- `falha com banco fechado e sem tela reinicia e nao chama aoFalhar` — vale para `RestauracaoNuvemException` e
  para `FalhaRestauracaoLocal`.
- `falha com banco fechado e com tela chama aoFalhar e nao reinicia`.
- `falha com banco aberto chama aoFalhar`.

- [ ] Testes → implementar → `--tests "*.RestaurarSemInterromperTest"` → commit
  `feat(backup): restauração roda sem depender da tela (C-122)`.

### Tarefa 4.2: tela de Backup

**Arquivos:**
- Modificar: `presentation/screen/settings/backup/BackupViewModel.kt` — `importarBackup` (849–860),
  `restaurarDaNuvem` (976–988), `restaurarBackupLocal` (1168–1179), `BackupUiState` (linha 76 em diante)
- Modificar: `presentation/screen/settings/backup/BackupScreen.kt` e `BackupTopo.kt` (seta de voltar)
- Criar (teste): `presentation/screen/settings/backup/BackupRestaurandoTest.kt`

```kotlin
// BackupUiState
/** Há restauração em andamento (local ou da nuvem): o voltar fica bloqueado. */
val restaurando: Boolean get() = isProcessando && operacaoAtual in OPERACOES_DE_RESTAURACAO
internal val OPERACOES_DE_RESTAURACAO: Set<String>   // importar, restaurar_local, restaurar_nuvem, restaurar_dropbox, restaurar_onedrive

// BackupViewModel: substitui restaurarDaNuvem e serve aos cinco chamadores
private fun restaurar(operacao: String, @StringRes erro: Int, executar: suspend () -> Result<Unit>)
```

`restaurar` delega a `restaurarSemInterromper`, com `temTela = { _eventos.subscriptionCount.value > 0 }`.
`restaurarBackupLocal` converte `Resultado.Erro` em `Result.failure(RestauracaoNuvemException(textos.de(res.texto),
bancoFechado = res.exigeReinicio))`, como a linha 994 já faz. `importarBackup` usa a mensagem
`backup_erro_ao_importar_pacote_completo` e mantém o log da linha 855.

Tela: `BackHandler(enabled = uiState.restaurando) {}`; a seta da barra mantém a aparência e ignora o toque
enquanto `restaurando` (sem estado visual novo; se a implementação pedir estado desabilitado, vira mockup).

Testes:

- `restaurando e verdadeiro so nas cinco operacoes de restauracao` — sobre `BackupUiState`.
- `voltar durante a restauracao nao sai da tela` — monta a tela como `BackupCapturaTest` (linhas 34–115), com
  `restaurando`; aciona o voltar do sistema; afirma que `onNavigateBack` não foi chamado. E o contrário com
  `restaurando == false`.

- [ ] **Passo 1:** testes → falham → implementar.
- [ ] **Passo 2:** `--tests "*.BackupRestaurandoTest" --tests "*.BackupCapturaTest"`; capturas não mudam (sem
  mudança visual; se mudarem, pare e relate).
- [ ] **Passo 3:** `tools/check_tamanho_arquivos.sh` (o `BackupViewModel.kt` tem de ficar com 1.278 linhas ou
  menos), `tools/check_textos.sh`, `tools/check_tokens.sh`, `tools/check_icones.sh`.
- [ ] **Passo 4:** commit `fix(backup): restauração local não se perde ao sair da tela (C-122)`.

### Tarefa 4.3: primeiro uso

**Arquivos:**
- Modificar: `presentation/screen/onboarding/OnboardingViewModel.kt:664–710` (`importarBackupLocal`) e a tela do
  primeiro uso que mostra `isImportandoBackup` (localizar pelo uso do campo)
- Criar (teste): `presentation/screen/onboarding/OnboardingImportacaoTest.kt`

`importarBackupLocal` passa a usar `restaurarSemInterromper`. Com tela, mantém o evento
`ReiniciarAppAposImportacaoBackup`; sem tela, reinicia direto. `BackHandler(enabled = uiState.isImportandoBackup)`.
A chamada a `marcarOnboardingConcluido()` (linha 678) fica como está (D9 é correção própria). A frase fixa da linha
686 fica como está, salvo se a `check_textos.sh` acusar.

Testes: `importacao com a tela fechada reinicia o app` (escopo cancelado, como na 4.1, com `reiniciar` trocado);
`voltar durante a importacao nao sai`. Se montar o `OnboardingViewModel` em teste pedir mais de uma dezena de
mocks, o primeiro teste desce para a função extraída que o ViewModel chama; relate a escolha no PR.

- [ ] Testes → implementar → rodar → catracas → suíte completa → commit
  `fix(onboarding): importação de backup não se perde ao sair da tela (C-122)`.

### Tarefa 4.4: roteiro no aparelho

Pacote de debug: `br.com.tlmacedo.meuponto.debug`. Segue "Aparelho do usuário" do `CLAUDE.md`; a restauração do
backup do aparelho usa `adb shell -T` e só termina com os hashes conferidos.

- [ ] `adb devices`; `adb shell am force-stop <pkg>`.
- [ ] Backup do aparelho: `adb exec-out run-as <pkg> tar -cf - databases files no_backup > antes.tar` e hashes:
  `adb exec-out run-as <pkg> sha256sum databases/meuponto.db databases/meuponto.db-wal`. Anotar.
- [ ] `adb install -r` da build; abrir; `adb logcat | grep -E "MeuPontoBackup|DBCheckpoint|restauracao"`.
- [ ] **Cenário 1, restauração normal:** gerar um backup local, registrar um ponto de teste, restaurar o backup. O
  app reinicia; o ponto de teste sumiu; fotos abrem; `run-as <pkg> ls databases` não tem `restore_tmp`,
  `pre_restore` nem `-wal` com dados logo após a troca; `run-as <pkg> ls no_backup/restauracao_local` vazio.
- [ ] **Cenário 2, voltar:** durante a restauração, gesto e seta de voltar não saem da tela. Repetir numa
  restauração da nuvem.
- [ ] **Cenário 3, tela em segundo plano:** iniciar a restauração e apertar Home; o app reinicia sozinho ou, ao
  voltar, está com os dados do backup.
- [ ] **Cenário 4, app encerrado no meio:** com um backup que tenha muitas fotos, iniciar a restauração e rodar
  `adb shell am force-stop <pkg>` em seguida. Abrir: os dados são os de antes (o ponto de teste existe, com a mensagem de
  restauração interrompida se a queda pegou a troca) **ou** os do backup (a queda caiu depois da conclusão),
  sempre inteiros, nunca banco de um com fotos do outro; `no_backup/restauracao_local` está vazia. Repetir
  três vezes. Registrar em qual etapa cada queda caiu (log `backup_local_restore_etapa`).
- [ ] **Cenário 5, widget durante a restauração:** tocar no widget de registrar ponto enquanto restaura. Depois do
  reinício os dados são os do backup.
- [ ] **Cenário 6, arquivo importado:** "Importar" com o zip gerado no cenário 1, e com um `.db` solto (as fotos
  continuam, P4).
- [ ] **Cenário 7, texto grande:** a mensagem de erro e o Toast da partida a 360dp com fonte 2.0×; devolver o
  `font_scale` original.
- [ ] Devolver o backup do aparelho (`antes.tar`) e conferir que os dois hashes são os anotados.
- [ ] Registrar o resultado no PR. Aparelho indisponível: os PRs 3 e 4 ficam "aguardando teste no aparelho"; como
  há risco de perda de dados, **não mesclar sem o cenário 4**.

---

## Depois dos PRs

- Registrar C-122 no `plano-correcoes.md` como `Revisada` com os números dos PRs, e as correções novas da spec §14
  (D9; nuvem; comentário de `BackupRestauracaoSemTela.kt:11`).
- Repetir a suíte sob carga para a C-116 (H3) e anotar lá o resultado.
- Resumir no `docs/PLANEJAMENTO.md` e apagar spec e plano, conforme a regra do projeto.

## Autorrevisão

- **Cobertura da spec:** D1 e D2 → 2.3 e 3.2; D3 → 2.4 e 3.3; D4 e D6 → 2.3 (guarda só sai na conclusão; desfazer
  por renomeação); D5 → 2.1 e 3.2; D7 → 4.1 a 4.3; D8 → 2.3 e 3.2 (P4); D9 → fora, registrado. H1 → 1.2; H2 → 1.1;
  H3 → acompanhamento.
- **Sem migração:** nenhuma tarefa toca `data/local/database/` nem `app/schemas/`.
- **Pontos que dependem do dono:** P1 (todo o PR 2 em diante), P2 (3.3 e o texto do Toast), P3 (4.2 e 4.3), P4
  (`soBanco` em 2.3 e 3.2), P5 (nada aqui).
- **Suposições a confirmar na execução, com "pare e relate":** o SQLite do Robolectric roda em WAL e aplica o
  `-wal` órfão (1.1); o Room reabre depois de `close()` (1.2); a renomeação entre `no_backup/`, `files/` e
  `databases/` funciona no aparelho (4.4, cenário 1).
