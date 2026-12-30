// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/AtualizarAusenciaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.IntervaloFerias
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.comoArgumento
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ferias.CalcularSaldoCiclo
import br.com.tlmacedo.meuponto.domain.usecase.ferias.RegrasFerias
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ResultadoValidacaoSobreposicao
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ValidarSobreposicaoAusenciaUseCase
import java.time.LocalDateTime
import kotlin.coroutines.cancellation.CancellationException
import timber.log.Timber
import javax.inject.Inject

/**
 * Resultado da atualização de ausência.
 */
sealed class ResultadoAtualizarAusencia {
    data class Sucesso(val ausencia: Ausencia) : ResultadoAtualizarAusencia()
    /** [texto]: a frase do erro, por chave (C-88); quem mostra resolve no idioma do app. */
    data class Erro(val texto: TextoDominio) : ResultadoAtualizarAusencia()
}

/**
 * Caso de uso para atualizar uma ausência existente.
 *
 * @author Thiago
 * @since 4.0.0
 */
class AtualizarAusenciaUseCase @Inject constructor(
    private val ausenciaRepository: AusenciaRepository,
    private val validarSobreposicaoUseCase: ValidarSobreposicaoAusenciaUseCase,
    private val periodoAquisitivoRepository: PeriodoAquisitivoRepository
) {

    /**
     * Atualiza uma ausência existente.
     *
     * @param ausencia Ausência com dados atualizados
     * @return Resultado da operação
     */
    suspend operator fun invoke(ausencia: Ausencia): ResultadoAtualizarAusencia {
        // Validação: ID deve existir
        if (ausencia.id <= 0) {
            return ResultadoAtualizarAusencia.Erro(TextoAusencia.ID_NAO_INFORMADO.texto())
        }

        // Validação: data fim >= data início
        if (ausencia.dataFim < ausencia.dataInicio) {
            return ResultadoAtualizarAusencia.Erro(TextoAusencia.DATA_FIM_ANTERIOR.texto())
        }

        // Validação: verificar se existe
        val ausenciaExistente = ausenciaRepository.buscarPorId(ausencia.id)
        if (ausenciaExistente == null) {
            return ResultadoAtualizarAusencia.Erro(TextoAusencia.NAO_ENCONTRADA.texto())
        }

        // Validação: verificar sobreposição (excluindo a própria ausência)
        val resultadoSobreposicao = validarSobreposicaoUseCase(
            empregoId = ausencia.empregoId,
            dataInicio = ausencia.dataInicio,
            dataFim = ausencia.dataFim,
            excluirId = ausencia.id
        )

        if (resultadoSobreposicao is ResultadoValidacaoSobreposicao.Sobreposicao) {
            return ResultadoAtualizarAusencia.Erro(resultadoSobreposicao.texto)
        }

        // Validação CLT: férias ligadas a um ciclo respeitam o fracionamento com as datas novas
        val erroFerias = if (mudouAlgoRelevanteParaFerias(ausenciaExistente, ausencia)) validarFeriasDoCiclo(ausencia) else null
        if (erroFerias != null) {
            return ResultadoAtualizarAusencia.Erro(erroFerias)
        }

        // Atualizar
        val ausenciaAtualizada = ausencia.copy(
            atualizadoEm = LocalDateTime.now()
        )

        return try {
            ausenciaRepository.atualizar(ausenciaAtualizada)
            ResultadoAtualizarAusencia.Sucesso(ausenciaAtualizada)
        } catch (e: Exception) {
            ResultadoAtualizarAusencia.Erro(TextoAusencia.ATUALIZAR_FALHOU.texto(e.comoArgumento()))
        }
    }

    /**
     * Para férias ativas ligadas a um ciclo, valida o fracionamento (art. 134) das datas novas contra
     * as OUTRAS férias do ciclo (exclui a própria por id) e a venda do ciclo.
     * Devolve o texto do erro, ou null quando não há o que validar ou está tudo certo.
     */
    private suspend fun validarFeriasDoCiclo(ausencia: Ausencia): TextoDominio? = try {
        validarFracionamentoDoCiclo(ausencia)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Se a validação não pôde rodar, a edição segue (como no caso de ciclo inexistente).
        Timber.w(e, "Não foi possível validar o fracionamento das férias do ciclo; a edição seguirá sem a validação")
        null
    }

    /** Só revalida quando datas, tipo, vínculo ou ativação mudam: trocar observação/foto não pode ser barrado. */
    private fun mudouAlgoRelevanteParaFerias(antes: Ausencia, depois: Ausencia): Boolean =
        antes.dataInicio != depois.dataInicio || antes.dataFim != depois.dataFim ||
            antes.tipo != depois.tipo || antes.periodoAquisitivoId != depois.periodoAquisitivoId ||
            (!antes.ativo && depois.ativo)

    private suspend fun validarFracionamentoDoCiclo(ausencia: Ausencia): TextoDominio? {
        val cicloId = ausencia.periodoAquisitivoId
        if (ausencia.tipo != TipoAusencia.Ferias || cicloId == null || !ausencia.ativo) return null

        val ciclo = periodoAquisitivoRepository.listar(ausencia.empregoId).firstOrNull { it.id == cicloId }
            ?: return null
        val outras = ausenciaRepository.buscarFeriasDoPeriodo(cicloId).filter { it.id != ausencia.id }
        val faltas = ciclo.faltasAjuste
            ?: CalcularSaldoCiclo.contarFaltas(ciclo, ausenciaRepository.buscarAtivasPorEmprego(ausencia.empregoId))
        val intervalos = outras.map { IntervaloFerias(it.dataInicio, it.dataFim) } +
            IntervaloFerias(ausencia.dataInicio, ausencia.dataFim)

        val validacao = RegrasFerias.validarFracionamento(intervalos, RegrasFerias.diasDeDireito(faltas), ciclo.diasVendidos)
        return if (validacao.bloqueia) validacao.texto ?: TextoAusencia.PERIODO_FERIAS_INVALIDO.texto() else null
    }
}
