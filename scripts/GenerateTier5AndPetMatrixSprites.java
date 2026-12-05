import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generates all 91 new pixel-art horizontal PNG sprite strips for Tier 5 progression
 * and the 30-species Elemental Pet Matrix inside composeApp/src/commonMain/composeResources/drawable/.
 *
 * Run: java scripts/GenerateTier5AndPetMatrixSprites.java
 */
public class GenerateTier5AndPetMatrixSprites {

    private static final int OUTLINE = 0xFF12171D;

    static final class Canvas {
        final int width;
        final int height;
        final int[] pixels;

        Canvas(int width, int height) {
            this.width = width;
            this.height = height;
            this.pixels = new int[width * height];
        }

        void put(int x, int y, int argb) {
            if (x >= 0 && x < width && y >= 0 && y < height && ((argb >>> 24) & 0xFF) > 0) {
                pixels[y * width + x] = argb;
            }
        }

        int get(int x, int y) {
            if (x >= 0 && x < width && y >= 0 && y < height) {
                return pixels[y * width + x];
            }
            return 0;
        }

        void clear(int x, int y) {
            if (x >= 0 && x < width && y >= 0 && y < height) {
                pixels[y * width + x] = 0;
            }
        }

        void rect(int x, int y, int w, int h, int argb) {
            for (int py = y; py < y + h; py++) {
                for (int px = x; px < x + w; px++) {
                    if (((argb >>> 24) & 0xFF) == 0) clear(px, py);
                    else put(px, py, argb);
                }
            }
        }

        void oval(double cx, double cy, double rx, double ry, int argb) {
            if (rx <= 0 || ry <= 0) return;
            int x0 = (int) Math.floor(cx - rx - 1);
            int x1 = (int) Math.ceil(cx + rx + 1);
            int y0 = (int) Math.floor(cy - ry - 1);
            int y1 = (int) Math.ceil(cy + ry + 1);
            for (int py = y0; py <= y1; py++) {
                for (int px = x0; px <= x1; px++) {
                    double nx = (px - cx) / rx;
                    double ny = (py - cy) / ry;
                    if (nx * nx + ny * ny <= 1.0) {
                        if (((argb >>> 24) & 0xFF) == 0) clear(px, py);
                        else put(px, py, argb);
                    }
                }
            }
        }

