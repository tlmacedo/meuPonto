package br.com.tlmacedo.meuponto.presentation.screen.home

import br.com.tlmacedo.meuponto.domain.model.Emprego
import br.com.tlmacedo.meuponto.domain.model.Ponto
import br.com.tlmacedo.meuponto.domain.model.ResumoDia
import br.com.tlmacedo.meuponto.domain.model.ausencia.TipoAusencia
import br.com.tlmacedo.meuponto.domain.texto.texto
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Dados do "Compartilhar o dia": mesmos valores do card e fotos realmente existentes. */
class HomeCompartilharDiaTest {

    @get:Rule
    val pasta = TemporaryFolder()

    private val data = LocalDate.of(2026, 10, 12) // dia passado fixo: nada depende do relógio real

    private fun ponto(id: Long, hora: LocalTime, dataReal: LocalDate = data, competencia: LocalDate = data) = Ponto(
        id = id,
        empregoId = 1L,
        dataHora = dataReal.atTime(hora),
        horaConsiderada = hora,
        data = competencia,
        criadoEm = LocalDateTime.of(2026, 10, 12, 0, 0),
        atualizadoEm = LocalDateTime.of(2026, 10, 12, 0, 0),
        updatedAt = 0L
    )

    private fun estado(
        pontos: List<Ponto>,
        resumo: ResumoDia = ResumoDia(data = data)
    ) = HomeUiState(
        dataSelecionada = data,
        horaAtual = LocalTime.of(20, 0),
        pontosHoje = pontos,
        resumoDia = resumo,
        empregoAtivo = Emprego(
            id = 1L, nome = "SIDIA",
            criadoEm = LocalDateTime.of(2026, 10, 12, 0, 0),
            atualizadoEm = LocalDateTime.of(2026, 10, 12, 0, 0)
        ),
        nomeUsuarioLogado = "Thiago"
    )

    @Test
    fun `turno aberto vira saida nula e entrada sem saida`() {
        val dados = estado(
            listOf(
                ponto(1, LocalTime.of(8, 18)), ponto(2, LocalTime.of(12, 29)), ponto(3, LocalTime.of(13, 40))
            )
        ).paraCompartilhamento()
        assertThat(dados.turnos).hasSize(2)
        assertThat(dados.turnos[0].saida).isEqualTo(LocalTime.of(12, 29))
        assertThat(dados.turnos[1].entrada).isEqualTo(LocalTime.of(13, 40))
        assertThat(dados.turnos[1].saida).isNull()
    }

    @Test
    fun `horarios sao os reais batidos e nao os considerados`() {
        val real = ponto(1, LocalTime.of(8, 18)).copy(horaConsiderada = LocalTime.of(8, 30))
        val dados = estado(listOf(real, ponto(2, LocalTime.of(12, 29)))).paraCompartilhamento()
        assertThat(dados.turnos.single().entrada).isEqualTo(LocalTime.of(8, 18))
    }

    @Test
    fun `leva o intervalo real e o considerado do almoco e o tempo abonado`() {
        val pontos = listOf(
            ponto(1, LocalTime.of(8, 0)), ponto(2, LocalTime.of(12, 0)),
            ponto(3, LocalTime.of(13, 11)), ponto(4, LocalTime.of(17, 0))
        )
        val resumo = ResumoDia(data = data, intervaloPrevistoMinutos = 60, toleranciaIntervaloMinutos = 15)
        val completo = br.com.tlmacedo.meuponto.domain.usecase.ponto.ResumoDiaCompleto(
            data = data, resumoDia = resumo, pontos = pontos, tempoAbonadoMinutosCalculado = 60
        )
        val dados = estado(pontos, resumo).copy(resumoDiaCompleto = completo).paraCompartilhamento()
        assertThat(dados.abonadoMinutos).isEqualTo(60)
        val almoco = dados.turnos[1]
        assertThat(almoco.pausaAntesRealMinutos).isEqualTo(71)
        assertThat(almoco.pausaAntesConsideradaMinutos).isEqualTo(60)
        assertThat(dados.turnos[0].pausaAntesRealMinutos).isNull()
    }

