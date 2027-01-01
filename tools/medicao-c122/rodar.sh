#!/usr/bin/env bash
# Roda as medições da C-122. Uso: ./rodar.sh <serial> [etapa...]
# Etapas: disco partida banco danos reinicio dados troca troca-fria preparo portao corrida aviso limpar
#         sem-trabalho parada versao99.
# Cada execução grava arquivos com serial, data e hora em coleta/ e só as linhas novas do resultado. Nunca regrava.
# Sem etapa, roda todas menos troca-fria (reinicia o aparelho a cada volta) e as demoradas: corrida, sem-trabalho, parada e versao99.
source "$(dirname "${BASH_SOURCE[0]}")/comum.sh"
shift
ETAPAS="${*:-disco partida banco danos reinicio dados troca preparo portao aviso limpar}"

instalar() {
  a install -r "$AQUI/app/build/outputs/apk/debug/app-debug.apk" >/dev/null
  a shell pm grant $PKG android.permission.POST_NOTIFICATIONS 2>/dev/null
}

pid() { a shell pidof $PKG | tr -d '\r'; }

# Espera o processo sair. Nunca usa force-stop: ele cancela tarefas e alarmes.
esperar_sair() { for _ in $(seq 30); do [ -z "$(pid)" ] && return 0; sleep 0.5; done; echo "ERRO: processo não saiu" >&2; return 1; }

# Mata em segundo plano, como o sistema faria. Sem --user, a API 26 responde "Invalid packageName" e não mata.
# Na API 30+ o "am kill" sai como REASON_USER_REQUESTED, o mesmo motivo que o WorkManager lê como "parada forçada" e que o faz
# reagendar tudo. FORMA_MORTE=sinal mata com SIGKILL, como a falta de memória, sem esse efeito.
matar() {
  a shell input keyevent HOME; sleep 2
  if [ "${FORMA_MORTE:-am-kill}" = sinal ]; then
    local p; p=$(pid); [ -n "$p" ] && a shell run-as $PKG kill -9 $p
  else
    a shell am kill --user 0 $PKG
  fi
  esperar_sair
}

medir_e_sair() { medir "$@" --ez sair true; esperar_sair; }

contar() { resultado | grep -a -c "\"medicao\":\"$1\""; }

# esperar_linhas <medicao> <total> <limite_s>
esperar_linhas() {
  for _ in $(seq "$3"); do [ "$(contar "$1")" -ge "$2" ] && return 0; sleep 1; done
  echo "ERRO: esperava $2 linhas de $1, há $(contar "$1")" >&2; return 1
}

etapa_disco() { for m in m1 m2 m3; do medir $m; done; }

etapa_partida() {
  a shell am force-stop $PKG
  for _ in 1 2 3; do medir_e_sair m6 60; done
}

etapa_banco() { medir m10; medir s15; }

# S15 ampliada: cada dano com três embrulhos, com e sem allowDataLossOnRecovery.
etapa_danos() { medir s15b 1200 --ei voltas "${VOLTAS:-2}"; }

etapa_reinicio() {
  a shell am force-stop $PKG
  for forma in startActivity+exit startActivity+kill alarme+exit; do
    local antes; antes=$(contar M5)
    a logcat -b all -c
    a shell am start -n $PKG/.TelaMedicao --es medicao m5 --es forma "$forma" --ei voltas 20 >/dev/null
    if ! esperar_linhas M5 $((antes + 20)) 90; then
      a logcat -d | grep -iE 'background activity|BAL_|Abort.*background' | tail -5
    fi
    echo "$forma: $(( $(contar M5) - antes )) de 20 voltas reabriram sozinhas"
    a logcat -b events -d | grep -E "am_proc_(start|died)|am_kill" | grep $PKG > "$AQUI/coleta/m5-eventos-$forma-$NOME.txt"
    a shell am force-stop $PKG
    a shell run-as $PKG rm -f no_backup/medicao/m5
  done
}

etapa_dados() { a shell am force-stop $PKG; medir_e_sair m4-gerar 600 --ei arquivos "${ARQUIVOS:-2000}" --ei kb "${KB:-200}"; }

