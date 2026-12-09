package com.figurapanicexempt.client;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/**
 * The client's copy of the exempt list, as last sent by the server it is connected to.
 * Keep it free of client-only and Figura classes: the packet handler references it, and that class
 * also loads on a dedicated server. The set is immutable and swapped whole, so any thread can read it.
 */
public final class ExemptList {
    private static volatile Set<UUID> ids = Set.of();

    private ExemptList() {}

    public static boolean contains(UUID id) {
        return id != null && ids.contains(id);
    }

    public static Set<UUID> all() {
        return ids;
    }

    public static void replace(Collection<UUID> newIds) {
        ids = Set.copyOf(newIds);
    }

    public static void clear() {
        ids = Set.of();
    }
}
