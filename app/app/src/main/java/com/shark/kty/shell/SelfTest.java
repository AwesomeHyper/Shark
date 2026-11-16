package com.shark.kty.shell;

import android.content.AttributionSource;
import android.content.IContentProvider;
import android.os.Bundle;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import moe.shizuku.api.BinderContainer;
import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuService;
import rikka.hidden.compat.ActivityManagerApis;

/**
 * Shell-side self test: fetch the binder back from the app provider and run a
 * command through it, proving the whole activation chain without the UI.
 */
public final class SelfTest {
    private static final String EXTRA_BINDER =
            "moe.shizuku.privileged.api.intent.extra.BINDER";

    public static void main(String[] args) {
        String authority = ShellServer.PACKAGE + ".shizuku";
        IBinder token = null;
        IContentProvider provider = null;
        try {
            provider = ActivityManagerApis.getContentProviderExternal(
                    authority, 0, token, authority);
            Bundle reply = callCompat(provider, ShellServer.PACKAGE, authority,
                    "getBinder", null, new Bundle());
            if (reply != null) {
                reply.setClassLoader(BinderContainer.class.getClassLoader());
            }
            BinderContainer container = reply == null ? null :
                    reply.getParcelable(EXTRA_BINDER);
            if (container == null || container.binder == null) {
                Log.e(ShellServer.TAG, "SELFTEST no binder");
                return;
            }
            container.binder.linkToDeath(() -> Log.w(ShellServer.TAG,
                    "SELFTEST binder died"), 0);

            IShizukuService service = IShizukuService.Stub.asInterface(container.binder);
            Log.i(ShellServer.TAG, "SELFTEST version=" + service.getVersion()
                    + " uid=" + service.getUid()
                    + " self=" + service.checkSelfPermission());

            IRemoteProcess p = service.newProcess(
                    new String[]{"sh", "-c", "id; getenforce"}, null, "/");
            String out = readAll(p.getInputStream());
            int rc = p.waitFor();
            Log.i(ShellServer.TAG, "SELFTEST rc=" + rc + " out=" + out.trim());
        } catch (Throwable t) {
            Log.e(ShellServer.TAG, "SELFTEST failed: " + t);
        } finally {
            if (provider != null) {
                try {
                    ActivityManagerApis.removeContentProviderExternal(authority, token);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static String readAll(ParcelFileDescriptor pfd) {
        try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(pfd)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return bos.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static Bundle callCompat(IContentProvider provider, String pkg,
                                     String authority, String method, String arg,
                                     Bundle extras) throws Exception {
        AttributionSource source =
                new AttributionSource.Builder(android.os.Process.myUid())
                        .setPackageName(pkg)
                        .build();
        return provider.call(source, authority, method, arg, extras);
    }
}
