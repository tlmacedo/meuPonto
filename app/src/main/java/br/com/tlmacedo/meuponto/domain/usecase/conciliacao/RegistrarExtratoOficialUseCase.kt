package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import javax.inject.Inject

/**
 * Valida e grava em lote os eventos do extrato oficial (espelho da empresa).
 *
 * Reimportar não duplica, por multiset: para cada assinatura (emprego, data, código, créditos, débitos e
 * status) grava só `max(0, ocorrências no lote − ocorrências já gravadas)`. Assim duas linhas idênticas
 * legítimas na mesma importação são mantidas, reimportar o mesmo arquivo não grava nada e importar um
 * arquivo parcial depois do total também não (senão o `oficialMin` da divergência dobraria).
 */
class RegistrarExtratoOficialUseCase @Inject constructor(
    private val repository: ConciliacaoRepository
) {
    /** Devolve a quantidade de eventos realmente gravados (duplicatas já existentes não contam). Lote vazio é sucesso com 0. Lote inválido não grava nada. */
    suspend operator fun invoke(eventos: List<ExtratoOficialEvento>): Result<Int> {
        eventos.forEachIndexed { i, e ->
            val erro = when {
                e.minutosCredito < 0 || e.minutosDebito < 0 ->
                    "Evento ${i + 1} do extrato: os minutos de crédito e débito não podem ser negativos."
                e.codigoEvento.isBlank() -> "Evento ${i + 1} do extrato: informe o código do evento."
                e.descricao.isBlank() -> "Evento ${i + 1} do extrato: informe a descrição do evento."
                else -> null
            }
            if (erro != null) {
                Timber.w("evento=extrato_rejeitado esperado=lote_valido recebido=indice_%d motivo=%s", i, erro)
                return Result.failure(IllegalArgumentException(erro))
            }
        }
        if (eventos.isEmpty()) return Result.success(0)
        return try {
            // Multiset: conta ocorrências por assinatura no lote e já gravadas e insere só a diferença
            // (lote − gravado, mínimo 0). Linhas idênticas legítimas do mesmo lote são mantidas.
            val gravadas = eventos.map { it.empregoId to it.data }.distinct()
                .flatMap { (emprego, data) -> repository.listarExtratoDoDia(emprego, data) }
                .groupingBy(::assinatura).eachCount()
            val ocupadas = mutableMapOf<List<Any?>, Int>()
            val novos = eventos.filter { e ->
                val chave = assinatura(e)
                val vistas = (ocupadas[chave] ?: 0) + 1
                ocupadas[chave] = vistas
                vistas > (gravadas[chave] ?: 0)
            }
            if (novos.isEmpty()) {
                Timber.i("evento=extrato_reimportado esperado=%d recebido=0 (todos ja existiam)", eventos.size)
                return Result.success(0)
            }
            val gravados = repository.inserirExtrato(novos)
            Timber.i("evento=extrato_registrado esperado=%d recebido=%d", eventos.size, gravados.size)
            Result.success(gravados.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "evento=extrato_falha esperado=%d recebido=erro", eventos.size)
            Result.failure(Exception("Não foi possível gravar o extrato oficial.", e))
        }
    }

    private fun assinatura(e: ExtratoOficialEvento): List<Any?> =
        listOf(e.empregoId, e.data, e.codigoEvento, e.minutosCredito, e.minutosDebito, e.statusOficial)
}
