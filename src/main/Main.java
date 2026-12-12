import chess.Board;
import chess.Color;
import chess.Piece;
import chess.PieceType;
import engine.RandomBot;
import engine.MinimaxBot;
import engine.PositionEvaluator;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.ExecutionException;

public class Main {
    private Board board = new Board();
    private final RandomBot bot = new RandomBot();
    private final PositionEvaluator evaluator = new PositionEvaluator();
    private MinimaxBot minimaxBot = new MinimaxBot(3,evaluator);
    private int minimaxDepth=3;
    private final EvaluationBar evaluationBar = new EvaluationBar();
    private final JLabel evaluationScore = new JLabel("0.0",SwingConstants.CENTER);
    private final JButton[][] cells = new JButton[8][8];
    private final JLabel status = new JLabel("White to move", SwingConstants.CENTER);
    private final JTextArea history = new JTextArea(20, 16);
    private final List<Board> positions = new ArrayList<>();
    private final List<String> moveHistory = new ArrayList<>();
    private final JButton undoButton = new JButton("← Undo");
    private final JButton redoButton = new JButton("Redo →");
    private int historyCursor=0;
    private final JComboBox<String> mode = new JComboBox<>(new String[]{
            "Play White · Random AI", "Play Black · Random AI",
            "Play White · Minimax AI", "Play Black · Minimax AI",
            "Watch · Random vs Minimax", "Watch · Minimax vs Minimax"});
    private Color minimaxColor=Color.BLACK;
    private SwingWorker<MinimaxBot.Analysis,Void> minimaxWorker;
    private SwingWorker<MinimaxBot.Analysis,Void> evaluationWorker;
    private boolean aiThinking;
    private Double analyzedScore;
    private final Timer aiTimer = new Timer(400, e -> playAiTurn());
    private int selectedRow = -1, selectedCol = -1;
    private List<int[]> legal = List.of();

    public static void main(String[] args) { SwingUtilities.invokeLater(() -> new Main().show()); }

