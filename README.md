# Controllo LED RGB e Disegno - Solo per Samsung Galaxy Tab 10.1 (GT-N8000)

**IMPORTANTE:** Questa applicazione è progettata specificamente per il tablet **Samsung Galaxy Tab 10.1 modello GT-N8000**. L'uso su altri dispositivi non è garantito a causa del supporto hardware specifico per l'emettitore infrarossi (IR) integrato.

## Descrizione
Un'applicazione multifunzione che combina creatività e controllo domotico. Permette di disegnare a mano libera (ottimizzato per la S-Pen) e di controllare strisce LED RGB tramite il sensore infrarossi del tablet.

## Funzionalità Principali

### 1. Funzione Disegno
*   **Tela a mano libera**: Disegna con diverse dimensioni del tratto basate sulla pressione (ottimizzato per S-Pen).
*   **Gestione Colori**: Scegli il colore del tratto e dello sfondo.
*   **Salvataggio e Caricamento**: Salva i tuoi disegni nella galleria del tablet e caricali per modificarli in seguito.

### 2. Telecomando IR
*   **Pannello di Controllo**: Replica un telecomando standard per strisce LED RGB a 24 tasti.
*   **Configurazione Personalizzata**: Possibilità di rinominare i tasti e associare codici IR personalizzati (es. per ventole Vortice o altri dispositivi).
*   **Codici Predefiniti**: Include già i codici NEC standard per la maggior parte delle centraline LED economiche.

### 3. DJ LED RGB (Sincronizzazione Musicale)
Questa è la funzione avanzata che trasforma il tablet in una centralina ritmica:
*   **Analisi in Tempo Reale**: Il microfono del tablet ascolta la musica ambientale.
*   **Visualizer Animato**: Un grafico a barre sul display mostra la musica che "si muove" con il ritmo.
*   **Sensibilità Regolabile**: Uno slider permette di calibrare la reattività del sistema in base al volume della stanza.
*   **Modalità MULTI**: I LED cambiano colore automaticamente a ogni battito della musica per un effetto arcobaleno.
*   **Modalità Colore Singolo**: Scegli un colore fisso dalla griglia e i LED lampeggeranno (ON/OFF) a ritmo di musica mantenendo quella tinta.
*   **Accensione/Spegnimento Automatico**: All'attivazione del toggle "ACCESO", viene inviato il comando IR ON; allo spegnimento, viene inviato il comando OFF.

### 4. Telecomando Roomba
*   **Controllo iRobot**: Pannello dedicato per aspirapolvere iRobot Roomba serie 500.
*   **Comandi Inclusi**: Clean, Dock, Spot, Power e controlli direzionali (Avanti, Sinistra, Destra).
*   **Protocollo Nativo**: Implementa la codifica IR specifica di iRobot (8-bit, 38kHz).

## Requisiti Tecnici
*   **Dispositivo**: Samsung Galaxy Tab 10.1 GT-N8000.
*   **Hardware Necessario**: Emettitore Infrarossi funzionante.
*   **Permessi**: Richiede l'accesso al microfono (per la musica) e allo spazio di archiviazione (per i disegni).

## Note sullo Sviluppo
L'applicazione utilizza un algoritmo di analisi audio manuale per superare le limitazioni hardware dei vecchi driver audio su Android 4.x/5.x, garantendo una sincronizzazione precisa tra suono e segnali infrarossi.
