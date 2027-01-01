import com.bornomala.keyboard.BanglaNumber;

public class BanglaNumberTest {
    static int fail = 0;

    static void check(String name, Object got, Object expected) {
        boolean ok = String.valueOf(got).equals(String.valueOf(expected));
        if (!ok) fail++;
        System.out.println((ok ? "PASS" : "FAIL") + "  " + name + " -> " + got
                + (ok ? "" : "   (expected " + expected + ")"));
    }

    public static void main(String[] args) {
        check("toLatinDigits", BanglaNumber.toLatinDigits("১২৩৪৫"), "12345");
        check("toLatinDigits mixed", BanglaNumber.toLatinDigits("a১b২"), "a1b2");
        check("toLatinDigits null", BanglaNumber.toLatinDigits(null), "");
        check("group small", BanglaNumber.groupLakh("999"), "999");
        check("group thousand", BanglaNumber.groupLakh("1000"), "1,000");
        check("group lakh", BanglaNumber.groupLakh("100000"), "1,00,000");
        check("group crore", BanglaNumber.groupLakh("12345678"), "1,23,45,678");
        check("group negative", BanglaNumber.groupLakh("-1234567"), "-12,34,567");
        check("group bangla input", BanglaNumber.groupLakh("১০০০০০"), "1,00,000");
        check("group non-number unchanged", BanglaNumber.groupLakh("12.5"), "12.5");
        check("groupLakhBangla", BanglaNumber.groupLakhBangla("1234567"),
                "১২,৩৪,৫৬৭");

        System.out.println(fail == 0 ? "ALL PASS" : fail + " FAILURES");
        if (fail > 0) System.exit(1);
    }
}
