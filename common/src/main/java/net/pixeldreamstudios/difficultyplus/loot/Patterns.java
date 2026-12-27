package net.pixeldreamstudios.difficultyplus.loot;

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public final class Patterns {

    public static final String EXCLUDE = "!";
    public static final String TAG = "#";
    public static final String REGEX = "~";
    public static final String ANY = "*";

    private Patterns() {}

    public static boolean matches(List<String> patterns, Predicate<String> test) {
        boolean asked = false;
        boolean matched = false;
        for (String pattern : patterns) {
            if (pattern.startsWith(EXCLUDE)) {
                if (test.test(pattern.substring(EXCLUDE.length()))) {
                    return false;
                }
            } else {
                asked = true;
                matched = matched || test.test(pattern);
            }
        }
        return matched || !asked;
    }

    public static boolean valid(String pattern) {
        String body = pattern.startsWith(EXCLUDE) ? pattern.substring(EXCLUDE.length()) : pattern;
        if (body.isBlank()) {
            return false;
        }
        if (body.equals(ANY)) {
            return true;
        }
        if (body.startsWith(REGEX)) {
            return validRegex(body.substring(REGEX.length()));
        }
        return ResourceLocation.tryParse(body.startsWith(TAG) ? body.substring(TAG.length()) : body) != null;
    }

    private static boolean validRegex(String regex) {
        try {
            Pattern.compile(regex);
            return !regex.isBlank();
        } catch (PatternSyntaxException e) {
            return false;
        }
    }
}
