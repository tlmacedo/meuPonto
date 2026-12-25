package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

import android.content.res.Resources
import androidx.annotation.StringRes
import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.importacao.DecisaoPendenciaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.DiaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.PendenciaImportacaoAssistidaPontoFacil
import br.com.tlmacedo.meuponto.domain.model.importacao.TipoPendenciaImportacaoAssistida
import br.com.tlmacedo.meuponto.domain.usecase.importacao.ImportacaoAssistidaPontoFacilEngine
import java.time.LocalTime
import java.time.format.DateTimeFormatter

internal enum class ResolucaoAba(
    @param:StringRes val rotulo: Int,
    @param:StringRes val titulo: Int,
    @param:StringRes val descricao: Int,
    @param:StringRes val acaoPrimaria: Int,
) {
    APROVAR_ANOTACAO(
        rotulo = R.string.importar_aprovar_anotacao,
        titulo = R.string.importar_registrar_anotacao_informativa,
        descricao = R.string.importar_mantem_o_registro_do_banco,
        acaoPrimaria = R.string.importar_aprovar,
    ),
    IGNORAR_BANCO(
        rotulo = R.string.importar_ignorar,
        titulo = R.string.importar_ignorar_banco_zerado,
        descricao = R.string.importar_descarta_essa_informacao_do_arquivo,
        acaoPrimaria = R.string.importar_ignorar,
    ),
    AUSENCIA(
        rotulo = R.string.importar_ausencia,
        titulo = R.string.importar_converter_em_ausencia,
        descricao = R.string.importar_cria_uma_ausencia_no_dia,
        acaoPrimaria = R.string.importar_salvar_ausencia,
    ),
    SALDO(
        rotulo = R.string.importar_saldo,
        titulo = R.string.importar_converter_em_ajuste_de_saldo,
        descricao = R.string.importar_cria_um_evento_de_banco,
        acaoPrimaria = R.string.importar_salvar_saldo,
    ),
    ANOTACAO(
        rotulo = R.string.importar_anotacao,
        titulo = R.string.importar_aprovar_apenas_como_anotacao,
        descricao = R.string.importar_guarda_o_ajuste_manual_so,
        acaoPrimaria = R.string.importar_salvar_anotacao,
    ),
    IGNORAR_AJUSTE(
        rotulo = R.string.importar_ignorar,
        titulo = R.string.importar_ignorar_ajuste_manual,
        descricao = R.string.importar_descarta_esse_ajuste_do_arquivo,
        acaoPrimaria = R.string.importar_ignorar_ajuste,
    ),
    ADICIONAR_PONTO(
        rotulo = R.string.importar_adicionar_ponto,
        titulo = R.string.importar_completar_a_sequencia_de_batidas,
        descricao = R.string.importar_adiciona_uma_nova_batida_para,
        acaoPrimaria = R.string.importar_adicionar_ponto,
    ),
    REMOVER_ULTIMA(
        rotulo = R.string.importar_remover_ultima,
        titulo = R.string.importar_remover_a_ultima_batida_do,
        descricao = R.string.importar_descarta_a_batida_final_identificada,
        acaoPrimaria = R.string.importar_remover_batida,
    ),
    IGNORAR_DIA(
        rotulo = R.string.importar_ignorar_dia,
        titulo = R.string.importar_ignorar_as_batidas_deste_dia,
        descricao = R.string.importar_descarta_todas_as_batidas_importaveis,
        acaoPrimaria = R.string.importar_ignorar_dia,
    ),
    MANTER_APP(
        rotulo = R.string.importar_manter_app,
        titulo = R.string.importar_preservar_o_que_ja_existe,
        descricao = R.string.importar_mantem_os_dados_atuais_do,
        acaoPrimaria = R.string.importar_manter_dados,
    ),
    SUBSTITUIR_ARQUIVO(
        rotulo = R.string.importar_substituir_arquivo,
        titulo = R.string.importar_usar_os_dados_do_arquivo,
        descricao = R.string.importar_prioriza_o_conteudo_importado_do,
        acaoPrimaria = R.string.importar_substituir,
    ),
    IGNORAR_CONFLITO(
        rotulo = R.string.importar_ignorar,
        titulo = R.string.importar_ignorar_pendencia,
        descricao = R.string.importar_descarta_os_dados_conflitantes_deste,
        acaoPrimaria = R.string.importar_ignorar,
    ),
}

