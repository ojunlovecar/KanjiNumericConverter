/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.kanjinumericconverter;

import static com.mycompany.kanjinumericconverter.KanjiNumeralConverter.*;

/**
 *
 * @author okjun
 */
public class KanjiNumericConverterMain {

    public static void main(String[] args) 
    {
       System.out.println("=== 適切な入力(向きを自動判定して変換) ===");
        String[] valid = {"12345", "１２３", "0", "一万二千三百四十五", "二〇二四",
                "千", "万", "壱千弐百参拾四", "九百二十二京三千三百七十二兆三百六十八億五千四百七十七万五千八百七"};
        for (String s : valid) {
            System.out.printf("%s → %s%n", s, convert(s));
        }

        System.out.println();
        System.out.println("=== 不適切な入力の判定 ===");
        String[] invalid = {
                "abc", "12a3", "一二a三", "一万2千", "1二3", "三十 五", "",
                "二千千", "十十", "百千", "一万二億", "二億万", "一二十", "一〇万", "〇一",
                "007", "-5", "九千京", "99999999999999999999"};
        for (String s : invalid) {
            boolean arabicSide = s.codePoints().anyMatch(cp -> isArabicDigit(cp));
            ValidationResult r = arabicSide ? validateArabic(s) : validateKanji(s);
            System.out.printf("\"%s\" → %s%n", s, r);
        }

        System.out.println();
        System.out.println("=== 例外の確認 ===");
        try {
            toArabic("一万2千");
        } catch (IllegalArgumentException e) {
            System.out.println("IllegalArgumentException: " + e.getMessage());
        }

        System.out.println();
        System.out.println("=== 往復変換の検証 ===");
        long[] samples = {0, 7, 10, 11, 20, 100, 105, 1000, 1234, 10000, 10305,
                100000000L, 1_2003_4567_8L, 1_0000_0000_0000L, 2024L, Long.MAX_VALUE};
        boolean ok = true;
        for (long n : samples) {
            if (toArabic(toKanji(n)) != n || toArabic(toKanjiPositional(n)) != n
                    || toArabic(toKanji(Long.toString(n))) != n) {
                System.out.println("NG: " + n);
                ok = false;
            }
        }
        System.out.println(ok ? "すべて一致しました" : "不一致があります");
    }
}
