# Implementation Plan

- [ ] 1. 项目初始化和核心算法实现
  - 创建Android项目，配置Kotlin、Room、Coroutines等依赖
  - 实现HybridTree和UnionFind核心算法类
  - _Requirements: 7.1, 7.2, 7.3, 10.1_

- [ ] 1.1 创建Android项目结构
  - 使用Android Studio创建新项目，设置minSdkVersion=24, targetSdkVersion=33
  - 配置build.gradle依赖：Kotlin、Room、Coroutines、Material Design
  - 创建包结构：algorithm、data、repository、viewmodel、ui
  - _Requirements: 10.1, 8.1_

- [ ] 1.2 实现HybridTree算法类
  - 创建HybridTree.kt文件，实现双数组结构（dataTree、lazyTree）
  - 实现lowbit函数（二进制最低位运算）
  - 实现pushDown函数（Lazy Tag下推机制）
  - 实现updatePoint方法（单点更新，用于借书还书）
  - 实现updateRange方法（区间更新，用于罚款规则批量调整）
  - 实现queryRange方法（区间查询，用于库存统计）
  - 实现queryPoint方法（单点查询，用于罚款金额查询）
  - 添加详细注释，标注时间复杂度O(logn)和空间复杂度O(2n)
  - _Requirements: 7.1, 7.4_

- [ ]* 1.3 编写HybridTree属性测试
  - **Property 1: 单点更新后查询一致性**
  - **Validates: Requirements 2.3, 2.4**

- [ ]* 1.4 编写HybridTree属性测试
  - **Property 2: 区间更新后查询一致性**
  - **Validates: Requirements 4.3**

- [ ]* 1.5 编写HybridTree属性测试
  - **Property 3: 区间查询的可加性**
  - **Validates: Requirements 2.2**

- [ ]* 1.6 编写HybridTree属性测试
  - **Property 4: 单点查询与区间查询的等价性**
  - **Validates: Requirements 5.2**

- [ ]* 1.7 编写HybridTree属性测试
  - **Property 10: 时间复杂度验证**
  - **Validates: Requirements 7.4**

- [ ] 1.8 实现UnionFind算法类
  - 创建UnionFind.kt文件，实现三个数组（parent、rank、hasOverdue）
  - 实现find方法（路径压缩优化）
  - 实现unite方法（按秩合并优化）
  - 实现markOverdue方法（标记学生逾期）
  - 实现checkBorrowPermission方法（校验借阅权限）
  - 添加详细注释，标注时间复杂度逼近O(1)
  - _Requirements: 7.2, 7.5_

- [ ]* 1.9 编写UnionFind属性测试
  - **Property 5: 路径压缩后查询一致性**
  - **Validates: Requirements 3.1, 6.5**

- [ ]* 1.10 编写UnionFind属性测试
  - **Property 6: 标记逾期后权限校验失败**
  - **Validates: Requirements 3.2, 6.2**

- [ ]* 1.11 编写UnionFind属性测试
  - **Property 7: 未标记逾期的学生有借阅权限**
  - **Validates: Requirements 3.3**

- [ ]* 1.12 编写UnionFind属性测试
  - **Property 11: 时间复杂度验证**
  - **Validates: Requirements 7.5**

- [ ] 2. 数据层实现（Room数据库）
  - 创建Room数据库实体类和DAO接口
  - 实现数据库初始化逻辑
  - _Requirements: 9.1, 9.2, 9.3, 9.4, 9.5_

- [ ] 2.1 创建Room实体类
  - 创建Book实体类（id, categoryId, name, stock）
  - 创建Student实体类（id, name, passwordHash, hasOverdue）
  - 创建FineRule实体类（categoryId, dailyFineAmount）
  - 创建BorrowRecord实体类（id, studentId, bookId, borrowTime, returnTime, overdueDays）
  - 添加@Entity、@PrimaryKey、@ColumnInfo注解
  - _Requirements: 9.2, 9.3, 9.4, 9.5_

- [ ] 2.2 创建DAO接口
  - 创建BookDao接口（getAllBooks, getBooksByCategory, insertBook, updateBook）
  - 创建StudentDao接口（getStudentById, getAllStudents, insertStudent, updateStudent）
  - 创建FineRuleDao接口（getAllFineRules, getFineRuleByCategoryId, insertFineRule）
  - 创建BorrowRecordDao接口（getRecordsByStudentId, insertRecord, updateRecord）
  - 所有方法使用suspend关键字支持协程
  - _Requirements: 9.2, 9.3, 9.4, 9.5_

- [ ] 2.3 创建AppDatabase类
  - 创建AppDatabase抽象类，继承RoomDatabase
  - 添加@Database注解，声明所有实体类
  - 定义抽象方法返回各个DAO接口
  - 实现单例模式，确保数据库实例唯一
  - _Requirements: 9.1_

