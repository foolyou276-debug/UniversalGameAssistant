package com.universal.gameassistant;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;

public class SystemStatsHelper {

    private long prevTotalCpu = 0;
    private long prevIdleCpu = 0;

    private static final String[] GPU_PCT_PATHS = new String[] {
            "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",          // Qualcomm Adreno
            "/sys/kernel/gpu/gpu_busy",                              // Samsung / Generic
            "/sys/module/ged/parameters/gpu_loading",                // MediaTek Mali
            "/proc/mali/utilization",                                // ARM Mali
            "/sys/devices/platform/mali/utilization",                // Mali platform
            "/sys/devices/platform/13000000.mali/utilization",       // MediaTek Dimensity Mali
            "/sys/devices/platform/18500000.mali/utilization"        // Exynos Mali
    };

    private static final String[] GPU_BUSY_PAIR_PATHS = new String[] {
            "/sys/class/kgsl/kgsl-3d0/gpubusy"                       // Qualcomm Adreno "busy total"
    };

    private static final String[] GPU_CUR_FREQ_PATHS = new String[] {
            "/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq",
            "/sys/class/devfreq/gpufreq/cur_freq",
            "/sys/kernel/gpu/gpu_clock"
    };

    private static final String[] GPU_MAX_FREQ_PATHS = new String[] {
            "/sys/class/kgsl/kgsl-3d0/devfreq/max_freq",
            "/sys/class/devfreq/gpufreq/max_freq",
            "/sys/kernel/gpu/gpu_max_clock"
    };

    /**
     * Returns real CPU usage percentage (0-100), or -1 if blocked by OS/SELinux.
     * Tries /proc/stat delta first, then real per-core CPU frequency ratio (scaling_cur_freq / cpuinfo_max_freq).
     */
    public int getCpuUsagePercent() {
        int procStat = readProcStatCpu();
        if (procStat >= 0) return procStat;
        return readCpuFreqUtilization();
    }

    private int readProcStatCpu() {
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/stat"))) {
            String line = br.readLine();
            if (line == null || !line.startsWith("cpu ")) return -1;
            String[] parts = line.trim().split("\s+");
            if (parts.length < 5) return -1;

            long user = Long.parseLong(parts[1]);
            long nice = Long.parseLong(parts[2]);
            long system = Long.parseLong(parts[3]);
            long idle = Long.parseLong(parts[4]);
            long iowait = parts.length > 5 ? Long.parseLong(parts[5]) : 0;
            long irq = parts.length > 6 ? Long.parseLong(parts[6]) : 0;
            long softirq = parts.length > 7 ? Long.parseLong(parts[7]) : 0;

            long total = user + nice + system + idle + iowait + irq + softirq;
            long idleAll = idle + iowait;

            if (prevTotalCpu == 0) {
                prevTotalCpu = total;
                prevIdleCpu = idleAll;
                return -1;
            }
            long diffTotal = total - prevTotalCpu;
            long diffIdle = idleAll - prevIdleCpu;
            prevTotalCpu = total;
            prevIdleCpu = idleAll;

            if (diffTotal <= 0) return 0;
            int pct = (int) (((diffTotal - diffIdle) * 100L) / diffTotal);
            return Math.max(0, Math.min(100, pct));
        } catch (Exception e) {
            return -1;
        }
    }

    private int readCpuFreqUtilization() {
        int cores = Runtime.getRuntime().availableProcessors();
        double sumRatio = 0.0;
        int validCores = 0;

        for (int i = 0; i < cores; i++) {
            long cur = readLongFile("/sys/devices/system/cpu/cpu" + i + "/cpufreq/scaling_cur_freq");
            long max = readLongFile("/sys/devices/system/cpu/cpu" + i + "/cpufreq/cpuinfo_max_freq");
            if (max <= 0) {
                max = readLongFile("/sys/devices/system/cpu/cpu" + i + "/cpufreq/scaling_max_freq");
            }
            if (cur > 0 && max > 0) {
                sumRatio += Math.min(1.0, (double) cur / (double) max);
                validCores++;
            }
        }
        if (validCores == 0) return -1;
        return (int) Math.round((sumRatio / validCores) * 100.0);
    }

    /**
     * Returns real GPU load percentage (0-100), or -1 if blocked by OS/SELinux.
     */
    public int getGpuUsagePercent() {
        for (String path : GPU_PCT_PATHS) {
            String raw = readFirstLine(path);
            if (raw != null) {
                String digits = raw.replaceAll("[^0-9]", "");
                if (!digits.isEmpty()) {
                    try {
                        int val = Integer.parseInt(digits);
                        if (val >= 0 && val <= 100) return val;
                    } catch (Exception ignored) {}
                }
            }
        }

        for (String path : GPU_BUSY_PAIR_PATHS) {
            String raw = readFirstLine(path);
            if (raw != null) {
                String[] parts = raw.trim().split("\s+");
                if (parts.length >= 2) {
                    try {
                        long busy = Long.parseLong(parts[0]);
                        long total = Long.parseLong(parts[1]);
                        if (total > 0) {
                            return (int) Math.max(0, Math.min(100, (busy * 100L) / total));
                        }
                    } catch (Exception ignored) {}
                }
            }
        }

        for (int i = 0; i < GPU_CUR_FREQ_PATHS.length; i++) {
            long cur = readLongFile(GPU_CUR_FREQ_PATHS[i]);
            long max = readLongFile(GPU_MAX_FREQ_PATHS[i]);
            if (cur > 0 && max > 0) {
                return (int) Math.max(0, Math.min(100, (cur * 100L) / max));
            }
        }
        return -1;
    }

    public int getRamUsagePercent(Context ctx) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return 0;
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        if (mi.totalMem <= 0) return 0;
        return (int) (((mi.totalMem - mi.availMem) * 100L) / mi.totalMem);
    }

    public long getFreeRamMb(Context ctx) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return 0;
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return mi.availMem / (1024L * 1024L);
    }

    public int getBatteryLevel(Context ctx) {
        Intent bat = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return bat != null ? bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) : -1;
    }

    public float getBatteryTempC(Context ctx) {
        Intent bat = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int raw = bat != null ? bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) : 0;
        return raw / 10f;
    }

    private long readLongFile(String path) {
        String line = readFirstLine(path);
        if (line == null) return -1;
        try {
            return Long.parseLong(line.trim());
        } catch (Exception e) {
            return -1;
        }
    }

    private String readFirstLine(String path) {
        File f = new File(path);
        if (!f.exists() || !f.canRead()) return null;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            return br.readLine();
        } catch (Exception e) {
            return null;
        }
    }
}
