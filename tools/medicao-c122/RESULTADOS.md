# Resultados das medições da C-122 (desenho D)

- **Data da coleta:** 30/12/2026.
- **Emulador:** `emulator-5580`, API 36 (imagem `meuponto_phone`, nome informado pelo coordenador).
- **Rodada PARCIAL.** Não há nada da API 26 nem do aparelho. A sessão parou antes do resumo, escrito depois.
- **Fonte:** `.superpowers/coleta-c122-2026-12-30/`, arquivo `resultado-emulator-5580.jsonl`
  (433 linhas, todas `api: 36`, nenhuma linha `ERRO`). "Linha N" abaixo é a linha desse arquivo.

## Resumo

| Medição | Pergunta | Estado | Resultado | Consequência (spec §15.1) |
| --- | --- | --- | --- | --- |
| M1 | O sistema aceita sincronizar uma pasta? | medido, n=4 pastas, API 36 | As duas formas funcionaram nas 4 pastas. | Nada muda nesta rodada. Não prova durabilidade. |
| M2 | Dá para renomear entre as pastas sem copiar? | medido, n=72 renomeações e 8 séries de tempo, API 36 | 72 de 72 ok, mesmo inode; tempo não cresce com o tamanho. | O risco `EXDEV` não apareceu. |
| M3 | O que acontece ao renomear sobre destino existente? | medido, n=15, API 36 | Pasta com arquivos recusa e nada muda; dois casos substituem sem erro. | Só informa os testes. |
| M4 | Quanto dura a troca na abertura? | parcial (falta a troca depois de reiniciar), API 36 | Quente: pior caso 819 ms sem migração e 1.721 ms com. | Abaixo de 2 s por enquanto. Falta a condição que a spec pede. |
| M5 | O app encerra e reabre sem sobreposição? | medido, n=40 (2 formas), API 36 | 40 de 40 sem sobreposição; a forma por alarme não reabriu. | A sequência da §9 (`exit`) passou. |
| M6 | `attachBaseContext` roda antes dos provedores? | medido, n=3, API 36 | Sim nas 3 partidas. | A §7.1 não é derrubada nesta API. |
| M7 | Que bibliotecas gravam em `files/datastore`? | falta | Só existe no aparelho. | Sem resposta para a linha "recriada" (§7.3). |
| M8 | Quanto dura o preparo com `fsync`? | medido, n=5 por modo, API 36 | Pior caso com `fsync` por arquivo: 4.937 ms. | Muito abaixo dos 60 s. |
| M9 | O WorkManager parte com o portão fechado sem quebrar? | medido, n=1 rodada limpa por estado, API 36 | Responde `retry` e a tarefa roda depois de o portão abrir. | A §8.2 não é derrubada nesta rodada. |
| M10 | O Room abre e migra por caminho absoluto? | medido, n=1 por caso, API 36 | Migrou 20.000 linhas, sem tocar em `databases/`. | Não precisa do plano B. |
| M11 | O Room abre em `attachBaseContext`? | parcial (falta a troca depois de reiniciar), API 36 | Abriu nas 10 vezes, com contexto da aplicação nulo. | Funciona; o tempo soma na M4. |
| M12 | A notificação sai e abre a tela com o app fechado? | medido, n=1 toque, API 36 | Aparece na gaveta e o toque abre a tela. | Não precisa notificar em cada entrada da §8.3. |
| S7-S8 | `onCreate` pode voltar antes do `super` e a tela injetar? | parcial (falta provar que não cria arquivo nem abre banco), API 36 | Injeção simples funcionou nas 4 vezes. | S7 sem queda; S8 fica para o teste do PR 4. |
| S15 | O embrulho impede o Room de apagar banco danificado? | parcial (nenhum dano chegou ao `quick_check`), API 36 | Sem embrulho, 4 de 4 esvaziados; com embrulho, 4 de 4 intactos. | O embrulho é obrigatório. |

## M1: sincronizar pasta (linhas 1 a 4)

| Pasta | `FileChannel.force` | `Os.fsync` |
| --- | --- | --- |
| `no_backup` | ok, 2.592 µs | ok, 1.010 µs |
| `files` | ok, 1.844 µs | ok, 1.219 µs |
| `databases` | ok, 2.762 µs | ok, 4.659 µs |
| `cache` | ok, 2.126 µs | ok, 3.337 µs |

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

## M3: renomear sobre destino existente (linhas 91 a 105)

