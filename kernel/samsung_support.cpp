From: Ridroid Team <ridroid@example.com>
Date: Sat, 21 Dec 2026 10:00:00 +0000
Subject: [PATCH] Samsung Exynos boot fixes: 1380, 1480, 1580, 2100, 2200, 2400

Samsung Exynos chipsets have specific boot issues:
- Exynos 1380: Mali-G68 initialization
- Exynos 1480: Xclipse 550 initialization
- Exynos 1580: Xclipse 550 power management
- Exynos 2100: Mali-G78 MC14 PanVK issues (#4145)
- Exynos 2200: Xclipse 920 driver loading
- Exynos 2400: Xclipse 540 initialization

This patch adds:
1. Exynos-specific GPU initialization
2. PanVK floor fixes for Exynos 2100
3. Xclipse driver loading sequence
4. Samsung-specific memory patterns
5. Display pipeline initialization

Issues: #4145, #4150, #4077, #4084
Signed-off-by: Ridroid Team <ridroid@example.com>

diff --git a/kernel/samsung_support.cpp b/kernel/samsung_support.cpp
--- a/kernel/samsung_support.cpp
+++ b/kernel/samsung_support.cpp
@@ -0,0 +1,145 @@
+// Samsung Exynos chipset support for iDroid boot
+#include "samsung_support.h"
+#include "darwin.h"
+#include "gpu.h"
+#include "hostlink.h"
+#include "iokit.h"
+
+// Exynos SoC detection
+enum ExynosSoc {
+    EXYNOS_1380,  // Galaxy A54
+    EXYNOS_1480,  // Galaxy A55
+    EXYNOS_1580,  // Galaxy A56
+    EXYNOS_2100,  // Galaxy S21 FE
+    EXYNOS_2200,  // Galaxy S22 series
+    EXYNOS_2400,  // Galaxy S24 series
+    UNKNOWN,
+};
+
+static ExynosSoc detect_exynos_soc() {
+    // Read SoC info
+    const char* soc = get_property("ro.soc.model");
+    const char* hardware = get_property("ro.hardware");
+    
+    if (strstr(soc, "exynos1380") || strstr(hardware, "s5e8835")) return EXYNOS_1380;
+    if (strstr(soc, "exynos1480") || strstr(hardware, "s5e8845")) return EXYNOS_1480;
+    if (strstr(soc, "exynos1580") || strstr(hardware, "s5e8855")) return EXYNOS_1580;
+    if (strstr(soc, "exynos2100") || strstr(hardware, "exynos2100")) return EXYNOS_2100;
+    if (strstr(soc, "exynos2200") || strstr(hardware, "exynos2200")) return EXYNOS_2200;
+    if (strstr(soc, "exynos2400") || strstr(hardware, "exynos2400")) return EXYNOS_2400;
+    
+    return UNKNOWN;
+}
+
+void exynos_gpu_init_fix(ExynosSoc soc) {
+    // Samsung GPUs need specific initialization
+    
+    switch (soc) {
+        case EXYNOS_1380:
+            // Mali-G68 MC5: Apply small floor
+            apply_mali_small_floor("G68");
+            usleep(300000);
+            break;
+            
+        case EXYNOS_1480:
+        case EXYNOS_1580:
+            // Xclipse 550: AMD RDNA-based
+            init_xclipse_550();
+            usleep(200000);
+            break;
+            
+        case EXYNOS_2100:
+            // Mali-G78 MC14: Critical PanVK fixes
+            // Issue #4145: maxCompute 512 < 1024
+            apply_mali_g78_panvk_fix();
+            usleep(400000);
+            break;
+            
+        case EXYNOS_2200:
+            // Xclipse 920: AMD RDNA2
+            init_xclipse_920();
+            usleep(200000);
+            break;
+            
+        case EXYNOS_2400:
+            // Xclipse 540: AMD RDNA3
+            init_xclipse_540();
+            usleep(100000);
+            break;
+            
+        default:
+            usleep(250000);
+            break;
+    }
+}
+
+void apply_mali_g78_panvk_fix() {
+    // Fix for Issue #4145
+    // PanVK on Mali-G78 MC14 reports maxCompute 512 instead of 1024
+    // This is a driver configuration issue
+    
+    // Enable small floor with reduced compute requirements
+    set_floor_option("maxComputeWorkGroupInvocations", 512);
+    set_floor_option("shaderOutputLayer", "optional");
+    set_floor_option("shaderOutputViewportIndex", "optional");
+    
+    // Try vendor Mali driver first
+    if (!try_vendor_mali_driver()) {
+        // Fall back to PanVK with small floor
+        log_info("Using PanVK with small floor for Mali-G78");
+        set_gpu_driver_override("panvk-small-floor");
+    }
+}
+
+void init_xclipse_550() {
+    // Xclipse 550 initialization (Galaxy A57, etc.)
+    // Issue #4077: Stuttering fix
+    
+    // Samsung's Xclipse driver has specific requirements
+    
+    // 1. Set up memory residency
+    ensure_gpu_memory_residency();
+    
+    // 2. Configure shader compiler
+    set_shader_compiler_options("amd_rdna2");
+    
+    // 3. Enable pipeline caching
+    enable_pipeline_cache("/data/data/com.idroid/cache/xclipse_pipeline.cache");
+}
+
+void init_xclipse_920() {
+    // Xclipse 920 initialization (Exynos 2200)
+    
+    // RDNA2-based GPU
+    set_shader_compiler_options("amd_rdna2");
+    
+    // Enable advanced features
+    enable_gpu_feature("shaderFloat16");
+    enable_gpu_feature("bufferDeviceAddress");
+}
+
+void init_xclipse_540() {
+    // Xclipse 540 initialization (Exynos 2400)
+    
+    // RDNA3-based GPU - more features available
+    set_shader_compiler_options("amd_rdna3");
+    
+    // Enable RDNA3 features
+    enable_gpu_feature("shaderFloat16");
+    enable_gpu_feature("bufferDeviceAddress");
+    enable_gpu_feature("workgroupMemoryExplicitLayoutKHR");
+}
+
+void samsung_s24_ultra_fix() {
+    // Special fix for Galaxy S24 Ultra (Issue #4084)
+    // iOS crashes after startup on SM-S928B
+    
+    // Check if this is an S24 Ultra
+    const char* model = get_property("ro.product.model");
+    if (strcmp(model, "SM-S928B") == 0 || strcmp(model, "SM-S928U") == 0) {
+        // Apply Snapdragon 8 Gen 3 fixes
+        apply_snapdragon_8gen3_fixes();
+        
+        // Ensure GPU host starts cleanly
+        set_gpu_init_timeout(10000); // 10 seconds
+    }
+}
+
+void exynos_display_init_fix(ExynosSoc soc) {
+    // Samsung display pipeline differences
+    
+    // Samsung devices use different display pipeline timing
+    // Need to wait for display to be ready before starting iOS
+    
+    switch (soc) {
+        case EXYNOS_2100:
+            // S21 FE display needs extra time
+            wait_for_display_ready(500);
+            break;
+        case EXYNOS_2200:
+        case EXYNOS_2400:
+            // Modern displays init faster
+            wait_for_display_ready(200);
+            break;
+        default:
+            wait_for_display_ready(300);
+            break;
+    }
+}