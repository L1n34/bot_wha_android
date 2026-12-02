package it.l1n34.whabot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val Verde = Color(0xFF25D366)
private val Sfondo = Color(0xFF0D1117)
private val Carta = Color(0xFF161A21)
private val Bordo = Color(0xFF262B35)
private val Testo = Color(0xFFE6EAF0)
private val Tenue = Color(0xFF9AA3B0)
private const val TELEGRAM = "https://t.me/L1n34"
private const val PAUSA_DEFAULT = 25

class MainActivity : ComponentActivity() {
    private val bot: Bot by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Verde, onPrimary = Color(0xFF07130B),
                    background = Sfondo, surface = Carta, onSurface = Testo,
                )
            ) { Schermata(bot) }
        }
    }

    override fun onResume() {
        super.onResume()
        bot.segnalaRitorno()
    }
}

/** Tiene da parte la posizione del blocco, cosi' il tutorial sa cosa illuminare. */
private fun Modifier.segna(chiave: String, mappa: MutableMap<String, Rect>) =
    this.onGloballyPositioned { mappa[chiave] = it.boundsInRoot() }

@Composable
private fun Schermata(bot: Bot) {
    val s by bot.ui.collectAsState()
    val ctx = LocalContext.current
    var aiutoAperto by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val riquadri = remember { mutableStateMapOf<String, Rect>() }

    Box(Modifier.fillMaxSize().background(Sfondo)) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // intestazione con stato e tasto aiuto
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "WhatsApp Bot ${BuildConfig.VERSION_NAME}",
                        color = Testo, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    )
                    Text(etichettaStato(s.stato), color = Tenue, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = { aiutoAperto = true },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(48.dp).segna("aiuto", riquadri),
                ) { Text("?", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            }

            Carta("1  Numeri e gruppi", Modifier.segna("numeri", riquadri)) {
                Campo(
                    s.lista, { bot.setLista(it) },
                    "Una voce per riga: numero con prefisso (+39 333 123 4567) oppure link di un gruppo (chat.whatsapp.com/...)",
                    !s.attivo, righe = 7,
                )
                val quanti = Numeri.righeDaTesto(s.lista).size
                Text(if (quanti == 0) "Nessuna voce" else "$quanti voci nella lista", color = Tenue, fontSize = 12.sp)
            }

            Carta("2  Messaggi", Modifier.segna("messaggi", riquadri)) {
                Text("Se ne scrivi piu' di uno vengono alternati: 1, 2, 3, 1, 2...", color = Tenue, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                s.messaggi.forEachIndexed { i, m ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Messaggio ${i + 1}", color = Tenue, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        if (s.messaggi.size > 1 && !s.attivo)
                            TextButton(onClick = { bot.togliMessaggio(i) }) { Text("Rimuovi", fontSize = 12.sp) }
                    }
                    Campo(m, { bot.setMessaggio(i, it) }, "Scrivi qui il messaggio", !s.attivo, righe = 3)
                    Spacer(Modifier.height(6.dp))
                }
                if (s.messaggi.size < 9 && !s.attivo)
                    OutlinedButton(onClick = { bot.aggiungiMessaggio() }) { Text("+ Aggiungi messaggio") }
            }

            Carta("3  Come invia", Modifier.segna("comeinvia", riquadri)) {
                if (!BuildConfig.AUTOMATICO) {
                    Text(
                        "Questa versione invia a un tocco: per ogni voce l'app apre la chat (col messaggio gia' scritto, se e' un numero), premi il tasto di invio su WhatsApp e poi il tasto indietro. L'app riprende da sola.",
                        color = Tenue, fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Se vuoi che l'invio venga premuto da solo, scarica la versione \"automatico\" dalla pagina delle release: va installata disattivando temporaneamente l'analisi di Play Protect.",
                        color = Tenue, fontSize = 12.sp,
                    )
                } else
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (s.modo == Modo.AUTOMATICO) "Invio automatico" else "Invio a un tocco",
                            color = Testo, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            if (s.modo == Modo.AUTOMATICO) "Preme invio da solo" else "L'invio lo premi tu",
                            color = Tenue, fontSize = 12.sp,
                        )
                    }
                    Switch(
                        checked = s.modo == Modo.AUTOMATICO,
                        onCheckedChange = { bot.setModo(if (it) Modo.AUTOMATICO else Modo.UN_TOCCO) },
                        enabled = !s.attivo,
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (s.modo == Modo.UN_TOCCO) {
                    Text(
                        "Per ogni voce l'app apre la chat (col messaggio gia' scritto, se e' un numero; per un gruppo va scritto a mano): premi il tasto di invio su WhatsApp e poi il tasto indietro. L'app riprende da sola e passa alla voce dopo. Non serve nessun permesso.",
                        color = Tenue, fontSize = 12.sp,
                    )
                } else {
                    Text(
                        "Il servizio di accessibilita' preme invio al posto tuo. Va acceso a mano una volta sola e lavora solo dentro WhatsApp mentre il bot sta inviando.",
                        color = Tenue, fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (Ponte.servizioVivo) "Servizio acceso" else "Servizio spento",
                            color = if (Ponte.servizioVivo) Verde else Color(0xFFE5534B), fontSize = 13.sp,
                        )
                        OutlinedButton(onClick = { Invio.apriImpostazioniAccessibilita(ctx) }) { Text("Accendi") }
                    }
                }
            }

            Carta("4  Invio", Modifier.segna("invio", riquadri)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Contatore("Da fare", s.totale, Testo)
                    Contatore("Inviati", s.inviati, Verde)
                    Contatore("Errori", s.errori, Color(0xFFE5534B))
                    Contatore("Gia' fatti", s.giaFatti, Tenue)
                }
                Spacer(Modifier.height(10.dp))
                if (s.totale > 0)
                    LinearProgressIndicator(progress = { (s.inviati + s.errori).toFloat() / s.totale }, modifier = Modifier.fillMaxWidth(), color = Verde)
                Spacer(Modifier.height(10.dp))
                Column(Modifier.segna("ritmo", riquadri)) {
                    Text(
                        "Ritmo: pausa media ${s.pausaSec} s tra una voce e l'altra" +
                            (if (s.pausaSec == PAUSA_DEFAULT) " (valore consigliato)" else ""),
                        color = Tenue, fontSize = 12.sp,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Slider(
                            value = s.pausaSec.toFloat(), onValueChange = { bot.setPausa(it.toInt()) },
                            valueRange = 5f..180f, enabled = !s.attivo, modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = { bot.setPausa(PAUSA_DEFAULT) },
                            enabled = !s.attivo,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) { Text("Default", fontSize = 12.sp) }
                    }
                }
                if (s.inCorso.isNotEmpty())
                    Text("In corso: ${s.inCorso}  ·  messaggio ${s.indiceMessaggio}", color = Testo, fontSize = 13.sp)
                if (s.prossimoTra > 0)
                    Text("Prossimo invio tra ${s.prossimoTra} s", color = Tenue, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { bot.avvia(false) }, enabled = !s.attivo, modifier = Modifier.weight(1f)) { Text("Avvia") }
                    OutlinedButton(onClick = { bot.avvia(true) }, enabled = !s.attivo) { Text("Prova con 1") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { if (s.stato == Stato.IN_PAUSA) bot.riprendi() else bot.pausa() },
                        enabled = s.stato == Stato.IN_CORSO || s.stato == Stato.IN_PAUSA, modifier = Modifier.weight(1f)
                    ) { Text(if (s.stato == Stato.IN_PAUSA) "Riprendi" else "Pausa") }
                    OutlinedButton(onClick = { bot.ferma() }, enabled = s.attivo, modifier = Modifier.weight(1f)) { Text("Stop") }
                }
            }

            Carta("Registro", Modifier.segna("registro", riquadri)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { bot.pulisciRegistro() }) { Text("Pulisci", fontSize = 12.sp) }
                    TextButton(onClick = { bot.azzeraFatti() }) { Text("Azzera gia' fatti", fontSize = 12.sp) }
                }
                val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.ITALY) }
                s.registro.takeLast(60).reversed().forEach { r ->
                    Text(
                        "${fmt.format(Date(r.ora))}  ${r.testo}",
                        color = when (r.livello) { "errore" -> Color(0xFFE5534B); "avviso" -> Color(0xFFE3B341); "ok" -> Verde; else -> Tenue },
                        fontSize = 12.sp, fontFamily = FontFamily.Monospace,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        if (s.tutorialPasso >= 0) {
            Tutorial(
                passo = s.tutorialPasso,
                riquadri = riquadri,
                scroll = scroll,
                onAvanti = {
                    if (s.tutorialPasso >= PASSI_TUTORIAL.lastIndex) bot.tutorialChiudi()
                    else bot.tutorialVai(s.tutorialPasso + 1)
                },
                onIndietro = { bot.tutorialVai(s.tutorialPasso - 1) },
                onChiudi = { bot.tutorialChiudi() },
            )
        }
    }

    val nuova = s.aggiornamento
    if (nuova != null) {
        AlertDialog(
            onDismissRequest = { bot.chiudiAggiornamento() },
            title = { Text("E' disponibile una nuova versione") },
            text = {
                Column {
                    Text("Hai la ${BuildConfig.VERSION_NAME}. L'ultima disponibile e' la ${nuova.versione}.")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Scaricala e installala sopra questa: non serve disinstallare, le voci gia' fatte restano.",
                        color = Tenue, fontSize = 12.sp,
                    )
                }
            },
            confirmButton = {
                Button(onClick = { Invio.apriLink(ctx, nuova.pagina); bot.chiudiAggiornamento() }) { Text("Vai al download") }
            },
            dismissButton = { TextButton(onClick = { bot.chiudiAggiornamento() }) { Text("Piu' tardi") } },
        )
    }

    if (aiutoAperto) {
        AlertDialog(
            onDismissRequest = { aiutoAperto = false },
            title = { Text("Aiuto e contatti") },
            text = {
                Column {
                    Text("Se il programma da' errore, si blocca o fa qualcosa di strano, scrivimi su Telegram: mandami uno screen della schermata, cosi' capisco subito dov'e' il problema.")
                    Spacer(Modifier.height(10.dp))
                    Text("t.me/L1n34", color = Verde, fontFamily = FontFamily.Monospace)
                }
            },
            confirmButton = { Button(onClick = { Invio.apriLink(ctx, TELEGRAM); aiutoAperto = false }) { Text("Apri Telegram") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { aiutoAperto = false; bot.tutorialApri() }) { Text("Rivedi il tutorial") }
                    TextButton(onClick = { aiutoAperto = false }) { Text("Chiudi") }
                }
            },
        )
    }
}

