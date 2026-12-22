package com.yassine.desktoplauncher.apps

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yassine.desktoplauncher.R
import com.yassine.desktoplauncher.model.AppEntry

object AppsWindowContent {

    fun create(
        context: Context,
        appsProvider: () -> List<AppEntry>,
        onLaunchNormal: (AppEntry) -> Unit,
        onLaunchFreeform: (AppEntry) -> Unit,
        onTogglePin: (AppEntry) -> Unit
    ): View {
        val view = LayoutInflater.from(context).inflate(R.layout.window_apps, null, false)
        val searchInput = view.findViewById<EditText>(R.id.appsSearchInput)
        val recycler = view.findViewById<RecyclerView>(R.id.appsWindowRecycler)
        val emptyText = view.findViewById<TextView>(R.id.appsWindowEmpty)

        val adapter = AppsAdapter(onLaunchNormal, onLaunchFreeform, onTogglePin)
        recycler.layoutManager = LinearLayoutManager(context)
        recycler.adapter = adapter

        fun applyFilter(query: String) {
            val all = appsProvider()
            val q = query.trim().lowercase()
            val filtered = if (q.isEmpty()) all else all.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
            adapter.submitList(filtered)
            emptyText.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
            recycler.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
        }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                applyFilter(s?.toString() ?: "")
            }
        })

        applyFilter("")
        return view
    }
}
