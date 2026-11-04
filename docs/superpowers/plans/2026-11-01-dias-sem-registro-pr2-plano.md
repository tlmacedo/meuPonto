# Dias sem registro — PR 2: justificativas de dia, migração 76→77 e pendência

> **Para executores:** use `superpowers:subagent-driven-development`. Passos com checkbox (`- [ ]`).

**Objetivo:** o dono vê, na tela de Pendências, cada dia útil passado, depois da 1ª batida, sem ponto e sem ausência; justifica o dia (vale 0h) e pode desfazer. A justificativa mora numa tabela nova.

**Arquitetura:** tabela `justificativas_dia` (FK `empregos` com CASCADE, índice único `empregoId+data`) no molde de `documentos_ferias`. O `ValidarIntegridadeDiaUseCase` passa a produzir `FALTA_SEM_JUSTIFICATIVA` (agora `PENDENTE_JUSTIFICATIVA`) só quando recebe um contexto opcional (1ª batida + justificativa), então todos os chamadores atuais seguem iguais (default `null` = comportamento de hoje). `ListarPendenciasPontoUseCase` fornece o contexto. `ResolverInconsistenciaUseCase` grava/remove a justificativa quando o dia não tem ponto.

**Stack:** Kotlin, Room 77, Hilt, Compose, Robolectric (teste de migração), JUnit/MockK.

**Spec:** `docs/superpowers/specs/2026-11-01-dias-sem-registro-design.md` (decisões do dono + "Decisões minhas"). Predicado já pronto no PR 1: `ResumoDiaCompleto.isSemRegistroPassadoEmDiaUtil`.

## Global Constraints

- JDK 21; um Gradle por vez; `./gradlew :app:testDebugUnitTest`; `tools/check_tokens.sh`; `tools/check_tamanho_arquivos.sh` (`.kt` de `presentation/` ≤ 500 linhas e sem crescer arquivo da allowlist); pt-BR em código, KDoc, mensagens e testes; sem `Color(0x…)`/raios novos.
- Entidade nova exige: `MIGRATION_76_77` registrada em `MeuPontoDatabase.MIGRATIONS`, `version = 77`, `77.json` gerado pelo KSP e commitado (`app/schemas/br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase/77.json`), teste de migração JVM (padrão `Migration75To76Test`), tabela em `ImpressaoDigitalDadosBackup.TABELAS_INCLUIDAS`, campo na exportação LGPD com default `emptyList()`.
- SQL da migração idêntico ao que o Room gera (o teste `runMigrationsAndValidate` confere contra o `77.json`).
- Aparelho do dono = dados reais: **backup antes** (`tools/db_manage.sh backup`), instalar por cima (`adb install -r`), nunca desinstalar; confirmar `PRAGMA user_version` = 77 e contagens preservadas depois.
- Telas alteradas: validar a 360dp com fonte 2.0×. Datas de teste fixas e passadas.
- Sem notificação push nova. Home e marcador do Histórico **não** mudam neste PR (vão no PR 3).

## Review Focus (o que a spec não cita e o usuário sentiria)

1. **Nada antes da 1ª batida vira pendência** (o banco do dono vai de 2021 a 2025): dia ≤ 1ª batida e emprego sem nenhum ponto não geram pendência.
2. **Bater ponto ou registrar ausência** num dia pendente faz a pendência sumir; a justificativa fica guardada sem efeito.
3. **Justificativa em branco remove** a justificativa (é como se desfaz).
4. **Excluir o emprego** apaga as justificativas dele (CASCADE).
5. **Restaurar backup de versão 76** no app 77: tabela vazia, sem erro; e a tabela entra no backup/exportação.
6. **Dia futuro, hoje, feriado, férias, folga** nunca viram pendência (predicado do PR 1).

## Mapa de arquivos (caminhos relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`, testes em `app/src/test/java/br/com/tlmacedo/meuponto/`)

