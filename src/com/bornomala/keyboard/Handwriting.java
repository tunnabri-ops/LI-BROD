package com.bornomala.keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Basic handwriting recognition using the $1 Unistroke Recognizer
 * algorithm (Wobbrock et al.): the drawn stroke is resampled, rotated,
 * scaled and translated, then compared with template strokes for
 * English letters, digits and common Bangla letters.
 *
 * It is a simple on-device recogniser: draw one character at a time,
 * in one stroke where possible. Pure Java so it can be unit-tested.
 */
public final class Handwriting {

    private Handwriting() { }

    private static final int NUM_POINTS = 64;
    private static final double SQUARE = 250.0;
    private static final double ANGLE_RANGE = Math.toRadians(45);
    private static final double ANGLE_PRECISION = Math.toRadians(2);

    public static final class Template {
        public final String label;
        final double[][] points; // processed template points

        Template(String label, double[][] raw) {
            this.label = label;
            this.points = process(raw);
        }
    }

    private static double[][] pts(double... xy) {
        double[][] out = new double[xy.length / 2][2];
        for (int i = 0; i < out.length; i++) {
            out[i][0] = xy[i * 2];
            out[i][1] = xy[i * 2 + 1];
        }
        return out;
    }

    // Template strokes in a 0..100 box (x right, y down). One stroke per
    // character, following the natural writing path as closely as one
    // stroke allows.
    private static final Object[][] TEMPLATE_DEFS = {
        {"a", pts(70,35, 45,25, 25,40, 25,65, 45,80, 70,70, 70,35, 70,80)},
        {"b", pts(30,10, 30,80, 30,55, 55,45, 72,58, 72,72, 52,82, 30,78)},
        {"c", pts(72,38, 50,25, 28,40, 28,65, 50,80, 72,68)},
        {"d", pts(70,35, 45,25, 25,40, 25,65, 45,80, 70,70, 70,10, 70,80)},
        {"e", pts(28,55, 70,50, 68,35, 45,25, 28,42, 28,65, 48,80, 72,70)},
        {"f", pts(68,15, 45,10, 35,30, 35,85, 35,45, 58,45)},
        {"g", pts(70,35, 45,25, 25,40, 25,65, 45,80, 70,70, 70,80, 68,95, 45,100, 28,90)},
        {"h", pts(30,10, 30,85, 30,50, 52,38, 70,50, 70,85)},
        {"i", pts(50,35, 50,80)},
        {"j", pts(65,35, 65,80, 55,95, 35,95, 28,85)},
        {"k", pts(30,10, 30,85, 68,38, 38,60, 70,85)},
        {"l", pts(45,10, 45,80, 65,82)},
        {"m", pts(22,85, 22,35, 22,55, 38,38, 50,50, 50,85, 50,55, 64,38, 78,50, 78,85)},
        {"n", pts(28,85, 28,35, 28,55, 48,38, 68,50, 68,85)},
        {"o", pts(50,25, 72,35, 75,60, 58,80, 38,80, 24,62, 26,38, 50,25)},
        {"p", pts(30,95, 30,35, 55,28, 72,42, 70,62, 50,72, 30,68)},
        {"q", pts(70,35, 45,25, 25,40, 25,65, 45,80, 70,70, 70,95, 82,100)},
        {"r", pts(30,85, 30,35, 30,55, 50,38, 68,42)},
        {"s", pts(68,35, 45,25, 30,40, 45,55, 68,62, 68,78, 42,85, 28,72)},
        {"t", pts(50,15, 50,75, 62,85, 35,48, 68,48)},
        {"u", pts(28,35, 28,68, 45,82, 68,72, 68,35, 68,85)},
        {"v", pts(25,35, 48,85, 72,35)},
        {"w", pts(18,35, 32,85, 48,45, 62,85, 78,35)},
        {"x", pts(28,35, 70,80, 70,35, 28,80)},
        {"y", pts(25,35, 48,62, 72,35, 48,62, 42,92, 28,98)},
        {"z", pts(28,35, 72,35, 30,80, 72,80)},
        {"0", pts(50,12, 72,25, 74,62, 58,88, 38,88, 24,64, 26,28, 50,12)},
        {"1", pts(38,28, 55,12, 55,88)},
        {"2", pts(30,32, 48,15, 70,28, 68,48, 30,85, 72,85)},
        {"3", pts(30,25, 58,15, 70,35, 52,50, 70,58, 68,80, 42,88, 28,75)},
        {"4", pts(62,88, 62,15, 25,62, 78,62)},
        {"5", pts(70,15, 35,15, 32,45, 58,40, 72,58, 68,80, 42,88, 28,75)},
        {"6", pts(65,20, 42,38, 30,65, 42,85, 65,82, 72,62, 55,48, 35,55)},
        {"7", pts(25,15, 75,15, 48,88)},
        {"8", pts(50,45, 32,32, 38,15, 62,15, 68,32, 50,45, 30,60, 38,85, 62,85, 70,60, 50,45)},
        {"9", pts(35,80, 58,62, 70,35, 58,15, 35,18, 28,38, 45,52, 65,45)},
        // Bangla letters (single-stroke approximations, headline first
        // where that is how the letter is normally drawn).
        {"অ", pts(20,30, 80,30, 55,30, 40,50, 40,75, 62,75, 62,50, 80,45, 80,80)},
        {"আ", pts(20,30, 70,30, 45,30, 32,52, 32,72, 52,72, 52,52, 70,48, 70,80, 85,30, 85,80)},
        {"ই", pts(20,30, 80,30, 35,30, 30,55, 48,68, 68,60, 80,42)},
        {"ক", pts(20,30, 80,30, 45,30, 35,55, 55,62, 75,50, 75,80, 55,80, 40,65)},
        {"খ", pts(20,30, 80,30, 38,30, 30,58, 52,72, 78,60, 78,80)},
        {"গ", pts(20,30, 80,30, 62,30, 50,55, 50,80, 78,80, 78,55)},
        {"চ", pts(20,30, 80,30, 40,30, 32,55, 52,70, 78,58, 78,80)},
        {"জ", pts(20,30, 80,30, 45,30, 38,52, 62,58, 78,45, 78,75, 55,85, 35,78)},
        {"ট", pts(20,30, 80,30, 50,30, 38,55, 50,78, 70,72, 68,50)},
        {"ড", pts(20,30, 80,30, 42,30, 35,58, 55,78, 75,68, 72,45)},
        {"ত", pts(20,30, 80,30, 48,30, 40,58, 58,75, 78,62, 78,80)},
        {"দ", pts(20,30, 80,30, 40,30, 35,55, 55,68, 78,55, 78,80, 45,80)},
        {"ন", pts(20,30, 80,30, 35,30, 32,62, 50,78, 72,68, 80,48, 80,80)},
        {"প", pts(20,30, 80,30, 35,30, 35,80, 35,55, 60,48, 78,60, 78,80)},
        {"ব", pts(20,30, 80,30, 38,30, 32,55, 55,65, 78,52, 78,78, 50,85, 35,75)},
        {"ম", pts(20,30, 80,30, 32,30, 30,62, 48,72, 62,58, 62,80, 80,80, 80,45)},
        {"য", pts(20,30, 80,30, 42,30, 35,55, 58,68, 80,55, 80,85, 60,95)},
        {"র", pts(20,30, 80,30, 45,30, 38,55, 60,65, 80,52, 80,80)},
        {"ল", pts(20,30, 80,30, 40,30, 35,62, 55,78, 78,65, 78,80)},
        {"শ", pts(20,30, 80,30, 35,30, 32,58, 50,72, 68,58, 80,45, 80,80)},
        {"স", pts(20,30, 80,30, 42,30, 35,52, 58,62, 78,50, 78,78, 52,85, 38,75)},
        {"হ", pts(20,30, 80,30, 40,30, 35,58, 55,70, 75,58, 80,42, 80,80, 55,80)},
    };