internal data class ConfirmacaoAcaoImportacao(
    val titulo: String,
    val descricao: String,
    val confirmarLabel: String,
    val decisao: DecisaoPendenciaPontoFacil,
)

internal fun resolverDuracaoInicial(pendencia: PendenciaImportacaoAssistidaPontoFacil): Long? =
    when (val decisao = pendencia.decisao) {
        is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> decisao.duracaoMinutos
        else -> pendencia.duracaoSugeridaMinutos
    }

internal fun resolverSaldoInicial(pendencia: PendenciaImportacaoAssistidaPontoFacil): Int =
    when (val decisao = pendencia.decisao) {
        is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco -> decisao.minutos
        else -> ImportacaoAssistidaPontoFacilEngine.inferirMinutosAjuste(
            pendencia.detalheOriginal ?: pendencia.descricao,
            pendencia.duracaoSugeridaMinutos,
        )
    }

internal fun sugerirAbaInicialResolucao(
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
): ResolucaoAba =
    when (val decisao = pendencia.decisao) {
        is DecisaoPendenciaPontoFacil.AprovarAnotacaoBancoZerado -> ResolucaoAba.APROVAR_ANOTACAO
        is DecisaoPendenciaPontoFacil.IgnorarBancoZerado -> ResolucaoAba.IGNORAR_BANCO
        is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia -> ResolucaoAba.AUSENCIA
        is DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco -> ResolucaoAba.SALDO
        is DecisaoPendenciaPontoFacil.AprovarAjusteManualComoAnotacao -> ResolucaoAba.ANOTACAO
        is DecisaoPendenciaPontoFacil.IgnorarAjusteManual -> ResolucaoAba.IGNORAR_AJUSTE
        is DecisaoPendenciaPontoFacil.CorrigirBatidaImparAdicionandoPonto -> ResolucaoAba.ADICIONAR_PONTO
        is DecisaoPendenciaPontoFacil.CorrigirBatidaImparRemovendoBatida -> ResolucaoAba.REMOVER_ULTIMA
        is DecisaoPendenciaPontoFacil.IgnorarDiaComBatidaImpar -> ResolucaoAba.IGNORAR_DIA
        is DecisaoPendenciaPontoFacil.ManterDadosAtuaisDoApp -> ResolucaoAba.MANTER_APP
        is DecisaoPendenciaPontoFacil.SubstituirDadosDoDiaPeloArquivo -> ResolucaoAba.SUBSTITUIR_ARQUIVO
        is DecisaoPendenciaPontoFacil.IgnorarPendencia -> ResolucaoAba.IGNORAR_CONFLITO
        null -> when (pendencia.tipo) {
            TipoPendenciaImportacaoAssistida.BANCO_ZERADO -> ResolucaoAba.APROVAR_ANOTACAO
            TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL -> when {
                pendencia.duracaoSugeridaMinutos != null -> ResolucaoAba.AUSENCIA
                ImportacaoAssistidaPontoFacilEngine.inferirSinalSaldo(
                    pendencia.detalheOriginal ?: pendencia.descricao
                ) != null -> ResolucaoAba.SALDO

                else -> ResolucaoAba.ANOTACAO
            }

            TipoPendenciaImportacaoAssistida.BATIDA_IMPAR -> ResolucaoAba.ADICIONAR_PONTO
            TipoPendenciaImportacaoAssistida.DUPLICATA_PROVAVEL,
            TipoPendenciaImportacaoAssistida.CONFLITO_AUSENCIA_EXISTENTE,
            TipoPendenciaImportacaoAssistida.EVENTO_DESCONHECIDO -> ResolucaoAba.MANTER_APP
        }
    }

