"""Medição curta da P18 (spec da C-122, revisão 11, seção 15.1): um UPDATE por processo, 10 s depois do primeiro ON_START.

Uso: python3 -I p18_curta.py <serial do emulador> <etapa> [n]
Etapas: e (uma vez por processo) | f (instalação nova) | b1, b2 (entrega perto da abertura) | g (prazo já vencido) | h (espera cortada)
        i (colisão provocada no fim da espera) | restos (tira as cópias do app). A etapa (d) roda dentro das outras, a cada perda.

Precisa das cópias app/build/p18c/p1.apk a p16.apk (ver README). Papéis: curta (a regra medida), sem_espera (revisão 10, controle de f),
so_keep (controle de g e h), controle (nenhum pedido, em b). Aproveita as leituras de p18_revista.py, que também recusa aparelho físico.
Cada execução cria coleta/p18c-<etapa>-<serial>-<data e hora>/ e nunca regrava. As contagens saem de contar_curta.py.
"""
import json
import re
import signal
import subprocess
import sys
import time
from datetime import datetime
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import p18_revista as r  # noqa: E402
from p18_revista import Copia, agora, anotar, boa, casca, diga, esperar, eventos, fotografar, matar, pedidos, sumida  # noqa: E402

PADRAO = {"e": 10, "f": 20, "b1": 10, "b2": 10, "g": 10, "h": 3, "i": 20}
ALVO = int(sys.argv[3]) if len(sys.argv) > 3 else PADRAO.get(r.ETAPA, 0)
r.ALVO = ALVO
r.APKS = r.AQUI / "app/build/p18c"
r.PASTA = r.AQUI / "coleta" / f"p18c-{r.ETAPA}-{r.SERIAL}-{datetime.now():%Y-%m-%d-%H%M%S}"
DEPOIS_DO_PEDIDO = 15_000


# ---- Empurrão na API 36 (P21): só liga quando o sistema não solta, e cada ligação fica gravada ----

