// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/home/HomeUiState.kt
package br.com.tlmacedo.meuponto.presentation.screen.home

import android.net.Uri
import br.com.tlmacedo.meuponto.domain.extensions.isAtestadoOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isDayOffOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isDescansoOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isFaltaInjustificadaOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isFaltaJustificadaOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isFeriadoOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isFeriasOrFalse
import br.com.tlmacedo.meuponto.domain.extensions.isFolgaOrFalse
import br.com.tlmacedo.meuponto.domain.mapper.toIntervalosPonto
import br.com.tlmacedo.meuponto.domain.model.AjusteSaldo
import br.com.tlmacedo.meuponto.domain.model.BancoHoras
import br.com.tlmacedo.meuponto.domain.model.CicloBancoHoras
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoEmprego
import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.FechamentoPeriodo
import br.com.tlmacedo.meuponto.domain.model.FotoOrigem
import br.com.tlmacedo.meuponto.domain.model.HorarioDiaSemana
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada
import br.com.tlmacedo.meuponto.domain.model.IntervaloPonto
import br.com.tlmacedo.meuponto.domain.model.PendenciaDia
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.SincronizacaoStatus
import br.com.tlmacedo.meuponto.domain.model.StatusDiaPonto
import br.com.tlmacedo.meuponto.domain.model.TipoNsr
import br.com.tlmacedo.meuponto.domain.model.TipoPonto
import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.feriado.Feriado
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.FeriasCountdown
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.MetadataFerias
import br.com.tlmacedo.meuponto.domain.usecase.ponto.CalculoResumoVisualDiaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.PrevisaoPontos
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ProximoPonto
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import br.com.tlmacedo.meuponto.presentation.components.EstiloResumoDia
import br.com.tlmacedo.meuponto.presentation.components.EstiloVisualizacaoTurno
import br.com.tlmacedo.meuponto.util.DateFormatters
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Estados possíveis do ciclo de banco de horas.
 *
 * @author Thiago
 * @since 6.2.0
 */
sealed class EstadoCiclo {
    /** Banco de horas não habilitado ou sem configuração */
    data object Nenhum : EstadoCiclo()

    /** Ciclo em andamento normal */
    data class EmAndamento(
        val ciclo: CicloBancoHoras,
        val diasRestantes: Int
    ) : EstadoCiclo()

    /** Ciclo próximo do fim (alerta) */
    data class ProximoDoFim(
        val ciclo: CicloBancoHoras,
        val diasRestantes: Int
    ) : EstadoCiclo() {
        val mensagem: String
            get() = when (diasRestantes) {
                0 -> "Ciclo encerra hoje"
                1 -> "Ciclo encerra amanhã"
                else -> "Ciclo encerra em $diasRestantes dias"
            }
    }

    /** Ciclo pendente de fechamento */
    data class Pendente(
        val ciclo: CicloBancoHoras,
        val diasAposVencimento: Int
    ) : EstadoCiclo() {
        val mensagem: String
            get() = when (diasAposVencimento) {
                1 -> "Ciclo encerrou ontem"
                else -> "Ciclo encerrou há $diasAposVencimento dias"
            }
    }
}

/**
 * Estado do modal de edição de ponto.
 *
 * @author Thiago
 * @since 7.2.0
 */
data class EdicaoModalState(
    val ponto: Ponto,
    val indicePonto: Int = 0,
    val isSaving: Boolean = false,
    val fotoUri: Uri? = null,
    val fotoPathAbsoluto: String? = null,
    val fotoOrigem: FotoOrigem = FotoOrigem.NENHUMA,
    val fotoRemovida: Boolean = false,
    val isProcessingOcr: Boolean = false,
    val ocrSucesso: Boolean = false
) {
    /** Determina o tipo do ponto baseado no índice (ímpar = entrada, par = saída) */
    val tipoPonto: TipoPonto
        get() = TipoPonto.getTipoPorIndice(indicePonto)

    val tipoDescricao: String
        get() = tipoPonto.descricao
}

/**
 * Estado do modal de exclusão de ponto.
 *
 * @author Thiago
 * @since 7.2.0
 */
data class ExclusaoModalState(
    val ponto: Ponto,
    val indicePonto: Int = 0,
    val isDeleting: Boolean = false
) {
    val tipoPonto: TipoPonto
        get() = TipoPonto.getTipoPorIndice(indicePonto)

    val tipoDescricao: String
        get() = tipoPonto.descricao
}

/**
 * Estado do modal de visualização de localização.
 *
 * @author Thiago
 * @since 7.2.0
 */
data class LocalizacaoModalState(
    val ponto: Ponto,
    val indicePonto: Int = 0
) {
    val tipoPonto: TipoPonto
        get() = TipoPonto.getTipoPorIndice(indicePonto)

    val tipoDescricao: String
        get() = tipoPonto.descricao
}

/**
 * Estado do modal de visualização de foto.
 *
 * @author Thiago
 * @since 7.2.0
 */
