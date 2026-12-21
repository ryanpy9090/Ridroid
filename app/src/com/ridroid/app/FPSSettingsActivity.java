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
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * FPS (Frame Rate) Settings UI - iOS Style
 * Options: 120 FPS, 60 FPS, Auto
 */
public class FPSSettingsActivity extends Activity {
    
    public static final String PREFS_NAME = "fps_settings";
    public static final String FPS_MODE = "fps_mode";
    public static final int FPS_120 = 120;
    public static final int FPS_60 = 60;
    public static final int FPS_AUTO = 0;
    
    private int selectedFPS = FPS_AUTO;
    private LinearLayout container;
    private FPSOptionView[] options = new FPSOptionView[3];
    private SharedPreferences prefs;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        selectedFPS = prefs.getInt(FPS_MODE, FPS_AUTO);
        createUI();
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
        
        // Title
        TextView title = new TextView(this);
        title.setText("Frame Rate");
        title.setTextSize(28);
        title.setTextColor(Color.BLACK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title);
        
        // Description
        TextView description = new TextView(this);
        description.setText("Choose display smoothness");
        description.setTextSize(16);
        description.setTextColor(Color.parseColor("#8E8E93"));
        description.setPadding(0, dp(4), 0, 0);
        header.addView(description);
        
        container.addView(header);
        
        // Preview animation card
        FrameLayout previewCard = createPreviewCard();
        container.addView(previewCard);
        
        // FPS Options
        options[0] = createFPSOption(FPS_120, "🚀", "Ultra Smooth", "120 FPS", "Best for gaming and smooth scrolling. Uses more battery.", "#34C759");
        options[1] = createFPSOption(FPS_60, "🔋", "Power Saving", "60 FPS", "Balanced performance and battery life.", "#007AFF");
        options[2] = createFPSOption(FPS_AUTO, "🔄", "Adaptive", "Auto", "Automatically adjusts to content and battery.", "#FF9500");
        
        for (FPSOptionView option : options) {
            container.addView(option.getView());
            if (option.getFPS() == selectedFPS) {
                option.setSelected(true);
            }
        }
        
        // Info footer
        TextView footer = new TextView(this);
        footer.setText("Changes will apply on next app restart");
        footer.setTextSize(13);
        footer.setTextColor(Color.parseColor("#8E8E93"));
        footer.setPadding(0, dp(24), 0, 0);
        footer.setGravity(Gravity.CENTER);
        container.addView(footer);
        
