package com.feridcetin.goon_game.logic

/**
 * Oyun kuralları ve mantığını yöneten ana sınıf
 */
class GameLogic {

    private var board = Board()
    private var currentPlayer = Player.PURPLE
    private var gameState = GameState.PLAYING
    private var winner: Player? = null

    private val moveHistory = mutableListOf<GameMove>()
    private var lastMove: GameMove? = null

    enum class GameState {
        PLAYING, ANIMATING, GAME_OVER, PAUSED
    }

    data class GameMove(
        val player: Player,
        val moveType: MoveType,
        val pieceId: Int,
        val fromCoord: HexCoord,
        val toCoord: HexCoord,
        val capturedCount: Int = 0,
        val timestamp: Long = System.currentTimeMillis()
    )

    enum class MoveType {
        MOVE, PUSH, CAPTURE
    }

    // Callback'ler
    var onMoveMade: ((GameMove) -> Unit)? = null
    var onPieceCaptured: ((Player, Int) -> Unit)? = null
    var onGameOver: ((Player) -> Unit)? = null
    var onTurnChanged: ((Player) -> Unit)? = null

    fun initializeGame() {
        board = Board()
        currentPlayer = Player.PURPLE
        gameState = GameState.PLAYING
        winner = null
        moveHistory.clear()
        lastMove = null
    }

    fun getBoard(): Board = board
    fun getCurrentPlayer(): Player = currentPlayer
    fun getGameState(): GameState = gameState
    fun getWinner(): Player? = winner

    /**
     * Belirli bir taş için geçerli hamleleri getir
     */
    fun getValidMovesForPiece(piece: Piece): List<ValidMove> {
        if (piece.player != currentPlayer) return emptyList()
        if (gameState != GameState.PLAYING) return emptyList()

        val moves = mutableListOf<ValidMove>()

        for (direction in 0..5) {
            // Normal hareket
            if (board.isValidMove(piece, direction)) {
                val targetCoord = piece.coord.direction(direction)
                moves.add(ValidMove(
                    piece = piece,
                    direction = direction,
                    type = ValidMove.Type.MOVE,
                    targetCoord = targetCoord,
                    score = evaluateMove(piece, direction, false)
                ))
            }

            // İtme hamlesi
            if (board.canPush(piece.coord, direction, currentPlayer)) {
                val targetCoord = piece.coord.direction(direction)
                val capturedCount = calculateCaptureCount(piece.coord, direction)
                moves.add(ValidMove(
                    piece = piece,
                    direction = direction,
                    type = ValidMove.Type.PUSH,
                    targetCoord = targetCoord,
                    score = evaluateMove(piece, direction, true) + capturedCount * 1000
                ))
            }
        }

        return moves.sortedByDescending { it.score }
    }

    /**
     * Hamle yap - Yön indeksi ile (0-5)
     * Otomatik olarak itme veya hareket seçer
     */
    fun makeMove(piece: Piece, direction: Int): Boolean {
        if (gameState != GameState.PLAYING) return false
        if (piece.player != currentPlayer) return false

        val fromCoord = piece.coord

        // Önce itme kontrolü (eğer mümkünse itme yap)
        return if (board.canPush(fromCoord, direction, currentPlayer)) {
            executePush(piece, direction, fromCoord)
        } else {
            executeMove(piece, direction, fromCoord)
        }
    }

    private fun executeMove(piece: Piece, direction: Int, fromCoord: HexCoord): Boolean {
        if (!board.isValidMove(piece, direction)) return false

        val targetCoord = piece.coord.direction(direction)
        val success = board.movePiece(piece, direction)
        if (!success) return false

        val gameMove = GameMove(
            player = currentPlayer,
            moveType = MoveType.MOVE,
            pieceId = piece.id,
            fromCoord = fromCoord,
            toCoord = targetCoord
        )

        recordMove(gameMove)
        return true
    }

