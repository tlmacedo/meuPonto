# Regra de dias sem registro — plano de implementação

> **Para executores:** use `superpowers:subagent-driven-development` (recomendado) ou `superpowers:executing-plans`. Os passos usam checkbox (`- [ ]`).

**Objetivo:** dia sem ponto e sem ausência deixa de valer −jornada em qualquer tela ou relatório; vira "sem registro" neutro e, no PR 2, uma pendência que o usuário resolve (bater ponto, ausência ou justificar, 0h).

**Arquitetura:** o saldo do dia nasce em `ResumoDiaCompleto.saldoDiaMinutos` (domínio), lido por Histórico, relatórios, gráficos e PDFs. Neutralizamos **ali**, uma vez, e o `CalcularBancoHorasUseCase` (que já ignora esses dias pelo portão `deveContabilizarSaldo`) fica intocado. PR 2 acrescenta tabela de justificativas e a inconsistência; PR 3, o lote.

**Stack:** Kotlin, Room (PR 2), Hilt, Compose, JUnit/MockK na JVM, Roborazzi só se o visual mudar.

**Spec:** `docs/superpowers/specs/2026-11-01-dias-sem-registro-design.md` (decisões do dono + "Decisões minhas").

## Global Constraints

- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`; suíte `./gradlew :app:testDebugUnitTest` com 0 falhas (exceção conhecida: `ValidarIntegridadeDiaUseCaseTest` perto da meia-noite).
- Comentários, KDoc e mensagens em **pt-BR**; tom sério. Nomes de domínio em português.
- Sem `Color(0x…)` nem `RoundedCornerShape(N.dp)` novos (`tools/check_tokens.sh`); `.kt` de `presentation/` ≤ 500 linhas e sem crescer arquivo da allowlist (`tools/check_tamanho_arquivos.sh`).
- Telas alteradas validadas a **360dp com fonte 2.0×**.
- Toda mudança de entidade (PR 2): `MIGRATION_76_77`, registro em `MeuPontoDatabase`, `77.json`, teste de migração JVM (padrão `Migration75To76Test`), tabela classificada no backup e na exportação LGPD.
- Aparelho do dono = dados reais: backup antes (`tools/db_manage.sh backup`), instalar por cima (`adb install -r`), nunca desinstalar; conferir `PRAGMA user_version`.
- Datas de teste **fixas e passadas** (nunca `LocalDate.now()` como data do dia sob teste, exceto o teste de "hoje" que já existe).
- Um PR por vez; cada PR deixa a master funcionando; revisão proporcional ao risco (PR de cálculo: `/code-review` + `/pr-review-toolkit:review-pr`).

## Desvios da spec (conferir)

1. **1ª batida não entra no PR 1.** Antes e depois dela o saldo é 0h; a data só decide "pendência" (PR 2). Evita código sem efeito agora.
2. **`CalcularSaldoDiaUseCase` fica de fora do PR 1.** Ele não conhece ausências e serve ao saldo **semanal** (esperado × trabalhado: Widget, `ListarEmpregosUseCase`, `AlertaJornadaESaldoWorker`). Neutralizá-lo sem ausências quebraria falta injustificada na semana. Registrar como pendência na issue #104. (A spec previa fazê-lo delegar a `isDiaUtil`.)

## Review Focus

Falhas que a spec não cita e que um usuário sentiria, da mais provável:
1. Dia com **só Declaração/Abono e sem ponto**: continua valendo abono − jornada (o banco já o soma); não pode ficar "neutro".
2. **Feriado sem ponto**: saldo 0 e **não** aparece como "sem registro em dia útil".
3. **Falta injustificada** e **CompensacaoBanco** sem ponto continuam −jornada.
4. **Hoje sem ponto** continua 0 (teste existente não pode regredir).
5. **Dia futuro sem registro**: saldo 0 (hoje devolve −jornada e cada chamador filtra por conta própria).

## Mapa de arquivos (PR 1)

| Arquivo | Mudança |
| --- | --- |
| `app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt` | `ResumoDiaCompleto`: `isSemRegistro`, `isSemRegistroEmDiaUtil`; `saldoDiaMinutos` neutro |
| `app/src/main/java/br/com/tlmacedo/meuponto/domain/model/ResumoDia.kt` | legado: dia normal sem ponto → saldo 0 |
| `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryPainelDia.kt` | painel de dia passado sem registro não mostra "Saldo do dia" |
| `…/domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt`, `…/ExportarRelatorioCsvUseCase.kt` | texto "Sem registro" com 0h |
| Testes: `ObterResumoDiaCompletoUseCaseTest`, `ResumoDiaTest` (criar se não existir), `MontarDiasHistoricoUseCaseTest`, `HistoryPainelDiaTest`, `ExportarRelatorioCsvUseCaseTest` | caracterização + regra nova |

---

## PR 1 — Saldo neutro e fonte única (sem banco de dados)

Branch: `fix/dias-sem-registro-saldo-neutro`.

### Task 1: `ResumoDiaCompleto` neutraliza o dia sem registro

**Files:**
- Modify: `domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt` (`ResumoDiaCompleto`, ≈ linhas 116-149)
- Test: `app/src/test/java/br/com/tlmacedo/meuponto/domain/usecase/ponto/ObterResumoDiaCompletoUseCaseTest.kt`

**Interfaces:**
- Produces: `val ResumoDiaCompleto.isSemRegistro: Boolean` (= `pontos.isEmpty() && ausencias.isEmpty()`); `val ResumoDiaCompleto.isSemRegistroEmDiaUtil: Boolean` (= `isSemRegistro && isDiaUtil`). `saldoDiaMinutos` devolve 0 quando `isSemRegistro`.

- [ ] **Step 1: testes que falham** (no arquivo existente; para `isDiaUtil` verdadeiro use o helper `contextoJornada()` do próprio teste, pois `invocar()` sem contexto deixa `horarioDiaSemana` nulo):
  - Renomear `dia normal sem registro deve ter saldo negativo e sem ponto` para `dia util passado sem registro tem saldo zero e e sem registro`: `assertEquals(0, resultado.saldoDiaMinutos)`, `assertTrue(resultado.isSemRegistro)`, `assertFalse(resultado.temPontos)`; atualizar o comentário que cita "saldo aritmético".
  - `dia util passado sem registro com contexto de jornada e sem registro em dia util`: `isSemRegistroEmDiaUtil == true`.
  - `dia futuro sem registro tem saldo zero` (data fixa futura, ex.: `LocalDate.now().plusDays(30)`).
  - `feriado sem ponto nao e sem registro em dia util`: saldo 0, `isSemRegistroEmDiaUtil == false` (usar o fixture de feriado do teste existente `feriado sem ponto deve ter jornada zero e saldo zero`).
  - `declaracao sem ponto nao e dia sem registro`: `isSemRegistro == false` e saldo = abono − jornada (valor do fixture de Declaração já usado nos testes de abono).
  - Manter intactos: `dia atual sem registro nao deve gerar saldo negativo`, `FaltaInjustificada sem ponto deve debitar jornada completa`, `CompensacaoBanco sem ponto deve debitar jornada completa no saldo`.
- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest --tests '*ObterResumoDiaCompletoUseCaseTest'` → falham os testes novos/renomeado (saldo −480 e propriedades inexistentes).
- [ ] **Step 3:** implementar as duas propriedades e trocar o `if (isHojeSemPontoRegistrado) return 0` por `if (isSemRegistro) return 0` (o caso "hoje" fica coberto); atualizar o KDoc da regra de produto (pt-BR): "dia sem ponto e sem ausência não gera horas nem falta automática; o app o trata como inconsistência a resolver (PR 2)". Manter `isHojeSemPontoRegistrado` (outros usos).
- [ ] **Step 4:** mesmo comando → todos passam.
- [ ] **Step 5:** commit `fix(saldo): dia sem ponto e sem ausência não gera saldo negativo` (inclui `Co-Authored-By`).

