package br.com.tlmacedo.meuponto.presentation.components

import br.com.tlmacedo.meuponto.domain.model.MotivoEdicao
import java.time.LocalTime

/**
 * Conta as alterações ainda não salvas do modal "Editar ponto" (padrão de salvar, C-92). Cada item conta UMA
 * alteração: hora, NSR, observação, motivo (escolhido ou com detalhes digitados) e foto (trocada ou removida).
 * Função pura, usada pelo aviso "Sair sem salvar?" e pelos testes. NSR e observação comparam sem espaços nas pontas
 * e tratam nulo como vazio.
 */
fun contarAlteracoesEdicaoPonto(
    horaOriginal: LocalTime,
    horaAtual: LocalTime,
    nsrOriginal: String?,
    nsrAtual: String,
    observacaoOriginal: String?,
    observacaoAtual: String,
    motivo: MotivoEdicao,
    detalhes: String,
    fotoAlterada: Boolean,
): Int = listOf(
    horaAtual != horaOriginal,
    nsrAtual.trim() != (nsrOriginal ?: "").trim(),
    observacaoAtual.trim() != (observacaoOriginal ?: "").trim(),
    motivo != MotivoEdicao.NENHUM || detalhes.isNotBlank(),
    fotoAlterada,
).count { it }
