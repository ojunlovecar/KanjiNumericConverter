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
       long[] samples = {0, 7, 10, 11, 20, 100, 105, 1000, 1234, 10000, 10305,
                100000000L, 120_034_5678L, 1_0000_0000_0000L, 2024L, Long.MAX_VALUE};

        System.out.println("=== 算用数字 → 漢数字 ===");
        for (long n : samples) 
        {
            System.out.printf("%,d → %s  /  %s%n", n, toKanji(n), toKanjiPositional(n));
        }
        
        System.out.println();
        System.out.println("=== 漢数字 → 算用数字 ===");
        String[] kanjiSamples = {"零", "七", "十", "二十三", "千二百三十四", "一万",
                "万", "一億二千三百四十五万六千七百八十九", "二〇二四", "壱千弐百参拾四"};
        for (String k : kanjiSamples) {
            System.out.printf("%s → %,d%n", k, toArabic(k));
        }

        System.out.println();
        System.out.println("=== 往復変換の検証 ===");
        boolean ok = true;
        for (long n : samples) {
            if (toArabic(toKanji(n)) != n || toArabic(toKanjiPositional(n)) != n) {
                System.out.println("NG: " + n);
                ok = false;
            }
        }
        System.out.println(ok ? "すべて一致しました" : "不一致があります");
    }
}
