/** Sorts a report snapshot by recursively merging sorted halves into a shared buffer. */
final class MergeSort {
    interface Order<T> {
        int compare(T first, T second);
    }

    static <T> void sort(T[] values, Order<T> order) {
        T[] buffer = values.clone();
        sortRange(values, buffer, 0, values.length, order);
    }

    private static <T> void sortRange(T[] values, T[] buffer, int start, int end,
                                       Order<T> order) {
        if (end - start <= 1) {
            return;
        }

        int middle = start + (end - start) / 2;
        sortRange(values, buffer, start, middle, order);
        sortRange(values, buffer, middle, end, order);

        int left = start;
        int right = middle;
        int destination = start;

        while (left < middle && right < end) {
            if (order.compare(values[left], values[right]) <= 0) {
                buffer[destination++] = values[left++];
            } else {
                buffer[destination++] = values[right++];
            }
        }
        while (left < middle) {
            buffer[destination++] = values[left++];
        }
        while (right < end) {
            buffer[destination++] = values[right++];
        }

        System.arraycopy(buffer, start, values, start, end - start);
    }
}