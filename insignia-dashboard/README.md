# Insignia Dashboard v1.1 (`GM_P_W08` / `CVD1810`)

Ultra-lekki, natywny dashboard / launcher w **Kotlinie** zaprojektowany specjalnie pod pionowe radia Android typu Tesla-style w **Oplu Insignia** (`ZXDZ`, `CVD1810-WJ`, `GM_P_W08`, jądro `3.18.79+`).

## Nowości w wersji 1.1
- **Pogoda na żywo (Open-Meteo)** — automatycznie z pozycji GPS, bez klucza API, z cache na 20 minut.
- **Komputer pokładowy (Trip)** — dystans (`km`), czas jazdy, średnia i maksymalna prędkość + przycisk `Reset`.
- **Wbudowane radio internetowe (1 klik)** — RMF FM, Radio ZET, Eska, Antyradio, Radio 357 grające od razu w dashboardzie.
- **Suwak jasności ekranu + przycisk Dzień / Noc** — szybkie przyciemnianie ekranu po zmroku (działa bez dodatkowych uprawnień).
- **Ekran Ustawień** (ikona koła zębatego) — wybór motywu (`OPC Red`, `Ice Cyan`, `Minimal White`), przypisywanie aplikacji pod kafelki, dostęp do powiadomień (tytuły ze Spotify/YT), reset trasy, skrót do domyślnego launchera.
- **Nowoczesny pasek statusu** (`GPS`, `Wi-Fi`, `BT`) i subtelny gradient akcentu u góry ekranu.

## Jak zaktualizować na GitHubie (build APK)
1. Wrzuć zaktualizowany folder `app` (zastępując stare pliki) do swojego repozytorium na GitHubie.
2. Build **`Build Android APK`** uruchomi się automatycznie w zakładce **Actions**.
3. Pobierz **`insignia-dashboard-apk`**, rozpakuj i zainstaluj `app-debug.apk` na radiu (nadpisze v1.0 bez usuwania ustawień!).
