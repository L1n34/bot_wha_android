package it.l1n34.whabot

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random

enum class Stato { FERMO, LETTURA, PRONTO, IN_CORSO, IN_PAUSA, FINITO, INTERROTTO }
enum class Modo { UN_TOCCO, AUTOMATICO }
data class RigaRegistro(val ora: Long, val livello: String, val testo: String)

data class UiState(
    val stato: Stato = Stato.FERMO,
    val modo: Modo = Modo.UN_TOCCO,
    val lista: String = "",
    val messaggi: List<String> = listOf(""),
    val pausaSec: Int = 25,
    val totale: Int = 0,
    val inviati: Int = 0,
    val errori: Int = 0,
    val doppioni: Int = 0,
    val nonValidi: Int = 0,
    val giaFatti: Int = 0,
    val inCorso: String = "",
    val indiceMessaggio: Int = 0,
    val prossimoTra: Int = 0,
    val registro: List<RigaRegistro> = emptyList(),
    val aggiornamento: Aggiornamenti.Nuova? = null,
    /** passo del tutorial in corso; -1 vuol dire tutorial chiuso */
    val tutorialPasso: Int = -1,
) {
    val attivo: Boolean get() = stato == Stato.IN_CORSO || stato == Stato.IN_PAUSA || stato == Stato.LETTURA
}

class Bot(app: Application) : AndroidViewModel(app) {

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private var lavoro: Job? = null
    private var fermato = false
    private var inPausa = false
    private var ritorno: CompletableDeferred<Unit>? = null
    private val fatti = mutableSetOf<String>()

    private val prefs = app.getSharedPreferences("whabot", Context.MODE_PRIVATE)

    init {
        carica()
        cercaAggiornamenti()
    }

    /** All'avvio guarda su GitHub se c'e' una versione piu' recente. */
    private fun cercaAggiornamenti() {
        viewModelScope.launch {
            val nuova = withContext(Dispatchers.IO) { Aggiornamenti.controlla(BuildConfig.VERSION_NAME) }
            if (nuova != null) {
                _ui.value = _ui.value.copy(aggiornamento = nuova)
                log("info", "Disponibile la versione ${nuova.versione}")
            }
        }
    }

    fun chiudiAggiornamento() { _ui.value = _ui.value.copy(aggiornamento = null) }

    // ---------- salvataggio ----------
    private fun carica() {
        fatti += prefs.getStringSet("fatti", emptySet()) ?: emptySet()
        _ui.value = _ui.value.copy(
            lista = prefs.getString("lista", "") ?: "",
            pausaSec = prefs.getInt("pausa", 25),
            modo = if (prefs.getString("modo", "UN_TOCCO") == "AUTOMATICO") Modo.AUTOMATICO else Modo.UN_TOCCO,
            messaggi = (prefs.getString("messaggi", "") ?: "").split("\u0000").let { if (it.size == 1 && it[0].isEmpty()) listOf("") else it },
            tutorialPasso = if (prefs.getBoolean("tutorialVisto", false)) -1 else 0,
        )
    }

    private fun salva() {
        val s = _ui.value
        prefs.edit()
            .putString("lista", s.lista)
            .putInt("pausa", s.pausaSec)
            .putString("modo", s.modo.name)
            .putString("messaggi", s.messaggi.joinToString("\u0000"))
            .putStringSet("fatti", fatti.toSet())
            .apply()
    }

    // ---------- tutorial ----------
    fun tutorialApri() { _ui.value = _ui.value.copy(tutorialPasso = 0) }
    fun tutorialVai(i: Int) { _ui.value = _ui.value.copy(tutorialPasso = i.coerceAtLeast(0)) }
    fun tutorialChiudi() {
        _ui.value = _ui.value.copy(tutorialPasso = -1)
        prefs.edit().putBoolean("tutorialVisto", true).apply()
    }

    fun azzeraFatti() {
        fatti.clear(); salva(); log("info", "Elenco delle voci gia' inviate azzerato.")
    }

    // ---------- modifiche dall'interfaccia ----------
    fun setLista(v: String) { _ui.value = _ui.value.copy(lista = v); salva() }
    fun setPausa(v: Int) { _ui.value = _ui.value.copy(pausaSec = v); salva() }
    fun setModo(v: Modo) { _ui.value = _ui.value.copy(modo = v); salva() }
    fun setMessaggio(i: Int, v: String) {
        val l = _ui.value.messaggi.toMutableList()
        if (i in l.indices) { l[i] = v; _ui.value = _ui.value.copy(messaggi = l); salva() }
    }
    fun aggiungiMessaggio() {
        if (_ui.value.messaggi.size >= 9) return
        _ui.value = _ui.value.copy(messaggi = _ui.value.messaggi + ""); salva()
    }
    fun togliMessaggio(i: Int) {
        val l = _ui.value.messaggi.toMutableList()
        if (l.size > 1 && i in l.indices) { l.removeAt(i); _ui.value = _ui.value.copy(messaggi = l); salva() }
    }

