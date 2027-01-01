package com.tsuo1951.gtilib.render.optimization

import it.unimi.dsi.fastutil.objects.Reference2IntMap
import java.util.concurrent.atomic.AtomicReferenceArray

/** The owner finishes building its identity map before the first lookup. */
class PropertySlots {
    private class Location(val key: Any, val index: Int)

    private val slots = AtomicReferenceArray<Location?>(8)

    fun lookup(table: Reference2IntMap<*>, key: Any): Int {
        val slot = System.identityHashCode(key) and 7
        val known = slots.get(slot)
        if (known != null && known.key === key) return known.index
        val index = table.getInt(key)
        // Pin the first valid occupant. Collisions use the authoritative map without churn.
        if (known == null && index >= 0) slots.compareAndSet(slot, null, Location(key, index))
        return index
    }
}
