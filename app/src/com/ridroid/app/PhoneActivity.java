// SPDX-License-Identifier: GPL-3.0-or-later
package com.ridroid.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * iOS-style Phone App for Ridroid
 * Features: Favorites, Recents, Contacts, Keypad, Call UI
 */
public class PhoneActivity extends Activity {
    // Tabs
    private enum Tab { FAVORITES, RECENTS, CONTACTS, KEYPAD }
    private Tab currentTab = Tab.KEYPAD;
    
    // Call states
    private enum CallState { IDLE, INCOMING, OUTGOING, ACTIVE, ENDED }
    private CallState callState = CallState.IDLE;
    
    // UI Components
    private LinearLayout rootLayout;
    private LinearLayout tabContent;
    private LinearLayout tabBar;
    private TextView[] tabLabels = new TextView[4];
    private ImageView[] tabIcons = new ImageView[4];
    
    // Call screen
    private FrameLayout callScreen;
    private TextView callerName, callerStatus, callTimer;
    private ImageView callerAvatar;
    private ImageView acceptButton, declineButton;
    private LinearLayout callActions;
    private boolean isMuted = false, isSpeaker = false;
    
    // Keypad
    private TextView keypadDisplay;
    private StringBuilder phoneNumber = new StringBuilder();
    
    // Contacts data
    private List<Contact> contacts = new ArrayList<>();
    private List<CallRecord> recents = new ArrayList<>();
    
