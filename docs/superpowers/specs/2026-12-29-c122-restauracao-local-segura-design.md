# Restauração de backup local segura — C-122 (desenho)

Status: rascunho para leitura do dono. As decisões do dono estão na seção "Perguntas para o dono" e ainda não
foram respondidas; o desenho abaixo segue a opção recomendada de cada uma.
Base de código: `master` em `4bffb6ba`, banco Room na versão 80.
Caminhos de código são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`. Toda referência `arquivo:linha`
foi conferida nessa base, por leitura. Nada foi compilado nem rodado no projeto (sem Gradle); o único experimento
executado foi feito fora do projeto, com SQLite de mesa (seção 2.3).
Origem: correção C-122 (diagnóstico de 2026-12-29). A C-123 (importação do Ponto Fácil e salvamento de versão de
jornada abandonados no meio) **não** entra aqui.

Vocabulário: **restauração local** é a restauração de um backup da lista da tela de Backup, de um arquivo escolhido
("Importar") ou do arquivo escolhido no primeiro uso do app. **Restauração da nuvem** é a do Google Drive, Dropbox e
OneDrive. **Auxiliares** são os arquivos que o SQLite mantém ao lado do banco: `-wal`, `-shm` e `-journal`.

## Perguntas para o dono

Cada pergunta traz a opção recomendada primeiro. O desenho das seções 6 a 8 supõe a recomendada.

**P1. Qual caminho de correção?**

- **A. Mesmo protocolo da nuvem, com diário e desfazer (Recomendada).** O banco é trocado por renomeação (nunca
  fica ausente), as quatro pastas são trocadas por renomeação para uma pasta de guarda, e um diário gravado em disco
  permite desfazer tudo se algo falhar ou se o app morrer no meio. Custo: quatro PRs pequenos. Risco: médio (código
  novo de troca de arquivos), coberto por teste de cada ponto de falha.
- **B. Corrigir o código atual no lugar.** Só reordena: copia o banco novo ao lado e renomeia, mantendo o
  apagar-e-copiar das pastas e o snapshot em cache. Custo: um PR. Fecha a janela do banco, mas não resolve app morto
  no meio da troca das pastas, o snapshot que o próprio fluxo apaga e o gasto de espaço em dobro.
- **C. Bloquear toda consulta ao banco durante a troca.** Um portão na abertura do banco segura widget, lembretes e
  tarefas de fundo até o app reiniciar. Fecha a corrida por completo, mas mexe no ponto por onde passa todo acesso ao
  banco e pode travar o fechamento do próprio banco. Fica como reforço futuro, só se o teste do PR 1 mostrar que é
  preciso (seção 5).

Decisão do dono (2026-12-29): opção A, mesmo protocolo da nuvem, com diário e desfazer.

**P2. Se o app for encerrado no meio da troca (bateria, sistema, travamento), o que acontece na próxima abertura?**

- **Desfazer e avisar (Recomendada).** O app volta ao estado de antes da restauração e mostra uma mensagem curta
  ("A restauração foi interrompida. Seus dados estão como antes. Repita a restauração."). É o caminho mais simples
  de provar: o estado antigo está inteiro na pasta de guarda.
- **Concluir a restauração sozinho.** O app termina a troca na abertura. Poupa repetir, mas depende de o pacote
  preparado estar inteiro depois da queda, e o usuário abre o app com dados diferentes sem ter visto a confirmação.
- **Não tratar.** Só diminuir a janela. Mais barato, mas uma queda no meio pode deixar banco novo com fotos antigas
  (ou o contrário) sem ninguém perceber.

Decisão do dono (2026-12-29): desfazer e avisar.

**P3. O botão voltar durante a restauração:**

- **Bloquear o voltar (seta e gesto), sem mudar o visual, e garantir o reinício mesmo sem tela (Recomendada).**
  Vale para as três restaurações locais e para as três da nuvem, que hoje também deixam sair. Não cria componente
  novo: a tela continua mostrando o indicador de andamento que já existe, e a seta fica com a mesma aparência,
  só não responde ao toque enquanto a restauração roda.
- **Bloquear com aviso em tela cheia ("Restaurando, não feche o app").** Mais claro para o usuário, mas é
  componente novo: precisa de mockup e aprovação antes do código.
- **Não bloquear.** Só garantir o reinício e a mensagem mesmo com a tela fechada. É o que a nuvem faz hoje.

Decisão do dono (2026-12-29): bloquear o voltar sem mudar o visual, na restauração local e na da nuvem.

**P4. Backup antigo que traz só o banco (arquivo `.db` solto, sem fotos nem preferências): o que fazer com as
fotos de comprovante, logos, anexos de chamados e preferências que estão no aparelho?**

- **Preservar (Recomendada).** O pacote não tem com o que substituí-los. Hoje a restauração apaga as quatro pastas
  mesmo assim (seção 2.2, D8). Preservar pode deixar foto sem dono no aparelho, que a limpeza de órfãos já trata.
- **Manter como hoje (apagar).** Nenhuma mudança de comportamento, mas o usuário perde fotos e preferências ao
  restaurar um backup antigo, sem aviso.

Decisão do dono (2026-12-29): preservar.

**P5. A restauração da nuvem tem versões menores de dois destes problemas (seção 2.5). Corrigir junto?**

- **Depois, em correção própria (Recomendada).** Este trabalho não muda o comportamento da nuvem; os achados ficam
  registrados como correção nova no plano de correções. Mantém os PRs pequenos.
- **Já neste trabalho.** Um PR a mais, mexendo nos três provedores, com teste no aparelho de cada um.

Decisão do dono (2026-12-29): depois, em correção própria (opção recomendada, assumida).

## 1. Intenção

Restaurar um backup local nunca pode deixar o aparelho pior do que estava. Em qualquer momento, por qualquer
motivo (erro, disco cheio, tela fechada, app encerrado), o resultado é um de dois: os dados do backup inteiros, ou
os dados de antes inteiros. Nunca banco vazio, nunca banco de um com fotos do outro, nunca "restaurado com sucesso"
com dados que somem na próxima abertura.

## 2. O problema, com evidência

### 2.1 O fluxo de hoje

`data/repository/BackupRepositoryImpl.kt`, função `importarBackupCompleto` (linha 486), chamada por
`importarBanco` (81) e `restaurarBackupLocal` (388):

| Passo | Linha | O que faz |
| --- | --- | --- |
| 1 | 487–531 | Copia o pacote para `cacheDir/backup_restore_<hora>/`, extrai e valida o manifesto |
| 2 | 533–542 | Normaliza status antigos de chamados e valida o banco do pacote (`validarBancoSQLite`) |
| 3 | 548 | `checkpointManager.prepareForBackup()` — o retorno não é lido |
| 4 | 550 | `criarSnapshotAtual`: copia o `.db` e as quatro pastas para `rollback/` (dentro do cache) |
| 5 | 555 | `database.close()` |
| 6 | 573 | `aplicarStaging`: apaga tudo e copia o pacote por cima |
| 7 | 579 | Valida de novo o banco, já no caminho oficial |
| 8 | 596–614 | Em erro: `restaurarSnapshot` (apaga tudo e copia o snapshot de volta) |
| 9 | 616–618 | `finally`: apaga `backup_restore_<hora>/` inteiro, inclusive o snapshot |

O passo 6, por dentro (`aplicarStaging`, 835; `limparDestinosAtuais`, 904):

```kotlin
// 909–919: apaga o banco e dois auxiliares
listOf(dbFile, File(dbFile.path + "-wal"), File(dbFile.path + "-shm")).forEach { ... file.delete() ... }
// 921–935: apaga as quatro pastas, arquivo por arquivo
listOf("comprovantes", "logos", "chamados", "datastore") ... directory.deleteRecursively()
// 844: só então o banco novo chega
stagedDb.copyTo(targetDb, overwrite = true)
```

### 2.2 Defeitos confirmados por leitura

- **D1. Janela sem banco.** Entre a linha 914 e a 844 o caminho oficial `databases/meuponto.db` não existe. A
  janela inclui apagar as quatro pastas (921–935), então dura tanto quanto houver fotos para apagar.
- **D2. A segunda validação não detecta banco encoberto.** A linha 579 só confere versão e `integrity_check`. Um
  banco vazio criado por cima passa nos dois (seção 2.3), o fluxo devolve sucesso e o rollback não dispara.
- **D3. Nada recupera uma restauração interrompida.** O snapshot fica em `cacheDir` (489), pasta que o sistema pode
  esvaziar quando falta espaço, e nenhum código olha para ela na partida: `backup_restore_` só aparece na linha 489.
  Se o processo morre no passo 6, o que estiver no disco é o que fica.
- **D4. O snapshot é apagado mesmo quando o rollback falha.** O `finally` (616–618) remove `rollback/` depois de
  "Falha crítica ao executar rollback do backup" (606–610). Nessa situação não sobra cópia nenhuma no aparelho.
- **D5. O snapshot pode não ter os dados mais recentes.** `prepareForBackup()` devolve `true` mesmo quando o
  checkpoint foi bloqueado (`data/local/database/util/DatabaseCheckpointManager.kt:142–147`), e a linha 548 nem lê
  o retorno. O snapshot copia só o `.db` (805–812), com o banco ainda aberto: o que estiver no `-wal` fica de fora.
- **D6. O rollback repete a janela.** `restaurarSnapshot` (867) começa por `limparDestinosAtuais()` (868).
- **D7. Sair da tela perde o resultado.** Os três chamadores rodam no escopo da tela, sem proteção:
  `presentation/screen/settings/backup/BackupViewModel.kt:849–860` (importar arquivo) e `1168–1179` (backup da
  lista), e `presentation/screen/onboarding/OnboardingViewModel.kt:664–700` (primeiro uso). A restauração da nuvem
  se protege com `withContext(NonCancellable)` (`BackupViewModel.kt:976–988`). Não há `BackHandler` em
  `presentation/screen/settings/backup/`. O que exatamente se perde está na seção 2.5.
- **D8. Pacote só com o banco apaga as quatro pastas.** `limparDestinosAtuais()` é incondicional; a cópia de volta
  (`copiarDiretorioSeExistir`, 938) pula a pasta que o pacote não trouxe. Um `.db` solto (formato antigo, ramo
  `else` em 523–531) apaga fotos, logos, anexos de chamados e arquivos de preferências.
- **D9 (vizinho, fora do escopo).** A pasta `files/datastore` é trocada com os DataStore do app ainda em memória.
  Uma gravação de preferência depois da troca e antes do reinício regrava o arquivo com o conteúdo antigo da
  memória. O primeiro uso faz exatamente isso: `OnboardingViewModel.kt:678` chama `marcarOnboardingConcluido()`
  logo depois de importar (`data/repository/PreferenciasRepositoryImpl.kt:403–408`). Por leitura; o efeito
  depende do cache do DataStore e não foi executado.

### 2.3 Experimento: o `-wal` órfão encobre o banco restaurado

Pergunta: se um banco vazio é criado no caminho oficial durante a janela e o banco restaurado é copiado só por cima
do arquivo principal, o SQLite aplica o `-wal` que sobrou?

**Raciocínio.** O `-wal` não guarda nenhuma ligação com o arquivo principal: o cabeçalho tem número mágico, tamanho
de página, dois valores de sal e soma de verificação; cada quadro confere só contra o próprio `-wal`. Na primeira
abertura sem `-shm` válido, o SQLite refaz o índice lendo o `-wal` e passa a servir as páginas dele no lugar das
do arquivo principal. O tamanho do banco passa a ser o gravado no último quadro de commit. Logo: (a) as consultas
veem o banco vazio; (b) no próximo checkpoint as páginas vazias são gravadas **dentro** do arquivo restaurado, que
é truncado; (c) isso vale também para um `-wal` já incorporado mas não truncado, porque a recuperação relê todos os
quadros.

**Executado** fora do projeto, em 2026-12-29, com SQLite 3.53.4 (módulo `sqlite3` do Python, macOS): banco A em
WAL com 41 tabelas vazias e `user_version = 80`, conexão ainda aberta; banco B com 5.000 linhas, checkpoint
TRUNCATE e fechado; numa pasta nova, B copiado como `meuponto.db` e o `-wal` de A copiado ao lado, sem `-shm`.

| Leitura | Linhas | `user_version` | `integrity_check` |
| --- | --- | --- | --- |
| B sozinho | 5.000 | 80 | ok |
| B com o `-wal` de A, 1ª abertura | **0** | 80 | **ok** |
| O mesmo arquivo, 2ª abertura (o `-wal` já foi incorporado e removido) | **0** | 80 | ok |

O arquivo mudou de 118.784 para 172.032 bytes: os dados de B deixaram de existir nele. O resultado foi o mesmo com
o `-wal` de A já incorporado por checkpoint PASSIVE (não truncado).

**Atualização (PR 1):** provado no SQLite do Robolectric (ver 2.4.1); segue sem prova no aparelho. Texto original, de antes do PR 1: faltava provar no SQLite do Android e no do Robolectric. O teste JVM que prova está no plano (Tarefa 1.1,
`WalOrfaoSobreBancoRestauradoTest`): repete os passos acima com `SQLiteDatabase`, copia o `-wal` com a conexão de A
ainda aberta, afirma antes que esse `-wal` tem tamanho maior que zero (para não passar em falso) e afirma as três
linhas da tabela.

### 2.4 O que era hipótese antes do PR 1 (histórico)

> **Histórico.** Esta seção registra o diagnóstico de antes do PR 1 e não vale mais como estado atual. H1 e H2
> foram medidas; o resultado que vale está em **2.4.1**. H3 continua hipótese.

- **H1. Uma consulta depois de `database.close()` reabre o banco e, na janela, cria um banco vazio.** A favor: o
  APK de debug montado hoje traz `androidx.room:room-runtime` **2.7.0** (o catálogo `gradle/libs.versions.toml:15`
  diz 2.6.1, que vale para o compilador; o `work-runtime` 2.11.1 declara que exige o `room-runtime` 2.7.0), e nesse runtime
  `RoomDatabase.query()` vai direto a `openHelper.writableDatabase`, sem conferir se o banco foi fechado (lido no
  bytecode). Contra: o comentário de `presentation/screen/settings/backup/BackupRestauracaoSemTela.kt:11` diz que,
  com o banco fechado, "as consultas nunca retornariam". Não executado. O PR 1 mede os três desfechos possíveis
  (reabre, lança ou trava).
- **H2. O `-wal` órfão encobre o banco também no Android.** Executado só em SQLite de mesa (2.3).
- **H3. A falha instável da C-116** (`BackupJustificativasDiaTest`, "o banco aberto não tinha o emprego do backup")
  **é esta corrida.** Combina com o sintoma, mas não foi investigada.

O PR 2 em diante se justifica qualquer que seja o resultado de H1: D3 a D8 não dependem dela.

### 2.4.1 O que o PR 1 mediu (29/12/2026, Robolectric SDK 35, Room 2.7.0)

Medido em teste JVM, não no aparelho; cada teste passou em rodadas repetidas. O que os testes provam é o que está
escrito abaixo e nada além: "não terminou em 5 s" não é prova de travamento permanente nem do comportamento no
Android real.

- **H1 não se confirmou para os DAOs.** Depois de `database.close()`, uma consulta `suspend` de DAO **não termina
  no limite de 5 s**: não retorna, não lança, não reabre o banco e, sem arquivo no caminho oficial, **não recria**
  `.db` nem `-wal` (`RoomDepoisDeFecharTest`). A thread termina quando é interrompida. Isso combina com o
  comentário de `BackupRestauracaoSemTela.kt:11` ("as consultas nunca retornariam"), que fica como está.
- **H1 vale para o acesso direto, e ele existe em produção.** `database.openHelper.writableDatabase` depois de
  `close()` reabre o banco e, sem arquivo, cria um banco novo vazio. Dois componentes de produção usam esse
  caminho: `data/local/database/util/DatabaseCheckpointManager.kt:28` (`writableDatabase`, usado pelo
  `BackupRepositoryImpl`) e `domain/usecase/backup/ImpressaoDigitalDadosBackup.kt:41` (`readableDatabase`, usado
  por `VerificarAtividadeDesdeUltimoBackupUseCase`, ou seja, pelo backup automático). Um backup automático que
  rode durante a janela pode, portanto, recriar um banco vazio ou deixar um `-wal` sobre o banco restaurado. Não
  foi medido com os componentes reais; **o PR 2/3 precisa tratar esse caminho** (ver "Exigência nova" abaixo).
- **Caso novo: outra instância do Room.** Uma segunda instância aberta sobre o mesmo arquivo durante a janela lê 0
  linhas, deixa `-wal` e, depois de "reiniciar", o banco restaurado abre com 0 empregos
  (`RestauracaoLocalJanelaTest`). Em produção o Room é único (Hilt, `@Singleton`); o caso real são os testes
  (C-116) e qualquer código futuro que abra o arquivo por fora.
- **H2 confirmada** no SQLite do Robolectric (`WalOrfaoSobreBancoRestauradoTest`, 4 testes): o `-wal` órfão faz o
  banco abrir com 0 linhas, passa no `integrity_check` e o conteúdo se perde ao fechar.
- **Queda na janela** deixa o caminho oficial sem banco e sem as pastas (confirmado no teste).

Consequência: a linha "widget, lembrete ou tarefa de fundo consulta o banco durante a janela" da seção 3 continua
valendo como perda de dados **para quem acessa pelo `openHelper`** (backup automático, checkpoint); para leitores
por DAO (widget, lembretes) o medido é consulta que não termina. Os motivos da correção ficam: app encerrado no
meio da troca (D3 a D8), segunda validação que não detecta banco encoberto (D2) e acesso direto ao `openHelper`
na janela. A recomendação A e as decisões do dono (P1 a P4) não mudam.

**Exigência nova para os PRs 2 e 3 (saída da revisão do Codex no PR 1):** auditar todos os usos de `openHelper`
em produção e impedir que reabram o banco durante a troca (estado "restauração em andamento" consultado por esses
dois componentes, ou equivalente), com teste concorrente usando os componentes reais; a pós-condição da etapa 7
continua como segunda barreira.

### 2.5 O que o diagnóstico inicial dizia e o código não confirma

- **"Sair da tela no meio pode interromper a troca."** Não interrompe. Depois de `database.close()` (555) só há
  funções comuns, sem ponto de suspensão; a única função `suspend` é `limparReferenciasBackup()` (592), dentro de
  `runCatching`. A troca vai até o fim no disco. O que se perde é o que vem **depois**: o `withContext` devolve
  cancelamento ao escopo já cancelado, e o ViewModel não pede o reinício (sucesso) nem mostra a mensagem (falha). O
  app segue aberto com o banco fechado e os arquivos trocados por baixo.
- **Faltou um chamador.** Além dos dois do `BackupViewModel`, o primeiro uso do app
  (`OnboardingViewModel.kt:674`) também chama `importarBanco` no escopo da tela.
- **"A restauração da nuvem não tem essa janela."** Tem uma bem menor. `data/repository/SubstituicaoSeguraBanco.kt`
  nunca deixa o `.db` ausente, mas entre apagar os auxiliares (148–150) e renomear (151) uma reabertura (pelo
  `openHelper`, ver 2.4.1) recria um `-wal`. Também não há limpeza de `restore_tmp_`/`pre_restore_` na partida, e a nuvem não
  bloqueia o voltar. Fica na P5.
- **"O `-wal` pode encobrir o banco restaurado (hipótese não executada)."** Agora executada em SQLite de mesa, com
  um agravante que o diagnóstico não trazia: o banco encoberto passa no `integrity_check` (D2).

## 3. O que o usuário perde, e quando

| Situação | O que acontece hoje | Perda |
| --- | --- | --- |
| Widget, lembrete ou tarefa de fundo consulta o banco durante a janela (ver 2.4.1: vale para quem acessa pelo `openHelper`, como o backup automático; por DAO o medido é consulta que não termina) | "Backup restaurado com sucesso", o app reabre vazio; o banco restaurado é sobrescrito no primeiro checkpoint | Os dados atuais (já apagados). O pacote continua no aparelho e dá para repetir, mas o usuário não sabe o que houve |
| App encerrado durante o passo 6 (bateria, sistema sem memória, travamento) | Banco ausente ou pela metade, pastas ausentes ou pela metade; na abertura o Room cria banco vazio | Dados atuais e fotos. Só volta quem tiver o pacote e repetir |
| Erro no passo 6 (disco cheio ao copiar) e erro também no rollback | Mensagem de erro; o snapshot é apagado pelo `finally` | Tudo o que não estiver em outro backup |
| Checkpoint bloqueado antes do snapshot, seguido de erro e rollback | Volta o `.db` sem o que estava no `-wal` | Os últimos registros de ponto antes da restauração |
| Usuário sai da tela (ou o sistema a destrói) durante a restauração | A troca termina, o app não reinicia | Nada no disco; o app fica com telas paradas e pode regravar preferências antigas por cima (D9) até ser fechado |
| Restaurar um `.db` antigo solto | Fotos, logos, anexos e preferências apagados | Esses arquivos, sem aviso |

## 4. Objetivos e não-objetivos

**Objetivos**

1. O caminho oficial do banco nunca fica sem arquivo, e nunca sobra auxiliar com dados ao lado do banco novo.
2. Falha em qualquer etapa devolve o estado de antes, inteiro (banco, `-wal` e as quatro pastas), e a mensagem diz
   a verdade ("nada foi alterado" só quando nada foi alterado).
3. App encerrado em qualquer etapa: a próxima abertura desfaz antes de qualquer leitura do banco ou das
   preferências (P2).
4. Sair da tela não perde o reinício nem a mensagem, nos três chamadores; o voltar fica bloqueado (P3).
5. A restauração gasta menos espaço do que hoje (sem a cópia das pastas para o snapshot).

**Não-objetivos**

- C-123 (Ponto Fácil e versão de jornada).
- Mudar o comportamento da restauração da nuvem (P5).
- Consertar D9 (DataStore em memória). Entra como correção nova.
- Portão de consultas ao banco (opção C da P1), salvo se o PR 1 mostrar necessidade.
- Renomear `RestauracaoNuvemException`, que passa a servir também à restauração local.

## 5. Abordagens consideradas

| | A. Protocolo da nuvem + diário (recomendada) | B. Corrigir `aplicarStaging` no lugar | C. Bloquear consultas |
| --- | --- | --- | --- |
| O que muda | Fechamento conferido como na nuvem; `.db` por renomeação; pastas por renomeação para uma guarda; diário em disco; recuperação na partida | Banco novo copiado ao lado e renomeado; resto igual | Fábrica própria do `SupportSQLiteOpenHelper` que segura `writableDatabase` enquanto o portão está fechado |
| Fecha D1 | Sim | Sim | Sim (ninguém abre) |
| Fecha D3, D4, D6 | Sim | Não | Não |
| Fecha D5 | Sim | Só se copiar a conferência do checkpoint | Não |
| Espaço em disco | Pacote + extraído + uma cópia do banco | Pacote + extraído + snapshot inteiro (como hoje) | Igual ao de hoje |
| Custo | 4 PRs pequenos, ≈ 400 linhas de produção | 1 PR, ≈ 60 linhas | 1 PR, ≈ 80 linhas, mas em `di/DatabaseModule.kt` |
| Risco | Médio: código novo de arquivos. Mitigado por teste de cada ponto de falha e por "desfazer" único | Baixo para o banco; deixa a troca das pastas e a queda do app como estão | Alto: todo acesso ao banco passa por ali; no Room 2.7 o `close()` espera as operações em curso, e uma operação presa no portão pode travar o próprio fechamento; sozinho não resolve queda do app |

**Por que "reaproveitar `SubstituicaoSeguraBanco`" não é só chamar `restaurarBancoDoZip`:** ela espera o banco na
raiz do zip (`meuponto.db`), e o pacote local traz `database/meuponto.db` mais manifesto; não conhece o `.db` solto
nem a normalização de chamados; as mensagens falam em "arquivo baixado" e "conexão"; apaga a cópia de segurança do
banco logo depois da troca, e a restauração local precisa dela até as quatro pastas estarem trocadas. O que se
reaproveita é o **protocolo** (checkpoint TRUNCATE conferido, fechar, exigir `-wal` vazio, remover auxiliares,
renomear) e a função de fechamento, extraída para uso dos dois lados sem mudar o comportamento da nuvem.

**Recomendada: A.** (Depois do PR 1: o acesso direto ao `openHelper` na janela passou a ser exigência dos PRs 2 e 3, ver 2.4.1.) A opção C ficou descrita para o caso de o PR 1 confirmar H1 e mostrar que o intervalo de
microssegundos entre remover os auxiliares e renomear precisa ser fechado; a pós-condição da etapa 7 (seção 6)
detecta esse caso e desfaz.

## 6. Desenho: a ordem das etapas

Pasta de trabalho: `noBackupFilesDir/restauracao_local/`. Fica no mesmo sistema de arquivos de `databases/` e
`files/` (a renomeação entre elas é imediata e não gasta espaço), não é esvaziada pelo sistema como o cache e não
entra no backup automático do Android. Dentro dela: `<marca>/pacote`, `<marca>/novo/` (o pacote extraído),
`<marca>/guarda/` (o estado de antes), `<marca>/descarte/` (o que o desfazer tira do lugar oficial; só existe
durante um desfazer), os marcadores de passo `<marca>/<pasta>.guardada` e `<marca>/<pasta>.devolvida`, e o arquivo
`diario`.

| # | Etapa | O que faz | Estado oficial |
| --- | --- | --- | --- |
| 1 | Preparo | Copia o pacote, extrai, valida manifesto e banco, normaliza chamados, descarta as impressões digitais do pacote, grava o banco novo em disco (`fsync`) | Intocado, banco aberto |
| 2 | Fechamento | `checkpointWithStats(TRUNCATE)`; se ocupado, desiste. Fecha o banco. Se sobrou dado em `-wal` ou `-journal`, desiste | Intocado; banco fechado a partir daqui |
| 3a | Diário de preparo | Grava `diario` com a fase `PREPARANDO` (arquivo temporário, `fsync`, renomeia, sincroniza a pasta), **antes de existir qualquer guarda** | Intocado. Queda aqui = a partida só limpa |
| 3b | Guarda do banco | Cria `guarda/` (**sempre, mesmo sem banco a copiar**), copia `.db` e os auxiliares que existirem para ela e sincroniza a guarda e `<marca>/` | Intocado |
| 4 | Diário | Regrava `diario` com a fase `TROCANDO`, se havia banco no destino, se as pastas entram na troca, quais delas existiam (fotografadas de novo neste instante), o manifesto do banco e dos auxiliares (presença e tamanho) e que nenhuma foi guardada ainda | Intocado. **Daqui em diante, queda = desfazer na partida** |
| 5 | Troca do banco | Remove os auxiliares e renomeia o banco novo sobre o oficial (uma operação, atômica) | Banco novo, pastas antigas |
| 6 | Troca das pastas | Para cada uma de `comprovantes`, `logos`, `chamados`, `datastore`: se existia, renomeia a oficial para `guarda/`, grava o marcador `<marca>/<pasta>.guardada` e **regrava o diário com `guardada.<pasta>=true`**; só depois renomeia a do pacote para o lugar oficial | Misto até a última |
| 7 | Conferência | Valida o banco no caminho oficial; exige que não exista `-wal` nem `-journal` com tamanho maior que zero ao lado dele | Tudo novo |
| 8 | Conclusão | Diário passa a `CONCLUIDA`; apaga `<marca>/` e, por último, o diário. Se `CONCLUIDA` não puder ser gravado, desfaz na hora; se só a limpeza não termina, falha grave **sem desfazer** | Tudo novo |
| 9 | Reinício | A camada de tela mostra a mensagem e reinicia o app (seção 8) | — |

Regras:

- **O diário é o primeiro a entrar e o último a sair** (revisão do Codex, rodada 2, 30/12/2026). Fases:
  `PREPARANDO` (gravado antes da guarda; nada oficial foi tocado), `TROCANDO`, `CONCLUIDA` (vale o estado novo;
  falta a limpeza) e `DESFEITA` (o desfazer devolveu tudo; falta a limpeza). Em todos os caminhos (sucesso,
  desfazer, falha antes da troca) `<marca>/` é apagada com o diário ainda em disco, a saída dela é sincronizada e
  só então o diário sai; se `<marca>/` não saiu inteira, o diário fica e a partida termina a limpeza. Consequência:
  **guarda, marcador ou descarte sem diário legível nunca é sobra; é diário perdido**, e a partida devolve falha
  sem apagar nada.
- **Desfazer é um só**, usado em erro nas etapas 5 a 8 e na partida. Banco: remove os auxiliares, copia
  `guarda/meuponto.db` para um temporário ao lado, `fsync`, renomeia sobre o oficial e devolve os auxiliares da
  guarda. A guarda do banco fica inteira até a limpeza final e é exigida em toda tentativa: não há marcador que
  possa encobrir a perda dela. Pasta que o diário diz que não existia: é removida do lugar oficial. Pasta que
  existia e está na guarda, **nesta ordem, sem apagar nada**:
  1. a pasta que está no lugar oficial (a do pacote) é **renomeada** para `<marca>/descarte/<pasta>`; se não há
     pasta no lugar oficial (o pacote não trouxe), `descarte/<pasta>` é criada vazia;
  2. a guardada é renomeada de volta para o lugar oficial;
  3. só então o marcador `<pasta>.devolvida` é gravado.

  No fim: grava `DESFEITA`, apaga `<marca>/` (guarda, descarte, marcadores) e, por último, o diário. Se `DESFEITA`
  não puder ser gravado, o desfazer devolve falha com tudo preservado e a repetição refaz. É idempotente enquanto
  houver diário em disco: pode ser repetido depois de outra queda, em qualquer ponto, até a limpeza final.
- **Quem diz o que existia é o diário, não a guarda** (revisão do Codex, 30/12/2026). O diário leva o manifesto
  de presença das quatro pastas. Para cada pasta que existia, o estado é relido do disco por uma regra só, usada
  pela conferência (só leitura, antes de qualquer devolução) e pela devolução:

  "Saiu" = o diário diz `guardada.<pasta>=true` **ou** o marcador `.guardada` está em disco. "Não" exige que o
  diário diga `false`; a falta do marcador, sozinha, não prova nada.

  | Guarda | Oficial | Descarte | Saiu | `.devolvida` | Leitura | O desfazer |
  | --- | --- | --- | --- | --- | --- | --- |
  | está | qualquer | não está | qualquer | não | a devolver | faz os passos 1 a 3 |
  | está | não está | está | qualquer | não | a devolver (queda entre os passos 1 e 2) | faz os passos 2 e 3 |
  | não está | está | está | qualquer | não | devolvida (queda entre os passos 2 e 3) | grava `.devolvida` |
  | não está | está | qualquer | qualquer | sim | devolvida | nada |
  | não está | está | não está | não | não | ainda não mexida | nada |
  | não está | está | não está | sim | não | **guarda perdida** | falha grave |
  | não está | não está | qualquer | qualquer | qualquer | **a pasta não está em lugar nenhum** | falha grave |
  | está | qualquer | qualquer | qualquer | sim | **não fecha** (o marcador só é gravado depois da volta) | falha grave |
  | está | está | está | qualquer | qualquer | **não fecha** (outra pasta apareceu no lugar oficial no meio da devolução) | falha grave |

  Ou seja: `.devolvida` nunca é gravado antes de a pasta estar de volta, e "guarda ausente" só é aceita com prova
  (o descarte, o marcador gravado depois da volta, ou o diário dizendo que a pasta não foi guardada). Pasta na guarda que o diário diz
  que não existia: falha grave. Em toda falha grave nada é apagado: diário, guarda, marcadores, descarte e o que
  está no lugar oficial ficam como estão. Diário sem o manifesto é ilegível, nunca "nenhuma pasta existia".
- **A guarda é exigida como pasta em toda troca em curso** (revisão do Codex, rodada 3, 30/12/2026). Ela é criada
  e sincronizada antes do diário `TROCANDO` mesmo quando não há nada a guardar (sem banco no destino, nenhuma
  pasta anterior ou pacote só com o banco). Antes de tocar em qualquer coisa, o desfazer exige que `guarda/` exista
  e seja pasta; ausente ou arquivo é **guarda perdida**: falha grave que preserva o banco oficial e o diário, mesmo
  com o diário dizendo que não havia banco nem pastas. Sem isso, a perda da guarda viraria "desfeito" e apagaria o
  único banco do caminho oficial. Na partida, diário `PREPARANDO` com uma guarda que existe e não dá para listar
  também é falha que não apaga nada.
- **Ausência não prova desfazer concluído** (revisão adversária, rodada 4, 30/12/2026). Sem `<marca>/`, o desfazer
  devolve falha grave sem tocar em nada, haja ou não diário em disco. Antes, "sem `<marca>/` e sem diário" era lido
  como já desfeito; mas no desfazer imediato o diário vem da memória, e é assim que o disco fica se o estado de
  trabalho se perder no meio da troca (o banco do pacote ficava no caminho oficial e a falha saía como "desfeita").
  A única prova de "já desfeito" é o diário `DESFEITA` lido do disco, com ou sem `<marca>/`. Depois de um desfazer
  que terminou e limpou tudo, quem repete é a partida (`NADA`). Na mesma linha, na tabela acima "está" quer dizer
  que é **pasta**: algo que existe e não é pasta, na guarda, no lugar oficial ou no descarte, é "não fecha" (falha
  grave), nunca a pasta de antes, uma prova ou "ausente".
- **"Nunca saiu do lugar" exige prova do diário** (conferência depois da rodada 4, 30/12/2026, decisão do dono).
  Antes, a falta do marcador `.guardada` era lida como "ainda não mexida". Se `guarda/<pasta>` e o marcador se
  perdessem juntos, com o resto da guarda em disco, o desfazer devolvia o banco antigo, deixava a pasta do pacote no
  lugar e informava sucesso. Agora o diário leva, por pasta, `guardada.<pasta>`, gravado **depois** de a pasta ir para
  a guarda e **antes** de a do pacote entrar:
  - `false` com a pasta no lugar oficial: é a de antes, porque a do pacote ainda não podia ter entrado;
  - `true` sem guarda, sem descarte e sem `.devolvida`: guarda perdida, falha grave que preserva tudo;
  - queda entre a ida e o registro: a pasta está na guarda, e isso basta para devolvê-la.

  Gravar a *intenção* antes de mover foi descartado: queda entre a intenção e a ida deixaria em disco o mesmo
  retrato da guarda perdida (oficial presente, sem guarda e sem marcador), e uma queda comum viraria falha em toda
  abertura. O desfazer imediato usa o diário da memória, que avança junto com o do disco. O marcador `.guardada`
  continua como evidência a mais (resíduo 6). Marcador que existe e não é arquivo regular é "não fecha".
- **Arquivo no lugar de uma das quatro pastas** (mesma conferência): a troca é recusada ao montar o primeiro diário,
  com nada mudado. Antes ele entrava no manifesto como "existia", ia para a guarda e o desfazer nunca fechava. No
  pacote só com o banco não importa: as pastas não são tocadas.
- **Durabilidade** (revisão do Codex, 30/12/2026): além do `fsync` dos arquivos, cada renomeação da troca e do
  desfazer sincroniza a pasta de destino e a de origem; o diário `PREPARANDO` é sincronizado antes de a guarda ser
  criada, a guarda do banco antes do diário `TROCANDO`, as remoções do desfazer (banco novo, pasta que não existia)
  antes do diário `DESFEITA`, e a saída de `<marca>/` antes de o diário sair. É melhor esforço: se a plataforma não
  deixa sincronizar uma pasta, a troca segue.
- **Resíduos conhecidos** (os que sobraram depois das rodadas 2 a 4 e da conferência seguinte). A lista não é prova
  de que não há outros: a perda conjunta da guardada e do marcador só apareceu depois da rodada 4.
  1. *Diário que volta no tempo.* Onde a sincronização de pasta não funciona, uma queda de energia pode desfazer a
     passagem `PREPARANDO` → `TROCANDO` e manter renomeações posteriores. A partida lê `PREPARANDO`; se alguma
     pasta **que existia** já tinha ido para a guarda (marcador, descarte ou pasta dentro da guarda) a contradição
     vira falha que preserva tudo. Enquanto nenhuma pasta que existia tiver ido para a guarda, não há como
     perceber (pasta que não existia e o pacote trouxe entra sem deixar sinal): a guarda é apagada como sobra e
     fica o banco do pacote, com as pastas do pacote que já tinham entrado e as demais de antes.
  2. *Prova por descarte.* "Guarda ausente, descarte presente, oficial presente" é lido como devolvida. Supõe que
     só a restauração cria a pasta oficial entre os passos 1 e 2. Se nesse intervalo a guarda se perder **e**
     outro código do app recriar a pasta oficial (só possível no desfazer com o app vivo, nunca na partida), a
     pasta recriada é aceita como a de antes. O mesmo vale na ida, entre a pasta sair para a guarda e o diário
     registrar isso: se a guardada e o marcador se perderem **e** outro código recriar a pasta oficial, a recriada
     é lida como não mexida.
  3. *Estados sem saída automática.* Diário perdido com guarda em disco; diário ilegível, mesmo sozinho; e guarda,
     oficial e descarte da mesma pasta presentes ao mesmo tempo: a partida devolve falha em toda abertura, sem
     apagar nada, até alguém decidir o que fazer com `restauracao_local/` (plano, pendência (b) do PR 3). Uma nova
     restauração ainda grava o diário dela por cima do que houver, inclusive ilegível: impedir isso é a mesma
     pendência.
  4. *`TROCANDO` sem a pasta da guarda.* Onde a sincronização de pasta não funciona, uma queda de energia pode
     manter o diário `TROCANDO` e perder a criação de `guarda/`. Se não havia banco nem pasta a guardar, o estado
     oficial pode estar íntegro, mas não há como provar: a partida devolve falha em toda abertura, sem apagar nada
     (mesma saída do resíduo 3). Em queda do app (sem perda de energia) isso não acontece: a guarda é criada antes
     do `TROCANDO`.
  5. *Pasta de trabalho perdida inteira* (ou `<marca>/` e o diário juntos) com a troca em curso. Quem está com a
     troca na memória recebe falha grave na hora, sem nada apagado. Já a abertura seguinte não acha diário nem
     `<marca>/`, que é o estado normal de quem nunca restaurou: devolve `NADA` e o banco do pacote fica. Não há
     registro fora de `restauracao_local/`.
  6. *Diário que volta no tempo e guarda perdida.* Se uma queda de energia desfizer o registro `guardada.<pasta>`
     (onde a sincronização de pasta não funciona) **e** a guardada e o marcador dela também se perderem, a pasta do
     pacote é lida como a de antes. Com o marcador em disco é falha: é para isso que ele continua existindo.
  7. *Arquivo que aparece no lugar de uma pasta oficial que existia, depois do retrato do diário.* A troca para e o
     desfazer não fecha: falha grave, com tudo preservado. No lugar de pasta que não existia, o intruso é removido
     pelo desfazer.
  8. *Perda física de conteúdo com o nome e o tamanho no lugar.* Arquivo que some ou estraga **dentro** de uma pasta
     guardada (o diário só diz que a pasta existia), e cópia do banco ou de um auxiliar com o mesmo tamanho e bytes
     trocados, não são percebidos. As pastas vão e voltam por renomeação, sem copiar nada, e a cópia do banco vai ao
     disco antes do `TROCANDO`: só defeito de disco ou outro código mexendo em `restauracao_local/` chega a isso.
  9. *Limpeza que nunca termina* (arquivo que o sistema se recusa a apagar): falha em toda abertura, com o estado
     oficial inteiro e o diário dizendo qual é (`CONCLUIDA` ou `DESFEITA`).
  10. *Pasta oficial que o pacote não trouxe e outro código recria durante a troca:* não impede a conclusão.
  11. *Nuvem* (`restaurarBancoDoZip`, protocolo mantido): a renomeação não é sincronizada, não há diário nem
      recuperação na partida, e cópia ou temporário que não sai fica ao lado do banco, só com registro no log.
- **A limpeza também precisa de prova** (revisão do Codex, rodada 5, 30/12/2026, decisão do dono). Antes, se
  `<marca>/` ou o diário não saíssem, o desfazer e a conclusão ainda informavam sucesso. Agora sucesso exige a
  ausência comprovada dos dois. Sem ela: `desfazerTroca` devolve `false` (`GRAVE`), a conclusão lança
  `(CONCLUSAO, GRAVE)` **sem desfazer** e a partida devolve `FALHOU`. O diário que fica (`DESFEITA`, `CONCLUIDA` ou
  `PREPARANDO`) manda a abertura seguinte só limpar: nada oficial é refeito nem desfeito, e o que a pessoa gravou
  depois continua lá.
- **O banco e os auxiliares têm manifesto** (mesma rodada e decisão). O diário leva uma linha para o banco e uma
  para cada auxiliar (`banco.principal`, `banco.-wal`, `banco.-shm`, `banco.-journal`), com o tamanho em bytes ou
  `ausente`. A guarda tem de ter exatamente esses arquivos com esses tamanhos; faltou, sobrou ou mudou um, é falha
  grave antes de tocar em qualquer coisa. O `-shm` entra na regra mesmo sendo só índice: a guarda ninguém abre, então
  diferença nele também é sinal de que algo mexeu ali. Auxiliar que existia sem o banco principal também é guardado e
  devolvido. São dezesseis linhas; o formato anterior, de doze, é ilegível (nada foi para produção).
- **Pasta que aparece depois do retrato do diário** (outro código do app criou uma das quatro pastas entre a
  gravação do diário e a vez dela): a troca para e o desfazer **remove** essa pasta, porque para o diário ela não
  existia. Antes desta revisão ela ia para a guarda e voltava. A janela é de instantes, na mesma thread.
- **Ordem do fim do desfazer:** devolve tudo, grava `DESFEITA`, limpa `<marca>/` e só então apaga o diário. Uma
  queda durante a limpeza encontra `DESFEITA`, e a partida só limpa. O desfazer nunca deduz "não havia banco" pela
  guarda vazia: só apaga o banco oficial quando o diário diz que não havia banco antes.
- **Pacote só com o banco (P4):** a etapa 6 é pulada; as quatro pastas ficam como estão.
- **Pasta que o pacote completo não trouxe:** continua significando "não havia arquivos" e a oficial sai (vai para
  a guarda), como hoje.
- **Sem banco no destino** (aparelho novo): a etapa 3b não copia nada mas cria `guarda/` vazia, o diário registra
  que não havia banco, e desfazer apaga o banco novo (só com `guarda/` presente como pasta).
- **Uma restauração por vez:** uma trava no `BackupRepositoryImpl` cobre restaurar e gerar backup local. A
  restauração espera um backup local que esteja sendo gerado; uma segunda restauração simultânea falha na hora,
  sem tocar em nada. A mesma exclusão cobre a recuperação na partida. As peças do PR 2 não têm essa trava: ela é
  **critério de bloqueio do PR 3** (plano, Tarefa 3.5).
- As etapas 2 a 8 rodam em `withContext(NonCancellable)`.
- **Na partida**, antes de `super.onCreate()` em `MeuPontoApplication` (antes de o Hilt criar qualquer coisa que
  leia banco ou preferências; conferido: a classe não tem `attachBaseContext`, e o manifesto só declara o
  `FileProvider` e o `InitializationProvider` com o inicializador do WorkManager removido):

  | O que há em `restauracao_local/` | A partida | Resultado |
  | --- | --- | --- |
  | não existe, ou vazia | nada | `NADA` |
  | sem diário; sem guarda, marcador nem descarte (só restos do preparo) | apaga | `LIMPOU_SOBRAS` |
  | sem diário; com guarda, marcador ou descarte | **não apaga nada** (diário perdido) | `FALHOU` |
  | diário `PREPARANDO` | apaga (nada oficial foi tocado) | `LIMPOU_SOBRAS` |
  | diário `PREPARANDO` com marcador, descarte ou pasta dentro da guarda | **não apaga nada** (contradição; ver resíduo 1) | `FALHOU` |
  | diário `TROCANDO` | desfaz; se não fecha (inclusive `guarda/` ausente ou que não é pasta), não apaga nada | `DESFEZ` ou `FALHOU` |
  | diário `DESFEITA` | só limpa; o estado é o de antes | `DESFEZ` |
  | diário `CONCLUIDA` | só limpa; o estado é o do backup | `CONCLUIU_LIMPEZA` |
  | diário ilegível, com ou sem pasta ao lado | **não apaga nada** | `FALHOU` |
  | sem diário; só o temporário de um diário que já tinha passado de `PREPARANDO` | **não apaga nada** (diário perdido) | `FALHOU` |
  | qualquer caso que limpa, e a limpeza não termina | o diário fica; a abertura seguinte tenta limpar de novo | `FALHOU` |

  Diário ilegível nunca é apagado (decisão do dono, 30/12/2026). Até então, sozinho, ele era tratado como sobra; mas
  sozinho ele pode ser o único sinal de uma troca pela metade cuja pasta de trabalho se perdeu. A falha antes da
  troca segue a mesma regra: com um diário ilegível em disco, ela não apaga nada.

  A limpeza apaga a pasta da marca do diário e os restos sem guarda; outra `<marca>/` com guarda, marcador ou
  descarte (que o diário em disco não cobre) fica onde está e passa a ser lida como guarda sem diário.

### 6.1 Prova de cada sucesso (varredura depois da rodada 5, 30/12/2026)

Regra: **sucesso exige prova positiva**. Ausência não confirmada, retorno de operação e falha engolida não são prova.
A tabela lista todo ponto de `RestauracaoLocalSegura.kt`, `SubstituicaoSeguraBanco.kt` e `TrincoTrocaBanco.kt` que
devolve sucesso ou equivalente, ou de que um sucesso depende, com o que o sustenta. Situação: **C** = corrigido
nesta varredura; **S** = já sustentado; **R** = depende de resíduo da lista acima.

Três bases, usadas em toda a tabela:

- *ausência comprovada* (`comprovadamenteAusente`): o sistema confirma que o caminho não existe
  (`Files.notExists`). `File.exists() == false` é também o que se recebe sem permissão ou com erro de leitura.
- *tamanho comprovado* (`tamanhoComprovado`): arquivo regular e tamanho lido. `File.length()` devolve 0 no erro.
- *operação conferida* (`apagarComProva`, `apagarPastaComProva`, `copiarComProva`, `renomearDuravel`): o resultado é
  lido do disco depois da operação; o retorno dela, sozinho, não vale.

| # | Ponto | Prova positiva | Sit. |
| --- | --- | --- | --- |
| 1 | `trocarEstadoLocal` termina sem lançar | `CONCLUIDA` relido do disco e, depois, pasta da marca e diário com ausência comprovada. Sem a limpeza: `(CONCLUSAO, GRAVE)`, **sem desfazer** | C |
| 2 | `NADA_MUDOU` | Fluxo: até o diário `TROCANDO` nenhuma operação toca em arquivo oficial. Fala só do estado oficial; pode sobrar trabalho com `PREPARANDO`. Não apaga guarda já existente com a mesma marca nem diário de outra marca | C |
| 3 | `DESFEITA` (desfecho da falha) | `desfazerTroca` devolveu `true` (linha 4) | C |
| 4 | `desfazerTroca` → `true` | Guarda conferida (23), banco relido (24), pastas relidas (25), `DESFEITA` relido (8), limpeza comprovada (6) | C |
| 5 | `desfazerTroca` → `true` com `DESFEITA` já em disco | O diário lido diz `DESFEITA` para a marca **e** a limpeza é comprovada. Com `CONCLUIDA` em disco devolve `false` sem tocar em nada | C |
| 6 | `limparMarcaEDepoisODiario` → `true` | Pasta da marca, temporário e diário com ausência comprovada | C |
| 7 | `apagarDiario` → `true` | Temporário e diário com ausência comprovada; o temporário que não sai segura o diário | C |
| 8 | `gravarDiario` volta | Renomeação conferida e o diário relido é igual ao pedido | C |
| 9 | `examinarDiario` → `Ausente` | Ausência comprovada; não conseguir olhar é `Ilegivel` | C |
| 10 | `examinarDiario` → `Lido` | Dezesseis linhas exatas, sem contradição entre campos | S |
| 11 | `renomearDuravel` → `true` | Origem com ausência comprovada e destino presente | C |
| 12 | `apagarComProva`, `apagarPastaComProva` → `true` | Ausência comprovada depois | C |
| 13 | `copiarComProva` volta | Destino é arquivo com o tamanho da origem; o conteúdo foi ao disco (`fsync` lança se falhar) | C |
| 14 | `sincronizar` engole a falha | Nenhuma: é melhor esforço de propósito | R 1, 4, 6 |
| 15 | Diário: "não havia banco", "não havia auxiliar" | Ausência comprovada; existir sem ser arquivo legível recusa a troca | C |
| 16 | Diário: "a pasta não existia" | Ausência comprovada; existir sem ser pasta recusa a troca | C |
| 17 | `guardarBanco` | Lugar oficial e guarda relidos depois da cópia, iguais ao manifesto gravado no diário | C |
| 18 | Pacote aceito | Banco com tamanho maior que zero e cada pasta é pasta, antes do primeiro diário | C |
| 19 | Banco do pacote no lugar | Auxiliares com ausência comprovada, renomeação conferida, tamanho igual ao do pacote | C |
| 20 | Pasta oficial guardada | Era pasta, renomeação conferida, marcador gravado, diário relido com `guardada.<pasta>` | S |
| 21 | Pastas do pacote no lugar | Renomeação conferida e, na etapa 7, cada uma relida como pasta. Pasta que o pacote não trouxe: resíduo 10 | C |
| 22 | Conferência do banco (etapa 7) | `integrity_check` e versão; `-wal`/`-journal` com ausência comprovada ou arquivo de 0 byte, antes e depois | C |
| 23 | `conferirGuarda` volta | Guarda é pasta; banco e auxiliares exatamente os do diário (presença, tipo, tamanho); cada pasta num estado que fecha. Conteúdo: resíduo 8 | C |
| 24 | `devolverBanco` volta | Guiado pelo manifesto; no fim o lugar oficial é relido e é igual ao manifesto | C |
| 25 | `devolverPastas` volta | Todas relidas: as que existiam em `NAO_MEXIDA` ou `DEVOLVIDA`, as outras com ausência comprovada | C |
| 26 | `NAO_MEXIDA` | O diário diz `guardada=false`, não há marcador, e a pasta está no lugar | S |
| 27 | `DEVOLVIDA`, `DEVOLVIDA_SEM_MARCADOR` | Pasta no lugar e marcador gravado depois da volta, ou descarte presente | R 2 |
| 28 | `criarMarcador` volta | O marcador foi criado agora ou é arquivo regular | S |
| 29 | `NADA` | `trabalho/` com ausência comprovada, ou listada e vazia. Se a pasta inteira se perdeu: resíduo 5 | C |
| 30 | `LIMPOU_SOBRAS` sem diário | Nenhuma guarda, marcador, descarte nem temporário de diário além de `PREPARANDO`; limpeza comprovada | C |
| 31 | `LIMPOU_SOBRAS` com `PREPARANDO` | Diário lido, sem sinal de troca, limpeza comprovada. Diário que volta no tempo: resíduo 1 | C |
| 32 | `DESFEZ` | Linha 4, ou `DESFEITA` lido; e limpeza comprovada | C |
| 33 | `CONCLUIU_LIMPEZA` | `CONCLUIDA` lido e limpeza comprovada | C |
| 34 | `limparSobras`, `apagarSobra` → `true` | `trabalho/` listada de novo: só restam pastas com guarda, marcador ou descarte de **outra** marca, que a abertura seguinte acusa | C |
| 35 | "Sem guarda, marcador ou descarte", "sem sinal de troca" | Ausência comprovada e listagem que funcionou; o resto é falha | C |
| 36 | Remoção do `.desfazer_tmp`, retorno só registrado | Só acontece com o desfazer já em falha; a repetição o regrava e renomeia | S |
| 37 | `mkdirs()` sem conferir retorno | A escrita ou renomeação seguinte falha se a pasta não existe | S |
| 38 | `fecharBancoParaTroca` → `FECHADO_E_LIMPO` | `fecharBanco()` voltou e `-wal`/`-journal` com ausência comprovada ou 0 byte | C |
| 39 | `OCUPADO` | Fluxo: devolve antes de fechar o banco | S |
| 40 | `restaurarBancoDoZip` termina sem lançar (nuvem) | Banco extraído validado; auxiliares com ausência comprovada; renomeação conferida | C |
| 41 | Cópia de segurança da nuvem | Tamanho de cada cópia igual ao do original | C |
| 42 | "Nada foi alterado" da nuvem | O temporário ainda existe (o banco oficial é o original) ou a cópia voltou, conferida; senão, falha grave com as cópias preservadas | C |
| 43 | Cópias e temporários da nuvem que não saem | Só registrados: são lixo com nome próprio, que nada relê | R 11 |
| 44 | Durabilidade da troca da nuvem | Nenhuma para a pasta: a renomeação não é sincronizada | R 11 |
| 45 | `TrincoTrocaBanco.seLiberado` | Confere e abre sob a mesma trava de `armar` | S |
| 46 | `TrincoTrocaBanco.armar` | Mão única, sob a trava; não há como desarmar | S |
| 47 | `TrincoTrocaBanco.fechadoParaTroca` | Só consulta e log; nenhuma decisão depende dele | S |
| 48 | `descartarSemMudanca` engole a falha e segue `NADA_MUDOU` | Não afirma a limpeza: o desfecho fala só do estado oficial (linha 2), e o diário `PREPARANDO` que fica manda a partida limpar | S |

Total: 48 pontos; 33 corrigidos, 11 já sustentados, 4 em resíduo.

Testes: `ProvaPositivaRestauracaoTest` tem os casos nomeados e três varreduras: (a) cada operação da troca e (b) cada
operação da partida falha de três modos (nega, lança, **mente**), uma vez ou dali em diante; (c) cada arquivo de
`trabalho/` some sozinho depois de cada operação, com o resíduo 8 como única exceção nomeada. Em todas, sucesso só com
um dos dois estados inteiro e sem pasta da marca nem diário.

## 7. Falhas e interrupções

"Nada mudou" = banco e pastas oficiais idênticos aos de antes.

| Ponto | Erro (o fluxo continua vivo) | App encerrado nesse ponto |
| --- | --- | --- |
| Etapa 1 (inclui **disco cheio** ao copiar ou extrair, pacote inválido, versão mais nova) | Nada mudou; banco aberto; mensagem do motivo; limpa `<marca>/` | Nada mudou; a partida apaga a sobra |
| Etapa 2, **checkpoint bloqueado** | Nada mudou; banco aberto; "O app ainda estava gravando dados…" | Igual |
| Etapa 2, sobrou `-wal` depois de fechar | Nada mudou; banco fechado: a falha pede reinício | Nada mudou |
| Etapa 3a (diário de preparo) | Nada mudou; pede reinício | Sem diário e sem guarda: a partida apaga a sobra |
| Etapa 3b (**disco cheio** na cópia do banco) | Nada mudou; banco fechado: pede reinício; "Não foi possível criar a cópia de segurança…" | Diário `PREPARANDO`: nada mudou; a partida apaga a sobra |
| Etapa 4 | Nada mudou; pede reinício | Diário `PREPARANDO`: nada mudou; a partida apaga a sobra. Diário `TROCANDO`: desfazer não encontra nada trocado |
| Etapas 5 e 6 | Desfaz na hora; "A restauração não foi concluída. Nada foi alterado…"; pede reinício | A partida desfaz e avisa (P2) |
| Etapa 7 (banco inválido no destino ou auxiliar com dados) | Desfaz na hora; mesma mensagem | A partida desfaz |
| Desfazer falha (inclusive guarda perdida e não conseguir gravar `DESFEITA`) | Guarda, diário, marcadores e descarte ficam no lugar; "A restauração falhou e pode ter afetado os dados… há uma cópia de segurança no aparelho" | A partida tenta desfazer de novo. Se tudo foi devolvido e só a limpeza não terminou, o diário diz `DESFEITA` e ela só limpa |
| Queda no meio do desfazer | — | A partida relê o estado de cada pasta e continua de onde parou; com `DESFEITA` em disco, só limpa |
| Etapa 8, `CONCLUIDA` não pôde ser gravado | Desfaz na hora; "A restauração não foi concluída. Nada foi alterado…" | — |
| Etapa 8, depois de `CONCLUIDA`, a limpeza não termina | Falha grave **sem desfazer**: o estado do backup está inteiro no lugar e o diário `CONCLUIDA` fica | Diário `CONCLUIDA`: a partida limpa. Diário ainda `TROCANDO`: a partida desfaz (o usuário repete) |
| **Tela fechada** em qualquer etapa | A operação segue; no fim, reinicia (sucesso ou falha com banco fechado) ou avisa por Toast | — |

Limite conhecido: a troca das pastas não é atômica entre si; quem garante o "tudo ou nada" é o diário. Se outro
código do app recriar uma das quatro pastas no instante entre as duas renomeações da etapa 6, a segunda falha e a
restauração é desfeita.

## 8. Camada de tela

- Os três chamadores passam por uma única função, `restaurarSemInterromper`, que roda a restauração e trata o
  resultado em `NonCancellable`: sucesso pede o reinício; falha com banco fechado e sem tela avisa por Toast e
  reinicia (regra que a nuvem já usa, `BackupRestauracaoSemTela.kt`); as outras falhas mostram a mensagem.
- A falha da restauração local passa a dizer se o banco foi fechado (`FalhaRestauracaoLocal.bancoFechado`), e
  `RestaurarBackupComIntegridadeUseCase` repassa isso em `Resultado.Erro.exigeReinicio`, como já faz para a nuvem.
- `BackHandler` ligado enquanto houver restauração em andamento (local ou da nuvem), na tela de Backup e no
  primeiro uso; a seta da barra superior segue a mesma regra (P3). Sem componente novo.
- Textos novos (pt-BR e en-US quando a pasta existir), em `TextoBackupLocal`: restauração já em andamento;
  restauração interrompida e desfeita (aviso da partida). As demais reusam as frases que a nuvem já tem para
  banco ocupado, cópia de segurança, troca não concluída e falha grave.

## 9. O que não muda

- **Formato do backup:** manifesto (`backup_type=meuponto_full_zip`, `version=1`), nomes das entradas do zip e o que
  entra nele. Nenhum backup gerado antes ou depois deixa de abrir.
- **Compatibilidade:** zip completo, `.db` solto antigo, banco de versão anterior (as migrações rodam na abertura),
  recusa de banco de versão mais nova, normalização dos status antigos de chamados, proteção contra `..` e caminho
  absoluto no zip.
- **Esquema do banco:** nenhuma entidade, nenhuma migração. Continua na versão 80.
- **Restauração da nuvem:** mesmo comportamento e mesmas mensagens. `SubstituicaoSeguraBanco.kt` só ganha uma
  função extraída; `SubstituicaoSeguraBancoTest` tem de passar sem edição.
- **Exportação e backup automático:** só passam a esperar a trava quando há restauração em curso.
- **Impressão digital do backup automático:** continua descartada na restauração.

## 10. Testes

Todos na JVM (Robolectric, SDK 35), com arquivos reais em pasta temporária.

1. Caracterização do SQLite: `-wal` órfão sobre banco restaurado (H2).
2. Caracterização do Room: consulta depois de `close()` (H1), com tempo limite.
3. Caracterização do fluxo de hoje: consulta na janela e queda na janela. No PR da troca, as asserções invertem.
4. Troca: cada etapa com erro injetado e com queda simulada, seguida de recuperação; estado final comparado byte a
   byte com o de antes. Pós-condição "nenhum auxiliar com dados ao lado do banco".
5. Repositório: os testes de backup que já existem continuam passando; restauração sem banco no destino; pacote só
   com o banco preserva as pastas; segunda restauração simultânea é recusada.
6. Tela: escopo cancelado no meio ainda pede o reinício; falha com banco fechado sem tela reinicia; voltar
   bloqueado.

Teste de migração: não se aplica (sem mudança de esquema).

## 11. Riscos

- **Renomear entre `no_backup/`, `files/` e `databases/` falhar em algum aparelho.** São a mesma partição no
  Android; se falhar, a restauração é desfeita e nada se perde. Conferir no aparelho do dono.
- **Recuperação na partida com erro de lógica** afetaria toda abertura do app. Mitigação: sem pasta de trabalho ela
  só confere se a pasta existe; qualquer exceção é registrada e engolida; tem teste próprio para cada estado e
  varredura de queda em cada operação da troca e do desfazer.
- **Falha permanente na partida.** Diário perdido com guarda em disco, diário ilegível, e guarda, oficial e descarte juntos,
  devolvem `FALHOU` em toda abertura sem apagar nada (resíduo 3 da seção 6). É de propósito: a guarda pode ser a única cópia
  do estado de antes. O que o usuário vê e como sai disso é a pendência (b) do PR 3.
- **Diário que volta no tempo e prova por descarte:** resíduos 1, 2 e 6 da seção 6.
- **`-shm` devolvido da guarda ficar velho.** O SQLite o refaz quando não confere; com o `-wal` vazio não há o que
  aplicar.
- **Extração da função de fechamento mudar a nuvem sem querer.** Mitigação: `SubstituicaoSeguraBancoTest` intacto.
- **D9 continua aberto** até a correção própria; o reinício garantido (seção 8) diminui a exposição.

## 12. Entregas

| PR | Conteúdo | Muda comportamento? |
| --- | --- | --- |
| 0 | Esta spec e o plano | Não |
| 1 | Três testes de caracterização (H1, H2, fluxo de hoje) | Não |
| 2 | Fechamento extraído da nuvem; diário, troca, desfazer e recuperação, ainda não ligados | Não |
| 3 | Repositório passa a usar a troca nova; recuperação na partida; textos | Sim |
| 4 | Três chamadores protegidos; voltar bloqueado | Sim |

## 13. Critérios de aceite

- Consulta ao banco em qualquer etapa da restauração não cria banco vazio nem deixa `-wal` com dados ao lado do
  banco restaurado.
- Erro ou queda em qualquer etapa de 1 a 7: banco, `-wal` e as quatro pastas voltam idênticos (comparação por
  hash) e o app abre normalmente.
- Sair da tela durante a restauração não impede o reinício.
- Backup antigo (`.db` solto, banco de versão anterior) continua restaurando.
- `SubstituicaoSeguraBancoTest` passa sem edição; suíte completa com 0 falhas.
- No aparelho: restauração normal, restauração com o app encerrado no meio, e hashes de `meuponto.db` e
  `meuponto.db-wal` conferidos depois de devolver o backup do aparelho.

## 14. Itens de acompanhamento

- Registrar a C-122 no `plano-correcoes.md` (ainda não está na master) com esta spec como destino.
- Correção nova: D9, preferências regravadas por DataStore em memória depois da restauração (inclui a chamada do
  primeiro uso).
- Correção nova (P5): nuvem sem limpeza de sobras na partida, com o intervalo entre remover auxiliares e renomear, e
  sem bloqueio do voltar.
- C-116: depois do PR 3, repetir a suíte sob carga e ver se `BackupJustificativasDiaTest` e
  `BackupDocumentosFeriasTest` deixam de falhar (H3).
- ~~Corrigir o comentário de `BackupRestauracaoSemTela.kt:11`~~: o PR 1 mostrou que o comentário está certo (2.4.1).
- `RestauracaoNuvemException` passa a servir aos dois lados; renomear em PR de limpeza.
