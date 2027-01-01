"""Medição da P18 (spec da C-122, seção 15.1): refazer o agendamento devolve o trabalho perdido e não atrasa a tarefa?

Uso: python3 -I p18.py <serial do emulador> perda   [voltas]             casos 1 a 3
     python3 -I p18.py <serial do emulador> espera  [voltas]             caso 4, tarefa em espera depois de "retry"
     python3 -I p18.py <serial do emulador> periodos [períodos] [período em s]   casos 4, 5 e 6, lado a lado
     python3 -I p18.py <serial do emulador> restos                        tira do emulador as cópias do app

Precisa dos APKs em app/build/p18/ (ver README). Cada execução cria coleta/p18-<etapa>-<serial>-<data e hora>/ e nunca regrava.
Processo sempre morto por SIGKILL: na API 36 o "am kill" conta como parada forçada e o WorkManager reagenda tudo sozinho.
"""
import base64
import json
import os
import re
import subprocess
import sys
import time
from datetime import datetime
from pathlib import Path

AQUI = Path(__file__).resolve().parent
sys.path.insert(0, str(AQUI))
import retrato  # noqa: E402

BASE = "br.com.tlmacedo.medicaoc122"
ADB = os.environ.get("ANDROID_HOME", str(Path.home() / "Library/Android/sdk")) + "/platform-tools/adb"
SERIAL, ETAPA = sys.argv[1], sys.argv[2]
if not re.fullmatch(r"emulator-\d+", SERIAL):
    sys.exit("Só emulador.")


def adb(*args: str, binario: bool = False):
    r = subprocess.run([ADB, "-s", SERIAL, *args], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=90)
    return r.stdout if binario else r.stdout.decode("utf-8", "replace").replace("\r", "")


def casca(comando: str) -> str:
    return adb("shell", comando)


PASTA = AQUI / "coleta" / f"p18-{ETAPA}-{SERIAL}-{datetime.now():%Y-%m-%d-%H%M%S}"


def diga(texto: str) -> None:
    linha = f"{datetime.now():%H:%M:%S} {texto}"
    print(linha, flush=True)
    with open(PASTA / "terminal.txt", "a") as f:
        f.write(linha + "\n")


def anotar(**campos) -> dict:
    with open(PASTA / "linhas.jsonl", "a") as f:
        f.write(json.dumps({"serial": SERIAL, **campos}, ensure_ascii=False) + "\n")
    return campos


