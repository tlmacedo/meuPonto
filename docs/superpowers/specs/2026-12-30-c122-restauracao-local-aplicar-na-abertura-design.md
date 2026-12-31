# Restauração local segura: preparar com o app aberto, aplicar na abertura (C-122)

Data: 2026-12-30, revisão 2. Status: **em revisão**. Decisões do dono incorporadas (seção 2); revisão adversária do Codex,
rodada 1, incorporada (seção 20). Nenhum código antes da aprovação e das medições (seção 15).
Base de código: `master` em `3efdd2f2`, banco Room na versão 80, `minSdk` 26, `targetSdk` 36.
Substitui `2026-12-29-c122-restauracao-local-segura-design.md` (desenho com guarda, diário e desfazer). A comparação
entre alternativas está em `2026-12-30-c122-revisao-de-desenho.md`, hoje só na branch `feat/c122-pr2-pecas-troca-segura`.
Plano: `docs/superpowers/plans/2026-12-30-c122-restauracao-local-aplicar-na-abertura.md`.

Caminhos de código são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`. Tudo foi conferido por leitura; nada
foi compilado, testado ou medido. O que não foi verificado está marcado **SUPOSIÇÃO** e listado na seção 16.

**Vocabulário.** *Restauração local*: a da lista de backups do aparelho, a de um arquivo escolhido ("Importar") e a do
primeiro uso. *Estado antigo*: banco e pastas de antes. *Pacote*: o backup extraído e conferido. *Itens*: o banco e as
quatro pastas `comprovantes`, `logos`, `chamados` e `datastore`. *Auxiliares*: `-wal`, `-journal` e `-shm`.
*Lugar oficial*: onde o app lê o item no uso normal. *Parada*: a aplicação não pôde continuar e o app não abre os dados.

## 1. Resumo

1. Com o app aberto, o backup é extraído, migrado e conferido numa pasta ao lado. Nada oficial é tocado e o banco em uso
   não é fechado.
2. Uma renomeação, `preparando/` para `pronto/`, é o ponto de decisão. Logo depois o processo termina.
3. Na abertura seguinte, antes de qualquer leitura, o app guarda cada item antigo e põe o novo no lugar.
4. Ainda antes de liberar o app, abre o banco novo e confere. **Só então** o portão abre e o estado antigo é apagado.
5. Se cair no meio, a abertura seguinte continua do ponto em que está. Não há desfazer automático nem diário regravado.
6. Se não conseguir continuar, o app não abre os dados, não apaga nada, notifica e mostra a tela de restauração parada,
   com três ações: tentar de novo, enviar diagnóstico e voltar ao estado antigo.

## 2. Decisões do dono

Todas de 30/12/2026, pela ferramenta de perguntas.

| # | Decisão |
| --- | --- |
| 1 | Desenho D: preparar com o app aberto e aplicar na abertura, só para a frente |
| 2 | Depois do ponto de pronto, o app conclui e avisa, em vez de desfazer e avisar |
| 3 | O modelo de falhas da seção 4 vale como norma |
| 4 | Continuam: portão na fábrica do banco, exclusão mútua, nunca perder dado, mockup aprovado antes de tela nova |
| 5 | A restauração da nuvem (`SubstituicaoSeguraBanco`) não muda aqui; o endurecimento dela é a C-132 |
| 6 | O PR #320 é fechado sem mesclar quando esta spec for aprovada |
| 7 | Nenhum código antes da aprovação e das medições |
| P1 | O estado antigo fica guardado **até o banco novo abrir e passar na conferência**; aí é apagado |
| P2 | A tela de parada oferece **"Tentar de novo", "Enviar diagnóstico" e "Voltar ao estado antigo"**. O voltar é manual e só aparece enquanto `antigo/` existir (seção 7.7) |
| P3 | A migração do banco do pacote roda **no preparo, na cópia**, com o app aberto. Se falhar, a restauração é recusada antes do ponto sem volta (seções 6 e 12) |
| P4 | Se a aplicação parar com o app fechado, o app **notifica**; o toque abre a tela de parada (seção 8.5) |
| P5 | O aviso de conclusão é um **diálogo curto com "Entendi"**, com mockup aprovado antes do código |
| P6 | **Trava mínima com a nuvem**: com uma restauração local em preparo ou pronta, o botão de restaurar da nuvem fica indisponível, com explicação, e vice-versa. O código da restauração da nuvem não muda (seção 10) |
| P7 | Bloquear o voltar na restauração da nuvem vai para a **C-132**. Não entra nesta frente |
| P8 | Medições **no emulador já e no aparelho do dono depois**, com app de medição à parte, de pacote próprio (seção 15) |

Da spec anterior continuam: bloquear o voltar durante a restauração **local**, sem mudar o visual, e pacote só com o banco
preserva as quatro pastas.

## 3. Objetivos e não objetivos

**Objetivos**

1. Falha ou queda antes de `pronto/`: estado antigo inteiro, e o app continua funcionando.
2. Queda depois de `pronto/`: a abertura conclui e avisa.
3. O app nunca abre com aplicação pendente ou parada. Nunca nasce um banco vazio no lugar do banco da pessoa.
4. "Restaurado" só é dito depois de o estado novo ter sido conferido no lugar oficial **e de o banco novo ter aberto**.
5. O estado antigo só é apagado depois disso.
6. De toda Parada prevista no modelo há uma saída que não depende do suporte: tentar de novo ou voltar.

**Não objetivos**

- Mudar a restauração da nuvem (C-132) ou o formato do backup (`backup_type=meuponto_full_zip`, `version=1`).
- Mudar o esquema do banco. Não há migração nova.
- "Voltar atrás" depois de uma restauração que deu certo. O voltar da P2 só existe durante a Parada.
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
  preparando/ | pronto/ | aplicando/ | conferindo/ | aplicado/ | voltando/ | descartado/     <- o nome é o estado
    pacote.lista            lista do pacote; escrita uma vez, nunca regravada
    novo/
      banco/meuponto.db     um arquivo só, sem auxiliares
      comprovantes/ logos/ chamados/ datastore/
    antigo/                 criada vazia no preparo, com antigo/banco/
      banco/meuponto.db (e -wal, -journal, -shm, se existirem)
      comprovantes/ logos/ chamados/ datastore/
    deixado/                criada vazia no preparo; só recebe o que reapareceu no lugar oficial (seção 7.3)
    acoes_feitas            só em aplicado/ (seção 7.6)
    aviso_visto             só em aplicado/ e descartado/ (seção 7.6)
  partidas_sem_fim          disjuntor contra queda repetida na abertura (seção 7.8)
  aviso_parada              hora da última notificação (seção 8.5)
  aplicacao.log             texto para diagnóstico; nenhuma decisão lê este arquivo
```

`antigo/` e `deixado/` nascem no preparo para que a aplicação não precise criar pasta: na abertura só há renomeações.

| Lugar | O que fica | Por quê |
| --- | --- | --- |
| `databases/` | `meuponto.db` e auxiliares | Não muda. Continua o caminho do Room, do backup por adb e do `tools/db_manage.sh` |
| `files/` | As quatro pastas | Não muda. O `FileProvider` e cerca de 75 usos de caminho continuam valendo |
| `no_backup/` | A pasta de trabalho | O sistema não a esvazia, como faz com `cacheDir`; não vai para o backup do Android; o projeto já guarda ali `MarcadorExclusaoConta`, e o WorkManager, o banco dele |
| `cache/` | Nada desta frente | O sistema pode esvaziá-la. SUPOSIÇÃO: em Android recente, renomear de `cache/` para `files/` também pode ser recusado por cota de projeto |

**Significado dos nomes**

| Nome | Significa | Quem cria | O app abre? |
| --- | --- | --- | --- |
| `preparando/` | Extraindo, migrando e conferindo. Nada oficial foi tocado | Preparo | Sim |
| `pronto/` | Pacote inteiro, conferido e gravado. Nada oficial foi tocado | Renomeação de `preparando/` | Não |
| `aplicando/` | A troca pode ter começado. **Ninguém abriu o banco novo** | Renomeação de `pronto/`, na abertura | Não |
| `conferindo/` | Tudo no lugar, conferido byte a byte. O banco novo **pode ter sido aberto e migrado** | Renomeação de `aplicando/` | Não |
| `aplicado/` | O banco novo abriu e passou. Falta apagar o antigo, avisar e limpar | Renomeação de `conferindo/` | Sim |
| `voltando/` | A pessoa pediu o estado antigo. A volta pode ter começado | Renomeação de `aplicando/` ou `conferindo/`, pelo botão | Não |
| `descartado/` | O pacote não foi usado; o estado antigo vale. Falta avisar e limpar | Renomeação de `preparando/`, `pronto/` ou `voltando/` | Sim |

`pronto/`, `aplicando/`, `conferindo/` e `voltando/` são os **estados ativos**: enquanto um deles existir, o portão fica
fechado, a não ser que a própria abertura o leve a `aplicado/` ou `descartado/`.

**Por que `conferindo/` existe.** Antes de o banco novo abrir, ele é provado por hash e um auxiliar ao lado dele é
defeito. Depois de abrir, os bytes mudam (migração, tabela de controle do Room) e um `-wal` ao lado é dele e tem dados.
As duas regras são opostas; o nome da pasta diz qual vale.

`aplicado/` e `descartado/` ficam, já sem `novo/` e `antigo/`, até o aviso ser visto. A aplicação pode acontecer numa
partida em segundo plano (lembrete, tarefa), sem ninguém olhando.

