package br.com.tlmacedo.meuponto

import android.app.Application
import dagger.hilt.internal.GeneratedComponent
import dagger.hilt.internal.GeneratedComponentManager
import io.mockk.mockkClass
import java.lang.reflect.Proxy
import kotlin.reflect.KClass

/**
 * Aplicação com um grafo do Hilt só de imitações, para testar quem busca as dependências por `EntryPointAccessors`. Cada
 * método de um ponto de entrada devolve a imitação do tipo que ele declara, sempre a mesma.
 */
internal class AplicacaoComGrafoFalso : Application(), GeneratedComponentManager<Any> {

    private val pecas = mutableMapOf<KClass<*>, Any>()
    var pontosDeEntrada: List<Class<*>> = emptyList()

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> peca(tipo: KClass<T>): T = pecas.getOrPut(tipo) { mockkClass(tipo, relaxed = true) } as T

    inline fun <reified T : Any> peca(): T = peca(T::class)

    override fun generatedComponent(): Any =
        // O `EntryPoints.get` só aceita um componente que tenha a marca `GeneratedComponent`.
        Proxy.newProxyInstance(
            javaClass.classLoader, (pontosDeEntrada + GeneratedComponent::class.java).toTypedArray()
        ) { _, metodo, _ -> peca(metodo.returnType.kotlin) }
}