    private fun executePush(piece: Piece, direction: Int, fromCoord: HexCoord): Boolean {
        val result = board.executePush(piece.coord, direction, currentPlayer)
        if (!result.success) return false

        if (result.capturedCount > 0) {
            onPieceCaptured?.invoke(currentPlayer, result.capturedCount)
        }

        val moveType = if (result.capturedCount > 0) MoveType.CAPTURE else MoveType.PUSH

        val gameMove = GameMove(
            player = currentPlayer,
            moveType = moveType,
            pieceId = piece.id,
            fromCoord = fromCoord,
            toCoord = piece.coord.direction(direction), // İtme sonrası pozisyon
            capturedCount = result.capturedCount
        )

        recordMove(gameMove)
        return true
    }

    private fun recordMove(move: GameMove) {
        moveHistory.add(move)
        lastMove = move
        onMoveMade?.invoke(move)

        checkWinner()

        if (gameState != GameState.GAME_OVER) {
            switchTurn()
        }
    }

    private fun switchTurn() {
        currentPlayer = currentPlayer.opponent()
        onTurnChanged?.invoke(currentPlayer)
    }

    private fun checkWinner() {
        winner = board.checkWinner()
        if (winner != null) {
            gameState = GameState.GAME_OVER
            onGameOver?.invoke(winner!!)
        }
    }

    fun getAllPossibleMoves(player: Player = currentPlayer): List<Move> {
        return board.getValidMoves(player)
    }

    private fun evaluateMove(piece: Piece, direction: Int, isPush: Boolean): Int {
        var score = 0
        val targetCoord = piece.coord.direction(direction)

        // Merkeze yakınlık (merkez stratejik)
        val centerDistance = targetCoord.distance(HexCoord(0, 0))
        score -= centerDistance * 15

        // Grup oluşumu (yan yana toplar güçlü)
        val friendlyNeighbors = countFriendlyNeighbors(targetCoord, piece.player)
        score += friendlyNeighbors * 20

        // Kenar tehlikesi (düşme riski)
        if (isEdgePosition(targetCoord)) {
            score -= 100
        }

        // İtme bonusu (agresif oyun)
        if (isPush) {
            score += 200
            val captureCount = calculateCaptureCount(piece.coord, direction)
            score += captureCount * 500 // Yakalama çok değerli
        }

        return score
    }

    private fun countFriendlyNeighbors(coord: HexCoord, player: Player): Int {
        var count = 0
        coord.neighbors().forEach { neighbor ->
            board.getPieceAt(neighbor)?.let {
                if (it.player == player) count++
            }
        }
        return count
    }

    private fun isEdgePosition(coord: HexCoord): Boolean {
        return coord.neighbors().any { !board.isValidCoordinate(it) }
    }

    private fun calculateCaptureCount(fromCoord: HexCoord, direction: Int): Int {
        var count = 0
        var current = fromCoord.direction(direction)

        while (board.isValidCoordinate(current)) {
            val piece = board.getPieceAt(current)
            if (piece == null) break
            if (piece.player == currentPlayer) break

            val next = current.direction(direction)
            if (!board.isValidCoordinate(next)) {
                count++
                break
            }
            current = next
        }
        return count
    }

    fun undoMove(): Boolean {
        // Şimdilik desteklenmiyor
        return false
    }

    fun pauseGame() {
        if (gameState == GameState.PLAYING) {
            gameState = GameState.PAUSED
        }
    }

    fun resumeGame() {
        if (gameState == GameState.PAUSED) {
            gameState = GameState.PLAYING
        }
    }

    fun getMoveCount(): Int = moveHistory.size
    fun getCapturedCount(player: Player): Int = board.getScore(player)

    fun getGameDuration(): Long {
        if (moveHistory.isEmpty()) return 0
        return System.currentTimeMillis() - moveHistory.first().timestamp
    }

    data class GameStateData(
        val boardState: Board,
        val currentPlayer: Player,
        val moveHistory: List<GameMove>,
        val gameState: GameState
    )

    fun getGameStateData(): GameStateData {
        return GameStateData(
            boardState = board.copy(),
            currentPlayer = currentPlayer,
            moveHistory = moveHistory.toList(),
            gameState = gameState
        )
    }

    fun restoreGameState(data: GameStateData) {
        board = data.boardState
        currentPlayer = data.currentPlayer
        moveHistory.clear()
        moveHistory.addAll(data.moveHistory)
        gameState = data.gameState
    }
}