package br.com.tlmacedo.meuponto.presentation.screen.settings.versoes

import br.com.tlmacedo.meuponto.domain.model.VersaoJornada
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.AtualizarVersaoJornadaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.versaojornada.CriarVersaoJornadaUseCase

/*
 * Lógica de estado dos campos "Horas extras e noturno" da versão de jornada
 * (chamado CHM-20261130-3F748AF8), fora do ViewModel para não inflar o arquivo.
 */

/** Aplica ao estado uma alteração de modo do limite ou de período/hora noturna. */
internal fun EditarVersaoUiState.comAcaoExtras(acao: EditarVersaoAcaoExtras): EditarVersaoUiState =
    when (acao) {
        is EditarVersaoAction.AlterarModoLimiteExcedente -> copy(modoLimiteExcedente = acao.modo)
        is EditarVersaoAction.AlterarNoturnoInicio -> copy(noturnoInicioMin = acao.minutosDoDia)
        is EditarVersaoAction.AlterarNoturnoFim -> copy(noturnoFimMin = acao.minutosDoDia)
        is EditarVersaoAction.AlterarHoraNoturnaSegundos -> copy(horaNoturnaSegundos = acao.segundos)
        is EditarVersaoAction.AlterarDivisorHoraMensal -> copy(divisorHoraMensalTexto = acao.texto.soDigitos())
        is EditarVersaoAction.AlterarAdicionalHoraExtra -> copy(adicionalHoraExtraTexto = acao.texto.soDigitos())
        is EditarVersaoAction.AlterarAdicionalNoturno -> copy(adicionalNoturnoTexto = acao.texto.soDigitos())
    }

/** Mantém só dígitos, no máximo 4 (evita estouro de Int e lixo colado no campo). */
private fun String.soDigitos(): String = filter { it in '0'..'9' }.take(4)

/**
 * Copia de [versao] os campos de excedente/noturno, divisor e adicionais. Quando [comoOriginal] é verdadeiro,
 * também grava os valores de comparação (versão carregada para edição); caso contrário é a
 * herança de uma versão base para uma nova versão.
 */
internal fun EditarVersaoUiState.comExtrasDe(
    versao: VersaoJornada,
    comoOriginal: Boolean = true
): EditarVersaoUiState {
    val atualizado = copy(
        modoLimiteExcedente = versao.modoLimiteExcedente,
        noturnoInicioMin = versao.noturnoInicioMin,
        noturnoFimMin = versao.noturnoFimMin,
        horaNoturnaSegundos = versao.horaNoturnaSegundos,
        divisorHoraMensalTexto = versao.divisorHoraMensal.toString(),
        adicionalHoraExtraTexto = versao.adicionalHoraExtraPercentual.toString(),
        adicionalNoturnoTexto = versao.adicionalNoturnoPercentual.toString()
    )
    return if (!comoOriginal) atualizado else atualizado.copy(
        originalModoLimiteExcedente = versao.modoLimiteExcedente,
        originalNoturnoInicioMin = versao.noturnoInicioMin,
        originalNoturnoFimMin = versao.noturnoFimMin,
        originalHoraNoturnaSegundos = versao.horaNoturnaSegundos,
        originalDivisorHoraMensal = versao.divisorHoraMensal,
        originalAdicionalHoraExtraPercentual = versao.adicionalHoraExtraPercentual,
        originalAdicionalNoturnoPercentual = versao.adicionalNoturnoPercentual
    )
}

/** Versão base de uma nova versão: a vigente ou, na falta, a de início mais recente. */
internal suspend fun VersaoJornadaRepository.buscarVersaoBase(empregoId: Long): VersaoJornada? =
    buscarVigente(empregoId)
        ?: buscarPorEmprego(empregoId).maxWithOrNull(compareBy({ it.dataInicio }, { it.numeroVersao }))

/**
 * Criar (Params não nulos): com extras inválidos, usa os valores da versão base (originais do
 * estado) em vez dos inválidos. A validação dos extras só bloqueia a ação da própria seção.
 */
internal fun CriarVersaoJornadaUseCase.Params.comExtras(state: EditarVersaoUiState) =
    if (state.extrasValidos) copy(
        modoLimiteExcedente = state.modoLimiteExcedente,
        noturnoInicioMin = state.noturnoInicioMin,
        noturnoFimMin = state.noturnoFimMin,
        horaNoturnaSegundos = state.horaNoturnaSegundos,
        divisorHoraMensal = state.divisorHoraMensal ?: state.originalDivisorHoraMensal,
        adicionalHoraExtraPercentual = state.adicionalHoraExtraPercentual ?: state.originalAdicionalHoraExtraPercentual,
        adicionalNoturnoPercentual = state.adicionalNoturnoPercentual ?: state.originalAdicionalNoturnoPercentual
    ) else copy(
        modoLimiteExcedente = state.originalModoLimiteExcedente,
        noturnoInicioMin = state.originalNoturnoInicioMin,
        noturnoFimMin = state.originalNoturnoFimMin,
        horaNoturnaSegundos = state.originalHoraNoturnaSegundos,
        divisorHoraMensal = state.originalDivisorHoraMensal,
        adicionalHoraExtraPercentual = state.originalAdicionalHoraExtraPercentual,
        adicionalNoturnoPercentual = state.originalAdicionalNoturnoPercentual
    )

/** Atualizar: com extras inválidos envia nulo, e o caso de uso mantém o valor armazenado. */
internal fun AtualizarVersaoJornadaUseCase.Params.comExtras(state: EditarVersaoUiState) =
    if (state.extrasValidos) copy(
        modoLimiteExcedente = state.modoLimiteExcedente,
        noturnoInicioMin = state.noturnoInicioMin,
        noturnoFimMin = state.noturnoFimMin,
        horaNoturnaSegundos = state.horaNoturnaSegundos,
        divisorHoraMensal = state.divisorHoraMensal,
        adicionalHoraExtraPercentual = state.adicionalHoraExtraPercentual,
        adicionalNoturnoPercentual = state.adicionalNoturnoPercentual
    ) else copy(
        modoLimiteExcedente = null,
        noturnoInicioMin = null,
        noturnoFimMin = null,
        horaNoturnaSegundos = null,
        divisorHoraMensal = null,
        adicionalHoraExtraPercentual = null,
        adicionalNoturnoPercentual = null
    )
