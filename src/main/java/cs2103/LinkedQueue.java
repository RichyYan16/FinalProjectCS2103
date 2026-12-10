package cs2103;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

public final class LinkedQueue<T> implements Iterable<T> {
    private final class Node {
        private final T value;
        private Node next;
        private Node(T value) { this.value = value; }
    }
    private Node head;
    private Node tail;
    private int size;

    public void enqueue(T value) {
        Node node = new Node(Objects.requireNonNull(value));
        if (tail == null) head = node;
        else tail.next = node;
        tail = node;
        size++;
    }

    public T dequeue() {
        T value = peek();
        head = head.next;
        if (head == null) tail = null;
        size--;
        return value;
    }

    public T peek() {
        if (head == null) throw new NoSuchElementException("Queue is empty.");
        return head.value;
    }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private Node current = head;
            public boolean hasNext() { return current != null; }
            public T next() {
                if (!hasNext()) throw new NoSuchElementException();
                T value = current.value;
                current = current.next;
                return value;
            }
        };
    }
}