- [ ]* 2.4 编写数据持久化属性测试
  - **Property 17: 数据持久化后可查询**
  - **Validates: Requirements 9.2, 9.3, 9.4, 9.5**

- [ ] 3. Repository层实现
  - 封装算法调用和数据持久化逻辑
  - 实现错误处理和Result类型返回
  - _Requirements: 8.3, 8.4_

- [ ] 3.1 创建LibraryRepository类
  - 注入HybridTree（库存管理）和BookDao
  - 实现queryCategoryStock方法（调用HybridTree.queryRange）
  - 实现borrowBook方法（校验库存，调用HybridTree.updatePoint(-1)）
  - 实现returnBook方法（调用HybridTree.updatePoint(+1)）
  - 所有方法使用withContext(Dispatchers.Default)在子线程执行
  - 使用Result<T>类型封装返回值，处理异常
  - _Requirements: 2.2, 2.3, 2.4, 8.4, 8.5_

- [ ]* 3.2 编写LibraryRepository属性测试
  - **Property 12: 借书操作库存减少**
  - **Validates: Requirements 2.3**

- [ ]* 3.3 编写LibraryRepository属性测试
  - **Property 13: 还书操作库存增加**
  - **Validates: Requirements 2.4**

- [ ]* 3.4 编写LibraryRepository属性测试
  - **Property 14: 库存不足时借书失败**
  - **Validates: Requirements 2.3**

- [ ] 3.5 创建FineRepository类
  - 注入HybridTree（罚款计算）和FineRuleDao
  - 实现adjustFineRules方法（调用HybridTree.updateRange）
  - 实现queryFineAmount方法（调用HybridTree.queryPoint）
  - 实现calculateTotalFine方法（单日罚款 × 逾期天数）
  - 所有方法使用withContext(Dispatchers.Default)在子线程执行
  - _Requirements: 4.3, 5.2, 5.3, 8.4, 8.5_

- [ ]* 3.6 编写FineRepository属性测试
  - **Property 15: 罚款总额计算正确性**
  - **Validates: Requirements 5.3**

- [ ] 3.7 创建PermissionRepository类
  - 注入UnionFind和StudentDao
  - 实现checkBorrowPermission方法（调用UnionFind.checkBorrowPermission）
  - 实现markStudentOverdue方法（调用UnionFind.markOverdue）
  - 所有方法使用withContext(Dispatchers.Default)在子线程执行
  - _Requirements: 3.1, 6.2, 8.4, 8.5_

- [ ]* 3.8 编写Repository层属性测试
  - **Property 20: 算法操作在子线程执行**
  - **Validates: Requirements 8.5**

- [ ] 4. ViewModel层实现
  - 处理UI事件，管理UI状态
  - 调用Repository层方法
  - _Requirements: 8.2, 8.3_

- [ ] 4.1 创建LoginViewModel类
  - 定义LoginUiState（Loading, Success, Error）
  - 实现login方法（验证凭证，初始化UnionFind）
  - 实现saveCredentials方法（使用EncryptedSharedPreferences存储）
  - 实现autoLogin方法（读取存储的凭证，自动登录）
  - 使用StateFlow管理UI状态
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5, 10.4_

- [ ]* 4.2 编写LoginViewModel属性测试
  - **Property 19: 加密存储后数据可恢复**
  - **Validates: Requirements 1.2, 10.4**

- [ ] 4.3 创建LibraryViewModel类
  - 定义LibraryUiState（Loading, Success, Error）
  - 实现loadCategories方法（加载图书分类列表）
  - 实现queryCategoryStock方法（查询分类库存）
  - 实现borrowBook方法（调用PermissionRepository校验权限，调用LibraryRepository借书）
  - 实现returnBook方法（调用LibraryRepository还书）
  - 使用StateFlow管理UI状态，使用LiveData通知UI更新
  - _Requirements: 2.1, 2.2, 2.3, 2.4, 3.1_

- [ ] 4.4 创建FineViewModel类
  - 定义FineUiState（Loading, Success, Error）
  - 实现loadFineRules方法（加载罚款规则列表）
  - 实现adjustFineRules方法（批量调整罚款规则）
  - 实现calculateFine方法（计算逾期罚款总额）
  - 实现formatAmount方法（格式化金额显示，如18角=1.8元）
  - 使用StateFlow管理UI状态
  - _Requirements: 4.1, 4.3, 5.2, 5.3, 5.5_

- [ ]* 4.5 编写FineViewModel属性测试
  - **Property 16: 金额格式化正确性**
  - **Validates: Requirements 5.5**

