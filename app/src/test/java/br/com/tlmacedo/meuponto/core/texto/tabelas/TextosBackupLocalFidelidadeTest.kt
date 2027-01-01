package br.com.tlmacedo.meuponto.core.texto.tabelas

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.tlmacedo.meuponto.core.texto.ResolvedorTextos
import br.com.tlmacedo.meuponto.domain.texto.texto
import br.com.tlmacedo.meuponto.domain.usecase.backup.TextoBackupLocal
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fidelidade dos textos do backup local (C-88): cada frase resolvida é igual, caractere a caractere, ao
 * literal que estava no código antes da migração (copiado de `tools/check_textos.sh --listar`, com o número
 * da linha de antes). Uma comparação por literal: 24 do repositório, 4 da restauração e 16 do teste de
 * integridade. Frase repetida nos dois arquivos usa a mesma chave.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "pt-rBR")
class TextosBackupLocalFidelidadeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val textos = ResolvedorTextos(context, setOf(TabelaTextosBackupLocal))

    @Test
    fun `erros de BackupRepositoryImpl`() {
        // linha 199
        assertEquals(
            "Não foi possível criar o arquivo na pasta pública de backups",
            textos.de(TextoBackupLocal.ARQUIVO_PUBLICO_NAO_CRIADO.texto())
        )
        // linha 201
        assertEquals(
            "Não foi possível abrir o arquivo na pasta pública de backups",
            textos.de(TextoBackupLocal.ARQUIVO_PUBLICO_NAO_ABRIU.texto())
        )
        // linha 343
        assertEquals(
            "Arquivo não encontrado ou erro ao excluir",
            textos.de(TextoBackupLocal.EXCLUSAO_FALHOU.texto())
        )
        // linha 401
        assertEquals(
            "Não foi possível abrir o arquivo de backup",
            textos.de(TextoBackupLocal.ARQUIVO_NAO_ABRIU.texto())
        )
        // linha 410
        assertEquals(
            "Arquivo de backup não encontrado",
            textos.de(TextoBackupLocal.ARQUIVO_NAO_ENCONTRADO.texto())
        )
        // linha 441
        assertEquals(
            "Arquivo de banco não encontrado",
            textos.de(TextoBackupLocal.ARQUIVO_DE_BANCO_NAO_ENCONTRADO.texto())
        )
        assertEquals("Arquivo de backup vazio", textos.de(TextoBackupLocal.ARQUIVO_VAZIO.texto())) // linha 498
        // linha 672
        assertEquals(
            "Manifesto do backup não encontrado",
            textos.de(TextoBackupLocal.MANIFESTO_NAO_ENCONTRADO.texto())
        )
        // linha 676
        assertEquals(
            "Banco de dados não encontrado no backup",
            textos.de(TextoBackupLocal.BANCO_NAO_ENCONTRADO_NO_BACKUP.texto())
        )
        assertEquals("Entrada vazia no arquivo ZIP", textos.de(TextoBackupLocal.ENTRADA_VAZIA.texto())) // linha 700
        // linha 704
        assertEquals(
            "Entrada absoluta não permitida: /etc/passwd",
            textos.de(TextoBackupLocal.ENTRADA_ABSOLUTA.texto("/etc/passwd"))
        )
        // linha 708
        assertEquals(
            "Entrada insegura no ZIP: files/comprovantes/../../../../fora.txt",
            textos.de(TextoBackupLocal.ENTRADA_INSEGURA.texto("files/comprovantes/../../../../fora.txt"))
        )
        // linha 731
        assertEquals(
            "Entrada fora do diretório permitido: files/logos/100%.png",
            textos.de(TextoBackupLocal.ENTRADA_FORA_DO_DIRETORIO.texto("files/logos/100%.png"))
        )
        // linha 739
        assertEquals(
            "Manifesto do backup não encontrado",
            textos.de(TextoBackupLocal.MANIFESTO_NAO_ENCONTRADO.texto())
        )
        assertEquals("Tipo de backup incompatível", textos.de(TextoBackupLocal.TIPO_INCOMPATIVEL.texto())) // linha 756
        // linha 761
        assertEquals(
            "Versão do backup ausente ou inválida",
            textos.de(TextoBackupLocal.VERSAO_AUSENTE_OU_INVALIDA.texto())
        )
        // linha 765
        assertEquals(
            "Versão de backup não suportada: 2",
            textos.de(TextoBackupLocal.VERSAO_NAO_SUPORTADA.texto(2))
        )
        // linha 771
        assertEquals(
            "Banco declarado no manifesto é incompatível",
            textos.de(TextoBackupLocal.BANCO_DO_MANIFESTO_INCOMPATIVEL.texto())
        )
        // linha 910
        assertEquals(
            "Não foi possível remover meuponto.db-wal",
            textos.de(TextoBackupLocal.REMOCAO_FALHOU.texto("meuponto.db-wal"))
        )
        // linha 926
        assertEquals(
            "Não foi possível remover comprovantes",
            textos.de(TextoBackupLocal.REMOCAO_FALHOU.texto("comprovantes"))
        )
        // linha 948
        assertEquals(
            "Falha ao copiar diretório /data/user/0/br.com.tlmacedo.meuponto/files/logos",
            textos.de(
                TextoBackupLocal.COPIA_DE_DIRETORIO_FALHOU.texto("/data/user/0/br.com.tlmacedo.meuponto/files/logos")
            )
        )
        // linha 1080
        assertEquals(
            "Banco de dados ausente ou vazio",
            textos.de(TextoBackupLocal.BANCO_AUSENTE_OU_VAZIO.texto())
        )
        // linha 1104
        assertEquals(
            "Não foi possível verificar a integridade do banco",
            textos.de(TextoBackupLocal.INTEGRIDADE_NAO_VERIFICADA.texto())
        )
        // linha 1110
        assertEquals(
            "Banco de dados corrompido: *** in database main ***",
            textos.de(TextoBackupLocal.BANCO_CORROMPIDO.texto("*** in database main ***"))
        )
    }

    @Test
    fun `erros de RestaurarBackupComIntegridadeUseCase`() {
        assertEquals("Erro desconhecido", textos.de(TextoBackupLocal.ERRO_DESCONHECIDO.texto())) // linha 42
        assertEquals("Erro desconhecido", textos.de(TextoBackupLocal.ERRO_DESCONHECIDO.texto())) // linha 49
        // linha 52
        assertEquals(
            "Nenhum backup especificado",
            textos.de(TextoBackupLocal.NENHUM_BACKUP_ESPECIFICADO.texto())
        )
        // linha 56
        assertEquals(
            "Falha crítica na restauração",
            textos.de(TextoBackupLocal.RESTAURACAO_FALHA_CRITICA.texto())
        )
    }

    @Test
    fun `erros de TestarIntegridadeBackupUseCase`() {
        // linha 53
        assertEquals(
            "Não foi possível ler o arquivo de backup da pasta pública",
            textos.de(TextoBackupLocal.LEITURA_DA_PASTA_PUBLICA_FALHOU.texto())
        )
        // linha 98
        assertEquals(
            "Arquivo não encontrado no armazenamento local",
            textos.de(TextoBackupLocal.ARQUIVO_NAO_ENCONTRADO_NO_ARMAZENAMENTO.texto())
        )
        // linha 99
        assertEquals(
            "O caminho encontrado não é um arquivo de backup",
            textos.de(TextoBackupLocal.CAMINHO_NAO_E_ARQUIVO.texto())
        )
        // linha 100
        assertEquals(
            "Arquivo de backup está vazio",
            textos.de(TextoBackupLocal.ARQUIVO_ESTA_VAZIO.texto())
        )
        // linha 115
        assertEquals(
            "ZIP não possui entradas internas",
            textos.de(TextoBackupLocal.ZIP_SEM_ENTRADAS.texto())
        )
        // linha 118
        assertEquals(
            "Manifesto do backup não encontrado",
            textos.de(TextoBackupLocal.MANIFESTO_NAO_ENCONTRADO.texto())
        )
        // linha 121
        assertEquals(
            "Banco de dados não encontrado no backup",
            textos.de(TextoBackupLocal.BANCO_NAO_ENCONTRADO_NO_BACKUP.texto())
        )
        assertEquals("Tipo de backup incompatível", textos.de(TextoBackupLocal.TIPO_INCOMPATIVEL.texto())) // linha 145
        // linha 149
        assertEquals(
            "Versão do backup ausente ou inválida",
            textos.de(TextoBackupLocal.VERSAO_AUSENTE_OU_INVALIDA.texto())
        )
        // linha 151
        assertEquals(
            "Versão de backup não suportada: 1234",
            textos.de(TextoBackupLocal.VERSAO_NAO_SUPORTADA.texto(1234))
        )
        // linha 154
        assertEquals(
            "Banco declarado no manifesto é incompatível",
            textos.de(TextoBackupLocal.BANCO_DO_MANIFESTO_INCOMPATIVEL.texto())
        )
        // linha 158
        assertEquals(
            "Banco de dados dentro do ZIP está vazio",
            textos.de(TextoBackupLocal.BANCO_NO_ZIP_VAZIO.texto())
        )
        // linha 164
        assertEquals(
            "Arquivo ZIP inválido ou incompleto",
            textos.de(TextoBackupLocal.ZIP_INVALIDO.texto())
        )
        // linha 208
        assertEquals(
            "Banco de dados ausente ou vazio",
            textos.de(TextoBackupLocal.BANCO_AUSENTE_OU_VAZIO.texto())
        )
        // linha 222
        assertEquals(
            "Não foi possível verificar a integridade do banco",
            textos.de(TextoBackupLocal.INTEGRIDADE_NAO_VERIFICADA.texto())
        )
        // linha 227
        assertEquals(
            "Banco de dados corrompido: row 3 missing from index idx_pontos",
            textos.de(TextoBackupLocal.BANCO_CORROMPIDO.texto("row 3 missing from index idx_pontos"))
        )
    }

    @Test
    fun `mensagem crua de excecao inesperada sai como chegou`() {
        // Era `e.message` puro (ponte: não é literal de antes): inclusive com `%` e marcadores de formato.
        assertEquals("disk I/O error", textos.de(TextoBackupLocal.ERRO_COM_MENSAGEM.texto("disk I/O error")))
        assertEquals(
            "100% %1\$s 'x' \n fim ",
            textos.de(TextoBackupLocal.ERRO_COM_MENSAGEM.texto("100% %1\$s 'x' \n fim "))
        )
    }

    @Test
    fun `toda chave do backup local tem recurso`() {
        TextoBackupLocal.entries.forEach { TabelaTextosBackupLocal.recurso(it) }
        assertEquals(40, TextoBackupLocal.entries.size)
    }

    /** Textos novos do preparo (C-122, spec §14). */
    @Test
    fun `frases do preparo da restauracao local`() {
        val frases = mapOf(
            TextoBackupLocal.PACOTE_CORTADO.texto() to "O arquivo de backup está incompleto. Nada foi alterado.",
            TextoBackupLocal.BANCO_DE_VERSAO_MAIS_NOVA.texto() to "Este backup foi feito em uma versão mais nova do app. " +
                "Nada foi alterado nos seus dados. Atualize o app e repita a restauração.",
            TextoBackupLocal.BANCO_NAO_MIGROU.texto() to
                "Este backup não pôde ser convertido para a versão atual do app. Nada foi alterado.",
            TextoBackupLocal.RESTAURACAO_EM_ANDAMENTO.texto() to "Já existe uma restauração em andamento.",
            TextoBackupLocal.GRAVACAO_NAO_CONFIRMADA.texto() to "O aparelho não confirmou a gravação dos arquivos, e sem isso " +
                "não é seguro restaurar. Nada foi alterado.",
            TextoBackupLocal.PREPARO_RECUSADO.texto() to "Não foi possível preparar este backup. Nada foi alterado.",
            TextoBackupLocal.SEM_ESPACO.texto("120 MB") to
                "Não há espaço para restaurar este backup. Libere cerca de 120 MB e tente de novo. Nada foi alterado."
        )
        frases.forEach { (texto, frase) -> assertEquals(frase, textos.de(texto)) }
    }
}