    private void show() {
        JFrame frame = new JFrame("Chess — Minimax Bot");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.getContentPane().setBackground(new java.awt.Color(38, 36, 33));
        frame.setLayout(new BorderLayout(12, 12));
        JPanel top = new JPanel(new BorderLayout(8, 4));
        top.setBackground(new java.awt.Color(38,36,33));
        status.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        status.setForeground(new java.awt.Color(240,237,230));
        status.setBorder(BorderFactory.createEmptyBorder(10, 4, 4, 4));
        top.add(status, BorderLayout.NORTH);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER,12,8));
        controls.setBackground(new java.awt.Color(38,36,33));
        JLabel gameLabel=new JLabel("GAME MODE"); gameLabel.setForeground(new java.awt.Color(190,187,178)); controls.add(gameLabel);
        mode.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,14)); controls.add(mode);
        styleButton(undoButton); styleButton(redoButton);
        undoButton.addActionListener(e->undo()); redoButton.addActionListener(e->redo());
        controls.add(undoButton); controls.add(redoButton);
        JButton settingsButton=new JButton("Settings"); styleButton(settingsButton); settingsButton.addActionListener(e->showSettings(frame)); controls.add(settingsButton);
        JButton newGame = new JButton("New game"); styleButton(newGame); newGame.addActionListener(e -> resetGame()); controls.add(newGame);
        top.add(controls, BorderLayout.CENTER);
        frame.add(top, BorderLayout.NORTH);
        JPanel boardPanel = new JPanel(new GridLayout(8, 8));
        boardPanel.setBorder(BorderFactory.createEmptyBorder(8, 20, 20, 8));
        for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
            JButton button = new JButton(); cells[r][c] = button;
            button.setOpaque(true); button.setBorderPainted(false); button.setFocusPainted(false);
            button.setFont(new Font("SansSerif", Font.PLAIN, 64));
            final int row=r, col=c;
            button.addActionListener(e -> click(row, col));
            boardPanel.add(button);
        }
        JPanel boardArea=new JPanel(new BorderLayout(6,4));
        boardArea.setBackground(new java.awt.Color(38,36,33));
        evaluationScore.setForeground(new java.awt.Color(225,222,214));
        evaluationScore.setFont(new Font(Font.MONOSPACED,Font.BOLD,13));
        boardArea.add(evaluationScore,BorderLayout.NORTH);
        boardArea.add(evaluationBar,BorderLayout.WEST);
        boardArea.add(boardPanel,BorderLayout.CENTER);
        frame.add(boardArea, BorderLayout.CENTER);
        JPanel historyPanel=new JPanel(new BorderLayout(4,4));
        historyPanel.setBackground(new java.awt.Color(48,46,43));
        historyPanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8,0,20,20),BorderFactory.createEmptyBorder(12,12,12,12)));
        JLabel historyTitle=new JLabel("Move history",SwingConstants.CENTER);
        historyTitle.setFont(new Font(Font.SANS_SERIF,Font.BOLD,15));
        historyTitle.setForeground(new java.awt.Color(240,237,230));
        history.setEditable(false); history.setFont(new Font(Font.MONOSPACED,Font.PLAIN,14));
        history.setBackground(new java.awt.Color(48,46,43)); history.setForeground(new java.awt.Color(226,223,215));
        history.setLineWrap(true); history.setWrapStyleWord(true);
        JScrollPane historyScroll=new JScrollPane(history); historyScroll.setBorder(BorderFactory.createEmptyBorder());
        historyPanel.add(historyTitle,BorderLayout.NORTH); historyPanel.add(historyScroll,BorderLayout.CENTER);
        frame.add(historyPanel,BorderLayout.EAST);
        mode.addActionListener(e -> resetGame());
        frame.setSize(1280, 900); frame.setMinimumSize(new Dimension(1000, 760)); frame.setLocationRelativeTo(null);
        positions.add(new Board(board));
        refresh(); frame.setVisible(true); scheduleAiIfNeeded();schedulePositionAnalysis();
    }

    private boolean isAi(Color color) {
        int selected=mode.getSelectedIndex();
        return selected>=4 || (selected==0&&color==Color.BLACK)||(selected==1&&color==Color.WHITE)
                ||(selected==2&&color==Color.BLACK)||(selected==3&&color==Color.WHITE);
    }

    private boolean isMinimax(Color color){int selected=mode.getSelectedIndex();return selected==2&&color==Color.BLACK||selected==3&&color==Color.WHITE||selected==5||(selected==4&&color==minimaxColor);}
    private boolean hasMinimaxMode(){return mode.getSelectedIndex()>=2;}

    private void schedulePositionAnalysis(){
        if(!hasMinimaxMode()||isGameOver()||isMinimax(board.sideToMove())||evaluationWorker!=null)return;
        Board searchedPosition=board;Board snapshot=new Board(board);
        evaluationWorker=new SwingWorker<>(){
            @Override protected MinimaxBot.Analysis doInBackground(){return minimaxBot.analyze(snapshot);}
            @Override protected void done(){
                evaluationWorker=null;
                if(searchedPosition!=board||isCancelled())return;
                try{MinimaxBot.Analysis result=get();analyzedScore=searchedPosition.sideToMove()==Color.WHITE?result.scoreForSideToMove():-result.scoreForSideToMove();}
                catch(InterruptedException ex){Thread.currentThread().interrupt();}
                catch(ExecutionException ex){status.setText("Position analysis failed: "+ex.getCause().getMessage());}
                refresh();
            }
        };
        evaluationWorker.execute();
    }

    private void resetGame() {
        cancelMinimaxSearch(); aiTimer.stop(); board = new Board(); selectedRow=selectedCol=-1; legal=List.of(); history.setText("");
        moveHistory.clear(); positions.clear(); positions.add(new Board(board)); historyCursor=0;
        analyzedScore=null;refresh(); scheduleAiIfNeeded();schedulePositionAnalysis();
    }

    private void scheduleAiIfNeeded() {
        if (!isGameOver() && isAi(board.sideToMove())) aiTimer.restart(); else aiTimer.stop();
    }

    private boolean isGameOver() { return !board.hasLegalMove() || board.isDraw(); }

    private void showSettings(JFrame owner){
        JDialog dialog=new JDialog(owner,"Bot settings",true);
        dialog.setLayout(new BorderLayout(12,12));
        JPanel content=new JPanel(new GridBagLayout());
        GridBagConstraints gbc=new GridBagConstraints();gbc.gridx=0;gbc.gridy=0;gbc.anchor=GridBagConstraints.WEST;gbc.insets=new Insets(7,12,7,12);
        content.add(new JLabel("Minimax search depth"),gbc);
        JSpinner depthSpinner=new JSpinner(new SpinnerNumberModel(minimaxDepth,1,10,1));
        gbc.gridx=1;content.add(depthSpinner,gbc);
        gbc.gridx=0;gbc.gridy++;gbc.gridwidth=1;content.add(new JLabel("Minimax plays as"),gbc);
        JComboBox<String> colorChoice=new JComboBox<>(new String[]{"White","Black"});colorChoice.setSelectedIndex(minimaxColor==Color.WHITE?0:1);
        gbc.gridx=1;content.add(colorChoice,gbc);
        gbc.gridx=0;gbc.gridy++ ;gbc.gridwidth=2;content.add(new JLabel("Evaluation features"),gbc);
        java.util.Map<PositionEvaluator.Feature,JCheckBox> checks=new java.util.EnumMap<>(PositionEvaluator.Feature.class);
        addFeature(content,gbc,checks,PositionEvaluator.Feature.MATERIAL,"Material values");
        addFeature(content,gbc,checks,PositionEvaluator.Feature.PAWN_ADVANCEMENT,"Pawn advancement");
        addFeature(content,gbc,checks,PositionEvaluator.Feature.CENTER_CONTROL,"Center control");
        addFeature(content,gbc,checks,PositionEvaluator.Feature.ROOK_ADVANCEMENT,"Rook advancement");
        addFeature(content,gbc,checks,PositionEvaluator.Feature.KING_SAFETY,"King safety");
        dialog.add(content,BorderLayout.CENTER);
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton cancel=new JButton("Cancel"),apply=new JButton("Apply");buttons.add(cancel);buttons.add(apply);dialog.add(buttons,BorderLayout.SOUTH);
        cancel.addActionListener(e->dialog.dispose());
        apply.addActionListener(e->{
            minimaxDepth=(Integer)depthSpinner.getValue();
            minimaxColor=colorChoice.getSelectedIndex()==0?Color.WHITE:Color.BLACK;
            for(java.util.Map.Entry<PositionEvaluator.Feature,JCheckBox> entry:checks.entrySet()) evaluator.setEnabled(entry.getKey(),entry.getValue().isSelected());
            minimaxBot=new MinimaxBot(minimaxDepth,evaluator);analyzedScore=null;cancelPositionAnalysis();refresh();schedulePositionAnalysis();dialog.dispose();
        });
        dialog.pack();dialog.setLocationRelativeTo(owner);dialog.setVisible(true);
    }

    private void addFeature(JPanel panel,GridBagConstraints gbc,java.util.Map<PositionEvaluator.Feature,JCheckBox> checks,PositionEvaluator.Feature feature,String label){
        gbc.gridy++;JCheckBox check=new JCheckBox(label,evaluator.isEnabled(feature));checks.put(feature,check);panel.add(check,gbc);
    }

    private void playAiTurn() {
        aiTimer.stop();
        if (isGameOver() || !isAi(board.sideToMove())) return;
        if(isMinimax(board.sideToMove())){startMinimaxSearch();return;}
        int[] move=bot.chooseMove(board);
        if(move!=null) makeMove(move[0],move[1],move[2],move[3],PieceType.QUEEN);
        selectedRow=selectedCol=-1; legal=List.of(); refresh(); scheduleAiIfNeeded();
    }

    private void startMinimaxSearch(){
        if(aiThinking)return;
        Board searchedPosition=board;Board snapshot=new Board(board);aiThinking=true;refresh();
        minimaxWorker=new SwingWorker<>(){
            @Override protected MinimaxBot.Analysis doInBackground(){return minimaxBot.analyze(snapshot);}
            @Override protected void done(){
                if(searchedPosition!=board)return;
                aiThinking=false;minimaxWorker=null;
                if(isCancelled()){scheduleAiIfNeeded();return;}
                try{MinimaxBot.Analysis result=get();int[] move=result.bestMove();if(move!=null)makeMove(move[0],move[1],move[2],move[3],PieceType.QUEEN);}
                catch(InterruptedException ex){Thread.currentThread().interrupt();}
                catch(ExecutionException ex){status.setText("Minimax search failed: "+ex.getCause().getMessage());}
                selectedRow=selectedCol=-1;legal=List.of();refresh();scheduleAiIfNeeded();
            }
        };
        minimaxWorker.execute();
    }

    private void cancelMinimaxSearch(){if(minimaxWorker!=null){minimaxWorker.cancel(true);minimaxWorker=null;}cancelPositionAnalysis();aiThinking=false;}
    private void cancelPositionAnalysis(){if(evaluationWorker!=null){evaluationWorker.cancel(true);evaluationWorker=null;}}

    private void click(int r, int c) {
        if (aiThinking || isAi(board.sideToMove()) || isGameOver()) return;
        if (selectedRow >= 0 && isLegalDestination(r,c)) {
            Piece moving=board.getPiece(selectedRow,selectedCol);
            PieceType promotion=PieceType.QUEEN;
            if(moving.type()==PieceType.PAWN && (r==0||r==7)) promotion=choosePromotion();
            makeMove(selectedRow,selectedCol,r,c,promotion);
            selectedRow=selectedCol=-1; legal=List.of(); refresh(); scheduleAiIfNeeded(); return;
        }
        Piece piece=board.getPiece(r,c);
        if(piece!=null && piece.color()==board.sideToMove()) { selectedRow=r; selectedCol=c; legal=board.legalMoves(r,c); }
        else { selectedRow=selectedCol=-1; legal=List.of(); }
        refresh();
    }

    private boolean isLegalDestination(int row,int col){for(int[] m:legal)if(m[0]==row&&m[1]==col)return true;return false;}

    private PieceType choosePromotion(){
        Object[] options={"Queen","Rook","Bishop","Knight"};
        int choice=JOptionPane.showOptionDialog(null,"Choose a promotion piece","Pawn promotion",
                JOptionPane.DEFAULT_OPTION,JOptionPane.QUESTION_MESSAGE,null,options,options[0]);
        return switch(choice){case 1->PieceType.ROOK;case 2->PieceType.BISHOP;case 3->PieceType.KNIGHT;default->PieceType.QUEEN;};
    }

    private void makeMove(int fr,int fc,int tr,int tc,PieceType promotion){
        cancelPositionAnalysis();
        Piece moving=board.getPiece(fr,fc), target=board.getPiece(tr,tc);
        boolean capture=target!=null || (moving.type()==PieceType.PAWN && fc!=tc);
        boolean castle=moving.type()==PieceType.KING && Math.abs(tc-fc)==2;
        int moveNumber=board.fullmoveNumber(); boolean white=board.sideToMove()==Color.WHITE;
        String notation=castle?(tc==6?"O-O":"O-O-O"):
                pieceLetter(moving.type())+(capture?(moving.type()==PieceType.PAWN?String.valueOf((char)('a'+fc)):"")+"x":"")+
                        square(tr,tc)+(moving.type()==PieceType.PAWN&&(tr==0||tr==7)?"="+pieceLetter(promotion):"");
        if(!board.movePiece(fr,fc,tr,tc,promotion))return;
        String suffix="";
        if(!board.hasLegalMove()) suffix=board.inCheck(board.sideToMove())?"#":"";
        else if(board.inCheck(board.sideToMove()))suffix="+";
        String entry=(white?moveNumber+". ":moveNumber+"... ")+notation+suffix;
        while(positions.size()>historyCursor+1)positions.remove(positions.size()-1);
        while(moveHistory.size()>historyCursor)moveHistory.remove(moveHistory.size()-1);
        moveHistory.add(entry); positions.add(new Board(board)); historyCursor++;
        analyzedScore=null;
        if(hasMinimaxMode()&&!isMinimax(board.sideToMove()))schedulePositionAnalysis();
        renderHistory();
    }

    private void undo(){if(historyCursor==0)return;cancelMinimaxSearch();aiTimer.stop();historyCursor--;board=new Board(positions.get(historyCursor));analyzedScore=null;selectedRow=selectedCol=-1;legal=List.of();renderHistory();refresh();schedulePositionAnalysis();}
    private void redo(){if(historyCursor>=moveHistory.size())return;cancelMinimaxSearch();aiTimer.stop();historyCursor++;board=new Board(positions.get(historyCursor));analyzedScore=null;selectedRow=selectedCol=-1;legal=List.of();renderHistory();refresh();if(historyCursor==moveHistory.size())scheduleAiIfNeeded();schedulePositionAnalysis();}
    private void renderHistory(){history.setText("");for(int i=0;i<historyCursor;i++)history.append(moveHistory.get(i)+"\n");history.setCaretPosition(history.getDocument().getLength());}
    private void styleButton(JButton button){button.setFocusPainted(false);button.setBackground(new java.awt.Color(65,62,57));button.setForeground(new java.awt.Color(245,243,238));button.setFont(new Font(Font.SANS_SERIF,Font.BOLD,13));button.setBorder(BorderFactory.createEmptyBorder(9,14,9,14));}

    private String square(int row,int col){return ""+(char)('a'+col)+(8-row);}
    private String pieceLetter(PieceType type){return switch(type){case KING->"K";case QUEEN->"Q";case ROOK->"R";case BISHOP->"B";case KNIGHT->"N";case PAWN->"";};}

    private void refresh() {
        Color turn=board.sideToMove();
        double evaluation=analyzedScore==null?evaluator.evaluate(board):analyzedScore;
        evaluationBar.setEvaluation(evaluation);
        evaluationScore.setText(String.format("%+.1f",evaluation/100.0));
        for(int r=0;r<8;r++) for(int c=0;c<8;c++) {
            JButton b=cells[r][c]; Piece p=board.getPiece(r,c);
            b.setText(p==null?"":glyph(p));
            b.setBackground((r+c)%2==0?new java.awt.Color(235,236,208):new java.awt.Color(119,149,86));
            b.setEnabled(!aiThinking && !isAi(turn) && !isGameOver());
            if(r==selectedRow&&c==selectedCol) b.setBackground(new java.awt.Color(246,246,105));
            for(int[] m:legal) if(m[0]==r&&m[1]==c) b.setBackground(new java.awt.Color(130,190,115));
        }
        String who=turn==Color.WHITE?"White":"Black";
        if(!board.hasLegalMove()) status.setText(board.inCheck(turn)?"Checkmate — "+(turn==Color.WHITE?"Black":"White")+" wins":"Stalemate — draw");
        else if(board.isDraw()) status.setText("Draw — 50 move rule, repetition, or insufficient material");
        else status.setText(aiThinking?who+" minimax thinking…":(isAi(turn)?who+" ("+(isMinimax(turn)?"minimax":"random")+" AI)":"Your turn as "+who)+(board.inCheck(turn)?" — check":""));
        undoButton.setEnabled(historyCursor>0); redoButton.setEnabled(historyCursor<moveHistory.size());
    }

    private String glyph(Piece p) {
        String[] white={"♔","♕","♖","♗","♘","♙"}, black={"♚","♛","♜","♝","♞","♟"};
        int i=switch(p.type()){case KING->0;case QUEEN->1;case ROOK->2;case BISHOP->3;case KNIGHT->4;case PAWN->5;};
        return (p.color()==Color.WHITE?white:black)[i];
    }
}
