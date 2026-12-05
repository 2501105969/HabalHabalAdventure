package habalhabaladventure;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Top-down (3/4) pixel-art city with a following camera and adjustable zoom.
 * The city scenery is drawn from code, without external image files.
 *
 * Controls: Arrows / WASD move, Enter mounts or dismounts, E interacts, F accepts a ride.
 * Run the game with habalhabaladventure.Main.
 */
public class CityGUI extends JPanel implements ActionListener, KeyListener {

    // ---------------------------------------------------------------- world layout
    static final int T = 16;                 // logical pixels per tile
    static final int DEFAULT_SCALE = 3;
    static final int MIN_SCALE = 1;
    static final int MAX_SCALE = 6;
    static final double INTERACTION_RANGE = 44;
    static final int BX = 4, BY = 4;         // blocks across / down
    static final int BW = 26, BH = 18;       // block size in tiles
    static final int RW = 6;                 // road width in tiles (two lanes each way)
    static final int PXP = BW + RW, PYP = BH + RW;
    static final int WT = BX * BW + (BX - 1) * RW;      // map width in tiles  (122)
    static final int HT = BY * BH + (BY - 1) * RW;      // map height in tiles (90)
    static final int WPX = WT * T, HPX = HT * T;
    static final double START_BIKE_X = 12 * T;
    static final double START_BIKE_Y = ((BY - 2) * PYP + BH + 1.5) * T;

    static boolean inMap(int tx, int ty) { return tx >= 0 && ty >= 0 && tx < WT && ty < HT; }
    static boolean hRoad(int ty) { return ty >= 0 && ty < HT && ty % PYP >= BH; }
    static boolean vRoad(int tx) { return tx >= 0 && tx < WT && tx % PXP >= BW; }
    static boolean road(int tx, int ty) { return inMap(tx, ty) && (hRoad(ty) || vRoad(tx)); }
    static boolean roadOrOut(int tx, int ty) { return !inMap(tx, ty) || road(tx, ty); }

    // ---------------------------------------------------------------- colours / helpers
    static final Color OUT = new Color(0x1c, 0x14, 0x24);
    static final Color SKIN = new Color(0xf4, 0xea, 0xe0);
    static final Color SCARF = new Color(0xe0, 0x3b, 0x4f);

    static int cl(int v) { return Math.max(0, Math.min(255, v)); }
    static Color rgb(int r, int g, int b) { return new Color(cl(r), cl(g), cl(b)); }
    static void rect(Graphics2D g, Color c, int x, int y, int w, int h) { g.setColor(c); g.fillRect(x, y, w, h); }
    static void fo(Graphics2D g, Color c, int x, int y, int w, int h) { g.setColor(c); g.fillOval(x, y, w, h); }

    // ---------------------------------------------------------------- static ground layer
    BufferedImage ground, mini;

    static class Obj {
        final int kind, x, y, var;
        Obj(int kind, int x, int y, int var) { this.kind = kind; this.x = x; this.y = y; this.var = var; }
    }
    static final int TREE = 0, LAMP = 1, BUS = 2, NOPARK = 3;
    final List<Obj> objs = new ArrayList<>();

    static class Pedestrian {
        double x;
        final double y, minX, maxX;
        double speed;
        double walkCycle;
        final Color shirt;

        Pedestrian(double x, double y, double minX, double maxX, double speed, Color shirt) {
            this.x = x;
            this.y = y;
            this.minX = minX;
            this.maxX = maxX;
            this.speed = speed;
            this.shirt = shirt;
        }
    }

    static class TrafficCar {
        double x, y;
        final boolean horizontal;
        final int direction;
        final double speed;
        final Color body;

        TrafficCar(double x, double y, boolean horizontal, int direction, double speed, Color body) {
            this.x = x;
            this.y = y;
            this.horizontal = horizontal;
            this.direction = direction;
            this.speed = speed;
            this.body = body;
        }
    }

    final List<Pedestrian> pedestrians = new ArrayList<>();
    final List<TrafficCar> traffic = new ArrayList<>();

    static final String[] NAMES = {"BUKIDNON STATE UNIVERSITY", "EMBER MARKET", "BUKIDNON NATIONAL HIGH SCHOOL", "LANTERN HALL",
            "DUSK MARKET", "FERN BAZAAR", "COPPER HALL", "SPARROW MARKET"};
    static final int[][][] AWN = {
            {{205, 66, 78}, {242, 228, 198}}, {{118, 96, 170}, {242, 228, 198}}, {{224, 172, 64}, {242, 228, 198}},
            {{64, 108, 170}, {244, 244, 240}}, {{222, 116, 58}, {242, 228, 198}}, {{74, 148, 106}, {242, 228, 198}}};
    static final Color[] POSTER = {rgb(236, 226, 206), rgb(224, 120, 140), rgb(96, 170, 176), rgb(240, 200, 90), rgb(150, 130, 190)};

