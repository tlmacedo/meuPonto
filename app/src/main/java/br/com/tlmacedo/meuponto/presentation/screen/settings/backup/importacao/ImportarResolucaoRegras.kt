package br.com.tlmacedo.meuponto.presentation.screen.settings.backup.importacao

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
    val rotulo: String,
    val titulo: String,
    val descricao: String,
    val acaoPrimaria: String,
) {
    APROVAR_ANOTACAO(
        rotulo = "Aprovar anotação",
        titulo = "Registrar anotação informativa",
        descricao = "Mantém o registro do banco zerado como anotação e evento neutro de auditoria.",
        acaoPrimaria = "Aprovar",
    ),
    IGNORAR_BANCO(
        rotulo = "Ignorar",
        titulo = "Ignorar banco zerado",
        descricao = "Descarta essa informação do arquivo sem criar anotação no app.",
        acaoPrimaria = "Ignorar",
    ),
    AUSENCIA(
        rotulo = "Ausência",
        titulo = "Converter em ausência",
        descricao = "Cria uma ausência no dia com horário e duração revisados por você.",
        acaoPrimaria = "Salvar ausência",
    ),
    SALDO(
        rotulo = "Saldo",
        titulo = "Converter em ajuste de saldo",
        descricao = "Cria um evento de banco de horas com crédito ou débito manual.",
        acaoPrimaria = "Salvar saldo",
    ),
    ANOTACAO(
        rotulo = "Anotação",
        titulo = "Aprovar apenas como anotação",
        descricao = "Guarda o ajuste manual só como referência, sem impactar ausências ou saldo.",
        acaoPrimaria = "Salvar anotação",
    ),
    IGNORAR_AJUSTE(
        rotulo = "Ignorar",
        titulo = "Ignorar ajuste manual",
        descricao = "Descarta esse ajuste do arquivo e não cria nenhum dado no app.",
        acaoPrimaria = "Ignorar ajuste",
    ),
    ADICIONAR_PONTO(
        rotulo = "Adicionar ponto",
        titulo = "Completar a sequência de batidas",
        descricao = "Adiciona uma nova batida para deixar o dia consistente antes da importação.",
        acaoPrimaria = "Adicionar ponto",
    ),
    REMOVER_ULTIMA(
        rotulo = "Remover última",
        titulo = "Remover a última batida do arquivo",
        descricao = "Descarta a batida final identificada no arquivo para corrigir a quantidade ímpar.",
        acaoPrimaria = "Remover batida",
    ),
    IGNORAR_DIA(
        rotulo = "Ignorar dia",
        titulo = "Ignorar as batidas deste dia",
        descricao = "Descarta todas as batidas importáveis deste dia e mantém o restante como está.",
        acaoPrimaria = "Ignorar dia",
    ),
    MANTER_APP(
        rotulo = "Manter app",
        titulo = "Preservar o que já existe no app",
        descricao = "Mantém os dados atuais do app e descarta os itens conflitantes do arquivo.",
        acaoPrimaria = "Manter dados",
    ),
    SUBSTITUIR_ARQUIVO(
        rotulo = "Substituir arquivo",
        titulo = "Usar os dados do arquivo",
        descricao = "Prioriza o conteúdo importado do Ponto Fácil para este dia.",
        acaoPrimaria = "Substituir",
    ),
    IGNORAR_CONFLITO(
        rotulo = "Ignorar",
        titulo = "Ignorar pendência",
        descricao = "Descarta os dados conflitantes deste item e segue sem importar esse trecho.",
        acaoPrimaria = "Ignorar",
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
): String? =
    when (aba) {
        ResolucaoAba.AUSENCIA -> when {
            duracaoSelecionadaMinutos == null || duracaoSelecionadaMinutos <= 0L -> "Informe uma duração válida para a ausência."
            else -> null
        }

        ResolucaoAba.SALDO -> if (saldoMinutos.toIntOrNull() == null) {
            "Digite um valor numérico em minutos para o ajuste de saldo."
        } else {
            null
        }

        ResolucaoAba.ADICIONAR_PONTO -> if (horaInicio == null) {
            "Escolha o horário da nova batida antes de aplicar."
        } else {
            null
        }

        ResolucaoAba.REMOVER_ULTIMA -> if (ultimaBatida == null) {
            "Não foi possível localizar a última batida do arquivo para remover."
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
): ConfirmacaoAcaoImportacao =
    when (aba) {
        ResolucaoAba.SUBSTITUIR_ARQUIVO -> ConfirmacaoAcaoImportacao(
            titulo = "Substituir dados do app por dados do arquivo?",
            descricao = "Essa escolha prioriza o conteúdo importado para ${
                pendencia.data.format(
                    DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR_LOCALE)
                )
            }. Revise se o arquivo está correto antes de seguir.",
            confirmarLabel = "Substituir",
            decisao = decisao,
        )

        ResolucaoAba.MANTER_APP -> ConfirmacaoAcaoImportacao(
            titulo = "Manter somente os dados atuais do app?",
            descricao = "As batidas importáveis desse dia serão descartadas para preservar o que já existe no app.",
            confirmarLabel = "Manter app",
            decisao = decisao,
        )

        ResolucaoAba.REMOVER_ULTIMA -> ConfirmacaoAcaoImportacao(
            titulo = "Remover a última batida do arquivo?",
            descricao = "Essa ação descarta uma batida da importação para corrigir a sequência do dia.",
            confirmarLabel = "Remover",
            decisao = decisao,
        )

        ResolucaoAba.IGNORAR_DIA -> ConfirmacaoAcaoImportacao(
            titulo = "Ignorar todas as batidas deste dia?",
            descricao = "As batidas importáveis desse dia não serão aplicadas no app.",
            confirmarLabel = "Ignorar dia",
            decisao = decisao,
        )

        ResolucaoAba.IGNORAR_AJUSTE,
        ResolucaoAba.IGNORAR_CONFLITO -> ConfirmacaoAcaoImportacao(
            titulo = "Ignorar esta pendência?",
            descricao = "Os dados relacionados a essa pendência serão descartados da importação.",
            confirmarLabel = "Ignorar",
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
): String =
    when (aba) {
        ResolucaoAba.APROVAR_ANOTACAO -> "Será criada uma anotação de banco zerado para manter o histórico dessa importação."
        ResolucaoAba.IGNORAR_BANCO -> "Nenhuma anotação será criada para este banco zerado."
        ResolucaoAba.AUSENCIA -> {
            val hora = horaInicio?.toString() ?: "hora a definir"
            val duracao = formatarDuracaoHumana(duracaoSelecionadaMinutos) ?: "duração a definir"
            "Será criada uma ausência no dia ${
                pendencia.data.format(
                    DateTimeFormatter.ofPattern(
                        "dd/MM/yyyy",
                        PT_BR_LOCALE
                    )
                )
            } com início às $hora e duração de $duracao."
        }

        ResolucaoAba.SALDO -> {
            val minutos = saldoMinutos.toIntOrNull()
            val sinal = if ((minutos ?: 0) > 0) "+" else ""
            val duracao = formatarDuracaoHumana(kotlin.math.abs((minutos ?: 0).toLong())) ?: "00min"
            "Será criado um evento de banco de horas de $sinal$duracao."
        }

        ResolucaoAba.ANOTACAO -> "Será registrada apenas uma anotação informativa, sem alterar banco de horas nem ausências."
        ResolucaoAba.IGNORAR_AJUSTE -> "O ajuste manual do arquivo será descartado."
        ResolucaoAba.ADICIONAR_PONTO -> "Será adicionada uma nova batida em ${horaInicio?.toString() ?: "horário a definir"} para completar a sequência do dia."
        ResolucaoAba.REMOVER_ULTIMA -> "A batida ${ultimaBatida?.toString() ?: "final"} será removida do lote importado."
        ResolucaoAba.IGNORAR_DIA -> "Todas as batidas importáveis deste dia serão ignoradas."
        ResolucaoAba.MANTER_APP -> "Os dados atuais do app serão preservados e os dados conflitantes do arquivo serão descartados."
        ResolucaoAba.SUBSTITUIR_ARQUIVO -> "O app passará a considerar os dados do arquivo como referência principal deste dia."
        ResolucaoAba.IGNORAR_CONFLITO -> "Essa pendência será descartada e nenhum novo dado desse conflito será importado."
    }
