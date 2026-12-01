package com.example.tcc_raify

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

// Tela genérica de inclusão e consulta: cada atalho abre esta tela com um "tipo"
// definido em TelasCadastro, e os dados vão para a coleção correspondente no Firestore.
class CadastroSimplesActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_TIPO = "tipo"
        private const val TEMPO_LIMITE_MS = 15_000L

        fun abrir(context: Context, tipo: String) {
            context.startActivity(Intent(context, CadastroSimplesActivity::class.java).putExtra(EXTRA_TIPO, tipo))
        }
    }

    private lateinit var tela: Tela
    private lateinit var usuario: String
    private lateinit var formulario: FormularioDinamico
    private lateinit var adapter: RegistroAdapter

    private lateinit var tvVazio: TextView
    private lateinit var btnSalvar: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_cadastro_simples)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val telaEscolhida = TelasCadastro.TODAS[intent.getStringExtra(EXTRA_TIPO)]
        val uid = Repositorio.usuarioAtual(this)
        if (telaEscolhida == null || uid == null) {
            if (uid == null) Toast.makeText(this, R.string.cadastro_faca_login, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        tela = telaEscolhida
        usuario = uid

        findViewById<TextView>(R.id.tvTitulo).setText(tela.titulo)
        findViewById<ImageButton>(R.id.btnVoltar).setOnClickListener { finish() }
        tvVazio = findViewById(R.id.tvVazio)
        btnSalvar = findViewById(R.id.btnSalvar)

        formulario = FormularioDinamico(this, tela.campos)
        formulario.montar(findViewById(R.id.containerCampos))

        adapter = RegistroAdapter(tela.campos)
        findViewById<RecyclerView>(R.id.rvRegistros).apply {
            layoutManager = LinearLayoutManager(this@CadastroSimplesActivity)
            adapter = this@CadastroSimplesActivity.adapter
        }

        btnSalvar.setOnClickListener { salvar() }
        carregarLista()
    }

    private fun salvar() {
        val dados = formulario.coletar() ?: return
        val completo = dados + tela.extras

        mostrarSalvando(true)
        var respondeu = false
        // O Firestore não avisa erro quando está sem conexão (fica tentando), então
        // libera o botão depois de um tempo sem resposta
        btnSalvar.postDelayed({
            if (!respondeu) {
                mostrarSalvando(false)
                Toast.makeText(this, R.string.cadastro_sem_resposta, Toast.LENGTH_LONG).show()
            }
        }, TEMPO_LIMITE_MS)

        Repositorio.salvar(this, tela.colecao, usuario, completo,
            ok = { id ->
                respondeu = true
                mostrarSalvando(false)
                if (tela.colecao == "planos_transicao") criarAtividadeDoPlano(id, completo)
                Toast.makeText(this, R.string.cadastro_salvo, Toast.LENGTH_SHORT).show()
                formulario.limpar()
                carregarLista()
            },
            erro = { mensagem ->
                respondeu = true
                mostrarSalvando(false)
                Toast.makeText(this, getString(R.string.cadastro_erro_salvar, mensagem), Toast.LENGTH_LONG).show()
            }
        )
    }

    // Igual ao site: um plano com prazo e ação vira uma atividade no calendário
    private fun criarAtividadeDoPlano(planoId: String, plano: Map<String, Any>) {
        val prazo = plano["prazo"] as? String ?: return
        val acao = plano["acao"] as? String ?: return
        val status = when (plano["status"]) {
            "Concluído" -> "Concluída"
            "Em andamento" -> "Em andamento"
            else -> "Pendente"
        }
        val atividade = mapOf(
            "planoId" to planoId,
            "data" to prazo,
            "hora" to "08:00",
            "titulo" to acao,
            "status" to status,
            "cor" to if (status == "Concluída") "#4CAF7D" else "#8b5cf6"
        )
        Repositorio.salvar(this, "calendario", usuario, atividade, ok = {}, erro = {})
    }

    private fun mostrarSalvando(salvando: Boolean) {
        btnSalvar.isEnabled = !salvando
        btnSalvar.setText(if (salvando) R.string.cadastro_salvando else R.string.cadastro_salvar)
    }

    private fun carregarLista() {
        Repositorio.listar(this, tela.colecao, usuario,
            ok = { registros ->
                adapter.atualizar(registros)
                tvVazio.visibility = if (registros.isEmpty()) View.VISIBLE else View.GONE
                tvVazio.setText(R.string.cadastro_vazio)
            },
            erro = { mensagem ->
                tvVazio.visibility = View.VISIBLE
                tvVazio.text = getString(R.string.cadastro_erro_carregar, mensagem)
            }
        )
    }
}
