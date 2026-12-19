package com.apillc.swedegate.core;

public final class Rules {
    public static final String REQUEST = "/swede-gate/v1/prepare";
    public static final String REPLY = "/swede-gate/v1/reply/";
    public static final int DEFAULT_FEET = 500;
    public static final String GATEWISE_PACKAGE = "com.gatewisemultifamily.android";
    public static final long COOLDOWN_MS = 5 * 60 * 1000;
    public static boolean valid(double lat, double lng, int feet) {
        return Double.isFinite(lat) && Double.isFinite(lng)
            && lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180
            && feet >= 350 && feet <= 2000;
    }
    public static float meters(int feet) { return feet * 0.3048f; }
    public static boolean canNotify(long now, long last) {
        return last == 0 || (now >= last && now - last >= COOLDOWN_MS) || now < last;
    }
    private Rules() {}
}
