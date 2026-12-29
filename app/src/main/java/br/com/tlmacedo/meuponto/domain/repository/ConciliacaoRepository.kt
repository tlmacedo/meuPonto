package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.TipoAjusteSaldo
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.TextoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.exigir
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Movimento a gravar junto com o ajuste de saldo dele (se houver).
 *
 * Regra tipo x ajuste (validada aqui, valendo para o repositório real e para os fakes): o ajuste existe
 * se, e somente se, o tipo gera variação de saldo diferente de zero
 * ([br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao.deltaSaldo]); quando existe, é do tipo
 * CONCILIACAO_EXCEDENTE e seus minutos são exatamente essa variação. A recusa é uma
 * [br.com.tlmacedo.meuponto.domain.texto.FalhaDominio] com a frase para a pessoa.
 */
data class MovimentoParaAplicar(val movimento: ConciliacaoMovimento, val ajuste: AjusteSaldo?) {
    init {
        val delta = movimento.tipo.deltaSaldo(movimento.minutos)
        exigir((ajuste != null) == (delta != 0)) {
            val chave = if (delta != 0) TextoConciliacao.MOVIMENTO_EXIGE_AJUSTE else TextoConciliacao.MOVIMENTO_NAO_ADMITE_AJUSTE
            chave.texto(movimento.tipo.name)
        }
        if (ajuste != null) {
            exigir(ajuste.tipo == TipoAjusteSaldo.CONCILIACAO_EXCEDENTE && ajuste.minutos == delta) {
                TextoConciliacao.AJUSTE_DO_MOVIMENTO_INVALIDO.texto(movimento.tipo.name, delta)
            }
        }
    }
}

/** Resultado de [ConciliacaoRepository.reverterMovimento]. */
enum class ResultadoReversao {
    /** Reverteu e gravou o ajuste inverso. */
    REVERTIDO,

    /** Reverteu sem ajuste inverso: o movimento não tinha ajuste ou o ajuste original já não existe. */
    REVERTIDO_SEM_AJUSTE,

    /** Nada foi alterado: o movimento já estava revertido (reversão repetida ou corrida). */
    JA_REVERTIDO,

    /** Nada foi alterado: o movimento não existe. */
    NAO_ENCONTRADO
}

/** Acesso ao extrato oficial importado e aos movimentos de conciliação de excedentes. */
interface ConciliacaoRepository {
    /**
     * Movimentos do dia (inclusive os revertidos, para histórico) para decidir pendente e idempotência.
     * Estrito: se algum movimento ATIVO tiver categoria/tipo desconhecido (backup de versão futura) lança
     * [br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException]; linhas já
     * revertidas com enum desconhecido são ignoradas, pois não influenciam pendente nem idempotência.
     */
    suspend fun listarMovimentosDoDia(empregoId: Long, data: LocalDate): List<ConciliacaoMovimento>

    /** Limites inclusivos. Tolerante (para UI/histórico): pula e registra movimentos com enum desconhecido. */
    suspend fun listarMovimentosPorPeriodo(empregoId: Long, inicio: LocalDate, fim: LocalDate): List<ConciliacaoMovimento>

    /**
     * Insere o lote e devolve os eventos já com os ids gerados, na MESMA ordem do lote (o i-ésimo devolvido
     * corresponde ao i-ésimo evento recebido).
     */
    suspend fun inserirExtrato(eventos: List<ExtratoOficialEvento>): List<ExtratoOficialEvento>
    suspend fun listarExtratoDoDia(empregoId: Long, data: LocalDate): List<ExtratoOficialEvento>

    /** Há movimento de conciliação NÃO revertido que referencia este ajuste de saldo (independe dos enums). */
    suspend fun existeMovimentoAtivoDoAjuste(ajusteId: Long): Boolean

    /**
     * Aplica um lote de movimentos do dia numa ÚNICA transação, com revalidação no momento da gravação.
     *
     * Dentro da transação: lê os movimentos atuais do dia, descarta os itens cuja chave já existe
     * (idempotência) e os repetidos no próprio lote (mesma chave) e chama [validar] com os movimentos
     * ATIVOS (não revertidos) existentes e os novos. Se [validar] lançar exceção (por exemplo
     * FalhaDominio com a frase da recusa) a transação é desfeita e nada é gravado. Só então grava ajuste +
     * movimento de cada item novo (a auditoria do ajuste é gravada na mesma transação). Como leitura,
     * validação e escrita ocorrem na mesma transação, uma edição de ponto ou outra aplicação concorrente
     * não consegue fazer a soma passar do pendente. Uma falha em qualquer item desfaz todos. Devolve quantos
     * movimentos foram realmente gravados.
     */
    suspend fun aplicarMovimentos(
        empregoId: Long,
        data: LocalDate,
        itens: List<MovimentoParaAplicar>,
        validar: suspend (existentes: List<ConciliacaoMovimento>, novos: List<ConciliacaoMovimento>) -> Unit
    ): Int

    /**
     * Reverte o movimento de forma atômica. Dentro da MESMA transação: lê o movimento, confere que não
     * está revertido, lê o ajuste original, grava o ajuste inverso montado por [montarInverso] (se o
     * movimento tinha ajuste e ele ainda existe), carimba [revertidoEm] e libera a chave de idempotência
     * renomeando-a para `<chave>#rev<id>` (histórico preservado; a decisão pode ser reaplicada depois).
     * Ler o original dentro da transação evita inverso duplicado ou calculado sobre dado velho numa corrida.
     */
    suspend fun reverterMovimento(
        id: Long,
        revertidoEm: LocalDateTime,
        montarInverso: (original: AjusteSaldo) -> AjusteSaldo
    ): ResultadoReversao
}
