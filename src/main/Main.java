import chess.Board;

public class Main {

    public static void main(String[] args) {

        Board board = new Board();

        board.display();

        System.out.println("\nAfter moving e2 to e4:");

        board.movePiece(6, 4, 4, 4);

        board.display();
    }

}