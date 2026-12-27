package com.tourterrain.septante30

import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class MeasureAdapter(
    private var items: List<MeasureItem>,
    // Mode coverflow : cartes de largeur fixe dans une rangée horizontale
    // par pilier, au lieu de la liste verticale pleine largeur.
    private val coverflow: Boolean = false,
    private val coverflowCardWidthPx: Int = 0,
    private val getEntry: (String) -> DayEntry,
    private val onDelta: (MeasureItem, Boolean, Int) -> Unit,
    private val onCycleStatus: (MeasureItem) -> Unit,
    private val onEditItem: (MeasureItem) -> Unit
) : RecyclerView.Adapter<MeasureAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val cardRoot: LinearLayout = v.findViewById(R.id.cardRoot)
        val ivIllustration: ItemIllustrationView = v.findViewById(R.id.ivItemIllustration)
        val tvBadge: TextView = v.findViewById(R.id.tvItemBadge)
        val tvTitle: TextView = v.findViewById(R.id.tvItemTitle)
        val tvMeta: TextView = v.findViewById(R.id.tvItemMeta)
        val tvStatusChip: TextView = v.findViewById(R.id.tvStatusChip)
        val btnEdit: TextView = v.findViewById(R.id.btnEditItem)

        val tvActionsCount: TextView = v.findViewById(R.id.tvActionsCount)
        val btnActionsMinus: TextView = v.findViewById(R.id.btnActionsMinus)
        val btnActionsPlus: TextView = v.findViewById(R.id.btnActionsPlus)
        val tallyActions: TallyView = v.findViewById(R.id.tallyActions)

        val tvConstatsCount: TextView = v.findViewById(R.id.tvConstatsCount)
        val btnConstatsMinus: TextView = v.findViewById(R.id.btnConstatsMinus)
        val btnConstatsPlus: TextView = v.findViewById(R.id.btnConstatsPlus)
        val tallyConstats: TallyView = v.findViewById(R.id.tallyConstats)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_measure_card, parent, false)
        if (coverflow) {
            val density = parent.context.resources.displayMetrics.density
            view.layoutParams = RecyclerView.LayoutParams(
                coverflowCardWidthPx,
                (300 * density).toInt()
            ).apply {
                marginStart = (6 * density).toInt()
                marginEnd = (6 * density).toInt()
                bottomMargin = 0
            }
        }
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val entry = getEntry(item.id)
        val status = ThresholdEvaluator.evaluate(item, entry)

        holder.tvBadge.text = "${item.number} • ${item.pillar}"
        val badgeBg = GradientDrawable().apply {
            cornerRadius = 24f
            setColor(pillarColor(item.pillar))
        }
        holder.tvBadge.background = badgeBg

        holder.ivIllustration.scene = ItemIllustrationView.sceneFor(item)
        holder.ivIllustration.accent = pillarColor(item.pillar)
        holder.ivIllustration.contentDescription = "Illustration : ${item.title}"

        holder.tvTitle.text = item.title
        holder.tvTitle.maxLines = if (coverflow) 3 else Int.MAX_VALUE
        holder.tvTitle.ellipsize =
            if (coverflow) android.text.TextUtils.TruncateAt.END else null
        val metaParts = mutableListOf(shortCat(item.category))
        if (item.orangeThreshold.isNotEmpty()) metaParts.add("🟠 ${item.orangeThreshold}")
        if (item.redThreshold.isNotEmpty()) metaParts.add("🔴 ${item.redThreshold}")
        holder.tvMeta.text = metaParts.joinToString("  •  ")

        // Card border & 70/30 visual convention (underlined Orange, circled [Red])
        when (status) {
            ThresholdEvaluator.STATUS_RED -> {
                holder.cardRoot.setBackgroundResource(R.drawable.bg_card_red)
                holder.tvStatusChip.text = if (entry.manualStatus == "AUTO") "[ROUGE]" else "[ROUGE*]"
                holder.tvStatusChip.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.chip_red_text))
                holder.tvStatusChip.setBackgroundResource(R.drawable.bg_badge_circle_red)
            }
            ThresholdEvaluator.STATUS_ORANGE -> {
                holder.cardRoot.setBackgroundResource(R.drawable.bg_card_orange)
                holder.tvStatusChip.text = if (entry.manualStatus == "AUTO") "ORANGE" else "ORANGE*"
                holder.tvStatusChip.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.chip_orange_text))
                holder.tvStatusChip.setBackgroundResource(R.drawable.bg_badge_orange)
            }
            else -> {
                holder.cardRoot.setBackgroundResource(R.drawable.bg_card)
                holder.tvStatusChip.text = if (entry.manualStatus == "AUTO") "AUTO" else "OK"
                holder.tvStatusChip.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.text_secondary))
                holder.tvStatusChip.setBackgroundResource(R.drawable.bg_pill_off)
            }
        }

        // Format counts with 70/30 convention (underlined for Orange, [X] for Red)
        applyCountStyle(holder.tvActionsCount, entry.actions, status)
        applyCountStyle(holder.tvConstatsCount, entry.constats, status)

        holder.tallyActions.strokeColor = ContextCompat.getColor(holder.itemView.context, R.color.tally_action_text)
        holder.tallyActions.count = entry.actions

        holder.tallyConstats.strokeColor = ContextCompat.getColor(holder.itemView.context, R.color.tally_constat_text)
        holder.tallyConstats.count = entry.constats

        holder.btnActionsPlus.setOnClickListener { onDelta(item, true, 1) }
        holder.tallyActions.setOnClickListener { onDelta(item, true, 1) }
        holder.btnActionsMinus.setOnClickListener { onDelta(item, true, -1) }

        holder.btnConstatsPlus.setOnClickListener { onDelta(item, false, 1) }
        holder.tallyConstats.setOnClickListener { onDelta(item, false, 1) }
        holder.btnConstatsMinus.setOnClickListener { onDelta(item, false, -1) }

        holder.tvStatusChip.setOnClickListener { onCycleStatus(item) }
        holder.btnEdit.setOnClickListener { onEditItem(item) }
    }

    private fun applyCountStyle(tv: TextView, count: Int, status: String) {
        tv.paintFlags = tv.paintFlags and Paint.UNDERLINE_TEXT_FLAG.inv()
        when {
            status == ThresholdEvaluator.STATUS_RED && count > 0 -> {
                tv.text = "[$count]"
                tv.setTextColor(ContextCompat.getColor(tv.context, R.color.count_red_text))
            }
            status == ThresholdEvaluator.STATUS_ORANGE && count > 0 -> {
                tv.text = count.toString()
                tv.paintFlags = tv.paintFlags or Paint.UNDERLINE_TEXT_FLAG
                tv.setTextColor(ContextCompat.getColor(tv.context, R.color.count_orange_text))
            }
            else -> {
                tv.text = count.toString()
                tv.setTextColor(ContextCompat.getColor(tv.context, R.color.text_primary))
            }
        }
    }

    fun pillarColor(p: String): Int = when (p) {
        "S" -> 0xFF219653.toInt()
        "Q" -> 0xFF2F80ED.toInt()
        "C" -> 0xFFD97706.toInt()
        "D" -> 0xFF8E44AD.toInt()
        "H" -> 0xFF00838F.toInt()
        else -> 0xFF546E7A.toInt()
    }

    private fun shortCat(cat: String): String = when {
        cat.contains("BUREAU", true) -> "Bureau"
        cat.contains("INCONTOURNABLE", true) -> "Incontournable"
        cat.contains("SPECIFIQUE", true) -> "Spécifique"
        else -> "Variable"
    }

    override fun getItemCount(): Int = items.size

    fun update(newItems: List<MeasureItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}
