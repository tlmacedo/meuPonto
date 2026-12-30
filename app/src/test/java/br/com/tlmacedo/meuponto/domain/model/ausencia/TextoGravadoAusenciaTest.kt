package br.com.tlmacedo.meuponto.domain.model.ausencia

import br.com.tlmacedo.meuponto.data.local.database.dao.AusenciaDao
import br.com.tlmacedo.meuponto.data.repository.AusenciaRepositoryImpl
import br.com.tlmacedo.meuponto.domain.model.AuditLog
import br.com.tlmacedo.meuponto.domain.model.importacao.AusenciaResolvidaPontoFacil
import br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.service.AuditService
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.criacao.CriarAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ResultadoValidacaoSobreposicao
import br.com.tlmacedo.meuponto.domain.usecase.ausencia.validacao.ValidarSobreposicaoAusenciaUseCase
import br.com.tlmacedo.meuponto.domain.usecase.importacao.ImportacaoAssistidaPontoFacilEngine
import br.com.tlmacedo.meuponto.presentation.screen.ausencias.list.AusenciaFormUiState
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * Trava o texto de ausência que o app GRAVA (C-88, PR 15): a descrição padrão da coluna `ausencias.descricao`,
 * os motivos e o JSON de auditoria. Os valores esperados são literais copiados do código de antes da migração
 * (nunca `tipo.descricao`): há dado gravado com eles no aparelho das pessoas, então nenhum pode mudar nem
 * seguir o idioma do app. O rótulo de tela, que segue o idioma, é conferido em `TextosAusenciaFidelidadeTest`.
 */
class TextoGravadoAusenciaTest {

    private val inicio = LocalDate.of(2026, 1, 12)
    private val fim = LocalDate.of(2026, 1, 21)

    /** O valor gravado de cada tipo, como estava em `TipoAusencia.kt` antes do PR 15. */
    private val gravado: Map<TipoAusencia, String> = mapOf(
        TipoAusencia.Folga to "Folga semanal",
        TipoAusencia.Ferias to "Férias",
        TipoAusencia.Feriado.Oficial to "Feriado",
        TipoAusencia.Feriado.DiaPonte to "Dia ponte",
        TipoAusencia.Feriado.Facultativo to "Facultativo",
        TipoAusencia.Atestado to "Atestado",
        TipoAusencia.Declaracao to "Declaração",
        TipoAusencia.Abono to "Abono",
        TipoAusencia.DayOff to "Day off",
        TipoAusencia.Treinamento to "Treinamento",
        TipoAusencia.CompensacaoBanco to "Diminuir banco de horas",
        TipoAusencia.Falta.Justificada to "Falta justificada",
        TipoAusencia.Falta.Injustificada to "Falta injustificada",
    )

    @Test
    fun `descricao padrao gravada de cada tipo nao muda`() {
        assertEquals(TipoAusencia.todos.toSet(), gravado.keys)
        TipoAusencia.todos.forEach { assertEquals(gravado.getValue(it), it.descricao) }
    }

    @Test
    fun `descricao completa e descricao do tipo em portugues fixo, como podem estar gravadas`() {
        fun ausencia(tipo: TipoAusencia, folga: TipoFolga? = null) =
            Ausencia(empregoId = 1, tipo = tipo, tipoFolga = folga, dataInicio = inicio)

        assertEquals("Folga (Day-off)", ausencia(TipoAusencia.Folga, TipoFolga.DAY_OFF).tipoDescricaoCompleta)
        assertEquals("Folga (Compensação)", ausencia(TipoAusencia.Folga, TipoFolga.COMPENSACAO).tipoDescricaoCompleta)
        assertEquals("Folga semanal", ausencia(TipoAusencia.Folga).tipoDescricaoCompleta)
        // O subtipo só entra na Folga.
        assertEquals("Day off", ausencia(TipoAusencia.DayOff, TipoFolga.DAY_OFF).tipoDescricaoCompleta)
        TipoAusencia.todos.forEach {
            assertEquals(gravado.getValue(it), ausencia(it).tipoDescricaoCompleta)
            assertEquals(gravado.getValue(it), ausencia(it).tipoDescricao)
        }
    }

    @Test
    fun `fabricas de ausencia gravam a descricao de sempre`() {
        assertEquals("Férias", Ausencia.criarFerias(1, inicio, fim, inicio.minusYears(1), inicio.minusDays(1)).descricao)
        assertEquals("Atestado", Ausencia.criarAtestado(1, inicio, fim, "Repouso").descricao)
        assertEquals(
            "Declaração",
            Ausencia.criarDeclaracao(1, inicio, LocalTime.of(14, 0), 120, 120, "Consulta").descricao
        )
        assertEquals("Falta justificada", Ausencia.criarFaltaJustificada(1, inicio, fim, "Casamento").descricao)
        assertEquals("Falta injustificada", Ausencia.criarFaltaInjustificada(1, inicio, fim).descricao)
        assertEquals("Folga semanal", Ausencia.criarFolga(1, inicio, fim, null).descricao)
        assertEquals("Folga (Day-off)", Ausencia.criarFolgaDayOff(1, inicio).descricao)
        assertEquals("Folga (Compensação)", Ausencia.criarFolgaCompensacao(1, inicio).descricao)
        assertEquals("Folga (Day-off)", Ausencia.criarFolga(1, inicio, fim, null, TipoFolga.DAY_OFF).descricao)
        assertEquals("Folga (Compensação)", Ausencia.criarFolga(1, inicio, fim, null, TipoFolga.COMPENSACAO).descricao)
    }

