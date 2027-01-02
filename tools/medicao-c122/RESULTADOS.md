# Resultados das medições da C-122 (desenho D)

- **Datas da coleta:** 30/12/2026, 31/12/2026 e, só a P18, também 01/01/2027.
- **API 36:** `emulator-5580`, imagem `meuponto_phone` (android-36.1, x86_64, com contorno do kernel).
- **API 26:** `emulator-5582`, `medicao_c122_api26` (Android 8.0.0, x86_64, sem contorno).
- **Aparelho do dono:** SM-S948B, API 37, 31/12, das 19:50 às 20:04. Só M1, M2, M3 e M4. Nenhum resultado abaixo fecha
  a medição: falta o resto do aparelho, inclusive a M7.
- **Fontes:** `.superpowers/coleta-c122-2026-12-31/`. Nomes dos emuladores e dados do Mac vêm do relatório do agente
  (`.superpowers/c122-relatorio-medicoes-2026-12-31.md`).
  - API 36: `resultado-emulator-5580-completo-2026-12-31-com-controle-quente.jsonl` (498 linhas). As 433 primeiras são
    iguais às da coleta de 30/12.
  - API 36, série fria 2 e controle quente 2: linhas 500 a 538 de
    `resultado-emulator-5580-completo-2026-12-31-segunda-serie.jsonl` (a linha 497 tem bytes nulos).
  - API 26: `resultado-emulator-5582.jsonl` (210 linhas). **As linhas 147 a 164 são a tentativa inválida do portão**
    (iguais às do arquivo com `invalida` no nome) e ficam fora de todas as contagens.
- **Tarde de 31/12** (`.superpowers/c122-relatorio-medicoes-2026-12-31-parte2.md`), com apelido nas citações:

| Apelido | Arquivo | Uso |
| --- | --- | --- |
| 26-A | `resultado-emulator-5582-2026-12-31-150330.jsonl` | só M6 (as linhas S15b têm defeito) |
| 26-B | `resultado-emulator-5582-2026-12-31-150543.jsonl` | S15 ampliada |
| 26-C | `resultado-emulator-5582-2026-12-31-150901.jsonl` | M9 `corrida` e M12 |
| 26-D | `resultado-emulator-5582-2026-12-31-151024.jsonl` | M9 `corrida` e M4 fria |
| 26-E | `resultado-emulator-5582-2026-12-31-152257.jsonl` | M9 `corrida` |
| 36-A | `resultado-emulator-5580-2026-12-31-153732-sem-nulos.jsonl` | M6, S15, M9 e M12 |
| 36-B | `resultado-emulator-5580-2026-12-31-160636.jsonl` | M4 fria, série extra |
| 36-C | `resultado-emulator-5580-2026-12-31-161743.jsonl` | M4 quente de controle |

  Também valem `corrida-emulator-*.jsonl`, `corrida-dumpsys-*.txt`, as cópias `*-androidx.work.workdb` e
  `terminal-*.txt`.
- **Noite de 31/12** (`.superpowers/c122-relatorio-medicoes-2026-12-31-parte3.md`). Os arquivos do emulador estão só em
  `tools/medicao-c122/coleta/`, no worktree `c122-medicoes`. Os do aparelho estão só em
  `.superpowers/coleta-c122-2026-12-31/`.

| Apelido | Arquivo | Uso |
| --- | --- | --- |
| ST-36 | `sem-trabalho-emulator-5580-2026-12-31-191822/linhas.jsonl` | M9 sem trabalho, API 36 |
| ST-36L | `sem-trabalho-emulator-5580-2026-12-31-200607/linhas.jsonl` | M9, só inicializa e prazos separados |
| ST-36N | `sem-trabalho-emulator-5580-2026-12-31-195409/linhas.jsonl` | M9, número mantido, API 36 |
| ST-26 | `sem-trabalho-emulator-5582-2026-12-31-202932/linhas.jsonl` | M9 sem trabalho, API 26 |
| ST-26N | `sem-trabalho-emulator-5582-2026-12-31-211108/linhas.jsonl` | M9, número mantido, API 26 |
| C-36S | `corrida-emulator-5580-2026-12-31-195628.jsonl` | M9 `corrida` repetida com SIGKILL |
| P-36, P-26 | `parada-emulator-*-191117` e `*-202205`, arquivo `linhas.jsonl` | S7-S8 no disco |
| V-36 | `resultado-emulator-5580-2026-12-31-191034.jsonl` | S15, versão 99 |
| V-26 | `resultado-emulator-5582-2026-12-31-202117.jsonl` | S15, versão 99 |
| Ap-Q | `resultado-<serial>-2026-12-31-195030.jsonl` e o `terminal-*` de mesmo nome | aparelho, quente |
| Ap-F | `resultado-<serial>-2026-12-31-195617.jsonl` e o `terminal-*` de mesmo nome | aparelho, fria |

- **"Linha N"** sem prefixo é o arquivo principal da API 36 (o da manhã). "26: linha N" é o arquivo da API 26 da manhã.
  Referências à tarde sempre levam o apelido ("36-A: linha N").

## Resumo

| Medição | Pergunta | API 36 | API 26 | Aparelho (API 37) |
| --- | --- | --- | --- | --- |
| M1 | Dá para sincronizar pasta? | medido, n=4 pastas | medido, n=4 pastas | medido, n=4 pastas (a de `no_backup` foi lida direto do aparelho) |
| M2 | Renomeia sem copiar? | medido, n=72 e 8 séries | medido, n=72 e 8 séries | medido, n=72 e 8 séries |
| M3 | Renomear sobre destino existente? | medido, n=15 | medido, n=15 | medido, n=15 |
| M4 | Quanto dura a troca? | medido, n=39 frias | medido, n=10 frias e 10 quentes | medido, n=5+5 quentes e 2+2 frias |
| M5 | Reabre sem sobreposição? | medido, n=40 | não medido (a spec não pede) | falta |
| M6 | `attachBaseContext` vem antes? | medido, n=6 | medido, n=3 com as bibliotecas (e 3 sem vê-las) | falta |
| M7 | Quem grava em `files/datastore`? | falta (só no aparelho) | falta (só no aparelho) | falta |
| M8 | Quanto dura o preparo? | medido, n=5 por modo | não medido (a spec não pede) | falta |
| M9 | WorkManager com portão fechado? | parcial (falta tarefa de biblioteca) | parcial (mesma falta) | falta |
| P18 | Refazer o agendamento repara sem atrapalhar? | parcial (faltam os casos 5 e 6) | medido, com período encurtado | não se aplica |
| P18 curta | E uma vez por processo, 10 s depois da tela? | medido, n completo; b2 e a conclusão de h com empurrão | medido, n completo, sem ajuste | não se aplica |
| P18 revista | E só quando a tela abre? | medido em a, b1, c, e e na primeira execução de f; b2, d e parte dos reparos de f só com um empurrão além do autorizado | medido, etapas a a f | não se aplica |
| M10 | Room migra por caminho absoluto? | medido, n=1 por caso | medido, n=1 por caso | falta |
| M11 | Room abre em `attachBaseContext`? | medido, n=79 | medido, n=20 | falta |
| M12 | Notifica e abre a tela? | medido, n=2 toques | medido, n=1 toque (a spec não pede) | falta |
| S7-S8 | Tela injeta sem o `super`? | medido, n=3 voltas no disco (telas reais no PR 4) | medido, n=3 voltas no disco; a spec não pede | falta |
| S15 | Embrulho protege banco danificado? | medido, 21 casos × 3 embrulhos, n=2 voltas; versão 99 com a opção, n=3 | medido, mesma matriz | falta |

| Medição | Resultado | Consequência (spec §15.1) |
| --- | --- | --- |
| M1 | As duas formas funcionaram nas 4 pastas nas duas APIs e nas 3 pastas guardadas do aparelho. | Nada muda. Não prova durabilidade. |
| M2 | 72 de 72 ok nas duas APIs e no aparelho, mesmo inode. | O risco `EXDEV` não apareceu. |
| M3 | Igual nas duas APIs e no aparelho. | Só informa os testes. |
| M4 | Emulador: pior frio 4.944 ms (36). Aparelho: pior frio 4.283 ms interno e 5.099 ms até a tela. | Faixa "De 2 a 5 s" no tempo interno. Até a tela passou de 5 s numa volta; o dono aceitou. |
| M5 | 40 de 40 sem sobreposição; por alarme não reabriu. | A sequência da §9 (`exit`) passou na 36. |
| M6 | Sim nas partidas observadas, nas duas APIs. | A §7.1 não é derrubada no que se observou. |
| M7 | Só existe no aparelho. Há uma observação preliminar (ver M7). | Sem resposta para a linha "recriada" (§7.3). |
| M8 | Pior caso com `fsync` por arquivo: 4.937 ms (36). | Muito abaixo dos 60 s. |
| M9 | Responde `retry` e roda depois. Sem nenhum trabalho, enfileirar ou inicializar não o devolve. | Contraria o "Esperado" do plano. Vai ao dono antes do PR 3. |
| P18 | `UPDATE` e `REPLACE` devolvem o trabalho, 6 de 6 por API. `UPDATE` na partida da própria periódica a interrompeu e a deixou sem trabalho em 2 de 10 voltas (26) e 2 de 9 (36). | **Critério de parada atingido. Volta ao dono antes do PR 3.** |
| P18 curta | Nenhuma perda e nenhuma execução interrompida na regra nova, em todas as etapas. Sem a espera, na mesma bancada: 8 perdas em 20 (26) e 9 em 20 (36). | **Critério de parada não atingido.** O número de (i) foi levado ao dono em 01/01/2027: o PR 3 começa, e a colisão fica registrada como não reproduzida, com a frequência de perda não medida. |
| P18 revista | Partida sem tela: 20 de 20 boas por API, sem `UPDATE`. Tela aberta devolve o trabalho (6 de 6 e 9 de 9). Instalação nova: 3 perdas em 10 (26) e 2 em 13 (36), todas reparadas na abertura seguinte. | **Critério de parada atingido nas duas APIs: houve perda em (f). Volta ao dono antes do PR 3.** |
| M10 | Migrou 20.000 linhas, sem tocar em `databases/`. | Não precisa do plano B. |
| M11 | Abriu sempre, com contexto da aplicação nulo. | Funciona; o tempo soma na M4. |
| M12 | Nas duas APIs, a partida por alarme notificou e o toque abriu a tela. | Não precisa notificar em cada entrada da §8.3. |
| S7-S8 | A injeção simples funcionou. A tela de parada não criou arquivo nem abriu banco. | S7 sem queda; S8 nas telas reais fica para o PR 4. |
| S15 | Embrulho completo não apaga nos danos medidos. Com a opção de downgrade, a versão 99 esvazia. | Abertura conservadora sem a opção, hash antes de abrir e nenhum `-wal` ao lado. |

## M1: sincronizar pasta (linhas 1 a 4)

