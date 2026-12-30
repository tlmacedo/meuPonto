# Adequação do app à nova lei da jornada (plano de implementação)

**Objetivo:** o app percebe que a jornada configurada não cabe na regra em vigor desde 16/12/2026 (e na de
16/12/2027), avisa, propõe uma nova versão de jornada com prévia do banco e corrige o divisor mostrado, sem mudar
nenhum dia que a pessoa não tenha aceitado mudar.

**Arquitetura:** os números da lei ficam num objeto de domínio puro (`TabelaParametrosLegais`), resolvido por data.
O saldo continua vindo só da versão de jornada do dia; a tabela alimenta detecção, proposta, divisor e textos. O
aceite cria (ou edita) uma versão numa transação da camada de dados, confere o banco contra a prévia e grava a
decisão na tabela nova `adequacoes_legais`, que acompanha o backup.

**Tecnologias:** Kotlin, Room (hoje na versão 80), Hilt, Compose, JUnit 4 + Robolectric + MockK + Truth, Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-27-adequacao-lei-jornada-design.md` (aprovada pelo dono em 27/12/2026).
Seções citadas aqui como "spec §n".

**Nada deste plano é implementado sem novo pedido do dono.** "Pode sair já" quer dizer só "não espera pendência
externa".

Caminhos de produção são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`; os de teste, a
`app/src/test/java/br/com/tlmacedo/meuponto/`.

## Restrições globais

**Valores da lei (spec §2; só existem em `TabelaParametrosLegais.kt`):**

| Faixa | Limite semanal | Limite diário | Repousos | Divisor | Linhas |
| --- | --- | --- | --- | --- | --- |
| até 15/12/2026 | 44 h = 2.640 min | 8 h = 480 min | 1 | 220 | — |
| 16/12/2026 a 15/12/2027 | 42 h = 2.520 min | 480 min | 2 | 210 | L1, L3, L4, L6 |
| de 16/12/2027 em diante | 40 h = 2.400 min | 480 min | 2 | 200 | L2, L3, L4, L7 |

- Marcos: `EC141_ETAPA_1` = 16/12/2026; `EC141_ETAPA_2` = 16/12/2027.
- Exceção de L5 (8h24 = 504 min por dia): só na etapa 1, com exatamente cinco dias ativos e soma semanal igual a
  2.520 min. É uma condição com nome, não uma constante de 504. Tem um interruptor único (Tarefa 2.1) para sair se a
  certidão do STF não confirmar.
- "Lembrar depois" = 7 dias. Estados: `ACEITA`, `ADIADA`, `DISPENSADA`.
- Padrões que **não** mudam (D11): 492 min por dia, 12 min de pontes, 2.460 no campo semanal, divisor 200 na coluna.

**Regras do projeto que valem em todo PR:**

- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`.
- Suíte completa em todo PR: `./gradlew :app:testDebugUnitTest`, 0 falhas (`ValidarIntegridadeDiaUseCaseTest` falha
  perto da meia-noite; conhecido).
- Migração: `MIGRATION_<N>_<N+1>` em `data/local/database/migration/`, registro em `MeuPontoDatabase.MIGRATIONS`,
  `app/schemas/.../<N+1>.json` gerado, teste na JVM no padrão de `Migration79To80Test`. `<N>` é a versão do banco
  na hora do PR (hoje 80). Os PRs 5 e 9 têm migração e qualquer um pode sair primeiro.
- Tabela nova classificada em `ImpressaoDigitalDadosBackup.TABELAS_INCLUIDAS`; o teste `toda tabela do Room esta
  classificada…` tem de passar.
- Catracas em PR que toca `presentation/`: `tools/check_tokens.sh`, `tools/check_tamanho_arquivos.sh`,
  `tools/check_icones.sh`, `tools/check_textos.sh`.
- Textos visíveis só em `res/values/strings*.xml` (ainda não existe `values-en`). Ícones só `IconesApp`. Cores e
  raios só do tema.
- Tela ou componente novo: skill de design + mockup aprovado pelo dono **antes** do código. Capturas Roborazzi a
  360dp com fonte 2.0× nos temas.
- Flag `ADEQUACAO_LEGAL_HABILITADA = BuildConfig.DEBUG`: desligada na versão publicada até o PR 11.
- Aparelho: backup antes, instalar por cima, restaurar depois, conferir hashes.
- KDoc e comentários em pt-BR. Nenhum dado real em teste ou documento.
- Os PRs de domínio (1 a 7) não tocam `presentation/screen/settings/versoes`, onboarding nem o lote de idiomas.

**Decisões deste plano que a spec deixou em aberto** (estão no relatório ao dono):

1. *Relógio.* `CalcularBancoHorasUseCase` lê `LocalDate.now()` em oito pontos e corta a soma em hoje. Os testes
   fixam hoje com `mockkStatic(LocalDate::class)` (precedente: `HomeUiStateSaldoComTetoTest`). Código de produção
   novo recebe `hoje: LocalDate` por parâmetro.
2. *Cargas desiguais.* Quando o número de dias ativos não muda, a carga proposta de cada dia é
   `min(carga atual, quociente)`. Assim "limite dividido pelos dias" nunca aumenta um dia. Só há divisão igual
   quando algum dia vira folga. A exceção de L5 só vale se a soma final fechar 2.520 min; se não fechar, o app não
   sugere (a pessoa informa).
3. *Divisão não inteira.* Arredonda para baixo; a soma nunca passa do alvo.
4. *Contrato de domínio do estado.* A detecção (PR 4) lê `adequacoes_legais` (PR 5). O modelo `AdequacaoLegal` e a
   interface `AdequacaoLegalRepository` nascem no primeiro dos dois PRs que sair (Tarefa 4.1).
5. *Flag e relatórios.* A constante mora em `presentation/`; os casos de uso de relatório recebem um parâmetro
   booleano com padrão `false`.
6. *Linha "Nova jornada a partir de".* Não aparece para a primeira versão do emprego.
7. *`SaldoDia.isDiaUtil`* não muda no D7 (continua seg–sex pelo calendário); só o esperado vai a zero.

## Foco de revisão

Casos que a spec implica e que nenhum teste da spec §7 cobre. Cada um tem teste na tarefa dona.

| # | Caso | Por que escapa | Tarefa e teste |
| --- | --- | --- | --- |
| F1 | O banco corta a soma em `LocalDate.now()`. Sem relógio fixo, janeiro de 2027 some do cenário e a etapa 2 não é testável | O cenário passa hoje e muda de resultado amanhã | 1.1: `a serie cobre todos os dias ate hoje fixo` |
| F2 | Já existe uma versão com início futuro, criada à mão. A marca `vigente` está nela, não na versão de hoje | Prévia, aceite e desfazer partem de "a versão de hoje é a última" | 7.2, 7.3, 7.4: `com versao posterior …` (três testes) |
| F3 | `ADIADA` seguida de `ACEITA` ou `DISPENSADA` cai no índice único; `lembrarEm` igual a hoje | A spec lista estados, não transições nem a borda | 5.2: `salvar substitui a linha do mesmo marco`; 4.2: `adiada vence no proprio dia` |
| F4 | Cargas desiguais (seg–qui 9 h, sex 8 h) e divisão com resto | "Dividir pelos dias" e "nunca aumenta" se contradizem | 7.1: `cargas desiguais …` (dois testes); `divisao com resto arredonda para baixo` |
| F5 | Redistribuição dentro do limite semanal que passa de 8 h fora de L5 (41 h em seis dias → 8h12 em cinco) | A spec só testa o teto com carga acima do limite | 7.1: `redistribuicao acima de 8 horas nao gera sugestao` |

## Mapa dos PRs

| PR | Conteúdo | Pendência externa | Adversarial | Mockup | Aparelho | Depende de |
| --- | --- | --- | --- | --- | --- | --- |
| 0 | Spec, este plano, `PLANEJAMENTO.md` | Não | Não | Não | Não | — |
| 1 | Testes de caracterização | **Pode sair já** | Não | Não | Não | — |
| 2 | Tabela legal | **Pode sair já** | Não | Não | Não | — |
| 3 | Saldo do dia respeita `ativo` | **Pode sair já** | Sim | Não | Sim (widget, alerta) | — |
| 4 | Detecção | **Pode sair já** | Não | Não | Não | 2 |
| 5 | Estado do aviso (migração) | **Pode sair já** | Sim | Não | Sim (migração) | — |
| 6 | Ponto de entrada da prévia | **Pode sair já** | Sim | Não | Não | 1 |
| 7 | Proposta, prévia, aceite, desfazer | **Pode sair já** | Sim | Não | Não | 1, 4, 5, 6 |
| 8 | Aviso e fluxo (atrás da flag) | Espera mockup aprovado | Não | **Sim** | Sim | 7 |
| 9 | Divisor por data (migração) | **Pode sair já** | Sim | Texto: antes × depois | Sim | 2 |
| 10 | Avisos em Horários/versão; linha nos relatórios | Espera o fim da padronização dessas telas | Não | **Sim** | Sim | 4; flag e textos da 8.1 |
| 11 | Liberação | **Espera a certidão do STF e a decisão do dono de ligar a flag** | Não | Não | Sim (roteiro completo) | 8 e 9 (o 10 pode sair depois) |

Ordem sugerida: 9 e 2 primeiro (o 9 corrige um número errado na versão publicada), depois 1, 3, 5, 4, 6, 7.

---

## PR 1 — Testes de caracterização

Só testes. Grava o comportamento atual do banco e do resumo do dia. O arquivo-ouro gerado aqui **nunca é
regravado** depois: se um PR posterior o fizer mudar, o PR está errado.

### Tarefa 1.1: cenário reutilizável e arquivo-ouro

**Arquivos:**
- Criar: `domain/usecase/legal/CenarioJornada.kt` (teste)
- Criar: `domain/usecase/legal/CaracterizacaoJornadaTest.kt` (teste)
- Criar: `app/src/test/resources/adequacao/serie-etapa1.csv` e `serie-etapa2.csv` (gerados pelo teste na primeira
  execução, conferidos e versionados)

**Interfaces — produz:**

```kotlin
/** Room em memória + repositórios e casos de uso reais. Só auditoria e log entram como mockk(relaxed = true). */
class CenarioJornada(val db: MeuPontoDatabase) {
    var empregoId: Long
    val versoes: VersaoJornadaRepository
    val horarios: HorarioDiaSemanaRepository
    val fechamentos: FechamentoPeriodoRepository
    val calcularBanco: CalcularBancoHorasUseCase
    val obterResumoDia: ObterResumoDiaCompletoUseCase
    val recalcularFechamentos: RecalcularSaldosFechamentosBancoUseCase

