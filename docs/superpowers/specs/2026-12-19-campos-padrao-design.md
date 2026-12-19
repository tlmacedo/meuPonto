# Família de campos padrão (C-87) — spec

Aprovado pelo dono em 2026-12-19 (mockup local: `docs/mockups/campos/campos-padrao.html`, fora do git).
Objetivo: **um componente por tipo de campo**, com o mesmo visual e o mesmo comportamento em todas as telas.
Este PR cria os componentes e o calendário e aplica em **uma tela-piloto (Cargo: novo/editar)**; as demais telas
trocam no C-80, uma por PR (controle em `docs/superpowers/plans/telas-padronizacao.md`).

## Regras comuns a todos os campos
- **Rótulo sempre acima do campo**, visível, sem animar para dentro da borda (decisão do dono). Texto de ajuda
  opcional abaixo; erro abaixo, em cor de erro, só para erro de regra (nunca para "use só números").
- Caixa de 52dp de altura mínima (cresce com fonte grande), raio pelo tema, borda neutra fina, borda de 2dp na cor
  de destaque com foco. Ícone à direita do tipo (catálogo `IconesApp`, 22dp). Sem cor ou raio fixos (catraca).
- **Campo que abre algo (data, período, hora, duração, seleção) é clicável em toda a área, inclusive o rótulo**,
  com `Role.Button` e uma só ação de acessibilidade; não abre teclado.
- **Alinhamento:** data, período, hora, duração, moeda e número **à direita**; texto e seleção à esquerda.
- Fonte 2.0× a 360dp: nada corta; o campo cresce em altura.

## Tipos
| Tipo | Componente | Comportamento |
| --- | --- | --- |
| Texto | `CampoTexto` | Teclado de texto; botão de limpar quando há conteúdo. |
| Número | `CampoNumero` | **Teclado numérico** (`KeyboardType.Number`); só aceita dígitos, então não há erro de "só números"; aviso opcional "Só números" no texto de ajuda. Limite de dígitos opcional. |
| Moeda | `CampoMoeda` | O usuário digita **só os números**; o campo forma o valor da direita para a esquerda com separador de milhar e duas casas decimais conforme o idioma: pt-BR `R$ 4.250,00`, en-US `$4,250.00`. Estado em centavos (`Long?`). Reaproveita/generaliza `MascaraCampo` (hoje só pt-BR). |
| Hora | `CampoHora` | Abre o seletor de hora; exibe `08:00` (pt-BR) ou `8:00 AM` (en-US). |
| Duração | `CampoDuracao` | Abre o seletor de duração; exibe `8h 12min`. |
| Data | `CampoData` | Abre o **calendário padrão**; exibe a data no formato do idioma. |
| Período | `CampoPeriodo` | Abre o **calendário padrão em modo período**; exibe `09/03/2026 – 20/03/2026`. |
| Seleção | `CampoSelecao` | Abre lista/folha de opções; seta para baixo à direita. |

## Formato de data por idioma (regra do dono)
- **pt-BR sempre com "/"**: `01/03/2026` (dd/MM/yyyy).
- **en-US sempre com "-"**: `03-01-2026` (MM-dd-yyyy).
O separador diferente deixa claro o idioma só de olhar. Idiomas sem suporte caem em pt-BR. O idioma vem do
`Locale` da configuração do app (C-88 ainda não existe; hoje o app é pt-BR).

## Calendário padrão (`CalendarioPadrao`, o mesmo em todo campo de data)
- Folha com mês e ano no topo, setas de mês anterior/próximo, grade do mês.
- **Coluna da semana à esquerda: `Wxx`**, sempre "W" + dois dígitos em qualquer idioma, fonte menor e mais apagada
  que os dias.
- **Primeiro dia da semana e numeração da semana seguem o idioma** (`WeekFields.of(locale)`): pt-BR e en-US começam
  no domingo; o Wxx de uma linha vale para todos os dias dela (decisão do dono: "segue o idioma"). O Wxx é uma
  legenda: 80% do labelSmall, numa linha só, e o tamanho dele para de crescer em 1,3× da fonte do sistema.
- Abre no dia já escolhido (ou hoje). Hoje com contorno; dia escolhido preenchido com a cor de destaque; dias de
  fora do mês apagados; feriados sublinhados quando a tela informar a lista (parâmetro opcional).
- Atalhos (chips): data única — só Hoje (dono, 2026-12-19: Ontem e Início do mês não são necessários); período — Este mês, Mês passado e, quando a tela
  informar, Ciclo do banco.
- Limites opcionais de data mínima e máxima (dias fora do limite desabilitados).
- Rodapé com linha divisória: Cancelar (texto) e Confirmar (botão cheio), numa linha só. Dentro do calendário a
  fonte para de crescer em 1,3× (dias com 44dp de altura, algarismos de largura igual, marca do dia sempre circular).
- Modo período: Início e Fim num grupo com fundo próprio e divisória, e "N dias" em destaque (aprovado em 2026-12-19).
- **Modo período:** um calendário só; 1º toque marca o início, 2º toque marca o fim e a faixa entre os dois fica
  destacada; 3º toque recomeça. Se o 2º toque for antes do início, os dois trocam de lugar. Linha com "Início",
  "Fim" e a quantidade de dias acima da grade. Ao confirmar, preenche o campo de período.

## Fora deste PR
- Trocar os campos das demais telas (C-80); migrar `OutlinedDatePicker`, `TimePickerField`, campos de duração e os
  ~17 seletores próprios.
- Textos em `strings.xml` e tradução en-US (C-88); aqui os textos dos componentes já recebem o idioma por parâmetro
  onde formatam valores.

## Testes
- JVM puros: formatação e digitação de moeda pt-BR/en-US; formato de data com "/" e "-"; número da semana e
  primeiro dia por idioma; regras do modo período (início, fim, troca, recomeço, contagem de dias).
- Tela (Roborazzi): família no Escuro 1 e no Claro, 360dp, fonte 1.0× e 2.0×; calendário de data e de período;
  Cargo: novo/editar antes e depois.
- Interação: tocar no rótulo abre o calendário; campo de número ignora letras.
