This app launches Mumla when the radio powers on and monitors it, automatically restarting it if it crashes.

# Release note

## 1.3-IW2DPO (29-11-2026)
- **"Mostra sopra altre app" chiesto in automatico**: all'apertura, 
se il permesso manca, si apre da sola la pagina giusta (basta attivare l'interruttore). 
Se il firmware non ha quella pagina prova la lista generale e poi i dettagli dell'app. 
Il pulsante 1 mostra ✔ quando il permesso è attivo.

- **Nuovo `concedi_permessi.bat`**: dal PC via USB installa l'APK e 
concede senza tocchi "Mostra sopra altre app" ed esclusione batteria. 
Android non permette a un'app di concedersi questo permesso da sola.

- **Piano B senza permesso**: se il permesso manca, Mumla viene 
aperta con una notifica a schermo intero (come una chiamata): 
a schermo spento o bloccato si apre da sola, a schermo acceso basta toccarla.



## 1.2-IW2DPO (22-11-2026)
- Receiver di avvio con priorità alta: prima era l'ultimo di 43 (circa 1 minuto di ritardo).
- Se lo schermo è spento lo accende per 10 s per aprire Mumla.

## 1.1-IW2DPO
- Modalità di controllo: processo chiuso / tolta dalle recenti / sempre in primo piano.

## 1.0-IW2DPO
- Watchdog ogni 60 s con ping a Mumla e avvio all'accensione.
