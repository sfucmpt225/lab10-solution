import java.util.Arrays;
import java.util.Objects;
import java.util.Random;
import java.util.function.Supplier;

/*
 * Assignment: Insertion Sort and Merge Sort (ADS101): example tests
 *
 * Runs some checks on the methods in Sorting.java and prints PASS or FAIL for
 * each one. Compile and run it from the folder that holds both files:
 *
 *     javac Sorting.java Main.java
 *     java Main
 *
 * Main.java is NOT marked. The marker runs its own tests, on other arrays as
 * well, so passing every check here does not guarantee full marks. Add your
 * own checks: copy a check(...) line and change the call and the answer.
 *
 * a(5, 2, 4) is a short way to write the array new int[]{5, 2, 4}. To see an
 * array while you debug, print it:
 *
 *     System.out.println(Arrays.toString(arr));
 */
public class Main {

    public static void main(String[] args) {
        section("isSorted(int[])");
        check("isSorted([1, 2, 2, 5])", true, () -> Sorting.isSorted(a(1, 2, 2, 5)));
        check("isSorted([1, 3, 2])", false, () -> Sorting.isSorted(a(1, 3, 2)));
        check("isSorted([]) (the empty array)", true, () -> Sorting.isSorted(a()));
        check("isSorted([7]) (one element)", true, () -> Sorting.isSorted(a(7)));
        check("isSorted([5, 4, 3, 2, 1])", false, () -> Sorting.isSorted(a(5, 4, 3, 2, 1)));
        check("isSorted([1, 2, 3, 5, 4]) (out of order at the very end)", false, () -> Sorting.isSorted(a(1, 2, 3, 5, 4)));

        // The README's example: [5, 2, 4, 6, 1, 3], one pass at a time.
        section("insertionPass(int[], int)");
        check("insertionPass([5, 2, 4, 6, 1, 3], 1): the array afterwards", a(2, 5, 4, 6, 1, 3),
                () -> afterPass(a(5, 2, 4, 6, 1, 3), 1));
        check("insertionPass([5, 2, 4, 6, 1, 3], 1) returns", 1, () -> Sorting.insertionPass(a(5, 2, 4, 6, 1, 3), 1));
        check("insertionPass([2, 5, 4, 6, 1, 3], 2): the array afterwards", a(2, 4, 5, 6, 1, 3),
                () -> afterPass(a(2, 5, 4, 6, 1, 3), 2));
        check("insertionPass([2, 4, 5, 6, 1, 3], 3) returns (6 is already in its place)", 0,
                () -> Sorting.insertionPass(a(2, 4, 5, 6, 1, 3), 3));
        check("insertionPass([2, 4, 5, 6, 1, 3], 4): the array afterwards", a(1, 2, 4, 5, 6, 3),
                () -> afterPass(a(2, 4, 5, 6, 1, 3), 4));
        check("insertionPass([2, 4, 5, 6, 1, 3], 4) returns", 4, () -> Sorting.insertionPass(a(2, 4, 5, 6, 1, 3), 4));
        check("insertionPass([1, 2, 4, 5, 6, 3], 5): the array afterwards", a(1, 2, 3, 4, 5, 6),
                () -> afterPass(a(1, 2, 4, 5, 6, 3), 5));
        check("insertionPass([1, 2, 4, 5, 6, 3], 5) returns", 3, () -> Sorting.insertionPass(a(1, 2, 4, 5, 6, 3), 5));
        check("insertionPass([1, 3, 3, 5, 3, 0], 4) returns (only the 5 is greater than the key 3)", 1,
                () -> Sorting.insertionPass(a(1, 3, 3, 5, 3, 0), 4));
        checkThrows("insertionPass([5, 2, 4], 3) (i = a.length)", IllegalArgumentException.class,
                () -> Sorting.insertionPass(a(5, 2, 4), 3));
        checkThrows("insertionPass([5, 2, 4], 0) (i = 0)", IllegalArgumentException.class,
                () -> Sorting.insertionPass(a(5, 2, 4), 0));

        section("insertionSort(int[])");
        check("insertionSort([5, 2, 4, 6, 1, 3]): the array afterwards", a(1, 2, 3, 4, 5, 6),
                () -> afterSort(a(5, 2, 4, 6, 1, 3)));
        check("insertionSort([5, 2, 4, 6, 1, 3]) returns (1 + 1 + 0 + 4 + 3 shifts)", 9,
                () -> Sorting.insertionSort(a(5, 2, 4, 6, 1, 3)));
        check("insertionSort([3, 1, 3, 2]): the array afterwards", a(1, 2, 3, 3), () -> afterSort(a(3, 1, 3, 2)));
        check("insertionSort([3, 1, 3, 2]) returns (equal values are not shifted)", 3,
                () -> Sorting.insertionSort(a(3, 1, 3, 2)));
        check("insertionSort([]) returns", 0, () -> Sorting.insertionSort(a()));
        check("insertionSort([1, 2, 3, 4, 5]) returns (already sorted)", 0, () -> Sorting.insertionSort(a(1, 2, 3, 4, 5)));
        check("insertionSort([5, 4, 3, 2, 1]) returns (reverse order: 4 + 3 + 2 + 1)", 10,
                () -> Sorting.insertionSort(a(5, 4, 3, 2, 1)));
        checkFast("insertionSort of 100,000 values that are already sorted returns", 0, 0.5,
                () -> Sorting.insertionSort(ascending(100000)));

        section("merge(int[], int[])");
        check("merge([1, 4, 7, 9], [2, 3, 8, 10])", a(1, 2, 3, 4, 7, 8, 9, 10),
                () -> Sorting.merge(a(1, 4, 7, 9), a(2, 3, 8, 10)));
        check("merge([27, 38, 43], [3, 9, 10, 82])", a(3, 9, 10, 27, 38, 43, 82),
                () -> Sorting.merge(a(27, 38, 43), a(3, 9, 10, 82)));
        check("merge([10], [1, 2, 3, 4, 5, 11]) (different lengths)", a(1, 2, 3, 4, 5, 10, 11),
                () -> Sorting.merge(a(10), a(1, 2, 3, 4, 5, 11)));
        check("merge([], [1, 2, 3]) (left is empty)", a(1, 2, 3), () -> Sorting.merge(a(), a(1, 2, 3)));
        check("merge([4, 5], []) (right is empty)", a(4, 5), () -> Sorting.merge(a(4, 5), a()));
        check("merge([1, 3, 3, 5], [3, 3, 4]) (repeated values)", a(1, 3, 3, 3, 3, 4, 5),
                () -> Sorting.merge(a(1, 3, 3, 5), a(3, 3, 4)));
        check("merge([1, 4, 7, 9], [2, 3, 8, 10]): left and right afterwards (unchanged)", "[1, 4, 7, 9] and [2, 3, 8, 10]",
                () -> {
                    int[] left = a(1, 4, 7, 9);
                    int[] right = a(2, 3, 8, 10);
                    Sorting.merge(left, right);
                    return Arrays.toString(left) + " and " + Arrays.toString(right);
                });

        section("mergeSort(int[])");
        check("mergeSort([38, 27, 43, 3, 9, 82, 10])", a(3, 9, 10, 27, 38, 43, 82),
                () -> Sorting.mergeSort(a(38, 27, 43, 3, 9, 82, 10)));
        check("mergeSort([]) (the empty array)", a(), () -> Sorting.mergeSort(a()));
        check("mergeSort([42]) (one element)", a(42), () -> Sorting.mergeSort(a(42)));
        check("mergeSort([2, 1])", a(1, 2), () -> Sorting.mergeSort(a(2, 1)));
        check("mergeSort([5, 1, 4, 1, 5, 9, 2, 6]) (repeated values)", a(1, 1, 2, 4, 5, 5, 6, 9),
                () -> Sorting.mergeSort(a(5, 1, 4, 1, 5, 9, 2, 6)));
        check("mergeSort([38, 27, 43, 3, 9, 82, 10]): the array it was given, afterwards (unchanged)",
                a(38, 27, 43, 3, 9, 82, 10), () -> {
                    int[] arr = a(38, 27, 43, 3, 9, 82, 10);
                    Sorting.mergeSort(arr);
                    return arr;
                });
        checkFast("mergeSort of 200,000 random values gives them in ascending order", true, 1.0,
                () -> sortsCorrectly(randomValues(200000)));

        // Add your own checks here. For example:
        // check("mergeSort([3, 1, 2])", a(1, 2, 3), () -> Sorting.mergeSort(a(3, 1, 2)));

        System.out.println();
        System.out.println("Passed " + passed + " of " + total + " checks.");
        if (errors > 0) {
            System.out.println("Careful: " + errors + " check(s) threw an exception. When your work is marked,"
                    + " a method that throws an exception the README does not allow scores 0.");
        }
    }