    suspend fun semear(ano: Int, cargaDiaMinutos: Int, fechamentoNaJanela: Boolean = false)
    /** Uma linha por dia "data;saldoDiaMinutos;bancoAcumulado" e, ao fim, "F;inicio;fim;saldoAnteriorMinutos". */
    suspend fun retrato(inicio: LocalDate, fim: LocalDate): List<String>
}
```

`saldoDiaMinutos` vem de `obterResumoDia(empregoId, data).saldoDiaMinutos`; `bancoAcumulado`, de
`calcularBanco.calcularSerieBancoHistoricoNoIntervalo`; os fechamentos, de `fechamentos.buscarFechamentosBancoHoras`
depois de `recalcularFechamentos(empregoId)`.

**`semear(ano, cargaDiaMinutos)` grava (sintético, sem nomes reais):**

- emprego "E" **com a linha de `configuracoes_emprego`** (sem ela o banco cai no caminho sem contexto do dia,
  `CalcularBancoHorasUseCase.kt:562–571`, e o cenário caracterizaria o caminho errado); uma versão desde 01/10/`ano`, seg–sex ativos com `cargaDiaMinutos`, sábado e domingo com
  `ativo = false` e carga 0, acréscimo de pontes 0, banco de horas habilitado com ciclo desde 01/10/`ano`;
- pontos em todo dia de seg a sex de 01/10/`ano` até o hoje fixo: 08:00, 12:00, 13:00 e saída em
  `13:00 + (cargaDiaMinutos − 240)` (saldo 0). Toda quarta a saída é 30 min depois; toda segunda, 10 min antes;
- feriados nacionais 02/11, 25/12 e 01/01 (sem ponto);
- uma ausência que abona o dia em 10/11 e uma falta injustificada em 18/12 (ou no dia útil seguinte), sem ponto;
- um ajuste de saldo de +60 min em 20/11 (ou no dia útil seguinte);
- um fechamento `BANCO_HORAS` de 01/10 a 31/10. Com `fechamentoNaJanela = true`, mais um de 01/12 a 31/12.

Etapa 1: `semear(2026, 528)` com hoje fixo em 31/01/2027. Etapa 2: `semear(2027, 504)` com hoje fixo em 30/01/2028.
Os dois são domingos, para o dia em andamento não entrar na conta.

- [ ] **Passo 1: escrever os testes**

```kotlin
@RunWith(AndroidJUnit4::class) @Config(sdk = [35])
class CaracterizacaoJornadaTest {
    // @Before: Room.inMemoryDatabaseBuilder(...); mockkStatic(LocalDate::class); @After: unmockkStatic + db.close()

    @Test fun `a serie cobre todos os dias ate hoje fixo`() = runTest {          // F1
        every { LocalDate.now() } returns LocalDate.of(2027, 1, 31)
        cenario.semear(2026, 528)
        val linhas = cenario.retrato(LocalDate.of(2026, 10, 1), LocalDate.of(2027, 1, 31))
        assertThat(linhas.filterNot { it.startsWith("F;") }).hasSize(123)       // 31 + 30 + 31 + 31
        assertThat(linhas.any { it.startsWith("2027-01-29;") }).isTrue()
    }

    @Test fun `etapa 1 sem aceite bate com o arquivo-ouro`() = runTest {
        every { LocalDate.now() } returns LocalDate.of(2027, 1, 31)
        cenario.semear(2026, 528)
        assertThat(cenario.retrato(LocalDate.of(2026, 10, 1), LocalDate.of(2027, 1, 31)))
            .isEqualTo(lerOuro("adequacao/serie-etapa1.csv"))
    }

    @Test fun `etapa 2 sem aceite bate com o arquivo-ouro`() = runTest {
        every { LocalDate.now() } returns LocalDate.of(2028, 1, 30)
        cenario.semear(2027, 504)
        assertThat(cenario.retrato(LocalDate.of(2027, 10, 1), LocalDate.of(2028, 1, 30)))
            .isEqualTo(lerOuro("adequacao/serie-etapa2.csv"))
    }

    @Test fun `dias ancora conferidos a mao`() = runTest {
        every { LocalDate.now() } returns LocalDate.of(2027, 1, 31)
        cenario.semear(2026, 528)
        suspend fun saldo(d: LocalDate) = cenario.obterResumoDia(cenario.empregoId, d).saldoDiaMinutos
        assertThat(saldo(LocalDate.of(2026, 10, 6))).isEqualTo(0)    // terça comum
        assertThat(saldo(LocalDate.of(2026, 10, 7))).isEqualTo(30)   // quarta
        assertThat(saldo(LocalDate.of(2026, 10, 5))).isEqualTo(-10)  // segunda
        assertThat(saldo(LocalDate.of(2026, 10, 10))).isEqualTo(0)   // sábado desativado
    }
}
```

- [ ] **Passo 2: rodar** `./gradlew :app:testDebugUnitTest --tests "*.CaracterizacaoJornadaTest"`. Esperado: os dois
  testes de arquivo-ouro falham por arquivo ausente; os outros dois passam. Se um dia âncora não bater, **pare e
  relate** (a regra de tolerância pode deslocar o valor); não ajuste o número para passar. Pare e relate também se
  `mockkStatic(LocalDate::class)` não conviver com Robolectric e Room: o precedente é teste de JVM pura.
- [ ] **Passo 3: gerar os dois arquivos-ouro** a partir de `retrato`, conferir à mão outubro (segundas −10, quartas
  +30, demais 0) e versionar.
- [ ] **Passo 4: rodar de novo.** Esperado: 4 testes, 0 falhas. Depois a suíte completa.
- [ ] **Passo 5: commit** `test(jornada): caracterização do banco e do resumo do dia de outubro a janeiro`.

---

## PR 2 — Tabela legal

Domínio puro, sem uso. Critério de aceite 7 da spec: nenhum número de lei fora deste arquivo.

### Tarefa 2.1: `ParametrosLegaisJornada`, `MarcoLegal`, `TabelaParametrosLegais`

**Arquivos:**
- Criar: `domain/model/legal/ParametrosLegaisJornada.kt`, `domain/model/legal/MarcoLegal.kt`,
  `domain/model/legal/TabelaParametrosLegais.kt`
- Criar (teste): `domain/model/legal/TabelaParametrosLegaisTest.kt`

**Interfaces — produz:**

```kotlin
data class ParametrosLegaisJornada(
    val vigenteDesde: LocalDate,
    val limiteSemanalMinutos: Int,
    val limiteDiarioMinutos: Int,
    val repousosSemanais: Int,
    val divisorJornadaCheia: Int
)

enum class MarcoLegal(val data: LocalDate) {
    EC141_ETAPA_1(LocalDate.of(2026, 12, 16)),
    EC141_ETAPA_2(LocalDate.of(2027, 12, 16));
    companion object { fun maisRecenteAte(hoje: LocalDate): MarcoLegal? }
}

object TabelaParametrosLegais {
    /** Interruptor único da exceção de L5. Vai a false se a certidão do STF não confirmar (PR 11). */
    const val EXCECAO_CINCO_DIAS_HABILITADA: Boolean = true
    fun em(data: LocalDate): ParametrosLegaisJornada
    /** L5: etapa 1, cinco dias ativos e soma igual ao limite semanal. Só orienta a sugestão. */
    fun permiteAcimaDoLimiteDiario(marco: MarcoLegal, diasAtivos: Int, somaSemanalMinutos: Int): Boolean
}
```

A primeira faixa usa `vigenteDesde = LocalDate.MIN`. Cada valor leva em comentário a linha da spec §2 (L1…L7).

- [ ] **Passo 1: teste que falha**

```kotlin
@Test fun `valores por data`() {
    fun em(a: Int, m: Int, d: Int) = TabelaParametrosLegais.em(LocalDate.of(a, m, d))
    val antes = ParametrosLegaisJornada(LocalDate.MIN, 2640, 480, 1, 220)
    val etapa1 = ParametrosLegaisJornada(LocalDate.of(2026, 12, 16), 2520, 480, 2, 210)
    val etapa2 = ParametrosLegaisJornada(LocalDate.of(2027, 12, 16), 2400, 480, 2, 200)
    assertThat(em(1990, 1, 1)).isEqualTo(antes)
    assertThat(em(2026, 12, 15)).isEqualTo(antes)
    assertThat(em(2026, 12, 16)).isEqualTo(etapa1)
    assertThat(em(2027, 12, 15)).isEqualTo(etapa1)
    assertThat(em(2027, 12, 16)).isEqualTo(etapa2)
}
@Test fun `marco mais recente ate hoje`() {
    assertThat(MarcoLegal.maisRecenteAte(LocalDate.of(2026, 12, 15))).isNull()
    assertThat(MarcoLegal.maisRecenteAte(LocalDate.of(2026, 12, 16))).isEqualTo(MarcoLegal.EC141_ETAPA_1)
    assertThat(MarcoLegal.maisRecenteAte(LocalDate.of(2027, 12, 16))).isEqualTo(MarcoLegal.EC141_ETAPA_2)
}
@Test fun `excecao dos cinco dias so vale na etapa 1 com cinco dias e 42 horas`() {
    val p = TabelaParametrosLegais::permiteAcimaDoLimiteDiario
    assertThat(p(MarcoLegal.EC141_ETAPA_1, 5, 2520)).isTrue()
    assertThat(p(MarcoLegal.EC141_ETAPA_1, 4, 2520)).isFalse()
    assertThat(p(MarcoLegal.EC141_ETAPA_1, 5, 2460)).isFalse()
    assertThat(p(MarcoLegal.EC141_ETAPA_2, 5, 2400)).isFalse()
}
```

- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.TabelaParametrosLegaisTest"` → falha de compilação.
- [ ] **Passo 3: implementar.** **Passo 4:** rodar → 3 testes, 0 falhas.
- [ ] **Passo 5: commit** `feat(jornada): tabela de parâmetros legais por data`.

---

## PR 3 — Saldo do dia respeita `ativo` (D7)

