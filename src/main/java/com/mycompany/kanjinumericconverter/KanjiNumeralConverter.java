/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.kanjinumericconverter;

import java.util.Map;

/**
 *
 * @author okjun
 */

/**
 * 漢数字 ⇔ 算用数字 変換ユーティリティ(入力検証つき)
 *
 * 変換:
 *   toKanji(long / String)   : 12345 → 一万二千三百四十五
 *   toKanjiPositional(long)  : 2024  → 二〇二四
 *   toArabic(String)         : 一万二千三百四十五 → 12345
 *   convert(String)          : 向きを自動判定して変換
 *
 * 判定:
 *   validateKanji(String)    : 漢数字として適切か
 *   validateArabic(String)   : 算用数字として適切か
 *
 * 次のような入力を「不適切」と判定し、理由を返す(変換メソッドは IllegalArgumentException)。
 *   ・空文字 / null / 空白を含む
 *   ・数字以外の文字を含む          例: abc, 12a3, 一二a三
 *   ・算用数字と漢数字が混在する    例: 1二3, 一万2千
 *   ・位取りの文法が不正            例: 二千千, 百千, 一万二億, 二億万, 一二十, 一〇万
 *   ・先頭の不要な0                 例: 007, 〇一
 *   ・符号つき                      例: -5
 *   ・long の範囲(約922京)を超える
 */

public class KanjiNumeralConverter 
{
    /** 判定結果。valid が false のとき message に理由が入る。 */
    public record ValidationResult(boolean valid, String message) {
        static ValidationResult ok() {
            return new ValidationResult(true, "OK");
        }

        static ValidationResult ng(String message) {
            return new ValidationResult(false, message);
        }

        @Override
        public String toString() {
            return valid ? "適切" : "不適切: " + message;
        }
    }

    private static final char[] DIGITS = {'〇', '一', '二', '三', '四', '五', '六', '七', '八', '九'};
    private static final String[] BIG_UNITS = {"", "万", "億", "兆", "京"};
    private static final long[] BIG_VALUES = {
            1L, 10_000L, 100_000_000L, 1_000_000_000_000L, 10_000_000_000_000_000L};
    private static final long[] SMALL_VALUES = {1L, 10L, 100L, 1000L};

    // 漢数字 → 数値(大字・旧字体も受け付ける)
    private static final Map<Character, Integer> DIGIT_MAP = Map.ofEntries(
            Map.entry('〇', 0), Map.entry('零', 0),
            Map.entry('一', 1), Map.entry('壱', 1), Map.entry('壹', 1),
            Map.entry('二', 2), Map.entry('弐', 2), Map.entry('貳', 2),
            Map.entry('三', 3), Map.entry('参', 3), Map.entry('參', 3),
            Map.entry('四', 4), Map.entry('五', 5), Map.entry('六', 6),
            Map.entry('七', 7), Map.entry('八', 8), Map.entry('九', 9));

    // 位 → 位の段階(SMALL_VALUES / BIG_VALUES の添字)
    private static final Map<Character, Integer> SMALL_UNIT_MAP = Map.of(
            '十', 1, '拾', 1, '百', 2, '千', 3, '阡', 3);
    private static final Map<Character, Integer> BIG_UNIT_MAP = Map.of(
            '万', 1, '億', 2, '兆', 3, '京', 4);

    // ============================================================
    // 公開API: 判定
    // ============================================================

    /** 漢数字として適切かどうかを判定する。 */
    public static ValidationResult validateKanji(String s) {
        try {
            parseKanjiStrict(s);
            return ValidationResult.ok();
        } catch (IllegalArgumentException e) {
            return ValidationResult.ng(e.getMessage());
        }
    }

    /** 算用数字(半角・全角)として適切かどうかを判定する。 */
    public static ValidationResult validateArabic(String s) {
        try {
            parseArabicStrict(s);
            return ValidationResult.ok();
        } catch (IllegalArgumentException e) {
            return ValidationResult.ng(e.getMessage());
        }
    }

    // ============================================================
    // 公開API: 変換
    // ============================================================

    /** 漢数字 → 算用数字。不適切な入力は IllegalArgumentException。 */
    public static long toArabic(String kanji) {
        return parseKanjiStrict(kanji);
    }

    /** 算用数字(文字列) → 位取り記数法の漢数字。不適切な入力は IllegalArgumentException。 */
    public static String toKanji(String arabic) {
        return toKanji(parseArabicStrict(arabic));
    }

