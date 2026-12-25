package com.thao.pocowidget;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.view.View;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView statsView;
    private TextView gamesView;
    private ImageView themePreview;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        statsView = findViewById(R.id.main_stats);
        gamesView = findViewById(R.id.main_games);
        themePreview = findViewById(R.id.theme_preview);
        buildThemePicker();
    }

    /** Radio list of the 5 themes; picking one saves + updates widget now. */
    private void buildThemePicker() {
        RadioGroup group = findViewById(R.id.theme_picker);
        int current = Themes.current(this);
        for (int i = 0; i < Themes.NAMES.length; i++) {
            final int themeId = i;
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(Themes.NAMES[i] + "\n" + Themes.DESCRIPTIONS[i]);
            rb.setTextColor(Color.rgb(225, 232, 245));
            rb.setTextSize(16f);
            rb.setPadding(8, 18, 8, 18);
            rb.setChecked(i == current);
            rb.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Themes.set(MainActivity.this, themeId);
                    WidgetProvider.updateAll(MainActivity.this);
                    refresh();
                    Toast.makeText(MainActivity.this,
                            "Theme: " + Themes.NAMES[themeId],
                            Toast.LENGTH_SHORT).show();
                }
            });
            group.addView(rb);
        }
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

    private void refresh() {
        Stats.CpuTemp cpu = Stats.cpuTempC(this);
        float batt = Stats.batteryTempC(this);
        int pct = Stats.batteryPercent(this);
        Stats.NetSpeed net = Stats.netSpeed();

        String stats = String.format(Locale.US,
                "CPU temp: %s%s\nBattery temp: %s (%d%%)\nDownload: %s\nUpload: %s",
                Stats.formatTemp(cpu.celsius),
                cpu.estimated ? " (estimate)" : "",
                Stats.formatTemp(batt),
                pct,
                Stats.formatMbps(net.downMbps),
                Stats.formatMbps(net.upMbps));
        statsView.setText(stats);

        List<GameCatalog.Game> games = GameCatalog.installedGames(this);

        // Live preview of the selected theme, same renderer as the widget.
        ThemeRenderer.Frame frame = new ThemeRenderer.Frame();
        frame.cpuTemp = Stats.formatTemp(cpu.celsius) + (cpu.estimated ? "~" : "");
        frame.batteryTemp = Stats.formatTemp(batt);
        frame.download = Stats.formatMbps(net.downMbps);
        frame.upload = Stats.formatMbps(net.upMbps);
        frame.games = games;
        if (!games.isEmpty()) {
            frame.icon = GameCatalog.circularIcon(this, games.get(0), 320);
            if (games.size() > 1) {
                frame.prevIcon = GameCatalog.circularIcon(
                        this, games.get(games.size() - 1), 160);
                frame.nextIcon = GameCatalog.circularIcon(this, games.get(1), 160);
            }
        }
        themePreview.setImageBitmap(
                ThemeRenderer.render(Themes.current(this), frame));
        if (games.isEmpty()) {
            gamesView.setText("No catalog games installed found.");
        } else {
            StringBuilder sb = new StringBuilder();
            for (GameCatalog.Game g : games) {
                sb.append("• ").append(g.name)
                        .append(" — ").append(g.fps).append(" FPS\n");
            }
            gamesView.setText(sb.toString().trim());
        }
    }
}
