import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Generates multi-frame Chibi Sprite Sheets for every unit (4 frames x 3 rows:
 * IDLE, ATTACK, SKILL) and every enemy (4 frames x 1 row: WALK), matching the
 * shonen manga hero designs.
 *
 * Run with:
 *   java tools/GenerateSpriteSheets.java src/main/resources/assets
 */
public class GenerateSpriteSheets {

    private static final Color INK = new Color(20, 14, 30);
    private static final Color SKIN = new Color(255, 224, 200);
    private static final Color SKIN_SHADE = new Color(238, 192, 165);
    private static final Color BLUSH = new Color(255, 120, 150, 130);

    public static void main(String[] args) throws IOException {
        File root = new File(args.length > 0 ? args[0] : "src/main/resources/assets");
        File unitSheetDir = new File(root, "images/sheets/unit");
        File enemySheetDir = new File(root, "images/sheets/enemy");
        unitSheetDir.mkdirs();
        enemySheetDir.mkdirs();

        generateUnitSheets(unitSheetDir);
        generateEnemySheets(enemySheetDir);
        System.out.println("Generated all multi-frame Chibi sprite sheets in " + root.getPath() + "/images/sheets");
    }

    private static Graphics2D gfx(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    // ==================== 16 UNIT SPRITE SHEETS (4 cols x 3 rows of 96x96) ====================

    private static void generateUnitSheets(File dir) throws IOException {
        // Swordsman line (Common matches our new black-crimson manga Swordsman!)
        unitSheet(new File(dir, "swordsman.png"), "SWORDSMAN", 0,
                new Color(220, 70, 50), new Color(46, 52, 96), new Color(30, 26, 40), new Color(255, 165, 60));
        unitSheet(new File(dir, "knight.png"), "SWORDSMAN", 1,
                new Color(55, 125, 240), new Color(185, 200, 232), new Color(240, 195, 75), new Color(115, 210, 255));
        unitSheet(new File(dir, "paladin.png"), "SWORDSMAN", 2,
                new Color(245, 195, 60), new Color(245, 245, 255), new Color(255, 215, 90), new Color(255, 230, 120));
        unitSheet(new File(dir, "sword_saint.png"), "SWORDSMAN", 3,
                new Color(225, 45, 75), new Color(34, 24, 48), new Color(218, 222, 235), new Color(255, 70, 100));

        // Archer line (Common matches our new emerald-scarf manga Archer!)
        unitSheet(new File(dir, "archer.png"), "ARCHER", 0,
                new Color(45, 155, 90), new Color(65, 115, 78), new Color(34, 92, 72), new Color(80, 240, 255));
        unitSheet(new File(dir, "ranger.png"), "ARCHER", 1,
                new Color(35, 165, 150), new Color(48, 92, 86), new Color(45, 195, 165), new Color(100, 245, 210));
        unitSheet(new File(dir, "hawkeye.png"), "ARCHER", 2,
                new Color(235, 140, 40), new Color(68, 42, 88), new Color(250, 185, 65), new Color(255, 205, 90));
        unitSheet(new File(dir, "star_archer.png"), "ARCHER", 3,
                new Color(50, 145, 85), new Color(160, 130, 95), new Color(40, 45, 60), new Color(115, 235, 255));

        // Mage line (Common matches our new silver-violet navy-coat manga Mage!)
        unitSheet(new File(dir, "mage.png"), "MAGE", 0,
                new Color(145, 65, 230), new Color(36, 44, 88), new Color(195, 185, 225), new Color(210, 95, 255));
        unitSheet(new File(dir, "sorcerer.png"), "MAGE", 1,
                new Color(225, 75, 55), new Color(88, 28, 48), new Color(255, 115, 65), new Color(255, 155, 70));
        unitSheet(new File(dir, "archmage.png"), "MAGE", 2,
                new Color(65, 165, 255), new Color(35, 65, 145), new Color(245, 245, 255), new Color(110, 225, 255));
        unitSheet(new File(dir, "void_sage.png"), "MAGE", 3,
                new Color(155, 65, 255), new Color(26, 28, 62), new Color(235, 240, 255), new Color(90, 225, 255));

        // Support line (Common matches our new blonde white-crimson shrine Support!)
        unitSheet(new File(dir, "support.png"), "SUPPORT", 0,
                new Color(215, 55, 75), new Color(248, 244, 242), new Color(245, 205, 95), new Color(255, 220, 95));
        unitSheet(new File(dir, "cleric.png"), "SUPPORT", 1,
                new Color(85, 190, 235), new Color(240, 248, 255), new Color(130, 215, 255), new Color(160, 245, 255));
        unitSheet(new File(dir, "oracle.png"), "SUPPORT", 2,
                new Color(245, 185, 75), new Color(115, 60, 150), new Color(255, 225, 140), new Color(255, 235, 130));
        unitSheet(new File(dir, "goddess.png"), "SUPPORT", 3,
                new Color(255, 205, 85), new Color(255, 252, 245), new Color(255, 238, 165), new Color(255, 215, 110));
    }

    private static void unitSheet(File out, String line, int tier,
                                  Color primary, Color outfit, Color hair, Color accent) throws IOException {
        int fw = 96, fh = 96;
        BufferedImage sheet = new BufferedImage(fw * 4, fh * 3, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = gfx(sheet);

        for (int row = 0; row < 3; row++) { // 0=IDLE, 1=ATTACK, 2=SKILL
            for (int col = 0; col < 4; col++) {
                Graphics2D fg = (Graphics2D) g.create(col * fw, row * fh, fw, fh);
                drawUnitFrame(fg, line, tier, primary, outfit, hair, accent, row, col);
                fg.dispose();
            }
        }
        g.dispose();
        ImageIO.write(sheet, "png", out);
    }

    private static void drawUnitFrame(Graphics2D g, String line, int tier,
                                      Color primary, Color outfit, Color hair, Color accent,
                                      int animRow, int frame) {
        // Compute frame motion
        double bobY = switch (animRow) {
            case 0 -> (frame == 1 || frame == 3) ? -2.0 : (frame == 2 ? -3.5 : 0.0); // idle breath
            case 1 -> frame == 1 ? -4.0 : (frame == 2 ? -1.5 : 0.0);                // attack lunge
            default -> frame == 1 ? -6.0 : (frame == 2 ? -8.0 : -2.0);              // skill leap
        };
        double lungeX = (animRow == 1 && (frame == 1 || frame == 2)) ? 5.0 : 0.0;

        // Ground shadow
        g.setColor(new Color(10, 8, 22, 105));
        g.fillOval(22, 76, 52, 13);

        // Skill magic circle on ground (Row 2)
        if (animRow == 2) {
            float alpha = frame == 2 ? 0.9f : 0.55f;
            int r = 24 + frame * 7;
            g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), (int) (180 * alpha)));
            g.setStroke(new BasicStroke(2.6f));
            g.drawOval(48 - r, 78 - r / 3, r * 2, (r * 2) / 3);
            RadialGradientPaint skillGlow = new RadialGradientPaint(
                    new Point2D.Float(48, 52), 42,
                    new float[]{0f, 0.6f, 1f},
                    new Color[]{
                        new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), frame == 2 ? 155 : 95),
                        new Color(primary.getRed(), primary.getGreen(), primary.getBlue(), 45),
                        new Color(0, 0, 0, 0)
                    });
            g.setPaint(skillGlow);
            g.fillOval(6, 10, 84, 84);
        }

        // Rarity aura under feet
        Color[] tierColors = {
            new Color(165, 180, 200, 100),
            new Color(70, 170, 255, 165),
            new Color(255, 195, 50, 200),
            new Color(235, 75, 255, 225)
        };
        g.setColor(tierColors[tier]);
        g.setStroke(new BasicStroke(tier >= 2 ? 2.4f : 1.6f));
        g.drawOval(19, 73, 58, 15);

        g.translate(lungeX, bobY);

        // Animated legs (subtle stance shift on attack/skill)
        int leftFootX = (animRow == 1 && frame == 2) ? 33 : 36;
        int rightFootX = (animRow == 1 && frame == 2) ? 55 : 51;
        g.setColor(INK);
        g.fillRoundRect(leftFootX, 71, 9, 10, 4, 4);
        g.fillRoundRect(rightFootX, 71, 9, 10, 4, 4);

        // Mythic wings / aura behind character
        if (tier == 3) {
            double flap = Math.sin(frame * Math.PI / 2.0) * 4.0;
            for (int side : new int[]{-1, 1}) {
                Path2D wing = new Path2D.Double();
                wing.moveTo(48 + side * 12, 48);
                wing.quadTo(48 + side * 42, 24 - flap, 48 + side * 44, 44 - flap);
                wing.quadTo(48 + side * 34, 62, 48 + side * 14, 62);
                wing.closePath();
                g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 185));
                g.fill(wing);
                g.setColor(INK);
                g.setStroke(new BasicStroke(1.8f));
                g.draw(wing);
            }
        }

        // Cape / scarf sway
        double capeSway = (frame % 2 == 0) ? -2.0 : 3.0;
        if (tier >= 1 || "ARCHER".equals(line) || "MAGE".equals(line)) {
            Path2D cape = new Path2D.Double();
            cape.moveTo(31, 50);
            cape.quadTo(18 + capeSway, 67, 22 + capeSway, 77);
            cape.lineTo(72 + capeSway * 0.5, 77);
            cape.quadTo(75, 67, 65, 50);
            cape.closePath();
            g.setColor(primary.darker());
            g.fill(cape);
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.2f));
            g.draw(cape);
        }

        // Torso
        Path2D body = new Path2D.Double();
        body.moveTo(35, 51);
        body.lineTo(29, 75);
        body.quadTo(48, 79, 67, 75);
        body.lineTo(61, 51);
        body.closePath();
        g.setPaint(new GradientPaint(30, 51, outfit.brighter(), 66, 76, outfit.darker()));
        g.fill(body);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.4f));
        g.draw(body);

        // Chest trim / emblem
        g.setColor(primary);
        g.fillRoundRect(41, 55, 14, 14, 5, 5);
        g.setColor(accent);
        g.fillOval(45, 58, 6, 6);

        // Back spiky hair
        g.setColor(hair.darker());
        g.fillRoundRect(25, 22, 46, 34, 18, 18);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.4f));
        g.drawRoundRect(25, 22, 46, 34, 18, 18);

        // Head
        g.setPaint(new GradientPaint(32, 22, SKIN, 64, 52, SKIN_SHADE));
        g.fillOval(28, 20, 40, 35);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.4f));
        g.drawOval(28, 20, 40, 35);

        // Eyes (intense shonen eyes; blink on idle frame 3)
        if (animRow == 0 && frame == 3) {
            g.setColor(INK);
            g.setStroke(new BasicStroke(2.2f));
            g.drawLine(36, 39, 44, 39);
            g.drawLine(52, 39, 60, 39);
        } else {
            drawShonenEye(g, 36, 34, accent);
            drawShonenEye(g, 52, 34, accent);
        }

        // Blush & fierce shonen grin / smile
        g.setColor(BLUSH);
        g.fillOval(32, 43, 6, 3);
        g.fillOval(58, 43, 6, 3);
        g.setColor(INK);
        g.setStroke(new BasicStroke(1.8f));
        if (animRow >= 1 && (frame == 1 || frame == 2)) {
            g.setColor(Color.WHITE);
            g.fillArc(42, 43, 12, 7, 180, 180);
            g.setColor(INK);
            g.drawArc(42, 43, 12, 7, 180, 180);
            g.drawLine(42, 46, 54, 46);
        } else {
            g.draw(new Arc2D.Double(44, 44, 8, 5, 200, 140, Arc2D.OPEN));
        }

        // Bold spiky shonen front bangs
        Path2D bangs = new Path2D.Double();
        bangs.moveTo(25, 33);
        bangs.lineTo(29, 17);
        bangs.lineTo(39, 21);
        bangs.lineTo(48, 12);
        bangs.lineTo(57, 20);
        bangs.lineTo(67, 16);
        bangs.lineTo(71, 33);
        bangs.lineTo(63, 27);
        bangs.lineTo(58, 34);
        bangs.lineTo(51, 25);
        bangs.lineTo(45, 34);
        bangs.lineTo(39, 25);
        bangs.lineTo(33, 33);
        bangs.closePath();
        g.setPaint(new GradientPaint(28, 12, hair.brighter(), 68, 34, hair));
        g.fill(bangs);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.2f));
        g.draw(bangs);

        // Signature red hair streak for Swordsman Common
        if ("SWORDSMAN".equals(line) && tier == 0) {
            g.setColor(primary);
            g.fillPolygon(new int[]{45, 48, 52}, new int[]{24, 14, 24}, 3);
        }

        // Animated Weapon + Attack/Skill VFX!
        drawAnimatedWeapon(g, line, primary, accent, tier, animRow, frame);
    }

    private static void drawShonenEye(Graphics2D g, int x, int y, Color iris) {
        g.setColor(Color.WHITE);
        g.fillOval(x, y, 8, 9);
        g.setColor(iris.darker());
        g.fillOval(x + 1, y + 1, 6, 7);
        g.setColor(iris.brighter());
        g.fillOval(x + 2, y + 4, 4, 4);
        g.setColor(INK);
        g.fillOval(x + 2, y + 2, 4, 4);
        g.setColor(Color.WHITE);
        g.fillOval(x + 2, y + 1, 2, 2);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.0f));
        g.drawLine(x - 1, y, x + 9, y + 1);
    }

    private static void drawAnimatedWeapon(Graphics2D g, String line, Color primary, Color accent,
                                           int tier, int animRow, int frame) {
        AffineTransform saved = g.getTransform();
        switch (line) {
            case "SWORDSMAN" -> {
                // Sword pivots around shoulder/hand (66, 60)
                double angleDeg = switch (animRow) {
                    case 0 -> frame * 3 - 4;                                    // idle subtle sway
                    case 1 -> switch (frame) {
                        case 0 -> -55;  // wind-up back
                        case 1 -> 25;   // mid-swing
                        case 2 -> 68;   // full cleave forward
                        default -> 12;  // recovery
                    };
                    default -> switch (frame) {
                        case 0 -> -80;
                        case 1 -> 15;
                        case 2 -> 95;
                        default -> 0;
                    };
                };
                g.rotate(Math.toRadians(angleDeg), 68, 60);
                Polygon blade = new Polygon(new int[]{66, 78, 84, 72}, new int[]{62, 22, 16, 66}, 4);
                g.setPaint(new GradientPaint(66, 62, accent, 84, 16, Color.WHITE));
                g.fillPolygon(blade);
                g.setColor(INK);
                g.setStroke(new BasicStroke(2.2f));
                g.drawPolygon(blade);
                g.setColor(primary);
                g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(61, 59, 76, 65);
                g.setTransform(saved);

                // Dramatic Manga Slash Arc on Attack/Skill frame 1-2!
                if ((animRow == 1 || animRow == 2) && (frame == 1 || frame == 2)) {
                    g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 215));
                    g.setStroke(new BasicStroke(animRow == 2 ? 7f : 5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.drawArc(44, 14, 48, 64, -70, 150);
                    g.setColor(Color.WHITE);
                    g.setStroke(new BasicStroke(2.2f));
                    g.drawArc(48, 18, 40, 56, -65, 140);
                }
            }
            case "ARCHER" -> {
                double pull = (animRow >= 1 && frame == 1) ? 8.0 : (animRow >= 1 && frame == 0 ? 4.0 : 0.0);
                g.setColor(tier >= 2 ? accent : new Color(135, 85, 42));
                g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawArc(60, 34, 24, 42, -75, 150);
                // Bowstring bends back when drawing!
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(1.5f));
                Path2D str = new Path2D.Double();
                str.moveTo(75, 36);
                str.lineTo(75 - pull, 55);
                str.lineTo(75, 74);
                g.draw(str);
                // Glowing energy arrow (fires forward on frame 2!)
                if (!(animRow >= 1 && frame == 3)) {
                    double arrowShift = (animRow >= 1 && frame == 2) ? 10.0 : -pull;
                    g.setColor(accent);
                    g.setStroke(new BasicStroke(2.6f));
                    g.drawLine((int) (66 + arrowShift), 55, (int) (90 + arrowShift), 55);
                    if (animRow == 2 && frame == 2) {
                        // Triple volley beams on skill!
                        g.drawLine(72, 46, 94, 40);
                        g.drawLine(72, 64, 94, 70);
                    }
                }
            }
            case "MAGE" -> {
                double lift = (animRow >= 1 && (frame == 1 || frame == 2)) ? -10.0 : 0.0;
                g.setColor(new Color(95, 65, 45));
                g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(74, (int) (34 + lift), 78, (int) (80 + lift * 0.4));
                int glowR = (animRow == 2 && frame == 2) ? 22 : (animRow == 1 && frame == 2 ? 18 : 12);
                RadialGradientPaint glow = new RadialGradientPaint(
                        new Point2D.Float(74, (float) (30 + lift)), glowR,
                        new float[]{0f, 0.5f, 1f},
                        new Color[]{Color.WHITE, accent, new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 0)});
                g.setPaint(glow);
                g.fillOval(74 - glowR, (int) (30 + lift) - glowR, glowR * 2, glowR * 2);
                g.setColor(accent);
                g.fillOval(68, (int) (24 + lift), 12, 12);
                g.setColor(INK);
                g.setStroke(new BasicStroke(1.6f));
                g.drawOval(68, (int) (24 + lift), 12, 12);
            }
            case "SUPPORT" -> {
                double raise = (animRow >= 1 && (frame == 1 || frame == 2)) ? -8.0 : 0.0;
                int orbR = (animRow == 2 && frame == 2) ? 24 : 15;
                RadialGradientPaint glow = new RadialGradientPaint(
                        new Point2D.Float(75, (float) (44 + raise)), orbR,
                        new float[]{0f, 0.5f, 1f},
                        new Color[]{Color.WHITE, accent, new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 0)});
                g.setPaint(glow);
                g.fillOval(75 - orbR, (int) (44 + raise) - orbR, orbR * 2, orbR * 2);
                g.setColor(new Color(210, 175, 85));
                g.setStroke(new BasicStroke(3f));
                g.drawLine(75, (int) (48 + raise), 75, 78);
                g.setColor(accent);
                g.fillOval(68, (int) (37 + raise), 14, 14);
                g.setColor(INK);
                g.setStroke(new BasicStroke(1.6f));
                g.drawOval(68, (int) (37 + raise), 14, 14);
            }
        }
        g.setTransform(saved);
    }

    // ==================== 10 ENEMY WALK SPRITE SHEETS (4 cols x 1 row) ====================

    private static void generateEnemySheets(File dir) throws IOException {
        enemySheet(new File(dir, "normal.png"), 72, "NORMAL");
        enemySheet(new File(dir, "fast.png"), 72, "FAST");
        enemySheet(new File(dir, "tank.png"), 80, "TANK");
        enemySheet(new File(dir, "flying.png"), 76, "FLYING");
        enemySheet(new File(dir, "shield.png"), 76, "SHIELD");
        enemySheet(new File(dir, "healer.png"), 76, "HEALER");
        enemySheet(new File(dir, "splitter.png"), 76, "SPLITTER");
        enemySheet(new File(dir, "splitter_small.png"), 56, "SPLITTER_SMALL");
        enemySheet(new File(dir, "splitter_tiny.png"), 42, "SPLITTER_TINY");
        enemySheet(new File(dir, "boss.png"), 128, "BOSS");
    }

    private static void enemySheet(File out, int size, String kind) throws IOException {
        BufferedImage sheet = new BufferedImage(size * 4, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = gfx(sheet);
        for (int frame = 0; frame < 4; frame++) {
            Graphics2D fg = (Graphics2D) g.create(frame * size, 0, size, size);
            drawEnemyWalkFrame(fg, size, kind, frame);
            fg.dispose();
        }
        g.dispose();
        ImageIO.write(sheet, "png", out);
    }

    private static void drawEnemyWalkFrame(Graphics2D g, int size, String kind, int frame) {
        double s = size / 72.0;
        double step = Math.sin(frame * Math.PI / 2.0); // 0, +1, 0, -1
        double bounce = Math.abs(step) * 4.5 * s;

        // Ground shadow
        g.setColor(new Color(10, 8, 22, 95));
        g.fillOval((int) (14 * s), (int) (58 * s), (int) (44 * s), (int) (10 * s));

        if ("FLYING".equals(kind)) {
            double wingY = step * 11 * s;
            Path2D wings = new Path2D.Double();
            wings.moveTo(36 * s, 32 * s);
            wings.lineTo(4 * s, 18 * s + wingY);
            wings.lineTo(12 * s, 38 * s + wingY * 0.5);
            wings.lineTo(36 * s, 42 * s);
            wings.lineTo(60 * s, 38 * s + wingY * 0.5);
            wings.lineTo(68 * s, 18 * s + wingY);
            wings.closePath();
            g.setPaint(new GradientPaint(0, (int) (14 * s), new Color(85, 195, 250), 0, (int) (46 * s), new Color(40, 75, 165)));
            g.fill(wings);
            g.setColor(INK);
            g.setStroke(new BasicStroke((float) (2.2 * s)));
            g.draw(wings);
            g.setColor(new Color(55, 60, 120));
            g.fillOval((int) (23 * s), (int) (22 * s - bounce * 0.5), (int) (26 * s), (int) (26 * s));
            g.setColor(INK);
            g.drawOval((int) (23 * s), (int) (22 * s - bounce * 0.5), (int) (26 * s), (int) (26 * s));
            g.setColor(new Color(130, 255, 255));
            g.fillOval((int) (28 * s), (int) (31 * s - bounce * 0.5), (int) (6 * s), (int) (5 * s));
            g.fillOval((int) (38 * s), (int) (31 * s - bounce * 0.5), (int) (6 * s), (int) (5 * s));
            return;
        }

        if ("BOSS".equals(kind)) {
            double wingY = step * 14 * s;
            // Boss crimson aura
            RadialGradientPaint aura = new RadialGradientPaint(
                    new Point2D.Float((float) (36 * s), (float) (38 * s)), (float) (34 * s),
                    new float[]{0f, 0.6f, 1f},
                    new Color[]{new Color(255, 45, 95, 130), new Color(150, 15, 75, 55), new Color(0, 0, 0, 0)});
            g.setPaint(aura);
            g.fillOval(0, 0, size, size);

            // Flapping demon wings
            Path2D wings = new Path2D.Double();
            wings.moveTo(36 * s, 28 * s);
            wings.lineTo(3 * s, 10 * s + wingY);
            wings.lineTo(8 * s, 36 * s + wingY * 0.4);
            wings.lineTo(36 * s, 42 * s);
            wings.lineTo(64 * s, 36 * s + wingY * 0.4);
            wings.lineTo(69 * s, 10 * s + wingY);
            wings.closePath();
            g.setPaint(new GradientPaint(0, (int) (10 * s), new Color(175, 25, 65), 0, (int) (46 * s), new Color(55, 12, 38)));
            g.fill(wings);
            g.setColor(INK);
            g.setStroke(new BasicStroke((float) (2.0 * s)));
            g.draw(wings);

            // Stomping armored legs
            g.setColor(new Color(35, 18, 42));
            g.fillRoundRect((int) (22 * s + step * 3 * s), (int) (50 * s - Math.max(0, step) * 4 * s), (int) (11 * s), (int) (14 * s), 6, 6);
            g.fillRoundRect((int) (39 * s - step * 3 * s), (int) (50 * s - Math.max(0, -step) * 4 * s), (int) (11 * s), (int) (14 * s), 6, 6);

            // Torso
            g.translate(0, -bounce * 0.6);
            g.setPaint(new GradientPaint((int) (16 * s), (int) (16 * s), new Color(75, 30, 70), (int) (56 * s), (int) (56 * s), new Color(28, 12, 35)));
            g.fill(new RoundRectangle2D.Double(16 * s, 18 * s, 40 * s, 40 * s, 14 * s, 14 * s));
            g.setColor(INK);
            g.draw(new RoundRectangle2D.Double(16 * s, 18 * s, 40 * s, 40 * s, 14 * s, 14 * s));

            // Horns
            g.setColor(new Color(245, 205, 110));
            g.fillPolygon(new int[]{(int) (19 * s), (int) (9 * s), (int) (15 * s), (int) (26 * s)},
                    new int[]{(int) (22 * s), (int) (5 * s), (int) (3 * s), (int) (17 * s)}, 4);
            g.fillPolygon(new int[]{(int) (53 * s), (int) (63 * s), (int) (57 * s), (int) (46 * s)},
                    new int[]{(int) (22 * s), (int) (5 * s), (int) (3 * s), (int) (17 * s)}, 4);

            // Fiery eyes & core
            g.setColor(new Color(255, 215, 70));
            g.fillOval((int) (22 * s), (int) (29 * s), (int) (10 * s), (int) (7 * s));
            g.fillOval((int) (40 * s), (int) (29 * s), (int) (10 * s), (int) (7 * s));
            g.setColor(new Color(255, 70, 120));
            g.fillOval((int) (30 * s), (int) (41 * s), (int) (12 * s), (int) (12 * s));
            return;
        }

        // Animated stepping legs for all ground enemies!
        int lLegY = (int) (52 * s - Math.max(0, step) * 5 * s);
        int rLegY = (int) (52 * s - Math.max(0, -step) * 5 * s);
        g.setColor(INK);
        g.fillRoundRect((int) (21 * s + step * 4 * s), lLegY, (int) (10 * s), (int) (12 * s), 5, 5);
        g.fillRoundRect((int) (41 * s - step * 4 * s), rLegY, (int) (10 * s), (int) (12 * s), 5, 5);

        g.translate(0, -bounce);

        Color body = switch (kind) {
            case "FAST" -> new Color(255, 175, 45);
            case "TANK" -> new Color(120, 136, 158);
            case "SHIELD" -> new Color(70, 135, 220);
            case "HEALER" -> new Color(55, 195, 130);
            case "SPLITTER", "SPLITTER_SMALL", "SPLITTER_TINY" -> new Color(175, 80, 240);
            default -> new Color(225, 72, 85);
        };

        if ("TANK".equals(kind)) {
            g.setPaint(new GradientPaint(0, (int) (12 * s), body.brighter(), 0, (int) (58 * s), body.darker()));
            g.fill(new RoundRectangle2D.Double(12 * s, 14 * s, 48 * s, 44 * s, 12 * s, 12 * s));
            g.setColor(INK);
            g.setStroke(new BasicStroke((float) (2.6 * s)));
            g.draw(new RoundRectangle2D.Double(12 * s, 14 * s, 48 * s, 44 * s, 12 * s, 12 * s));
            g.setColor(new Color(25, 25, 35));
            g.fillRoundRect((int) (20 * s), (int) (26 * s), (int) (32 * s), (int) (10 * s), 5, 5);
            g.setColor(new Color(255, 90, 60));
            g.fillOval((int) (26 * s), (int) (28 * s), (int) (6 * s), (int) (6 * s));
            g.fillOval((int) (40 * s), (int) (28 * s), (int) (6 * s), (int) (6 * s));
            return;
        }

        // Stylized anime monster body
        g.setPaint(new GradientPaint(0, (int) (14 * s), body.brighter(), 0, (int) (56 * s), body.darker()));
        g.fill(new Ellipse2D.Double(12 * s, 16 * s, 48 * s, 42 * s));
        g.setColor(INK);
        g.setStroke(new BasicStroke((float) (2.4 * s)));
        g.draw(new Ellipse2D.Double(12 * s, 16 * s, 48 * s, 42 * s));

        // Angry eyes
        g.setColor("HEALER".equals(kind) ? new Color(180, 255, 190) : new Color(255, 230, 90));
        g.fillOval((int) (22 * s), (int) (30 * s), (int) (10 * s), (int) (9 * s));
        g.fillOval((int) (40 * s), (int) (30 * s), (int) (10 * s), (int) (9 * s));
        g.setColor(INK);
        g.fillOval((int) (26 * s), (int) (33 * s), (int) (4 * s), (int) (4 * s));
        g.fillOval((int) (44 * s), (int) (33 * s), (int) (4 * s), (int) (4 * s));

        if ("SHIELD".equals(kind)) {
            int pulse = (frame % 2 == 0) ? 2 : 0;
            g.setColor(new Color(115, 225, 255, 165));
            g.setStroke(new BasicStroke((float) (2.8 * s)));
            g.drawOval((int) ((8 - pulse) * s), (int) ((12 - pulse) * s),
                    (int) ((56 + pulse * 2) * s), (int) ((50 + pulse * 2) * s));
        } else if ("HEALER".equals(kind)) {
            g.setColor(new Color(220, 255, 230));
            g.fillRect((int) (33 * s), (int) (41 * s), (int) (6 * s), (int) (12 * s));
            g.fillRect((int) (30 * s), (int) (44 * s), (int) (12 * s), (int) (6 * s));
        }
    }
}
