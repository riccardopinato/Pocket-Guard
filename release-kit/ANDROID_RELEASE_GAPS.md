# Pockara — Android release gaps (no certification)

Fonte immutabile `riccardopinato/Pocket-Guard@c0a773116295f98846a84d6da10ef570d19a969d`, applicationId `com.riccardopinato.pocketguard`. Stato `NOT_STORE_READY` e zero prove fisiche/Play indipendenti.

- [ ] targetSdk=36, compileSdk=36, versionCode=8 nel Gradle attuale, package storico com.riccardopinato.pocketguard da preservare.
- [ ] PRELAUNCH_PRO_PREVIEW è isolato alla variante **debug**; il build type **release** imposta false. Rieseguire QA su AAB firmato ed entitlement Play reale: il cambio sorgente non certifica Billing, firma o pubblicazione.
- [ ] Verificare il servizio FGS specialUse e dichiarazione Console, notifica/stop e comportamento a schermo bloccato su OEM differenti.
- [ ] Confermare Google Play Billing pro_lifetime: test purchase, pending, restore, revoke, refund e entitlement di produzione.
- [ ] Signing da variabili ambiente: certificato di upload, SHA-256 AAB e continuità con installazioni esistenti ancora da certificare.

- [ ] Generare **solo dopo approvazione** AAB firmato una volta, con SHA-256, upload certificate, versionCode monotono e package continuity.
- [ ] QA installazione, upgrade conservativo, consent/permission revoke, background, batteria/OEM, operazioni principali su device reali, tracce identificate dall'artifact.
- [ ] Data Safety pubblica, policy app-specific HTTPS e in-app, dichiarazioni FGS/Ads/Billing se applicabili, screenshot/asset da release effettiva.
- [ ] Distribuzione Play e release approval restano azioni del titolare, non sono autorizzate da questa PR.
