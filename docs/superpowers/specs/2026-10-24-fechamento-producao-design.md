# MeuPonto — Fechamento para produção na Play Store (design)

Data: 2026-10-24. Escopo: `MeusPontos/MeuPonto` (app Android + módulo `:wear`). Fora de escopo: MeuPontoChamados-Backend/-Desktop e meuponto-splash, exceto onde o app depender deles.

## Intenção e porquê

Levar o MeuPonto do teste interno atual até a **produção na Play Store**, com um app que o dono (Thiago) descreve como **bonito, rápido, fácil de usar e moderno**. É um app do tipo *Operate*: legibilidade e velocidade pesam mais que expressão. Não há data-alvo; o que manda é a ordem de prioridade e os critérios de pronto.

## Decisões do dono (valem como dadas)

| Tema | Decisão |
| --- | --- |
| Escopo de design | **Todas as ~54 telas** redesenhadas antes da produção (ondas 1B, 1C, 3, 2, 4, 5; 0 e 1A já feitas). |
| Direção visual | **A, "claro e arejado"**: azul #3059E3, cartões grandes e arredondados, um botão de ação em destaque. Modo escuro como variante do mesmo sistema. |
| Painel de Embarque | Fica **só na Home**, como opção. Não é estendido às demais telas. |
| Funcionalidade | Entram **férias Fase 2 (valores)**, valor recebido por férias, leitura do PDF das férias, correção do crash do ResumoCard Expandido × Painel de Embarque e da reimportação do Ponto Fácil que apaga férias. |
| Cobrança | **Ativa no lançamento**, por **assinatura** com dois produtos já no código: `meuponto_premium_monthly` e `meuponto_premium_yearly`. |
| Gratuito × Premium | **Gratuito:** tema claro e escuro, **um único emprego**, registrar ponto, histórico de pontos e todas as ausências **exceto férias**. **Premium:** férias (inclusive Fase 2, valores e documentos) e **todo o resto** (relatórios, gráficos, horas extras, saldo, backup em nuvem, ciclos, auditoria, calculadora, etc.). Preços ainda não definidos. |
| Ajustes ao roteiro | Aprovados os quatro: `quieter` na 1B; Ciclos, Auditoria, Pendências e Calculadora na Onda 3; Sobre, Ajuda e Atualização na Onda 4; Assinatura como parte do caminho crítico da cobrança. |
| Wear OS | **Entra no lançamento**; validado **só em emulador** (sem relógio físico). |
| Play Console | Teste interno ativo; conta **pessoal**; teste fechado (12 testadores, 14 dias seguidos) **ainda não feito**; o dono tem **menos de 12 testadores**. |
| Prazo | Sem data. Prioridade por ordem e critérios de pronto; único prazo rígido é a janela de 14 dias do teste fechado. |

Ordem das ondas de design dada pelo dono (a 1C vem logo depois da 1B por ser o gesto mais usado; a 3 vem antes da 2 por ser mais visível e menor).

## Metas, não-metas e anti-metas

**Metas**
- App publicado em produção, com todas as telas no sistema de design novo.
- Camada `presentation` modernizada e refatorada em todas as telas, seguindo o mesmo padrão de fluxo (ver "Padrão de tela e refatoração estrutural").
- Dados do usuário nunca perdidos nem corrompidos (migrações, backup, reimportação).
- Abertura do app e registro de ponto rápidos, com meta medida (ver critérios de pronto).
- Textos, estados vazios e de erro revisados em pt-BR.
- Ficha da Play Store completa e verdadeira.

**Não-metas**
- Novos idiomas (o app é só pt-BR).
- Redesenho de Backend, Desktop de chamados e splash remoto.
- Novos recursos além dos listados (férias Fase 2 e itens de bug/valor/PDF).
- Estender o Painel de Embarque às demais telas.

**Anti-metas (um lançamento é falha mesmo se "funcionar" quando…)**
1. Perde ou corrompe dados do ponto (bloqueio absoluto).
2. Mistura telas novas e antigas (visual inconsistente).
3. Fica lento ou trava na abertura ou no registro.
4. Mostra texto confuso, erro técnico ou tela vazia sem orientação.

## Estado atual (levantado em 2026-10-24)

