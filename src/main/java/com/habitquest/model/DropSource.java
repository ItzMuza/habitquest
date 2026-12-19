package com.habitquest.model;

/** Where an item can drop from. The chance of each source is stored in the database (see DropRule). */
public enum DropSource {
    BOTTLE_GOLD("Gold medal"),
    BOTTLE_SILVER("Silver medal"),
    BOTTLE_BRONZE("Bronze medal"),
    DUEL_WIN("Duel win");

    private final String label;

    DropSource(String label) { this.label = label; }

    public String getLabel() { return label; }
}
