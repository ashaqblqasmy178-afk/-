package com.example.game.model

enum class GamePhase {
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class ControlMode {
    DRAG,
    BUTTONS
}

enum class ShipStyle(
    val primaryR: Float,
    val primaryG: Float,
    val primaryB: Float,
    val accentR: Float,
    val accentG: Float,
    val accentB: Float
) {
    CYAN_FALCON(0.08f, 0.85f, 1.0f, 1.0f, 0.18f, 0.65f),
    CRIMSON_ARROW(1.0f, 0.22f, 0.35f, 1.0f, 0.72f, 0.12f),
    GOLD_STAR(1.0f, 0.78f, 0.15f, 0.12f, 0.92f, 0.88f)
}

enum class ObstacleType {
    MONOLITH,
    LOW_BARRIER,
    MOVING_DRONE
}

enum class PickupType {
    CRYSTAL,
    SHIELD_ORB,
    BOOST_PAD
}

data class GameHudState(
    val phase: GamePhase = GamePhase.MENU,
    val score: Int = 0,
    val sessionBest: Int = 0,
    val crystals: Int = 0,
    val combo: Int = 1,
    val wave: Int = 1,
    val speedKmh: Int = 180,
    val hasShield: Boolean = false,
    val boostRemainingSec: Float = 0f,
    val controlMode: ControlMode = ControlMode.DRAG,
    val soundEnabled: Boolean = true,
    val shipStyle: ShipStyle = ShipStyle.CYAN_FALCON
)
