package com.example.tcc_raify

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class activity_telainicial : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_telainicial)
        // A foto continua atrás da barra de status; só o painel de baixo desvia da barra de navegação
        findViewById<android.view.View>(R.id.cardInferior).reservarEspacoDasBarras(topo = false)

        // Botão "Já tenho conta" -> tela de escolha
        findViewById<android.view.View>(R.id.btnLogin).setOnClickListener {
            startActivity(Intent(this, activity_telaescolha::class.java))
        }

        //Botão "Sou novo por aqui" -> tela de cadastro
        findViewById<android.view.View>(R.id.btnCadastro).setOnClickListener {
            startActivity(Intent(this, activity_telacadastro::class.java))
        }
    }
}