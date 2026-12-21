package com.tourterrain.septante30

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class CommentAdapter(
    private var items: List<CommentNote>,
    private val onDelete: (CommentNote) -> Unit
) : RecyclerView.Adapter<CommentAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val colorBar: View = v.findViewById(R.id.viewColorBar)
        val tvMeta: TextView = v.findViewById(R.id.tvCommentMeta)
        val tvText: TextView = v.findViewById(R.id.tvCommentText)
        val btnDelete: TextView = v.findViewById(R.id.btnDeleteComment)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_comment_card, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val note = items[position]
        val (barColor, label) = when (note.color) {
            "YELLOW" -> 0xFFF2C94C.toInt() to "JAUNE • À (re)vérifier"
            "ORANGE" -> 0xFFF2994A.toInt() to "ORANGE • Sujet rituel"
            "RED" -> 0xFFEB5757.toInt() to "ROUGE /!\\ • URGENCE"
            else -> 0xFF27AE60.toInt() to "VERT • Mémo"
        }
        holder.colorBar.setBackgroundColor(barColor)
        holder.tvMeta.text = "$label  •  ${note.time}"
        holder.tvText.text = note.text
        holder.btnDelete.setOnClickListener { onDelete(note) }
    }

    override fun getItemCount(): Int = items.size

    fun update(newItems: List<CommentNote>) {
        items = newItems
        notifyDataSetChanged()
    }
}
