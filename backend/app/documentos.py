"""Catálogo dos documentos do condomínio (data-model.md › Catálogo de documentos).

É a fonte única de nome, tipo e data de cada PDF: a fonte de uma resposta nunca vem do texto
livre do modelo (Princípio I).
"""

from dataclasses import dataclass
from datetime import date


@dataclass(frozen=True)
class DocumentoInfo:
    arquivo: str
    id: str
    documento: str
    tipo: str  # convencao | regimento | ata
    data: str  # ISO yyyy-mm-dd

    @property
    def data_br(self) -> str:
        return data_br(self.data)

    @property
    def nome_ata(self) -> str:
        """'Ata da AGE de 12/03/2025' -> 'AGE de 12/03/2025' (formato de Alteracao.ata)."""
        return self.documento.removeprefix("Ata da ").removeprefix("Ata de ")


CATALOGO: tuple[DocumentoInfo, ...] = (
    DocumentoInfo(
        "convencao-2019.pdf", "conv", "Convenção do Condomínio", "convencao", "2019-08-15"
    ),
    DocumentoInfo("regimento-2024.pdf", "reg", "Regimento Interno 2024", "regimento", "2024-02-10"),
    DocumentoInfo(
        "ata-age-2023-06-22.pdf", "age-2306", "Ata da AGE de 22/06/2023", "ata", "2023-06-22"
    ),
    DocumentoInfo(
        "ata-age-2025-01-20.pdf", "age-2501", "Ata da AGE de 20/01/2025", "ata", "2025-01-20"
    ),
    DocumentoInfo(
        "ata-age-2025-03-12.pdf", "age-2503", "Ata da AGE de 12/03/2025", "ata", "2025-03-12"
    ),
)

POR_ID = {d.id: d for d in CATALOGO}


def data_br(iso: str) -> str:
    d = date.fromisoformat(iso)
    return f"{d.day:02d}/{d.month:02d}/{d.year}"
