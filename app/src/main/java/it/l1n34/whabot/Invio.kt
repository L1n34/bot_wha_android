package it.l1n34.whabot

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder

object Invio {

    /** true se sul telefono c'e' WhatsApp. */
    fun whatsappInstallato(ctx: Context): Boolean = try {
        ctx.packageManager.getPackageInfo("com.whatsapp", 0)
        true
    } catch (e: Exception) {
        false
    }

    /**
     * Apre la chat del numero con il messaggio gia' scritto nella casella.
     * Non invia: in modalita' automatica ci pensa il servizio, in quella a un tocco l'utente.
     */
    fun apriChat(ctx: Context, numero: String, messaggio: String) {
        val testo = URLEncoder.encode(messaggio, "UTF-8").replace("+", "%20")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$numero?text=$testo")).apply {
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    }

    /**
     * Apre la chat di un gruppo tramite il suo link d'invito. A differenza di un numero,
     * il link di un gruppo non accetta un messaggio precompilato nell'URL: la chat si apre
     * vuota e il testo va scritto a parte (vedi [scriviEInvia] nel servizio di accessibilita'
     * per la modalita' automatica; nella modalita' a un tocco lo scrive l'utente).
     */
    fun apriGruppo(ctx: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    }

    /** Porta l'utente alla schermata dove si accende il servizio di accessibilita'. */
    fun apriImpostazioniAccessibilita(ctx: Context) {
        ctx.startActivity(
            Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun apriLink(ctx: Context, url: String) {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
