package com.example.snakegame.model

data class MainMenuState(
    val currentScreen: GameScreen = GameScreen.MAIN_MENU,
    val selectedIndex: Int = 0,
    val gameMode: GameMode = GameMode.NORMAL,
    val campaignLevel: Int = 1,
    val showKeypad: Boolean = true,
    val showDpad: Boolean = true,
    val appTheme: AppTheme = AppTheme.DARK,
    // Plansza 20x25
    val cols: Int = 20,
    val rows: Int = 25,
    val mapType: MapType = MapType.OPEN,
    val snake: List<Position> = listOf(Position(10, 12), Position(10, 13), Position(10, 14)),
    val food: Position = Position(10, 5),
    val direction: Direction = Direction.UP,
    val nextDirection: Direction = Direction.UP,
    val gameStatus: GameStatus = GameStatus.IDLE,
    val score: Int = 0,
    val highScores: List<Int> = listOf(500, 300, 200, 100, 50),
    val menuItems: List<String> = listOf(
        "Nowa gra",
        "Najlepsze wyniki",
        "Ustawienia",
        "Pomoc",
        "Wyjdź"
    )
) {
    val currentMenuItems: List<String>
        get() = when {
            currentScreen == GameScreen.GAME && gameStatus == GameStatus.PAUSED ->
                listOf("Kontynuuj", "Nowa gra", "Ustawienia", "Wyjdź do menu głównego")
            currentScreen == GameScreen.MAIN_MENU ->
                listOf("Nowa gra", "Najlepsze wyniki", "Ustawienia", "Pomoc", "Wyjdź")
            currentScreen == GameScreen.NEW_GAME_MENU ->
                listOf("Tryb Normalny", "Kampania (Poziom $campaignLevel)", "Powrót do menu")
            currentScreen == GameScreen.HIGH_SCORES ->
                listOf("Powrót do menu")
            currentScreen == GameScreen.SETTINGS ->
                listOf(
                    "Dźwięk: Włączony",
                    "Wibracje: Włączone",
                    if (showKeypad) "Klawiatura: Widoczna" else "Klawiatura: Ukryta",
                    if (showDpad) "D-Pad: Widoczny" else "D-Pad: Ukryty",
                    "Motyw: ${appTheme.displayName}",
                    "Powrót do menu"
                )
            currentScreen == GameScreen.HELP ->
                listOf("Powrót do menu")
            else -> emptyList()
        }
}
