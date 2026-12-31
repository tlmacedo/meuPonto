#!/usr/bin/env bash
# Roda as medições da C-122. Uso: ./rodar.sh <serial> [etapa...]
# Etapas: disco partida banco reinicio dados troca troca-fria preparo portao corrida aviso limpar.
# Sem etapa, roda todas menos troca-fria (reinicia o aparelho a cada volta) e corrida (demorada).
source "$(dirname "${BASH_SOURCE[0]}")/comum.sh"
shift
ETAPAS="${*:-disco partida banco reinicio dados troca preparo portao aviso limpar}"

instalar() {
  a install -r "$AQUI/app/build/outputs/apk/debug/app-debug.apk" >/dev/null
  a shell pm grant $PKG android.permission.POST_NOTIFICATIONS 2>/dev/null
}

pid() { a shell pidof $PKG | tr -d '\r'; }

# Espera o processo sair. Nunca usa force-stop: ele cancela tarefas e alarmes.
esperar_sair() { for _ in $(seq 30); do [ -z "$(pid)" ] && return 0; sleep 0.5; done; echo "ERRO: processo não saiu" >&2; return 1; }

# Mata em segundo plano, como o sistema faria. Sem --user, a API 26 responde "Invalid packageName" e não mata.
matar() { a shell input keyevent HOME; sleep 2; a shell am kill --user 0 $PKG; esperar_sair; }

medir_e_sair() { medir "$@" --ez sair true; esperar_sair; }

contar() { resultado | grep -c "\"medicao\":\"$1\""; }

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
    a logcat -b events -d | grep -E "am_proc_(start|died)|am_kill" | grep $PKG > "$AQUI/coleta/m5-eventos-$forma.txt"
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
    a reboot; sleep 5; a wait-for-device
    until [ "$(a shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do sleep 2; done
    sleep 25
    a shell input keyevent 82
  fi
  a shell am start -W -n $PKG/.TelaMedicao | grep -E 'TotalTime|LaunchState' | tr -d '\r' | paste -sd' ' -
  esperar_linhas M4 $((antes + 1)) 60
  sleep 1
}
etapa_troca() { for v in 2 1; do for _ in 1 2 3 4 5; do troca $v; done; done; }
etapa_troca-fria() { for v in 2 1; do for _ in ${RODADAS:-1 2 3 4 5}; do troca $v fria; done; done; }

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
etapa_corrida() {
  for grupo in fechado aberto; do for volta in ${RODADAS:-1 2 3 4 5}; do
    a shell am force-stop $PKG
    medir abrir-portao 30
    a shell am force-stop $PKG
    medir m9-agendar 30 --ei espera_s 8 --ez real_repete true
    [ $grupo = fechado ] && medir fechar-portao 30 --es estado aplicando
    local antes; antes=$(contar M9)
    matar
    esperar_linhas M9 $((antes + 2)) 120
    sleep 2
    local depois; depois=$(trabalhos | wc -l | tr -d ' ')
    matar
    medir m9-estado 30; sleep 2
    echo "$grupo volta $volta: trabalhos após o retry: $depois de 2; após abrir o app: $(trabalhos | wc -l | tr -d ' ') de 2"
    medir m9-cancelar 30
  done; done
}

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
    a exec-out screencap -p > "$AQUI/coleta/m12-gaveta-$volta.png"
  done
  a shell uiautomator dump /data/local/tmp/tela.xml >/dev/null 2>&1
  local xy; xy=$(a exec-out cat /data/local/tmp/tela.xml | grep -oE 'text="Restauração parada \(onCreate[^>]*bounds="[^"]*"' | head -1 | grep -oE '[0-9]+' | tail -4 | tr '\n' ' ')
  a shell rm -f /data/local/tmp/tela.xml
  echo "posição da notificação: ${xy:-não achada}"
  if [ -n "$xy" ]; then set -- $xy; a shell input tap $(( ($1 + $3) / 2 )) $(( ($2 + $4) / 2 )); fi
  sleep 3
  a exec-out screencap -p > "$AQUI/coleta/m12-toque.png"
  echo "telas abertas pelo toque: $(contar M12-toque)"
  medir abrir-portao 30
}

etapa_limpar() { medir limpar 60; }

mkdir -p "$AQUI/coleta"
instalar
for e in $ETAPAS; do
  echo "== $e ($(date +%H:%M:%S))"
  "etapa_$e"
done
resultado > "$AQUI/coleta/resultado-$SERIAL.jsonl"
echo "Resultados em $AQUI/coleta/resultado-$SERIAL.jsonl"
