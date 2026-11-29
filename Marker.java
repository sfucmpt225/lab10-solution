/*
 * Marker: the automatic marker for "Assignment: Insertion Sort and Merge Sort" (ADS101).
 *
 * 40 test cases x 1 mark = 40 marks: isSorted 5, insertionPass 8,
 * insertionSort 9, merge 9 and mergeSort 9. Only results are marked: there are
 * no marks for style or comments. The test cases are in the TEST CASES section
 * below and match the Marking table in the students' README.md.
 *
 * Needs a JDK (not just a JRE), version 11 or newer. Use the newest JDK you
 * have (17 or 21), so that a student who used newer Java syntax still compiles.
 *
 *     javac Marker.java
 *     java Marker student1-submission.zip     mark one submission and print its report
 *     java Marker submissions/                mark every .zip file in a folder
 *     java Marker a.zip b.zip c.zip           mark several submissions
 *
 * With more than one submission, the marker prints one line per submission and
 * writes marking-results/grades.csv plus one report per submission in
 * marking-results/reports/ (ready to send back to students).
 *
 * A submission can also be a .java file or an unzipped folder, which is handy
 * for checking the marker itself:   java Marker solution/Sorting.java
 *
 * What the marker does on its own:
 *   - Finds Sorting.java anywhere in the zip (a subfolder is fine, and the
 *     "__MACOSX" copies made by macOS are skipped). Only that file is compiled
 *     and marked.
 *   - A submission that does not compile scores 0; the report lists the errors.
 *   - Every check gives the student's method new copies of its arrays, and
 *     works out the right answer with the marker's own reference code (class
 *     Ref, near the end of this file), so one check cannot spoil another.
 *   - insertionPass and insertionSort are marked on the whole array afterwards
 *     and on the number of shifts they return, in separate test cases, so a
 *     wrong count does not cost the marks for sorting (or the other way round).
 *     merge and mergeSort are marked on the array they return; their test
 *     case 7 also checks that the arrays they were given did not change.
 *     isSorted must never change its array.
 *   - A test case earns its mark only if every check in it is right.
 *   - If a method throws an exception that the README does not allow (anything
 *     but an IllegalArgumentException from insertionPass when i is not from 1
 *     to a.length - 1), or calls System.exit, in any of its test cases, it
 *     scores 0 for all of them. An exception that another of the five methods
 *     throws while the tested method is calling it (insertionPass inside
 *     insertionSort, or merge inside mergeSort, for example) does not count
 *     against the tested method: that test case scores 0, and the other method
 *     is marked by its own test cases.
 *   - A test case that runs for more than TIME_LIMIT_MS (5 seconds) scores 0.
 *     The last test case of insertionSort, merge and mergeSort uses arrays of
 *     300,000 elements or more: a correct solution needs well under a second,
 *     but an O(n^2) one (an insertion sort whose passes do not stop early, or
 *     a "merge sort" that is really insertion sort) runs out of time.
 *   - The tests run in a separate JVM, so neither System.exit nor an infinite
 *     loop in a submission can stop the marker.
 *   - A package line is ignored, and anything the student's code prints is hidden.
 *   - Rule 3 forbids the Java library's sorting (Arrays.sort, Collections.sort,
 *     List.sort, sorted(), TreeSet, PriorityQueue, ...). The marker does not
 *     take marks off for it (it marks results only), but it notes any use in
 *     the report and in grades.csv, so that you can check by hand.
 */

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.JavacTask;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

public class Marker {

    // ======================================================================
    //  Settings
    // ======================================================================

    /** The class that students submit, and the file it must be in. */
    static final String CLASS_NAME = "Sorting";
    static final String FILE_NAME = CLASS_NAME + ".java";

    /** Each test case must finish within this many milliseconds. */
    static final long TIME_LIMIT_MS = 5000;

    /** Where the results go when several submissions are marked at once. */
    static final Path RESULTS_DIR = Paths.get("marking-results");

    // ======================================================================
    //  The five methods that students write
    // ======================================================================

    enum Spec {
        IS_SORTED("isSorted", "isSorted(int[])", "public static boolean isSorted(int[] a)",
                boolean.class, int[].class),
        INSERTION_PASS("insertionPass", "insertionPass(int[], int)", "public static int insertionPass(int[] a, int i)",
                int.class, int[].class, int.class),
        INSERTION_SORT("insertionSort", "insertionSort(int[])", "public static int insertionSort(int[] a)",
                int.class, int[].class),
        MERGE("merge", "merge(int[], int[])", "public static int[] merge(int[] left, int[] right)",
                int[].class, int[].class, int[].class),
        MERGE_SORT("mergeSort", "mergeSort(int[])", "public static int[] mergeSort(int[] a)",
                int[].class, int[].class);

        final String javaName;     // the method's name in Sorting.java, and its column in grades.csv
        final String title;        // the name used in the report
        final String header;       // the method header, as written in the README
        final Class<?> returns;
        final Class<?>[] params;

        Spec(String javaName, String title, String header, Class<?> returns, Class<?>... params) {
            this.javaName = javaName;
            this.title = title;
            this.header = header;
            this.returns = returns;
            this.params = params;
        }
    }

    // ======================================================================
    //  TEST CASES: 40 of them, 1 mark each, in the order of the README's
    //  Marking table (if you change a description here, change it there too).
    //  A test case earns its mark only if EVERY check in it is right.
    //
    //  a(5, 2, 4) is the array {5, 2, 4}, and range(1, 8) is {1, 2, ..., 8}
    //  (range(8, 1) counts down). The expected answers are not written here:
    //  the marker works them out with its own reference code (class Ref, near
    //  the end of this file), which follows the README. Random arrays come
    //  from fixed seeds, so every run, for every student, uses the same ones.
    // ======================================================================

    static final int MIN = Integer.MIN_VALUE;
    static final int MAX = Integer.MAX_VALUE;

    /** The README's example: the array before each of passes 1 to 5, and the number of the pass. */
    static final Object[] README_PASSES = {
            a(5, 2, 4, 6, 1, 3), 1,
            a(2, 5, 4, 6, 1, 3), 2,
            a(2, 4, 5, 6, 1, 3), 3,
            a(2, 4, 5, 6, 1, 3), 4,
            a(1, 2, 4, 5, 6, 3), 5,
    };

    /** Other passes: keys that move to the front, part of the way, or not at all (0 to 6 shifts). */
    static final Object[] OTHER_PASSES = {
            a(3, 8, 9, 1), 3,
            a(10, 20, 30, 40, 50, -7, 99), 5,
            a(1, 4, 6, 9, 5, 0), 4,
            a(2, 1), 1,
            a(1, 4, 6, 9, 12, 0), 4,
            a(4, 5, 6, 7, 8, 9, 3), 6,
    };

    /** The README's example and three more small arrays with different values. */
    static final int[][] SMALL_ARRAYS = {
            a(5, 2, 4, 6, 1, 3),
            a(3, 1, 2),
            a(9, 7, 5, 11, 12, 2, 14, 3, 10, 6),
            a(31, 41, 59, 26, 53, 58, 97, 93),
    };

    /** Sorted arrays and arrays in reverse order (insertion sort's best and worst cases). */
    static final int[][] SORTED_AND_REVERSED = {
            range(1, 8), range(8, 1), a(10, 20, 30), a(30, 20, 10), range(1, 50), range(50, 1),
    };

    static final List<TestCase> TESTS = buildTests();
    static final int TOTAL_MARKS = TESTS.size();

