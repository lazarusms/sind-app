"""Porteiro: decide se a pergunta segue para o RAG (research R6, R7).

PORTEIRO=decisions → Gemini Decisions (gemini-decision-1); se falhar, few-shot no ChatGroq.
PORTEIRO=groq      → só o few-shot no ChatGroq.
"""

import logging
import os

from app import config
from app.modelos import Classificacao
from app.prompts import CRITERIOS_PORTEIRO, INSTRUCOES_PORTEIRO, prompt_porteiro_groq

log = logging.getLogger("sind.porteiro")


class PorteiroIndisponivel(RuntimeError):
    pass


class Porteiro:
    def __init__(self, modo: str | None = None):
        self.modo = (modo or config.PORTEIRO).lower()
        self._gemini = None
        self._cadeia_groq = None

    # -- Gemini Decisions --
    def _decisions(self, pergunta: str) -> Classificacao:
        if self._gemini is None:
            from google import genai

            self._gemini = genai.Client(
                api_key=os.environ["GEMINI_API_KEY"],
                http_options={
                    "api_version": "v1beta",
                    "timeout": int(config.TIMEOUT_PORTEIRO * 1000),
                },
            )
        r = self._gemini.decisions.create(
            model="gemini-decision-1",
            input=pergunta,
            questions={
                "categoria": {
                    "type": "choice",
                    "instructions": INSTRUCOES_PORTEIRO,
                    "criteria": CRITERIOS_PORTEIRO,
                }
            },
        )
        a = r.answers["categoria"]
        return Classificacao(
            classificador="decisions",
            categoria=a.choice,
            confianca=float(a.confidence),
            probabilidades={
                k: float(v) for k, v in (getattr(a, "probabilities", None) or {}).items()
            }
            or None,
        )

    # -- Few-shot no Groq --
    def _groq(self, pergunta: str) -> Classificacao:
        if self._cadeia_groq is None:
            from langchain_core.output_parsers import JsonOutputParser
            from langchain_groq import ChatGroq

            llm = ChatGroq(
                model=config.GROQ_MODEL,
                temperature=0,
                max_tokens=300,
                timeout=config.TIMEOUT_PORTEIRO,
                max_retries=1,
                reasoning_effort="low",
            )
            self._cadeia_groq = prompt_porteiro_groq() | llm | JsonOutputParser()
        saida = self._cadeia_groq.invoke({"pergunta": pergunta})
        return Classificacao(
            classificador="groq",
            categoria=saida["categoria"],
            confianca=float(saida.get("confianca", 0)),
        )

    def classificar(self, pergunta: str) -> Classificacao:
        if self.modo == "decisions":
            try:
                return self._decisions(pergunta)
            except Exception as e:  # noqa: BLE001 — qualquer falha aciona o fallback
                log.warning("Decisions falhou (%s); usando fallback Groq", type(e).__name__)
        try:
            return self._groq(pergunta)
        except Exception as e:
            raise PorteiroIndisponivel(config.mascarar(f"{type(e).__name__}: {e}")[:200]) from e
