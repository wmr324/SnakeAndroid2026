# Retro Snake Game (Android)

Klasyczna gra w Węża (*Snake*) stworzona na platformę Android przy użyciu **Jetpack Compose** oraz **Kotlina**, łącząca nowoczesną architekturę Material 3 z kultowym klimatem retro (inspirowanym klasycznymi telefonami Nokia oraz grami arcade).

---

## 🚀 Funkcje gry

- **Plansza 20x25 z szachownicą**: Optymalny rozmiar planszy z płynnym przenikaniem przez krawędzie ekranu (*wrap-around*) w trybie normalnym.
- **Tryb Kampanii**: Różnorodne mapy z przeszkodami (np. mapy `BOX` oraz `RAILS`).
- **Sterowanie w stylu retro**:
  - Wirtualny krzyżak (**D-Pad**) z przyciskami *Wybierz* i *Wstecz*.
  - **Klawiatura numeryczna** w stylu Nokii (1-9, 0, *, #).
  - **Sterowanie dotykowe (Gesty Swipe)** bezpośrednio na planszy gry.
  - Pełna konfigurowalność: możliwość ukrywania lub pokazywania kontrolk(D-Pad / Klawiatura) w menu ustawień.
- **Pauza i wznawianie**: Menu pauzy w stylu Nokii z opcją "Kontynuuj".
- **Tablica wyników (Top 5 Leaderboard)**: Trwały zapis najlepszych wyników na urządzeniu (`SharedPreferences`).
- **Motywy graficzne**:
  - **Ciemny (Dark)** z Material You (Android 12+).
  - **Jasny (Light)** z Material You (Android 12+).
  - **Nokia 3310 (Monochromatyczny Zielony)**: Ściśle dwukolorowy motyw retro (zielony ekran LCD i ciemne piksele).

---

## 🛠️ Stos technologiczny

- **Język:** Kotlin
- **UI:** Jetpack Compose (Material 3)
- **Architektura:** MVVM (ViewModel + StateFlow)
- **Asynchroniczność:** Kotlin Coroutines (Pętla gry w czasie rzeczywistym)
- **Przechowywanie danych:** SharedPreferences (Leaderboard i ustawienia)

---

## 🕹️ Wymagania i Uruchomienie

1. **Min. SDK:** Android 8.0 (API 26)
2. **Zalecane SDK:** Android 14+ (API 34+)
3. Otwórz projekt w **Android Studio** (zalecana wersja Jellyfish lub nowsza).
4. Zsynchronizuj zależności Gradle i uruchom aplikację na emulatorze lub fizycznym urządzeniu.
