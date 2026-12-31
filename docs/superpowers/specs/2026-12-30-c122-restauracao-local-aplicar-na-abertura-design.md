# Restauração local segura: preparar com o app aberto, aplicar na abertura (C-122)

Data: 2026-12-30. Status: **aguardando aprovação do dono**. Nenhum código antes da aprovação e das medições (seção 15).
Base de código: `master` em `3efdd2f2`, banco Room na versão 80, `minSdk` 26, `targetSdk` 36.
Substitui `2026-12-29-c122-restauracao-local-segura-design.md` (desenho com guarda, diário e desfazer). A comparação
entre alternativas está em `2026-12-30-c122-revisao-de-desenho.md`, hoje só na branch `feat/c122-pr2-pecas-troca-segura`.
Plano: `docs/superpowers/plans/2026-12-30-c122-restauracao-local-aplicar-na-abertura.md`.

Caminhos de código são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`. Tudo foi conferido por leitura; nada
foi compilado, testado ou medido. O que não foi verificado está marcado **SUPOSIÇÃO** e listado na seção 16.

**Vocabulário.** *Restauração local*: a da lista de backups do aparelho, a de um arquivo escolhido ("Importar") e a do
primeiro uso. *Estado antigo*: banco e pastas de antes. *Pacote*: o backup extraído e conferido. *Itens*: o banco e as
quatro pastas `comprovantes`, `logos`, `chamados` e `datastore`. *Auxiliares*: `-wal`, `-shm` e `-journal`.
*Parada*: a aplicação não pôde continuar e o app não abre os dados.

## 1. Resumo

1. Com o app aberto, o backup é extraído e conferido numa pasta ao lado. Nada oficial é tocado e o banco não é fechado.
2. Uma renomeação, `preparando/` para `pronto/`, é o único ponto de decisão. Logo depois o processo termina.
3. Na abertura seguinte, antes de qualquer leitura, o app guarda cada item antigo e põe o novo no lugar.
4. Se cair no meio, a abertura seguinte continua. Não há desfazer automático, diário regravado nem marcador.
5. Se não conseguir continuar, o app não abre os dados, não apaga nada e mostra a tela de restauração parada.

## 2. Decisões do dono (2026-12-30)

| # | Decisão |
| --- | --- |
| 1 | Desenho D: preparar com o app aberto e aplicar na abertura, só para a frente |
| 2 | P2 muda de "desfazer e avisar" para "concluir e avisar", depois do ponto de pronto |
| 3 | O modelo de falhas da seção 4 vale como norma |
| 4 | Continuam: portão na fábrica do banco, exclusão mútua, nunca perder dado, mockup aprovado antes de tela nova |
| 5 | A restauração da nuvem (`SubstituicaoSeguraBanco`) não muda aqui; o endurecimento dela é a C-132 |
| 6 | O PR #320 é fechado sem mesclar quando esta spec for aprovada |
| 7 | Nenhum código antes da aprovação e das medições |

Continuam da spec anterior: P3 (bloquear o voltar sem mudar o visual; a parte da nuvem é a pergunta P7) e P4 (pacote só
com o banco preserva as quatro pastas).

## 3. Objetivos e não objetivos

**Objetivos**

1. Falha ou queda antes de `pronto/`: estado antigo inteiro, e o app continua funcionando.
2. Queda depois de `pronto/`: a abertura conclui e avisa.
3. O Room nunca abre com aplicação pendente ou parada. Nunca nasce um banco vazio no lugar do banco da pessoa.
4. "Restaurado" só é dito depois de o estado novo ter sido conferido no lugar oficial.
5. O estado antigo só é apagado depois de o banco novo abrir.

**Não objetivos**

- Mudar a restauração da nuvem (C-132) ou o formato do backup (`backup_type=meuponto_full_zip`, `version=1`).
- Mudar o esquema do banco. Não há migração nova.
- Botão "voltar atrás" depois de uma restauração que deu certo.
- Tratar `files/.trash` (lixeira de fotos), que hoje não entra no backup nem é trocada. Continua assim.
- Trocar as mensagens cruas de exceção já existentes (C-131). Os textos **novos** seguem a regra do CLAUDE.md.

## 4. Modelo de falhas (normativo)

| Classe | Falhas | Promessa |
| --- | --- | --- |
| **Garantido** | App encerrado em qualquer ponto; disco cheio; operação de arquivo recusada pelo sistema; pacote inválido; queda de energia onde o sistema respeita a gravação forçada | Estado inteiro (antigo ou novo) ou falha explícita, sem perder dado |
| **Detectado quando possível** | Lista ilegível; combinação de pastas que o fluxo não produz | Parada, sem apagar nada |
| **Fora da promessa** | Arquivo já gravado que some ou muda sozinho no armazenamento interno; alguém mexendo na área privada do app | Resíduo documentado (seção 13) |

**Regra de revisão.** Achado de revisão só bloqueia merge se mostrar, dentro da classe *Garantido*, perda de dado,
sucesso indevido ou app que abre com estado misto. Achado fora do modelo vira resíduo escrito e não bloqueia. Quem
revisa recebe esta seção junto com o diff. Defeito alto dentro do modelo em duas rodadas seguidas: parar e rever.

**Consequência usada no desenho.** Dentro do modelo, um item conferido em `novo/` só sai de lá pela renomeação que o põe
no lugar oficial. A ausência em `novo/` prova que ele foi movido; conferir o lugar oficial é defesa adicional.

## 5. Onde fica cada coisa

```
no_backup/restauracao_local/
  preparando/ | pronto/ | aplicando/ | aplicado/ | descartado/     <- o nome é o estado
    pacote.lista            lista do pacote; escrita uma vez, nunca regravada
    novo/
      banco/meuponto.db     um arquivo só, sem auxiliares
      comprovantes/ logos/ chamados/ datastore/
    antigo/                 criada na aplicação
      banco/meuponto.db (e -wal, -shm, -journal, se existirem)
      comprovantes/ logos/ chamados/ datastore/
    deixado/                só se algo reapareceu no lugar oficial (seção 7.3)
  aplicacao.log             texto para diagnóstico; nenhuma decisão lê este arquivo
