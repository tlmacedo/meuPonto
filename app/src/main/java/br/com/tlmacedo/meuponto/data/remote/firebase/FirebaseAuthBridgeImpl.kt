// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/remote/firebase/FirebaseAuthBridgeImpl.kt
package br.com.tlmacedo.meuponto.data.remote.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthBridgeImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : FirebaseAuthBridge {

    override suspend fun garantirUsuarioExiste(email: String): Result<Unit> {
        return try {
            // Senha aleatória e nunca revelada: só serve de placeholder até o usuário
            // definir a senha real através do link recebido por e-mail.
            firebaseAuth.createUserWithEmailAndPassword(email, UUID.randomUUID().toString()).await()
            Result.success(Unit)
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.w(e, "Não foi possível garantir usuário Firebase para recuperação de senha")
            Result.failure(e)
        }
    }

    override suspend fun enviarEmailRecuperacaoSenha(email: String): Result<Unit> {
        return try {
            firebaseAuth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Erro ao enviar e-mail de recuperação de senha")
            Result.failure(e)
        }
    }

    override suspend fun autenticar(email: String, senha: String): Result<Unit> {
        return try {
            firebaseAuth.signInWithEmailAndPassword(email, senha).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun registrar(email: String, senha: String): Result<Unit> {
        return try {
            firebaseAuth.createUserWithEmailAndPassword(email, senha).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.w(e, "Não foi possível espelhar conta no Firebase Auth; recuperação de senha por e-mail pode não funcionar até nova tentativa")
            Result.failure(e)
        }
    }

    override suspend fun excluirUsuarioAtual(): Result<Unit> {
        return try {
            /*
             * Sem sessão não significa sem conta: ela pode ter sido criada antes de reinstalar ou
             * restaurar o app. Como não há como excluí-la daqui, conta como falha.
             */
            val usuario = firebaseAuth.currentUser
                ?: return Result.failure(IllegalStateException("sem_sessao_firebase"))
            usuario.delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.w(e, "Não foi possível deletar conta Firebase; sessão encerrada localmente")
            Result.failure(e)
        }
    }

    override fun sair() = firebaseAuth.signOut()
}
