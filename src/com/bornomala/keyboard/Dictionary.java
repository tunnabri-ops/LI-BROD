package com.bornomala.keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bundled English + Bangla word lists, prefix suggestions, next-word
 * prediction from locally learned bigrams, and glide-typing matching.
 * Learning data lives only in the app's own SharedPreferences.
 */
public final class Dictionary {

    private Dictionary() { }

    public static final String[] EN = (
        "the of and a to in is you that it he was for on are as with his they i "
        + "at be this have from or one had by word but not what all were we when your can said "
        + "there use an each which she do how their if will up other about out many then them these so "
        + "some her would make like him into time has look two more write go see number no way could people "
        + "my than first water been call who oil its now find long down day did get come made may part "
        + "hello thanks thank please yes no ok good morning night today tomorrow yesterday "
        + "love happy birthday congratulations welcome sorry excuse help need want know think "
        + "really very much well back home work school college office market road house room "
        + "phone mobile computer internet money price free new big small fast slow "
        + "bangladesh dhaka bangla english language keyboard app android google facebook youtube "
        + "friend family mother father brother sister son daughter wife husband baby "
        + "food rice tea water fish meat chicken egg milk bread fruit mango banana "
        + "come going gone came see seen look looking watch watching listen speak talk say said tell "
        + "eat eating drink drinking sleep sleeping wake play playing read reading write writing "
        + "buy buying sell selling give giving take taking bring send sending receive call calling "
        + "meet meeting wait waiting start stop finish open close turn change keep let begin seem "
        + "show hear run move live believe hold happen stand lose pay sit learn lead understand "
        + "follow stop create speak allow add spend grow walk win teach offer remember consider "
        + "appear buy serve die send expect build stay fall cut reach kill remain "
        + "time year people way day man thing woman life child world school state family student "
        + "group country problem hand part place case week company system program question night "
        + "point government number night point home water room mother area money story fact month "
        + "lot right study book eye job word business issue side kind head house service friend "
        + "father power hour game line end member law car city community name team minute idea "
        + "body information back parent face others level office door health person art war history "
        + "party result change morning reason research girl boy moment air teacher force education "
        + "beautiful nice great best better bad worst important different same able early late "
        + "young old long short high low hard easy strong weak happy sad angry tired hungry "
        + "ready busy free sure true false right wrong possible available local national "
        + "monday tuesday wednesday thursday friday saturday sunday january february march april "
        + "may june july august september october november december "
        + "one two three four five six seven eight nine ten hundred thousand million "
        + "what when where who why how which whose whom "
        + "this that these those here there everywhere somewhere anywhere nowhere "
        + "always never often sometimes usually already still just even also only very too "
        + "again further then once twice together alone "
        + "cricket football game match team player goal win won lost play "
        + "video photo picture song music movie news weather rain sun hot cold "
        + "village town city district division country world river sea mountain "
        + "doctor hospital medicine patient sick fever pain "
        + "teacher student exam result class lesson book pen paper "
        + "shop market price taka dollar bank account payment order delivery "
        + "bus train car bike road bridge station airport ticket journey travel "
        + "inshallah alhamdulillah assalamualaikum eid ramadan mubarak "
        + "brother sister uncle aunt friend dear sir madam "
        + "because however therefore although meanwhile instead otherwise besides finally "
        + "actually basically literally seriously honestly probably certainly definitely maybe perhaps "
        + "something anything nothing everything someone anyone everyone nobody "
        + "myself yourself himself herself ourselves themselves "
        + "cannot could would should must shall might ought need dare used "
        + "getting going coming looking making taking seeing knowing thinking feeling "
        + "thanks welcome congratulations celebration anniversary wedding "
        + "download upload install update delete share copy paste search settings "
        + "message chat call video voice photo camera gallery file folder "
        + "password account login register profile notification comment like follow subscribe"
    ).split(" ");