- [ ] 4.6 创建PermissionViewModel类
  - 定义PermissionUiState（Loading, Success, Error）
  - 实现loadStudents方法（加载学生列表）
  - 实现checkPermission方法（校验学生借阅权限）
  - 实现markOverdue方法（标记学生逾期）
  - 使用StateFlow管理UI状态
  - _Requirements: 3.1, 3.5, 6.1, 6.2, 6.5_

- [ ] 5. UI层实现 - 登录模块
  - 实现登录界面和逻辑
  - _Requirements: 1.1, 1.2, 1.3, 1.4_

- [ ] 5.1 创建LoginActivity布局
  - 使用ConstraintLayout作为根布局
  - 添加学生ID输入框（EditText）
  - 添加密码输入框（EditText，inputType=textPassword）
  - 添加"记住密码"复选框（CheckBox）
  - 添加"自动登录"复选框（CheckBox）
  - 添加登录按钮（Button）
  - 使用Material Design组件（TextInputLayout、MaterialButton）
  - _Requirements: 1.1_

- [ ] 5.2 实现LoginActivity逻辑
  - 绑定ViewModel（使用ViewModelProvider）
  - 监听登录按钮点击事件，调用ViewModel.login
  - 观察LoginUiState，根据状态更新UI（显示加载动画、错误提示、跳转主界面）
  - 实现"记住密码"和"自动登录"逻辑
  - 在onCreate中检查自动登录状态
  - _Requirements: 1.1, 1.2, 1.3, 1.4_

- [ ] 6. UI层实现 - 图书库存管理模块
  - 实现图书库存管理界面
  - _Requirements: 2.1, 2.2, 2.3, 2.4, 2.6_

- [ ] 6.1 创建MainActivity和LibraryFragment布局
  - MainActivity使用BottomNavigationView实现底部导航
  - LibraryFragment使用RecyclerView展示图书分类列表
  - 每个分类项显示：分类名称（TextView）、库存数量（TextView）、库存进度条（ProgressBar）
  - 添加借书按钮（Button）和还书按钮（Button）
  - _Requirements: 2.1_

- [ ] 6.2 创建LibraryAdapter（RecyclerView适配器）
  - 实现ViewHolder，绑定分类数据到视图
  - 实现点击事件监听（点击分类项、点击借书按钮、点击还书按钮）
  - 实现局部刷新逻辑（使用notifyItemChanged而非notifyDataSetChanged）
  - _Requirements: 2.1, 2.6_

- [ ] 6.3 实现LibraryFragment逻辑
  - 绑定LibraryViewModel
  - 在onViewCreated中调用ViewModel.loadCategories加载数据
  - 观察LibraryUiState，根据状态更新RecyclerView
  - 实现借书逻辑：点击借书按钮 → 弹出确认对话框 → 调用ViewModel.borrowBook
  - 实现还书逻辑：点击还书按钮 → 弹出确认对话框 → 调用ViewModel.returnBook
  - 处理错误状态（显示Toast或Snackbar提示）
  - _Requirements: 2.2, 2.3, 2.4_

- [ ]* 6.4 编写UI层性能属性测试
  - **Property 8: HybridTree 操作性能保证**
  - **Validates: Requirements 2.5, 4.4, 5.4**

- [ ]* 6.5 编写UI层性能属性测试
  - **Property 9: UnionFind 操作性能保证**
  - **Validates: Requirements 3.4, 6.4**

- [ ] 7. UI层实现 - 罚款规则管理模块（管理员端）
  - 实现罚款规则管理界面
  - _Requirements: 4.1, 4.2, 4.3, 4.5, 5.1, 5.2, 5.3_

- [ ] 7.1 创建FineManagementFragment布局
  - 使用RecyclerView展示罚款规则列表
  - 每个规则项显示：分类名称（TextView）、单日罚款金额（TextView）
  - 添加"批量调整"按钮（FloatingActionButton）
  - 添加"罚款计算"按钮（Button）
  - _Requirements: 4.1_

- [ ] 7.2 实现FineManagementFragment逻辑
  - 绑定FineViewModel
  - 在onViewCreated中调用ViewModel.loadFineRules加载数据
  - 实现批量调整逻辑：点击按钮 → 弹出输入对话框（输入起始分类ID、结束分类ID、调整金额） → 调用ViewModel.adjustFineRules
  - 实现罚款计算逻辑：点击按钮 → 弹出输入对话框（输入图书分类ID、逾期天数） → 调用ViewModel.calculateFine → 显示结果弹窗
  - 观察FineUiState，根据状态更新UI
  - _Requirements: 4.2, 4.3, 5.1, 5.2, 5.3_

- [ ] 8. UI层实现 - 权限校验模块
  - 实现权限校验和逾期管理界面
  - _Requirements: 3.1, 3.2, 3.5, 6.1, 6.2, 6.3_

