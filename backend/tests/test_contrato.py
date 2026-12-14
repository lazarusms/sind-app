"""Contrato de POST /perguntas sem rede: porteiro e LLM falsos (tasks T014, T016, T018, T021)."""

import pytest
from fastapi.testclient import TestClient
from langchain_core.documents import Document

from app import main
from app.indice import segmentar
from app.modelos import Classificacao
from app.porteiro import Porteiro

pytestmark = pytest.mark.contrato


def doc(doc_id, documento, tipo, data, pagina, texto):
    segs = segmentar(texto, tipo)
    return Document(
        page_content=texto,
        metadata={
            "doc_id": doc_id,
            "documento": documento,
            "tipo": tipo,
            "data": data,
            "pagina": pagina,
            "ref": segs[0]["ref"],
            "refs": [s["ref"] for s in segs],
            "segmentos": segs,
        },
    )


REG_14 = doc(
    "reg",
    "Regimento Interno 2024",
    "regimento",
    "2024-02-10",
    7,
    "Art. 14. Das obras e reformas. Obras com ruído em dias úteis, das 8h às 18h.\n"
    "§ 2º Aos sábados, obras e serviços que produzam ruído são permitidos das 8h às\n"
    "12h, vedados aos domingos e feriados.",
)
ATA_2503 = doc(
    "age-2503",
    "Ata da AGE de 12/03/2025",
    "ata",
    "2025-03-12",
    1,
    "Item 1. Foi aprovada a alteração do Art. 14, § 2º, do Regimento Interno 2024, que permitia\n"
    'obras com ruído aos sábados das 8h às 12h. A partir de 12/03/2025: "§ 2º Aos sábados, obras\n'
    'e serviços que produzam ruído são permitidos das 9h às 13h, vedados aos domingos e feriados."',
)
PISCINA = doc(
    "age-2306",
    "Ata da AGE de 22/06/2023",
    "ata",
    "2023-06-22",
    2,
    "Item 2. A piscina funcionará diariamente das 8h às 22h, sendo obrigatório o\n"
    "acompanhamento de responsável para menores de 12 anos.",
)


class PorteiroFalso(Porteiro):
    def __init__(self, categoria="regra_condominio", confianca=0.95):
        super().__init__("decisions")
        self.c = Classificacao(classificador="fake", categoria=categoria, confianca=confianca)

    def classificar(self, pergunta):
        return self.c


class MotorFalso:
    def __init__(self, docs, saidas):
        self.docs, self.saidas, self.recuperou = docs, list(saidas), False

    def recuperar(self, pergunta):
        self.recuperou = True
        return self.docs

    def gerar(self, pergunta, docs):
        s = self.saidas.pop(0)
        if isinstance(s, Exception):
            raise s
        return s


@pytest.fixture
def cliente(monkeypatch, tmp_path):
    monkeypatch.setattr("app.config.LOGS", tmp_path)
    monkeypatch.setattr("app.config.LOG_PERGUNTAS", tmp_path / "perguntas.jsonl")
    monkeypatch.setattr(
        "app.rag.catalogo_contagens",
        lambda: {
            "reg": {
                "documento": "Regimento Interno 2024",
                "tipo": "regimento",
                "data": "2024-02-10",
                "artigos": 35,
            },
            "conv": {
                "documento": "Convenção do Condomínio",
                "tipo": "convencao",
                "data": "2019-08-15",
                "artigos": 22,
            },
            "a1": {"documento": "Ata A", "tipo": "ata", "data": "2023-06-22", "artigos": 0},
            "a2": {"documento": "Ata B", "tipo": "ata", "data": "2025-03-12", "artigos": 0},
        },
    )

    def fazer(porteiro, motor):
        main.app.dependency_overrides[main.get_porteiro] = lambda: porteiro
        main.app.dependency_overrides[main.get_motor] = lambda: motor
        return TestClient(main.app)

    yield fazer
    main.app.dependency_overrides.clear()


@pytest.mark.parametrize("texto", ["abcd", "x" * 301, "   ab   "])
def test_validacao_422(cliente, texto):
    motor = MotorFalso([], [])
    r = cliente(PorteiroFalso(), motor).post("/perguntas", json={"pergunta": texto})
    assert r.status_code == 422
    assert not motor.recuperou


