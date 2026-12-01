package com.example.tcc_raify

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Tela inicial do agrônomo: um card por coleção agro_* com a quantidade de registros
class AgronomoDashboardActivity : AppCompatActivity() {

    private data class Area(val tipo: String, @StringRes val nome: Int, val icone: Int, @StringRes val unidade: Int)

    private val areas = listOf(
        Area("agro_produtores", R.string.agro_area_produtores, R.drawable.ic_perfil, R.string.agro_qtd_produtores),
        Area("agro_propriedades", R.string.agro_area_propriedades, R.drawable.ic_propriedade, R.string.agro_qtd_propriedades),
        Area("agro_diagnosticos", R.string.agro_area_diagnosticos, R.drawable.ic_check2, R.string.agro_qtd_diagnosticos),
        Area("agro_atividades", R.string.agro_area_atividades, R.drawable.ic_calendario, R.string.agro_qtd_atividades),
        Area("agro_laudos", R.string.agro_area_laudos, R.drawable.ic_documentos, R.string.agro_qtd_laudos),
        Area("agro_equipamentos", R.string.agro_area_equipamentos, R.drawable.ic_config, R.string.agro_qtd_equipamentos)
    )

    private lateinit var uid: String
    private val resumos = mutableMapOf<String, TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        uid = Repositorio.usuarioAtual(this) ?: run { Sessao.sair(this); return }

        enableEdgeToEdge()
        setContentView(R.layout.activity_agronomo_dashboard)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        Sessao.nome(this)?.let { findViewById<TextView>(R.id.tvSaudacao).text = getString(R.string.agro_bem_vindo, it) }
        findViewById<View>(R.id.btnPerfil).setOnClickListener { Sessao.mostrarPerfil(this) }
        findViewById<View>(R.id.btnSuporte).setOnClickListener { CadastroSimplesActivity.abrir(this, "suporte") }

        val lista = findViewById<LinearLayout>(R.id.listaAreas)
        for (area in areas) {
            val card = LayoutInflater.from(this).inflate(R.layout.item_area_agronomo, lista, false)
            card.findViewById<ImageView>(R.id.icArea).setImageResource(area.icone)
            card.findViewById<TextView>(R.id.tvNomeArea).setText(area.nome)
            resumos[area.tipo] = card.findViewById(R.id.tvResumoArea)
            card.setOnClickListener { CadastroSimplesActivity.abrir(this, area.tipo) }
            lista.addView(card)
        }
    }

    // Atualiza as quantidades sempre que volta de um cadastro
    override fun onResume() {
        super.onResume()
        if (!::uid.isInitialized) return
        for (area in areas) {
            Repositorio.listar(this, area.tipo, uid,
                ok = { registros ->
                    resumos[area.tipo]?.text =
                        if (registros.isEmpty()) getString(R.string.agro_nenhum_cadastro)
                        else getString(area.unidade, registros.size)
                },
                erro = { resumos[area.tipo]?.text = getString(R.string.agro_erro_carregar) }
            )
        }
    }
}
