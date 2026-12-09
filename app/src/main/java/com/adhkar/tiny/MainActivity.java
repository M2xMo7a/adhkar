package com.adhkar.tiny;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private EditText minutesBox;
    private TextView nextView;
    private TextView currentView;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        minutesBox = (EditText) findViewById(R.id.minutes);
        nextView = (TextView) findViewById(R.id.next);
        currentView = (TextView) findViewById(R.id.current);

        SharedPreferences prefs = getSharedPreferences(DhikrService.PREFS, MODE_PRIVATE);
        minutesBox.setText(String.valueOf(prefs.getInt(DhikrService.KEY_MINUTES, 20)));

        Button start = (Button) findViewById(R.id.start);
        start.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                startAdhkar();
            }
        });

        Button stop = (Button) findViewById(R.id.stop);
        stop.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                Intent intent = new Intent(MainActivity.this, DhikrService.class);
                intent.setAction(DhikrService.ACTION_STOP);
                startService(intent);
            }
        });

        askForNotificationPermission();
    }

    private void askForNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private void startAdhkar() {
        int minutes;
        try {
            minutes = Integer.parseInt(minutesBox.getText().toString().trim());
        } catch (NumberFormatException e) {
            minutes = 0;
        }
        if (minutes < 1 || minutes > 720) {
            Toast.makeText(this, R.string.bad_interval, Toast.LENGTH_SHORT).show();
            return;
        }
        minutesBox.setText(String.valueOf(minutes));

        Intent intent = new Intent(this, DhikrService.class);
        intent.setAction(DhikrService.ACTION_START);
        intent.putExtra(DhikrService.EXTRA_MINUTES, minutes);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void refresh() {
        if (!DhikrService.running) {
            nextView.setText(R.string.next_idle);
            currentView.setText("");
            return;
        }
        long left = DhikrService.nextAtMillis - System.currentTimeMillis();
        if (left < 0) {
            left = 0;
        }
        long seconds = left / 1000;
        String clock = String.format(java.util.Locale.US, "%d:%02d", seconds / 60, seconds % 60);
        nextView.setText(getString(R.string.next_in, clock));
        currentView.setText(DhikrService.currentText);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }
    }