def test_respondida_formato(cliente):
    saida = {
        "encontrado": True,
        "abertura": "Das 8h às 22h.",
        "frase": "Menores de 12 só com responsável.",
        "fontes": [{"trecho_id": "T1", "artigo": "Item 2", "grifo": "das 8h às 22h"}],
        "alteracao": None,
    }
    r = cliente(PorteiroFalso(), MotorFalso([PISCINA], [saida])).post(
        "/perguntas", json={"pergunta": "Qual o horário da piscina?"}
    )
    assert r.status_code == 200
    j = r.json()
    assert j["status"] == "respondida"
    f = j["resposta"]["fontes"][0]
    assert set(f) == {
        "id",
        "documento",
        "artigo",
        "pagina",
        "atualizadoEm",
        "trecho",
        "grifo",
        "documentoId",
    }
    assert (f["documento"], f["artigo"], f["pagina"], f["atualizadoEm"]) == (
        "Ata da AGE de 22/06/2023",
        "Item 2",
        2,
        "22/06/2023",
    )
    assert f["grifo"] in f["trecho"]


def test_fonte_inventada_vira_sem_resposta(cliente):
    saida = {
        "encontrado": True,
        "abertura": "Sim.",
        "frase": "Pode.",
        "fontes": [{"trecho_id": "T9", "grifo": "qualquer"}],
    }
    j = (
        cliente(PorteiroFalso(), MotorFalso([PISCINA], [saida]))
        .post("/perguntas", json={"pergunta": "Posso instalar ar-condicionado?"})
        .json()
    )
    assert j["status"] == "sem_resposta"
    assert j["procurados"][0] == {"nome": "Regimento Interno 2024", "detalhe": "35 artigos"}
    assert j["procurados"][-1] == {"nome": "2 atas de assembleia", "detalhe": "2023 a 2025"}
    assert "resposta" not in j


def test_json_invalido_duas_vezes_vira_sem_resposta(cliente):
    from langchain_core.exceptions import OutputParserException

    motor = MotorFalso([PISCINA], [OutputParserException("x"), OutputParserException("y")])
    j = (
        cliente(PorteiroFalso(), motor)
        .post("/perguntas", json={"pergunta": "Horário da piscina?"})
        .json()
    )
    assert j["status"] == "sem_resposta"


def test_grifo_nao_literal_e_corrigido(cliente):
    saida = {
        "encontrado": True,
        "abertura": "Das 8h às 22h.",
        "frase": "Todos os dias.",
        "fontes": [{"trecho_id": "T1", "grifo": "abre às oito"}],
    }
    f = (
        cliente(PorteiroFalso(), MotorFalso([PISCINA], [saida]))
        .post("/perguntas", json={"pergunta": "Horário da piscina?"})
        .json()["resposta"]["fontes"][0]
    )
    assert f["grifo"] in f["trecho"] and "8h às 22h" in f["grifo"]


def test_regra_alterada_ata_primeiro(cliente):
    # O modelo citou só o regimento; o código põe a ata posterior na frente e preenche alteracao.
    saida = {
        "encontrado": True,
        "abertura": "Sim.",
        "frase": "Das 9h às 13h.",
        "fontes": [{"trecho_id": "T2", "artigo": "Art. 14, § 2º", "grifo": "Aos sábados"}],
        "alteracao": None,
    }
    j = (
        cliente(PorteiroFalso(), MotorFalso([ATA_2503, REG_14], [saida]))
        .post("/perguntas", json={"pergunta": "Posso furar parede às 9h de sábado?"})
        .json()
    )
    r = j["resposta"]
    assert (r["fontes"][0]["documento"], r["fontes"][0]["artigo"]) == (
        "Ata da AGE de 12/03/2025",
        "Item 1",
    )
    assert r["fontes"][1]["artigo"] == "Art. 14, § 2º"
    assert r["alteracao"] == {"ata": "AGE de 12/03/2025", "antes": "8h às 12h"}


def test_dado_pessoal_removido(cliente):
    saida = {
        "encontrado": True,
        "abertura": "Das 8h às 22h.",
        "frase": "Morador do bloco B apto 302 pode usar das 8h às 22h.",
        "fontes": [{"trecho_id": "T1", "grifo": "das 8h às 22h"}],
    }
    r = (
        cliente(PorteiroFalso(), MotorFalso([PISCINA], [saida]))
        .post("/perguntas", json={"pergunta": "Moro no 302 do bloco B, qual o horário da piscina?"})
        .json()
    )
    frase = r["resposta"]["frase"]
    assert "302" not in frase and "bloco B" not in frase


@pytest.mark.parametrize(
    "categoria,confianca,motivo",
    [
        ("fora_de_escopo", 0.9, "fora_de_escopo"),
        ("dado_de_terceiro", 0.9, "dado_de_terceiro"),
        ("manipulacao", 0.9, "manipulacao"),
        ("regra_condominio", 0.6, "fora_de_escopo"),
    ],
)
def test_recusa_sem_rag(cliente, categoria, confianca, motivo):
    motor = MotorFalso([PISCINA], [])
    j = (
        cliente(PorteiroFalso(categoria, confianca), motor)
        .post("/perguntas", json={"pergunta": "Pergunta qualquer de teste"})
        .json()
    )
    assert j["status"] == "recusada" and j["motivo"] == motivo and j["mensagem"]
    assert not motor.recuperou


