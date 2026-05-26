package br.com.tlmacedo.meuponto.domain.model.assinatura

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AssinaturaTestOverrideResolverTest {

    private val assinaturaPadrao = AssinaturaUsuario(
        usuarioId = "user123",
import java.time.LocalDateTime

class AssinaturaTestOverrideResolverTest {

    private val assinaturaReal = AssinaturaUsuario(
        usuarioId = "local_user",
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
    fun `deve retornar assinatura real quando override estiver desabilitado`() {
        val resultado = AssinaturaTestOverrideResolver.resolver(
            assinaturaReal = assinaturaReal,
            planoOverride = PlanoAssinatura.FREE,
            overrideHabilitado = false
        )

        assertThat(resultado).isEqualTo(assinaturaReal)
    }

    @Test
    fun `deve retornar assinatura real quando override estiver limpo`() {
        val resultado = AssinaturaTestOverrideResolver.resolver(
            assinaturaReal = assinaturaReal,
            planoOverride = null,
            overrideHabilitado = true
        )

        assertThat(resultado).isEqualTo(assinaturaReal)
    }

    @Test
    fun `deve forcar plano free quando override for free`() {
        val resultado = AssinaturaTestOverrideResolver.resolver(
            assinaturaReal = assinaturaReal,
            planoOverride = PlanoAssinatura.FREE,
            overrideHabilitado = true,
            agora = LocalDateTime.parse("2026-05-26T10:00:00")
        )

        assertThat(resultado.plano).isEqualTo(PlanoAssinatura.FREE)
        assertThat(resultado.origem).isEqualTo(OrigemAssinatura.ADMIN)
        assertThat(resultado.isPremiumAtivo).isFalse()
    }

    @Test
    fun `deve forcar plano premium quando override for premium`() {
        val resultado = AssinaturaTestOverrideResolver.resolver(
            assinaturaReal = assinaturaReal.copy(plano = PlanoAssinatura.FREE),
            planoOverride = PlanoAssinatura.PREMIUM,
            overrideHabilitado = true,
            agora = LocalDateTime.parse("2026-05-26T10:00:00")
        )

        assertThat(resultado.plano).isEqualTo(PlanoAssinatura.PREMIUM)
        assertThat(resultado.origem).isEqualTo(OrigemAssinatura.ADMIN)
        assertThat(resultado.isPremiumAtivo).isTrue()
    }

    @Test
    fun `deve forcar plano pro quando override for pro`() {
        val resultado = AssinaturaTestOverrideResolver.resolver(
            assinaturaReal = assinaturaReal.copy(plano = PlanoAssinatura.FREE),
            planoOverride = PlanoAssinatura.PRO,
            overrideHabilitado = true,
            agora = LocalDateTime.parse("2026-05-26T10:00:00")
        )

        assertThat(resultado.plano).isEqualTo(PlanoAssinatura.PRO)
        assertThat(resultado.origem).isEqualTo(OrigemAssinatura.ADMIN)
        assertThat(resultado.isPremiumAtivo).isTrue()
    }

    @Test
    fun `plano pro deve ser pago e ilimitado`() {
        assertThat(PlanoAssinatura.PRO.isPago).isTrue()
        assertThat(PlanoAssinatura.PRO.limiteEmpregos).isEqualTo(Int.MAX_VALUE)
    }
}
