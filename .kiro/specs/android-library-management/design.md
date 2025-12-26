# Design Document

## Overview

本设计文档描述了基于 Android 原生开发的校园智能图书管理系统的技术架构和实现方案。系统的核心创新点在于深度融合自主设计的 HybridTree 算法（树状数组+线段树融合结构）和并查集算法，实现高并发场景下的实时图书管理。

### 核心技术栈

- **开发语言**: Kotlin（主要）+ Java（兼容）
- **开发环境**: Android Studio
- **目标平台**: Android 7.0（SDK 24）~ Android 13（SDK 33）
- **架构模式**: MVVM（Model-View-ViewModel）
- **异步处理**: Kotlin Coroutines
- **数据持久化**: Room Database
- **依赖注入**: Hilt（可选）
- **UI组件**: Material Design Components, RecyclerView, ConstraintLayout

### 核心设计目标

1. **高性能**: 所有核心操作（库存查询、罚款计算、权限校验）单次耗时≤100ms
2. **算法自主**: HybridTree 和 UnionFind 完全手写实现，不依赖第三方算法库
3. **架构清晰**: 严格遵循 MVVM 分层，UI层、ViewModel层、Repository层、Algorithm Core层、Data层职责明确
4. **可扩展性**: 支持动态扩展图书分类数量和学生数量，算法性能不随数据规模线性下降
5. **用户体验**: 界面响应流畅，算法操作在子线程执行，避免主线程阻塞

## Architecture

### 系统分层架构

```
┌─────────────────────────────────────────────────────────────┐
│                        UI Layer                              │
│  (Activities, Fragments, Composables, RecyclerView Adapters)│
└─────────────────────────────────────────────────────────────┘
                            ↓ ↑
                    (LiveData / StateFlow)
                            ↓ ↑
┌─────────────────────────────────────────────────────────────┐
│                    ViewModel Layer                           │
│     (LoginViewModel, LibraryViewModel, FineViewModel)       │
└─────────────────────────────────────────────────────────────┘
                            ↓ ↑
                    (Suspend Functions / Flow)
                            ↓ ↑
┌─────────────────────────────────────────────────────────────┐
│                   Repository Layer                           │
│  (LibraryRepository, FineRepository, PermissionRepository)  │
└─────────────────────────────────────────────────────────────┘
                            ↓ ↑
                ┌───────────┴───────────┐
                ↓                       ↓
┌───────────────────────────┐ ┌────────────────────────────┐
│  Algorithm Core Layer     │ │      Data Layer            │
│  - HybridTree             │ │  - Room Database           │
│  - UnionFind              │ │  - DAO Interfaces          │
└───────────────────────────┘ └────────────────────────────┘
```

### 核心模块说明

#### 1. UI Layer（界面层）
- **职责**: 展示数据、接收用户输入、触发 ViewModel 事件
- **核心组件**:
  - `LoginActivity`: 登录界面
  - `MainActivity`: 主界面容器
  - `LibraryFragment`: 图书库存管理界面
  - `FineManagementFragment`: 罚款规则管理界面（管理员）
  - `PermissionCheckFragment`: 权限校验界面
  - `LibraryAdapter`: RecyclerView 适配器，展示图书分类列表

#### 2. ViewModel Layer（视图模型层）
- **职责**: 处理 UI 事件、管理 UI 状态、调用 Repository 层方法
- **核心组件**:
  - `LoginViewModel`: 处理登录逻辑、凭证验证
  - `LibraryViewModel`: 处理库存查询、借书还书逻辑
  - `FineViewModel`: 处理罚款规则查询、批量调整逻辑
  - `PermissionViewModel`: 处理权限校验、逾期标记逻辑

#### 3. Repository Layer（数据仓库层）
- **职责**: 封装算法调用、数据持久化、数据源协调
- **核心组件**:
  - `LibraryRepository`: 封装 HybridTree（库存管理）+ Room DAO（图书数据）
  - `FineRepository`: 封装 HybridTree（罚款计算）+ Room DAO（罚款规则数据）
  - `PermissionRepository`: 封装 UnionFind（权限管理）+ Room DAO（学生数据）

