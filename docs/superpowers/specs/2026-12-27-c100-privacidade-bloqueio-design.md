# C-100 — Privacidade: bloqueio do app e visibilidade (desenho)

Data: 2026-12-27. Origem: correção C-100 do `plano-correcoes.md` (dono, 2026-12-26).
Estado: aguardando aprovação do dono. Lida por um revisor em 2026-12-27; ajustes incorporados.

## 1. Por que

A tela Privacidade tem três chaves (bloqueio por biometria, bloqueio automático, ocultar na tela de recentes) que
hoje **só gravam a preferência**: nada no app lê esses valores. O dono testou e viu que não funcionam. O app guarda
jornada, salário e banco de horas; quem liga a chave espera que o app fique fechado para outra pessoa com o
celular na mão.

## 2. O que entra

1. **Bloqueio por biometria** funcionando: com a chave ligada, o app pede digital, rosto ou a senha do aparelho
   para abrir.
2. **Bloqueio automático** funcionando, com a linha nova **"Bloquear depois de"** (Imediatamente, 1 minuto,
   5 minutos, 15 minutos; padrão 1 minuto).
3. **Visibilidade** em duas chaves separadas, desligadas de início: **"Ocultar na tela de recentes"** e
   **"Bloquear captura de tela"**.
4. **Quem já tinha ligado as chaves antigas** começa com tudo desligado e recebe um aviso uma única vez.

Telas aprovadas pelo dono em 2026-12-26: `docs/mockups/privacidade/bloqueio.html` (local): tela "MeuPonto
bloqueado" (normal, com erro e com a janela do Android por cima) e a tela Privacidade com as linhas novas.

## 3. O que não entra

- **Ocultar saldos** (olho na Home ou no widget): adiado pelo dono em 2026-12-27; os saldos seguem visíveis no
  app e no widget. Fica registrado como C-110.
- **Cifrar o banco de dados.** O bloqueio é uma porta na interface: impede abrir o app, não protege os arquivos
  contra quem tem acesso de depuração ou root ao aparelho. Não prometer mais que isso em nenhum texto.
- Conteúdo das notificações, o relógio (Wear) e o widget não mudam.
- Senha ou PIN próprios do app: usa-se só a credencial do aparelho.

## 4. Regras de comportamento

### 4.1 Ligar e desligar

- **Ligar "Bloqueio por biometria" exige uma confirmação bem-sucedida** (a janela do Android). Cancelou ou falhou:
  a chave continua desligada. Isso prova que o desbloqueio funciona naquele aparelho antes de trancar alguém.
- **Aparelho sem bloqueio de tela** (sem digital, rosto, PIN, padrão ou senha): a chave não liga e a descrição
  da linha explica o motivo ("Configure um bloqueio de tela no aparelho para usar").
- **Desligar** a chave também pede a confirmação (senão quem pegou o app aberto desligaria a proteção). Desligar a
  biometria desliga o bloqueio automático, como hoje.
- "Bloqueio automático" e "Bloquear depois de" só ficam habilitados com a biometria ligada. "Bloquear depois de"
  só fica habilitado com o bloqueio automático ligado.

### 4.2 Quando o app está bloqueado

| Situação | Bloqueio automático desligado | Bloqueio automático ligado |
| --- | --- | --- |
| App aberto do zero (processo novo) | Bloqueado | Bloqueado |
| Voltou do segundo plano antes do tempo | Aberto | Aberto |
| Voltou do segundo plano depois do tempo | Aberto | Bloqueado |
| "Imediatamente" | — | Bloqueado a cada volta |

- O tempo conta de quando o app inteiro sai da tela até voltar, com relógio monotônico
  (`SystemClock.elapsedRealtime`), que não muda se a pessoa mexer na hora do aparelho.
- "Sair da tela" é o app inteiro parar (`ON_STOP` do processo). Janelas que ficam por cima sem parar o app (a
  confirmação do Android, o pedido de permissão) não contam como saída.
- **Saídas provocadas pelo próprio app para buscar um resultado não bloqueiam na volta**: câmera, seletor de
  arquivo ou de foto, e o navegador do login da nuvem. Regra: só quando a `MainActivity` abre outra tela **esperando
  resultado** (ou no login da nuvem, marcado à parte), a volta em até 5 minutos não bloqueia, qualquer que seja o
  tempo escolhido. Passou de 5 minutos, vale a regra normal. Compartilhar, abrir um site ou os Ajustes **não** têm
  essa tolerância. (Decisão minha: sem isso, "Imediatamente" pediria a senha a cada foto de comprovante; a
  tolerância restrita evita que qualquer link vire um atalho para entrar sem senha.)
