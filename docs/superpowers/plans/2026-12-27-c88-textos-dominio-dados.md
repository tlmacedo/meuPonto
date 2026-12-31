# C-88 — Textos de domínio e dados (plano de implementação)

> **CONCLUÍDO em 2026-12-30 (PRs 0 a 32 e 31b). Pode ser apagado depois da conferência do dono.** Teto final da
> catraca: 1.130. O que ainda vale (frentes seguintes, decisões, desvios e lista dos textos gravados) está em
> `docs/PLANEJAMENTO.md`, seção 0.4. O texto abaixo é o plano original, com os números estimados na época.

**Objetivo:** tirar de `domain/`, `data/`, `worker/`, `receiver/` e `util/` os textos que a pessoa vê, levando-os para
`strings*.xml`, sem mudar um caractere do que aparece hoje em português. Entram também os documentos gerados (PDF do
espelho, CSV, texto de "Compartilhar o dia") e as mensagens enviadas ao relógio.

**Princípio (dono, 2026-12-27):** o idioma escolhido vale para o app inteiro. Só não seguem o idioma: o que a pessoa
digitou (fica como ela escreveu) e logs e mensagens técnicas internas (ficam em português, marcados no código).

**Arquitetura:** o domínio devolve uma chave com argumentos (`TextoDominio`), nunca a frase. A frase é resolvida fora
do domínio por um `ResolvedorTextos`, que usa uma tabela por assunto (chave → `R.string`). Rótulos de enum viram
funções `rotuloRes()` fora do domínio. Quem monta um documento dentro do domínio recebe a porta `Textos`. Texto
técnico é embrulhado em `textoTecnico`, que a catraca ignora.

**Tecnologias:** Kotlin, Hilt (multibinding `@IntoSet`, ainda não usado no projeto), JUnit 4 + Robolectric + MockK +
Truth, Roborazzi, Python (`tools/contar_textos.py`).

**Spec:** `docs/superpowers/specs/2026-12-25-idiomas-c88-design.md` (aprovada em 2026-12-27), entrega 3.

Caminhos de produção são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`; os de teste, a
`app/src/test/java/br/com/tlmacedo/meuponto/`.

---

## 1. Medição

### 1.1 Como foi medido

- **Medido pela catraca** (`tools/check_textos.sh`, master `ed951d02`): 2.400 textos em 262 arquivos; 1.805 fora de
  `presentation/`, em 211 arquivos.
- **Medido à parte:** `domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt` tem 33 textos e hoje é ignorado pela
  catraca (regra de nome `Pdf…UseCase`). Com a decisão de traduzir o PDF, ele entra na conta: **1.838** textos fora
  de `presentation/`; a catraca passa a 2.433 quando a regra de nome sair (PR 29).
- **Estimado:** a divisão por destino. Cada ocorrência foi lida pelo próprio leitor da catraca, com a pilha de
  chamadas e o argumento em que o literal está; 1.283 foram classificadas por regra e 522 por leitura. A fronteira
  entre "erro mostrado" e "técnico" não é léxica: a apresentação mostra `e.message` em 141 pontos de 49 arquivos.
  Cada PR confere a classificação dos seus arquivos antes de mexer (receita, passo 2). No piloto, já conferido linha
  a linha, a estimativa errou 2 em 29.
- Os 595 textos restantes de `presentation/` (onboarding e sobras) não são deste plano.

### 1.2 Destinos

| Destino | O que é | O que este plano faz |
| --- | --- | --- |
| **R** recurso | Erro, validação ou aviso mostrado; rótulo e descrição de enum ou modelo; texto de tela calculado no domínio; notificação (canais, títulos, motivos de lembrete); documento gerado (PDF, CSV, compartilhamento); mensagem enviada ao relógio; sugestões de justificativa | vai para `strings*.xml`, por chave |
| **T** técnico | `require`/`check`, exceção interna, diagnóstico, consulta, nome próprio, nome de pasta na nuvem, identificador em EXIF | fica em português, marcado com `textoTecnico` |
| **V** gravado pelo app | Motivo de auditoria, histórico do chamado, observação e justificativa automáticas, pacote do chamado, rótulo salvo em preferências | **não é tocado**; fica contado na catraca até o plano dos gravados (seção 9.1) |
| **N** catálogo | Cópia embutida das mensagens de notificação (288, um arquivo) | não é tocado; plano das notificações (seção 9.2) |
| **H** formato | Duração, moeda e plural montados à mão | não é tocado; entrega 4 da spec |
| sem uso | Código que ninguém chama | apagado no PR 0 |

### 1.3 Contagem por destino (totais medidos; divisão estimada)

| Destino | Textos | Dos quais em arquivos sem uso (PR 0) | Sobra para os PRs 1 a 30 |
| --- | ---: | ---: | ---: |
| R recurso | 1.165 | 79 | 1.086 |
| T técnico | 137 | 1 | 136 |
| V gravado pelo app | 212 | 9 | 203 |
| N catálogo embutido | 288 | 0 | 288 |
| H formato | 36 | 0 | 36 |
| **Total** | **1.838** | **89** | **1.749** |

De onde vem o R: 434 erros e avisos, 567 rótulos e textos de tela, 95 de notificação fora do catálogo, 31 de
relatório, CSV e compartilhamento, 32 do PDF e 6 de relógio (a sétima frase do relógio já estava entre os erros).

**Redução esperada na catraca:** 89 (PR 0) + 1.086 (recurso) + 136 (marcação) = **1.311**. Teto ao fim desta série:
2.433 − 1.311 = **1.122** (595 de `presentation/`, 203 gravados, 288 do catálogo, 36 de formato).

### 1.4 Exemplos reais

- R, erro: `domain/usecase/ajuste/RegistrarAjusteSaldoUseCase.kt:99` ("O ajuste não pode ser zero");
  `data/repository/DropboxBackupRepositoryImpl.kt:437` (`Result.failure(Exception("Não autenticado"))`).
- R, rótulo: `domain/model/TipoAjusteSaldo.kt:33`; `domain/model/ausencia/TipoAusencia.kt:143` (`explicacaoImpacto`).
- R, documento: `domain/usecase/relatorio/ExportarRelatorioCsvUseCase.kt:131` (cabeçalho do CSV, um literal só);
  `domain/usecase/ponto/GerarTextoCompartilhamentoDiaUseCase.kt:53` ("Ponto de $data ($diaSemana)");
  `domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt:170` ("Horas para o período").
- R, relógio: `data/service/wear/WearSyncListenerService.kt:88` ("Nenhum emprego ativo selecionado no celular").
- R, notificação: `domain/service/LembreteNotificacaoService.kt:75` ("Hora de começar").
- T: `domain/model/HorarioPadrao.kt:95` (`require`); `data/notificacao/CatalogoMensagensParser.kt:133` (motivo de
  descarte); `data/repository/GoogleDriveBackupRepositoryImpl.kt:53` (pasta "Meu Ponto": mudar o nome perde os
  backups antigos); `util/foto/ExifDataWriter.kt:17`.
- V: `data/repository/PontoRepositoryImpl.kt:61` (motivo de auditoria);
  `data/repository/ChamadoRepositoryImpl.kt:536` (histórico do chamado, com prefixo `PACOTE_EQUIPE_IMPORTADO:`);
  `domain/usecase/banco/FecharCicloUseCase.kt:106` (observação automática);
  `domain/usecase/ajuste/DefinirSaldoInicialUseCase.kt:93` (justificativa automática).
- H: `util/helper/MinutosExtensions.kt:42` (`"%02dh %02dmin"`).

### 1.5 Outros números que moldam o plano

- **Sem uso:** 20 arquivos (89 textos) sem nenhuma declaração de topo citada em outro arquivo de `main/java`, no
  manifesto, em `res/`, em `androidTest`, em `:uitests` ou em `:wear`. Sete só são citados pelo próprio teste. Lista
  na seção 8, PR 0.
- **Comparação por texto em testes (piso):** 156 literais de produção com trecho fixo de 12 caracteres ou mais
  aparecem em `app/src/test`. Não pega comparação por constante (ex.: `ExcluirAjusteUseCase.MENSAGEM_FALHA`).
- **Comparação por texto na lógica:** `ImportacaoAssistidaPontoFacilUseCases.kt:718` procura "Ponto Fácil" numa
  observação gravada (V: não tocar).
- **Rótulo de enum lido fora da tela:** PDF (`GerarEspelhoPontoPdfUseCase.kt:266`), JSON de auditoria
  (`data/repository/AjusteSaldoRepositoryImpl.kt:54`), motivos de auditoria
  (`data/repository/AusenciaRepositoryImpl.kt:62`, `HorarioDiaSemanaRepositoryImpl.kt:69`, `PontoRepositoryImpl.kt:182`),
  pacote do chamado (`data/service/chamado/ChamadoPackageService.kt:186`).
- **CSV:** nada no app lê o CSV de volta; só `ExportarRelatorioCsvUseCaseTest.kt:62` compara o cabeçalho.
- **Relógio:** além das sete frases de `WearSyncListenerService.kt` (linhas 76 a 103), o celular envia `ultimoTipo`
  (`domain/usecase/wear/SyncPontoStatusWithWearUseCase.kt:82`, rótulo de `proximoPontoDescricao`). O módulo `:wear`
  só tem `values/` em português.
- **`.message` de exceção fora da apresentação (teto, por busca):** `domain/` 47, `data/` 61, `worker/` 34,
  `util/` 14. Parte só vai para log; parte vira frase, vai para notificação, para a tela por `WorkData` ou é gravada
  (`data/repository/ChamadoSyncRepositoryImpl.kt:569`, `data/service/chamado/ChamadoPackageService.kt:342`).
- **`Locale` fixo nos documentos:** `GerarEspelhoPontoPdfUseCase.kt:44`, `ExportarRelatorioCsvUseCase.kt:33`,
  `GerarTextoCompartilhamentoDiaUseCase.kt:74`. São da entrega 4 (formatos), não deste plano.

---

## 2. O que o projeto já tem

- **Não existe** `UiText`, `TextoUi` nem wrapper de texto. Existe `presentation/util/Plurais.kt` (`formaPlural`).
- **ViewModel com contexto é o padrão:** 50 de 58 ViewModels recebem `@ApplicationContext` e 48 já usam `R.string`.
  Erro do domínio chega como `e.message ?: context.getString(...)`.
- **Rótulo de enum nos PRs anteriores do C-88:** enum da apresentação com `@StringRes`
  (`presentation/screen/lixeira/LixeiraUiState.kt:102`) e função de extensão para enum do domínio
  (`presentation/screen/ferias/hub/FeriasHubScreen.kt:270`).
- **Resultados selados com texto:** cerca de 50 `sealed class Resultado…` no domínio, quase todos com
  `Erro(val mensagem: String)`. Três validadores já carregam código ao lado da mensagem
  (`domain/usecase/validacao/ValidarVersaoJornadaUseCase.kt:27`).
- **O domínio não é todo puro hoje:** 24 arquivos de `domain/` importam Android (o gerador do PDF é um deles) e 3
  importam `R`. Este plano não aumenta essa lista.
- **A catraca ignora** geradores de PDF (por nome), `data/local/database/` e `OcrService.kt`, além de log, anotação,
  SQL e as chamadas de `CHAMADAS_FORA`. Não existe `core/texto/` nem módulo Hilt com `@IntoSet`.

---

## 3. Abordagem

Escolhida: **chave com argumentos no domínio; tabela por assunto fora dele.** As outras duas foram descartadas:
`@StringRes Int` no domínio obriga mais de 150 arquivos de `domain/` a importar `R`; provedor de textos injetado em
todo caso de uso não resolve enum e modelo (567 textos) e fixa a frase na hora em que ela é criada.

A porta injetada (`Textos`) fica só onde o domínio precisa da frase pronta: quem monta um documento (PDF, CSV,
compartilhamento).

### 3.1 Tipos novos (assinaturas exatas)

`domain/texto/ChaveTexto.kt` (puro):

```kotlin
/** Identifica um texto mostrado à pessoa. Cada assunto declara o seu `enum class … : ChaveTexto`. */
interface ChaveTexto { val name: String }
```

`domain/texto/TextoDominio.kt` (puro):

```kotlin
/** [args]: String, Int, Long ou outro TextoDominio. [quantidade] preenchida pede plural. */
data class TextoDominio(val chave: ChaveTexto, val args: List<Any> = emptyList(), val quantidade: Int? = null)

