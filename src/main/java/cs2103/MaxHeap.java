package cs2103;

import java.util.ArrayList;
import java.util.Collections;
import java.util.NoSuchElementException;
import java.util.Objects;

public final class MaxHeap<T extends Comparable<? super T>> {
    private final ArrayList<T> values = new ArrayList<>();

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

    public T peek() {
        if (isEmpty()) throw new NoSuchElementException("Heap is empty.");
        return values.get(0);
    }
    public int size() { return values.size(); }
    public boolean isEmpty() { return values.isEmpty(); }
}
