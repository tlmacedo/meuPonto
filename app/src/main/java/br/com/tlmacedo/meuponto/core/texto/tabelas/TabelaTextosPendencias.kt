package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.pendencias.TextoPendencias
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros ao justificar, detalhes das pendências do dia e sugestões de justificativa (C-88). */
object TabelaTextosPendencias : TabelaTextos<TextoPendencias>(TextoPendencias::class) {
    override fun recurso(chave: TextoPendencias): Int = when (chave) {
        TextoPendencias.MOTIVO_DO_LOTE_OBRIGATORIO -> R.string.dom_pendencias_motivo_do_lote_obrigatorio
        TextoPendencias.JUSTIFICATIVA_NAO_SALVA -> R.string.dom_pendencias_justificativa_nao_salva
        TextoPendencias.DETALHE_TURNO_EXCEDIDO -> R.string.dom_pendencias_detalhe_turno_excedido
        TextoPendencias.DETALHE_JORNADA_EXCEDIDA -> R.string.dom_pendencias_detalhe_jornada_excedida
        TextoPendencias.DETALHE_EXCEDENTE_NAO_CONTABILIZADO -> R.string.dom_pendencias_detalhe_excedente_nao_contabilizado
        TextoPendencias.DETALHE_DESCANSO_ENTRE_DIAS -> R.string.dom_pendencias_detalhe_descanso_entre_dias
        TextoPendencias.DETALHE_DISTANCIA_DO_LOCAL -> R.string.dom_pendencias_detalhe_distancia_do_local
        TextoPendencias.DETALHE_INTERVALO_REALIZADO -> R.string.dom_pendencias_detalhe_intervalo_realizado
        TextoPendencias.SUGESTAO_CORRECAO_MANUAL_DE_REGISTRO -> R.string.dom_pendencias_sugestao_correcao_manual_de_registro
        TextoPendencias.SUGESTAO_ESQUECIMENTO_DE_REGISTRO -> R.string.dom_pendencias_sugestao_esquecimento_de_registro
        TextoPendencias.SUGESTAO_SAIDA_ANTECIPADA_POR_EMERGENCIA -> R.string.dom_pendencias_sugestao_saida_antecipada_por_emergencia
        TextoPendencias.SUGESTAO_FALHA_TECNICA_NO_DISPOSITIVO -> R.string.dom_pendencias_sugestao_falha_tecnica_no_dispositivo
        TextoPendencias.SUGESTAO_INTERVALO_REDUZIDO_POR_DEMANDA -> R.string.dom_pendencias_sugestao_intervalo_reduzido_por_demanda
        TextoPendencias.SUGESTAO_RETORNO_ANTECIPADO_PARA_REUNIAO -> R.string.dom_pendencias_sugestao_retorno_antecipado_para_reuniao
        TextoPendencias.SUGESTAO_NECESSIDADE_URGENTE_DE_ATENDIMENTO -> R.string.dom_pendencias_sugestao_necessidade_urgente_de_atendimento
        TextoPendencias.SUGESTAO_FINALIZACAO_DE_TAREFA_CRITICA -> R.string.dom_pendencias_sugestao_finalizacao_de_tarefa_critica
        TextoPendencias.SUGESTAO_COBERTURA_DE_ESCALA -> R.string.dom_pendencias_sugestao_cobertura_de_escala
        TextoPendencias.SUGESTAO_ATRASO_EM_INTERVALO_POR_DEMANDA -> R.string.dom_pendencias_sugestao_atraso_em_intervalo_por_demanda
        TextoPendencias.SUGESTAO_TRABALHO_EXTRA_AUTORIZADO -> R.string.dom_pendencias_sugestao_trabalho_extra_autorizado
        TextoPendencias.SUGESTAO_DEMANDA_EXCEPCIONAL_DE_PROJETO -> R.string.dom_pendencias_sugestao_demanda_excepcional_de_projeto
        TextoPendencias.SUGESTAO_PLANTAO_ESTENDIDO -> R.string.dom_pendencias_sugestao_plantao_estendido
        TextoPendencias.SUGESTAO_CONVOCACAO_EMERGENCIAL -> R.string.dom_pendencias_sugestao_convocacao_emergencial
        TextoPendencias.SUGESTAO_TROCA_DE_TURNO_AUTORIZADA -> R.string.dom_pendencias_sugestao_troca_de_turno_autorizada
        TextoPendencias.SUGESTAO_ESCALA_ESPECIAL_DE_TRABALHO -> R.string.dom_pendencias_sugestao_escala_especial_de_trabalho
        TextoPendencias.SUGESTAO_EXTRAVIO_DE_COMPROVANTE_FISICO -> R.string.dom_pendencias_sugestao_extravio_de_comprovante_fisico
        TextoPendencias.SUGESTAO_PROBLEMA_NA_CAMERA -> R.string.dom_pendencias_sugestao_problema_na_camera
        TextoPendencias.SUGESTAO_COMPROVANTE_COM_A_GERENCIA -> R.string.dom_pendencias_sugestao_comprovante_com_a_gerencia
        TextoPendencias.SUGESTAO_TRABALHO_EXTERNO_AUTORIZADO -> R.string.dom_pendencias_sugestao_trabalho_externo_autorizado
        TextoPendencias.SUGESTAO_VISITA_A_CLIENTE -> R.string.dom_pendencias_sugestao_visita_a_cliente
        TextoPendencias.SUGESTAO_DESLOCAMENTO_ENTRE_UNIDADES -> R.string.dom_pendencias_sugestao_deslocamento_entre_unidades
        TextoPendencias.SUGESTAO_TRABALHO_EM_FERIADO_AUTORIZADO -> R.string.dom_pendencias_sugestao_trabalho_em_feriado_autorizado
        TextoPendencias.SUGESTAO_ESCALA_DE_FOLGA_ALTERADA -> R.string.dom_pendencias_sugestao_escala_de_folga_alterada
        TextoPendencias.SUGESTAO_COMPENSACAO_DE_HORAS -> R.string.dom_pendencias_sugestao_compensacao_de_horas
        TextoPendencias.SUGESTAO_ATRASO_COMPENSADO_EM_OUTRO_DIA -> R.string.dom_pendencias_sugestao_atraso_compensado_em_outro_dia
        TextoPendencias.SUGESTAO_SAIDA_ANTECIPADA_AUTORIZADA -> R.string.dom_pendencias_sugestao_saida_antecipada_autorizada
        TextoPendencias.SUGESTAO_PROBLEMA_PESSOAL -> R.string.dom_pendencias_sugestao_problema_pessoal
        TextoPendencias.SUGESTAO_LIBERACAO_ANTECIPADA_PELA_CHEFIA -> R.string.dom_pendencias_sugestao_liberacao_antecipada_pela_chefia
        TextoPendencias.SUGESTAO_COMPENSACAO_DE_BANCO_DE_HORAS -> R.string.dom_pendencias_sugestao_compensacao_de_banco_de_horas
        TextoPendencias.SUGESTAO_FALTA_PARCIAL_JUSTIFICADA -> R.string.dom_pendencias_sugestao_falta_parcial_justificada
        TextoPendencias.SUGESTAO_CORRECAO_DE_ERRO_DE_DIGITACAO -> R.string.dom_pendencias_sugestao_correcao_de_erro_de_digitacao
        TextoPendencias.SUGESTAO_AJUSTE_CONFORME_COMPROVANTE -> R.string.dom_pendencias_sugestao_ajuste_conforme_comprovante
        TextoPendencias.SUGESTAO_CORRECAO_MANUAL_DE_HORARIO -> R.string.dom_pendencias_sugestao_correcao_manual_de_horario
        TextoPendencias.SUGESTAO_REGISTRO_DE_PONTO_ESQUECIDO -> R.string.dom_pendencias_sugestao_registro_de_ponto_esquecido
        TextoPendencias.SUGESTAO_AJUSTE_RETROATIVO_AUTORIZADO -> R.string.dom_pendencias_sugestao_ajuste_retroativo_autorizado
        TextoPendencias.SUGESTAO_CORRECAO_DE_FUSO_OU_DATA -> R.string.dom_pendencias_sugestao_correcao_de_fuso_ou_data
        TextoPendencias.SUGESTAO_ERRO_DE_REGISTRO_CORRIGIDO -> R.string.dom_pendencias_sugestao_erro_de_registro_corrigido
        TextoPendencias.SUGESTAO_FALHA_NO_SISTEMA_DE_PONTO -> R.string.dom_pendencias_sugestao_falha_no_sistema_de_ponto
        TextoPendencias.SUGESTAO_AJUSTE_AUTORIZADO_PELO_GESTOR -> R.string.dom_pendencias_sugestao_ajuste_autorizado_pelo_gestor
        TextoPendencias.SUGESTAO_NECESSIDADE_DE_SERVICO -> R.string.dom_pendencias_sugestao_necessidade_de_servico
        TextoPendencias.SUGESTAO_ESCALA_DE_TRABALHO_ALTERADA -> R.string.dom_pendencias_sugestao_escala_de_trabalho_alterada
        TextoPendencias.SUGESTAO_RETORNO_ANTECIPADO_AUTORIZADO -> R.string.dom_pendencias_sugestao_retorno_antecipado_autorizado
        TextoPendencias.SUGESTAO_DEMANDA_EXCESSIVA_DE_TRABALHO -> R.string.dom_pendencias_sugestao_demanda_excessiva_de_trabalho
        TextoPendencias.SUGESTAO_FINALIZACAO_DE_TAREFA_URGENTE -> R.string.dom_pendencias_sugestao_finalizacao_de_tarefa_urgente
        TextoPendencias.SUGESTAO_HORA_EXTRA_AUTORIZADA -> R.string.dom_pendencias_sugestao_hora_extra_autorizada
        TextoPendencias.SUGESTAO_AJUSTE_PARA_CONFORMIDADE -> R.string.dom_pendencias_sugestao_ajuste_para_conformidade
        TextoPendencias.SUGESTAO_CORRECAO_MANUAL -> R.string.dom_pendencias_sugestao_correcao_manual
        TextoPendencias.SUGESTAO_INFORMACAO_ADICIONAL_ANEXADA -> R.string.dom_pendencias_sugestao_informacao_adicional_anexada
        TextoPendencias.SUGESTAO_OUTRO_MOTIVO -> R.string.dom_pendencias_sugestao_outro_motivo
    }
}

/** Registra a tabela das pendências no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosPendenciasModule {
    @Provides
    @IntoSet
    fun tabelaTextosPendencias(): TabelaTextos<*> = TabelaTextosPendencias
}
