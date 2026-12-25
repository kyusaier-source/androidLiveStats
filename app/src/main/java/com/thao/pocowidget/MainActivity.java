package com.thao.pocowidget;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/**
 * LiveStats design picker (locked UI): white background, light title,
 * big rounded gradient preview card showing the selected design live,
 * design name + "N of 23 · swipe", dot indicator. No arrows/buttons:
 * swipe left/right anywhere to cycle designs (wraps around); the
 * selection saves immediately and the widget updates at once.
 */
public class MainActivity extends Activity {

    private static final int DOT_WINDOW = 9;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ImageView designPreview;
    private TextView designName;
    private TextView designCounter;
    private LinearLayout designDots;
    private GestureDetector gestures;
    private boolean animating;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refreshPreview();
            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        getWindow().setStatusBarColor(Color.rgb(250, 250, 252));
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        designPreview = findViewById(R.id.design_preview);
        designName = findViewById(R.id.design_name);
        designCounter = findViewById(R.id.design_counter);
        designDots = findViewById(R.id.design_dots);

        gestures = new GestureDetector(this,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDown(MotionEvent e) {
                        return true;
                    }

                    @Override
                    public boolean onFling(MotionEvent e1, MotionEvent e2,
                                           float velocityX, float velocityY) {
                        if (e1 == null || e2 == null) return false;
                        float dx = e2.getX() - e1.getX();
                        float dy = e2.getY() - e1.getY();
                        if (Math.abs(dx) < 80f
                                || Math.abs(dx) < Math.abs(dy)
                                || Math.abs(velocityX) < 200f) {
                            return false;
                        }
                        // Swipe left = next design, swipe right = previous.
                        cycle(dx < 0 ? 1 : -1);
                        return true;
                    }
                });

        View root = findViewById(R.id.root);
        View.OnTouchListener swipe = new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                return gestures.onTouchEvent(event);
            }
        };
        root.setOnTouchListener(swipe);
        designPreview.setOnTouchListener(swipe);

        showDesign();
        refreshPreview();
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

    /** Move to the next/previous design, wrapping; save + update widget. */
    private void cycle(final int direction) {
        if (animating) return;
        int next = (Designs.current(this) + direction + Designs.COUNT)
                % Designs.COUNT;
        Designs.set(this, next);
        WidgetProvider.updateAll(this);
        animating = true;
        final float shift = direction * 90f;
        designPreview.animate()
                .translationX(-shift)
                .alpha(0.25f)
                .setDuration(140L)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        showDesign();
                        refreshPreview();
                        designPreview.setTranslationX(shift);
                        designPreview.animate()
                                .translationX(0f)
                                .alpha(1f)
                                .setDuration(180L)
                                .withEndAction(new Runnable() {
                                    @Override
                                    public void run() {
                                        animating = false;
                                    }
                                })
                                .start();
                    }
                })
                .start();
    }

    /** Design name (without its list number), counter and dots. */
    private void showDesign() {
        int current = Designs.current(this);
        String name = Designs.NAMES[current];
        int dot = name.indexOf(". ");
        if (dot >= 0) name = name.substring(dot + 2);
        designName.setText(name);
        designCounter.setText(String.format(Locale.US,
                "%d of %d · swipe", current + 1, Designs.COUNT));
        designPreview.setContentDescription(
                name + " design preview, swipe to change");
        buildDots(current);
    }

    /** Window of 9 dots centred on the current design (23 is too many). */
    private void buildDots(int current) {
        designDots.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int start = Math.max(0, Math.min(current - DOT_WINDOW / 2,
                Designs.COUNT - DOT_WINDOW));
        for (int i = start; i < start + DOT_WINDOW; i++) {
            boolean active = i == current;
            int size = Math.round((active ? 10f : 6f) * density);
            View dotView = new View(this);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(active
                    ? Color.rgb(90, 200, 160)
                    : Color.rgb(210, 216, 232));
            dotView.setBackground(circle);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(size, size);
            int gap = Math.round(11f * density);
            lp.setMargins(gap, 0, gap, 0);
            dotView.setLayoutParams(lp);
            designDots.addView(dotView);
        }
    }

    private void refreshPreview() {
        designPreview.setImageBitmap(DesignRenderer.render(
                Designs.current(this), WidgetProvider.currentFrame(this)));
    }
}
