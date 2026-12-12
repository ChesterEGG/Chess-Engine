import javax.swing.*;
import java.awt.*;

/** Vertical material advantage bar: White's share rises from the bottom. */
public class EvaluationBar extends JComponent {
    private double whiteCentipawns;

    public EvaluationBar(){setPreferredSize(new Dimension(28,1));setMinimumSize(new Dimension(22,1));}
    public void setEvaluation(double whiteCentipawns){this.whiteCentipawns=whiteCentipawns;repaint();}

    @Override protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);
        Graphics2D g=(Graphics2D)graphics.create();
        int w=getWidth(),h=getHeight();
        double whiteShare=1.0/(1.0+Math.exp(-whiteCentipawns/350.0));
        whiteShare=Math.max(0.06,Math.min(0.94,whiteShare));
        int whiteHeight=(int)Math.round(h*whiteShare);
        g.setColor(new Color(38,37,34));g.fillRect(0,0,w,h);
        g.setColor(new Color(240,239,230));g.fillRect(0,h-whiteHeight,w,whiteHeight);
        g.setColor(new Color(15,15,15,90));g.drawRect(0,0,w-1,h-1);
        g.dispose();
    }
}
