package com.valentinesgarage

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.valentinesgarage.data.local.AppDatabase
import timber.log.Timber

class ValentinesGarageApp : Application() {

    /** Lazily initialised Room database — available process-wide. */
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)

        val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build()
        FirebaseFirestore.getInstance().firestoreSettings = settings

        Timber.plant(Timber.DebugTree())
    }
}
