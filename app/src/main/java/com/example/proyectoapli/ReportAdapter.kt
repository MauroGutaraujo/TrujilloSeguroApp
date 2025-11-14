package com.example.proyectoapli

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class ReportAdapter(
    private val onItemClick: (ReportItem) -> Unit // ✅ Callback para manejar clics
) : ListAdapter<ReportItem, ReportAdapter.ReportViewHolder>(ReportDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReportViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_report, parent, false)
        return ReportViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: ReportViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ReportViewHolder(
        itemView: View,
        private val onItemClick: (ReportItem) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val tipoText: TextView = itemView.findViewById(R.id.tv_tipo_incidente)
        private val detallesText: TextView = itemView.findViewById(R.id.tv_detalles)
        private val direccionText: TextView = itemView.findViewById(R.id.tv_direccion)
        private val fechaText: TextView = itemView.findViewById(R.id.tv_fecha)
        private val estadoText: TextView = itemView.findViewById(R.id.tv_estado)
        private val cardView: CardView? = itemView.findViewById(R.id.card_container)

        private var currentReport: ReportItem? = null

        init {
            // ✅ Manejar clics en toda la tarjeta
            itemView.setOnClickListener {
                currentReport?.let { onItemClick(it) }
            }
        }

        fun bind(report: ReportItem) {
            currentReport = report

            tipoText.text = "Tipo: ${report.tipo}"
            detallesText.text = "Detalles: ${report.detalles}"
            direccionText.text = "Dirección: ${report.direccion}"
            fechaText.text = "Fecha: ${report.fecha}"
            estadoText.text = "Nivel: ${report.urgencia.uppercase()}"

            // 🔹 Colorear tarjeta según urgencia
            when (report.urgencia.lowercase()) {
                "urgente" -> {
                    cardView?.setCardBackgroundColor(Color.parseColor("#FFCDD2")) // rojo claro
                    estadoText.setTextColor(Color.parseColor("#D32F2F")) // texto rojo oscuro
                }
                "no_urgente" -> {
                    cardView?.setCardBackgroundColor(Color.parseColor("#C8E6C9")) // verde claro
                    estadoText.setTextColor(Color.parseColor("#388E3C")) // texto verde oscuro
                }
                else -> {
                    cardView?.setCardBackgroundColor(Color.parseColor("#ECEFF1")) // gris claro
                    estadoText.setTextColor(Color.parseColor("#455A64")) // texto gris
                }
            }
        }
    }

    class ReportDiffCallback : DiffUtil.ItemCallback<ReportItem>() {
        override fun areItemsTheSame(oldItem: ReportItem, newItem: ReportItem): Boolean {
            return oldItem.detalles == newItem.detalles && oldItem.fecha == newItem.fecha
        }

        override fun areContentsTheSame(oldItem: ReportItem, newItem: ReportItem): Boolean {
            return oldItem == newItem
        }
    }
}
