package br.com.sind.data

import br.com.sind.core.model.Alteracao
import br.com.sind.core.model.Artigo
import br.com.sind.core.model.Assunto
import br.com.sind.core.model.Condominio
import br.com.sind.core.model.Documento
import br.com.sind.core.model.DocumentoConsultado
import br.com.sind.core.model.EstadoLeitura
import br.com.sind.core.model.EventoPergunta
import br.com.sind.core.model.Fonte
import br.com.sind.core.model.LocalProcurado
import br.com.sind.core.model.PerguntaPendente
import br.com.sind.core.model.Resposta
import br.com.sind.core.model.ResumoSemana
import br.com.sind.core.model.StatusDocumento
import br.com.sind.core.model.TipoDocumento
import br.com.sind.core.model.VersaoAnterior
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import java.text.Normalizer

/**
 * Backend de mentira: todas as regras, atas e números são FICTÍCIOS.
 * Reproduz o comportamento descrito na especificação (tempos do protótipo)
 * para a interface poder ser desenvolvida antes da API.
 *
 * Convites de teste:
 *  - PALM-7K2Q → morador
 *  - PALM-ADM1 → síndico (mostra a Área do síndico)
 */
class FakeSindRepository : SindRepository {

    private val palmeiras = Condominio(
        id = "palmeiras",
        nome = "Residencial Jardim das Palmeiras",
        ficticio = true,
        blocos = listOf("A", "B", "C"),
    )

    override suspend fun validarConvite(codigo: String): ConviteValidado? {
        delay(450)
        return when (codigo.replace("-", "")) {
            "PALM7K2Q" -> ConviteValidado(palmeiras, isSindico = false)
            "PALMADM1" -> ConviteValidado(palmeiras, isSindico = true)
            else -> null
        }
    }

    // ---------- Documentos ----------

    private val docs = listOf(
        Documento("conv", "Convenção do Condomínio", "Registrada em 15/08/2019 · 62 artigos", TipoDocumento.Convencao, "2019-08-15", StatusDocumento.Vigente),
        Documento("reg", "Regimento Interno 2024", "Aprovado em 10/02/2024 · Arts. 14 e 25 alterados", TipoDocumento.Regimento, "2024-02-10", StatusDocumento.RevogadoEmParte),
        Documento("age-2511", "Ata da AGE de 28/11/2025", "Regras da garagem", TipoDocumento.Ata, "2025-11-28", StatusDocumento.Processando),
        Documento("age-2503", "Ata da AGE de 12/03/2025", "Altera o horário de obras", TipoDocumento.Ata, "2025-03-12", StatusDocumento.Vigente),
        Documento("age-2501", "Ata da AGE de 20/01/2025", "Contas de 2024 e horário do lixo", TipoDocumento.Ata, "2025-01-20", StatusDocumento.Vigente),
        Documento("age-2409", "Ata da AGE de 05/09/2024", "Reforma da fachada", TipoDocumento.Ata, "2024-09-05", StatusDocumento.Vigente),
        Documento("ago-2401", "Ata da AGO de 18/01/2024", "Eleição do síndico", TipoDocumento.Ata, "2024-01-18", StatusDocumento.Vigente),
        Documento("age-2306", "Ata da AGE de 22/06/2023", "Uso da piscina; item 3 substituído", TipoDocumento.Ata, "2023-06-22", StatusDocumento.RevogadoEmParte),
        Documento("ago-2301", "Ata da AGO de 16/01/2023", "Previsão orçamentária de 2023", TipoDocumento.Ata, "2023-01-16", StatusDocumento.Vigente),
    )

    override suspend fun documentos(): List<Documento> {
        delay(200)
        return docs
    }

    // ---------- Perguntas ----------