```

| Lugar | O que fica | Por quê |
| --- | --- | --- |
| `databases/` | `meuponto.db` e auxiliares | Não muda. Continua o caminho do Room, do backup por adb e do `tools/db_manage.sh` |
| `files/` | As quatro pastas | Não muda. O `FileProvider` e cerca de 75 usos de caminho continuam valendo |
| `no_backup/` | A pasta de trabalho | O sistema não a esvazia, como faz com `cacheDir`; não vai para o backup do Android; o projeto já guarda ali `MarcadorExclusaoConta` |
| `cache/` | Nada desta frente | O sistema pode esvaziá-la. SUPOSIÇÃO: em Android recente, renomear de `cache/` para `files/` também pode ser recusado por cota de projeto |

**Significado dos nomes**

| Nome | Significa | Quem cria |
| --- | --- | --- |
| `preparando/` | Extraindo e conferindo. Nada oficial foi tocado | Preparo |
| `pronto/` | Pacote inteiro, conferido e gravado. Nada oficial foi tocado | Renomeação de `preparando/` |
| `aplicando/` | A troca pode ter começado | Renomeação de `pronto/`, na abertura |
| `aplicado/` | Tudo no lugar e conferido. Falta avisar e limpar | Renomeação de `aplicando/` |
| `descartado/` | O pacote não foi usado; o estado antigo vale. Falta avisar e limpar | Renomeação de `preparando/` ou `pronto/`, na abertura |

`aplicado/` e `descartado/` não são marcadores a mais: são a própria pasta de trabalho no fim da vida. A pasta fica,
já sem `novo/` e `antigo/`, até o aviso ser mostrado. Isso importa porque a aplicação pode acontecer numa abertura em
segundo plano (lembrete, tarefa), sem ninguém olhando.

**Invariantes**

- Só `aplicado/` pode ser apagada com `antigo/` dentro.
- Um preparo novo exige que não existam `pronto/` nem `aplicando/`, e apaga antes `preparando/`, `aplicado/` e
  `descartado/`. Se não conseguir apagar, falha sem começar.
- `aplicado/antigo/` só é apagada depois de o banco abrir. Um preparo novo só roda com o app aberto; mesmo assim,
  confere essa abertura antes de apagar.

## 6. Preparo, com o app aberto

O banco **não é fechado**. Cancelar ou falhar em qualquer passo desta seção até o 9 apaga `preparando/` e nada mudou.

| # | Passo | Detalhe |
| --- | --- | --- |
| 1 | Trava e recusas | Pega a trava (seção 10). Recusa se há `pronto/`, `aplicando/` ou exclusão de conta em andamento |
| 2 | Espaço | Checagem prévia (seção 11) |
| 3 | Extração direta | Lê o fluxo e grava em `preparando/novo/`, sem copiar o pacote antes. Aplica as validações de nome e de manifesto que já existem. Cada arquivo é gravado com `fsync` |
| 4 | Fim do ZIP | Confere o registro final do ZIP e a quantidade de entradas (seção 6.1) |
| 5 | Banco | Normaliza os status antigos de chamados e roda `validarBancoSQLite`: recusa versão maior, versão 0 e banco corrompido |
| 6 | Migração | Abre o banco do pacote com o Room, no caminho de `preparando/`, para que as migrações rodem ali (pergunta P3) |
| 7 | Banco num arquivo só | `wal_checkpoint(TRUNCATE)`, fecha, exige `-wal` e `-journal` ausentes ou vazios, remove os auxiliares, `fsync` |
| 8 | Preferências do pacote | Remove as impressões digitais de `datastore/meuponto_preferencias_globais.preferences_pb`, como hoje |
| 9 | Pastas e lista | Pacote completo: cria vazia a pasta que não veio. Grava `pacote.lista` e sincroniza arquivos e pastas |
| 10 | Confirmação | Mostra "o app vai reabrir" e espera a mensagem aparecer; só então renomeia para `pronto/`, sincroniza e encerra o processo |

A lista é calculada **depois** dos passos 5 a 8, sobre os bytes finais.

A mensagem vem antes da renomeação de propósito. Hoje a espera de 700 ms (`BackupViewModel.solicitarReinicioAposRestauracao`)
ficaria dentro da janela em que algo gravado seria substituído. Assim a janela cai para o tempo de encerrar o processo.

Os passos 1 a 9 podem ser cancelados. O passo 10 roda em `NonCancellable`. Se a renomeação falhar, o pacote é apagado, o
app continua aberto e a mensagem diz que nada mudou.

### 6.1 Pacote cortado

`ZipInputStream` lê em sequência e não exige o índice do fim. Um arquivo cortado exatamente entre duas entradas termina
sem erro, e as fotos seguintes faltariam em silêncio. Depois da última entrada, o leitor consome o resto do fluxo,
localiza o registro final e compara a quantidade de entradas. No formato ZIP64, em que a quantidade pode vir como
`0xFFFF`, basta a presença do registro. **SUPOSIÇÃO**: o corte em fronteira passa despercebido hoje; o primeiro teste do
leitor prova ou derruba.

### 6.2 A lista do pacote

Arquivo de texto, UTF-8, uma informação por linha:

```
formato=1
tipo=COMPLETO                      (ou SO_BANCO)
app=<versionCode>
aoConcluir=onboarding_concluido    (só no primeiro uso)
aoConcluir=limpar_referencias      (só em SO_BANCO)
aoConcluir=refazer_recalculos      (só em SO_BANCO)
banco=<tamanho>;<sha256>;<user_version>
arquivo=<pasta>/<caminho codificado>;<tamanho>
total=<quantidade de arquivos>
fim=<sha256 das linhas anteriores>
```

| Prova | Não prova |
| --- | --- |
| Que a própria lista está inteira (`fim`) | Que o conteúdo de uma foto está certo, se nome e tamanho batem (resíduo R3) |
| Que o banco é byte a byte o que foi validado e migrado | Que o backup traz os dados que a pessoa esperava |
| Que nenhum arquivo do pacote falta, sobra ou está cortado, enquanto está em `novo/` | |

O leitor do `formato=1` nunca é removido do app: uma aplicação parada pode ser retomada por uma versão mais nova.

## 7. Aplicação na abertura

### 7.1 Onde roda

Em `MeuPontoApplication.attachBaseContext`, logo depois de `super.attachBaseContext(base)`. Hoje a classe não tem esse
método. **Não** em `onCreate`, mesmo antes de `super.onCreate()`: já seria tarde.

| Ordem | O que acontece | Evidência |
| --- | --- | --- |
| 1 | `attachBaseContext` | **Aplicação e decisão do portão** |
| 2 | `ContentProvider`s: `FileProvider`, `InitializationProvider`, `MobileAdsInitProvider`, `MlKitInitProvider`, `FirebaseInitProvider` | Manifesto mesclado de debug (build de 28/12, refazer a leitura no PR 0) |
| 3 | `Application.onCreate`; o `super.onCreate()` gerado pelo Hilt injeta os campos e monta o Room | `MeuPontoApplication.kt`, `di/DatabaseModule.kt` |
| 4 | Migrações de dados, tarefas, assinatura, telas, receptores e serviços | `MeuPontoApplication.onCreate` |

A ordem 1, 2, 3 foi lida em `ActivityThread.handleBindApplication` do SDK 36.

**Por que os provedores importam.** A revisão supôs que as bibliotecas não tocam nos nossos arquivos. Não é verdade:
`firebase-sessions` 3.0.5, que o Crashlytics traz, grava `files/datastore/firebaseSessions/*.data`, dentro de uma das
pastas que trocamos (nomes lidos no AAR). O Glance também guarda o estado dos widgets em `files/datastore`.

**Restrições desse ponto da partida.** Não há Hilt, Timber nem Crashlytics. O código usa só `java.io`/`java.nio`, não
abre SQLite nem DataStore e escreve em `aplicacao.log`. Qualquer exceção é capturada: se nada tinha começado, o app
abre; se havia `pronto/` ou `aplicando/`, vira Parada. Sem pasta de trabalho, o custo é uma consulta ao disco.

**Aparelho reiniciado e ainda não desbloqueado.** `FirebaseMessagingService` e `FirebaseInitProvider` podem iniciar o
processo antes do primeiro desbloqueio, quando os arquivos do app não estão acessíveis. "Não dá para ver" não é "não
existe". Se `UserManager.isUserUnlocked` for falso, o portão fecha com o motivo `AGUARDANDO_DESBLOQUEIO`; a primeira tela
aberta reinicia o processo. SUPOSIÇÃO: na prática o app não recebe esse tipo de mensagem.

### 7.2 Decisão pelo nome da pasta

| Encontrado | Ação | O app abre? |
| --- | --- | --- |
| Nada | Nada | Sim |
| Só `preparando/` | Renomeia para `descartado/`. Se não der, deixa | Sim, estado antigo |
| `pronto/`, tudo confere | Renomeia para `aplicando/` e aplica | Sim, no fim |
| `pronto/`, algo não confere | Renomeia para `descartado/`. **Se a renomeação falhar, Parada** | Sim, estado antigo |
| `aplicando/` | Continua a aplicação | Sim, no fim |
| `aplicado/` ou `descartado/` | Nada; aviso e limpeza ficam para depois | Sim |
| `aplicando/` com `preparando/`, `aplicado/` ou `descartado/` | Continua; as outras são sobra e são apagadas antes da renomeação final | Sim, no fim |
| `pronto/` com `preparando/`, `aplicado/` ou `descartado/` | Trata `pronto/`; as outras são sobra e são apagadas | Conforme `pronto/` |
| `pronto/` e `aplicando/` juntas; ou `pronto/`, `preparando/` ou `descartado/` com `antigo/` dentro | Contradição: Parada, nada é apagado | Não |

O pacote recusado precisa sair do nome `pronto/` antes de o app abrir. Se ficasse, uma falha passageira de leitura o
recusaria hoje e ele seria aceito amanhã, por cima dos pontos registrados no intervalo.

A conferência de `pronto/`: lista inteira; `formato` conhecido; `user_version` não maior que a do app instalado (cobre
app rebaixado); tamanho e SHA-256 do banco, sem auxiliares ao lado; e, em cada pasta, exatamente os arquivos da lista,
com os tamanhos certos.

### 7.3 Um item de cada vez

Ordem: **banco, `comprovantes`, `logos`, `chamados`, `datastore`**. `datastore` por último porque é a pasta em que
bibliotecas escrevem se o app ficar parado. Em `SO_BANCO` só há o banco.

Regra de retomada, igual para todos:

| Está em `novo/`? | No lugar oficial | Já há cópia em `antigo/`? | Ação |
| --- | --- | --- | --- |
| Sim | Nada | Tanto faz | Põe o novo |
| Sim | Algo | Não | Guarda em `antigo/` e põe o novo |
| Sim | Algo | Sim | É coisa recriada: move para `deixado/<item>.<n>` e põe o novo |
| Não | Confere | Tanto faz | Feito |
| Não | Não confere, ou não existe | Tanto faz | Parada, sem apagar nada |

Na terceira linha, o original está em `antigo/` e o do backup em `novo/`. O que apareceu no lugar oficial não é nenhum
dos dois. Sem essa linha, uma pasta recriada durante a parada bloquearia o app para sempre.

**Conferência do que já foi movido.** Banco: tamanho e SHA-256. `comprovantes`, `logos` e `chamados`: todo arquivo da
lista presente com o tamanho certo. `datastore`: a pasta existe e tem os arquivos da lista; o tamanho não conta, porque
uma biblioteca pode ter regravado um deles durante a parada. Arquivo a mais não é falha nas pastas.

**Banco, em detalhe.** Primeiro saem `-wal`, `-shm` e `-journal` para `antigo/banco/`; depois `meuponto.db`; por último
entra o novo. A regra da tabela vale para cada arquivo. O banco antigo foi deixado aberto pelo processo encerrado, então
o `-wal` pode ter dados: ele é guardado junto e os quatro arquivos continuam formando um conjunto válido. Antes de pôr o
novo, exige que nenhum auxiliar exista em `databases/`: um `-wal` órfão encobre o banco restaurado (provado no PR 1 da
spec anterior, em Robolectric).

**Renomeação durável.** Usa `Files.move` com `ATOMIC_MOVE`, que lança o motivo da recusa, em vez de `File.renameTo`, que
só devolve `false`. Depois sincroniza a pasta de destino e a de origem. Não há plano B de copiar e apagar: se o sistema
recusar a renomeação, é Parada.

**Fim.** Confere todos os itens, sincroniza e renomeia `aplicando/` para `aplicado/`.

### 7.4 Por que é idempotente

- Cada passo é uma renomeação atômica. Ela aconteceu ou não.
- A próxima ação sai só do que está no disco, pela tabela acima. Não há registro de progresso a manter em dia.
- Nada é apagado, exceto sobras de outros nomes. Repetir a aplicação do começo dá o mesmo resultado.

### 7.5 Queda em cada passo

"Queda" é processo encerrado, travamento ou falta de energia dentro do modelo.

| Passo em que cai | No disco | Abertura seguinte | Dados que valem |
| --- | --- | --- | --- |
| Preparo, 1 a 9 | `preparando/` parcial | Vira `descartado/`, avisa, limpa | Antigos |
| Confirmação, antes da renomeação | `preparando/` completo | Igual | Antigos |
| Depois de `pronto/`, antes de o processo sair | `pronto/` | Confere e aplica | Novos |
| Conferindo `pronto/` | `pronto/` | Confere de novo | Novos |
| Descartando pacote que não confere | `pronto/` ou `descartado/` | Confere de novo, ou só avisa | Antigos |
| Depois de `aplicando/`, antes do primeiro item | Tudo em `novo/` | Aplica | Novos |
| Entre auxiliares e banco antigo | Parte do banco em `antigo/banco/` | Guarda o resto e põe o novo | Novos |
| Entre guardar um item e pôr o novo | Lugar oficial vazio; cópia nas duas pastas | Põe o novo | Novos |
| Entre um item e outro | Itens anteriores prontos | Confere os prontos e segue | Novos |
| Depois do último item | `aplicando/`, `novo/` sem itens | Confere e renomeia | Novos |
| Depois de `aplicado/` | `aplicado/` com `antigo/` | Abre, avisa, limpa | Novos |
| Apagando `antigo/` | `aplicado/` com parte de `antigo/` | Termina de apagar | Novos |
| Apagando `descartado/` | Parte da pasta | Termina de apagar | Antigos |

Erro no lugar de queda (disco cheio, recusa): até a confirmação, mensagem e estado antigo; na aplicação, Parada, e a
próxima abertura tenta de novo do ponto em que está.

### 7.6 Depois de aplicar

Na `Application.onCreate` normal, com `aplicado/` presente:

1. **Ações da lista**, antes de qualquer tela decidir o caminho: `onboarding_concluido` chama `marcarOnboardingConcluido()`;
   `limpar_referencias` chama `limparReferenciasBackup()`; `refazer_recalculos` está na seção 12. Todas podem ser repetidas. Hoje o primeiro uso grava essa
   preferência logo depois de importar (`OnboardingViewModel.kt:678`), numa pasta que aqui seria substituída. Se falhar,
   registra e tenta na próxima abertura; o app abre.
2. **Abertura do banco** em segundo plano. Deu certo: apaga `aplicado/antigo/` e `aplicado/deixado/` (pergunta P1).
   Deu errado: mantém tudo.
3. **Widgets e relógio:** agenda `WidgetUpdateScheduler.scheduleNow`, cujo worker também envia o estado ao relógio.
4. **Aviso** na primeira tela. Depois de mostrado, e com os passos 1 e 2 concluídos, apaga `aplicado/`.

Limpeza que não termina nunca impede o app de abrir. Ela é repetida nas aberturas seguintes.

## 8. O portão

O estado da partida é um valor do processo, decidido uma vez em `attachBaseContext`: `ABERTO` ou `FECHADO(motivo)`. Não
muda durante a vida do processo; para tentar de novo, o processo reinicia.

### 8.1 Barreira do banco

`DatabaseModule.provideDatabase` passa a usar `.openHelperFactory(...)` com um embrulho de
`FrameworkSQLiteOpenHelperFactory`. Com o portão fechado, `writableDatabase` e `readableDatabase` lançam
`BancoBloqueadoException` na hora, sem tocar no arquivo.

- A barreira fica na **abertura**, não na criação do Room. O Hilt monta o Room ao injetar a `Application` e as telas, mas
  o arquivo só é aberto no primeiro uso. Lançar em `provideDatabase` derrubaria também a tela de parada.
- Ela cobre DAOs, `withTransaction`, `DatabaseCheckpointManager` e `ImpressaoDigitalDadosBackup`, que passam pelo
  `openHelper`.
- `FrameworkSQLiteOpenHelperFactory` é a fábrica que o Room 2.7.0 já usa quando nenhuma é informada (lido no bytecode).
  Em uso normal nada muda.

### 8.2 Processo parado

A barreira do banco não protege `files/datastore`, usado por cerca de dez DataStores sem fábrica comum, nem as pastas
de fotos, que o app recria ao usar. Por isso o processo parado não executa o código normal do app:

| Entrada | Com o portão fechado |
| --- | --- |
| `MeuPontoApplication.onCreate` | Retorna **antes** de `super.onCreate()`: sem injeção, migrações, tarefas ou assinatura (`AssinaturaRepositoryImpl` grava preferências já no `init`) |
| WorkManager (18 workers) | `workManagerConfiguration` entrega uma fábrica cujas tarefas devolvem `Result.retry()`. Nada é perdido nem consumido |
| `LembreteAlarmReceiver`, `ReagendarLembretesReceiver`, os dois de debug | Conferem o portão e retornam, antes de qualquer injeção. O lembrete daquele horário não sai (pergunta P4) |
| `GeofenceBroadcastReceiver` | Enfileira como hoje; o worker espera |
| Receptores dos 8 widgets | Não atualizam: o widget mantém o último desenho |
| `WidgetRegistrarPontoActionCallback` | Não registra; abre o app, que mostra a tela de parada |
| `WearSyncListenerService` | Não registra; responde ao relógio "abra o app no celular", com `precisaAbrirApp = true` |
| `MeuPontoFirebaseMessagingService` | Sem mudança: só mostra notificação |
| `MainActivity`, `WidgetConfigActivity` | O Hilt injeta em `super.onCreate()`, sem como evitar; logo depois, abrem a tela de parada e terminam, sem usar o que foi injetado e sem criar ViewModel |
| `BloqueioActivity` | Só é aberta pela `MainActivity`; não é alcançada |
| `FileProvider` | Sem mudança: pode entregar o arquivo que existir ou falhar |

O que ainda escrever em `files/` (Firebase, por exemplo) é tratado pela terceira linha da tabela 7.3 e pela conferência
tolerante de `datastore`.

**Onde o Hilt injeta** (lido no código gerado de debug). Nos receptores, o plugin põe a injeção no começo de `onReceive`, e
no serviço do relógio ela está em `onCreate`: nos dois casos antes do nosso código. Montar o grafo não é inofensivo, como
mostra `AssinaturaRepositoryImpl`. Por isso os quatro receptores e `WearSyncListenerService` deixam de usar
`@AndroidEntryPoint` e buscam as dependências por `EntryPointAccessors`, só depois de conferir o portão. O projeto já faz
assim em `WidgetRegistrarPontoActionCallback`. Nas duas telas a injeção fica; um teste prova que montar o que elas
recebem não cria arquivo nem abre o banco.

SUPOSIÇÃO: não chamar `super.onCreate()` na `Application` é aceito pelo Android (o método da classe base é vazio e não há
checagem como a das telas). Um teste Robolectric prova.

## 9. Reinício

`reiniciarAplicativoAposRestauracao()` hoje **retorna sem encerrar** quando não acha a tela inicial. Depois de `pronto/`,
isso deixaria o app vivo gravando num estado que será substituído. Esta frente usa uma função própria:

1. pede a abertura da `MainActivity` numa tarefa nova, dentro de `try`;
2. encerra o processo **sempre**, no `finally`, com `exit(0)` e, se ele voltar, `Process.killProcess`.

A função antiga continua servindo à nuvem, sem mudança.

**O que a pessoa vê:** o indicador de andamento de hoje durante o preparo, com o voltar bloqueado; a mensagem "Backup
conferido. O app vai reabrir para concluir a restauração."; a tela de abertura do sistema enquanto a aplicação roda; o
app normal; e o aviso de conclusão. Se o app não reabrir sozinho, nada se perde: a aplicação acontece quando ela o abrir.

## 10. Exclusão mútua

`TravaRestauracao`, `@Singleton`, com um `Mutex`. O processo é único (nenhum `android:process` no manifesto).

| Operação | Regra |
| --- | --- |
| Restauração local × local | A segunda falha na hora, com mensagem |
| Restauração local depois de `pronto/` | Impossível no mesmo processo: a trava só cai com ele |
| Restauração local × nuvem | A trava é pega no **chamador** da nuvem (`BackupViewModel.restaurarDaNuvem`); `SubstituicaoSeguraBanco` e os três repositórios não mudam (pergunta P6). Sem isso, a confirmação local encerraria o processo no meio da troca da nuvem |
| Gerar backup local (tela ou `LocalBackupWorker`) | Espera a trava. Se o processo encerrar, o WorkManager repete a tarefa |
| Backup automático da nuvem | Sem trava. O envio interrompido é repetido pelo WorkManager, como em qualquer encerramento |
| Excluir conta | Falha com mensagem se há preparo em andamento. O preparo recusa se `MarcadorExclusaoConta.existe()` |

**Exclusão de conta.** `LimpezaDadosUsuario.apagarDados()` passa a apagar `no_backup/restauracao_local/` inteira, como
passo essencial. Sem isso, um pacote traria os dados de volta, e `aplicado/antigo/` seria uma cópia deles. Se o app cair
no meio, a retomada que já existe repete a limpeza.

## 11. Espaço em disco

Para um backup de 400 MB, quase todo de fotos já comprimidas:

| Momento | Além do estado atual |
| --- | --- |
| Hoje, no pico | ~1.200 MB (cópia do pacote, extraído, cópia de segurança) |
| Preparo | ~400 MB, mais uma folga do tamanho do banco para a migração |
| Aplicação | ~0: só renomeações |
| Entre aplicar e abrir o banco | ~400 MB (o estado antigo) |
| Depois da limpeza | 0 |

- **Checagem prévia:** com o tamanho do arquivo conhecido, exige livres `1,2 × tamanho + 100 MB`. É estimativa: o banco
  comprime bem e o ZIP não informa o tamanho extraído antes. Tamanho desconhecido: pula esta checagem.
- **Durante a extração:** para se o espaço livre cair abaixo de 50 MB. Protege o aparelho e a aplicação.
- **A garantia real** não é a estimativa: disco cheio no preparo é falha sem mudança.

O espaço vem de `File.usableSpace` da pasta de trabalho. A mensagem informa quanto falta liberar.

## 12. Versão do banco e migrações

- Versão maior que a do app: recusada no preparo, como hoje, e de novo na abertura.
- Versão antiga: migrada **no preparo**, na cópia (recomendação da P3). Falha de migração vira "backup inválido" com o
  estado antigo intacto, em vez de um app que não abre.
- App atualizado entre `pronto/` e a abertura: o banco entra na versão anterior e o Room migra ao abrir, como em qualquer
  atualização. `aplicado/antigo/` ainda existe nesse momento.
- App rebaixado: a conferência de `pronto/` recusa. Em `aplicando/`, um banco de versão maior é Parada; o portão impede
  que `fallbackToDestructiveMigrationOnDowngrade` apague as tabelas.

**Recálculos únicos de dados.** Além das migrações do Room, `MigracaoManager` guarda em `files/datastore/migracoes` quais
recálculos já rodaram. No pacote completo essa pasta vem do backup e combina com o banco dele. Em `SO_BANCO` a pasta do
aparelho é preservada (P4 da spec anterior), e as marcas de "já feito" valeriam para um banco antigo que nunca passou
pelos recálculos. Hoje isso não acontece porque o fluxo apaga a pasta. A ação `refazer_recalculos` desmarca os quatro
recálculos de ponto e a cópia da configuração de notificações, antes de `executarMigracoesPendentes()`. A marca do
apelido fica: refazê-la gravaria o apelido do aparelho por cima do que veio no backup.

SUPOSIÇÃO: o Room 2.7.0 abre um banco por caminho absoluto da API 26 à 36. No SDK 36, `getDatabasePath` aceita caminho
absoluto (lido em `ContextImpl`).

## 13. Resíduos conhecidos

| # | Resíduo | Efeito |
| --- | --- | --- |
| R1 | Pasta de trabalho perdida inteira durante a aplicação | A abertura não percebe. Fora do modelo |
| R2 | Aparelho que não respeita a sincronização de pasta, somado a queda de energia | Um nome pode voltar no tempo. `pronto/` de um pacote já descartado seria aplicado; `aplicando/` depois de o app já ter gravado no banco vira Parada |
| R3 | Foto alterada com o mesmo nome e tamanho | Não é percebida. No banco é, pelo hash |
| R4 | Algo gravado entre `pronto/` e o fim do processo | Substituído pelo backup, como tudo o que veio antes. São instantes |
| R5 | Aplicação que para e nunca consegue continuar | App bloqueado, com tudo preservado. Saída manual é a P2 |
| R6 | App antigo instalado por cima com `aplicando/` no disco | O app antigo não conhece a pasta e abriria estado misto. A Play não rebaixa versão |
| R7 | Backup traz estado de widgets e de bibliotecas em `datastore/` | Já é assim hoje; o worker de widgets redesenha |
| R8 | Primeira abertura do banco falha depois de aplicar | O app falha como falharia hoje, mas `aplicado/antigo/` fica guardado. Muito raro com a P3 recomendada |

## 14. Telas e textos

**Precisam de mockup aprovado antes do código** (skill de design e modelo mostrado ao dono; claro, escuro, 360dp e
fonte 2,0×):

| # | Item | Conteúdo mínimo |
| --- | --- | --- |
| T1 | Tela de restauração parada | O que houve, que nada foi apagado, que não se deve desinstalar nem limpar os dados, "Tentar de novo" e "Enviar diagnóstico" |
| T2 | Aviso de restauração concluída | Data do backup e "Entendi" (P5) |
| T3 | Aviso de restauração não concluída | Dados como estavam, repetir a restauração |
| T4 | Notificação de restauração parada (P4) | Abre a T1 |

**Sem componente novo:** mensagens nos avisos que já existem e bloqueio do voltar com a mesma aparência (P3 antiga).

A T1 é uma `ComponentActivity` sem Hilt, com o tema padrão do app, porque a preferência de tema está em `datastore`. Não
mostra dado da pessoa, então não passa pela tela de bloqueio. "Tentar de novo" reinicia o processo. "Enviar
diagnóstico" compartilha **texto**: motivo, item, nomes de estado, contagens e tamanhos, espaço livre, versões do app e
do Android. Sem nome de arquivo, emprego, conta ou conteúdo.

**Textos.** Frases em `res/values/strings*.xml`, nunca fixas no código. Falhas do preparo usam chaves novas em
`TextoBackupLocal`, com `strings_dom_backup_local.xml`; tela e avisos usam `strings_backup.xml`. Log e diagnóstico
ficam em português dentro de `textoTecnico(...)`. Nenhum `.message` de exceção vai para a tela. Redação proposta:

| Uso | Texto |
| --- | --- |
| Antes de reabrir | Backup conferido. O app vai reabrir para concluir a restauração. |
| Concluída | Backup restaurado. |
| Não concluída | A restauração não foi concluída. Seus dados continuam como estavam. Repita a restauração. |
| Parada, título | A restauração não terminou |
| Parada, texto | O app não conseguiu concluir a restauração do backup. Nada foi apagado. Não desinstale o app nem limpe os dados dele. |
| Sem espaço | Não há espaço para restaurar este backup. Libere cerca de %1$s e tente de novo. Nada foi alterado. |
| Já em andamento | Já existe uma restauração em andamento. |
| Pacote cortado | O arquivo de backup está incompleto. Nada foi alterado. |
| Relógio | Abra o Meu Ponto no celular para concluir a restauração. |

## 15. Medições no aparelho antes de codar

Aparelho do dono tem dados reais. As medições usam um **app de medição à parte**, com pacote próprio, que cria os mesmos
diretórios na área dele e não alcança os dados do Meu Ponto (pergunta P8). Mesmo assim: backup antes,
com o app parado (`adb shell am force-stop <pacote>` e então `adb exec-out run-as <pacote> tar -cf - databases files
no_backup`), conferência de hashes depois
e restauração se algo mudou. Nada é desinstalado, exceto o app de medição.

| # | O que medir | Como | Confirma | Derruba, e o que muda |
| --- | --- | --- | --- | --- |
| M1 | Sincronizar uma pasta | No app de medição, em `no_backup/`, `files/` e `databases/`: `FileChannel.open(pasta, READ).force(true)` e `Os.fsync` | As chamadas não lançam nos três lugares. **Não prova durabilidade**, só que o sistema aceita o pedido | Se só uma funciona, usa-se ela. Se nenhuma, R2 deixa de ser raro: volta ao dono antes de codar |
| M2 | Renomear entre os três lugares | `Os.stat(...).st_dev` de cada um; depois `Files.move(ATOMIC_MOVE)` de pasta com 2.000 arquivos e de arquivo de 50 MB, de `no_backup/` para `files/` e `databases/` e de volta. Não usar `mv` do shell, que copia quando não consegue renomear | Mesmo `st_dev`, nenhuma exceção, tempo de uma pasta grande igual ao de uma pequena | Recusa (`EXDEV`) derruba o desenho: não há plano B de cópia. Volta ao dono |
| M3 | Renomear sobre destino existente | Pasta sobre pasta vazia e sobre pasta com arquivos; arquivo sobre arquivo | Sobre pasta com arquivos lança e nada muda | Só informa os testes: a regra já esvazia o destino antes |
| M4 | Duração da abertura | Estado antigo e novo de 400 MB (2.000 arquivos de 200 KB) e banco de 50 MB: listar, conferir, hash, renomear, sincronizar. 5 repetições, depois de reiniciar o aparelho | Pior caso até 2 s | De 2 a 5 s: aceito, com a T1 e a abertura do sistema cobrindo. Acima de 5 s: a aplicação só roda quando uma tela abre o app; partidas em segundo plano ficam com o portão fechado |
| M5 | Reinício | No app de medição, a sequência da seção 9, 20 vezes, com registro de `pid` e hora | O processo antigo sempre termina; o novo nasce com outro `pid`, sem sobreposição | Se não reabrir, nada muda: aplica na próxima abertura. Se houver sobreposição, volta ao desenho |
| M6 | Ordem da partida | No app de medição, um `ContentProvider` com `initOrder` alto e registro em `attachBaseContext`, provedor e `onCreate` | `attachBaseContext` primeiro | Derruba a seção 7.1 |
| M7 | Bibliotecas em `files/datastore` | Só leitura no app real: `adb shell run-as <pacote> ls -laR files/datastore` antes e depois de forçar parada e abrir | Mostra `firebaseSessions/` e outros arquivos de terceiros | Arquivo inesperado de terceiros em outra das quatro pastas: rever a seção 7.3 |
| M8 | Duração do preparo | Gravar 2.000 arquivos de 200 KB com `fsync` um a um, e sem | Até 60 s com `fsync` | Acima disso: `fsync` por arquivo só no fim, em lote, e medir de novo |

Emulador API 26: repetir M1, M2, M3 e M6, para cobrir a versão mínima.

## 16. Suposições não verificadas

| # | Suposição | Como verificar |
| --- | --- | --- |
| S1 | `no_backup/`, `files/` e `databases/` aceitam renomeação atômica entre si | M2 |
| S2 | Sincronizar pasta é aceito no Android | M1 |
| S3 | `cache/` pode recusar renomeação para `files/` em Android recente | Não é usada; M2 pode registrar |
| S4 | `attachBaseContext` roda antes dos provedores em todas as versões a partir da API 26 (lido só no SDK 36) | M6 no aparelho e no emulador API 26 |
| S5 | A lista de provedores do manifesto de debug vale para release | Ler o manifesto mesclado de release no PR 0 |
| S6 | Room 2.7.0 abre e migra por caminho absoluto | Teste JVM no PR 2; aparelho no PR 4 |
| S7 | `Application.onCreate` pode retornar antes de `super.onCreate()` | Robolectric no PR 3; aparelho |
| S8 | Injetar `MainActivity` e `WidgetConfigActivity` não cria arquivo nem abre o banco | Robolectric no PR 3 |
| S9 | WorkManager aceita a fábrica "tenta depois" e não perde tarefas únicas | A tarefa é testada direto no PR 3 (o projeto não tem `work-testing`); a repetição real, no aparelho |
| S10 | `ZipInputStream` não percebe corte entre entradas | Primeiro teste do PR 2 |
| S11 | `exit(0)` sempre encerra o processo | M5 |
| S12 | O processo quase nunca nasce antes do desbloqueio | Log no aparelho; o caso é tratado mesmo assim |
| S13 | Aplicação de até 2 s não causa ANR em partida por receptor | M4 e um lembrete real no PR 4 |

## 17. Testes

**JVM e Robolectric, com arquivos reais**

- Enumeração completa da tabela 7.3: `novo/` (sim, não) × oficial (ausente, confere, não confere) × `antigo/` (sim, não),
  para cada item e para cada arquivo do banco. As linhas esperadas são escritas à mão, não derivadas do código.
- Enumeração da tabela 7.2: as combinações dos cinco nomes, com e sem `antigo/`.
- Queda simulada **antes e depois de cada operação de arquivo**, no preparo e na aplicação, seguida de nova abertura. O
  resultado é o estado antigo inteiro ou o novo inteiro, por hash.
- Recusa injetada em cada operação: falha explícita; depois, sem a recusa, a abertura seguinte conclui.
- Queda dupla: cair, retomar e cair de novo em cada ponto.
- Pacote: cortado em cada fronteira, manifesto errado, caminho com `..`, versão maior, versão antiga, banco solto.
- Portão: nenhuma entrada da tabela 8.2 abre banco ou cria arquivo em `files/` com o portão fechado.
- Exclusão de conta com cada um dos cinco nomes presente.

**Só o aparelho prova**

- As medições M1 a M8.
- Restauração completa real, com `adb shell am force-stop` durante o preparo e durante a aplicação.
- Partida por lembrete com `pronto/` no disco.
- T1 a 360dp com fonte 2,0×, TalkBack, widget e relógio com o app parado.

Queda de energia não é testada em aparelho; fica coberta pela ordem das operações, M1 e R2.

## 18. Critérios de aceite

1. Em nenhum ponto de queda ou recusa simulada o app abre com estado misto ou banco vazio.
2. Falha antes de `pronto/`: o app continua em uso, sem reiniciar, com os hashes do banco e das pastas iguais.
3. Depois de `pronto/`, o app conclui sozinho e avisa, mesmo que a primeira partida seja em segundo plano.
4. "Restaurado" nunca aparece sem a conferência da seção 7.3.
5. Com aplicação parada, nada é apagado e todas as entradas da tabela 8.2 se comportam como descrito.
6. Excluir a conta não deixa `no_backup/restauracao_local/`.
7. `SubstituicaoSeguraBancoTest` passa sem edição e `SubstituicaoSeguraBanco.kt` não muda.
8. Suíte completa com 0 falhas; teste no aparelho com backup antes, restauração depois e hashes conferidos.
9. Revisão adversária do Codex, com a seção 4 em mãos, sem achado alto dentro do modelo.

## 19. Perguntas em aberto para o dono

A opção recomendada vem primeiro. O desenho e o plano supõem as recomendadas.

**P1. Por quanto tempo guardar o estado antigo depois de restaurar?**

- **Até o banco novo abrir com sucesso (Recomendada).** Protege de um backup que não abre. Ocupa o espaço (até ~400 MB)
  por segundos ou minutos.
- **Apagar logo após aplicar.** Libera antes, mas não sobra cópia se o banco falhar ao abrir.
- **Guardar por dias, com botão "voltar atrás".** Dá arrependimento à pessoa. Ocupa o espaço por dias, é função nova,
  com tela própria e mais um PR, e descarta o que foi registrado depois da restauração.

**P2. O que a tela de restauração parada oferece?**

- **"Tentar de novo" e "Enviar diagnóstico" (Recomendada).** Não apaga nada e resolve recusa passageira. Se nunca
  resolver, a pessoa depende do suporte.
- **Também "Voltar ao estado antigo", manual.** Dá saída sozinha à pessoa, mas traz de volta parte do desfazer que não
  fechou em seis rodadas. Seria um PR a mais, só desse botão.

**P3. Quando migrar o banco de um backup antigo?**

- **No preparo, na cópia (Recomendada).** Se a migração falhar, nada mudou e o app continua. O preparo demora um pouco
  mais.
- **Na primeira abertura, como hoje.** Menos código, mas a falha só aparece depois da troca e o app não abre. O estado
  antigo estaria guardado, sem botão para voltar.

**P4. Se a restauração parar com o app fechado, avisar por notificação?**

- **Sim, uma notificação (Recomendada).** Enquanto estiver parada, lembretes e registro pelo relógio não funcionam; sem
  aviso, a pessoa pode perder a marcação do ponto. Precisa de mockup e respeita a permissão de notificações.
- **Não, só a tela ao abrir.** Menos código. A pessoa só descobre quando abrir o app.

**P5. Como avisar que a restauração terminou?**

- **Diálogo curto com "Entendi" (Recomendada).** A pessoa vê mesmo que a restauração tenha terminado horas antes, e fecha
  quando quiser.
- **Mensagem rápida no rodapé.** Menos intrusiva, mas some sozinha e pode não ser vista.

**P6. Impedir também restauração local e da nuvem ao mesmo tempo?**

- **Sim, com a trava só no botão que inicia a da nuvem (Recomendada).** O código que troca o banco da nuvem não muda. Sem
  a trava, a local pode encerrar o app no meio da troca da nuvem.
- **Não, só entre locais.** Respeita ao pé da letra "a nuvem não muda", mas deixa esse risco, raro, até a C-132.

**P7. Bloquear o voltar durante a restauração da nuvem, que você já tinha aprovado, entra aqui?**

- **Fica para a C-132 (Recomendada).** Segue a decisão de hoje de não mexer na nuvem nesta frente. A nuvem já continua
  mesmo se a pessoa sair da tela.
- **Entra no último PR desta frente.** Resolve antes, mas exige testar os três provedores no aparelho.

**P8. Onde fazer as medições?**

- **Num app de medição à parte, no seu aparelho (Recomendada).** Mede o aparelho real sem alcançar os dados do Meu
  Ponto. É instalado e removido no mesmo dia.
- **Só no emulador.** Não toca no seu aparelho, mas não prova o armazenamento de um aparelho real.
- **Dentro do próprio Meu Ponto.** Mais fiel, porém roda código de teste sobre a instalação com dados reais.
