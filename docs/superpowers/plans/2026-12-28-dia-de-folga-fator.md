# Trabalho em dia de folga e em feriado com fator no banco de horas (plano de implementação)

**Objetivo:** a pessoa informa o fator que a empresa aplica no banco quando ela trabalha em dia de folga ou em
feriado (1×, 1,5× ou 2×), e o app passa a creditar essas horas com o fator, mostrando as horas reais e o bônus em
linhas separadas, sem mudar nenhum dia de quem não ligou a regra e nenhum dia anterior a 16/12/2026.

**Arquitetura:** a regra mora na versão de jornada (quatro colunas) e vale por data. O bônus é derivado no ponto
único do saldo do dia (`ObterResumoDiaCompletoUseCase`), depois do teto diário, e fica em campo próprio do resumo,
como o retido. Banco, Histórico e relatórios já leem o saldo desse ponto. Antes do fator, dois PRs acertam o que
hoje passa por fora: o saldo do dia do cartão, do widget e do relógio, e a leitura de feriados do banco. Ligar a
regra com data usa a criação de versão em transação e a prévia da frente da lei.

**Tecnologias:** Kotlin, Room (hoje na versão 80), Hilt, Compose, JUnit 4 + Robolectric + MockK + Truth, Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-28-dia-de-folga-fator-design.md` (decisões do dono de 28/12/2026).
Seções citadas aqui como "spec §n"; decisões do dono como D1 a D14.

**Nada deste plano é implementado sem novo pedido do dono, e nenhum PR de código começa antes dos PRs 1 a 7 da
adequação à lei estarem na master (D13).** "Plano da lei" é
`docs/superpowers/plans/2026-12-27-adequacao-lei-jornada.md`; "lei 6.1" é a Tarefa 6.1 dele.

Caminhos de produção são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`; os de teste, a
`app/src/test/java/br/com/tlmacedo/meuponto/`. As linhas citadas valem para a `master` em `d2ba234b`; os PRs da lei
vão deslocá-las, então cada tarefa confere o trecho antes de editar.

## Restrições globais

**Números desta frente:**

- Fatores: 100, 150 e 200 (percentual inteiro). Valor desconhecido lido do banco vale 100.
- Piso: `MarcoLegal.EC141_ETAPA_1.data` (16/12/2026), do PR 2 da lei. Não se escreve a data de novo.
- Bônus = `(base × (fator − 100) + 50) / 100`, em inteiros, com base ≥ 0. Meio minuto sobe (D7).
- Base = minutos trabalhados que entraram no saldo, depois do teto (D6). Abono fora.
- Feriado de verdade: `TipoFeriado.NACIONAL`, `ESTADUAL` ou `MUNICIPAL` (D4).

**Regras do projeto que valem em todo PR:**

- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`.
- Suíte completa em todo PR: `./gradlew :app:testDebugUnitTest`, 0 falhas (`ValidarIntegridadeDiaUseCaseTest` falha
  perto da meia-noite; conhecido).
- Migração: `MIGRATION_<N>_<N+1>` em `data/local/database/migration/`, registro em `MeuPontoDatabase.MIGRATIONS`,
  `app/schemas/.../<N+1>.json` gerado, teste na JVM no padrão de `Migration79To80Test`. `<N>` é a versão do banco
  na hora do PR. Os PRs 3 e 10 deste plano têm migração, e os PRs 5 e 9 da lei também.
- Catracas em PR que toca `presentation/` ou cria texto: `tools/check_tokens.sh`, `tools/check_tamanho_arquivos.sh`,
  `tools/check_icones.sh`, `tools/check_textos.sh`.
- Textos visíveis só em recursos, em pt-BR e en-US. Hoje só existe `res/values`; quando a frente de idiomas (C-88)
  criar a pasta do inglês, todo texto novo entra nas duas. Texto que nasce no domínio usa `TextoDominio`
  (`domain/texto/`, PR 1 da C-88). Nenhuma frase fixa em Kotlin e nenhuma frase gravada no banco.
- Tela ou componente novo: skill de design + mockup aprovado pelo dono **antes** do código. Reusar `ItemDeGrupo` e
  `GrupoRecolhivel` (`presentation/components/GrupoRecolhivel.kt`), `ItemDeChave`
  (`presentation/components/SwitchPadrao.kt`) e `CampoData` (`presentation/components/campos/CamposQueAbrem.kt:181`).
  A regra tem início e não tem fim, então o campo é `CampoData`, não `CampoPeriodo`.
- Mudança de cálculo: testes de regra antes do código; revisão adversarial; aparelho com backup antes, instalar por
  cima, restaurar depois e conferir os hashes.
- Flag `BONUS_BANCO_HABILITADO = BuildConfig.DEBUG`: desligada na versão publicada até o PR 9.
- KDoc e comentários em pt-BR. Nenhum dado real, nome de empresa ou de pessoa em teste ou documento.
- Os arquivos-ouro do PR 1 da lei **nunca são regravados**. O arquivo-ouro desta frente (Tarefa 1.1) também não.

**Decisões deste plano que a spec deixou em aberto** (as de 1 a 4 e a 7 estão na spec §14 e vão ao dono; a 5 e a 6
são só de implementação):

1. *Feriado em dia de folga com as duas chaves ligadas:* vale o maior fator; em empate, o rótulo é o do feriado.
2. *Marca do dia:* o resumo guarda o motivo sempre que a regra vale no dia; a tela só mostra a marca se há ponto.
3. *Dia sem registro* (sem ponto e sem ausência) fica fora da unificação do PR 1: cartão, widget e relógio
   continuam como hoje nesse dia. Mudar isso alteraria o widget de todo mundo antes da primeira batida.
4. *Colunas e linhas novas nos documentos* só aparecem quando o período tem pelo menos um dia com bônus. Sem bônus,
   PDF e CSV saem iguais aos de hoje.
5. *Gravação da regra por versão* usa `VersaoJornadaRepository.atualizar` em cada versão (com auditoria), dentro da
   transação. Não há consulta de atualização em lote.
6. *Relógio.* Os testes fixam hoje com `mockkStatic(LocalDate::class)`, como no plano da lei. Código novo recebe
   `hoje: LocalDate` por parâmetro.
7. *Rótulo de "folga semanal" do Histórico* (`isFolgaSemanal`) não muda nesta frente; a marca nova não depende dele.

## Foco de revisão

Casos que a spec implica e que são fáceis de deixar passar. Cada um tem teste na tarefa dona.

| # | Caso | Por que escapa | Tarefa e teste |
| --- | --- | --- | --- |
| F1 | A regra é ligada à mão numa versão que começa antes de 16/12/2026 | A tela trava a data, mas a edição de versão e o backup não passam por ela | 4.2: `versao anterior ao piso nao da bonus antes de 16 de dezembro` |
| F2 | O banco recebe um feriado por data; a tela do dia recebe todos | Com a D4 o tipo decide o fator. Ponte e nacional na mesma data dariam fator na tela e não no banco | 2.2: `ponte e nacional na mesma data chegam ao banco` |
| F3 | `criarNovaVersao` copia campo a campo | Campo esquecido desliga a regra quando o aceite da lei cria versão | 3.2: `criar nova versao copia a regra`; 7.3: `aceite da adequacao depois da regra ligada mantem a regra` |
| F4 | O saldo dos fechamentos só é regravado uma vez por instalação | O plano da lei e o rascunho diziam que a Home regrava | 7.3: `fechamento na janela e regravado igual a serie` |
| F5 | Turno aberto: o cartão projeta sem o bônus e o banco soma com | A projeção é outra conta | 4.3: `turno aberto em dia de folga projeta o bonus` |
| F6 | Feriado e dia de folga no mesmo dia somarem dois bônus | Duas chaves independentes | 4.1: `as duas chaves ligadas nunca somam` |
| F7 | Dia de folga com a regra ligada e sem ponto aparecer marcado | O motivo é preenchido pela regra, não pelo trabalho | 5.1: `sabado sem ponto nao mostra a marca` |
| F8 | Versão posterior à data escolhida ficar sem a regra | O fluxo da lei só mexe numa versão | 7.3: `todas as versoes da data em diante recebem a regra` |

## Mapa dos PRs

Todo PR de código espera os PRs 1 a 7 da lei e novo pedido do dono. A coluna "Espera" lista o que mais.

| PR | Conteúdo | Espera | Adversarial | Mockup | Aparelho | Depende de |
| --- | --- | --- | --- | --- | --- | --- |
| 0 | Spec, este plano, `PLANEJAMENTO.md` | — | Não | Não | Não | — |
| 1 | Saldo do dia único (cartão, widget, relógio) | Antes × depois dos números mostrado ao dono | Sim | Não | Sim (widget, relógio) | lei 1 (cenário de teste) |
| 2 | Leitura única de feriados | — | Sim | Não | Sim (banco e Histórico iguais) | 1 |
| 3 | Modelo e migração | Número da migração (vem depois das migrações dos PRs 5 e 9 da lei que já estiverem na master) | Sim | Não | Sim (migração) | lei 7 |
| 4 | Cálculo do bônus | — | Sim | Não | Não | 1, 2, 3; lei 2 |
| 5 | Exibição nas telas | Mockup; telas fora da padronização | Não | **Sim** | Sim | 4 |
| 6 | Exibição nos documentos | Mockup (antes × depois em imagem); PRs 1, 28 e 29 da C-88 | Sim | **Sim** | Sim (PDF, CSV, compartilhar) | 4 |
| 7 | Regra por data: prévia e gravação | — | Sim | Não | Não | 4; lei 6 e 7 |
| 8 | Telas da regra (atrás da flag) | Mockup; telas de emprego e de versão fora da padronização | Não | **Sim** | Sim | 5, 6, 7 |
| 9 | Liberação da etapa 1 | Decisão do dono de ligar a flag | Não | Não | Sim (roteiro completo) | 8 |
| 10 | Etapa 2: modelo e cálculo | — | Sim | Não | Sim (migração) | 9 |
| 11 | Etapa 2: telas | Mockup | Não | **Sim** | Sim | 10 |

Os PRs 5, 6 e 7 andam em paralelo depois do 4.

---

## PR 1 — Saldo do dia único (D14)

Fora da flag. Muda o saldo do dia do widget e do relógio em dia com teto atingido, e o dos três em dia com
treinamento ou débito integral, se a Tarefa 1.2 confirmar a diferença. A tabela antes × depois vai na descrição do
PR e é mostrada ao dono antes do merge. Revisão adversarial.

### Tarefa 1.1: cenário e arquivo-ouro desta frente (só testes)

**Arquivos:**
- Criar (teste): `domain/usecase/bonus/CenarioDiaDeFolga.kt`, `domain/usecase/bonus/CaracterizacaoDiaDeFolgaTest.kt`
- Criar: `app/src/test/resources/bonus/serie-dia-de-folga.csv` (gerado na primeira execução, conferido e versionado)

**Interfaces — consome:** `CenarioJornada` e `semear` (lei 1.1), sem mudar a saída de `semear`. **Produz:**

```kotlin
/** Acrescenta ao cenário da lei os casos desta frente. Só dados sintéticos. */
suspend fun CenarioJornada.semearDiasDeFolga()
/** Uma linha por dia "data;saldoDiaMinutos;retidoMinutos;bancoAcumulado" e, ao fim, as linhas "F;…" dos fechamentos. */
suspend fun CenarioJornada.retratoFolga(inicio: LocalDate, fim: LocalDate): List<String>
```

`semearDiasDeFolga()` roda depois de `semear(2026, 528)`, com hoje fixo em 31/01/2027 (domingo), e grava:

- na versão do cenário: `excedenteJornadaNaoContabilizaBanco = true`, `jornadaMaximaDiariaMinutos = 600`. Nenhum
  dia de segunda a sexta do cenário passa de 558 min, então o teto só pesa onde este plano quer;
- sábado 12/12/2026: ponto 08:00–12:00;
- sábado 19/12/2026: 08:00–14:00;
- sexta 25/12/2026 (feriado nacional do cenário da lei, sem ponto lá): 08:00–12:00;
- sábado 26/12/2026: 08:00–08:45;
- sábado 02/01/2027: 07:00–18:00, um turno só;
- sábado 09/01/2027: feriado `MUNICIPAL`, único, global, de nome "Feriado municipal de teste"; ponto 08:00–10:00;
- sexta 15/01/2027: feriado `PONTE` global (os pontos do dia são os do `semear`);
- sábado 16/01/2027: ausência `TipoAusencia.DayOff` e ponto 08:00–10:00;
- sexta 22/01/2027: turno a mais, entrada 23:30 e saída 00:30 do dia 23, os dois pontos com `data` = 22/01;
- sábado 23/01/2027: entrada 20:00 e saída 01:00 do dia 24, os dois pontos com `data` = 23/01.

- [ ] **Passo 1: escrever os testes**

```kotlin
@RunWith(AndroidJUnit4::class) @Config(sdk = [35])
class CaracterizacaoDiaDeFolgaTest {
    // @Before e @After como em CaracterizacaoJornadaTest; hoje fixo em 2027-01-31