    private static List<Template> templates;

    public static List<Template> templates() {
        if (templates == null) {
            templates = new ArrayList<Template>();
            for (Object[] def : TEMPLATE_DEFS) {
                templates.add(new Template((String) def[0], (double[][]) def[1]));
            }
        }
        return templates;
    }

    /** Recognise a stroke given as [x,y] points. Returns best labels first. */
    public static List<String> recognize(double[][] rawPoints, int max) {
        List<String> out = new ArrayList<String>();
        if (rawPoints == null || rawPoints.length < 4) return out;
        final double[][] candidate = process(rawPoints);
        List<Template> sorted = new ArrayList<Template>(templates());
        Collections.sort(sorted, new Comparator<Template>() {
            public int compare(Template a, Template b) {
                double da = distanceAtBestAngle(candidate, a.points);
                double db = distanceAtBestAngle(candidate, b.points);
                return da < db ? -1 : (da > db ? 1 : 0);
            }
        });
        for (int i = 0; i < Math.min(max, sorted.size()); i++) {
            out.add(sorted.get(i).label);
        }
        return out;
    }

    // ---------------------------------------------------------- $1 pipeline

    private static double[][] process(double[][] points) {
        double[][] p = resample(points, NUM_POINTS);
        double angle = indicativeAngle(p);
        p = rotateBy(p, -angle);
        p = scaleTo(p, SQUARE);
        p = translateTo(p, 0, 0);
        return p;
    }

