package it.iw2dpo.mumlamonitor;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

/**
 * IW2DPO - Schermata di configurazione: concede i permessi necessari e
 * avvia/ferma il controllo di Mumla.
 */
public class MainActivity extends Activity {

    private TextView status;
    private Button overlayButton;
    private Button onButton;
    private Button offButton;

    private static final int COLOR_ON = 0xFF2E7D32;   // green
    private static final int COLOR_OFF = 0xFFC62828;  // red
    private static final int COLOR_IDLE = 0xFF9E9E9E; // grey (not selected)

    /** 29-11-2026: la pagina del permesso si apre da sola una volta per avvio dell'app. */
    private static boolean overlayAutoAsked = false;

    private final BroadcastReceiver statusReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { refresh(); }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        status = findViewById(R.id.status);

        overlayButton = findViewById(R.id.btn_overlay);
        overlayButton.setOnClickListener(v -> openOverlaySettings());

        // Modalita' di controllo (22-11-2026-2)
        RadioGroup modes = findViewById(R.id.mode_group);
        int mode = WatchdogService.prefs(this).getInt(WatchdogService.KEY_MODE,
                WatchdogService.DEFAULT_MODE);
        modes.check(mode == WatchdogService.MODE_PROCESS ? R.id.mode_process
                : mode == WatchdogService.MODE_FOREGROUND ? R.id.mode_foreground
                : R.id.mode_window);
        modes.setOnCheckedChangeListener((group, id) -> {
            int m = id == R.id.mode_process ? WatchdogService.MODE_PROCESS
                    : id == R.id.mode_foreground ? WatchdogService.MODE_FOREGROUND
                    : WatchdogService.MODE_WINDOW;
            WatchdogService.prefs(this).edit().putInt(WatchdogService.KEY_MODE, m).apply();
            refresh();
        });

        Button battery = findViewById(R.id.btn_battery);
        battery.setOnClickListener(v -> requestIgnoreBattery());

        // 01-12-2026 (1.5): ON / OFF buttons. OFF disables the monitor completely
        // (service stopped, no restart at boot) so other apps can be used.
        onButton = findViewById(R.id.btn_on);
        offButton = findViewById(R.id.btn_off);
        onButton.setOnClickListener(v -> {
            WatchdogService.start(this);
            Toast.makeText(this, R.string.toast_on, Toast.LENGTH_SHORT).show();
            refresh();
        });
        offButton.setOnClickListener(v -> {
            WatchdogService.stop(this);
            Toast.makeText(this, R.string.toast_off, Toast.LENGTH_LONG).show();
            refresh();
        });

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }

        // Prima apertura: se tutto e' gia' a posto, parte subito
        if (WatchdogService.prefs(this).getBoolean(WatchdogService.KEY_ENABLED, true)) {
            WatchdogService.start(this);
        }
    }

    /**
     * 29-11-2026: Android non permette a un'app di concedersi da sola "Mostra sopra altre app"
     * (serve un tocco dell'utente o ADB: vedi concedi_permessi.bat). Apriamo direttamente la
     * pagina giusta; se il firmware non la ha, proviamo la lista generale e poi i dettagli app.
     */
    private void openOverlaySettings() {
        Intent[] tries = {
                new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())),
                new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName()))
        };
        for (Intent i : tries) {
            try {
                startActivity(i);
                return;
            } catch (ActivityNotFoundException | SecurityException ignored) {
                // pagina non presente su questo firmware: provo la successiva
            }
        }
        Toast.makeText(this, R.string.overlay_no_settings, Toast.LENGTH_LONG).show();
    }

    private void requestIgnoreBattery() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm.isIgnoringBatteryOptimizations(getPackageName())) {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        } else {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter f = new IntentFilter(WatchdogService.ACTION_STATUS);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(statusReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(statusReceiver, f);
        }
        refresh();

        // 29-11-2026: permesso "Mostra sopra altre app" chiesto in automatico, senza
        // dover premere il pulsante 1: si apre la pagina, basta attivare l'interruttore.
        if (!Settings.canDrawOverlays(this) && !overlayAutoAsked) {
            overlayAutoAsked = true;
            Toast.makeText(this, R.string.overlay_auto_hint, Toast.LENGTH_LONG).show();
            openOverlaySettings();
        }
    }

    @Override
    protected void onPause() {
        unregisterReceiver(statusReceiver);
        super.onPause();
    }

    private void refresh() {
        SharedPreferences p = WatchdogService.prefs(this);
        boolean enabled = p.getBoolean(WatchdogService.KEY_ENABLED, true);
        boolean overlayOk = Settings.canDrawOverlays(this);
        boolean batteryOk = ((PowerManager) getSystemService(POWER_SERVICE))
                .isIgnoringBatteryOptimizations(getPackageName());

        // 01-12-2026 (1.5): the selected button is coloured, the other one is grey
        onButton.setBackgroundTintList(ColorStateList.valueOf(enabled ? COLOR_ON : COLOR_IDLE));
        offButton.setBackgroundTintList(ColorStateList.valueOf(enabled ? COLOR_IDLE : COLOR_OFF));

        String s = "MumlaMonitor: " + (enabled ? "ON - controllo ATTIVO (ogni 60 s)"
                        : "OFF - controllo SPENTO") + "\n\n"
                + (overlayOk ? "✔" : "✘") + " Mostra sopra altre app\n"
                + (batteryOk ? "✔" : "✘") + " Escluso da ottimizzazione batteria\n\n"
                + "Ultimo controllo:\n" + p.getString(WatchdogService.KEY_LAST_CHECK, "-") + "\n\n"
                + "Riaperture di Mumla: " + p.getInt(WatchdogService.KEY_RESTARTS, 0);
        status.setText(s);
        overlayButton.setText(overlayOk ? R.string.btn_overlay_ok : R.string.btn_overlay);
    }
}
