# Célula do dia do Histórico (C-18) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A célula do calendário do Histórico mostra 3 linhas (trabalhado, saldo do dia, banco acumulado entre parênteses), cores de categoria (feriado roxo, férias turquesa, falta âmbar) e, no feriado, bandeira + sigla do tipo + nome curto se couber.

**Architecture:** Regras puras (categoria do dia, sigla do feriado, linha do banco) em `screen/history/HistoryCelulaCategoria.kt`, testadas na JVM. `CalendarDay` consome essas regras; o banco acumulado vem do mesmo `uiState.saldoAcumuladoAte(data)` do painel do dia, passado por uma lambda até `CalendarView` (sem tocar cálculo, `HistoryViewModel.kt` nem `HistoryUiState.kt`). A tela de Ausências (`highlightOnlySpecials = true`) não muda.

**Tech Stack:** Kotlin, Compose Material3, Robolectric/Roborazzi (JVM), `appColors` (tokens existentes `purple`, `teal`, `warning`).

**Spec:** `docs/superpowers/specs/2026-11-02-onda-visual-historico-design.md` (decisões 3, 4 e 5; "Minhas decisões" 0, 5 e 6).

## Global Constraints

- Cores só por tokens do tema (`MaterialTheme.appColors`); nenhum `Color(0x…)` nem `RoundedCornerShape(N.dp)` novo (`tools/check_tokens.sh`).
- Arquivos de `presentation/` ≤ 500 linhas (`tools/check_tamanho_arquivos.sh`). `CalendarDia.kt` está com 390 e `CalendarView.kt` com 377: o que for novo e volumoso vai para arquivo novo. `HistoryViewModel.kt` (494) e `HistoryUiState.kt` (483) NÃO podem crescer.
- "Feriado: roxo · Férias: turquesa · Falta: âmbar (fundo e borda suaves + texto na cor da categoria). Nunca verde/vermelho para categorias."
- Banco acumulado: "verde se positivo e vermelho se negativo", entre parênteses; "—" em cor neutra quando indisponível (`saldoAcumuladoAte(data) == null`).
- "Fonte grande (acima de ~1,3×): a linha do banco some das células"; o nome do feriado "some antes da sigla"; "Nunca cortar texto".
- Precedência da cor de categoria: Feriado > Férias > Falta. Hoje mantém o contorno atual (vence a faixa e a cor). Feriado desativado continua fora da grade (sem cor/sigla).
- Não depender só de cor: sigla, rótulo e frase do TalkBack dizem a categoria e o banco.
- Texto de UI e comentários em pt-BR. Tela de Ausências inalterada (capturas e testes dela continuam passando sem regravar).

## Rulings do plano (decididos aqui; spec silenciosa)

- **Falta** = `TipoAusencia.Falta.Justificada` e `Falta.Injustificada` (hoje a injustificada é vermelha, `colorScheme.error`; no Histórico passa a âmbar). Atestado e demais ausências mantêm o rótulo atual.
- **Banco só aparece em dia com pontos** (3ª linha) e com `bancoHorasHabilitado`; dias de feriado/férias/falta sem ponto mostram só o rótulo da categoria (evita encher a célula). Custo se errado: ajustar uma condição em `linhaBancoDoDia`.
- **Limiar da fonte grande:** `fontScale > 1.3f` (a célula já limita a escala interna a 1.15; o teste do limiar usa a escala real do sistema, lida antes do override).
- **Altura da célula:** se as 3 linhas não couberem a 360 dp na escala 1.3, reduzir `proporcaoCelula` do telefone (hoje 0.8) em vez de cortar texto. A medida é feita em captura (Task 3).

## Review Focus

1. Dia com feriado **e** pontos: mostra horas/saldo/banco e a cor/sigla de feriado, sem perder o contorno de hoje. → teste em Task 1 e captura em Task 3.
2. Feriado desativado ou sem `Feriado` associado (ausência do tipo feriado): sem sigla quebrada; sem cor para o desativado. → Task 1.
3. Banco indisponível (`null`): "—" neutro, nunca "(0h00)" inventado; sem banco habilitado: nenhuma linha. → Task 1.
4. Fronteira da fonte: exatamente 1.3 mostra o banco, 1.31 esconde. → Task 1.
5. Saldo do dia zero com banco: a linha do saldo some (regra atual) e o banco permanece. → Task 2.

---

### Task 1: Regras puras da célula

