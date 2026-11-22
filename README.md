# AndroidStudioClass · 移动软件开发课程实验

福建师范大学《移动软件开发》（基于 Android 技术）课程实验源码仓库。

- 实验1：Android 开发基础（环境搭建、第一个工程、Intent）
- 实验2：Android 界面布局（线性布局 / 表格布局 / 约束布局 / Jetpack Compose）
- 实验3：Android 界面组件（ListView、对话框、菜单、ActionMode、RecyclerView）
- 期中实验：在 NotePad 示例源码上扩展时间戳显示、笔记查询与附加功能

## 目录结构

```
AndroidStudioClass/
├── Exp1_HelloWorld/      # 实验1：Hello World + 第二个 Activity
├── Exp2_Layout/          # 实验2：五种布局/Compose 小题，入口页按钮分别进入
├── Exp3_Components/      # 实验3：五个组件小题，入口页按钮分别进入
└── Midterm_NotePad/      # 期中实验：NotePad 扩展（时间戳、查询、置顶、排序、导出）
```

每个工程目录下都有一份 `README.md`，说明该实验的要求、对应 Activity / 布局文件、实现要点与验证步骤。

## 各实验完成情况

### 实验1 · 开发基础（Exp1_HelloWorld）

| 要求 | 实现 |
| --- | --- |
| 安装 Android Studio、创建第一个工程 | Gradle 工程结构完整，AGP 9.3.2 + Gradle 9.5.0，compileSdk 37，minSdk 24 |
| 界面显示 Hello Android | `MainActivity`：输入姓名 → 「打招呼」显示问候语 |
| Activity 跳转与传值 | 「打开第二个 ACTIVITY」用 Intent 跳转 `SecondActivity` 并传值，对方接收后显示 |
| 使用官方 .gitignore | 工程根目录 `.gitignore` 为 Android 官方模板 |

### 实验2 · 界面布局（Exp2_Layout）

| 小题 | 实现 |
| --- | --- |
| 线性布局 | 4 行 × 4 列 `TextView`（`layout_weight` 均分），显示 One,One … Four,Four |
| 表格布局 | `TableLayout` + `stretchColumns`，标题跨两列，菜单项含 Ctrl 快捷键与 ⊗ 图标 |
| 约束布局 · 计算器 | `ConstraintLayoutTest`，Input + 米色 0.0 显示框，16 键用水平链 + 垂直链铺满屏幕，带四则运算逻辑 |
| 约束布局 · 太空旅行 | 三分栏 Space Stations / Flights / Rovers + 绿色 DCA↔MARS 航线 + 星球火箭 + DEPART |
| Jetpack Compose | 「课程学习任务」列表，输入框 + 红色添加按钮、勾选删除线、「已完成：x / y」 |

### 实验3 · 界面组件（Exp3_Components）

| 小题 | 实现 |
| --- | --- |
| ListView + SimpleAdapter | 左文字右图，点击 Toast 提示并发送通知（图标为应用图标，标题为列表项内容） |
| 自定义布局 AlertDialog | 橙色 "ANDROID APP" 标题条 + Username / Password + Cancel / Sign in（`setView`） |
| XML 菜单 | 字体大小（10/16/20）、普通菜单项 Toast、字体颜色（红/黑） |
| ActionMode 上下文菜单 | 多选模式，标题显示 "N selected"，对勾 + 垃圾桶操作 |
| RecyclerView | Adapter + ViewHolder，点击 Toast 并在末尾新增记录，滚动复用不错位 |

### 期中实验 · NotePad 扩展（Midterm_NotePad）

| 类别 | 功能 |
| --- | --- |
| 必做 1 | 列表条目增加时间戳（`yyyy-MM-dd HH:mm`）+ 内容预览 |
| 必做 2 | 按标题或内容查询（顶部搜索框实时过滤，`title LIKE ? OR note LIKE ?`） |
| 附加 1 | 笔记置顶（★ 标记，置顶项排最前） |
| 附加 2 | 排序方式切换（按修改时间 / 按标题） |
| 附加 3 | 导出全部笔记、分享单条笔记 |

详细说明与界面截图见 [`Midterm_NotePad/README.md`](Midterm_NotePad/README.md)。

## 构建与运行

各工程均为标准 Android Studio 工程，`File > Open` 选择对应工程目录，同步后直接运行。

- 统一构建版本：AGP 9.3.2、Gradle 9.5.0、Kotlin 2.2.10（期中实验为 Java）、compileSdk 37、minSdk 24、Java 11；
- `local.properties` 未提交（换机器后由 Android Studio 自动生成，或手动写入 `sdk.dir`）；
- 工程路径含中文时 AGP 会报 `Your project path contains non-ASCII characters`，各工程 `gradle.properties` 中已加 `android.overridePathCheck=true`；
- 目标设备为 Android 16 / API 37，应用已适配 Android 15+ 的 edge-to-edge 强制全屏（布局根节点 `fitsSystemWindows="true"`）。

命令行构建：

```bash
# Windows
set JAVA_HOME=D:\Heima\JAVA\JDK
gradlew.bat assembleDebug
```

## 说明

- 全部工程均在 Android Studio + Pixel 10a 模拟器（Android 16 / API 37）上编译运行并逐界面核对；
- 期中实验基于官方 NotePad 示例源码（<https://github.com/fjnu-cse/NotePad>）扩展，保留其 `ContentProvider + SQLite` 结构，Java 源码在此基础上修改。
