# Compartilhar horários e resumo do dia (CHM-20261110-DED31C20)

Tipo: SUPORTE (pedido de funcionalidade). Versão do chamado: 1.2.38. Data: 2026-11-15.
Tamanho: pequeno a médio (design curto).

## Intenção e por quê
O usuário precisa enviar à chefia, coordenação ou RH (por WhatsApp ou Teams) os horários batidos no dia e,
se quiser, o resumo (Trabalhado, Saldo do dia, Banco de horas), com a opção de anexar os comprovantes (fotos).
Hoje o app só compartilha foto avulsa, CSV do Histórico e documentos de férias; não há texto do dia pronto para enviar.

## Metas
- Botão de compartilhar no card Resumo do Dia, que abre uma folha com caixas de seleção:
  Horários, Trabalhado, Saldo do dia, Banco de horas, Comprovantes (fotos).
- Gerar uma mensagem de texto formatada (pt-BR) com os itens marcados e abrir o seletor do Android.
- Se "Comprovantes" estiver marcado, enviar as fotos do dia junto, na mesma ação (ACTION_SEND_MULTIPLE).
- Lembrar a última escolha das caixas entre envios.
- Os valores compartilhados são exatamente os exibidos no card (mesmo cálculo da Home).

## Não metas
- Não gerar imagem do cartão nem PDF (o espelho de ponto em PDF já existe).
- Não compartilhar vários dias nem períodos (fica para outro chamado).
- Não alterar nenhum cálculo de jornada, saldo ou banco de horas.
- Não enviar para contatos/apps específicos: usa o seletor padrão do Android.

## Antimetas
- O texto não pode mostrar um saldo diferente do card (por exemplo, o valor bruto de `ResumoDia`
  em vez do calculado com o turno em andamento).
- Nenhuma foto ou dado sai do aparelho sem o usuário confirmar no seletor do Android.

## Restrições
- Respeitar a arquitetura atual: regra de formatação no domínio/util testável sem Android;
  interface em Compose; preferência pelo repositório de preferências existente.
- Reutilizar `ComprovanteShareUtils` (FileProvider, `criarIntentCompartilhamentoMultiplo`); não duplicar.
- Gate de tamanho de arquivo do projeto: não inflar `HomeUiState`/`HomeViewModel`; usar classe extraída.
- Comentários em pt-BR e eventos de log (Timber) com ação, resultado esperado e recebido.
- Dias sem registro, dias de ausência (férias, folga, atestado) e dia em andamento precisam ter texto coerente.

## Abordagens consideradas
- **A. Botão no Resumo + folha de opções (escolhida pelo usuário).** Fica junto dos números, permite escolher
  item a item e lembra a escolha. Custo: uma folha nova de interface.
- B. Item no menu ⋮ da Home: mesmo conteúdo, mas escondido; descartada por descoberta ruim.
- C. Um toque com preferências salvas: rápido, mas não permite escolher na hora, que era o pedido.

Formato: **texto com fotos opcionais** (escolhido pelo usuário), em vez de imagem ou PDF.

## Decisões do usuário
- Formato: texto + fotos opcionais.
- Acesso: ícone de compartilhar no card do Resumo do Dia, com folha de opções.

## Mockups aprovados (2026-11-15)
- Ícone de compartilhar no cabeçalho do card Resumo do Dia (entre o alfinete e o botão de recolher), também no estilo minimizado.
- Folha "Compartilhar o dia" com data, caixas (Horários batidos, Trabalhado, Saldo do dia, Banco de horas,
  Comprovantes com contagem de fotos), prévia do texto que muda conforme as caixas e botão "Compartilhar".
  Sem fotos no dia: caixa de Comprovantes desativada com "(sem fotos)".
- Mensagem: primeira linha com o nome do usuário (decisão do dono): "Thiago — Ponto de 10/11/2026 (terça) — SIDIA".
  Depois "Horários: 08:18 - 12:29 | 13:40 - 18:05", "Trabalhado: …", "Saldo do dia: …", "Banco de horas: …".
- Turno em andamento: "13:40 - em andamento". Ausência: "Dia: Férias" (e demais itens marcados).
  Meia-noite: "22:00 - 06:00 (+1)".

## Deixado para o construtor (chamadas minhas, a conferir)
- Modelo do texto: ver mockups aprovados acima; nome do usuário vem do usuário logado (se ausente, omite o nome).
- Turno em andamento: horários mostram só a entrada, e o texto indica "em andamento".
- Turno que cruza a meia-noite: reaproveitar o marcador "+N" já usado no card.
- Com "Comprovantes" marcado e dia sem fotos: enviar só o texto, sem erro.
- Armazenamento da escolha das caixas: DataStore via `PreferenciasRepository`.
- Testes: unitários do gerador de texto (combinações de caixas, dia vazio, em andamento, meia-noite, ausência).