# troca <versão do banco que entra>: repõe o pacote, encerra e abre de novo, medindo dentro de attachBaseContext.
troca() {
  local antes; antes=$(contar M4)
  medir_e_sair m4-repor 200 --ei versao "$1" || return 1
  if [ "${2:-}" = fria ]; then
    # Sem isto o reinício pode levar as últimas linhas gravadas (já deixou bytes nulos no resultado).
    a shell sync
    a reboot; sleep 5; a wait-for-device
    until [ "$(a shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do sleep 2; done
    sleep 25
    a shell input keyevent 82
  fi
  a shell am start -W -n $PKG/.TelaMedicao | grep -E 'TotalTime|LaunchState' | tr -d '\r' | paste -sd' ' -
  esperar_linhas M4 $((antes + 1)) 60
  sleep 1
}
carga() { echo "carga do computador, $(date +%H:%M:%S): $(uptime)"; top -l 1 -o cpu | head -22; }

etapa_troca() { for v in 2 1; do for _ in 1 2 3 4 5; do troca $v; done; done; }
etapa_troca-fria() { for v in 2 1; do carga; for _ in ${RODADAS:-1 2 3 4 5}; do troca $v fria; done; done; }

etapa_preparo() { medir m8 900; }

trabalhos() { a shell dumpsys jobscheduler | tr -d '\r' | grep -E "^  JOB .*$PKG/" | sed -E 's/.*u0a[0-9]+\/([0-9]+):.*/\1/' | sort -u; }

# Espera as respostas; se o sistema demorar a soltar a segunda tentativa, força os trabalhos.
esperar_ou_forcar() {
  esperar_linhas M9 "$1" "$2" 2>/dev/null && { echo "  veio sozinho"; return 0; }
  local ids; ids=$(trabalhos | tr '\n' ' ')
  echo "  forçando os trabalhos: $ids"
  # O espaço de nomes (-n) só existe em Android recente; na API 26 o comando recusa a opção.
  local espaco=""
  a shell cmd jobscheduler help | grep -q namespace && espaco="-n androidx.work.systemjobscheduler"
  for id in $ids; do a shell cmd jobscheduler run -f $espaco -u 0 $PKG "$id" | tr -d '\r'; done
  esperar_linhas M9 "$1" 60
}

etapa_portao() {
  for estado in pronto aplicando; do
    a shell am force-stop $PKG
    medir m9-agendar 30
    medir fechar-portao 30 --es estado $estado
    local antes; antes=$(contar M9)
    matar
    echo "[$estado] 1ª resposta, com o processo iniciado pela tarefa"
    esperar_ou_forcar $((antes + 2)) 90
    matar
    echo "[$estado] 2ª resposta"
    esperar_ou_forcar $((antes + 4)) 60
    medir m9-estado 30
    a shell am start -W -n $PKG/.TelaComHilt >/dev/null; sleep 2
    # Reabre o portão e mata: a próxima partida, pela tarefa, precisa executar de verdade.
    medir abrir-portao 30
    antes=$(contar M9)
    matar
    echo "[$estado] portão reaberto"
    esperar_ou_forcar $((antes + 2)) 90
    medir m9-estado 30
    medir m9-cancelar 30
  done
}

# Depois de um "retry" numa partida pela tarefa, os dois trabalhos continuam no JobScheduler? Com o portão fechado e aberto.
# A contagem logo após agendar é o controle do filtro: sem "2" ali, as outras não valem.
etapa_corrida() {
  local saida="$AQUI/coleta/corrida-$NOME.jsonl" bruto="$AQUI/coleta/corrida-dumpsys-$NOME.txt"
  local agendado retry aberto_
  fotografar() {
    { echo "== $grupo volta $volta: $1"; a shell dumpsys jobscheduler | tr -d '\r' | grep -E "^  JOB .*$PKG/"; } >> "$bruto"
    trabalhos | paste -sd, -
  }
  # Sumiu um trabalho: sem abrir o app, a tarefa dele ainda roda? Guarda o banco do WorkManager e espera 90 s.
  acompanhar_sumido() {
    local n; n=$(resultado | grep -a '"medicao":"M9"' | wc -l | tr -d ' ')
    for f in androidx.work.workdb androidx.work.workdb-wal; do
      a exec-out run-as $PKG cat no_backup/$f > "$AQUI/coleta/corrida-$NOME-$grupo-$volta-$f"
    done
    matar
    sleep 90
    fotografar "90 s depois, sem abrir o app" >/dev/null
    resultado | grep -a '"medicao":"M9"' | tail -n +$((n + 1)) | python3 -I -c '
import json, sys
vistas = [(d["tarefa"][0], d["tentativa"]) for d in map(json.loads, sys.stdin)]
print(json.dumps({"medicao": "M9-corrida-sumido", "grupo": sys.argv[1], "volta": int(sys.argv[2]), "rodaram_em_90s_sem_abrir_o_app": vistas}))' "$grupo" "$volta" | tee -a "$saida"
  }
  quantos() { echo "$1" | tr ',' '\n' | grep -c .; }
  for grupo in ${GRUPOS:-fechado aberto}; do for volta in ${RODADAS:-1 2 3 4 5}; do
    a shell am force-stop $PKG
    medir abrir-portao 30
    a shell am force-stop $PKG
    medir m9-agendar 30 --ei espera_s 8 --ez real_repete true
    agendado=$(fotografar "logo após agendar")
    [ $grupo = fechado ] && medir fechar-portao 30 --es estado aplicando
    local antes; antes=$(contar M9)
    matar
    local respostas=sim
    esperar_linhas M9 $((antes + 2)) 120 || respostas=nao
    sleep 2
    retry=$(fotografar "após o retry")
    [ "$(quantos "$retry")" -lt 2 ] && acompanhar_sumido
    matar
    medir m9-estado 30; sleep 2
    aberto_=$(fotografar "após abrir o app")
    printf '{"medicao":"M9-corrida","serial":"%s","grupo":"%s","volta":%s,"duas_respostas":"%s","agendados":%s,"apos_retry":%s,"apos_abrir":%s,"ids_agendados":"%s","ids_apos_retry":"%s","ids_apos_abrir":"%s"}\n' \
      "$SERIAL" "$grupo" "$volta" "$respostas" "$(quantos "$agendado")" "$(quantos "$retry")" "$(quantos "$aberto_")" \
      "$agendado" "$retry" "$aberto_" | tee -a "$saida"
    medir m9-cancelar 30
  done; done
}

# M9, nenhum trabalho sobrevive. Produz o estado com o portão fechado, resolve a Parada, mata o processo e observa uma partida.
# Casos: nova (enfileira uma, processo na frente), nova-separadas (idem, prazos das antigas 20 s distantes), nova-morre (idem, processo morto antes do prazo das antigas), so-inicia (só
# getInstance), fechado (partida que termina em Parada), so-inicia-amkill (morte por "am kill") e so-cancelado (o número fica no banco).
# Nada de force-stop, instalação ou "m9-estado" entre produzir e observar: cada um deles reagenda ou inicia o WorkManager.
etapa_sem-trabalho() {
  local pasta="$AQUI/coleta/sem-trabalho-$NOME" recuo=75 espera=${OBSERVAR_S:-110} caso volta
  mkdir -p "$pasta"
  # foto <momento>: dumpsys e banco do WorkManager, lidos por fora, mais uma linha com o resumo dos dois.
  foto() {
    local r="$caso-$volta-$1" t
    t=$(a shell date +%s | tr -d '\r')
    a shell dumpsys jobscheduler | tr -d '\r' | grep -E "^  JOB .*$PKG/" > "$pasta/$r.dumpsys"
    for f in workdb workdb-wal; do a exec-out run-as $PKG cat no_backup/androidx.work.$f > "$pasta/$r.$f" 2>/dev/null; done
    printf '{"medicao":"M9-sem-trabalho","serial":"%s","caso":"%s","volta":%s,"momento":"%s","hora_s":%s,"pid":"%s","retrato":%s}\n' \
      "$SERIAL" "$caso" "$volta" "$1" "$t" "$(pid)" "$(python3 -I "$AQUI/retrato.py" tarefas "$pasta" "$r")" | tee -a "$pasta/linhas.jsonl"
  }
  for caso in ${CASOS:-nova nova-separadas nova-morre so-inicia fechado so-inicia-amkill}; do for volta in ${RODADAS:-1 2 3}; do
    echo "-- $caso, volta $volta ($(date +%H:%M:%S))"
    local FORMA_MORTE=sinal antes
    medir abrir-portao 30
    medir m9-cancelar 30
    medir m9-podar 30
    medir m9-agendar 30 --ei espera_s 8 --ei recuo_s $recuo $([ $caso = nova-separadas ] && echo "--ei recuo_periodica_s $((recuo + 20))")
    medir fechar-portao 30 --es estado aplicando
    antes=$(contar M9)
    # "am kill" aqui, como na corrida: na API 36 é o que produz a perda natural de um dos dois trabalhos.
    FORMA_MORTE=am-kill matar
    esperar_linhas M9 $((antes + 2)) 120 || continue
    sleep 2
    foto 1-apos-retry
    medir m9-perder 30 $([ $caso = so-cancelado ] && echo "--ez manter_numero true")
    matar
    foto 2-sem-trabalho
    [ $caso = fechado ] || medir abrir-portao 30
    if [ $caso = so-inicia-amkill ]; then FORMA_MORTE=am-kill matar; else matar; fi
    foto 3-antes-da-partida
    a shell dumpsys activity exit-info $PKG 2>/dev/null | tr -d '\r' | head -60 > "$pasta/$caso-$volta-mortes.txt"
    a logcat -c
    case $caso in
      nova*) medir m9-nova 30 ;;
      fechado) a shell am start -W -n $PKG/.TelaParada >/dev/null ;;
      *) medir m9-so-iniciar 30 ;;
    esac
    foto 4-logo-apos-a-partida
    if [ $caso = nova-morre ]; then sleep 4; matar; foto 5-processo-morto; fi
    local inicio=$SECONDS n=0
    while [ $((SECONDS - inicio)) -lt $espera ]; do
      sleep 8
      [ $caso = nova-morre ] || a shell input keyevent WAKEUP
      n=$((n + 1)); foto "6-observa-$(printf %02d $n)" >/dev/null
    done
    foto 7-fim
    a logcat -d -v epoch | tr -d '\r' | grep -aE " (WM-|MEDICAO)" > "$pasta/$caso-$volta-logcat.txt"
    guardar >/dev/null
  done; done
  echo "Coleta em $pasta"
}

