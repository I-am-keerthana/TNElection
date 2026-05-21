package com.tnelection.app;

/**
 * Represents a Tamil Nadu Assembly Constituency.
 * ECI uses a numeric AC number padded to 2 digits, prefixed with state code S22.
 * URL format: .../candidateswise-S22{acNo}.htm  e.g. S2201, S2202 ... S22234
 */
public class Constituency {
    public final int number;      // 1-234
    public final String name;
    public final String district;

    public Constituency(int number, String name, String district) {
        this.number = number;
        this.name = name;
        this.district = district;
    }

    /** Returns the ECI AC code e.g. "S2201", "S22101" */
    public String getEciCode() {
        return "S22" + number;
    }

    @Override
    public String toString() {
        return number + ". " + name + " (" + district + ")";
    }
}