- [ ] 8.1 创建PermissionCheckFragment布局
  - 使用RecyclerView展示学生列表
  - 每个学生项显示：学生ID（TextView）、姓名（TextView）、逾期状态（TextView，显示"有逾期记录"或"无逾期记录"）
  - 添加"标记逾期"按钮（Button）
  - 添加"权限校验"按钮（Button）
  - _Requirements: 6.1_

- [ ] 8.2 实现PermissionCheckFragment逻辑
  - 绑定PermissionViewModel
  - 在onViewCreated中调用ViewModel.loadStudents加载数据
  - 实现标记逾期逻辑：点击按钮 → 弹出输入对话框（输入学生ID） → 调用ViewModel.markOverdue → 更新列表显示
  - 实现权限校验逻辑：点击按钮 → 弹出输入对话框（输入学生ID） → 调用ViewModel.checkPermission → 显示结果弹窗
  - 观察PermissionUiState，根据状态更新UI
  - _Requirements: 3.1, 3.2, 3.5, 6.2, 6.3_

- [ ] 9. 数据初始化和算法状态加载
  - 实现应用启动时的数据加载逻辑
  - _Requirements: 1.5, 9.6_

- [ ] 9.1 创建DataInitializer类
  - 实现initializeAlgorithms方法（从数据库加载数据，初始化HybridTree和UnionFind）
  - 实现loadStockData方法（从BookDao加载图书数据，初始化库存HybridTree）
  - 实现loadFineRuleData方法（从FineRuleDao加载罚款规则，初始化罚款HybridTree）
  - 实现loadStudentData方法（从StudentDao加载学生数据，初始化UnionFind）
  - 在Application类的onCreate中调用初始化方法
  - _Requirements: 1.5, 9.6_

- [ ]* 9.2 编写数据初始化属性测试
  - **Property 18: 数据库初始化后算法状态一致**
  - **Validates: Requirements 9.6**

- [ ] 10. 第一次检查点 - 确保所有测试通过
  - 运行所有单元测试和属性测试
  - 确保核心算法功能正确
  - 确保数据持久化正常
  - 如有问题，询问用户并解决

- [ ] 11. Android版本兼容性适配
  - 适配不同Android版本的特性
  - _Requirements: 10.2, 10.3, 10.4, 10.5_

- [ ] 11.1 实现权限申请逻辑
  - 在Android 6.0+上使用运行时权限申请
  - 在Android 13+上适配新的权限申请机制
  - 处理权限拒绝的情况
  - _Requirements: 10.3_

- [ ] 11.2 实现加密存储适配
  - 使用EncryptedSharedPreferences存储敏感数据（密码）
  - 处理Android 6.0以下版本的降级方案（使用普通SharedPreferences）
  - _Requirements: 10.4_

- [ ]* 11.3 编写跨版本性能测试
  - **Property 21: 跨版本性能一致性**
  - **Validates: Requirements 10.5**

- [ ] 12. 性能优化和测试
  - 验证性能指标
  - _Requirements: 2.5, 3.4, 4.4, 5.4, 7.4, 7.5_

- [ ] 12.1 实现性能监控工具
  - 创建PerformanceMonitor类，记录算法操作耗时
  - 在Repository层的每个方法中添加耗时监控
  - 当操作耗时超过100ms时，记录警告日志
  - _Requirements: 2.5, 3.4, 4.4, 5.4_

- [ ]* 12.2 运行性能测试套件
  - 测试HybridTree在不同数据规模（1000、10000、100000）下的性能
  - 测试UnionFind在不同学生数量下的性能
  - 验证所有核心操作耗时≤100ms
  - _Requirements: 2.5, 3.4, 4.4, 5.4, 7.4, 7.5_

- [ ] 13. 集成测试和端到端测试
  - 测试完整的用户流程
  - _Requirements: 所有需求_

- [ ]* 13.1 编写借书流程集成测试
  - 测试完整流程：登录 → 权限校验 → 库存查询 → 借书 → 库存更新
  - 验证流程总耗时≤100ms
  - _Requirements: 1.1, 3.1, 2.2, 2.3_

- [ ]* 13.2 编写罚款计算流程集成测试
  - 测试完整流程：加载罚款规则 → 批量调整 → 查询单日罚款 → 计算总罚款
  - _Requirements: 4.1, 4.3, 5.2, 5.3_

- [ ]* 13.3 编写逾期管理流程集成测试
  - 测试完整流程：加载学生列表 → 标记逾期 → 权限校验失败
  - _Requirements: 6.1, 6.2, 3.2_

- [ ] 14. 最终检查点 - 确保所有测试通过
  - 运行所有测试（单元测试、属性测试、集成测试、UI测试、性能测试）
  - 验证所有需求都已实现
  - 验证所有正确性属性都有对应的测试
  - 如有问题，询问用户并解决