Fora da flag. Muda o número só de quem tem dia de segunda a sexta desativado com carga guardada. Telas afetadas
(vão na descrição do PR): semana do widget (`WidgetUpdateWorker.kt:153`, por `CalcularSaldoSemanalUseCase`) e alerta
de saldo (`AlertaJornadaESaldoWorker.kt:52`). `CalcularSaldoPeriodoUseCase` usa o caso de uso e ninguém o chama.

### Tarefa 3.1: dia desativado vale zero

**Arquivos:**
- Alterar: `domain/usecase/saldo/CalcularSaldoDiaUseCase.kt:72–80`
- Alterar (teste): `domain/usecase/saldo/CalcularSaldoDiaUseCaseTest.kt`

**Interfaces:** nenhuma assinatura muda. Regra: `horarioDia?.ativo == false` → carga efetiva 0. `horarioDia == null`
mantém o caminho atual (carga da versão, depois 480). `isDiaUtil` e a presunção de sábado e domingo (`:162–164`)
não mudam.

- [ ] **Passo 1: testes que falham** (versão com acréscimo de 12 min; terça 22/12/2026; sábado 19/12/2026)

```kotlin
@Test fun `dia util desativado com carga guardada espera zero`()  // horário terça ativo=false, carga 492, sem ponto
    // esperadoMinutos == 0, saldoMinutos == 0
@Test fun `dia util desativado com ponto vira saldo positivo`()    // pontos 08:00 e 12:00
    // trabalhadoMinutos == 240, esperadoMinutos == 0, saldoMinutos == 240
@Test fun `dia util ativo continua com carga mais acrescimo`()     // ativo=true, carga 492 → esperadoMinutos == 504
@Test fun `sem linha de horario usa a carga da versao`()           // buscarPorVersaoEDia e buscarPorEmpregoEDia = null,
    // versao.cargaHorariaDiariaMinutos = 480 → esperadoMinutos == 492
@Test fun `sabado ativo continua esperando zero`()                 // sábado ativo=true, carga 240 → esperadoMinutos == 0
```

- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.CalcularSaldoDiaUseCaseTest"` → os dois primeiros
  falham (esperado 504 em vez de 0); os outros três passam.
- [ ] **Passo 3: implementar**, com comentário sobre o D7. **Passo 4:** rodar → 0 falhas; suíte completa; o
  arquivo-ouro do PR 1 não muda.
- [ ] **Passo 5: commit** `fix(saldo): dia desativado vale zero no saldo semanal e no alerta`.
- [ ] **Aparelho (com backup):** widget (dia, semana, mês) antes × depois; sem dia útil desativado os números são
  iguais.

---

## PR 4 — Detecção

Somente leitura. Ninguém chama ainda.

### Tarefa 4.1: contrato de domínio do estado (entra aqui ou no PR 5, o que sair primeiro)

**Arquivos:**
- Criar: `domain/model/legal/AdequacaoLegal.kt`, `domain/repository/AdequacaoLegalRepository.kt`

**Interfaces — produz:**

```kotlin
enum class EstadoAdequacao { ACEITA, ADIADA, DISPENSADA }
enum class MotivoDispensa { NORMA_COLETIVA, ESCALA_ESPECIAL, CONTRATO_PUBLICO, JA_AJUSTEI, OUTRO }

data class AdequacaoLegal(
    val id: Long = 0,
    val empregoId: Long,
    val marco: MarcoLegal,
    val estado: EstadoAdequacao,
    val motivoDispensa: MotivoDispensa? = null,
    val lembrarEm: LocalDate? = null,
    val versaoJornadaId: Long? = null,
    val horariosAnteriores: String? = null,
    val decididoEm: LocalDateTime
)

interface AdequacaoLegalRepository {
    suspend fun buscar(empregoId: Long, marco: MarcoLegal): AdequacaoLegal?
    fun observar(empregoId: Long, marco: MarcoLegal): Flow<AdequacaoLegal?>
    /** Substitui a linha do mesmo emprego e marco. */
    suspend fun salvar(adequacao: AdequacaoLegal): Long
    suspend fun excluir(empregoId: Long, marco: MarcoLegal)
    suspend fun listarTodas(): List<AdequacaoLegal>
}
```

Sem implementação nem vínculo Hilt neste PR. Se o Hilt reclamar do vínculo ausente, o PR 4 espera o PR 5.

- [ ] Criar os dois arquivos, `./gradlew :app:compileDebugKotlin`, commit `feat(jornada): contrato do estado da adequação legal`.

### Tarefa 4.2: `AvaliarAdequacaoLegalUseCase`

**Arquivos:**
- Criar: `domain/model/legal/ResultadoAdequacao.kt`, `domain/usecase/legal/JornadaSemanal.kt`,
  `domain/usecase/legal/AvaliarAdequacaoLegalUseCase.kt`
- Criar (teste): `domain/usecase/legal/AvaliarAdequacaoLegalUseCaseTest.kt`

**Interfaces — consome:** `TabelaParametrosLegais.em`, `MarcoLegal.maisRecenteAte` (2.1); `AdequacaoLegalRepository.buscar`
(4.1); `EmpregoRepository.buscarPorId`; `VersaoJornadaRepository.buscarPorEmpregoEData`;
`HorarioDiaSemanaRepository.buscarPorVersaoJornada`.

**Interfaces — produz:**

```kotlin
data class JornadaSemanal(val somaMinutos: Int, val diasComExpediente: Int) {
    val diasSemExpediente: Int get() = 7 - diasComExpediente
}
/** Mesma conta do banco: nos dias ativos com carga > 0, carga + acréscimo de pontes (D5). */
fun calcularJornadaSemanal(versao: VersaoJornada, horarios: List<HorarioDiaSemana>): JornadaSemanal

enum class MotivoPendencia { CARGA_ACIMA_DO_LIMITE, MENOS_DE_DOIS_REPOUSOS }
sealed interface ResultadoAdequacao {
    data object NadaAFazer : ResultadoAdequacao
    data class Pendencia(
        val marco: MarcoLegal,
        val motivos: Set<MotivoPendencia>,
        val versao: VersaoJornada,
        val horarios: List<HorarioDiaSemana>,
        val jornada: JornadaSemanal,
        val parametros: ParametrosLegaisJornada
    ) : ResultadoAdequacao
}

class AvaliarAdequacaoLegalUseCase @Inject constructor(
    private val empregoRepository: EmpregoRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val horarioDiaSemanaRepository: HorarioDiaSemanaRepository,
    private val adequacaoLegalRepository: AdequacaoLegalRepository
) { suspend operator fun invoke(empregoId: Long, hoje: LocalDate): ResultadoAdequacao }
```

Ordem das regras (spec §5.5): sem marco até hoje → `NadaAFazer`; emprego com `dataTerminoTrabalho` anterior ao marco
→ `NadaAFazer`; linha `ACEITA` ou `DISPENSADA` → `NadaAFazer`; `ADIADA` com `lembrarEm > hoje` → `NadaAFazer`
(vence quando `hoje >= lembrarEm`); sem versão que valha hoje → `NadaAFazer`; depois compara com
`TabelaParametrosLegais.em(hoje)`: `soma > limiteSemanalMinutos` e `diasSemExpediente < repousosSemanais`.

- [ ] **Passo 1: testes que falham** (repositórios em `mockk`; `E1` = 16/12/2026, `E2` = 16/12/2027; "5×528" quer
  dizer seg–sex ativos com 528 min, sábado e domingo desativados)

| Teste | Configuração | Hoje | Esperado |
| --- | --- | --- | --- |
| `44 horas em seis dias` | 6×440, pontes 0 | E1 | `Pendencia`, motivos = os dois, soma 2640, dias sem expediente 1 |
| `44 horas em cinco dias` | 5×528 | E1 | motivos = {CARGA_ACIMA_DO_LIMITE} |
| `42 horas em cinco dias` | 5×504 | E1 / E2 | `NadaAFazer` / {CARGA_ACIMA_DO_LIMITE} |
| `8h12 sem pontes` | 5×492, pontes 0 (2460) | E1 / E2 | `NadaAFazer` / {CARGA…} |
| `8h12 com 12 de pontes` | 5×492, pontes 12 (2520) | E1 / E2 | `NadaAFazer` / {CARGA…} |
| `exemplo de 8h14` | 5×494, pontes 0 (2470) | E1 / E2 | `NadaAFazer` / {CARGA…}, soma 2470, limite 2400 |
| `exemplo de 8h14 com pontes` | 5×494, pontes 12 (2530) | E1 | {CARGA…} |
| `40 horas` | 5×480 | E2 | `NadaAFazer` |
| `36 horas em seis dias` | 6×360 (2160) | E1 | motivos = {MENOS_DE_DOIS_REPOUSOS} |
| `dia ativo com carga zero conta como folga` | 5×480 + sábado ativo, carga 0 | E2 | `NadaAFazer` |
| `antes do marco nada aparece` | 6×440 | 15/12/2026 | `NadaAFazer` |
| `emprego encerrado antes do marco` | 6×440, término 30/11/2026 | E1 | `NadaAFazer` |
| `sem versao hoje` | `buscarPorEmpregoEData` = null | E1 | `NadaAFazer` |
| `aceita e dispensada encerram` | 6×440 + linha `ACEITA` / `DISPENSADA` | E1 | `NadaAFazer` |
| `adiada nao vencida` | linha `ADIADA`, `lembrarEm` 23/12/2026 | 22/12/2026 | `NadaAFazer` |
| `adiada vence no proprio dia` (F3) | idem | 23/12/2026 | `Pendencia` |
| `marco anterior sem decisao fica superado` | 5×504, linha `DISPENSADA` só da etapa 1 | E2 | `Pendencia` com marco `EC141_ETAPA_2` |

- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.AvaliarAdequacaoLegalUseCaseTest"` → falha de compilação.
- [ ] **Passo 3: implementar.** **Passo 4:** rodar → 17 testes, 0 falhas.
- [ ] **Passo 5: commit** `feat(jornada): detecção de jornada fora da regra em vigor`.

---

## PR 5 — Estado do aviso (`adequacoes_legais`)

Migração `<N>→<N+1>`. Revisão adversarial. Aparelho: instalar por cima com backup e conferir `PRAGMA user_version`.

### Tarefa 5.1: entidade, DAO, migração e schema

**Arquivos:**
- Criar: `data/local/database/entity/AdequacaoLegalEntity.kt`, `data/local/database/dao/AdequacaoLegalDao.kt`,
  `data/local/database/migration/MIGRATION_<N>_<N+1>.kt`
