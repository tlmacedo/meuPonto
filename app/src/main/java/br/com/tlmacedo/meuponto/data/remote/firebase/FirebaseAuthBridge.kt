// Arquivo: app/src/main/java/br/com/tlmacedo/meuponto/data/remote/firebase/FirebaseAuthBridge.kt
package br.com.tlmacedo.meuponto.data.remote.firebase

/**
 * Ponte fina entre [AuthRepositoryImpl][br.com.tlmacedo.meuponto.data.repository.AuthRepositoryImpl]
 * e o Firebase Auth, usado apenas como infraestrutura de envio de e-mail de recuperação de senha.
 *
 * O login/registro reais do app continuam locais (Room + [SenhaHasher]); o Firebase entra só
 * como "cofre" de e-mail: ao recuperar a senha, o usuário define uma nova senha no link recebido
 * por e-mail (gerido inteiramente pelo Firebase), e no próximo login bem-sucedido essa senha é
 * ressincronizada para o hash local.
 */
interface FirebaseAuthBridge {
    /** Garante que existe uma conta no Firebase Auth com este e-mail, criando uma com senha aleatória se necessário. */
    suspend fun garantirUsuarioExiste(email: String): Result<Unit>

    /** Dispara o e-mail de recuperação de senha real via infraestrutura do Firebase. */
    suspend fun enviarEmailRecuperacaoSenha(email: String): Result<Unit>

    /** Confirma que [senha] é válida para [email] no Firebase Auth (usado como fallback de login pós-recuperação). */
    suspend fun autenticar(email: String, senha: String): Result<Unit>

    /** Espelha uma conta recém-criada localmente no Firebase Auth (best-effort). */
    suspend fun registrar(email: String, senha: String): Result<Unit>

    /**
     * Exclui o usuário autenticado no Firebase (best-effort, usado na exclusão de conta).
     * Falha também quando não há sessão, porque a conta remota pode existir mesmo assim.
     */
    suspend fun excluirUsuarioAtual(): Result<Unit>

    /** Encerra a sessão local do Firebase, sem excluir a conta remota. */
    fun sair()
}
