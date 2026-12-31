import com.ccparking.FeeCalculator;

public class FeeTest {
    static void check(int expected, long ticks, int free, int cents, int max) {
        int got = FeeCalculator.fee(ticks, free, cents, max);
        if (got != expected) throw new AssertionError("ticks=" + ticks + " expected " + expected + " got " + got);
    }

    static void price(int expected, String text) {
        int got = FeeCalculator.parsePrice(text, -1);
        if (got != expected) throw new AssertionError(text + " expected " + expected + " got " + got);
    }

    public static void main(String[] args) {
        long min = 1200;
        check(1, 0, 0, 20, 16);
        check(1, 5 * min, 0, 20, 16);
        check(2, 5 * min + 1, 0, 20, 16);
        check(3, 3 * min, 0, 100, 16);
        check(16, 1000 * min, 0, 20, 16);
        check(0, 2 * min, 2, 100, 16);
        check(3, 2 * min + 1, 2, 100, 16);
        check(0, 50 * min, 0, 0, 16);
        check(64, 1000 * min, 0, 6400, 500);
        check(1, -50, 0, 20, 16);
        price(25, "0.25");
        price(100, "1");
        price(50, ".5");
        price(-1, "");
        price(-1, ".");
        price(6400, "99");
        if (!FeeCalculator.formatPrice(20).equals("0.2") || !FeeCalculator.formatPrice(0).equals("0")
                || !FeeCalculator.formatPrice(1000).equals("10")) throw new AssertionError("format");
        System.out.println("fee tests passed");
    }
}
