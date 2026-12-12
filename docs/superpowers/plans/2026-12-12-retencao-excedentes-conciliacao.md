# Retenção de excedentes, extras por categoria e conciliação — plano de implementação

> **Para quem executa:** USE superpowers:subagent-driven-development (recomendado) ou superpowers:executing-plans, tarefa a tarefa. Passos com checkbox (`- [ ]`).
> **Uma fatia = um PR pequeno**, mesclado na master antes da próxima (regra do dono: planejar tudo, implementar por partes). Cada fatia termina com a master compilando, testes verdes e comportamento padrão **inalterado**.

**Goal:** o excedente acima do teto diário deixa de ser descartado: fica retido, é classificado (diurno/noturno), conciliado com o extrato do SIDIA e o contracheque, e só então volta ao banco ou é dado como pago.

**Architecture:** retenção **derivada** por função pura (sem gravar); só as decisões de conciliação são gravadas (movimentos idempotentes). Restituição ao banco via `AjusteSaldo` de tipo novo. Regra por categoria é opção por versão de jornada, padrão `GLOBAL` (= comportamento de hoje).

**Tech Stack:** Kotlin, Room (schema 77 → 78 → 79 → 80), Hilt, Compose, JUnit/MockK (JVM), Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-12-retencao-excedentes-conciliacao-design.md`
**Chamado:** CHM-20261130-3F748AF8. Fecha C-07; C-23 segue "aguardando a empresa".

## Global Constraints

- Idioma: KDoc, comentários e mensagens de erro em pt-BR; pacote `br.com.tlmacedo.meuponto`.
- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`.
- Comandos: `./gradlew :app:compileDebugKotlin`, `./gradlew :app:testDebugUnitTest`, `tools/check_tokens.sh`, `tools/check_tamanho_arquivos.sh` (arquivo de `presentation/` ≤ 500 linhas).
- Mudança de entidade Room exige: `MIGRATION_X_Y` em `data/local/database/migration/`, registro na lista de `MeuPontoDatabase.kt` (hoje `…MIGRATION_75_76, MIGRATION_76_77`, versão **77**), `app/schemas/…/MeuPontoDatabase/<n>.json` gerado e teste JVM no padrão `Migration76To77Test`.
- Tabela Room nova precisa ser classificada em `domain/usecase/backup/ImpressaoDigitalDadosBackup.kt` (há teste que falha se esquecer; `justificativas_dia` está na lista, linha ~238).
- `AjusteSaldo.tipo` é gravado como `String` (`TipoAjusteSaldo.name`): valor novo de enum **não** exige migração.
- Cores/raios só por tokens (`check_tokens.sh`). Validar telas a 360dp com fonte 2.0×.
- Valores do spec: jornada 08h12 (492 min), teto `jornadaMaximaDiariaMinutos` 600, hora noturna 22:00–05:00 com hora reduzida de **52 min 30 s** (`3150` s), limite por categoria = teto − carga = **108 min**.
- Padrão `GLOBAL`; `POR_CATEGORIA` nunca liga sozinho. Textos da UI dizem "simulação"/"hipótese" quando for regra não confirmada.
- Aparelho do dono tem dados reais: backup antes, `adb install -r`, restaurar e conferir hash (regra do CLAUDE.md). Fluxo pós-desenvolvimento por fatia: testes → `/code-review:code-review` (fatias 3 e 4 também `/pr-review-toolkit:review-pr`) → `/commit-commands:commit-push-pr` → merge → master → pull.

## Review Focus

1. **Turno que cruza 00:00** (15/10 termina 00:33): o dia pertence à data da entrada; noturno fatiado no corte, sem contar duas vezes.
2. **Jornada só noturna** ou que começa depois das 22:00: a carga obrigatória é consumida por horas noturnas sem dividir por zero.
3. **Dia abaixo da carga / entre a carga e o teto / sem excedente:** retido = 0, saldo igual ao de hoje.
4. **Reimportar ou conciliar duas vezes o mesmo lançamento:** segunda chamada não cria movimento nem ajuste.
5. **Editar ponto antigo já conciliado:** movimentos gravados não mudam; o app sinaliza divergência.