    @Test fun `dias ancora conferidos a mao`() = runTest {
        suspend fun dia(a: Int, m: Int, d: Int) = cenario.obterResumoDia(cenario.empregoId, LocalDate.of(a, m, d))
        assertThat(dia(2026, 12, 12).saldoDiaMinutos).isEqualTo(240)
        assertThat(dia(2026, 12, 19).saldoDiaMinutos).isEqualTo(360)
        assertThat(dia(2026, 12, 25).saldoDiaMinutos).isEqualTo(240)   // feriado: jornada considerada 0
        assertThat(dia(2026, 12, 26).saldoDiaMinutos).isEqualTo(45)
        assertThat(dia(2027, 1, 2).saldoDiaMinutos).isEqualTo(600)     // 660 trabalhados, teto 600
        assertThat(dia(2027, 1, 2).retidoMinutos).isEqualTo(60)
        assertThat(dia(2027, 1, 9).saldoDiaMinutos).isEqualTo(120)
        assertThat(dia(2027, 1, 15).saldoDiaMinutos).isEqualTo(528)    // ponte zera a jornada
        assertThat(dia(2027, 1, 16).saldoDiaMinutos).isEqualTo(120)    // day off com ponto credita
        assertThat(dia(2027, 1, 22).saldoDiaMinutos).isEqualTo(60)     // a hora da virada conta na sexta
        assertThat(dia(2027, 1, 23).saldoDiaMinutos).isEqualTo(300)
    }
    @Test fun `o cenario desta frente bate com o arquivo-ouro`()
        // retratoFolga(2026-10-01, 2027-01-31) == lerOuro("bonus/serie-dia-de-folga.csv")
    @Test fun `os arquivos-ouro da lei continuam iguais`()   // reexecuta as duas comparações da lei 1.1, sem semearDiasDeFolga
}
```

- [ ] **Passo 2: rodar** `./gradlew :app:testDebugUnitTest --tests "*.CaracterizacaoDiaDeFolgaTest"`. Esperado: o
  teste do arquivo-ouro falha por arquivo ausente; os outros passam. Se um dia âncora não bater, **pare e relate**
  (tolerância de intervalo ou a regra da virada podem deslocar o valor); não ajuste o número para passar.
- [ ] **Passo 3: gerar o arquivo-ouro**, conferir à mão as onze datas acima e versionar.
- [ ] **Passo 4: rodar de novo** → 3 testes, 0 falhas. Suíte completa.
- [ ] **Passo 5: commit** `test(banco): caracterização dos dias de folga, feriado, teto e virada`.

### Tarefa 1.2: medir a diferença de hoje entre cartão, widget, relógio e banco (só testes)

**Arquivos:**
- Criar (teste): `domain/usecase/ponto/SaldoDiaVisualCaracterizacaoTest.kt` (JVM pura, no molde de
  `RetencaoExcedenteTest`)

Para cada caso, o teste monta o resumo com `invokeComDados(contextoJornadaDia = …)` (carga 480, teto 600 ligado) e
chama a função visual **com os argumentos que cada chamador passa hoje** (`HomeUiState.kt:754–761`;
`WidgetUpdateWorker.kt:115–121`; `SyncPontoStatusWithWearUseCase.kt:55–61`), todos com o turno fechado.

| Caso | `saldoDiaMinutos` (banco) | Home hoje | Widget e relógio hoje |
| --- | --- | --- | --- |
| Dia comum, 9 h | +60 | +60 | +60 |
| Teto atingido, 11 h | +120 | +120 | +180 |
| Treinamento, 9 h | 0 | +60 | +60 |
| Falta injustificada com 2 h de ponto | −480 | −360 | −360 |
| Declaração de 1 h com 7 h de ponto | 0 | 0 | 0 |
| Day off com 2 h de ponto | +120 | +120 | +120 |
| Dia sem ponto e sem ausência | 0 | −480 | −480 |

Os valores das colunas "hoje" vêm da leitura do código, não de execução.

- [ ] **Passo 1: escrever um teste por linha**, afirmando as três colunas.
- [ ] **Passo 2: rodar** `--tests "*.SaldoDiaVisualCaracterizacaoTest"`. Se alguma linha não bater, corrija a
  **tabela** (não o código), registre a diferença no PR e **leve ao dono antes da Tarefa 1.3**: é a lista do que o
  PR vai mudar na tela de quem não ligou nada.
- [ ] **Passo 3: commit** `test(saldo): caracteriza o saldo do dia do cartão, do widget e do relógio`.

### Tarefa 1.3: uma função só para o saldo do dia das três telas

**Arquivos:**
- Alterar: `domain/usecase/ponto/CalculoResumoVisualDiaUseCase.kt:134–150`;
  `domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt` (campo novo no resumo, preenchido no retorno, `:610–612`, a partir
  de `calculoAusenciaDia.saldoIndependeDoTrabalhado`);
  `presentation/screen/home/HomeUiState.kt:748–762`; `presentation/widget/WidgetUpdateWorker.kt:114–122`;
  `domain/usecase/wear/SyncPontoStatusWithWearUseCase.kt:55–61`
- Alterar (teste): `domain/usecase/ponto/RetencaoExcedenteTest.kt:152` e `:164`;
  `SaldoDiaVisualCaracterizacaoTest.kt` (as colunas "hoje" viram "depois")
- Criar (teste): `domain/usecase/ponto/SaldoDiaVisualUnicoTest.kt`,
  `domain/usecase/wear/SyncPontoStatusWithWearUseCaseTest.kt`

**Interfaces — produz:**

```kotlin
// ResumoDiaCompleto
/** True quando a ausência fixa o saldo (treinamento, débito integral) e o trabalhado não conta. */
val saldoFixoPelaAusencia: Boolean = false

// CalculoResumoVisualDiaUseCase: única entrada pública do saldo do dia para cartão, widget e relógio
fun saldoDiaVisualMinutos(
    resumo: ResumoDiaCompleto,
    temTurnoAberto: Boolean,
    horasTrabalhadasVisualMinutos: Int
): Int
```

Regras: dia sem registro devolve o valor de hoje (`−cargaHorariaEfetivaMinutos`); turno fechado, ou saldo fixo
pela ausência, devolve `resumo.saldoDiaMinutos`; turno aberto devolve a projeção atual (trabalhado visual limitado
por `resumo.limiteParaSaldoMinutos`, mais abono, menos carga). A função antiga de seis parâmetros vira `private`.
O resumo é obrigatório. Sem resumo carregado cada chamador fica como hoje: a Home mantém o caminho de espera de
`HomeUiState.kt:750–751` (trabalhado visual menos a jornada do modelo antigo), o widget mantém o `?: 0`
(`WidgetUpdateWorker.kt:114–122`) e o relógio sempre tem resumo. O
"Trabalhado" mostrado pelo widget e pelo relógio (`WidgetUpdateWorker.kt:111–112`) continua em horas reais.

- [ ] **Passo 1: testes que falham** (carga 480; teto 600 ligado, salvo indicação)

```kotlin
// SaldoDiaVisualUnicoTest
@Test fun `dia fechado com teto usa o saldo do banco`()            // 07:00–18:00 → 120
@Test fun `dia comum fechado nao muda`()                           // 9 h → 60
@Test fun `treinamento fechado vale zero`()                        // 9 h → 0
@Test fun `falta injustificada com ponto vale o debito integral`() // 2 h → -480
@Test fun `dia sem registro continua como hoje`()                  // → -480
@Test fun `turno aberto projeta e para no teto`()                  // trabalhado visual 690 → 120
@Test fun `turno aberto sem teto projeta o trabalhado`()           // teto desligado, visual 300 → -180
@Test fun `treinamento com turno aberto vale zero`()               // visual 300 → 0
// HomeUiStateSaldoComTetoTest (acrescentar)
@Test fun `sem resumo carregado a Home usa o caminho de espera`()  // resumoDiaCompleto nulo, visual 300, jornada 480 → -180
// SyncPontoStatusWithWearUseCaseTest (dependências em mockk; captura o argumento saldoDia de syncPontoStatus)
@Test fun `relogio recebe o saldo com teto`()   // dia fechado de 11 h → saldoDia == 120.minutosParaSaldoFormatado()
```

- [ ] **Passo 2:** `./gradlew :app:testDebugUnitTest --tests "*.SaldoDiaVisualUnicoTest" --tests "*.SyncPontoStatusWithWearUseCaseTest"`
  → falha de compilação.
- [ ] **Passo 3: implementar**, com comentário sobre a D14. **Passo 4:** rodar → 9 testes, 0 falhas (mais o da Home);
  `--tests "*.HomeUiStateSaldoComTetoTest" --tests "*.RetencaoExcedenteTest" --tests "*.CaracterizacaoDiaDeFolgaTest"`
  sem mudança de valor; suíte completa. O widget não tem teste de worker (não há precedente no projeto): fica
  coberto pela função e pelo aparelho.
- [ ] **Passo 5: conferir o modelo antigo.** `presentation/components/ResumoCard.kt:63` lê `resumoDia.saldoDiaMinutos`
  como caminho de espera. Provar por teste que ele não é usado com o resumo completo carregado, ou trocar pelo
  resumo completo. Registrar no PR qual dos dois.
- [ ] **Passo 6: commit** `fix(saldo): cartão, widget e relógio mostram o saldo do dia do banco`.
- [ ] **Aparelho (com backup):** num dia com teto atingido, Home, widget e relógio com o mesmo saldo do dia e o
  mesmo banco; num dia comum, os números de antes.

---

## PR 2 — Leitura única de feriados (D3)

Fora da flag. Muda o banco, o Histórico e as pendências de quem tem feriado específico de outro emprego. Revisão
adversarial. O arquivo-ouro da Tarefa 1.1 só tem feriados globais, um por data, e não pode mudar.

### Tarefa 2.1: função pura dos feriados do dia

**Arquivos:**
- Criar: `domain/model/feriado/FeriadosDoDia.kt`
- Criar (teste): `domain/model/feriado/FeriadosDoDiaTest.kt`, `data/local/database/dao/FeriadosDoDiaParidadeTest.kt`

**Interfaces — produz:**

```kotlin
/**
 * Feriados que valem para o emprego na data, com o critério de FeriadoDao.buscarPorDataEEmprego:
 * ativo, ocorre na data, GLOBAL ou do próprio emprego; em ordem do nome do tipo.
 */
