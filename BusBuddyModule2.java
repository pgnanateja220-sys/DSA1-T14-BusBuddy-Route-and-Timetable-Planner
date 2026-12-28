import java.util.Scanner;

/**
 * Bus Buddy: Route and Timetable Planner
 * MODULE 2: Recursion
 *
 * A recursive method solves a problem by calling itself on a smaller version of the problem.
 * Every recursive method needs:  (1) a BASE CASE that stops the calls
 *                                (2) a RECURSIVE CASE that moves towards the base case
 *
 * Recursion used here:
 *   1. Binary search for the next bus      (problem size halves each call)
 *   2. Printing a route                    (one stop less each call)
 *   3. Total travel time of a route        (sum of an array, one gap less each call)
 *   4. Counting ways to travel             (backtracking)
 *   5. Journey planner                     (depth-first search with backtracking)
 */
public class BusBuddyModule2 {

    // ------------------------------------------------------------------ data (arrays)

    static final int MAX_ROUTES = 20, MAX_STOPS = 50, INF = Integer.MAX_VALUE;
    static int routeCount = 0, stopCount = 0;
    static String[] routeId = new String[MAX_ROUTES];
    static String[][] routeStops = new String[MAX_ROUTES][];
    static int[][] routeStopId = new int[MAX_ROUTES][];
    static int[][] routeGaps = new int[MAX_ROUTES][];       // minutes between consecutive stops
    static int[][] offset = new int[MAX_ROUTES][];          // minutes from first stop to stop i
    static int[][] departures = new int[MAX_ROUTES][];      // sorted departure times at the first stop
    static String[] allStops = new String[MAX_STOPS];

    static int stopIndex(String name) {
        for (int i = 0; i < stopCount; i++) {
            if (allStops[i].equalsIgnoreCase(name)) return i;
        }
        return -1;
    }

    static int registerStop(String name) {
        int id = stopIndex(name);
        if (id < 0) {
            allStops[stopCount] = name;
            id = stopCount++;
        }
        return id;
    }

    static void addRoute(String id, String[] stops, int[] gaps, int[] deps) {
        int n = stops.length;
        routeId[routeCount] = id;
        routeStops[routeCount] = stops;
        routeGaps[routeCount] = gaps;
        departures[routeCount] = deps;
        offset[routeCount] = new int[n];
        routeStopId[routeCount] = new int[n];
        for (int i = 0; i < n; i++) {
            if (i > 0) offset[routeCount][i] = offset[routeCount][i - 1] + gaps[i - 1];
            routeStopId[routeCount][i] = registerStop(stops[i]);
        }
        routeCount++;
    }

    /** Adds a route and its return route. Buses leave every 'every' minutes from 'first' to 'last'. */
    static void addRoundTrip(String id, String[] stops, int[] gaps, int first, int last, int every) {
        int count = (last - first) / every + 1;
        int[] deps = new int[count];
        for (int k = 0; k < count; k++) deps[k] = first + k * every;
        addRoute(id, stops, gaps, deps);

        int n = stops.length;
        String[] rs = new String[n];
        int[] rg = new int[n - 1];
        for (int i = 0; i < n; i++) rs[i] = stops[n - 1 - i];
        for (int i = 0; i < n - 1; i++) rg[i] = gaps[n - 2 - i];
        addRoute(id + "R", rs, rg, deps);
    }

