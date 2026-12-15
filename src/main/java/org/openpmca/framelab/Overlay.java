package org.openpmca.framelab;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;

/**
 * The guides and crop frame over the live view, the name of each as it changes, and the style sheet.
 * Coordinates are square pixels on a screen 480 high. Time comes in from outside, so every frame of
 * every animation can be drawn on a desktop.
 */
final class Overlay {
    static final int H = 480;
    static final long DRAW_MS = 380, LABEL_MS = 1500, SHEET_MS = 240, FLASH_MS = 180;
    static final String[] ROWS = {"Colour", "Lines", "Mask", "Turn", "Save"};
    static final int COLOUR = 0, LINES = 1, MASK = 2, TURN = 3, SAVE = 4;

    static final int INK = 0xff101210, PANEL = 0xff1a1d1a, CREAM = 0xfff1f5ee, DIM = 0xff8d968a, LIME = 0xffc6ff3d;

    int guide, crop, colour, lines = 2, mask = 2, turn;
    /** save the picture in the crop's shape when the camera can */
    boolean save = true;
    /** the camera saves this crop as such */
    boolean savedAs;
    boolean sheet;
    int row;
    /** the live view's box on the screen, or null to assume a 3:2 picture fitted in */
    float[] image;
    String error;
    int width = 854;

    private long drawnAt, guideAt = -10000, labelAt = -10000, sheetAt = -10000, shotAt = -10000;
    private int oldGuide = Guides.OFF, oldTurn;
    private final float[] box = new float[4];
    private boolean boxSet;
    private final Ink ink = new Ink();

    // ------------------------------------------------------------------ input

    void left(long now) { if (sheet) changeRow(-1, now); else guide(-1, now); }

    void right(long now) { if (sheet) changeRow(1, now); else guide(1, now); }

    void up(long now) { if (sheet) row = (row + ROWS.length - 1) % ROWS.length; else crop(-1, now); }

    void down(long now) { if (sheet) row = (row + 1) % ROWS.length; else crop(1, now); }

    void dial(int by, long now) { if (sheet) changeRow(by, now); else guide(by, now); }

    void enter(long now) { sheet = !sheet; sheetAt = now; }

    /** MENU: closes the sheet; false when there is nothing to close and the app should close */
    boolean back(long now) {
        if (!sheet) return false;
        sheet = false;
        sheetAt = now;
        return true;
    }

    void shot(long now) { shotAt = now; }

    private void guide(int by, long now) {
        oldGuide = guide;
        oldTurn = turn;
        guide = (guide + by + Guides.GUIDES.length) % Guides.GUIDES.length;
        guideAt = labelAt = now;
    }

    private void crop(int by, long now) {
        crop = (crop + by + Guides.CROPS.length) % Guides.CROPS.length;
        labelAt = now;
    }

    private void changeRow(int by, long now) {
        switch (row) {
            case COLOUR: colour = (colour + by + Guides.COLOURS.length) % Guides.COLOURS.length; break;
            case LINES: lines = Math.max(0, Math.min(Guides.OPACITY.length - 1, lines + by)); break;
            case MASK: mask = Math.max(0, Math.min(Guides.MASK.length - 1, mask + by)); break;
            case TURN:
                oldGuide = guide;
                oldTurn = turn;
                turn = (turn + by + 4) % 4;
                guideAt = now;
                break;
            default: save = !save; break;
        }
    }

    String value(int r) {
        switch (r) {
            case COLOUR: return Guides.COLOUR_NAMES[colour];
            case LINES: return Guides.OPACITY[lines] + "%";
            case MASK: return Guides.MASK[mask] == 0 ? "Off" : Guides.MASK[mask] + "%";
            case TURN: return new String[]{"Low right", "Low left", "High right", "High left"}[turn];
            default: return save ? "Crop" : "3:2";
        }
    }

    String save() { return guide + "," + crop + "," + colour + "," + lines + "," + mask + "," + turn + "," + (save ? 1 : 0); }