internal fun abasDisponiveis(
    tipo: TipoPendenciaImportacaoAssistida,
): List<ResolucaoAba> =
    when (tipo) {
        TipoPendenciaImportacaoAssistida.BANCO_ZERADO -> listOf(
            ResolucaoAba.APROVAR_ANOTACAO,
            ResolucaoAba.IGNORAR_BANCO,
        )

        TipoPendenciaImportacaoAssistida.AJUSTE_MANUAL -> listOf(
            ResolucaoAba.AUSENCIA,
            ResolucaoAba.SALDO,
            ResolucaoAba.ANOTACAO,
            ResolucaoAba.IGNORAR_AJUSTE,
        )

        TipoPendenciaImportacaoAssistida.BATIDA_IMPAR -> listOf(
            ResolucaoAba.ADICIONAR_PONTO,
            ResolucaoAba.REMOVER_ULTIMA,
            ResolucaoAba.IGNORAR_DIA,
        )

        TipoPendenciaImportacaoAssistida.DUPLICATA_PROVAVEL,
        TipoPendenciaImportacaoAssistida.CONFLITO_AUSENCIA_EXISTENTE,
        TipoPendenciaImportacaoAssistida.EVENTO_DESCONHECIDO -> listOf(
            ResolucaoAba.MANTER_APP,
            ResolucaoAba.SUBSTITUIR_ARQUIVO,
            ResolucaoAba.IGNORAR_CONFLITO,
        )
    }

internal fun validarResolucao(
    aba: ResolucaoAba,
    horaInicio: LocalTime?,
    duracaoSelecionadaMinutos: Long?,
    saldoMinutos: String,
    ultimaBatida: LocalTime?,
): Int? =
    when (aba) {
        ResolucaoAba.AUSENCIA -> when {
            duracaoSelecionadaMinutos == null || duracaoSelecionadaMinutos <= 0L -> R.string.importar_informe_uma_duracao_valida_para
            else -> null
        }

        ResolucaoAba.SALDO -> if (saldoMinutos.toIntOrNull() == null) {
            R.string.importar_digite_um_valor_numerico_em
        } else {
            null
        }

        ResolucaoAba.ADICIONAR_PONTO -> if (horaInicio == null) {
            R.string.importar_escolha_o_horario_da_nova
        } else {
            null
        }

        ResolucaoAba.REMOVER_ULTIMA -> if (ultimaBatida == null) {
            R.string.importar_nao_foi_possivel_localizar_a
        } else {
            null
        }

        else -> null
    }

