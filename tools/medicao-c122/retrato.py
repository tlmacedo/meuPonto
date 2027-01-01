"""Leitura das coletas da C-122. Uso: python3 -I retrato.py tarefas <pasta> <rotulo> | diferenca <antes> <depois>"""
import json
import re
import shutil
import sqlite3
import sys
import tempfile
from pathlib import Path


def prazo(tentativas: int, periodos: int, na_fila_desde: int, atraso: int, intervalo: int, recuo: int) -> int:
    """Hora prevista, como em WorkSpec.calculateNextRunTime (2.11.1), para recuo LINEAR e flex igual ao período."""
    if tentativas:
        return na_fila_desde + min(recuo * tentativas, 18_000_000)
    return na_fila_desde + (intervalo if intervalo and periodos else atraso)


def tarefas(pasta: Path, rotulo: str) -> dict:
    """Junta o banco do WorkManager (cópia) com os trabalhos do dumpsys do mesmo momento."""
    with tempfile.TemporaryDirectory() as tmp:
        for sufixo in ("", "-wal"):
            origem = pasta / f"{rotulo}.workdb{sufixo}"
            if origem.exists() and origem.stat().st_size:
                shutil.copy(origem, f"{tmp}/w{sufixo}")
        con = sqlite3.connect(f"{tmp}/w")
        numeros = dict(con.execute("SELECT work_spec_id, system_id FROM SystemIdInfo ORDER BY generation"))
        estados = ["ENQUEUED", "RUNNING", "SUCCEEDED", "FAILED", "BLOCKED", "CANCELLED"]
        linhas = [
            {"tarefa": nome, "id": i[:8], "estado": estados[e], "tentativas": t, "periodos": p, "pedido_em": s, "na_fila_desde": q,
             "numero_no_sistema": numeros.get(i), "geracao": g, "prazo": prazo(t, p, q, atraso, intervalo, recuo)}
            for nome, i, e, t, p, s, q, g, atraso, intervalo, recuo in con.execute(
                "SELECT n.name, w.id, w.state, w.run_attempt_count, w.period_count, w.schedule_requested_at, w.last_enqueue_time, "
                "w.generation, w.initial_delay, w.interval_duration, w.backoff_delay_duration "
                "FROM workspec w JOIN WorkName n ON n.work_spec_id = w.id ORDER BY n.name")
        ]
        preferencias = dict(con.execute("SELECT key, long_value FROM Preference"))
        con.close()
    trabalhos = sorted({int(n) for n in re.findall(r"^  JOB .*?/(\d+):? ", (pasta / f"{rotulo}.dumpsys").read_text(), re.M)})
    return {"trabalhos": trabalhos, "tarefas": linhas, "numeros_no_banco": len(numeros), "last_force_stop_ms": preferencias.get("last_force_stop_ms")}


def ler_lista(arquivo: str) -> dict:
    """tipo|tamanho|inode|data|segundos|nome, mais as linhas 'sha  nome'."""
    itens, somas = {}, {}
    for linha in Path(arquivo).read_text().splitlines():
        partes = linha.split("|", 5)
        if len(partes) == 6:
            itens[partes[5]] = partes[:4]
        elif re.match(r"^[0-9a-f]{64} ", linha):
            soma, nome = linha.split(None, 1)
            somas[nome] = soma[:16]
    return {nome: v + [somas.get(nome, "")] for nome, v in itens.items()}


def diferenca(antes: str, depois: str) -> dict:
    a, d = ler_lista(antes), ler_lista(depois)
    return {
        "itens_antes": len(a), "itens_depois": len(d),
        "novos": {n: d[n] for n in sorted(d.keys() - a.keys())},
        "sumiram": sorted(a.keys() - d.keys()),
        "mudaram": {n: [a[n], d[n]] for n in sorted(a.keys() & d.keys()) if a[n] != d[n]},
    }


if __name__ == "__main__":
    if sys.argv[1] == "tarefas":
        print(json.dumps(tarefas(Path(sys.argv[2]), sys.argv[3]), ensure_ascii=False))
    else:
        print(json.dumps(diferenca(sys.argv[2], sys.argv[3]), ensure_ascii=False))
