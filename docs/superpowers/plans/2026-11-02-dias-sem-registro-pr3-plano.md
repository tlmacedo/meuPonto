# Dias sem registro — PR 3: lote, aviso na Home e marcador do Histórico

> **Para executores:** use `superpowers:subagent-driven-development` (recomendado) ou `superpowers:executing-plans`. Passos com checkbox (`- [ ]`).

**Objetivo:** o dono resolve vários dias sem registro de uma vez (justificar com um motivo ou registrar uma ausência do trecho), vê um aviso discreto na Home e um marcador nos dias pendentes do Histórico. Sem push, sem mudar saldo nem banco de horas.

**Arquitetura:** a elegibilidade de um dia vem de `ListarPendenciasPontoUseCase` (já aplica feriado, férias, jornada, 1ª batida e justificativa). Um caso de uso novo, `ResolverDiasEmLoteUseCase`, aplica a ação em cada dia elegível, informa aplicados/pulados e sabe desfazer. O Histórico passa a entregar o `ContextoDiaSemRegistro` ao validador (o marcador `temMarcaDePendencia` já reconhece `PENDENTE_JUSTIFICATIVA`). A Home troca N cartões por um aviso agregado. Sem tabela nova, sem migração.

**Stack:** Kotlin, Hilt, Compose, JUnit/MockK.