data class FotoModalState(
    val ponto: Ponto,
    val indicePonto: Int = 0,
    val fotoPath: String? = null
) {
    val tipoPonto: TipoPonto
        get() = TipoPonto.getTipoPorIndice(indicePonto)

    val tipoDescricao: String
        get() = tipoPonto.descricao
}

/**
 * Estado do modal de registro de ponto (Unificado).
 *
 * @author Thiago
 * @since 12.0.0
 */
data class RegistrarPontoModalState(
    val dataHora: LocalDateTime,
    val dataCompetencia: LocalDate = dataHora.toLocalDate(),
    val nsr: String = "",
    val observacao: String = "",
    val fotoUri: Uri? = null,
    val fotoOrigem: FotoOrigem = FotoOrigem.NENHUMA,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val endereco: String? = null,
    val isSaving: Boolean = false,
    val isCapturingLocation: Boolean = false,
    val isProcessingOcr: Boolean = false,
    val ocrSucesso: Boolean = false,
    val ocrFalhou: Boolean = false,
    val confianca: Float = 0f,
    val nsrAutoFilled: Boolean = false,
    val horaAutoFilled: Boolean = false,
    val dataAutoFilled: Boolean = false,
    val showTimePicker: Boolean = false,
    val isObservacaoObrigatoria: Boolean = false,
    val erroLocalizacao: String? = null
) {
    val horaFormatada: String
        get() = dataHora.format(DateFormatters.HORA)

    val dataFormatada: String
        get() = dataHora.format(DateFormatters.DATA)

    val isDiaSeguinte: Boolean
        get() = dataHora.toLocalDate().isAfter(dataCompetencia)
}

/**
 * Estado da tela Home.
 *
 * @author Thiago
 * @since 2.0.0
 * @updated 4.0.0 - Adicionado suporte a ausências (férias, folga, falta, atestado)
 * @updated 6.0.0 - Adicionado campo motivoExclusao para auditoria obrigatória
 * @updated 6.2.0 - Adicionado suporte a ciclos de banco de horas
 * @updated 6.4.0 - Adicionado fechamentoCicloAnterior para exibir marco de início de ciclo
 * @updated 7.2.0 - Substituída edição inline por modais
 */
