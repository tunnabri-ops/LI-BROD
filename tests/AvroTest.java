import com.bornomala.keyboard.Avro;

public class AvroTest {
    static int fail = 0;
    static void check(String in, String expected) {
        String got = Avro.transliterate(in);
        boolean ok = got.equals(expected);
        if (!ok) fail++;
        System.out.println((ok ? "PASS" : "FAIL") + "  " + in + " -> " + got
                + (ok ? "" : "   (expected " + expected + ")"));
    }
    public static void main(String[] args) {
        check("ami", "আমি");
        check("bangla", "বাংলা");
        check("kemon", "কেমন");
        check("bhalO", "ভালো");
        check("tOmake", "তোমাকে");
        check("dhonybad", "ধন্যবাদ");
        check("bangladesh", "বাংলাদেশ");
        check("skul", "স্কুল");
        check("bysto", "ব্যস্ত"); check("byakoroN", "ব্যাকরণ");
        check("prothom", "প্রথম");
        check("boi", "বৈ");
        check("ou", "ঔ");
        check("kri", "ক্রি");
        check("krri", "কৃ");
        check("pori", "পরি");
        check("Taka", "টাকা");
        check("Daka", "ডাকা");
        check("cha", "চা");
        check("Chai", "ছাই");
        check("jol", "জল");
        check("shanti", "শান্তি");
        check("2026", "২০২৬");
        check("ekhon", "এখন");
        check("amar", "আমার");
        check("nam", "নাম");
        check("khub", "খুব");
        check("bhai", "ভাই");
        check("meye", "মেয়ে");
        check("chele", "চেলে");
        System.out.println(fail == 0 ? "ALL PASS" : fail + " FAILURES");
        if (fail > 0) System.exit(1);
    }
}
