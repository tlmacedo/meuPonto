package br.com.tlmacedo.meuponto.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.tlmacedo.meuponto.data.local.database.MeuPontoDatabase
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.VersaoJornadaEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.toDomain
import br.com.tlmacedo.meuponto.data.local.database.entity.toEntity
import br.com.tlmacedo.meuponto.domain.model.ModoLimiteExcedente
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** CHM-20261130-3F748AF8: os campos de excedente/hora noturna e divisor/adicionais sobrevivem entity <-> domínio <-> banco. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class VersaoJornadaRepositoryExcedenteTest {

    private lateinit var db: MeuPontoDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), MeuPontoDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `padroes reproduzem o comportamento anterior`() {
        val e = VersaoJornadaEntity(empregoId = 1, dataInicio = LocalDate.of(2026, 1, 1))
        assertThat(e.modoLimiteExcedente).isEqualTo(ModoLimiteExcedente.GLOBAL)
        assertThat(e.noturnoInicioMin).isEqualTo(1320)
        assertThat(e.noturnoFimMin).isEqualTo(300)
        assertThat(e.horaNoturnaSegundos).isEqualTo(3150)
        assertThat(e.toDomain().horaNoturnaSegundos).isEqualTo(3150)
        assertThat(e.divisorHoraMensal).isEqualTo(200)
        assertThat(e.adicionalHoraExtraPercentual).isEqualTo(50)
        assertThat(e.adicionalNoturnoPercentual).isEqualTo(20)
        assertThat(e.toDomain().divisorHoraMensal).isEqualTo(200)
    }

    @Test
    fun `entity e dominio preservam os valores nos dois sentidos`() {
        val e = VersaoJornadaEntity(
            empregoId = 1, dataInicio = LocalDate.of(2026, 1, 1),
            modoLimiteExcedente = ModoLimiteExcedente.POR_CATEGORIA,
            noturnoInicioMin = 1260, noturnoFimMin = 360, horaNoturnaSegundos = 3000,
            divisorHoraMensal = 220, adicionalHoraExtraPercentual = 60, adicionalNoturnoPercentual = 25
        )
        val volta = e.toDomain().toEntity()
        assertThat(volta.modoLimiteExcedente).isEqualTo(ModoLimiteExcedente.POR_CATEGORIA)
        assertThat(volta.noturnoInicioMin).isEqualTo(1260)
        assertThat(volta.noturnoFimMin).isEqualTo(360)
        assertThat(volta.horaNoturnaSegundos).isEqualTo(3000)
        assertThat(volta.divisorHoraMensal).isEqualTo(220)
        assertThat(volta.adicionalHoraExtraPercentual).isEqualTo(60)
        assertThat(volta.adicionalNoturnoPercentual).isEqualTo(25)
    }

    @Test
    fun `gravar e ler no banco preserva os valores`() = runBlocking<Unit> {
        val emp = db.empregoDao().inserir(EmpregoEntity(nome = "E"))
        val id = db.versaoJornadaDao().inserir(
            VersaoJornadaEntity(
                empregoId = emp, dataInicio = LocalDate.of(2026, 1, 1),
                modoLimiteExcedente = ModoLimiteExcedente.POR_CATEGORIA,
                noturnoInicioMin = 1260, noturnoFimMin = 360, horaNoturnaSegundos = 3000,
                divisorHoraMensal = 220, adicionalHoraExtraPercentual = 60, adicionalNoturnoPercentual = 25
            )
        )
        val lida = db.versaoJornadaDao().buscarPorId(id)!!.toDomain()
        assertThat(lida.modoLimiteExcedente).isEqualTo(ModoLimiteExcedente.POR_CATEGORIA)
        assertThat(lida.noturnoInicioMin).isEqualTo(1260)
        assertThat(lida.noturnoFimMin).isEqualTo(360)
        assertThat(lida.horaNoturnaSegundos).isEqualTo(3000)
        assertThat(lida.divisorHoraMensal).isEqualTo(220)
        assertThat(lida.adicionalHoraExtraPercentual).isEqualTo(60)
        assertThat(lida.adicionalNoturnoPercentual).isEqualTo(25)
    }
}
