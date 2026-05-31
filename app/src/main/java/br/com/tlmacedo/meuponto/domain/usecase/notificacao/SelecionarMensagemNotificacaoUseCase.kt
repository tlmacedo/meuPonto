package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.CatalogoMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.MensagemNotificacaoRenderizada
import br.com.tlmacedo.meuponto.domain.model.notificacao.ModeloMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.VariaveisMensagemNotificacao
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.absoluteValue
import kotlin.random.Random

class SelecionarMensagemNotificacaoUseCase @Inject constructor() {

    fun selecionarAleatoria(
        tipo: TipoNotificacaoPonto,
        variaveis: VariaveisMensagemNotificacao,
        random: Random = Random.Default
    ): MensagemNotificacaoRenderizada {
        val modelos = modelosPorTipo(tipo)
        return modelos[random.nextInt(modelos.size)].renderizar(variaveis)
    }

    fun selecionarEstavel(
        tipo: TipoNotificacaoPonto,
        variaveis: VariaveisMensagemNotificacao,
        chave: String
    ): MensagemNotificacaoRenderizada {
        val modelos = modelosPorTipo(tipo)
        val index = chave.hashCode().absoluteValue % modelos.size
        return modelos[index].renderizar(variaveis)
    }

    fun tipoParaLembrete(
        tipo: TipoNotificacaoDia,
        offsetMinutos: Int
    ): TipoNotificacaoPonto =
        when (tipo) {
            TipoNotificacaoDia.INICIO -> when {
                offsetMinutos < 0 -> TipoNotificacaoPonto.ENTRADA_ANTES
                offsetMinutos > 0 -> TipoNotificacaoPonto.ENTRADA_DEPOIS
                else -> TipoNotificacaoPonto.ENTRADA_NO_HORARIO
            }

            TipoNotificacaoDia.INTERVALO -> when {
                offsetMinutos < 0 -> TipoNotificacaoPonto.SAIDA_INTERVALO_ANTES
                offsetMinutos > 0 -> TipoNotificacaoPonto.SAIDA_INTERVALO_DEPOIS
                else -> TipoNotificacaoPonto.SAIDA_INTERVALO_NO_HORARIO
            }

            TipoNotificacaoDia.RETORNO -> when {
                offsetMinutos < 0 -> TipoNotificacaoPonto.VOLTA_INTERVALO_ANTES
                offsetMinutos > 0 -> TipoNotificacaoPonto.VOLTA_INTERVALO_DEPOIS
                else -> TipoNotificacaoPonto.VOLTA_INTERVALO_NO_HORARIO
            }

            TipoNotificacaoDia.SAIDA -> when {
                offsetMinutos < 0 -> TipoNotificacaoPonto.SAIDA_CASA_ANTES
                offsetMinutos > 0 -> TipoNotificacaoPonto.SAIDA_CASA_DEPOIS
                else -> TipoNotificacaoPonto.SAIDA_CASA_NO_HORARIO
            }

            TipoNotificacaoDia.TURNO_MAXIMO -> TipoNotificacaoPonto.TURNO_MAXIMO_SEM_INTERVALO_PROXIMO
            TipoNotificacaoDia.JORNADA_MAXIMA -> TipoNotificacaoPonto.JORNADA_MAXIMA_PROXIMA
        }

    fun chaveEstavel(
        data: LocalDate,
        tipo: TipoNotificacaoPonto,
        offsetMinutos: Int
    ): String = "${data}|${tipo.name}|$offsetMinutos"

    private fun modelosPorTipo(tipo: TipoNotificacaoPonto): List<ModeloMensagemNotificacao> =
        CatalogoMensagensNotificacao.porTipo(tipo).ifEmpty {
            error("Nenhuma mensagem cadastrada para $tipo")
        }

    private fun ModeloMensagemNotificacao.renderizar(
        variaveis: VariaveisMensagemNotificacao
    ): MensagemNotificacaoRenderizada =
        MensagemNotificacaoRenderizada(
            tipo = tipo,
            titulo = titulo.renderizar(variaveis),
            corpo = corpo.renderizar(variaveis),
            severidade = severidade,
            acaoPrincipal = acaoPrincipal,
            acaoSecundaria = acaoSecundaria
        )

    private fun String.renderizar(variaveis: VariaveisMensagemNotificacao): String =
        replace("{nome}", variaveis.nome)
            .replace("{horarioEntrada}", variaveis.horarioEntrada)
            .replace("{horarioSaidaIntervalo}", variaveis.horarioSaidaIntervalo)
            .replace("{horarioVoltaIntervalo}", variaveis.horarioVoltaIntervalo)
            .replace("{horarioSaida}", variaveis.horarioSaida)
            .replace("{minutos}", variaveis.minutos)
            .replace("{saldoDia}", variaveis.saldoDia)
            .replace("{saldoBanco}", variaveis.saldoBanco)
            .replace("{tempoTrabalhado}", variaveis.tempoTrabalhado)
            .replace("{tempoRestante}", variaveis.tempoRestante)
            .replace("{tempoIntervalo}", variaveis.tempoIntervalo)
            .replace("{limiteTurnoSemIntervalo}", variaveis.limiteTurnoSemIntervalo)
            .replace("{limiteJornadaDia}", variaveis.limiteJornadaDia)
            .replace("{tempoDescansoEntreJornadas}", variaveis.tempoDescansoEntreJornadas)
            .replace("{proximaEntradaPermitida}", variaveis.proximaEntradaPermitida)
            .replace("{empresaApelido}", variaveis.empresaApelido)
}
