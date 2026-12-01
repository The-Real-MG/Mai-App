# Mai App - progetto Android (Kotlin + Jetpack Compose)

App per tenere traccia delle abitudini quotidiane. Si compila da GitHub, senza Android Studio.

## Caricare su GitHub
1. Crea un repository (pubblico, se vuoi usare GitHub Pages per l'informativa privacy).
2. Estrai lo zip sul PC e carica TUTTI i file mantenendo le cartelle ("Add file" -> "Upload files").
   Le cartelle nascoste (`.github`) vanno create con "Create new file" scrivendo il percorso
   `.github/workflows/build-apk.yml` e incollando il contenuto.
3. Ad ogni "Commit changes" parte la build: scheda **Actions** -> attendi la spunta verde -> scarica l'artifact **app-apk**
   -> estrai lo zip e installa l'APK sul telefono.
4. Se la build fallisce: apri il passaggio "Build release APK", copia le righe `e: file:///...` e mandale a Claude.

## Dove si cambiano le cose
- Nome sviluppatore (intro e crediti): `DEV_NAME` in `app/src/main/java/com/maiapp/app/Theme.kt`
- Colori: `LightPalette` / `DarkPalette` in `Theme.kt`; colori delle abitudini: `HabitColors`
- Icone: `Icons.kt`
- Schermata Home: `Home.kt`; Statistiche/Profilo/Impostazioni: `Screens.kt`; Nuova/Modifica abitudine: `Editor.kt`
- Pacchetto: `com.maiapp.app` (non cambiarlo dopo la pubblicazione)

## Google Play
Vedi `store/TESTI_SCHEDA_STORE.txt` e il formato AAB con i 4 Secrets GitHub
(`UPLOAD_KEYSTORE_B64`, `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`, `UPLOAD_KEY_PASSWORD`).
La chiave `app/release.jks` e' nuova e serve solo per l'APK di prova; quella per Google Play e' separata e segreta.