    void load(String s) {
        try {
            String[] p = s.split(",");
            guide = Integer.parseInt(p[0]) % Guides.GUIDES.length;
            crop = Integer.parseInt(p[1]) % Guides.CROPS.length;
            colour = Integer.parseInt(p[2]) % Guides.COLOURS.length;
            lines = Integer.parseInt(p[3]) % Guides.OPACITY.length;
            mask = Integer.parseInt(p[4]) % Guides.MASK.length;
            turn = Integer.parseInt(p[5]) % 4;
            save = "1".equals(p[6]);
        } catch (RuntimeException ignored) {}
        oldGuide = guide;
    }

    // ------------------------------------------------------------------ drawing

    boolean draw(Canvas c, long now) {
        long dt = Math.min(100, Math.max(0, now - drawnAt));
        drawnAt = now;
        c.drawColor(0, PorterDuff.Mode.CLEAR);
        float[] img = image != null ? image : Guides.fitted(width, H, 1.5f);
        float[] want = Guides.crop(img[0], img[1], img[2], img[3], Guides.ASPECTS[crop]);
        boolean moving = false;
        for (int i = 0; i < 4; i++) {
            box[i] = boxSet ? Ink.follow(box[i], want[i], dt, 60) : want[i];
            moving |= box[i] != want[i];
        }
        boxSet = true;

        int m = Guides.MASK[mask];
        if (m > 0) {                                     // outside the crop, darkened
            int shade = Ink.alpha(0xff000000, m / 100f);
            ink.fill(c, img[0], img[1], img[2], box[1], shade);
            ink.fill(c, img[0], box[3], img[2], img[3], shade);
            ink.fill(c, img[0], box[1], box[0], box[3], shade);
            ink.fill(c, box[2], box[1], img[2], box[3], shade);
        }
        int line = Ink.alpha(Guides.COLOURS[colour], Guides.OPACITY[lines] / 100f);
        if (crop != 0) ink.outline(c, box[0], box[1], box[2], box[3], 0, line, 2);

        float k = Ink.clamp((now - guideAt) / (float) DRAW_MS);
        if (k < 1) {
            moving = true;
            guideLines(c, oldGuide, oldTurn, Ink.alpha(line, 1 - Ink.ease(k * 1.6f)), 1);
        }
        guideLines(c, guide, turn, line, Ink.out(k));

        moving |= label(c, now);
        moving |= sheet(c, now);
        long flash = now - shotAt;
        if (flash >= 0 && flash < FLASH_MS) {
            ink.fill(c, 0, 0, width, H, Ink.alpha(0xff000000, 0.8f * (1 - flash / (float) FLASH_MS)));
            moving = true;
        }
        if (error != null) {
            ink.fill(c, 0, 0, width, 36, 0xe0a02820);
            ink.text(c, error, width / 2f, 24, 16, CREAM, Paint.Align.CENTER, Ink.BOLD);
        }
        return moving;
    }

    /** a guide's lines, each grown from its middle by grow (0 to 1) */
    private void guideLines(Canvas c, int g, int t, int colour, float grow) {
        if (g == Guides.OFF || (colour >>> 24) == 0) return;
        float l = box[0], top = box[1], w = box[2] - box[0], h = box[3] - box[1];
        float aspect = w / h;
        float[] s = Guides.lines(g, t, aspect);
        float width = g == Guides.CENTRE ? 2.5f : 1.6f;
        for (int i = 0; i < s.length; i += 4) {
            float x1 = l + s[i] * w, y1 = top + s[i + 1] * h, x2 = l + s[i + 2] * w, y2 = top + s[i + 3] * h;
            float mx = (x1 + x2) / 2, my = (y1 + y2) / 2;
            ink.stroke(c, mx + (x1 - mx) * grow, my + (y1 - my) * grow, mx + (x2 - mx) * grow, my + (y2 - my) * grow, colour, width);
        }
        if (g == Guides.CENTRE) ink.outline(c, l + w * 0.4f, top + h * 0.4f, l + w * 0.6f, top + h * 0.6f, 0, Ink.alpha(colour, 0.5f), 1.2f);
        if (g == Guides.SPIRAL) {
            float[] p = Guides.spiral(t, aspect);
            int last = Math.max(2, Math.round(p.length / 2 * grow)) * 2;
            ink.path.reset();
            ink.path.moveTo(l + p[0] * w, top + p[1] * h);
            for (int i = 2; i < Math.min(last, p.length); i += 2) ink.path.lineTo(l + p[i] * w, top + p[i + 1] * h);
            ink.trace(c, colour, 2.2f);
        }
    }