- `versionName 1.2.38`, `versionCode 38`, `minSdk 26`, `targetSdk 36`; release assinado e com minificação ligada.
- Banco Room na versão **76**; `master` do MeuPonto sem PRs abertos (conferir com `git fetch` + `gh pr list` antes de agir).
- Catraca `tools/check_tokens.sh` está verde (ela barra *novos* literais; a dívida existente, citada como ~271 cores e raios em 48 arquivos, precisa de reconferência e é meta de zerar).
- Dependências já presentes: Firebase Crashlytics, Analytics, Auth, Messaging, Remote Config; Play Billing; backup em Drive/Dropbox/OneDrive; câmera/OCR.
- Sem perfil de linha de base (baseline profile) no `app/src/main`.
- `:wear` tem 5 arquivos (MainActivity, tile, tema, listener de dados, constantes de sincronização).
- `politica-de-privacidade.md` tem data de **11/05/2026**; precisa ser reconferida contra Crashlytics, Analytics, Auth, push, Billing e nuvem.
- Ondas 0 e 1A concluídas; férias já usam o novo design. `docs/PLANEJAMENTO.md` lista 1B, 1C, 2, 3, 4 e 5 como "a especificar".
- `PRODUCT.md` ainda cita paleta verde, 71 migrações e 59 telas (desatualizado).

## Estrutura do plano em fases

Fase 0 e Fase 1 abrem o caminho crítico; o teste fechado roda em paralelo às Fases 2 a 4.

### Fase 0 — Fundação de documentos e componentes
- `impeccable document` para regerar `DESIGN.md` a partir do código entregue (direção A confirmada).
- `impeccable init` para atualizar `PRODUCT.md` (paleta, nº de migrações, nº de telas).
- `impeccable extract` para promover padrões repetidos da Home e das férias a `presentation/components`.
- Reconferir o placar da catraca de tokens e registrar a linha de base.

### Fase 1 — Caminho crítico externo (começa já, roda em paralelo)
- **Recrutar testadores**: meta 12 com folga (alvo 15–20, pois quem sair antes dos 14 dias pode quebrar a contagem). Definir canal de feedback.
- **Fechar a ficha mínima necessária para abrir o teste fechado** e criar a faixa de teste fechado.
- Ao ter um build estável e os testadores, **iniciar os 14 dias**. Cada onda concluída gera novo build para os mesmos testadores (sem reiniciar a contagem).
- Escolher o que sobe para o teste fechado: um build com o fluxo diário já redesenhado (pós-1B/1C) é o ideal, para que os testadores avaliem o app moderno.

### Fase 2 — Ondas de design (Impeccable)
Em cada onda: especificação própria (brainstorm → spec → plano → execução por subagentes → revisão), com os comandos abaixo e as verificações transversais.

| Onda | Telas | Comandos |
| --- | --- | --- |
| 1B | Histórico (3.309 linhas) e Calendário | critique → distill e layout (dividir o arquivo) → adapt (tablet) → quieter → polish |
| 1C | Registrar ponto, editar ponto, câmera | shape (decidir diálogo × tela cheia) → animate leve → harden |
| 3 | Relatórios, Gráficos, Horas Extras, Saldo, Ciclos, Auditoria, Pendências, Calculadora | critique → colorize (skill `dataviz`) → typeset → polish |
| 2 | Configurações (~25 telas; Backup com 3.249 linhas) | audit por grupo → layout e typeset → clarify (pt-BR) → extract das linhas de configuração |
| 4 | Chamados, Ausências, Lixeira, Notificações, Assinatura, Sobre, Ajuda, Atualização | audit → clarify → harden |
| 5 | Onboarding (3.003 linhas) e Splash | onboard → delight → animate |

**Verificações transversais em toda onda** (portão de saída da onda):
- `adapt` para tablet e fonte 2.0× (validar a 360 dp).
- `optimize` para recomposição em telas gigantes.
- `harden` para estados vazios e de erro, com texto em pt-BR.
- `quieter` em telas densas (Histórico, ResumoCard).
- Catraca de tokens sem novos literais; capturas Roborazzi regravadas; contraste e tamanho de toque conferidos; modo claro e escuro.

Ajustes que proponho ao roteiro do dono (marcados como **minha sugestão**):
- Antecipar o item `quieter` para dentro da 1B (já está nos "comandos em qualquer onda").
- Incluir na 3 as telas Ciclos, Auditoria, Pendências e Calculadora, que o `PLANEJAMENTO.md` já agrupa nessa onda.
- Incluir Sobre, Ajuda e Atualização na 4, como no `PLANEJAMENTO.md`.
- Tratar a **Assinatura** como parte do caminho crítico da cobrança (ver Fase 4), e não só como tela.

