// SPDX-License-Identifier: GPL-3.0-or-later
package com.ridroid.app;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Size;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.TextureView;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * iOS-style Camera Activity for Ridroid
 * Features: Photo, Video, Portrait, Night mode with modern iOS UI
 */
public class CameraActivity extends Activity {
    // Camera modes
    private enum CameraMode { TIME_LAPSE, SLOW_MO, CINEMATIC, VIDEO, PHOTO, PORTRAIT, NIGHT }
    private enum FlashMode { OFF, ON, AUTO }
    private enum TimerMode { OFF, THREE, TEN }
    
    private CameraMode currentMode = CameraMode.PHOTO;
    private FlashMode flashMode = FlashMode.OFF;
    private TimerMode timerMode = TimerMode.OFF;
    private boolean isFrontCamera = false;
    private boolean isRecording = false;
    private boolean livePhotoEnabled = true;
    private boolean nightModeAuto = true;
    private float currentZoom = 1.0f;
    private float currentExposure = 0f;
    private float currentAperture = 1.8f;
    private int nightModeExposure = 3; // seconds
    
    // UI Components
    private TextureView textureView;
    private CameraDevice cameraDevice;
    private CameraCaptureSession captureSession;
    private CameraManager cameraManager;
    private MediaRecorder mediaRecorder;
    private String cameraId;
    private Size previewSize;
    
    // Views
    private FrameLayout captureButton;
    private View captureInner;
    private View captureOuter;
    private ImageView flashButton, flipButton, timerButton, filtersButton, livePhotoButton;
    private ImageView galleryThumbnail;
    private TextView timerDisplay, zoomIndicator, nightModeIndicator;
    private LinearLayout modeSelector;
    private View focusSquare;
    private View exposureSlider;
    private LinearLayout controlsContainer;
    
    private GestureDetector gestureDetector;
    private ScaleGestureDetector scaleGestureDetector;
    private CountDownTimer captureTimer;
    private Handler handler = new Handler(Looper.getMainLooper());
    
