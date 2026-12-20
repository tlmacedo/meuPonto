// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/ausencias/list/AusenciasUiState.kt
package br.com.tlmacedo.meuponto.presentation.screen.ausencias.list

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.ferias.MetadataFerias
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CicloComSaldo
import br.com.tlmacedo.meuponto.presentation.screen.history.InfoDiaHistorico
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Ordenação por data.
 */
enum class OrdemData {
    CRESCENTE,    // Próximas primeiro
    DECRESCENTE   // Mais antigas primeiro
}

/**
 * Estado da tela de listagem de ausências.
 *
 * @author Thiago
 * @since 4.0.0
 * @updated 5.6.0 - Filtros múltiplos e lista unificada
 * @updated 12.2.0 - Adicionado suporte a visualização de calendário
 */
data class AusenciasUiState(
    // Dados
    val ausencias: List<Ausencia> = emptyList(),
    val empregoAtivo: Emprego? = null,
    val diasHistorico: List<InfoDiaHistorico> = emptyList(),

    // Filtros
    val filtroTipos: Set<TipoAusencia> = emptySet(),
    val filtroAno: Int? = LocalDate.now().year,
    val ordemData: OrdemData = OrdemData.DECRESCENTE,

    // Visualização
    val visualizacaoCalendario: Boolean = false,
    val mesVisualizacao: YearMonth = YearMonth.now(),

    // Estados de UI
    val isLoading: Boolean = false,
    val erro: String? = null,

    // Dialog de exclusão
    val showDeleteDialog: Boolean = false,
    val ausenciaParaExcluir: Ausencia? = null,

    // Visualização de foto de comprovante
    val ausenciaParaVerFoto: Ausencia? = null,
    val ausenciaFotoPathResolvido: String? = null
) {
    companion object {
        private val localeBR = Locale.forLanguageTag("pt-BR")
    }

    // ========================================================================
    // PROPRIEDADES CALCULADAS
    // ========================================================================

    val temAusencias: Boolean
        get() = ausencias.isNotEmpty()

    val temEmpregoAtivo: Boolean
        get() = empregoAtivo != null

    val temFiltrosAtivos: Boolean
        get() = filtroTipos.isNotEmpty() || filtroAno != null

    /**
     * Anos disponíveis para filtro (extraídos das ausências).
     */
    val anosDisponiveis: List<Int>
        get() {
            val anos = ausencias.flatMap { ausencia ->
                listOf(ausencia.dataInicio.year, ausencia.dataFim.year)
            }.distinct().sorted()

            // Adiciona ano atual se não existir
            val anoAtual = LocalDate.now().year
            return if (anoAtual in anos) anos else (anos + anoAtual).sorted()
        }

    /**
     * Ausências filtradas e ordenadas.
     */
    val ausenciasFiltradas: List<Ausencia>
        get() {
            var resultado = ausencias

            // Filtro por tipos
            if (filtroTipos.isNotEmpty()) {
                resultado = resultado.filter { it.tipo in filtroTipos }
            }

            // Filtro por ano
            filtroAno?.let { ano ->
                resultado = resultado.filter { ausencia ->
                    ausencia.dataInicio.year == ano || ausencia.dataFim.year == ano
                }
            }

            // Ordenação
            resultado = when (ordemData) {
                OrdemData.CRESCENTE -> resultado.sortedBy { it.dataInicio }
                OrdemData.DECRESCENTE -> resultado.sortedByDescending { it.dataInicio }
            }

            return resultado
        }

    val totalAusenciasFiltradas: Int
        get() = ausenciasFiltradas.size

    val totalDiasAusencia: Int
        get() = ausenciasFiltradas.sumOf { it.quantidadeDias }

    val totalDiasPorTipo: Map<TipoAusencia, Int>
        get() = ausenciasFiltradas
            .groupBy { it.tipo }
            .mapValues { (_, lista) -> lista.sumOf { it.quantidadeDias } }
}

