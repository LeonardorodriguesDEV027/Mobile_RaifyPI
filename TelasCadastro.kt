package com.example.tcc_raify

import androidx.annotation.StringRes

// Definição de cada tela de cadastro: coleção do Firestore e campos.
// Títulos e rótulos vêm do strings.xml; chaves, opções e formatos seguem o site (Web_RaifyPI), para os dois lados
// lerem e gravarem os mesmos documentos.

enum class TipoCampo { TEXTO, TEXTO_LONGO, NUMERO, DATA, HORA, OPCOES, TELEFONE, EMAIL }

data class Campo(
    val chave: String,
    @StringRes val rotulo: Int,
    val tipo: TipoCampo = TipoCampo.TEXTO,
    val opcoes: List<String> = emptyList(),
    val obrigatorio: Boolean = false,
    val padraoHoje: Boolean = false
)

// extras: campos fixos gravados junto (ex.: autor da mensagem de suporte)
data class Tela(
    @StringRes val titulo: Int,
    val colecao: String,
    val campos: List<Campo>,
    val extras: Map<String, Any> = emptyMap()
)

object TelasCadastro {

    private val T = TipoCampo.TEXTO
    private val LONGO = TipoCampo.TEXTO_LONGO
    private val NUM = TipoCampo.NUMERO
    private val DATA = TipoCampo.DATA
    private val HORA = TipoCampo.HORA
    private val OP = TipoCampo.OPCOES

    private val STATUS_TRANSICAO = listOf("Iniciada", "Em andamento", "Em transição", "Concluída")

