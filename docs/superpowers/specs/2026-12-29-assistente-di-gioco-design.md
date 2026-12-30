# inGameAssistant – design

## Scopo
Durante un gioco a schermo intero, aprire un'altra app in finestra fluttuante senza uscire dal gioco.
Il modello è Game Turbo di HyperOS, **senza** interventi sulle prestazioni.

## Obiettivi
- Primo avvio: autorizzazioni guidate, poi scelta dei giochi tra le app installate.
- L'assistente parte da solo quando si apre un gioco scelto e sparisce quando se ne esce. Con le altre app non fa nulla.
- Barra invisibile di 15 × 180 dp sul bordo sinistro, centro a 2/3 dell'altezza **misurata dal basso**, in verticale e in orizzontale. Si apre con uno swipe verso il centro o con un tocco.
- Tendina: preferite in ordine fisso (quello di aggiunta), poi recenti, poi **+**.
- **+** apre la griglia delle app installate: un tocco aggiunge o toglie una preferita.
- Un tocco su un'icona apre l'app in finestra fluttuante.

## Non obiettivi
Ottimizzazioni di gioco, Shizuku o root, Android precedenti al 16, pubblicazione sul Play Store, riordino manuale delle preferite.

## Vincoli
- Kotlin, minSdk/targetSdk 36, interfaccia in italiano e inglese, nessuna libreria nell'APK oltre alla stdlib di Kotlin.
- La chiave di firma resta sul PC, fuori dalla repository pubblica.
- Marche da coprire: Nothing, Honor, Vivo, Samsung, Pixel, OnePlus, Redmi.

## Approcci considerati
1. **API native (scelto).** `ActivityOptions` con bounds e modalità finestra "freeform". Nessuna app esterna, ma il risultato dipende dalla marca: dove il sistema non la consente l'app si apre a schermo intero.
2. **Shizuku.** Più affidabile su alcune marche, ma richiede un'altra app e il debug wireless. Scartato dall'utente.
3. **Display virtuale dentro un overlay.** Richiede permessi di sistema per ospitare app altrui. Non praticabile.

## Funzionamento
- **Riconoscere il gioco:** servizio in primo piano che legge gli eventi di utilizzo una volta al secondo a schermo acceso. Il gioco conta come aperto finché non è *stopped*, quindi resta attivo anche con una finestra fluttuante sopra.
- **Giochi proposti:** app che si dichiarano di categoria "gioco" (è la dichiarazione dello sviluppatore, non una consultazione del Play Store). "Mostra tutte le app" copre quelle che non lo fanno.
- **Barra:** finestra overlay trasparente, con esclusione dal gesto Indietro (180 dp; Android limita l'area esclusa per bordo).
- **Recenti:** Android non condivide l'elenco reale. Si ricostruisce dalle app aperte nelle ultime 24 ore, tolti gioco, launcher, inGameAssistant e preferite.
- **Nothing:** usa la modalità 102 (Vista pop-up di Nothing OS), senza bounds: dimensioni e posizione le decide il sistema.
  - **Perché:** con la modalità standard (5) Android 16 forza la barra di stato visibile finché c'è una finestra (`DisplayPolicy.updateSystemBarsLw`, `InsetsPolicy.updateSystemBars`) e un'app non può impedirlo. La 102 non rientra in quel controllo, quindi dovrebbe valere la richiesta del gioco di nasconderla. Dedotto dal codice AOSP e confermato dall'utente con una prova su un telefono Nothing (30/12/2026).
  - **Fonte del valore:** il progetto pubblico Itscrazyshivam/my_smart_sidebar, senza licenza: usata l'informazione, non il codice.
  - **Rischio:** secondo quel progetto un'app già aperta in background può restare invisibile. `CLEAR_TASK`, già presente, dovrebbe evitarlo. Se non basta, serve `setSourceInfo`, un'API nascosta.
  - **Scartati:** striscia nera sopra la barra (permesso di accessibilità, copre il gioco); Shizuku.
- **Vivo:** usa valori propri (modalità 106 ed extra dedicati) ricavati da un progetto open source, non provati su un telefono.
- **Avvio del telefono e aggiornamento dell'app:** il servizio riparte da solo.

## Limiti noti
- La finestra fluttuante può aprirsi a schermo intero; il menù dice se il telefono dichiara il supporto.
- Un gioco può nascondere le finestre sovrapposte: in quel caso la barra non compare.
- Alcune marche chiudono i servizi in background se non si esclude l'app dal risparmio energetico.
