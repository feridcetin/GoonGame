package com.feridcetin.goon_game.logic

import kotlinx.coroutines.*
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class AIEngine(private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default)) {

    companion object {
        const val MAX_DEPTH = 3 // Daha hızlı yanıt için 3
        const val WIN_SCORE = 100000
        const val LOSE_SCORE = -100000
    }

    private var isCancelled = false
    private var job: Job? = null

    fun cancel() {
        isCancelled = true
        job?.cancel()
    }

    suspend fun findBestMove(board: Board, player: Player): Move? =
        withContext(Dispatchers.Default) {
            isCancelled = false
            job = coroutineContext[Job]

            val moves = board.getValidMoves(player)
            if (moves.isEmpty()) return@withContext null

            var bestMove: Move? = null
            var bestScore = Int.MIN_VALUE
            var alpha = Int.MIN_VALUE
            val beta = Int.MAX_VALUE

            // İtme hamlelerini önceliklendir
            val orderedMoves = moves.sortedByDescending {
                when (it) {
                    is Move.PushPiece -> 2
                    is Move.MovePiece -> 1
                }
            }

            orderedMoves.forEach { move ->
                if (isCancelled) return@withContext null

                val newBoard = board.copy()
                executeMove(newBoard, move, player)

                val score = minimax(
                    newBoard,
                    MAX_DEPTH - 1,
                    alpha,
                    beta,
                    false,
                    player
                )

                if (score > bestScore) {
                    bestScore = score
                    bestMove = move
                }
                alpha = max(alpha, bestScore)
            }

            bestMove
        }

    private fun minimax(
        board: Board,
        depth: Int,
        alpha: Int,
        beta: Int,
        isMaximizing: Boolean,
        aiPlayer: Player
    ): Int {
        if (isCancelled) return 0

        val winner = board.checkWinner()
        if (winner != null) {
            return if (winner == aiPlayer) WIN_SCORE - (MAX_DEPTH - depth)
            else LOSE_SCORE + (MAX_DEPTH - depth)
        }

        if (depth == 0) {
            return evaluateBoard(board, aiPlayer)
        }

        val currentPlayer = if (isMaximizing) aiPlayer else aiPlayer.opponent()
        val moves = board.getValidMoves(currentPlayer)

        if (moves.isEmpty()) {
            // Pas geçmek zorunda - kötü durum
            return if (isMaximizing) LOSE_SCORE + 1000 else WIN_SCORE - 1000
        }

        var newAlpha = alpha
        var newBeta = beta

        if (isMaximizing) {
            var maxEval = Int.MIN_VALUE
            for (move in moves) {
                val newBoard = board.copy()
                executeMove(newBoard, move, currentPlayer)

                val eval = minimax(newBoard, depth - 1, newAlpha, newBeta, false, aiPlayer)
                maxEval = max(maxEval, eval)
                newAlpha = max(newAlpha, eval)
                if (newBeta <= newAlpha) break // Beta cut-off
            }
            return maxEval
        } else {
            var minEval = Int.MAX_VALUE
            for (move in moves) {
                val newBoard = board.copy()
                executeMove(newBoard, move, currentPlayer)

                val eval = minimax(newBoard, depth - 1, newAlpha, newBeta, true, aiPlayer)
                minEval = min(minEval, eval)
                newBeta = min(newBeta, eval)
                if (newBeta <= newAlpha) break // Alpha cut-off
            }
            return minEval
        }
    }

    private fun executeMove(board: Board, move: Move, player: Player) {
        when (move) {
            is Move.MovePiece -> {
                val piece = board.getPiecesForPlayer(player).find { it.id == move.pieceId }
                piece?.let { board.movePiece(it, move.direction) }
            }
            is Move.PushPiece -> {
                val piece = board.getPiecesForPlayer(player).find { it.id == move.pieceId }
                piece?.let {
                    board.executePush(it.coord, move.direction, player)
                }
            }
        }
    }

    private fun evaluateBoard(board: Board, aiPlayer: Player): Int {
        var score = 0
        val opponent = aiPlayer.opponent()

        // 1. Yakalanan taşlar (en önemli)
        val aiCaptured = board.getScore(aiPlayer)
        val oppCaptured = board.getScore(opponent)
        score += (aiCaptured - oppCaptured) * 10000

        // 2. Taş sayısı avantajı
        val aiPieces = board.getPiecesForPlayer(aiPlayer).size
        val oppPieces = board.getPiecesForPlayer(opponent).size
        score += (aiPieces - oppPieces) * 500

        // 3. Merkez kontrolü
        val center = HexCoord(0, 0)
        board.getPiecesForPlayer(aiPlayer).forEach { piece ->
            val dist = piece.coord.distance(center)
            score -= dist * 30 // Merkeze yakın olmak iyi
        }

        // 4. İtme potansiyeli
        board.getPiecesForPlayer(aiPlayer).forEach { piece ->
            for (dir in 0..5) {
                if (board.canPush(piece.coord, dir, aiPlayer)) {
                    score += 150

                    // Yakalama potansiyeli kontrolü
                    val targetCoord = piece.coord.direction(dir)
                    val targetPiece = board.getPieceAt(targetCoord)
                    if (targetPiece != null) {
                        val nextCoord = targetCoord.direction(dir)
                        if (!board.isValidCoordinate(nextCoord)) {
                            score += 800 // Direkt yakalama şansı
                        }
                    }
                }
            }
        }

        // 5. Grup formasyonu
        board.getPiecesForPlayer(aiPlayer).forEach { piece ->
            var neighbors = 0
            piece.coord.neighbors().forEach { neighbor ->
                val neighborPiece = board.getPieceAt(neighbor)
                if (neighborPiece?.player == aiPlayer) neighbors++
            }
            score += neighbors * 25
        }

        // 6. Kenar tehlikesi
        board.getPiecesForPlayer(aiPlayer).forEach { piece ->
            val isEdge = piece.coord.neighbors().any { !board.isValidCoordinate(it) }
            if (isEdge) {
                for (dir in 0..5) {
                    val checkCoord = piece.coord.direction((dir + 3) % 6)
                    val checkPiece = board.getPieceAt(checkCoord)
                    if (checkPiece?.player == opponent) {
                        score -= 200 // Tehlikede
                    }
                }
            }
        }

        // 7. Rastgelelik (monotonluğu kır)
        score += Random.nextInt(-10, 10)

        return score
    }
}