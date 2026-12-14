# Travas de registro de ponto (C-59 a C-61)

**Estado:** aprovada pelo dono em 2026-12-13.

## Objetivo

Impedir que um ponto entre duas vezes, perto demais de outro ou no dia errado. Pedido do dono em 2026-12-13.

## Como é hoje

- Nada verifica duplicado nem proximidade, em nenhum caminho.
- Comprovante único: a hora lida é aplicada ao dia aberto na tela e a data lida é ignorada; com "validar comprovante"
  ligado, data diferente recusa a foto. Vários comprovantes: todos entram no dia da tela.
- O registro por localização (`GeofenceWorker`) grava direto no repositório, sem passar pelo caso de uso.

## Abordagens consideradas

1. **Regra no domínio, consultada por todo caminho que grava ponto (escolhida).** Vale para tela, comprovante,
   widget, relógio e localização.
2. Verificar só no modal. Menor, mas widget, relógio, comprovante e localização continuariam livres.
3. Restrição única no banco. Só pega o mesmo minuto, exige migração e falha com dados já existentes.

## C-61: intervalo mínimo de 5 minutos (decidido: bloquear sempre)

- Um ponto não é gravado se outro, do mesmo emprego e não excluído, estiver a **menos de 5 minutos**. Exatamente
  5 minutos é permitido. O mesmo minuto é o caso de duplicado.
- A comparação usa data e hora reais, sem segundos, e inclui os dias vizinhos (virada da meia-noite).
- A regra é um objeto único no domínio (como `ComentarioHoraExtraRegra`).
- Registro manual e comprovante: diálogo "Ponto não registrado" com o tipo, a hora e o dia do ponto em conflito.
  O modal continua aberto para mudar o horário.
- Widget e relógio: não registram e mandam abrir o app, com o motivo.
- Localização: não grava; só registra no log o horário pretendido e o do ponto em conflito.
- Vários comprovantes: a regra vale também entre eles; o resumo diz quantos foram recusados e por quê.
- **Edição (decidido pelo dono):** a regra vale quando a data ou a hora muda, ignorando o próprio ponto. Editar só outros campos de um
  par antigo já próximo continua permitido.
- Fora da regra: importação (PontoFácil), restauração de backup e pontos já gravados. A restauração da
  lixeira passou a respeitar a regra (C-65, decisão do dono em 2026-12-13).

## C-60: data do comprovante (decidido: perguntar e usar a data lida)

- Data lida igual à do dia da tela, ou não lida: segue como hoje.
- Data diferente: diálogo com as duas datas e a hora lida, "Registrar em <dia do comprovante>" ou "Cancelar".
  Substitui a recusa atual e vale com "validar comprovante" ligado ou não. As validações de nome e CNPJ não mudam.
- Data do dia seguinte ao da tela: três saídas: "Saída da jornada de <dia da tela>" (mesmo efeito de "Do dia
  seguinte"), "Ponto do dia <data lida>" ou "Cancelar".
- Data no futuro: não registra; avisa que a data lida parece errada.
- Vários comprovantes: uma confirmação única que lista os que têm data diferente.
- Depois de registrar em outro dia, a Home avisa em qual dia o ponto entrou.

## C-59: registro em dia anterior (decidido: faixa e botão bastam)

Nada além do que já está em `2026-12-13-redesenho-home-design.md`: faixa "Registro do dia anterior" e botão com a
data. Entra no PR 2 do redesenho.

## Entrega

Um PR próprio com C-61 e C-60, antes do PR 2 do redesenho da Home.

## Validação

- Testes JVM da regra: mesmo minuto, 4 e 5 minutos, antes e depois, virada da meia-noite, outro emprego, ponto
  excluído, edição do próprio ponto.
- Testes de cada caminho de gravação: registro, sem UI, localização, edição e vários comprovantes.
- Testes da decisão de data do comprovante: igual, anterior, dia seguinte, futura e ausente.
- Aparelho, com backup: bloqueio por proximidade e comprovante de outro dia.
- Capturas dos diálogos, inclusive com fonte 2.0×.
