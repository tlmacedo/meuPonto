package br.com.tlmacedo.meuponto.domain.usecase.notificacao

import br.com.tlmacedo.meuponto.domain.model.notificacao.NotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.StatusNotificacaoDia
import br.com.tlmacedo.meuponto.domain.model.notificacao.TipoNotificacaoDia
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PreferenciasRepository
import br.com.tlmacedo.meuponto.domain.service.LembreteAlarmScheduler
import br.com.tlmacedo.meuponto.domain.service.LembreteWorkCanceller
import br.com.tlmacedo.meuponto.domain.usecase.ponto.ObterResumoDiaCompletoUseCase
import timber.log.Timber
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

class OrquestrarLembretesDiaUseCase @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val empregoRepository: EmpregoRepository,
    private val obterResumoDiaCompleto: ObterResumoDiaCompletoUseCase,
    private val notificacaoDiaRepository: NotificacaoDiaRepository,
    private val alarmScheduler: LembreteAlarmScheduler,
    private val lembreteWorkCanceller: LembreteWorkCanceller,
    private val clock: Clock
) {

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

        val config = preferenciasRepository.obterConfiguracaoNotificacoes()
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

        fun registrar(
            tipo: TipoNotificacaoDia,
            horario: LocalDateTime?,
            mensagem: String,
            ativo: Boolean,
            motivoCancelado: String? = null
        ) {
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
                mensagem = mensagem,
                status = status,
                motivo = motivo
            )
            notificacoes += notificacao
            if (status == StatusNotificacaoDia.AGENDADA && horario != null) {
                alarmScheduler.agendar(tipo, empId, horario, mensagem)
            }
        }

        val inicio = contexto.entradaIdeal?.let { data.atTime(it) }
        val pontoAntesInicio = inicio != null && pontos.any { !it.dataHora.isAfter(inicio) }
        registrar(
            tipo = TipoNotificacaoDia.INICIO,
            horario = inicio,
            mensagem = "Bom dia $apelido, vamos começar a trabalhar!",
            ativo = config.horaComecaAtivo,
            motivoCancelado = when {
                pontoAntesInicio -> "Já existe registro antes do início da jornada"
                pontos.isNotEmpty() -> "Jornada já iniciada"
                else -> null
            }
        )

        val entradaIdeal = contexto.entradaIdeal
        val saidaIntervaloIdeal = contexto.saidaIntervaloIdeal
        val entradaReal = pontos.getOrNull(0)?.hora
        val horarioIntervalo =
            if (entradaReal != null && entradaIdeal != null && saidaIntervaloIdeal != null) {
                val offset = Duration.between(entradaIdeal, entradaReal).toMinutes()
                data.atTime(saidaIntervaloIdeal.plusMinutes(offset))
            } else {
                null
            }
        registrar(
            tipo = TipoNotificacaoDia.INTERVALO,
            horario = horarioIntervalo,
            mensagem = "Olá $apelido, lembrando você, para não esquecer de se alimentar",
            ativo = config.horaIntervaloAtivo,
            motivoCancelado = when {
                pontos.isEmpty() -> "Aguardando registro de entrada"
                pontos.size >= 2 -> "Saída para intervalo já registrada"
                else -> null
            }
        )

        val antecedenciaRetorno = config.horaRetornarAntecedenciaMinutos.coerceAtLeast(0)
        val horarioRetorno = pontos.getOrNull(1)?.hora?.let { saidaAlmoco ->
            data.atTime(saidaAlmoco)
                .plusMinutes(contexto.intervaloMinimoMinutos.toLong())
                .minusMinutes(antecedenciaRetorno.toLong())
        }
        registrar(
            tipo = TipoNotificacaoDia.RETORNO,
            horario = horarioRetorno,
            mensagem = "Olá $apelido, está faltando ${formatarMinutos(antecedenciaRetorno)}, para acabar o seu horário de almoço",
            ativo = config.horaRetornarAtivo,
            motivoCancelado = when {
                pontos.size < 2 -> "Aguardando saída para almoço"
                pontos.size >= 3 -> "Retorno do almoço já registrado"
                else -> null
            }
        )

        val antecedenciaSaida = config.horaIrCasaAntecedenciaMinutos.coerceAtLeast(0)
        val horarioSaida = calcularHorarioSaida(
            data,
            pontos.map { it.hora },
            contexto.jornadaDoDiaMinutos,
            contexto.intervaloMinimoMinutos,
            contexto.toleranciaVoltaIntervaloMinutos
        )
            ?.minusMinutes(antecedenciaSaida.toLong())
        val amanhaUtil =
            runCatching { obterResumoDiaCompleto(empId, data.plusDays(1)).isDiaUtil }.getOrDefault(
                false
            )
        val sufixo = if (amanhaUtil) " não se preocupe que amanhã tem mais" else ""
        registrar(
            tipo = TipoNotificacaoDia.SAIDA,
            horario = horarioSaida,
            mensagem = "$apelido, está chegando o horário de ir para casa. Preparar para sair em ${
                formatarMinutos(
                    antecedenciaSaida
                )
            }$sufixo",
            ativo = config.horaIrCasaAtivo,
            motivoCancelado = when {
                pontos.size < 3 -> "Aguardando retorno do almoço"
                pontos.size >= 4 && pontos.size % 2 == 0 -> "Saída final já registrada"
                else -> null
            }
        )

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
