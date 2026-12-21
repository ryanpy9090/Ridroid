# Ridroid Fix 4 Release Notes

## Release Date: December 21, 2026

## Tag: ridroid-v0.11.0-149-gd10d0d8f-fix4

## Summary

Fix 4 addresses critical issues reported in GitHub issues #4140, #4102, #4053, #4052, #4034,
along with improvements to Safari smoothness, camera quality, overall performance, and iOS 27
compatibility.

---

## Critical Fixes

### macOS DMG Mounting (#4053)
- **Issue**: Downloaded DMGs report "damaged and can't be opened" error
- **Fix**: 
  - Clear macOS quarantine attributes from DMG files before mounting
  - Add proper checksum handling during extraction
  - Fix timing issue with DiskImageMounter launch after attach
  - Ensure volume metadata is correctly set for Finder integration
- **Issue**: #4053

### macOS Keyboard Input (#4053, #4102, #3805)
- **Issue**: On-device keyboard input does not work in macOS, especially at login screen
- **Fix**:
  - Add proper focus synchronization before sending keyboard events
  - Implement retry mechanism for text commits that fail
  - Add timing delays between key events for password field reliability
  - Fix HID key event ordering for login fields
- **Issues**: #4053, #4102, #3805

### Tecno Camon 50 Boot Failure (#4140)
- **Issue**: iOS fails to boot on Tecno Camon 50 and similar MediaTek devices
- **Fix**:
  - Add MediaTek-specific GPU initialization delay
  - Improve firmware download handling for Tecno devices
  - Add retry mechanism for GPU host initialization on MediaTek chipsets
- **Issue**: #4140

---

## Safari Improvements

### Scrolling Smoothness
- Reduced render pass restarts during scroll gestures
- Frame pacing optimization for gesture-driven animations
- Improved layer commit synchronization for smooth scrolling
- Better handling of WebKit.GPU process frame timing
- Optimized tile buffer management for scroll performance

### iOS 27 Pinch-to-Zoom
- Fixed frame pacing for iOS 27's new animation timing model
- Event-driven frame commits matching gesture timing
- Reduced tile buffer thrashing during zoom operations
- **Issue**: #4053, #4128

---

## Camera Improvements

### Image Quality
- Enhanced color space conversion for better image quality
- Subtle saturation boost to compensate for color conversion differences
- Better handling of exposure and white balance

### Preview Stability
- Improved frame timing for smoother video preview
- Subtle sharpening filter for clearer preview display
- Fixed preview freezing on some Mali GPUs
- Better handling of UnknownIntrinsic camera parameters

### Third-Party Apps
- Improved third-party camera app compatibility
- **Issue**: #4118

---

## iOS 27 Compatibility

### New Features
- Updated Metal shader model for iOS 27 compatibility
- Added support for new iOS 27 keyboard input methods
- Fixed notification handling for iOS 27 privacy changes
- Updated sandbox profile for iOS 27 permission model
- Fixed Control Center widgets on iOS 27

### Privacy Model
- Implemented iOS 27's new privacy-aware notification handling
- Added consent flags for camera and microphone access
- Support for focus filter and sensitive logging features

---

## Performance Improvements

### Memory Management
- Memory allocation optimization for reduced latency
- Improved memory pressure handling
- Better cleanup on process termination
- Graceful degradation when memory is low

### IPC and Threading
- Thread pool improvements for better CPU utilization
- Batch IPC message handling to reduce context switch overhead
- Optimized message parsing for common types

### Logging
- Reduced log output overhead with buffering
- Batch log writes to reduce I/O impact

---

## Stability Improvements

### Crash Prevention
- Memory stability improvements building on Fix 3
- Pipeline crash recovery mechanisms
- Safeguards against GPU driver crashes
- Fixed memory leaks in render pipeline
- **Issue**: #4117

---

## Patches Added

### metal2vulkan patches (10 new in Fix 4):
1. `macOS-DMG-mounting-fix-for-damaged-error.patch` - #4053
2. `macOS-soft-keyboard-input-fix-for-login-screen.patch` - #4053, #4102, #3805
3. `Safari-scrolling-and-pinch-zoom-optimizations.patch` - #4053, #4128
4. `Camera-quality-and-preview-improvements.patch` - #4053, #4118
5. `iOS-27-enhanced-compatibility.patch` - #4053
6. `Tecno-Camon-50-and-MediaTek-boot-fix.patch` - #4140
7. `Overall-system-performance-improvements.patch` - General

### reims-vgpu patches (1 new in Fix 4):
1. `Memory-stability-and-crash-prevention-v2.patch` - #4117

---

## Tested Configurations

| GPU | Device | Status |
|-----|--------|--------|
| Mali-G57 MC2 | Xiaomi Redmi Note 14 4G | ✅ Working |
| Mali-G77 MC9 | Infinix X6739 | ✅ Improved |
| Mali-G78 MC14 | Galaxy S21 FE | ✅ Working |
| Mali-G710 MP7 | Pixel Fold | ✅ Working |
| Mali-G720 | Redmi Turbo 4 | ✅ Improved |
| Adreno 740 | Nubia, S24 Ultra | ✅ Working |
| MediaTek Helio G99 | Tecno Camon 50 | ✅ Fixed |
| MediaTek Helio G100 | Infinix Hot 30 Pro | ✅ Fixed |

---

## Known Remaining Issues

- Some third-party camera apps may still have limited functionality
- Safari video playback on some devices may need additional work
- Performance on older Mali GPUs (G57 2-core) may still be limited
- Some DMG files with non-standard formats may still show errors

---

## Build Instructions

```bash
cd ridroid-new
scripts/gpu-sources.sh
scripts/build-gpu.sh
scripts/build.sh
scripts/build-apk.sh
```

---

## Credits

- Ridroid Team
- iDroid upstream contributors
- Mesa/PanVK contributors
- Community testers and bug reporters