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
 * InputManagerGlobal (Android 14-16+) or InputManager (Android 8-13).
 *
 * Protocol (one command per line on stdin):
 *   tap <displayId> <x> <y>
 *   swipe <displayId> <x1> <y1> <x2> <y2> <durationMs>
 *   key <displayId> <keyCode>
 */
@SuppressLint({"BlockedPrivateApi", "PrivateApi", "DiscouragedPrivateApi"})
public final class TouchInjectorMain {
    private static Object sInputManager;
    private static Method sInjectMethod;
    private static Method sSetDisplayIdMethod;

    public static void main(String[] args) {
        try {
            initInputManager();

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

    private static void initInputManager() throws Exception {
        // Android 14+ (API 34-36+) moved getInstance()/injectInputEvent() to InputManagerGlobal
        try {
            Class<?> globalCls = Class.forName("android.hardware.input.InputManagerGlobal");
            Method getInstance = globalCls.getDeclaredMethod("getInstance");
            getInstance.setAccessible(true);
            Object instance = getInstance.invoke(null);
            if (instance != null) {
                Method inject = globalCls.getDeclaredMethod("injectInputEvent", InputEvent.class, int.class);
                inject.setAccessible(true);
                sInputManager = instance;
                sInjectMethod = inject;
                return;
            }
        } catch (Throwable ignored) {
            // Fall through to Android 8-13 InputManager.getInstance()
        }

        Method getInstance = InputManager.class.getDeclaredMethod("getInstance");
        getInstance.setAccessible(true);
        sInputManager = getInstance.invoke(null);

        sInjectMethod = InputManager.class.getDeclaredMethod(
            "injectInputEvent", InputEvent.class, int.class
        );
        sInjectMethod.setAccessible(true);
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

    private static MotionEvent buildTouchEvent(long downTime, long eventTime, int action, float x, float y, float pressure) {
        MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[1];
        props[0] = new MotionEvent.PointerProperties();
        props[0].id = 0;
        props[0].toolType = MotionEvent.TOOL_TYPE_FINGER;

        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[1];
        coords[0] = new MotionEvent.PointerCoords();
        coords[0].x = x;
        coords[0].y = y;
        coords[0].pressure = pressure;
        coords[0].size = 1.0f;

        return MotionEvent.obtain(
            downTime,
            eventTime,
            action,
            1,
            props,
            coords,
            0,
            0,
            1.0f,
            1.0f,
            0,
            0,
            InputDevice.SOURCE_TOUCHSCREEN,
            0
        );
    }

    private static void injectTap(int displayId, float x, float y) throws Exception {
        long now = SystemClock.uptimeMillis();
        MotionEvent down = buildTouchEvent(now, now, MotionEvent.ACTION_DOWN, x, y, 1.0f);
        applyDisplayId(down, displayId);
        inject(down);
        down.recycle();

        SystemClock.sleep(35);

        long upTime = SystemClock.uptimeMillis();
        MotionEvent up = buildTouchEvent(now, upTime, MotionEvent.ACTION_UP, x, y, 0.0f);
        applyDisplayId(up, displayId);
        inject(up);
        up.recycle();
    }

    private static void injectSwipe(int displayId, float x1, float y1, float x2, float y2, long durationMs) throws Exception {
        long downTime = SystemClock.uptimeMillis();
        MotionEvent down = buildTouchEvent(downTime, downTime, MotionEvent.ACTION_DOWN, x1, y1, 1.0f);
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
            MotionEvent move = buildTouchEvent(downTime, now, MotionEvent.ACTION_MOVE, cx, cy, 1.0f);
            applyDisplayId(move, displayId);
            inject(move);
            move.recycle();
        }

        long upTime = SystemClock.uptimeMillis();
        MotionEvent up = buildTouchEvent(downTime, upTime, MotionEvent.ACTION_UP, x2, y2, 0.0f);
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
