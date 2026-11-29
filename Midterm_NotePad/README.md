# 期中实验 · 我的笔记（iOS 玻璃质感版）

福建师范大学《移动软件开发》期中实验。

工程在保留 `ContentProvider + SQLite + Activity` 结构的前提下，把 NotePad 示例改造成「我的笔记」：
iOS 备忘录那样的磨砂玻璃界面，并补上「编辑页返回按钮 / 新建笔记插入图片 / 笔记颜色铺满整卡」等需求。

## 一、这一版做了什么

### 视觉

| 项目 | 说明 |
| --- | --- |
| 磨砂玻璃底图 | 渐变壁纸 + 三团柔光色斑（`drawable/bg_wallpaper.xml`），卡片半透明浮在上面 |
| 玻璃卡片 | 圆角 22dp、1dp 白色描边、竖向「上亮下淡」渐变高光、4dp 阴影（`NoteColors.cardDrawable()`） |
| 玻璃控件 | 顶栏按钮、搜索框、色板圆点、空态插画统一白玻璃圆形/胶囊造型 |
| 全屏沉浸 | 透明状态栏 + 深色图标，页面 `fitsSystemWindows` 避开状态栏 |

### 功能

| 类别 | 功能 | 说明 |
| --- | --- | --- |
| 需求 | **编辑页顶部返回按钮** | 左上角圆形返回键，与系统返回走同一套 `saveAndFinish()`；Android 13+ 额外注册 `OnBackInvokedCallback`，手势返回同样生效 |
| 需求 | **新建笔记可导入图片** | 底部「图片」按钮 → `ACTION_OPEN_DOCUMENT` 多选（最多 9 张）→ 复制进应用私有目录 `files/images/` → 缩略图条展示，点击全屏查看，长按移除 |
| 需求 | **笔记颜色铺满整卡** | 9 色色板，选中后整张卡片（列表卡片、网格卡片、编辑卡片）底色铺满，文字颜色按底色亮度自动反转 |
| 加分 | 列表 / 网格双视图 | 顶栏切换按钮，选择写入 `SharedPreferences`，网格卡片带标题 + 正文预览 + 时间 |
| 加分 | 删除可撤销 | 删除后底部弹出「已删除「xxx」 撤销」，5 秒内可原样插回，超时才真正删除图片文件；撤销条出现时收起 + 按钮避免叠层 |
| 加分 | 草稿自动保存 | `onPause` 静默写库；空白新建笔记（无标题/正文/图片）退出时自动丢弃，异常退出的空行下次进列表时清理 |
| 保留 | 时间戳、搜索、置顶、分享、改标题 | 沿用上一版能力，条目第二行显示「时间 + 内容预览」 |
| 保留 | 空态引导 | 无笔记时显示插画 + 「还没有笔记 / 点右下角 + 写下第一条笔记」 |

## 二、界面截图

| 列表（整卡着色） | 网格视图 |
| --- | --- |
| ![列表](screenshots/glass-01-list.png) | ![网格](screenshots/glass-02-grid.png) |

| 编辑页（图片条 + 色板） | 新建笔记 |
| --- | --- |
| ![编辑](screenshots/glass-03-editor-images.png) | ![新建](screenshots/glass-04-create.png) |

| 换色即时生效 | 搜索过滤 | 删除撤销 |
| --- | --- | --- |
| ![换色](screenshots/glass-05-color.png) | ![搜索](screenshots/glass-06-search.png) | ![撤销](screenshots/glass-07-undo.png) |

> 截图取自 Pixel 10a 模拟器（Android 16 / API 37）实机运行。

## 三、实现要点

### 1. 玻璃视觉怎么来的

- `values/colors.xml`：文字色、玻璃白（`#D9FFFFFF`）、9 色淡彩色板、壁纸渐变与柔光色；
- `drawable/bg_wallpaper.xml`：底色线性渐变 + 3 个 `type="radial"` 柔光层，模拟毛玻璃背后的模糊色块；
- `drawable/glass_card.xml` / `circle_glass.xml` / `pill_search.xml`：半透明白 + 白描边；
- `NoteColors.cardDrawable()`：按笔记颜色生成 `GradientDrawable`（`TOP_BOTTOM`，顶部混 30% 白、底部 4% 白），
  一张卡片就是一块「有色玻璃」，颜色铺满而不是只画一个小色点。

### 2. 数据层：数据库 3 → 4

`NotePad.java` 新增：

