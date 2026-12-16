package com.example.snakegame.model

data class MainMenuState(
    val currentScreen: GameScreen = GameScreen.MAIN_MENU,
    val selectedIndex: Int = 0,
    val gameMode: GameMode = GameMode.NORMAL,
    val campaignLevel: Int = 1,
    val showKeypad: Boolean = true,
    val showDpad: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val appTheme: AppTheme = AppTheme.DARK,
    val snakeSpeed: SnakeSpeed = SnakeSpeed.NORMAL,
    val snakeSkin: SnakeSkin = SnakeSkin.PURPLE,
    val campaignCompleted: Boolean = false,
    val maxSnakeLength: Int = 3,
    val totalFoodEaten: Int = 0,
    val totalBonusCollected: Int = 0,
    val campaignsCompleted: Int = 0,
    val showExitConfirmation: Boolean = false,
    val showClearLeaderboardConfirmation: Boolean = false,
    // Plansza 20x25
    val cols: Int = 20,
    val rows: Int = 25,
    val mapType: MapType = MapType.OPEN,
    val selectedNormalMap: MapType = MapType.OPEN,
    val snake: List<Position> = listOf(Position(10, 12), Position(10, 13), Position(10, 14)),
    val food: Position = Position(10, 5),
    val bonusFood: Position? = null,
    val bonusTimer: Int = 0,
    val levelExit: Position? = null,
    val foodEatenCount: Int = 0,
    val direction: Direction = Direction.UP,
    val nextDirection: Direction = Direction.UP,
    val directionQueue: List<Direction> = emptyList(),
    val gameStatus: GameStatus = GameStatus.IDLE,
    val score: Int = 0,
    val highScores: List<HighScoreEntry> = defaultHighScores(),
    val pendingHighScore: Int? = null,
    val isNewBestRecord: Boolean = false,
    val lastPlayerName: String = "",
    val hasSavedGame: Boolean = false,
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
                buildList {
                    if (hasSavedGame) add("Kontynuuj")
                    add("Nowa gra")
                    add("Najlepsze wyniki")
                    add("Ustawienia")
                    add("Pomoc")
                    add("Wyjdź")
                }
            currentScreen == GameScreen.NEW_GAME_MENU ->
                listOf("Tryb Normalny (${selectedNormalMap.displayName})", "Kampania (Poziom $campaignLevel)", "Powrót do menu")
            currentScreen == GameScreen.NORMAL_MAP_SELECT ->
                listOf(
                    "Mapa: ${selectedNormalMap.displayName}",
                    "Rozpocznij grę",
                    "Powrót",
                )
            currentScreen == GameScreen.HIGH_SCORES ->
                listOf("Wyczyść wyniki", "Powrót do menu")
            currentScreen == GameScreen.SETTINGS ->
                listOf(
                    if (soundEnabled) "Dźwięk: Włączony" else "Dźwięk: Wyłączony",
                    if (vibrationEnabled) "Wibracje: Włączone" else "Wibracje: Wyłączone",
                    if (showKeypad) "Klawiatura: Widoczna" else "Klawiatura: Ukryta",
                    if (showDpad) "D-Pad: Widoczny" else "D-Pad: Ukryty",
                    "Szybkość: ${snakeSpeed.displayName}",
                    "Motyw: ${appTheme.displayName}",
                    "Skórka węża: ${snakeSkin.displayName}" + if (snakeSkin == SnakeSkin.GOLD && !campaignCompleted) " (Zablokowana)" else "",
                    "Powrót do menu"
                )
            currentScreen == GameScreen.HELP ->
                listOf("Powrót do menu")
            else -> emptyList()
        }
}

fun defaultHighScores(): List<HighScoreEntry> = listOf(
    HighScoreEntry("Nokia", 500, "Normalny", "Normal"),
    HighScoreEntry("Mistrz", 300, "Kampania", "Szybki"),
    HighScoreEntry("Gracz", 200, "Normalny", "Normal"),
    HighScoreEntry("Bot", 100, "Normalny", "Wolny"),
    HighScoreEntry("Start", 50, "Kampania", "Normal"),
)
