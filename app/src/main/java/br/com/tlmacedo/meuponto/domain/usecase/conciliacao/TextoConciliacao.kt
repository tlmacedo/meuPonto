package br.com.tlmacedo.meuponto.domain.usecase.conciliacao

import br.com.tlmacedo.meuponto.domain.model.MovimentoConciliacaoDesconhecidoException
import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto
import br.com.tlmacedo.meuponto.domain.texto.FalhaDominio
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto

/**
 * Textos de erro e aviso da conciliação de excedentes (C-88). A frase de cada chave fica em
 * `strings_dom_conciliacao.xml`, ligada por `TabelaTextosConciliacao`.
 */
enum class TextoConciliacao : ChaveTexto {
    DIVERGENCIA_FALHOU,

    // Decisão do usuário (DecisaoConciliacao)
    DECISAO_MINUTOS_INVALIDOS,
    DECISAO_SEM_JUSTIFICATIVA,
    COMPETENCIA_INVALIDA,
    TOLERANCIA_FORA_DA_CATEGORIA,

    // Prévia e aplicação
    PREVIA_FALHOU,
    PREVIA_MISTURADA,
    APLICAR_FALHOU,
    TOLERANCIA_JA_REVERTIDA,

    /** Argumentos: minutos pedidos e minutos pendentes do dia. */
    DECISAO_ACIMA_DO_PENDENTE,

    // Lista de dias e reprocessamento
    PERIODO_INVALIDO,
    LISTAGEM_FALHOU,

    /** Argumentos: o dia (dd/MM) e a causa (outro texto ou a mensagem da falha). */
    DIA_FALHOU,

    /** Causa genérica de [DIA_FALHOU] e de [REPROCESSAMENTO_DIA_FALHOU]. */
    ERRO_INESPERADO,

    /** Argumento: limite de dias do período. */
    PERIODO_LONGO,
    REPROCESSAMENTO_FALHOU,

    /** Argumentos: o dia (dd/MM) e a causa (outro texto). */
    REPROCESSAMENTO_DIA_FALHOU,

    // Extrato oficial
    /** Argumento: posição do evento no lote (começa em 1). */
    EXTRATO_MINUTOS_NEGATIVOS,

    /** Argumento: posição do evento no lote (começa em 1). */
    EXTRATO_SEM_CODIGO,

    /** Argumento: posição do evento no lote (começa em 1). */
    EXTRATO_SEM_DESCRICAO,
    EXTRATO_FALHOU,

    // Reversão
    REVERSAO_SEM_JUSTIFICATIVA,
    MOVIMENTO_NAO_ENCONTRADO,
    REVERSAO_FALHOU,

    // Simulação de pagamento
    SIMULACAO_MINUTOS_NEGATIVOS,
    SIMULACAO_SALARIO_INVALIDO,

    /** Argumentos: dia, mês e ano da data simulada. */
    SIMULACAO_SEM_CARGO,
    SIMULACAO_SALARIO_ZERADO,
    SIMULACAO_SEM_JORNADA,
    SIMULACAO_DIVISOR_INVALIDO,
    SIMULACAO_ADICIONAIS_NEGATIVOS,
    SIMULACAO_FALHOU,

    // Movimento criado por versão mais nova do app
    MOVIMENTO_DE_VERSAO_NOVA,
    MOVIMENTO_DE_VERSAO_NOVA_REVERSAO,

    // Regra tipo x ajuste (MovimentoParaAplicar)
    /** Argumento: nome do tipo do movimento. */
    MOVIMENTO_EXIGE_AJUSTE,

    /** Argumento: nome do tipo do movimento. */
    MOVIMENTO_NAO_ADMITE_AJUSTE,

    /** Argumentos: nome do tipo do movimento e a variação de saldo esperada, em minutos. */
    AJUSTE_DO_MOVIMENTO_INVALIDO,
}

/**
 * Como o `require`, mas falha com [FalhaDominio]: a frase da recusa chega à tela e é resolvida fora do
 * domínio. A condição é escrita igual à do `require` que havia.
 */
internal inline fun exigir(condicao: Boolean, texto: () -> TextoDominio) {
    if (!condicao) throw FalhaDominio(texto())
}

/**
 * Causa de uma falha como argumento de "Não foi possível calcular o dia …: <causa>": o texto da falha do
 * domínio, o do movimento desconhecido ou a mensagem da exceção (sem mensagem, "erro inesperado.").
 */
internal fun Throwable.causaDaFalhaNoDia(): Any = when (this) {
    is FalhaDominio -> texto
    is MovimentoConciliacaoDesconhecidoException -> texto
    else -> message ?: TextoConciliacao.ERRO_INESPERADO.texto()
}
