// SPDX-License-Identifier: GPL-3.0-or-later
package com.ridroid.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * iOS-style Safari Browser for Ridroid
 * Features: iOS 15+ bottom address bar, smooth animations, tab groups
 */
public class SafariActivity extends Activity {
    // UI Components
    private FrameLayout rootLayout;
    private WebView webView;
    private LinearLayout addressBarContainer;
    private FrameLayout addressBar;
    private EditText addressInput;
    private ImageView reloadButton, shareButton, bookmarksButton, tabsButton, pageMenuButton;
    private ImageView backButton, forwardButton;
    private ProgressBar loadingProgress;
    private LinearLayout bottomToolbar;
    private TextView tabCount;
    
    // State
    private boolean isPrivateMode = false;
    private boolean isAddressBarFocused = false;
    private int openTabs = 1;
    private float addressBarTranslationY = 0;
    private float lastScrollY = 0;
    
    // Tab management
    private List<BrowserTab> tabs = new ArrayList<>();
    private int currentTabIndex = 0;
    
    private Handler handler = new Handler(Looper.getMainLooper());
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createUI();
        loadUrl("https://www.google.com");
    }
    
    @SuppressLint("SetJavaScriptEnabled")
    private void createUI() {
        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.parseColor("#F2F2F7"));
        
        // WebView
        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setSupportZoom(true);
        webView.getSettings().setBuiltInZoomControls(true);
        webView.getSettings().setDisplayZoomControls(false);
        webView.setWebViewClient(new SafariWebViewClient());
        webView.setWebChromeClient(new SafariWebChromeClient());
        webView.setBackgroundColor(Color.WHITE);
        
        // Track scroll for address bar animation
        webView.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            handleScroll(scrollY, oldScrollY);
        });
        
        rootLayout.addView(webView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        
        // Loading progress bar
        loadingProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        loadingProgress.setMax(100);
        loadingProgress.setVisibility(View.GONE);
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, dp(3));
        progressParams.topMargin = dp(50);
        rootLayout.addView(loadingProgress, progressParams);
        
        // Bottom address bar (iOS 15+ style)
        createAddressBar();
        
        setContentView(rootLayout);
    }
    
    private void createAddressBar() {
        addressBarContainer = new LinearLayout(this);
        addressBarContainer.setOrientation(LinearLayout.VERTICAL);
        addressBarContainer.setGravity(Gravity.BOTTOM);
        FrameLayout.LayoutParams containerParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        containerParams.gravity = Gravity.BOTTOM;
        rootLayout.addView(addressBarContainer, containerParams);
        
        // Bottom toolbar
        bottomToolbar = new LinearLayout(this);
        bottomToolbar.setOrientation(LinearLayout.HORIZONTAL);
        bottomToolbar.setGravity(Gravity.CENTER);
        bottomToolbar.setBackgroundColor(Color.WHITE);
        bottomToolbar.setPadding(dp(16), dp(12), dp(16), dp(28));
        
        // Back button
        backButton = createToolbarButton(R.drawable.ic_ui_back, v -> goBack());
        backButton.setAlpha(0.3f);
        bottomToolbar.addView(backButton, createToolbarParams());
        
        // Forward button
        forwardButton = createToolbarButton(R.drawable.ic_ui_chevron, v -> goForward());
        forwardButton.setAlpha(0.3f);
        forwardButton.setRotation(180f);
        bottomToolbar.addView(forwardButton, createToolbarParams());
        
        // Spacer
        View spacer = new View(this);
        bottomToolbar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        
        // Share button
        shareButton = createToolbarButton(R.drawable.ic_safari_share, v -> sharePage());
        bottomToolbar.addView(shareButton, createToolbarParams());
        
        // Bookmarks button
        bookmarksButton = createToolbarButton(R.drawable.ic_safari_bookmarks, v -> showBookmarks());
        bottomToolbar.addView(bookmarksButton, createToolbarParams());
        
        // Tabs button with count
        FrameLayout tabsContainer = new FrameLayout(this);
        tabsButton = new ImageView(this);
        tabsButton.setImageResource(R.drawable.ic_safari_tabs);
        tabsButton.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        tabsButton.setOnClickListener(v -> showTabs());
        tabsContainer.addView(tabsButton, new FrameLayout.LayoutParams(dp(28), dp(28)));
        
        tabCount = new TextView(this);
        tabCount.setTextSize(11);
        tabCount.setTextColor(Color.WHITE);
        tabCount.setTypeface(Typeface.DEFAULT_BOLD);
        tabCount.setGravity(Gravity.CENTER);
        tabCount.setBackgroundColor(Color.parseColor("#007AFF"));
        GradientDrawable badge = new GradientDrawable();
        badge.setShape(GradientDrawable.OVAL);
        badge.setColor(Color.parseColor("#007AFF"));
        tabCount.setBackground(badge);
        tabCount.setText(String.valueOf(openTabs));
        tabCount.setPadding(dp(3), dp(1), dp(3), dp(1));
        FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        badgeParams.gravity = Gravity.TOP | Gravity.END;
        badgeParams.rightMargin = dp(-4);
        badgeParams.topMargin = dp(-4);
        tabsContainer.addView(tabCount, badgeParams);
        
        bottomToolbar.addView(tabsContainer, createToolbarParams());
        
        addressBarContainer.addView(bottomToolbar);
        
        // Address bar
        addressBar = new FrameLayout(this);
        addressBar.setBackgroundResource(R.drawable.safari_address_bg);
        addressBar.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams addressParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        addressParams.setMargins(dp(8), 0, dp(8), dp(8));
        addressBarContainer.addView(addressBar, addressParams);
        
        // Address bar content
        LinearLayout addressContent = new LinearLayout(this);
        addressContent.setOrientation(LinearLayout.HORIZONTAL);
        addressContent.setGravity(Gravity.CENTER_VERTICAL);
        
        // Lock icon (for HTTPS)
        ImageView lockIcon = new ImageView(this);
        lockIcon.setImageResource(R.drawable.ic_ui_check_circle);
        lockIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        lockIcon.setColorFilter(Color.parseColor("#34C759"));
        lockIcon.setPadding(0, 0, dp(6), 0);
        addressContent.addView(lockIcon, new LinearLayout.LayoutParams(dp(16), dp(16)));
        
        // URL input
        addressInput = new EditText(this);
        addressInput.setBackground(null);
        addressInput.setHint("Search or enter website");
        addressInput.setTextSize(15);
        addressInput.setTextColor(Color.BLACK);
        addressInput.setHintTextColor(Color.parseColor("#8E8E93"));
        addressInput.setSingleLine();
        addressInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
        addressInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_GO) {
                loadUrl(addressInput.getText().toString());
                addressInput.clearFocus();
                return true;
            }
            return false;
        });
        addressInput.setOnFocusChangeListener((v, hasFocus) -> {
            isAddressBarFocused = hasFocus;
            animateAddressBarFocus(hasFocus);
        });
        addressContent.addView(addressInput, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        
        // Reload button
        reloadButton = new ImageView(this);
        reloadButton.setImageResource(R.drawable.ic_safari_reload);
        reloadButton.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        reloadButton.setOnClickListener(v -> reload());
        addressContent.addView(reloadButton, new LinearLayout.LayoutParams(dp(24), dp(24)));
        
        addressBar.addView(addressContent);
        
        // Page menu button (aA)
        pageMenuButton = new ImageView(this);
        pageMenuButton.setImageResource(R.drawable.ic_safari_page_menu);
        pageMenuButton.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        pageMenuButton.setOnClickListener(v -> showPageMenu());
        addressBar.addView(pageMenuButton, new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.END | Gravity.CENTER_VERTICAL));
    }
    
    private ImageView createToolbarButton(int iconRes, View.OnClickListener listener) {
        ImageView btn = new ImageView(this);
        btn.setImageResource(iconRes);
        btn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        btn.setColorFilter(Color.parseColor("#007AFF"));
        btn.setOnClickListener(listener);
        
        // Touch feedback
        btn.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
                    break;
            }
            return false;
        });
        
        return btn;
    }
    
    private LinearLayout.LayoutParams createToolbarParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(44), dp(44));
        params.rightMargin = dp(4);
        return params;
    }
    
    private void handleScroll(int scrollY, int oldScrollY) {
        float delta = scrollY - oldScrollY;
        
        // Hide/show address bar based on scroll direction
        if (scrollY > dp(100) && delta > 0) {
            // Scrolling down - hide address bar
            animateAddressBar(true);
        } else if (delta < -dp(10)) {
            // Scrolling up - show address bar
            animateAddressBar(false);
        }
    }
    
    private void animateAddressBar(boolean hide) {
        float targetY = hide ? addressBarContainer.getHeight() : 0;
        if (Math.abs(addressBarTranslationY - targetY) < dp(5)) return;
        
        addressBarTranslationY = targetY;
        addressBarContainer.animate()
            .translationY(targetY)
            .setDuration(300)
            .setInterpolator(new DecelerateInterpolator())
            .start();
    }
    
    private void animateAddressBarFocus(boolean focused) {
        if (focused) {
            addressBar.animate()
                .scaleX(1.02f)
                .scaleY(1.02f)
                .setDuration(200)
                .start();
        } else {
            addressBar.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(200)
                .start();
        }
    }
    
    private void loadUrl(String url) {
        String finalUrl = formatUrl(url);
        webView.loadUrl(finalUrl);
        addressInput.setText(finalUrl);
    }
    
    private String formatUrl(String input) {
        if (TextUtils.isEmpty(input)) return "https://www.google.com";
        
        // Check if it's a URL or search query
        boolean isUrl = Pattern.compile("^[a-zA-Z]+://").matcher(input).find() ||
            input.contains(".") && !input.contains(" ");
        
        if (isUrl) {
            if (!input.startsWith("http://") && !input.startsWith("https://")) {
                return "https://" + input;
            }
            return input;
        }
        
        // Search query
        return "https://www.google.com/search?q=" + Uri.encode(input);
    }
    
    private void reload() {
        webView.reload();
        animateReloadButton();
    }
    
    private void animateReloadButton() {
        reloadButton.animate()
            .rotationBy(360f)
            .setDuration(500)
            .setInterpolator(new DecelerateInterpolator())
            .start();
    }
    
    private void goBack() {
        if (webView.canGoBack()) {
            webView.goBack();
        }
    }
    
    private void goForward() {
        if (webView.canGoForward()) {
            webView.goForward();
        }
    }
    
    private void sharePage() {
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_TEXT, webView.getUrl());
        startActivity(Intent.createChooser(share, "Share"));
    }
    
    private void showBookmarks() {
        Toast.makeText(this, "Bookmarks", Toast.LENGTH_SHORT).show();
    }
    
    private void showTabs() {
        // Show tab switcher
        animateTabsButton();
    }
    
    private void animateTabsButton() {
        tabsButton.animate()
            .scaleX(0.8f)
            .scaleY(0.8f)
            .setDuration(100)
            .withEndAction(() -> {
                tabsButton.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .setInterpolator(new OvershootInterpolator())
                    .start();
            })
            .start();
    }
    
    private void showPageMenu() {
        // Show aA menu (reader mode, font size, etc.)
        Toast.makeText(this, "Page Settings", Toast.LENGTH_SHORT).show();
    }
    
    private void updateNavigationButtons() {
        backButton.setAlpha(webView.canGoBack() ? 1f : 0.3f);
        forwardButton.setAlpha(webView.canGoForward() ? 1f : 0.3f);
    }
    
    private void togglePrivateMode() {
        isPrivateMode = !isPrivateMode;
        
        if (isPrivateMode) {
            rootLayout.setBackgroundColor(Color.parseColor("#1C1C1E"));
            addressBar.setBackgroundResource(R.drawable.safari_address_bg_dark);
            bottomToolbar.setBackgroundColor(Color.parseColor("#2C2C2E"));
            addressInput.setTextColor(Color.WHITE);
            addressInput.setHintTextColor(Color.parseColor("#8E8E93"));
        } else {
            rootLayout.setBackgroundColor(Color.parseColor("#F2F2F7"));
            addressBar.setBackgroundResource(R.drawable.safari_address_bg);
            bottomToolbar.setBackgroundColor(Color.WHITE);
            addressInput.setTextColor(Color.BLACK);
            addressInput.setHintTextColor(Color.parseColor("#8E8E93"));
        }
    }
    
    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
    
    // WebView Client
    private class SafariWebViewClient extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return false;
        }
        
        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            super.onPageStarted(view, url, favicon);
            loadingProgress.setVisibility(View.VISIBLE);
            loadingProgress.setProgress(0);
            addressInput.setText(url);
        }
        
        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            loadingProgress.setVisibility(View.GONE);
            updateNavigationButtons();
        }
    }
    
    // WebChrome Client for progress
    private class SafariWebChromeClient extends WebChromeClient {
        @Override
        public void onProgressChanged(WebView view, int newProgress) {
            super.onProgressChanged(view, newProgress);
            loadingProgress.setProgress(newProgress);
            
            if (newProgress == 100) {
                loadingProgress.animate()
                    .alpha(0f)
                    .setDuration(300)
                    .withEndAction(() -> loadingProgress.setVisibility(View.GONE))
                    .start();
            }
        }
        
        @Override
        public void onReceivedTitle(WebView view, String title) {
            super.onReceivedTitle(view, title);
        }
    }
    
    // Tab data class
    private static class BrowserTab {
        String url;
        String title;
        Bitmap thumbnail;
        
        BrowserTab(String url) {
            this.url = url;
        }
    }
    
    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}