fun List<Feriado>.doDia(data: LocalDate, empregoId: Long): List<Feriado>

/** True se algum é NACIONAL, ESTADUAL ou MUNICIPAL (D4). */
fun List<Feriado>.temFeriadoOficial(): Boolean
```

A data do feriado único segue `dataEspecifica` (`Feriado.ocorreEm`, `domain/model/feriado/Feriado.kt:73–83`), como
a tela do dia, e não `anoReferencia` (`getDataParaAno`, `:58–65`), como o banco faz hoje.

- [ ] **Passo 1: testes que falham** (emprego 1; data 13/01/2027, salvo indicação)

| Teste | Lista | Esperado |
| --- | --- | --- |
| `global anual no dia` | Natal anual, global; data 25/12/2026 | 1 feriado |
| `especifico de outro emprego fica de fora` | único, `EMPREGO_ESPECIFICO`, emprego 2 | vazio |
| `especifico do proprio emprego entra` | o mesmo, emprego 1 | 1 |
| `inativo fica de fora` | global, `ativo = false` | vazio |
| `dois na mesma data vem em ordem de tipo` | `PONTE` e `NACIONAL` | `[NACIONAL, PONTE]` |
| `unico segue a data especifica` | `dataEspecifica` 13/01/2027 e `anoReferencia` 2026 | 1 |
| `ponte e facultativo nao sao oficiais` | `[PONTE, FACULTATIVO]` | `temFeriadoOficial() == false` |
| `basta um oficial` | `[PONTE, MUNICIPAL]` | `temFeriadoOficial() == true` |

`FeriadosDoDiaParidadeTest` (Room em memória): para os seis primeiros casos,
`feriadoDao.buscarPorDataEEmprego(…)` para a data e o emprego 1 (convertido para o modelo de domínio) e
`feriadoRepository.buscarTodosAtivos().doDia(data, 1)` devolvem os mesmos ids na mesma ordem. O DAO devolve
entidades; a função recebe o modelo de domínio.

- [ ] **Passos 2 a 4:** `--tests "*.FeriadosDoDiaTest" --tests "*.FeriadosDoDiaParidadeTest"` → falha de
  compilação; implementar; 14 testes, 0 falhas. Se a paridade falhar por causa da ordem, vale a ordem da consulta.
- [ ] **Passo 5: commit** `feat(feriado): feriados do dia por emprego numa função só`.

### Tarefa 2.2: banco, Histórico, pendências e relatórios usam a função

**Arquivos:**
- Alterar: `domain/usecase/ponto/CalcularBancoHorasUseCase.kt:453–461`, `:521`, `:567` e `:589`;
  `presentation/screen/history/MontarDiasHistoricoUseCase.kt:58–64` e `:118`;
  `domain/usecase/pendencias/ListarPendenciasPontoUseCase.kt:97–103` e `:138`;
  `domain/usecase/relatorio/ObterResumoPeriodoCompletoUseCase.kt:114–115` e `:238–242` (a função privada sai)
- Criar (teste): `domain/usecase/bonus/FeriadosNoBancoTest.kt`
- Alterar (teste): `presentation/screen/history/MontarDiasHistoricoUseCaseTest.kt`,
  `domain/usecase/pendencias/ListarPendenciasPontoUseCaseTest.kt`

**Interfaces — consome:** `doDia` (2.1). Nenhuma assinatura pública muda. Os três pontos em que o banco carrega
feriados (`:173`, `:293`, `:349`) continuam carregando o período; o filtro por emprego e a lista por dia passam a
ser feitos em `calcularBancoHorasInterno`. O mapa "um feriado por data" (`:453–461`) sai. O teste de dia útil sem
registro (`:589`) passa a olhar a lista vazia.

- [ ] **Passo 1: testes que falham** (`CenarioDiaDeFolga`, hoje fixo 31/01/2027)

```kotlin
@Test fun `feriado de outro emprego nao zera a jornada no banco`() = runTest {
    // feriado único EMPREGO_ESPECIFICO de um segundo emprego, na quarta 13/01/2027
    // (o cenário trabalha 558 min nas quartas, com carga 528)
    val serie = cenario.calcularBanco.calcularSerieBancoHistoricoNoIntervalo(/* 12/01 a 13/01/2027 */)
    assertThat(serie.getValue(LocalDate.of(2027, 1, 13)) - serie.getValue(LocalDate.of(2027, 1, 12))).isEqualTo(30)
    // antes da correção a diferença é 558
}
@Test fun `ponte e nacional na mesma data chegam ao banco`()   // F2: PONTE e NACIONAL em 20/01/2027;
    // ObterResumoPeriodoCompletoUseCase devolve feriadosDoDia.size == 2 e o resumo que o banco calcula para o
    // dia tem os mesmos dois (conferido pela paridade abaixo)
@Test fun `o banco soma o mesmo saldo que a tela do dia mostra`() = runTest {
    // para todo dia de 01/10/2026 a 31/01/2027:
    // serie[dia] − serie[dia − 1] − ajustes do dia == obterResumoDia(empregoId, dia).saldoDiaMinutos
    // (fora o dia seguinte a um zeramento de ciclo, se houver)
}
@Test fun `o arquivo-ouro desta frente continua igual`()
// MontarDiasHistoricoUseCaseTest
@Test fun `feriado de outro emprego nao aparece no historico deste emprego`()
// ListarPendenciasPontoUseCaseTest
@Test fun `dia com dois feriados entrega os dois ao resumo`()
```

- [ ] **Passo 2:** `--tests "*.FeriadosNoBancoTest" --tests "*.MontarDiasHistoricoUseCaseTest" --tests "*.ListarPendenciasPontoUseCaseTest"`
  → o primeiro teste falha com 558; os de compilação falham.
- [ ] **Passo 3: implementar.** **Passo 4:** rodar → 0 falhas; `--tests "*.CaracterizacaoJornadaTest"` e
  `--tests "*.CaracterizacaoDiaDeFolgaTest"` sem mudança; suíte completa. Se o teste de paridade apontar um dia
  diferente que não seja de feriado, pare e relate: é outra divergência entre banco e dia.
- [ ] **Passo 5: commit** `fix(banco): banco, histórico e pendências leem os feriados como a tela do dia`.
- [ ] **Aparelho (com backup):** banco da Home, Histórico e Histórico de Ciclos com os mesmos números de antes.

---

## PR 3 — Modelo e migração

Migração `<N>→<N+1>`. Sem uso: nada lê os campos ainda. Revisão adversarial. Aparelho: instalar por cima com backup
e conferir `PRAGMA user_version`.

### Tarefa 3.1: colunas, modelo e mapeadores

**Arquivos:**
- Criar: `domain/model/RegraBonusBanco.kt`; `data/local/database/migration/Migration_<N>_<N+1>.kt`
- Alterar: `domain/model/VersaoJornada.kt` (depois de `adicionalNoturnoPercentual`, `:59`);
  `data/local/database/entity/VersaoJornadaEntity.kt` (campos, `toDomain` em `:186`, `toEntity` em `:238`);
  `data/local/database/MeuPontoDatabase.kt` (`version`, `MIGRATIONS`)
- Gerado: `app/schemas/br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase/<N+1>.json`
- Criar (teste): `data/local/database/migration/Migration<N>To<N+1>Test.kt`, `domain/model/RegraBonusBancoTest.kt`

**Interfaces — produz:**

```kotlin
enum class FatorBanco(val percentual: Int) {
    UM(100), UM_E_MEIO(150), DOIS(200);
    companion object { /** Valor desconhecido vale UM. */ fun dePercentual(valor: Int): FatorBanco }
}

data class RegraBonusBanco(
    val diaFolgaHabilitado: Boolean = false,
    val fatorDiaFolga: FatorBanco = FatorBanco.UM,
    val feriadoHabilitado: Boolean = false,
    val fatorFeriado: FatorBanco = FatorBanco.UM
) { val ligada: Boolean get() = diaFolgaHabilitado || feriadoHabilitado }

// VersaoJornada
val trabalhoDiaFolgaHabilitado: Boolean = false,
val fatorDiaFolgaPercentual: Int = 100,
val feriadoTrabalhadoHabilitado: Boolean = false,
val fatorFeriadoPercentual: Int = 100,
val regraBonusBanco: RegraBonusBanco   // derivado dos quatro campos
fun VersaoJornada.comRegra(regra: RegraBonusBanco): VersaoJornada
```

```sql
ALTER TABLE versoes_jornada ADD COLUMN trabalhoDiaFolgaHabilitado INTEGER NOT NULL DEFAULT 0;
ALTER TABLE versoes_jornada ADD COLUMN fatorDiaFolgaPercentual INTEGER NOT NULL DEFAULT 100;
ALTER TABLE versoes_jornada ADD COLUMN feriadoTrabalhadoHabilitado INTEGER NOT NULL DEFAULT 0;
ALTER TABLE versoes_jornada ADD COLUMN fatorFeriadoPercentual INTEGER NOT NULL DEFAULT 100;
```

- [ ] **Passo 1: testes que falham**

```kotlin
// Migration<N>To<N+1>Test
@Test fun `versoes antigas ficam com a regra desligada e o resto igual`()   // 2 versões; as quatro colunas valem
                                                                           // 0, 100, 0, 100; demais colunas idênticas
