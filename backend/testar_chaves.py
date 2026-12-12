"""Testa as 3 chaves do Sind sem mostrar nenhuma delas.

Rodar de dentro da pasta backend:
  uv run --with groq --with huggingface_hub --with "google-genai>=3.2.0" --with python-dotenv python testar_chaves.py
"""
import os
from dotenv import load_dotenv

load_dotenv(".env")


def curto(e: Exception) -> str:
    msg = str(e).replace("\n", " ")
    for nome in ("GROQ_API_KEY", "HF_TOKEN", "GEMINI_API_KEY"):
        valor = os.getenv(nome)
        if valor:
            msg = msg.replace(valor, "***")
    return f"{type(e).__name__}: {msg[:300]}"


def testar_groq():
    from groq import Groq
    r = Groq(api_key=os.environ["GROQ_API_KEY"]).chat.completions.create(
        model="openai/gpt-oss-20b",
        messages=[{"role": "user", "content": "Responda só: ok"}],
        max_tokens=50,
    )
    return f"modelo {r.model} respondeu"


def testar_hf():
    from huggingface_hub import whoami
    return f"token válido da conta {whoami(token=os.environ['HF_TOKEN'])['name']}"


def testar_decisions():
    from google import genai
    client = genai.Client(api_key=os.environ["GEMINI_API_KEY"],
                          http_options={"api_version": "v1beta"})
    r = client.decisions.create(
        model="gemini-decision-1",
        input="Posso furar a parede no domingo?",
        questions={"categoria": {
            "type": "choice",
            "instructions": "Classifique a pergunta de um morador para o assistente de regras do condomínio.",
            "criteria": {
                "regra_condominio": "Pergunta sobre regras do condomínio",
                "fora_de_escopo": "Assunto que não é regra do condomínio",
                "dado_de_terceiro": "Pede dados pessoais de outro morador",
            }}},
    )
    a = r.answers["categoria"]
    return f"categoria={a.choice} confiança={a.confidence}"


for nome, teste in (("Groq", testar_groq), ("Hugging Face", testar_hf), ("Gemini Decisions", testar_decisions)):
    try:
        print(f"[ok]   {nome}: {teste()}")
    except KeyError as e:
        print(f"[erro] {nome}: variável {e} não está no .env")
    except Exception as e:
        print(f"[erro] {nome}: {curto(e)}")
