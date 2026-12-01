package com.example.tcc_raify

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class Splash1Activity : AppCompatActivity() {

    private val SPLASH_DELAY = 2000L // 2 segundos

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash1)

        Handler(Looper.getMainLooper()).postDelayed({
            // Quem já entrou antes continua logado (o Firebase Auth guarda a sessão)
            val logado = FirebaseAuth.getInstance().currentUser != null && Sessao.nome(this) != null
            val destino = if (logado) Sessao.telaInicial(this) else activity_telainicial::class.java
            startActivity(Intent(this, destino))
            finish()
        }, SPLASH_DELAY)
    }
}