### Task 2: `ResumoDia` legado coerente

**Files:** Modify `domain/model/ResumoDia.kt` (`saldoDiaMinutos`, ≈ linhas 187-201) · Test `app/src/test/java/br/com/tlmacedo/meuponto/domain/model/ResumoDiaTest.kt` (criar se não existir; senão acrescentar).

**Interfaces:** Consumes `ResumoDia.isNormal`, `possuiAlgumPonto`.

- [ ] **Step 1:** teste `dia normal sem ponto tem saldo zero` (`isNormal`, nenhum ponto → `saldoDiaMinutos == 0` e `status == StatusDiaResumo.SEM_REGISTRO`) e `dia normal com ponto parcial continua negativo` (regressão).
- [ ] **Step 2:** rodar `--tests '*ResumoDiaTest'` → o primeiro falha (hoje −jornada).
- [ ] **Step 3:** em `saldoDiaMinutos`, acrescentar o ramo `isNormal && !possuiAlgumPonto -> 0` antes do `else`, alinhado ao `status`.
- [ ] **Step 4:** rodar de novo → passa. **Step 5:** commit `fix(saldo): ResumoDia legado também zera dia normal sem ponto`.

### Task 3: paridade Histórico × banco (caracterização)

**Files:** Test `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/MontarDiasHistoricoUseCaseTest.kt` (seguir os fixtures já usados no arquivo). Sem mudança de produção prevista.

