package com.yassine.desktoplauncher.apps

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.yassine.desktoplauncher.R
import com.yassine.desktoplauncher.model.AppEntry

class AppsAdapter(
    private val onLaunchNormal: (AppEntry) -> Unit,
    private val onLaunchFreeform: (AppEntry) -> Unit,
    private val onLongPressPin: (AppEntry) -> Unit
) : RecyclerView.Adapter<AppsAdapter.AppViewHolder>() {

    private var items: List<AppEntry> = emptyList()

    fun submitList(newItems: List<AppEntry>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app_row, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val entry = items[position]
        holder.icon.setImageDrawable(entry.icon)
        holder.name.text = entry.label
        holder.itemView.setOnClickListener { onLaunchNormal(entry) }
        holder.freeformBtn.setOnClickListener { onLaunchFreeform(entry) }
        holder.itemView.setOnLongClickListener {
            onLongPressPin(entry)
            true
        }
    }

    override fun getItemCount(): Int = items.size

    class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.appRowIcon)
        val name: TextView = view.findViewById(R.id.appRowName)
        val freeformBtn: View = view.findViewById(R.id.btnLaunchFreeform)
    }
}
