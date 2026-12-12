package cs2103;

import java.util.ArrayList;
import java.util.Collections;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * An array-backed max-heap for values ordered by their natural comparison.
 */
public final class MaxHeap<T extends Comparable<? super T>> {
    /**
     * Heap elements in breadth-first order.
     */
    private final ArrayList<T> values = new ArrayList<>();

    /**
     * Adds a non-null value while preserving the max-heap property.
     *
     * @param value the value value.
     */
    public void add(T value) {
        values.add(Objects.requireNonNull(value));
        int child = values.size() - 1;
        while (child > 0) {
            int parent = (child - 1) / 2;
            if (values.get(parent).compareTo(values.get(child)) >= 0) break;
            Collections.swap(values, parent, child);
            child = parent;
        }
    }

    /**
     * Removes and returns the greatest value in the heap.
     */
    public T removeMax() {
        T result = peek();
        T last = values.remove(values.size() - 1);
        if (values.isEmpty()) return result;
        values.set(0, last);
        int parent = 0;
        while (2 * parent + 1 < values.size()) {
            int child = 2 * parent + 1;
            if (child + 1 < values.size() && values.get(child + 1).compareTo(values.get(child)) > 0) child++;
            if (values.get(parent).compareTo(values.get(child)) >= 0) break;
            Collections.swap(values, parent, child);
            parent = child;
        }
        return result;
    }

    /**
     * Returns the greatest value without removing it.
     */
    public T peek() {
        if (isEmpty()) throw new NoSuchElementException("Heap is empty.");
        return values.get(0);
    }

    /**
     * Returns the number of values in the heap.
     */
    public int size() { return values.size(); }

    /**
     * Returns whether the heap contains no values.
     */
    public boolean isEmpty() { return values.isEmpty(); }
}