### Fase 3 — Funcionalidade pendente
- Férias Fase 2 (valores), registro do valor recebido por férias, leitura do PDF das férias (escopo exato de cada uma é especificado à parte).
- Corrigir o crash ResumoCard Expandido × Painel de Embarque.
- Corrigir reimportação Ponto Fácil "sobrescrever dia" que apaga férias sem passar pelo caso de uso (perderia documentos); tratar órfãos de arquivos ao excluir emprego/`clearAllTables`.
- Ícone de documentos na lista de ausências (`AusenciaCard`).
- Cada mudança de entidade segue a regra do `CLAUDE.md` (migração, schema JSON e teste de migração na JVM).

### Fase 4 — Cobrança e Wear OS
- **Cobrança**: produtos de assinatura/compra na Play Console, perfil de pagamentos e impostos, teste de compra com testadores licenciados, restauração de compra, estados de falha. Texto das telas de assinatura claro sobre preço e renovação.
- **Wear OS**: redesenho coerente com o sistema (5 arquivos), tile e sincronização verificados no emulador pareado com o emulador do celular; capturas de relógio para a ficha; ficha de formato Wear.

### Fase 5 — Qualidade e prontidão técnica
- **Dados**: ensaiar a migração 75→76 (e as novas) com cópia do banco real; teste de backup e restauração ponta a ponta; reconferir a regra de impressão digital do backup.
- **Desempenho**: medir tempo de abertura e de registro; considerar baseline profile e Macrobenchmark; revisar recomposição nas telas pesadas.
- **Acessibilidade**: TalkBack nos fluxos principais, fonte 2.0×, contraste e alvos de toque.
- **Release**: revisar R8/ProGuard com build de release rodado de verdade, conferir permissões e declarações do manifest, política de segurança de rede, `targetSdk` exigido pela Google na data do envio, versão final e AAB assinado.
- Suíte JVM verde (≈1.400–1.570 testes), `lintDebug` sem erros novos, UI Automator no aparelho com backup antes (regra do `CLAUDE.md`).

### Fase 6 — Ficha da Play Store e promoção
- **Segurança dos dados**: declarar coleta e compartilhamento de Crashlytics, Analytics, Auth, push, Billing e backup em nuvem; coerente com a política.
- **Política de privacidade**: atualizar o texto (hoje de 11/05/2026), publicar em URL pública e informar na ficha; incluir exclusão de dados/conta se houver conta.
- Classificação etária, público-alvo, categoria, declaração de anúncios (se aplicável), declaração de permissões sensíveis (câmera, notificações, alarmes exatos, se usados).
- Textos de loja em pt-BR, ícone, imagem de recurso (feature graphic), capturas de tela de celular, tablet (7" e 10") e Wear.
- Notas da versão; página de contato e suporte.
- Promover o build testado para produção, com lançamento gradual (percentual) e acompanhamento no Crashlytics.

## Padrão de tela e refatoração estrutural (todas as telas)

Pedido do dono: **modernizar e refatorar a camada `presentation` de todas as telas com o Impeccable, e todas devem seguir o mesmo padrão de fluxo do projeto.** Isto vale para as ~54 telas, dentro de cada onda, não é um projeto separado.

### Levantamento (2026-10-24)
- Telas fora do padrão: `bancohoras`, `calculadora`, `camera`, `chamado`, `graficos`, `horasextras`, `notificacoes`, `onboarding`, `relatorios` não têm arquivo `UiState` próprio; várias não têm `Action`/`UiEvent`; `auditoria`, `calendario`, `historicociclos`, `history` e `pendencias` têm `UiState`, mas sem `Action`/`UiEvent`.
- Arquivos gigantes: `HistoryScreen` 3.309 linhas, `BackupScreen` 3.249, **`HomeViewModel` 3.245** (a Home visual está pronta, mas o ViewModel não), `OnboardingScreen` 3.003, `ImportarPontoFacilScreen` 2.276, `SettingsMainScreen` 2.149, `ChamadoDetailScreen` 2.047, `AusenciaFormScreen` 1.528, `ChamadoListScreen` 1.356, `BackupViewModel` 1.278, `AusenciaBanner` 1.175, `MeuPontoNavHost` 1.065; `MeuPontoWidget` 2.404 (widget, fora das ondas de tela).
- `settings` concentra 83 arquivos e 25 ViewModels; é o maior risco de inconsistência.

