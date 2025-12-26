package com.example.libraryhomework.algorithm

/**
 * Fenwick-Segment hybrid tree supporting point update/query and range update/query in O(log n).
 * Space: O(2n) via dual arrays (dataTree + lazyTree).
 */
class HybridTree(private val size: Int) {
    private val dataTree: IntArray = IntArray(size + 1)
    private val lazyTree: IntArray = IntArray(size + 1)

    private fun lowbit(x: Int): Int = x and (-x)

    private fun pushDown(index: Int) {
        if (lazyTree[index] == 0) return
        var child = index - lowbit(index)
        // Propagate lazy tag to children discovered via lowbit walk
        while (child > 0 && child != index - lowbit(index) * 2) {
            dataTree[child] += lazyTree[index]
            lazyTree[child] += lazyTree[index]
            child -= lowbit(child)
        }
        lazyTree[index] = 0
    }

    /**
     * Point update: borrow/return book adjusts a single category.
     */
    fun updatePoint(index: Int, delta: Int) {
        require(index in 1..size) { "index out of bounds: $index" }
        var i = index
        while (i <= size) {
            pushDown(i)
            dataTree[i] += delta
            i += lowbit(i)
        }
    }

    /**
     * Range update: adjust fine rules in [left, right].
     */
    fun updateRange(left: Int, right: Int, delta: Int) {
        require(left in 1..size && right in 1..size && left <= right) {
            "invalid range: [$left,$right]"
        }
        var i = left
        while (i <= size) {
            pushDown(i)
            dataTree[i] += delta
            i += lowbit(i)
        }
        i = right + 1
        while (i <= size) {
            pushDown(i)
            dataTree[i] -= delta
            i += lowbit(i)
        }
        i = right
        while (i > 0) {
            lazyTree[i] += delta
            i -= lowbit(i)
        }
    }

    fun queryRange(left: Int, right: Int): Int {
        require(left in 1..size && right in 1..size && left <= right) {
            "invalid range: [$left,$right]"
        }
        return queryPrefix(right) - queryPrefix(left - 1)
    }

    private fun queryPrefix(index: Int): Int {
        var sum = 0
        var i = index
        while (i > 0) {
            pushDown(i)
            sum += dataTree[i]
            i -= lowbit(i)
        }
        return sum
    }

    fun queryPoint(index: Int): Int {
        require(index in 1..size) { "index out of bounds: $index" }
        return queryPrefix(index) - queryPrefix(index - 1)
    }
}
