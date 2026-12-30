// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/validacao/ValidarVersaoJornadaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.validacao

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.jornada.TextoJornada
import javax.inject.Inject

/**
 * Caso de uso para validar versões de jornada.
 *
 * Contém validações de jornada, banco de horas e período RH
 * que foram migradas de ValidarConfiguracaoEmpregoUseCase.
 *
 * @author Thiago
 * @since 8.0.0
 */
class ValidarVersaoJornadaUseCase @Inject constructor() {

    sealed class ResultadoValidacao {
        data object Valido : ResultadoValidacao()
        data class Invalido(val erros: List<ErroValidacao>) : ResultadoValidacao() {
            /** Um texto por erro, na ordem em que foram achados; quem mostra resolve cada um (C-88). */
            val textos: List<TextoDominio> get() = erros.map { it.texto }
        }

        val isValido: Boolean get() = this is Valido
    }

    /**
     * Erro de validação da versão. A [chave] é o código do erro: [codigo] devolve o nome dela, que é o mesmo
     * valor que o erro já carregava antes da C-88 ("JORNADA_INVALIDA" etc.). A frase sai de [texto].
     */
    sealed class ErroValidacao(val chave: TextoJornada) {
        val texto: TextoDominio get() = chave.texto()
        val codigo: String get() = chave.name

        data object JornadaInvalida : ErroValidacao(TextoJornada.JORNADA_INVALIDA)
        data object IntervaloInvalido : ErroValidacao(TextoJornada.INTERVALO_INVALIDO)
        data object DiaInicioFechamentoInvalido : ErroValidacao(TextoJornada.DIA_INICIO_INVALIDO)
        data object PeriodoBancoInvalido : ErroValidacao(TextoJornada.PERIODO_BANCO_INVALIDO)
        data object CargaHorariaInvalida : ErroValidacao(TextoJornada.CARGA_HORARIA_INVALIDA)
        data object TurnoMaximoInvalido : ErroValidacao(TextoJornada.TURNO_MAXIMO_INVALIDO)
        data object DataFimAnteriorInicio : ErroValidacao(TextoJornada.DATA_FIM_ANTERIOR_INICIO)
    }

    operator fun invoke(versaoJornada: VersaoJornada): ResultadoValidacao {
        val erros = mutableListOf<ErroValidacao>()

        // Validação de jornada máxima (1 a 24 horas = 60 a 1440 minutos)
        if (versaoJornada.jornadaMaximaDiariaMinutos !in 60..1440) {
            erros.add(ErroValidacao.JornadaInvalida)
        }

        // Validação de intervalo interjornada (0 a 24 horas = 0 a 1440 minutos)
        if (versaoJornada.intervaloMinimoInterjornadaMinutos !in 0..1440) {
            erros.add(ErroValidacao.IntervaloInvalido)
        }

        // Validação do dia de início do fechamento RH
        if (versaoJornada.diaInicioFechamentoRH !in 1..28) {
            erros.add(ErroValidacao.DiaInicioFechamentoInvalido)
        }

        // Validação do período de banco de horas
        val periodoBancoTotal =
            versaoJornada.periodoBancoDias +
                    versaoJornada.periodoBancoSemanas +
                    versaoJornada.periodoBancoMeses +
                    versaoJornada.periodoBancoAnos
        if (versaoJornada.bancoHorasHabilitado && periodoBancoTotal == 0) {
            erros.add(ErroValidacao.PeriodoBancoInvalido)
        }

        // Validação de carga horária diária (1 a 24 horas = 60 a 1440 minutos)
        if (versaoJornada.cargaHorariaDiariaMinutos !in 60..1440) {
            erros.add(ErroValidacao.CargaHorariaInvalida)
        }

        // Validação de turno máximo (1 a 12 horas = 60 a 720 minutos)
        if (versaoJornada.turnoMaximoMinutos !in 60..720) {
            erros.add(ErroValidacao.TurnoMaximoInvalido)
        }

        // Validação de datas
        if (versaoJornada.dataFim != null && versaoJornada.dataFim.isBefore(versaoJornada.dataInicio)) {
            erros.add(ErroValidacao.DataFimAnteriorInicio)
        }

        return if (erros.isEmpty()) {
            ResultadoValidacao.Valido
        } else {
            ResultadoValidacao.Invalido(erros)
        }
    }
}
