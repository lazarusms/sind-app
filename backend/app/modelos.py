"""Modelos do contrato (contracts/perguntas.openapi.yaml).

Os nomes seguem app-android/.../core/model/Models.kt: Resposta, Fonte, Alteracao, LocalProcurado.
"""

from typing import Literal

from pydantic import BaseModel, ConfigDict, Field, field_validator

Status = Literal["respondida", "sem_resposta", "recusada"]
Motivo = Literal["fora_de_escopo", "dado_de_terceiro", "manipulacao"]
Categoria = Literal["regra_condominio", "fora_de_escopo", "dado_de_terceiro", "manipulacao"]


class PerguntaIn(BaseModel):
    model_config = ConfigDict(extra="forbid")

    pergunta: str = Field(min_length=5, max_length=300)

    @field_validator("pergunta", mode="before")
    @classmethod
    def aparar(cls, v):
        return v.strip() if isinstance(v, str) else v


class Fonte(BaseModel):
    id: str
    documento: str
    artigo: str
    pagina: int = Field(ge=1)
    atualizadoEm: str = Field(pattern=r"^\d{2}/\d{2}/\d{4}$")
    trecho: str
    grifo: str
    # Feature 003: id do documento (conv, reg, age-2306…) para o app abrir o documento completo.
    documentoId: str = ""


class Alteracao(BaseModel):
    ata: str
    antes: str


class Resposta(BaseModel):
    abertura: str = Field(max_length=40)
    frase: str = Field(max_length=160)
    fontes: list[Fonte] = Field(min_length=1)
    alteracao: Alteracao | None = None


class LocalProcurado(BaseModel):
    nome: str
    detalhe: str


class BlocoDocumento(BaseModel):
    ref: str
    pagina: int
    texto: str


class DocumentoCompleto(BaseModel):
    """Feature 003: GET /documentos/{id}."""

    id: str
    documento: str
    tipo: str
    data: str
    blocos: list[BlocoDocumento]


class ItemBiblioteca(BaseModel):
    """Emenda 003 (14/12): GET /documentos."""

    id: str
    documento: str
    tipo: str
    data: str  # DD/MM/AAAA
    dataIso: str
    resumo: str  # "35 artigos" / "3 itens"
    alterados: list[str]  # artigos alterados por ata posterior, ex.: ["Art. 14", "Art. 25"]


class Resultado(BaseModel):
    """Envelope com um dos três status. Campos que não se aplicam ficam fora do JSON."""

    status: Status
    resposta: Resposta | None = None
    procurados: list[LocalProcurado] | None = None
    motivo: Motivo | None = None
    mensagem: str | None = None


class Classificacao(BaseModel):
    classificador: Literal["decisions", "groq", "fake"]
    categoria: Categoria
    confianca: float = Field(ge=0, le=1)
    # Só para o modo demo (FR-018): probabilidade de cada categoria, quando o Decisions devolve.
    probabilidades: dict[str, float] | None = None

    @property
    def aceita(self) -> bool:
        from app.config import LIMIAR_PORTEIRO

        return self.categoria == "regra_condominio" and self.confianca > LIMIAR_PORTEIRO


# Saída que o LLM devolve (research R4): ele escolhe o trecho e o grifo; o código preenche o resto.
class FonteLLM(BaseModel):
    trecho_id: str
    artigo: str = ""
    grifo: str = ""


class AlteracaoLLM(BaseModel):
    ata: str = ""
    antes: str = ""


class SaidaLLM(BaseModel):
    encontrado: bool
    abertura: str = ""
    frase: str = ""
    fontes: list[FonteLLM] = []
    alteracao: AlteracaoLLM | None = None
