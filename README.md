# WhatsApp Bot per Android

App per telefono che manda il messaggio a tutti i numeri di un elenco che incolli tu.

## Scarica

Dalla sezione **[Releases](../../releases)**, sotto **Assets**, scarica
`WhatsApp-Bot-Android.apk` direttamente dal telefono e aprilo per installarlo.

Serve Android 8 o successivo e WhatsApp installato sullo stesso telefono.

## Come invia

Su Android WhatsApp Web non e' utilizzabile e nessuna app puo' pilotare il browser dall'interno
del telefono, quindi l'app passa dall'app WhatsApp vera: apre una chat alla volta con il
messaggio gia' scritto. Due modi:

- **Un tocco**: premi tu il tasto di invio e torni indietro, l'app passa al numero dopo.
- **Automatico**: un servizio di accessibilita' preme invio da solo. Va acceso a mano.

## Istruzioni

Tutto il funzionamento e' in **[ISTRUZIONI.md](ISTRUZIONI.md)**.

## Versioni per computer

- [bot_wha_sheet](https://github.com/L1n34/bot_wha_sheet) - numeri da un Google Sheet, colora le celle inviate
- [bot_wha_list](https://github.com/L1n34/bot_wha_list) - numeri da un elenco scritto a mano

## Compilare da sorgente

Serve JDK 17 e l'SDK Android.

```bash
gradle assembleRelease
```

L'APK finisce in `app/build/outputs/apk/release/`.

## Contatti

Per problemi o segnalazioni: [Telegram](https://t.me/L1n34)