---

## Fatia 0 — Acerto dos dados do dono (sem código)

### Task 0: conferir tolerância e lançar o acerto de +01h38

**Files:** nenhum arquivo do repositório. Registrar no `docs/superpowers/plans/plano-correcoes.md` (local) o resultado.

- [ ] **Step 1:** `adb devices`; aparelho ausente → registrar "aguardando aparelho" e seguir para a fatia 1.
- [ ] **Step 2:** backup (`tools/db_manage.sh`), copiar só o banco do backup para um diretório de trabalho temporário e ler (somente leitura) `toleranciaRetornoIntervaloMinutos` e `excedenteJornadaNaoContabilizaBanco` da versão vigente em `versoes_jornada`, e os `AjusteSaldo` entre 15/10 e 16/10 em `ajustes_saldo`. Não versionar o dump.
- [ ] **Step 3:** conferir a hipótese do spec: tolerância do app > 5 min? Registrar o valor.
- [ ] **Step 4:** perguntar ao dono (AskUserQuestion) se o +01h48 de 15/10 e o −00h10 de 16/10 **ainda não** foram lançados. Só com "não foram" criar, pela UI do app, dois ajustes de tipo Correção: +01h48 em 15/10 ("Conciliação SIDIA: evento 111 noturno") e −00h10 em 16/10 ("Tolerância não concedida pela empresa"). Conferir banco em 16/10 = **+07h38**.
- [ ] **Step 5:** restaurar o backup do aparelho **se** o teste foi só leitura; se os ajustes foram lançados de propósito, não restaurar e registrar o hash novo.

---

## Fatia 1 — Classificador puro (nada usa ainda)

### Task 1: `ClassificarHorasDiaUseCase`

**Files:**
- Create: `domain/model/ModoLimiteExcedente.kt`, `domain/model/HorasDiaClassificadas.kt`, `domain/usecase/saldo/ClassificarHorasDiaUseCase.kt`
- Test: `test/.../domain/usecase/saldo/ClassificarHorasDiaUseCaseTest.kt`

**Interfaces — Produces:**
```kotlin
enum class ModoLimiteExcedente { GLOBAL, POR_CATEGORIA }

data class TrechoTrabalhado(val inicio: LocalDateTime, val fim: LocalDateTime)

data class ParametrosClassificacao(
    val cargaMin: Int,                 // jornada obrigatória do dia (492)
    val limiteDiarioMin: Int,          // teto diário (600)
    val modo: ModoLimiteExcedente,
    val noturnoInicioMin: Int = 1320,  // 22:00
    val noturnoFimMin: Int = 300,      // 05:00
    val horaNoturnaSegundos: Int = 3150 // 52min30s
)

data class HorasDiaClassificadas(
    val trabalhadoFisicoMin: Int, val trabalhadoConvertidoMin: Int,
    val noturnoFisicoMin: Int, val noturnoConvertidoMin: Int,
    val normaisMin: Int, val extraDiurnaMin: Int, val extraNoturnaConvertidaMin: Int,
    val bancoDiurnoMin: Int, val bancoNoturnoMin: Int,
    val retidoDiurnoMin: Int, val retidoNoturnoMin: Int
) {
    val trabalhadoParaSaldoMin: Int   // normaisMin + bancoDiurnoMin + bancoNoturnoMin
    val retidoMin: Int                // retidoDiurnoMin + retidoNoturnoMin
}

class ClassificarHorasDiaUseCase @Inject constructor() {
    operator fun invoke(trechos: List<TrechoTrabalhado>, p: ParametrosClassificacao): HorasDiaClassificadas
}
```
**Regras** (spec 7.1): convertido = `round(minutosNoturnos × 3600 / horaNoturnaSegundos)`; a carga é consumida primeiro pelas horas diurnas, depois pelas noturnas convertidas (`normaisMin = min(convertidoTotal, carga)`); `GLOBAL`: usa **minutos físicos** (sem conversão noturna, igual ao app de hoje): `trabalhadoParaSaldo = min(trabalhadoFisico, limiteDiarioMin)`, tudo acima é retido e atribuído ao diurno primeiro (a conversão noturna só vale em `POR_CATEGORIA`); `POR_CATEGORIA`: limite de cada categoria = `limiteDiarioMin − cargaMin` (mín. 0), `banco = min(extra, limite)`, `retido = extra − banco`. Trecho que cruza 00:00 é fatiado minuto a minuto no corte noturno; tudo pertence ao dia da entrada.

