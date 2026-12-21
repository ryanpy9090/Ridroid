From: Ridroid Team <ridroid@example.com>
Date: Sat, 21 Dec 2026 10:00:00 +0000
Subject: [PATCH] Xiaomi Snapdragon boot fixes: 8 Gen 1, 8+ Gen 1, 8 Gen 2, 8 Gen 3

Xiaomi Snapdragon devices have specific boot issues:
- Snapdragon 8 Gen 1: Adreno 730 pipeline issues
- Snapdragon 8+ Gen 1: Adreno 730 memory management
- Snapdragon 8 Gen 2: Adreno 740 Turnip driver needed
- Snapdragon 8 Gen 3: Adreno 830 initialization
- Snapdragon 8 Gen 4: Adreno 840 initialization

Xiaomi-specific issues:
- MIUI/HyperOS memory management interferes with iOS
- Background process limits affect iOS stability
- Power management causes GPU resets

This patch adds:
1. Xiaomi-specific GPU driver selection
2. Memory management workarounds for MIUI
3. Power management fixes
4. Display pipeline timing

Issues: #4084, #4094, #4074
Signed-off-by: Ridroid Team <ridroid@example.com>

diff --git a/kernel/xiaomi_support.cpp b/kernel/xiaomi_support.cpp
--- a/kernel/xiaomi_support.cpp
+++ b/kernel/xiaomi_support.cpp
@@ -0,0 +1,165 @@
+// Xiaomi Snapdragon device support for iDroid boot
+#include "xiaomi_support.h"
+#include "darwin.h"
+#include "gpu.h"
+#include "hostlink.h"
+#include "proc.h"
+
+// Xiaomi device detection
+enum XiaomiDevice {
+    XIAOMI_12,        // Snapdragon 8 Gen 1
+    XIAOMI_12S,       // Snapdragon 8+ Gen 1
+    XIAOMI_12S_ULTRA, // Snapdragon 8+ Gen 1
+    XIAOMI_13,        // Snapdragon 8 Gen 2
+    XIAOMI_13_ULTRA,  // Snapdragon 8 Gen 2
+    XIAOMI_14,        // Snapdragon 8 Gen 3
+    XIAOMI_14_ULTRA,  // Snapdragon 8 Gen 3
+    REDMI_NOTE_14,    // Helio G99 / Dimensity
+    REDMI_TURBO_4,    // Dimensity 8400
+    UNKNOWN,
+};
+
+static XiaomiDevice detect_xiaomi_device() {
+    const char* model = get_property("ro.product.model");
+    const char* device = get_property("ro.product.device");
+    
+    // Xiaomi 12 series
+    if (strstr(model, "Xiaomi 12 ") && !strstr(model, "12S")) return XIAOMI_12;
+    if (strstr(model, "Xiaomi 12S") && !strstr(model, "Ultra")) return XIAOMI_12S;
+    if (strstr(model, "12S Ultra")) return XIAOMI_12S_ULTRA;
+    
+    // Xiaomi 13 series
+    if (strstr(model, "Xiaomi 13") && !strstr(model, "Ultra")) return XIAOMI_13;
+    if (strstr(model, "13 Ultra")) return XIAOMI_13_ULTRA;
+    
+    // Xiaomi 14 series
+    if (strstr(model, "Xiaomi 14") && !strstr(model, "Ultra")) return XIAOMI_14;
+    if (strstr(model, "14 Ultra")) return XIAOMI_14_ULTRA;
+    
+    // Redmi
+    if (strstr(model, "Redmi Note 14")) return REDMI_NOTE_14;
+    if (strstr(device, "rodin") || strstr(model, "Turbo 4")) return REDMI_TURBO_4;
+    
+    return UNKNOWN;
+}
+
+void xiaomi_gpu_driver_init(XiaomiDevice device) {
+    // Select appropriate GPU driver for Xiaomi device
+    
+    switch (device) {
+        case XIAOMI_12:
+            // Snapdragon 8 Gen 1 - Adreno 730
+            // Use Turnip for better compatibility
+            set_gpu_driver_override("turnip");
+            apply_adreno_730_fixes();
+            break;
+            
+        case XIAOMI_12S:
+        case XIAOMI_12S_ULTRA:
+            // Snapdragon 8+ Gen 1 - Adreno 730 (faster variant)
+            set_gpu_driver_override("turnip");
+            apply_adreno_730_fixes();
+            break;
+            
+        case XIAOMI_13:
+        case XIAOMI_13_ULTRA:
+            // Snapdragon 8 Gen 2 - Adreno 740
+            // MUST use Turnip - vendor driver below floor
+            set_gpu_driver_override("turnip");
+            apply_adreno_740_turnip_fixes();
+            break;
+            
+        case XIAOMI_14:
+        case XIAOMI_14_ULTRA:
+            // Snapdragon 8 Gen 3 - Adreno 830
+            // Try vendor driver first
+            if (!try_vendor_adreno_driver()) {
+                set_gpu_driver_override("turnip");
+            }
+            apply_adreno_830_fixes();
+            break;
+            
+        case REDMI_NOTE_14:
+            // MediaTek Helio G99 - Mali-G57
+            apply_mali_g57_fixes();
+            break;
+            
+        case REDMI_TURBO_4:
+            // MediaTek Dimensity 8400 - Mali-G720
+            apply_mali_g720_fixes();
+            break;
+            
+        default:
+            break;
+    }
+}
+
+void apply_adreno_730_fixes() {
+    // Adreno 730 specific fixes
+    
+    // 1. Pipeline cache handling
+    enable_pipeline_cache_serialization();
+    
+    // 2. Compute shader batching
+    set_compute_batch_size(128);
+    
+    // 3. Memory allocation pattern
+    set_memory_allocation_pattern("adreno_730");
+}
+
+void apply_adreno_740_turnip_fixes() {
+    // Adreno 740 via Turnip (Mesa Freedreno)
+    // Issue #4074: qdgralloc pixel format handling
+    
+    // 1. Enable Turnip-specific format mapping
+    enable_turnip_format_mapping();
+    
+    // 2. Handle qdgralloc format 0x3b
+    set_format_fallback(0x3b, VK_FORMAT_A2B10G10R10_UNORM_PACK32);
+    
+    // 3. Memory management for Turnip
+    set_turnip_memory_allocator();
+    
+    // 4. Pipeline compilation optimization
+    enable_turnip_pipeline_cache();
+}
+
+void apply_adreno_830_fixes() {
+    // Adreno 830 (Snapdragon 8 Gen 3)
+    
+    // Similar to 740 but with new features
+    apply_adreno_740_turnip_fixes();
+    
+    // Enable new features available on 830
+    enable_gpu_feature("rayTracingPipeline");
+    enable_gpu_feature("rayQuery");
+}
+
+void xiaomi_memory_workaround() {
+    // Work around MIUI/HyperOS memory management
+    
+    // MIUI tends to kill background processes aggressively
+    // iOS needs to stay in memory
+    
+    // 1. Request foreground priority for iOS process
+    set_foreground_priority();
+    
+    // 2. Increase OOM score adjustment
+    set_oom_score_adjust(-1000);
+    
+    // 3. Disable memory compression for iOS memory region
+    disable_memory_compression_for_ios();
+    
+    // 4. Lock critical memory pages
+    lock_critical_memory_pages();
+}
+
+void xiaomi_power_management_fix() {
+    // Fix power management issues that cause GPU resets
+    
+    // 1. Request high performance mode during iOS boot
+    request_performance_mode("high");
+    
+    // 2. Disable GPU power gating during boot
+    disable_gpu_power_gating();
+    
+    // 3. Keep CPU cores online
+    keep_cpu_cores_online();
+    
+    // 4. Set thermal policy
+    set_thermal_policy("performance");
+}
+
+void xiaomi_display_timing_fix() {
+    // Xiaomi display timing differences
+    
+    // Wait for display to be fully ready
+    wait_for_display_commit();
+    
+    // Sync with display refresh before starting iOS
+    sync_with_vsync();
+}