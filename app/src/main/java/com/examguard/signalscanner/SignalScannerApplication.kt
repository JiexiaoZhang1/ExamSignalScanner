package com.examguard.signalscanner

import android.app.Application
import com.examguard.signalscanner.data.AppDatabase
import com.examguard.signalscanner.data.SignalRepository
import com.examguard.signalscanner.scanner.SignalScanner

class SignalScannerApplication : Application() {
    val repository: SignalRepository by lazy {
        SignalRepository(
            context = this,
            dao = AppDatabase.get(this).signalDao(),
            scanner = SignalScanner(this)
        )
    }
}
