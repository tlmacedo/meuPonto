# Histórico: destaque do período no calendário (PR b da onda visual) Implementation Plan

> **Para executores:** use `superpowers:subagent-driven-development` (recomendado) ou `superpowers:executing-plans`. Passos com checkbox (`- [ ]`).

**Objetivo:** no calendário do Histórico, os dias que entram na conta do cartão (mês de RH ou ciclo, conforme o seletor) ganham uma **borda colorida**: uma linha no topo de cada célula do período e uma marca mais forte (borda lateral) no **primeiro e no último dia** do período, formando uma faixa contínua por semana.

**Arquitetura:** uma função pura `marcaDoDiaNoPeriodo(data, periodo)` classifica cada dia; `CalendarView` recebe `periodoDestacado: PeriodoHistorico?` e repassa a marca a `CalendarDay`, que desenha a faixa **na `Box` externa** (antes do recuo de 2 dp, fora do `alpha` da `Column` interna), de modo que a linha pareça contínua e o contorno de hoje continue vencendo. `itensCalendarioContinuo` fornece `uiState.periodoResumoVisivel` (já calculado nas Tasks do PR a).

**Tech Stack:** Kotlin, Compose (`drawBehind`), Roborazzi/Robolectric, JUnit.

**Spec:** `docs/superpowers/specs/2026-11-02-onda-visual-historico-design.md` (decisão 2 e "Minhas decisões" 0, incl. "faixa em ciclo longo" e "várias marcações no mesmo dia").

## Global Constraints

- JDK 21; **um Gradle por vez** (`ps aux | grep GradleWrapperMain` antes); testes focados com `--tests`; suíte completa só na Task 4, em segundo plano. Esperado: **0 falhas**.
- pt-BR em código, KDoc, mensagens e testes. Datas de teste fixas; `Clock` do harness onde houver ViewModel.
- Só tokens do tema (nada de `Color(0x…)`/`RoundedCornerShape(N.dp)` novos; `tools/check_tokens.sh`); `.kt` de `presentation/` ≤ 500 linhas fora da allowlist (`CalendarDia.kt` 341, `CalendarView.kt` 354, `HistoryCalendarioConteudo.kt` 248; **`HistoryUiState.kt` 483 e `HistoryViewModel.kt` 494 não podem crescer**).
- **Acessibilidade sem depender só de cor:** a faixa precisa de legenda textual (item "Período" na legenda do calendário) e de frase na descrição do TalkBack da célula.
- **Nada muda nos números** nem no cálculo; só desenho. O calendário de **Ausências** (usa `CalendarView` sem período) não pode mudar.
- Aparelho do dono = dados reais: backup antes, `adb install -r`, nunca desinstalar. O dono usa fonte 0,8; a 2.0× o Histórico mostra a Lista (a faixa na Lista é o PR d).

## Rulings do plano (conferir)

1. **Não existe "dia selecionado" no calendário** (só o contorno de **hoje**, `primary`, 2 dp). Esta onda não cria seleção; a regra é "hoje vence a faixa". Custo se errado: se o dono esperava um contorno de selecionado, é outro item.
2. **Cor da faixa:** a política do tema é "o azul fica para o dia de hoje (acento único)" (`HistoryCalendarioConteudo.kt:~54`). A faixa usa **um token do tema distinto de `primary`** e visível nos temas escuro e claro (candidatos: `colorScheme.secondary`, `appColors.info`, `colorScheme.outline`/`onSurfaceVariant`); o implementador inspeciona `Theme.kt`/`AppColors.kt`, escolhe o de maior contraste (≥ 3:1 contra o fundo da célula nos dois temas), registra a escolha e a validação visual no aparelho confirma. Custo se errado: troca de token (uma linha).
3. **Faixa só nas células do mês corrente do bloco** (`isCurrentMonth`); os dias `OtherMonth` (cinza, repetidos do mês vizinho) não recebem faixa. Nas pontas do bloco de mês e no meio da semana onde o período continua, **sem marca lateral** (a marca lateral só no primeiro e no último dia reais do período).
4. **Período de um dia só** (`dataInicio == dataFim`) → marca `PRIMEIRO_E_ULTIMO`.
5. A faixa **não sofre o esmaecimento** do filtro/fora do período (é desenhada fora do `alpha` da `Column` interna).
6. As capturas Roborazzi do calendário mudam; **regravar** conscientemente (Task 3) e dizer quais.

## Review Focus

1. **Dia 11/10 e 10/11 (mês de RH 11/10 a 10/11):** o primeiro e o último dia reais têm marca lateral; os demais dias do período só a linha de topo; dias fora do período não têm nada.
2. **Período que atravessa meses** (mês de RH e ciclo de 6 meses): cada bloco de mês mostra só o seu pedaço; sem marca lateral nas pontas do bloco; sem faixa nas células `OtherMonth`.
3. **Hoje dentro do período:** o contorno `primary` de 2 dp continua visível por cima/dentro da faixa.
4. **Calendário de Ausências** inalterado (sem período → `NENHUMA`).
5. **Rolar entre períodos** troca a faixa junto com o cartão (período = `periodoResumoVisivel`) sem recompor o calendário inteiro a cada pixel (só quando o período muda).
6. **Modo Ciclo** (`DIA_FECHAMENTO_CICLO`) destaca o intervalo do ciclo.

