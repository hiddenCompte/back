
package com.example.shop.company;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** "Boutique Salma & Fils" devient "boutique-salma-fils". */
public final class SlugGenerator {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");
    private static final String FALLBACK = "boutique";

    private SlugGenerator() {}

    public static String slugify(String input, int maxLength) {
        if (input == null) {
            return FALLBACK;
        }
        String s = Normalizer.normalize(input, Normalizer.Form.NFD);
        s = DIACRITICS.matcher(s).replaceAll("");
        s = s.toLowerCase(Locale.ROOT);
        s = NON_ALPHANUMERIC.matcher(s).replaceAll("-");
        s = trimDashes(s);
        if (s.length() > maxLength) {
            s = trimDashes(s.substring(0, maxLength));
        }
        // Nom entièrement en arabe ou en symboles : rien d'exploitable
        return s.isEmpty() ? FALLBACK : s;
    }

    private static String trimDashes(String s) {
        int start = 0;
        int end = s.length();
        while (start < end && s.charAt(start) == '-') start++;
        while (end > start && s.charAt(end - 1) == '-') end--;
        return s.substring(start, end);
    }
}
