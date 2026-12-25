package com.thao.pocowidget;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.TrafficStats;
import android.os.BatteryManager;

import java.io.BufferedReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.io.File;
import java.io.FileReader;
import java.util.Locale;

/** Live device stats: battery temp, CPU temp, network speed, ping. Never throws. */
public final class Stats {

    private Stats() {
    }

    // ---- Battery temperature (real sensor) ----

    /** Degrees Celsius, or NaN if unavailable. */
    public static float batteryTempC(Context ctx) {
        try {
            Intent i = ctx.registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i == null) return Float.NaN;
            int tenths = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
            if (tenths == Integer.MIN_VALUE) return Float.NaN;
            return tenths / 10f;
        } catch (Exception e) {
            return Float.NaN;
        }
    }

    public static int batteryPercent(Context ctx) {
        try {
            Intent i = ctx.registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i == null) return -1;
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            if (level < 0 || scale <= 0) return -1;
            return Math.round(level * 100f / scale);
        } catch (Exception e) {
            return -1;
        }
    }

    // ---- CPU temperature (thermal zones, estimate fallback) ----

    public static final class CpuTemp {
        public final float celsius;
        public final boolean estimated;

        CpuTemp(float celsius, boolean estimated) {
            this.celsius = celsius;
            this.estimated = estimated;
        }
    }

    /**
     * Prefers a real thermal-zone reading, cpu-like zones first, then
     * any sane 20-95C zone. HyperOS/SELinux may block /sys/class/thermal
     * on some builds; then estimates from battery temp (marked ~).
     * Also tries hwmon temp inputs as a second source.
     */
    public static CpuTemp cpuTempC(Context ctx) {
        float best = Float.NaN;
        float bestScore = -1f;

        // Source 1: /sys/class/thermal/thermal_zone*/{type,temp}
        try {
            File[] zones = new File("/sys/class/thermal").listFiles();
            if (zones != null) {
                for (File zone : zones) {
                    if (!zone.getName().startsWith("thermal_zone")) continue;
                    String type = readFirstLine(new File(zone, "type"));
                    float v = parseTemp(readFirstLine(new File(zone, "temp")));
                    if (Float.isNaN(v)) continue;
                    float score = scoreZone(type);
                    if (score < 0f) continue; // battery/charger/etc: not CPU
                    if (score > bestScore
                            || (score == bestScore && (Float.isNaN(best) || v > best))) {
                        bestScore = score;
                        best = v;
                    }
                }
            }
        } catch (Exception ignored) {
            // fall through to hwmon / estimate
        }

        // Source 2: /sys/class/hwmon/hwmon*/{name,temp*_input,temp*_label}
        if (Float.isNaN(best) || bestScore < 50f) {
            try {
                File[] hwmons = new File("/sys/class/hwmon").listFiles();
                if (hwmons != null) {
                    for (File hw : hwmons) {
                        String name = readFirstLine(new File(hw, "name"));
                        File[] files = hw.listFiles();
                        if (files == null) continue;
                        for (File f : files) {
                            String fn = f.getName();
                            if (!fn.startsWith("temp") || !fn.endsWith("_input")) continue;
                            String label = readFirstLine(new File(hw,
                                    fn.replace("_input", "_label")));
                            float v = parseTemp(readFirstLine(f));
                            if (Float.isNaN(v)) continue;
                            float score = Math.max(scoreZone(label), scoreZone(name));
                            if (score < 0f) continue;
                            if (score > bestScore
                                    || (score == bestScore
                                            && (Float.isNaN(best) || v > best))) {
                                bestScore = score;
                                best = v;
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
                // fall through to estimate
            }
        }

        if (!Float.isNaN(best)) {
            return new CpuTemp(best, false);
        }
        float batt = batteryTempC(ctx);
        if (!Float.isNaN(batt)) {
            // Rough estimate: SoC runs hotter than battery under load.
            return new CpuTemp(batt + 14f, true);
        }
        return new CpuTemp(Float.NaN, true);
    }

    /** Parse a sysfs temp (degC, decidegC or millidegC). NaN if not sane. */
    private static float parseTemp(String raw) {
        if (raw == null) return Float.NaN;
        float v;
        try {
            v = Float.parseFloat(raw.trim());
        } catch (NumberFormatException e) {
            return Float.NaN;
        }
        if (v > 1000f) v = v / 1000f;       // millidegrees
        else if (v > 150f) v = v / 10f;     // decidegrees
        if (v < 20f || v > 95f) return Float.NaN; // sane CPU range
        return v;
    }

    /**
     * Higher = more CPU-like. Negative = definitely not CPU (skip).
     * Unknown-but-sane zones score low but are still accepted, so any
     * readable zone beats the battery estimate.
     */
    private static float scoreZone(String type) {
        if (type == null) return 10f;
        String t = type.toLowerCase(Locale.US).trim();
        // Not CPU: skip outright.
        if (t.contains("battery") || t.contains("batt") || t.contains("charger")
                || t.contains("usb") || t.contains("pmic") || t.contains("wifi")
                || t.contains("wlan") || t.contains("nfc") || t.contains("flash")
                || t.contains("camera") || t.contains("skin") || t.contains("xo")
                || t.contains("pa_") || t.contains("_pa") || t.equals("pa")) {
            return -1f;
        }
        if (t.contains("cpu")) return 100f;          // cpu, cpu0, mtktscpu...
        if (t.contains("cluster")) return 95f;       // cluster0/1 (big/little)
        if (t.contains("core")) return 90f;
        if (t.contains("mtkts")) return 85f;         // MediaTek thermal sensors
        if (t.contains("soc")) return 80f;
        if (t.contains("tsens")) return 75f;
        if (t.equals("ap") || t.startsWith("ap-") || t.startsWith("ap_")
                || t.contains("-ap") || t.contains("_ap")) return 70f; // app processor
        if (t.contains("mtk")) return 60f;
        if (t.contains("gpu")) return 40f;
        if (t.contains("ddr") || t.contains("mem")) return 30f;
        return 10f; // unknown but sane: still better than estimating
    }

    private static String readFirstLine(File f) {
        BufferedReader r = null;
        try {
            r = new BufferedReader(new FileReader(f));
            return r.readLine();
        } catch (Exception e) {
            return null;
        } finally {
            if (r != null) {
                try {
                    r.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    // ---- Network speed (TrafficStats deltas) ----

    private static long lastRx = -1L;
    private static long lastTx = -1L;
    private static long lastAtMs = 0L;

    public static final class NetSpeed {
        public final double downMbps;
        public final double upMbps;

        NetSpeed(double downMbps, double upMbps) {
            this.downMbps = downMbps;
            this.upMbps = upMbps;
        }
    }

    public static synchronized NetSpeed netSpeed() {
        long rx = TrafficStats.getTotalRxBytes();
        long tx = TrafficStats.getTotalTxBytes();
        long now = System.currentTimeMillis();
        if (rx == TrafficStats.UNSUPPORTED || tx == TrafficStats.UNSUPPORTED) {
            return new NetSpeed(0, 0);
        }
        if (lastRx < 0 || now <= lastAtMs) {
            lastRx = rx;
            lastTx = tx;
            lastAtMs = now;
            return new NetSpeed(0, 0);
        }
        double secs = (now - lastAtMs) / 1000.0;
        double down = Math.max(0, rx - lastRx) * 8.0 / secs / 1_000_000.0;
        double up = Math.max(0, tx - lastTx) * 8.0 / secs / 1_000_000.0;
        lastRx = rx;
        lastTx = tx;
        lastAtMs = now;
        return new NetSpeed(down, up);
    }


    // ---- Ping (TCP connect timing, background thread, cached) ----

    /**
     * Ping state values returned by {@link #pingMs()}:
     *   >= 0  last measured round-trip in ms
     *   -1    no result yet (show "-- ms")
     *   -2    last attempt timed out / unreachable (show "-- ms")
     *
     * Method: time a TCP connect to 8.8.8.8:53 (Google DNS, TCP open),
     * falling back to 1.1.1.1:53 (Cloudflare) if the first fails. This
     * needs no root and works where ICMP ping is blocked/filtered; the
     * connect handshake is ~1 round trip, so it tracks real ping closely
     * (usually within a few ms). Runs on a background thread; callers
     * (1s widget tick, app preview) only read the cached value and never
     * block. A new attempt starts at most every ~2 seconds.
     */
    public static final int PING_UNKNOWN = -1;
    public static final int PING_TIMEOUT = -2;

    private static volatile int cachedPingMs = PING_UNKNOWN;
    private static volatile long lastPingStartMs = 0L;
    private static volatile boolean pingInFlight = false;

    /** Non-blocking: returns cached ping, kicks off a refresh if stale. */
    public static int pingMs() {
        long now = System.currentTimeMillis();
        if (!pingInFlight && now - lastPingStartMs >= 2000L) {
            lastPingStartMs = now;
            pingInFlight = true;
            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    int result = measurePingMs();
                    cachedPingMs = result;
                    pingInFlight = false;
                }
            }, "livestats-ping");
            t.setDaemon(true);
            t.start();
        }
        return cachedPingMs;
    }

    /** Blocking measurement; background thread only. */
    private static int measurePingMs() {
        int ms = tcpConnectMs("8.8.8.8", 53, 1000);
        if (ms < 0) {
            ms = tcpConnectMs("1.1.1.1", 53, 1000);
        }
        return ms >= 0 ? ms : PING_TIMEOUT;
    }

    /** Milliseconds to open a TCP connection, or -1 on failure/timeout. */
    private static int tcpConnectMs(String host, int port, int timeoutMs) {
        Socket socket = new Socket();
        try {
            long start = System.nanoTime();
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            long elapsed = System.nanoTime() - start;
            return (int) Math.max(1L, Math.round(elapsed / 1_000_000.0));
        } catch (Exception e) {
            return -1;
        } finally {
            try {
                socket.close();
            } catch (Exception ignored) {
            }
        }
    }

    public static String formatPing(int ms) {
        if (ms < 0) return "-- ms";
        return ms + " ms";
    }

    public static String formatMbps(double mbps) {
        if (mbps < 0.1) return String.format(Locale.US, "%.0f Kbps", mbps * 1000);
        if (mbps < 10) return String.format(Locale.US, "%.1f Mbps", mbps);
        return String.format(Locale.US, "%.0f Mbps", mbps);
    }

    public static String formatTemp(float c) {
        if (Float.isNaN(c)) return "--.-°C";
        return String.format(Locale.US, "%.1f°C", c);
    }
}