- Alterar: `data/local/database/MeuPontoDatabase.kt` (entidade, `version`, `abstract fun adequacaoLegalDao()`,
  `MIGRATIONS`), `di/DatabaseModule.kt` (`provideAdequacaoLegalDao`)
- Gerado: `app/schemas/br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase/<N+1>.json`
- Criar (teste): `data/local/database/migration/Migration<N>To<N+1>Test.kt`

**Interfaces — produz** (a entidade guarda `marco`, `estado` e `motivoDispensa` como `String`, para tolerar valor
desconhecido de versão futura; datas como nas outras tabelas):

```sql
CREATE TABLE IF NOT EXISTS `adequacoes_legais` (
  `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `empregoId` INTEGER NOT NULL, `marco` TEXT NOT NULL,
  `estado` TEXT NOT NULL, `motivoDispensa` TEXT, `lembrarEm` TEXT, `versaoJornadaId` INTEGER,
  `horariosAnteriores` TEXT, `decididoEm` TEXT NOT NULL,
  FOREIGN KEY(`empregoId`) REFERENCES `empregos`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
  FOREIGN KEY(`versaoJornadaId`) REFERENCES `versoes_jornada`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL);
CREATE UNIQUE INDEX IF NOT EXISTS `index_adequacoes_legais_empregoId_marco` ON `adequacoes_legais` (`empregoId`, `marco`);
CREATE INDEX IF NOT EXISTS `index_adequacoes_legais_versaoJornadaId` ON `adequacoes_legais` (`versaoJornadaId`);
```

O SQL da migração é copiado do `<N+1>.json` gerado; se divergir do bloco acima, vale o gerado e a diferença vai no PR.

```kotlin
@Dao interface AdequacaoLegalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun salvar(entidade: AdequacaoLegalEntity): Long
    @Query("SELECT * FROM adequacoes_legais WHERE empregoId = :empregoId AND marco = :marco")
    suspend fun buscar(empregoId: Long, marco: String): AdequacaoLegalEntity?
    @Query("SELECT * FROM adequacoes_legais WHERE empregoId = :empregoId AND marco = :marco")
    fun observar(empregoId: Long, marco: String): Flow<AdequacaoLegalEntity?>
    @Query("DELETE FROM adequacoes_legais WHERE empregoId = :empregoId AND marco = :marco")
    suspend fun excluir(empregoId: Long, marco: String)
    @Query("SELECT * FROM adequacoes_legais ORDER BY id") suspend fun listarTodas(): List<AdequacaoLegalEntity>
}
```

- [ ] **Passo 1: teste de migração que falha** (padrão `Migration79To80Test`)

```kotlin
@Test fun `cria adequacoes_legais vazia e preserva as versoes`()
    // createDatabase(banco, N): 1 emprego, 2 versões; runMigrationsAndValidate(banco, N+1, true, MIGRATION_N_N1)
    // linhas de versoes_jornada idênticas; SELECT COUNT(*) FROM adequacoes_legais == 0
@Test fun `indice unico por emprego e marco`()
    // segundo INSERT com o mesmo (empregoId, marco) lança SQLiteConstraintException
@Test fun `apagar o emprego apaga a linha e apagar a versao anula o vinculo`()
    // PRAGMA foreign_keys=ON; DELETE da versão → versaoJornadaId IS NULL; DELETE do emprego → 0 linhas
```

- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.Migration<N>To<N+1>Test"` → falha de compilação.
- [ ] **Passo 3: implementar** e gerar o schema (`./gradlew :app:compileDebugKotlin`). **Passo 4:** rodar → 3 testes, 0 falhas.
- [ ] **Passo 5: commit** `feat(db): tabela adequacoes_legais (migração <N>→<N+1>)`.

### Tarefa 5.2: repositório, impressão digital do backup e exportação

**Arquivos:**
- Criar: `data/mapper/AdequacaoLegalMapper.kt`, `data/repository/AdequacaoLegalRepositoryImpl.kt`
- Alterar: `di/RepositoryModule.kt`; `domain/usecase/backup/ImpressaoDigitalDadosBackup.kt` (`"adequacoes_legais"`
  em `TABELAS_INCLUIDAS`, em ordem alfabética); `domain/model/privacidade/ExportacaoDados.kt`
  (`AdequacaoLegalExportDto` e campo `adequacoesLegais` em `ExportacaoDadosDto`);
  `domain/usecase/privacidade/ExportarDadosUseCase.kt` (novo parâmetro `adequacaoLegalRepository`)
- Criar (teste): `data/repository/AdequacaoLegalRepositoryImplTest.kt`, `data/repository/BackupAdequacoesLegaisTest.kt`
  (molde de `BackupJustificativasDiaTest`)
- Alterar (teste): `domain/usecase/privacidade/ExportarDadosUseCaseTest.kt`

**Interfaces — consome:** `AdequacaoLegalDao` (5.1), `AdequacaoLegalRepository` (4.1). **Produz:**
`fun AdequacaoLegalEntity.toDomainOrNull(): AdequacaoLegal?` (nulo se `marco` ou `estado` for desconhecido) e
`fun AdequacaoLegal.toEntity(): AdequacaoLegalEntity`.

- [ ] **Passo 1: testes que falham**

```kotlin
// AdequacaoLegalRepositoryImplTest (Room em memória)
@Test fun `salvar substitui a linha do mesmo marco`() = runTest {                      // F3
    repo.salvar(adiada(lembrarEm = LocalDate.of(2026, 12, 23)))
    repo.salvar(aceita(versaoJornadaId = versaoId))
    assertThat(repo.listarTodas()).hasSize(1)
    val linha = repo.buscar(empregoId, MarcoLegal.EC141_ETAPA_1)!!
    assertThat(linha.estado).isEqualTo(EstadoAdequacao.ACEITA)
    assertThat(linha.lembrarEm).isNull()
}
@Test fun `marcos diferentes convivem`()            // etapa 1 DISPENSADA + etapa 2 ADIADA → 2 linhas
@Test fun `marco desconhecido e ignorado na leitura`() // linha com marco "X" via DAO → listarTodas() vazio
// BackupAdequacoesLegaisTest
@Test fun `backup da versao anterior abre com a tabela vazia`()
// ExportarDadosUseCaseTest
@Test fun `exportacao inclui as adequacoes legais`() // JSON contém "adequacoesLegais" com marco, estado e decididoEm
```

- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.AdequacaoLegalRepositoryImplTest" --tests "*.BackupAdequacoesLegaisTest" --tests "*.ExportarDadosUseCaseTest" --tests "*.ImpressaoDigitalDadosBackupTest"`
  → falha de compilação; `ImpressaoDigitalDadosBackupTest` falha por tabela não classificada.
- [ ] **Passo 3: implementar.** **Passo 4:** rodar → 0 falhas; suíte completa.
- [ ] **Passo 5: commit** `feat(jornada): estado da adequação no banco, no backup e na exportação`.

---

## PR 6 — Ponto de entrada da prévia

Único PR que toca arquivo de cálculo existente antes da liberação. Sem mudança de resultado: o arquivo-ouro do PR 1
tem de continuar idêntico. Revisão adversarial.

### Tarefa 6.1: `CalcularBancoHorasUseCase` aceita a jornada por parâmetro

**Arquivos:**
- Criar: `domain/model/JornadaInformada.kt`
- Alterar: `domain/usecase/ponto/CalcularBancoHorasUseCase.kt`
- Criar (teste): `domain/usecase/legal/BancoComJornadaInformadaTest.kt`

**Interfaces — produz:**

```kotlin
/** Versões e horários usados no lugar dos gravados. Serve só à prévia. */
data class JornadaInformada(
    val versoes: List<VersaoJornada>,
    val horariosPorVersaoId: Map<Long, List<HorarioDiaSemana>>
)

suspend fun calcularBancoHistoricoAteData(empregoId: Long, ateData: LocalDate, jornada: JornadaInformada? = null): Int
suspend fun calcularParaPeriodo(empregoId: Long, dataInicio: LocalDate, dataFim: LocalDate,
                                jornada: JornadaInformada? = null): ResultadoBancoHoras
```

O parâmetro desce por `calcularBancoHorasParaPeriodo` até `calcularBancoHorasInterno`. Com `jornada == null`, tudo
como hoje. Com `jornada`: a lista de versões (`:478`) e os horários (`:479–481`) vêm dela, e a versão `vigente`
(`:209` e `:442`) é `jornada.versoes.firstOrNull { it.vigente }`. `calcular`, `invoke`, `calcularCicloAteData` e
`calcularSerieBancoHistoricoNoIntervalo` não ganham o parâmetro. A Home mostra `calcularBancoHistoricoAteData`
(`HomeSaldoBancoHoras.kt:101`); a prévia usa a mesma função. Dia sem versão na lista informada cai no caminho atual
(`:571`); o fluxo garante cobertura porque a versão nova nunca começa antes da versão de hoje.

- [ ] **Passo 1: testes que falham** (sobre `CenarioJornada`, hoje fixo em 31/01/2027, `semear(2026, 528)`)

```kotlin
@Test fun `jornada informada igual a gravada devolve o mesmo banco`() = runTest {
    val gravada = JornadaInformada(
        versoes = cenario.versoes.buscarPorEmprego(id),
        horariosPorVersaoId = /* buscarPorVersaoJornada de cada versão */)
    val hoje = LocalDate.of(2027, 1, 31)
    assertThat(cenario.calcularBanco.calcularBancoHistoricoAteData(id, hoje, gravada))
        .isEqualTo(cenario.calcularBanco.calcularBancoHistoricoAteData(id, hoje))
    assertThat(cenario.calcularBanco.calcularParaPeriodo(id, LocalDate.of(2026, 10, 1), hoje, gravada))
        .isEqualTo(cenario.calcularBanco.calcularParaPeriodo(id, LocalDate.of(2026, 10, 1), hoje))
}
@Test fun `jornada informada com carga menor muda so a janela`() = runTest {
    // versão informada extra desde 16/12/2026 com 5×504 (id -1), anterior com dataFim 15/12/2026
    // banco até 15/12/2026 igual ao gravado; banco até 31/01/2027 = gravado + 744   (31 dias × 24 min)
}
@Test fun `sem parametro o arquivo-ouro continua igual`()   // reexecuta a comparação da Tarefa 1.1
```

- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.BancoComJornadaInformadaTest"` → falha de compilação.
- [ ] **Passo 3: implementar.** **Passo 4:** rodar → 3 testes, 0 falhas; `--tests "*.CaracterizacaoJornadaTest"` e
  `--tests "*.CalcularBancoHorasUseCaseTest"` sem mudança; suíte completa. Se 744 não bater, pare e relate.
