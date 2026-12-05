package com.yubi.bondengine;

public enum DayCountConvention {
    THIRTY_360("30/360"),
    ACT_360("ACT/360"),
    ACT_365F("ACT/365F"),
    ACT_ACT("ACT/ACT");

    private final String label;

    DayCountConvention(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
