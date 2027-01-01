package com.example.game

import android.content.Context

class ScoreStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getBestScore(mode: GameMode): Int =
        prefs.getInt(keyForMode(mode), 0)

    fun saveBestScore(mode: GameMode, score: Int): Boolean {
        val current = getBestScore(mode)
        if (score > current) {
            prefs.edit().putInt(keyForMode(mode), score).apply()
            return true
        }
        return false
    }

    fun isSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND, true)
    fun setSoundEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_SOUND, enabled).apply()

    fun isHapticsEnabled(): Boolean = prefs.getBoolean(KEY_HAPTICS, true)
    fun setHapticsEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()

    private fun keyForMode(mode: GameMode): String =
        if (mode == GameMode.EASY_FLAT) KEY_BEST_EASY else KEY_BEST_3D

    companion object {
        private const val PREFS_NAME = "tetris_3d_prefs"
        private const val KEY_BEST_EASY = "best_score_easy"
        private const val KEY_BEST_3D = "best_score_3d"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
    }
}
