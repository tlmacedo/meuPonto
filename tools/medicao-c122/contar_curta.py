"""Contagens da medição curta da P18, direto das linhas da coleta. Uso: python3 -I contar_curta.py <pasta p18c-...> [...]
Junta as pastas da mesma etapa e API. Em (f), (b) e (i) uma perda conta sempre, mesmo em volta fora da janela; (g) e (h) só contam voltas válidas."""
import json
import sys
from collections import Counter, defaultdict
from pathlib import Path

grupos = defaultdict(list)
for pasta in map(Path, sys.argv[1:]):
    etapa, serial = pasta.name.split("-")[1], pasta.name.split("-")[3]
    grupos[(etapa, {"5580": 36, "5582": 26}[serial])] += [json.loads(x) for x in open(pasta / "linhas.jsonl")]


def faixa(valores) -> str:
    v = sorted(x for x in valores if x is not None)
    return f"{v[0]} a {v[-1]} ms, mediana {v[len(v) // 2]} (n={len(v)})" if v else "sem dado"


for (etapa, api), linhas in sorted(grupos.items()):
    print(f"\n## {etapa}, API {api}")
    de = lambda t: [x for x in linhas if x["tipo"] == t]  # noqa: E731, B023
    vale = [x for x in de(etapa) if x.get("valida", x.get("valido", True))]
    if etapa == "e":
        print("  ciclos:", len(de("e")), "válidos:", len(vale), "certos:", sum(x["certo"] for x in vale))
        print("  UPDATE por passo:", Counter(str([p["update"] for p in x["passos"]]) for x in vale), "espera:", faixa(m for x in vale for p in x["passos"] for m in p["espera_ms"]))
        print("  prazo mudou:", Counter(p["prazo_mudou_ms"] for x in vale for p in x["passos"]))
    for papel in sorted({x.get("papel", "") for x in de(etapa)}) if etapa in "fgh" else []:
        g = [x for x in vale if x["papel"] == papel]
        print(f"  {papel}: válidas {len(g)}, fora {sum(x['papel'] == papel for x in de(etapa)) - len(g)};", dict(Counter(x.get("desfecho", f"voltou={x.get('voltou')} boa={x.get('boa')}") for x in g)),
              "| com empurrão:", sum(x["empurrao"] for x in g), "| espera:", faixa(x.get("espera_medida_ms") for x in g))
        if etapa == "f":
            print("    terminou antes do pedido:", sum(x["terminou_antes_do_pedido"] for x in g), "| execuções por volta:", dict(Counter(len(x["inicios"]) for x in g)))
            print("    fim da 1ª execução, a partir do ON_START:", faixa(x["fins"][0] - x["on_start"] if x["fins"] else None for x in g))
        if etapa == "g":
            print("    rodou antes do pedido:", sum(x["rodou_antes_do_pedido"] for x in g), "| rodou com a tela:", sum(x["rodou_com_a_tela"] for x in g), "| prazo vencido há:", faixa(x["prazo_vencido_ha_ms"] for x in g))
        if etapa == "h":
            print("    UPDATE na primeira:", [x["updates_na_primeira"] for x in g], "corte:", faixa(x["corte_ms"] for x in g), "rodou:", [x["partida"]["comecou"] for x in g], "prazo mudou:", [x["prazo_mudou_ms"] for x in g])
    if etapa in ("b1", "b2", "i"):
        todas = de(etapa)
        print("  feitas:", len(todas), "válidas:", len(vale), dict(Counter(x["desfecho"] for x in vale)), "| fora da janela ou da conta:", dict(Counter(x["desfecho"] for x in todas if not x["valida"])))
        print("  perdas na janela:", sum(x["desfecho"] == "perda" and x["na_janela"] for x in todas), "perdas fora:", sum(x["desfecho"] == "perda" and not x["na_janela"] for x in todas))
        print("  com empurrão (válidas):", sum(x["empurrao"] for x in vale), "| espera:", faixa(x["espera_medida_ms"] for x in vale), "| terminou antes do pedido:", sum(x["terminou_antes_do_pedido"] for x in vale))
        print("  entrega menos ON_START:", faixa(x["entrega_menos_on_start_ms"] for x in vale), "| entrega menos pedido:", faixa(x["entrega_menos_pedido_ms"] for x in vale))
        print("  veio primeiro x desfecho:", dict(Counter((x["primeiro"], x["desfecho"]) for x in vale)))
        print("  puladas:", len(de("pulada")), "não entregues:", len(de("não entregue")), "controles:", dict(Counter((x["boa"], x["empurrao"]) for x in de("controle"))))
    print("  (d):", [(x["volta"], "boa" if x["boa"] else "NÃO", x["onde"], f"vencido={x['prazo_vencido']}", f"empurrão={x['empurrao']}") for x in de("d")], "erros em (d):", len(de("d-erro")))
    dep = de("interrompida-depois")
    print("  interrompidas acompanhadas:", len(dep), "concluíram:", sum(x["boa"] for x in dep), "com empurrão:", sum(x["empurrao"] for x in dep))
    print("  erros:", [x.get("erro") for x in de("erro")])
