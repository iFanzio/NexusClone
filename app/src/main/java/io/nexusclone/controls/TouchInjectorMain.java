package io.nexusclone.controls;

import android.annotation.SuppressLint;
import android.hardware.input.InputManager;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.MotionEvent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;

/**
 * Privileged persistent input daemon launched via `app_process` under Root (su) or Shizuku.
 * Directly injects MotionEvent / KeyEvent with InputEvent.setDisplayId(displayId) into
 * InputManager.getInstance().injectInputEvent(), working reliably on Android 10-16 VirtualDisplays.
 *
 * Protocol (one command per line on stdin):
 *   tap <displayId> <x> <y>
 *   swipe <displayId> <x1> <y1> <x2> <y2> <durationMs>
 *   key <displayId> <keyCode>
 */
@SuppressLint({"BlockedPrivateApi", "PrivateApi", "DiscouragedPrivateApi"})
public final class TouchInjectorMain {
    private static InputManager sInputManager;
    private static Method sInjectMethod;
    private static Method sSetDisplayIdMethod;

    public static void main(String[] args) {
        try {
            Method getInstance = InputManager.class.getDeclaredMethod("getInstance");
            getInstance.setAccessible(true);
            sInputManager = (InputManager) getInstance.invoke(null);

            sInjectMethod = InputManager.class.getDeclaredMethod(
                "injectInputEvent", InputEvent.class, int.class
            );
            sInjectMethod.setAccessible(true);

            try {
                sSetDisplayIdMethod = InputEvent.class.getDeclaredMethod("setDisplayId", int.class);
                sSetDisplayIdMethod.setAccessible(true);
            } catch (Throwable ignored) {
                sSetDisplayIdMethod = null;
            }

            System.out.println("READY");
            System.out.flush();

            BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split("\\s+");
                try {
                    String cmd = parts[0];
                    if ("tap".equals(cmd) && parts.length >= 4) {
                        int d = Integer.parseInt(parts[1]);
                        float x = Float.parseFloat(parts[2]);
                        float y = Float.parseFloat(parts[3]);
                        injectTap(d, x, y);
                    } else if ("swipe".equals(cmd) && parts.length >= 7) {
                        int d = Integer.parseInt(parts[1]);
                        float x1 = Float.parseFloat(parts[2]);
                        float y1 = Float.parseFloat(parts[3]);
                        float x2 = Float.parseFloat(parts[4]);
                        float y2 = Float.parseFloat(parts[5]);
                        long dur = Long.parseLong(parts[6]);
                        injectSwipe(d, x1, y1, x2, y2, dur);
                    } else if ("key".equals(cmd) && parts.length >= 3) {
                        int d = Integer.parseInt(parts[1]);
                        int code = Integer.parseInt(parts[2]);
                        injectKey(d, code);
                    }
                } catch (Throwable t) {
                    System.err.println("ERR: " + t.getMessage());
                }
            }
        } catch (Throwable t) {
            t.printStackTrace(System.err);
            System.exit(1);
        }
    }

    private static void applyDisplayId(InputEvent event, int displayId) {
        if (sSetDisplayIdMethod != null && displayId >= 0) {
            try {
                sSetDisplayIdMethod.invoke(event, displayId);
            } catch (Throwable ignored) {
            }
        }
    }

    private static void inject(InputEvent event) throws Exception {
        sInjectMethod.invoke(sInputManager, event, 0);
    }

    private static void injectTap(int displayId, float x, float y) throws Exception {
        long now = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0);
        down.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        applyDisplayId(down, displayId);
        inject(down);
        down.recycle();

        SystemClock.sleep(35);

        long upTime = SystemClock.uptimeMillis();
        MotionEvent up = MotionEvent.obtain(now, upTime, MotionEvent.ACTION_UP, x, y, 0);
        up.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        applyDisplayId(up, displayId);
        inject(up);
        up.recycle();
    }

    private static void injectSwipe(int displayId, float x1, float y1, float x2, float y2, long durationMs) throws Exception {
        long downTime = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x1, y1, 0);
        down.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        applyDisplayId(down, displayId);
        inject(down);
        down.recycle();

        int steps = (int) Math.max(4, Math.min(20, durationMs / 16));
        long stepSleep = Math.max(8, durationMs / steps);
        for (int i = 1; i <= steps; i++) {
            float alpha = (float) i / (float) steps;
            float cx = x1 + (x2 - x1) * alpha;
            float cy = y1 + (y2 - y1) * alpha;
            SystemClock.sleep(stepSleep);
            long now = SystemClock.uptimeMillis();
            MotionEvent move = MotionEvent.obtain(downTime, now, MotionEvent.ACTION_MOVE, cx, cy, 0);
            move.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            applyDisplayId(move, displayId);
            inject(move);
            move.recycle();
        }

        long upTime = SystemClock.uptimeMillis();
        MotionEvent up = MotionEvent.obtain(downTime, upTime, MotionEvent.ACTION_UP, x2, y2, 0);
        up.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        applyDisplayId(up, displayId);
        inject(up);
        up.recycle();
    }

    private static void injectKey(int displayId, int keyCode) throws Exception {
        long now = SystemClock.uptimeMillis();
        KeyEvent down = new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, 0,
            KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD);
        applyDisplayId(down, displayId);
        inject(down);

        KeyEvent up = new KeyEvent(now, now + 20, KeyEvent.ACTION_UP, keyCode, 0, 0,
            KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD);
        applyDisplayId(up, displayId);
        inject(up);
    }
}
