package habalhabaladventure;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** 45-degree camera view of a two-district city in a dark, occult-cute style. Original art. */
public class CityView {
    static final int W = 1300, H = 1050;
    static final int N = 22, M = 14;                 // grid size
    static final double TW = 64;                     // tile width in pixels
    static final double TH = TW * Math.sqrt(0.5);    // 45-degree pitch squashes depth
    static final double ZU = 46;                     // pixels per height unit
    static final double OX = 60 + M * TW / 2, OY = 150;
    static final Color OUT = new Color(0x12, 0x0b, 0x1a);
    static Graphics2D g;
    static Random rnd = new Random(666);

    static Point2D P(double x, double y, double z) {
        return new Point2D.Double(OX + (x - y) * TW / 2, OY + (x + y) * TH / 2 - z * ZU);
    }

    static boolean isRoadRow(int y) { return y == 3 || y == 7 || y == 11; }
    static boolean isRoadCol(int x) { return x == 3 || x == 7 || x == 14 || x == 18; }
    static boolean isWater(int x, int y) { return (x == 10 || x == 11) && !(y == 7 || y == 3); }
    static boolean isRoad(int x, int y) { return isRoadRow(y) || (isRoadCol(x)) || ((x == 10 || x == 11) && (y == 7 || y == 3)); }

    static Color shade(Color c, double f) {
        return new Color(Math.min(255, (int) (c.getRed() * f)), Math.min(255, (int) (c.getGreen() * f)), Math.min(255, (int) (c.getBlue() * f)));
    }

    static void poly(Color fill, Point2D... pts) {
        Path2D path = new Path2D.Double();
        for (int i = 0; i < pts.length; i++) {
            if (i == 0) path.moveTo(pts[i].getX(), pts[i].getY()); else path.lineTo(pts[i].getX(), pts[i].getY());
        }
        path.closePath();
        g.setColor(fill); g.fill(path);
        g.setColor(OUT); g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(path);
    }

    static void box(double x, double y, double z0, double w, double d, double z1, Color base) {
        poly(shade(base, 0.62), P(x, y + d, z0), P(x + w, y + d, z0), P(x + w, y + d, z1), P(x, y + d, z1)); // +y face
        poly(shade(base, 0.42), P(x + w, y, z0), P(x + w, y + d, z0), P(x + w, y + d, z1), P(x + w, y, z1)); // +x face
        poly(base, P(x, y, z1), P(x + w, y, z1), P(x + w, y + d, z1), P(x, y + d, z1));                      // top
    }

    static void windows(double x, double y, double w, double d, double h) {
        Color glow = new Color(0xff, 0xd2, 0x5e);
        int rows = Math.max(1, (int) (h / 0.55));
        for (int r = 0; r < rows; r++) {
            double zc = 0.25 + r * 0.5;
            if (zc + 0.25 > h - 0.05) break;
            for (int c = 0; c < 2; c++) {
                if (rnd.nextDouble() < 0.3) continue;
                double u = x + w * (0.2 + 0.45 * c);
                poly(glow, P(u, y + d, zc), P(u + w * 0.22, y + d, zc), P(u + w * 0.22, y + d, zc + 0.25), P(u, y + d, zc + 0.25));
            }
            for (int c = 0; c < 2; c++) {
                if (rnd.nextDouble() < 0.4) continue;
                double v = y + d * (0.2 + 0.45 * c);
                poly(shade(glow, 0.8), P(x + w, v, zc), P(x + w, v + d * 0.22, zc), P(x + w, v + d * 0.22, zc + 0.25), P(x + w, v, zc + 0.25));
            }
        }
    }