    @Test
    fun `criar ausencia sem descricao grava a padrao do tipo e com descricao grava a da pessoa`() = runTest {
        val repositorio = mockk<AusenciaRepository>()
        val validar = mockk<ValidarSobreposicaoAusenciaUseCase>()
        val salva = slot<Ausencia>()
        coEvery { repositorio.inserir(capture(salva)) } returns 9L
        coEvery { validar(any(), any(), any(), any()) } returns ResultadoValidacaoSobreposicao.SemSobreposicao
        val criar = CriarAusenciaUseCase(repositorio, validar)

        TipoAusencia.todos.forEach { tipo ->
            criar(empregoId = 1, tipo = tipo, dataInicio = inicio, dataFim = fim)
            assertEquals(gravado.getValue(tipo), salva.captured.descricao)
        }
        criar(empregoId = 1, tipo = TipoAusencia.Ferias, dataInicio = inicio, dataFim = fim, descricao = "Viagem")
        assertEquals("Viagem", salva.captured.descricao)
    }

    @Test
    fun `formulario sem descricao grava a padrao do tipo`() {
        TipoAusencia.todos.forEach { tipo ->
            val estado = AusenciaFormUiState(empregoId = 1, tipo = tipo, dataInicio = inicio, dataFim = fim)
            assertEquals(gravado.getValue(tipo), estado.toAusencia().descricao)
        }
        val comTexto = AusenciaFormUiState(empregoId = 1, tipo = TipoAusencia.Ferias, descricao = "Viagem")
        assertEquals("Viagem", comTexto.toAusencia().descricao)
    }

    @Test
    fun `importacao assistida grava a descricao padrao do tipo`() {
        TipoAusencia.todos.forEach { tipo ->
            val resolvida = AusenciaResolvidaPontoFacil(
                tipoAusencia = tipo, dataInicio = inicio, dataFim = fim, observacao = "Importado"
            )
            val ausencia = ImportacaoAssistidaPontoFacilEngine.toAusencia(resolvida, empregoId = 1)
            assertEquals(gravado.getValue(tipo), ausencia.descricao)
        }
    }

    @Test
    fun `motivos e dados de auditoria da ausencia nao mudam`() = runTest {
        val logs = mutableListOf<AuditLog>()
        val auditoria = mockk<AuditLogRepository>()
        coEvery { auditoria.inserir(capture(logs)) } returns 1L
        val dao = mockk<AusenciaDao>(relaxed = true)
        coEvery { dao.inserir(any()) } returns 5L
        coEvery { dao.inserirTodas(any()) } returns listOf(6L, 7L)
        coEvery { dao.buscarPorId(any()) } returns null
        val repositorio = AusenciaRepositoryImpl(dao, AuditService(auditoria))
        val ferias = Ausencia(id = 5, empregoId = 7, tipo = TipoAusencia.Ferias, dataInicio = inicio, dataFim = fim)
        val falta = ferias.copy(id = 0, tipo = TipoAusencia.Falta.Injustificada, observacao = "Sem aviso")

        repositorio.inserir(ferias)
        repositorio.atualizar(ferias)
        repositorio.excluir(ferias)
        repositorio.inserirTodas(listOf(falta, ferias.copy(tipo = TipoAusencia.CompensacaoBanco)))

        assertEquals(
            listOf(
                "Ausência criada: Férias de 12/01/2026 a 21/01/2026",
                "Ausência atualizada: Férias",
                "Ausência excluída: Férias de 12/01/2026 a 21/01/2026",
                "Ausência criada em lote: Falta injustificada",
                "Ausência criada em lote: Diminuir banco de horas",
            ),
            logs.map { it.motivo }
        )
        assertEquals(
            "{id=5, empregoId=7, tipo=Férias, tipoDescricao=Férias, dataInicio=12/01/2026, " +
                "dataFim=21/01/2026, observacao=null, ativa=true}",
            logs[0].dadosNovos
        )
        assertEquals(
            "{id=0, empregoId=7, tipo=Falta injustificada, tipoDescricao=Falta injustificada, " +
                "dataInicio=12/01/2026, dataFim=21/01/2026, observacao=Sem aviso, ativa=true}",
            logs[3].dadosNovos
        )
    }
}