| Pasta | `FileChannel.force` | `Os.fsync` |
| --- | --- | --- |
| `no_backup` | ok, 2.592 µs | ok, 1.010 µs |
| `files` | ok, 1.844 µs | ok, 1.219 µs |
| `databases` | ok, 2.762 µs | ok, 4.659 µs |
| `cache` | ok, 2.126 µs | ok, 3.337 µs |

**API 26 (26: linhas 1 a 4):** igual, as 8 chamadas ok. Mais lento: de 2.413 a 16.842 µs.

**Aparelho (Ap-Q: linhas 1 a 3):** 6 chamadas ok em `files`, `databases` e `cache`, de 593 a 3.373 µs (no emulador da
API 36, nas 4 pastas, de 1.010 a 4.659 µs). **A linha de `no_backup` não está na coleta.** INFERÊNCIA: o arquivo de
resultado ainda não existia, a mensagem de erro contou como 1 linha ("Linhas já existentes no aparelho: 1" no
terminal) e o roteiro cortou a primeira linha gravada. O relatório do agente diz que `no_backup` também deu ok.

## M2: renomear entre pastas (linhas 6 a 89)

- `st_dev` igual (65080) em `no_backup`, `files`, `databases` e `cache` (linhas 6 a 9).
- 72 renomeações: 4 pastas em todos os pares de ida, arquivo e pasta, 3 formas.
- `File.renameTo` 24 ok, `Files.move(ATOMIC_MOVE)` 24 ok, `Os.rename` 24 ok.
- Nas 72: mesmo inode, origem sumiu e conteúdo igual.

Tempos, 5 idas e 5 voltas por linha, a partir de `no_backup` (mediana / pior caso, em µs):

| Item | Para | Ida | Volta |
| --- | --- | --- | --- |
| pasta com 1 arquivo | `files` | 11 / 57 | 10 / 13 |
| pasta com 1 arquivo | `databases` | 19 / 167 | 17 / 33 |
| pasta com 2.000 arquivos | `files` | 10 / 75 | 10 / 13 |
| pasta com 2.000 arquivos | `databases` | 10 / 39 | 10 / 11 |
| arquivo de 1 KB | `files` | 10 / 59 | 10 / 13 |
| arquivo de 1 KB | `databases` | 10 / 39 | 10 / 12 |
| arquivo de 50 MB | `files` | 10 / 88 | 10 / 12 |
| arquivo de 50 MB | `databases` | 10 / 51 | 10 / 74 |

A primeira ida de cada série costuma ser a mais lenta. Não há sinal de cópia.

**API 26 (26: linhas 6 a 89):** igual. `st_dev` é o mesmo nas 4 pastas (64512), 72 de 72 ok, mesmo inode e conteúdo
igual. `Files.move(ATOMIC_MOVE)` existe e funciona, e não houve `EXDEV`. Diferença só nos piores casos: a ida chegou
a 486 µs. As medianas ficaram entre 10 e 31 µs.

**Aparelho (Ap-Q: linhas 5 a 88):** `st_dev` 65100 nas 4 pastas, 72 de 72 ok, mesmo inode e conteúdo igual. Piores
casos de até 45 µs e medianas de 3 µs (no emulador da API 36, de 10 a 19 µs).

## M3: renomear sobre destino existente (linhas 91 a 105)

| Caso | `File.renameTo` | `Files.move(ATOMIC_MOVE)` | `Os.rename` |
| --- | --- | --- | --- |
| arquivo sobre arquivo | ok, substituiu | ok, substituiu | ok, substituiu |
| pasta sobre pasta vazia | ok, substituiu | ok, substituiu | ok, substituiu |
| pasta sobre pasta com arquivos | devolve `false` | `Directory not empty` | `ENOTEMPTY` |
| pasta sobre arquivo | devolve `false` | `Not a directory` | `ENOTDIR` |
| arquivo sobre pasta vazia | devolve `false` | `Is a directory` | `EISDIR` |

Nas 9 recusas nada mudou.

**API 26 (26: linhas 91 a 105):** igual à 36 nos 15 casos.

**Aparelho (Ap-Q: linhas 90 a 104):** igual ao emulador nos 15 casos.

## M4: duração da troca

Dados: 2.000 arquivos de 200 KB e banco de 50.266.112 bytes com 105.000 linhas.
`v2` entra sem migração; `v1` entra e migra. **Fria** quer dizer depois de `adb reboot` do emulador.

Em todas as 99 voltas (na 36, 10 quentes, 39 frias e 30 controles; na 26, 10 quentes e 10 frias): `ok`, `quick_check`
ok, 105.000 linhas, checkpoint `0|0|0`, versão final 2 e só `meuponto.db` em `databases/`.

Valores em ms, mediana / pior caso.

| Série (API 36) | Versão | n | total | troca (sem Room) | Room | Linhas |
| --- | --- | --- | --- | --- | --- | --- |
| Quente 30/12 | v2 | 5 | 714 / 819 | 642 / 739 | 76 / 81 | 170 a 178 |
| Quente 30/12 | v1 | 5 | 1.303 / 1.721 | 631 / 832 | 671 / 889 | 180 a 188 |
| Fria 30/12 (recuperada) | v2 | 5 | 757 / 879 | 681 / 793 | 77 / 87 | 440 a 448 |
| Fria 30/12 (recuperada) | v1 | 3 | 1.421 / 1.477 | 731 / 740 | 689 / 736 | 450 a 454 |
| Fria avulsa 31/12 | v1 | 1 | 4.417 | 2.819 | 1.598 | 456 |
| Fria 31/12, série 1 | v2 | 5 | 2.013 / 4.944 | 1.784 / 4.255 | 157 / 814 | 460 a 468 |
| Fria 31/12, série 1 | v1 | 5 | 1.485 / 3.294 | 804 / 1.197 | 713 / 2.123 | 470 a 478 |
| Controle quente 31/12, 1 | v2 | 5 | 1.033 / 1.245 | 950 / 1.152 | 80 / 104 | 480 a 488 |
| Controle quente 31/12, 1 | v1 | 5 | 1.652 / 1.701 | 910 / 1.042 | 659 / 756 | 490 a 498 |
| Fria 31/12, série 2 | v2 | 5 | 1.104 / 1.656 | 1.007 / 1.568 | 87 / 121 | série 2: 500 a 508 |
| Fria 31/12, série 2 | v1 | 5 | 1.606 / 1.732 | 917 / 940 | 708 / 814 | série 2: 510 a 518 |
| Controle quente 31/12, 2 | v2 | 5 | 1.109 / 1.274 | 1.032 / 1.197 | 77 / 78 | série 2: 520 a 528 |
| Controle quente 31/12, 2 | v1 | 5 | 1.738 / 1.816 | 1.046 / 1.155 | 646 / 691 | série 2: 530 a 538 |
| Fria 31/12, série extra | v2 | 5 | 908 / 1.551 | 831 / 1.439 | 98 / 112 | 36-B: 4 a 12 |
| Fria 31/12, série extra | v1 | 5 | 2.072 / 2.490 | 1.027 / 1.572 | 918 / 1.048 | 36-B: 14 a 22 |
| Controle quente 31/12, extra | v2 | 5 | 1.098 / 1.291 | 1.022 / 1.181 | 93 / 110 | 36-C: 2 a 10 |
| Controle quente 31/12, extra | v1 | 5 | 1.696 / 1.997 | 994 / 1.243 | 682 / 821 | 36-C: 12 a 20 |
| **Todas as frias** | v2 | 20 | 942 / 4.944 | 843 / 4.255 | 87 / 814 | |
| **Todas as frias** | v1 | 19 | 1.669 / 4.417 | 920 / 2.819 | 732 / 2.123 | |

Carga média do Mac antes de cada série extra (`terminal-*160636.txt`): 5,7 na `v2` fria e 12,2 na `v1` fria. Antes da
quente de controle era 9,0 (segundo o relatório do agente; o terminal dela não registra a carga).

### Fases, quente de 30/12 (linhas 170 a 188)

| Fase (ms) | v2 mediana / pior | v1 mediana / pior |
| --- | --- | --- |
| `ler_lista` | 55,1 / 56,6 | 52,2 / 114,7 |
| `conferir_pronto_pastas` | 191,9 / 239,7 | 188,4 / 289,5 |
| `conferir_pronto_hash_banco` | 137,8 / 158,3 | 140,9 / 141,7 |
| `mover_banco` | 5,7 / 6,7 | 4,8 / 6,9 |
| `mover_pastas` | 7,4 / 7,9 | 7,4 / 8,1 |
| `conferir_final_pastas` | 103,5 / 124,4 | 104,3 / 114,9 |
| `conferir_final_hash_banco` | 131,8 / 151,6 | 135,4 / 151,3 |
| `room_abrir_e_migrar` | 23,0 / 23,6 | 619,6 / 843,6 |
| `room_quick_check` | 50,2 / 54,9 | 43,1 / 49,0 |
| `room_leitura_dao` | 1,8 / 1,9 | 1,3 / 1,5 |
| `room_checkpoint_e_fechar` | 1,4 / 1,4 | 1,2 / 1,5 |

O pior total quente é a primeira volta com migração (linha 180). O emulador estava ligado havia 11 a 12 minutos.

### Pior caso e faixa da spec

**4.944 ms** (linha 460) continua sendo o pior caso frio já visto. Não se repetiu na série extra (pior: 2.490 ms), e a
causa não foi isolada. Cai na faixa da §15.1 "De 2 a 5 s: aceito, com a tela de abertura do sistema cobrindo". Fica a
56 ms do limite de 5 s. Acima de 5 s a spec manda voltar ao dono. No aparelho, o tempo até a tela passou desse limite
numa volta (ver "Aparelho").

### Voltas frias acima de 2 s (8 de 39)

Na série extra foram 3, todas `v1`: 2.173, 2.490 e 2.072 ms (36-B: linhas 16, 18 e 20). As 5 anteriores:

| Linha | Versão | total (ms) | Onde o tempo foi (fases) |
| --- | --- | --- | --- |
| 460 | v2 | 4.944 | `conferir_pronto_pastas` 1.881; `conferir_final_pastas` 909; `conferir_final_hash_banco` 776 |
| 456 | v1 | 4.417 | `room_abrir_e_migrar` 1.479; `conferir_pronto_pastas` 1.313; `conferir_final_pastas` 623 |
| 478 | v1 | 3.294 | `room_abrir_e_migrar` 1.124; `room_quick_check` 997; `conferir_pronto_pastas` 512 |
| 462 | v2 | 2.811 | `conferir_pronto_pastas` 1.529; `conferir_pronto_hash_banco` 336 |
| 464 | v2 | 2.013 | `room_quick_check` 787; `conferir_pronto_pastas` 313 |

