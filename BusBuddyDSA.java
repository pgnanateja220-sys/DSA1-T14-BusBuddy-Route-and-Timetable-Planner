import java.time.LocalTime;
import java.util.Scanner;

/**
 * Bus Buddy: Route and Timetable Planner (Data Structures and Algorithms 1 version)
 *
 * Concepts used
 *  Module 1 - Time and space complexity : every method lists its complexity; options 6 and 7 show it live
 *  Module 2 - Recursion                 : recursive binary search, recursive journey search (DFS),
 *                                         recursive route printing
 *  Module 3 - Arrays and Strings        : all data is stored in (2D) arrays; stop names are handled with
 *                                         String methods (trim, equalsIgnoreCase, contains, substring ...)
 *
 * Notation: S = number of stops, R = number of routes, L = stops on a route, D = departures on a route.
 */
public class BusBuddyDSA {

    // ------------------------------------------------------------------ data stored in arrays

    static final int MAX_ROUTES = 20;
    static final int MAX_STOPS = 50;
    static final int INF = Integer.MAX_VALUE;

    static int routeCount = 0;
    static String[] routeId = new String[MAX_ROUTES];            // route names, e.g. "101", "101R"
    static String[][] routeStops = new String[MAX_ROUTES][];     // stop names of each route
    static int[][] routeStopId = new int[MAX_ROUTES][];          // same stops as numbers (index in allStops)
    static int[][] offset = new int[MAX_ROUTES][];               // minutes from first stop to stop i
    static int[][] departures = new int[MAX_ROUTES][];           // sorted departure times at first stop

    static int stopCount = 0;
    static String[] allStops = new String[MAX_STOPS];            // every distinct stop
    static int[] sortedStops;                                    // indexes of allStops in alphabetical order

    // Space used by the data: O(R * (L + D)) for routes + O(S) for stops

    // ------------------------------------------------------------------ building the data

    /** Linear search for a stop name (ignores case). Time O(S), space O(1). */
    static int stopIndex(String name) {
        for (int i = 0; i < stopCount; i++) {
            if (allStops[i].equalsIgnoreCase(name)) return i;
        }
        return -1;
    }

    /** Adds a stop if it is new and returns its number. Time O(S), space O(1). */
    static int registerStop(String name) {
        int id = stopIndex(name);
        if (id < 0) {
            allStops[stopCount] = name;
            id = stopCount++;
        }
        return id;
    }

    /** Stores one route in the arrays. Time O(L * S), space O(L). */
    static void addRoute(String id, String[] stops, int[] gaps, int[] deps) {
        int n = stops.length;
        routeId[routeCount] = id;
        routeStops[routeCount] = stops;
        departures[routeCount] = deps;
        offset[routeCount] = new int[n];
        routeStopId[routeCount] = new int[n];
        for (int i = 0; i < n; i++) {
            if (i > 0) offset[routeCount][i] = offset[routeCount][i - 1] + gaps[i - 1];
            routeStopId[routeCount][i] = registerStop(stops[i]);
        }
        routeCount++;
    }

    /** Adds a route plus its return route. Buses leave every 'every' minutes from 'first' to 'last'. */
    static void addRoundTrip(String id, String[] stops, int[] gaps, int first, int last, int every) {
        int count = (last - first) / every + 1;
        int[] deps = new int[count];
        for (int k = 0; k < count; k++) deps[k] = first + k * every;
        addRoute(id, stops, gaps, deps);

        int n = stops.length;                       // build the reverse route with plain array copying
        String[] rs = new String[n];
        int[] rg = new int[n - 1];
        for (int i = 0; i < n; i++) rs[i] = stops[n - 1 - i];
        for (int i = 0; i < n - 1; i++) rg[i] = gaps[n - 2 - i];
        addRoute(id + "R", rs, rg, deps);
    }

    /** Insertion sort of stop numbers by stop name. Time O(S^2), space O(1) extra. */
    static void sortStops() {
        sortedStops = new int[stopCount];
        for (int i = 0; i < stopCount; i++) sortedStops[i] = i;
        for (int i = 1; i < stopCount; i++) {
            int key = sortedStops[i];
            int j = i - 1;
            while (j >= 0 && allStops[sortedStops[j]].compareToIgnoreCase(allStops[key]) > 0) {
                sortedStops[j + 1] = sortedStops[j];
                j--;
            }
            sortedStops[j + 1] = key;
        }
    }