**Invariantes**

- `antigo/` com conteúdo só pode ser apagada dentro de `aplicado/`.
- No máximo um estado ativo existe por vez.
- Um preparo novo exige que não exista estado ativo, e apaga antes `preparando/`, `aplicado/` e `descartado/`. Se não
  conseguir apagar, falha sem começar. Ele só roda com o app aberto, ou seja, depois de o banco ter aberto.
- O `meuponto.db` **antigo** nunca fica no lugar oficial sem os auxiliares dele: é o primeiro a sair e, na volta, o último
  a chegar.
- Enquanto `novo/banco/meuponto.db` existir, tudo em `databases/meuponto.db*` é antigo. Quando ele não existir ali, o que
  está em `databases/` é novo. É essa única pergunta que separa os dois lados, na ida e na volta.

## 6. Preparo, com o app aberto

O banco em uso **não é fechado**. Cancelar ou falhar em qualquer passo até o 9 apaga `preparando/` e nada mudou.

| # | Passo | Detalhe |
| --- | --- | --- |
| 1 | Trava e recusas | Pega a trava (seção 10). Recusa se há estado ativo ou exclusão de conta em andamento. Cria `preparando/` com `novo/`, `antigo/banco/` e `deixado/` |
| 2 | Espaço | Checagem prévia (seção 11) |
| 3 | Extração direta | Lê o fluxo e grava em `preparando/novo/`, sem copiar o pacote antes. Aplica as validações de nome e de manifesto que já existem. Cada arquivo é gravado com `fsync` |
| 4 | Fim do ZIP | Confere o registro final do ZIP e a quantidade de entradas (seção 6.1) |
| 5 | Banco | Normaliza os status antigos de chamados e roda `validarBancoSQLite`: recusa versão maior, versão 0 e banco corrompido |
| 6 | Migração (P3) | Abre o banco do pacote com o Room, no caminho de `preparando/`, com a **abertura conservadora** (seção 7.4). As migrações rodam ali, na cópia. Falha: "backup inválido", nada mudou |
| 7 | Banco num arquivo só | `quick_check`, `wal_checkpoint(TRUNCATE)`, fecha, exige `-wal` e `-journal` ausentes ou vazios, remove os auxiliares, `fsync` |
| 8 | Preferências do pacote | Remove as impressões digitais de `datastore/meuponto_preferencias_globais.preferences_pb`, como hoje |
| 9 | Pastas e lista | Pacote completo: cria vazia a pasta que não veio. Grava `pacote.lista` e sincroniza arquivos e pastas |
| 10 | Confirmação | Mostra "o app vai reabrir" e espera a mensagem aparecer; só então renomeia para `pronto/`, sincroniza e encerra o processo |

A lista é calculada **depois** dos passos 5 a 8, sobre os bytes finais. O passo 6 roda mesmo quando a versão já é a atual:
o Room confere a identidade do esquema ao abrir, e um banco que ele recusaria é descoberto aqui.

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
criadoEm=<data do backup>          (se o manifesto ou o arquivo informar; só para o aviso)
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

### 7.1 Onde roda e em que ordem

Em `MeuPontoApplication.attachBaseContext`, logo depois de `super.attachBaseContext(base)`. Hoje a classe não tem esse
método. **Não** em `onCreate`, mesmo antes de `super.onCreate()`: já seria tarde.

| Ordem | O que acontece | Evidência |
| --- | --- | --- |
| 1 | `attachBaseContext`: aplica, abre e confere o banco novo, **decide o portão** | Esta spec |
| 2 | `ContentProvider`s: `FileProvider`, `InitializationProvider`, `MobileAdsInitProvider`, `MlKitInitProvider`, `FirebaseInitProvider` | Manifesto mesclado de debug (build de 28/12, refazer a leitura no PR 0) |
| 3 | `Application.onCreate`; o `super.onCreate()` gerado pelo Hilt injeta os campos e monta o Room | `MeuPontoApplication.kt`, `di/DatabaseModule.kt` |
| 4 | Migrações de dados, tarefas, assinatura, telas, receptores e serviços | `MeuPontoApplication.onCreate` |

A ordem 1, 2, 3 foi lida em `ActivityThread.handleBindApplication` do SDK 36.

**Por que os provedores importam.** A revisão de desenho supôs que as bibliotecas não tocam nos nossos arquivos. Não é
verdade: `firebase-sessions` 3.0.5, que o Crashlytics traz, grava `files/datastore/firebaseSessions/*.data`, dentro de uma
das pastas que trocamos (nomes lidos no AAR). O Glance também guarda o estado dos widgets em `files/datastore`.

**Restrições desse ponto da partida.**

- Não há Hilt, Timber nem Crashlytics. Registro só em `aplicacao.log`.
- A parte que move arquivos usa só `java.io`/`java.nio`. SQLite só é aberto na conferência (seção 7.4), com `conferindo/`
  no disco.
- `getApplicationContext()` devolve nulo aqui: a `Application` ainda não foi publicada (`ContextImpl`, SDK 36). Todo código
  desta fase recebe o `base` e não pede o contexto da aplicação. O `Room.databaseBuilder` 2.7.0 não o pede (bytecode).
- Exceção é sempre capturada. Sem estado ativo, o app abre; com estado ativo, vira Parada.
- Pasta de trabalho que existe mas não pode ser listada fecha o portão: "não dá para ver" não é "não existe".
- Sem pasta de trabalho, o custo é uma consulta ao disco.

**Aparelho reiniciado e ainda não desbloqueado.** `FirebaseMessagingService` e `FirebaseInitProvider` podem iniciar o
processo antes do primeiro desbloqueio, quando os arquivos do app não estão acessíveis. Se `UserManager.isUserUnlocked` for
falso, o portão fecha com o motivo `AGUARDANDO_DESBLOQUEIO`, sem notificar; a primeira tela aberta reinicia o processo.
SUPOSIÇÃO: na prática o app não recebe esse tipo de mensagem.

### 7.2 Decisão pelo nome da pasta

| Encontrado | Ação | O app abre? |
| --- | --- | --- |
| Nada | Nada | Sim |
| Só `preparando/` | Renomeia para `descartado/`. Se não der, deixa | Sim, estado antigo |
| `pronto/`, tudo confere | Renomeia para `aplicando/` e aplica | Sim, no fim |
| `pronto/`, algo não confere | Renomeia para `descartado/`. **Se a renomeação falhar, Parada** | Sim, estado antigo |
| `aplicando/` | Continua a aplicação (seção 7.3) | Sim, no fim |
| `conferindo/` | Abre e confere o banco novo (seção 7.4) | Sim, se passar |
| `voltando/` | Continua a volta (seção 7.7) | Sim, estado antigo, no fim |
| `aplicado/` ou `descartado/` | Nada; aviso e limpeza ficam para depois | Sim |
| Um estado ativo com `preparando/`, `aplicado/` ou `descartado/` | Trata o ativo; as outras são sobra e são apagadas antes da renomeação que usaria o nome delas | Conforme o ativo |
| Dois estados ativos; ou `pronto/`, `preparando/` ou `descartado/` com algo dentro de `antigo/` | Contradição: Parada, nada é apagado | Não |

O pacote recusado precisa sair do nome `pronto/` antes de o app abrir. Se ficasse, uma falha passageira de leitura o
recusaria hoje e ele seria aceito amanhã, por cima dos pontos registrados no intervalo.

A conferência de `pronto/`: lista inteira; `formato` conhecido; `user_version` da lista não maior que a do app instalado
(cobre app rebaixado; versão **menor** é aceita, seção 12); tamanho e SHA-256 do banco, sem auxiliares ao lado; e, em cada
pasta, exatamente os arquivos da lista, com os tamanhos certos.

### 7.3 A troca, um item de cada vez

Ordem: **banco, `comprovantes`, `logos`, `chamados`, `datastore`**. `datastore` por último porque é a pasta em que
bibliotecas escrevem se o app ficar parado. Em `SO_BANCO` só há o banco.

#### Banco: uma operação só, em etapas

O banco antigo são até quatro arquivos e não há como movê-los numa renomeação só. Renomear a pasta `databases/` inteira
levaria junto bancos de bibliotecas; incorporar o `-wal` antes exigiria abrir um banco que pode ser justamente o que está
danificado. Por isso o conjunto é tratado como **uma operação com etapas**, e a etapa é deduzida do disco.

Três perguntas bastam: `meuponto.db` está em `novo/banco/` (N)? No lugar oficial (L)? Em `antigo/banco/` (A)?

| N | L | A | Etapa | Ação |
| --- | --- | --- | --- | --- |
| Sim | Sim | Não | **B0, intacto** | Move `meuponto.db` para `antigo/banco/` |
| Sim | Não | Sim, com auxiliar em L | **B1, saindo** | O auxiliar é do banco antigo e era esperado: move o próximo |
| Sim | Não | Sim, sem auxiliar em L | **B2, vazio** | Confirma que nenhum auxiliar existe em `databases/` e põe o novo |
| Sim | Não | Não | Não havia banco antigo | Move auxiliares órfãos, se houver, e põe o novo |
| Sim | Sim | Sim | Alguém criou um banco com o portão fechado | Parada `BANCO_RECRIADO`; nada é movido |
| Não | Sim, confere por hash, sem auxiliares | Tanto faz | **B3, trocado** | Feito |
| Não | Sim, não confere ou tem auxiliar | Tanto faz | Não previsto | Parada |
| Não | Não | Tanto faz | Não previsto | Parada |