@Test fun `colunas novas sao NOT NULL com default`()
@Test fun `horarios e pontos sao preservados`()
// RegraBonusBancoTest
@Test fun `percentual desconhecido vale um`()        // dePercentual(175) == UM; dePercentual(0) == UM
@Test fun `versao devolve a regra dos quatro campos`() // (true, 150, true, 200) → RegraBonusBanco(true, UM_E_MEIO, true, DOIS)
@Test fun `comRegra grava os quatro campos e nada mais`()   // demais campos idênticos, comparados por copy
@Test fun `entidade vai e volta sem perder a regra`()       // toEntity().toDomain() == original
```

- [ ] **Passo 2:** `--tests "*.Migration<N>To<N+1>Test" --tests "*.RegraBonusBancoTest"` → falha de compilação.
- [ ] **Passo 3: implementar** e gerar o schema (`./gradlew :app:compileDebugKotlin`). **Passo 4:** 7 testes, 0 falhas.
- [ ] **Passo 5: commit** `feat(db): regra de bônus do banco na versão de jornada (migração <N>→<N+1>)`.

### Tarefa 3.2: todo caminho que cria, copia ou grava uma versão

**Arquivos:**
- Alterar: `data/repository/VersaoJornadaRepositoryImpl.kt` (`toAuditMap`, `:56`; cópia em `criarNovaVersao`,
  depois de `:251`); `domain/usecase/versaojornada/AtualizarVersaoJornadaUseCase.kt` (`Params`, `:143`; `copy`,
  `:76`); `domain/usecase/versaojornada/CriarVersaoJornadaUseCase.kt` (`Params` e montagem, `:66`)
- Criar (teste): `data/repository/VersaoJornadaRepositoryBonusTest.kt` (molde de
  `VersaoJornadaRepositoryExcedenteTest`), `data/repository/BackupBonusVersaoTest.kt` (molde de
  `BackupSimulacaoVersaoTest`)
- Alterar (teste): `domain/usecase/versaojornada/VersaoJornadaSimulacaoUseCasesTest.kt`

**Interfaces — produz:**

```kotlin
// AtualizarVersaoJornadaUseCase.Params e CriarVersaoJornadaUseCase.Params
val regraBonusBanco: RegraBonusBanco? = null   // nulo: Atualizar mantém a da versão; Criar herda (ver abaixo)
```

Em `criarNovaVersao`, os quatro campos vêm de `base` (padrão desligado sem base). Em `CriarVersaoJornadaUseCase`,
que monta a versão campo a campo a partir dos `Params` (`:66`) e é o caminho da tela de nova versão
(`EditarVersaoSalvar.kt`), `regraBonusBanco` nulo herda a regra da versão do emprego que vale na véspera de
`params.dataInicio` (a de maior `dataInicio` anterior, entre `versoesExistentes`); sem versão anterior, nasce
desligada. Assim a regra não se perde entre este PR e o PR 8 (D1). `CriarEmpregoUseCase.kt:148` e
`OnboardingViewModel.kt:781` não mudam: nascem com o padrão. Nenhum arquivo de
`presentation/screen/settings/versoes` muda neste PR; a tela passa nulo e a regra da versão é preservada na edição.

- [ ] **Passo 1: testes que falham**

```kotlin
// VersaoJornadaRepositoryBonusTest (Room em memória)
@Test fun `criar nova versao copia a regra`()               // F3: base (true, 150, true, 200) → nova igual
@Test fun `criar nova versao sem base nasce desligada`()
@Test fun `versao criada no meio copia a regra da anterior`()   // com versão posterior existente
@Test fun `auditoria registra os quatro campos`()
// VersaoJornadaSimulacaoUseCasesTest
@Test fun `atualizar sem informar a regra mantem a da versao`()   // versão com regra ligada, params.regraBonusBanco = null
@Test fun `atualizar com a regra informada grava`()
@Test fun `criar sem informar a regra herda a da versao anterior`()   // anterior (true, 150, true, 200) → nova igual
@Test fun `criar sem versao anterior nasce desligada`()
@Test fun `criar com a regra informada grava a informada`()
// BackupBonusVersaoTest
@Test fun `backup da versao anterior abre com a regra desligada`()
@Test fun `backup com a regra ligada restaura a regra`()
```

- [ ] **Passo 2:** `--tests "*.VersaoJornadaRepositoryBonusTest" --tests "*.VersaoJornadaSimulacaoUseCasesTest" --tests "*.BackupBonusVersaoTest"`
  → falha de compilação.
- [ ] **Passo 3: implementar.** **Passo 4:** rodar → 0 falhas; `--tests "*.ImpressaoDigitalDadosBackupTest"` sem
  mudança (a tabela já está classificada); os testes do aceite da lei (`*.AceitarAdequacaoUseCaseTest`, em especial
  `versao criada copia tudo da origem`) continuam passando; suíte completa.
- [ ] **Passo 5: commit** `feat(jornada): regra de bônus copiada, auditada e preservada na edição da versão`.
- [ ] **Aparelho (com backup):** `PRAGMA user_version`; Home, Histórico e banco com os números de antes; criar e
  apagar uma versão de teste.

---

## PR 4 — Cálculo do bônus

Sem tela para ligar: na versão publicada nenhuma versão tem a regra. Revisão adversarial. O arquivo-ouro da
Tarefa 1.1 e os da lei têm de continuar idênticos com as chaves desligadas.

### Tarefa 4.1: a regra pura

**Arquivos:**
- Criar: `domain/usecase/bonus/BonusBanco.kt`
- Criar (teste): `domain/usecase/bonus/BonusBancoTest.kt`

**Interfaces — consome:** `RegraBonusBanco` (3.1), `temFeriadoOficial` (2.1), `MarcoLegal` (lei 2.1). **Produz:**

```kotlin
enum class MotivoBonusBanco { DIA_DE_FOLGA, FERIADO }

/** Regra que vale no dia. [minutos] é 0 com fator 1× ou base 0. */
data class BonusDoDia(val motivo: MotivoBonusBanco, val fatorPercentual: Int, val minutos: Int)

object BonusBanco {
    /** Primeiro dia que pode receber bônus (D5). */
    val PISO: LocalDate = MarcoLegal.EC141_ETAPA_1.data

    /** (base × (fator − 100) + 50) / 100; exige base ≥ 0. */
    fun minutos(baseMinutos: Int, fatorPercentual: Int): Int

    /** Nulo quando o dia não recebe a regra (spec §4.1). */
    fun avaliar(
        data: LocalDate,
        regra: RegraBonusBanco,
        diaSemJornada: Boolean,
        feriados: List<Feriado>,
        temAusenciaPrincipal: Boolean,
        saldoFixoPelaAusencia: Boolean,
        baseMinutos: Int,
        folgaCompensatoriaEm: LocalDate? = null     // etapa 2 (Tarefa 10.2)
    ): BonusDoDia?
}
```

- [ ] **Passo 1: testes que falham**

`minutos`:

| Base | Fator | Esperado |
| --- | --- | --- |
| 360 | 150 / 200 / 100 | 180 / 360 / 0 |
| 600 | 150 / 200 | 300 / 600 |
| 45 | 150 | 23 |
| 1 | 150 | 1 |
| 3 | 150 | 2 |
| 2 | 150 | 1 |
| 0 | 200 | 0 |
| 47 | 200 | 47 |

`avaliar` (data sábado 19/12/2026, base 360, sem ausência, salvo indicação; "F" = chave do dia de folga com 1,5×,
"H" = chave do feriado com 2×):

| Teste | Entrada | Esperado |
| --- | --- | --- |
| `sabado sem jornada com a chave ligada` | F; dia sem jornada | `(DIA_DE_FOLGA, 150, 180)` |
| `chaves desligadas` | nenhuma | nulo |
| `fator um marca e nao soma` | F com 1× | `(DIA_DE_FOLGA, 100, 0)` |
| `dia com jornada nao e dia de folga` | F; dia com jornada | nulo |
| `feriado oficial em dia com jornada` | H; feriado `NACIONAL`; base 240 | `(FERIADO, 200, 240)` |
| `feriado so com a chave de folga em dia com jornada` | F; feriado `NACIONAL` | nulo |
| `ponte e facultativo nao dao fator` | H; `[PONTE]`, depois `[FACULTATIVO]`; dia com jornada | nulo |
| `ponte em dia sem jornada vale como dia de folga` | F e H; `[PONTE]`; dia sem jornada | `(DIA_DE_FOLGA, 150, 180)` |
| `as duas chaves ligadas nunca somam` (F6) | F e H; `[MUNICIPAL]`; dia sem jornada; base 120 | `(FERIADO, 200, 120)` |
| `feriado em dia de folga so com a chave de folga` | F; `[MUNICIPAL]`; dia sem jornada; base 120 | `(DIA_DE_FOLGA, 150, 60)` |
| `feriado em dia de folga so com a chave do feriado` | H; idem | `(FERIADO, 200, 120)` |
| `empate fica com o rotulo do feriado` | F 2× e H 2×; idem | `(FERIADO, 200, 120)` |
| `maior fator e o do dia de folga` | F 2× e H 1,5×; idem | `(DIA_DE_FOLGA, 200, 120)` |
| `basta um feriado oficial entre dois` | H; `[PONTE, NACIONAL]`; dia com jornada | `(FERIADO, 200, 360)` |
| `ausencia principal tira o fator` | F; `temAusenciaPrincipal = true` | nulo |
| `saldo fixo pela ausencia tira o fator` | F; `saldoFixoPelaAusencia = true` | nulo |
| `vespera do piso` | F; data 15/12/2026 | nulo |
| `dia do piso` | F; data 16/12/2026; dia sem jornada | `(DIA_DE_FOLGA, 150, 180)` |
| `folga compensatoria anula` | F; `folgaCompensatoriaEm` preenchida | nulo |

- [ ] **Passos 2 a 4:** `--tests "*.BonusBancoTest"` → falha de compilação; implementar; 0 falhas.
- [ ] **Passo 5: commit** `feat(banco): regra do bônus de dia de folga e de feriado trabalhado`.

### Tarefa 4.2: bônus no resumo do dia e no resultado do banco

**Arquivos:**
- Alterar: `domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt` (campos novos junto de `:92–95`; cálculo depois
  do segundo `calcularResultadoAusenciaDia`, `:576–581`; `ResultadoCalculoAusenciaDia`, `:712–718`, ganha
  `temAusenciaPrincipal`); `domain/usecase/ponto/CalcularBancoHorasUseCase.kt` (`ResultadoBancoHoras`, `:98–110`;
  acumulação em `:600–608`; retorno em `:625–637`)
- Criar: `domain/model/DiaComBonus.kt`
- Criar (teste): `domain/usecase/bonus/BonusNoResumoDoDiaTest.kt` (JVM pura), `domain/usecase/bonus/BonusNoBancoTest.kt`
  (sobre `CenarioDiaDeFolga`)

**Interfaces — produz:**

```kotlin
// ResumoDiaCompleto (derivados; nada gravado)
val bonusBancoMinutosCalculado: Int = 0,
val motivoBonusBanco: MotivoBonusBanco? = null,
val fatorBonusPercentual: Int = 100,
val bonusBancoMinutos: Int               // 0 em dia sem registro
val saldoDiaSemBonusMinutos: Int         // saldoDiaMinutos − bonusBancoMinutos
val isTrabalhoComBonus: Boolean          // motivoBonusBanco != null && pontos.isNotEmpty()

data class DiaComBonus(val data: LocalDate, val baseMinutos: Int, val bonus: BonusDoDia)