**Spec:** `docs/superpowers/specs/2026-11-01-dias-sem-registro-design.md` (regra 9 e "Decisões minhas" 7). PR 1 (#108) e PR 2 (#109) já estão na master.

## Global Constraints

- JDK 21; **um Gradle por vez** (conferir `ps aux | grep GradleWrapperMain` antes); `./gradlew :app:testDebugUnitTest --tests '…'` durante a tarefa; suíte completa só na Task 5 (esperado: só as 2 falhas conhecidas de `HistoryViewModelJanelaTest`, #103). Rodar a suíte completa em segundo plano (leva ~28 min).
- pt-BR em código, KDoc, mensagens e testes; tom sério. Datas de teste fixas e passadas.
- Sem `Color(0x…)`/raios novos (`tools/check_tokens.sh`); `.kt` de `presentation/` ≤ 500 linhas e arquivo da allowlist não cresce (`tools/check_tamanho_arquivos.sh`). **`PendenciasScreen.kt` tem 494 linhas (sobram 6); `HomeUiState.kt` (1000) e `HomeScreen.kt` (991) estão na allowlist e não podem crescer**: o código novo vai em arquivos novos.
- Telas alteradas validadas a 360dp com fonte 2.0×. Sem notificação push.
- Saldo, banco de horas, ciclos e Histórico (valores) **não mudam**. Justificar vale 0h.
- Aparelho do dono = dados reais: backup antes, `adb install -r`, nunca desinstalar.

## Rulings do plano (a spec deixa em aberto; conferir)

1. **Ausência de lote = `TipoAusencia.Falta.Justificada`** criada por `Ausencia.criarFaltaJustificada(empregoId, dataInicio, dataFim, motivo)` e `CriarAusenciaUseCase(ausencia)`. Custo se errado: o tipo exige documento no formulário (`AusenciaRegras`); se `CriarAusenciaUseCase` também exigir, o implementador para e reporta (BLOCKED).
2. **Uma ausência por trecho, não por intervalo inteiro:** uma ausência cobrindo dias com ponto bloquearia o registro de ponto. Trecho = dias elegíveis consecutivos; um intervalo só de sábado/domingo entre dois elegíveis não quebra o trecho. Custo se errado: mais ausências do que a spec ("uma por intervalo") previa.
3. **Pulados** são contados (`Int`); só os aplicados voltam em lista (para desfazer). Trecho recusado por sobreposição conta como pulado.
4. **Desfazer** vale só para o último lote, guardado em memória no ViewModel (snackbar com ação "Desfazer"); fechar a tela perde a ação (o desfazer individual de justificativa já existe no sheet).
5. **Home:** o aviso agregado substitui os cartões individuais de `FALTA_SEM_JUSTIFICATIVA` (hoje cada dia gera um cartão via `inconsistenciasHome`).

## Review Focus

1. Lote não pode **tocar dia com ponto, ausência, feriado, férias, folga, hoje, futuro ou anterior à 1ª batida** (só os que `ListarPendenciasPontoUseCase` devolve como `FALTA_SEM_JUSTIFICATIVA` sem justificativa).
2. **Motivo em branco** no lote é recusado (não apaga nem grava).
3. **Intervalo invertido** ou todo inelegível → `aplicados` vazio, sem erro e sem escrita.
4. **Desfazer** de ausência remove só as ausências criadas pelo lote; de justificativa remove só as linhas do lote.
5. **Home e Histórico: valores de saldo/banco idênticos** antes e depois (o aviso e o marcador não mudam cálculo).
6. Histórico: **uma** consulta da 1ª batida e **uma** das justificativas do período por montagem (sem N+1).

## Mapa de arquivos (caminhos relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`; testes em `app/src/test/java/br/com/tlmacedo/meuponto/`)

| Arquivo | Mudança |
| --- | --- |
| `domain/usecase/pendencias/ResolverDiasEmLoteUseCase.kt` | novo (+ `ResultadoLote`, `ModoLote` no mesmo arquivo) |
| `presentation/screen/history/MontarDiasHistoricoUseCase.kt` | recebe `PontoRepository` e `JustificativaDiaRepository`; monta o contexto |
| `presentation/screen/home/HomeAvisoDiasSemRegistro.kt` | novo (composable + extensão de contagem) |
| `presentation/screen/home/HomeUiState.kt`, `HomeListaDoDia.kt` | filtro do getter `inconsistenciasHome` (mesmo nº de linhas) e uso do aviso |
| `presentation/screen/pendencias/LoteBottomSheet.kt`, `PendenciasLoteAcoes.kt` | novos |
| `presentation/screen/pendencias/PendenciasUiState.kt`, `PendenciasViewModel.kt`, `PendenciasScreen.kt` | estado/eventos de lote; ≤ 6 linhas na tela |

---

### Task 1: `ResolverDiasEmLoteUseCase`

**Files:** criar `domain/usecase/pendencias/ResolverDiasEmLoteUseCase.kt` · Test: `domain/usecase/pendencias/ResolverDiasEmLoteUseCaseTest.kt`.

**Interfaces — Produces:**
- `enum class ModoLote { JUSTIFICATIVA, AUSENCIA }`
- `data class ResultadoLote(val modo: ModoLote, val aplicados: List<LocalDate>, val pulados: Int, val ausenciasCriadas: List<Long>, val erro: String? = null)`
- `class ResolverDiasEmLoteUseCase @Inject constructor(listarPendencias: ListarPendenciasPontoUseCase, justificativaRepository: JustificativaDiaRepository, criarAusencia: CriarAusenciaUseCase, ausenciaRepository: AusenciaRepository)` com:
  - `suspend fun justificar(empregoId: Long, inicio: LocalDate, fim: LocalDate, motivo: String): ResultadoLote`
  - `suspend fun registrarAusencia(empregoId: Long, inicio: LocalDate, fim: LocalDate, motivo: String): ResultadoLote`
  - `suspend fun desfazer(empregoId: Long, resultado: ResultadoLote)`

**Consumes:** `ListarPendenciasPontoUseCase.invoke(empregoId, inicio, fim): ResultadoPendencias` (elegíveis = `pendentes` com `Inconsistencia.FALTA_SEM_JUSTIFICATIVA` e `!temJustificativa`), `JustificativaDiaRepository.salvar/desfazer`, `Ausencia.criarFaltaJustificada`, `CriarAusenciaUseCase.invoke(ausencia): ResultadoCriarAusencia` (`Sucesso(ausencia)`/`Erro(mensagem)`), `AusenciaRepository.excluirPorId`.

Regras: motivo com `trim()` em branco → `ResultadoLote(…, aplicados = emptyList(), erro = "Informe o motivo para justificar os dias.")`, sem tocar nada. `pulados` = dias do intervalo − aplicados. Trechos conforme o Ruling 2; trecho que `CriarAusenciaUseCase` recusar soma seus dias a `pulados` e não aborta os demais. Intervalo invertido (`fim < inicio`) → vazio, sem erro.

- [ ] **Step 1 (testes que falham):** `justificar` grava uma linha por dia elegível e devolve `aplicados`/`pulados` corretos num intervalo de 10 dias com fim de semana e um feriado; motivo em branco → `erro` e nenhum `salvar`; intervalo invertido → vazio; dia com ponto/futuro/hoje (que o listar não devolve) nunca é gravado (`coVerify(exactly = 0)`); `registrarAusencia` cria **uma** ausência `Falta.Justificada` para segunda–sexta consecutivos, **uma** atravessando o fim de semana (sex+seg) e **duas** quando há um dia com ponto no meio; trecho recusado conta como pulado; `desfazer` com `JUSTIFICATIVA` chama `desfazer(empregoId, data)` só nas datas aplicadas, com `AUSENCIA` chama `excluirPorId` só nos ids criados.
- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest --tests '*ResolverDiasEmLoteUseCaseTest'` → falha (classe inexistente).
- [ ] **Step 3:** implementar. Antes de codar, confirmar que `CriarAusenciaUseCase(ausencia)` aceita `Falta.Justificada` sem documento; se não aceitar, parar (BLOCKED, Ruling 1).
- [ ] **Step 4:** testes passam; `tools/check_tamanho_arquivos.sh` ok. **Step 5:** commit `feat(pendencias): resolver dias sem registro em lote`.

### Task 2: marcador no Histórico

**Files:** alterar `presentation/screen/history/MontarDiasHistoricoUseCase.kt` · Test: `MontarDiasHistoricoUseCaseTest` (estender).

**Interfaces:** o construtor ganha `pontoRepository: PontoRepository` e `justificativaDiaRepository: JustificativaDiaRepository`. Ao montar o período de um emprego: `buscarPrimeiraData(empregoId)` **uma vez** e `justificativaDiaRepository.listarPorPeriodo(empregoId, inicio, fim)` **uma vez**; para cada dia chama `validarIntegridadeDiaUseCase.invokeComContexto(...)` (ou a sobrecarga de `resumo` com `contextoSemRegistro = ContextoDiaSemRegistro(primeiraBatida, justificativaDoDia)`, a que já existir no validador) — o que preservar o resto do comportamento.

- [ ] **Step 1 (testes):** dia útil passado sem registro depois da 1ª batida e sem justificativa → `InfoDiaHistorico.pendenciaDia` não nulo e `temMarcaDePendencia()` verdadeiro; justificado → marca como informativo conforme `status`; antes da 1ª batida e sem batida alguma → sem marca; `saldoDiaMinutos` do dia continua 0 e os demais valores do mês idênticos ao caso sem contexto; `coVerify(exactly = 1)` para `buscarPrimeiraData` e para `listarPorPeriodo`. Atualizar construtores nos testes que instanciam `MontarDiasHistoricoUseCase`.
- [ ] **Step 2:** rodar `--tests '*MontarDiasHistoricoUseCaseTest' --tests 'HistoryViewModel*'` → falham. **Step 3:** implementar. **Step 4:** passam (exceto as 2 falhas conhecidas de `HistoryViewModelJanelaTest`). **Step 5:** commit `feat(historico): dias sem registro ganham marcador de pendência`.

### Task 3: aviso agregado na Home

**Files:** criar `presentation/screen/home/HomeAvisoDiasSemRegistro.kt`; alterar `HomeUiState.kt` (só o filtro do getter `inconsistenciasHome`, sem aumentar linhas) e `HomeListaDoDia.kt` · Test: `HomeUiStateTest` ou equivalente existente para a contagem.

**Interfaces — Produces:** `val HomeUiState.diasSemRegistro: List<PendenciaDia>` (extensão no arquivo novo: de `pendenciasGerais`, `FALTA_SEM_JUSTIFICATIVA`, `!temJustificativa`, `data` ≤ ontem) e `@Composable fun AvisoDiasSemRegistro(quantidade: Int, onVerPendencias: () -> Unit, modifier: Modifier = Modifier)` — um cartão discreto: "N dias úteis sem registro" + ação "Resolver", por tokens do tema, sem texto cortado a 360dp/2.0×. O getter `inconsistenciasHome` passa a excluir `FALTA_SEM_JUSTIFICATIVA` (Ruling 5).

- [ ] **Step 1 (testes):** extensão conta só pendentes sem justificativa e ≤ ontem; `inconsistenciasHome` não lista mais `FALTA_SEM_JUSTIFICATIVA` e continua listando as outras inconsistências como antes; com 0 dias o aviso não aparece (verificar pela contagem usada no `if` de `HomeListaDoDia`).
- [ ] **Step 2:** rodar → falham. **Step 3:** implementar; `HomeListaDoDia.kt` (414 linhas) chama o aviso acima dos cartões de inconsistência e usa `onNavigateToPendencias`. **Step 4:** passam; `HomeViewModelTest` e `HomeViewModelCargaDoDia*Test` seguem verdes; `check_tamanho_arquivos.sh` ok. **Step 5:** commit `feat(home): aviso discreto de dias úteis sem registro`.

### Task 4: lote na tela de Pendências

**Files:** criar `presentation/screen/pendencias/LoteBottomSheet.kt`, `PendenciasLoteAcoes.kt`; alterar `PendenciasUiState.kt`, `PendenciasViewModel.kt` e `PendenciasScreen.kt` (**≤ 6 linhas** a mais) · Test: `PendenciasViewModelTest` (estender).

**Interfaces:** `PendenciasUiState` ganha `lote: LoteState? = null`, `ultimoLote: ResultadoLote? = null`, `isAplicandoLote: Boolean = false`; `LoteState(inicio: LocalDate?, fim: LocalDate?, motivo: String, modo: ModoLote)`. Eventos novos em `PendenciasEvent`: `AbrirLote`, `FecharLote`, `AlterarPeriodoLote(inicio, fim)`, `AlterarMotivoLote(texto)`, `AlterarModoLote(modo)`, `ConfirmarLote`, `DesfazerLote`. O ViewModel injeta `ResolverDiasEmLoteUseCase`; ao confirmar chama `justificar`/`registrarAusencia`, mostra "N dias resolvidos, M pulados" (ou `erro`), recarrega a lista e guarda `ultimoLote` para o snackbar "Desfazer". O sheet usa `DateRangePickerModal` (já público em `settings.comprovantes`) para o período e o padrão do `JustificativaBottomSheet` (botões que quebram só entre espaços, `maxLines = 2`). `LoteBottomSheet.kt` expõe um composable `PendenciasLoteHost(state, onEvent)` que a tela chama em uma linha, e `PendenciasLoteAcoes.kt` o botão "Resolver em lote".

- [ ] **Step 1 (testes de ViewModel):** abrir/fechar; confirmar com motivo → chama `justificar` com o período e recarrega, mensagem de sucesso com aplicados/pulados; modo `AUSENCIA` chama `registrarAusencia`; motivo em branco → mensagem de erro e nada gravado; `DesfazerLote` chama `desfazer` com o último resultado e limpa `ultimoLote`; sem período escolhido, confirmar não faz nada.
- [ ] **Step 2:** rodar `--tests '*PendenciasViewModelTest'` → falha. **Step 3:** implementar; botão "Resolver em lote" visível só quando há pendente sem justificativa no mês. **Step 4:** passam; `compileDebugKotlin`, `check_tokens.sh`, `check_tamanho_arquivos.sh` ok; `PendenciasScreen.kt` ≤ 500. **Step 5:** commit `feat(pendencias): resolver dias sem registro em lote na tela`.

### Task 5: portão do PR 3 e aparelho

- [ ] **Step 1:** suíte completa em segundo plano (`:app:testDebugUnitTest :app:lintDebug --continue`), `check_tokens.sh`, `check_tamanho_arquivos.sh` (esperado: só as 2 falhas conhecidas).
- [ ] **Step 2:** `/code-review:code-review` e `/pr-review-toolkit:review-pr` (tocam Histórico e Home); corrigir Critical/Important numa rodada única.
- [ ] **Step 3 (aparelho `RXGL20862QW`, se conectado):** backup, `adb install -r`, abrir Pendências, Home, Histórico (nada de novo deve aparecer, pois os dados reais não têm dia sem registro depois de 11/08/2025 — registrar isso); validar 360dp/2.0× o sheet de lote, o aviso da Home e o marcador, no emulador ou aparelho com dados fictícios, **nunca** no banco real.
- [ ] **Step 4:** abrir o PR ("Closes #98"), mesclar quando verde e validado; voltar à master, `git pull`, apagar a branch; registrar no `PLANEJAMENTO.md` e seguir para #99.

## Auto-revisão

- **Cobertura da spec (regra 9, decisões 7):** lote justificar/ausência com pulados e desfazer (T1, T4), seletor de período (T4), aviso na Home (T3), marcador do Histórico (T2), sem push.
- **Tipos consistentes:** `ResultadoLote`/`ModoLote` definidos em T1 e usados em T4; `ContextoDiaSemRegistro` vem do PR 2 e é usado em T2.
- **Desvio da spec:** "uma ausência por intervalo" vira "uma por trecho" (Ruling 2).
- **Proporção:** 5 tarefas; texto = assinaturas e testes.
