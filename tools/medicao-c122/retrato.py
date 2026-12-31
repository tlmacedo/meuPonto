"""Leitura das coletas da C-122. Uso: python3 -I retrato.py tarefas <pasta> <rotulo> | diferenca <antes> <depois>"""
import json
import re
import shutil
import sqlite3
import sys
import tempfile
from pathlib import Path


def tarefas(pasta: Path, rotulo: str) -> dict:
    """Junta o banco do WorkManager (cópia) com os trabalhos do dumpsys do mesmo momento."""
    with tempfile.TemporaryDirectory() as tmp:
        for sufixo in ("", "-wal"):
            origem = pasta / f"{rotulo}.workdb{sufixo}"
            if origem.exists() and origem.stat().st_size:
                shutil.copy(origem, f"{tmp}/w{sufixo}")
        con = sqlite3.connect(f"{tmp}/w")
        numeros = dict(con.execute("SELECT work_spec_id, system_id FROM SystemIdInfo"))
        estados = ["ENQUEUED", "RUNNING", "SUCCEEDED", "FAILED", "BLOCKED", "CANCELLED"]
        linhas = [
            {"tarefa": nome, "id": i[:8], "estado": estados[e], "tentativas": t, "periodos": p, "pedido_em": s, "na_fila_desde": q,
             "numero_no_sistema": numeros.get(i)}
            for nome, i, e, t, p, s, q in con.execute(
                "SELECT n.name, w.id, w.state, w.run_attempt_count, w.period_count, w.schedule_requested_at, w.last_enqueue_time "
                "FROM workspec w JOIN WorkName n ON n.work_spec_id = w.id ORDER BY n.name")
        ]
        preferencias = dict(con.execute("SELECT key, long_value FROM Preference"))
        con.close()
    trabalhos = sorted({int(n) for n in re.findall(r"^  JOB .*?/(\d+):? ", (pasta / f"{rotulo}.dumpsys").read_text(), re.M)})
    return {"trabalhos": trabalhos, "tarefas": linhas, "last_force_stop_ms": preferencias.get("last_force_stop_ms")}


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


if sys.argv[1] == "tarefas":
    print(json.dumps(tarefas(Path(sys.argv[2]), sys.argv[3]), ensure_ascii=False))
else:
    print(json.dumps(diferenca(sys.argv[2], sys.argv[3]), ensure_ascii=False))