// ---------- tutorial a blocchi evidenziati ----------
private data class PassoTutorial(val chiave: String, val titolo: String, val testo: String)

private val PASSI_TUTORIAL = listOf(
    PassoTutorial(
        "numeri", "1 · Numeri e gruppi",
        "Incolla qui le voci da contattare, una per riga: un numero col prefisso internazionale, oppure il link d'invito di un gruppo (chat.whatsapp.com/...). Sotto compare il conteggio di quante ne ha riconosciute.",
    ),
    PassoTutorial(
        "messaggi", "2 · Messaggi",
        "Il testo da mandare. Se ne scrivi piu' di uno vengono usati a turno (1, 2, 3, 1, 2...), cosi' non sono tutti identici.",
    ),
    PassoTutorial(
        "comeinvia", "3 · Come invia",
        "Decide chi preme il tasto di invio dentro WhatsApp: tu a ogni voce, oppure l'app da sola col servizio di accessibilita'. L'invio automatico c'e' solo nella versione \"completo\".",
    ),
    PassoTutorial(
        "invio", "4 · Invio",
        "Quante voci ci sono da fare, quante sono andate, quante hanno dato errore e quante erano gia' state fatte prima. Sotto, la barra di avanzamento e la voce in corso.",
    ),
    PassoTutorial(
        "ritmo", "Il ritmo",
        "La pausa media tra una voce e l'altra: piu' e' alta, meno rischi che WhatsApp ti blocchi. Il tasto \"Default\" rimette il valore consigliato.",
    ),
    PassoTutorial(
        "registro", "Registro",
        "La cronologia di quello che succede, riga per riga: verde se e' andata bene, rossa se c'e' stato un errore. \"Azzera gia' fatti\" dimentica le voci contattate, cosi' puoi rifarle.",
    ),
    PassoTutorial(
        "aiuto", "Il tasto ?",
        "Da qui trovi i contatti per segnalare un problema e il tasto per rivedere questo tutorial quando vuoi.",
    ),
)