O mesmo auxiliar em L e em A ao mesmo tempo também é `BANCO_RECRIADO`. Auxiliar em A com o `meuponto.db` antigo ainda em L
não é produzido por esta ordem: Parada.

**Ordem das renomeações, e por quê**

1. `meuponto.db`, do lugar oficial para `antigo/banco/`
2. `-wal`
3. `-journal`
4. `-shm`
5. `novo/banco/meuponto.db`, para o lugar oficial

- **O principal sai primeiro.** Se os auxiliares saíssem antes, haveria um intervalo com o `meuponto.db` antigo sozinho no
  lugar oficial. O SQLite abre um banco sem o `-wal` dele sem reclamar: as transações que só estavam no `-wal` somem em
  silêncio, e, se algo for gravado, o `-wal` guardado deixa de combinar com o arquivo. Com o principal fora, o pior caso é
  não haver banco no lugar, um erro visível. O portão impede as duas aberturas; a ordem é a segunda defesa, para o que
  não passa pelo portão (um app antigo instalado por cima, uma ferramenta via adb).
- **`-wal` e `-journal` antes de `-shm`** porque têm dados; o `-shm` é índice e o SQLite o refaz.
- **O novo entra por último, e só com o lugar limpo.** Um `-wal` órfão ao lado do banco novo o encobre (provado no PR 1
  da spec anterior, em Robolectric).

**Queda depois de cada renomeação do banco**

| Queda depois de | `databases/` | `antigo/banco/` | `novo/banco/` | Etapa lida | Próxima abertura |
| --- | --- | --- | --- | --- | --- |
| Nenhuma | db, wal, journal, shm (antigos) | vazia | db | B0 | Move `meuponto.db` |
| 1, `meuponto.db` | wal, journal, shm | db | db | B1 | Move `-wal` |
| 2, `-wal` | journal, shm | db, wal | db | B1 | Move `-journal` |
| 3, `-journal` | shm | db, wal, journal | db | B1 | Move `-shm` |
| 4, `-shm` | vazia | db, wal, journal, shm | db | B2 | Põe o novo |
| 5, o novo | db **novo** | db, wal, journal, shm | vazia | B3 | Segue para as pastas |

Auxiliar que não existia é pulado; a etapa continua a mesma. Depois da 4, o conjunto antigo está inteiro numa pasta só e
abre dali com os dados do `-wal`.

#### As quatro pastas, inclusive `datastore`

Cada pasta é uma renomeação para sair e uma para entrar. Não há etapa por arquivo: os arquivos do DataStore nunca se
separam, e nenhum DataStore está aberto nesse ponto da partida.

| Em `novo/`? | No lugar oficial | Em `antigo/`? | Etapa | Ação |
| --- | --- | --- | --- | --- |
| Sim | Algo | Não | **P0, intacta** | Guarda em `antigo/` |
| Sim | Nada | Sim | **P1, guardada** | Põe a nova |
| Sim | Nada | Não | Não existia | Põe a nova |
| Sim | Algo | Sim | Recriada durante uma parada | Move para `deixado/<item>.<n>` e põe a nova |
| Não | Confere | Tanto faz | **P2, trocada** | Feito |
| Não | Não confere, ou não existe | Tanto faz | Não previsto | Parada, sem apagar nada |

| Queda depois de | Lugar oficial | `antigo/` | `novo/` | Próxima abertura |
| --- | --- | --- | --- | --- |
| Nenhuma | antiga | — | nova | P0: guarda |
| Guardar | — | antiga | nova | P1: põe a nova |
| Guardar, seguida de Parada em que uma biblioteca recria a pasta | recriada | antiga | nova | Recriada vai para `deixado/`; põe a nova |
| Mover a recriada para `deixado/` | — | antiga | nova | P1: põe a nova |
| Pôr a nova | nova | antiga | — | P2: feito |

A quarta linha da tabela de etapas é o que impede que uma pasta recriada bloqueie o app para sempre. O caso é real em
`datastore`: num processo parado, o Firebase e o Glance ainda escrevem ali. Se a pasta antiga **não existia** e uma
biblioteca a criou durante a parada, ela é lida como P0 e vai para `antigo/`: nada se perde.

**Conferência do que já foi movido.** Banco: tamanho e SHA-256. `comprovantes`, `logos` e `chamados`: todo arquivo da
lista presente com o tamanho certo. `datastore`: a pasta existe e tem os arquivos da lista; o tamanho não conta, porque
uma biblioteca pode ter regravado um deles durante a parada. Arquivo a mais não é falha nas pastas.

**Renomeação durável.** Usa `Files.move` com `ATOMIC_MOVE`, que lança o motivo da recusa, em vez de `File.renameTo`, que
só devolve `false`. Depois sincroniza a pasta de destino e a de origem, antes da próxima renomeação. Não há plano B de
copiar e apagar: se o sistema recusar a renomeação, é Parada.

**Fim da troca.** Confere todos os itens, sincroniza e renomeia `aplicando/` para `conferindo/`.

### 7.4 Conferência do banco novo, antes de o portão abrir

Ainda em `attachBaseContext`, com `conferindo/` no disco e o portão fechado:

1. `databases/meuponto.db` existe e começa com o cabeçalho do SQLite. Sem isso, Parada: abrir criaria um banco vazio.
2. Abre pelo Room, no caminho oficial, com a **abertura conservadora**. Se a versão for menor que a do app, migra aqui.
3. `PRAGMA quick_check(1)` devolve `ok`, `user_version` é a do app e uma leitura de `empregos` responde.
4. `wal_checkpoint(TRUNCATE)` e fecha. O checkpoint não concluído não é falha: o `-wal` é do banco novo e fica com ele.
5. Renomeia `conferindo/` para `aplicado/`. **Só aqui o portão abre.** Se a renomeação falhar, Parada.

O Room do Hilt é criado depois, em `onCreate`, como sempre. As duas instâncias nunca existem ao mesmo tempo.

**Abertura conservadora.** Usada aqui e no preparo. É o mesmo `MeuPontoDatabase` com as mesmas `MIGRATIONS`, montado por
uma função comum a `DatabaseModule`, com três diferenças:

| Diferença | Por quê |
| --- | --- |
| Sem `fallbackToDestructiveMigrationOnDowngrade` | Versão maior vira erro, não tabelas apagadas |
| `onCorruption` não apaga | O padrão do `SupportSQLiteOpenHelper.Callback` **apaga o arquivo do banco** quando o SQLite acusa corrupção, e o Room não o substitui (bytecode de `sqlite` 2.5.0 e `room-runtime` 2.7.0). Na abertura seguinte nasceria um banco vazio, que passaria na conferência, e o estado antigo seria apagado |
| `onCreate` lança | Só é chamado para banco sem versão. Aqui isso nunca é legítimo |

As duas últimas são um embrulho do `Callback`, na fábrica do `openHelper`.

**Queda durante a conferência**

| Queda | No disco | Próxima abertura |
| --- | --- | --- |
| Antes de abrir | `conferindo/`, banco igual ao da lista | Confere do começo |
| No meio de uma migração | Banco na versão anterior, com `-wal` ou `-journal` | O SQLite recupera a transação ao abrir; migra de novo |
| Depois de migrar, antes de fechar | Banco na versão do app, talvez com `-wal` | Abre e confere |
| Depois de fechar, antes da renomeação | Banco pronto | Abre e confere |
| Depois da renomeação | `aplicado/` com `antigo/` | Portão abre; apaga o antigo |

Em `conferindo/` o hash da lista **não** é usado e um auxiliar ao lado do banco é normal.

Falha em qualquer passo (não abre, não migra, `quick_check` ruim, disco cheio) é Parada, com `antigo/` inteira. Falha
passageira se resolve com "Tentar de novo"; falha definitiva, com "Voltar ao estado antigo".

### 7.5 Queda em cada passo, do começo ao fim

"Queda" é processo encerrado, travamento ou falta de energia dentro do modelo.

| Passo em que cai | No disco | Abertura seguinte | Dados que valem |
| --- | --- | --- | --- |
| Preparo, 1 a 9 | `preparando/` parcial | Vira `descartado/`, avisa, limpa | Antigos |
| Confirmação, antes da renomeação | `preparando/` completo | Igual | Antigos |
| Depois de `pronto/`, antes de o processo sair | `pronto/` | Confere e aplica | Novos |
| Conferindo `pronto/` | `pronto/` | Confere de novo | Novos |
| Descartando pacote que não confere | `pronto/` ou `descartado/` | Confere de novo, ou só avisa | Antigos |
| Depois de `aplicando/`, antes do primeiro item | Tudo em `novo/` | Aplica | Novos |
| Entre as renomeações do banco | Etapas B0 a B3 | Tabela do banco, 7.3 | Novos |
| Entre as renomeações de uma pasta | Etapas P0 a P2 | Tabela das pastas, 7.3 | Novos |
| Entre um item e outro | Itens anteriores trocados | Confere os trocados e segue | Novos |
| Depois do último item | `aplicando/`, `novo/` sem itens | Confere e renomeia para `conferindo/` | Novos |
| Abrindo, migrando ou conferindo o banco novo | `conferindo/` | Tabela da 7.4 | Novos |
| Depois de `aplicado/` | `aplicado/` com `antigo/` | Abre, limpa, avisa | Novos |
| Apagando `antigo/` | `aplicado/` com parte de `antigo/` | Termina de apagar | Novos |
| Nas ações da lista | `aplicado/` sem `acoes_feitas` | Repete as ações | Novos |
| Depois do "Entendi" | `aplicado/` ou `descartado/` com `aviso_visto`, ou vazia | Termina de apagar, sem avisar de novo | Os do estado |
| Pedido de voltar, antes da renomeação | `aplicando/` ou `conferindo/` | Continua a aplicação, como se o botão não tivesse sido tocado | Novos |
| Durante a volta | `voltando/` | Tabela da 7.7 | Antigos |
| Depois da volta | `descartado/` | Abre, avisa, limpa | Antigos |

