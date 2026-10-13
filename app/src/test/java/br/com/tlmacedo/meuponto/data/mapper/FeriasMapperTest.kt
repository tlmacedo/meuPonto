package br.com.tlmacedo.meuponto.data.mapper

import br.com.tlmacedo.meuponto.domain.model.ausencia.Ausencia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.ConfiguracaoFerias
import br.com.tlmacedo.meuponto.domain.model.ferias.OrigemCiclo
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class FeriasMapperTest {
    @Test fun `ciclo faz ida e volta pela entidade`() {
        val ciclo = CicloFerias(
            id = 5, empregoId = 2, numero = 3,
            inicioAquisitivo = LocalDate.of(2024, 3, 15), fimAquisitivo = LocalDate.of(2025, 3, 14),
            fimConcessivo = LocalDate.of(2026, 3, 14), faltasAjuste = 7, ignorado = true,
            motivoIgnorado = "quitado fora do app", origem = OrigemCiclo.MANUAL, diasVendidos = 10,
            vendaSolicitadaEm = LocalDate.of(2025, 2, 1), observacao = "obs"
        )
        val volta = ciclo.toEntity().toDomain(numero = 3)
        assertThat(volta).isEqualTo(ciclo)
    }

    @Test fun `ciclo derivado sem id vira entidade com id zero`() {
        val ciclo = CicloFerias(
            id = null, empregoId = 1, numero = 1, inicioAquisitivo = LocalDate.of(2024, 1, 1),
            fimAquisitivo = LocalDate.of(2024, 12, 31), fimConcessivo = LocalDate.of(2025, 12, 31)
        )
        assertThat(ciclo.toEntity().id).isEqualTo(0)
    }

    @Test fun `origem desconhecida na entidade cai em automatico`() {
        val e = CicloFerias(null, 1, 1, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31), LocalDate.of(2025, 12, 31))
            .toEntity().copy(origem = "XPTO")
        assertThat(e.toDomain().origem).isEqualTo(OrigemCiclo.AUTOMATICO)
    }

    @Test fun `configuracao faz ida e volta`() {
        val c = ConfiguracaoFerias(1, LocalDate.of(2025, 3, 15), avisoMarcarFerias = true, antecedenciaConcessivoDias = 60)
        assertThat(c.toEntity().toDomain()).isEqualTo(c)
    }

    @Test fun `ausencia preserva periodoAquisitivoId nulo e preenchido na ida e volta`() {
        val base = Ausencia(
            empregoId = 1, tipo = TipoAusencia.Ferias,
            dataInicio = LocalDate.of(2025, 5, 5), dataFim = LocalDate.of(2025, 5, 20)
        )
        assertThat(base.toEntity().toDomain().periodoAquisitivoId).isNull()
        val vinculada = base.copy(periodoAquisitivoId = 9L)
        assertThat(vinculada.toEntity().periodoAquisitivoId).isEqualTo(9L)
        assertThat(vinculada.toEntity().toDomain().periodoAquisitivoId).isEqualTo(9L)
    }
}