### O padrão de fluxo (referência: Home e Férias, ajustado)
Cada tela segue a mesma forma, com estes artefatos por tela:
1. **`<Tela>UiState`**: um estado imutável único exposto como `StateFlow`, coletado com `collectAsStateWithLifecycle`.
2. **`<Tela>Action`** (intenções do usuário) e **`<Tela>UiEvent`** (efeitos pontuais: navegar, mostrar mensagem), tratados no ViewModel.
3. **`<Tela>ViewModel`** (Hilt) que orquestra casos de uso do domínio; sem regra de negócio e sem tipos de Android.
4. **`<Tela>Screen`** só compõe: recebe estado e callbacks, não busca dados.
5. **Componentes** da tela em arquivos próprios e, quando reutilizáveis, em `presentation/components`.
6. **Estados explícitos** de carregando, vazio, erro e conteúdo, com texto em pt-BR.
7. **Tokens do tema** para cor, raio, espaço e tipografia (nenhum literal), e `ResponsiveLayout` para tablet.

Esta definição sai do `impeccable document` e do código da Home; a especificação da Fase 0 confirma o contrato final e o registra no `DESIGN.md` e no `CLAUDE.md`.

### Regras da refatoração
- **Uma tela por vez**, dentro da sua onda, na ordem do roteiro.
- **Antes de mexer**: testes do ViewModel e capturas Roborazzi do estado atual, para provar que o comportamento e o visual não mudaram sem querer.
- **Limite de tamanho**: arquivo de tela e ViewModel perto de ~500 linhas (limite exato fixado na Fase 0); acima disso, dividir por responsabilidade. Isto inclui a `HomeViewModel`, que entra como tarefa de refatoração própria na Fase 0 ou 1B.
- **Sem mudança de regra de negócio** durante a refatoração; mudanças de comportamento viram tarefas separadas. **Regra inegociável (decisão do dono):** as regras de negócio já validadas (cálculo de ponto, CLT, saldo, férias, backup) não podem ser alteradas por nenhuma divisão de arquivo.
- **Divisão bem estruturada** (decisão do dono): dividir por responsabilidade clara (estado, ações, efeitos, seções da tela, componentes, mapeadores), com nomes que dizem o que cada arquivo faz, sem pedaços arbitrários nem "arquivo de sobras". Mover código sem reescrevê-lo: o corpo da lógica é preservado e só muda de lugar.
- **Testes sempre verdes** (decisão do dono): a suíte JVM (≈1.400–1.570 testes, 0 falhas) roda **depois de cada divisão**, não só no fim da onda. Se um teste falhar, a divisão é desfeita ou corrigida antes de seguir; nunca se altera ou apaga teste para fazê-lo passar. Cada divisão é um commit pequeno e reversível.
- **Prova de equivalência**: antes de dividir um arquivo grande, escrever testes de caracterização para o comportamento que ainda não tem cobertura (principalmente nos ViewModels `HomeViewModel`, `BackupViewModel` e `OnboardingViewModel`) e gravar as capturas Roborazzi; depois da divisão, os mesmos testes e capturas têm de passar sem alteração.
- **Ordem segura**: compilar (`compileDebugKotlin`) a cada passo, depois testes, depois capturas; só então seguir para o próximo arquivo.
- **Ferramentas Impeccable por tela**: `critique`/`audit` para achar o desvio do padrão, `distill`/`layout` para dividir, `extract` para componentes, `harden` para estados, `polish` no fim.
- **Navegação**: `MeuPontoNavHost` (1.065 linhas) também é dividido por área, sem mudar rotas.
- O dono usa o aparelho com dados reais: validação em aparelho só com backup prévio e instalação por cima.

## Critérios de pronto (portão de produção)

