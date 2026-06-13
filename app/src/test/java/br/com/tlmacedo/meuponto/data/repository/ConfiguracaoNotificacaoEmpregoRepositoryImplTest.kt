package br.com.tlmacedo.meuponto.data.repository

import br.com.tlmacedo.meuponto.data.local.database.dao.ConfiguracaoNotificacaoEmpregoDao
import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoNotificacaoEmpregoEntity
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ConfiguracaoNotificacaoEmpregoRepositoryImplTest {

    private val dao = FakeConfiguracaoNotificacaoEmpregoDao(empregos = setOf(1L, 2L, 3L))
    private val repository = ConfiguracaoNotificacaoEmpregoRepositoryImpl(dao)

    @Test
    fun `salvar e obter mantem configuracao independente por emprego`() = runTest {
        val configEmprego1 = ConfiguracaoNotificacoes(
            horaComecaAtivo = true,
            entradaAntesMinutos = 5,
            horaIntervaloAtivo = true,
            retornoAntesMinutos = 15,
            bancoHorasPositivoAtivo = false
        )
        val configEmprego2 = ConfiguracaoNotificacoes(
            horaComecaAtivo = false,
            entradaAntesMinutos = 20,
            horaIntervaloAtivo = false,
            retornoAntesMinutos = 30,
            bancoHorasPositivoAtivo = true
        )

        repository.salvar(empregoId = 1L, configEmprego1)
        repository.salvar(empregoId = 2L, configEmprego2)

        assertThat(repository.obterOuCriar(1L, ConfiguracaoNotificacoes()).entradaAntesMinutos)
            .isEqualTo(5)
        assertThat(repository.obterOuCriar(1L, ConfiguracaoNotificacoes()).bancoHorasPositivoAtivo)
            .isFalse()
        assertThat(repository.obterOuCriar(2L, ConfiguracaoNotificacoes()).entradaAntesMinutos)
            .isEqualTo(20)
        assertThat(repository.obterOuCriar(2L, ConfiguracaoNotificacoes()).bancoHorasPositivoAtivo)
            .isTrue()
    }

    @Test
    fun `obterOuCriar cria configuracao fallback quando emprego ainda nao possui linha`() =
        runTest {
            val fallback = ConfiguracaoNotificacoes(
                entradaAntesMinutos = 12,
                intervaloAntesMinutos = 7,
                saidaAntesMinutos = 9,
                tocarIncessantemente = true
            )

            val config = repository.obterOuCriar(empregoId = 3L, fallback = fallback)

            assertThat(config.entradaAntesMinutos).isEqualTo(12)
            assertThat(config.intervaloAntesMinutos).isEqualTo(7)
            assertThat(config.saidaAntesMinutos).isEqualTo(9)
            assertThat(config.tocarIncessantemente).isTrue()
            assertThat(dao.buscarPorEmpregoId(3L)).isNotNull()
        }

    @Test
    fun `garantirParaEmpregosSemConfiguracao nao sobrescreve configuracao existente`() = runTest {
        repository.salvar(
            empregoId = 1L,
            config = ConfiguracaoNotificacoes(entradaAntesMinutos = 3)
        )

        repository.garantirParaEmpregosSemConfiguracao(
            ConfiguracaoNotificacoes(entradaAntesMinutos = 25)
        )

        assertThat(repository.obterOuCriar(1L, ConfiguracaoNotificacoes()).entradaAntesMinutos)
            .isEqualTo(3)
        assertThat(repository.obterOuCriar(2L, ConfiguracaoNotificacoes()).entradaAntesMinutos)
            .isEqualTo(25)
        assertThat(repository.obterOuCriar(3L, ConfiguracaoNotificacoes()).entradaAntesMinutos)
            .isEqualTo(25)
    }

    @Test
    fun `observar emite alteracoes apenas do emprego solicitado`() = runTest {
        repository.salvar(1L, ConfiguracaoNotificacoes(entradaAntesMinutos = 4))
        repository.salvar(2L, ConfiguracaoNotificacoes(entradaAntesMinutos = 8))

        assertThat(repository.observar(1L).first().entradaAntesMinutos).isEqualTo(4)
        assertThat(repository.observar(2L).first().entradaAntesMinutos).isEqualTo(8)
    }
}

private class FakeConfiguracaoNotificacaoEmpregoDao(
    private val empregos: Set<Long>
) : ConfiguracaoNotificacaoEmpregoDao {

    private val state =
        MutableStateFlow<Map<Long, ConfiguracaoNotificacaoEmpregoEntity>>(emptyMap())
    private var nextId = 1L

    override suspend fun inserir(configuracao: ConfiguracaoNotificacaoEmpregoEntity): Long {
        val id = configuracao.id.takeIf { it > 0 } ?: nextId++
        state.value = state.value + (configuracao.empregoId to configuracao.copy(id = id))
        return id
    }

    override suspend fun atualizar(configuracao: ConfiguracaoNotificacaoEmpregoEntity) {
        state.value = state.value + (configuracao.empregoId to configuracao)
    }

    override suspend fun buscarPorEmpregoId(empregoId: Long): ConfiguracaoNotificacaoEmpregoEntity? =
        state.value[empregoId]

    override fun observarPorEmpregoId(empregoId: Long): Flow<ConfiguracaoNotificacaoEmpregoEntity?> =
        state.map { it[empregoId] }

    override suspend fun listarTodas(): List<ConfiguracaoNotificacaoEmpregoEntity> =
        state.value.values.toList()

    override suspend fun contarPorEmpregoId(empregoId: Long): Int =
        if (state.value.containsKey(empregoId)) 1 else 0

    override suspend fun listarEmpregosSemConfiguracao(): List<Long> =
        empregos.filterNot { state.value.containsKey(it) }

    override suspend fun existeEmprego(empregoId: Long): Boolean =
        empregos.contains(empregoId)
}