    public static final String[] BN = (
        "আমি তুমি আপনি সে তারা আমরা তোমরা তিনি এটা ওটা সেটা এই সেই কোন কে কী কেন কোথায় কখন কেমন কত "
        + "আছে নেই ছিল হবে হয় হচ্ছে করি করো করুন করে করা করতে পারি পারো পারে চাই চাও চায় "
        + "ভালো খারাপ বড় ছোট নতুন পুরনো সুন্দর অনেক কম বেশি সব কিছু একজন মানুষ বন্ধু ভাই বোন "
        + "মা বাবা ছেলে মেয়ে স্ত্রী স্বামী পরিবার বাড়ি ঘর স্কুল কলেজ অফিস বাজার রাস্তা শহর গ্রাম "
        + "বাংলাদেশ ঢাকা বাংলা ইংরেজি ভাষা দেশ জেলা বিভাগ নদী সাগর পাহাড় "
        + "আজ কাল আগামীকাল গতকাল এখন তখন পরে আগে সকালে দুপুরে বিকালে রাতে সন্ধ্যায় "
        + "ধন্যবাদ শুভ সকাল রাত্রি জন্মদিন অভিনন্দন স্বাগতম মাফ দুঃখিত দয়া করে অনুগ্রহ "
        + "খাবার ভাত পানি চা মাছ মাংস মুরগি ডিম দুধ রুটি ফল আম কলা আপেল কমলা "
        + "যাওয়া আসা যাচ্ছি আসছি গিয়েছি এসেছি দেখা দেখছি শোনা বলা বলছি জানা জানি বোঝা বুঝি "
        + "খাওয়া খাচ্ছি পান ঘুম ঘুমাচ্ছি খেলা খেলছি পড়া পড়ছি লেখা লিখছি কাজ কাজ করছি "
        + "কেনা কিনছি বেচা দেওয়া দিচ্ছি নেওয়া নিচ্ছি আনা পাঠানো পাঠাচ্ছি পাওয়া পেয়েছি "
        + "ফোন মোবাইল কম্পিউটার ইন্টারনেট টাকা দাম ফ্রি নতুন অ্যাপ ভিডিও ছবি গান সিনেমা খবর "
        + "ক্রিকেট ফুটবল খেলা ম্যাচ দল জয় হার গোল খেলোয়াড় "
        + "ভালোবাসা ভালোবাসি পছন্দ অপছন্দ খুশি দুঃখ রাগ ক্লান্ত ক্ষুধা তৃষ্ণা অসুস্থ জ্বর ব্যথা "
        + "ডাক্তার হাসপাতাল ওষুধ রোগী শিক্ষক ছাত্র পরীক্ষা ফলাফল ক্লাস বই খাতা কলম "
        + "দোকান বাজার দাম টাকা ব্যাংক অ্যাকাউন্ট পেমেন্ট অর্ডার ডেলিভারি "
        + "বাস ট্রেন গাড়ি বাইক রাস্তা ব্রিজ স্টেশন বিমান টিকেট ভ্রমণ যাত্রা "
        + "ইনশাআল্লাহ আলহামদুলিল্লাহ আসসালামু আলাইকুম ঈদ রমজান মোবারক আল্লাহ "
        + "কিন্তু এবং অথবা যদি তাহলে কারণ জন্য সাথে থেকে পর্যন্ত মধ্যে উপর নিচে সামনে পেছনে "
        + "হ্যাঁ না ঠিক আছে আচ্ছা ওকে অবশ্যই হয়তো সম্ভবত নিশ্চয়ই আসলে সত্যি মিথ্যা "
        + "এক দুই তিন চার পাঁচ ছয় সাত আট নয় দশ শত হাজার লাখ কোটি "
        + "শনিবার রবিবার সোমবার মঙ্গলবার বুধবার বৃহস্পতিবার শুক্রবার "
        + "জানুয়ারি ফেব্রুয়ারি মার্চ এপ্রিল মে জুন জুলাই আগস্ট সেপ্টেম্বর অক্টোবর নভেম্বর ডিসেম্বর "
        + "আমার তোমার আপনার তার তাদের আমাদের নিজের অন্যের কারো সবার "
        + "করতে হবে যেতে হবে আসতে হবে দেখতে হবে বলতে হবে জানতে হবে বুঝতে হবে "
        + "কেমন আছো আছেন আছিস কেমন আছেন ভালো আছি ভালো আছেন কোথায় যাচ্ছো কোথায় যাচ্ছেন "
        + "কী করছো কী করছেন কী খবর খবর কী নাম কী বয়স কত থাকো কোথায় থাকেন "
        + "সময় বছর দিন মাস সপ্তাহ ঘণ্টা মিনিট সেকেন্ড সকাল দুপুর বিকাল সন্ধ্যা রাত "
        + "জীবন মৃত্যু জন্ম বিয়ে অনুষ্ঠান উৎসব ছুটি বন্ধ খোলা শুরু শেষ প্রথম শেষের "
        + "সরকার পুলিশ আইন আদালত নির্বাচন ভোট মন্ত্রী প্রধানমন্ত্রী রাষ্ট্রপতি "
        + "ব্যবসা চাকরি বেতন অফিস কর্মচারী মালিক শ্রমিক কৃষক জমি ফসল ধান "
        + "আকাশ বাতাস বৃষ্টি রোদ মেঘ ঝড় বন্যা গরম ঠান্ডা শীত গ্রীষ্ম বসন্ত "
        + "চোখ কান নাক মুখ হাত পা মাথা শরীর মন হৃদয় রক্ত "
        + "লাল নীল সবুজ হলুদ সাদা কালো গোলাপি বেগুনি কমলা রঙ "
        + "ডাউনলোড আপলোড ইনস্টল আপডেট ডিলিট শেয়ার কপি সার্চ সেটিংস "
        + "মেসেজ চ্যাট কল ভয়েস ক্যামেরা গ্যালারি ফাইল ফোল্ডার পাসওয়ার্ড লগইন "
        + "অপেক্ষা করো আসছি যাচ্ছি পৌঁছেছি রওনা দিয়েছি বাসায় অফিসে বাজারে "
        + "সাবধানে ধীরে তাড়াতাড়ি আস্তে জোরে চুপ করে মন দিয়ে ভালো করে"
    ).split(" ");