    static void building(int tx, int ty, boolean districtA) {
        Color[] pa = {new Color(0x7a, 0x4a, 0xa8), new Color(0x9b, 0x5c, 0xb8), new Color(0x5e, 0x4a, 0x9c), new Color(0xb0, 0x5a, 0x9a)};
        Color[] pb = {new Color(0xc2, 0x4a, 0x3c), new Color(0xd9, 0x7a, 0x3a), new Color(0xa8, 0x3a, 0x4a), new Color(0x3e, 0x8a, 0x8c)};
        Color base = (districtA ? pa : pb)[rnd.nextInt(4)];
        double h = 0.5 + rnd.nextDouble() * 1.2;
        double x = tx + 0.1, y = ty + 0.1, w = 0.8, d = 0.8;
        box(x, y, 0, w, d, h, base);
        windows(x, y, w, d, h);
        if (rnd.nextDouble() < 0.4) { // pointed roof
            double rh = 0.4 + rnd.nextDouble() * 0.3;
            Color roof = districtA ? new Color(0x2e, 0x1f, 0x4a) : new Color(0x4a, 0x1f, 0x2a);
            Point2D apex = P(x + w / 2, y + d / 2, h + rh);
            poly(shade(roof, 1.2), P(x - 0.05, y + d + 0.05, h), P(x + w + 0.05, y + d + 0.05, h), apex);
            poly(shade(roof, 0.8), P(x + w + 0.05, y - 0.05, h), P(x + w + 0.05, y + d + 0.05, h), apex);
        } else {
            box(x + 0.1, y + 0.1, h, 0.25, 0.25, h + 0.25, shade(base, 0.9)); // chimney
        }
    }

    static void tree(int tx, int ty) {
        double cx = tx + 0.5, cy = ty + 0.5;
        box(cx - 0.06, cy - 0.06, 0, 0.12, 0.12, 0.35, new Color(0x4a, 0x2e, 0x2e));
        Color leaf = new Color(0x2f, 0x6b, 0x5a);
        for (int i = 0; i < 3; i++) {
            double z = 0.3 + i * 0.35, r = 0.34 - i * 0.08;
            poly(shade(leaf, 0.7), P(cx - r, cy + r, z), P(cx + r, cy + r, z), P(cx, cy, z + 0.55));
            poly(shade(leaf, 0.5), P(cx + r, cy - r, z), P(cx + r, cy + r, z), P(cx, cy, z + 0.55));
        }
    }

    static void lamp(double x, double y) {
        box(x, y, 0, 0.06, 0.06, 0.7, new Color(0x2a, 0x22, 0x33));
        Point2D top = P(x + 0.03, y + 0.03, 0.78);
        g.setColor(new Color(255, 200, 90, 70)); g.fill(new Ellipse2D.Double(top.getX() - 18, top.getY() - 18, 36, 36));
        g.setColor(new Color(0xff, 0xd2, 0x5e)); g.fill(new Ellipse2D.Double(top.getX() - 5, top.getY() - 5, 10, 10));
    }

    static boolean road(int x, int y) {
        return x >= 0 && y >= 0 && x < N && y < M && isRoad(x, y) && !isWater(x, y);
    }

    static void fillQuad(Color c, Point2D a, Point2D b, Point2D d, Point2D e) {
        Path2D p = new Path2D.Double();
        p.moveTo(a.getX(), a.getY()); p.lineTo(b.getX(), b.getY()); p.lineTo(d.getX(), d.getY()); p.lineTo(e.getX(), e.getY());
        p.closePath();
        g.setColor(c); g.fill(p);
    }

