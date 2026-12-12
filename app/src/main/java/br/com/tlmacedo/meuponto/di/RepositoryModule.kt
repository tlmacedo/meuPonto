// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/di/RepositoryModule.kt
package br.com.tlmacedo.meuponto.di

import br.com.tlmacedo.meuponto.data.repository.AjusteSaldoRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.AuditLogRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.AusenciaRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.AuthRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.BackupRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.ConfiguracaoEmpregoRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.ConfiguracaoFeriasRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.ConfiguracaoNotificacaoEmpregoRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.DocumentoFeriasRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.ConciliacaoRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.JustificativaDiaRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.PeriodoAquisitivoRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.DropboxBackupRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.EmpregoRepositoryImpl
import br.com.tlmacedo.meuponto.data.remote.firebase.FirebaseAuthBridge
import br.com.tlmacedo.meuponto.data.remote.firebase.FirebaseAuthBridgeImpl
import br.com.tlmacedo.meuponto.data.repository.EventoBancoHorasRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.FechamentoPeriodoRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.FotoComprovanteRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.GoogleDriveBackupRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.HistoricoCargoRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.HorarioDiaSemanaRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.HorarioPadraoRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.LixeiraRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.LogImportacaoRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.MarcadorRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.NotificacaoDiaRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.OneDriveBackupRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.PontoRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.RemoteSplashRepositoryImpl
import br.com.tlmacedo.meuponto.data.repository.VersaoJornadaRepositoryImpl
import br.com.tlmacedo.meuponto.domain.repository.AjusteSaldoRepository
import br.com.tlmacedo.meuponto.domain.repository.AuditLogRepository
import br.com.tlmacedo.meuponto.domain.repository.AusenciaRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.DocumentoFeriasRepository
import br.com.tlmacedo.meuponto.domain.repository.ConciliacaoRepository
import br.com.tlmacedo.meuponto.domain.repository.JustificativaDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.PeriodoAquisitivoRepository
import br.com.tlmacedo.meuponto.domain.repository.AuthRepository
import br.com.tlmacedo.meuponto.domain.repository.BackupRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.ConfiguracaoNotificacaoEmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.DropboxBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.EmpregoRepository
import br.com.tlmacedo.meuponto.domain.repository.EventoBancoHorasRepository
import br.com.tlmacedo.meuponto.domain.repository.FechamentoPeriodoRepository
import br.com.tlmacedo.meuponto.domain.repository.FotoComprovanteRepository
import br.com.tlmacedo.meuponto.domain.repository.GoogleDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.HistoricoCargoRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioDiaSemanaRepository
import br.com.tlmacedo.meuponto.domain.repository.HorarioPadraoRepository
import br.com.tlmacedo.meuponto.domain.repository.LixeiraRepository
import br.com.tlmacedo.meuponto.domain.repository.LogImportacaoRepository
import br.com.tlmacedo.meuponto.domain.repository.MarcadorRepository
import br.com.tlmacedo.meuponto.domain.repository.NotificacaoDiaRepository
import br.com.tlmacedo.meuponto.domain.repository.OneDriveBackupRepository
import br.com.tlmacedo.meuponto.domain.repository.PontoRepository
import br.com.tlmacedo.meuponto.domain.repository.RemoteSplashRepository
import br.com.tlmacedo.meuponto.domain.repository.VersaoJornadaRepository
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ContextoConciliacaoProvider
import br.com.tlmacedo.meuponto.domain.usecase.conciliacao.ContextoConciliacaoProviderImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindFirebaseAuthBridge(impl: FirebaseAuthBridgeImpl): FirebaseAuthBridge

    @Binds
    @Singleton
    abstract fun bindPontoRepository(impl: PontoRepositoryImpl): PontoRepository

    @Binds
    @Singleton
    abstract fun bindEmpregoRepository(impl: EmpregoRepositoryImpl): EmpregoRepository

    @Binds
    @Singleton
    abstract fun bindConfiguracaoEmpregoRepository(impl: ConfiguracaoEmpregoRepositoryImpl): ConfiguracaoEmpregoRepository

    @Binds
    @Singleton
    abstract fun bindConfiguracaoNotificacaoEmpregoRepository(
        impl: ConfiguracaoNotificacaoEmpregoRepositoryImpl
    ): ConfiguracaoNotificacaoEmpregoRepository

    @Binds
    @Singleton
    abstract fun bindHorarioDiaSemanaRepository(impl: HorarioDiaSemanaRepositoryImpl): HorarioDiaSemanaRepository

    @Binds
    @Singleton
    abstract fun bindHorarioPadraoRepository(impl: HorarioPadraoRepositoryImpl): HorarioPadraoRepository

    @Binds
    @Singleton
    abstract fun bindAjusteSaldoRepository(impl: AjusteSaldoRepositoryImpl): AjusteSaldoRepository

    @Binds
    @Singleton
    abstract fun bindFechamentoPeriodoRepository(impl: FechamentoPeriodoRepositoryImpl): FechamentoPeriodoRepository

    @Binds
    @Singleton
    abstract fun bindMarcadorRepository(impl: MarcadorRepositoryImpl): MarcadorRepository

    @Binds
    @Singleton
    abstract fun bindAuditLogRepository(impl: AuditLogRepositoryImpl): AuditLogRepository

    @Binds
    @Singleton
    abstract fun bindVersaoJornadaRepository(impl: VersaoJornadaRepositoryImpl): VersaoJornadaRepository

    @Binds
    @Singleton
    abstract fun bindAusenciaRepository(impl: AusenciaRepositoryImpl): AusenciaRepository

    @Binds
    @Singleton
    abstract fun bindDocumentoFeriasRepository(impl: DocumentoFeriasRepositoryImpl): DocumentoFeriasRepository

    @Binds
    @Singleton
    abstract fun bindJustificativaDiaRepository(impl: JustificativaDiaRepositoryImpl): JustificativaDiaRepository

    @Binds
    abstract fun bindContextoConciliacaoProvider(impl: ContextoConciliacaoProviderImpl): ContextoConciliacaoProvider

    @Binds
    @Singleton
    abstract fun bindConciliacaoRepository(impl: ConciliacaoRepositoryImpl): ConciliacaoRepository

    @Binds
    @Singleton
    abstract fun bindPeriodoAquisitivoRepository(impl: PeriodoAquisitivoRepositoryImpl): PeriodoAquisitivoRepository

    @Binds
    @Singleton
    abstract fun bindConfiguracaoFeriasRepository(impl: ConfiguracaoFeriasRepositoryImpl): ConfiguracaoFeriasRepository

    @Binds
    @Singleton
    abstract fun bindLixeiraRepository(impl: LixeiraRepositoryImpl): LixeiraRepository

    @Binds
    @Singleton
    abstract fun bindHistoricoCargoRepository(impl: HistoricoCargoRepositoryImpl): HistoricoCargoRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository

    @Binds
    @Singleton
    abstract fun bindGoogleDriveBackupRepository(impl: GoogleDriveBackupRepositoryImpl): GoogleDriveBackupRepository

    @Binds
    @Singleton
    abstract fun bindFotoComprovanteRepository(impl: FotoComprovanteRepositoryImpl): FotoComprovanteRepository

    @Binds
    @Singleton
    abstract fun bindDropboxBackupRepository(impl: DropboxBackupRepositoryImpl): DropboxBackupRepository

    @Binds
    @Singleton
    abstract fun bindOneDriveBackupRepository(impl: OneDriveBackupRepositoryImpl): OneDriveBackupRepository

    @Binds
    @Singleton
    abstract fun bindLogImportacaoRepository(impl: LogImportacaoRepositoryImpl): LogImportacaoRepository

    @Binds
    @Singleton
    abstract fun bindNotificacaoDiaRepository(impl: NotificacaoDiaRepositoryImpl): NotificacaoDiaRepository


    @Binds
    @Singleton
    abstract fun bindEventoBancoHorasRepository(
        impl: EventoBancoHorasRepositoryImpl
    ): EventoBancoHorasRepository

    @Binds
    @Singleton
    abstract fun bindRemoteSplashRepository(
        impl: RemoteSplashRepositoryImpl
    ): RemoteSplashRepository

}
