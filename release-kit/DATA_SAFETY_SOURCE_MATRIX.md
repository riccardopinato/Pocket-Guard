# Pockara — Data Safety source matrix (NOT APPROVED)

`SOURCE_ONLY_DATA_FLOW_INVENTORY`; `riccardopinato/Pocket-Guard@c0a773116295f98846a84d6da10ef570d19a969d`. NON è un modulo Google Data Safety, una privacy policy pubblica o una prova osservata del traffico della build firmata.

| Flusso o superficie | Fatto da sorgente / prova mancante |
|---|---|
| 1 | Accelerometro/giroscopio e profili di calibrazione: individuare storage, durata sessione e dati storici salvati. |
| 2 | PIN locale/biometria: verificare segreti, chiavi, migrazione, reset e backup Android in combinazione con la sicurezza del dispositivo. |
| 3 | Billing one-time pro_lifetime: token acquisto/restore/revoca e SDK Google, senza presumere che non esistano flussi remoti. |
| 4 | Servizio foreground specialUse, notifiche, vibrazione e eventuali flash: controllare permessi e disclosure. |

Fonti: `README.md`, `app/build.gradle.kts`, `app/src/main/java/com/riccardopinato/pocketguard/detection/SmartProtectionEngine.kt`, `app/src/main/java/com/riccardopinato/pocketguard/billing/BillingRepository.kt`.

- [ ] Merged manifest, dipendenze transitive, effettivi flussi rete, retention, identificativi, consent e SDK sulla stessa release AAB con SHA.
- [ ] Policy HTTPS pubblicata e coerente con dichiarazioni, link in-app, revoca consensi, cancellazione e gestione backup.
- [ ] Owner/legale verificano la veridicità di ogni risposta Play; nessuna affermazione di zero raccolta dati è certificata.
