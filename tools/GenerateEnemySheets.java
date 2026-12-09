import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Generates Cel-Shaded Manga Ink SD Anime Monster sprite sheets (4-frame walk/flap cycles)
 * plus matching standalone frame-0 sprites for all 10 enemy types, styled to match the
 * bold-ink cel-shaded hero Chibi sprites.
 *
 * Run with:
 *   java tools/GenerateEnemySheets.java src/main/resources/assets/images
 */
public class GenerateEnemySheets {

    private static final Color INK = new Color(20, 14, 28);

    public static void main(String[] args) throws IOException {
        File imgDir = new File(args.length > 0 ? args[0] : "src/main/resources/assets/images");
        File staticDir = new File(imgDir, "enemy");
        File sheetDir = new File(imgDir, "sheets/enemy");
        staticDir.mkdirs();
        sheetDir.mkdirs();

        build(staticDir, sheetDir, "normal", 84, "NORMAL");
        build(staticDir, sheetDir, "fast", 84, "FAST");
        build(staticDir, sheetDir, "tank", 92, "TANK");
        build(staticDir, sheetDir, "flying", 88, "FLYING");
        build(staticDir, sheetDir, "shield", 88, "SHIELD");
        build(staticDir, sheetDir, "healer", 88, "HEALER");
        build(staticDir, sheetDir, "splitter", 88, "SPLITTER");
        build(staticDir, sheetDir, "splitter_small", 64, "SPLITTER_SMALL");
        build(staticDir, sheetDir, "splitter_tiny", 48, "SPLITTER_TINY");
        build(staticDir, sheetDir, "boss", 136, "BOSS");

        System.out.println("Generated 10 Cel-Shaded Manga Ink SD Monster sheets + sprites!");
    }