// ResultadoBancoHoras
val bonusTotalMinutos: Int = 0,
val diasComBonus: List<DiaComBonus> = emptyList()   // só dias com bonus.minutos > 0
```

`saldoDiaMinutosCalculado` passa a ser o saldo de hoje mais o bônus. A regra vem de
`contextoJornadaDia.versaoJornada.regraBonusBanco` e o dia sem jornada, de `contextoJornadaDia.isDiaSemJornada`;
sem contexto não há bônus. A base é `minutosTrabalhados` (depois do teto). Os quatro lugares que montam o contexto
não mudam. `CalcularSaldoDiaUseCase` e `CalcularSaldoSemanalUseCase` não são tocados (D10).

- [ ] **Passo 1: testes que falham**

`BonusNoResumoDoDiaTest` (um teste por linha da spec §4.3; versão seg–sex com 480, sábado e domingo desativados):

| Teste | Dia | Esperado (`saldoDiaMinutos` / `bonusBancoMinutos` / `retidoMinutos`) |
| --- | --- | --- |
| `sabado de 6 horas a 1,5` | sáb 19/12/2026, 08:00–14:00 | 540 / 180 / 0 |
| `sabado de 6 horas a 2` | idem | 720 / 360 / 0 |
| `sabado de 6 horas a 1` | idem | 360 / 0 / 0; `motivoBonusBanco == DIA_DE_FOLGA` |
| `teto atingido a 1,5` | sáb 02/01/2027, 07:00–18:00, teto 600 | 900 / 300 / 60 |
| `teto atingido a 2` | idem | 1200 / 600 / 60 |
| `45 minutos a 1,5` | sáb 26/12/2026, 08:00–08:45 | 68 / 23 / 0 |
| `sabado antes do piso` | sáb 12/12/2026, 4 h | 240 / 0 / 0; motivo nulo |
| `sexta com hora extra` | sex 18/12/2026, 9 h | 60 / 0 / 0 |
| `feriado em dia com jornada a 2` | sex 25/12/2026, `NACIONAL`, 4 h | 480 / 240 / 0 |
| `feriado so com a chave de folga` | idem | 240 / 0 / 0 |
| `feriado no sabado com as duas chaves` | sáb 09/01/2027, `MUNICIPAL`, 2 h | 240 / 120 / 0 |
| `ponte trabalhada` | sex 15/01/2027, `PONTE`, 8 h | 480 / 0 / 0 |
| `facultativo trabalhado` | seg 18/01/2027, `FACULTATIVO`, 4 h | 240 / 0 / 0 |
| `virada que comeca na sexta` | sex 22/01/2027, 8 h + turno 23:30–00:30 | 60 / 0 / 0 |
| `virada que comeca no sabado` | sáb 23/01/2027, 20:00–01:00 | 450 / 150 / 0 |
| `day off com ponto` | sáb 16/01/2027, `DayOff`, 2 h; depois `Folga` com `DAY_OFF` | 120 / 0 / 0 nos dois |
| `ferias e falta justificada com ponto` | sáb, 2 h | 120 / 0 / 0 |
| `abono nao entra na base` | sáb, 2 h de ponto e declaração | `bonusBancoMinutos == 60` (1,5×) |
| `saldo sem bonus e o saldo de hoje` | sáb de 6 h a 1,5× | `saldoDiaSemBonusMinutos == 360` |
| `sem contexto nao ha bonus` | `invokeComDados` sem `contextoJornadaDia` | bônus 0, motivo nulo |
| `modo POR_CATEGORIA fica travado` | sáb de 6 h diurnas, `POR_CATEGORIA`, 1,5× | 540 / 180 / 0 (sem promessa para hora noturna) |

`BonusNoBancoTest` (`semear(2026, 528)` + `semearDiasDeFolga()`, hoje 31/01/2027; "regra ligada" = a versão do
cenário, que começa em 01/10/2026, gravada com dia de folga 1,5× e feriado 2×):

```kotlin
@Test fun `chaves desligadas o arquivo-ouro continua igual`()
@Test fun `versao anterior ao piso nao da bonus antes de 16 de dezembro`() = runTest {      // F1
    // regra ligada: as linhas de 01/10 a 15/12/2026 do retratoFolga são idênticas às do arquivo-ouro;
    // 12/12/2026 continua com 240
}
@Test fun `dias com bonus do cenario`() = runTest {
    // regra ligada: bônus por dia = 19/12: 180; 25/12: 240; 26/12: 23; 02/01: 300; 09/01: 120; 23/01: 150
    // 12/12, 15/01, 16/01 e 22/01: 0
    val r = cenario.calcularBanco.calcularParaPeriodo(id, LocalDate.of(2026, 10, 1), LocalDate.of(2027, 1, 31))
    assertThat(r.bonusTotalMinutos).isEqualTo(1013)
    assertThat(r.diasComBonus.map { it.data.toString() }).containsExactly(
        "2026-12-19", "2026-12-25", "2026-12-26", "2027-01-02", "2027-01-09", "2027-01-23").inOrder()
}
@Test fun `banco sobe exatamente o total do bonus`()   // calcularBancoHistoricoAteData(31/01/2027): ligada − desligada == 1013
@Test fun `retido nao muda com a regra`()              // 02/01/2027: retidoMinutos == 60 nos dois estados
@Test fun `os arquivos-ouro da lei continuam iguais`()
```

- [ ] **Passo 2:** `--tests "*.BonusNoResumoDoDiaTest" --tests "*.BonusNoBancoTest"` → falha de compilação.
- [ ] **Passo 3: implementar**, com comentário citando D5, D6 e D8. **Passo 4:** rodar → 0 falhas;
  `--tests "*.ObterResumoDiaCompletoUseCaseTest" --tests "*.CalcularBancoHorasUseCaseTest" --tests "*.TetoDiarioRegressaoTest"`
  sem mudança; suíte completa. Se 1013 não bater, pare e relate.
- [ ] **Passo 5: commit** `feat(banco): bônus de dia de folga e de feriado no saldo do dia e no banco`.

### Tarefa 4.3: turno aberto projeta o bônus

**Arquivos:**
- Alterar: `domain/usecase/ponto/CalculoResumoVisualDiaUseCase.kt` (a função da Tarefa 1.3)
- Alterar (teste): `domain/usecase/ponto/SaldoDiaVisualUnicoTest.kt`

**Interfaces:** a assinatura da Tarefa 1.3 não muda. Com turno aberto e `resumo.motivoBonusBanco != null`, a
projeção soma `BonusBanco.minutos(trabalhado visual já limitado pelo teto, resumo.fatorBonusPercentual)`.

- [ ] **Passo 1: testes que falham**

```kotlin
@Test fun `turno aberto em dia de folga projeta o bonus`()     // F5: sábado a 1,5×, visual 200 → 300
@Test fun `projecao com bonus para no teto`()                  // teto 600, visual 700 → 900
@Test fun `ao fechar o turno o valor e o mesmo da projecao`()  // visual 360 aberto == resumo fechado de 360 → 540
@Test fun `dia fechado com bonus mostra o saldo do resumo`()   // 540
@Test fun `turno aberto sem regra continua como antes`()       // sábado sem a chave, visual 200 → 200
```

- [ ] **Passos 2 a 4:** `--tests "*.SaldoDiaVisualUnicoTest"` → 3 falham (os dois últimos já passam); implementar; 0 falhas; suíte completa.
- [ ] **Passo 5: commit** `feat(saldo): cartão, widget e relógio projetam o bônus com turno aberto`.

---

## PR 5 — Exibição nas telas

**Espera:** mockups aprovados (linha do bônus no cartão da Home e no Histórico; linha na explicação do saldo) e as
telas envolvidas fora da padronização em andamento. Não mexe em cálculo. Na versão publicada nada aparece, porque
nenhum dia tem bônus até o PR 9.

### Tarefa 5.0: mockups (portão)

- [ ] Carregar a skill de design e mostrar ao dono, a 360dp com fonte 2.0×: cartão do dia da Home (turno fechado e
  aberto), cartão e painel do dia do Histórico, linha da explicação do saldo. Em cada um, os três estados: dia de
  folga com bônus, feriado com bônus e fator 1× (só a marca). Sem aprovação registrada, nada abaixo começa.

### Tarefa 5.1: linha do bônus e marca do dia

**Arquivos:**
- Criar: `presentation/components/BonusBancoLinha.kt` (molde de `RetidoAguardandoConciliacao.kt`);
  `app/src/main/res/values/strings_bonus_banco.xml`
- Alterar: `presentation/components/ResumoCard.kt` (junto da linha do retido, `:176`);
  `presentation/screen/history/HistoryDiaCard.kt` (`:188`); `presentation/screen/history/HistoryPainelDia.kt`
  (`:158–159`)
- Criar (teste): `presentation/components/BonusBancoLinhaTest.kt`; capturas Roborazzi dos três lugares

**Interfaces — produz:**

```kotlin
/** Nulo quando não há o que mostrar (dia sem a regra, ou sem ponto). */
internal fun textoBonusBanco(res: Resources, resumo: ResumoDiaCompleto): String?
@Composable internal fun LinhaBonusBanco(resumo: ResumoDiaCompleto, modifier: Modifier = Modifier)
```

Textos (sujeitos à aprovação do dono no mockup): "Bônus de dia de folga", "Bônus de feriado trabalhado", a conta
"%1$s × %2$s" e as marcas "Trabalho em dia de folga" e "Feriado trabalhado". O fator é formatado pelo idioma
("1,5" em pt-BR; "1.5" em en-US).

- [ ] **Testes:** `dia de folga com bonus mostra a linha e a conta` (360 min a 1,5× → contém "6h00 × 1,5" e o
  bônus de 3h00, no formato de duração do app); `feriado usa o rotulo de feriado`; `fator um mostra so a marca`;
  `sabado sem ponto nao mostra a marca` (F7); `dia sem a regra nao mostra nada`. Comando:
  `--tests "*.BonusBancoLinhaTest"`.
- [ ] Catracas, capturas, commit `feat(ui): linha do bônus e marca do dia na Home e no Histórico`.

### Tarefa 5.2: explicação do saldo e lista de dias com hora extra

**Arquivos:**
- Alterar: `presentation/screen/bancohoras/ExplicacaoSaldoViewModel.kt` (`ExplicacaoDiaUI`, `:22–31`; montagem,
  `:73–85`), `ExplicacaoSaldoScreen.kt`; `domain/usecase/relatorio/ListarDiasComHoraExtraUseCase.kt:46` e `:53`
- Alterar (teste): `domain/usecase/relatorio/ListarDiasComHoraExtraUseCaseTest.kt`; `ExplicacaoSaldoCapturaTest`
- Criar (teste): `presentation/screen/bancohoras/ExplicacaoSaldoViewModelBonusTest.kt`

**Interfaces — produz:**

```kotlin
// ExplicacaoDiaUI
val bonusMinutos: Int = 0,
val motivoBonus: MotivoBonusBanco? = null,
val fatorBonusPercentual: Int = 100
```

`ListarDiasComHoraExtraUseCase` passa a filtrar e a mostrar `saldoDiaSemBonusMinutos`.

- [ ] **Testes:** `dia com bonus leva o bonus e o fator a explicacao` (sábado de 360 a 1,5× → trabalhados 360,
  previstos 0, saldo 540, bônus 180, fator 150); `dia sem bonus fica como antes`; `bonus nao cria hora extra`
  (limite de 400 min, sábado de 360 a 1,5× → o dia não entra na lista); `dia de folga acima do limite entra com o
  saldo sem bonus` (limite 300 → entra com 360).
- [ ] Catracas, capturas, commit `feat(banco): bônus na explicação do saldo; hora extra sem bônus`.
- [ ] **Aparelho (com backup), build de depuração:** ligar a regra numa versão de teste, registrar um sábado e
  conferir Home, Histórico, explicação, widget e relógio a 360dp com fonte 2.0×. Mostrar antes × depois ao dono.

---

## PR 6 — Exibição nos documentos

**Espera:** imagem antes × depois do PDF e do CSV aprovada pelo dono; PR 1 da C-88 (`TextoDominio`) e os PRs 28
(CSV e compartilhamento) e 29 (PDF) da C-88, que mexem nos mesmos arquivos. Revisão adversarial (documento que sai
do app). Sem dia com bônus no período, PDF e CSV saem byte a byte iguais aos de antes.

### Tarefa 6.1: espelho PDF e resumo de período

**Arquivos:**
- Alterar: `domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt` (linha do dia, perto de `:383–442`; total no
  resumo, perto de `:636`); `domain/usecase/relatorio/GerarResumoPeriodoUseCase.kt` (`:134`)
- Criar (teste): `domain/usecase/relatorio/EspelhoBonusTest.kt`

**Interfaces — produz:** no resumo de período, `bonusTotalMinutos: Int = 0`. No espelho, uma função pura
`internal fun linhaBonusEspelho(dia: ResumoDiaCompleto): TextoDominio?` e o total do bônus no bloco de totais. A
coluna de trabalhado continua com as horas reais.

- [ ] **Testes:** `dia com bonus gera a linha` (360 a 1,5× → chave do rótulo de dia de folga com os argumentos
  360, 150 e 180); `feriado usa a chave do feriado`; `dia sem bonus nao gera linha`; `total do periodo soma os
  bonus` (cenário da Tarefa 1.1 com a regra ligada → 1013); `periodo sem bonus nao mostra o total`;
  `horas reais do dia nao mudam` (trabalhado do sábado continua 360).
- [ ] Commit `feat(relatorios): bônus no espelho de ponto e no resumo do período`.

### Tarefa 6.2: CSV e compartilhar o dia

**Arquivos:**
- Alterar: `domain/usecase/relatorio/ExportarRelatorioCsvUseCase.kt` (cabeçalho e `:170`);
  `domain/model/CompartilhamentoDia.kt` (`DadosCompartilhamentoDia`, `:30–40`);
  `domain/usecase/ponto/GerarTextoCompartilhamentoDiaUseCase.kt` (`:36–42`);
  `presentation/screen/home/HomeCompartilharDia.kt` (`:48`)
- Alterar (teste): `domain/usecase/relatorio/ExportarRelatorioCsvUseCaseTest.kt`,
  `domain/usecase/ponto/GerarTextoCompartilhamentoDiaUseCaseTest.kt`

**Interfaces — produz:**

```kotlin
// DadosCompartilhamentoDia
val bonusMinutos: Int = 0,
val motivoBonus: MotivoBonusBanco? = null,
val fatorBonusPercentual: Int = 100
```

A linha do bônus no texto compartilhado acompanha a opção "saldo do dia" e vem antes dela. No CSV a coluna do
bônus entra depois da coluna do saldo, só quando o período tem bônus.

- [ ] **Testes:** `csv sem bonus e identico ao de antes` (compara com o texto gerado antes da mudança, guardado no
  teste); `csv com bonus ganha a coluna e o saldo com bonus` (sábado: bônus 180, saldo 540); `compartilhar mostra o
  bonus quando o saldo esta marcado`; `compartilhar sem a opcao de saldo nao mostra o bonus`; `dia sem bonus
  compartilha como antes`.
- [ ] Commit `feat(relatorios): bônus no CSV e no texto de compartilhar o dia`.
- [ ] **Aparelho (com backup), build de depuração:** PDF, CSV e "Compartilhar o dia" de um período com um sábado
  de teste, comparados com os de antes.

---

## PR 7 — Regra por data: prévia e gravação

Domínio e dados. Ninguém chama ainda. Revisão adversarial. Depende do PR 4 e dos PRs 6 e 7 da lei
(`JornadaInformada`, transação no repositório de versões).

### Tarefa 7.1: comando e lista de versões simulada (puro)

**Arquivos:**
- Criar: `domain/model/ComandoRegraBonus.kt`, `domain/usecase/bonus/SimularVersoesComRegra.kt`
- Criar (teste): `domain/usecase/bonus/SimularVersoesComRegraTest.kt`

**Interfaces — consome:** `JornadaInformada` (lei 6.1), `ID_VERSAO_SIMULADA` (lei 7.2), `comRegra` (3.1). **Produz:**

```kotlin
data class ComandoRegraBonus(val empregoId: Long, val aPartirDe: LocalDate, val regra: RegraBonusBanco)