- [ ] **Step 1:** teste `dias uteis sem registro nao alteram o saldo acumulado`: período de 7 dias úteis consecutivos passados, só 2 com ponto (saldo do dia conhecido), saldo inicial X; assertar `saldosAcumulados` do último dia == X + soma dos saldos dos 2 dias com ponto (nenhum −jornada dos 5 dias vazios).
- [ ] **Step 2:** rodar `--tests '*MontarDiasHistoricoUseCaseTest'`. Espera-se **passar** após as Tasks 1-2 (se falhar, o Histórico soma por outro caminho: corrigir na origem, não no teste).
- [ ] **Step 3:** teste espelho em `CalcularBancoHorasUseCaseTest` já existe (`dia util sem ponto nao debita`, linha ≈ 298): conferir que continua passando sem alteração. **Step 4:** commit `test(historico): saldo acumulado ignora dias sem registro`.

### Task 4: painel do dia no Histórico

**Files:** Modify `presentation/screen/history/HistoryPainelDia.kt` (`NumerosDoDia`, ≈ linhas 125-150) · Test `…/history/HistoryPainelDiaTest.kt`.

**Interfaces:** Produces `internal fun mostrarSaldoDoPainel(info: InfoDiaHistorico): Boolean` — falso quando `info.resumoCompleto.isSemRegistroEmDiaUtil && !info.resumoCompleto.isFuturo && !info.resumoCompleto.isHoje`.

- [ ] **Step 1:** testes `painel de dia passado sem registro nao mostra saldo do dia` (`mostrarSaldoDoPainel == false`), `painel de dia com ponto mostra saldo` e `painel de feriado passado sem ponto mostra saldo` (regressão; o subtítulo "Sem registros neste dia" já existe e não muda).
- [ ] **Step 2:** rodar `--tests '*HistoryPainelDiaTest'` → falha por função inexistente.
- [ ] **Step 3:** criar a função e usá-la em `NumerosDoDia`: quando falsa, mostrar só o número "Trabalhado" (sem "Saldo do dia"). Sem cores/raios novos; manter a ramificação de fonte grande.
- [ ] **Step 4:** rodar → passa; `tools/check_tamanho_arquivos.sh` e `tools/check_tokens.sh` OK. **Step 5:** commit `fix(historico): painel de dia sem registro não mostra saldo`.

### Task 5: espelho de ponto (PDF) e CSV

**Files:** Modify `domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt` e `domain/usecase/relatorio/ExportarRelatorioCsvUseCase.kt` (pontos onde hoje lêem `saldoDiaMinutos` por dia, ≈ linhas 58/103 do CSV e 75/383/412/442 do PDF) · Test `…/relatorio/ExportarRelatorioCsvUseCaseTest.kt` (+ teste do PDF se existir).

- [ ] **Step 1:** teste do CSV: dia útil passado sem registro sai com a observação `Sem registro` e saldo `00:00` (formato já usado pelo arquivo), nunca negativo; dia com ponto inalterado.
- [ ] **Step 2:** rodar `--tests '*ExportarRelatorioCsvUseCaseTest'` → falha.
- [ ] **Step 3:** quando `resumo.isSemRegistroEmDiaUtil`, escrever "Sem registro" na coluna/linha de observação equivalente à de dias especiais e 0h no saldo (o saldo já virá 0 do domínio; o trabalho é o texto). Mesma regra no PDF. Sem coluna nova.
- [ ] **Step 4:** rodar → passa. **Step 5:** commit `feat(relatorio): dias sem registro aparecem como "Sem registro" com 0h`.