    /** Sample data. Replace with your own city's routes. */
    static void loadSampleData() {
        addRoundTrip("101", new String[]{"Bachupally", "Miyapur", "KPHB", "Kukatpally", "Ameerpet"},
                new int[]{10, 12, 8, 15}, 6 * 60, 21 * 60, 30);
        addRoundTrip("202", new String[]{"Miyapur", "Ameerpet", "Secunderabad"},
                new int[]{20, 25}, 6 * 60 + 15, 21 * 60, 45);
        addRoundTrip("303", new String[]{"Gandimaisamma", "Bachupally", "JNTU", "Kukatpally"},
                new int[]{12, 10, 8}, 6 * 60 + 30, 20 * 60, 40);
        sortStops();
    }

    // ------------------------------------------------------------------ string helpers

    static String fmt(int minutes) {
        return String.format("%02d:%02d", (minutes / 60) % 24, minutes % 60);
    }

    /** Reads "HH:mm" using String methods. Blank input means the current time. Time O(1). */
    static int parseTime(String s) {
        s = s.trim();
        if (s.length() == 0) {
            LocalTime now = LocalTime.now();
            return now.getHour() * 60 + now.getMinute();
        }
        int colon = s.indexOf(':');
        if (colon <= 0 || colon == s.length() - 1) throw new NumberFormatException("bad time");
        int h = Integer.parseInt(s.substring(0, colon).trim());
        int m = Integer.parseInt(s.substring(colon + 1).trim());
        if (h < 0 || h > 23 || m < 0 || m > 59) throw new NumberFormatException("bad time");
        return h * 60 + m;
    }

    /** RECURSION: builds "A -> B -> C" from stop i onwards. Time O(L), stack space O(L). */
    static String routeString(String[] stops, int i) {
        if (i == stops.length - 1) return stops[i];                 // base case
        return stops[i] + " -> " + routeString(stops, i + 1);       // recursive case
    }

    /** Prints every stop whose name contains the keyword. Time O(S * K), K = name length. */
    static int searchStops(String keyword) {
        String k = keyword.trim().toLowerCase();
        int found = 0;
        if (k.length() == 0) return 0;
        for (int idx = 0; idx < stopCount; idx++) {
            String name = allStops[sortedStops[idx]];
            if (name.toLowerCase().contains(k)) {
                System.out.println("  - " + name);
                found++;
            }
        }
        return found;
    }

    /** Converts typed text into a stop number, or suggests matches. Time O(S). */
    static int resolveStop(String input) {
        int id = stopIndex(input.trim());
        if (id < 0) {
            System.out.println("Unknown stop '" + input.trim() + "'.");
            if (input.trim().length() > 0) {
                System.out.println("Did you mean:");
                if (searchStops(input) == 0) System.out.println("  (no similar stops, use option 1 to see all)");
            }
        }
        return id;
    }

    // ------------------------------------------------------------------ recursion: binary search

    static int comparisons = 0;     // counts comparisons so we can compare algorithms

    /**
     * RECURSIVE binary search: first index in a[lo..hi) whose value is >= target.
     * Time O(log D), space O(log D) because of the recursion stack.
     */
    static int lowerBound(int[] a, int target, int lo, int hi) {
        if (lo >= hi) return lo;                                    // base case: range is empty
        int mid = (lo + hi) / 2;
        comparisons++;
        if (a[mid] < target) return lowerBound(a, target, mid + 1, hi);
        return lowerBound(a, target, lo, mid);
    }

    /** Time the next bus of route r leaves its stop number i, at or after 'time'. Returns -1 if none. */
    static int nextDeparture(int r, int i, int time) {
        int[] deps = departures[r];
        int idx = lowerBound(deps, time - offset[r][i], 0, deps.length);
        return idx == deps.length ? -1 : deps[idx] + offset[r][i];
    }

    // ------------------------------------------------------------------ features

    /** Option 1. Time O(S), space O(1). */
    static void showStops() {
        System.out.println("\nAvailable stops:");
        for (int i = 0; i < stopCount; i++) System.out.println("  " + (i + 1) + ". " + allStops[sortedStops[i]]);
    }

    /** Menu option 2. Time O(D * L), space O(1). */
    static void showTimetable(String idInput) {
        int r = -1;
        for (int i = 0; i < routeCount; i++) {
            if (routeId[i].equalsIgnoreCase(idInput.trim())) { r = i; break; }
        }
        if (r < 0) {
            System.out.println("No such route. Use one of the listed route ids.");
            return;
        }
        System.out.println("\nRoute " + routeId[r] + ": " + routeString(routeStops[r], 0));
        StringBuilder header = new StringBuilder();
        for (String s : routeStops[r]) header.append(String.format("%-15s", s));
        System.out.println(header);
        for (int d = 0; d < departures[r].length; d++) {
            StringBuilder row = new StringBuilder();
            for (int i = 0; i < routeStops[r].length; i++) {
                row.append(String.format("%-15s", fmt(departures[r][d] + offset[r][i])));
            }
            System.out.println(row);
        }
    }

