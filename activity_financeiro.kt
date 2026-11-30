package com.example.tcc_raify

import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.appbar.MaterialToolbar

class activity_financeiro : AppCompatActivity() {

    private lateinit var graficoBarras: BarChart
    private lateinit var btn6Meses: TextView
    private lateinit var btn3Meses: TextView
    private lateinit var btn1Mes: TextView
    private lateinit var tabVisaoGeral: TextView
    private lateinit var tabTransacoes: TextView
    private lateinit var tabAnalises: TextView
    private lateinit var btnFiltroMes: TextView
    private lateinit var btnNovoRegistro: androidx.appcompat.widget.AppCompatButton
    private lateinit var btnMenu: ImageButton
    private lateinit var btnNotificacao: ImageButton
    private lateinit var btnPerfil: ImageButton
    private lateinit var logoHeader: FrameLayout
    private lateinit var tvMediaReceitas: TextView
    private lateinit var tvMediaDespesas: TextView
    private lateinit var tvMediaLucros: TextView
    private lateinit var tvPeriodo: TextView

    private lateinit var uid: String
    private var lancamentos: List<Repositorio.Registro> = emptyList()
    private var mesesSelecionados = 6

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_financeiro)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        uid = Repositorio.usuarioAtual(this) ?: run { Sessao.sair(this); return }

        initViewsGrafico()
        setupChartGrafico()
        setupListeners()
    }

    // Recarrega ao voltar do "Novo registro"
    override fun onResume() {
        super.onResume()
        if (::uid.isInitialized) carregarLancamentos()
    }

    private fun carregarLancamentos() {
        Repositorio.listar(this, "financeiro", uid,
            ok = { registros ->
                lancamentos = registros
                loadChartData(mesesSelecionados)
            },
            erro = { mensagem ->
                Toast.makeText(this, getString(R.string.fin_erro_carregar, mensagem), Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun ehReceita(registro: Repositorio.Registro) =
        Formatos.contemIgnorandoAcento(registro.getString("tipo"), "receita")

    private fun ehDespesa(registro: Repositorio.Registro) =
        Formatos.contemIgnorandoAcento(registro.getString("tipo"), "despesa")

    private fun initViewsGrafico() {
        graficoBarras = findViewById(R.id.graficoBarras)
        btn6Meses = findViewById(R.id.btn6Meses)
        btn3Meses = findViewById(R.id.btn3Meses)
        btn1Mes = findViewById(R.id.btn1Mes)
        tabVisaoGeral = findViewById(R.id.tabVisaoGeral)
        tabTransacoes = findViewById(R.id.tabTransacoes)
        tabAnalises = findViewById(R.id.tabAnalises)
        btnFiltroMes = findViewById(R.id.btnFiltroMes)
        btnNovoRegistro = findViewById(R.id.btnNovoRegistro)
        btnMenu = findViewById(R.id.btnMenu)
        btnNotificacao = findViewById(R.id.btnnotificacao)
        btnPerfil = findViewById(R.id.btnPerfil)
        logoHeader = findViewById(R.id.logoHeader)
        tvMediaReceitas = findViewById(R.id.tvMediaReceitas)
        tvMediaDespesas = findViewById(R.id.tvMediaDespesas)
        tvMediaLucros = findViewById(R.id.tvMediaLucros)
        tvPeriodo = findViewById(R.id.tvPeriodo)
    }

    private fun setupChartGrafico() {
        graficoBarras.description.isEnabled = false
        graficoBarras.legend.isEnabled = false
        graficoBarras.setDrawValueAboveBar(true)
        graficoBarras.setPinchZoom(false)
        graficoBarras.setScaleEnabled(false)
        graficoBarras.isDoubleTapToZoomEnabled = false

        val xAxis = graficoBarras.xAxis
        xAxis.setDrawGridLines(false)
        xAxis.granularity = 1f
        xAxis.isGranularityEnabled = true
        xAxis.setCenterAxisLabels(true)
        xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM

        val yAxisLeft = graficoBarras.axisLeft
        yAxisLeft.setDrawGridLines(true)
        yAxisLeft.axisMinimum = 0f

        val yAxisRight = graficoBarras.axisRight
        yAxisRight.isEnabled = false
    }

    private fun setupListeners() {
        btn6Meses.setOnClickListener {
            updatePeriodSelection(6)
            mesesSelecionados = 6; loadChartData(6)
        }
        btn3Meses.setOnClickListener {
            updatePeriodSelection(3)
            mesesSelecionados = 3; loadChartData(3)
        }
        btn1Mes.setOnClickListener {
            updatePeriodSelection(1)
            mesesSelecionados = 1; loadChartData(1)
        }

        tabVisaoGeral.setOnClickListener { selectTabGrafico(0) }
        tabTransacoes.setOnClickListener {
            selectTabGrafico(1)
            val intent = Intent(this, Tela_Historico::class.java)
            startActivity(intent)
        }
        tabAnalises.setOnClickListener {
            selectTabGrafico(2)
            mostrarAnalises()
        }

        // Filtro por mês fica no histórico, que lista os lançamentos um a um
        btnFiltroMes.setOnClickListener {
            startActivity(Intent(this, Tela_Historico::class.java))
        }

        btnNovoRegistro.setOnClickListener {
            CadastroSimplesActivity.abrir(this, "financeiro")
        }

        // Menu e logo voltam para o dashboard
        btnMenu.setOnClickListener { finish() }
        logoHeader.setOnClickListener { finish() }
        btnNotificacao.setOnClickListener { Sessao.mostrarNotificacoes(this) }
        btnPerfil.setOnClickListener { Sessao.mostrarPerfil(this) }
    }

    // Resumo de todos os lançamentos do usuário
    private fun mostrarAnalises() {
        val receitas = lancamentos.filter { ehReceita(it) }.sumOf { Formatos.numero(it.getString("valor")) }
        val despesas = lancamentos.filter { ehDespesa(it) }.sumOf { Formatos.numero(it.getString("valor")) }
        val semTipo = lancamentos.count { !ehReceita(it) && !ehDespesa(it) }
        val maiorDespesa = lancamentos.filter { ehDespesa(it) }.maxByOrNull { Formatos.numero(it.getString("valor")) }

        val texto = buildString {
            appendLine(getString(R.string.fin_analise_lancamentos, lancamentos.size))
            appendLine()
            appendLine(getString(R.string.fin_analise_receitas, Formatos.moeda(receitas)))
            appendLine(getString(R.string.fin_analise_despesas, Formatos.moeda(despesas)))
            appendLine(getString(R.string.fin_analise_lucro, Formatos.moeda(receitas - despesas)))
            if (maiorDespesa != null) {
                appendLine()
                appendLine(getString(R.string.fin_analise_maior_despesa, maiorDespesa.getString("descricao"),
                    Formatos.moeda(Formatos.numero(maiorDespesa.getString("valor")))))
            }
            if (semTipo > 0) {
                appendLine()
                appendLine(getString(R.string.fin_analise_sem_tipo, semTipo))
            }
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.comum_tab_analises)
            .setMessage(texto.trim())
            .setPositiveButton(R.string.comum_ok, null)
            .show()
    }

    private fun updatePeriodSelection(months: Int) {
        val activeColor = getColor(R.color.roxo)
        val inactiveColor = getColor(R.color.texto_inativo)

        btn6Meses.setTextColor(if (months == 6) activeColor else inactiveColor)
        btn3Meses.setTextColor(if (months == 3) activeColor else inactiveColor)
        btn1Mes.setTextColor(if (months == 1) activeColor else inactiveColor)

        tvPeriodo.setText(when (months) {
            6 -> R.string.fin_ultimos_6_meses
            3 -> R.string.fin_ultimos_3_meses
            else -> R.string.fin_ultimo_mes
        })
    }

    private fun selectTabGrafico(index: Int) {
        val normalColor = getColor(R.color.black)
        val grayColor = getColor(R.color.texto_inativo)

        tabVisaoGeral.setTextColor(if (index == 0) normalColor else grayColor)
        tabTransacoes.setTextColor(if (index == 1) normalColor else grayColor)
        tabAnalises.setTextColor(if (index == 2) normalColor else grayColor)
    }

    // Receita e despesa de um mês, somadas a partir dos lançamentos do Firestore
    private data class TotaisMes(val receitas: Float, val despesas: Float)

    private fun loadChartData(months: Int) {
        val meses = Formatos.ultimosMeses(months)
        val totais = meses.map { totaisDoMes(it) }

        desenharGrafico(totais, meses.map { Formatos.nomeMes(it) })
        mostrarMedias(totais, months)
    }

    private fun totaisDoMes(mes: java.util.Calendar): TotaisMes {
        val doMes = lancamentos.filter { reg ->
            Formatos.data(reg.getString("data"))?.let { Formatos.mesmoMes(it, mes) } == true
        }
        return TotaisMes(
            doMes.filter { ehReceita(it) }.sumOf { Formatos.numero(it.getString("valor")) }.toFloat(),
            doMes.filter { ehDespesa(it) }.sumOf { Formatos.numero(it.getString("valor")) }.toFloat()
        )
    }

    private fun desenharGrafico(totais: List<TotaisMes>, rotulos: List<String>) {
        val receitas = BarDataSet(totais.mapIndexed { i, t -> BarEntry(i.toFloat(), t.receitas) }, getString(R.string.fin_receitas)).apply {
            color = getColor(R.color.grafico_receita)
            setDrawValues(false)
        }
        val despesas = BarDataSet(totais.mapIndexed { i, t -> BarEntry(i.toFloat(), t.despesas) }, getString(R.string.fin_despesas)).apply {
            color = getColor(R.color.grafico_despesa)
            setDrawValues(false)
        }

        // Barras agrupadas: receita e despesa lado a lado em cada mês
        val groupSpace = 0.2f
        val barSpace = 0.05f
        val data = BarData(receitas, despesas).apply { barWidth = 0.35f }
        graficoBarras.data = data
        data.groupBars(0f, groupSpace, barSpace)

        graficoBarras.xAxis.apply {
            axisMinimum = 0f
            axisMaximum = data.getGroupWidth(groupSpace, barSpace) * rotulos.size
            valueFormatter = IndexAxisValueFormatter(rotulos)
            labelCount = rotulos.size
        }
        graficoBarras.axisLeft.resetAxisMaximum()
        graficoBarras.invalidate()
    }

    private fun mostrarMedias(totais: List<TotaisMes>, months: Int) {
        val mediaReceitas = totais.sumOf { it.receitas.toDouble() } / months
        val mediaDespesas = totais.sumOf { it.despesas.toDouble() } / months
        tvMediaReceitas.text = Formatos.moeda(mediaReceitas)
        tvMediaDespesas.text = Formatos.moeda(mediaDespesas)
        tvMediaLucros.text = Formatos.moeda(mediaReceitas - mediaDespesas)
    }
}