    private static double pathLength(double[][] p) {
        double d = 0;
        for (int i = 1; i < p.length; i++) {
            d += Math.hypot(p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1]);
        }
        return d;
    }

    private static double[][] resample(double[][] points, int n) {
        double interval = pathLength(points) / (n - 1);
        if (interval == 0) interval = 1;
        List<double[]> src = new ArrayList<double[]>();
        for (double[] p : points) src.add(new double[]{p[0], p[1]});
        List<double[]> out = new ArrayList<double[]>();
        out.add(src.get(0));
        double carried = 0;
        for (int i = 1; i < src.size(); i++) {
            double[] prev = src.get(i - 1);
            double[] cur = src.get(i);
            double d = Math.hypot(cur[0] - prev[0], cur[1] - prev[1]);
            if (carried + d >= interval && d > 0) {
                double t = (interval - carried) / d;
                double[] q = new double[]{
                        prev[0] + t * (cur[0] - prev[0]),
                        prev[1] + t * (cur[1] - prev[1])};
                out.add(q);
                src.add(i, q);
                carried = 0;
            } else {
                carried += d;
            }
        }
        while (out.size() < n) out.add(src.get(src.size() - 1));
        return out.subList(0, n).toArray(new double[n][]);
    }

    private static double[] centroid(double[][] p) {
        double x = 0, y = 0;
        for (double[] q : p) { x += q[0]; y += q[1]; }
        return new double[]{x / p.length, y / p.length};
    }

    private static double indicativeAngle(double[][] p) {
        double[] c = centroid(p);
        return Math.atan2(c[1] - p[0][1], c[0] - p[0][0]);
    }

    private static double[][] rotateBy(double[][] p, double angle) {
        double[] c = centroid(p);
        double cos = Math.cos(angle), sin = Math.sin(angle);
        double[][] out = new double[p.length][2];
        for (int i = 0; i < p.length; i++) {
            double dx = p[i][0] - c[0];
            double dy = p[i][1] - c[1];
            out[i][0] = dx * cos - dy * sin + c[0];
            out[i][1] = dx * sin + dy * cos + c[1];
        }
        return out;
    }

    private static double[][] scaleTo(double[][] p, double size) {
        double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE;
        double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (double[] q : p) {
            minX = Math.min(minX, q[0]); maxX = Math.max(maxX, q[0]);
            minY = Math.min(minY, q[1]); maxY = Math.max(maxY, q[1]);
        }
        double w = Math.max(1, maxX - minX);
        double h = Math.max(1, maxY - minY);
        double[][] out = new double[p.length][2];
        for (int i = 0; i < p.length; i++) {
            out[i][0] = p[i][0] * size / w;
            out[i][1] = p[i][1] * size / h;
        }
        return out;
    }

    private static double[][] translateTo(double[][] p, double x, double y) {
        double[] c = centroid(p);
        double[][] out = new double[p.length][2];
        for (int i = 0; i < p.length; i++) {
            out[i][0] = p[i][0] + x - c[0];
            out[i][1] = p[i][1] + y - c[1];
        }
        return out;
    }

    private static double pathDistance(double[][] a, double[][] b) {
        double d = 0;
        for (int i = 0; i < a.length; i++) {
            d += Math.hypot(a[i][0] - b[i][0], a[i][1] - b[i][1]);
        }
        return d / a.length;
    }

    private static double distanceAtAngle(double[][] candidate,
                                          double[][] template, double angle) {
        return pathDistance(rotateBy(candidate, angle), template);
    }

    private static double distanceAtBestAngle(double[][] candidate,
                                              double[][] template) {
        double a = -ANGLE_RANGE;
        double b = ANGLE_RANGE;
        double phi = 0.5 * (-1 + Math.sqrt(5));
        double x1 = phi * a + (1 - phi) * b;
        double f1 = distanceAtAngle(candidate, template, x1);
        double x2 = (1 - phi) * a + phi * b;
        double f2 = distanceAtAngle(candidate, template, x2);
        while (Math.abs(b - a) > ANGLE_PRECISION) {
            if (f1 < f2) {
                b = x2; x2 = x1; f2 = f1;
                x1 = phi * a + (1 - phi) * b;
                f1 = distanceAtAngle(candidate, template, x1);
            } else {
                a = x1; x1 = x2; f1 = f2;
                x2 = (1 - phi) * a + phi * b;
                f2 = distanceAtAngle(candidate, template, x2);
            }
        }
        return Math.min(f1, f2);
    }
}
