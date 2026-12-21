// Xiaomi Snapdragon device support header
#pragma once

enum XiaomiDevice {
    XIAOMI_12,        // Snapdragon 8 Gen 1
    XIAOMI_12S,       // Snapdragon 8+ Gen 1
    XIAOMI_12S_ULTRA, // Snapdragon 8+ Gen 1
    XIAOMI_13,        // Snapdragon 8 Gen 2
    XIAOMI_13_ULTRA,  // Snapdragon 8 Gen 2
    XIAOMI_14,        // Snapdragon 8 Gen 3
    XIAOMI_14_ULTRA,  // Snapdragon 8 Gen 3
    REDMI_NOTE_14,    // Helio G99 / Dimensity
    REDMI_TURBO_4,    // Dimensity 8400
    UNKNOWN,
};

// Initialize GPU driver for Xiaomi device
void xiaomi_gpu_driver_init(XiaomiDevice device);

// Adreno fixes
void apply_adreno_730_fixes();
void apply_adreno_740_turnip_fixes();
void apply_adreno_830_fixes();

// MIUI/HyperOS memory workarounds
void xiaomi_memory_workaround();

// Power management fix
void xiaomi_power_management_fix();

// Display timing fix
void xiaomi_display_timing_fix();

// Detect Xiaomi device
XiaomiDevice detect_xiaomi_device();