        Canvas withOutline() {
            Canvas out = new Canvas(width, height);
            System.arraycopy(pixels, 0, out.pixels, 0, pixels.length);
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (((get(x, y) >>> 24) & 0xFF) == 0) {
                        for (int[] d : dirs) {
                            int nx = x + d[0];
                            int ny = y + d[1];
                            if (((get(nx, ny) >>> 24) & 0xFF) > 0) {
                                out.put(x, y, OUTLINE);
                                break;
                            }
                        }
                    }
                }
            }
            return out;
        }

        void blit(Canvas src, int dstX, int dstY) {
            for (int y = 0; y < src.height; y++) {
                for (int x = 0; x < src.width; x++) {
                    int c = src.get(x, y);
                    if (((c >>> 24) & 0xFF) > 0) {
                        put(dstX + x, dstY + y, c);
                    }
                }
            }
        }

        BufferedImage toBufferedImage() {
            BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            img.setRGB(0, 0, width, height, pixels, 0, width);
            return img;
        }
    }

    private static int hex(String s) {
        String clean = s.startsWith("#") ? s.substring(1) : s;
        return 0xFF000000 | Integer.parseInt(clean, 16);
    }

    private static int shade(int argb, double factor) {
        int a = (argb >>> 24) & 0xFF;
        if (a == 0) return 0;
        int r = Math.max(0, Math.min(255, (int) Math.round(((argb >>> 16) & 0xFF) * factor)));
        int g = Math.max(0, Math.min(255, (int) Math.round(((argb >>> 8) & 0xFF) * factor)));
        int b = Math.max(0, Math.min(255, (int) Math.round((argb & 0xFF) * factor)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    enum BodyArchetype {
        QUADRUPED,
        AVIAN,
        DRAKE,
        TORTOISE,
        COLOSSUS,
        SERAPH
    }

    record PetSpec(
        String key,
        BodyArchetype archetype,
        int primary,
        int secondary,
        int accent,
        int belly,
        boolean winged,
        boolean horned
    ) {}

    private static Canvas buildPetEggStrip(PetSpec spec) {
        Canvas strip = new Canvas(128, 32);
        int base = shade(spec.primary, 1.05);
        int dark = shade(spec.primary, 0.72);
        int spot = spec.secondary;
        int glint = spec.accent;
        for (int f = 0; f < 4; f++) {
            Canvas c = new Canvas(32, 32);
            int bob = (f == 1) ? -1 : (f == 3 ? 1 : 0);
            int sway = (f == 2) ? 1 : 0;
            c.oval(16 + sway, 19 + bob, 7.5, 9.2, base);
            c.oval(17 + sway, 21 + bob, 6.2, 6.5, dark);
            c.oval(14 + sway, 16 + bob, 4.2, 5.2, base);
            c.rect(12 + sway, 16 + bob, 3, 3, spot);
            c.rect(17 + sway, 19 + bob, 3, 3, spot);
            c.rect(13 + sway, 22 + bob, 2, 2, glint);
            if (f % 2 == 1) {
                c.put(12 + sway, 13 + bob, 0xFFFFFFFF);
                c.put(22, 11, glint);
            }
            strip.blit(c.withOutline(), f * 32, 0);
        }
        return strip;
    }

    private static Canvas buildPetStageStrip(PetSpec spec, String stage) {
        Canvas strip = new Canvas(128, 32);
        double scale = switch (stage) {
            case "adolescent" -> 0.78;
            case "teen" -> 0.90;
            default -> 1.04;
        };
        int primary = spec.primary;
        int dark = shade(primary, 0.68);
        int light = shade(primary, 1.20);
        int eye = 0xFFFFF3C4;
        int pupil = 0xFF14181F;

        for (int f = 0; f < 4; f++) {
            Canvas c = new Canvas(32, 32);
            int bob = (f == 1 || f == 3) ? -1 : 0;
            int wingDy = (f == 1) ? -2 : (f == 2 ? 1 : 0);
            int legStep = (f == 1) ? 1 : (f == 3 ? -1 : 0);

            switch (spec.archetype) {
                case QUADRUPED -> {
                    int bx = 15, by = 19 + bob;
                    c.oval(bx, by, 6.2 * scale, 4.4 * scale, primary);
                    c.oval(bx + 1, by + 1, 4.8 * scale, 3.0 * scale, spec.belly);
                    // Legs
                    c.rect(bx - 4, by + 3 + legStep, 2, 4, dark);
                    c.rect(bx + 2, by + 3 - legStep, 2, 4, dark);
                    // Head
                    int hx = bx + (int) Math.round(4 * scale);
                    int hy = by - (int) Math.round(4 * scale);
                    c.oval(hx, hy, 4.4 * scale, 4.0 * scale, primary);
                    c.oval(hx - 1, hy - 1, 2.6 * scale, 2.2 * scale, light);
                    // Ears
                    c.rect(hx - 3, hy - 6, 2, 4, spec.secondary);
                    c.rect(hx + 1, hy - 6, 2, 4, spec.secondary);
                    if (spec.horned) {
                        c.rect(hx - 2, hy - 8, 1, 3, spec.accent);
                        c.rect(hx + 2, hy - 8, 1, 3, spec.accent);
                    }
                    // Tail
                    c.oval(bx - (int) Math.round(7 * scale), by - 2 + (f % 2), 3.4 * scale, 2.4 * scale, spec.secondary);
                    c.put(hx + 2, hy - 1, eye);
                    c.put(hx + 2, hy, pupil);
                    if (spec.winged && !"adolescent".equals(stage)) {
                        c.oval(bx - 1, by - 5 + wingDy, 4.2 * scale, 2.2 * scale, spec.accent);
                    }
                }
                case AVIAN, SERAPH -> {
                    int bx = 16, by = 18 + bob;
                    int wings = spec.archetype == BodyArchetype.SERAPH ? 2 : 1;
                    for (int w = 0; w < wings; w++) {
                        int wy = by - 2 + wingDy - w * 3;
                        c.oval(bx - 7, wy, 4.8 * scale, 2.4 * scale, w == 0 ? spec.secondary : spec.accent);
                        c.oval(bx + 7, wy, 4.8 * scale, 2.4 * scale, w == 0 ? spec.secondary : spec.accent);
                    }
                    c.oval(bx, by, 4.8 * scale, 5.6 * scale, primary);
                    c.oval(bx, by + 1, 3.0 * scale, 3.6 * scale, spec.belly);
                    c.oval(bx, by - (int) Math.round(5 * scale), 3.8 * scale, 3.5 * scale, light);
                    // Crest & Beak
                    c.rect(bx - 1, by - (int) Math.round(9 * scale), 3, 2, spec.accent);
                    c.rect(bx + 2, by - (int) Math.round(5 * scale), 2, 2, 0xFFFFC857);
                    c.put(bx + 1, by - (int) Math.round(6 * scale), eye);
                    // Tail feathers
                    c.rect(bx - 2, by + 5, 4, 4, spec.secondary);
                }
                case DRAKE -> {
                    int bx = 15, by = 19 + bob;
                    if (spec.winged) {
                        c.oval(bx - 3, by - 6 + wingDy, 5.0 * scale, 2.8 * scale, spec.secondary);
                    }
                    c.oval(bx, by, 6.2 * scale, 4.2 * scale, primary);
                    c.oval(bx, by + 1, 4.4 * scale, 2.6 * scale, spec.belly);
                    // Tail
                    c.rect(bx - 9, by, 5, 2, dark);
                    c.put(bx - 10, by - 1 + (f % 2), spec.accent);
                    // Neck & Head
                    int hx = bx + (int) Math.round(5 * scale);
                    int hy = by - (int) Math.round(5 * scale);
                    c.oval(hx, hy, 4.0 * scale, 3.4 * scale, light);
                    c.rect(hx - 1, hy - 6, 2, 3, spec.accent);
                    c.rect(bx - 4, by + 3 + legStep, 2, 3, dark);
                    c.rect(bx + 2, by + 3 - legStep, 2, 3, dark);
                    c.put(hx + 2, hy - 1, eye);
                }
                case TORTOISE -> {
                    int bx = 16, by = 20 + bob;
                    c.oval(bx, by - 2, 7.5 * scale, 5.4 * scale, primary);
                    c.oval(bx, by - 3, 5.6 * scale, 3.8 * scale, spec.secondary);
                    // Glowing runes on shell
                    c.rect(bx - 3, by - 4, 2, 2, spec.accent);
                    c.rect(bx + 1, by - 3, 2, 2, spec.accent);
                    // Head & legs
                    c.oval(bx + (int) Math.round(7 * scale), by, 3.2 * scale, 2.8 * scale, spec.belly);
                    c.rect(bx - 5, by + 3 + legStep, 3, 3, dark);
                    c.rect(bx + 3, by + 3 - legStep, 3, 3, dark);
                    c.put(bx + (int) Math.round(8 * scale), by - 1, eye);
                }
                case COLOSSUS -> {
                    int bx = 16, by = 18 + bob;
                    c.rect(bx - 6, by - 5, 12, 11, primary);
                    c.rect(bx - 8, by - 4 + wingDy, 3, 7, spec.secondary);
                    c.rect(bx + 5, by - 4 + wingDy, 3, 7, spec.secondary);
                    c.rect(bx - 4, by - 10, 8, 5, light);
                    c.rect(bx - 2, by - 2, 4, 4, spec.accent);
                    c.put(bx - 2, by - 8, eye);
                    c.put(bx + 1, by - 8, eye);
                    c.rect(bx - 5, by + 6 + legStep, 3, 4, dark);
                    c.rect(bx + 2, by + 6 - legStep, 3, 4, dark);
                }
            }

            if ("adult".equals(stage) && f % 2 == 1) {
                c.put(6, 7, spec.accent);
                c.put(26, 9, spec.accent);
            }
            strip.blit(c.withOutline(), f * 32, 0);
        }
        return strip;
    }

    @FunctionalInterface
    interface ItemFrameDrawer {
        void draw(Canvas c, int frame);
    }

    private static Canvas make2FrameItem(ItemFrameDrawer drawer) {
        Canvas strip = new Canvas(48, 24);
        for (int f = 0; f < 2; f++) {
            Canvas c = new Canvas(24, 24);
            drawer.draw(c, f);
            strip.blit(c.withOutline(), f * 24, 0);
        }
        return strip;
    }

    private static void drawSword(Canvas c, int f, int blade, int hi, int edge, int hilt, int gem) {
        for (int i = 0; i < 11; i++) {
            int bx = 17 - i;
            int by = 5 + i;
            c.put(bx, by, blade);
            c.put(bx - 1, by, i < 6 ? hi : edge);
            c.put(bx, by + 1, edge);
        }
        c.rect(5, 14, 6, 2, hilt);
        c.rect(4, 16, 2, 3, shade(hilt, 0.7));
        c.put(7, 14, gem);
        if (f == 1) {
            c.put(17, 4, hi);
            c.put(15, 6, gem);
        }
    }

    private static void drawArmor(Canvas c, int f, int plate, int dark, int trim, int core) {
        c.rect(7, 7, 10, 10, plate);
        c.rect(5, 8, 3, 5, dark);
        c.rect(16, 8, 3, 5, dark);
        c.rect(9, 6, 6, 2, trim);
        c.rect(8, 13, 8, 4, dark);
        c.rect(11, 9, 2, 3, f == 1 ? trim : core);
        c.put(6, 7, trim);
        c.put(17, 7, trim);
    }

    private static void drawBoots(Canvas c, int f, int leather, int sole, int trim, int spark) {
        int dy = f == 1 ? -1 : 0;
        c.rect(6, 8 + dy, 4, 8, leather);
        c.rect(6, 14 + dy, 7, 3, leather);
        c.rect(6, 16 + dy, 7, 2, sole);
        c.rect(13, 10 - dy, 4, 7, leather);
        c.rect(13, 15 - dy, 6, 3, leather);
        c.rect(13, 17 - dy, 6, 2, sole);
        c.rect(6, 7 + dy, 4, 2, trim);
        c.rect(13, 9 - dy, 4, 2, trim);
        if (f == 1) c.put(18, 7, spark);
    }

    private static void drawRelic(Canvas c, int f, int rim, int dark, int gem, int hi) {
        c.oval(12, 12, 6.0, 6.8, dark);
        c.oval(12, 12, 4.6, 5.4, rim);
        c.oval(12, 12, 3.0, 3.6, gem);
        c.put(11, 10, f == 1 ? hi : rim);
        if (f == 1) {
            c.put(6, 6, hi);
            c.put(18, 17, hi);
        }
    }

    private static void drawRune(Canvas c, int f, int stone, int rim, int glyph, int hi) {
        c.oval(12, 12, 5.8, 7.0, stone);
        c.oval(12, 12, 4.4, 5.6, rim);
        c.oval(12, 12, 3.4, 4.4, stone);
        c.rect(11, 8, 2, 8, glyph);
        c.rect(9, 11, 6, 2, glyph);
        if (f == 1) c.put(11, 11, hi);
    }

    private static void drawEssence(Canvas c, int f, int primary, int glow, int core) {
        int dark = shade(primary, 0.72);
        int bob = f == 1 ? -1 : 0;
        for (int dy = -5; dy <= 5; dy++) {
            int hw = Math.max(1, 5 - Math.abs(dy));
            for (int dx = -hw; dx <= hw; dx++) {
                c.put(12 + dx, 12 + dy + bob, (dx > 1 || dy > 2) ? dark : primary);
            }
        }
        c.rect(11, 10 + bob, 2, 4, glow);
        c.put(11, 9 + bob, core);
        c.put(6, 8 + (1 - f), glow);
        c.put(17, 14 - f, glow);
    }

    private static void drawTrophy(Canvas c, int f, int cup, int dark, int gem, int hi) {
        c.rect(8, 6, 8, 6, cup);
        c.rect(6, 7, 2, 3, dark);
        c.rect(16, 7, 2, 3, dark);
        c.rect(11, 12, 2, 4, dark);
        c.rect(8, 16, 8, 3, cup);
        c.rect(11, 8, 2, 2, gem);
        if (f == 1) c.put(9, 7, hi);
    }

    private static void drawTreat(Canvas c, int f, int base, int icing, int topping) {
        int bob = f == 1 ? -1 : 0;
        c.oval(12, 14 + bob, 5.5, 4.0, base);
        c.oval(12, 11 + bob, 5.0, 3.0, icing);
        c.rect(11, 8 + bob, 2, 2, topping);
        if (f == 1) c.put(16, 7, 0xFFFFFFFF);
    }

    private static Canvas buildNodeMagmaVent() {
        Canvas strip = new Canvas(64, 32);
        int rock = hex("#453B42"), rockDk = hex("#2A2228"), lava = hex("#FF6B2B"), hi = hex("#FFE07D");
        for (int f = 0; f < 2; f++) {
            Canvas c = new Canvas(32, 32);
            c.oval(16, 22, 10.5, 6.5, rockDk);
            c.oval(16, 20, 8.5, 5.5, rock);
            c.oval(16, 16, 5.0, 2.8, lava);
            c.rect(14, 13 - f, 4, 3, lava);
            c.put(15, 11 - f, hi);
            if (f == 1) c.put(18, 9, hi);
            strip.blit(c.withOutline(), f * 32, 0);
        }
        return strip;
    }

    private static Canvas buildNodeAstralObelisk() {
        Canvas strip = new Canvas(64, 32);
        int stone = hex("#3A3154"), edge = hex("#6E5CA8"), glow = hex("#C8A8FF"), hi = hex("#FFF3B0");
        for (int f = 0; f < 2; f++) {
            Canvas c = new Canvas(32, 32);
            int bob = f == 1 ? -1 : 0;
            c.oval(16, 25, 8.5, 3.0, stone);
            c.rect(13, 10 + bob, 6, 14, stone);
            c.rect(14, 7 + bob, 4, 4, edge);
            c.rect(15, 12 + bob, 2, 6, glow);
            c.put(15, 11 + bob, hi);
            if (f == 1) {
                c.put(10, 12, glow);
                c.put(22, 14, hi);
            }
            strip.blit(c.withOutline(), f * 32, 0);
        }
        return strip;
    }

    private static Canvas buildEnemyMagmaHound() {
        Canvas strip = new Canvas(128, 32);
        int body = hex("#8F2D1E"), dark = hex("#4E1610"), ember = hex("#FF8A2B"), eye = hex("#FFF08A");
        for (int f = 0; f < 4; f++) {
            Canvas c = new Canvas(32, 32);
            int bob = (f == 1 || f == 3) ? -1 : 0;
            int step = (f == 1) ? 1 : (f == 3 ? -1 : 0);
            c.oval(14, 19 + bob, 6.8, 4.4, body);
            c.oval(15, 20 + bob, 4.5, 2.5, dark);
            c.rect(9, 22 + step, 2, 4, dark);
            c.rect(17, 22 - step, 2, 4, dark);
            c.oval(20, 15 + bob, 4.2, 3.6, body);
            c.rect(18, 10 + bob, 2, 3, ember);
            c.rect(12, 14 + bob, 5, 2, ember);
            c.oval(7, 17 + (f % 2), 3.0, 2.0, ember);
            c.put(21, 14 + bob, eye);
            strip.blit(c.withOutline(), f * 32, 0);
        }
        return strip;
    }

    private static Canvas buildEnemyAstralWraith() {
        Canvas strip = new Canvas(128, 32);
        int cloak = hex("#3F2B75"), trim = hex("#8F6CF0"), glow = hex("#E0B8FF"), eye = hex("#FFE875");
        for (int f = 0; f < 4; f++) {
            Canvas c = new Canvas(32, 32);
            int bob = (f == 1) ? -2 : (f == 3 ? 1 : 0);
            c.oval(16, 17 + bob, 5.5, 7.5, cloak);
            c.rect(12, 22 + bob, 3, 4, trim);
            c.rect(17, 22 + bob, 3, 4, trim);
            c.oval(16, 12 + bob, 4.2, 4.0, trim);
            c.oval(16, 12 + bob, 2.6, 2.6, cloak);
            c.put(15, 12 + bob, eye);
            c.put(17, 12 + bob, eye);
            if (f % 2 == 1) {
                c.put(9, 13 + bob, glow);
                c.put(23, 15 + bob, glow);
            }
            strip.blit(c.withOutline(), f * 32, 0);
        }
        return strip;
    }

    public static void main(String[] args) throws IOException {
        Path drawableDir = Paths.get("composeApp/src/commonMain/composeResources/drawable");
        File dirFile = drawableDir.toFile();
        if (!dirFile.exists() && !dirFile.mkdirs()) {
            throw new IOException("Failed to create drawable dir: " + drawableDir);
        }

        PetSpec[] newPets = {
            new PetSpec("zephyr_lynx", BodyArchetype.QUADRUPED, hex("#2DD4BF"), hex("#99F6E4"), hex("#FFE599"), hex("#ECFEFF"), false, false),
            new PetSpec("permafrost_stag", BodyArchetype.QUADRUPED, hex("#67C8EE"), hex("#49AD6F"), hex("#E0F8FF"), hex("#ECF9FF"), false, true),
            new PetSpec("blizzard_falcon", BodyArchetype.AVIAN, hex("#56B7E6"), hex("#2DD4BF"), hex("#FFFFFF"), hex("#E8FAFF"), true, false),
            new PetSpec("aurora_fox", BodyArchetype.QUADRUPED, hex("#5BBCEB"), hex("#A875F2"), hex("#80FFE8"), hex("#F2FAFF"), false, false),
            new PetSpec("geyser_salamander", BodyArchetype.DRAKE, hex("#E86A42"), hex("#62C6EE"), hex("#FFD166"), hex("#FFEBD6"), false, false),
            new PetSpec("ashwing_griffin", BodyArchetype.AVIAN, hex("#D65E38"), hex("#38C8B4"), hex("#FFC857"), hex("#FFE5CC"), true, false),
            new PetSpec("dustdevil_badger", BodyArchetype.QUADRUPED, hex("#38B2AC"), hex("#8D6E52"), hex("#F4C46A"), hex("#ECE3D5"), false, false),
            new PetSpec("hailcrest_owl", BodyArchetype.AVIAN, hex("#2FB8A8"), hex("#8CDCF7"), hex("#FFF099"), hex("#EDF9FC"), true, false),
            new PetSpec("sirocco_jackal", BodyArchetype.QUADRUPED, hex("#30C4B2"), hex("#E67040"), hex("#FFE082"), hex("#F9EFE3"), false, false),
            new PetSpec("nebula_swallow", BodyArchetype.AVIAN, hex("#38C2B8"), hex("#9B6AE6"), hex("#FFE58F"), hex("#F0ECFF"), true, false),
            new PetSpec("runestone_tortoise", BodyArchetype.TORTOISE, hex("#7E5CC2"), hex("#5E8C6B"), hex("#FFE27A"), hex("#E5DFF5"), false, false),
            new PetSpec("comet_lynx", BodyArchetype.QUADRUPED, hex("#8B63D6"), hex("#78D4F7"), hex("#FFF3B0"), hex("#F1EBFF"), false, false),
            new PetSpec("solaris_wyvern", BodyArchetype.DRAKE, hex("#8759D6"), hex("#F0743E"), hex("#FFE066"), hex("#FFEED6"), true, true),
            new PetSpec("voidstride_crane", BodyArchetype.AVIAN, hex("#7E54C8"), hex("#4AD6C5"), hex("#FFE599"), hex("#F5EEFF"), true, false),
            new PetSpec("tempest_colossus", BodyArchetype.COLOSSUS, hex("#3BB2A4"), hex("#5B8C67"), hex("#9AE6FF"), hex("#E6FAF7"), false, false),
            new PetSpec("eclipse_seraph", BodyArchetype.SERAPH, hex("#9364E6"), hex("#3CD4C0"), hex("#FF9F45"), hex("#FFF3D6"), true, false),
            new PetSpec("worldroot_dragon", BodyArchetype.DRAKE, hex("#4AA868"), hex("#74D2F2"), hex("#D4A8FF"), hex("#E7FAEB"), true, true),
        };

        Map<String, Canvas> outputs = new LinkedHashMap<>();
        for (PetSpec pet : newPets) {
            outputs.put("pet_" + pet.key + "_egg", buildPetEggStrip(pet));
            outputs.put("pet_" + pet.key + "_adolescent", buildPetStageStrip(pet, "adolescent"));
            outputs.put("pet_" + pet.key + "_teen", buildPetStageStrip(pet, "teen"));
            outputs.put("pet_" + pet.key + "_adult", buildPetStageStrip(pet, "adult"));
        }

        // Tier 4-5 Equipment
        outputs.put("item_caldera_greatsword", make2FrameItem((c, f) -> drawSword(c, f, hex("#FF8547"), hex("#FFE194"), hex("#A63218"), hex("#5A4652"), hex("#FFD166"))));
        outputs.put("item_astral_sovereign_blade", make2FrameItem((c, f) -> drawSword(c, f, hex("#B894FF"), hex("#FFF5CC"), hex("#643FB8"), hex("#D9B252"), hex("#7BE4FF"))));
        outputs.put("item_obsidian_aegis_plate", make2FrameItem((c, f) -> drawArmor(c, f, hex("#4A3E4D"), hex("#2B222E"), hex("#FF8C42"), hex("#FFE082"))));
        outputs.put("item_starweaver_regalia", make2FrameItem((c, f) -> drawArmor(c, f, hex("#5F44A8"), hex("#36236B"), hex("#FFE27A"), hex("#8BE9FF"))));
        outputs.put("item_cinderstep_sabatons", make2FrameItem((c, f) -> drawBoots(c, f, hex("#8C3B2B"), hex("#3D2220"), hex("#FF9F43"), hex("#FFE082"))));
        outputs.put("item_celestial_stride_greaves", make2FrameItem((c, f) -> drawBoots(c, f, hex("#5E48A3"), hex("#2D2159"), hex("#FFE27A"), hex("#A3F3FF"))));
        outputs.put("item_caldera_ember_sigil", make2FrameItem((c, f) -> drawRelic(c, f, hex("#D96236"), hex("#5C2318"), hex("#FFA834"), hex("#FFF099"))));
        outputs.put("item_astral_crown_relic", make2FrameItem((c, f) -> drawRelic(c, f, hex("#E8C458"), hex("#47307A"), hex("#A67BFF"), hex("#FFF9CC"))));

        // 5 Elemental Runes
        outputs.put("item_rune_terra", make2FrameItem((c, f) -> drawRune(c, f, hex("#2A4234"), hex("#4E8762"), hex("#7CE89E"), hex("#E8FFE9"))));
        outputs.put("item_rune_frost", make2FrameItem((c, f) -> drawRune(c, f, hex("#233E54"), hex("#4C8AB8"), hex("#96E6FF"), hex("#FFFFFF"))));
        outputs.put("item_rune_ember", make2FrameItem((c, f) -> drawRune(c, f, hex("#4D231E"), hex("#A64329"), hex("#FF9B42"), hex("#FFF099"))));
        outputs.put("item_rune_gale", make2FrameItem((c, f) -> drawRune(c, f, hex("#1B4442"), hex("#34998F"), hex("#8CF7E6"), hex("#FFFFFF"))));
        outputs.put("item_rune_astral", make2FrameItem((c, f) -> drawRune(c, f, hex("#352757"), hex("#7B59C2"), hex("#E3BAFF"), hex("#FFF7BA"))));

        // Tier 4-5 Essences, Trophies, Treats
        outputs.put("item_tier_4_essence", make2FrameItem((c, f) -> drawEssence(c, f, hex("#F26D3D"), hex("#FFC178"), hex("#FFF5C0"))));
        outputs.put("item_tier_5_essence", make2FrameItem((c, f) -> drawEssence(c, f, hex("#B87AFF"), hex("#7FE8FF"), hex("#FFFBE0"))));
        outputs.put("item_monster_trophy_t4", make2FrameItem((c, f) -> drawTrophy(c, f, hex("#D96B43"), hex("#7A3320"), hex("#FFE07D"), hex("#FFF8CC"))));
        outputs.put("item_monster_trophy_t5", make2FrameItem((c, f) -> drawTrophy(c, f, hex("#B287FF"), hex("#5B3A9E"), hex("#7CEEFF"), hex("#FFFFFF"))));
        outputs.put("item_caldera_cinder_cake", make2FrameItem((c, f) -> drawTreat(c, f, hex("#B85D38"), hex("#FF9C47"), hex("#FFE875"))));
        outputs.put("item_astral_ambrosia", make2FrameItem((c, f) -> drawTreat(c, f, hex("#6E4BB8"), hex("#B894FF"), hex("#FFF08A"))));

        // Tier 4-5 Nodes & Monsters
        outputs.put("node_magma_vent", buildNodeMagmaVent());
        outputs.put("node_astral_obelisk", buildNodeAstralObelisk());
        outputs.put("enemy_magma_hound", buildEnemyMagmaHound());
        outputs.put("enemy_astral_wraith", buildEnemyAstralWraith());

        int count = 0;
        for (Map.Entry<String, Canvas> entry : outputs.entrySet()) {
            Path target = drawableDir.resolve(entry.getKey() + ".png");
            ImageIO.write(entry.getValue().toBufferedImage(), "png", target.toFile());
            count++;
        }
        System.out.println("[tier5-gen] Generated " + count + " sprite strips in " + drawableDir);
    }
}