class Pacote:
    def __init__(self, sufixo: str = ""):
        self.sufixo = sufixo or "base"
        self.pkg = BASE + (f".{sufixo}" if sufixo else "")
        self.fotos = 0

    def instalar(self) -> None:
        casca(f"pm uninstall {self.pkg}")
        saida = adb("install", str(AQUI / "app/build/p18" / f"{self.sufixo}.apk"))
        if "Success" not in saida:
            sys.exit(f"não instalou {self.pkg}: {saida}")
        casca(f"pm grant {self.pkg} android.permission.POST_NOTIFICATIONS")

    def dentro(self, comando: str, binario: bool = False):
        return adb("exec-out", f"run-as {self.pkg} sh -c '{comando}'", binario=binario)

    def linhas(self) -> list:
        saida = []
        for linha in self.dentro("cat files/medicao/resultado.jsonl 2>/dev/null").splitlines():
            try:
                saida.append(json.loads(linha))
            except ValueError:
                pass  # última linha ainda sendo escrita
        return saida

    def gravar(self, nome: str, texto: str | None) -> None:
        """Arquivo de controle gravado de fora, sem iniciar o processo. None apaga."""
        if texto is None:
            self.dentro(f"rm -f no_backup/medicao/{nome}")
            return
        b64 = base64.b64encode(texto.encode()).decode()
        self.dentro(f"mkdir -p no_backup/medicao; echo {b64} | base64 -d > no_backup/medicao/{nome}")
        if self.dentro(f"cat no_backup/medicao/{nome}") != texto:
            sys.exit(f"controle {nome} não gravado em {self.pkg}")

    def pid(self) -> str:
        return casca(f"pidof {self.pkg}").strip()

    def abrir(self, *extras: str) -> None:
        casca(f"am start -n {self.pkg}/{BASE}.TelaMedicao {' '.join(extras)}")

    def medir(self, nome: str, *extras: str) -> None:
        conta = lambda: sum(1 for x in self.linhas() if x["medicao"] == "FIM" and x["de"] == nome)  # noqa: E731
        antes = conta()
        self.abrir("--es medicao", nome, *extras)
        for _ in range(60):
            if conta() > antes:
                return
            time.sleep(0.5)
        raise RuntimeError(f"{nome} não terminou")

    def matar(self, inicio: bool = True) -> None:
        if inicio:
            casca("input keyevent HOME")
            time.sleep(1.5)
        for p in self.pid().split():
            casca(f"run-as {self.pkg} kill -9 {p}")
        for _ in range(30):
            if not self.pid():
                return
            time.sleep(0.3)
        raise RuntimeError(f"{self.pkg} não morreu")

    def foto(self, momento: str, **extra) -> dict:
        """Banco do WorkManager e dumpsys do JobScheduler, lidos por fora."""
        self.fotos += 1
        rotulo = f"{self.sufixo}-{self.fotos:03d}-{momento}"
        pid = self.pid()
        bruto = casca("dumpsys jobscheduler")
        # Bloco inteiro de cada trabalho: da linha JOB até a próxima linha com o mesmo recuo ou menor.
        blocos = re.findall(rf"^  JOB [^\n]*{re.escape(self.pkg)}/[^\n]*\n(?:   +[^\n]*\n)*", bruto, re.M)
        (PASTA / f"{rotulo}.dumpsys").write_text("".join(blocos))
        for f in ("workdb", "workdb-wal"):
            (PASTA / f"{rotulo}.{f}").write_bytes(self.dentro(f"cat no_backup/androidx.work.{f} 2>/dev/null", binario=True))
        r = retrato.tarefas(PASTA, rotulo)
        for t in r["tarefas"]:
            t["tem_trabalho"] = t["numero_no_sistema"] is not None and t["numero_no_sistema"] in r["trabalhos"]
        anotar(tipo="foto", pacote=self.sufixo, momento=momento, rotulo=rotulo, hora=agora_ms(), pid=pid, retrato=r, **extra)
        return {"pid": pid, "hora": agora_ms(), **r}

    def guardar(self) -> None:
        (PASTA / f"resultado-{self.sufixo}.jsonl").write_bytes(
            self.dentro("cat files/medicao/resultado.jsonl 2>/dev/null", binario=True))


def agora_ms() -> int:
    """Hora do aparelho, a mesma das linhas do app. `date +%s%3N` não existe na API 26."""
    return int((time.time() + DESVIO) * 1000)


def medir_desvio() -> float:
    antes = time.time()
    s = float(casca("date +%s").strip())
    return round(s + 0.5 - (antes + time.time()) / 2, 1)


def logcat_continuo():
    casca("logcat -G 16M")
    casca("logcat -c")
    saida = open(PASTA / "logcat.txt", "wb")
    return subprocess.Popen([ADB, "-s", SERIAL, "logcat", "-v", "epoch", "MEDICAO:I", "WM-ForceStopRunnable:V", "WM-Processor:V",
                             "WM-SystemJobScheduler:V", "WM-SystemJobService:V", "WM-WorkerWrapper:V", "WM-Schedulers:V",
                             "WM-GreedyScheduler:V", "WM-DelayedWorkTracker:V", "*:S"], stdout=saida, stderr=subprocess.DEVNULL)


def paradas_forcadas() -> int:
    """Partidas em que o WorkManager reagendou tudo por conta própria: invalidam a volta."""
    return len(re.findall(r"force-stopped, rescheduling|Rescheduling Workers", (PASTA / "logcat.txt").read_text(errors="replace")))


def pedido(tarefas: list, **extra) -> str:
    return json.dumps({"tarefas": tarefas, **extra})


def rodadas(linhas: list, tarefa: str, desde: int) -> list:
    return [x for x in linhas if x["medicao"] == "M9-inicio" and tarefa in x["tarefa"] and x["hora"] > desde]


# ---- Casos 1 a 3 ----

BRACOS = {
    "KEEP": [{"nome": "periodica", "politica": "KEEP", "periodo_s": 900, "recuo_s": 75},
             {"nome": "avulsa", "politica": "KEEP", "espera_s": 45, "recuo_s": 75}],
    "UPDATE": [{"nome": "periodica", "politica": "UPDATE", "periodo_s": 900, "recuo_s": 75}],
    "REPLACE": [{"nome": "avulsa", "politica": "REPLACE", "espera_s": 45, "recuo_s": 75}],
}