Erro no lugar de queda (disco cheio, recusa): até a confirmação, mensagem e estado antigo; dali em diante, Parada, e a
próxima abertura tenta de novo do ponto em que está.

**Por que é idempotente.** Cada passo de arquivo é uma renomeação atômica: aconteceu ou não. A próxima ação sai só do que
está no disco, pelas tabelas acima. Nada é apagado antes de `aplicado/` ou `descartado/`, exceto sobras de outros nomes.

### 7.6 Depois que o portão abre

Com `aplicado/` ou `descartado/` presente, na `Application.onCreate` normal, depois de `super.onCreate()`, numa única
corrotina e nesta ordem:

1. **Estado antigo:** em `aplicado/`, apaga `antigo/`, `deixado/` e `novo/`. O banco novo já abriu e passou (P1). Em
   `descartado/`, `novo/` e `deixado/` só são apagadas depois de o banco em uso responder a uma leitura.
2. **Ações da lista**, só em `aplicado/` e sem `acoes_feitas`: `onboarding_concluido` chama `marcarOnboardingConcluido()`;
   `limpar_referencias` chama `limparReferenciasBackup()`; `refazer_recalculos` está na seção 12. Todas podem ser
   repetidas. Com todas feitas, cria `acoes_feitas`: sem ele, cada partida até o "Entendi" refaria os recálculos.
3. `executarMigracoesPendentes()`, que hoje é disparada à parte, passa a esperar o passo 2.
4. **Widgets e relógio:** `WidgetUpdateScheduler.scheduleNow`, cujo worker também envia o estado ao relógio. Cancela a
   notificação de parada, se houver.

Se uma ação falhar, registra e tenta na próxima abertura; o app abre.

**O que não depende de ordem.** A escolha entre primeiro uso e tela inicial observa a preferência e o banco
(`MainViewModel.isPrimeiraExecucao`): só vai ao primeiro uso se a marca faltar **e** não houver emprego. Num backup com
emprego, a marca atrasada não muda nada; num backup sem emprego, a navegação se corrige quando ela é gravada.

**Aviso e fim.** A primeira tela mostra o diálogo. No "Entendi", cria `aviso_visto` e apaga a pasta, com esse arquivo por
último. Pasta com `aviso_visto`, ou vazia, é só apagada. Sem nenhum estado
restante, apaga `restauracao_local/` inteira, depois de passar `aplicacao.log` ao Timber. Limpeza que não termina nunca impede o app de abrir.

**Telas recriadas pelo sistema.** O Android pode recriar a `MainActivity` com o estado salvo antes da restauração, apontando
para emprego ou ponto que não existem mais. Enquanto o aviso não foi visto, ela ignora o estado salvo e começa do início.

### 7.7 Voltar ao estado antigo

Ação manual da tela de parada (P2). É uma operação **para a frente**, com nome próprio, que qualquer abertura retoma.

**Quando aparece**

| Estado na Parada | Botão | O que faz |
| --- | --- | --- |
| `pronto/` (não saiu do lugar) | Sim | Nada foi trocado: renomeia para `descartado/` |
| `aplicando/`, `conferindo/` | Sim | Renomeia para `voltando/` |
| `voltando/` | Não | A volta já foi pedida; "Tentar de novo" a continua |
| Contradição, `BANCO_RECRIADO` ou lista ilegível | Não | Não dá para saber o que é de quem. Só tentar e diagnóstico |
| Não há banco antigo a devolver | Não | A volta não teria como terminar, e `voltando/` não tem retorno. Não acontece no uso real: o app cria o banco antes de a pessoa chegar ao "Importar" |

`antigo/` existe em todos os estados com botão, porque nasce no preparo. Em `aplicado/` não há Parada nem botão.

**O toque.** Diálogo de confirmação; relê o estado no disco; renomeia; sincroniza; reinicia o processo. **A tela não move
nenhum item**: naquele processo as bibliotecas podem estar com arquivos de `files/datastore` abertos. Se a renomeação
falhar, a tela diz que não foi possível e nada mudou. Depois dela, não há caminho de volta para a aplicação.

**A volta**, em `attachBaseContext`. Precisa da lista legível, só para saber quais itens o pacote tem: em `SO_BANCO` as
pastas da pessoa nunca saíram do lugar e não podem ser tocadas. Não confere o conteúdo do pacote. Ordem inversa:
`datastore`, `chamados`, `logos`, `comprovantes`, **banco por último**.

O que é novo volta para `novo/`; o que é antigo volta para o lugar oficial. A pergunta é a mesma da ida: se o item está em
`novo/`, o que está no lugar oficial não é o novo.

*Cada pasta*

| Em `novo/`? | No lugar oficial | Em `antigo/`? | Ação |
| --- | --- | --- | --- |
| Não | Algo | Tanto faz | É a nova: move para `novo/` |
| Sim | Nada | Sim | Move a antiga para o lugar oficial |
| Sim | Algo | Sim | Recriada durante a parada: move para `deixado/<item>.<n>` |
| Sim | Algo | Não | Feito (voltou, ou nunca saiu) |
| Sim | Nada | Não | Feito (não existia antes) |
| Não | Nada | Sim | A nova sumiu (fora do modelo): cria `novo/<item>` vazia, para a pergunta continuar valendo, e segue |
| Não | Nada | Não | Parada |

*Banco*

1. Com `meuponto.db` **fora** de `novo/banco/`, o que está em `databases/` é novo: move os auxiliares para `novo/banco/`
   e, por último, o `meuponto.db`. Aqui o principal sai por último de propósito: a chegada dele em `novo/banco/` é o que
   prova que nenhum auxiliar novo ficou para trás. Abrir o banco novo sem o `-wal` não importa mais, ele foi abandonado.
   Se o `meuponto.db` novo tiver sumido (fora do modelo), cria um vazio em `novo/banco/`, pelo mesmo motivo das pastas.
2. Com `meuponto.db` **em** `novo/banco/`, qualquer auxiliar em `databases/` é antigo e fica. Move de `antigo/banco/`
   `-wal`, `-journal`, `-shm` e, **por último, o `meuponto.db`**: quando ele aparece no lugar oficial, o conjunto já está
   completo.

Se não houver `meuponto.db` nem em `antigo/banco/` nem no lugar oficial, é Parada: concluir faria nascer um banco vazio.
Se houver nos dois, é `BANCO_RECRIADO`.

**Queda na volta do banco**, no caso mais longo (banco novo aberto, com auxiliares, e antigo com os três)

| Queda depois de | `databases/` | `novo/banco/` | `antigo/banco/` | Próxima abertura |
| --- | --- | --- | --- | --- |
| Renomear para `voltando/` | db, wal, shm (novos) | vazia | db, wal, journal, shm | Tira `-wal` novo |
| Tirar cada auxiliar novo | db e o que faltar (novos) | auxiliares | db, wal, journal, shm | Tira o próximo; por último o db |
| Tirar o `meuponto.db` novo | vazia | db e auxiliares | db, wal, journal, shm | Devolve `-wal` antigo |
| Devolver `-wal` | wal | db e auxiliares | db, journal, shm | Devolve `-journal` |
| Devolver `-journal` | wal, journal | db e auxiliares | db, shm | Devolve `-shm` |
| Devolver `-shm` | wal, journal, shm | db e auxiliares | db | Devolve `meuponto.db` |
| Devolver `meuponto.db` | db, wal, journal, shm (antigos) | db e auxiliares | vazia | Feito |
| Renomear para `descartado/` | antigos | — | — | Abre, avisa, limpa |

Pedido feito no meio da ida (etapa B1): `meuponto.db` está em `novo/banco/`, então os auxiliares que ainda não tinham
saído ficam onde estão, os que saíram voltam e o principal volta por último. É a segunda metade da mesma tabela.

**Queda na volta de cada pasta**

| Queda depois de | Lugar oficial | `novo/` | `antigo/` | Próxima abertura |
| --- | --- | --- | --- | --- |
| Nenhuma, pasta trocada | nova | — | antiga | Tira a nova |
| Tirar a nova | — | nova | antiga | Devolve a antiga |
| Devolver a antiga | antiga | nova | — | Feito |
| Nenhuma, pasta ainda não trocada | antiga | nova | — | Feito |

**Fim da volta.** Exige `antigo/` sem itens e `databases/meuponto.db` presente, sincroniza e renomeia `voltando/` para
`descartado/`. O portão abre sem a conferência da 7.4: o banco antigo é o que o app usava, e exigir mais dele do que a
abertura normal exige poderia prender quem restaurou justamente por ter um banco ruim. O pacote fica em `descartado/novo/`
até esse banco responder; o arquivo de backup original nunca foi tocado.

Nada que a pessoa registrou se perde: com o portão fechado, nada foi gravado desde `pronto/`.

### 7.8 Queda repetida na própria abertura

