package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DiaParaConciliar
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DivergenciaDia
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.PreviaConciliacao
import java.time.LocalDate
import java.time.YearMonth

/**
 * Linha editável do extrato oficial. Os campos de tempo são TEXTO no formato `HH:mm` (vazio = zero;
 * o saldo oficial, opcional, aceita sinal `-`). A ViewModel converte e valida ao registrar.
 * [id] é local da tela (a ViewModel o define ao adicionar); não vai ao banco.
 */
data class EventoExtratoForm(
    val id: Long = 0,
    val codigo: String = "",
    val descricao: String = "",
    val credito: String = "",
    val debito: String = "",
    val saldoOficial: String = "",
    val status: String = "OK"
)

/**
 * Linha editável de decisão sobre o excedente retido. [minutos] é texto `HH:mm`; [competencia] vazia
 * vira nula (ex.: "2026-10" para pagamento em folha de outro mês). [id] é local da tela.
 */
data class DecisaoForm(
    val id: Long = 0,
    val categoria: CategoriaHora = CategoriaHora.DIURNA,
    val tipo: TipoMovimentoConciliacao = TipoMovimentoConciliacao.RESTITUIDO,
    val minutos: String = "",
    val competencia: String = "",
    val justificativa: String = ""
)

/**
 * Estado da tela de conciliação. Duas visões: a lista de dias do mês ([diaSelecionado] nulo) e o dia
 * aberto. Os estados de carga/vazio/erro da lista são [carregandoLista], [listaVazia] e [mensagemErro].
 */
data class ConciliacaoUiState(
    // Identidade do emprego ativo para a barra superior.
    val empregoNome: String? = null,
    val empregoLogo: String? = null,
    // Lista de dias do mês
    val mes: YearMonth = YearMonth.now(),
    val podeAvancarMes: Boolean = false,
    val carregandoLista: Boolean = true,
    val dias: List<DiaParaConciliar> = emptyList(),
    // Dia aberto
    val diaSelecionado: LocalDate? = null,
    val carregandoDia: Boolean = false,
    val divergencia: DivergenciaDia? = null,
    val extratoRegistrado: List<ExtratoOficialEvento> = emptyList(),
    val movimentos: List<ConciliacaoMovimento> = emptyList(),
    val eventosForm: List<EventoExtratoForm> = emptyList(),
    val decisoesForm: List<DecisaoForm> = emptyList(),
    // Prévia vigente (simulação do que será gravado); nula = Aplicar fica recusado.
    val previa: PreviaConciliacao? = null,
    // Há operação de gravação em andamento (registrar, prévia, aplicar, reverter): bloqueia cliques repetidos.
    val ocupado: Boolean = false,
    val mensagemErro: String? = null
) {
    /** Lista carregada, sem erro e sem nenhum dia que precise de atenção no mês. */
    val listaVazia: Boolean
        get() = diaSelecionado == null && !carregandoLista && dias.isEmpty() && mensagemErro == null

    /** Aplicar só é permitido com uma prévia vigente (e ainda não aplicada por inteiro). */
    val podeAplicar: Boolean
        get() = previa != null && previa.movimentos.isNotEmpty() && !previa.jaAplicado && !ocupado

    /** Movimentos ainda ativos (não revertidos), os únicos que podem ser revertidos. */
    val movimentosAtivos: List<ConciliacaoMovimento>
        get() = movimentos.filter { it.revertidoEm == null }

    companion object {
        /** Texto fixo para a tela deixar claro que a prévia e a regra por categoria são hipótese. */
        const val AVISO_PREVIA =
            "Simulação: nada é gravado até você confirmar. O resultado depende da regra da sua versão de jornada e do que a empresa considerou."
    }
}

sealed interface ConciliacaoAction {
    // Lista
    data object MesAnterior : ConciliacaoAction
    data object MesProximo : ConciliacaoAction
    data object Recarregar : ConciliacaoAction
    data class AbrirDia(val data: LocalDate) : ConciliacaoAction
    data object VoltarParaLista : ConciliacaoAction

    // Extrato do dia
    data class AdicionarEvento(val evento: EventoExtratoForm = EventoExtratoForm()) : ConciliacaoAction
    data class EditarEvento(val evento: EventoExtratoForm) : ConciliacaoAction
    data class RemoverEvento(val id: Long) : ConciliacaoAction
    data object RegistrarExtrato : ConciliacaoAction

    // Decisões, prévia e aplicação
    data class AdicionarDecisao(val decisao: DecisaoForm = DecisaoForm()) : ConciliacaoAction
    data class EditarDecisao(val decisao: DecisaoForm) : ConciliacaoAction
    data class RemoverDecisao(val id: Long) : ConciliacaoAction
    data object GerarPrevia : ConciliacaoAction
    data object DescartarPrevia : ConciliacaoAction
    data object Aplicar : ConciliacaoAction

    // Reversão
    data class ReverterMovimento(val movimentoId: Long, val justificativa: String) : ConciliacaoAction

    data object LimparErro : ConciliacaoAction
}

/** Eventos de uma vez só (snackbar), no padrão das demais telas. */
sealed interface ConciliacaoEvent {
    data class MostrarMensagem(val mensagem: String) : ConciliacaoEvent
}

/** Conversão do texto `HH:mm` (aceita sinal `-` quando permitido) em minutos; nulo se inválido. */
internal object TextoMinutos {
    private val padrao = Regex("""^(-)?(\d{1,3}):([0-5]\d)$""")

    fun analisar(texto: String, permitirNegativo: Boolean = false): Int? {
        val m = padrao.matchEntire(texto.trim()) ?: return null
        val negativo = m.groupValues[1].isNotEmpty()
        if (negativo && !permitirNegativo) return null
        val total = m.groupValues[2].toInt() * 60 + m.groupValues[3].toInt()
        return if (negativo) -total else total
    }
}
