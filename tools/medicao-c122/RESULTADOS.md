# Resultados das medições da C-122 (desenho D)

- **Datas da coleta:** 30/12/2026 e 31/12/2026.
- **API 36:** `emulator-5580`, imagem `meuponto_phone` (android-36.1, x86_64, com contorno do kernel).
- **API 26:** `emulator-5582`, `medicao_c122_api26` (Android 8.0.0, x86_64, sem contorno).
- **Nada foi medido no aparelho.** Nenhum resultado abaixo fecha a medição.
- **Fontes:** `.superpowers/coleta-c122-2026-12-31/`. Nomes dos emuladores e dados do Mac vêm do relatório do agente
  (`.superpowers/c122-relatorio-medicoes-2026-12-31.md`).
  - API 36: `resultado-emulator-5580-completo-2026-12-31-com-controle-quente.jsonl` (498 linhas). As 433 primeiras são
    iguais às da coleta de 30/12.
  - API 36, série fria 2 e controle quente 2: linhas 500 a 538 de
    `resultado-emulator-5580-completo-2026-12-31-segunda-serie.jsonl` (a linha 497 tem bytes nulos).
  - API 26: `resultado-emulator-5582.jsonl` (210 linhas). **As linhas 147 a 164 são a tentativa inválida do portão**
    (iguais às do arquivo com `invalida` no nome) e ficam fora de todas as contagens.
- **"Linha N"** sem prefixo é o arquivo principal da API 36. "26: linha N" é o arquivo da API 26.

## Resumo

| Medição | Pergunta | API 36 | API 26 |
| --- | --- | --- | --- |
| M1 | Dá para sincronizar pasta? | medido, n=4 pastas | medido, n=4 pastas |
| M2 | Renomeia sem copiar? | medido, n=72 e 8 séries | medido, n=72 e 8 séries |
| M3 | Renomear sobre destino existente? | medido, n=15 | medido, n=15 |
| M4 | Quanto dura a troca? | medido, n=29 frias | parcial (falta a troca fria), n=10 quentes |
| M5 | Reabre sem sobreposição? | medido, n=40 | não medido (a spec não pede) |
| M6 | `attachBaseContext` vem antes? | medido, n=3 | parcial (só o provedor de medição), n=3 |
| M7 | Quem grava em `files/datastore`? | falta (só no aparelho) | falta (só no aparelho) |
| M8 | Quanto dura o preparo? | medido, n=5 por modo | não medido (a spec não pede) |
| M9 | WorkManager com portão fechado? | parcial (falta o resultado da `corrida`), n=1 por estado | parcial (falta `corrida`), 1 ciclo por estado |
| M10 | Room migra por caminho absoluto? | medido, n=1 por caso | medido, n=1 por caso |
| M11 | Room abre em `attachBaseContext`? | medido, n=59 | parcial (falta troca fria), n=10 |
| M12 | Notifica e abre a tela? | medido, n=1 toque | parcial (só `notify`, n=10); a spec não pede |
| S7-S8 | Tela injeta sem o `super`? | parcial (falta provar que não cria arquivo nem abre banco), n=4 | parcial (mesma falta), n=2; a spec não pede |
| S15 | Embrulho protege banco danificado? | parcial (nenhum dano chegou ao `quick_check`), n=8 | parcial (mesma falta), n=8 |

| Medição | Resultado | Consequência (spec §15.1) |
| --- | --- | --- |
| M1 | As duas formas funcionaram nas 4 pastas, nas duas APIs. | Nada muda. Não prova durabilidade. |
| M2 | 72 de 72 ok nas duas APIs, mesmo inode. | O risco `EXDEV` não apareceu. |
| M3 | Igual nas duas APIs. | Só informa os testes. |
| M4 | Frio na 36: pior caso 4.944 ms. Quente na 26: 1.472 ms. | Faixa "De 2 a 5 s" da spec. |
| M5 | 40 de 40 sem sobreposição; por alarme não reabriu. | A sequência da §9 (`exit`) passou na 36. |
| M6 | Sim nas partidas observadas. | A §7.1 não é derrubada no que se observou. |
| M7 | Só existe no aparelho. | Sem resposta para a linha "recriada" (§7.3). |
| M8 | Pior caso com `fsync` por arquivo: 4.937 ms (36). | Muito abaixo dos 60 s. |
| M9 | Responde `retry` e roda depois de o portão abrir. | A §8.2 não é derrubada nestas rodadas. |
| M10 | Migrou 20.000 linhas, sem tocar em `databases/`. | Não precisa do plano B. |
| M11 | Abriu sempre, com contexto da aplicação nulo. | Funciona; o tempo soma na M4. |
| M12 | 36: aparece e o toque abre a tela. 26: `notify` sem erro. | Pela 36, não precisa notificar em cada entrada da §8.3. |
| S7-S8 | A injeção simples funcionou. | S7 sem queda; S8 fica para o teste do PR 4. |
| S15 | Sem embrulho esvazia; com embrulho fica intacto. | O embrulho é obrigatório. |