internal fun construirDecisaoSelecionada(
    aba: ResolucaoAba,
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
    tipoAusencia: TipoAusencia,
    horaInicio: LocalTime?,
    duracaoSelecionadaMinutos: Long?,
    observacao: String,
    saldoMinutos: String,
    ultimaBatida: LocalTime?,
): DecisaoPendenciaPontoFacil? =
    when (aba) {
        ResolucaoAba.APROVAR_ANOTACAO -> DecisaoPendenciaPontoFacil.AprovarAnotacaoBancoZerado(
            pendencia.id,
            observacao = observacao,
        )

        ResolucaoAba.IGNORAR_BANCO -> DecisaoPendenciaPontoFacil.IgnorarBancoZerado(pendencia.id)
        ResolucaoAba.AUSENCIA -> {
            val duracao = duracaoSelecionadaMinutos ?: return null
            DecisaoPendenciaPontoFacil.ConverterAjusteManualEmAusencia(
                pendenciaId = pendencia.id,
                tipoAusencia = tipoAusencia,
                dataInicio = pendencia.data,
                dataFim = pendencia.data,
                horaInicio = horaInicio,
                duracaoMinutos = duracao,
                observacao = observacao,
            )
        }

        ResolucaoAba.SALDO -> {
            val minutos = saldoMinutos.toIntOrNull() ?: return null
            DecisaoPendenciaPontoFacil.ConverterAjusteManualEmSaldoBanco(
                pendenciaId = pendencia.id,
                data = pendencia.data,
                minutos = minutos,
                inferenciaAutomatica = ImportacaoAssistidaPontoFacilEngine.inferirSinalSaldo(
                    pendencia.detalheOriginal ?: pendencia.descricao
                ) != null,
                observacao = observacao,
            )
        }

        ResolucaoAba.ANOTACAO -> DecisaoPendenciaPontoFacil.AprovarAjusteManualComoAnotacao(
            pendencia.id,
            observacao = observacao,
        )

        ResolucaoAba.IGNORAR_AJUSTE -> DecisaoPendenciaPontoFacil.IgnorarAjusteManual(pendencia.id)
        ResolucaoAba.ADICIONAR_PONTO -> {
            val hora = horaInicio ?: return null
            DecisaoPendenciaPontoFacil.CorrigirBatidaImparAdicionandoPonto(
                pendenciaId = pendencia.id,
                data = pendencia.data,
                horarioNovoPonto = hora,
            )
        }

        ResolucaoAba.REMOVER_ULTIMA -> {
            val ultima = ultimaBatida ?: return null
            DecisaoPendenciaPontoFacil.CorrigirBatidaImparRemovendoBatida(
                pendenciaId = pendencia.id,
                data = pendencia.data,
                horarioRemovido = ultima,
                removerUltimaBatida = true,
            )
        }

        ResolucaoAba.IGNORAR_DIA -> DecisaoPendenciaPontoFacil.IgnorarDiaComBatidaImpar(pendencia.id)
        ResolucaoAba.MANTER_APP -> DecisaoPendenciaPontoFacil.ManterDadosAtuaisDoApp(pendencia.id)
        ResolucaoAba.SUBSTITUIR_ARQUIVO -> DecisaoPendenciaPontoFacil.SubstituirDadosDoDiaPeloArquivo(
            pendencia.id
        )

        ResolucaoAba.IGNORAR_CONFLITO -> DecisaoPendenciaPontoFacil.IgnorarPendencia(pendencia.id)
    }

internal fun requerConfirmacaoAcao(
    aba: ResolucaoAba,
    dia: DiaImportacaoAssistidaPontoFacil?,
): Boolean =
    when (aba) {
        ResolucaoAba.SUBSTITUIR_ARQUIVO,
        ResolucaoAba.REMOVER_ULTIMA,
        ResolucaoAba.IGNORAR_DIA,
        ResolucaoAba.IGNORAR_AJUSTE,
        ResolucaoAba.IGNORAR_CONFLITO -> true

        ResolucaoAba.MANTER_APP -> !dia?.batidasArquivo.isNullOrEmpty() || !dia?.eventosArquivo.isNullOrEmpty()
        else -> false
    }

internal fun criarConfirmacaoAcao(
    aba: ResolucaoAba,
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
    decisao: DecisaoPendenciaPontoFacil,
    resources: Resources,
): ConfirmacaoAcaoImportacao =
    when (aba) {
        ResolucaoAba.SUBSTITUIR_ARQUIVO -> ConfirmacaoAcaoImportacao(
            titulo = resources.getString(R.string.importar_substituir_dados_do_app_por),
            descricao = resources.getString(
                R.string.importar_essa_escolha_prioriza_o_conteudo,
                pendencia.data.format(
                    DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR_LOCALE)
                ),
            ),
            confirmarLabel = resources.getString(R.string.importar_substituir),
            decisao = decisao,
        )

        ResolucaoAba.MANTER_APP -> ConfirmacaoAcaoImportacao(
            titulo = resources.getString(R.string.importar_manter_somente_os_dados_atuais),
            descricao = resources.getString(R.string.importar_as_batidas_importaveis_desse_dia),
            confirmarLabel = resources.getString(R.string.importar_manter_app),
            decisao = decisao,
        )

        ResolucaoAba.REMOVER_ULTIMA -> ConfirmacaoAcaoImportacao(
            titulo = resources.getString(R.string.importar_remover_a_ultima_batida_do_2),
            descricao = resources.getString(R.string.importar_essa_acao_descarta_uma_batida),
            confirmarLabel = resources.getString(R.string.importar_remover),
            decisao = decisao,
        )

        ResolucaoAba.IGNORAR_DIA -> ConfirmacaoAcaoImportacao(
            titulo = resources.getString(R.string.importar_ignorar_todas_as_batidas_deste),
            descricao = resources.getString(R.string.importar_as_batidas_importaveis_desse_dia_2),
            confirmarLabel = resources.getString(R.string.importar_ignorar_dia),
            decisao = decisao,
        )

        ResolucaoAba.IGNORAR_AJUSTE,
        ResolucaoAba.IGNORAR_CONFLITO -> ConfirmacaoAcaoImportacao(
            titulo = resources.getString(R.string.importar_ignorar_esta_pendencia),
            descricao = resources.getString(R.string.importar_os_dados_relacionados_a_essa),
            confirmarLabel = resources.getString(R.string.importar_ignorar),
            decisao = decisao,
        )

        else -> error("A confirmação só deve ser criada para ações destrutivas.")
    }