1. Teste fechado cumprido: 12 testadores por 14 dias seguidos, acesso à produção liberado pela Google.
2. Nenhuma perda de dados em migração, backup ou reimportação, comprovada com cópia do banco real.
3. Todas as ~54 telas no sistema novo; catraca de tokens zerada (sem dívida de cores e raios fixos); capturas regravadas.
3a. Todas as telas seguem o **mesmo padrão de fluxo** (UiState, Action/UiEvent, ViewModel, Screen só de composição, estados explícitos), e nenhum arquivo de tela ou ViewModel passa do limite de tamanho definido (incluindo Histórico, Backup, Onboarding e `HomeViewModel`). Cada refatoração tem testes e capturas antes e depois, a suíte JVM ficou verde após cada divisão e nenhuma regra de negócio validada foi alterada.
4. Textos, estados vazios e de erro revisados em pt-BR em todas as telas.
5. Desempenho com meta numérica de abertura do app e de registro de ponto (a fixar na Fase 5, com medição antes e depois).
6. Cobrança testada de ponta a ponta com testadores licenciados, incluindo falha e restauração.
7. Wear OS funcionando no emulador pareado, com sincronização.
8. Ficha completa e coerente com o código e a política de privacidade.
9. Suíte JVM sem falhas e `lintDebug` sem erros novos; release (R8) testado.

## Riscos principais

- **Teste fechado** é prazo externo fixo e depende de pessoas; recrutar cedo. Abandono antes dos 14 dias pode reiniciar a contagem.
- Reescrever Histórico, Backup e Onboarding (3.000+ linhas cada) com dados reais no aparelho do dono: usar backup prévio e instalar por cima.
- Cobrança e política de privacidade podem causar rejeição na revisão.
- Fase 3 (férias Fase 2) mexe em cálculo trabalhista; exige teste de domínio forte.
- Wear só em emulador: problemas de relógio real podem aparecer só depois do lançamento.

## Restrições do projeto (do `CLAUDE.md`)

Pt-BR em tudo; Clean Architecture + Hilt; toda mudança de entidade exige migração + schema + teste JVM; nunca versionar dumps `*.db`; aparelho do dono tem dados reais (nada de desinstalar ou rodar instrumentados sem backup); usar tokens do tema; validar a 360 dp com fonte 2.0×; funcionalidade nova passa por brainstorming → spec → plano → execução por subagentes → revisão; planejamento único em `docs/PLANEJAMENTO.md`; `docs/*` é só local.

## Decisões que tomei sem confirmar (minhas, a conferir)

1. **Gratuito × Premium muda o redesenho:** cada tela Premium precisa de um estado "bloqueado" claro (o que é, quanto custa, como assinar) e de uma regra sobre o que acontece com dados já criados se a assinatura expirar (por exemplo, segundo emprego e férias passam a somente leitura, nunca são apagados). A fronteira exata por tela sai da especificação da Fase 4. Os dados do usuário nunca ficam presos atrás do paywall: exportar/ver o que já existe continua possível.
2. **Plano de lançamento:** promoção para produção em **rollout gradual** (começar em 10–20%), com monitoramento do Crashlytics; pausar o rollout diante de crash ou bug de dados. Como a Play não permite voltar versão, o plano reserva um caminho de correção rápida.
3. **Wear OS:** o redesenho do relógio é **leve** (5 arquivos, coerência de cor e tipografia). A exceção do `CLAUDE.md` ("fora do escopo de redesenho") vale para as ondas de design do app, não para a validação de lançamento.
4. **Referência de validação do cálculo trabalhista (Fase 3):** CLT (arts. 129–153) e casos reais do dono; teste de domínio na JVM para cada regra de valor. Convenção coletiva fica fora de escopo.
5. **Público e conta:** app voltado a **trabalhadores adultos**, sem público infantil. Se houver login por conta, a Fase 6 exige a opção de **excluir conta e dados dentro do app**, com link público na ficha. Conferir no código se o login é obrigatório.
6. **Recrutamento de testadores:** é tarefa do dono, com apoio meu para texto de convite, link de adesão e checklist de feedback; canal sugerido: família, colegas e comunidades de testadores. Alvo de 15 a 20 pessoas.
7. **Versão do documento:** o revisor leu o arquivo truncado; o arquivo está íntegro.

## O que fica para quem for planejar

- Especificação e plano detalhados de cada onda de design e de cada item da Fase 3.
- Metas numéricas de desempenho e de contraste.
- Texto exato da ficha, da política e das notas de versão.
- Escolha do canal e da forma de recrutar testadores e coletar feedback.
- Definição dos **preços** dos dois produtos (mensal e anual) e de eventual período de teste gratuito. **Ainda não decidido pelo dono.**
- Fronteira exata gratuito × Premium tela a tela e o comportamento ao expirar a assinatura.
- Como consolidar este documento em `docs/PLANEJAMENTO.md` (documento único) ao final.
