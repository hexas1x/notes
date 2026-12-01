package com.hexas1x.notes;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;

public final class SearchUtils {
    private SearchUtils() {
    }

    public static boolean containsIgnoreCase(String text, String query) {
        if (query == null || query.isEmpty()) return true;
        return indexOfIgnoreCase(text, query, 0) >= 0;
    }

    public static int indexOfIgnoreCase(String text, String query) {
        return indexOfIgnoreCase(text, query, 0);
    }

    private static int indexOfIgnoreCase(String text, String query, int from) {
        if (text == null || query == null || query.isEmpty()) return -1;
        int max = text.length() - query.length();
        for (int i = Math.max(0, from); i <= max; i++) {
            if (text.regionMatches(true, i, query, 0, query.length())) {
                return i;
            }
        }
        return -1;
    }

    public static CharSequence highlight(Context context, String text, String query) {
        if (text == null) return "";
        if (query == null || query.isEmpty()) return text;

        SpannableString result = new SpannableString(text);
        int color = ThemeManager.color(context, R.attr.notesPrimary);
        int from = 0;
        int length = query.length();
        while (from <= text.length() - length) {
            int index = indexOfIgnoreCase(text, query, from);
            if (index < 0) break;
            int end = index + length;
            result.setSpan(new StyleSpan(Typeface.BOLD),
                    index, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            result.setSpan(new ForegroundColorSpan(color),
                    index, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            from = end;
        }
        return result;
    }

    public static String preview(String text, String query) {
        if (text == null) return "";
        if (query == null || query.isEmpty()) return text;

        int index = indexOfIgnoreCase(text, query);
        if (index < 0) return text;

        int start = Math.max(0, index - 48);
        int end = Math.min(text.length(), index + query.length() + 96);
        String snippet = text.substring(start, end).trim();
        if (start > 0) snippet = "…" + snippet;
        if (end < text.length()) snippet = snippet + "…";
        return snippet;
    }
}