    /** the guide and crop names, for a moment after either changes */
    private boolean label(Canvas c, long now) {
        long age = now - labelAt;
        if (age < 0 || age >= LABEL_MS) return false;
        float a = Math.min(Ink.out(age / 160f), 1 - Ink.ease((age - LABEL_MS + 300) / 300f));
        String g = Guides.GUIDES[guide], cr = Guides.CROPS[crop];
        float gw = ink.width(g, 19, Ink.BOLD), cw = ink.width(cr, 19, Ink.BOLD);
        float w = gw + cw + 74, x = (width - w) / 2, y = H - 40 + (1 - a) * 10;
        ink.round(c, x, y - 24, x + w, y + 14, 19, Ink.alpha(0xe0101210, a));
        ink.text(c, g, x + 22, y + 2, 19, Ink.alpha(CREAM, a), Paint.Align.LEFT, Ink.BOLD);
        ink.dot(c, x + 37 + gw, y - 5, 3, Ink.alpha(DIM, a));
        ink.text(c, cr, x + 52 + gw, y + 2, 19, Ink.alpha(LIME, a), Paint.Align.LEFT, Ink.BOLD);
        if (savedAs && save && crop != 0) {
            ink.pill(c, "Saved as " + cr, width / 2f, y - 40, 13, Ink.alpha(0xe0101210, a), Ink.alpha(LIME, a));
        }
        return true;
    }

    /** colour, line strength, mask and spiral turn, sliding up from the bottom */
    private boolean sheet(Canvas c, long now) {
        float k = Ink.out((now - sheetAt) / (float) SHEET_MS);
        float a = sheet ? k : 1 - k;
        if (a <= 0) return false;
        float pw = 300, ph = 46 * ROWS.length + 28;
        float l = width - pw - 18, t = H - ph - 18 + (1 - a) * 40;
        ink.round(c, l, t, l + pw, t + ph, 22, Ink.alpha(0xf0101210, a));
        for (int i = 0; i < ROWS.length; i++) {
            float y = t + 14 + i * 46;
            boolean on = i == row;
            if (on) ink.round(c, l + 8, y, l + pw - 8, y + 42, 14, Ink.alpha(0xff262b25, a));
            ink.text(c, ROWS[i], l + 24, y + 27, 17, Ink.alpha(on ? CREAM : DIM, a), Paint.Align.LEFT, Ink.BOLD);
            String v = value(i);
            float vx = l + pw - 26;
            if (i == COLOUR) {
                ink.dot(c, vx - ink.width(v, 17, Ink.BOLD) - 16, y + 21, 7, Ink.alpha(Guides.COLOURS[colour], a));
                ink.ring(c, vx - ink.width(v, 17, Ink.BOLD) - 16, y + 21, 7, Ink.alpha(0x55ffffff, a), 1);
            }
            ink.text(c, v, vx, y + 27, 17, Ink.alpha(on ? LIME : CREAM, a), Paint.Align.RIGHT, Ink.BOLD);
            if (on) {
                chevron(c, l + pw - 16, y + 21, 1, Ink.alpha(LIME, a * 0.6f));
            }
        }
        return k < 1;
    }

    private void chevron(Canvas c, float x, float y, int dir, int colour) {
        ink.stroke(c, x - 3 * dir, y - 5, x + 2 * dir, y, colour, 2);
        ink.stroke(c, x + 2 * dir, y, x - 3 * dir, y + 5, colour, 2);
    }
}
