# C-122: revisão de desenho da restauração local segura

Data: 2026-12-30. Status: **proposta para decisão do dono**. Nenhum código mudou por causa deste documento.
Base: spec e plano de 2026-12-29, código do PR #320 depois da reversão da parte da nuvem, e as seis revisões do Codex.
Tudo aqui foi avaliado por leitura; nada foi compilado, testado nem medido. O que é suposição está marcado.

## 1. Resumo e recomendação

- **Parar com o desenho atual.** Ele é finito e poderia fechar, mas só com uma regra que nunca foi escrita: quais
  falhas ele promete aguentar. Mesmo fechado, sobra um "desfazer" difícil de manter, com o app ainda vivo por perto.
- **Recomendo a opção D: preparar com o app aberto e aplicar na abertura, só para a frente.** O backup é montado e
  conferido inteiro numa pasta ao lado. Uma única renomeação diz "está pronto". O app reinicia e, antes de qualquer
  leitura do banco, põe cada item no lugar. Se cair no meio, a abertura seguinte continua de onde parou.
- **Por que é mais simples:** não existe desfazer automático, nem diário regravado, nem marcador, nem banco fechado com o app vivo. O
  sucesso é provado pelo que **chegou** (o estado novo confere com a lista do backup), não pelo que falta.
- **O que muda para você:** a decisão P2 ("desfazer e avisar") vira "concluir e avisar" depois do ponto de pronto.
- **Custo:** 3 PRs. Aproveita cerca de um quarto do código e dos testes do #320, que seria fechado sem mesclar.
- **Principal incerteza:** como o app se comporta no caso raro em que a aplicação para no meio e ele não pode abrir.

## 2. Por que o desenho atual não fechou em seis rodadas

**Causa 1: o desfazer precisa provar o passado.** Para dizer "voltou ao que era", o código tem de saber o que existia,
o que já saiu, o que já voltou e se a cópia guardada está inteira. São cinco itens (banco e quatro pastas), que se
movem um a um. Cada um precisa de prova própria, na ida e na volta.

**Causa 2: não há limite escrito para as falhas aceitas.** "Ausência nunca prova sucesso" foi aplicada também a perdas
arbitrárias: qualquer arquivo de controle pode sumir ou estragar, a qualquer momento, sozinho ou em dupla. Contra isso,
cada correção cria uma prova nova, e essa prova também pode sumir. A superfície cresce junto com a correção.

| Rodada | O que apareceu | O que a correção acrescentou |
| --- | --- | --- |
| 1 | Cópia guardada ausente lida como "nunca existiu"; renomeação sem gravação garantida da pasta | Lista das pastas no diário; marcadores; sincronização |
| 2 | Marcador escondia a perda da cópia; diário perdido levava a apagar a cópia | Pasta de descarte; fases `PREPARANDO` e `DESFEITA` |
| 3 | Guarda inteira sumida, com sucesso | Guarda obrigatória mesmo vazia |
| 4 e conferência | Pasta de trabalho sumida; cópia e marcador sumidos juntos; diário ilegível apagado | Avanço por pasta no diário |
| 5 | Limpeza que falha, com sucesso; `-wal` sumido da guarda | Tamanho de cada arquivo do banco; diário com 16 linhas |
| 6 | Diário ilegível tratado como ausente; temporário ilegível apagado | (não corrigido) |

Da rodada 3 em diante, nenhum achado é uma queda simples do app. São perdas ou falhas de disco **somadas** à troca em
andamento. As quedas simples já são varridas por testes, operação por operação.

**Causa 3: a troca acontece com o app vivo.** Isso obriga a fechar o banco e barrar quem o reabre (`openHelper` e
`withTransaction`). Também deixa outro código recriar uma pasta no meio da troca (resíduos 2, 7 e 10).

**É finito?** Sim. Mas cada pasta tem 6 sinais de presença (guarda, lugar oficial, descarte, dois marcadores e o
diário), ou seja, 64 combinações resumidas em 9 linhas de tabela. Somam-se quatro fases, o temporário e os arquivos do banco.
Sem limite de falhas, a próxima rodada tende a achar outra combinação.

