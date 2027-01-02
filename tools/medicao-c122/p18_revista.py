"""Nova medição da P18 (spec da C-122, revisão 10, seção 15.1): o reparo com UPDATE sai só quando a tela abre.

Uso: python3 -I p18_revista.py <serial do emulador> <etapa> [n]
Etapas: e (uma vez por abertura) | c (trabalho sumido) | a (partida sem tela) | b1, b2 (corrida com a tela) | d (perda produzida e
        nova abertura) | f (instalação nova) | restos (tira as cópias do app)

Precisa de nove cópias do app em app/build/p18r/p1.apk a p9.apk (ver README). O papel de cada cópia vem do arquivo de controle "regra":
  nova    KEEP na partida e UPDATE no ON_START   |  antiga   UPDATE em toda partida
  so_keep KEEP na partida e nada na tela         |  controle nenhum pedido
Processo sempre morto por SIGKILL. Cada execução cria coleta/p18r-<etapa>-<serial>-<data e hora>/ e nunca regrava.
"""
import base64
import gzip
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
ALVO = int(sys.argv[3]) if len(sys.argv) > 3 else {"a": 20, "b1": 10, "b2": 10, "c": 6, "d": 5, "e": 10, "f": 10}.get(ETAPA, 0)
if not re.fullmatch(r"emulator-\d+", SERIAL):
    sys.exit("Só emulador.")
PASTA = AQUI / "coleta" / f"p18r-{ETAPA}-{SERIAL}-{datetime.now():%Y-%m-%d-%H%M%S}"

APKS = AQUI / "app/build/p18r"


def adb(*args: str, binario: bool = False, limite_s: int = 120):
    r = subprocess.run([ADB, "-s", SERIAL, *args], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=limite_s)
    return r.stdout if binario else r.stdout.decode("utf-8", "replace").replace("\r", "")


def casca(comando: str, limite_s: int = 120) -> str:
    return adb("shell", comando, limite_s=limite_s)


def diga(texto: str) -> None:
    linha = f"{datetime.now():%H:%M:%S} {texto}"
    print(linha, flush=True)
    with open(PASTA / "terminal.txt", "a") as f:
        f.write(linha + "\n")


def anotar(**campos) -> dict:
    with open(PASTA / "linhas.jsonl", "a") as f:
        f.write(json.dumps({"serial": SERIAL, **campos}, ensure_ascii=False) + "\n")
    return campos


def medir_desvio() -> float:
    """Relógio do aparelho menos o do computador, pela tentativa de ida e volta mais curta."""
    melhor, boas = None, 0
    for _ in range(12):
        antes = time.time()
        texto = casca("echo $EPOCHREALTIME").strip()
        depois = time.time()
        if not re.fullmatch(r"\d+\.\d+", texto):  # o adb às vezes devolve vazio: uma leitura perdida não derruba a etapa
            continue
        s = float(texto)
        if melhor is None or depois - antes < melhor[0]:
            melhor = (depois - antes, s - (antes + depois) / 2)
        boas += 1
        if boas == 4:
            break
    return round(melhor[1], 3)


def agora() -> int:
    """Hora do aparelho. O relógio do emulador anda em ritmo próprio: o desvio é medido de novo a cada 20 s."""
    global DESVIO, MEDIDO
    if time.time() - MEDIDO > 20:
        DESVIO, MEDIDO = medir_desvio(), time.time()
    return int((time.time() + DESVIO) * 1000)


def dormir_ate(hora_ms: float) -> None:
    time.sleep(max(0, (hora_ms - agora()) / 1000))


def regra(papel: str, recuo_s: int) -> str:
    origens = {"nova": {"partida": "KEEP", "tela": "UPDATE"}, "antiga": {"partida": "UPDATE"}, "so_keep": {"partida": "KEEP"}, "controle": {},
               # Medição curta (p18_curta.py): a regra da revisão 11 e, como controle dela, a da revisão 10.
               "curta": {"partida": "KEEP", "tela": "UPDATE", "espera_ms": 10_000, "uma_vez": True}, "sem_espera": {"partida": "KEEP", "tela": "UPDATE"}}
    return json.dumps({"papel": papel, "recuo_s": recuo_s, **origens[papel]})


