package com.example.tcc_raify

import android.os.Bundle
import android.util.Patterns
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class activity_telacadastro : AppCompatActivity() {

    companion object {
        private const val TENTATIVAS_PERFIL = 3
        private const val ESPERA_RETRY_MS = 700L
    }

    private lateinit var edtNomeCompletoCadastro: EditText
    private lateinit var edtEmailCadastro: EditText
    private lateinit var edtTelefoneCadastro: EditText
    private lateinit var edtSenhaCadastro: EditText
    private lateinit var edtConfirmarSenhaCadastro: EditText
    private lateinit var btnCadastrar: MaterialButton
    private lateinit var btnVoltarCadastro: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_tela_cadastro)
        // Reserva espaço para as barras do sistema e para o teclado
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom)
            insets
        }

        // Referencias dos elementos da tela
        edtNomeCompletoCadastro = findViewById(R.id.edtNomeCompletoCadastro)
        edtEmailCadastro = findViewById(R.id.edtEmailCadastro)
        edtTelefoneCadastro = findViewById(R.id.edtTelefoneCadastro)
        edtSenhaCadastro = findViewById(R.id.edtSenhaCadastro)
        edtConfirmarSenhaCadastro = findViewById(R.id.edtConfirmarSenhaCadastro)
        btnCadastrar = findViewById(R.id.btnCadastrar)
        btnVoltarCadastro = findViewById(R.id.btnVoltarCadastro)

        // Botão Voltar -> voltar para a tela tela de Login
        btnVoltarCadastro.setOnClickListener {
            finish() // fecha a tela de cadastro e volta para a anterior (Login)
        }
        // Botão Cadastrar
        btnCadastrar.setOnClickListener {
            val nomeCadastro = edtNomeCompletoCadastro.text.toString().trim()
            val emailCadastro = edtEmailCadastro.text.toString().trim()
            val telefoneCadastro = edtTelefoneCadastro.text.toString().trim()
            val senhaCadastro = edtSenhaCadastro.text.toString().trim()
            val condfirmarSenhaCadastro = edtConfirmarSenhaCadastro.text.toString().trim()

            if (validarCampos(nomeCadastro, emailCadastro, telefoneCadastro, senhaCadastro, condfirmarSenhaCadastro)) {
                cadastrar(nomeCadastro, emailCadastro, telefoneCadastro, senhaCadastro)
            }
        }
    }

    // Cria a conta no Firebase Auth e o perfil em usuarios/{uid}, no mesmo formato do site
    // (as regras só aceitam tipoUsuario produtor/agronomo e status ATIVO no cadastro)
    private fun cadastrar(nome: String, email: String, telefone: String, senha: String) {
        // Agrônomo entra como "aguardando aprovação"; um admin libera depois (aprovado = true)
        val agronomo = findViewById<RadioGroup>(R.id.rgTipoCadastro).checkedRadioButtonId == R.id.rbAgronomo
        val mensagemSucesso = if (agronomo) R.string.conta_criada_agronomo else R.string.conta_criada_produtor

        // Modo local (demonstração): não cria conta no Firebase
        if (Repositorio.MODO_LOCAL) {
            Toast.makeText(this, mensagemSucesso, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        btnCadastrar.isEnabled = false
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, senha)
            .addOnSuccessListener { resultado ->
                val usuario = resultado.user ?: return@addOnSuccessListener falhaCadastro(getString(R.string.login_erro_generico))
                usuario.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(nome).build())
                val perfil = hashMapOf(
                    "nomeCompleto" to nome,
                    "email" to email.lowercase(),
                    "telefone" to telefone,
                    "cpf" to "",
                    "crea" to "",
                    "tipoUsuario" to if (agronomo) "agronomo" else "produtor",
                    "status" to "ATIVO",
                    "aprovado" to !agronomo,
                    "criadoEm" to FieldValue.serverTimestamp(),
                    "atualizadoEm" to FieldValue.serverTimestamp()
                )
                salvarPerfil(usuario, perfil, TENTATIVAS_PERFIL) {
                    FirebaseAuth.getInstance().signOut()
                    Toast.makeText(this, mensagemSucesso, Toast.LENGTH_LONG).show()
                    finish()
                }
            }
            .addOnFailureListener { e ->
                falhaCadastro(when (e) {
                    is FirebaseAuthUserCollisionException -> getString(R.string.conta_email_em_uso)
                    is FirebaseAuthWeakPasswordException -> getString(R.string.conta_senha_fraca)
                    is FirebaseNetworkException -> getString(R.string.erro_sem_internet)
                    else -> getString(R.string.conta_erro, e.message.orEmpty())
                })
            }
    }

    // Logo após criar a conta o login pode levar um instante para valer nas regras do
    // Firestore; tenta de novo algumas vezes. Se não der, apaga a conta para o e-mail
    // não ficar "preso" sem perfil (mesmo comportamento do site).
    private fun salvarPerfil(usuario: FirebaseUser, perfil: Map<String, Any>, tentativas: Int, aoSalvar: () -> Unit) {
        FirebaseFirestore.getInstance().collection("usuarios").document(usuario.uid).set(perfil)
            .addOnSuccessListener { aoSalvar() }
            .addOnFailureListener { e ->
                if (tentativas > 1) {
                    btnCadastrar.postDelayed({ salvarPerfil(usuario, perfil, tentativas - 1, aoSalvar) }, ESPERA_RETRY_MS)
                } else {
                    usuario.delete()
                    falhaCadastro(getString(R.string.conta_erro, e.message.orEmpty()))
                }
            }
    }

    private fun falhaCadastro(mensagem: String) {
        btnCadastrar.isEnabled = true
        Toast.makeText(this, mensagem, Toast.LENGTH_LONG).show()
    }

    // Para na primeira regra que falhar, marcando o campo correspondente
    private fun validarCampos(
        nomeCadastro: String,
        emailCadastro: String,
        telefoneCadastro: String,
        senhaCadastro: String,
        confirmarSenhaCadastro: String
    ): Boolean =
        exigir(edtNomeCompletoCadastro, nomeCadastro.isNotEmpty(), R.string.conta_informe_nome) &&
        exigir(edtEmailCadastro, emailCadastro.isNotEmpty(), R.string.comum_informe_email) &&
        exigir(edtEmailCadastro, Patterns.EMAIL_ADDRESS.matcher(emailCadastro).matches(), R.string.comum_email_invalido) &&
        exigir(edtTelefoneCadastro, telefoneCadastro.isNotEmpty(), R.string.conta_informe_telefone) &&
        exigir(edtSenhaCadastro, senhaCadastro.isNotEmpty(), R.string.comum_informe_senha) &&
        exigir(edtSenhaCadastro, senhaCadastro.length >= 6, R.string.comum_senha_minima) &&
        exigir(edtConfirmarSenhaCadastro, confirmarSenhaCadastro.isNotEmpty(), R.string.conta_confirme_senha) &&
        exigir(edtConfirmarSenhaCadastro, senhaCadastro == confirmarSenhaCadastro, R.string.comum_senhas_nao_coincidem)

    private fun exigir(campo: EditText, valido: Boolean, @StringRes mensagem: Int): Boolean {
        if (!valido) {
            campo.error = getString(mensagem)
            campo.requestFocus()
        }
        return valido
    }
}
