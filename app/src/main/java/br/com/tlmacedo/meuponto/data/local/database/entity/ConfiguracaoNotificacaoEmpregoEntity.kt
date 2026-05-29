package br.com.tlmacedo.meuponto.data.local.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.tlmacedo.meuponto.domain.model.ConfiguracaoNotificacoes
import java.time.LocalDateTime

@Entity(
    tableName = "configuracoes_notificacao_emprego",
    foreignKeys = [
        ForeignKey(
            entity = EmpregoEntity::class,
            parentColumns = ["id"],
            childColumns = ["empregoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["empregoId"], unique = true)]
)
data class ConfiguracaoNotificacaoEmpregoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val empregoId: Long,

    @ColumnInfo(defaultValue = "1")
    val horaComecaAtivo: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val entradaAntesMinutos: Int = 0,
    @ColumnInfo(defaultValue = "1")
    val entradaNoHorarioAtivo: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val entradaDepoisMinutos: Int = 0,

    @ColumnInfo(defaultValue = "0")
    val horaIntervaloAtivo: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val intervaloAntesMinutos: Int = 0,
    @ColumnInfo(defaultValue = "1")
    val intervaloNoHorarioAtivo: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val intervaloDepoisMinutos: Int = 0,

    @ColumnInfo(defaultValue = "1")
    val horaRetornarAtivo: Boolean = true,
    @ColumnInfo(defaultValue = "10")
    val retornoAntesMinutos: Int = 10,
    @ColumnInfo(defaultValue = "1")
    val retornoNoHorarioAtivo: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val retornoDepoisMinutos: Int = 0,

    @ColumnInfo(defaultValue = "1")
    val horaIrCasaAtivo: Boolean = true,
    @ColumnInfo(defaultValue = "10")
    val saidaAntesMinutos: Int = 10,
    @ColumnInfo(defaultValue = "1")
    val saidaNoHorarioAtivo: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val saidaDepoisMinutos: Int = 0,

    @ColumnInfo(defaultValue = "1")
    val jornadaCompletaAtivo: Boolean = true,
    @ColumnInfo(defaultValue = "1")
    val bancoHorasPositivoAtivo: Boolean = true,
    @ColumnInfo(defaultValue = "1")
    val turnoMaximoExcedidoAtivo: Boolean = true,
    @ColumnInfo(defaultValue = "20")
    val turnoMaximoAntecedenciaMinutos: Int = 20,
    @ColumnInfo(defaultValue = "1")
    val jornadaMaximaExcedidaAtivo: Boolean = true,
    @ColumnInfo(defaultValue = "20")
    val jornadaMaximaAntecedenciaMinutos: Int = 20,

    @ColumnInfo(defaultValue = "0")
    val tocarIncessantemente: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val permitirVerAgendadas: Boolean = false,

    val criadoEm: LocalDateTime = LocalDateTime.now(),
    val atualizadoEm: LocalDateTime = LocalDateTime.now()
)

fun ConfiguracaoNotificacaoEmpregoEntity.toDomain(): ConfiguracaoNotificacoes =
    ConfiguracaoNotificacoes(
        horaComecaAtivo = horaComecaAtivo,
        horaComecaAntecedenciaMinutos = entradaAntesMinutos,
        entradaAntesMinutos = entradaAntesMinutos,
        entradaNoHorarioAtivo = entradaNoHorarioAtivo,
        entradaDepoisMinutos = entradaDepoisMinutos,
        horaIntervaloAtivo = horaIntervaloAtivo,
        intervaloAntesMinutos = intervaloAntesMinutos,
        intervaloNoHorarioAtivo = intervaloNoHorarioAtivo,
        intervaloDepoisMinutos = intervaloDepoisMinutos,
        horaRetornarAtivo = horaRetornarAtivo,
        horaRetornarAntecedenciaMinutos = retornoAntesMinutos,
        retornoAntesMinutos = retornoAntesMinutos,
        retornoNoHorarioAtivo = retornoNoHorarioAtivo,
        retornoDepoisMinutos = retornoDepoisMinutos,
        horaIrCasaAtivo = horaIrCasaAtivo,
        horaIrCasaAntecedenciaMinutos = saidaAntesMinutos,
        horaIrCasaAtrasoMinutos = saidaDepoisMinutos,
        saidaAntesMinutos = saidaAntesMinutos,
        saidaNoHorarioAtivo = saidaNoHorarioAtivo,
        saidaDepoisMinutos = saidaDepoisMinutos,
        jornadaCompletaAtivo = jornadaCompletaAtivo,
        bancoHorasPositivoAtivo = bancoHorasPositivoAtivo,
        turnoMaximoExcedidoAtivo = turnoMaximoExcedidoAtivo,
        turnoMaximoAntecedenciaMinutos = turnoMaximoAntecedenciaMinutos,
        jornadaMaximaExcedidaAtivo = jornadaMaximaExcedidaAtivo,
        jornadaMaximaAntecedenciaMinutos = jornadaMaximaAntecedenciaMinutos,
        tocarIncessantemente = tocarIncessantemente,
        permitirVerAgendadas = permitirVerAgendadas
    )

fun ConfiguracaoNotificacoes.toNotificacaoEmpregoEntity(
    empregoId: Long,
    id: Long = 0
): ConfiguracaoNotificacaoEmpregoEntity =
    ConfiguracaoNotificacaoEmpregoEntity(
        id = id,
        empregoId = empregoId,
        horaComecaAtivo = horaComecaAtivo,
        entradaAntesMinutos = entradaAntesMinutos,
        entradaNoHorarioAtivo = entradaNoHorarioAtivo,
        entradaDepoisMinutos = entradaDepoisMinutos,
        horaIntervaloAtivo = horaIntervaloAtivo,
        intervaloAntesMinutos = intervaloAntesMinutos,
        intervaloNoHorarioAtivo = intervaloNoHorarioAtivo,
        intervaloDepoisMinutos = intervaloDepoisMinutos,
        horaRetornarAtivo = horaRetornarAtivo,
        retornoAntesMinutos = retornoAntesMinutos,
        retornoNoHorarioAtivo = retornoNoHorarioAtivo,
        retornoDepoisMinutos = retornoDepoisMinutos,
        horaIrCasaAtivo = horaIrCasaAtivo,
        saidaAntesMinutos = saidaAntesMinutos,
        saidaNoHorarioAtivo = saidaNoHorarioAtivo,
        saidaDepoisMinutos = saidaDepoisMinutos,
        jornadaCompletaAtivo = jornadaCompletaAtivo,
        bancoHorasPositivoAtivo = bancoHorasPositivoAtivo,
        turnoMaximoExcedidoAtivo = turnoMaximoExcedidoAtivo,
        turnoMaximoAntecedenciaMinutos = turnoMaximoAntecedenciaMinutos,
        jornadaMaximaExcedidaAtivo = jornadaMaximaExcedidaAtivo,
        jornadaMaximaAntecedenciaMinutos = jornadaMaximaAntecedenciaMinutos,
        tocarIncessantemente = tocarIncessantemente,
        permitirVerAgendadas = permitirVerAgendadas,
        atualizadoEm = LocalDateTime.now()
    )