# S7-S8: o que a partida com o portão fechado e cada tela mudam no disco. O instrumento fica mudo (só logcat).
# "limpo" apaga antes tudo o que não é da medição, para ver o que nasce do zero; "usado" parte do app já aberto antes.
etapa_parada() {
  local pasta="$AQUI/coleta/parada-$NOME" estado tela volta r p
  mkdir -p "$pasta"
  listar() {
    a exec-out "run-as $PKG sh -c 'find . -exec stat -c \"%F|%s|%i|%y|%Y|%n\" {} +; find . -type f -exec sha256sum {} +'" > "$1" 2>"$1.erros"
    a exec-out "run-as $PKG sh -c 'cd /data/user_de/0/$PKG && find . -exec stat -c \"%F|%s|%i|%y|%Y|user_de/%n\" {} +'" >> "$1" 2>>"$1.erros"
    [ -s "$1.erros" ] && { echo "avisos da listagem:"; cat "$1.erros"; }
  }
  local FORMA_MORTE=sinal
  medir abrir-portao 30; medir m9-cancelar 30; medir m6 30; sleep 15; medir fechar-portao 30 --es estado aplicando; matar
  for estado in usado limpo; do for tela in parada hilt hilt-abre-banco; do for volta in ${RODADAS:-1 2 3}; do
    r="$pasta/$estado-$tela-$volta"
    if [ $estado = limpo ]; then
      a shell "run-as $PKG sh -c 'rm -rf cache/* code_cache/* databases shared_prefs app_* ; find files no_backup -mindepth 1 -maxdepth 1 ! -name medicao ! -name restauracao_local -exec rm -rf {} +'"
    fi
    a shell run-as $PKG rm -f databases/s8.db databases/s8.db-wal databases/s8.db-shm
    a shell run-as $PKG touch no_backup/medicao/mudo
    a logcat -c
    listar "$r-antes.txt"
    case $tela in
      parada) a shell am start -W -n $PKG/.TelaParada ;;
      hilt) a shell am start -W -n $PKG/.TelaComHilt ;;
      hilt-abre-banco) a shell am start -W -n $PKG/.TelaComHilt --ez abrir_banco true ;;
    esac | tr -d '\r' | grep -E "LaunchState|Status|Activity:" | paste -sd' ' -
    sleep 15
    p=$(pid)
    listar "$r-aberta.txt"
    a exec-out run-as $PKG ls -l /proc/$p/fd 2>&1 | grep -aE "/data/(data|user|user_de)/|denied" > "$r-descritores.txt"
    matar
    listar "$r-morto.txt"
    a logcat -d | tr -d '\r' | grep -aE "MEDICAO|FATAL|AndroidRuntime" > "$r-logcat.txt"
    for m in aberta morto; do
      printf '{"medicao":"S7-S8-disco","serial":"%s","estado":"%s","tela":"%s","volta":%s,"momento":"%s","descritores":%s,"diferenca":%s}\n' \
        "$SERIAL" "$estado" "$tela" "$volta" "$m" "$(python3 -I -c 'import json,sys; print(json.dumps([l.split(" -> ")[-1].strip() for l in open(sys.argv[1])]))' "$r-descritores.txt")" \
        "$(python3 -I "$AQUI/retrato.py" diferenca "$r-antes.txt" "$r-$m.txt")" | tee -a "$pasta/linhas.jsonl"
    done
    a shell run-as $PKG rm -f no_backup/medicao/mudo
  done; done; done
  medir abrir-portao 30
  echo "Coleta em $pasta"
}

