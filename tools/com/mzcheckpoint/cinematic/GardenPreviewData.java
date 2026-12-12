package com.mzcheckpoint.cinematic;

/**
 * Prints, frame by frame (30 fps), the numbers of both Garden cinematics as CSV, for the offline preview video (tools/garden_preview.py).
 *   java -cp <classes> com.mzcheckpoint.cinematic.GardenPreviewData entry|exit
 */
public final class GardenPreviewData {
    public static void main(String[] a) {
        boolean entry = a.length > 0 && a[0].equals("entry");
        double[] c = new double[3], g = new double[3];
        if (entry) {
            int s = Math.round(GardenEntryTimeline.SCENE_S * 30), w = Math.round(GardenEntryTimeline.WHITE_MIN_S * 30), o = Math.round(GardenEntryTimeline.OPEN_S * 30);
            for (int i = 0; i < s + w + o; i++) {
                String ph; float t;
                if (i < s) { ph = "scene"; t = i / 30f; } else if (i < s + w) { ph = "white"; t = (i - s) / 30f; } else { ph = "open"; t = (i - s - w) / 30f; }
                GardenEntryTimeline.shot(Math.min(i / 30f, GardenEntryTimeline.SCENE_S), c, g);
                float tt = i / 30f;
                System.out.println(String.join(",", ph, f(t), f(GardenEntryTimeline.tint(tt)), f(GardenEntryTimeline.vignette(tt)), f(GardenEntryTimeline.pulse(tt)),
                    f(GardenEntryTimeline.chestGlow(tt)), f(GardenEntryTimeline.disc(tt)), f(GardenEntryTimeline.hole(t)), f(GardenEntryTimeline.haze(t)),
                    f(GardenEntryTimeline.openVignette(t)), f(c[0]), f(c[1]), f(c[2]), f(g[0]), f(g[1]), f(g[2]), f(GardenEntryTimeline.headDroop(tt)),
                    f(GardenEntryTimeline.openPitch(t)), f(GardenEntryTimeline.openDy(t)), f(GardenEntryTimeline.openPush(t)), f(GardenEntryTimeline.column(tt)),
                    f(GardenEntryTimeline.chestUp(tt))));
            }
        } else {
            int s = Math.round(GardenExitTimeline.WHITE_S * 30), w = Math.round(GardenExitTimeline.WHITE_MIN_S * 30), k = Math.round(GardenExitTimeline.WAKE_S * 30);
            for (int i = 0; i < s + w + k; i++) {
                String ph; float t;
                if (i < s) { ph = "seated"; t = i / 30f; } else if (i < s + w) { ph = "white"; t = (i - s) / 30f; } else { ph = "wake"; t = (i - s - w) / 30f; }
                float tt = i / 30f;
                System.out.println(String.join(",", ph, f(t), f((float) GardenExitTimeline.dolly(tt)), f(GardenExitTimeline.bowPitch(tt)), f((float) GardenExitTimeline.bowDy(tt)),
                    f(GardenExitTimeline.disc(tt)), f(GardenExitTimeline.white(tt)), f(GardenExitTimeline.vignette(tt)), f(GardenExitTimeline.swayPitch(tt)),
                    f(GardenExitTimeline.swayYaw(tt)), f(GardenExitTimeline.haze(t)), f(GardenExitTimeline.chill(t)), f(GardenExitTimeline.vignetteWake(t)),
                    f((float) GardenExitTimeline.eyeHeight(t, 1.62)), f(GardenExitTimeline.wakePitch(t)), f(GardenExitTimeline.wakeYaw(t)), f((float) GardenExitTimeline.wakeBack(t))));
            }
        }
    }
    static String f(double v) { return String.format(java.util.Locale.ROOT, "%.4f", v); }
}