class Copia:
    def __init__(self, n: int):
        self.nome, self.pkg, self.papel, self.fotos = f"p{n}", f"{BASE}.p{n}", "", 0

    def instalar(self) -> None:
        casca(f"pm uninstall {self.pkg}")
        saida = adb("install", str(APKS / f"{self.nome}.apk"))
        if "Success" not in saida:
            raise RuntimeError(f"não instalou {self.pkg}: {saida}")

    def dentro(self, comando: str, binario: bool = False):
        return adb("exec-out", f"run-as {self.pkg} sh -c '{comando}'", binario=binario)

    def gravar(self, nome: str, texto: str) -> None:
        """Arquivo de controle gravado de fora, sem iniciar o processo."""
        b64 = base64.b64encode(texto.encode()).decode()
        self.dentro(f"mkdir -p no_backup/medicao; echo {b64} | base64 -d > no_backup/medicao/{nome}")
        if self.dentro(f"cat no_backup/medicao/{nome}") != texto:
            raise RuntimeError(f"controle {nome} não gravado em {self.nome}")

    def papel_de(self, papel: str, recuo_s: int) -> None:
        self.papel = papel
        self.gravar("regra", regra(papel, recuo_s))

    def linhas(self, desde: int = 0) -> list:
        saida = []
        for linha in self.dentro("cat files/medicao/resultado.jsonl 2>/dev/null").splitlines():
            try:
                x = json.loads(linha)
            except ValueError:
                continue  # última linha ainda sendo escrita
            if x["hora"] >= desde:
                saida.append(x)
        return saida

    def pid(self) -> str:
        return casca(f"pidof {self.pkg}").strip()

    def abrir(self, *extras: str, nova: bool = False) -> int:
        """`nova` limpa a tarefa (savedInstanceState nulo); sem isso, o sistema devolve a tarefa que houver."""
        saida = casca(f"echo T $EPOCHREALTIME; cmd activity start-activity {'-f 0x10008000' if nova else ''} -n {self.pkg}/{BASE}.TelaMedicao {' '.join(extras)}")
        if "Error" in saida:
            raise RuntimeError(f"tela não abriu em {self.nome}: {saida}")
        return int(float(re.search(r"T (\d+\.\d+)", saida)[1]) * 1000)

    def guardar(self) -> None:
        with open(PASTA / f"resultado-{self.nome}.jsonl", "ab") as f:
            f.write(self.dentro("cat files/medicao/resultado.jsonl 2>/dev/null", binario=True))


def fotografar(copias: list, momento: str, **extra) -> dict:
    """Um dumpsys do JobScheduler para todas as cópias e o banco do WorkManager de cada uma, lidos por fora."""
    global FOTOS
    FOTOS += 1
    for _ in range(3):
        bruto = casca("dumpsys jobscheduler")
        # Dump cortado ou com erro não pode virar "sem trabalho".
        if len(bruto) > 3000 and re.search(r"^\S.*Registered \d+ jobs|^Registered \d+ jobs|^  JOB ", bruto, re.M) and re.search(r"^Active jobs:|mReportedActive", bruto, re.M):
            break
        time.sleep(1)
    else:
        raise RuntimeError("dumpsys jobscheduler incompleto")
    with gzip.open(PASTA / f"{FOTOS:04d}-{momento}.dumpsys.gz", "wt") as f:
        f.write(bruto)
    saida = {}
    for c in copias:
        blocos = re.findall(rf"^  JOB [^\n]*{re.escape(c.pkg)}/[^\n]*\n(?:   +[^\n]*\n)*", bruto, re.M)
        rotulo = f"{FOTOS:04d}-{momento}-{c.nome}"
        (PASTA / f"{rotulo}.dumpsys").write_text("".join(blocos))
        for tentativa in range(3):
            for f in ("workdb", "workdb-wal"):
                (PASTA / f"{rotulo}.{f}").write_bytes(c.dentro(f"cat no_backup/androidx.work.{f} 2>/dev/null", binario=True))
            try:
                r = retrato.tarefas(PASTA, rotulo)
                break
            except Exception as e:  # cópia feita no meio de uma gravação
                if tentativa == 2:
                    raise RuntimeError(f"banco ilegível em {rotulo}: {e}") from e
                time.sleep(1)
        t = r["tarefas"][0] if len(r["tarefas"]) == 1 else None
        if t:
            t["tem_trabalho"] = bool(r["trabalhos"]) and t["numero_no_sistema"] in r["trabalhos"]
        saida[c.nome] = anotar(tipo="foto", momento=momento, copia=c.nome, papel=c.papel, rotulo=rotulo, hora=agora(), pid=c.pid(),
                               tarefa=t, tarefas=len(r["tarefas"]), trabalhos=r["trabalhos"], numeros=r["numeros_no_banco"], **extra)
    return saida


def boa(f: dict) -> bool:
    """Concluiu, pelo banco do WorkManager, e tem trabalho no JobScheduler para o período seguinte."""
    t = f["tarefa"]
    return bool(t) and t["estado"] == "ENQUEUED" and t["tentativas"] == 0 and t["periodos"] >= 1 and t["tem_trabalho"]


def sumida(f: dict) -> bool:
    t = f["tarefa"]
    return bool(t) and t["estado"] == "ENQUEUED" and not f["trabalhos"] and f["numeros"] == 0 and f["pid"] == ""


def matar(copias: list, inicio: bool = True) -> None:
    if inicio:
        casca("input keyevent HOME")
        time.sleep(1.5)
    for _ in range(10):
        vivos = casca("; ".join(f"for p in $(pidof {c.pkg}); do run-as {c.pkg} kill -9 $p; echo vivo; done" for c in copias))
        if "vivo" not in vivos:
            return
        time.sleep(0.3)
    raise RuntimeError("processo não morreu")


def esperar(condicao, limite_s: float, o_que: str) -> None:
    fim = time.time() + limite_s
    while time.time() < fim:
        if condicao():
            return
        time.sleep(0.4)
    raise RuntimeError(f"não aconteceu em {limite_s} s: {o_que}")