    fun log(livello: String, testo: String) {
        val r = _ui.value.registro + RigaRegistro(System.currentTimeMillis(), livello, testo)
        _ui.value = _ui.value.copy(registro = r.takeLast(400))
    }
    fun pulisciRegistro() { _ui.value = _ui.value.copy(registro = emptyList()) }

    /** Chiamata dall'Activity quando l'utente torna nell'app da WhatsApp. */
    fun segnalaRitorno() { ritorno?.complete(Unit) }

    // ---------- avvio ----------
    fun avvia(soloUno: Boolean) {
        if (_ui.value.attivo) return
        val messaggi = _ui.value.messaggi.map { it.trimEnd() }.filter { it.isNotBlank() }
        if (messaggi.isEmpty()) { log("errore", "Scrivi almeno un messaggio."); return }
        if (!Invio.whatsappInstallato(getApplication())) { log("errore", "WhatsApp non risulta installato su questo telefono."); return }
        if (_ui.value.modo == Modo.AUTOMATICO && !BuildConfig.AUTOMATICO) {
            _ui.value = _ui.value.copy(modo = Modo.UN_TOCCO)
        }
        if (_ui.value.modo == Modo.AUTOMATICO && !Ponte.servizioVivo) {
            log("errore", "Modalita' automatica: accendi prima il servizio di accessibilita' col pulsante qui sopra.")
            return
        }

        fermato = false; inPausa = false
        lavoro = viewModelScope.launch {
            try {
                val voci = leggiContatti()
                if (voci.isEmpty()) { log("avviso", "Nessuna voce da inviare."); _ui.value = _ui.value.copy(stato = Stato.PRONTO); return@launch }
                ciclo(if (soloUno) voci.take(1) else voci, messaggi)
            } catch (e: Exception) {
                log("errore", e.message ?: "errore sconosciuto")
                _ui.value = _ui.value.copy(stato = Stato.FERMO)
            }
        }
    }

    private suspend fun leggiContatti(): List<Voce> {
        _ui.value = _ui.value.copy(stato = Stato.LETTURA, registro = _ui.value.registro)
        val s = _ui.value
        val righe: List<Pair<String, String>> =
            Numeri.righeDaTesto(s.lista).mapIndexed { i, v -> Pair("riga ${i + 1}", v) }
        val esito = Numeri.prepara(righe.map { it.second }, fatti) { i -> righe[i].first }
        esito.avvisi.forEach { log("errore", it) }
        val nGruppi = esito.daInviare.count { it is Voce.Gruppo }
        val nNumeri = esito.daInviare.size - nGruppi
        log("info", "Da inviare $nNumeri numeri e $nGruppi gruppi, gia' fatti ${esito.giaFatti}, doppioni ${esito.doppioni}, non validi ${esito.nonValidi}")
        _ui.value = _ui.value.copy(
            stato = Stato.PRONTO, totale = esito.daInviare.size, inviati = 0, errori = 0,
            doppioni = esito.doppioni, nonValidi = esito.nonValidi, giaFatti = esito.giaFatti,
        )
        return esito.daInviare
    }

    private fun chiaveVoce(v: Voce): String = when (v) {
        is Voce.Numero -> "numero:${v.numero}"
        is Voce.Gruppo -> "gruppo:${v.url}"
    }

    private fun etichettaVoce(v: Voce): String = when (v) {
        is Voce.Numero -> "+${v.numero}"
        is Voce.Gruppo -> v.url
    }