- Como referência, `conferir_pronto_pastas` teve mediana de 190 ms na quente de 30/12.
- Renomear custou pouco: `mover_banco` mais `mover_pastas` chegou a 162 ms (linha 460).
- Essas 5 estão entre 13:44 e 13:55 de 31/12. A série 2 (14:21 a 14:30) ficou toda abaixo de 2 s.
- Os controles quentes de 31/12 também ficaram acima da quente de 30/12, cerca de 320 a 440 ms na mediana do total.
- Na série 1 a `v2` rodou primeiro. A tabela não permite dizer que `v2` é mais lenta que `v1`.

### Ressalvas

- Segundo o relatório do agente, o Mac estava sobrecarregado em 31/12 (`apfsd` com 140 a 200% de CPU, carga de 9 a
  14). A volta avulsa rodou com o Mac ligado havia 12 minutos.
- **A causa da lentidão não foi isolada.** SUPOSIÇÃO: a oscilação vem do Mac. Os 4.944 ms não são descartados.
- **Limite do método:** `adb reboot` esvazia o cache do Android, não o do Mac. Não é disco frio de verdade. O tempo
  que decide é o do aparelho.
- O app de medição roda `sync` antes, o que não esvazia o cache de leitura.
- A medição cobre só o caminho feliz. Não mede retomada, recusa nem abertura de banco danificado.

### API 26, troca quente (26: linhas 128 a 146)

| Versão | n | total | troca (sem Room) | Room |
| --- | --- | --- | --- | --- |
| v2 | 5 | 843 / 901 | 800 / 846 | 52 / 56 |
| v1 | 5 | 1.427 / 1.472 | 684 / 691 | 771 / 780 |

Diferenças nas medianas, contra a quente de 30/12 na 36:

- Room na `v2`: 52 ms na 26 e 76 ms na 36 (menor na 26).
- Room na `v1`: 771 ms na 26 e 671 ms na 36 (maior na 26).
- Troca na `v2`: 800 ms na 26 e 642 ms na 36 (maior na 26).
- Troca na `v1`: 684 ms na 26 e 631 ms na 36.

### API 26, troca fria (26-D: linhas pares 104 a 122)

Todas ok. Carga média do Mac antes: 5,7 (`v2`) e 7,2 (`v1`).

| Versão | n | total | troca (sem Room) | Room |
| --- | --- | --- | --- | --- |
| v2 | 5 | 930 / 984 | 879 / 930 | 49 / 53 |
| v1 | 5 | 1.831 / 1.929 | 873 / 883 | 957 / 1.045 |

### Aparelho (SM-S948B, API 37)

Mesmo código do emulador (commit `fdb356ce`, segundo o relatório do agente). Dados iguais (Ap-Q: linha 106). As 14
voltas deram `ok`, `quick_check` ok, 105.000 linhas, checkpoint `0|0|0` e versão final 2.

**Quente (Ap-Q: linhas 109 a 127), n=5 por versão, em ms, mediana / pior caso.**

| Versão | total | troca (sem Room) | Room | `TotalTime` até a tela |
| --- | --- | --- | --- | --- |
| v2 | 210 / 212 | 172 / 174 | 38 / 40 | 397 / 431 |
| v1 | 581 / 598 | 174 / 188 | 401 / 412 | 768 / 791 |

**Fria (Ap-F: linhas 2 a 8), n=2 por versão, um reinício antes de cada volta, em ms.** O `TotalTime` vem do
`am start -W` (terminal do Ap-F), casado pela ordem das voltas.

| Volta | total | troca (sem Room) | Room | `TotalTime` até a tela | Ligado havia |
| --- | --- | --- | --- | --- | --- |
| v2, 1ª | 1.004 | 920 | 83 | 1.810 | 121 s |
| v2, 2ª | 610 | 517 | 93 | 1.107 | 135 s |
| v1, 1ª | 1.816 | 649 | 1.167 | 2.497 | 65 s |
| v1, 2ª | 4.283 | 803 | 3.479 | **5.099** | 66 s |

- **5.099 ms até a tela passou do limite de 5 s da spec.** O tempo interno da mesma volta (4.283 ms) ficou abaixo.
- É o **pior visto**, com n=2. **A causa não foi isolada.** A fase `room_abrir_e_migrar` levou 3.380 ms (1.078 ms na
  outra volta `v1`), numa migração de 105.000 linhas com o aparelho ligado havia 66 s. A outra volta `v1` estava ligada
  havia 65 s e levou 1.816 ms, INFERÊNCIA: o pouco tempo ligado sozinho não explica.
- O caminho normal do desenho é o `v2`, com a migração feita no preparo: até 1.810 ms até a tela nas 2 voltas frias.
  A migração na abertura é o caso raro (app atualizado durante uma Parada).
- **DECISÃO DO DONO (31/12), segundo o relatório do agente:** aceitar o tempo e começar o PR 1. O risco vai para o
  teste com lembrete real do PR 5.

**Sobras em `databases/`.** No aparelho, depois do checkpoint e de fechar, ficam `meuponto.db-wal` e `meuponto.db-shm`
ao lado do `.db` nas 14 voltas (campo `sobrou_em_databases`). No emulador fica só o `.db`. O `-wal` tinha 0 byte,
segundo o relatório do agente (a coleta guarda só os nomes). O relatório diz que o passo 7 do preparo já cobre isso:
exige `-wal` e `-journal` ausentes ou vazios e remove os auxiliares.

**Integridade, segundo o relatório do agente:** app de medição desinstalado; `meuponto.db` e `-wal` do Meu Ponto com os
mesmos hashes de antes; backup não restaurado; o dono abriu o app e está normal.

## M11: Room em `attachBaseContext` (dentro da M4)

Não tem linha própria. São as fases `room_*` das linhas da M4, todas com `applicationContext_nulo: true`.

- **API 36:** 79 aberturas (quentes, frias e controles). Pior caso frio: 814 ms sem migração e 2.123 ms com.
- **API 36, quente de 30/12:** 76 / 81 ms sem migração e 671 / 889 ms com (mediana / pior caso).
- **API 26, quentes:** 10 aberturas. Room em 52 / 56 ms sem migração e 771 / 780 ms com.
- **API 26, frias:** 10 aberturas (26-D). Room em 49 / 53 ms sem migração e 957 / 1.045 ms com.

## M5: reinício (linhas 125 a 165)

| Forma | Voltas com linha | Nascer (ms) mediana / pior | Tela (ms) mediana / pior |
| --- | --- | --- | --- |
| `startActivity+exit` | 20 de 20 | 92 / 123 | 398,5 / 512 |
| `startActivity+kill` | 20 de 20 | 90 / 124 | 399 / 474 |
| `alarme+exit` | 0 | sem dado | sem dado |

- Nas 40: `antigo_ainda_vivo` falso, trava livre e `pid` novo.
- Nos arquivos de eventos, o processo novo sempre começa depois da morte do antigo: folga de 7 a 25 ms.
- `alarme+exit`: ver "Achados".
- O vídeo `m5-reinicio.mp4` (6,7 s) mostra o app reabrindo com outro `pid` (17679, 17885, 18106). É posterior ao
  `.jsonl` e não soma no n acima.

## M6: ordem da partida (linhas 107, 109, 111)

Nas 3: `cria Application`, `attachBaseContext` (contexto da aplicação nulo), provedores, `onCreate`, tela.
O primeiro provedor é o de medição; depois Firebase, AdMob, ML Kit, `androidx.startup` e `FileProvider`.
As outras 51 listas de partida do arquivo (M9, S7-S8, M12-alarme) também têm `attachBaseContext` antes do
primeiro provedor.

**API 26 (26: linhas 107, 109, 111):** `attachBaseContext` vem antes do provedor de medição (`initOrder` 200, segundo o
relatório do agente). Essa rodada não registrou os provedores das bibliotecas.

**Tarde, n=3 por API.** `attachBaseContext` vem antes de todos os provedores nas 6 partidas.

| API | Ordem observada depois de `attachBaseContext` | Linhas |
| --- | --- | --- |
| 26 | medição, AdMob, Firebase, ML Kit, `FileProvider`, `androidx.startup`, final | 26-A: 1, 3, 5 |
| 36 | medição, Firebase, AdMob, ML Kit, `androidx.startup`, `FileProvider`, final | 36-A: 1, 3, 5 |

A ordem muda entre as APIs. **Não contar com a ordem entre provedores de mesmo `initOrder`.**

## M7: bibliotecas em `files/datastore`

A medição continua por fazer. Só se mede no aparelho, no app real.

Dado preliminar, segundo o relatório do agente (não está na coleta): depois de um reinício, o Meu Ponto subiu sozinho e
mexeu em `files/datastore`, em arquivos do Firebase e no `-shm`.

## M8: duração do preparo (linhas 189 a 203)

2.001 arquivos, 438 MB (base 1.048.576), 5 rodadas por modo.

| Modo | Mediana (ms) | Pior caso (ms) |
| --- | --- | --- |
| sem `fsync` | 2.142 | 4.110 |
| `fsync` por arquivo | 4.590 | 4.937 |
| `fsync` em lote no fim | 2.756 | 2.808 |

O pior caso sem `fsync` é a primeira rodada (linha 189). O disco do emulador não representa o do aparelho. Não foi
medido na API 26.

## M9: WorkManager com o portão fechado (linhas 205 a 419)

Há quatro blocos no arquivo. Só o segundo serve para dizer que a mesma tarefa sobrevive e roda depois.

| Bloco (linhas) | Respostas com portão fechado | Depois de abrir | Estado final |
| --- | --- | --- | --- |
| Portão, rodada 1 (205 a 247), contaminada | `pronto` 3 `retry`; `aplicando` 4 `retry` | 4 `success`, tentativa 0 | todas ENQUEUED, 0 tentativas |
| Portão, rodada 2 (261 a 304), limpa | `pronto` 4 `retry`; `aplicando` 4 `retry` | 4 `success`, tentativa 2 | avulsa SUCCEEDED (3); periódica ENQUEUED (0) |
| Corrida, fechado em `aplicando` (305 a 380), 5 voltas | 10 `retry`, tentativa 0 | não se aplica | ENQUEUED, 1 tentativa |
| Corrida, controle aberto (381 a 419), 5 voltas | 10 `retry` da tarefa real | não se aplica | ENQUEUED, 1 tentativa |

- Rodada 2, com portão fechado: 2 tarefas (avulsa e periódica), tentativas 0 e 1, depois ENQUEUED com 2.
- Nenhuma queda registrada. O `success` vem com o serviço injetado.
- Não coberto: tarefa de biblioteca e o descarte do `GeofenceWorker` (P9).
- O roteiro força os trabalhos quando não vêm sozinhos.
  Nas rodadas da manhã, qual foi o caso só saía no terminal e não foi guardado.

**API 26 (26: linhas 171 a 208):** 1 ciclo com `pronto` e 1 com `aplicando`.

- Portão fechado: cada tarefa (avulsa e periódica) respondeu `retry` duas vezes, nas tentativas 0 e 1. Ficou ENQUEUED
  com 2 tentativas (171 a 178 e 193 a 200).