    /** Words the user has typed before, with counts. Loaded by the service. */
    public static final Map<String, Integer> learnedEn = new HashMap<String, Integer>();
    public static final Map<String, Integer> learnedBn = new HashMap<String, Integer>();
    /** prev word -> (next word -> count), for next-word prediction. */
    public static final Map<String, Map<String, Integer>> bigrams =
            new HashMap<String, Map<String, Integer>>();

    public static void learn(String word, boolean bangla, String prevWord) {
        if (word == null || word.length() < 2) return;
        Map<String, Integer> m = bangla ? learnedBn : learnedEn;
        Integer c = m.get(word);
        m.put(word, c == null ? 1 : c + 1);
        if (prevWord != null && prevWord.length() >= 2) {
            Map<String, Integer> next = bigrams.get(prevWord);
            if (next == null) {
                next = new HashMap<String, Integer>();
                bigrams.put(prevWord, next);
            }
            Integer nc = next.get(word);
            next.put(word, nc == null ? 1 : nc + 1);
        }
    }

    private static void addScored(List<String> out, Map<String, Integer> score,
                                  String word, int s) {
        Integer old = score.get(word);
        if (old == null) {
            score.put(word, s);
            out.add(word);
        } else if (s > old) {
            score.put(word, s);
        }
    }

    /** Up to {@code max} suggestions for a typed prefix. */
    public static List<String> suggest(String prefix, boolean bangla, int max) {
        List<String> out = new ArrayList<String>();
        if (prefix == null || prefix.length() == 0) return out;
        final Map<String, Integer> score = new HashMap<String, Integer>();
        String p = bangla ? prefix : prefix.toLowerCase();

        Map<String, Integer> learned = bangla ? learnedBn : learnedEn;
        for (Map.Entry<String, Integer> e : learned.entrySet()) {
            String w = e.getKey();
            String wl = bangla ? w : w.toLowerCase();
            if (wl.startsWith(p) && !wl.equals(p)) {
                addScored(out, score, w, 1000 + e.getValue() * 10 - w.length());
            }
        }
        String[] dict = bangla ? BN : EN;
        for (int i = 0; i < dict.length; i++) {
            String w = dict[i];
            if (w.startsWith(p) && !w.equals(p)) {
                // Earlier in the list = more common = higher score.
                addScored(out, score, w, 500 - i / 4 - w.length());
            }
        }
        Collections.sort(out, new Comparator<String>() {
            public int compare(String a, String b) {
                return score.get(b) - score.get(a);
            }
        });
        if (out.size() > max) return new ArrayList<String>(out.subList(0, max));
        return out;
    }

