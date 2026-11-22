# 期中实验 · NotePad 记事本应用扩展

福建师范大学《移动软件开发》期中实验。

本项目在经典 **NotePad** 示例源码（`https://github.com/fjnu-cse/NotePad`，`com.example.android.notepad`）的基础上做功能扩展：
保留原有的 `ContentProvider + SQLite + ListActivity/Activity` 结构，按实验指导书要求补上「列表时间戳」和「按标题或内容查询」，并额外实现了 3 项附加功能。

## 一、功能一览

| 类别 | 功能 | 说明 |
| --- | --- | --- |
| 必做 1 | **列表条目显示时间戳** | 每条笔记第二行显示最后修改时间 `yyyy-MM-dd HH:mm`，并带内容预览 |
| 必做 2 | **按标题或内容查询** | 列表顶部搜索框，输入即过滤；SQL 条件 `title LIKE ? OR note LIKE ?`；无结果时提示 "No notes match your search." |
| 附加 1 | **笔记置顶** | 长按 → Pin to top / Unpin，置顶笔记标题前带 ★，并始终排在列表最前 |
| 附加 2 | **排序方式切换** | 菜单 Sort ▸ By modified time / By title，当前方式在菜单标题后打勾 |
| 附加 3 | **导出与分享** | 菜单 Export all notes 把全部笔记拼成文本走系统分享面板；长按菜单 Share 分享单条笔记 |
| 其他 | 删除二次确认 | 长按 → Delete 弹出确认框，显示笔记标题，避免误删 |
| 其他 | 空状态提示 | 无笔记 / 搜索无结果时显示对应提示文案 |

## 二、界面截图

| 列表（时间戳 + 内容预览） | 按内容搜索 | 长按菜单 |
| --- | --- | --- |
| ![列表](screenshots/01-list-timestamp.jpg) | ![搜索](screenshots/02-search.jpg) | ![菜单](screenshots/03-context-menu.jpg) |

| 置顶生效（★ 排最前） | 排序菜单 | 导出全部笔记 |
| --- | --- | --- |
| ![置顶](screenshots/04-pinned.jpg) | ![排序](screenshots/05-sort-menu.jpg) | ![导出](screenshots/06-export-all.jpg) |

| 删除确认 | 编辑界面 | 空列表 |
| --- | --- | --- |
| ![删除](screenshots/07-delete-confirm.jpg) | ![编辑](screenshots/08-editor.jpg) | ![空列表](screenshots/09-empty-list.jpg) |

> 截图取自 Pixel 10a 模拟器（Android 16 / API 37）实机运行，非设计稿。

## 三、实现要点

### 1. 数据层：新增 `pinned` 列

`NotePad.java`（契约类）新增字段与排序常量：

```java
public static final String COLUMN_NAME_PINNED = "pinned";
public static final String DEFAULT_SORT_ORDER  = "pinned DESC, modified DESC";
public static final String TITLE_SORT_ORDER    = "pinned DESC, title COLLATE NOCASE ASC";
```

`NotePadProvider.java`：建表语句增加 `pinned INTEGER DEFAULT 0`，projection map 增加该列，数据库版本 2 → 3
（`onUpgrade` 沿用原示例的“重建表”策略）。

### 2. 时间戳显示：`SimpleCursorAdapter` + `ViewBinder`

`noteslist_item.xml` 改成两行：`note_title`（标题）与 `note_sub`（时间戳 + 内容预览）。
`NotesList` 里用 `ViewBinder` 把 `modified` 毫秒值格式化为 `yyyy-MM-dd HH:mm`，
同时把正文压缩成一行、超出 28 字截断加省略号；置顶笔记标题前加 ★。

### 3. 查询：`TextWatcher` + `changeCursor`

顶部 `EditText` 的 `afterTextChanged` 里取关键字，构造：

```java
selection = "(title LIKE ? OR note LIKE ?)";
selectionArgs = new String[] { "%" + keyword + "%", "%" + keyword + "%" };
```

`ContentResolver.query(...)` 后 `adapter.changeCursor(cursor)`，旧游标由 adapter 自动关闭。

### 4. 置顶 / 排序 / 导出

- 置顶：长按菜单读取当前 `pinned` 值，`ContentValues` 取反后 `update`，再重新查询，排序即生效；
- 排序：两个排序常量切换，`onPrepareOptionsMenu` 里在菜单标题后缀 `✓` 标出当前方式；
- 导出：遍历整表拼成 `【标题】\n时间\n正文` 文本，`Intent.ACTION_SEND` + `createChooser` 调起分享面板。

### 5. 与 Android 15+ 的适配

targetSdk 37 会强制 edge-to-edge，内容默认顶到状态栏、被 ActionBar 压住。
`notes_list.xml` 与 `note_editor.xml` 的根节点都加了 `android:fitsSystemWindows="true"`，
让内容避开状态栏和标题栏（这一处是实机截图时发现并修掉的：修复前搜索框被状态栏盖住一半）。

## 四、目录结构

```
app/src/main/java/com/example/android/notepad/
├── NotePad.java            # 契约类：表名、URI、列名、排序常量（新增 pinned）
├── NotePadProvider.java    # ContentProvider：增删改查、projection map（新增 pinned 列）
├── NotesList.java          # 列表页：时间戳、搜索、置顶、排序、导出、删除确认
├── NoteEditor.java         # 编辑页：带横线的 LinedEditText，返回自动保存
├── TitleEditor.java        # 标题编辑对话框
└── NotesLiveFolder.java    # Live Folder（原示例保留）

app/src/main/res/
├── layout/notes_list.xml        # 新增：搜索框 + 列表 + 空状态
├── layout/noteslist_item.xml    # 改造：标题 + 时间戳/预览两行
├── layout/note_editor.xml       # 编辑页（加 fitsSystemWindows）
├── drawable/search_bg.xml       # 新增：搜索框圆角描边
├── menu/list_options_menu.xml   # 新增 Sort 子菜单、Export all notes
├── menu/list_context_menu.xml   # 新增 Share、Pin to top
└── values/strings.xml           # 新增界面文案
```

## 五、运行方式

用 Android Studio 打开本工程目录，等 Gradle 同步后点 ▶ 运行即可。

- 构建：AGP 9.3.2 + Gradle 9.5.0，compileSdk 37，minSdk 24，targetSdk 37，Java 11；
- 已在本机 `gradlew assembleDebug` 通过，并在 Pixel 10a（Android 16）模拟器上逐项验证；
- 原工程的旧构建配置（AGP 8.12.2 / Gradle 8.13 / compileSdk 23 / buildTools 23.0.1 / jcenter）在本机不可用，已按上表升级，Java 源码结构与原示例保持一致。

> 复现验证顺序：新建 2~3 条笔记 → 看列表时间戳 → 搜索框输入正文片段 → 长按置顶 → 菜单排序 → 导出全部笔记。

## 六、参考

- NotePad 源码：<https://github.com/fjnu-cse/NotePad>
- 源码解析：<https://blog.csdn.net/llfjfz/article/details/67638499>
