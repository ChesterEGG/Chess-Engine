package engine;

import chess.Board;
import chess.Color;
import chess.Piece;
import chess.PieceType;
import java.util.EnumSet;

/** Shared static position evaluation, measured in centipawns from White's view. */
public class PositionEvaluator {
    public enum Feature { MATERIAL, PAWN_ADVANCEMENT, CENTER_CONTROL, ROOK_ADVANCEMENT, KING_SAFETY }
    private final EnumSet<Feature> enabled=EnumSet.allOf(Feature.class);

    public void setEnabled(Feature feature,boolean value){if(value)enabled.add(feature);else enabled.remove(feature);}
    public boolean isEnabled(Feature feature){return enabled.contains(feature);}

    public double evaluate(Board board) {
        if (!board.hasLegalMove()) return board.inCheck(board.sideToMove())
                ? (board.sideToMove()==Color.WHITE?-100000:100000) : 0;
        if (board.isDraw()) return 0;
        double score=0;
        for(int row=0;row<8;row++)for(int col=0;col<8;col++){
            Piece piece=board.getPiece(row,col);
            if(piece==null)continue;
            double value=(enabled.contains(Feature.MATERIAL)?material(piece.type()):0)+positionBonus(piece,row,col);
            score+=piece.color()==Color.WHITE?value:-value;
        }
        return score;
    }

    public double evaluate(Board board,Color perspective){
        double score=evaluate(board);
        return perspective==Color.WHITE?score:-score;
    }

    private int material(PieceType type){return switch(type){case PAWN->100;case KNIGHT->320;case BISHOP->330;case ROOK->500;case QUEEN->900;case KING->0;};}

    private double positionBonus(Piece piece,int row,int col){
        double center=7-(Math.abs(2*col-7)+Math.abs(2*row-7));
        return switch(piece.type()){
            case PAWN -> enabled.contains(Feature.PAWN_ADVANCEMENT)?(piece.color()==Color.WHITE?6-row:row-1)*7+(3.5-Math.abs(col-3.5))*2:0;
            case KNIGHT -> enabled.contains(Feature.CENTER_CONTROL)?center*5:0;
            case BISHOP -> enabled.contains(Feature.CENTER_CONTROL)?center*3:0;
            case QUEEN -> enabled.contains(Feature.CENTER_CONTROL)?center*1.5:0;
            case ROOK -> enabled.contains(Feature.ROOK_ADVANCEMENT)?(piece.color()==Color.WHITE?7-row:row)*1.5:0;
            case KING -> enabled.contains(Feature.KING_SAFETY)?-center*2:0;
        };
    }
}