| Caso | `File.renameTo` | `Files.move(ATOMIC_MOVE)` | `Os.rename` |
| --- | --- | --- | --- |
| arquivo sobre arquivo | ok, substituiu | ok, substituiu | ok, substituiu |
| pasta sobre pasta vazia | ok, substituiu | ok, substituiu | ok, substituiu |
| pasta sobre pasta com arquivos | devolve `false` | `Directory not empty` | `ENOTEMPTY` |
| pasta sobre arquivo | devolve `false` | `Not a directory` | `ENOTDIR` |
| arquivo sobre pasta vazia | devolve `false` | `Is a directory` | `EISDIR` |

Nas 9 recusas nada mudou.

## M4: duração da troca (linhas 167 a 188)

Dados: 2.000 arquivos de 200 KB e banco de 50.266.112 bytes com 105.000 linhas. Troca **quente**, 5 vezes por versão.
`v2` entra sem migração; `v1` entra e migra. As 10: `ok`, `quick_check` ok, checkpoint `0|0|0`, versão final 2,
e só `meuponto.db` em `databases/`.

| Medida (ms) | v2 mediana / pior | v1 mediana / pior |
| --- | --- | --- |
| total | 714 / 819 | 1.303 / 1.721 |
| troca (sem Room) | 642 / 739 | 631 / 832 |
| Room | 76 / 81 | 671 / 889 |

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

- O pior total é a primeira volta com migração (linha 180).
- Troca fria: **zero linhas**. O emulador estava ligado havia 11 a 12 minutos (`ligado_ha_ms`).
- O app de medição roda `sync` antes, o que não esvazia o cache de leitura. Os hashes podem ter lido da memória.
- A medição cobre só o caminho feliz. Não mede retomada, recusa nem abertura de banco danificado.

## M11: Room em `attachBaseContext` (dentro da M4)

Não tem linha própria. São as fases `room_*` das 10 linhas da M4, todas com `applicationContext_nulo: true`.
Sem migração (5 vezes), o Room levou 76 ms de mediana e 81 ms no pior caso. Com migração (5 vezes), 671 ms e 889 ms.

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

## M7: bibliotecas em `files/datastore`

Sem dado. Só se mede no aparelho, no app real.

## M8: duração do preparo (linhas 189 a 203)

2.001 arquivos, 438 MB (base 1.048.576), 5 rodadas por modo.

| Modo | Mediana (ms) | Pior caso (ms) |
| --- | --- | --- |
| sem `fsync` | 2.142 | 4.110 |
| `fsync` por arquivo | 4.590 | 4.937 |
| `fsync` em lote no fim | 2.756 | 2.808 |

O pior caso sem `fsync` é a primeira rodada (linha 189). O disco do emulador não representa o do aparelho.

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
- O roteiro força os trabalhos quando não vêm sozinhos. Qual foi o caso só saía no terminal e não foi guardado.

## M10: Room por caminho absoluto (linhas 113 e 114)

- Migração 1 para 2 ok, 20.000 linhas, 137 ms. Com o banco aberto havia `.db`, `-shm` e `-wal`.
- Depois do checkpoint (`0|0|0`) e de fechar, só `meuponto.db` (9.519.104 bytes).
- O banco oficial seguiu respondendo com o dado que estava só no `-wal`. Nada mudou em `databases/`.
- Fora da pasta ficou um arquivo de trava vazio em `cache/.../meuponto.db.lck`.
- Migração que falha: `IllegalStateException`, a cópia ficou na versão 1 com as 500 linhas, o oficial respondeu.

## M12: notificar com o portão fechado (linhas 207 a 432)

- 54 chamadas de `notify`: 26 em `attachBaseContext` e 28 em `onCreate` sem `super`. Todas `ok` e permitidas.
- 4 partidas por alarme com linha própria (252, 259, 424, 430).
- Toque: 1 tela aberta, em processo novo (linha 432, `pid` 17526, portão `aplicando`).
- `m12-gaveta.png` e `m12-gaveta-as_duas.png`: um grupo com 2 avisos "Restauração parada", um de cada ponto.
- `m12-gaveta-so_oncreate.png`: um aviso só, "onCreate sem super", "Toque para abrir a tela de parada".
- `m12-toque.png`: tela "Restauração parada: aplicando".
- As imagens são da partida por alarme. Na partida por tarefa há só o `notify` sem erro.

## S7-S8 (linhas 216, 238, 274, 296)

Com o portão fechado (`pronto` 2 vezes, `aplicando` 2 vezes), a tela com Hilt abriu e recebeu o serviço.
`onCreate` voltou antes do `super` e o processo seguiu. O serviço é trivial e não é nenhuma das três telas reais.
Não se conferiu criação de arquivo nem abertura de banco.

## S15: banco danificado (linhas 116 a 123)