    val TODAS: Map<String, Tela> = mapOf(
        // ----- Produtor -----
        "propriedade" to Tela(R.string.cadastro_tela_propriedades, "propriedades", listOf(
            Campo("nome", R.string.cadastro_campo_nome_da_propriedade, obrigatorio = true),
            Campo("areaTotal", R.string.cadastro_campo_tamanho_total_ha, NUM),
            Campo("areaProducao", R.string.cadastro_campo_area_de_producao_ha, NUM),
            Campo("municipio", R.string.cadastro_campo_municipio),
            Campo("uf", R.string.cadastro_campo_uf),
            Campo("anoInicio", R.string.cadastro_campo_ano_de_inicio_das_atividades, NUM)
        )),
        "insumos" to Tela(R.string.cadastro_tela_insumos, "insumos", listOf(
            Campo("nome", R.string.cadastro_campo_insumo, obrigatorio = true),
            Campo("tipo", R.string.cadastro_campo_tipo, OP, listOf("Orgânico", "Biológico", "Químico", "Semente/Muda", "Outro")),
            Campo("unidade", R.string.cadastro_campo_unidade),
            Campo("estoque", R.string.cadastro_campo_estoque_atual, NUM),
            Campo("estoqueMinimo", R.string.cadastro_campo_estoque_minimo, NUM),
            Campo("fornecedor", R.string.cadastro_campo_fornecedor),
            Campo("validade", R.string.cadastro_campo_validade, DATA),
            Campo("observacoes", R.string.cadastro_campo_observacoes, LONGO)
        )),
        "calendario" to Tela(R.string.cadastro_tela_calendario, "calendario", listOf(
            Campo("titulo", R.string.cadastro_campo_atividade, obrigatorio = true),
            Campo("propriedade", R.string.cadastro_campo_propriedade),
            Campo("data", R.string.cadastro_campo_data, DATA, obrigatorio = true, padraoHoje = true),
            Campo("hora", R.string.cadastro_campo_hora, HORA),
            Campo("descricao", R.string.cadastro_campo_descricao, LONGO)
        ), extras = mapOf("status" to "Pendente")),
        "solo" to Tela(R.string.cadastro_tela_analises_de_solo, "analises_solo", listOf(
            Campo("empresa", R.string.cadastro_campo_empresa_responsavel),
            Campo("data", R.string.cadastro_campo_data, DATA, obrigatorio = true, padraoHoje = true),
            Campo("local", R.string.cadastro_campo_local_da_amostra, obrigatorio = true),
            Campo("qualidade", R.string.cadastro_campo_indice_de_qualidade, NUM),
            Campo("ph", R.string.cadastro_campo_ph, NUM),
            Campo("mo", R.string.cadastro_campo_materia_organica, NUM),
            Campo("n", R.string.cadastro_campo_nitrogenio, NUM),
            Campo("p", R.string.cadastro_campo_fosforo, NUM),
            Campo("k", R.string.cadastro_campo_potassio, NUM)
        )),
        "certificacao" to Tela(R.string.cadastro_tela_certificacao, "certificacao", listOf(
            Campo("certificadora", R.string.cadastro_campo_certificadora, obrigatorio = true),
            Campo("etapa", R.string.cadastro_campo_etapa_atual),
            Campo("status", R.string.cadastro_campo_status, OP, listOf("Não iniciada", "Em andamento", "Certificada")),
            Campo("dataPrevista", R.string.cadastro_campo_data_prevista, DATA),
            Campo("observacoes", R.string.cadastro_campo_observacoes, LONGO)
        )),
        "financeiro" to Tela(R.string.cadastro_tela_financeiro, "financeiro", listOf(
            Campo("descricao", R.string.cadastro_campo_descricao, obrigatorio = true),
            Campo("tipo", R.string.cadastro_campo_tipo, OP, listOf("Receita", "Despesa"), obrigatorio = true),
            Campo("categoria", R.string.cadastro_campo_categoria, OP,
                listOf("Insumos", "Equipamentos", "Mão de obra", "Transporte", "Vendas", "Serviços", "Outros")),
            Campo("valor", R.string.cadastro_campo_valor_r, NUM, obrigatorio = true),
            Campo("data", R.string.cadastro_campo_data, DATA, obrigatorio = true, padraoHoje = true)
        )),
        "safra" to Tela(R.string.cadastro_tela_safras, "safras", listOf(
            Campo("nome", R.string.cadastro_campo_safra, obrigatorio = true),
            Campo("propriedade", R.string.cadastro_campo_propriedade),
            Campo("cultura", R.string.cadastro_campo_cultura),
            Campo("inicio", R.string.cadastro_campo_inicio, DATA),
            Campo("fim", R.string.cadastro_campo_previsao_de_termino, DATA),
            Campo("areaHa", R.string.cadastro_campo_area_ha, NUM),
            Campo("producaoPrevista", R.string.cadastro_campo_producao_prevista),
            Campo("status", R.string.cadastro_campo_status, OP, listOf("Planejada", "Em andamento", "Concluída")),
            Campo("observacoes", R.string.cadastro_campo_observacoes, LONGO)
        )),
        "documentos" to Tela(R.string.cadastro_tela_documentos, "documentos", listOf(
            Campo("nome", R.string.cadastro_campo_nome_do_documento, obrigatorio = true),
            Campo("categoria", R.string.cadastro_campo_categoria, OP, listOf("Análise", "Plano", "Visita", "Receituário", "Certificação", "Foto/Evidência", "Outro")),
            Campo("status", R.string.cadastro_campo_status, OP, listOf("Válido", "Pendente"), obrigatorio = true),
            Campo("data", R.string.cadastro_campo_data, DATA, padraoHoje = true)
        )),
        "areas" to Tela(R.string.cadastro_tela_areas_talhoes, "areas", listOf(
            Campo("nome", R.string.cadastro_campo_nome_talhao, obrigatorio = true),
            Campo("cultura", R.string.cadastro_campo_cultura),
            Campo("areaHa", R.string.cadastro_campo_area_ha, NUM),
            Campo("progresso", R.string.cadastro_campo_de_transicao, NUM)
        )),
        "diagnosticos" to Tela(R.string.cadastro_tela_diagnostico, "diagnosticos", listOf(
            Campo("areaNome", R.string.cadastro_campo_area_talhao, obrigatorio = true),
            Campo("cultura", R.string.cadastro_campo_cultura),
            Campo("aplicacoesCiclo", R.string.cadastro_campo_aplicacoes_por_ciclo, NUM),
            Campo("dependencia", R.string.cadastro_campo_dependencia_quimica, OP, listOf("Alta", "Média", "Baixa")),
            Campo("alvos", R.string.cadastro_campo_principais_alvos),
            Campo("acompanhamento", R.string.cadastro_campo_acompanhamento_tecnico, OP,
                listOf("Semanal", "Quinzenal", "Mensal", "Sem acompanhamento")),
            Campo("observacoes", R.string.cadastro_campo_observacoes, LONGO)
        )),
        "planos_transicao" to Tela(R.string.cadastro_tela_plano_de_transicao, "planos_transicao", listOf(
            Campo("propriedade", R.string.cadastro_campo_propriedade),
            Campo("cultura", R.string.cadastro_campo_cultura),
            Campo("situacaoReferencia", R.string.cadastro_campo_situacao_de_referencia),
            Campo("metaAtual", R.string.cadastro_campo_meta_de_reducao_mudanca),
            Campo("metaPercentual", R.string.cadastro_campo_meta_percentual, NUM),
            Campo("prazo", R.string.cadastro_campo_prazo, DATA),
            Campo("acao", R.string.cadastro_campo_acao_principal, obrigatorio = true),
            Campo("responsavel", R.string.cadastro_campo_responsavel),
            Campo("status", R.string.cadastro_campo_status, OP, listOf("Planejado", "Em andamento", "Concluído"), obrigatorio = true),
            Campo("observacoes", R.string.cadastro_campo_observacoes, LONGO)
        )),
        "aplicacoes_manejo" to Tela(R.string.cadastro_tela_aplicacoes_de_manejo, "aplicacoes_manejo", listOf(
            Campo("data", R.string.cadastro_campo_data, DATA, obrigatorio = true, padraoHoje = true),
            Campo("propriedade", R.string.cadastro_campo_propriedade),
            Campo("areaNome", R.string.cadastro_campo_area_talhao),
            Campo("safra", R.string.cadastro_campo_safra),
            Campo("cultura", R.string.cadastro_campo_cultura),
            Campo("tipo", R.string.cadastro_campo_tipo, OP, listOf("Agrotóxico", "Biológico", "Controle manual", "Controle cultural",
                "Manejo integrado", "Adubação", "Outro"), obrigatorio = true),
            Campo("produto", R.string.cadastro_campo_produto_pratica, obrigatorio = true),
            Campo("quantidade", R.string.cadastro_campo_quantidade, NUM),
            Campo("unidade", R.string.cadastro_campo_unidade, OP, listOf("kg", "g", "L", "mL", "ha", "dose por planta", "saco",
                "litro por 100 L", "sem medida")),
            Campo("motivo", R.string.cadastro_campo_motivo),
            Campo("responsavel", R.string.cadastro_campo_responsavel),
            Campo("evidencia", R.string.cadastro_campo_evidencia_referencia_do_documento),
            Campo("observacoes", R.string.cadastro_campo_observacoes, LONGO)
        )),
        "manejos_alternativos" to Tela(R.string.cadastro_tela_manejos_alternativos, "manejos_alternativos", listOf(
            Campo("areaNome", R.string.cadastro_campo_area_talhao),
            Campo("pratica", R.string.cadastro_campo_pratica, obrigatorio = true),
            Campo("categoria", R.string.cadastro_campo_categoria, OP, listOf("Monitoramento", "Controle biológico", "Controle físico",
                "Manejo cultural", "Nutrição e solo", "MIP / MID")),
            Campo("status", R.string.cadastro_campo_status, OP, listOf("Planejado", "Em avaliação", "Em uso")),
            Campo("dataInicio", R.string.cadastro_campo_inicio, DATA),
            Campo("resultado", R.string.cadastro_campo_resultado_observado, LONGO)
        )),
        "monitoramentos" to Tela(R.string.cadastro_tela_monitoramento, "monitoramentos", listOf(
            Campo("data", R.string.cadastro_campo_data, DATA, obrigatorio = true, padraoHoje = true),
            Campo("areaNome", R.string.cadastro_campo_area_talhao),
            Campo("ocorrencia", R.string.cadastro_campo_praga_doenca_ocorrencia, obrigatorio = true),
            Campo("nivel", R.string.cadastro_campo_nivel, OP, listOf("Baixo", "Moderado", "Alto")),
            Campo("conduta", R.string.cadastro_campo_conduta),
            Campo("observacoes", R.string.cadastro_campo_observacoes, LONGO)
        )),
        "acompanhamentos_tecnicos" to Tela(R.string.cadastro_tela_acompanhamento_tecnico, "acompanhamentos_tecnicos", listOf(
            Campo("data", R.string.cadastro_campo_data, DATA, obrigatorio = true, padraoHoje = true),
            Campo("areaNome", R.string.cadastro_campo_area_talhao),
            Campo("tecnico", R.string.cadastro_campo_agronomo_tecnico, obrigatorio = true),
            Campo("tipo", R.string.cadastro_campo_tipo, OP, listOf("Visita", "Orientação", "Revisão do plano")),
            Campo("orientacao", R.string.cadastro_campo_orientacao_tecnica, LONGO),
            Campo("proximaVisita", R.string.cadastro_campo_proxima_visita, DATA)
        )),
        "funcionarios" to Tela(R.string.cadastro_tela_funcionarios, "funcionarios", listOf(
            Campo("nome", R.string.cadastro_campo_nome_completo, obrigatorio = true),
            Campo("funcao", R.string.cadastro_campo_funcao),
            Campo("telefone", R.string.cadastro_campo_telefone, TipoCampo.TELEFONE),
            Campo("email", R.string.cadastro_campo_e_mail, TipoCampo.EMAIL),
            Campo("dataAdmissao", R.string.cadastro_campo_admissao, DATA),
            Campo("status", R.string.cadastro_campo_status, OP, listOf("Ativo", "Inativo", "Temporário")),
            Campo("observacoes", R.string.cadastro_campo_observacoes, LONGO)
        )),
        "suporte" to Tela(R.string.cadastro_tela_suporte, "suporte_mensagens", listOf(
            Campo("texto", R.string.cadastro_campo_mensagem, LONGO, obrigatorio = true)
        ), extras = mapOf("autor" to "usuario", "canal" to "admin")),

        // ----- Agrônomo -----
        "agro_propriedades" to Tela(R.string.cadastro_tela_propriedades_atendidas, "agro_propriedades", listOf(
            Campo("nome", R.string.cadastro_campo_nome_da_propriedade, obrigatorio = true),
            Campo("produtor", R.string.cadastro_campo_produtor_responsavel),
            Campo("area", R.string.cadastro_campo_area_ha, NUM),
            Campo("produtores", R.string.cadastro_campo_no_de_produtores, NUM),
            Campo("municipio", R.string.cadastro_campo_municipio),
            Campo("uf", R.string.cadastro_campo_uf),
            Campo("transicao", R.string.cadastro_campo_progresso_da_transicao, NUM),
            Campo("status", R.string.cadastro_campo_status, OP, STATUS_TRANSICAO),
            Campo("cultivos", R.string.cadastro_campo_principais_cultivos)
        )),
        "agro_produtores" to Tela(R.string.cadastro_tela_produtores, "agro_produtores", listOf(
            Campo("nome", R.string.cadastro_campo_nome, obrigatorio = true),
            Campo("propriedade", R.string.cadastro_campo_propriedade),
            Campo("area", R.string.cadastro_campo_area_ha, NUM),
            Campo("status", R.string.cadastro_campo_status, OP, STATUS_TRANSICAO),
            Campo("email", R.string.cadastro_campo_e_mail, TipoCampo.EMAIL),
            Campo("telefone", R.string.cadastro_campo_telefone, TipoCampo.TELEFONE),
            Campo("observacoes", R.string.cadastro_campo_observacoes, LONGO)
        )),
        "agro_diagnosticos" to Tela(R.string.cadastro_tela_diagnosticos_tecnicos, "agro_diagnosticos", listOf(
            Campo("propriedade", R.string.cadastro_campo_propriedade, obrigatorio = true),
            Campo("data", R.string.cadastro_campo_data_da_analise, DATA, obrigatorio = true, padraoHoje = true),
            Campo("dependencia", R.string.cadastro_campo_nivel_de_dependencia_quimica, NUM),
            Campo("status", R.string.cadastro_campo_status, OP, listOf("Pendente", "Em andamento", "Em transição", "Concluído")),
            Campo("cultivos", R.string.cadastro_campo_principais_cultivos),
            Campo("recomendacoes", R.string.cadastro_campo_recomendacoes, LONGO)
        )),
        "agro_atividades" to Tela(R.string.cadastro_tela_atividades, "agro_atividades", listOf(
            Campo("data", R.string.cadastro_campo_data, DATA, obrigatorio = true, padraoHoje = true),
            Campo("hora", R.string.cadastro_campo_hora, HORA),
            Campo("atividade", R.string.cadastro_campo_atividade, obrigatorio = true),
            Campo("propriedade", R.string.cadastro_campo_propriedade),
            Campo("responsavel", R.string.cadastro_campo_responsavel),
            Campo("status", R.string.cadastro_campo_status, OP, listOf("Pendente", "Em andamento", "Concluída")),
            Campo("observacoes", R.string.cadastro_campo_observacoes, LONGO)
        )),
        "agro_equipamentos" to Tela(R.string.cadastro_tela_equipamentos, "agro_equipamentos", listOf(
            Campo("nome", R.string.cadastro_campo_equipamento, obrigatorio = true),
            Campo("tipo", R.string.cadastro_campo_tipo, OP, listOf("Trator", "Pulverizador", "Semeadeira", "Carreta", "Grade",
                "Colheitadeira", "Outro")),
            Campo("status", R.string.cadastro_campo_status, OP, listOf("Em uso", "Em manutenção", "Inativo")),
            Campo("ultimaManutencao", R.string.cadastro_campo_ultima_manutencao, DATA),
            Campo("modelo", R.string.cadastro_campo_modelo),
            Campo("ano", R.string.cadastro_campo_ano, NUM),
            Campo("horas", R.string.cadastro_campo_horas_de_uso, NUM),
            Campo("capacidade", R.string.cadastro_campo_capacidade)
        )),
        "agro_laudos" to Tela(R.string.cadastro_tela_laudos, "agro_laudos", listOf(
            Campo("propriedade", R.string.cadastro_campo_propriedade, obrigatorio = true),
            Campo("categoria", R.string.cadastro_campo_categoria, OP, listOf("Solo", "Água", "Produtos"), obrigatorio = true),
            Campo("tipo", R.string.cadastro_campo_tipo_de_analise),
            Campo("laboratorio", R.string.cadastro_campo_laboratorio),
            Campo("data", R.string.cadastro_campo_data_da_analise, DATA, padraoHoje = true),
            Campo("resultado", R.string.cadastro_campo_resultado, OP, listOf("Aguardando", "Dentro do padrão", "Fora do padrão")),
            Campo("observacoes", R.string.cadastro_campo_observacoes_parametros, LONGO)
        ))
    )
}