A tela de parada só aparece se a abertura **terminar**. Uma queda dentro dela (falta de memória, encerramento pelo sistema
por demora numa migração, falha nativa) se repetiria a cada toque no ícone, sem tela e sem saída.

`partidas_sem_fim` ganha uma linha antes de tratar um estado ativo e é apagado quando a abertura chega a qualquer
resultado, inclusive Parada. Com três linhas, a abertura seguinte não tenta: vai direto para a Parada, com o motivo
`QUEDAS_SEGUIDAS`. "Tentar de novo" apaga o arquivo. Ele não diz onde a restauração está, só quantas vezes a abertura não
terminou. Se não puder ser gravado ou lido, vale zero, e a aplicação segue normal.

## 8. O portão

O estado da partida é um valor do processo, decidido uma vez em `attachBaseContext`: `ABERTO` ou `FECHADO(motivo)`. Não
muda durante a vida do processo; para tentar de novo, o processo reinicia. Só abre sem estado ativo no disco, o que inclui
**o banco novo já aberto e conferido**.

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
- A conferência da seção 7.4 não passa por ela: usa a própria fábrica, antes de o portão ser decidido.

### 8.2 Ordem de inicialização nos dois casos

| Ordem | Portão aberto | Portão fechado |
| --- | --- | --- |
| 1. `attachBaseContext` | Aplica e confere, se houver o quê. Decide `ABERTO` | Decide `FECHADO(motivo)` |
| 2. Provedores | Como hoje | Como hoje. Podem recriar `files/datastore` (seção 7.3) |
| 3. `Application.onCreate` | `super.onCreate()` injeta `workerFactory` e o resto; depois, o código de hoje e a seção 7.6 | Notifica (seção 8.5) e retorna **antes** de `super.onCreate()`: sem injeção, Timber, migrações, tarefas ou assinatura (`AssinaturaRepositoryImpl` grava preferências já no `init`) |
| 4. Primeiro uso do WorkManager | Lê `workManagerConfiguration`; cada tarefa é criada pela `HiltWorkerFactory` | Lê a mesma configuração; cada tarefa é criada como parada |
| 5. Componente que motivou a partida | Como hoje | Tabelas 8.3 e 8.4 |

**WorkManager.** Hoje `workManagerConfiguration` lê `workerFactory`, um `lateinit` preenchido no passo 3. Com o portão
fechado ele nunca é preenchido. O WorkManager é iniciado sob demanda: `SystemJobService.onCreate` chama
`WorkManagerImpl.getInstance`, que lê a propriedade na hora (bytecode de `work-runtime` 2.11.1), e a leitura lançaria
`UninitializedPropertyAccessException`, derrubando o processo a cada tarefa agendada.

A propriedade passa a devolver sempre uma `FabricaConformePortao` e **nunca lê `workerFactory`**. A configuração fica
guardada no WorkManager pela vida do processo; por isso a escolha é feita ao **criar cada tarefa**, não ao ler a
configuração:

| No momento de criar a tarefa | Resultado |
| --- | --- |
| Portão aberto e `workerFactory` pronto | Repassa à `HiltWorkerFactory`. Se ela devolver nulo, devolve nulo: o WorkManager usa a criação padrão, como hoje (Glance, bibliotecas) |
| Portão aberto, `workerFactory` ainda não pronto (biblioteca que usou o WorkManager num provedor) | `TarefaParada`: `Result.retry()` |
| Portão fechado, qualquer classe, inclusive de biblioteca | `TarefaParada`: `Result.retry()` |
| Portão fechado, `GeofenceWorker` | `TarefaDescartada`: `Result.failure()` |

- **Por que o geofence é descartado.** `GeofenceWorker` grava o ponto com a hora em que **roda** (`LocalDateTime.now()`),
  não a da chegada. Repetido horas depois, criaria uma marcação falsa no banco restaurado. Vale também para o que já
  estava na fila. A notificação diz que o ponto não está sendo registrado.
- **O que `retry` custa.** O WorkManager aumenta a espera entre tentativas, até o teto de 5 horas, e o contador de
  tentativas sobe. `LocalBackupWorker`, os três de nuvem e `WidgetUpdateWorker` desistem da rodada quando falham com o
  contador alto. Nenhuma tarefa periódica some; uma avulsa pode desistir se falhar logo na primeira vez depois da parada.
- O banco do WorkManager fica em `no_backup/`, fora do que é trocado.

### 8.3 Entradas do app com o portão fechado

A barreira do banco não protege `files/datastore`, usado por cerca de dez DataStores sem fábrica comum, nem as pastas de
fotos, que o app recria ao usar. Por isso o processo parado não executa o código normal do app:

| Entrada | O que faz | Por que não quebra |
| --- | --- | --- |
| 18 workers | Seção 8.2 | A fábrica não toca em campo injetado |
| `LembreteAlarmReceiver`, `ReagendarLembretesReceiver`, os dois de debug | Conferem o portão e retornam. O lembrete daquele horário não sai | Sem `@AndroidEntryPoint`: buscam dependências depois de conferir |
| `GeofenceBroadcastReceiver` | Retorna **sem enfileirar** | Não tem injeção. Enfileirar gravaria o ponto na hora errada |
| Receptores dos 8 widgets | Conferem em `onReceive`, antes de `super`, e retornam. O widget mantém o último desenho | `onReceive` cobre também `onDeleted` e mudança de tamanho, que gravam em `datastore` |
| `WidgetRegistrarPontoActionCallback` | Não registra; abre a tela de parada | Confere antes de `EntryPointAccessors` |
| `WearSyncListenerService` | Não registra; responde ao relógio "abra o app no celular", com `precisaAbrirApp = true` | Sem `@AndroidEntryPoint`; envia a resposta direto pelo cliente do relógio, sem o caso de uso, que lê o banco |
| `MeuPontoFirebaseMessagingService` | Sem mudança: só mostra notificação | Não usa Hilt nem banco |
| `MainActivity`, `WidgetConfigActivity`, `BloqueioActivity` | O Hilt injeta em `super.onCreate()`, sem como evitar; logo depois, abrem a tela de parada e terminam, sem usar o que foi injetado e sem criar ViewModel | O componente do Hilt é criado sob demanda e não depende de `Application.onCreate`. A barreira segura o banco |
| `RestauracaoParadaActivity` | A própria tela | `ComponentActivity` sem Hilt |
| `FileProvider` | Sem mudança: pode entregar o arquivo que existir ou falhar | Não usa Hilt |

**`BloqueioActivity` é alcançável.** Só a `MainActivity` a abre, mas, se o processo morrer com ela no topo, o Android recria
o topo da tarefa direto, sem passar pela `MainActivity`. As três usam a mesma verificação.

Com o motivo `AGUARDANDO_DESBLOQUEIO` não há restauração parada: em vez da tela de parada, as três reiniciam o processo.

Um retorno de login (Dropbox, OneDrive, Google) ou um arquivo aberto com o app parado se perde: a pessoa repete depois.

**Onde o Hilt injeta** (lido no código gerado de debug). Nos receptores, o plugin põe a injeção no começo de `onReceive`, e
no serviço do relógio ela está em `onCreate`: nos dois casos antes do nosso código. Montar o grafo não é inofensivo, como
mostra `AssinaturaRepositoryImpl`. Por isso os quatro receptores e `WearSyncListenerService` deixam de usar
`@AndroidEntryPoint` e buscam as dependências por `EntryPointAccessors`, só depois de conferir o portão. O projeto já faz
assim em `WidgetRegistrarPontoActionCallback`. Nas três telas a injeção fica; um teste prova que montar o que elas
recebem não cria arquivo nem abre o banco.

SUPOSIÇÃO: não chamar `super.onCreate()` na `Application` é aceito pelo Android (o método da classe base é vazio e não há
checagem como a das telas). Um teste Robolectric prova.

### 8.4 Componentes de bibliotecas com o portão fechado

Lidos no manifesto mesclado de debug. Nenhum declara `android:process`: há um processo só, e a aplicação nunca roda em dois
ao mesmo tempo.

| Componente | Com o portão fechado |
| --- | --- |
| `SystemJobService`, `SystemForegroundService`, `ForceStopRunnable`, `RescheduleReceiver`, `DiagnosticsReceiver` (WorkManager) | Leem a configuração, que é segura (seção 8.2) |
| `ActionCallbackBroadcastReceiver`, `UnmanagedSessionReceiver`, `MyPackageReplacedReceiver`, `GlanceRemoteViewsService` e telas de passagem do Glance | Rodam. Podem gravar em `files/datastore`. A ação cai em `WidgetRegistrarPontoActionCallback`, que confere o portão |
| Firebase (mensagens, sessões, medição), envio de dados do Google, AdMob, ML Kit, Billing | Rodam sem o nosso código. Podem gravar em `files/datastore` e em pastas próprias |

O que gravarem em `files/datastore` é tratado pela linha "recriada" da seção 7.3 e pela conferência tolerante. Nenhum
deles abre `meuponto.db`.

### 8.5 Notificação de restauração parada (P4)

Enviada em `Application.onCreate` com o portão fechado, antes de retornar. Usa só `NotificationManager`, recursos de texto
e a `Application`: não depende de banco, DataStore, Hilt nem Timber.

- **Canal próprio**, `meuponto_restauracao`, importância padrão, criado no mesmo ponto. Nome, descrição, título e texto em
  `strings_backup.xml`.
