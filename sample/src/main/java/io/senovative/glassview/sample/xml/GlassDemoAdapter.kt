package io.senovative.glassview.sample.xml

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import io.senovative.glassview.sample.DemoItem
import io.senovative.glassview.sample.R

/**
 * Drives the XML demo list: a header card (plain layout + buttons) followed by a long run of
 * frosted [io.senovative.glassview.sdk.view.GlassCardView] rows that scroll behind the floating
 * glass surfaces.
 */
class GlassDemoAdapter(initialItems: List<DemoItem>) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var items: List<DemoItem> = initialItems

    /** Replace the displayed rows (e.g. with a filtered subset from the search field). */
    @SuppressLint("NotifyDataSetChanged")
    fun submit(newItems: List<DemoItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int = if (position == 0) TYPE_HEADER else TYPE_CARD

    override fun getItemCount(): Int = items.size + 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(inflater.inflate(R.layout.item_glass_header, parent, false))
        } else {
            CardHolder(inflater.inflate(R.layout.item_glass_card, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is CardHolder) {
            val item = items[position - 1]
            holder.title.text = item.title
            holder.subtitle.text = item.subtitle
        }
    }

    private class HeaderHolder(view: View) : RecyclerView.ViewHolder(view)

    private class CardHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.title)
        val subtitle: TextView = view.findViewById(R.id.subtitle)
    }

    private companion object {
        const val TYPE_HEADER = 0
        const val TYPE_CARD = 1
    }
}
