package br.com.tlmacedo.meuponto.domain.model.feriado

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.MonthDay

/**
 * Testes de regressão para aplicação geográfica de feriados.
 *
 * Fase 1.5:
 * - Nacional aplica para todos.
 * - Estadual exige UF compatível.
 * - Municipal exige UF e município compatíveis.
 */
class FeriadoAplicabilidadeTest {

    @Test
    fun `feriado nacional deve aplicar para qualquer emprego`() {
        val feriado = Feriado(
            nome = "Independência",
            tipo = TipoFeriado.NACIONAL,
            recorrencia = RecorrenciaFeriado.ANUAL,
            abrangencia = AbrangenciaFeriado.GLOBAL,
            diaMes = MonthDay.of(9, 7),
            observacao = null
        )

        assertTrue(
            feriado.aplicavelPara(
                empregoIdVerificar = 1L,
                ufEmprego = "SP",
                municipioEmprego = "São Paulo"
            )
        )

        assertTrue(
            feriado.aplicavelPara(
                empregoIdVerificar = 2L,
                ufEmprego = "RJ",
                municipioEmprego = "Rio de Janeiro"
            )
        )
    }

    @Test
    fun `feriado estadual deve aplicar somente para mesma UF`() {
        val feriadoSp = Feriado(
            nome = "Data estadual SP",
            tipo = TipoFeriado.ESTADUAL,
            recorrencia = RecorrenciaFeriado.ANUAL,
            abrangencia = AbrangenciaFeriado.GLOBAL,
            diaMes = MonthDay.of(7, 9),
            uf = "SP",
            observacao = null
        )

        assertTrue(
            feriadoSp.aplicavelPara(
                empregoIdVerificar = 1L,
                ufEmprego = "SP",
                municipioEmprego = "Campinas"
            )
        )

        assertFalse(
            feriadoSp.aplicavelPara(
                empregoIdVerificar = 2L,
                ufEmprego = "RJ",
                municipioEmprego = "Rio de Janeiro"
            )
        )
    }

    @Test
    fun `feriado estadual sem UF configurada nao deve virar nacional por acidente`() {
        val feriadoSemUf = Feriado(
            nome = "Estadual sem UF",
            tipo = TipoFeriado.ESTADUAL,
            recorrencia = RecorrenciaFeriado.ANUAL,
            abrangencia = AbrangenciaFeriado.GLOBAL,
            diaMes = MonthDay.of(7, 9),
            uf = null,
            observacao = null
        )

        assertFalse(
            feriadoSemUf.aplicavelPara(
                empregoIdVerificar = 1L,
                ufEmprego = "SP",
                municipioEmprego = "São Paulo"
            )
        )
    }

    @Test
    fun `feriado municipal deve aplicar somente para mesma UF e mesmo municipio`() {
        val feriadoCampinas = Feriado(
            nome = "Aniversário de Campinas",
            tipo = TipoFeriado.MUNICIPAL,
            recorrencia = RecorrenciaFeriado.ANUAL,
            abrangencia = AbrangenciaFeriado.GLOBAL,
            diaMes = MonthDay.of(7, 14),
            uf = "SP",
            municipio = "Campinas",
            observacao = null
        )

        assertTrue(
            feriadoCampinas.aplicavelPara(
                empregoIdVerificar = 1L,
                ufEmprego = "SP",
                municipioEmprego = "Campinas"
            )
        )

        assertFalse(
            "Mesmo estado, município diferente não deve aplicar.",
            feriadoCampinas.aplicavelPara(
                empregoIdVerificar = 2L,
                ufEmprego = "SP",
                municipioEmprego = "Santos"
            )
        )

        assertFalse(
            "Mesmo município textual em UF diferente não deve aplicar.",
            feriadoCampinas.aplicavelPara(
                empregoIdVerificar = 3L,
                ufEmprego = "RJ",
                municipioEmprego = "Campinas"
            )
        )
    }

    @Test
    fun `feriado municipal sem municipio configurado nao deve aplicar para todos da UF`() {
        val feriadoMunicipalIncompleto = Feriado(
            nome = "Municipal incompleto",
            tipo = TipoFeriado.MUNICIPAL,
            recorrencia = RecorrenciaFeriado.ANUAL,
            abrangencia = AbrangenciaFeriado.GLOBAL,
            diaMes = MonthDay.of(7, 14),
            uf = "SP",
            municipio = null,
            observacao = null
        )

        assertFalse(
            feriadoMunicipalIncompleto.aplicavelPara(
                empregoIdVerificar = 1L,
                ufEmprego = "SP",
                municipioEmprego = "Campinas"
            )
        )
    }

    @Test
    fun `feriado especifico por emprego deve respeitar empregoId antes da localidade`() {
        val feriadoEspecifico = Feriado(
            nome = "Feriado interno",
            tipo = TipoFeriado.PONTE,
            recorrencia = RecorrenciaFeriado.UNICO,
            abrangencia = AbrangenciaFeriado.EMPREGO_ESPECIFICO,
            empregoId = 10L,
            observacao = null
        )

        assertTrue(
            feriadoEspecifico.aplicavelPara(
                empregoIdVerificar = 10L,
                ufEmprego = "SP",
                municipioEmprego = "Campinas"
            )
        )

        assertFalse(
            feriadoEspecifico.aplicavelPara(
                empregoIdVerificar = 20L,
                ufEmprego = "SP",
                municipioEmprego = "Campinas"
            )
        )
    }
}
