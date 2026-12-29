package br.com.tlmacedo.meuponto.core.texto.tabelas

import br.com.tlmacedo.meuponto.R
import br.com.tlmacedo.meuponto.core.texto.TabelaTextos
import br.com.tlmacedo.meuponto.domain.usecase.banco.TextoBancoHoras
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/** Erros e avisos do banco de horas (C-88). */
object TabelaTextosBancoHoras : TabelaTextos<TextoBancoHoras>(TextoBancoHoras::class) {
    override fun recurso(chave: TextoBancoHoras): Int = when (chave) {
        TextoBancoHoras.VERSAO_JORNADA_NAO_ENCONTRADA -> R.string.dom_banco_horas_versao_jornada_nao_encontrada
        TextoBancoHoras.BANCO_NAO_HABILITADO -> R.string.dom_banco_horas_banco_nao_habilitado
        TextoBancoHoras.INICIO_CICLO_NAO_CONFIGURADO -> R.string.dom_banco_horas_inicio_ciclo_nao_configurado
        TextoBancoHoras.FIM_CICLO_NAO_CALCULADO -> R.string.dom_banco_horas_fim_ciclo_nao_calculado
        TextoBancoHoras.PROXIMO_CICLO_NAO_CALCULADO -> R.string.dom_banco_horas_proximo_ciclo_nao_calculado
        TextoBancoHoras.CICLO_NAO_CONFIGURADO -> R.string.dom_banco_horas_ciclo_nao_configurado
        TextoBancoHoras.NENHUM_CICLO_RETROATIVO -> R.string.dom_banco_horas_nenhum_ciclo_retroativo
        TextoBancoHoras.CICLOS_RETROATIVOS_CRIADOS -> R.plurals.dom_banco_horas_ciclos_retroativos_criados
        TextoBancoHoras.ERRO_DESCONHECIDO -> R.string.dom_banco_horas_erro_desconhecido
        TextoBancoHoras.ERRO_COM_MENSAGEM -> R.string.dom_banco_horas_erro_com_mensagem
        TextoBancoHoras.CICLO_ENCERROU_ONTEM -> R.string.dom_banco_horas_ciclo_encerrou_ontem
        TextoBancoHoras.CICLO_ENCERROU_HA_DIAS -> R.string.dom_banco_horas_ciclo_encerrou_ha_dias
        TextoBancoHoras.CICLO_ENCERRA_HOJE -> R.string.dom_banco_horas_ciclo_encerra_hoje
        TextoBancoHoras.CICLO_ENCERRA_AMANHA -> R.string.dom_banco_horas_ciclo_encerra_amanha
        TextoBancoHoras.CICLO_ENCERRA_EM_DIAS -> R.string.dom_banco_horas_ciclo_encerra_em_dias
    }
}

/** Registra a tabela do banco de horas no conjunto que o `ResolvedorTextos` recebe. */
@Module
@InstallIn(SingletonComponent::class)
object TabelaTextosBancoHorasModule {
    @Provides
    @IntoSet
    fun tabelaTextosBancoHoras(): TabelaTextos<*> = TabelaTextosBancoHoras
}