    @Test
    fun `turno que cruza a meia-noite marca saida no dia seguinte`() {
        val dados = estado(
            listOf(
                ponto(1, LocalTime.of(22, 0)),
                ponto(2, LocalTime.of(6, 0), dataReal = data.plusDays(1), competencia = data)
            )
        ).paraCompartilhamento()
        assertThat(dados.turnos.single().saidaNoDiaSeguinte).isTrue()
    }

    @Test
    fun `usa os valores visuais do card e nao os do ResumoDia legado`() {
        val uiState = estado(
            listOf(
                ponto(1, LocalTime.of(8, 0)), ponto(2, LocalTime.of(12, 0)),
                ponto(3, LocalTime.of(13, 0)), ponto(4, LocalTime.of(17, 0))
            )
        )
        val dados = uiState.paraCompartilhamento()
        assertThat(dados.trabalhadoMinutos).isEqualTo(uiState.horasTrabalhadasDiaVisualMinutos)
        assertThat(dados.trabalhadoMinutos).isGreaterThan(0)
        assertThat(dados.saldoDiaMinutos).isEqualTo(uiState.saldoDiaVisualMinutos)
        assertThat(dados.bancoHorasMinutos).isEqualTo(uiState.bancoHorasVisualMinutos)
    }

    @Test
    fun `leva nome do usuario empresa e descricao da ausencia`() {
        val dados = estado(
            pontos = emptyList(),
            resumo = ResumoDia(data = data, tipoAusencia = TipoAusencia.Ferias)
        ).paraCompartilhamento()
        assertThat(dados.nomeUsuario).isEqualTo("Thiago")
        assertThat(dados.nomeEmpresa).isEqualTo("SIDIA")
        assertThat(dados.descricaoAusencia).isEqualTo(TipoAusencia.Ferias.texto())
        assertThat(dados.turnos).isEmpty()
    }

    @Test
    fun `dia sem fotos devolve lista vazia sem erro`() {
        assertThat(selecionarArquivosDeFotos(listOf(null, null)) { File(it) }).isEmpty()
    }

    @Test
    fun `arquivo de foto inexistente e ignorado e os existentes mantem a ordem`() {
        val a = pasta.newFile("a.jpg")
        val b = pasta.newFile("b.jpg")
        val resolver = { caminho: String -> File(pasta.root, caminho) }
        val lista = selecionarArquivosDeFotos(listOf("a.jpg", "fantasma.jpg", null, "b.jpg"), resolver)
        assertThat(lista).containsExactly(a, b).inOrder()
    }

    // ── Nome no cabeçalho: mesma ordem usada pelo app na splash (CHM-20261110-DED31C20) ──────────────

    private val usuario = br.com.tlmacedo.meuponto.domain.model.Usuario(
        id = "u1", nome = "Thiago Leiros Macedo", email = "x@y.z"
    )

    @Test
    fun `nome usa primeiro o apelido salvo nas preferencias`() = kotlinx.coroutines.test.runTest {
        val nome = resolverNomeParaCompartilhar({ "Thiago" }, { "Outro" }, usuario)
        assertThat(nome).isEqualTo("Thiago")
    }

    @Test
    fun `sem apelido nas preferencias usa o do ultimo usuario`() = kotlinx.coroutines.test.runTest {
        val nome = resolverNomeParaCompartilhar({ "  " }, { "Tiago" }, usuario)
        assertThat(nome).isEqualTo("Tiago")
    }

    @Test
    fun `sem nenhum apelido usa o nome do usuario logado`() = kotlinx.coroutines.test.runTest {
        val nome = resolverNomeParaCompartilhar({ null }, { null }, usuario)
        assertThat(nome).isEqualTo("Thiago Leiros Macedo")
    }

    @Test
    fun `sem nada devolve nulo`() = kotlinx.coroutines.test.runTest {
        assertThat(resolverNomeParaCompartilhar({ null }, { "" }, null)).isNull()
    }
}
