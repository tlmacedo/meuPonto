package br.com.tlmacedo.meuponto.domain.model.assinatura

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AssinaturaTestOverrideResolverTest {

    private val assinaturaPadrao = AssinaturaUsuario(
        usuarioId = "user123",
        plano = PlanoAssinatura.PREMIUM,
        origem = OrigemAssinatura.GOOGLE_PLAY
    )

    @Test
    fun `sem override deve retornar assinatura real`() {
        val resultado = AssinaturaTestOverrideResolver.combinar(assinaturaPadrao, null)
        assertThat(resultado).isEqualTo(assinaturaPadrao)
    }

    @Test
    fun `override REAL deve retornar assinatura real`() {
        val resultado = AssinaturaTestOverrideResolver.combinar(assinaturaPadrao, "REAL")
        assertThat(resultado).isEqualTo(assinaturaPadrao)
    }

    @Test
    fun `override FREE deve retornar plano FREE`() {
        val resultado = AssinaturaTestOverrideResolver.combinar(assinaturaPadrao, "FREE")
        assertThat(resultado.plano).isEqualTo(PlanoAssinatura.FREE)
        assertThat(resultado.origem).isEqualTo(OrigemAssinatura.LOCAL)
    }

    @Test
    fun `override PREMIUM deve retornar plano PREMIUM`() {
        val resultado = AssinaturaTestOverrideResolver.combinar(assinaturaPadrao, "PREMIUM")
        assertThat(resultado.plano).isEqualTo(PlanoAssinatura.PREMIUM)
        assertThat(resultado.origem).isEqualTo(OrigemAssinatura.LOCAL)
    }

    @Test
    fun `override PRO deve retornar plano PRO`() {
        val resultado = AssinaturaTestOverrideResolver.combinar(assinaturaPadrao, "PRO")
        assertThat(resultado.plano).isEqualTo(PlanoAssinatura.PRO)
        assertThat(resultado.origem).isEqualTo(OrigemAssinatura.LOCAL)
    }

    @Test
    fun `override invalido deve retornar assinatura real`() {
        val resultado = AssinaturaTestOverrideResolver.combinar(assinaturaPadrao, "INVALIDO")
        assertThat(resultado).isEqualTo(assinaturaPadrao)
    }

    @Test
    fun `override deve manter usuarioId original`() {
        val resultado = AssinaturaTestOverrideResolver.combinar(assinaturaPadrao, "FREE")
        assertThat(resultado.usuarioId).isEqualTo(assinaturaPadrao.usuarioId)
    }
}