    static void loadSampleData() {
        addRoundTrip("101", new String[]{"Bachupally", "Miyapur", "KPHB", "Kukatpally", "Ameerpet"},
                new int[]{10, 12, 8, 15}, 6 * 60, 21 * 60, 30);
        addRoundTrip("202", new String[]{"Miyapur", "Ameerpet", "Secunderabad"},
                new int[]{20, 25}, 6 * 60 + 15, 21 * 60, 45);
        addRoundTrip("303", new String[]{"Gandimaisamma", "Bachupally", "JNTU", "Kukatpally"},
                new int[]{12, 10, 8}, 6 * 60 + 30, 20 * 60, 40);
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

    static int resolveStop(String input) {
        int id = stopIndex(input.trim());
        if (id < 0) System.out.println("Unknown stop '" + input.trim() + "'.");
        return id;
    }

    static int findRoute(String id) {
        for (int r = 0; r < routeCount; r++) {
            if (routeId[r].equalsIgnoreCase(id.trim())) return r;
        }
        return -1;
    }

    // ------------------------------------------------------------------ recursion 1: binary search

    static int comparisons = 0;

    /**
     * First index in a[lo..hi) whose value is >= target.
     * Base case: empty range. Recursive case: search the left or right half.
     * Time O(log n), space O(log n) for the call stack.
     */
    static int lowerBound(int[] a, int target, int lo, int hi) {
        if (lo >= hi) return lo;
        int mid = (lo + hi) / 2;
        comparisons++;
        if (a[mid] < target) return lowerBound(a, target, mid + 1, hi);
        return lowerBound(a, target, lo, mid);
    }

    static int nextDeparture(int r, int i, int time) {
        int[] deps = departures[r];
        int idx = lowerBound(deps, time - offset[r][i], 0, deps.length);
        return idx == deps.length ? -1 : deps[idx] + offset[r][i];
    }

    static void showNextBuses(int stop, int time) {
        System.out.println("\nNext buses from " + allStops[stop] + " after " + fmt(time) + ":");
        boolean any = false;
        for (int r = 0; r < routeCount; r++) {
            int len = routeStops[r].length;
            for (int i = 0; i < len - 1; i++) {
                if (routeStopId[r][i] != stop) continue;
                any = true;
                comparisons = 0;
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
                System.out.println("    recursive binary search made " + comparisons + " comparisons in total");
            }
        }
        if (!any) System.out.println("  No buses leave from this stop.");
    }

    // ------------------------------------------------------------------ recursion 2 and 3: routes

    /** Builds "A -> B -> C" starting from stop i. Base case: the last stop. */
    static String routeString(String[] stops, int i) {
        if (i == stops.length - 1) return stops[i];
        return stops[i] + " -> " + routeString(stops, i + 1);
    }

    /** Adds up the gaps from index i onwards. Base case: no gaps left. */
    static int travelTime(int[] gaps, int i) {
        if (i >= gaps.length) return 0;
        return gaps[i] + travelTime(gaps, i + 1);
    }

    static void showRouteInfo(String idInput) {
        int r = findRoute(idInput);
        if (r < 0) {
            System.out.println("No such route.");
            return;
        }
        System.out.println("Route " + routeId[r] + ": " + routeString(routeStops[r], 0));
        System.out.println("Total travel time: " + travelTime(routeGaps[r], 0) + " minutes");
    }

    // ------------------------------------------------------------------ recursion 4: counting ways

    static boolean[] visited = new boolean[MAX_STOPS];

    /**
     * Counts the different ways to go from 'stop' to 'dest' without visiting any stop twice.
     * Each bus hop is one choice; backtracking undoes the choice after exploring it.
     */
    static int countWays(int stop, int dest) {
        if (stop == dest) return 1;                                  // base case: arrived
        int total = 0;
        visited[stop] = true;                                        // choose
        for (int r = 0; r < routeCount; r++) {
            for (int i = 0; i < routeStops[r].length - 1; i++) {
                if (routeStopId[r][i] != stop) continue;
                int next = routeStopId[r][i + 1];
                if (!visited[next]) total += countWays(next, dest);  // explore
            }
        }
        visited[stop] = false;                                       // un-choose (backtrack)
        return total;
    }

    // ------------------------------------------------------------------ recursion 5: journey planner

    static int[] pathRoute = new int[MAX_STOPS], pathPos = new int[MAX_STOPS];
    static int[] pathDep = new int[MAX_STOPS], pathArr = new int[MAX_STOPS];
    static int[] bestRoute = new int[MAX_STOPS], bestPos = new int[MAX_STOPS];
    static int[] bestDep = new int[MAX_STOPS], bestHopArr = new int[MAX_STOPS];
    static int bestArrival, bestLen, dfsCalls;

    /**
     * Depth-first search: try every bus leaving this stop, recurse to the next stop, then backtrack.
     * Base cases: reached the destination, or the time is already worse than the best journey found.
     */
    static void dfs(int stop, int time, int dest, int depth) {
        dfsCalls++;
        if (stop == dest) {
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
        if (time >= bestArrival) return;

        for (int r = 0; r < routeCount; r++) {
            int len = routeStops[r].length;
            for (int i = 0; i < len - 1; i++) {
                if (routeStopId[r][i] != stop) continue;
                int next = routeStopId[r][i + 1];
                if (visited[next]) continue;
                int dep = nextDeparture(r, i, time);
                if (dep < 0) continue;
                int arr = dep + offset[r][i + 1] - offset[r][i];

                visited[next] = true;
                pathRoute[depth] = r;
                pathPos[depth] = i;
                pathDep[depth] = dep;
                pathArr[depth] = arr;
                dfs(next, arr, dest, depth + 1);
                visited[next] = false;
            }
        }
    }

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
        while (k < bestLen) {                                        // merge hops on the same bus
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
        System.out.println("  (the recursive search made " + dfsCalls + " calls)");
    }

    // ------------------------------------------------------------------ main menu

    static String ask(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.hasNextLine() ? sc.nextLine() : "";
    }

    public static void main(String[] args) {
        loadSampleData();
        Scanner sc = new Scanner(System.in);
        System.out.println("=== Bus Buddy - Module 2: Recursion ===");

        while (true) {
            System.out.println("\n1. Next buses from a stop (recursive binary search)");
            System.out.println("2. Show a route and its travel time (recursion)");
            System.out.println("3. Count ways to travel between two stops (backtracking)");
            System.out.println("4. Plan a journey (recursive depth-first search)");
            System.out.println("0. Exit");
            if (!sc.hasNextLine()) return;
            String choice = ask(sc, "Choose an option: ").trim();

            try {
                switch (choice) {
                    case "1": {
                        int stop = resolveStop(ask(sc, "Stop name: "));
                        if (stop < 0) break;
                        showNextBuses(stop, parseTime(ask(sc, "Time (HH:mm): ")));
                        break;
                    }
                    case "2": {
                        StringBuilder ids = new StringBuilder();
                        for (int r = 0; r < routeCount; r++) ids.append(r > 0 ? ", " : "").append(routeId[r]);
                        System.out.println("Routes: " + ids);
                        showRouteInfo(ask(sc, "Enter route id: "));
                        break;
                    }
                    case "3": {
                        int from = resolveStop(ask(sc, "From stop: "));
                        int to = resolveStop(ask(sc, "To stop: "));
                        if (from < 0 || to < 0) break;
                        for (int i = 0; i < MAX_STOPS; i++) visited[i] = false;
                        System.out.println("Different ways to travel: " + countWays(from, to));
                        break;
                    }
                    case "4": {
                        int from = resolveStop(ask(sc, "From stop: "));
                        int to = resolveStop(ask(sc, "To stop: "));
                        if (from < 0 || to < 0) break;
                        planJourney(from, to, parseTime(ask(sc, "Leave after (HH:mm): ")));
                        break;
                    }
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