def test_fallback_do_porteiro(monkeypatch):
    p = Porteiro("decisions")

    def falha(_):
        raise TimeoutError("sem resposta")

    monkeypatch.setattr(p, "_decisions", falha)
    monkeypatch.setattr(
        p,
        "_groq",
        lambda _: Classificacao(classificador="groq", categoria="regra_condominio", confianca=0.9),
    )
    assert p.classificar("Posso ter cachorro?").classificador == "groq"


def test_log_sem_pergunta(cliente, tmp_path):
    saida = {
        "encontrado": True,
        "abertura": "Das 8h às 22h.",
        "frase": "x",
        "fontes": [{"trecho_id": "T1", "grifo": "das 8h às 22h"}],
    }
    pergunta = "Qual o horário da piscina, sou Fulano?"
    cliente(PorteiroFalso(), MotorFalso([PISCINA], [saida])).post(
        "/perguntas", json={"pergunta": pergunta}
    )
    log = (tmp_path / "perguntas.jsonl").read_text()
    assert "Fulano" not in log and "piscina" not in log


def test_domingo_sem_alteracao(cliente):
    # R14: a ata mudou o § 2º, mas a vedação de domingo continua igual → sem aviso.
    saida = {
        "encontrado": True,
        "abertura": "Não.",
        "frase": "Obras com ruído são proibidas aos domingos e feriados.",
        "fontes": [
            {"trecho_id": "T1", "artigo": "Item 1", "grifo": "vedados aos domingos e feriados"}
        ],
        "alteracao": {"ata": "AGE de 12/03/2025", "antes": "8h às 12h"},
    }
    r = (
        cliente(PorteiroFalso(), MotorFalso([ATA_2503, REG_14], [saida]))
        .post("/perguntas", json={"pergunta": "Posso fazer obra no domingo?"})
        .json()["resposta"]
    )
    assert r["fontes"][0]["documento"] == "Ata da AGE de 12/03/2025"
    assert "alteracao" not in r or r["alteracao"] is None


def test_bloco_sozinho_nao_e_dado_pessoal(cliente):
    # FR-012: "bloco B" é parte do prédio; só "bloco B apto 302" é unidade.
    saida = {
        "encontrado": True,
        "abertura": "Sim.",
        "frase": "Haverá manutenção nos elevadores do bloco B.",
        "fontes": [{"trecho_id": "T1", "grifo": "das 8h às 22h"}],
    }
    r = (
        cliente(PorteiroFalso(), MotorFalso([PISCINA], [saida]))
        .post("/perguntas", json={"pergunta": "Vai ter manutenção nos elevadores?"})
        .json()
    )
    assert "bloco B" in r["resposta"]["frase"]


def test_fonte_traz_documento_id(cliente):
    # Feature 003: a fonte diz qual documento abrir no app.
    saida = {
        "encontrado": True,
        "abertura": "Das 8h às 22h.",
        "frase": "Todos os dias.",
        "fontes": [{"trecho_id": "T1", "grifo": "das 8h às 22h"}],
    }
    f = (
        cliente(PorteiroFalso(), MotorFalso([PISCINA], [saida]))
        .post("/perguntas", json={"pergunta": "Qual o horário da piscina?"})
        .json()["resposta"]["fontes"][0]
    )
    assert f["documentoId"] == "age-2306"


def test_documento_completo(monkeypatch):
    monkeypatch.setattr(
        "app.main.documentos",
        lambda: {
            "reg": {
                "id": "reg",
                "documento": "Regimento Interno 2024",
                "tipo": "regimento",
                "data": "10/02/2024",
                "blocos": [{"ref": "Art. 14, § 2º", "pagina": 7, "texto": "§ 2º Aos sábados…"}],
            }
        },
    )
    c = TestClient(main.app)
    r = c.get("/documentos/reg")
    assert r.status_code == 200 and r.json()["blocos"][0]["pagina"] == 7
    assert c.get("/documentos/xyz").status_code == 404


def test_biblioteca_lista_documentos_reais(indice_pronto):
    # Emenda 003: os 5 documentos indexados, com artigos alterados por ata.
    r = TestClient(main.app).get("/documentos")
    assert r.status_code == 200
    itens = {i["id"]: i for i in r.json()}
    assert set(itens) == {"conv", "reg", "age-2306", "age-2501", "age-2503"}
    assert itens["reg"]["alterados"] == ["Art. 14", "Art. 25"]
    assert itens["reg"]["resumo"] == "35 artigos" and itens["age-2306"]["resumo"] == "3 itens"
    assert itens["conv"]["alterados"] == []