## M1: sincronizar pasta (linhas 1 a 4)

| Pasta | `FileChannel.force` | `Os.fsync` |
| --- | --- | --- |
| `no_backup` | ok, 2.592 µs | ok, 1.010 µs |
| `files` | ok, 1.844 µs | ok, 1.219 µs |
| `databases` | ok, 2.762 µs | ok, 4.659 µs |
| `cache` | ok, 2.126 µs | ok, 3.337 µs |

**API 26 (26: linhas 1 a 4):** igual, as 8 chamadas ok. Mais lento: de 2.413 a 16.842 µs.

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

## M4: duração da troca

Dados: 2.000 arquivos de 200 KB e banco de 50.266.112 bytes com 105.000 linhas.
`v2` entra sem migração; `v1` entra e migra. **Fria** quer dizer depois de `adb reboot` do emulador.

Em todas as 69 voltas (10 quentes, 29 frias, 20 controles e 10 na API 26): `ok`, `quick_check` ok, 105.000 linhas,
checkpoint `0|0|0`, versão final 2 e só `meuponto.db` em `databases/`.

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
| **Todas as frias** | v2 | 15 | 975 / 4.944 | 854 / 4.255 | 87 / 814 | |
| **Todas as frias** | v1 | 14 | 1.517 / 4.417 | 826 / 2.819 | 711 / 2.123 | |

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

O pior caso frio é **4.944 ms** (linha 460). Cai na faixa da §15.1 "De 2 a 5 s: aceito, com a tela de abertura do
sistema cobrindo". Fica a 56 ms do limite de 5 s. Acima de 5 s a spec manda voltar ao dono.

### As 5 voltas frias acima de 2 s (de 29)

| Linha | Versão | total (ms) | Onde o tempo foi (fases) |
| --- | --- | --- | --- |
| 460 | v2 | 4.944 | `conferir_pronto_pastas` 1.881; `conferir_final_pastas` 909; `conferir_final_hash_banco` 776 |
| 456 | v1 | 4.417 | `room_abrir_e_migrar` 1.479; `conferir_pronto_pastas` 1.313; `conferir_final_pastas` 623 |
| 478 | v1 | 3.294 | `room_abrir_e_migrar` 1.124; `room_quick_check` 997; `conferir_pronto_pastas` 512 |
| 462 | v2 | 2.811 | `conferir_pronto_pastas` 1.529; `conferir_pronto_hash_banco` 336 |
| 464 | v2 | 2.013 | `room_quick_check` 787; `conferir_pronto_pastas` 313 |

- Como referência, `conferir_pronto_pastas` teve mediana de 190 ms na quente de 30/12.
- Renomear custou pouco: `mover_banco` mais `mover_pastas` chegou a 162 ms (linha 460).
- As 5 estão entre 13:44 e 13:55 de 31/12. A série 2 (14:21 a 14:30) ficou toda abaixo de 2 s.
- Os controles quentes de 31/12 também ficaram acima da quente de 30/12, cerca de 320 a 440 ms na mediana do total.
- Na série 1 a `v2` rodou primeiro. A tabela não permite dizer que `v2` é mais lenta que `v1`.

### Ressalvas

- Segundo o relatório do agente, o Mac estava sobrecarregado em 31/12 (`apfsd` com 140 a 200% de CPU, carga de 9 a
  14). A volta avulsa rodou com o Mac ligado havia 12 minutos.
- **A causa da lentidão não foi isolada.** O Mac ocupado é suposição. Os 4.944 ms não são descartados.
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

A troca fria **não** foi medida na 26.

## M11: Room em `attachBaseContext` (dentro da M4)

Não tem linha própria. São as fases `room_*` das linhas da M4, todas com `applicationContext_nulo: true`.