- Portão reaberto: `success (injetado)` na tentativa 2. A avulsa ficou SUCCEEDED (3) e a periódica ENQUEUED (0) (183 a
  186 e 205 a 208).
- Igual à rodada 2 da 36. Nenhuma linha `ERRO`. Segundo o relatório do agente, não houve FATAL EXCEPTION nem ANR.
- As linhas 147 a 164 ficam de fora: segundo o relatório do agente, o `am kill` sem usuário não matava o processo.

### Rodada limpa do portão na 36 (36-A: linhas 261 a 300, n=1 por estado)

- Em `pronto` e em `aplicando`: `retry` nas tentativas 0 e 1, depois ENQUEUED com 2.
- Portão reaberto: `success (injetado)` na tentativa 2. A avulsa ficou SUCCEEDED e a periódica ENQUEUED.
- **Vieram sozinhos:** a 1ª resposta dos dois estados e o `success` de `aplicando`.
- **Foram forçados:** a 2ª resposta dos dois estados e o `success` de `pronto` (`terminal-*153732.txt`).

### `corrida`: o que sobra no JobScheduler depois do `retry`

Duas tarefas respondem `retry` quase juntas, com 2 trabalhos agendados. Nunca sobrou 0.

| API | Portão fechado: sobrou só 1 | Portão aberto: sobrou só 1 |
| --- | --- | --- |
| 26 | 5 de 14 voltas | 2 de 14 voltas |
| 36 | 5 de 5 voltas | 5 de 5 voltas |

- Um dos dois trabalhos **some do `JobScheduler`**, com o portão fechado ou aberto.
- No banco do WorkManager, a tarefa sumida segue **ENQUEUED sem trabalho do sistema**. Visto nas 15 cópias do banco.
- Foram 17 perdas. **15 voltas foram acompanhadas** por 90 s sem abrir o app: nas 15, as duas tarefas voltaram a
  rodar. As outras 2 (26-D) não foram acompanhadas.
- Intervalo entre as duas respostas: de 2 a 15 ms nas 17 voltas com perda; de 35 a 73 ms nas 21 sem perda.
- SUPOSIÇÃO: corrida interna do WorkManager 2.11.1; o sobrevivente acorda o processo e resgata o outro.
- **Não medido:** a frequência com tarefas reais. O caso sem nenhum trabalho está em "Nenhum trabalho sobrevive".
- **Forma de matar:** essas voltas usaram `am kill`. Na 36 foram repetidas 5 com o portão fechado e SIGKILL (a forma
  de matar é a que o relatório do agente informa): sobrou 1 trabalho em 5 de 5, e as duas tarefas rodaram nos 90 s sem
  abrir o app em 5 de 5 (C-36S).
- **Sem causa conhecida:** na 36, a mesma tarefa rodou duas tentativas com 0,17 a 0,32 s de intervalo, apesar do recuo
  de 10 s, com o app aberto (4 casos: 36-A: linhas 342/344, 360/365, 378/380 e 396/398; portão em `aplicando`).
- `apos_abrir` não se compara entre rodadas (26-C e 26-D não têm a espera de 90 s).

### Nenhum trabalho sobrevive

**Isto contraria o "Esperado" da Tarefa 0.1 do plano e vai ao dono antes do PR 3.**

- **Enfileirar uma tarefa com o portão aberto NÃO devolve o trabalho às outras.** O WorkManager só as entrega ao
  processo vivo. Se ele continuar vivo, rodam no prazo. Se morrer antes, não rodam.
- **Só inicializar o WorkManager também NÃO devolve.**

"Trabalho" é o trabalho no JobScheduler para a tarefa antiga. Em cada volta há 2 tarefas antigas (avulsa e periódica).
São 3 voltas por caso, com cerca de 2 min de observação. "0 de 6" lê-se: 6 tarefas antigas, nenhuma.

| Caso | API 36: trabalho / rodaram | API 26: trabalho / rodaram | Linhas (36; 26) |
| --- | --- | --- | --- |
| Enfileira 1 nova, processo vivo | 0 de 6 / 6 de 6, em 64 a 65 s | 0 de 6 / 6 de 6, em 67 s | ST-36 1 a 57; ST-26 1 a 54 |
| Igual, prazos das antigas 20 s distantes | 0 de 6 / 6 de 6, em 64 a 65 e 84 a 85 s | 0 de 6 / 6 de 6, em 66 a 67 e 86 a 87 s | ST-36L 57 a 111; ST-26 55 a 108 |
| Enfileira 1 nova, processo morto antes do prazo | 0 de 6 / 0 de 6 | 0 de 6 / 0 de 6 | ST-36 58 a 117; ST-26 109 a 168 |
| Só inicializa o WorkManager (rodada limpa) | 0 de 6 / 0 de 6 | 0 de 6 / 0 de 6 | ST-36L 1 a 56; ST-26 169 a 222 |
| Partida que termina com o portão fechado | 0 de 6 / 0 de 6, nada enfileirado | 0 de 6 / 0 de 6, nada enfileirado | ST-36 175 a 231; ST-26 223 a 276 |
| Só inicializa, depois de morte por `am kill` | 6 de 6 em 2 a 3 s / 6 de 6 | 0 de 6 / 0 de 6 | ST-36 232 a 286; ST-26 277 a 331 |

ST-36 é a rodada com número órfão (ver "Achados"); ST-36L é a rodada limpa.

- O tempo até rodar é o recuo do app de medição (75 s; 95 s na periódica separada). A tarefa nova rodou na hora.
- **Como o estado foi produzido:** as duas antigas respondem `retry` com o portão fechado; o app chama o
  `Scheduler.cancel` do próprio WorkManager (cancela o trabalho e apaga o número); o portão abre; o processo morre por
  SIGKILL. Sem `force-stop`.
- **Semelhança com a perda real:** nas 84 tarefas, todas as colunas de `workspec` são iguais antes e depois. Segundo o
  relatório do agente, contra as 20 cópias de perda natural da `corrida` nada difere fora horários, recuo, atraso e
  dados, e as duas perdas se comportaram igual.

**Achados.**

- **Número mantido recria.** Esvaziando só o JobScheduler, a inicialização recria o trabalho (n=1 volta por API). Na 36
  só uma das tarefas tinha número, e só o trabalho dela voltou (ST-36N: linhas 1 a 4). Na 26 voltaram os dois.
- **Número órfão.** Na rodada com sobra do número de uma tarefa já terminada, "só inicializa" rodou as antigas, 6 de 6
  (ST-36: linhas 118 a 174). Com a poda, não rodou (ST-36L). Os casos "Enfileira" e "morto" da 36 vêm da rodada ST-36.
- **`am kill` na API 36 conta como parada forçada.** O WorkManager grava "force-stopped, rescheduling" e reagenda tudo.
  SUPOSIÇÃO, por leitura de bytecode da 2.11.1 (relatório do agente): a 26 usa outro teste e por isso não reagenda.
- **Periódica pode voltar a ficar sem trabalho** depois de rodar. No caso "nova" com prazos juntos, ficou sem trabalho
  para o período seguinte em 4 de 4 voltas na 36 (a 4ª é de uma rodada anterior, `...-190757`) e em 1 de 3 na 26. Com
  prazos separados ganhou trabalho em 6 de 6. Causa vista no log: o trabalho novo é criado e o cancelamento da execução
  anterior o apaga em seguida.
- SUPOSIÇÃO: no app real, com recuos de horas, o processo quase sempre morreria antes do prazo (caso "processo morto").

## P18: refazer o agendamento devolve o trabalho e não impede a tarefa? (spec §15.1)

**Veredito: critério de parada atingido nas duas APIs. A P18 volta ao dono antes do PR 3.**

- `UPDATE` e `REPLACE` **devolvem** o trabalho perdido, nas duas APIs (6 de 6 cada). `KEEP` não devolve (0 de 12 tarefas por API).
- `UPDATE` repetido **não muda o prazo**. Mas, quando o próprio trabalho da periódica inicia o processo, o `UPDATE` dessa partida **pode
  interromper a execução e deixar a tarefa sem trabalho no sistema**: 2 de 10 voltas na 26 e 2 de 9 na 36. Sem `UPDATE`, nenhuma.
- Numa dessas voltas, na 26, a tarefa nem começou.

Nenhum contorno foi tentado. Rodado em 31/12/2026 e 01/01/2027 com `p18.py`, WorkManager 2.11.1, processo sempre morto por SIGKILL.

### Casos 1 a 3: trabalho sumido, processo morto, mesma tarefa reenfileirada

Uma política por volta, 6 voltas por política e API (1 do piloto e 5 da série), todas válidas. Cada volta só vale se, antes da partida, as duas
tarefas estão `ENQUEUED`, sem trabalho no `dumpsys jobscheduler`, sem número no banco do WorkManager e sem processo, e se não houve "parada forçada".
"Voltou" é o trabalho no `dumpsys` já com o processo morto de novo. "Rodou" é a execução num processo novo, iniciado depois dessa morte.

| Caso | API | Política | Tarefa | n | Trabalho voltou | Rodou | Atraso sobre o prazo |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 26 | `UPDATE` | periódica | 6 | 6 de 6 | 6 de 6 | 0,2 a 14,9 s |
| 1 | 36 | `UPDATE` | periódica | 6 | 6 de 6 | 6 de 6 | 8,1 a 51,5 s |
| 2 | 26 | `REPLACE` | avulsa | 6 | 6 de 6 | 6 de 6 | 0,1 a 0,2 s |
| 2 | 36 | `REPLACE` | avulsa | 6 | 6 de 6 | 6 de 6 | 34,1 a 34,6 s |
| 3 | 26 | `KEEP` | as duas | 12 | 0 de 12 | 0 de 12 | não se aplica |
| 3 | 36 | `KEEP` | as duas | 12 | 0 de 12 | 0 de 12 | não se aplica |

- A tarefa não reenfileirada da mesma volta nunca teve o trabalho de volta (0 de 12 por API). Às vezes rodou, de carona no processo iniciado pela outra.
- O atraso da 36 aparece também no controle sem `UPDATE` (abaixo). O `JobScheduler` da 36 agrupa trabalhos prontos e pode segurá-los por até
  31 min (`max_non_active_job_batch_delay_ms=1860000`). Atribuir a ele o atraso é leitura do `dumpsys`, não medição isolada.

### Caso 4, tarefa em espera depois de `retry`

Espera de 120 s, 4 partidas pela tela com `UPDATE` dentro dela, cada uma seguida de SIGKILL. O controle é uma cópia do app ao lado, sem partidas
e sem `UPDATE`. A execução nasce do próprio trabalho, e essa partida também faz `UPDATE`, como faria o app.