#### 4. Algorithm Core Layer（算法核心层）
- **职责**: 提供高性能算法实现，处理核心业务逻辑
- **核心组件**:
  - `HybridTree`: 树状数组-线段树融合算法（手写实现）
  - `UnionFind`: 并查集算法（手写实现）

#### 5. Data Layer（数据层）
- **职责**: 数据持久化、数据库访问
- **核心组件**:
  - `AppDatabase`: Room 数据库实例
  - `BookDao`, `StudentDao`, `FineRuleDao`, `BorrowRecordDao`: 数据访问对象

## Components and Interfaces

### 1. HybridTree 算法核心接口

```kotlin
/**
 * 树状数组-线段树融合算法（自主设计）
 * 功能：同时支持单点更新、区间查询、区间更新、单点查询
 * 时间复杂度：O(logn)
 * 空间复杂度：O(2n)
 */
class HybridTree(private val size: Int) {
    private val dataTree: IntArray = IntArray(size + 1) { 0 }  // 核心数据树（1-based）
    private val lazyTree: IntArray = IntArray(size + 1) { 0 }  // Lazy Tag树（延迟更新标记）

    /**
     * 计算二进制最低位1对应的数值（继承树状数组核心机制）
     */
    private fun lowbit(x: Int): Int = x and (-x)

    /**
     * 下推 Lazy Tag（借鉴线段树延迟更新机制）
     */
    private fun pushDown(index: Int) {
        if (lazyTree[index] == 0) return
        var child = index - lowbit(index)
        while (child > 0 && child != index - lowbit(index) * 2) {
            dataTree[child] += lazyTree[index]
            lazyTree[child] += lazyTree[index]
            child -= lowbit(child)
        }
        lazyTree[index] = 0
    }

    /**
     * 单点更新（适配图书借出/归还场景）
     * @param index 分类ID（1-based）
     * @param delta 变化量（借书为-1，还书为+1）
     */
    fun updatePoint(index: Int, delta: Int) {
        var i = index
        while (i <= size) {
            pushDown(i)
            dataTree[i] += delta
            i += lowbit(i)
        }
    }

    /**
     * 区间更新（适配罚款规则批量调整场景）
     * @param left 起始分类ID
     * @param right 结束分类ID
     * @param delta 调整金额
     */
    fun updateRange(left: Int, right: Int, delta: Int) {
        // 左区间更新
        var i = left
        while (i <= size) {
            pushDown(i)
            dataTree[i] += delta
            i += lowbit(i)
        }
        // 右区间补偿（抵消超出范围的影响）
        i = right + 1
        while (i <= size) {
            pushDown(i)
            dataTree[i] -= delta
            i += lowbit(i)
        }
        // 标记 Lazy Tag
        i = right
        while (i > 0) {
            lazyTree[i] += delta
            i -= lowbit(i)
        }
    }

    /**
     * 区间查询（适配分类库存统计场景）
     * @param left 起始分类ID
     * @param right 结束分类ID
     * @return 区间内的总和
     */
    fun queryRange(left: Int, right: Int): Int {
        return queryPrefix(right) - queryPrefix(left - 1)
    }

    /**
     * 前缀和查询（辅助函数）
     */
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

    /**
     * 单点查询（适配单本图书罚款金额查询场景）
     * @param index 分类ID
     * @return 该分类的当前值
     */
    fun queryPoint(index: Int): Int {
        return queryPrefix(index) - queryPrefix(index - 1)
    }
}
```

### 2. UnionFind 算法核心接口

