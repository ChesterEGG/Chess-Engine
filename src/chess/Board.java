package chess;

public class Board {

    private final Piece[][] squares = new Piece[8][8];

    public Board() {
        initialize();
    }

    private void initialize() {

        // Placement des pièces noires
        PieceType[] backRank = {
                PieceType.ROOK,
                PieceType.KNIGHT,
                PieceType.BISHOP,
                PieceType.QUEEN,
                PieceType.KING,
                PieceType.BISHOP,
                PieceType.KNIGHT,
                PieceType.ROOK
        };

        for (int col = 0; col < 8; col++) {

            squares[0][col] = new Piece(
                    backRank[col], Color.BLACK
            );

            squares[1][col] = new Piece(
                    PieceType.PAWN, Color.BLACK
            );

            squares[6][col] = new Piece(
                    PieceType.PAWN, Color.WHITE
            );

            squares[7][col] = new Piece(
                    backRank[col], Color.WHITE
            );
        }
    }

    public void display() {

        for (int row = 0; row < 8; row++) {

            System.out.print(8 - row + " ");

            for (int col = 0; col < 8; col++) {

                Piece piece = squares[row][col];

                if (piece == null) {
                    System.out.print(". ");
                } else {
                    System.out.print(
                            getSymbol(piece) + " "
                    );
                }
            }

            System.out.println();
        }

        System.out.println("  a b c d e f g h");
    }

    public Piece getPiece(int row, int col) {
        if (!isValidPosition(row, col)){
            throw new IllegalArgumentException("getPiece : Invalid board position");
        }

        return squares[row][col];
    }

    public void movePiece(int fromRow, int fromCol, int toRow, int toCol) {
        if (!isValidPosition(fromRow, fromCol) || !isValidPosition(toRow, toCol)){
            throw new IllegalArgumentException("movePiece : Invalid board Position");
        }

        Piece piece = squares[fromRow][fromCol];

        if (piece == null){
            throw new IllegalArgumentException("movePiece : No piece at the source position");
        }

        squares[toRow][toCol] = piece;
        squares[fromRow][fromCol] = null;
    }

    private boolean isValidPosition(int row, int col) {
        return row >= 0 && row < 8 && col >= 0 && col < 8;
    }

    private char getSymbol(Piece piece) {

        char symbol = switch (piece.type()) {
            case KING -> 'K';
            case QUEEN -> 'Q';
            case ROOK -> 'R';
            case BISHOP -> 'B';
            case KNIGHT -> 'N';
            case PAWN -> 'P';
        };

        return piece.color() == Color.WHITE
                ? symbol
                : Character.toLowerCase(symbol);
    }
}