| API | Grupo | n | Começou | Concluiu para o WorkManager | Ficou com trabalho para o período seguinte |
| --- | --- | --- | --- | --- | --- |
| 26 | `UPDATE` | 10 | 9 de 10 | **8 de 10** | **8 de 10** |
| 26 | controle | 10 | 10 de 10 | 10 de 10 | 10 de 10 |
| 36 | `UPDATE` | 9 | 9 de 9 | **7 de 9** | **7 de 9** |
| 36 | controle | 9 | 9 de 9 | 9 de 9 | 9 de 9 |

- **O prazo não mudou** em nenhuma partida pela tela (diferença de 0 ms), e o trabalho estava lá depois de todas.
- Ficou fora 1 volta da 36 (série 1, volta 5): em 90 s o sistema não soltou o trabalho nem do controle. A espera passou a 240 s na série 2.
- As perdas: 26, série 1, voltas 1 e 3; 36, série 1, volta 3, e série 2, volta 4. A série 2 da 26 não teve nenhuma.
- **O que o log mostra nas quatro:** o sistema entrega o trabalho; o `UPDATE` o cancela e cria outro; a entrega do novo também é cancelada e a
  execução é interrompida (`WorkerStoppedException`); o WorkManager conta mais uma tentativa, agenda outro trabalho e o apaga logo em seguida
  ("Scheduling work ID" e, de 4 a 30 ms depois, "Cancelling work ID"). Fim: `ENQUEUED`, 2 tentativas, sem trabalho e sem número.
- Nas quatro o processo ainda estava vivo nesse momento: a morte pelo roteiro veio segundos depois e não é a causa.
- "Concluiu" se lê no banco: tentativas zeradas e período somado. Em 3 das 4 perdas o código da tarefa começou, mas a execução não foi contada.

### Casos 4, 5 e 6 por vários períodos, API 26

**Período encurtado para 120 s** (o mínimo real é 15 min; só o valor foi trocado no pedido). Sete cópias do app, cada uma com o seu processo.
8 períodos cada, sem contar a primeira execução.

| Caso | Quando o `UPDATE` da partida sai | Rodou | Começou 2 vezes | Sem trabalho para o seguinte | Atraso: mín., mediana, máx. |
| --- | --- | --- | --- | --- | --- |
| 4, controle | não há | 8 de 8 | 0 | 0 | 0,1 / 0,1 / 2,2 s |
| 4, sadia, 33 partidas a mais | ordem natural | 8 de 8 | 1 | 0 | 0,1 / 5,8 / 9,7 s |
| 5 | ordem natural (antes, 8 de 8) | 8 de 8 | 2 | 0 | 0,1 / 1,0 / 8,8 s |
| 5 | antes, com `onCreate` segurado 1,5 s | 8 de 8 | 0 | 0 | 1,5 / 6,6 / 9,7 s |
| 5 | com a tarefa rodando (atraso de 2 s) | 8 de 8 | 0 | 0 | 0,1 / 0,1 / 4,8 s |
| 5 | depois de a tarefa terminar (atraso de 4 s) | 8 de 8 | 0 | 0 | 0,1 / 0,6 / 7,8 s |
| 6, duas de prazos juntos | ordem natural | 8 de 8 cada | 2 (uma delas) | 2 (uma delas) | 0,0 / 0,2 / 7,6 s |

- **Caso 4 sadio:** o prazo gravado não mudou em 33 de 33 partidas. O atraso mediano foi maior que o do controle; a causa não foi isolada.
- **Caso 5:** nenhuma perda em 32 períodos. **Isto não desfaz o caso 4 em espera:** a mesma partida perdeu o trabalho lá. É uma corrida; n=8 por
  ordem é pouco para dizer que não acontece. Quem começou 2 vezes terminou 1: a primeira execução foi interrompida.
- **Caso 6:** 3 perdas contando a primeira execução, as 3 reparadas na partida seguinte. Na 36, 2 perdas na primeira execução, as 2 reparadas.

### O que não foi medido

- **Casos 4 (sadia), 5 e 6 na API 36:** tentados duas vezes, sem resultado. O sistema quase não soltou os trabalhos, nem os do controle: 0 períodos
  na primeira rodada; na segunda, com `min_ready_*_jobs_count=1`, 1 período em 4 das 7 cópias e 0 nas outras 3. As duas ordens da S23 na 36
  só têm a evidência do caso 4 em espera.
- **Período real de 15 min:** não rodado, porque o critério de parada já tinha sido atingido.
- **Frequência no app real**, com as cinco periódicas e partida mais lenta: não medida.
- **Se a partida seguinte repara a perda do caso 4 em espera:** não medido ali; só no caso 6.
- **Descartadas:** as pastas `...-invalida-morte-precoce`. O vigia do roteiro matava processos recém-nascidos. Corrigido antes das rodadas acima.

**Coletas:** `p18-perda-*`, `p18-espera-*` e `p18-periodos-*`, em `coleta/` e em `.superpowers/coleta-c122-2026-12-31/`. Cada pasta tem `linhas.jsonl`, o logcat
contínuo e, a cada passo, o `dumpsys` e o banco do WorkManager.

## P18 revista (reparo ao abrir a tela)

Spec, revisão 10, §15.1. Rodada em 01/01/2027, da 01h47 às 03h25, com `p18_revista.py`, WorkManager 2.11.1 e `lifecycle-process` 2.9.4 (a
versão que o build resolve). Uma periódica por cópia do app, morte sempre por SIGKILL.

App em `bc9a8729`; o roteiro foi corrigido durante a rodada (último em `56028e67`).

**Veredito contra o critério da spec, por API. Nenhuma das duas passou: critério de parada atingido nas duas, pela perda em (f).**

- **API 26: n completo nas seis etapas, sem ajuste no sistema.** Em (a) a (e), nenhuma linha da coluna "Volta ao dono se" aconteceu. Em (f) aconteceu: houve perda.
- **API 36: completa só em (a), (b1), (c), (e) e no desfecho da primeira execução de (f).** Em (a), (b1), (c) e (e), nenhuma linha de "Volta ao dono se" aconteceu. Em (f) aconteceu: houve perda. **(b2) e (d)
  só chegaram ao n com um empurrão no `JobScheduler` que vai além do ajuste da primeira medição**, o único autorizado para esta rodada. Sem aceitar
  esse empurrão, as duas são "não medidas", e pela spec célula não medida volta ao dono. Decidir se ele vale não cabe a este documento.
- **Houve perda em (f), a instalação nova: 3 de 10 na 26 e 2 de 13 na 36.** As 5 foram reparadas na abertura seguinte. **Critério de parada
  atingido nas duas APIs:** a §15.1 manda voltar ao dono com qualquer perda em (b) ou em (f), mesmo reparada em (d). O PR 3 não começa antes da
  decisão dele. Na 36 foram 13 voltas, 3 além das 10 pedidas; nas 10 primeiras, que são o n da spec: 3 boas, 5 interrompidas
  com trabalho e 2 perdas. Este documento não registra o motivo das 3 voltas a mais.
- **(f) tem um desfecho que a tabela da spec não prevê:** a primeira execução é interrompida e não é contada, mas o trabalho fica. Somando as
  perdas, a primeira execução não foi contada em 9 de 10 voltas na 26 e em 8 de 13 na 36.
- **Limite de (d) e da S25:** toda reabertura foi feita antes do prazo da tarefa, e a tarefa ficou boa depois, numa execução sem tela. Reabrir com o prazo já
  vencido, provavelmente o caso comum no uso real, não foi medido.

### Resultado por etapa

| Etapa | O que conta | n da spec | API 26 | API 36 |
| --- | --- | --- | --- | --- |
| a, regra nova | ficou boa, sem `UPDATE` na partida | 20 | **20 de 20** | **20 de 20** |
| a, regra antiga (controle da bancada) | ficou boa / sem trabalho | não fixado | 3 de 20 / 17 perdas | 5 de 20 / 14 perdas |
| a, sem agendamento (controle) | ficou boa | não fixado | 6 de 6 | 5 de 5 |
| b1, tela pedida entre 2 s antes do prazo e a entrega | perdas | 10 | 0 de 10 | 0 de 10 |
| b2, tela pedida até 3 s depois de o processo nascer | perdas | 10 | 0 de 25; 4 interrompidas com trabalho | 0 de 10; nenhuma interrompida (com empurrão) |
| c, com reparo | trabalho voltou e ficou boa | 6 | **6 de 6** | **9 de 9** |
| c, só com `KEEP` (controle) | trabalho voltou ou rodou | 6 | 0 de 6 | 0 de 8 |
| d, perdas de (f) | ficou boa depois de uma abertura | 5, somadas | 3 de 3 | 2 de 2 (1 com empurrão) |
| d, perdas produzidas pelo roteiro | ficou boa depois de uma abertura | 5, somadas | 6 de 6 | 6 de 6 (com empurrão) |
| e, abrir / girar / sair e voltar / voltar com estado salvo | `UPDATE` 1 / 0 / 1 / 1 e prazo igual | 10 | **10 de 10** | **10 de 10** |
| f, instalação nova | boa de primeira | 10 | 1 de 10 | 5 de 13 |
| f, instalação nova | interrompida, com trabalho | 10 | 6 de 10 | 6 de 13 |
| f, instalação nova | perda | 10 | **3 de 10** | **2 de 13** |

"Boa" é concluir, pelo banco do WorkManager, e ter trabalho no `dumpsys jobscheduler` para o período seguinte. "Perda" é `ENQUEUED`, sem trabalho e
sem número. "Interrompida, com trabalho" é a execução cortada pelo `UPDATE` que conta uma tentativa e continua agendada.

### S24: confirmada na amostra

- **Partida iniciada pelo trabalho, sem tela, não dispara `ON_START`:** 0 em 98 processos iniciados pelo `SystemJobService` na API 26 e 0 em 76 na 36, somando todas as
  coletas, inclusive as voltas inválidas. Todos gravaram a linha da partida, então a ausência não é falta de registro. Nenhum fez `UPDATE` pela tela.
- **Toda tela aberta disparou `ON_START`:** 410 de 410 processos com tela na 26 e 393 de 393 na 36, inclusive com estado salvo.
- **Girar não repete:** em 10 de 10 ciclos por API a tela foi recriada duas vezes no mesmo processo, com 0 `ON_START` e 0 `UPDATE`.

Vale para o app de medição, com uma tela `ComponentActivity`. O app real não foi medido, nem partida por
alarme, receptor, mensagem ou widget: aqui, partida sem tela é só a iniciada pelo trabalho.

### Notas por etapa

- **(a)** São 20 cópias em 5 voltas por API (na 26, mais uma volta inválida), cada volta com 4 cópias da regra nova, 4 da antiga e 1 controle. Cada cópia conta como uma volta; as 4 dividem o mesmo
  controle. O prazo não mudou em nenhuma das 160 aberturas por API (80 da regra nova e 80 da antiga). Na 36, uma das 15 voltas ruins da regra antiga
  foi interrompida e manteve o trabalho; as outras 14 foram perdas. A regra antiga perdeu muito mais do que na primeira medição (2 em 10); há mais
  cópias nascendo juntas, e a causa da diferença não foi isolada.
