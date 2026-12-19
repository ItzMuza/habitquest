package com.habitquest.model;

/** The two collectible items. They are tools for the habit system, not weapons. */
public enum ItemType {
    ARMOR("Armor"),
    SWORD("Sword");

    private final String label;

    ItemType(String label) { this.label = label; }

    public String getLabel() { return label; }
}
