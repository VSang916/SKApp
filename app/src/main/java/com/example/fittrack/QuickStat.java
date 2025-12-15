package com.example.fittrack;

public class QuickStat {
    private String label;
    private String value;

    public QuickStat(String label, String value) {
        this.label = label;
        this.value = value;
    }

    public String getLabel() { return label; }
    public String getValue() { return value; }
}