# S15: banco de versão maior, com e sem o fallbackToDestructiveMigrationOnDowngrade do DatabaseModule.
etapa_versao99() { medir s15c 600 --ei voltas "${VOLTAS:-3}"; }

# M12: partida por alarme com o portão fechado e notificação na gaveta. Na 2ª volta, só a do onCreate, para medir o toque.
etapa_aviso() {
  for volta in as_duas so_oncreate; do
    a shell am force-stop $PKG
    medir fechar-portao 30 --es estado aplicando
    medir_e_sair m12-alarme 30 $([ $volta = so_oncreate ] && echo "--ez so_oncreate true")
    a shell input keyevent HOME
    local antes; antes=$(contar M12-alarme)
    esperar_linhas M12-alarme $((antes + 1)) 120
    a shell dumpsys notification --noredact | grep -E "android.title=.*Restaura" | sort | uniq -c
    # Só tarefas e toque daqui em diante: o toque precisa iniciar um processo novo.
    a shell am kill --user 0 $PKG; esperar_sair
    a shell cmd statusbar expand-notifications; sleep 2
    a exec-out screencap -p > "$AQUI/coleta/m12-gaveta-$volta-$NOME.png"
  done
  a shell uiautomator dump /data/local/tmp/tela.xml >/dev/null 2>&1
  local xy; xy=$(a exec-out cat /data/local/tmp/tela.xml | grep -oE 'text="Restauração parada \(onCreate[^>]*bounds="[^"]*"' | head -1 | grep -oE '[0-9]+' | tail -4 | tr '\n' ' ')
  a shell rm -f /data/local/tmp/tela.xml
  echo "posição da notificação: ${xy:-não achada}"
  if [ -n "$xy" ]; then set -- $xy; a shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); fi
  sleep 3
  a exec-out screencap -p > "$AQUI/coleta/m12-toque-$NOME.png"
  echo "telas abertas pelo toque: $(contar M12-toque)"
  medir abrir-portao 30
}

etapa_limpar() { medir limpar 60; }

mkdir -p "$AQUI/coleta"
NOME="$SERIAL-$(date +%Y-%m-%d-%H%M%S)"
exec > >(tee -a "$AQUI/coleta/terminal-$NOME.txt") 2>&1

# Guarda só as linhas desta execução e confere se todas são JSON.
guardar() {
  local destino="$AQUI/coleta/resultado-$NOME.jsonl"
  a shell sync
  resultado | tail -n +$((ANTES + 1)) > "$destino"
  python3 -I -c '
import json, sys
dados = open(sys.argv[1], "rb").read()
linhas = dados.splitlines()
for n, l in enumerate(linhas, 1):
    try: json.loads(l)
    except ValueError: print(f"ERRO: linha {n} não é JSON")
print(f"{len(linhas)} linhas guardadas, bytes nulos: {dados.count(0)}")' "$destino"
}

instalar
ANTES=$(resultado | wc -l | tr -d ' ')
echo "Linhas já existentes no aparelho: $ANTES"
for e in $ETAPAS; do
  echo "== $e ($(date +%H:%M:%S))"
  "etapa_$e"
  guardar
done
echo "Resultados em $AQUI/coleta/resultado-$NOME.jsonl"
