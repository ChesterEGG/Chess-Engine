package engine;

import chess.Board;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** A deliberately simple bot that chooses uniformly from all legal moves. */
public class RandomBot {
    public int[] chooseMove(Board board) {
        List<int[]> moves = new ArrayList<>();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                for (int[] destination : board.legalMoves(row, col)) {
                    moves.add(new int[]{row, col, destination[0], destination[1]});
                }
            }
        }
        if (moves.isEmpty()) return null;
        return moves.get(ThreadLocalRandom.current().nextInt(moves.size()));
    }
}
