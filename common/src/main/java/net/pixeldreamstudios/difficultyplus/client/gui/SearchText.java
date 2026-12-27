package net.pixeldreamstudios.difficultyplus.client.gui;

import java.util.Locale;

public final class SearchText {

    private static final String SPACE = "\\s+";

    private SearchText() {}

    public static boolean matches(String query, String... texts) {
        String joined = String.join("\n", texts).toLowerCase(Locale.ROOT);
        for (String word : query.trim().toLowerCase(Locale.ROOT).split(SPACE)) {
            if (!joined.contains(word)) {
                return false;
            }
        }
        return true;
    }
}
