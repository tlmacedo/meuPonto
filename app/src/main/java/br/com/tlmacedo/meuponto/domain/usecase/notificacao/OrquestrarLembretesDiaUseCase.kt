package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.NotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.StatusNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.VariaveisMensagemNotificacao
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.service.LembreteWorkCanceller
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto
import timber.log.Timber
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class OrquestrarLembretesDiaUseCase @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val empregoRepository: EmpregoRepository,
    private val obterResumoDiaCompleto: ObterResumoDiaCompletoUseCase,
    private val notificacaoDiaRepository: NotificacaoDiaRepository,
    private val alarmScheduler: LembreteAlarmScheduler,
    private val lembreteWorkCanceller: LembreteWorkCanceller,
    private val selecionarMensagem: SelecionarMensagemNotificacaoUseCase,
    private val clock: Clock
) {

    private val formatadorHora = DateTimeFormatter.ofPattern("HH:mm")

    suspend operator fun invoke(
        empregoId: Long? = null,
        data: LocalDate = LocalDate.now(clock)
    ) {
        if (data != LocalDate.now(clock)) return

        alarmScheduler.cancelarTodos()
        lembreteWorkCanceller.cancelarWorkersLegados()

        val empId = empregoId
            ?: preferenciasRepository.obterEmpregoAtivoId()
            ?: empregoRepository.buscarAtivos().firstOrNull()?.id

        if (empId == null) {
            salvarIndisponivel(data, "Nenhum emprego ativo")
            return
        }

        val config = preferenciasRepository.obterConfiguracaoNotificacoes(empId)
        if (!preferenciasRepository.isNotificacoesHabilitadas()) {
            salvarIndisponivel(data, "Notificações desativadas")
            return
        }

        val resumo = runCatching { obterResumoDiaCompleto(empId, data) }
            .onFailure { Timber.e(it, "Erro ao montar resumo para notificações do dia") }
            .getOrNull()

        if (resumo == null) {
            salvarIndisponivel(data, "Não foi possível carregar a jornada do dia")
            return
        }

        val contexto = resumo.contextoJornadaDia
        if (!resumo.isDiaUtil || contexto == null) {
            salvarIndisponivel(data, "Dia sem jornada útil")
            return
        }

        val pontos = resumo.pontos.sortedBy { it.dataHora }
        val apelido = preferenciasRepository.obterApelidoUsuario()
            ?.takeIf { it.isNotBlank() }
            ?: "Tudo bem"
        val agora = LocalDateTime.now(clock)
        val notificacoes = mutableListOf<NotificacaoDia>()
        val variaveisBase = variaveisBase(apelido, resumo)

        fun registrar(
            tipo: TipoNotificacaoDia,
            horarioBase: LocalDateTime?,
            ativo: Boolean,
            motivoCancelado: String? = null,
            offset: Int = 0,
            variaveis: VariaveisMensagemNotificacao = variaveisBase
        ) {
            val horario = horarioBase?.plusMinutes(offset.toLong())
            val tipoMensagem = selecionarMensagem.tipoParaLembrete(tipo, offset)
            val variaveisRender = variaveis.copy(minutos = formatarMinutos(kotlin.math.abs(offset)))
            val mensagem = selecionarMensagem.selecionarEstavel(
                tipo = tipoMensagem,
                variaveis = variaveisRender,
                chave = selecionarMensagem.chaveEstavel(data, tipoMensagem, offset)
            )
            val status = when {
                !ativo -> StatusNotificacaoDia.INDISPONIVEL
                motivoCancelado != null -> StatusNotificacaoDia.CANCELADA
                horario == null -> StatusNotificacaoDia.INDISPONIVEL
                !horario.isAfter(agora) -> StatusNotificacaoDia.INDISPONIVEL
                !alarmScheduler.podeAgendarExato() -> StatusNotificacaoDia.INDISPONIVEL
                else -> StatusNotificacaoDia.AGENDADA
            }
            val motivo = when {
                !ativo -> "Lembrete desativado"
                motivoCancelado != null -> motivoCancelado
                horario == null -> "Horário não configurado"
                !horario.isAfter(agora) -> "Horário já passou"
                !alarmScheduler.podeAgendarExato() -> "Permissão de alarme exato indisponível"
                else -> null
            }
            val notificacao = NotificacaoDia(
                tipo = tipo,
                data = data,
                horario = horario,
                mensagem = mensagem.corpo,
                status = status,
                motivo = motivo,
                tipoMensagem = tipoMensagem,
                titulo = mensagem.titulo,
                acoes = mensagem.acoes
            )
            notificacoes += notificacao
            if (status == StatusNotificacaoDia.AGENDADA && horario != null) {
                alarmScheduler.agendar(tipo, empId, horario, mensagem, offset)
            }
        }

        val inicio = contexto.entradaIdeal?.let { data.atTime(it) }
        val pontoAntesInicio = inicio != null && pontos.any { !it.dataHora.isAfter(inicio) }
        offsets(
            config.entradaAntesMinutos,
            config.entradaNoHorarioAtivo,
            config.entradaDepoisMinutos
        )
            .forEach { offset ->
                registrar(
                    tipo = TipoNotificacaoDia.INICIO,
                    horarioBase = inicio,
                    ativo = config.horaComecaAtivo,
                    motivoCancelado = when {
                        pontoAntesInicio -> "Já existe registro antes do início da jornada"
                        pontos.isNotEmpty() -> "Jornada já iniciada"
                        else -> null
                    },
                    offset = offset
                )
            }

        val entradaIdeal = contexto.entradaIdeal
        val saidaIntervaloIdeal = contexto.saidaIntervaloIdeal
        val entradaReal = pontos.getOrNull(0)?.hora
        val horarioIntervalo =
            if (entradaReal != null && entradaIdeal != null && saidaIntervaloIdeal != null) {
                val offsetEntrada = Duration.between(entradaIdeal, entradaReal).toMinutes()
                data.atTime(saidaIntervaloIdeal.plusMinutes(offsetEntrada))
            } else {
                null
            }
        offsets(
            config.intervaloAntesMinutos,
            config.intervaloNoHorarioAtivo,
            config.intervaloDepoisMinutos
        )
            .forEach { offset ->
                registrar(
                    tipo = TipoNotificacaoDia.INTERVALO,
                    horarioBase = horarioIntervalo,
                    ativo = config.horaIntervaloAtivo,
                    motivoCancelado = when {
                        pontos.isEmpty() -> "Aguardando registro de entrada"
                        pontos.size >= 2 -> "Saída para intervalo já registrada"
                        else -> null
                    },
                    offset = offset
                )
            }

        val horarioRetornoBase = pontos.getOrNull(1)?.hora?.let { saidaAlmoco ->
            data.atTime(saidaAlmoco)
                .plusMinutes(contexto.intervaloMinimoMinutos.toLong())
        }
        val retornoOffsets = offsets(
            antesMinutos = config.retornoAntesMinutos,
            noHorario = config.retornoNoHorarioAtivo,
            depoisMinutos = config.retornoDepoisMinutos
        )
        val podeAgendarRetorno = config.horaRetornarAtivo &&
            pontos.size == 2 &&
                horarioRetornoBase != null

        if (podeAgendarRetorno) {
            retornoOffsets.forEach { offset ->
                registrar(
                    tipo = TipoNotificacaoDia.RETORNO,
                    horarioBase = horarioRetornoBase,
                    ativo = true,
                    offset = offset,
                    variaveis = variaveisBase.copy(
                        horarioVoltaIntervalo = horarioRetornoBase!!.toLocalTime()
                            .format(formatadorHora)
                    )
                )
            }
        } else if (config.horaRetornarAtivo) {
            registrar(
                tipo = TipoNotificacaoDia.RETORNO,
                horarioBase = null,
                ativo = true,
                motivoCancelado = when {
                    pontos.size < 2 -> "Aguardando saída para almoço"
                    pontos.size >= 3 -> "Retorno do almoço já registrado"
                    else -> "Não foi possível calcular o horário"
                }
            )
        }

        val horarioSaidaBase = calcularHorarioSaida(
            data,
            pontos.map { it.hora },
            contexto.jornadaDoDiaMinutos,
            contexto.intervaloMinimoMinutos,
            contexto.toleranciaVoltaIntervaloMinutos
        )
        val saidaOffsets = offsets(
            antesMinutos = config.saidaAntesMinutos,
            noHorario = config.saidaNoHorarioAtivo,
            depoisMinutos = config.saidaDepoisMinutos
        )
        val podeAgendarSaida = config.horaIrCasaAtivo &&
            pontos.size >= 3 &&
            pontos.size % 2 == 1 &&
            horarioSaidaBase != null

        if (podeAgendarSaida) {
            saidaOffsets.forEach { offset ->
                registrar(
                    tipo = TipoNotificacaoDia.SAIDA,
                    horarioBase = horarioSaidaBase,
                    ativo = true,
                    offset = offset,
                    variaveis = variaveisBase.copy(
                        horarioSaida = horarioSaidaBase!!.toLocalTime().format(formatadorHora)
                    )
                )
            }
        } else if (config.horaIrCasaAtivo) {
            registrar(
                tipo = TipoNotificacaoDia.SAIDA,
                horarioBase = null,
                ativo = true,
                motivoCancelado = when {
                    pontos.size < 3 -> "Aguardando retorno do almoço"
                    pontos.size >= 4 && pontos.size % 2 == 0 -> "Saída final já registrada"
                    else -> "Não foi possível calcular o horário"
                }
            )
        }

        notificacaoDiaRepository.salvar(data, notificacoes)
    }

    private suspend fun salvarIndisponivel(data: LocalDate, motivo: String) {
        notificacaoDiaRepository.salvar(
            data,
            TipoNotificacaoDia.entries.map { tipo ->
                NotificacaoDia(
                    tipo = tipo,
                    data = data,
                    horario = null,
                    mensagem = "",
                    status = StatusNotificacaoDia.INDISPONIVEL,
                    motivo = motivo
                )
            }
        )
    }

    private fun offsets(antesMinutos: Int, noHorario: Boolean, depoisMinutos: Int): List<Int> =
        buildList {
            if (antesMinutos > 0) add(-antesMinutos)
            if (noHorario) add(0)
            if (depoisMinutos > 0) add(depoisMinutos)
        }.ifEmpty { listOf(0) }

    private fun variaveisBase(
        apelido: String,
        resumo: ResumoDiaCompleto
    ): VariaveisMensagemNotificacao {
        val contexto = resumo.contextoJornadaDia
        return VariaveisMensagemNotificacao(
            nome = apelido,
            horarioEntrada = contexto?.entradaIdeal?.format(formatadorHora) ?: "--:--",
            horarioSaidaIntervalo = contexto?.saidaIntervaloIdeal?.format(formatadorHora)
                ?: "--:--",
            horarioVoltaIntervalo = contexto?.voltaIntervaloIdeal?.format(formatadorHora)
                ?: "--:--",
            horarioSaida = contexto?.saidaIdeal?.format(formatadorHora) ?: "--:--",
            saldoDia = resumo.saldoDiaFormatado,
            tempoTrabalhado = formatarMinutos(resumo.horasTrabalhadasMinutos),
            tempoIntervalo = formatarMinutos(contexto?.intervaloMinimoMinutos ?: 0),
            limiteTurnoSemIntervalo = formatarMinutos(contexto?.turnoMaximoMinutos ?: 0),
            limiteJornadaDia = formatarMinutos(contexto?.jornadaMaximaDiariaMinutos ?: 0),
            empresaApelido = contexto?.emprego?.nomeExibicao ?: "seu trabalho"
        )
    }

    private fun calcularHorarioSaida(
        data: LocalDate,
        horas: List<LocalTime>,
        jornadaMinutos: Int,
        intervaloMinimo: Int,
        toleranciaIntervalo: Int
    ): LocalDateTime? {
        val entrada = horas.getOrNull(0) ?: return null
        val saidaAlmoco = horas.getOrNull(1) ?: return null
        val voltaAlmoco = horas.getOrNull(2) ?: return null
        val pausaReal =
            Duration.between(saidaAlmoco, voltaAlmoco).toMinutes().toInt().coerceAtLeast(0)
        val pausaConsiderada = if (
            pausaReal >= intervaloMinimo &&
            pausaReal <= intervaloMinimo + toleranciaIntervalo
        ) {
            intervaloMinimo
        } else {
            pausaReal
        }
        return data.atTime(entrada)
            .plusMinutes(jornadaMinutos.toLong())
            .plusMinutes(pausaConsiderada.toLong())
    }

    private fun formatarMinutos(minutos: Int): String =
        when {
            minutos <= 0 -> "0 minutos"
            minutos == 1 -> "1 minuto"
            minutos < 60 -> "$minutos minutos"
            minutos % 60 == 0 -> "${minutos / 60}h"
            else -> "${minutos / 60}h ${minutos % 60}min"
        }
}
