// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/model/notificacao/ClassificacaoTomMensagensEmbutidas.kt
package br.com.tlmacedo.meuponto.domain.model.notificacao

/**
 * Ids (`<tipo>_<nnn>`, na ordem do catálogo embutido) das mensagens de tom engraçado.
 * Todas as demais são sérias. Só mensagens de lembrete podem ser engraçadas.
 */
internal val IdsEngracadosEmbutidos: Set<String> = setOf(
    "entrada_antes_001", "entrada_antes_003", "entrada_antes_005", "entrada_antes_007",
    "entrada_no_horario_002", "entrada_no_horario_004", "entrada_no_horario_006", "entrada_no_horario_007",
    "saida_intervalo_antes_002", "saida_intervalo_antes_004", "saida_intervalo_antes_006", "saida_intervalo_antes_008",
    "saida_intervalo_no_horario_002", "saida_intervalo_no_horario_004", "saida_intervalo_no_horario_006", "saida_intervalo_no_horario_008",
    "volta_intervalo_antes_002", "volta_intervalo_antes_004", "volta_intervalo_antes_006", "volta_intervalo_antes_008",
    "volta_intervalo_no_horario_002", "volta_intervalo_no_horario_004", "volta_intervalo_no_horario_006", "volta_intervalo_no_horario_008",
    "saida_casa_antes_002", "saida_casa_antes_003", "saida_casa_antes_006", "saida_casa_antes_007",
    "saida_casa_no_horario_003", "saida_casa_no_horario_005", "saida_casa_no_horario_007", "saida_casa_no_horario_008",
    "jornada_completa_003", "jornada_completa_005", "jornada_completa_007", "jornada_completa_008",
    "saldo_positivo_003", "saldo_positivo_005", "saldo_positivo_007", "saldo_positivo_008"
)
