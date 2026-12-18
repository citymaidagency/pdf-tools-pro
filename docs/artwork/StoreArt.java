import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

/** Render the Android vector mark at store resolution. Run java StoreArt.java here. */
class StoreArt {
    private static final Color RED = new Color(0xD81D37);

    private static void drawMark(Graphics2D g, int size, int x, int y) {
        g = (Graphics2D) g.create();
        g.translate(x, y);
        g.scale(size / 108.0, size / 108.0);
        Path2D page = new Path2D.Double();
        page.moveTo(36,25); page.lineTo(60,25); page.lineTo(77,42); page.lineTo(77,77);
        page.quadTo(77,83,71,83); page.lineTo(36,83); page.quadTo(30,83,30,77);
        page.lineTo(30,31); page.quadTo(30,25,36,25); page.closePath();
        g.setColor(Color.WHITE); g.fill(page);
        Path2D corner = new Path2D.Double();
        corner.moveTo(60,25); corner.lineTo(60,38); corner.quadTo(60,42,64,42);
        corner.lineTo(77,42); corner.closePath();
        g.setColor(new Color(0xFFA4AC)); g.fill(corner);
        g.setColor(RED);
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(40,39,50,39);
        g.drawLine(40,48,61,48);
        g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolyline(new int[]{41,49,66},new int[]{63,71,55},3);
        g.dispose();
    }

    public static void main(String[] args) throws Exception {
        for (boolean feature : new boolean[]{false, true}) {
            int w = feature ? 1024 : 512;
            int h = feature ? 500 : 512;
            BufferedImage image = new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0,0,new Color(0xB40A30),w,h,new Color(0xF53844)));
            g.fillRect(0,0,w,h);
            if (feature) {
                g.setColor(new Color(255,255,255,22));
                g.fillOval(508,-50,600,600);
                g.fillOval(586,28,444,444);
                g.setColor(Color.WHITE);
                g.setFont(new Font("SansSerif",Font.BOLD,69));
                g.drawString("PDF Tools Pro",82,235);
                g.setFont(new Font("SansSerif",Font.PLAIN,30));
                g.drawString("Scan, edit and organize offline",85,298);
                drawMark(g, 500,558,0);
            } else drawMark(g, 648,-68,-68);
            g.dispose();
            ImageIO.write(image,"png",new File(feature ? "feature.png" : "icon.png"));
        }
    }
}
