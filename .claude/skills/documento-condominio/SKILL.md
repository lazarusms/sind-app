---
name: documento-condominio
description: Use ao criar ou revisar documentos fictícios do condomínio (convenção, regimento interno, atas de assembleia) que alimentam o RAG do Sind, e ao gerar os PDFs deles em backend/dados/. Define o formato obrigatório para o splitter, a regra de que tudo é fictício, o script de geração dos PDFs e o checklist de revisão.
---

# Documento do condomínio (fonte do RAG)

Os PDFs em `backend/dados/` são lidos pelo `PyPDFLoader` e cortados pelo
`RecursiveCharacterTextSplitter` (chunk 1000, overlap 200). O formato abaixo existe para que cada
chunk contenha um artigo inteiro e o metadado de página leve à citação certa (Princípio I da
constituição).

## Onde ficam os arquivos

- Texto-fonte: `backend/dados/fontes/<nome>.md` (é o que se edita e revisa).
- PDF gerado: `backend/dados/<nome>.pdf` (mesmo nome-base; nunca editar o PDF à mão).
- Gerador: `backend/dados/gerar_pdfs.py`.

## Formato obrigatório

1. **Cabeçalho** nas primeiras linhas: `# <Nome do documento>` e uma linha com a data
   (`Data: DD/MM/AAAA`, aprovação, registro ou realização da assembleia). O nome é o mesmo que o
   app mostra (ex.: "Regimento Interno 2024", "Ata da AGE de 12/03/2025").
2. **Artigos** começam em linha própria com `Art. N.` (1 a 9 podem usar `Art. Nº`), seguidos do
   caput na mesma linha. Ex.: `Art. 14. Das obras e reformas. ...`
3. **Parágrafos** em linha própria com `§ 1º`, `§ 2º`... (ou `Parágrafo único.`).
4. **Atas**: cada deliberação em linha própria com `Item N.`.
5. **Capítulos** opcionais com `## CAPÍTULO III — DAS OBRAS` (viram títulos no PDF).
6. **Artigos curtos**: até ~800 caracteres somando caput e parágrafos, para caber num chunk de
   1000 com folga para o overlap. Regra grande → divida em mais artigos.
7. **Quebra de página** explícita com uma linha `<!-- pagina -->`. Use para que o artigo caia na
   página que o app cita (ex.: Art. 14 na p. 7 do regimento). Nunca quebre no meio de um artigo.
8. Uma linha em branco separa blocos. Nada de tabelas, imagens ou colunas: o texto precisa sair
   linear na extração.

## Tudo é fictício

- Condomínio: **Residencial Jardim das Palmeiras** (blocos A, B e C), endereço inventado.
- Pessoas (síndico, secretário, administradora) com nomes inventados; nada de CPF, telefone,
  e-mail ou unidade associada a nome.
- Regras **nunca** citam moradores, unidades devedoras ou infratores. Assuntos financeiros são
  genéricos (aprovação de contas, taxa, fundo de reserva) — Princípio III da constituição.

## Gerar os PDFs

```bash
cd backend/dados
uv run --with reportlab python gerar_pdfs.py          # todos os fontes/*.md
uv run --with reportlab python gerar_pdfs.py regimento-2024   # só um
```

O script gera PDF com **texto selecionável** (fonte embutida, sem imagem), rodapé com nome do
documento e número da página. Depois verifique a extração:

```bash
uv run --with pypdf python -c "from pypdf import PdfReader; r=PdfReader('regimento-2024.pdf'); print(len(r.pages)); print(r.pages[6].extract_text()[:500])"
```

## Checklist de revisão

- [ ] Cabeçalho com nome e data; datas coerentes entre si (ata posterior ao documento que altera;
      regimento posterior à convenção).
- [ ] Todo artigo começa em linha própria com `Art. N.`; parágrafos com `§`; itens de ata com
      `Item N.`.
- [ ] Nenhum artigo passa de ~800 caracteres.
- [ ] Ata que altera regra cita o **documento, artigo e parágrafo** alterados, o **valor anterior**
      e o **novo texto completo**, e diz a partir de quando vale.
- [ ] O documento alterado mantém o texto original (a precedência é resolvida pela data, não
      editando o regimento).
- [ ] Os valores batem com o que o app e os testes esperam (ver
      `app-android/app/src/main/java/br/com/sind/data/FakeSindRepository.kt`): artigo, página e
      horário.
- [ ] Nenhum nome de morador, unidade ou dado pessoal; nomes de cargos são inventados.
- [ ] PDF regenerado e texto extraível com pypdf; artigo citado aparece na página esperada.
