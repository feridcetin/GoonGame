package com.feridcetin.goon_game.logic

import kotlin.math.abs
import kotlin.math.sqrt

data class HexCoord(val q: Int, val r: Int, val s: Int = -q - r) {
    init {
        require(q + r + s == 0) { "Invalid hex coordinates: q=$q, r=$r, s=$s" }
    }

    fun toPixel(size: Float): Pair<Float, Float> {
        val x = size * (sqrt(3.0) * q + sqrt(3.0) / 2 * r)
        val y = size * (3.0 / 2 * r)
        return Pair(x.toFloat(), y.toFloat())
    }

    fun distance(other: HexCoord): Int {
        return (abs(q - other.q) + abs(r - other.r) + abs(s - other.s)) / 2
    }

    fun neighbors(): List<HexCoord> {
        return listOf(
            HexCoord(q + 1, r),     // 0: Sağ
            HexCoord(q + 1, r - 1), // 1: Sağ-Üst
            HexCoord(q, r - 1),     // 2: Sol-Üst
            HexCoord(q - 1, r),     // 3: Sol
            HexCoord(q - 1, r + 1), // 4: Sol-Alt
            HexCoord(q, r + 1)      // 5: Sağ-Alt
        )
    }

    fun direction(dir: Int): HexCoord {
        return neighbors()[dir.mod(6)]
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HexCoord) return false
        return q == other.q && r == other.r
    }

    override fun hashCode(): Int = 31 * q + r
}

enum class Player {
    PURPLE, TEAL, NONE;
    fun opponent(): Player = when (this) {
        PURPLE -> TEAL
        TEAL -> PURPLE
        else -> NONE
    }
}

data class Piece(
    var coord: HexCoord,
    val player: Player,
    var id: Int = 0
) {
    fun copy(): Piece = Piece(coord.copy(), player, id)
}

sealed class Move {
    data class MovePiece(val pieceId: Int, val direction: Int) : Move()
    data class PushPiece(val pieceId: Int, val direction: Int) : Move()
}

data class PushResult(
    val success: Boolean,
    val capturedCount: Int,
    val capturedPlayer: Player?
)

data class ValidMove(
    val piece: Piece,
    val direction: Int,
    val type: Type,
    val targetCoord: HexCoord,
    val score: Int = 0
) {
    enum class Type { MOVE, PUSH }
}

class Board {
    companion object {
        const val BOARD_RADIUS = 4
        const val WINNING_PUSH_COUNT = 6 // Abalone: 6 top
    }

    private val pieces = mutableListOf<Piece>()
    private val capturedPieces = mutableMapOf(Player.PURPLE to 0, Player.TEAL to 0)

    init {
        setupInitialPosition()
    }

    private fun setupInitialPosition() {
        pieces.clear()
        capturedPieces[Player.PURPLE] = 0
        capturedPieces[Player.TEAL] = 0

        // ✅ ABALONE STANDART BAŞLANGIÇ POZİSYONU (14 top her oyuncu)

        // MOR (PURPLE) - Üst taraf
        val purpleCoords = listOf(
            // Sıra 1 (en üst, 5 top)
            HexCoord(-2, -4), HexCoord(-1, -4), HexCoord(0, -4),
            HexCoord(1, -4), HexCoord(2, -4),
            // Sıra 2 (4 top)
            HexCoord(-2, -3), HexCoord(-1, -3), HexCoord(0, -3), HexCoord(1, -3),
            // Sıra 3 (3 top)
            HexCoord(-1, -2), HexCoord(0, -2), HexCoord(1, -2),
            // Sıra 4 (2 top) - Abalone'da yok, ama 14 top için gerekli
            HexCoord(0, -1), HexCoord(1, -1)
        ).filter { isValidCoordinate(it) }

        // MAVİ (TEAL) - Alt taraf
        val tealCoords = listOf(
            // Sıra 1 (en alt, 5 top)
            HexCoord(-2, 4), HexCoord(-1, 4), HexCoord(0, 4),
            HexCoord(1, 4), HexCoord(2, 4),
            // Sıra 2 (4 top)
            HexCoord(-1, 3), HexCoord(0, 3), HexCoord(1, 3), HexCoord(2, 3),
            // Sıra 3 (3 top)
            HexCoord(-1, 2), HexCoord(0, 2), HexCoord(1, 2),
            // Sıra 4 (2 top)
            HexCoord(-1, 1), HexCoord(0, 1)
        ).filter { isValidCoordinate(it) }

        purpleCoords.forEachIndexed { index, coord ->
            pieces.add(Piece(coord, Player.PURPLE, index))
        }

        tealCoords.forEachIndexed { index, coord ->
            pieces.add(Piece(coord, Player.TEAL, index + 14))
        }
    }

    fun getAllPieces(): List<Piece> = pieces.toList()