- [ ] **Passo 5: commit** `refactor(banco): cálculo aceita versões e horários por parâmetro`.

---

## PR 7 — Proposta, prévia, aceite e desfazer

Domínio e dados. Ninguém chama ainda. Revisão adversarial. Depende de 1, 4, 5 e 6.

### Tarefa 7.1: `MontarPropostaAdequacaoUseCase` (puro)

**Arquivos:**
- Criar: `domain/model/legal/PropostaAdequacao.kt`, `domain/usecase/legal/MontarPropostaAdequacaoUseCase.kt`
- Criar (teste): `domain/usecase/legal/MontarPropostaAdequacaoUseCaseTest.kt`

**Interfaces — consome:** `ResultadoAdequacao.Pendencia` (4.2), `TabelaParametrosLegais.permiteAcimaDoLimiteDiario` (2.1).
**Produz:**

```kotlin
data class DiaProposto(val diaSemana: DiaSemana, val ativo: Boolean, val cargaHorariaMinutos: Int, val saidaIdeal: LocalTime?)
data class PropostaAdequacao(
    val marco: MarcoLegal,
    val versaoOrigem: VersaoJornada,
    val dataInicioPadrao: LocalDate,      // max(marco.data, versaoOrigem.dataInicio)
    val dias: List<DiaProposto>,          // sempre os sete dias
    val folgasAEscolher: Int,             // quantos dias ainda precisam virar folga
    val temSugestao: Boolean,             // false: cargas atuais, a pessoa informa
    val usaExcecaoCincoDias: Boolean      // a tela mostra as condições de L5
)
class MontarPropostaAdequacaoUseCase @Inject constructor() {
    operator fun invoke(pendencia: ResultadoAdequacao.Pendencia, diasQueViramFolga: Set<DiaSemana> = emptySet()): PropostaAdequacao
}
```

Regras, na ordem:
1. Dias ativos = ativos com carga > 0, menos `diasQueViramFolga`. Dia que vira folga: `ativo = false`, carga 0.
2. `folgasAEscolher = max(0, repousosSemanais − (7 − diasAtivos))`. Se for maior que zero: `temSugestao = false`,
   cargas atuais.
3. `alvo = min(soma semanal atual, limiteSemanalMinutos)`; `quociente = alvo / diasAtivos` (divisão inteira).
4. Valor de cada dia (carga + acréscimo): sem dia virando folga, `min(atual, quociente)`; com dia virando folga,
   `quociente` em todos.
5. Se algum valor passa de 480, só vale com `permiteAcimaDoLimiteDiario(marco, diasAtivos, soma dos valores do
   passo 4)`. A exceção olha a soma **final**: semana que não fecha 42 h não ganha 8h24. Sem a exceção:
   `temSugestao = false`, cargas atuais.
6. Carga gravada = valor do passo 4 menos o acréscimo de pontes. `saidaIdeal` anda a mesma diferença (nova − antiga);
   nula continua nula.

- [ ] **Passo 1: testes que falham** (pontes 0, salvo indicação; "cargas" = carga de cada dia ativo)

| Teste | Entrada | Esperado |
| --- | --- | --- |
| `44 horas em seis dias pede a folga` | 6×440, etapa 1 | `folgasAEscolher == 1`, `temSugestao == false`, cargas 440 |
| `44 em seis com sabado de folga chega a 8h24` | idem + `{SABADO}` | cinco dias com 504, sábado `ativo=false` carga 0, `usaExcecaoCincoDias == true` |
| `44 em cinco na etapa 1` | 5×528 | 5×504, `usaExcecaoCincoDias == true` |
| `44 em cinco na etapa 2` | 5×528, etapa 2 | 5×480, `usaExcecaoCincoDias == false` |
| `exemplo de 8h14 na etapa 2` | 5×494, etapa 2 | 5×480, `dataInicioPadrao == 2027-12-16` |
| `pontes saem da carga` | 5×494, pontes 12, etapa 1 | 5×492 (504 − 12), `usaExcecaoCincoDias == true` |
| `quatro dias com 44 horas nao gera sugestao` | 4×660, etapa 1 | `temSugestao == false`, cargas 660 |
| `36 horas em seis vira 7h12 em cinco` | 6×360 + `{SABADO}` | 5×432, soma 2160, sem exceção |
| `redistribuicao acima de 8 horas nao gera sugestao` (F5) | 6×410 (2460) + `{SABADO}`, etapa 1 | `temSugestao == false` (492 > 480 e soma ≠ 2520) |
| `cargas desiguais nunca aumentam um dia` (F4) | seg–qui 540, sex 420 (2580), etapa 2 | seg–qui 480, sex 420; soma 2340 ≤ 2400 |
| `cargas desiguais nao ganham 8h24 sem fechar 42 horas` (F4) | seg–qui 540, sex 480 (2640), etapa 1 | `temSugestao == false` (4×504 + 480 = 2496 ≠ 2520), cargas atuais |
| `divisao com resto arredonda para baixo` (F4) | cinco dias de 362 e sábado 361 (2171) + `{SABADO}` | 5×434, soma 2170 ≤ 2171 |
| `saida ideal acompanha a carga` | 5×528, saída 17:48, etapa 1 | saída 17:24 |
| `inicio padrao e o da versao quando posterior` | versão desde 01/01/2027, etapa 1 | `dataInicioPadrao == 2027-01-01` |

- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.MontarPropostaAdequacaoUseCaseTest"` → falha de compilação.
- [ ] **Passo 3: implementar.** **Passo 4:** rodar → 14 testes, 0 falhas.
- [ ] **Passo 5: commit** `feat(jornada): proposta de nova jornada dentro da regra`.

### Tarefa 7.2: `SimularAdequacaoUseCase` (prévia)

**Arquivos:**
- Criar: `domain/model/legal/PreviaAdequacao.kt`, `domain/usecase/legal/SimularAdequacaoUseCase.kt`
- Criar (teste): `domain/usecase/legal/SimularAdequacaoUseCaseTest.kt`

**Interfaces — consome:** `PropostaAdequacao` (7.1); `calcularBancoHistoricoAteData(…, jornada)` (6.1);
`FechamentoPeriodoRepository.buscarFechamentosBancoHoras`; `AusenciaRepository.buscarPorPeriodo`;
`ConciliacaoRepository.listarMovimentosPorPeriodo`. **Produz:**

```kotlin
data class PreviaAdequacao(
    val dataInicio: LocalDate,
    val bancoAntesMinutos: Int,
    val bancoDepoisMinutos: Int,
    val diasRecalculados: Int,             // de dataInicio a hoje, inclusive
    val editaVersaoExistente: Boolean,     // dataInicio == início da versão de hoje
    val temCicloFechadoNaJanela: Boolean,
    val temAusenciaNaJanela: Boolean,
    val temConciliacaoNaJanela: Boolean
)
const val ID_VERSAO_SIMULADA = -1L
class SimularAdequacaoUseCase @Inject constructor(/* repositórios acima + CalcularBancoHorasUseCase */) {
    suspend operator fun invoke(empregoId: Long, proposta: PropostaAdequacao, dias: List<DiaProposto>,
                                dataInicio: LocalDate, hoje: LocalDate): Result<PreviaAdequacao>
}
```