**Regra que proponho para qualquer opção (modelo de falhas):**

1. *Garantido (estado inteiro ou falha explícita):* app encerrado em qualquer ponto, disco cheio, operação de arquivo
   recusada, pacote inválido e queda de energia onde o sistema respeita a gravação forçada.
2. *Detectado quando possível, sempre sem apagar nada:* arquivo de controle ilegível ou estado contraditório.
3. *Fora da promessa:* arquivo já gravado que some ou muda sozinho durante a aplicação (disco com defeito ou alguém
   mexendo na área privada). Vira resíduo escrito, e não bloqueia merge.

## 3. As opções

| | A. Desenho atual | B. Geração e ponteiro | C. Só o banco troca, pastas só somam | **D. Aplicar na abertura (recomendada)** |
| --- | --- | --- | --- | --- |
| Ideia | Troca com o app vivo, guarda e desfazer | Um arquivo diz qual pasta de dados vale | Pastas nunca são removidas; a troca do banco é o ponto único | Pacote pronto ao lado; a abertura termina a troca |
| Estados gravados | 4 fases, 8 campos por pasta e 4 do banco, até 8 marcadores, descarte | 1 ponteiro, **permanente**, e uma lista por geração | 1 (o próprio banco), mais as preferências pendentes | 4 nomes de pasta e 1 lista que nunca é regravada |
| Pontos de prova | 48 na tabela da spec, parte deles da nuvem | cerca de 6 | cerca de 6, mais a troca de nomes | cerca de 8 |
| Estado misto possível? | Sim, entre as etapas; o desfazer resolve | **Não** | Não no banco e nas fotos; sim nas preferências | Sim, por instantes, com o app ainda sem abrir |
| Queda no meio | Desfaz na abertura | Vale a geração que o ponteiro disser | Antes: antigo. Depois: novo | Antes de "pronto": antigo. Depois: conclui |
| Espaço extra no pico | pacote + extraído + cópia do banco | pacote + extraído | pacote + extraído | pacote + extraído |
| Resíduos | 11 hoje | cerca de 3 | cerca de 4 | cerca de 5 |
| Aproveita do código / testes | 100% / 100% | 20% / 15% | 25% / 20% | 25 a 30% / 20 a 25% |
| Esforço | 1 PR pequeno, mais PR 3 e PR 4 já planejados | 4 a 5 PRs; cerca de 30 arquivos | 3 a 4 PRs | 3 PRs |
| Risco novo | Nenhum novo; fica o custo de manter | Ponteiro estragado impede **qualquer** abertura, para sempre | Reescrever caminhos dentro do banco | App impedido de abrir se a aplicação parar no meio |
| Portão do banco (PR 3) | Necessário, e disputa com o app vivo | Vira bloqueio fixo na abertura | Continua necessário | Vira bloqueio fixo na abertura |
| Diálogo de pendência (PR 3) | Necessário | Só para ponteiro ilegível | Raro | Necessário, só para aplicação parada |
| Duas restaurações (PR 3) | Trava do preparo à limpeza, inclusive na partida | Trava só no preparo | Trava do preparo à troca | Trava só no preparo; recusa se já há uma pronta |

As porcentagens são estimativas minhas. Os testes das peças locais são 141 (56 + 30 + 24 + 16 + 15). A maior parte
trata de diário, guarda, marcadores e desfazer, que só existem em A. Fora de A, aproveitam-se o cenário, as varreduras de queda
e "operação que mente", e os casos de pacote inválido. Os 12 testes de caracterização do PR 1 valem em todas.

"Espaço extra" não conta os dados atuais. Com um backup de 400 MB, o pico extra é de cerca de 800 MB em todas (o pacote
copiado e o extraído). Dá para reduzir apagando a cópia do pacote antes de reiniciar.

### A. Manter o atual com critério de parada