    /** Menu option 3: next three buses of every route that leaves this stop. Time O(R * L * log D). */
    static void showNextBuses(int stop, int time) {
        System.out.println("\nNext buses from " + allStops[stop] + " after " + fmt(time) + ":");
        boolean any = false;
        for (int r = 0; r < routeCount; r++) {
            int len = routeStops[r].length;
            for (int i = 0; i < len - 1; i++) {
                if (routeStopId[r][i] != stop) continue;
                any = true;
                StringBuilder sb = new StringBuilder();
                int t = time;
                for (int k = 0; k < 3; k++) {
                    int dep = nextDeparture(r, i, t);
                    if (dep < 0) break;
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(fmt(dep));
                    t = dep + 1;
                }
                System.out.println("  Route " + routeId[r] + " (towards " + routeStops[r][len - 1] + "): "
                        + (sb.length() == 0 ? "no more buses today" : sb.toString()));
            }
        }
        if (!any) System.out.println("  No buses leave from this stop.");
    }

    // ------------------------------------------------------------------ recursion: journey planner

    static boolean[] visited = new boolean[MAX_STOPS];
    static int[] pathRoute = new int[MAX_STOPS], pathPos = new int[MAX_STOPS];
    static int[] pathDep = new int[MAX_STOPS], pathArr = new int[MAX_STOPS];
    static int[] bestRoute = new int[MAX_STOPS], bestPos = new int[MAX_STOPS];
    static int[] bestDep = new int[MAX_STOPS], bestHopArr = new int[MAX_STOPS];
    static int bestArrival, bestLen, dfsCalls;

    /**
     * RECURSIVE depth-first search over all bus hops. Tries every bus that leaves the current stop,
     * moves to the next stop (recursive call), then undoes the move (backtracking).
     * Branches that cannot beat the best arrival time found so far are pruned.
     * Time: O(b^d) in the worst case (b = buses per stop, d = stops visited), pruning makes it much smaller.
     * Space: O(S) for the recursion stack and the path arrays.
     */
    static void dfs(int stop, int time, int dest, int depth) {
        dfsCalls++;
        if (stop == dest) {                                         // base case 1: reached destination
            if (time < bestArrival) {
                bestArrival = time;
                bestLen = depth;
                for (int k = 0; k < depth; k++) {
                    bestRoute[k] = pathRoute[k];
                    bestPos[k] = pathPos[k];
                    bestDep[k] = pathDep[k];
                    bestHopArr[k] = pathArr[k];
                }
            }
            return;
        }
        if (time >= bestArrival) return;                            // base case 2: cannot be better

        for (int r = 0; r < routeCount; r++) {
            int len = routeStops[r].length;
            for (int i = 0; i < len - 1; i++) {
                if (routeStopId[r][i] != stop) continue;
                int next = routeStopId[r][i + 1];
                if (visited[next]) continue;
                int dep = nextDeparture(r, i, time);
                if (dep < 0) continue;
                int arr = dep + offset[r][i + 1] - offset[r][i];

                visited[next] = true;                               // choose
                pathRoute[depth] = r;
                pathPos[depth] = i;
                pathDep[depth] = dep;
                pathArr[depth] = arr;
                dfs(next, arr, dest, depth + 1);                    // explore
                visited[next] = false;                              // un-choose (backtrack)
            }
        }
    }

    /** Menu option 4. */
    static void planJourney(int from, int to, int start) {
        if (from == to) {
            System.out.println("You are already at " + allStops[from] + ".");
            return;
        }
        for (int i = 0; i < MAX_STOPS; i++) visited[i] = false;
        visited[from] = true;
        bestArrival = INF;
        bestLen = 0;
        dfsCalls = 0;
        dfs(from, start, to, 0);

        if (bestArrival == INF) {
            System.out.println("No bus connection found after " + fmt(start) + ".");
            return;
        }
        System.out.println("\nBest journey from " + allStops[from] + " to " + allStops[to]
                + " (leaving after " + fmt(start) + "):");
        int step = 1, k = 0;
        while (k < bestLen) {                                       // merge hops that stay on the same bus
            int r = bestRoute[k], j = k;
            while (j + 1 < bestLen && bestRoute[j + 1] == r
                    && bestPos[j + 1] == bestPos[j] + 1 && bestDep[j + 1] == bestHopArr[j]) j++;
            System.out.printf("  %d. Take bus %s: %s (%s) -> %s (%s)%n", step++, routeId[r],
                    routeStops[r][bestPos[k]], fmt(bestDep[k]),
                    routeStops[r][bestPos[j] + 1], fmt(bestHopArr[j]));
            k = j + 1;
        }
        System.out.println("  Wait at start : " + (bestDep[0] - start) + " min");
        System.out.println("  Bus changes   : " + (step - 2));
        System.out.println("  Arrive at     : " + fmt(bestArrival) + " (total " + (bestArrival - start) + " min)");
        System.out.println("  (recursive search made " + dfsCalls + " calls)");
    }