def volta_perda(p: Pacote, braco: str, volta: int) -> dict:
    p.gravar("p18", None)
    for m in ("abrir-portao", "m9-cancelar", "m9-podar"):
        p.medir(m)
    p.medir("m9-agendar", "--ei espera_s 8", "--ei recuo_s 75")
    p.medir("fechar-portao", "--es estado aplicando")
    antes = sum(1 for x in p.linhas() if x["medicao"] == "M9")
    p.matar()
    for _ in range(150):
        if sum(1 for x in p.linhas() if x["medicao"] == "M9") >= antes + 2:
            break
        time.sleep(1)
    else:
        raise RuntimeError("as duas tarefas não responderam retry")
    time.sleep(2)
    p.foto("1-apos-retry", braco=braco, volta=volta)
    p.medir("m9-perder")
    p.matar()
    # Portão aberto e pedido gravados de fora, com o processo morto: a próxima partida é a observada.
    p.dentro("rm -rf no_backup/restauracao_local")
    p.gravar("p18", pedido(BRACOS[braco], uso_unico=True))
    forcadas = paradas_forcadas()
    a = p.foto("2-antes-da-partida", braco=braco, volta=volta)
    partida = agora_ms()
    p.abrir()
    for _ in range(40):
        feitos = [x for x in p.linhas() if x["medicao"] == "P18-reenfileirou" and x["hora"] >= partida - 2000]
        if any(x["ultima"] for x in feitos):
            break
        time.sleep(0.5)
    else:
        raise RuntimeError("a partida não reenfileirou")
    time.sleep(3)
    p.foto("3-processo-vivo", braco=braco, volta=volta)
    p.matar()
    m = p.foto("4-processo-morto", braco=braco, volta=volta)
    limite = max(t["prazo"] for t in m["tarefas"]) + 75_000
    alvos = [t["nome"] for t in BRACOS[braco]]
    while agora_ms() < limite:
        time.sleep(3)
        if braco != "KEEP" and all(rodadas(p.linhas(), t, partida) for t in alvos):
            time.sleep(6)
            break
    f = p.foto("5-fim", braco=braco, volta=volta)
    linhas = p.linhas()
    validade = {
        "enfileiradas_antes": all(t["estado"] == "ENQUEUED" for t in a["tarefas"]) and len(a["tarefas"]) == 2,
        "sem_trabalho_antes": a["trabalhos"] == [], "sem_numero_antes": a["numeros_no_banco"] == 0, "sem_processo_antes": a["pid"] == "",
        "sem_parada_forcada": paradas_forcadas() == forcadas and a["last_force_stop_ms"] == f["last_force_stop_ms"],
        "reenfileirou_ok": all(x["resultado"] == "ok" for x in feitos) and len(feitos) == len(alvos),
        "morto_antes_do_prazo": m["pid"] == "" and all(m["hora"] < t["prazo"] for t in m["tarefas"]),
        "nada_rodou_antes_da_morte": not any(rodadas(linhas, t, partida) and rodadas(linhas, t, partida)[0]["hora"] < m["hora"]
                                             for t in ("periodica", "avulsa")),
    }
    r = {"tipo": "perda", "braco": braco, "volta": volta, "valida": all(validade.values()), "validade": validade, "tarefas": {}}
    for t in m["tarefas"]:
        rod = rodadas(linhas, t["tarefa"], partida)
        r["tarefas"][t["tarefa"]] = {
            "reenfileirada": t["tarefa"] in alvos, "trabalho_voltou": t["tem_trabalho"], "rodou": bool(rod),
            "em_outro_processo": bool(rod) and rod[0]["pid"] != feitos[0]["pid"],
            "atraso_s": round((rod[0]["hora"] - t["prazo"]) / 1000, 1) if rod else None, "execucoes": len(rod)}
    anotar(**r)
    diga(json.dumps(r, ensure_ascii=False))
    p.matar(inicio=False)
    return r