def pedidos(linhas: list, origem: str) -> list:
    return [x for x in linhas if x["medicao"] == "P18R-pedido" and x["origem"] == origem]


def eventos(linhas: list, nome: str) -> list:
    return [x for x in linhas if x["medicao"] == "P18R-evento" and x["evento"] == nome]


def esperar_pedidos(c: Copia, desde: int) -> None:
    """Morte só depois de o enfileiramento terminar."""
    quer = {"nova": ["partida", "tela"], "antiga": ["partida"], "so_keep": ["partida"], "controle": []}[c.papel]
    esperar(lambda: all(pedidos(c.linhas(desde), o) for o in quer) and eventos(c.linhas(desde), "tela criada"), 25, f"pedidos de {c.nome}")


def paradas_forcadas() -> int:
    return len(re.findall(r"force-stopped, rescheduling|Rescheduling Workers", (PASTA / "logcat.txt").read_text(errors="replace")))


# ---- Preparo: tarefa em espera depois de "retry" ----

def em_espera(copias: list, recuo_s, passo_s: float = 2.0) -> dict:
    """Dados zerados, primeiro agendamento só com KEEP, a primeira execução responde retry. Fim: processo morto e tarefa em espera.
    `recuo_s` é um número para todas ou um por cópia."""
    for c in copias:
        casca(f"pm clear {c.pkg}")
        c.papel_de("so_keep", recuo_s[c.nome] if isinstance(recuo_s, dict) else recuo_s)
        c.gravar("repete_na_primeira", "sim")
    desde = agora()
    for c in copias:
        t = time.time()
        c.abrir(nova=True)
        # Uma tela por vez: aberta em cima da outra, a API 26 descarta a primeira sem criar o processo.
        esperar(lambda: any(x["medicao"] == "M9" and x["resposta"].startswith("retry") for x in c.linhas(desde)), 40, f"retry de {c.nome}")
        time.sleep(max(0, passo_s - (time.time() - t)))
    time.sleep(2)
    matar(copias)
    for c in copias:
        c.dentro("rm -f no_backup/medicao/repete_na_primeira")
    return fotografar(copias, "apos-retry")


def em_espera_ok(f: dict) -> bool:
    t = f["tarefa"]
    return bool(t) and t["estado"] == "ENQUEUED" and t["tentativas"] == 1 and t["tem_trabalho"] and f["pid"] == ""


def esperar_execucoes(copias: list, desde: int, limite_ms: float, parar=None) -> None:
    """Espera cada cópia nascer pelo próprio trabalho, deixa o processo viver 10 s e mata por SIGKILL."""
    faltam = list(copias)
    while faltam and agora() < limite_ms:
        for c in list(faltam):
            linhas = c.linhas(desde)
            nascidas = eventos(linhas, "partida")
            if nascidas and agora() - nascidas[-1]["quando"] > 10_000 and agora() - linhas[-1]["hora"] > 5_000:
                matar([c], inicio=False)
                faltam.remove(c)
        if parar and parar(faltam):
            break
        time.sleep(1.5)
    matar(copias, inicio=False)


def sobre_a_partida(c: Copia, desde: int) -> dict:
    """O que a partida sem tela fez: prova positiva da partida e do KEEP, e contagem de ON_START, telas e UPDATE."""
    linhas = c.linhas(desde)
    return {"partidas": len(eventos(linhas, "partida")), "on_start": len(eventos(linhas, "ON_START")), "telas": len(eventos(linhas, "tela criada")),
            "keep": sum(x["politica"] == "KEEP" and x["resultado"] == "ok" for x in pedidos(linhas, "partida")),
            "update": sum(x["medicao"] == "P18R-pedido" and x["politica"] == "UPDATE" for x in linhas),
            "comecou": sum(x["medicao"] == "M9-inicio" for x in linhas), "terminou": sum(x["medicao"] == "M9" for x in linhas),
            "pids": sorted({x["pid"] for x in linhas})}


def limite_entrega() -> int:
    return 90_000 if API == 26 else 300_000


# ---- (a) partida sem tela ----

# A API 36 leva mais tempo para abrir as oito telas; as quatro aberturas têm de caber na espera.
RECUO_A = 180 if adb("shell", "getprop ro.build.version.sdk").strip() == "26" else 270

