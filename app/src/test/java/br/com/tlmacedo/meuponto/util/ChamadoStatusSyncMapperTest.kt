package br.com.tlmacedo.meuponto.util

import br.com.tlmacedo.meuponto.domain.model.chamado.StatusChamado
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ChamadoStatusSyncMapperTest {

    @Test
    fun `permite pedido de informacao enviado pela equipe`() {
        val resultado = ChamadoStatusSyncMapper.podeAplicarTransicaoRemota(
            statusAtual = StatusChamado.ENVIADO_PARA_EQUIPE,
            statusRemoto = StatusChamado.AGUARDANDO_USUARIO,
        )

        assertThat(resultado).isTrue()
    }

    @Test
    fun `permite retorno com solucao aguardando versao`() {
        val resultado = ChamadoStatusSyncMapper.podeAplicarTransicaoRemota(
            statusAtual = StatusChamado.ENVIADO_PARA_EQUIPE,
            statusRemoto = StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
        )

        assertThat(resultado).isTrue()
    }

    @Test
    fun `permite conclusao depois do teste da solucao`() {
        val resultado = ChamadoStatusSyncMapper.podeAplicarTransicaoRemota(
            statusAtual = StatusChamado.SOLUCAO_INSTALADA_AGUARDANDO_TESTE,
            statusRemoto = StatusChamado.FECHADO,
        )

        assertThat(resultado).isTrue()
    }

    @Test
    fun `bloqueia regressao de resolvido para enviado`() {
        val resultado = ChamadoStatusSyncMapper.podeAplicarTransicaoRemota(
            statusAtual = StatusChamado.RESOLVIDO_AGUARDANDO_VERSAO,
            statusRemoto = StatusChamado.ENVIADO_PARA_EQUIPE,
        )

        assertThat(resultado).isFalse()
    }

    @Test
    fun `permite retorno para equipe depois de informacao do usuario`() {
        val resultado = ChamadoStatusSyncMapper.podeAplicarTransicaoRemota(
            statusAtual = StatusChamado.AGUARDANDO_USUARIO,
            statusRemoto = StatusChamado.ENVIADO_PARA_EQUIPE,
        )

        assertThat(resultado).isTrue()
    }

    @Test
    fun `status igual nao produz alteracao`() {
        val resultado = ChamadoStatusSyncMapper.podeAplicarTransicaoRemota(
            statusAtual = StatusChamado.ENVIADO_PARA_EQUIPE,
            statusRemoto = StatusChamado.ENVIADO_PARA_EQUIPE,
        )

        assertThat(resultado).isFalse()
    }
}
