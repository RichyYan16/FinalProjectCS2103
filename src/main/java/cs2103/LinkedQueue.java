package cs2103;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * A singly linked FIFO queue with iteration in insertion order.
 */
public final class LinkedQueue<T> implements Iterable<T> {
    /**
     * A node holding one queue value and the link to its successor.
     */
    private final class Node {
        /**
         * Value stored by this node.
         */
        private final T value;
        /**
         * Next node in the queue, or {@code null} at the end.
         */
        private Node next;

        /**
         * Creates a node containing the supplied value.
         *
         * @param value the value value.
         */
        private Node(T value) { this.value = value; }
    }

    /**
     * First node in the queue.
     */
    private Node head;
    /**
     * Last node in the queue.
     */
    private Node tail;
    /**
     * Number of values currently in the queue.
     */
    private int size;

    /**
     * Adds a non-null value to the end of the queue.
     *
     * @param value the value value.
     */
    public void enqueue(T value) {
        Node node = new Node(Objects.requireNonNull(value));
        if (tail == null) head = node;
        else tail.next = node;
        tail = node;
        size++;
    }

    /**
     * Removes and returns the first value in the queue.
     */
    public T dequeue() {
        T value = peek();
        head = head.next;
        if (head == null) tail = null;
        size--;
        return value;
    }

    /**
     * Returns the first value without removing it.
     */
    public T peek() {
        if (head == null) throw new NoSuchElementException("Queue is empty.");
        return head.value;
    }

    /**
     * Returns the number of queued values.
     */
    public int size() { return size; }

    /**
     * Returns whether the queue contains no values.
     */
    public boolean isEmpty() { return size == 0; }

    /**
     * Returns an iterator that visits values from front to back.
     */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            /**
             * Next node to return from the iterator.
             */
            private Node current = head;

            /**
             * Returns whether another queued value remains.
             */
            public boolean hasNext() { return current != null; }

            /**
             * Returns the next value or throws if iteration is complete.
             */
            public T next() {
                if (!hasNext()) throw new NoSuchElementException();
                T value = current.value;
                current = current.next;
                return value;
            }
        };
    }
}
