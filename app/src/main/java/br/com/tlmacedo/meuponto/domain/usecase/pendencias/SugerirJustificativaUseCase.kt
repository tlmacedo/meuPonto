// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/pendencias/SugerirJustificativaUseCase.kt
package br.com.tlmacedo.meuponto.domain.usecase.pendencias

import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.texto.TextoDominio
import br.com.tlmacedo.meuponto.domain.texto.texto
import javax.inject.Inject

/**
 * Retorna sugestões de justificativa com base nos tipos de inconsistência detectados no dia.
 *
 * @author Thiago
 * @since 14.0.0
 */
class SugerirJustificativaUseCase @Inject constructor() {

    /**
     * Devolve as chaves das sugestões, sem repetição e na ordem das inconsistências. Quem mostra resolve a
     * frase no idioma do app; a escolhida é gravada como texto, igual a uma justificativa digitada.
     */
    operator fun invoke(inconsistencias: Collection<Inconsistencia>): List<TextoDominio> {
        val sugestoes = linkedSetOf<TextoPendencias>()

        inconsistencias.forEach { tipo ->
            sugestoes.addAll(sugestoesPorTipo(tipo))
        }

        if (sugestoes.isEmpty()) {
            sugestoes.add(TextoPendencias.SUGESTAO_CORRECAO_MANUAL_DE_REGISTRO)
        }

        sugestoes.add(TextoPendencias.SUGESTAO_OUTRO_MOTIVO)
        return sugestoes.map { it.texto() }
    }

