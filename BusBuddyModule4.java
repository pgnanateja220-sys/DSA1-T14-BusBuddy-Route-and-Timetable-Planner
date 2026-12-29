import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Scanner;
import java.util.function.IntPredicate;

/**
 * Bus Buddy: Route and Timetable Planner
 * CO4 (M4 Searching): Binary search and its invariants, and binary search on the answer
 *
 * WEEK 8 - Binary search and its invariants
 *   - Template A: closed range [lo, hi], exact match         (options 1)
 *   - Template B: half-open range [lo, hi), lower/upper bound (option 2)
 *   - Overflow-safe middle: mid = lo + (hi - lo) / 2
 *   - Binary search WITHOUT a plain sorted array: rotated array, peak, first bad version (predicate),
 *     sorted matrix                                           (options 3 to 6)
 *   - Choosing a search strategy for a workload               (option 11)
 *
 * WEEK 9 - Binary search on the answer (monotone yes/no test)
 *   - Smallest x that works (minimise): hi = mid / lo = mid + 1     (options 7, 8)
 *   - Largest x that works (maximise): round mid UP, lo = mid       (option 9)
 *   - Greedy feasibility checks, counting instead of sorting        (options 7 to 10)
 */
public class BusBuddyCO4 {

    // ------------------------------------------------------------------ data

    static final String[] ROUTE_ID = {"101", "202", "303"};
    static final String[][] ROUTE_STOPS = {
            {"Bachupally", "Miyapur", "KPHB", "Kukatpally", "Ameerpet"},
            {"Miyapur", "Ameerpet", "Secunderabad"},
            {"Gandimaisamma", "Bachupally", "JNTU", "Kukatpally"}};
    static final int[][] GAPS = {{10, 12, 8, 15}, {20, 25}, {12, 10, 8}};
    static final int[] FIRST = {360, 375, 390};
    static final int[] LAST = {1260, 1260, 1200};
    static final int[] EVERY = {30, 45, 40};

    static int offset(int r, int i) {
        int sum = 0;
        for (int k = 0; k < i; k++) sum += GAPS[r][k];
        return sum;
    }

    static int departureCount(int r) {
        return (LAST[r] - FIRST[r]) / EVERY[r] + 1;
    }

    /** Sorted timetable used by the demos: route 101 from Bachupally, 06:00 to 21:00 every 30 minutes. */
    static int[] timetable = buildTimetable(0);

    static int[] buildTimetable(int r) {
        int[] a = new int[departureCount(r)];
        for (int k = 0; k < a.length; k++) a[k] = FIRST[r] + k * EVERY[r];
        return a;
    }

    // ------------------------------------------------------------------ helpers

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

    static String ask(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.hasNextLine() ? sc.nextLine() : "";
    }

    /** Reads comma-separated whole numbers. A blank line uses the sample values. */
    static int[] readInts(Scanner sc, String prompt, String sample) {
        String line = ask(sc, prompt).trim();
        if (line.length() == 0) line = sample;
        String[] parts = line.split(",");
        int[] a = new int[parts.length];
        for (int i = 0; i < parts.length; i++) a[i] = Integer.parseInt(parts[i].trim());
        return a;
    }

    static String findStopName(String input) {
        for (String[] route : ROUTE_STOPS) {
            for (String s : route) {
                if (s.equalsIgnoreCase(input.trim())) return s;
            }
        }
        return null;
    }

    // ================================================================== WEEK 8: binary search and invariants

