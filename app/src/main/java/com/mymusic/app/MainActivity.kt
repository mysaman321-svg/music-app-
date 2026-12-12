package com.mymusic.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private lateinit var store: Store
    private lateinit var holder: PlayerHolder
    private var granted by mutableStateOf(false)

    private val audioPerm: String = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { updateGranted() }

    private fun has(p: String): Boolean =
        ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    private fun updateGranted() {
        granted = has(audioPerm)
    }

    private fun askPermissions() {
        val wanted = ArrayList<String>()
        wanted.add(audioPerm)
        if (Build.VERSION.SDK_INT >= 33) wanted.add(Manifest.permission.POST_NOTIFICATIONS)
        val need = wanted.filter { !has(it) }
        if (need.isNotEmpty()) permLauncher.launch(need.toTypedArray())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        store = Store(this)
        holder = PlayerHolder(applicationContext, store)
        updateGranted()
        holder.connect()
        AppSettings.load(applicationContext)
        Haptics.load(this)
        MelodyAccount.load(applicationContext)
        setContent {
            WelcomeGate {
                SettingsDrawer {
                    MelodyApp(holder, store, granted) { askPermissions() }
                }
            }
        }
        askPermissions()
    }

    override fun onDestroy() {
        holder.release()
        super.onDestroy()
    }
}
