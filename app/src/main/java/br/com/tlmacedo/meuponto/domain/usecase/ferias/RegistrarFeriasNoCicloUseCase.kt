package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ResultadoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.CriarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoCriarAusencia
import java.time.LocalDate
import javax.inject.Inject

sealed class ResultadoRegistroFerias {
    data class Sucesso(val ausencia: Ausencia, val ciclo: CicloFerias) : ResultadoRegistroFerias()
    data class Recusado(val validacao: ResultadoValidacaoFerias) : ResultadoRegistroFerias()

    /**
     * Aviso do art. 134 §3º (início nos 2 dias antes de descanso/feriado): nada foi gravado; a tela
     * faz a pergunta de confirmação (`dom_ferias_confirmar_inicio_proximo_descanso`) e reenvia com `confirmarInicioProximoDescanso`.
     */
    data class ConfirmarInicioProximoDescanso(val validacao: ResultadoValidacaoFerias) : ResultadoRegistroFerias()
    data class Erro(val texto: TextoDominio) : ResultadoRegistroFerias()

    /**
     * Transitório (C-88): a criação da ausência ainda devolve a frase pronta; repassada como veio. Some
     * quando os casos de uso de ausência devolverem `TextoDominio` (PR 16) e este erro virar [Erro].
     */
    data class ErroDaAusencia(val mensagem: String) : ResultadoRegistroFerias()
}

/** Registra um período de gozo de férias ligado a um ciclo, aplicando as regras da CLT no domínio. */
class RegistrarFeriasNoCicloUseCase @Inject constructor(
    private val periodoRepository: PeriodoAquisitivoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val criarAusencia: CriarAusenciaUseCase
) {
    /**
     * @param hoje data de referência que distingue cadastro retroativo (fim anterior a hoje, fato
     *   histórico) de férias futuras ou em curso; os chamadores e testes podem fixá-la.
     * @param exibirContadorFerias opção do formulário de ausência (card de contagem regressiva na Home);
     *   o Criar só a mantém para férias com início futuro.
     * @param confirmarInicioProximoDescanso o usuário já confirmou o aviso do art. 134 §3º: o app registra
     *   o que o empregador decidiu; sem confirmação devolve [ResultadoRegistroFerias.ConfirmarInicioProximoDescanso].
     */
    suspend operator fun invoke(
        ciclo: CicloFerias,
        inicio: LocalDate,
        fim: LocalDate,
        ehDescansoOuFeriado: (LocalDate) -> Boolean,
        observacao: String? = null,
        hoje: LocalDate = LocalDate.now(),
        exibirContadorFerias: Boolean = false,
        confirmarInicioProximoDescanso: Boolean = false
    ): ResultadoRegistroFerias = try {
        registrar(ciclo, inicio, fim, ehDescansoOuFeriado, observacao, hoje, exibirContadorFerias, confirmarInicioProximoDescanso)
    } catch (e: Exception) {
        ResultadoRegistroFerias.Erro(textoDeFalha(TextoFerias.FALHA_REGISTRAR, e))
    }

    private suspend fun registrar(
        cicloDaTela: CicloFerias,
        inicio: LocalDate,
        fim: LocalDate,
        ehDescansoOuFeriado: (LocalDate) -> Boolean,
        observacao: String?,
        hoje: LocalDate,
        exibirContadorFerias: Boolean,
        confirmarInicioProximoDescanso: Boolean
    ): ResultadoRegistroFerias {
        // Relê o ciclo gravado: a tela pode ter venda/ajuste/ignorar mais antigos.
        val ciclo = periodoRepository.resolverCicloAtual(cicloDaTela)
            ?: return ResultadoRegistroFerias.Erro(TextoFerias.CICLO_INEXISTENTE.texto())
        if (ciclo.estaIgnorado) return ResultadoRegistroFerias.Erro(TextoFerias.CICLO_IGNORADO.texto())

        val ativas = ausenciaRepository.buscarAtivasPorEmprego(ciclo.empregoId)
        // Faltas: ajuste manual do ciclo ou contagem automática das injustificadas no período aquisitivo.
        val faltas = ciclo.faltasAjuste ?: CalcularSaldoCiclo.contarFaltas(ciclo, ativas)
        val direito = RegrasFerias.diasDeDireito(faltas)
        val existentes = ciclo.id?.let { ausenciaRepository.buscarFeriasDoPeriodo(it) }.orEmpty()
        val intervalos = existentes.map { IntervaloFerias(it.dataInicio, it.dataFim) } + IntervaloFerias(inicio, fim)

        // Sobreposição com férias de QUALQUER ciclo do mesmo emprego (o Criar também valida, mas aqui sai a mensagem do domínio).
        val idsExistentes = existentes.map { it.id }.toSet()
        val outras = ativas.filter { it.tipo == TipoAusencia.Ferias && it.id !in idsExistentes }
        if (outras.any { !(it.dataFim < inicio || it.dataInicio > fim) }) {
            return ResultadoRegistroFerias.Recusado(
                ResultadoValidacaoFerias(
                    CodigoValidacaoFerias.SOBREPOSICAO,
                    TextoFerias.SOBREPOE_OUTRAS_FERIAS.texto()
                )
            )
        }

        val frac = RegrasFerias.validarFracionamento(intervalos, direito, ciclo.diasVendidos)
        if (frac.bloqueia) return ResultadoRegistroFerias.Recusado(frac)
        // Art. 134 par. 3 trata de programar o início; férias já gozadas (fim anterior a hoje) são fato histórico.
        // É aviso com confirmação, não bloqueio: o app registra o que o empregador já decidiu.
        if (!fim.isBefore(hoje) && !confirmarInicioProximoDescanso) {
            val ini = RegrasFerias.validarInicio(inicio, ehDescansoOuFeriado)
            if (ini.bloqueia) return ResultadoRegistroFerias.ConfirmarInicioProximoDescanso(ini)
        }

        val gravado = if (ciclo.id == null) periodoRepository.salvar(ciclo) else ciclo
        val resultado = criarAusencia(
            Ausencia(
                empregoId = ciclo.empregoId, tipo = TipoAusencia.Ferias, dataInicio = inicio, dataFim = fim,
                observacao = observacao, periodoAquisitivoId = gravado.id,
                dataInicioPeriodoAquisitivo = gravado.inicioAquisitivo,
                dataFimPeriodoAquisitivo = gravado.fimAquisitivo,
                exibirContadorFerias = exibirContadorFerias
            )
        )
        return when (resultado) {
            is ResultadoCriarAusencia.Sucesso -> ResultadoRegistroFerias.Sucesso(resultado.ausencia, gravado)
            is ResultadoCriarAusencia.Erro -> ResultadoRegistroFerias.ErroDaAusencia(resultado.mensagem)
        }
    }
}