fun ChaveTexto.texto(vararg args: Any): TextoDominio
fun ChaveTexto.plural(quantidade: Int, vararg args: Any): TextoDominio
/** Para log: "TextoAjuste.EXCLUSAO_FALHOU[5]". Nunca vai para a tela. */
fun TextoDominio.paraLog(): String
```

`domain/texto/FalhaDominio.kt` (puro):

```kotlin
class FalhaDominio(val texto: TextoDominio, cause: Throwable? = null) : Exception(texto.paraLog(), cause)

fun <T> TextoDominio.comoFalha(causa: Throwable? = null): Result<T>
/** Argumento para "Não foi possível X: <causa>": o TextoDominio da falha, ou `message.toString()` (como hoje). */
fun Throwable.comoArgumento(): Any
```

`domain/texto/Textos.kt` (puro; `javax.inject` já é usado no domínio):

```kotlin
/** Resolve a frase de uma chave. Sem qualificador: no idioma do app. Para quem monta documento no domínio. */
interface Textos {
    fun de(texto: TextoDominio): String
    /** FalhaDominio: a frase dela. Outra exceção: a mensagem crua, ou nulo. */
    fun deFalha(erro: Throwable): String?
}

/** Ponte temporária: `Textos` em pt-BR fixo, só para compor registro gravado. Sai no plano dos gravados. */
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class PtBrFixo
```

`domain/texto/TextoTecnico.kt` (puro; a catraca ignora o literal dentro desta chamada):

```kotlin
/** require/check, exceção interna, diagnóstico, consulta, nome próprio, nome de pasta. Não é frase para a pessoa. */
fun textoTecnico(texto: String): String = texto
```

`core/texto/TabelaTextos.kt` (Android):

```kotlin
abstract class TabelaTextos<C : ChaveTexto>(val tipo: KClass<C>) {
    /** `@StringRes` ou `@PluralsRes`. `when` exaustivo, sem `else`. */
    abstract fun recurso(chave: C): Int
}
```

`core/texto/ResolvedorTextos.kt` (Android):

```kotlin
class ResolvedorTextos(private val context: Context, tabelas: Set<TabelaTextos<*>>) : Textos {
    override fun de(texto: TextoDominio): String
    override fun deFalha(erro: Throwable): String?
    /** FalhaDominio: frase da chave. Outra exceção: `erro.message ?: getString(reserva)`, igual a hoje. */
    fun mensagem(erro: Throwable, @StringRes reserva: Int): String
}
```

`di/TextosModule.kt`:

```kotlin
@Module @InstallIn(SingletonComponent::class)
abstract class TextosModule {
    @Multibinds abstract fun tabelas(): Set<TabelaTextos<*>>
    @Binds abstract fun textos(resolvedor: ResolvedorTextos): Textos
    companion object {
        @Provides @Singleton
        fun resolvedor(@ApplicationContext c: Context, t: Set<@JvmSuppressWildcards TabelaTextos<*>>): ResolvedorTextos
        /** Mesmo resolvedor sobre `c.createConfigurationContext(…)` com `Locale("pt", "BR")`. */
        @Provides @Singleton @PtBrFixo
        fun ptBrFixo(@ApplicationContext c: Context, t: Set<@JvmSuppressWildcards TabelaTextos<*>>): Textos
    }
}
```

Regras do resolvedor: a tabela é achada por `tipo.isInstance(chave)`; argumento `TextoDominio` é resolvido antes de
entrar no formato; `quantidade` usa `getQuantityString(recurso, formaPlural(quantidade), …)`; chave sem tabela
registra `Timber.e` com `texto.paraLog()` e devolve a frase genérica `R.string.texto_dominio_sem_tabela` (não derruba o
app nem mostra a chave na tela; ajuste da revisão adversária do Codex; o teste da Tarefa 1.4 impede que aconteça).
ViewModel, worker e receiver injetam `ResolvedorTextos`; o domínio injeta `Textos`.

Por assunto (um arquivo de cada, nenhum compartilhado):

- `domain/usecase/<assunto>/Texto<Assunto>.kt`: `enum class Texto<Assunto> : ChaveTexto { … }`.
- `core/texto/rotulos/Rotulos<Assunto>.kt`: `@StringRes fun <Enum>.rotuloRes(): Int` (e `explicacaoRes()` etc.).
- `core/texto/tabelas/TabelaTextos<Assunto>.kt`: `object TabelaTextos<Assunto> : TabelaTextos<Texto<Assunto>>(…)` e,
  no mesmo arquivo, o módulo Hilt `@Provides @IntoSet fun tabela(): TabelaTextos<*>`.
- `res/values/strings_dom_<assunto>.xml`, ids com prefixo `dom_<assunto>_`.

**Rótulo que sai da tela.** Enum cujo rótulo só a tela lê ganha só `rotuloRes()`. Enum cujo rótulo entra em frase,
em documento gerado ou em registro gravado passa a implementar `ChaveTexto` (a própria constante é a chave), com uma
segunda tabela no arquivo do assunto que delega para `rotuloRes()`. Assim `tipo.texto()` serve de argumento de outra
frase e é resolvido por `Textos`.

### 3.2 Marcadores: o que fica e por quê

- **`textoTecnico` fica.** É a única marca pedida pelo dono: log e mensagem técnica interna em português.
- **`textoRelatorio` não é criado.** Relatório, CSV e compartilhamento agora seguem o idioma: vão para recurso.
- **`textoGravado` não é criado.** Marcar os 203 gravados agora e desmarcar no plano seguinte é trabalho dobrado. Eles
  ficam como estão e continuam contados na catraca; o teto mostra a dívida real até o plano dos gravados.
- **Não há propriedade `…PtBr` duplicada.** Quando um registro gravado lê um rótulo ou uma exceção que este plano
  migrou, o ponto usa `@PtBrFixo Textos` (uma linha) e o resto da frase gravada não muda. Em português o resultado é
  idêntico ao de hoje; em inglês, o registro continua inteiro em português até o plano dos gravados trocar a frase
  por código.

### 3.3 Antes × depois (assunto piloto: ajuste de saldo)

Caso de uso, hoje (`domain/usecase/ajuste/ExcluirAjusteUseCase.kt`):

```kotlin
companion object { const val MENSAGEM_FALHA = "Não foi possível excluir o ajuste. Tente novamente." }
sealed class Resultado {
    object Sucesso : Resultado()
    data class Erro(val mensagem: String) : Resultado()
    data class NaoEncontrado(val ajusteId: Long) : Resultado()
}
// …
Resultado.Erro(MENSAGEM_FALHA)
```

Depois:

```kotlin
// domain/usecase/ajuste/TextoAjuste.kt
enum class TextoAjuste : ChaveTexto {
    EXCLUSAO_FALHOU, VERIFICACAO_INDISPONIVEL, BLOQUEADO_POR_CONCILIACAO,
    VALOR_ZERO, JUSTIFICATIVA_OBRIGATORIA, JUSTIFICATIVA_CURTA, JUSTIFICATIVA_LONGA, DATA_FUTURA, VALOR_ACIMA_DO_LIMITE,
    EMPREGO_INVALIDO, SALDO_INICIAL_FALHOU,
}

