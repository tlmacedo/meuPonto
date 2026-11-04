# PR #90 — validação no aparelho: backup/restauração dos documentos de férias

Data: 2026-10-25 · Aparelho RXGL20862QW (SM-S948B) · app `br.com.tlmacedo.meuponto.debug` (dados reais)

## Status: VALIDADO

O fluxo real do app foi exercido no aparelho, com Room real, `filesDir` real e o grafo Hilt de produção:
anexar documento → backup completo → excluir → restaurar. A linha de `documentos_ferias` e o
arquivo voltaram idênticos, coluna por coluna e por SHA-256/tamanho. Depois os dados de teste foram
removidos, e os números de referência estão intactos.

## Números do banco

| | user_version | integrity_check | pontos | ausencias | documentos_ferias |
|---|---|---|---|---|---|
| Linha de base (13:2x, antes de tudo) | 76 | ok | 1074 | 16 | 0 |
| Depois da etapa 1 (documento de teste criado) | 76 | ok | 1074 | 16 | 1 |
| Etapa 3 (depois da restauração, conferido no teste) | — (não medido; o Room abriu sem migrar) | ok | 1074 | 16 | 1 |
| **Final** (`/private/tmp/claude-501/pr90-final/`) | **76** | **ok** | **1074** | **16** | **0** |
| Final, de novo depois de abrir o app | 76 | ok | 1074 | 16 | 0 |

`files/comprovantes/ausencias/documentos_ferias/` não existe no fim, como no início: o teste a criou e a removeu.
`cache/` não tem `zz_*` nem `backup_restore_*`. `logcat -b crash` está vazio no fim. O app abre (MainActivity em primeiro plano).

## Abordagem escolhida e por quê

- O app tem dois métodos de backup: `BackupRepositoryImpl.exportarBanco` e `importarBanco`. São os da exportação e
  importação manuais da tela de backup (`BackupViewModel.exportarBackup` e `importarBackup`), e usam o mesmo
  `exportarBackupCompleto` e `importarBackupCompleto` (staging, snapshot e rollback) que o backup local e automático usa.
  `realizarBackupLocal` ficou de fora porque grava preferências e a pasta pública do usuário.
- Um teste instrumentado Hilt no `:app` (`@HiltAndroidTest`) roda com o grafo real. Ele foi dividido em 4 etapas, cada uma
  num processo separado (`am instrument -e class ...#etapaN`), porque a restauração fecha o Room.
- **Ausência usada**: a férias real id 20 (2026-07-08 a 2026-07-24, emprego 1). Isso só acrescenta uma linha de documento,
  que é removida no fim. Criar uma ausência de teste mexeria em mais tabelas e nas contagens.
- O documento é um PDF gerado no aparelho com `PdfDocument`, anexado por `AdicionarDocumentoFeriasUseCase` com
  `Uri.fromFile`, tipo OUTRO e nome `ZZ_TESTE_PR90_documento`. A exclusão usa `ExcluirDocumentoFeriasUseCase`.
- Segurança:
  - Nada foi desinstalado e nenhum dado foi limpo.
  - O APK do app instalado é idêntico ao do worktree (sha256 `0fe8dfa1…0153`), então não foi reinstalado.
  - Só o APK de teste foi instalado, com `adb install -r -t`. Não foi usado `connectedAndroidTest`.
  - O teste tem uma guarda: só roda com `-e zz_teste_pr90 sim`. Sem o argumento, as 4 etapas são ignoradas, o que foi
    confirmado no aparelho (`OK (4 tests)`, todas com assumption failure).

## Preparação (antes de tocar em dados)

1. Linha de base: `force-stop`, depois `run-as tar databases`. O sqlite deu 76/ok/1074/16/0, igual à referência.
   As férias reais têm os ids 1, 3, 16 e 20.
2. Tar novo e completo (databases, files e shared_prefs, 325 MB, 827 entradas):
   `docs/export_meu_ponto/pr90_e2e_20261025_132628/backup_app.tar`. O tar antigo `pr90_20261025_131638` não foi tocado.
3. Manifesto SHA-256 de todos os arquivos de `files/`: 730 arquivos, em `/private/tmp/claude-501/pr90-e2e/manifest_antes.txt`.
4. `logcat -b crash` vazio antes de começar.

