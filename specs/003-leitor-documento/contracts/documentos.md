# Contrato: documento completo

Fonte única: `specs/001-perguntas-rag/contracts/perguntas.openapi.yaml` (`GET /documentos/{id}` e
`Fonte.documentoId`). Resumo:

- `GET /documentos/{id}` com `id` ∈ {conv, reg, age-2306, age-2501, age-2503} →
  `{"id", "documento", "tipo", "data" (DD/MM/AAAA), "blocos": [{"ref", "pagina", "texto"}]}`;
  404 `{"erro": "nao_encontrado"}` para id desconhecido; 503 se o índice não foi gerado.
- `Fonte.documentoId` (string): id do documento da fonte; o app usa para abrir o documento.

## App

| Situação | Tela |
|---|---|
| fonte com `documentoId` | `DocumentReaderScreen` rolada até o primeiro bloco cujo `ref` = `artigo` ou cujo artigo-pai = artigo-pai da fonte |
| fonte sem `documentoId` | `SourceViewerScreen` (atual) |
| erro HTTP/rede | "Não consegui abrir o documento." + "Tentar de novo" |
