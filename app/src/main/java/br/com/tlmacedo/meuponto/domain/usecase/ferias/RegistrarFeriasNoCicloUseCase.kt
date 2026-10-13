package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.CodigoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ResultadoValidacaoFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.CriarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.ResultadoCriarAusencia
import java.time.LocalDate
import javax.inject.Inject

sealed class ResultadoRegistroFerias {
    data class Sucesso(val ausencia: Ausencia, val ciclo: CicloFerias) : ResultadoRegistroFerias()
    data class Recusado(val validacao: ResultadoValidacaoFerias) : ResultadoRegistroFerias()
    data class Erro(val mensagem: String) : ResultadoRegistroFerias()
}

/** Registra um período de gozo de férias ligado a um ciclo, aplicando as regras da CLT no domínio. */
class RegistrarFeriasNoCicloUseCase @Inject constructor(
    private val periodoRepository: PeriodoAquisitivoRepository,
    private val ausenciaRepository: AusenciaRepository,
    private val criarAusencia: CriarAusenciaUseCase
) {
    /**
     * @param hoje reservado (a regra não distingue cadastro retroativo de futuro); mantido na assinatura
     *   para os chamadores e testes fixarem a data.
     */
    @Suppress("UNUSED_PARAMETER")
    suspend operator fun invoke(
        ciclo: CicloFerias,
        inicio: LocalDate,
        fim: LocalDate,
        ehDescansoOuFeriado: (LocalDate) -> Boolean,
        observacao: String? = null,
        hoje: LocalDate = LocalDate.now()
    ): ResultadoRegistroFerias {
        if (ciclo.estaIgnorado) return ResultadoRegistroFerias.Erro("Este ciclo está ignorado. Reative-o para lançar férias.")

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
                    "Estas datas se sobrepõem a outras férias já registradas."
                )
            )
        }

        val frac = RegrasFerias.validarFracionamento(intervalos, direito, ciclo.diasVendidos)
        if (frac.bloqueia) return ResultadoRegistroFerias.Recusado(frac)
        val ini = RegrasFerias.validarInicio(inicio, ehDescansoOuFeriado)
        if (ini.bloqueia) return ResultadoRegistroFerias.Recusado(ini)

        // O ciclo pode ter sido removido (ex.: backup restaurado com a tela aberta): vira erro, nunca exceção.
        val gravado = try {
            if (ciclo.id == null) periodoRepository.salvar(ciclo) else ciclo
        } catch (e: IllegalStateException) {
            return ResultadoRegistroFerias.Erro(MENSAGEM_CICLO_INEXISTENTE)
        }
        val resultado = criarAusencia(
            Ausencia(
                empregoId = ciclo.empregoId, tipo = TipoAusencia.Ferias, dataInicio = inicio, dataFim = fim,
                observacao = observacao, periodoAquisitivoId = gravado.id,
                dataInicioPeriodoAquisitivo = gravado.inicioAquisitivo,
                dataFimPeriodoAquisitivo = gravado.fimAquisitivo
            )
        )
        return when (resultado) {
            is ResultadoCriarAusencia.Sucesso -> ResultadoRegistroFerias.Sucesso(resultado.ausencia, gravado)
            is ResultadoCriarAusencia.Erro -> ResultadoRegistroFerias.Erro(resultado.mensagem)
        }
    }
}

internal const val MENSAGEM_CICLO_INEXISTENTE =
    "Este ciclo não existe mais (os dados podem ter sido restaurados). Atualize a tela e tente novamente."