- **(b)** Na maior parte das voltas a tela chegou longe do instante crítico. O `UPDATE` começou antes de a tarefa começar em 5 das 25 voltas de b2 na
  26 e em 2 das 10 na 36. Das 5 da 26, 4 foram interrompidas. Zero perdas aqui não quer dizer que não aconteça: (f) é a mesma corrida, sempre no
  instante crítico, e perde.
- **(b), depois da interrupção:** as 2 da série 2 da 26 foram acompanhadas e concluíram sozinhas, 2 de 2. As 2 da série 1 não foram acompanhadas.
- **(c)** Na 26, 3 com tela nova e 3 com estado salvo. Na 36, 3 e 6: uma volta do controle veio sem estado salvo e a forma foi repetida inteira. Os
  trabalhos devolvidos rodaram em processo novo, sem tela.
- **(d)** Em todas, a tela foi reaberta antes do prazo da tarefa. **Abrir o app com o prazo já vencido não foi medido**: nesse caso o `UPDATE`
  agenda para já, com a tela na frente, e cai na mesma situação de (f).
- **(f)** Na 26, 10 voltas; na 36, 10 mais 3 extras. A tela fica 8 s aberta e o processo morre. O log da perda da volta 5 na 26, o único lido linha a linha, mostra a mesma sequência da primeira medição: o `KEEP` inicia a tarefa, o
  `UPDATE` a cancela e cria outro trabalho, a entrega é interrompida, e o WorkManager agenda de novo e apaga em seguida. O código da tarefa começou em
  todas as voltas, e nas interrompidas a execução não foi contada. Comparação na mesma bancada: a primeira execução só com `KEEP`, em dados
  zerados, não foi interrompida em nenhum dos preparos (117 na 26 e 90 na 36).
- **(f), depois da interrupção:** na 26, 6 de 6 concluíram sozinhas, sem abrir o app. Na 36, 5 de 6. Na volta 2
  o sistema não soltou o trabalho em 300 s; ele continuava agendado quando a volta acabou, e a conclusão não foi observada.

### Ajuste na API 36

- **Sem ajuste nenhum:** (a), (b1), (c), (e) e a primeira execução da volta 1 de (f).
- **Com o ajuste da primeira medição** (`min_ready_cpu_only_jobs_count` e `min_ready_non_active_jobs_count` em 1): o fim do reparo da volta 1 de (f), cujo trabalho
  estava pronto e parado havia cerca de 5 min, e a volta 2. Na volta 2 ele não bastou: 300 s sem soltar. Foi a única tentativa só com ele.
- **Com empurrão, novo nesta rodada** (`empurrar_api36.sh`): trocar um dos dois valores entre 1 e 2 a cada 2 s. Dependem dele (b2) inteira, a (d) produzida, o
  reparo da volta 8 de (f) e os "concluiu sozinha" de (f) a partir da volta 3. (b2) e (d) não foram tentadas sem ele.
  Ele também estava ligado nas primeiras execuções de (f) da volta 4 em diante; ali o app estava na frente, e não se mediu se ele muda o desfecho.
- A (c) da 36, que parte do mesmo estado da (d) produzida, ficou boa em 9 de 9 sem ajuste nenhum.
- Também foi tentado zerar `max_cpu_only_job_batch_delay_ms` e `max_non_active_job_batch_delay_ms`. O sistema recusou a escrita, e não se insistiu.
- Tudo desfeito no fim, conferido no `dumpsys`: os mínimos voltaram a 3 e 5.

### O que é só leitura

- **O mecanismo da perda em (f):** lido no log de uma perda, a da volta 5 na 26. As outras 4 não foram lidas linha a linha.
- **Que foi o `UPDATE` que interrompeu as execuções:** pela ordem no log de uma volta interrompida, e porque só com `KEEP` não houve nenhuma interrupção nos preparos.
- **Que o empurrão só faz o sistema reavaliar a fila, sem forçar trabalho:** inferido do efeito em tentativas manuais e em (b2), (d) e (f). O código do
  sistema não foi lido.
- **Por que a regra antiga perdeu mais do que na primeira medição:** hipótese, não isolada.

### O que não foi medido

- O app real, com as cinco periódicas juntas e a partida mais lenta (conferência do PR 3).
- O `REPLACE` das filas avulsas na partida iniciada por elas (conferência do PR 4), e os backups e a consulta de chamados (P19).
- Reabrir o app depois de uma perda com o prazo já vencido. *Medido depois, na medição curta, etapa (g), com perda produzida pelo roteiro.*
- O período real de 15 min de ponta a ponta: o pedido é o real, mas cada volta acompanha uma execução só.

### Coletas descartadas e coletas válidas

- Descartadas, com o motivo no nome: `p18r-a-emulator-5582-...-020257-invalida-telas-sobrepostas` (uma tela aberta por cima da outra não chega a criar o
  processo) e `p18r-a-emulator-5580-...-020833-interrompida-espera-curta` (as quatro aberturas não cabiam em 180 s; a 36 passou a 270 s).
- Na série 1 de (a) da 26, a volta 4 é inválida: o relógio do emulador se afastou do relógio do computador e o roteiro não viu as linhas. As 4 cópias da
  regra nova ficaram boas, mas não contam. O desvio passou a ser medido a cada 20 s, e a série 2 completou as 20.
- **Não somar logcats entre pastas:** roteiro morto no meio deixou o `adb logcat` gravando na pasta antiga. Aconteceu só em
  `p18r-a-emulator-5580-...-020833-interrompida-espera-curta`, que vai até 03h22. As contagens da S24 tiram as
  repetições.
- Coletas: `p18r-*` em `tools/medicao-c122/coleta/` e em `.superpowers/coleta-c122-2027-01-01/`. Cada pasta tem `linhas.jsonl`, `terminal.txt`, o logcat
  contínuo e, a cada passo, o `dumpsys` inteiro e o banco do WorkManager.

## P18, medição curta (reparo uma vez por processo, com espera)

Spec, revisão 11, §15.1. Rodada em 01/01/2027, das 16h24 às 18h55, com `p18_curta.py`, as duas APIs ao mesmo tempo. App em `7aef47f5`; o roteiro foi
corrigido durante a rodada (último em `ea16cc64`). `KEEP` em
`Application.onCreate`; `UPDATE` só no primeiro `ON_START` do processo, 10 s depois. Uma periódica por cópia, morte por SIGKILL 15 s depois do pedido.

**Veredito contra o critério da spec: critério de parada NÃO atingido, em nenhuma das duas APIs.** (f), (b), (e), (g) e (h) chegaram ao n, todas em "Passa se".
Não houve perda em (b), nem em (f), nem em nenhuma outra etapa com a regra nova. Três ressalvas acompanham o veredito:

1. **(d) não teve caso.** Nenhuma perda apareceu, então nada foi reaberto. O reparo em si foi medido em (g) e (h), com perda produzida pelo roteiro.
2. **Na API 36, (b2) inteira e a conclusão de (h) são "com empurrão"**, permitido pela P21. O resto da 36 e toda a 26 são sem ajuste.
3. **(i) quase não provocou a colisão que queria medir** (ver abaixo). O "0 em 20" dela não mostra que a colisão é inofensiva. Pela spec, o número vai ao dono antes do PR 3 (levado em 01/01/2027; ver "O que falta").

### Resultado por etapa

"Perdas" e "interrompidas" contam todas as voltas feitas, inclusive as que ficaram fora da janela. "Boa" é a mesma definição da P18 revista.

| Etapa | API | n pedido | n obtido | Boas | Interrompidas com trabalho | Perdas | Reparadas em (d) | Empurrão |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| f, regra nova | 26 | 20 | 20 | **20** | 0 | **0** | sem caso | não |
| f, regra nova | 36 | 20 | 20 | **20** | 0 | **0** | sem caso | não |
| f, controle sem espera | 26 | 20 | 20 | 1 | 11 | 8 | não reabertas | não |
| f, controle sem espera | 36 | 20 | 20 | 5 | 6 | 9 | não reabertas | não |
| b1, tela até 2 s antes do prazo | 26 | 10 | 10, de 15 feitas | **10** (e as 5 fora) | 0 | **0** | sem caso | não |
| b1, o mesmo | 36 | 10 | 12, de 20 feitas | **12** (e as 8 fora) | 0 | **0** | sem caso | não |
| b2, tela até 3 s depois de o processo nascer | 26 | 10 | 10 | **10** | 0 | **0** | sem caso | não |
| b2, o mesmo | 36 | 10 | 10 | **10** | 0 | **0** | sem caso | **sim, a volta inteira** |
| g, prazo vencido, regra nova | 26 | 10 | 10 | **10** | 0 | 0 | sem caso | não |
| g, o mesmo | 36 | 10 | 10 | **10** | 0 | 0 | sem caso | não |
| h, espera cortada, regra nova | 26 | 3 | 6 | **6** | 0 | 0 | sem caso | não |
| h, o mesmo | 36 | 3 | 3 | **3** | 0 | 0 | sem caso | **sim, só na conclusão** |
| i, colisão provocada (fora do critério) | 26 | 20 | 20 | 20 | 0 | 0 | sem caso | não |
| i, o mesmo | 36 | 20 | 20 | 20 | 0 | 0 | sem caso | não |

| Etapa | n pedido | API 26 | API 36 |
| --- | --- | --- | --- |
| e: `UPDATE` ao abrir / girar / sair e voltar / voltar com estado salvo | 10 | 1 / 0 / 0 / 1 e prazo igual, **10 de 10** | **10 de 10** |
| g, controle só com `KEEP`: voltou a ter trabalho ou rodou | 10 | 0 de 11 | 0 de 10 |
| h, controle só com `KEEP`: voltou a ter trabalho ou rodou | 3 | 0 de 5 | 0 de 3 |
| b, controle sem agendamento: rodou | por volta | 5 de 5 | 6 de 6 (os 2 de b2 com empurrão) |

O pedido saiu de 10.001 a 10.030 ms depois do `ON_START` em todas as voltas contadas.

### Notas por etapa

- **(f)** Nas 40 voltas da regra nova, a primeira execução terminou antes do pedido: de 147 a 338 ms depois do `ON_START` na 26 e de 175 a 481 ms na 36. **S26 confirmada na
  amostra**, só para a tarefa vazia deste app. O controle perdeu, então a bancada reproduz a perda. As perdas e interrompidas do controle não foram reabertas nem acompanhadas.
