// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/local/database/MeuPontoDatabase.kt
package br.com.tlmacedo.meuponto.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import br.com.tlmacedo.meuponto.data.local.database.converter.Converters
import br.com.tlmacedo.meuponto.data.local.database.dao.AjusteSalarialDao
import br.com.tlmacedo.meuponto.data.local.database.dao.AjusteSaldoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.AuditLogDao
import br.com.tlmacedo.meuponto.data.local.database.dao.AusenciaDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ChamadoSyncOutboxDao
import br.com.tlmacedo.meuponto.data.local.database.dao.CloudSyncQueueDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ConfiguracaoEmpregoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ConfiguracaoFeriasDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ConfiguracaoNotificacaoEmpregoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ConfiguracaoPontesAnoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.EmpregoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.EventoBancoHorasDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FechamentoPeriodoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FeriadoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoCloudSyncDao
import br.com.tlmacedo.meuponto.data.local.database.dao.FotoComprovanteDao
import br.com.tlmacedo.meuponto.data.local.database.dao.GeocodificacaoCacheDao
import br.com.tlmacedo.meuponto.data.local.database.dao.HistoricoCargoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.HistoricoChamadoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.HorarioDiaSemanaDao
import br.com.tlmacedo.meuponto.data.local.database.dao.LogImportacaoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.MarcadorDao
import br.com.tlmacedo.meuponto.data.local.database.dao.DocumentoFeriasDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ConciliacaoMovimentoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.ExtratoOficialEventoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.JustificativaDiaDao
import br.com.tlmacedo.meuponto.data.local.database.dao.PeriodoAquisitivoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.PontoDao
import br.com.tlmacedo.meuponto.data.local.database.dao.UsuarioDao
import br.com.tlmacedo.meuponto.data.local.database.dao.VersaoJornadaDao
import br.com.tlmacedo.meuponto.data.local.database.entity.AjusteSalarialEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.AjusteSaldoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.AuditLogEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.AusenciaEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ChamadoSyncOutboxEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.CloudSyncQueueEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoEmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoFeriasEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoNotificacaoEmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ConfiguracaoPontesAnoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.EmpregoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.EventoBancoHorasEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.FechamentoPeriodoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.FeriadoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.FotoCloudSyncEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.FotoComprovanteEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.GeocodificacaoCacheEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoCargoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HistoricoChamadoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.HorarioDiaSemanaEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ItemLogImportacaoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.LogImportacaoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.MarcadorEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.DocumentoFeriasEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ConciliacaoMovimentoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.ExtratoOficialEventoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.JustificativaDiaEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.PeriodoAquisitivoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.PontoEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.UsuarioEntity
import br.com.tlmacedo.meuponto.data.local.database.entity.VersaoJornadaEntity
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_10_11
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_11_12
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_12_13
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_13_14
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_14_15
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_15_16
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_16_17
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_17_18
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_18_19
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_19_20
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_1_2
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_20_21
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_21_22
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_22_23
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_23_24
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_24_25
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_25_26
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_26_27
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_27_28
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_28_29
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_29_30
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_2_3
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_30_31
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_31_32
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_32_33
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_33_34
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_34_35
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_35_36
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_36_37
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_37_38
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_38_39
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_39_40
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_3_4
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_40_41
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_41_42
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_42_43
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_43_44
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_44_45
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_45_46
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_46_47
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_47_48
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_48_49
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_49_50
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_4_5
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_50_51
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_51_52
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_52_53
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_53_54
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_54_55
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_55_56
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_56_57
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_57_58
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_58_59
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_59_60
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_5_6
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_60_61
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_61_62
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_62_63
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_63_64
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_64_65
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_65_66
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_66_67
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_67_68
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_68_69
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_69_70
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_6_7
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_70_71
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_71_72
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_72_73
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_73_74
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_74_75
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_75_76
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_76_77
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_77_78
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_78_79
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_79_80
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_7_8
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_8_9
import br.com.tlmacedo.meuponto.data.local.database.migration.MIGRATION_9_10

