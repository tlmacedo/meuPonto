package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ChaveConciliacao
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.repository.MovimentoParaAplicar
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * Decisão do usuário sobre o excedente retido de um dia.
 *
 * Invariantes (validadas na construção, com frase para a pessoa; quem monta a decisão a partir da tela
 * deve tratar a [FalhaDominio]): [minutos] positivo, [justificativa] preenchida, competência
 * sem `|` nem `#rev` (ver [ChaveConciliacao]) e combinação tipo x categoria válida
 * ([TipoMovimentoConciliacao.aceitaCategoria]: TOLERANCIA_REVERTIDA só na categoria TOLERANCIA).
 */
data class DecisaoConciliacao(
    val categoria: CategoriaHora,
    val tipo: TipoMovimentoConciliacao,
    val minutos: Int,
    val justificativa: String,
    val competencia: String? = null
) {
    init {
        exigir(minutos > 0) { TextoConciliacao.DECISAO_MINUTOS_INVALIDOS.texto() }
        exigir(justificativa.isNotBlank()) { TextoConciliacao.DECISAO_SEM_JUSTIFICATIVA.texto() }
        exigir(ChaveConciliacao.competenciaValida(competencia)) { TextoConciliacao.COMPETENCIA_INVALIDA.texto() }
        exigir(tipo.aceitaCategoria(categoria)) { TextoConciliacao.TOLERANCIA_FORA_DA_CATEGORIA.texto() }
    }
}

/**
 * Prévia da conciliação: [movimentos] que seriam (ou já foram) gravados, banco antes e depois e se
 * tudo já estava aplicado. Montada por [ConciliarExcedenteUseCase.previa], sem gravar nada.
 *
 * [decisoesDuplicadasIgnoradas] conta decisões repetidas (mesma chave: pagamentos idênticos) descartadas
 * na prévia; a UI pode avisar o usuário, já que dois pagamentos idênticos contam como um só.
 *
 * Só [movimentos] é confiável para [ConciliarExcedenteUseCase.aplicar]: os demais campos
 * (bancoAntesMin, bancoDepoisMin, jaAplicado, decisoesDuplicadasIgnoradas) são informativos, e o aplicar
 * revalida tudo dentro da transação a partir dos movimentos.
 */
data class PreviaConciliacao(
    val movimentos: List<ConciliacaoMovimento>,
    val bancoAntesMin: Int,
    val bancoDepoisMin: Int,
    val jaAplicado: Boolean,
    val decisoesDuplicadasIgnoradas: Int = 0
)

/**
 * Concilia o excedente retido de um dia com decisões do usuário, de forma idempotente.
 *
 * - RESTITUIDO soma minutos ao banco e TOLERANCIA_REVERTIDA subtrai (ambos geram um
 *   [AjusteSaldo] CONCILIACAO_EXCEDENTE); PAGO e PENDENTE não geram ajuste.
 * - Chave de idempotência montada por [ChaveConciliacao.montar]
 *   (`empregoId|data|categoria|tipo|competencia:minutos`). Reaplicar a mesma decisão colide e
 *   não duplica; decisões que diferem em competência ou minutos (ex.: dois pagamentos parciais de
 *   valores diferentes) não colidem. Limite conhecido: dois pagamentos idênticos (mesma competência
 *   e mesmos minutos) no mesmo dia contam como a mesma decisão.
 * - Atomicidade: revalidação, ajuste e movimento ficam numa única transação do repositório.
 * - Reverter libera a chave (renomeada com `#rev<id>`), então a mesma decisão pode ser reaplicada.
 * - No máximo uma TOLERANCIA_REVERTIDA ativa por (emprego, data, categoria).
 */