    private Handler handler = new Handler(Looper.getMainLooper());
    private long callStartTime = 0;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadData();
        createUI();
    }
    
    private void loadData() {
        // Sample contacts
        contacts.add(new Contact("Mom", "+1-555-0100", R.drawable.ic_launcher_foreground));
        contacts.add(new Contact("Dad", "+1-555-0101", R.drawable.ic_launcher_foreground));
        contacts.add(new Contact("Work", "+1-555-0199", R.drawable.ic_launcher_foreground));
        contacts.add(new Contact("John", "+1-555-0123", R.drawable.ic_launcher_foreground));
        contacts.add(new Contact("Sarah", "+1-555-0456", R.drawable.ic_launcher_foreground));
        
        // Sample recents
        recents.add(new CallRecord("Mom", "+1-555-0100", System.currentTimeMillis() - 3600000, true, 120));
        recents.add(new CallRecord("John", "+1-555-0123", System.currentTimeMillis() - 7200000, false, 0));
        recents.add(new CallRecord("Work", "+1-555-0199", System.currentTimeMillis() - 86400000, true, 300));
    }
    
    private void createUI() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Color.parseColor("#F2F2F7"));
        
        // Tab content
        tabContent = new LinearLayout(this);
        tabContent.setOrientation(LinearLayout.VERTICAL);
        tabContent.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        rootLayout.addView(tabContent);
        
        // Tab bar
        createTabBar();
        rootLayout.addView(tabBar);
        
        setContentView(rootLayout);
        showTab(Tab.KEYPAD);
    }
    
    private void createTabBar() {
        tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setBackgroundColor(Color.WHITE);
        tabBar.setGravity(Gravity.CENTER);
        tabBar.setPadding(0, dp(8), 0, dp(20));
        
        // Add top border
        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#C6C6C8"));
        
        Tab[] tabs = Tab.values();
        String[] names = {"Favorites", "Recents", "Contacts", "Keypad"};
        int[] icons = {R.drawable.ic_ui_home_apps, R.drawable.ic_ui_home_diagnostics, 
            R.drawable.ic_ui_home_device, R.drawable.ic_phone_keypad};
        
        for (int i = 0; i < tabs.length; i++) {
            LinearLayout tab = createTabItem(names[i], icons[i], tabs[i], i);
            tab.setLayoutParams(new LinearLayout.LayoutParams(0, dp(56), 1));
            tabBar.addView(tab);
        }
    }
    
    private LinearLayout createTabItem(String name, int iconRes, Tab tab, int index) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setOnClickListener(v -> showTab(tab));
        
        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(Color.parseColor("#8E8E93"));
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        item.addView(icon, new LinearLayout.LayoutParams(dp(28), dp(28)));
        
        TextView label = new TextView(this);
        label.setText(name);
        label.setTextSize(10);
        label.setTextColor(Color.parseColor("#8E8E93"));
        label.setGravity(Gravity.CENTER);
        item.addView(label);
        
        tabLabels[index] = label;
        tabIcons[index] = icon;
        
        return item;
    }
    
    private void showTab(Tab tab) {
        currentTab = tab;
        tabContent.removeAllViews();
        updateTabSelection();
        
        switch (tab) {
            case FAVORITES:
                showFavorites();
                break;
            case RECENTS:
                showRecents();
                break;
            case CONTACTS:
                showContacts();
                break;
            case KEYPAD:
                showKeypad();
                break;
        }
    }
    
    private void updateTabSelection() {
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            boolean selected = currentTab == tabs[i];
            int color = selected ? Color.parseColor("#007AFF") : Color.parseColor("#8E8E93");
            tabLabels[i].setTextColor(color);
            tabIcons[i].setColorFilter(color);
        }
    }
    
    // ============== KEYPAD ==============
    private void showKeypad() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER);
        
        // Display
        keypadDisplay = new TextView(this);
        keypadDisplay.setTextSize(34);
        keypadDisplay.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        keypadDisplay.setTextColor(Color.BLACK);
        keypadDisplay.setGravity(Gravity.CENTER);
        keypadDisplay.setPadding(dp(20), dp(40), dp(20), dp(20));
        keypadDisplay.setSingleLine();
        keypadDisplay.setEllipsize(TextUtils.TruncateAt.END);
        container.addView(keypadDisplay, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        
        // Keypad grid
        LinearLayout keypadGrid = new LinearLayout(this);
        keypadGrid.setOrientation(LinearLayout.VERTICAL);
        keypadGrid.setGravity(Gravity.CENTER);
        
        String[][] keys = {
            {"1", "2", "3"},
            {"4", "5", "6"},
            {"7", "8", "9"},
            {"*", "0", "#"}
        };
        String[][] subtexts = {
            {"", "ABC", "DEF"},
            {"GHI", "JKL", "MNO"},
            {"PQRS", "TUV", "WXYZ"},
            {"", "+", ""}
        };
        
        for (int row = 0; row < 4; row++) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setGravity(Gravity.CENTER);
            rowLayout.setPadding(0, dp(6), 0, dp(6));
            
            for (int col = 0; col < 3; col++) {
                View key = createKeypadKey(keys[row][col], subtexts[row][col]);
                rowLayout.addView(key);
            }
            keypadGrid.addView(rowLayout);
        }
        
        container.addView(keypadGrid, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        
        // Call button
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER);
        actionRow.setPadding(0, dp(16), 0, dp(16));
        
        // Delete button
        ImageView deleteBtn = new ImageView(this);
        deleteBtn.setImageResource(R.drawable.ic_ui_back);
        deleteBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        deleteBtn.setPadding(dp(16), dp(16), dp(16), dp(16));
        deleteBtn.setOnClickListener(v -> deleteDigit());
        deleteBtn.setVisibility(View.INVISIBLE);
        deleteBtn.setId(View.generateViewId());
        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(dp(72), dp(72));
        deleteParams.rightMargin = dp(40);
        actionRow.addView(deleteBtn, deleteParams);
        
        // Call button
        ImageView callBtn = new ImageView(this);
        callBtn.setBackgroundResource(R.drawable.phone_call_accept);
        callBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        callBtn.setOnClickListener(v -> makeCall());
        actionRow.addView(callBtn, new LinearLayout.LayoutParams(dp(72), dp(72)));
        
        // Spacer
        View spacer = new View(this);
        actionRow.addView(spacer, new LinearLayout.LayoutParams(dp(72), dp(72)));
        
        container.addView(actionRow);
        tabContent.addView(container);
    }
    
    private View createKeypadKey(String number, String subtext) {
        FrameLayout key = new FrameLayout(this);
        
        // Background circle
        View bg = new View(this);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.parseColor("#33707072"));
        bg.setBackground(circle);
        key.addView(bg, new FrameLayout.LayoutParams(dp(72), dp(72), Gravity.CENTER));
        
        // Touch feedback
        key.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    bg.animate().scaleX(0.95f).scaleY(0.95f).setDuration(100).start();
                    break;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    bg.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
                    break;
            }
            return false;
        });
        
        key.setOnClickListener(v -> addDigit(number));
        
        // Number
        TextView numText = new TextView(this);
        numText.setText(number);
        numText.setTextSize(32);
        numText.setTextColor(Color.WHITE);
        numText.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        numText.setGravity(Gravity.CENTER);
        key.addView(numText, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER));
        
        // Subtext
        if (!subtext.isEmpty()) {
            TextView sub = new TextView(this);
            sub.setText(subtext);
            sub.setTextSize(10);
            sub.setTextColor(Color.parseColor("#99FFFFFF"));
            sub.setGravity(Gravity.CENTER);
            sub.setAllCaps(true);
            key.addView(sub, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
            
            FrameLayout.LayoutParams subParams = (FrameLayout.LayoutParams) sub.getLayoutParams();
            subParams.bottomMargin = dp(8);
        }
        
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(84), dp(84));
        params.setMargins(dp(4), dp(2), dp(4), dp(2));
        key.setLayoutParams(params);
        
        return key;
    }
    
    private void addDigit(String digit) {
        if (phoneNumber.length() < 15) {
            phoneNumber.append(digit);
            updateKeypadDisplay();
        }
    }
    
    private void deleteDigit() {
        if (phoneNumber.length() > 0) {
            phoneNumber.deleteCharAt(phoneNumber.length() - 1);
            updateKeypadDisplay();
        }
    }
    
    private void updateKeypadDisplay() {
        String formatted = formatPhoneNumber(phoneNumber.toString());
        keypadDisplay.setText(formatted);
    }
    
    private String formatPhoneNumber(String number) {
        if (number.length() <= 3) return number;
        if (number.length() <= 6) return number.substring(0, 3) + "-" + number.substring(3);
        return number.substring(0, 3) + "-" + number.substring(3, 6) + "-" + number.substring(6);
    }
    
    // ============== CONTACTS ==============
    private void showContacts() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        
        // Search bar
        LinearLayout search = createSearchBar();
        container.addView(search);
        
        // Contact list
        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackgroundColor(Color.WHITE);
        
        for (Contact c : contacts) {
            list.addView(createContactRow(c));
        }
        
        scroll.addView(list);
        container.addView(scroll, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        
        tabContent.addView(container);
    }
    
    private LinearLayout createSearchBar() {
        LinearLayout search = new LinearLayout(this);
        search.setOrientation(LinearLayout.HORIZONTAL);
        search.setBackgroundColor(Color.parseColor("#E5E5EA"));
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(dp(12), dp(8), dp(12), dp(8));
        search.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_ui_search);
        icon.setColorFilter(Color.parseColor("#8E8E93"));
        search.addView(icon);
        
        TextView hint = new TextView(this);
        hint.setText("Search");
        hint.setTextColor(Color.parseColor("#8E8E93"));
        hint.setTextSize(17);
        hint.setPadding(dp(8), 0, 0, 0);
        search.addView(hint);
        
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(36));
        params.setMargins(dp(16), dp(8), dp(16), dp(8));
        search.setLayoutParams(params);
        
        return search;
    }
    
    private LinearLayout createContactRow(Contact contact) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.setBackgroundColor(Color.WHITE);
        row.setOnClickListener(v -> showContactDetail(contact));
        
        // Avatar
        ImageView avatar = new ImageView(this);
        avatar.setImageResource(contact.avatarRes);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#007AFF"));
        avatar.setBackground(bg);
        row.addView(avatar, new LinearLayout.LayoutParams(dp(44), dp(44)));
        
        // Info
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), 0, 0, 0);
        
        TextView name = new TextView(this);
        name.setText(contact.name);
        name.setTextSize(17);
        name.setTextColor(Color.BLACK);
        info.addView(name);
        
        row.addView(info, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        
        // Call button
        ImageView callBtn = new ImageView(this);
        callBtn.setImageResource(R.drawable.ic_phone_call);
        callBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        callBtn.setOnClickListener(v -> callContact(contact));
        row.addView(callBtn, new LinearLayout.LayoutParams(dp(44), dp(44)));
        
        // Divider
        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#C6C6C8"));
        row.addView(divider, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 1));
        
        return row;
    }
    
    // ============== RECENTS ==============
    private void showRecents() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        
        TextView title = new TextView(this);
        title.setText("Recents");
        title.setTextSize(34);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.BLACK);
        title.setPadding(dp(16), dp(8), dp(16), dp(8));
        container.addView(title);
        
        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackgroundColor(Color.WHITE);
        
        for (CallRecord r : recents) {
            list.addView(createRecentRow(r));
        }
        
        scroll.addView(list);
        container.addView(scroll);
        
        tabContent.addView(container);
    }
    
    private LinearLayout createRecentRow(CallRecord record) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.setBackgroundColor(Color.WHITE);
        row.setOnClickListener(v -> callNumber(record.number));
        
        // Avatar
        ImageView avatar = new ImageView(this);
        avatar.setImageResource(record.avatarRes);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#C6C6C8"));
        avatar.setBackground(bg);
        row.addView(avatar, new LinearLayout.LayoutParams(dp(44), dp(44)));
        
        // Info
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), 0, 0, 0);
        
        TextView name = new TextView(this);
        name.setText(record.name);
        name.setTextSize(17);
        name.setTextColor(Color.BLACK);
        info.addView(name);
        
        TextView detail = new TextView(this);
        detail.setText(formatCallTime(record.timestamp, record.outgoing));
        detail.setTextSize(14);
        detail.setTextColor(Color.parseColor("#8E8E93"));
        info.addView(detail);
        
        row.addView(info, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        
        // Call icon
        ImageView callBtn = new ImageView(this);
        callBtn.setImageResource(R.drawable.ic_phone_call);
        callBtn.setOnClickListener(v -> callNumber(record.number));
        row.addView(callBtn, new LinearLayout.LayoutParams(dp(44), dp(44)));
        
        return row;
    }
    
    private String formatCallTime(long timestamp, boolean outgoing) {
        long now = System.currentTimeMillis();
        long diff = now - timestamp;
        
        if (diff < 60000) return "Just now";
        if (diff < 3600000) return (diff / 60000) + " min ago";
        if (diff < 86400000) return (diff / 3600000) + "h ago";
        return (diff / 86400000) + "d ago";
    }
    
    // ============== FAVORITES ==============
    private void showFavorites() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        
        TextView title = new TextView(this);
        title.setText("Favorites");
        title.setTextSize(34);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.BLACK);
        title.setPadding(dp(16), dp(8), dp(16), dp(8));
        container.addView(title);
        
        // Show first 3 contacts as favorites
        for (int i = 0; i < Math.min(3, contacts.size()); i++) {
            container.addView(createFavoriteRow(contacts.get(i)));
        }
        
        tabContent.addView(container);
    }
    
    private LinearLayout createFavoriteRow(Contact contact) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.setBackgroundColor(Color.WHITE);
        row.setOnClickListener(v -> callContact(contact));
        
        ImageView avatar = new ImageView(this);
        avatar.setImageResource(contact.avatarRes);
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#FF9500"));
        avatar.setBackground(bg);
        row.addView(avatar, new LinearLayout.LayoutParams(dp(48), dp(48)));
        
        TextView name = new TextView(this);
        name.setText(contact.name);
        name.setTextSize(17);
        name.setTextColor(Color.BLACK);
        name.setPadding(dp(16), 0, 0, 0);
        row.addView(name);
        
        return row;
    }
    
    // ============== CALL FUNCTIONALITY ==============
    private void makeCall() {
        if (phoneNumber.length() == 0) return;
        callNumber(phoneNumber.toString());
    }
    
    private void callContact(Contact c) {
        callNumber(c.number);
    }
    
    private void callNumber(String number) {
        showCallScreen("Calling...", number, false);
    }
    
    private void showContactDetail(Contact contact) {
        // Show contact detail screen
    }
    
    // ============== CALL SCREEN ==============
    private void showCallScreen(String status, String number, boolean incoming) {
        callScreen = new FrameLayout(this);
        callScreen.setBackgroundColor(Color.BLACK);
        
        // Gradient background
        View gradient = new View(this);
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.parseColor("#1C1C1E"), Color.parseColor("#2C2C2E")});
        gradient.setBackground(bg);
        callScreen.addView(gradient, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        
        // Caller info
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setGravity(Gravity.CENTER_HORIZONTAL);
        info.setPadding(0, dp(100), 0, 0);
        
        // Avatar
        callerAvatar = new ImageView(this);
        callerAvatar.setImageResource(R.drawable.ic_launcher_foreground);
        callerAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable avatarBg = new GradientDrawable();
        avatarBg.setShape(GradientDrawable.OVAL);
        avatarBg.setColor(Color.parseColor("#007AFF"));
        callerAvatar.setBackground(avatarBg);
        info.addView(callerAvatar, new LinearLayout.LayoutParams(dp(120), dp(120)));
        
        // Name
        callerName = new TextView(this);
        callerName.setText(number);
        callerName.setTextSize(32);
        callerName.setTextColor(Color.WHITE);
        callerName.setGravity(Gravity.CENTER);
        callerName.setPadding(0, dp(24), 0, dp(8));
        info.addView(callerName);
        
        // Status
        callerStatus = new TextView(this);
        callerStatus.setText(status);
        callerStatus.setTextSize(17);
        callerStatus.setTextColor(Color.parseColor("#99FFFFFF"));
        callerStatus.setGravity(Gravity.CENTER);
        info.addView(callerStatus);
        
        // Timer
        callTimer = new TextView(this);
        callTimer.setTextSize(17);
        callTimer.setTextColor(Color.WHITE);
        callTimer.setGravity(Gravity.CENTER);
        callTimer.setPadding(0, dp(8), 0, 0);
        callTimer.setVisibility(View.GONE);
        info.addView(callTimer);
        
        callScreen.addView(info);
        
        // Buttons
        if (incoming) {
            showIncomingCallButtons();
        } else {
            showActiveCallButtons();
        }
        
        setContentView(callScreen);
        callState = incoming ? CallState.INCOMING : CallState.OUTGOING;
    }
    
    private void showIncomingCallButtons() {
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.BOTTOM;
        params.bottomMargin = dp(80);
        
        // Decline
        LinearLayout declineLayout = new LinearLayout(this);
        declineLayout.setOrientation(LinearLayout.VERTICAL);
        declineLayout.setGravity(Gravity.CENTER_HORIZONTAL);
        
        ImageView decline = new ImageView(this);
        decline.setBackgroundResource(R.drawable.phone_call_decline);
        declineLayout.addView(decline);
        
        TextView declineLabel = new TextView(this);
        declineLabel.setText("Decline");
        declineLabel.setTextColor(Color.WHITE);
        declineLabel.setTextSize(14);
        declineLabel.setPadding(0, dp(8), 0, 0);
        declineLayout.addView(declineLabel);
        
        buttons.addView(declineLayout, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        
        // Accept
        LinearLayout acceptLayout = new LinearLayout(this);
        acceptLayout.setOrientation(LinearLayout.VERTICAL);
        acceptLayout.setGravity(Gravity.CENTER_HORIZONTAL);
        
        acceptButton = new ImageView(this);
        acceptButton.setBackgroundResource(R.drawable.phone_call_accept);
        acceptButton.setOnClickListener(v -> acceptCall());
        acceptLayout.addView(acceptButton);
        
        TextView acceptLabel = new TextView(this);
        acceptLabel.setText("Accept");
        acceptLabel.setTextColor(Color.WHITE);
        acceptLabel.setTextSize(14);
        acceptLabel.setPadding(0, dp(8), 0, 0);
        acceptLayout.addView(acceptLabel);
        
        buttons.addView(acceptLayout, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        
        callScreen.addView(buttons, params);
    }
    
    private void showActiveCallButtons() {
        callActions = new LinearLayout(this);
        callActions.setOrientation(LinearLayout.HORIZONTAL);
        callActions.setGravity(Gravity.CENTER);
        callActions.setPadding(0, 0, 0, dp(40));
        
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.BOTTOM;
        
        // Mute, Keypad, Speaker, Video
        addCallActionButton(R.drawable.ic_phone_mute, "mute", v -> toggleMute());
        addCallActionButton(R.drawable.ic_phone_keypad, "keypad", v -> showKeypadOnCall());
        addCallActionButton(R.drawable.ic_phone_speaker, "speaker", v -> toggleSpeaker());
        addCallActionButton(R.drawable.ic_phone_video, "video", v -> startVideoCall());
        
        callScreen.addView(callActions, params);
        
        // End call button
        LinearLayout endLayout = new LinearLayout(this);
        endLayout.setOrientation(LinearLayout.VERTICAL);
        endLayout.setGravity(Gravity.CENTER_HORIZONTAL);
        
        ImageView endBtn = new ImageView(this);
        endBtn.setBackgroundResource(R.drawable.phone_call_decline);
        endBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        endBtn.setOnClickListener(v -> endCall());
        endLayout.addView(endBtn, new LinearLayout.LayoutParams(dp(72), dp(72)));
        
        TextView endLabel = new TextView(this);
        endLabel.setText("End");
        endLabel.setTextColor(Color.WHITE);
        endLabel.setTextSize(14);
        endLabel.setPadding(0, dp(8), 0, 0);
        endLayout.addView(endLabel);
        
        FrameLayout.LayoutParams endParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        endParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        endParams.bottomMargin = dp(140);
        
        callScreen.addView(endLayout, endParams);
        
        // Start timer for outgoing call
        if (callState == CallState.OUTGOING) {
            handler.postDelayed(() -> {
                callState = CallState.ACTIVE;
                callStartTime = System.currentTimeMillis();
                callTimer.setVisibility(View.VISIBLE);
                updateCallTimer();
            }, 2000);
        }
    }
    
    private void addCallActionButton(int iconRes, String tag, View.OnClickListener listener) {
        LinearLayout btnLayout = new LinearLayout(this);
        btnLayout.setOrientation(LinearLayout.VERTICAL);
        btnLayout.setGravity(Gravity.CENTER_HORIZONTAL);
        btnLayout.setTag(tag);
        
        ImageView btn = new ImageView(this);
        btn.setImageResource(iconRes);
        btn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        btn.setBackgroundResource(R.drawable.phone_call_btn_bg);
        btn.setPadding(dp(14), dp(14), dp(14), dp(14));
        btn.setOnClickListener(listener);
        btnLayout.addView(btn, new LinearLayout.LayoutParams(dp(56), dp(56)));
        
        callActions.addView(btnLayout, new LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
    }
    
    private void acceptCall() {
        callState = CallState.ACTIVE;
        callStartTime = System.currentTimeMillis();
        
        callScreen.removeAllViews();
        showCallScreen("Active", callerName.getText().toString(), false);
        callTimer.setVisibility(View.VISIBLE);
        updateCallTimer();
    }
    
    private void endCall() {
        callState = CallState.ENDED;
        handler.removeCallbacksAndMessages(null);
        
        // Animate out
        callScreen.animate()
            .alpha(0f)
            .setDuration(300)
            .withEndAction(() -> {
                setContentView(rootLayout);
                callScreen = null;
            })
            .start();
    }
    
    private void toggleMute() {
        isMuted = !isMuted;
        updateButtonState("mute", isMuted);
    }
    
    private void toggleSpeaker() {
        isSpeaker = !isSpeaker;
        updateButtonState("speaker", isSpeaker);
    }
    
    private void updateButtonState(String tag, boolean active) {
        for (int i = 0; i < callActions.getChildCount(); i++) {
            View child = callActions.getChildAt(i);
            if (tag.equals(child.getTag())) {
                ImageView btn = (ImageView) ((LinearLayout) child).getChildAt(0);
                if (active) {
                    btn.setColorFilter(Color.parseColor("#34C759"));
                } else {
                    btn.setColorFilter(Color.WHITE);
                }
            }
        }
    }
    
    private void showKeypadOnCall() {
        // Show keypad overlay
    }
    
    private void startVideoCall() {
        // Launch video call
    }
    
    private void updateCallTimer() {
        if (callState != CallState.ACTIVE) return;
        
        long elapsed = System.currentTimeMillis() - callStartTime;
        String time = String.format(Locale.US, "%02d:%02d",
            TimeUnit.MILLISECONDS.toMinutes(elapsed) % 60,
            TimeUnit.MILLISECONDS.toSeconds(elapsed) % 60);
        callTimer.setText(time);
        
        handler.postDelayed(this::updateCallTimer, 1000);
    }
    
    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
    
    // Data classes
    private static class Contact {
        String name, number;
        int avatarRes;
        
        Contact(String name, String number, int avatarRes) {
            this.name = name;
            this.number = number;
            this.avatarRes = avatarRes;
        }
    }
    
    private static class CallRecord {
        String name, number;
        long timestamp;
        boolean outgoing;
        int duration;
        int avatarRes = R.drawable.ic_launcher_foreground;
        
        CallRecord(String name, String number, long timestamp, boolean outgoing, int duration) {
            this.name = name;
            this.number = number;
            this.timestamp = timestamp;
            this.outgoing = outgoing;
            this.duration = duration;
        }
    }
}