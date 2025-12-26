package com.example.libraryhomework.algorithm

/**
 * Union-Find with path compression and union by rank for overdue permission checks.
 * Average query complexity approaches O(1).
 */
class UnionFind(studentCount: Int) {
    private val parent: IntArray = IntArray(studentCount + 1) { it }
    private val rank: IntArray = IntArray(studentCount + 1)
    private val hasOverdue: BooleanArray = BooleanArray(studentCount + 1)

    private fun validId(id: Int) = id in 1 until parent.size

    fun find(x: Int): Int {
        require(validId(x)) { "invalid student id: $x" }
        if (parent[x] != x) {
            parent[x] = find(parent[x])
        }
        return parent[x]
    }

    fun unite(x: Int, y: Int) {
        val rootX = find(x)
        val rootY = find(y)
        if (rootX == rootY) return
        if (rank[rootX] < rank[rootY]) {
            parent[rootX] = rootY
            hasOverdue[rootY] = hasOverdue[rootY] || hasOverdue[rootX]
        } else {
            parent[rootY] = rootX
            hasOverdue[rootX] = hasOverdue[rootX] || hasOverdue[rootY]
            if (rank[rootX] == rank[rootY]) {
                rank[rootX]++
            }
        }
    }

    fun markOverdue(studentId: Int) {
        hasOverdue[find(studentId)] = true
    }

    fun checkBorrowPermission(studentId: Int): Boolean {
        return !hasOverdue[find(studentId)]
    }
}