| Arquivo | Mudança |
| --- | --- |
| `data/local/database/entity/JustificativaDiaEntity.kt`, `dao/JustificativaDiaDao.kt`, `data/mapper/JustificativaDiaMapper.kt` | novos |
| `domain/model/pendencias/JustificativaDia.kt`, `ContextoDiaSemRegistro.kt` | novos |
| `domain/repository/JustificativaDiaRepository.kt`, `data/repository/JustificativaDiaRepositoryImpl.kt` | novos |
| `data/local/database/migration/MIGRATION_76_77.kt`, `MeuPontoDatabase.kt`, `di/DatabaseModule.kt`, `di/RepositoryModule.kt` | novo / alterados |
| `domain/usecase/backup/ImpressaoDigitalDadosBackup.kt`, `domain/usecase/privacidade/ExportarDadosUseCase.kt`, `domain/model/privacidade/ExportacaoDados.kt` | alterados |
| `domain/model/Inconsistencia.kt`, `domain/usecase/pendencias/ValidarIntegridadeDiaUseCase.kt`, `ListarPendenciasPontoUseCase.kt`, `ResolverInconsistenciaUseCase.kt` | alterados |
| `presentation/screen/pendencias/PendenciasScreen.kt` (+ ViewModel se preciso) | alterados |

---

### Task 1: camada de dados da justificativa de dia

**Files:** criar os 5 arquivos de dados/domínio acima e `MIGRATION_76_77.kt`; alterar `MeuPontoDatabase.kt` (entities, `version = 77`, `abstract fun justificativaDiaDao(): JustificativaDiaDao`, import e item em `MIGRATIONS`), `DatabaseModule.kt` (provide do Dao) e `RepositoryModule.kt` (bind); gerar e commitar `77.json` · Test: `data/local/database/migration/Migration76To77Test.kt`, `data/local/database/dao/JustificativaDiaDaoTest.kt` (padrão `DocumentoFeriasDaoTest`).

**Interfaces — Produces:**
- `JustificativaDiaEntity(id: Long = 0, empregoId: Long, data: LocalDate, motivo: String, criadoEm: LocalDateTime)`, tabela `justificativas_dia`, FK `empregoId → empregos.id` `ON DELETE CASCADE`, `Index(value = ["empregoId", "data"], unique = true)`.
- `JustificativaDiaDao`: `suspend fun salvar(e: JustificativaDiaEntity)` (`@Insert(onConflict = REPLACE)`), `suspend fun excluir(empregoId: Long, data: LocalDate)`, `suspend fun buscar(empregoId: Long, data: LocalDate): JustificativaDiaEntity?`, `suspend fun listarPorPeriodo(empregoId: Long, inicio: LocalDate, fim: LocalDate): List<JustificativaDiaEntity>`, `suspend fun listarTodas(): List<JustificativaDiaEntity>`.
- `JustificativaDia(empregoId: Long, data: LocalDate, motivo: String, criadoEm: LocalDateTime)` (domínio); `JustificativaDiaRepository`: `salvar(empregoId, data, motivo)`, `desfazer(empregoId, data)`, `buscar(empregoId, data): JustificativaDia?`, `listarPorPeriodo(empregoId, inicio, fim): List<JustificativaDia>`, `listarTodas(): List<JustificativaDia>`.
- `MIGRATION_76_77`: `CREATE TABLE IF NOT EXISTS \`justificativas_dia\` (\`id\` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, \`empregoId\` INTEGER NOT NULL, \`data\` TEXT NOT NULL, \`motivo\` TEXT NOT NULL, \`criadoEm\` TEXT NOT NULL, FOREIGN KEY(\`empregoId\`) REFERENCES \`empregos\`(\`id\`) ON UPDATE NO ACTION ON DELETE CASCADE)` + `CREATE UNIQUE INDEX IF NOT EXISTS \`index_justificativas_dia_empregoId_data\` ON \`justificativas_dia\` (\`empregoId\`, \`data\`)`.