    // -------------------------------------------------------------------------
    //  Small helpers used by the checks above.
    // -------------------------------------------------------------------------

    /** The array of the values given: a(5, 2, 4) is the same as new int[]{5, 2, 4}. */
    static int[] a(int... values) {
        return values;
    }

    /** Calls insertionPass(arr, i), then returns arr, so that a check can look at the array afterwards. */
    static int[] afterPass(int[] arr, int i) {
        Sorting.insertionPass(arr, i);
        return arr;
    }

    /** Calls insertionSort(arr), then returns arr. */
    static int[] afterSort(int[] arr) {
        Sorting.insertionSort(arr);
        return arr;
    }

    /** The array [0, 1, 2, ..., n - 1]. */
    static int[] ascending(int n) {
        int[] arr = new int[n];
        for (int i = 0; i < n; i++) {
            arr[i] = i;
        }
        return arr;
    }

    /** n random values (always the same ones). */
    static int[] randomValues(int n) {
        Random random = new Random(225);
        int[] arr = new int[n];
        for (int i = 0; i < n; i++) {
            arr[i] = random.nextInt();
        }
        return arr;
    }

    /**
     * True if mergeSort(arr) gives the values of arr in ascending order. (Main
     * may check the answer with Arrays.sort; Sorting.java may not use it.)
     */
    static boolean sortsCorrectly(int[] arr) {
        int[] expected = arr.clone();
        Arrays.sort(expected);
        return Arrays.equals(expected, Sorting.mergeSort(arr));
    }