    override suspend fun assuntos(): List<Assunto> = listOf(
        Assunto("Barulho e obras", listOf(
            "Posso furar parede às 9h de sábado?",
            "Posso fazer obra no domingo?",
            "Posso instalar ar-condicionado na varanda?",
        )),
        Assunto("Áreas comuns", listOf(
            "Com quanto tempo posso cancelar a reserva da churrasqueira?",
            "Qual o horário da piscina?",
        )),
        Assunto("Mudança", listOf(
            "Qual o horário para mudança?",
            "Preciso pagar taxa de mudança?",
        )),
        Assunto("Pets", listOf(
            "Posso ter cachorro no apartamento?",
            "Gato pode andar solto no corredor?",
        )),
        Assunto("Garagem", listOf(
            "Visitante pode usar minha vaga?",
        )),
        Assunto("Lixo", listOf(
            "Qual o horário para descer o lixo?",
            "Onde descarto móveis velhos?",
        )),
    )

    private val fonteObras = Fonte(
        id = "reg-14-2", documento = "Regimento Interno 2024", artigo = "Art. 14, §2º", pagina = 7,
        atualizadoEm = "12/03/2025",
        trecho = "§2º Aos sábados, obras e serviços que produzam ruído são permitidos das 9h às 13h, vedados aos domingos e feriados.",
        grifo = "obras e serviços que produzam ruído são permitidos das 9h às 13h",
    )

    /** Regras do "RAG fictício": grupos de palavras (todas as condições precisam bater). */
    private class Regra(val condicoes: List<List<String>>, val docPrincipal: String, val resposta: Resposta)

    private val regras = listOf(
        Regra(
            listOf(listOf("domingo", "feriado"), listOf("obra", "furar", "reforma", "barulho", "ruido")), "Regimento Interno 2024",
            Resposta(
                abertura = "Não.", frase = "Obras com ruído são proibidas aos domingos e feriados.",
                fontes = listOf(fonteObras.copy(grifo = "vedados aos domingos e feriados")),
            ),
        ),
        Regra(
            listOf(listOf("furar", "furadeira", "obra", "reforma", "barulho", "ruido", "martel")), "Regimento Interno 2024",
            Resposta(
                abertura = "Sim.", frase = "Obras com ruído são permitidas aos sábados das 9h às 13h.",
                fontes = listOf(fonteObras),
                alteracao = Alteracao(ata = "AGE de 12/03/2025", antes = "8h às 12h"),
            ),
        ),
        Regra(
            listOf(listOf("churrasqueira", "salao de festa", "reserva")), "Regimento Interno 2024",
            Resposta(
                abertura = "Até 48 horas antes.", frase = "Depois disso, a taxa de uso não é devolvida.",
                fontes = listOf(Fonte(
                    id = "reg-22-1", documento = "Regimento Interno 2024", artigo = "Art. 22, §1º", pagina = 11,
                    atualizadoEm = "10/02/2024",
                    trecho = "§1º O cancelamento da reserva deverá ser feito com antecedência mínima de 48 (quarenta e oito) horas, sob pena de não devolução da taxa de uso.",
                    grifo = "antecedência mínima de 48 (quarenta e oito) horas",
                )),
            ),
        ),
        Regra(
            listOf(listOf("piscina")), "Ata da AGE de 22/06/2023",
            Resposta(
                abertura = "Das 8h às 22h.", frase = "Menores de 12 anos só com um responsável.",
                fontes = listOf(Fonte(
                    id = "age2306-2", documento = "Ata da AGE de 22/06/2023", artigo = "Item 2", pagina = 2,
                    atualizadoEm = "22/06/2023",
                    trecho = "Item 2. A piscina funcionará diariamente das 8h às 22h, sendo obrigatório o acompanhamento de responsável para menores de 12 anos.",
                    grifo = "das 8h às 22h",
                )),
            ),
        ),
        Regra(
            listOf(listOf("mudanca", "mudar", "caminhao"), listOf("horario", "hora", "quando", "pode", "dia")), "Regimento Interno 2024",
            Resposta(
                abertura = "Em dias úteis, das 8h às 17h.", frase = "Agende na portaria com pelo menos 72 horas de antecedência.",
                fontes = listOf(Fonte(
                    id = "reg-31", documento = "Regimento Interno 2024", artigo = "Art. 31", pagina = 14,
                    atualizadoEm = "10/02/2024",
                    trecho = "Art. 31. As mudanças serão realizadas em dias úteis, das 8h às 17h, mediante agendamento prévio na portaria com antecedência mínima de 72 horas.",
                    grifo = "em dias úteis, das 8h às 17h",
                )),
            ),
        ),
        Regra(
            listOf(listOf("cachorro", "cao", "caes", "animal", "animais", "pet")), "Convenção do Condomínio",
            Resposta(
                abertura = "Sim.", frase = "Nas áreas comuns, o animal precisa estar no colo ou na guia.",
                fontes = listOf(Fonte(
                    id = "conv-9-3", documento = "Convenção do Condomínio", artigo = "Art. 9º, §3º", pagina = 4,
                    atualizadoEm = "15/08/2019",
                    trecho = "§3º É permitida a permanência de animais domésticos nas unidades, desde que, nas áreas comuns, sejam conduzidos no colo ou com guia, e não perturbem o sossego dos demais condôminos.",
                    grifo = "sejam conduzidos no colo ou com guia",
                )),
            ),
        ),
        Regra(
            listOf(listOf("vaga", "garagem", "estacionar"), listOf("visita", "visitante")), "Regimento Interno 2024",
            Resposta(
                abertura = "Não.", frase = "As vagas da garagem são só para moradores.",
                fontes = listOf(Fonte(
                    id = "reg-27", documento = "Regimento Interno 2024", artigo = "Art. 27", pagina = 13,
                    atualizadoEm = "10/02/2024",
                    trecho = "Art. 27. As vagas de garagem são de uso exclusivo dos condôminos e moradores, sendo vedado o estacionamento de veículos de visitantes.",
                    grifo = "vedado o estacionamento de veículos de visitantes",
                )),
            ),
        ),
        Regra(
            listOf(listOf("lixo", "reciclavel", "reciclaveis", "coleta"), listOf("horario", "hora", "quando", "descer")), "Regimento Interno 2024",
            Resposta(
                abertura = "Das 19h às 22h.", frase = "Leve ao abrigo do térreo e separe os recicláveis.",
                fontes = listOf(Fonte(
                    id = "reg-25", documento = "Regimento Interno 2024", artigo = "Art. 25", pagina = 12,
                    atualizadoEm = "20/01/2025",
                    trecho = "Art. 25. O lixo deverá ser depositado no abrigo do térreo das 19h às 22h, com os materiais recicláveis separados.",
                    grifo = "das 19h às 22h",
                )),
                alteracao = Alteracao(ata = "AGE de 20/01/2025", antes = "18h às 21h"),
            ),
        ),
    )

