package com.example.tcc_raify

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

class activity_loginagronomo : AppCompatActivity() {
    private lateinit var edtEmail: EditText
    private lateinit var edtSenha: EditText
    private lateinit var btnEntrar: MaterialButton
    private lateinit var txtEsqueciSenha: TextView
    private lateinit var btnVoltar: LinearLayout

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loginagronomo)

        auth = FirebaseAuth.getInstance()

        edtEmail = findViewById(R.id.edtEmailAgronomo)
        edtSenha = findViewById(R.id.edtSenhaAgronomo)
        btnEntrar = findViewById(R.id.btnEntrarAgronomo)
        txtEsqueciSenha = findViewById(R.id.txtEsqueciSenhaAgronomo)
        btnVoltar = findViewById(R.id.btnVoltarAgronomo)

        btnVoltar.setOnClickListener { finish() }

        txtEsqueciSenha.setOnClickListener {
            startActivity(Intent(this, VerificarEmail::class.java))
        }

        btnEntrar.setOnClickListener {
            val email = edtEmail.text.toString().trim()
            val senha = edtSenha.text.toString().trim()

            if (validarCampos(email, senha)) {
                fazerLogin(email, senha)
            }
        }
    }

    // Se o usuário já estiver logado, pula direto para a tela inicial
    override fun onStart() {
        super.onStart()
        if (auth.currentUser != null) {
            irParaDashboard()
        }
    }

    private fun fazerLogin(email: String, senha: String) {
        btnEntrar.isEnabled = false // evita cliques duplos

        auth.signInWithEmailAndPassword(email, senha)
            .addOnCompleteListener(this) { task ->
                btnEntrar.isEnabled = true

                if (task.isSuccessful) {
                    irParaDashboard()
                } else {
                    when (task.exception) {
                        is FirebaseAuthInvalidUserException,
                        is FirebaseAuthInvalidCredentialsException ->
                            Toast.makeText(this, "E-mail ou senha incorretos", Toast.LENGTH_LONG).show()
                        is FirebaseNetworkException ->
                            Toast.makeText(this, "Sem conexão com a internet", Toast.LENGTH_LONG).show()
                        else ->
                            Toast.makeText(this, "Erro ao entrar. Tente novamente", Toast.LENGTH_LONG).show()
                    }
                }
            }
    }

    private fun validarCampos(email: String, senha: String): Boolean {
        if (email.isEmpty()) {
            edtEmail.error = "Informe o e-mail"
            edtEmail.requestFocus()
            return false
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.error = "E-mail inválido"
            edtEmail.requestFocus()
            return false
        }
        if (senha.isEmpty()) {
            edtSenha.error = "Informe a senha"
            edtSenha.requestFocus()
            return false
        }
        if (senha.length < 8) {
            edtSenha.error = "A senha deve ter no mínimo 8 caracteres"
            edtSenha.requestFocus()
            return false
        }
        return true
    }

    private fun irParaDashboard() {
        val intent = Intent(this, activity_telainicial::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}