# Restauração local segura: preparar com o app aberto, aplicar na abertura (C-122)

Data: 2026-12-30, revisão 16 de 2027-01-02. Status: **aprovada pelo dono até a revisão 9**; na 10 e na 11, ele decidiu a regra
da P18 (duas vezes em 01/01/2027). O mecanismo, o valor da espera e o roteiro que aplicam a regra são proposta da revisão 11. A **medição curta** da
P18 foi feita em 01/01/2027 e não atingiu o critério de parada (seção 15.2); o dono decidiu começar o PR 3. A P19 está fechada e virou a C-137. As P20 a P22, sobre essa medição, foram respondidas em 01/01/2027, à tarde. Não há pergunta esperando resposta; seguem sem decisão uma correção preventiva (P39 e R14) e os R15 a R20, a rever no PR 5 (seção 19).
Decisões do dono incorporadas (seção 2); revisões adversárias do Codex, rodadas 1 a 6, incorporadas (seção 20). A revisão 3 cortou
mais do que acrescentou (seção 21); as revisões 4 e 5 aplicam as medições no emulador (seções 22 e 23); a 6 responde à rodada 5
(seção 24) e a 7, à rodada 6 (seção 25); a 8 traz o aparelho e as últimas medições do emulador (seção 26); a 9 aplica a decisão da P18
(seção 27), a 10, a medição e a revisão dela (seção 28), e a 11, a segunda medição e o reparo uma vez por processo (seção 29).
A 12 traz os mockups de T1 a T6, aprovados pelo dono em 01/01/2027, à tarde, e as 13 respostas dele (seção 30); não mexe na P18. A 13 registra a medição curta e essa decisão (seção 31). A 14 registra a P36, sobre a T1 com fonte 2,0× (seção 32). A 15 registra as P37 a P41, da revisão e da conferência do PR 3, e a conferência das cinco periódicas no app real (seção 33). A 16 registra a P42, as rodadas 1 e 2 da revisão do PR 4 e as provas no emulador (seção 34). M1, M2 e M4 foram medidas no
aparelho (P14) e o dono liberou o PR 1 (P17). Base de código: `master` em `3efdd2f2`, banco Room na versão 80,
`minSdk` 26, `targetSdk` 36. Substitui
`2026-12-29-c122-restauracao-local-segura-design.md` (desenho com guarda, diário e desfazer). A comparação entre
alternativas está em `2026-12-30-c122-revisao-de-desenho.md`, hoje só na branch `feat/c122-pr2-pecas-troca-segura`. Plano:
`docs/superpowers/plans/2026-12-30-c122-restauracao-local-aplicar-na-abertura.md`.

Caminhos de código são relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`. O desenho foi conferido por
leitura; nada dele tinha sido compilado nem testado quando foi escrito. As medições usaram um app à parte, em emulador e no aparelho do dono (seção 15). O que não foi
verificado está marcado **SUPOSIÇÃO** e listado na seção 16. Linhas de código citadas pela revisão 12 valem para a `master` em `2483f4da`. As citadas pela revisão 15 valem para a branch do PR 3 em `e1e807e2`; as do relógio trazem o caminho desde `wear/`.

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
5. Se cair no meio, a abertura seguinte continua do ponto em que está. Não há desfazer nem diário.
6. Se não conseguir continuar, o app não abre os dados, não apaga nada, notifica e mostra a tela de restauração parada,
   com duas ações: tentar de novo e enviar diagnóstico.

## 2. Decisões do dono

As de 1 a 7 e P1 a P12 são de 30/12/2026; P13 a P18, de 31/12/2026; a P18 foi revista duas vezes em 01/01/2027, as P20 a P22 são desse dia, à tarde, e a P19 é
desse dia. As P23 a P35 são as respostas às 13 perguntas dos mockups, na ordem delas, em 01/01/2027, à tarde. A P36 é do mesmo dia, à noite. Todas pela ferramenta de perguntas. As P37 a P41 são de 01/01/2027, da revisão e da conferência do PR 3. A P42 é de 02/01/2027, da revisão do PR 4.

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
| P2 | **Revista em 30/12/2026.** A tela de parada oferece só **"Tentar de novo" e "Enviar diagnóstico"**. "Voltar ao estado antigo", da resposta anterior, saiu desta frente (seção 3). No lugar fica a garantia: em Parada, `antigo/` e o pacote **nunca** são apagados |
| P3 | A migração do banco do pacote roda **no preparo, na cópia**, com o app aberto. Se falhar, a restauração é recusada antes do ponto sem volta (seções 6 e 12) |
| P4 | Se a aplicação parar com o app fechado, o app **notifica**; o toque abre a tela de parada (seção 8.5) |
| P5 | O aviso de conclusão é um **diálogo curto com "Entendi"**, com mockup aprovado antes do código |
| P6 | **Trava mínima com a nuvem**: com uma restauração local em preparo ou pronta, o botão de restaurar da nuvem fica indisponível, com explicação, e vice-versa. O código da restauração da nuvem não muda (seção 10) |
| P7 | Bloquear o voltar na restauração da nuvem vai para a **C-132**. Não entra nesta frente |
| P8 | Medições **no emulador já e no aparelho do dono depois**, com app de medição à parte, de pacote próprio (seção 15) |
| P9 | Chegada ou saída detectada pelo local durante a Parada é **descartada**. A notificação avisa que o registro automático está suspenso. Nenhum ponto é criado depois (seções 8.2, 8.3 e 8.5) |
| P10 | O apagamento, pelo Room/SQLite, de banco corrompido **em uso normal** é correção própria: **C-133**. Aqui fica só o que a restauração precisa (abertura conservadora, seção 7.4) |
| P11 | Se o app foi atualizado entre o preparo e a abertura, o pacote é **recusado**: o app abre com os dados de antes e pede para repetir a restauração (seções 7.2 e 12) |
| P12 | A notificação de restauração parada que a pessoa dispensou **volta na próxima partida em segundo plano**, sem arquivo de controle (seção 8.5) |
| P13 | Sobrou uma restauração que não foi adiante (`preparando/`) e o sistema se recusa a confirmar a pasta no disco: o app **não abre** e mostra a tela de parada (seções 7.2 e 7.3). Custo aceito: app bloqueado enquanto a recusa durar, com os dados intactos, mesmo que o preparo só tenha sido interrompido |
| P14 | M1, M2 e M4 são medidas **no aparelho do dono antes do PR 1**. Nenhum código de produção antes disso (seção 15). **Cumprida em 31/12/2026** |
| P15 | O `.db` solto continua aceito, mas a confirmação **avisa antes** que esse tipo de arquivo não pode ser conferido por inteiro e pode não ter os últimos registros (seções 6.3 e 14). **Ampliada pela P32:** o resto do texto também é corrigido |
| P16 | No primeiro uso, que hoje não tem confirmação, aparece uma confirmação **só quando o arquivo escolhido é um `.db` solto**, com o aviso da P15. Com ZIP nada muda ali (seções 6.3 e 14). **Ajustada pela P33:** o diálogo é o de "Importar", mas só com a pergunta e o aviso |
| P17 | **Aceitar o tempo medido no aparelho e começar o PR 1.** O caminho normal ficou abaixo de 2 s. Uma volta com migração na abertura, o caso do app atualizado durante uma Parada, levou 5.099 ms até a tela. O dono viu o número e decidiu seguir; o risco fica para o teste com lembrete real do PR 5 (seção 15.3) |
| P18 | **Revista de novo em 01/01/2027, à tarde: reparar uma vez por processo.** O agendamento das cinco tarefas periódicas permanentes é refeito só na **primeira abertura de tela de cada processo**, com um pequeno atraso, para não colidir com a tarefa que acabou de ser agendada. Voltar ao app com o processo vivo (câmera, seletor de arquivo, login, app bloqueado) não dispara de novo. Nada é gravado em disco. **Condição:** nova medição curta no emulador antes do PR 3 (seção 15.1). **Cumprida em 01/01/2027** (seção 15.2). **Motivo, medido:** na instalação nova, o reparo sem atraso deixou a tarefa sem trabalho em 3 de 10 voltas (API 26) e 2 de 13 (API 36), todas reparadas na abertura seguinte (seção 15.2). As duas filas avulsas não mudam: `REPLACE` só na partida que encontrou `restauracao_local/` (seção 8.6) |
| P18, respostas anteriores | 31/12/2026: reparar em toda partida. Caiu porque, na partida iniciada pelo trabalho da própria tarefa, o reparo a deixou sem trabalho em 2 de 10 voltas (API 26) e 2 de 9 (API 36). 01/01/2027, primeira revisão: "reparar só quando a pessoa abre o app". A revisão 10 aplicou isso com um mecanismo próprio dela, o reparo a cada vez que o app vem para a frente, sem espera. Caiu pelo motivo da linha acima |
| P18, empurrão | 01/01/2027: o empurrão usado no `JobScheduler` da API 36 é **aceito, com a ressalva escrita**: as células que dependem dele ficam como medidas "com empurrão" (seção 15.2) |
| P19 | 01/01/2027: os quatro backups automáticos e a consulta de chamados, que hoje usam `UPDATE` em toda partida, passam ao mesmo reparo, **em PR próprio, fora da C-122**. É a **C-137** do plano de correções. Nesta frente nada muda neles. Hoje qualquer partida repara um backup perdido; com o reparo da P18, ele esperaria a pessoa abrir uma tela. **Essa troca não está decidida:** fica para o planejamento da C-137 (01/01/2027, à tarde). Trazer números para essa decisão é proposta desta spec |
| P20 | 01/01/2027, à tarde: na instalação nova, a execução **interrompida com trabalho** é **aceitável, só registrar**. A medição conta quantas foram e segue; só perda de trabalho para o PR 3 (seção 15.1). No mesmo dia ele confirmou que isso vale em todas as etapas da medição e na conferência do PR 3 no app real |
| P21 | 01/01/2027, à tarde: o empurrão da API 36 **pode ser usado na medição curta, anotando onde foi usado**. São as células "com empurrão" (seção 15.1) |
| P22 | 01/01/2027, à tarde: **medir de propósito** uma entrega da tarefa perto do fim da espera de 10 s, **separada do critério de parada**. A perda nessa colisão provocada fica registrada como resíduo conhecido, não para o PR 3 sozinha, e o número volta ao dono (seção 15.1, etapa i) |
| P22, resultado | 01/01/2027, depois da medição curta: **o PR 3 começa** (opção "Começar o PR 3"). A colisão fica registrada como **não reproduzida, frequência de perda não medida** (seção 15.2) |
| P23 | T2: **sem data do backup** |
| P24 | T1: quando o aparelho não confirma a gravação (P13), **o mesmo texto dos outros motivos** |
| P25 | T1: **manter** "Anote seus horários para registrar depois." |
| P26 | T1: quando a nova tentativa falha, **avisar** "Tentamos agora e ainda não deu certo." (seções 9 e 14) |
| P27 | T1: o diagnóstico vai por **compartilhar, com o e-mail do suporte já preenchido**. Em app de e-mail o destinatário vem pronto; em outros, a pessoa escolhe o contato |
| P28 | T4: **"Toque para resolver" primeiro** no texto da notificação |
| P29 | T4: o ícone das notificações, hoje o robô do modelo do Android Studio, é **correção à parte, a C-144**. O PR 4 não espera por ela e usa o ícone de hoje |
| P30 | T5: a explicação é uma **linha fixa na seção** |
| P31 | T5: **mostrar o andamento** ao restaurar pela lista do aparelho. Acréscimo ao PR 5 |
| P32 | T6: **aviso mais texto corrigido** nas confirmações de "Importar" e da lista. O `.db` solto troca só o banco, e o texto de hoje diz que troca imagens e logos |
| P33 | T6 no primeiro uso: **só a pergunta e o aviso** |
| P34 | Falhas do preparo: **só a mensagem**, sem o prefixo "Erro ao importar pacote completo: " |
| P35 | T2 e T3: **mostrar "Concluindo…"** no botão depois do "Entendi" |
| P36 | T1 depois de uma nova tentativa que falhou, com fonte 2,0×: **"Aceitar que role"**. O aviso de não desinstalar pode precisar de rolagem nesse caso (seção 14) |
| P37 | Relógio com o portão fechado, duas respostas em 01/01/2027. Primeira: **"Telefone manda traços nesses campos"**. Segunda, depois de a implementação mostrar que o relógio pintaria os traços de vermelho: **"Mandar "--:--" agora e corrigir a cor depois"**. A cor é a **C-152** (seção 8.3) |
| P38 | 01/01/2027, sobre a publicação entre o PR 3 e o PR 4: **"Mesclar o PR 3 e não publicar até o PR 4"** (seção 8.3) |
| P39 | 01/01/2027, sobre o processo que nasce antes do desbloqueio: **"Reproduzir no emulador antes de decidir"**. Resultado: **não reproduzido** (seção 7.1, R14). A correção preventiva sugerida pela revisão não foi adotada nem decidida |
| P40 | 01/01/2027, sobre a falta de trabalho antes do reparo, no app real: **"Não conta; seguir"** (seção 15.2) |
| P41 | 01/01/2027, sobre o erro inesperado na partida: **"Seguir a spec: sem pasta, o app abre"** (seção 7.1) |
| P42 | 02/01/2027, sobre a lista do pacote ilegível em `aplicado/`: **"Manter como está (Recomendada)"**. No mesmo dia, já sabendo que `antigo/` é apagada no passo 1, confirmou: **"Manter e corrigir o texto (Recomendada)"** (seções 7.6 e 19) |

Da spec anterior continuam: bloquear o voltar durante a restauração **local**, sem mudar o visual, e pacote só com o banco
preserva as quatro pastas.

## 3. Objetivos e não objetivos

**Objetivos**

1. Falha ou queda antes de `pronto/`: estado antigo inteiro, e o app continua funcionando (exceção decidida na P13: o sistema
   recusa confirmar no disco o nome da sobra).
2. Queda depois de `pronto/`: a abertura conclui e avisa.
3. O app nunca abre com aplicação pendente ou parada. Nunca nasce um banco vazio no lugar do banco da pessoa.
4. "Restaurado" só é dito depois de o estado novo ter sido conferido no lugar oficial **e de o banco novo ter aberto**.
5. O estado antigo só é apagado depois disso.
6. Em Parada, o estado antigo e o pacote continuam no aparelho. A falha passageira se resolve tentando de novo. A falha
   definitiva **não tem saída dentro do app** nesta frente: os dados ficam guardados e o caminho é o diagnóstico (R5).

**Não objetivos**

- Mudar a restauração da nuvem (C-132) ou o formato do backup (`backup_type=meuponto_full_zip`, `version=1`).
- Mudar o esquema do banco. Não há migração nova.
- **"Voltar ao estado antigo"**, durante a Parada ou depois dela. Pode virar frente própria. Saiu porque obriga o app a
  deduzir, pelo que está em cada pasta, qual cópia é a antiga e qual é a nova: é a mesma dedução do passado que derrubou o
  desenho anterior em seis rodadas, e dois dos três apontamentos da rodada 2 do Codex estavam nela.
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

**Sincronizar é uma operação como as outras.** A recusa do sistema ao sincronizar uma pasta está na classe *Garantido*. Depois
de uma renomeação, ela é Parada, nunca só um registro (seção 7.3). O que o modelo garante depois de uma recusa:

| Situação | O que a partida seguinte lê | Por que está coberto |
| --- | --- | --- |
| Sem queda de energia | A renomeação feita | Ela continua visível para todo o sistema. É um estado das tabelas |
| Nova sincronização **aceita** | A renomeação feita, agora gravada | Sincronizar uma pasta grava o conteúdo atual dela, com tudo o que veio antes. É a mesma confiança da classe *Garantido* em qualquer outra gravação: "o sistema respeita a gravação forçada" |
| Queda de energia **enquanto a recusa dura** | A renomeação feita ou não feita | Os dois são estados das tabelas: é o mesmo caso da queda entre renomear e sincronizar |

O terceiro caso só tem dois resultados porque **há no máximo uma renomeação sem confirmação**: a próxima só acontece depois de a
sincronização ser aceita. A conferência estado por estado está na seção 7.3.

Fica **fora da promessa** o sistema que aceita o pedido e não grava, inclusive o que recusa uma vez e depois aceita sem ter
gravado (R2). Nenhum teste em aparelho prova o contrário, e nenhum aplicativo consegue se defender disso.

**A integridade do backup depende da origem.** A promessa contra pacote inválido vale por inteiro para o pacote ZIP. Para o `.db`
solto ela é menor, e a pessoa é avisada antes (P15, seção 6.3).

**Regra de corte.** Todo estado, pasta, arquivo de controle ou contador precisa dizer qual promessa desta seção deixaria de
valer sem ele. O que só dá conforto sai.

## 5. Onde fica cada coisa

```
no_backup/restauracao_local/
  preparando/ | pronto/ | aplicando/ | conferindo/ | aplicado/     <- o nome é o estado; existe no máximo um
    pacote.lista            lista do pacote; escrita uma vez, nunca regravada; em aplicado/, apagada depois das ações (7.6)
    novo/
      banco/meuponto.db     um arquivo só, sem auxiliares
      comprovantes/ logos/ chamados/ datastore/
    antigo/                 criada vazia no preparo, com antigo/banco/
      banco/meuponto.db (e -wal, -journal, -shm, se existirem)
      comprovantes/ logos/ chamados/ datastore/
      datastore-recriada-<n>/   só depois de uma Parada (seção 7.3)