```java
public static final String COLUMN_NAME_COLOR  = "color";   // 0~8 色板索引
public static final String COLUMN_NAME_IMAGES = "images";  // 逗号分隔的图片文件名
```

`NotePadProvider.java`：建表加 `color INTEGER DEFAULT 0`、`images TEXT`，projection map 同步；
`DATABASE_VERSION` 升到 4，`onUpgrade` 改为**只 `ALTER TABLE ADD COLUMN`**，老数据（标题/正文/置顶/时间）全部保留。

### 3. 返回按钮与系统返回

```java
findViewById(R.id.btn_back).setOnClickListener(v -> saveAndFinish());
// Android 13+ 预测式返回默认启用，只重写 onBackPressed 收不到手势返回
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::saveAndFinish);
}
```

`saveAndFinish()` 里：内容为空（无标题、无正文、无图片）则删除这条草稿，否则写回标题/正文/颜色/图片并 `finish()`。

### 4. 图片导入

```java
Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
intent.addCategory(Intent.CATEGORY_OPENABLE);
intent.setType("image/*");
intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
```

`onActivityResult` 里用 `NoteImages.importFrom()` 把选中图片复制到 `files/images/`，文件名形如
`img_<时间戳>_<随机>.img`，数据库只存文件名；列表与编辑页读取时按 `inSampleSize` 缩放并用 `LruCache` 缓存，
避免原图直接进内存。

### 5. 删除撤销

`deleteWithUndo()` 先把整行读成 `ContentValues` 暂存，再删除行并弹出撤销条；
`undoDelete()` 用同一份 `ContentValues` 重新 `insert`（同一条笔记会拿到新的 `_id`，内容不变）；
5 秒超时后才 `NoteImages.deleteAll()` 清理图片文件。

## 四、目录结构

```
app/src/main/java/com/example/android/notepad/
├── NotePad.java            # 契约类：新增 color / images 列
├── NotePadProvider.java    # ContentProvider：建表、projection map、v3→v4 升级
├── NoteColors.java         # 新增：9 色色板、整卡渐变着色、文字深浅判断
├── NoteImages.java         # 新增：图片导入/缩略图解码/列表拆分/删除
├── NotesList.java          # 列表页：双适配器、列表/网格、搜索、置顶、删除撤销
├── NoteEditor.java         # 编辑页：玻璃顶栏、返回、色板、图片条、自动保存
├── TitleEditor.java        # 标题编辑对话框（原示例保留）
└── NotesLiveFolder.java    # Live Folder（原示例保留）

app/src/main/res/
├── layout/notes_list.xml          # 壁纸 + 大标题 + 搜索胶囊 + ListView/GridView + 空态 + 撤销条 + FAB
├── layout/noteslist_item.xml      # 列表玻璃卡片：标题 / 时间+预览 / 缩略图+张数角标
├── layout/notes_grid_item.xml     # 网格方块卡片：标题 / 预览 / 时间
├── layout/note_editor.xml         # 玻璃顶栏 + 书写卡片 + 图片条 + 色板
├── drawable/                      # bg_wallpaper、glass_card、circle_glass、pill_search、各类图标
├── values/colors.xml styles.xml strings.xml
└── menu/                          # 列表菜单、上下文菜单、编辑页菜单
```

## 五、运行方式

用 Android Studio 打开本目录，Gradle 同步后点 ▶ 运行（或 `Shift + F10`）。

- 构建：AGP 9.3.2 + Gradle 9.5.0，compileSdk 37，minSdk 24，targetSdk 37，Java 11；
- 已用 `gradlew assembleDebug` 编译通过（`app-debug.apk` 约 950 KB），并在 Pixel 10a（Android 16 / API 37）模拟器上逐项验证：
  列表整卡着色 → 网格切换 → 新建笔记换色 → 导入图片 → 返回列表 → 搜索过滤 → 删除后撤销。

## 六、说明

- 数据库升级会保留旧笔记，但**旧版本应用的图片目录不存在**时图片列为空，属于正常现象。
- 若 Android Studio 与命令行同时构建，可能因 Gradle / AAPT2 守护进程抢占导致 `Process unexpectedly exit`；
  本工程 `gradle.properties` 已固定堆内存并关闭并行构建，遇到时先 `gradlew --stop` 再重新运行即可。

## 七、参考

- NotePad 源码：<https://github.com/fjnu-cse/NotePad>
- 源码解析：<https://blog.csdn.net/llfjfz/article/details/67638499>
