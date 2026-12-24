package com.foxy.launcher;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TelemetryReader {
    private static final String THERMAL_TEMP = "/sys/class/thermal/thermal_zone0/temp";
    private static final String CPU_MAX_FREQ = "/sys/devices/system/cpu/cpu0/cpufreq/scaling_max_freq";
    private static final String GPU_MANUAL = "/sys/devices/platform/mali-utgard.0/dvfs/manual";

    private static final Pattern FIRST_INT = Pattern.compile("(\\d+)");

    private TelemetryReader() {}

    private static String readFirstLine(String path) {
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(path), 128);
            String line = reader.readLine();
            return line == null ? "" : line.trim();
        } catch (IOException e) {
            return "";
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {}
            }
        }
    }

    private static int parseFirstInt(String raw, int fallback) {
        if (raw == null || raw.isEmpty()) return fallback;
        Matcher m = FIRST_INT.matcher(raw);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {}
        }
        return fallback;
    }

    public static String readPillText() {
        int tempC = parseFirstInt(readFirstLine(THERMAL_TEMP), -1);
        if (tempC > 200) {
            tempC = tempC / 1000;
        }
        int cpuKhz = parseFirstInt(readFirstLine(CPU_MAX_FREQ), -1);
        int gpuMhz = parseFirstInt(readFirstLine(GPU_MANUAL), -1);

        String tempStr = tempC >= 0 ? (tempC + "°C") : "--°C";
        String cpuStr = cpuKhz > 0
                ? String.format(Locale.US, "%.2fG", cpuKhz / 1000000.0)
                : "--G";
        String gpuStr = gpuMhz > 0 ? (gpuMhz + "M") : "--M";

        return tempStr + " · " + cpuStr + " · " + gpuStr;
    }
}
