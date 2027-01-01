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

---

## 🔊 Zasoby audio i licencje

Kod źródłowy projektu udostępniany jest na licencji [MIT](LICENSE).

- **Dźwięki menu i klawiatury:** generowane systemowo przez `android.media.ToneGenerator`.
- **Efekty dźwiękowe rozgrywki (`app/src/main/res/raw/`):** pochodzą z paczki **[Interface Sounds](https://kenney.nl/assets/interface-sounds)** autorstwa **Kenney** na licencji **[CC0 1.0 Universal (Public Domain)](https://creativecommons.org/publicdomain/zero/1.0/)**:
  - `sfx_eat.ogg` (`drop_002.ogg`) — zjedzenie punktu
  - `sfx_bonus.ogg` (`confirmation_001.ogg`) — zjedzenie bonusu 2×2
  - `sfx_start.ogg` (`maximize_008.ogg`) — rozpoczęcie gry
  - `sfx_level_up.ogg` (`maximize_006.ogg`) — przejście przez portal poziomu w Kampanii
  - `sfx_victory.ogg` (`confirmation_002.ogg`) — ukończenie Kampanii
  - `sfx_game_over.ogg` (`minimize_006.ogg`) — kolizja / koniec gry
