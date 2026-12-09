import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Generates stage2.json through stage8.json with clean orthogonal tile-center paths,
 * 10 waves each, Boss only on Wave 10, and strictly increasing total enemy HP.
 * (stage1.json is preserved untouched.)
 */
public class GenerateStages {

    public static void main(String[] args) throws IOException {
        File dir = new File(args.length > 0 ? args[0] : "src/main/resources/data");
        dir.mkdirs();

        // Stage 2: Sakura Shrine (1 road, sharp turns, fast + flying)
        writeStage(new File(dir, "stage2.json"), "Sakura Shrine", 320,
                new String[]{
                    "[[0, 288], [288, 288], [288, 96], [672, 96], [672, 480], [1056, 480], [1056, 224], [1280, 224]]"
                }, 2, 1);

        // Stage 3: Snake Valley (2 converging roads)
        writeStage(new File(dir, "stage3.json"), "Snake Valley", 400,
                new String[]{
                    "[[0, 480], [160, 480], [160, 96], [416, 96], [416, 480], [672, 480], [672, 96], [928, 96], [928, 288], [1280, 288]]",
                    "[[0, 288], [672, 288], [672, 224], [928, 224], [928, 288], [1280, 288]]"
                }, 3, 1);

        // Stage 4: Sunken Ruins (2 crossing roads)
        writeStage(new File(dir, "stage4.json"), "Sunken Ruins", 400,
                new String[]{
                    "[[0, 160], [480, 160], [480, 416], [928, 416], [928, 224], [1280, 224]]",
                    "[[0, 416], [352, 416], [352, 224], [1056, 224], [1280, 224]]"
                }, 4, 1);

        // Stage 5: Frozen Pass (2 parallel roads)
        writeStage(new File(dir, "stage5.json"), "Frozen Pass", 440,
                new String[]{
                    "[[0, 160], [416, 160], [416, 96], [992, 96], [992, 224], [1280, 224]]",
                    "[[0, 416], [416, 416], [416, 480], [992, 480], [992, 352], [1280, 352]]"
                }, 5, 2);

        // Stage 6: Sky Citadel (3 roads)
        writeStage(new File(dir, "stage6.json"), "Sky Citadel", 480,
                new String[]{
                    "[[0, 96], [480, 96], [480, 288], [1280, 288]]",
                    "[[0, 480], [480, 480], [480, 288], [1280, 288]]",
                    "[[736, 0], [736, 288], [1280, 288]]"
                }, 6, 2);

        // Stage 7: Magma Forge (3 aggressive roads)
        writeStage(new File(dir, "stage7.json"), "Magma Forge", 520,
                new String[]{
                    "[[0, 160], [352, 160], [352, 352], [864, 352], [864, 288], [1280, 288]]",
                    "[[0, 480], [544, 480], [544, 224], [1056, 224], [1056, 288], [1280, 288]]",
                    "[[672, 576], [672, 416], [1120, 416], [1120, 288], [1280, 288]]"
                }, 7, 2);

        // Stage 8: Demon Gate (3 roads, 3 bosses on wave 10)
        writeStage(new File(dir, "stage8.json"), "Demon Gate", 580,
                new String[]{
                    "[[0, 96], [544, 96], [544, 416], [992, 416], [992, 288], [1280, 288]]",
                    "[[0, 480], [288, 480], [288, 224], [1120, 224], [1120, 288], [1280, 288]]",
                    "[[800, 0], [800, 160], [1184, 160], [1184, 288], [1280, 288]]"
                }, 8, 3);

        System.out.println("Generated stage2.json through stage8.json in " + dir.getPath());
    }

    private static void writeStage(File file, String name, int startMoney, String[] paths,
                                   int tier, int bossCount) throws IOException {
        int roads = paths.length;
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"name\": \"").append(name).append("\",\n");
        sb.append("  \"startMoney\": ").append(startMoney).append(",\n");
        sb.append("  \"paths\": [\n");
        for (int i = 0; i < roads; i++) {
            sb.append("    ").append(paths[i]).append(i + 1 < roads ? "," : "").append("\n");
        }
        sb.append("  ],\n");
        sb.append("  \"waves\": [\n");