    static List<TestCase> buildTests() {
        List<TestCase> t = new ArrayList<>();

        add(t, Spec.IS_SORTED, "arrays of 0, 1 and 2 elements",
                isSorted(a(), a(7), a(1, 2), a(2, 1), a(3, 3), a(-4, -9)));
        add(t, Spec.IS_SORTED, "longer arrays: sorted ones (some with repeated values) and ones in reverse order",
                isSorted(a(1, 2, 3, 4, 5), a(1, 2, 2, 2, 3), a(4, 4, 4, 4), a(-10, -3, 0, 0, 8, 100), a(5, 4, 3, 2, 1), a(3, 3, 2, 2)));
        add(t, Spec.IS_SORTED, "one pair of neighbours out of order: at the start, in the middle or at the end",
                isSorted(a(2, 1, 3, 4, 5, 6), a(1, 2, 4, 3, 5, 6), a(1, 2, 3, 4, 6, 5), a(1, 2, 3, 4, 5, 6), a(1, 1, 2, 2, 3, 1)));
        add(t, Spec.IS_SORTED, "negative numbers, Integer.MIN_VALUE and Integer.MAX_VALUE",
                isSorted(a(MIN, -1, 0, MAX), a(MIN, MAX), a(MAX, MIN), a(0, MIN), a(MIN, MIN, MAX, MAX), a(-5, -10), a(-3, -2, -1)));
        add(t, Spec.IS_SORTED, "100 random arrays, half of them sorted",
                isSorted(halfSortedArrays(101, 100)));

        add(t, Spec.INSERTION_PASS, "the README's example: the array after each of passes 1 to 5",
                passes(Mode.ARRAY, README_PASSES));
        add(t, Spec.INSERTION_PASS, "a key that moves to the front of the array",
                passes(Mode.ARRAY, a(3, 8, 9, 1), 3, a(10, 20, 30, 40, 50, -7, 99), 5, a(2, 1), 1, a(4, 5, 6, 7, 8, 9, 3), 6));
        add(t, Spec.INSERTION_PASS, "a key that moves part of the way, or stays where it is",
                passes(Mode.ARRAY, a(1, 4, 6, 9, 5, 0), 4, a(-8, -2, 7, 0, 3), 3, a(10, 20, 30, 25), 3, a(1, 4, 6, 9, 12, 0), 4, a(1, 2), 1));
        add(t, Spec.INSERTION_PASS, "the elements after index i do not move",
                passes(Mode.ARRAY, a(4, 7, 2, 9, 1, 8, 3), 2, a(30, 10, 50, 20, 40), 1, a(6, 7, 8, 1, 2, 3), 3, a(2, 9, 5, 1, 0, -1), 2));
        add(t, Spec.INSERTION_PASS, "the README's example: the number of shifts in each of passes 1 to 5",
                passes(Mode.SHIFTS, README_PASSES));
        add(t, Spec.INSERTION_PASS, "the number of shifts in other passes (from 0 to 6 shifts)",
                passes(Mode.SHIFTS, OTHER_PASSES));
        add(t, Spec.INSERTION_PASS, "equal values: only the elements greater than the key are shifted",
                passes(Mode.BOTH, a(1, 3, 3, 5, 3, 0), 4, a(2, 2, 2, 2), 3, a(7, 7, 9, 7), 3, a(0, 4, 4, 4), 3, a(1, 5, 5, 5, 4), 4));
        add(t, Spec.INSERTION_PASS, "an index i outside 1 to a.length - 1 throws an IllegalArgumentException and changes nothing",
                badIndexes(a(5, 2, 4), 0, a(5, 2, 4), 3, a(5, 2, 4), -1, a(9), 1, a(), 0));

        add(t, Spec.INSERTION_SORT, "the README's example and other small arrays: the array afterwards",
                sorts(Mode.ARRAY, SMALL_ARRAYS));
        add(t, Spec.INSERTION_SORT, "the empty array and arrays of 1 or 2 elements: the array afterwards and the number of shifts",
                sorts(Mode.BOTH, a(), a(42), a(1, 2), a(2, 1), a(-5, -5)));
        add(t, Spec.INSERTION_SORT, "arrays that are already sorted, or in reverse order: the array afterwards",
                sorts(Mode.ARRAY, SORTED_AND_REVERSED));
        add(t, Spec.INSERTION_SORT, "repeated values, negative numbers, Integer.MIN_VALUE and Integer.MAX_VALUE: the array afterwards",
                sorts(Mode.ARRAY, a(3, -1, 3, 0, -1, 2), a(MAX, 0, MIN, -1, MAX, MIN), a(5, 5, 5, 5), a(2, 1, 2, 1, 2, 1)));
        add(t, Spec.INSERTION_SORT, "the README's example and other small arrays: the number of shifts",
                sorts(Mode.SHIFTS, SMALL_ARRAYS));
        add(t, Spec.INSERTION_SORT, "the number of shifts for sorted arrays (0) and for arrays in reverse order (n(n - 1) / 2)",
                sorts(Mode.SHIFTS, SORTED_AND_REVERSED));
        add(t, Spec.INSERTION_SORT, "equal values are not shifted: the number of shifts for arrays with repeated values",
                sorts(Mode.SHIFTS, a(3, -1, 3, 0, -1, 2), a(5, 5, 5, 5), a(2, 1, 2, 1, 2, 1), a(1, 3, 3, 2), a(4, 4, 1, 4, 4)));
        add(t, Spec.INSERTION_SORT, "200 random arrays: the array afterwards and the number of shifts",
                sorts(Mode.BOTH, randomArrays(201, 200, 30, -20, 20)));
        add(t, Spec.INSERTION_SORT, "arrays of 300,000 elements that are already (almost) sorted: insertion sort must take O(n) time on them",
                List.of(bigSort("an array of 300,000 elements that is already sorted: [0, 1, 2, ..., 299999]", () -> range(0, 299_999)),
                        bigSort("300,000 elements, sorted except that the smallest is last: [1, 2, ..., 299999, 0]", () -> smallestLast(300_000))));

        add(t, Spec.MERGE, "the README's example and other arrays of the same length",
                merges(false, a(1, 4, 7, 9), a(2, 3, 8, 10), a(5), a(3), a(1, 3, 5), a(2, 4, 6), a(2, 4, 6), a(1, 3, 5)));
        add(t, Spec.MERGE, "arrays of different lengths",
                merges(false, a(27, 38, 43), a(3, 9, 10, 82), a(10), a(1, 2, 3, 4, 5, 11), a(1, 2, 3, 4, 5, 11), a(10),
                        a(2, 9), a(1, 3, 4, 5, 6, 7, 8)));
        add(t, Spec.MERGE, "one or both arrays empty",
                merges(false, a(), a(1, 2, 3), a(4, 5), a(), a(), a(), a(), a(7)));
        add(t, Spec.MERGE, "every element of one array is smaller than every element of the other",
                merges(false, a(1, 2, 3), a(4, 5, 6), a(7, 8, 9), a(1, 2), a(-3), a(0, 1, 2, 3), a(10, 20, 30, 40), a(5)));
        add(t, Spec.MERGE, "repeated values, within and across the two arrays",
                merges(false, a(1, 3, 3, 5), a(3, 3, 4), a(2, 2), a(2, 2, 2), a(0, 0, 1), a(0, 1, 1), a(5, 5, 5), a(1, 5, 9)));
        add(t, Spec.MERGE, "negative numbers, Integer.MIN_VALUE and Integer.MAX_VALUE",
                merges(false, a(MIN, -5, 0), a(-7, 2, MAX), a(MAX), a(MIN), a(MIN, MAX), a(MIN, MAX), a(-30, -20, -10), a(-25, -15)));
        add(t, Spec.MERGE, "returns the right array, and does not change left or right",
                merges(true, a(1, 4, 7, 9), a(2, 3, 8, 10), a(27, 38, 43), a(3, 9, 10, 82), a(), a(5, 6), a(1, 2, 3), a(4, 5, 6)));
        add(t, Spec.MERGE, "200 random pairs of sorted arrays",
                merges(false, randomSortedPairs(301, 200, 30, -50, 50)));
        add(t, Spec.MERGE, "two arrays of 500,000 elements each: merge must take O(n + m) time",
                List.of(bigMerge("the 500,000 even numbers [0, 2, ..., 999998], and the 500,000 odd numbers [1, 3, ..., 999999]",
                                () -> new int[][]{evens(500_000), odds(500_000)}),
                        bigMerge("[500000, 500001, ..., 999999], and [0, 1, ..., 499999], which is all smaller",
                                () -> new int[][]{range(500_000, 999_999), range(0, 499_999)})));

        add(t, Spec.MERGE_SORT, "the README's example and other small arrays",
                mergeSorts(false, a(38, 27, 43, 3, 9, 82, 10), a(5, 2, 4, 6, 1, 3), a(3, 1, 2), a(9, 7, 5, 11, 12, 2, 14, 3, 10, 6)));
        add(t, Spec.MERGE_SORT, "the empty array and arrays of 1 or 2 elements",
                mergeSorts(false, a(), a(42), a(1, 2), a(2, 1)));
        add(t, Spec.MERGE_SORT, "arrays of every length from 3 to 16",
                mergeSorts(false, everyLength(401, 3, 16)));
        add(t, Spec.MERGE_SORT, "arrays that are already sorted, or in reverse order",
                mergeSorts(false, range(1, 10), range(10, 1), range(1, 33), range(33, 1)));
        add(t, Spec.MERGE_SORT, "repeated values, and arrays whose values are all equal",
                mergeSorts(false, a(5, 1, 4, 1, 5, 9, 2, 6, 5, 3, 5), a(7, 7, 7, 7, 7), a(2, 1, 2, 1, 2, 1), a(0, 0, -1, -1, 0)));
        add(t, Spec.MERGE_SORT, "negative numbers, Integer.MIN_VALUE and Integer.MAX_VALUE",
                mergeSorts(false, a(0, MAX, -1, MIN, 42, -42), a(MIN, MAX, MIN, MAX), a(MAX, MAX - 1, MIN + 1, MIN)));
        add(t, Spec.MERGE_SORT, "returns the right array, and does not change the array it is given",
                mergeSorts(true, a(38, 27, 43, 3, 9, 82, 10), a(4, 3, 2, 1), a(2, 1), a(5, 1, 4, 1, 5)));
        add(t, Spec.MERGE_SORT, "200 random arrays",
                mergeSorts(false, randomArrays(501, 200, 100, -1000, 1000)));
        add(t, Spec.MERGE_SORT, "500,000 random values: merge sort must take O(n log n) time",
                List.of(bigMergeSort("500,000 random values", () -> randomValues(601, 500_000))));

        return Collections.unmodifiableList(t);
    }

    static void add(List<TestCase> tests, Spec spec, String description, List<Check> checks) {
        int number = 1;
        for (TestCase other : tests) {
            if (other.spec == spec) number++;
        }
        tests.add(new TestCase(tests.size(), spec, number, description, checks));
    }

    static List<TestCase> testsOf(Spec spec) {
        List<TestCase> result = new ArrayList<>();
        for (TestCase t : TESTS) {
            if (t.spec == spec) result.add(t);
        }
        return result;
    }

    // ----------------------------------------------------------------------
    //  The kinds of check. Each returns null if it passes, or a description
    //  of what went wrong. An exception from the student's code arrives as a
    //  StudentException, and counts as unexpected unless a check catches it.
    // ----------------------------------------------------------------------

    /** What a check of insertionPass or insertionSort looks at. */
    enum Mode {
        ARRAY,     // the array afterwards
        SHIFTS,    // the number of shifts returned
        BOTH
    }

    static final String OVERFLOW_HINT = " (with Integer.MIN_VALUE or Integer.MAX_VALUE, a subtraction such as"
            + " a[i] - a[i - 1] overflows: compare the two elements with < or > instead)";

    /** isSorted(a) for each array: the answer must be right, and the array must not change. */
    static List<Check> isSorted(int[]... arrays) {
        List<Check> checks = new ArrayList<>();
        for (int[] a : arrays) {
            checks.add(new Check("isSorted(" + show(a) + ")", false, null, s -> {
                boolean expected = Ref.isSorted(a);
                int[] given = a.clone();
                Object answer = s.call(Spec.IS_SORTED, (Object) given);
                if (!Boolean.valueOf(expected).equals(answer)) {
                    return "expected " + expected + ", got " + show(answer) + (hasExtremes(a) ? OVERFLOW_HINT : "");
                }
                if (!Arrays.equals(a, given)) {
                    return "returned " + expected + " (right), but it changed the array to " + show(given)
                            + " (isSorted() must not change the array)";
                }
                return null;
            }));
        }
        return checks;
    }

    /** insertionPass(a, i) for each pair: an array, then i. a[0..i-1] must be sorted. */
    static List<Check> passes(Mode mode, Object... arraysAndIndexes) {
        List<Check> checks = new ArrayList<>();
        for (int k = 0; k < arraysAndIndexes.length; k += 2) {
            int[] a = (int[]) arraysAndIndexes[k];
            int i = (Integer) arraysAndIndexes[k + 1];
            if (i < 1 || i >= a.length || !Ref.isSorted(Arrays.copyOf(a, i))) {
                throw new IllegalArgumentException("a mistake in the tests: insertionPass(" + show(a) + ", " + i + ")");
            }
            checks.add(new Check("insertionPass(" + show(a) + ", " + i + ")", false, null, s -> {
                int[] expected = a.clone();
                int shifts = Ref.insertionPass(expected, i);
                int[] given = a.clone();
                Object answer = s.call(Spec.INSERTION_PASS, given, i);
                List<String> problems = new ArrayList<>();
                if (mode != Mode.SHIFTS) {
                    String p = arrayProblem("afterwards the array", expected, given);
                    if (p != null) problems.add(p + passHint(a, i, given));
                }
                if (mode != Mode.ARRAY && !sameInt(shifts, answer)) {
                    problems.add("returned " + show(answer) + ", expected " + shifts
                            + shiftsHint(shifts, Ref.shiftsIfEqualMoved(a, i), answer));
                }
                return problems.isEmpty() ? null : String.join("; ", problems);
            }));
        }
        return checks;
    }

    /** insertionPass(a, i) with an i outside 1 to a.length - 1: it must throw an IllegalArgumentException and leave a as it was. */
    static List<Check> badIndexes(Object... arraysAndIndexes) {
        List<Check> checks = new ArrayList<>();
        for (int k = 0; k < arraysAndIndexes.length; k += 2) {
            int[] a = (int[]) arraysAndIndexes[k];
            int i = (Integer) arraysAndIndexes[k + 1];
            String valid = a.length < 2 ? "an array of " + count(a.length) + " has no passes at all"
                    : "here, 1 to " + (a.length - 1);
            checks.add(new Check("insertionPass(" + show(a) + ", " + i + ")", true, null, s -> {
                int[] given = a.clone();
                Object answer;
                try {
                    answer = s.call(Spec.INSERTION_PASS, given, i);
                } catch (StudentException e) {
                    if (!(e.thrown instanceof IllegalArgumentException)) throw e;
                    return Arrays.equals(a, given) ? null
                            : "threw an IllegalArgumentException (right), but first it changed the array to " + show(given);
                }
                return "expected an IllegalArgumentException, but it returned " + show(answer)
                        + (Arrays.equals(a, given) ? "" : ", and it changed the array to " + show(given))
                        + " (i must be from 1 to a.length - 1: " + valid + ")";
            }));
        }
        return checks;
    }

