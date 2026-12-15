package org.openpmca.framelab;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.FrameLayout;

import java.util.List;

/** Connects the keys and the camera to {@link Overlay}; the shutter works as usual underneath. */
public class MainActivity extends Activity implements SurfaceHolder.Callback {
    private static final String TAG = "FrameLab";
    private static final int STUCK_MS = 6000;

    private final Overlay ui = new Overlay();
    private final Handler main = new Handler();
    private Sony sony;
    private View view;
    private SurfaceView live;
    private boolean surfaceReady, shutterHeld;
    private long exposingSince;
    private float aspect;
    private int[] videoRect;
    private String savedAspect;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        sony = new Sony(getPreferences(MODE_PRIVATE));
        ui.load(getPreferences(MODE_PRIVATE).getString("overlay", ""));
        FrameLayout root = new FrameLayout(this);
        live = new SurfaceView(this);
        live.getHolder().setType(SurfaceHolder.SURFACE_TYPE_PUSH_BUFFERS);
        live.getHolder().addCallback(this);
        root.addView(live);
        view = new OverlayView(this);
        root.addView(view);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        aspect = Sony.displayAspect();
        Sony.announce(this, getClass());
        openCamera();
        view.invalidate();
    }

    @Override
    protected void onPause() {
        main.removeCallbacksAndMessages(null);
        getPreferences(MODE_PRIVATE).edit().putString("overlay", ui.save()).commit();
        sony.close();
        savedAspect = null;
        super.onPause();
    }

    private void openCamera() {
        if (sony.isOpen()) return;
        try {
            sony.open();
            sony.listen("ShutterListener", new Sony.Heard() {
                public void heard(String m, Object[] a) {
                    main.post(new Runnable() {
                        public void run() {
                            exposingSince = 0;
                            if (!shutterHeld) sony.shutterDone();
                        }
                    });
                }
            });
            ui.error = null;
            startPreview();
            shape();
        } catch (Throwable t) {
            Log.e(TAG, "camera did not open", t);
            ui.error = "Camera unavailable";
        }
    }

    private void startPreview() {
        if (!surfaceReady || !sony.isOpen()) return;
        try {
            sony.preview(live.getHolder());
        } catch (Exception e) {
            Log.w(TAG, "preview", e);
            main.postDelayed(new Runnable() { public void run() { startPreview(); } }, 250);
        }
    }

    public void surfaceCreated(SurfaceHolder holder) { surfaceReady = true; startPreview(); }
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}
    public void surfaceDestroyed(SurfaceHolder holder) { surfaceReady = false; }

    /** the picture saved in the crop's shape when the camera can, else 3:2; then where the live view sits */
    private void shape() {
        if (!sony.isOpen()) return;
        String want = ui.save ? Guides.SAVED[ui.crop] : null;
        Object supported = sony.read("getSupportedImageAspectRatios", null);
        boolean can = want != null && supported instanceof List && ((List<?>) supported).contains(want);
        String target = can ? want : "3:2";
        if (!target.equals(savedAspect)) {
            sony.modify("setImageAspectRatio", target);
            savedAspect = target;
        }
        ui.savedAs = can;
        main.postDelayed(new Runnable() {                // the live view settles into its new shape
            public void run() { videoRect = Sony.videoRect(); view.invalidate(); }
        }, 300);
    }

    private final class OverlayView extends View {
        OverlayView(Context context) { super(context); }

        @Override
        protected void onDraw(Canvas canvas) {
            float shape = aspect > 0 ? aspect : getWidth() / (float) getHeight();
            ui.width = Math.round(Overlay.H * shape);
            if (videoRect != null && videoRect[2] > videoRect[0] && getWidth() > 0) {
                float sx = ui.width / (float) getWidth(), sy = Overlay.H / (float) getHeight();
                ui.image = new float[]{videoRect[0] * sx, videoRect[1] * sy, videoRect[2] * sx, videoRect[3] * sy};
            }
            canvas.save();
            canvas.scale(getWidth() / (float) ui.width, getHeight() / (float) Overlay.H);
            boolean moving = ui.draw(canvas, SystemClock.uptimeMillis());
            canvas.restore();
            if (moving) invalidate();
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        long now = SystemClock.uptimeMillis();
        boolean exposing = exposingSince != 0 && now - exposingSince < STUCK_MS;
        boolean repeat = event.getRepeatCount() > 0;
        int code = event.getScanCode();
        int dial = Sony.dial(code);
        int crop = ui.crop;
        boolean save = ui.save;
        if (dial != 0) ui.dial(dial, now);
        else switch (code) {
            case Sony.LEFT: ui.left(now); break;
            case Sony.RIGHT: ui.right(now); break;
            case Sony.UP: ui.up(now); break;
            case Sony.DOWN: ui.down(now); break;
            case Sony.CENTRE: if (!repeat) ui.enter(now); break;
            case Sony.MENU: case Sony.SK1: case Sony.TRASH: case Sony.SK2:
                if (!repeat && !exposing && !ui.back(now)) finish();
                break;
            case Sony.HALF: if (!repeat && sony.isOpen()) sony.focus(); break;
            case Sony.FULL:
                if (!repeat && !exposing && sony.isOpen()) {
                    shutterHeld = true;
                    if (sony.shoot()) { exposingSince = now; ui.shot(now); }
                }
                break;
            default: return super.onKeyDown(keyCode, event);
        }
        if (crop != ui.crop || save != ui.save) shape();
        view.invalidate();
        return true;
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        int code = event.getScanCode();
        switch (code) {
            case Sony.HALF: if (sony.isOpen()) sony.unfocus(); return true;
            case Sony.FULL:
                if (shutterHeld && sony.isOpen()) sony.shutterDone();
                shutterHeld = false;
                return true;
            case Sony.LEFT: case Sony.RIGHT: case Sony.UP: case Sony.DOWN: case Sony.CENTRE: case Sony.MENU:
            case Sony.SK1: case Sony.TRASH: case Sony.SK2: case Sony.PLAY:
                return true;
            default: return Sony.dial(code) != 0 || super.onKeyUp(keyCode, event);
        }
    }

    @Override
    public void onBackPressed() {
        if (!ui.back(SystemClock.uptimeMillis())) finish();
        view.invalidate();
    }
}