    /** 数値 → 位取り記数法の漢数字(例: 10305 → 一万三百五)。 */
    public static String toKanji(long number) {
        if (number < 0) {
            throw invalid("負の数には対応していません: " + number);
        }
        if (number == 0) {
            return "零";
        }

        StringBuilder sb = new StringBuilder();
        int unitIndex = 0;
        long rest = number;
        while (rest > 0) {
            int group = (int) (rest % 10_000);
            rest /= 10_000;
            if (group != 0) {
                sb.insert(0, convertGroup(group) + BIG_UNITS[unitIndex]);
            }
            unitIndex++;
        }
        return sb.toString();
    }

    /** 数値 → 並べ書きの漢数字(例: 2024 → 二〇二四)。 */
    public static String toKanjiPositional(long number) {
        if (number < 0) {
            throw invalid("負の数には対応していません: " + number);
        }
        StringBuilder sb = new StringBuilder();
        for (char c : Long.toString(number).toCharArray()) {
            sb.append(DIGITS[c - '0']);
        }
        return sb.toString();
    }

    /**
     * 入力に算用数字が含まれていれば算用数字→漢数字、そうでなければ漢数字→算用数字へ変換する。
     * 文字と数字の混在など不適切な入力は IllegalArgumentException。
     */
    public static String convert(String input) {
        boolean arabicSide = input != null && input.codePoints().anyMatch(cp -> isArabicDigit(cp));
        return arabicSide ? toKanji(input) : String.valueOf(toArabic(input));
    }

    // ============================================================
    // 内部: 文字種チェック
    // ============================================================

    private static IllegalArgumentException invalid(String message) {
        return new IllegalArgumentException(message);
    }

    public static boolean isArabicDigit(int cp) {
        return (cp >= '0' && cp <= '9') || (cp >= '０' && cp <= '９');
    }

    public static boolean isKanjiNumeral(int cp) {
        if (cp > 0xFFFF) {
            return false;
        }
        char c = (char) cp;
        return DIGIT_MAP.containsKey(c) || SMALL_UNIT_MAP.containsKey(c) || BIG_UNIT_MAP.containsKey(c);
    }

    /**
     * 文字種のチェック(数字以外の文字・算用数字と漢数字の混在)。
     * @param expectKanji true: 漢数字を期待 / false: 算用数字を期待
     */
    public static void checkCharacters(String s, boolean expectKanji) {
        if (s == null || s.isEmpty()) {
            throw invalid("入力が空です");
        }

        boolean hasArabic = false;
        boolean hasKanji = false;
        int otherCodePoint = -1;
        int otherPosition = -1;

        int position = 0;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            position++;

            if (isArabicDigit(cp)) {
                hasArabic = true;
            } else if (isKanjiNumeral(cp)) {
                hasKanji = true;
            } else if (otherPosition < 0) {
                otherCodePoint = cp;
                otherPosition = position;
            }
        }