- [ ] **Step 1 (testes que falham):** `Migration76To77Test`: cria banco v76 com um emprego e dados em `pontos`/`ausencias`, migra para 77 (`runMigrationsAndValidate`), confere as colunas (`PRAGMA table_info`), o índice único em `sqlite_master`, que as linhas antigas de `pontos` e `ausencias` ficaram idênticas (snapshot `SELECT *`), que inserir duas justificativas no mesmo `empregoId+data` falha e que `DELETE` do emprego (com `PRAGMA foreign_keys=ON`) apaga a justificativa. `JustificativaDiaDaoTest`: `salvar` substitui o motivo no mesmo dia, `excluir` remove, `listarPorPeriodo` respeita os limites e o emprego.
- [ ] **Step 2:** rodar `--tests '*Migration76To77Test' --tests '*JustificativaDiaDaoTest'` → falham (tabela inexistente).
- [ ] **Step 3:** implementar entidade, DAO, mapper, modelo, repositório (impl `@Singleton`, `@Inject constructor(dao)`), migração, `version = 77`, registros no database/DI; compilar para o KSP gerar `77.json` e commitá-lo.
- [ ] **Step 4:** os dois testes passam; `./gradlew :app:compileDebugKotlin` ok. **Step 5:** commit `feat(banco): tabela justificativas_dia e migração 76→77`.

### Task 2: backup e exportação LGPD

**Files:** alterar `ImpressaoDigitalDadosBackup.kt` (`"justificativas_dia"` em `TABELAS_INCLUIDAS`, ordem alfabética), `ExportacaoDados.kt` (`JustificativaDiaExportDto` + `toExportDto()` + campo `justificativasDia: List<JustificativaDiaExportDto> = emptyList()` em `ExportacaoDadosDto`), `ExportarDadosUseCase.kt` (injetar `JustificativaDiaRepository`, preencher com `listarTodas()`) · Test: `ImpressaoDigitalDadosBackupTest` (já cobre classificação), `ExportarDadosUseCaseTest`, e um teste de restauração de backup v76 em app 77 no molde de `BackupDocumentosFeriasTest`.

**Interfaces — Consumes:** `JustificativaDiaRepository.listarTodas()` (Task 1).

- [ ] **Step 1:** o teste de classificação de tabelas (`toda tabela do Room esta classificada…`) já falha após a Task 1 — confirme o RED. Escreva `ExportarDadosUseCaseTest`: a exportação inclui `justificativasDia` com motivo e data; um JSON antigo sem o campo ainda é lido (default vazio). Escreva o teste de restauração: backup de banco v76 (sem a tabela) é importado, o app abre em 77 com `justificativas_dia` vazia e dados antigos intactos.
- [ ] **Step 2:** rodar `--tests '*ImpressaoDigitalDadosBackupTest' --tests '*ExportarDadosUseCaseTest' --tests '*BackupJustificativasDiaTest'` → falham.
- [ ] **Step 3:** implementar a classificação, o DTO/campo, a injeção e o preenchimento. **Step 4:** passam. **Step 5:** commit `feat(backup): justificativas de dia entram no backup e na exportação LGPD`.

### Task 3: a pendência "dia sem registro" no domínio

**Files:** alterar `Inconsistencia.kt` (`FALTA_SEM_JUSTIFICATIVA`: `severidade = Severidade.PENDENTE_JUSTIFICATIVA`, descrição `"Dia útil sem registro"`), `ValidarIntegridadeDiaUseCase.kt`, `ListarPendenciasPontoUseCase.kt` (+ `JustificativaDiaRepository` e `PontoRepository.buscarPrimeiraData` no construtor); criar `domain/model/pendencias/ContextoDiaSemRegistro.kt` · Test: `ValidarIntegridadeDiaUseCaseTest`, `ListarPendenciasPontoUseCaseTest` (criar se não existir).

**Interfaces — Produces:**
- `data class ContextoDiaSemRegistro(val primeiraBatida: LocalDate?, val justificativa: JustificativaDia?)`.
- `ValidarIntegridadeDiaUseCase.invoke(resumo: ResumoDiaCompleto, configuracaoEmprego: ConfiguracaoEmprego?, pontosAnteriores: List<Ponto>, contextoSemRegistro: ContextoDiaSemRegistro? = null): PendenciaDia?` — **default null preserva o comportamento atual** de todos os chamadores. Com contexto não nulo e `resumo.isSemRegistroPassadoEmDiaUtil`, `contexto.primeiraBatida != null` e `resumo.data > contexto.primeiraBatida`: devolve `PendenciaDia(data = resumo.data, inconsistencias = [InconsistenciaDetectada de FALTA_SEM_JUSTIFICATIVA], quantidadePontos = 0, temJustificativa = contexto.justificativa != null, justificativa = contexto.justificativa?.motivo, isHoje = false)`; caso contrário, o comportamento de hoje.
- A sobrecarga `invoke(empregoId, data)` busca a 1ª data (`pontoRepository.buscarPrimeiraData`) e a justificativa (`justificativaDiaRepository.buscar`) e monta o contexto.

