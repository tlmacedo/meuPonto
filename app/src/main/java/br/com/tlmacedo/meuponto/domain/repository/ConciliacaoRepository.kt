package br.com.tlmacedo.meuponto.domain.repository

import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import java.time.LocalDate
import java.time.LocalDateTime

/** Movimento a gravar junto com o ajuste de saldo dele (se houver). */
data class MovimentoParaAplicar(val movimento: ConciliacaoMovimento, val ajuste: AjusteSaldo?)

/** Acesso ao extrato oficial importado e aos movimentos de conciliação de excedentes. */
interface ConciliacaoRepository {
    /** Grava o movimento; devolve false (sem alterar nada) se a chave de idempotência já existia. */
    suspend fun inserirMovimentoIdempotente(movimento: ConciliacaoMovimento): Boolean
    /**
     * Movimentos do dia para decidir pendente e idempotência. Estrito: se algum tiver categoria/tipo
     * desconhecido (backup de versão futura) lança [br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException].
     */
    suspend fun listarMovimentosDoDia(empregoId: Long, data: LocalDate): List<ConciliacaoMovimento>
    /** Limites inclusivos. Tolerante (para UI/histórico): pula e registra movimentos com enum desconhecido. */
    suspend fun listarMovimentosPorPeriodo(empregoId: Long, inicio: LocalDate, fim: LocalDate): List<ConciliacaoMovimento>
    /** Soma de minutos dos movimentos não revertidos do dia na categoria. */
    suspend fun somarNaoRevertidos(empregoId: Long, data: LocalDate, categoria: CategoriaHora): Int
    suspend fun carimbarRevertido(id: Long, revertidoEm: LocalDateTime)
    /** Insere o lote e devolve os eventos já com os ids gerados. */
    suspend fun inserirExtrato(eventos: List<ExtratoOficialEvento>): List<ExtratoOficialEvento>
    suspend fun listarExtratoDoDia(empregoId: Long, data: LocalDate): List<ExtratoOficialEvento>

    /** Estrito como [listarMovimentosDoDia]: movimento de versão futura lança a exceção em vez de virar "não encontrado". */
    suspend fun buscarMovimentoPorId(id: Long): ConciliacaoMovimento?

    /** Há movimento de conciliação NÃO revertido que referencia este ajuste de saldo (independe dos enums). */
    suspend fun existeMovimentoAtivoDoAjuste(ajusteId: Long): Boolean

    /**
     * Aplica um movimento e, se houver, o ajuste de saldo dele, de forma atômica (uma transação).
     *
     * Se a chave de idempotência do movimento já existe, não grava nada (nem o ajuste) e devolve false.
     * Caso contrário grava o ajuste, depois o movimento já com o `ajusteSaldoId`, e devolve true.
     * Uma falha no meio desfaz tudo: nunca fica ajuste sem movimento.
     */
    suspend fun aplicarMovimento(movimento: ConciliacaoMovimento, ajuste: AjusteSaldo?): Boolean

    /**
     * Aplica um lote de movimentos do dia numa ÚNICA transação, com revalidação no momento da gravação.
     *
     * Dentro da transação: lê os movimentos atuais do dia, descarta os itens cuja chave já existe
     * (idempotência) e chama [validar] com os existentes e os novos. Se [validar] lançar exceção (por
     * exemplo IllegalArgumentException em pt-BR) a transação é desfeita e nada é gravado. Só então grava
     * ajuste + movimento de cada item novo. Como leitura, validação e escrita ocorrem na mesma transação,
     * uma edição de ponto ou outra aplicação concorrente não consegue fazer a soma passar do pendente.
     * Devolve quantos movimentos foram realmente gravados.
     */
    suspend fun aplicarMovimentos(
        empregoId: Long,
        data: LocalDate,
        itens: List<MovimentoParaAplicar>,
        validar: suspend (existentes: List<ConciliacaoMovimento>, novos: List<ConciliacaoMovimento>) -> Unit
    ): Int

    /**
     * Reverte o movimento de forma atômica: grava o ajuste inverso (se houver), carimba [revertidoEm] e
     * libera a chave de idempotência renomeando-a para `<chave>#rev<id>` (o histórico é preservado, mas
     * a mesma decisão pode ser reaplicada depois). Devolve false, sem alterar nada, se já estava revertido.
     */
    suspend fun reverterMovimento(id: Long, revertidoEm: LocalDateTime, ajusteInverso: AjusteSaldo?): Boolean
}