- **(b)** Nas voltas contadas, a tarefa já tinha terminado quando o pedido saiu: 20 de 20 na 26 e 22 de 22 na 36. As 13 de b1 fora da conta (5 e 8) têm a entrega a
  mais de 4 s do `ON_START`: **o prazo venceu com a tela já aberta, o sistema não entregou o trabalho nos segundos seguintes, e o trabalho só foi entregue de 19 a 74 ms depois do pedido (a tarefa rodou de 26 a 95 ms depois dele),
  executada pelo próprio `UPDATE`** (geração 1 nas 13; nas contadas, 0). Todas ficaram boas.
  Em três voltas de b1 (uma contada) o log tem um `onStopJob`. Ele vem depois do `SUCCESS`, quando o próprio WorkManager agenda o período seguinte: não é interrupção.
- **(g)** O prazo tinha vencido havia mais de 2 min nas cópias com reparo e mais de 1 min no controle. Nenhuma rodou antes do pedido; todas rodaram com a tela na frente, sem interrupção.
- **(h)** O processo morreu de 3,4 a 6,6 s depois do `ON_START`, sem nenhum `UPDATE`. A segunda abertura devolveu o trabalho, com o mesmo prazo, e a tarefa rodou em processo novo, sem tela.
  Nenhuma abertura medida foi lida como parada forçada pelo WorkManager.
  Na 26 foram 6, porque um preparo do controle falhou e a volta foi repetida com todas as cópias.
- **(e)** Sair e voltar deu `ON_START` e nenhum `UPDATE`, como a regra pede.

### (i): o que ela mostra e o que não mostra

| | API 26 | API 36 |
| --- | --- | --- |
| Prazo já vencido e trabalho não entregue: o `UPDATE` executou a tarefa | 10 | 7 |
| Pedido antes do prazo: o `UPDATE` reagendou e ela rodou no prazo | 10 | 11 |
| Entrega antes do pedido | 0 | 2, cerca de 1 s antes do pedido, já terminadas quando ele saiu |
| Distância entre a entrega ou o início e o pedido | 27 a 1.012 ms depois | de 1.156 ms antes a 1.195 ms depois |
| Execução em andamento quando o pedido saiu | **nenhuma** | **nenhuma** |

- As 40 voltas cumprem a regra da spec (entrega ou início a no máximo 2 s do pedido). Em 10 delas o prazo caiu fora do alvo de 9 a 11 s depois do `ON_START` (de 8,8 a 11,2 s). **Mas em nenhuma o `UPDATE` pegou uma entrega em curso**, a sequência das perdas antigas.
- Com o alvo em 9 e 9,5 s, a entrega deveria vir antes do pedido. Veio em 2 das 16 voltas. Nas outras o sistema não entregou o
  trabalho com a tela aberta, e quem executou a tarefa foi o `UPDATE` (geração 1). Por que o sistema não entregou não foi isolado.
- Na API 26, em 7 das 10 voltas de "pedido antes do prazo" não há entrega do sistema registrada: a tarefa começou cerca de 10 ms depois do prazo.
- O que dá para dizer: nesta bancada e com este método, a colisão no fim da espera não aconteceu com a tela aberta em 40 tentativas. Não dá para dizer com que frequência ela perde quando acontece.

### Empurrão na API 36

- **(b2):** tentada antes sem ele, 5 de 5 trabalhos não saíram nos 32 s que o roteiro esperava; saíram sozinhos de 34 a 82 s depois do prazo. Não é impossível sem ele: é tarde demais para o tempo limite do roteiro (prazo mais 32 s), que não é a janela da etapa na spec (essa conta a partir do nascimento do processo e do `ON_START`). Com mais espera e mais espaço entre os prazos das cópias, é provável que a (b2) desse voltas válidas sem empurrão; isso não foi tentado. Depois da correção do roteiro, as 10 contadas rodaram todas com ele, ligado do preparo até o fim do controle da volta: **a (b2) da API 36 não tem nenhuma volta contada sem empurrão**.
- **(h):** ligado 60 s depois do prazo, só para a conclusão. As duas aberturas e a volta do trabalho ao sistema foram sem ele.
- **(f), (b1), (e), (g) e (i):** nunca ligado.
- Depois de cada uso, e no fim, a lista de ajustes do `jobscheduler` voltou vazia (registrado nas coletas). O estado antes da rodada não ficou registrado nas coletas.

### O que não foi medido, e limites

- **A etapa (d)**, por falta de perda. **A frequência de perda da colisão no fim da espera**, pelo motivo acima.
- O app real: cinco periódicas juntas, com trabalho de verdade e rede, e partida mais lenta. A tarefa daqui é vazia e há uma só por cópia.
- Processo congelado durante a espera; tarefa que depende de rede; partida por alarme, receptor, mensagem ou widget; aparelho físico.
- Zero em 20 não prova que a perda é impossível. Os dois emuladores rodaram juntos no mesmo computador.

### Coletas

- Válidas, em `tools/medicao-c122/coleta/` e em `.superpowers/coleta-c122-2027-01-01-curta/` (fora do git), todas `p18c-<etapa>-emulator-<porta>-2027-01-01-<hora>`:
  - API 36: e `162621`, f `164356`, b1 `170022`, b2 `173706`, g `174934`, h `182120`, i `183320`.
  - API 26: e `182152`, f `163408`, b1 `165041`, b2 `170603`, g `171637` e `183910`, h `174510`, i `180346`.
- As contagens são a saída de `contar_curta.py` sobre essas pastas, guardada em `contagem-curta.txt`.
- **Pilotos, fora das contas:** e `162419` (36) e `162413` (26), f `162621` (26) e b1 `162716` (26). Nenhum teve perda na regra nova.
- **Abortadas:** e da 26 (`1633-abortada-adb-vazio`: o adb devolveu uma leitura vazia do relógio) e b2 da 36 (`172658-interrompida-pidof`: o roteiro não reconhecia o processo recém-nascido;
  a volta 1 dela é a tentativa sem empurrão; não há foto final, mas o logcat mostra `SUCCESS` nas cópias p1 a p7, sem tela aberta e sem `UPDATE`, ou seja, sem perda). O roteiro foi corrigido nos dois casos e as etapas foram refeitas inteiras.
- Em (g) na 26, o preparo de uma cópia falhou cinco vezes: o WorkManager leu "parada forçada" e devolveu o trabalho tirado. O roteiro passou a tirar de novo, e a amostra que faltava veio da
  pasta `183910`, com mais um controle.

## M10: Room por caminho absoluto (linhas 113 e 114)

- Migração 1 para 2 ok, 20.000 linhas, 137 ms. Com o banco aberto havia `.db`, `-shm` e `-wal`.
- Depois do checkpoint (`0|0|0`) e de fechar, só `meuponto.db` (9.519.104 bytes).
- O banco oficial seguiu respondendo com o dado que estava só no `-wal`. Nada mudou em `databases/`.
- Fora da pasta ficou um arquivo de trava vazio em `cache/.../meuponto.db.lck`.
- Migração que falha: `IllegalStateException`, a cópia ficou na versão 1 com as 500 linhas, o oficial respondeu.

**API 26 (26: linhas 113 e 114):** igual. Migração ok com 20.000 linhas em 170 ms, só `meuponto.db` depois de fechar
(9.519.104 bytes), sobrou o mesmo `.lck` vazio. A que falha preservou a versão 1 e as 500 linhas.

## M12: notificar com o portão fechado (linhas 207 a 432)

- API 36: 54 chamadas de `notify`: 26 em `attachBaseContext` e 28 em `onCreate` sem `super`. Todas `ok` e permitidas.
- 4 partidas por alarme com linha própria (252, 259, 424, 430).
- Toque: 1 tela aberta, em processo novo (linha 432, `pid` 17526, portão `aplicando`).
- `m12-gaveta.png` e `m12-gaveta-as_duas.png`: um grupo com 2 avisos "Restauração parada", um de cada ponto.
- `m12-gaveta-so_oncreate.png`: um aviso só, "onCreate sem super", "Toque para abrir a tela de parada".
- `m12-toque.png`: tela "Restauração parada: aplicando".
- As imagens são da partida por alarme. Na partida por tarefa há só o `notify` sem erro.
- **API 26 (26: linhas 165 a 196):** 10 chamadas de `notify`, 5 em `attachBaseContext` e 5 em `onCreate` sem `super`,
  todas `ok` e permitidas. Vieram da etapa do portão. Não houve partida por alarme nem toque nessa rodada.
- **Etapa `aviso` repetida à tarde, 1 toque por API** (26-C: linhas 24 a 37; 36-A: linhas 301 a 314). Nas duas APIs a
  partida por alarme notificou e o toque abriu a tela em processo novo.

## S7-S8 (linhas 216, 238, 274, 296)

Com o portão fechado (`pronto` 2 vezes, `aplicando` 2 vezes), a tela com Hilt abriu e recebeu o serviço.
`onCreate` voltou antes do `super` e o processo seguiu. O serviço é trivial e não é nenhuma das três telas reais.
Nessa rodada não se conferiu criação de arquivo nem abertura de banco.

**API 26 (26: linhas 180 e 202):** igual, com `pronto` e com `aplicando`, 1 vez cada.

### No disco (P-36 e P-26)

3 voltas por combinação, com `TelaParada` e com a tela do Hilt (Room montado e não aberto). Cada volta compara o disco
com a tela aberta e depois do processo morto.

| Estado do app | API 36 | API 26 |
| --- | --- | --- |
| Já usado | nada mudou | nada mudou |
| Pastas limpas antes | só nasceu `files/profileInstalled` (24 bytes), nas 6 listagens de cada tela | nada mudou |

- **A tela de parada não cria arquivo do app nem abre banco:** nenhum `.db`, `-wal`, `-shm` ou `-journal` novo, e nenhum
  banco entre os descritores abertos.
- Controle positivo: abrindo o banco de propósito, a listagem e os descritores o acusaram.
- INFERÊNCIA pelo nome: `profileInstalled` é da `androidx.profileinstaller`.
- **Limite:** as três telas reais do Meu Ponto ficam para o PR 4.

## S15: banco danificado

**Resposta direta:** com o embrulho completo e **sem** `fallbackToDestructiveMigrationOnDowngrade`, **nenhum dos 20
danos apaga ou esvazia o arquivo**, e **banco vazio não passa** na conferência. **Com a opção, a versão 99 esvazia o
banco** (ver o fim desta seção). **Quatro tipos de banco errado passam.** É limite do `quick_check`, não do embrulho.
A defesa é conferir o hash antes de abrir e não haver `-wal` ao lado (spec §7.3).

"Não apaga nem esvazia" não é "fica igual": com o completo, o `-wal` antigo altera o arquivo, o `-wal` próprio
estragado perde 100 linhas, e o arquivo de 0 byte ou ausente termina com 12.288 bytes.

Matriz ampliada (36-A: linhas 8 a 259; 26-B: linhas 2 a 253): 20 danos ou callbacks que lançam e 1 controle, 3
embrulhos, `allowDataLossOnRecovery` falso e verdadeiro, 2 voltas. São 252 linhas por API. As duas voltas concordam, e
as duas APIs deram o mesmo resultado nas 126 combinações (só o texto das mensagens do SQLite muda).

