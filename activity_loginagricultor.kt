package com.example.tcc_raify

import android.content.Context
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
import com.google.firebase.firestore.FirebaseFirestore


class activity_loginagricultor : AppCompatActivity() {
    private lateinit var edtEmail: EditText
    private lateinit var edtSenha: EditText
    private lateinit var btnEntrar: MaterialButton
    private lateinit var txtEsqueciSenha: TextView
    private lateinit var btnVoltar: LinearLayout

    private val PREFS_NAME = "RaifyPrefs"

    // A mesma tela serve para produtor e agrônomo (vem da tela de escolha)
    private val tipoEsperado: String by lazy { intent.getStringExtra(EXTRA_TIPO) ?: "produtor" }

    companion object {
        const val EXTRA_TIPO = "tipo_login"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loginagricultor)

        /// Referências dos elementos da tela
        edtEmail = findViewById(R.id.edtEmail)
        edtSenha = findViewById(R.id.edtSenha)
        btnEntrar = findViewById(R.id.btnEntrar)
        txtEsqueciSenha = findViewById(R.id.txtEsqueciSenha)
        btnVoltar = findViewById(R.id.btnVoltar)

        carregarDadosSalvos()

        // Botão Voltar
        btnVoltar.setOnClickListener {
            finish()
        }

        // Esqueci minha senha
        txtEsqueciSenha.setOnClickListener {
            val intent = Intent(this, VerificarEmail::class.java)
            startActivity(intent)
        }

        //Botão Entrar
        btnEntrar.setOnClickListener {
            val email = edtEmail.text.toString().trim()
            val senha = edtSenha.text.toString()

            if (validarCampos(email, senha)) {
                entrar(email, senha)
            }
        }
    }

    private fun entrar(email: String, senha: String) {
        // Modo local (demonstração): entra direto, sem conferir no Firebase
        if (Repositorio.MODO_LOCAL) {
            salvarNomeUsuario(email, null, tipoEsperado)
            irParaDashboard()
            return
        }

        btnEntrar.isEnabled = false
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, senha)
            .addOnSuccessListener { resultado ->
                val uid = resultado.user?.uid
                if (uid == null) recusarLogin(getString(R.string.login_erro_generico)) else conferirPerfil(uid, email)
            }
            .addOnFailureListener { e ->
                btnEntrar.isEnabled = true
                val mensagem = when (e) {
                    is FirebaseAuthInvalidUserException -> getString(R.string.login_conta_desativada)
                    is FirebaseAuthInvalidCredentialsException -> getString(R.string.login_credenciais_invalidas)
                    is FirebaseNetworkException -> getString(R.string.erro_sem_internet)
                    else -> getString(R.string.login_erro_entrar, e.message.orEmpty())
                }
                Toast.makeText(this, mensagem, Toast.LENGTH_LONG).show()
            }
    }

    // Mesmas regras do site (api.login): precisa ter perfil em usuarios/{uid},
    // não pode estar BLOQUEADO e agrônomo precisa estar aprovado
    private fun conferirPerfil(uid: String, email: String) {
        FirebaseFirestore.getInstance().collection("usuarios").document(uid).get()
            .addOnSuccessListener { perfil ->
                if (!perfil.exists()) {
                    recusarLogin(getString(R.string.login_sem_perfil))
                    return@addOnSuccessListener
                }
                val tipo = normalizarTipo(perfil.getString("tipoUsuario"))
                val motivo = when {
                    perfil.getString("status") == "BLOQUEADO" -> getString(R.string.login_bloqueado)
                    tipo == "agronomo" && perfil.getBoolean("aprovado") == false -> getString(R.string.login_aguardando_aprovacao)
                    else -> null
                }
                if (motivo != null) {
                    recusarLogin(motivo)
                    return@addOnSuccessListener
                }
                val nome = perfil.getString("nomeCompleto") ?: perfil.getString("nome")
                salvarNomeUsuario(email, nome, tipo)
                irParaDashboard()
            }
            .addOnFailureListener { e -> recusarLogin(getString(R.string.login_erro_perfil, e.message.orEmpty())) }
    }

    // Igual ao site (roleHome): o tipo da conta decide a área aberta, não o cartão escolhido.
    // Qualquer valor que não seja agrônomo ou admin (ex.: "agricultor") é tratado como produtor.
    private fun normalizarTipo(tipo: String?): String =
        when (tipo?.trim()?.lowercase()) {
            "agronomo" -> "agronomo"
            "admin" -> "admin"
            else -> "produtor"
        }

    private fun recusarLogin(mensagem: String) {
        FirebaseAuth.getInstance().signOut()
        btnEntrar.isEnabled = true
        Toast.makeText(this, mensagem, Toast.LENGTH_LONG).show()
    }

    private fun validarCampos(email: String, senha: String): Boolean {
        // função para validar os "inputs" na senha e email
        if (email.isEmpty()) {
            edtEmail.error = getString(R.string.comum_informe_email)
            edtEmail.requestFocus()
            return false
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()){
            edtEmail.error = getString(R.string.comum_email_invalido)
            edtEmail.requestFocus()
            return false
        }
        if (senha.isEmpty()) {
            edtSenha.error = getString(R.string.comum_informe_senha)
            edtSenha.requestFocus()
            return false
        }
        if (senha.length < 6) {
            edtSenha.error = getString(R.string.comum_senha_minima)
            edtSenha.requestFocus()
            return false
        }
        return true
    }
    private fun irParaDashboard() {
        val intent = Intent(this, Sessao.telaInicial(this))
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    // Sem nome no perfil, usa a parte antes do @ (enzo@gmail.com -> Enzo)
    private fun salvarNomeUsuario(email: String, nomePerfil: String?, tipo: String) {
        val nome = nomePerfil?.takeIf { it.isNotBlank() }?.substringBefore(" ")
            ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
        Sessao.salvar(this, nome, email, tipo)
    }

    // -- Lembrar de mim (SharedPreferences) --
    private fun salvarDados(email: String, senha: String) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
    private fun limparDadosSalvos() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
    private fun carregarDadosSalvos() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lembrar = prefs.getBoolean("lembrar", false)
        if (lembrar) {
            edtEmail.setText(prefs.getString("email", ""))
            edtSenha.setText(prefs.getString("senha", ""))
        }
    }
}