    private static void build(File staticDir, File sheetDir, String name, int size, String kind) throws IOException {
        BufferedImage sheet = new BufferedImage(size * 4, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = gfx(sheet);
        for (int frame = 0; frame < 4; frame++) {
            Graphics2D fg = (Graphics2D) g.create(frame * size, 0, size, size);
            drawMonster(fg, size, kind, frame);
            fg.dispose();
        }
        g.dispose();
        ImageIO.write(sheet, "png", new File(sheetDir, name + ".png"));
        ImageIO.write(sheet.getSubimage(0, 0, size, size), "png", new File(staticDir, name + ".png"));
    }

    private static void drawMonster(Graphics2D g, int size, String kind, int frame) {
        double s = size / 84.0;
        double step = Math.sin(frame * Math.PI / 2.0);
        double bounce = Math.abs(step) * 4.5 * s;

        // Ground shadow
        g.setColor(new Color(14, 10, 24, 95));
        g.fillOval((int) (16 * s), (int) (68 * s), (int) (52 * s), (int) (11 * s));

        if ("FLYING".equals(kind)) {
            drawGargoyle(g, s, step, bounce);
            return;
        }
        if ("BOSS".equals(kind)) {
            drawDemonBoss(g, s, step, bounce);
            return;
        }

        // Animated stepping boots/legs with bold ink outline
        int ly = (int) (58 * s - Math.max(0, step) * 5 * s);
        int ry = (int) (58 * s - Math.max(0, -step) * 5 * s);
        g.setStroke(new BasicStroke((float) (2.6 * s)));
        g.setColor(new Color(52, 42, 66));
        g.fillRoundRect((int) (25 * s + step * 4 * s), ly, (int) (12 * s), (int) (14 * s), 5, 5);
        g.fillRoundRect((int) (47 * s - step * 4 * s), ry, (int) (12 * s), (int) (14 * s), 5, 5);
        g.setColor(INK);
        g.drawRoundRect((int) (25 * s + step * 4 * s), ly, (int) (12 * s), (int) (14 * s), 5, 5);
        g.drawRoundRect((int) (47 * s - step * 4 * s), ry, (int) (12 * s), (int) (14 * s), 5, 5);

        g.translate(0, -bounce);

        switch (kind) {
            case "NORMAL" -> drawArmoredGoblin(g, s, step);
            case "FAST" -> drawLightningWolf(g, s, step);
            case "TANK" -> drawRunicGolem(g, s);
            case "SHIELD" -> drawAegisKnight(g, s, frame);
            case "HEALER" -> drawShaman(g, s, frame);
            default -> drawHydraSlime(g, s, frame);
        }
    }

    private static void drawArmoredGoblin(Graphics2D g, double s, double step) {
        // Pointed goblin ears
        g.setColor(new Color(120, 188, 92));
        Polygon le = new Polygon(new int[]{(int) (20 * s), (int) (6 * s), (int) (22 * s)},
                new int[]{(int) (34 * s), (int) (26 * s), (int) (44 * s)}, 3);
        Polygon re = new Polygon(new int[]{(int) (64 * s), (int) (78 * s), (int) (62 * s)},
                new int[]{(int) (34 * s), (int) (26 * s), (int) (44 * s)}, 3);
        g.fillPolygon(le);
        g.fillPolygon(re);
        g.setColor(INK);
        g.drawPolygon(le);
        g.drawPolygon(re);

        // Armor vest torso
        g.setColor(new Color(165, 58, 64));
        g.fillRoundRect((int) (24 * s), (int) (44 * s), (int) (36 * s), (int) (20 * s), 8, 8);
        g.setColor(INK);
        g.drawRoundRect((int) (24 * s), (int) (44 * s), (int) (36 * s), (int) (20 * s), 8, 8);

        // SD Head (2-tone cel shading)
        g.setColor(new Color(110, 176, 86));
        g.fill(new Ellipse2D.Double(20 * s, 18 * s, 44 * s, 36 * s));
        g.setColor(new Color(146, 212, 110));
        g.fillArc((int) (22 * s), (int) (19 * s), (int) (40 * s), (int) (24 * s), 10, 160);
        g.setColor(INK);
        g.draw(new Ellipse2D.Double(20 * s, 18 * s, 44 * s, 36 * s));

        // Iron spiked helmet
        g.setColor(new Color(98, 108, 128));
        g.fillArc((int) (18 * s), (int) (12 * s), (int) (48 * s), (int) (26 * s), 0, 180);
        g.setColor(INK);
        g.drawArc((int) (18 * s), (int) (12 * s), (int) (48 * s), (int) (26 * s), 0, 180);
        g.drawLine((int) (18 * s), (int) (25 * s), (int) (66 * s), (int) (25 * s));

        // Fierce anime eyes + fanged grin
        drawAngryEyes(g, s, new Color(255, 224, 72));
        // Club weapon
        g.setColor(new Color(128, 84, 48));
        g.fillRoundRect((int) (62 * s), (int) (34 * s + step * 3 * s), (int) (10 * s), (int) (26 * s), 5, 5);
        g.setColor(INK);
        g.drawRoundRect((int) (62 * s), (int) (34 * s + step * 3 * s), (int) (10 * s), (int) (26 * s), 5, 5);
    }

    private static void drawLightningWolf(Graphics2D g, double s, double step) {
        // Spiky wolf ears + mane
        g.setColor(new Color(242, 162, 42));
        Polygon body = new Polygon(
                new int[]{(int) (16 * s), (int) (24 * s), (int) (36 * s), (int) (50 * s), (int) (64 * s), (int) (70 * s), (int) (58 * s), (int) (22 * s)},
                new int[]{(int) (48 * s), (int) (16 * s), (int) (26 * s), (int) (14 * s), (int) (26 * s), (int) (46 * s), (int) (62 * s), (int) (62 * s)}, 8);
        g.fillPolygon(body);
        g.setColor(new Color(255, 212, 92));
        g.fillOval((int) (24 * s), (int) (26 * s), (int) (36 * s), (int) (22 * s));
        g.setColor(INK);
        g.drawPolygon(body);
        drawAngryEyes(g, s, new Color(110, 248, 255));
        // Speed bolt accent
        g.setColor(new Color(255, 238, 102));
        g.drawLine((int) (4 * s), (int) (34 * s + step * 2 * s), (int) (16 * s), (int) (34 * s + step * 2 * s));
    }

    private static void drawRunicGolem(Graphics2D g, double s) {
        // Heavy cel-shaded iron golem
        g.setColor(new Color(102, 114, 134));
        g.fill(new RoundRectangle2D.Double(14 * s, 14 * s, 56 * s, 48 * s, 12 * s, 12 * s));
        g.setColor(new Color(148, 162, 184));
        g.fillRoundRect((int) (18 * s), (int) (16 * s), (int) (48 * s), (int) (16 * s), 8, 8);
        g.setColor(INK);
        g.draw(new RoundRectangle2D.Double(14 * s, 14 * s, 56 * s, 48 * s, 12 * s, 12 * s));
        // Visor slit
        g.setColor(INK);
        g.fillRoundRect((int) (24 * s), (int) (28 * s), (int) (36 * s), (int) (12 * s), 6, 6);
        g.setColor(new Color(255, 84, 58));
        g.fillOval((int) (30 * s), (int) (31 * s), (int) (8 * s), (int) (6 * s));
        g.fillOval((int) (46 * s), (int) (31 * s), (int) (8 * s), (int) (6 * s));
        // Glowing gold chest rune
        g.setColor(new Color(255, 206, 82));
        g.fillPolygon(new int[]{(int) (42 * s), (int) (50 * s), (int) (42 * s), (int) (34 * s)},
                new int[]{(int) (44 * s), (int) (52 * s), (int) (60 * s), (int) (52 * s)}, 4);
        g.setColor(INK);
        g.drawPolygon(new int[]{(int) (42 * s), (int) (50 * s), (int) (42 * s), (int) (34 * s)},
                new int[]{(int) (44 * s), (int) (52 * s), (int) (60 * s), (int) (52 * s)}, 4);
    }

    private static void drawAegisKnight(Graphics2D g, double s, int frame) {
        g.setColor(new Color(62, 112, 198));
        g.fill(new Ellipse2D.Double(18 * s, 18 * s, 48 * s, 44 * s));
        g.setColor(INK);
        g.draw(new Ellipse2D.Double(18 * s, 18 * s, 48 * s, 44 * s));
        drawAngryEyes(g, s, Color.WHITE);
        // Cel-shaded hexagonal energy tower shield in front
        int pulse = frame % 2 == 0 ? 2 : 0;
        Polygon shield = new Polygon(
                new int[]{(int) (42 * s), (int) ((64 + pulse) * s), (int) ((58 + pulse) * s), (int) (42 * s), (int) ((26 - pulse) * s), (int) ((20 - pulse) * s)},
                new int[]{(int) (34 * s), (int) (40 * s), (int) (62 * s), (int) (70 * s), (int) (62 * s), (int) (40 * s)}, 6);
        g.setColor(new Color(108, 218, 255, 205));
        g.fillPolygon(shield);
        g.setColor(INK);
        g.drawPolygon(shield);
    }

    private static void drawShaman(Graphics2D g, double s, int frame) {
        // Hooded emerald robe
        Path2D robe = new Path2D.Double();
        robe.moveTo(42 * s, 10 * s);
        robe.lineTo(18 * s, 62 * s);
        robe.lineTo(66 * s, 62 * s);
        robe.closePath();
        g.setColor(new Color(48, 176, 118));
        g.fill(robe);
        g.setColor(INK);
        g.draw(robe);
        // Inner dark hood & glowing eyes
        g.setColor(new Color(22, 46, 38));
        g.fillOval((int) (28 * s), (int) (24 * s), (int) (28 * s), (int) (18 * s));
        g.setColor(new Color(152, 255, 172));
        g.fillOval((int) (33 * s), (int) (30 * s), (int) (6 * s), (int) (6 * s));
        g.fillOval((int) (45 * s), (int) (30 * s), (int) (6 * s), (int) (6 * s));
        // Healing cross emblem
        int glow = frame % 2 == 0 ? 1 : 0;
        g.setColor(new Color(225, 255, 232));
        g.fillRect((int) (38 * s), (int) ((44 - glow) * s), (int) (8 * s), (int) (16 * s));
        g.fillRect((int) (34 * s), (int) ((48 - glow) * s), (int) (16 * s), (int) (8 * s));
    }

    private static void drawHydraSlime(Graphics2D g, double s, int frame) {
        g.setColor(new Color(166, 72, 232));
        g.fill(new Ellipse2D.Double(14 * s, 20 * s, 56 * s, 42 * s));
        g.setColor(new Color(212, 132, 255));
        g.fillOval((int) (22 * s), (int) (24 * s), (int) (22 * s), (int) (12 * s));
        g.setColor(INK);
        g.draw(new Ellipse2D.Double(14 * s, 20 * s, 56 * s, 42 * s));
        // Twin white horns
        g.setColor(new Color(245, 238, 255));
        Polygon h1 = new Polygon(new int[]{(int) (22 * s), (int) (14 * s), (int) (30 * s)},
                new int[]{(int) (26 * s), (int) (10 * s), (int) (20 * s)}, 3);
        Polygon h2 = new Polygon(new int[]{(int) (62 * s), (int) (70 * s), (int) (54 * s)},
                new int[]{(int) (26 * s), (int) (10 * s), (int) (20 * s)}, 3);
        g.fillPolygon(h1);
        g.fillPolygon(h2);
        g.setColor(INK);
        g.drawPolygon(h1);
        g.drawPolygon(h2);
        drawAngryEyes(g, s, new Color(112, 255, 212));
    }

    private static void drawGargoyle(Graphics2D g, double s, double step, double bounce) {
        double wingY = step * 12 * s;
        g.setStroke(new BasicStroke((float) (2.6 * s)));
        Path2D wings = new Path2D.Double();
        wings.moveTo(42 * s, 36 * s);
        wings.lineTo(4 * s, 18 * s + wingY);
        wings.lineTo(14 * s, 42 * s + wingY * 0.5);
        wings.lineTo(42 * s, 46 * s);
        wings.lineTo(70 * s, 42 * s + wingY * 0.5);
        wings.lineTo(80 * s, 18 * s + wingY);
        wings.closePath();
        g.setColor(new Color(74, 152, 232));
        g.fill(wings);
        g.setColor(INK);
        g.draw(wings);

        g.setColor(new Color(54, 62, 118));
        g.fillOval((int) (26 * s), (int) (22 * s - bounce * 0.4), (int) (32 * s), (int) (32 * s));
        g.setColor(INK);
        g.drawOval((int) (26 * s), (int) (22 * s - bounce * 0.4), (int) (32 * s), (int) (32 * s));
        g.setColor(new Color(128, 255, 255));
        g.fillOval((int) (32 * s), (int) (33 * s - bounce * 0.4), (int) (7 * s), (int) (6 * s));
        g.fillOval((int) (45 * s), (int) (33 * s - bounce * 0.4), (int) (7 * s), (int) (6 * s));
    }

    private static void drawDemonBoss(Graphics2D g, double s, double step, double bounce) {
        double wingY = step * 12 * s;
        g.setStroke(new BasicStroke((float) (2.2 * s)));
        // Flapping crimson demon wings
        Path2D wings = new Path2D.Double();
        wings.moveTo(42 * s, 34 * s);
        wings.lineTo(3 * s, 10 * s + wingY);
        wings.lineTo(10 * s, 44 * s + wingY * 0.4);
        wings.lineTo(42 * s, 50 * s);
        wings.lineTo(74 * s, 44 * s + wingY * 0.4);
        wings.lineTo(81 * s, 10 * s + wingY);
        wings.closePath();
        g.setColor(new Color(182, 28, 66));
        g.fill(wings);
        g.setColor(INK);
        g.draw(wings);

        // Stomping boots
        g.setColor(new Color(40, 22, 48));
        g.fillRoundRect((int) (26 * s + step * 3 * s), (int) (58 * s - Math.max(0, step) * 4 * s), (int) (13 * s), (int) (16 * s), 6, 6);
        g.fillRoundRect((int) (45 * s - step * 3 * s), (int) (58 * s - Math.max(0, -step) * 4 * s), (int) (13 * s), (int) (16 * s), 6, 6);
        g.setColor(INK);
        g.drawRoundRect((int) (26 * s + step * 3 * s), (int) (58 * s - Math.max(0, step) * 4 * s), (int) (13 * s), (int) (16 * s), 6, 6);
        g.drawRoundRect((int) (45 * s - step * 3 * s), (int) (58 * s - Math.max(0, -step) * 4 * s), (int) (13 * s), (int) (16 * s), 6, 6);

        g.translate(0, -bounce * 0.6);
        // Armored demon overlord body (cel-shaded)
        g.setColor(new Color(64, 28, 68));
        g.fill(new RoundRectangle2D.Double(18 * s, 20 * s, 48 * s, 44 * s, 14 * s, 14 * s));
        g.setColor(new Color(102, 46, 104));
        g.fillRoundRect((int) (22 * s), (int) (22 * s), (int) (40 * s), (int) (16 * s), 8, 8);
        g.setColor(INK);
        g.draw(new RoundRectangle2D.Double(18 * s, 20 * s, 48 * s, 44 * s, 14 * s, 14 * s));

        // Giant curved gold horns
        g.setColor(new Color(255, 206, 92));
        Polygon lh = new Polygon(new int[]{(int) (22 * s), (int) (9 * s), (int) (17 * s), (int) (30 * s)},
                new int[]{(int) (24 * s), (int) (5 * s), (int) (3 * s), (int) (19 * s)}, 4);
        Polygon rh = new Polygon(new int[]{(int) (62 * s), (int) (75 * s), (int) (67 * s), (int) (54 * s)},
                new int[]{(int) (24 * s), (int) (5 * s), (int) (3 * s), (int) (19 * s)}, 4);
        g.fillPolygon(lh);
        g.fillPolygon(rh);
        g.setColor(INK);
        g.drawPolygon(lh);
        g.drawPolygon(rh);

        // Glowing golden eyes & crimson chest core
        drawAngryEyes(g, s, new Color(255, 220, 68));
        g.setColor(new Color(255, 58, 108));
        g.fillOval((int) (35 * s), (int) (46 * s), (int) (14 * s), (int) (14 * s));
        g.setColor(INK);
        g.drawOval((int) (35 * s), (int) (46 * s), (int) (14 * s), (int) (14 * s));
    }

    private static void drawAngryEyes(Graphics2D g, double s, Color iris) {
        g.setColor(iris);
        g.fillOval((int) (27 * s), (int) (32 * s), (int) (11 * s), (int) (10 * s));
        g.fillOval((int) (46 * s), (int) (32 * s), (int) (11 * s), (int) (10 * s));
        g.setColor(INK);
        g.fillOval((int) (31 * s), (int) (35 * s), (int) (4 * s), (int) (5 * s));
        g.fillOval((int) (50 * s), (int) (35 * s), (int) (4 * s), (int) (5 * s));
        g.setStroke(new BasicStroke((float) (2.4 * s)));
        g.drawLine((int) (25 * s), (int) (30 * s), (int) (39 * s), (int) (34 * s));
        g.drawLine((int) (59 * s), (int) (30 * s), (int) (45 * s), (int) (34 * s));
    }

    private static Graphics2D gfx(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }
}
