package com.yassine.desktoplauncher.apps

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.TextView
import com.yassine.desktoplauncher.R
import com.yassine.desktoplauncher.util.Prefs

object NotesWindowContent {

    fun create(
        context: Context,
        noteId: Int,
        prefs: Prefs,
        onOpenNewNote: () -> Unit
    ): View {
        val view = LayoutInflater.from(context).inflate(R.layout.window_notes, null, false)
        val editor = view.findViewById<EditText>(R.id.notesEditor)
        val status = view.findViewById<TextView>(R.id.notesStatus)
        val newBtn = view.findViewById<TextView>(R.id.notesNewBtn)
        val clearBtn = view.findViewById<TextView>(R.id.notesClearBtn)

        editor.setText(prefs.getNoteText(noteId))
        editor.setSelection(editor.text.length)

        editor.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                prefs.saveNoteText(noteId, s?.toString() ?: "")
                status.text = context.getString(R.string.note_saved)
            }
        })

        newBtn.setOnClickListener { onOpenNewNote() }
        clearBtn.setOnClickListener {
            editor.setText("")
            prefs.saveNoteText(noteId, "")
        }
        return view
    }
}