- [ ] **Step 1: testes que falham** (nomes e valores):
  - `dia_14_10_sem_excedente_vai_todo_ao_banco`: trechos 08:02–13:19 e 14:19–17:24, carga 492, teto 600 → `extraDiurnaMin == 10`, `bancoDiurnoMin == 10`, `retidoMin == 0`, `trabalhadoParaSaldoMin == 502`.
  - `dia_15_10_por_categoria_sem_tolerancia`: 15/10 08:23–12:27 e 13:38–00:33(+1) → `trabalhadoFisicoMin == 899`, `noturnoFisicoMin == 153`, `noturnoConvertidoMin == 175`, `extraDiurnaMin == 254`, `extraNoturnaConvertidaMin == 175`, `bancoDiurnoMin == 108`, `bancoNoturnoMin == 108`, `retidoDiurnoMin == 146`, `retidoNoturnoMin == 67`, `retidoMin == 213`.
  - `dia_15_10_por_categoria_com_tolerancia_do_almoco`: mesmo dia com retorno às 13:27 → `extraDiurnaMin == 265`, `retidoDiurnoMin == 157`, `retidoMin == 224`.
  - `dia_15_10_global_equivale_ao_teto_de_hoje`: 15h10 trabalhadas (retorno 13:27), modo `GLOBAL` → `trabalhadoParaSaldoMin == 600`, `retidoMin == 310`.
  - `dia_16_10_abaixo_da_carga_nao_retem`: 11:55–14:04 e 15:04–19:48 → `trabalhadoFisicoMin == 413`, `retidoMin == 0`, `trabalhadoParaSaldoMin == 413`.
  - `jornada_so_noturna_nao_quebra`: 22:00–02:00, carga 492 → `noturnoFisicoMin == 240`, nenhum valor negativo, sem exceção.
  - `trechos_vazios`: lista vazia → tudo 0.
- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest --tests "*ClassificarHorasDiaUseCaseTest"` → FALHA (classe não existe).
- [ ] **Step 3:** implementar as classes acima (função pura, sem repositório; comentário KDoc em pt-BR citando o chamado e a hipótese).
- [ ] **Step 4:** mesmo comando → PASSA; `./gradlew :app:compileDebugKotlin`.
- [ ] **Step 5:** commit `feat(saldo): classificador de horas do dia (diurno/noturno/retido)`.

---

## Fatia 2 — Configuração na versão de jornada (migração 77 → 78)

### Task 2: colunas, migração e modelo

**Files:**
- Create: `data/local/database/migration/MIGRATION_77_78.kt`; `app/schemas/br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase/78.json` (gerado pelo build)
- Modify: `data/local/database/entity/VersaoJornadaEntity.kt` (campos e os dois mapeamentos nas linhas ~178 e ~223), `domain/model/VersaoJornada.kt`, `data/repository/VersaoJornadaRepositoryImpl.kt` (mapa ~l.64 e cópia ~l.234), `data/local/database/MeuPontoDatabase.kt` (versão **78** + `MIGRATION_77_78`), `domain/model/ContextoJornadaDia.kt` e `domain/usecase/jornada/ContextoJornadaDiaBuilder.kt`, `domain/usecase/versaojornada/{Criar,Atualizar}VersaoJornadaUseCase.kt`
- Test: `test/.../data/local/database/migration/Migration77To78Test.kt`

**Interfaces — Produces** (em `VersaoJornada`, entity e `ContextoJornadaDia`): `modoLimiteExcedente: ModoLimiteExcedente = GLOBAL`, `noturnoInicioMin: Int = 1320`, `noturnoFimMin: Int = 300`, `horaNoturnaSegundos: Int = 3150`.
Colunas SQL: `modoLimiteExcedente TEXT NOT NULL DEFAULT 'GLOBAL'`, `noturnoInicioMin INTEGER NOT NULL DEFAULT 1320`, `noturnoFimMin INTEGER NOT NULL DEFAULT 300`, `horaNoturnaSegundos INTEGER NOT NULL DEFAULT 3150` em `versoes_jornada`.

- [ ] **Step 1:** escrever `Migration77To78Test` no padrão do `Migration76To77Test`: cria o banco v77 com uma versão, migra, afirma que a linha antiga mantém todos os valores e ganhou `GLOBAL/1320/300/3150`.
- [ ] **Step 2:** rodar → FALHA.
- [ ] **Step 3:** implementar migração (4 `ALTER TABLE … ADD COLUMN`), entity/model/mapeamentos, bump de versão e registro; rodar o build para gerar `78.json`.
- [ ] **Step 4:** rodar `Migration77To78Test` e `VersaoJornada*Test` existentes → PASSAM; `./gradlew :app:testDebugUnitTest` completo (0 falhas).
- [ ] **Step 5:** commit `feat(banco): configuração de excedente e hora noturna na versão de jornada`.

### Task 3: tela de edição da versão

**Files:** Modify `presentation/screen/settings/versoes/{EditarVersaoUiState,EditarVersaoViewModel,EditarVersaoScreen}.kt` (se a Screen passar de 500 linhas, extrair a seção para `EditarVersaoSecaoExtras.kt`); Test: `EditarVersaoViewModelTest` (ou novo).

- [ ] **Step 1:** testes do ViewModel: `alterarModoLimite_atualiza_estado_e_salva`, `valores_padrao_sao_GLOBAL_22h_05h_52min30s`, `horaNoturna_invalida_bloqueia_salvar` (início = fim ou duração ≤ 0).
- [ ] **Step 2:** rodar → FALHA.
- [ ] **Step 3:** seção "Horas extras e noturno": seletor `GLOBAL`/`POR_CATEGORIA` com o aviso "regra por categoria é hipótese; ative só se o extrato da empresa confirmar", campos de início/fim do período noturno e duração da hora noturna. Persistir pelos casos de uso Criar/Atualizar.
- [ ] **Step 4:** testes passam; `tools/check_tokens.sh`, `tools/check_tamanho_arquivos.sh`; captura Roborazzi regravada se o visual mudou; conferir 360dp/2.0× no aparelho com backup.
- [ ] **Step 5:** commit `feat(versao): UI de modo do limite e hora noturna`.

---

## Fatia 3 — Ponto único do teto e retido visível (alto risco: cálculo de saldo)

### Task 4: teste de regressão do comportamento atual

**Files:** Test: `CalcularSaldoDiaUseCaseTest`, `ObterResumoDiaCompletoUseCaseTest`, `CalcularBancoHorasUseCaseTest`.

- [ ] **Step 1:** antes de alterar código, escrever testes que **congelam o presente** com `GLOBAL`: `global_15_10_banco_soma_1h48` (teto 600, carga 492, 15h10 → saldo do dia +108), `global_14_10_inalterado` (+10), `global_16_10_inalterado` (−79 com tolerância 15:04, −89 sem).
- [ ] **Step 2:** rodar → PASSAM no código atual (são rede de segurança).
- [ ] **Step 3:** localizar e anotar no plano o caminho que alimenta o card "Resumo do Dia" da Home (`presentation/components/SummaryCard.kt` ← ViewModel da Home ← `ResumoDiaCompleto.saldoDiaMinutos`/`saldoDiaVisualMinutos`) e escrever o teste que **reproduz C-07**: card = +6h58 (418) × banco = +1h48 (108) no mesmo dia. Esse teste falha depois do conserto se o card ainda divergir.
- [ ] **Step 4:** commit `test(saldo): rede de segurança do teto diário e reprodução do C-07`.

### Task 5: usar o classificador nos dois pontos do teto

**Files:** Modify `domain/usecase/saldo/CalcularSaldoDiaUseCase.kt` (`invoke` ~l.84 e `calcular` ~l.134), `domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt` (~l.448–462), `domain/usecase/ponto/CalcularBancoHorasUseCase.kt` (parâmetros ~l.546), `domain/usecase/relatorio/ObterResumoPeriodoCompletoUseCase.kt` (~l.222); `SaldoDia` e `ResumoDiaCompleto` ganham `retidoMinutos: Int`.

**Interfaces — Consumes:** `ClassificarHorasDiaUseCase.invoke(trechos, ParametrosClassificacao)`.

- [ ] **Step 1:** testes novos: `por_categoria_15_10_credito_216_retido_213` (sem tolerância: `trabalhadoParaSaldoMin == 708`, saldo do dia `708 − 492 = +216`, `retidoMinutos == 213`); `global_retido_igual_excedente` (`retidoMinutos == 310`); `card_e_banco_mostram_o_mesmo_valor` (C-07 passa a PASSAR).
- [ ] **Step 2:** rodar → FALHAM.
- [ ] **Step 3:** os dois `coerceAtMost` viram uma única chamada ao classificador (trechos = intervalos considerados, `modo`/noturno vindos de `ContextoJornadaDia`); `trabalhadoParaSaldoMin` substitui o valor limitado; o card da Home passa a ler o mesmo valor. `GLOBAL` mantém resultado idêntico (Task 4 continua verde). Logar (Timber) esperado × calculado quando `retidoMinutos > 0`.
- [ ] **Step 4:** suíte completa verde, incluindo Task 4.
- [ ] **Step 5:** commit `refactor(saldo): ponto único do teto diário e retenção derivada (fecha C-07)`.

### Task 6: mostrar o retido

**Files:** Modify `presentation/components/SummaryCard.kt`, `ResumoCardMinimizado.kt`, e o item do Histórico (localizar com `grep -rn "saldoDiaMinutos" presentation/screen/historico`); Test: capturas Roborazzi.

- [ ] **Step 1:** teste de UI/Roborazzi: dia com `retidoMinutos = 310` mostra a linha "Retido 05h10min · aguardando conciliação"; dia com 0 não mostra nada.
- [ ] **Step 2:** rodar → FALHA.
- [ ] **Step 3:** linha discreta no card e no Histórico, só quando `retidoMinutos > 0`; tokens do tema; sem verde (neutro) conforme DESIGN.md.
- [ ] **Step 4:** testes e catracas verdes; 360dp/2.0× no aparelho com backup (regra do dono); validar widget e Wear: saldo igual ao de antes em `GLOBAL`.
- [ ] **Step 5:** commit `feat(home): exibe horas retidas aguardando conciliação`.

---

## Fatia 4 — Conciliação: dados e casos de uso (migração 78 → 79)

### Task 7: tabelas e DAOs

**Files:**
- Create: `data/local/database/entity/{ExtratoOficialEventoEntity,ConciliacaoMovimentoEntity}.kt`, `data/local/database/dao/{ExtratoOficialEventoDao,ConciliacaoMovimentoDao}.kt`, `data/local/database/migration/MIGRATION_78_79.kt`, `domain/model/{ExtratoOficialEvento,ConciliacaoMovimento}.kt`, repositórios (interface em `domain/repository`, impl em `data/repository`, binding em `di/RepositoryModule.kt`)
- Modify: `MeuPontoDatabase.kt` (versão 79, entidades, DAOs, migração), `domain/usecase/backup/ImpressaoDigitalDadosBackup.kt` (classificar as duas tabelas como **incluídas**), `TipoAjusteSaldo.kt` (+ `CONCILIACAO_EXCEDENTE("Conciliação de excedente", "⚖️")`)
- Test: `Migration78To79Test`, `ConciliacaoMovimentoDaoTest`/teste JVM equivalente, `ImpressaoDigitalEntidadesReaisTest` atualizado

**Interfaces — Produces:**
```kotlin
enum class TipoMovimentoConciliacao { PAGO, RESTITUIDO, PENDENTE, TOLERANCIA_REVERTIDA }
enum class CategoriaHora { DIURNA, NOTURNA, TOLERANCIA }