```kotlin
/**
 * 并查集算法（权限管理专用）
 * 功能：实现学生逾期记录与借阅权限的实时联动校验
 * 优化：路径压缩 + 按秩合并
 * 时间复杂度：查询操作逼近 O(1)
 */
class UnionFind(studentCount: Int) {
    private val parent: IntArray = IntArray(studentCount + 1) { it }  // 父节点数组（1-based）
    private val rank: IntArray = IntArray(studentCount + 1) { 0 }     // 秩数组（树的高度）
    private val hasOverdue: BooleanArray = BooleanArray(studentCount + 1) { false }  // 逾期状态

    /**
     * 查找根节点（路径压缩优化）
     * @param x 学生ID
     * @return 根节点ID
     */
    fun find(x: Int): Int {
        if (parent[x] != x) {
            parent[x] = find(parent[x])  // 路径压缩：将路径上所有节点直接连接到根节点
        }
        return parent[x]
    }

    /**
     * 合并两个集合（按秩合并优化）
     * @param x 学生ID 1
     * @param y 学生ID 2
     */
    fun unite(x: Int, y: Int) {
        val rootX = find(x)
        val rootY = find(y)
        if (rootX == rootY) return

        // 按秩合并：将秩小的树合并到秩大的树上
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

    /**
     * 标记学生逾期
     * @param studentId 学生ID
     */
    fun markOverdue(studentId: Int) {
        hasOverdue[find(studentId)] = true
    }

    /**
     * 校验借阅权限
     * @param studentId 学生ID
     * @return true 表示有借阅权限（无逾期），false 表示无权限（有逾期）
     */
    fun checkBorrowPermission(studentId: Int): Boolean {
        return !hasOverdue[find(studentId)]
    }
}
```

### 3. Repository Layer 接口

```kotlin
/**
 * 图书库存管理仓库
 */
class LibraryRepository(
    private val stockTree: HybridTree,
    private val bookDao: BookDao
) {
    /**
     * 查询分类库存
     */
    suspend fun queryCategoryStock(categoryId: Int): Int = withContext(Dispatchers.Default) {
        stockTree.queryRange(categoryId, categoryId)
    }

    /**
     * 借书操作
     */
    suspend fun borrowBook(categoryId: Int): Result<Unit> = withContext(Dispatchers.Default) {
        try {
            val currentStock = stockTree.queryRange(categoryId, categoryId)
            if (currentStock <= 0) {
                return@withContext Result.failure(Exception("库存不足"))
            }
            stockTree.updatePoint(categoryId, -1)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 还书操作
     */
    suspend fun returnBook(categoryId: Int): Result<Unit> = withContext(Dispatchers.Default) {
        try {
            stockTree.updatePoint(categoryId, 1)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * 罚款规则管理仓库
 */
class FineRepository(
    private val fineTree: HybridTree,
    private val fineRuleDao: FineRuleDao
) {
    /**
     * 批量调整罚款规则
     */
    suspend fun adjustFineRules(startCategoryId: Int, endCategoryId: Int, delta: Int): Result<Unit> =
        withContext(Dispatchers.Default) {
            try {
                fineTree.updateRange(startCategoryId, endCategoryId, delta)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * 查询单本图书罚款金额
     */
    suspend fun queryFineAmount(categoryId: Int): Int = withContext(Dispatchers.Default) {
        fineTree.queryPoint(categoryId)
    }

    /**
     * 计算逾期罚款总额
     */
    suspend fun calculateTotalFine(categoryId: Int, overdueDays: Int): Int = withContext(Dispatchers.Default) {
        val dailyFine = fineTree.queryPoint(categoryId)
        dailyFine * overdueDays
    }
}

/**
 * 权限管理仓库
 */
class PermissionRepository(
    private val unionFind: UnionFind,
    private val studentDao: StudentDao
) {
    /**
     * 校验借阅权限
     */
    suspend fun checkBorrowPermission(studentId: Int): Boolean = withContext(Dispatchers.Default) {
        unionFind.checkBorrowPermission(studentId)
    }

    /**
     * 标记学生逾期
     */
    suspend fun markStudentOverdue(studentId: Int): Result<Unit> = withContext(Dispatchers.Default) {
        try {
            unionFind.markOverdue(studentId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
```

## Data Models

### Room Database 实体定义

