import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Renders the Grid Studio launcher icon from scratch: a teal rounded square,
 * a white 3x3 grid and one amber cell. No external assets are used.
 */
public final class IconGenerator {

    private static final int MASTER = 1024;

    public static void main(String[] args) throws Exception {
        String res = args.length > 0 ? args[0] : "app/src/main/res";
        int[] sizes = {48, 72, 96, 144, 192};
        String[] buckets = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};

        BufferedImage square = render(false);
        BufferedImage round = render(true);

        for (int i = 0; i < sizes.length; i++) {
            File dir = new File(res, "mipmap-" + buckets[i]);
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException("Cannot create " + dir);
            }
            write(square, sizes[i], new File(dir, "ic_launcher.png"));
            write(round, sizes[i], new File(dir, "ic_launcher_round.png"));
            System.out.println("wrote mipmap-" + buckets[i] + " (" + sizes[i] + "px)");
        }
    }

    private static BufferedImage render(boolean circular) {
        BufferedImage img = new BufferedImage(MASTER, MASTER, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        if (circular) {
            g.setClip(new Ellipse2D.Float(0, 0, MASTER, MASTER));
        }

        float inset = circular ? MASTER * 0.02f : MASTER * 0.04f;
        float arc = MASTER * 0.22f;
        RoundRectangle2D plate = new RoundRectangle2D.Float(
                inset, inset, MASTER - inset * 2, MASTER - inset * 2, arc, arc);
        g.setPaint(new GradientPaint(0, inset, new Color(0x14B8A6), 0, MASTER - inset, new Color(0x0F766E)));
        g.fill(plate);

        // Subtle inner highlight along the top edge.
        g.setColor(new Color(255, 255, 255, 26));
        g.fill(new RoundRectangle2D.Float(inset, inset, MASTER - inset * 2, (MASTER - inset * 2) * 0.42f, arc, arc));

        float pad = MASTER * 0.235f;
        float span = MASTER - pad * 2;
        float cell = span / 3f;

        // Amber centre cell.
        g.setColor(new Color(0xF59E0B));
        g.fill(new RoundRectangle2D.Float(
                pad + cell, pad + cell, cell, cell, MASTER * 0.018f, MASTER * 0.018f));

        // White grid.
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(MASTER * 0.036f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new RoundRectangle2D.Float(pad, pad, span, span, MASTER * 0.03f, MASTER * 0.03f));
        g.setStroke(new BasicStroke(MASTER * 0.030f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 1; i < 3; i++) {
            float x = pad + cell * i;
            float y = pad + cell * i;
            g.draw(new java.awt.geom.Line2D.Float(x, pad, x, pad + span));
            g.draw(new java.awt.geom.Line2D.Float(pad, y, pad + span, y));
        }

        g.dispose();
        return img;
    }

    private static void write(BufferedImage master, int size, File out) throws Exception {
        BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(master, 0, 0, size, size, null);
        g.dispose();
        ImageIO.write(scaled, "png", out);
    }
}
