# Funções comuns dos roteiros. Uso: source comum.sh <serial>
# Todo comando adb leva o serial explícito. Aparelho físico só com APARELHO_FISICO=sim no ambiente.
set -u
SERIAL="${1:?informe o serial (adb devices)}"
PKG=br.com.tlmacedo.medicaoc122
ADB="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
AQUI="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

a() { "$ADB" -s "$SERIAL" "$@"; }

if [ "$(a shell getprop ro.kernel.qemu | tr -d '\r')" != "1" ] && [ "${APARELHO_FISICO:-nao}" != "sim" ]; then
  echo "ERRO: $SERIAL não é emulador. Leia o README antes de rodar em aparelho." >&2
  exit 1
fi

# O erro é descartado dentro do aparelho: o exec-out devolve a saída de erro misturada à saída padrão. Em app recém-instalado, o
# "cat: ... No such file" contava como uma linha já existente, e a primeira linha da medição era cortada da coleta.
ler() { a exec-out "run-as $PKG sh -c 'cat $1 2>/dev/null'"; }
resultado() { ler files/medicao/resultado.jsonl; }
contar_fim() { resultado | grep -a -c "\"medicao\":\"FIM\".*\"de\":\"$1\""; }

# medir <nome> [limite_s] [extras do am start]: roda uma medição e espera ela gravar o FIM.
medir() {
  local nome="$1" limite="${2:-300}"; shift; [ $# -gt 0 ] && shift
  local antes; antes=$(contar_fim "$nome")
  a shell am start -n $PKG/.TelaMedicao --es medicao "$nome" "$@" >/dev/null
  for _ in $(seq 1 "$limite"); do
    [ "$(contar_fim "$nome")" -gt "$antes" ] && return 0
    sleep 1
  done
  echo "ERRO: $nome não terminou em ${limite}s" >&2
  return 1
}
