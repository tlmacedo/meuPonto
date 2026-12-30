package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.texto.ChaveTexto

/**
 * Frases das pendências que o domínio devolve (C-88): erros ao justificar, detalhes de uma pendência do dia e
 * as sugestões de justificativa. A frase de cada chave fica em `res/values/strings_dom_pendencias.xml`, ligada
 * por `TabelaTextosPendencias`.
 *
 * A sugestão escolhida pela pessoa é resolvida para texto no toque e gravada como justificativa digitada:
 * nenhum nome de chave é gravado.
 */
enum class TextoPendencias : ChaveTexto {
    // Erros ao justificar
    MOTIVO_DO_LOTE_OBRIGATORIO,
    JUSTIFICATIVA_NAO_SALVA,

    // Detalhes de uma pendência do dia (argumentos: horas e minutos, na ordem da frase)
    DETALHE_TURNO_EXCEDIDO,
    DETALHE_JORNADA_EXCEDIDA,

    /** Primeiro argumento: o texto de [DETALHE_JORNADA_EXCEDIDA]; depois, horas e minutos do excedente. */
    DETALHE_EXCEDENTE_NAO_CONTABILIZADO,
    DETALHE_DESCANSO_ENTRE_DIAS,
    DETALHE_DISTANCIA_DO_LOCAL,
    DETALHE_INTERVALO_REALIZADO,

    // Sugestões de justificativa: sem sugestão própria
    SUGESTAO_CORRECAO_MANUAL_DE_REGISTRO,

    // Sugestões de justificativa: entrada sem saída ou registros ímpares em dia passado
    SUGESTAO_ESQUECIMENTO_DE_REGISTRO,
    SUGESTAO_SAIDA_ANTECIPADA_POR_EMERGENCIA,
    SUGESTAO_FALHA_TECNICA_NO_DISPOSITIVO,

    // Sugestões de justificativa: intervalo mínimo insuficiente
    SUGESTAO_INTERVALO_REDUZIDO_POR_DEMANDA,
    SUGESTAO_RETORNO_ANTECIPADO_PARA_REUNIAO,
    SUGESTAO_NECESSIDADE_URGENTE_DE_ATENDIMENTO,

    // Sugestões de justificativa: turno acima do máximo
    SUGESTAO_FINALIZACAO_DE_TAREFA_CRITICA,
    SUGESTAO_COBERTURA_DE_ESCALA,
    SUGESTAO_ATRASO_EM_INTERVALO_POR_DEMANDA,

    // Sugestões de justificativa: jornada acima do máximo diário
    SUGESTAO_TRABALHO_EXTRA_AUTORIZADO,
    SUGESTAO_DEMANDA_EXCEPCIONAL_DE_PROJETO,
    SUGESTAO_PLANTAO_ESTENDIDO,

    // Sugestões de justificativa: descanso entre jornadas insuficiente
    SUGESTAO_CONVOCACAO_EMERGENCIAL,
    SUGESTAO_TROCA_DE_TURNO_AUTORIZADA,
    SUGESTAO_ESCALA_ESPECIAL_DE_TRABALHO,

    // Sugestões de justificativa: comprovante ausente
    SUGESTAO_EXTRAVIO_DE_COMPROVANTE_FISICO,
    SUGESTAO_PROBLEMA_NA_CAMERA,
    SUGESTAO_COMPROVANTE_COM_A_GERENCIA,

    // Sugestões de justificativa: fora do local de trabalho
    SUGESTAO_TRABALHO_EXTERNO_AUTORIZADO,
    SUGESTAO_VISITA_A_CLIENTE,
    SUGESTAO_DESLOCAMENTO_ENTRE_UNIDADES,

    // Sugestões de justificativa: trabalho em dia especial
    SUGESTAO_TRABALHO_EM_FERIADO_AUTORIZADO,
    SUGESTAO_ESCALA_DE_FOLGA_ALTERADA,
    SUGESTAO_COMPENSACAO_DE_HORAS,

    // Sugestões de justificativa: saldo negativo
    SUGESTAO_ATRASO_COMPENSADO_EM_OUTRO_DIA,
    SUGESTAO_SAIDA_ANTECIPADA_AUTORIZADA,
    SUGESTAO_PROBLEMA_PESSOAL,

    // Sugestões de justificativa: jornada reduzida
    SUGESTAO_LIBERACAO_ANTECIPADA_PELA_CHEFIA,
    SUGESTAO_COMPENSACAO_DE_BANCO_DE_HORAS,
    SUGESTAO_FALTA_PARCIAL_JUSTIFICADA,

    // Sugestões de justificativa: registro editado
    SUGESTAO_CORRECAO_DE_ERRO_DE_DIGITACAO,
    SUGESTAO_AJUSTE_CONFORME_COMPROVANTE,
    SUGESTAO_CORRECAO_MANUAL_DE_HORARIO,

    // Sugestões de justificativa: registro retroativo
    SUGESTAO_REGISTRO_DE_PONTO_ESQUECIDO,
    SUGESTAO_AJUSTE_RETROATIVO_AUTORIZADO,

    // Sugestões de justificativa: registro no futuro
    SUGESTAO_CORRECAO_DE_FUSO_OU_DATA,

    // Sugestões de justificativa: registros ímpares, duplicados ou sem par
    SUGESTAO_ERRO_DE_REGISTRO_CORRIGIDO,
    SUGESTAO_FALHA_NO_SISTEMA_DE_PONTO,
    SUGESTAO_AJUSTE_AUTORIZADO_PELO_GESTOR,

    // Sugestões de justificativa: intervalo de almoço ou entre jornadas insuficiente
    SUGESTAO_NECESSIDADE_DE_SERVICO,
    SUGESTAO_ESCALA_DE_TRABALHO_ALTERADA,
    SUGESTAO_RETORNO_ANTECIPADO_AUTORIZADO,

    // Sugestões de justificativa: jornada excedida
    SUGESTAO_DEMANDA_EXCESSIVA_DE_TRABALHO,
    SUGESTAO_FINALIZACAO_DE_TAREFA_URGENTE,
    SUGESTAO_HORA_EXTRA_AUTORIZADA,

    // Sugestões de justificativa: demais pendências
    SUGESTAO_AJUSTE_PARA_CONFORMIDADE,
    SUGESTAO_CORRECAO_MANUAL,
    SUGESTAO_INFORMACAO_ADICIONAL_ANEXADA,

    // Sugestões de justificativa: sempre a última da lista
    SUGESTAO_OUTRO_MOTIVO,
}
