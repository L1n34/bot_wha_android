# WhatsApp Bot per Android

App per telefono che manda il messaggio a tutte le voci di un elenco che incolli tu: numeri di
telefono e link di gruppi WhatsApp.

## Scarica e installa

Dalla sezione **[Releases](../../releases)**, sotto **Assets**, ci sono due versioni. Scaricale dal telefono.

| File | Come invia | Installazione |
|---|---|---|
| `WhatsApp-Bot-Android.apk` | a un tocco | normale |
| `WhatsApp-Bot-Android-automatico.apk` | automatica | serve disattivare Play Protect |

Se non sai quale scegliere, prendi la prima: fa la stessa cosa, chiede solo un tocco per numero.

### Perche' due versioni

La versione automatica usa il servizio di accessibilita' di Android, lo stesso permesso di cui
abusano i programmi di frode bancaria. Google quindi blocca d'ufficio l'installazione di qualsiasi
app che lo dichiari e non arrivi dal Play Store, senza offrire un "installa comunque". La versione
a un tocco non lo dichiara e si installa senza problemi.

Per installare quella automatica: Play Store, tocca la tua immagine in alto a destra, **Play
Protect**, ingranaggio in alto a destra, disattiva **Analizza le app**, installa l'APK, poi
riattiva l'analisi. L'app gia' installata continua a funzionare.

1. Apri il file scaricato: lo trovi nella tendina delle notifiche o in Download.
2. Android dice che non puo' installare app da questa origine: tocca **Impostazioni**, attiva il permesso per il browser o per Gestione file, torna indietro e tocca **Installa**.
3. Se compare Play Protect con "App non sicura", tocca **Installa comunque**.

Succede perche' l'app non e' sul Play Store ed e' firmata con una chiave di prova, non perche' ci sia qualcosa che non va.

Serve Android 8 o successivo e WhatsApp installato sullo stesso telefono.

## Perche' funziona diversamente dalla versione per computer

Sul computer il bot pilota WhatsApp Web dentro il browser. Su Android non si puo':
WhatsApp Web da telefono non e' utilizzabile, e nessuna app puo' comandare Chrome dall'interno
del telefono. L'app quindi passa dall'app WhatsApp vera, aprendo una chat alla volta. Le voci gia'
contattate restano segnate dentro l'app e vengono saltate.

## 1. Numeri e gruppi

Incolli le voci nella casella, una per riga: un numero di telefono (col prefisso internazionale)
oppure il link d'invito di un gruppo (`https://chat.whatsapp.com/...`). Puoi mischiarli
liberamente nella stessa lista.

Sotto la casella e' scritto quante voci ha riconosciute: controlla che il conto torni prima di
avviare. I doppioni vengono inviati una volta sola.

### Formato dei numeri

Serve il prefisso internazionale:

   - `+39 333 123 4567` -> valido
   - `0039 333 1234567` -> valido
   - `333 123 4567` -> errore, manca il prefisso

L'app non aggiunge il +39 da sola. Le righe non riconosciute come numero o link di gruppo
finiscono nel registro in rosso e non vengono inviate.

### Differenza tra un numero e un gruppo

Aprendo un numero, l'app apre la chat con il messaggio **gia' scritto** nella casella (lo fa
WhatsApp stesso tramite il link). Un link di gruppo invece apre la chat **vuota**: il messaggio va
scritto a parte.

- In modalita' **a un tocco**: lo scrivi tu a mano nella chat del gruppo, poi premi invio e torni
  indietro come al solito.
- In modalita' **automatico**: ci pensa il servizio di accessibilita', che scrive il testo nella
  casella e poi preme invio da solo.

## 2. Messaggi

Da 1 a 9. Se ne scrivi piu' di uno vengono alternati seguendo l'ordine della lista: alla prima
voce il messaggio 1, alla seconda il 2, e cosi' via.

## 3. Come invia

La scelta si fa con l'interruttore in cima alla sezione: spento e' "un tocco", acceso e' "automatico".

**Un tocco** (consigliato per iniziare). Per ogni voce l'app apre la chat su WhatsApp (col
messaggio gia' scritto, se e' un numero). Tu scrivi il messaggio se serve (solo per i gruppi),
premi il tasto di invio e poi il tasto indietro: l'app riprende da sola e passa alla voce
successiva dopo la pausa. Non serve nessun permesso.

**Automatico**. L'app scrive (se serve) e preme invio da sola. Per funzionare serve accendere il
servizio di accessibilita': tocca **Accendi**, nell'elenco cerca "WhatsApp Bot - invio automatico",
aprilo e attiva l'interruttore. Il servizio lavora solo mentre il bot sta inviando e solo dentro
WhatsApp.

Questa modalita' dipende da come e' fatta la schermata di WhatsApp: se WhatsApp cambia aspetto
puo' smettere di trovare il pulsante di invio o la casella di testo. In quel caso il registro lo
scrive e si puo' tornare alla modalita' a un tocco.

## 4. Invio

Contatori, barra di avanzamento e il cursore del **ritmo**, cioe' la pausa media tra una voce e
l'altra, da 5 a 180 secondi. Il tasto **Default** a fianco del cursore rimette il valore
consigliato (25 secondi).

- **Prova con 1** manda a una sola voce e si ferma. Usalo sempre la prima volta.
- **Avvia** parte con tutto l'elenco.
- **Pausa** si ferma dopo la voce in corso, **Stop** interrompe.

Tieni lo schermo acceso e l'app in primo piano: se il telefono si blocca o passi ad altro, il ciclo
si interrompe.

## Registro

Mostra cosa succede voce per voce. Rosso: errori. Giallo: avvisi. Verde: inviati.

**Azzera gia' fatti** cancella l'elenco interno delle voci gia' contattate, cosi' puoi rimandare
a tutte.

## Aggiornamenti

All'avvio l'app controlla su GitHub se c'e' una versione piu' recente. Se c'e', compare una
finestrella con la tua versione, quella nuova e un pulsante che apre la pagina del download.

Il file nuovo si installa **sopra** quello vecchio: non serve disinstallare e le voci gia' fatte
restano. Vale dalla versione 1.0.2 in poi, da quando l'app e' firmata con una chiave stabile. Se
avevi la 1.0.0 o la 1.0.1, quelle vanno disinstallate una volta sola, perche' erano firmate in
modo diverso e Android rifiuta l'aggiornamento.

Puoi passare liberamente dalla versione a un tocco a quella automatica e viceversa: si
sostituiscono come un normale aggiornamento.

Senza connessione non succede nulla e non compare nessun errore.

## Se qualcosa non va

Per qualsiasi problema, scrivimi su Telegram: **https://t.me/L1n34** — mandami uno screen della
schermata, cosi' capisco subito dov'e' il problema.

Lo trovi anche dentro l'app: il tasto **?** in alto a destra.

## Tutorial

La prima volta che apri l'app parte da solo un tutorial: illumina un blocco per volta e spiega in
due righe a cosa serve. Si gira con **Avanti** e **Indietro**, si chiude con **Salta** o **Fine**.

Dopo la prima volta non compare piu'. Per rivederlo: tasto **?** in alto a destra, poi
**Rivedi il tutorial**.

   - WhatsApp non risulta installato -> l'app cerca `com.whatsapp`; le versioni Business non sono supportate
   - Il messaggio non risulta inviato -> il numero potrebbe non avere WhatsApp
   - In automatico non preme invio -> controlla che il servizio di accessibilita' sia acceso
