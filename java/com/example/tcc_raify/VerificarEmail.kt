package com.example.tcc_raify

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.appcompat.app.AlertDialog
import com.google.android.material.button.MaterialButton
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth

class VerificarEmail : AppCompatActivity() {

    private lateinit var edtEmail: EditText
    private lateinit var btnEnviarCodigo: MaterialButton
    private lateinit var btnVoltar: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_verificar_email)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Referências dos elementos da tela
        edtEmail = findViewById(R.id.edtEmail)
        btnEnviarCodigo = findViewById(R.id.btnEnviarCodigo)
        btnVoltar = findViewById(R.id.btnVoltar)

        // Clique no botão "Enviar o código"
        btnEnviarCodigo.setOnClickListener {
            val email = edtEmail.text.toString().trim()

            if (email.isEmpty()) {
                Toast.makeText(this, R.string.verificar_digite_email, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, R.string.verificar_email_valido, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            enviarLinkRedefinicao(email)
        }

        // Clique no botão "Voltar para o Login"
        btnVoltar.setOnClickListener {
            finish()
        }
    }

    // O próprio Firebase Auth envia o e-mail com o link para criar uma nova senha
    // (não precisa de Cloud Function nem de usuário logado)
    private fun enviarLinkRedefinicao(email: String) {
        btnEnviarCodigo.isEnabled = false
        FirebaseAuth.getInstance().setLanguageCode("pt")
        FirebaseAuth.getInstance().sendPasswordResetEmail(email)
            .addOnCompleteListener { tarefa ->
                btnEnviarCodigo.isEnabled = true
                if (!tarefa.isSuccessful && tarefa.exception is FirebaseNetworkException) {
                    Toast.makeText(this, R.string.erro_sem_internet, Toast.LENGTH_LONG).show()
                    return@addOnCompleteListener
                }
                // Mesma mensagem com ou sem conta, para não revelar quais e-mails estão cadastrados
                AlertDialog.Builder(this)
                    .setTitle(R.string.verificar_titulo_dialogo)
                    .setMessage(getString(R.string.verificar_mensagem_dialogo, email))
                    .setPositiveButton(R.string.verificar_voltar_login) { _, _ -> finish() }
                    .setCancelable(false)
                    .show()
            }
    }
}