**Consumes:** `ResumoDiaCompleto.isSemRegistroPassadoEmDiaUtil` (PR 1), `JustificativaDiaRepository` (Task 1).

- [ ] **Step 1 (testes que falham):** em `ValidarIntegridadeDiaUseCaseTest`: dia útil passado sem ponto **depois** da 1ª batida e sem justificativa → pendência `PENDENTE_JUSTIFICATIVA` com `quantidadePontos == 0`; **na** 1ª batida e **antes** dela → `null`; `primeiraBatida == null` → `null`; com justificativa → `temJustificativa`, status `INFO`; futuro, hoje, feriado, férias, folga e dia com ausência → `null`; sem contexto (default) → `null` como hoje. Em `ListarPendenciasPontoUseCaseTest`: um mês com 3 dias úteis sem registro (1 justificado) depois da 1ª batida lista 2 pendentes e 1 informativo; mês inteiro antes da 1ª batida lista nada; **busca a 1ª data uma única vez**, fora do laço (verificar com MockK `coVerify(exactly = 1)`), e as justificativas do mês em **uma** chamada `listarPorPeriodo`.
- [ ] **Step 2:** rodar `--tests '*ValidarIntegridadeDiaUseCaseTest' --tests '*ListarPendenciasPontoUseCaseTest'` → falham.
- [ ] **Step 3:** implementar a severidade, o contexto, o ramo no `validar(...)` (antes do `return null` de dia sem ponto) e o carregamento da 1ª data/justificativas no `ListarPendenciasPontoUseCase` (`invoke` e `invokeComPrecarregados`). Não alterar os demais chamadores.
- [ ] **Step 4:** passam; `HomeViewModelTest`, `HistoryViewModel*Test`, `MontarDiasHistoricoUseCaseTest` seguem verdes sem edição (default null). **Step 5:** commit `feat(pendencias): dia útil sem registro vira pendência depois da 1ª batida`.

### Task 4: justificar e desfazer um dia sem ponto

**Files:** alterar `ResolverInconsistenciaUseCase.kt` (+ `JustificativaDiaRepository` no construtor) · Test: `ResolverInconsistenciaUseCaseTest`.

**Interfaces:** `invoke(empregoId: Long, data: LocalDate, justificativa: String?): Resultado` mantém a assinatura. Com pontos no dia: comportamento atual. **Sem pontos**: texto não vazio (após `trim`) → `justificativaDiaRepository.salvar(empregoId, data, texto)` e `Sucesso(1)`; texto nulo ou em branco → `desfazer(empregoId, data)` e `Sucesso(0)`.

- [ ] **Step 1:** testes: sem pontos + texto → salva (e substitui um anterior); sem pontos + branco → desfaz; com pontos → atualiza os pontos e **não** toca na tabela nova; falha do repositório vira `Resultado.Erro` com mensagem em pt-BR.
- [ ] **Step 2:** rodar `--tests '*ResolverInconsistenciaUseCaseTest'` → falham. **Step 3:** implementar. **Step 4:** passam (o teste antigo "sem pontos devolve Sucesso(0)" passa a afirmar a regra nova para texto em branco). **Step 5:** commit `feat(pendencias): justificar ou desfazer dia sem ponto`.

### Task 5: tela de Pendências para dias sem ponto

**Files:** alterar `presentation/screen/pendencias/PendenciasScreen.kt` (e `PendenciasViewModel.kt` só se preciso) · Test: `PendenciasViewModelTest` e teste de tela existente do padrão do arquivo.

