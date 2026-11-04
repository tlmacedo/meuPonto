# Onda visual do Histórico — design (C-02/#99, C-19, C-18)

Data: 2026-11-02 · Dono: Thiago · Origem: pedidos do dono no aparelho e no brainstorming de 2026-11-02.
Documento local (`docs/*` não vai para o git). Resume-se no `PLANEJAMENTO.md` ao concluir.

## Por que (intenção)

O Histórico mostra "Trabalhado, Saldo e Pendências" de um período no cabeçalho (hoje só o mês de RH, ex.: "Outubro de 2026 · 11/10 a 10/11"), mas o dono não enxerga **quais dias do calendário entram nessa conta**, não consegue ver o mesmo resumo **por ciclo do banco de horas**, e a célula do dia não mostra o contexto que ele usa para entender o mês (banco acumulado, tipo do feriado, férias, falta). O dono quer olhar o calendário e entender o período e cada dia de relance, sem abrir cada dia.

## Metas

1. **Seletor "Mês de RH | Ciclo do banco"** no cabeçalho do Histórico (C-02, issue #99): o cartão mostra Trabalhado, Saldo e Pendências do período escolhido, com o rótulo `dd/MM a dd/MM`.
2. **Destaque do período no calendário** (C-19): os dias que entram na conta do cabeçalho ficam evidenciados.
3. **Célula do dia mais informativa** (C-18): banco de horas acumulado, tipo do feriado e cores distintas para feriado, férias e falta.

## Não-metas

- Não mudar nenhuma regra de cálculo (saldo do dia, banco de horas, ciclos, zeramentos, tolerâncias): a onda é de **leitura/exibição**.
- Não mudar a lista alternativa, o painel inferior do dia nem a importação/ativação de feriados (já entregues).
- Não criar tabela nova nem migração de banco (se a escolha "lembrada" precisar de preferência, usa o DataStore já existente).
- Não redesenhar a tela de Ciclos (`Histórico de Ciclos`).

## Anti-metas (seria falha mesmo que "funcione")

- Qualquer número do cabeçalho, do saldo ou do banco mudar em relação ao cálculo atual para o mesmo período.
- A informação depender **só de cor** (precisa de rótulo, sigla ou ícone também).
- Texto cortado ou botão quebrando no meio da palavra a **360 dp com fonte 2.0×**.
- Mostrar "0" ou um número inventado quando o saldo inicial/banco estiver indisponível (deve mostrar "—", como já faz o Histórico).
- Verde e vermelho em categorias de dia (feriado/férias/falta), porque o saldo já usa verde (positivo) e vermelho (negativo).

## Restrições do projeto

- Só tokens de cor e raio do tema (`tools/check_tokens.sh`); `.kt` de `presentation/` ≤ 500 linhas fora da allowlist (`tools/check_tamanho_arquivos.sh`; `HistoryViewModel.kt` está em exatamente 500).
- Telas alteradas validadas a 360 dp com fonte 2.0× (e no aparelho com backup antes; instalar por cima).
- pt-BR, tom sério. Datas de teste fixas; relógio injetável (`Clock` no `HistoryViewModel`).
- Fluxo do projeto: spec → plano → execução por subagentes → revisão; PRs pequenos, cada um deixando a master funcionando.

## Decisões do dono (tomadas no brainstorming de 2026-11-02)

### 1. Seletor do período (C-02) — opção A dos mockups
- **Dois botões lado a lado acima do cartão do cabeçalho**: "Mês de RH" e "Ciclo do banco" (controle segmentado; o selecionado fica em destaque).
- Já decidido em 2026-10-26 (pedido original do C-02): Trabalhado, Saldo e Pendências passam a ser do **mês de RH OU do ciclo do banco que contém o dia à vista**; rótulo `dd/MM a dd/MM`; o calendário continua contínuo; **sem banco de horas só aparece o mês de RH**; **a escolha fica lembrada**.

### 2. Destaque do período no calendário (C-19) — opção B dos mockups
- As células ficam como hoje; os dias do período do cabeçalho ganham **borda colorida**: uma linha no topo de cada célula do período e uma marca mais forte (borda lateral) no **primeiro e no último dia** do período, formando uma faixa contínua por semana.
- Vale para o mês de RH e para o ciclo (acompanha o seletor).

### 3. Célula do dia (C-18) — opção B dos mockups
- **Fonte normal:** três linhas: horas trabalhadas · saldo do dia · **(banco de horas acumulado)** entre parênteses, **verde se positivo e vermelho se negativo**.
- **Fonte grande (acima de ~1,3×):** a linha do banco **some das células**; o restante continua legível e o banco continua no painel do dia ao tocar. Nunca cortar texto.
- Quando o banco/saldo inicial estiver indisponível, a linha mostra "—" (em cor neutra) em vez de número.

### 4. Cores das categorias (C-18) — opção B dos mockups
- **Feriado: roxo · Férias: turquesa · Falta: âmbar** (fundo e borda suaves + texto na cor da categoria). Nunca verde/vermelho para categorias.
- Combina com o âmbar já usado em "Jornada incompleta".

### 5. Tipo do feriado (C-18) — opção recomendada
- Na célula do feriado: **bandeira + sigla do tipo** (Nac., Est., Mun., Facult., Ponte) e, **se couber na fonte atual**, o **nome curto** do feriado (ex.: "Tiradentes"). O nome some antes da sigla. O nome completo e o tipo por extenso ficam no painel do dia ao tocar.

### 6. Modo Lista (fonte muito grande ou tela estreita) — decidido pelo dono
- O app já troca o calendário pela **Lista** com `fontScale >= 1,6` ou largura < 360 dp (`deveForcarLista`). Nesse modo, o dono quer **a mesma informação também na Lista**: o seletor e o cartão do cabeçalho valem nela, e **cada cartão de dia da Lista** ganha a **cor da categoria** (feriado roxo, férias turquesa, falta âmbar), a **sigla/bandeira do tipo do feriado** e uma **marca do período** (ex.: barra lateral) para os dias que entram na conta. Deve ficar consistente em qualquer tamanho de fonte.
- Consequência: o critério "360 dp com fonte 2.0×" vale **para a Lista** (o calendário nem aparece a 2.0×); o calendário é validado até onde ele é exibido (até ~1,5×).

## Minhas decisões (palpites que o dono não disse; conferir)

0. **Pontos levantados pela revisão de construtor, resolvidos por mim:**
   - **Origem do número do ciclo:** o Trabalhado/Saldo/Pendências do ciclo vêm do **mesmo cálculo do mês de RH aplicado ao intervalo do ciclo** (não de outra regra) e devem **bater com a tela "Histórico de Ciclos"**. Como o ciclo pode ter vários meses e passar da janela de meses carregada, o construtor decide a consulta própria (fora da janela) mantendo a mesma regra.
   - **Banco acumulado na célula/cartão:** é **o mesmo número que o painel do dia já mostra** (saldo acumulado até o dia, `saldoAcumuladoAte`); a célula não calcula outro valor. No dia de um zeramento vale o que o painel mostrar.
   - **"Sem banco de horas":** é a configuração do emprego atual sem banco ativo (a mesma que hoje impede o banco na Home). Se a escolha lembrada for "Ciclo" e o emprego não tiver banco (ou a escolha ficar inválida), o cartão cai em "Mês de RH" **sem apagar** a escolha.
   - **Escolha lembrada:** **global** (uma por usuário), aplicada ao emprego atual quando fizer sentido.
   - **Dia visível fora de qualquer ciclo** (antes do primeiro ciclo ou numa lacuna): o cartão cai em **Mês de RH** e a faixa acompanha o mês de RH.
   - **Faixa em ciclo longo:** a faixa do período atravessa quantos meses o ciclo tiver, mas só é desenhada nas células carregadas na janela (calendário contínuo); sem limite artificial.
   - **Várias marcações no mesmo dia:** a **cor de categoria** segue a precedência **Feriado > Férias > Falta**; a **sigla/bandeira do feriado** aparece sempre que houver feriado; a **faixa do período** (borda de topo) é independente da cor de fundo; **hoje** e **dia selecionado** mantêm seus contornos atuais (o contorno vence a faixa).

1. **Ciclo à vista:** no modo Ciclo, o cartão mostra o ciclo que contém o **dia visível na rolagem** e troca sozinho ao rolar para outro ciclo (mesma regra do mês de RH visível hoje).
2. **Padrão:** na primeira abertura o seletor fica em "Mês de RH"; depois, a última escolha.
3. **Sem banco de horas:** o seletor não aparece (só o mês de RH).
4. **Legenda do período** (acessibilidade): texto curto "período 11/10 a 10/11" junto ao cartão (já existe o rótulo), para não depender só da faixa colorida.
5. **Dias sem ponto, sem feriado/férias/falta:** não mostram a linha do banco; só o que for relevante para o dia.
6. **Feriado desativado** (já entregue na Lista) continua fora da grade: não ganha cor/sigla no calendário.
7. **Entrega em 4 PRs pequenos, nesta ordem:** (a) seletor + ciclo (C-02/#99, define o período que as outras partes destacam; vale no calendário e na Lista); (b) destaque do período no calendário (C-19); (c) célula do calendário (C-18: banco, tipo do feriado e cores); (d) Lista com cor de categoria, sigla do feriado e marca do período (decisão 6). Cada PR deixa a master funcionando.

## O que fica com quem construir

- Como obter o intervalo do ciclo do banco que contém o dia (a lógica de ciclos/zeramentos já existe; **não** mudar o cálculo) e como cair em "só mês de RH" quando não há banco.
- Onde guardar a escolha lembrada (DataStore/preferência existente) e como ela se relaciona com a navegação por mês.
- Nomes e estrutura dos tipos/estado novos; como o calendário recebe o intervalo do período para destacar sem recomposição excessiva (calendário contínuo, janela de meses).
- Como detectar a "fonte grande" (`fontScale`) para esconder a linha do banco; limiar exato (~1,3×) é palpite.
- Siglas e ícone de bandeira exatos, desde que sigam o tema e a regra "não depender só de cor".
- Ordem interna das tarefas de cada PR e a cobertura de testes de caracterização antes de mexer.

## Validação

- Testes JVM novos/atualizados; o cálculo de período para o mês de RH deve continuar idêntico (teste de caracterização) e o ciclo deve bater com o "Histórico de Ciclos".
- Aparelho do dono (dados reais; backup antes): conferir o cartão por mês de RH e por ciclo (zeramentos de 11/08/2021 a 11/08/2026), a faixa do período, a célula a 360 dp e a fonte 2.0×.