/**
 * Modo de definição do período.
 */
enum class ModoPeriodo {
    DATA_FINAL,
    QUANTIDADE_DIAS
}

/**
 * Estado do formulário de ausência.
 *
 * @updated 6.1.0 - Adicionado TipoFolga
 */
data class AusenciaFormUiState(
    // Identificação
    val id: Long = 0,
    val empregoId: Long = 0,
    val isEdicao: Boolean = false,

    // Tipo
    val tipo: TipoAusencia = TipoAusencia.Ferias,
    val tipoFolga: TipoFolga = TipoFolga.COMPENSACAO, // Novo campo

    // Período (para tipos que usam período)
    val modoPeriodo: ModoPeriodo = ModoPeriodo.DATA_FINAL,
    val dataInicio: LocalDate = LocalDate.now(),
    val dataFim: LocalDate = LocalDate.now(),
    val quantidadeDias: Int = 1,

    // Horários (para DECLARACAO)
    val horaInicio: LocalTime = LocalTime.of(8, 0),
    val duracaoDeclaracaoHoras: Int = 1,
    val duracaoDeclaracaoMinutos: Int = 0,
    val duracaoAbonoHoras: Int = 1,
    val duracaoAbonoMinutos: Int = 0,

    // Abono automático: completar carga horária do dia
    val abonoAutoCompletar: Boolean = false,
    val jornadaPrevistaMinutos: Int = 0,
    val horasTrabalhadasMinutos: Int = 0,

    // Textos
    val descricao: String = "",
    val observacao: String = "",
    val dataInicioTrabalho: LocalDate? = null,
    val empregoApelido: String? = null,
    val empregoLogo: String? = null,
    val dataInicioPeriodoAquisitivo: LocalDate? = null,
    val dataFimPeriodoAquisitivo: LocalDate? = null,
    val periodoAquisitivo: String = "", // Comentário do período aquisitivo
    val exibirContadorFerias: Boolean = false,
    /** Vínculo persistido da férias com o ciclo; o formulário não o edita, só o preserva ao salvar. */
    val periodoAquisitivoId: Long? = null,

    // Anexo de imagem
    val imagemUri: String? = null,
    val imagemNome: String? = null,

    // Estados de UI
    val isLoading: Boolean = false,
    val isSalvando: Boolean = false,
    val erro: String? = null,

    // Dialogs e Bottom Sheets
    val showTipoSelector: Boolean = false,
    val showDatePickerInicio: Boolean = false,
    val showDatePickerFim: Boolean = false,
    val showDatePickerInicioPeriodoAquisitivo: Boolean = false,
    val showDatePickerFimPeriodoAquisitivo: Boolean = false,
    val showTimePickerInicio: Boolean = false,
    val showDuracaoDeclaracaoPicker: Boolean = false,
    val showDuracaoAbonoPicker: Boolean = false,
    val showImagePicker: Boolean = false,
    val showDeleteImagemDialog: Boolean = false,
    val showImagemFullScreen: Boolean = false,

    // Ciclos e Férias
    /** Ciclos reais (não ignorados) do emprego; vazio sem admissão ou se a leitura falhar. */
    val ciclosDisponiveis: List<CicloComSaldo> = emptyList(),
    /** Ciclo escolhido no seletor (novo gozo) ou o ciclo ao qual a férias editada já está ligada. */
    val cicloSelecionado: CicloComSaldo? = null,
    /** Edição de férias sem ciclo: oferece "Vincular a um ciclo". */
    val podeVincular: Boolean = false,
    val isVinculando: Boolean = false,
    /** Regra da CLT em tempo real para o ciclo escolhido (null = tudo certo ou sem ciclo). */
    val validacaoCiclo: String? = null,
    /** Pergunta do art. 134 §3º aguardando confirmação (nada foi gravado); null = sem pergunta. */
    val confirmacaoInicioProximoDescanso: String? = null,

    // Metadados de Férias (Real-time)
    val metadataFerias: MetadataFerias? = null,

    /** Ausência como está gravada (edição); a contagem de alterações compara contra ela (padrão de salvar, C-92). */
    val salvo: Ausencia? = null
) {
    companion object {
        private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        /**
         * Cria um UiState a partir de uma Ausencia existente (modo edição).
         */
        fun fromAusencia(ausencia: Ausencia): AusenciaFormUiState {
            val totalDias =
                ChronoUnit.DAYS.between(ausencia.dataInicio, ausencia.dataFim).toInt() + 1

            return AusenciaFormUiState(
                id = ausencia.id,
                empregoId = ausencia.empregoId,
                isEdicao = true,
                tipo = ausencia.tipo,
                tipoFolga = ausencia.tipoFolga ?: TipoFolga.COMPENSACAO,
                modoPeriodo = ModoPeriodo.DATA_FINAL,
                dataInicio = ausencia.dataInicio,
                dataFim = ausencia.dataFim,
                quantidadeDias = totalDias,
                horaInicio = ausencia.horaInicio ?: LocalTime.of(8, 0),
                duracaoDeclaracaoHoras = (ausencia.duracaoDeclaracaoMinutos ?: 60) / 60,
                duracaoDeclaracaoMinutos = (ausencia.duracaoDeclaracaoMinutos ?: 60) % 60,
                duracaoAbonoHoras = (ausencia.duracaoAbonoMinutos ?: 60) / 60,
                duracaoAbonoMinutos = (ausencia.duracaoAbonoMinutos ?: 60) % 60,
                descricao = ausencia.descricao ?: "",
                observacao = ausencia.observacao ?: "",
                dataInicioPeriodoAquisitivo = ausencia.dataInicioPeriodoAquisitivo,
                dataFimPeriodoAquisitivo = ausencia.dataFimPeriodoAquisitivo,
                periodoAquisitivo = ausencia.periodoAquisitivo ?: "",
                exibirContadorFerias = ausencia.exibirContadorFerias,
                periodoAquisitivoId = ausencia.periodoAquisitivoId,
                imagemUri = ausencia.imagemUri
            )
        }
    }

    // ========================================================================
    // PROPRIEDADES CALCULADAS
    // ========================================================================

    val tituloTela: String
        get() = if (isEdicao) "Editar ${tipo.descricao}" else "Nova ${tipo.descricao}"

    val textoBotaoSalvar: String
        get() = if (isEdicao) "Atualizar" else "Salvar"

    val totalDias: Int
        get() = when (modoPeriodo) {
            ModoPeriodo.DATA_FINAL -> ChronoUnit.DAYS.between(dataInicio, dataFim).toInt() + 1
            ModoPeriodo.QUANTIDADE_DIAS -> quantidadeDias
        }

    val dataFimCalculada: LocalDate
        get() = when (modoPeriodo) {
            ModoPeriodo.DATA_FINAL -> dataFim
            ModoPeriodo.QUANTIDADE_DIAS -> dataInicio.plusDays((quantidadeDias - 1).toLong())
        }

    val duracaoDeclaracaoTotalMinutos: Int
        get() = duracaoDeclaracaoHoras * 60 + duracaoDeclaracaoMinutos

    val duracaoAbonoTotalMinutos: Int
        get() = duracaoAbonoHoras * 60 + duracaoAbonoMinutos

    /** Minutos de abono calculados automaticamente para zerar o saldo do dia. */
    val duracaoAbonoAutoMinutos: Int
        get() {
            val restante = (jornadaPrevistaMinutos - horasTrabalhadasMinutos).coerceAtLeast(0)
            return minOf(duracaoDeclaracaoTotalMinutos, restante)
        }

    /** True quando há jornada prevista e o toggle faz sentido exibir. */
    val abonoAutoDisponivel: Boolean
        get() = jornadaPrevistaMinutos > 0

    val horaFimDeclaracao: LocalTime
        get() = horaInicio.plusMinutes(duracaoDeclaracaoTotalMinutos.toLong())

    /** Indica se deve mostrar o seletor de tipo de folga */
    val mostrarTipoFolga: Boolean
        get() = tipo == TipoAusencia.DayOff

    val dataInicioFormatada: String
        get() = dataInicio.format(dateFormatter)

    val dataFimFormatada: String
        get() = dataFim.format(dateFormatter)

    val dataInicioPeriodoAquisitivoFormatada: String
        get() = dataInicioPeriodoAquisitivo?.format(dateFormatter) ?: ""

    val dataFimPeriodoAquisitivoFormatada: String
        get() = dataFimPeriodoAquisitivo?.format(dateFormatter) ?: ""

    /** Férias sem admissão: o formulário volta às datas manuais de período aquisitivo. */
    val mostrarDicaAdmissao: Boolean
        get() = tipo == TipoAusencia.Ferias && dataInicioTrabalho == null

    /**
     * Datas manuais de período aquisitivo (modo antigo): sem ciclos para escolher (sem admissão ou
     * falha de leitura) ou férias antiga ainda não vinculada (pode vincular ou informar as datas).
     */
    val mostrarDatasManuaisPA: Boolean
        get() = tipo == TipoAusencia.Ferias &&
            (ciclosDisponiveis.isEmpty() || (isEdicao && periodoAquisitivoId == null))

    /** Férias editada já ligada a um ciclo existente: o seletor só mostra o ciclo, não troca o vínculo. */
    val feriasVinculadaAoCiclo: Boolean
        get() = isEdicao && tipo == TipoAusencia.Ferias && periodoAquisitivoId != null && !podeVincular

    val contadorFeriasDisponivel: Boolean
        get() = tipo == TipoAusencia.Ferias && dataInicio.isAfter(LocalDate.now())

    val contadorFeriasDescricao: String
        get() = if (contadorFeriasDisponivel) {
            "Exibe um card na Home com os dias restantes até o início das férias."
        } else {
            "Disponível somente para férias com início futuro."
        }

    val horaInicioFormatada: String
        get() = horaInicio.format(timeFormatter)

    val horaFimFormatada: String
        get() = horaFimDeclaracao.format(timeFormatter)

    val duracaoDeclaracaoFormatada: String
        get() = formatarDuracao(duracaoDeclaracaoHoras, duracaoDeclaracaoMinutos)

    val duracaoAbonoFormatada: String
        get() = formatarDuracao(duracaoAbonoHoras, duracaoAbonoMinutos)

    private fun formatarDuracao(horas: Int, minutos: Int): String {
        return when {
            horas > 0 && minutos > 0 -> "${horas}h${minutos}min"
            horas > 0 -> "${horas}h"
            else -> "${minutos}min"
        }
    }

    // ========================================================================
    // VALIDAÇÕES
    // ========================================================================

    val isFormValido: Boolean
        get() = when (tipo) {
            TipoAusencia.Ferias -> {
                empregoId > 0 &&
                        dataInicioPeriodoAquisitivo != null &&
                        dataFimPeriodoAquisitivo != null
            }

            TipoAusencia.Atestado -> empregoId > 0 && observacao.isNotBlank()
            TipoAusencia.Declaracao,
            TipoAusencia.Abono -> {
                // Abono = 0 é válido: usuário pode registrar apenas o intervalo/horário
                // sem abonar tempo algum (CHM-20260808-4C34DFE9).
                empregoId > 0 &&
                        observacao.isNotBlank() &&
                        duracaoDeclaracaoTotalMinutos > 0 &&
                        duracaoAbonoTotalMinutos >= 0 &&
                        duracaoAbonoTotalMinutos <= duracaoDeclaracaoTotalMinutos
            }

            TipoAusencia.Falta.Justificada -> empregoId > 0 && observacao.isNotBlank()
            TipoAusencia.DayOff -> empregoId > 0
            TipoAusencia.Falta.Injustificada -> empregoId > 0
            else -> true
        }

    val mensagemValidacao: String?
        get() = when {
            empregoId <= 0 -> "Nenhum emprego ativo encontrado"
            tipo == TipoAusencia.Ferias -> {
                when {
                    dataInicioPeriodoAquisitivo == null || dataFimPeriodoAquisitivo == null ->
                        "Informe o período aquisitivo (início e fim)"

                    dataInicioPeriodoAquisitivo!!.isAfter(dataFimPeriodoAquisitivo) ->
                        "Início do período aquisitivo não pode ser após o fim"

                    dataFim < dataInicio ->
                        "Data de fim não pode ser anterior à data de início"

                    else -> null
                }
            }

            tipo == TipoAusencia.Atestado && observacao.isBlank() ->
                "Informe o motivo do atestado"

            tipo.usaIntervaloHoras && observacao.isBlank() ->
                "Informe o motivo da ${tipo.descricao.lowercase()}"

            tipo.usaIntervaloHoras && duracaoDeclaracaoTotalMinutos <= 0 ->
                "Informe a duração da ${tipo.descricao.lowercase()}"

            tipo.usaIntervaloHoras && duracaoAbonoTotalMinutos > duracaoDeclaracaoTotalMinutos ->
                "O tempo de abono não pode ser maior que a duração da ${tipo.descricao.lowercase()}"

            tipo == TipoAusencia.Falta.Justificada && observacao.isBlank() ->
                "Informe o motivo da falta justificada"

            else -> null
        }

    // ========================================================================
    // LABELS DINÂMICOS
    // ========================================================================

    val labelObservacao: String
        get() = tipo.labelObservacao

    val placeholderObservacao: String
        get() = tipo.placeholderObservacao

    val permiteAnexo: Boolean
        get() = tipo.permiteAnexo

    val usaPeriodo: Boolean
        get() = tipo.usaPeriodo

    val usaIntervaloHoras: Boolean
        get() = tipo.usaIntervaloHoras

    // ========================================================================
    // CONVERSÃO
    // ========================================================================

    fun toAusencia(): Ausencia {
        val dataFimFinal = dataFimCalculada

        return Ausencia(
            id = id,
            empregoId = empregoId,
            tipo = tipo,
            tipoFolga = if (tipo == TipoAusencia.DayOff) tipoFolga else null,
            dataInicio = dataInicio,
            dataFim = if (tipo.usaPeriodo) dataFimFinal else dataInicio,
            descricao = descricao.ifBlank { tipo.descricao },
            observacao = observacao.ifBlank { null },
            horaInicio = if (tipo.usaIntervaloHoras) horaInicio else null,
            duracaoDeclaracaoMinutos = if (tipo.usaIntervaloHoras) duracaoDeclaracaoTotalMinutos else null,
            duracaoAbonoMinutos = if (tipo.usaIntervaloHoras) duracaoAbonoTotalMinutos else null,
            dataInicioPeriodoAquisitivo = if (tipo == TipoAusencia.Ferias) dataInicioPeriodoAquisitivo else null,
            dataFimPeriodoAquisitivo = if (tipo == TipoAusencia.Ferias) dataFimPeriodoAquisitivo else null,
            periodoAquisitivo = if (tipo == TipoAusencia.Ferias) periodoAquisitivo.ifBlank { null } else null,
            exibirContadorFerias = tipo == TipoAusencia.Ferias && dataInicio.isAfter(LocalDate.now()) && exibirContadorFerias,
            periodoAquisitivoId = if (tipo == TipoAusencia.Ferias) periodoAquisitivoId else null,
            imagemUri = imagemUri
        )
    }
}