def etapa_perda() -> None:
    p = Pacote()
    p.instalar()
    for volta in range(1, int(sys.argv[3] if len(sys.argv) > 3 else 5) + 1):
        for braco in BRACOS:
            diga(f"-- {braco}, volta {volta}")
            try:
                volta_perda(p, braco, volta)
            except RuntimeError as e:
                anotar(tipo="perda", braco=braco, volta=volta, valida=False, erro=str(e))
                diga(f"ERRO, volta inválida: {e}")
            p.guardar()


# ---- Caso 4, em espera depois de "retry" ----

def partida_e_morte(p: Pacote, momento: str) -> dict:
    """Uma partida pela tela, com o processo morto antes e depois. Espera o reenfileiramento acabar, quando o pacote tem pedido."""
    antes = len(p.linhas())
    p.foto(f"{momento}-antes")
    p.abrir()
    for _ in range(40):
        if any(x["medicao"] == "P18-reenfileirou" and x["ultima"] for x in p.linhas()[antes:]):
            break
        time.sleep(0.5)
    else:
        diga(f"AVISO {p.sufixo}: partida {momento} sem reenfileiramento")
    time.sleep(2)
    p.matar()
    return p.foto(f"{momento}-depois")


def etapa_espera() -> None:
    sujeito, controle = Pacote("c4"), Pacote("ctl")
    for p in (sujeito, controle):
        p.instalar()
        p.medir("m9-podar")
        p.gravar("repete_na_primeira", "sim")
    tarefa = [{"nome": "periodica", "politica": "UPDATE", "periodo_s": 900, "recuo_s": 120}]
    for volta in range(1, int(sys.argv[3] if len(sys.argv) > 3 else 5) + 1):
        diga(f"-- espera, volta {volta}")
        desde, prazos = {}, {}
        for p, unico in ((sujeito, False), (controle, True)):
            p.gravar("p18", None)
            p.medir("m9-cancelar")
            p.medir("m9-podar")
            p.matar()
            p.gravar("p18", pedido(tarefa, uso_unico=unico))
            desde[p.sufixo] = agora_ms()
            p.abrir()
            for _ in range(60):
                if any(x["medicao"] == "M9" and x["hora"] > desde[p.sufixo] for x in p.linhas()):
                    break
                time.sleep(0.5)
            time.sleep(2)
            p.matar()
            desde[p.sufixo] = agora_ms()
            f = p.foto("apos-retry", volta=volta)
            prazos[p.sufixo] = f["tarefas"][0]["prazo"]
        partidas = []
        for fracao in (0.3, 0.5, 0.7, 0.85):
            espera = prazos["c4"] - 120_000 * (1 - fracao) - agora_ms()
            if espera < 0:
                continue
            time.sleep(espera / 1000)
            f = partida_e_morte(sujeito, f"volta{volta}-partida{len(partidas) + 1}")
            partidas.append({"prazo_mudou_ms": f["tarefas"][0]["prazo"] - prazos["c4"], "geracao": f["tarefas"][0]["geracao"],
                             "tem_trabalho": f["tarefas"][0]["tem_trabalho"], "antes_do_prazo": agora_ms() < prazos["c4"]})
        while agora_ms() < max(prazos.values()) + 240_000:
            time.sleep(3)
            if all(rodadas(p.linhas(), "periodica", desde[p.sufixo]) for p in (sujeito, controle)):
                time.sleep(6)
                break
        r = {"tipo": "espera", "volta": volta, "partidas": partidas}
        for p in (sujeito, controle):
            rod = rodadas(p.linhas(), "periodica", desde[p.sufixo])
            r[p.sufixo] = {"rodou": bool(rod), "execucoes": len(rod), "tentativa": rod[0]["tentativa"] if rod else None,
                           "atraso_s": round((rod[0]["hora"] - prazos[p.sufixo]) / 1000, 1) if rod else None}
            if p.pid():
                p.matar(inicio=False)
            r[p.sufixo]["trabalho_para_o_seguinte"] = p.foto("fim", volta=volta)["tarefas"][0]["tem_trabalho"]
            p.guardar()
        anotar(**r)
        diga(json.dumps(r, ensure_ascii=False))


# ---- Casos 4, 5 e 6, por vários períodos ----