- **Toque:** abre `RestauracaoParadaActivity`. O toque costuma iniciar um processo novo, que tenta de novo; se der certo,
  a tela vê o portão aberto e segue para a `MainActivity`.
- **Quando:** qualquer motivo, menos `AGUARDANDO_DESBLOQUEIO`. A partida não sabe se nasceu de uma tela. Por isso notifica
  sempre, e a tela de parada, ao abrir, cancela a notificação. Mesmo identificador e alerta só na primeira vez.
- **Repetição:** cada tarefa agendada cria um processo e tentaria notificar. Uma nova só sai 12 horas depois da anterior,
  pela data de `aviso_parada`. Se esse arquivo falhar, notifica a mais, nunca a menos.
- Sem permissão de notificações, nada sai; a tela aparece ao abrir o app.
- Cancelada também na primeira partida com o portão aberto.

## 9. Reinício

`reiniciarAplicativoAposRestauracao()` hoje **retorna sem encerrar** quando não acha a tela inicial. Depois de `pronto/`,
isso deixaria o app vivo gravando num estado que será substituído. Esta frente usa uma função própria:

1. pede a abertura da `MainActivity` numa tarefa nova, dentro de `try`;
2. encerra o processo **sempre**, no `finally`, com `exit(0)` e, se ele voltar, `Process.killProcess`.

"Tentar de novo" e "Voltar ao estado antigo" usam a mesma função. A antiga continua servindo à nuvem, sem mudança.

**O que a pessoa vê:** o indicador de andamento de hoje durante o preparo, com o voltar bloqueado; a mensagem "Backup
conferido. O app vai reabrir para concluir a restauração."; a tela de abertura do sistema enquanto a aplicação roda; o
app normal; e o aviso de conclusão. Se o app não reabrir sozinho, nada se perde: a aplicação acontece quando ela o abrir.

## 10. Exclusão mútua

`TravaRestauracao`, `@Singleton`, com um `Mutex` e um estado observável: `LIVRE`, `LOCAL` ou `NUVEM`. O processo é único.

| Operação | Regra |
| --- | --- |
| Restauração local × local | A segunda falha na hora, com mensagem |
| Restauração local depois de `pronto/` | Impossível no mesmo processo: a trava só cai com ele |
| Restauração local × nuvem (P6) | Os botões observam o estado: com `LOCAL`, o da nuvem fica indisponível, com explicação; com `NUVEM`, os locais. Quem inicia também **pega** a trava, porque dois toques podem chegar antes de a tela atualizar |
| Gerar backup local (tela ou `LocalBackupWorker`) | Espera a trava. Se o processo encerrar, o WorkManager repete a tarefa |
| Backup automático da nuvem | Sem trava. O envio interrompido é repetido pelo WorkManager, como em qualquer encerramento |
| Excluir conta | Falha com mensagem se há restauração em andamento. O preparo recusa se `MarcadorExclusaoConta.existe()` |

**Onde a nuvem pega a trava.** No **chamador**, `BackupViewModel.restaurarDaNuvem`, por onde passam os três provedores.
`SubstituicaoSeguraBanco`, os três repositórios e o caso de uso não mudam. Sem ela, a confirmação local encerraria o
processo no meio da troca da nuvem. A nuvem **só solta** se falhar com o banco ainda aberto: depois de fechar o banco, com
sucesso ou não, o app precisa reiniciar, e um preparo ali começaria num processo condenado.

A explicação do botão vale entre processos sem gravar nada: `pronto/` implica que o processo vai terminar, e um estado
ativo no disco implica portão fechado, sem a tela de backup.

**Exclusão de conta.** `LimpezaDadosUsuario.apagarDados()` passa a apagar `no_backup/restauracao_local/` inteira, como
passo essencial. Sem isso, `aplicado/antigo/` ou `descartado/novo/` seriam cópias dos dados. Com o app aberto e a trava
pega não há estado ativo a apagar. Se o app cair no meio, a retomada que já existe repete a limpeza.

## 11. Espaço em disco

Para um backup de 400 MB, quase todo de fotos já comprimidas:

| Momento | Além do estado atual |
| --- | --- |
| Hoje, no pico | ~1.200 MB (cópia do pacote, extraído, cópia de segurança) |
| Preparo | ~400 MB, mais uma folga do tamanho do banco para a migração |
| Aplicação | ~0: só renomeações |
| Entre aplicar e o banco novo passar na conferência | ~400 MB (o estado antigo). Numa Parada, até ela ser resolvida |
| Voltar ao estado antigo | ~0: só renomeações |
| Depois da limpeza | 0 |

- **Checagem prévia:** com o tamanho do arquivo conhecido, exige livres `1,2 × tamanho + 100 MB`. É estimativa: o banco
  comprime bem e o ZIP não informa o tamanho extraído antes. Tamanho desconhecido: pula esta checagem.
- **Durante a extração:** para se o espaço livre cair abaixo de 50 MB. Protege o aparelho e a aplicação.
- **A garantia real** não é a estimativa: disco cheio no preparo é falha sem mudança.

O espaço vem de `File.usableSpace` da pasta de trabalho. A mensagem informa quanto falta liberar.

## 12. Versão do banco e migrações

- **Versão maior que a do app:** recusada no preparo, como hoje, e de novo na abertura.
- **Versão antiga (P3):** migrada no preparo, na cópia, com o app aberto. Falha de migração vira "backup inválido", com o
  estado antigo intacto e sem reiniciar.
- **App atualizado entre `pronto/` e a abertura.** A janela normal é de instantes, mas pode durar horas se o app não
  reabrir sozinho, ou dias numa Parada. O banco do pacote fica com versão menor que a do app novo. Ele é aceito, trocado
  como está e migrado em `conferindo/`, no lugar oficial, **com o portão fechado e `antigo/` inteira**. Se a migração
  falhar, é Parada, com "Voltar ao estado antigo" disponível; o banco antigo, também de versão menor, migra na abertura
  normal, como em qualquer atualização. Migrar dentro de `pronto/` mudaria os bytes que a lista prova, e uma queda no meio
  recusaria um pacote bom.
- **App rebaixado:** a conferência de `pronto/` recusa. Em `aplicando/` e `conferindo/`, versão maior é Parada; a abertura
  conservadora não tem o rebaixamento destrutivo.

**Abrir fora do caminho oficial.** `Room.databaseBuilder` recebe o caminho absoluto de `preparando/novo/banco/meuponto.db`
como nome. `Context.getDatabasePath` aceita caminho absoluto e o devolve como está (`ContextImpl`, SDK 36), e é ele que o
`FrameworkSQLiteOpenHelper` usa. Efeito colateral: a trava entre instâncias da `sqlite-framework` cria um arquivo `.lck`
vazio em `cache/`, sob o caminho absoluto; o preparo o remove, e sobrar não faz mal. SUPOSIÇÃO: funciona da API 26 à 36,
com as migrações reais e com o banco oficial aberto ao mesmo tempo (M10).

**Recálculos únicos de dados.** Além das migrações do Room, `MigracaoManager` guarda em `files/datastore/migracoes` quais
recálculos já rodaram. No pacote completo essa pasta vem do backup e combina com o banco dele. Em `SO_BANCO` a pasta do
aparelho é preservada, e as marcas de "já feito" valeriam para um banco antigo que nunca passou pelos recálculos. Hoje isso
não acontece porque o fluxo apaga a pasta. A ação `refazer_recalculos` desmarca os quatro recálculos de ponto e a cópia da
configuração de notificações, antes de `executarMigracoesPendentes()`. A marca do apelido fica: refazê-la gravaria o
apelido do aparelho por cima do que veio no backup.

## 13. Resíduos conhecidos

| # | Resíduo | Efeito |
| --- | --- | --- |
| R1 | Pasta de trabalho perdida inteira durante a aplicação | A abertura não percebe. Fora do modelo |
| R2 | Aparelho que não respeita a sincronização de pasta, somado a queda de energia | Um nome pode voltar no tempo. `pronto/` de um pacote já descartado seria aplicado; `aplicando/` depois de o app já ter gravado no banco vira Parada, e **voltar dali devolveria o estado de antes da restauração** |
| R3 | Foto alterada com o mesmo nome e tamanho | Não é percebida. No banco é, pelo hash |
| R4 | Algo gravado entre `pronto/` e o fim do processo | Substituído pelo backup, como tudo o que veio antes. São instantes |
| R5 | Parada em que nem tentar nem voltar funcionam (sistema recusa toda renomeação), ou contradição | App bloqueado, com tudo preservado. Depende do diagnóstico |
| R6 | App antigo instalado por cima com estado ativo no disco | O app antigo não conhece a pasta e abriria estado misto; ao voltar o novo, `BANCO_RECRIADO` ou Parada. A Play não rebaixa versão |
| R7 | Backup traz estado de widgets e de bibliotecas em `datastore/` | Já é assim hoje; o worker de widgets redesenha |
| R8 | Marcação automática por local, lembretes e registro pelo relógio durante a Parada | Não acontecem e não são recuperados. É o motivo da notificação |
| R9 | Banco que se corrompe **em uso normal**, depois de a restauração terminar | O Room apaga o arquivo e cria outro vazio, como já faz hoje. Fora desta frente; levado ao dono na seção 19 |

## 14. Telas e textos

**Precisam de mockup aprovado antes do código** (skill de design e modelo mostrado ao dono; claro, escuro, 360dp e
fonte 2,0×). Vão todos juntos, numa aprovação só:

