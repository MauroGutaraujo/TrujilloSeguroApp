package com.example.proyectoapli

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.proyectoapli.models.Message

class MessageAdapter(
    private val messages: MutableList<Message>,
    private val currentUserId: String
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val TYPE_ME_TEXT = 1
    private val TYPE_OTHER_TEXT = 2
    private val TYPE_ALERT_URGENT = 3
    private val TYPE_ALERT_NORMAL = 4
    private val TYPE_ME_IMAGE = 5
    private val TYPE_OTHER_IMAGE = 6
    private val TYPE_VIDEO = 7
    private val TYPE_LOCATION = 8

    override fun getItemViewType(position: Int): Int {
        val msg = messages[position]

        return when (msg.tipo) {
            "urgente" -> TYPE_ALERT_URGENT
            "no_urgente" -> TYPE_ALERT_NORMAL
            "video" -> TYPE_VIDEO
            "ubicacion" -> TYPE_LOCATION
            "imagen" -> if (msg.usuario_uid == currentUserId) TYPE_ME_IMAGE else TYPE_OTHER_IMAGE
            else -> if (msg.usuario_uid == currentUserId) TYPE_ME_TEXT else TYPE_OTHER_TEXT
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)

        return when (viewType) {

            TYPE_ME_TEXT ->
                MeTextViewHolder(inflater.inflate(R.layout.item_chat_me, parent, false))

            TYPE_OTHER_TEXT ->
                OtherTextViewHolder(inflater.inflate(R.layout.item_chat_other, parent, false))

            TYPE_ME_IMAGE ->
                MeImageViewHolder(inflater.inflate(R.layout.item_chat_me_image, parent, false))

            TYPE_OTHER_IMAGE ->
                OtherImageViewHolder(inflater.inflate(R.layout.item_chat_other_image, parent, false))

            TYPE_VIDEO ->
                VideoViewHolder(inflater.inflate(R.layout.item_chat_video_other, parent, false))

            TYPE_LOCATION ->
                LocationViewHolder(inflater.inflate(R.layout.item_chat_location, parent, false))

            TYPE_ALERT_URGENT ->
                AlertUrgentViewHolder(inflater.inflate(R.layout.item_chat_alert_urgent, parent, false))

            TYPE_ALERT_NORMAL ->
                AlertNormalViewHolder(inflater.inflate(R.layout.item_chat_alert_normal, parent, false))

            else -> throw IllegalArgumentException("Tipo desconocido en MessageAdapter")
        }
    }

    override fun getItemCount(): Int = messages.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = messages[position]

        when (holder) {
            is MeTextViewHolder -> holder.bind(msg)
            is OtherTextViewHolder -> holder.bind(msg)
            is MeImageViewHolder -> holder.bind(msg)
            is OtherImageViewHolder -> holder.bind(msg)
            is VideoViewHolder -> holder.bind(msg)
            is LocationViewHolder -> holder.bind(msg)
            is AlertUrgentViewHolder -> holder.bind(msg)
            is AlertNormalViewHolder -> holder.bind(msg)
        }
    }

    // ---------------------------------------------------------
    //                    TEXTO    (YO)
    // ---------------------------------------------------------
    class MeTextViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txt = itemView.findViewById<TextView>(R.id.txt_message_me)
        private val time = itemView.findViewById<TextView>(R.id.txt_time_me)

        fun bind(msg: Message) {
            txt.text = msg.mensaje
            msg.fecha_envio?.let {
                time.text = android.text.format.DateFormat.format("hh:mm a", it.toDate())
            }
        }
    }

    // ---------------------------------------------------------
    //                   TEXTO (OTRO)
    // ---------------------------------------------------------
    class OtherTextViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val user = itemView.findViewById<TextView>(R.id.txt_user_name)
        private val txt = itemView.findViewById<TextView>(R.id.txt_message_other)
        private val time = itemView.findViewById<TextView>(R.id.txt_time_other)

        fun bind(msg: Message) {
            user.text = msg.usuario_nombre
            txt.text = msg.mensaje

            msg.fecha_envio?.let {
                time.text = android.text.format.DateFormat.format("hh:mm a", it.toDate())
            }
        }
    }

    // ---------------------------------------------------------
    //                 IMÁGENES (YO)
    // ---------------------------------------------------------
    class MeImageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val img = itemView.findViewById<ImageView>(R.id.img_message_me)
        private val time = itemView.findViewById<TextView>(R.id.txt_time_me_image)

        fun bind(msg: Message) {
            Glide.with(itemView.context)
                .load(msg.imagenUrl)
                .into(img)

            msg.fecha_envio?.let {
                time.text = android.text.format.DateFormat.format("hh:mm a", it.toDate())
            }
        }
    }

    // ---------------------------------------------------------
    //                IMÁGENES (OTRO)
    // ---------------------------------------------------------
    class OtherImageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val user = itemView.findViewById<TextView>(R.id.txt_user_name_other_image)
        private val img = itemView.findViewById<ImageView>(R.id.img_message_other)
        private val time = itemView.findViewById<TextView>(R.id.txt_time_other_image)

        fun bind(msg: Message) {
            user.text = msg.usuario_nombre

            Glide.with(itemView.context)
                .load(msg.imagenUrl)
                .into(img)

            msg.fecha_envio?.let {
                time.text = android.text.format.DateFormat.format("hh:mm a", it.toDate())
            }
        }
    }

    // ---------------------------------------------------------
    //                     VIDEO
    // ---------------------------------------------------------
    class VideoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val thumb = itemView.findViewById<ImageView>(R.id.img_video_thumbnail)
        private val btn = itemView.findViewById<TextView>(R.id.btn_play_video)

        fun bind(msg: Message) {
            Glide.with(itemView.context).load(msg.mensaje).into(thumb)

            btn.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(msg.mensaje))
                itemView.context.startActivity(intent)
            }
        }
    }

    // ---------------------------------------------------------
    //                     UBICACIÓN
    // ---------------------------------------------------------
    class LocationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val link = itemView.findViewById<TextView>(R.id.txt_location_link)

        fun bind(msg: Message) {
            link.text = "📍 Abrir ubicación en Maps"
            link.setOnClickListener {
                val url = "https://maps.google.com/?q=${msg.latitud},${msg.longitud}"
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                itemView.context.startActivity(intent)
            }
        }
    }

    // ---------------------------------------------------------
    //                     ALERTA URGENTE
    // ---------------------------------------------------------
    class AlertUrgentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txt = itemView.findViewById<TextView>(R.id.txt_alert_text)
        fun bind(msg: Message) {
            txt.text = "🚨 URGENTE: ${msg.mensaje}"
        }
    }

    // ---------------------------------------------------------
    //                     ALERTA NORMAL
    // ---------------------------------------------------------
    class AlertNormalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txt = itemView.findViewById<TextView>(R.id.txt_alert_text)
        fun bind(msg: Message) {
            txt.text = "⚠️ ${msg.mensaje}"
        }
    }
}