// ExcluirAjusteUseCase.kt
data class Erro(val texto: TextoDominio) : Resultado()
// …
Resultado.Erro(TextoAjuste.EXCLUSAO_FALHOU.texto())
```

ViewModel, hoje (`presentation/screen/settings/empregos/ajustes/AjusteSaldoEmpregoViewModel.kt:195`):
`MostrarMensagem(resultado.mensagem)`. Depois (o construtor ganha `private val textos: ResolvedorTextos`; evento e
estado continuam `String`): `MostrarMensagem(textos.de(resultado.texto))`.

Rótulo, hoje: `enum class TipoAjusteSaldo(val descricao: String, val emoji: String)`. Depois:
`enum class TipoAjusteSaldo(val emoji: String) : ChaveTexto`; a tela usa `stringResource(it.rotuloRes())`; o PDF usa
`textos.de(evento.tipo.texto())`; o JSON de auditoria usa `textosPtBr.de(tipo.texto())`.

Teste, hoje: `assertTrue(r.mensagem.contains("Reverta a conciliação"))`. Depois:
`assertEquals(TextoAjuste.BLOQUEADO_POR_CONCILIACAO, r.texto.chave)`. A frase passa a ser conferida no teste de
fidelidade (receita, passo 6).

---

## 4. Casos difíceis

1. **Mensagem comparada por texto em teste.** O teste passa a comparar a chave (e os argumentos). A frase em
   português é conferida uma vez, no teste de fidelidade do assunto. Constante pública de mensagem some.
2. **Texto comparado pela lógica.** Texto que alguma lógica compara é V ou T, nunca recurso. Exceção a resolver:
   `SugerirJustificativaUseCase.SUGESTAO_OUTRO` ("Outro motivo") vira chave; nada fora do caso de uso e do teste
   dele compara essa frase.
3. **Texto gravado pelo app (V).** Não tocar: nem marcar, nem mover, nem reescrever, nem tirar acento. Vale para
   motivo de auditoria, histórico do chamado (com prefixo de protocolo), observação e justificativa automáticas,
   pacote do chamado, EXIF de descrição e rótulo salvo no DataStore de atualização. O literal fica na allowlist.
4. **Rótulo ou exceção lidos por um registro gravado.** O rótulo vira chave (3.1) e o ponto gravado resolve com
   `@PtBrFixo Textos`. **É a única edição permitida numa linha V:** troca-se só a expressão dentro de `${…}`
   (`${domain.tipo.descricao}` vira `${textosPtBr.de(domain.tipo.texto())}`); o texto fixo do literal não muda.
   Acontece em `AusenciaRepositoryImpl.kt:62–90` (PR 15), `PontoRepositoryImpl.kt:182` e
   `AusenciaRepositoryImpl.kt:283` (PR 23), `HorarioDiaSemanaRepositoryImpl.kt:69–75` (PR 24),
   `ChamadoPackageService.kt:186–187` (PR 6) e `AjusteSaldoRepositoryImpl.kt:54` (PR 1). Cada um desses PRs traz um
   teste que compara a frase gravada inteira, em pt-BR, com a de antes.
5. **Worker, receiver e notificação (sem tela).** Recebem `ResolvedorTextos` por Hilt (os workers já são
   `@HiltWorker`). É o único ponto a embrulhar quando o idioma for trocável (entrega 5 da spec). Nome de canal é
   recriado com o texto novo no mesmo lugar em que o canal é criado hoje.
6. **Documento gerado.** PDF, CSV e compartilhamento recebem `Textos` no construtor e resolvem cada linha na hora de
   gerar. O cabeçalho do CSV (um literal com todas as colunas) vira um recurso só, com os `;` dentro. Valores de
   enum escritos pelo nome (`Tipo;${tipoRelatorio.name}`) não mudam. Formato de data, número e duração continua o de
   hoje (entrega 4). O que a pessoa digitou (justificativa, nome do emprego, nome do feriado) sai como está.
7. **Enum persistido pelo nome.** Nenhuma constante de enum é renomeada; só a propriedade de texto muda. Nome de
   `ChaveTexto` nunca é gravado nem enviado.
8. **Frase concatenada.** Vira um recurso só, com `%1$s`/`%1$d`. Pedaço condicional
   (`domain/repository/ConciliacaoRepository.kt:22`, "exige"/"não admite") vira duas chaves. Frase montada com verbo
   (`mensagemDeFalha("registrar as férias", e)` em `domain/usecase/ferias/ResolverCicloAtual.kt:33`) vira uma chave
   por ação, com a causa como argumento (`e.comoArgumento()`).
9. **Plural.** `pluralizar(n, "ciclo retroativo", "ciclos retroativos")` vira `<plurals>` e `chave.plural(n)`; itens
   `one` e `other`. "s" opcional montado à mão é H.
10. **Erro que atravessa camadas.** `Result.failure(Exception("…"))` em `data/` vira `chave.texto().comoFalha()`; o
    enum de chaves fica em `domain/`. Mensagem que carrega código HTTP leva o código como argumento.
11. **Exceção que vira texto (regra de fronteira).** Depois que um caso de uso passa a lançar `FalhaDominio`, um
    `e.message` esquecido mostraria `TextoAjuste.X[…]`. A `FalhaDominio` é resolvida no primeiro ponto em que vira
    `String`:
    - tela, notificação e `WorkData`: `textos.mensagem(e, reserva)`;
    - outra frase do domínio ("Erro ao excluir ponto: …"): `e.comoArgumento()` como argumento da chave;
    - documento gerado: `textos.deFalha(e)`;
    - registro gravado ou enviado: `textosPtBr.deFalha(e)` (`@PtBrFixo`);
    - log (`Timber`): `e` ou `e.message`, como hoje.

    Erro inesperado sem frase própria continua mostrando o texto cru da exceção (decisão do dono; muda na frente de
    erros com código). O PR 2 leva para essa regra todos os pontos de `presentation/` (141) e de `worker/` (34). Os
    de `domain/`, `data/` e `util/` são tratados pelo PR dono do arquivo.
12. **`const val` com texto técnico.** Função não cabe em `const`: vira `val`. Onde `const` é obrigatório (argumento
    de anotação), o literal fica e o arquivo segue na allowlist, anotado no PR 31.
13. **Sugestão escolhida pela pessoa.** As 50 sugestões de Pendências são mostradas no idioma do app; a escolhida é
    resolvida para `String` no toque e gravada como texto, igual a uma justificativa digitada. Nenhum código é gravado.
14. **Literal sem letra.** A catraca conta `"ℹ️"` (`domain/model/TipoAjusteSaldo.kt:48`). Emoji não é texto: fica
    na allowlist e o PR 31 ensina o contador a ignorá-lo.

---

## 5. Restrições globais

- **O texto mostrado em português não muda nem um caractere** (pontuação, maiúsculas, espaços, emoji, quebra de
  linha), inclusive em PDF, CSV, compartilhamento e relógio. Erro de digitação ou frase ruim que aparecer vai para
  `docs/superpowers/plans/plano-correcoes.md`, não para o PR.
- Nenhuma regra de cálculo, migração de banco, formato de backup ou contrato com o backend muda. Versão do banco
  continua 80. Nada que é gravado hoje muda de conteúdo.
- **Nenhum PR muda o texto fixo de um literal V nem o catálogo embutido.** Única edição permitida numa linha V: a
  expressão interpolada que lê um rótulo ou exceção migrados (seção 4, item 4).
- `domain/` não ganha import de Android nem de `R`.
- Nenhuma constante de enum é renomeada, removida ou reordenada.
- Um PR por assunto. Arquivos novos de um assunto têm o nome do assunto; nenhum PR acrescenta linha em arquivo novo
  de outro PR. Arquivo comum permitido: `tools/textos_allowlist.txt` (e `tools/tamanho_allowlist.txt`).
- Ids de recurso: `dom_<assunto>_<descricao_curta>`, em `res/values/strings_dom_<assunto>.xml`.
- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`. Um Gradle por worktree,
  com `--no-build-cache`; no máximo dois agentes rodando a suíte ao mesmo tempo.
- Suíte completa antes de cada PR: `./gradlew :app:testDebugUnitTest`, 0 falhas (`ValidarIntegridadeDiaUseCaseTest`
  falha perto da meia-noite; C-89 é intermitente: repetir o teste sozinho).
- Catracas em todo PR: `tools/check_textos.sh`, `tools/check_tokens.sh`, `tools/check_tamanho_arquivos.sh`,
  `tools/check_icones.sh`.
- Revisão pelo Codex (`/codex:review`); adversária onde a tabela da seção 7 marca. Com o Codex no limite, Sonnet.
- Conversa, KDoc e comentários em português do Brasil.

**Foco de revisão (todo PR da série):**

1. Fidelidade: cada frase resolvida é igual, caractere a caractere, à de antes.
2. Classificação: nada que chega à tela foi marcado como `textoTecnico`; nada gravado ou comparado foi para recurso;
   nenhum literal V teve o texto fixo alterado; onde a expressão interpolada mudou, há teste da frase inteira.
