# Horas Extras: períodos padrão (RH e banco) — design curto

Chamado: CHM-20261110-41305769 (SUPORTE, 1.2.38). Tamanho: pequena mudança.

## Intenção
Hoje a tela Horas Extras abre sem datas e só gera o relatório depois de escolher "De" e "Até".
O usuário quer abrir já no mês vigente do RH, continuar escolhendo datas livres e poder ver o período do banco de horas.

## Objetivos
- Abrir com De/Até = mês vigente do RH (`PeriodoRH.criarPara(hoje, versao.diaInicioFechamentoRH)`) e gerar o relatório sozinho.
- Dois atalhos acima das datas: "Mês RH" e "Ciclo do banco" (`periodoDoCicloBanco(hoje, versao)`).
- Editar uma data à mão mantém a escolha livre e desmarca os atalhos.
- Sem banco ativo ou sem data de início do ciclo, o atalho "Ciclo do banco" não aparece.

## Não objetivos / anti-objetivos
- Sem navegação anterior/próximo, sem alterar `ListarDiasComHoraExtraUseCase`, sem novo cálculo de período (reaproveitar o existente).
- Não pode abrir a tela vazia nem quebrar quando o emprego não tem versão de jornada.

## Abordagens
1. **Atalhos acima das datas (escolhida pelo dono):** simples, reaproveita os cálculos, mantém o fluxo atual.
2. Atalhos com setas anterior/próximo: mais completa, mas fora do pedido e com mais risco.
3. Só preencher na abertura: não deixa claro qual período está ativo.

## Design
- `HorasExtrasViewModel`: injeta `VersaoJornadaRepository`. No `init`, carrega o emprego ativo, busca a versão vigente (`buscarPorEmpregoEData(empregoId, hoje)`), calcula o mês RH e o ciclo do banco e define De/Até + `periodoSelecionado` (enum `MES_RH`, `CICLO_BANCO`, `PERSONALIZADO`). Sem versão: usa o mês civil e esconde o ciclo.
- Novas ações: `SelecionarPeriodo(tipo)`; `AlterarDataInicio/Fim` passam a marcar `PERSONALIZADO`.
- `HorasExtrasUiState`: `periodoSelecionado`, `cicloBancoDisponivel`.
- `HorasExtrasScreen`: linha de `FilterChip` acima dos seletores de data (tema existente).
- Logs (Timber, padrão do projeto) com período escolhido, origem e resultado da busca.
- Testes: ampliar `HorasExtrasViewModelTest` (abre no mês RH; atalho do banco; sem banco; data manual vira PERSONALIZADO; dia de fechamento ≠ 1 e virada de ano).

## Deixado ao construtor
Textos finais dos chips, posição exata e quebra em tela estreita/fonte 2.0×.