        for (int w = 1; w <= 10; w++) {
            int scale = tier * 2 + w;
            sb.append("    { \"groups\": [ ");
            int p1 = 0;
            int p2 = roads > 1 ? 1 : 0;
            int p3 = roads > 2 ? 2 : p2;

            if (w == 1) {
                sb.append(grp("NORMAL", 6 + tier * 2, 1.1, 0, p1));
            } else if (w == 2) {
                sb.append(grp("NORMAL", 6 + tier * 2, 1.0, 0, p1)).append(", ");
                sb.append(grp("FAST", 4 + tier, 0.8, 3, p2));
            } else if (w == 3) {
                sb.append(grp("NORMAL", 6 + tier * 2, 0.9, 0, p1)).append(", ");
                sb.append(grp("SHIELD", 2 + tier, 1.4, 2, p2)).append(", ");
                sb.append(grp("FLYING", 3 + tier, 1.1, 4, p3));
            } else if (w == 4) {
                sb.append(grp("TANK", 2 + tier / 2, 2.5, 0, p1)).append(", ");
                sb.append(grp("NORMAL", 6 + tier, 0.9, 2, p2)).append(", ");
                sb.append(grp("SPLITTER", 1 + tier / 3, 2.5, 4, p1));
            } else if (w == 5) {
                sb.append(grp("FAST", 7 + tier * 2, 0.6, 0, p1)).append(", ");
                sb.append(grp("HEALER", 1 + tier / 4, 2.5, 2, p2)).append(", ");
                sb.append(grp("FLYING", 4 + tier, 0.9, 3, p3));
            } else if (w == 6) {
                sb.append(grp("TANK", 3 + tier / 2, 2.2, 0, p1)).append(", ");
                sb.append(grp("SHIELD", 3 + tier, 1.2, 2, p2)).append(", ");
                sb.append(grp("SPLITTER", 2 + tier / 3, 2.4, 4, p3));
            } else if (w == 7) {
                sb.append(grp("FLYING", 6 + tier * 2, 0.7, 0, p3)).append(", ");
                sb.append(grp("FAST", 7 + tier, 0.55, 2, p1)).append(", ");
                sb.append(grp("HEALER", 2, 3.0, 2, p2));
            } else if (w == 8) {
                sb.append(grp("TANK", 4 + tier, 1.8, 0, p1)).append(", ");
                sb.append(grp("SHIELD", 4 + tier, 1.0, 2, p2)).append(", ");
                sb.append(grp("SPLITTER", 2 + tier / 2, 2.2, 4, p3));
            } else if (w == 9) {
                sb.append(grp("TANK", 5 + tier, 1.6, 0, p1)).append(", ");
                sb.append(grp("FAST", 8 + tier * 2, 0.45, 2, p2)).append(", ");
                sb.append(grp("HEALER", 2 + tier / 4, 2.8, 3, p3)).append(", ");
                sb.append(grp("SHIELD", 4 + tier, 1.0, 4, p1));
            } else {
                // Wave 10: Bosses + elite escort
                sb.append(grp("TANK", 4 + tier, 1.8, 0, p1)).append(", ");
                sb.append(grp("SHIELD", 4 + tier, 1.2, 2, p2)).append(", ");
                sb.append(grp("BOSS", bossCount, 4.5, 4, p1));
                if (roads >= 3) {
                    sb.append(", ").append(grp("FLYING", 6 + tier, 0.8, 3, p3));
                }
            }
            sb.append(" ] }").append(w < 10 ? "," : "").append("\n");
        }
        sb.append("  ]\n}\n");
        Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
    }

    private static String grp(String type, int count, double interval, double delay, int path) {
        return String.format("{ \"type\": \"%s\", \"count\": %d, \"interval\": %.2f, \"delay\": %.1f, \"path\": %d }",
                type, count, interval, delay, path);
    }
}
