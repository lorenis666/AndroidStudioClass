# 实验1：Android 开发基础

## 一、工程说明

| 项目 | 内容 |
| --- | --- |
| 工程名 | Exp1_HelloWorld |
| 包名 | com.fjnu.mobilesoft.exp1 |
| 开发环境 | Android Studio Quail 4 (2026.1.4) / AGP 9.3.2 / Gradle 9.5.0 / JDK 21+ |
| compileSdk | 37（Android 17） |
| minSdk | 24 |
| 语言 | Kotlin |

直接用 Android Studio 打开 `Exp1_HelloWorld` 文件夹即可（File → Open → 选择该目录），
Gradle 会自动同步依赖，然后选择模拟器或真机运行 `app` 模块。

## 二、实验内容与对应代码

| 实验要求 | 实现位置 |
| --- | --- |
| 创建第一个 Android 工程 | 本工程即用 AS 空模板（Empty Views Activity）结构：`app/src/main` 下分 `java`、`res`、`AndroidManifest.xml` |
| 界面布局 | `res/layout/activity_main.xml`、`activity_second.xml` |
| 控件引用（findViewById） | `MainActivity.kt` |
| 事件处理（监听器） | `MainActivity.kt` 中的 `setOnClickListener` |
| 界面反馈（Toast） | 点击“打招呼”按钮时弹出问候语 |
| Activity 跳转与数据传递（Intent） | `SecondActivity.kt`，通过 `putExtra` / `getStringExtra` 传递姓名 |
| .gitignore（忽略构建产物） | 工程根目录 `.gitignore`，内容取自 GitHub 官方 Android.gitignore |

### 界面流程

1. 启动页显示 “Hello, Android!”、姓名输入框和两个按钮；
2. 输入姓名点击“打招呼” → 页面文本更新 + Toast 弹出 “Hello, xxx!”；
3. 点击“打开第二个 Activity” → 跳转到 `SecondActivity` 并显示收到的姓名，点击按钮可返回。

## 三、同步到 GitHub / Gitee 的操作步骤

工程已经初始化好 `.gitignore`（忽略 `build/`、`.gradle/`、`local.properties`、`.idea/` 等），
在 Android Studio 内的 Terminal 或系统命令行中执行：

```bash
# 1. 在 GitHub 上先创建空仓库（不要勾选 README），拿到仓库地址
# 2. 进入工程目录
cd Exp1_HelloWorld

# 3. 初始化本地仓库（若 AS 已自动初始化可跳过）
git init
git add .
git commit -m "实验1：Android开发基础"

# 4. 关联远程仓库并推送
git remote add origin https://github.com/<你的用户名>/<仓库名>.git
git branch -M main
git push -u origin main
```

也可以不敲命令，在 Android Studio 里操作：
`Git → GitHub → Share Project on GitHub`（或 Gitee 插件 `Push to Gitee`），
勾选 `app`、`gradle`、`build.gradle.kts`、`settings.gradle.kts` 等源码文件，
不要提交 `local.properties`（里面是本机 SDK 路径，换电脑就打不开）。

> `local.properties` 中写的是本机 SDK 路径 `D:\Android\sdk`。如果换到别的电脑，
> 让 Android Studio 重新同步或删掉该文件让 IDE 自动生成即可。

## 四、常见问题

- **Gradle 同步慢**：`settings.gradle.kts` 里已经配置了阿里云镜像，优先从国内源下载。
- **报 compileSdk 版本过高**：本工程按本机已装的 `android-37` 平台配置，
  若你的电脑只装了 36，把 `app/build.gradle.kts` 里的 `release(37)` 改成 `release(36)`，
  同时把 `targetSdk` 改成 36 即可。
- **JDK 版本**：AGP 9.x 需要 JDK 17 以上，Android Studio 自带的 JBR 已满足要求。

## 环境相关的处理（必看）

1. **工程路径含中文**：AGP 默认会报 `Your project path contains non-ASCII characters`，
   所以 `gradle.properties` 里加了 `android.overridePathCheck=true`。
2. **Android 15 及以上强制全屏（edge-to-edge）**：targetSdk ≥ 35 时内容会顶到状态栏并被
   ActionBar 遮挡，因此 `activity_*.xml` 根节点都加了 `android:fitsSystemWindows="true"`；
   本身带 `padding` 的布局外面套了一层 `FrameLayout` 承担系统栏内边距，内层 padding 不受影响。
