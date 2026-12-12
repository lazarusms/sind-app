"""Gera os PDFs fictícios do condomínio a partir de fontes/*.md.

Formato dos fontes: ver .claude/skills/documento-condominio/SKILL.md.

Uso (em backend/dados):
    uv run --with reportlab python gerar_pdfs.py            # todos
    uv run --with reportlab python gerar_pdfs.py ata-age-2025-03-12
"""

import re
import sys
from pathlib import Path
from xml.sax.saxutils import escape

from reportlab.lib.enums import TA_CENTER, TA_JUSTIFY
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.units import cm
from reportlab.platypus import PageBreak, Paragraph, SimpleDocTemplate

AQUI = Path(__file__).resolve().parent
FONTES = AQUI / "fontes"
CONDOMINIO = "Residencial Jardim das Palmeiras (documento fictício)"

TITULO = ParagraphStyle("titulo", fontName="Helvetica-Bold", fontSize=15, leading=19,
                        alignment=TA_CENTER, spaceAfter=4)
DATA = ParagraphStyle("data", fontName="Helvetica", fontSize=10.5, leading=14,
                      alignment=TA_CENTER, spaceAfter=16)
CAPITULO = ParagraphStyle("capitulo", fontName="Helvetica-Bold", fontSize=11.5, leading=15,
                          spaceBefore=10, spaceAfter=8)
CORPO = ParagraphStyle("corpo", fontName="Helvetica", fontSize=11, leading=15.5,
                       alignment=TA_JUSTIFY, spaceAfter=8)
PARAGRAFO = ParagraphStyle("paragrafo", parent=CORPO, leftIndent=0.8 * cm)

ROTULO = re.compile(r"^(Art\. \d+º?\.?|§ \d+º|Parágrafo único\.|Item \d+\.)")


def blocos(texto: str):
    """Converte o .md em (titulo, flowables)."""
    titulo, itens = "", []
    for linha in texto.splitlines():
        linha = linha.strip()
        if not linha:
            continue
        if linha == "<!-- pagina -->":
            itens.append(PageBreak())
        elif linha.startswith("# "):
            titulo = linha[2:].strip()
            itens.append(Paragraph(escape(titulo), TITULO))
        elif linha.startswith("## "):
            itens.append(Paragraph(escape(linha[3:].strip()), CAPITULO))
        elif linha.startswith("Data:"):
            itens.append(Paragraph(escape(linha), DATA))
        else:
            html = escape(linha)
            m = ROTULO.match(linha)
            if m:
                html = f"<b>{escape(m.group(1))}</b>{escape(linha[m.end():])}"
            estilo = PARAGRAFO if linha.startswith(("§", "Parágrafo único")) else CORPO
            itens.append(Paragraph(html, estilo))
    return titulo, itens


def gerar(fonte: Path) -> Path:
    titulo, itens = blocos(fonte.read_text(encoding="utf-8"))
    destino = AQUI / f"{fonte.stem}.pdf"

    def rodape(canvas, doc):
        canvas.saveState()
        canvas.setFont("Helvetica", 8.5)
        canvas.drawString(2.5 * cm, 1.5 * cm, f"{CONDOMINIO} · {titulo}")
        canvas.drawRightString(A4[0] - 2.5 * cm, 1.5 * cm, f"Página {doc.page}")
        canvas.restoreState()

    doc = SimpleDocTemplate(str(destino), pagesize=A4, title=titulo, author=CONDOMINIO,
                            leftMargin=2.5 * cm, rightMargin=2.5 * cm,
                            topMargin=2.5 * cm, bottomMargin=2.5 * cm)
    doc.build(itens, onFirstPage=rodape, onLaterPages=rodape)
    return destino


def main(nomes: list[str]) -> None:
    fontes = [FONTES / f"{n}.md" for n in nomes] if nomes else sorted(FONTES.glob("*.md"))
    for fonte in fontes:
        print(f"{fonte.name} -> {gerar(fonte).name}")


if __name__ == "__main__":
    main(sys.argv[1:])
