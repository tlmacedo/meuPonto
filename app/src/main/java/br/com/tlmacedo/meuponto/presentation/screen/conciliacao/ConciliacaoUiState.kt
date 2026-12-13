package br.com.tlmacedo.meuponto.presentation.screen.conciliacao

import br.com.tlmacedo.meuponto.domain.model.CategoriaHora
import br.com.tlmacedo.meuponto.domain.model.ConciliacaoMovimento
import br.com.tlmacedo.meuponto.domain.model.ExtratoOficialEvento
import br.com.tlmacedo.meuponto.domain.model.TipoMovimentoConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DiaParaConciliar
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.DivergenciaDia
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.PreviaConciliacao
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.SimulacaoPagamento
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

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
 * aberto. Os estados de carga/vazio/erro da lista são [carregandoLista], [listaVazia] e [erroLista];
 * [mensagemErro] é só do dia aberto (e das ações), para que recarregar a lista nunca apague o erro do dia.
 */
data class ConciliacaoUiState(
    // Identidade do emprego ativo para a barra superior.
    val empregoNome: String? = null,
    val empregoLogo: String? = null,
    // Lista de dias do mês
    val mes: YearMonth = YearMonth.now(),
    val podeAvancarMes: Boolean = false,
    val carregandoLista: Boolean = true,
    val erroLista: String? = null,
    val dias: List<DiaParaConciliar> = emptyList(),
    // Dia aberto
    val diaSelecionado: LocalDate? = null,
    val carregandoDia: Boolean = false,
    val divergencia: DivergenciaDia? = null,
    // Falha ao calcular/reler a divergência do dia: com ela, [divergencia] é nula e a tela mostra o erro
    // (não o convite "registre o extrato"). Some quando o dia é carregado de novo com sucesso.
    val erroDivergencia: String? = null,
    val extratoRegistrado: List<ExtratoOficialEvento> = emptyList(),
    val movimentos: List<ConciliacaoMovimento> = emptyList(),
    val eventosForm: List<EventoExtratoForm> = emptyList(),
    val decisoesForm: List<DecisaoForm> = emptyList(),
    // Prévia vigente (simulação do que será gravado); nula = Aplicar fica recusado.
    val previa: PreviaConciliacao? = null,
    // Há operação de gravação em andamento (registrar, prévia, aplicar, reverter): bloqueia cliques repetidos.
    val ocupado: Boolean = false,
    val mensagemErro: String? = null,
    // Simulação de pagamento (estimativa; nunca grava): resultado, falha, salário digitado e contracheque.
    val simulacao: SimulacaoPagamento? = null,
    // Chave (dia, minutos PAGO, salário) para a qual [simulacao] foi calculada; ver [simulacaoVigente].
    val chaveDaSimulacao: ChaveSimulacao? = null,
    val erroSimulacao: String? = null,
    // Liga quando a simulação pediu o salário e fica ligada no dia (o campo não some ao digitar).
    val pedeSalario: Boolean = false,
    val salarioTexto: String = "",
    val contrachequeTexto: String = ""
) {
    /**
     * Qualquer ação que dependa do dia (registrar, prévia, aplicar, reverter, sugestão) fica recusada
     * enquanto há gravação em andamento OU o dia ainda está sendo carregado.
     */
    val bloqueado: Boolean
        get() = ocupado || carregandoDia

    /** Lista carregada, sem erro e sem nenhum dia que precise de atenção no mês. */
    val listaVazia: Boolean
        get() = diaSelecionado == null && !carregandoLista && dias.isEmpty() && erroLista == null

    /** Há minutos PAGO (ativos ou nas decisões) e, portanto, o bloco de simulação aparece. */
    val exibirSimulacao: Boolean
        get() = SIMULACAO_HABILITADA && diaSelecionado != null && !minutosPagosParaSimular().vazio

    /** A simulação só vale se foi calculada para a chave de AGORA; senão (recalculando) é como se não houvesse. */
    val simulacaoVigente: SimulacaoPagamento?
        get() = simulacao?.takeIf { chaveDaSimulacao == chaveSimulacao() }

    /**
     * Contracheque − simulação (extras + adicional noturno, cada um arredondado a centavos), só para
     * MOSTRAR a divergência. Nula sem simulação ou sem valor válido digitado. Nada grava a partir dela.
     */
    val diferencaContracheque: Double?
        get() {
            val sim = simulacaoVigente ?: return null
            val contracheque = ValorMonetario.analisar(contrachequeTexto, permitirZero = true) ?: return null
            return BigDecimal.valueOf(contracheque).subtract(sim.totalCentavos).setScale(2, RoundingMode.HALF_UP).toDouble()
        }

    /** Salário digitado que não é um valor válido (a simulação segue com o do cargo, se houver). */
    val salarioTextoInvalido: Boolean
        get() = salarioTexto.isNotBlank() && ValorMonetario.analisar(salarioTexto) == null

    /** Aplicar só é permitido com uma prévia vigente (e ainda não aplicada por inteiro). */
    val podeAplicar: Boolean
        get() = previa != null && previa.movimentos.isNotEmpty() && !previa.jaAplicado && !bloqueado

    /** Movimentos ainda ativos (não revertidos), os únicos que podem ser revertidos. */
    val movimentosAtivos: List<ConciliacaoMovimento>
        get() = movimentos.filter { it.revertidoEm == null }

    /**
     * Sugestão de decisão derivada da diferença (oficial − app) e do retido pendente; NÃO cria movimento,
     * só preenche o formulário quando o usuário aciona [ConciliacaoAction.UsarSugestao]. A CATEGORIA é
     * hipótese editável (a empresa não confirmou a regra por categoria): diferença positiva vira
     * RESTITUIDO em DIURNA (limitado ao pendente) e negativa vira TOLERANCIA_REVERTIDA em TOLERANCIA.
     * Só existe com extrato registrado (sem ele a diferença não significa nada) e some quando o dia já
     * tem restituição/tolerância revertida ativa, para não sugerir de novo o que já foi aplicado.
     */
    val sugestaoDecisao: DecisaoForm?
        get() {
            val div = divergencia ?: return null
            val dia = diaSelecionado ?: return null
            if (!podeSugerir) return null
            val diferenca = div.diferencaMin
            val justificativa = "Diferença entre o extrato oficial e o app em ${dia.format(FORMATO_DIA)}"
            return when {
                diferenca > 0 && div.retidoPendenteMin > 0 -> DecisaoForm(
                    categoria = CategoriaHora.DIURNA, tipo = TipoMovimentoConciliacao.RESTITUIDO,
                    minutos = TextoMinutos.formatar(minOf(diferenca, div.retidoPendenteMin)), justificativa = justificativa
                )
                diferenca < 0 -> DecisaoForm(
                    categoria = CategoriaHora.TOLERANCIA, tipo = TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA,
                    minutos = TextoMinutos.formatar(-diferenca), justificativa = justificativa
                )
                else -> null
            }
        }

    /**
     * A empresa creditou mais que o app, mas não há retido pendente para restituir: não existe sugestão, e a
     * tela explica por quê (em vez de sumir sem dizer nada). Fica ao usuário registrar uma decisão manual.
     */
    val semRetidoParaSugerir: Boolean
        get() {
            val div = divergencia ?: return false
            return podeSugerir && div.diferencaMin > 0 && div.retidoPendenteMin == 0
        }

    // Só com extrato registrado (sem ele a diferença não significa nada) e sem restituição/tolerância ativa.
    private val podeSugerir: Boolean
        get() = divergencia != null && diaSelecionado != null && extratoRegistrado.isNotEmpty() && movimentosAtivos.none {
            it.tipo == TipoMovimentoConciliacao.RESTITUIDO || it.tipo == TipoMovimentoConciliacao.TOLERANCIA_REVERTIDA
        }

    companion object {
        private val FORMATO_DIA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

        /** Texto fixo (sob o título "Simulação") para deixar claro que a regra por categoria é hipótese. */
        const val AVISO_PREVIA =
            "A regra por categoria é uma hipótese ainda não confirmada pela empresa. Nada é gravado até você confirmar."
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

    /** Copia a [ConciliacaoUiState.sugestaoDecisao] para as decisões do formulário (editável depois). */
    data object UsarSugestao : ConciliacaoAction

    // Reversão
    data class ReverterMovimento(val movimentoId: Long, val justificativa: String) : ConciliacaoAction

    // Simulação de pagamento: salário opcional para simular e valor do contracheque (só informativo)
    data class AlterarSalarioSimulacao(val texto: String) : ConciliacaoAction
    data class AlterarContracheque(val texto: String) : ConciliacaoAction

    /** Limpa o erro do dia/ações; o erro da lista some ao recarregar. */
    data object LimparErro : ConciliacaoAction
}

/** Zera tudo o que é do dia aberto (e da simulação), deixando-o sem dia selecionado ou pronto para carregar. */
internal fun ConciliacaoUiState.limparDia(selecionado: LocalDate? = null, carregando: Boolean = false) = copy(
    diaSelecionado = selecionado, carregandoDia = carregando, divergencia = null, erroDivergencia = null,
    extratoRegistrado = emptyList(), movimentos = emptyList(), eventosForm = emptyList(), decisoesForm = emptyList(),
    previa = null, ocupado = false, mensagemErro = null,
    simulacao = null, chaveDaSimulacao = null, erroSimulacao = null, pedeSalario = false, salarioTexto = "", contrachequeTexto = ""
)

/** Eventos de uma vez só (snackbar), no padrão das demais telas. */
sealed interface ConciliacaoEvent {
    data class MostrarMensagem(val mensagem: String) : ConciliacaoEvent
}

/** Conversão do texto `HH:mm` (aceita sinal `-` quando permitido) em minutos; nulo se inválido. */
internal object TextoMinutos {
    private val padrao = Regex("""^(-)?(\d{1,3}):([0-5]\d)$""")

    /**
     * Teto de digitação de crédito/débito por evento do extrato: 24:00 (um dia). Protege de erro de
     * digitação; o SALDO oficial, que acumula, pode passar disso e não tem teto.
     */
    const val TETO_EVENTO_MIN = 24 * 60

    /** Minutos (não negativos) em `HH:mm`. */
    // Locale.ROOT: com o idioma do aparelho em árabe/persa o formato padrão sairia com dígitos não latinos.
    fun formatar(minutos: Int): String = String.format(Locale.ROOT, "%02d:%02d", minutos / 60, minutos % 60)

    fun analisar(texto: String, permitirNegativo: Boolean = false): Int? {
        val m = padrao.matchEntire(texto.trim()) ?: return null
        val negativo = m.groupValues[1].isNotEmpty()
        if (negativo && !permitirNegativo) return null
        val total = m.groupValues[2].toInt() * 60 + m.groupValues[3].toInt()
        return if (negativo) -total else total
    }
}
