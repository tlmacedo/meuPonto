package br.com.tlmacedo.meuponto.domain.usecase.ferias

import br.com.tlmacedo.meuponto.domain.model.ferias.CicloFerias
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

class GerarCiclosFeriasTest {

    private val admissao = LocalDate.of(2022, 3, 15)

    @Test fun `sem admissao nao gera ciclos`() =
        assertThat(GerarCiclosFerias.gerar(1, null, LocalDate.of(2026, 10, 12), emptyList(), null)).isEmpty()

    @Test fun `admissao no futuro nao gera ciclos`() =
        assertThat(GerarCiclosFerias.gerar(1, LocalDate.of(2027, 1, 1), LocalDate.of(2026, 10, 12), emptyList(), null)).isEmpty()

    @Test fun `gera do primeiro ciclo ate o que contem hoje`() {
        val ciclos = GerarCiclosFerias.gerar(1, admissao, LocalDate.of(2026, 10, 12), emptyList(), null)
        assertThat(ciclos.map { it.numero }).containsExactly(1, 2, 3, 4, 5).inOrder()
        val c1 = ciclos.first()
        assertThat(c1.inicioAquisitivo).isEqualTo(LocalDate.of(2022, 3, 15))
        assertThat(c1.fimAquisitivo).isEqualTo(LocalDate.of(2023, 3, 14))
        assertThat(c1.fimConcessivo).isEqualTo(LocalDate.of(2024, 3, 14))
        val c5 = ciclos.last()
        assertThat(c5.inicioAquisitivo).isEqualTo(LocalDate.of(2026, 3, 15)) // contem 12/10/2026
        assertThat(c5.fimAquisitivo).isEqualTo(LocalDate.of(2027, 3, 14))
    }

    @Test fun `ciclos consecutivos nao tem lacuna nem sobreposicao`() {
        val ciclos = GerarCiclosFerias.gerar(1, admissao, LocalDate.of(2030, 1, 1), emptyList(), null)
        ciclos.zipWithNext().forEach { (a, b) -> assertThat(b.inicioAquisitivo).isEqualTo(a.fimAquisitivo.plusDays(1)) }
    }

    @Test fun `admissao em 29 de fevereiro nao deixa lacuna`() {
        val ciclos = GerarCiclosFerias.gerar(1, LocalDate.of(2020, 2, 29), LocalDate.of(2025, 6, 1), emptyList(), null)
        ciclos.zipWithNext().forEach { (a, b) -> assertThat(b.inicioAquisitivo).isEqualTo(a.fimAquisitivo.plusDays(1)) }
        assertThat(ciclos.first().inicioAquisitivo).isEqualTo(LocalDate.of(2020, 2, 29))
        assertThat(ciclos[1].inicioAquisitivo).isEqualTo(LocalDate.of(2021, 2, 28))
    }

    @Test fun `ciclo persistido substitui o derivado de mesmo inicio e traz os dados do usuario`() {
        val persistido = CicloFerias(
            id = 7, empregoId = 1, numero = 0,
            inicioAquisitivo = LocalDate.of(2024, 3, 15), fimAquisitivo = LocalDate.of(2025, 3, 14),
            fimConcessivo = LocalDate.of(2026, 3, 14), diasVendidos = 10
        )
        val ciclos = GerarCiclosFerias.gerar(1, admissao, LocalDate.of(2026, 10, 12), listOf(persistido), null)
        val c3 = ciclos.single { it.inicioAquisitivo == LocalDate.of(2024, 3, 15) }
        assertThat(c3.id).isEqualTo(7)
        assertThat(c3.diasVendidos).isEqualTo(10)
        assertThat(c3.numero).isEqualTo(3)
        assertThat(ciclos).hasSize(5)
    }

    @Test fun `ponto de corte marca como ignorados os ciclos que comecam antes dele`() {
        val ciclos = GerarCiclosFerias.gerar(1, admissao, LocalDate.of(2026, 10, 12), emptyList(), LocalDate.of(2025, 3, 15))
        assertThat(ciclos.filter { it.ignoradoPorCorte }.map { it.numero }).containsExactly(1, 2, 3).inOrder()
        assertThat(ciclos.filter { !it.estaIgnorado }.map { it.numero }).containsExactly(4, 5).inOrder()
    }

    @Test fun `ciclo persistido manual fora da grade e mantido`() {
        val manual = CicloFerias(
            id = 9, empregoId = 1, numero = 0, inicioAquisitivo = LocalDate.of(2021, 6, 1),
            fimAquisitivo = LocalDate.of(2022, 5, 31), fimConcessivo = LocalDate.of(2023, 5, 31),
            origem = br.com.tlmacedo.meuponto.domain.model.ferias.OrigemCiclo.MANUAL
        )
        val ciclos = GerarCiclosFerias.gerar(1, admissao, LocalDate.of(2026, 10, 12), listOf(manual), null)
        assertThat(ciclos.any { it.id == 9L }).isTrue()
    }

    @Test fun `hoje no aniversario da admissao abre o novo ciclo e fecha o anterior`() {
        val ciclos = GerarCiclosFerias.gerar(1, admissao, LocalDate.of(2026, 3, 15), emptyList(), null)
        assertThat(ciclos.map { it.numero }).containsExactly(1, 2, 3, 4, 5).inOrder()
        val novo = ciclos.last()
        assertThat(novo.inicioAquisitivo).isEqualTo(LocalDate.of(2026, 3, 15))
        assertThat(novo.estaIgnorado).isFalse()
        val anterior = ciclos[3]
        assertThat(anterior.inicioAquisitivo).isEqualTo(LocalDate.of(2025, 3, 15))
        assertThat(anterior.fimAquisitivo).isEqualTo(LocalDate.of(2026, 3, 14))
    }

    @Test fun `ciclo persistido ignorado continua ignorado apos a geracao`() {
        val ignorado = CicloFerias(
            id = 4, empregoId = 1, numero = 0,
            inicioAquisitivo = LocalDate.of(2023, 3, 15), fimAquisitivo = LocalDate.of(2024, 3, 14),
            fimConcessivo = LocalDate.of(2025, 3, 14), ignorado = true, motivoIgnorado = "Período anterior ao registro"
        )
        val ciclos = GerarCiclosFerias.gerar(1, admissao, LocalDate.of(2026, 10, 12), listOf(ignorado), null)
        val c2 = ciclos.single { it.inicioAquisitivo == LocalDate.of(2023, 3, 15) }
        assertThat(c2.id).isEqualTo(4)
        assertThat(c2.ignorado).isTrue()
        assertThat(c2.estaIgnorado).isTrue()
        assertThat(c2.motivoIgnorado).isEqualTo("Período anterior ao registro")
    }

    @Test fun `concessivo derivado de admissao em 01 de marco termina em 29 de fevereiro bissexto`() {
        // Aquisitivo 01/03/2022..28/02/2023; concessivo deve terminar em 29/02/2024 (ano bissexto), não 28/02.
        val ciclos = GerarCiclosFerias.gerar(1, LocalDate.of(2022, 3, 1), LocalDate.of(2023, 6, 1), emptyList(), null)
        val c1 = ciclos.first()
        assertThat(c1.fimAquisitivo).isEqualTo(LocalDate.of(2023, 2, 28))
        assertThat(c1.fimConcessivo).isEqualTo(LocalDate.of(2024, 2, 29))
    }
}
