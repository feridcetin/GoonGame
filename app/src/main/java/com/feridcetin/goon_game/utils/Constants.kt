package com.feridcetin.goon_game.utils

import android.graphics.Color

object Constants {

    const val SCREEN_WIDTH = 1080f
    const val SCREEN_HEIGHT = 1920f

    object Board {
        const val RADIUS = 4
        const val PIECES_PER_PLAYER = 9
        const val WINNING_CAPTURE_COUNT = 5

        const val HEX_SIZE = 60f
        const val HEX_WIDTH = 103.92f  // sqrt(3) * 60
        const val HEX_HEIGHT = 120f    // 2 * 60
        const val HEX_VERTICAL_SPACING = 90f  // 120 * 0.75

        const val PIECE_RADIUS = 45f
        const val PIECE_HEIGHT = 15f
    }

    object Colors {
        val PURPLE_PRIMARY = Color.parseColor("#E94560")
        val TEAL_PRIMARY = Color.parseColor("#0F3460")
        val BACKGROUND_DARK = Color.parseColor("#0B0B1E")
        val ACCENT_GOLD = Color.parseColor("#FFD700")

        val HEX_DEFAULT = Color.parseColor("#1A1A3A")
        val HEX_EDGE = Color.parseColor("#2A2A4A")
        val HEX_SELECTED = Color.parseColor("#FFD700")
        val HEX_VALID_MOVE = Color.parseColor("#2A4A2A")
    }

    object Animation {
        const val PIECE_MOVE_DURATION = 300L
        const val PIECE_PUSH_DURATION = 200L
        const val CAPTURE_DURATION = 500L
    }

    object AI {
        const val DEFAULT_DEPTH = 4
        const val WIN_SCORE = 100000
    }

    object Ads {
        const val BANNER_AD_UNIT_ID = "ca-app-pub-2120666198065087/8409915273"
        const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-2120666198065087/4802667167"
        const val APP_ID = "ca-app-pub-2120666198065087~4531204425"
    }

    object Game {
        const val BOARD_RADIUS = 4
        const val WINNING_CAPTURES = 6
        const val PIECES_PER_PLAYER = 14
    }
}