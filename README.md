# inGameAssistant

A small app that lets you start floating apps while your games are in full screen mode.

[Italiano](#italiano) · [English](#english)

## Italiano

Mentre giochi a schermo intero, scorri dal bordo sinistro e apri un'altra app in una finestra fluttuante, senza uscire dal gioco. L'assistente parte da solo quando apri uno dei giochi che hai scelto e sparisce quando ne esci. Con le altre app non fa nulla.

L'idea viene da Game Turbo di HyperOS, ma inGameAssistant non interviene sulle prestazioni.

### Cosa serve

- Un telefono con **Android 16**. Le versioni precedenti non sono supportate.
- Nessun root e nessun'altra app.

L'app non è ancora stata provata su telefoni reali. Se la provi, [segnala com'è andata](https://github.com/Bozinsky2023/inGameAssistant/issues) indicando marca e modello.

### Installazione

1. Scarica l'APK dalla pagina [Releases](https://github.com/Bozinsky2023/inGameAssistant/releases) e aprilo sul telefono.
2. Apri inGameAssistant e concedi i permessi:

   | Permesso | A cosa serve | |
   |---|---|---|
   | Mostra sopra altre app | Barra e tendina | Necessario |
   | Accesso ai dati di utilizzo | Sapere quando apri un gioco ed elencare le app recenti | Necessario |
   | Notifiche | Mostrare quando l'assistente è attivo | Facoltativo |
   | Batteria senza limitazioni | Evitare che il telefono chiuda l'assistente | Facoltativo |

3. Scegli i giochi. L'elenco propone le app che si dichiarano giochi; se ne manca uno, attiva **Mostra tutte le app**.

Se un permesso è bloccato o in grigio, apri **Informazioni app**, tocca il menù in alto a destra, scegli **Consenti impostazioni con limitazioni** e riprova.

### Uso

- **Aprire la tendina:** scorri dal bordo sinistro verso il centro, a circa un terzo dello schermo partendo dall'alto. Va bene anche un tocco sul bordo. La barra è invisibile e occupa lo stesso punto in verticale e in orizzontale.
- **Aprire un'app:** tocca la sua icona. Prima ci sono le preferite, nell'ordine in cui le hai aggiunte, poi le recenti.
- **Scegliere le preferite:** tocca **+**, poi le app da aggiungere o togliere.

Dopo un riavvio del telefono o un aggiornamento dell'app, l'assistente riparte da solo.

### Limiti noti

- **L'app si apre a schermo intero.** Succede dove il sistema non consente le finestre fluttuanti. Il menù iniziale dice se il telefono ne dichiara il supporto; se non lo fa, prova **Attiva finestre a forma libera** nelle Opzioni sviluppatore.
- **La barra non compare in un gioco.** Un gioco può nascondere le finestre sovrapposte, e in quel caso l'assistente non può farci nulla.
- **L'assistente smette di funzionare.** Alcune marche chiudono le app in background: concedi **Batteria senza limitazioni**.
- **Nothing** usa la propria Vista pop-up: dimensioni, posizione e barra della finestra (riduci, trascina, chiudi) le decide Nothing OS. La barra di stato dovrebbe restare nascosta sopra il gioco, ma non è ancora stato provato su un telefono.
- **Vivo e iQOO** usano un sistema proprio per le finestre. I valori necessari vengono da un progetto open source e non sono stati provati.
- **Le recenti** sono ricostruite dalle app aperte nelle ultime 24 ore, al massimo 8: Android non condivide l'elenco vero.

### Privacy

L'app non chiede il permesso di accedere a Internet. I giochi scelti, le preferite e i dati di utilizzo restano sul telefono.

### Compilare

Servono JDK 17 e l'SDK Android 36. Su Windows usa `gradlew.bat` al posto di `./gradlew`.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

L'APK è in `app/build/outputs/apk/debug/`.

Per una versione firmata serve una chiave, che **resta sul PC e non va mai nella repository**. Crea la cartella `inGameAssistant-firma` nella tua cartella utente e, da lì, genera la chiave:

```sh
keytool -genkeypair -keystore release.p12 -storetype PKCS12 -alias ingameassistant -keyalg RSA -keysize 4096 -validity 10000
```

Nella stessa cartella crea `signing.properties`. Con una chiave PKCS12 le due password coincidono:

```properties
storeFile=release.p12
storePassword=...
keyAlias=ingameassistant
keyPassword=...
```

Poi compila con `./gradlew assembleRelease`: l'APK è in `app/build/outputs/apk/release/`. Se il file sta altrove, indicane il percorso nella variabile d'ambiente `INGAME_SIGNING`. Senza questo file l'APK esce non firmato e non si può installare.

Conserva una copia della chiave: senza, non potrai più pubblicare aggiornamenti installabili sopra la versione esistente.

### Licenza

[GNU GPL v3](LICENSE)

## English

While you play in full screen, swipe from the left edge and open another app in a floating window without leaving the game. The assistant starts by itself when you open one of the games you chose and disappears when you leave it. It does nothing with other apps.

The idea comes from Game Turbo on HyperOS, but inGameAssistant does not touch performance.

### Requirements

- A phone running **Android 16**. Earlier versions are not supported.
- No root and no other app.

The app has not been tried on real phones yet. If you try it, [tell us how it went](https://github.com/Bozinsky2023/inGameAssistant/issues), with the brand and model.

### Installation

1. Download the APK from the [Releases](https://github.com/Bozinsky2023/inGameAssistant/releases) page and open it on your phone.
2. Open inGameAssistant and allow the permissions:

   | Permission | What it is for | |
   |---|---|---|
   | Display over other apps | The bar and the drawer | Required |
   | Usage access | Knowing when you open a game and listing recent apps | Required |
   | Notifications | Showing when the assistant is active | Optional |
   | Unrestricted battery | Keeping the phone from closing the assistant | Optional |

3. Choose your games. The list suggests the apps that declare themselves as games; if one is missing, turn on **Show all apps**.

If a permission is blocked or greyed out, open **App info**, tap the menu at the top right, choose **Allow restricted settings** and try again.

### Usage

- **Open the drawer:** swipe from the left edge towards the centre, about a third of the way down the screen. Tapping the edge works too. The bar is invisible and sits in the same place in portrait and landscape.
- **Open an app:** tap its icon. Favourites come first, in the order you added them, followed by recent apps.
- **Choose favourites:** tap **+**, then the apps to add or remove.

The assistant restarts by itself after the phone reboots or the app is updated.

### Known limits

- **The app opens in full screen.** This happens where the system does not allow floating windows. The main screen says whether your phone reports support; if it does not, try **Enable freeform windows** in Developer options.
- **The bar does not appear in a game.** A game can hide overlay windows, and the assistant cannot work around that.
- **The assistant stops working.** Some brands close background apps: allow **Unrestricted battery**.
- **Nothing** uses its own Pop-up View: Nothing OS decides the window's size, position and top bar (minimise, drag, close). The status bar should stay hidden over the game, but this has not been tried on a phone yet.
- **Vivo and iQOO** have their own window system. The values it needs come from an open source project and are untested.
- **Recent apps** are rebuilt from the apps opened in the last 24 hours, up to 8: Android does not share the real list.

### Privacy

The app does not request Internet access. Your chosen games, favourites and usage data stay on the phone.

### Building

You need JDK 17 and Android SDK 36. On Windows use `gradlew.bat` instead of `./gradlew`.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The APK is in `app/build/outputs/apk/debug/`.

A signed build needs a key, which **stays on your computer and never goes into the repository**. Create a folder named `inGameAssistant-firma` in your home folder and generate the key from there:

```sh
keytool -genkeypair -keystore release.p12 -storetype PKCS12 -alias ingameassistant -keyalg RSA -keysize 4096 -validity 10000
```

In the same folder create `signing.properties`. With a PKCS12 key the two passwords are the same:

```properties
storeFile=release.p12
storePassword=...
keyAlias=ingameassistant
keyPassword=...
```

Then run `./gradlew assembleRelease`: the APK is in `app/build/outputs/apk/release/`. If the file is somewhere else, put its path in the `INGAME_SIGNING` environment variable. Without this file the APK is unsigned and cannot be installed.

Keep a copy of the key: without it you can no longer publish updates that install over the existing version.

### License

[GNU GPL v3](LICENSE)
