package com.pclauncher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun shq(s: String) = "'" + s.replace("'", "'\\''") + "'"

object Root {
    var has by mutableStateOf<Boolean?>(null)
    fun sh(cmd: String): String = try {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor(); out
    } catch (e: Exception) { "" }
    suspend fun su(cmd: String): String = withContext(Dispatchers.IO) { sh(cmd) }
    suspend fun init() { if (has == null) has = su("id").contains("uid=0") }
}
