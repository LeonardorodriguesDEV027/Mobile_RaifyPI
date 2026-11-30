package com.example.tcc_raify

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.appbar.MaterialToolbar
import java.util.Calendar

// Lista os lançamentos da coleção "financeiro" do usuário, agrupados por dia
class Tela_Historico : AppCompatActivity() {

    private lateinit var tabVisaoGeral: TextView
    private lateinit var tabTransacoes: TextView
    private lateinit var tabAnalises: TextView
    private lateinit var btnFiltroMes: TextView
    private lateinit var barraMenu: MaterialToolbar
    private lateinit var btnNotificacao: ImageButton
    private lateinit var btnPerfil: ImageButton
    private var logoHeader: FrameLayout? = null
    private lateinit var listaTransacoes: LinearLayout
    private lateinit var tvVazio: TextView

    private lateinit var uid: String
    private var lancamentos: List<Repositorio.Registro> = emptyList()
    private var mesFiltro: Calendar? = null // null = todos os meses

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_tela_historico)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.telahistorico) ?: findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        uid = Repositorio.usuarioAtual(this) ?: run { Sessao.sair(this); return }

        initViews()
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        if (::uid.isInitialized) carregarLancamentos()
    }

    private fun initViews() {
        tabVisaoGeral = findViewById(R.id.tabVisaoGeral)
        tabTransacoes = findViewById(R.id.tabTransacoes)
        tabAnalises = findViewById(R.id.tabAnalises)
        btnFiltroMes = findViewById(R.id.btnFiltroMes)
        barraMenu = findViewById(R.id.barraMenu)
        btnNotificacao = findViewById(R.id.btnnotificacao)
        btnPerfil = findViewById(R.id.btnPerfil)
        logoHeader = findViewById(R.id.logoHeader)
        listaTransacoes = findViewById(R.id.listaTransacoes)
        tvVazio = findViewById(R.id.tvHistoricoVazio)
    }

    private fun setupListeners() {
        // Ao clicar em Visão Geral, volta/vai para a tela de Financeiro (Visão Geral)
        tabVisaoGeral.setOnClickListener {
            val intent = Intent(this, activity_financeiro::class.java)
            startActivity(intent)
            finish()
        }

        tabTransacoes.setOnClickListener {
            // Já está na tela de Transações / Histórico
        }

        tabAnalises.setOnClickListener { mostrarResumo() }
        btnFiltroMes.setOnClickListener { escolherMes() }

        // "Histórico completo" remove o filtro de mês
        findViewById<View>(R.id.bg_voltar).setOnClickListener {
            mesFiltro = null
            mostrarLista()
        }

        barraMenu.setNavigationOnClickListener { finish() }
        logoHeader?.setOnClickListener { finish() }
        btnNotificacao.setOnClickListener { Sessao.mostrarNotificacoes(this) }
        btnPerfil.setOnClickListener { Sessao.mostrarPerfil(this) }
    }

    private fun carregarLancamentos() {
        Repositorio.listar(this, "financeiro", uid,
            ok = { registros ->
                lancamentos = registros
                mostrarLista()
            },
            erro = { mensagem ->
                tvVazio.visibility = View.VISIBLE
                tvVazio.text = getString(R.string.hist_erro_carregar, mensagem)
            }
        )
    }

    private fun filtrados(): List<Repositorio.Registro> {
        val mes = mesFiltro ?: return lancamentos
        return lancamentos.filter { reg -> Formatos.data(reg.getString("data"))?.let { Formatos.mesmoMes(it, mes) } == true }
    }

    private fun mostrarLista() {
        btnFiltroMes.text = mesFiltro?.let { Formatos.nomeMesCompleto(it) } ?: getString(R.string.hist_todos)
        listaTransacoes.removeAllViews()

        val itens = filtrados()
        tvVazio.visibility = if (itens.isEmpty()) View.VISIBLE else View.GONE
        tvVazio.setText(if (mesFiltro == null) R.string.hist_vazio else R.string.hist_vazio_mes)

        // Mais recentes primeiro; lançamentos sem data válida vão para o fim
        val porDia = itens
            .groupBy { it.getString("data")?.let { d -> Formatos.data(d)?.let(Formatos::dataTexto) } ?: getString(R.string.hist_sem_data) }
            .toList()
            .sortedByDescending { (dia, _) -> Formatos.data(dia)?.timeInMillis ?: Long.MIN_VALUE }

        for ((dia, registros) in porDia) {
            listaTransacoes.addView(cabecalhoDia(dia))
            registros.forEach { listaTransacoes.addView(linhaTransacao(it)) }
        }
    }

    private fun cabecalhoDia(dia: String) = TextView(this).apply {
        text = dia
        setTextColor(getColor(R.color.black))
        textSize = 16f
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        val margem = (8 * resources.displayMetrics.density).toInt()
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = margem; bottomMargin = margem }
    }

    private fun linhaTransacao(reg: Repositorio.Registro): View {
        val linha = LayoutInflater.from(this).inflate(R.layout.item_transacao, listaTransacoes, false)
        val despesa = Formatos.contemIgnorandoAcento(reg.getString("tipo"), "despesa")
        val valor = Formatos.moeda(Formatos.numero(reg.getString("valor")))

        linha.findViewById<TextView>(R.id.tvDescricaoTransacao).text = reg.getString("descricao") ?: getString(R.string.comum_traco)
        linha.findViewById<TextView>(R.id.tvTipoTransacao).setText(if (despesa) R.string.hist_despesa else R.string.hist_receita)
        val tvValor = linha.findViewById<TextView>(R.id.tvValorTransacao)
        if (despesa) {
            tvValor.text = getString(R.string.hist_valor_despesa, valor)
            tvValor.setTextColor(getColor(R.color.despesa_texto))
            linha.findViewById<View>(R.id.bolinhaTransacao).backgroundTintList =
                getColorStateList(R.color.despesa_fundo)
            linha.findViewById<ImageView>(R.id.icTransacao).apply {
                setImageResource(R.drawable.ic_setabaixo)
                imageTintList = getColorStateList(R.color.despesa_texto)
                contentDescription = getString(R.string.hist_despesa)
            }
        } else {
            tvValor.text = valor
        }
        return linha
    }

    // Meses que têm lançamentos, do mais recente para o mais antigo
    private fun escolherMes() {
        val meses = lancamentos.mapNotNull { Formatos.data(it.getString("data")) }
            .map { Calendar.getInstance().apply { clear(); set(it.get(Calendar.YEAR), it.get(Calendar.MONTH), 1) } }
            .distinctBy { it.timeInMillis }
            .sortedByDescending { it.timeInMillis }

        val menu = PopupMenu(this, btnFiltroMes)
        menu.menu.add(0, 0, 0, getString(R.string.hist_todos))
        meses.forEachIndexed { i, mes -> menu.menu.add(0, i + 1, i + 1, Formatos.nomeMesCompleto(mes)) }
        menu.setOnMenuItemClickListener { item ->
            mesFiltro = if (item.itemId == 0) null else meses[item.itemId - 1]
            mostrarLista()
            true
        }
        menu.show()
    }

    private fun mostrarResumo() {
        val itens = filtrados()
        val receitas = itens.filter { Formatos.contemIgnorandoAcento(it.getString("tipo"), "receita") }
            .sumOf { Formatos.numero(it.getString("valor")) }
        val despesas = itens.filter { Formatos.contemIgnorandoAcento(it.getString("tipo"), "despesa") }
            .sumOf { Formatos.numero(it.getString("valor")) }
        val periodo = mesFiltro?.let { Formatos.nomeMesCompleto(it) } ?: getString(R.string.hist_todos_meses)

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.hist_analises_titulo, periodo))
            .setMessage(
                getString(R.string.hist_analises_mensagem, itens.size, Formatos.moeda(receitas),
                    Formatos.moeda(despesas), Formatos.moeda(receitas - despesas))
            )
            .setPositiveButton(R.string.comum_ok, null)
            .show()
    }
}