## Mapa de arquivos (caminhos relativos a `app/src/main/java/br/com/tlmacedo/meuponto/presentation/`; testes em `app/src/test/java/br/com/tlmacedo/meuponto/presentation/`; `C` = `components/`, `H` = `screen/history/`)

| Arquivo | Mudança |
| --- | --- |
| `H/HistoryMarcaPeriodo.kt` (novo), `H/HistoryPeriodo.kt` | T1 |
| `C/CalendarDia.kt` (~l.67-134), `C/CalendarView.kt` (~l.52, 197-213) | T2 |
| `H/HistoryCalendarioConteudo.kt` (~l.43-81), capturas (`H/captura/HistoricoCapturaTest.kt` + goldens) | T3 |

---

### Task 1: marca do dia no período (função pura)

**Files:** criar `H/HistoryMarcaPeriodo.kt`; `H/HistoryPeriodo.kt` (106 linhas) para `contem` · Test: `H/HistoryMarcaPeriodoTest.kt` (novo; modelo `HistoryMarcaPendenciaTest`/`MesRhTest`).

**Interfaces — Produces:** `fun PeriodoHistorico.contem(data: LocalDate): Boolean` (`dataInicio <= data <= dataFim`); `enum class MarcaPeriodo { NENHUMA, DENTRO, PRIMEIRO, ULTIMO, PRIMEIRO_E_ULTIMO }`; `fun marcaDoDiaNoPeriodo(data: LocalDate, periodo: PeriodoHistorico?): MarcaPeriodo` (`periodo == null` → `NENHUMA`; fora → `NENHUMA`; `dataInicio == dataFim == data` → `PRIMEIRO_E_ULTIMO`; `data == dataInicio` → `PRIMEIRO`; `data == dataFim` → `ULTIMO`; senão `DENTRO`). `internal` onde possível; KDoc em pt-BR.

- [ ] **Step 1 (testes que falham):** período 11/10/2026 a 10/11/2026: dia 10/10 → NENHUMA; 11/10 → PRIMEIRO; 20/10 → DENTRO; 10/11 → ULTIMO; 11/11 → NENHUMA; `periodo = null` → NENHUMA; período de um dia (15/10 a 15/10) → PRIMEIRO_E_ULTIMO; período de ciclo (`diaInicioFechamento = DIA_FECHAMENTO_CICLO`, 11/08/2026 a 10/02/2027): 11/08 PRIMEIRO, 31/12 DENTRO, 10/02/2027 ULTIMO; `contem` nas bordas.
- [ ] **Step 2:** `--tests '*HistoryMarcaPeriodoTest'` → falha (símbolos inexistentes). **Step 3:** implementar. **Step 4:** passa. **Step 5:** commit `feat(historico): marca do dia dentro do período do resumo`.

### Task 2: desenho da faixa na célula, parâmetro na grade e legenda

**Files:** `C/CalendarDia.kt`, `C/CalendarView.kt` · Test: `H/HistoryCelulaDiaTest.kt` (Robolectric, `@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")`) e `descreverDia` (~`CalendarDia.kt:332`).

**Interfaces — Consumes:** `MarcaPeriodo`, `marcaDoDiaNoPeriodo` (T1). **Produces:** `CalendarDay(..., isSpecial: Boolean, marcaPeriodo: MarcaPeriodo = MarcaPeriodo.NENHUMA, rotuloAcao: String = "Abrir dia", onClick)`; `CalendarView(..., periodoDestacado: PeriodoHistorico? = null, ...)` (novo parâmetro com default; **não** reutilizar `periodosAtivos`); `descreverDia(..., marcaPeriodo: MarcaPeriodo = NENHUMA)` acrescenta "dentro do período do resumo" (e "primeiro dia"/"último dia do período" nas pontas) quando `marcaPeriodo != NENHUMA`.
**Comportamento:** a faixa é desenhada com `drawBehind` na `Box` externa (`CalendarDia.kt:~103-118`, **antes** do `padding(2.dp)`), sem `alpha`: linha de topo em toda a largura do slot para `DENTRO`/`PRIMEIRO`/`ULTIMO`/`PRIMEIRO_E_ULTIMO` (≈ 2–3 dp, `val` privado no arquivo; sem token de borda no projeto); linha lateral mais forte à esquerda em `PRIMEIRO`, à direita em `ULTIMO`, nas duas em `PRIMEIRO_E_ULTIMO`; cor = token do Ruling 2. `CalendarView` calcula `marcaDoDiaNoPeriodo(date, periodoDestacado)` **só quando `isCurrentMonth`** e a passa à célula (OtherMonth → `NENHUMA`). A legenda do calendário (`CalendarView.kt:~213`) ganha o item **"Período"** com uma amostra da faixa e o texto. Ausências (sem período) idêntico.

