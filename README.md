# Foreground

**Timpul tău, din nou în prim-plan.**

Foreground este o aplicație Android care învață, direct pe telefon, orele în care timpul petrecut în câteva aplicații alese de utilizator „se lungește” fără să fi hotărât asta. În acele momente nu blochează nimic: îți arată un scurt ecran de pauză chiar când deschizi aplicația, îți spune de ce a apărut și îți propune una dintre propriile tale activități. „Close app” este o singură atingere; „Open anyway” devine activ după 5 secunde. În orele tale obișnuite ecranul devine gri, iar seara, înainte de culcare, aplicația pornește o liniștire (gri + Nu deranja, apelurile sună în continuare).

Ideea pornește din studii publicate: avertizările despre timpul petrecut pe telefon nu schimbă mare lucru, dar o pauză scurtă exact în momentul deschiderii unei aplicații, plus o alternativă concretă, reduce deschiderile. Foreground e pentru oamenii care și-au pus deja o limită de timp și au apăsat „ignoră”. Nu are cont, nu are clasamente și nu folosește limbaj de tip „dependență” sau „detox”.

Acest repository conține **aplicația Android**, adică cea mai mare parte a codului. Backend-ul (FastAPI pe Azure, texte generate cu AI) este în [AndreiChesa/Hackaton](https://github.com/AndreiChesa/Hackaton).

## Tehnologii folosite

**Limbaje**

- Kotlin 2.2 (aplicația Android)
- Python 3.13 (backend-ul, în repository-ul [Hackaton](https://github.com/AndreiChesa/Hackaton))
- Bash (scriptul de pregătire a demo-ului)

**Framework-uri și biblioteci (Android)**

- Jetpack Compose + Material 3 (interfața), Compose BOM 2026.02
- AndroidX Lifecycle și ViewModel, Kotlin Coroutines și Flow
- Room 2.8 (baza de date locală, cu KSP)
- MapLibre Android SDK 13.8 (harta)
- OkHttp 4.12 (rețea), kotlinx.serialization (JSON)
- Teste: JUnit 4, Robolectric, kotlinx-coroutines-test, OkHttp MockWebServer
- Build: Gradle (Kotlin DSL), Android Gradle Plugin 9.5, minSdk 35 (Android 15), targetSdk 37

**API-uri**

- Android `UsageStatsManager` (evenimentele de folosire a aplicațiilor, citite doar pe telefon)
- Android foreground service, notificări, „Display over other apps”, acces la Nu deranja (`NotificationManager`), setarea de sistem pentru ecran gri (daltonizer, prin `WRITE_SECURE_SETTINGS`), locație la cerere
- **Azure Maps**: Render API (dalele hărții) și Search API (sălile de sport de pe hartă); fără cheie, harta folosește dalele OpenStreetMap
- **Backend-ul nostru** (FastAPI pe Azure App Service): `POST /api/suggestions` și `POST /api/weekly-review`
- **Google Gemini** (prin backend): sugestii de activități și recenzia săptămânală, cu text de rezervă dacă AI-ul nu răspunde

**Infrastructură**

- Azure App Service (Linux) pentru backend, deploy cu GitHub Actions
- GitHub Issues și Pull Requests cu review obligatoriu

## Cum funcționează

```mermaid
flowchart TD
    SYS["Android<br/>evenimente de folosire, locație, Nu deranja"]
    subgraph APP["Aplicația Android"]
        MON["Monitor<br/>foreground service"]
        DB[("Room<br/>minute pe oră, activități, streak")]
        DET["Detecție<br/>grila de risc, orele obișnuite"]
        INT["Intervenții<br/>pauză, heads-up, ecran gri, liniștire"]
        UI["Ecrane<br/>Tasks, Map, Profile"]
        API["Client backend<br/>cu cache"]
    end
    BE["Backend FastAPI<br/>doar agregate"]
    LLM["Gemini"]
    SYS --> MON --> DB --> DET --> INT --> SYS
    DB <--> UI
    UI --> API <--> BE --> LLM
```

1. **Configurare (onboarding).** Utilizatorul alege aplicațiile care îi iau timpul, scrie câteva interese și primele lui activități (cu durată), alege ora de culcare și dă permisiunile, fiecare explicată pe un card.
2. **Monitorizare.** Un foreground service citește evenimentele de folosire cât timp ecranul e pornit și le transformă în minute pe oră pentru aplicațiile alese. Evenimentele brute rămân pe telefon.
3. **Orele obișnuite.** Din ultimele 4 săptămâni (cu pondere mai mare pentru săptămânile recente) aplicația construiește o grilă zi × oră și găsește cel mult 5 ferestre în care timpul se lungește de obicei. Grila e vizibilă în Profile. Pragurile sunt într-un singur fișier, `detection/DetectionThresholds.kt`, testate cu un `Clock` fals.
4. **Ecranul de pauză.** De fiecare dată când deschizi o aplicație aleasă (după cel puțin un minut de pauză) și o dată după 15 minute într-o sesiune, apare o pauză care spune de ce a apărut și îți propune una dintre activitățile tale. „Close app” e primul buton; „Open anyway” se activează după 5 secunde. Nimic nu e blocat.
5. **Heads-up (opțional).** Cu 10 minute înainte de o oră obișnuită, cel mult o notificare pe zi; aplicația trimite cel mult trei notificări pe zi în total.
6. **Ecran gri și liniștire de seară.** În orele obișnuite ecranul devine gri (notificările merg în continuare). Cu o oră înainte de culcare începe liniștirea: gri + Nu deranja până la 04:00, iar apelurile sună în continuare. Totul se oprește dintr-o atingere.
7. **Activități și hartă.** Tabul Tasks ține activitățile tale și un streak săptămânal (o săptămână contează cu 5 din 7 zile active; streak-ul nu e afișat niciodată ca „pierdut”). Tabul Map arată activitățile cu loc și săli de sport din apropiere; „I'm here” verifică, cu o singură citire a locației, că ești la cel mult 150 m.
8. **AI, doar din agregate.** Backend-ul primește doar agregate (interese, timpul disponibil, răspunsurile la check-in-ul săptămânal, minute pe oră) și întoarce sugestii de activități și o recenzie săptămânală scrisă de Gemini. Aplicația le cere din timp și păstrează ultimul răspuns, deci pauza nu așteaptă niciodată după rețea.

**Reguli de produs:** datele brute de folosire și locația nu pleacă de pe telefon; nu există conturi; fiecare intervenție spune de ce a apărut și are un comutator în Profile; nimic nu blochează o aplicație.

## Structura codului

`app/src/main/java/com/example/wellness_phone/`

| Pachet | Ce face |
|---|---|
| `monitor` | Foreground service-ul care citește evenimentele de folosire și le adună pe ore |
| `detection` | Sesiuni, grila de risc, orele obișnuite, pragurile |
| `nudge` | Ecranul de pauză și alegerea activității propuse |
| `headsup` | Notificarea de dinainte de o oră obișnuită |
| `winddown` | Ecranul gri și liniștirea de seară (Nu deranja) |
| `streak` | Streak-ul săptămânal |
| `backend` | Clientul pentru API-ul FastAPI, cu cache |
| `data` | Room, repository-uri, Azure Maps, locație |
| `ui` | Ecranele Compose: onboarding, Tasks, Map, Profile, recenzia săptămânală |
| `demo` | Modul demo: date inventate, mutarea ceasului, comenzi ascunse (doar în build-ul debug) |

Documentație: [`docs/design.md`](docs/design.md) (design), [`docs/demo-script.md`](docs/demo-script.md) (demo pas cu pas), [`docs/pitch-script.md`](docs/pitch-script.md) (prezentarea). Arhitectura și regulile de date: issue [#1](https://github.com/AndreiChesa/Hackaton-app/issues/1).

## Rulare

Cerințe: Android Studio (JDK 25, inclus), un telefon sau emulator cu Android 15 (API 35) sau mai nou.

1. Pune cheile în `local.properties` (nu se urcă pe Git):
   ```properties
   AZURE_MAPS_KEY=...   # opțional: fără ea harta folosește OpenStreetMap
   API_KEY=...          # cheia backend-ului
   ```
2. Build, instalare și teste:
   ```bash
   ./gradlew assembleDebug          # build
   ./gradlew installDebug           # instalează pe telefonul conectat
   ./gradlew testDebugUnitTest      # testele unitare
   ./gradlew lint                   # lint
   ```
3. Pentru demo: `scripts/demo-setup.sh -f` instalează aplicația curată și dă permisiunea pentru ecranul gri prin adb. Pașii compleți sunt în [`docs/demo-script.md`](docs/demo-script.md).

## Echipă și mod de lucru

Lucrul e planificat în GitHub Issues, câte unul pe funcționalitate, cu criterii de acceptare. Fiecare schimbare intră printr-un pull request cu cel puțin o aprobare de la un coleg. Regulile echipei (pentru oameni și agenți de cod) sunt în [`CLAUDE.md`](CLAUDE.md).
