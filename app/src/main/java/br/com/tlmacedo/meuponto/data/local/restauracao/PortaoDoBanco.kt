package br.com.tlmacedo.meuponto.data.local.restauracao

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import br.com.tlmacedo.meuponto.domain.texto.textoTecnico

/** Alguém tentou abrir o banco com a restauração parada. Nada foi lido nem criado. */
internal class BancoBloqueadoException : IllegalStateException(textoTecnico("banco bloqueado: o portão da partida está fechado"))

/**
 * Barreira do banco do app (C-122, spec §8.1). Fica na **abertura**, e não na criação do Room: o Hilt monta o Room ao
 * injetar as telas, e lançar ali derrubaria também a tela de restauração parada.
 *
 * Só para `DatabaseModule`. A conferência e o preparo abrem o banco com o portão ainda fechado, pela fábrica deles.
 */
internal class FabricaComPortao(private val real: SupportSQLiteOpenHelper.Factory) : SupportSQLiteOpenHelper.Factory {
    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper =
        AbridorComPortao(real.create(configuration))
}

private class AbridorComPortao(private val real: SupportSQLiteOpenHelper) : SupportSQLiteOpenHelper by real {
    override val writableDatabase: SupportSQLiteDatabase get() = comPortaoAberto { real.writableDatabase }
    override val readableDatabase: SupportSQLiteDatabase get() = comPortaoAberto { real.readableDatabase }

    private inline fun comPortaoAberto(abrir: () -> SupportSQLiteDatabase): SupportSQLiteDatabase {
        if (!PortaoDaPartida.aberto) throw BancoBloqueadoException()
        return abrir()
    }
}
