# 实验3：Android 界面组件

## 一、工程说明

| 项目 | 内容 |
| --- | --- |
| 工程名 | Exp3_Components |
| 包名 | com.fjnu.mobilesoft.exp3 |
| 构建版本 | AGP 9.3.2 + Gradle 9.5.0，compileSdk 37，minSdk 24 |
| 语言 | Kotlin（传统 View 体系，不用 Compose） |

打开 `Exp3_Components` 目录同步后运行。动物图片（lion / tiger / monkey / dog / cat / elephant）
已经放进 `app/src/main/res/drawable`，就是实验3图片包里的原始素材。

## 二、五个实验的入口与代码位置

启动后是「实验3 界面组件」入口页，5 个按钮进入 5 个界面：

| 序号 | 实验 | Activity | 关键文件 |
| --- | --- | --- | --- |
| 1 | ListView + SimpleAdapter | `AnimalListActivity` | `item_animal.xml`、`activity_animal_list.xml` |
| 2 | 自定义布局 AlertDialog | `CustomDialogActivity` | `dialog_login.xml` |
| 3 | XML 定义选项菜单 | `MenuTestActivity` | `res/menu/menu_main.xml`、`activity_menu.xml` |
| 4 | ActionMode 上下文菜单 | `ActionModeActivity` | `res/menu/menu_action_mode.xml`、`item_action_mode.xml` |
| 5 | RecyclerView 列表 | `RecyclerViewActivity` | `AnimalAdapter.kt`、`activity_recycler.xml` |

## 三、实现要点

### 1. ListView + SimpleAdapter
- 列表项 `item_animal.xml`：左边 `TextView` 显示名称，右边 `ImageView` 显示图片（96dp 高）；
- 数据用 `List<Map<String, Any>>`，`mapOf("name" to ..., "image" to R.drawable.xxx)`，
  `SimpleAdapter` 的 `from = arrayOf("name","image")`、`to = intArrayOf(R.id.tvAnimalName, R.id.ivAnimal)`；
- 行之间 1dp 黑色分隔线；`item_animal_bg.xml` 让被选中的行变成淡青色高亮（黑字仍清晰）；
- 点击 → `Toast` 显示 "你选择了：X"；
- 点击同时发送通知：`setSmallIcon(R.mipmap.ic_launcher)`（用应用图标）、
  `setContentTitle(列表项内容)`、通知内容自拟；
- Android 8.0 建通知渠道；Android 13 的 `POST_NOTIFICATIONS` 权限在**第一次点击列表项时**才申请，
  避免一进界面就被系统权限框挡住列表。

### 2. 自定义布局的 AlertDialog
- `dialog_login.xml`：橙色 "ANDROID APP" 标题栏 + Username / Password 两个 `EditText`；
- `AlertDialog.Builder(this).setView(content)` 把布局塞进对话框，
  再用 `setNegativeButton("Cancel")`、`setPositiveButton("Sign in")` 加按钮；
- `show()` 之后设置窗口宽度为屏幕 88%，让对话框和截图一样是宽条状。

### 3. XML 定义菜单
`res/menu/menu_main.xml` 中三个一级项：
- 「字体大小」子菜单：小（10号字）/ 中（16号字）/ 大（20号字），
  点击后 `setTextSize(COMPLEX_UNIT_SP, 10/16/20)`；
- 「普通菜单项」，点击弹出 Toast；
- 「字体颜色」子菜单：红色 / 黑色，点击 `setTextColor(...)`。
测试文本是 `activity_menu.xml` 里的 "用于测试的内容"。

### 4. ActionMode 上下文菜单
- `ListView` 设 `choiceMode="multipleChoiceModal"`；
- `setMultiChoiceModeListener` 实现 `AbsListView.MultiChoiceModeListener`，
  `onCreateActionMode` 里 `mode.title = "1 selected"`，
  勾选数量变化时系统会自动把标题更新成 "N selected"；
- 菜单 `menu_action_mode.xml` 中有「完成」（对勾图标）和「删除」（垃圾桶图标）两项；
- 删除时按 `checkedItemPositions` 倒序删除，避免索引错位；
- 列表项背景 `item_action_bg.xml` 在选中（activated）时变蓝色；
- 安卓机器人图标 `ic_android_robot.png`，对勾和垃圾桶是矢量图 `ic_check.xml` / `ic_trash.xml`。

### 5. RecyclerView
- `AnimalAdapter` 继承 `RecyclerView.Adapter<AnimalViewHolder>`，用 `ViewHolder` 复用视图；
- 点击监听里用 `holder.bindingAdapterPosition` 取当前位置，保证滚动复用后点击对象不错位；
- 单击 → Toast 显示名称，并在列表末尾插入 "名称 #N"，`notifyItemInserted` 后立即刷新并滚到底部；
- 用 `LinearLayoutManager`，滚动正常、更新无错位。

## 四、验证要点

1. 列表滑动流畅，点击对象正确；
2. 点击后通知出现在状态栏（首次运行需允许通知权限）；
3. 对话框样式与截图一致，Cancel / Sign in 都能响应；
4. 菜单三个项三档字号、两种颜色都生效；
5. 长按进入 ActionMode，标题显示勾选数量，删除后列表同步。

## 环境相关的处理（必看）

1. **工程路径含中文**：AGP 默认会报 `Your project path contains non-ASCII characters`，
   所以 `gradle.properties` 里加了 `android.overridePathCheck=true`。
2. **Android 15 及以上强制全屏（edge-to-edge）**：targetSdk ≥ 35 时内容会顶到状态栏并被
   ActionBar 遮挡，因此 `activity_*.xml` 根节点都加了 `android:fitsSystemWindows="true"`；
   本身带 `padding` 的布局外面套了一层 `FrameLayout` 承担系统栏内边距，内层 padding 不受影响。