    /** insertionSort(a) for each array. */
    static List<Check> sorts(Mode mode, int[]... arrays) {
        List<Check> checks = new ArrayList<>();
        for (int[] a : arrays) {
            checks.add(sortCheck(mode, "insertionSort(" + show(a) + ")", () -> a, null));
        }
        return checks;
    }

    /** insertionSort on a large array that is (almost) sorted: insertion sort's best case, which takes O(n) time. */
    static Check bigSort(String what, Supplier<int[]> input) {
        return sortCheck(Mode.BOTH, "insertionSort(" + what + ")", input,
                " (too slow: on an array that is already sorted, each pass must stop at the first element that is not"
                        + " greater than the key, so that insertion sort takes O(n) time)");
    }

    static Check sortCheck(Mode mode, String call, Supplier<int[]> input, String slowHint) {
        return new Check(call, false, slowHint, s -> {
            int[] a = input.get();
            int[] expected = a.clone();
            int shifts = Ref.insertionSort(expected);
            int[] given = a.clone();
            Object answer = s.call(Spec.INSERTION_SORT, (Object) given);
            List<String> problems = new ArrayList<>();
            if (mode != Mode.SHIFTS) {
                String p = arrayProblem("afterwards the array", expected, given);
                if (p != null) problems.add(p + contentHint(expected, given));
            }
            if (mode != Mode.ARRAY && !sameInt(shifts, answer)) {
                long ifEqualMoved = a.length <= 1000 ? Ref.shiftsIfEqualMoved(a) : -1;
                problems.add("returned " + show(answer) + ", expected " + shifts + shiftsHint(shifts, ifEqualMoved, answer));
            }
            return problems.isEmpty() ? null : String.join("; ", problems);
        });
    }

    /** merge(left, right) for each pair of sorted arrays. With unchanged, left and right must not change either. */
    static List<Check> merges(boolean unchanged, int[]... leftsAndRights) {
        List<Check> checks = new ArrayList<>();
        for (int k = 0; k < leftsAndRights.length; k += 2) {
            int[] left = leftsAndRights[k];
            int[] right = leftsAndRights[k + 1];
            if (!Ref.isSorted(left) || !Ref.isSorted(right)) {
                throw new IllegalArgumentException("a mistake in the tests: merge(" + show(left) + ", " + show(right) + ")");
            }
            checks.add(mergeCheck("merge(" + show(left) + ", " + show(right) + ")", () -> new int[][]{left, right}, unchanged, null));
        }
        return checks;
    }

    /** merge on two large arrays: it must look at each element once. */
    static Check bigMerge(String what, Supplier<int[][]> input) {
        return mergeCheck("merge(" + what + ")", input, false,
                " (too slow: merge must look at each element only once, so that it takes O(n + m) time; do not sort the result)");
    }

    static Check mergeCheck(String call, Supplier<int[][]> input, boolean unchanged, String slowHint) {
        return new Check(call, false, slowHint, s -> {
            int[][] in = input.get();
            int[] left = in[0];
            int[] right = in[1];
            int[] expected = Ref.merge(left, right);
            int[] givenLeft = left.clone();
            int[] givenRight = right.clone();
            Object answer = s.call(Spec.MERGE, givenLeft, givenRight);
            String problem = resultProblem(expected, answer);
            if (problem != null) return problem + mergeHint(expected, answer);
            if (unchanged && !Arrays.equals(left, givenLeft)) {
                return "returned the right array, but it changed left to " + show(givenLeft) + " (merge() must not change left or right)";
            }
            if (unchanged && !Arrays.equals(right, givenRight)) {
                return "returned the right array, but it changed right to " + show(givenRight) + " (merge() must not change left or right)";
            }
            return null;
        });
    }

    /** mergeSort(a) for each array. With unchanged, a must not change either. */
    static List<Check> mergeSorts(boolean unchanged, int[]... arrays) {
        List<Check> checks = new ArrayList<>();
        for (int[] a : arrays) {
            checks.add(mergeSortCheck("mergeSort(" + show(a) + ")", () -> a, unchanged, null));
        }
        return checks;
    }

    /** mergeSort on a large array: it must take O(n log n) time. */
    static Check bigMergeSort(String what, Supplier<int[]> input) {
        return mergeSortCheck("mergeSort(" + what + ")", input, false,
                " (too slow: split the array into two halves, sort each half with mergeSort, and merge them with a"
                        + " merge() that takes O(n + m) time, so that merge sort takes O(n log n) time)");
    }

    static Check mergeSortCheck(String call, Supplier<int[]> input, boolean unchanged, String slowHint) {
        return new Check(call, false, slowHint, s -> {
            int[] a = input.get();
            int[] expected = Ref.sorted(a);
            int[] given = a.clone();
            Object answer = s.call(Spec.MERGE_SORT, (Object) given);
            String problem = resultProblem(expected, answer);
            if (problem != null) return problem + (answer instanceof int[] ? contentHint(expected, (int[]) answer) : "");
            if (unchanged && !Arrays.equals(a, given)) {
                return "returned the right array, but it changed the array it was given to " + show(given)
                        + " (mergeSort() must not change a: sort copies of its two halves, as in the README)";
            }
            return null;
        });
    }

    // ----------------------------------------------------------------------
    //  Test arrays
    // ----------------------------------------------------------------------

    /** The array of the values given. */
    static int[] a(int... values) {
        return values;
    }

    /** first, first + 1, ..., last; or, if last < first, first, first - 1, ..., last. */
    static int[] range(int first, int last) {
        int step = last >= first ? 1 : -1;
        int[] r = new int[Math.abs(last - first) + 1];
        for (int i = 0; i < r.length; i++) r[i] = first + i * step;
        return r;
    }

    /** 1, 2, ..., n - 1, 0: sorted, except that the smallest element is last. */
    static int[] smallestLast(int n) {
        int[] r = new int[n];
        for (int i = 0; i < n - 1; i++) r[i] = i + 1;
        return r;
    }

    /** The n even numbers 0, 2, ..., 2n - 2. */
    static int[] evens(int n) {
        int[] r = new int[n];
        for (int i = 0; i < n; i++) r[i] = 2 * i;
        return r;
    }

    /** The n odd numbers 1, 3, ..., 2n - 1. */
    static int[] odds(int n) {
        int[] r = new int[n];
        for (int i = 0; i < n; i++) r[i] = 2 * i + 1;
        return r;
    }

    /** count arrays of 0 to maxLength values from low to high. */
    static int[][] randomArrays(long seed, int count, int maxLength, int low, int high) {
        Random random = new Random(seed);
        int[][] arrays = new int[count][];
        for (int k = 0; k < count; k++) {
            arrays[k] = new int[random.nextInt(maxLength + 1)];
            for (int i = 0; i < arrays[k].length; i++) arrays[k][i] = low + random.nextInt(high - low + 1);
        }
        return arrays;
    }

    /** count arrays of 2 to 40 values from -20 to 20: the even-numbered ones sorted, the others sorted except for one pair. */
    static int[][] halfSortedArrays(long seed, int count) {
        Random random = new Random(seed);
        int[][] arrays = randomArrays(seed + 1, count, 38, -20, 20);
        for (int k = 0; k < count; k++) {
            int[] a = Arrays.copyOf(arrays[k], arrays[k].length + 2);   // at least 2 values
            a[a.length - 2] = random.nextInt(41) - 20;
            a[a.length - 1] = random.nextInt(41) - 20;
            Arrays.sort(a);
            if (k % 2 == 1) {   // put one pair out of order
                int i = random.nextInt(a.length - 1);
                int j = i + 1 + random.nextInt(a.length - 1 - i);
                if (a[i] == a[j]) {
                    a[i] = a[j] + 1;
                } else {
                    int tmp = a[i];
                    a[i] = a[j];
                    a[j] = tmp;
                }
            }
            arrays[k] = a;
        }
        return arrays;
    }

    /** pairs pairs of sorted arrays, each of 0 to maxLength values from low to high (left, right, left, right, ...). */
    static int[][] randomSortedPairs(long seed, int pairs, int maxLength, int low, int high) {
        int[][] arrays = randomArrays(seed, 2 * pairs, maxLength, low, high);
        for (int[] a : arrays) Arrays.sort(a);
        return arrays;
    }

    /** One array of each length from shortest to longest: the values 10, 20, 30, ... in a random order. */
    static int[][] everyLength(long seed, int shortest, int longest) {
        Random random = new Random(seed);
        int[][] arrays = new int[longest - shortest + 1][];
        for (int n = shortest; n <= longest; n++) {
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = 10 * (i + 1);
            for (int i = n - 1; i > 0; i--) {   // shuffle
                int j = random.nextInt(i + 1);
                int tmp = a[i];
                a[i] = a[j];
                a[j] = tmp;
            }
            arrays[n - shortest] = a;
        }
        return arrays;
    }

    /** n random ints (any int, negative or positive). */
    static int[] randomValues(long seed, int n) {
        Random random = new Random(seed);
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = random.nextInt();
        return a;
    }

    // ----------------------------------------------------------------------
    //  What went wrong, in words
    // ----------------------------------------------------------------------

    /** The report shows arrays of up to this many elements in full. */
    static final int SHOW_ELEMENTS = 30;

    /**
     * null if actual equals expected. Otherwise what is wrong, starting with subject: for example
     * "afterwards the array is [2, 5, 4], expected [2, 4, 5]".
     */
    static String arrayProblem(String subject, int[] expected, int[] actual) {
        if (Arrays.equals(expected, actual)) return null;
        if (actual == null) return subject + " is null, expected " + show(expected);
        if (expected.length <= SHOW_ELEMENTS && actual.length <= SHOW_ELEMENTS) {
            return subject + " is " + show(actual) + ", expected " + show(expected);
        }
        if (actual.length != expected.length) {
            return subject + " has " + count(actual.length) + ", expected " + count(expected.length);
        }
        int first = 0;
        while (expected[first] == actual[first]) first++;
        int wrong = 0;
        for (int i = 0; i < expected.length; i++) {
            if (expected[i] != actual[i]) wrong++;
        }
        return subject + " is wrong at index " + first + ": from index " + Math.max(0, first - 2) + " on, it is "
                + window(actual, first) + ", expected " + window(expected, first) + " ("
                + String.format(Locale.ROOT, "%,d", wrong) + " of its " + count(expected.length) + (wrong == 1 ? " is" : " are") + " wrong)";
    }

    /** What is wrong with the array that merge or mergeSort returned, or null if it is right. */
    static String resultProblem(int[] expected, Object answer) {
        if (answer == null) return "returned null, expected " + show(expected);
        return arrayProblem("the returned array", expected, (int[]) answer);
    }

    /** A few elements of a, from just before index i: "[3, 4, 9, 5, 6, ...]". */
    static String window(int[] a, int i) {
        int from = Math.max(0, i - 2);
        int to = Math.min(a.length, i + 4);
        StringBuilder b = new StringBuilder("[");
        for (int k = from; k < to; k++) {
            if (k > from) b.append(", ");
            b.append(a[k]);
        }
        return b.append(to < a.length ? ", ...]" : "]").toString();
    }