    private static final int CAMERA_PERMISSION = 100;
    private long recordingStartTime = 0;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createUI();
        checkCameraPermission();
    }
    
    private void createUI() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        
        // Camera preview
        textureView = new TextureView(this);
        root.addView(textureView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ));
        
        // Top controls bar
        LinearLayout topBar = createTopBar();
        FrameLayout.LayoutParams topParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            dp(60)
        );
        topParams.gravity = Gravity.TOP;
        root.addView(topBar, topParams);
        
        // Bottom controls
        LinearLayout bottomBar = createBottomBar();
        FrameLayout.LayoutParams bottomParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        bottomParams.gravity = Gravity.BOTTOM;
        root.addView(bottomBar, bottomParams);
        
        // Mode selector
        modeSelector = createModeSelector();
        FrameLayout.LayoutParams modeParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            dp(50)
        );
        modeParams.gravity = Gravity.BOTTOM;
        modeParams.bottomMargin = dp(120);
        root.addView(modeSelector, modeParams);
        
        // Zoom indicator
        zoomIndicator = new TextView(this);
        zoomIndicator.setTextColor(Color.WHITE);
        zoomIndicator.setTextSize(14);
        zoomIndicator.setGravity(Gravity.CENTER);
        zoomIndicator.setText("1x");
        zoomIndicator.setAlpha(0f);
        FrameLayout.LayoutParams zoomParams = new FrameLayout.LayoutParams(
            dp(80), dp(36)
        );
        zoomParams.gravity = Gravity.CENTER;
        root.addView(zoomIndicator, zoomParams);
        
        // Focus square (initially invisible)
        focusSquare = new View(this);
        focusSquare.setBackgroundResource(R.drawable.camera_focus_square);
        focusSquare.setVisibility(View.GONE);
        FrameLayout.LayoutParams focusParams = new FrameLayout.LayoutParams(
            dp(80), dp(80)
        );
        root.addView(focusSquare, focusParams);
        
        // Night mode indicator
        nightModeIndicator = new TextView(this);
        nightModeIndicator.setTextColor(ContextCompat.getColor(this, R.color.camera_night_indicator));
        nightModeIndicator.setTextSize(12);
        nightModeIndicator.setGravity(Gravity.CENTER);
        nightModeIndicator.setPadding(dp(8), dp(4), dp(8), dp(4));
        GradientDrawable nightBg = new GradientDrawable();
        nightBg.setColor(0x80000000);
        nightBg.setCornerRadius(dp(12));
        nightModeIndicator.setBackground(nightBg);
        nightModeIndicator.setVisibility(View.GONE);
        FrameLayout.LayoutParams nightParams = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        nightParams.gravity = Gravity.CENTER_HORIZONTAL;
        nightParams.topMargin = dp(70);
        root.addView(nightModeIndicator, nightParams);
        
        setContentView(root);
        setupGestures();
    }
    
    private LinearLayout createTopBar() {
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(16), dp(8), dp(16), dp(8));
        
        // Flash button
        flashButton = createControlButton(R.drawable.ic_camera_flash_off, v -> toggleFlash());
        flashButton.setPadding(dp(8), dp(8), dp(8), dp(8));
        topBar.addView(flashButton, createControlParams(0));
        
        // Spacer
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1));
        topBar.addView(spacer);
        
        // Live Photo button (center)
        livePhotoButton = createControlButton(R.drawable.ic_camera_live, v -> toggleLivePhoto());
        livePhotoButton.setColorFilter(Color.YELLOW);
        livePhotoButton.setVisibility(currentMode == CameraMode.PHOTO ? View.VISIBLE : View.GONE);
        topBar.addView(livePhotoButton, createControlParams(0));
        
        // Spacer
        View spacer2 = new View(this);
        spacer2.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1));
        topBar.addView(spacer2);
        
        // Timer button
        timerButton = createControlButton(R.drawable.ic_camera_timer, v -> toggleTimer());
        topBar.addView(timerButton, createControlParams(0));
        
        // Filters button
        filtersButton = createControlButton(R.drawable.ic_camera_filters, v -> showFilters());
        topBar.addView(filtersButton, createControlParams(0));
        
        // Flip camera button
        flipButton = createControlButton(R.drawable.ic_camera_flip, v -> flipCamera());
        topBar.addView(flipButton, createControlParams(dp(8)));
        
        return topBar;
    }
    
    private LinearLayout createBottomBar() {
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER);
        bottomBar.setPadding(dp(20), dp(16), dp(20), dp(30));
        
        // Gallery thumbnail
        FrameLayout galleryFrame = new FrameLayout(this);
        galleryFrame.setBackgroundResource(R.drawable.camera_gallery_border);
        
        galleryThumbnail = new ImageView(this);
        galleryThumbnail.setScaleType(ImageView.ScaleType.CENTER_CROP);
        galleryFrame.addView(galleryThumbnail, new FrameLayout.LayoutParams(
            dp(48), dp(48
        )));
        
        LinearLayout.LayoutParams galleryParams = new LinearLayout.LayoutParams(dp(56), dp(56));
        galleryParams.rightMargin = dp(40);
        bottomBar.addView(galleryFrame, galleryParams);
        
        // Capture button
        captureButton = createCaptureButton();
        bottomBar.addView(captureButton);
        
        // Placeholder for symmetry
        View placeholder = new View(this);
        LinearLayout.LayoutParams placeParams = new LinearLayout.LayoutParams(dp(56), dp(56));
        placeParams.leftMargin = dp(40);
        bottomBar.addView(placeholder, placeParams);
        
        return bottomBar;
    }
    
    private FrameLayout createCaptureButton() {
        FrameLayout container = new FrameLayout(this);
        
        // Outer ring
        captureOuter = new View(this);
        captureOuter.setBackgroundResource(R.drawable.camera_capture_outer);
        container.addView(captureOuter, new FrameLayout.LayoutParams(dp(80), dp(80), Gravity.CENTER));
        
        // Inner circle
        captureInner = new View(this);
        captureInner.setBackgroundResource(R.drawable.camera_capture_inner);
        container.addView(captureInner, new FrameLayout.LayoutParams(dp(64), dp(64), Gravity.CENTER));
        
        // Touch handling
        container.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    animateCaptureButton(true);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    animateCaptureButton(false);
                    if (event.getAction() == MotionEvent.ACTION_UP) {
                        onCapture();
                    }
                    return true;
            }
            return false;
        });
        
        return container;
    }
    
    private LinearLayout createModeSelector() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setGravity(Gravity.CENTER);
        container.setPadding(dp(16), dp(8), dp(16), dp(8));
        
        CameraMode[] modes = CameraMode.values();
        for (CameraMode mode : modes) {
            TextView modeText = new TextView(this);
            modeText.setText(formatModeName(mode));
            modeText.setTextColor(currentMode == mode ? 
                ContextCompat.getColor(this, R.color.camera_mode_selected) :
                ContextCompat.getColor(this, R.color.camera_mode_unselected));
            modeText.setTextSize(14);
            modeText.setAllCaps(true);
            modeText.setPadding(dp(12), dp(8), dp(12), dp(8));
            modeText.setOnClickListener(v -> selectMode(mode));
            container.addView(modeText);
        }
        
        return container;
    }
    
    private String formatModeName(CameraMode mode) {
        switch (mode) {
            case TIME_LAPSE: return "TIME-LAPSE";
            case SLOW_MO: return "SLO-MO";
            case CINEMATIC: return "CINEMATIC";
            case VIDEO: return "VIDEO";
            case PHOTO: return "PHOTO";
            case PORTRAIT: return "PORTRAIT";
            case NIGHT: return "NIGHT";
            default: return mode.name();
        }
    }
    
    private ImageView createControlButton(int iconRes, View.OnClickListener listener) {
        ImageView btn = new ImageView(this);
        btn.setImageResource(iconRes);
        btn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        btn.setOnClickListener(listener);
        btn.setClickable(true);
        btn.setFocusable(true);
        
        // Touch feedback
        btn.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
                    break;
            }
            return false;
        });
        
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(44), dp(44));
        btn.setLayoutParams(params);
        return btn;
    }
    
    private LinearLayout.LayoutParams createControlParams(int rightMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(44), dp(44));
        params.rightMargin = rightMargin;
        return params;
    }
    
    private void setupGestures() {
        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                showFocusSquare(e.getX(), e.getY());
                return true;
            }
            
            @Override
            public boolean onDoubleTap(MotionEvent e) {
                // Double tap to switch between 1x and 2x zoom
                if (currentZoom < 1.5f) {
                    animateZoom(2.0f);
                } else {
                    animateZoom(1.0f);
                }
                return true;
            }
        });
        
        scaleGestureDetector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                currentZoom = Math.max(0.5f, Math.min(10f, currentZoom * detector.getScaleFactor()));
                updateZoomIndicator();
                return true;
            }
        });
        
        textureView.setOnTouchListener((v, event) -> {
            scaleGestureDetector.onTouchEvent(event);
            gestureDetector.onTouchEvent(event);
            return true;
        });
    }
    
    private void showFocusSquare(float x, float y) {
        focusSquare.setVisibility(View.VISIBLE);
        focusSquare.setX(x - dp(40));
        focusSquare.setY(y - dp(40));
        focusSquare.setScaleX(1.5f);
        focusSquare.setScaleY(1.5f);
        focusSquare.setAlpha(0f);
        
        focusSquare.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(200)
            .setInterpolator(new OvershootInterpolator())
            .withEndAction(() -> {
                // Pulse animation
                focusSquare.animate()
                    .scaleX(1.1f)
                    .scaleY(1.1f)
                    .setDuration(300)
                    .withEndAction(() -> {
                        focusSquare.postDelayed(() -> {
                            focusSquare.animate()
                                .alpha(0f)
                                .setDuration(200)
                                .withEndAction(() -> focusSquare.setVisibility(View.GONE))
                                .start();
                        }, 500);
                    })
                    .start();
            })
            .start();
    }
    
    private void animateZoom(float target) {
        ValueAnimator animator = ValueAnimator.ofFloat(currentZoom, target);
        animator.setDuration(300);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a -> {
            currentZoom = (float) a.getAnimatedValue();
            updateZoomIndicator();
        });
        animator.start();
    }
    
    private void updateZoomIndicator() {
        String text;
        if (currentZoom < 1.0f) {
            text = String.format("%.1fx", currentZoom);
        } else {
            text = String.format("%.0fx", currentZoom);
        }
        zoomIndicator.setText(text);
        zoomIndicator.setAlpha(1f);
        zoomIndicator.removeCallbacks(hideZoomRunnable);
        zoomIndicator.postDelayed(hideZoomRunnable, 1500);
    }
    
    private Runnable hideZoomRunnable = () -> zoomIndicator.animate().alpha(0f).setDuration(300).start();
    
    private void animateCaptureButton(boolean pressed) {
        if (isRecording) {
            // For video, change size on press
            captureInner.animate()
                .scaleX(pressed ? 0.9f : 1f)
                .scaleY(pressed ? 0.9f : 1f)
                .setDuration(100)
                .start();
        } else {
            // For photo, slight shrink
            captureInner.animate()
                .scaleX(pressed ? 0.92f : 1f)
                .scaleY(pressed ? 0.92f : 1f)
                .setDuration(100)
                .start();
        }
    }
    
    private void onCapture() {
        if (timerMode != TimerMode.OFF) {
            startTimer();
        } else {
            capture();
        }
    }
    
    private void startTimer() {
        int seconds = timerMode == TimerMode.THREE ? 3 : 10;
        timerDisplay.setVisibility(View.VISIBLE);
        
        captureTimer = new CountDownTimer(seconds * 1000L, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timerDisplay.setText(String.valueOf(millisUntilFinished / 1000 + 1));
            }
            
            @Override
            public void onFinish() {
                timerDisplay.setVisibility(View.GONE);
                capture();
            }
        }.start();
    }
    
    private void capture() {
        switch (currentMode) {
            case PHOTO:
                capturePhoto();
                break;
            case VIDEO:
            case SLOW_MO:
            case TIME_LAPSE:
                toggleRecording();
                break;
            case PORTRAIT:
                capturePortrait();
                break;
            case NIGHT:
                captureNight();
                break;
        }
    }
    
    private void capturePhoto() {
        // Flash animation
        View flash = new View(this);
        flash.setBackgroundColor(Color.WHITE);
        flash.setAlpha(0f);
        ((FrameLayout) textureView.getParent()).addView(flash, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ));
        
        flash.animate()
            .alpha(1f)
            .setDuration(50)
            .withEndAction(() -> {
                // Save photo here
                flash.postDelayed(() -> {
                    flash.animate()
                        .alpha(0f)
                        .setDuration(200)
                        .withEndAction(() -> ((FrameLayout) textureView.getParent()).removeView(flash))
                        .start();
                    updateGalleryThumbnail();
                }, 50);
            })
            .start();
    }
    
    private void capturePortrait() {
        // Same as photo but with depth effect
        capturePhoto();
    }
    
    private void captureNight() {
        // Show progress
        nightModeIndicator.setVisibility(View.VISIBLE);
        nightModeIndicator.setText("Night Mode: " + nightModeExposure + "s");
        
        // Simulate night mode capture
        handler.postDelayed(() -> {
            capturePhoto();
            nightModeIndicator.setVisibility(View.GONE);
        }, nightModeExposure * 1000L);
    }
    
    private void toggleRecording() {
        if (isRecording) {
            stopRecording();
        } else {
            startRecording();
        }
    }
    
    private void startRecording() {
        isRecording = true;
        recordingStartTime = System.currentTimeMillis();
        
        // Change button to recording state (red with square)
        captureInner.setBackgroundResource(R.drawable.camera_record_btn);
        captureInner.setScaleX(0.7f);
        captureInner.setScaleY(0.7f);
        
        // Show timer
        timerDisplay.setVisibility(View.VISIBLE);
        updateRecordingTimer();
    }
    
    private void stopRecording() {
        isRecording = false;
        timerDisplay.setVisibility(View.GONE);
        
        // Restore button
        captureInner.setBackgroundResource(R.drawable.camera_capture_inner);
        captureInner.setScaleX(1f);
        captureInner.setScaleY(1f);
    }
    
    private void updateRecordingTimer() {
        if (!isRecording) return;
        
        long elapsed = System.currentTimeMillis() - recordingStartTime;
        String time = String.format("%02d:%02d",
            TimeUnit.MILLISECONDS.toMinutes(elapsed),
            TimeUnit.MILLISECONDS.toSeconds(elapsed) % 60);
        timerDisplay.setText(time);
        timerDisplay.setTextColor(Color.RED);
        
        handler.postDelayed(this::updateRecordingTimer, 1000);
    }
    
    private void toggleFlash() {
        flashMode = FlashMode.values()[(flashMode.ordinal() + 1) % FlashMode.values().length];
        updateFlashButton();
    }
    
    private void updateFlashButton() {
        switch (flashMode) {
            case OFF:
                flashButton.setImageResource(R.drawable.ic_camera_flash_off);
                break;
            case ON:
                flashButton.setImageResource(R.drawable.ic_camera_flash_on);
                break;
            case AUTO:
                flashButton.setImageResource(R.drawable.ic_camera_flash_auto);
                break;
        }
    }
    
    private void toggleTimer() {
        timerMode = TimerMode.values()[(timerMode.ordinal() + 1) % TimerMode.values().length];
        timerButton.setAlpha(timerMode == TimerMode.OFF ? 1f : 1f);
        if (timerMode != TimerMode.OFF) {
            timerButton.setColorFilter(Color.YELLOW);
        } else {
            timerButton.setColorFilter(null);
        }
    }
    
    private void toggleLivePhoto() {
        livePhotoEnabled = !livePhotoEnabled;
        livePhotoButton.setColorFilter(livePhotoEnabled ? Color.YELLOW : Color.WHITE);
    }
    
    private void flipCamera() {
        isFrontCamera = !isFrontCamera;
        // Animate flip
        flipButton.animate()
            .rotationY(180f)
            .setDuration(300)
            .withEndAction(() -> {
                flipButton.setRotationY(0f);
                openCamera();
            })
            .start();
    }
    
    private void showFilters() {
        // Show filter selection dialog
        Toast.makeText(this, "Filters coming soon", Toast.LENGTH_SHORT).show();
    }
    
    private void selectMode(CameraMode mode) {
        if (currentMode == mode) return;
        
        currentMode = mode;
        updateModeSelector();
        
        // Update UI for mode
        livePhotoButton.setVisibility(mode == CameraMode.PHOTO ? View.VISIBLE : View.GONE);
        nightModeIndicator.setVisibility(mode == CameraMode.NIGHT ? View.VISIBLE : View.GONE);
        
        // Animate mode change
        animatePageTransition();
    }
    
    private void updateModeSelector() {
        for (int i = 0; i < modeSelector.getChildCount(); i++) {
            TextView child = (TextView) modeSelector.getChildAt(i);
            CameraMode mode = CameraMode.values()[i];
            child.setTextColor(currentMode == mode ?
                ContextCompat.getColor(this, R.color.camera_mode_selected) :
                ContextCompat.getColor(this, R.color.camera_mode_unselected));
        }
    }
    
    private void animatePageTransition() {
        textureView.animate()
            .alpha(0f)
            .setDuration(150)
            .withEndAction(() -> {
                textureView.animate()
                    .alpha(1f)
                    .setDuration(150)
                    .start();
            })
            .start();
    }
    
    private void updateGalleryThumbnail() {
        // Load last photo from gallery
        try {
            Bitmap lastPhoto = BitmapFactory.decodeResource(getResources(), R.drawable.ic_launcher_foreground);
            galleryThumbnail.setImageBitmap(lastPhoto);
        } catch (Exception e) {
            // Ignore
        }
    }
    
    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.CAMERA},
                CAMERA_PERMISSION);
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == CAMERA_PERMISSION) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }
    
    private void openCamera() {
        cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        try {
            cameraId = cameraManager.getCameraIdList()[isFrontCamera ? 1 : 0];
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
                cameraManager.openCamera(cameraId, stateCallback, handler);
            }
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }
    
    private final CameraDevice.StateCallback stateCallback = new CameraDevice.StateCallback() {
        @Override
        public void onOpened(@NonNull CameraDevice camera) {
            cameraDevice = camera;
            createCameraPreview();
        }
        
        @Override
        public void onDisconnected(@NonNull CameraDevice camera) {
            cameraDevice.close();
            cameraDevice = null;
        }
        
        @Override
        public void onError(@NonNull CameraDevice camera, int error) {
            cameraDevice.close();
            cameraDevice = null;
            finish();
        }
    };
    
    private void createCameraPreview() {
        try {
            if (cameraDevice == null || !textureView.isAvailable()) return;
            
            previewSize = chooseOptimalSize();
            CaptureRequest.Builder builder = cameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            builder.addTarget(textureView.getSurface());
            
            cameraDevice.createCaptureSession(Arrays.asList(textureView.getSurface()),
                new CameraCaptureSession.StateCallback() {
                    @Override
                    public void onConfigured(@NonNull CameraCaptureSession session) {
                        if (cameraDevice == null) return;
                        captureSession = session;
                        try {
                            captureSession.setRepeatingRequest(builder.build(), null, handler);
                        } catch (CameraAccessException e) {
                            e.printStackTrace();
                        }
                    }
                    
                    @Override
                    public void onConfigureFailed(@NonNull CameraCaptureSession session) {}
                }, handler);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }
    
    private Size chooseOptimalSize() {
        try {
            Size[] sizes = cameraManager.getCameraCharacteristics(cameraId)
                .get(android.hardware.camera2.CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                .getOutputSizes(android.graphics.SurfaceTexture.class);
            return sizes[0]; // Return first available
        } catch (Exception e) {
            return new Size(1920, 1080);
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        if (cameraDevice == null && ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        }
    }
    
    @Override
    protected void onPause() {
        closeCamera();
        super.onPause();
    }
    
    private void closeCamera() {
        if (captureSession != null) {
            captureSession.close();
            captureSession = null;
        }
        if (cameraDevice != null) {
            cameraDevice.close();
            cameraDevice = null;
        }
    }
    
    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}