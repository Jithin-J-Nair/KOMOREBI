package com.komorebi.japan

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.komorebi.japan.data.Store
import com.komorebi.japan.ui.KomorebiRoot

class KomorebiApp : Application()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val deepLink = intent?.data?.lastPathSegment
        setContent { KomorebiRoot(Store(applicationContext), deepLink) }
    }
}
