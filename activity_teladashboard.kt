package com.example.tcc_raify

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.gms.tasks.Tasks
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.navigation.NavigationView
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import java.util.Calendar
import java.util.Locale

class activity_teladashboard : AppCompatActivity() {

    private lateinit var uid: String

    private lateinit var drawer: DrawerLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Sem usuário logado não há o que mostrar, então volta para a tela inicial
        uid = Repositorio.usuarioAtual(this) ?: run {
            Sessao.sair(this)
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_teladashboard)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.dashboard)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        drawer = findViewById(R.id.dashboard)

        // Nome do usuário salvo no login
        Sessao.nome(this)?.let {
            findViewById<TextView>(R.id.tvNome_usuario).text = getString(R.string.dash_nome_usuario, it)
            findViewById<NavigationView>(R.id.nav_view).getHeaderView(0)
                .findViewById<TextView>(R.id.tv_navNomeUsuario).text = it
        }

        configurarMenu()
        configurarAtalhos()
        configurarProximosPassos()
    }

    // Recarrega sempre que volta para o dashboard (ex.: depois de cadastrar algo)
    override fun onResume() {
        super.onResume()
        carregarDocumentos()
        carregarGraficoInsumos()
        carregarProgressoTransicao()
    }

    // Progresso = metas do plano de transição com status "Concluído" (igual ao site)
    private fun carregarProgressoTransicao() {
        Repositorio.listar(this, "planos_transicao", uid, erro = {},
            ok = { planos ->
                val concluidos = planos.count { it.getString("status") == "Concluído" }
                val percentual = if (planos.isEmpty()) 0 else concluidos * 100 / planos.size
                findViewById<CircularProgressIndicator>(R.id.progresso_trasicao).setProgressCompat(percentual, true)
                findViewById<TextView>(R.id.tvPorcentagem_progresso).text =
                    getString(R.string.dash_progresso_percentual, percentual)
                findViewById<TextView>(R.id.tvTempo_estimado).text =
                    if (planos.isEmpty()) getString(R.string.dash_sem_plano)
                    else getString(R.string.dash_metas_concluidas, concluidos, planos.size)
                findViewById<TextView>(R.id.tvSubtituloTransicao).setText(
                    if (planos.isEmpty()) R.string.dash_sem_plano_subtitulo else R.string.dash_metas_subtitulo
                )
            }
        )
    }

    // ---------- Barra superior e menu lateral ----------

    private fun configurarMenu() {
        findViewById<MaterialToolbar>(R.id.barraMenu).setNavigationOnClickListener {
            drawer.openDrawer(GravityCompat.START)
        }

        val telasMenu = mapOf(
            R.id.nav_propriedade to "propriedade",
            R.id.nav_insumos to "insumos",
            R.id.nav_calendario to "calendario",
            R.id.nav_solo to "solo",
            R.id.nav_certificacao to "certificacao",
            R.id.nav_safra to "safra",
            R.id.nav_documentos to "documentos",
            R.id.nav_areas to "areas",
            R.id.nav_diagnosticos to "diagnosticos",
            R.id.nav_planos to "planos_transicao",
            R.id.nav_aplicacoes to "aplicacoes_manejo",
            R.id.nav_manejos to "manejos_alternativos",
            R.id.nav_monitoramentos to "monitoramentos",
            R.id.nav_acompanhamentos to "acompanhamentos_tecnicos",
            R.id.nav_funcionarios to "funcionarios",
            R.id.nav_suporte to "suporte"
        )
        findViewById<NavigationView>(R.id.nav_view).setNavigationItemSelectedListener { item ->
            drawer.closeDrawer(GravityCompat.START)
            when (item.itemId) {
                in telasMenu -> CadastroSimplesActivity.abrir(this, telasMenu.getValue(item.itemId))
                R.id.nav_financeiro -> startActivity(Intent(this, activity_financeiro::class.java))
                R.id.nav_ajuda -> mostrarDialogo(R.string.menu_ajuda, getString(R.string.dash_ajuda_mensagem))
            }
            true
        }

        findViewById<View>(R.id.btnnotificacao).setOnClickListener { Sessao.mostrarNotificacoes(this) }
        findViewById<View>(R.id.btnPerfil).setOnClickListener { Sessao.mostrarPerfil(this) }
    }

    // ---------- Acesso rápido ----------

    private fun configurarAtalhos() {
        val atalhos = mapOf(
            R.id.cardPropriedade to "propriedade",
            R.id.cardInsumos to "insumos",
            R.id.cardCalendario to "calendario",
            R.id.cardSolo to "solo",
            R.id.cardCertficacao to "certificacao",
            R.id.cardSafra to "safra",
            R.id.cardDocumentos to "documentos"
        )
        for ((id, tipo) in atalhos) {
            findViewById<View>(id).setOnClickListener { CadastroSimplesActivity.abrir(this, tipo) }
        }
        findViewById<View>(R.id.cardFinaceiro).setOnClickListener {
            startActivity(Intent(this, activity_financeiro::class.java))
        }
    }

    // ---------- Próximos passos ----------

    private fun configurarProximosPassos() {
        findViewById<View>(R.id.btnRelatorio).setOnClickListener { mostrarRelatorio() }
        findViewById<View>(R.id.btnDocumento).setOnClickListener { CadastroSimplesActivity.abrir(this, "documentos") }
        findViewById<View>(R.id.btnTodosDocs).setOnClickListener { CadastroSimplesActivity.abrir(this, "documentos") }
        findViewById<View>(R.id.btnConteudo).setOnClickListener {
            mostrarDialogo(R.string.dash_compostagem_titulo, getString(R.string.dash_compostagem_mensagem))
        }
    }

    // Relatório técnico montado com os dados que o usuário cadastrou
    private fun mostrarRelatorio() {
        val colecoes = listOf("propriedades", "aplicacoes_manejo", "analises_solo", "safras", "documentos", "calendario", "planos_transicao")
        Repositorio.listarVarias(this, colecoes, uid) { res ->
            if (res == null) {
                mostrarDialogo(R.string.relatorio_tecnico, getString(R.string.dash_relatorio_erro))
                return@listarVarias
            }

            mostrarDialogo(R.string.relatorio_tecnico, montarRelatorio(res))
        }
    }

    private fun montarRelatorio(res: Map<String, List<Repositorio.Registro>>): String {
        val propriedades = res.getValue("propriedades")
        val aplicacoes = res.getValue("aplicacoes_manejo")
        val planos = res.getValue("planos_transicao")
        val docs = res.getValue("documentos")
        val enviados = docs.count { enviado(it) }
        val traco = getString(R.string.comum_traco)

        return buildString {
            appendLine(getString(R.string.dash_rel_propriedades, propriedades.size))
            propriedades.forEach {
                appendLine(getString(R.string.dash_rel_propriedade_item, it.getString("nome"), it.getString("areaTotal") ?: traco,
                    it.getString("municipio") ?: traco, it.getString("uf") ?: traco))
            }
            appendLine()
            appendLine(getString(R.string.dash_rel_plano, planos.count { it.getString("status") == "Concluído" }, planos.size))
            appendLine()
            appendLine(getString(R.string.dash_rel_aplicacoes, aplicacoes.size))
            appendLine(getString(R.string.dash_rel_quimicos, aplicacoes.count { ehQuimico(it) }))
            appendLine()
            appendLine(textoUltimaAnaliseSolo(res.getValue("analises_solo"), traco))
            appendLine()
            appendLine(getString(R.string.dash_rel_safras, res.getValue("safras").size))
            appendLine(getString(R.string.dash_rel_atividades, res.getValue("calendario").size))
            appendLine(getString(R.string.dash_rel_documentos, enviados, docs.size - enviados))
        }.trim()
    }

    private fun textoUltimaAnaliseSolo(analises: List<Repositorio.Registro>, traco: String): String {
        val ultima = analises.maxByOrNull { Formatos.data(it.getString("data"))?.timeInMillis ?: it.criadoEm }
            ?: return getString(R.string.dash_rel_sem_solo)
        return getString(R.string.dash_rel_ultimo_solo, ultima.getString("local") ?: traco,
            Formatos.dataParaExibir(ultima.getString("data"))) + "\n" +
            getString(R.string.dash_rel_solo_valores, ultima.getString("ph") ?: traco,
                ultima.getString("mo") ?: traco, ultima.getString("qualidade") ?: traco)
    }

    // ---------- Documentos enviados ----------

    private fun carregarDocumentos() {
        val lista = findViewById<LinearLayout>(R.id.listaDocumentosDash)
        val vazio = findViewById<TextView>(R.id.tvDocumentosVazio)
        val contador = findViewById<TextView>(R.id.tvDocumentos_contados)
        val progresso = findViewById<LinearProgressIndicator>(R.id.progressoDocumentos)

        Repositorio.listar(this, "documentos", uid,
            ok = { docs ->
                val enviados = docs.count { enviado(it) }
                contador.text = getString(R.string.dash_documentos_contador, enviados, docs.size)
                progresso.setProgressCompat(if (docs.isEmpty()) 0 else enviados * 100 / docs.size, true)

                lista.removeAllViews()
                vazio.visibility = if (docs.isEmpty()) View.VISIBLE else View.GONE
                vazio.setText(R.string.dash_documentos_vazio)

                // Pendentes primeiro, no máximo 3 no dashboard
                docs.sortedBy { enviado(it) }.take(3).forEach { lista.addView(linhaDocumento(lista, it)) }
            },
            erro = {
                vazio.visibility = View.VISIBLE
                vazio.setText(R.string.dash_documentos_erro)
            }
        )
    }

    private fun linhaDocumento(lista: LinearLayout, doc: Repositorio.Registro): View {
        val linha = LayoutInflater.from(this).inflate(R.layout.item_documento_dash, lista, false)
        val badge = linha.findViewById<TextView>(R.id.tvDocBadge)
        val status = linha.findViewById<TextView>(R.id.tvDocStatus)
        linha.findViewById<TextView>(R.id.tvDocNome).text = doc.getString("nome") ?: getString(R.string.comum_traco)
        if (enviado(doc)) {
            badge.setText(R.string.dash_badge_enviado)
            badge.backgroundTintList = getColorStateList(R.color.verde_claro3)
            badge.setTextColor(getColor(R.color.verde_escuro3))
            status.setText(R.string.enviado)
        } else {
            badge.setText(R.string.dash_badge_pendente)
            badge.backgroundTintList = getColorStateList(R.color.amarelo_alerta)
            badge.setTextColor(getColor(R.color.amarelo_texto))
            status.setText(R.string.pendente)
            status.setTextColor(getColor(R.color.amarelo_texto))
        }
        return linha
    }

    // ---------- Gráfico de uso de insumos químicos (últimos 6 meses) ----------

    private fun carregarGraficoInsumos() {
        val grafico = findViewById<BarChart>(R.id.barrasGráfico)
        grafico.setNoDataText(getString(R.string.dash_grafico_vazio))
        grafico.setNoDataTextColor(getColor(R.color.cor_texto2))

        // Mesma classificação do site: aplicações de manejo com agrotóxico/químico
        Repositorio.listar(this, "aplicacoes_manejo", uid, erro = {},
            ok = { aplicacoes ->
                val meses = Formatos.ultimosMeses(6)
                val totais = somarQuimicosPorMes(aplicacoes, meses)
                if (totais.all { it == 0.0 }) grafico.clear()
                else desenharGraficoInsumos(grafico, totais, meses.map { Formatos.nomeMes(it) })
            }
        )
    }

    // Quantidade aplicada com químicos em cada mês (mais antigo -> atual)
    private fun somarQuimicosPorMes(aplicacoes: List<Repositorio.Registro>, meses: List<Calendar>): List<Double> =
        meses.map { mes ->
            aplicacoes.filter { ehQuimico(it) && Formatos.data(it.getString("data"))?.let { d -> Formatos.mesmoMes(d, mes) } == true }
                .sumOf { Formatos.numero(it.getString("quantidade")) }
        }

    private fun desenharGraficoInsumos(grafico: BarChart, totais: List<Double>, rotulos: List<String>) {
        val dataSet = BarDataSet(totais.mapIndexed { i, v -> BarEntry(i.toFloat(), v.toFloat()) }, getString(R.string.dash_grafico_unidade)).apply {
            color = getColor(R.color.verde_principal)
            valueTextColor = getColor(R.color.cor_texto2)
        }
        grafico.data = BarData(dataSet).apply { barWidth = 0.6f }
        grafico.xAxis.apply {
            valueFormatter = IndexAxisValueFormatter(rotulos)
            position = XAxis.XAxisPosition.BOTTOM
            granularity = 1f
            setDrawGridLines(false)
        }
        grafico.axisRight.isEnabled = false
        grafico.axisLeft.axisMinimum = 0f
        grafico.description.isEnabled = false
        grafico.legend.isEnabled = false
        grafico.setTouchEnabled(false)
        grafico.invalidate()
    }

    // ---------- Utilitários ----------

    // No site, documento enviado fica com status "Válido"
    private fun enviado(doc: Repositorio.Registro) =
        !Formatos.contemIgnorandoAcento(doc.getString("status"), "pend")

    private fun ehQuimico(aplicacao: Repositorio.Registro): Boolean {
        val descricao = "${aplicacao.getString("tipo").orEmpty()} ${aplicacao.getString("produto").orEmpty()}"
        return listOf("quimic", "agrotoxico", "defensivo").any { Formatos.contemIgnorandoAcento(descricao, it) }
    }

    private fun mostrarDialogo(@StringRes titulo: Int, mensagem: String) {
        AlertDialog.Builder(this)
            .setTitle(titulo)
            .setMessage(mensagem)
            .setPositiveButton(R.string.comum_ok, null)
            .show()
    }
}