| # | Item | Conteúdo mínimo |
| --- | --- | --- |
| T1 | Tela de restauração parada, com três ações | O que houve, que nada foi apagado, que não se deve desinstalar nem limpar os dados; "Tentar de novo", "Enviar diagnóstico" e "Voltar ao estado antigo". Variante sem o voltar |
| T1a | Confirmação do voltar | O backup não será usado; os dados ficam como antes da restauração; o app reabre |
| T2 | Diálogo de restauração concluída (P5) | Data do backup, quando a lista a tiver, e "Entendi" |
| T3 | Diálogo de restauração não concluída | Dados como estavam, repetir a restauração. Vale também depois do voltar |
| T4 | Notificação de restauração parada (P4) | Que os dados estão guardados e que o ponto não está sendo registrado. Abre a T1 |
| T5 | Botões de restaurar indisponíveis (P6) | Nuvem durante a local, e locais durante a nuvem, com a explicação à vista |

**Sem componente novo:** mensagens nos avisos que já existem e bloqueio do voltar com a mesma aparência.

A T1 é uma `ComponentActivity` sem Hilt, com o tema padrão do app, porque a preferência de tema está em `datastore`. Não
mostra dado da pessoa, então não passa pela tela de bloqueio. Aberta com o portão aberto (pela notificação ou recriada
pelo sistema), segue para a `MainActivity`. "Tentar de novo" apaga `partidas_sem_fim` e reinicia o processo. "Enviar
diagnóstico" compartilha **texto**: motivo, item, etapa, nomes de estado, contagens e tamanhos, espaço livre, versões do
app, do banco e do Android. Sem nome de arquivo, emprego, conta ou conteúdo.

**Textos.** Frases em `res/values/strings*.xml`, nunca fixas no código. Falhas do preparo usam chaves novas em
`TextoBackupLocal`, com `strings_dom_backup_local.xml`; tela, avisos e notificação usam `strings_backup.xml`. Log e
diagnóstico ficam em português dentro de `textoTecnico(...)`. Nenhum `.message` de exceção vai para a tela. Redação
proposta:

| Uso | Texto |
| --- | --- |
| Antes de reabrir | Backup conferido. O app vai reabrir para concluir a restauração. |
| Concluída | Backup restaurado. |
| Não concluída | A restauração não foi concluída. Seus dados estão como antes dela. Para usar o backup, repita a restauração. |
| Parada, título | A restauração não terminou |
| Parada, texto | O app não conseguiu concluir a restauração do backup. Nada foi apagado. Não desinstale o app nem limpe os dados dele. |
| Voltar, confirmação | Voltar aos dados de antes da restauração? O backup não será usado. O arquivo dele continua guardado. |
| Voltar, falhou | Não foi possível voltar agora. Nada foi alterado. |
| Notificação, título | A restauração não terminou |
| Notificação, texto | O ponto não está sendo registrado. Toque para resolver. |
| Canal da notificação | Restauração de backup |
| Nuvem indisponível | Há uma restauração de backup do aparelho em andamento. |
| Local indisponível | Há uma restauração da nuvem em andamento. |
| Sem espaço | Não há espaço para restaurar este backup. Libere cerca de %1$s e tente de novo. Nada foi alterado. |
| Já em andamento | Já existe uma restauração em andamento. |
| Pacote cortado | O arquivo de backup está incompleto. Nada foi alterado. |
| Banco não migrou | Este backup não pôde ser convertido para a versão atual do app. Nada foi alterado. |
| Relógio | Abra o Meu Ponto no celular para concluir a restauração. |

## 15. Medições antes de codar

### 15.1 O que medir

P8: **no emulador já, no aparelho do dono depois.** As medições usam um **app de medição à parte**, com pacote próprio, que
cria os mesmos diretórios na área dele e não alcança os dados do Meu Ponto. No aparelho, mesmo assim: backup antes, com o
app parado (`adb shell am force-stop <pacote>` e então `adb exec-out run-as <pacote> tar -cf - databases files no_backup`),
conferência de hashes depois e restauração se algo mudou. Nada é desinstalado, exceto o app de medição.

| # | O que medir | Como | Confirma | Derruba, e o que muda |
| --- | --- | --- | --- | --- |
| M1 | Sincronizar uma pasta | No app de medição, em `no_backup/`, `files/` e `databases/`: `FileChannel.open(pasta, READ).force(true)` e `Os.fsync` | As chamadas não lançam nos três lugares. **Não prova durabilidade**, só que o sistema aceita o pedido | Se só uma funciona, usa-se ela. Se nenhuma, R2 deixa de ser raro: volta ao dono antes de codar |
| M2 | Renomear entre os três lugares | `Os.stat(...).st_dev` de cada um; depois `Files.move(ATOMIC_MOVE)` de pasta com 2.000 arquivos e de arquivo de 50 MB, de `no_backup/` para `files/` e `databases/` e de volta. Não usar `mv` do shell, que copia quando não consegue renomear | Mesmo `st_dev`, nenhuma exceção, tempo de uma pasta grande igual ao de uma pequena | Recusa (`EXDEV`) derruba o desenho: não há plano B de cópia. Volta ao dono |
| M3 | Renomear sobre destino existente | Pasta sobre pasta vazia e sobre pasta com arquivos; arquivo sobre arquivo | Sobre pasta com arquivos lança e nada muda | Só informa os testes: a regra já esvazia o destino antes |
| M4 | Duração da troca | Estado antigo e novo de 400 MB (2.000 arquivos de 200 KB) e banco de 50 MB: listar, conferir, hash, renomear, sincronizar. 5 repetições, depois de reiniciar o aparelho | Pior caso até 2 s | De 2 a 5 s: aceito, com a tela de abertura do sistema cobrindo. Acima de 5 s: volta ao dono. A partida não sabe se nasceu de uma tela, então adiar para quando uma abrir exige mudar o desenho |
| M5 | Reinício | No app de medição, a sequência da seção 9, 20 vezes, com registro de `pid` e hora | O processo antigo sempre termina; o novo nasce com outro `pid`, sem sobreposição | Se não reabrir, nada muda: aplica na próxima abertura. Se houver sobreposição, volta ao desenho |
| M6 | Ordem da partida | No app de medição, um `ContentProvider` com `initOrder` alto e registro em `attachBaseContext`, provedor e `onCreate` | `attachBaseContext` primeiro | Derruba a seção 7.1 |
| M7 | Bibliotecas em `files/datastore` | Só leitura no app real: `adb shell run-as <pacote> ls -laR files/datastore` antes e depois de forçar parada e abrir | Mostra `firebaseSessions/` e outros arquivos de terceiros | Arquivo inesperado de terceiros em outra das quatro pastas: rever a seção 7.3 |
| M8 | Duração do preparo | Gravar 2.000 arquivos de 200 KB com `fsync` um a um, e sem | Até 60 s com `fsync` | Acima disso: `fsync` por arquivo só no fim, em lote, e medir de novo |
| M9 | Partida pelo WorkManager com o portão fechado | No app de medição: `Configuration.Provider` com a fábrica da seção 8.2, `onCreate` que volta antes de `super`, tarefa agendada, processo morto (`am kill`), `cmd jobscheduler run -f`. Repetir com `pronto/` e com `aplicando/` presentes | O processo nasce, a tarefa responde `retry`, nada quebra, e ela roda de verdade depois de o portão abrir | Derruba a seção 8.2: levar ao dono |
| M10 | Abrir e migrar banco por caminho absoluto | Room 2.7.0 com banco de teste em `no_backup/.../meuponto.db`, versão 1 para 2, com outro banco aberto em `databases/`; fechar e listar o que sobrou | Migra, não toca em `databases/`, fecha sem `-wal` com dados | Migrar abrindo o arquivo com `SQLiteOpenHelper` próprio e as mesmas `MIGRATIONS` |
| M11 | Abrir o Room em `attachBaseContext` | Mesmo banco, 50 MB, com o `base` e `getApplicationContext()` nulo: abrir, `quick_check`, checkpoint, fechar; com e sem migração | Funciona e, somado ao M4, fica no limite do M4 | Não abre ali: usar `SQLiteDatabase` direto para conferir, e a migração volta ao desenho. Lento: trocar `quick_check` por leitura das tabelas principais |
| M12 | Notificar com o portão fechado | Partida por tarefa e por alarme: criar o canal e notificar em `onCreate`, sem `super`; tocar | Aparece e abre a tela, com o app fechado | Notificar a partir de cada entrada da tabela 8.3 |

Emulador API 26: repetir M1, M2, M3, M6, M9, M10 e M11, para cobrir a versão mínima. M9 a M12 entraram na revisão 2 e podem
não estar na primeira rodada do emulador.

### 15.2 Resultados das medições

A preencher. M1, M2, M4, M6, M9, M10 e M11 precisam estar confirmadas antes do primeiro PR de código que depende delas.

| # | Emulador | Aparelho | Conclusão |
| --- | --- | --- | --- |
| M1 | | | |
| M2 | | | |
| M3 | | | |
| M4 | | | |
| M5 | | | |
| M6 | | | |
| M7 | | | |
| M8 | | | |
| M9 | | | |
| M10 | | | |
| M11 | | | |
| M12 | | | |

## 16. Suposições não verificadas

