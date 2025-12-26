# Requirements Document

## Introduction

本文档定义了基于 Android 原生开发的校园智能图书管理系统的功能需求。该系统通过深度融合自主设计的 HybridTree 算法（树状数组+线段树融合结构）和并查集算法，实现高并发场景下的实时图书库存管理、罚款规则计算和借阅权限校验，核心操作耗时目标≤100ms。系统采用 MVVM 架构，支持 Android 7.0（SDK 24）及以上版本，优先使用 Kotlin 语言开发。

## Glossary

- **System**: 校园智能图书管理系统（Android 客户端应用）
- **HybridTree**: 树状数组-线段树融合算法，自主设计的数据结构，支持单点更新、区间查询、区间更新操作，时间复杂度 O(logn)，空间复杂度 O(2n)
- **UnionFind**: 并查集算法，用于权限管理和逾期记录联动，采用路径压缩和按秩合并优化
- **Student**: 学生用户，系统的主要使用者，具有借书、还书、查询权限
- **Administrator**: 管理员用户，具有罚款规则管理、逾期标记、库存管理等高级权限
- **Book**: 图书实体，包含图书ID、分类ID、名称、库存等属性
- **BookCategory**: 图书分类，用于组织和管理图书，每个分类有独立的库存统计和罚款规则
- **FineRule**: 罚款规则，定义每个图书分类的单日罚款金额
- **BorrowRecord**: 借阅记录，记录学生借书、还书、逾期等信息
- **OverdueStatus**: 逾期状态，标识学生是否存在逾期记录，影响借阅权限
- **Repository Layer**: 数据仓库层，封装算法调用和数据持久化逻辑
- **ViewModel Layer**: 视图模型层，处理 UI 事件和数据通知
- **Algorithm Core Layer**: 算法核心层，包含 HybridTree 和 UnionFind 的手写实现
- **Room Database**: Android 本地数据库框架，用于数据持久化

## Requirements

### Requirement 1

**User Story:** 作为学生用户，我希望能够使用学生ID和密码登录系统，以便访问图书借阅功能并查看个人借阅记录。

#### Acceptance Criteria

1. WHEN 学生输入有效的学生ID和密码并点击登录按钮 THEN System SHALL 验证凭证并初始化 UnionFind 数据结构加载该学生的权限状态
2. WHEN 学生选择"记住密码"选项 THEN System SHALL 将加密后的凭证存储到本地安全存储（SharedPreferences with EncryptedSharedPreferences）
3. WHEN 学生启用"自动登录"选项且凭证有效 THEN System SHALL 在应用启动时自动完成登录流程并跳转到主界面
4. WHEN 学生输入无效凭证 THEN System SHALL 显示错误提示信息并保持在登录界面
5. WHEN 登录成功 THEN System SHALL 初始化 UnionFind 数据结构并加载全校学生列表的权限状态到内存

### Requirement 2

**User Story:** 作为学生用户，我希望能够实时查看图书分类库存并进行借书和还书操作，以便高效管理我的借阅需求。

#### Acceptance Criteria

1. WHEN 学生进入图书库存管理界面 THEN System SHALL 使用 RecyclerView 展示所有图书分类列表，每个分类显示名称、当前库存数量和库存进度条
2. WHEN 学生点击某个图书分类 THEN System SHALL 调用 HybridTree.queryRange 方法查询该分类的实时库存并在界面上更新显示
3. WHEN 学生点击"借书"按钮 THEN System SHALL 弹出确认对话框，确认后调用 HybridTree.updatePoint 方法将该分类库存减1并刷新界面显示
4. WHEN 学生点击"还书"按钮 THEN System SHALL 弹出确认对话框，确认后调用 HybridTree.updatePoint 方法将该分类库存加1并刷新界面显示
5. WHEN HybridTree 执行库存查询或更新操作 THEN System SHALL 确保单次操作耗时不超过100ms
6. WHEN 库存数据发生变化 THEN System SHALL 使用 RecyclerView 的局部刷新机制（notifyItemChanged）更新界面，避免全局刷新导致的性能损耗

### Requirement 3

**User Story:** 作为学生用户，我希望在借书前系统能够自动校验我的借阅权限，以便了解我是否有逾期记录影响借阅。

#### Acceptance Criteria

1. WHEN 学生尝试借书 THEN System SHALL 调用 UnionFind.checkBorrowPermission 方法校验该学生是否存在逾期记录
2. WHEN 学生存在逾期记录 THEN System SHALL 显示权限校验失败弹窗，提示"存在逾期记录，无借阅权限"，并禁用借书按钮
3. WHEN 学生无逾期记录 THEN System SHALL 允许借书操作继续执行
4. WHEN UnionFind 执行权限校验操作 THEN System SHALL 确保单次操作耗时不超过100ms
5. WHEN 权限校验完成 THEN System SHALL 在界面上显示校验结果（"有逾期记录"或"无逾期记录"）

### Requirement 4

**User Story:** 作为管理员用户，我希望能够批量调整图书分类的罚款规则，以便快速响应学校政策变化。

#### Acceptance Criteria

1. WHEN 管理员进入罚款规则管理界面 THEN System SHALL 展示所有图书分类的罚款规则列表，每个分类显示名称和单日罚款金额
2. WHEN 管理员点击"批量调整"按钮 THEN System SHALL 弹出输入对话框，要求输入调整金额、起始分类ID和结束分类ID
3. WHEN 管理员确认批量调整 THEN System SHALL 调用 HybridTree.updateRange 方法对指定分类区间的罚款规则进行批量更新
4. WHEN HybridTree 执行区间更新操作 THEN System SHALL 确保单次操作耗时不超过100ms
5. WHEN 罚款规则更新完成 THEN System SHALL 刷新界面显示最新的罚款金额

