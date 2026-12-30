package br.com.tlmacedo.meuponto.domain.model

/**
 * Enum que representa os tipos de inconsistências que podem ser detectadas
 * durante a validação de registros de ponto.
 *
 * Cada tipo de inconsistência possui um nível de severidade que indica a gravidade do problema.
 * O rótulo mostrado à pessoa fica fora do domínio, em `Inconsistencia.rotuloRes()` (C-88).
 *
 * @property severidade Nível de severidade da inconsistência
 *
 * @author Thiago
 * @since 2.0.0
 * @updated 14.0.0 - Alinhado com a nova classificação de produto (BLOQUEANTE, PENDENTE, INFO)
 */
enum class Inconsistencia(
    val severidade: Severidade
) {
    // ========================================================================
    // BLOQUEANTES (Impede cálculos precisos ou fechamento)
    // ========================================================================

    ENTRADA_SEM_SAIDA_PASSADO(Severidade.BLOQUEANTE),
    REGISTROS_IMPARES_PASSADO(Severidade.BLOQUEANTE),
    REGISTROS_IMPARES(Severidade.BLOQUEANTE),
    REGISTRO_NO_FUTURO(Severidade.BLOQUEANTE),
    SAIDA_SEM_ENTRADA(Severidade.BLOQUEANTE),
    ENTRADA_DUPLICADA(Severidade.BLOQUEANTE),
    SAIDA_DUPLICADA(Severidade.BLOQUEANTE),
    ENTRADA_SEM_SAIDA(Severidade.BLOQUEANTE),

    // ========================================================================
    // PENDENTE_JUSTIFICATIVA (Exige ação do usuário se ativado)
    // ========================================================================

    INTERVALO_MINIMO_INSUFICIENTE(Severidade.PENDENTE_JUSTIFICATIVA),
    INTERVALO_ALMOCO_INSUFICIENTE(Severidade.PENDENTE_JUSTIFICATIVA),
    TURNO_EXCEDIDO_6H(Severidade.PENDENTE_JUSTIFICATIVA),
    JORNADA_EXCEDIDA_10H(Severidade.PENDENTE_JUSTIFICATIVA),
    JORNADA_EXCEDIDA(Severidade.PENDENTE_JUSTIFICATIVA),
    DESCANSO_INTERJORNADA_INSUFICIENTE(Severidade.PENDENTE_JUSTIFICATIVA),
    INTERVALO_INTERJORNADA_INSUFICIENTE(Severidade.PENDENTE_JUSTIFICATIVA),
    COMPROVANTE_AUSENTE(Severidade.PENDENTE_JUSTIFICATIVA),
    FORA_DO_GEOFENCING(Severidade.PENDENTE_JUSTIFICATIVA),
    FORA_AREA_PERMITIDA(Severidade.PENDENTE_JUSTIFICATIVA),

    // ========================================================================
    // INFO (Apenas informativo)
    // ========================================================================

    TRABALHO_EM_DIA_ESPECIAL(Severidade.INFO),
    SALDO_NEGATIVO(Severidade.INFO),
    JORNADA_REDUZIDA(Severidade.INFO),
    REGISTRO_EDITADO(Severidade.INFO),
    REGISTRO_RETROATIVO(Severidade.INFO),
    FORA_HORARIO_ESPERADO(Severidade.INFO),
    INTERVALO_MUITO_CURTO(Severidade.INFO),
    INTERVALO_MUITO_LONGO(Severidade.INFO),
    REGISTRO_MUITO_ANTIGO(Severidade.INFO),
    LOCALIZACAO_NAO_CAPTURADA(Severidade.INFO),
    FALTA_SEM_JUSTIFICATIVA(Severidade.PENDENTE_JUSTIFICATIVA);

    /**
     * Níveis de severidade das inconsistências.
     */
    enum class Severidade {
        BLOQUEANTE,
        PENDENTE_JUSTIFICATIVA,
        INFO
    }

    val isBloqueante: Boolean get() = severidade == Severidade.BLOQUEANTE
    val isPendente: Boolean get() = severidade == Severidade.PENDENTE_JUSTIFICATIVA
    val isInfo: Boolean get() = severidade == Severidade.INFO

    companion object {
        fun bloqueantes() = entries.filter { it.isBloqueante }
    }
}