```

`antigo/` nasce no preparo para que a aplicação não precise criar pasta: na abertura só há renomeações.

| Lugar | O que fica | Por quê |
| --- | --- | --- |
| `databases/` | `meuponto.db` e auxiliares | Não muda. Continua o caminho do Room, do backup por adb e do `tools/db_manage.sh` |
| `files/` | As quatro pastas | Não muda. O `FileProvider` e cerca de 75 usos de caminho continuam valendo |
| `no_backup/` | A pasta de trabalho | O sistema não a esvazia, como faz com `cacheDir`; não vai para o backup do Android; o projeto já guarda ali `MarcadorExclusaoConta`, e o WorkManager, o banco dele |
| `cache/` | Nada desta frente | O sistema pode esvaziá-la. SUPOSIÇÃO: em Android recente, renomear de `cache/` para `files/` também pode ser recusado por cota de projeto |

**Os cinco estados**

| Nome | Significa | Quem cria | O app abre? |
| --- | --- | --- | --- |
| `preparando/` | Nada oficial foi tocado e o pacote não está aprovado: em preparo, interrompido ou recusado | Preparo; ou renomeação de `pronto/` recusado | Sim, se o nome sincronizar; se não, Parada (P13) |
| `pronto/` | Pacote inteiro, conferido e gravado. Nada oficial foi tocado | Renomeação de `preparando/` | Não |
| `aplicando/` | A troca pode ter começado. **Ninguém abriu o banco novo** | Renomeação de `pronto/`, na abertura | Não |
| `conferindo/` | Tudo no lugar, conferido. O banco novo **pode ter sido aberto e migrado** | Renomeação de `aplicando/` | Não |
| `aplicado/` | O banco novo abriu e passou. Falta apagar o antigo, avisar e limpar | Renomeação de `conferindo/` | Sim |

`pronto/`, `aplicando/` e `conferindo/` são os **estados ativos**: enquanto um deles existir, o portão fica fechado, a não
ser que a própria abertura o leve a `aplicado/` ou o devolva a `preparando/`, com o nome novo sincronizado.

**Por que cada um fica**

| Fica | Promessa que cairia sem ele |
| --- | --- |
| `preparando/` | Pacote cortado por queda ou disco cheio seria tomado por pronto e aplicado |
| `pronto/` | Queda no fim do preparo não teria ponto de decisão. Separado de `aplicando/`, permite recusar o pacote e abrir o app com o estado antigo, sem deduzir se a troca começou |
| `aplicando/` | Queda no meio da troca abriria o app com estado misto |
| `conferindo/` | Antes de o banco novo abrir, ele é provado por hash e um auxiliar ao lado é defeito; depois, os bytes mudam e o `-wal` ao lado é dele e tem dados. Sem o nome, uma queda na conferência viraria Parada para sempre, ou um `-wal` alheio seria aceito |
| `aplicado/` | Não haveria prova de que o banco novo abriu: ou `antigo/` seria apagada cedo demais, ou o app nunca abriria. Guarda também o resultado até alguém vê-lo, porque a aplicação pode acontecer em segundo plano |
| `novo/` e `antigo/` | Sem elas a troca seria por cima, e uma recusa no meio perderia dado |
| `antigo/datastore-recriada-<n>` | Uma recusa passageira na troca de `datastore` viraria Parada para sempre, ou conteúdo seria apagado sem prova |
| `pacote.lista` | Pacote incompleto ou alterado não seria percebido, e as ações da seção 7.6 se perderiam numa queda |

Não há outro arquivo de controle: nem contador, nem marcador de aviso, nem registro próprio.

**Invariantes**

- `antigo/` com conteúdo só pode ser apagada dentro de `aplicado/`, e só depois de esse nome estar sincronizado.
- As ações da `pacote.lista` só rodam dentro de `aplicado/`. Em outro estado, a lista presente não é ação pendente (seção 7.6).
- **No máximo um nome existe por vez.** O preparo recusa se houver estado ativo. Se `preparando/` ou `aplicado/` sobrou,
  sincroniza `restauracao_local/`, apaga a sobra, sincroniza de novo e só então cria a pasta dele. Se não conseguir apagar ou
  sincronizar, falha sem começar. Ele só roda com o app aberto, ou seja, depois de o banco ter aberto.
- O `meuponto.db` **antigo** nunca fica no lugar oficial sem os auxiliares dele: é o primeiro a sair.
- Combinação que a sequência da seção 7.3 não produz é Parada: nada é movido nem apagado.

## 6. Preparo, com o app aberto

O banco em uso **não é fechado**. Cancelar ou falhar em qualquer passo até o 9 apaga `preparando/` e nada mudou.

| # | Passo | Detalhe |
| --- | --- | --- |
| 1 | Origem, trava e recusas | Lê o começo do arquivo e recusa o que não é ZIP nem banco SQLite, **antes de criar ou apagar qualquer coisa** (seção 6.3). Pega a trava (seção 10). Recusa se há estado ativo, exclusão de conta em andamento ou se `databases/meuponto.db` não existe. Sincroniza `no_backup/`, `files/` e `databases/`: se o sistema recusar, falha sem começar. Cria `preparando/` com `novo/` e `antigo/banco/` |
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
o Room confere a identidade do esquema ao abrir, e um banco que ele recusaria é descoberto aqui. O arquivo que a abertura
seguinte vai abrir já passou, byte a byte, pela mesma abertura neste aparelho.

No uso real o banco oficial sempre existe no passo 1: a navegação o consulta (`MainViewModel.isPrimeiraExecucao`) antes de a
pessoa chegar ao "Importar". Exigi-lo tira da troca o caso "não havia banco antigo".

A mensagem vem antes da renomeação de propósito. Hoje a espera de 700 ms (`BackupViewModel.solicitarReinicioAposRestauracao`)
ficaria dentro da janela em que algo gravado seria substituído. Assim a janela cai para o tempo de encerrar o processo.

Os passos 1 a 9 podem ser cancelados. O passo 10 roda em `NonCancellable`. Se a renomeação falhar, o pacote é apagado, o
app continua aberto e a mensagem diz que nada mudou.

**O que o passo 5 já barra.** `validarBancoSQLite` roda `integrity_check(1)`, mais severo que o `quick_check`: acusa também índice
que não combina com a tabela. Roda com o app aberto, fora do tempo da abertura. Recusa ainda banco ausente, de 0 byte ou de
versão 0. O pacote não traz auxiliares: a extração só aceita o nome `meuponto.db` para o banco.

**O passo 7 não confia no fechamento.** No aparelho (API 37), depois de `wal_checkpoint(TRUNCATE)` e `close()` sobraram ao lado do banco um
`-wal` de 0 byte e um `-shm`; nos emuladores (API 36 e 26), só o `.db`. Por isso o passo confere e remove os auxiliares ele mesmo, em vez
de supor que fechar os apaga. Sem isso, `pronto/` seria recusado por ter auxiliar ao lado (seção 7.2). O PR 2 testa com os dois
arquivos postos ali.

**Sincronização recusada no preparo.** Aqui o app está em uso e não existe Parada. Nos passos 1 a 9 é falha do preparo, como
qualquer outra: nada mudou. No passo 10, com a renomeação já feita, `pronto/` existe: o processo é encerrado do mesmo jeito. A
abertura sincroniza o nome antes de tudo e, se a recusa continuar, é Parada, com nada oficial tocado. Desfazer a renomeação
seria outra operação que também pode ser recusada.

O passo 1 já pede a sincronização das pastas oficiais para que um aparelho que nunca a aceite seja descoberto antes do ponto
sem volta. Sem isso, toda restauração nele terminaria em Parada. A pessoa vê uma mensagem própria (seção 14).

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
criadoEm=<data do backup>          (opcional; o preparo não grava e nenhuma tela mostra, P23)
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

As linhas `aoConcluir` só valem com `aplicado/` (seção 7.6). A lista completa dentro de `preparando/` não autoriza nada.

O leitor do `formato=1` nunca é removido do app: uma aplicação parada pode ser retomada por uma versão mais nova.

### 6.3 Que arquivo é este: ZIP, `.db` solto ou outra coisa

Quem decide é o **começo do conteúdo**, não o nome. A leitura acontece no passo 1 do preparo.

| Começo do arquivo | Tratamento |
| --- | --- |
| `PK`, como hoje | Pacote ZIP: segue o preparo |
| O cabeçalho do SQLite, de 16 bytes | `.db` solto: segue o preparo como `SO_BANCO` |
| Arquivo vazio | Recusa com `ARQUIVO_VAZIO`, que já existe |
| Qualquer outra coisa, ou menor que o cabeçalho | Recusa com `ZIP_INVALIDO` ("Arquivo ZIP inválido ou incompleto"), que já existe |

- **As duas recusas não deixam estado parcial.** `preparando/` não é criada, uma sobra anterior não é apagada, a trava fica livre e o
  app continua em uso.
- **Começo certo e conteúdo ruim é outro caso.** ZIP sem manifesto, ou banco danificado depois do cabeçalho, falha nos passos 3 a 7:
  `preparando/` é apagada e nada mudou.
- O texto da nuvem para arquivo inválido não serve aqui: ele fala em "arquivo baixado".

**O que dá para provar em cada origem**

| Origem | O que é conferido | O que não se prova |
| --- | --- | --- |
| Pacote ZIP | Fim do arquivo e quantidade de entradas, CRC de cada entrada, manifesto, cabeçalho, versão e esquema do banco, `integrity_check` e o hash do que foi preparado. Prova que o pacote está inteiro, como foi gerado | Que o app que o gerou incorporou o `-wal`: hoje a geração segue mesmo se o checkpoint falhar (leitura de `exportarBackupCompleto`, não testado; R11, C-135). Que o nome de cada entrada é o original: o CRC cobre só o conteúdo (R13) |
| `.db` solto | Cabeçalho, versão, esquema, `integrity_check` e o hash do que foi preparado | Que o arquivo está completo. Se foi copiado sem o `-wal` dele, os últimos registros faltam e nada acusa (R11) |

**O aviso do `.db` solto (P15, P16, P32, P33).** Aparece em três lugares, com os textos da seção 14:

| Lugar | `.db` solto | ZIP |
| --- | --- | --- |
| Confirmação de "Importar" e da lista do aparelho | O aviso, e o texto corrigido: só os dados são trocados; imagens, logos e preferências ficam | Como hoje |
| Primeiro uso, que não tem confirmação hoje | O diálogo de "Importar", só com a pergunta e o aviso | Sem confirmação: o preparo começa logo depois da escolha, como hoje |

A tela lê o começo do arquivo **antes de mostrar a confirmação**, com a mesma função do passo 1 (`reconhecerOrigem`). A pessoa ainda
pode cancelar, e nada foi criado: no primeiro uso, ela volta à mesma tela. A lista do aparelho também chega aqui: ela aceita arquivos
`meuponto_backup_*.db` (`BackupRepositoryImpl.kt:892-894`).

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

- Não há Hilt, Timber nem Crashlytics. O registro vai para `android.util.Log`, e o motivo da Parada fica na memória do
  processo, para a tela e o diagnóstico.
- A parte que move arquivos usa só `java.io`/`java.nio`. SQLite só é aberto na conferência (seção 7.4), com `conferindo/`
  no disco.
- `getApplicationContext()` devolve nulo aqui: a `Application` ainda não foi publicada (`ContextImpl`, SDK 36). Todo código
  desta fase recebe o `base` e não pede o contexto da aplicação. O `Room.databaseBuilder` 2.7.0 não o pede (bytecode).
- Todo `Throwable` é capturado, inclusive falta de memória. Sem estado ativo, o app abre; com estado ativo, vira Parada
  **na mesma partida**. No erro inesperado, "sem estado ativo" quer dizer **pasta de trabalho comprovadamente ausente** (P41): o código confere se `restauracao_local/`
  existe. Se não existe, o app abre, e o erro fica registrado em `android.util.Log`, pelo tipo e sem a mensagem dele; falhar ao registrar não muda a decisão. Se existe, mesmo vazia (R15), ou se não dá para saber (a consulta ou a montagem do caminho falhou, ou não se confirmou o desbloqueio do
  aparelho), é Parada. Se a consulta ou a montagem do caminho **lançou** (a montagem inclui a conferência do desbloqueio, que lança com o aparelho bloqueado), o detalhe traz as duas causas, sem a mensagem delas; se a consulta respondeu sem provar a ausência, traz só o erro original. Com o estado já identificado, é Parada sem nova consulta. `preparando/` não é estado ativo, mas a recusa em sincronizar o nome dele também é Parada (seção 7.3, P13).
- Pasta de trabalho que existe mas não pode ser listada fecha o portão: "não dá para ver" não é "não existe".
- Sem pasta de trabalho, o custo é uma consulta ao disco.

**Aparelho reiniciado e ainda não desbloqueado.** `FirebaseMessagingService` e `FirebaseInitProvider` podem iniciar o
processo antes do primeiro desbloqueio, quando os arquivos do app não estão acessíveis. Se `UserManager.isUserUnlocked` for
falso, o portão fecha com o motivo `AGUARDANDO_DESBLOQUEIO`, sem notificar; a primeira tela aberta reinicia o processo.
SUPOSIÇÃO (S12): na prática o processo não nasce antes do desbloqueio.

*O que a revisão do PR 3 levantou (hipótese, leitura de código).* Se o processo nascer assim, por um componente `directBootAware` de biblioteca, o portão fica
fechado nele. Se o `BOOT_COMPLETED` chegar depois do desbloqueio **no mesmo processo**, `ReagendarLembretesReceiver` retorna sem rearmar os lembretes.

*O que foi observado (emulador, API 36, 01/01/2027, P39): não reproduzido.*

- Com PIN e o aparelho reiniciado e bloqueado, o processo não nasceu sozinho, conferido cerca de 1 min depois.
- Nenhuma tentativa pelo shell o criou: broadcasts, serviços não exportados, providers e `run-as`. **Não foram tentados** root nem push real de FCM.
- Depois do desbloqueio, o `BOOT_COMPLETED` criou um processo **novo**, com o portão aberto, e o app abriu sem queda.
- O emulador da API 26 usa criptografia de disco inteiro, sem direct boot: o caso não se aplica a ele.

A hipótese não está provada nem descartada. Fica como risco não reproduzido (R14), sem mudança de código.

### 7.2 Decisão pelo nome da pasta

Com `preparando/` ou um estado ativo no disco, a partida **começa sincronizando `restauracao_local/`**, para o nome lido valer
também depois de uma queda de energia. Recusa é Parada (seção 7.3).

| Encontrado | Ação | O app abre? |
| --- | --- | --- |
| Nada, ou a pasta de trabalho vazia | Nada. Pasta vazia: só o passo 4 da seção 7.6 | Sim |
| `preparando/` | Só a sincronização do nome. **Se for recusada, Parada (P13)**. A `pacote.lista` não é lida, mesmo completa. Aviso de não concluída e limpeza ficam para depois (seção 7.6) | Sim, estado antigo, se o nome sincronizar |
| `pronto/`, tudo confere | Renomeia para `aplicando/` e aplica | Sim, no fim |
| `pronto/`, algo não confere ou não pode ser lido | Renomeia para `preparando/` e sincroniza. **Se uma das duas falhar, Parada** | Sim, estado antigo |
| `aplicando/` | Continua a aplicação (seção 7.3) | Sim, no fim |
| `conferindo/` | Abre e confere o banco novo (seção 7.4) | Sim, se passar |
| `aplicado/` | Nada; limpeza, ações e aviso ficam para depois | Sim |
| Qualquer outra coisa: dois nomes, nome desconhecido, ou `preparando/` ou `pronto/` com algo dentro de `antigo/` | Parada, nada é movido nem apagado | Não |

O pacote recusado precisa sair do nome `pronto/` antes de o app abrir. Se ficasse, uma falha passageira de leitura o
recusaria hoje e ele seria aceito amanhã, por cima dos pontos registrados no intervalo. `preparando/` diz exatamente o que
ele é: nada oficial foi tocado e o pacote não está aprovado.

A conferência de `pronto/`: lista inteira; `formato` conhecido; `app` e `user_version` da lista **iguais** aos do app instalado
(P11, seção 12); tamanho e SHA-256 do banco, sem auxiliares ao lado; e, em cada pasta, exatamente os arquivos da lista, com
os tamanhos certos. O `app` é o `versionCode`. Uma compilação diferente com o mesmo `versionCode` e a mesma versão do banco
passa. É um limite conhecido, sem efeito nos dados: o esquema é o mesmo.

### 7.3 A troca, um item de cada vez

Ordem: **banco, `comprovantes`, `logos`, `chamados`, `datastore`**. `datastore` por último porque é a pasta em que
bibliotecas escrevem se o app ficar parado. Em `SO_BANCO` só há o banco.

**Regra única.** As tabelas "combinações válidas" abaixo foram tiradas da sequência: o começo, mais o que existe depois de
cada renomeação. São **fechadas**. Todo o resto é Parada, sem mover nem apagar nada. Vale também entre itens: um item só pode
ter saído do começo se todos os anteriores estiverem trocados, e `antigo/` só pode conter os itens da lista e as
`datastore-recriada-<n>`, nas condições escritas abaixo.

**O que conta como existir.** Nas tabelas, "não" e "nada" querem dizer que o nome não existe. Uma pasta **vazia** existe, e um
arquivo no lugar de uma pasta também. A única pasta vazia esperada em `antigo/` é `antigo/banco/`, que nasce no preparo.

**O destino é conferido antes de mover.** Logo antes de cada renomeação, o destino não pode existir; se existir, é Parada. O
sistema não faz essa defesa: arquivo sobre arquivo e pasta sobre pasta vazia **substituem o destino sem erro**, mesmo com
`ATOMIC_MOVE` (M3, API 26 e 36). As tabelas já exigem o destino livre; a conferência garante que uma leitura errada delas não
apague nada.

#### Banco: uma operação só, em etapas

O banco antigo são até quatro arquivos e não há como movê-los numa renomeação só. Renomear a pasta `databases/` inteira
levaria junto bancos de bibliotecas; incorporar o `-wal` antes exigiria abrir um banco que pode ser justamente o que está
danificado. Por isso o conjunto é tratado como **uma operação com etapas**, e a etapa é lida do disco.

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

**Combinações válidas do banco.** `meuponto.db` está em `novo/banco/` (N)? No lugar oficial (L)? Em `antigo/banco/` (A)?

| Etapa | N | L | A | Auxiliares | Ação |
| --- | --- | --- | --- | --- | --- |
| **B0, intacto** | Sim | Sim | Não | Nenhum em A | Move `meuponto.db` para `antigo/banco/` |
| **B1, saindo** | Sim | Não | Sim | Algum em L; todos os que estão em A vêm antes, na ordem, dos que estão em L | Move o próximo |
| **B2, vazio** | Sim | Não | Sim | Nenhum em L | Põe o novo |
| **B3, trocado** | Não | Sim, confere por hash | Sim | Nenhum em L | Feito |

Exemplos do que cai na Parada: N, L e A ao mesmo tempo (alguém criou um banco com o portão fechado); o mesmo auxiliar em L e
em A; auxiliar em A com o principal ainda em L; `meuponto.db` fora de N e de L; ou fora de L e de A.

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

**Combinações válidas de cada pasta**

| Etapa | Em `novo/`? | No lugar oficial | Em `antigo/`? | Quem produz | Ação |
| --- | --- | --- | --- | --- | --- |
| **P0, intacta** | Sim | Algo | Não | Começo | Guarda em `antigo/` |
| **P0, não existia** | Sim | Nada | Não | Começo, em aparelho que nunca usou a pasta | Põe a nova |
| **P1, guardada** | Sim | Nada | Sim | Guardar | Põe a nova |
| **P1, recriada, só `datastore`** | Sim | Algo | Sim | Guardar, Parada, e uma biblioteca escreve no processo parado | Move para `antigo/datastore-recriada-<n>`, no primeiro número livre |
| **P2, trocada** | Não | Confere | Sim ou não | Pôr a nova; o "não" é de quem não tinha a pasta | Feito |

O resto é Parada: em `comprovantes`, `logos` e `chamados`, algo nos três lugares; em qualquer pasta, item fora de `novo/` que
não confere ou não existe no lugar oficial.

| Queda depois de | Lugar oficial | `antigo/` | `novo/` | Próxima abertura |
| --- | --- | --- | --- | --- |
| Nenhuma | antiga | — | nova | P0: guarda |
| Guardar | — | antiga | nova | P1: põe a nova |
| Guardar `datastore`, seguida de Parada em que uma biblioteca recria a pasta | recriada | antiga | nova | Recriada vai para `antigo/`; põe a nova |
| Mover a recriada | — | antiga e recriada | nova | P1: põe a nova |
| Pôr a nova | nova | antiga | — | P2: feito |

**Quem recria `files/datastore`.** Não é a aplicação: ela termina antes dos provedores. É o processo que **fica vivo depois
de uma Parada**, em que o Firebase e o Glance escrevem ali. O caso não era só da volta: se o sistema recusar "pôr a nova"
logo depois de "guardar", a recusa seguinte já encontra a pasta recriada. Tratá-lo como Parada tornaria permanente uma recusa
passageira.

**Por que a linha "recriada" não deduz o passado.** A nova está em `novo/`, então nunca foi posta; a antiga está em
`antigo/`, então já foi guardada. O que está no lugar oficial não é nenhuma das duas. Com o portão fechado nenhum código do
app grava ali: é estado de biblioteca escrito durante a Parada. Mesmo assim nada é apagado nesse momento. Ele vai para
`antigo/`, que só é apagada em `aplicado/`, depois de o banco novo abrir. Se a pasta antiga **não existia** e uma biblioteca
a criou durante a Parada, ela é lida como P0 e vai para `antigo/`: nada se perde.

**Quantas `datastore-recriada-<n>` pode haver: zero, uma ou várias.** As três são estados previstos. Cada recusa em "pôr a nova" pode
deixar mais uma.

- **Não entram na decisão.** A etapa sai só das três colunas da tabela. Quantas recriadas existem e que números têm não muda a ação.
- **Onde podem existir.** Só com `antigo/datastore` presente, em pacote `COMPLETO` e de `aplicando/` em diante. Recriada sem
  `antigo/datastore`, ou em `SO_BANCO`, é Parada. Em `preparando/` e `pronto/`, `antigo/` só tem a pasta vazia `antigo/banco/`, e qualquer recriada é Parada (seção 7.2). Em
  `aplicado/`, a limpeza pode ter deixado qualquer parte delas, e isso não é conferido.
- **Nome.** `<n>` é um inteiro a partir de 1, sem zero à esquerda. Outro nome parecido é Parada.
- **Próximo nome.** O primeiro `<n>` cujo nome não existe, contado no disco na hora de mover. Não é guardado. Se houver queda na
  escolha, a retomada recalcula: ou a pasta já foi movida e ocupa o nome, ou não foi e o mesmo nome está livre.
- **Conferência.** O conteúdo delas não é conferido nem comparado. Nada as junta nem as apaga antes de `aplicado/`.

Com `k` recriadas já guardadas (`k` = 0, 1 ou mais):

| Queda ou recusa em | Lugar oficial | Recriadas | Próxima abertura |
| --- | --- | --- | --- |
| Guardar a antiga, recusado ou não feito | A antiga | nenhuma | P0, intacta: guarda |
| Guardar a antiga, feito; ou pôr a nova, recusado ou não feito; sem biblioteca escrevendo depois | Nada | `k` | P1, guardada: põe a nova |
| O mesmo, e uma biblioteca recria a pasta na Parada | Algo | `k` | P1, recriada: move para o próximo nome |
| Mover a recriada, recusado ou não feito | Algo | `k` | P1, recriada: escolhe o mesmo nome e move |
| Mover a recriada, feito | Nada | `k + 1` | P1, guardada: põe a nova |
| Mover feito, sincronização recusada, e uma biblioteca recria a pasta | Algo | `k + 1` | P1, recriada: sincroniza, move para o nome seguinte |
| Pôr a nova, feito | A nova | `k` | P2: feito |
| Apagar `antigo/`, já em `aplicado/` | A nova | Qualquer parte delas | Apaga o resto |

Logo depois de guardar a antiga, `k` é zero. Na linha do mover com sincronização recusada, uma queda de energia pode desfazer o mover, a
recriação ou os dois. O lugar oficial fica com algo ou com nada, e a última recriada existe ou não: as quatro combinações são linhas
desta tabela.

**Limpeza.** Apagar `antigo/` leva todas de uma vez. É repetível: se parar no meio, a próxima partida apaga o que sobrou, sem precisar
saber quantas eram.

**Conferência do que já foi movido.** Banco: tamanho e SHA-256. `comprovantes`, `logos` e `chamados`: todo arquivo da
lista presente com o tamanho certo. `datastore`: a pasta existe e tem os arquivos da lista; o tamanho não conta, porque
uma biblioteca pode ter regravado um deles durante a Parada. Arquivo a mais não é falha nas pastas.

**Renomeação durável.** Usa `Files.move` com `ATOMIC_MOVE`, que lança o motivo da recusa, em vez de `File.renameTo`, que
só devolve `false`. Depois sincroniza a pasta de destino e a de origem, antes da próxima renomeação. Não há plano B de
copiar e apagar: se o sistema recusar a renomeação, é Parada.

**Sincronização recusada depois de renomear é Parada.** O sistema aceita sincronizar pasta em `no_backup/`, `files/` e
`databases/` (M1, emuladores API 26 e 36), então a recusa é uma falha de verdade. Seguir em frente deixaria a ordem das
renomeações sem garantia numa queda de energia. Nada é movido de volta nem apagado.

Nesse caso, e também numa queda entre renomear e sincronizar, o disco **já mostra a renomeação feita**, e as tabelas mandam ir
para a próxima. Por isso a sincronização é refeita antes:

| Encontrado na partida | Sincroniza antes de qualquer outra coisa | Se o sistema recusar |
| --- | --- | --- |
| `preparando/`, `pronto/`, `conferindo/` | `restauracao_local/` | Parada |
| `aplicando/` | `restauracao_local/`, `databases/`, `files/`, `novo/`, `novo/banco/`, `antigo/` e `antigo/banco/` | Parada |
| `aplicado/` | `restauracao_local/`, antes de apagar `antigo/` (seção 7.6) | O app abre e `antigo/` fica para a próxima partida |

- **Por que `preparando/` entra.** O nome pode ter vindo de um pacote recusado. Se o app abrisse sem ele estar garantido, uma
  queda de energia poderia trazer `pronto/` de volta, e o pacote seria aplicado por cima dos pontos novos. O dono aceitou o custo
  (P13).
- **Por que `aplicado/` não fecha o portão.** Se o nome voltar a `conferindo/`, a abertura só confere de novo um banco que já
  passou. Nada se perde, desde que `antigo/` ainda não tenha sido apagada: ela espera a sincronização aceita
  (seção 7.6). A falta de `pacote.lista` não atrapalha: em `conferindo/` ela não é lida.
- A regra é a mesma em toda partida: não há marca de "falta sincronizar".

**Uma renomeação a menos é sempre um estado previsto.** Se a energia cair enquanto a recusa dura, o disco pode voltar ao estado
de antes da última renomeação. Conferido nas tabelas, caso a caso:

| Última renomeação, sem confirmação | Estado se ela se perder | Onde está previsto |
| --- | --- | --- |
| Banco, 1 a 5 | A linha anterior: B0, B1 ou B2 | Tabela de queda do banco |
| Guardar uma pasta | P0, intacta | Tabela das pastas |
| Mover a recriada | P1, recriada | Idem |
| Pôr a nova | P1, guardada; ou P0, não existia | Idem |
| `preparando/` para `pronto/` | `preparando/` completo | 7.2: o app abre com o estado antigo e avisa |
| `pronto/` para `preparando/` | `pronto/` | 7.2: confere de novo. O app não abriu no intervalo |
| `pronto/` para `aplicando/` | `pronto/` | 7.2: nada foi movido |
| `aplicando/` para `conferindo/` | `aplicando/` com tudo trocado | B3 e P2. O banco novo ainda não foi aberto: o hash confere |
| `conferindo/` para `aplicado/` | `conferindo/` | 7.4: confere de novo, mesmo que o app já tenha gravado no banco |

O que uma biblioteca escrever em `datastore` durante a Parada não cria caso novo: ou cai na linha "recriada", ou fica dentro da
nova, cujo tamanho não é conferido.

**Limite.** A M1 prova que o sistema aceita o pedido, não que os dados resistem a uma queda de energia. O que o desenho espera do
sistema está escrito em um lugar só, a S21: a sincronização aceita grava a pasta como está, e a renomeação entre duas pastas
volta inteira ou não volta. Se isso falhar, é o R2.

**Fim da troca.** Confere todos os itens, sincroniza e renomeia `aplicando/` para `conferindo/`.

### 7.4 Conferência do banco novo, antes de o portão abrir

Ainda em `attachBaseContext`, com `conferindo/` no disco e o portão fechado:

1. `databases/meuponto.db` existe e começa com o cabeçalho do SQLite. Sem isso, Parada: abrir criaria um banco vazio.
   O passo também recusa arquivo de 0 byte, que não tem cabeçalho.
2. Abre pelo Room, no caminho oficial, com a **abertura conservadora**. Se a versão for menor que a do app
   (só com o app atualizado durante uma Parada, seção 12), migra aqui.
3. `PRAGMA quick_check(1)` devolve `ok`, `user_version` é a do app e uma leitura de `empregos` responde.
4. `wal_checkpoint(TRUNCATE)` e fecha. O checkpoint não concluído não é falha: o `-wal` é do banco novo e fica com ele. Também aqui o
   fechamento pode deixar `-wal` vazio e `-shm` (visto no aparelho, API 37): são normais em `conferindo/`, e nada exige que sumam.
5. Renomeia `conferindo/` para `aplicado/`. **Só aqui o portão abre.** Se a renomeação ou a sincronização dela
   falhar, Parada. No segundo caso o nome no disco já é `aplicado/`, mas o portão desta partida fica fechado. "Tentar de novo"
   abre o app mesmo que a recusa continue: a partida que renomeia não segue sem a confirmação, mas a seguinte encontra o banco
   já aprovado e só adia apagar `antigo/`.

O Room do Hilt é criado depois, em `onCreate`, como sempre. As duas instâncias nunca existem ao mesmo tempo.

**Abertura conservadora.** Usada aqui e no preparo. É o mesmo `MeuPontoDatabase` com as mesmas `MIGRATIONS`, montado por
uma função comum a `DatabaseModule`, com quatro diferenças:

| Diferença | Por quê |
| --- | --- |
| Sem `fallbackToDestructiveMigrationOnDowngrade`. **Regra normativa: nem aqui nem na função comum** | Versão maior vira erro, não tabelas apagadas. Com a opção, o banco é esvaziado **mesmo com as outras três diferenças** (S15, abaixo) |
| `onCorruption` não apaga | O padrão do `SupportSQLiteOpenHelper.Callback` **apaga o arquivo do banco** quando o SQLite acusa corrupção, e o Room não o substitui (bytecode de `sqlite` 2.5.0 e `room-runtime` 2.7.0). **Na mesma abertura** nasce um banco vazio, com o esquema criado, e ela responde "ok" (S15, API 26 e 36: 5.000 linhas viraram 0, com `quick_check` "ok"). O estado antigo seria apagado em seguida |
| `allowDataLossOnRecovery` sempre falso | É o segundo lugar em que a biblioteca apaga o banco quando a abertura falha (bytecode de `sqlite-framework` 2.5.0) |
| `onCreate` lança | Só é chamado para banco sem versão. Aqui isso nunca é legítimo |

As três últimas são um embrulho na fábrica do `openHelper`. A primeira não é: o embrulho não a substitui. A opção fica só em
`DatabaseModule`, acrescentada depois da função comum.

**Medido com um banco de versão 99** (emuladores API 36 e 26, 3 voltas por caso, resultado igual nas duas):

| Embrulho | Com a opção | Sem a opção |
| --- | --- | --- |
| Nenhum, só `onCorruption` ou completo | Esvaziado na abertura, de 5.000 para 0 linhas, e **a conferência passa** | A abertura falha, arquivo intacto |

**Versão do Room.** O catálogo (`gradle/libs.versions.toml`) declara 2.6.1, mas em execução o app usa `room-runtime` 2.7.0 e
`sqlite-framework` 2.5.0 (relatório das medições; o `work-runtime` 2.11.1 já pede o Room 2.7.0). Toda citação de versão nesta
spec é a de execução. Se ela mudar, os testes da abertura conservadora precisam continuar passando.

**A abertura conservadora é a única barreira contra o banco esvaziado.** São duas partes: o embrulho, contra o banco danificado, e a falta da
opção acima, contra a versão maior. Um banco esvaziado passa em todo o passo 3: `quick_check`, versão e leitura de `empregos`. Não
há segunda abertura que perceba o dano, então as duas partes valem desde a **primeira** abertura, no preparo e aqui. Versão maior também é
recusada antes de abrir (passo 5 do preparo e `pronto/`), mas um app trocado por versão mais antiga com `aplicando/` no disco chega até aqui (seção 12).

**Medido com o embrulho completo e sem a opção** (S15, emuladores API 26 e 36, 20 danos ou erros provocados em cada):

- Nenhum caso apagou nem esvaziou o arquivo, e nenhum banco vazio passou.
- Folha danificada, de tabela ou de índice: o banco abre e o `quick_check` acusa. É Parada, com o arquivo intacto.
- Banco sem versão, com ou sem dados: o `onCreate` lança e a abertura falha.
- Quatro tipos de banco **errado** passam, porque o `quick_check` não os vê. Quem os barra são passos anteriores:

| Banco errado | O que o barra | O que sobra |
| --- | --- | --- |
| Texto de uma linha trocado | Na extração, a soma de verificação (CRC) de cada entrada do ZIP, que o `ZipInputStream` confere no fim da leitura. Depois do preparo, o SHA-256 da lista, em `pronto/` (7.2) e em B3 (7.3) | Dano anterior ao backup, ou num `.db` solto, que não tem CRC (R11) |
| Índice que não combina com a tabela | `integrity_check` no passo 5 do preparo. Depois, o mesmo SHA-256 | Nada dentro do modelo |
| `-wal` de outro banco ao lado | A extração só aceita `meuponto.db`. O passo 7 do preparo remove os auxiliares. `pronto/` com auxiliar é recusado. O banco novo só entra com o lugar limpo (B2), e B3 exige nenhum auxiliar | Nada dentro do modelo |
| `-wal` do próprio banco estragado | O passo 7 deixa o pacote inteiro num arquivo só, sem `-wal`, e o SHA-256 o confere. O `-wal` que nasce em `conferindo/` só tem o que a própria conferência gravou: perdê-lo só repete a migração, se houve uma | `.db` solto copiado sem o `-wal` dele: as linhas que estavam ali já não vieram (R11) |

**Por que a abertura continua com `quick_check`.** Dos quatro, o `integrity_check` acusaria só o índice, que o preparo já
barra. Custaria tempo na abertura, com o app fechado, e não foi medido (o `quick_check` leva cerca de 50 ms com 105.000 linhas).

**Arquivo que sobra de uma abertura que falhou.** Abrir banco ausente ou de 0 byte com o embrulho falha e deixa um arquivo de
12.288 bytes no lugar (S15). O fluxo não chega lá: o passo 5 do preparo e o passo 1 daqui recusam os dois antes de abrir. Se
mesmo assim o arquivo existisse, ele não tem versão: na medição, abri-lo de novo falhou nas duas tentativas
seguintes, sem mudar o arquivo. Em `conferindo/` seria Parada de novo; em `aplicando/`, o hash não confere e também é Parada. Nunca passa por banco bom.

Os testes de unidade do PR 1 repetem esses casos no código do app: a medição foi feita no app à parte, com embrulho próprio.

Sem o embrulho, um banco com folha danificada é acusado pelo `quick_check` e **apagado na leitura seguinte**. É o que o app faz
hoje em uso normal, e é da C-133 (P10, R9).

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
passageira se resolve com "Tentar de novo". Falha definitiva não tem saída dentro do app (R5), e por isso o preparo faz antes
esta mesma abertura: o banco que chega aqui já abriu, migrou e passou no `quick_check` neste aparelho.

**Por que não há contador de quedas.** A revisão 2 contava as partidas que não terminavam (`partidas_sem_fim`), com medo de
uma queda que se repetisse a cada abertura sem nunca mostrar a tela. O contador saiu:

- Erro que se manifesta como exceção vira Parada na mesma partida. Não precisa de memória entre partidas.
- A troca (7.3) lê hashes em blocos e renomeia. Nada ali derruba o processo sempre no mesmo ponto.
- A conferência abre um arquivo que já passou pela mesma abertura no preparo, com o app em uso. O que derrubasse o processo
  aqui teria derrubado lá, antes de `pronto/`, com o estado antigo valendo.
- A exceção é a migração que só roda aqui: app atualizado **durante uma Parada**. Se ela derrubar o processo sempre, o app
  não abre, como em qualquer atualização com migração defeituosa. Nada se perde e uma versão corrigida retoma do mesmo ponto
  (R10).
- Encerramento por demora depende do tempo, não do ponto. No aparelho, o caminho normal ficou abaixo de 2 s até a tela; com migração na
  abertura, uma volta passou de 5 s até a tela, e o dono decidiu seguir (P17, seção 15.3). O teste com lembrete real é do PR 5.
- O contador só trocaria isso por uma tela que oferece repetir a mesma tentativa, e era ele mesmo uma gravação que podia
  falhar: foi o apontamento A da rodada 2.

### 7.5 Queda em cada passo, do começo ao fim

"Queda" é processo encerrado, travamento ou falta de energia dentro do modelo.

| Passo em que cai | No disco | Abertura seguinte | Dados que valem |
| --- | --- | --- | --- |
| Preparo, 1 a 9 | `preparando/` parcial | Sincroniza o nome (P13), abre, avisa, limpa no "Entendi" | Antigos |
| Confirmação, antes da renomeação | `preparando/` completo | Igual | Antigos |
| Depois de `pronto/`, antes de o processo sair | `pronto/` | Confere e aplica | Novos |
| Conferindo `pronto/` | `pronto/` | Confere de novo | Novos |
| Recusando pacote que não confere | `pronto/` ou `preparando/` | Confere de novo, ou só avisa | Antigos |
| Depois de `aplicando/`, antes do primeiro item | Tudo em `novo/` | Aplica | Novos |
| Entre as renomeações do banco | Etapas B0 a B3 | Tabela do banco, 7.3 | Novos |
| Entre as renomeações de uma pasta | Etapas P0 a P2 | Tabela das pastas, 7.3 | Novos |
| Entre renomear e sincronizar | A renomeação aparece feita | Sincroniza de novo antes de seguir (7.3) | Os do estado |
| Entre um item e outro | Itens anteriores trocados | Confere os trocados e segue | Novos |
| Depois do último item | `aplicando/`, `novo/` sem itens | Confere e renomeia para `conferindo/` | Novos |
| Abrindo, migrando ou conferindo o banco novo | `conferindo/` | Tabela da 7.4 | Novos |
| Depois de `aplicado/` | `aplicado/` com `antigo/` | Abre, limpa, avisa | Novos |
| Apagando `antigo/` | `aplicado/` com parte de `antigo/` | Termina de apagar | Novos |
| Nas ações da lista | `aplicado/` com `pacote.lista` | Repete as ações | Novos |
| Depois das ações, antes do "Entendi" | `aplicado/` sem `pacote.lista` | Só avisa | Novos |
| Depois do "Entendi", limpando | `aplicado/` ou `preparando/` com parte do conteúdo | Pode avisar de novo; termina de apagar | Os do estado |

Erro no lugar de queda (disco cheio, recusa ao renomear ou ao sincronizar): até a confirmação, mensagem e estado antigo;
dali em diante, Parada, e a próxima abertura tenta de novo do ponto em que está.

**Por que é idempotente.** Cada passo de arquivo é uma renomeação atômica: aconteceu ou não. A próxima ação sai só das
tabelas fechadas da seção 7.3. Nada é apagado enquanto houver estado ativo.

### 7.6 Depois que o portão abre

Roda na `Application.onCreate` normal, depois de `super.onCreate()`. O que roda depende do **estado da partida**: o nome que ela
encontrou ou produziu e que está no disco quando o portão abre. A bifurcação é normativa:

| O que | `aplicado/` | `preparando/`, com ou sem `pacote.lista` completa | Pasta de trabalho vazia |
| --- | --- | --- | --- |
| Dados que o app abre | Os novos | Os antigos | Os que estão no lugar oficial. Nada é trocado |
| Passo 1: apagar `antigo/` e `novo/` | Sim | **Proibido** | Não há o que apagar |
| Passo 2: ler a `pacote.lista` e executar as ações | Sim | **Proibido** | Não há lista |
| Passo 3: `executarMigracoesPendentes()` | Sim, depois do passo 2 | Como em qualquer partida normal, sem esperar nada | Igual |
| Passo 4: `scheduleNow` e troca das duas filas avulsas | Sim | Sim | Sim; depois remove a pasta vazia |
| Diálogo | Concluída (T2) | Não concluída (T3) | Nenhum |
| Limpeza | No "Entendi", depois dos passos 1 a 4 | No "Entendi", depois do passo 4: apaga `preparando/` inteira | A do passo 4 |

- **Com `preparando/` nada da restauração é executado.** Primeiro uso concluído, limpeza de referências e recálculos da restauração
  gravariam no estado antigo. A lista pode estar completa ali: basta uma queda entre o passo 9 do preparo e `pronto/`, ou um pacote
  recusado.
- **`antigo/` existe em `preparando/`, mas sem dado nenhum:** no máximo a pasta vazia `antigo/banco/`, criada no preparo. Com
  qualquer conteúdo é Parada (seção 7.2). Ela sai junto com `preparando/`, no "Entendi", nunca pelo passo 1.
- **`executarMigracoesPendentes()` não é passo da restauração.** Hoje `MeuPontoApplication.onCreate` a dispara em toda partida,
  sem condição (`MeuPontoApplication.kt:131` e `:207-215`), e cada migração de dados que já rodou é pulada pela marca dela
  (`MigracaoManager.kt:58-69`). Com `preparando/` ela continua assim, sobre o banco antigo, que é o do app em uso. Da restauração
  são só a espera pelo passo 2 e o desmarcar de `refazer_recalculos`: os dois só existem com `aplicado/`.

**Os passos**, numa única corrotina e nesta ordem. Os passos 1 e 2 só existem com `aplicado/`:

1. **Estado antigo (só `aplicado/`):** sincroniza `restauracao_local/` e apaga `antigo/` e `novo/`. O banco novo já abriu e passou
   (P1). Se o sistema recusar a sincronização, não apaga nada agora e a próxima partida tenta de novo.
2. **Ações da lista (só `aplicado/`)**, se `pacote.lista` existir: `onboarding_concluido` chama `marcarOnboardingConcluido()`;
   `limpar_referencias` chama `limparReferenciasBackup()`; `refazer_recalculos` está na seção 12. Com todas feitas, apaga
   `pacote.lista`: lista presente é ação pendente, sem marcador à parte. Isto não espera a sincronização do passo 1: se uma
   queda de energia trouxer `conferindo/` de volta sem a lista, a conferência da seção 7.4 não a usa, e as ações já foram feitas.
3. `executarMigracoesPendentes()`, que hoje é disparada à parte em toda partida, passa a esperar o passo 2 quando há `aplicado/`.
4. **Widgets, relógio e filas avulsas:** `WidgetUpdateScheduler.scheduleNow`, cujo worker também envia o estado ao relógio. **Ele só devolve
   a si mesmo: não resgata as outras tarefas que ficaram sem trabalho no sistema** (M9, seção 8.2). Por isso o passo também troca, com
   `REPLACE`, as filas de chamados e de fotos (P18, seção 8.6). As periódicas não dependem deste passo: o reparo delas é
   na primeira abertura de tela do processo, e não numa partida em segundo plano.
   O passo roda mesmo que os passos 1 a 3 falhem, fiquem para depois ou não se apliquem ao estado (**exceção:** com `aplicado/`, um `Error`,
   como `OutOfMemoryError`, num deles pula os seguintes neste processo, e a partida seguinte repete: R16), e em toda partida
   com o portão aberto que encontrou `restauracao_local/`: com `aplicado/`, com `preparando/` ou vazia. Se ela estava vazia, é removida
   depois deste passo, com uma remoção que só aceita pasta vazia: nunca atinge um preparo que começou.

**Este passo não socorre uma Parada.** Com o portão fechado, `onCreate` volta antes daqui e o app não enfileira nada. Qualquer
reenfileiramento só acontece quando a Parada se resolve e uma partida passa pelo portão aberto.

**"Tentar de novo" que dá certo passa por aqui.** O botão reinicia o processo (seção 9), e a partida nova refaz tudo desde
`attachBaseContext`. Se o portão abrir, ela encontrou ou produziu `aplicado/` ou `preparando/`, ou achou vazia uma pasta que antes não
podia ser listada. Nos três casos o passo 4 roda. O mesmo vale para a Parada resolvida por uma partida em segundo plano.

A notificação de parada, se houver, é cancelada em toda partida com o portão aberto. Com `aplicado/`, se uma ação falhar,
registra, o app abre e a próxima partida a repete. Queda entre fazer a ação e apagar a lista também a repete, sem efeito: marcar o
primeiro uso grava o mesmo valor; limpar as referências só faz o próximo backup rodar; `refazer_recalculos` só desmarca, o
recálculo parte dos mesmos pontos, e a cópia das notificações só cria a de emprego que não tem
(`garantirParaEmpregosSemConfiguracao`).

**Lista ilegível em `aplicado/` (P42).** Nenhuma ação roda, o erro fica no log, a pasta e a lista ficam, e o aviso T2 volta a cada abertura até
resolver pelo suporte (a T2 não oferece esse caminho: R20). Os passos 1, 3 e 4 não dependem da lista e rodam: `antigo/` sai no passo 1, como em toda restauração.

**O que não depende de ordem.** A escolha entre primeiro uso e tela inicial observa a preferência e o banco
(`MainViewModel.isPrimeiraExecucao`): só vai ao primeiro uso se a marca faltar **e** não houver emprego. Num backup com
emprego, a marca atrasada não muda nada; num backup sem emprego, a navegação se corrige quando ela é gravada.

**Aviso e fim.** A primeira tela, inclusive a do primeiro uso, mostra o diálogo: concluída, se a **partida** encontrou ou produziu
`aplicado/`; não concluída, se encontrou ou produziu `preparando/`. O resultado fica na memória do processo, como o do portão.
Nenhum dos dois mostra a data do backup (P23). O diálogo só fecha no "Entendi", que
espera os passos do estado terminarem (1 a 4 com `aplicado/`; só o 4 com `preparando/`), apaga a pasta do estado encontrado e
remove `restauracao_local/` se ela ficar vazia. Esperar o passo 4 importa: sem a pasta, uma queda antes dele deixaria a partida
seguinte sem motivo para redesenhar os widgets e avisar o relógio. O custo é o diálogo esperar também os recálculos do passo 3, que em `SO_BANCO` rodam de novo;
o tempo deles não foi medido. Não apaga se o passo 4 falhou ao enfileirar. Com `aplicado/`, também não apaga com ação pendente ou
com `antigo/` retida pelo passo 1; com `preparando/` esses dois motivos não existem, e a lista presente não segura a limpeza. Se a
limpeza cair ou for recusada, o aviso pode aparecer de novo na próxima abertura: repetição inofensiva, que não vale um marcador.
Limpeza que não termina nunca impede o app de abrir.

**"Concluindo…" (P35).** Do toque no "Entendi" até o diálogo fechar, o botão mostra "Concluindo…" e não aceita outro toque. Acaba quando os
passos do estado terminaram, com ou sem falha, e a limpeza foi tentada: aí o diálogo fecha, mesmo que a pasta tenha ficado para a próxima
partida. É estado de tela, na memória.

**Nenhuma limpeza corre junto com um preparo.** A sobra em `preparando/` só é apagada no "Entendi", nunca em segundo plano, e
um preparo só começa numa tela que está atrás do diálogo. Não é preciso trava. O custo é o espaço do pacote interrompido ficar
ocupado até a pessoa abrir o app.

**Telas recriadas pelo sistema.** O Android pode recriar a `MainActivity` com o estado salvo antes da restauração, apontando para
emprego ou ponto que não existem mais. Se a partida encontrou **ou produziu** `aplicado/`, ela ignora o estado salvo e começa do
início **enquanto o aviso T2 espera o "Entendi"**, e não durante a partida inteira: depois dele, o que a tela guarda já é do banco novo, e ignorá-lo
perderia a navegação a cada giro. *(Ajuste de revisão do PR 4, 02/01/2027, para o texto dizer o que o código faz; não é decisão do dono.)*

## 8. O portão

O estado da partida é um valor do processo, decidido uma vez em `attachBaseContext`: `ABERTO` ou `FECHADO(motivo)`. Não
muda durante a vida do processo; para tentar de novo, o processo reinicia. Vale o resultado da partida, não só o nome da pasta:
se **esta** partida renomeou para `aplicado/` ou `preparando/` e a sincronização foi recusada, o portão fica fechado. Quando o
nome já estava lá no começo da partida, vale a tabela da seção 7.3. Só abre com a pasta de
trabalho ausente ou vazia, ou num único estado não ativo, o que inclui **o banco novo já aberto e conferido**.

**O que para enquanto durar a Parada.** Backup automático, lembretes, avisos, sincronizações e registro automático não rodam. O app não
promete que voltem sozinhos: a Parada pode não ter saída (R5). Resolvida a Parada, uma partida com o portão aberto reagenda os lembretes por
alarme (`AgendadorTarefasApp.agendar`, em toda partida normal). As tarefas do WorkManager que ainda têm trabalho no sistema voltam a rodar. As
cinco periódicas que o perderam **esperam a primeira abertura de tela do processo** (P18, seção 8.6): uma Parada resolvida em segundo plano não as repara. O que
sobra está no R12.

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
| 3. `Application.onCreate` | `super.onCreate()` injeta `workerFactory` e o resto; depois, o código de hoje, que inclui `AgendadorTarefasApp.agendar`, sem mudança de política, e a seção 7.6. O reparo das periódicas não roda aqui: só na primeira abertura de tela do processo, depois de uma espera (seção 8.6) | Notifica (seção 8.5) e retorna **antes** de `super.onCreate()`: sem injeção, Timber, migrações, tarefas ou assinatura (`AssinaturaRepositoryImpl` grava preferências já no `init`) |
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
| Portão fechado, `GeofenceWorker` | `TarefaDescartada`: `Result.failure()` (P9) |

- **Por que o geofence é descartado.** `GeofenceWorker` grava o ponto com a hora em que **roda** (`LocalDateTime.now()`),
  não a da chegada. Repetido horas depois, criaria uma marcação falsa no banco restaurado. Vale também para o que já
  estava na fila. A notificação diz que o registro automático está suspenso, e nenhum ponto é criado depois.
- **O que `retry` custa.** O WorkManager aumenta a espera entre tentativas, até o teto de 5 horas, e o contador de
  tentativas sobe. `LocalBackupWorker`, os três de nuvem e `WidgetUpdateWorker` desistem da rodada quando falham com o
  contador alto. Nenhuma tarefa sai do banco do WorkManager; uma avulsa pode desistir se falhar logo na primeira vez depois da parada.
- **Um trabalho do sistema pode sumir.** Quando duas tarefas respondem `retry` quase juntas, uma delas pode ficar sem trabalho no
  `JobScheduler`: segue `ENQUEUED` no banco do WorkManager, sem número de trabalho. Foi medido no emulador com o portão fechado (API 26: 5 de
  14; API 36: 5 de 5) **e aberto** (2 de 14 e 5 de 5). É comportamento do WorkManager 2.11.1, não deste desenho, mas a Parada o torna mais
  frequente: toda partida em segundo plano responde `retry`.
- **Não é só com `retry`.** Uma periódica que **terminou bem** também ficou sem trabalho para o período seguinte quando os prazos das duas
  tarefas estavam juntos (4 de 4 na API 36, 1 de 3 na 26); com prazos separados, não (6 de 6 com trabalho). No log, o
  trabalho novo é criado e o cancelamento da execução anterior o apaga em seguida. Visto em tarefas que já estavam sem trabalho e rodaram
  no processo vivo; numa execução comum, iniciada pelo sistema, não foi medido.
- **O desenho não depende disso para proteger dados**: a aplicação roda em qualquer partida, não numa tarefa. O que depende é o
  uso normal depois (backup, lembretes, avisos).
- **Enfileirar outra tarefa não traz as perdidas de volta.** Medido no emulador, APIs 36 e 26, 3 voltas e 6 tarefas por caso. A perda foi
  produzida pelo app de medição e se comportou como a natural:

| Partida com o portão aberto | Ganharam trabalho no sistema | Rodaram |
| --- | --- | --- |
| Enfileira uma tarefa nova, processo vivo até o prazo | 0 de 6 | 6 de 6, no prazo delas |
| Enfileira uma tarefa nova, processo morto antes do prazo | 0 de 6 | 0 de 6 |
| Só inicializa o WorkManager | 0 de 6 | 0 de 6 |
| Só inicializa, depois de `am kill` | API 36: 6 de 6; API 26: 0 de 6 | API 36: 6 de 6; API 26: 0 de 6 |

- **O que recria o trabalho.** Uma parada forçada que o WorkManager perceba reagenda tudo: na API 36 ele leu o `am kill` assim. Se só o
  `JobScheduler` for esvaziado e o número continuar no banco do WorkManager, a inicialização recria o trabalho (n = 1 por API).
- **Consequência.** O `scheduleNow` do passo 4 da seção 7.6 **não resgata** as outras tarefas. No app real a espera pode chegar a 5
  horas, e o processo quase sempre morre antes (suposição). O conserto previsto é o reparo da seção 8.6, que só roda na
  primeira abertura de tela de cada processo.
- **Durante a Parada ninguém as traz de volta.** O app não enfileira nada, e as tarefas que ainda têm trabalho só respondem `retry`. Medido: uma
  partida que termina com o portão fechado deixa 0 de 6 com trabalho, nas duas APIs. Se nenhuma tiver, elas não provocam mais partidas, e a
  Parada só é tentada de novo quando algo iniciar o processo: a pessoa, um alarme ou uma mensagem. É consequência da Parada, aceita no R5.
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
| `WearSyncListenerService` | Não registra; responde ao relógio "abra o app no celular", com `precisaAbrirApp = true` e `--:--` nas horas trabalhadas e nos dois saldos (P37, abaixo) | Sem `@AndroidEntryPoint`; envia a resposta direto pelo cliente do relógio, sem o caso de uso, que lê o banco |
| `MeuPontoFirebaseMessagingService` | Sem mudança: só mostra notificação | Não usa Hilt nem banco |
| `MainActivity`, `WidgetConfigActivity`, `BloqueioActivity` | O Hilt injeta em `super.onCreate()`, sem como evitar; logo depois, abrem a tela de parada e terminam, sem usar o que foi injetado e sem criar ViewModel | O componente do Hilt é criado sob demanda e não depende de `Application.onCreate`. A barreira segura o banco |
| `RestauracaoParadaActivity` | A própria tela | `ComponentActivity` sem Hilt |
| `FileProvider` | Sem mudança: pode entregar o arquivo que existir ou falhar | Não usa Hilt |

**`BloqueioActivity` é alcançável.** Só a `MainActivity` a abre, mas, se o processo morrer com ela no topo, o Android recria
o topo da tarefa direto, sem passar pela `MainActivity`. As três usam a mesma verificação.

Com o motivo `AGUARDANDO_DESBLOQUEIO` não há restauração parada: em vez da tela de parada, as três reiniciam o processo.

**O que o relógio mostra (P37).** A revisão do PR 3 viu, por leitura, que só com o aviso de "abra o app" o relógio preenchia saldo do dia, banco e horas trabalhadas
com zeros (`wear/src/main/java/br/com/tlmacedo/meuponto/wear/MainActivity.kt:112-118`; tile `MeuPontoTileService.kt:43,91,93`). No PR 3, `pedirParaAbrirOApp` envia:

| Campo | Valor | O que o relógio mostra |
| --- | --- | --- |
| `trabalhado`, `saldo_dia`, `saldo_atual` | `--:--`, a constante `VALOR_SEM_DADO`, a mesma da limpeza de dados | `--:--`. Os dois saldos saem **em vermelho** |
| `em_expediente` | Ausente | FORA, com o botão ENTRADA |

O vermelho é do relógio: ele pinta assim todo saldo cujo texto começa com "-" (`MainActivity.kt:189,196`; tile `:93`), e não há cor neutra sem mexer no `:wear`. Fica assim até a
**C-152** (`docs/superpowers/plans/plano-correcoes.md`), que exige versão nova do app do relógio.

**Entre o PR 3 e o PR 4 nada é publicado (P38).** As duas revisões do PR 3 apontaram que o portão pode fechar **sem haver restauração**, em dois ramos de
`MeuPontoApplication.attachBaseContext`: aparelho ainda não desbloqueado (`AguardandoDesbloqueio`) e `catch (Throwable)` ou pasta ilegível. Depois da P41, o erro inesperado **sem a pasta de trabalho**
não fecha mais o portão. Continuam fechando sem restauração o `AguardandoDesbloqueio` e a pasta que existe mas não pode ser lida, ou que não dá para saber se existe. A decisão de não publicar continua valendo. A tela de parada e o reinício só chegam no PR 4.
Sem eles, a `MainActivity` seguiria, e o primeiro acesso ao banco lançaria `BancoBloqueadoException` (leitura de código, não executado). Por decisão do dono, o PR 3 é mesclado e **nenhuma
versão vai para a loja a partir da master até o PR 4 ser mesclado**.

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
- **Texto (P28):** a ação vem primeiro, porque a notificação recolhida corta o fim. Usa `BigTextStyle`, como as outras do app, para abrir inteira.
  Não tem botão.
- **Ícone (P29):** `R.drawable.ic_launcher_foreground`, o que o app já usa (`SistemaNotificacaoService.kt:84`). A troca é da C-144.
- **Toque:** abre `RestauracaoParadaActivity`. O toque costuma iniciar um processo novo, que tenta de novo; se der certo,
  a tela vê o portão aberto e segue para a `MainActivity`.
- **Quando:** qualquer motivo, menos `AGUARDANDO_DESBLOQUEIO`. A partida não sabe se nasceu de uma tela. Por isso notifica
  sempre, e a tela de parada, ao abrir, cancela a notificação.
- **Repetição:** um identificador só, com alerta só na primeira vez enquanto ela estiver na barra. Se a pessoa a dispensar,
  a próxima partida em segundo plano a mostra de novo (P12): o registro continua suspenso. Não há limite por tempo, que exigiria
  mais um arquivo de controle sem nenhuma promessa atrás dele.
- Sem permissão de notificações, nada sai; a tela aparece ao abrir o app.
- Cancelada também na primeira partida com o portão aberto.

### 8.6 Tarefas do app no WorkManager e o reparo, uma vez por processo (P18)

**A regra (revisão 11).** O agendamento das cinco periódicas permanentes é refeito com `UPDATE` **uma vez por processo**: na primeira vez que uma tela
do app abre nele, com o portão aberto, depois de uma espera de **10 s** (valor confirmado só na amostra da medição curta: S26). Voltar ao app com o processo vivo não repete. Uma
partida sem tela (tarefa, alarme, mensagem, widget, relógio) não repara: só faz o agendamento de hoje. Com o portão fechado, nada é enfileirado. Nada vai ao disco.

| Tarefas | Política | Onde roda | Quando |
| --- | --- | --- | --- |
| As cinco periódicas: widgets, alerta de jornada, versão nova, mensagens e lixeira. **Agendamento de hoje** | Continuam `KEEP` | `AgendadorTarefasApp.agendar`, em `Application.onCreate` e depois da exclusão de conta | Como hoje. Serve ao primeiro agendamento; não devolve trabalho perdido |
| As mesmas cinco. **Reparo** | `UPDATE`, numa função nova: `AgendadorTarefasApp.repararPeriodicas()` | Primeiro `ON_START` do `ProcessLifecycleOwner` no processo, no observador que `MeuPontoApplication.acompanharSegundoPlano` já registra; o pedido sai 10 s depois | Uma vez por processo, menos com exclusão de conta pendente na hora do pedido (motivo abaixo) |
| Backups automáticos e consulta de chamados | Continuam `UPDATE` nesta frente | `AgendadorTarefasApp.agendar` | Como hoje, com as condições de hoje, **inclusive em partida sem tela**. A mudança deles é a C-137, em PR próprio (P19) |
| Duas filas avulsas: chamados imediato e fotos para a nuvem | `REPLACE`, numa chamada à parte | Passo 4 da seção 7.6 | Só na partida que encontrou `restauracao_local/` |
| As mesmas duas filas, nas chamadas de hoje | Continuam `KEEP` | Onde já estão | Como hoje |

**O mecanismo, no observador que já existe.** Esboço; os nomes são proposta:

```kotlin
private var reparoPedido = false                       // só na memória, só na thread principal