    /** Why insertionPass may have left the wrong array. */
    static String passHint(int[] before, int i, int[] after) {
        if (after.length == before.length
                && !Arrays.equals(Arrays.copyOfRange(before, i + 1, before.length), Arrays.copyOfRange(after, i + 1, after.length))) {
            return " (the elements after index i must not move: a pass changes only a[0..i])";
        }
        int key = before[i];
        int had = 0;
        int has = 0;
        for (int k = 0; k <= i && k < after.length; k++) {
            if (before[k] == key) had++;
            if (after[k] == key) has++;
        }
        if (has < had) {
            return " (the key, a[" + i + "] = " + key + ", is lost: save it in a variable before you shift anything,"
                    + " and put it into the gap at the end)";
        }
        return "";
    }

    /** Why a number of shifts may be wrong. ifEqualMoved is what a sort that also shifts equal elements returns (-1: unknown). */
    static String shiftsHint(int expected, long ifEqualMoved, Object answer) {
        if (!(answer instanceof Integer)) return "";
        int got = (Integer) answer;
        if (ifEqualMoved >= 0 && got == ifEqualMoved && ifEqualMoved != expected) {
            return " (that counts the elements that are greater than OR EQUAL to the key: shift only the ones that"
                    + " are greater, so that equal values keep their order)";
        }
        if (got == expected + 1) {
            return " (one too many: count the elements that move, not the comparison that ends the loop)";
        }
        return "";
    }

    /** Why a sorted array may be wrong: it holds the right elements in the wrong order, or the wrong elements. */
    static String contentHint(int[] expected, int[] actual) {
        if (actual == null || actual.length != expected.length) return "";
        if (Arrays.equals(Ref.sorted(actual), expected)) return " (the right elements, but not in ascending order)";
        if (Ref.isSorted(actual)) return " (it is in ascending order, but some elements are missing, and others are there too often)";
        return "";
    }

    /** Why the array that merge returned may be wrong. */
    static String mergeHint(int[] expected, Object answer) {
        if (!(answer instanceof int[])) return "";
        int[] actual = (int[]) answer;
        if (actual.length < expected.length) {
            return " (it must hold all " + count(expected.length) + " of left and right: when one of them runs out,"
                    + " copy the rest of the other)";
        }
        if (actual.length == expected.length) {
            int first = 0;
            while (first < actual.length && actual[first] == expected[first]) first++;
            boolean zerosAfter = true;
            for (int k = first; k < actual.length; k++) zerosAfter &= actual[k] == 0;
            if (zerosAfter && first < actual.length) {
                return " (its end is still 0, as in a new array: when one of left and right runs out, copy the rest of"
                        + " the other into the result)";
            }
        }
        return contentHint(expected, actual);
    }

    static boolean hasExtremes(int[] a) {
        for (int v : a) {
            if (v == MIN || v == MAX) return true;
        }
        return false;
    }