Embrulhos: **nenhum** é o padrão do Room; **só `onCorruption`** é o de 30/12; **completo** é o da spec §7.4 (também
`onCreate` que lança e `allowDataLossOnRecovery` forçado a falso).

Tabela com `allowDataLossOnRecovery` falso (o do Room). O banco tinha 5.000 linhas (5.100 com o `-wal` próprio).
"Intacto" é o mesmo SHA-256 do arquivo principal no fim.

| Dano | Nenhum | Só `onCorruption` | Completo | `quick_check` com o completo |
| --- | --- | --- | --- | --- |
| controle, sem dano | passou, intacto | igual | passou, intacto | ok |
| arquivo todo é lixo | abriu com 0 linhas, 200.000 para 24.576 bytes; só o cabeçalho reprovou | falhou, intacto | falhou, intacto | não chega |
| resto da página 1; página 5 em diante; cortado ao meio | **esvaziou e a conferência passou com 0 linhas** | falhou, intacto | falhou, intacto | não chega |
| folha da tabela com lixo ou zerada | `quick_check` acusou; a leitura seguinte **apagou** o arquivo | abriu, recusado, intacto | abriu, recusado, intacto | acusa: `Page 297: btreeInitPage() returns error code 11` (na 36, `Tree 4 page 297`) |
| folha do índice com lixo | igual; apagado já no `COUNT` do DAO | abriu, recusado, intacto | abriu, recusado, intacto, 5.000 linhas | acusa: página 300, mesmo erro (na 36, `Tree 5 page 300`) |
| texto de uma linha trocado | **passou, dado errado** | igual | **passou, dado errado** | ok |
| índice incoerente com a tabela (2 casos) | **passou** | igual | **passou**, tabela certa | ok (`integrity_check` acusa) |
| `-wal` do banco antigo ao lado | **passou, dado errado**, arquivo alterado | igual | **passou, dado errado**, arquivo alterado | ok |
| `-wal` do próprio banco estragado | **passou, 100 linhas somem** | igual | **passou, 100 linhas somem** | ok |
| `user_version` zerado, dados inteiros | passou, arquivo alterado | igual | falhou, intacto | não chega |
| `user_version` 99 | falhou, intacto | igual | falhou, intacto | não chega |
| arquivo de 0 byte ou ausente | criou banco vazio (`quick_check` ok); só o cabeçalho reprovou | igual | falhou; sobra arquivo de 12.288 bytes | não chega |
| `onOpen` lança (`IllegalState` ou `SQLite`) | falhou, intacto | igual | falhou, intacto | não chega |
| `onCreate` lança, versão zerada (2 casos) | falhou, intacto | igual | falhou, intacto | não chega |

- **`allowDataLossOnRecovery` verdadeiro** (o Room não usa): "só `onCorruption`" esvaziou nos quatro danos antigos
  (arquivo todo, página 1, página 5 em diante, cortado) e no `onOpen` com `SQLiteException`. "Nenhum" também esvaziou
  nesse `onOpen`. "Completo" não perdeu nada.
- **Tempos com o completo:** de 1 a 5 ms quando abre; de 502 a 518 ms quando a abertura falha.
- **Rodada de 30/12** (linhas 116 a 123; 26: linhas 116 a 123): os quatro danos antigos, sem embrulho e com "só
  `onCorruption`". O resultado bate com a matriz. Tempos: 11 a 522 ms sem embrulho e 505 a 509 ms com.

Ressalvas:

- O `-wal` "antigo" veio de cópia do mesmo banco. É o caso mais favorável a passar.
- Do arquivo de 12.288 bytes só se mediu o tamanho.
- A matriz acima foi medida **sem** `fallbackToDestructiveMigrationOnDowngrade`, que o `DatabaseModule` usa.
- O catálogo declara Room 2.6.1. Segundo o relatório do agente, em execução os dois apps usam `room-runtime` 2.7.0 e
  `sqlite-framework` 2.5.0.

### Versão 99 com `fallbackToDestructiveMigrationOnDowngrade`

`dropAllTables = true`, como no `DatabaseModule.kt`. 3 voltas, `allowDataLossOnRecovery` falso e verdadeiro, mesmo
resultado nas duas APIs (V-36 e V-26: linhas 2 a 73).

| Embrulho | Com a opção | Sem a opção |
| --- | --- | --- |
| Nenhum | esvaziado | falhou, arquivo intacto |
| Só `onCorruption` | esvaziado | falhou, arquivo intacto |
| Completo | **esvaziado** | falhou, arquivo intacto |

Esvaziado: de 5.000 para 0 linhas e de 2.408.448 para 24.576 bytes, já na abertura. **A conferência passa mesmo assim.**
O embrulho completo sozinho não barra. Quem barra é a abertura conservadora **não usar a opção** (primeira diferença da
§7.4).

## Achados que pedem atenção

1. **S15: quatro tipos de banco errado passam, mesmo com o embrulho completo:** texto trocado, índice incoerente,
   `-wal` antigo ao lado e `-wal` próprio estragado (36-A: linhas 60, 66, 72, 78 e 84). A defesa é o hash antes de abrir
   e não haver `-wal` ao lado.
2. **S15: sem embrulho o banco se perde.** Nos 4 danos de 30/12 vira vazio e passa no `quick_check` já na primeira
   abertura (linhas 116, 118, 120, 122). Na tarde, 3 deles passaram a conferência inteira com 0 linhas; o arquivo todo
   de lixo só foi reprovado pelo cabeçalho. A spec §7.4 descreve o banco vazio "na abertura seguinte". Com folha
   danificada, o `quick_check` acusa, mas a leitura seguinte apaga o arquivo (36-A: linhas 38, 44 e 50).
3. **S15: com `fallbackToDestructiveMigrationOnDowngrade`, a versão 99 esvazia o banco** mesmo com o embrulho completo,
   e a conferência passa (V-36 e V-26). A abertura conservadora não pode usar a opção.
4. **Versões: o catálogo declara Room 2.6.1 e roda 2.7.0** (segundo o relatório do agente).
5. **S15 e M4: abertura de banco danificado custa cerca de 500 ms** quando falha. A M4 não mede esse caminho.
6. **M9: um trabalho some do `JobScheduler` depois do `retry`** e a tarefa fica ENQUEUED sem trabalho do sistema. Sem
   nenhum trabalho sobrevivente, nem enfileirar outra tarefa nem inicializar o WorkManager o devolve. Vai ao dono antes
   do PR 3.
7. **M9: a mesma tarefa rodou duas tentativas em 0,17 a 0,32 s,** apesar do recuo de 10 s. Causa não conhecida.
8. **M9: a rodada 1 está contaminada.** O pedido de agendar foi executado de novo em processos nascidos pela tarefa
   (linhas 212, 221, 234, 243), o que reagendou tudo. Por isso há 0 tentativas depois de `retry` (213, 214, 235,
   236), avulsa ENQUEUED depois de `success` (222, 244) e só 3 respostas em `pronto` (209 a 211). A causa não está
   na coleta. Vale a rodada 2 (261 a 304).
9. **M5: `alarme+exit` não reabriu o app.** Sem linha no `.jsonl`. Em `m5-eventos-alarme+exit.txt`, o `pid` 8828
   nasce às 23:30:16.932, morre às 23:30:18.606 e não há outro início até o arquivo ser gravado, às 23:32:56.
   A causa não foi gravada. A spec §9 não usa alarme; não usar alarme como reforço sem investigar.
10. **M4: o pior caso frio é 4.944 ms (linha 460),** a 56 ms do limite de 5 s. Foram 8 voltas acima de 2 s em 39. A
    causa não foi isolada. No aparelho, uma volta fria `v1` levou 5.099 ms até a tela (4.283 ms internos), acima do
    limite. O dono aceitou e o risco vai para o teste do PR 5.
11. **M4: sem reinício do emulador o total também chega perto de 2 s:** 1.721 ms (linha 180) e 1.997 ms (36-C: linha
    12). Na 26 fria, 1.929 ms.
12. **M3: arquivo sobre arquivo e pasta sobre pasta vazia substituem sem erro,** mesmo com `ATOMIC_MOVE`
    (91 a 96). A troca não pode contar com o sistema para proteger esses destinos. Vale também na 26 e no aparelho.
13. **Aparelho: sobram `-wal` e `-shm` ao lado do banco depois de fechar.** No emulador não. O preparo precisa tratar
    os dois. Segundo o relatório do agente, o passo 7 já cobre (exige `-wal` e `-journal` ausentes ou vazios e remove os
    auxiliares).
14. **M9: na API 36, `am kill` é lido como parada forçada** e o WorkManager reagenda tudo. Teste de perda de trabalho
    precisa matar com SIGKILL.
15. **M9: a periódica pode voltar a ficar sem trabalho** depois de rodar (4 de 4 na 36 e 1 de 3 na 26, no caso "nova"
    com prazos juntos).

Sem impacto no desenho:

- **M2:** `cache` tem grupo e modo diferentes (linha 9) e mesmo assim renomeou. A S3 não se manifestou.
- **M10:** sobrou o `.lck` vazio em `cache/` (linha 113), já previsto na spec.

## O que falta

- **Aparelho:** tudo menos M1 a M4: M5, M6, M7, M8, M9, M10, M11, M12, S7-S8 e S15. A M11 tem tempos dentro da M4 do
  aparelho, mas não foi dada como medida.
- **Aparelho, M1:** a linha de `no_backup` não ficou no arquivo da coleta. O roteiro contou 1 linha como já existente na primeira
  execução e a cortou. O coordenador a leu direto do arquivo do app no aparelho, antes de desinstalar: `FileChannel.force` ok em
  3.732 µs e `Os.fsync` ok em 499 µs. **Roteiro corrigido em 31/12:** o `exec-out` devolvia o erro do `cat` como se fosse uma linha do
  arquivo. Em app recém-instalado, a coleta trazia 105 de 106 linhas; agora traz 106 de 106 (36: `...-223341` e `...-223413`; 26: `...-223433`).
- **P18 revista:** critério de parada atingido em (f). O dono trocou a regra (revisão 11), e a medição curta a testou.
- **P18 curta:** critério não atingido. O número de (i), com a ressalva, foi levado ao dono em 01/01/2027: o PR 3 começa, e a colisão fica registrada como não reproduzida, com a frequência de perda não medida. O resultado está na spec, revisão 13 (§15.2, §16, §8.6, R12 e §18).
- **M7:** quem grava em `files/datastore`, no app real.
- **M9:** a frequência da perda com tarefas reais.
- **M9:** tarefa de biblioteca e o descarte do `GeofenceWorker` (P9).
- **M9, decisão:** levar ao dono o caso "nenhum trabalho sobrevive" antes do PR 3.
- **S7-S8:** as três telas reais (PR 4).
- **M4:** teste com lembrete real (PR 5).
- **Fora das medições, ainda no PR 0:** manifesto mesclado de release (S5) e preencher a spec §15.2 e §16.