- [ ] **Step 1 (testes que falham):** `descreverDia` com `marcaPeriodo = DENTRO` contém "dentro do período do resumo"; com `PRIMEIRO` contém "primeiro dia do período"; com `NENHUMA` fica **igual ao atual** (teste de caracterização sem edição); a célula com `marcaPeriodo = ULTIMO` mantém o alvo de toque ≥ 48 dp a 360 dp (reaproveitar o teste existente); o item "Período" aparece na legenda quando `periodoDestacado != null` e não aparece sem ele.
- [ ] **Step 2:** rodar `--tests '*HistoryCelulaDiaTest' --tests '*HistoryMarcaPeriodoTest'` + os testes de `CalendarView`/`CalendarDia` existentes → os novos falham. **Step 3:** implementar; confirmar o token escolhido (Ruling 2) e registrá-lo no relatório. **Step 4:** passam; `compileDebugKotlin`/`compileDebugUnitTestKotlin` ok; `check_tokens.sh`/`check_tamanho_arquivos.sh` ok. **Step 5:** commit `feat(calendario): faixa colorida do período do resumo na célula do dia`.

### Task 3: ligar ao Histórico e regravar as capturas

**Files:** `H/HistoryCalendarioConteudo.kt` (`itensCalendarioContinuo` ~l.43-81), `H/captura/HistoricoCapturaTest.kt` + imagens · Test: `H/HistoricoCapturaTest` (cenários `calendario_telefone`, `calendario_escuro`, `calendario_tabletPaisagem`, `calendario_fonte2x`, `calendarioResumoExpandido_telefone`).

**Interfaces — Consumes:** `CalendarView(periodoDestacado)` (T2), `HistoryUiState.periodoResumoVisivel` (PR a). **Comportamento:** `itensCalendarioContinuo` passa `uiState.periodoResumoVisivel` a cada `CalendarView`; para não recompor o calendário a cada pixel de rolagem, o período vem de um `remember`/`derivedStateOf` chaveado pelo **próprio período** (o `PeriodoHistorico` é `data class`; só muda quando o resumo visível muda de período). Os fixtures de captura usam um `diaVisivel` fixo, então a faixa aparece nas capturas do calendário.

- [ ] **Step 1 (testes):** teste de integração leve (Robolectric/Compose): com `diaVisivel` em 25/10/2026 e `diaInicioFechamento = 11`, o `CalendarView` do mês de outubro recebe `periodoDestacado` = 11/10 a 10/11 (verificável por uma função pura que o conteúdo usa para obter o período, ex.: `periodoDestacadoDoCalendario(uiState)`); em modo Ciclo recebe o ciclo; o calendário de Ausências não recebe período.
- [ ] **Step 2:** rodar → falha. **Step 3:** ligar e **regravar as capturas** do calendário (Roborazzi: `-Proborazzi.test.record=true`/tarefa do projeto — achar o comando no `CLAUDE.md`/`build.gradle`), listando no relatório quais PNGs mudaram; conferir visualmente 1–2 capturas (a faixa aparece, hoje continua visível). **Step 4:** testes e capturas passam em modo de verificação. **Step 5:** commit `feat(historico): destaca no calendário o período do resumo` (as imagens regravadas entram no commit se estiverem versionadas; se `docs/`/pasta local não for versionada, dizer).

### Task 4: portão do PR b

- [ ] **Step 1:** suíte completa e lint em segundo plano (`:app:testDebugUnitTest :app:lintDebug --continue`), `check_tokens.sh`, `check_tamanho_arquivos.sh`; **esperado 0 falhas**.
- [ ] **Step 2:** revisão ampla do PR (`/code-review`; é UI/desenho, mas toca a célula compartilhada com Ausências) e correção numa rodada única.
- [ ] **Step 3 (aparelho — checar `adb` sozinho):** backup, `adb install -r`; Histórico em Mês de RH: faixa de 11/10 a 10/11 (linha de topo + marcas laterais em 11/10 e 10/11), hoje visível, dias fora sem faixa; modo Ciclo: faixa cobrindo o ciclo ao longo dos meses; rolar troca a faixa com o cartão; item "Período" na legenda; Ausências inalterada; cor legível no tema escuro (e claro, se houver troca).
- [ ] **Step 4:** abrir o PR ("Parte da onda visual; C-19"), mesclar com a confirmação do dono, voltar à master, `git pull`, apagar a branch; atualizar `plano-correcoes.md` (C-19) e `PLANEJAMENTO.md`; seguir para o PR c.

## Auto-revisão

- **Cobertura da spec (decisão 2):** borda no topo de cada célula + marca lateral no primeiro/último (T1/T2), mês de RH e ciclo (T3, `periodoResumoVisivel`), cor única do tema (Ruling 2), legenda textual (T2), hoje vence a faixa (T2: desenho na `Box` externa; não há "selecionado", Ruling 1), faixa só nas células carregadas e sem OtherMonth (T2), sem recomposição excessiva (T3).
- **Tipos consistentes:** `MarcaPeriodo`/`marcaDoDiaNoPeriodo` (T1) usados em T2; `periodoDestacado` (T2) usado em T3.
- **Proporção:** 4 tarefas; texto = assinaturas, comportamento e testes.
