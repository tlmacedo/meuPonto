package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.TextoConciliacao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros e avisos da conciliação de excedentes (C-88). */
object TabelaTextosConciliacao : TabelaTextos<TextoConciliacao>(TextoConciliacao::class) {
    override fun recurso(chave: TextoConciliacao): Int = when (chave) {
        TextoConciliacao.DIVERGENCIA_FALHOU -> R.string.dom_conciliacao_divergencia_falhou
        TextoConciliacao.DECISAO_MINUTOS_INVALIDOS -> R.string.dom_conciliacao_decisao_minutos_invalidos
        TextoConciliacao.DECISAO_SEM_JUSTIFICATIVA -> R.string.dom_conciliacao_decisao_sem_justificativa
        TextoConciliacao.COMPETENCIA_INVALIDA -> R.string.dom_conciliacao_competencia_invalida
        TextoConciliacao.TOLERANCIA_FORA_DA_CATEGORIA -> R.string.dom_conciliacao_tolerancia_fora_da_categoria
        TextoConciliacao.PREVIA_FALHOU -> R.string.dom_conciliacao_previa_falhou
        TextoConciliacao.PREVIA_MISTURADA -> R.string.dom_conciliacao_previa_misturada
        TextoConciliacao.APLICAR_FALHOU -> R.string.dom_conciliacao_aplicar_falhou
        TextoConciliacao.TOLERANCIA_JA_REVERTIDA -> R.string.dom_conciliacao_tolerancia_ja_revertida
        TextoConciliacao.DECISAO_ACIMA_DO_PENDENTE -> R.string.dom_conciliacao_decisao_acima_do_pendente
        TextoConciliacao.PERIODO_INVALIDO -> R.string.dom_conciliacao_periodo_invalido
        TextoConciliacao.LISTAGEM_FALHOU -> R.string.dom_conciliacao_listagem_falhou
        TextoConciliacao.DIA_FALHOU -> R.string.dom_conciliacao_dia_falhou
        TextoConciliacao.ERRO_INESPERADO -> R.string.dom_conciliacao_erro_inesperado
        TextoConciliacao.PERIODO_LONGO -> R.string.dom_conciliacao_periodo_longo
        TextoConciliacao.REPROCESSAMENTO_FALHOU -> R.string.dom_conciliacao_reprocessamento_falhou
        TextoConciliacao.REPROCESSAMENTO_DIA_FALHOU -> R.string.dom_conciliacao_reprocessamento_dia_falhou
        TextoConciliacao.EXTRATO_MINUTOS_NEGATIVOS -> R.string.dom_conciliacao_extrato_minutos_negativos
        TextoConciliacao.EXTRATO_SEM_CODIGO -> R.string.dom_conciliacao_extrato_sem_codigo
        TextoConciliacao.EXTRATO_SEM_DESCRICAO -> R.string.dom_conciliacao_extrato_sem_descricao
        TextoConciliacao.EXTRATO_FALHOU -> R.string.dom_conciliacao_extrato_falhou
        TextoConciliacao.REVERSAO_SEM_JUSTIFICATIVA -> R.string.dom_conciliacao_reversao_sem_justificativa
        TextoConciliacao.MOVIMENTO_NAO_ENCONTRADO -> R.string.dom_conciliacao_movimento_nao_encontrado
        TextoConciliacao.REVERSAO_FALHOU -> R.string.dom_conciliacao_reversao_falhou
        TextoConciliacao.SIMULACAO_MINUTOS_NEGATIVOS -> R.string.dom_conciliacao_simulacao_minutos_negativos
        TextoConciliacao.SIMULACAO_SALARIO_INVALIDO -> R.string.dom_conciliacao_simulacao_salario_invalido
        TextoConciliacao.SIMULACAO_SEM_CARGO -> R.string.dom_conciliacao_simulacao_sem_cargo
        TextoConciliacao.SIMULACAO_SALARIO_ZERADO -> R.string.dom_conciliacao_simulacao_salario_zerado
        TextoConciliacao.SIMULACAO_SEM_JORNADA -> R.string.dom_conciliacao_simulacao_sem_jornada
        TextoConciliacao.SIMULACAO_DIVISOR_INVALIDO -> R.string.dom_conciliacao_simulacao_divisor_invalido
        TextoConciliacao.SIMULACAO_ADICIONAIS_NEGATIVOS -> R.string.dom_conciliacao_simulacao_adicionais_negativos
        TextoConciliacao.SIMULACAO_FALHOU -> R.string.dom_conciliacao_simulacao_falhou
        TextoConciliacao.MOVIMENTO_DE_VERSAO_NOVA -> R.string.dom_conciliacao_movimento_de_versao_nova
        TextoConciliacao.MOVIMENTO_DE_VERSAO_NOVA_REVERSAO -> R.string.dom_conciliacao_movimento_de_versao_nova_reversao
        TextoConciliacao.MOVIMENTO_EXIGE_AJUSTE -> R.string.dom_conciliacao_movimento_exige_ajuste
        TextoConciliacao.MOVIMENTO_NAO_ADMITE_AJUSTE -> R.string.dom_conciliacao_movimento_nao_admite_ajuste
        TextoConciliacao.AJUSTE_DO_MOVIMENTO_INVALIDO -> R.string.dom_conciliacao_ajuste_do_movimento_invalido
    }
}

/** Registra a tabela da conciliação no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosConciliacaoModule {
    @Provides
    @IntoSet
    fun tabelaTextosConciliacao(): TabelaTextos<*> = TabelaTextosConciliacao
}