```kotlin
/**
 * 图书实体
 */
@Entity(tableName = "books")
data class Book(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "category_id") val categoryId: Int,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "stock") val stock: Int
)

/**
 * 学生实体
 */
@Entity(tableName = "students")
data class Student(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    @ColumnInfo(name = "has_overdue") val hasOverdue: Boolean = false
)

/**
 * 罚款规则实体
 */
@Entity(tableName = "fine_rules")
data class FineRule(
    @PrimaryKey @ColumnInfo(name = "category_id") val categoryId: Int,
    @ColumnInfo(name = "daily_fine_amount") val dailyFineAmount: Int  // 单位：角
)

/**
 * 借阅记录实体
 */
@Entity(tableName = "borrow_records")
data class BorrowRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "student_id") val studentId: Int,
    @ColumnInfo(name = "book_id") val bookId: Int,
    @ColumnInfo(name = "borrow_time") val borrowTime: Long,
    @ColumnInfo(name = "return_time") val returnTime: Long? = null,
    @ColumnInfo(name = "overdue_days") val overdueDays: Int = 0
)

/**
 * DAO 接口
 */
@Dao
interface BookDao {
    @Query("SELECT * FROM books")
    suspend fun getAllBooks(): List<Book>

    @Query("SELECT * FROM books WHERE category_id = :categoryId")
    suspend fun getBooksByCategory(categoryId: Int): List<Book>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: Book)

    @Update
    suspend fun updateBook(book: Book)
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM students WHERE id = :studentId")
    suspend fun getStudentById(studentId: Int): Student?

    @Query("SELECT * FROM students")
    suspend fun getAllStudents(): List<Student>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: Student)

    @Update
    suspend fun updateStudent(student: Student)
}

@Dao
interface FineRuleDao {
    @Query("SELECT * FROM fine_rules")
    suspend fun getAllFineRules(): List<FineRule>

    @Query("SELECT * FROM fine_rules WHERE category_id = :categoryId")
    suspend fun getFineRuleByCategoryId(categoryId: Int): FineRule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFineRule(fineRule: FineRule)
}

@Dao
interface BorrowRecordDao {
    @Query("SELECT * FROM borrow_records WHERE student_id = :studentId")
    suspend fun getRecordsByStudentId(studentId: Int): List<BorrowRecord>

    @Insert
    suspend fun insertRecord(record: BorrowRecord)

    @Update
    suspend fun updateRecord(record: BorrowRecord)
}

/**
 * 数据库实例
 */
@Database(
    entities = [Book::class, Student::class, FineRule::class, BorrowRecord::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun studentDao(): StudentDao
    abstract fun fineRuleDao(): FineRuleDao
    abstract fun borrowRecordDao(): BorrowRecordDao
}
```


## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system-essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

### Core Algorithm Properties

**Property 1: HybridTree 单点更新后查询一致性**
*For any* 图书分类ID和初始库存值，当执行单点更新操作（借书-1或还书+1）后，查询该分类的库存应等于初始库存加上更新增量
**Validates: Requirements 2.3, 2.4**

**Property 2: HybridTree 区间更新后查询一致性**
*For any* 分类区间[left, right]和调整金额delta，当执行区间更新后，区间内所有分类的罚款金额应增加delta，区间外的分类不受影响
**Validates: Requirements 4.3**

**Property 3: HybridTree 区间查询的可加性**
*For any* 三个分类ID满足 a < b < c，区间[a, c]的查询结果应等于区间[a, b]的查询结果加上区间[b+1, c]的查询结果
**Validates: Requirements 2.2**

**Property 4: HybridTree 单点查询与区间查询的等价性**
*For any* 分类ID，单点查询queryPoint(id)的结果应等于区间查询queryRange(id, id)的结果
**Validates: Requirements 5.2**

**Property 5: UnionFind 路径压缩后查询一致性**
*For any* 学生ID，多次调用find操作应返回相同的根节点，且路径压缩不应改变逾期状态
**Validates: Requirements 3.1, 6.5**

**Property 6: UnionFind 标记逾期后权限校验失败**
*For any* 学生ID，当调用markOverdue标记该学生逾期后，checkBorrowPermission应返回false（无借阅权限）
**Validates: Requirements 3.2, 6.2**

**Property 7: UnionFind 未标记逾期的学生有借阅权限**
*For any* 新初始化的学生ID（未被标记逾期），checkBorrowPermission应返回true（有借阅权限）
**Validates: Requirements 3.3**

### Performance Properties

**Property 8: HybridTree 操作性能保证**
*For any* 数据规模n（分类数量），HybridTree的单点更新、区间更新、单点查询、区间查询操作的单次耗时应≤100ms
**Validates: Requirements 2.5, 4.4, 5.4**

