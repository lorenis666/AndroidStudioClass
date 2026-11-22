# 实验2：Android 界面布局

## 一、工程说明

| 项目 | 内容 |
| --- | --- |
| 工程名 | Exp2_Layout |
| 包名 | com.fjnu.mobilesoft.exp2 |
| 构建版本 | AGP 9.3.2 + Gradle 9.5.0，compileSdk 37，minSdk 24 |
| 界面技术 | XML 布局（LinearLayout / TableLayout / ConstraintLayout）+ Jetpack Compose |

用 Android Studio 打开 `Exp2_Layout` 目录，同步后运行 `app`。
`app/src/main/res/drawable` 下的图片就是实验2图片包里的原始素材
（`space_station_icon.png`、`rocket_icon.png`、`rover_icon.png`、
`double_arrows.png`、`single_arrow.png`、`galaxy.png`）。

## 二、五个实验的入口与代码位置

启动 App 后是「实验2 界面布局」入口页，5 个按钮分别进入 5 个界面：

| 序号 | 实验 | Activity | 布局文件 |
| --- | --- | --- | --- |
| 1 | 线性布局（4×4 单元格） | `LinearLayoutActivity` | `res/layout/activity_linear.xml` |
| 2 | 表格布局（菜单表格） | `TableLayoutActivity` | `res/layout/activity_table.xml` |
| 3 | 约束布局 1（计算器） | `CalculatorActivity` | `res/layout/activity_calculator.xml` |
| 4 | 约束布局 2（太空旅行） | `SpaceTravelActivity` | `res/layout/activity_space.xml` |
| 5 | Compose（课程学习任务） | `ComposeActivity` | `ComposeActivity.kt` 内直接写 UI |

## 三、每个实验的实现要点

### 1. 线性布局
外层 4 个水平 `LinearLayout` 代表 4 行，每行内 4 个 `TextView`
用 `layout_width=0dp` + `layout_weight=1` 均分宽度，
单元格背景 `cell_border.xml` 是白色填充 + 1dp 黑色描边。

### 2. 表格布局
`TableLayout` 设置 `stretchColumns="0"`，第一列自动拉伸放菜单项，
第二列放快捷键；标题行用 `layout_span="2"` 跨两列居中。
行与行之间的横线由 `row_bg.xml`（layer-list 底部 1dp 线）实现。

### 3. 约束布局 1（计算器）
- "Input" 文字、"0.0" 数值框、16 个按键全部用约束定位；
- 每一行 4 个按键构成一条**水平链**（`layout_constraintHorizontal_chainStyle="spread"`），
  配合 `layout_width=0dp` 自动等分；每一列 4 个按键又构成一条**垂直链**，
  首行接"0.0"显示框、末行接父容器底部，所以整个键盘会自动撑满屏幕且行距均匀；
- 按键背景 `key_bg.xml` 是带按下状态的 selector；
- 按键带真实计算逻辑：`CalculatorActivity` 里用两个栈做四则运算，
  `→` 为退格，`=` 求值（乘号内部用 `*`，界面显示为 `×`）。

### 4. 约束布局 2（太空旅行）
- 顶部三栏用两个竖向 `Guideline`（33.3% / 66.6%）切成三等份，
  图标与文字居中对齐，中间加 1dp 分隔线；
- 绿色航线条是一个铺满宽度的 `View`，"DCA"、"MARS" 文字压在它上面，
  中间的白色方块（含双箭头图标）用 `ConstraintLayout` 居中覆盖；
- "One Way" 用横向 `LinearLayout` + 橙色背景 + 白色圆点；
- 星球图片与火箭图片用上下约束 + `vertical_bias` 定位；
- 底部 "DEPART" 贴住父容器底部，点击弹出 Toast。

### 5. Compose
`ComposeActivity` 用 `setContent {}` 直接声明式写 UI：
- `Column` 放标题（红色 26sp 加粗）、输入行、已完成统计、`LazyColumn` 列表；
- `OutlinedTextField` + 红色 `Button` 组成输入行；
- 状态用 `mutableStateOf` / `mutableStateListOf` 管理，
  勾选 `Checkbox` 后删除线、文字颜色、"已完成：x / y" 同步变化；
- 点击"删除"从列表中移除对应任务；
- 点击"添加"把输入内容加入列表（可测试新增"复习 LazyColumn"）。

## 四、运行效果对照

和实验指导书上的截图一致：
线性布局是 4×4 的 One,One … Four,Four 网格；
表格布局是 Hello TableLayout + Open/Save/Save As/Import/Export/Quit；
计算器是 Input + 0.0 + 7 8 9 → / 4 5 6 × / 1 2 3 + / . 0 = -；
太空旅行是 Space Stations / Flights / Rovers + DCA→MARS + One Way + 1 Traveller + DEPART；
Compose 是"课程学习任务"页面。

## 五、两个环境相关的处理（必看）

1. **工程路径含中文**：AGP 默认会报
   `Your project path contains non-ASCII characters`，
   所以 `gradle.properties` 里加了 `android.overridePathCheck=true`。
2. **Android 15 及以上强制全屏（edge-to-edge）**：
   在 Android 15/16 的设备或模拟器上，targetSdk ≥ 35 的应用默认内容会顶到状态栏，
   并被 ActionBar 盖住。因此每个 `activity_*.xml` 的根节点都加了
   `android:fitsSystemWindows="true"`；本身带 `padding` 的布局（入口页、表格布局）
   外面套了一层 `FrameLayout`，由它承担系统栏内边距，内层原来的 padding 不受影响。

> 子 Activity 都是 `exported="false"`，用 adb 只能 `am start` 入口 `MainActivity`，
> 再从入口按钮点进去。
