"""Modo demonstração (FR-018, research R15): mostra no console o caminho de cada pergunta.

Liga com SIND_DEMO=1. Só imprime na tela (nunca grava em arquivo) e não muda nenhuma resposta.
"""

import os
import textwrap

from rich.console import Console
from rich.panel import Panel
from rich.table import Table
from rich.text import Text

ATIVO = os.getenv("SIND_DEMO", "").strip() == "1"
_console = Console(highlight=False, soft_wrap=False)

AMARELO = "#F5D547"


def _ms(ms: float) -> str:
    return f"{ms / 1000:.2f} s" if ms >= 1000 else f"{ms:.0f} ms"


def pergunta(texto: str) -> None:
    if not ATIVO:
        return
    _console.rule(Text("Sind · nova pergunta", style="bold"), style="grey50")
    _console.print(
        Panel(
            Text(texto, style="bold white"),
            title="1 · Pergunta recebida",
            title_align="left",
            border_style="white",
        )
    )


def porteiro(c, ms: float) -> None:
    if not ATIVO:
        return
    nome = (
        "Gemini Decisions · gemini-decision-1"
        if c.classificador == "decisions"
        else (f"fallback few-shot · {c.classificador}")
    )
    t = Table(show_header=True, header_style="bold", box=None, pad_edge=False)
    t.add_column("categoria")
    t.add_column("probabilidade", justify="right")
    t.add_column("")
    probs = c.probabilidades or {c.categoria: c.confianca}
    for cat, p in sorted(probs.items(), key=lambda x: -x[1]):
        barra = "█" * max(1, round(p * 30)) if p >= 0.005 else ""
        estilo = "bold green" if cat == c.categoria else "grey58"
        t.add_row(
            Text(cat, style=estilo), Text(f"{p:.1%}", style=estilo), Text(barra, style=estilo)
        )
    decisao = (
        Text("✓ segue para a busca nos documentos", style="bold green")
        if c.aceita
        else Text(f"✗ recusada ({c.categoria}): não consulta os documentos", style="bold red")
    )
    corpo = Table.grid(padding=(0, 0))
    corpo.add_row(Text(f"{nome}  ·  confiança {c.confianca:.3f}  ·  {_ms(ms)}", style="cyan"))
    corpo.add_row(t)
    corpo.add_row(decisao)
    _console.print(
        Panel(
            corpo,
            title="2 · Porteiro (IA classifica antes do RAG)",
            title_align="left",
            border_style="cyan",
        )
    )


def recuperacao(docs_scores, ms: float) -> None:
    if not ATIVO:
        return
    t = Table(show_header=True, header_style="bold", box=None, pad_edge=False)
    t.add_column("#")
    t.add_column("documento · artigo · página · data")
    t.add_column("similaridade", justify="right")
    t.add_column("começo do trecho", max_width=60, overflow="ellipsis", no_wrap=True)
    for i, (d, sim) in enumerate(docs_scores, start=1):
        m = d.metadata
        refs = ", ".join(m.get("refs") or [m.get("ref", "")])
        ref = f"{m['documento']} · {refs} · p. {m['pagina']} · {m['data']}"
        inicio = " ".join(d.page_content.split())[:100]
        t.add_row(f"T{i}", ref, f"{sim:.3f}", inicio)
    _console.print(
        Panel(
            t,
            title=f"3 · Busca semântica · FAISS k=3 · multilingual-e5-base · {_ms(ms)} · mais recente primeiro",
            title_align="left",
            border_style="magenta",
        )
    )


def geracao(modelo: str, msg, ms: float, tentativa: int) -> None:
    if not ATIVO or msg is None:
        return
    uso = getattr(msg, "usage_metadata", None) or {}
    linha = Text(
        f"{modelo}  ·  {uso.get('input_tokens', '?')} tokens de entrada  ·  "
        f"{uso.get('output_tokens', '?')} de saída  ·  {_ms(ms)}"
        + (f"  ·  tentativa {tentativa}" if tentativa > 1 else ""),
        style="yellow",
    )
    corpo = Table.grid()
    corpo.add_row(linha)
    raciocinio = (getattr(msg, "additional_kwargs", {}) or {}).get("reasoning_content")
    if raciocinio:
        texto = textwrap.shorten(" ".join(raciocinio.split()), width=700, placeholder=" …")
        corpo.add_row(Text(""))
        corpo.add_row(Text("IA pensando:", style=f"bold {AMARELO}"))
        corpo.add_row(Text(texto, style="italic grey85"))
    _console.print(
        Panel(
            corpo,
            title="4 · Geração · ChatGroq (LCEL: prompt | llm | parser)",
            title_align="left",
            border_style="yellow",
        )
    )


def resultado(r, ms_total: float) -> None:
    if not ATIVO:
        return
    corpo = Table.grid(padding=(0, 1))
    if r.status == "respondida":
        corpo.add_row(
            Text("status", style="bold"),
            Text("respondida ✓  (JSON validado pelo Pydantic)", style="bold green"),
        )
        corpo.add_row(
            Text("resposta", style="bold"), Text(f"{r.resposta.abertura} {r.resposta.frase}")
        )
        for i, f in enumerate(r.resposta.fontes):
            corpo.add_row(
                Text("fonte" if i == 0 else "", style="bold"),
                Text(
                    f"{f.documento} · {f.artigo} · p. {f.pagina} · atualizado em {f.atualizadoEm}"
                ),
            )
        f0 = r.resposta.fontes[0]
        corpo.add_row(Text("grifo", style="bold"), Text(f0.grifo, style=f"black on {AMARELO}"))
        if r.resposta.alteracao:
            a = r.resposta.alteracao
            corpo.add_row(
                Text("alteração", style="bold"),
                Text(f"regra alterada pela {a.ata} · antes: {a.antes}", style="bold #D4875C"),
            )
    elif r.status == "sem_resposta":
        corpo.add_row(
            Text("status", style="bold"),
            Text("sem_resposta: não encontrei, não invento", style="bold #D4875C"),
        )
        for p in r.procurados or []:
            corpo.add_row(Text("procurei", style="bold"), Text(f"{p.nome} · {p.detalhe}"))
    else:
        corpo.add_row(
            Text("status", style="bold"), Text(f"recusada · {r.motivo}", style="bold red")
        )
        corpo.add_row(Text("mensagem", style="bold"), Text(r.mensagem or ""))
    corpo.add_row(Text("tempo total", style="bold"), Text(_ms(ms_total)))
    _console.print(
        Panel(corpo, title="5 · Resposta enviada ao app", title_align="left", border_style="green")
    )


def erro(etapa: str, e: Exception) -> None:
    if ATIVO:
        _console.print(
            Panel(
                Text(f"{etapa}: {type(e).__name__}", style="bold red"),
                title="erro",
                title_align="left",
                border_style="red",
            )
        )
