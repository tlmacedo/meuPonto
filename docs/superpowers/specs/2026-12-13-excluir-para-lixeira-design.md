# Excluir ponto manda para a Lixeira (C-68)

## Por quê
Hoje excluir apaga o registro de vez: um engano não tem volta, e a tela Lixeira fica sempre vazia.

## Decisões do dono (2026-12-13)
- Excluir passa a mandar para a Lixeira.
- O item é apagado de vez após **30 dias** (limpeza diária).
- Diálogo com o mesmo layout e texto novo; o motivo continua obrigatório.

## Abordagens consideradas
1. **Usar a exclusão lógica que já existe** (`is_deleted`/`deleted_at`, tela Lixeira, `RestaurarPontoUseCase`). Sem migração. **Escolhida.**
2. Tabela separada de excluídos: isola as consultas, mas exige migração e refaz a Lixeira.

## Comportamento
- **Excluir** (Home e tela de edição, pelo mesmo caso de uso): marca o ponto, move a foto para a lixeira de imagens,
  audita com o motivo e recalcula o dia. Se a gravação falhar, a foto volta ao lugar.
- **Restaurar:** a foto é achada pelo id do ponto (o ponto guarda o caminho original); recalcula o dia; respeita os
  5 minutos (C-65).
- **Comprovante repetido:** o hash de um ponto que está na lixeira não bloqueia um registro novo. Restaurar depois
  segue a regra dos 5 minutos.
- **Gerenciador de Comprovantes** não lista fotos de pontos na lixeira.
- **Limpeza:** uma vez por dia, remove de vez pontos e fotos com mais de 30 dias na lixeira.
- **Continuam definitivos:** "apagar dados anteriores a uma data", substituição na importação e exclusão de emprego.

## Diálogo
Título "Mover para a Lixeira", ícone de lixeira, texto "Você pode restaurar este registro pela Lixeira, em
Configurações, por 30 dias.", botão "Mover". Demais elementos como hoje. Antes × depois em captura antes do merge.
A tela de edição usa o mesmo diálogo, com motivo.

## Testes
- Banco Room em memória: com um ponto ativo e um na lixeira, **todas** as leituras de ponto ignoram o excluído.
- Excluir → restaurar com arquivos reais em pasta temporária: ponto, foto e caminho voltam.
- Comprovante repetido, limpeza de 30 dias (29 fica, 31 sai), recálculo nas duas direções.
- Aparelho com backup: excluir, restaurar, e o bloqueio dos 5 minutos (fecha o C-65).

## Fora do escopo
Redesenho da tela Lixeira (entra na padronização visual das telas) e o C-66.