@Composable
private fun Tutorial(
    passo: Int,
    riquadri: Map<String, Rect>,
    scroll: ScrollState,
    onAvanti: () -> Unit,
    onIndietro: () -> Unit,
    onChiudi: () -> Unit,
) {
    val p = PASSI_TUTORIAL.getOrNull(passo) ?: return
    var altezza by remember { mutableStateOf(0f) }

    // il tasto indietro chiude il tutorial invece di uscire dall'app
    BackHandler { onChiudi() }

    // porta il blocco dentro lo schermo prima di illuminarlo
    LaunchedEffect(passo, altezza) {
        if (altezza <= 0f) return@LaunchedEffect
        delay(60)
        val b = riquadri[p.chiave] ?: return@LaunchedEffect
        val margine = altezza * 0.14f
        val delta = when {
            b.top < margine -> b.top - margine
            b.bottom > altezza - margine -> minOf(b.top - margine, b.bottom - (altezza - margine))
            else -> 0f
        }
        if (abs(delta) > 2f) scroll.animateScrollBy(delta)
    }

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { altezza = it.size.height.toFloat() }
            .pointerInput(Unit) { detectTapGestures { } }   // mangia i tocchi sul resto
    ) {
        val r = riquadri[p.chiave]
        Canvas(Modifier.fillMaxSize()) {
            val velo = Color(0xC204070B)
            if (r == null) { drawRect(velo); return@Canvas }
            val pad = 8.dp.toPx()
            val l = (r.left - pad).coerceIn(0f, size.width)
            val t = (r.top - pad).coerceIn(0f, size.height)
            val d = (r.right + pad).coerceIn(0f, size.width)
            val b = (r.bottom + pad).coerceIn(0f, size.height)
            // quattro fasce scure attorno al blocco
            drawRect(velo, Offset(0f, 0f), Size(size.width, t))
            drawRect(velo, Offset(0f, b), Size(size.width, size.height - b))
            drawRect(velo, Offset(0f, t), Size(l, b - t))
            drawRect(velo, Offset(d, t), Size(size.width - d, b - t))
            if (d > l && b > t) drawRoundRect(
                color = Verde,
                topLeft = Offset(l, t),
                size = Size(d - l, b - t),
                cornerRadius = CornerRadius(16.dp.toPx()),
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        // se il blocco sta in basso metto la scheda in alto, e viceversa
        val schedaInAlto = r != null && altezza > 0f && (r.top + r.bottom) / 2f > altezza / 2f
        Surface(
            color = Carta,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Bordo),
            modifier = Modifier
                .align(if (schedaInAlto) Alignment.TopCenter else Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(14.dp)
                .fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("${passo + 1} / ${PASSI_TUTORIAL.size}", color = Tenue, fontSize = 11.sp)
                Spacer(Modifier.height(2.dp))
                Text(p.titolo, color = Testo, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(p.testo, color = Tenue, fontSize = 13.sp, lineHeight = 19.sp)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onChiudi) { Text("Salta", fontSize = 13.sp) }
                    Spacer(Modifier.weight(1f))
                    if (passo > 0) {
                        TextButton(onClick = onIndietro) { Text("Indietro", fontSize = 13.sp) }
                        Spacer(Modifier.width(6.dp))
                    }
                    Button(onClick = onAvanti) {
                        Text(if (passo == PASSI_TUTORIAL.lastIndex) "Fine" else "Avanti", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Carta(titolo: String, modifier: Modifier = Modifier, contenuto: @Composable ColumnScope.() -> Unit) {
    Surface(color = Carta, shape = RoundedCornerShape(14.dp), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(titolo, color = Testo, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            contenuto()
        }
    }
}

@Composable
private fun Campo(valore: String, onCambia: (String) -> Unit, etichetta: String, attivo: Boolean, righe: Int = 1) {
    OutlinedTextField(
        value = valore, onValueChange = onCambia, enabled = attivo,
        label = { Text(etichetta, fontSize = 12.sp) },
        singleLine = righe == 1, minLines = righe,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Contatore(etichetta: String, valore: Int, colore: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$valore", color = colore, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(etichetta, color = Tenue, fontSize = 11.sp)
    }
}

private fun etichettaStato(s: Stato) = when (s) {
    Stato.FERMO -> "In attesa"
    Stato.LETTURA -> "Lettura della lista..."
    Stato.PRONTO -> "Pronto"
    Stato.IN_CORSO -> "Invio in corso"
    Stato.IN_PAUSA -> "In pausa"
    Stato.FINITO -> "Completato"
    Stato.INTERROTTO -> "Fermato"
}
