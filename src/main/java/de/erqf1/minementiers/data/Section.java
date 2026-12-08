package de.erqf1.minementiers.data;

/** The two practice ladders Minemen Club runs. Each has its own player page. */
public enum Section {
    /** 1.21 combat. Ranked kits carry a tier such as HT3 or LT4. */
    MODERN("modern"),
    /** 1.8 combat. Only an ELO number, no tier. */
    CLASSIC("classic");

    private final String path;

    Section(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }
}
