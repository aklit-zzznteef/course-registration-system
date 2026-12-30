final class VertexMinHeap {
    private final int[] heap;
    private final int[] position;
    private final int[] distance;
    private int size;

    VertexMinHeap(int[] distance) {
        this.distance = distance;
        this.heap = new int[distance.length + 1];
        this.position = new int[distance.length];
    }

    boolean isEmpty() {
        return size == 0;
    }

    /** Inserts a new vertex or moves it up after its distance decreased. */
    void insertOrDecrease(int vertex) {
        int index = position[vertex];
        if (index == 0) {
            index = ++size;
            heap[index] = vertex;
            position[vertex] = index;
        }

        while (index > 1) {
            int parent = index / 2;
            if (distance[heap[parent]] <= distance[heap[index]]) {
                break;
            }
            swap(index, parent);
            index = parent;
        }
    }

    int removeMin() {
        int minimum = heap[1];
        swap(1, size);
        size--;
        position[minimum] = 0;

        int index = 1;
        while (index * 2 <= size) {
            int child = index * 2;
            if (child + 1 <= size
                    && distance[heap[child + 1]] < distance[heap[child]]) {
                child++;
            }
            if (distance[heap[index]] <= distance[heap[child]]) {
                break;
            }
            swap(index, child);
            index = child;
        }
        return minimum;
    }

    private void swap(int first, int second) {
        int vertex = heap[first];
        heap[first] = heap[second];
        heap[second] = vertex;
        position[heap[first]] = first;
        position[heap[second]] = second;
    }
}