def etapa_a() -> None:
    novas, antigas, ctl = [Copia(i) for i in (1, 2, 3, 4)], [Copia(i) for i in (5, 6, 7, 8)], Copia(9)
    todas = novas + antigas + [ctl]
    for c in todas:
        c.instalar()
    soma = {"nova": [0, 0], "antiga": [0, 0]}
    for volta in range(1, 3 * -(-ALVO // 4) + 1):
        if soma["nova"][1] >= ALVO:
            break
        diga(f"-- a, volta {volta}")
        try:
            f0 = em_espera(todas, RECUO_A)
        except RuntimeError as e:
            diga(f"ERRO no preparo: {e}")
            continue
        for c in todas:
            c.papel_de("nova" if c in novas else "antiga" if c in antigas else "controle", RECUO_A)
        prazos = {c.nome: f0[c.nome]["tarefa"]["prazo"] for c in todas}
        vale = {c.nome: em_espera_ok(f0[c.nome]) for c in todas}
        primeiro, t0 = min(prazos.values()), agora()
        aberturas = {c.nome: 0 for c in todas}
        mudou = {c.nome: [] for c in todas}
        duracao = 24_000
        for k in range(4):
            dormir_ate(t0 + k * (primeiro - 12_000 - duracao - t0) / 3)
            inicio = agora()
            if inicio + duracao > primeiro - 3_000:
                diga(f"sem tempo para a abertura {k + 1}")
                break
            for c in novas + antigas:
                try:
                    esperar_pedidos(c, c.abrir())
                except RuntimeError as e:
                    vale[c.nome] = False
                    diga(f"AVISO {e}")
            time.sleep(1)
            matar(novas + antigas)
            f = fotografar(novas + antigas, f"abertura{k + 1}", volta=volta)
            duracao = agora() - inicio
            for c in novas + antigas:
                x = f[c.nome]
                aberturas[c.nome] += 1
                mudou[c.nome].append(x["tarefa"]["prazo"] - prazos[c.nome])
                if x["hora"] > prazos[c.nome] or not x["tarefa"]["tem_trabalho"]:
                    diga(f"AVISO {c.nome}: abertura {k + 1} terminou depois do prazo ou sem trabalho")
                    vale[c.nome] = False
        desde = agora()
        esperar_execucoes(todas, desde, max(prazos.values()) + limite_entrega())
        fim = fotografar(todas, "fim", volta=volta)
        ctl_ok = vale["p9"] and boa(fim["p9"])
        for c in todas:
            x, s = fim[c.nome], sobre_a_partida(c, desde)
            entregue = s["partidas"] > 0
            sem_trabalho = not x["trabalhos"]
            # Trabalho ainda guardado pelo sistema, sem entrega: a volta não diz nada.
            valida = ctl_ok and vale[c.nome] and (c is ctl or aberturas[c.nome] == 4) and (entregue or sem_trabalho)
            ini = [y["hora"] for y in c.linhas(desde) if y["medicao"] == "M9-inicio"]
            r = anotar(tipo="a", volta=volta, copia=c.nome, papel=c.papel, valida=valida, boa=boa(x), aberturas=aberturas[c.nome], prazo_mudou_ms=mudou[c.nome],
                       sem_trabalho=sem_trabalho, atraso_s=round((ini[0] - prazos[c.nome]) / 1000, 1) if ini else None, partida=s, tarefa=x["tarefa"])
            diga(f"a v{volta} {c.nome} {c.papel}: valida={valida} boa={r['boa']} atraso={r['atraso_s']} {json.dumps(s)}")
            if valida and c is not ctl:
                soma[c.papel][0] += r["boa"]
                soma[c.papel][1] += 1
            c.guardar()
        diga(f"SOMA a (boas de válidas): {soma}; controle bom nesta volta: {ctl_ok}")
        if soma["nova"][0] < soma["nova"][1]:
            diga("CRITÉRIO DE PARADA: perda na regra nova")
            break


# ---- (c) trabalho sumido, processo morto, tela aberta; (d) usa o mesmo estado ----

def recentes(c: Copia) -> int:
    """Volta pela lista de recentes: a tarefa usada por último fica no centro."""
    hora = agora()
    casca("input keyevent APP_SWITCH")
    time.sleep(2)
    largura, altura = map(int, re.search(r"(\d+)x(\d+)", casca("wm size")).groups())
    casca(f"input tap {largura // 2} {altura // 2}")
    return hora


def perder(c: Copia) -> None:
    """Tira o trabalho e o número, como na M9, num processo que não pede nada ao WorkManager."""
    c.papel_de("controle", 180)
    desde = c.abrir("--es medicao m9-perder", nova=True)
    esperar(lambda: any(x["medicao"] == "FIM" and x["de"] == "m9-perder" for x in c.linhas(desde)), 25, f"m9-perder de {c.nome}")


def etapa_c() -> None:
    novas, keeps = [Copia(i) for i in (1, 2, 3)], [Copia(i) for i in (4, 5, 6)]
    todas = novas + keeps
    for c in todas:
        c.instalar()
    conta = {}
    for forma in ("tela nova", "estado salvo"):
        for tentativa in range(1, 4):
            if all(conta.get((forma, p), [0, 0])[1] >= ALVO // 2 for p in ("nova", "so_keep")):
                break
            diga(f"-- c, {forma}, tentativa {tentativa}")
            try:
                f0 = em_espera(todas, 210)
            except RuntimeError as e:
                diga(f"ERRO no preparo: {e}")
                continue
            dados = {}
            for c in todas:
                papel = "nova" if c in novas else "so_keep"
                try:
                    perder(c)
                    casca("input keyevent HOME")
                    esperar(lambda: eventos(c.linhas(), "tela parada"), 10, "tela parada")
                    time.sleep(1.5)
                    matar([c], inicio=False)
                    c.papel_de(papel, 210)
                    forcadas = paradas_forcadas()
                    antes = fotografar([c], "c-antes", forma=forma)[c.nome]
                    hora = recentes(c) if forma == "estado salvo" else c.abrir(nova=True)
                    esperar_pedidos(c, hora)
                    time.sleep(2)
                    linhas = c.linhas(hora)
                    matar([c])
                    depois = fotografar([c], "c-depois", forma=forma)[c.nome]
                    com_estado = [x["com_estado"] for x in eventos(linhas, "tela criada")]
                    validade = {"em_espera": em_espera_ok(f0[c.nome]), "sumida": sumida(antes), "morta": depois["pid"] == "",
                                "forma": com_estado == [forma == "estado salvo"], "antes_do_prazo": depois["hora"] < antes["tarefa"]["prazo"],
                                "sem_parada_forcada": paradas_forcadas() == forcadas, "nao_rodou_ainda": not any(x["medicao"] == "M9-inicio" for x in linhas)}
                    dados[c.nome] = (validade, antes, depois, agora(), linhas)
                except RuntimeError as e:
                    diga(f"ERRO {c.nome}: {e}")
                    matar([c])
            prontos = [c for c in todas if c.nome in dados]
            if not prontos:
                continue
            inicio = min(d[3] for d in dados.values())
            prazo = max(d[1]["tarefa"]["prazo"] for d in dados.values())
            # O controle não deve nascer: espera o prazo de todos mais 75 s, e as cópias com reparo até o limite da entrega.
            esperar_execucoes(prontos, inicio, prazo + max(75_000, limite_entrega()),
                              parar=lambda faltam: agora() > prazo + 75_000 and not any(c.papel == "nova" for c in faltam))
            fim = fotografar(prontos, "c-fim", forma=forma)
            for c in prontos:
                validade, antes, depois, desde, linhas = dados[c.nome]
                s = sobre_a_partida(c, desde)
                r = anotar(tipo="c", forma=forma, copia=c.nome, papel=c.papel, valida=all(validade.values()), validade=validade,
                           voltou=depois["tarefa"]["tem_trabalho"], prazo_mudou_ms=depois["tarefa"]["prazo"] - antes["tarefa"]["prazo"],
                           rodou=s["comecou"] > 0, boa=boa(fim[c.nome]), partida=s, on_start=len(eventos(linhas, "ON_START")),
                           update=len(pedidos(linhas, "tela")))
                diga(json.dumps(r, ensure_ascii=False))
                if r["valida"]:
                    k = conta.setdefault((forma, c.papel), [0, 0])
                    k[0] += r["voltou"] and r["boa"] if c.papel == "nova" else r["voltou"] or r["rodou"]
                    k[1] += 1
                c.guardar()
            diga(f"SOMA c (voltou e ficou boa, ou no controle voltou ou rodou, de válidas): { {' '.join(k): v for k, v in conta.items()} }")


# ---- (d) perda e nova abertura ----

def reparar(copias: list, origem: str, recuo_s: int) -> dict:
    """Cada cópia está morta, com a tarefa perdida e a regra nova. Uma abertura da tela, e a tarefa tem de ficar boa."""
    antes = fotografar(copias, "d-antes", origem=origem)
    desde, saida = {}, {}
    for c in copias:
        desde[c.nome] = c.abrir(nova=True)
        esperar_pedidos(c, desde[c.nome])  # uma tela por vez
    time.sleep(8)
    matar(copias)
    meio = fotografar(copias, "d-depois-da-abertura", origem=origem)
    morte = agora()
    faltam = [c for c in copias if not boa(meio[c.nome]) and meio[c.nome]["tarefa"]["tem_trabalho"]]
    if faltam:
        esperar_execucoes(faltam, morte, max(meio[c.nome]["tarefa"]["prazo"] for c in faltam) + limite_entrega())
    fim = fotografar(copias, "d-fim", origem=origem)
    for c in copias:
        a = antes[c.nome]
        saida[c.nome] = anotar(tipo="d", origem=origem, copia=c.nome, estava_sumida=sumida(a), tentativas_antes=a["tarefa"]["tentativas"],
                               prazo_vencido=a["tarefa"]["prazo"] < desde[c.nome], voltou=meio[c.nome]["tarefa"]["tem_trabalho"],
                               rodou_na_propria_abertura=boa(meio[c.nome]), boa=boa(fim[c.nome]), depois=sobre_a_partida(c, morte), fim=fim[c.nome]["tarefa"])
        diga(json.dumps(saida[c.nome], ensure_ascii=False))
    return saida


def etapa_d() -> None:
    """Completa a amostra com o mesmo estado final, produzido pelo roteiro."""
    copias = [Copia(i) for i in range(1, 7)]
    for c in copias:
        c.instalar()
    validas = boas = 0
    for _ in range(3):
        if validas >= ALVO:
            break
        try:
            em_espera(copias, 180)
            for c in copias:
                perder(c)
            matar(copias)
            for c in copias:
                c.papel_de("nova", 180)
            for r in reparar(copias, "produzida pelo roteiro", 180).values():
                validas += r["estava_sumida"]
                boas += r["estava_sumida"] and r["boa"]
        except RuntimeError as e:
            diga(f"ERRO: {e}")
        for c in copias:
            c.guardar()
        diga(f"SOMA d produzida: {boas} boas de {validas} válidas")


# ---- (b) a corrida que sobra ----

def horas_do_log(c: Copia, desde: int, ate: int) -> dict:
    """Nascimento do processo, entrega do trabalho e cancelamentos, pelo logcat."""
    pids, r = set(), {"nasceu_por": None, "nasceu": None, "entregas": [], "cancelou": []}
    for linha in (PASTA / "logcat.txt").read_text(errors="replace").splitlines():
        p = linha.split(None, 4)
        try:
            hora = float(p[0]) * 1000
        except (ValueError, IndexError):
            continue
        if not desde - 3000 <= hora <= ate:
            continue
        m = re.search(rf"Start proc (\d+):{re.escape(c.pkg)}/\S+ for (\S+)", linha)
        if m:
            pids.add(m[1])
            if r["nasceu"] is None:
                r["nasceu"], r["nasceu_por"] = int(hora), m[2]
        elif p[1] in pids and "onStartJob for" in linha:
            r["entregas"].append(int(hora))
        elif p[1] in pids and re.search(r"Cancelling work ID|onStopJob for", linha):
            r["cancelou"].append([int(hora), linha.split(": ", 1)[-1][:90]])
    return r


def etapa_b(tipo: str) -> None:
    copias, ctl = [Copia(i) for i in (1, 2, 3, 4, 5)], Copia(9)
    for c in copias + [ctl]:
        c.instalar()
    recuos = {"b1": (1800, 1300, 800, 400, 100), "b2": (0, 0.4, 0.9, 1.5, 2.2)}[tipo]
    validas = perdas = 0
    for volta in range(1, 7):
        if validas >= ALVO:
            break
        diga(f"-- {tipo}, volta {volta}")
        try:
            f0 = em_espera(copias + [ctl], 150, passo_s=18)
        except RuntimeError as e:
            diga(f"ERRO no preparo: {e}")
            continue
        for c in copias:
            c.papel_de("nova", 150)
        ctl.papel_de("controle", 150)
        perdidas, feitos, inicio_ctl = [], [], agora()
        for i, c in enumerate(copias):
            prazo = f0[c.nome]["tarefa"]["prazo"]
            espera = recuos[(i + volta - 1) % 5]
            tela = None
            inicio = agora()
            if inicio > prazo - 4_000 or not em_espera_ok(f0[c.nome]):
                diga(f"{c.nome}: sem tempo ou preparo inválido")
                continue
            if tipo == "b1":
                dormir_ate(prazo - espera)
                tela = c.abrir()
            else:
                dormir_ate(prazo - 3_000)
                voltas = limite_entrega() // 50
                saida = casca(f"i=0; while [ $i -lt {voltas} ]; do [ -n \"$(pidof {c.pkg})\" ] && break; i=$((i+1)); sleep 0.03; done; sleep {espera}; "
                              f"echo T $EPOCHREALTIME; cmd activity start-activity -n {c.pkg}/{BASE}.TelaMedicao", limite_s=900)
                tela = int(float(re.search(r"T (\d+\.\d+)", saida)[1]) * 1000)
            try:
                esperar(lambda: pedidos(c.linhas(inicio), "tela"), 15, "UPDATE da tela")
                # Com a tela na frente, espera a entrega (a tela pode ter aberto antes do prazo) e deixa viver mais 8 s.
                esperar(lambda: any(x["medicao"] == "M9-inicio" for x in c.linhas(inicio)) or agora() > prazo + 8_000, 12, "entrega")
            except RuntimeError as e:
                diga(f"{c.nome}: {e}")
            time.sleep(7)
            matar([c])
            feitos.append((c, prazo, inicio, tela, agora()))
        if not feitos:
            continue
        esperar_execucoes([ctl], inicio_ctl, f0["p9"]["tarefa"]["prazo"] + limite_entrega())
        fim = fotografar([x[0] for x in feitos] + [ctl], f"{tipo}-fim", volta=volta)
        ctl_ok = em_espera_ok(f0["p9"]) and boa(fim["p9"])
        for c, prazo, inicio, tela, morte in feitos:
            linhas, h, x = c.linhas(inicio), horas_do_log(c, inicio, morte), fim[c.nome]
            ups = [y["inicio"] for y in pedidos(linhas, "tela")]
            ups_fim = [y["fim"] for y in pedidos(linhas, "tela")]
            ini = [y["hora"] for y in linhas if y["medicao"] == "M9-inicio"]
            por_tela = h["nasceu_por"] is not None and "activity" in h["nasceu_por"]
            entrega = h["entregas"][0] if h["entregas"] else None
            if tipo == "b1":
                # Tela pedida entre 2 s antes do prazo e a entrega, com o processo nascido dela.
                janela = por_tela and tela >= prazo - 2_050 and (entrega is None or tela <= entrega)
            else:
                janela = h["nasceu_por"] == "service" and bool(ups) and 0 <= tela - h["nasceu"] <= 3_000
            valida = ctl_ok and janela and bool(ups)
            # Trabalho ainda no sistema, sem ter sido entregue: não é perda nem conclusão.
            desfecho = ("boa" if boa(x) else "perda" if not x["trabalhos"] else "interrompida, com trabalho" if entrega or ini else "não entregue")
            valida = valida and desfecho != "não entregue"
            marcos = sorted([(t, n) for t, n in ((tela, "tela pedida"), (ups[0] if ups else None, "UPDATE começou"), (ups_fim[0] if ups_fim else None, "UPDATE terminou"),
                                                 (entrega, "entrega"), (ini[0] if ini else None, "tarefa começou")) if t])
            anotar(tipo=tipo, volta=volta, copia=c.nome, valida=valida, desfecho=desfecho, ordem=[[n, t - prazo] for t, n in marcos], log=h,
                   comecou=len(ini), tarefa=x["tarefa"])
            diga(f"{tipo} v{volta} {c.nome}: valida={valida} {desfecho} por={h['nasceu_por']} " + ", ".join(f"{n} {t - prazo:+d}" for t, n in marcos) + f"; começou {len(ini)}x")
            validas += valida
            perdas += valida and desfecho == "perda"
            perdidas.append((c, desfecho))
        diga(f"SOMA {tipo}: {perdas} perdas em {validas} válidas; controle bom nesta volta: {ctl_ok}")
        reparo = [c for c, d in perdidas if d == "perda"]
        if reparo:
            try:
                reparar(reparo, tipo, 150)
            except RuntimeError as e:
                diga(f"ERRO em (d): {e}")
        sozinhas = [c for c, d in perdidas if d.startswith("interrompida")]
        if sozinhas:
            # Interrompida, mas com trabalho: conclui sem ninguém abrir o app?
            morte = agora()
            esperar_execucoes(sozinhas, morte, max(fim[c.nome]["tarefa"]["prazo"] for c in sozinhas) + limite_entrega())
            depois = fotografar(sozinhas, f"{tipo}-sozinhas", volta=volta)
            for c in sozinhas:
                anotar(tipo="b-depois", etapa=tipo, volta=volta, copia=c.nome, boa=boa(depois[c.nome]), partida=sobre_a_partida(c, morte))
                diga(f"{tipo} v{volta} {c.nome}: depois, sozinha, boa={boa(depois[c.nome])}")
        for c in copias + [ctl]:
            c.guardar()


# ---- (e) uma vez por abertura ----

def etapa_e() -> None:
    c = Copia(1)
    c.instalar()
    c.papel_de("so_keep", 30)
    desde = c.abrir(nova=True)
    esperar(lambda: any(x["medicao"] == "M9" for x in c.linhas(desde)), 30, "primeira execução")
    time.sleep(3)
    matar([c])
    c.papel_de("nova", 30)
    casca("settings put system accelerometer_rotation 0; settings put system user_rotation 0")
    certos = validos = 0
    for n in range(1, 3 * ALVO + 1):
        if validos >= ALVO:
            break
        f0 = fotografar([c], "e-antes", ciclo=n)[c.nome]
        prazo, passos = f0["tarefa"]["prazo"], []
        if prazo - agora() < 60_000:
            diga("prazo perto: espera o período virar")
            dormir_ate(prazo + 30_000)
            matar([c], inicio=False)
            continue

        def passo(nome: str, acao, espera_s: float, confere) -> None:
            pid = c.pid()
            ini = agora()
            acao()
            time.sleep(espera_s)
            linhas = c.linhas(ini)
            f = fotografar([c], "e-" + nome.replace(" ", "-"), ciclo=n)[c.nome]
            p = {"passo": nome, "update": len([x for x in pedidos(linhas, "tela") if x["politica"] == "UPDATE" and x["resultado"] == "ok"]),
                 "on_start": len(eventos(linhas, "ON_START")), "on_stop": len(eventos(linhas, "ON_STOP")), "keep": len(pedidos(linhas, "partida")),
                 "telas": [x["com_estado"] for x in eventos(linhas, "tela criada")], "mesmo_processo": pid == f["pid"] and pid != "",
                 "prazo_mudou_ms": f["tarefa"]["prazo"] - prazo, "tem_trabalho": f["tarefa"]["tem_trabalho"]}
            p["valido"] = bool(confere(p))
            passos.append(p)

        def girar() -> None:
            for r in (1, 0):
                casca(f"settings put system user_rotation {r}")
                time.sleep(3)

        def sair_e_voltar() -> None:
            casca("input keyevent HOME")
            time.sleep(3)
            recentes(c)

        def morrer_e_voltar() -> None:
            casca("input keyevent HOME")
            time.sleep(3)
            matar([c], inicio=False)
            recentes(c)

        passo("abrir", lambda: c.abrir(nova=True), 4, lambda p: p["telas"] == [False] and not p["mesmo_processo"] and p["keep"] == 1)
        passo("girar", girar, 1, lambda p: p["telas"] == [True, True] and p["mesmo_processo"])
        passo("sair e voltar", sair_e_voltar, 4, lambda p: p["mesmo_processo"] and p["on_stop"] == 1)
        passo("voltar com estado salvo", morrer_e_voltar, 4, lambda p: p["telas"] == [True] and not p["mesmo_processo"] and p["keep"] == 1)
        matar([c])
        contagem = [p["update"] for p in passos]
        valido = all(p["valido"] for p in passos)
        certo = contagem == [1, 0, 1, 1] and all(p["prazo_mudou_ms"] == 0 for p in passos)
        validos += valido
        certos += valido and certo
        anotar(tipo="e", ciclo=n, valido=valido, certo=certo, passos=passos)
        diga(f"e {n}: valido={valido} certo={certo} update={contagem} on_start={[p['on_start'] for p in passos]} telas={[p['telas'] for p in passos]} "
             f"on_stop={[p['on_stop'] for p in passos]} prazo={[p['prazo_mudou_ms'] for p in passos]} trabalho={[p['tem_trabalho'] for p in passos]}")
    diga(f"SOMA e: {certos} certos de {validos} válidos")
    c.guardar()


# ---- (f) instalação nova ----

def etapa_f() -> None:
    boas = n = 0
    c = Copia(1)
    while n < ALVO:
        n += 1
        c.instalar()
        c.papel_de("nova", 60)
        desde = c.abrir(nova=True)
        try:
            esperar_pedidos(c, desde)
        except RuntimeError as e:
            diga(f"AVISO {e}")
        time.sleep(8)
        matar([c])
        x = fotografar([c], "f-fim", volta=n)[c.nome]
        linhas = c.linhas()
        marcos = sorted([[y["inicio"] - desde, y["origem"] + " " + y["politica"]] for y in linhas if y["medicao"] == "P18R-pedido"]
                        + [[y["hora"] - desde, "tarefa começou"] for y in linhas if y["medicao"] == "M9-inicio"]
                        + [[y["hora"] - desde, "tarefa terminou"] for y in linhas if y["medicao"] == "M9"])
        desfecho = "boa" if boa(x) else "perda" if not x["trabalhos"] else "ainda com trabalho"
        boas += desfecho == "boa"
        anotar(tipo="f", volta=n, desfecho=desfecho, marcos=marcos, tarefa=x["tarefa"])
        diga(f"f {n}: {desfecho} {marcos} {json.dumps(x['tarefa'])}")
        if desfecho == "perda":
            reparar([c], "f", 60)
        elif desfecho == "ainda com trabalho":
            # Interrompida, mas com trabalho: conta como boa só se concluir sozinha.
            morte = agora()
            esperar_execucoes([c], morte, x["tarefa"]["prazo"] + limite_entrega())
            y = fotografar([c], "f-depois", volta=n)[c.nome]
            anotar(tipo="f-depois", volta=n, boa=boa(y), tarefa=y["tarefa"], partida=sobre_a_partida(c, morte))
            diga(f"f {n}: depois, sozinha, boa={boa(y)}")
        c.guardar()
        diga(f"SOMA f: {boas} boas na primeira execução de {n}")


def rodar(etapas: dict) -> None:
    """Confere que é emulador, liga o logcat contínuo e roda a etapa pedida."""
    global API, DESVIO, FOTOS, MEDIDO
    PASTA.mkdir(parents=True)
    if casca("getprop ro.kernel.qemu").strip() != "1":
        sys.exit("Só emulador.")
    API, DESVIO, FOTOS = int(casca("getprop ro.build.version.sdk")), medir_desvio(), 0
    MEDIDO = time.time()
    if ETAPA == "restos":
        for x in re.findall(rf"package:({re.escape(BASE)}\S*)", casca("pm list packages")):
            diga(f"{x}: {casca(f'pm uninstall {x}').strip()}")
        sys.exit()
    casca("logcat -G 16M; logcat -c")
    SAIDA = open(PASTA / "logcat.txt", "wb")
    REGISTRO = subprocess.Popen([ADB, "-s", SERIAL, "logcat", "-v", "epoch", "MEDICAO:I", "ActivityManager:I", "WM-ForceStopRunnable:V", "WM-Processor:V",
                                 "WM-SystemJobScheduler:V", "WM-SystemJobService:V", "WM-WorkerWrapper:V", "WM-Schedulers:V", "WM-GreedyScheduler:V",
                                 "WM-DelayedWorkTracker:V", "AndroidRuntime:E", "*:S"], stdout=SAIDA, stderr=subprocess.DEVNULL)
    try:
        diga(f"{ETAPA} em {SERIAL}, API {API}, alvo {ALVO}, desvio do relógio {DESVIO} s, coleta em {PASTA.name}")
        etapas[ETAPA]()
        diga("FIM DA ETAPA")
    finally:
        time.sleep(1)
        REGISTRO.terminate()


if __name__ == "__main__":
    rodar({"a": etapa_a, "b1": lambda: etapa_b("b1"), "b2": lambda: etapa_b("b2"), "c": etapa_c, "d": etapa_d, "e": etapa_e, "f": etapa_f})