`dias` é a proposta já editada pela pessoa. Falhas (`Result.failure` com `FalhaDominio`, como ficou
na C-88: o domínio devolve a chave, `Chave.texto().comoFalha()`, no molde de `TextoJornada`, e a frase fica em
`strings_adequacao.xml`): `dataInicio > hoje` ("A nova
jornada não pode começar no futuro."); `dataInicio < proposta.versaoOrigem.dataInicio` ("A nova jornada não pode
começar antes da jornada atual."). A lista simulada espelha `criarNovaVersao`: a versão de origem encerra na véspera;
a nova (id `ID_VERSAO_SIMULADA`) termina na véspera da versão posterior, se houver, e só é `vigente` se não houver.
Quando a data é a da versão de hoje, a lista mantém as versões e troca só os horários do id existente.

- [ ] **Passo 1: testes que falham** (`CenarioJornada`, hoje fixo 31/01/2027, `semear(2026, 528)`, proposta 5×504)

```kotlin
@Test fun `previa da etapa 1`()   // dataInicio 16/12/2026 → bancoDepois − bancoAntes == 744, diasRecalculados == 47,
                                  // editaVersaoExistente == false, temAusenciaNaJanela == true (falta de 18/12),
                                  // temCicloFechadoNaJanela == false
@Test fun `ciclo fechado na janela e avisado`()      // semear(..., fechamentoNaJanela = true) → true
@Test fun `conciliacao na janela e avisada`()        // um movimento de conciliação em 20/12/2026 → true
@Test fun `data futura e recusada`()                 // dataInicio 01/02/2027 → isFailure
@Test fun `data anterior a versao de hoje e recusada`() // dataInicio 30/09/2026 → isFailure
@Test fun `mesma data da versao de hoje edita`()     // dataInicio 01/10/2026 → editaVersaoExistente == true
@Test fun `com versao posterior a previa nao troca a vigente`()   // F2: versão extra desde 01/03/2027 (vigente);
                                  // bancoDepois − bancoAntes == 744 e nenhuma exceção
@Test fun `teto e excedente retido nao mudam com a nova carga`()  // spec §6.11: versão com
                                  // excedenteJornadaNaoContabilizaBanco = true e um dia de 11 h na janela →
                                  // a diferença continua 24 min nesse dia
```

- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.SimularAdequacaoUseCaseTest"` → falha de compilação.
- [ ] **Passo 3: implementar.** **Passo 4:** rodar → 8 testes, 0 falhas. Se o último teste falhar, pare e relate: é
  a conferência que a spec §6.11 pede antes deste PR.
- [ ] **Passo 5: commit** `feat(jornada): prévia do banco antes × depois da nova jornada`.

### Tarefa 7.3: aceite numa transação

**Arquivos:**
- Criar: `domain/model/legal/ComandoAdequacao.kt`, `domain/model/legal/HorarioAnterior.kt`,
  `domain/usecase/legal/AceitarAdequacaoUseCase.kt`
- Alterar: `domain/repository/VersaoJornadaRepository.kt`, `data/repository/VersaoJornadaRepositoryImpl.kt`
  (injeta `MeuPontoDatabase` e `AdequacaoLegalDao`; precedente de transação: `ConciliacaoRepositoryImpl.kt:74`)
- Alterar (teste): `domain/usecase/legal/CenarioJornada.kt` (construtor do repositório)
- Criar (teste): `domain/usecase/legal/AceitarAdequacaoUseCaseTest.kt`

**Interfaces — produz:**

```kotlin
data class ComandoAdequacao(val empregoId: Long, val marco: MarcoLegal, val dataInicio: LocalDate,
                            val dias: List<DiaProposto>, val decididoEm: LocalDateTime)

/** Retrato de um horário antes da edição; `horariosAnteriores` é a lista dos sete em JSON (kotlinx.serialization). */
@Serializable data class HorarioAnterior(val diaSemana: String, val ativo: Boolean, val cargaHorariaMinutos: Int,
    val entradaIdeal: String?, val saidaIntervaloIdeal: String?, val voltaIntervaloIdeal: String?,
    val saidaIdeal: String?, val intervaloMinimoMinutos: Int, val pontosHorarios: List<String?>)

// VersaoJornadaRepository
/** Cria ou edita a versão, ajusta os horários e grava ACEITA, tudo numa transação. [conferir] lança para desfazer. */
suspend fun aplicarAdequacao(comando: ComandoAdequacao, conferir: suspend (versaoId: Long) -> Unit): Long

class PreviaDivergenteException(val esperadoMinutos: Int, val obtidoMinutos: Int) : Exception()
class AceitarAdequacaoUseCase @Inject constructor(
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val recalcularSaldosFechamentosBancoUseCase: RecalcularSaldosFechamentosBancoUseCase
) { suspend operator fun invoke(comando: ComandoAdequacao, previa: PreviaAdequacao, hoje: LocalDate): Result<Long> }
```

`aplicarAdequacao`, dentro de `database.withTransaction`: se `comando.dataInicio` é o início da versão que vale nessa
data, guarda os sete horários em `horariosAnteriores` e edita essa versão; senão chama `criarNovaVersao(empregoId,
dataInicio, descricao = null, copiarDaVersaoAnterior = true)`. Em seguida grava `ativo`, `cargaHorariaMinutos` e
`saidaIdeal` de cada dia (se `pontosHorarios` não estiver vazio, o último ponto não nulo anda a mesma diferença),
salva a linha `ACEITA` com o id da versão e chama `conferir`. O caso de uso recusa data futura ou anterior à versão
de hoje (mesmas mensagens da 7.2), confere `calcularBancoHistoricoAteData(empregoId, hoje) ==
previa.bancoDepoisMinutos` (senão lança `PreviaDivergenteException`) e, depois da transação, chama
`recalcularSaldosFechamentosBancoUseCase(empregoId)`.

- [ ] **Passo 1: testes que falham** (`CenarioJornada`; prévia vinda da 7.2)

```kotlin
@Test fun `aceite na etapa 1 so muda de 16 de dezembro em diante`() = runTest {
    val antes = cenario.retrato(LocalDate.of(2026, 10, 1), LocalDate.of(2027, 1, 31))
    aceitar(dataInicio = LocalDate.of(2026, 12, 16))
    val depois = cenario.retrato(LocalDate.of(2026, 10, 1), LocalDate.of(2027, 1, 31))
    assertThat(depois.take(76)).isEqualTo(antes.take(76))                 // 01/10 a 15/12: idênticos
    assertThat(linhaF(depois, "2026-10-01")).isEqualTo(linhaF(antes, "2026-10-01"))  // fechamento anterior
    // de 16/12 em diante: saldoDia(depois) − saldoDia(antes) é 24 em todo dia de seg a sex que não é feriado
    // e 0 nos demais; banco de 31/01/2027 sobe 744
}
@Test fun `aceite na etapa 2 so muda de 16 de dezembro de 2027 em diante`()   // semear(2027, 504), hoje 30/01/2028,
    // proposta 5×480; mesmas asserções por dia; banco de 30/01/2028 sobe 768 (32 dias × 24; 25/12 e 01/01 são sábados)
@Test fun `banco depois do aceite e igual ao da previa`()
@Test fun `fechamento na janela e regravado igual a serie`()   // fechamentoNaJanela = true: a linha F de dezembro
    // é igual a calcularParaPeriodo(01/12, 31/12).bancoHoras.saldoTotalMinutos depois do aceite
@Test fun `falha na conferencia nao deixa nada gravado`()      // previa.copy(bancoDepoisMinutos = +1): isFailure,
    // versões e horários iguais aos de antes, adequacoes_legais vazia, versão anterior com dataFim nulo
@Test fun `nunca cria versao futura nem anterior a versao de hoje`()
@Test fun `mesma data edita em vez de criar`()   // dataInicio 01/10/2026: continua 1 versão, horariosAnteriores
    // preenchido, linha ACEITA aponta para ela; saldo de 02/10/2026 (sexta) sobe 24; banco igual ao da prévia
@Test fun `versao criada copia tudo da origem`()   // nova == origem campo a campo, fora id, dataInicio, dataFim,
    // numeroVersao, vigente, criadoEm e atualizadoEm; nos horários só mudam ativo, carga e saída ideal;
    // sábado e domingo idênticos
@Test fun `dia que vira folga e ja tem ponto vira saldo positivo`()   // spec §6.13: proposta com sexta de folga
    // (ativo=false, carga 0) e demais 504; saldo de 08/01/2027 (sexta com ponto) == 528; banco igual ao da prévia
@Test fun `vigente fica em uma so versao`()      // buscarPorEmprego(id).count { it.vigente } == 1
@Test fun `com versao posterior a nova entra no meio`()   // F2: versão extra desde 01/03/2027; depois do aceite a
    // vigente continua sendo a de março, a nova tem dataFim 28/02/2027 e toda data de 01/10/2026 a 31/03/2027
    // tem versão por buscarPorEmpregoEData
@Test fun `sem aceite o arquivo-ouro continua igual`()    // critério de aceite 1 da spec
```

- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.AceitarAdequacaoUseCaseTest"` → falha de compilação.
- [ ] **Passo 3: implementar.** **Passo 4:** rodar → 12 testes, 0 falhas; suíte completa.
- [ ] **Passo 5: commit** `feat(jornada): aceite da nova jornada em transação, conferido contra a prévia`.

### Tarefa 7.4: desfazer

**Arquivos:**
- Criar: `domain/usecase/legal/DesfazerAdequacaoUseCase.kt`
- Alterar: `domain/repository/VersaoJornadaRepository.kt`, `data/repository/VersaoJornadaRepositoryImpl.kt`,
  `data/local/database/dao/VersaoJornadaDao.kt` (consulta nova; `definirDataFim` não aceita nulo e zera `vigente`)
- Criar (teste): `domain/usecase/legal/DesfazerAdequacaoUseCaseTest.kt`

**Interfaces — produz:**

```kotlin
// VersaoJornadaDao
@Query("UPDATE versoes_jornada SET dataFim = :dataFim, vigente = :vigente, atualizadoEm = :agora WHERE id = :id")
suspend fun reabrir(id: Long, dataFim: LocalDate?, vigente: Boolean, agora: LocalDateTime)

// VersaoJornadaRepository — numa transação; não usa ExcluirVersaoJornadaUseCase
suspend fun desfazerAdequacao(adequacao: AdequacaoLegal)

class DesfazerAdequacaoUseCase @Inject constructor(
    private val adequacaoLegalRepository: AdequacaoLegalRepository,
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val recalcularSaldosFechamentosBancoUseCase: RecalcularSaldosFechamentosBancoUseCase
) { suspend operator fun invoke(empregoId: Long, marco: MarcoLegal): Result<Unit> }
```

`desfazerAdequacao`: (a) `versaoJornadaId` nulo (a versão foi excluída à mão) → só apaga a linha; (b)
`horariosAnteriores` preenchido → devolve os sete horários; (c) senão exclui os horários e a versão criada, e a
versão anterior recebe `dataFim` = véspera da versão posterior (nulo se não houver) e `vigente` = não há posterior.
Em todos os casos apaga a linha de `adequacoes_legais`. O caso de uso falha se não houver linha `ACEITA` e, no fim,
regrava os fechamentos.

- [ ] **Passo 1: testes que falham**

```kotlin
@Test fun `aceitar e desfazer devolve o estado inicial`()   // retrato, versões (sem atualizadoEm) e horários iguais
    // aos de antes do aceite; adequacoes_legais vazia; critério de aceite 4 da spec
@Test fun `toda data volta a ter versao`()                  // buscarPorEmpregoEData != null de 01/10/2026 a 31/01/2027
@Test fun `desfazer a edicao devolve os horarios anteriores`()   // caminho da mesma data
@Test fun `com versao posterior a anterior volta a terminar na vespera dela`()   // F2: dataFim == 28/02/2027,
    // vigente continua na versão de março, count { vigente } == 1
@Test fun `versao excluida a mao so apaga a linha`()        // versaoJornadaId nulo → Result.success, sem linha
@Test fun `sem linha aceita falha`()                        // ADIADA ou ausente → isFailure
```

- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.DesfazerAdequacaoUseCaseTest"` → falha de compilação.
- [ ] **Passo 3: implementar.** **Passo 4:** rodar → 6 testes, 0 falhas.
- [ ] **Passo 5: commit** `feat(jornada): desfazer a adequação devolve versões, horários e fechamentos`.

### Tarefa 7.5: adiar e dispensar

**Arquivos:**
- Criar: `domain/usecase/legal/RegistrarDecisaoAdequacaoUseCase.kt` e o teste de mesmo nome

**Interfaces — produz:**

```kotlin
class RegistrarDecisaoAdequacaoUseCase @Inject constructor(private val adequacaoLegalRepository: AdequacaoLegalRepository) {
    suspend fun adiar(empregoId: Long, marco: MarcoLegal, hoje: LocalDate, agora: LocalDateTime)
    suspend fun dispensar(empregoId: Long, marco: MarcoLegal, motivo: MotivoDispensa, agora: LocalDateTime)
}
```

- [ ] **Passo 1: testes que falham**

```kotlin
@Test fun `adiar grava lembrete em sete dias`()   // hoje 20/12/2026 → estado ADIADA, lembrarEm 27/12/2026
@Test fun `dispensar grava o motivo e nao tem lembrete`()   // DISPENSADA, motivo ESCALA_ESPECIAL, lembrarEm nulo
@Test fun `dispensado nao volta para o mesmo marco e volta para o seguinte`()   // com AvaliarAdequacaoLegalUseCase:
    // 6×440, dispensa na etapa 1 → NadaAFazer em 30/06/2027 e Pendencia(EC141_ETAPA_2) em 16/12/2027
```

- [ ] **Passos 2 a 4:** `./gradlew :app:testDebugUnitTest --tests "*.RegistrarDecisaoAdequacaoUseCaseTest"` → falha
  de compilação; implementar; 3 testes, 0 falhas; suíte completa.
- [ ] **Passo 5: commit** `feat(jornada): lembrar depois e não se aplica`.

---

## PR 8 — Aviso e fluxo (atrás da flag)

**Espera:** mockups aprovados pelo dono (cartão da Home, tela "O que muda", passo de proposta e prévia, entrada em
Configurações) e as telas envolvidas fora da padronização em andamento. Aparelho com backup. Sem revisão
adversarial (não mexe em banco nem em cálculo).

### Tarefa 8.0: mockups (portão)

- [ ] Carregar a skill de design, inventariar os campos de cada tela e mostrar os quatro mockups ao dono, a 360dp
  com fonte 2.0×. Sem aprovação registrada, nenhuma tarefa abaixo começa.

### Tarefa 8.1: flag, textos e cartão da Home

**Arquivos:**
- Criar: `presentation/screen/adequacao/AdequacaoLegalFlag.kt`, `presentation/screen/home/HomeAvisoAdequacao.kt`,
  `app/src/main/res/values/strings_adequacao.xml`
- Alterar: `presentation/screen/home/HomeUiState.kt`, `HomeAction.kt`, `HomeViewModel.kt`, `HomeScreen.kt` (o mínimo;
  a catraca de tamanho não deixa esses arquivos crescerem além da allowlist), testes `HomeViewModel*CaracterizacaoTest`
  (construtor)
- Criar (teste): `presentation/screen/home/HomeViewModelAdequacaoTest.kt`, captura Roborazzi do cartão

**Interfaces — produz:**

```kotlin
internal val ADEQUACAO_LEGAL_HABILITADA: Boolean = BuildConfig.DEBUG
// HomeUiState
val adequacaoPendente: ResultadoAdequacao.Pendencia? = null
// HomeAction
data object VerAdequacao : HomeAction
data object AdiarAdequacao : HomeAction
data class DispensarAdequacao(val motivo: MotivoDispensa) : HomeAction
```

O `HomeViewModel` avalia o emprego ativo com `AvaliarAdequacaoLegalUseCase(empregoId, LocalDate.now(clock))` só com a
flag ligada (parâmetro `adequacaoHabilitada: Boolean = ADEQUACAO_LEGAL_HABILITADA`, no molde de
`ConciliacaoSimulacao.kt:178`).

- [ ] **Testes:** `flag desligada nunca mostra o cartao`; `pendencia mostra o cartao do emprego ativo`; `adiar esconde
  o cartao e grava ADIADA`; `dispensar esconde o cartao e grava o motivo`; `nenhum numero do resumo muda com o cartao`
  (saldo e banco do estado iguais com e sem pendência). Comando: `--tests "*.HomeViewModelAdequacaoTest"`.
- [ ] Catracas, capturas, commit `feat(home): cartão de adequação à nova jornada (atrás da flag)`.

### Tarefa 8.2: telas "O que muda" e proposta com prévia

**Arquivos:**
- Criar: `presentation/screen/adequacao/AdequacaoLegalViewModel.kt`, `AdequacaoLegalUiState.kt`, `OQueMudaScreen.kt`,
  `PropostaAdequacaoScreen.kt`; destino em `presentation/navigation/MeuPontoDestinations.kt` e `MeuPontoNavHost.kt`
- Criar (teste): `AdequacaoLegalViewModelTest.kt`, capturas Roborazzi das duas telas

**Interfaces — consome:** 4.2, 7.1, 7.2, 7.3. **Produz** (contrato do ViewModel; o layout vem do mockup):

```kotlin
data class AdequacaoLegalUiState(
    val pendencia: ResultadoAdequacao.Pendencia? = null,
    val proposta: PropostaAdequacao? = null,
    val dias: List<DiaProposto> = emptyList(),      // editados pela pessoa
    val dataInicio: LocalDate? = null,
    val previa: PreviaAdequacao? = null,
    val erro: String? = null,
    val concluido: Boolean = false
)
fun escolherFolgas(dias: Set<DiaSemana>); fun editarDia(dia: DiaProposto); fun alterarDataInicio(data: LocalDate)
fun aceitar()
```

- [ ] **Testes:** `seis dias pede a escolha da folga antes da proposta`; `editar um dia refaz a previa`; `data futura
  mostra erro e nao habilita aceitar`; `excecao dos cinco dias mostra as condicoes`; `sem sugestao mantem as cargas e
  pede que a pessoa informe`; `aceitar com previa divergente mostra erro e nao conclui`; `aceitar conclui e some com
  o cartao`. Comando: `--tests "*.AdequacaoLegalViewModelTest"`.
- [ ] Catracas, capturas, commit `feat(jornada): fluxo de adequação com proposta e prévia (atrás da flag)`.

### Tarefa 8.3: entrada em Configurações (rever e desfazer)

**Arquivos:**
- Alterar: `presentation/screen/settings/main/SettingsMainSecoesLista.kt`, `SettingsSearchIndexSecoes.kt`,
  `SettingsMainViewModel.kt`; `strings_adequacao.xml`

- [ ] **Testes:** `flag desligada nao mostra a entrada`; `com linha ACEITA oferece desfazer`; `sem decisao ou
  dispensado abre o fluxo`; `desfazer pede confirmacao e chama DesfazerAdequacaoUseCase`.
- [ ] Commit `feat(config): rever ou desfazer a adequação da jornada (atrás da flag)`.
- [ ] **Aparelho (com backup), flag ligada na build de depuração:** itens 2 a 6 do roteiro da spec §7. Mostrar
  antes × depois ao dono.

---

## PR 9 — Divisor por data

Fora da flag. Corrige o 220 da versão publicada. Migração `<N>→<N+1>`, revisão adversarial, aparelho com backup.
A troca do texto de ajuda e do valor inicial é mostrada ao dono (antes × depois) antes do código.

### Tarefa 9.1: coluna `divisorPersonalizado`

**Arquivos:**
- Criar: `data/local/database/migration/MIGRATION_<N>_<N+1>.kt`, teste `Migration<N>To<N+1>Test.kt`
- Alterar: `data/local/database/entity/VersaoJornadaEntity.kt`, o mapper da versão, `domain/model/VersaoJornada.kt`
  (`val divisorPersonalizado: Boolean = false`), `MeuPontoDatabase.kt`,
  `data/repository/VersaoJornadaRepositoryImpl.kt` (`toAuditMap` e a cópia em `criarNovaVersao`, perto da `:249`:
  `divisorPersonalizado = base?.divisorPersonalizado ?: false`)
- Alterar (teste): `data/repository/VersaoJornadaRepositoryExcedenteTest.kt`

**Interfaces — produz:** `ALTER TABLE versoes_jornada ADD COLUMN divisorPersonalizado INTEGER NOT NULL DEFAULT 0`.

- [ ] **Passo 1: testes que falham**

```kotlin
@Test fun `versoes antigas ficam com divisor nao personalizado e o resto igual`()   // 2 versões; coluna == "0";
                                                                                    // divisorHoraMensal continua "200"
@Test fun `coluna nova e NOT NULL com default 0`()
@Test fun `criar nova versao copia o divisor personalizado`()   // base com (220, true) → nova com (220, true)
```

- [ ] **Passos 2 a 4:** `--tests "*.Migration<N>To<N+1>Test" --tests "*.VersaoJornadaRepositoryExcedenteTest"` →
  falha; implementar e gerar o schema; 0 falhas.
- [ ] **Passo 5: commit** `feat(db): divisorPersonalizado na versão de jornada (migração <N>→<N+1>)`.

### Tarefa 9.2: simulação resolve o divisor pelo dia

**Arquivos:**
- Criar: `domain/usecase/legal/DivisorEfetivo.kt`
- Alterar: `domain/usecase/conciliacao/SimularPagamentoHorasExtrasUseCase.kt:144–163`,
  `domain/usecase/versaojornada/AtualizarVersaoJornadaUseCase.kt:95`,
  `domain/usecase/versaojornada/CriarVersaoJornadaUseCase.kt:89`
- Alterar (teste): `domain/usecase/conciliacao/SimularPagamentoHorasExtrasUseCaseTest.kt`,
  `domain/usecase/versaojornada/VersaoJornadaSimulacaoUseCasesTest.kt`

**Interfaces — produz:**

```kotlin
fun VersaoJornada.divisorEfetivoEm(data: LocalDate): Int =
    if (divisorPersonalizado) divisorHoraMensal else TabelaParametrosLegais.em(data).divisorJornadaCheia
```

Grava `divisorPersonalizado = true`: em `AtualizarVersaoJornadaUseCase`, quando `params.divisorHoraMensal` vem
preenchido e é diferente do valor gravado; em `CriarVersaoJornadaUseCase`, quando `params.divisorHoraMensal !=
LimitesSimulacao.DIVISOR_PADRAO`. Nenhum arquivo de `presentation/screen/settings/versoes` muda.

- [ ] **Passo 1: testes que falham**

```kotlin
@Test fun `divisor segue a data do dia simulado`()   // versão (200, false): 15/12/2026 → 220; 16/12/2026 → 210;
                                                     // 15/12/2027 → 210; 16/12/2027 → 200 (SimulacaoPagamento.divisor)
@Test fun `divisor personalizado prevalece`()        // versão (180, true) em 16/12/2026 → 180
@Test fun `editar o divisor marca como personalizado`()        // Atualizar com divisorHoraMensal = 180 → true
@Test fun `atualizar sem tocar no divisor nao marca`()         // params.divisorHoraMensal = null → continua false
@Test fun `mes com dois divisores soma dia a dia`()            // 15/12/2026 usa 220 e 16/12/2026 usa 210
```

- [ ] **Passos 2 a 4:** `--tests "*.SimularPagamentoHorasExtrasUseCaseTest" --tests "*.VersaoJornadaSimulacaoUseCasesTest"`
  → falha; implementar; 0 falhas. Testes existentes que fixavam 200 em datas anteriores a 16/12/2027 passam a marcar
  a versão como personalizada ou a esperar o valor da tabela; liste cada ajuste no PR.
- [ ] **Passo 5: commit** `feat(simulacao): divisor da hora mensal pela data do dia`.

### Tarefa 9.3: Calculadora

**Arquivos:**
- Alterar: `presentation/screen/calculadora/CalculadoraSalarioViewModel.kt` (injeta `java.time.Clock`, já fornecido
  em `di/NotificationModule.kt:23`), `CalculadoraSalarioScreen.kt`, `app/src/main/res/values/strings_calculadora.xml:7`
- Criar (teste): `presentation/screen/calculadora/CalculadoraSalarioViewModelTest.kt`
- Regravar: `CalculadoraSalarioCapturaTest`

**Interfaces — produz:**

```kotlin
data class CalculadoraSalarioUiState(
    val horasContratadasTexto: String = "",          // preenchido no init com o divisor de hoje
    val divisorLegal: Int = 0,
    val divisorLegalDesde: LocalDate? = null,        // nulo na faixa anterior a 16/12/2026
    /* demais campos como hoje */
)
```

`calculadora_clt_padrao` passa a ser: `Regra geral para jornada cheia: %1$d h por mês desde %2$s. Ajuste se o seu
contrato for diferente.` (texto sujeito à aprovação do dono; número e data vêm da tabela, nunca do XML). O campo
continua editável (L8).

- [ ] **Passo 1: testes que falham** (`Clock.fixed`)

```kotlin
@Test fun `valor inicial em 15 de dezembro de 2026 e 220`()
@Test fun `valor inicial em 16 de dezembro de 2026 e 210 com a data de inicio`()   // divisorLegalDesde == 2026-12-16
@Test fun `valor inicial em 16 de dezembro de 2027 e 200`()
@Test fun `a pessoa continua podendo editar`()   // onHorasContratadasChange("180") → "180"; calcular usa 180
```

- [ ] **Passos 2 a 4:** `--tests "*.CalculadoraSalarioViewModelTest"` → falha; implementar; 4 testes, 0 falhas;
  `tools/check_textos.sh`; regravar a captura; suíte completa.
- [ ] **Passo 5: commit** `fix(calculadora): divisor inicial e texto de ajuda seguem a regra em vigor`.
- [ ] **Aparelho (com backup):** `PRAGMA user_version`; Calculadora a 360dp com fonte 2.0×; Home, Histórico e banco
  com os mesmos números de antes.

---

## PR 10 — Avisos nas telas de Horários e de versão; linha nos relatórios

**Espera:** o fim da padronização de `settings/horarios` e `settings/versoes`, e mockup aprovado dos dois avisos.
Atrás da flag. Depende do PR 4. Se sair antes do PR 8, a Tarefa 10.1 cria `AdequacaoLegalFlag.kt` e
`strings_adequacao.xml` como descrito na 8.1. Não segura a liberação: pode sair depois do PR 11, já com a flag ligada.

### Tarefa 10.1: aviso não bloqueante

**Arquivos:** `presentation/screen/settings/horarios/HorariosViewModel.kt` e `HorariosScreen.kt`;
`presentation/screen/settings/versoes/EditarVersaoUiState.kt` e `EditarVersaoSecaoJornada.kt`; `strings_adequacao.xml`.

**Interfaces — consome:** `calcularJornadaSemanal` (4.2) e `TabelaParametrosLegais.em(dataInicio da versão ou hoje, o
que for maior)`. **Produz:** `val avisoLegal: Set<MotivoPendencia>` no estado de cada tela (vazio com a flag desligada).

- [ ] **Testes:** `soma acima do limite mostra o aviso e nao impede salvar`; `menos de dois dias de folga mostra o
  aviso`; `dentro da regra nao mostra`; `flag desligada nao mostra`. Capturas regravadas.
- [ ] Commit `feat(jornada): aviso não bloqueante de jornada fora da regra (atrás da flag)`.

### Tarefa 10.2: linha "Nova jornada a partir de dd/mm/aaaa"

**Arquivos:**
- Criar: `domain/usecase/relatorio/IniciosDeVersaoNoPeriodo.kt`
- Alterar: `domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt`, `GerarRelatorioMensalUseCase.kt` (parâmetro
  `incluirLinhaNovaJornada: Boolean = false`); os ViewModels de relatório passam `ADEQUACAO_LEGAL_HABILITADA`;
  `strings_relatorios.xml`

**Interfaces — produz:**

```kotlin
/** Inícios de versão dentro de [inicio, fim], sem contar a primeira versão do emprego. */
fun iniciosDeVersaoNoPeriodo(versoes: List<VersaoJornada>, inicio: LocalDate, fim: LocalDate): List<LocalDate>
```

- [ ] **Testes:** `periodo com troca devolve a data` (versões desde 01/10/2026 e 16/12/2026, dezembro → [16/12/2026]);
  `primeira versao nao conta`; `periodo sem troca devolve vazio`; `parametro falso nao acrescenta a linha`.
  Comando: `--tests "*.IniciosDeVersaoNoPeriodoTest" --tests "*.GerarEspelhoPontoPdf*"`.
- [ ] Commit `feat(relatorios): linha de nova jornada no espelho e no relatório mensal (atrás da flag)`.

---

## PR 11 — Liberação

**Espera pendência externa:** (a) o dono baixa a certidão de julgamento no portal do STF, ou valida o código de
autenticação, e confere os itens II.iii (L5) e II.iv (L9); (b) o dono decide ligar a flag. Depende de 8 e 9.

- [ ] **11.1 Certidão.** Se **não** confirmar L5: `EXCECAO_CINCO_DIAS_HABILITADA = false`, os testes de 8h24 das
  Tarefas 2.1 e 7.1 passam a esperar "sem exceção" (teto de 480, `usaExcecaoCincoDias == false`) e o texto das
  condições sai de `strings_adequacao.xml`. Se não confirmar L9, parar e levar ao dono: a detecção muda de regra.
- [ ] **11.2 Textos.** Toda frase com número ou data de lei conferida contra a spec §2. Nenhum número de lei fora de
  `TabelaParametrosLegais.kt` (`grep` por 220, 210, 2520, 2400 e 504 em `app/src/main`, fora desse arquivo e de
  padrões preexistentes).
- [ ] **11.3 Acórdão e embargos.** Conferir se houve publicação; registrar no PR.
- [ ] **11.4 Flag.** `ADEQUACAO_LEGAL_HABILITADA = true`. Suíte completa e catracas.
- [ ] **11.5 Aparelho (com backup, roteiro completo da spec §7, itens 1 a 7).** A etapa 2 vale pelo teste com relógio
  fixo (`aceite na etapa 2 …`); não se muda a data do aparelho.
- [ ] **11.6 Documentos.** Resumo no `docs/PLANEJAMENTO.md`, itens de acompanhamento da spec §13 registrados com data
  (novembro de 2027), spec e plano apagados. Nota de lançamento só quando o dono avisar que vai publicar.

---

## Frente seguinte (fora deste plano)

**Trabalho em dia de folga com fator** (spec §12): opção por emprego, desligada por padrão, com fator 1×, 1,5× ou 2×
informado pela pessoa. Mexe no cálculo do banco e passa por brainstorming, spec e plano próprios, depois desta
frente. Nada dela é construído aqui.

## Autorrevisão

| Seção da spec | Onde está no plano |
| --- | --- |
| §2 linhas da lei | Restrições globais; Tarefa 2.1; 11.1 e 11.2 |
| §3.2 itens 1–10 | 1: PR 8; 2–3: PR 9; 4: P6 nos testes da 7.2 e 7.3; 5: 7.2; 6: PR 3; 7: 7.3; 8: 7.4; 9: PR 6; 10: 7.3 (`mesma data edita`) |
| §5.2 modelo de dados | 2.1, 4.1, 5.1, 5.2, 9.1 |
| §5.3 e §5.4 | 2.1, 3.1, 4.2, 6.1, 9.2, 9.3 |
| §5.5 detecção | 4.2 |
| §5.6 itens 1–10 | 1–3: 7.5 e 8.1; 4: 8.2; 5: 7.1; 6: 7.1 e 7.2; 7: 6.1 e 7.2; 8: 7.3; 9: 7.4 e 8.3; 10: testes de etapa 2 em 4.2, 7.1 e 7.3 |
| §5.7 exemplo | 4.2 (`exemplo de 8h14`, com e sem pontes) e 7.1 |
| §5.8 telas, textos, relatórios, flag | 8.1–8.3, 9.3, 10.1, 10.2 |
| §6 casos de borda | 1, 2: 9.2 e 7.3; 3: 4.2 e 7.1; 4, 5: 7.5; 6: 5.2; 7, 8: 7.1–7.3; 9: 8.1; 10: 7.2 e 7.3; 11: 7.2; 12: 7.2; 13: 7.3; 14: 7.2 (`data futura`); 15: 2.1; 16: 4.2; 17: 4.2 (`8h12 com 12 de pontes`) |
| §7 testes 1–11 | 1: 2.1; 2: 1.1 e 7.3; 3: 4.2; 4: 7.1 e 7.3 (`versao criada copia tudo da origem`); 5: 7.3; 6: 6.1, 7.2, 7.3; 7: 7.4; 8: 5.1, 5.2, 9.1; 9: 9.2, 9.3; 10: 3.1; 11: 8.1–8.3 |
| §9 critérios de aceite | 1: 7.3; 2: 7.3; 3: 7.3; 4: 7.4; 5: 7.5; 6: 4.2 e 7.1; 7: 11.2 |
| §10 dependências jurídicas | PR 11 |
| §12 e §13 | Frente seguinte; 11.6 |

Nomes conferidos entre tarefas: `MarcoLegal`, `ParametrosLegaisJornada`, `TabelaParametrosLegais`, `AdequacaoLegal`,
`EstadoAdequacao`, `MotivoDispensa`, `AdequacaoLegalRepository`, `JornadaSemanal`, `MotivoPendencia`,
`ResultadoAdequacao.Pendencia`, `DiaProposto`, `PropostaAdequacao`, `PreviaAdequacao`, `ComandoAdequacao`,
`JornadaInformada`, `ID_VERSAO_SIMULADA`, `divisorEfetivoEm`, `ADEQUACAO_LEGAL_HABILITADA`.

Totais: 11 PRs de código (mais o PR 0 de documentos), 22 tarefas e seis itens de liberação no PR 11.
