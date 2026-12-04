package com.shadowstudiolabs.newyear2027.ui.games

import com.shadowstudiolabs.newyear2027.R

data class SantaRunSceneConfig(
    val id: Int,
    val name: String,
    val imageRes: Int,
    /** Top edge of the authored running surface, in source-image coordinates. */
    val groundY: Int,
    val backgroundSpeedMultiplier: Float
) {
    val groundNormalized: Float get() = groundY / IMAGE_HEIGHT.toFloat()

    companion object {
        const val IMAGE_WIDTH = 1086
        const val IMAGE_HEIGHT = 362
        // The grass begins lower than the snow platforms in the three winter scenes.
        val ALL = listOf(
            SantaRunSceneConfig(0, "Moonlit Christmas Village", R.drawable.santa_scene_1, 286, 1.0f),
            SantaRunSceneConfig(1, "Candy Cane Kingdom", R.drawable.santa_scene_2, 286, 1.0f),
            SantaRunSceneConfig(2, "Christmas in New York", R.drawable.santa_scene_3, 301, 1.0f),
            SantaRunSceneConfig(3, "Tropical Jungle", R.drawable.santa_scene_4, 307, 1.0f)
        )

        /** Scenes that are always available without watching a rewarded ad. */
        val FREE_SCENE_IDS = setOf(0)

        /**
         * A scene is accessible when it is free or has been permanently
         * unlocked through a rewarded ad. This is the single source of
         * truth the ready screen uses to render the locked / unlocked state.
         */
        fun isUnlocked(sceneId: Int, unlockedSceneIds: Set<Int>): Boolean =
            FREE_SCENE_IDS.contains(sceneId) || unlockedSceneIds.contains(sceneId)
    }
}

fun santaRunScene(id: Int): SantaRunSceneConfig =
    SantaRunSceneConfig.ALL.getOrElse(id) { SantaRunSceneConfig.ALL.first() }