**Comportamento:** o `PendenciaCard` de um dia com `quantidadePontos == 0` mostra "Sem registro neste dia" (em vez de contagem de pontos) e a ação "Justificar"/"Editar" já existente; o bottom sheet aceita texto em branco para **remover** a justificativa (rótulo "Remover justificativa" quando já houver uma). Tudo por tokens do tema, textos em pt-BR, validar a 360dp com fonte 2.0× (sem texto cortado nem botão quebrando no meio da palavra).

- [ ] **Step 1:** testes: o ViewModel com um dia sem ponto pendente expõe o card; `ConfirmarJustificativa` com texto chama o caso de uso e recarrega; texto em branco remove. **Step 2:** rodar → falham. **Step 3:** implementar o texto do card e o rótulo/ação de remover. **Step 4:** passam; `tools/check_tokens.sh` e `tools/check_tamanho_arquivos.sh` OK (se `PendenciasScreen.kt` passar de 500 linhas ou crescer na allowlist, extrair o card para um arquivo novo no mesmo pacote). **Step 5:** commit `feat(pendencias): tela lista e justifica dias sem registro`.

### Task 6: portão do PR 2, ensaio da migração e aparelho

- [ ] **Step 1:** `./gradlew :app:testDebugUnitTest` (esperado: só as 2 falhas conhecidas de `HistoryViewModelJanelaTest` enquanto a #103 não for resolvida), `lintDebug` sem erros novos, `check_tokens.sh`, `check_tamanho_arquivos.sh`; `git status` sem `77.json` ausente.
- [ ] **Step 2:** revisão: `/code-review:code-review` e `/pr-review-toolkit:review-pr` (mexe em banco, backup e cálculo de pendência); corrigir Critical/Important.
- [ ] **Step 3 (aparelho `RXGL20862QW`):** `tools/db_manage.sh backup`; guardar contagens (`pontos`, `ausencias`, `empregos`) lendo o `.db` do backup com `sqlite3`; `adb install -r`; abrir o app (migra 76→77); puxar o banco do app (`adb exec-out run-as br.com.tlmacedo.meuponto.debug cat databases/meuponto.db > …`) e conferir com `sqlite3`: `PRAGMA user_version` = 77, tabela `justificativas_dia` existe e vazia, **mesmas contagens**; na tela de Pendências: dias de 2021–ago/2025 não aparecem e os úteis sem registro depois de 11/08/2025 aparecem; justificar um dia e ver `INFO`; desfazer; conferir que o Banco da Home e o saldo do Histórico não mudam.
- [ ] **Step 4:** abrir o PR ("Parte de #98"), mesclar, voltar à master, `git pull`, apagar a branch; registrar no `PLANEJAMENTO.md`.

---

## PR 3 — Lote e aviso (detalhar ao iniciar)

`ResolverDiasEmLoteUseCase` (justificar com motivo ou criar uma ausência do intervalo; pula dias não elegíveis e informa aplicados/pulados; desfazer), seletor de período e diálogo na tela de Pendências (`TelaAdaptativa`, 360dp/2.0×), aviso discreto na Home e **marcador do Histórico** para dias pendentes (movido do PR 2: nesta rodada só a tela de Pendências muda), sem push. Critérios: 14 dias úteis resolvem em um toque; `Closes #98`; seguir para #99.

## Auto-revisão

- **Cobertura da spec (PR 2):** tabela e migração (T1), backup/LGPD (T2), 1ª batida + inconsistência + severidade pendente (T3), justificar um dia e desfazer (T4), Pendências cobrindo dias sem ponto (T5), ensaio com dados reais (T6).
- **Desvio:** o marcador do Histórico e a Home ficam no PR 3 (a spec os listava sob "avisa em Pendências, Histórico, Home"); motivo: o validador só devolve a nova pendência a quem passar o contexto, e ligar Home/Histórico exige revisar 4 consumidores sensíveis a volume (`HomeDaySearchViewModel` varre desde a admissão).
- **Tipos consistentes:** `ContextoDiaSemRegistro` e `JustificativaDiaRepository` definidos em T1/T3 e usados em T3 e T4; `isSemRegistroPassadoEmDiaUtil` vem do PR 1.
- **Proporção:** 6 tarefas; a maior parte do texto são assinaturas e testes.
