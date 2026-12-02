package it.l1n34.whabot

/**
 * Punto di incontro tra il servizio di accessibilita' e l'app.
 * Il servizio non puo' parlare direttamente con la schermata, quindi lascia qui i segnali.
 */
object Ponte {
    /** true quando il bot sta lavorando in modalita' automatica. */
    @Volatile var automaticoAttivo: Boolean = false

    /** Impostato dal servizio quando ha premuto invio. */
    @Volatile var ultimoInviato: Long = 0L

    /** Impostato dal servizio se non trova il pulsante di invio. */
    @Volatile var ultimoErrore: String? = null

    /** Il servizio e' in esecuzione. */
    @Volatile var servizioVivo: Boolean = false

    /**
     * Testo da scrivere nella casella del composer prima di premere invio: usato solo per
     * i gruppi, il cui link d'invito non porta un messaggio gia' precompilato come accade
     * invece per un numero aperto con wa.me/<numero>?text=.... Null quando non c'e' niente
     * da scrivere (caso normale: numero singolo, testo gia' nella casella).
     */
    @Volatile var messaggioDaScrivere: String? = null

    fun azzera() {
        ultimoInviato = 0L
        ultimoErrore = null
        messaggioDaScrivere = null
    }
}