Corrigir os dois pontos da rodada 6: o desfazer imediato e a partida passam a separar "ausente" de "ilegível", no diário
e no temporário. Depois, adotar o modelo de falhas acima e trocar a revisão aberta por uma **enumeração completa** da
tabela, gerada por teste. Fecharia, creio, em um PR. O que falta depois não é pequeno: portão disputando com o app vivo,
medir `withTransaction`, a exclusão entre a restauração e a partida, e o diálogo. **Queda por etapa:** antes de `TROCANDO`, limpa;
de `TROCANDO` a `CONCLUIDA`, desfaz; depois, só limpa. Sobram os 11 resíduos (o 11 é da nuvem).

### B. Geração e ponteiro

Cada estado é uma pasta completa (`geracoes/7/` com banco e quatro pastas). Um arquivo-ponteiro, trocado por uma
renomeação, diz qual vale e só é lido na abertura. O estado antigo fica intacto até ser apagado. **Queda:** antes do
ponteiro vale a antiga; depois, a nova; nunca há mistura. É a opção mais forte na troca. Viabilidade real:

- **Room em outro caminho: parece viável.** O nome do banco pode ser um caminho absoluto: o Android 16 (API 36) aceita
  em `getDatabasePath`, e a biblioteca `sqlite-framework` 2.5.0 já usa isso no modo "sem backup". Conferi no código
  das duas. Falta testar com o Room, na API 26 e nas intermediárias.
- **Pastas: é o que pesa.** Há cerca de 75 usos de caminho fixo em cerca de 30 arquivos, mais 9 arquivos de
  preferências criados pelo atalho que grava em `files/datastore`. Esquecer um só faz a tela ler a geração velha.
- **Compatibilidade:** o `FileProvider` só libera `files/comprovantes` e `files/chamados`; o anexo de ausência ainda
  aceita caminho absoluto gravado no banco; `tools/db_manage.sh` e o nosso backup por adb usam `databases/` e `files/`.
- **Renomear `databases/` inteira:** não resolve, porque as pastas ficam em `files/`; seriam duas operações.
- **Link simbólico:** o Android permite criar, mas o `FileProvider` e as checagens de caminho do app comparam o caminho
  real. Suposição: quebrariam. Não recomendo.
- **O ponteiro é para sempre.** Hoje um controle estragado só importa durante a restauração. Aqui importa em toda
  abertura, para todo usuário que já restaurou uma vez.

Resíduos: ponteiro e gerações perdidos juntos; ponteiro ilegível; ponteiro que volta no tempo numa queda de energia.

### C. Só o banco troca; as pastas só recebem arquivos

As fotos do backup entram **antes**, sem apagar nem sobrescrever nada; a troca do banco, uma renomeação, é o ponto único.
**Queda:** antes dela, tudo antigo e algumas fotos a mais; depois, tudo novo. Seria a melhor opção se os nomes nunca
se repetissem, mas repetem:

- o logo é sempre `logo_emprego_<id>.jpg`, então o do backup e o atual disputam o mesmo nome;
- as preferências têm sempre os mesmos nomes e não podem "somar". Entre elas estão as marcas de migração já feita
  (`migracoes`): banco novo com marcas antigas pode pular um recálculo.

Resolver exige renomear arquivos e reescrever caminhos dentro do banco do pacote, e tratar as preferências como em D.
As fotos sem dono ficariam para a limpeza de órfãos, que hoje não cobre as quatro pastas do mesmo jeito.

**Variante: copiar os dados por SQL** (`ATTACH` numa transação) em vez de trocar o arquivo. O SQLite garante o
tudo-ou-nada do banco. Porém exige migrar o banco do pacote antes, copiar todas as tabelas na ordem certa e manter essa
lista a cada versão. E não resolve as pastas. A cópia nativa do SQLite (backup API) não aparece na API pública do Android
que consultei (API 36).

### D. Preparar com o app aberto, aplicar na abertura (recomendada)

Pasta de trabalho em `no_backup/restauracao_local/`. **O nome da pasta é o estado**; não há diário.

| Nome | Significa | Na abertura |
| --- | --- | --- |
| `preparando/` | Extraindo e conferindo. Nada oficial foi tocado | Apaga (é só cópia do backup) |
| `pronto/` | Pacote inteiro, conferido e gravado. Nada oficial foi tocado | Confere tudo de novo. Certo: renomeia para `aplicando/`. Errado: descarta o pacote, avisa, e o estado antigo segue |
| `aplicando/` | A troca começou | Continua até o fim |
| `aplicado/` | Tudo no lugar e conferido | Abre o app; apaga quando der |