    /** Procedural floor: grass speckles, sidewalks beside roads, crosswalks at intersections. */
    static void ground(int x, int y) {
        groundTile(x, y);
        if (isWater(x, y)) return;
        if (!isRoad(x, y)) {
            Random tr = new Random(x * 131L + y * 7L);
            for (int i = 0; i < 5; i++) {
                Point2D q = P(x + 0.1 + tr.nextDouble() * 0.8, y + 0.1 + tr.nextDouble() * 0.8, 0);
                g.setColor(new Color(255, 255, 255, 25 + tr.nextInt(25)));
                g.fill(new Ellipse2D.Double(q.getX(), q.getY(), 3, 2));
            }
            Color sw = new Color(0x8a, 0x7c, 0x9e);
            double s = 0.16;
            if (road(x, y - 1)) fillQuad(sw, P(x, y, 0), P(x + 1, y, 0), P(x + 1, y + s, 0), P(x, y + s, 0));
            if (road(x, y + 1)) fillQuad(sw, P(x, y + 1 - s, 0), P(x + 1, y + 1 - s, 0), P(x + 1, y + 1, 0), P(x, y + 1, 0));
            if (road(x - 1, y)) fillQuad(sw, P(x, y, 0), P(x + s, y, 0), P(x + s, y + 1, 0), P(x, y + 1, 0));
            if (road(x + 1, y)) fillQuad(sw, P(x + 1 - s, y, 0), P(x + 1, y, 0), P(x + 1, y + 1, 0), P(x + 1 - s, y + 1, 0));
        } else if (isRoadRow(y) && isRoadCol(x)) {
            // intersection: repaint asphalt, then zebra crossings on all four sides
            poly(new Color(0x3b, 0x33, 0x47), P(x, y, 0), P(x + 1, y, 0), P(x + 1, y + 1, 0), P(x, y + 1, 0));
            Color z = new Color(0xe8, 0xe0, 0xd0);
            for (int i = 0; i < 4; i++) {
                double t = 0.12 + i * 0.22;
                fillQuad(z, P(x + t, y + 0.04, 0), P(x + t + 0.12, y + 0.04, 0), P(x + t + 0.12, y + 0.2, 0), P(x + t, y + 0.2, 0));
                fillQuad(z, P(x + t, y + 0.8, 0), P(x + t + 0.12, y + 0.8, 0), P(x + t + 0.12, y + 0.96, 0), P(x + t, y + 0.96, 0));
                fillQuad(z, P(x + 0.04, y + t, 0), P(x + 0.2, y + t, 0), P(x + 0.2, y + t + 0.12, 0), P(x + 0.04, y + t + 0.12, 0));
                fillQuad(z, P(x + 0.8, y + t, 0), P(x + 0.96, y + t, 0), P(x + 0.96, y + t + 0.12, 0), P(x + 0.8, y + t + 0.12, 0));
            }
        }
    }

    static void groundTile(int x, int y) {
        Color c;
        if (isWater(x, y)) c = new Color(0x2b, 0x4a, 0x7a);
        else if (isRoad(x, y)) c = new Color(0x3b, 0x33, 0x47);
        else c = (x < 10) ? new Color(0x34, 0x28, 0x4a) : new Color(0x45, 0x2a, 0x34);
        poly(c, P(x, y, 0), P(x + 1, y, 0), P(x + 1, y + 1, 0), P(x, y + 1, 0));
        if (isRoad(x, y) && !isWater(x, y)) { // dashed centre line
            g.setColor(new Color(0xd8, 0xc8, 0x8a));
            g.setStroke(new BasicStroke(2f));
            if (isRoadRow(y)) {
                Point2D a = P(x + 0.3, y + 0.5, 0), b = P(x + 0.7, y + 0.5, 0);
                g.draw(new Line2D.Double(a, b));
            } else if (isRoadCol(x)) {
                Point2D a = P(x + 0.5, y + 0.3, 0), b = P(x + 0.5, y + 0.7, 0);
                g.draw(new Line2D.Double(a, b));
            }
        }
        if (isWater(x, y)) { // ripples
            g.setColor(new Color(255, 255, 255, 60)); g.setStroke(new BasicStroke(1.5f));
            Point2D a = P(x + 0.25, y + 0.5, 0), b = P(x + 0.65, y + 0.5, 0);
            g.draw(new Line2D.Double(a, b));
        }
    }

