package com.syahrul.gamebooster

import kotlin.system.exitProcess

/** Runs inside Shizuku with shell privileges. */
class UserService : IUserService.Stub() {
    override fun destroy() { exitProcess(0) }
    override fun exec(cmd: String): String {
        return try {
            val p = ProcessBuilder("sh", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val out = p.inputStream.bufferedReader().use { it.readText() }
            p.waitFor()
            out.trim()
        } catch (e: Exception) { "ERROR: ${e.message}" }
    }
}