### Task 6: portão do PR 1 e validação no aparelho

- [ ] **Step 1:** `./gradlew :app:testDebugUnitTest` → 0 falhas (resumir contagem); `./gradlew :app:lintDebug` → sem erros; `tools/check_tokens.sh`; `tools/check_tamanho_arquivos.sh`.
- [ ] **Step 2:** revisão: `/code-review:code-review` e `/pr-review-toolkit:review-pr` (mexe em cálculo); corrigir Critical/Important antes do merge.
- [ ] **Step 3 (aparelho SM-S948B, `RXGL20862QW`):** `tools/db_manage.sh backup`; `adb install -r` do APK debug; conferir `PRAGMA user_version` = 76 (sem migração neste PR). Verificar: Home com Banco `+09h 24min` **igual ao de antes**; Histórico de um mês de 2021–2024 **sem saldo negativo**; um dia útil passado sem registro depois de 11/08/2025 mostra "Sem registros neste dia" e sem "Saldo do dia".
- [ ] **Step 4:** abrir o PR (`Fecha` não funciona em pt-BR: usar `Closes #98` só no PR 3; aqui "Parte de #98"), mesclar, voltar à master, `git pull`, apagar a branch; registrar no `PLANEJAMENTO.md`.

---

## PR 2 — Tabela de justificativas, inconsistência e justificar um dia (detalhar ao iniciar)

**Escopo:** entidade `JustificativaDia(empregoId, data, motivo, criadoEm)` com índice único (`empregoId`, `data`); `MIGRATION_76_77` + `77.json` + teste JVM de migração e de restauração de backup 76 em 77; classificação no backup e na exportação LGPD; DAO/repositório/casos de uso (`JustificarDiaUseCase`, `DesfazerJustificativaDiaUseCase`, `ObterPrimeiraDataPontoUseCase` sobre `PontoRepository.buscarPrimeiraData`); `ValidarIntegridadeDiaUseCase` passa a produzir `FALTA_SEM_JUSTIFICATIVA` (severidade **pendente**) para dia útil **passado**, **depois** da 1ª batida, sem ponto, sem ausência principal e sem justificativa; `ResolverInconsistenciaUseCase` deixa de ser no-op sem ponto; tela de Pendências lista e justifica esses dias (um por vez), inclusive meses sem ponto.
**Critérios:** todo dia antes de 11/08/2025 do banco real fica neutro e sem pendência; bater ponto/ausência faz a pendência sumir; justificar vale 0h e não altera o banco (teste); suíte e migração verdes; `PRAGMA user_version` = 77 no aparelho após backup.

## PR 3 — Lote por período e aviso na Home (detalhar ao iniciar)

**Escopo:** `ResolverDiasEmLoteUseCase` (justificar com motivo ou criar uma ausência do intervalo; pula dias não elegíveis e informa aplicados/pulados; desfazer); seletor de período e diálogo na tela de Pendências (`TelaAdaptativa`, 360dp/2.0×); aviso discreto na Home com a contagem de dias pendentes (sem push).
**Critérios:** 14 dias úteis consecutivos resolvem em um toque; fim de semana/feriado/férias/futuros são pulados com resumo; `Closes #98`; atualizar `PLANEJAMENTO.md` e fechar C-01; seguir para #99.

---

## Auto-revisão

- **Cobertura da spec:** saldo neutro e "Sem registro" nas telas e relatórios (Tasks 1-5); banco intacto com teste de paridade (Task 3); tabela, 1ª batida, inconsistência e justificar (PR 2); lote e Home (PR 3); validação com dados reais (Task 6). Lacuna assumida: `CalcularSaldoDiaUseCase` (ver "Desvios").
- **Tipos consistentes:** `isSemRegistro`/`isSemRegistroEmDiaUtil` definidos na Task 1 e usados nas Tasks 4 e 5; `mostrarSaldoDoPainel` definida e usada na Task 4.
- **Proporção:** PR 1 em 6 tarefas e poucas linhas de produção; PR 2 e 3 só como escopo e critérios.