1. **Preparo, app aberto:** extrai, valida, normaliza e grava a lista do pacote (cada arquivo e tamanho; do banco,
   também o hash). Pasta que o pacote completo não trouxe vira pasta vazia. Falhou? Nada mudou, e o app **segue
   funcionando, sem reiniciar**, porque o banco nunca foi fechado.
2. **Ponto de decisão:** renomeia `preparando/` para `pronto/` e reinicia.
3. **Aplicação, antes de `super.onCreate()`:** para cada item, move o antigo para `aplicando/antigo/` e o novo para o
   lugar oficial. O banco antigo vai com o `-wal` junto; os auxiliares saem primeiro, o arquivo principal por último.
4. **Fim:** confere tudo, renomeia para `aplicado/` e o app abre.

A regra de retomada tem três linhas por item, e não 64 combinações:

| O item ainda está em `aplicando/novo/`? | O lugar oficial | Ação |
| --- | --- | --- |
| Sim | qualquer coisa | Guarda o antigo, se houver; põe o novo. Se já há um antigo guardado **e** algo no lugar: falha |
| Não | confere com a lista do pacote | Feito |
| Não | não confere, ou não existe | Falha, sem apagar nada |

**Queda por etapa:** no preparo, vale o antigo; em `pronto/`, a abertura decide com tudo intacto; em `aplicando/`,
continua; em `aplicado/`, só limpa. Limpeza que não termina **deixa de ser falha**: o app abre normalmente.

**O que sai de cena:** desfazer automático, fechamento do banco, corrida do `openHelper` e do `withTransaction`, tela fechada
no meio da troca e preferências antigas regravadas por cima (D9).

**Resíduos:**

1. Pasta de trabalho perdida inteira durante a aplicação: a abertura seguinte não percebe. É o resíduo 5 de hoje.
2. Queda de energia em aparelho que não sincroniza pasta: o nome pode voltar no tempo. Como `antigo/` fica dentro da
   própria pasta, `preparando/` ou `pronto/` com `antigo/` dentro é contradição: falha, sem apagar nada.
3. Arquivo de foto estragado com o mesmo nome e tamanho: não é percebido. No banco é, pelo hash.
4. O que for registrado entre "pronto" e o reinício fica no estado antigo e é substituído. São instantes (hoje há 700 ms
   de espera para a mensagem); a tela tem de ficar bloqueada, mas uma tarefa de fundo pode gravar.
5. Aplicação que para no meio e não consegue continuar: o app fica bloqueado (seção 4).

## 4. Recomendação e o que eu não sei

**D em vez de A:** D nunca precisa provar o passado. A cópia antiga vira rede de segurança, e nenhum sucesso depende
dela. **D em vez de B:** B é mais elegante na troca, mas espalha a mudança por cerca de 30 arquivos e deixa um ponto
único de falha permanente. D não muda onde os dados moram. **D em vez de C:** evita mexer nos dados do pacote para
contornar nomes repetidos.

**O ponto fraco de D, sem rodeio:** se a aplicação parar no meio (por exemplo, o sistema recusar uma renomeação), o app
**não pode abrir**, senão o Room criaria um banco vazio ou leria dados misturados. O portão na fábrica do banco continua
necessário, mas como uma chave decidida uma vez na abertura. Widgets, lembretes e tarefas de fundo têm de respeitá-la.
A conferência completa em `pronto/`, antes do primeiro movimento, torna esse caso raro. Ele não some.

**O que precisa ser medido antes de confiar:**

