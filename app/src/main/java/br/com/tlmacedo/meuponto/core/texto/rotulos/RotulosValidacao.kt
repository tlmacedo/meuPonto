package br.com.tlmacedo.meuponto.core.texto.rotulos

import android.content.Context
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.core.texto.tabelas.TabelaTextosPendencias
import br.com.tlmacedo.meuponto.domain.model.Inconsistencia
import br.com.tlmacedo.meuponto.domain.model.InconsistenciaDetectada

/** Rótulo da inconsistência de ponto, no idioma do app (C-88). Só as telas e a busca da Home leem. */
@StringRes
fun Inconsistencia.rotuloRes(): Int = when (this) {
    Inconsistencia.ENTRADA_SEM_SAIDA_PASSADO -> R.string.dom_validacao_inconsistencia_entrada_sem_saida_passado
    Inconsistencia.REGISTROS_IMPARES_PASSADO -> R.string.dom_validacao_inconsistencia_registros_impares_passado
    Inconsistencia.REGISTROS_IMPARES -> R.string.dom_validacao_inconsistencia_registros_impares
    Inconsistencia.REGISTRO_NO_FUTURO -> R.string.dom_validacao_inconsistencia_registro_no_futuro
    Inconsistencia.SAIDA_SEM_ENTRADA -> R.string.dom_validacao_inconsistencia_saida_sem_entrada
    Inconsistencia.ENTRADA_DUPLICADA -> R.string.dom_validacao_inconsistencia_entrada_duplicada
    Inconsistencia.SAIDA_DUPLICADA -> R.string.dom_validacao_inconsistencia_saida_duplicada
    Inconsistencia.ENTRADA_SEM_SAIDA -> R.string.dom_validacao_inconsistencia_entrada_sem_saida
    Inconsistencia.INTERVALO_MINIMO_INSUFICIENTE -> R.string.dom_validacao_inconsistencia_intervalo_minimo_insuficiente
    Inconsistencia.INTERVALO_ALMOCO_INSUFICIENTE -> R.string.dom_validacao_inconsistencia_intervalo_almoco_insuficiente
    Inconsistencia.TURNO_EXCEDIDO_6H -> R.string.dom_validacao_inconsistencia_turno_excedido_6h
    Inconsistencia.JORNADA_EXCEDIDA_10H -> R.string.dom_validacao_inconsistencia_jornada_excedida_10h
    Inconsistencia.JORNADA_EXCEDIDA -> R.string.dom_validacao_inconsistencia_jornada_excedida
    Inconsistencia.DESCANSO_INTERJORNADA_INSUFICIENTE -> R.string.dom_validacao_inconsistencia_descanso_interjornada_insuficiente
    Inconsistencia.INTERVALO_INTERJORNADA_INSUFICIENTE -> R.string.dom_validacao_inconsistencia_intervalo_interjornada_insuficiente
    Inconsistencia.COMPROVANTE_AUSENTE -> R.string.dom_validacao_inconsistencia_comprovante_ausente
    Inconsistencia.FORA_DO_GEOFENCING -> R.string.dom_validacao_inconsistencia_fora_do_geofencing
    Inconsistencia.FORA_AREA_PERMITIDA -> R.string.dom_validacao_inconsistencia_fora_area_permitida
    Inconsistencia.TRABALHO_EM_DIA_ESPECIAL -> R.string.dom_validacao_inconsistencia_trabalho_em_dia_especial
    Inconsistencia.SALDO_NEGATIVO -> R.string.dom_validacao_inconsistencia_saldo_negativo
    Inconsistencia.JORNADA_REDUZIDA -> R.string.dom_validacao_inconsistencia_jornada_reduzida
    Inconsistencia.REGISTRO_EDITADO -> R.string.dom_validacao_inconsistencia_registro_editado
    Inconsistencia.REGISTRO_RETROATIVO -> R.string.dom_validacao_inconsistencia_registro_retroativo
    Inconsistencia.FORA_HORARIO_ESPERADO -> R.string.dom_validacao_inconsistencia_fora_horario_esperado
    Inconsistencia.INTERVALO_MUITO_CURTO -> R.string.dom_validacao_inconsistencia_intervalo_muito_curto
    Inconsistencia.INTERVALO_MUITO_LONGO -> R.string.dom_validacao_inconsistencia_intervalo_muito_longo
    Inconsistencia.REGISTRO_MUITO_ANTIGO -> R.string.dom_validacao_inconsistencia_registro_muito_antigo
    Inconsistencia.LOCALIZACAO_NAO_CAPTURADA -> R.string.dom_validacao_inconsistencia_localizacao_nao_capturada
    Inconsistencia.FALTA_SEM_JUSTIFICATIVA -> R.string.dom_validacao_inconsistencia_falta_sem_justificativa
}

/**
 * Detalhe da inconsistência detectada, já como frase, para a tela que só tem o [context] (C-88).
 *
 * Todo detalhe nasce em `DetalhesPendencia.kt` com chave de `TextoPendencias`, por isso basta a tabela das
 * pendências: a tela não depende de injeção e as capturas montam o composable direto. Um detalhe com chave de
 * outro assunto cairia na frase genérica do resolvedor; o teste de fidelidade da validação confere os seis.
 */
fun InconsistenciaDetectada.detalhesTexto(context: Context): String? =
    detalhes?.let { ResolvedorTextos(context, setOf(TabelaTextosPendencias)).de(it) }
