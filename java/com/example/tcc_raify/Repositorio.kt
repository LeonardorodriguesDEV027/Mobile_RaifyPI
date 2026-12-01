package com.example.tcc_raify

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONArray
import org.json.JSONObject

// Onde os cadastros são guardados.
// MODO_LOCAL = true  -> salva só no celular (sem login no Firebase), bom para demonstração.
// MODO_LOCAL = false -> usa Firebase Auth + Firestore, no mesmo formato do site (Web_RaifyPI).
object Repositorio {

    const val MODO_LOCAL = false

    // dados: todos os campos como texto (números do Firestore já convertidos)
    data class Registro(
        val id: String,
        val dados: Map<String, String>,
        val criadoEm: Long,
        val pendente: Boolean = false
    ) {
        fun getString(chave: String): String? = dados[chave]
    }

    private const val PREFS_LOCAL = "RaifyDadosLocais"

    // uid de quem está usando: no modo local é o e-mail digitado no login
    fun usuarioAtual(context: Context): String? =
        if (MODO_LOCAL) {
            context.getSharedPreferences("RaifyPrefs", Context.MODE_PRIVATE).getString("email_usuario", null)
        } else {
            FirebaseAuth.getInstance().currentUser?.uid
        }

    // dados aceita String e Number (o site grava valores numéricos como número).
    // ok recebe o id do documento criado.
    fun salvar(
        context: Context, colecao: String, uid: String, dados: Map<String, Any>,
        ok: (String) -> Unit, erro: (String) -> Unit
    ) {
        if (MODO_LOCAL) {
            salvarLocal(context, colecao, uid, dados)
            ok(System.currentTimeMillis().toString())
            return
        }

        val doc = HashMap<String, Any>(dados)
        doc["usuarioUid"] = uid
        doc["criadoEm"] = FieldValue.serverTimestamp()
        doc["atualizadoEm"] = FieldValue.serverTimestamp()
        FirebaseFirestore.getInstance().collection(colecao).add(doc)
            .addOnSuccessListener { ref -> ok(ref.id) }
            .addOnFailureListener { e -> erro(e.message ?: context.getString(R.string.repo_erro_desconhecido)) }
    }

    private fun salvarLocal(context: Context, colecao: String, uid: String, dados: Map<String, Any>) {
        val prefs = context.getSharedPreferences(PREFS_LOCAL, Context.MODE_PRIVATE)
        val lista = JSONArray(prefs.getString(colecao, "[]"))
        val obj = JSONObject()
        dados.forEach { (k, v) -> obj.put(k, v) }
        obj.put("usuarioUid", uid)
        obj.put("criadoEm", System.currentTimeMillis())
        lista.put(obj)
        prefs.edit().putString(colecao, lista.toString()).apply()
    }

    // Devolve os registros do usuário, mais recentes primeiro
    fun listar(
        context: Context, colecao: String, uid: String,
        ok: (List<Registro>) -> Unit, erro: (String) -> Unit
    ) {
        if (MODO_LOCAL) {
            ok(listarLocal(context, colecao, uid))
            return
        }

        // Ordenado no app para não exigir índice composto (usuarioUid + criadoEm)
        FirebaseFirestore.getInstance().collection(colecao).whereEqualTo("usuarioUid", uid).get()
            .addOnSuccessListener { resultado ->
                val registros = resultado.documents.map { doc ->
                    Registro(
                        doc.id,
                        paraTexto(context, doc.data.orEmpty()),
                        doc.getTimestamp("criadoEm")?.toDate()?.time ?: System.currentTimeMillis(),
                        doc.metadata.hasPendingWrites()
                    )
                }
                ok(registros.sortedByDescending { it.criadoEm })
            }
            .addOnFailureListener { e -> erro(e.message ?: context.getString(R.string.repo_erro_desconhecido)) }
    }

    private fun listarLocal(context: Context, colecao: String, uid: String): List<Registro> {
        val lista = JSONArray(context.getSharedPreferences(PREFS_LOCAL, Context.MODE_PRIVATE).getString(colecao, "[]"))
        return (0 until lista.length()).map { lista.getJSONObject(it) }
            .filter { it.optString("usuarioUid") == uid }
            .map { obj ->
                val dados = obj.keys().asSequence()
                    .filter { it != "criadoEm" }
                    .associateWith { obj.optString(it) }
                Registro(obj.optLong("criadoEm").toString(), dados, obj.optLong("criadoEm"))
            }
            .sortedByDescending { it.criadoEm }
    }

    // Mantém textos e números; ignora listas, mapas e datas internas (criadoEm etc.)
    private fun paraTexto(context: Context, dados: Map<String, Any?>): Map<String, String> =
        dados.mapNotNull { (chave, valor) ->
            when (valor) {
                is String -> chave to valor
                is Number -> chave to Formatos.numeroParaTexto(valor)
                is Boolean -> chave to context.getString(if (valor) R.string.repo_sim else R.string.repo_nao)
                else -> null
            }
        }.toMap()

    // Busca várias coleções; devolve null se todas falharem
    fun listarVarias(
        context: Context, colecoes: List<String>, uid: String,
        ok: (Map<String, List<Registro>>?) -> Unit
    ) {
        val resultado = mutableMapOf<String, List<Registro>>()
        var faltam = colecoes.size
        var falhas = 0
        val concluir = {
            faltam--
            if (faltam == 0) ok(if (falhas == colecoes.size) null else resultado)
        }
        for (colecao in colecoes) {
            listar(context, colecao, uid,
                ok = { resultado[colecao] = it; concluir() },
                erro = { resultado[colecao] = emptyList(); falhas++; concluir() }
            )
        }
    }
}
