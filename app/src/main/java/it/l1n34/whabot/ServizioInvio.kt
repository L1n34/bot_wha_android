package it.l1n34.whabot

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Serve solo alla modalita' automatica: quando WhatsApp mostra la chat con il messaggio
 * gia' scritto, questo servizio preme il pulsante di invio e poi torna indietro.
 */
class ServizioInvio : AccessibilityService() {

    private var ultimaAzione = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        Ponte.servizioVivo = true
    }

    override fun onDestroy() {
        Ponte.servizioVivo = false
        super.onDestroy()
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!Ponte.automaticoAttivo) return
        if (event?.packageName != "com.whatsapp") return
        // evito di premere due volte per la stessa schermata
        val ora = System.currentTimeMillis()
        if (ora - ultimaAzione < 1200) return

        val radice = rootInActiveWindow ?: return
        val invio = trovaInvio(radice)
        if (invio == null) return

        ultimaAzione = ora
        val premuto = premi(invio)
        if (premuto) {
            Ponte.ultimoInviato = System.currentTimeMillis()
            // lascio a WhatsApp il tempo di mandarlo, poi torno all'app
            Thread {
                Thread.sleep(1500)
                performGlobalAction(GLOBAL_ACTION_BACK)
            }.start()
        } else {
            Ponte.ultimoErrore = "non riesco a premere il pulsante di invio"
        }
    }

    /** Cerca il pulsante di invio prima per id, poi per descrizione in piu' lingue. */
    private fun trovaInvio(radice: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        radice.findAccessibilityNodeInfosByViewId("com.whatsapp:id/send")
            ?.firstOrNull { it.isVisibleToUser }?.let { return it }
        return cerca(radice) { nodo ->
            val d = (nodo.contentDescription ?: "").toString().lowercase()
            nodo.isVisibleToUser && (d == "invia" || d == "send" || d.startsWith("invia") || d.startsWith("send"))
        }
    }

    private fun cerca(nodo: AccessibilityNodeInfo?, test: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (nodo == null) return null
        if (test(nodo)) return nodo
        for (i in 0 until nodo.childCount) {
            val trovato = cerca(nodo.getChild(i), test)
            if (trovato != null) return trovato
        }
        return null
    }

    /** Preme il nodo, o il primo antenato che accetta il clic. */
    private fun premi(nodo: AccessibilityNodeInfo): Boolean {
        var n: AccessibilityNodeInfo? = nodo
        var livelli = 0
        while (n != null && livelli < 5) {
            if (n.isClickable && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            n = n.parent
            livelli++
        }
        return false
    }
}
