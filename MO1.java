import java.util.Scanner;

/**
 * Bus Buddy: Route and Timetable Planner
 * MODULE 1: Time Complexity and Space Complexity
 *
 * This program measures and compares the cost of different ways of solving Bus Buddy tasks.
 *   Time complexity  = how the number of steps grows as the input size n grows
 *   Space complexity = how much extra memory is needed as n grows
 */
public class BusBuddyModule1 {

    static String[] stops = {"Bachupally", "Miyapur", "KPHB", "Kukatpally", "Ameerpet", "Secunderabad"};
    static int[] departures = buildSorted(31, 360, 30);     // 06:00, 06:30 ... 21:00 (minutes from midnight)
    static int steps = 0;                                   // counts the work done by each algorithm

    // ------------------------------------------------------------------ helpers

    static int[] buildSorted(int n, int first, int every) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = first + i * every;
        return a;
    }

    static String fmt(int minutes) {
        return String.format("%02d:%02d", (minutes / 60) % 24, minutes % 60);
    }

    static int parseTime(String s) {
        String[] p = s.trim().split(":");
        if (p.length != 2) throw new NumberFormatException("bad time");
        int h = Integer.parseInt(p[0].trim());
        int m = Integer.parseInt(p[1].trim());
        if (h < 0 || h > 23 || m < 0 || m > 59) throw new NumberFormatException("bad time");
        return h * 60 + m;
    }

    // ------------------------------------------------------------------ time complexity examples

    /** O(1): reading one array element takes the same time for any array size. */
    static String stopAt(int index) {
        return stops[index];
    }

    /** O(n) time, O(1) space: linear search for a stop name. */
    static int findStop(String name) {
        steps = 0;
        for (int i = 0; i < stops.length; i++) {
            steps++;
            if (stops[i].equalsIgnoreCase(name)) return i;
        }
        return -1;
    }

    /** O(n) time, O(1) space: first bus at or after 'time', checking one departure after another. */
    static int nextBusLinear(int[] a, int time) {
        steps = 0;
        for (int i = 0; i < a.length; i++) {
            steps++;
            if (a[i] >= time) return a[i];
        }
        return -1;
    }

    /** O(log n) time, O(1) space: same answer, but halves the search range every step (array is sorted). */
    static int nextBusBinary(int[] a, int time) {
        steps = 0;
        int lo = 0, hi = a.length - 1, answer = -1;
        while (lo <= hi) {
            steps++;
            int mid = (lo + hi) / 2;
            if (a[mid] >= time) {
                answer = a[mid];
                hi = mid - 1;
            } else {
                lo = mid + 1;
            }
        }
        return answer;
    }

    /** O(n^2) time: every stop paired with every other stop (nested loops). */
    static void allStopPairs() {
        int count = 0;
        System.out.println("\nAll possible journeys (from -> to):");
        for (int i = 0; i < stops.length; i++) {
            for (int j = 0; j < stops.length; j++) {
                if (i == j) continue;
                count++;
                System.out.println("  " + count + ". " + stops[i] + " -> " + stops[j]);
            }
        }
        System.out.println("Journeys: " + count + " for " + stops.length + " stops (n * (n - 1), grows like n^2).");
    }

    // ------------------------------------------------------------------ space complexity examples

    /** O(1) extra space: swaps elements inside the same array using one temporary variable. */
    static void reverseInPlace(String[] a) {
        for (int i = 0, j = a.length - 1; i < j; i++, j--) {
            String temp = a[i];
            a[i] = a[j];
            a[j] = temp;
        }
    }

    /** O(n) extra space: builds a second array of the same size. */
    static String[] reverseWithCopy(String[] a) {
        String[] b = new String[a.length];
        for (int i = 0; i < a.length; i++) b[i] = a[a.length - 1 - i];
        return b;
    }

    // ------------------------------------------------------------------ menu actions

    static void searchStopDemo(String name) {
        int idx = findStop(name);
        if (idx >= 0) System.out.println("Found '" + stopAt(idx) + "' at position " + idx);
        else System.out.println("Stop not found.");
        System.out.println("Linear search steps: " + steps + " (worst case = number of stops = " + stops.length + ")");
    }

    static void nextBusCompare(int time) {
        int lin = nextBusLinear(departures, time);
        int linSteps = steps;
        int bin = nextBusBinary(departures, time);
        int binSteps = steps;
        System.out.println("Departures in the timetable: " + departures.length);
        System.out.println("Linear search : next bus " + (lin < 0 ? "none" : fmt(lin)) + " in " + linSteps + " steps");
        System.out.println("Binary search : next bus " + (bin < 0 ? "none" : fmt(bin)) + " in " + binSteps + " steps");
    }

    static void growthDemo() {
        int[] sizes = {1000, 100000, 1000000};
        System.out.println("\nWorst case: searching for the LAST departure in a sorted array");
        System.out.printf("%-10s %-14s %-14s %-17s %-17s%n", "n", "linear steps", "binary steps", "linear time(ns)", "binary time(ns)");
        for (int n : sizes) {
            int[] a = buildSorted(n, 0, 1);
            int target = a[n - 1];

            long t0 = System.nanoTime();
            nextBusLinear(a, target);
            long t1 = System.nanoTime();
            int linSteps = steps;

            long t2 = System.nanoTime();
            nextBusBinary(a, target);
            long t3 = System.nanoTime();
            int binSteps = steps;

            System.out.printf("%-10d %-14d %-14d %-17d %-17d%n", n, linSteps, binSteps, t1 - t0, t3 - t2);
        }
        System.out.println("When n grows 1000 times, linear steps grow 1000 times but binary steps only a little.");
        System.out.println("(Times in nanoseconds are approximate and change from run to run.)");
    }

    static void spaceDemo() {
        String[] original = stops.clone();          // clone only so the demo does not change 'stops'
        System.out.println("\nOriginal      : " + String.join(", ", original));

        String[] copy = reverseWithCopy(original);
        System.out.println("Reverse (copy): " + String.join(", ", copy));
        System.out.println("  extra memory: a new array of " + copy.length + " elements -> O(n) space");

        reverseInPlace(original);
        System.out.println("Reverse (swap): " + String.join(", ", original));
        System.out.println("  extra memory: 1 temporary variable -> O(1) space");
    }

    static void complexityTable() {
        System.out.println("\nComplexity of Bus Buddy operations (n = number of items)");
        System.out.printf("%-38s %-12s %-10s%n", "Operation", "Time", "Space");
        System.out.printf("%-38s %-12s %-10s%n", "Read stop at an index", "O(1)", "O(1)");
        System.out.printf("%-38s %-12s %-10s%n", "Find a stop (linear search)", "O(n)", "O(1)");
        System.out.printf("%-38s %-12s %-10s%n", "Next bus (linear search)", "O(n)", "O(1)");
        System.out.printf("%-38s %-12s %-10s%n", "Next bus (binary search)", "O(log n)", "O(1)");
        System.out.printf("%-38s %-12s %-10s%n", "All stop pairs (nested loops)", "O(n^2)", "O(1)");
        System.out.printf("%-38s %-12s %-10s%n", "Reverse stops using a copy", "O(n)", "O(n)");
        System.out.printf("%-38s %-12s %-10s%n", "Reverse stops in place", "O(n)", "O(1)");
    }

    // ------------------------------------------------------------------ main menu

    static String ask(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.hasNextLine() ? sc.nextLine() : "";
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("=== Bus Buddy - Module 1: Time and Space Complexity ===");

        while (true) {
            System.out.println("\n1. Find a stop (linear search, O(n))");
            System.out.println("2. Next bus: linear vs binary search");
            System.out.println("3. Growth demo for large timetables");
            System.out.println("4. All stop pairs (nested loops, O(n^2))");
            System.out.println("5. Space demo: reverse with copy vs in place");
            System.out.println("6. Complexity table");
            System.out.println("0. Exit");
            if (!sc.hasNextLine()) return;
            String choice = ask(sc, "Choose an option: ").trim();

            try {
                switch (choice) {
                    case "1":
                        System.out.println("Stops: " + String.join(", ", stops));
                        searchStopDemo(ask(sc, "Stop name: ").trim());
                        break;
                    case "2":
                        nextBusCompare(parseTime(ask(sc, "Time (HH:mm): ")));
                        break;
                    case "3":
                        growthDemo();
                        break;
                    case "4":
                        allStopPairs();
                        break;
                    case "5":
                        spaceDemo();
                        break;
                    case "6":
                        complexityTable();
                        break;
                    case "0":
                        System.out.println("Thank you for using Bus Buddy!");
                        return;
                    default:
                        System.out.println("Please choose a number from the menu.");
                }
            } catch (RuntimeException e) {
                System.out.println("Invalid input. Please use the format HH:mm, for example 08:30.");
            }
        }
    }
}