data class ExtratoOficialEvento(
    val id: Long = 0, val empregoId: Long, val data: LocalDate, val codigoEvento: String,
    val descricao: String, val minutosCredito: Int, val minutosDebito: Int,
    val saldoOficialMin: Int?, val statusOficial: String, val criadoEm: LocalDateTime)

data class ConciliacaoMovimento(
    val id: Long = 0, val empregoId: Long, val dataReferencia: LocalDate,
    val categoria: CategoriaHora, val tipo: TipoMovimentoConciliacao, val minutos: Int,
    val chaveIdempotencia: String, val extratoEventoId: Long?, val competencia: String?,
    val justificativa: String, val ajusteSaldoId: Long?,
    val criadoEm: LocalDateTime, val revertidoEm: LocalDateTime?)
```
Índice **único** em `conciliacao_movimento(chaveIdempotencia)`; FK `empregoId` com `ON DELETE CASCADE`.

- [ ] **Step 1:** testes: migração mantém dados antigos e cria as duas tabelas com o índice único; inserir dois movimentos com a mesma chave → o segundo é ignorado (`OnConflictStrategy.IGNORE`, devolve `-1`); o teste de impressão digital falha até as tabelas serem classificadas.
- [ ] **Step 2:** rodar → FALHAM.
- [ ] **Step 3:** implementar entidades, DAOs, migração, registro, classificação do backup, repositórios; gerar `79.json`.
- [ ] **Step 4:** testes verdes + suíte completa.
- [ ] **Step 5:** commit `feat(conciliacao): tabelas de extrato oficial e movimentos`.

### Task 8: casos de uso de conciliação

**Files:** Create em `domain/usecase/conciliacao/`: `RegistrarExtratoOficialUseCase.kt`, `CalcularDivergenciaDiaUseCase.kt`, `ConciliarExcedenteUseCase.kt`, `ReverterConciliacaoUseCase.kt`; Test: um `*Test.kt` por classe.

**Interfaces:**
```kotlin
// Produces
data class DivergenciaDia(val data: LocalDate, val appMin: Int, val oficialMin: Int,
    val diferencaMin: Int, val retidoPendenteMin: Int)
