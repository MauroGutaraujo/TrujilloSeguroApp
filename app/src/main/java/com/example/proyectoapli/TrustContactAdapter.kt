package com.example.proyectoapli

import android.app.AlertDialog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.proyectoapli.models.TrustContact
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class TrustContactAdapter :
    ListAdapter<TrustContact, TrustContactAdapter.VH>(DIFF) {

    object DIFF : DiffUtil.ItemCallback<TrustContact>() {
        override fun areItemsTheSame(a: TrustContact, b: TrustContact) = a.uid == b.uid
        override fun areContentsTheSame(a: TrustContact, b: TrustContact) = a == b
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val nombre: TextView = view.findViewById(R.id.tv_nombre)
        val telefono: TextView = view.findViewById(R.id.tv_telefono)
        val relacion: TextView = view.findViewById(R.id.tv_relacion)
        val email: TextView = view.findViewById(R.id.tv_email)
        val btnEliminar: Button = view.findViewById(R.id.btn_eliminar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val contacto = getItem(position)
        holder.nombre.text = contacto.nombre
        holder.telefono.text = "Teléfono: ${contacto.telefono}"
        holder.relacion.text = "Relación: ${contacto.relacion}"
        holder.email.text = "Correo: ${contacto.email}"

        holder.btnEliminar.setOnClickListener {
            AlertDialog.Builder(holder.itemView.context)
                .setTitle("Eliminar contacto")
                .setMessage("¿Deseas eliminar a ${contacto.nombre}?")
                .setPositiveButton("Sí") { _, _ ->
                    eliminarContacto(contacto, holder)
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    private fun eliminarContacto(contacto: TrustContact, holder: VH) {
        val db = FirebaseFirestore.getInstance()
        val auth = FirebaseAuth.getInstance()
        val userId = auth.currentUser?.uid ?: return

        db.collection("usuarios")
            .document(userId)
            .collection("circulos_confianza")
            .document(contacto.uid)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(holder.itemView.context, "Contacto eliminado", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(holder.itemView.context, "Error al eliminar", Toast.LENGTH_SHORT).show()
            }
    }
}