### Requirement 5

**User Story:** 作为管理员用户，我希望能够查询单本图书的罚款金额并计算逾期罚款总额，以便准确处理逾期罚款事务。

#### Acceptance Criteria

1. WHEN 管理员点击"罚款计算"按钮 THEN System SHALL 弹出输入对话框，要求输入图书分类ID和逾期天数
2. WHEN 管理员输入有效参数并确认 THEN System SHALL 调用 HybridTree.queryPoint 方法查询该分类的单日罚款金额
3. WHEN 单日罚款金额查询完成 THEN System SHALL 计算罚款总额（单日罚款金额 × 逾期天数）并在弹窗中显示结果
4. WHEN HybridTree 执行单点查询操作 THEN System SHALL 确保单次操作耗时不超过100ms
5. WHEN 罚款计算结果显示 THEN System SHALL 格式化显示金额（例如：18角 = 1.8元）

### Requirement 6

**User Story:** 作为管理员用户，我希望能够标记学生的逾期记录并查询学生的逾期状态，以便管理借阅权限。

#### Acceptance Criteria

1. WHEN 管理员进入学生逾期记录查询界面 THEN System SHALL 展示学生列表，每个学生显示ID、姓名和逾期状态
2. WHEN 管理员输入学生ID并点击"标记逾期"按钮 THEN System SHALL 调用 UnionFind.markOverdue 方法标记该学生为逾期状态
3. WHEN 学生被标记为逾期 THEN System SHALL 更新界面显示该学生的逾期状态为"有逾期记录"
4. WHEN UnionFind 执行标记逾期操作 THEN System SHALL 确保单次操作耗时不超过100ms
5. WHEN 管理员查询学生逾期状态 THEN System SHALL 调用 UnionFind.checkBorrowPermission 方法并显示查询结果

### Requirement 7

**User Story:** 作为系统开发者，我希望所有核心算法（HybridTree 和 UnionFind）都是手写实现，以便深度适配业务场景并避免第三方库的性能浪费。

#### Acceptance Criteria

1. WHEN System 初始化 HybridTree 算法 THEN System SHALL 使用手写的 Kotlin/Java 代码实现，包含 dataTree 和 lazyTree 双数组结构
2. WHEN System 初始化 UnionFind 算法 THEN System SHALL 使用手写的 Kotlin/Java 代码实现，包含路径压缩和按秩合并优化
3. WHEN System 编译和运行 THEN System SHALL 不依赖任何第三方算法库（如 Guava、Apache Commons）
4. WHEN HybridTree 执行操作 THEN System SHALL 确保时间复杂度为 O(logn)，空间复杂度为 O(2n)
5. WHEN UnionFind 执行查询操作 THEN System SHALL 确保时间复杂度逼近 O(1)

### Requirement 8

**User Story:** 作为系统开发者，我希望系统采用 MVVM 架构并进行清晰的分层设计，以便提高代码可维护性和可扩展性。

#### Acceptance Criteria

1. WHEN System 组织代码结构 THEN System SHALL 划分为五个层次：UI层、ViewModel层、Repository层、Algorithm Core层、Data层
2. WHEN UI层需要数据 THEN System SHALL 通过 ViewModel 层获取数据，不直接访问 Repository 层或算法层
3. WHEN ViewModel层需要执行业务逻辑 THEN System SHALL 调用 Repository 层的方法，Repository 层封装算法调用和数据持久化
4. WHEN Repository层需要执行算法操作 THEN System SHALL 调用 Algorithm Core 层的 HybridTree 或 UnionFind 方法
5. WHEN 算法操作涉及耗时计算 THEN System SHALL 在子线程（Kotlin Coroutines 或 RxJava）中执行，避免阻塞主线程导致界面卡顿

### Requirement 9

**User Story:** 作为系统开发者，我希望系统使用 Room 数据库进行本地数据持久化，以便在应用重启后恢复数据状态。

#### Acceptance Criteria

1. WHEN System 初始化数据库 THEN System SHALL 创建 Room 数据库实例，包含 Book、Student、FineRule、BorrowRecord 四个实体表
2. WHEN System 需要存储图书信息 THEN System SHALL 将图书数据（ID、分类ID、名称、库存）持久化到 Book 表
3. WHEN System 需要存储学生信息 THEN System SHALL 将学生数据（ID、姓名、逾期状态）持久化到 Student 表
4. WHEN System 需要存储罚款规则 THEN System SHALL 将罚款规则数据（分类ID、单日罚款金额）持久化到 FineRule 表
5. WHEN System 需要存储借阅记录 THEN System SHALL 将借阅记录数据（学生ID、图书ID、借阅时间、归还时间、逾期天数）持久化到 BorrowRecord 表
6. WHEN System 启动 THEN System SHALL 从 Room 数据库加载数据并初始化 HybridTree 和 UnionFind 的内存状态

### Requirement 10

**User Story:** 作为系统开发者，我希望系统能够兼容 Android 7.0（SDK 24）及以上版本，以便覆盖更广泛的用户群体。

#### Acceptance Criteria

1. WHEN System 配置构建参数 THEN System SHALL 设置 minSdkVersion 为 24，targetSdkVersion 为 33
2. WHEN System 在 Android 7.0 设备上运行 THEN System SHALL 正常执行所有核心功能，包括算法操作、数据库访问、UI渲染
3. WHEN System 在 Android 13 设备上运行 THEN System SHALL 适配新版本的权限申请机制（如运行时权限）
4. WHEN System 使用加密存储 THEN System SHALL 使用 EncryptedSharedPreferences（需要 Android 6.0+）存储敏感数据
5. WHEN System 在不同 Android 版本上运行 THEN System SHALL 确保核心算法性能一致，单次操作耗时≤100ms
