package com.shark.kty.shell;

import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;

import moe.shizuku.server.IRemoteProcess;

/** Wraps a java.lang.Process and exposes its stdio as pipe fds. */
public final class RemoteProcessImpl extends IRemoteProcess.Stub {

    private final Process process;
    private final ParcelFileDescriptor[] stdinPipe;
    private final ParcelFileDescriptor[] stdoutPipe;
    private final ParcelFileDescriptor[] stderrPipe;

    private RemoteProcessImpl(Process process,
                              ParcelFileDescriptor[] stdinPipe,
                              ParcelFileDescriptor[] stdoutPipe,
                              ParcelFileDescriptor[] stderrPipe) {
        this.process = process;
        this.stdinPipe = stdinPipe;
        this.stdoutPipe = stdoutPipe;
        this.stderrPipe = stderrPipe;
    }

    public static RemoteProcessImpl start(String[] cmd, String[] env, String dir) {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        if (dir != null && !dir.isEmpty()) {
            pb.directory(new File(dir));
        }
        if (env != null) {
            pb.environment().clear();
            for (String item : env) {
                int i = item.indexOf('=');
                if (i > 0) {
                    pb.environment().put(item.substring(0, i), item.substring(i + 1));
                }
            }
        }

        Process process;
        try {
            process = pb.start();
        } catch (Throwable t) {
            android.util.Log.w(ShellServer.TAG, "spawn failed: " + t);
            return null;
        }

        ParcelFileDescriptor[] stdinPipe;
        ParcelFileDescriptor[] stdoutPipe;
        ParcelFileDescriptor[] stderrPipe;
        try {
            stdinPipe = ParcelFileDescriptor.createPipe();
            stdoutPipe = ParcelFileDescriptor.createPipe();
            stderrPipe = ParcelFileDescriptor.createPipe();
        } catch (Throwable t) {
            process.destroy();
            return null;
        }

        RemoteProcessImpl remote =
                new RemoteProcessImpl(process, stdinPipe, stdoutPipe, stderrPipe);

        pump(process.getOutputStream(), stdinPipe[0]);
        pump(process.getInputStream(), stdoutPipe[1]);
        pump(process.getErrorStream(), stderrPipe[1]);

        return remote;
    }

    private static void pump(OutputStream out, ParcelFileDescriptor source) {
        Thread t = new Thread(() -> {
            byte[] buf = new byte[8192];
            try (ParcelFileDescriptor.AutoCloseInputStream in =
                         new ParcelFileDescriptor.AutoCloseInputStream(source)) {
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    out.flush();
                }
            } catch (Throwable ignored) {
            } finally {
                try {
                    out.close();
                } catch (Throwable ignored) {
                }
            }
        }, "shark-pump");
        t.setDaemon(true);
        t.start();
    }

    private static void pump(InputStream in, ParcelFileDescriptor target) {
        Thread t = new Thread(() -> {
            byte[] buf = new byte[8192];
            try (ParcelFileDescriptor.AutoCloseOutputStream out =
                         new ParcelFileDescriptor.AutoCloseOutputStream(target)) {
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    out.flush();
                }
            } catch (Throwable ignored) {
            } finally {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }, "shark-pump");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public ParcelFileDescriptor getOutputStream() {
        return stdinPipe[1];
    }

    @Override
    public ParcelFileDescriptor getInputStream() {
        return stdoutPipe[0];
    }

    @Override
    public ParcelFileDescriptor getErrorStream() {
        return stderrPipe[0];
    }

    @Override
    public int waitFor() {
        try {
            return process.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return -1;
        }
    }

    @Override
    public int exitValue() {
        try {
            return process.exitValue();
        } catch (Throwable t) {
            return -1;
        }
    }

    @Override
    public void destroy() {
        process.destroy();
    }

    @Override
    public boolean alive() {
        return process.isAlive();
    }

    @Override
    public boolean waitForTimeout(long timeout, String unit) {
        long ms = timeout;
        if ("s".equals(unit)) {
            ms = timeout * 1000L;
        } else if ("m".equals(unit)) {
            ms = timeout * 60_000L;
        }
        long deadline = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < deadline) {
            if (!process.isAlive()) {
                return true;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return !process.isAlive();
    }
}
