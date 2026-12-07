import com.bornomala.keyboard.Calculator;
import com.bornomala.keyboard.Dictionary;
import com.bornomala.keyboard.FancyText;
import com.bornomala.keyboard.Handwriting;
import com.bornomala.keyboard.Tools;
import com.bornomala.keyboard.WritingFix;

import java.util.Calendar;
import java.util.List;

public class EngineTest {
    static int fail = 0;

    static void check(String name, Object got, Object expected) {
        boolean ok = String.valueOf(got).equals(String.valueOf(expected));
        if (!ok) fail++;
        System.out.println((ok ? "PASS" : "FAIL") + "  " + name + " -> " + got
                + (ok ? "" : "   (expected " + expected + ")"));
    }

    static void checkTrue(String name, boolean ok, Object detail) {
        if (!ok) fail++;
        System.out.println((ok ? "PASS" : "FAIL") + "  " + name + " -> " + detail);
    }

    public static void main(String[] args) throws Exception {
        // Calculator
        check("calc 2+3*4", Calculator.format(Calculator.evaluate("2+3*4")), "14");
        check("calc (2+3)*4", Calculator.format(Calculator.evaluate("(2+3)*4")), "20");
        check("calc 10/4", Calculator.format(Calculator.evaluate("10/4")), "2.5");
        check("calc 2^10", Calculator.format(Calculator.evaluate("2^10")), "1024");
        check("calc bangla digits", Calculator.format(Calculator.evaluate("৫+৫")), "10");
        check("calc percent", Calculator.format(Calculator.evaluate("50%6")), "2");
        try {
            Calculator.evaluate("1/0");
            checkTrue("calc div0 throws", false, "no exception");
        } catch (Calculator.CalcException e) {
            checkTrue("calc div0 throws", true, e.getMessage());
        }

        // Writing fix
        check("fix english", WritingFix.fix("teh quick brown fox"),
                "The quick brown fox.");
        check("fix spacing", WritingFix.fix("hello ,how are you ?"),
                "Hello, how are you?");
        check("fix repeat", WritingFix.fix("the the cat"), "The cat.");
        check("fix dont", WritingFix.fix("i dont know"), "I don't know.");
        check("fix bangla", WritingFix.fix("আমি তুমাকে ভাল আছি বললাম"),
                "আমি তোমাকে ভালো আছি বললাম।");
        String shorter = WritingFix.shorter(
                "I just really want to go in order to see it");
        checkTrue("shorter removes fillers",
                !shorter.contains("just") && !shorter.contains("really")
                        && !shorter.contains("in order to"), shorter);
        String longer = WritingFix.longer("pls send the info asap");
        checkTrue("longer expands", longer.toLowerCase().contains("please")
                && longer.contains("information")
                && longer.contains("as soon as possible"), longer);

        // Suggestions
        List<String> en = Dictionary.suggest("hel", false, 3);
        checkTrue("suggest hel", en.contains("hello") || en.contains("help"), en);
        List<String> bn = Dictionary.suggest("ভালো", true, 3);
        checkTrue("suggest bangla", !bn.isEmpty(), bn);
        Dictionary.learn("bornomala", false, null);
        List<String> learned = Dictionary.suggest("borno", false, 3);
        checkTrue("learned word suggested", learned.contains("bornomala"), learned);

        // Glide: swipe h-e-l-l-o passing over neighbours
        List<String> glide = Dictionary.glideMatch("hjelklo", false, 3);
        checkTrue("glide hello", glide.contains("hello"), glide);
        List<String> glide2 = Dictionary.glideMatch("thanke", false, 3);
        checkTrue("glide thank-ish path", !glide2.isEmpty(), glide2);
        List<String> glideBn = Dictionary.glideMatch("বংল", true, 3);
        System.out.println("INFO  glide bangla বংল -> " + glideBn);

        // Fancy text
        check("fancy bold", FancyText.apply("Ab1", 0), "𝐀𝐛𝟏");
        check("fancy circled", FancyText.apply("Ab", 7), "Ⓐⓑ");
        check("fancy bangla passthrough", FancyText.apply("বাংলা", 0), "বাংলা");

        // Tools: Bangla date 7 Dec 2026 = 22 Ogrohayon 1433
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.DECEMBER, 7);
        check("bengali date", Tools.bengaliDate(cal), "২২ অগ্রহায়ণ ১৪৩৩ বঙ্গাব্দ");
        cal.set(2026, Calendar.APRIL, 14);
        check("pohela boishakh", Tools.bengaliDate(cal), "১ বৈশাখ ১৪৩৩ বঙ্গাব্দ");
        cal.set(2027, Calendar.JANUARY, 10);
        check("january date", Tools.bengaliDate(cal), "২৬ পৌষ ১৪৩৩ বঙ্গাব্দ");
        cal.set(2026, Calendar.DECEMBER, 7);
        check("gregorian bn", Tools.gregorianDateBn(cal),
                "সোমবার, ৭ ডিসেম্বর ২০২৬");
        check("case title", Tools.title("hello world"), "Hello World");
        check("case sentence", Tools.sentence("HELLO. HOW ARE YOU?"),
                "Hello. How are you?");
        String pw = Tools.generatePassword(16, true);
        checkTrue("password length/classes", pw.length() == 16
                && pw.matches(".*[a-z].*") && pw.matches(".*[A-Z].*")
                && pw.matches(".*[0-9].*"), pw);

        // Handwriting: draw a rough "v" and "o" and "7"
        double[][] v = {{20, 30}, {35, 60}, {48, 85}, {62, 58}, {75, 30}};
        List<String> hv = Handwriting.recognize(v, 3);
        checkTrue("handwriting v in top3", hv.contains("v"), hv);
        double[][] o = {{50, 25}, {72, 35}, {75, 60}, {58, 80},
                {38, 80}, {24, 62}, {26, 38}, {50, 25}};
        List<String> ho = Handwriting.recognize(o, 3);
        checkTrue("handwriting o/0 in top3",
                ho.contains("o") || ho.contains("0"), ho);
        double[][] seven = {{25, 15}, {45, 15}, {65, 15}, {75, 15}, {65, 40}, {56, 64}, {48, 88}};
        List<String> h7 = Handwriting.recognize(seven, 3);
        checkTrue("handwriting 7 in top3", h7.contains("7"), h7);

        System.out.println(fail == 0 ? "ALL PASS" : fail + " FAILURES");
        if (fail > 0) System.exit(1);
    }
}
