// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/ausencia/CriarAusenciaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoFolga
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.comoArgumento
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.TextoAusencia
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ResultadoValidacaoSobreposicao
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ValidarSobreposicaoAusenciaUseCase
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

/**
 * Resultado da criação de ausência.
 */
sealed class ResultadoCriarAusencia {
    data class Sucesso(val ausencia: Ausencia) : ResultadoCriarAusencia()
    /** [texto]: a frase do erro, por chave (C-88); quem mostra resolve no idioma do app. */
    data class Erro(val texto: TextoDominio) : ResultadoCriarAusencia()
}

/**
 * Caso de uso para criar uma nova ausência.
 *
 * @author Thiago
 * @since 4.0.0
 * @updated 5.5.0 - Removido SubTipoFolga
 */
class CriarAusenciaUseCase @Inject constructor(
    private val ausenciaRepository: AusenciaRepository,
    private val validarSobreposicaoUseCase: ValidarSobreposicaoAusenciaUseCase
) {

    /**
     * Cria uma nova ausência com todos os campos específicos.
     */
    suspend operator fun invoke(
        empregoId: Long,
        tipo: TipoAusencia,
        tipoFolga: TipoFolga? = null,
        dataInicio: LocalDate,
        dataFim: LocalDate = dataInicio,
        descricao: String? = null,
        observacao: String? = null,
        horaInicio: LocalTime? = null,
        duracaoDeclaracaoMinutos: Int? = null,
        duracaoAbonoMinutos: Int? = null,
        dataInicioPeriodoAquisitivo: LocalDate? = null,
        dataFimPeriodoAquisitivo: LocalDate? = null,
        periodoAquisitivo: String? = null,
        exibirContadorFerias: Boolean = false,
        imagemUri: String? = null,
        periodoAquisitivoId: Long? = null
    ): ResultadoCriarAusencia {
        if (dataFim < dataInicio) {
            return ResultadoCriarAusencia.Erro(TextoAusencia.DATA_FIM_ANTERIOR.texto())
        }

        val resultadoSobreposicao = validarSobreposicaoUseCase(
            empregoId = empregoId,
            dataInicio = dataInicio,
            dataFim = dataFim
        )

        if (resultadoSobreposicao is ResultadoValidacaoSobreposicao.Sobreposicao) {
            return ResultadoCriarAusencia.Erro(resultadoSobreposicao.texto)
        }

        val agora = LocalDateTime.now()
        val ausencia = Ausencia(
            empregoId = empregoId,
            tipo = tipo,
            tipoFolga = tipoFolga,
            dataInicio = dataInicio,
            dataFim = dataFim,
            // Texto GRAVADO na coluna ausencias.descricao: português fixo, não passa pelo idioma do app.
            descricao = descricao ?: tipo.descricao,
            observacao = observacao,
            horaInicio = horaInicio,
            duracaoDeclaracaoMinutos = duracaoDeclaracaoMinutos,
            duracaoAbonoMinutos = duracaoAbonoMinutos,
            dataInicioPeriodoAquisitivo = dataInicioPeriodoAquisitivo,
            dataFimPeriodoAquisitivo = dataFimPeriodoAquisitivo,
            periodoAquisitivo = periodoAquisitivo,
            periodoAquisitivoId = periodoAquisitivoId,
            exibirContadorFerias = tipo == TipoAusencia.Ferias && dataInicio.isAfter(LocalDate.now()) && exibirContadorFerias,
            imagemUri = imagemUri,
            ativo = true,
            criadoEm = agora,
            atualizadoEm = agora
        )

        return try {
            val id = ausenciaRepository.inserir(ausencia)
            val ausenciaSalva = ausencia.copy(id = id)
            ResultadoCriarAusencia.Sucesso(ausenciaSalva)
        } catch (e: Exception) {
            ResultadoCriarAusencia.Erro(TextoAusencia.SALVAR_FALHOU.texto(e.comoArgumento()))
        }
    }

    /**
     * Cria ausência a partir de um objeto Ausencia já montado.
     */
    suspend operator fun invoke(ausencia: Ausencia): ResultadoCriarAusencia {
        return invoke(
            empregoId = ausencia.empregoId,
            tipo = ausencia.tipo,
            tipoFolga = ausencia.tipoFolga,
            dataInicio = ausencia.dataInicio,
            dataFim = ausencia.dataFim,
            descricao = ausencia.descricao,
            observacao = ausencia.observacao,
            horaInicio = ausencia.horaInicio,
            duracaoDeclaracaoMinutos = ausencia.duracaoDeclaracaoMinutos,
            duracaoAbonoMinutos = ausencia.duracaoAbonoMinutos,
            dataInicioPeriodoAquisitivo = ausencia.dataInicioPeriodoAquisitivo,
            dataFimPeriodoAquisitivo = ausencia.dataFimPeriodoAquisitivo,
            periodoAquisitivo = ausencia.periodoAquisitivo,
            exibirContadorFerias = ausencia.exibirContadorFerias,
            imagemUri = ausencia.imagemUri,
            periodoAquisitivoId = ausencia.periodoAquisitivoId
        )
    }
}