    fun getPiecesForPlayer(player: Player): List<Piece> =
        pieces.filter { it.player == player }

    fun getPieceAt(coord: HexCoord): Piece? =
        pieces.find { it.coord == coord }

    fun isValidCoordinate(coord: HexCoord): Boolean {
        return coord.distance(HexCoord(0, 0)) <= BOARD_RADIUS
    }

    fun isValidMove(piece: Piece, direction: Int): Boolean {
        val targetCoord = piece.coord.direction(direction)
        if (!isValidCoordinate(targetCoord)) return false
        return getPieceAt(targetCoord) == null
    }

    fun movePiece(piece: Piece, direction: Int): Boolean {
        if (!isValidMove(piece, direction)) return false
        val targetCoord = piece.coord.direction(direction)
        piece.coord = targetCoord
        return true
    }

    /**
     * Abalone Sumito: İtme mekaniği
     * 2>1, 3>2, 3>1 (3 savunma yok!)
     */
    fun canPush(fromCoord: HexCoord, direction: Int, player: Player): Boolean {
        val targetCoord = fromCoord.direction(direction)
        val targetPiece = getPieceAt(targetCoord) ?: return false

        // Kendi topunu ittiremezsin
        if (targetPiece.player == player) return false

        var friendlyCount = 1
        var enemyCount = 1
        var currentCoord = fromCoord

        // Geriye doğru kendi toplarını say (max 2 daha)
        val oppositeDir = (direction + 3) % 6
        for (i in 1..2) {
            val backCoord = currentCoord.direction(oppositeDir)
            val backPiece = getPieceAt(backCoord)
            if (backPiece?.player == player) {
                friendlyCount++
                currentCoord = backCoord
            } else break
        }

        // İleriye doğru rakip toplarını say (max 2)
        currentCoord = targetCoord
        for (i in 1..2) {
            val nextCoord = currentCoord.direction(direction)
            val nextPiece = getPieceAt(nextCoord)
            if (nextPiece?.player == targetPiece.player) {
                enemyCount++
                currentCoord = nextCoord
            } else break
        }

        // Abalone kuralları: friendly > enemy, max 3 friendly, max 2 enemy
        return friendlyCount > enemyCount && friendlyCount <= 3 && enemyCount in 1..2
    }

    fun executePush(fromCoord: HexCoord, direction: Int, player: Player): PushResult {
        if (!canPush(fromCoord, direction, player)) {
            return PushResult(false, 0, null)
        }

        val targetCoord = fromCoord.direction(direction)
        val targetPiece = getPieceAt(targetCoord)!!
        val enemyPlayer = targetPiece.player

        val pushedPieces = mutableListOf<Piece>()
        var currentCoord = targetCoord

        while (true) {
            val piece = getPieceAt(currentCoord) ?: break
            if (piece.player != enemyPlayer) break
            pushedPieces.add(piece)
            currentCoord = currentCoord.direction(direction)
        }

        val isOffBoard = !isValidCoordinate(currentCoord)
        var capturedCount = 0

        pushedPieces.asReversed().forEach { piece ->
            val newCoord = piece.coord.direction(direction)
            if (isValidCoordinate(newCoord)) {
                piece.coord = newCoord
            } else {
                pieces.remove(piece)
                capturedCount++
            }
        }

        if (capturedCount > 0) {
            capturedPieces[player] = capturedPieces.getOrDefault(player, 0) + capturedCount
        }

        return PushResult(true, capturedCount, if (capturedCount > 0) enemyPlayer else null)
    }

    fun getValidMoves(player: Player): List<Move> {
        val moves = mutableListOf<Move>()
        val playerPieces = getPiecesForPlayer(player)

        playerPieces.forEach { piece ->
            for (dir in 0..5) {
                if (isValidMove(piece, dir)) {
                    moves.add(Move.MovePiece(piece.id, dir))
                }
                if (canPush(piece.coord, dir, player)) {
                    moves.add(Move.PushPiece(piece.id, dir))
                }
            }
        }

        return moves
    }

    fun checkWinner(): Player? {
        // 6 top yakalayan kazanır
        capturedPieces.forEach { (player, count) ->
            if (count >= WINNING_PUSH_COUNT) return player
        }

        // Tüm topları biten kaybeder
        if (getPiecesForPlayer(Player.PURPLE).isEmpty()) return Player.TEAL
        if (getPiecesForPlayer(Player.TEAL).isEmpty()) return Player.PURPLE

        return null
    }

    fun getScore(player: Player): Int =
        capturedPieces.getOrDefault(player, 0)

    fun copy(): Board {
        val newBoard = Board()
        newBoard.pieces.clear()
        newBoard.pieces.addAll(pieces.map { it.copy() })
        newBoard.capturedPieces.clear()
        newBoard.capturedPieces.putAll(capturedPieces)
        return newBoard
    }
}