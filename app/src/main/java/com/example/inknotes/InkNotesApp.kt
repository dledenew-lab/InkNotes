package com.example.inknotes

import android.app.Application
import com.example.inknotes.data.AppDatabase

class InkNotesApp : Application() {
    val database by lazy { AppDatabase.get(this) }
}