def etapa_periodos() -> None:
    alvo = int(sys.argv[3] if len(sys.argv) > 3 else 5)
    periodo = int(sys.argv[4] if len(sys.argv) > 4 else 900)
    uma = [{"nome": "periodica", "politica": "UPDATE", "periodo_s": periodo}]
    duas = [{"nome": n, "politica": "UPDATE", "periodo_s": periodo} for n in ("periodica", "gemea")]
    # Cada caso é uma cópia do app, com processo e WorkManager próprios. duracao: quanto a tarefa leva.
    casos = {
        "ctl": (pedido(uma, uso_unico=True), 300),                 # caso 4, controle sem UPDATE depois do primeiro agendamento
        "c4": (pedido(uma), 300),                                  # caso 4, partidas dentro do período
        "c5n": (pedido(uma), 300),                                 # caso 5, ordem natural
        "c5a": (pedido(uma, segurar_oncreate_ms=1500), 300),       # caso 5, UPDATE antes da tarefa (onCreate lento)
        "c5m": (pedido(uma, atraso_ms=2000), 4000),                # caso 5, UPDATE com a tarefa rodando
        "c5d": (pedido(uma, atraso_ms=4000), 300),                 # caso 5, UPDATE depois de a tarefa terminar
        "c6": (pedido(duas), 300),                                 # caso 6, duas de prazos juntos
    }
    pacotes = {s: Pacote(s) for s in casos}
    estado = {}
    for s, p in pacotes.items():
        p.instalar()
        p.medir("m9-podar")
        p.matar()
        p.gravar("duracao_ms", str(casos[s][1]))
        p.gravar("p18", casos[s][0])
    passo = max(8, periodo // 12)
    for s, p in pacotes.items():
        # Prazos afastados entre as cópias, para uma não atrapalhar a outra.
        inicio = time.time()
        estado[s] = {"vistas": len(p.linhas()), "ultimo": time.time(), "periodos": -1, "prazo": {}, "partidas": [], "perda": None, "feitas": 0}
        p.abrir()
        estado[s]["tela"] = True
        time.sleep(max(0, passo - (time.time() - inicio)))
        vigiar(pacotes, estado, periodo, alvo, so={s})
    diga("todas as cópias agendadas")
    limite = time.time() + (alvo + 1.5) * periodo + 300
    while time.time() < limite and any(e["periodos"] < alvo for e in estado.values()):
        vigiar(pacotes, estado, periodo, alvo)
        time.sleep(2)
    for p in pacotes.values():
        p.gravar("p18", None)
        p.guardar()
        p.foto("fim")
    diga(json.dumps({s: e["periodos"] for s, e in estado.items()}))


def vigiar(pacotes: dict, estado: dict, periodo: int, alvo: int, so: set | None = None) -> None:
    for s, p in pacotes.items():
        if (so and s not in so) or s not in estado:
            continue
        e = estado[s]
        linhas = p.linhas()
        novas = linhas[e["vistas"]:]
        if novas:
            e["vistas"], e["ultimo"] = len(linhas), time.time()
            e.setdefault("do_processo", []).extend(novas)
        vivo = p.pid()
        # Ociosidade conta do nascimento do processo ou da última linha, o que for mais recente: pela última linha só, o vigia matava
        # processos que tinham acabado de nascer.
        if vivo != e.get("pid"):
            e["pid"], e["nasceu"] = vivo, time.time()
        if vivo and time.time() - max(e["ultimo"], e["nasceu"]) > 10:
            p.matar(inicio=e.pop("tela", False))
            f = p.foto("apos-execucao")
            conferir(p, e, f, periodo)
        elif not vivo:
            agora = agora_ms()
            # Caso 4: partidas pela tela dentro do período.
            if e["partidas"] and agora >= e["partidas"][0]:
                e["partidas"].pop(0)
                if agora < min(e["prazo"].values()) - 12_000:
                    f = partida_e_morte(p, "partida")
                    e["feitas"] += 1
                    mudou = {t["tarefa"]: t["prazo"] - e["prazo"][t["tarefa"]] for t in f["tarefas"]}
                    anotar(tipo="partida", pacote=s, prazo_mudou_ms=mudou, geracao=[t["geracao"] for t in f["tarefas"]],
                           tem_trabalho=[t["tem_trabalho"] for t in f["tarefas"]])
                    e["vistas"], e["ultimo"] = len(p.linhas()), time.time()
            # Perda: no caso 6, a partida seguinte é logo; nos outros, só depois de confirmar que a tarefa não rodou no prazo.
            elif e["perda"] and agora >= e["perda"]:
                e["perda"] = None
                diga(f"{s}: partida de reparo")
                f = partida_e_morte(p, "reparo")
                anotar(tipo="reparo", pacote=s, tem_trabalho={t["tarefa"]: t["tem_trabalho"] for t in f["tarefas"]})
                diga(f"{s}: depois do reparo, trabalho: { {t['tarefa']: t['tem_trabalho'] for t in f['tarefas']} }")
                e["vistas"], e["ultimo"] = len(p.linhas()), time.time()
                e["prazo"] = {t["tarefa"]: t["prazo"] for t in f["tarefas"]}
            elif e["prazo"] and not e["perda"] and agora > max(e["prazo"].values()) + 120_000 and not e.get("atrasada"):
                e["atrasada"] = True
                p.foto("atrasada")
                diga(f"{s}: ATENÇÃO, 120 s depois do prazo e não rodou")


def conferir(p: Pacote, e: dict, f: dict, periodo: int) -> None:
    """Depois de uma execução, com o processo morto: o que veio primeiro, o atraso e se ficou trabalho para o período seguinte."""
    linhas = e.pop("do_processo", [])
    r = {"tipo": "periodo", "pacote": p.sufixo, "n": e["periodos"] + 1, "tarefas": {}}
    for t in f["tarefas"]:
        nome = t["tarefa"]
        ini = [x for x in linhas if x["medicao"] == "M9-inicio" and nome in x["tarefa"]]
        fim = [x for x in linhas if x["medicao"] == "M9" and nome in x["tarefa"]]
        up = [x for x in linhas if x["medicao"] == "P18-reenfileirou" and x["tarefa"] == nome]
        ordem = "UPDATE, e a tarefa não começou" if up and not ini else None
        if ini and up:
            i, g = ini[0], up[0]
            ordem = ("UPDATE antes" if g["hora"] <= i["hora"] else "UPDATE durante" if fim and g["inicio"] < fim[0]["hora"] else "UPDATE depois")
            if g["inicio"] <= i["hora"] < g["hora"]:
                ordem = "ao mesmo tempo"
        r["tarefas"][nome] = {
            "rodou": len(ini), "terminou": len(fim), "processos": len({x["pid"] for x in ini}), "ordem": ordem,
            "atraso_s": round((ini[0]["hora"] - e["prazo"][nome]) / 1000, 1) if ini and nome in e["prazo"] else None,
            "trabalho_para_o_seguinte": t["tem_trabalho"], "geracao": t["geracao"], "estado": t["estado"], "periodos_no_banco": t["periodos"]}
    anotar(**r)
    diga(json.dumps(r, ensure_ascii=False))
    if any(x["rodou"] for x in r["tarefas"].values()):
        e["periodos"] += 1
        e["atrasada"] = False
    e["prazo"] = {t["tarefa"]: t["prazo"] for t in f["tarefas"]}
    sem = [t for t in f["tarefas"] if not t["tem_trabalho"]]
    if sem:
        anotar(tipo="perda-vista", pacote=p.sufixo, tarefas=[t["tarefa"] for t in sem])
        diga(f"{p.sufixo}: PERDA, sem trabalho: {[t['tarefa'] for t in sem]}")
        e["perda"] = agora_ms() if p.sufixo == "c6" else max(t["prazo"] for t in sem) + 60_000
    if p.sufixo == "c4" and not sem:
        prazo = e["prazo"]["periodica"]
        e["partidas"] = [prazo - periodo * 1000 * x for x in (0.75, 0.55, 0.35, 0.2)]


PASTA.mkdir(parents=True)
if casca("getprop ro.kernel.qemu").strip() != "1":
    sys.exit("Só emulador.")
DESVIO = medir_desvio()
if ETAPA == "restos":
    for x in re.findall(rf"package:({re.escape(BASE)}\S*)", casca("pm list packages")):
        diga(f"{x}: {casca(f'pm uninstall {x}').strip()}")
    sys.exit()
REGISTRO = logcat_continuo()
try:
    diga(f"{ETAPA} em {SERIAL}, API {casca('getprop ro.build.version.sdk').strip()}, desvio do relógio {DESVIO} s, coleta em {PASTA}")
    {"perda": etapa_perda, "espera": etapa_espera, "periodos": etapa_periodos}[ETAPA]()
    casca("sync")
finally:
    time.sleep(1)
    REGISTRO.terminate()