data class HomeUiState(
    val dataSelecionada: LocalDate = LocalDate.now(),
    val horaAtual: LocalTime = LocalTime.now(),
    val pontosHoje: List<Ponto> = emptyList(),
    val ajustesSaldoDoDia: List<AjusteSaldo> = emptyList(),
    /** Key do item da lista do dia a destacar após navegar via resultado de busca. */
    val itemKeyParaDestacar: String? = null,
    // Formulário de criação de novo ajuste de saldo a partir do Resumo do Dia
    val mostrarDialogNovoAjusteSaldo: Boolean = false,
    val novoAjusteIsCredito: Boolean = true,
    val novoAjusteHoras: Int = 0,
    val novoAjusteMinutos: Int = 0,
    val novoAjusteJustificativa: String = "",
    val novoAjusteErro: String? = null,
    val novoAjusteSalvando: Boolean = false,
    val resumoDia: ResumoDia = ResumoDia(data = LocalDate.now()),
    val bancoHoras: BancoHoras = BancoHoras(),
    /**
     * Saldo do banco dentro do ciclo atual até a véspera da data selecionada.
     *
     * Usado para banco visual em dia atual com turno aberto:
     * banco visual = ciclo até ontem + saldo visual de hoje.
     */
    val bancoHorasDiaAnteriorMinutos: Int? = null,
    val proximoTipo: ProximoPonto = ProximoPonto(
        isEntrada = true,
        descricao = "Entrada",
        indice = 0
    ),
    val empregoAtivo: Emprego? = null,
    /** Apelido (ou nome) do usuário logado, usado no texto de "Compartilhar o dia". */
    val nomeUsuarioLogado: String? = null,
    val empregosDisponiveis: List<Emprego> = emptyList(),
    val versaoJornadaAtual: VersaoJornada? = null,
    val configuracaoEmprego: ConfiguracaoEmprego? = null,
    // Feriados
    val feriadosDoDia: List<Feriado> = emptyList(),
    // Ausências
    val ausenciaDoDia: Ausencia? = null,
    val metadataFerias: MetadataFerias? = null,
    val feriasCountdown: FeriasCountdown? = null,
    val resumoDiaCompleto: ResumoDiaCompleto? = null,
    val ausenciasDoDia: List<Ausencia> = emptyList(),
    val ausenciaParaVisualizarAnexo: Ausencia? = null,
    val ausenciaAnexoPathResolvido: String? = null,
    val ausenciaParaAdicionarImagem: Ausencia? = null,
    val ausenciaParaRemoverImagem: Ausencia? = null,
    val ausenciaParaExcluir: Ausencia? = null,
    /** Quantos documentos a férias a excluir tem (para a confirmação avisar). */
    val documentosDaAusenciaParaExcluir: Int = 0,
    /** Quantidade de documentos por férias do dia (id da ausência -> contagem). */
    val contagemDocumentosFerias: Map<Long, Int> = emptyMap(),
    /** Férias cuja janela de documentos está aberta. */
    val ausenciaComDocumentosAbertos: Ausencia? = null,

    // Loading e dialogs
    val isLoading: Boolean = false,

    /**
     * Indica que os valores do resumo do dia ainda estão sendo calculados.
     *
     * Usado para evitar mostrar 00h 00min enquanto o valor real ainda não foi
     * carregado/recalculado.
     */
    val isResumoDiaCalculando: Boolean = false,

    /**
     * Indica que o saldo do banco de horas ainda está sendo calculado.
     *
     * Enquanto true, a UI deve mostrar --h --min no campo de banco.
     */
    val isBancoHorasCalculando: Boolean = false,

    val isLoadingEmpregos: Boolean = false,
    val showTimePickerDialog: Boolean = false,
    val showEmpregoSelector: Boolean = false,
    val showEmpregoMenu: Boolean = false,
    val showDatePicker: Boolean = false,
    val cameraUri: Uri? = null,
    val showCameraCapture: Boolean = false,
    val showFotoSourceDialog: Boolean = false,
    val erro: String? = null,
    val estiloResumoDia: EstiloResumoDia = EstiloResumoDia.EXPANDIDO,
    val manterResumoBotaoRegistroFixos: Boolean = true,
    val estiloVisualizacaoTurno: String = EstiloVisualizacaoTurno.TIMELINE.key,
    // Ciclo de banco de horas
    val estadoCiclo: EstadoCiclo = EstadoCiclo.Nenhum,
    val showFechamentoCicloDialog: Boolean = false,
    // Fechamento de ciclo anterior (para exibir marco de início de novo ciclo)
    val fechamentoCicloAnterior: FechamentoPeriodo? = null,
    // ════════════════════════════════════════════════════════════════════
    // MODAIS DE PONTO (Nova implementação 7.2.0)
    // ════════════════════════════════════════════════════════════════════
    val edicaoModal: EdicaoModalState? = null,
    val exclusaoModal: ExclusaoModalState? = null,
    val localizacaoModal: LocalizacaoModalState? = null,
    val fotoModal: FotoModalState? = null,
    // NOVO MODAL DE REGISTRO
    val registrarPontoModal: RegistrarPontoModalState? = null,
    // PREVISÃO DE PRÓXIMOS PONTOS
    val previsaoPontos: PrevisaoPontos? = null,
    // STATUS DE SINCRONIZAÇÃO COM NUVEM
    val sincronizacaoStatus: SincronizacaoStatus = SincronizacaoStatus.Desconhecido,
    // INCONSISTÊNCIAS DO DIA ATUAL (apenas BLOQUEADO ou PENDENTE_JUSTIFICATIVA)
    val inconsistenciaHoje: PendenciaDia? = null,
    // Controle de exibição do popup de inconsistência na sessão atual
    val inconsistenciaPopupDismissed: Boolean = false,
    // TODAS AS PENDÊNCIAS DO DIA SELECIONADO
    val pendenciaDiaSelecionado: PendenciaDia? = null,
    // PENDÊNCIAS DE OUTROS DIAS NO PERÍODO ATUAL
    val pendenciasGerais: List<PendenciaDia> = emptyList()
) {


    private fun String.compactarDiaSemana(): String = this
        .replace("segunda-feira", "segunda")
        .replace("terça-feira", "terça")
        .replace("terca-feira", "terça")
        .replace("quarta-feira", "quarta")
        .replace("quinta-feira", "quinta")
        .replace("sexta-feira", "sexta")
        .replace("sábado", "sábado")
        .replace("sabado", "sábado")
        .replace("domingo", "domingo")
        .replace("Segunda-feira", "Segunda")
        .replace("Terça-feira", "Terça")
        .replace("Terca-feira", "Terça")
        .replace("Quarta-feira", "Quarta")
        .replace("Quinta-feira", "Quinta")
        .replace("Sexta-feira", "Sexta")
        .replace("Sábado", "Sábado")
        .replace("Sabado", "Sábado")
        .replace("Domingo", "Domingo")

    val deveExibirPopupInconsistencia: Boolean
        get() = inconsistenciaHoje != null &&
                !inconsistenciaPopupDismissed &&
                (inconsistenciaHoje.status == StatusDiaPonto.BLOQUEADO ||
                        inconsistenciaHoje.status == StatusDiaPonto.PENDENTE_JUSTIFICATIVA)
    companion object {
        private val localeBR = Locale.forLanguageTag("pt-BR")
        internal val formatterDiaSemana = DateTimeFormatter.ofPattern("EEEE", localeBR)
        internal val formatterDiaSemanaAbrev = DateTimeFormatter.ofPattern("EEE", localeBR)
        internal val formatterDataCompleta = DateFormatters.DATA_COMPLETA
        internal val formatterDataCurta = DateFormatters.DATA
    }

    val isHoje: Boolean
        get() = dataSelecionada == LocalDate.now()

    val isOntem: Boolean
        get() = dataSelecionada == LocalDate.now().minusDays(1)

    val isAmanha: Boolean
        get() = dataSelecionada == LocalDate.now().plusDays(1)

    val isFuturo: Boolean
        get() = dataSelecionada.isAfter(LocalDate.now())

    val isPassado: Boolean
        get() = dataSelecionada.isBefore(LocalDate.now())

    /**
     * Habilitação client-side do botão Salvar do dialog de novo ajuste de saldo.
     * A validação definitiva (limite de 4h, data futura etc.) é feita pelo
     * RegistrarAjusteSaldoUseCase ao confirmar.
     */
    val podeSalvarNovoAjusteSaldo: Boolean
        get() {
            val totalMinutos = novoAjusteHoras * 60 + novoAjusteMinutos
            return totalMinutos != 0 &&
                    novoAjusteJustificativa.trim().length in 10..500 &&
                    !novoAjusteSalvando
        }

    // ========================================================================
    // NSR
    // ========================================================================

    val nsrHabilitado: Boolean
        get() = configuracaoEmprego?.habilitarNsr == true

    val nsrObrigatorio: Boolean
        get() = nsrHabilitado && configuracaoEmprego?.nsrObrigatorio == true

    val tipoNsr: TipoNsr
        get() = configuracaoEmprego?.tipoNsr ?: TipoNsr.NUMERICO

    // ========================================================================
    // FOTO DE COMPROVANTE
    // ========================================================================

    val fotoHabilitada: Boolean
        get() = configuracaoEmprego?.fotoHabilitada == true

    val fotoObrigatoria: Boolean
        get() = configuracaoEmprego?.fotoObrigatoria == true

    // ========================================================================
    // LOCALIZAÇÃO
    // ========================================================================

    val localizacaoHabilitada: Boolean
        get() = configuracaoEmprego?.habilitarLocalizacao == true

    val localizacaoObrigatoria: Boolean
        get() = localizacaoHabilitada && configuracaoEmprego?.localizacaoObrigatoria == true

    // ========================================================================
    // FERIADOS
    // ========================================================================

    val isFeriado: Boolean
        get() = feriadosDoDia.isNotEmpty()

    val feriadoPrincipal: Feriado?
        get() = feriadosDoDia.firstOrNull()

    val temMultiplosFeriados: Boolean
        get() = feriadosDoDia.size > 1

    // ========================================================================
    // AUSÊNCIAS
    // ========================================================================

    val declaracoesDoDia: List<Ausencia>
        get() = ausenciasDoDia.filter { it.tipo == TipoAusencia.Declaracao }

    val totalMinutosDeclaracoes: Int
        get() = declaracoesDoDia.sumOf { it.duracaoAbonoMinutos ?: 0 }

    val temDeclaracao: Boolean
        get() = declaracoesDoDia.isNotEmpty()

    val temAusencia: Boolean
        get() = ausenciasDoDia.isNotEmpty()

    val isDescanso: Boolean
        get() = resumoDia.tipoAusencia.isDescansoOrFalse
    val isFerias: Boolean
        get() = resumoDia.tipoAusencia.isFeriasOrFalse

    val isFolga: Boolean
        get() = resumoDia.tipoAusencia.isFolgaOrFalse || resumoDia.tipoAusencia.isDayOffOrFalse

    val isFalta: Boolean
        get() = resumoDia.tipoAusencia.isFaltaInjustificadaOrFalse

    val isAtestado: Boolean
        get() = resumoDia.tipoAusencia.isAtestadoOrFalse

    val isLicenca: Boolean
        get() = resumoDia.tipoAusencia.isFaltaJustificadaOrFalse

    val isDiaEspecial: Boolean
        get() = resumoDia.tipoAusencia != null

    val descricaoAusencia: String?
        get() = ausenciaDoDia?.descricao ?: ausenciaDoDia?.tipoDescricao

    val emojiDiaEspecial: String
        get() = resumoDia.tipoAusencia?.emoji
            ?: feriadoPrincipal?.let { "🎉" }
            ?: "📅"

    // ========================================================================
    // CICLO DE BANCO DE HORAS - PROPRIEDADES COMPUTADAS
    // ========================================================================

    val temCicloPendente: Boolean
        get() = estadoCiclo is EstadoCiclo.Pendente

    val cicloProximoDoFim: Boolean
        get() = estadoCiclo is EstadoCiclo.ProximoDoFim

    val deveExibirBannerCiclo: Boolean
        get() = temCicloPendente || cicloProximoDoFim

    val mensagemBannerCiclo: String?
        get() = when (val estado = estadoCiclo) {
            is EstadoCiclo.Pendente -> estado.mensagem
            is EstadoCiclo.ProximoDoFim -> estado.mensagem
            else -> null
        }

    val saldoCicloFormatado: String?
        get() = when (val estado = estadoCiclo) {
            is EstadoCiclo.Pendente -> estado.ciclo.saldoAtualFormatado
            is EstadoCiclo.ProximoDoFim -> estado.ciclo.saldoAtualFormatado
            is EstadoCiclo.EmAndamento -> estado.ciclo.saldoAtualFormatado
            else -> null
        }

    // ========================================================================
    // FECHAMENTO DE CICLO ANTERIOR (MARCO DE INÍCIO DE NOVO CICLO)
    // ========================================================================

    val isInicioDeCiclo: Boolean
        get() = fechamentoCicloAnterior?.let { fechamento ->
            dataSelecionada == fechamento.dataFimPeriodo.plusDays(1)
        } ?: false

    val deveExibirBannerFechamentoCiclo: Boolean
        get() = isInicioDeCiclo && fechamentoCicloAnterior != null

    // ========================================================================
    // MODAIS - PROPRIEDADES COMPUTADAS
    // ========================================================================

    /** Verifica se há algum modal aberto */
    val temModalAberto: Boolean
        get() = edicaoModal != null || exclusaoModal != null ||
                localizacaoModal != null || fotoModal != null ||
                registrarPontoModal != null

    /** Obtém o índice de um ponto na lista ordenada */
    fun getIndicePonto(pontoId: Long): Int {
        val pontosOrdenados = pontosHoje.sortedBy { it.dataHora }
        return pontosOrdenados.indexOfFirst { it.id == pontoId }
    }

    /** Obtém o tipo do ponto (entrada/saída) baseado no índice */
    fun getTipoPonto(pontoId: Long): TipoPonto {
        val indice = getIndicePonto(pontoId)
        return if (indice >= 0) TipoPonto.getTipoPorIndice(indice) else TipoPonto.ENTRADA
    }

    /** Obtém a descrição do tipo do ponto */
    fun getTipoPontoDescricao(pontoId: Long): String {
        return getTipoPonto(pontoId).descricao
    }

    // ========================================================================
    // FORMATAÇÃO DE DATA
    // ========================================================================

    val dataFormatada: String
        get() {
            dataSelecionada.format(formatterDiaSemana)
                .replaceFirstChar { it.uppercase() }

            return when {
                isHoje -> "Hoje, ${
                    dataSelecionada.format(formatterDataCompleta).compactarDiaSemana()
                }"

                isOntem -> "Ontem, ${
                    dataSelecionada.format(formatterDataCompleta).compactarDiaSemana()
                }"

                isAmanha -> "Amanhã, ${
                    dataSelecionada.format(formatterDataCompleta).compactarDiaSemana()
                }"

                else -> dataSelecionada.format(formatterDataCompleta).compactarDiaSemana()
                    .replaceFirstChar { it.uppercase() }
            }
        }

    val dataFormatadaCurta: String
        get() = dataSelecionada.format(formatterDataCurta)

    val diaSemana: String
        get() = dataSelecionada.format(formatterDiaSemana).replaceFirstChar { it.uppercase() }
            .compactarDiaSemana()

    val temPontos: Boolean
        get() = pontosHoje.isNotEmpty()

    val temMultiplosEmpregos: Boolean
        get() = empregosDisponiveis.size > 1

    val temEmpregoAtivo: Boolean
        get() = empregoAtivo != null

    val nomeEmpregoAtivo: String
        get() = empregoAtivo?.nome ?: "Nenhum emprego"

    val podeRegistrarPonto: Boolean
        get() =
            !isFuturo &&
                    !isFerias &&
                    !isFalta &&
                    (empregoAtivo?.podeRegistrarPonto == true)

    val podeRegistrarPontoAutomatico: Boolean
        get() = podeRegistrarPonto && isHoje

    val podeRegistrarPontoManual: Boolean
        get() = podeRegistrarPonto && isPassado

    val podeRegistrarEventoEspecial: Boolean
        get() = temEmpregoAtivo

    /**
     * Permite navegar para datas anteriores até 1 mês antes da admissão
     * do emprego ativo. Se não houver emprego ativo ou data de início,
     * mantém um fallback conservador de 1 ano para trás.
     */
    val podeNavegarAnterior: Boolean
        get() {
            val limiteInferior = empregoAtivo?.dataInicioTrabalho?.minusMonths(1)
                ?: LocalDate.now().minusYears(1)
            return dataSelecionada.isAfter(limiteInferior)
        }

    val podeNavegarProximo: Boolean
        get() = dataSelecionada.isBefore(LocalDate.now().plusMonths(14))

    val horarioDiaSemanaAtual: HorarioDiaSemana?
        get() = resumoDiaCompleto?.horarioDiaSemana

    /*
     * Delega para resumoDiaCompleto.intervalos em vez de recalcular aqui, pois
     * esse é o único cálculo que conhece o toggle atual de tolerância
     * (contextoJornadaDia.toleranciaAplicadaPrimeiroIntervalo). Um cálculo
     * paralelo aqui divergia do resumo do dia sempre que o toggle estivesse
     * desativado, pois usava sempre o default (ativado) de toIntervalosPonto.
     */
    val intervalos: List<IntervaloPonto>
        get() = resumoDiaCompleto?.intervalos
            ?: pontosHoje
                .sortedBy { it.dataHora }
                .toIntervalosPonto(
                    intervaloMinimoMinutos = resumoDia.intervaloPrevistoMinutos,
                    toleranciaVoltaIntervaloMinutos = resumoDia.toleranciaIntervaloMinutos,
                    saidaIntervaloIdeal = horarioDiaSemanaAtual?.saidaIntervaloIdeal
                )
    val temIntervaloAberto: Boolean
        get() = isHoje && intervalos.any { it.aberto }

    /**
     * Controla somente a exibição do card visual de "intervalo em andamento".
     *
     * Não interfere no turno em andamento (Entrada sem Saída), que continua
     * sendo exibido normalmente dentro do TurnoTimelineContent.
     *
     * Regra:
     * - precisa haver contexto de intervalo aberto para card
     * - no máximo 6 pontos no dia (até o 3º intervalo; CHM-20261112-63510416: com `< 4` o 2º intervalo ficava sem contador)
     * - horas trabalhadas no dia menores que 6h
     */
    val deveExibirCardIntervaloAberto: Boolean
        get() = dataHoraInicioIntervaloParaCard != null &&
                pontosHoje.size <= 6 &&
                horasTrabalhadasDiaVisualMinutos < 360

    val intervaloAberto: IntervaloPonto?
        get() = if (isHoje) intervalos.find { it.aberto } else null

    val dataHoraInicioContador: LocalDateTime?
        get() = intervaloAberto?.entrada?.dataHora

    val deveExibirContador: Boolean
        get() = isHoje && temIntervaloAberto && dataHoraInicioContador != null

    val jornadaEmAndamento: Boolean
        get() = temPontos && !resumoDia.possuiPontoCompleto && isHoje

    val ultimoPonto: Ponto?
        get() = pontosHoje.maxByOrNull { it.dataHora }

    val statusJornada: String
        get() = when {
            temAusencia -> ausenciaDoDia?.tipoDescricao ?: "Ausência"
            !temPontos -> "Aguardando entrada"
            jornadaEmAndamento -> "Jornada em andamento"
            resumoDia.possuiPontoCompleto -> "Jornada finalizada"
            else -> "Status indefinido"
        }