        if (otherPosition >= 0) {
            String what = Character.isWhitespace(otherCodePoint)
                    ? "空白文字"
                    : "数字以外の文字 '" + new String(Character.toChars(otherCodePoint)) + "'";
            String note = (hasArabic || hasKanji)
                    ? "(文字と数字が混在しています)"
                    : "(数字が含まれていません)";
            throw invalid(what + "(" + otherPosition + "文字目)を含んでいます" + note);
        }
        if (hasArabic && hasKanji) {
            throw invalid("算用数字と漢数字が混在しています");
        }
        if (expectKanji && hasArabic) {
            throw invalid("算用数字です。漢数字を入力してください");
        }
        if (!expectKanji && hasKanji) {
            throw invalid("漢数字です。算用数字を入力してください");
        }
    }

    // ============================================================
    // 内部: 算用数字のパース(厳密)
    // ============================================================

    public static long parseArabicStrict(String s) {
        if (s != null && !s.isEmpty() && "+-－＋−".indexOf(s.charAt(0)) >= 0) {
            throw invalid("符号は使えません(0以上の整数のみ対応しています)");
        }
        checkCharacters(s, false);

        // 全角数字を半角に揃える
        StringBuilder norm = new StringBuilder();
        for (char c : s.toCharArray()) {
            norm.append(c >= '０' && c <= '９' ? (char) ('0' + (c - '０')) : c);
        }
        String n = norm.toString();

        if (n.length() > 1 && n.charAt(0) == '0') {
            throw invalid("先頭に不要な0があります");
        }
        try {
            return Long.parseLong(n);
        } catch (NumberFormatException e) {
            throw invalid("値が大きすぎます(long の範囲を超えています)");
        }
    }

    // ============================================================
    // 内部: 漢数字のパース(厳密)
    // ============================================================

    public static long parseKanjiStrict(String s) {
        checkCharacters(s, true);

        boolean hasUnit = s.chars().anyMatch(c ->
                SMALL_UNIT_MAP.containsKey((char) c) || BIG_UNIT_MAP.containsKey((char) c));
        try {
            return hasUnit ? parseWithUnits(s) : parsePositional(s);
        } catch (ArithmeticException e) {
            throw invalid("値が大きすぎます(long の範囲を超えています)");
        }
    }

    /** 位(十百千万億…)を含まない並べ書き。例: 二〇二四 */
    public static long parsePositional(String s) {
        if (s.length() > 1 && DIGIT_MAP.get(s.charAt(0)) == 0) {
            throw invalid("先頭に〇(零)は置けません");
        }
        long result = 0;
        for (char c : s.toCharArray()) {
            result = Math.addExact(Math.multiplyExact(result, 10L), DIGIT_MAP.get(c));
        }
        return result;
    }

    /** 位を含む位取り表記。例: 一万二千三百四十五 */
    public static long parseWithUnits(String s) {
        long total = 0;    // 万以上の位まで確定した値
        long section = 0;  // 現在の4桁グループ内の値(千・百・十まで確定)
        long current = 0;  // 直前に読んだ数字(まだ位が付いていない)
        boolean hasCurrent = false;
        int lastBig = Integer.MAX_VALUE;    // 直前の万以上の位(降順チェック用)
        int lastSmall = Integer.MAX_VALUE;  // 直前の千・百・十(降順チェック用)

        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            int pos = i + 1;

            Integer digit = DIGIT_MAP.get(c);
            if (digit != null) {
                if (digit == 0) {
                    throw invalid("位取り表記の中に〇(零)は使えません(" + pos + "文字目)");
                }
                if (hasCurrent) {
                    throw invalid("数字が連続しています(" + pos + "文字目)");
                }
                current = digit;
                hasCurrent = true;
                continue;
            }

            Integer small = SMALL_UNIT_MAP.get(c);
            if (small != null) {
                if (small >= lastSmall) {
                    throw invalid("位の順序が不正、または同じ位が重複しています: '" + c + "'(" + pos + "文字目)");
                }
                long coefficient = hasCurrent ? current : 1; // 「十」「百」「千」の前の一は省略可
                section = Math.addExact(section, Math.multiplyExact(coefficient, SMALL_VALUES[small]));
                lastSmall = small;
                hasCurrent = false;
                current = 0;
                continue;
            }

            int big = BIG_UNIT_MAP.get(c);
            if (big >= lastBig) {
                throw invalid("位の順序が不正、または同じ位が重複しています: '" + c + "'(" + pos + "文字目)");
            }
            long group = section + (hasCurrent ? current : 0);
            if (group == 0) {
                if (i == 0) {
                    group = 1; // 先頭の「万」だけは一万とみなす
                } else {
                    throw invalid("'" + c + "' の前に数がありません(" + pos + "文字目)");
                }
            }
            total = Math.addExact(total, Math.multiplyExact(group, BIG_VALUES[big]));
            lastBig = big;
            lastSmall = Integer.MAX_VALUE;
            section = 0;
            current = 0;
            hasCurrent = false;
        }
        return Math.addExact(total, section + (hasCurrent ? current : 0));
    }

    // ============================================================
    // 内部: 数値 → 漢数字
    // ============================================================

    /** 1〜9999 を漢数字にする。千・百・十の「一」は省略する。 */
    public static String convertGroup(int n) {
        StringBuilder sb = new StringBuilder();
        int[] values = {1000, 100, 10};
        char[] units = {'千', '百', '十'};

        for (int i = 0; i < values.length; i++) {
            int d = n / values[i];
            n %= values[i];
            if (d > 0) {
                if (d > 1) {
                    sb.append(DIGITS[d]);
                }
                sb.append(units[i]);
            }
        }
        if (n > 0) {
            sb.append(DIGITS[n]);
        }
        return sb.toString();
    }
}