    // -------------------------------------------------------------------------
    //  Helpers that run a check and print the result. You do not need to read
    //  them to use them.
    // -------------------------------------------------------------------------

    private static int passed = 0;
    private static int total = 0;
    private static int errors = 0;

    /** Prints a heading for the checks of one method. */
    static void section(String method) {
        System.out.println();
        System.out.println(method);
    }

    /** Runs code and checks that it returns expected. */
    static void check(String what, Object expected, Supplier<Object> code) {
        checkFast(what, expected, 0, code);
    }

    /** Like check, but it also fails if code takes more than maxSeconds (0: no limit). */
    static void checkFast(String what, Object expected, double maxSeconds, Supplier<Object> code) {
        total++;
        Object actual;
        long start = System.nanoTime();
        try {
            actual = code.get();
        } catch (RuntimeException | Error e) {
            reportException(what, e);
            return;
        }
        double seconds = (System.nanoTime() - start) / 1e9;
        if (!same(expected, actual)) {
            print("FAIL", what + ": expected " + show(expected) + ", got " + show(actual));
        } else if (maxSeconds > 0 && seconds > maxSeconds) {
            print("TOO SLOW", what + ": " + show(actual) + " (right), but it took " + String.format("%.1f", seconds)
                    + " seconds. A correct solution needs a few milliseconds: see the README.");
        } else {
            passed++;
            print("PASS", what + ": " + show(actual));
        }
    }

    /** Runs code and checks that it throws an exception of the given type. */
    static void checkThrows(String what, Class<? extends Throwable> expected, Supplier<Object> code) {
        total++;
        Object actual;
        try {
            actual = code.get();
        } catch (RuntimeException | Error e) {
            if (expected.isInstance(e)) {
                passed++;
                print("PASS", what + ": threw " + e.getClass().getSimpleName());
            } else {
                reportException(what, e);
            }
            return;
        }
        print("FAIL", what + ": expected " + expected.getSimpleName() + " to be thrown, but it returned " + show(actual));
    }

    /** Equal answers; two int arrays are equal if they hold the same values in the same order. */
    private static boolean same(Object expected, Object actual) {
        if (expected instanceof int[] && actual instanceof int[]) {
            return Arrays.equals((int[]) expected, (int[]) actual);
        }
        return Objects.equals(expected, actual);
    }

    private static String show(Object value) {
        if (value instanceof int[]) {
            return Arrays.toString((int[]) value);
        }
        return String.valueOf(value);
    }

    private static void reportException(String what, Throwable e) {
        String message = e.getMessage() == null ? "" : e.getMessage();
        if (e instanceof UnsupportedOperationException && message.endsWith("not implemented yet")) {
            print("NOT DONE", what + ": " + message);
            return;
        }
        errors++;
        String text = what + ": threw " + e.getClass().getSimpleName();
        for (StackTraceElement frame : e.getStackTrace()) {
            if (frame.getClassName().startsWith("Sorting")) {
                text += " at line " + frame.getLineNumber() + " of Sorting.java";
                break;
            }
        }
        if (e instanceof StackOverflowError) {
            text += " (infinite recursion? mergeSort must stop at arrays of 0 or 1 elements)";
        } else if (!message.isEmpty()) {
            text += ": " + message;
        }
        print("ERROR", text);
    }

    private static void print(String status, String text) {
        System.out.printf("  %-9s %s%n", status, text);
    }
}
