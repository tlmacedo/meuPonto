package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import java.time.LocalDate

/**
 * Ações disparadas pela UI para o EditarVersaoViewModel.
 */
sealed interface EditarVersaoAction {
    data class AlterarDescricao(val descricao: String) : EditarVersaoAction
    data class AlterarDataInicio(val data: LocalDate) : EditarVersaoAction
    data class AlterarDataFim(val data: LocalDate?) : EditarVersaoAction
    data class AlterarJornadaMaxima(val minutos: Int) : EditarVersaoAction
    data class AlterarExcedenteJornadaNaoContabilizaBanco(val ativo: Boolean) : EditarVersaoAction
    data class AlterarIntervaloInterjornada(val minutos: Int) : EditarVersaoAction
    data class AlterarIntervaloAlmoco(val minutos: Int) : EditarVersaoAction
    data class AlterarIntervaloDescanso(val minutos: Int) : EditarVersaoAction
    data class AlterarToleranciaRetornoIntervalo(val minutos: Int) : EditarVersaoAction
    data class AlterarToleranciaAplicadaPrimeiroIntervalo(val ativo: Boolean) : EditarVersaoAction
    data class AlterarTurnoMaximo(val minutos: Int) : EditarVersaoAction

    // Carga horária
    data class AlterarCargaHorariaDiaria(val minutos: Int) : EditarVersaoAction
    data class AlterarAcrescimoDiasPontes(val minutos: Int) : EditarVersaoAction
    data class AlterarCargaHorariaSemanal(val minutos: Int) : EditarVersaoAction

    // Período/Saldo
    data class AlterarPrimeiroDiaSemana(val dia: br.com.tlmacedo.meuponto.domain.model.DiaSemana) :
        EditarVersaoAction

    data class AlterarDiaInicioFechamentoRH(val dia: Int) : EditarVersaoAction
    data class AlterarZerarSaldoSemanal(val zerar: Boolean) : EditarVersaoAction
    data class AlterarZerarSaldoPeriodoRH(val zerar: Boolean) : EditarVersaoAction
    data class AlterarOcultarSaldoTotal(val ocultar: Boolean) : EditarVersaoAction

    // Banco de Horas
    data class AlterarBancoHorasHabilitado(val habilitar: Boolean) : EditarVersaoAction
    data class AlterarPeriodoBancoDias(val dias: Int) : EditarVersaoAction
    data class AlterarPeriodoBancoSemanas(val semanas: Int) : EditarVersaoAction
    data class AlterarPeriodoBancoMeses(val meses: Int) : EditarVersaoAction
    data class AlterarPeriodoBancoAnos(val anos: Int) : EditarVersaoAction
    data class AlterarDataInicioCicloBancoAtual(val data: LocalDate?) : EditarVersaoAction
    data class AlterarProgressoCicloBanco(val progresso: Float) : EditarVersaoAction

    data class AlterarZerarBancoAntesPeriodo(val zerar: Boolean) : EditarVersaoAction
    data class AlterarHabilitarSugestaoAjuste(val habilitar: Boolean) : EditarVersaoAction
    data class AlterarDiasUteisLembreteFechamento(val dias: Int) : EditarVersaoAction
    data class AlterarSaldoInicialHoras(val horas: Int) : EditarVersaoAction
    data class AlterarSaldoInicialMinutos(val minutos: Int) : EditarVersaoAction
    data class AlterarSaldoInicialIsCredito(val credito: Boolean) : EditarVersaoAction
    data class AlterarExigeJustificativaInconsistencia(val exige: Boolean) : EditarVersaoAction

    // Horas extras e noturno (CHM-20261130-3F748AF8)
    data class AlterarModoLimiteExcedente(val modo: ModoLimiteExcedente) : EditarVersaoAcaoExtras
    data class AlterarNoturnoInicio(val minutosDoDia: Int) : EditarVersaoAcaoExtras
    data class AlterarNoturnoFim(val minutosDoDia: Int) : EditarVersaoAcaoExtras
    data class AlterarHoraNoturnaSegundos(val segundos: Int) : EditarVersaoAcaoExtras
    data class AlterarDivisorHoraMensal(val texto: String) : EditarVersaoAcaoExtras
    data class AlterarAdicionalHoraExtra(val texto: String) : EditarVersaoAcaoExtras
    data class AlterarAdicionalNoturno(val texto: String) : EditarVersaoAcaoExtras

    data class MostrarDataInicioPicker(val mostrar: Boolean) : EditarVersaoAction
    data class MostrarDataFimPicker(val mostrar: Boolean) : EditarVersaoAction
    data class MostrarDataInicioCicloBancoPicker(val mostrar: Boolean) : EditarVersaoAction
    data class ToggleSecao(val secao: SecaoVersao) : EditarVersaoAction
    data object Salvar : EditarVersaoAction
    data object Cancelar : EditarVersaoAction
    data object LimparErro : EditarVersaoAction
    data object ConfigurarHorarios : EditarVersaoAction

    // Salvar Granular
    data object SalvarVigencia : EditarVersaoAction
    data object SalvarJornada : EditarVersaoAction
    data object SalvarFechamento : EditarVersaoAction
    data object SalvarBancoHoras : EditarVersaoAction
    data object SalvarValidacao : EditarVersaoAction
    data object SalvarExtras : EditarVersaoAction
}

/** Ações dos campos de horas extras e noturno (CHM-20261130-3F748AF8). */
sealed interface EditarVersaoAcaoExtras : EditarVersaoAction

/**
 * Seções expansíveis na tela de edição de versão.
 */
enum class SecaoVersao {
    VIGENCIA_IDENTIFICACAO,
    JORNADA_CARGA,
    FECHAMENTO_SALDO,
    BANCO_HORAS,
    VALIDACAO,
    HORAS_EXTRAS_NOTURNO
}