    private fun sugestoesPorTipo(tipo: Inconsistencia): List<TextoPendencias> = when (tipo) {
        Inconsistencia.ENTRADA_SEM_SAIDA_PASSADO,
        Inconsistencia.REGISTROS_IMPARES_PASSADO -> listOf(
            TextoPendencias.SUGESTAO_ESQUECIMENTO_DE_REGISTRO,
            TextoPendencias.SUGESTAO_SAIDA_ANTECIPADA_POR_EMERGENCIA,
            TextoPendencias.SUGESTAO_FALHA_TECNICA_NO_DISPOSITIVO
        )

        Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE -> listOf(
            TextoPendencias.SUGESTAO_INTERVALO_REDUZIDO_POR_DEMANDA,
            TextoPendencias.SUGESTAO_RETORNO_ANTECIPADO_PARA_REUNIAO,
            TextoPendencias.SUGESTAO_NECESSIDADE_URGENTE_DE_ATENDIMENTO
        )

        Inconsistencia.TURNO_EXCEDIDO_6H -> listOf(
            TextoPendencias.SUGESTAO_FINALIZACAO_DE_TAREFA_CRITICA,
            TextoPendencias.SUGESTAO_COBERTURA_DE_ESCALA,
            TextoPendencias.SUGESTAO_ATRASO_EM_INTERVALO_POR_DEMANDA
        )

        Inconsistencia.JORNADA_EXCEDIDA_10H -> listOf(
            TextoPendencias.SUGESTAO_TRABALHO_EXTRA_AUTORIZADO,
            TextoPendencias.SUGESTAO_DEMANDA_EXCEPCIONAL_DE_PROJETO,
            TextoPendencias.SUGESTAO_PLANTAO_ESTENDIDO
        )

        Inconsistencia.DESCANSO_INTERJORNADA_INSUFICIENTE -> listOf(
            TextoPendencias.SUGESTAO_CONVOCACAO_EMERGENCIAL,
            TextoPendencias.SUGESTAO_TROCA_DE_TURNO_AUTORIZADA,
            TextoPendencias.SUGESTAO_ESCALA_ESPECIAL_DE_TRABALHO
        )

        Inconsistencia.COMPROVANTE_AUSENTE -> listOf(
            TextoPendencias.SUGESTAO_EXTRAVIO_DE_COMPROVANTE_FISICO,
            TextoPendencias.SUGESTAO_PROBLEMA_NA_CAMERA,
            TextoPendencias.SUGESTAO_COMPROVANTE_COM_A_GERENCIA
        )

        Inconsistencia.FORA_DO_GEOFENCING -> listOf(
            TextoPendencias.SUGESTAO_TRABALHO_EXTERNO_AUTORIZADO,
            TextoPendencias.SUGESTAO_VISITA_A_CLIENTE,
            TextoPendencias.SUGESTAO_DESLOCAMENTO_ENTRE_UNIDADES
        )

        Inconsistencia.TRABALHO_EM_DIA_ESPECIAL -> listOf(
            TextoPendencias.SUGESTAO_TRABALHO_EM_FERIADO_AUTORIZADO,
            TextoPendencias.SUGESTAO_ESCALA_DE_FOLGA_ALTERADA,
            TextoPendencias.SUGESTAO_COMPENSACAO_DE_HORAS
        )

        Inconsistencia.SALDO_NEGATIVO -> listOf(
            TextoPendencias.SUGESTAO_ATRASO_COMPENSADO_EM_OUTRO_DIA,
            TextoPendencias.SUGESTAO_SAIDA_ANTECIPADA_AUTORIZADA,
            TextoPendencias.SUGESTAO_PROBLEMA_PESSOAL
        )

        Inconsistencia.JORNADA_REDUZIDA -> listOf(
            TextoPendencias.SUGESTAO_LIBERACAO_ANTECIPADA_PELA_CHEFIA,
            TextoPendencias.SUGESTAO_COMPENSACAO_DE_BANCO_DE_HORAS,
            TextoPendencias.SUGESTAO_FALTA_PARCIAL_JUSTIFICADA
        )

        Inconsistencia.REGISTRO_EDITADO -> listOf(
            TextoPendencias.SUGESTAO_CORRECAO_DE_ERRO_DE_DIGITACAO,
            TextoPendencias.SUGESTAO_AJUSTE_CONFORME_COMPROVANTE,
            TextoPendencias.SUGESTAO_CORRECAO_MANUAL_DE_HORARIO
        )

        Inconsistencia.REGISTRO_RETROATIVO -> listOf(
            TextoPendencias.SUGESTAO_REGISTRO_DE_PONTO_ESQUECIDO,
            TextoPendencias.SUGESTAO_AJUSTE_RETROATIVO_AUTORIZADO
        )

        Inconsistencia.REGISTRO_NO_FUTURO -> listOf(
            TextoPendencias.SUGESTAO_CORRECAO_DE_FUSO_OU_DATA
        )

        Inconsistencia.REGISTROS_IMPARES,
        Inconsistencia.SAIDA_SEM_ENTRADA,
        Inconsistencia.ENTRADA_DUPLICADA,
        Inconsistencia.SAIDA_DUPLICADA,
        Inconsistencia.ENTRADA_SEM_SAIDA -> listOf(
            TextoPendencias.SUGESTAO_ERRO_DE_REGISTRO_CORRIGIDO,
            TextoPendencias.SUGESTAO_FALHA_NO_SISTEMA_DE_PONTO,
            TextoPendencias.SUGESTAO_AJUSTE_AUTORIZADO_PELO_GESTOR
        )

        Inconsistencia.INTERVALO_ALMOCO_INSUFICIENTE,
        Inconsistencia.INTERVALO_INTERJORNADA_INSUFICIENTE -> listOf(
            TextoPendencias.SUGESTAO_NECESSIDADE_DE_SERVICO,
            TextoPendencias.SUGESTAO_ESCALA_DE_TRABALHO_ALTERADA,
            TextoPendencias.SUGESTAO_RETORNO_ANTECIPADO_AUTORIZADO
        )

        Inconsistencia.JORNADA_EXCEDIDA -> listOf(
            TextoPendencias.SUGESTAO_DEMANDA_EXCESSIVA_DE_TRABALHO,
            TextoPendencias.SUGESTAO_FINALIZACAO_DE_TAREFA_URGENTE,
            TextoPendencias.SUGESTAO_HORA_EXTRA_AUTORIZADA
        )

        Inconsistencia.FORA_AREA_PERMITIDA,
        Inconsistencia.FORA_HORARIO_ESPERADO,
        Inconsistencia.INTERVALO_MUITO_CURTO,
        Inconsistencia.INTERVALO_MUITO_LONGO,
        Inconsistencia.REGISTRO_MUITO_ANTIGO,
        Inconsistencia.LOCALIZACAO_NAO_CAPTURADA,
        Inconsistencia.FALTA_SEM_JUSTIFICATIVA -> listOf(
            TextoPendencias.SUGESTAO_AJUSTE_PARA_CONFORMIDADE,
            TextoPendencias.SUGESTAO_CORRECAO_MANUAL,
            TextoPendencias.SUGESTAO_INFORMACAO_ADICIONAL_ANEXADA
        )
    }
}
