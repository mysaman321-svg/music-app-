package com.mymusic.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// App-wide settings. Screens update as soon as a value changes.
object AppSettings {
    val styleState = mutableIntStateOf(0)
    var style by styleState
    val themeState = mutableIntStateOf(0)
    var theme by themeState
    val paletteState = mutableIntStateOf(0)
    var palette by paletteState
    var motion by mutableStateOf(true)
    var recordSpeed by mutableFloatStateOf(1f)
    var blur by mutableStateOf(true)
    var rounding by mutableFloatStateOf(28f)
    var lyricsStyle by mutableIntStateOf(0)
    var insta by mutableStateOf("")

    private var prefs: SharedPreferences? = null

    fun load(context: Context) {
        val p = context.getSharedPreferences("player_ui", 0)
        prefs = p
        style = p.getInt("style", 0)
        motion = p.getBoolean("motion", true)
        recordSpeed = p.getFloat("recordSpeed", 1f)
        blur = p.getBoolean("blur", true)
        rounding = p.getFloat("rounding", 28f)
        lyricsStyle = p.getInt("lyricsStyle", 0)
        theme = p.getInt("theme", 0)
        insta = p.getString("insta", "") ?: ""
        palette = p.getInt("palette", 0)
    }

    fun save() {
        prefs?.edit()
            ?.putInt("style", style)
            ?.putBoolean("motion", motion)
            ?.putFloat("recordSpeed", recordSpeed)
            ?.putBoolean("blur", blur)
            ?.putFloat("rounding", rounding)
            ?.putInt("lyricsStyle", lyricsStyle)
            ?.putInt("theme", theme)
            ?.putString("insta", insta)
            ?.putInt("palette", palette)
            ?.apply()
    }

    fun reset() {
        style = 0
        motion = true
        recordSpeed = 1f
        blur = true
        rounding = 28f
        lyricsStyle = 0
        theme = 0
        palette = 0
        save()
    }
}