| # | Suposição | Como verificar |
| --- | --- | --- |
| S1 | `no_backup/`, `files/` e `databases/` aceitam renomeação atômica entre si | M2 |
| S2 | Sincronizar pasta é aceito no Android | M1 |
| S3 | `cache/` pode recusar renomeação para `files/` em Android recente | Não é usada; M2 pode registrar |
| S4 | `attachBaseContext` roda antes dos provedores em todas as versões a partir da API 26 (lido só no SDK 36) | M6 no aparelho e no emulador API 26 |
| S5 | A lista de provedores e componentes do manifesto de debug vale para release | Ler o manifesto mesclado de release no PR 0 |
| S6 | Room 2.7.0 abre e migra por caminho absoluto, da API 26 à 36, com o banco oficial aberto | M10; teste JVM no PR 2; aparelho no PR 6 |
| S7 | `Application.onCreate` pode retornar antes de `super.onCreate()` | M9; Robolectric no PR 3 |
| S8 | Injetar `MainActivity`, `WidgetConfigActivity` e `BloqueioActivity` sem `Application.onCreate` funciona, não cria arquivo nem abre o banco | Robolectric no PR 4 |
| S9 | O WorkManager aceita a fábrica conforme o portão, inclusive para tarefas de biblioteca, e não perde tarefas únicas | M9; a fábrica é testada direto no PR 3 (o projeto não tem `work-testing`) |
| S10 | `ZipInputStream` não percebe corte entre entradas | Primeiro teste do PR 2 |
| S11 | `exit(0)` sempre encerra o processo | M5 |
| S12 | O processo quase nunca nasce antes do desbloqueio | Log no aparelho; o caso é tratado mesmo assim |
| S13 | Aplicação e conferência de até 2 s não causam ANR em partida por receptor | M4 e M11; um lembrete real no PR 6 |
| S14 | O Room abre em `attachBaseContext`, com `getApplicationContext()` nulo | M11 (no bytecode do construtor do banco não há uso; a abertura completa não foi lida) |
| S15 | O embrulho do `Callback` basta para o Room não apagar banco corrompido na conferência | Teste com banco danificado no PR 1, com arquivo real |
| S16 | Nenhuma biblioteca guarda referência a `files/datastore` entre a parada e o reinício que atrapalhe a volta | A volta só roda em processo novo; M7 |
| S17 | Notificar antes de `super.onCreate()`, com o app fechado, funciona da API 26 à 36 | M12 |

## 17. Testes

**JVM e Robolectric, com arquivos reais**

- Banco na ida: `meuponto.db` em N, L e A (8 combinações) × cada subconjunto de auxiliares em L e em A. As linhas esperadas
  são escritas à mão, não derivadas do código.
- Pastas na ida: `novo/` (sim, não) × oficial (ausente, confere, não confere) × `antigo/` (sim, não), para cada pasta.
- Volta: as mesmas enumerações, a partir de `aplicando/` parado em **cada** etapa e de `conferindo/` com o banco novo
  migrado e com `-wal`; em `SO_BANCO`, as pastas não são tocadas.
- Decisão pelo nome: combinações dos sete nomes, com e sem conteúdo em `antigo/`.
- Queda simulada **antes e depois de cada operação de arquivo**, no preparo, na aplicação, na conferência, na volta e na
  limpeza, seguida de nova abertura. O resultado é o estado antigo inteiro ou o novo inteiro, por hash.
- Recusa injetada em cada operação: falha explícita; depois, sem a recusa, a abertura seguinte conclui.
- Queda dupla: cair, retomar e cair de novo em cada ponto. Volta pedida depois de cada queda da ida.
- Conferência: banco danificado, sem versão, ausente, de versão maior, migração que lança, disco cheio. Em todos: portão
  fechado, **nenhum arquivo apagado ou criado vazio**, e a volta devolve o antigo com os dados do `-wal`.
- Disjuntor: três partidas sem fim levam à Parada; "Tentar de novo" zera; arquivo ilegível não bloqueia.
- Pacote: cortado em cada fronteira, manifesto errado, caminho com `..`, versão maior, versão antiga, banco solto.
- Partida pelo WorkManager com `pronto/` e com `aplicando/` impossível de concluir: ler a configuração não lança; a tarefa
  comum pede nova tentativa; a de geofence é descartada; com o portão aberto, a `HiltWorkerFactory` é usada.
- Portão: nenhuma entrada da tabela 8.3 abre banco ou cria arquivo em `files/` com o portão fechado.
- Exclusão de conta com cada um dos nomes não ativos presente.

**Só o aparelho ou o emulador prova**

- As medições M1 a M12.
- Restauração completa real, com `adb shell am force-stop` durante o preparo e durante a aplicação.
- Partida por lembrete com `pronto/` no disco.
- T1 a 360dp com fonte 2,0×, TalkBack, notificação, widget e relógio com o app parado; voltar ao estado antigo (emulador).

Queda de energia não é testada em aparelho; fica coberta pela ordem das operações, M1 e R2.

## 18. Critérios de aceite

1. Em nenhum ponto de queda ou recusa simulada o app abre com estado misto ou banco vazio.
2. Falha antes de `pronto/`, inclusive de migração: o app continua em uso, sem reiniciar, com os hashes do banco e das
   pastas iguais.
3. Depois de `pronto/`, o app conclui sozinho e avisa, mesmo que a primeira partida seja em segundo plano.
4. "Restaurado" nunca aparece, e `antigo/` nunca é apagada, sem o banco novo ter aberto e passado na seção 7.4.
5. Com aplicação parada, nada é apagado e todas as entradas das tabelas 8.2 a 8.4 se comportam como descrito.
6. De toda etapa das tabelas 7.3 e 7.4, "Voltar ao estado antigo" termina no estado antigo inteiro, com qualquer queda no
   meio.
7. Uma partida iniciada pelo WorkManager com o portão fechado não derruba o processo.
8. Excluir a conta não deixa `no_backup/restauracao_local/`.
9. `SubstituicaoSeguraBancoTest` passa sem edição e `SubstituicaoSeguraBanco.kt` não muda.
10. Suíte completa com 0 falhas; teste no aparelho com backup antes, restauração depois e hashes conferidos.
11. Revisão adversária do Codex, com a seção 4 em mãos, sem achado alto dentro do modelo.

## 19. Perguntas em aberto para o dono

P1 a P8 foram respondidas em 30/12/2026 (seção 2). Restam duas, que surgiram na revisão 2. O desenho supõe as recomendadas.

**P9. Chegada ou saída detectada pelo local enquanto a restauração está parada: o que fazer?** Hoje a marcação automática
usa a hora em que a tarefa roda. Se ficasse esperando, gravaria um ponto com a hora errada.

- **Descartar, e a notificação diz que o ponto não está sendo registrado (Recomendada).** Nenhuma marcação falsa. A pessoa
  registra à mão depois.
- **Guardar a hora e registrar quando o app voltar.** Não perde a marcação, mas muda a regra do geofence, é mais um PR, e o
  ponto entraria num banco que pode ser de outra época.

**P10. Banco que se corrompe em uso normal: hoje o app apaga o arquivo e começa outro vazio (comportamento padrão da
biblioteca). O que fazer?** Não é causado por esta frente nem a bloqueia.

- **Registrar como correção própria (Recomendada).** Mantém esta frente no tamanho combinado; a correção ganha spec e tela
  próprias.
- **Incluir aqui.** Aproveita a mesma peça, mas mexe na abertura do banco de todo mundo, e não só de quem restaura.
- **Deixar como está.** Sem custo, mas uma corrupção continua apagando os dados sem aviso.

## 20. Registro de revisão

**Codex, revisão adversária, rodada 1 (30/12/2026): três apontamentos, todos aceitos.**

| # | Apontamento | O que mudou |
| --- | --- | --- |
| 1 | Partida pelo WorkManager com o portão fechado lê `workerFactory` antes da injeção e derruba o processo | Fábrica que decide ao criar cada tarefa e nunca lê o campo cedo; ordem nos dois casos; todos os componentes revistos (8.2 a 8.4); M9 |
| 2 | Queda entre os arquivos do banco caía na Parada para sempre | Banco como operação única em etapas, ordem justificada e queda por renomeação (7.3); pastas e `datastore` com o mesmo exame |
| 3 | O portão abria antes de o banco novo abrir | Estado `conferindo/`; portão e limpeza do antigo só depois da conferência (7.4) |

**Lacunas do mesmo tipo achadas na releitura**

| Lacuna | Onde foi fechada |
| --- | --- |
| Banco novo corrompido seria apagado pelo próprio Room; a segunda tentativa criaria um vazio e passaria | 7.4, abertura conservadora |
| Queda repetida dentro da abertura nunca mostraria a tela de parada | 7.8 |
| `GeofenceWorker` repetido depois da parada gravaria ponto com a hora errada | 8.2, P9 |
| `BloqueioActivity` pode ser recriada pelo sistema sem passar pela `MainActivity` | 8.3 |
| Voltar com pacote `SO_BANCO` confundiria as pastas da pessoa com as do pacote | 7.7, lista obrigatória |
| Ações repetidas a cada partida até o "Entendi", e aviso repetido se a limpeza caísse no meio | 7.6 |
| Migrações de dados podiam correr junto com a ação que as desmarca | 7.6 |
| O diálogo de conclusão mostraria a data do backup, que não era guardada em lugar nenhum | 6.2, `criadoEm` |
| Tela recriada com estado salvo de antes da restauração | 7.6 |
| A nuvem soltaria a trava com o banco já fechado | 10 |
| `getApplicationContext()` nulo em `attachBaseContext` | 7.1 |
