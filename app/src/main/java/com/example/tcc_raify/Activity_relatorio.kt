package com.example.tcc_raify

import androidx.appcompat.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.RadioButton
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class Activity_relatorio : AppCompatActivity() {

    private lateinit var radioProducao: RadioButton
    private lateinit var radioInsumos: RadioButton
    private lateinit var edtInicio: EditText
    private lateinit var edtFim: EditText
    private lateinit var edtPropriedade: EditText
    private lateinit var chipGroupTags: ChipGroup
    private lateinit var btnGerar: MaterialButton

    private val db = FirebaseFirestore.getInstance()

    private val auth = FirebaseAuth.getInstance()

    private val formatoData = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_relatorio)   // confira o nome do seu XML

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        iniciarViews()
        configurarVoltar()
        configurarRadios()
        configurarDatas()
        configurarBotaoGerar()
    }

    private fun iniciarViews() {
        radioProducao = findViewById(R.id.radioproducao)
        radioInsumos = findViewById(R.id.radioinsumos)
        edtInicio = findViewById(R.id.edtrelatorioperiodo)
        edtFim = findViewById(R.id.edtrelatorioperiodo2)
        edtPropriedade = findViewById(R.id.edtEmailCadastro)
        chipGroupTags = findViewById(R.id.chipGroupTags)
        btnGerar = findViewById(R.id.btnCadastrar)
    }

    private fun configurarVoltar() {
        findViewById<View>(R.id.btnVoltarCadastro).setOnClickListener {
            finish()
        }
    }

    // Garante que só um tipo de relatório fique marcado
    // (os RadioButtons do XML não estão dentro de um RadioGroup)
    private fun configurarRadios() {
        radioProducao.setOnClickListener {
            radioProducao.isChecked = true
            radioInsumos.isChecked = false
        }
        radioInsumos.setOnClickListener {
            radioInsumos.isChecked = true
            radioProducao.isChecked = false
        }
    }

    // Abre um calendário ao tocar nos campos de data
    private fun configurarDatas() {
        listOf(edtInicio, edtFim).forEach { campo ->
            campo.isFocusable = false          // evita abrir o teclado
            campo.isClickable = true
            campo.setOnClickListener { abrirCalendario(campo) }
        }
    }

    private fun abrirCalendario(campo: EditText) {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, ano, mes, dia ->
                val escolhida = Calendar.getInstance().apply { set(ano, mes, dia) }
                campo.setText(formatoData.format(escolhida.time))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // Devolve as tags marcadas, ex.: ["producao", "financeiro"]
    private fun tagsSelecionadas(): List<String> {
        return chipGroupTags.checkedChipIds.mapNotNull { id ->
            chipGroupTags.findViewById<Chip>(id)?.tag as? String
        }
    }

    private fun configurarBotaoGerar() {
        btnGerar.setOnClickListener {
            if (!validar()) return@setOnClickListener

            val tipo = if (radioProducao.isChecked) "producao" else "insumos"
            val inicio = edtInicio.text.toString().trim()
            val fim = edtFim.text.toString().trim()
            val propriedade = edtPropriedade.text.toString().trim()
            val tags = tagsSelecionadas()

            gerarRelatorio(tipo, inicio, fim, propriedade, tags)
        }
    }

    private fun validar(): Boolean {
        if (!radioProducao.isChecked && !radioInsumos.isChecked) {
            toast("Escolha o tipo de relatório")
            return false
        }

        val inicio = edtInicio.text.toString().trim()
        val fim = edtFim.text.toString().trim()
        if (inicio.isEmpty() || fim.isEmpty()) {
            toast("Informe o período inicial e final")
            return false
        }

        val dIni = formatoData.parse(inicio)
        val dFim = formatoData.parse(fim)
        if (dIni != null && dFim != null && dIni.after(dFim)) {
            edtFim.error = "A data final deve ser depois da inicial"
            return false
        }

        if (edtPropriedade.text.toString().trim().isEmpty()) {
            edtPropriedade.error = "Informe a propriedade"
            return false
        }

        if (tagsSelecionadas().isEmpty()) {
            toast("Selecione pelo menos uma tag")
            return false
        }

        return true
    } private fun gerarRelatorio(
        tipo: String,
        inicio: String,
        fim: String,
        propriedade: String,
        tags: List<String>
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            toast("Sessão expirada. Faça login novamente")
            return
        }

        val dataInicio = formatoData.parse(inicio)!!
        // inclui o dia final inteiro (até 23:59:59)
        val dataFim = Calendar.getInstance().apply {
            time = formatoData.parse(fim)!!
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }.time

        btnGerar.isEnabled = false

        db.collection(tipo) // "producao" ou "insumos"
            .whereEqualTo("uid", uid)
            .whereEqualTo("propriedade", propriedade)
            .whereGreaterThanOrEqualTo("data", Timestamp(dataInicio))
            .whereLessThanOrEqualTo("data", Timestamp(dataFim))
            .orderBy("data", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener { result ->
                btnGerar.isEnabled = true

                // filtra as tags aqui para evitar mais um índice no Firestore
                val registros = result.documents.filter { doc ->
                    val docTags = doc.get("tags") as? List<*> ?: emptyList<Any>()
                    tags.any { it in docTags }
                }
                mostrarRelatorio(tipo, inicio, fim, propriedade, tags, registros)
            }
            .addOnFailureListener { e ->
                btnGerar.isEnabled = true
                Log.e("Relatorio", "Erro ao buscar dados", e)
                toast("Erro ao carregar os dados")
            }
    }

    private fun mostrarRelatorio(
        tipo: String,
        inicio: String,
        fim: String,
        propriedade: String,
        tags: List<String>,
        registros: List<com.google.firebase.firestore.DocumentSnapshot>
    ) {
        val titulo = if (tipo == "producao") "Relatório de Produção" else "Relatório de Insumos"
        val nomesTags = tags.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }

        val texto = buildString {
            appendLine("RAIFY - $titulo")
            appendLine("--------------------------------")
            appendLine("Propriedade: $propriedade")
            appendLine("Período: $inicio a $fim")
            appendLine("Tags: $nomesTags")
            appendLine()

            if (registros.isEmpty()) {
                appendLine("Nenhum registro encontrado para os filtros.")
            } else {
                registros.forEach { doc ->
                    val data = doc.getTimestamp("data")?.toDate()?.let { formatoData.format(it) } ?: "-"
                    val descricao = doc.getString("descricao") ?: "-"
                    val quantidade = doc.getDouble("quantidade") ?: 0.0
                    appendLine("$data | $descricao | $quantidade")
                }
                appendLine()
                appendLine("Total de registros: ${registros.size}")
            }
        }

        AlertDialog.Builder(this)
            .setTitle(titulo)
            .setMessage(texto)
            .setPositiveButton("Compartilhar") { _, _ ->
                val enviar = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, titulo)
                    putExtra(Intent.EXTRA_TEXT, texto)
                }
                startActivity(Intent.createChooser(enviar, "Compartilhar relatório"))
            }
            .setNegativeButton("Fechar", null)
            .show()
    }
    private fun toast(msg: String) {
        Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
    }

}