- **Uma vez bloqueado, fica bloqueado até a confirmação.** Sair e voltar da tela de bloqueio, ou abrir a
  configuração de widget, não renova o tempo nem abre o app.

### 4.3 A tela de bloqueio

- Mostra "MeuPonto bloqueado", o texto de orientação e o botão "Desbloquear". Ao aparecer, abre a janela do
  Android sozinha; se a pessoa cancelar ou falhar, fica na tela com "Não foi possível confirmar. Tente de novo." e
  o botão "Tentar de novo".
- Voltar (botão ou gesto) manda o app para o segundo plano; não fecha o bloqueio.
- Nada do app aparece por baixo: nem conteúdo, nem diálogos.
- **Lista de apps recentes (decisão do dono, 2026-12-27):** o Android tira a miniatura no instante em que o app
  sai, antes de o bloqueio entrar. Por isso, com a biometria ligada, o app esconde a miniatura sozinho no
  Android 13 ou mais novo (sem afetar prints); a chave "Ocultar na tela de recentes" aparece ligada e travada
  enquanto a biometria estiver ligada. No Android 12 ou anterior isso exigiria bloquear também os prints, então lá
  continua dependendo da chave, e a descrição da linha da biometria avisa
  ("Ligue também Ocultar na tela de recentes para esconder a miniatura").
- **Ordem na abertura do zero:** bloqueio primeiro; a abertura animada do app, os diálogos da `MainActivity` e do
  grafo (pergunta da abertura, registro rápido do widget, atualização e os demais de `RootNavGraph`) e o aviso das
  chaves antigas só começam depois de aberto. O aviso das chaves antigas é o último da fila.
- Sem piscar: na abertura do zero, o conteúdo só aparece depois de saber se há bloqueio. Enquanto a preferência
  não foi lida, o app fica na tela de abertura.

### 4.4 Entradas no app com ele bloqueado

| Entrada | Comportamento |
| --- | --- |
| Ícone do app | Tela de bloqueio; depois, o app onde estava |
| Widget: bater ponto sem abrir o app | Continua funcionando sem desbloquear (não passa pela interface) |
| Widget: precisa abrir o app (NSR ou foto obrigatórios, pergunta do registro rápido, editar ausência) | Tela de bloqueio; depois de confirmar, segue para o destino |
| Notificação que abre o app | Tela de bloqueio; depois, o app onde estava. (Hoje as notificações só abrem o app: os extras de destino são gravados e nunca lidos. Criar esse roteamento não faz parte da C-100.) |
| Retorno do login da nuvem (Drive, Dropbox, OneDrive) | O código é entregue ao app na hora, mesmo bloqueado; a volta do navegador é saída do próprio app e não bloqueia |
| Arquivo de resposta de chamado (abrir ou compartilhar com o app) | Tela de bloqueio; depois, o chamado |
| Configuração de widget (`WidgetConfigActivity`) | Sem bloqueio (não mostra dados de ponto); recebe as chaves de visibilidade |

### 4.5 Casos de borda

- **O aparelho deixou de ter bloqueio de tela depois de ligada a chave** (ou um backup local trouxe a chave ligada
  para um aparelho sem bloqueio): o app abre, desliga a chave e o bloqueio automático, e avisa uma vez
  ("O bloqueio do app foi desligado porque o aparelho está sem bloqueio de tela."). Motivo: sem credencial não há
  como confirmar, e trancar o dono fora dos próprios dados é pior. Remover o bloqueio de tela do aparelho já exige
  conhecer a credencial.
- **Excluir conta / limpar dados**: as chaves voltam ao padrão (desligadas), junto com as demais preferências.
- **Backup**: as preferências vão só no backup local (como hoje); as chaves novas entram na mesma lista
  (`DATASTORES_INCLUIDOS` já cobre o arquivo). A nuvem leva só o banco.

### 4.6 Visibilidade

- **Bloquear captura de tela**: liga `FLAG_SECURE` nas janelas do app. Prints e gravação saem pretos e o conteúdo
  some dos recentes.
- **Ocultar na tela de recentes**: no Android 13 ou mais novo usa `setRecentsScreenshotEnabled(false)` (API 33),
  que esconde só a miniatura dos recentes e deixa o print funcionando. No Android 12 ou anterior o sistema não
  separa as duas coisas: a chave liga `FLAG_SECURE`, e a descrição da linha avisa
  ("Neste aparelho também bloqueia capturas de tela").
