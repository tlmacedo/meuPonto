# Restauração local: preparar com o app aberto, aplicar na abertura (C-122, plano)

**Objetivo:** restaurar um backup local termina sempre no estado antigo inteiro ou no novo inteiro, ou para sem apagar
nada, sem abrir os dados e com saída para a pessoa.

**Arquitetura:** o preparo monta, migra e confere o pacote em `no_backup/restauracao_local/preparando/`; uma renomeação
para `pronto/` decide; o processo termina; `MeuPontoApplication.attachBaseContext` troca item a item, abre e confere o
banco novo e só então libera o app; um portão impede qualquer leitura enquanto houver aplicação parada.

**Spec:** `docs/superpowers/specs/2026-12-30-c122-restauracao-local-aplicar-na-abertura-design.md` (revisão 2), citada como
"spec §n"; decisões como P1 a P8, perguntas abertas como P9 e P10, medições como M1 a M12, suposições como S1 a S17,
resíduos como R1 a R9.

**Substitui** `2026-12-29-c122-restauracao-local-segura.md`. O PR 1 daquele plano (caracterização) já está na master e
continua valendo; os PRs 2 a 4 dele não serão feitos.

**Nenhum código de produção antes de:** (a) o dono aprovar a spec; (b) M1, M2, M4, M6, M10 e M11 confirmadas no
emulador. A M9 é exigida antes do PR 3, e a M12, antes do PR 4. As mesmas medições no aparelho do dono (P8) têm de estar
confirmadas antes do PR 6, que é o que liga. P1 a P8 estão respondidas; P9 supõe a recomendada (Tarefa 3.3); P10 não muda
este plano.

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
| Docs | Spec e este plano (#329) | — | — | — | — | — |
| 0 | Medições M1 a M12; resultado escrito na spec | Sem código de produção | — | — | Emulador já; **aparelho depois** | — |
| 1 | Aplicação na abertura: estados, lista, etapas do banco e das pastas, conferência do banco novo, disjuntor | Não | **Sim** | Não | Não | 0 (emulador) |
| 2 | Preparo: extração, conferência, migração na cópia, `pronto/`; trava; limpeza na exclusão de conta | Só a limpeza na exclusão | **Sim** | Não | Não | 1 |
| 3 | Partida, portão, WorkManager, receptores, serviço do relógio e widgets | Ligado e **inerte**: nada cria `pronto/` | **Sim** | Não | Sim, uso normal | 1 |
| 4 | Tela de parada com duas ações, notificação, avisos, fim da restauração | Ligado e inerte | **Sim** | **Sim, antes do código** (T1 a T5) | Sim, uso normal | 3 e mockup |
| 5 | **Voltar ao estado antigo** (P2): operação `voltando/` e o terceiro botão | Ligado e inerte | **Sim** | Aprovado junto com o 4 | Emulador | 4 |
| 6 | Restauração local passa a usar o preparo; reinício; trava com a nuvem; voltar bloqueado | **Sim** | **Sim** | T5 aprovado junto com o 4 | **Sim, roteiro completo** | 2 e 5 |

**Seis PRs de código.** A versão anterior tinha quatro. O quinto é o "Voltar ao estado antigo", decidido na P2. O sexto vem
da divisão do antigo PR 3, que ganhou a fábrica do WorkManager, a conferência na partida e a notificação e não caberia mais
numa revisão. O voltar entra antes da ligação: a restauração nunca fica ligada sem saída para a Parada. Não há flag: até o
PR 6, nenhum código de produção cria `pronto/`.

Ordem de mesclagem: 0, 1, depois 2 e 3 em paralelo, 4, 5, 6.

---

## O que se aproveita do PR #320

Branch `feat/c122-pr2-pecas-troca-segura`, a partir de `be2fc2a6`. Os commits misturam peças que ficam e que saem, então
**não há `cherry-pick`**: copia-se com `git show feat/c122-pr2-pecas-troca-segura:<caminho>` e adapta-se.

| Arquivo no #320 | Destino | Como |
| --- | --- | --- |
| `data/repository/RestauracaoLocalSegura.kt`: `LocaisRestauracao` | PR 1, `PastasRestauracao.kt` | Cópia adaptada: caem marca, guarda, descarte, diário e marcadores; entram os sete nomes |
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
repositório até o PR 6, porque registram o que o PR 1 mediu (`-wal` órfão, Room depois de fechar). No fechamento, o
resumo vai para o `PLANEJAMENTO.md` e os quatro documentos são apagados.

---

## PR 0 — Medições

Decisão P8: emulador já, aparelho depois. A rodada do emulador é feita em branch e worktree próprios, com o app de medição
em `tools/medicao-c122/`, fora do build do app. O diretório é apagado no fechamento (Tarefa 6.5).

### Tarefa 0.1: emulador

- [ ] M1 a M8 como na spec §15, cinco repetições de cada tempo, com mediana e pior caso. Também no emulador API 26: M1, M2,
  M3 e M6.
- [ ] M9: fábrica conforme o portão, `onCreate` que volta antes de `super`, tarefa agendada, `am kill`,
  `cmd jobscheduler run -f`, com `pronto/` e com `aplicando/` presentes.
- [ ] M10: Room por caminho absoluto, com migração e com outro banco aberto. M11: Room em `attachBaseContext`. M12:
  notificação com o portão fechado. M9, M10 e M11 também na API 26.
- [ ] M9 a M12 entraram na revisão 2 da spec: se a primeira rodada já tiver terminado, são uma segunda rodada.

### Tarefa 0.2: aparelho do dono

- [ ] `adb devices`; confirmar com o dono; espaço livre de pelo menos 2 GB.
- [ ] Backup, com o app parado: `adb shell am force-stop <pacote>` e depois
  `adb exec-out run-as <pacote> tar -cf - databases files no_backup > <arquivo>`; conferir o tar e anotar os hashes de
  `meuponto.db` e `-wal`. `<pacote>` é o da instalação do dia a dia (debug: `br.com.tlmacedo.meuponto.debug`).
- [ ] M7, só leitura. Forçar parada e abrir o app muda arquivos dele por uso normal; anotar.
- [ ] Instalar o app de medição, rodar, trazer o resultado e desinstalar **só ele**.
- [ ] Conferir que o Meu Ponto abre, com o mesmo `user_version`. Restaurar só se algo mudou fora do uso normal.

### Tarefa 0.3: resultado

- [ ] Ler o manifesto mesclado de **release** e comparar provedores e componentes com a spec §7.1 e §8.4 (S5).
- [ ] Preencher a spec §15.2 e atualizar a §16. Copiar a revisão de desenho para a master.
- [ ] M1, M2, M4, M6, M9, M10 ou M11 derrubadas: **parar** e levar ao dono com a mudança prevista na spec §15.1.

---

## PR 1 — Aplicação na abertura (não ligada)

Branch `feat/c122-aplicacao-na-abertura`. Pacote novo `data/local/restauracao/`. Nada é chamado pelo app. O código não
usa Hilt, Timber nem DataStore; só `ConferenciaDoBanco.kt` usa SQLite (spec §7.1).

**Criar:** `PastasRestauracao.kt`, `OperacoesDisco.kt`, `ListaDoPacote.kt`, `AplicacaoNaAbertura.kt`, `TrocaDoBanco.kt`,
`TrocaDePasta.kt`, `ConferenciaDoBanco.kt`, `AberturaConservadora.kt`, `PartidasSemFim.kt`, `RegistroAplicacao.kt`.
**Alterar:** `di/DatabaseModule.kt`, só para extrair a montagem comum do `MeuPontoDatabase`, sem mudar comportamento.
**Criar (teste):** `CenarioRestauracao.kt`, `OperacoesDiscoTest.kt`, `ListaDoPacoteTest.kt`, `DecisaoNaAberturaTest.kt`,
`TrocaDoBancoTest.kt`, `TrocaDePastaTest.kt`, `ConferenciaDoBancoTest.kt`, `QuedaNaAplicacaoTest.kt`,
`PartidasSemFimTest.kt`.

### Tarefa 1.1: pastas e operações de disco

```kotlin
/** O nome da pasta de trabalho é o estado (spec §5). [ativo]: o portão não abre enquanto ele existir. */
internal enum class EstadoRestauracao(val pasta: String, val ativo: Boolean) {
    PREPARANDO("preparando", false), PRONTO("pronto", true), APLICANDO("aplicando", true), CONFERINDO("conferindo", true),
    APLICADO("aplicado", false), VOLTANDO("voltando", true), DESCARTADO("descartado", false)
}

internal class PastasRestauracao(val banco: File, val arquivos: File, val trabalho: File) {
    fun de(estado: EstadoRestauracao): File
    /** Não usa applicationContext: em attachBaseContext ele é nulo (spec §7.1). */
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
    data object Aplicada : ResultadoDaPartida       // só depois de o banco novo abrir e passar
    data object Descartada : ResultadoDaPartida
    data class Parada(
        val motivo: MotivoParada, val estado: EstadoRestauracao?, val item: ItemRestaurado?, val detalhe: String
    ) : ResultadoDaPartida
}

/** Nunca lança. [versaoMaxima]: maior versão de banco que este app abre. */
internal fun aplicarRestauracaoPendente(
    pastas: PastasRestauracao, versaoMaxima: Int, disco: OperacoesDisco,
    conferirBanco: () -> ResultadoDaConferencia, registro: RegistroAplicacao
): ResultadoDaPartida
```

- [ ] `DecisaoNaAberturaTest`: a tabela da spec §7.2 escrita à mão, com as 128 combinações dos sete nomes e, nas que têm
  conteúdo em `antigo/` onde não deveria, Parada sem nada apagado (retrato por hash). `antigo/` **vazia** não é
  contradição. Até o PR 5, `voltando/` é Parada `VOLTA_INDISPONIVEL`: nenhum código a cria.
- [ ] `pronto/` recusado por: lista ilegível, foto a menos, a mais ou cortada, hash do banco, auxiliar ao lado, versão
  maior. Todos: `descartado/`, estado antigo idêntico. Versão **menor** é aceita.
- [ ] Recusa ao renomear `pronto/` para `descartado/` é **Parada**, não abertura. Pasta de trabalho que não pode ser listada
  também.
- [ ] Sem pasta de trabalho: nenhuma criação de arquivo.
- [ ] Implementar → commit.

### Tarefa 1.4: o banco, em etapas

```kotlin
/** Deduzida do disco, nunca gravada (spec §7.3). */
internal sealed interface EtapaDoBanco {
    data object Intacto : EtapaDoBanco                             // B0
    data class Saindo(val proximo: String) : EtapaDoBanco          // B1: auxiliar antigo ainda no lugar, esperado
    data object Vazio : EtapaDoBanco                               // B2
    data object Trocado : EtapaDoBanco                             // B3
    data class NaoPrevisto(val motivo: MotivoParada) : EtapaDoBanco
}
```

- [ ] `TrocaDoBancoTest`: as 8 combinações de `meuponto.db` × subconjuntos de auxiliares no lugar oficial e em `antigo/`.
- [ ] Ordem: `meuponto.db`, `-wal`, `-journal`, `-shm`, novo. Um teste observa o disco **entre** as renomeações e falha se o
  `meuponto.db` antigo aparecer no lugar oficial sem um auxiliar que já saiu.
- [ ] A tabela de queda da spec §7.3, linha a linha, com `-wal` real com dados (imagem copiada com a conexão aberta): o
  banco antigo abre de `antigo/banco/` com esses dados. Repetir com um `-journal` real.
- [ ] Banco recriado com o portão fechado: Parada, nada movido.
- [ ] Implementar → commit.

### Tarefa 1.5: as pastas

- [ ] `TrocaDePastaTest`: as 12 combinações da spec §7.3 para cada pasta e a tabela de queda.
- [ ] Casos próprios: pasta que não existia; arquivo no lugar de pasta vai para `antigo/`; pasta recriada vai para
  `deixado/` e nada se perde; duas recriações seguidas; `SO_BANCO` não toca nas pastas; `datastore` com arquivo regravado
  e arquivo a mais é aceita; foto cortada é Parada.
- [ ] Implementar → commit.

### Tarefa 1.6: conferência do banco novo

- [ ] `ConferenciaDoBancoTest`, com o Room real: banco bom passa; banco de versão menor migra; danificado, sem versão,
  ausente, vazio, de versão maior e migração que lança **não passam**, e em nenhum deles um arquivo é apagado ou criado
  (S15). Antes, um teste mostra que a abertura comum **apaga** o banco danificado.
- [ ] `getApplicationContext()` nulo no contexto recebido: continua funcionando.
- [ ] Queda antes de abrir, no meio da migração (imagem copiada com a transação aberta), depois de migrar e antes da
  renomeação: a abertura seguinte conclui.
- [ ] Em `conferindo/`, hash diferente da lista e `-wal` ao lado não são falha. Em `aplicando/`, são.
- [ ] Implementar → commit.

### Tarefa 1.7: disjuntor

- [ ] `PartidasSemFimTest`: três partidas sem resultado levam à Parada `QUEDAS_SEGUIDAS` sem tocar em nada; qualquer
  resultado zera; arquivo ilegível ou que não grava vale zero; sem estado ativo o arquivo nunca é criado.
- [ ] Implementar → commit.

### Tarefa 1.8: queda e recusa em todos os pontos

- [ ] `QuedaNaAplicacaoTest`: conta as operações de uma aplicação inteira, inclusive a conferência, e, para cada uma, cai
  **antes** e **depois**; chama de novo; exige estado novo inteiro e estado antigo inteiro em `aplicado/antigo/`.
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

### Tarefa 2.3: migração do banco do pacote, na cópia (P3)

- [ ] Provar S6: a abertura conservadora do PR 1, com caminho absoluto, abre, migra e não toca em `databases/meuponto.db`,
  que está aberto pelo Room do app. Remove o `.lck` que a biblioteca cria em `cache/`.
- [ ] Testes: banco de versões antigas com schema versionado chega à 80; migração que falha é falha do preparo; depois de
  fechar não há auxiliar com dados; instância do pacote e instância do app abertas juntas não se misturam.
- [ ] Falha de migração: hashes oficiais iguais, `preparando/` apagada, trava solta, app em uso, mensagem própria.
- [ ] App atualizado depois de `pronto/`: banco de versão menor que a do app é aceito na abertura e migrado em `conferindo/`;
  se falhar, Parada com `antigo/` inteira (cenário com o PR 1) → commit.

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
  primeiro uso; pasta ausente vira vazia; recusa com cada estado ativo e com exclusão de conta em andamento;
  `antigo/banco/` e `deixado/` nascem vazias; sobras de outros nomes são apagadas antes.
- [ ] `QuedaNoPreparoTest`: queda antes e depois de cada operação, seguida de `aplicarRestauracaoPendente` (PR 1): antigo
  inteiro até `pronto/`, novo inteiro depois.
- [ ] Implementar → commit.

### Tarefa 2.5: trava e exclusão de conta

- [ ] `TravaRestauracaoTest`: segunda falha na hora; confirmação bem-sucedida não solta; falha e cancelamento soltam; o
  estado observável (`LIVRE`, `LOCAL`, `NUVEM`) acompanha.
- [ ] `LimpezaDadosUsuarioTest`: cada um dos sete nomes some; falha ao apagar entra nas essenciais; pasta ausente não é
  falha; `exclusao_conta_em_andamento` continua lá.
- [ ] `apagarDados()` ganha o passo `pasta:restauracao_local`. É a única parte em uso neste PR → commit.
- [ ] Suíte completa → PR.

---

## PR 3 — Partida, portão e entradas em segundo plano

Branch `feat/c122-portao`. Ligado e inerte. Sem tela: enquanto nada cria `pronto/`, o portão nunca fecha em uso real.

**Criar:** `data/local/restauracao/PortaoDaPartida.kt`, `PortaoDoBanco.kt`, `FabricaConformePortao.kt`.
**Alterar:** `MeuPontoApplication.kt`, `di/DatabaseModule.kt:50-58`, `presentation/widget/MeuPontoWidget.kt` (os 8
receptores), `presentation/widget/WidgetRegistrarPontoActionCallback.kt`, `data/service/wear/WearSyncListenerService.kt`,
`data/receiver/GeofenceBroadcastReceiver.kt`, `receiver/LembreteAlarmReceiver.kt`, `receiver/ReagendarLembretesReceiver.kt`,
os dois receptores de debug. `data/service/MeuPontoFirebaseMessagingService.kt` ganha só um teste que fixa que não muda.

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

- [ ] Antes de `decidir`, o estado é **fechado**: uma ordem de partida inesperada falha para o lado seguro.
- [ ] Testes com Room real e portão fechado: DAO, `withTransaction`, `Flow`, `DatabaseCheckpointManager` e
  `ImpressaoDigitalDadosBackup` falham em até 5 s e nenhum arquivo nasce em `databases/`. Portão aberto: Room igual ao de
  hoje (modo WAL, migrações e downgrade).
- [ ] Os testes existentes que montam o Room do app passam a abrir o portão num ponto só → implementar → commit.

### Tarefa 3.2: partida

- [ ] Testes com a `MeuPontoApplication` real no Robolectric: `pronto/` montado antes de criar a aplicação termina
  `aplicado/`, com o portão aberto **só depois** da conferência; banco novo que não abre fecha o portão e mantém `antigo/`;
  `aplicando/` impossível fecha; com o portão fechado, `super.onCreate()` não roda (S7) e `files/` não ganha arquivo;
  aparelho bloqueado fecha com `AGUARDANDO_DESBLOQUEIO`; exceção inesperada não derruba o processo.
- [ ] `attachBaseContext`: desbloqueio → `aplicarRestauracaoPendente` → `PortaoDaPartida.decidir`. `onCreate`: portão
  fechado retorna, com `@SuppressLint("MissingSuperCall")` e o motivo em comentário.
- [ ] `aplicacao.log` é enviado ao Timber na primeira partida com o portão aberto → commit.

### Tarefa 3.3: WorkManager (apontamento 1 do Codex)

```kotlin
/** Escolhe ao criar cada tarefa. A configuração é lida uma vez por processo, às vezes antes da injeção. */
internal class FabricaConformePortao(
    private val portao: () -> EstadoDoPortao,
    private val fabricaDoHilt: () -> WorkerFactory?      // nulo enquanto o lateinit não foi preenchido
) : WorkerFactory()
```

- [ ] **Primeiro, o teste que falha hoje:** `MeuPontoApplication` com o portão fechado, `onCreate` sem `super`, e leitura de
  `workManagerConfiguration`. Um caso com `pronto/` que não pode ser aplicado nem descartado, outro com `aplicando/`
  parado. Deve lançar `UninitializedPropertyAccessException` com o código atual.
- [ ] Partida simulada: `WorkManager.getInstance(app)` com o portão fechado inicia sem lançar.
- [ ] Fábrica: portão fechado, classe do app ou de biblioteca → `retry`; `GeofenceWorker` → `failure` (P9); aberto e sem
  injeção → `retry`; aberto e injetado → `HiltWorkerFactory`, inclusive quando ela devolve nulo. Uma configuração lida antes
  da injeção serve depois dela.
- [ ] O projeto não tem `work-testing`: testar as tarefas direto e deixar a repetição real para a M9 e o aparelho (S9).
- [ ] Implementar → commit.

### Tarefa 3.4: receptores, serviço e widgets

- [ ] Um teste por linha da tabela da spec §8.3 (as telas ficam no PR 4), cada um conferindo que nada foi criado em `files/`
  e `databases/`.
- [ ] Os quatro receptores e `WearSyncListenerService` trocam `@AndroidEntryPoint` por `EntryPointAccessors`, depois de
  conferir o portão. Antes da troca, fixar em teste o comportamento de hoje com o portão aberto.
- [ ] Os 8 receptores de widget conferem em `onReceive`, antes de `super`, numa classe base comum: `onUpdate` sozinho não
  cobre remoção nem mudança de tamanho.
- [ ] `GeofenceBroadcastReceiver` não enfileira. O relógio recebe a resposta sem passar pelo caso de uso que lê o banco.
- [ ] Suíte completa → PR.

**Aparelho (PR 3):** backup; instalar por cima; o app abre normal; widget, relógio, lembrete e uma tarefa em segundo plano
com o app fechado (`cmd jobscheduler run`) funcionam. Restaurar e conferir hashes.

---

## PR 4 — Tela de parada, notificação e avisos

Branch `feat/c122-telas`. Ligado e inerte.

### Tarefa 4.0: mockup (antes de qualquer código deste PR)

- [ ] Skill `/taste-skill:design-taste-frontend` e modelos de T1 a T5 (spec §14), **todos juntos**: tela de parada com as
  três ações e a variante sem o voltar, confirmação do voltar, diálogo de conclusão, diálogo de não concluída, notificação
  e botão da nuvem indisponível. Claro, escuro, 360dp com fonte 2,0×. Mostrar ao dono, com a pergunta de aprovação. Vale a
  redação aprovada, não a proposta da spec.

**Criar:** `data/local/restauracao/ConclusaoDaRestauracao.kt`, `DiagnosticoRestauracao.kt`, `NotificacaoDeParada.kt`;
`presentation/restauracao/RestauracaoParadaActivity.kt`, `RestauracaoParadaConteudo.kt`, `AvisoRestauracao.kt`.
**Alterar:** `MeuPontoApplication.kt`, `domain/service/MigracaoManager.kt` (desmarcar), `AndroidManifest.xml`,
`presentation/MainActivity.kt`, `presentation/bloqueio/BloqueioActivity.kt`, `presentation/widget/WidgetConfigActivity.kt`,
`presentation/util/AppRestartHelper.kt` (função nova; a atual não muda), `res/values/strings_backup.xml`.

### Tarefa 4.1: depois de aplicar

- [ ] `ConclusaoDaRestauracaoTest`: ordem da spec §7.6 numa corrotina só; `executarMigracoesPendentes()` espera as ações; em
  `SO_BANCO` os recálculos de ponto rodam de novo e o apelido do backup não muda; repetir é inofensivo; falha numa ação
  mantém `aplicado/` sem `acoes_feitas`; com `acoes_feitas`, nada é refeito.
- [ ] `antigo/` só sai em `aplicado/`; `descartado/novo/` só depois de o banco em uso responder; limpeza que falha não
  impede a abertura.
- [ ] Aviso: mostrado na primeira tela mesmo se a aplicação foi em segundo plano; some só com "Entendi"; queda durante a
  limpeza final não o repete; pasta vazia não avisa.
- [ ] Implementar → commit.

### Tarefa 4.2: tela de parada, duas ações

- [ ] T1 com "Tentar de novo" e "Enviar diagnóstico", com capturas Roborazzi (claro, escuro, 360dp a 2,0×) e TalkBack. O
  terceiro botão entra no PR 5; até lá usa-se a variante sem ele.
- [ ] "Tentar de novo" apaga `partidas_sem_fim` e reinicia por `reiniciarParaAplicar()` (spec §9); não chama a aplicação no
  processo atual. Encerramento injetável no teste; é chamado mesmo se abrir a tela lançar.
- [ ] Aberta com o portão aberto, segue para a `MainActivity`.
- [ ] As três telas do app vão para ela com o portão fechado, inclusive quando recriadas com estado salvo; com
  `AGUARDANDO_DESBLOQUEIO`, reiniciam o processo. S8: criá-las não
  cria arquivo nem abre o banco. Se criar, achar o `init` responsável e injetá-lo com `Lazy`.
- [ ] `MainActivity` ignora o estado salvo enquanto o aviso não foi visto.
- [ ] Diagnóstico: teste que falha se aparecer nome de arquivo, emprego, e-mail ou caminho de foto → commit.

### Tarefa 4.3: notificação (P4)

- [ ] Testes com a `Application` sem `super.onCreate()`: canal criado, texto dos recursos, toque para a T1; nada com
  `AGUARDANDO_DESBLOQUEIO`; segunda partida em menos de 12 horas não repete; sem permissão não lança; a T1 e a partida com o
  portão aberto a cancelam.
- [ ] Implementar → commit. Catracas, suíte completa → PR.

**Aparelho (PR 4):** só uso normal, com backup e restauração. T1, notificação e diálogos são forçados em **emulador**.

---

## PR 5 — Voltar ao estado antigo (P2)

Branch `feat/c122-voltar`. Ligado e inerte.

**Criar:** `data/local/restauracao/VoltaAoEstadoAntigo.kt` e `VoltaAoEstadoAntigoTest.kt`, `QuedaNaVoltaTest.kt`.
**Alterar:** `AplicacaoNaAbertura.kt` (tratar `voltando/`), `RestauracaoParadaActivity.kt`, `RestauracaoParadaConteudo.kt`.

### Tarefa 5.1: a operação

```kotlin
/** Só renomeia a pasta de trabalho: `pronto/` vira `descartado/`; `aplicando/` e `conferindo/` viram `voltando/`. */
internal fun pedirVolta(pastas: PastasRestauracao, disco: OperacoesDisco): Result<Unit>

/** Chamada por aplicarRestauracaoPendente quando há `voltando/`. Nunca lança. */
internal fun continuarVolta(pastas: PastasRestauracao, disco: OperacoesDisco, registro: RegistroAplicacao): ResultadoDaPartida
```

- [ ] `VoltaAoEstadoAntigoTest`: tabelas da spec §7.7 escritas à mão, para cada pasta e para o banco.
- [ ] Ordem do banco: auxiliares novos, `meuponto.db` novo, `-wal`, `-journal` e `-shm` antigos, `meuponto.db` antigo. Um
  teste observa o disco entre as renomeações e falha se o `meuponto.db` antigo aparecer no lugar oficial antes de um
  auxiliar dele.
- [ ] Partindo de **cada** etapa da ida (B0 a B3, P0 a P2, entre itens) e de `conferindo/` com o banco novo migrado e com
  `-wal`: termina no estado antigo, por hash, e os dados do `-wal` antigo aparecem ao abrir.
- [ ] `SO_BANCO`: as quatro pastas da pessoa não são tocadas. Lista ilegível: Parada, nada movido.
- [ ] Sem `meuponto.db` antigo em lugar nenhum: Parada, não conclui. Pasta recriada durante a parada vai para `deixado/`.
- [ ] Implementar → commit.

### Tarefa 5.2: queda e recusa

- [ ] `QuedaNaVoltaTest`: queda antes e depois de cada operação, e queda dupla; termina no estado antigo inteiro. Recusa em
  cada uma: Parada em `voltando/`; sem a recusa, conclui.
- [ ] Ida e volta combinadas: cair em cada ponto da ida, pedir a volta, cair em cada ponto da volta.
- [ ] Commit.

### Tarefa 5.3: o botão

- [ ] Aparece em `pronto/`, `aplicando/` e `conferindo/`; não em `voltando/`, contradição, `BANCO_RECRIADO`, lista ilegível ou
  sem banco antigo a devolver. `pedirVolta` recusa os mesmos casos, sem renomear.
- [ ] Confirmação; relê o disco; renomeia; reinicia. Recusa: mensagem, nada mudou, sem reiniciar. Toque duplo não faz nada a
  mais.
- [ ] Depois da volta: T3, e a preferência de primeiro uso como estava.
- [ ] Capturas, TalkBack, catracas, suíte completa → PR.

**Emulador (PR 5):** Parada forçada com um banco danificado; voltar; contagens iguais às de antes. Repetir com `am kill` no
meio.

---

## PR 6 — Ligação

Branch `feat/c122-liga-restauracao`.

**Alterar:** `domain/repository/BackupRepository.kt`, `data/repository/BackupRepositoryImpl.kt`,
`domain/usecase/backup/RestaurarBackupComIntegridadeUseCase.kt`, `presentation/screen/settings/backup/BackupViewModel.kt`
(importar, restaurar da lista e a trava em `restaurarDaNuvem`), `BackupScreen.kt`, `BackupTopo.kt`, `BackupEfeitos.kt`,
`presentation/screen/onboarding/OnboardingViewModel.kt:664-710`, `OnboardingScreen.kt`,
`data/repository/AuthRepositoryImpl.kt`.
**Criar:** `presentation/screen/settings/backup/RestauracaoLocalFluxo.kt`, para os ViewModels não crescerem.
**Alterar (teste):** `BackupDocumentosFeriasTest`, `BackupSimulacaoVersaoTest`, `BackupJustificativasDiaTest`,
`RestauracaoLocalJanelaTest`, `RestaurarBackupComIntegridadeUseCaseTest`, `AuthRepositoryImplTest`.

### Tarefa 6.1: repositório

- [ ] Inverter primeiro os testes de `RestauracaoLocalJanelaTest`: durante o preparo, o caminho oficial tem banco, o DAO
  responde e uma queda deixa tudo igual. Falham com o código atual.
- [ ] Os outros três testes passam a fazer preparo, confirmação, aplicação e **só então** abrir o Room. Extrair um
  auxiliar de teste único. Não afrouxar asserção.
- [ ] `importarBanco` e `restaurarBackupLocal` passam a significar "preparado", com nome e KDoc que digam isso. Apagar
  `aplicarStaging`, `restaurarSnapshot`, `criarSnapshotAtual` e `limparDestinosAtuais`.
- [ ] `realizarBackupLocal` e `exportarBanco` esperam a trava → commit.

### Tarefa 6.2: confirmação e reinício

- [ ] Testes: mensagem e espera **antes** da renomeação; recusa ao renomear não reinicia e diz que nada mudou; depois de
  `pronto/` o encerramento é chamado mesmo se abrir a tela lançar ou não houver tela inicial; escopo cancelado depois da
  renomeação ainda encerra.
- [ ] Usar `reiniciarParaAplicar()`, do PR 4 → commit.

### Tarefa 6.3: três chamadores, trava e voltar

- [ ] Primeiro uso: não chama mais `marcarOnboardingConcluido()`; passa `primeiroUso = true`. Teste: pacote sem a
  preferência abre na Home depois de aplicado; pacote recusado continua no primeiro uso.
- [ ] Voltar (seta e gesto) bloqueado durante a restauração local, com a mesma aparência. Na nuvem **não** muda: C-132 (P7).
- [ ] Trava no chamador da nuvem (P6), nos dois sentidos, e em `AuthRepositoryImpl.executarExclusao`. Conferir se há outro
  chamador além de `restaurarDaNuvem`. A nuvem só solta se falhar com o banco ainda aberto.
- [ ] T5: botões indisponíveis com a explicação, observando a trava; toque simultâneo nos dois inicia só um. Capturas.
- [ ] Catracas, suíte completa → commit.

### Tarefa 6.4: aparelho (obrigatória antes do merge)

- [ ] `am force-stop` e só então backup por adb de `databases files no_backup`, hashes anotados. Backup do próprio app guardado **fora** do aparelho.
- [ ] Instalar por cima (`adb install -r`), `PRAGMA user_version` = 80.
- [ ] Restaurar um backup real da lista e um por "Importar": conferir contagens, fotos, logo, preferências e aviso.
- [ ] `am force-stop` durante o preparo: dados antigos e aviso.
- [ ] `am force-stop` logo depois da confirmação e, se possível, durante a aplicação: conclui ao abrir.
- [ ] Partida por lembrete com `pronto/` no disco: medir o tempo, procurar ANR no logcat, aviso na tela seguinte (S13).
- [ ] Medições do aparelho (Tarefa 0.2) já confirmadas antes deste roteiro.
- [ ] Backup antigo que exige migração; `.db` solto preserva fotos.
- [ ] Widget, relógio e backup automático depois de restaurar. Repetir uma restauração da nuvem, sem mudança.
- [ ] `no_backup/restauracao_local/` ausente no fim. **Devolver o backup do aparelho** com o app parado, removendo antes
  essa pasta se existir, e conferir hashes.

### Tarefa 6.5: fechamento

- [ ] `plano-correcoes.md`: C-122 `Implementada` → `Revisada` → `OK`. C-116: repetir a suíte sob carga e registrar.
- [ ] Resumo no `PLANEJAMENTO.md`; apagar as duas specs, os dois planos, a revisão de desenho e `tools/medicao-c122/`.
- [ ] Levar à C-132 o que ficou na branch do #320.

---

## Foco de revisão

| # | Caso | Por que escapa | Onde é provado |
| --- | --- | --- | --- |
| F1 | Aplicação chamada em `onCreate`, depois do Firebase | O teste JVM não inicia os provedores | 3.2, M6 |
| F2 | Pacote recusado que fica em `pronto/` e é aceito depois, por cima de pontos novos | A recusa parece inofensiva | 1.3 |
| F3 | Pasta recriada durante a parada bloqueia para sempre | Só aparece na segunda tentativa | 1.5 |
| F4 | Portão que derruba a tela de parada | Lançar na criação do Room parece mais simples | 3.1, 4.2 |
| F5 | Lista calculada antes de migrar ou limpar preferências | O preparo passa e toda abertura recusa | 2.4 |
| F6 | App vivo depois de `pronto/` | O reinício de hoje retorna sem encerrar | 4.2, 6.2 |
| F7 | Primeiro uso marcado como concluído sem dados | A gravação vai para o estado errado | 6.3 |
| F8 | Conta excluída e cópia dos dados em `aplicado/antigo/` | A pasta é nova e está fora de `files/` | 2.5 |
| F9 | Teste de queda que fecha a conexão com educação | Fechar incorpora o `-wal` | 1.4, imagem copiada com conexão aberta |
| F10 | Mudança acidental na nuvem | O arquivo do #320 traz o endurecimento junto | Restrição global |
| F11 | Configuração do WorkManager lida antes da injeção | Só quebra em partida em segundo plano | 3.3, M9 |
| F12 | Auxiliar antigo ainda no lugar tratado como defeito | Só aparece numa queda entre duas renomeações do banco | 1.4 |
| F13 | Banco danificado apagado pela própria conferência; a tentativa seguinte cria um vazio e passa | O apagamento está dentro da biblioteca | 1.6 |
| F14 | Hash da lista exigido depois de o banco novo ter sido aberto | O teste sem migração passa | 1.6 |
| F15 | Volta que confunde o auxiliar novo com o antigo, ou a pasta da pessoa com a do pacote | Só com `-wal` novo ou `SO_BANCO` | 5.1 |
| F16 | Queda repetida na abertura, sem nunca mostrar tela | Cada partida, sozinha, parece correta | 1.7 |
| F17 | Tarefa de geofence repetida horas depois | `retry` parece sempre seguro | 3.3 |