**Property 9: UnionFind 操作性能保证**
*For any* 数据规模n（学生数量），UnionFind的权限校验、标记逾期操作的单次耗时应≤100ms
**Validates: Requirements 3.4, 6.4**

**Property 10: HybridTree 时间复杂度验证**
*For any* 数据规模n，当n从1000增长到100000时，HybridTree操作的平均耗时增长率应接近O(logn)（即耗时增长约为log(100000)/log(1000) ≈ 2.5倍）
**Validates: Requirements 7.4**

**Property 11: UnionFind 时间复杂度验证**
*For any* 数据规模n，当n从1000增长到100000时，UnionFind查询操作的平均耗时增长率应接近O(1)（即耗时增长应小于2倍）
**Validates: Requirements 7.5**

### Business Logic Properties

**Property 12: 借书操作库存减少**
*For any* 图书分类和初始库存，当执行借书操作成功后，该分类的库存应减少1
**Validates: Requirements 2.3**

**Property 13: 还书操作库存增加**
*For any* 图书分类和初始库存，当执行还书操作后，该分类的库存应增加1
**Validates: Requirements 2.4**

**Property 14: 库存不足时借书失败**
*For any* 图书分类，当该分类库存≤0时，借书操作应返回失败结果
**Validates: Requirements 2.3**

**Property 15: 罚款总额计算正确性**
*For any* 图书分类ID、单日罚款金额和逾期天数，罚款总额应等于单日罚款金额乘以逾期天数
**Validates: Requirements 5.3**

**Property 16: 金额格式化正确性**
*For any* 以角为单位的金额，格式化后应正确转换为元（例如18角应显示为1.8元）
**Validates: Requirements 5.5**


### Data Persistence Properties

**Property 17: 数据持久化后可查询**
*For any* 实体对象（Book、Student、FineRule、BorrowRecord），当插入数据库后，应能通过相应的查询方法检索到相同的数据
**Validates: Requirements 9.2, 9.3, 9.4, 9.5**

**Property 18: 数据库初始化后算法状态一致**
*For any* 预先存储在数据库中的数据，当系统启动并加载数据后，HybridTree和UnionFind的内存状态应与数据库数据一致
**Validates: Requirements 9.6**

**Property 19: 加密存储后数据可恢复**
*For any* 敏感数据（如密码），当使用EncryptedSharedPreferences存储后，应能正确解密并恢复原始数据
**Validates: Requirements 1.2, 10.4**

### Concurrency and Thread Safety Properties

**Property 20: 算法操作在子线程执行**
*For any* 耗时算法操作（HybridTree或UnionFind的方法调用），执行时的当前线程应不是主线程（Main/UI Thread）
**Validates: Requirements 8.5**

**Property 21: 跨版本性能一致性**
*For any* Android版本（7.0到13），核心算法操作的耗时应保持一致（均≤100ms），性能差异应小于20%
**Validates: Requirements 10.5**

## Error Handling

### 错误处理策略

系统采用分层错误处理机制，确保错误能够被正确捕获、记录和向用户反馈：

#### 1. Algorithm Core Layer 错误处理
- **数组越界**: HybridTree和UnionFind在访问数组前进行边界检查，抛出IllegalArgumentException
- **无效参数**: 对于无效的分类ID、学生ID等参数，抛出IllegalArgumentException并附带详细错误信息
- **性能超时**: 如果单次操作耗时超过100ms，记录警告日志，但不中断操作

#### 2. Repository Layer 错误处理
- **算法异常**: 捕获Algorithm Core Layer抛出的异常，包装为Result<T>类型返回给ViewModel
- **数据库异常**: 捕获Room数据库操作异常（如SQLiteException），转换为业务异常并返回
- **并发冲突**: 使用Kotlin Coroutines的异常处理机制，确保并发操作的异常不会导致应用崩溃

#### 3. ViewModel Layer 错误处理
- **业务逻辑错误**: 接收Repository返回的Result<T>，根据成功/失败状态更新UI状态
- **状态管理**: 使用sealed class定义UI状态（Loading、Success、Error），确保错误状态能够被正确传递到UI层

#### 4. UI Layer 错误处理
- **用户友好提示**: 将技术错误信息转换为用户可理解的提示（如"库存不足"、"权限校验失败"）
- **错误恢复**: 提供重试按钮或返回按钮，允许用户从错误状态恢复
- **日志记录**: 使用Android Logcat记录详细错误信息，便于调试

