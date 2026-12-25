package com.argentum.tuner

import java.io.BufferedReader
import java.io.IOException

/** Never infer success from an empty stream or wait for EOF after the exit marker. */
internal object AdbResult {
    private const val MISSING = "ADB: stream closed sin confirmación. Revisa la conexión y el Registro."
    fun read(reader: BufferedReader): Cmd {
        val response = StringBuilder()
        try {
            while (response.length < 1048576) {
                val line = reader.readLine() ?: break
                val at = line.lastIndexOf("__rc=")
                val rc = if (at >= 0) line.substring(at + 5).trim().toIntOrNull() else null
                if (rc != null) {
                    response.append(line.substring(0,at))
                    return Cmd(rc == 0, response.toString().trim())
                }
                response.appendLine(line)
            }
        } catch (e: IOException) {
            if (e.message?.contains("stream closed", true) != true) return Cmd(false, "Error de lectura ADB: ${e.message.orEmpty().take(96)}")
        }
        return Cmd(false, MISSING)
    }
}
