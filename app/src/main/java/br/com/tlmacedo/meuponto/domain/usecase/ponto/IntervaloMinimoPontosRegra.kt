package br.com.tlmacedo.meuponto.domain.usecase.ponto

import kotlinx.coroutines.sync.Mutex
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.proximoPontoDescricao
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Aviso curto dos canais sem tela de registro (widget e registro rápido). */
const val MENSAGEM_INTERVALO_MINIMO = "Ponto não registrado: já existe um a menos de 5 minutos."

/** Ponto já gravado que impede o novo horário. */
data class ConflitoIntervalo(val ponto: Ponto, val descricao: String, val minutos: Long)

/**
 * C-61: um ponto não pode ficar a menos de [MINUTOS_MINIMOS] de outro do mesmo emprego.
 *
 * Regra única para todo caminho que grava ponto (tela, comprovante, widget, relógio,
 * localização, edição e restauração da lixeira). Só a importação fica de fora: são dados históricos.
 */
object IntervaloMinimoPontosRegra {

    const val MINUTOS_MINIMOS = 5L

    /** Conferir e gravar precisam ser um passo só: dois toques juntos não podem passar os dois. */
    val gravacao = Mutex()

    /** Compara data e hora reais, sem segundos; havendo vários, devolve o mais próximo. */
    fun conflito(
        novaDataHora: LocalDateTime,
        vizinhos: List<Ponto>,
        ignorarPontoId: Long? = null
    ): ConflitoIntervalo? {
        val novo = novaDataHora.truncatedTo(ChronoUnit.MINUTES)
        fun distancia(ponto: Ponto) =
            abs(ChronoUnit.MINUTES.between(ponto.dataHora.truncatedTo(ChronoUnit.MINUTES), novo))

        val maisProximo = vizinhos
            .filter { it.id != ignorarPontoId && distancia(it) < MINUTOS_MINIMOS }
            .minByOrNull { distancia(it) }
            ?: return null

        val posicaoNoDia = vizinhos.count {
            it.data == maisProximo.data && it.dataHora.isBefore(maisProximo.dataHora)
        }
        return ConflitoIntervalo(maisProximo, proximoPontoDescricao(posicaoNoDia), distancia(maisProximo))
    }

    /**
     * Busca da competência da véspera à do dia seguinte: um ponto de "dia seguinte"
     * tem a data real um dia depois da competência.
     */
    suspend fun buscarConflito(
        repository: PontoRepository,
        empregoId: Long,
        novaDataHora: LocalDateTime,
        ignorarPontoId: Long? = null
    ): ConflitoIntervalo? {
        val dia = novaDataHora.toLocalDate()
        val vizinhos = repository.buscarPorEmpregoEPeriodo(empregoId, dia.minusDays(1), dia.plusDays(1))
        return conflito(novaDataHora, vizinhos, ignorarPontoId)
    }
}
