package org.openpmca.framelab;

/**
 * Composition guides and crop frames, as lines in a unit square: x and y from 0 to 1 across the crop.
 * No Android here.
 */
public final class Guides {
    public static final String[] GUIDES = {"Thirds", "Golden ratio", "Golden spiral", "Diagonals", "Triangles", "Centre", "Grid", "Off"};
    public static final int THIRDS = 0, GOLDEN = 1, SPIRAL = 2, DIAGONALS = 3, TRIANGLES = 4, CENTRE = 5, GRID = 6, OFF = 7;

    public static final String[] CROPS = {"3:2", "1:1", "4:5", "4:3", "16:9", "2.39:1", "65:24", "9:16"};
    public static final float[] ASPECTS = {1.5f, 1, 0.8f, 4 / 3f, 16 / 9f, 2.39f, 65 / 24f, 9 / 16f};
    /** the crops a Sony body can save as such */
    public static final String[] SAVED = {"3:2", "1:1", null, "4:3", "16:9", null, null, null};

    public static final int[] COLOURS = {0xffffffff, 0xff1a1a1a, 0xffc6ff3d, 0xffff4d4d, 0xff4dd8ff};
    public static final String[] COLOUR_NAMES = {"White", "Black", "Lime", "Red", "Cyan"};
    public static final int[] OPACITY = {35, 60, 85, 100};
    public static final int[] MASK = {0, 45, 75, 92};

    static final float PHI = 1.618034f;

    private Guides() {}

    /**
     * The guide's straight lines as x1, y1, x2, y2 in the unit square, for a crop of the given shape
     * (width over height); turn flips the spiral and triangles.
     */
    public static float[] lines(int guide, int turn, float aspect) {
        switch (guide) {
            case THIRDS: return grid(1 / 3f, 2 / 3f);
            case GOLDEN: return grid(1 - 1 / PHI, 1 / PHI);
            case DIAGONALS: return new float[]{0, 0, 1, 1, 0, 1, 1, 0};
            case TRIANGLES: {
                // one diagonal, and from the other two corners the lines meeting it at right angles
                float w = aspect, ax = 0, ay = 1, bx = w, by = 0;
                float dx = bx - ax, dy = by - ay, len = dx * dx + dy * dy;
                float t1 = ((0 - ax) * dx + (0 - ay) * dy) / len, t2 = ((w - ax) * dx + (1 - ay) * dy) / len;
                float[] l = {0, 1, 1, 0, 0, 0, (ax + t1 * dx) / w, ay + t1 * dy, 1, 1, (ax + t2 * dx) / w, ay + t2 * dy};
                return (turn & 1) == 1 ? mirror(l) : l;
            }
            case CENTRE: return new float[]{0.5f, 0.44f, 0.5f, 0.56f, 0.46f, 0.5f, 0.54f, 0.5f};
            case GRID: {
                float[] out = new float[6 * 4];
                for (int i = 1; i <= 3; i++) {
                    float at = i / 4f;
                    System.arraycopy(new float[]{at, 0, at, 1, 0, at, 1, at}, 0, out, (i - 1) * 8, 8);
                }
                return out;
            }
            case SPIRAL: return orient(aspect < 1 ? transpose(spiralSquares()) : spiralSquares(), turn);
            default: return new float[0];
        }
    }

    private static float[] grid(float a, float b) { return new float[]{a, 0, a, 1, b, 0, b, 1, 0, a, 1, a, 0, b, 1, b}; }

    /** the golden spiral as a polyline x, y, x, y in the unit square, upright in a tall crop */
    public static float[] spiral(int turn, float aspect) {
        return orient(aspect < 1 ? transpose(spiralPoints()) : spiralPoints(), turn);
    }

    /** x and y swapped: a wide figure made tall */
    private static float[] transpose(float[] p) {
        float[] out = new float[p.length];
        for (int i = 0; i < p.length; i += 2) { out[i] = p[i + 1]; out[i + 1] = p[i]; }
        return out;
    }

    /** the lines that cut a golden rectangle into ever smaller squares, stretched to the unit square */
    private static float[] spiralSquares() {
        // in a rectangle phi wide and 1 high, take a square off the left, then the top, right, bottom, ...
        float l = 0, t = 0, r = PHI, b = 1;
        float[] out = new float[8 * 4];
        int n = 0;
        for (int i = 0; i < 8; i++) {
            float w = r - l, h = b - t;
            switch (i % 4) {
                case 0: { float x = l + h; out[n++] = x; out[n++] = t; out[n++] = x; out[n++] = b; l = x; break; }
                case 1: { float y = t + w; out[n++] = l; out[n++] = y; out[n++] = r; out[n++] = y; t = y; break; }
                case 2: { float x = r - h; out[n++] = x; out[n++] = t; out[n++] = x; out[n++] = b; r = x; break; }
                default: { float y = b - w; out[n++] = l; out[n++] = y; out[n++] = r; out[n++] = y; b = y; break; }
            }
        }
        for (int i = 0; i < out.length; i += 2) out[i] /= PHI;
        return out;
    }

    private static float[] spiralPoints() {
        float l = 0, t = 0, r = PHI, b = 1;
        int per = 12, turns = 9;
        float[] out = new float[(turns * per + 1) * 2];
        int n = 0;
        for (int i = 0; i < turns; i++) {
            float w = r - l, h = b - t, cx, cy, rad, from;
            switch (i % 4) {
                case 0: rad = h; cx = l + h; cy = b; from = 180; l += h; break;        // left square, arc from bottom-left up
                case 1: rad = w; cx = l; cy = t + w; from = 270; t += w; break;
                case 2: rad = h; cx = r - h; cy = t; from = 0; r -= h; break;
                default: rad = w; cx = r; cy = b - w; from = 90; b -= w; break;
            }
            for (int k = (i == 0 ? 0 : 1); k <= per; k++) {
                double a = Math.toRadians(from + 90.0 * k / per);
                out[n++] = (float) (cx + rad * Math.cos(a)) / PHI;
                out[n++] = (float) (cy + rad * Math.sin(a));
            }
        }
        float[] trimmed = new float[n];
        System.arraycopy(out, 0, trimmed, 0, n);
        return trimmed;
    }

    /** turn 0 to 3: as drawn, mirrored, upside down, both */
    private static float[] orient(float[] p, int turn) {
        float[] out = p.clone();
        for (int i = 0; i < out.length; i += 2) {
            if ((turn & 1) == 1) out[i] = 1 - out[i];
            if ((turn & 2) == 2) out[i + 1] = 1 - out[i + 1];
        }
        return out;
    }

    private static float[] mirror(float[] p) { return orient(p, 1); }

    /** the largest box of the crop's shape centred in the image, as left, top, right, bottom */
    public static float[] crop(float l, float t, float r, float b, float aspect) {
        float w = r - l, h = b - t;
        float cw = Math.min(w, h * aspect), ch = cw / aspect;
        float x = (l + r - cw) / 2, y = (t + b - ch) / 2;
        return new float[]{x, y, x + cw, y + ch};
    }

    /** the image's box on a screen of the given size, when the camera does not say: a 3:2 picture fitted in */
    public static float[] fitted(float width, float height, float aspect) {
        return crop(0, 0, width, height, aspect);
    }
}