- Valem para a `MainActivity`, a tela de bloqueio e a `WidgetConfigActivity`. Diálogos e folhas do Compose herdam
  a proteção da janela (política padrão `SecureFlagPolicy.Inherit`).
- Mudar a chave aplica na hora, sem reiniciar o app.

### 4.7 Quem já tinha as chaves ligadas

As três chaves antigas nunca tiveram efeito. Na versão nova:

- As chaves passam a ser gravadas com **nomes novos** no DataStore; os nomes antigos deixam de ser lidos e são
  apagados. Assim ninguém é trancado nem tem a tela escurecida de surpresa.
- Se alguma chave antiga estava ligada, o app mostra **uma vez**, depois de aberto, um diálogo padrão:
  título "Bloqueio do app agora funciona"; texto "As opções de Privacidade passaram a valer de verdade e começam
  desligadas. Ligue as que quiser."; botões "Abrir Privacidade" e "Agora não".
- `Usuario.biometriaHabilitada` (coluna antiga no Room, sem uso na interface) não é lida nem alterada: a fonte
  única é o DataStore. Sem migração de banco.

## 5. Tela Privacidade (como fica)

Grupo "Proteção do app":

1. Bloqueio por biometria — chave (ícone atual `Biometria`).
2. Bloqueio automático — chave (ícone atual `Privacidade`), desabilitada sem a biometria.
3. **Bloquear depois de** — linha com o valor à direita ("1 minuto"); tocar abre a escolha das quatro opções em
   lista de rádio (mesmo padrão de "Repetir" em Backup e Dados). Ícone: relógio/temporizador do `IconesApp`.

Grupo "Visibilidade":

4. Ocultar na tela de recentes — chave (ícone atual `Ocultar`).
5. **Bloquear captura de tela** — chave. Ícone: tela/captura cortada; se não houver no catálogo, acrescentar pelo
   gerador (`tools/gerar_icones.py`).

O resumo dos grupos fechados passa a refletir o estado real (ex.: "Biometria ligada · Bloqueia depois de 1 minuto").
Os dois ícones novos (linhas 3 e 5) são mostrados ao dono antes de entrar no código, junto com o antes × depois.

## 6. Como construir

### 6.1 Caminhos considerados

| Caminho | Como é | Prós | Contras |
| --- | --- | --- | --- |
| **A. Tela de bloqueio como Activity própria por cima (escolhido)** | Uma `BloqueioActivity` opaca abre sobre a `MainActivity` sempre que o estado é "bloqueado" | Cobre tudo o que a `MainActivity` mostra, inclusive diálogos e folhas (que são janelas separadas); a navegação e o estado da tela ficam intactos por baixo; a miniatura dos recentes é a do bloqueio | `MainActivity` é `singleTask`: um intent novo derruba a Activity de cima, então ela precisa reabrir o bloqueio ao voltar ao primeiro plano |
| B. Camada do Compose dentro da `MainActivity` | Um composable cobre o `RootNavGraph` | Menos peças | Diálogos e folhas já abertos ficam **por cima** da camada e vazam conteúdo; tirar o conteúdo da composição perde a navegação |
| C. Destino de navegação | Rota "bloqueio" no grafo | Usa o que existe | Mexe na pilha de navegação, conflita com os links diretos e com o voltar |

Escolha minha (o dono decide o comportamento, não a técnica): **A**, com um reforço: enquanto bloqueada, a
`MainActivity` **mantém o conteúdo na composição, mas não o desenha nem o expõe ao leitor de tela**, para não haver
um quadro visível entre voltar ao primeiro plano e a `BloqueioActivity` aparecer. Manter na composição é
obrigatório: os eventos de registrar ponto, editar ausência e login da nuvem são `SharedFlow` sem repetição,
coletados em composables (`RootNavGraph`, `BackupEfeitos`, `OnboardingScreen`); fora da composição eles se
perderiam e a navegação voltaria ao início.

### 6.2 Peças

- **Domínio (puro, com teste JVM):** `PoliticaDeBloqueio` decide `bloqueado`/`aberto` a partir de: biometria
  ligada, bloqueio automático ligado, tempo escolhido, instante em que o app saiu da tela, instante atual, se a
  saída foi do próprio app, e se já houve confirmação neste processo. O relógio é injetado.