/** Versões e horários como ficariam depois de aplicar o comando. Espelha criarNovaVersao quando a data cai no meio de uma versão. */
fun simularVersoesComRegra(atual: JornadaInformada, comando: ComandoRegraBonus): JornadaInformada

/** True se a data cai depois do início de uma versão que vale nela (o aceite cria uma versão). */
fun divideVersao(versoes: List<VersaoJornada>, aPartirDe: LocalDate): Boolean
```

Regras: toda versão com `dataInicio >= aPartirDe` recebe a regra. Se uma versão vale em `aPartirDe` e começou
antes, ela termina na véspera e nasce uma cópia (id `ID_VERSAO_SIMULADA`, mesmos horários) de `aPartirDe` até o
fim que a original tinha, com a marca `vigente` que a original tinha, já com a regra. Versões anteriores não mudam.
É o que `criarNovaVersao` já faz quando há versão posterior (`VersaoJornadaRepositoryImpl.kt:181–209`, conferido):
fecha a anterior na véspera, termina a nova na véspera da próxima e só marca `vigente` quando não há próxima.

- [ ] **Passo 1: testes que falham** (V1 desde 01/10/2026, vigente; "V1+V2" acrescenta V2 desde 11/01/2027, vigente,
  com V1 terminando em 10/01/2027)

| Teste | Versões | `aPartirDe` | Esperado |
| --- | --- | --- | --- |
| `data no meio da unica versao divide` | V1 | 16/12/2026 | V1 até 15/12 sem regra e não vigente; cópia de 16/12 sem fim, vigente, com regra |
| `data igual ao inicio nao divide` | V1 | 01/10/2026 | uma versão, com regra; `divideVersao == false` |
| `data anterior a primeira versao aplica em todas` | V1 | 01/09/2026 | uma versão, com regra |
| `versao posterior tambem recebe` (F8) | V1+V2 | 16/12/2026 | V1 até 15/12 sem regra; cópia de 16/12 a 10/01 com regra, não vigente; V2 com regra, vigente |
| `data na versao mais nova nao toca a antiga` | V1+V2 | 20/01/2027 | V1 intacta; V2 até 19/01 sem regra; cópia de 20/01 com regra, vigente |
| `horarios da copia sao os da origem` | V1 | 16/12/2026 | `horariosPorVersaoId[ID_VERSAO_SIMULADA]` iguais aos de V1 |
| `so a regra muda na copia` | V1 | 16/12/2026 | cópia igual a V1 fora id, datas, `vigente` e os quatro campos |

- [ ] **Passos 2 a 4:** `--tests "*.SimularVersoesComRegraTest"` → falha de compilação; implementar; 7 testes, 0 falhas.
- [ ] **Passo 5: commit** `feat(banco): versões simuladas para a prévia da regra de bônus`.

### Tarefa 7.2: `SimularRegraBonusUseCase` (prévia)

**Arquivos:**
- Criar: `domain/model/PreviaRegraBonus.kt`, `domain/usecase/bonus/SimularRegraBonusUseCase.kt`
- Criar (teste): `domain/usecase/bonus/SimularRegraBonusUseCaseTest.kt`

**Interfaces — consome:** `calcularBancoHistoricoAteData(…, jornada)` e `calcularParaPeriodo(…, jornada)` (lei
6.1); `diasComBonus` (4.2); `simularVersoesComRegra` (7.1); `FechamentoPeriodoRepository.buscarFechamentosBancoHoras`;
`ConciliacaoRepository.listarMovimentosPorPeriodo`; `AjusteSaldoRepository.buscarPorPeriodo`. **Produz:**

```kotlin
data class DiaAfetadoBonus(
    val data: LocalDate, val baseMinutos: Int,
    val bonusAntesMinutos: Int, val bonusDepoisMinutos: Int, val motivo: MotivoBonusBanco?
)
data class PreviaRegraBonus(
    val aPartirDe: LocalDate,
    val bancoAntesMinutos: Int,
    val bancoDepoisMinutos: Int,
    val diasAfetados: List<DiaAfetadoBonus>,          // só dias em que o bônus muda, em ordem de data
    val divideVersao: Boolean,
    val temCicloFechadoNaJanela: Boolean,
    val temConciliacaoNaJanela: Boolean,
    val diasComAjusteManualPositivo: List<LocalDate>  // entre os dias afetados
)
class SimularRegraBonusUseCase @Inject constructor(/* repositórios acima + CalcularBancoHorasUseCase */) {
    suspend operator fun invoke(comando: ComandoRegraBonus, hoje: LocalDate): Result<PreviaRegraBonus>
}
```

Falhas (`Result.failure`, texto pelo mecanismo de erro em vigor na hora do PR): data futura ("A regra não pode
começar no futuro."); data anterior ao piso ("A regra não pode começar antes de 16/12/2026.", com a data vinda de
`BonusBanco.PISO`). Os dias afetados saem da diferença entre `calcularParaPeriodo(empregoId, aPartirDe, hoje)` com a
jornada gravada e com a simulada.

- [ ] **Passo 1: testes que falham** (`CenarioDiaDeFolga`, hoje 31/01/2027; regra = dia de folga 1,5× e feriado 2×)

```kotlin
@Test fun `inicio hoje nao muda nenhum dia`()        // aPartirDe 31/01/2027 → diasAfetados vazio,
                                                     // bancoDepois == bancoAntes, divideVersao == true
@Test fun `recuo ate o piso lista os seis dias`()    // aPartirDe 16/12/2026 → datas 19/12, 25/12, 26/12, 02/01,
                                                     // 09/01, 23/01; bancoDepois − bancoAntes == 1013
@Test fun `recuo parcial lista so os dias da janela`()   // aPartirDe 01/01/2027 → 02/01, 09/01, 23/01; diferença 570
@Test fun `data futura e recusada`()                 // 01/02/2027 → isFailure
@Test fun `data anterior ao piso e recusada`()       // 15/12/2026 → isFailure
@Test fun `ciclo fechado na janela e avisado`()      // semear(..., fechamentoNaJanela = true) → true
@Test fun `conciliacao na janela e avisada`()        // um movimento em 02/01/2027 → true
@Test fun `ajuste manual positivo em dia afetado e listado`()   // ajuste manual de +180 em 19/12/2026 → [19/12]
@Test fun `trocar o fator mostra antes e depois`()   // regra já ligada a 1,5×; comando com dia de folga 2× desde
                                                     // 01/01/2027 → 02/01: 300 → 600; 23/01: 150 → 300; 09/01 não entra
