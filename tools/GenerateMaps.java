import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Random;

/**
 * Generates 8 Cel-Shaded Manga Ink stage maps (1280x576) + 8 matching transparent
 * foreground layers (canopies, torii gates, rock arches, ice pines, demon gates),
 * styled with bold black ink outlines and 2-3 tone cel shading to match the SD Chibi art.
 *
 * Run with:
 *   java tools/GenerateMaps.java src/main/resources/assets/images
 */
public class GenerateMaps {

    private static final int W = 1280;
    private static final int H = 576;
    private static final Color INK = new Color(22, 16, 32);

    public static void main(String[] args) throws IOException {
        File dir = new File(args.length > 0 ? args[0] : "src/main/resources/assets/images");
        dir.mkdirs();

        // 1. Forest Road
        buildBiomeMap(dir, "stage_forest", 101,
                new Color(86, 168, 86), new Color(72, 148, 76), new Color(118, 198, 96),
                new Color(52, 162, 212), new Color(118, 218, 248), 610,
                new int[][]{{562, 384}}, new Color(158, 102, 54),
                new Color(44, 134, 62), new Color(88, 186, 86),
                new Color(142, 86, 48), new Color(90, 230, 145),
                new int[][]{{26, 96, 1}, {1254, 160, 1}},
                new int[][]{{52, 34}, {160, 26}, {1140, 32}, {1235, 58}, {54, 535}, {1110, 540}, {352, 250}, {864, 295}},
                "TREE");

        // 2. Sakura Shrine
        buildBiomeMap(dir, "stage_sakura", 202,
                new Color(106, 178, 98), new Color(90, 158, 88), new Color(146, 208, 118),
                new Color(62, 168, 214), new Color(145, 228, 250), 480,
                new int[][]{{432, 64}}, new Color(198, 56, 56),
                new Color(242, 138, 178), new Color(255, 194, 222),
                new Color(206, 46, 52), new Color(255, 218, 102),
                new int[][]{{26, 288, 1}, {1254, 224, 1}},
                new int[][]{{64, 42}, {180, 36}, {1140, 44}, {1235, 76}, {60, 528}, {1160, 525}, {672, 288}},
                "SAKURA");

        // 3. Snake Valley
        buildBiomeMap(dir, "stage_valley", 303,
                new Color(210, 146, 88), new Color(188, 124, 72), new Color(235, 178, 116),
                new Color(52, 166, 172), new Color(122, 224, 224), 545,
                new int[][]{{496, 448}}, new Color(188, 154, 114),
                new Color(172, 104, 62), new Color(224, 156, 102),
                new Color(168, 116, 74), new Color(255, 198, 92),
                new int[][]{{26, 480, 1}, {800, 552, 0}, {1254, 288, 1}},
                new int[][]{{48, 42}, {1234, 48}, {1234, 528}, {416, 288}},
                "ROCK");

        // 4. Sunken Ruins
        buildBiomeMap(dir, "stage_ruins", 404,
                new Color(98, 138, 132), new Color(82, 118, 116), new Color(132, 172, 164),
                new Color(44, 148, 168), new Color(116, 216, 232), 680,
                new int[][]{{632, 192}, {632, 384}}, new Color(152, 166, 162),
                new Color(72, 118, 108), new Color(128, 178, 158),
                new Color(102, 126, 128), new Color(96, 240, 230),
                new int[][]{{26, 160, 1}, {26, 416, 1}, {1254, 224, 1}},
                new int[][]{{54, 38}, {1230, 46}, {56, 536}, {1230, 530}, {480, 288}},
                "RUIN");

        // 5. Frozen Pass
        buildBiomeMap(dir, "stage_frozen", 505,
                new Color(202, 226, 242), new Color(180, 208, 228), new Color(235, 246, 255),
                new Color(92, 186, 232), new Color(185, 238, 255), 640,
                new int[][]{{592, 64}, {592, 448}}, new Color(142, 104, 72),
                new Color(62, 132, 156), new Color(175, 232, 250),
                new Color(110, 158, 198), new Color(145, 240, 255),
                new int[][]{{26, 160, 1}, {26, 416, 1}, {1254, 224, 1}, {1254, 352, 1}},
                new int[][]{{56, 36}, {175, 28}, {1165, 36}, {54, 534}, {1155, 536}, {640, 288}},
                "PINE");

        // 6. Sky Citadel
        buildBiomeMap(dir, "stage_sky", 606,
                new Color(158, 188, 228), new Color(138, 168, 212), new Color(214, 232, 252),
                new Color(112, 176, 242), new Color(235, 246, 255), 580,
                new int[][]{{532, 256}}, new Color(232, 226, 210),
                new Color(218, 234, 252), new Color(255, 255, 255),
                new Color(224, 192, 106), new Color(125, 230, 255),
                new int[][]{{26, 96, 1}, {26, 480, 1}, {736, 24, 0}, {1254, 288, 1}},
                new int[][]{{56, 288}, {1230, 48}, {1230, 526}, {980, 110}, {980, 466}},
                "CLOUD");

        // 7. Magma Forge
        buildBiomeMap(dir, "stage_magma", 707,
                new Color(74, 54, 62), new Color(60, 42, 50), new Color(102, 74, 80),
                new Color(238, 78, 34), new Color(255, 206, 72), 680,
                new int[][]{{632, 192}, {632, 320}}, new Color(104, 84, 92),
                new Color(52, 34, 42), new Color(235, 84, 42),
                new Color(92, 58, 62), new Color(255, 165, 55),
                new int[][]{{26, 160, 1}, {26, 480, 1}, {672, 552, 0}, {1254, 288, 1}},
                new int[][]{{52, 40}, {1232, 46}, {1232, 526}, {440, 250}},
                "SPIRE");

        // 8. Demon Gate
        buildBiomeMap(dir, "stage_demon", 808,
                new Color(56, 36, 64), new Color(44, 28, 52), new Color(82, 52, 92),
                new Color(230, 52, 48), new Color(255, 195, 76), 720,
                new int[][]{{672, 192}, {672, 384}}, new Color(84, 58, 92),
                new Color(42, 20, 52), new Color(235, 52, 98),
                new Color(64, 26, 58), new Color(255, 65, 112),
                new int[][]{{26, 96, 1}, {26, 480, 1}, {800, 24, 0}, {1254, 288, 1}},
                new int[][]{{48, 288}, {1232, 52}, {1232, 524}, {430, 340}},
                "SPIRE");

        System.out.println("Generated all 8 Cel-Shaded Manga Ink stage maps + 8 foreground layers!");
    }

