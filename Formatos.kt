package com.example.tcc_raify

import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

// Conversões usadas pelas telas que leem os cadastros (valores são digitados livremente)
object Formatos {

    private val BRASIL = Locale("pt", "BR")

    // Aceita "1,5", "1.5", "20 kg" ou "R$ 1.200,50"
    fun numero(texto: String?): Double {
        if (texto.isNullOrBlank()) return 0.0
        val digitos = texto.filter { it.isDigit() || it == ',' || it == '.' }
        // "1.200,50" -> "1200.50"
        val limpo = if (digitos.contains(',')) digitos.replace(".", "").replace(",", ".") else digitos
        return limpo.toDoubleOrNull() ?: 0.0
    }

    fun formatar(valor: Double): String =
        if (valor % 1.0 == 0.0) valor.toLong().toString() else String.format(BRASIL, "%.1f", valor)

    fun moeda(valor: Double): String = NumberFormat.getCurrencyInstance(BRASIL).format(valor)

    // Aceita o formato do site ("2026-11-24") e os digitados ("24/11/2026" ou "24112026")
    fun data(texto: String?): Calendar? {
        if (texto.isNullOrBlank()) return null
        val iso = Regex("""^(\d{4})-(\d{2})-(\d{2})""").find(texto)
        val (dia, mes, ano) = if (iso != null) {
            val (a, m, d) = iso.destructured
            Triple(d.toInt(), m.toInt(), a.toInt())
        } else {
            val digitos = texto.filter { it.isDigit() }
            if (digitos.length != 8) return null
            Triple(digitos.substring(0, 2).toInt(), digitos.substring(2, 4).toInt(), digitos.substring(4, 8).toInt())
        }
        if (dia !in 1..31 || mes !in 1..12) return null
        return Calendar.getInstance().apply {
            clear()
            set(ano, mes - 1, dia)
        }
    }

    fun dataTexto(cal: Calendar): String =
        String.format(BRASIL, "%02d/%02d/%04d", cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR))

    // Formato gravado no Firestore, igual ao <input type="date"> do site
    fun dataIso(cal: Calendar): String =
        String.format(Locale.US, "%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))

    fun hojeIso(): String = dataIso(Calendar.getInstance())

    // "2026-11-24" -> "24/11/2026"; outros textos ficam como estão
    fun dataParaExibir(texto: String?): String = data(texto)?.let(::dataTexto) ?: texto.orEmpty()

    // Números vindos do Firestore: 12.0 -> "12", 7.5 -> "7.5"
    fun numeroParaTexto(valor: Number): String {
        val d = valor.toDouble()
        return if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()
    }

    // Últimos [quantidade] meses, do mais antigo para o atual
    fun ultimosMeses(quantidade: Int): List<Calendar> =
        (quantidade - 1 downTo 0).map { atras -> Calendar.getInstance().apply { add(Calendar.MONTH, -atras) } }

    fun mesmoMes(a: Calendar, b: Calendar) =
        a.get(Calendar.MONTH) == b.get(Calendar.MONTH) && a.get(Calendar.YEAR) == b.get(Calendar.YEAR)

    fun nomeMes(cal: Calendar): String =
        cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, BRASIL)
            ?.replace(".", "")?.replaceFirstChar { it.uppercase() } ?: ""

    fun nomeMesCompleto(cal: Calendar): String =
        (cal.getDisplayName(Calendar.MONTH, Calendar.LONG, BRASIL)?.replaceFirstChar { it.uppercase() } ?: "") +
            "/" + cal.get(Calendar.YEAR)

    fun contemIgnorandoAcento(texto: String?, termo: String): Boolean {
        val normal = java.text.Normalizer.normalize(texto.orEmpty(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
        return normal.contains(termo, ignoreCase = true)
    }
}
