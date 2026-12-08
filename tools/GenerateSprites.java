import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Random;

/**
 * Generates original cel-shaded 2D anime-chibi sprites and scenic backgrounds
 * for Anime Tower Defense. Run with:
 *   java tools/GenerateSprites.java src/main/resources/assets
 */
public class GenerateSprites {

    private static final Color OUTLINE = new Color(28, 22, 42);
    private static final Color SKIN = new Color(255, 226, 204);
    private static final Color SKIN_SHADE = new Color(240, 196, 170);
    private static final Color BLUSH = new Color(255, 130, 160, 140);

    public static void main(String[] args) throws IOException {
        File root = new File(args.length > 0 ? args[0] : "src/main/resources/assets");
        File imgDir = new File(root, "images");
        new File(imgDir, "unit").mkdirs();
        new File(imgDir, "enemy").mkdirs();
        new File(imgDir, "projectile").mkdirs();

        generateUnits(new File(imgDir, "unit"));
        generateEnemies(new File(imgDir, "enemy"));
        generateProjectile(new File(imgDir, "projectile"));
        generateBackgrounds(imgDir);

        System.out.println("All sprites and backgrounds generated in " + imgDir.getPath());
    }

    private static BufferedImage canvas(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    private static Graphics2D gfx(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    private static void save(BufferedImage img, File file) throws IOException {
        ImageIO.write(img, "png", file);
    }

    // ==================== 16 ANIME CHIBI UNITS ====================

    private static void generateUnits(File dir) throws IOException {
        // Swordsman line
        drawUnit(new File(dir, "swordsman.png"), "SWORDSMAN", 0,
                new Color(70, 130, 210), new Color(180, 60, 70), new Color(55, 45, 70), new Color(195, 210, 225));
        drawUnit(new File(dir, "knight.png"), "SWORDSMAN", 1,
                new Color(55, 115, 235), new Color(190, 205, 235), new Color(240, 195, 70), new Color(120, 200, 255));
        drawUnit(new File(dir, "paladin.png"), "SWORDSMAN", 2,
                new Color(245, 195, 60), new Color(245, 245, 255), new Color(255, 215, 90), new Color(255, 230, 120));
        drawUnit(new File(dir, "sword_saint.png"), "SWORDSMAN", 3,
                new Color(245, 75, 130), new Color(40, 28, 70), new Color(245, 240, 255), new Color(255, 110, 210));

        // Archer line
        drawUnit(new File(dir, "archer.png"), "ARCHER", 0,
                new Color(65, 165, 95), new Color(110, 80, 55), new Color(90, 58, 40), new Color(150, 225, 130));
        drawUnit(new File(dir, "ranger.png"), "ARCHER", 1,
                new Color(35, 160, 145), new Color(45, 95, 85), new Color(45, 195, 165), new Color(100, 245, 210));
        drawUnit(new File(dir, "hawkeye.png"), "ARCHER", 2,
                new Color(235, 140, 40), new Color(65, 40, 85), new Color(250, 185, 65), new Color(255, 205, 90));
        drawUnit(new File(dir, "star_archer.png"), "ARCHER", 3,
                new Color(145, 85, 255), new Color(35, 25, 80), new Color(185, 220, 255), new Color(120, 230, 255));

        // Mage line
        drawUnit(new File(dir, "mage.png"), "MAGE", 0,
                new Color(125, 80, 210), new Color(75, 55, 140), new Color(155, 95, 225), new Color(175, 130, 255));
        drawUnit(new File(dir, "sorcerer.png"), "MAGE", 1,
                new Color(220, 75, 60), new Color(90, 30, 50), new Color(255, 110, 65), new Color(255, 155, 70));
        drawUnit(new File(dir, "archmage.png"), "MAGE", 2,
                new Color(65, 165, 255), new Color(35, 65, 145), new Color(245, 245, 255), new Color(110, 225, 255));
        drawUnit(new File(dir, "void_sage.png"), "MAGE", 3,
                new Color(195, 55, 255), new Color(28, 16, 52), new Color(220, 125, 255), new Color(255, 75, 220));

        // Support line
        drawUnit(new File(dir, "support.png"), "SUPPORT", 0,
                new Color(235, 145, 175), new Color(245, 235, 245), new Color(240, 160, 190), new Color(255, 220, 130));
        drawUnit(new File(dir, "cleric.png"), "SUPPORT", 1,
                new Color(85, 190, 235), new Color(240, 248, 255), new Color(130, 215, 255), new Color(160, 245, 255));
        drawUnit(new File(dir, "oracle.png"), "SUPPORT", 2,
                new Color(245, 185, 75), new Color(115, 60, 150), new Color(255, 225, 140), new Color(255, 235, 130));
        drawUnit(new File(dir, "goddess.png"), "SUPPORT", 3,
                new Color(255, 215, 110), new Color(255, 250, 255), new Color(255, 240, 170), new Color(255, 175, 240));
    }

    private static void drawUnit(File out, String line, int tier,
                                 Color primary, Color outfit, Color hair, Color accent) throws IOException {
        BufferedImage img = canvas(96, 96);
        Graphics2D g = gfx(img);

        // Ground shadow
        g.setColor(new Color(10, 10, 25, 95));
        g.fillOval(22, 74, 52, 14);

        // Rarity aura ring under feet
        Color[] tierColors = {
            new Color(160, 175, 195, 110),
            new Color(70, 165, 255, 160),
            new Color(255, 195, 50, 200),
            new Color(235, 75, 255, 225)
        };
        if (tier >= 1) {
            RadialGradientPaint aura = new RadialGradientPaint(
                    new Point2D.Float(48, 56), 38 + tier * 3,
                    new float[]{0f, 0.65f, 1f},
                    new Color[]{
                        new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 45 + tier * 20),
                        new Color(tierColors[tier].getRed(), tierColors[tier].getGreen(), tierColors[tier].getBlue(), 25 + tier * 15),
                        new Color(0, 0, 0, 0)
                    });
            g.setPaint(aura);
            g.fillOval(6, 14, 84, 80);
        }
        g.setColor(tierColors[tier]);
        g.setStroke(new BasicStroke(tier >= 2 ? 2.6f : 1.8f));
        g.drawOval(18, 72, 60, 16);

        // Mythic / Legendary wings or halo behind character
        if (tier == 3) {
            drawWings(g, accent, primary);
        } else if (tier == 2 && ("SUPPORT".equals(line) || "SWORDSMAN".equals(line))) {
            g.setColor(new Color(255, 230, 110, 210));
            g.setStroke(new BasicStroke(3f));
            g.drawOval(30, 6, 36, 10);
        }

        // Cape / cloak back
        if (tier >= 1) {
            Path2D cape = new Path2D.Double();
            cape.moveTo(32, 50);
            cape.quadTo(20, 68, 24, 79);
            cape.lineTo(72, 79);
            cape.quadTo(76, 68, 64, 50);
            cape.closePath();
            g.setColor(primary.darker());
            g.fill(cape);
            g.setColor(OUTLINE);
            g.setStroke(new BasicStroke(2f));
            g.draw(cape);
        }

        // Chibi torso / armor / robe
        Path2D body = new Path2D.Double();
        body.moveTo(35, 52);
        body.lineTo(29, 77);
        body.quadTo(48, 82, 67, 77);
        body.lineTo(61, 52);
        body.closePath();
        g.setPaint(new GradientPaint(30, 52, outfit.brighter(), 66, 78, outfit.darker()));
        g.fill(body);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(2.2f));
        g.draw(body);

        // Chest emblem / trim
        g.setColor(primary);
        g.fillRoundRect(41, 56, 14, 15, 5, 5);
        g.setColor(accent);
        g.fillOval(45, 59, 6, 6);

        // Shoulder pads for higher tiers
        if (tier >= 1) {
            g.setColor(primary);
            g.fillOval(27, 50, 14, 11);
            g.fillOval(55, 50, 14, 11);
            g.setColor(OUTLINE);
            g.setStroke(new BasicStroke(1.8f));
            g.drawOval(27, 50, 14, 11);
            g.drawOval(55, 50, 14, 11);
        }

        // Back hair
        g.setColor(hair.darker());
        g.fillRoundRect(25, 22, 46, 36, 20, 20);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(2.2f));
        g.drawRoundRect(25, 22, 46, 36, 20, 20);

