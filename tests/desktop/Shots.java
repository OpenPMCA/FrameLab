package org.openpmca.framelab;

import android.graphics.Canvas;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Draws FrameLab's screens on a desktop, over a drawn scene standing in for the live view. */
public class Shots {
    private static final int W = 854;

    /** a park at golden hour with someone in it */
    static BufferedImage scene() {
        BufferedImage i = new BufferedImage(W, Overlay.H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = i.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(0x6f9fd8), 0, 300, new Color(0xf6c89a)));
        g.fillRect(0, 0, W, Overlay.H);
        g.setColor(new Color(0xfff1c8));
        g.fill(new Ellipse2D.Float(600, 150, 90, 90));
        g.setColor(new Color(0x5f7f5a));
        Path2D.Float hill = new Path2D.Float();
        hill.moveTo(0, 330); hill.curveTo(200, 260, 420, 300, 560, 280); hill.curveTo(700, 260, 800, 300, W, 290);
        hill.lineTo(W, Overlay.H); hill.lineTo(0, Overlay.H); hill.closePath();
        g.fill(hill);
        g.setColor(new Color(0x3e5a3c));
        g.fillRect(0, 380, W, 100);
        g.setColor(new Color(0x2b2724));
        g.fill(new Ellipse2D.Float(330, 150, 80, 92));
        Path2D.Float body = new Path2D.Float();
        body.moveTo(270, 480); body.curveTo(270, 300, 300, 250, 370, 250); body.curveTo(440, 250, 470, 300, 470, 480);
        body.closePath();
        g.setColor(new Color(0xc0533f));
        g.fill(body);
        g.dispose();
        return i;
    }

    private static void save(Overlay o, BufferedImage live, long now, File to) throws Exception {
        BufferedImage out = new BufferedImage(W, Overlay.H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(live, 0, 0, null);
        o.draw(new Canvas(g), now);
        g.dispose();
        ImageIO.write(out, "png", to);
    }

    public static void all(File dir, File icon) throws Exception {
        dir.mkdirs();
        BufferedImage live = scene();
        Overlay o = new Overlay();
        o.width = W;
        o.image = new float[]{107, 0, 747, 427};
        long t = 10000;
        save(o, live, t, new File(dir, "thirds.png"));
        o.right(t); o.right(t); o.down(t); o.down(t);
        save(o, live, t + 150, new File(dir, "drawing.png"));
        save(o, live, t + 900, new File(dir, "spiral-45.png"));
        t += 3000;
        o.right(t); o.right(t); o.down(t); o.down(t); o.down(t);
        save(o, live, t + 3000, new File(dir, "triangles-239.png"));
        t += 4000;
        o.up(t); o.up(t); o.up(t); o.up(t);
        o.savedAs = true;
        save(o, live, t + 600, new File(dir, "square-saved.png"));
        t += 3000;
        o.left(t); o.left(t); o.left(t);
        o.enter(t);
        o.colour = 2;
        o.row = 3;
        save(o, live, t + 3000, new File(dir, "sheet.png"));

        BufferedImage i = new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = i.createGraphics();
        Canvas c = new Canvas(g);
        Ink ink = new Ink();
        ink.round(c, 2, 2, 46, 46, 12, Overlay.INK);
        float[] p = Guides.spiral(0, 1.5f);
        ink.path.reset();
        ink.path.moveTo(7 + p[0] * 34, 12 + p[1] * 24);
        for (int k = 2; k < p.length; k += 2) ink.path.lineTo(7 + p[k] * 34, 12 + p[k + 1] * 24);
        ink.trace(c, Overlay.LIME, 2.4f);
        ink.outline(c, 7, 12, 41, 36, 2, 0x99ffffff, 1.4f);
        g.dispose();
        ImageIO.write(i, "png", icon);
    }
}