    private val documentosConsultados = listOf(
        "Regimento Interno 2024", "Convenção do Condomínio", "Ata da AGE de 12/03/2025",
        "Ata da AGE de 20/01/2025", "Ata da AGE de 22/06/2023",
    )

    override fun perguntar(texto: String): Flow<EventoPergunta> = flow {
        val q = normalizar(texto)
        val regra = regras.firstOrNull { r -> r.condicoes.all { grupo -> grupo.any { q.contains(it) } } }

        // "Retriever": o documento mais relevante primeiro; lemos os 3 mais relevantes.
        val ordem = (listOfNotNull(regra?.docPrincipal) + documentosConsultados).distinct().take(3)
        val estados = ordem.map { DocumentoConsultado(it, EstadoLeitura.NaFila) }.toMutableList()
        emit(EventoPergunta.Consultando(estados.toList()))
        for (i in estados.indices) {
            estados[i] = estados[i].copy(estado = EstadoLeitura.Lendo)
            emit(EventoPergunta.Consultando(estados.toList()))
            delay(650)
            estados[i] = estados[i].copy(estado = EstadoLeitura.Lido)
            emit(EventoPergunta.Consultando(estados.toList()))
        }
        delay(250)

        if (regra != null) {
            emit(EventoPergunta.Respondida(regra.resposta))
        } else {
            emit(
                EventoPergunta.SemResposta(
                    listOf(
                        LocalProcurado("Regimento Interno 2024", "48 artigos"),
                        LocalProcurado("Convenção do Condomínio", "62 artigos"),
                        LocalProcurado("6 atas de assembleia", "2023 a 2025"),
                    ),
                ),
            )
        }
    }

    override suspend fun registrarFeedback(pergunta: String, ajudou: Boolean) {
        delay(150)
        if (!ajudou) adicionarPendente(pergunta)
    }