@Database(
    entities = [
        AjusteSalarialEntity::class,
        AjusteSaldoEntity::class,
        AuditLogEntity::class,
        AusenciaEntity::class,
        ChamadoEntity::class,
        ChamadoSyncOutboxEntity::class,
        CloudSyncQueueEntity::class,
        ConfiguracaoEmpregoEntity::class,
        ConfiguracaoFeriasEntity::class,
        ConfiguracaoNotificacaoEmpregoEntity::class,
        ConfiguracaoPontesAnoEntity::class,
        EmpregoEntity::class,
        EventoBancoHorasEntity::class,
        FechamentoPeriodoEntity::class,
        FeriadoEntity::class,
        FotoCloudSyncEntity::class,
        FotoComprovanteEntity::class,
        GeocodificacaoCacheEntity::class,
        HistoricoCargoEntity::class,
        DocumentoFeriasEntity::class,
        JustificativaDiaEntity::class,
        ExtratoOficialEventoEntity::class,
        ConciliacaoMovimentoEntity::class,
        HistoricoChamadoEntity::class,
        HorarioDiaSemanaEntity::class,
        ItemLogImportacaoEntity::class,
        LogImportacaoEntity::class,
        MarcadorEntity::class,
        PeriodoAquisitivoEntity::class,
        PontoEntity::class,
        UsuarioEntity::class,
        VersaoJornadaEntity::class
    ],
    version = 80,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class MeuPontoDatabase : RoomDatabase() {

    abstract fun ajusteSalarialDao(): AjusteSalarialDao
    abstract fun ajusteSaldoDao(): AjusteSaldoDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun ausenciaDao(): AusenciaDao
    abstract fun chamadoDao(): ChamadoDao
    abstract fun chamadoSyncOutboxDao(): ChamadoSyncOutboxDao
    abstract fun cloudSyncQueueDao(): CloudSyncQueueDao
    abstract fun configuracaoEmpregoDao(): ConfiguracaoEmpregoDao
    abstract fun configuracaoFeriasDao(): ConfiguracaoFeriasDao
    abstract fun configuracaoNotificacaoEmpregoDao(): ConfiguracaoNotificacaoEmpregoDao
    abstract fun configuracaoPontesAnoDao(): ConfiguracaoPontesAnoDao
    abstract fun documentoFeriasDao(): DocumentoFeriasDao
    abstract fun justificativaDiaDao(): JustificativaDiaDao
    abstract fun extratoOficialEventoDao(): ExtratoOficialEventoDao
    abstract fun conciliacaoMovimentoDao(): ConciliacaoMovimentoDao
    abstract fun empregoDao(): EmpregoDao
    abstract fun eventoBancoHorasDao(): EventoBancoHorasDao
    abstract fun fechamentoPeriodoDao(): FechamentoPeriodoDao
    abstract fun feriadoDao(): FeriadoDao
    abstract fun fotoCloudSyncDao(): FotoCloudSyncDao
    abstract fun fotoComprovanteDao(): FotoComprovanteDao
    abstract fun geocodificacaoCacheDao(): GeocodificacaoCacheDao
    abstract fun historicoCargoDao(): HistoricoCargoDao
    abstract fun historicoChamadoDao(): HistoricoChamadoDao
    abstract fun horarioDiaSemanaDao(): HorarioDiaSemanaDao
    abstract fun logImportacaoDao(): LogImportacaoDao
    abstract fun marcadorDao(): MarcadorDao
    abstract fun periodoAquisitivoDao(): PeriodoAquisitivoDao
    abstract fun pontoDao(): PontoDao
    abstract fun usuarioDao(): UsuarioDao
    abstract fun versaoJornadaDao(): VersaoJornadaDao

    companion object {
        const val DATABASE_NAME = "meuponto.db"
        val MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6,
            MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11,
            MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16,
            MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21,
            MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25, MIGRATION_25_26,
            MIGRATION_26_27, MIGRATION_27_28, MIGRATION_28_29, MIGRATION_29_30, MIGRATION_30_31,
            MIGRATION_31_32, MIGRATION_32_33, MIGRATION_33_34, MIGRATION_34_35, MIGRATION_35_36,
            MIGRATION_36_37, MIGRATION_37_38, MIGRATION_38_39, MIGRATION_39_40, MIGRATION_40_41,
            MIGRATION_41_42, MIGRATION_42_43, MIGRATION_43_44, MIGRATION_44_45,
            MIGRATION_45_46, MIGRATION_46_47, MIGRATION_47_48, MIGRATION_48_49,
            MIGRATION_49_50, MIGRATION_50_51, MIGRATION_51_52, MIGRATION_52_53,
            MIGRATION_53_54, MIGRATION_54_55, MIGRATION_55_56, MIGRATION_56_57,
            MIGRATION_57_58, MIGRATION_58_59, MIGRATION_59_60, MIGRATION_60_61,
            MIGRATION_61_62, MIGRATION_62_63, MIGRATION_63_64, MIGRATION_64_65,
            MIGRATION_65_66, MIGRATION_66_67, MIGRATION_67_68, MIGRATION_68_69,
            MIGRATION_69_70, MIGRATION_70_71, MIGRATION_71_72, MIGRATION_72_73, MIGRATION_73_74, MIGRATION_74_75, MIGRATION_75_76, MIGRATION_76_77, MIGRATION_77_78, MIGRATION_78_79, MIGRATION_79_80
        )
    }
}