@Test fun `desligar lista os dias que perdem o bonus`()   // regra ligada; comando desligado desde 16/12 → seis
                                                     // dias com bonusDepois 0; diferença −1013
```

- [ ] **Passos 2 a 4:** `--tests "*.SimularRegraBonusUseCaseTest"` → falha de compilação; implementar; 10 testes,
  0 falhas. Se 1013 ou 570 não baterem, pare e relate.
- [ ] **Passo 5: commit** `feat(banco): prévia do banco antes × depois da regra de bônus`.

### Tarefa 7.3: gravação numa transação

**Arquivos:**
- Criar: `domain/usecase/bonus/AplicarRegraBonusUseCase.kt`
- Alterar: `domain/repository/VersaoJornadaRepository.kt`, `data/repository/VersaoJornadaRepositoryImpl.kt` (usa a
  transação introduzida pela lei 7.3)
- Criar (teste): `domain/usecase/bonus/AplicarRegraBonusUseCaseTest.kt`

**Interfaces — produz:**

```kotlin
// VersaoJornadaRepository
/** Divide a versão em que a data cai (se preciso) e grava a regra em toda versão da data em diante, numa transação. [conferir] lança para desfazer. */
suspend fun aplicarRegraBonus(comando: ComandoRegraBonus, conferir: suspend () -> Unit)

class AplicarRegraBonusUseCase @Inject constructor(
    private val versaoJornadaRepository: VersaoJornadaRepository,
    private val calcularBancoHorasUseCase: CalcularBancoHorasUseCase,
    private val recalcularSaldosFechamentosBancoUseCase: RecalcularSaldosFechamentosBancoUseCase
) { suspend operator fun invoke(comando: ComandoRegraBonus, previa: PreviaRegraBonus, hoje: LocalDate): Result<Unit> }
```

`aplicarRegraBonus`, dentro da transação: se uma versão vale em `aPartirDe` e começou antes, chama
`criarNovaVersao(empregoId, aPartirDe, descricao = null, copiarDaVersaoAnterior = true)`; depois grava a regra, com
`atualizar` (auditoria), em cada versão do emprego com `dataInicio >= aPartirDe`; por fim chama `conferir`. O caso
de uso recusa as mesmas datas da 7.2, confere `calcularBancoHistoricoAteData(empregoId, hoje) ==
previa.bancoDepoisMinutos` (senão lança `PreviaDivergenteException`, da lei 7.3) e, depois da transação, chama
`recalcularSaldosFechamentosBancoUseCase(empregoId)`. A chamada da Home roda uma vez só por instalação
(`HomeCicloBancoHoras.kt:67–71`) e não serve para isto.

- [ ] **Passo 1: testes que falham** (`CenarioDiaDeFolga`; prévia vinda da 7.2)

```kotlin
@Test fun `banco depois de gravar e igual ao da previa`()
@Test fun `dias ate 15 de dezembro ficam identicos ao arquivo-ouro`()     // aPartirDe 16/12/2026
@Test fun `gravar com inicio hoje nao muda nenhum dia`()                  // retratoFolga inteiro igual ao ouro
@Test fun `versao criada copia tudo da origem`()   // igual campo a campo, fora id, dataInicio, dataFim,
    // numeroVersao, vigente, criadoEm, atualizadoEm e os quatro campos; horários dos sete dias idênticos
@Test fun `todas as versoes da data em diante recebem a regra`()          // F8: com versão extra desde 11/01/2027
@Test fun `data igual ao inicio de uma versao nao cria versao`()          // aPartirDe 11/01/2027: mesma contagem
@Test fun `falha na conferencia nao deixa nada gravado`()   // previa.copy(bancoDepoisMinutos = +1): isFailure,
    // versões e horários iguais aos de antes, versão anterior com dataFim nulo
@Test fun `fechamento na janela e regravado igual a serie`()   // F4: fechamentoNaJanela = true; a linha F de dezembro
    // == calcularParaPeriodo(01/12, 31/12).bancoHoras.saldoTotalMinutos depois de gravar
@Test fun `desligar na mesma data devolve o banco`()   // liga em 16/12 e desliga em 16/12: banco e retratoFolga
    // iguais aos de antes; a versão criada na divisão continua existindo
@Test fun `vigente fica em uma so versao`()
@Test fun `toda data continua com versao`()            // buscarPorEmpregoEData != null de 01/10/2026 a 31/01/2027
@Test fun `nunca grava data futura nem anterior ao piso`()
@Test fun `aceite da adequacao depois da regra ligada mantem a regra`()   // F3: regra desde 16/12/2026; aceite da
    // lei (AceitarAdequacaoUseCase) com início em 04/01/2027; a versão nova tem a regra e os bônus de 09/01 e
    // 23/01 continuam 120 e 150
```

- [ ] **Passos 2 a 4:** `--tests "*.AplicarRegraBonusUseCaseTest"` → falha de compilação; implementar; 13 testes,
  0 falhas; suíte completa.
- [ ] **Passo 5: commit** `feat(banco): regra de bônus gravada por data, em transação, conferida contra a prévia`.

---

## PR 8 — Telas da regra (atrás da flag)

**Espera:** mockups aprovados (atalho na tela do emprego; tela da regra; passo de data e prévia; seção na edição e
na comparação de versão) e as telas de emprego e de versão fora da padronização em andamento. Aparelho com backup.

### Tarefa 8.0: mockups (portão)

- [ ] Carregar a skill de design, inventariar os campos e mostrar os quatro mockups ao dono, a 360dp com fonte
  2.0×, com os textos de ajuda da spec §2. Sem aprovação registrada, nada abaixo começa.

### Tarefa 8.1: flag, tela da regra e prévia

**Arquivos:**
- Criar: `presentation/screen/bonusbanco/BonusBancoFlag.kt`, `RegraBonusBancoViewModel.kt`,
  `RegraBonusBancoUiState.kt`, `RegraBonusBancoScreen.kt`, `PreviaRegraBonusConteudo.kt`; destino em
  `presentation/navigation/MeuPontoDestinations.kt` e `MeuPontoNavHost.kt`
- Alterar: `strings_bonus_banco.xml`
- Criar (teste): `presentation/screen/bonusbanco/RegraBonusBancoViewModelTest.kt`; capturas Roborazzi

**Interfaces — consome:** 7.2, 7.3. **Produz** (contrato do ViewModel; o layout vem do mockup):

```kotlin
internal val BONUS_BANCO_HABILITADO: Boolean = BuildConfig.DEBUG

data class RegraBonusBancoUiState(
    val regraGravada: RegraBonusBanco = RegraBonusBanco(),   // a da versão que vale hoje
    val valeDesde: LocalDate? = null,     // início do trecho contínuo de versões com a regra gravada, nunca antes do piso
    val regraEditada: RegraBonusBanco = RegraBonusBanco(),
    val aPartirDe: LocalDate? = null,     // padrão: hoje
    val previa: PreviaRegraBonus? = null,
    val erro: String? = null,
    val concluido: Boolean = false
)
fun alterarRegra(regra: RegraBonusBanco); fun alterarData(data: LocalDate); fun confirmar()
```

- [ ] **Testes:** `abre com a regra da versao de hoje e a data de hoje`; `mudar a chave refaz a previa`; `data
  anterior ao piso mostra erro e nao habilita confirmar`; `data futura mostra erro`; `inicio hoje diz que nenhum
  dia muda`; `confirmar com previa divergente mostra erro e nao conclui`; `confirmar conclui`; `sem mudanca na
  regra nao habilita confirmar`; `vale desde nunca e anterior ao piso`. Comando: `--tests "*.RegraBonusBancoViewModelTest"`.
- [ ] Catracas, capturas, commit `feat(banco): tela da regra de bônus com data e prévia (atrás da flag)`.

### Tarefa 8.2: atalho na tela do emprego

**Arquivos:**
- Alterar: `presentation/screen/settings/empregos/EmpregoSettingsDetailScreen.kt` (`secoesDoEmprego`, `:281`, seção
  `SECAO_PONTO_JORNADA`; parâmetro novo `onRegraBonus`), `EmpregoSettingsDetailViewModel.kt` (estado com a regra da
  versão vigente); índice da busca de configurações, se a tela do emprego estiver nele

- [ ] **Testes:** `flag desligada nao mostra o atalho`; `resumo mostra desligado`; `resumo mostra os fatores
  ligados` (dia de folga 1,5× e feriado 2×); `so uma chave ligada mostra so ela`. Capturas regravadas.
- [ ] Commit `feat(config): atalho da regra de bônus na tela do emprego (atrás da flag)`.

### Tarefa 8.3: a regra na edição e na comparação de versão

**Arquivos:**
- Alterar: `presentation/screen/settings/versoes/EditarVersaoUiState.kt`, `EditarVersaoAction.kt`,
  `EditarVersaoAlteracoes.kt` (`CampoVersao`, `:24`), `EditarVersaoSalvar.kt` (passa `regraBonusBanco` aos
  `Params`), `EditarVersaoViewModel.kt` (ao criar, a tela mostra a regra que a versão vai herdar: a da versão que vale na
  véspera da data de início escolhida);
  `presentation/screen/settings/versoes/comparar/` (linhas novas)
- Criar: `presentation/screen/settings/versoes/EditarVersaoSecaoBonus.kt`

- [ ] **Testes:** `flag desligada nao mostra a secao e mantem a regra ao salvar`; `editar a chave marca o campo
  como alterado`; `criar versao pela tela parte da regra da versao anterior`; `comparar versoes mostra a diferenca
  de fator`; `regra ligada em versao anterior ao piso mostra o aviso de que so vale de 16/12/2026 em diante`.
- [ ] Commit `feat(jornada): regra de bônus na edição e na comparação de versão (atrás da flag)`.
- [ ] **Aparelho (com backup), flag ligada na build de depuração:** roteiro da spec §10 (ligar com início hoje;
  sábado de teste; recuar a data e conferir a prévia contra o resultado; trocar o fator; desligar). Mostrar
  antes × depois ao dono.

---

## PR 9 — Liberação da etapa 1

**Espera:** decisão do dono de ligar a flag. Depende do PR 8.

- [ ] **9.1 Textos.** Toda frase conferida contra a spec §2: nenhuma diz que a lei manda o fator, nenhuma fala em
  pagamento, nenhuma destaca um fator. O aviso de folga compensatória (até a etapa 2) está na tela da regra.
- [ ] **9.2 Flag.** `BONUS_BANCO_HABILITADO = true`. Suíte completa e catracas.
- [ ] **9.3 Aparelho (com backup, roteiro completo da spec §10).** Inclui conferir que, sem ligar nada, Home,
  Histórico, banco, widget e relógio mostram os números de antes.
- [ ] **9.4 Documentos.** Resumo no `docs/PLANEJAMENTO.md`; itens de acompanhamento da spec §15 registrados; nota de
  lançamento só quando o dono avisar que vai publicar.

---

## PR 10 — Etapa 2: folga compensatória, modelo e cálculo (D11)

Migração `<N>→<N+1>`. Revisão adversarial. Sem tela: nada grava o vínculo ainda.

### Tarefa 10.1: coluna, modelo, consulta e exportação

**Arquivos:**
- Criar: `data/local/database/migration/Migration_<N>_<N+1>.kt`, teste `Migration<N>To<N+1>Test.kt`
- Alterar: `data/local/database/entity/AusenciaEntity.kt` e o mapeador; `domain/model/ausencia/Ausencia.kt`
  (`val compensaDiaTrabalhado: LocalDate? = null`); o DAO de ausências; `domain/repository/AusenciaRepository.kt` e
  a implementação; `domain/model/privacidade/ExportacaoDados.kt` (`AusenciaExportDto`, `:79`);
  `domain/usecase/privacidade/ExportarDadosUseCase.kt`; `MeuPontoDatabase.kt`
- Alterar (teste): `domain/usecase/privacidade/ExportarDadosUseCaseTest.kt`

**Interfaces — produz:** `ALTER TABLE ausencias ADD COLUMN compensaDiaTrabalhado TEXT` e

```kotlin
// AusenciaRepository
/** Dia trabalhado → data da folga ativa que o compensa, para os dias trabalhados em [inicio, fim]. */
suspend fun buscarFolgasCompensatorias(empregoId: Long, inicio: LocalDate, fim: LocalDate): Map<LocalDate, LocalDate>
fun observarFolgaCompensatoriaDoDia(empregoId: Long, diaTrabalhado: LocalDate): Flow<LocalDate?>
```

- [ ] **Testes:** `ausencias antigas ficam sem vinculo e o resto igual`; `coluna nova aceita nulo`; `consulta acha
  a folga fora do periodo carregado` (sábado 19/12/2026 compensado por folga em 05/01/2027; busca de 01/12 a 31/12
  → `{19/12 → 05/01}`); `folga inativa nao conta`; `exportacao leva o vinculo`.
- [ ] Commit `feat(db): vínculo da folga compensatória com o dia trabalhado (migração <N>→<N+1>)`.

### Tarefa 10.2: o cálculo do dia recebe o vínculo

**Arquivos:**
- Alterar: `domain/usecase/ponto/ObterResumoDiaCompletoUseCase.kt` (`invoke`, `:362`; `invokeComPrecarregados`,
  `:398`; `invokeComDados`, `:418`; `observar`, `:616`); `domain/usecase/ponto/CalcularBancoHorasUseCase.kt` (os
  três pontos de carga, `:173`, `:293`, `:349`, e `calcularBancoHorasInterno`);
  `presentation/screen/history/HistoryCarga.kt` e `MontarDiasHistoricoUseCase.kt`;
  `domain/usecase/pendencias/ListarPendenciasPontoUseCase.kt`;
  `domain/usecase/relatorio/ObterResumoPeriodoCompletoUseCase.kt`
- Criar: `domain/usecase/ausencia/validacao/ValidarFolgaCompensatoriaUseCase.kt`
- Criar (teste): `domain/usecase/bonus/FolgaCompensatoriaTest.kt`,
  `domain/usecase/ausencia/validacao/ValidarFolgaCompensatoriaUseCaseTest.kt`

**Interfaces — produz:**

```kotlin
// ObterResumoDiaCompletoUseCase
suspend fun invokeComPrecarregados(…, folgaCompensatoriaEm: LocalDate? = null): ResumoDiaCompleto
fun invokeComDados(…, folgaCompensatoriaEm: LocalDate? = null): ResumoDiaCompleto
// ResumoDiaCompleto
val folgaCompensatoriaEm: LocalDate? = null

