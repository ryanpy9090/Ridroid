// MediaTek chipset support header
#pragma once

enum MtkSoC {
    MT6789,   // Helio G99
    MT6893,   // Dimensity 1200
    MT6895,   // Dimensity 9000
    MT6899,   // Dimensity 8400
    MT6983,   // Dimensity 9200
    MT6989,   // Dimensity 9300
    UNKNOWN,
};

// Initialize MediaTek-specific GPU delays
void mediatek_init_gpu_delay(MtkSoC soc);

// Download firmware with MediaTek-optimized retry
bool mediatek_firmware_download(const char* url, const char* dest);

// Fix GPU host initialization for MediaTek
void mediatek_gpu_host_init_fix(MtkSoC soc);

// Fix memory initialization for MediaTek
void mediatek_memory_init_fix(MtkSoC soc);

// Detect MediaTek SoC
MtkSoC detect_mediaTek_soc();