    override suspend fun enviarAoSindico(pergunta: String) {
        delay(500)
        adicionarPendente(pergunta)
    }

    // ---------- Visualizador ----------

    override suspend fun artigo(fonteId: String): Artigo? {
        delay(200)
        val fonte = regras.flatMap { it.resposta.fontes }.firstOrNull { it.id == fonteId } ?: return null
        return when (fonteId) {
            "reg-14-2" -> Artigo(
                fonteId = fonteId, documento = fonte.documento, pagina = fonte.pagina,
                titulo = "Art. 14. Das obras e reformas",
                contexto = listOf("§1º As obras devem ser comunicadas à administração com no mínimo 48 horas de antecedência."),
                citado = fonte.trecho, grifo = fonte.grifo,
                rodapeArtigo = fonte.artigo, atualizadoEm = fonte.atualizadoEm,
                versaoAnterior = VersaoAnterior(
                    texto = "§2º Aos sábados, obras e serviços que produzam ruído são permitidos das 8h às 12h, vedados aos domingos e feriados.",
                    nota = "Texto de 10/02/2024, alterado pela AGE de 12/03/2025.",
                ),
            )
            "reg-25" -> Artigo(
                fonteId = fonteId, documento = fonte.documento, pagina = fonte.pagina,
                titulo = "Art. 25. Do lixo",
                contexto = emptyList(),
                citado = fonte.trecho, grifo = fonte.grifo,
                rodapeArtigo = fonte.artigo, atualizadoEm = fonte.atualizadoEm,
                versaoAnterior = VersaoAnterior(
                    texto = "Art. 25. O lixo deverá ser depositado no abrigo do térreo das 18h às 21h.",
                    nota = "Texto de 10/02/2024, alterado pela AGE de 20/01/2025.",
                ),
            )
            else -> Artigo(
                fonteId = fonteId, documento = fonte.documento, pagina = fonte.pagina,
                titulo = fonte.artigo, contexto = emptyList(),
                citado = fonte.trecho, grifo = fonte.grifo,
                rodapeArtigo = fonte.artigo, atualizadoEm = fonte.atualizadoEm,
                versaoAnterior = null,
            )
        }
    }

    // ---------- Síndico ----------

    private val _pendentes = MutableStateFlow(
        listOf(
            PerguntaPendente("p1", "Posso instalar ar-condicionado na varanda?", 3, "há 2 dias"),
            PerguntaPendente("p2", "Gato pode andar solto no corredor?", 1, "ontem"),
            PerguntaPendente("p3", "Onde descarto móveis velhos?", 2, "hoje"),
            PerguntaPendente("p4", "Preciso pagar taxa de mudança?", 1, "hoje"),
        ),
    )
    override val pendentes: StateFlow<List<PerguntaPendente>> = _pendentes

    private fun adicionarPendente(pergunta: String) {
        val chave = normalizar(pergunta)
        _pendentes.update { lista ->
            val existente = lista.firstOrNull { normalizar(it.texto) == chave }
            if (existente != null) {
                lista.map { if (it == existente) it.copy(moradores = it.moradores + 1, quando = "agora") else it }
            } else {
                listOf(PerguntaPendente("p${System.nanoTime()}", pergunta.trim(), 1, "agora")) + lista
            }
        }
    }

    override suspend fun responder(pendenteId: String, resposta: String) {
        delay(400)
        _pendentes.update { lista -> lista.filterNot { it.id == pendenteId } }
    }

    override suspend fun resumoSemana(): ResumoSemana = ResumoSemana(
        perguntas = 128, comFonte = 117, semResposta = 11,
        assuntos = listOf(
            "Barulho e obras" to 0.82f, "Áreas comuns" to 0.64f, "Pets" to 0.41f,
            "Garagem" to 0.33f, "Mudança" to 0.22f, "Lixo" to 0.18f,
        ),
    )

    override fun enviarDocumento(nome: String, paginas: Int): Flow<EtapaEnvio> = flow {
        emit(EtapaEnvio.Lendo)
        delay(1100)
        emit(EtapaEnvio.Dividindo)
        delay(1200)
        emit(EtapaEnvio.Indexado)
    }

    private fun normalizar(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace("\\p{Mn}+".toRegex(), "")
}
