package com.shark.kty.shell;

import android.content.AttributionSource;
import android.content.IContentProvider;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;

import moe.shizuku.api.BinderContainer;
import rikka.hidden.compat.ActivityManagerApis;

/**
 * Hands the server binder to the app's own {@code .shizuku} provider, which
 * stores it in the Shizuku client singleton.  The provider is reached through
 * the hidden ActivityManager APIs the same way Shizuku and Stellar do it.
 */
public final class BinderDelivery {
    private static final String EXTRA_BINDER =
            "moe.shizuku.privileged.api.intent.extra.BINDER";

    public static boolean send(IBinder binder, String pkg) {
        String authority = pkg + ".shizuku";
        int userId = 0;
        IBinder token = null;
        IContentProvider provider = null;

        for (int attempt = 0; attempt < 30; attempt++) {
            try {
                provider = ActivityManagerApis.getContentProviderExternal(
                        authority, userId, token, authority);
                if (provider != null && provider.asBinder().pingBinder()) {
                    break;
                }
            } catch (Throwable t) {
                Log.w(ShellServer.TAG, "provider lookup failed: " + t);
            }
            provider = null;
            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        if (provider == null) {
            Log.e(ShellServer.TAG, "provider " + authority + " not reachable");
            return false;
        }

        Bundle extra = new Bundle();
        extra.putParcelable(EXTRA_BINDER, new BinderContainer(binder));

        try {
            Bundle reply = callCompat(provider, pkg, authority, "sendBinder", null, extra);
            Log.i(ShellServer.TAG, "binder delivered (" + (reply != null) + ")");
            return true;
        } catch (Throwable t) {
            Log.w(ShellServer.TAG, "sendBinder failed: " + t);
            return false;
        } finally {
            try {
                ActivityManagerApis.removeContentProviderExternal(authority, token);
            } catch (Throwable ignored) {
            }
        }
    }

    private static Bundle callCompat(IContentProvider provider, String callingPkg,
                                     String authority, String method, String arg,
                                     Bundle extras) throws Exception {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            AttributionSource source =
                    new AttributionSource.Builder(android.os.Process.myUid())
                            .setPackageName(callingPkg)
                            .build();
            return provider.call(source, authority, method, arg, extras);
        }
        return provider.call(callingPkg, authority, method, arg, extras);
    }
}