    // The driver: an original little horned-ear creature in a car, heading +x
    static void car(double cx, double cy) {
        double x0 = cx - 0.45, y0 = cy - 0.25;
        Color body = new Color(0xe0, 0x3b, 0x4f);
        // wheels
        g.setColor(OUT);
        for (double wx : new double[]{x0 + 0.15, x0 + 0.65})
            for (double wy : new double[]{y0 + 0.5, y0}) {
                Point2D p = P(wx, wy, 0.08);
                g.fill(new Ellipse2D.Double(p.getX() - 8, p.getY() - 7, 16, 14));
            }
        box(x0, y0, 0.1, 0.9, 0.5, 0.38, body);
        box(x0 + 0.3, y0 + 0.04, 0.38, 0.42, 0.42, 0.7, new Color(0xf2, 0x7a, 0x86));
        // windshield glass on the +x face
        poly(new Color(0x9a, 0xd8, 0xe8), P(x0 + 0.72, y0 + 0.08, 0.44), P(x0 + 0.72, y0 + 0.42, 0.44),
                P(x0 + 0.72, y0 + 0.42, 0.66), P(x0 + 0.72, y0 + 0.08, 0.66));
        // headlights
        for (double hy : new double[]{y0 + 0.08, y0 + 0.4}) {
            Point2D p = P(x0 + 0.9, hy, 0.28);
            g.setColor(new Color(255, 240, 150, 90)); g.fill(new Ellipse2D.Double(p.getX() - 12, p.getY() - 10, 24, 20));
            g.setColor(new Color(0xff, 0xf0, 0x96)); g.fill(new Ellipse2D.Double(p.getX() - 4, p.getY() - 3, 8, 6));
        }
        // driver head
        Point2D h = P(x0 + 0.52, y0 + 0.25, 0.7);
        g.setColor(OUT);
        g.fill(new Ellipse2D.Double(h.getX() - 12, h.getY() - 19, 24, 22));
        Path2D ears = new Path2D.Double();
        ears.moveTo(h.getX() - 11, h.getY() - 12); ears.lineTo(h.getX() - 14, h.getY() - 28); ears.lineTo(h.getX() - 3, h.getY() - 18);
        ears.moveTo(h.getX() + 11, h.getY() - 12); ears.lineTo(h.getX() + 14, h.getY() - 28); ears.lineTo(h.getX() + 3, h.getY() - 18);
        g.fill(ears);
        g.setColor(new Color(0xf4, 0xea, 0xe0)); g.fill(new Ellipse2D.Double(h.getX() - 10, h.getY() - 17, 20, 18));
        g.setColor(OUT);
        g.fill(new Ellipse2D.Double(h.getX() - 5, h.getY() - 11, 3.5, 5));
        g.fill(new Ellipse2D.Double(h.getX() + 2, h.getY() - 11, 3.5, 5));
        g.setColor(new Color(0xe0, 0x3b, 0x4f)); g.fillRect((int) h.getX() - 9, (int) h.getY() - 2, 18, 4); // scarf
    }

    static void banner(String text, Point2D at, Color c) {
        g.setFont(new Font("Serif", Font.BOLD, 26));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(text);
        RoundRectangle2D r = new RoundRectangle2D.Double(at.getX() - tw / 2.0 - 16, at.getY() - 30, tw + 32, 44, 14, 14);
        g.setColor(new Color(0x12, 0x0b, 0x1a, 220)); g.fill(r);
        g.setColor(c); g.setStroke(new BasicStroke(3f)); g.draw(r);
        g.drawString(text, (float) (at.getX() - tw / 2.0), (float) at.getY());
    }

