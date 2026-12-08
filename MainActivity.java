package com.phonebot;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class MainActivity extends Activity {
    private TextView status;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 60, 40, 40);
        status = new TextView(this);
        status.setTextSize(18);
        status.setTextIsSelectable(true);
        add(box, "1. Model file chuno (.gguf)", () -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, 1);
        });
        add(box, "2. Server Start", () -> {
            if (!new File(getFilesDir(), "model.gguf").exists()) { status.setText("Pehle model chuno."); return; }
            String pin = String.valueOf(100000 + new java.security.SecureRandom().nextInt(900000));
            startForegroundService(new Intent(this, BotService.class).putExtra("pin", pin));
            status.setText("Server chalu.\nIsi phone par: http://localhost:8080\nSame Wi-Fi par: http://"
                    + ip() + ":8080\nPIN: " + pin + "\n\nModel load hone mein 1-2 minute lagenge.");
        });
        add(box, "Stop", () -> {
            stopService(new Intent(this, BotService.class));
            status.setText("Server band.");
        });
        box.addView(status);
        setContentView(box);
        if (BotService.pin != null)
            status.setText("Server chalu.\nhttp://" + ip() + ":8080\nPIN: " + BotService.pin);
    }

    private void add(LinearLayout box, String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        box.addView(b);
    }

    private String ip() {
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces()))
                for (InetAddress a : Collections.list(n.getInetAddresses()))
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
        } catch (Exception ignored) { }
        return "(Wi-Fi on karo)";
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != 1 || result != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        status.setText("Model copy ho raha hai, app band mat karo...");
        new Thread(() -> {
            String message = "Model ready. Ab Server Start dabao.";
            File temp = new File(getFilesDir(), "model.tmp");
            try (InputStream in = getContentResolver().openInputStream(uri);
                 OutputStream out = new FileOutputStream(temp)) {
                byte[] buf = new byte[1 << 20];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                if (!temp.renameTo(new File(getFilesDir(), "model.gguf"))) message = "Model save nahi hua.";
            } catch (Exception e) {
                message = "Error: " + e.getMessage();
            }
            String done = message;
            runOnUiThread(() -> status.setText(done));
        }).start();
    }
}
