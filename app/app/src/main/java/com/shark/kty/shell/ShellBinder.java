package com.shark.kty.shell;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;

import java.io.BufferedReader;
import java.io.InputStreamReader;

import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuApplication;
import moe.shizuku.server.IShizukuService;
import moe.shizuku.server.IShizukuServiceConnection;

/**
 * Minimal Shizuku-compatible service: the app only needs the process API, the
 * permission probes answer "granted" for our own package and everything else
 * is a no-op.
 */
public final class ShellBinder extends IShizukuService.Stub {

    private static final int SERVER_VERSION = 13;
    public static final int TRANSACTION_PROBE = 0x5348;
    private static final int PROBE_MAGIC = 0x53484B;

    @Override
    public boolean onTransact(int code, android.os.Parcel data,
                              android.os.Parcel reply, int flags)
            throws android.os.RemoteException {
        if (code == TRANSACTION_PROBE) {
            if (reply != null) {
                reply.writeInt(PROBE_MAGIC);
            }
            return true;
        }
        return super.onTransact(code, data, reply, flags);
    }

    @Override
    public int getVersion() {
        return SERVER_VERSION;
    }

    @Override
    public int getUid() {
        return android.os.Process.myUid();
    }

    @Override
    public int checkPermission(String permission) {
        return PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public boolean checkSelfPermission() {
        return true;
    }

    @Override
    public boolean shouldShowRequestPermissionRationale() {
        return false;
    }

    @Override
    public void requestPermission(int requestCode) {
    }

    @Override
    public IRemoteProcess newProcess(String[] cmd, String[] env, String dir)
            throws RemoteException {
        return RemoteProcessImpl.start(cmd, env, dir);
    }

    @Override
    public String getSELinuxContext() {
        return readCommand("getenforce").trim();
    }

    @Override
    public String getSystemProperty(String key, String def) {
        String value = readCommand("getprop " + key).trim();
        return value.isEmpty() ? def : value;
    }

    @Override
    public void setSystemProperty(String key, String value) {
    }

    @Override
    public void exit() {
        System.exit(0);
    }

    @Override
    public int addUserService(IShizukuServiceConnection conn, Bundle extras) {
        return 0;
    }

    @Override
    public int removeUserService(IShizukuServiceConnection conn, Bundle extras) {
        return 0;
    }

    @Override
    public void attachApplication(IShizukuApplication application, Bundle extras) {
    }

    @Override
    public void attachUserService(IBinder binder, Bundle extras) {
    }

    @Override
    public void dispatchPackageChanged(Intent intent) {
    }

    @Override
    public boolean isHidden(int uid) {
        return false;
    }

    @Override
    public void dispatchPermissionConfirmationResult(int requestUid, int requestCode,
                                                    int result, Bundle extras) {
    }

    @Override
    public int getFlagsForUid(int uid, int mask) {
        return 0;
    }

    @Override
    public void updateFlagsForUid(int uid, int mask, int values) {
    }

    private static String readCommand(String command) {
        try {
            Process p = Runtime.getRuntime().exec(command);
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
            p.waitFor();
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }
}
