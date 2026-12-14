"""Ingestão (roda uma vez, ou quando um PDF mudar): PDFs → trechos com metadados → FAISS.

Igual ao Colab da aula: PyPDFLoader → RecursiveCharacterTextSplitter(1000, 200) →
HuggingFaceEmbeddings(mxbai-embed-large-v1) → FAISS.save_local.

Uso (em backend/):  uv run python ingest.py
"""

import json
import shutil
import time

from langchain_community.document_loaders import PyPDFLoader
from langchain_community.vectorstores import FAISS
from langchain_core.documents import Document
from langchain_text_splitters import RecursiveCharacterTextSplitter

from app import config
from app.documentos import CATALOGO
from app.indice import artigo_pai, blocos_por_artigo, embeddings, limpar_pagina, segmentar


def main() -> None:
    inicio = time.time()
    splitter = RecursiveCharacterTextSplitter(
        chunk_size=config.CHUNK_SIZE,
        chunk_overlap=config.CHUNK_OVERLAP,
        separators=config.SEPARADORES,
        keep_separator="start",
    )

    trechos: list[Document] = []
    contagens: dict[str, dict] = {}
    documentos: dict[str, dict] = {}  # feature 003: texto completo por documento
    for info in CATALOGO:
        paginas = PyPDFLoader(str(config.DADOS / info.arquivo)).load()
        artigo_atual: str | None = None
        refs_doc: set[str] = set()
        blocos_doc: list[dict] = []
        n_trechos = 0
        for pagina in paginas:
            texto = limpar_pagina(pagina.page_content)
            if not texto:
                continue
            base = {
                "doc_id": info.id,
                "documento": info.documento,
                "tipo": info.tipo,
                "data": info.data,
                "pagina": int(pagina.metadata.get("page", 0)) + 1,
                "arquivo": info.arquivo,
            }
            # Ajuste registrado no research R12: antes do splitter, a página é dividida em
            # blocos de um artigo (com seus parágrafos) ou um item de ata. Com 1 trecho por
            # página, artigos vizinhos diluíam o embedding (lixo: 7/8 → 8/8 com blocos).
            for bloco in blocos_por_artigo(texto, info.tipo, artigo_atual):
                for parte in splitter.split_text(bloco):
                    segmentos = segmentar(parte, info.tipo, artigo_atual)
                    refs = [s["ref"] for s in segmentos]
                    blocos_doc.extend(
                        {"ref": s["ref"], "pagina": base["pagina"], "texto": s["texto"]}
                        for s in segmentos
                    )
                    for r in refs:
                        if r.startswith("Art."):
                            artigo_atual = artigo_pai(r)
                        if r.startswith(("Art.", "Item")):
                            refs_doc.add(artigo_pai(r))
                    # R16: o texto indexado começa com documento, tipo, data e artigo/item.
                    chave = (
                        artigo_pai(refs[0])
                        if refs and refs[0].startswith("Art.")
                        else (refs[0] if refs else "")
                    )
                    cabecalho = f"{info.documento} ({info.tipo}, {info.data_br}) · {chave}"
                    trechos.append(
                        Document(
                            page_content=f"{cabecalho}\n{parte}",
                            metadata={
                                **base,
                                "ordem": len(trechos),
                                "ref": refs[0] if refs else "",
                                "refs": refs,
                                "segmentos": segmentos,
                            },
                        )
                    )
                    n_trechos += 1
        documentos[info.id] = {
            "id": info.id,
            "documento": info.documento,
            "tipo": info.tipo,
            "data": info.data_br,
            "blocos": blocos_doc,
        }
        contagens[info.id] = {
            "documento": info.documento,
            "tipo": info.tipo,
            "data": info.data,
            "paginas": len(paginas),
            "trechos": n_trechos,
            "artigos": len([r for r in refs_doc if r.startswith("Art.")]),
            "itens": len([r for r in refs_doc if r.startswith("Item")]),
        }
        print(
            f"{info.documento:28} {len(paginas):>2} pág.  {n_trechos:>3} trechos  "
            f"{contagens[info.id]['artigos'] or contagens[info.id]['itens']:>3} "
            f"{'itens' if info.tipo == 'ata' else 'artigos'}"
        )

    sem_campos = [
        t.metadata["ordem"]
        for t in trechos
        if not all(t.metadata.get(c) for c in ("documento", "ref", "pagina", "data"))
    ]
    if sem_campos:
        raise SystemExit(f"Trechos sem documento/ref/pagina/data: {sem_campos}")

    print(f"Gerando embeddings de {len(trechos)} trechos com {config.EMBEDDINGS_MODELO}...")
    indice = FAISS.from_documents(trechos, embeddings())
    if config.INDICE.exists():
        shutil.rmtree(config.INDICE)
    indice.save_local(str(config.INDICE))
    config.DOCUMENTOS_JSON.write_text(
        json.dumps(documentos, ensure_ascii=False, indent=1), encoding="utf-8"
    )
    config.CATALOGO_JSON.write_text(
        json.dumps(contagens, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    print(
        f"Índice salvo em {config.INDICE} ({len(trechos)} trechos) em {time.time() - inicio:.0f} s"
    )


if __name__ == "__main__":
    main()
