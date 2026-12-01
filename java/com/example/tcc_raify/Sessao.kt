package com.example.tcc_raify

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import com.google.firebase.auth.FirebaseAuth

// Dados do usuário logado e ações comuns do cabeçalho (perfil, notificações, sair)
object Sessao {

    private const val PREFS = "RaifyPrefs"

    fun nome(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("nome_usuario", null)

    fun email(context: Context): String =
        FirebaseAuth.getInstance().currentUser?.email
            ?: context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("email_usuario", null)
            ?: ""

    fun tipo(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("tipo_usuario", null) ?: "produtor"

    // Agrônomo tem dashboard próprio; produtor e admin usam o do produtor
    fun telaInicial(context: Context): Class<out Activity> =
        if (tipo(context) == "agronomo") AgronomoDashboardActivity::class.java
        else activity_teladashboard::class.java

    fun salvar(context: Context, nome: String, email: String, tipo: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("nome_usuario", nome)
            .putString("email_usuario", email)
            .putString("tipo_usuario", tipo)
            .apply()
    }

    fun sair(activity: Activity) {
        FirebaseAuth.getInstance().signOut()
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove("nome_usuario").remove("email_usuario").remove("tipo_usuario").apply()
        val intent = Intent(activity, activity_telainicial::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        activity.startActivity(intent)
        activity.finish()
    }

    fun mostrarPerfil(activity: Activity) {
        val tipo = when (tipo(activity)) {
            "agronomo" -> activity.getString(R.string.sessao_tipo_agronomo)
            "admin", "Admin", "ADMIN" -> activity.getString(R.string.sessao_tipo_admin)
            else -> activity.getString(R.string.sessao_tipo_produtor)
        }
        AlertDialog.Builder(activity)
            .setTitle(nome(activity) ?: activity.getString(R.string.perfil))
            .setMessage(activity.getString(R.string.sessao_perfil_mensagem, email(activity), tipo))
            .setPositiveButton(R.string.sessao_fechar, null)
            .setNegativeButton(R.string.sair) { _, _ -> sair(activity) }
            .show()
    }

    fun mostrarNotificacoes(activity: Activity) {
        AlertDialog.Builder(activity)
            .setTitle(R.string.comum_notificacoes)
            .setMessage(R.string.sessao_notificacoes_mensagem)
            .setPositiveButton(R.string.comum_ok, null)
            .show()
    }
}
