package com.example.tcc_raify

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.text.InputType
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.Calendar
import java.util.Locale

// Monta os campos de uma Tela dentro de um container e devolve os valores
// no formato do site: datas "AAAA-MM-DD", horas "HH:mm" e números como Double.
class FormularioDinamico(private val context: Context, private val campos: List<Campo>) {

    private val entradas = mutableMapOf<String, TextInputEditText>()
    private val layouts = mutableMapOf<String, TextInputLayout>()

    // Valor real das datas (ISO); o campo mostra dd/mm/aaaa
    private val datasIso = mutableMapOf<String, String>()

    fun montar(container: LinearLayout) {
        for (campo in campos) {
            val layout = TextInputLayout(context).apply {
                hint = if (campo.obrigatorio) context.getString(R.string.cadastro_rotulo_obrigatorio, context.getString(campo.rotulo))
                       else context.getString(campo.rotulo)
            }
            val edt = TextInputEditText(layout.context)
            configurar(edt, campo)
            layout.addView(edt)
            container.addView(layout, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (8 * context.resources.displayMetrics.density).toInt() })
            entradas[campo.chave] = edt
            layouts[campo.chave] = layout
        }
        aplicarPadroes()
    }

    private fun configurar(edt: TextInputEditText, campo: Campo) {
        when (campo.tipo) {
            TipoCampo.TEXTO -> edt.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            TipoCampo.TEXTO_LONGO -> {
                edt.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                    InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                edt.minLines = 2
            }
            TipoCampo.NUMERO -> edt.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            TipoCampo.TELEFONE -> edt.inputType = InputType.TYPE_CLASS_PHONE
            TipoCampo.EMAIL -> edt.inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            TipoCampo.DATA -> selecionavel(edt) { escolherData(edt, campo) }
            TipoCampo.HORA -> selecionavel(edt) { escolherHora(edt) }
            TipoCampo.OPCOES -> selecionavel(edt) { escolherOpcao(edt, campo) }
        }
    }

    // Campo que não abre teclado: o toque abre um seletor
    private fun selecionavel(edt: TextInputEditText, aoTocar: () -> Unit) {
        edt.isFocusable = false
        edt.isCursorVisible = false
        edt.inputType = InputType.TYPE_NULL
        edt.setOnClickListener { aoTocar() }
    }

    private fun escolherData(edt: TextInputEditText, campo: Campo) {
        val atual = Formatos.data(datasIso[campo.chave]) ?: Calendar.getInstance()
        DatePickerDialog(context, { _, ano, mes, dia ->
            val escolhida = Calendar.getInstance().apply { clear(); set(ano, mes, dia) }
            definirData(edt, campo.chave, escolhida)
        }, atual.get(Calendar.YEAR), atual.get(Calendar.MONTH), atual.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun definirData(edt: TextInputEditText, chave: String, data: Calendar) {
        datasIso[chave] = Formatos.dataIso(data)
        edt.setText(Formatos.dataTexto(data))
        layouts[chave]?.error = null
    }

    private fun escolherHora(edt: TextInputEditText) {
        val agora = Calendar.getInstance()
        TimePickerDialog(context, { _, hora, minuto ->
            edt.setText(String.format(Locale.US, "%02d:%02d", hora, minuto))
        }, agora.get(Calendar.HOUR_OF_DAY), agora.get(Calendar.MINUTE), true).show()
    }

    private fun escolherOpcao(edt: TextInputEditText, campo: Campo) {
        val selecionada = campo.opcoes.indexOf(edt.text?.toString())
        AlertDialog.Builder(context)
            .setTitle(campo.rotulo)
            .setSingleChoiceItems(campo.opcoes.toTypedArray(), selecionada) { dialogo, i ->
                edt.setText(campo.opcoes[i])
                layouts[campo.chave]?.error = null
                dialogo.dismiss()
            }
            .show()
    }

    private fun aplicarPadroes() {
        campos.filter { it.tipo == TipoCampo.DATA && it.padraoHoje }.forEach { campo ->
            entradas[campo.chave]?.let { definirData(it, campo.chave, Calendar.getInstance()) }
        }
    }

    // Devolve null (e marca o campo) se faltar algum obrigatório
    fun coletar(): Map<String, Any>? {
        val dados = mutableMapOf<String, Any>()
        for (campo in campos) {
            val edt = entradas.getValue(campo.chave)
            val texto = edt.text?.toString()?.trim().orEmpty()
            layouts[campo.chave]?.error = null
            if (texto.isEmpty()) {
                if (campo.obrigatorio) {
                    layouts[campo.chave]?.error = context.getString(R.string.cadastro_obrigatorio)
                    if (edt.isFocusable) edt.requestFocus()
                    return null
                }
                continue
            }
            dados[campo.chave] = when (campo.tipo) {
                TipoCampo.DATA -> datasIso[campo.chave] ?: texto
                TipoCampo.NUMERO -> Formatos.numero(texto)
                else -> texto
            }
        }
        return dados
    }

    fun limpar() {
        entradas.values.forEach { it.text?.clear() }
        datasIso.clear()
        aplicarPadroes()
    }
}