    void build() {
        ground = new BufferedImage(WPX, HPX, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = ground.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        for (int ty = 0; ty < HT; ty++)
            for (int tx = 0; tx < WT; tx++) {
                if (road(tx, ty)) roadTile(g, tx, ty); else paverTile(g, tx, ty);
            }
        for (int bj = 0; bj < BY; bj++) for (int bi = 0; bi < BX; bi++) block(g, bi, bj);
        g.dispose();
        objs.sort((a, b) -> Integer.compare(a.y, b.y));

        mini = new BufferedImage(WT, HT, BufferedImage.TYPE_INT_RGB);
        for (int ty = 0; ty < HT; ty++)
            for (int tx = 0; tx < WT; tx++) {
                int bx = tx % PXP, by = ty % PYP;
                Color c;
                if (road(tx, ty)) c = rgb(122, 126, 134);
                else if (bx >= 1 && bx <= 24 && by >= 2 && by <= 4) c = rgb(200, 100, 90);
                else if (bx >= 1 && bx <= 24 && by >= 5 && by <= 6) c = rgb(214, 158, 98);
                else c = rgb(214, 210, 206);
                mini.setRGB(tx, ty, c.getRGB());
            }
    }

    void populatePeopleAndTraffic() {
        Color[] shirts = {rgb(214, 70, 80), rgb(66, 118, 168), rgb(238, 184, 70), rgb(74, 148, 106)};
        for (int bj = 0; bj < BY; bj++) {
            for (int bi = 0; bi < BX; bi++) {
                double blockX = bi * PXP * T;
                double minX = blockX + 3 * T;
                double maxX = blockX + 23 * T;
                double x = minX + ((bi * 7 + bj * 11) % 17) * T;
                double y = bj * PYP * T + 14 * T;
                pedestrians.add(new Pedestrian(x, y, minX, maxX,
                        ((bi + bj) % 2 == 0 ? 1 : -1) * (18 + (bi + bj) % 3 * 4),
                        shirts[(bi + bj) % shirts.length]));
            }
        }

        Color[] cars = {rgb(48, 132, 196), rgb(232, 174, 54), rgb(62, 158, 112), rgb(142, 92, 176)};
        for (int i = 0; i < BY - 1; i++) {
            int roadStart = (i + 1) * PYP * T - RW * T;
            traffic.add(new TrafficCar(WPX * 0.22, roadStart + T * 1.5, true, 1, 52, cars[i % cars.length]));
            traffic.add(new TrafficCar(WPX * 0.72, roadStart + T * 4.5, true, -1, 44, cars[(i + 1) % cars.length]));
        }
        for (int i = 0; i < BX - 1; i++) {
            int roadStart = (i + 1) * PXP * T - RW * T;
            traffic.add(new TrafficCar(roadStart + T * 1.5, HPX * 0.28, false, 1, 48, cars[(i + 2) % cars.length]));
            traffic.add(new TrafficCar(roadStart + T * 4.5, HPX * 0.72, false, -1, 56, cars[(i + 3) % cars.length]));
        }
    }

    /** Sidewalk: staggered 8x8 grey pavers with grout and a little highlight. */
    static void paverTile(Graphics2D g, int tx, int ty) {
        int px = tx * T, py = ty * T;
        g.setClip(px, py, T, T);
        for (int row = 0; row < 2; row++) {
            int gy = py + row * 8;
            int offs = ((gy / 8) & 1) * 4;
            for (int gx = px - 8 + offs; gx < px + T; gx += 8) {
                Random r = new Random(gx * 73856093L ^ gy * 19349663L);
                int v = r.nextInt(9) - 4;
                rect(g, rgb(198 + v, 194 + v, 191 + v), gx, gy, 8, 8);
                rect(g, rgb(164 + v, 160 + v, 160 + v), gx + 7, gy, 1, 8);
                rect(g, rgb(164 + v, 160 + v, 160 + v), gx, gy + 7, 8, 1);
                rect(g, rgb(214 + v, 211 + v, 207 + v), gx, gy, 7, 1);
                rect(g, rgb(210 + v, 207 + v, 203 + v), gx, gy, 1, 7);
                if (r.nextInt(14) == 0) rect(g, rgb(176, 172, 168), gx + 2 + r.nextInt(3), gy + 2 + r.nextInt(3), 2, 2);
            }
        }
        g.setClip(null);
    }

    static final Color LINE = rgb(232, 230, 224);

    static void drain(Graphics2D g, int x, int y, int w, int h, boolean horizontalSlots) {
        rect(g, rgb(140, 142, 148), x, y, w, h);
        rect(g, rgb(58, 60, 66), x + 1, y + 1, w - 2, h - 2);
        if (horizontalSlots) for (int i = 2; i < w - 2; i += 2) rect(g, rgb(96, 98, 104), x + i, y + 2, 1, h - 4);
        else for (int j = 2; j < h - 2; j += 2) rect(g, rgb(96, 98, 104), x + 2, y + j, w - 4, 1);
    }

    /** Asphalt with curbs, a dashed centre line, drains and zebra crossings. */
    static void roadTile(Graphics2D g, int tx, int ty) {
        int px = tx * T, py = ty * T;
        Random r = new Random(tx * 31L + ty * 17L + 5);
        int v = r.nextInt(5) - 2;
        rect(g, rgb(120 + v, 124 + v, 130 + v), px, py, T, T);
        for (int i = 0; i < 6; i++) rect(g, rgb(108 + r.nextInt(8), 112 + r.nextInt(8), 118 + r.nextInt(8)), px + r.nextInt(T), py + r.nextInt(T), 1, 1);
        for (int i = 0; i < 3; i++) rect(g, rgb(136, 140, 146), px + r.nextInt(T), py + r.nextInt(T), 1, 1);

        // curbs
        if (!roadOrOut(tx, ty - 1)) {                    // pavement to the north: curb face is visible
            rect(g, rgb(206, 204, 200), px, py, T, 1);
            rect(g, rgb(152, 154, 160), px, py + 1, T, 3);
            rect(g, rgb(92, 94, 102), px, py + 4, T, 1);
        }
        if (!roadOrOut(tx, ty + 1)) {                    // pavement to the south: just the stone edge
            rect(g, rgb(96, 98, 106), px, py + T - 3, T, 1);
            rect(g, rgb(206, 204, 200), px, py + T - 2, T, 2);
        }
        if (!roadOrOut(tx - 1, ty)) {
            rect(g, rgb(206, 204, 200), px, py, 1, T); rect(g, rgb(152, 154, 160), px + 1, py, 1, T); rect(g, rgb(96, 98, 106), px + 2, py, 1, T);
        }
        if (!roadOrOut(tx + 1, ty)) {
            rect(g, rgb(206, 204, 200), px + T - 1, py, 1, T); rect(g, rgb(152, 154, 160), px + T - 2, py, 1, T); rect(g, rgb(96, 98, 106), px + T - 3, py, 1, T);
        }

        boolean h = hRoad(ty), vv = vRoad(tx);
        int lx = tx % PXP - BW, ly = ty % PYP - BH;      // position inside the road (0..5)

        if (h && !vv) {
            // dashed centre line between the lanes (3px thick at the boundary of rows 2 and 3)
            int cy = (ty - ly + 3) * T;
            if (ly == 2 || ly == 3) {
                for (int i = 0; i < T; i++) if (((px + i) % 48) < 28) {
                    if (ly == 2) rect(g, LINE, px + i, cy - 1, 1, 1); else rect(g, LINE, px + i, cy, 1, 2);
                }
            }
            if (ly == 0 && tx % 16 == 5) drain(g, px + 1, py + 6, 14, 8, true);
            if (ly == 5 && tx % 16 == 12) drain(g, px + 1, py + 2, 14, 8, true);
            boolean cross = (tx % PXP == BW - 2 && vRoad(tx + 2)) || (tx % PXP == 1 && vRoad(tx - 2));
            if (cross) for (int j = 0; j < T; j++) {
                int yy = ly * T + j;
                if (yy >= 8 && yy < 88 && ((yy - 8) % 8) < 5) rect(g, LINE, px, py + j, T, 1);
            }
        } else if (vv && !h) {
            int cx = (tx - lx + 3) * T;
            if (lx == 2 || lx == 3) {
                for (int j = 0; j < T; j++) if (((py + j) % 48) < 28) {
                    if (lx == 2) rect(g, LINE, cx - 1, py + j, 1, 1); else rect(g, LINE, cx, py + j, 2, 1);
                }
            }
            if (lx == 0 && ty % 16 == 6) drain(g, px + 6, py + 1, 8, 14, false);
            if (lx == 5 && ty % 16 == 13) drain(g, px + 2, py + 1, 8, 14, false);
            boolean cross = (ty % PYP == BH - 2 && hRoad(ty + 2)) || (ty % PYP == 1 && hRoad(ty - 2));
            if (cross) for (int i = 0; i < T; i++) {
                int xx = lx * T + i;
                if (xx >= 8 && xx < 88 && ((xx - 8) % 8) < 5) rect(g, LINE, px + i, py, 1, T);
            }
        }
    }

    // ---------------------------------------------------------------- block decoration
    static void awning(Graphics2D g, int x, int y, int w, int h, int[][] pal) {
        Color a = rgb(pal[0][0], pal[0][1], pal[0][2]), b = rgb(pal[1][0], pal[1][1], pal[1][2]);
        for (int i = 0; i < w / 8; i++) {
            Color c = (i % 2 == 0) ? a : b;
            rect(g, c, x + i * 8, y, 8, h - 6);
            fo(g, c, x + i * 8, y + h - 12, 8, 12);
        }
        rect(g, new Color(0, 0, 0, 55), x, y, w, 3);
        rect(g, new Color(255, 255, 255, 50), x, y + 3, w, 1);
        rect(g, new Color(0, 0, 0, 40), x, y, 1, h - 4);
        rect(g, new Color(0, 0, 0, 40), x + w - 1, y, 1, h - 4);
    }

    static void wall(Graphics2D g, int x, int y, int w, Random r) {
        Color line = rgb(190, 134, 82);
        rect(g, rgb(214, 158, 98), x, y, w, 32);
        for (int j = 6; j < 32; j += 6) {
            rect(g, line, x, y + j, w, 1);
            int off = ((j / 6) & 1) * 5;
            for (int i = off; i < w; i += 10) rect(g, line, x + i, y + j - 5, 1, 5);
        }
        rect(g, rgb(232, 214, 180), x, y, w, 3);
        rect(g, rgb(170, 120, 76), x, y + 3, w, 1);
        rect(g, new Color(0, 0, 0, 40), x, y + 4, w, 3);           // shade under the awnings
        rect(g, rgb(150, 100, 64), x, y + 29, w, 3);
        int n = w / 24 + 1;
        for (int k = 0; k < n; k++) {
            int pw = 6 + r.nextInt(6), ph = 8 + r.nextInt(8);
            int px2 = x + 4 + r.nextInt(Math.max(1, w - pw - 8));
            int py2 = y + 8 + r.nextInt(Math.max(1, 18 - ph));
            rect(g, POSTER[r.nextInt(POSTER.length)], px2, py2, pw, ph);
            rect(g, new Color(40, 30, 40, 150), px2 + 1, py2 + 2, pw - 2, 1);
            rect(g, new Color(40, 30, 40, 110), px2 + 1, py2 + 4, pw - 3, 1);
            rect(g, new Color(255, 255, 255, 120), px2, py2, pw, 1);
        }
        rect(g, new Color(0, 0, 0, 40), x, y + 32, w, 4);           // shadow on the pavement
    }

    static void pillar(Graphics2D g, int x, int y) {
        rect(g, rgb(206, 196, 176), x, y + 4, 16, 44);
        rect(g, rgb(170, 160, 142), x + 11, y + 4, 5, 44);
        for (int j = 14; j < 44; j += 10) rect(g, rgb(184, 174, 154), x, y + j, 16, 1);
        rect(g, rgb(226, 218, 200), x - 1, y, 18, 5);
        rect(g, rgb(150, 140, 122), x - 1, y + 5, 18, 1);
        rect(g, rgb(140, 130, 114), x, y + 44, 16, 4);
    }

    static void sign(Graphics2D g, int x, int y, String text) {
        rect(g, new Color(0, 0, 0, 60), x + 2, y + 3, 128, 22);
        rect(g, OUT, x, y, 128, 22);
        rect(g, rgb(222, 230, 238), x + 1, y + 1, 126, 20);
        rect(g, rgb(66, 118, 168), x + 3, y + 3, 122, 16);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.drawString(text, x + 64 - fm.stringWidth(text) / 2, y + 15);
    }

    static void bunting(Graphics2D g, int x, int y) {
        Color[] cs = {rgb(214, 70, 80), rgb(240, 200, 70), rgb(86, 160, 100), rgb(80, 130, 200)};
        g.setColor(rgb(70, 56, 60));
        g.drawLine(x + 6, y, x + 3 * T, y + 3);
        g.drawLine(x + 3 * T, y + 3, x + 6 * T - 6, y);
        for (int k = 0; k < 8; k++) {
            int fx = x + 10 + k * 10;
            int sag = (int) (3 * Math.sin(Math.PI * (fx - x) / (6.0 * T)));
            g.setColor(cs[k % 4]);
            g.fillPolygon(new int[]{fx, fx + 8, fx + 4}, new int[]{y + 1 + sag, y + 1 + sag, y + 9 + sag}, 3);
        }
    }

    static void table(Graphics2D g, int x, int y) {
        rect(g, new Color(0, 0, 0, 50), x + 2, y + 14, 28, 3);
        rect(g, rgb(70, 120, 190), x, y, 28, 14);
        rect(g, rgb(104, 152, 214), x, y, 28, 2);
        rect(g, rgb(52, 92, 150), x, y + 12, 28, 2);
        rect(g, rgb(224, 60, 50), x + 5, y + 3, 3, 6);
        rect(g, rgb(236, 200, 70), x + 11, y + 4, 3, 5);
        rect(g, rgb(240, 240, 236), x + 19, y + 4, 4, 4);
        stool(g, x - 9, y + 3); stool(g, x + 29, y + 3); stool(g, x + 10, y + 16);
    }

    static void stool(Graphics2D g, int x, int y) {
        rect(g, new Color(0, 0, 0, 50), x + 1, y + 6, 8, 3);
        rect(g, rgb(58, 104, 176), x, y, 8, 8);
        rect(g, rgb(96, 140, 204), x, y, 8, 2);
        rect(g, rgb(40, 78, 140), x, y + 6, 8, 2);
    }

    static void bin(Graphics2D g, int x, int y) {
        rect(g, new Color(0, 0, 0, 50), x + 1, y + 18, 15, 3);
        rect(g, rgb(150, 154, 160), x, y, 14, 20);
        rect(g, rgb(120, 124, 130), x, y, 14, 4);
        rect(g, rgb(176, 180, 186), x, y + 4, 14, 1);
        rect(g, rgb(236, 150, 60), x + 4, y + 8, 6, 7);
        rect(g, OUT, x + 6, y + 9, 2, 3); rect(g, OUT, x + 6, y + 13, 2, 1);
    }

    static void crate(Graphics2D g, int x, int y) {
        rect(g, new Color(0, 0, 0, 45), x + 1, y + 9, 14, 3);
        rect(g, rgb(214, 176, 120), x, y, 14, 10);
        rect(g, rgb(236, 206, 154), x, y, 14, 2);
        rect(g, rgb(170, 130, 84), x, y + 8, 14, 2);
        rect(g, rgb(190, 150, 100), x + 6, y, 2, 10);
    }

    static void manhole(Graphics2D g, int x, int y) {
        fo(g, rgb(86, 90, 98), x - 7, y - 7, 14, 14);
        fo(g, rgb(112, 116, 124), x - 6, y - 6, 12, 12);
        g.setColor(rgb(86, 90, 98));
        g.drawLine(x - 4, y, x + 4, y); g.drawLine(x, y - 4, x, y + 4);
    }

    void block(Graphics2D g, int bi, int bj) {
        int ox = bi * PXP * T, oy = bj * PYP * T;
        Random r = new Random(bi * 1000L + bj * 77L + 3);

        // market floor behind the awnings, and the gate path
        rect(g, rgb(84, 66, 62), ox + T, oy + 2 * T, 24 * T, 3 * T);
        rect(g, rgb(112, 108, 114), ox + 11 * T, oy + 2 * T, 4 * T, 5 * T);
        for (int j = 0; j < 5 * T; j += 8) rect(g, rgb(96, 92, 98), ox + 11 * T, oy + 2 * T + j, 4 * T, 1);
        for (int i = 0; i < 4 * T; i += 16) rect(g, rgb(96, 92, 98), ox + 11 * T + i, oy + 2 * T, 1, 5 * T);

        for (int k = 0; k < 6; k++) {                       // striped awnings
            int bx = k < 3 ? 1 + k * 3 : 16 + (k - 3) * 3;
            awning(g, ox + bx * T, oy + 2 * T + 2, 3 * T, 44, AWN[r.nextInt(AWN.length)]);
        }
        wall(g, ox + T, oy + 5 * T, 9 * T, r);
        wall(g, ox + 16 * T, oy + 5 * T, 9 * T, r);
        pillar(g, ox + 10 * T, oy + 4 * T);
        pillar(g, ox + 15 * T, oy + 4 * T);
        bunting(g, ox + 10 * T, oy + 3 * T - 9);
        sign(g, ox + 13 * T - 64, oy + 3 * T + 2, NAMES[(bi + bj * BX) % NAMES.length]);

        // street furniture on the pavement
        int[][] LS = {{2, 8}, {5, 11}, {1, 12}}, RS = {{18, 8}, {21, 11}, {23, 12}};
        int skipL = r.nextInt(3), skipR = r.nextInt(3);
        for (int k = 0; k < 3; k++) {
            if (k != skipL) table(g, ox + LS[k][0] * T, oy + LS[k][1] * T);
            if (k != skipR) table(g, ox + RS[k][0] * T, oy + RS[k][1] * T);
        }
        bin(g, ox + 8 * T, oy + 7 * T + 4);
        bin(g, ox + 16 * T + 2, oy + 7 * T + 4);
        crate(g, ox + 6 * T + 4, oy + 7 * T + 8);
        crate(g, ox + 6 * T + 6, oy + 7 * T);
        crate(g, ox + 18 * T + 4, oy + 7 * T + 8);

        if (bj < BY - 1) manhole(g, ox + (4 + r.nextInt(16)) * T + 8, oy + (BH + 4) * T + 8);

        // tall things (drawn y-sorted with the car)
        int[] treeBx = {4, 10, 16, 22};
        for (int bx : treeBx) objs.add(new Obj(TREE, ox + bx * T + 8, oy + 17 * T + 11, bi * 31 + bj * 7 + bx));
        int[] lampBx = {1, 7, 19};
        for (int bx : lampBx) objs.add(new Obj(LAMP, ox + bx * T + 8, oy + 17 * T + 12, 0));
        objs.add(new Obj(((bi + bj) % 2 == 0) ? BUS : NOPARK, ox + 13 * T + 8, oy + 17 * T + 12, 0));
        objs.add(new Obj(LAMP, ox + 4 * T + 8, oy + 1 * T + 12, 0));
        objs.add(new Obj(LAMP, ox + 21 * T + 8, oy + 1 * T + 12, 0));
    }

    // ---------------------------------------------------------------- dynamic objects
    static void tree(Graphics2D g, int x, int y, int var) {
        rect(g, new Color(0, 0, 0, 50), x - 14, y - 3, 32, 6);
        rect(g, rgb(214, 208, 198), x - 13, y - 16, 26, 16);
        rect(g, rgb(222, 218, 210), x - 13, y - 16, 26, 2);
        rect(g, rgb(180, 172, 160), x - 13, y - 4, 26, 4);
        rect(g, rgb(120, 82, 56), x - 9, y - 14, 18, 8);
        rect(g, rgb(98, 66, 46), x - 2, y - 32, 5, 20);
        rect(g, rgb(70, 46, 32), x + 1, y - 32, 2, 20);
        Random r = new Random(var * 97L + 11);
        int cx = x, cy = y - 46;
        fo(g, rgb(34, 86, 50), cx - 22, cy - 14, 44, 36);
        for (int i = 0; i < 6; i++) {
            int s = 14 + r.nextInt(9);
            fo(g, rgb(52, 120, 62), cx - 20 + r.nextInt(26), cy - 14 + r.nextInt(18), s, s);
        }
        for (int i = 0; i < 4; i++) {
            int s = 9 + r.nextInt(6);
            fo(g, rgb(92, 168, 80), cx - 18 + r.nextInt(18), cy - 13 + r.nextInt(12), s, s);
        }
        for (int i = 0; i < 3; i++) {
            int s = 8 + r.nextInt(5);
            fo(g, rgb(30, 74, 44), cx + 2 + r.nextInt(14), cy + 4 + r.nextInt(10), s, s);
        }
    }

    static void lamp(Graphics2D g, int x, int y) {
        rect(g, new Color(0, 0, 0, 45), x - 1, y - 1, 22, 3);
        rect(g, rgb(100, 106, 114), x - 4, y - 4, 8, 4);
        rect(g, rgb(150, 158, 166), x - 2, y - 58, 4, 54);
        rect(g, rgb(112, 120, 128), x + 1, y - 58, 1, 54);
        rect(g, rgb(210, 60, 60), x - 2, y - 36, 4, 3);
        rect(g, rgb(236, 236, 232), x - 2, y - 33, 4, 3);
        rect(g, rgb(240, 240, 236), x + 2, y - 50, 9, 7);
        rect(g, rgb(200, 60, 60), x + 2, y - 50, 9, 2);
        rect(g, rgb(90, 98, 108), x - 6, y - 62, 12, 4);
        rect(g, rgb(250, 236, 176), x - 5, y - 60, 10, 2);
    }

    static void busStop(Graphics2D g, int x, int y) {
        rect(g, new Color(0, 0, 0, 45), x - 1, y - 1, 18, 3);
        for (int k = 0; k < 11; k++) rect(g, (k % 2 == 0) ? rgb(214, 60, 60) : rgb(240, 240, 236), x - 1, y - 4 - k * 4, 3, 4);
        rect(g, OUT, x - 9, y - 60, 19, 22);
        rect(g, rgb(52, 110, 190), x - 8, y - 59, 17, 20);
        rect(g, rgb(240, 240, 236), x - 5, y - 55, 11, 8);
        rect(g, rgb(52, 110, 190), x - 3, y - 53, 7, 3);
        rect(g, OUT, x - 4, y - 47, 2, 2); rect(g, OUT, x + 3, y - 47, 2, 2);
    }

    static void noParking(Graphics2D g, int x, int y) {
        rect(g, new Color(0, 0, 0, 45), x - 1, y - 1, 16, 3);
        rect(g, rgb(150, 158, 166), x - 1, y - 44, 3, 42);
        fo(g, rgb(60, 100, 190), x - 8, y - 56, 17, 17);
        fo(g, rgb(214, 60, 60), x - 6, y - 54, 13, 13);
        fo(g, rgb(60, 100, 190), x - 4, y - 52, 9, 9);
        g.setColor(rgb(214, 60, 60));
        g.drawLine(x - 4, y - 41, x + 4, y - 51); g.drawLine(x - 3, y - 41, x + 5, y - 51);
    }

    // ---------------------------------------------------------------- motorbike and characters
    static void drawPerson(Graphics2D g, int x, int y, Color shirt, boolean phone, int step) {
        rect(g, new Color(0, 0, 0, 45), x - 6, y - 2, 13, 4);
        rect(g, OUT, x - 5, y - 16, 11, 12);
        rect(g, shirt, x - 4, y - 15, 9, 10);
        rect(g, rgb(54, 48, 62), x - 4, y - 5, 4, 6 + step);
        rect(g, rgb(54, 48, 62), x + 1, y - 5, 4, 6 - step);
        fo(g, OUT, x - 5, y - 25, 11, 12);
        fo(g, SKIN, x - 4, y - 24, 9, 10);
        rect(g, rgb(68, 46, 34), x - 4, y - 25, 8, 3);
        if (phone) {
            rect(g, OUT, x + 5, y - 14, 5, 8);
            rect(g, rgb(100, 210, 230), x + 6, y - 13, 3, 5);
        }
    }

    static void drawMotorbike(Graphics2D g, double x, double y, int heading, boolean carryingPassenger, boolean riderPresent) {
        AffineTransform old = g.getTransform();
        g.translate((int) Math.round(x), (int) Math.round(y));
        g.rotate(heading * Math.PI / 2.0);
        fo(g, new Color(0, 0, 0, 70), -17, -5, 13, 11);
        fo(g, new Color(0, 0, 0, 70), 8, -5, 13, 11);
        fo(g, OUT, -16, -5, 12, 10);
        fo(g, OUT, 8, -5, 12, 10);
        fo(g, rgb(150, 156, 164), -13, -3, 6, 6);
        fo(g, rgb(150, 156, 164), 11, -3, 6, 6);
        rect(g, rgb(214, 60, 60), -9, -5, 19, 10);
        rect(g, rgb(240, 92, 72), -5, -7, 10, 14);
        fo(g, rgb(255, 238, 150), 9, -3, 5, 5);
        rect(g, OUT, -9, -2, 3, 4);
        if (riderPresent) {
            fo(g, rgb(42, 50, 62), -1, -8, 12, 12);
            fo(g, rgb(232, 188, 132), 1, -14, 9, 9);
            rect(g, rgb(48, 106, 170), 1, -8, 9, 7);
            rect(g, rgb(36, 76, 126), 0, -1, 4, 5);
        }
        if (carryingPassenger) {
            fo(g, rgb(42, 50, 62), -10, -8, 11, 11);
            fo(g, rgb(232, 188, 132), -9, -14, 8, 8);
            rect(g, rgb(238, 184, 70), -10, -7, 9, 7);
        }
        g.setTransform(old);
    }

    // ---------------------------------------------------------------- game state
    double bikeX = START_BIKE_X, bikeY = START_BIKE_Y, vx, vy;
    double playerX = bikeX - 30, playerY = bikeY - 10;
    double passengerX, passengerY, pickupX, pickupY, destinationX, destinationY;
    double cameraFocusX, cameraFocusY;
    int heading;
    int scale = DEFAULT_SCALE;
    boolean cameraInitialized;
    boolean up, down, left, right, boost;
    boolean onBike, requestPending = true, requestAccepted, passengerOnBike, conversationActive;
    boolean interactHeld, enterHeld;
    int dialogueLine, rideIndex;
    String notice = "New booking! Press F to accept.";
    final String[] passengerNames = {"Mika", "Lito", "Ana"};
    final String[] destinations = {"Town Plaza", "Market Gate", "School Road"};
    final String[] dialogue = {
            "Passenger: Hello! Can you take me to my destination?",
            "Driver: Sure. Please get on the motor.",
            "Passenger: Thank you. Let's go!"
    };
    BufferedImage frame;
    static double forceCx = Double.NaN, forceCy = Double.NaN;

    public CityGUI() {
        setPreferredSize(new Dimension(1100, 760));
        setFocusable(true);
        addKeyListener(this);
        addMouseWheelListener(e -> setZoom(scale - e.getWheelRotation()));
        build();
        populatePeopleAndTraffic();
        setRideRoute();
        new javax.swing.Timer(16, this).start();
    }

    void setZoom(int newScale) {
        scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, newScale));
        repaint();
    }

    void setRideRoute() {
        int route = rideIndex % 3;
        int topRoad = BH * T;
        int middleRoad = (PYP + BH) * T;
        int bottomRoad = (2 * PYP + BH) * T;
        if (route == 0) {
            passengerX = WPX * 0.84;
            passengerY = middleRoad - 24;
            destinationX = WPX * 0.24;
            destinationY = bottomRoad + T * 4.5;
        } else if (route == 1) {
            passengerX = WPX * 0.22;
            passengerY = topRoad + T * 4.5 + 24;
            destinationX = WPX * 0.76;
            destinationY = topRoad + T * 1.5;
        } else {
            passengerX = WPX * 0.52;
            passengerY = middleRoad - 24;
            destinationX = WPX * 0.28;
            destinationY = bottomRoad + T * 1.5;
        }
        double roadStart = route == 0 || route == 2 ? middleRoad : topRoad;
        pickupX = passengerX;
        pickupY = roadStart + (route == 1 ? T * 4.5 : T * 1.5);
    }

    boolean roadAt(double x, double y) {
        return road((int) Math.floor(x / T), (int) Math.floor(y / T));
    }

    boolean fits(double x, double y, int direction) {
        int halfWidth = direction % 2 == 0 ? 18 : 10;
        int halfHeight = direction % 2 == 0 ? 10 : 18;
        return roadAt(x - halfWidth, y - halfHeight) && roadAt(x + halfWidth, y - halfHeight)
                && roadAt(x - halfWidth, y + halfHeight) && roadAt(x + halfWidth, y + halfHeight);
    }

    @Override public void actionPerformed(ActionEvent e) {
        step();
        repaint();
    }

    void step() {
        for (Pedestrian pedestrian : pedestrians) {
            pedestrian.x += pedestrian.speed / 60.0;
            pedestrian.walkCycle += Math.abs(pedestrian.speed) / 60.0;
            if (pedestrian.x < pedestrian.minX || pedestrian.x > pedestrian.maxX) {
                pedestrian.speed = -pedestrian.speed;
                pedestrian.x = Math.max(pedestrian.minX, Math.min(pedestrian.maxX, pedestrian.x));
            }
        }
        for (TrafficCar car : traffic) {
            if (car.horizontal) {
                car.x = (car.x + car.direction * car.speed / 60.0 + WPX) % WPX;
            } else {
                car.y = (car.y + car.direction * car.speed / 60.0 + HPX) % HPX;
            }
        }

        double dx = (right ? 1 : 0) - (left ? 1 : 0);
        double dy = (down ? 1 : 0) - (up ? 1 : 0);
        if (!onBike) {
            double length = Math.hypot(dx, dy);
            if (length > 0) {
                playerX = Math.max(12, Math.min(WPX - 12, playerX + dx / length * 100 / 60.0));
                playerY = Math.max(12, Math.min(HPX - 12, playerY + dy / length * 100 / 60.0));
                if (Math.abs(dx) > Math.abs(dy)) heading = dx > 0 ? 0 : 2;
                else heading = dy > 0 ? 1 : 3;
            }
            updateCamera();
            return;
        }

        double speed = boost ? 200 : 115;
        double length = Math.hypot(dx, dy);
        double targetVx = length > 0 ? dx / length * speed : 0;
        double targetVy = length > 0 ? dy / length * speed : 0;
        double response = length > 0 ? 0.10 : 0.07;
        vx += (targetVx - vx) * response;
        vy += (targetVy - vy) * response;
        if (length == 0 && Math.hypot(vx, vy) < 1) vx = vy = 0;

        int newHeading = heading;
        if (Math.hypot(vx, vy) > 12) {
            newHeading = Math.abs(vx) >= Math.abs(vy) ? (vx > 0 ? 0 : 2) : (vy > 0 ? 1 : 3);
        }
        if (newHeading != heading && fits(bikeX, bikeY, newHeading)) heading = newHeading;

        double dt = 1 / 60.0;
        double nextX = bikeX + vx * dt;
        if (fits(nextX, bikeY, heading)) bikeX = nextX; else vx = 0;
        double nextY = bikeY + vy * dt;
        if (fits(bikeX, nextY, heading)) bikeY = nextY; else vy = 0;
        updateCamera();
    }

    void updateCamera() {
        double targetX = onBike ? bikeX : playerX;
        double targetY = onBike ? bikeY : playerY;
        if (!cameraInitialized) {
            cameraFocusX = targetX;
            cameraFocusY = targetY;
            cameraInitialized = true;
            return;
        }
        double dx = targetX - cameraFocusX;
        double dy = targetY - cameraFocusY;
        if (Math.hypot(dx, dy) < 24.0 / scale) return;
        cameraFocusX += dx * 0.20;
        cameraFocusY += dy * 0.20;
    }

    // ---------------------------------------------------------------- rendering
    @Override protected void paintComponent(Graphics graphics) {
        int width = getWidth(), height = getHeight();
        int viewWidth = width / scale + 2, viewHeight = height / scale + 2;
        if (frame == null || frame.getWidth() != viewWidth || frame.getHeight() != viewHeight) {
            frame = new BufferedImage(viewWidth, viewHeight, BufferedImage.TYPE_INT_RGB);
        }
        Graphics2D world = frame.createGraphics();
        double focusX = Double.isNaN(forceCx)
                ? (cameraInitialized ? cameraFocusX : (onBike ? bikeX : playerX)) : forceCx;
        double focusY = Double.isNaN(forceCy)
                ? (cameraInitialized ? cameraFocusY : (onBike ? bikeY : playerY)) : forceCy;
        int cameraX = Math.max(0, Math.min(WPX - viewWidth, (int) Math.round(focusX - viewWidth / 2.0)));
        int cameraY = Math.max(0, Math.min(HPX - viewHeight, (int) Math.round(focusY - viewHeight / 2.0)));
        world.setColor(rgb(40, 36, 48));
        world.fillRect(0, 0, viewWidth, viewHeight);
        world.drawImage(ground, -cameraX, -cameraY, null);
        world.translate(-cameraX, -cameraY);

        if (requestAccepted && onBike) {
            drawWaypointMarker(world, passengerOnBike ? destinationX : pickupX,
                    passengerOnBike ? destinationY : pickupY);
        }
        for (TrafficCar car : traffic) drawTrafficCar(world, car);
        for (Pedestrian pedestrian : pedestrians) drawPedestrian(world, pedestrian);
        if (!onBike) drawMotorbike(world, bikeX, bikeY, heading, false, false);
        if (requestAccepted && !passengerOnBike) {
            drawPerson(world, (int) passengerX, (int) passengerY, rgb(238, 184, 70), false, 0);
        }

        int actorY = (int) Math.round(onBike ? bikeY : playerY) + 10;
        boolean actorDrawn = false;
        for (Obj object : objs) {
            if (object.y < cameraY - 4 || object.y - 80 > cameraY + viewHeight
                    || object.x < cameraX - 40 || object.x > cameraX + viewWidth + 40) continue;
            if (!actorDrawn && object.y > actorY) {
                drawControlledActor(world);
                actorDrawn = true;
            }
            switch (object.kind) {
                case TREE: tree(world, object.x, object.y, object.var); break;
                case LAMP: lamp(world, object.x, object.y); break;
                case BUS: busStop(world, object.x, object.y); break;
                default: noParking(world, object.x, object.y); break;
            }
        }
        if (!actorDrawn) drawControlledActor(world);
        world.dispose();

        Graphics2D screen = (Graphics2D) graphics.create();
        screen.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        screen.drawImage(frame, 0, 0, viewWidth * scale, viewHeight * scale, null);
        drawWaypointArrow(screen, width, height);
        hud(screen, width, height);
        screen.dispose();
    }

    void drawControlledActor(Graphics2D g) {
        if (onBike) {
            drawMotorbike(g, bikeX, bikeY, heading, passengerOnBike, true);
        } else {
            int step = (int) Math.round(Math.sin(System.nanoTime() / 100_000_000.0) * 2);
            drawPerson(g, (int) playerX, (int) playerY, rgb(48, 106, 170), true, step);
        }
    }

    static void drawWaypointMarker(Graphics2D g, double x, double y) {
        int px = (int) Math.round(x), py = (int) Math.round(y);
        fo(g, new Color(255, 210, 70, 55), px - 24, py - 24, 48, 48);
        g.setColor(rgb(255, 210, 70));
        g.setStroke(new BasicStroke(3f));
        g.drawOval(px - 16, py - 16, 32, 32);
        g.drawLine(px, py - 28, px, py - 16);
    }

    void drawWaypointArrow(Graphics2D g, int width, int height) {
        if (!requestAccepted || !onBike) return;
        double targetX = passengerOnBike ? destinationX : pickupX;
        double targetY = passengerOnBike ? destinationY : pickupY;
        double angle = Math.atan2(targetY - bikeY, targetX - bikeX);
        int x = width / 2, y = 132;
        g.setColor(new Color(18, 11, 26, 220));
        g.fillRoundRect(x - 70, y - 40, 140, 80, 18, 18);
        g.setColor(rgb(255, 210, 70));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        String label = passengerOnBike ? "DROP-OFF" : "PICKUP";
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(label, x - metrics.stringWidth(label) / 2, y - 19);
        AffineTransform old = g.getTransform();
        g.translate(x, y + 9);
        g.rotate(angle + Math.PI / 2.0);
        g.fillPolygon(new int[]{0, -13, -5, 0, 5, 13}, new int[]{-19, 10, 7, 13, 7, 10}, 6);
        g.setTransform(old);
    }

    static void drawTrafficCar(Graphics2D g, TrafficCar car) {
        if (car.x < -40 || car.x > WPX + 40 || car.y < -40 || car.y > HPX + 40) return;
        AffineTransform old = g.getTransform();
        int direction = car.horizontal ? (car.direction > 0 ? 0 : 2) : (car.direction > 0 ? 1 : 3);
        g.translate((int) Math.round(car.x), (int) Math.round(car.y));
        g.rotate(direction * Math.PI / 2.0);
        rect(g, new Color(0, 0, 0, 65), -18, 7, 38, 4);
        rect(g, OUT, -19, -8, 38, 17);
        rect(g, car.body, -17, -7, 34, 14);
        rect(g, rgb(232, 238, 236), -5, -6, 12, 12);
        rect(g, rgb(48, 60, 76), -3, -5, 8, 10);
        rect(g, rgb(255, 238, 150), 15, -5, 2, 3);
        rect(g, rgb(255, 238, 150), 15, 3, 2, 3);
        rect(g, rgb(255, 72, 72), -18, -5, 2, 3);
        rect(g, rgb(255, 72, 72), -18, 3, 2, 3);
        rect(g, OUT, -12, -9, 7, 2);
        rect(g, OUT, 7, -9, 7, 2);
        rect(g, OUT, -12, 7, 7, 2);
        rect(g, OUT, 7, 7, 7, 2);
        g.setTransform(old);
    }

    static void drawPedestrian(Graphics2D g, Pedestrian pedestrian) {
        int x = (int) Math.round(pedestrian.x);
        int y = (int) Math.round(pedestrian.y);
        int step = (int) Math.round(Math.sin(pedestrian.walkCycle * 0.7) * 2);
        drawPerson(g, x, y, pedestrian.shirt, false, step);
    }

    void hud(Graphics2D g, int width, int height) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double actorX = onBike ? bikeX : playerX;
        double actorY = onBike ? bikeY : playerY;
        int tileX = (int) (actorX / T), tileY = (int) (actorY / T);
        String where = road(tileX, tileY) ? "On the road" : "Block " + (tileX / PXP + 1) + "," + (tileY / PYP + 1);
        g.setColor(new Color(0x12, 0x0b, 0x1a, 210));
        g.fillRoundRect(14, 14, 330, 92, 16, 16);
        g.setColor(new Color(0xb0, 0x7a, 0xe0));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(14, 14, 330, 92, 16, 16);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Serif", Font.BOLD, 20));
        g.drawString("Driver - " + (onBike ? "Riding" : "On foot") + " - " + where, 30, 42);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        g.setColor(new Color(255, 255, 255, 210));
        g.drawString("Move: WASD/arrows. Enter mounts / gets off. E interacts.", 30, 65);
        g.drawString("F accept. Shift boost. Wheel / Ctrl +/- zoom.", 30, 85);

        int phoneY = height - 148;
        g.setColor(new Color(18, 11, 26, 225));
        g.fillRoundRect(14, phoneY, 280, 132, 16, 16);
        g.setColor(rgb(90, 190, 220));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(14, phoneY, 280, 132, 16, 16);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        g.drawString("PHONE", 28, phoneY + 24);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        if (requestPending) {
            g.drawString("New booking from " + passengerNames[rideIndex % passengerNames.length], 28, phoneY + 48);
            g.drawString("Destination: " + destinations[rideIndex % destinations.length], 28, phoneY + 68);
            g.drawString("Press F to accept the ride.", 28, phoneY + 96);
        } else if (passengerOnBike) {
            g.drawString("Passenger is riding with you.", 28, phoneY + 48);
            g.drawString("Drop-off: " + destinations[rideIndex % destinations.length], 28, phoneY + 68);
            g.drawString(distance(bikeX, bikeY, destinationX, destinationY) < 70
                    ? "Press E to finish the ride." : "Follow the arrow to the drop-off.", 28, phoneY + 96);
        } else if (!onBike) {
            g.drawString("Booking accepted.", 28, phoneY + 48);
            g.drawString("Go to your motor; press Enter.", 28, phoneY + 68);
            g.drawString("The pickup arrow appears when riding.", 28, phoneY + 96);
        } else {
            g.drawString("Pickup: " + passengerNames[rideIndex % passengerNames.length], 28, phoneY + 48);
            g.drawString("Destination: " + destinations[rideIndex % destinations.length], 28, phoneY + 68);
            g.drawString("Follow the arrow. Press E to talk.", 28, phoneY + 96);
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        g.drawString(notice, 28, phoneY + 118);

        if (conversationActive) {
            int boxY = height - 104;
            g.setColor(new Color(18, 11, 26, 235));
            g.fillRoundRect(width / 2 - 260, boxY, 520, 82, 16, 16);
            g.setColor(rgb(255, 210, 70));
            g.drawRoundRect(width / 2 - 260, boxY, 520, 82, 16, 16);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
            g.drawString(dialogue[dialogueLine], width / 2 - 240, boxY + 34);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            g.drawString("Press E to continue", width / 2 - 240, boxY + 61);
        }

        double mapScale = 1.5;
        int mapWidth = (int) (WT * mapScale), mapHeight = (int) (HT * mapScale);
        int mapX = width - mapWidth - 20, mapY = height - mapHeight - 20;
        g.setColor(new Color(0x12, 0x0b, 0x1a, 215));
        g.fillRoundRect(mapX - 8, mapY - 8, mapWidth + 16, mapHeight + 16, 12, 12);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(mini, mapX, mapY, mapWidth, mapHeight, null);
        g.setColor(new Color(0x4c, 0xe0, 0xff));
        g.fillOval(mapX + (int) (actorX / T * mapScale) - 3, mapY + (int) (actorY / T * mapScale) - 3, 7, 7);
        g.setColor(OUT);
        g.drawOval(mapX + (int) (actorX / T * mapScale) - 3, mapY + (int) (actorY / T * mapScale) - 3, 7, 7);
        if (requestAccepted) {
            double targetX = passengerOnBike ? destinationX : pickupX;
            double targetY = passengerOnBike ? destinationY : pickupY;
            g.setColor(new Color(0xff, 0xd2, 0x5e));
            g.fillOval(mapX + (int) (targetX / T * mapScale) - 3,
                    mapY + (int) (targetY / T * mapScale) - 3, 7, 7);
        }
    }

    // ---------------------------------------------------------------- input
    static double distance(double x1, double y1, double x2, double y2) {
        return Math.hypot(x1 - x2, y1 - y2);
    }

    void mountBike() {
        onBike = true;
        playerX = bikeX;
        playerY = bikeY;
        notice = requestAccepted ? "Ride to the passenger marker." : "Press F to accept the booking.";
    }

    void dismountBike() {
        onBike = false;
        playerX = bikeX - 36;
        playerY = bikeY;
        vx = vy = 0;
        notice = "You are off the motor. Press Enter beside it to ride.";
    }

    void interact() {
        if (conversationActive) {
            dialogueLine++;
            if (dialogueLine >= dialogue.length) {
                conversationActive = false;
                passengerOnBike = true;
                notice = "Passenger aboard. Follow the arrow to the drop-off.";
            }
            return;
        }
        if (passengerOnBike) {
            if (distance(bikeX, bikeY, destinationX, destinationY) < 70) {
                rideIndex++;
                passengerOnBike = false;
                requestAccepted = false;
                requestPending = true;
                setRideRoute();
                notice = "New booking! Press F to accept.";
            } else {
                notice = "Follow the arrow to the drop-off.";
            }
            return;
        }
        if (requestAccepted && onBike && distance(bikeX, bikeY, passengerX, passengerY) < 70) {
            conversationActive = true;
            dialogueLine = 0;
            return;
        }
        if (onBike) {
            notice = "Ride to the passenger or press Enter to get off.";
        } else if (distance(playerX, playerY, bikeX, bikeY) < INTERACTION_RANGE) {
            notice = "Press Enter to ride your motor.";
        } else if (requestAccepted) {
            notice = "Go to the motor and press Enter to ride.";
        } else {
            notice = "Press F on your phone to accept the booking.";
        }
    }

    void key(KeyEvent e, boolean on) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP: case KeyEvent.VK_W: up = on; break;
            case KeyEvent.VK_DOWN: case KeyEvent.VK_S: down = on; break;
            case KeyEvent.VK_LEFT: case KeyEvent.VK_A: left = on; break;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: right = on; break;
            case KeyEvent.VK_SHIFT: boost = on; break;
            case KeyEvent.VK_R:
                if (on) {
                    bikeX = START_BIKE_X;
                    bikeY = START_BIKE_Y;
                    vx = vy = 0;
                    heading = 0;
                }
                break;
            default: break;
        }
    }

    @Override public void keyPressed(KeyEvent e) {
        if (e.isControlDown()) {
            int code = e.getKeyCode();
            if (code == KeyEvent.VK_PLUS || code == KeyEvent.VK_ADD || code == KeyEvent.VK_EQUALS) {
                setZoom(scale + 1);
                return;
            }
            if (code == KeyEvent.VK_MINUS || code == KeyEvent.VK_SUBTRACT) {
                setZoom(scale - 1);
                return;
            }
        }
        if (e.getKeyCode() == KeyEvent.VK_E) {
            if (!interactHeld) interact();
            interactHeld = true;
            return;
        }
        if (e.getKeyCode() == KeyEvent.VK_ENTER) {
            if (!enterHeld) {
                if (onBike && !passengerOnBike && !conversationActive) {
                    dismountBike();
                } else if (!onBike && distance(playerX, playerY, bikeX, bikeY) < INTERACTION_RANGE) {
                    mountBike();
                }
            }
            enterHeld = true;
            return;
        }
        if (e.getKeyCode() == KeyEvent.VK_F) {
            if (requestPending) {
                requestPending = false;
                requestAccepted = true;
                notice = "Booking accepted. Go to the motor, then follow the pickup arrow.";
            }
            return;
        }
        key(e, true);
    }

    @Override public void keyReleased(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_E) interactHeld = false;
        if (e.getKeyCode() == KeyEvent.VK_ENTER) enterHeld = false;
        key(e, false);
    }

    @Override public void keyTyped(KeyEvent e) { }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--shot")) {
            CityGUI panel = new CityGUI();
            if (args.length >= 3) {
                forceCx = Double.parseDouble(args[1]);
                forceCy = Double.parseDouble(args[2]);
            }
            if (args.length >= 6) {
                panel.bikeX = Double.parseDouble(args[3]);
                panel.bikeY = Double.parseDouble(args[4]);
                panel.heading = Integer.parseInt(args[5]);
                panel.onBike = true;
            }
            panel.setSize(1100, 760);
            BufferedImage image = new BufferedImage(1100, 760, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = image.createGraphics();
            panel.paintComponent(graphics);
            ImageIO.write(image, "png", new File(args.length >= 7 ? args[6] : "gui_preview.png"));
            System.out.println("saved preview");
            System.exit(0);
        }
        Main.main(args);
    }
}
