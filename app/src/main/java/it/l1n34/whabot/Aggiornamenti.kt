package it.l1n34.whabot

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Controlla su GitHub se esiste una versione piu' recente di quella installata. */
object Aggiornamenti {

    private const val REPO = "L1n34/bot_wha_android"

    data class Nuova(val versione: String, val pagina: String, val note: String)

    /** Restituisce la versione nuova, oppure null se sei gia' aggiornato o non c'e' rete. */
    fun controlla(versioneAttuale: String): Nuova? = try {
        val c = (URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "WhatsAppBot")
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            if (c.responseCode != 200) {
                null
            } else {
                val j = JSONObject(c.inputStream.bufferedReader().readText())
                val tag = j.optString("tag_name").removePrefix("v").removePrefix("V")
                if (tag.isNotEmpty() && piuRecente(tag, versioneAttuale))
                    Nuova(tag, j.optString("html_url"), j.optString("body").take(400))
                else null
            }
        } finally {
            c.disconnect()
        }
    } catch (e: Exception) {
        null
    }

    /** true se a e' piu' recente di b, confrontando numeri tipo 1.2.3 */
    fun piuRecente(a: String, b: String): Boolean {
        val pa = a.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        for (i in 0 until 3) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