    public static void main(String[] args) throws Exception {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setPaint(new GradientPaint(0, 0, new Color(0x0e, 0x08, 0x1c), 0, H, new Color(0x3a, 0x1a, 0x3e)));
        g.fillRect(0, 0, W, H);
        for (int i = 0; i < 90; i++) { // stars
            g.setColor(new Color(255, 255, 255, 80 + rnd.nextInt(150)));
            int s = 1 + rnd.nextInt(2);
            g.fillOval(rnd.nextInt(W), rnd.nextInt(260), s, s);
        }
        g.setColor(new Color(0xf4, 0xea, 0xc0)); g.fillOval(1120, 60, 70, 70); // moon
        g.setColor(new Color(0x0e, 0x08, 0x1c)); g.fillOval(1140, 52, 62, 62);

        // solid ground slab: grass lip on top, dirt and rock below, drawn from code
        double depth = 0.7, lip = 0.15;
        Color dirt = new Color(0x5a, 0x3a, 0x3e), grass = new Color(0x3d, 0x6b, 0x4f);
        // +y face (front-left)
        poly(shade(dirt, 0.8), P(0, M, -lip), P(N, M, -lip), P(N, M, -depth), P(0, M, -depth));
        poly(shade(grass, 0.8), P(0, M, 0), P(N, M, 0), P(N, M, -lip), P(0, M, -lip));
        // +x face (front-right)
        poly(shade(dirt, 0.55), P(N, 0, -lip), P(N, M, -lip), P(N, M, -depth), P(N, 0, -depth));
        poly(shade(grass, 0.55), P(N, 0, 0), P(N, M, 0), P(N, M, -lip), P(N, 0, -lip));
        // rock strata lines on the slab sides
        g.setColor(new Color(0, 0, 0, 60)); g.setStroke(new BasicStroke(1.5f));
        for (int i = 1; i < N; i++) g.draw(new Line2D.Double(P(i, M, -lip), P(i, M, -depth - 0.0)));
        for (int i = 1; i < M; i++) g.draw(new Line2D.Double(P(N, i, -lip), P(N, i, -depth)));

        for (int y = 0; y < M; y++) for (int x = 0; x < N; x++) ground(x, y);

        for (int s = 0; s <= N + M - 2; s++) {
            for (int x = 0; x < N; x++) {
                int y = s - x;
                if (y < 0 || y >= M) continue;
                if (!isRoad(x, y) && !isWater(x, y)) {
                    double r = rnd.nextDouble();
                    boolean a = x < 10;
                    if (y >= 12 && x >= 4 && x <= 7) { /* keep the driver's view clear */ }
                    else if (r < 0.12) tree(x, y);
                    else if (r < 0.18) { /* empty lot */ }
                    else building(x, y, a);
                } else if (isRoad(x, y) && !isWater(x, y) && (x + y) % 5 == 0 && isRoadRow(y)) {
                    lamp(x + 0.1, y + 0.05);
                }
                if (x == 5 && y == 11) car(5.5, 11.5);
            }
        }

        // marker above the driver's car
        Point2D mk = P(5.5, 11.5, 1.6);
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(mk.getX(), mk.getY() + 16); arrow.lineTo(mk.getX() - 12, mk.getY()); arrow.lineTo(mk.getX() + 12, mk.getY());
        arrow.closePath();
        g.setColor(new Color(0xff, 0xd2, 0x5e)); g.fill(arrow);
        g.setColor(OUT); g.setStroke(new BasicStroke(2f)); g.draw(arrow);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.setColor(Color.WHITE); g.drawString("DRIVER", (float) mk.getX() - 25, (float) mk.getY() - 6);

        banner("HOLLOW TOWN",P(4, -0.5, 1.2), new Color(0xb0, 0x7a, 0xe0));
        banner("EMBER DOCKS", P(17, -0.5, 1.2), new Color(0xf0, 0x8a, 0x4a));

        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(new Color(255, 255, 255, 140));
        g.drawString("45° camera view  |  2 districts  |  Java2D", 24, H - 20);

        ImageIO.write(img, "png", new File("city_view.png"));
        System.out.println("saved city_view.png");
    }
}