**Files:**
- Create: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCelulaCategoria.kt`
- Test: `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCelulaCategoriaTest.kt`

**Interfaces:**
- Consumes: `InfoDiaHistorico` (`temFeriado`, `feriado: Feriado?`, `ausenciaPrincipal`, `ausencias`, `pontos`), `TipoFeriado`, `TipoAusencia`.
- Produces:
  - `enum class CategoriaDia { FERIADO, FERIAS, FALTA }`
  - `fun categoriaDoDia(info: InfoDiaHistorico?): CategoriaDia?` (precedência Feriado > Férias > Falta; feriado = `temFeriado` ou ausência `TipoAusencia.Feriado.*`; férias = `TipoAusencia.Ferias`; falta = `Falta.Justificada`/`Falta.Injustificada`; `null` sem categoria)
  - `fun siglaDoFeriado(tipo: TipoFeriado?): String` ("Nac.", "Est.", "Mun.", "Facult.", "Ponte"; `null` → "Feriado")
  - `sealed interface LinhaBanco { object Oculta; object Indisponivel; data class Valor(val minutos: Int) }`
  - `fun linhaBancoDoDia(info: InfoDiaHistorico?, bancoHabilitado: Boolean, acumuladoMinutos: Int?, fontScale: Float): LinhaBanco`
  - `const val FONT_SCALE_ESCONDE_BANCO = 1.3f`

- [ ] **Step 1: Escrever os testes que falham** em `HistoryCelulaCategoriaTest`: precedência (feriado+férias → FERIADO; férias+falta → FERIAS; só falta injustificada → FALTA; atestado → null); `siglaDoFeriado` para os 5 tipos e `null`; `linhaBancoDoDia`: sem pontos → Oculta; `bancoHabilitado=false` → Oculta; `fontScale=1.3f` com acumulado 90 → `Valor(90)`; `1.31f` → Oculta; acumulado `null` com pontos → `Indisponivel`; acumulado 0 → `Valor(0)`.
- [ ] **Step 2: Rodar** `./gradlew :app:testDebugUnitTest --tests "*HistoryCelulaCategoriaTest*"` — esperado: falha de compilação (símbolos inexistentes).
- [ ] **Step 3: Implementar** as funções e tipos acima no arquivo novo (KDoc em pt-BR; funções puras, sem Compose).
- [ ] **Step 4: Rodar o mesmo comando** — esperado: PASS.
- [ ] **Step 5: Commit** `feat(historico): regras puras da célula do dia (categoria, sigla, banco)`.

### Task 2: Célula com 3 linhas, categorias e sigla do feriado

**Files:**
- Modify: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CalendarDia.kt` (parâmetros novos `bancoHabilitado: Boolean = false`, `bancoAcumuladoMinutos: Int? = null`; usados só quando `!highlightOnlySpecials`)
- Create: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CalendarDiaCategoria.kt` (cores e composables novos, para manter `CalendarDia.kt` ≤ 500 linhas)
- Test: `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCelulaDiaTest.kt` (estender)

**Interfaces:**
- Consumes: Task 1 (`categoriaDoDia`, `siglaDoFeriado`, `linhaBancoDoDia`, `LinhaBanco`, `FONT_SCALE_ESCONDE_BANCO`); `saldoColor(minutos)`, `appColors.purple/teal/warning`.
- Produces:
  - `@Composable internal fun corDaCategoria(categoria: CategoriaDia): Color` (FERIADO→`appColors.purple`, FERIAS→`appColors.teal`, FALTA→`appColors.warning`)
  - `descreverDia(..., bancoAcumuladoMinutos: Int? = null, bancoHabilitado: Boolean = false)` acrescenta "feriado <nome>, <tipo por extenso>" e "banco acumulado <valor>" (ou "banco indisponível") quando a célula mostra pontos; frases atuais não mudam quando os novos parâmetros têm o padrão.

- [ ] **Step 1: Testes que falham** (Robolectric, `HistoryCelulaDiaTest`): (a) dia com pontos e banco 90 em fonte 1.0 → existe o texto da 3ª linha entre parênteses e a frase do leitor contém "banco acumulado"; (b) com `fontScale` 1.5 a 3ª linha não existe e o resto (horas) existe; (c) acumulado `null` → texto "—" presente; (d) dia de feriado sem pontos com tipo NACIONAL → texto "Nac." presente e frase contém "feriado"; (e) saldo do dia zero mantém só horas + banco; (f) `descreverDia` sem os novos parâmetros devolve a mesma frase de antes (regressão).
- [ ] **Step 2: Rodar** `./gradlew :app:testDebugUnitTest --tests "*HistoryCelulaDiaTest*"` — esperado: FAIL nos casos novos.
- [ ] **Step 3: Implementar** em `CalendarDia`: fundo e borda suaves na cor da categoria (alpha sobre `surfaceContainerHigh`, como `ALFA_REALCE_ESPECIAL`) só no Histórico; texto da categoria na cor da categoria; feriado = ícone `Icons.Default.Flag` + `siglaDoFeriado` e, se a largura útil comportar (usar `BoxWithConstraints` como `RotuloDoDia`), o nome curto abaixo/ao lado; férias e falta com rótulo na cor; 3ª linha do banco `"(+3h50)"` (mesmo formatador de `saldoDiaFormatado`, entre parênteses; cor `saldoColor`, neutra se zero; "—" em `onSurfaceVariant` se `Indisponivel`). Ler `LocalDensity.current.fontScale` **antes** do `CompositionLocalProvider` que limita a 1.15 e passar a `linhaBancoDoDia`. Hoje mantém `border` primary. Ausências (`highlightOnlySpecials = true`) segue o caminho atual.
- [ ] **Step 4: Rodar o mesmo comando** — esperado: PASS; rodar também `*RotuloCurtoAusenciaTest*` (inalterado).
- [ ] **Step 5: Commit** `feat(historico): célula com banco acumulado, cores de categoria e sigla do feriado`.

### Task 3: Ligar o banco ao calendário e medir a altura da célula

**Files:**
- Modify: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/components/CalendarView.kt` (parâmetros `bancoHabilitado: Boolean = false`, `bancoAcumuladoDe: (LocalDate) -> Int? = { null }`, repassados a `CalendarDay`)
- Modify: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/HistoryCalendarioConteudo.kt` (passa `uiState.bancoHorasHabilitado` e `{ uiState.saldoAcumuladoAte(it) }`)
- Modify (se necessário, ruling de altura): origem de `proporcaoCelula` do telefone
- Test: `HistoryCalendarioPeriodoTest`/novo `HistoryCalendarioBancoTest` (Robolectric); capturas em `app/src/test/snapshots/historico/`

**Interfaces:**
- Consumes: Task 2 (`CalendarDay` com `bancoHabilitado`, `bancoAcumuladoMinutos`); `HistoryUiState.saldoAcumuladoAte(data): Int?`.
- Produces: `CalendarView(..., bancoHabilitado, bancoAcumuladoDe)`; `AusenciasCalendario` não passa nada (padrões).

- [ ] **Step 1: Teste que falha** (`HistoryCalendarioBancoTest`): `CalendarView` com um `InfoDiaHistorico` com pontos, `bancoHabilitado = true` e `bancoAcumuladoDe = { 90 }` mostra o banco; com `bancoHabilitado = false` não mostra; sem os parâmetros (Ausências) não mostra.
- [ ] **Step 2: Rodar** `./gradlew :app:testDebugUnitTest --tests "*HistoryCalendarioBancoTest*"` — esperado: FAIL.
- [ ] **Step 3: Implementar** o repasse (`CalendarView` → `CalendarDay`) e a chamada em `HistoryCalendarioConteudo` (sem tocar `HistoryViewModel`/`HistoryUiState`).
- [ ] **Step 4: Rodar** o teste — PASS. Regravar só as capturas do calendário afetadas (`./gradlew :app:recordRoborazziDebug --tests "*HistoricoCapturaTest*"`), reverter qualquer PNG que não seja de calendário (`git checkout -- <png>`), e **abrir as capturas a 360 dp com fonte 1.3**: se alguma das 3 linhas ou a sigla/nome do feriado estiver cortada, reduzir a `proporcaoCelula` do telefone (ruling de altura) e regravar. Conferir `lista_feriados_*` e as de Ausências sem diff.
- [ ] **Step 5: Commit** `feat(historico): banco acumulado por dia no calendário` (PNGs no mesmo commit).

### Task 4: Portão, revisão ampla e aparelho

**Files:** nenhum código novo (correções de revisão entram como commits próprios).

- [ ] **Step 1:** `./gradlew --stop`; rodar em segundo plano `./gradlew :app:testDebugUnitTest :app:lintDebug --continue`, `./gradlew :app:verifyRoborazziDebug`, `tools/check_tokens.sh`, `tools/check_tamanho_arquivos.sh`. Esperado: 0 falhas, catracas OK (se a JVM cair com SIGSEGV, parar daemons e repetir).
- [ ] **Step 2:** Revisão ampla da branch (sem Critical/Important); corrigir o que for achado.
- [ ] **Step 3: Aparelho** (checar `adb devices -l`; backup `tools/db_manage.sh backup`; `adb install -r`): conferir célula de dia com ponto (3 linhas, banco verde/vermelho), feriado (roxo, bandeira + sigla, nome se couber), férias (turquesa) e falta (âmbar) se existirem, "hoje" intacto, faixa do período intacta, tela de Ausências inalterada, fonte do sistema 0,8 (e, se testar 1,3×/1,5×, restaurar para 0,8 no fim).
- [ ] **Step 4:** PR `feat(historico): célula do dia com banco, cores de categoria e sigla do feriado (C-18)` ("Parte da onda visual"); pedir confirmação do dono para mesclar; atualizar `plano-correcoes.md` (C-18 → Implementada/Revisada), `PLANEJAMENTO.md`, RETOMAR e a memória.