    /** Next-word predictions after {@code prevWord} (learned bigrams first). */
    public static List<String> predictNext(String prevWord, boolean bangla, int max) {
        List<String> out = new ArrayList<String>();
        if (prevWord != null) {
            Map<String, Integer> next = bigrams.get(prevWord);
            if (next != null) {
                final Map<String, Integer> n = next;
                List<String> words = new ArrayList<String>(next.keySet());
                Collections.sort(words, new Comparator<String>() {
                    public int compare(String a, String b) {
                        return n.get(b) - n.get(a);
                    }
                });
                out.addAll(words);
            }
        }
        if (out.size() < max) {
            String[] starters = bangla
                    ? new String[]{"আমি", "তুমি", "আপনি", "ভালো", "কেমন", "আছে", "করে", "হবে"}
                    : new String[]{"I", "the", "you", "thanks", "please", "good", "how", "what"};
            for (String s : starters) {
                if (out.size() >= max) break;
                if (!out.contains(s)) out.add(s);
            }
        }
        if (out.size() > max) return new ArrayList<String>(out.subList(0, max));
        return out;
    }

    /** Strip Bangla vowel signs/hasant so a glide path over consonant keys
     *  can match a full word: বাংলা -> বংল skeleton keeps ং. */
    private static String skeleton(String word, boolean bangla) {
        if (!bangla) return word.toLowerCase();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            // kar signs া ি ী ু ূ ৃ ে ৈ ো ৌ and hasant ্ are dropped;
            // ং ঃ ঁ are kept because they have their own keys.
            if ((c >= '\u09BE' && c <= '\u09CC') || c == '\u09CD' || c == '\u09BC') {
                continue;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static boolean isSubsequence(String needle, String hay) {
        int j = 0;
        for (int i = 0; i < hay.length() && j < needle.length(); i++) {
            if (hay.charAt(i) == needle.charAt(j)) j++;
        }
        return j == needle.length();
    }

    /**
     * Glide typing match: {@code path} is the sequence of key labels the
     * finger passed over. A word matches when it starts and ends with the
     * path's first/last key and its letters appear in order along the path.
     * Returns up to {@code max} candidates, best first.
     */
    public static List<String> glideMatch(String path, boolean bangla, int max) {
        List<String> out = new ArrayList<String>();
        if (path == null || path.length() < 2) return out;
        String p = bangla ? path : path.toLowerCase();
        char first = p.charAt(0);
        char last = p.charAt(p.length() - 1);
        final Map<String, Integer> score = new HashMap<String, Integer>();

        Map<String, Integer> learned = bangla ? learnedBn : learnedEn;
        for (Map.Entry<String, Integer> e : learned.entrySet()) {
            scoreGlide(out, score, e.getKey(), p, first, last, bangla,
                    1000 + e.getValue() * 10);
        }
        String[] dict = bangla ? BN : EN;
        for (int i = 0; i < dict.length; i++) {
            scoreGlide(out, score, dict[i], p, first, last, bangla, 500 - i / 4);
        }
        Collections.sort(out, new Comparator<String>() {
            public int compare(String a, String b) {
                return score.get(b) - score.get(a);
            }
        });
        if (out.size() > max) return new ArrayList<String>(out.subList(0, max));
        return out;
    }

    private static void scoreGlide(List<String> out, Map<String, Integer> score,
                                   String word, String path, char first, char last,
                                   boolean bangla, int base) {
        String sk = skeleton(word, bangla);
        if (sk.length() < 2) return;
        if (sk.charAt(0) != first) return;
        if (sk.charAt(sk.length() - 1) != last) return;
        if (!isSubsequence(sk, path)) return;
        // Prefer words whose length is close to the path length, and
        // penalise very short words on long paths.
        int s = base - Math.abs(path.length() - sk.length() * 2) * 3 - word.length();
        addScored(out, score, word, s);
    }
}
