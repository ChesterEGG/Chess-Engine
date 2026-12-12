package chess;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

/** Chess position and movement rules. Coordinates use row 0 for rank 8. */
public class Board {
    private final Piece[][] squares = new Piece[8][8];
    private Color sideToMove = Color.WHITE;
    private boolean whiteKingSide=true, whiteQueenSide=true, blackKingSide=true, blackQueenSide=true;
    private int epRow=-1, epCol=-1, halfmoveClock=0, fullmoveNumber=1;
    private final Map<String,Integer> repetitions=new HashMap<>();

    public Board() { initialize(); repetitions.put(positionKey(),1); }

    public Board(Board source) {
        for (int r=0;r<8;r++) System.arraycopy(source.squares[r],0,squares[r],0,8);
        sideToMove=source.sideToMove;
        whiteKingSide=source.whiteKingSide; whiteQueenSide=source.whiteQueenSide;
        blackKingSide=source.blackKingSide; blackQueenSide=source.blackQueenSide;
        epRow=source.epRow; epCol=source.epCol; halfmoveClock=source.halfmoveClock; fullmoveNumber=source.fullmoveNumber;
        repetitions.putAll(source.repetitions);
    }

    private void initialize() {
        PieceType[] back = {PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
                PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK};
        for (int c = 0; c < 8; c++) {
            squares[0][c] = new Piece(back[c], Color.BLACK);
            squares[1][c] = new Piece(PieceType.PAWN, Color.BLACK);
            squares[6][c] = new Piece(PieceType.PAWN, Color.WHITE);
            squares[7][c] = new Piece(back[c], Color.WHITE);
        }
    }

    public Color sideToMove() { return sideToMove; }
    public Piece getPiece(int row, int col) {
        if (!inside(row, col)) throw new IllegalArgumentException("Invalid board position");
        return squares[row][col];
    }

