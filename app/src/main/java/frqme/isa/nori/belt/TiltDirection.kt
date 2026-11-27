package frqme.isa.nori.belt

/**
 * Belt placement + perspective presets.
 *
 * RIGHT (default): belt sits on the phone's right edge and leans left.
 * LEFT:            belt sits on the phone's left edge and leans right.
 *
 * Keeping both here means a future settings toggle only swaps the enum value.
 */
enum class TiltDirection(
    val homeRotationZ: Float,
    val homeRotationY: Float,
    val cardRotationZ: Float,
    val cardRotationY: Float,
    val cardSide: Float,
) {
    RIGHT(
        homeRotationZ = 3f,
        homeRotationY = -9f,
        cardRotationZ = -8f,
        cardRotationY = 10f,
        cardSide = 1f,
    ),
    LEFT(
        homeRotationZ = -3f,
        homeRotationY = 9f,
        cardRotationZ = 8f,
        cardRotationY = -10f,
        cardSide = -1f,
    ),
}