## Execução

- **Etapa 1** (13:30:58): passou. Ela criou o documento id 1, `ausencias/documentos_ferias/emprego_1/ausencia_20/doc_20261025_133058286.pdf`,
  com 12653 bytes e sha256 `bafad056…216d7a`. Conferido de forma independente por adb (sha256sum no aparelho e sqlite no Mac).
- **Etapa 2, 1ª tentativa** (13:31): o processo de teste caiu **durante a exportação**, antes de qualquer passo destrutivo.
  O JobScheduler entregou um trabalho do WorkManager (`SystemJobService`), e o manifesto desliga o `WorkManagerInitializer`.
  A `HiltTestApplication` não é `Configuration.Provider`, então o processo dava `IllegalStateException`. Estado conferido depois:
  linha e arquivo intactos, 1074/16/1, integrity ok, nenhum `backup_restore_*`, só um ZIP parcial de 461 KB no cache.
  Evidência em `/private/tmp/claude-501/pr90-e2e/crash_e2_1331.txt`.
  - Correção no `HiltTestRunner`: o WorkManager é iniciado com uma fábrica que devolve um worker de `Result.retry()`. Nenhum
    worker real (backup, nuvem, sincronização) roda no processo de teste. Os trabalhos são só adiados.
- **Etapas 2, 3 e 4 encadeadas** num único script no aparelho (`nohup sh`), com travas: a E3 só roda se a E2 der OK e o banco
  existir, e nada mais roda se a E2 falhar. Executadas das 13:35:49 às 13:36:16.
  - **E2** (16,7 s): passou.
    1. `exportarBanco` gerou o ZIP.
    2. Inspeção do ZIP no aparelho: a entrada `files/comprovantes/<arquivoPath>` tem o mesmo SHA-256, e o
       `database/meuponto.db` do ZIP tem a linha com todas as colunas iguais.
    3. A exclusão pelo caso de uso removeu a linha e o arquivo.
    4. `importarBanco` terminou com `isSuccess`.
  - **E3** (processo novo, passou): a linha voltou com todas as colunas iguais às da etapa 1 (id, ausenciaId, tipo, nome,
    arquivoPath, mimeType, tamanhoBytes, hash, criadoEm). O arquivo voltou com o mesmo tamanho e o mesmo SHA-256.
    integrity_check deu ok, e as contagens 1074/16/1 bateram.
  - **E4** (passou): excluiu o documento pelo caso de uso, apagou as pastas vazias criadas (`ausencia_20`, `emprego_1` e
    `documentos_ferias`, que não existia antes), o ZIP, o PDF e o estado. Contagens: 1074/16/0.
- Limpeza manual: dois arquivos `zz_teste_pr90_banco_do_zip.db-wal/-shm` ficaram no cache. Eram restos da abertura do banco
  do ZIP, com cópia de dados reais, e foram apagados por adb. O teste foi corrigido para apagá-los.

Comando de cada etapa:
```
adb shell am instrument -w -e zz_teste_pr90 sim [-e ausencia_id 20] \
  -e class br.com.tlmacedo.meuponto.backup.BackupDocumentosFeriasAparelhoTest#etapaN_... \
  br.com.tlmacedo.meuponto.debug.test/br.com.tlmacedo.meuponto.HiltTestRunner
```
Logs: `/private/tmp/claude-501/pr90-e2e/zz_e2.log`, `zz_e3.log` e `zz_e4.log`, todos com `OK (1 test)`.

## Diff do manifesto de arquivos (antes × depois)