    public List<int[]> legalMoves(int row, int col) {
        List<int[]> moves = new ArrayList<>();
        if (!inside(row, col) || squares[row][col] == null || squares[row][col].color() != sideToMove) return moves;
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            if (pseudoLegal(row, col, r, c)) {
                Piece captured = squares[r][c]; Piece moving = squares[row][col];
                Piece epCaptured=null;
                if(moving.type()==PieceType.PAWN && r==epRow && c==epCol && captured==null){epCaptured=squares[row][c];squares[row][c]=null;}
                squares[r][c] = moving; squares[row][col] = null;
                boolean safe = !inCheck(moving.color());
                squares[row][col] = moving; squares[r][c] = captured;
                if(epCaptured!=null)squares[row][c]=epCaptured;
                if (safe) moves.add(new int[]{r, c});
            }
        }
        Piece p=squares[row][col];
        if(p.type()==PieceType.KING && row==(p.color()==Color.WHITE?7:0) && col==4 && !inCheck(p.color())) {
            boolean ks=p.color()==Color.WHITE?whiteKingSide:blackKingSide;
            boolean qs=p.color()==Color.WHITE?whiteQueenSide:blackQueenSide;
            if(ks && squares[row][7]!=null && squares[row][7].type()==PieceType.ROOK && squares[row][7].color()==p.color()
                    && squares[row][5]==null && squares[row][6]==null && !attacked(row,5,p.color()) && !attacked(row,6,p.color())) moves.add(new int[]{row,6});
            if(qs && squares[row][0]!=null && squares[row][0].type()==PieceType.ROOK && squares[row][0].color()==p.color()
                    && squares[row][1]==null && squares[row][2]==null && squares[row][3]==null && !attacked(row,3,p.color()) && !attacked(row,2,p.color())) moves.add(new int[]{row,2});
        }
        return moves;
    }

    public boolean movePiece(int fromRow, int fromCol, int toRow, int toCol) {
        return movePiece(fromRow, fromCol, toRow, toCol, PieceType.QUEEN);
    }

    public boolean movePiece(int fromRow, int fromCol, int toRow, int toCol, PieceType promotion) {
        for (int[] move : legalMoves(fromRow, fromCol)) if (move[0] == toRow && move[1] == toCol) {
            Piece moving = squares[fromRow][fromCol]; Piece captured=squares[toRow][toCol];
            boolean pawn=moving.type()==PieceType.PAWN;
            if(pawn && toRow==epRow && toCol==epCol && captured==null) { squares[fromRow][toCol]=null; captured=new Piece(PieceType.PAWN, sideToMove==Color.WHITE?Color.BLACK:Color.WHITE); }
            if(moving.type()==PieceType.KING && Math.abs(toCol-fromCol)==2) {
                int rookFrom=toCol==6?7:0, rookTo=toCol==6?5:3;
                squares[toRow][rookTo]=squares[toRow][rookFrom]; squares[toRow][rookFrom]=null;
            }
            if(moving.type()==PieceType.KING) { if(moving.color()==Color.WHITE){whiteKingSide=false;whiteQueenSide=false;}else{blackKingSide=false;blackQueenSide=false;} }
            if(moving.type()==PieceType.ROOK) clearRookRight(moving.color(),fromRow,fromCol);
            if(captured!=null && captured.type()==PieceType.ROOK) clearRookRight(captured.color(),toRow,toCol);
            squares[toRow][toCol] = moving; squares[fromRow][fromCol] = null;
            if (moving.type() == PieceType.PAWN && (toRow == 0 || toRow == 7)) {
                if (promotion != PieceType.QUEEN && promotion != PieceType.ROOK
                        && promotion != PieceType.BISHOP && promotion != PieceType.KNIGHT)
                    throw new IllegalArgumentException("Promotion must be queen, rook, bishop, or knight");
                squares[toRow][toCol] = new Piece(promotion, moving.color());
            }
            epRow=epCol=-1;
            if(pawn && Math.abs(toRow-fromRow)==2){epRow=(toRow+fromRow)/2;epCol=toCol;}
            halfmoveClock=pawn||captured!=null?0:halfmoveClock+1;
            if(sideToMove==Color.BLACK) fullmoveNumber++;
            sideToMove = sideToMove == Color.WHITE ? Color.BLACK : Color.WHITE;
            String key=positionKey(); repetitions.put(key,repetitions.getOrDefault(key,0)+1);
            return true;
        }
        return false;
    }

    public boolean inCheck(Color color) {
        int kr = -1, kc = -1;
        for (int r=0;r<8;r++) for(int c=0;c<8;c++)
            if (squares[r][c] != null && squares[r][c].color()==color && squares[r][c].type()==PieceType.KING) { kr=r; kc=c; }
        if (kr < 0) return true;
        Color enemy = color == Color.WHITE ? Color.BLACK : Color.WHITE;
        for(int r=0;r<8;r++) for(int c=0;c<8;c++)
            if(squares[r][c]!=null && squares[r][c].color()==enemy && attacks(r,c,kr,kc)) return true;
        return false;
    }

    public boolean hasLegalMove() {
        for(int r=0;r<8;r++) for(int c=0;c<8;c++) if(!legalMoves(r,c).isEmpty()) return true;
        return false;
    }
    public boolean isDraw(){return halfmoveClock>=100 || repetitions.getOrDefault(positionKey(),0)>=3 || insufficientMaterial();}
    public int halfmoveClock(){return halfmoveClock;}
    public int fullmoveNumber(){return fullmoveNumber;}
    private boolean attacked(int r,int c,Color color){for(int a=0;a<8;a++)for(int b=0;b<8;b++)if(squares[a][b]!=null&&squares[a][b].color()!=color&&attacks(a,b,r,c))return true;return false;}
    private void clearRookRight(Color color,int r,int c){if(r==(color==Color.WHITE?7:0)){if(c==0){if(color==Color.WHITE)whiteQueenSide=false;else blackQueenSide=false;}if(c==7){if(color==Color.WHITE)whiteKingSide=false;else blackKingSide=false;}}}
    private boolean insufficientMaterial(){int minors=0;PieceType lone=null;for(Piece[] row:squares)for(Piece p:row)if(p!=null&&p.type()!=PieceType.KING){if(p.type()==PieceType.PAWN||p.type()==PieceType.ROOK||p.type()==PieceType.QUEEN)return false;minors++;lone=p.type();}return minors==0||(minors==1&&(lone==PieceType.BISHOP||lone==PieceType.KNIGHT));}
    private String positionKey(){StringBuilder s=new StringBuilder();for(Piece[] row:squares)for(Piece p:row)s.append(p==null?'.':(p.color()==Color.WHITE?'W':'B')+p.type().name());s.append(sideToMove).append(whiteKingSide).append(whiteQueenSide).append(blackKingSide).append(blackQueenSide).append(epRow).append(epCol);return s.toString();}

    private boolean pseudoLegal(int fr,int fc,int tr,int tc) {
        if (!inside(tr,tc) || (fr==tr && fc==tc)) return false;
        Piece p=squares[fr][fc], target=squares[tr][tc];
        if(target!=null && target.color()==p.color()) return false;
        int dr=tr-fr, dc=tc-fc, ar=Math.abs(dr), ac=Math.abs(dc);
        return switch(p.type()) {
            case KNIGHT -> ar*ac==2;
            case KING -> Math.max(ar,ac)==1;
            case PAWN -> {
                int dir=p.color()==Color.WHITE?-1:1, start=p.color()==Color.WHITE?6:1;
                if(dc==0 && target==null && dr==dir) yield true;
                if(dc==0 && target==null && fr==start && dr==2*dir && squares[fr+dir][fc]==null) yield true;
                if(ac==1 && dr==dir && tr==epRow && tc==epCol && target==null && squares[fr][tc]!=null && squares[fr][tc].type()==PieceType.PAWN && squares[fr][tc].color()!=p.color()) yield true;
                yield ac==1 && dr==dir && target!=null;
            }
            case ROOK -> (dr==0 || dc==0) && clear(fr,fc,tr,tc);
            case BISHOP -> ar==ac && clear(fr,fc,tr,tc);
            case QUEEN -> (dr==0 || dc==0 || ar==ac) && clear(fr,fc,tr,tc);
        };
    }
    private boolean attacks(int fr,int fc,int tr,int tc) {
        Piece p=squares[fr][fc]; int dr=tr-fr,dc=tc-fc,ar=Math.abs(dr),ac=Math.abs(dc);
        return switch(p.type()) {
            case PAWN -> dr==(p.color()==Color.WHITE?-1:1) && ac==1;
            case KNIGHT -> ar*ac==2;
            case KING -> Math.max(ar,ac)==1;
            case ROOK -> (dr==0||dc==0)&&clear(fr,fc,tr,tc);
            case BISHOP -> ar==ac&&clear(fr,fc,tr,tc);
            case QUEEN -> (dr==0||dc==0||ar==ac)&&clear(fr,fc,tr,tc);
        };
    }
    private boolean clear(int fr,int fc,int tr,int tc) {
        int sr=Integer.compare(tr,fr), sc=Integer.compare(tc,fc);
        for(int r=fr+sr,c=fc+sc;r!=tr||c!=tc;r+=sr,c+=sc) if(squares[r][c]!=null) return false;
        return true;
    }
    private boolean inside(int r,int c){return r>=0&&r<8&&c>=0&&c<8;}
}
