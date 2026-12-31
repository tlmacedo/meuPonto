package br.com.tlmacedo.medicaoc122

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView
import kotlin.concurrent.thread

/** Roda a medição pedida em `--es medicao <nome>` e grava o resultado. Sem extra, só mostra o que já existe. */
class TelaMedicao : Activity() {

    private lateinit var texto: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LinhaDoTempo.marcar("Activity.onCreate")
        texto = TextView(this).apply {
            textSize = 20f
            setPadding(48, 160, 48, 48)
        }
        setContentView(ScrollView(this).apply { addView(texto) })
        executar(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        executar(intent)
    }

    private fun executar(intent: Intent) {
        val medicao = intent.getStringExtra("medicao")
        texto.text = "Medição C-122 — ${medicao ?: "ocioso"} — pid ${android.os.Process.myPid()}"
        if (medicao == null) return
        thread(name = "medicao") {
            try {
                when (medicao) {
                    "m1" -> Disco.sincronizarPastas(this)
                    "m2" -> Disco.renomearEntrePastas(this)
                    "m3" -> Disco.renomearSobreExistente(this)
                    "m6" -> Registro.gravar(this, "M6", mapOf("eventos" to LinhaDoTempo.lista()))
                    else -> error("medição desconhecida: $medicao")
                }
            } catch (e: Throwable) {
                android.util.Log.e(TAG, "falha em $medicao", e)
                Registro.gravar(this, "ERRO", mapOf("onde" to medicao, "erro" to e.toString()))
            }
            Registro.gravar(this, "FIM", mapOf("de" to medicao))
            runOnUiThread { texto.append("\nterminou") }
        }
    }
}
