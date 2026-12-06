package com.ccparking.block;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/** Who wants to hear about a machine's events. Keeps CC classes out of the block code. */
public final class EventListeners {
    // Concurrent: computers can attach and detach off the server thread.
    private final Map<Object, BiConsumer<String, Object[]>> listeners = new ConcurrentHashMap<>();

    public void add(Object key, BiConsumer<String, Object[]> listener) {
        listeners.put(key, listener);
    }

    public void remove(Object key) {
        listeners.remove(key);
    }

    public void fire(String event, Object... args) {
        listeners.values().forEach(listener -> listener.accept(event, args));
    }
}