    private suspend fun ciclo(voci: List<Voce>, messaggi: List<String>) {
        _ui.value = _ui.value.copy(stato = Stato.IN_CORSO)
        Ponte.automaticoAttivo = _ui.value.modo == Modo.AUTOMATICO
        var inviati = 0
        try {
            for ((i, v) in voci.withIndex()) {
                if (fermato) break
                attendiRipresa()
                if (fermato) break

                val msg = messaggi[i % messaggi.size]
                _ui.value = _ui.value.copy(inCorso = etichettaVoce(v), indiceMessaggio = (i % messaggi.size) + 1)
                log("info", "${v.riferimento}: ${etichettaVoce(v)} (messaggio ${(i % messaggi.size) + 1}/${messaggi.size})")

                val ok = inviaUno(v, msg)
                if (ok) {
                    inviati++
                    fatti += chiaveVoce(v)
                    salva()
                    _ui.value = _ui.value.copy(inviati = inviati)
                    log("ok", "${v.riferimento}: fatto")
                } else {
                    _ui.value = _ui.value.copy(errori = _ui.value.errori + 1)
                }

                if (i < voci.size - 1 && !fermato) pausaUmana()
            }
            _ui.value = _ui.value.copy(
                stato = if (fermato) Stato.INTERROTTO else Stato.FINITO,
                inCorso = "", prossimoTra = 0,
            )
            log(if (fermato) "avviso" else "ok", if (fermato) "Fermato. Inviati: $inviati" else "Finito. Inviati: $inviati")
        } finally {
            Ponte.automaticoAttivo = false
        }
    }

    private suspend fun inviaUno(v: Voce, messaggio: String): Boolean {
        Ponte.azzera()
        ritorno = CompletableDeferred()

        // Il link di un gruppo non porta un testo precompilato come wa.me/<numero>?text=...:
        // in automatico il servizio deve scriverlo lui nella casella prima di premere invio.
        if (v is Voce.Gruppo && _ui.value.modo == Modo.AUTOMATICO) Ponte.messaggioDaScrivere = messaggio

        try {
            when (v) {
                is Voce.Numero -> Invio.apriChat(getApplication(), v.numero, messaggio)
                is Voce.Gruppo -> Invio.apriGruppo(getApplication(), v.url)
            }
        } catch (e: Exception) {
            log("errore", "${v.riferimento}: non riesco ad aprire la chat (${e.message})")
            return false
        }

        return if (_ui.value.modo == Modo.AUTOMATICO) {
            // aspetto che il servizio (eventualmente scriva il testo e) prema invio
            val esito = withTimeoutOrNull(45_000) {
                while (Ponte.ultimoInviato == 0L && Ponte.ultimoErrore == null && !fermato) delay(250)
                Ponte.ultimoInviato != 0L
            }
            when {
                esito == true -> { withTimeoutOrNull(8_000) { ritorno?.await() }; true }
                Ponte.ultimoErrore != null -> { log("errore", "${v.riferimento}: ${Ponte.ultimoErrore}"); false }
                v is Voce.Gruppo -> { log("errore", "${v.riferimento}: il messaggio non risulta inviato (link non valido, o non sei nel gruppo?)"); false }
                else -> { log("errore", "${v.riferimento}: il messaggio non risulta inviato (numero senza WhatsApp?)"); false }
            }
        } else {
            // a un tocco: per un gruppo il messaggio non e' precompilato, l'utente deve
            // scriverlo a mano prima di premere invio e tornare indietro.
            if (v is Voce.Gruppo) log("avviso", "${v.riferimento}: scrivi il messaggio a mano nel gruppo, poi premi invio e torna indietro.")
            val tornato = withTimeoutOrNull(10 * 60_000) { ritorno?.await() } != null
            if (!tornato) { log("avviso", "${v.riferimento}: nessun ritorno dall'app, salto"); false } else true
        }
    }

    private suspend fun pausaUmana() {
        val m = _ui.value.pausaSec.coerceAtLeast(3)
        var secondi = Random.nextInt((m * 0.6).toInt().coerceAtLeast(2), (m * 1.4).toInt().coerceAtLeast(4))
        if (Random.nextDouble() < 0.06) secondi += Random.nextInt(m, (m * 2).coerceAtLeast(m + 5))
        log("info", "Pausa di $secondi secondi")
        var restanti = secondi
        while (restanti > 0 && !fermato) {
            attendiRipresa()
            if (fermato) break
            _ui.value = _ui.value.copy(prossimoTra = restanti)
            delay(1000)
            restanti--
        }
        _ui.value = _ui.value.copy(prossimoTra = 0)
    }

    private suspend fun attendiRipresa() {
        if (!inPausa) return
        _ui.value = _ui.value.copy(stato = Stato.IN_PAUSA)
        while (inPausa && !fermato) delay(200)
        if (!fermato) _ui.value = _ui.value.copy(stato = Stato.IN_CORSO)
    }

    fun pausa() { if (_ui.value.stato == Stato.IN_CORSO) { inPausa = true; _ui.value = _ui.value.copy(stato = Stato.IN_PAUSA); log("info", "In pausa.") } }
    fun riprendi() { if (inPausa) { inPausa = false; _ui.value = _ui.value.copy(stato = Stato.IN_CORSO); log("info", "Ripreso.") } }
    fun ferma() { fermato = true; inPausa = false; ritorno?.complete(Unit) }
}
