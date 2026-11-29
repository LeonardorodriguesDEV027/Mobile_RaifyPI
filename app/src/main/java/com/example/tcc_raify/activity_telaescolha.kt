package com.example.tcc_raify

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class activity_telaescolha : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_telaescolha)

        val btnVoltar = findViewById<android.widget.LinearLayout>(R.id.btnVoltar)
        val cardAgricultor = findViewById<android.widget.LinearLayout>(R.id.cardAgricultor)
        val cardAgronomo = findViewById<android.widget.LinearLayout>(R.id.cardAgronomo)

        // Botão Voltar da tela
        btnVoltar.setOnClickListener { voltarParaInicio() }

        // Botão/gesto de voltar do celular
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                voltarParaInicio()
            }
        })

        cardAgricultor.setOnClickListener {
            startActivity(Intent(this, activity_loginagricultor::class.java))
        }

        cardAgronomo.setOnClickListener {
            startActivity(Intent(this, activity_loginagronomo::class.java))
        }
    }

    private fun voltarParaInicio() {
        val intent = Intent(this, activity_telainicial::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        startActivity(intent)
        finish()
    }
}