package com.valentinesgarage

import android.app.Application
import com.google.firebase.FirebaseApp

class ValentinesGarageApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
    }
}