Atenção: aqui `abrir: ok` é o resultado **ruim**. O banco tinha 5.000 linhas.

| Dano | Embrulho | O que o Room fez | Tamanho antes e depois (bytes) | Tempo |
| --- | --- | --- | --- | --- |
| arquivo inteiro é lixo | não | **esvaziou**: abriu ok, `quick_check` ok, 0 linhas | 200.000 para 24.576 | 25 ms |
| arquivo inteiro é lixo | sim | exceção `SQLITE_NOTADB`; arquivo intacto | 200.000 igual | 505 ms |
| resto da página 1 é lixo | não | **esvaziou**: abriu ok, `quick_check` ok, 0 linhas | 2.408.448 para 24.576 | 11 ms |
| resto da página 1 é lixo | sim | exceção `SQLITE_CORRUPT`; arquivo intacto | 2.408.448 igual | 508 ms |
| demais páginas são lixo | não | **esvaziou**: abriu ok, `quick_check` ok, 0 linhas | 2.408.448 para 24.576 | 517 ms |
| demais páginas são lixo | sim | exceção `SQLITE_CORRUPT`; arquivo intacto | 2.408.448 igual | 509 ms |
| arquivo cortado ao meio | não | **esvaziou**: abriu ok, `quick_check` ok, 0 linhas | 1.204.224 para 24.576 | 12 ms |
| arquivo cortado ao meio | sim | exceção `SQLITE_CORRUPT`; arquivo intacto | 1.204.224 igual | 506 ms |

Com embrulho, `onCorruption` foi chamado 2 vezes em cada caso. Sem embrulho o contador não existe (o 0 não informa).

## Achados que pedem atenção

1. **S15: sem embrulho o banco vira vazio e passa na conferência** (linhas 116, 118, 120, 122). Acontece já na
   primeira abertura. A spec §7.4 descreve o banco vazio "na abertura seguinte".
   O embrulho resolveu (117, 119, 121, 123).
2. **S15: o `quick_check` nunca foi exercitado.** Com embrulho, a abertura falhou antes (117, 119, 121, 123).
   O `onCreate` que lança, previsto na §7.4, não está no embrulho medido.
3. **S15 e M4: abertura de banco danificado custa cerca de 500 ms** com embrulho. A M4 não mede esse caminho.
4. **M5: `alarme+exit` não reabriu o app.** Sem linha no `.jsonl`. Em `m5-eventos-alarme+exit.txt`, o `pid` 8828
   nasce às 23:30:16.932, morre às 23:30:18.606 e não há outro início até o arquivo ser gravado, às 23:32:56.
   A causa não foi gravada. A spec §9 não usa alarme; não usar alarme como reforço sem investigar.
5. **M9: a rodada 1 está contaminada.** O pedido de agendar foi executado de novo em processos nascidos pela tarefa
   (linhas 212, 221, 234, 243), o que reagendou tudo. Por isso há 0 tentativas depois de `retry` (213, 214, 235,
   236), avulsa ENQUEUED depois de `success` (222, 244) e só 3 respostas em `pronto` (209 a 211). A causa não está
   na coleta. Vale a rodada 2 (261 a 304).
6. **M9: o resultado da "corrida" não foi guardado.** A etapa pergunta se os trabalhos continuam no `JobScheduler`
   depois de um `retry`. A contagem só saía no terminal. O estado do WorkManager (314 a 417) não responde isso.
7. **M4: o pior caso (1.721 ms, linha 180) usa 86% do limite de 2 s,** em troca quente e no emulador.
8. **M3: arquivo sobre arquivo e pasta sobre pasta vazia substituem sem erro,** mesmo com `ATOMIC_MOVE`
   (91 a 96). A troca não pode contar com o sistema para proteger esses destinos.

Sem impacto no desenho:

- **M2:** `cache` tem grupo e modo diferentes (linha 9) e mesmo assim renomeou. A S3 não se manifestou.
- **M10:** sobrou o `.lck` vazio em `cache/` (linha 113), já previsto na spec.

## O que falta

- **M4 e M11:** troca fria, depois de reiniciar (etapa `troca-fria`).
- **API 26:** M1, M2, M3, M6, M9, M10 e M11. Na M6, a marcação dos provedores das bibliotecas usa
  `AppComponentFactory`, que só existe da API 28 em diante; na API 26 sobra o provedor de medição.
- **Aparelho:** tudo, inclusive a M7.
- **M9:** repetir a "corrida" guardando a saída do terminal.
- **Fora das medições, ainda no PR 0:** manifesto mesclado de release (S5) e preencher a spec §15.2 e §16.