Os dois manifestos têm 730 arquivos. `comprovantes/` (516 arquivos), `logos/` e `chamados/` estão **idênticos** em caminho e SHA-256.
`datastore/meuponto_preferencias_globais.preferences_pb` também ficou idêntico. Isso é coerente: o arquivo do tar das 13:26 não tinha nenhuma chave `backup_impressao_digital_*`, então `removerReferenciasDeBackupDoArquivo` não tinha o que remover e não regravou o arquivo. Por isso a restauração **não** forçou um backup automático extra.
Diferenças, todas fora dos dados do usuário:
- `files/.crashlytics.v3/.../open-sessions/*`: sessão nova do Crashlytics.
- `files/logs/app.log` e `files/profileInstalled`.
- `files/datastore/FirebaseHeartBeat…preferences_pb`: heartbeat do Firebase.
- `files/datastore/appWidget-127.preferences_pb`: estado do widget Glance. As origens plausíveis são o app real, que subiu
  sozinho às 13:31:12, e o `GlanceAppWidgetReceiver`, que aparece no stack do processo de teste às 13:30. Os workers
  entregues durante o teste viraram `TrabalhoAdiado` e não executaram código real. Não dá para separar se mudou antes do
  ZIP, porque a restauração reescreve tudo com o conteúdo do ZIP de 13:35. O conteúdo não é dado do usuário.

Diff completo em `/private/tmp/claude-501/pr90-e2e/manifest_diff.txt`.

## O que ficou sem validação

- A restauração pela **nuvem** (Drive/Dropbox/OneDrive) e pela lista de backups locais (`restaurarBackupLocal`, SAF) não foi
  testada. O núcleo `importarBackupCompleto` é o mesmo; só muda a origem do stream.
- O **reinício do app** depois da restauração pela UI (`solicitarReinicioAposRestauracao`) não foi testado. Aqui o processo
  foi encerrado pelo `am instrument`.
- Os documentos de **imagem** (JPEG recomprimido) não foram testados no aparelho. Só PDF. O caminho do backup é o mesmo
  (`comprovantes/…`), e isso é coberto na JVM por `BackupDocumentosFeriasTest`.

## Efeitos colaterais e preocupações

- **Queda às 13:30** no 1º teste da guarda, sem dados tocados: `ReagendarLembretesReceiver` (Hilt) recebeu um broadcast
  pendente no processo de teste e caiu ("component was not created"). O buffer de crash foi limpo depois, e este relatório é
  o único registro. Esse broadcast, provavelmente `MY_PACKAGE_REPLACED`, foi consumido sem reagendar os lembretes. O app
  reconcilia agendamentos ao abrir (`reagendamento_reconciliado` no log), mas vale abrir o app e conferir os lembretes.
- **O app real rodou sozinho** às 13:31:12 (pid 13675), entre a etapa 1 e a 2, com o documento de teste no banco. Não há
  `backup_local_inicio` nem envio à nuvem no logcat nesse intervalo. Ainda assim, um backup automático externo feito nesses
  segundos conteria o documento ZZ_TESTE_PR90. Pelo log não houve.
- **Trabalhos adiados** (`Result.retry`) durante o teste: `WidgetUpdateWorker` (2×) e o `SessionWorker` do Glance.
  Eles rodam de novo com backoff no app normal.
- `sqlite_sequence` de `documentos_ferias` ficou em 1, então o próximo documento real será o id 2.
- As datas de modificação de todos os arquivos de `comprovantes/` mudaram, porque a restauração copia tudo de novo.
  O conteúdo é idêntico.
- O `stay_on_while_plugged_in` foi ligado durante o teste e depois desligado (`svc power stayon false`, valor final 0).
  O valor anterior não foi registrado.
- O APK de teste `br.com.tlmacedo.meuponto.debug.test` continua instalado. É inofensivo e não é o app.
- **O código de teste ficou fora do git**: o `.git/info/exclude` do dono ignora `/app/src/androidTest/*`, então nada foi
  forçado e não houve commit. Arquivos no worktree:
  - `app/src/androidTest/java/br/com/tlmacedo/meuponto/HiltTestRunner.kt`: não existia **neste worktree**. O checkout
    principal tem um `HiltTestRunner.kt` próprio, local e ignorado pelo git, junto com outros testes locais
    (`data/service/`, `presentation/`). Isso indica que o dono mantém essa pasta só na máquina.
  - `app/src/androidTest/java/br/com/tlmacedo/meuponto/backup/BackupDocumentosFeriasAparelhoTest.kt`
- Os receivers Hilt (lembretes, widgets, FCM) ainda podem derrubar o processo de teste se chegarem no meio de uma
  restauração. Se isso acontecer, o rollback fica em `cache/backup_restore_*` sem `finally`. Desta vez não aconteceu.
