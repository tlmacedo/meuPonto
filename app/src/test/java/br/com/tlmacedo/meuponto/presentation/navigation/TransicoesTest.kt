package br.com.tlmacedo.meuponto.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TransicoesTest {

    @Test
    fun `navegacao comum e hierarquica`() {
        assertThat(RegrasTransicao.paraFrente(MeuPontoDestinations.HOME, MeuPontoDestinations.SETTINGS))
            .isEqualTo(PerfilTransicao.Hierarquico)
    }

    @Test
    fun `formularios e criacao sao modais`() {
        listOf(
            MeuPontoDestinations.CHAMADO_CREATE,
            MeuPontoDestinations.EDIT_PONTO,
            MeuPontoDestinations.NOVA_AUSENCIA,
            MeuPontoDestinations.EDITAR_AUSENCIA,
            MeuPontoDestinations.NOVO_FERIADO,
            MeuPontoDestinations.EDITAR_FERIADO,
            MeuPontoDestinations.EDITAR_EMPREGO
        ).forEach {
            assertThat(RegrasTransicao.paraFrente(MeuPontoDestinations.HOME, it))
                .isEqualTo(PerfilTransicao.Modal)
        }
    }

    @Test
    fun `saindo do onboarding e instantaneo`() {
        assertThat(RegrasTransicao.paraFrente(MeuPontoDestinations.ONBOARDING, MeuPontoDestinations.HOME))
            .isEqualTo(PerfilTransicao.Instantaneo)
    }

    @Test
    fun `rota nula cai em hierarquico sem falhar`() {
        assertThat(RegrasTransicao.paraFrente(null, null)).isEqualTo(PerfilTransicao.Hierarquico)
        assertThat(RegrasTransicao.paraFrente(MeuPontoDestinations.HOME, null)).isEqualTo(PerfilTransicao.Hierarquico)
        assertThat(RegrasTransicao.aoVoltar(null, null)).isEqualTo(PerfilTransicao.Hierarquico)
    }

    @Test
    fun `voltar de um formulario usa o perfil modal`() {
        assertThat(RegrasTransicao.aoVoltar(saindo = MeuPontoDestinations.EDIT_PONTO, voltando = MeuPontoDestinations.HOME))
            .isEqualTo(PerfilTransicao.Modal)
    }

    @Test
    fun `com animacoes desligadas todo perfil vira troca instantanea`() {
        PerfilTransicao.entries.forEach { perfil ->
            assertThat(Transicoes.entrar(perfil, desligado = true)).isEqualTo(EnterTransition.None)
            assertThat(Transicoes.sair(perfil, desligado = true)).isEqualTo(ExitTransition.None)
            assertThat(Transicoes.entrarAoVoltar(perfil, desligado = true)).isEqualTo(EnterTransition.None)
            assertThat(Transicoes.sairAoVoltar(perfil, desligado = true)).isEqualTo(ExitTransition.None)
        }
    }

    @Test
    fun `voltar ao onboarding e instantaneo`() {
        assertThat(RegrasTransicao.aoVoltar(saindo = MeuPontoDestinations.HOME, voltando = MeuPontoDestinations.ONBOARDING))
            .isEqualTo(PerfilTransicao.Instantaneo)
    }

    @Test
    fun `com animacoes ligadas os perfis animam`() {
        PerfilTransicao.entries.forEach { perfil ->
            assertThat(Transicoes.entrar(perfil, desligado = false)).isNotEqualTo(EnterTransition.None)
            assertThat(Transicoes.sair(perfil, desligado = false)).isNotEqualTo(ExitTransition.None)
            assertThat(Transicoes.entrarAoVoltar(perfil, desligado = false)).isNotEqualTo(EnterTransition.None)
            assertThat(Transicoes.sairAoVoltar(perfil, desligado = false)).isNotEqualTo(ExitTransition.None)
        }
    }
}
