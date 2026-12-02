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
public class KanjiNumeralConverter 
{
    private static final char[] DIGITS = {'〇', '一', '二', '三', '四', '五', '六', '七', '八', '九'};
    private static final String[] BIG_UNITS = {"", "万", "億", "兆", "京"};

    // 漢数字 → 数値 のテーブル(大字・旧字体も受け付ける)
    private static final Map<Character, Integer> DIGIT_MAP = Map.ofEntries(
            Map.entry('〇', 0), Map.entry('零', 0),
            Map.entry('一', 1), Map.entry('壱', 1), Map.entry('壹', 1),
            Map.entry('二', 2), Map.entry('弐', 2), Map.entry('貳', 2),
            Map.entry('三', 3), Map.entry('参', 3), Map.entry('參', 3),
            Map.entry('四', 4), Map.entry('五', 5), Map.entry('六', 6),
            Map.entry('七', 7), Map.entry('八', 8), Map.entry('九', 9));

    private static final Map<Character, Long> SMALL_UNIT_MAP = Map.of(
            '十', 10L, '拾', 10L, '百', 100L, '千', 1000L, '阡', 1000L);

    private static final Map<Character, Long> BIG_UNIT_MAP = Map.of(
            '万', 10_000L,
            '億', 100_000_000L,
            '兆', 1_000_000_000_000L,
            '京', 10_000_000_000_000_000L);

    // ------------------------------------------------------------
    // 算用数字 → 漢数字
    // ------------------------------------------------------------

    /** 位取り記数法の漢数字へ変換する(例: 10305 → 一万三百五)。 */
    public static String toKanji(long number) {
        if (number < 0) {
            throw new IllegalArgumentException("負の数には対応していません: " + number);
        }
        if (number == 0) {
            return "零";
        }

        StringBuilder sb = new StringBuilder();
        // 4桁ごとのグループに分ける(下位から取り出し、先頭に積む)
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

    /** 1〜9999 を漢数字にする。千・百・十の「一」は省略する。 */
    private static String convertGroup(int n) {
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

    /** 数字を並べて書く漢数字へ変換する(例: 2024 → 二〇二四)。 */
    public static String toKanjiPositional(long number) {
        if (number < 0) {
            throw new IllegalArgumentException("負の数には対応していません: " + number);
        }
        StringBuilder sb = new StringBuilder();
        for (char c : Long.toString(number).toCharArray()) {
            sb.append(DIGITS[c - '0']);
        }
        return sb.toString();
    }

    // ------------------------------------------------------------
    // 漢数字 → 算用数字
    // ------------------------------------------------------------

    /**
     * 漢数字を long に変換する。
     * 「一万二千三百四十五」のような位取り表記も、
     * 「二〇二四」のような並べ書きも受け付ける。
     */
    public static long toArabic(String kanji) {
        if (kanji == null || kanji.isEmpty()) {
            throw new IllegalArgumentException("空の文字列は変換できません");
        }

        // 位(十百千万億…)を含まなければ、1文字ずつ数字として連結する
        if (kanji.chars().noneMatch(c -> SMALL_UNIT_MAP.containsKey((char) c)
                || BIG_UNIT_MAP.containsKey((char) c))) {
            return parsePositional(kanji);
        }

        long total = 0;    // 万以上の位まで確定した値
        long section = 0;  // 現在の4桁グループ内の値(千・百・十まで確定)
        long current = 0;  // 直前に読んだ数字(まだ位が付いていない)
        boolean hasCurrent = false;

        try {
            for (char c : kanji.toCharArray()) {
                if (DIGIT_MAP.containsKey(c)) {
                    current = Math.addExact(Math.multiplyExact(current, 10L), DIGIT_MAP.get(c));
                    hasCurrent = true;

                } else if (SMALL_UNIT_MAP.containsKey(c)) {
                    // 「十」「百」「千」は直前の数字が無ければ 1 とみなす
                    long coefficient = hasCurrent ? current : 1;
                    section = Math.addExact(section,
                            Math.multiplyExact(coefficient, SMALL_UNIT_MAP.get(c)));
                    current = 0;
                    hasCurrent = false;

                } else if (BIG_UNIT_MAP.containsKey(c)) {
                    section = Math.addExact(section, current);
                    if (section == 0) {
                        section = 1; // 「万」だけの場合は一万
                    }
                    total = Math.addExact(total,
                            Math.multiplyExact(section, BIG_UNIT_MAP.get(c)));
                    section = 0;
                    current = 0;
                    hasCurrent = false;

                } else {
                    throw new IllegalArgumentException("漢数字として解釈できない文字: '" + c + "'");
                }
            }
            return Math.addExact(total, Math.addExact(section, current));
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("値が大きすぎます: " + kanji, e);
        }
    }

    private static long parsePositional(String s) {
        long result = 0;
        try {
            for (char c : s.toCharArray()) {
                Integer d = DIGIT_MAP.get(c);
                if (d == null) {
                    throw new IllegalArgumentException("漢数字として解釈できない文字: '" + c + "'");
                }
                result = Math.addExact(Math.multiplyExact(result, 10L), d);
            }
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("値が大きすぎます: " + s, e);
        }
        return result;
    }
}