- **API 36:** 59 aberturas (quentes, frias e controles). Pior caso frio: 814 ms sem migração e 2.123 ms com.
- **API 36, quente de 30/12:** 76 / 81 ms sem migração e 671 / 889 ms com (mediana / pior caso).
- **API 26:** 10 aberturas, todas quentes. Room em 52 / 56 ms sem migração e 771 / 780 ms com. Abriu como na 36.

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
relatório do agente). Diferença: a 26 não chama `AppComponentFactory`, então a ordem de Firebase, AdMob e ML Kit **não
foi observada diretamente**. O `androidx.startup` aparece depois, como na 36.

## M7: bibliotecas em `files/datastore`

Sem dado. Só se mede no aparelho, no app real.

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
- O roteiro força os trabalhos quando não vêm sozinhos. Qual foi o caso só saía no terminal e não foi guardado.

**API 26 (26: linhas 171 a 208):** 1 ciclo com `pronto` e 1 com `aplicando`.

- Portão fechado: cada tarefa (avulsa e periódica) respondeu `retry` duas vezes, nas tentativas 0 e 1. Ficou ENQUEUED
  com 2 tentativas (171 a 178 e 193 a 200).
- Portão reaberto: `success (injetado)` na tentativa 2. A avulsa ficou SUCCEEDED (3) e a periódica ENQUEUED (0) (183 a
  186 e 205 a 208).
- Igual à rodada 2 da 36. Nenhuma linha `ERRO`. Segundo o relatório do agente, não houve FATAL EXCEPTION nem ANR.
- A parte `corrida` **não** rodou na 26.
- As linhas 147 a 164 ficam de fora: segundo o relatório do agente, o `am kill` sem usuário não matava o processo.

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
  todas `ok` e permitidas. Vieram da etapa do portão. Não houve partida por alarme nem toque.

## S7-S8 (linhas 216, 238, 274, 296)

Com o portão fechado (`pronto` 2 vezes, `aplicando` 2 vezes), a tela com Hilt abriu e recebeu o serviço.
`onCreate` voltou antes do `super` e o processo seguiu. O serviço é trivial e não é nenhuma das três telas reais.
Não se conferiu criação de arquivo nem abertura de banco.

**API 26 (26: linhas 180 e 202):** igual, com `pronto` e com `aplicando`, 1 vez cada.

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

**API 26 (26: linhas 116 a 123):** repetiu a 36. Sem embrulho, 4 de 4 esvaziados. Com embrulho, 4 de 4 intactos, com os
mesmos tamanhos e exceções do mesmo tipo. Tempos: 19 a 522 ms sem embrulho e 505 a 508 ms com.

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
7. **M4: na troca quente de 30/12, o pior caso (1.721 ms, linha 180) usa 86% do limite de 2 s,** no emulador. A troca
   fria passou desse limite (achado 9).
8. **M3: arquivo sobre arquivo e pasta sobre pasta vazia substituem sem erro,** mesmo com `ATOMIC_MOVE`
   (91 a 96). A troca não pode contar com o sistema para proteger esses destinos. Vale também na 26.
9. **M4: o pior caso frio é 4.944 ms (linha 460),** a 56 ms do limite de 5 s. Foram 5 voltas acima de 2 s em 29. A causa
   não foi isolada.
10. **M6: na API 26 a ordem dos provedores das bibliotecas não foi observada diretamente** (sem `AppComponentFactory`).
11. **M9: a parte `corrida` não rodou na API 26.**
12. **M4 e M11: a troca fria não foi medida na API 26.**
13. **Roteiro: na API 26, `am kill` sem usuário não mata o processo** (segundo o relatório do agente). O roteiro passou
    a usar `am kill --user 0`. A etapa `aviso` não foi repetida depois da correção. O trecho de `jobscheduler run -n`
    não foi exercitado.

Sem impacto no desenho:

- **M2:** `cache` tem grupo e modo diferentes (linha 9) e mesmo assim renomeou. A S3 não se manifestou.
- **M10:** sobrou o `.lck` vazio em `cache/` (linha 113), já previsto na spec.

## O que falta

- **Aparelho:** tudo, inclusive a M7. É o tempo da M4 no aparelho que decide.
- **API 26:** troca fria (M4 e M11).
- **API 26:** ordem dos provedores das bibliotecas (M6).
- **M9:** a `corrida` na 26, e repetir na 36 guardando a saída do terminal.
- **Roteiro:** repetir a etapa `aviso` depois da correção do `am kill`.
- **Fora das medições, ainda no PR 0:** manifesto mesclado de release (S5) e preencher a spec §15.2 e §16.
