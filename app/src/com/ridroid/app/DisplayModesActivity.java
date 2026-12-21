// SPDX-License-Identifier: GPL-3.0-or-later
package com.ridroid.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/**
 * Display Modes Settings UI - iOS Style
 * Battery Saving, Normal, Performance modes with specs
 */
public class DisplayModesActivity extends Activity {
    
    public static final String PREFS_NAME = "display_modes";
    public static final String MODE_KEY = "display_mode";
    
    public static final int MODE_BATTERY_SAVING = 0;
    public static final int MODE_NORMAL = 1;
    public static final int MODE_PERFORMANCE = 2;
    
    private int selectedMode = MODE_NORMAL;
    private LinearLayout container;
    private DisplayModeCard[] modeCards = new DisplayModeCard[3];
    private SharedPreferences prefs;
    private Handler handler = new Handler(Looper.getMainLooper());
    
    // Device capabilities
    private boolean supports4K = true;
    private boolean supports120Hz = true;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        selectedMode = prefs.getInt(MODE_KEY, MODE_NORMAL);
        detectDeviceCapabilities();
        createUI();
    }
    
    private void detectDeviceCapabilities() {
        // Auto-select mode based on device
        android.util.DisplayMetrics metrics = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
        
        int width = metrics.widthPixels;
        int height = metrics.heightPixels;
        float refreshRate = getWindowManager().getDefaultDisplay().getRefreshRate();
        
        supports4K = height >= 2160;
        supports120Hz = refreshRate >= 100;
        
        // Auto-select for low-end devices
        if (height < 1080) {
            selectedMode = MODE_BATTERY_SAVING;
        }
    }
    
    private void createUI() {
        container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(Color.parseColor("#F2F2F7"));
        container.setPadding(dp(16), dp(20), dp(16), dp(20));
        
        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(0, 0, 0, dp(16));
        
        TextView title = new TextView(this);
        title.setText("Display Mode");
        title.setTextSize(28);
        title.setTextColor(Color.BLACK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title);
        
        TextView description = new TextView(this);
        description.setText("Choose performance and battery balance");
        description.setTextSize(16);
        description.setTextColor(Color.parseColor("#8E8E93"));
        description.setPadding(0, dp(4), 0, 0);
        header.addView(description);
        
        container.addView(header);
        
        // Preview panel
        FrameLayout previewPanel = createPreviewPanel();
        container.addView(previewPanel);
        
        // Mode cards
        modeCards[0] = createModeCard(
            MODE_BATTERY_SAVING,
            "🔋", // Battery icon
            "Battery Saving",
            new String[]{"720p Resolution", "60 FPS", "Best Battery Life"},
            "#34C759", // Green
            "Excellent battery life for all-day use"
        );
        
        modeCards[1] = createModeCard(
            MODE_NORMAL,
            "⚖️", // Balance icon
            "Normal",
            new String[]{"1080p Resolution", "60 FPS", "Balanced Performance"},
            "#007AFF", // Blue
            "Perfect balance of quality and efficiency"
        );
        
        modeCards[2] = createModeCard(
            MODE_PERFORMANCE,
            "🚀", // Rocket icon
            "Performance",
            new String[]{"4K Resolution", "120 FPS", "Ultra Smooth"},
            "#AF52DE", // Purple
            "Maximum quality for gaming and media"
        );
        
        for (DisplayModeCard card : modeCards) {
            container.addView(card.getView());
            if (card.getMode() == selectedMode) {
                card.setSelected(true);
            }
        }
        
        // Device capability info
        TextView capabilityInfo = new TextView(this);
        capabilityInfo.setText(String.format(Locale.US,
            "Your device: %s\nSupports: %s, %s",
            getDeviceName(),
            supports4K ? "4K" : "1080p max",
            supports120Hz ? "120 FPS" : "60 FPS max"
        ));
        capabilityInfo.setTextSize(13);
        capabilityInfo.setTextColor(Color.parseColor("#8E8E93"));
        capabilityInfo.setPadding(0, dp(16), 0, 0);
        capabilityInfo.setGravity(Gravity.CENTER);
        container.addView(capabilityInfo);
        
        // Auto-recommendation
        LinearLayout recommendation = new LinearLayout(this);
        recommendation.setOrientation(LinearLayout.HORIZONTAL);
        recommendation.setGravity(Gravity.CENTER);
        recommendation.setPadding(0, dp(8), 0, 0);
        
        TextView recText = new TextView(this);
        recText.setText("Recommended for your device: ");
        recText.setTextSize(13);
        recText.setTextColor(Color.parseColor("#8E8E93"));
        recommendation.addView(recText);
        
        TextView recMode = new TextView(this);
        recMode.setText(getRecommendedModeName());
        recMode.setTextSize(13);
        recMode.setTextColor(Color.parseColor("#007AFF"));
        recMode.setTypeface(Typeface.DEFAULT_BOLD);
        recommendation.addView(recMode);
        
        container.addView(recommendation);
        
        setContentView(container);
    }
    
    private FrameLayout createPreviewPanel() {
        FrameLayout panel = new FrameLayout(this);
        
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        bg.setColor(Color.WHITE);
        panel.setBackground(bg);
        panel.setPadding(dp(16), dp(16), dp(16), dp(16));
        
        LinearLayout.LayoutParams panelParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(180));
        panelParams.setMargins(0, dp(8), 0, dp(16));
        panel.setLayoutParams(panelParams);
        
        // Preview content - animated bars showing difference
        LinearLayout previewContent = new LinearLayout(this);
        previewContent.setOrientation(LinearLayout.VERTICAL);
        previewContent.setGravity(Gravity.CENTER);
        
        // Resolution preview
        TextView resLabel = new TextView(this);
        resLabel.setText("Resolution Preview");
        resLabel.setTextSize(14);
        resLabel.setTextColor(Color.parseColor("#8E8E93"));
        previewContent.addView(resLabel);
        
        // Resolution comparison bars
        LinearLayout resBars = new LinearLayout(this);
        resBars.setOrientation(LinearLayout.HORIZONTAL);
        resBars.setGravity(Gravity.CENTER);
        resBars.setPadding(0, dp(8), 0, dp(8));
        
        String[] resolutions = {"720p", "1080p", "4K"};
        int[] barWidths = {60, 90, 130};
        String[] colors = {"#34C759", "#007AFF", "#AF52DE"};
        
        for (int i = 0; i < 3; i++) {
            LinearLayout barContainer = new LinearLayout(this);
            barContainer.setOrientation(LinearLayout.VERTICAL);
            barContainer.setGravity(Gravity.CENTER_HORIZONTAL);
            barContainer.setPadding(dp(8), 0, dp(8), 0);
            
            View bar = new View(this);
            GradientDrawable barBg = new GradientDrawable();
            barBg.setCornerRadius(dp(4));
            barBg.setColor(Color.parseColor(colors[i]));
            bar.setBackground(barBg);
            
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(dp(barWidths[i]), dp(40));
            barContainer.addView(bar, barParams);
            
            TextView label = new TextView(this);
            label.setText(resolutions[i]);
            label.setTextSize(11);
            label.setTextColor(Color.parseColor("#8E8E93"));
            label.setGravity(Gravity.CENTER);
            barContainer.addView(label);
            
            resBars.addView(barContainer);
        }
        
        previewContent.addView(resBars);
        
        // FPS preview
        TextView fpsLabel = new TextView(this);
        fpsLabel.setText("Frame Rate Preview");
        fpsLabel.setTextSize(14);
        fpsLabel.setTextColor(Color.parseColor("#8E8E93"));
        previewContent.addView(fpsLabel);
        
        // FPS comparison
        LinearLayout fpsBars = new LinearLayout(this);
        fpsBars.setOrientation(LinearLayout.HORIZONTAL);
        fpsBars.setGravity(Gravity.CENTER);
        fpsBars.setPadding(0, dp(8), 0, 0);
        
        for (int i = 0; i < 20; i++) {
            View fpsBar = new View(this);
            GradientDrawable fpsBg = new GradientDrawable();
            fpsBg.setCornerRadius(dp(1));
            fpsBg.setColor(Color.parseColor("#007AFF"));
            fpsBar.setBackground(fpsBg);
            
            LinearLayout.LayoutParams fpsParams = new LinearLayout.LayoutParams(dp(4), dp(20 + (i % 5) * 5));
            fpsParams.setMargins(dp(2), 0, dp(2), 0);
            fpsBars.addView(fpsBar, fpsParams);
            
            // Animate bars to show FPS difference
            animateFPSBar(fpsBar, i);
        }
        
        previewContent.addView(fpsBars);
        panel.addView(previewContent);
        
        return panel;
    }
    
    private void animateFPSBar(View bar, int index) {
        ValueAnimator animator = ValueAnimator.ofFloat(0.7f, 1.3f, 0.7f);
        animator.setDuration(800 + index * 50);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a -> {
            float scale = (float) a.getAnimatedValue();
            bar.setScaleY(scale);
        });
        animator.start();
    }
    
    private DisplayModeCard createModeCard(int mode, String icon, String title, 
            String[] specs, String color, String description) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        bg.setColor(Color.WHITE);
        card.setBackground(bg);
        
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dp(6), 0, dp(6));
        card.setLayoutParams(params);
        
        // Top row: Icon, title, checkmark
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        
        // Icon container
        FrameLayout iconContainer = new FrameLayout(this);
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setShape(GradientDrawable.OVAL);
        iconBg.setColor(Color.parseColor(color));
        iconContainer.setBackground(iconBg);
        iconContainer.setPadding(dp(12), dp(12), dp(12), dp(12));
        
        TextView iconView = new TextView(this);
        iconView.setText(icon);
        iconView.setTextSize(24);
        iconView.setGravity(Gravity.CENTER);
        iconContainer.addView(iconView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        
        topRow.addView(iconContainer, new LinearLayout.LayoutParams(dp(56), dp(56)));
        
        // Title and description
        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setPadding(dp(12), 0, dp(12), 0);
        
        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(18);
        titleView.setTextColor(Color.BLACK);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(titleView);
        
        TextView descView = new TextView(this);
        descView.setText(description);
        descView.setTextSize(13);
        descView.setTextColor(Color.parseColor("#8E8E93"));
        textCol.addView(descView);
        
        topRow.addView(textCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        
        // Checkmark
        ImageView checkmark = new ImageView(this);
        checkmark.setImageResource(R.drawable.ic_ui_check_circle);
        checkmark.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        checkmark.setColorFilter(Color.parseColor(color));
        checkmark.setVisibility(mode == selectedMode ? View.VISIBLE : View.GONE);
        topRow.addView(checkmark, new LinearLayout.LayoutParams(dp(28), dp(28)));
        
        card.addView(topRow);
        
        // Specs row
        LinearLayout specsRow = new LinearLayout(this);
        specsRow.setOrientation(LinearLayout.HORIZONTAL);
        specsRow.setGravity(Gravity.CENTER_VERTICAL);
        specsRow.setPadding(dp(56), dp(12), 0, 0);
        
        for (String spec : specs) {
            TextView specView = new TextView(this);
            specView.setText("• " + spec);
            specView.setTextSize(13);
            specView.setTextColor(Color.parseColor("#666666"));
            
            LinearLayout.LayoutParams specParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            specParams.rightMargin = dp(12);
            specsRow.addView(specView, specParams);
        }
        
        card.addView(specsRow);
        
        // Performance meters
        LinearLayout metersRow = new LinearLayout(this);
        metersRow.setOrientation(LinearLayout.VERTICAL);
        metersRow.setPadding(dp(56), dp(12), dp(16), 0);
        
        // Battery meter
        LinearLayout batteryMeter = createMeter("Battery", 
            mode == MODE_BATTERY_SAVING ? 90 : mode == MODE_NORMAL ? 60 : 30, 
            "#34C759");
        metersRow.addView(batteryMeter);
        
        // Performance meter
        LinearLayout perfMeter = createMeter("Performance",
            mode == MODE_PERFORMANCE ? 95 : mode == MODE_NORMAL ? 60 : 35,
            "#AF52DE");
        metersRow.addView(perfMeter);
        
        card.addView(metersRow);
        
        // Create card wrapper
        return new DisplayModeCard(card, mode, checkmark, color);
    }
    
    private LinearLayout createMeter(String label, int value, String color) {
        LinearLayout meter = new LinearLayout(this);
        meter.setOrientation(LinearLayout.HORIZONTAL);
        meter.setGravity(Gravity.CENTER_VERTICAL);
        meter.setPadding(0, dp(4), 0, dp(4));
        
        TextView labelText = new TextView(this);
        labelText.setText(label);
        labelText.setTextSize(12);
        labelText.setTextColor(Color.parseColor("#8E8E93"));
        labelText.setWidth(dp(80));
        meter.addView(labelText);
        
        // Progress bar
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(value);
        bar.setScaleY(0.5f);
        
        // Set progress color
        GradientDrawable progressBg = new GradientDrawable();
        progressBg.setCornerRadius(dp(4));
        progressBg.setColor(Color.parseColor("#E5E5EA"));
        bar.setBackground(progressBg);
        
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(0, dp(16), 1);
        barParams.rightMargin = dp(8);
        meter.addView(bar, barParams);
        
        // Percentage text
        TextView valueText = new TextView(this);
        valueText.setText(value + "%");
        valueText.setTextSize(11);
        valueText.setTextColor(Color.parseColor(color));
        valueText.setTypeface(Typeface.DEFAULT_BOLD);
        meter.addView(valueText);
        
        return meter;
    }
    
    private void selectMode(int mode) {
        selectedMode = mode;
        prefs.edit().putInt(MODE_KEY, mode).apply();
        
        // Update UI
        for (DisplayModeCard card : modeCards) {
            card.setSelected(card.getMode() == mode);
        }
        
        // Show feedback
        String modeName = mode == MODE_BATTERY_SAVING ? "Battery Saving" :
            mode == MODE_NORMAL ? "Normal" : "Performance";
        Toast.makeText(this, "Display mode set to " + modeName, Toast.LENGTH_SHORT).show();
    }
    
    private String getDeviceName() {
        return android.os.Build.MODEL;
    }
    
    private String getRecommendedModeName() {
        if (!supports4K && !supports120Hz) {
            return "Battery Saving";
        } else if (supports4K && supports120Hz) {
            return "Performance";
        }
        return "Normal";
    }
    
    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
    
    /**
     * Helper class for mode cards
     */
    private class DisplayModeCard {
        private LinearLayout view;
        private int mode;
        private ImageView checkmark;
        private String color;
        private boolean isSelected = false;
        
        public DisplayModeCard(LinearLayout view, int mode, ImageView checkmark, String color) {
            this.view = view;
            this.mode = mode;
            this.checkmark = checkmark;
            this.color = color;
            
            view.setOnClickListener(v -> selectMode(mode));
            
            // Touch feedback
            view.setOnTouchListener((v, event) -> {
                switch (event.getAction()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        v.animate().scaleX(0.98f).scaleY(0.98f).setDuration(100).start();
                        break;
                    case android.view.MotionEvent.ACTION_UP:
                    case android.view.MotionEvent.ACTION_CANCEL:
                        v.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
                        break;
                }
                return false;
            });
        }
        
        public LinearLayout getView() {
            return view;
        }
        
        public int getMode() {
            return mode;
        }
        
        public void setSelected(boolean selected) {
            isSelected = selected;
            
            if (selected) {
                checkmark.setVisibility(View.VISIBLE);
                checkmark.setScaleX(0f);
                checkmark.setScaleY(0f);
                checkmark.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(300)
                    .setInterpolator(new OvershootInterpolator())
                    .start();
                
                // Highlight card
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(16));
                bg.setColor(Color.parseColor("#F0F5FF"));
                view.setBackground(bg);
            } else {
                checkmark.setVisibility(View.GONE);
                
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(16));
                bg.setColor(Color.WHITE);
                view.setBackground(bg);
            }
        }
        
        public boolean isSelected() {
            return isSelected;
        }
        
        private int dp(int value) {
            return (int) (value * getResources().getDisplayMetrics().density);
        }
    }
    
    /**
     * Get current display mode
     */
    public static int getCurrentMode(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(MODE_KEY, MODE_NORMAL);
    }
    
    /**
     * Set display mode
     */
    public static void setMode(Context context, int mode) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(MODE_KEY, mode).apply();
    }
}