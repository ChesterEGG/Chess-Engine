package engine;

import chess.Board;
import chess.Color;

import java.util.ArrayList;
import java.util.List;

/** Basic fixed-depth minimax player with no pruning or transposition table. */
public class MinimaxBot {
    public record Analysis(int[] bestMove,double scoreForSideToMove) { }
    private final int depth;
    private final PositionEvaluator evaluator;

    public MinimaxBot() { this(3,new PositionEvaluator()); }

    public MinimaxBot(int depth) { this(depth,new PositionEvaluator()); }

    public MinimaxBot(int depth,PositionEvaluator evaluator) {
        if (depth < 1) throw new IllegalArgumentException("Depth must be at least one");
        this.depth = depth;
        this.evaluator=evaluator;
    }

    public int[] chooseMove(Board board) {
        return analyze(board).bestMove();
    }

    /** Returns the best move and its searched score, from the current mover's perspective. */
    public Analysis analyze(Board board) {
        Color perspective=board.sideToMove();
        List<int[]> moves=allMoves(board);
        if(moves.isEmpty())return new Analysis(null,evaluator.evaluate(board,perspective));
        int[] best=moves.get(0); double bestScore=Double.NEGATIVE_INFINITY;
        for(int[] move:moves){
            if(Thread.currentThread().isInterrupted())return new Analysis(null,0);
            Board next=new Board(board);
            next.movePiece(move[0],move[1],move[2],move[3]);
            double score=minimax(next,depth-1,perspective);
            if(score>bestScore){bestScore=score;best=move;}
        }
        return new Analysis(best,bestScore);
    }

    private double minimax(Board board,int remaining,Color perspective){
        List<int[]> moves=allMoves(board);
        if(moves.isEmpty())return board.inCheck(board.sideToMove())
                ? (board.sideToMove()==perspective?-100000-remaining:100000+remaining):0;
        if(board.isDraw())return 0;
        if(remaining==0)return evaluator.evaluate(board,perspective);
        boolean maximizing=board.sideToMove()==perspective;
        double best=maximizing?Double.NEGATIVE_INFINITY:Double.POSITIVE_INFINITY;
        for(int[] move:moves){
            if(Thread.currentThread().isInterrupted())return evaluator.evaluate(board,perspective);
            Board next=new Board(board);
            next.movePiece(move[0],move[1],move[2],move[3]);
            double score=minimax(next,remaining-1,perspective);
            best=maximizing?Math.max(best,score):Math.min(best,score);
        }
        return best;
    }

    private List<int[]> allMoves(Board board){
        List<int[]> moves=new ArrayList<>();
        for(int r=0;r<8;r++)for(int c=0;c<8;c++)
            for(int[] to:board.legalMoves(r,c))moves.add(new int[]{r,c,to[0],to[1]});
        return moves;
    }

}
