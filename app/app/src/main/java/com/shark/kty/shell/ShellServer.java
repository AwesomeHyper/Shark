package com.shark.kty.shell;

import android.os.Looper;
import android.util.Log;

/**
 * Entry point of the embedded privileged server.  Started as the shell user
 * through app_process, it publishes a Shizuku-compatible binder to the app's
 * own {@code .shizuku} provider and serves newProcess requests from the app.
 */
public final class ShellServer {
    public static final String TAG = "SharkShell";
    public static final String PACKAGE = "com.shark.kty";
    public static final String EXTERNAL_DIR =
            "/sdcard/Android/data/com.shark.kty/files";
    public static final String REQUEST_FILE = "binder-request";

    public static void main(String[] args) {
        Looper.prepareMainLooper();
        Log.i(TAG, "server starting uid=" + android.os.Process.myUid());

        final ShellBinder binder = new ShellBinder();
        BinderDelivery.send(binder, PACKAGE);
        watchRequests(binder);

        Looper.loop();
    }

    /* The app loses the binder when its process restarts; it writes a request
     * file on start and we re-deliver. */
    private static void watchRequests(final ShellBinder binder) {
        Thread t = new Thread(() -> {
            java.io.File request =
                    new java.io.File(EXTERNAL_DIR, REQUEST_FILE);
            long seen = 0;
            for (;;) {
                try {
                    long stamp = request.lastModified();
                    if (request.exists() && stamp != seen) {
                        seen = stamp;
                        BinderDelivery.send(binder, PACKAGE);
                    }
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    return;
                } catch (Throwable ignored) {
                }
            }
        }, "shark-request");
        t.setDaemon(true);
        t.start();
    }
}
