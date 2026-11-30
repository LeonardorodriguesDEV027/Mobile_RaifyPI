package com.example.tcc_raify

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// Lista os registros de uma tela de cadastro: o primeiro campo preenchido vira o título
// e os demais aparecem como "Rótulo: valor".
class RegistroAdapter(private val campos: List<Campo>) :
    RecyclerView.Adapter<RegistroAdapter.ViewHolder>() {

    private var registros: List<Repositorio.Registro> = emptyList()

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val titulo: TextView = view.findViewById(R.id.tvTituloRegistro)
        val detalhes: TextView = view.findViewById(R.id.tvDetalhesRegistro)
        val aviso: TextView = view.findViewById(R.id.tvAvisoRegistro)
    }

    fun atualizar(novos: List<Repositorio.Registro>) {
        registros = novos
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_registro, parent, false))

    override fun getItemCount() = registros.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val registro = registros[position]
        val preenchidos = campos.mapNotNull { campo ->
            registro.getString(campo.chave)?.takeIf { it.isNotBlank() }?.let { campo to valorExibido(campo, it) }
        }

        val contexto = holder.itemView.context
        holder.titulo.text = preenchidos.firstOrNull()?.second ?: contexto.getString(R.string.comum_traco)
        holder.detalhes.text = preenchidos.drop(1).joinToString("\n") { (campo, valor) ->
            contexto.getString(R.string.cadastro_campo_valor, contexto.getString(campo.rotulo), valor)
        }
        holder.detalhes.visibility = if (preenchidos.size > 1) View.VISIBLE else View.GONE

        val aviso = when {
            registro.pendente -> contexto.getString(R.string.cadastro_pendente)
            registro.getString("autor") == "suporte" -> contexto.getString(R.string.cadastro_resposta_suporte)
            else -> null
        }
        holder.aviso.text = aviso
        holder.aviso.visibility = if (aviso != null) View.VISIBLE else View.GONE
    }

    private fun valorExibido(campo: Campo, valor: String) =
        if (campo.tipo == TipoCampo.DATA) Formatos.dataParaExibir(valor) else valor
}
