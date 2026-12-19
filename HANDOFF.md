# Handoff - android4-quaderni

## Stato del Progetto
L'applicazione è stata rinominata in **android4-quaderni**, tutti i riferimenti a repository GitHub precedenti sono stati rimossi o puliti, ed è configurata per essere pubblicata su un nuovo repository pubblico GitHub.

## Funzionalità Principali Implementate
1. **Funzione Disegno**: Tela a mano libera ottimizzata per S-Pen, gestione colori, salvataggio e caricamento disegni.
2. **Telecomando IR**: Pannello di controllo per strisce LED RGB, codici personalizzati e predefiniti (NEC).
3. **DJ LED RGB**: Sincronizzazione musicale in tempo reale tramite microfono del tablet, visualizer animato e modalità di cambio colore a ritmo.
4. **Telecomando Roomba**: Controllo dedicato per aspirapolvere iRobot Roomba serie 500 con protocollo IR nativo.

## Requisiti e Compatibilità
*   **Target principale**: Samsung Galaxy Tab 10.1 (GT-N8000) con emettitore IR integrato.
*   **Linguaggio**: Kotlin / Android SDK.
*   **UI**: XML Views / Custom Views (DrawingView, ColorPickerView, VisualizerView, MusicVisualizerView).

## Istruzioni per la Pubblicazione su GitHub
Per creare il nuovo repository pubblico e caricare il codice, eseguire i seguenti comandi nella root del progetto:

```bash
# Rimuovi il vecchio remote git se presente
git remote remove origin

# Inizializza o verifica il branch principale
git branch -M main

# Crea il nuovo repository pubblico su GitHub tramite GitHub CLI e fai il push
gh repo create android4-quaderni --public --source=. --remote=origin --push
```