### 错误类型定义

```kotlin
sealed class LibraryError : Exception() {
    data class InsufficientStock(val categoryId: Int) : LibraryError()
    data class PermissionDenied(val studentId: Int, val reason: String) : LibraryError()
    data class InvalidParameter(val paramName: String, val value: Any) : LibraryError()
    data class DatabaseError(val operation: String, val cause: Throwable) : LibraryError()
    data class PerformanceWarning(val operation: String, val actualTime: Long) : LibraryError()
}
```

## Testing Strategy

### 测试框架选择

- **单元测试框架**: JUnit 5 + Mockito
- **属性测试框架**: Kotest Property Testing（Kotlin原生支持，类似QuickCheck）
- **Android测试框架**: AndroidX Test + Espresso（UI测试）
- **性能测试**: JMH（Java Microbenchmark Harness）或自定义性能测试工具

### 测试分层策略

#### 1. 单元测试（Unit Tests）
单元测试用于验证具体的实现细节和边界条件：

- **HybridTree单元测试**:
  - 测试空数组初始化
  - 测试边界值（index=1, index=size）
  - 测试lowbit函数的正确性
  - 测试pushDown函数的Lazy Tag传递

- **UnionFind单元测试**:
  - 测试单个学生的初始化状态
  - 测试路径压缩的正确性
  - 测试按秩合并的正确性

- **Repository单元测试**:
  - 使用Mock对象模拟算法层和数据层
  - 测试错误处理逻辑
  - 测试Result类型的返回值

- **ViewModel单元测试**:
  - 使用Mock对象模拟Repository层
  - 测试UI状态转换逻辑
  - 测试LiveData/StateFlow的数据流

#### 2. 属性测试（Property-Based Tests）
属性测试用于验证通用属性在大量随机输入下的正确性：

- **测试配置**: 每个属性测试至少运行100次迭代，使用随机生成的测试数据
- **数据生成器**: 为每个测试场景编写智能数据生成器（Arbitrary），确保生成的数据符合业务约束
- **测试标注**: 每个属性测试必须使用注释标注对应的设计文档属性编号

**示例属性测试结构**:
```kotlin
class HybridTreePropertyTest : StringSpec({
    "Property 1: HybridTree 单点更新后查询一致性" {
        // **Feature: android-library-management, Property 1: 单点更新后查询一致性**
        checkAll(100, Arb.int(1..1000), Arb.int(0..100), Arb.int(-10..10)) { categoryId, initialStock, delta ->
            val tree = HybridTree(1000)
            tree.updatePoint(categoryId, initialStock)
            tree.updatePoint(categoryId, delta)
            val result = tree.queryRange(categoryId, categoryId)
            result shouldBe (initialStock + delta)
        }
    }
})
```

#### 3. 集成测试（Integration Tests）
集成测试用于验证多个组件协同工作的正确性：

- **Repository + Algorithm集成测试**: 验证Repository正确调用算法层并处理返回结果
- **ViewModel + Repository集成测试**: 验证ViewModel正确调用Repository并更新UI状态
- **数据库集成测试**: 使用内存数据库测试Room DAO的CRUD操作

#### 4. UI测试（UI Tests）
使用Espresso框架测试用户交互流程：

- 登录流程测试
- 借书还书流程测试
- 罚款规则调整流程测试
- 权限校验流程测试

#### 5. 性能测试（Performance Tests）
验证核心操作的性能指标：

- **HybridTree性能测试**: 测试不同数据规模（1000、10000、100000）下的操作耗时
- **UnionFind性能测试**: 测试不同学生数量下的权限校验耗时
- **端到端性能测试**: 测试完整借书流程（权限校验+库存查询+库存更新）的总耗时

### 测试覆盖率目标

- **代码覆盖率**: 核心算法层≥95%，Repository层≥90%，ViewModel层≥85%
- **属性覆盖率**: 所有设计文档中定义的Correctness Properties必须有对应的属性测试
- **边界条件覆盖**: 所有边界条件（如库存为0、数组越界、空输入）必须有单元测试覆盖

