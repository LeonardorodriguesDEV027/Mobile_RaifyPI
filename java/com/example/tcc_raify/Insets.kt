package com.example.tcc_raify

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Com enableEdgeToEdge() a tela é desenhada atrás das barras do sistema.
// Soma a altura da barra de status (topo) e da barra de navegação (base) ao padding
// original da view, para nada ficar escondido atrás delas.
fun View.reservarEspacoDasBarras(topo: Boolean = true, base: Boolean = true) {
    val inicioOriginal = paddingStart
    val topoOriginal = paddingTop
    val fimOriginal = paddingEnd
    val baseOriginal = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        view.setPaddingRelative(
            inicioOriginal,
            topoOriginal + if (topo) barras.top else 0,
            fimOriginal,
            baseOriginal + if (base) barras.bottom else 0
        )
        insets
    }
}
