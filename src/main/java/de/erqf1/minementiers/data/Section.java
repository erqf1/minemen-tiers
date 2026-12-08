package de.erqf1.minementiers.data;

/**
 * Practice ladder on Minemen Club; each has its own player page. Only Modern Practice (1.21) has
 * ranked tiers, so that is the only one the mod reads. Classic (1.8) has just ELO and is left out.
 */
public enum Section {
    /** 1.21 combat. Ranked kits carry a title from LT5 up to HT1. */
    MODERN("modern");

    private final String path;

    Section(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }
}