- **Estado do processo:** `ControleDeBloqueio` (`@Singleton`), com `StateFlow<EstadoBloqueio>` (`Carregando`,
  `Aberto`, `Bloqueado`). Observa o primeiro e o segundo plano do app inteiro (`ProcessLifecycleOwner`; acrescentar
  `androidx.lifecycle:lifecycle-process`), para que a troca entre `MainActivity` e `BloqueioActivity` não conte
  como saída.
- **Preferências:** chaves novas no `PreferenciasRepository` (biometria, bloqueio automático, tempo, ocultar dos
  recentes, bloquear captura, "aviso das chaves antigas pendente"); remoção das antigas.
- **`BloqueioActivity`** (`FragmentActivity`, exigida pelo `BiometricPrompt`): tela do mockup; autenticadores
  `BIOMETRIC_WEAK | DEVICE_CREDENTIAL`, a única combinação com credencial do aparelho aceita em todas as versões a
  partir do `minSdk` 26 (a documentação diz que `DEVICE_CREDENTIAL` sozinho não vale antes da API 30 e
  `BIOMETRIC_STRONG | DEVICE_CREDENTIAL` não vale nas APIs 28 e 29).
- **`MainActivity`:** abre a `BloqueioActivity` ao voltar ao primeiro plano bloqueada; marca "saída esperando
  resultado" sobrescrevendo `startActivityForResult` (só com código de pedido válido, por onde passam os lançadores
  de câmera e seletores) e, à parte, na abertura do navegador do login da nuvem. A conferir no plano, no aparelho:
  pedido de permissão, cobrança e avaliação da Play (pelo que se sabe não param o app; se pararem, entram na
  marcação). A tela de abertura do sistema fica até o estado sair de `Carregando`.
- **Visibilidade:** um aplicador único das duas chaves, chamado pelas três Activities.
- **Privacidade:** ViewModel passa a pedir a confirmação para ligar/desligar e expõe "aparelho sem bloqueio".

### 6.3 Entrega em três PRs

1. **Visibilidade:** as duas chaves com efeito, chaves novas de visibilidade no DataStore, a antiga de ocultar
   apagada. As chaves antigas de biometria e bloqueio automático ficam como estão até o PR 2.
2. **Porta de bloqueio:** `PoliticaDeBloqueio`, `ControleDeBloqueio`, `BloqueioActivity`, chaves novas do bloqueio
   (gravadas só com confirmação), antigas apagadas, diálogo de aviso, aparelho sem bloqueio de tela, bloqueio na
   abertura do zero. "Bloqueio automático" fica desabilitado até o PR 3.
3. **Bloqueio automático:** tempo em segundo plano, "Bloquear depois de", saídas do próprio app.

Cada PR: testes JVM, capturas Roborazzi das telas mudadas (inclusive 360dp com fonte 2,0×), Codex em revisão normal
e adversária, teste no aparelho com backup antes e restauração depois.

## 7. Como saber que funcionou

- Testes JVM da `PoliticaDeBloqueio` cobrindo a tabela 4.2, a saída do próprio app e o limite de 5 minutos.
- Capturas da tela de bloqueio (normal, erro, fonte 2,0×) e da Privacidade (linhas novas, estados desabilitados).
- No aparelho: com "Bloquear captura de tela" ligada, `adb exec-out screencap` sai preto; com a biometria ligada
  (Android 13+), a miniatura dos recentes não mostra conteúdo; bater ponto pelo widget funciona com o app bloqueado.
- **O desbloqueio em si precisa do dono presente** (digital ou senha): o Claude não digita credenciais. Os passos
  que dependem disso ficam num roteiro curto para o dono.

## 8. Riscos

- **Trancar o dono fora do app.** Mitigação: ligar exige confirmação; aparelho sem credencial libera e desliga;
  a senha do aparelho sempre vale como alternativa à digital.
- **Bloqueio contornado por intent** (`singleTask` derruba a tela de bloqueio). Mitigação: a `MainActivity`
  reabre o bloqueio em todo retorno ao primeiro plano e não desenha conteúdo bloqueada; teste no aparelho pelo
  widget e por notificação.
- **Login da nuvem interrompido.** Mitigação: o código do login é processado mesmo com o app bloqueado e a volta do
  navegador não bloqueia; testar com o Google Drive.
- **Aparelhos de fabricantes diferentes** tratam o `BiometricPrompt` de formas variadas: validar no aparelho do
  dono e deixar registrado o que não foi coberto.