    /**
     * Template A: closed range [lo, hi], looking for one exact value.
     * Invariant: if t is present, it lies in a[lo..hi]. Every branch removes mid, so the range always shrinks.
     */
    static int exactSearch(int[] a, int t, boolean trace) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            int mid = lo + (hi - lo) / 2;                    // cannot overflow, unlike (lo + hi) / 2
            if (trace) System.out.printf("  lo=%d hi=%d mid=%d  a[mid]=%s%n", lo, hi, mid, fmt(a[mid]));
            if (a[mid] == t) return mid;
            if (a[mid] < t) lo = mid + 1;
            else hi = mid - 1;
        }
        return -1;                                           // empty range; lo is where t would be inserted
    }

    /**
     * Template B: half-open range [lo, hi). Returns the first index whose value is >= t (n if none).
     * Invariant: a[0..lo) < t and a[hi..n) >= t.
     */
    static int lowerBound(int[] a, int t, boolean trace) {
        int lo = 0, hi = a.length;
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (trace) {
                System.out.printf("  [lo=%d, hi=%d) mid=%d a[mid]=%s %s t -> %s%n", lo, hi, mid, fmt(a[mid]),
                        a[mid] < t ? "<" : ">=", a[mid] < t ? "lo = mid + 1" : "hi = mid");
            }
            if (a[mid] < t) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }

    /** First index whose value is > t. Same template, only the test changes. */
    static int upperBound(int[] a, int t) {
        int lo = 0, hi = a.length;
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (a[mid] <= t) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }

    /** Rotated sorted array: the minimum is where the order breaks. Compare a[mid] with a[hi]. */
    static int rotatedMinIndex(int[] a) {
        int lo = 0, hi = a.length - 1;
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (a[mid] > a[hi]) lo = mid + 1;                // the drop is to the right of mid
            else hi = mid;
        }
        return lo;
    }

    /** Rotated sorted array: one half around mid is always sorted; check whether t lies in that half. */
    static int rotatedSearch(int[] a, int t) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            int mid = lo + (hi - lo) / 2;
            if (a[mid] == t) return mid;
            if (a[lo] <= a[mid]) {                           // left half is sorted
                if (a[lo] <= t && t < a[mid]) hi = mid - 1;
                else lo = mid + 1;
            } else {                                         // right half is sorted
                if (a[mid] < t && t <= a[hi]) lo = mid + 1;
                else hi = mid - 1;
            }
        }
        return -1;
    }

    /** Peak: if the array climbs at mid, a peak must exist to the right. */
    static int peakIndex(int[] a) {
        int lo = 0, hi = a.length - 1;
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (a[mid] < a[mid + 1]) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }

    /** "First bad version": the test is false...false, true...true, so find the first true. */
    static int firstTrue(int n, IntPredicate test) {
        int lo = 0, hi = n;
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (test.test(mid)) hi = mid;
            else lo = mid + 1;
        }
        return lo;
    }

    /** Sorted matrix whose rows continue one another: treat it as one list with flat index r * cols + c. */
    static int[] searchMatrix(int[][] m, int n, int cols, int t) {
        int lo = 0, hi = n - 1;
        while (lo <= hi) {
            int mid = lo + (hi - lo) / 2;
            int v = m[mid / cols][mid % cols];
            if (v == t) return new int[]{mid / cols, mid % cols};
            if (v < t) lo = mid + 1;
            else hi = mid - 1;
        }
        return null;
    }

    // ------------------------------------------------------------------ Week 8 menu actions

    static void doExactSearch(Scanner sc) {
        System.out.println("Timetable: route 101 from Bachupally, " + timetable.length + " buses, "
                + fmt(timetable[0]) + " to " + fmt(timetable[timetable.length - 1]));
        int t = parseTime(ask(sc, "Is there a bus at (HH:mm): "));
        System.out.println("Template A, closed range [lo, hi]. Invariant: if the bus exists, it is in a[lo..hi].");
        int idx = exactSearch(timetable, t, true);
        System.out.println(idx >= 0 ? "Found: the " + fmt(t) + " bus is bus number " + (idx + 1)
                : "No bus leaves exactly at " + fmt(t) + ".");
    }

    static void doLowerBound(Scanner sc) {
        int t = parseTime(ask(sc, "Leave at or after (HH:mm): "));
        System.out.println("Template B, half-open [lo, hi). Invariant: a[0..lo) < t and a[hi..n) >= t.");
        int idx = lowerBound(timetable, t, true);
        if (idx == timetable.length) System.out.println("No more buses today after " + fmt(t) + ".");
        else System.out.println("Next bus: " + fmt(timetable[idx]) + " (wait " + (timetable[idx] - t) + " min)");

        int to = parseTime(ask(sc, "Count the buses until (HH:mm): "));
        if (to < t) {
            System.out.println("The end time must not be earlier than the start time.");
            return;
        }
        int count = upperBound(timetable, to) - lowerBound(timetable, t, false);   // upper bound - lower bound
        System.out.println("Buses from " + fmt(t) + " to " + fmt(to) + ": " + count
                + "  (upperBound - lowerBound, two searches, O(log n))");
    }

    static void doRotated(Scanner sc) {
        int shift = 12;
        int[] rot = new int[timetable.length];
        for (int i = 0; i < rot.length; i++) rot[i] = timetable[(i + shift) % timetable.length];
        System.out.println("The day's log is stored as a circle that starts at " + fmt(rot[0]) + ":");
        StringBuilder sb = new StringBuilder();
        for (int v : rot) sb.append(fmt(v)).append(' ');
        System.out.println("  " + sb.toString().trim());
        int mi = rotatedMinIndex(rot);
        System.out.println("First bus of the day (minimum) is at index " + mi + ": " + fmt(rot[mi]));
        int t = parseTime(ask(sc, "Search for a bus at (HH:mm): "));
        int idx = rotatedSearch(rot, t);
        System.out.println(idx >= 0 ? "Found at index " + idx + " of the stored log." : "No bus at " + fmt(t) + ".");
    }

    static void doPeak(Scanner sc) {
        int[] load = readInts(sc, "Passengers at each stop of route 101 (comma separated, blank = 18,42,65,51,30): ",
                "18,42,65,51,30");
        int p = peakIndex(load);
        String[] names = ROUTE_STOPS[0];
        String where = load.length == names.length ? names[p] : "position " + (p + 1);
        System.out.println("Busiest stop: " + where + " with " + load[p] + " passengers (found without checking every stop).");
    }

    static void doFirstDelayed(Scanner sc) {
        final int[] delay = {0, 0, 1, 2, 2, 4, 6, 9, 12, 15, 18, 22};     // grows as traffic builds up
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < delay.length; i++) sb.append(fmt(timetable[i])).append("=").append(delay[i]).append("min  ");
        System.out.println("Delay of each morning bus: " + sb.toString().trim());
        final int limit = Integer.parseInt(ask(sc, "A bus counts as delayed when it is late by at least (minutes): ").trim());
        int idx = firstTrue(delay.length, i -> delay[i] >= limit);
        if (idx == delay.length) System.out.println("No bus is delayed that much.");
        else System.out.println("First delayed bus: " + fmt(timetable[idx]) + " (late by " + delay[idx] + " min)");
    }

    static void doMatrix(Scanner sc) {
        int cols = 4, n = timetable.length, rows = (n + cols - 1) / cols;
        int[][] m = new int[rows][cols];
        for (int i = 0; i < n; i++) m[i / cols][i % cols] = timetable[i];
        System.out.println("Timetable as a matrix (each row continues the previous one):");
        for (int r = 0; r < rows; r++) {
            StringBuilder sb = new StringBuilder();
            for (int c = 0; c < cols && r * cols + c < n; c++) sb.append(fmt(m[r][c])).append("  ");
            System.out.println("  row " + r + ": " + sb.toString().trim());
        }
        int t = parseTime(ask(sc, "Search for a bus at (HH:mm): "));
        int[] pos = searchMatrix(m, n, cols, t);
        System.out.println(pos == null ? "No bus at " + fmt(t) + "."
                : "Found at row " + pos[0] + ", column " + pos[1] + " (flat index " + (pos[0] * cols + pos[1]) + ").");
    }

    // ================================================================== WEEK 9: binary search on the answer

    /** Greedy feasibility: groups board in order; start a new trip when the next group does not fit. */
    static int tripsNeeded(int[] groups, int capacity) {
        int trips = 1, load = 0;
        for (int g : groups) {
            if (load + g > capacity) {
                trips++;
                load = 0;
            }
            load += g;
        }
        return trips;
    }

    /** Smallest capacity that carries all groups, in order, within maxTrips trips. Answer range [max, sum]. */
    static int minCapacity(int[] groups, int maxTrips) {
        int lo = 0, hi = 0;
        for (int g : groups) {
            lo = Math.max(lo, g);
            hi += g;
        }
        System.out.println("Answer range: capacity " + lo + " to " + hi + "  (feasible is no...no, yes...yes)");
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            int trips = tripsNeeded(groups, mid);
            boolean ok = trips <= maxTrips;
            System.out.printf("  capacity %d -> %d trips -> %s%n", mid, trips, ok ? "feasible: hi = mid" : "not feasible: lo = mid + 1");
            if (ok) hi = mid;
            else lo = mid + 1;
        }
        return lo;
    }

    static long tripsToClear(int[] waiting, int capacity) {
        long trips = 0;
        for (int w : waiting) trips += (w + capacity - 1) / capacity;       // ceil(w / capacity)
        return trips;
    }

    /** Smallest bus size so that every stop's queue is cleared within maxTrips trips in total. */
    static int minSeats(int[] waiting, int maxTrips) {
        int lo = 1, hi = 1;
        for (int w : waiting) hi = Math.max(hi, w);
        System.out.println("Answer range: seats " + lo + " to " + hi);
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            long trips = tripsToClear(waiting, mid);
            boolean ok = trips <= maxTrips;
            System.out.printf("  %d seats -> %d trips -> %s%n", mid, trips, ok ? "feasible: hi = mid" : "not feasible: lo = mid + 1");
            if (ok) hi = mid;
            else lo = mid + 1;
        }
        return lo;
    }

    /** Greedy check: can m stops be placed so that every two chosen stops are at least 'gap' apart? */
    static boolean canPlace(int[] pos, int m, int gap) {
        int count = 1, last = pos[0];
        for (int i = 1; i < pos.length; i++) {
            if (pos[i] - last >= gap) {
                count++;
                last = pos[i];
            }
        }
        return count >= m;
    }

    /** Largest possible minimum distance between m chosen stops. Feasible is yes...no, so round mid UP. */
    static int maxMinGap(int[] pos, int m) {
        int lo = 1, hi = pos[pos.length - 1] - pos[0];
        System.out.println("Answer range: gap " + lo + " to " + hi + " km  (feasible is yes...yes, no...no)");
        while (lo < hi) {
            int mid = lo + (hi - lo + 1) / 2;                 // round up, otherwise lo = mid never ends
            boolean ok = canPlace(pos, m, mid);
            System.out.printf("  gap %d km -> %s%n", mid, ok ? "possible: lo = mid" : "not possible: hi = mid - 1");
            if (ok) lo = mid;
            else hi = mid - 1;
        }
        return lo;
    }

    // k-th earliest bus at a stop: count buses up to a time instead of merging and sorting all the times.

    static int seriesCount = 0;
    static int[] sFirst = new int[40], sEvery = new int[40], sCount = new int[40];

    static void addSeries(int first, int every, int count) {
        sFirst[seriesCount] = first;
        sEvery[seriesCount] = every;
        sCount[seriesCount] = count;
        seriesCount++;
    }

    static void loadSeries(String stop) {
        seriesCount = 0;
        for (int r = 0; r < ROUTE_STOPS.length; r++) {
            int len = ROUTE_STOPS[r].length, total = offset(r, len - 1);
            for (int i = 0; i < len; i++) {
                if (!ROUTE_STOPS[r][i].equalsIgnoreCase(stop)) continue;
                if (i < len - 1) addSeries(FIRST[r] + offset(r, i), EVERY[r], departureCount(r));          // outward buses
                if (i > 0) addSeries(FIRST[r] + total - offset(r, i), EVERY[r], departureCount(r));        // return buses
            }
        }
    }

    /** How many buses have left by time t. Uses arithmetic, no sorting. */
    static int busesUpTo(int t) {
        int c = 0;
        for (int s = 0; s < seriesCount; s++) {
            if (t >= sFirst[s]) c += Math.min(sCount[s], (t - sFirst[s]) / sEvery[s] + 1);
        }
        return c;
    }

    /** Smallest time t with busesUpTo(t) >= k. */
    static int kthBusTime(int k) {
        int lo = 0, hi = 1500;
        System.out.println("Answer range: time " + fmt(lo) + " to " + fmt(hi));
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            int c = busesUpTo(mid);
            System.out.printf("  by %s -> %d buses -> %s%n", fmt(mid), c, c >= k ? "enough: hi = mid" : "not enough: lo = mid + 1");
            if (c >= k) hi = mid;
            else lo = mid + 1;
        }
        return lo;
    }

    // ------------------------------------------------------------------ Week 9 menu actions

    static void doMinCapacity(Scanner sc) {
        int[] groups = readInts(sc, "Passenger groups in boarding order (comma separated, blank = 1,2,3,4,5,6,7,8,9,10): ",
                "1,2,3,4,5,6,7,8,9,10");
        int trips = Integer.parseInt(ask(sc, "Maximum number of bus trips (blank not allowed, for example 5): ").trim());
        for (int g : groups) if (g < 1) { System.out.println("Group sizes must be at least 1."); return; }
        if (trips < 1) { System.out.println("Trips must be at least 1."); return; }
        int cap = minCapacity(groups, trips);
        System.out.println("Smallest bus capacity: " + cap + " seats (" + tripsNeeded(groups, cap) + " trips needed)");
    }

    static void doMinSeats(Scanner sc) {
        int[] waiting = readInts(sc, "Passengers waiting at each stop (comma separated, blank = 30,11,23,4,20): ",
                "30,11,23,4,20");
        int trips = Integer.parseInt(ask(sc, "Total trips available (for example 6): ").trim());
        for (int w : waiting) if (w < 1) { System.out.println("Each stop needs at least 1 waiting passenger."); return; }
        if (trips < waiting.length) {
            System.out.println("Impossible: every stop needs at least one trip, so you need at least " + waiting.length + " trips.");
            return;
        }
        int seats = minSeats(waiting, trips);
        System.out.println("Smallest bus size: " + seats + " seats (" + tripsToClear(waiting, seats) + " trips used)");
    }

    static void doMaxGap(Scanner sc) {
        int[] pos = readInts(sc, "Candidate stop positions in km (comma separated, blank = 1,2,3,4,7): ", "1,2,3,4,7");
        int m = Integer.parseInt(ask(sc, "How many stops to build (for example 3): ").trim());
        Arrays.sort(pos);
        for (int i = 1; i < pos.length; i++) {
            if (pos[i] == pos[i - 1]) { System.out.println("Positions must all be different."); return; }
        }
        if (m < 2 || m > pos.length) {
            System.out.println("Choose between 2 and " + pos.length + " stops.");
            return;
        }
        int gap = maxMinGap(pos, m);
        System.out.println("Largest possible minimum gap between stops: " + gap + " km");
    }

    static void doKthBus(Scanner sc) {
        String stop = findStopName(ask(sc, "Stop name (for example Miyapur): "));
        if (stop == null) {
            System.out.println("Unknown stop.");
            return;
        }
        loadSeries(stop);
        int total = busesUpTo(1500);
        System.out.println(stop + " has " + total + " buses today from " + seriesCount + " route directions.");
        int k = Integer.parseInt(ask(sc, "Which bus of the day do you want (k-th earliest, 1 to " + total + "): ").trim());
        if (k < 1 || k > total) {
            System.out.println("k must be between 1 and " + total + ".");
            return;
        }
        int t = kthBusTime(k);
        System.out.println("Bus number " + k + " at " + stop + " leaves at " + fmt(t));
    }

    // ------------------------------------------------------------------ choosing a strategy for a workload

    static int steps = 0;

    static boolean binaryContains(int[] a, int x) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            steps++;
            int mid = lo + (hi - lo) / 2;
            if (a[mid] == x) return true;
            if (a[mid] < x) lo = mid + 1;
            else hi = mid - 1;
        }
        return false;
    }

    static void doStrategies(Scanner sc) {
        String nIn = ask(sc, "Number of timetable entries n (blank = 100000): ").trim();
        String qIn = ask(sc, "Number of passenger queries q (blank = 20): ").trim();
        int n = nIn.length() == 0 ? 100000 : Integer.parseInt(nIn);
        int q = qIn.length() == 0 ? 20 : Integer.parseInt(qIn);
        if (n < 1 || n > 1000000 || q < 1 || q > 1000000) {
            System.out.println("Use n and q between 1 and 1,000,000.");
            return;
        }
        double log = Math.log(n) / Math.log(2);
        long linear = (long) q * n;
        long sortBinary = Math.round(n * log + q * log);
        long hash = (long) n + q;

        System.out.println("\nWork for q = " + q + " membership queries over n = " + n + " values:");
        System.out.printf("  %-44s %,15d%n", "linear scan per query:  q * n", linear);
        System.out.printf("  %-44s %,15d%n", "sort once + binary search:  n log n + q log n", sortBinary);
        System.out.printf("  %-44s %,15d%n", "hash set (exact match only):  n + q", hash);
        String best = hash <= sortBinary && hash <= linear ? "hash set" : sortBinary <= linear ? "sort + binary search" : "linear scan";
        System.out.println("Cheapest by the formulas: " + best);
        System.out.println("(Range questions such as 'how many buses between a and b?' need the sorted array; a hash set cannot answer them.)");

        int[] a = new int[n];                                    // sorted even numbers
        for (int i = 0; i < n; i++) a[i] = 2 * i;
        Random rnd = new Random(42);
        int[] queries = new int[q];
        for (int i = 0; i < q; i++) queries[i] = rnd.nextInt(2 * n);

        steps = 0;
        int hitsBinary = 0;
        for (int x : queries) if (binaryContains(a, x)) hitsBinary++;
        System.out.println("\nMeasured: binary search used " + steps + " comparisons and found " + hitsBinary + " of the queries.");

        if ((long) n * q <= 50000000L) {
            long lin = 0;
            int hitsLinear = 0;
            for (int x : queries) {
                for (int i = 0; i < n; i++) {
                    lin++;
                    if (a[i] == x) { hitsLinear++; break; }
                }
            }
            System.out.println("Measured: linear scan used " + lin + " comparisons and found " + hitsLinear + " of the queries.");
        } else {
            System.out.println("Linear scan not run: n * q is too large to wait for.");
        }
        HashSet<Integer> set = new HashSet<>();
        for (int v : a) set.add(v);
        int hitsHash = 0;
        for (int x : queries) if (set.contains(x)) hitsHash++;
        System.out.println("Measured: hash set found " + hitsHash + " of the queries after " + (n + q) + " operations.");
    }

    static void complexityTable() {
        System.out.println("\nComplexity of the CO4 searches");
        System.out.printf("%-48s %-22s %-8s%n", "Search", "Time", "Space");
        System.out.printf("%-48s %-22s %-8s%n", "Exact search, lower/upper bound, range count", "O(log n)", "O(1)");
        System.out.printf("%-48s %-22s %-8s%n", "Rotated array: minimum or search", "O(log n)", "O(1)");
        System.out.printf("%-48s %-22s %-8s%n", "Peak finding, first bad version (predicate)", "O(log n)", "O(1)");
        System.out.printf("%-48s %-22s %-8s%n", "Sorted matrix with R rows and C columns", "O(log(R * C))", "O(1)");
        System.out.printf("%-48s %-22s %-8s%n", "Answer search (n items, range size X)", "O(n * log X)", "O(1)");
        System.out.printf("%-48s %-22s %-8s%n", "k-th earliest bus (s series, range size X)", "O(s * log X)", "O(1)");
        System.out.printf("%-48s %-22s %-8s%n", "Linear scan for q queries", "O(q * n)", "O(1)");
        System.out.printf("%-48s %-22s %-8s%n", "Sort once + binary search for q queries", "O(n log n + q log n)", "O(1)");
        System.out.printf("%-48s %-22s %-8s%n", "Hash set for q queries", "O(n + q)", "O(n)");
    }

    // ------------------------------------------------------------------ main menu

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("=== Bus Buddy - CO4: Binary Search and Invariants, Binary Search on the Answer ===");

        while (true) {
            System.out.println("\n-- Week 8: binary search and its invariants --");
            System.out.println("1. Is there a bus at this time? (Template A, exact match)");
            System.out.println("2. Next bus and bus count in a time range (Template B, lower/upper bound)");
            System.out.println("3. Rotated timetable: first bus and search");
            System.out.println("4. Busiest stop on a route (peak finding)");
            System.out.println("5. First delayed bus (first true of a yes/no test)");
            System.out.println("6. Search a timetable matrix (2-D)");
            System.out.println("-- Week 9: binary search on the answer --");
            System.out.println("7. Smallest bus capacity for D trips (minimise)");
            System.out.println("8. Smallest bus size to clear all stops (minimise)");
            System.out.println("9. Largest minimum gap between new stops (maximise)");
            System.out.println("10. k-th earliest bus at a stop (counting instead of sorting)");
            System.out.println("-- Strategy and complexity --");
            System.out.println("11. Choosing a search strategy for a workload");
            System.out.println("12. Complexity table");
            System.out.println("0. Exit");
            if (!sc.hasNextLine()) return;
            String choice = ask(sc, "Choose an option: ").trim();

            try {
                switch (choice) {
                    case "1": doExactSearch(sc); break;
                    case "2": doLowerBound(sc); break;
                    case "3": doRotated(sc); break;
                    case "4": doPeak(sc); break;
                    case "5": doFirstDelayed(sc); break;
                    case "6": doMatrix(sc); break;
                    case "7": doMinCapacity(sc); break;
                    case "8": doMinSeats(sc); break;
                    case "9": doMaxGap(sc); break;
                    case "10": doKthBus(sc); break;
                    case "11": doStrategies(sc); break;
                    case "12": complexityTable(); break;
                    case "0":
                        System.out.println("Thank you for using Bus Buddy!");
                        return;
                    default:
                        System.out.println("Please choose a number from the menu.");
                }
            } catch (RuntimeException e) {
                System.out.println("Invalid input. Use HH:mm for times and whole numbers (comma separated for lists).");
            }
        }
    }
}
