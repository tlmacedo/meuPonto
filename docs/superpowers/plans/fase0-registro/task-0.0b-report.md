# Task 0.0b - relatório

## Classificação
`documentos_ferias` foi adicionada a `TABELAS_INCLUIDAS` em
`app/src/main/java/br/com/tlmacedo/meuponto/domain/usecase/backup/ImpressaoDigitalDadosBackup.kt`
(ordem alfabética, após `configuracoes_notificacao_emprego`). Motivo: são dados do usuário (metadados dos
documentos das férias, ligados a `ausencias`, que já está incluída); mudar um documento deve disparar novo backup.
Teste e formato do backup não foram alterados.

## Arquivos dos documentos no backup hoje
Os arquivos ficam em `filesDir/comprovantes/ausencias/documentos_ferias/emprego_X/ausencia_Y/`
(`DocumentoFeriasStorage`, ROOT_DIR = "comprovantes"). `BackupRepositoryImpl.exportarImagens` faz
`walkTopDown` em `filesDir/comprovantes` e grava tudo como `comprovantes/...` no ZIP, então os arquivos
já entram no ZIP de imagens (e a restauração trata o prefixo `comprovantes/`). Nada a mudar; pendência
possível: validar em aparelho um backup/restauração com documento de férias.
Observação: a impressão digital cobre só as linhas da tabela, não o conteúdo binário dos arquivos
(igual a `fotos_comprovante`).

## Testes
- `./gradlew :app:testDebugUnitTest --tests '*ImpressaoDigital*'`: BUILD SUCCESSFUL.
- `./gradlew :app:testDebugUnitTest` (suíte completa, JDK 21): BUILD SUCCESSFUL, 1706 testes, 0 falhas, 0 erros.