class Empurrao:
    processo, periodos = None, []

    def ligar(self, motivo: str) -> None:
        if self.processo:
            return
        self.processo = subprocess.Popen(["bash", str(r.AQUI / "empurrar_api36.sh"), r.SERIAL], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        self.periodos.append([agora(), None])
        anotar(tipo="empurrao", acao="ligado", motivo=motivo, hora=agora())
        diga(f"EMPURRÃO ligado: {motivo}")

    def desligar(self) -> None:
        if not self.processo:
            return
        self.processo.send_signal(signal.SIGTERM)
        self.processo.wait(timeout=30)
        self.processo = None
        self.periodos[-1][1] = agora()
        sobrou = casca("device_config list jobscheduler").strip()
        anotar(tipo="empurrao", acao="desligado", hora=agora(), sobrou=sobrou)
        diga(f"EMPURRÃO desligado; sobrou no device_config: {sobrou or 'nada'}")

    def entre(self, ini: int, fim: int) -> bool:
        return any(a <= fim and (b is None or b >= ini) for a, b in self.periodos)


EMPURRAO = Empurrao()


# ---- Passos comuns ----

def dormir_ate(hora_ms: float) -> None:
    """Como a da medição anterior, mas mede de novo o desvio do relógio perto do alvo: uma espera longa acumulava erro."""
    while hora_ms - agora() > 4_000:
        time.sleep(min((hora_ms - agora() - 3_000) / 1000, 15))
        r.MEDIDO = 0
    time.sleep(max(0, (hora_ms - agora()) / 1000))


def viver(c: Copia, desde: int) -> dict:
    """Deixa a tela aberta até 15 s depois do pedido. A cópia sem pedido vive o mesmo tempo que a cópia com reparo: ON_START + 25 s."""
    esperar(lambda: eventos(c.linhas(desde), "ON_START"), 30, f"ON_START de {c.nome}")
    inicio = eventos(c.linhas(desde), "ON_START")[0]["quando"]
    if c.papel in ("curta", "sem_espera"):
        dormir_ate(inicio + (10_000 if c.papel == "curta" else 0))
        esperar(lambda: pedidos(c.linhas(desde), "tela"), 20, f"pedido da tela de {c.nome}")
        p = pedidos(c.linhas(desde), "tela")[0]
        dormir_ate(p["fim"] + DEPOIS_DO_PEDIDO)
        return {"on_start": inicio, "pedido": p["inicio"], "espera_medida_ms": p["inicio"] - p["on_start"]}
    dormir_ate(inicio + 10_000 + DEPOIS_DO_PEDIDO)
    return {"on_start": inicio, "pedido": None, "espera_medida_ms": None}


def sobre(c: Copia, desde: int, ate: int, prazo=None) -> dict:
    """Horas de tudo o que aconteceu com a cópia na janela, e o que dá para deduzir delas."""
    linhas = [x for x in c.linhas(desde) if x["hora"] <= ate]
    log = r.horas_do_log(c, desde, ate)
    ini = [x["hora"] for x in linhas if x["medicao"] == "M9-inicio"]
    fim = [x["hora"] for x in linhas if x["medicao"] == "M9"]
    marcos = [[x["quando"], "ON_START"] for x in eventos(linhas, "ON_START")] + [[h, "tarefa começou"] for h in ini] + [[h, "tarefa terminou"] for h in fim]
    for p in pedidos(linhas, "tela") + pedidos(linhas, "partida"):
        marcos += [[p["inicio"], f"{p['origem']} {p['politica']}"], [p["fim"], f"{p['origem']} {p['politica']} terminou"]]
    marcos += [[h, "entrega"] for h in log["entregas"]] + [[h, "LOG " + t] for h, t in log["cancelou"]]
    zero = prazo or desde
    return {"entregas": log["entregas"], "inicios": ini, "fins": fim, "nasceu_por": log["nasceu_por"], "nasceu": log["nasceu"],
            "cortes_no_log": len(log["cancelou"]), "marcos": sorted([h - zero, n] for h, n in marcos)}


def desfecho(f: dict, inicios: list, tentativas_antes: int) -> str:
    t = f["tarefa"]
    if not t:
        return "banco inesperado"
    if boa(f):
        return "boa"
    if not t["tem_trabalho"]:
        return "número divergente" if f["trabalhos"] else "perda"
    if inicios or t["tentativas"] > tentativas_antes:
        return "interrompida, com trabalho"
    return "não começou"


PENDENTES = []  # interrompidas e reparos que ainda precisam concluir num processo novo


def reabrir(c: Copia, etapa: str, volta: int) -> None:
    """Etapa (d): a cópia está morta e perdida; uma abertura da tela, por mais que a espera."""
    try:
        antes = fotografar([c], "d-antes", etapa=etapa)[c.nome]
        desde = c.abrir(nova=True)
        v = viver(c, desde)
        matar([c])
        morte = agora()
        f = fotografar([c], "d-depois-da-abertura", etapa=etapa)[c.nome]
    except RuntimeError as e:
        anotar(tipo="d-erro", etapa=etapa, volta=volta, copia=c.nome, erro=str(e))
        diga(f"ERRO em (d) de {c.nome}: {e}")
        return
    base = {"etapa": etapa, "volta": volta, "copia": c.nome, "estava_sumida": sumida(antes), "prazo_vencido": antes["tarefa"]["prazo"] < desde,
            "voltou": f["tarefa"]["tem_trabalho"], "espera_medida_ms": v["espera_medida_ms"]}
    if boa(f) or not f["tarefa"]["tem_trabalho"]:
        anotar(tipo="d", boa=boa(f), onde="na própria abertura", empurrao=EMPURRAO.entre(desde, morte), **base, tarefa=f["tarefa"])
        diga(f"(d) de {etapa} v{volta} {c.nome}: boa={boa(f)} na própria abertura, prazo vencido={base['prazo_vencido']}")
    else:
        PENDENTES.append({"c": c, "tipo": "d", "desde": morte, "prazo": f["tarefa"]["prazo"], "base": base})


def pendurar(c: Copia, etapa: str, volta: int, morte: int, f: dict) -> None:
    PENDENTES.append({"c": c, "tipo": "interrompida-depois", "desde": morte, "prazo": f["tarefa"]["prazo"], "base": {"etapa": etapa, "volta": volta, "copia": c.nome}})


def concluiu(c: Copia, desde: int) -> bool:
    fins = [x for x in c.linhas(desde) if x["medicao"] == "M9" and x["resposta"].startswith("success")]
    return bool(fins) and agora() - fins[-1]["hora"] > 5_000


def acompanhar(copias=None) -> None:
    """Espera as pendentes concluírem sozinhas, em processo novo e sem tela. Na API 36, o empurrão entra 60 s depois do último prazo."""
    meus = [p for p in PENDENTES if copias is None or p["c"] in copias]
    if not meus:
        return
    ultimo = max(p["prazo"] for p in meus)
    faltam = list(meus)
    while faltam and agora() < ultimo + (180_000 if r.API == 26 else 420_000):
        faltam = [p for p in faltam if not concluiu(p["c"], p["desde"])]
        if faltam and r.API == 36 and agora() > ultimo + 60_000:
            EMPURRAO.ligar("o sistema não soltou o trabalho 60 s depois do prazo: " + ", ".join(p["c"].nome for p in faltam))
        time.sleep(2)
    fotos = fotografar([p["c"] for p in meus], "depois")
    for p in meus:
        f, c = fotos[p["c"].nome], p["c"]
        s = r.sobre_a_partida(c, p["desde"])
        primeiro = next((x["hora"] for x in c.linhas(p["desde"]) if x["medicao"] == "M9-inicio"), None)
        anotar(tipo=p["tipo"], boa=boa(f), onde="sozinha, em processo novo", **p["base"], tarefa=f["tarefa"], partida=s,
               empurrao=EMPURRAO.entre(p["desde"], primeiro or agora()))
        diga(f"{p['tipo']} de {p['base']['etapa']} v{p['base']['volta']} {c.nome}: boa={boa(f)} {json.dumps(s)}")
        PENDENTES.remove(p)
    matar([p["c"] for p in meus], inicio=False)
    EMPURRAO.desligar()


def guardar(copias: list) -> None:
    for c in copias:
        c.guardar()


# ---- (e) uma vez por processo ----

def sadia(c: Copia) -> None:
    casca(f"pm clear {c.pkg}")
    c.papel_de("so_keep", 30)
    desde = c.abrir(nova=True)
    esperar(lambda: any(x["medicao"] == "M9" for x in c.linhas(desde)), 40, "primeira execução")
    time.sleep(4)
    matar([c])
    c.papel_de("curta", 30)


def etapa_e() -> None:
    c = Copia(1)
    c.instalar()
    sadia(c)
    casca("settings put system accelerometer_rotation 0; settings put system user_rotation 0")
    certos = validos = 0
    for n in range(1, 3 * ALVO + 1):
        if validos >= ALVO:
            break
        try:
            f0 = fotografar([c], "e-antes", ciclo=n)[c.nome]
            if not boa(f0) or f0["tarefa"]["prazo"] - agora() < 200_000:
                diga("prazo perto: tarefa sadia nova")
                c.guardar()
                sadia(c)
                f0 = fotografar([c], "e-antes", ciclo=n)[c.nome]
            prazo, passos = f0["tarefa"]["prazo"], []

            def passo(nome: str, acao, pede: bool, confere) -> None:
                pid, ini = c.pid(), agora()
                acao()
                if pede:
                    viver(c, ini)
                else:
                    time.sleep(15)
                linhas = c.linhas(ini)
                f = fotografar([c], "e-" + nome.replace(" ", "-"), ciclo=n)[c.nome]
                ups = [x for x in pedidos(linhas, "tela") if x["politica"] == "UPDATE" and x["resultado"] == "ok"]
                p = {"passo": nome, "update": len(ups), "espera_ms": [x["inicio"] - x["on_start"] for x in ups], "on_start": len(eventos(linhas, "ON_START")),
                     "on_stop": len(eventos(linhas, "ON_STOP")), "keep": len(pedidos(linhas, "partida")), "telas": [x["com_estado"] for x in eventos(linhas, "tela criada")],
                     "mesmo_processo": pid == f["pid"] and pid != "", "prazo_mudou_ms": f["tarefa"]["prazo"] - prazo,
                     "periodos": f["tarefa"]["periodos"] - f0["tarefa"]["periodos"], "tem_trabalho": f["tarefa"]["tem_trabalho"]}
                # Se a tarefa rodou no meio, o prazo muda por isso: o ciclo não serve.
                p["valido"] = bool(confere(p)) and p["periodos"] == 0
                passos.append(p)

            def girar() -> None:
                for x in (1, 0):
                    casca(f"settings put system user_rotation {x}")
                    time.sleep(3)

            def sair_e_voltar() -> None:
                casca("input keyevent HOME")
                time.sleep(3)
                r.recentes(c)

            def morrer_e_voltar() -> None:
                casca("input keyevent HOME")
                time.sleep(3)
                matar([c], inicio=False)
                r.recentes(c)

            passo("abrir", lambda: c.abrir(nova=True), True, lambda p: p["telas"] == [False] and not p["mesmo_processo"] and p["keep"] == 1)
            passo("girar", girar, False, lambda p: p["telas"] == [True, True] and p["mesmo_processo"])
            passo("sair e voltar", sair_e_voltar, False, lambda p: p["mesmo_processo"] and p["on_stop"] == 1 and p["on_start"] == 1)
            passo("voltar com estado salvo", morrer_e_voltar, True, lambda p: p["telas"] == [True] and not p["mesmo_processo"] and p["keep"] == 1)
        except RuntimeError as e:
            anotar(tipo="erro", etapa="e", ciclo=n, erro=str(e))
            diga(f"ERRO no ciclo {n}: {e}")
            sadia(c)
            continue
        matar([c])
        contagem, esperas = [p["update"] for p in passos], [x for p in passos for x in p["espera_ms"]]
        valido = all(p["valido"] for p in passos)
        certo = contagem == [1, 0, 0, 1] and min(esperas) >= 10_000 and all(p["prazo_mudou_ms"] == 0 for p in passos)
        validos += valido
        certos += valido and certo
        anotar(tipo="e", ciclo=n, valido=valido, certo=certo, passos=passos)
        diga(f"e {n}: valido={valido} certo={certo} update={contagem} espera={esperas} on_start={[p['on_start'] for p in passos]} telas={[p['telas'] for p in passos]} "
             f"prazo={[p['prazo_mudou_ms'] for p in passos]} trabalho={[p['tem_trabalho'] for p in passos]}")
        diga(f"SOMA e: {certos} certos de {validos} válidos")
    casca("settings put system accelerometer_rotation 1")
    c.guardar()


# ---- (f) instalação nova ----

def etapa_f() -> None:
    novas, controles = [Copia(i) for i in (1, 2, 3, 4)], [Copia(i) for i in (5, 6, 7, 8)]
    conta = {"curta": {}, "sem_espera": {}}
    feitas = lambda papel: sum(conta[papel].values())  # noqa: E731
    for bloco in range(1, 2 * -(-ALVO // 4) + 1):
        if feitas("curta") >= ALVO and feitas("sem_espera") >= ALVO:
            break
        for k in range(4):
            for c, papel in ((novas[k], "curta"), (controles[k], "sem_espera")):
                if feitas(papel) >= ALVO:
                    continue
                try:
                    c.instalar()
                    c.papel_de(papel, 60)
                    desde = c.abrir(nova=True)
                    v = viver(c, desde)
                    matar([c])
                    morte = agora()
                    f = fotografar([c], f"f-{papel}", bloco=bloco)[c.nome]
                    s = sobre(c, desde, morte)
                except RuntimeError as e:
                    anotar(tipo="erro", etapa="f", papel=papel, copia=c.nome, erro=str(e))
                    diga(f"ERRO f {papel} {c.nome}: {e}")
                    continue
                d = desfecho(f, s["inicios"], 0)
                conta[papel][d] = conta[papel].get(d, 0) + 1
                n = feitas(papel)
                anotar(tipo="f", papel=papel, volta=n, copia=c.nome, desfecho=d, empurrao=EMPURRAO.entre(desde, morte), **v, **s, tarefa=f["tarefa"],
                       terminou_antes_do_pedido=bool(s["fins"]) and s["fins"][0] < v["pedido"])
                diga(f"f {papel} {n}: {d} começou {len(s['inicios'])}x {[m for m in s['marcos'] if not m[1].startswith('LOG')]} tentativas={f['tarefa'] and f['tarefa']['tentativas']}")
                c.guardar()
                if papel == "curta":
                    if d == "perda":
                        reabrir(c, "f", n)
                    elif d in ("interrompida, com trabalho", "não começou"):
                        pendurar(c, "f", n, morte, f)
        acompanhar()
        diga(f"SOMA f: {conta}")


# ---- (b) entrega perto da abertura, e (i) colisão provocada no fim da espera ----

def etapa_prazo(tipo: str) -> None:
    conjuntos = [[Copia(i) for i in range(a, a + 5)] for a in (1, 6, 11)]
    ctl = Copia(16) if tipo != "i" else None
    for c in sum(conjuntos, []) + ([ctl] if ctl else []):
        c.instalar()
    # b1: tela tantos ms antes do prazo. b2: tela tantos s depois de o processo nascer. i: prazo tantos ms depois do ON_START.
    alvos = {"b1": (1800, 1300, 800, 400, 100), "b2": (0, 0.4, 0.9, 1.5, 2.2), "i": (9_000, 9_500, 10_000, 10_500, 11_000)}[tipo]
    base, passo = (70, 40) if r.API == 26 else (110, 46)
    demoras = [150 if r.API == 26 else 900]  # da tela pedida ao ON_START
    conta, validas = {}, 0
    for volta in range(1, (6 if tipo != "i" else 10) + 1):
        if validas >= ALVO:
            break
        copias = conjuntos[(volta - 1) % 3]
        acompanhar(copias)
        diga(f"-- {tipo}, volta {volta}")
        todas = copias + ([ctl] if ctl else [])
        try:
            f0 = r.em_espera(todas, {c.nome: base + passo * k for k, c in enumerate(todas)}, passo_s=3)
        except RuntimeError as e:
            diga(f"ERRO no preparo: {e}")
            continue
        for c in copias:
            c.papel_de("curta", base + passo * copias.index(c))
        if ctl:
            ctl.papel_de("controle", base + passo * 5)
        if tipo == "b2" and r.API == 36:
            # Tentado antes sem ele: 5 de 5 não saíram em 32 s (coleta p18c-b2-emulator-5580-...-interrompida-pidof, volta 1).
            EMPURRAO.ligar("b2: sem empurrão, o sistema não soltou nenhum trabalho em 32 s")
        inicio_ctl, feitos = agora(), []
        for i, c in enumerate(copias):
            prazo, alvo, tela = f0[c.nome]["tarefa"]["prazo"], alvos[(i + volta - 1) % 5], None
            inicio = agora()
            if inicio > prazo - (13_000 if tipo == "i" else 3_500) or not r.em_espera_ok(f0[c.nome]):
                anotar(tipo="pulada", etapa=tipo, volta=volta, copia=c.nome, falta_ms=prazo - inicio, preparo_ok=r.em_espera_ok(f0[c.nome]))
                diga(f"{c.nome}: sem tempo ({prazo - inicio} ms) ou preparo inválido")
                continue
            try:
                if tipo == "b1":
                    dormir_ate(prazo - alvo)
                    tela = c.abrir()
                elif tipo == "i":
                    dormir_ate(prazo - alvo - sorted(demoras)[len(demoras) // 2])
                    tela = c.abrir()
                else:
                    dormir_ate(prazo - 2_500)
                    limite = int((prazo + 32_000) / 1000)
                    # Logo depois de nascer, o pidof da API 36 às vezes volta a vir vazio: vale a primeira vez que ele apareceu.
                    saida = casca(f"p=; while [ -z \"$p\" ] && [ $(date +%s) -lt {limite} ]; do p=$(pidof {c.pkg}); sleep 0.03; done; [ -z \"$p\" ] && echo NADA && exit; "
                                  f"sleep {alvo}; echo T $EPOCHREALTIME; cmd activity start-activity -n {c.pkg}/{r.BASE}.TelaMedicao", limite_s=120)
                    if "NADA" in saida:
                        anotar(tipo="não entregue", etapa=tipo, volta=volta, copia=c.nome, empurrao=EMPURRAO.entre(inicio, agora()))
                        diga(f"{tipo} v{volta} {c.nome}: o sistema não soltou o trabalho em 32 s")
                        continue
                    tela = int(float(re.search(r"T (\d+\.\d+)", saida)[1]) * 1000)
                v = viver(c, inicio)
                demoras.append(v["on_start"] - tela)
                matar([c])
                morte = agora()
                f = fotografar([c], f"{tipo}-fim", volta=volta)[c.nome]
                s = sobre(c, inicio, morte, prazo)
            except RuntimeError as e:
                anotar(tipo="erro", etapa=tipo, volta=volta, copia=c.nome, erro=str(e))
                diga(f"ERRO {tipo} {c.nome}: {e}")
                matar([c])
                continue
            feitos.append((c, prazo, alvo, inicio, tela, v, morte, f, s))
        ctl_ok = True
        if ctl:
            # O controle prova que o sistema soltou trabalho nesta volta, sem nenhum pedido.
            prazo_ctl = f0[ctl.nome]["tarefa"]["prazo"]
            limite = prazo_ctl + (90_000 if r.API == 26 else 240_000)
            while agora() < limite and not concluiu(ctl, inicio_ctl):
                if r.API == 36 and agora() > prazo_ctl + 60_000:
                    EMPURRAO.ligar("o controle de (b) não foi solto 60 s depois do prazo")
                time.sleep(2)
            x = fotografar([ctl], f"{tipo}-controle", volta=volta)[ctl.nome]
            ctl_ok = r.em_espera_ok(f0[ctl.nome]) and boa(x)
            anotar(tipo="controle", etapa=tipo, volta=volta, boa=ctl_ok, empurrao=EMPURRAO.entre(inicio_ctl, agora()))
            matar([ctl], inicio=False)
            EMPURRAO.desligar()
        perdidas = []
        for c, prazo, alvo, inicio, tela, v, morte, f, s in feitos:
            d = desfecho(f, s["inicios"], 1)
            primeira = min((x[0] for x in (s["entregas"], s["inicios"]) if x), default=None)
            if tipo == "i":
                perto = [x[0] - v["pedido"] for x in (s["entregas"], s["inicios"]) if x]
                janela = bool(perto) and min(map(abs, perto)) <= 2_000
            else:
                janela = primeira is not None and abs(primeira - v["on_start"]) <= 4_000
                if tipo == "b1":
                    janela = janela and "activity" in str(s["nasceu_por"]) and prazo - 2_050 <= tela <= primeira
                else:
                    janela = janela and s["nasceu_por"] == "service" and 0 <= tela - s["nasceu"] <= 3_000
            valida = bool(janela and ctl_ok and d != "não começou")
            marcos = [m for m in s["marcos"] if not m[1].startswith("LOG") and "partida" not in m[1]]
            ordem = sorted([t, n] for t, n in ((v["pedido"], "pedido"), (s["entregas"][0] if s["entregas"] else None, "entrega"), (s["inicios"][0] if s["inicios"] else None, "início")) if t)
            anotar(tipo=tipo, volta=volta, copia=c.nome, valida=valida, na_janela=bool(janela), desfecho=d, alvo=alvo, prazo=prazo, tela=tela, empurrao=EMPURRAO.entre(inicio, morte),
                   primeiro=ordem[0][1] if ordem else None, entrega_menos_pedido_ms=primeira - v["pedido"] if primeira else None,
                   entrega_menos_on_start_ms=primeira - v["on_start"] if primeira else None, prazo_menos_on_start_ms=prazo - v["on_start"],
                   terminou_antes_do_pedido=bool(s["fins"]) and s["fins"][0] < v["pedido"], **v, **s, tarefa=f["tarefa"])
            diga(f"{tipo} v{volta} {c.nome}: valida={valida} {d} por={s['nasceu_por']} começou {len(s['inicios'])}x {marcos}")
            validas += valida
            chave = d + ("" if valida else " (fora da conta)")
            conta[chave] = conta.get(chave, 0) + 1
            if d == "perda":
                perdidas.append(c)
            elif d == "interrompida, com trabalho":
                pendurar(c, tipo, volta, morte, f)
            elif d not in ("boa", "não começou"):
                diga(f"AVISO {c.nome}: {d}")
        for c in perdidas:
            reabrir(c, tipo, volta)
        guardar([x[0] for x in feitos])
        diga(f"SOMA {tipo}: {validas} válidas; {conta}; controle bom: {ctl_ok}")
    acompanhar()


# ---- (g) prazo já vencido, e (h) espera cortada ----

def perdidas(copias: list, recuo_s: int) -> dict:
    """Tarefa sem trabalho e sem número, processo morto. Devolve as que ficaram assim."""
    f0 = r.em_espera(copias, recuo_s)
    for c in copias:
        r.perder(c)
        matar([c])
    fotos = fotografar(copias, "sumidas")
    # A partida que tira o trabalho às vezes lê "parada forçada" (log do WM-ForceStopRunnable) e o devolve logo em seguida: tira de novo, uma vez.
    for c in [c for c in copias if fotos[c.nome]["trabalhos"]]:
        diga(f"{c.nome}: o trabalho voltou no preparo; tira de novo")
        r.perder(c)
        matar([c])
        fotos.update(fotografar([c], "sumidas-de-novo"))
    for c in copias:
        if not (r.em_espera_ok(f0[c.nome]) and sumida(fotos[c.nome])):
            diga(f"{c.nome}: preparo inválido, fora")
    return {c: fotos[c.nome] for c in copias if r.em_espera_ok(f0[c.nome]) and sumida(fotos[c.nome])}


def etapa_g() -> None:
    novas, keeps = [Copia(i) for i in range(1, 6)], [Copia(i) for i in range(6, 11)]
    for c in novas + keeps:
        c.instalar()
    conta = {"curta": {}, "so_keep": {}}
    feitas = lambda papel: sum(conta[papel].values())  # noqa: E731
    for volta in range(1, 7):
        if all(feitas(p) >= ALVO for p in conta):
            break
        diga(f"-- g, volta {volta}")
        quantas = {p: min(5, max(0, ALVO - feitas(p))) for p in conta}
        pares = [c for par in zip(keeps, novas) for c in par]  # o controle primeiro: diz logo se ele roda sozinho
        usar = [c for c in pares if (c in novas and novas.index(c) < quantas["curta"]) or (c in keeps and keeps.index(c) < quantas["so_keep"])]
        try:
            prontas = perdidas(usar, 150 if r.API == 26 else 230)
        except RuntimeError as e:
            diga(f"ERRO no preparo: {e}")
            continue
        for c in prontas:
            c.papel_de("curta" if c in novas else "so_keep", 150 if r.API == 26 else 230)
        if prontas:
            dormir_ate(max(f["tarefa"]["prazo"] for f in prontas.values()) + 61_000)
        for c, antes in prontas.items():
            try:
                forcadas = r.paradas_forcadas()
                desde = c.abrir(nova=True)
                esperar(lambda: eventos(c.linhas(desde), "ON_START"), 30, "ON_START")
                on_start = eventos(c.linhas(desde), "ON_START")[0]["quando"]
                dormir_ate(on_start + 60_000)
                p = pedidos(c.linhas(desde), "tela")
                matar([c])
                morte = agora()
                f = fotografar([c], "g-fim", volta=volta)[c.nome]
                s = sobre(c, desde, morte)
            except RuntimeError as e:
                anotar(tipo="erro", etapa="g", volta=volta, copia=c.nome, erro=str(e))
                diga(f"ERRO g {c.nome}: {e}")
                matar([c])
                continue
            pedido = p[0]["inicio"] if p else None
            antes_do_pedido = [h for h in s["inicios"] if h < (pedido or on_start + 10_000)]
            valida = r.paradas_forcadas() == forcadas and antes["tarefa"]["prazo"] + 60_000 <= desde and (c.papel == "so_keep" or pedido is not None)
            d = desfecho(f, s["inicios"], 1)
            if c.papel == "so_keep":
                d = "voltou a ter trabalho ou rodou" if f["tarefa"]["tem_trabalho"] or s["inicios"] else "continuou perdida"
            if valida:
                conta[c.papel][d] = conta[c.papel].get(d, 0) + 1
            anotar(tipo="g", volta=volta, copia=c.nome, papel=c.papel, valida=valida, desfecho=d, rodou_antes_do_pedido=bool(antes_do_pedido),
                   prazo_vencido_ha_ms=desde - antes["tarefa"]["prazo"], on_start=on_start, pedido=pedido, espera_medida_ms=pedido - p[0]["on_start"] if p else None,
                   rodou_com_a_tela=bool(s["inicios"]), empurrao=EMPURRAO.entre(desde, morte), **s, tarefa=f["tarefa"])
            diga(f"g v{volta} {c.nome} {c.papel}: valida={valida} {d} antes do pedido={bool(antes_do_pedido)} {[m for m in s['marcos'] if not m[1].startswith('LOG')]}")
            if c.papel == "curta" and d == "perda":
                reabrir(c, "g", volta)
            elif c.papel == "curta" and d in ("interrompida, com trabalho", "não começou"):
                pendurar(c, "g", volta, morte, f)
        acompanhar()
        guardar(list(prontas))
        diga(f"SOMA g: {conta}")


def etapa_h() -> None:
    novas, keeps = [Copia(i) for i in (1, 2, 3)], [Copia(i) for i in (4, 5, 6)]
    for c in novas + keeps:
        c.instalar()
    recuo = 460 if r.API == 26 else 620
    conta = {"curta": [0, 0], "so_keep": [0, 0]}
    for volta in range(1, 4):
        if all(v[1] >= ALVO for v in conta.values()):
            break
        diga(f"-- h, volta {volta}")
        try:
            prontas = perdidas([c for par in zip(novas, keeps) for c in par], recuo)
        except RuntimeError as e:
            diga(f"ERRO no preparo: {e}")
            continue
        dados = {}
        for k, (c, antes) in enumerate(prontas.items()):
            c.papel_de("curta" if c in novas else "so_keep", recuo)
            try:
                desde1 = c.abrir(nova=True)
                esperar(lambda: eventos(c.linhas(desde1), "ON_START"), 30, "ON_START")
                on1 = eventos(c.linhas(desde1), "ON_START")[0]["quando"]
                dormir_ate(on1 + (1_500, 3_000, 4_500)[k // 2])
                matar([c])  # aperta Home, espera 1,5 s e mata: tela na frente renasceria
                corte = agora() - on1
                meio = fotografar([c], "h-cortada", volta=volta)[c.nome]
                updates1 = len(pedidos(c.linhas(desde1), "tela"))
                desde2 = c.abrir(nova=True)
                v = viver(c, desde2)
                linhas2 = c.linhas(desde2)
                matar([c])
                morte = agora()
                f = fotografar([c], "h-depois", volta=volta)[c.nome]
                dados[c] = {"corte_ms": corte, "updates_na_primeira": updates1, "sumida_depois_do_corte": sumida(meio), "espera_medida_ms": v["espera_medida_ms"],
                            "voltou": f["tarefa"]["tem_trabalho"], "morte": morte, "antes_do_prazo": morte < f["tarefa"]["prazo"],
                            "prazo_mudou_ms": f["tarefa"]["prazo"] - antes["tarefa"]["prazo"], "rodou_na_abertura": any(x["medicao"] == "M9-inicio" for x in linhas2)}
                diga(f"h v{volta} {c.nome} {c.papel}: {json.dumps(dados[c])}")
            except RuntimeError as e:
                anotar(tipo="erro", etapa="h", volta=volta, copia=c.nome, erro=str(e))
                diga(f"ERRO h {c.nome}: {e}")
                matar([c])
        if not dados:
            continue
        prazo, desde = max(f["tarefa"]["prazo"] for f in prontas.values()), min(d["morte"] for d in dados.values())
        alvo = [c for c in dados if c in novas and dados[c]["voltou"]]
        while agora() < prazo + 420_000:
            # O controle não deve rodar: espera o prazo de todos mais 75 s.
            if all(concluiu(c, dados[c]["morte"]) for c in alvo) and agora() > prazo + 75_000:
                break
            if r.API == 36 and agora() > prazo + 60_000 and not all(concluiu(c, dados[c]["morte"]) for c in alvo):
                EMPURRAO.ligar("h: o sistema não soltou 60 s depois do prazo")
            time.sleep(2)
        fim = fotografar(list(dados), "h-fim", volta=volta)
        for c, d in dados.items():
            s = r.sobre_a_partida(c, d["morte"])
            valida = 2_000 <= d["corte_ms"] <= 8_000 and d["sumida_depois_do_corte"] and d["antes_do_prazo"]
            certo = (d["updates_na_primeira"] == 0 and d["voltou"] and boa(fim[c.nome])) if c in novas else (d["voltou"] or s["comecou"] > 0 or d["rodou_na_abertura"])
            conta[c.papel][0] += bool(valida and certo)
            conta[c.papel][1] += valida
            primeiro = next((x["hora"] for x in c.linhas(d["morte"]) if x["medicao"] == "M9-inicio"), None)
            anotar(tipo="h", volta=volta, copia=c.nome, papel=c.papel, valida=valida, **d, boa=boa(fim[c.nome]), partida=s, tarefa=fim[c.nome]["tarefa"],
                   empurrao=EMPURRAO.entre(d["morte"], primeiro or agora()))
            diga(f"h v{volta} {c.nome} {c.papel}: valida={valida} boa={boa(fim[c.nome])} {json.dumps(s)}")
        matar(list(dados), inicio=False)
        EMPURRAO.desligar()
        guardar(list(dados))
        diga(f"SOMA h (no controle, quantas voltaram ou rodaram): {conta}")


if __name__ == "__main__":
    try:
        r.rodar({"e": etapa_e, "f": etapa_f, "b1": lambda: etapa_prazo("b1"), "b2": lambda: etapa_prazo("b2"), "i": lambda: etapa_prazo("i"), "g": etapa_g, "h": etapa_h})
    finally:
        EMPURRAO.desligar()