    // ------------------------------------------------------------------ complexity (Module 1)

    /** Menu option 6: counts comparisons of linear search vs recursive binary search. */
    static void complexityDemo() {
        int[] sizes = {10, 100, 1000, 100000};
        System.out.println("\nSearching for the LAST item (worst case) in a sorted timetable array:");
        System.out.printf("%-12s %-20s %-20s %-10s%n", "Array size n", "Linear search O(n)", "Binary search O(log n)", "log2(n)");
        for (int n : sizes) {
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = i * 2;
            int target = a[n - 1];

            int linear = 0;
            for (int i = 0; i < n; i++) {
                linear++;
                if (a[i] >= target) break;
            }
            comparisons = 0;
            lowerBound(a, target, 0, n);
            int logN = (int) Math.ceil(Math.log(n) / Math.log(2));
            System.out.printf("%-12d %-20d %-22d %-10d%n", n, linear, comparisons, logN);
        }
        System.out.println("Binary search barely grows when n grows, linear search grows with n.");
    }

    /** Menu option 7. */
    static void complexityTable() {
        System.out.println("\nTime and space complexity of Bus Buddy");
        System.out.println("S = stops, R = routes, L = stops per route, D = departures per route");
        System.out.printf("%-34s %-16s %-18s%n", "Operation", "Time", "Space");
        System.out.printf("%-34s %-16s %-18s%n", "Find a stop (linear search)", "O(S)", "O(1)");
        System.out.printf("%-34s %-16s %-18s%n", "Sort stops (insertion sort)", "O(S^2)", "O(1)");
        System.out.printf("%-34s %-16s %-18s%n", "Search stops by keyword", "O(S * K)", "O(1)");
        System.out.printf("%-34s %-16s %-18s%n", "Next bus (recursive binary search)", "O(log D)", "O(log D) stack");
        System.out.printf("%-34s %-16s %-18s%n", "Print route (recursion)", "O(L)", "O(L) stack");
        System.out.printf("%-34s %-16s %-18s%n", "Show timetable", "O(D * L)", "O(1)");
        System.out.printf("%-34s %-16s %-18s%n", "Plan journey (recursive DFS)", "O(b^d) worst", "O(S) stack + path");
        System.out.printf("%-34s %-16s %-18s%n", "Store all data (arrays)", "-", "O(R * (L + D))");
    }

    // ------------------------------------------------------------------ main menu

    static String ask(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.hasNextLine() ? sc.nextLine() : "";
    }

    public static void main(String[] args) {
        loadSampleData();
        Scanner sc = new Scanner(System.in);
        System.out.println("=== Bus Buddy: Route and Timetable Planner ===");

        while (true) {
            System.out.println("\n1. View all stops");
            System.out.println("2. View route timetable");
            System.out.println("3. Next buses from a stop");
            System.out.println("4. Plan a journey");
            System.out.println("5. Search stops by keyword");
            System.out.println("6. Complexity demo (linear vs binary search)");
            System.out.println("7. Complexity table");
            System.out.println("0. Exit");
            if (!sc.hasNextLine()) return;
            String choice = ask(sc, "Choose an option: ").trim();

            try {
                switch (choice) {
                    case "1":
                        showStops();
                        break;
                    case "2": {
                        StringBuilder ids = new StringBuilder();
                        for (int r = 0; r < routeCount; r++) ids.append(r > 0 ? ", " : "").append(routeId[r]);
                        System.out.println("Routes: " + ids);
                        showTimetable(ask(sc, "Enter route id: "));
                        break;
                    }
                    case "3": {
                        int stop = resolveStop(ask(sc, "Stop name: "));
                        if (stop < 0) break;
                        showNextBuses(stop, parseTime(ask(sc, "Time (HH:mm, blank = now): ")));
                        break;
                    }
                    case "5":
                        System.out.println("Matching stops:");
                        if (searchStops(ask(sc, "Enter part of a stop name: ")) == 0) System.out.println("  (none)");
                        break;
                    case "4": {
                        int from = resolveStop(ask(sc, "From stop: "));
                        int to = resolveStop(ask(sc, "To stop: "));
                        if (from < 0 || to < 0) break;
                        planJourney(from, to, parseTime(ask(sc, "Leave after (HH:mm, blank = now): ")));
                        break;
                    }
                    case "6":
                        complexityDemo();
                        break;
                    case "7":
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
