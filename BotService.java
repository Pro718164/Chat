package com.phonebot;

import android.app.*;
import android.content.Intent;
import android.os.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class BotService extends Service {
    static String pin;
    private java.lang.Process model;
    private Brain brain;
    private PowerManager.WakeLock lock;

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        if (brain != null || intent == null) return START_NOT_STICKY;
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("bot", "Phone Bot", NotificationManager.IMPORTANCE_LOW));
        pin = intent.getStringExtra("pin");
        startForeground(1, new Notification.Builder(this, "bot")
                .setContentTitle("Phone Bot chal raha hai")
                .setContentText("PIN: " + pin)
                .setSmallIcon(android.R.drawable.stat_sys_upload).build());
        lock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "phonebot:run");
        lock.acquire();
        try {
            String exe = getApplicationInfo().nativeLibraryDir + "/libllama_server.so";
            model = new ProcessBuilder(exe, "-m", new File(getFilesDir(), "model.gguf").getPath(),
                    "--host", "127.0.0.1", "--port", "8081", "-c", "2048")
                    .redirectErrorStream(true)
                    .redirectOutput(new File(getFilesDir(), "model.log"))
                    .start();
            ByteArrayOutputStream page = new ByteArrayOutputStream();
            try (InputStream in = getAssets().open("page.html")) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) != -1) page.write(buf, 0, n);
            }
            brain = new Brain(new String(page.toByteArray(), StandardCharsets.UTF_8), pin);
            brain.start();
        } catch (Exception e) {
            android.widget.Toast.makeText(this, "Error: " + e.getMessage(), 1).show();
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (brain != null) brain.stop();
        if (model != null) model.destroy();
        if (lock != null && lock.isHeld()) lock.release();
        pin = null;
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
