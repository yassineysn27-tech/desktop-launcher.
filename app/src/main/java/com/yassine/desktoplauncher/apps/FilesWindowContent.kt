package com.yassine.desktoplauncher.apps

import android.content.Context
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import com.yassine.desktoplauncher.R
import java.io.File
import java.text.DecimalFormat

object FilesWindowContent {

    fun create(context: Context): View {
        val view = LayoutInflater.from(context).inflate(R.layout.window_files, null, false)
        val pathText = view.findViewById<TextView>(R.id.filesPathText)
        val listView = view.findViewById<ListView>(R.id.filesListView)
        val emptyText = view.findViewById<TextView>(R.id.filesEmptyText)
        val upBtn = view.findViewById<TextView>(R.id.filesUpBtn)
        val internalBtn = view.findViewById<TextView>(R.id.filesInternalBtn)
        val downloadsBtn = view.findViewById<TextView>(R.id.filesDownloadsBtn)
        val docsBtn = view.findViewById<TextView>(R.id.filesDocsBtn)

        val sizeFmt = DecimalFormat("0.#")
        var currentDir: File = context.filesDir
        var currentItems: List<File> = emptyList()

        fun formatSize(bytes: Long): String = when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${sizeFmt.format(bytes / 1024.0)} KB"
            else -> "${sizeFmt.format(bytes / (1024.0 * 1024.0))} MB"
        }

        fun loadDir(dir: File) {
            currentDir = dir
            pathText.text = dir.absolutePath
            val list = try {
                dir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
            currentItems = list
            if (list.isEmpty()) {
                emptyText.visibility = View.VISIBLE
                listView.visibility = View.GONE
            } else {
                emptyText.visibility = View.GONE
                listView.visibility = View.VISIBLE
                listView.adapter = object : ArrayAdapter<File>(context, 0, list) {
                    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                        val row = convertView ?: LayoutInflater.from(context).inflate(
                            android.R.layout.simple_list_item_2,
                            parent,
                            false
                        )
                        val file = getItem(position)!!
                        val title = row.findViewById<TextView>(android.R.id.text1)
                        val sub = row.findViewById<TextView>(android.R.id.text2)
                        title.setTextColor(context.getColor(R.color.text_primary))
                        sub.setTextColor(context.getColor(R.color.text_muted))
                        title.textSize = 13f
                        sub.textSize = 11f
                        title.text = if (file.isDirectory) "📁 ${file.name}" else "📄 ${file.name}"
                        sub.text = if (file.isDirectory) "مجلد" else formatSize(file.length())
                        return row
                    }
                }
            }
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            val target = currentItems.getOrNull(position) ?: return@setOnItemClickListener
            if (target.isDirectory) {
                loadDir(target)
            } else {
                Toast.makeText(
                    context,
                    "${target.name} (${formatSize(target.length())})",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        upBtn.setOnClickListener {
            val parent = currentDir.parentFile
            if (parent != null && parent.canRead()) {
                loadDir(parent)
            }
        }

        internalBtn.setOnClickListener {
            loadDir(context.getExternalFilesDir(null) ?: context.filesDir)
        }
        downloadsBtn.setOnClickListener {
            loadDir(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS))
        }
        docsBtn.setOnClickListener {
            loadDir(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS))
        }

        // Seed a helpful readme inside app's internal files folder if empty
        val welcomeFile = File(context.filesDir, "README.txt")
        if (!welcomeFile.exists()) {
            try {
                welcomeFile.writeText("مرحباً بك في مدير الملفات العائم لسطح المكتب.")
            } catch (_: Exception) {
            }
        }

        loadDir(context.filesDir)
        return view
    }
}