class ConciliarExcedenteUseCase @Inject constructor(
    private val repository: ConciliacaoRepository,
    private val contexto: ContextoConciliacaoProvider
) {
    /**
     * Monta a prévia sem gravar nada. Falha se as decisões NOVAS que consomem retido (PAGO/RESTITUIDO) somarem mais que o pendente ou se
     * houver mais de uma tolerância revertida ativa no dia/categoria.
     * - Decisões idênticas (mesma chave) na lista são deduplicadas antes de qualquer soma.
     * - Movimento revertido é tratado como INEXISTENTE: a mesma decisão pode ser reaplicada.
     * - Decisões cuja chave já existe (não revertida) voltam como estão gravadas e não contam contra o pendente.
     * Banco depois = banco antes + soma dos ajustes das decisões ainda não aplicadas.
     * A prévia é só informativa: [aplicar] revalida tudo dentro da transação de gravação.
     */
    suspend fun previa(
        empregoId: Long,
        data: LocalDate,
        decisoes: List<DecisaoConciliacao>
    ): Result<PreviaConciliacao> {
        return try {
            val unicas = decisoes.distinctBy { chave(empregoId, data, it) }
            val duplicadas = decisoes.size - unicas.size
            if (duplicadas > 0) {
                Timber.w(
                    "evento=conciliacao_decisao_duplicada_ignorada emprego=%d data=%s esperado=decisoes_distintas recebido=%d_repetidas",
                    empregoId, data, duplicadas
                )
            }
            val ativos = repository.listarMovimentosDoDia(empregoId, data).filter { it.revertidoEm == null }
            val existentes = ativos.associateBy { it.chaveIdempotencia }
            val agora = LocalDateTime.now()
            val movimentos = unicas.map { d ->
                val chave = chave(empregoId, data, d)
                existentes[chave] ?: ConciliacaoMovimento(
                    empregoId = empregoId, dataReferencia = data, categoria = d.categoria, tipo = d.tipo,
                    minutos = d.minutos, chaveIdempotencia = chave, extratoEventoId = null,
                    competencia = d.competencia, justificativa = d.justificativa, ajusteSaldoId = null,
                    criadoEm = agora, revertidoEm = null
                )
            }
            val novos = movimentos.filter { it.chaveIdempotencia !in existentes }

            validarContraODia(empregoId, data, ativos, novos)?.let {
                return Result.failure(FalhaDominio(it))
            }

            val banco = contexto.bancoAtualMinutos(empregoId)
            val delta = novos.sumOf { it.tipo.deltaSaldo(it.minutos) }
            val previa = PreviaConciliacao(movimentos, banco, banco + delta, jaAplicado = novos.isEmpty(), decisoesDuplicadasIgnoradas = duplicadas)
            Timber.i(
                "evento=conciliacao_previa emprego=%d data=%s esperado(decisoes)=%d recebido(novas)=%d duplicadasIgnoradas=%d bancoAntes=%d bancoDepois=%d",
                empregoId, data, unicas.size, novos.size, duplicadas, previa.bancoAntesMin, previa.bancoDepoisMin
            )
            Result.success(previa)
        } catch (e: CancellationException) {
            throw e
        } catch (e: MovimentoConciliacaoDesconhecidoException) {
            // Movimento de versão futura no dia: recusa segura, a mensagem já é para o usuário.
            Timber.w("evento=conciliacao_previa_recusada esperado=movimentos_conhecidos recebido=enum_desconhecido data=%s", data)
            Result.failure(e.comoFalha())
        } catch (e: Exception) {
            Timber.e(e, "evento=conciliacao_previa_falha emprego=%d data=%s", empregoId, data)
            Result.failure(FalhaDominio(TextoConciliacao.PREVIA_FALHOU.texto(), e))
        }
    }

    /**
     * Grava os movimentos da prévia (e seus ajustes) numa única transação do repositório, REVALIDANDO
     * dentro dela: o retido do dia é relido do [ContextoConciliacaoProvider] e somado aos movimentos não
     * revertidos já gravados naquele instante, e a regra da tolerância revertida é checada de novo. Assim,
     * se o ponto foi editado depois da prévia ou outra aplicação entrou antes, a gravação acima do pendente
     * é rejeitada (falha com frase para a pessoa, nada gravado). Idempotente: movimento cuja chave já existe é ignorado,
     * sem novo ajuste; devolve sucesso também quando tudo já estava aplicado.
     *
     * Tratamento de erros (o que o usuário vê):
     * - [FalhaDominio] lançada pelo `validar` (pendente excedido, tolerância duplicada) ou pela regra tipo x
     *   ajuste vira `Result.failure` com a PRÓPRIA frase, voltada ao usuário.
     *   Só vale para chave de [TextoConciliacao]: a de outro assunto é erro inesperado e cai no último caso.
     * - [IllegalArgumentException] (invariante do modelo, como minutos inválidos) passa adiante como está.
     * - [MovimentoConciliacaoDesconhecidoException] (movimento de versão futura no dia) vira a frase própria
     *   dela e nada é gravado.
     * - Qualquer outro erro inesperado vira a mensagem genérica "Não foi possível aplicar a conciliação.",
     *   sem vazar detalhes internos (a causa fica só no log e como `cause` da exceção).
     */
    suspend fun aplicar(previa: PreviaConciliacao): Result<Unit> = try {
        val primeiro = previa.movimentos.firstOrNull()
        if (primeiro == null) {
            Result.success(Unit)
        } else if (previa.movimentos.any { it.empregoId != primeiro.empregoId || it.dataReferencia != primeiro.dataReferencia }) {
            Result.failure(FalhaDominio(TextoConciliacao.PREVIA_MISTURADA.texto()))
        } else {
            val empregoId = primeiro.empregoId
            val data = primeiro.dataReferencia
            val itens = previa.movimentos.map { MovimentoParaAplicar(it, ajusteDoMovimento(it)) }
            val gravados = repository.aplicarMovimentos(empregoId, data, itens) { existentes, novos ->
                // [existentes] já vem só com os movimentos ATIVOS (revertidoEm nulo) do repositório.
                validarContraODia(empregoId, data, existentes, novos)?.let {
                    throw FalhaDominio(it)
                }
            }
            Timber.i("evento=conciliacao_aplicada esperado=%d recebido=%d", previa.movimentos.size, gravados)
            Result.success(Unit)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: MovimentoConciliacaoDesconhecidoException) {
        // Movimento de versão futura no dia: nada foi gravado e a mensagem já é para o usuário.
        Timber.w("evento=conciliacao_aplicar_recusada esperado=movimentos_conhecidos recebido=enum_desconhecido")
        Result.failure(e.comoFalha())
    } catch (e: FalhaDominio) {
        if (e.texto.chave is TextoConciliacao) {
            // Recusa de regra (pendente, tolerância ou tipo x ajuste): a frase já é para o usuário e nada foi gravado.
            Timber.w("evento=conciliacao_aplicar_recusada motivo=%s", e.message)
            Result.failure(e)
        } else {
            // Falha de outra camada dentro da transação (C-88, PR 31b): é erro inesperado aqui, não recusa de regra.
            Timber.e(e, "evento=conciliacao_aplicar_falha esperado=%d", previa.movimentos.size)
            Result.failure(FalhaDominio(TextoConciliacao.APLICAR_FALHOU.texto(), e))
        }
    } catch (e: IllegalArgumentException) {
        // Invariante do modelo (por exemplo, minutos inválidos): passa adiante como sempre e nada foi gravado.
        Timber.w("evento=conciliacao_aplicar_recusada motivo=%s", e.message)
        Result.failure(e)
    } catch (e: Exception) {
        Timber.e(e, "evento=conciliacao_aplicar_falha esperado=%d", previa.movimentos.size)
        Result.failure(FalhaDominio(TextoConciliacao.APLICAR_FALHOU.texto(), e))
    }

    /**
     * Regras que dependem do estado do dia, usadas na prévia e (de novo) dentro da transação do aplicar.
     * [existentes] são só os movimentos NÃO revertidos; [novos] são os que ainda serão gravados.
     * Devolve o texto do erro ou nulo.
     */
    private suspend fun validarContraODia(
        empregoId: Long,
        data: LocalDate,
        existentes: List<ConciliacaoMovimento>,
        novos: List<ConciliacaoMovimento>
    ): TextoDominio? {
        // No máximo UMA tolerância revertida ativa por categoria no dia: -10 e -11 duplicariam o débito.
        val toleranciasNovas = novos.filter { it.tipo == TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA }
        for (nova in toleranciasNovas) {
            val jaExiste = existentes.any {
                it.tipo == TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA && it.categoria == nova.categoria
            }
            val outraNova = toleranciasNovas.any { it !== nova && it.categoria == nova.categoria }
            if (jaExiste || outraNova) {
                Timber.w(
                    "evento=conciliacao_recusada emprego=%d data=%s esperado(max)=1_tolerancia recebido=%d",
                    empregoId, data, toleranciasNovas.size + existentes.count { it.tipo == nova.tipo }
                )
                return TextoConciliacao.TOLERANCIA_JA_REVERTIDA.texto()
            }
        }

        val pedido = novos.filter { it.tipo.consomeRetido }.sumOf { it.minutos }
        if (pedido > 0) {
            val pendente = (contexto.resumoDoDia(empregoId, data).retidoMinutos -
                existentes.filter { it.tipo.consomeRetido }.sumOf { it.minutos }).coerceAtLeast(0)
            if (pedido > pendente) {
                Timber.w("evento=conciliacao_recusada emprego=%d data=%s esperado(max)=%d recebido=%d", empregoId, data, pendente, pedido)
                return TextoConciliacao.DECISAO_ACIMA_DO_PENDENTE.texto(pedido, pendente)
            }
        }
        return null
    }

    private fun chave(empregoId: Long, data: LocalDate, d: DecisaoConciliacao): String =
        ChaveConciliacao.montar(empregoId, data, d.categoria, d.tipo, d.competencia, d.minutos)

    private fun ajusteDoMovimento(m: ConciliacaoMovimento): AjusteSaldo? {
        val delta = m.tipo.deltaSaldo(m.minutos)
        if (delta == 0) return null
        return AjusteSaldo(
            empregoId = m.empregoId, data = m.dataReferencia, minutos = delta,
            tipo = TipoAjusteSaldo.CONCILIACAO_EXCEDENTE,
            justificativa = "Conciliação (${m.tipo.name.lowercase()}): ${m.justificativa}"
        )
    }
}
