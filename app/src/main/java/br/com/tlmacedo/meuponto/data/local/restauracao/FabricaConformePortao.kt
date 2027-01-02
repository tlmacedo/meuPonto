package br.com.tlmacedo.meuponto.data.local.restauracao

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.Worker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import br.com.tlmacedo.meuponto.worker.GeofenceWorker

/**
 * Escolhe o que fazer ao **criar cada tarefa**, e não ao ler a configuração: o WorkManager a guarda pela vida do processo
 * e pode lê-la antes da injeção (C-122, spec §8.2).
 *
 * @param fabricaDoHilt nula enquanto `MeuPontoApplication.workerFactory` não foi preenchido
 */
internal class FabricaConformePortao(
    private val portao: () -> EstadoDoPortao,
    private val fabricaDoHilt: () -> WorkerFactory?
) : WorkerFactory() {

    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters
    ): ListenableWorker? {
        if (portao() is EstadoDoPortao.Fechado) {
            return if (workerClassName == GeofenceWorker::class.java.name) TarefaDescartada(appContext, workerParameters)
            else TarefaParada(appContext, workerParameters)
        }
        val fabrica = fabricaDoHilt() ?: return TarefaParada(appContext, workerParameters)
        // Nulo faz o WorkManager usar a criação padrão: é o caso das tarefas de biblioteca.
        return fabrica.createWorker(appContext, workerClassName, workerParameters)
    }
}

/** No lugar de qualquer tarefa que não pode rodar agora. Não toca em nada do app; o WorkManager a repete depois. */
internal class TarefaParada(context: Context, parametros: WorkerParameters) : Worker(context, parametros) {
    override fun doWork(): Result = Result.retry()
}

/**
 * No lugar do registro por local (P9). `GeofenceWorker` grava a hora em que **roda**: repetido horas depois, criaria uma
 * marcação falsa no banco restaurado.
 */
internal class TarefaDescartada(context: Context, parametros: WorkerParameters) : Worker(context, parametros) {
    override fun doWork(): Result = Result.failure()
}