        setContentView(container);
    }
    
    private FrameLayout createPreviewCard() {
        FrameLayout card = new FrameLayout(this);
        card.setBackgroundColor(Color.WHITE);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(16));
        bg.setColor(Color.WHITE);
        card.setBackground(bg);
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(0, dp(8), 0, dp(16));
        
        // Preview content
        LinearLayout previewContent = new LinearLayout(this);
        previewContent.setOrientation(LinearLayout.VERTICAL);
        previewContent.setGravity(Gravity.CENTER);
        
        // Animated FPS number
        TextView fpsNumber = new TextView(this);
        fpsNumber.setText("60");
        fpsNumber.setTextSize(64);
        fpsNumber.setTextColor(Color.parseColor("#007AFF"));
        fpsNumber.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        fpsNumber.setGravity(Gravity.CENTER);
        previewContent.addView(fpsNumber);
        
        TextView fpsLabel = new TextView(this);
        fpsLabel.setText("FPS");
        fpsLabel.setTextSize(16);
        fpsLabel.setTextColor(Color.parseColor("#8E8E93"));
        fpsLabel.setGravity(Gravity.CENTER);
        previewContent.addView(fpsLabel);
        
        // Animated bars to show FPS difference
        LinearLayout barsContainer = new LinearLayout(this);
        barsContainer.setOrientation(LinearLayout.HORIZONTAL);
        barsContainer.setGravity(Gravity.CENTER);
        barsContainer.setPadding(0, dp(16), 0, 0);
        
        for (int i = 0; i < 12; i++) {
            View bar = new View(this);
            GradientDrawable barBg = new GradientDrawable();
            barBg.setCornerRadius(dp(2));
            barBg.setColor(Color.parseColor("#007AFF"));
            bar.setBackground(barBg);
            
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(dp(4), dp(20 + (i % 3) * 10));
            barParams.setMargins(dp(2), 0, dp(2), 0);
            barsContainer.addView(bar, barParams);
            
            // Animate bars
            animateBar(bar, i);
        }
        
        previewContent.addView(barsContainer);
        card.addView(previewContent);
        container.addView(card, cardParams);
        
        return card;
    }
    
    private void animateBar(View bar, int index) {
        ValueAnimator animator = ValueAnimator.ofFloat(0.5f, 1.5f, 0.5f);
        animator.setDuration(1000 + index * 100);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a -> {
            float scale = (float) a.getAnimatedValue();
            bar.setScaleY(scale);
        });
        animator.start();
    }
    
    private FPSOptionView createFPSOption(int fps, String emoji, String title, String value, String desc, String color) {
        LinearLayout optionContainer = new LinearLayout(this);
        optionContainer.setOrientation(LinearLayout.HORIZONTAL);
        optionContainer.setGravity(Gravity.CENTER_VERTICAL);
        optionContainer.setPadding(dp(16), dp(16), dp(16), dp(16));
        
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        bg.setColor(Color.WHITE);
        optionContainer.setBackground(bg);
        
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dp(4), 0, dp(4));
        optionContainer.setLayoutParams(params);
        
        // Emoji/Battery icon
        TextView emojiView = new TextView(this);
        emojiView.setText(emoji);
        emojiView.setTextSize(28);
        emojiView.setGravity(Gravity.CENTER);
        optionContainer.addView(emojiView, new LinearLayout.LayoutParams(dp(50), LinearLayout.LayoutParams.WRAP_CONTENT));
        
        // Text content
        LinearLayout textContent = new LinearLayout(this);
        textContent.setOrientation(LinearLayout.VERTICAL);
        textContent.setPadding(dp(8), 0, dp(8), 0);
        
        // Title row
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        
        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(17);
        titleView.setTextColor(Color.BLACK);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleRow.addView(titleView);
        
        // Value badge
        TextView valueBadge = new TextView(this);
        valueBadge.setText(value);
        valueBadge.setTextSize(12);
        valueBadge.setTextColor(Color.WHITE);
        valueBadge.setPadding(dp(8), dp(2), dp(8), dp(2));
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setCornerRadius(dp(10));
        badgeBg.setColor(Color.parseColor(color));
        valueBadge.setBackground(badgeBg);
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        badgeParams.leftMargin = dp(8);
        titleRow.addView(valueBadge, badgeParams);
        
        textContent.addView(titleRow);
        
        // Description
        TextView descView = new TextView(this);
        descView.setText(desc);
        descView.setTextSize(13);
        descView.setTextColor(Color.parseColor("#8E8E93"));
        descView.setPadding(0, dp(4), 0, 0);
        textContent.addView(descView);
        
        optionContainer.addView(textContent, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        
        // Selection indicator
        ImageView checkIcon = new ImageView(this);
        checkIcon.setImageResource(R.drawable.ic_ui_check_circle);
        checkIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        checkIcon.setColorFilter(Color.parseColor(color));
        checkIcon.setVisibility(fps == selectedFPS ? View.VISIBLE : View.GONE);
        optionContainer.addView(checkIcon, new LinearLayout.LayoutParams(dp(24), dp(24)));
        
        return new FPSOptionView(optionContainer, fps, checkIcon, color);
    }
    
    private void selectFPS(int fps) {
        selectedFPS = fps;
        prefs.edit().putInt(FPS_MODE, fps).apply();
        
        // Update UI
        for (FPSOptionView option : options) {
            option.setSelected(option.getFPS() == fps);
        }
        
        // Animate selection
        Toast.makeText(this, "Frame rate set to " + (fps == FPS_AUTO ? "Auto" : fps + " FPS"), Toast.LENGTH_SHORT).show();
    }
    
    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
    
    /**
     * Helper class to manage FPS option views
     */
    private class FPSOptionView {
        private LinearLayout view;
        private int fps;
        private ImageView checkIcon;
        private String color;
        private boolean isSelected = false;
        
        public FPSOptionView(LinearLayout view, int fps, ImageView checkIcon, String color) {
            this.view = view;
            this.fps = fps;
            this.checkIcon = checkIcon;
            this.color = color;
            
            view.setOnClickListener(v -> selectFPS(fps));
            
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
        
        public int getFPS() {
            return fps;
        }
        
        public void setSelected(boolean selected) {
            isSelected = selected;
            
            if (selected) {
                checkIcon.setVisibility(View.VISIBLE);
                checkIcon.setScaleX(0f);
                checkIcon.setScaleY(0f);
                checkIcon.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(300)
                    .setInterpolator(new OvershootInterpolator())
                    .start();
                
                // Highlight background
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(12));
                bg.setColor(Color.parseColor("#F0F5FF"));
                view.setBackground(bg);
            } else {
                checkIcon.setVisibility(View.GONE);
                
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(12));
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
     * Get current FPS setting
     */
    public static int getCurrentFPS(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(FPS_MODE, FPS_AUTO);
    }
    
    /**
     * Set FPS setting
     */
    public static void setFPS(Context context, int fps) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(FPS_MODE, fps).apply();
    }
}