    private static void buildBiomeMap(File dir, String baseName, long seed,
                                      Color baseA, Color baseB, Color patchCol,
                                      Color riverOuter, Color riverInner, int riverX,
                                      int[][] bridges, Color bridgeCol,
                                      Color fgDark, Color fgLight,
                                      Color gateBase, Color gateGem,
                                      int[][] gates, int[][] props, String propKind) throws IOException {
        Random rng = new Random(seed);
        BufferedImage bg = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = gfx(bg);

        // Crisp 2-tone cel-shaded tile checkerboard (no blurry gradients!)
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 20; c++) {
                g.setColor((r + c) % 2 == 0 ? baseA : baseB);
                g.fillRect(c * 64, r * 64, 64, 64);
                // Crisp subtle cel tile seam
                g.setColor(new Color(INK.getRed(), INK.getGreen(), INK.getBlue(), 24));
                g.drawRect(c * 64, r * 64, 64, 64);
            }
        }

        // Bold-ink cel-shaded terrain patches (grass tufts / stone slabs / snowdrifts)
        for (int i = 0; i < 42; i++) {
            int x = rng.nextInt(W - 40) + 20;
            int y = rng.nextInt(H - 40) + 20;
            int rw = 22 + rng.nextInt(38);
            int rh = 12 + rng.nextInt(18);
            g.setColor(patchCol);
            g.fillRoundRect(x, y, rw, rh, 10, 10);
            g.setColor(new Color(INK.getRed(), INK.getGreen(), INK.getBlue(), 55));
            g.setStroke(new BasicStroke(1.6f));
            g.drawRoundRect(x, y, rw, rh, 10, 10);
        }

        // Cel-shaded River / Lava Canal with bold black ink banks!
        Path2D river = new Path2D.Double();
        river.moveTo(riverX - 24, -20);
        river.curveTo(riverX + 44, 175, riverX - 36, 355, riverX + 18, H + 20);
        g.setStroke(new BasicStroke(56f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(INK);
        g.draw(river);
        g.setStroke(new BasicStroke(46f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(riverOuter);
        g.draw(river);
        g.setStroke(new BasicStroke(22f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(riverInner);
        g.draw(river);
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{18f, 20f}, 0f));
        g.setColor(new Color(255, 255, 255, 195));
        g.draw(river);

        // Bold-ink bridges over the river
        for (int[] b : bridges) {
            drawCelBridge(g, b[0], b[1], 96, 64, bridgeCol);
        }

        // Small cel-shaded ink boulders / flowers / crystals
        for (int i = 0; i < 55; i++) {
            int x = rng.nextInt(W - 30) + 15;
            int y = rng.nextInt(H - 30) + 15;
            if (i % 5 == 0) {
                g.setColor(new Color(0, 0, 0, 65));
                g.fillOval(x - 10, y - 2, 24, 12);
                g.setColor(fgDark);
                g.fillOval(x - 10, y - 10, 22, 16);
                g.setColor(fgLight);
                g.fillOval(x - 7, y - 8, 12, 8);
                g.setColor(INK);
                g.setStroke(new BasicStroke(2.2f));
                g.drawOval(x - 10, y - 10, 22, 16);
            } else {
                g.setColor(fgLight);
                g.fillOval(x, y, 6, 6);
                g.setColor(INK);
                g.setStroke(new BasicStroke(1.2f));
                g.drawOval(x, y, 6, 6);
            }
        }

        // Ground cast shadows under foreground props
        for (int[] p : props) {
            g.setColor(new Color(14, 12, 24, 85));
            g.fillOval(p[0] - 42, p[1] - 18, 90, 56);
        }

        g.dispose();
        ImageIO.write(bg, "png", new File(dir, baseName + ".png"));

        // Foreground layer (Bold-ink cel-shaded canopies, arches, gates drawn OVER enemies!)
        BufferedImage fg = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D f = gfx(fg);
        for (int[] p : props) {
            drawCelProp(f, p[0], p[1], propKind, fgDark, fgLight);
        }
        for (int[] gt : gates) {
            drawCelArchway(f, gt[0], gt[1], gateBase, gateGem, gt[2] == 1);
        }
        f.dispose();
        ImageIO.write(fg, "png", new File(dir, baseName + "_fg.png"));
    }

    private static void drawCelBridge(Graphics2D g, int x, int y, int w, int h, Color plank) {
        g.setColor(new Color(12, 10, 22, 110));
        g.fillRoundRect(x + 4, y + 6, w, h, 6, 6);
        g.setColor(plank);
        g.fillRoundRect(x, y, w, h, 6, 6);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.8f));
        g.drawRoundRect(x, y, w, h, 6, 6);
        for (int px = x + 14; px < x + w; px += 14) {
            g.drawLine(px, y + 4, px, y + h - 4);
        }
        // Railings with bold ink outline
        g.setColor(plank.brighter());
        g.fillRect(x - 3, y - 4, w + 6, 10);
        g.fillRect(x - 3, y + h - 6, w + 6, 10);
        g.setColor(INK);
        g.drawRect(x - 3, y - 4, w + 6, 10);
        g.drawRect(x - 3, y + h - 6, w + 6, 10);
    }

    private static void drawCelProp(Graphics2D g, int cx, int cy, String kind, Color dark, Color light) {
        g.setStroke(new BasicStroke(3.0f));
        switch (kind) {
            case "TREE", "SAKURA", "CLOUD" -> {
                int r = 44;
                g.setColor(dark);
                g.fillOval(cx - r, cy - r + 6, r * 2, (int) (r * 1.65));
                g.setColor(INK);
                g.drawOval(cx - r, cy - r + 6, r * 2, (int) (r * 1.65));
                g.setColor(light);
                g.fillOval(cx - r + 8, cy - r, (int) (r * 1.5), (int) (r * 1.25));
                g.setColor(INK);
                g.drawOval(cx - r + 8, cy - r, (int) (r * 1.5), (int) (r * 1.25));
            }
            case "PINE" -> {
                Polygon tri = new Polygon(new int[]{cx, cx + 42, cx - 42}, new int[]{cy - 44, cy + 28, cy + 28}, 3);
                g.setColor(dark);
                g.fillPolygon(tri);
                g.setColor(INK);
                g.drawPolygon(tri);
                Polygon snow = new Polygon(new int[]{cx, cx + 26, cx - 26}, new int[]{cy - 42, cy - 2, cy - 2}, 3);
                g.setColor(light);
                g.fillPolygon(snow);
                g.setColor(INK);
                g.drawPolygon(snow);
            }
            case "ROCK", "RUIN" -> {
                g.setColor(dark);
                g.fillRoundRect(cx - 48, cy - 20, 96, 38, 12, 12);
                g.setColor(light);
                g.fillRoundRect(cx - 42, cy - 16, 84, 14, 8, 8);
                g.setColor(INK);
                g.drawRoundRect(cx - 48, cy - 20, 96, 38, 12, 12);
            }
            default -> { // SPIRE
                Polygon p = new Polygon(
                        new int[]{cx, cx + 30, cx + 18, cx - 18, cx - 30},
                        new int[]{cy - 44, cy - 8, cy + 28, cy + 28, cy - 8}, 5);
                g.setColor(dark);
                g.fillPolygon(p);
                g.setColor(light);
                g.drawLine(cx, cy - 36, cx, cy + 20);
                g.setColor(INK);
                g.drawPolygon(p);
            }
        }
    }

    private static void drawCelArchway(Graphics2D g, int cx, int cy, Color base, Color gem, boolean vertical) {
        g.setStroke(new BasicStroke(3.0f));
        if (vertical) {
            g.setColor(base);
            g.fillRoundRect(cx - 17, cy - 44, 34, 88, 6, 6);
            g.setColor(base.brighter());
            g.fillRoundRect(cx - 11, cy - 38, 14, 76, 4, 4);
            g.setColor(INK);
            g.drawRoundRect(cx - 17, cy - 44, 34, 88, 6, 6);
            g.setColor(gem);
            g.fillOval(cx - 8, cy - 8, 16, 16);
            g.setColor(INK);
            g.drawOval(cx - 8, cy - 8, 16, 16);
        } else {
            g.setColor(base);
            g.fillRoundRect(cx - 44, cy - 17, 88, 34, 6, 6);
            g.setColor(base.brighter());
            g.fillRoundRect(cx - 38, cy - 11, 76, 14, 4, 4);
            g.setColor(INK);
            g.drawRoundRect(cx - 44, cy - 17, 88, 34, 6, 6);
            g.setColor(gem);
            g.fillOval(cx - 8, cy - 8, 16, 16);
            g.setColor(INK);
            g.drawOval(cx - 8, cy - 8, 16, 16);
        }
    }

    private static Graphics2D gfx(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }
}
