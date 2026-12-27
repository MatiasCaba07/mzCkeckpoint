package com.mzcheckpoint.spirit;

/** The six attributes a spirit can have. */
public enum Element {
    FIRE, WATER, WIND, EARTH, YIN, YANG;

    public static Element byName(String name) {
        for (Element e : values()) if (e.name().equalsIgnoreCase(name)) return e;
        return YIN;
    }
}
