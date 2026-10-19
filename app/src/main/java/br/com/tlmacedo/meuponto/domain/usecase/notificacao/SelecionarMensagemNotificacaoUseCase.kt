package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.CatalogoMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.MensagemNotificacaoRenderizada
import br.com.tlmacedo.meuponto.domain.model.notificacao.ModeloMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoPonto
import br.com.tlmacedo.meuponto.domain.model.notificacao.TomMensagensNotificacao
import br.com.tlmacedo.meuponto.domain.model.notificacao.VariaveisMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.repository.CatalogoMensagensProvider
import java.time.LocalDate
import javax.inject.Inject
import kotlin.random.Random

class SelecionarMensagemNotificacaoUseCase @Inject constructor(
    private val catalogo: CatalogoMensagensProvider
) {

    fun selecionarAleatoria(
        tipo: TipoNotificacaoPonto,
        variaveis: VariaveisMensagemNotificacao,
        random: Random = Random.Default,
        tom: TomMensagensNotificacao = TomMensagensNotificacao.MISTURAR
    ): MensagemNotificacaoRenderizada =
        RegrasEscolhaMensagem.escolherAleatoria(candidatas(tipo, tom), random).renderizar(variaveis)

    fun selecionarEstavel(
        tipo: TipoNotificacaoPonto,
        variaveis: VariaveisMensagemNotificacao,
        chave: String,
        tom: TomMensagensNotificacao = TomMensagensNotificacao.MISTURAR
    ): MensagemNotificacaoRenderizada =
        RegrasEscolhaMensagem.escolherEstavel(candidatas(tipo, tom), chave).renderizar(variaveis)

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
            TipoNotificacaoDia.ENTRE_JORNADAS -> TipoNotificacaoPonto.ENTRE_JORNADAS
        }

    fun chaveEstavel(
        data: LocalDate,
        tipo: TipoNotificacaoPonto,
        offsetMinutos: Int
    ): String = "${data}|${tipo.name}|$offsetMinutos"

    private fun candidatas(
        tipo: TipoNotificacaoPonto,
        tom: TomMensagensNotificacao
    ): List<ModeloMensagemNotificacao> =
        catalogo.candidatas(tipo, tom).ifEmpty {
            // Defesa: o contrato do provider é nunca devolver vazio; a reserva embutida tem 8 por tipo.
            CatalogoMensagensNotificacao.porTipo(tipo)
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
