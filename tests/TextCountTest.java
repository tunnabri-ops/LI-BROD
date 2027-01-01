import com.bornomala.keyboard.TextCount;

public class TextCountTest {
    static int fail = 0;

    static void check(String name, Object got, Object expected) {
        boolean ok = String.valueOf(got).equals(String.valueOf(expected));
        if (!ok) fail++;
        System.out.println((ok ? "PASS" : "FAIL") + "  " + name + " -> " + got
                + (ok ? "" : "   (expected " + expected + ")"));
    }

    public static void main(String[] args) {
        check("characters", TextCount.characters("hello"), 5);
        check("characters bangla", TextCount.characters("বাংলা"), 5);
        check("characters null", TextCount.characters(null), 0);
        check("charactersNoSpaces", TextCount.charactersNoSpaces("a b\tc"), 3);
        check("words", TextCount.words("the quick brown fox"), 4);
        check("words extra spaces", TextCount.words("  a   b\n c "), 3);
        check("words empty", TextCount.words("   "), 0);
        check("words bangla", TextCount.words("আমি বাংলায় গান গাই"), 4);
        check("sentences", TextCount.sentences("One. Two! Three?"), 3);
        check("sentences danda", TextCount.sentences("আমি যাই। তুমি এসো।"), 2);
        check("sentences no terminator", TextCount.sentences("hello"), 1);
        check("sentences empty", TextCount.sentences(""), 0);
        check("sentences repeated marks", TextCount.sentences("Wait... really?!"), 2);
        check("readingSeconds 200 words", TextCount.readingSeconds(
                repeat("word ", 200)), 60);
        check("readingSeconds empty", TextCount.readingSeconds(""), 0);
        check("readingSeconds minimum", TextCount.readingSeconds("hi"), 1);

        System.out.println(fail == 0 ? "ALL PASS" : fail + " FAILURES");
        if (fail > 0) System.exit(1);
    }

    private static String repeat(String s, int times) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < times; i++) sb.append(s);
        return sb.toString();
    }
}
