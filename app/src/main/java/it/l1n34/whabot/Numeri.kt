package it.l1n34.whabot

/** Una voce da contattare: un numero di telefono oppure il link di un gruppo. */
sealed class Voce {
    abstract val riferimento: String
    data class Numero(override val riferimento: String, val numero: String) : Voce()
    data class Gruppo(override val riferimento: String, val url: String) : Voce()
}

/** Riconoscimento del tipo di riga, prima ancora di sapere se e' valida o no. */
private val RE_GRUPPO = Regex("^https://chat\\.whatsapp\\.com/\\S+", RegexOption.IGNORE_CASE)

object Numeri {
    /**
     * Normalizza un numero. Serve il prefisso internazionale: +39... oppure 0039...
     * Senza prefisso restituisce stringa vuota: il numero non va inviato.
     */
    fun normalizza(grezzo: String?): String {
        val s = (grezzo ?: "").replace(Regex("[^\\d+]"), "")
        return when {
            s.startsWith("+") -> s.drop(1).replace(Regex("\\D"), "")
            s.startsWith("00") -> s.drop(2).replace(Regex("\\D"), "")
            else -> ""
        }
    }

    /** Spiega a parole perche' un numero non va bene. */
    fun motivo(grezzo: String?): String {
        val t = (grezzo ?: "").trim()
        if (t.replace(Regex("\\D"), "").isEmpty()) return "non e' un numero"
        val s = t.replace(Regex("[^\\d+]"), "")
        if (!s.startsWith("+") && !s.startsWith("00"))
            return "manca il prefisso internazionale (scrivi +39 ... oppure 0039 ...)"
        return "numero troppo corto"
    }

    fun valido(numero: String) = numero.length >= 8

    /** true se la riga e' il link d'invito di un gruppo WhatsApp. */
    fun eGruppo(riga: String) = RE_GRUPPO.containsMatchIn(riga.trim())

    fun urlGruppo(riga: String): String = RE_GRUPPO.find(riga.trim())?.value ?: riga.trim()

    /** Risultato della lettura di un elenco: cosa inviare e cosa e' stato scartato. */
    data class Esito(
        val daInviare: List<Voce>,
        val doppioni: Int,
        val nonValidi: Int,
        val giaFatti: Int,
        val avvisi: List<String>,
    )

    /**
     * Chiave univoca di una voce, usata per il registro "gia' fatti" e per i doppioni
     * dentro la stessa lista.
     */
    private fun chiave(v: Voce): String = when (v) {
        is Voce.Numero -> "numero:${v.numero}"
        is Voce.Gruppo -> "gruppo:${v.url}"
    }

    /**
     * Prende righe grezze (una per voce) e prepara l'elenco. Ogni riga puo' essere un
     * numero di telefono (col prefisso internazionale) oppure il link di un gruppo
     * (chat.whatsapp.com/...). [fatti] sono le voci gia' inviate, da saltare.
     */
    fun prepara(righe: List<String>, fatti: Set<String>, etichetta: (Int) -> String): Esito {
        val daInviare = mutableListOf<Voce>()
        val visti = mutableSetOf<String>()
        val avvisi = mutableListOf<String>()
        var doppioni = 0
        var nonValidi = 0
        var giaFatti = 0

        righe.forEachIndexed { i, riga ->
            if (riga.isBlank()) return@forEachIndexed
            val ref = etichetta(i)

            val voce: Voce = if (eGruppo(riga)) {
                Voce.Gruppo(ref, urlGruppo(riga))
            } else {
                val numero = normalizza(riga)
                if (numero.isEmpty() || !valido(numero)) {
                    nonValidi++
                    avvisi += "$ref: ${motivo(riga)} -> ${riga.trim()}"
                    return@forEachIndexed
                }
                Voce.Numero(ref, numero)
            }

            val k = chiave(voce)
            if (!visti.add(k)) { doppioni++; return@forEachIndexed }
            if (fatti.contains(k)) { giaFatti++; return@forEachIndexed }
            daInviare += voce
        }
        return Esito(daInviare, doppioni, nonValidi, giaFatti, avvisi)
    }

    /** Separa un testo incollato: una voce per riga. */
    fun righeDaTesto(testo: String): List<String> =
        testo.split(Regex("[\\r\\n]+")).map { it.trim() }.filter { it.isNotEmpty() }
}
