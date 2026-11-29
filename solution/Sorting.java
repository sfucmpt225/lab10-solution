/*
 * Assignment: Insertion Sort and Merge Sort (ADS101): SOLUTION
 *
 * The reference solution, for markers only: do not give it to students.
 * It scores 40 / 40 with Marker.java:   java Marker solution/Sorting.java
 */
import java.util.Arrays;

public class Sorting {

    /**
     * Returns true if a is sorted in ascending order: a[0] <= a[1] <= ... <=
     * a[a.length - 1]. Repeated values are allowed. Does not change a.
     */
    public static boolean isSorted(int[] a) {
        for (int i = 1; i < a.length; i++) {
            if (a[i - 1] > a[i]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Pass i of insertion sort: a[0..i-1] is sorted; inserts key = a[i] into
     * it, shifting every element greater than key one place to the right.
     * Returns the number of shifts.
     *
     * @throws IllegalArgumentException if i < 1 or i >= a.length
     */
    public static int insertionPass(int[] a, int i) {
        if (i < 1 || i >= a.length) {
            throw new IllegalArgumentException("i must be from 1 to a.length - 1 (" + (a.length - 1) + "), not " + i);
        }
        int key = a[i];
        int j = i - 1;
        int shifts = 0;
        while (j >= 0 && a[j] > key) {   // only greater elements move, so equal values keep their order
            a[j + 1] = a[j];
            j--;
            shifts++;
        }
        a[j + 1] = key;
        return shifts;
    }

    /**
     * Sorts a in ascending order with insertion sort (passes 1 to
     * a.length - 1). Returns the total number of shifts.
     */
    public static int insertionSort(int[] a) {
        int shifts = 0;
        for (int i = 1; i < a.length; i++) {
            shifts += insertionPass(a, i);
        }
        return shifts;
    }

    /**
     * Merges two sorted arrays into a new sorted array. Does not change left
     * or right.
     */
    public static int[] merge(int[] left, int[] right) {
        int[] result = new int[left.length + right.length];
        int i = 0;
        int j = 0;
        int k = 0;
        while (i < left.length && j < right.length) {
            if (left[i] <= right[j]) {   // on a tie, take from left first (this keeps merge sort stable)
                result[k++] = left[i++];
            } else {
                result[k++] = right[j++];
            }
        }
        while (i < left.length) {
            result[k++] = left[i++];
        }
        while (j < right.length) {
            result[k++] = right[j++];
        }
        return result;
    }

    /**
     * Returns a new array with the elements of a in ascending order, sorted
     * with merge sort. Does not change a.
     */
    public static int[] mergeSort(int[] a) {
        if (a.length <= 1) {
            return Arrays.copyOf(a, a.length);
        }
        int mid = a.length / 2;
        int[] left = mergeSort(Arrays.copyOfRange(a, 0, mid));
        int[] right = mergeSort(Arrays.copyOfRange(a, mid, a.length));
        return merge(left, right);
    }
}