// ========================================================================
// DIAS ESPECIAIS - CONSOLIDADO
// ========================================================================

    val isFeriadoEfetivo: Boolean
        get() = feriadosDoDia.isNotEmpty() || resumoDia.tipoAusencia.isFeriadoOrFalse

    val isFeriadoTrabalhado: Boolean
        get() = isFeriadoEfetivo && pontosHoje.isNotEmpty()

    val mensagemTipoDia: String?
        get() = when {
            isDescanso -> "Descanso - sem jornada obrigatória"
            isFerias -> "Férias - sem jornada obrigatória"
            isAtestado -> "Atestado médico - sem jornada obrigatória"
            isLicenca -> "Licença - sem jornada obrigatória"
            isFolga -> {
                val tipoFolgaDescricao = ausenciaDoDia?.tipoDescricaoCompleta ?: "Folga"
                val complemento = if (ausenciaDoDia?.zeraJornadaEfetiva == true) {
                    "sem jornada obrigatória"
                } else {
                    "desconta do banco"
                }
                "$tipoFolgaDescricao - $complemento"
            }

            isFalta -> "Falta - dia não trabalhado"
            isFeriadoTrabalhado -> "Feriado trabalhado - horas contam como extra"
            isFeriadoEfetivo -> "Feriado - sem jornada obrigatória"
            else -> null
        }

    val iconeTipoDia: String
        get() = when {
            isDescanso -> "😴"
            isFerias -> "🏖️"
            isAtestado -> "🏥"
            isLicenca -> "📋"
            isFolga -> ausenciaDoDia?.tipoFolga?.emoji ?: "🏠"
            isFalta -> "❌"
            isFeriadoEfetivo -> "🎉"
            else -> ""
        }


    /**
     * true somente quando a data selecionada é hoje e existe entrada sem saída.
     *
     * Regra:
     * - ponto aberto em tempo real só é projetado para a data atual real;
     * - dias anteriores com quantidade ímpar continuam como inconsistência,
     *   sem contador correndo e sem ponto virtual persistido.
     */
    val temTurnoAbertoHoje: Boolean
        get() = CalculoResumoVisualDiaUseCase.temTurnoAberto(
            quantidadePontos = resumoDiaCompleto?.pontos?.size ?: pontosHoje.size,
            dataReferencia = dataSelecionada
        )

    /**
     * Data/hora de início do intervalo em andamento para exibição no IntervaloCard.
     *
     * Retorna a hora real da última saída quando todas as condições são satisfeitas:
     * - É hoje
     * - Quantidade de pontos é par e ≥ 2 (última ação foi saída)
     * - Saldo do dia é negativo (jornada ainda não cumprida)
     * - Duração do intervalo atual é < 4 horas (acima disso o usuário foi embora
     *   e compensará pelo banco de horas — não há mais necessidade de contar)
     * - Dia tem carga horária > 0
     *
     * Null em qualquer outro caso.
     */
    val dataHoraInicioIntervaloParaCard: LocalDateTime?
        get() {
            if (!isHoje) return null
            val pontos = (resumoDiaCompleto?.pontos ?: pontosHoje).sortedBy { it.dataHora }
            val count = pontos.size
            if (count < 2 || count % 2 != 0) return null
            if (resumoDia.cargaHorariaEfetivaMinutos <= 0) return null
            if (saldoDiaVisualMinutos >= 0) return null
            val ultimaSaida = pontos.last().dataHora
            // Usa o relógio do próprio estado (atualizado pelo ViewModel) em vez
            // de LocalDateTime.now(): mesmo comportamento, determinístico em teste.
            val minutosEmIntervalo =
                Duration.between(ultimaSaida, dataSelecionada.atTime(horaAtual)).toMinutes()
            if (minutosEmIntervalo >= 240) return null  // > 4h: usuário foi embora
            return ultimaSaida
        }

    /**
     * Total trabalhado visual para a Home.
     *
     * Para hoje com turno aberto, inclui o tempo corrido até horaAtual.
     * Para dias passados/futuros, usa o valor consolidado do ResumoDiaCompleto.
     *
     * Usa pontosHoje como fallback quando resumoDiaCompleto ainda não carregou,
     * evitando depender do ResumoDia legado (modelo de 4 pontos fixos) que retornaria
     * 0 horas trabalhadas quando a última ação foi saída para intervalo (count=2,
     * saida==null no ResumoDia).
     */
    val horasTrabalhadasDiaVisualMinutos: Int
        get() {
            // Fallback para pontosHoje quando resumoDiaCompleto ainda não carregou.
            val pontosBase = resumoDiaCompleto?.pontos ?: pontosHoje

            if (pontosBase.isEmpty()) {
                return resumoDiaCompleto?.horasTrabalhadasMinutos ?: 0
            }

            return resumoDiaCompleto?.let { // mesmos intervalos dos cards (CHM-20261114-6DC1A4B5)
                CalculoResumoVisualDiaUseCase.horasTrabalhadasPorIntervalosMinutos(
                    intervalos = it.intervalos, dataReferencia = dataSelecionada, agora = horaAtual
                )
            } ?: CalculoResumoVisualDiaUseCase.horasTrabalhadasVisualMinutos(pontosBase, dataSelecionada, horaAtual)
        }

    /**
     * Saldo visual da Home.
     *
     * Para hoje com turno aberto, usa o mesmo cálculo visual do trabalhado:
     * trabalhado até agora + abonos - jornada do dia.
     *
     * Quando resumoDiaCompleto ainda não carregou (null), calcula diretamente de
     * horasTrabalhadasDiaVisualMinutos (que usa pontosHoje como fallback) para evitar
     * o valor incorreto de ResumoDia.saldoDiaMinutos. O ResumoDia é um modelo legado
     * de 4 slots fixos: com count=2 (saída para intervalo), saida==null →
     * minutosTrabalhadosBrutos=0 → saldo falso = −cargaHorária.
     */
    val saldoDiaVisualMinutos: Int
        get() {
            val resumo = resumoDiaCompleto
                ?: return horasTrabalhadasDiaVisualMinutos - resumoDia.jornadaConsideradaMinutos

            // saldo do dia = trabalhado (já com o teto diário, C-07) - jornada (+ abonos); com turno aberto, projeção visual.
            return CalculoResumoVisualDiaUseCase.saldoDiaVisualMinutos(
                temTurnoAberto = temTurnoAbertoHoje,
                horasTrabalhadasVisualMinutos = horasTrabalhadasDiaVisualMinutos,
                horasTrabalhadasConsolidadasMinutos = resumo.horasTrabalhadasParaSaldoMinutos,
                tempoAbonadoMinutos = resumo.tempoAbonadoMinutos,
                cargaHorariaEfetivaMinutos = resumo.cargaHorariaEfetivaMinutos,
                limiteParaSaldoMinutos = resumo.limiteParaSaldoMinutos
            )
        }

    /**
     * Justificativa registrada para exibição fixa na Home.
     *
     * Exibe somente no próprio dia da pendência e apenas para as regras
     * principais que exigem ação do usuário: turno/jornada acima do permitido,
     * intervalo mínimo/intrajornada e ponto ímpar.
     */
    val justificativaInfoHome: Pair<InconsistenciaDetectada, String?>?
        get() {
            val pendencia = pendenciaDiaSelecionado ?: return null

            if (!pendencia.temJustificativa) return null
            if (pendencia.data != dataSelecionada) return null
            if (pendencia.data.isAfter(LocalDate.now())) return null

            val inconsistencia = pendencia.inconsistencias.firstOrNull {
                it.inconsistencia in setOf(
                    Inconsistencia.TURNO_EXCEDIDO_6H,
                    Inconsistencia.JORNADA_EXCEDIDA_10H,
                    Inconsistencia.JORNADA_EXCEDIDA,
                    Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE,
                    Inconsistencia.INTERVALO_ALMOCO_INSUFICIENTE,
                    Inconsistencia.REGISTROS_IMPARES,
                    Inconsistencia.REGISTROS_IMPARES_PASSADO,
                    Inconsistencia.ENTRADA_SEM_SAIDA_PASSADO,
                    Inconsistencia.ENTRADA_SEM_SAIDA
                )
            } ?: return null

            return inconsistencia to pendencia.justificativa
        }

    /**
     * Inconsistências ajustadas para exibição na Home.
     *
     * Regra de visibilidade:
     * - inconsistência não resolvida aparece do dia da inconsistência
     *   até o dia atual;
     * - nunca aparece em dias anteriores ao dia da inconsistência;
     * - inconsistência resolvida não aparece, pois deixa de ser retornada
     *   pela validação;
     * - inconsistência justificada aparece somente no próprio dia da
     *   inconsistência.
     */
    val inconsistenciasHome: List<Pair<LocalDate, InconsistenciaDetectada>>
        get() {
            val list = mutableListOf<Pair<LocalDate, InconsistenciaDetectada>>()
            val hoje = LocalDate.now()
            val dataLimiteExibicao = minOf(dataSelecionada, hoje)

            // 1. Inconsistências do dia selecionado.
            pendenciaDiaSelecionado
                ?.takeIf {
                    /*
                     * Proteção contra estado antigo durante troca de data:
                     * pendência do dia selecionado só pode gerar alerta se a
                     * própria data da pendência for a data selecionada.
                     */
                    it.data == dataSelecionada &&
                            !it.temJustificativa &&
                            !it.data.isAfter(hoje)
                }
                ?.inconsistencias
                ?.forEach { inconsistencia ->
                    list.add(dataSelecionada to inconsistencia)
                }

            // 2. Inconsistências pendentes de dias anteriores ou do período
            //    visível até a data selecionada, sem avançar após hoje.
            pendenciasGerais
                .filter { pendencia ->
                    pendencia.data != dataSelecionada &&
                            !pendencia.data.isAfter(dataLimiteExibicao) &&
                            !pendencia.temJustificativa
                }
                .forEach { pendencia ->
                    pendencia.inconsistencias
                        .filter { it.isBloqueante || it.isPendente }
                        .forEach { inconsistencia ->
                            list.add(pendencia.data to inconsistencia)
                        }
                }

            return list.filter { it.second.inconsistencia != Inconsistencia.FALTA_SEM_JUSTIFICATIVA }.distinctBy { "${it.first}_${it.second.inconsistencia.name}" }
        }

    /** Inconsistências ajustadas para exibição na Home (Legado - Mantido para compatibilidade se necessário) */
    val listaInconsistenciasVisual: List<String>
        get() {
            val base = resumoDia.listaInconsistencias.toMutableList()
            if (resumoDia.isHoje && resumoDia.possuiAlgumPonto && saldoDiaVisualMinutos > 0) {
                if (resumoDia.saida == null) {
                    base.add("Saída ausente.")
                }
                if (resumoDia.saidaAlmoco != null && resumoDia.voltaAlmoco == null) {
                    base.add("Retorno do intervalo ausente.")
                }
            }
            return base
        }

    /**
     * Banco visual da Home.
     *
     * Regra:
     * banco de horas = soma dos saldos do dia dentro do ciclo atual.
     *
     * Para hoje com turno aberto:
     * banco do ciclo até ontem + saldo visual de hoje.
     *
     * Exemplo:
     * ciclo até ontem -04h01 + saldo hoje +04h30 = +00h29.
     */
    val bancoHorasVisualMinutos: Int
        get() {
            val saldoAnterior = bancoHorasDiaAnteriorMinutos
                ?: (bancoHoras.saldoTotalMinutos - (resumoDiaCompleto?.saldoDiaMinutos ?: 0))

            return CalculoResumoVisualDiaUseCase.bancoHorasVisualMinutos(
                temTurnoAberto = temTurnoAbertoHoje,
                bancoAteDataReferenciaMinutos = bancoHoras.saldoTotalMinutos,
                bancoAteVesperaMinutos = saldoAnterior,
                saldoDiaVisualMinutos = saldoDiaVisualMinutos
            )
        }

    /**
     * Texto de classificação do dia exibido no topo do Resumo do Dia.
     */
    val classificacaoResumoDia: String
        get() {
            feriadosDoDia.firstOrNull()?.let { feriado ->
                return "Feriado (${feriado.nome})"
            }

            ausenciaDoDia?.let { ausencia ->
                return ausencia.tipoDescricao.ifBlank { "Ausência" }
            }

            return when {
                isFerias -> "Férias"
                isAtestado -> "Atestado"
                isLicenca -> "Licença"
                isFolga -> "Folga"
                resumoDia.jornadaPrevistaMinutos <= 0 -> "Folga Semanal"
                else -> "Dia Útil"
            }
        }


    // ========================================================================
    // VERSÃO DE JORNADA
    // ========================================================================

    val temVersaoJornada: Boolean
        get() = versaoJornadaAtual != null

    val periodoVersaoJornadaFormatado: String?
        get() = versaoJornadaAtual?.periodoFormatado

    val tituloVersaoJornada: String?
        get() = versaoJornadaAtual?.titulo
}