        // Chibi head
        g.setPaint(new GradientPaint(32, 22, SKIN, 64, 52, SKIN_SHADE));
        g.fillOval(28, 20, 40, 36);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(2.2f));
        g.drawOval(28, 20, 40, 36);

        // Anime eyes
        Color eyeColor = primary.brighter();
        drawAnimeEye(g, 36, 35, eyeColor);
        drawAnimeEye(g, 52, 35, eyeColor);

        // Blush & smile
        g.setColor(BLUSH);
        g.fillOval(32, 43, 6, 3);
        g.fillOval(58, 43, 6, 3);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1.6f));
        g.draw(new Arc2D.Double(44, 44, 8, 5, 200, 140, Arc2D.OPEN));

        // Front anime bangs
        Path2D bangs = new Path2D.Double();
        bangs.moveTo(26, 33);
        bangs.quadTo(27, 15, 48, 15);
        bangs.quadTo(69, 15, 70, 33);
        bangs.lineTo(63, 27);
        bangs.lineTo(58, 34);
        bangs.lineTo(51, 25);
        bangs.lineTo(45, 34);
        bangs.lineTo(39, 25);
        bangs.lineTo(33, 33);
        bangs.closePath();
        g.setPaint(new GradientPaint(28, 15, hair.brighter(), 68, 34, hair));
        g.fill(bangs);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(2f));
        g.draw(bangs);

        // Hair highlight
        g.setColor(new Color(255, 255, 255, 110));
        g.fillArc(34, 18, 28, 10, 20, 140);

        // Headgear by line/tier
        if ("MAGE".equals(line)) {
            drawWizardHat(g, primary, accent, tier);
        } else if (tier >= 2) {
            drawCrown(g, tier == 3 ? accent : new Color(255, 215, 70));
        } else if ("ARCHER".equals(line)) {
            // Feather cap accent
            g.setColor(accent);
            Path2D feather = new Path2D.Double();
            feather.moveTo(62, 20);
            feather.quadTo(78, 8, 72, 24);
            feather.closePath();
            g.fill(feather);
            g.setColor(OUTLINE);
            g.draw(feather);
        }

        // Weapon by line
        switch (line) {
            case "SWORDSMAN" -> drawSword(g, accent, primary, tier);
            case "ARCHER" -> drawBow(g, accent, primary, tier);
            case "MAGE" -> drawStaff(g, accent, primary, tier);
            case "SUPPORT" -> drawSupportOrb(g, accent, primary, tier);
        }

        // Mythic sparkle stars
        if (tier == 3) {
            drawSparkle(g, 16, 22, 6, accent);
            drawSparkle(g, 80, 18, 7, Color.WHITE);
            drawSparkle(g, 78, 66, 5, accent);
        }

        g.dispose();
        save(img, out);
    }

    private static void drawAnimeEye(Graphics2D g, int x, int y, Color iris) {
        g.setColor(Color.WHITE);
        g.fillOval(x, y, 8, 9);
        g.setColor(iris.darker());
        g.fillOval(x + 1, y + 1, 6, 7);
        g.setColor(iris.brighter());
        g.fillOval(x + 2, y + 4, 4, 4);
        g.setColor(OUTLINE);
        g.fillOval(x + 2, y + 2, 4, 4);
        g.setColor(Color.WHITE);
        g.fillOval(x + 2, y + 1, 2, 2);
        g.fillOval(x + 5, y + 5, 1, 1);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1.6f));
        g.drawArc(x - 1, y - 1, 10, 6, 15, 150);
    }

    private static void drawWings(Graphics2D g, Color accent, Color primary) {
        for (int side : new int[]{-1, 1}) {
            Path2D wing = new Path2D.Double();
            int cx = 48;
            wing.moveTo(cx + side * 12, 48);
            wing.quadTo(cx + side * 42, 26, cx + side * 44, 46);
            wing.quadTo(cx + side * 36, 62, cx + side * 14, 62);
            wing.closePath();
            g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 195));
            g.fill(wing);
            g.setColor(primary.brighter());
            g.setStroke(new BasicStroke(1.8f));
            g.draw(wing);
        }
    }

    private static void drawWizardHat(Graphics2D g, Color primary, Color accent, int tier) {
        // Brim
        g.setColor(primary.darker());
        g.fillOval(20, 14, 56, 14);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(2f));
        g.drawOval(20, 14, 56, 14);
        // Cone
        Path2D cone = new Path2D.Double();
        cone.moveTo(30, 19);
        cone.lineTo(50, 2);
        cone.lineTo(66, 19);
        cone.closePath();
        g.setColor(primary);
        g.fill(cone);
        g.setColor(OUTLINE);
        g.draw(cone);
        // Hat band
        g.setColor(accent);
        g.fillRect(35, 15, 26, 4);
        if (tier >= 2) {
            drawSparkle(g, 48, 12, 5, Color.WHITE);
        }
    }

    private static void drawCrown(Graphics2D g, Color gold) {
        Polygon crown = new Polygon(
                new int[]{36, 38, 43, 48, 53, 58, 60},
                new int[]{19, 10, 15, 8, 15, 10, 19}, 7);
        g.setColor(gold);
        g.fillPolygon(crown);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1.6f));
        g.drawPolygon(crown);
    }

    private static void drawSword(Graphics2D g, Color blade, Color hilt, int tier) {
        // Blade angled diagonally right
        Polygon p = new Polygon(
                new int[]{68, 86, 89, 73},
                new int[]{64, 30, 24, 68}, 4);
        g.setPaint(new GradientPaint(68, 64, blade, 89, 24, Color.WHITE));
        g.fillPolygon(p);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1.8f));
        g.drawPolygon(p);
        // Crossguard
        g.setColor(hilt);
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(63, 61, 77, 69);
        if (tier >= 2) {
            g.setColor(new Color(blade.getRed(), blade.getGreen(), blade.getBlue(), 130));
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(72, 62, 86, 28);
        }
    }

    private static void drawBow(Graphics2D g, Color accent, Color primary, int tier) {
        g.setColor(tier >= 2 ? accent : new Color(150, 95, 45));
        g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(60, 34, 24, 42, -75, 150);
        // Bowstring
        g.setColor(new Color(240, 245, 255, 210));
        g.setStroke(new BasicStroke(1.4f));
        g.drawLine(75, 36, 75, 74);
        // Glowing arrow nocked
        g.setColor(accent);
        g.setStroke(new BasicStroke(2.2f));
        g.drawLine(66, 55, 90, 55);
        Polygon tip = new Polygon(new int[]{87, 94, 87}, new int[]{51, 55, 59}, 3);
        g.fillPolygon(tip);
    }

    private static void drawStaff(Graphics2D g, Color orb, Color primary, int tier) {
        g.setColor(new Color(120, 80, 50));
        g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(74, 34, 78, 80);
        // Orb glow
        RadialGradientPaint glow = new RadialGradientPaint(
                new Point2D.Float(74, 30), 14,
                new float[]{0f, 0.5f, 1f},
                new Color[]{Color.WHITE, orb, new Color(orb.getRed(), orb.getGreen(), orb.getBlue(), 0)});
        g.setPaint(glow);
        g.fillOval(60, 16, 28, 28);
        g.setColor(orb);
        g.fillOval(67, 23, 14, 14);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1.6f));
        g.drawOval(67, 23, 14, 14);
        if (tier >= 2) {
            g.setColor(primary.brighter());
            g.drawOval(64, 20, 20, 20);
        }
    }

    private static void drawSupportOrb(Graphics2D g, Color accent, Color primary, int tier) {
        // Floating magic lantern / chalice
        RadialGradientPaint glow = new RadialGradientPaint(
                new Point2D.Float(76, 46), 16,
                new float[]{0f, 0.55f, 1f},
                new Color[]{Color.WHITE, accent, new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 0)});
        g.setPaint(glow);
        g.fillOval(60, 30, 32, 32);
        g.setColor(primary);
        g.fillOval(69, 39, 14, 14);
        g.setColor(Color.WHITE);
        g.fillOval(72, 42, 6, 6);
        drawSparkle(g, 76, 46, 8 + tier, accent);
    }

    private static void drawSparkle(Graphics2D g, int cx, int cy, int r, Color c) {
        g.setColor(c);
        Polygon star = new Polygon(
                new int[]{cx, cx + r / 3, cx + r, cx + r / 3, cx, cx - r / 3, cx - r, cx - r / 3},
                new int[]{cy - r, cy - r / 3, cy, cy + r / 3, cy + r, cy + r / 3, cy, cy - r / 3}, 8);
        g.fillPolygon(star);
    }

    // ==================== 10 ENEMIES ====================

    private static void generateEnemies(File dir) throws IOException {
        // Normal: Crimson Goblin Slime
        drawSlimeMonster(new File(dir, "normal.png"), 72, new Color(225, 75, 85), new Color(150, 35, 50),
                new Color(255, 225, 90), false, false, false);
        // Fast: Electric Wolf / Imp
        drawFastMonster(new File(dir, "fast.png"));
        // Tank: Iron Golem
        drawTankMonster(new File(dir, "tank.png"));
        // Flying: Shadow Bat / Wyvern
        drawFlyingMonster(new File(dir, "flying.png"));
        // Shield: Aegis Sentinel
        drawShieldMonster(new File(dir, "shield.png"));
        // Healer: Emerald Shaman
        drawHealerMonster(new File(dir, "healer.png"));
        // Splitter: Purple Hydra Slime (3 sizes)
        drawSlimeMonster(new File(dir, "splitter.png"), 76, new Color(170, 75, 235), new Color(95, 30, 155),
                new Color(120, 255, 210), true, false, false);
        drawSlimeMonster(new File(dir, "splitter_small.png"), 56, new Color(185, 95, 245), new Color(110, 40, 175),
                new Color(140, 255, 220), true, false, false);
        drawSlimeMonster(new File(dir, "splitter_tiny.png"), 42, new Color(205, 125, 255), new Color(130, 60, 195),
                new Color(165, 255, 230), false, false, false);
        // Boss: Demon Overlord
        drawBossMonster(new File(dir, "boss.png"));
    }

    private static void drawSlimeMonster(File out, int size, Color body, Color dark, Color eye,
                                         boolean horns, boolean crown, boolean shield) throws IOException {
        BufferedImage img = canvas(size, size);
        Graphics2D g = gfx(img);
        double s = size / 72.0;

        g.setColor(new Color(10, 10, 20, 95));
        g.fillOval((int) (12 * s), (int) (54 * s), (int) (48 * s), (int) (12 * s));

        if (horns) {
            g.setColor(new Color(240, 220, 255));
            Polygon h1 = new Polygon(new int[]{(int) (18 * s), (int) (12 * s), (int) (26 * s)},
                    new int[]{(int) (28 * s), (int) (10 * s), (int) (22 * s)}, 3);
            Polygon h2 = new Polygon(new int[]{(int) (54 * s), (int) (60 * s), (int) (46 * s)},
                    new int[]{(int) (28 * s), (int) (10 * s), (int) (22 * s)}, 3);
            g.fillPolygon(h1);
            g.fillPolygon(h2);
            g.setColor(OUTLINE);
            g.setStroke(new BasicStroke((float) (1.8 * s)));
            g.drawPolygon(h1);
            g.drawPolygon(h2);
        }

        g.setPaint(new GradientPaint(0, (int) (16 * s), body.brighter(), 0, (int) (62 * s), dark));
        g.fill(new Ellipse2D.Double(10 * s, 18 * s, 52 * s, 44 * s));
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke((float) (2.4 * s)));
        g.draw(new Ellipse2D.Double(10 * s, 18 * s, 52 * s, 44 * s));

        // Highlight
        g.setColor(new Color(255, 255, 255, 90));
        g.fillOval((int) (18 * s), (int) (24 * s), (int) (16 * s), (int) (9 * s));

        // Angry anime monster eyes
        g.setColor(eye);
        g.fillOval((int) (21 * s), (int) (34 * s), (int) (11 * s), (int) (10 * s));
        g.fillOval((int) (40 * s), (int) (34 * s), (int) (11 * s), (int) (10 * s));
        g.setColor(OUTLINE);
        g.fillOval((int) (25 * s), (int) (37 * s), (int) (4 * s), (int) (5 * s));
        g.fillOval((int) (44 * s), (int) (37 * s), (int) (4 * s), (int) (5 * s));
        g.setStroke(new BasicStroke((float) (2.2 * s)));
        g.drawLine((int) (20 * s), (int) (32 * s), (int) (33 * s), (int) (36 * s));
        g.drawLine((int) (52 * s), (int) (32 * s), (int) (39 * s), (int) (36 * s));

        // Fanged grin
        g.setColor(OUTLINE);
        g.fillArc((int) (26 * s), (int) (45 * s), (int) (20 * s), (int) (10 * s), 180, 180);
        g.setColor(Color.WHITE);
        g.fillPolygon(new int[]{(int) (29 * s), (int) (32 * s), (int) (34 * s)},
                new int[]{(int) (50 * s), (int) (55 * s), (int) (50 * s)}, 3);
        g.fillPolygon(new int[]{(int) (38 * s), (int) (40 * s), (int) (43 * s)},
                new int[]{(int) (50 * s), (int) (55 * s), (int) (50 * s)}, 3);

        g.dispose();
        save(img, out);
    }

    private static void drawFastMonster(File out) throws IOException {
        BufferedImage img = canvas(72, 72);
        Graphics2D g = gfx(img);
        g.setColor(new Color(10, 10, 20, 85));
        g.fillOval(12, 54, 48, 11);

        // Speed streaks
        g.setColor(new Color(255, 220, 70, 170));
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(4, 28, 18, 28);
        g.drawLine(2, 38, 15, 38);
        g.drawLine(6, 48, 19, 48);

        // Sleek amber fox/imp silhouette
        Path2D body = new Path2D.Double();
        body.moveTo(16, 48);
        body.lineTo(24, 20);
        body.lineTo(36, 26);
        body.lineTo(54, 16);
        body.lineTo(58, 36);
        body.lineTo(62, 48);
        body.quadTo(38, 60, 16, 48);
        body.closePath();
        g.setPaint(new GradientPaint(16, 18, new Color(255, 195, 55), 60, 56, new Color(235, 95, 35)));
        g.fill(body);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(2.2f));
        g.draw(body);

        // Sharp glowing eyes
        g.setColor(new Color(255, 255, 180));
        g.fillPolygon(new int[]{34, 44, 41}, new int[]{34, 37, 42}, 3);
        g.fillPolygon(new int[]{55, 47, 50}, new int[]{34, 37, 42}, 3);

        g.dispose();
        save(img, out);
    }

    private static void drawTankMonster(File out) throws IOException {
        BufferedImage img = canvas(80, 80);
        Graphics2D g = gfx(img);
        g.setColor(new Color(10, 10, 20, 115));
        g.fillOval(10, 62, 60, 14);

        // Heavy armored golem body
        g.setPaint(new GradientPaint(12, 12, new Color(130, 145, 165), 68, 66, new Color(60, 70, 90)));
        g.fill(new RoundRectangle2D.Double(12, 16, 56, 50, 16, 16));
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(3f));
        g.draw(new RoundRectangle2D.Double(12, 16, 56, 50, 16, 16));

        // Shoulder armor plates
        g.setColor(new Color(95, 110, 130));
        g.fillRoundRect(6, 22, 16, 24, 8, 8);
        g.fillRoundRect(58, 22, 16, 24, 8, 8);
        g.setColor(OUTLINE);
        g.drawRoundRect(6, 22, 16, 24, 8, 8);
        g.drawRoundRect(58, 22, 16, 24, 8, 8);

        // Glowing visor slit
        g.setColor(new Color(25, 25, 35));
        g.fillRoundRect(22, 30, 36, 12, 6, 6);
        g.setColor(new Color(255, 90, 60));
        g.fillOval(28, 33, 8, 6);
        g.fillOval(44, 33, 8, 6);

        // Chest iron cross rivets
        g.setColor(new Color(210, 175, 90));
        g.fillRect(36, 46, 8, 16);
        g.fillRect(28, 51, 24, 6);

        g.dispose();
        save(img, out);
    }

    private static void drawFlyingMonster(File out) throws IOException {
        BufferedImage img = canvas(76, 76);
        Graphics2D g = gfx(img);
        // Small ground shadow far below
        g.setColor(new Color(10, 10, 25, 65));
        g.fillOval(24, 62, 28, 7);

        // Bat / Wyvern wings
        Path2D wings = new Path2D.Double();
        wings.moveTo(38, 30);
        wings.lineTo(4, 14);
        wings.lineTo(10, 36);
        wings.lineTo(22, 34);
        wings.lineTo(38, 42);
        wings.lineTo(54, 34);
        wings.lineTo(66, 36);
        wings.lineTo(72, 14);
        wings.closePath();
        g.setPaint(new GradientPaint(0, 14, new Color(85, 190, 245), 0, 46, new Color(40, 75, 165)));
        g.fill(wings);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(2.2f));
        g.draw(wings);

        // Core body
        g.setColor(new Color(55, 60, 120));
        g.fillOval(25, 22, 26, 26);
        g.setColor(OUTLINE);
        g.drawOval(25, 22, 26, 26);

        // Glowing cyan eyes
        g.setColor(new Color(130, 255, 255));
        g.fillOval(30, 31, 6, 5);
        g.fillOval(40, 31, 6, 5);

        g.dispose();
        save(img, out);
    }

    private static void drawShieldMonster(File out) throws IOException {
        BufferedImage img = canvas(76, 76);
        Graphics2D g = gfx(img);
        g.setColor(new Color(10, 10, 20, 100));
        g.fillOval(14, 58, 48, 12);

        // Body
        g.setPaint(new GradientPaint(16, 16, new Color(75, 130, 210), 60, 62, new Color(35, 60, 125)));
        g.fillOval(16, 18, 44, 44);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(2.4f));
        g.drawOval(16, 18, 44, 44);

        // Glowing barrier hex/shield in front
        Polygon shield = new Polygon(
                new int[]{38, 56, 52, 38, 24, 20},
                new int[]{14, 22, 48, 60, 48, 22}, 6);
        g.setColor(new Color(110, 220, 255, 175));
        g.fillPolygon(shield);
        g.setColor(new Color(210, 250, 255));
        g.setStroke(new BasicStroke(2.6f));
        g.drawPolygon(shield);

        // Eyes peeking above shield emblem
        g.setColor(Color.WHITE);
        g.fillOval(28, 30, 7, 6);
        g.fillOval(41, 30, 7, 6);

        g.dispose();
        save(img, out);
    }

    private static void drawHealerMonster(File out) throws IOException {
        BufferedImage img = canvas(76, 76);
        Graphics2D g = gfx(img);
        g.setColor(new Color(10, 10, 20, 95));
        g.fillOval(16, 58, 44, 11);

        // Emerald healing aura
        RadialGradientPaint aura = new RadialGradientPaint(
                new Point2D.Float(38, 38), 34,
                new float[]{0f, 0.7f, 1f},
                new Color[]{new Color(90, 255, 160, 100), new Color(40, 200, 120, 40), new Color(0, 0, 0, 0)});
        g.setPaint(aura);
        g.fillOval(4, 4, 68, 68);

        // Hooded shaman body
        Path2D robe = new Path2D.Double();
        robe.moveTo(38, 12);
        robe.lineTo(18, 60);
        robe.quadTo(38, 66, 58, 60);
        robe.closePath();
        g.setPaint(new GradientPaint(18, 14, new Color(60, 195, 130), 58, 62, new Color(25, 105, 75)));
        g.fill(robe);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(2.2f));
        g.draw(robe);

        // Glowing green cross emblem
        g.setColor(new Color(210, 255, 225));
        g.fillRect(34, 38, 8, 18);
        g.fillRect(29, 43, 18, 8);

        // Glowing eyes in hood
        g.setColor(new Color(170, 255, 180));
        g.fillOval(30, 27, 5, 5);
        g.fillOval(41, 27, 5, 5);

        g.dispose();
        save(img, out);
    }

    private static void drawBossMonster(File out) throws IOException {
        BufferedImage img = canvas(128, 128);
        Graphics2D g = gfx(img);

        // Ominous crimson aura
        RadialGradientPaint aura = new RadialGradientPaint(
                new Point2D.Float(64, 68), 60,
                new float[]{0f, 0.6f, 1f},
                new Color[]{new Color(255, 45, 95, 135), new Color(150, 15, 75, 65), new Color(0, 0, 0, 0)});
        g.setPaint(aura);
        g.fillOval(4, 8, 120, 120);

        // Shadow
        g.setColor(new Color(10, 5, 20, 135));
        g.fillOval(20, 98, 88, 22);

        // Demon wings
        Path2D wings = new Path2D.Double();
        wings.moveTo(64, 48);
        wings.lineTo(6, 18);
        wings.lineTo(14, 64);
        wings.lineTo(36, 58);
        wings.lineTo(64, 72);
        wings.lineTo(92, 58);
        wings.lineTo(114, 64);
        wings.lineTo(122, 18);
        wings.closePath();
        g.setPaint(new GradientPaint(0, 18, new Color(165, 25, 65), 0, 75, new Color(55, 12, 38)));
        g.fill(wings);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(3f));
        g.draw(wings);

        // Armored demon overlord torso
        g.setPaint(new GradientPaint(30, 26, new Color(70, 28, 65), 98, 102, new Color(28, 12, 35)));
        g.fill(new RoundRectangle2D.Double(28, 30, 72, 74, 24, 24));
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(3.2f));
        g.draw(new RoundRectangle2D.Double(28, 30, 72, 74, 24, 24));

        // Giant curved demon horns
        g.setColor(new Color(245, 205, 110));
        Polygon lh = new Polygon(new int[]{34, 18, 26, 46}, new int[]{38, 10, 6, 30}, 4);
        Polygon rh = new Polygon(new int[]{94, 110, 102, 82}, new int[]{38, 10, 6, 30}, 4);
        g.fillPolygon(lh);
        g.fillPolygon(rh);
        g.setColor(OUTLINE);
        g.drawPolygon(lh);
        g.drawPolygon(rh);

        // Crown gem
        g.setColor(new Color(255, 60, 110));
        g.fillPolygon(new int[]{64, 72, 64, 56}, new int[]{24, 34, 44, 34}, 4);

        // Fiery eyes
        g.setColor(new Color(255, 215, 70));
        g.fillPolygon(new int[]{38, 56, 52}, new int[]{50, 56, 62}, 3);
        g.fillPolygon(new int[]{90, 72, 76}, new int[]{50, 56, 62}, 3);

        // Glowing core chest rune
        g.setColor(new Color(255, 75, 125));
        g.fillOval(52, 72, 24, 24);
        g.setColor(new Color(255, 225, 160));
        g.fillOval(58, 78, 12, 12);

        g.dispose();
        save(img, out);
    }

    // ==================== PROJECTILE ====================

    private static void generateProjectile(File dir) throws IOException {
        BufferedImage img = canvas(32, 32);
        Graphics2D g = gfx(img);
        RadialGradientPaint glow = new RadialGradientPaint(
                new Point2D.Float(18, 16), 13,
                new float[]{0f, 0.5f, 1f},
                new Color[]{Color.WHITE, new Color(110, 230, 255, 200), new Color(110, 230, 255, 0)});
        g.setPaint(glow);
        g.fillOval(5, 3, 26, 26);

        g.setColor(new Color(255, 240, 175));
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(4, 16, 24, 16);
        Polygon tip = new Polygon(new int[]{20, 30, 20}, new int[]{10, 16, 22}, 3);
        g.setColor(new Color(140, 245, 255));
        g.fillPolygon(tip);
        g.setColor(OUTLINE);
        g.setStroke(new BasicStroke(1.4f));
        g.drawPolygon(tip);

        g.dispose();
        save(img, new File(dir, "arrow.png"));
    }

    // ==================== BACKGROUNDS ====================

    private static void generateBackgrounds(File imgDir) throws IOException {
        generateMenuBackground(new File(imgDir, "menu_background.png"));
        generateStageBackground(new File(imgDir, "stage_forest.png"), 1);
        generateStageBackground(new File(imgDir, "stage_valley.png"), 2);
        generateStageBackground(new File(imgDir, "stage_demon.png"), 3);
    }

    private static void generateMenuBackground(File out) throws IOException {
        BufferedImage img = canvas(1280, 720);
        Graphics2D g = gfx(img);

        // Deep twilight anime sky gradient
        g.setPaint(new GradientPaint(0, 0, new Color(14, 14, 42), 0, 720, new Color(42, 26, 78)));
        g.fillRect(0, 0, 1280, 720);

        // Glowing horizon aurora
        RadialGradientPaint aurora = new RadialGradientPaint(
                new Point2D.Float(640, 520), 620,
                new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(120, 75, 210, 110), new Color(65, 95, 195, 45), new Color(0, 0, 0, 0)});
        g.setPaint(aurora);
        g.fillRect(0, 0, 1280, 720);

        // Crescent moon
        RadialGradientPaint moonGlow = new RadialGradientPaint(
                new Point2D.Float(1020, 140), 150,
                new float[]{0f, 0.4f, 1f},
                new Color[]{new Color(255, 245, 200, 130), new Color(180, 200, 255, 40), new Color(0, 0, 0, 0)});
        g.setPaint(moonGlow);
        g.fillOval(870, -10, 300, 300);
        g.setColor(new Color(255, 248, 220));
        g.fillOval(970, 90, 96, 96);
        g.setColor(new Color(24, 22, 60));
        g.fillOval(994, 82, 86, 86);

        // Stars
        Random rng = new Random(42);
        for (int i = 0; i < 140; i++) {
            int sx = rng.nextInt(1280);
            int sy = rng.nextInt(460);
            int r = 1 + rng.nextInt(3);
            g.setColor(new Color(255, 250, 235, 120 + rng.nextInt(135)));
            g.fillOval(sx, sy, r, r);
        }

        // Distant mountain silhouettes
        Path2D mt = new Path2D.Double();
        mt.moveTo(0, 720);
        mt.lineTo(0, 520);
        mt.lineTo(180, 430);
        mt.lineTo(360, 500);
        mt.lineTo(540, 410);
        mt.lineTo(760, 495);
        mt.lineTo(960, 400);
        mt.lineTo(1140, 480);
        mt.lineTo(1280, 430);
        mt.lineTo(1280, 720);
        mt.closePath();
        g.setColor(new Color(24, 18, 52, 220));
        g.fill(mt);

        // Fantasy castle silhouette on right ridge
        g.setColor(new Color(18, 12, 42));
        g.fillRect(920, 340, 16, 75);
        g.fillPolygon(new int[]{914, 928, 942}, new int[]{340, 305, 340}, 3);
        g.fillRect(945, 320, 26, 95);
        g.fillPolygon(new int[]{940, 958, 976}, new int[]{320, 275, 320}, 3);
        g.fillRect(980, 345, 18, 70);
        g.fillPolygon(new int[]{975, 989, 1003}, new int[]{345, 312, 345}, 3);
        // Warm castle windows
        g.setColor(new Color(255, 220, 120, 200));
        g.fillRect(955, 340, 6, 10);
        g.fillRect(955, 360, 6, 10);
        g.fillRect(926, 360, 5, 8);

        // Floating sakura petals
        for (int i = 0; i < 40; i++) {
            int px = rng.nextInt(1280);
            int py = rng.nextInt(720);
            g.setColor(new Color(255, 175, 210, 110 + rng.nextInt(100)));
            g.fillOval(px, py, 9, 5);
        }

        g.dispose();
        save(img, out);
    }

    private static void generateStageBackground(File out, int stageNum) throws IOException {
        BufferedImage img = canvas(1280, 576);
        Graphics2D g = gfx(img);

        Color top, bot, tileTint, decor1, decor2;
        if (stageNum == 1) {
            top = new Color(46, 108, 66);
            bot = new Color(34, 84, 52);
            tileTint = new Color(255, 255, 255, 10);
            decor1 = new Color(72, 148, 86, 110);
            decor2 = new Color(255, 235, 130, 140);
        } else if (stageNum == 2) {
            top = new Color(138, 92, 54);
            bot = new Color(96, 60, 38);
            tileTint = new Color(255, 220, 170, 10);
            decor1 = new Color(175, 122, 72, 110);
            decor2 = new Color(235, 170, 95, 110);
        } else {
            top = new Color(46, 24, 48);
            bot = new Color(26, 14, 30);
            tileTint = new Color(255, 80, 120, 10);
            decor1 = new Color(220, 55, 65, 75);
            decor2 = new Color(255, 135, 65, 110);
        }

        g.setPaint(new GradientPaint(0, 0, top, 0, 576, bot));
        g.fillRect(0, 0, 1280, 576);

        // Subtle checkerboard tile shading (20 x 9 tiles of 64px)
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 20; c++) {
                if ((r + c) % 2 == 0) {
                    g.setColor(tileTint);
                    g.fillRect(c * 64, r * 64, 64, 64);
                }
            }
        }

        // Decorative environmental details
        Random rng = new Random(stageNum * 1009L);
        for (int i = 0; i < 160; i++) {
            int x = rng.nextInt(1280);
            int y = rng.nextInt(576);
            g.setColor(i % 5 == 0 ? decor2 : decor1);
            if (stageNum == 3) {
                // Glowing lava embers / obsidian cracks
                g.fillOval(x, y, 4 + rng.nextInt(5), 4 + rng.nextInt(5));
            } else {
                g.fillOval(x, y, 5 + rng.nextInt(7), 4 + rng.nextInt(5));
            }
        }

        g.dispose();
        save(img, out);
    }
}
