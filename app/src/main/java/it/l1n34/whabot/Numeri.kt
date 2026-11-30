package it.l1n34.whabot

/** Un numero da contattare, con l'origine da cui e' stato letto. */
data class Contatto(val riferimento: String, val numero: String)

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

    /** Risultato della lettura di un elenco: cosa inviare e cosa e' stato scartato. */
    data class Esito(
        val daInviare: List<Contatto>,
        val doppioni: Int,
        val nonValidi: Int,
        val giaFatti: Int,
        val avvisi: List<String>,
    )

    /**
     * Prende righe grezze (una per numero) e prepara l'elenco.
     * [fatti] sono i numeri gia' inviati, da saltare.
     */
    fun prepara(righe: List<String>, fatti: Set<String>, etichetta: (Int) -> String): Esito {
        val daInviare = mutableListOf<Contatto>()
        val visti = mutableSetOf<String>()
        val avvisi = mutableListOf<String>()
        var doppioni = 0
        var nonValidi = 0
        var giaFatti = 0

        righe.forEachIndexed { i, riga ->
            if (riga.isBlank()) return@forEachIndexed
            val numero = normalizza(riga)
            if (numero.isEmpty() || !valido(numero)) {
                nonValidi++
                avvisi += "${etichetta(i)}: ${motivo(riga)} -> ${riga.trim()}"
                return@forEachIndexed
            }
            if (!visti.add(numero)) { doppioni++; return@forEachIndexed }
            if (fatti.contains(numero)) { giaFatti++; return@forEachIndexed }
            daInviare += Contatto(etichetta(i), numero)
        }
        return Esito(daInviare, doppioni, nonValidi, giaFatti, avvisi)
    }

    /** Separa un testo incollato: a capo, virgole o punti e virgola. */
    fun righeDaTesto(testo: String): List<String> =
        testo.split(Regex("[\\r\\n,;]+")).map { it.trim() }.filter { it.isNotEmpty() }
}