    // ======================================================================
    //  Main
    // ======================================================================

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals(WORKER_FLAG)) {
            workerMain(args);           // internal: this is the separate JVM that runs the tests
            return;
        }
        if (args.length == 0 || args[0].startsWith("-")) {
            printUsage();
            System.exit(args.length == 0 ? 1 : 0);
        }
        List<Path> submissions = new ArrayList<>();
        for (String arg : args) {
            Path p = Paths.get(arg);
            if (!Files.exists(p)) {
                System.err.println("Not found: " + arg);
                System.exit(1);
            }
            List<Path> zips = Files.isDirectory(p) ? zipsIn(p) : Collections.<Path>emptyList();
            if (zips.isEmpty()) {
                submissions.add(p);     // a zip, a .java file, or an unzipped submission folder
            } else {
                submissions.addAll(zips);
            }
        }
        if (ToolProvider.getSystemJavaCompiler() == null) {
            System.err.println("No Java compiler found. Run the marker with a JDK (version 11 or newer), not a JRE.");
            System.exit(1);
        }
        checkWorkerJvm();
        if (submissions.size() == 1) {
            for (String line : mark(submissions.get(0)).report) System.out.println(line);
        } else {
            markMany(submissions);
        }
    }

    static void printUsage() {
        System.out.println("Usage:");
        System.out.println("  java Marker student1-submission.zip   mark one submission and print its report");
        System.out.println("  java Marker submissions/              mark every .zip file in a folder");
        System.out.println("  java Marker a.zip b.zip ...           mark several submissions");
        System.out.println();
        System.out.println("A submission can also be a " + FILE_NAME + " file or an unzipped folder.");
        System.out.println("With several submissions, the results go to " + RESULTS_DIR + File.separator
                + " (grades.csv, and one report per submission).");
    }

    /** The .zip files directly inside a folder, in alphabetical order. */
    static List<Path> zipsIn(Path folder) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(f -> Files.isRegularFile(f) && f.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".zip"))
                    .sorted(Comparator.comparing(Path::toString))
                    .collect(Collectors.toList());
        }
    }

    /** Marks several submissions: one line each on the screen, plus grades.csv and a report per submission. */
    static void markMany(List<Path> submissions) throws IOException {
        Path reportDir = RESULTS_DIR.resolve("reports");
        Files.createDirectories(reportDir);
        Path csvFile = RESULTS_DIR.resolve("grades.csv");
        System.out.println("Marking " + submissions.size() + " submissions ...");
        int sum = 0;
        Set<String> usedIds = new HashSet<>();
        try (BufferedWriter csv = Files.newBufferedWriter(csvFile, StandardCharsets.UTF_8)) {
            List<String> header = new ArrayList<>(List.of("submission"));
            for (Spec spec : Spec.values()) header.add(spec.javaName);
            header.addAll(List.of("total", "out_of", "percent", "notes"));
            csv.write(String.join(",", header));
            csv.newLine();

            for (Path submission : submissions) {
                Result r = mark(submission);
                String id = r.id;
                for (int n = 2; !usedIds.add(id); n++) id = r.id + "-" + n;   // two submissions with the same name
                Files.write(reportDir.resolve(safeFileName(id) + ".txt"), r.report, StandardCharsets.UTF_8);
                sum += r.total();

                List<String> row = new ArrayList<>(List.of(id));
                for (Spec spec : Spec.values()) row.add(String.valueOf(r.marks.getOrDefault(spec, 0)));
                row.add(String.valueOf(r.total()));
                row.add(String.valueOf(TOTAL_MARKS));
                row.add(String.format(Locale.ROOT, "%.1f", 100.0 * r.total() / TOTAL_MARKS));
                row.add(String.join("; ", r.notes));
                csv.write(row.stream().map(Marker::csvField).collect(Collectors.joining(",")));
                csv.newLine();
                csv.flush();

                System.out.println(String.format("  %-40s %2d / %d%s", id, r.total(), TOTAL_MARKS,
                        r.notes.isEmpty() ? "" : "   " + String.join("; ", r.notes)));
            }
        }
        System.out.println();
        System.out.println(String.format(Locale.ROOT, "Done. Average: %.1f / %d", (double) sum / submissions.size(), TOTAL_MARKS));
        System.out.println("Grades:  " + csvFile);
        System.out.println("Reports: " + reportDir + File.separator);
    }

    // ======================================================================
    //  Marking one submission
    // ======================================================================

    /** Marks one submission. Never throws: every problem ends up in the report. */
    static Result mark(Path submission) {
        Result r = new Result(submissionId(submission));
        r.report.add("Assignment: Insertion Sort and Merge Sort - marking report");
        r.report.add("Submission:  " + submission);
        Path workDir = null;
        try {
            Found found = findSource(submission);
            r.report.add("Marked file: " + found.where);
            for (String note : found.notes) {
                r.report.add("Note:        " + note);
                r.notes.add(note);
            }

            workDir = Files.createTempDirectory("marker-");
            Path classDir = Files.createDirectory(workDir.resolve("classes"));
            String source = decode(found.bytes);
            Compiled compiled = compile(source, classDir);
            if (!compiled.errors.isEmpty()) {
                r.report.add("Compiles:    NO, so the submission scores 0.");
                r.report.add("");
                r.report.add("Compiler errors:");
                for (String error : compiled.errors) r.report.add("    " + error);
                if (!compiled.classNames.isEmpty() && !compiled.classNames.contains(CLASS_NAME)) {
                    r.report.add("    (The class must be named " + CLASS_NAME + "; this file declares "
                            + String.join(", ", compiled.classNames) + ".)");
                }
                r.notes.add("does not compile");
                return finish(r);
            }
            if (!compiled.packageName.isEmpty()) {
                r.report.add("Note:        the line \"package " + compiled.packageName + ";\" was ignored");
                r.notes.add("package line ignored");
            }
            Path classFile = classDir.resolve(compiled.className.replace('.', File.separatorChar) + ".class");
            if (!Files.isRegularFile(classFile)) {
                r.report.add("Compiles:    yes, but there is no class named " + CLASS_NAME
                        + (compiled.classNames.isEmpty() ? "" : " (found: " + String.join(", ", compiled.classNames) + ")")
                        + ", so the submission scores 0.");
                r.notes.add("no class named " + CLASS_NAME);
                return finish(r);
            }
            r.report.add("Compiles:    yes");
            for (String use : libraryUses(source)) {
                r.report.add("Note:        it uses " + use + ", which rule 3 of the README does not allow.");
                r.report.add("             No marks were taken off for this (only results are marked): check by hand.");
                r.notes.add("uses " + use + " (rule 3: check by hand)");
            }
            r.report.add("");

            RunResult run = runTests(workDir, classDir, compiled.className);
            if (run.setupProblem != null) {
                r.report.add("The marker could not test this submission: " + run.setupProblem);
                r.report.add("Every test case scores 0.");
                r.report.add("");
                r.notes.add("could not be tested: " + run.setupProblem);
                for (Spec spec : Spec.values()) r.marks.put(spec, 0);
                addSummary(r, Collections.<Spec, String>emptyMap());
            } else {
                addResults(r, run.outcomes);
            }
        } catch (Problem p) {
            r.report.add(p.getMessage());
            r.notes.add(p.note);
        } catch (Throwable e) {
            r.report.add("");
            r.report.add("MARKER ERROR: the marker could not finish this submission (" + e + ").");
            r.report.add("This is not the student's fault: mark this submission by hand.");
            r.notes.add("MARKER ERROR, mark by hand: " + oneLine(e.toString()));
        } finally {
            deleteQuietly(workDir);
        }
        return finish(r);
    }

    /** The report shows at most this many problems per test case. */
    static final int MAX_DETAILS = 3;

    /** The per-method part of the report: every test case, what went wrong, and the marks. */
    static void addResults(Result r, Map<Integer, TestOutcome> outcomes) {
        Map<Spec, String> crashes = new EnumMap<>(Spec.class);
        List<String> exited = new ArrayList<>();
        Map<String, List<String>> threw = new LinkedHashMap<>();   // exception -> the methods that threw it
        for (Spec spec : Spec.values()) {
            List<TestCase> tests = testsOf(spec);
            int passed = 0;
            String crash = null;
            Set<String> timedOut = new LinkedHashSet<>();
            boolean missing = false;
            boolean markerError = false;
            for (TestCase t : tests) {
                TestOutcome o = outcomes.get(t.index);
                if (o.passed()) passed++;
                if (crash == null) crash = o.crashName;
                if (o.timedOut) timedOut.add(String.valueOf(t.number));
                missing |= o.missing;
                markerError |= o.markerError;
            }
            int marks = crash == null ? passed : 0;
            r.marks.put(spec, marks);

            r.report.add(padRight(spec.title, 60) + marks + " / " + tests.size());
            Set<String> said = new HashSet<>();   // "method not found" once is enough
            for (TestCase t : tests) {
                TestOutcome o = outcomes.get(t.index);
                r.report.add(String.format("  %2d  %-7s  %s", t.number, o.status(), t.description));
                List<String> details = new ArrayList<>();
                for (String d : o.details()) {
                    if (!o.missing || said.add(d)) details.add(d);
                }
                for (int i = 0; i < details.size() && i < MAX_DETAILS; i++) {
                    r.report.add("               " + shorten(details.get(i), 600));
                }
                if (details.size() > MAX_DETAILS) {
                    int more = details.size() - MAX_DETAILS;
                    r.report.add("               ... and " + more + " more " + (more == 1 ? "problem" : "problems") + " in this test case");
                }
            }
            if (crash != null) {
                r.report.add("      => " + spec.title + (crash.equals(EXIT) ? " stopped the test JVM (System.exit?)"
                        : " threw an unexpected exception (" + crash + ")")
                        + ", so it scores 0 for all " + tests.size() + " of its test cases.");
                crashes.put(spec, crash);
                if (crash.equals(EXIT)) exited.add(spec.javaName);
                else threw.computeIfAbsent(crash, k -> new ArrayList<>()).add(spec.javaName);
            }
            if (missing) r.notes.add(spec.javaName + " not found");
            if (!timedOut.isEmpty()) r.notes.add(spec.javaName + " ran out of time (test " + String.join(", ", timedOut) + ")");
            if (markerError) r.notes.add("MARKER ERROR in " + spec.javaName + ", check by hand");
            r.report.add("");
        }
        for (Map.Entry<String, List<String>> e : threw.entrySet()) {
            r.notes.add("unexpected " + e.getKey() + " in " + String.join(", ", e.getValue()));
        }
        if (!exited.isEmpty()) r.notes.add("System.exit in " + String.join(", ", exited));
        addSummary(r, crashes);
    }

    static void addSummary(Result r, Map<Spec, String> crashes) {
        r.report.add("Summary");
        for (Spec spec : Spec.values()) {
            int tests = testsOf(spec).size();
            String crash = crashes.get(spec);
            String why = crash == null ? "" : crash.equals(EXIT) ? "   stopped the test JVM (System.exit?)"
                    : "   unexpected exception (" + crash + ")";
            r.report.add(String.format("  %-27s %2d / %d%s", spec.title, r.marks.getOrDefault(spec, 0), tests, why));
        }
    }

    static Result finish(Result r) {
        r.report.add("");
        r.report.add(String.format(Locale.ROOT, "FINAL GRADE: %d / %d (%.1f%%)",
                r.total(), TOTAL_MARKS, 100.0 * r.total() / TOTAL_MARKS));
        return r;
    }

    /** "student1-submission" for student1-submission.zip; the file or folder name otherwise. */
    static String submissionId(Path submission) {
        Path name = submission.toAbsolutePath().normalize().getFileName();
        String s = name == null ? submission.toString() : name.toString();
        String lower = s.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".zip")) return s.substring(0, s.length() - 4);
        return s;
    }

    // ======================================================================
    //  Rule 3: library code that does the sorting for the student
    // ======================================================================

    static final String[][] FORBIDDEN = {
            {"\\bArrays\\s*\\.\\s*sort\\b", "Arrays.sort"},
            {"\\bArrays\\s*\\.\\s*parallelSort\\b", "Arrays.parallelSort"},
            {"\\bCollections\\s*\\.\\s*sort\\b", "Collections.sort"},
            {"\\.\\s*sorted\\s*\\(", "sorted() on a stream"},
            {"\\bTreeSet\\b", "TreeSet"},
            {"\\bTreeMap\\b", "TreeMap"},
            {"\\b(PriorityQueue|PriorityBlockingQueue)\\b", "PriorityQueue"},
            {"\\b(SortedSet|SortedMap|NavigableSet|NavigableMap|ConcurrentSkipListSet|ConcurrentSkipListMap)\\b", "a sorted set or map"},
            {"\\bimport\\s+static\\s+java\\s*\\.\\s*util\\s*\\.\\s*(Arrays|Collections)\\s*\\.\\s*\\*", "a static import of Arrays.* or Collections.*"},
    };

    /** list.sort(...): a call of a method named sort on anything but Arrays, Collections (both listed above) or Sorting itself. */
    static final Pattern LIST_SORT = Pattern.compile("([A-Za-z_$][A-Za-z0-9_$]*|\\))\\s*\\.\\s*sort\\s*\\(");

    /** What the source uses that rule 3 forbids, e.g. "Arrays.sort (line 40)". Comments and strings do not count. */
    static List<String> libraryUses(String source) {
        String code = codeOnly(source);
        List<String> uses = new ArrayList<>();
        for (String[] f : FORBIDDEN) {
            Matcher m = Pattern.compile(f[0]).matcher(code);
            if (m.find()) uses.add(f[1] + " (line " + lineOf(code, m.start()) + ")");   // the first use of each kind is enough
        }
        Matcher m = LIST_SORT.matcher(code);
        while (m.find()) {
            String receiver = m.group(1);
            if (receiver.equals("Arrays") || receiver.equals("Collections") || receiver.equals(CLASS_NAME)) continue;
            uses.add("List.sort (line " + lineOf(code, m.start()) + ")");
            break;
        }
        return uses;
    }

    static int lineOf(String text, int position) {
        int line = 1;
        for (int i = 0; i < position; i++) {
            if (text.charAt(i) == '\n') line++;
        }
        return line;
    }

    /** The source with comments, strings and char literals blanked out (line breaks are kept). */
    static String codeOnly(String src) {
        StringBuilder b = new StringBuilder(src.length());
        int i = 0;
        int n = src.length();
        while (i < n) {
            char c = src.charAt(i);
            if (c == '/' && i + 1 < n && src.charAt(i + 1) == '/') {
                while (i < n && src.charAt(i) != '\n') {
                    b.append(' ');
                    i++;
                }
            } else if (c == '/' && i + 1 < n && src.charAt(i + 1) == '*') {
                b.append("  ");
                i += 2;
                while (i < n && !(src.charAt(i) == '*' && i + 1 < n && src.charAt(i + 1) == '/')) {
                    b.append(src.charAt(i) == '\n' ? '\n' : ' ');
                    i++;
                }
                if (i < n) {
                    b.append("  ");
                    i += 2;
                }
            } else if (c == '"' || c == '\'') {
                b.append(' ');
                i++;
                while (i < n && src.charAt(i) != c && src.charAt(i) != '\n') {
                    if (src.charAt(i) == '\\' && i + 1 < n) {
                        b.append(' ');
                        i++;
                    }
                    b.append(' ');
                    i++;
                }
                if (i < n && src.charAt(i) == c) {
                    b.append(' ');
                    i++;
                }
            } else {
                b.append(c);
                i++;
            }
        }
        return b.toString();
    }

    // ======================================================================
    //  Finding Sorting.java in a submission
    // ======================================================================

    static final Pattern DECLARES_CLASS = Pattern.compile("\\bclass\\s+" + CLASS_NAME + "\\b");
    static final int MAX_SOURCE_BYTES = 2_000_000;

    static Found findSource(Path submission) throws IOException, Problem {
        if (Files.isDirectory(submission)) return findInFolder(submission);
        String name = submission.getFileName().toString();
        if (name.toLowerCase(Locale.ROOT).endsWith(".java")) {
            Found f = new Found(slashes(submission), Files.readAllBytes(submission));
            if (!name.equals(FILE_NAME)) f.notes.add("the file is named " + name + "; it was marked as " + FILE_NAME);
            return f;
        }
        return findInZip(submission);   // anything else should be a zip file
    }

    static Found findInZip(Path zip) throws IOException, Problem {
        IOException firstError = null;
        for (Charset names : List.of(StandardCharsets.UTF_8, StandardCharsets.ISO_8859_1)) {   // file names in a zip: UTF-8, or an older encoding
            Map<String, byte[]> javaFiles = new TreeMap<>();
            List<String> allFiles = new ArrayList<>();
            try (ZipFile zf = new ZipFile(zip.toFile(), names)) {
                Enumeration<? extends ZipEntry> entries = zf.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry e = entries.nextElement();
                    if (e.isDirectory() || isJunk(e.getName())) continue;
                    allFiles.add(e.getName());
                    if (e.getName().toLowerCase(Locale.ROOT).endsWith(".java")) {
                        try (InputStream in = zf.getInputStream(e)) {
                            javaFiles.put(e.getName(), readAtMost(in, MAX_SOURCE_BYTES));
                        }
                    }
                }
            } catch (ZipException | IllegalArgumentException e) {
                if (firstError == null) firstError = e instanceof IOException ? (IOException) e : new IOException(e.getMessage(), e);
                continue;
            }
            return choose(javaFiles, allFiles, " (in the zip)");
        }
        String why = firstError.getMessage() != null ? firstError.getMessage() : firstError.toString();
        throw new Problem("The submission could not be opened as a zip file (" + why + "), so it scores 0.",
                "not a readable zip file");
    }

    static Found findInFolder(Path folder) throws IOException, Problem {
        Map<String, byte[]> javaFiles = new TreeMap<>();
        List<String> allFiles = new ArrayList<>();
        List<Path> paths;
        try (Stream<Path> walk = Files.walk(folder)) {
            paths = walk.filter(Files::isRegularFile).sorted().collect(Collectors.toList());
        }
        for (Path p : paths) {
            String relative = slashes(folder.relativize(p));
            if (isJunk(relative)) continue;
            allFiles.add(relative);
            if (relative.toLowerCase(Locale.ROOT).endsWith(".java")) {
                try (InputStream in = Files.newInputStream(p)) {
                    javaFiles.put(relative, readAtMost(in, MAX_SOURCE_BYTES));
                }
            }
        }
        return choose(javaFiles, allFiles, " (in " + slashes(folder) + ")");
    }

    /**
     * Picks the file to mark: one named Sorting.java; failing that, one named like it in another case;
     * failing that, a .java file that declares class Sorting. The least deeply nested one wins.
     */
    static Found choose(Map<String, byte[]> javaFiles, List<String> allFiles, String where) throws Problem {
        List<String> group = new ArrayList<>();
        String reason = null;
        for (String path : javaFiles.keySet()) {
            if (baseName(path).equals(FILE_NAME)) group.add(path);
        }
        if (group.isEmpty()) {
            for (String path : javaFiles.keySet()) {
                if (baseName(path).equalsIgnoreCase(FILE_NAME)) group.add(path);
            }
            reason = "its name is " + FILE_NAME + " in a different case";
        }
        if (group.isEmpty()) {
            for (Map.Entry<String, byte[]> e : javaFiles.entrySet()) {
                if (DECLARES_CLASS.matcher(decode(e.getValue())).find()) group.add(e.getKey());
            }
            reason = "it declares class " + CLASS_NAME;
        }
        if (group.isEmpty()) {
            String contents = allFiles.isEmpty() ? "nothing" : String.join(", ", allFiles.subList(0, Math.min(15, allFiles.size())))
                    + (allFiles.size() > 15 ? ", ... (" + allFiles.size() + " files)" : "");
            throw new Problem("No " + FILE_NAME + " was found in the submission, so it scores 0.\n"
                    + "The submission contains: " + contents, "no " + FILE_NAME + " found");
        }
        group.sort(Comparator.comparingInt((String p) -> p.split("/").length).thenComparing(Comparator.<String>naturalOrder()));
        String chosen = group.get(0);
        Found f = new Found(chosen + where, javaFiles.get(chosen));
        if (!baseName(chosen).equals(FILE_NAME)) {
            f.notes.add("there is no file named " + FILE_NAME + "; marked " + chosen + " because " + reason);
        }
        if (group.size() > 1) {
            f.notes.add(group.size() + " candidate files (" + String.join(", ", group) + "); marked " + chosen);
        }
        return f;
    }

    /** Files that are not part of the submission: macOS zip leftovers. */
    static boolean isJunk(String path) {
        for (String part : path.split("/")) {
            if (part.equals("__MACOSX") || part.startsWith("._") || part.equals(".DS_Store")) return true;
        }
        return false;
    }

    static String baseName(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    static byte[] readAtMost(InputStream in, int max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) > 0 && out.size() < max) out.write(buffer, 0, n);
        return out.toByteArray();
    }

    /** The source text. Drops the byte-order mark that some Windows editors add, and reads UTF-16 files too. */
    static String decode(byte[] bytes) {
        if (bytes.length >= 2 && ((bytes[0] == (byte) 0xFF && bytes[1] == (byte) 0xFE) || (bytes[0] == (byte) 0xFE && bytes[1] == (byte) 0xFF))) {
            return new String(bytes, StandardCharsets.UTF_16);
        }
        String s = new String(bytes, StandardCharsets.UTF_8);
        return !s.isEmpty() && s.charAt(0) == 0xFEFF ? s.substring(1) : s;   // 0xFEFF: the byte-order mark
    }

    // ======================================================================
    //  Compiling (in memory, whatever the file was called)
    // ======================================================================

    static Compiled compile(String source, Path classDir) throws IOException {
        Compiled result = new Compiled();
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        JavaFileObject unit = new SimpleJavaFileObject(URI.create("string:///" + FILE_NAME), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return source;
            }
        };
        try (StandardJavaFileManager files = javac.getStandardFileManager(diagnostics, Locale.ENGLISH, StandardCharsets.UTF_8)) {
            files.setLocation(StandardLocation.CLASS_OUTPUT, List.of(classDir.toFile()));
            files.setLocation(StandardLocation.CLASS_PATH, List.of(classDir.toFile()));   // see nothing else on the disk
            JavacTask task = (JavacTask) javac.getTask(null, files, diagnostics,
                    List.of("-g", "-proc:none", "-nowarn", "-Xlint:none"), null, List.of(unit));
            try {
                for (CompilationUnitTree u : task.parse()) {
                    if (u.getPackageName() != null) result.packageName = u.getPackageName().toString();
                    for (Tree type : u.getTypeDecls()) {
                        if (type instanceof ClassTree) result.classNames.add(((ClassTree) type).getSimpleName().toString());
                    }
                }
                result.className = result.packageName.isEmpty() ? CLASS_NAME : result.packageName + "." + CLASS_NAME;
                task.generate();
            } catch (RuntimeException | Error e) {
                result.errors.add("the compiler failed: " + oneLine(e.toString()));
            }
        }
        int errorCount = 0;
        for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
            if (d.getKind() != Diagnostic.Kind.ERROR) continue;
            errorCount++;
            if (errorCount <= 10) {
                String where = d.getLineNumber() > 0 ? "line " + d.getLineNumber() + ": " : "";
                result.errors.add(where + oneLine(d.getMessage(Locale.ENGLISH)).replaceAll(" {2,}", " "));
            }
        }
        if (errorCount > 10) result.errors.add("... and " + (errorCount - 10) + " more errors");
        return result;
    }

    // ======================================================================
    //  Running the tests in a separate JVM (the marker's side)
    // ======================================================================

    static final String WORKER_FLAG = "--run-tests";   // internal: starts a test JVM
    static final String TAG = "@@marker@@ ";           // marks the test JVM's messages to the marker
    static final String EXIT = "System.exit";          // the "exception" recorded when the test JVM stops

    /** Makes sure that a test JVM can start, so that a set-up problem shows up once, not once per student. */
    static void checkWorkerJvm() {
        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("marker-");
            JvmRun run = startWorker(workDir, List.of("--ping"), 60_000);
            if (run.lines.contains("READY")) return;
            System.err.println("Could not start a separate JVM to run the tests." + (run.errors.isEmpty() ? "" : " It said: " + run.errors));
        } catch (Exception e) {
            System.err.println("Could not start a separate JVM to run the tests: " + (e.getMessage() != null ? e.getMessage() : e));
        } finally {
            deleteQuietly(workDir);
        }
        System.err.println("Compile the marker with  javac Marker.java  and run it with  java Marker ...");
        System.exit(1);
    }

    /**
     * Runs every test case in a test JVM. If the test JVM stops part-way (System.exit) or a test case
     * runs out of time (an infinite loop), a new test JVM carries on with the test cases that are left.
     */
    static RunResult runTests(Path workDir, Path classDir, String className) throws Exception {
        RunResult result = new RunResult();
        List<Integer> todo = new ArrayList<>();
        for (TestCase t : TESTS) {
            result.outcomes.put(t.index, new TestOutcome());
            todo.add(t.index);
        }
        while (!todo.isEmpty()) {
            String testList = todo.stream().map(String::valueOf).collect(Collectors.joining(","));
            long timeLimit = 30_000 + todo.size() * (TIME_LIMIT_MS + 1_000);
            JvmRun run = startWorker(workDir, List.of(classDir.toString(), className, testList), timeLimit);

            boolean ready = false;
            Set<Integer> started = new HashSet<>();
            Map<Integer, String> lastCall = new HashMap<>();   // test case -> the call it was running most recently
            for (String line : run.lines) {
                String kind = firstWord(line);
                String rest = afterFirstWord(line);
                try {
                    if (kind.equals("READY")) {
                        ready = true;
                    } else if (kind.equals("SETUP")) {
                        result.setupProblem = rest;
                    } else if (kind.equals("START")) {
                        started.add(Integer.parseInt(rest));
                    } else if (kind.equals("RUNNING")) {
                        lastCall.put(Integer.parseInt(firstWord(rest)), afterFirstWord(rest));
                    } else if (kind.equals("DETAIL")) {
                        result.outcomes.get(Integer.parseInt(firstWord(rest))).add(afterFirstWord(rest));
                    } else if (kind.equals("END")) {
                        result.outcomes.get(Integer.parseInt(rest)).ended = true;
                    }
                } catch (RuntimeException e) {
                    // not one of our lines; ignore it
                }
            }
            if (result.setupProblem != null) return result;
            if (!ready) {
                throw new IllegalStateException("the test JVM did not start"
                        + (run.errors.isEmpty() ? "" : ": " + shorten(run.errors, 300)));
            }
            List<Integer> left = new ArrayList<>();
            Integer stopped = null;   // the test case that was running when the test JVM stopped
            for (int i : todo) {
                if (result.outcomes.get(i).ended) continue;
                if (stopped == null && started.contains(i)) {
                    stopped = i;
                } else {
                    left.add(i);
                }
            }
            if (stopped != null) {
                TestOutcome o = result.outcomes.get(stopped);
                String call = lastCall.get(stopped);
                String prefix = call != null ? call + ": " : "";
                if (run.finished) {
                    o.crash(EXIT, prefix + "the test JVM stopped during this call (does the code call System.exit?)");
                } else {
                    String slow = slowHintOf(TESTS.get(stopped), call);
                    o.timeOut(prefix + "did not finish within the time limit" + (slow != null ? slow : " (an infinite loop?)"));
                }
                o.ended = true;
            } else if (left.size() == todo.size()) {   // no progress at all: give up rather than loop forever
                throw new IllegalStateException("the test JVM stopped without finishing a test case"
                        + (run.errors.isEmpty() ? "" : ": " + shorten(run.errors, 300)));
            }
            todo = left;
        }
        return result;
    }

    /** The hint for a check that runs out of time, found by its call; null if it has none. */
    static String slowHintOf(TestCase t, String call) {
        for (Check c : t.checks) {
            if (c.call.equals(call) || oneLine(c.call).equals(call)) return c.slowHint;
        }
        return null;
    }

    /** Starts a test JVM with the given arguments and waits (at most timeLimitMs) for it to finish. */
    static JvmRun startWorker(Path workDir, List<String> args, long timeLimitMs) throws Exception {
        List<String> command = workerCommand();
        command.addAll(args);
        Path out = workDir.resolve("test-jvm-output.txt");
        Path err = workDir.resolve("test-jvm-errors.txt");
        Process process = new ProcessBuilder(command)
                .directory(workDir.toFile())       // files that the student's code writes land in the temporary folder
                .redirectOutput(out.toFile())
                .redirectError(err.toFile())
                .start();
        JvmRun run = new JvmRun();
        run.finished = process.waitFor(timeLimitMs, TimeUnit.MILLISECONDS);
        if (!run.finished) {
            process.destroyForcibly();
            process.waitFor();
        }
        for (String line : readLines(out)) {
            if (line.startsWith(TAG)) run.lines.add(line.substring(TAG.length()));
        }
        run.errors = readLines(err).stream()
                .filter(line -> !line.startsWith("Picked up "))   // JAVA_TOOL_OPTIONS notices
                .collect(Collectors.joining(" ")).trim();
        return run;
    }

    /** The command that starts a new JVM running this marker in test mode. */
    static List<String> workerCommand() throws Exception {
        String java = Paths.get(System.getProperty("java.home"), "bin", isWindows() ? "java.exe" : "java").toString();
        // -XX:-OmitStackTraceInFastThrow: without it, an exception that the same line throws again and again
        // eventually comes without a stack trace, and the marker could no longer tell which method threw it.
        List<String> command = new ArrayList<>(List.of(java, "-Xmx512m", "-XX:+IgnoreUnrecognizedVMOptions",
                "-XX:-OmitStackTraceInFastThrow"));
        CodeSource code = Marker.class.getProtectionDomain().getCodeSource();
        if (code == null || code.getLocation() == null) {   // e.g. "java Marker.java" on JDK 11
            throw new IllegalStateException("cannot tell where the marker's class files are");
        }
        Path self = Paths.get(code.getLocation().toURI());
        if (self.toString().endsWith(".java")) {
            command.add(self.toString());                // the marker was started as: java Marker.java
        } else {
            command.add("-cp");
            command.add(self.toString());                // the folder (or jar) that holds Marker.class
            command.add(Marker.class.getName());
        }
        command.add(WORKER_FLAG);
        return command;
    }

    // ======================================================================
    //  The test JVM
    // ======================================================================

    /** Each test case runs in its own thread with a large stack, so deep (but finite) recursion is fine. */
    static final long TEST_STACK_BYTES = 64L * 1024 * 1024;

    /** The test JVM: loads the student's class, runs the test cases and reports every result to the marker. */
    static void workerMain(String[] args) throws Exception {
        PrintStream toMarker = new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8");
        if (args.length == 2 && args[1].equals("--ping")) {
            toMarker.println(TAG + "READY");
            Runtime.getRuntime().halt(0);
        }
        Path classDir = Paths.get(args[1]);
        String className = args[2];
        List<Integer> tests = new ArrayList<>();
        for (String s : args[3].split(",")) tests.add(Integer.parseInt(s));

        // Hide anything the student's code prints, and give it an empty System.in.
        PrintStream nowhere = new PrintStream(OutputStream.nullOutputStream());
        System.setOut(nowhere);
        System.setErr(nowhere);
        System.setIn(new ByteArrayInputStream(new byte[0]));

        Emitter out = new Emitter(toMarker);
        Student loaded;
        try {
            loaded = new Student(classDir, className);
        } catch (Throwable e) {
            out.line("SETUP could not load the class " + className + " (" + e + ")");
            Runtime.getRuntime().halt(0);
            return;
        }
        Student student = loaded;
        out.line("READY");

        for (int i : tests) {
            TestCase t = TESTS.get(i);
            out.line("START " + i);
            Thread thread = new Thread(null, () -> runTestCase(student, t, out), "test-" + i, TEST_STACK_BYTES);
            thread.setDaemon(true);
            thread.start();
            thread.join(TIME_LIMIT_MS);
            if (thread.isAlive()) {
                Check c = out.lastCheck(i);
                String slow = c == null ? null : c.slowHint;
                out.detail(i, "TIMEOUT", (c == null ? "" : c.call + ": ") + "did not finish within "
                        + seconds(TIME_LIMIT_MS) + (slow != null ? slow : " (an infinite loop?)"));
                out.line("END " + i);
                Runtime.getRuntime().halt(0);   // the marker starts a new test JVM for the test cases that are left
            }
            out.line("END " + i);
        }
        out.line("DONE");
        Runtime.getRuntime().halt(0);   // stop now, even if the student's code started threads of its own
    }

    /** Runs the checks of one test case, reporting each one that goes wrong. Stops at an unexpected exception. */
    static void runTestCase(Student s, TestCase t, Emitter out) {
        String missing = s.missing.get(t.spec);
        if (missing != null) {
            out.detail(t.index, "MISSING", missing);
            return;
        }
        for (Check c : t.checks) {
            out.running(t.index, c);
            try {
                String problem = c.body.run(s);
                if (problem != null) out.detail(t.index, "FAIL", c.call + ": " + problem);
            } catch (StudentException e) {
                Throwable thrown = e.thrown instanceof ExceptionInInitializerError && e.thrown.getCause() != null
                        ? e.thrown.getCause() : e.thrown;
                Spec origin = c.badIndex ? null : originOf(thrown, s.classNames, t.spec);
                if (origin != null) {   // another of the five methods threw it: it does not count against this one
                    out.detail(t.index, "FAIL", c.call + ": " + origin.javaName + "() " + describe(thrown, s.classNames, origin)
                            + e.context + ", while " + t.spec.javaName + "() was calling it" + calledHint(t.spec, origin, thrown)
                            + ". This test case scores 0, but the exception does not count against " + t.spec.javaName
                            + "(): " + origin.javaName + "() is marked by its own test cases.");
                } else {
                    out.detail(t.index, "CRASH", simpleName(thrown) + " " + c.call + ": "
                            + describe(thrown, s.classNames, t.spec) + e.context + hint(t.spec, c, thrown));
                    return;   // the method scores 0 anyway: the other checks would only take time
                }
            } catch (VirtualMachineError e) {   // e.g. OutOfMemoryError just after the student's code ran
                out.detail(t.index, "CRASH", simpleName(e) + " " + c.call + ": threw " + simpleName(e));
                return;
            } catch (Throwable e) {
                out.detail(t.index, "ERROR", c.call + ": the marker could not run this check (" + e + ")");
            }
        }
    }

    /**
     * The method among the five that threw the exception first: the innermost of them in the stack trace.
     * Returns null if that is the tested method itself (or if none of the five is in the stack trace), and
     * for errors such as StackOverflowError, which always count against the tested method.
     */
    static Spec originOf(Throwable thrown, Set<String> studentClasses, Spec tested) {
        if (thrown instanceof VirtualMachineError) return null;
        for (StackTraceElement frame : thrown.getStackTrace()) {
            if (!studentClasses.contains(frame.getClassName())) continue;
            for (Spec spec : Spec.values()) {
                if (spec.javaName.equals(frame.getMethodName())) return spec == tested ? null : spec;
            }
        }
        return null;
    }

    /** A hint added to the report when the student's code throws, for the most common causes. */
    static String hint(Spec spec, Check c, Throwable thrown) {
        if (fromStaticInitializer(thrown)) {
            return " (this happened while Java was setting up the class Sorting: check the starting values of your static fields)";
        }
        if (c.badIndex) {
            return " (insertionPass() must throw an IllegalArgumentException when i is not from 1 to a.length - 1)";
        }
        if (spec == Spec.INSERTION_PASS && thrown.getClass() == IllegalArgumentException.class) {
            return " (an IllegalArgumentException is allowed only when i is not from 1 to a.length - 1, and here i is)";
        }
        if (thrown.getClass() == IllegalArgumentException.class || thrown instanceof NegativeArraySizeException) {
            if (spec == Spec.MERGE_SORT) {
                return " (with mid = a.length / 2, the halves are Arrays.copyOfRange(a, 0, mid) and Arrays.copyOfRange(a, mid, a.length))";
            }
            return " (no method but insertionPass() may throw an IllegalArgumentException)";
        }
        if (thrown instanceof ArrayIndexOutOfBoundsException) {
            switch (spec) {
                case IS_SORTED:
                    return " (if you compare a[i] with a[i + 1], i must stop at a.length - 2; an array can be empty)";
                case INSERTION_PASS:
                case INSERTION_SORT:
                    return " (test j >= 0 before you use a[j]: Java's && stops at the first false, so"
                            + " (j >= 0 && a[j] > key) never reads a[-1])";
                case MERGE:
                    return " (test i < left.length and j < right.length before you use left[i] or right[j]; when one"
                            + " array runs out, copy the rest of the other)";
                case MERGE_SORT:
                    return " (with mid = a.length / 2, the halves are Arrays.copyOfRange(a, 0, mid) and Arrays.copyOfRange(a, mid, a.length))";
                default:
                    return "";
            }
        }
        if (thrown instanceof NullPointerException && spec == Spec.MERGE_SORT) {
            return " (mergeSort() must always return an array, never null: for 0 or 1 elements, return a copy of a)";
        }
        return "";
    }

    /** True if the exception came from a static initializer (a static field's starting value, or a static block). */
    static boolean fromStaticInitializer(Throwable thrown) {
        for (StackTraceElement frame : thrown.getStackTrace()) {
            if (frame.getMethodName().equals("<clinit>")) return true;
        }
        return false;
    }

    /** A hint for an exception that a method the tested method calls threw. */
    static String calledHint(Spec tested, Spec origin, Throwable thrown) {
        if (origin == Spec.INSERTION_PASS && thrown instanceof IllegalArgumentException) {
            return " (does " + tested.javaName + "() call insertionPass(a, i) only for i = 1 to a.length - 1?)";
        }
        if (origin == Spec.MERGE && thrown instanceof NullPointerException) {
            return " (was it given null? " + tested.javaName + "() must always pass merge() two arrays)";
        }
        return "";
    }

    /** One line about an exception from the student's code: its type, the line it came from, and its message. */
    static String describe(Throwable e, Set<String> studentClasses, Spec spec) {
        if (e instanceof ExceptionInInitializerError && e.getCause() != null) e = e.getCause();
        StringBuilder s = new StringBuilder("threw ").append(simpleName(e));
        for (StackTraceElement frame : e.getStackTrace()) {
            if (studentClasses.contains(frame.getClassName()) && frame.getLineNumber() > 0) {
                String method = frame.getMethodName().equals("<clinit>") ? "a static initializer"
                        : frame.getMethodName().equals("<init>") ? "a constructor" : frame.getMethodName();
                s.append(" at line ").append(frame.getLineNumber()).append(" (in ").append(method).append(")");
                break;
            }
        }
        if (e instanceof StackOverflowError) {
            s.append(spec == Spec.MERGE_SORT
                    ? ": infinite recursion? (mergeSort() must stop at an array of 0 or 1 elements, and each half must"
                    + " be shorter than the array)"
                    : ": infinite recursion?");
        } else {
            String message;
            try {
                message = e.getMessage();
            } catch (Throwable ignored) {
                message = null;
            }
            if (message != null) s.append(": ").append(shorten(oneLine(message), 200));
        }
        return s.toString();
    }

    static String simpleName(Throwable e) {
        String name = e.getClass().getSimpleName();
        return name.isEmpty() ? e.getClass().getName() : name;
    }

    // ======================================================================
    //  The student's class, seen through reflection
    // ======================================================================

    static final String RULE_1 = "(Rule 1 in the README: the method headers must not be changed.)";

    static final class Student {
        final Class<?> sortingClass;
        final Set<String> classNames;                                  // the student's classes (for stack traces)
        final Constructor<?> emptyConstructor;                         // Sorting(), or null
        final Map<Spec, Method> members = new EnumMap<>(Spec.class);
        final Map<Spec, String> missing = new EnumMap<>(Spec.class);   // why a method cannot be called

        Student(Path classDir, String className) throws Exception {
            classNames = classNamesIn(classDir);
            // The parent is the platform class loader, so no other Sorting.class on the disk can get in the way.
            URLClassLoader loader = new URLClassLoader(new URL[]{classDir.toUri().toURL()}, ClassLoader.getPlatformClassLoader());
            sortingClass = Class.forName(className, false, loader);

            Constructor<?> empty = null;
            try {
                empty = sortingClass.getDeclaredConstructor();
                empty.setAccessible(true);
            } catch (NoSuchMethodException | LinkageError | RuntimeException e) {
                // only needed if a method was made non-static
            }
            emptyConstructor = empty;

            for (Spec spec : Spec.values()) {
                try {
                    Method m = sortingClass.getDeclaredMethod(spec.javaName, spec.params);
                    m.setAccessible(true);
                    if (m.getReturnType() != spec.returns) {
                        missing.put(spec, "it returns " + m.getReturnType().getSimpleName() + ", but it should return "
                                + spec.returns.getSimpleName() + ": " + spec.header + " " + RULE_1);
                        continue;
                    }
                    if (!Modifier.isStatic(m.getModifiers()) && emptyConstructor == null) {
                        missing.put(spec, spec.title + " should be static; it should be: " + spec.header + " " + RULE_1);
                        continue;
                    }
                    members.put(spec, m);
                } catch (NoSuchMethodException | LinkageError e) {
                    missing.put(spec, "method not found; it should be: " + spec.header + similarMethods(sortingClass, spec));
                }
            }
        }

        /** Calls one of the student's methods (on a new Sorting object, if it was made non-static). */
        Object call(Spec spec, Object... args) throws StudentException {
            Method m = members.get(spec);
            Object target = null;
            if (!Modifier.isStatic(m.getModifiers())) {
                target = create(emptyConstructor, " (in Sorting(), which the marker called because " + spec.javaName + "() is not static)");
            }
            try {
                return m.invoke(target, args);
            } catch (InvocationTargetException e) {
                throw new StudentException(e.getCause() != null ? e.getCause() : e, "");
            } catch (LinkageError e) {          // e.g. the class's static initializer failed
                throw new StudentException(e, "");
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }

        static Object create(Constructor<?> c, String context) throws StudentException {
            try {
                return c.newInstance();
            } catch (InvocationTargetException e) {
                throw new StudentException(e.getCause() != null ? e.getCause() : e, context);
            } catch (LinkageError e) {
                throw new StudentException(e, context);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        /** The names of the classes in classDir, e.g. Sorting and Sorting$Helper. */
        static Set<String> classNamesIn(Path classDir) throws IOException {
            try (Stream<Path> walk = Files.walk(classDir)) {
                return walk.filter(p -> p.toString().endsWith(".class"))
                        .map(p -> slashes(classDir.relativize(p)).replace('/', '.').replaceAll("\\.class$", ""))
                        .collect(Collectors.toSet());
            }
        }

        /** " (found: void insertionSort(int[]))" if the class has methods with a similar name. */
        static String similarMethods(Class<?> cls, Spec spec) {
            List<String> similar = new ArrayList<>();
            try {
                for (Method m : cls.getDeclaredMethods()) {
                    if (m.getName().equalsIgnoreCase(spec.javaName)) {
                        similar.add((Modifier.isStatic(m.getModifiers()) ? "static " : "") + m.getReturnType().getSimpleName() + " "
                                + m.getName() + "(" + Arrays.stream(m.getParameterTypes()).map(Class::getSimpleName).collect(Collectors.joining(", ")) + ")");
                    }
                }
            } catch (LinkageError e) {
                // cannot list the methods; say nothing more
            }
            return similar.isEmpty() ? "" : " (found: " + String.join(", ", similar) + ")";
        }
    }

    /** What the test JVM tells the marker. Every message is one line that starts with TAG. */
    static final class Emitter {
        final PrintStream out;
        final Map<Integer, Check> checks = new ConcurrentHashMap<>();

        Emitter(PrintStream out) {
            this.out = out;
        }

        synchronized void line(String text) {
            out.println(TAG + oneLine(text));
        }

        void running(int test, Check c) {
            checks.put(test, c);
            line("RUNNING " + test + " " + c.call);
        }

        void detail(int test, String kind, String text) {
            line("DETAIL " + test + " " + kind + " " + text);
        }

        Check lastCheck(int test) {
            return checks.get(test);
        }
    }

    // ======================================================================
    //  The reference: the README's algorithms
    // ======================================================================

    static final class Ref {

        static boolean isSorted(int[] a) {
            for (int i = 1; i < a.length; i++) {
                if (a[i - 1] > a[i]) return false;
            }
            return true;
        }

        /** Pass i of insertion sort, as the README describes it. Returns the number of shifts. */
        static int insertionPass(int[] a, int i) {
            int key = a[i];
            int j = i - 1;
            int shifts = 0;
            while (j >= 0 && a[j] > key) {
                a[j + 1] = a[j];
                j--;
                shifts++;
            }
            a[j + 1] = key;
            return shifts;
        }

        /** Insertion sort: passes 1 to a.length - 1. Returns the total number of shifts. O(n) on a sorted array. */
        static int insertionSort(int[] a) {
            int shifts = 0;
            for (int i = 1; i < a.length; i++) shifts += insertionPass(a, i);
            return shifts;
        }

        /** What pass i returns if it also shifts the elements EQUAL to the key: those of a[0..i-1] that are >= a[i]. */
        static int shiftsIfEqualMoved(int[] a, int i) {
            int n = 0;
            for (int j = 0; j < i; j++) {
                if (a[j] >= a[i]) n++;
            }
            return n;
        }

        /** What insertionSort returns if its passes also shift equal elements: the pairs j < k with a[j] >= a[k]. */
        static long shiftsIfEqualMoved(int[] a) {
            long n = 0;
            for (int k = 1; k < a.length; k++) {
                for (int j = 0; j < k; j++) {
                    if (a[j] >= a[k]) n++;
                }
            }
            return n;
        }

        /** Every element of left and right, in ascending order. */
        static int[] merge(int[] left, int[] right) {
            int[] all = Arrays.copyOf(left, left.length + right.length);
            System.arraycopy(right, 0, all, left.length, right.length);
            Arrays.sort(all);
            return all;
        }

        /** A sorted copy of a. */
        static int[] sorted(int[] a) {
            int[] s = a.clone();
            Arrays.sort(s);
            return s;
        }
    }

    // ======================================================================
    //  Small helpers
    // ======================================================================

    /** An array as the report shows it: [5, 2, 4]; a long one is shortened, e.g. [0, 1, 2, ..., 99] (100 elements). */
    static String show(int[] a) {
        if (a == null) return "null";
        if (a.length <= SHOW_ELEMENTS) return Arrays.toString(a);
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < 10; i++) b.append(a[i]).append(", ");
        return b.append("..., ").append(a[a.length - 1]).append("] (").append(count(a.length)).append(")").toString();
    }

    /** A value as the report shows it. */
    static String show(Object value) {
        if (value == null) return "null";
        if (value instanceof int[]) return show((int[]) value);
        String s;
        try {
            s = String.valueOf(value);
        } catch (Throwable e) {
            s = "a " + value.getClass().getSimpleName();
        }
        return shorten(oneLine(s), 300);
    }

    /** "1 element", "300,000 elements". */
    static String count(int n) {
        return String.format(Locale.ROOT, "%,d", n) + (n == 1 ? " element" : " elements");
    }

    /** The student's int result has the expected value. */
    static boolean sameInt(int expected, Object actual) {
        return actual instanceof Integer && (Integer) actual == expected;
    }

    static List<String> readLines(Path file) {
        try {
            return Arrays.asList(new String(Files.readAllBytes(file), StandardCharsets.UTF_8).split("\\R"));
        } catch (IOException e) {
            return List.of();
        }
    }

    static void deleteQuietly(Path dir) {
        if (dir == null) return;
        try (Stream<Path> paths = Files.walk(dir)) {
            for (Path p : paths.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) {
                Files.deleteIfExists(p);
            }
        } catch (IOException | RuntimeException e) {
            // a leftover temporary folder does no harm
        }
    }

    static String oneLine(String s) {
        return s.replaceAll("\\s*\\R\\s*", "; ").trim();
    }

    static String shorten(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "... (" + s.length() + " characters)";
    }

    static String padRight(String s, int width) {
        StringBuilder b = new StringBuilder(s);
        while (b.length() < width) b.append(' ');
        return b.toString();
    }

    static String seconds(long ms) {
        return (ms % 1000 == 0 ? String.valueOf(ms / 1000) : String.valueOf(ms / 1000.0)) + " seconds";
    }

    static String slashes(Path p) {
        return p.toString().replace('\\', '/');
    }

    static String firstWord(String s) {
        int space = s.indexOf(' ');
        return space < 0 ? s : s.substring(0, space);
    }

    static String afterFirstWord(String s) {
        int space = s.indexOf(' ');
        return space < 0 ? "" : s.substring(space + 1);
    }

    static String safeFileName(String id) {
        return id.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    static String csvField(String s) {
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    }

    // ======================================================================
    //  Building blocks
    // ======================================================================

    /** The body of a check: null if it passes, or what went wrong. */
    interface Body {
        String run(Student s) throws StudentException;
    }

    /** One check: a short description of the call (for the report) and the code that runs it. */
    static final class Check {
        final String call;           // e.g. "insertionSort([5, 2, 4, 6, 1, 3])"
        final boolean badIndex;      // insertionPass with an i that is not valid: only an IllegalArgumentException is right
        final String slowHint;       // added to the report if the check runs out of time, or null
        final Body body;

        Check(String call, boolean badIndex, String slowHint, Body body) {
            this.call = call;
            this.badIndex = badIndex;
            this.slowHint = slowHint;
            this.body = body;
        }
    }

    /** One test case: 1 mark, earned only if every check in it is right. */
    static final class TestCase {
        final int index;            // position in TESTS
        final Spec spec;
        final int number;           // 1, 2, ... within its method
        final String description;
        final List<Check> checks;

        TestCase(int index, Spec spec, int number, String description, List<Check> checks) {
            this.index = index;
            this.spec = spec;
            this.number = number;
            this.description = description;
            this.checks = checks;
        }
    }

    /** What happened in one test case, as the marker heard it from the test JVM. */
    static final class TestOutcome {
        final List<String> problems = new ArrayList<>();   // wrong answers, time-outs, a missing method
        final List<String> crashes = new ArrayList<>();    // unexpected exceptions
        String crashName;                                  // the first unexpected exception, e.g. "NullPointerException"
        boolean ended;
        boolean timedOut;
        boolean missing;
        boolean markerError;

        /** kindAndText is "FAIL text", "CRASH ExceptionName text", "TIMEOUT text", "MISSING text" or "ERROR text". */
        void add(String kindAndText) {
            String kind = firstWord(kindAndText);
            String text = afterFirstWord(kindAndText);
            switch (kind) {
                case "CRASH":
                    crash(firstWord(text), afterFirstWord(text));
                    break;
                case "TIMEOUT":
                    timeOut(text);
                    break;
                case "MISSING":
                    missing = true;
                    problems.add(text);
                    break;
                case "ERROR":
                    markerError = true;
                    problems.add("MARKER ERROR: " + text);
                    break;
                default:
                    problems.add(text);
            }
        }

        void crash(String exceptionName, String text) {
            if (crashName == null) crashName = exceptionName;
            crashes.add(text);
        }

        void timeOut(String text) {
            timedOut = true;
            problems.add(text);
        }

        boolean passed() {
            return ended && problems.isEmpty() && crashes.isEmpty();
        }

        String status() {
            if (!crashes.isEmpty()) return "CRASH";
            if (markerError) return "ERROR";
            if (timedOut) return "TIMEOUT";
            if (missing) return "MISSING";
            return passed() ? "PASS" : "FAIL";
        }

        List<String> details() {
            List<String> all = new ArrayList<>(crashes);
            all.addAll(problems);
            return all;
        }
    }

    static final class RunResult {
        final Map<Integer, TestOutcome> outcomes = new HashMap<>();
        String setupProblem;   // set if the student's class cannot be tested at all
    }

    /** What a test JVM printed for the marker. */
    static final class JvmRun {
        final List<String> lines = new ArrayList<>();
        boolean finished;      // false if it was stopped for taking too long
        String errors = "";    // what it printed on stderr
    }

    /** The file chosen for marking. */
    static final class Found {
        final String where;    // how the report names it
        final byte[] bytes;
        final List<String> notes = new ArrayList<>();

        Found(String where, byte[] bytes) {
            this.where = where;
            this.bytes = bytes;
        }
    }

    static final class Compiled {
        final List<String> errors = new ArrayList<>();
        final List<String> classNames = new ArrayList<>();   // the top-level classes in the file
        String packageName = "";
        String className = CLASS_NAME;                       // with the package, if there is one
    }

    /** The marks and the report for one submission. */
    static final class Result {
        final String id;
        final List<String> report = new ArrayList<>();
        final Map<Spec, Integer> marks = new EnumMap<>(Spec.class);
        final Set<String> notes = new LinkedHashSet<>();     // short notes for grades.csv

        Result(String id) {
            this.id = id;
        }

        int total() {
            int sum = 0;
            for (int m : marks.values()) sum += m;
            return sum;
        }
    }

    /** A problem with the submission that makes it score 0 (no Sorting.java, not a zip, ...). */
    static final class Problem extends Exception {
        private static final long serialVersionUID = 1L;
        final String note;

        Problem(String message, String note) {
            super(message);
            this.note = note;
        }
    }

    /** The student's code threw something: always an unexpected exception, unless the check says otherwise. */
    static final class StudentException extends Exception {
        private static final long serialVersionUID = 1L;
        final Throwable thrown;
        final String context;

        StudentException(Throwable thrown, String context) {
            super(thrown);
            this.thrown = thrown;
            this.context = context;
        }
    }
}
