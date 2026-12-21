// Samsung Exynos chipset support header
#pragma once

enum ExynosSoc {
    EXYNOS_1380,  // Galaxy A54
    EXYNOS_1480,  // Galaxy A55
    EXYNOS_1580,  // Galaxy A56
    EXYNOS_2100,  // Galaxy S21 FE
    EXYNOS_2200,  // Galaxy S22 series
    EXYNOS_2400,  // Galaxy S24 series
    UNKNOWN,
};

// Initialize GPU for Exynos
void exynos_gpu_init_fix(ExynosSoc soc);

// Apply Mali-G78 PanVK fix
void apply_mali_g78_panvk_fix();

// Initialize Xclipse GPUs
void init_xclipse_550();
void init_xclipse_920();
void init_xclipse_540();

// Galaxy S24 Ultra specific fix
void samsung_s24_ultra_fix();

// Display initialization fix
void exynos_display_init_fix(ExynosSoc soc);

// Detect Exynos SoC
ExynosSoc detect_exynos_soc();