class ValidarFolgaCompensatoriaUseCase @Inject constructor(/* AusenciaRepository, ObterResumoDiaCompletoUseCase */) {
    suspend operator fun invoke(ausencia: Ausencia): Result<Unit>
}
```

`invoke` e `observar` consultam o vínculo do dia; os caminhos em lote carregam o mapa do período uma vez. O
parâmetro chega a `BonusBanco.avaliar` (4.1). Regras da validação (spec §8): tipo `Folga` (simples ou day off) ou
`DayOff`; um dia só; o dia trabalhado tem ponto e `motivoBonusBanco != null` sem o vínculo; nenhuma outra folga
ativa compensa o mesmo dia; a folga não compensa a própria data.

- [ ] **Testes** (cenário pequeno próprio: versão seg–sex com 480, regra a 1,5× desde 16/12/2026, sábado
  19/12/2026 com 08:00–14:00 e `DayOff` na terça 22/12/2026, sem ponto, ligado ao dia 19):
  `folga ligada anula o bonus` (19/12: saldo 360, bônus 0, `folgaCompensatoriaEm == 22/12`); `as horas reais
  continuam creditadas` (banco sobe 360 e não 540); `apagar a folga devolve o bonus` (540 / 180); `desativar a
  folga devolve o bonus`; `banco, historico, pendencias e periodo veem o mesmo` (os quatro com bônus 0 no dia 19);
  `vale para feriado trabalhado`; validação: `compensacao de banco nao pode ligar`; `folga de dois dias nao pode
  ligar`; `dia sem ponto nao pode ser compensado`; `dia sem a regra nao pode ser compensado`; `segunda folga para
  o mesmo dia e recusada`; `chaves desligadas o arquivo-ouro continua igual`.
- [ ] Commit `feat(banco): folga compensatória anula o bônus do dia trabalhado`.
- [ ] **Aparelho (com backup):** `PRAGMA user_version`; os números de antes.

---

## PR 11 — Etapa 2: telas

**Espera:** mockup aprovado (campo no formulário de ausência; indicação no dia trabalhado e na folga).

**Arquivos:** `presentation/screen/ausencias/form/` (`AusenciaFormSecoes.kt`, `AusenciaFormViewModel.kt`,
`AusenciaFormRegras.kt`, `AusenciaFormAlteracoes.kt`); `presentation/components/BonusBancoLinha.kt` (texto
"Compensado com folga em %1$s" no lugar da linha do bônus); `linhaBonusEspelho` (6.1), CSV e compartilhar (6.2);
`presentation/screen/bonusbanco/RegraBonusBancoScreen.kt` (sai o aviso provisório); `strings_bonus_banco.xml`.

- [ ] **Tarefa 11.0: mockups (portão).**
- [ ] **Testes:** `campo so aparece para folga e day off com a regra ligada`; `lista oferece so dias trabalhados
  com bonus e sem folga ligada`; `salvar grava o vinculo`; `erro de validacao aparece no campo`; `dia compensado
  mostra a folga e nao mostra o bonus`; `espelho mostra a linha de compensado`. Capturas a 360dp com fonte 2.0×.
- [ ] Commit `feat(ausencias): folga que compensa um dia de folga trabalhado`.
- [ ] **Aparelho (com backup):** lançar a folga ligada a um sábado de teste; conferir Home, Histórico, espelho e
  banco; apagar a folga e ver o bônus voltar.
- [ ] **Documentos:** resumo no `docs/PLANEJAMENTO.md`; spec e plano apagados ao concluir.

---

## Autorrevisão

| Seção da spec | Onde está no plano |
| --- | --- |
| Decisões D1 a D14 | D1: 3.1, 3.2, 8.2; D2: 4.1, 4.2; D3: PR 2, 4.1; D4: 2.1, 4.1; D5: 4.1 (`PISO`), 4.2 (F1), 7.2, 7.3; D6: 4.2; D7: 4.1; D8: 4.1, 4.2; D9: 1.1, 4.2; D10: 4.2 (arquivos não tocados); D11: PRs 10 e 11; D12: 4.2, PRs 5 e 6; D13: cabeçalho e mapa dos PRs; D14: PR 1 |
| §3.2 itens a–d | a: PR 1; b: PR 2; c: 7.3 (F4); d: decisão 7 deste plano |
| §4.1 condições e tabela do feriado | 4.1 |
| §4.2 conta | 4.1 (`minutos`), 4.2 |
| §4.3 exemplos 1 a 16 | 4.2 (`BonusNoResumoDoDiaTest`) |
| §4.4 data e prévia | 7.1, 7.2, 7.3, 8.1 |
| §5 modelo de dados | 3.1, 4.2, 8.1 (flag), 10.1 |
| §6.1 cálculo | 1.3, 4.2, 4.3 |
| §6.2 leitores do saldo | 5.1, 5.2, 6.1, 6.2; os demais não mudam |
| §6.3 caminhos da versão | 3.2, 8.3 |
| §6.4 feriados | 2.1, 2.2 |
| §7 exibição e telas | PRs 5, 6, 8 |
| §8 etapa 2 | PRs 10 e 11 |
| §9 casos de borda | 1: 4.1 (`diaSemJornada`); 2, 3: 7.1; 4: 7.3; 5: 4.2; 6, 7: 7.1; 8: 7.3; 9: 4.1; 10: 4.3; 11: 4.2; 12: 4.1; 13: 2.2; 14: 7.2; 15: texto de ajuda (8.1); 16: 3.2; 17: 7.2, 7.3; 18: 7.3 (`toda data continua com versao`); 19: 2.2 |
| §10 testes 1 a 14 | 1: 1.1, 4.2; 2, 3: 4.1, 4.2; 4: 4.2; 5, 6: 4.1; 7: 3.2, 7.3; 8: 4.2; 9: 1.3, 4.3; 10: 2.1, 2.2; 11: 7.2, 7.3; 12: 3.1, 10.1; 13: 10.2; 14: 5.1, 5.2, 8.1 a 8.3, PR 11 |
| §12 critérios de aceite | 1: 4.2; 2: 4.2, 7.3; 3: 4.2; 4: 1.3, 4.3, 2.2; 5: 7.3; 6: 3.2, 7.3; 7: 9.1 |

Nomes conferidos entre tarefas: `CenarioDiaDeFolga`, `semearDiasDeFolga`, `retratoFolga`, `saldoFixoPelaAusencia`,
`doDia`, `temFeriadoOficial`, `FatorBanco`, `RegraBonusBanco`, `comRegra`, `MotivoBonusBanco`, `BonusDoDia`,
`BonusBanco.PISO`, `BonusBanco.minutos`, `BonusBanco.avaliar`, `DiaComBonus`, `bonusTotalMinutos`, `diasComBonus`,
`saldoDiaSemBonusMinutos`, `isTrabalhoComBonus`, `ComandoRegraBonus`, `simularVersoesComRegra`, `divideVersao`,
`DiaAfetadoBonus`, `PreviaRegraBonus`, `aplicarRegraBonus`, `BONUS_BANCO_HABILITADO`, `compensaDiaTrabalhado`,
`folgaCompensatoriaEm`. Da frente da lei: `CenarioJornada`, `MarcoLegal`, `JornadaInformada`, `ID_VERSAO_SIMULADA`,
`PreviaDivergenteException`, `AceitarAdequacaoUseCase`, e do cenário dela `semear(ano, carga, fechamentoNaJanela)`,
`retrato`, `lerOuro`, `obterResumoDia`, `calcularBanco`, `horariosPorVersaoId` (conferidos no plano da lei, tarefas
1.1, 2.1, 6.1, 7.2 e 7.3; nenhum existe na master ainda).

Totais: 11 PRs de código (mais o PR 0 de documentos), 22 tarefas, 3 portões de mockup (5.0, 8.0 e 11.0) e quatro
itens de liberação no PR 9. Os PRs 9 e 11 não têm tarefas numeradas.