internal fun descreverImpactoResolucao(
    aba: ResolucaoAba,
    pendencia: PendenciaImportacaoAssistidaPontoFacil,
    horaInicio: LocalTime?,
    duracaoSelecionadaMinutos: Long?,
    saldoMinutos: String,
    ultimaBatida: LocalTime?,
    resources: Resources,
): String =
    when (aba) {
        ResolucaoAba.APROVAR_ANOTACAO -> resources.getString(R.string.importar_sera_criada_uma_anotacao_de)
        ResolucaoAba.IGNORAR_BANCO -> resources.getString(R.string.importar_nenhuma_anotacao_sera_criada_para)
        ResolucaoAba.AUSENCIA -> {
            val hora = horaInicio?.toString() ?: resources.getString(R.string.importar_hora_a_definir)
            val duracao = formatarDuracaoHumana(duracaoSelecionadaMinutos) ?: resources.getString(R.string.importar_duracao_a_definir)
            resources.getString(
                R.string.importar_sera_criada_uma_ausencia_no,
                pendencia.data.format(
                    DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy",
                        PT_BR_LOCALE
                )
                ),
                hora,
                duracao,
            )
        }

        ResolucaoAba.SALDO -> {
            val minutos = saldoMinutos.toIntOrNull()
            val sinal = if ((minutos ?: 0) > 0) "+" else ""
            val duracao = formatarDuracaoHumana(kotlin.math.abs((minutos ?: 0).toLong())) ?: "00min"
            resources.getString(R.string.importar_sera_criado_um_evento_de, sinal, duracao)
        }

        ResolucaoAba.ANOTACAO -> resources.getString(R.string.importar_sera_registrada_apenas_uma_anotacao)
        ResolucaoAba.IGNORAR_AJUSTE -> resources.getString(R.string.importar_o_ajuste_manual_do_arquivo)
        ResolucaoAba.ADICIONAR_PONTO -> resources.getString(
            R.string.importar_sera_adicionada_uma_nova_batida,
            horaInicio?.toString() ?: resources.getString(R.string.importar_horario_a_definir),
        )
        ResolucaoAba.REMOVER_ULTIMA -> resources.getString(
            R.string.importar_a_batida_sera_removida_do,
            ultimaBatida?.toString() ?: resources.getString(R.string.importar_final),
        )
        ResolucaoAba.IGNORAR_DIA -> resources.getString(R.string.importar_todas_as_batidas_importaveis_deste)
        ResolucaoAba.MANTER_APP -> resources.getString(R.string.importar_os_dados_atuais_do_app)
        ResolucaoAba.SUBSTITUIR_ARQUIVO -> resources.getString(R.string.importar_o_app_passara_a_considerar)
        ResolucaoAba.IGNORAR_CONFLITO -> resources.getString(R.string.importar_essa_pendencia_sera_descartada_e)
    }
