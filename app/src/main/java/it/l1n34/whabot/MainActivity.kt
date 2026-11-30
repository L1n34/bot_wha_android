package it.l1n34.whabot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Verde = Color(0xFF25D366)
private val Sfondo = Color(0xFF0D1117)
private val Carta = Color(0xFF161A21)
private val Bordo = Color(0xFF262B35)
private val Testo = Color(0xFFE6EAF0)
private val Tenue = Color(0xFF9AA3B0)
private const val TELEGRAM = "https://t.me/L1n34"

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

@Composable
private fun Schermata(bot: Bot) {
    val s by bot.ui.collectAsState()
    val ctx = LocalContext.current
    var aiutoAperto by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Sfondo)
            .safeDrawingPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // intestazione con stato e tasto aiuto
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("WhatsApp Bot", color = Testo, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(etichettaStato(s.stato), color = Tenue, fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = { aiutoAperto = true },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp),
            ) { Text("?", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        }

        Carta("1  Numeri") {
            Campo(s.lista, { bot.setLista(it) }, "Un numero per riga, con prefisso: +39 333 123 4567", !s.attivo, righe = 7)
            val quanti = Numeri.righeDaTesto(s.lista).size
            Text(if (quanti == 0) "Nessun numero" else "$quanti numeri nella lista", color = Tenue, fontSize = 12.sp)
        }

        Carta("2  Messaggi") {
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

        Carta("3  Come invia") {
            if (!BuildConfig.AUTOMATICO) {
                Text(
                    "Questa versione invia a un tocco: per ogni numero l'app apre la chat col messaggio gia' scritto, premi il tasto di invio su WhatsApp e poi il tasto indietro. L'app riprende da sola.",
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
                    "Per ogni numero l'app apre la chat col messaggio gia' scritto: premi il tasto di invio su WhatsApp e poi il tasto indietro. L'app riprende da sola e passa al numero dopo. Non serve nessun permesso.",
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

        Carta("4  Invio") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Contatore("Da inviare", s.totale, Testo)
                Contatore("Inviati", s.inviati, Verde)
                Contatore("Errori", s.errori, Color(0xFFE5534B))
                Contatore("Gia' fatti", s.giaFatti, Tenue)
            }
            Spacer(Modifier.height(10.dp))
            if (s.totale > 0)
                LinearProgressIndicator(progress = { (s.inviati + s.errori).toFloat() / s.totale }, modifier = Modifier.fillMaxWidth(), color = Verde)
            Spacer(Modifier.height(10.dp))
            Text("Ritmo: pausa media ${s.pausaSec} s tra un numero e l'altro", color = Tenue, fontSize = 12.sp)
            Slider(
                value = s.pausaSec.toFloat(), onValueChange = { bot.setPausa(it.toInt()) },
                valueRange = 5f..180f, enabled = !s.attivo,
            )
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

        Carta("Registro") {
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
                        "Scaricala e installala sopra questa: non serve disinstallare, i numeri gia' fatti restano.",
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
                    Text("Se il programma da' errore o fa qualcosa di strano, scrivimi su Telegram allegando le righe del Registro.")
                    Spacer(Modifier.height(10.dp))
                    Text("t.me/L1n34", color = Verde, fontFamily = FontFamily.Monospace)
                }
            },
            confirmButton = { Button(onClick = { Invio.apriLink(ctx, TELEGRAM); aiutoAperto = false }) { Text("Apri Telegram") } },
            dismissButton = { TextButton(onClick = { aiutoAperto = false }) { Text("Chiudi") } },
        )
    }
}

@Composable
private fun Carta(titolo: String, contenuto: @Composable ColumnScope.() -> Unit) {
    Surface(color = Carta, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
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
    Stato.LETTURA -> "Lettura numeri..."
    Stato.PRONTO -> "Pronto"
    Stato.IN_CORSO -> "Invio in corso"
    Stato.IN_PAUSA -> "In pausa"
    Stato.FINITO -> "Completato"
    Stato.INTERROTTO -> "Fermato"
}
