import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public class IconGen {
    private static final Color INK = new Color(0x1C, 0x1C, 0x1E);

    public static void main(String[] args) throws Exception {
        File drawable = new File(args[0]);
        File mipmap = new File(args[1]);
        drawable.mkdirs();
        mipmap.mkdirs();

        save(plus(), new File(drawable, "ic_add.png"));
        save(back(), new File(drawable, "ic_back.png"));
        save(imageIcon(), new File(drawable, "ic_image.png"));
        save(trash(), new File(drawable, "ic_delete.png"));
        save(noteIcon(), new File(drawable, "ic_note.png"));
        save(settingsIcon(), new File(drawable, "ic_settings.png"));
        save(checkIcon(), new File(drawable, "ic_check.png"));
        save(folderIcon(), new File(drawable, "ic_folder.png"));
        save(searchIcon(), new File(drawable, "ic_search.png"));
        save(filterIcon(), new File(drawable, "ic_filter.png"));
        save(drawIcon(), new File(drawable, "ic_draw.png"));
        save(eraserIcon(), new File(drawable, "ic_eraser.png"));
        save(restoreIcon(), new File(drawable, "ic_restore.png"));
        save(pinIcon(), new File(drawable, "ic_pin.png"));
        save(launcher(), new File(mipmap, "ic_launcher.png"));
    }

    private static BufferedImage plus() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(48, 26, 48, 70);
        g.drawLine(26, 48, 70, 48);
        g.dispose();
        return img;
    }

    private static BufferedImage back() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(58, 28, 34, 48);
        g.drawLine(34, 48, 58, 68);
        g.dispose();
        return img;
    }

    private static BufferedImage imageIcon() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new RoundRectangle2D.Float(18, 22, 60, 52, 10, 10));
        g.fill(new Ellipse2D.Float(30, 32, 12, 12));

        Path2D mountain = new Path2D.Float();
        mountain.moveTo(24, 64);
        mountain.lineTo(40, 46);
        mountain.lineTo(52, 58);
        mountain.lineTo(62, 48);
        mountain.lineTo(72, 64);
        g.draw(mountain);
        g.dispose();
        return img;
    }

    private static BufferedImage trash() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(28, 30, 68, 30);
        g.drawLine(42, 22, 54, 22);
        g.drawLine(42, 22, 42, 30);
        g.drawLine(54, 22, 54, 30);
        g.draw(new RoundRectangle2D.Float(32, 34, 32, 42, 6, 6));
        g.drawLine(44, 44, 44, 66);
        g.drawLine(52, 44, 52, 66);
        g.dispose();
        return img;
    }

    private static BufferedImage noteIcon() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new RoundRectangle2D.Float(26, 16, 44, 64, 10, 10));
        g.drawLine(38, 34, 58, 34);
        g.drawLine(38, 46, 58, 46);
        g.drawLine(38, 58, 50, 58);
        g.dispose();
        return img;
    }

    private static BufferedImage settingsIcon() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);

        int cx = 48;
        int cy = 48;
        g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * 2 * i / 8;
            int x1 = (int) Math.round(cx + Math.cos(angle) * 18);
            int y1 = (int) Math.round(cy + Math.sin(angle) * 18);
            int x2 = (int) Math.round(cx + Math.cos(angle) * 28);
            int y2 = (int) Math.round(cy + Math.sin(angle) * 28);
            g.drawLine(x1, y1, x2, y2);
        }

        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Ellipse2D.Float(29, 29, 38, 38));
        g.draw(new Ellipse2D.Float(41, 41, 14, 14));
        g.dispose();
        return img;
    }

    private static BufferedImage checkIcon() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(26, 50, 42, 66);
        g.drawLine(42, 66, 72, 32);
        g.dispose();
        return img;
    }

    private static BufferedImage folderIcon() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        Path2D folder = new Path2D.Float();
        folder.moveTo(18, 34);
        folder.lineTo(18, 26);
        folder.quadTo(18, 22, 22, 22);
        folder.lineTo(38, 22);
        folder.lineTo(44, 30);
        folder.lineTo(72, 30);
        folder.quadTo(78, 30, 78, 36);
        folder.lineTo(78, 66);
        folder.quadTo(78, 72, 72, 72);
        folder.lineTo(24, 72);
        folder.quadTo(18, 72, 18, 66);
        folder.closePath();
        g.draw(folder);
        g.dispose();
        return img;
    }

    private static BufferedImage searchIcon() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Ellipse2D.Float(22, 22, 44, 44));
        g.drawLine(59, 59, 76, 76);
        g.dispose();
        return img;
    }

    private static BufferedImage filterIcon() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        Path2D funnel = new Path2D.Float();
        funnel.moveTo(20, 24);
        funnel.lineTo(76, 24);
        funnel.lineTo(55, 49);
        funnel.lineTo(55, 73);
        funnel.lineTo(41, 64);
        funnel.lineTo(41, 49);
        funnel.closePath();
        g.draw(funnel);
        g.dispose();
        return img;
    }

    private static BufferedImage drawIcon() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(22, 74, 62, 34);
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(62, 34, 72, 44);
        g.drawLine(18, 78, 30, 66);
        g.drawLine(18, 78, 30, 78);
        g.drawLine(22, 74, 34, 74);
        g.dispose();
        return img;
    }

    private static BufferedImage eraserIcon() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.fill(new RoundRectangle2D.Float(24, 40, 48, 34, 8, 8));
        g.setColor(Color.WHITE);
        g.drawLine(24, 58, 72, 58);
        g.dispose();
        return img;
    }

    private static BufferedImage restoreIcon() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        Path2D arrow = new Path2D.Float();
        arrow.moveTo(38, 30);
        arrow.curveTo(62, 28, 76, 44, 70, 60);
        arrow.curveTo(64, 76, 44, 78, 32, 66);
        g.draw(arrow);

        g.drawLine(38, 30, 24, 20);
        g.drawLine(38, 30, 24, 40);
        g.dispose();
        return img;
    }

    private static BufferedImage pinIcon() {
        BufferedImage img = canvas(96);
        Graphics2D g = graphics(img);
        g.setColor(INK);

        g.fill(new RoundRectangle2D.Float(30, 20, 36, 14, 7, 7));

        Path2D body = new Path2D.Float();
        body.moveTo(36, 36);
        body.lineTo(60, 36);
        body.lineTo(54, 56);
        body.lineTo(42, 56);
        body.closePath();
        g.fill(body);

        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(48, 56, 48, 78);
        g.dispose();
        return img;
    }

    private static BufferedImage launcher() {
        BufferedImage img = canvas(192);
        Graphics2D g = graphics(img);

        // мягкая тень под иконкой
        g.setColor(new Color(0, 0, 0, 46));
        g.fill(new RoundRectangle2D.Float(12, 18, 168, 168, 42, 42));

        // фиолетовый градиент вместо старого коричневого
        g.setPaint(new GradientPaint(
                0, 0, new Color(0x9B, 0x70, 0xFF),
                192, 192, new Color(0x4E, 0x1C, 0xA0)));
        g.fill(new RoundRectangle2D.Float(10, 10, 172, 172, 42, 42));

        // лист заметки
        g.setColor(new Color(20, 8, 45, 45));
        g.fill(new RoundRectangle2D.Float(53, 39, 90, 118, 14, 14));
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Float(51, 35, 90, 118, 14, 14));

        // строки текста
        g.setColor(new Color(0xD8, 0xD1, 0xF0));
        g.fill(new RoundRectangle2D.Float(66, 58, 60, 5, 5, 5));
        g.fill(new RoundRectangle2D.Float(66, 71, 48, 5, 5, 5));
        g.fill(new RoundRectangle2D.Float(66, 84, 36, 5, 5, 5));

        // блок с картинкой
        g.setPaint(new GradientPaint(
                66, 101, new Color(0x8B, 0x5C, 0xF6),
                126, 134, new Color(0x5B, 0x21, 0xB6)));
        g.fill(new RoundRectangle2D.Float(66, 101, 60, 33, 6, 6));

        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Float(107, 105, 7, 7));
        Path2D mountain = new Path2D.Float();
        mountain.moveTo(73, 129);
        mountain.lineTo(87, 111);
        mountain.lineTo(98, 123);
        mountain.lineTo(105, 115);
        mountain.lineTo(119, 129);
        mountain.closePath();
        g.fill(mountain);

        g.dispose();
        return img;
    }

    private static BufferedImage canvas(int size) {
        return new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    }

    private static Graphics2D graphics(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    private static void save(BufferedImage img, File file) throws IOException {
        ImageIO.write(img, "png", file);
        System.out.println("icon: " + file.getPath());
    }
}