| Não sei | Como verificar |
| --- | --- |
| Se sincronizar uma pasta funciona no Android real (o código trata como melhor esforço) | Teste no aparelho chamando a função atual e registrando se lança erro |
| Se renomear entre `no_backup/`, `files/` e `databases/` funciona em todo aparelho (suposição: mesma partição) | Mesmo teste, com uma pasta grande |
| Quanto dura a aplicação na abertura com ~400 MB de fotos (só renomeia e lista, mas o hash lê o banco inteiro) | Medir no aparelho. Importa porque um lembrete também pode iniciar o app |
| Se alguma biblioteca lê banco ou pastas antes de `Application.onCreate` (Firebase, anúncios e ML Kit iniciam antes; suposição: não tocam nos nossos arquivos) | Teste que registra os acessos na partida; se preciso, aplicar em `attachBaseContext` |
| Se o reinício atual (`exit(0)`) sempre encerra o processo e reabre o app | Repetir no aparelho. Se não reabrir, nada se perde: aplica na próxima abertura |
| Se o banco de um backup antigo migra sem erro (hoje a migração só roda depois da troca) | Opção: guardar `aplicado/antigo/` até a primeira abertura do banco dar certo (pergunta 3) |

## 5. Próximos passos da opção D

0. **PR #320:** fechar sem mesclar, com o motivo e link para este documento. A branch fica até o PR 2 novo entrar.
   Este documento e a spec revisada vão para a master em PR próprio, só de docs.
1. **Medição no aparelho** (sem PR): as quatro primeiras linhas da tabela acima. Se renomear ou sincronizar falhar, rever antes de
   codar.
2. **PR 2 novo, peças não ligadas** (400 a 500 linhas de código, 40 a 50 testes): estados por nome, lista do pacote,
   aplicação e retomada. O teste central enumera **todas** as combinações da tabela, com queda e recusa em cada
   operação. A revisão adversária recebe o modelo de falhas da seção 2 por escrito.
3. **PR 3 novo, ligação** (médio): `importarBackupCompleto` só prepara; aplicação antes de `super.onCreate()`; bloqueio
   na fábrica do banco; trava contra duas restaurações no preparo e recusa se já houver uma pronta. Cuidados:
   - o primeiro uso grava "onboarding concluído" **depois** de importar; em D isso tem de ir para o pacote ou para
     depois da aplicação;
   - o descarte das impressões digitais do backup, no pacote só com o banco, segue a mesma regra;
   - a exclusão de conta tem de apagar `restauracao_local/`, senão um pacote pronto traria os dados de volta.
4. **PR 4 novo, tela** (pequeno a médio): bloquear o voltar (P3), avisos e a tela de "restauração parada", com desenho
   aprovado antes do código. Teste no aparelho com o app encerrado no meio.

**Critério de parada:** o PR 2 fecha quando a enumeração passar e a revisão não achar defeito alto **dentro** do modelo
de falhas. Achado fora dele vira resíduo escrito. Defeito alto dentro do modelo em duas rodadas seguidas: parar de novo.

## 6. Perguntas que só o dono pode responder

1. **Qual desenho seguir?** D (recomendada); A, com o modelo de falhas e a correção dos dois pontos; ou B, se nunca haver
   mistura valer mexer em cerca de 30 arquivos.
2. **Muda a P2 de "desfazer e avisar" para "concluir e avisar"?** Concluir (recomendada, e condição de D): quem pediu a
   restauração recebe o backup, mesmo se o app cair. Manter "desfazer" leva de volta à opção A.
3. **Por quanto tempo guardar o estado antigo?** Até a primeira abertura do banco dar certo (recomendada): protege de
   migração que falha e ocupa o espaço por pouco tempo. Apagar logo libera espaço. Guardar por dias permitiria um botão
   "voltar atrás", mas ocupa até centenas de MB e é função nova.
4. **Se a aplicação parar no meio, o que a tela oferece?** "Tentar de novo" e "enviar diagnóstico", sem apagar nada
   (recomendada para começar). Um "voltar ao estado antigo" manual dá saída ao usuário, mas traz parte do desfazer de
   volta e pediria um PR a mais.
5. **Aceita o modelo de falhas da seção 2?** Sim (recomendada): é o que permite encerrar as revisões. Não: qualquer
   desenho continuará recebendo achados de perda dupla de arquivo.
6. **Fecha o #320 sem mesclar?** Sim, se escolher D, B ou C (recomendada): são cerca de 1.300 linhas que o app não usaria. A
   branch só é apagada com a sua confirmação.
