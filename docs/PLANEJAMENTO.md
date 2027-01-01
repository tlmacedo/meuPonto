# MeuPonto — planejamento vivo

Único documento de planejamento. Atualize-o ao fechar cada item; novas specs/planos grandes ficam num arquivo
temporário e são resumidos aqui quando concluídos. Este arquivo é só local (`/docs/*` está no `.git/info/exclude`).
Estado atualizado em 2026-11-01 · master `146f8cf0` · banco v76 · Onda 1B mesclada (#100) · testes de aparelho (#101, #102).

## Diagnóstico e roteiro (2026-11-01)

**Medido na master:** ~1.304 `.kt` (~230 mil linhas), 258 arquivos de teste; `lintDebug` com 3 erros, 655 avisos (277
`UnusedResources`); 53 arquivos acima de 500 linhas na allowlist (maiores: `BackupScreen` 3.249, `OnboardingScreen` 3.003,
`MeuPontoWidget` 2.404, `ImportarPontoFacilScreen` 2.276, `SettingsMainScreen` 2.128); `HomeUiState.kt` 1.000 linhas;
133 `internal fun` na Home; 51 entradas na allowlist de tokens. Férias Fases 2, 3 e 4, ícone de documentos na lista de
ausências (3.5), baseline profile e Premium/Wear: **não iniciados**.

**Issues abertas (GitHub):** #97 lint · #98 regra de dias sem registro · #99 seletor Mês de RH | Ciclo · #91–#95 dívida da
Home · novas (agrupam a fila local): #103 limpeza do Histórico (C-03, C-09, C-10, C-13–C-15, C-17) · #104 saldo inicial 0 e
falhas silenciosas (C-12, C-16, C-07) · #105 testes de aparelho (Férias e Chamados não abrem; fluidez não medida) · #106
texto grande da Home a 2.0×.

**Andamento (2026-11-01):** #97 fechada (PR #107). **#98 PR 1 de 3 mesclado (#108, master `4649cec6`):** dia sem ponto e sem ausência
vale 0h (Histórico, relatórios, gráficos, painel do dia); banco inalterado; 2.142 testes, só 2 falhas pré-existentes de
`HistoryViewModelJanelaTest` (relógio, #103). **Validado no aparelho (2026-11-01):** Banco da Home igual (+09h 24min); Histórico jun/2025 a dez/2021 com saldo +00h 00min; painel do dia sem "Saldo do dia". Próximo: PR 2 (tabela de justificativas, migração 76→77, inconsistência, justificar um
dia) e PR 3 (lote + aviso na Home). Spec/plano: `docs/superpowers/specs/2026-11-01-dias-sem-registro-design.md` e
`docs/superpowers/plans/2026-11-01-dias-sem-registro-plano.md`. Pendências do PR 1 em #104.

**#98 CONCLUÍDA (2026-11-02):** PR 2 (#109, tabela `justificativas_dia`, migração 76→77, pendência de dia sem registro, justificar/desfazer, backup/LGPD) e PR 3 (#110, lote por período com Desfazer, aviso agregado na Home, marcador no Histórico) mesclados; master `40b4db5f`. Aparelho validado (backup antes, `install -r`, schema 77, contagens iguais, Banco +09h 24min, saldo do Histórico igual). **Pendente de aparelho:** caminho positivo do lote (seus dados não têm dia sem registro depois de 11/08/2025) e 360dp/2.0× do sheet de lote, do card e do aviso da Home. **Dívida registrada (abrir issue):** atomicidade do lote; recusa total de ausência sai pelo canal de sucesso e fecha o diálogo; sáb/dom com ponto engolido por trecho de ausência; Home recarrega em todo RESUMED; Desfazer pode apagar justificativa editada depois; `catch Exception` sem relançar `CancellationException` nos casos de uso de pendências; `Sucesso(1)/(0)` com semântica nova; default `null` de `contextoSemRegistro`; erro do lote possivelmente atrás do sheet. Próximo: #99 (seletor Mês de RH | Ciclo), PR de limpeza (C-12 a C-17), Onda 1C.

**Limpeza A MESCLADA (2026-11-02, PR #111, master `72da665c`):** C-12 (saldo inicial indisponível vira "—", não 0), C-13 (cache descarta cálculo velho), C-16 (cancelamento não vira erro, exportação com ajustes, mensagem clara na importação de feriados) e dívida da #98 (recusa total do lote é erro, Desfazer usa o emprego do lote, Home cancela a recarga anterior). Aparelho conferido (números iguais). Dívida adiada: issue #112. **Próximos:** PR B (tipos e relógio injetável: C-14, C-15, C-17), PR C (visual: C-09, C-10, C-03), depois #99, dívida da Home (#91–#95), #105/#106.

**Limpeza B MESCLADA (2026-11-02, PR #113, master `eabe7734`):** relógio injetável no Histórico (C-15; a falha conhecida #103 de `HistoryViewModelJanelaTest` sumiu: causa = relógio real + mock sem ajustes), `JanelaMeses` pedida/recebida (C-14 parcial) e falhas de carga/resumo (C-17). Suíte com 0 falhas; aparelho conferido. Restante na issue #112. **Próximos:** PR C (visual: C-09, C-10, C-03), depois #99, dívida da Home (#91–#95), #105/#106.

**Limpeza C MESCLADA (2026-11-02, PR #114, master `2c4aab13`):** C-09 (filtro Feriados com regra única), C-10 (feriados desativados na Lista em ordem cronológica com selo "Desativado"; validado no aparelho), C-03 seguro (código morto, preferência órfã, `enum Fluxo`). Suíte com 0 falhas. **Próximo: onda visual do Histórico** (brainstorming → spec → plano com o dono): C-02/#99 (seletor Mês de RH | Ciclo do banco, cobrado pelo dono), C-19 (destaque do período no calendário), C-18 (célula: banco de horas acumulado entre parênteses verde/vermelho, tipo do feriado, cores de feriado/férias/falta). Depois: dívida da Home (#91–#95), #105/#106, issue #112.

**Onda visual do Histórico: DESIGN APROVADO (2026-11-02):** `docs/superpowers/specs/2026-11-02-onda-visual-historico-design.md` (seletor Mês de RH | Ciclo no cabeçalho, destaque do período no calendário, célula com banco acumulado/tipo do feriado/cores, mesma informação na Lista). Entrega em 4 PRs: (a) seletor + ciclo (#99/C-02), (b) destaque (C-19), (c) célula (C-18), (d) Lista. Plano do PR (a) em andamento.

**Onda visual — PR (a) MESCLADO (2026-11-03, PR #115, master `5c801705`; fecha #99/C-02):** seletor "Mês de RH | Ciclo do banco" no cabeçalho (calendário e Lista), escolha lembrada, rótulo do ciclo com ano, validado no aparelho. **Próximos da onda (design aprovado em `specs/2026-11-02-onda-visual-historico-design.md`):** (b) destaque do período no calendário (C-19), (c) célula (C-18), (d) Lista. **Achado novo C-20:** tela Histórico de Ciclos mostra +03:50 no ciclo ATUAL enquanto o Banco da Home mostra +09h25 (cálculo; precisa brainstorming → spec → plano).

**Onda visual — PR (b) MESCLADO (2026-11-03, PR #116, master `31a6caa3`; C-19):** faixa colorida do período do resumo no calendário (mês de RH ou ciclo), legenda "Período", frase do TalkBack; validado no aparelho. **PR (c) MESCLADO (2026-11-04, PR #118, master `2c8f247f`; C-18):** célula do dia com 3 linhas (horas, saldo, banco entre parênteses; some com fonte > 1,3×), categorias com a cor do tema (feriado roxo, férias turquesa, falta âmbar; fundo translúcido, borda cheia, texto ≥ 7:1), tipo + descrição ("Feriado / Tiradentes", "Férias / 3/20 dias"), células mais baixas (proporção 0,62); validado no aparelho. **Falta na onda:** (d) Lista (mesma cor de categoria, descrição e marca do período nos cartões; vale quando o Histórico força a Lista, fonte ≥ 1,6× ou largura < 360 dp) e C-20 (divergência do Histórico de Ciclos).

**Onda visual — PR (d) MESCLADO (2026-11-14, PR #125, master `b03ab4a2`):** cartão de dia da Lista com a cor da categoria (feriado roxo, férias turquesa, falta âmbar), descrição com nome completo e sigla do feriado ("Feriado · Tiradentes (Nac.)", "Férias · 3/20 dias"), barra lateral de 4 dp nos dias do período do resumo e frase do leitor de tela; contraste provado por teste nos dois temas. Validado no aparelho com fonte 2,0× (2026-11-14). **C-21 MESCLADO (#130):** calendário sem borda nos dias especiais, só hoje com contorno. **C-20 MESCLADO (#129):** o Ciclo Atual do Histórico de Ciclos usa a série do ciclo do banco e bate com a Home. Ambos validados no aparelho (2026-11-14); a onda visual do Histórico está concluída. **C-22 MESCLADO (#132, 2026-11-15):** colchete de início e fim de cada mês de RH ou ciclo no calendário (azul no RH, rosa no ciclo), validado no aparelho. Master em 1.2.39 (código 39) com #122, #123 e #124; publicação e notas de lançamento só quando o dono avisar.

**Ordem acordada (2026-11-01):** (1) #97 lint, PR pequeno → (2) brainstorming → spec → plano da #98 (depois #99, que
depende do mesmo cálculo) → (3) dívida da Home em PRs pequenos: #95 teste de fumaça, #94, #91, #92, #93 → (4) #104 e #103
→ Onda 1C. Em paralelo, do dono: Fase 1 (testadores; trava a data de produção) e preços do Premium (bloqueiam a Fase 4).

**Validação em aparelho (SM-S948B, 2026-11-01, `tools/ui_tests_validacoes.sh`):** Home, Histórico, Configurações e
Notificações abrem a 360dp com fonte 2.0× (chegada confirmada); a 1000dp o conteúdo fica em ~840dp centralizado, dois painéis
com fonte 1× e uma coluna com 2×; **não validados:** hub de Férias e Chamados (#105), relógio do registro com fonte grande (o
aparelho usa Material 3). Achado: título e data da Home truncados a 2.0× (#106).

## Plano de fechamento para produção (em andamento desde 2026-10-24)

Spec: `docs/superpowers/specs/2026-10-24-fechamento-producao-design.md` · Plano mestre:
`docs/superpowers/plans/2026-10-24-fechamento-producao-plano-mestre.md` · Registro da Fase 0:
`docs/superpowers/plans/fase0-registro/`.

- **Fase 0 (PR #90, feat/fase0-base):** `DESIGN.md`/`PRODUCT.md` regerados (direção A, v76, 59 telas, Premium); catraca de
  tamanho `tools/check_tamanho_arquivos.sh` (limite 500 linhas, 59 arquivos na allowlist); 2 componentes promovidos;
  `HomeViewModel` 3.245 → 373 linhas em 15 colaboradores (95 testes de caracterização); correção da classificação de
  `documentos_ferias` no backup. Suíte: 1.801 testes, 0 falhas. Pendente do dono: revisar o diff dos documentos e
  conferir em aparelho backup/restauração com documento de férias (com backup prévio).
- **Fase 1 (do dono):** recrutar 15–20 testadores e abrir o teste fechado (12+ por 14 dias seguidos).
- **Próximo:** Fase 2, Onda 1B (Histórico e Calendário); depois 1C, 3, 2, 4, 5. Fases 3–6 no plano mestre.
- **Correção prioritária registrada (2026-10-26): "Regra de dias sem registro"** — plano mestre, Fase 3, item 3.7; entra logo após o PR da Onda 1B. Horas só contam com ponto ou ausência que gera horas; dia útil sem registro após a 1ª batida vira inconsistência a resolver (bater ponto, registrar ausência ou justificar); antes da 1ª batida o dia é neutro.
- Ajuste de número: o código tem 59 destinos navegáveis (o spec dizia ~54).

## A fazer (em ordem)

### 0. Próximo (2026-12-17): visual novo de Configurações

Passo 2 de 2. O passo 1, dividir `SettingsMainScreen.kt` sem mudar o visual, foi feito no #195.

**Aprovado pelo dono (2026-12-16), Proposta A:**
- Seções recolhíveis num só cartão (raio 20dp, borda neutra fina); seção fechada mostra o nome dos itens.
- Linhas finas entre os itens; ícones em Pergaminho (não verde), sem quadrado de fundo.
- No topo, cartão do emprego ativo e linha com "Saldo no mês" e "Último backup".
- Com fonte 2.0×, esconder ícones, logo e o resumo das seções fechadas.
- Os 24 itens continuam, na mesma ordem. A tela de busca fica fora deste passo.
- Modelo local (fora do git): `docs/mockups/config/config-gerar.html`; `DESIGN.md` manda no visual.

**Passos:**
1. Conferir o mockup aprovado contra a tela dividida e passar pela skill de design (regra de telas).
2. Implementar com testes de tela (seções abertas e fechadas, 360dp e fonte 2.0×) e capturas.
3. Revisão, suíte completa, PR e teste no aparelho com backup; mostrar antes × depois ao dono.

**Depois (C-80):** o mesmo processo em todas as telas, uma por PR, com atenção a Gerenciar Empregos → Empregos
Ativos. Antes de cada mockup, inventariar os campos: cada um no grupo certo, nenhum repetido em mais de um lugar.
Ampliado pelo dono em 2026-12-19: vale mudar menus e telas de lugar e remover o que não tem necessidade; prioridade a
unificar a mesma função ou requisito que aparece em lugares diferentes. Primeiro passo: inventário de duplicidades
do app (o que aparece em mais de um lugar e onde deve ficar), levado ao dono como pergunta antes de mexer.

### 0.1 Controle das telas e componentes padrão (2026-12-19)
- Status de todas as telas em `docs/superpowers/plans/telas-padronizacao.md`: conferir antes de começar uma tela e
  marcar ao terminar, no mesmo PR. Nenhuma tela refeita, nenhuma de fora.
- **Estado real (conferência no código, 2027-01-01):** não está tudo no padrão: onboarding não feito, superfícies que
  nunca entraram no controle e telas `Concluída` com sobras (agora `Revisar`). A frente segue em paralelo com a C-122;
  sobras e ordem no controle acima.
- Componentes padrão para todas as telas: ícones Phosphor no catálogo `IconesApp` (C-86), família de campos padrão
  (C-87: texto, número, moeda, hora, duração, data, período e seleção; campo que abre algo é clicável inteiro), lista em seções e subitens recuados (C-85).
- **Idiomas pt-BR e en-US (C-88):** ver 0.4.
- **Restauração local segura (C-122):** desenho trocado em 2026-12-30 para "preparar com o app aberto e aplicar na
  abertura"; spec e plano em `docs/superpowers/` (`2026-12-30-c122-restauracao-local-aplicar-na-abertura*`), com as
  decisões do dono incorporadas (sem "voltar ao estado antigo", que pode virar frente própria) e 5 PRs de código; antes de
  qualquer código, medições (emulador, depois aparelho) e aprovação da spec. Banco corrompido em uso normal: C-133.

### 0.2 Registro com foto e leitura OCR (pedido do dono, 2026-12-15 e 2026-12-19; C-82, C-83)
- **Modal da câmera (C-82):** hoje "Adicionar Comprovante" tem 3 botões (Escanear, Câmera, Galeria); ficar com 2,
  **Câmera** e **Galeria**. Visual pelas skills de design, com mockup aprovado antes do código.
- **OCR quase sempre certo (C-83):** medir a taxa de acerto atual com comprovantes reais (hora, data, NSR), melhorar
  captura e extração e medir de novo; meta: acerto em quase 100% dos comprovantes legíveis. O horário/NSR lidos
  levam o ✦ de "preenchido por leitura" (manter nas duas visões da lista). O `OcrService` já falhou em silêncio uma
  vez: testar no aparelho, não só com leitor simulado.
- Fluxo: brainstorming → spec → mockup → plano antes de qualquer código. Entra depois do visual de Configurações.

### 0.3 Adequação à nova lei da jornada (spec aprovada em 2026-12-27; plano escrito; sem código)
- **O que é:** desde 16/12/2026 a jornada normal é de 42 h por semana com dois repousos (40 h em 16/12/2027). O app
  passa a perceber a jornada configurada fora da regra, avisar, propor uma nova versão de jornada com prévia do
  banco, e a Calculadora deixa de mostrar o divisor 220.
- **Decisões do dono:** tabela legal por data mais versão sugerida; só detecta, avisa e propõe (nada muda sem
  aceite); início padrão em 16/12/2026, editável; pontes contam no limite semanal; divisor por data; cartão
  dispensável na Home; tudo atrás de flag até validar a certidão do STF, menos o divisor e o saldo de dia desativado.
- **Documentos:** `docs/superpowers/specs/2026-12-27-adequacao-lei-jornada-design.md` e
  `docs/superpowers/plans/2026-12-27-adequacao-lei-jornada.md` (11 PRs; 1 a 7 e 9 não esperam pendência externa).
- **Nada é implementado sem novo pedido do dono.** Pendências externas: mockups (PRs 8 e 10), fim da padronização
  das telas de Horários e de versão (PR 10), certidão do STF e decisão de ligar a flag (PR 11).
- **Frente seguinte:** trabalho em dia de folga com fator no banco de horas (seção 0.3.1).

### 0.3.1 Trabalho em dia de folga e em feriado com fator no banco (decisões do dono em 2026-12-28; spec e plano escritos; sem código)
- **O que é:** a pessoa informa o fator que a empresa aplica no banco (1×, 1,5× ou 2×) quando trabalha em dia de
  folga ou em feriado. O app credita com o fator e mostra as horas reais e o bônus em linhas separadas. Tudo
  desligado por padrão; nenhum dia anterior a 16/12/2026 muda.
- **Decisões do dono:** regra na versão de jornada, por data, com prévia antes × depois; dia de folga é o dia sem
  jornada; feriado com chave e fator próprios (ponte e facultativo não recebem); fator depois do teto diário; meio
  minuto sobe; dia com ausência lançada não recebe; semana do widget só com horas reais; folga compensatória ligada
  ao dia trabalhado numa segunda etapa.
- **Antes do fator:** cartão da Home, widget e relógio passam a ler o saldo do dia do banco (PR 1), e o banco passa
  a ler os feriados como a tela do dia (PR 2).
- **Documentos:** `docs/superpowers/specs/2026-12-28-dia-de-folga-fator-design.md` (texto final aguardando leitura
  do dono; 21 escolhas do planejador a confirmar na seção 14) e
  `docs/superpowers/plans/2026-12-28-dia-de-folga-fator.md` (11 PRs de código).
- **Nada é implementado sem novo pedido do dono,** e só depois dos PRs 1 a 7 da adequação à lei. Pendências:
  mockups (PRs 5, 6, 8 e 11) e decisão de ligar a flag (PR 9). Os PRs 1, 28 e 29 dos idiomas, que o PR 6
  esperava, já estão na master.

### 0.4 Idiomas pt-BR e en-US (C-88): textos de domínio e dados CONCLUÍDOS (entrega 3, 2026-12-30)
- **Princípio do dono:** o idioma escolhido vale para o app inteiro (telas, erros, notificações, relógio e
  documentos gerados: PDF, CSV e "Compartilhar o dia"). Só não seguem o idioma o que a pessoa digitou (fica como ela
  escreveu) e logs e mensagens técnicas internas (português, marcados com `textoTecnico`). Cai a regra de "PDF sempre
  em português".
- **Entregue:** 34 PRs (0 a 32, mais o 31b; #285 a #327 e o do fechamento). O domínio devolve chave com argumentos
  (`TextoDominio`, `FalhaDominio`); a frase fica em `strings_dom_*.xml` e é resolvida por `ResolvedorTextos`
  (`core/texto/`). Nenhuma frase mudou em português. Só existe `res/values`: **não há inglês no app ainda**.
- **Guardas:** `tools/check_textos.sh` (teto por arquivo), `GuardasTextoTest` (tabela registrada, `@PtBrFixo`, leitores
  da descrição gravada, `domain/texto/` puro) e `MensagemCruaTest` (`.message` de exceção em `presentation/`,
  `worker/`, `domain/`, `data/` e `util/`; exceções em lista fixa com destino e motivo, dívida contada). A guarda só vê
  o acesso direto: o fallback do `ResolvedorTextos` ainda mostra mensagem crua (0.4.4).
- **Teto final da catraca: 1.130 textos em 116 arquivos** (eram 2.400, mais 33 do PDF que não eram contados):

  | Classe | Textos | Onde |
  | --- | ---: | --- |
  | Telas (outra frente) | 449 | `presentation/`, 47 arquivos; 281 no onboarding |
  | V, gravados pelo app | 325 | `data/` 173, `domain/` 143, `util/` 4, `worker/` 4, `receiver/` 1 |
  | N, catálogo embutido de notificações | 288 | `CatalogoMensagensNotificacao.kt` |
  | H, formatos (duração, moeda, tamanho, plural à mão) | 33 | 15 arquivos |
  | Sem leitor em produção | 31 | lista abaixo |
  | Fora das classes | 4 | lista abaixo |

  O plano previa 1.122: as telas caíram mais que o previsto (595 → 449) e os gravados eram mais (203 → 325), porque
  motivo da notificação do dia, integridade do chamado e revisão da importação também são gravados. `const`
  obrigatório (argumento de anotação) não há nenhum.
- **Fora das classes, a decidir:** `"[Arquivo Binário]"` (`ChamadoRespostaParser.kt:64`; só aparece na prévia da
  resposta se o documento do pacote for binário) e "… refresh falhou: <código>" nos três `*OAuthHelper` (os workers de
  backup procuram "401" nesse texto e ele pode chegar à notificação; sai junto da frente de erros com código).
- **Código sem leitor, a decidir com o dono (apagar ou usar):**
  - Com texto fixo (31): `ValidarRegistroPontoUseCase` (8, C-126); as descrições de `AnalisarImportacaoPontoFacilUseCase`
    (12; a tela só usa as contagens); `minutosParaDescricao`, `minutosParaTurno` e `minutosParaIntervalo` (6);
    `Ausencia.criarFolga*` (4); `AjusteSaldo.criarMigracao` (1).
  - Já em recurso ou técnico: 17 textos de assinatura (descrição dos planos e dos recursos premium, #297);
    `rotuloRes()` de situação do dia, `StatusDia` e `HomeUiState.listaInconsistenciasVisual` (#299);
    `DropboxBackupRepositoryImpl.autenticatedRequest` (#310); `ObterToleranciasUseCase`/`ToleranciasDia` e
    `ExcluirVersaoJornadaUseCase` (#324); `avaliarChamado` do repositório de chamados (o `sincronizarStatus`, apontado no #296, tem chamada interna);
    `ReverterFechamentoIncorretoUseCase` (injetado no `HomeViewModel` e nunca chamado), `SaveComprovanteImageUseCase`,
    `PhotoCaptureManager.processAndSavePhoto` e `errorMessageOrNull()` dos resultados de foto. Conferir de novo antes
    de apagar.
- **Desvios registrados nos PRs:**
  - `TipoAusencia`, `DiaSemana` e `FotoOrigem` não usam `@PtBrFixo`: a propriedade `descricao` fica em português fixo
    só para gravar e comparar com o gravado, e a tela usa `rotuloRes()`. `GuardasTextoTest` limita quem lê a de ausência.
  - `@PtBrFixo` (ponte temporária) é injetado em `AjusteSaldoRepositoryImpl`, `ChamadoPackageService`,
    `CloudSyncQueueWorker` e `HomeViewModel` ("[Editado: …]").
  - Os motivos de lembrete (12 "Lembretes bloqueados" e os de `OrquestrarLembretesDiaUseCase`), o detalhe da
    integridade do chamado e as pendências da revisão da importação são mostrados **e** gravados: seguem em português.
  - `AppUpdateChecker`, notificações dos serviços e mensagens ao relógio usam `getString` direto; quando o idioma for
    trocável dentro do app, esses pontos precisam passar pelo resolvedor.
  - "Configuração não encontrada para empregoId=…" (Horas Extras) é técnica, mas ainda pode chegar à tela.
  - **Relógio:** os textos da própria tela (`wear/…/MainActivity.kt`: "Trabalhado", "Saldo", "Banco", "Último: …",
    "TRABALHANDO", "FORA", "ENTRADA", "SAÍDA") seguem fixos; a catraca não lê o `:wear`.
- **Conferência do dono no aparelho (pendente, não segura os PRs):** PDF do espelho e CSV comparados com os de antes
  (dia com feriado e dia com folga), "Compartilhar o dia", lembretes e nomes dos canais, relógio, tela de atualização,
  exportar e restaurar um backup de verdade, erro de nuvem sem rede.

#### 0.4.1 Decisões do dono que continuam valendo (2026-12-27)
1. PDF, CSV (inclusive cabeçalhos) e "Compartilhar o dia" seguem o idioma do app.
2. Texto gravado pelo app passa a código com argumentos, traduzido ao mostrar (0.4.2).
3. Notificações nos dois idiomas, em plano próprio (0.4.3).
4. Mensagem ao relógio é traduzida no celular antes de enviar.
5. Sugestão de justificativa segue o idioma; a escolhida é gravada como texto, no idioma em que foi escolhida.
6. Erro inesperado sem frase própria continua mostrando a mensagem crua até a frente 0.4.4.
7. Só ficam em português, marcados: logs e mensagens técnicas internas.
8. Migração por assunto inteiro, sem frase de reserva no código.

#### 0.4.2 Frente seguinte: textos gravados pelo app (plano próprio, a escrever; migração de banco; revisão adversária)
O app grava um código com argumentos e traduz ao mostrar. Registro antigo é convertido quando a frase for reconhecida;
senão fica como está. Os 325 textos, por arquivo:

- **`data/` (173):** `repository/`: `ChamadoSyncRepositoryImpl` 41, `ChamadoRepositoryImpl` 12, `LixeiraRepositoryImpl` 12,
  `EmpregoRepositoryImpl` 11, `PontoRepositoryImpl` 11, `FeriadoRepositoryImpl` 10, `AusenciaRepositoryImpl` 9,
  `HorarioDiaSemanaRepositoryImpl` 6, `MarcadorRepositoryImpl` 6, `VersaoJornadaRepositoryImpl` 6,
  `AuditedRepositoryBase` 4, `FechamentoPeriodoRepositoryImpl` 4, `AjusteSaldoRepositoryImpl` 3,
  `ConfiguracaoEmpregoRepositoryImpl` 3. Resto: `ChamadoPackageService` 15, `ChamadoIntegridadeV2` 7,
  `AppUpdateChecker` 6, `AppUpdateDataStore` 4, `ChamadoIdentificadorServiceImpl` 1, `ChamadoBaseUrlResolver` 1,
  `FeriadoNacionalDto` 1.
- **`domain/` (143):** `model/`: `TipoAusencia` 13, `NotificacaoDia` 9, `DiaSemana` 7, `FotoOrigem` 4,
  `SessaoImportacaoAssistidaPontoFacil` 4, `FotoComprovante` 2, `TipoFolga` 2, `AjusteSaldo` 1, `Ausencia` 1,
  `ConfiguracaoPontesAno` 1. `usecase/`: `OrquestrarLembretesDiaUseCase` 29, `ImportacaoAssistidaPontoFacilUseCases` 25,
  `ObterResumoDiaCompletoUseCase` 12, `GerenciarCicloBancoHorasUseCase` 5, `ImportarRespostaChamadoUseCase` 5,
  `ExportarRespostaChamadoUseCase` 4, `FecharCicloUseCase` 4, `InicializarCiclosRetroativosUseCase` 4,
  `SalvarLogImportacaoUseCase` 3, `RestaurarPontoUseCase` 2, e 1 em cada: `ExportarPacoteChamadoUseCase`,
  `ConciliarExcedenteUseCase`, `ReverterConciliacaoUseCase`, `CriarEmpregoUseCase`, `DefinirSaldoInicialUseCase`,
  `ExcluirPontoPermanenteUseCase`.
- **Outros (9):** `FotoStorageManager` 2, `ExifDataWriter` 1, `AppFileLoggingTree` 1, `CloudSyncQueueWorker` 2,
  `GeofenceWorker` 2, `LembreteAlarmReceiver` 1. Em `presentation/` (contado nas telas): `OnboardingTextosGravados.kt` 1.
- Linha a linha: `tools/check_textos.sh --listar <arquivo>`. Entram aqui também valores que não são frase
  (`ENTIDADE` da auditoria, `CHM-…`, etiqueta EXIF, "Ponto Fácil" como origem): decidir se só passam a técnicos.

O que o plano precisa levantar:

- **Tabelas e colunas** (nomes das propriedades; conferir `@ColumnInfo`): `audit_logs.motivo`, `dadosAnteriores` e
  `dadosNovos` (JSON com rótulo, ex.: `tipoDescricao`); `historico_chamados.mensagem` e `autor`; chamado:
  `detalheVerificacaoIntegridade` e a resposta importada; `pontos.observacao` e `justificativaInconsistencia`;
  `ajustes_saldo.justificativa`; `fechamentos_periodo.observacao`; `ausencias.descricao` e `observacao`;
  `feriados.observacao`; `versoes_jornada.descricao`. A conferir: `EventoBancoHorasEntity`,
  `ConciliacaoMovimentoEntity`, `JustificativaDiaEntity`, `LogImportacaoEntity`, `ItemLogImportacaoEntity`,
  `HistoricoCargoEntity`, `FotoComprovanteEntity`, `ChamadoSyncOutboxEntity`, `CloudSyncQueueEntity` (`ultimoErro`).
  Fora do Room: lista de notificações do dia (`NotificacaoDiaRepositoryImpl`), DataStore de atualização, preferências
  de sincronização do chamado e descrição EXIF.
- **Colunas mistas:** a mesma coluna guarda texto digitado e texto do app (`pontos.observacao`,
  `ajustes_saldo.justificativa`, `versoes_jornada.descricao`). Há prefixo do app com resto digitado: "Remoção de
  foto: …", "Conciliação (…): …", "Reversão de conciliação: …", `REABERTURA_USUARIO: …`, `CANCELAMENTO_USUARIO: …`,
  "[Editado: …]", " - Copiada da v3" colado na descrição digitada.
- **Formato do código:** como distinguir código de texto livre na mesma coluna; argumentos tipados (data ISO, minutos
  como número, rótulo como chave); versão do formato.
- **Conversão dos antigos:** por coluna e por origem, não só pela frase; expressão regular para as que têm argumento;
  lista das redações antigas. O não reconhecido fica como está.
- **Não tocar:** o que a pessoa digitou e a sugestão de justificativa que ela escolheu (é frase reconhecível, mas é
  escolha dela: por isso a conversão não pode ir só pelo texto).
- **Texto lido por lógica ou por terceiros:** prefixos de protocolo do histórico do chamado (`CHAMADO_CRIADO:`,
  `PACOTE_EQUIPE_IMPORTADO:`, …) e o que o backend e o Desktop leem deles; as buscas por "Ponto Fácil" em
  `ImportacaoAssistidaPontoFacilUseCases.kt` (299, 719 e 720); hash e manifesto v2 do chamado.
- **Exceção crua gravada:** "Erro ao aplicar dia …: <mensagem>" no log de importação, `ultimoErro` da fila do chamado
  e `falhas.txt` do pacote. Hoje nenhuma `FalhaDominio` chega a esses pontos; se passar a chegar, gravaria a chave.
- **Backup e exportação:** versão do formato; a conversão precisa rodar também ao restaurar backup antigo; a impressão
  digital do backup automático muda com a conversão; `ExportacaoDados`; CSV e PDF que imprimem justificativa gravada.
- **Suporte:** o pacote do chamado e o histórico enviado são lidos pela equipe em português. Decidir com o dono se
  seguem o idioma do app.
- **No fim:** remover `@PtBrFixo` e seus pontos. **Banco:** migração 80 → 81 (ou a versão da vez), `<n>.json`, teste de
  migração na JVM e classificação na impressão digital do backup.

#### 0.4.3 Frente seguinte: notificações nos dois idiomas (plano próprio)
Catálogo remoto (`meuponto-splash`) e cópia embutida (`CatalogoMensagensNotificacao.kt`, 288 textos). Definir: formato
com dois idiomas e compatibilidade com versões antigas do app; parser (`CatalogoMensagensParser.kt`); tom sarcástico em
inglês; quem escreve e aprova os textos. Ver também a C-117.

#### 0.4.4 Frente seguinte: erros com código (plano próprio)
Trocar a mensagem crua de exceção por frase amigável aprovada pelo dono, com o detalhe no log (C-131).
A decisão do "401" nos workers de backup precisa deixar de depender do texto.

**Onde a mensagem crua chega à pessoa hoje** (levantado em 2026-12-30, por leitura de código):

1. **Fallback do resolvedor**, o maior volume: `ResolvedorTextos.deFalha`/`mensagem` devolvem `erro.message` para
   exceção que não é `FalhaDominio`. `grep -rnE "textos\w*(\.|::)(deFalha|mensagem)\b" app/src/main/java` dá 135
   linhas (124 em `presentation/`, 11 em `worker/`); nem toda recebe exceção com texto cru, uma é comentário e duas são
   as de Chamados já contadas no item 2. Em `worker/`, as dos três workers de backup vão para notificação; a de
   `CloudSyncQueueWorker` só grava. As maiores: `BackupViewModel` 22, `ChamadoDetailViewModel` 8,
   `OnboardingViewModel` 7. `MensagemCruaTest` não confere essas chamadas.
2. **Acesso direto** (9 usos, `Destino.CHEGA_A_PESSOA` em `MensagemCruaTest`; o teto só desce):

| Arquivo | Onde a pessoa vê |
| --- | --- |
| `presentation/screen/chamado/detail/ChamadoDetailViewModel.kt` | Detalhe do chamado, erro ao carregar |
| `presentation/screen/chamado/list/ChamadoListViewModel.kt` | Lista de chamados, erro ao carregar |
| `presentation/screen/settings/backup/BackupDetalhes.kt` | Backup e dados, detalhes do arquivo |
| `presentation/components/FotoPontoModal.kt` | Toast ao compartilhar a foto (Home, Ausências, documentos de férias) |
| `domain/usecase/backup/RestaurarBackupComIntegridadeUseCase.kt` | Backup e dados, "Erro na restauração: …" |
| `domain/usecase/ferias/ResolverCicloAtual.kt` | Ciclo de férias, Ajustes de férias e Formulário de ausência |
| `data/service/chamado/ChamadoRespostaParser.kt` | Diálogo ao abrir um retorno de chamado e Detalhe do chamado |
| `domain/usecase/jornada/ObterContextoJornadaDiaUseCase.kt` | Pelo menos Explicação do saldo e exportação em Relatórios (outras telas que calculam o banco também podem) |
| `domain/usecase/importacao/ImportacaoAssistidaPontoFacilUseCases.kt` | Relatório compartilhado da importação |

Não chegam à tela hoje, mas viram dívida se forem ligados: `ReverterFechamentoIncorretoUseCase` e a cadeia de
`util/foto` (`SavePhotoResult`, `CaptureState`, `ImageProcessingResult`). O `PhotoCaptureManager` tem uso em
produção, mas só para capturar (formulário de ausência e documentos de férias); `processAndSavePhoto` não tem
chamador e o fluxo `captureState` não tem coletor fora da classe: coletá-lo numa tela já expõe a mensagem.

#### 0.4.5 Ordem e o que falta para o inglês
O en-US só fica visível depois de 0.4.2 e 0.4.3; a 0.4.4 pode vir depois. Faltam ainda: os 449 textos de telas
(onboarding e sobras); formatos de data, duração, moeda e plural (entrega 4 da spec; `Locale` pt-BR fixo no PDF, CSV e
compartilhamento, e `"TOTAL;;;;"` no CSV); `values-en`, seletor de idioma, largura das colunas do PDF em inglês, textos
do relógio e troca de idioma abaixo do Android 13 (entrega 5). **Nada disso começa sem novo pedido do dono.**

- **Documentos:** `docs/superpowers/specs/2026-12-25-idiomas-c88-design.md` (vale para as entregas 4 e 5) e
  `docs/superpowers/plans/2026-12-27-c88-textos-dominio-dados.md` (concluído; pode ser apagado depois da conferência do
  dono).

### 1. Férias
- **Valor recebido por férias + leitura do PDF:** ler o PDF do recibo para sugerir ajustes (datas/valores) e registrar o
  valor recebido **por férias** (hoje as colunas `feriasValorBrutoRecebido`/`abonoValorBrutoRecebido` são por ciclo).
  Precisa de design e aprovação antes de construir.
- **Fase 2 — valores:** estimativa e comparação com o recebido.
  - Gozadas: `base / 30 × dias` + 1/3. Abono: `(base / 30 × diasVendidos) × 4/3`. Só bruto, nunca desconta INSS/IRRF.
  - Base de remuneração via `ObterSalarioVigenteUseCase(empregoId, data)`; premiação não entra. Sem salário, não calcula.
  - Rotular sempre como "estimativa"; recebido maior que o estimado → "pode ser média de horas extras/adicionais".
  - Exportação LGPD deve incluir ciclos inativos e as colunas financeiras (`baseRemuneracao`, valores recebidos).
  - Critério: salário 3.000 e 10 dias vendidos → abono 1.000 + 333,33.
- **Fase 3 — planejador:** até 5 janelas sugeridas; filtro duro (art. 134 §3º, sobreposição); ganho de descanso =
  `diasFora − duração`; urgência pelo fim do concessivo; opção de emendar com `CompensacaoBanco` (só após confirmar).
  `PontuarJanela` pura, com testes.
- **Fase 4 — avisos opt-in (padrão desligados), tom sério:** hora de marcar; prazo da venda; concessivo vencendo;
  conferir pagamento (3 dias antes do início).
- Menores: ícone de documentos na lista de ausências (`AusenciasScreen` usa `AusenciaCard`); reimportação Ponto Fácil
  "sobrescrever dia" apaga férias sem passar pelo caso de uso (perderia documentos); órfãos de arquivos ao excluir
  emprego/`clearAllTables`; `buscarPorInicio` filtra `ativo = 1` mas o índice único inclui inativos; testes de
  `AtualizarAusenciaUseCase` (mudança de tipo/vínculo); `AusenciasViewModel.toggleAtivo/salvarFotoEditada` ignoram o
  resultado do caso de uso; subtítulo da top bar truncado a 2.0×; trilha verde das barras de progresso.

### 2. Padronização das telas (design system)
Critérios de aceite de toda tela: zero `Color(0x` e raio fixo fora do tema (`tools/check_tokens.sh`; hoje 271
ocorrências em 48 arquivos); 4 configurações de teste (compacto, fonte 2.0×, tablet retrato, tablet paisagem); ao menos
uma animação de entrada e feedback de toque, nada animado com animações do sistema desligadas; Free/Premium e dados
inalterados. Comandos Impeccable sugeridos por onda entre parênteses.

| Onda | Telas | Status |
|---|---|---|
| 0, 1A | Fundação, Home | feitas |
| 1B | Histórico unificado (Histórico + Calendário) | feita (#100, 2026-10-27) |
| 1C | Registrar/editar ponto, Câmera (decidir diálogo × tela cheia) | a especificar (`shape`, `animate`, `harden`) |
| 3 | Relatórios, Gráficos, Horas Extras, Saldo, Ciclos, Auditoria, Pendências, Calculadora | a especificar (`critique`, `colorize`, `typeset`) |
| 2 | Configurações (~25 telas; Backup 3.249 linhas) | tela principal: Proposta A aprovada (item 0); demais telas a especificar |
| 4 | Chamados, Ausências, Lixeira, Notificações, Assinatura, Sobre, Ajuda, Atualização | a especificar (`audit`, `clarify`, `harden`) |
| 5 | Onboarding (3.003 linhas), Splash | a especificar (`onboard`, `delight`, `animate`) |

Antes da 1B: regerar `DESIGN.md` (`impeccable document`) e atualizar `PRODUCT.md` (cita paleta verde, 71 migrações,
59 telas). Arquivos a dividir durante as ondas: HistoryScreen, BackupScreen, OnboardingScreen, HomeScreen,
SettingsMainScreen, ChamadoDetailScreen, ImportarPontoFacilScreen (2.000–3.300 linhas).

### 3. Pendências de validação no aparelho (usuário)
- Documentos das férias (foto/PDF, compartilhar, excluir, backup/restauração; diálogo a 360dp com fonte 2.0×).
- Migração 75→76 só foi ensaiada com banco sintético: rodar numa cópia do banco real.
- Onda 1A: toque duplo em Próximo, tablet paisagem, barra de progresso do resumo; crash preexistente do ResumoCard
  Expandido × Painel de Embarque (BoxWithConstraints em IntrinsicSize.Min) — abrir issue.
- 1 férias de 22–26/09/2025 sem ciclo no banco do usuário (decide se vincula). Ciclo 4: concessivo até 09/11/2026.

### 4. Projetos à parte (não iniciados)
- Portar o QA de chamados (`claude/busy-mendel-5Tja6`) e o ZIP de chamados (`claude/ticket-zip-sync-protocol-ljbKb`):
  branches de maio, muito atrás, conflitam; o módulo de chamados do master seguiu outro caminho (backend + outbox).
  Decidir portar ou aposentar.
## Já feito (referência)

- **Backup condicional e relatório de horas extras (set/2026):** backup só com alteração; relatório de horas extras.
- **Calendário unificado (27/09):** um único calendário para as telas que mostravam datas.
- **Fundação do design system (PR #77):** tokens, motion, `TelaAdaptativa`, transições; piloto Horas Extras.
- **Notificações remotas (#78):** catálogo JSON no `meuponto-splash` (144 mensagens, tom sério/engraçado), sync na abertura
  + worker de 24 h, escolha por preferência, reserva embutida; módulo `:uitests`.
- **Onda 1A — Home (#79):** Home no novo design system, capturas Roborazzi, dois painéis, motion.
- **Cargos e salários (#80, v74):** aumento/ajuste/premiação/dissídio, percentual ligado ao valor, alerta de cascata.
- **Pendência de intervalo (#81):** pausa que já cumpre o mínimo não gera pendência.
- **Férias Fase 1 (#82 + UI, v75):** regras CLT, ciclos, ponto de corte/ignorar, venda de dias, hub, detalhe,
  exportação LGPD; art. 134 §3º é aviso com confirmação; reduzir venda nunca é recusado; faltas do ciclo com link ao dia.
- **Resumo do ciclo com dias de descanso (#83).** **Interjornada (#84):** lembrete único no horário normal + série
  insistente no permitido. **Backup só com alteração (#85):** impressão digital SHA-256. **Documentos das férias
  (#86, v76):** vários por férias (aviso/recibo/outro), foto/escaneador/imagem/PDF.
- **Spike de shared elements (10/10):** avaliado durante a fundação; sem adoção registrada.
- **Retenção de excedentes e conciliação com o banco da empresa (CHM-3F748AF8, #159–#168, banco v80):** teto diário com
  excedente retido (hora física e convertida separadas; modo GLOBAL por padrão, POR_CATEGORIA é hipótese não confirmada);
  tela de Conciliação (extrato oficial, decisões Pago/Restituído, prévia, aplicar/reverter idempotentes via ajuste
  `CONCILIACAO_EXCEDENTE`); reprocessamento somente leitura; simulação de pagamento só em debug (estimativa). Validado no
  aparelho em 2026-12-12 (migrações 77→80, fluxo completo, 360dp com fonte 2.0×, Home com retido). Pendentes: C-44 (regra
  da simulação), C-46/C-48 (backup e migração), C-49 (retrato do retido), C-52 (ícone a 2.0×).
- **Redesenho da Home (a fazer, 2026-12-13):** resumo compacto, botão de ponto fixo embaixo com o "+" ao lado, linha do
  tempo e blocos baixos, e a variação **A (ícones discretos)** escolhida pelo dono: câmera, pino e balão só avisam; Editar,
  Excluir, comprovante e localização abrem pelo ⋮ de cada batida. Mockups só locais em `docs/mockups/home/`. Spec aprovada:
  `docs/superpowers/specs/2026-12-13-redesenho-home-design.md` (seis PRs; inclui relógio do modal e marcador de outro dia). PR 1 feito (2026-12-13, #176): só o visual Material 3 ficou. Travas de registro feitas antes do PR 2 (2026-12-13, C-60 e C-61, spec `docs/superpowers/specs/2026-12-13-travas-registro-ponto-design.md`): nenhum ponto a menos de 5 minutos de outro (registro, widget, relógio, localização, edição e lote); comprovante de outro dia pergunta antes de registrar, mesmo com a validação desligada; data futura não registra. PR 2 feito (2026-12-14): relógio em dígitos grandes com ajuste no cartão, faixa e botão de outro dia (C-59), plaquinhas removidas; o botão de confirmar ocupa a largura toda e fechar é pelo X. O ajuste não passa da meia-noite: − e + param em 00:00 e 23:59 e "Agora" só vale quando hoje é o dia da batida (decisão do dono). Testado no aparelho em 2026-12-14. Próximo: PR 3 (data em uma linha e resumo novo). C-62 (edição troca a data) segue aberto.
- **Padrão visual único no app (a fazer, pedido do dono em 2026-12-13):** depois dos PRs 2 a 6 da Home, reorganizar
  Configurações e em seguida todas as telas, uma a uma, com mockup aprovado antes de cada implementação.
- **Paleta "Escuro 1" (#171; Desktop de chamados #7, 2026-12-13):** fundo #15171C, texto Pergaminho #E6DCC8, destaque
  Verde Lanterna #3BE38B e verde-água #78C8C4 para concluído/saldo, em 60/30/10 (verde só no botão principal, controles e
  foco; `acentoSecundario()` no app, `AppColors.Accent` no Desktop). No app vale para Escuro e Escuro Premium (padrão do
  onboarding no modo escuro); no Desktop, Escuro e AMOLED. Claro, Darkula, Amoled do app e Meu Ponto do Desktop não
  mudam; o Painel de Embarque segue o tema escolhido. Validado no aparelho e no Desktop em 2026-12-13; vai na 1.2.40.
  Pendentes: C-53 (blocos de turno a 2.0×) e widget com as cores antigas.
- **Excluir ponto manda para a Lixeira (#184, C-68):** o registro e a foto ficam 30 dias e voltam juntos ao restaurar
  (a restauração respeita a trava de 5 min, #181); depois disso o worker de limpeza apaga de vez. As fotos da lixeira
  não entram no backup.
- **Privacidade: bloqueio do app (C-100, #277, #278 e PR 3, 2026-12-27):** "Bloqueio por biometria" abre uma tela de
  bloqueio por cima do app (biometria ou a senha do aparelho; ligar e desligar pedem confirmação); "Bloqueio
  automático" bloqueia ao voltar do segundo plano depois do tempo escolhido em "Bloquear depois de" (Imediatamente,
  1, 5 ou 15 min; campo de seleção), sem bloquear na volta de câmera, seletor de arquivo ou login da nuvem (até
  5 min, e só se a tela do aparelho não apagou nesse meio tempo: C-112). "Ocultar na tela de recentes" e "Bloquear captura de tela" são chaves separadas e começam desligadas; com
  a biometria ligada a miniatura dos recentes some sozinha no Android 13+. Sem bloqueio de tela no aparelho a
  proteção se desliga com aviso. Regras em `PoliticaDeBloqueio` e `RegraDeVisibilidade` (domínio puro), estado em
  `ControleDeBloqueio`. Não conferido no aparelho: girar a tela com a janela aberta, widget de registro sem tela com
  o app bloqueado, login da nuvem com o bloqueio ligado, aparelho sem bloqueio de tela e Android 12 ou anterior.
  C-110 (ocultar saldos) ficou só como lembrete e a C-111 (retorno do login na abertura do zero) foi adiada, por
  decisão do dono em 2026-12-27.
