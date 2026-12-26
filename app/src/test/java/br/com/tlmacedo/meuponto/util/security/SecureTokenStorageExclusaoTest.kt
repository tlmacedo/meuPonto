package br.com.tlmacedo.meuponto.util.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** O AndroidKeyStore não existe na JVM: as preferências cifradas são simuladas. */
class SecureTokenStorageExclusaoTest {

    private val editor = mockk<SharedPreferences.Editor>(relaxed = true)
    private val prefs = mockk<SharedPreferences> { every { edit() } returns editor }

    @Before
    fun preparar() {
        mockkConstructor(MasterKey.Builder::class)
        every { anyConstructed<MasterKey.Builder>().setKeyScheme(any()) } answers { self as MasterKey.Builder }
        every { anyConstructed<MasterKey.Builder>().build() } returns mockk()
        mockkStatic(EncryptedSharedPreferences::class)
        every {
            EncryptedSharedPreferences.create(any<Context>(), any<String>(), any<MasterKey>(), any(), any())
        } returns prefs
        every { editor.clear() } returns editor
    }

    @After
    fun encerrar() = unmockkAll()

    private fun storage() = SecureTokenStorage(mockk(relaxed = true))

    @Test
    fun `limpeza da exclusao grava com commit`() {
        every { editor.commit() } returns true

        storage().limparParaExclusaoConta()

        verify { editor.commit() }
        verify(exactly = 0) { editor.apply() }
    }

    @Test
    fun `commit recusado vira falha`() {
        every { editor.commit() } returns false

        assertThrows(IOException::class.java) { storage().limparParaExclusaoConta() }
    }
}
