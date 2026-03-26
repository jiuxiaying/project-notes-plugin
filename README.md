# Project Notes — Android Studio / IntelliJ IDEA Plugin

为 Android Studio 和 IntelliJ IDEA 的项目选择器添加自定义备注功能。备注直接显示在项目名称旁边，数据独立存储在 IDE 配置目录，不污染任何项目文件。

## 功能

- **项目选择器内联备注** — 打开项目下拉菜单时，每个项目名后面直接显示备注文字（如 `evoto-android  ·  生产环境主分支`）
- **工具栏快捷编辑** — 主工具栏左侧有一个备注按钮，显示当前项目的备注，点击弹出编辑面板
- **搜索过滤** — 弹出面板支持按项目名、路径、备注内容搜索
- **独立存储** — 备注数据保存在 IDE 全局配置目录 `options/project_notes.xml`，不在任何项目目录下
- **快捷键** — `Alt + N` 快速打开备注编辑面板

## 安装

1. 下载 `project-notes-plugin-1.0.0.zip`（或通过 `./gradlew buildPlugin` 自行构建）
2. 打开 Android Studio → **Settings → Plugins → ⚙️ → Install Plugin from Disk...**
3. 选择 zip 文件，重启 IDE

## 使用

### 查看备注

点击工具栏项目选择器下拉 → 每个项目名称后面会显示 `· 备注内容`

### 编辑备注

- 点击工具栏上的 📝 备注按钮，或按 `Alt + N`
- 弹出面板列出所有最近项目，每个项目下方有文本框
- 直接输入备注，自动保存

## 项目结构

```
src/main/
├── kotlin/com/github/projectnotes/
│   ├── ProjectNotesService.kt                  # 应用级持久化存储
│   ├── NotesRecentProjectListActionProvider.kt  # 覆盖项目列表，注入备注文字
│   ├── ProjectNotesPopupAction.kt               # 工具栏按钮 + 弹出编辑面板
│   └── ProjectNotesPanelBuilder.kt              # 编辑面板 UI
└── resources/META-INF/
    └── plugin.xml                               # 插件注册
```

### 核心模块说明

| 模块 | 说明 |
|------|------|
| `ProjectNotesService` | `PersistentStateComponent` 实现，以 `Map<项目路径, 备注>` 形式存储数据到 `project_notes.xml` |
| `NotesRecentProjectListActionProvider` | 通过 `overrides="true"` 替换 IntelliJ 内置的 `RecentProjectListActionProvider`，在每个 `ReopenProjectAction` 外包一层装饰器，将备注追加到项目显示名称后 |
| `ProjectNotesPopupAction` | `CustomComponentAction` 实现，在工具栏渲染自定义组件（圆角边框 + 备注文字），点击弹出编辑面板 |
| `ProjectNotesPanelBuilder` | 构建备注编辑面板：项目列表 + 搜索 + 可编辑文本框，支持实时保存和自动刷新 |

## 数据存储

备注以 XML 格式存储在 IDE 配置目录：

- **macOS**: `~/Library/Application Support/Google/AndroidStudio*/options/project_notes.xml`
- **Linux**: `~/.config/Google/AndroidStudio*/options/project_notes.xml`
- **Windows**: `%APPDATA%\Google\AndroidStudio*\options\project_notes.xml`

示例内容：

```xml
<application>
  <component name="ProjectNotes">
    <option name="notes">
      <map>
        <entry key="/Users/lei/work/Evoto-Android" value="生产环境主分支" />
        <entry key="/Users/lei/work/PixCake-Android" value="平板端适配版本" />
      </map>
    </option>
  </component>
</application>
```

## 构建

```bash
cd project-notes-plugin
./gradlew buildPlugin
```

输出文件：`build/distributions/project-notes-plugin-1.0.0.zip`

### 环境要求

- Gradle 9.0+
- JDK 17+
- IntelliJ Platform 2024.2+（Android Studio Ladybug 及更新版本）

## 兼容性

| IDE | 最低版本 |
|-----|---------|
| Android Studio | Ladybug (2024.2.1) |
| IntelliJ IDEA | 2024.2 |

## 许可证

MIT