data class PreviaConciliacao(val movimentos: List<ConciliacaoMovimento>,
    val bancoAntesMin: Int, val bancoDepoisMin: Int, val jaAplicado: Boolean)

class RegistrarExtratoOficialUseCase { suspend operator fun invoke(eventos: List<ExtratoOficialEvento>): Result<Int> }
class CalcularDivergenciaDiaUseCase { suspend operator fun invoke(empregoId: Long, data: LocalDate): Result<DivergenciaDia> }
class ConciliarExcedenteUseCase {
    suspend fun previa(empregoId: Long, data: LocalDate, decisoes: List<DecisaoConciliacao>): Result<PreviaConciliacao>
    suspend fun aplicar(previa: PreviaConciliacao): Result<Unit>
}
class ReverterConciliacaoUseCase { suspend operator fun invoke(movimentoId: Long, justificativa: String): Result<Unit> }
data class DecisaoConciliacao(val categoria: CategoriaHora, val tipo: TipoMovimentoConciliacao, val minutos: Int, val justificativa: String, val competencia: String? = null)
```
**Regras:** chave = `"$empregoId|$data|${categoria}|${tipo}|${origem}"`; pendente = retido derivado − soma dos movimentos não revertidos; decisão acima do pendente é erro em pt-BR; `RESTITUIDO` e `TOLERANCIA_REVERTIDA` criam um `AjusteSaldo` (`CONCILIACAO_EXCEDENTE`, minutos com sinal correto) e gravam `ajusteSaldoId`; reverter cria o ajuste inverso e carimba `revertidoEm`, nada é apagado.

- [ ] **Step 1:** testes com os dados reais: `dia_15_10_global_restitui_108_gera_ajuste` (modo `GLOBAL`: o app creditou 108; extrato 110+111 = 216 → divergência 108 → ajuste `CONCILIACAO_EXCEDENTE` de +108 = +01h48); `dia_16_10_tolerancia_revertida_gera_menos_10`; `aplicar_duas_vezes_nao_duplica` (2ª chamada → `Result.success` sem novo ajuste); `restituir_mais_que_o_pendente_falha`; `pagamento_parcial_mantem_pendencia`; `reverter_gera_ajuste_inverso_e_mantem_historico`; `editar_ponto_antigo_nao_altera_movimentos` (movimento permanece, `CalcularDivergenciaDiaUseCase` muda).
- [ ] **Step 2:** rodar → FALHAM.
- [ ] **Step 3:** implementar; cada método registra log com esperado × recebido.
- [ ] **Step 4:** testes verdes + suíte completa + `tools/check_*`.
- [ ] **Step 5:** commit `feat(conciliacao): casos de uso idempotentes de conciliação`. Revisão dupla (`code-review` + `review-pr`, subagente Sonnet para o cálculo).

---

## Fatia 5 — Tela de conciliação

### Task 9: ViewModel e tela

**Files:** Create `presentation/screen/conciliacao/{ConciliacaoScreen,ConciliacaoViewModel,ConciliacaoUiState}.kt` (+ arquivo de componentes se passar de 500 linhas), rota em `presentation/navigation/`, item em Configurações → Banco de horas; Test: `ConciliacaoViewModelTest`.

- [ ] **Step 1:** testes: `lista_somente_dias_com_retido_ou_divergencia`; `informar_eventos_mostra_app_x_sidia_x_diferenca` (15/10: app 108, oficial 216, diferença 108); `aplicar_exige_previa_confirmada`; `erro_de_dominio_vira_mensagem`.
- [ ] **Step 2:** rodar → FALHAM.
- [ ] **Step 3:** fluxo: lista de dias → dia → formulário de eventos (código, descrição, crédito/débito, saldo) → divergência → decisões → prévia (banco antes → depois) → Aplicar. Estado de carga/erro/vazio; tokens do tema.
- [ ] **Step 4:** testes, catracas, Roborazzi; no aparelho (backup): reproduzir 15/10 e 16/10 do chamado e conferir banco 07h38 e que repetir não duplica; 360dp/2.0×.
- [ ] **Step 5:** commit `feat(conciliacao): tela de conciliação com prévia`.

---

## Fatia 6 — Simulação de pagamento (migração 79 → 80)

### Task 10: divisor e adicionais na versão

**Files:** Create `MIGRATION_79_80.kt`, `Migration79To80Test.kt`; Modify entity/model/repositório/`MeuPontoDatabase.kt`/EditarVersao (mesmo caminho da Task 2).
Colunas em `versoes_jornada`: `divisorHoraMensal INTEGER NOT NULL DEFAULT 200`, `adicionalHoraExtraPercentual INTEGER NOT NULL DEFAULT 50`, `adicionalNoturnoPercentual INTEGER NOT NULL DEFAULT 20`.

- [ ] Passos 1–5 no mesmo molde da Task 2 (teste de migração primeiro; commit `feat(versao): divisor e adicionais para simulação de horas extras`).

### Task 11: simulador

**Files:** Create `domain/usecase/conciliacao/SimularPagamentoHorasExtrasUseCase.kt`; Test: `SimularPagamentoHorasExtrasUseCaseTest`. Reusa `domain/usecase/cargo/ObterSalarioVigenteUseCase`.

**Interfaces:** `suspend operator fun invoke(empregoId: Long, data: LocalDate, minutosDiurnos: Int, minutosNoturnosConvertidos: Int): Result<SimulacaoPagamento>`; `data class SimulacaoPagamento(val valorExtras: Double, val adicionalNoturno: Double, val salarioUsado: Double, val estimativa: Boolean = true)`. Sem cargo na data → `Result.failure` pedindo o salário (padrão das férias).

- [ ] **Step 1:** teste `simula_15_10_com_salario_ficticio`: salário **fictício** 6.000,00, divisor 200, 50%, 213 min (3h33) → `valorExtras ≈ 159,75` (30 × 1,5 × 3,55 h) e, com adicional noturno de 20% sobre 175 min convertidos, `adicionalNoturno ≈ 17,50` (tolerância 0,01); `sem_cargo_pede_salario`; `reajuste_retroativo_muda_so_a_simulacao`.
- [ ] **Step 2:** FALHA. **Step 3:** implementar (`salário ÷ divisor × (1 + adicional) × horas`; rótulo `estimativa`). **Step 4:** PASSA. **Step 5:** commit `feat(conciliacao): simulação de pagamento de horas extras`.
- [ ] **Step 6:** UI mínima na tela de conciliação: bloco "Simulação (estimativa)" e campo para o valor do contracheque; diferença vira divergência, nunca baixa automática (teste no `ConciliacaoViewModelTest`).

---

## Fatia 7 — Reprocessamento seguro

### Task 12: prévia de reprocessamento

**Files:** Create `domain/usecase/conciliacao/PreverReprocessamentoUseCase.kt`; Modify `ConciliacaoViewModel`/tela; Test: `PreverReprocessamentoUseCaseTest`.

**Interfaces:** `suspend operator fun invoke(empregoId: Long, de: LocalDate, ate: LocalDate): Result<List<DiaReprocessado>>`; `data class DiaReprocessado(val data: LocalDate, val retidoGravadoMin: Int, val retidoAtualMin: Int)` — lista só dias em que os dois diferem.

- [ ] **Step 1:** testes: `mudar_modo_de_regra_lista_os_dias_afetados`; `nada_a_reprocessar_devolve_lista_vazia`; `reprocessar_nao_altera_movimentos_existentes`; `confirmar_gera_ajuste_apenas_uma_vez`.
- [ ] **Step 2:** FALHA. **Step 3:** implementar comparando derivado × movimentos; confirmação reaproveita `ConciliarExcedenteUseCase.previa/aplicar`. **Step 4:** PASSA + suíte completa. **Step 5:** commit `feat(conciliacao): reprocessamento com prévia`.

---

## Fechamento do chamado (depois da última fatia)

- [ ] Atualizar `docs/superpowers/plans/plano-correcoes.md`: C-07 → `Implementada`/`OK` após revisão e aparelho; registrar este chamado e dependências com C-23.
- [ ] Resumir no `docs/PLANEJAMENTO.md` e apagar spec/plano grandes (regra do projeto).
- [ ] Retorno do chamado (`PREENCHIMENTO_RETORNO_CHAMADO`): versão alvo = a da próxima publicação; histórico `VALIDADO` com o teste do aparelho. Notas de lançamento só quando o dono avisar que vai publicar.

## Self-review (feito)

- **Cobertura do spec:** G1 (inalterado, `horaEfetiva` já separa) · G2/G3/G4 → Tasks 1–3 · G5 → Tasks 5–6 · G6/G7/G9 → Tasks 7–9 · G8 → Tasks 10–11 · reprocessamento (7.7) → Task 12 · fatia 0 → Task 0.
- **Consistência de tipos:** `ModoLimiteExcedente`, `ParametrosClassificacao`, `HorasDiaClassificadas.retidoMin`, `CategoriaHora`, `TipoMovimentoConciliacao`, `DecisaoConciliacao` usados com os mesmos nomes entre as tarefas.
- **Pontos a confirmar na execução (não presumidos):** o caminho exato do card da Home (Task 4, passo 3); o valor de tolerância na versão do dono (Task 0); `15/10` com tolerância usa 13:27 como retorno considerado (aparece no print).
- **Nota de aritmética:** 15/10 sem tolerância fecha em 899 min físicos (14h59) e retido 213 (3h33); com a tolerância do app (15h10) o retido sobe para 224 (por categoria) ou 310 (`GLOBAL`).
