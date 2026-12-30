import java.util.ArrayList;

final class CampusGraph {
    static final class Edge {
        final int to;
        final int minutes;

        Edge(int to, int minutes) {
            this.to = to;
            this.minutes = minutes;
        }
    }

    private final StringHashTable<Integer> nodeIds = new StringHashTable<>();
    private final ArrayList<ArrayList<Edge>> adjacency = new ArrayList<>();
    private int[][] cachedDistances;
    private int[] cachedSources;
    private int nextCacheSlot;

    int indexOf(String name) {
        Integer index = nodeIds.get(name);
        return index == null ? -1 : index;
    }

    int nodeCount() {
        return adjacency.size();
    }

    ArrayList<Edge> neighbors(int index) {
        return adjacency.get(index);
    }

    void addPath(String first, String second, int minutes) {
        int from = getOrCreateIndex(first);
        int to = getOrCreateIndex(second);
        adjacency.get(from).add(new Edge(to, minutes));
        adjacency.get(to).add(new Edge(from, minutes));
    }

    static final int UNREACHABLE = Integer.MAX_VALUE;

    /** Returns the exact shortest time, reusing a row from either endpoint. */
    int walkingMinutes(int from, int to) {
        if (from == to) {
            return 0;
        }

        if (cachedDistances == null) {
            int count = nodeCount();
            int budgetBytes = 64 * 1024 * 1024;
            int rowLimit = Math.min(count, budgetBytes / (Integer.BYTES * count));
            cachedDistances = new int[count][];
            cachedSources = new int[rowLimit];

            for (int i = 0; i < rowLimit; i++) {
                cachedSources[i] = -1;
            }
        }

        int[] row = cachedDistances[from];
        if (row != null) {
            return row[to];
        }

        row = cachedDistances[to];
        if (row != null) {
            return row[from];
        }

        int evictedSource = cachedSources[nextCacheSlot];
        if (evictedSource >= 0) {
            cachedDistances[evictedSource] = null;
        }

        row = shortestDistances(from);
        cachedDistances[from] = row;
        cachedSources[nextCacheSlot] = from;
        nextCacheSlot = (nextCacheSlot + 1) % cachedSources.length;
        return row[to];
    }
    
    /** Computes the shortest walking time from source to every vertex. */
    int[] shortestDistances(int source) {
        int[] distance = new int[nodeCount()];
        for (int i = 0; i < distance.length; i++) {
            distance[i] = UNREACHABLE;
        }
        distance[source] = 0;

        VertexMinHeap frontier = new VertexMinHeap(distance);
        frontier.insertOrDecrease(source);

        while (!frontier.isEmpty()) {
            int from = frontier.removeMin();
            ArrayList<Edge> edges = neighbors(from);
            for (int i = 0; i < edges.size(); i++) {
                Edge edge = edges.get(i);
                int candidate = distance[from] + edge.minutes;
                if (candidate < distance[edge.to]) {
                    distance[edge.to] = candidate;
                    frontier.insertOrDecrease(edge.to);
                }
            }
        }
        return distance;
    }

    private int getOrCreateIndex(String name) {
        int index = indexOf(name);
        if (index >= 0) {
            return index;
        }

        int newIndex = adjacency.size();
        adjacency.add(new ArrayList<>());
        nodeIds.put(name, newIndex);
        return newIndex;
    }
}