override fun onStart(owner: LifecycleOwner) {
    controleDeBloqueio.aoVoltarAoPrimeiroPlano()       // como hoje
    if (reparoPedido) return
    reparoPedido = true
    applicationScope.launch {
        delay(ESPERA_DO_REPARO)                        // 10 s, S26
        if (!marcadorExclusao.existe()) agendadorTarefas.repararPeriodicas()
    }
}
```

**São dois acréscimos, e a revisão 10 não tinha nenhum:** um campo booleano na memória do processo e uma espera. Nenhum vai ao disco, nenhuma decisão da
restauração os lê e os dois morrem com o processo. Também não sustentam promessa da seção 4, que é sobre dados: existem por decisão do dono (P18). São o
mínimo porque cada um responde a uma metade dela:

- **Sem o booleano**, o reparo sairia a cada volta ao app. O `ProcessLifecycleOwner` avisa todas as voltas e não diz qual é a primeira (métodos públicos da 2.9.4).
- **Sem a espera**, é a regra da revisão 10, que perdeu a tarefa na instalação nova (seção 15.2).

`ESPERA_DO_REPARO` é uma constante privada. O teste não precisa de campo próprio para ela: troca o `applicationScope` por um escopo de teste, com relógio virtual (Tarefa 3.3 do plano). **Essa troca não foi experimentada no Robolectric**; se não funcionar, volta-se a esta seção antes de acrescentar campo ou injeção.

**O valor da espera, 10 s, só está confirmado na amostra, com a tarefa vazia e única do app de medição (S26).** O que existe de medido, tudo no app de medição, com uma periódica que não faz nada:

- Nas 23 voltas de instalação nova, o pedido do `UPDATE` começou de 29 a 306 ms depois do pedido do `KEEP`, e **antes de a tarefa começar em todas**. A tarefa
  terminou até 714 ms depois do pedido do `UPDATE` e até 1.020 ms depois do pedido do `KEEP`. Fonte: `linhas.jsonl` da coleta local de (f); estes tempos não estão no `RESULTADOS.md`.
- Na medição curta, já com a espera, a primeira execução terminou antes do pedido nas 40 voltas de (f): de 147 a 338 ms depois do `ON_START` na API 26 e de 175 a 481 ms na 36.
- Nas perdas da primeira medição, o WorkManager recriou o trabalho e o apagou de 4 a 30 ms depois.
- **Estes números não dão um limiar:** volta boa, interrompida e perda aparecem com intervalos parecidos. Só dizem que a espera tem de passar do fim da primeira execução.
- **Por que não menos:** 10 s são cerca de 14 vezes o pior fim medido. As tarefas reais fazem trabalho de verdade, são cinco e a partida do app é mais lenta; no app real só se conferiu se há trabalho antes e depois do reparo (seção 15.2), não quando cada execução termina.
- **Por que não mais:** se o processo morrer durante a espera, não há reparo nele. Cada segundo a mais aumenta essa chance.

| Alternativa | Por que não |
| --- | --- |
| Reparar só se a tarefa não estiver em execução (`getWorkInfosForUniqueWork` e `WorkInfo.State`, que existem na 2.11.1) | Não pega a janela. A colisão é com a tarefa prestes a começar, ainda fora de execução: nas 23 voltas, o pedido saiu antes de o código dela começar. E o `UPDATE` já não cancela a que o processo registrou como em execução (`Processor.isEnqueued`, leitura do bytecode) |
| Reparar só se faltar trabalho no sistema | Seria o mais exato, mas o `WorkInfo` não informa isso. Seria preciso ler o `JobScheduler` e casar os trabalhos por dados internos do WorkManager, que podem mudar de versão |
| Esperar a primeira execução terminar, observando a tarefa | Duas das cinco dependem de rede e podem demorar horas. Exigiria limite de tempo e acompanhamento por tarefa: mais mecanismo |
| Atraso inicial na tarefa, no primeiro `KEEP` | Muda a primeira execução das cinco no uso normal, e não cobre a abertura com o prazo já vencido. Não medido |
| Observador próprio, que se remove no primeiro `onStart` (`Lifecycle.removeObserver`, existe na 2.9.4) | Troca o booleano por um segundo observador. Não é menor. O de hoje não pode sair: serve ao bloqueio |
| Marca em disco, por versão ou por data | Estado novo. O dono decidiu sem ele |

**O que a espera não cobre, e fica escrito:**

- **A corrida muda de hora, não some.** Um trabalho entregue por volta de 10 s depois da abertura pode colidir do mesmo jeito. Vale para as duas tarefas que dependem
  de rede, que podem ser entregues a qualquer momento, e para uma primeira execução que demore a começar. A medição curta tentou provocar essa colisão de propósito, fora do critério de parada, e **não a reproduziu** em 40 tentativas: a frequência de perda segue não medida (P22, etapa i, seção 15.2).
- **Processo que morre antes dos 10 s não repara.** A primeira abertura do processo seguinte tenta de novo. Sair do app não cancela a espera: com o processo vivo, o pedido sai com o app atrás.
- **Processo congelado pelo sistema durante a espera:** o pedido pode sair só quando ele descongelar, talvez junto com a entrega de um trabalho. Não confirmado.
- **Processo que vive muito não repara de novo.** Uma perda que surja depois espera o próximo processo. Atenua: com o processo vivo até o prazo, a tarefa sem
  trabalho rodou (6 de 6, seção 8.2), caso medido logo depois de enfileirar outra tarefa.

**Por que nesse ponto.** `ON_START` sai quando a primeira tela do app fica visível, e sem tela ele não existe. Lido no bytecode de
`lifecycle-process` 2.9.4, a versão que o build resolve segundo o `RESULTADOS.md` (o catálogo declara 2.8.7). Confirmado na amostra do app de medição (S24);
no app real, o reparo que ele dispara saiu uma vez por processo (seção 15.2); partida por alarme, mensagem ou widget, **não medida**.

- **`MainActivity.onCreate` com `savedInstanceState` nulo não serve.** Com o processo morto pelo sistema, voltar pelos recentes cria um processo novo
  com estado salvo, e essa abertura ficaria sem reparo.
- **A primeira tela pode não ser a da partida.** Um processo que nasceu de uma tarefa e depois recebe uma tela repara nessa hora: é a primeira abertura dele.
- **Exclusão de conta pendente.** A exclusão começa cancelando as tarefas, e o reparo no meio dela as traria de volta. No fim, ela mesma chama `agendar`, que as
  cria de novo. A guarda é a que `MeuPontoApplication` já usa para os chamados, `marcadorExclusao.existe()`, **lida depois da espera, logo antes do pedido**: lida no `ON_START`, não veria uma
  exclusão começada nesses 10 s. A exclusão cancela as tarefas antes de marcar o início, e um reparo nesse intervalo as recoloca, sem dano, porque `agendar` as garante no fim.
  Se a guarda segurar o reparo, ele não é tentado de novo nesse processo.
- **Ordem na mesma partida.** A revisão 10 dizia que a ordem entre o `KEEP` de `onCreate` e o `UPDATE` da tela não importava. **A medição mostrou que o intervalo
  importa:** os dois quase juntos podem interromper a primeira execução. A espera existe por isso.
- **Não é a espera que a versão 12.0.0 retirou.** O KDoc de `MeuPontoApplication` registra a retirada de um `delay(1000)` que aguardava a inicialização do WorkManager. A
  de agora tem outro motivo, e o comentário do código precisa dizê-lo, para ninguém a tirar como sobra.

| Porta de entrada | Repara? (regra, conferida só por leitura) |
| --- | --- |
| Ícone, atalho do ícone, recentes, notificação ou widget que abre a `MainActivity` | Sim, se for a primeira tela do processo. Com o processo vivo que já teve tela, não |
| Voltar ao app depois de outra tela por cima (câmera, seletor de arquivo, login) | Não, se o processo continuou vivo. Se o sistema o matou nesse intervalo, o processo é novo e repara |
| `BloqueioActivity` | Conta como tela do app. Se for a primeira do processo, repara sem esperar a senha: o reparo não lê nem mostra dado. Desbloquear não repete |
| `WidgetConfigActivity` e telas de bibliotecas no mesmo processo (passagem do Glance, anúncio, compra) | Contam como tela: a primeira do processo gasta o reparo dele |
| Botão do widget que registra sem abrir tela, relógio, alarme, mensagem, tarefa | Não. O botão sai por `broadcast`, sem tela de passagem (bytecode do Glance 1.1.1; o botão não está em lista rolável) |
| Portão fechado, qualquer motivo | Não: `onCreate` volta antes de registrar o observador |
| `AGUARDANDO_DESBLOQUEIO` | Não nesse processo. A tela o reinicia (seção 8.3), e a primeira abertura no processo novo repara |
| `RestauracaoParadaActivity` que encontra o portão aberto e segue para a `MainActivity` | Sim, uma vez |

- **Por que as filas não usam `REPLACE` em toda partida.** `REPLACE` cancela o envio que estiver em andamento. O envio de chamados também é pedido a cada
  volta ao app: trocar ali cortaria envios no uso normal.
- **O que a troca respeita.** As condições de hoje: chamados habilitados, backup ligado, nenhuma exclusão de conta pendente. As filas ficam
  guardadas no banco do app: trocar a tarefa não perde item. Um envio interrompido recomeça.

**O que a medição mostrou, o que falta e o que é resíduo.** Números na seção 15.2. Valem para trabalho que sumiu do agendador do sistema com o
registro ainda no banco do WorkManager 2.11.1, APIs 36 e 26, numa periódica e numa avulsa do app de medição. Outra origem de perda ou outra versão
fica fora.

| | O quê |
| --- | --- |
| Medido, primeira medição | `UPDATE` na periódica e `REPLACE` na avulsa devolveram o trabalho, e a tarefa rodou: 6 de 6 cada, por API. Com `KEEP`, 0 de 12 por API. O pedido saía de `Application.onCreate`, numa partida aberta pela tela |
| Medido | O `UPDATE` não mudou o prazo: nenhuma das partidas pela tela com a tarefa em espera, nas duas APIs, e 33 de 33 com a tarefa sadia, só na API 26 e com período de 120 s |
| Medido, motivo da revisão 10 | `UPDATE` na partida iniciada pelo trabalho da própria tarefa em espera: 2 perdas em 10 voltas (API 26) e 2 em 9 (API 36) |
| Medido, regra da revisão 10 | Sem `UPDATE` na partida sem tela, a perda não apareceu: 20 de 20 por API. O pedido pelo `ON_START` devolveu o trabalho: 6 de 6 (API 26) e 9 de 9 (API 36) |
| Medido, motivo da revisão 11 | `UPDATE` logo depois do `KEEP`, na instalação nova: 3 perdas em 10 (API 26) e 2 em 13 (API 36), mais 6 execuções interrompidas com trabalho em cada. As 5 perdas foram reparadas na abertura seguinte, feita antes do prazo |
| Medido, regra da revisão 11 (medição curta) | Com a espera, por API: a instalação nova não perdeu a tarefa em 20 voltas, nem houve interrompida com trabalho; a entrega perto da abertura também não a perdeu; o reparo saiu uma vez por processo, 10 de 10; a perda produzida pelo roteiro, com o prazo já vencido, foi reparada, 10 de 10. Tarefa vazia e única por cópia; (b2) na API 36, só com empurrão (seção 15.2) |
| Conferido no PR 3, app real | Instalação nova no emulador: aos 30 s da abertura, as cinco tinham trabalho no agendador do sistema, 5 de 5 voltas por API. **Antes do reparo faltava trabalho** em parte delas, e não se observou se voltaria sem ele (seção 15.2) |
| Esperado, conferido no PR 4 | A partida que encontrou `restauracao_local/` devolve também o das duas filas avulsas |
| Resíduo | **A corrida não some; espera-se que fique mais rara, e isso não foi medido.** Com a espera, ela passa para cerca de 10 s depois da abertura: a etapa i da medição curta tentou provocá-la e **não a reproduziu** em 40 tentativas; a frequência de perda não foi medida (P22). Sem a espera, com a tela aberta perto da entrega, (b1) e (b2) somadas, houve 0 perdas em 35 voltas na API 26, com 4 interrupções com trabalho, e 0 em 20 na 36. **Das 20 da API 36, as 10 de (b2) só saíram com empurrão**; sem ele, são 0 em 10, só de (b1) |
| Resíduo | Tarefa que perde o trabalho fica parada **até a primeira abertura de tela de um processo novo**, e essa abertura precisa durar mais que a espera. Quem só usa widget, relógio ou notificação sem abrir a tela não dispara o reparo |
| Resíduo | O trabalho também some sem `UPDATE` nenhum, quando duas tarefas respondem juntas (seção 8.2). O reparo não evita isso; espera-se que conserte na primeira abertura do processo seguinte |
| Resíduo | Durante a Parada nada é reparado |
| Resíduo | O `REPLACE` das filas também pode sair numa partida iniciada pelo trabalho da própria fila. Esse caso **não foi medido** |
| Resíduo | Fila avulsa perdida sem `restauracao_local/` no disco: nenhuma partida a repara. Vale para o uso normal e para depois de uma partida `AGUARDANDO_DESBLOQUEIO` sem pasta de trabalho, em que as tarefas também respondem `retry`. Ela só roda se o processo viver até o prazo |
| Resíduo | Fora do reparo: Glance e AdMob, que o app não controla; avulsas sem nome (Home e geofence); login da nuvem e backup manual, que são pedidos de um momento. Um backup manual perdido segura o botão (`KEEP`) até rodar num processo vivo |

**Refazer o agendamento adia a tarefa?** O prazo conta da última execução ou tentativa, e não da abertura do app.

| Pergunta | Resposta | Base |
| --- | --- | --- |
| `UPDATE` muda o prazo? | Não. Ele copia da tarefa antiga a hora de referência, o contador de tentativas e a contagem de períodos. O prazo é calculado a partir dessa hora. As cinco não têm atraso inicial | Leitura: `WorkerUpdater.updateWorkImpl`, `WorkSpec.calculateNextRunTime`. Medido nos casos da tabela acima |
| E a espera acumulada na Parada? | Cada `retry` aumenta a espera, até 5 h. O `UPDATE` não a zera: aberto o app, a tarefa ainda espera o que falta, contado da última tentativa. Quando roda bem, volta ao período normal | Leitura: os mesmos, e `WorkerWrapper.reschedule` e `resetPeriodic` |
| `REPLACE` muda o prazo? | Sim, para mais cedo. A tarefa nova nasce sem espera acumulada e pode rodar assim que houver rede | Leitura: `EnqueueRunnable` |
| O reparo pode impedir a tarefa de rodar? | **Pode, se coincidir com a entrega do trabalho dela.** Foi o que se mediu na partida iniciada pela própria tarefa: o `UPDATE` cancela a entrega, a execução é interrompida, e o WorkManager cria outro trabalho e o apaga de 4 a 30 ms depois. A tarefa termina `ENQUEUED`, sem trabalho. Por isso o reparo saiu da partida sem tela. Com a tela aberta, aconteceu na primeira execução da instalação nova. Por isso a espera | Medido, caso 4 em espera e etapa (f) (seção 15.2). Com a espera, nenhuma perda em (f), 20 voltas por API, com a tarefa vazia. A colisão no fim da espera não foi reproduzida, e a frequência de perda dela não foi medida |

**O que existe hoje.** Lido no código em `fa82d48f`. "Trabalho" é o trabalho no `JobScheduler`.

| Tarefa | Onde é enfileirada | Tipo e política | Em toda partida normal? |
| --- | --- | --- | --- |
| Widgets, a cada 15 min | `worker/AgendadorTarefasApp.kt:64-69` e `:96-97` | Periódica, `KEEP` | Sim |
| Alerta de jornada e saldo, 15 min | `worker/AgendadorTarefasApp.kt:70-75` e `:96-97` | Periódica, `KEEP` | Sim |
| Versão nova do app, 12 h | `worker/AgendadorTarefasApp.kt:76-82` e `:96-97` | Periódica, `KEEP` | Sim |
| Catálogo de mensagens, 24 h | `worker/AgendadorTarefasApp.kt:83-89` e `:96-97` | Periódica, `KEEP` | Sim |
| Limpeza da lixeira, 24 h | `worker/TrashCleanupWorker.kt:73-77` | Periódica, `KEEP` | Sim |
| Backup local | `worker/BackupScheduler.kt:72-74` | Periódica, `UPDATE` | Sim, se ligado |
| Backup no Drive, no Dropbox e no OneDrive | `worker/BackupScheduler.kt:102-104`, `:132-134`, `:162-164` | Periódica, `UPDATE` | Sim, os ligados |
| Chamados, consulta a cada 8 h | `worker/ChamadoSyncScheduler.kt:74-78` | Periódica, `UPDATE` | Sim, se há pendência ou chamado aberto |
| Chamados, envio imediato | `worker/ChamadoSyncScheduler.kt:50-51` | Avulsa única, `KEEP` | Sim |
| Fila de fotos para a nuvem | `worker/CloudImageSyncScheduler.kt:40-41`; `worker/CloudSyncQueueWorker.kt:216-217` | Avulsa única, `KEEP` | Sim, se há backup ligado |
| Widgets, agora | `presentation/widget/WidgetUpdateScheduler.kt:20-24`; `WidgetUpdateWorker.kt:450`; `MeuPontoWidget.kt:2012` | Avulsa única, `REPLACE` | Não |
| Widgets, próximo minuto | `presentation/widget/WidgetUpdateScheduler.kt:40-44` | Avulsa única, `REPLACE` | Não; o próprio worker a renova |
| Widgets, pela Home | `presentation/screen/home/HomeCargaDoDia.kt:284` | Avulsa sem nome | Não |
| Chegada ou saída do local | `data/receiver/GeofenceBroadcastReceiver.kt:36` | Avulsa sem nome | Não; descartada na Parada (P9) |
| Login da nuvem | `presentation/screen/settings/backup/BackupViewModel.kt:671` | Avulsa única, `REPLACE` | Não |
| Backup manual no Drive, no Dropbox e no OneDrive | `presentation/screen/settings/backup/BackupViewModel.kt:886`, `:1024`, `:1098` | Avulsa única, `KEEP` | Não |

Os quatro workers de lembrete são antigos: o app só os cancela (`data/service/LembreteWorkCancellerImpl.kt:18-25`). Os lembretes de hoje
são alarmes e não dependem disto.

**Há um ponto único para as permanentes:** `AgendadorTarefasApp.agendar`, chamado em `MeuPontoApplication.kt:265` em toda partida normal e em
`AuthRepositoryImpl.kt:393` depois da exclusão de conta. As avulsas não passam todas por ele.

**O que cada política faz com uma tarefa perdida.** Lido no bytecode de `work-runtime` 2.11.1. Que `KEEP` não devolve e que as outras duas devolvem
foi medido por amostra (seção 15.2); o resto é leitura:

| Política | Efeito |
| --- | --- |
| `KEEP` | Vê que a tarefa existe e volta sem agendar nada. A perdida continua perdida |
| `UPDATE` | Se a tarefa não está rodando no processo, cancela o trabalho que houver, apaga a marca de "já agendada" e agenda de novo: recria o trabalho. Mantém o prazo e o contador de tentativas. Se está rodando, só vale para a próxima execução |
| `REPLACE`, só em avulsa | Apaga a tarefa e cria outra, com trabalho próprio e contador zerado |

Hoje ficam perdidas as cinco periódicas com `KEEP` e as avulsas com `KEEP`. O backup automático e a consulta de chamados já usam `UPDATE` em toda
partida normal: pela leitura, recuperam o trabalho perdido, mas já têm **hoje** o padrão em que a perda apareceu: `UPDATE` na partida iniciada pelo próprio
trabalho, com a tarefa em espera depois de `retry`. Com elas não foi medido. Passam ao mesmo reparo na C-137, fora desta frente (P19, seção 2).

**Até quando a perda dura sem o reparo** (leitura da 2.11.1 e do manifesto mesclado de release gerado no worktree das medições; **não medido**):

| Acontecimento | Recupera? |
| --- | --- |
| Abrir o app | Só enquanto o processo viver até o prazo da tarefa (medido) |
| Parada forçada percebida pelo WorkManager | Sim, na partida seguinte (medido na API 36, com `am kill`) |
| Reiniciar o aparelho, API 26 a 29 | Deve recuperar: o alarme de controle do WorkManager some, e ele lê isso como parada forçada |
| Reiniciar o aparelho, API 30 em diante | **Não**, pela leitura. O trabalho não é gravado para sobreviver ao reinício (`setPersisted(false)`), o receptor de reinício do WorkManager vem desligado, e a inicialização só recria o que ainda tem número. A perdida não tem |
| Atualizar o app | Não determinado |

**Por que uma vez por processo, e não só depois de restaurar nem a cada volta.** A perda também acontece com o portão aberto, e foi vista numa execução que
terminou bem. Depois de um reparo único, uma perda nova ficaria sem conserto. O dono descartou reparar só depois de restaurar, aceitar e avisar, e responder
`failure` na Parada. Em 01/01/2027, com as medições, trocou "em toda partida" por "só quando a pessoa abre o app", que a revisão 10 aplicou a cada vez que o app vem para a frente, e, à tarde, por uma vez por processo: menos pedidos,
menos chances de colidir.

**Onde entra no código.** O reparo das cinco periódicas, no PR 3. As duas filas avulsas, no PR 4, passo 4. Entre os dois nada é publicado (P38, seção 8.3).

## 9. Reinício

`reiniciarAplicativoAposRestauracao()` hoje **retorna sem encerrar** quando não acha a tela inicial. Depois de `pronto/`,
isso deixaria o app vivo gravando num estado que será substituído. Esta frente usa uma função própria:

1. pede a abertura da `MainActivity` numa tarefa nova, dentro de `try`;
2. encerra o processo **sempre**, no `finally`, com `exit(0)` e, se ele voltar, `Process.killProcess`.

A M5 passou com as duas formas, `exit` e `kill`, em 20 de 20 voltas cada. Reabrir por **alarme** está descartado: no emulador o
app não voltou.

**"Tentar de novo"** usa a mesma função. A antiga continua servindo à nuvem, sem mudança.

**Quando a nova tentativa falha (P26),** a T1 volta com "Tentamos agora e ainda não deu certo." O botão encerra o processo, então a memória não
leva essa informação. Quem leva é o próprio pedido de abertura: um **extra booleano no `Intent`** do passo 1, que a `MainActivity` repassa à T1
quando acha o portão fechado. Nada vai ao disco, não há contagem e nenhuma decisão o lê:

- Só "Tentar de novo" põe o extra. O reinício depois do preparo, o toque na notificação e a abertura pelo ícone não o põem.
- Com o portão aberto ele é ignorado.
- Se ele se perder, a tela volta como na primeira vez, sem a frase. A frase é decisão do dono (P26): se a S27 falhar, **volta a ele** antes de o PR 4 ser mesclado.
- Se o sistema recriar a tela num processo novo com ele, a frase continua certa, porque toda partida tenta de novo antes de a tela existir.
- **Giro e recentes: suposição resolvida no emulador, API 36, em 02/01/2027, sem mudança.** Depois de "Tentar de novo", a frase continua no giro e na volta pelos recentes, com o mesmo
  processo e com processo novo, e some ao abrir pelo ícone. Sem tentativa, não aparece em nenhum desses casos. Avaliação da coordenação do PR, não decisão do dono: isso não é
  "fora de hora", porque a frase só aparece depois de a pessoa ter tocado no botão e continua verdadeira. Observação: em paisagem a frase fica quase fora da vista até rolar.
- **S27 confirmada no mesmo emulador:** o extra chega à T1 depois do encerramento; o PID muda e a frase volta.

**O que a pessoa vê:** o andamento durante o preparo, com o voltar bloqueado; a mensagem "Backup
conferido. O app vai reabrir para concluir a restauração."; a tela de abertura do sistema enquanto a aplicação roda; o
app normal; e o aviso de conclusão. Se o app não reabrir sozinho, nada se perde: a aplicação acontece quando ela o abrir.

**O andamento, por entrada.** Hoje ele só existe em duas das três:

| Entrada | Andamento |
| --- | --- |
| "Restaurar de um arquivo" | O de hoje, na própria linha (`BackupCorpo.kt`, `operacaoAtual == "importar"`) |
| Primeiro uso | O de hoje, no botão "Backup" |
| Lista do aparelho | **Novo (P31):** linha fixa no alto de "Neste aparelho", com a data do backup escolhido. O ViewModel já marca `restaurar_local` (`BackupViewModel.kt:1170`), mas nenhuma tela o lê |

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
passo essencial. Sem isso, `aplicado/antigo/` ou `preparando/novo/` seriam cópias dos dados. Com o app aberto e a trava
pega não há estado ativo a apagar. Se o app cair no meio, a retomada que já existe repete a limpeza.
Aqui não é preciso sincronizar o nome antes: se uma queda de energia trouxer `conferindo/` de volta, o arquivo do banco continua
no lugar, porque a exclusão esvazia as tabelas e não apaga o arquivo. Ele passa na conferência, o app abre e a retomada termina.

## 11. Espaço em disco

Para um backup de 400 MB, quase todo de fotos já comprimidas:

| Momento | Além do estado atual |
| --- | --- |
| Hoje, no pico | ~1.200 MB (cópia do pacote, extraído, cópia de segurança) |
| Preparo | ~400 MB, mais uma folga do tamanho do banco para a migração |
| Aplicação | ~0: só renomeações |
| Entre aplicar e o banco novo passar na conferência | ~400 MB (o estado antigo). Numa Parada, até ela ser resolvida |
| Depois da limpeza | 0 |

- **Checagem prévia:** com o tamanho do arquivo conhecido, exige livres `1,2 × tamanho + 100 MB`. É estimativa: o banco
  comprime bem e o ZIP não informa o tamanho extraído antes. Tamanho desconhecido: pula esta checagem.
- **Durante a extração:** para se o espaço livre cair abaixo de 50 MB. Protege o aparelho e a aplicação.
- **A garantia real** não é a estimativa: disco cheio no preparo é falha sem mudança.

O espaço vem de `File.usableSpace` da pasta de trabalho. A mensagem informa quanto falta liberar.

## 12. Versão do banco e migrações

- **Versão maior que a do app:** recusada no preparo, como hoje (passo 5, antes de o Room abrir o arquivo), e de novo na
  conferência de `pronto/`. Importa porque o Room do app usa `fallbackToDestructiveMigrationOnDowngrade`: um banco assim que
  entrasse seria apagado por inteiro na primeira abertura normal. A abertura conservadora não tem essa opção.
- **Versão antiga (P3):** migrada no preparo, na cópia, com o app aberto. Falha de migração vira "backup inválido", com o
  estado antigo intacto e sem reiniciar.
- **App atualizado entre `pronto/` e a abertura.** A janela normal é de instantes, mas pode durar horas se o app não
  reabrir sozinho. O pacote é **recusado** (P11), mesmo que a atualização não mude a versão do banco. Quando muda,
  migrar ali seria depois do ponto sem volta, o que a P3 quis evitar. Nada foi trocado, o app abre com o estado antigo e avisa para repetir a restauração.
- **App atualizado durante uma Parada**, com `aplicando/` ou `conferindo/`. A troca já começou e só há caminho para a frente:
  o banco é trocado como está e migrado em `conferindo/`, **com o portão fechado e `antigo/` inteira**. Se a migração falhar,
  continua Parada.
- **App trocado por versão mais antiga** (que já conhece esta frente). Em `pronto/`, a P11 recusa: o `versionCode` é outro. Em
  `aplicando/`, a troca termina e a abertura conservadora para em `conferindo/`: Parada, sem apagar nada. **Limite, que já existe
  hoje:** se a versão antiga do app também tem versão de banco menor, abri-la destrói o banco **oficial**, com ou sem restauração
  (R6, C-134). A Play não rebaixa versão.

**Abrir fora do caminho oficial.** `Room.databaseBuilder` recebe o caminho absoluto de `preparando/novo/banco/meuponto.db`
como nome. `Context.getDatabasePath` aceita caminho absoluto e o devolve como está (`ContextImpl`, SDK 36), e é ele que o
`FrameworkSQLiteOpenHelper` usa. Efeito colateral: a trava entre instâncias da `sqlite-framework` cria um arquivo `.lck`
vazio em `cache/`, sob o caminho absoluto; o preparo o remove, e sobrar não faz mal. SUPOSIÇÃO: funciona da API 26 à 36,
com as migrações reais e com o banco oficial aberto ao mesmo tempo (M10).

**Recálculos únicos de dados.** Além das migrações do Room, `MigracaoManager` guarda em `files/datastore/migracoes` quais
recálculos já rodaram. No pacote completo essa pasta vem do backup e combina com o banco dele. Em `SO_BANCO` a pasta do aparelho é
preservada, e as marcas de "já feito" valeriam para um banco antigo que nunca passou pelos recálculos. Hoje isso não acontece
porque o fluxo apaga a pasta. A ação `refazer_recalculos`, que só roda com `aplicado/` (seção 7.6), desmarca os quatro recálculos
de ponto e a cópia da configuração de notificações, antes de `executarMigracoesPendentes()`. A marca do apelido fica: refazê-la
gravaria o apelido do aparelho por cima do que veio no backup.

## 13. Resíduos conhecidos

| # | Resíduo | Efeito |
| --- | --- | --- |
| R1 | Pasta de trabalho perdida inteira durante a aplicação | A abertura não percebe. Fora do modelo |
| R2 | Aparelho que **aceita** a sincronização de pasta e não a cumpre, somado a queda de energia. Inclui o que recusa uma vez e depois aceita sem ter gravado (S21). A recusa em si não é resíduo: é Parada (7.3) | Um nome pode voltar no tempo. `pronto/` de um pacote já recusado seria aplicado; `aplicando/` depois de o app já ter gravado no banco vira Parada, com tudo guardado |
| R3 | Foto alterada com o mesmo nome e tamanho | Não é percebida. No banco é, pelo hash |
| R4 | Algo gravado entre `pronto/` e o fim do processo | Substituído pelo backup, como tudo o que veio antes. São instantes |
| R5 | Parada em que tentar de novo não resolve: recusa permanente do sistema, banco que não abre de vez, ou combinação fora das tabelas | App bloqueado, **sem saída dentro do app**, com o estado antigo e o pacote guardados. Enquanto dura, backup automático, lembretes, avisos e sincronizações ficam parados (seção 8). Depende do diagnóstico ou de uma versão nova. Aceito pelo dono ao tirar o "voltar" (P2) |
| R6 | App antigo instalado por cima com estado ativo no disco | O app antigo não conhece a pasta e abriria estado misto; ao voltar o novo, Parada. Se a versão do banco dele for menor, o Room dele apaga as tabelas do banco oficial, como em qualquer rebaixamento hoje: correção própria, C-134. A Play não rebaixa versão |
| R7 | Backup traz estado de widgets e de bibliotecas em `datastore/` | Já é assim hoje; o worker de widgets redesenha |
| R8 | Marcação automática por local, lembretes e registro pelo relógio durante a Parada | Não acontecem e não são recuperados. É o motivo da notificação |
| R9 | Banco que se corrompe **em uso normal**, depois de a restauração terminar | O Room apaga o arquivo e cria outro vazio, como já faz hoje. Fora desta frente: C-133 (P10) |
| R10 | Processo morto sempre no mesmo ponto da abertura: migração de app atualizado durante uma Parada, aparelho sem memória, ou encerramento pelo sistema por demora | O app não abre **nem mostra a tela de parada**. O disco continua retomável e nada se perde (seção 7.4). Contra a demora não há guarda no código. No aparelho, uma volta com migração na abertura levou 5.099 ms até a tela (P17); o teste com lembrete real é do PR 5 |
| R11 | Backup que já nasceu errado: dado trocado ou `-wal` não incorporado antes de o backup ser gerado, ou `.db` solto alterado ou copiado sem o `-wal` dele | É restaurado como veio. Nenhuma conferência sabe o que a pessoa esperava. É assim hoje. O `-wal` não incorporado na geração do ZIP tem correção própria: C-135. No `.db` solto, a confirmação avisa antes (P15, seção 6.3) |
| R12 | Tarefas que ficam sem trabalho no sistema. A perda de uma entre duas foi medida, e a de uma tarefa cuja partida fez `UPDATE` também, sem tela e na instalação nova; a de todas só foi produzida no app de medição | Durante a Parada, **nada no app as devolve**. Com o portão aberto, as cinco periódicas só são reparadas na primeira abertura de tela de cada processo, 10 s depois (P18, seção 8.6; medição curta na 15.2). Sobra: a tarefa fica parada até essa abertura, e quem só usa widget ou relógio não a dispara; processo que morre antes dos 10 s não repara, e processo que vive muito não repara de novo; um trabalho entregue perto do fim da espera pode colidir e causar a própria perda, que se espera durar até a primeira abertura do processo seguinte. **Essa colisão não foi reproduzida** em 40 tentativas, e a frequência de perda dela não foi medida, nem o reparo (P22; etapa i, 15.2). O que há é de outros cenários: na instalação nova, **sem espera**, 5 perdas, reparadas em 5 de 5 na abertura seguinte, sempre antes do prazo e 1 delas com empurrão (API 36); e, com a espera e o prazo já vencido, perdas produzidas pelo roteiro, reparadas em 10 de 10 por API. **Também não são reparados:** fila avulsa perdida sem `restauracao_local/` no disco (uso normal ou partida `AGUARDANDO_DESBLOQUEIO`), tarefas do Glance e do AdMob, avulsas sem nome, login e backup manual. Backups automáticos e consulta de chamados seguem como hoje até a C-137 (P19). A notificação dispensada (P12) também espera uma partida. Os dados não são afetados |
| R13 | Nome de uma entrada do ZIP alterado depois de o backup ser gerado | Não é percebido: o CRC cobre só o conteúdo, e o nome não é comparado com o índice central. A foto sai com outro nome ou é ignorada. Conferir exigiria ler o índice inteiro |
| R14 | Processo que nasce antes do primeiro desbloqueio e continua vivo depois dele (P39, seção 7.1). **Risco não reproduzido**, nem provado nem descartado | O portão fica fechado nesse processo, e `ReagendarLembretesReceiver` retorna sem rearmar os lembretes (leitura de código). Uma partida com o portão aberto os rearma (seção 8). A correção preventiva sugerida pela revisão, encerrar o processo ao detectar o desbloqueio, **não foi adotada nem decidida** |
| R15 | Pasta `restauracao_local/` **vazia**, que sobra de um preparo cancelado ou com falha: `PreparoRestauracao.encerrar` apaga só `preparando/`. Só existe a partir do PR 5, que liga o preparo | A partida normal trata a pasta vazia como nada a fazer, mas num erro inesperado ela conta como existente (7.1), e um erro passageiro vira Parada sem haver restauração. A partida seguinte tenta de novo. A partir do PR 4, a partida seguinte com o portão aberto remove a pasta vazia depois do passo 4, e o "Entendi" também não a deixa para trás (7.6): a janela do risco vai da falha ou do cancelamento do preparo até essa remoção. **A rever no PR 5**; nada muda agora |
| R16 | `Error` (por exemplo `OutOfMemoryError`) num passo da conclusão com `aplicado/`: `ConclusaoDaRestauracao.tentar` só captura `Exception` | Os passos seguintes não rodam **neste processo**, inclusive o 4 (exceção escrita na 7.6). O "Entendi" fecha o aviso, a pasta fica e a partida seguinte repete. **A rever no PR 5, levar ao dono**; nada muda agora |
| R17 | A troca das duas filas com `REPLACE` roda em toda partida que encontra `restauracao_local/`. Com `aplicado/` ou `preparando/`, isso se repete até o "Entendi" conseguir limpar | A 8.6 já aceita cortar um envio em andamento. Falta dizer: se o corte cair entre o envio da foto e a marcação de sincronizado (`CloudSyncQueueWorker`), **a mesma foto pode subir duas vezes**. Leitura de código, não reproduzido. **A rever no PR 5, levar ao dono**; nada muda agora |
| R18 | Falha permanente com `aplicado/`: lista ilegível (P42) ou ação que sempre falha | A T2 volta a cada abertura, e os passos 3 e 4 se repetem a cada partida, inclusive em segundo plano. Se a ação que falha não for a `refazer_recalculos`, esta desmarca de novo a cada vez, e os recálculos rodam de novo em toda partida; com a lista ilegível, não, porque nenhuma ação roda. **A rever no PR 5, levar ao dono**; nada muda agora |
| R19 | Preparo novo com `aplicado/pacote.lista` no disco, isto é, com ação pendente: `PreparoRestauracao` aceita `aplicado/` como sobra e a apaga. Só existe a partir do PR 5, que liga o preparo | `aplicado/` é apagada no começo do preparo (`liberarLugar`), antes de o pacote novo existir. A ação pendente se perde, e nenhuma partida a repete, se depois disso o preparo falhar, for cancelado ou cair; e também se ele **der certo** e o pacote for recusado na abertura (P11, por exemplo) ou não chegar a ser aplicado: a partida acha `preparando/`, abre os dados de antes e não lê lista nenhuma. **A rever no PR 5, levar ao dono**: recusar o preparo nesse caso ou aceitar por escrito. Recusar tem um custo: na P42 a limpeza do "Entendi" nunca acontece, e o preparo novo é a única saída de dentro do app que não passa por excluir a conta. Nada muda agora |
| R20 | "Até resolver pelo suporte" (7.6, P42): a T2 só tem "Entendi", sem caminho para o suporte nem diagnóstico, que são da T1 | Com a lista ilegível, a pessoa vê "Backup restaurado" a cada abertura e nada na tela diz que há um problema ou a quem recorrer. **A rever no PR 5, levar ao dono**; a tela não muda agora |

## 14. Telas e textos

**Mockups de T1 a T6 aprovados pelo dono em 01/01/2027**, numa aprovação só. Eles ficam fora do git: os textos desta seção são o registro do
que foi aprovado. T1 a T4 são código do PR 4; **T5 e T6, do PR 5**. Títulos e botões dos diálogos que esta seção não cita ficam como são hoje (na T6 do primeiro uso: "Importar Backup de Arquivo",
"Cancelar" e "Importar").

| # | Item | Conteúdo | PR |
| --- | --- | --- | --- |
| T1 | Tela de restauração parada | Textos abaixo; "Tentar de novo" (principal) e "Enviar diagnóstico" (secundário) | 4 |
| T2 | Diálogo de restauração concluída (P5) | Título, uma frase e "Entendi". Sem data (P23) | 4 |
| T3 | Diálogo de restauração não concluída | Dados como estavam, repetir a restauração, "Entendi" | 4 |
| T4 | Notificação de restauração parada (P4, P9) | A ação primeiro; o que está parado. Abre a T1 | 4 |
| T5 | Restaurar indisponível (P6) e andamento pela lista (P31) | Explicação fixa na seção, ação apagada | 5 |
| T6 | Aviso do `.db` solto (P15, P16) | Aviso e texto corrigido; no primeiro uso, só a pergunta e o aviso | 5 |

**T1.** É uma `ComponentActivity` sem Hilt, com o tema padrão do app, claro ou escuro conforme o aparelho, porque a preferência de tema está em
`datastore`. Não mostra dado da pessoa, então não passa pela tela de bloqueio. Aberta com o portão aberto (pela notificação ou recriada
pelo sistema), segue para a `MainActivity`.

- **Molde:** o de `BloqueioScreen`: miolo que rola e botões presos na base. Ícone `Restaurar`, que some com fonte 2,0×. "Não desinstale…" é o
  primeiro item do cartão, em destaque, para ficar visível com fonte 2,0× sem rolar. **Exceção (P36):** o estado depois de uma tentativa que falhou, abaixo.
- **Um texto só** para os oito motivos de `MotivoParada`, inclusive `SINCRONIZACAO_RECUSADA` (P13, P24). O motivo vai no diagnóstico.
- **Depois de uma tentativa que falhou (P26, seção 9):** a frase entra entre o texto de abertura e o cartão, como mensagem de apoio, na cor normal
  de texto, sem cor de erro. É anunciada ao leitor de tela (`liveRegion` educada, como o erro da `BloqueioScreen`). Lá o texto surge
  com a tela já aberta; aqui ele nasce junto com ela. O TalkBack o leu depois do título, no emulador, em 02/01/2027 (S28): não foi preciso fazê-lo entrar depois do primeiro desenho.
  **Mostrado ao dono e decidido em 01/01/2027, à noite (P36).** O desenho que faltava, no Claro com fonte normal e 2,0×, foi visto por ele; o do Escuro 1 já existia, com
  fonte normal.
- **Fonte 2,0× nesse estado (P36):** a frase empurra o cartão, e ao abrir o aviso "Não desinstale o app nem limpe os dados dele." pode não aparecer inteiro. No mockup, a
  360 × 760, só a primeira linha dele aparece (medida do HTML, não do app). O dono aceitou que role. **A decisão de 01/01/2027 (noite) substitui, só nesse estado e com fonte 2,0×,** a
  exigência do molde, "para ficar visível com fonte 2,0× sem rolar". Sem a frase, e com fonte normal, ela continua valendo. Nos dois casos a tela é uma só, com os
  mesmos textos na mesma ordem, os dois botões ficam sempre à vista e o cartão inteiro é alcançável ao rolar.
- **"Tentar de novo"** reinicia o processo (seção 9).
- **"Enviar diagnóstico"** compartilha **texto** (`ACTION_SEND`, `text/plain`): motivo, item, etapa, nomes de estado, contagens e tamanhos, espaço
  livre, versões do app, do banco e do Android. Sem nome de arquivo, emprego, conta ou conteúdo. O destinatário vai em `EXTRA_EMAIL` (P27),
  fora do texto, com o endereço que o app já usa nos chamados: `SUPORTE_EMAIL`, em `presentation/util/ChamadoShareUtils.kt:9`. A constante é
  privada e passa a ser visível no módulo; não se cria outra cópia do endereço.

**T2 e T3.** No molde do `DialogoSairSemSalvar`: `ThemedAlertDialog` com `BotaoPrincipal` na largura toda, sem ícone. Não fecham com voltar nem com
toque fora. Depois do "Entendi", o botão mostra "Concluindo…" (P35, seção 7.6).

**T5.** A linha fixa fica no alto da seção aberta, com a aparência do aviso "Verificando conexão…", e a ação fica apagada, sem aceitar toque:

| Entrada de restaurar | Onde | Indisponível durante |
| --- | --- | --- |
| Menu ⋮ dos arquivos do Google Drive, Dropbox e OneDrive | `BackupNuvem.kt:185` | Restauração do aparelho |
| Menu ⋮ em "Neste aparelho" e em "Ver todos" | `BackupLinhas.kt:101`, comum às duas listas | Restauração da nuvem |
| Botão de "Detalhes do backup" | `BackupDetalhes.kt:369` | Restauração da nuvem |
| Linha "Restaurar de um arquivo" | `BackupMigracaoManutencao.kt:39` | Restauração da nuvem |

"Ver todos" e "Detalhes do backup" são diálogos e cobrem a seção: a linha aparece também dentro deles. Em "Restaurar de um arquivo" a explicação
troca a descrição da linha e continua legível; só o título e o ícone se apagam.

**T6.** O aviso vem logo depois da pergunta, na cor normal de texto, em destaque sobre o resto. **Rolagem:** com fonte 2,0× o texto não cabe em 360 × 760, e
`ThemedAlertDialog` (`ThemedDialogs.kt:63`) repassa o texto ao `AlertDialog` do Material sem rolagem (por leitura; a captura prova). O PR 5 a acrescenta
**no texto da confirmação**, em `ConfirmacaoImportarBackup.kt` (arquivo a criar no PR 5), usado nos três lugares. Não em `ThemedAlertDialog`: outros diálogos dele já têm lista que
rola nesse espaço (`BackupLocalLista.kt`, `BackupDetalhes.kt`).

**Nenhum componente novo, com quatro acréscimos pequenos a componentes que existem.** Todos têm padrão que mantém as telas de hoje iguais:

| Componente | Acréscimo | Por que não basta o que há | PR |
| --- | --- | --- | --- |
| `BotaoPrincipal` (`Botoes.kt:38`) | `ocupado = false`: indicador no lugar do ícone e toque desligado, com a cor do botão esmaecida | Só tem `enabled` e ícone; desabilitado, usa o cinza padrão do Material, e o desenho aprovado mostra a cor do botão esmaecida | 4 |
| `ItemMenuAcao` (`CartaoComMenu.kt:89`) | `habilitado = true` | Não tem estado desabilitado. Texto e ícone recebem cor fixa: desligar só o toque não os apagaria | 5 |
| `LinhaAcaoBackup` (`BackupMigracaoManutencao.kt:57`, privada) | `habilitado = true` | Só tem `ocupado`, que troca o ícone por um indicador | 5 |
| `AvisoVerificando` (`BackupNuvemProvedor.kt:93`, privada) | Visível no módulo, sem mudar a aparência | A linha fixa da T5 e o andamento da lista ficam em outros arquivos | 5 |

O botão de "Detalhes do backup" é um `OutlinedButton` e já aceita `enabled`. O bloqueio do voltar mantém a aparência, e as mensagens usam os avisos que
já existem.

**Textos.** Frases em `res/values/strings*.xml`, nunca fixas no código. Falhas do preparo usam as chaves de
`TextoBackupLocal`, com `strings_dom_backup_local.xml`; tela, avisos e notificação usam `strings_backup.xml`. Log e
diagnóstico ficam em português dentro de `textoTecnico(...)`. Nenhum `.message` de exceção vai para a tela.

**Textos finais do PR 4**

| Uso | Texto |
| --- | --- |
| T1, título | A restauração não terminou |
| T1, abertura | O app não conseguiu concluir a restauração do backup. Nada foi apagado. |
| T1, depois de tentar | Tentamos agora e ainda não deu certo. |
| T1, cartão, 1 | Não desinstale o app nem limpe os dados dele. |
| T1, cartão, 2 | O registro automático, os lembretes e o backup automático ficam parados até isso se resolver. Anote seus horários para registrar depois. |
| T1, cartão, 3 | Se tentar de novo não resolver, envie o diagnóstico ao suporte. |
| T1, botões | Tentar de novo / Enviar diagnóstico |
| T2, título e texto | Backup restaurado / O app está com os dados do backup. |
| T3, título e texto | A restauração não foi concluída / Seus dados estão como antes dela. Para usar o backup, repita a restauração. |
| T2 e T3, botão | Entendi; depois do toque, Concluindo… |
| T4, título | A restauração não terminou |
| T4, texto | Toque para resolver. O registro automático de ponto, os lembretes e o backup automático estão parados. |
| T4, canal e descrição | Restauração de backup / Avisa quando uma restauração de backup não termina. |
| Relógio (PR 3) | Abra o Meu Ponto no celular para concluir a restauração. |

**Textos finais do PR 5**

| Uso | Texto |
| --- | --- |
| Antes de reabrir, nos três caminhos locais | Backup conferido. O app vai reabrir para concluir a restauração. |
| T5, na nuvem | Restaurar está indisponível: há uma restauração de backup do aparelho em andamento. |
| T5, no aparelho | Restaurar está indisponível: há uma restauração da nuvem em andamento. |
| T5, "Restaurar de um arquivo" | Indisponível: há uma restauração da nuvem em andamento. |
| T5, andamento pela lista | Conferindo o backup de %1$s. O app vai reabrir quando terminar. |
| T6, pergunta em "Importar" e no primeiro uso | Deseja importar este arquivo de backup? |
| T6, pergunta na lista | Deseja restaurar o backup de %1$s? |
| T6, aviso, nos três lugares | Este tipo de arquivo não pode ser conferido por inteiro. Ele pode não ter os últimos registros. |
| T6, efeito, em "Importar" e na lista | Isso substituirá os dados do aplicativo, como empregos e registros. Imagens, logos e preferências continuam como estão. |
| T6, fim, em "Importar" e na lista | Esta ação NÃO pode ser desfeita. |

**Falhas do preparo, com o app aberto** (seção 6). As chaves já estão na `master`, do PR 2; o PR 5 as mostra **sem prefixo** (P34), nos dois caminhos da tela
de backup: "Importar" e lista, que hoje usa "Erro na restauração: ". A resposta do dono nomeia só o prefixo de "Importar"; tirar também o da lista é leitura
desta spec, com base no mesmo motivo.

| Uso | Texto |
| --- | --- |
| Sem espaço | Não há espaço para restaurar este backup. Libere cerca de %1$s e tente de novo. Nada foi alterado. |
| Já em andamento | Já existe uma restauração em andamento. |
| Aparelho que não confirma a gravação (passo 1). **É do preparo, não da T1** | O aparelho não confirmou a gravação dos arquivos, e sem isso não é seguro restaurar. Nada foi alterado. |
| Preparo recusado pelo sistema | Não foi possível preparar este backup. Nada foi alterado. |
| Pacote cortado | O arquivo de backup está incompleto. Nada foi alterado. |
| Banco não migrou | Este backup não pôde ser convertido para a versão atual do app. Nada foi alterado. |

**A nuvem não muda (decisão 5).** Ela usa "Backup restaurado com sucesso. Reabrindo o app..." e "Erro na restauração: ", das mesmas chaves que o local usa hoje.
O PR 5 cria chaves novas para o local e não edita essas duas. A T3 também precisa de chave própria: `backup_restauracao_nao_concluida` já existe, com outro
texto, da nuvem. O aviso do `.db` solto já tem a dele, `backup_restauracao_db_solto_aviso`.

## 15. Medições antes de codar

### 15.1 O que medir

P8 e P14: **no emulador já; no aparelho do dono, M1, M2 e M4 antes do PR 1 (feito em 31/12/2026, com a M3) e as outras antes do PR 5.** As
medições usam um **app de medição à parte**, com pacote próprio, que
cria os mesmos diretórios na área dele e não alcança os dados do Meu Ponto. No aparelho, mesmo assim: backup antes, com o
app parado (`adb shell am force-stop <pacote>` e então `adb exec-out run-as <pacote> tar -cf - databases files no_backup`),
conferência de hashes depois e restauração se algo mudou. Nada é desinstalado, exceto o app de medição.

| # | O que medir | Como | Confirma | Derruba, e o que muda |
| --- | --- | --- | --- | --- |
| M1 | Sincronizar uma pasta | No app de medição, em `no_backup/`, `files/` e `databases/`: `FileChannel.open(pasta, READ).force(true)` e `Os.fsync` | As chamadas não lançam nos três lugares. **Não prova durabilidade**, só que o sistema aceita o pedido | Se só uma funciona, usa-se ela. Se nenhuma, a restauração seria recusada sempre (seção 6, passo 1): volta ao dono antes de codar |
| M2 | Renomear entre os três lugares | `Os.stat(...).st_dev` de cada um; depois `Files.move(ATOMIC_MOVE)` de pasta com 2.000 arquivos e de arquivo de 50 MB, de `no_backup/` para `files/` e `databases/` e de volta. Não usar `mv` do shell, que copia quando não consegue renomear | Mesmo `st_dev`, nenhuma exceção, tempo de uma pasta grande igual ao de uma pequena | Recusa (`EXDEV`) derruba o desenho: não há plano B de cópia. Volta ao dono |
| M3 | Renomear sobre destino existente | Pasta sobre pasta vazia e sobre pasta com arquivos; arquivo sobre arquivo | Sobre pasta com arquivos lança e nada muda | Substituir sem erro obriga a conferir o destino antes de mover (seção 7.3) |
| M4 | Duração da troca | Estado antigo e novo de 400 MB (2.000 arquivos de 200 KB) e banco de 50 MB: listar, conferir, hash, renomear, sincronizar. 5 repetições, depois de reiniciar o aparelho | Pior caso até 2 s | De 2 a 5 s: aceito, com a tela de abertura do sistema cobrindo. Acima de 5 s: volta ao dono. A partida não sabe se nasceu de uma tela, então adiar para quando uma abrir exige mudar o desenho. **Aconteceu no aparelho:** o tempo interno ficou em até 4.283 ms, mas uma volta levou 5.099 ms até a tela. Voltou ao dono, que decidiu seguir (P17) |
| M5 | Reinício | No app de medição, a sequência da seção 9, 20 vezes, com registro de `pid` e hora | O processo antigo sempre termina; o novo nasce com outro `pid`, sem sobreposição | Se não reabrir, nada muda: aplica na próxima abertura. Se houver sobreposição, volta ao desenho |
| M6 | Ordem da partida | No app de medição, um `ContentProvider` com `initOrder` alto e registro em `attachBaseContext`, provedor e `onCreate` | `attachBaseContext` primeiro | Derruba a seção 7.1 |
| M7 | Bibliotecas em `files/datastore` | Só leitura no app real: `adb shell run-as <pacote> ls -laR files/datastore` antes e depois de forçar parada e abrir | Mostra `firebaseSessions/` e outros arquivos de terceiros. É a base da linha "recriada" | Arquivo inesperado de terceiros em outra das quatro pastas: a linha "recriada" teria de valer também para ela (seção 7.3) |
| M8 | Duração do preparo | Gravar 2.000 arquivos de 200 KB com `fsync` um a um, e sem | Até 60 s com `fsync` | Acima disso: `fsync` por arquivo só no fim, em lote, e medir de novo |
| M9 | Partida pelo WorkManager com o portão fechado | No app de medição: `Configuration.Provider` com a fábrica da seção 8.2, `onCreate` que volta antes de `super`, tarefa agendada, processo morto (`am kill`), `cmd jobscheduler run -f`. Repetir com `pronto/` e com `aplicando/` presentes | O processo nasce, a tarefa responde `retry`, nada quebra, e ela roda de verdade depois de o portão abrir | Derruba a seção 8.2: levar ao dono |
| M10 | Abrir e migrar banco por caminho absoluto | Room 2.7.0 com banco de teste em `no_backup/.../meuponto.db`, versão 1 para 2, com outro banco aberto em `databases/`; fechar e listar o que sobrou | Migra, não toca em `databases/`, fecha sem `-wal` com dados | Migrar abrindo o arquivo com `SQLiteOpenHelper` próprio e as mesmas `MIGRATIONS` |
| M11 | Abrir o Room em `attachBaseContext` | Mesmo banco, 50 MB, com o `base` e `getApplicationContext()` nulo: abrir, `quick_check`, checkpoint, fechar; com e sem migração | Funciona e, somado ao M4, fica no limite do M4 | Não abre ali: usar `SQLiteDatabase` direto para conferir, e a migração volta ao desenho. Lento: trocar `quick_check` por leitura das tabelas principais |
| M12 | Notificar com o portão fechado | Partida por tarefa e por alarme: criar o canal e notificar em `onCreate`, sem `super`; tocar | Aparece e abre a tela, com o app fechado | Notificar a partir de cada entrada da tabela 8.3 |

Emulador API 26: repetir M1, M2, M3, M6, M9, M10 e M11, para cobrir a versão mínima. As revisões 3 a 5 não dispensaram nenhuma:
todas sustentam partes que ficaram.

**Complemento da M9, feito em 31/12/2026 (emuladores API 36 e 26).** Tarefas sem trabalho no sistema e sem número no banco do WorkManager,
portão aberto, uma tarefa nova enfileirada: **nenhuma volta a ter trabalho** (seção 8.2). O resultado contraria o que o plano esperava e
levou à P18. Uma partida que termina em Parada não enfileira nada, como esperado.

**Primeira medição da P18 (emulador, APIs 36 e 26): feita em 31/12/2026 e 01/01/2027.** Parou pelo critério, no caso 4, e a P18 voltou ao dono.
Resultado na seção 15.2. O roteiro era este:

*Estado de partida dos casos 1 a 3:* tarefa única `ENQUEUED`, sem trabalho no `JobScheduler` e sem número de trabalho no banco do WorkManager; processo
morto por SIGKILL. Não usar `am kill` nem parada forçada: na API 36 o WorkManager lê isso como parada forçada e reagenda tudo sozinho.
O banco do WorkManager não pode ter número órfão de outra tarefa: na M9, um deles fez as antigas voltarem. O controle é da mesma rodada.

| # | Caso, com o portão aberto | Esperado | Se não for assim |
| --- | --- | --- | --- |
| 1 | A partida reenfileira a **mesma** periódica com `UPDATE`; o processo morre antes do prazo | O trabalho volta ao `JobScheduler` e a tarefa roda no prazo | Parar e voltar ao dono |
| 2 | O mesmo, com a avulsa e `REPLACE` | Idem | Parar e voltar ao dono |
| 3 | Controle: as mesmas duas com `KEEP` | O trabalho **não** volta | O estado não foi reproduzido: a medição não vale |
| 4 | Periódica sadia, várias partidas com `UPDATE` dentro do período, ao lado de um controle sem partidas. Repetir com a tarefa em espera depois de `retry` | Roda na mesma hora que o controle | Parar e voltar ao dono: o `UPDATE` adia a tarefa |
| 5 | Partida provocada pelo trabalho da própria periódica, por vários períodos. O `UPDATE` sai de uma corrotina em segundo plano, disparada no `onCreate`, como no app. Registrar o que veio primeiro, o `UPDATE` ou o início da tarefa; cobrir as duas ordens, atrasando o `UPDATE` se preciso | Roda em todo período e fica com trabalho para o seguinte. Anotar se roda duas vezes | Se deixar de rodar: parar e voltar ao dono |
| 6 | Duas periódicas de prazos juntos, por vários períodos, com `UPDATE` em toda partida | A perda que surgir é reparada na partida seguinte | Parar e voltar ao dono |

Matar o processo só depois de o enfileiramento terminar. O resultado vale por política e por API: uma célula que falhe já para.

**Segunda medição da P18, "P18 revista" (emulador, APIs 36 e 26): feita em 01/01/2027. Histórico.** Testou o mecanismo da revisão 10: reparo sempre que o app vem
para a frente, sem espera. Atingiu o critério de parada na etapa (f), nas duas APIs, e a P18 voltou ao dono. Resultado na seção 15.2. O que a primeira não mediu dos casos 5 e 6
deixou de ser pedido, porque era `UPDATE` em partida sem tela. O roteiro era este:

*Regras de todas as etapas:*

- O app de medição fazia como a seção 8.6 da revisão 10: `KEEP` em `Application.onCreate` e `UPDATE` no `ON_START` do `ProcessLifecycleOwner`, cada um na sua
  corrotina. Cada pedido grava política, hora e origem (partida ou tela).
- Uma periódica só por cópia do app. Morte por SIGKILL, depois de o enfileiramento terminar; nunca `am kill`. Nenhum número órfão no banco do WorkManager.
- **Volta com estado salvo**, em (c) e (e): Home, esperar a tela parar, SIGKILL e reabrir a mesma tarefa pelos recentes. Só vale se o app gravou que `savedInstanceState`
  não era nulo. Matar com a tela na frente não serve: ela pode renascer sem estado.
- "Ficou boa" é concluir, pelo banco do WorkManager, e ter trabalho no `JobScheduler` para o período seguinte.
- **Volta válida:** nas etapas (a) e (b), a cópia de controle, sem agendamento nenhum na partida, também rodou. Se o sistema não soltou nem o trabalho
  dela, como aconteceu na API 36, a volta não conta. Limite de 3 tentativas por volta pedida. Célula que não chega ao n é **"não medida"**, nunca "passou".

| # | Etapa | n por API | Passa se | Volta ao dono se |
| --- | --- | --- | --- | --- |
| a | **Partida sem tela.** Repetir o caso 4 em espera: `retry`, 4 aberturas da tela dentro da espera, cada uma seguida de SIGKILL, e depois o próprio trabalho inicia o processo, sem tela. Ao lado, além do controle, uma cópia com a regra antiga (`UPDATE` em toda partida) | 20 | Nenhum `UPDATE` na partida sem tela, e a tarefa ficou boa em 20 de 20. A cópia com a regra antiga perdeu ao menos uma vez: sem isso a bancada não reproduz a perda, e a etapa não vale | Qualquer perda na cópia com a regra nova |
| b | **A corrida que sobra.** Tarefa em espera, com a tela aberta na hora da entrega. Em b1, processo morto e tela aberta entre 2 s antes do prazo e a entrega; em b2, processo recém-nascido pelo trabalho e tela aberta em até 3 s. Registrar o que veio primeiro: `UPDATE`, entrega ou início da tarefa | 10 de b1 e 10 de b2 | Não há número que passe sozinho: a etapa mede a **frequência** da perda. Cada perda segue para (d) | Qualquer perda: reparada em (d), volta com a frequência; não reparada, volta como falha |
| c | **Trabalho sumido, processo morto, tela aberta.** Repetir os casos 1 e 3 pelo caminho novo: o pedido sai do `ON_START`. O caso 2 não se repete: o `REPLACE` da avulsa não muda de lugar, continua saindo da partida, como foi medido. Três aberturas com a tela nova e três com estado salvo. Controle: cópia sem o reparo, só com o `KEEP` da partida | 6 com reparo e 6 de controle | O trabalho voltou e a tarefa rodou em processo novo, 6 de 6. No controle, 0 de 6: se voltar, o estado não foi reproduzido e a etapa não vale | Alguma não voltou |
| d | **Perda seguida de nova abertura.** Toda perda de (b) e de (f): SIGKILL e a tela aberta de novo. Se forem menos de 5, completar com o mesmo estado final produzido pelo roteiro (`ENQUEUED`, com tentativa contada, sem trabalho e sem número), anotado à parte | 5 ou mais | Todas ficaram boas depois de **uma** abertura | Qualquer uma que não |
| e | **Uma vez por abertura.** Tarefa sadia: abrir; girar a tela; sair por mais de 1 s e voltar; voltar com estado salvo, em processo novo | 10 | `UPDATE` contado: 1, 0, 1 e 1. O prazo gravado não muda em nenhuma | O prazo mudou. Contagem errada não é do dono: o ponto do código é revisto e (a) a (f) recomeçam |
| f | **Instalação nova.** Primeira abertura, com o primeiro `KEEP` e o `UPDATE` na mesma partida. Na primeira medição houve perda na primeira execução, com duas tarefas juntas | 10 | A primeira execução terminou e a tarefa ficou boa, sem perda | Qualquer perda, com o resultado de (d) |

*Critério de parada daquela medição.* **Passou** só com as seis etapas completas nas duas APIs, todas na coluna "Passa se". **Volta ao dono**, e o PR 3 não começa: qualquer
linha da última coluna, célula "não medida" (etapa que "não vale" conta como não medida), **ou qualquer perda em (b) ou em (f), mesmo reparada em (d)**.
A condição do dono foi "se a perda ainda aparecer, volta ao dono", e vale ao pé da letra: a perda reparada em (d) também volta a ele, com a frequência
medida e o resultado de (d), e é ele quem decide se ela fica como o resíduo da seção 8.6.

*Por que 20 em (a).* A perda medida foi de 2 em 10. Nessa taxa, 10 voltas sem perda sairiam por acaso em cerca de 11% das vezes; 20 voltas, em cerca de 1%.
Mesmo 20 de 20 não prova que a perda é impossível. O mesmo vale para (b): nenhuma perda em 20 não quer dizer que ela não acontece.

*O que ela não cobre:* o app real, com as cinco juntas e a partida mais lenta (conferência do PR 3), e o `REPLACE` das filas na partida
iniciada por elas (conferência do PR 4).

**Medição curta da P18 (emulador, APIs 36 e 26, antes do PR 3): feita em 01/01/2027. Critério de parada não atingido** (resultado na seção 15.2). O roteiro fica como foi pedido. Testa só o que a revisão 11 mudou: uma vez por processo e a espera. As etapas (a) e (c) não
se repetem: a partida sem tela continua sem `UPDATE`, e o pedido que devolve o trabalho é o mesmo, 10 s mais tarde. A (b) se repete, porque a espera mudou o que acontece quando a entrega cai com a tela aberta.

*Regras.* Valem as da segunda medição (uma periódica por cópia, SIGKILL, nenhum número órfão, "ficou boa", 3 tentativas por volta, "não medida"; em (b), a cópia sem agendamento), e mais:

- O app de medição passa a fazer como a seção 8.6 de agora: `KEEP` em `Application.onCreate`; `UPDATE` só no primeiro `ON_START` do processo, depois de 10 s. Grava a hora do `ON_START`,
  a do pedido, a da entrega e a do início e do fim da tarefa.
- **Hora de matar**, menos na primeira abertura de (h): só depois de o pedido da tela estar gravado e de passarem mais 15 s. O roteiro anterior matava 8 s depois do pedido e, com a espera, pararia antes dela.
  A cópia sem reparo, que não grava pedido, morre na mesma hora da cópia com reparo.
- **Interrompida com trabalho** (P20): conta-se quantas foram, acompanha-se até a tarefa concluir e a medição segue. Só perda de trabalho para o PR 3. A resposta do dono era sobre a
  instalação nova; em 01/01/2027, à tarde, ele confirmou que vale em todas as etapas e na conferência do PR 3 no app real.
- **API 36, empurrão** (P21): pode ser usado. Primeiro sem ele; se o sistema não soltar o trabalho, liga-se. Cada volta grava se ele estava ligado e em que momento (na entrega, na primeira execução
  ou só na conclusão), e a célula sai como "com empurrão". Na segunda medição ele ficou ligado nas primeiras execuções de (f) sem se saber se muda o desfecho: aqui, em (f) e (i), só depois da
  primeira execução, salvo se ela não sair sem ele.

| # | Etapa | n por API | Passa se | Volta ao dono se |
| --- | --- | --- | --- | --- |
| f | **Instalação nova, com a espera.** Como a (f) anterior. Alternada com uma cópia de controle na regra da revisão 10, sem espera | 20, e 20 do controle | Nenhuma perda nas 20, e a tarefa ficou boa. Anotar quantas primeiras execuções foram interrompidas com trabalho. O controle perdeu ao menos uma vez: sem isso a bancada não reproduz a perda, e a etapa não vale | Qualquer perda, mesmo reparada em (d) |
| b | **Entrega perto da abertura da tela, com a espera.** Tarefa em espera depois de `retry`. Em b1, processo morto e tela aberta entre 2 s antes do prazo e a entrega: a entrega cai logo depois de o processo nascer. Em b2, processo recém-nascido pelo trabalho e tela aberta em até 3 s: a entrega cai pouco antes da tela. Nos dois, o `UPDATE` só sai 10 s depois. A volta só conta se a entrega caiu a no máximo 4 s do `ON_START`, antes ou depois; fora disso, repetir, mas uma perda nela vale como perda | 10 de b1 e 10 de b2 | Nenhuma perda, e a tarefa ficou boa. Anotar se ela já tinha terminado quando o pedido saiu | Qualquer perda, mesmo reparada em (d) |
| e | **Uma vez por processo.** Tarefa sadia: abrir; girar; sair por mais de 1 s e voltar; voltar com estado salvo, em processo novo. Esperar 15 s depois de cada passo | 10 | `UPDATE` contado: 1, 0, 0 e 1, cada um pelo menos 10 s depois do `ON_START`. O prazo gravado não muda | O prazo mudou. Contagem errada não é do dono: o ponto do código é revisto e a medição recomeça |
| g | **Reabrir com o prazo já vencido.** Tarefa sem trabalho e sem número, produzida pelo roteiro, processo morto; esperar o prazo passar em pelo menos 60 s; abrir a tela e deixá-la aberta 60 s. Ao lado, uma cópia de controle só com o `KEEP` da partida, sem o reparo | 10, e 10 do controle | Ficou boa depois dessa abertura, 10 de 10, sem ter rodado antes do pedido. No controle, 0 de 10 voltou a ter trabalho ou rodou: se voltar ou rodar, não se sabe se foi o reparo, e a etapa não vale. Anotar se rodou com a tela na frente e se foi interrompida | Qualquer uma que não ficou boa |
| h | **Espera cortada.** Tarefa sem trabalho, com prazo que não vença durante as aberturas: abrir e matar entre 2 e 8 s depois do `ON_START`; abrir de novo, deixar passar o pedido e matar. Ao lado, a mesma cópia de controle, só com `KEEP` | 3, e 3 do controle | Nenhum `UPDATE` na primeira abertura; o trabalho voltou depois da segunda, e a tarefa rodou em processo novo. No controle, 0 de 3 voltou: se voltar, a etapa não vale | A segunda abertura não reparou |
| d | **Perda seguida de nova abertura.** Toda perda de (f), (b), (g) e (i): SIGKILL e a tela aberta de novo, por mais que a espera | Todas | Ficaram boas depois de **uma** abertura | Qualquer uma que não |
| i | **Colisão provocada no fim da espera (P22). Fora do critério de parada.** Tarefa em espera, processo morto, tela aberta de modo que o prazo caia entre 9 e 11 s depois do `ON_START`, variando o alvo entre as voltas. A volta só conta se a tarefa foi entregue ou começou a no máximo 2 s do pedido do `UPDATE`, antes ou depois | 20 | Não há "passa": mede a **frequência**. Anotar o que veio primeiro (pedido, entrega ou início), quantas ficaram boas, interrompidas com trabalho e perdidas, e o resultado de (d) | O número volta sempre, como informação. Perda aqui não para o PR 3 |

*Critério de parada.* **Passou** só com (f), (b), (e), (g) e (h) completas nas duas APIs, todas em "Passa se", e com toda perda reparada em (d). **Volta ao dono**, e o PR 3 não começa: qualquer linha da última
coluna de (f) a (d), célula "não medida" dessas etapas (etapa que "não vale" conta como não medida), **ou qualquer perda em (b) ou em (f), mesmo reparada em (d)**: a regra dele continua valendo ao pé da letra.

**A única exceção é a colisão provocada da etapa (i), por decisão do dono de 01/01/2027, à tarde (P22).** A perda ali fica registrada como resíduo conhecido (seção 8.6 e R12), não para o PR 3 sozinha, e o número
volta a ele. A exceção não vale para uma perda que apareça em (b) ou (f), mesmo que a causa seja a mesma.

*Leitura desta spec, não dita pelo dono:* se (i) não chegar ao n, escreve-se o que foi obtido e **o número, ou a falta dele, vai ao dono antes de o PR 3 começar**: a P22 pede a medição, e sem ela quem decide
seguir é ele. Perda em volta de (i) em que a entrega caiu fora da janela provocada não é a colisão: conta como perda de (f). Se uma perda de (i) **não** for reparada em (d), já não é a colisão, é o reparo que
falhou: volta ao dono como qualquer linha de (d).

*O que aconteceu (01/01/2027).* A (i) chegou às 20 voltas por API pela regra da tabela, mas nenhum pedido pegou uma execução em andamento: a colisão não foi reproduzida. Isso foi levado ao dono antes do PR 3, e ele
decidiu começar o PR 3 (P22, resultado, seção 2).

*Por que esses números.* Em (f), 20: juntando as duas APIs, a perda foi de 5 em 23. Na API 36, a menor taxa, 2 em 13, 10 voltas sem perda sairiam por acaso em cerca de 19% das vezes; 20 voltas, em
cerca de 4%. Na taxa da API 26, 3 em 10, 20 voltas sem perda sairiam em menos de 0,1%. Mesmo 20 de 20 não prova que a perda é impossível, nem que 10 s bastam no app real. Em (b), o mesmo n da segunda medição,
para comparar. Em (i), 20 como em (f), para comparar as taxas.

*Risco conhecido do controle de (g).* A seção 8.2 mediu tarefa sem trabalho rodando com o processo vivo até o prazo, logo depois de enfileirar outra. Com o prazo já vencido e a tela aberta 60 s, o controle pode rodar
sozinho. Fazer uma volta dele antes das outras: se rodar, a etapa não prova o reparo, e isso se leva ao dono antes de gastar as 10.

*Se (f) e (b) passarem*, 10 s ficam como valor do código. A S26 só fica confirmada na amostra se também não houve execução interrompida em (f). *Se não passarem*, não se aumenta a espera por conta própria: volta ao dono. **Passaram, sem execução interrompida em (f):** ficam os 10 s, e a S26 está confirmada só nessa amostra.

*O que ela não cobre:* as cinco periódicas juntas, com trabalho de verdade e com rede, no app real (conferência do PR 3); e processo congelado.

### 15.2 Resultados das medições

Rodadas de 30 e 31/12/2026, em emulador (API 36 e 26) e, para M1 a M4, no aparelho do dono (SM-S948B, API 37, 31/12/2026). Com isso a P14
está cumprida. As outras faltam no aparelho e vêm antes do PR 5, inclusive a M7 inteira. A fonte dos números é
`tools/medicao-c122/RESULTADOS.md`, no PR #330.

| # | Onde e n | Resultado | Estado |
| --- | --- | --- | --- |
| M1 | API 36, 26 e 37, 4 pastas em cada | `FileChannel.force` e `Os.fsync` aceitos em `no_backup/`, `files/`, `databases/` e `cache/`; no aparelho, de 0,5 a 3,7 ms. Não prova durabilidade | medido no emulador (API 36 e 26) e no aparelho (API 37) |
| M2 | API 36, 26 e 37, 72 renomeações em cada; no emulador, mais 8 séries de tempo | Todas atômicas, sem `EXDEV`; o tempo não cresce com o tamanho. No aparelho, o mesmo `st_dev` nas quatro pastas e até 45 µs por renomeação | medido no emulador (API 36 e 26) e no aparelho (API 37) |
| M3 | API 36, 26 e 37, 15 casos em cada | Pasta com arquivos recusa; arquivo sobre arquivo e pasta sobre pasta vazia substituem sem erro. Igual nas três | medido no emulador (API 36 e 26) e no aparelho (API 37) |
| M4 | Emulador: API 36, 39 frias e 40 quentes; API 26, 10 frias e 10 quentes | Pior caso frio: 4.944 ms na 36; na 26, 984 ms sem migração e 1.929 ms com. Pior quente: 1.997 ms na 36 e 1.472 ms na 26 | medido no emulador (API 36 e 26) |
| M4, aparelho | API 37: 10 quentes (5 com migração) e 4 frias (2 com migração), com 105.000 linhas | Quente: até 598 ms. Fria sem migração: 1.004 e 610 ms por dentro, 1.810 e 1.107 ms até a tela. Fria com migração: 1.816 e 4.283 ms por dentro, 2.497 e **5.099 ms** até a tela | medido no aparelho (API 37); n = 2 por caso frio, abaixo das 5 repetições pedidas |
| M5 | API 36, 20 por forma | `exit` e `kill` depois de abrir a tela: 40 de 40 reabriram, sem sobreposição; por alarme não reabriu | medido só na API 36 |
| M6 | API 36 e 26, 3 partidas em cada | `attachBaseContext` antes de todos os provedores: na 26, observado direto com MobileAds, Firebase, ML Kit, `FileProvider` e `startup`. A ordem entre provedores de mesmo `initOrder` muda de uma API para a outra: não contar com ela | medido no emulador (API 36 e 26) |
| M7 | Só existe no aparelho | Não feita. Anotado na rodada A: depois de reiniciar, o Meu Ponto subiu sozinho e mexeu em `files/datastore`, em arquivos do Firebase e no `-shm` | falta |
| M8 | API 36, 5 por modo | Pior caso com `fsync` por arquivo: 4.937 ms, contra o limite de 60 s | medido só na API 36 |
| M9 | Portão: API 36, 2 rodadas limpas; API 26, 1 ciclo por estado. `corrida`: 10 voltas na 36, mais 5 com o processo morto por sinal, e 28 na 26. Nenhum trabalho sobrevive: 3 voltas e 6 tarefas por caso, nas duas | Portão fechado responde `retry`; reaberto, a tarefa roda. Na `corrida`, um dos dois trabalhos some do `JobScheduler`, com o portão fechado ou aberto. **Sem trabalho nenhum, enfileirar outra tarefa não devolve o das antigas** (seção 8.2) | medido no emulador (API 36 e 26) |
| M10 | API 36 e 26, 1 por caso | Migrou por caminho absoluto sem tocar em `databases/`; migração que falha preserva a cópia | medido no emulador (API 36 e 26) |
| M11 | API 36, 79 aberturas; API 26, 20 | O Room abriu sempre, com contexto da aplicação nulo; o tempo está dentro do total da M4 | medido no emulador (API 36 e 26) |
| M12 | API 36 e 26, 1 toque em cada na etapa `aviso` repetida | A partida por alarme notifica e o toque abre a tela, em processo novo | medido no emulador (API 36 e 26) |
| S7 e S8 | API 36 e 26, 3 voltas por combinação | Com o portão fechado, a tela de parada e uma tela do Hilt com o Room montado não abriram banco nem criaram arquivo do app. Na 36, com as pastas limpas, nasceu só `files/profileInstalled`, de biblioteca | medido no emulador (API 36 e 26), com telas do app de medição; as do Meu Ponto são do PR 4 |
| S15, versão 99 | API 36 e 26, 3 voltas por caso | Com a opção de rebaixamento, o banco é esvaziado mesmo com o embrulho completo, e a conferência passa. Sem ela, a abertura falha e o arquivo fica intacto (seção 7.4) | medido no emulador (API 36 e 26) |

**P18, primeira medição (31/12/2026 e 01/01/2027, emulador, WorkManager 2.11.1).** Critério de parada atingido nas duas APIs. Seção "P18" do
`RESULTADOS.md`, na branch `chore/c122-medicoes` (#330).

| Caso | API | Política | n | Resultado |
| --- | --- | --- | --- | --- |
| 1, periódica sem trabalho, processo morto | 26 e 36 | `UPDATE` | 6 por API | Trabalho voltou e a tarefa rodou: 6 de 6 em cada |
| 2, avulsa sem trabalho, processo morto | 26 e 36 | `REPLACE` | 6 por API | 6 de 6 em cada |
| 3, controle, as duas tarefas | 26 e 36 | `KEEP` | 12 por API | 0 de 12 em cada |
| 4, em espera depois de `retry`, 4 partidas pela tela | 26 | `UPDATE` em toda partida | 10 | Começou 9 de 10. **Concluiu e ficou com trabalho para o período seguinte: 8 de 10** |
| 4, o mesmo | 36 | `UPDATE` em toda partida | 9 | Começou 9 de 9. **Concluiu e ficou com trabalho: 7 de 9** |
| 4, controle | 26 e 36 | Nenhum pedido depois do primeiro | 10 e 9 | 10 de 10 e 9 de 9 |
| 4, sadia, período de 120 s | 26 | `UPDATE` em toda partida | 8 períodos | Rodou 8 de 8. Prazo igual em 33 de 33 partidas. Atraso mediano de 5,8 s, contra 0,1 s do controle; causa não isolada |
| 5, partida pelo próprio trabalho, período de 120 s | 26 | `UPDATE` em toda partida | 32 períodos, 8 por ordem | Nenhuma perda. Não desfaz o caso 4 em espera: é uma corrida |
| 6, duas de prazos juntos, período de 120 s | 26 | `UPDATE` em toda partida | 8 períodos cada | Rodou 8 de 8 cada. 3 perdas, contando a primeira execução (2 sem ela); as 3 reparadas na partida seguinte |

- **As 4 perdas do caso 4 têm a mesma sequência no log:** o próprio trabalho da tarefa inicia o processo; o `UPDATE` dessa partida cancela a entrega; a
  execução é interrompida; o WorkManager cria outro trabalho e o apaga de 4 a 30 ms depois. Fim: `ENQUEUED`, sem trabalho. O prazo gravado não mudou em
  nenhuma partida pela tela.
- **Uma volta da API 36 ficou fora** do caso 4: em 90 s o sistema não soltou nem o trabalho do controle.
- **Não medido:** casos 4 sadio, 5 e 6 na API 36 (o sistema quase não soltou os trabalhos; no 6 há só 2 perdas na primeira execução, as 2 reparadas); o
  período real de 15 min; a frequência no app real; e se a perda do caso 4 é reparada na partida seguinte.
- **O que estes números não provam para a regra revista:** o `UPDATE` saía de `Application.onCreate`, não do `ON_START`; o controle do caso 4 não fazia
  nem `KEEP`; e os reparos do caso 6 vieram de partidas pela tela, com o `UPDATE` em `Application.onCreate`, e não no `ON_START`. Por isso a segunda medição.

**P18, segunda medição, "P18 revista" (01/01/2027, emulador, WorkManager 2.11.1, `lifecycle-process` 2.9.4).** Mede a regra da revisão 10: `KEEP` na partida e `UPDATE` em todo
`ON_START`, sem espera. **Houve perda na etapa (f), a instalação nova, nas duas APIs: critério de parada atingido.** Seção "P18 revista" do `tools/medicao-c122/RESULTADOS.md`, já na master.

| Etapa | n pedido | API 26 | API 36 |
| --- | --- | --- | --- |
| a, partida sem tela, regra da revisão 10 | 20 | Ficou boa 20 de 20, sem `UPDATE` na partida | 20 de 20, idem |
| a, controle com a regra antiga (`UPDATE` em toda partida) | — | Boa 3 de 20; 17 perdas | Boa 5 de 20; 14 perdas e 1 interrompida com trabalho |
| a, controle sem agendamento | — | 6 de 6 | 5 de 5 |
| b1, tela pedida entre 2 s antes do prazo e a entrega | 10 | 0 perdas em 10 | 0 em 10 |
| b2, tela pedida até 3 s depois de o processo nascer | 10 | 0 perdas em 25; 4 interrompidas com trabalho | 0 em 10; nenhuma interrompida. **Com empurrão** |
| c, trabalho sumido, com reparo | 6 | Voltou e ficou boa 6 de 6 | 9 de 9 |
| c, controle só com `KEEP` | 6 | 0 de 6 | 0 de 8 |
| d, perdas de (f) | 5, somadas às produzidas | Reparadas 3 de 3 | 2 de 2, 1 **com empurrão** |
| d, perdas produzidas pelo roteiro | idem | 6 de 6 | 6 de 6, **com empurrão** |
| e, `UPDATE` ao abrir, girar, sair e voltar, voltar com estado salvo | 10 | 1, 0, 1 e 1, prazo igual, 10 de 10 | 10 de 10 |
| f, instalação nova: boa de primeira | 10 | 1 de 10 | 5 de 13 |
| f, interrompida, com trabalho | 10 | 6 de 10 | 6 de 13 |
| **f, perda** | 10 | **3 de 10** | **2 de 13** |

- **As 5 perdas de (f) foram reparadas na abertura seguinte**, sempre aberta **antes** do prazo da tarefa.
- **Um desfecho que a tabela da 15.1 não previa: "interrompida, com trabalho".** O `UPDATE` corta a primeira execução, ela não é contada, mas a tarefa continua agendada. Somando as
  perdas, a primeira execução não foi contada em 9 de 10 voltas na API 26 e em 8 de 13 na 36. Depois, sem abrir o app, as interrompidas concluíram em 6 de 6 na 26 e em 5 de 6 na 36; na outra,
  o sistema não soltou o trabalho em 300 s e a conclusão não foi observada.
- **As 13 voltas da API 36** são as 10 pedidas e mais 3, sem motivo registrado. Nas 10 primeiras: 3 boas, 5 interrompidas com trabalho e 2 perdas.
- **Causa, lida no log de 1 das 5 perdas** (volta 5 da API 26): o `KEEP` inicia a tarefa, o `UPDATE` da primeira abertura a cancela e cria outro trabalho, a entrega é interrompida, e o
  WorkManager agenda de novo e apaga em seguida. As outras 4 não foram lidas linha a linha. Só com `KEEP`, nenhuma primeira execução foi interrompida (117 preparos na 26 e 90 na 36).
- **Zero perdas em (b) não quer dizer que não aconteça:** na maior parte das voltas a tela chegou longe do instante crítico. A (f) é a mesma corrida, sempre no instante crítico.
- **O empurrão na API 36.** Além do ajuste da primeira medição, um roteiro (`empurrar_api36.sh`) trocou um limite do `JobScheduler` a cada 2 s, para ele reavaliar a fila. Dependem dele (b2) inteira, a
  (d) produzida, o reparo de uma das duas perdas de (f) e a conclusão das interrompidas de (f) a partir da volta 3. Estava ligado também nas primeiras execuções de (f) da volta 4 em diante, e não se mediu se muda o
  desfecho. Que ele só faz o sistema reavaliar a fila, sem forçar trabalho, é inferência. O dono aceitou essas células com a ressalva (P18, seção 2): são medidas **"com empurrão"**, não medidas sem ajuste.
- **S24 confirmada na amostra:** 0 `ON_START` em 98 processos iniciados pelo trabalho na API 26 e em 76 na 36; `ON_START` em 410 de 410 e 393 de 393 processos com tela; girar não repete.
- **Não medido:** reabrir depois de uma perda com o prazo já vencido; o app real, com as cinco periódicas juntas; o `REPLACE` das filas avulsas na partida iniciada por elas; os backups e a
  consulta de chamados (P19); partida por alarme, receptor, mensagem ou widget; e a regra da revisão 11, com a espera. O prazo já vencido e a espera foram medidos depois, na medição curta, abaixo.

**P18, medição curta (01/01/2027, emulador, APIs 26 e 36).** Mede a regra da revisão 11: `KEEP` na partida e `UPDATE` só no primeiro `ON_START` do processo, 10 s depois. **Critério de parada não
atingido em nenhuma das duas APIs:** (f), (b), (e), (g) e (h) chegaram ao n, todas em "Passa se". Seção "P18, medição curta" do `tools/medicao-c122/RESULTADOS.md`, na master pelo PR #340.

| Etapa | n pedido | API 26 | API 36 |
| --- | --- | --- | --- |
| **f, instalação nova, com a espera** | 20 | Boa 20 de 20; **0 perdas**, 0 interrompidas | 20 de 20; **0 perdas**, 0 interrompidas |
| f, controle sem espera | 20 | 1 boa, 11 interrompidas com trabalho, **8 perdas** | 5 boas, 6 interrompidas com trabalho, **9 perdas** |
| **b1, tela até 2 s antes do prazo** | 10 | Boa 10 de 10 contadas (15 feitas); **0 perdas** nas 15 | 12 de 12 contadas (20 feitas); **0 perdas** nas 20 |
| **b2, tela até 3 s depois de o processo nascer** | 10 | Boa 10 de 10; **0 perdas** | 10 de 10; **0 perdas**. **Com empurrão, a volta inteira** |
| b, controle sem agendamento | por volta | Rodou 5 de 5 | 6 de 6, os 2 de b2 **com empurrão** |
| e, `UPDATE` ao abrir, girar, sair e voltar, voltar com estado salvo | 10 | 1, 0, 0 e 1, prazo igual, 10 de 10 | 10 de 10 |
| g, prazo já vencido, com reparo | 10 | Boa 10 de 10 | 10 de 10 |
| g, controle só com `KEEP` | 10 | Voltou ou rodou 0 de 11 | 0 de 10 |
| h, espera cortada, com reparo | 3 | Boa 6 de 6 | 3 de 3, a conclusão **com empurrão** |
| h, controle só com `KEEP` | 3 | Voltou ou rodou 0 de 5 | 0 de 3 |
| d, perda seguida de nova abertura | todas | Sem caso | Sem caso |
| i, colisão provocada, fora do critério | 20 | 20 voltas contadas, todas boas. **Colisão não reproduzida** | 20 voltas contadas, todas boas. **Colisão não reproduzida** |

- **A bancada reproduz a perda:** o controle de (f), sem espera, perdeu 8 de 20 na API 26 e 9 de 20 na 36. As perdas e as interrompidas do controle não foram reabertas nem acompanhadas.
- **S26 confirmada só nessa amostra:** nas 40 voltas de (f) com a regra nova, a primeira execução terminou antes do pedido. A tarefa é vazia e há uma só por cópia.
- **As voltas de b1 fora da conta** (5 na API 26 e 8 na 36) têm a entrega a mais de 4 s do `ON_START`: o prazo venceu com a tela já aberta, o sistema não entregou o trabalho nos segundos seguintes, e quem executou a tarefa foi o próprio `UPDATE`. Todas ficaram boas.

**Limites, com o mesmo peso do resultado:**

- **(i) não reproduziu a colisão em 40 tentativas.** Em nenhuma o pedido pegou uma execução em andamento, que é a sequência das perdas antigas. Em 17 o próprio `UPDATE` executou a tarefa já vencida, em 21 ele saiu antes do
  prazo e, em 2, a execução já tinha terminado. Por isso a falta de perdas em (i) **não mede a colisão**: a frequência de perda dela segue **não medida**.
- **A (b2) da API 36 não tem nenhuma volta contada sem empurrão.** A P21 permite, e fica anotado. Sem ele, na tentativa anterior, os trabalhos saíram sozinhos, mas depois do tempo limite do roteiro.
- **(d) não teve caso:** nenhuma perda apareceu com a regra nova. O reparo foi medido em (g) e (h), com perda produzida pelo roteiro.
- **Não medido:** o app real, com as cinco periódicas juntas, trabalho de verdade e partida mais lenta; tarefa que depende de rede; processo congelado durante a espera; partida por alarme, receptor, mensagem ou
  widget; aparelho físico.
- **Zero em 20 não prova que a perda é impossível.** Os dois emuladores rodaram juntos no mesmo computador.

**P18, conferência do PR 3 no app real (01/01/2027).** É outra coisa que a medição curta: aqui é o Meu Ponto, com as cinco periódicas de verdade juntas, e não uma tarefa vazia. APK do commit
`1be7a909`, anterior à mudança do relógio (P37). Coletas do emulador só locais, em `.superpowers/coleta-c122-pr3-emulador-2027-01-01/`.

| Emulador, instalação nova | API 26 | API 36 |
| --- | --- | --- |
| Voltas com trabalho nas cinco periódicas aos 30 s | 5 de 5 | 5 de 5 |
| **Antes do reparo**, aos ~4 s: voltas em que faltava trabalho em alguma periódica `ENQUEUED` | **4 de 5**, uma ou duas periódicas | **1 de 4** voltas legíveis, três periódicas |
| Mais 5 voltas, com retrato logo antes do reparo | Faltava nas 5; aos ~25 s, 5 de 5 com as cinco | Não feitas |
| Da tela (`Displayed`) à rajada do reparo | 8,5 a 9,3 s | 8,1 a 9,4 s |

- **Uma vez por processo:** a `generation` do WorkManager vai de 0 para 1; sair e voltar não repete; um processo novo leva a 2. Nenhum `FATAL EXCEPTION`.
- `Displayed` vem depois do `ON_START`, de onde a espera de 10 s é contada.
- **Faltaram** `trash_cleanup_worker`, `widget_update_periodic` e, na API 36, `sincronizar_mensagens_notificacao`. **Não foi observado se voltariam sem o reparo.**
- **Levado ao dono em 01/01/2027 (P40):** "Não conta; seguir".

**Aparelho do dono**, instalação por cima, com backup antes e restauração com hashes iguais depois: o app abriu normal, com o portão aberto; as cinco periódicas ficaram `ENQUEUED`, com
`generation` 1 e um trabalho no sistema cada; sair e voltar no mesmo processo não repetiu o reparo; nenhuma queda. **Não testados no aparelho**, em acompanhamento desde 01/01/2027: widget,
lembrete com o app fechado, reinício e relógio.

**Limites:** são 5 voltas por API (10 na 26) e uma instalação no aparelho. A execução de tarefa que depende de rede, processo congelado durante a espera e colisão no fim dela continuam não medidos.

### 15.3 O que os resultados acionam

**Tempo da troca no aparelho (M4): uma volta passou de 5 s até a tela, e o dono decidiu seguir (P17).**

| Troca fria, aparelho, API 37 | Por dentro (troca, abertura e conferência) | Até a tela (`am start -W`) |
| --- | --- | --- |
| Caminho normal, sem migração na abertura | 1.004 e 610 ms | 1.810 e 1.107 ms |
| Com migração na abertura | 1.816 e 4.283 ms | 2.497 e **5.099 ms** |

- **São duas medidas.** O tempo interno é o da aplicação: ficou na faixa "de 2 a 5 s". O tempo até a tela soma a partida do processo e a
  primeira tela: **passou dos 5 s** numa das duas voltas com migração. Por isso o número foi levado ao dono.
- **O que o dono decidiu (P17):** aceitar e começar o PR 1. O caminho normal ficou abaixo de 2 s nas duas medidas. O caso lento só existe com
  o app atualizado durante uma Parada. O risco fica para o teste com lembrete real do PR 5.
- **É "pior visto", não limite.** São 2 voltas por caso, e a causa não foi isolada: migração de 105.000 linhas (3.379 ms) com o aparelho
  ligado havia 66 s.
- **Quente**, o pior foi 598 ms, com migração, e 212 ms sem.

**No emulador, a M4 ficou na faixa "de 2 a 5 s".** Na API 36, 8 das 39 voltas frias passaram de 2 s, com pior caso de 4.944 ms de
tempo interno. Na API 26, nenhuma das 10 frias passou de 2 s.

- **O pior caso não se repetiu.** Na série fria extra da 36, o pior foi 1.551 ms sem migração e 2.490 ms com. Os 4.944 ms continuam
  sendo o pior já visto e não são descartados.
- **Não é a migração que explica o pior caso.** Das cinco primeiras acima de 2 s, a de 4.944 ms e outras duas não migraram nada. As
  três da série extra migraram.
- **Onde o tempo foi nas cinco primeiras.** Em três, a primeira conferência das pastas levou 1,3 a 1,9 s para listar 2.000
  arquivos (numa delas a migração levou mais 1,5 s). Nas outras duas pesou o Room: 787 ms no `quick_check` da volta de 2.013 ms, e
  2.123 ms na de 3.294 ms. Renomear ficou em até 0,16 s.
- **A causa não foi isolada.** O computador estava sobrecarregado (suposição). Reiniciar o emulador também não esvazia o cache do
  computador: não é disco frio de verdade.
- **O número que decide é o do aparelho (P14).** Está na tabela acima.
- **A tela de abertura só cobre a partida que nasce de uma tela.** Numa partida por lembrete ou tarefa, 2 a 5 s não aparecem
  para a pessoa, e o risco de encerramento pelo sistema não foi medido (S13, R10): é o teste com lembrete real do PR 5.

**O fechamento do banco não limpa os auxiliares em todo aparelho.** Na API 37 sobraram `-wal` de 0 byte e `-shm`. O passo 7 do preparo já os
confere e remove (seção 6), e a conferência os aceita (seção 7.4). Nada muda no desenho; entra um teste no PR 2.

**Tarefas sem trabalho no sistema (M9 e P18).** Enfileirar outra tarefa não as resgata. O plano esperava o contrário. O dono decidiu reparar em toda
partida (31/12/2026); a primeira medição mostrou que isso derruba a tarefa que iniciou o processo, e ele trocou para "reparar só quando a pessoa
abre o app" (01/01/2027), que a revisão 10 aplicou a cada vez que o app vem para a frente. A segunda mostrou que isso derruba a primeira execução na instalação nova, e ele trocou para uma vez por processo, com um
pequeno atraso (01/01/2027, à tarde, seção 8.6). A medição curta não atingiu o critério de parada, e o dono decidiu começar o PR 3 (01/01/2027). A colisão no fim da espera ficou não reproduzida, com a frequência de perda não medida (seção 15.2).

**O caso com migração é mais lento que o caminho normal.** No app de medição, a volta "v1" põe em `pronto/` um banco da versão
anterior e o migra na abertura. No desenho, a migração roda no preparo (P3) e `pronto/` só é aceito na versão do app: a abertura
normal é a volta "v2". O caso "v1" só corresponde ao app atualizado durante uma Parada (seção 12).

**Abertura que falha custa pelo menos mais 0,5 s.** O `FrameworkSQLiteOpenHelper` espera 500 ms e tenta de novo depois de
**qualquer** falha ao abrir (bytecode de `sqlite-framework` 2.5.0; S15 mediu de 502 a 518 ms). Uma migração que falha também
roda duas vezes. Isso não entra na conta da M4, que mede o caminho que dá certo, e a soma não foi medida. O caso esperado é
a partida que começa em `conferindo/`, sem a troca: logo depois da troca, o banco acabou de passar pelo hash.

**Reinício por alarme (M5): descartado.** Nenhuma volta reabriu o app e a causa não é conhecida. A seção 9 não usa alarme.

## 16. Suposições não verificadas

| # | Suposição | Como verificar |
| --- | --- | --- |
| S1 | `no_backup/`, `files/` e `databases/` aceitam renomeação atômica entre si | M2 |
| S2 | Sincronizar pasta é aceito no Android | M1 |
| S3 | `cache/` pode recusar renomeação para `files/` em Android recente | Não é usada; M2 pode registrar |
| S4 | `attachBaseContext` roda antes dos provedores em todas as versões a partir da API 26 (lido só no SDK 36) | M6 no aparelho e no emulador API 26 |
| S5 | A lista de provedores e componentes do manifesto de debug vale para release | Ler o manifesto mesclado de release no PR 0 |
| S6 | Room 2.7.0 abre e migra por caminho absoluto, da API 26 à 36, com o banco oficial aberto | M10; teste JVM no PR 2; aparelho no PR 5 |
| S7 | `Application.onCreate` pode retornar antes de `super.onCreate()` | M9; Robolectric no PR 3 |
| S8 | Injetar `MainActivity`, `WidgetConfigActivity` e `BloqueioActivity` sem `Application.onCreate` funciona, não cria arquivo nem abre o banco | Robolectric no PR 4 |
| S9 | O WorkManager aceita a fábrica conforme o portão, inclusive para tarefas de biblioteca, e não tira tarefas do banco dele. O trabalho do sistema pode sumir, e enfileirar outra tarefa não o devolve (seção 8.2) | M9; a fábrica é testada direto no PR 3 (o projeto não tem `work-testing`) |
| S10 | `ZipInputStream` não percebe corte entre entradas | Primeiro teste do PR 2 |
| S11 | `exit(0)` sempre encerra o processo | M5 |
| S12 | O processo quase nunca nasce antes do desbloqueio | **Continua suposição.** No emulador, API 36, não nasceu, com os limites da seção 7.1 (P39, R14). Log no aparelho; o caso é tratado mesmo assim |
| S13 | Aplicação e conferência de até 5 s não causam ANR em partida por receptor. **Continua suposição**: emulador e aparelho só mediram o tempo, e no aparelho uma volta com migração chegou a 5.099 ms até a tela (P17). Até a revisão 3 o texto dizia 2 s; no emulador, a troca fria passou disso | M4 e M11; um lembrete real no PR 5 |
| S14 | O Room abre em `attachBaseContext`, com `getApplicationContext()` nulo | M11 (no bytecode do construtor do banco não há uso; a abertura completa não foi lida) |
| S15 | A abertura conservadora da seção 7.4, com o embrulho **e sem a opção de rebaixamento**, basta para o Room não apagar nem esvaziar banco danificado ou de versão maior | Medido no emulador com o embrulho completo, 20 casos, API 36 e 26, inclusive dano que só o `quick_check` percebe e `onCreate` que lança. Versão 99: 3 voltas por caso, nas duas; o embrulho sozinho não basta. Os testes do PR 1 repetem no código do app |
| S16 | *Retirada na revisão 3: era da volta* | — |
| S17 | Notificar antes de `super.onCreate()`, com o app fechado, funciona da API 26 à 36 | M12 |
| S18 | Com o portão fechado, só bibliotecas gravam em `files/datastore`, e em nenhuma das outras três pastas | M7; os testes das entradas no PR 3 |
| S19 | No preparo, `databases/meuponto.db` sempre existe, inclusive no primeiro uso (lido, não executado). Se não existir, a restauração é recusada | Robolectric no PR 2; primeiro uso real no PR 5 |
| S20 | Repetir as ações da lista não muda dados nem dispara mais que um backup a mais (lido no código) | Teste no PR 4 |
| S21 | O que o desenho espera de "o sistema respeita a gravação forçada" (seção 4), escrito por extenso: sincronização **aceita** grava o conteúdo atual da pasta, inclusive uma renomeação cuja sincronização anterior foi recusada; e a renomeação entre duas pastas, numa queda de energia, volta inteira ou não volta | Não é suposição à parte: é a própria confiança do modelo de falhas. Não dá para provar em aparelho. O sistema que não a cumpre é o R2 |
| S22 | Enfileirar com `UPDATE` (periódica) ou `REPLACE` (avulsa) recria o trabalho de uma tarefa perdida | **Confirmada na amostra:** 6 de 6 por política e por API, com o pedido em `Application.onCreate` (seção 15.2). Pelo `ON_START`, também: 6 de 6 (API 26) e 9 de 9 (API 36). No app real, depois do reparo as cinco periódicas tinham trabalho, 5 de 5 voltas por API (seção 15.2), sem controle que mostrasse se voltariam sozinhas. Para as filas avulsas, segue suposição (conferência do PR 4) |
| S23 | `UPDATE` em toda partida não adia nem impede uma periódica, inclusive quando o processo nasce pelo trabalho dela | **Refutada na segunda parte:** na partida pelo próprio trabalho, a tarefa em espera se perdeu em 2 de 10 (API 26) e 2 de 9 (API 36). A regra mudou por isso (P18). Que o prazo não muda se confirmou no que foi medido. Sem `UPDATE` na partida sem tela, com o `KEEP` de hoje, essa perda não apareceu em 20 de 20 por API (segunda medição, etapa a) |
| S24 | O `ON_START` do `ProcessLifecycleOwner` nunca sai em partida sem tela, sai quando a tela abre, inclusive com estado salvo, e não repete na rotação. Lido no bytecode de `lifecycle-process` 2.9.4 | **Confirmada na amostra** do app de medição, com partida sem tela só pelo trabalho (seção 15.2). No app real, o reparo saiu uma vez por processo e não repetiu ao sair e voltar (seção 15.2). Partida por alarme, receptor, mensagem ou widget: testes do PR 3 |
| S25 | Uma perda causada pela própria abertura é reparada na primeira abertura do processo seguinte | **Confirmada na amostra só com a tela reaberta antes do prazo:** 5 de 5 perdas de (f) e 12 de 12 produzidas, parte com empurrão na API 36. Com o prazo já vencido, confirmado na amostra só para perda produzida pelo roteiro: 10 de 10 por API (medição curta, etapa g). A perda por colisão no fim da espera não apareceu, e o reparo dela não foi medido (etapas i e d) |
| S26 | Uma espera de 10 s entre a primeira tela do processo e o `UPDATE` basta para a primeira execução da tarefa recém-agendada terminar sem ser interrompida | **Confirmada só na amostra** da medição curta, etapa f: 20 de 20 por API, nenhuma interrompida, com a tarefa vazia e única por cópia (seção 15.2). Não cobre a entrega que cai perto do fim da espera: colisão não reproduzida na etapa i. O valor é proposta: a base é a tarefa vazia do app de medição, que terminou em até 714 ms depois do pedido. Com as tarefas reais, a conferência do PR 3 viu as cinco com trabalho depois do reparo, 5 de 5 voltas por API (seção 15.2); não mediu quando a primeira execução de cada uma termina |
| S27 | O extra do `Intent` posto por "Tentar de novo" chega à T1 depois de o processo ser encerrado, passando pela `MainActivity` (P26, seção 9) | **Confirmada** no emulador, API 36, em 02/01/2027: o PID muda e a frase volta. Giro e recentes na seção 9 |
| S28 | A frase da nova tentativa é anunciada pelo leitor de tela mesmo nascendo com a T1 (seção 14) | **Confirmada** no emulador, API 36, em 02/01/2027: o TalkBack lê a frase depois do título |

**Depois das medições** (emuladores API 36 e 26; no aparelho, API 37, só M1 a M4):

- Não foram derrubadas em nenhuma das duas APIs do emulador: S1, S2, S6 e S14. S1 e S2 também não, no aparelho. A S3 não se manifestou.
- S4: não derrubada em nenhuma das duas, com os provedores das bibliotecas observados direto. As versões do meio não foram medidas.
- S7: `onCreate` voltou antes de `super` sem queda, nas duas. S8: as telas do app de medição não criaram arquivo do app nem abriram banco, nas
  duas; as três telas reais são do PR 4.
- S9: parcial. Faltam tarefa de biblioteca e o descarte do geofence. O caso em que nenhum trabalho sobrevive foi medido, e as tarefas
  não voltam (seção 8.2). S11: só na API 36. S22: confirmada na amostra. S23: refutada na partida pelo próprio trabalho. S24: confirmada na amostra.
  S25: confirmada na amostra; com o prazo já vencido, só para perda produzida pelo roteiro. S26: confirmada só na amostra, com a tarefa vazia.
- S15 e S17: não derrubadas em nenhuma das duas.
- S5, S10, S13, S18, S19 e S20 continuam como estavam. A S12 continua suposição, depois da tentativa no emulador (P39). A S21 não é medível.

## 17. Testes

**JVM e Robolectric, com arquivos reais**

- Banco: `meuponto.db` em N, L e A (8 combinações) × cada subconjunto de auxiliares em L e em A. As linhas válidas são
  escritas à mão, não derivadas do código; **todas as outras** são Parada com o disco idêntico, por hash.
- Pastas: `novo/` (sim, não) × oficial (ausente, confere, não confere) × `antigo/` (sim, não), para cada pasta, com a linha
  "recriada" só em `datastore`. Item trocado com o anterior por trocar: Parada.
- Decisão pelo nome: as 32 combinações dos cinco nomes, nome desconhecido, e `antigo/` com conteúdo onde não pode.
- Erro inesperado antes de identificar o estado (P41): sem a pasta de trabalho, o app abre e o erro fica no log, sem a mensagem dele; uma falha ao registrar não muda a decisão. Pasta
  vazia ou com pacote: Parada. Consulta ou montagem do caminho que falha: Parada, com as duas causas no detalhe. Um **arquivo comum no lugar do pai** da pasta, caso em que o sistema não
  confirma nem que ela existe nem que não existe: Parada. Este último separa "comprovadamente ausente" de "não existe".
- Queda simulada **antes e depois de cada operação de arquivo**, no preparo, na aplicação, na conferência e na limpeza,
  seguida de nova abertura. O resultado é o estado antigo inteiro ou o novo inteiro, por hash.
- Recusa injetada em cada operação, inclusive em cada sincronização: falha explícita; depois, sem a recusa, a abertura
  seguinte conclui. Conclui também se o disco voltar ao estado de antes da renomeação não confirmada (tabela da 7.3). Com `datastore` recriada entre as duas, também conclui, e a recriada está em `antigo/`.
- Queda dupla: cair, retomar e cair de novo em cada ponto.
- Conferência: banco danificado, inclusive com dano que só o `quick_check` percebe, sem versão, ausente, de versão maior,
  migração que lança, disco cheio, `OutOfMemoryError`. Em todos: Parada na mesma partida, portão fechado, **nenhum arquivo
  apagado ou criado vazio**, `antigo/` inteira. Repetir a partida dá o mesmo resultado.
- Os quatro bancos errados da seção 7.4: cada um é barrado no passo que a tabela aponta.
- Pacote: cortado em cada fronteira, manifesto errado, caminho com `..`, versão maior, versão antiga, banco solto.
- Origem: arquivo que não é ZIP nem banco, arquivo vazio e arquivo menor que o cabeçalho são recusados sem criar `preparando/` e sem
  apagar uma sobra. `.db` solto é reconhecido pelo conteúdo, com qualquer nome.
- `preparando/` com `pacote.lista` completa, com todas as ações, e as migrações de dados já feitas: depois da partida, nenhuma
  ação rodou, o banco oficial é byte a byte o mesmo e o `scheduleNow` rodou (seção 7.6). O "Entendi" apaga `preparando/`, mesmo
  com a lista presente.
- `datastore` recriada com zero, uma e várias já guardadas, em cada linha da tabela da seção 7.3.
- Preparo: `-wal` de 0 byte e `-shm` que sobram depois de fechar são removidos, e `pronto/` passa na conferência. `-wal` com dados é falha.
- Banco de versão 99 pela abertura conservadora, montada com a função comum real: a abertura falha e as linhas e o arquivo continuam os mesmos.
  Controle: com a opção de rebaixamento, o mesmo banco é esvaziado.
- Parada resolvida: a partida seguinte passa pelo passo 4 da seção 7.6, com o `scheduleNow` e as duas filas avulsas em `REPLACE`. Partida que termina em
  Parada não enfileira nada.
- Reparo (P18): partida sem tela não enfileira nenhuma das cinco com `UPDATE`, só com `KEEP`; a primeira tela do processo as enfileira com `UPDATE`, uma vez, e só depois da
  espera; recriar a tela, ou sair e voltar com o processo vivo, não repete; processo novo com estado salvo repara; portão fechado, não; exclusão de conta que começa durante a espera,
  não. Sem `restauracao_local/`, as duas filas continuam em `KEEP`. Que o trabalho volte ao `JobScheduler` é matéria da medição da seção 15.1, não de teste JVM.
- Partida pelo WorkManager com `pronto/` e com `aplicando/` impossível de concluir: ler a configuração não lança; a tarefa
  comum pede nova tentativa; a de geofence é descartada; com o portão aberto, a `HiltWorkerFactory` é usada.
- Portão: nenhuma entrada da tabela 8.3 abre banco ou cria arquivo em `files/` com o portão fechado.
- Exclusão de conta com `preparando/` e com `aplicado/` presentes.
- T1: a frase da nova tentativa só aparece com o extra e o portão fechado; só "Tentar de novo" o põe. O texto é o mesmo nos oito motivos.
- Diagnóstico: o destinatário está em `EXTRA_EMAIL` e não no texto, que não traz nome de arquivo, emprego nem conta.
- T2 e T3: sem data; "Concluindo…" do toque até fechar, um toque só; fecha mesmo com passo ou limpeza que falhou.
- T2 e T3: cada aviso mostra o título e o texto dele, iguais aos da seção 14, e nenhum do outro, antes e depois do toque.
- Partida: com o portão aberto, `MeuPontoApplication.onCreate` inicia a conclusão (7.6) uma vez, mesmo sem tela; com o portão fechado, nenhuma.
- `MainActivity` composta: sem aviso não há diálogo; com aviso ele aparece, e o "Entendi" chega à conclusão. O estado salvo só é ignorado enquanto a T2 espera.
  Com aviso, a navegação recebe `dialogoDaActivityAberto` verdadeiro, para não abrir outro diálogo junto; sem aviso nem outra pergunta, falso.
- A conclusão é uma instância só no processo: a partida inicia a mesma que a `MainActivity` observa. Sem isso o aviso nunca apareceria.
- Lista ilegível em `aplicado/` (P42), em duas partidas seguidas: nenhuma ação roda, a lista e a pasta ficam, e a T2 volta.
- Queda no meio do apagar do "Entendi", com `aplicado/` e com `preparando/`: a partida seguinte abre, avisa de novo e termina de apagar.
- T5: cada entrada fica indisponível só com a outra restauração em andamento, com a explicação à vista; o andamento pela lista aparece e some na falha.
- T6: os textos dos três lugares com `.db` solto; com ZIP, os de hoje. Falha do preparo sem prefixo; na nuvem, mensagens iguais às de hoje.
- Capturas Roborazzi de T1, T2, T3, T5 e T6: claro, escuro e 360dp com fonte 2,0×, com o fim do texto da T6 alcançável ao rolar.
  A T1 também com a frase da nova tentativa; a 2,0×, uma captura ao abrir e outra rolada, que mostra o cartão inteiro (P36).

**Só o aparelho ou o emulador prova**

- As medições M1 a M12.
- Restauração completa real, com `adb shell am force-stop` durante o preparo e durante a aplicação.
- Partida por lembrete com `pronto/` no disco.
- T1 a 360dp com fonte 2,0×, TalkBack (com a frase da nova tentativa, S28), o extra depois do reinício (S27), notificação, widget e relógio com o app parado.

Queda de energia não é testada em aparelho; fica coberta pela ordem das operações, M1 e R2.

## 18. Critérios de aceite

1. Em nenhum ponto de queda ou recusa simulada o app abre com estado misto ou banco vazio.
2. Falha antes de `pronto/`, inclusive de migração: o app continua em uso, sem reiniciar, com os hashes do banco e das
   pastas iguais.
3. Depois de `pronto/`, o app conclui sozinho e avisa, mesmo que a primeira partida seja em segundo plano.
4. "Restaurado" nunca aparece, e `antigo/` nunca é apagada, sem o banco novo ter aberto e passado na seção 7.4.
5. Com aplicação parada, nada é apagado e todas as entradas das tabelas 8.2 a 8.4 se comportam como descrito.
6. Toda combinação fora das tabelas fechadas da seção 7.3 termina em Parada, com o disco idêntico ao de antes.
7. Uma partida iniciada pelo WorkManager com o portão fechado não derruba o processo.
8. Excluir a conta não deixa `no_backup/restauracao_local/`.
9. `SubstituicaoSeguraBancoTest` passa sem edição e `SubstituicaoSeguraBanco.kt` não muda.
10. Suíte completa com 0 falhas; teste no aparelho com backup antes, restauração depois e hashes conferidos.
11. Revisão adversária do Codex, com a seção 4 em mãos, sem achado alto dentro do modelo.
12. Integridade, separada pela origem (seção 6.3). **ZIP:** pacote cortado, incompleto ou com conteúdo alterado nunca chega a `pronto/`;
    nome de entrada alterado é resíduo (R13). **`.db` solto:** banco danificado, de versão maior ou de esquema errado nunca chega a
    `pronto/`; que ele esteja completo não é prometido, e a confirmação avisa antes (P15), também no primeiro uso (P16).
13. Arquivo que não é ZIP nem banco é recusado sem criar `preparando/`.
14. Com `preparando/`, nada da `pacote.lista` é lido nem executado, e o app abre com os dados de antes (seção 7.6).
15. A primeira abertura de tela de cada processo, com o portão aberto, refaz o agendamento das cinco periódicas permanentes, uma vez e depois da espera. Voltar ao app
    com o processo vivo não o refaz, nem uma partida sem tela (P18). Uma Parada resolvida em segundo plano não as repara: elas esperam essa abertura. As duas filas avulsas só são
    trocadas na partida que encontrou `restauracao_local/` (passo 4 da seção 7.6); Parada resolvida sem essa pasta não as repara. O alcance é o da seção 8.6, e o
    que fica de fora está no R12. Durante a Parada nada é prometido sobre tarefas.
16. Condição **cumprida em 01/01/2027**: a medição curta da P18 (seção 15.1) passou nas APIs 36 e 26, com os resultados e os limites escritos na seção 15.2. As duas
    medições anteriores tinham sido feitas e não passaram. O PR 3 pode começar. A conferência do PR 3 no app real foi feita em 01/01/2027, com os limites da seção 15.2.
17. As telas mostram os textos finais da seção 14, cabem em 360dp com fonte 2,0× (rolando quando preciso; na T1, a rolagem do aviso de não desinstalar só é aceita no caso da P36) e a restauração da nuvem mantém as mensagens de hoje.

## 19. Perguntas em aberto para o dono

P1 a P12 foram respondidas em 30/12/2026 e P13 a P18 em 31/12/2026; a P18 foi revista duas vezes em 01/01/2027, e as P19 a P22 foram respondidas nesse dia (seção 2).
As P23 a P35, dos mockups, também, à tarde, e a P36, à noite. As P37 a P41, da revisão e da conferência do PR 3, são de 01/01/2027. A P42, da revisão do PR 4, é de 02/01/2027.
**Não há pergunta esperando resposta nesta spec.** Seguem **sem decisão** a correção preventiva do R14 (o dono pediu para reproduzir antes de decidir, P39, e o caso não foi reproduzido) e o R15, a pasta de trabalho vazia, pendência a rever no PR 5, quando será levada ao dono como pergunta. Também os R16 a R20, da revisão do PR 4, do mesmo modo.

**P19, fechada em 01/01/2027.** Os quatro backups automáticos e a consulta de chamados passam ao mesmo reparo, em PR próprio, fora da C-122: é a **C-137** do
plano de correções. Nesta frente nada muda neles. A troca de "qualquer partida repara um backup perdido" por "espera a pessoa abrir uma tela" será decidida no planejamento da C-137.

**Validação técnica que bloqueava o PR 3, feita em 01/01/2027:** a medição curta da P18 não atingiu o critério de parada (seção 15.2). O resultado de (i) foi levado ao dono antes do PR 3, e ele
decidiu que o PR 3 começa.

**P20 a P22, fechadas em 01/01/2027, à tarde.**

| # | Pergunta | Decisão do dono |
| --- | --- | --- |
| P20 | Na instalação nova, a execução **interrompida com trabalho** é aceitável? Na segunda medição, 11 de 12 concluíram depois sem abrir o app; na outra, a conclusão não foi observada | **Aceitável, só registrar.** A medição conta quantas foram e segue; só perda de trabalho para o PR 3. Vale em todas as etapas e no app real (confirmado por ele no mesmo dia) |
| P21 | O empurrão na API 36 vale também na medição curta? | **Pode ser usado, anotando onde foi usado** (células "com empurrão") |
| P22 | Medir também a entrega que cai perto do fim da espera, cerca de 10 s depois da abertura? | **Medir de propósito, separada do critério de parada.** A perda nessa colisão provocada fica registrada como resíduo conhecido, não para o PR 3 sozinha, e o número volta ao dono. **Resultado, 01/01/2027:** levado a ele; o PR 3 começa, e a colisão fica registrada como não reproduzida, frequência de perda não medida |

**P36, fechada em 01/01/2027, à noite.**

| # | Pergunta | Decisão do dono |
| --- | --- | --- |
| P36 | Na T1, depois de tentar de novo e falhar, com fonte 2,0×, a frase "Tentamos agora e ainda não deu certo." empurra o cartão, e só a primeira linha de "Não desinstale o app nem limpe os dados dele." aparece sem rolar. Aceitar? | **"Aceitar que role".** Mantém uma tela só; a exceção para fonte 2,0× fica registrada na seção 14 |

**P37 a P41, respondidas em 01/01/2027, na revisão e na conferência do PR 3.**

| # | Pergunta | Decisão do dono |
| --- | --- | --- |
| P37 | Com o portão fechado, o relógio recebe só o aviso de "abra o app" e preenche saldo do dia, banco e horas trabalhadas com zeros. O que mandar? | **"Telefone manda traços nesses campos".** |
| P37, segunda pergunta | Na implementação, viu-se que o relógio pinta de vermelho saldo que começa com "-", e que não há cor neutra sem mexer no `:wear`. O que fazer? | **"Mandar "--:--" agora e corrigir a cor depois".** Feito no PR 3; a cor é a C-152 (seção 8.3) |
| P38 | O portão pode fechar sem restauração em dois ramos da partida, e a tela de parada e o reinício só chegam no PR 4. O que fazer com a publicação? | **"Mesclar o PR 3 e não publicar até o PR 4".** Nenhuma versão vai para a loja a partir da master entre os dois (seção 8.3) |
| P39 | Se o processo nascer antes do primeiro desbloqueio, os lembretes podem não ser rearmados. O que fazer? | **"Reproduzir no emulador antes de decidir".** Resultado: não reproduzido (seção 7.1). Fica o R14, sem mudança de código |
| P40 | No app real, instalação nova, faltava trabalho em periódicas `ENQUEUED` **antes** do reparo; depois da espera, as cinco tinham trabalho em 5 de 5 voltas, nas duas APIs. Essa falta conta como perda? Limites: não foi observado se voltariam sem o reparo, e as execuções interrompidas com trabalho não foram contadas | **"Não conta; seguir".** |
| P41 | Num erro inesperado na partida, o código fecha o portão mesmo para quem nunca restaurou; a seção 7.1 diz que sem estado ativo o app abre. O que fazer? | **"Seguir a spec: sem pasta, o app abre".** Feito no PR 3, sem estado nem arquivo novo; a regra está na seção 7.1 |

**P42, respondida em 02/01/2027, na revisão do PR 4.**

| # | Pergunta | Decisão do dono |
| --- | --- | --- |
| P42 | Se, depois de uma restauração já aplicada, a lista do pacote ficar ilegível (arquivo corrompido em `aplicado/`), o que o app deve fazer com o aviso "Backup restaurado"? | **"Manter como está (Recomendada)".** Segue a spec: a pasta `aplicado/` e a lista ficam, e `antigo/` sai no passo 1, como em toda restauração; o erro fica no log, as ações finais não rodam e o aviso volta a cada abertura até resolver pelo suporte (R20). Sem mudança de código |
| P42, confirmação | A primeira versão deste registro dizia "nada é apagado", e isso é falso: o estado anterior (`antigo/`) é apagado no passo 1. Sabendo disso, manter? | **"Manter e corrigir o texto (Recomendada)".** Em 02/01/2027. Só o texto mudou; sem mudança de código |

## 20. Registro de revisão

As tabelas da rodada 1 contam o que mudou **na revisão 2**. Parte daquilo saiu na revisão 3 (seção 21).

**Codex, revisão adversária, rodada 1 (30/12/2026): três apontamentos, todos aceitos.**

| # | Apontamento | O que mudou |
| --- | --- | --- |
| 1 | Partida pelo WorkManager com o portão fechado lê `workerFactory` antes da injeção e derruba o processo | Fábrica que decide ao criar cada tarefa e nunca lê o campo cedo; ordem nos dois casos; todos os componentes revistos (8.2 a 8.4); M9 |
| 2 | Queda entre os arquivos do banco caía na Parada para sempre | Banco como operação única em etapas, ordem justificada e queda por renomeação (7.3); pastas e `datastore` com o mesmo exame |
| 3 | O portão abria antes de o banco novo abrir | Estado `conferindo/`; portão e limpeza do antigo só depois da conferência (7.4) |

**Lacunas do mesmo tipo achadas na releitura**

| Lacuna | Onde foi fechada |
| --- | --- |
| Banco novo corrompido seria apagado pelo próprio Room; a segunda tentativa criaria um vazio e passaria. A medição mostrou que é já na primeira | 7.4, abertura conservadora |
| Queda repetida dentro da abertura nunca mostraria a tela de parada | Contador, retirado na revisão 3 (7.4, R10) |
| `GeofenceWorker` repetido depois da parada gravaria ponto com a hora errada | 8.2, P9 |
| `BloqueioActivity` pode ser recriada pelo sistema sem passar pela `MainActivity` | 8.3 |
| Ações repetidas a cada partida até o "Entendi", e aviso repetido se a limpeza caísse no meio | Marcadores, retirados na revisão 3 (7.6) |
| Migrações de dados podiam correr junto com a ação que as desmarca | 7.6 |
| O diálogo de conclusão mostraria a data do backup, que não era guardada em lugar nenhum | 6.2, `criadoEm` |
| Tela recriada com estado salvo de antes da restauração | 7.6 |
| A nuvem soltaria a trava com o banco já fechado | 10 |
| `getApplicationContext()` nulo em `attachBaseContext` | 7.1 |

**Codex, revisão adversária, rodada 2 (30/12/2026): três apontamentos, todos aceitos, todos em partes que a revisão 2
acrescentou.**

| # | Apontamento | Como foi resolvido |
| --- | --- | --- |
| A | O contador de quedas valia zero quando não gravava ou não era lido, e o app reiniciava sem chegar à tela | Contador eliminado; exceção vira Parada na mesma partida (7.4). O que sobra está em R10 |
| B | A limpeza de `descartado/` apagava o que estava em `deixado/` | As duas pastas saíram. A recriação de `datastore` também acontece na ida, depois de uma Parada: a pasta vai para `antigo/`, que só é apagada em `aplicado/` (7.3) |
| C | A volta deduzia de quem era cada cópia pela presença em três lugares | A volta saiu (P2). Na ida, tabelas fechadas tiradas da sequência; todo o resto é Parada (7.3) |

A releitura da ida pelo critério do C mudou mais três pontos: a coexistência de dois nomes apagava "sobras" e agora é Parada;
o caso "não havia banco antigo" saiu, porque o preparo exige o banco; e as células "tanto faz" foram abertas.

**Codex, revisão adversária, rodada 3 (30/12/2026): nenhum apontamento nas tabelas fechadas nem nos cortes.**

| Gravidade | Apontamento | Como foi resolvido |
| --- | --- | --- |
| Alta | Falha ao sincronizar depois de renomear era só registrada, mas a recusa do sistema está dentro do modelo | É Parada, e a sincronização é refeita no começo de cada partida (7.3). No preparo, 6. A M1 mostrou que o sistema aceita o pedido |
| Média | P11 e P12 estavam em aberto | Decididas pelo dono (seção 2) |

**Codex, revisão adversária, rodada 4 (31/12/2026): não aprovou. Quatro apontamentos.**

| Gravidade | Apontamento | Como foi resolvido |
| --- | --- | --- |
| Alta | Recuperar depois de uma sincronização recusada depende da S21, não verificada | **Aceito em parte.** A S21 não é suposição à parte: é a confiança que o modelo já dá ao sistema (seção 4). A seção 7.3 mostra que perder a última renomeação sempre cai num estado previsto. O sistema que aceita e não grava é resíduo (R2) |
| Alta | P13 sem decisão | Decidida pelo dono (seção 2) |
| Alta | O limite de 5 s e a condição do PR 1 estavam mais fortes que a evidência | **Aceito.** O emulador é evidência preliminar. M1, M2 e M4 no aparelho vêm antes do PR 1 (P14) |
| Média | A barreira contra banco danificado não cobria os casos que faltavam | **Aceito e medido**, 20 casos nas duas APIs (7.4, S15) |

**Codex, revisão adversária, rodada 5 (31/12/2026): não aprovou. Um apontamento alto e dois médios.**

| Gravidade | Apontamento | Como foi resolvido |
| --- | --- | --- |
| Alta | O `scheduleNow` só roda com o portão aberto: numa Parada em que nenhum trabalho sobrevive, as tarefas ficam paradas | **Fato aceito, mecanismo novo recusado.** É consequência da Parada, que o dono aceitou (R5). A spec deixa de sugerir recuperação automática (7.6, 8, 8.2, R12). Na conferência, duas saídas da Parada podiam pular o passo 4 e foram fechadas sem estado novo: a pasta vazia e o "Entendi" antes de enfileirar (7.6) |
| Média | `datastore-recriada-<n>` não tinha regra para mais de uma | **Aceito.** Zero, uma ou várias são estados previstos, com tabela própria; elas não entram na decisão (7.3) |
| Média | Origem que não é ZIP sem contrato, e `.db` solto aceito sem separar a garantia | **Aceito.** Recusa antes de criar `preparando/`; garantia separada pela origem; aviso na confirmação, por decisão do dono (P15, 6.3, 18) |

**Codex, revisão adversária, rodada 6 (31/12/2026): não aprovou. Um apontamento alto.**

| Gravidade | Apontamento | Como foi resolvido |
| --- | --- | --- |
| Alta | Com `preparando/`, a seção 7.6 não dizia que ações e migrações são proibidas; uma `pacote.lista` completa podia ser executada sobre o estado antigo | **Aceito, com uma precisão.** Bifurcação normativa por estado, com teste (7.6, 17, 18). A precisão: `executarMigracoesPendentes()` não é proibida com `preparando/`, porque toda partida do app já a executa, com ou sem restauração. Proibir mudaria o uso normal. O que é da restauração, esperar as ações e desmarcar recálculos, só existe com `aplicado/`. O diálogo e os textos já distinguiam concluída de não concluída (14) e não mudaram |

**Medição da P18 (01/01/2027): critério de parada atingido.** Não é rodada do Codex. A regra da revisão 9, reparar em toda partida, perdeu a tarefa que
iniciou o processo. O dono trocou a regra (P18, seção 2), e a seção 28 diz o que mudou.

**Segunda medição da P18 (01/01/2027): critério de parada atingido na instalação nova.** Também não é rodada do Codex. O dono trocou a regra de novo, e a seção 29 diz o que mudou.

**Medição curta da P18 (01/01/2027): critério de parada não atingido.** Também não é rodada do Codex. A regra não mudou, o dono decidiu começar o PR 3, e a seção 31 diz o que foi registrado.

**Revisão do código do PR 3 (01/01/2027): duas, feitas pelo Sonnet**, porque o Codex está no limite de uso. O que delas mudou esta spec ou foi levado ao dono:

| Apontamento | Como foi resolvido |
| --- | --- |
| O relógio mostra zeros com o portão fechado | P37: `--:--` no PR 3; a cor fica para a C-152 (8.3) |
| O portão pode fechar sem restauração, e a tela de parada só chega no PR 4 | P38: nada é publicado entre os dois PRs (8.3). Depois, P41: o erro inesperado sem a pasta de trabalho deixou de fechar o portão (7.1) |
| Processo nascido antes do desbloqueio pode deixar os lembretes sem rearmar | P39: não reproduzido no emulador; R14, sem mudança de código (7.1, 13) |

**Nota de 01/01/2027, rodada 3 da revisão do código do PR 3.** São ajustes de revisão, sem decisão nova do dono, e a spec continua na revisão 15:

| Apontamento | Como foi resolvido |
| --- | --- |
| O app abria apesar do erro inesperado sem deixar registro dele | O erro vai para o log do sistema; se a consulta da pasta também falhar, o detalhe da Parada traz as duas causas (7.1) |
| Nenhum teste separava "comprovadamente ausente" de "não existe" | Teste com um arquivo comum no lugar do pai da pasta (17) |
| O caminho da pasta de trabalho era montado em três lugares | Uma função só, que apenas monta o caminho; sem mudança de comportamento |
| Pasta de trabalho vazia, sobra de um preparo, faz um erro passageiro virar Parada | R15, a rever no PR 5; sem mudança de comportamento (13) |

**Revisão do código do PR 4, rodada 1 (02/01/2027): duas, comum e adversária, feitas por subagentes Sonnet**, porque o Codex está no limite de uso. Nenhum comportamento mudou:

| Apontamento | Como foi resolvido |
| --- | --- |
| Os testes não pegavam aviso trocado, ausente, nem a conclusão que não é chamada na partida | Testes novos (17) |
| Lista ilegível em `aplicado/`: o aviso volta sempre | P42: fica como está (7.6) |
| O texto dizia que o estado salvo é ignorado na partida inteira | Texto ajustado ao código (7.6) |
| `Error` num passo, foto em duplicata, falha permanente e preparo novo sobre ação pendente | R16 a R19, a rever no PR 5 (13) |
| **Importante, da adversária:** faltavam as provas no emulador que o próprio plano exige | **Feitas em 02/01/2027**, emulador API 36, APK do `04f36a89`; lista e limites abaixo |
| Reinício sem guarda em `AguardandoDesbloqueio` | **Descartado:** caso quase inalcançável; o processo nascido antes do desbloqueio não foi reproduzido (P39, R14) |
| As capturas Roborazzi não são verificação: `verifyRoborazziDebug` já acusa diferenças na `master` | **Descartado neste PR:** é a C-114, anterior a ele |
| Erros de `lintDebug` | **Descartado neste PR:** anteriores ao PR 4 |

**Provas no emulador (02/01/2027, API 36, APK do `04f36a89`):**

| O que | Resultado |
| --- | --- |
| T1 e notificação | Aparecem; a T1 cancela a notificação |
| "Enviar diagnóstico" | Abre o compartilhar, sem dado pessoal no texto |
| "Tentar de novo" (S27), giro e recentes | O PID muda e a frase volta; giro e recentes na seção 9 |
| TalkBack (S28) | Lê a frase depois do título |
| Parada resolvida | Com a pasta de trabalho vazia e com ela ausente, o app abre |
| T3 | Voltar e toque fora não fecham; cabe a 360dp com fonte 2,0× |
| T2 | Com um pacote montado à mão. Prova a aplicação e a T2, **não o preparo**, que não tem quem o chame até o PR 5 |
| Troca das duas filas com a partida iniciada pela própria fila | Passou, **numa volta só** |

**Não cobertos no emulador:** "Concluindo…" não apareceu na gravação, e só há a captura do teste de tela; uso normal, com giro e bloqueio, fica para o aparelho; tema escuro; T1 e T2 com fonte 2,0×.

**Observações do emulador aceitas sem mudança:** a margem lateral de T2 e T3 é de cerca de 46dp com fonte normal, contra cerca de 21dp no mockup, porque as duas usam o `ThemedAlertDialog`
padrão do app, e mudá-la seria ajuste de componente compartilhado; a linha `etapa:` do diagnóstico tem texto técnico, porque é para o suporte.

**Revisão do código do PR 4, rodada 2 (02/01/2027), por subagente Sonnet.** Sem bloqueante, um importante. Nenhum comportamento mudou:

| Apontamento | Como foi resolvido |
| --- | --- |
| **Importante:** o registro da P42 dizia "nada é apagado", e `antigo/` é apagada no passo 1 | Texto corrigido e confirmado pelo dono (7.6, 19) |
| R19 incompleto | A ação também se perde com o preparo que dá certo e é recusado ou não concluído; custo de recusar o preparo (13) |
| "Até resolver pelo suporte" sem caminho na T2 | R20, a rever no PR 5 (13) |
| Nenhum teste percebia a conclusão deixar de ser uma instância só | Teste novo (17) |
| O teste da `MainActivity` aceitava qualquer valor em `dialogoDaActivityAberto` | O teste confere o valor, com e sem aviso (17) |

## 21. O que a revisão 3 cortou e por quê

| Contagem | Antes (revisão 2) | Depois |
| --- | --- | --- |
| Estados (nomes da pasta de trabalho) | 7 | **5** |
| Pastas de conteúdo dentro do estado | 3 (`novo/`, `antigo/`, `deixado/`) | **2**, e uma exceção dentro de `antigo/`: `datastore-recriada-<n>` |
| Arquivos de controle | 6 | **1** (`pacote.lista`) |
| Combinações do disco que levam a mover ou criar algo | 15 (8 na ida, 7 na volta) | **7** (3 do banco, 4 das pastas). Seis são passos da sequência; a sétima, `datastore` recriada, é a única inferência que sobrou |
| PRs de código | 6 | **5** |
| Ações da tela de parada | 3 | **2** |

| Saiu | Por quê |
| --- | --- |
| Voltar ao estado antigo, `voltando/`, seção 7.7, confirmação do voltar, PR próprio | Decisão do dono (P2): reintroduzia a dedução do passado |
| `descartado/` | Pacote recusado e preparo interrompido são a mesma coisa: nada oficial tocado, pacote não aprovado. `preparando/` já diz isso |
| `deixado/` | A necessidade continua, só para `datastore`. O conteúdo vai para `antigo/`, que já tem a regra de quando pode ser apagada |
| `partidas_sem_fim`, seção 7.8 | Nenhuma promessa dependia dele (7.4) |
| `acoes_feitas` | A própria lista diz se há ação pendente (7.6) |
| `aviso_visto` | Evitava só um aviso repetido depois de queda na limpeza |
| `aviso_parada` | Limitava só a repetição da notificação |
| `aplicacao.log` | Nenhuma decisão o lia; o diagnóstico usa o motivo em memória e o que está no disco |
| Banco antigo ausente | O preparo exige o banco |
| Migração do pacote em `pronto/` depois de atualizar o app | Recusar antes da troca é mais seguro e segue a P3 (P11) |

## 22. O que a revisão 4 mudou

Não entrou estado, pasta, contador nem arquivo de controle.

| Mudança | Onde | Origem |
| --- | --- | --- |
| Sincronização recusada depois de renomear é Parada, e é refeita antes de seguir | 4, 5, 6, 7.2, 7.3, 7.4, 7.6, 8, R2, S21 | Codex, rodada 3 |
| P11 e P12 viraram decisão. A conferência de `pronto/` compara também o `app` da lista | 2, 7.2, 8.5, 12 | Dono |
| Resultados no emulador e o que eles acionam | 15.2, 15.3, 16 | Medições |
| O banco danificado vira vazio na mesma abertura, não na seguinte. O embrulho também recusa `allowDataLossOnRecovery` | 7.4 | S15 e leitura do bytecode |
| O destino é conferido antes de cada renomeação, e pasta vazia conta como existente. Nenhuma etapa contava com a recusa do sistema: as tabelas já exigiam destino livre | 7.3 | M3 |
| Reinício por alarme descartado | 9, 15.3 | M5 |
| Perguntas P13 e P14, respondidas depois (seção 2) | 19 | Regra de sincronização e M4 |

## 23. O que a revisão 5 mudou

Não entrou estado, pasta, contador nem arquivo de controle.

| Mudança | Onde | Origem |
| --- | --- | --- |
| O que o modelo garante depois de uma sincronização recusada, e a conferência de que "uma renomeação a menos" é sempre estado previsto | 4, 7.3, R2, S21 | Codex, rodada 4 |
| O preparo sincroniza antes de apagar uma sobra. Sem isso, uma queda de energia podia trazer `conferindo/` de volta com `antigo/` pela metade, contra a regra da seção 5. Lista já apagada e exclusão de conta foram conferidas e não pedem mudança | 5, 7.6, 10 | Conferência das tabelas |
| P13 e P14 viraram decisão | 2, 7.2, 7.3, 15, 19 | Dono |
| Embrulho completo medido; o que barra cada um dos quatro bancos errados; arquivo que sobra de abertura que falhou | 6, 7.4, S15, R11 | Medições, parte 2 |
| Trabalho que some do `JobScheduler`: por que não afeta a restauração e o que traz as tarefas de volta. O passo 4 da 7.6 roda também com `preparando/` | 7.6, 8.2, R12, S9 | M9 `corrida` |
| Troca fria na API 26, série extra na 36, ordem dos provedores na 26 e etapa `aviso` nas duas | 15.2, 15.3, 16 | M4, M6, M12 |
| Banco de versão maior e app trocado por versão mais antiga; versão do Room em execução | 7.4, 12, R6 | Conferência do código |
| Mensagem própria para o aparelho que não confirma a gravação | 6, 14 | Coordenação |

## 24. O que a revisão 6 mudou

Não entrou estado, pasta de controle, contador nem arquivo de controle.

| Mudança | Onde | Origem |
| --- | --- | --- |
| Durante a Parada, backup automático, lembretes, avisos e sincronizações não rodam, e nada promete que voltem sozinhos | 7.6, 8, 8.2, R5, R12, 14 | Codex, rodada 5 |
| O passo 4 da 7.6 roda também com a pasta de trabalho vazia, e o "Entendi" espera por ele | 7.2, 7.6, 8 | Conferência do caminho de "Tentar de novo" |
| Zero, uma ou várias `datastore-recriada-<n>`: onde podem existir, próximo nome, queda e limpeza | 7.3 | Codex, rodada 5 |
| Contrato do arquivo que não é ZIP nem banco; garantia separada para ZIP e `.db` solto | 4, 6, 6.3, R11, 17, 18 | Codex, rodada 5 |
| P15 virou decisão; P16 aberta, respondida depois (seção 2) | 2, 14, 19 | Dono; leitura do primeiro uso no código |
| O rebaixamento destrutivo do banco ganhou correção própria, a C-134 | 12, R6 | Dono |

## 25. O que a revisão 7 mudou

Não entrou estado, pasta, contador nem arquivo de controle.

| Mudança | Onde | Origem |
| --- | --- | --- |
| Bifurcação por estado depois que o portão abre: com `preparando/`, a lista não é lida, nada da restauração roda e nada é apagado antes do "Entendi" | 5, 6.2, 7.2, 7.6, 12, 17, 18 | Codex, rodada 6 |
| Com `preparando/`, a lista presente não é ação pendente e não segura a limpeza; a data do backup só é lida com `aplicado/` | 7.6 | Procura de guardas implícitas |
| A `MainActivity` ignora o estado salvo também quando a partida **produziu** `aplicado/`, que é o caso comum | 7.6 | Idem |
| P16 virou decisão: confirmação no primeiro uso só para `.db` solto | 2, 6.3, 14, 18, 19 | Dono |
| O backup gerado sem os últimos registros ganhou correção própria, a C-135 | 6.3, R11 | Dono |

## 26. O que a revisão 8 mudou

Não entrou estado, pasta, contador nem arquivo de controle. As seções 20 a 25 são histórico: onde dizem que enfileirar traz as tarefas de
volta, vale o que está aqui.

| Mudança | Onde | Origem |
| --- | --- | --- |
| M1 a M4 no aparelho; a P14 está cumprida | 2, 15.1, 15.2, 15.3, 16 | Aparelho do dono, API 37 |
| P17: uma volta levou 5.099 ms até a tela, e o dono decidiu seguir | 2, 7.4, 15.1, 15.3, R10, S13 | Dono |
| O fechamento do banco pode deixar `-wal` vazio e `-shm`: o preparo não confia nele | 6, 7.4, 15.3, 17 | Aparelho do dono |
| Não usar a opção de rebaixamento virou regra normativa: o embrulho sozinho não barra versão maior | 7.4, S15, 17 | S15, versão 99 |
| A tela de parada não toca no disco, medido com telas do app de medição | 15.2, S8 | S7 e S8 |
| O `scheduleNow` não resgata as outras tarefas. Saiu tudo o que dizia ou sugeria isso | 7.6, 8, 8.2, 15, 17, 18, R12, S9 | M9 |
| Tarefas do app no WorkManager, saídas possíveis e a P18, aberta | 8.6, 19, S22 | M9 e leitura do código |

## 27. O que a revisão 9 mudou

Não entrou estado, pasta, contador nem arquivo de controle. Onde a seção 26 diz que a P18 está aberta, vale o que está aqui.

| Mudança | Onde | Origem |
| --- | --- | --- |
| P18 decidida: reparar em toda abertura. As cinco periódicas passam a `UPDATE`; as duas filas avulsas usam `REPLACE` no passo 4 da 7.6 | 2, 7.6, 8, 8.2, 8.6, 17, 18, 19, R12 | Dono, 31/12/2026 |
| O que é garantia e o que continua resíduo, por tarefa | 8.6, R12 | Decisão da P18 |
| Efeito do `UPDATE` repetido: o prazo não muda, e a partida pelo trabalho da própria tarefa vira requisito de teste | 8.6, 15.1, S23 | Leitura do bytecode de `work-runtime` 2.11.1 |
| Roteiro da medição em seis casos, com critério de parada | 15.1 | Decisão da P18 |
| Nome de entrada alterado no ZIP não é percebido: fica como resíduo, sem código | 6.3, 13 (R13), 18 | Revisão do PR 2 (#333), 31/12/2026 |

## 28. O que a revisão 10 mudou

*Histórico: a regra desta seção foi trocada na revisão 11 (seção 29).* Não entrou estado, pasta, contador nem arquivo de controle. Onde a seção 27 diz "em toda abertura" ou que as cinco periódicas passam a `UPDATE` no
agendamento da partida, vale o que está aqui.

| Mudança | Onde | Origem |
| --- | --- | --- |
| P18 revista: o reparo roda só quando uma tela do app abre. O agendamento da partida continua em `KEEP` | 2, 7.6, 8, 8.2, 8.6, 17, 18, R12 | Medição; dono, 01/01/2027 |
| O ponto do código: `ON_START` do `ProcessLifecycleOwner`, e por que não `MainActivity.onCreate` | 8.6, S24 | Leitura do código e de `lifecycle-process` 2.9.4 |
| Resultados da primeira medição, com o que não foi medido e o que não vale para a regra nova | 15.2, 15.3, S22, S23 | `RESULTADOS.md` |
| Roteiro da nova medição, em seis etapas, com critério de parada | 15.1, S25 | Condição do dono |
| Uma Parada resolvida em segundo plano deixa de reparar as periódicas | 7.6, 8, 18, R12 | Consequência da regra nova |
| Backups automáticos e consulta de chamados já têm hoje o padrão que perdeu: P19, aberta | 8.6, 19 | Conferência do código |

## 29. O que a revisão 11 mudou

Não entrou pasta, contador nem arquivo de controle, e nada novo vai ao disco. **Entraram duas coisas que a revisão 10 não tinha:** um campo booleano na memória do
processo e uma espera de 10 s. A seção 8.6 diz por que são o mínimo. Onde a seção 28 diz que o reparo roda quando uma tela abre, ou que a P19 está aberta, vale o que está aqui.

| Mudança | Onde | Origem |
| --- | --- | --- |
| P18 revista de novo: o reparo roda uma vez por processo, na primeira abertura de tela, com um pequeno atraso. Voltar ao app com o processo vivo não repete | 2, 7.6, 8, 8.2, 8.6, 17, 18, R12 | Segunda medição; dono, 01/01/2027 |
| O mecanismo mínimo, o valor da espera como suposição e as alternativas descartadas | 8.6, S26 | Proposta desta revisão; leitura do código, de `work-runtime` 2.11.1 e de `lifecycle` 2.9.4 |
| A guarda da exclusão de conta é lida depois da espera | 8.6, 17 | Consequência da espera |
| "A ordem entre `KEEP` e `UPDATE` não importa" foi desmentido pela medição | 8.6 | Etapa (f) |
| Resultados da segunda medição, com a perda em (f), o desfecho "interrompida, com trabalho", o que dependeu do empurrão e o que não foi medido | 15.2, 15.3, S22 a S25 | `RESULTADOS.md` |
| Empurrão da API 36 aceito, com a ressalva escrita | 2, 15.2 | Dono, 01/01/2027 |
| Roteiro da medição curta: instalação nova, entrega perto da abertura (b), uma vez por processo, prazo já vencido e espera cortada, com controles | 15.1 | Condição do dono; revisão do Sonnet |
| Colisão provocada no fim da espera, etapa (i), única exceção ao critério de parada | 2, 8.6, 15.1, R12 | P22, dono, 01/01/2027, à tarde |
| P19 fechada: backups automáticos e consulta de chamados vão para a C-137, em PR próprio | 2, 8.6, 19, R12 | Dono, 01/01/2027 |
| P20 a P22 fechadas: interrompida com trabalho só se registra, em todas as etapas e no app real; empurrão permitido e anotado; colisão medida à parte | 2, 15.1, 19 | Dono, 01/01/2027, à tarde |
| O número da etapa (i), ou a falta dele, vai ao dono antes do PR 3; perda de (i) fora da janela provocada conta como perda de (f) | 15.1 | Leitura desta spec |
| A troca que a C-137 traz para os backups fica para o planejamento dela | 2, 19 | Dono, 01/01/2027, à tarde |
| Correções de texto: a resposta do dono na revisão 10 foi "reparar só quando a pessoa abre o app"; o 5 de 5 do R12 é da instalação nova, sem espera; as 10 voltas de (b2) na API 36 foram com empurrão | 2, 8.6, 15.3, R12 | Revisão do Sonnet |

## 30. O que a revisão 12 mudou

**Não entrou estado de restauração, pasta, contador nem arquivo de controle, e nada novo vai ao disco.** Entraram três dados passageiros, que nenhuma decisão
da restauração lê: o extra do `Intent` que diz "esta abertura veio de Tentar de novo" (P26), o "Concluindo…" do botão (P35) e a data mostrada no andamento
pela lista (P31). O primeiro não cabe na memória porque o processo termina; sem ele só faltaria a frase. Os outros dois são estado de tela. A P18 não mudou.

| Mudança | Onde | Origem |
| --- | --- | --- |
| Mockups de T1 a T6 aprovados; textos finais no lugar da redação proposta | 14 | Dono, 01/01/2027, à tarde |
| P23 a P35 | 2 | Respostas do dono às 13 perguntas dos mockups |
| P15 e P16 ajustadas | 2, 6.3, 14 | P32 e P33 |
| A T1 avisa quando a nova tentativa falhou, e como ela sabe | 9, 14, 16 (S27, S28) | P26 |
| "Concluindo…" e quando ele acaba | 7.6, 14 | P35 |
| Notificação com a ação primeiro e ícone de hoje | 8.5, 14 | P28, P29 |
| `BigTextStyle` e descrição do canal na notificação | 8.5, 14 | Mockup aprovado |
| Prefixo "Erro na restauração: " da lista também sai | 14 | Leitura desta spec |
| Testes e critério das telas | 17, 18 | Consequência |

**As oito divergências do inventário dos mockups**

| # | Divergência | O que a spec passa a dizer |
| --- | --- | --- |
| 1 | A data do backup era pedida "quando a lista a tiver", e a lista nunca a tem | A T2 e a T3 não mostram a data (P23). A lista de backups continua mostrando a do arquivo, como hoje. `criadoEm` fica opcional no formato, porque o leitor já o aceita, e ninguém o grava (6.2, 7.6, 14) |
| 2 | Só com "uma frase a mais", o diálogo diria que o `.db` solto troca imagens e logos | O texto de "Importar" e da lista é corrigido para `.db` solto; com ZIP não muda (6.3, 14) |
| 3 | "O indicador de andamento de hoje" não existe na lista | A seção 9 diz onde ele existe, e a lista ganha o dela no PR 5 |
| 4 | "Sem componente novo", mas faltavam estados | Nenhum componente novo e quatro acréscimos declarados (14). A conferência achou dois além dos do inventário: `BotaoPrincipal` e `AvisoVerificando` |
| 5 | "O aparelho não confirmou a gravação…" parecia ser da tela parada | É do preparo, com o app aberto, e está na tabela dele. A T1 usa o texto geral também na P13 (14) |
| 6 | P17 citada como se fosse a confirmação da gravação | Não havia erro aqui: nesta spec e no plano, P17 é o tempo de abertura e P13, a recusa de gravação. A T1 cita a P13 |
| 7 | Não se dizia a quem vai o diagnóstico | Ao suporte, com o destinatário preenchido, a partir da constante que o app já tem (14) |
| 8 | T5 e T6 estão na mesma aprovação, mas são de outro PR | A seção 14 traz o PR de cada tela: T1 a T4 no 4, T5 e T6 no 5 |

## 31. O que a revisão 13 mudou

**Não entrou estado, pasta, contador, arquivo de controle nem mecanismo, e a regra da P18 não mudou.** Esta revisão só registra a medição curta e a decisão do dono. Onde a seção 29 trata o valor da
espera como suposição a medir, ou diz que o número da etapa (i) ainda vai ao dono, vale o que está aqui.

| Mudança | Onde | Origem |
| --- | --- | --- |
| Medição curta feita: critério de parada não atingido nas duas APIs, com os limites ao lado do resultado | 15.1, 15.2, 15.3, 18 | `RESULTADOS.md`, PR #340 |
| Espera de 10 s confirmada só na amostra, com a tarefa vazia e única por cópia | 8.6, S26 | Etapa (f) |
| Perda com o prazo já vencido reparada, só para perda produzida pelo roteiro | 8.6, S25, R12 | Etapa (g) |
| Colisão no fim da espera: não reproduzida, frequência de perda não medida | 2, 8.6, 15.2, 19, R12 | Etapa (i) |
| O PR 3 começa | 2, 15.1, 15.3, 18, 19 | Dono, 01/01/2027 |

## 32. O que a revisão 14 mudou

**Não entrou estado, pasta, contador, arquivo de controle nem mecanismo, nenhum texto de tela mudou e a P18 não foi tocada.** Esta revisão só registra uma decisão do dono sobre a T1.

| Mudança | Onde | Origem |
| --- | --- | --- |
| P36: na T1, depois de uma tentativa que falhou e com fonte 2,0×, o aviso de não desinstalar pode precisar de rolagem. Substitui, só nesse caso, a exigência de ficar visível sem rolar | 2, 14, 18, 19 | Dono, 01/01/2027, à noite |
| A pendência de mostrar o estado da nova tentativa antes do código do PR 4 está cumprida | 14 | Mockup visto pelo dono no mesmo dia |
| Captura da T1 com a frase, ao abrir e rolada | 17 | Consequência |

## 33. O que a revisão 15 mudou

**Não entrou estado, pasta, contador, arquivo de controle nem mecanismo, e a regra da P18 (seção 8.6) não mudou.** Esta revisão registra as respostas do dono às P37 a P41 e dois resultados de teste. Os
comportamentos novos são dois: o valor que o telefone manda ao relógio com o portão fechado, e o app que abre num erro inesperado sem a pasta de trabalho.

| Mudança | Onde | Origem |
| --- | --- | --- |
| P37: relógio recebe `--:--` nas horas trabalhadas e nos dois saldos; a cor vermelha fica até a C-152 | 2, 8.3, 19 | Dono, 01/01/2027; o motivo é leitura de código |
| P38: nenhuma versão vai para a loja entre o PR 3 e o PR 4 | 2, 8.3, 8.6, 19 | Dono, 01/01/2027; o motivo é leitura de código, não executado |
| P39: processo nascido antes do desbloqueio, não reproduzido; risco R14 | 2, 7.1, 13, 16 (S12), 19 | Pedido do dono, 01/01/2027; resultado do emulador |
| P40: a falta de trabalho antes do reparo não conta | 2, 15.2, 19 | Dono, 01/01/2027 |
| P41: erro inesperado com a pasta de trabalho comprovadamente ausente abre o app | 2, 7.1, 8.3, 19, 20 | Dono, 01/01/2027 |
| Conferência das cinco periódicas no app real, com os limites ao lado | 8.6, 15.2, 16 (S22, S24, S26), 18 | Emulador e aparelho, 01/01/2027 |
| Revisões do PR 3 feitas pelo Sonnet | 20 | Codex no limite de uso |

## 34. O que a revisão 16 mudou

**Não entrou estado, pasta, contador, arquivo de controle nem mecanismo, e nenhum comportamento mudou.** Esta revisão registra a resposta do dono à P42, as rodadas 1 e 2 da revisão do PR 4 e as provas no emulador.

| Mudança | Onde | Origem |
| --- | --- | --- |
| P42: lista ilegível em `aplicado/` fica como está; o texto diz que `antigo/` sai no passo 1 | 2, 7.6, 19 | Dono, 02/01/2027 |
| O estado salvo só é ignorado enquanto a T2 espera o "Entendi" | 7.6 | Ajuste de revisão: o texto passa a dizer o que o código faz |
| Um `Error` num passo é exceção à regra de o passo 4 rodar sempre | 7.6, 13 (R16) | Revisão do PR 4; leitura de código |
| R17 a R20, a rever no PR 5 | 13, 19 | Revisão do PR 4; leitura de código |
| S27, S28 e a suposição do giro e dos recentes resolvidas | 9, 14, 16 | Emulador, 02/01/2027 |
| Testes dos avisos, da partida, da `MainActivity`, da instância única da conclusão, da lista ilegível e da queda na limpeza | 17 | Revisão do PR 4 |
| Revisão do PR 4 feita por Sonnet | 20 | Codex no limite de uso |
