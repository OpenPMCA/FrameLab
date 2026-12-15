package org.openpmca.framelab;

import android.graphics.Canvas;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Host checks, no test library: run with test.sh. */
public class FrameLabTest {
    private static int checks;

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    private static boolean near(float a, float b) { return Math.abs(a - b) < 1e-3; }

    public static void main(String[] args) {
        guides();
        screens();
        System.out.println("OK " + checks + " checks");
    }

    private static void guides() {
        check(Guides.CROPS.length == Guides.ASPECTS.length && Guides.CROPS.length == Guides.SAVED.length, "crop tables line up");
        float[] t = Guides.lines(Guides.THIRDS, 0, 1.5f);
        check(t.length == 16 && near(t[0], 1 / 3f) && near(t[4], 2 / 3f), "thirds");
        float[] g = Guides.lines(Guides.GOLDEN, 0, 1.5f);
        check(near(g[0], 0.382f) && near(g[4], 0.618f), "golden ratio lines at 0.382 and 0.618");
        check(Guides.lines(Guides.OFF, 0, 1.5f).length == 0, "off draws nothing");
        for (int guide = 0; guide < Guides.GUIDES.length; guide++)
            for (int turn = 0; turn < 4; turn++)
                for (float aspect : Guides.ASPECTS) {
                    float[] l = Guides.lines(guide, turn, aspect);
                    check(l.length % 4 == 0, "whole lines");
                    for (float v : l) check(v >= -1e-4 && v <= 1 + 1e-4, "inside the crop " + Guides.GUIDES[guide]);
                }
        // triangles: the lines from the corners meet the diagonal at right angles, in pixels
        float aspect = 2.39f;
        float[] tri = Guides.lines(Guides.TRIANGLES, 0, aspect);
        float dx = (tri[2] - tri[0]) * aspect, dy = tri[3] - tri[1];
        float ex = (tri[6] - tri[4]) * aspect, ey = tri[7] - tri[5];
        check(near(dx * ex + dy * ey, 0), "perpendicular to the diagonal");
        float[] s = Guides.spiral(0, 1.5f);
        check(s.length > 40, "spiral has points");
        for (float v : s) check(v >= -1e-4 && v <= 1 + 1e-4, "spiral inside the crop");
        check(near(s[0], 0) && near(s[1], 1), "spiral starts bottom left");
        float[] mirrored = Guides.spiral(1, 1.5f);
        check(near(mirrored[0], 1), "turn mirrors it");
        float[] tall = Guides.spiral(0, 0.8f);
        check(near(tall[0], 1) && near(tall[1], 0), "upright in a tall crop");
        float[] c = Guides.crop(0, 0, 300, 200, 1);
        check(near(c[0], 50) && near(c[2], 250) && near(c[1], 0) && near(c[3], 200), "square in 3:2");
        c = Guides.crop(0, 0, 300, 200, 2.39f);
        check(near(c[2] - c[0], 300) && near((c[2] - c[0]) / (c[3] - c[1]), 2.39f), "2.39 letterbox");
        c = Guides.fitted(854, 480, 1.5f);
        check(near(c[3] - c[1], 480) && near(c[2] - c[0], 720), "3:2 fitted in a 16:9 screen");
    }

    private static void screens() {
        Graphics2D g = new BufferedImage(854, Overlay.H, BufferedImage.TYPE_INT_RGB).createGraphics();
        Canvas c = new Canvas(g);
        Overlay o = new Overlay();
        long t = 1000;
        for (int i = 0; i < Guides.GUIDES.length * Guides.CROPS.length; i++) {
            o.right(t);
            if (i % Guides.GUIDES.length == 0) o.down(t);
            for (int k = 0; k < 4; k++) o.draw(c, t += 40);
        }
        check(o.guide == 0, "guides wrap round");
        o.enter(t);
        check(o.sheet, "centre opens the sheet");
        for (int r = 0; r < Overlay.ROWS.length; r++) { o.right(t); o.down(t); o.draw(c, t += 40); }
        check(o.colour == 1 && o.lines == 3 && o.mask == 3 && o.turn == 1 && !o.save, "each row changed once");
        Overlay copy = new Overlay();
        copy.load(o.save());
        check(copy.save().equals(o.save()), "saved and loaded");
        check(o.back(t) && !o.sheet && !o.back(t), "menu closes the sheet, then exits");
        g.dispose();
    }
}
