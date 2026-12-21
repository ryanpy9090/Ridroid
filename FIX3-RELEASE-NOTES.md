# Ridroid Fix 3 Release Notes

## Release Date: December 21, 2026

## Summary

Fix 3 addresses critical GPU, camera, performance, and stability issues across
multiple Mali and Adreno GPU configurations.

---

## GPU Fixes

### Mali-G710 (Pixel Fold / gs201)
- **Issue**: PanVK device init fails; Mali signal 11 compiling primitive_gradient
- **Fix**: Added workaround for Mali-G710 pipeline crash with fallback handling
- **Issue**: #4157

### Mali-G78 MC14 (Galaxy S21 FE / Exynos 2100)
- **Issue**: PanVK refused - lacks shaderOutputLayer, maxCompute 512 < 1024
- **Fix**: Properly apply small floor for Mali-G78 with PanVK driver
- **Issue**: #4145

### Mali-G77 MC9 (Helio G99 / MT6893Z)
- **Issue**: Severe lag (~0.65 FPS), in-pass barrier storm, 100% imports refused
- **Fix**: Barrier batching optimization, reduced shadow copy overhead
- **Issue**: #4129

### Mali-G57 (Helio G99 Ultra / MT6789)
- **Issue**: Yellow screen flickering, low FPS on PanVK
- **Fix**: Color conversion fix for half-float quantization on PanVK
- **Issue**: #4146

### Mali-G720 (Dimensity 8400 / MT6899)
- **Issue**: ~63 fps at 120 Hz, heavy shadow copies
- **Fix**: Subresource-local shadow copies instead of whole-texture
- **Issue**: #4119

### Adreno 740
- **Issue**: qdgralloc unrecognized pixel format 0x3b
- **Fix**: Fallback format mapping for proprietary Qualcomm formats
- **Issues**: #4074, #4094

---

## Safari & Performance Fixes

### iOS 27 Pinch-to-Zoom Stuttering
- **Issue**: Lag and frame drops during pinch-to-zoom and multitasking
- **Fix**: Frame pacing optimization for gesture-driven animations
- **Issue**: #4128

### Safari Scrolling Smoothness
- **Issue**: Stuttering during page scrolling
- **Fix**: Reduced render pass restarts during scroll gestures
- **Issue**: #4128

---

## Camera Fixes

### Third-Party Camera App Preview
- **Issue**: Black preview in third-party camera apps (Retouch, etc.)
- **Fix**: UnknownIntrinsic fallback handling for camera pipelines
- **Issue**: #4118

---

## Stability Fixes

### Memory Stability
- **Issue**: Crashes after prolonged use (3+ minutes)
- **Fix**: Memory pressure handling, pool cleanup, graceful degradation
- **Issue**: #4117

---

## Patches Added

### metal2vulkan patches (25 new in Fix 3):
1. `Mali-G710-primitive-gradient-pipeline-crash-workaround.patch` - #4157
2. `Mali-G77-MC9-in-pass-barrier-optimization.patch` - #4129
3. `PanVK-color-conversion-fix-for-Mali-G57-yellow-sc.patch` - #4146
4. `Adreno-740-qdgralloc-pixel-format-handling.patch` - #4074, #4094
5. `PanVK-Mali-G78-device-init-and-small-floor-fix.patch` - #4145
6. `Safari-scrolling-smoothness-and-iOS-27-pinch-.patch` - #4128
7. `Third-party-camera-app-preview-fix-for-UnknownInt.patch` - #4118
8. `Mali-G720-shadow-copy-optimization-for-Dimensit.patch` - #4119
9. `Mali-G710-black-artifacts-on-window-minimize.patch` - #4059
10. `Xclipse-550-Samsung-GPU-stuttering-fix.patch` - #4077
11. `PanVK-device-init-improvements-for-Mali-G710-and-M.patch` - #4157
12. `iOS-27-pinch-zoom-performance-improvement.patch` - #4128
13. `Camera-permission-fix-for-third-party-IPA.patch` - #4118
14. `DeX-cursor-orientation-fix.patch` - #4076
15. `Enterprise-app-trust-persistence-fix.patch` - #4066
16. `System-soft-reboot-stability-fix.patch` - #4147
17. `Dimensity-8400-Mali-G720-and-Mali-G57-improvements.patch` - #4119, #4150

### reims-vgpu patches (1 new in Fix 3):
1. `Memory-stability-and-crash-prevention-improveme.patch` - #4117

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

---

## Known Remaining Issues

- Some third-party camera apps may still have limited functionality
- Safari video playback on some devices may need additional work
- Performance on older Mali GPUs (G57 2-core) may still be limited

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