3. Consumidores: todo uso do campo antigo foi trocado, inclusive fora do diff (`@StringRes Int` passado a template
   compila e mostra um número; já aconteceu no #259).
4. Argumentos: ordem e tipo batem com `%1$s`/`%2$d`; plural com `one` e `other`.
5. Pureza: nenhum import novo de Android em `domain/`.
6. Escopo: nenhuma mudança de comportamento, cálculo ou gravação.

---

## 6. Receita por tarefa (vale para os PRs 3 a 30)

O implementador é um subagente Sonnet, num worktree próprio (`.claude/worktrees/c88-dom-<assunto>`, branch
`refactor/c88-dom-<assunto>`), com `app/google-services.json`, `secrets.properties` e `local.properties` copiados do
repositório principal.

1. **Antes.** Rodar `./gradlew :app:verifyRoborazziDebug --no-build-cache` na base e guardar a lista de capturas
   que já diferem (há capturas que dependem da data); elas não contam contra o PR. Para cada arquivo do PR:
   `tools/check_textos.sh --listar <arquivo> > /tmp/c88-<assunto>/antes-<nome>.txt`. Guardar `git rev-parse HEAD`.
2. **Classificar** cada linha da listagem em R, T, V ou H. Para decidir entre R e T, seguir o texto até quem o
   consome: se algum caminho o mostra (snackbar, diálogo, campo de erro, notificação, documento, relógio), é R. Na
   dúvida, é R. Se o texto vai para uma coluna do banco, para o DataStore, para o pacote do chamado ou para o
   backend, é V: sai da lista de trabalho.
3. **Conferir os consumidores** antes de editar: `grep -rn "<Tipo>\|<propriedade>" app/src`. Se aparecer arquivo
   que pertence a outro PR aberto (`gh pr list` e `gh pr diff <n> --name-only`), parar e relatar.
4. **Migrar** o assunto inteiro:
   - R: criar `Texto<Assunto>`, `TabelaTextos<Assunto>`, `Rotulos<Assunto>` (se houver rótulo) e
     `strings_dom_<assunto>.xml`; trocar o literal pela chave; trocar `mensagem: String` por `texto: TextoDominio`;
     nos consumidores, `textos.de(…)` ou `stringResource(x.rotuloRes())`.
   - T: embrulhar o literal em `textoTecnico`, sem mudar o texto.
   - V e H: não tocar.
   - `.message` e `exceptionOrNull()` nos arquivos do PR (`grep -n "\.message\b\|exceptionOrNull" <arquivos>`):
     cada ponto segue a regra de fronteira (seção 4, item 11). O relatório lista os pontos e o destino de cada um.
   - Rótulo ou exceção lidos por um ponto V: `@PtBrFixo Textos` nesse ponto (seção 4, item 4).
5. **Cuidados do XML:** espaço no começo ou no fim exige aspas (`"\u0020- Copiada da v%1$d"` ou o valor entre
   aspas duplas); apóstrofo vira `\'`; `%` literal em texto com argumento vira `%%`; `\n` continua `\n`; `@` ou `?`
   no começo levam `\`; `&` e `<` viram entidade. Argumentos sempre posicionais.
6. **Teste de fidelidade** (`core/texto/tabelas/Textos<Assunto>FidelidadeTest.kt`, Robolectric,
   `@Config(qualifiers = "pt-rBR")`): uma linha por texto migrado, com o literal copiado da listagem do passo 1 e
   argumentos de exemplo: `assertEquals("<literal antigo já interpolado>", textos.de(<chave>.texto(<args>)))`.
   Para rótulo: `assertEquals("<literal antigo>", context.getString(X.rotuloRes()))`, para todas as constantes. O
   número de linhas do teste é igual ao número de textos R do passo 2.
7. **Testes existentes:** trocar comparação de frase por comparação de chave e argumentos. Teste de documento
   (CSV, compartilhamento, PDF) passa a usar o `ResolvedorTextos` real em Robolectric e continua comparando a saída
   inteira em português. Não apagar teste.
8. **Verificar:**
   ```bash
   ./gradlew :app:compileDebugKotlin --no-build-cache
   ./gradlew :app:testDebugUnitTest --no-build-cache --tests "*.<assunto>.*" --tests "*Textos<Assunto>FidelidadeTest"
   ./gradlew :app:testDebugUnitTest --no-build-cache          # suíte inteira, na vez do agente
   ./gradlew :app:verifyRoborazziDebug --no-build-cache       # nenhuma diferença além das que a base já tinha
   ./gradlew :app:lintDebug --no-build-cache                  # sem UnusedResources/StringFormat novos
   tools/check_textos.sh --gerar && git diff tools/textos_allowlist.txt   # só linhas que desceram ou sumiram (PR 29: entra a do PDF)
   tools/check_textos.sh && tools/check_tokens.sh && tools/check_tamanho_arquivos.sh && tools/check_icones.sh
   ```
9. **Provar que o texto não mudou:** (i) teste de fidelidade verde; (ii) `verifyRoborazziDebug` sem diferença;
   (iii) para cada arquivo, `tools/check_textos.sh --listar` de depois só contém linhas V e H da listagem de antes,
   idênticas salvo a expressão interpolada trocada pela ponte, e essas têm teste da frase gravada inteira; (iv) a conta fecha: textos de antes = recursos criados + marcados técnicos + V intocados + H.
   O relatório do agente traz essa conta por arquivo.
10. **PR:** `refactor(idiomas): textos de <assunto> saem do domínio (C-88)`. Corpo: contagem antes e depois, conta
    do passo 9, lista dos V deixados para o plano dos gravados, apontamentos descartados da revisão com o motivo.
    Mesclar um PR por vez; no seguinte, `git merge master`, `tools/check_textos.sh --gerar` de novo e conferir que o
    teto só desceu.
11. **Aparelho:** um teste por onda (backup antes, `adb install -r`, abrir as telas dos assuntos da onda e provocar
    um erro de cada, restaurar e conferir os hashes). PR marcado "Aparelho" na seção 7 tem conferência própria do
    dono. Pendência registrada com data não segura o PR.

---

## 7. Série de PRs

São **34 PRs** (0 a 32, mais o 31b). "Recurso", "Técnico" e "Não tocar" são estimativas da seção 1, já sem os arquivos do PR 0.
"Redução" é a queda esperada em `tools/textos_allowlist.txt` (recurso + técnico).

| PR | Assunto | Onda | Recurso | Técnico | Não tocar (V) | Redução | Revisão adversária | Aparelho (dono confere) |
| ---: | --- | --- | ---: | ---: | ---: | ---: | --- | --- |
| 0 | Apagar código sem uso (20 arquivos) | base | — | — | — | até 89 | não | não |
| 1 | Infraestrutura + piloto "ajuste de saldo" | base | 24 | 0 | 3 | 24 | sim (componente compartilhado, várias telas) | PDF: bloco de eventos de saldo |
| 2 | Funil de erro: apresentação (141 pontos) e workers (34) | base | 0 | 0 | 0 | 0 | sim (várias telas) | não |
| 3 | Jornada e versões | fim da fila | 45 | 0 | 0 | 45 | sim (cálculo) | não |
| 4 | Conciliação | 1 | 39 | 6 | 2 | 45 | sim (cálculo) | não |
| 5 | Backup local | 3 | 44 | 2 | 0 | 46 | sim (backup) | não |
| 6 | Chamado (domínio) | 3 | 52 | 0 | 9 | 52 | não | não |
| 7 | Banco de horas | 1 | 33 | 0 | 13 | 33 | sim (banco, cálculo) | não |
| 8 | Importação Ponto Fácil | 2 | 33 | 12 | 13 | 45 | sim (grava no banco) | não |
| 9 | Férias | 1 | 33 | 0 | 0 | 33 | não | não |
| 10 | Nuvem (três repositórios) | 4 | 73 | 11 | 0 | 84 | sim (backup) | não |
| 11 | Login, OAuth e fila da nuvem | 1 | 11 | 14 | 0 | 25 | sim (backup) | não |
| 12 | Chamado (dados): erros de tela e técnicos | 1 | 30 | 12 | 64 | 42 | sim (protocolo e integridade) | não |
| 13 | Auditoria: rótulos e erros | 2 | 8 | 11 | 85 | 19 | sim (banco) | não |
| 14 | Técnicos diversos | 2 | 9 | 49 | 11 | 58 | não | não |
| 15 | Ausência (rótulos) | fila | 87 | 1 | 0 | 88 | sim (várias telas) | não |
| 16 | Ausência (casos de uso) | fila, depois do 15 | 16 | 0 | 0 | 16 | não | não |
| 17 | Ponto (casos de uso) | fila | 39 | 5 | 3 | 44 | sim (várias telas) | não |
| 18 | Ponto (rótulos) | 4 | 27 | 0 | 0 | 27 | sim (várias telas) | relógio: rótulo do último ponto |
| 19 | Validação de ponto | 5 | 54 | 0 | 0 | 54 | sim (várias telas) | não |
| 20 | Pendências (inclui as 50 sugestões) | 3 | 58 | 0 | 0 | 58 | não | não |
| 21 | Situação do dia | 1 | 56 | 0 | 0 | 56 | sim (várias telas) | não |
| 22 | Emprego, cargo e feriado | fila | 27 | 0 | 1 | 27 | sim (várias telas) | não |
| 23 | Fotos e comprovantes | fila | 19 | 0 | 0 | 19 | não | não |
| 24 | Semana, horários e preferências | fila | 64 | 5 | 0 | 69 | sim (várias telas) | não |
| 25 | Assinatura | 1 | 26 | 0 | 0 | 26 | sim (cobrança) | não |
| 26 | Notificações (serviços e canais) | 2 | 50 | 0 | 0 | 50 | não | sim: lembrete e nomes dos canais |
| 27 | Notificações (orquestração) | 3 | 57 | 0 | 0 | 57 | não | sim: lembretes do dia |
| 28 | Relatórios: CSV, compartilhamento, títulos e erros | 2 | 31 | 8 | 0 | 39 | sim (documento que sai do app) | sim: CSV aberto na planilha e "Compartilhar o dia" |
| 29 | PDF do espelho | 1 | 32 | 0 | 0 | 32 (entram 33) | sim (documento que sai do app) | sim: PDF comparado com um de antes |
| 30 | Relógio (mensagens enviadas) | 1 | 7 | 0 | 0 | 7 | não | sim: relógio |
| 31 | Sobras achadas pelos PRs anteriores | fim | — | — | — | — | conforme o conteúdo | conforme o conteúdo |
| 31b | Sobras que o PR 31 deixou (descrição do dia, relógio, travas de gravados) | fim | 1 (relógio) | 0 | — | 8 | sim (documento que sai do app) | relógio: aviso de completar o registro |
| 32 | Fechamento: catraca, documentos | fim | 0 | 0 | 0 | 0 | não | não |

Soma dos PRs 1 a 30: 1.084 para recurso, 136 marcados, **1.220 de redução**; 204 textos V ficam nos mesmos arquivos,
intocados. A estimativa geral (seção 1.3) dá 1.222 e 203: a diferença é o piloto, já conferido.

### 7.1 Arquivos e particularidades de cada PR

Cada PR também cria os arquivos do seu assunto (3.1) e mexe nos consumidores que o compilador apontar.

- **PR 0, PR 1.** Detalhados na seção 8.
- **PR 2.** `presentation/` e `worker/{GoogleDrive,Dropbox,OneDrive,Local}BackupWorker.kt`,
  `worker/{OAuthTokenExchange,CloudSyncQueue,ChamadoSync}Worker.kt` (só os pontos de `.message`). Cada
  `x.message ?: context.getString(R.string.y)` vira `textos.mensagem(x, R.string.y)`; cada
  `getString(R.string.z, e.message)` vira `getString(R.string.z, textos.deFalha(e))`. Não entram:
  `presentation/components/ads/*` e `presentation/screen/home/HomeSaldoBancoHoras.kt:34–42` (comparação de
  cancelamento). Novo teste de fonte `MensagemCruaTest`: nenhum `.message` de exceção fora de `Timber` em
  `presentation/` e `worker/`, salvo uma lista fixa. Nenhum texto muda: sem `FalhaDominio`, o resultado é o de hoje.
- **PR 3.** `domain/usecase/versaojornada/*`, `domain/usecase/validacao/ValidarVersaoJornadaUseCase.kt`,
  `domain/usecase/jornada/*`, `domain/usecase/configuracao/*`,
  `domain/model/{VersaoJornada,TipoJornadaDia,ToleranciasDia,LimitesSimulacao}.kt`. `VersaoJornadaException` vira
  `FalhaDominio`; `ErroValidacao(mensagem, codigo)` perde `mensagem` e `codigo` passa a ser a chave. **Fim da fila:**
  o plano da lei da jornada (`docs/superpowers/plans/2026-12-27-adequacao-lei-jornada.md`) mexe nesses arquivos
  primeiro; o que ele criar de texto novo já nasce com chave se o PR 1 estiver mesclado.
- **PR 4.** `domain/usecase/conciliacao/*`,
  `domain/model/{ConciliacaoMovimento,ChaveConciliacao,MovimentoConciliacaoDesconhecidoException}.kt`,
  `domain/repository/ConciliacaoRepository.kt`. Os `require` de `ConciliarExcedenteUseCase.kt:34–37` e de
  `SimularPagamentoHorasExtrasUseCase.kt:43–45` têm frase de usuário: conferir se chegam à tela. **Não tocar:**
  justificativas gravadas em `ConciliarExcedenteUseCase.kt:237` e `ReverterConciliacaoUseCase.kt:68`.
- **PR 5.** `domain/usecase/backup/*`, `data/repository/BackupRepositoryImpl.kt`. Frases de integridade repetidas
  entre `TestarIntegridadeBackupUseCase` e `BackupRepositoryImpl`: uma chave só. Caminho
  `"Meu Ponto/$hashEmprego/backups"` é `textoTecnico`.
- **PR 6.** `domain/usecase/chamado/*`, `domain/model/chamado/*`. Rótulos de categoria, prioridade e status vão ao
  pacote do chamado (`ChamadoPackageService.kt:186`): implementam `ChaveTexto` e o pacote lê com `@PtBrFixo`.
  **Não tocar:** `ExportarRespostaChamadoUseCase.kt:79–110` e `ImportarRespostaChamadoUseCase.kt:89–196`.
- **PR 7.** `domain/usecase/banco/*` (menos `NotificarTransicaoCicloUseCase.kt`, do PR 26),
  `domain/model/{TipoFechamento,TipoEventoBancoHoras,SaldoHoras}.kt`. **Não tocar:** observações e justificativas
  automáticas de `FecharCicloUseCase.kt:106–140`, `GerenciarCicloBancoHorasUseCase.kt:113–307` e
  `InicializarCiclosRetroativosUseCase.kt:81–211`.
- **PR 8.** `domain/usecase/importacao/*`, `domain/model/importacao/*`, `data/remote/dto/FeriadoNacionalDto.kt`.
  Listas de palavras (`ImportacaoAssistidaPontoFacilUseCases.kt:691–693`) e marcadores do extrato são
  `textoTecnico`. Descrições de pendência mostradas na revisão vão para chave. **Não tocar:** observações e motivos
  gravados ("Importado do Ponto Fácil" e parecidos, linhas 240–840) e `FeriadoNacionalDto.kt:62`.
- **PR 9.** `domain/usecase/ferias/**`, `domain/model/ferias/*`. `mensagemDeFalha(acao, e)` vira uma chave por ação.
- **PR 10.** `data/repository/{GoogleDrive,Dropbox,OneDrive}BackupRepositoryImpl.kt`,
  `domain/repository/BackupNuvemProvider.kt`; chaves em `domain/usecase/backup/TextoBackupNuvem.kt`. "Não
  autenticado" aparece 21 vezes: uma chave só. Nome de pasta, consultas do Drive e nome do provedor são `textoTecnico`.
- **PR 11.** `util/oauth/*`, `worker/{OAuthTokenExchangeWorker,CloudSyncQueueWorker}.kt`,
  `data/repository/AuthRepositoryImpl.kt`, `domain/usecase/auth/*`. "OAuth falhou: ${code}" chega à tela de Backup
  pelo worker: chave com o código como argumento. "…não configurado em secrets.properties" é técnico.
- **PR 12.** `data/repository/Chamado*RepositoryImpl.kt`, `data/service/chamado/*`,
  `data/service/ChamadoIdentificadorServiceImpl.kt`, `data/remote/api/*`, `worker/ChamadoSyncWorker.kt`. Só o que
  chega à tela (limite de anexo em `ChamadoRepositoryImpl.kt:99–114`, erros do parser de resposta, erros de envio)
  e o técnico (`ChamadoIntegridadeV2.kt`). **Não tocar:** histórico do chamado (38 em
  `ChamadoSyncRepositoryImpl.kt`, 12 em `ChamadoRepositoryImpl.kt`), pacote (`ChamadoPackageService.kt:118–342`) e
  nada que entre em hash, manifesto ou contrato v2.
- **PR 13.** `domain/model/{AcaoAuditoria,AuditLog}.kt` (`AcaoAuditoria` é mostrado na tela de Auditoria: ganha
  `rotuloRes()`), o erro de `data/repository/PeriodoAquisitivoRepositoryImpl.kt` e os técnicos de
  `ConciliacaoRepositoryImpl.kt`, `JustificativaDiaRepositoryImpl.kt` e `RemoteSplashRepositoryImpl.kt`.
  **Não tocar:** os 85 motivos de auditoria de `AuditedRepositoryBase.kt` e de
  `{AjusteSaldo,Ausencia,ConfiguracaoEmprego,Emprego,FechamentoPeriodo,Feriado,HorarioDiaSemana,Lixeira,Marcador,Ponto,VersaoJornada}RepositoryImpl.kt`.
- **PR 14.** `data/notificacao/*`, `data/update/*`, `data/local/datastore/update/*`,
  `worker/{CheckAppUpdateWorker,GeofenceWorker}.kt`, `util/foto/*`, `util/logging/*`. Quase tudo marcação.
  **Não tocar:** "versão N" e `sourceLabel` salvos no DataStore de atualização, observação automática do geofence
  (`GeofenceWorker.kt:45–47`) e a descrição EXIF (`FotoStorageManager.kt:393`).
- **PR 15.** `domain/model/ausencia/*`, `domain/extensions/AusenciaRegras.kt`. `TipoAusencia` é classe selada com
  cinco propriedades de texto; quatro só a tela lê (viram funções `…Res()`); `descricao` também entra em motivo de
  auditoria e em frase de erro: `TipoAusencia` implementa `ChaveTexto` (por não ser enum, declara `name`).
- **PR 16.** `domain/usecase/ausencia/**`. `ValidarSobreposicaoAusenciaUseCase.kt:60` põe o rótulo do tipo dentro
  da frase: o argumento é `tipo.texto()`. Depende do PR 15.
- **PR 17.** `domain/usecase/ponto/*` (menos `GerarTextoCompartilhamentoDiaUseCase.kt`, do PR 28),
  `domain/model/{Ponto,IntervaloPonto}.kt`. "Lembretes bloqueados: …" (`ObterResumoDiaCompletoUseCase.kt:274–288`):
  conferir onde aparece antes de classificar. **Não tocar:** `RestaurarPontoUseCase.kt:99–112`,
  `ExcluirPontoPermanenteUseCase.kt:55`.
- **PR 18.** `domain/model/{TipoPonto,MotivoEdicao,TipoPausa,StatusDiaPonto}.kt`. `proximoPontoDescricao` é enviado
  ao relógio (`SyncPontoStatusWithWearUseCase.kt:82`): esse ponto resolve com `Textos`.
- **PR 19.** `domain/usecase/validacao/*` (menos `ValidarVersaoJornadaUseCase.kt`),
  `domain/model/{Inconsistencia,ResultadoValidacao}.kt`. `detalhes` de inconsistência leva números: argumentos.
- **PR 20.** `domain/usecase/pendencias/*`. `SugerirJustificativaUseCase` passa a devolver `List<TextoDominio>`; a
  tela resolve e, no toque, grava a `String` (seção 4, item 13).
- **PR 21.** `domain/model/inconsistencia/*`, `domain/model/{StatusDia,ResumoDia}.kt`, `domain/model/dia/*`,
  `domain/model/confiabilidade/*`.
- **PR 22.** `domain/usecase/emprego/*`, `domain/usecase/feriado/*`, `domain/model/HistoricoCargo.kt`,
  `domain/model/feriado/*`. **Não tocar:** `CriarEmpregoUseCase.kt:151`.
- **PR 23.** `domain/usecase/foto/*`, `domain/usecase/seguranca/*`, `domain/model/{FotoComprovante,FotoOrigem}.kt`.
  `FotoOrigem.descricao` entra em motivo de auditoria (`PontoRepositoryImpl.kt:182`): `ChaveTexto` e `@PtBrFixo`.
- **PR 24.** `domain/model/{DiaSemana,HorarioPadrao,HorarioDiaSemana,PreferenciasGlobais,TipoNsr,AntecedenciaNotificacao}.kt`,
  `domain/usecase/saldo/ClassificarHorasDiaUseCase.kt`. `DiaSemana.descricao` entra em motivos de auditoria
  (`HorarioDiaSemanaRepositoryImpl.kt:69`): `ChaveTexto` e `@PtBrFixo`.
- **PR 25.** `domain/model/assinatura/*`.
- **PR 26.** `domain/service/*`, `domain/usecase/banco/NotificarTransicaoCicloUseCase.kt`,
  `data/service/MeuPontoFirebaseMessagingService.kt`, `worker/AlertaJornadaESaldoWorker.kt`, `receiver/*`. Esses
  arquivos já importam `R`: usam `context.getString` direto, sem chave. Texto reserva do catálogo
  (`mensagem?.titulo ?: "…"`) vai para recurso. O catálogo em si não é tocado.
- **PR 27.** `domain/usecase/notificacao/OrquestrarLembretesDiaUseCase.kt`, `domain/model/notificacao/NotificacaoDia.kt`.
  Conferir se os motivos de não agendamento são gravados (então V) ou só mostrados. O primeiro argumento das
  constantes de `NotificacaoDia` é identificador, não texto.
- **PR 28.** `domain/usecase/relatorio/{ExportarRelatorioCsv,GerarRelatorioMensal,ListarDiasComHoraExtra,ObterResumoPeriodoCompleto}UseCase.kt`,
  `domain/usecase/ponto/GerarTextoCompartilhamentoDiaUseCase.kt`, `domain/model/privacidade/ExportacaoDados.kt`.
  Os dois geradores passam de `@Inject constructor()` para `@Inject constructor(private val textos: Textos)`;
  `presentation/screen/home/components/CompartilharDiaSheet.kt:56` e o parâmetro padrão de
  `presentation/screen/home/HomeCompartilharDia.kt:96` criam o caso de uso à mão e passam a recebê-lo pronto.
  `presentation/screen/history/HistoryExportador.kt` também gera CSV, pelo mesmo caso de uso: só troca o construtor. Títulos ("Espelho de Ponto", …) e erros de `GerarRelatorioMensalUseCase.kt:51–128` viram chave. Mensagens
  com `empregoId=` são técnicas. Testes: `ExportarRelatorioCsvUseCaseTest` e
  `GerarTextoCompartilhamentoDiaUseCaseTest` continuam comparando a saída inteira.
- **PR 29.** `domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt` e `tools/contar_textos.py` (tirar de
  `IGNORADOS` as duas regras de nome de PDF; ajustar o caso "gerador de PDF fica fora" de
  `tools/test_check_textos.sh:167`). Os 33 textos entram na conta e 32 saem no mesmo PR; sobra o formato da linha
  672 (H). Linha 282 (`pluralizar`) vira `<plurals>`. O desenho do PDF não muda (coordenadas, larguras, fontes).
  A allowlist ganha a linha do arquivo com 1. Teste: `GerarEspelhoPontoPdfMotivoDiaTest` continua verde e
  fidelidade dos 32. Largura das colunas com texto em inglês é
  conferida na entrega 5.
- **PR 30.** `data/service/wear/WearSyncListenerService.kt` (linhas 76 a 103, sete frases), em
  `res/values/strings_wear.xml`. O serviço resolve no celular antes de enviar. O módulo `:wear` não muda.
- **PR 31.** O que os PRs anteriores registrarem como sobra (arquivo que mudou de dono, `const` obrigatório, emoji
  contado).
- **PR 31b.** O que o PR 31 (#325) deixou:
  - `ObterResumoDiaCompletoUseCase`: `descricaoDiaEspecial` deixa de ser a descrição gravada do tipo e passa a
    `DescricaoDiaEspecial` (rótulo por chave + texto digitado); CSV, PDF e explicação do saldo resolvem por `Textos`.
    `TipoFolga` vira `ChaveTexto` ("Folga (…)"). `GuardasTextoTest` perde a última entrada de sobra e passa a falhar
    também quando o teto fica maior que o uso. O que é gravado e as comparações com o gravado não mudam.
  - Relógio: "Complete o registro pelo celular" vai para `strings.xml` do `:wear`.
  - Gravados com fonte única e trava: rótulos da verificação de atualização (`AppUpdateSource.rotuloGravado`, lido
    pelo worker, pela tela e pelo DataStore) e "Jornada Inicial" (`OnboardingTextosGravados.kt`).
  - `ConciliarExcedenteUseCase.aplicar`: só `FalhaDominio` com chave de `TextoConciliacao` passa com a própria frase;
    a de outro assunto vira a frase genérica, como na prévia.
  - "Provider OAuth desconhecido" fica como recurso: chega à tela de Backup (seção 6, passo 2: mostrou, é R).
  - **`const` obrigatórios (seção 4, item 12):** não há nenhum. Os `const` ainda contados pela catraca fora de
    `presentation/` não são argumento de anotação; são valores gravados e ficam com os V: `ENTIDADE` em
    `data/repository/{Ausencia,Emprego,Lixeira,Marcador,Ponto}RepositoryImpl.kt`, `ENTIDADE_FERIADO` em
    `FeriadoRepositoryImpl.kt` e `SOFTWARE_TAG` (EXIF) em `util/foto/ExifDataWriter.kt`.
  - **Continua de fora:** os demais textos fixos da tela do relógio (`wear/…/MainActivity.kt`: "Trabalhado",
    "Saldo", "Banco", "Último: …", "TRABALHANDO", "FORA", "ENTRADA", "SAÍDA"); a catraca não lê o `:wear`.
- **PR 32.** Seção 8.

### 7.2 O que pode andar em paralelo

**Como foi medido.** Para cada PR, o teto de arquivos que ele pode tocar: os seus próprios e todo arquivo de
`app/src` (main e test) que cita um tipo de topo com texto R desse PR. Dois PRs só ficam na mesma onda se essa lista
não tem **nenhum** arquivo em comum. É um teto (citar o tipo não quer dizer ler o texto), então a divisão é
conservadora. A medição foi refeita com relatórios, PDF e relógio como migráveis e sem os arquivos do PR 0.

**Base:** PR 0 e PR 1 podem começar já, ao mesmo tempo (só se cruzam em `tools/textos_allowlist.txt`; quem mesclar
depois roda `--gerar`). O PR 2 começa quando o PR 1 mesclar. Depois, uma onda por vez, na ordem:

| Onda | PRs em paralelo |
| --- | --- |
| 1 | 4 conciliação, 7 banco de horas, 9 férias, 11 login e OAuth, 12 chamado (dados), 21 situação do dia, 25 assinatura, 29 PDF, 30 relógio |
| 2 | 8 importação, 13 auditoria, 14 técnicos diversos, 26 notificações (serviços), 28 relatórios |
| 3 | 5 backup local, 6 chamado (domínio), 20 pendências, 27 notificações (orquestração) |
| 4 | 10 nuvem, 18 ponto (rótulos) |
| 5 | 19 validação de ponto |
| fila | 15, 16, 17, 22, 23, 24 e, por último, 3; um por vez |

- A fila é em série porque `TipoAusencia`, `DiaSemana`, `Emprego`, `Ponto` e `VersaoJornada` são citados em dezenas
  de arquivos (teto de 163, 107, 137, 267 e 127 arquivos).
- O PDF (PR 29) e os relatórios (PR 28) ficam em ondas diferentes porque dividem `RelatoriosViewModel`.
- O PR 1 já mexe numa linha do PDF (`GerarEspelhoPontoPdfUseCase.kt:266`); por isso o PR 29 vem depois dele.
- Dentro de uma onda, o único arquivo comum é `tools/textos_allowlist.txt`. O passo 3 da receita confere de novo
  antes de editar; se achar cruzamento, o PR sai da onda e vai para o fim dela.

Orçamento por leva: um subagente Sonnet por PR (implementação), Codex para revisão; no máximo dois rodando a suíte.

---

## 8. Tarefas do PR 0, do PR 1 e do PR 32

### PR 0 — Apagar código sem uso

Branch `chore/c88-apagar-sem-uso`. Um commit por arquivo apagado, para reverter um só se preciso.

| Arquivo (produção) | Textos | Teste a apagar junto |
| --- | ---: | --- |
| `domain/model/EntidadeAuditoria.kt` | 7 | — |
| `domain/model/assinatura/GateRecurso.kt` | 1 | — |
| `domain/model/confiabilidade/ConfiabilidadeRegistro.kt` | 1 | — |
| `domain/usecase/ausencia/validacao/ValidarDayOffUseCase.kt` | 2 | `ValidarDayOffUseCaseTest.kt` |
| `domain/usecase/ausencia/validacao/ValidarDeclaracaoUseCase.kt` | 3 | `ValidarDeclaracaoUseCaseTest.kt` |
| `domain/usecase/auth/ValidarLoginUseCase.kt` | 2 | `ValidarLoginUseCaseTest.kt` |
| `domain/usecase/configuracao/ObterToleranciasEfetivasUseCase.kt` | 5 | `ObterToleranciasEfetivasUseCaseTest.kt` |
| `domain/usecase/emprego/CopiarConfiguracaoEmpregoUseCase.kt` | 1 | — |
| `domain/usecase/emprego/DesativarEmpregoUseCase.kt` | 2 | `DesativarEmpregoUseCaseTest.kt` |
| `domain/usecase/emprego/GerenciarConfiguracaoEmpregoUseCase.kt` | 1 | — |
| `domain/usecase/feriado/CalcularDistribuicaoPontesUseCase.kt` | 4 | — |
| `domain/usecase/foto/LoadComprovanteImageUseCase.kt` | 1 | — |
| `domain/usecase/foto/SalvarImagemEditadaUseCase.kt` | 3 | — |
| `domain/usecase/foto/ValidateImageUseCase.kt` | 7 | — |
| `domain/usecase/importacao/ImportarPontoFacilUseCase.kt` | 17 | — |
| `domain/usecase/ponto/AplicarToleranciaIntervaloUseCase.kt` | 8 | — |
| `domain/usecase/ponto/AtualizarPontoUseCase.kt` | 1 | — |
| `domain/usecase/ponto/EditarPontoUseCase.kt` | 6 | `EditarPontoUseCaseTest.kt` |
| `domain/usecase/seguranca/ValidarComprovantePontoUseCase.kt` | 4 | `ValidarComprovantePontoUseCaseTest.kt` |
| `domain/usecase/validacao/ValidarPontoCompletoUseCase.kt` | 13 | — |

**Tarefa 0.1 — Conferir cada arquivo antes de apagar.** Para cada declaração de topo do arquivo (classe, objeto,
tipo de resultado, função):

```bash
grep -rnw "<Nome>" app/src wear/src uitests --include='*.kt' --include='*.xml' --include='*.kts'
grep -rn "<Nome>" app/proguard-rules.pro app/src/main/AndroidManifest.xml
```

O arquivo só é apagado se as únicas citações forem ele mesmo e o teste da tabela. Achou outra citação (módulo
Hilt em `di/`, KDoc, reflexão, regra do ProGuard, outro teste): o arquivo fica, e o PR diz por quê.

**Tarefa 0.2 — Regra sem dono.** Antes de apagar um caso de uso que tem teste, ler o teste: se ele guarda uma regra
que nenhum outro código aplica (ex.: validação de day off, de declaração, de comprovante), listar a regra no corpo
do PR, para o dono saber o que deixou de existir no código. Não religar nada neste PR.

**Tarefa 0.3 — Apagar e verificar**, arquivo a arquivo (`git rm` do arquivo e do teste, um commit):

```bash
./gradlew :app:compileDebugKotlin :app:compileDebugUnitTestKotlin --no-build-cache
```

Ao fim: `./gradlew :app:testDebugUnitTest --no-build-cache` (0 falhas), `./gradlew :app:lintDebug --no-build-cache`,
`tools/check_textos.sh --gerar` (só linhas que sumiram), as quatro catracas.

**Critério:** allowlist desce até 89; nenhum arquivo fora da tabela muda, além de `tools/textos_allowlist.txt`.
`MeuPontoFirebaseMessagingService` não entra: está no manifesto.

Nos documentos versionados, só `EditarPontoUseCase` é citado, num plano antigo e já concluído
(`docs/superpowers/plans/2026-11-15-chm-6dc1a4b5-virada-meia-noite.md`). Os planos da lei da jornada e do OCR não
citam nenhum dos 20. Conferir de novo no dia (`grep -rlw "<Nome>" docs/`).

### PR 1 — Infraestrutura e piloto

Branch `refactor/c88-dom-infra-ajuste`.

**Tarefa 1.1 — Tipos puros.**
Arquivos: `domain/texto/{ChaveTexto,TextoDominio,FalhaDominio,Textos,TextoTecnico}.kt` (assinaturas em 3.1).
Teste `domain/texto/TextoDominioTest.kt`: `texto()` guarda os argumentos na ordem; `plural(3)` guarda a quantidade;
`paraLog()` devolve `"<Enum>.<CHAVE>[args]"`; `comoFalha()` devolve `Result.failure` com `FalhaDominio` e a causa;
`comoArgumento()` devolve o `TextoDominio` de uma `FalhaDominio`, a mensagem das demais e `"null"` quando a
mensagem é nula; `textoTecnico` devolve a entrada.

**Tarefa 1.2 — Catraca.**
Arquivos: `tools/contar_textos.py` (acrescentar `textoTecnico` a `CHAMADAS_FORA` e uma linha no cabeçalho),
`tools/test_check_textos.sh`, `CLAUDE.md` (linha da catraca de textos).
Casos novos em `test_check_textos.sh`: literal dentro de `textoTecnico(…)` não conta; o mesmo literal fora conta;
literal dentro de `${…}` de um texto marcado e dentro de outra chamada continua contando.

**Tarefa 1.3 — Resolvedor.**
Arquivos: `core/texto/{TabelaTextos,ResolvedorTextos}.kt`, `di/TextosModule.kt` (3.1).
Teste `core/texto/ResolvedorTextosTest.kt` (Robolectric, com tabela e recursos de teste): resolve texto sem
argumento; com dois argumentos na ordem; com `TextoDominio` aninhado; plural 1 e 2; enum que é a própria chave;
chave sem tabela devolve a frase genérica (a chave vai só para o log) e não lança; `mensagem(FalhaDominio)` resolve a chave;
`mensagem(Exception("x"), reserva)` devolve "x"; `mensagem(Exception(), reserva)` devolve o recurso de reserva;
`deFalha(Exception("x"))` devolve "x"; o resolvedor montado com contexto pt-BR devolve a frase de `values/` com o
aparelho em `en`.

**Tarefa 1.4 — Guardas de fonte.**
Arquivo: `core/texto/GuardasTextoTest.kt` (lê `src/main/java`). Três testes: todo tipo que implementa `ChaveTexto`
tem um `TabelaTextos<…>` com `@IntoSet` em `core/texto/tabelas/`; `@PtBrFixo` só aparece em `data/`, `di/` e
`domain/texto/` ou numa lista fixa anotada; nenhum arquivo de `domain/texto/` importa `android` ou `androidx`.

**Tarefa 1.5 — Piloto "ajuste de saldo".** Listagem de antes (29 textos) e destino de cada um:

| Arquivo | Linha | Destino |
| --- | --- | --- |
| `domain/model/TipoAjusteSaldo.kt` | 13 rótulos | R: `rotuloRes()`; o enum implementa `ChaveTexto` e perde `descricao` |
| `domain/model/TipoAjusteSaldo.kt` | 48 (`"ℹ️"`) | fica (emoji; seção 4, item 14) |
| `domain/usecase/ajuste/ExcluirAjusteUseCase.kt` | 14 | R: `EXCLUSAO_FALHOU`; some `MENSAGEM_FALHA` |
| `domain/usecase/ajuste/VerificarAjusteEditavelUseCase.kt` | 53, 55 | R: `VERIFICACAO_INDISPONIVEL`, `BLOQUEADO_POR_CONCILIACAO`; somem as duas constantes |
| `domain/usecase/ajuste/RegistrarAjusteSaldoUseCase.kt` | 99, 103, 107, 111, 115, 120 | R: `VALOR_ZERO`, `JUSTIFICATIVA_OBRIGATORIA`, `JUSTIFICATIVA_CURTA` (1 argumento), `JUSTIFICATIVA_LONGA` (1), `DATA_FUTURA`, `VALOR_ACIMA_DO_LIMITE` (1) |
| `domain/usecase/ajuste/DefinirSaldoInicialUseCase.kt` | 63, 117 | R: `EMPREGO_INVALIDO`, `SALDO_INICIAL_FALHOU` (argumento `e.comoArgumento()`) |
| `domain/usecase/ajuste/DefinirSaldoInicialUseCase.kt` | 93 | V: não tocar |
| `domain/model/AjusteSaldo.kt` | 138, 191 | V: não tocar (justificativa padrão de `criarSaldoInicial` e de `criarMigracao`) |
| `domain/model/AjusteSaldo.kt` | 82 | H: não tocar |

Conta: 29 = 24 para recurso + 3 V + 1 H + 1 emoji. A allowlist desce 24.

Mudanças de assinatura:

- `ExcluirAjusteUseCase.Resultado.Erro(val texto: TextoDominio)`;
  `RegistrarAjusteSaldoUseCase.ResultadoAjuste.Erro(val texto: TextoDominio)`;
  `DefinirSaldoInicialUseCase.Resultado.Erro(val texto: TextoDominio)`.
- `RegistrarAjusteSaldoUseCase.validar(…): TextoDominio?`.
- `VerificarAjusteEditavelUseCase.invoke` (linhas 30 e 34) falha com `FalhaDominio(TextoAjuste.….texto(), e)` no
  lugar de `IllegalStateException(MENSAGEM_…)`. `motivoDoBloqueio(ajuste): TextoDominio?` lê
  `(it as? FalhaDominio)?.texto ?: TextoAjuste.BLOQUEADO_POR_CONCILIACAO.texto()`; o `catch` devolve
  `TextoAjuste.VERIFICACAO_INDISPONIVEL.texto()`. Como o `invoke` só falha com essas duas frases, o resultado é o
  de hoje.
- `AjusteSaldo.tipoDescricao` (linha 91) sai do modelo; `AjusteSaldo.toAuditMap()` (linha 119) não tem chamador em
  `app/src` (o repositório usa a sua própria extensão): conferir e apagar.

Arquivos novos: `domain/usecase/ajuste/TextoAjuste.kt`, `core/texto/rotulos/RotulosAjuste.kt`,
`core/texto/tabelas/TabelaTextosAjuste.kt` (duas tabelas: `TextoAjuste` e `TipoAjusteSaldo`),
`res/values/strings_dom_ajuste.xml` (24 recursos).

Consumidores a trocar (o compilador aponta os demais):

- Rótulo: `presentation/screen/settings/empregos/ajustes/AjusteSaldoEmpregoScreen.kt:295,297`,
  `presentation/screen/settings/empregos/ciclos/NovoEventoSaldoDialog.kt:143,145`,
  `presentation/screen/settings/empregos/ciclos/IniciosCicloBancoScreen.kt:337`,
  `presentation/screen/home/search/DiaSearchIndex.kt:291` (já recebe `Resources`).
- Rótulo em documento: `domain/usecase/relatorio/GerarEspelhoPontoPdfUseCase.kt:266`; o construtor ganha
  `private val textos: Textos`. Só essa linha muda no PDF.
- Rótulo em registro gravado: `data/repository/AjusteSaldoRepositoryImpl.kt:54`; o construtor ganha
  `@PtBrFixo private val textosPtBr: Textos`. As linhas 63 a 69 (motivos) não mudam.
- Erro: `presentation/screen/settings/empregos/ajustes/AjusteSaldoEmpregoViewModel.kt:149,179,195`,
  `presentation/screen/home/HomeAjustesSaldo.kt:96,178`, `presentation/screen/home/{HomeEventosSaldo,HomeViewModel}.kt`,
  `presentation/screen/settings/versoes/EditarVersaoViewModel.kt`, `presentation/screen/onboarding/OnboardingViewModel.kt`.

Testes:

- Passam a comparar chave: `domain/usecase/ajuste/{ExcluirAjuste,RegistrarAjusteSaldo,VerificarAjusteEditavel}UseCaseTest.kt`
  (as seis comparações por trecho de `RegistrarAjusteSaldoUseCaseTest.kt:48–102` viram chave e argumento).
- Ajustam construtor ou resultado: `AjusteSaldoEmpregoViewModelGuardaTest.kt:56,67`,
  `HomeViewModelAjustesSaldoCaracterizacaoTest.kt:92`, `HomeViewModelFixture.kt`,
  `data/repository/ConciliacaoRepositoryImplTransacaoTest.kt:64`. Nenhum teste constrói
  `GerarEspelhoPontoPdfUseCase` (o Hilt entrega `Textos`).
- Novo: `core/texto/tabelas/TextosAjusteFidelidadeTest.kt`, 24 linhas (receita, passo 6), mais uma que confere que
  o JSON de auditoria de um ajuste `MANUAL` continua com `"tipoDescricao":"Ajuste Manual"`.

Critério: `verifyRoborazziDebug` sem diferença; allowlist desce 24; os três literais V idênticos na listagem de depois.

### PR 32 — Fechamento

**Tarefa 32.1.** `tools/check_textos.sh --gerar`; conferir que fora de `presentation/` restam só os V (com a lista
por arquivo entregue ao plano dos gravados), o catálogo, os H e os `const` obrigatórios.
**Tarefa 32.2.** Estender `MensagemCruaTest` a `domain/`, `data/` e `util/`: `.message` de exceção só em log, em
`comoArgumento()` ou numa lista fixa anotada.
**Tarefa 32.3.** `docs/PLANEJAMENTO.md` e `docs/superpowers/plans/plano-correcoes.md`: registrar a entrega 3 do
C-88 como concluída, com o teto final; apagar este plano depois de resumido.
**Tarefa 32.4.** `CLAUDE.md`: trocar "mensagens de erro de `Result.failure` em português" pela regra nova (chave no
domínio, frase em recurso, `textoTecnico`) e acrescentar `core/texto/` à seção de arquitetura.

---

## 9. Frentes seguintes (planos próprios)

### 9.1 Textos gravados pelo app (plano seguinte; migração de banco; revisão adversária)

Decisão: o app passa a gravar um código com argumentos e traduz ao mostrar. Registro antigo é convertido quando a
frase for reconhecida; senão fica como está.

**PRs desta série que encostam em arquivos com texto V e não podem tocá-lo:** 13 (85), 12 (64), 7 (13), 8 (13),
14 (11), 6 (9), 1 (3), 17 (3), 4 (2), 22 (1). Total: 204.

**O que o plano dos gravados precisa levantar:**

- **Tabelas e colunas.** Ponto de partida lido nas entidades (nomes das propriedades; conferir `@ColumnInfo`, ex.:
  `dados_anteriores`): `audit_logs.motivo`, `audit_logs.dadosAnteriores` e
  `dadosNovos` (JSON com rótulo, ex.: `tipoDescricao`); `historico_chamados.mensagem` e `autor`;
  `pontos.observacao` e `justificativaInconsistencia`; `ajustes_saldo.justificativa`;
  `fechamentos_periodo.observacao`; `ausencias.observacao`; `feriados.observacao`; `versoes_jornada.descricao`.
  A conferir: `EventoBancoHorasEntity`, `ConciliacaoMovimentoEntity`, `JustificativaDiaEntity`,
  `LogImportacaoEntity`, `ItemLogImportacaoEntity`, `HistoricoCargoEntity`, `FotoComprovanteEntity`,
  `ChamadoSyncOutboxEntity`. Fora do Room: DataStore de atualização (`AppUpdateDataStore.kt`) e a descrição EXIF.
- **Colunas mistas.** A mesma coluna guarda texto digitado e texto do app (`pontos.observacao`,
  `ajustes_saldo.justificativa`, `versoes_jornada.descricao`). Há frase com prefixo do app e resto digitado:
  "Remoção de foto: …", "Conciliação (…): …", "Reversão de conciliação: …", `REABERTURA_USUARIO: …`,
  `CANCELAMENTO_USUARIO: …`, " - Copiada da v3" colado na descrição digitada.
- **Formato do código.** Como distinguir código de texto livre na mesma coluna; argumentos tipados (data em ISO,
  minutos como número, rótulo como chave) para formatar no idioma na hora de mostrar; versão do formato.
- **Conversão dos antigos.** Por coluna e por origem, não só pela frase. Frases com interpolação pedem expressão
  regular; frase que mudou de redação entre versões do app pede a lista das redações antigas. O que não for
  reconhecido fica como está.
- **O que não pode ser tocado.** Tudo que a pessoa digitou e as sugestões de justificativa que ela escolheu (são
  frases reconhecíveis, mas são escolha dela): por isso a conversão não pode ir só pelo texto.
- **Texto lido por lógica ou por terceiros.** Prefixos de protocolo do histórico do chamado
  (`CHAMADO_CRIADO:`, `PACOTE_EQUIPE_IMPORTADO:`, …) e o que o backend e o Desktop leem deles; a busca por
  "Ponto Fácil" em `ImportacaoAssistidaPontoFacilUseCases.kt:718`; hash e manifesto v2 do chamado.
- **Backup e exportação.** Versão do formato de backup; restauração de backup antigo depois da migração (a
  conversão precisa rodar também na restauração); impressão digital do backup automático (muda com a conversão);
  exportação de dados (`ExportacaoDados`); CSV e PDF que imprimem justificativa gravada.
- **Idioma do que sai do app para o suporte.** O pacote do chamado e o histórico enviado ao backend são lidos pela
  equipe em português. Decidir com o dono se seguem o idioma do app ou ficam em português.
- **Ponte temporária.** Remover `@PtBrFixo` e os pontos que o usam.
- **Banco:** migração 80 → 81 (ou a versão da vez), `<n>.json`, teste de migração na JVM, classificação na
  impressão digital do backup.

### 9.2 Notificações nos dois idiomas (plano próprio, no fim da série)

Catálogo remoto (repositório irmão `meuponto-splash`) e cópia embutida
(`domain/model/notificacao/CatalogoMensagensNotificacao.kt`, 288 textos). Fica fora da contagem deste plano e
nenhum PR daqui toca o arquivo. O plano precisa definir: formato do catálogo com dois idiomas e compatibilidade com
versões antigas do app; parser (`data/notificacao/CatalogoMensagensParser.kt`); tom sarcástico em inglês; quem
escreve e aprova os textos.

### 9.3 Erros com código (plano próprio)

Trocar o texto cru de exceção por frases amigáveis, aprovadas pelo dono, com o detalhe indo para o log. Até lá a
tela mostra o que mostra hoje (`textos.mensagem(e, reserva)` devolve `e.message`).

**Ordem:** o en-US (entrega 5) só fica visível depois de 9.1 e 9.2. A frente 9.3 pode vir depois.

---

## 10. Decisões tomadas (dono, 2026-12-27)

1. **Spec aprovada**, com o princípio do idioma no app inteiro.
2. **Documentos gerados seguem o idioma do app:** PDF do espelho e dos relatórios, CSV e "Compartilhar o dia". Os
   cabeçalhos do CSV mudam com o idioma. Substitui a regra de "PDF sempre em português".
3. **Textos gravados pelo app** passam a código com argumentos, traduzidos ao mostrar, em plano próprio (9.1). Este
   plano não os toca.
4. **Notificações** terão os dois idiomas, em plano próprio no fim da série (9.2). Fora da contagem.
5. **Mensagens enviadas ao relógio** são traduzidas no celular antes de enviar (PR 30).
6. **As 50 sugestões de justificativa** seguem o idioma do app; a escolhida é gravada como texto, no idioma em que
   foi escolhida (PR 20).
7. **Código sem uso** (20 arquivos, 89 textos) é conferido um a um e apagado antes da série (PR 0).
8. **Erro inesperado sem frase própria** continua como hoje nesta série; a troca fica para a frente 9.3.
9. **Só ficam em português, marcados:** logs e mensagens técnicas internas (`textoTecnico`).
10. **Migração atômica por assunto**, sem frase de reserva no código.
11. **Arquivos de versão de jornada** ficam para o fim da fila (PR 3), depois do plano da lei da jornada.

---

## 11. O que fica fora e riscos

**Fora:**

- Os 595 textos de `presentation/` (onboarding e sobras): outra frente do C-88.
- Formatos de duração, moeda, data e plural montado à mão (36 textos; `Locale` fixo, inclusive nos documentos;
  `pluralizar` da apresentação): entrega 4 da spec.
- `values-en`, seletor de idioma e embrulho de contexto: entrega 5.
- Textos gravados (9.1), catálogo de notificações (9.2) e erros com código (9.3).
- Textos próprios do módulo `:wear`, padrões de OCR, formato de backup e contrato com o backend de chamados.
- Correção de qualquer frase em português.

**Riscos:**

- **Frase técnica na tela.** `e.message` esquecido depois da migração mostraria o nome da chave. Mitigação: PR 2
  antes de tudo, teste de fonte, e o resolvedor nunca lança.
- **Texto mudado sem querer no XML** (espaço, apóstrofo, `%`). Mitigação: teste de fidelidade linha a linha.
- **Documento que sai do app com texto trocado** (PDF, CSV, compartilhamento). Mitigação: testes que comparam a
  saída inteira, revisão adversária e conferência do dono no aparelho.
- **Texto gravado mudando por acidente.** Um V indo para recurso passaria a gravar conforme o idioma. Mitigação:
  passo 2 da receita, foco de revisão 2, listagem de depois com os V idênticos, teste da frase gravada inteira
  onde a ponte entra.
- **Ponte `@PtBrFixo` esquecida.** Mitigação: teste de fonte que lista onde ela pode aparecer; remoção no plano
  dos gravados.
- **Argumentos trocados ou de tipo errado** (lista sem tipo). Mitigação: o teste de fidelidade usa argumentos
  diferentes entre si; `lintDebug` acusa formato inválido.
- **Regra apagada com o código sem uso.** Mitigação: Tarefa 0.2 lista no PR as regras que só existiam ali.
- **PDF em inglês não cabe nas colunas.** O desenho é de coordenadas fixas. Fora deste plano; conferência na entrega 5.
- **Relógio com dois idiomas.** As mensagens do celular seguirão o idioma do app, mas os textos próprios do `:wear`
  só existem em português. Fora deste plano; registrar na entrega 5.
- **Conflito entre agentes.** Mitigação: arquivos por assunto, ondas da seção 7.2, um merge por vez.
- **Divisão por destino é estimativa.** Um PR pode achar mais R do que o previsto. Mitigação: o PR relata a conta
  real; passou de 120 textos, divide em dois.
- **Idioma em ViewModel.** O resolvedor usa o contexto da aplicação; abaixo do Android 13, trocar o idioma dentro
  do app pode manter o anterior até reiniciar. Resolve-se na entrega 5, num ponto só.
