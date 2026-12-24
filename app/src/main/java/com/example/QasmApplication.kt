package com.example

import android.app.Application
import com.example.data.QasmRepository
import com.example.data.local.QasmDatabase
import com.example.worker.SafarReminderWorker

class QasmApplication : Application() {
    val database: QasmDatabase by lazy { QasmDatabase.getInstance(this) }
    val repository: QasmRepository by lazy { QasmRepository(database) }

    override fun onCreate() {
        super.onCreate()
        SafarReminderWorker.ensureNotificationChannel(this)
    }
}
