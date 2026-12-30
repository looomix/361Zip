<p align="center"><img src="assets/logo.png" width="160" alt="361Zip Logo"></p>

<h1 align="center">361Zip</h1>

<p align="center"><b>极速 · 安全 · 纯净</b><br>开源、免费、无广告、无账号、完全本地离线的桌面压缩软件，内置 7-Zip 26.06 内核。</p>

<p align="center">
  <a href="https://github.com/looomix/361Zip/releases"><img alt="Release" src="https://img.shields.io/github/v/release/looomix/361Zip?display_name=tag&style=for-the-badge&color=1e7afa"></a>
  <a href="https://github.com/looomix/361Zip/actions/workflows/build.yml"><img alt="Build" src="https://img.shields.io/github/actions/workflow/status/looomix/361Zip/build.yml?style=for-the-badge&label=build"></a>
  <a href="LICENSE"><img alt="License" src="https://img.shields.io/github/license/looomix/361Zip?style=for-the-badge&color=ff8016"></a>
  <img alt="Platform" src="https://img.shields.io/badge/platform-Windows%20%7C%20Linux-0b5cff?style=for-the-badge">
</p>

361Zip 是一款**开源、免费、无广告、无账号、完全本地离线**的压缩文件管理器。
界面使用 Kotlin + Compose Multiplatform 桌面端原生渲染，压缩与解压由内置的 **7-Zip 26.06** 内核完成，
安装包自带内核，无需另装其他压缩软件即可使用。

---

## 功能特性

### 浏览与管理
- 桌面端布局：顶部品牌头 + 菜单栏 + 大图标工具栏 + 左侧导航栏 + 右侧文件列表 + 底部状态栏
- 打开压缩包即可像文件夹一样浏览：地址栏路径胶囊、前进 / 后退 / 上一级、输入路径直达
- 列表支持按 **名称 / 大小 / 类型 / 修改时间** 排序，支持实时搜索筛选
- 双击文件夹进入、双击压缩包直接打开、文件类型彩色徽标
- 最近压缩包记录（文件不存在时自动清理）、快速访问（主目录 / 桌面 / 文档 / 下载 / 图片 / 文件系统）与磁盘列表
- 支持**拖拽文件到窗口**，支持命令行参数 / 文件关联打开压缩包或目录
- **浅色 / 深色主题**一键切换
- 支持 **简体中文 / 繁體中文 / English / 한국어 / 日本語 / Русский / Deutsch / Français / Español / العربية** 10 种界面语言，可在设置中即时预览并切换，阿拉伯语自动启用从右到左布局

### 压缩
- 创建 **ZIP** 与 **7Z** 压缩包
- 四档压缩强度：存储 / 快速 / 标准 / 极限
- 支持向已有压缩包**追加文件**（ZIP / 7Z）
- 加密：ZIP 采用 **AES-256**；7Z 支持内容加密与**加密文件名**（`-mhe=on`）
- 单文件压缩默认输出到源文件所在目录，同名压缩包作为输入时自动生成 `xxx_压缩.zip`；多选默认以秒级时间戳命名并自动避让重名
- 支持跨文件夹 / 跨磁盘多选（按各自名称打包到压缩包根目录）；分卷压缩仅支持同一文件夹下的项目并会提前校验提示

### 解压
- **解压到**：默认解到压缩包同名子文件夹，默认跳过已有文件；先解到隐藏暂存目录，失败或取消时目标保持原样；覆盖前会提示同名冲突数量并二次确认
- **一键解压（智能解压）**：自动解到压缩包所在目录，若压缩包内只有一个顶层文件夹则消除多余嵌套，结果目录与压缩包同名
- 解压前**安全检测**：拦截 Zip Slip 路径穿越与可疑压缩炸弹，提示风险后再决定是否继续
- 密码错误 / 缺失自动弹窗询问，一次输入当前会话内复用

### 预览与维护
- **内置预览**：文本文件（UTF-8 / GB18030 自动回退，超大文本截断提示）与常见图片（PNG / JPG / GIF / BMP / WebP）直接查看
- 不支持预览的类型可“用系统程序打开”或提取到临时目录后查看
- **测试压缩包**完整性（CRC 校验）
- **删除压缩包内条目**（带二次确认）
- **压缩包信息**：格式、条目数、原始大小、压缩后大小、压缩率、加密状态等

### 快捷键

| 快捷键 | 功能 |
| --- | --- |
| `F5` | 刷新当前列表 |
| `Delete` | 删除选中的压缩包条目（输入框有焦点时不会误触发） |
| `Esc` | 关闭当前弹窗；任务进行中按 Esc 取消（带确认）；筛选框内清空并退出筛选 |
| `Ctrl + O` | 打开压缩包 |
| `Ctrl + F` | 聚焦筛选框 |
| `Ctrl + A` | 全选当前列表 |
| `Ctrl / Shift + 点击` | 多选或连续选择 |
| `输入文件名前缀` | 在列表中快速定位 |
| `Enter` | 打开所选项目；在弹窗中确认当前操作（危险确认默认聚焦取消） |
| `↑ / ↓ / Home / End` | 在文件列表中移动选择并自动滚动到可见位置 |
| `Backspace` | 返回上一级 |
| `Alt + ← / Alt + →` | 后退 / 前进 |

---

## 下载安装

前往 [Releases](https://github.com/looomix/361Zip/releases) 下载最新版本：

| 平台 | 文件 | 说明 |
| --- | --- | --- |
| Windows 10/11 x64 | `361Zip-1.1.3-windows-x64-setup.exe` | 多语言安装器（Inno Setup，启动先选择 10 种语言），按用户安装，可选桌面图标；安装时默认将全部支持格式设为 361Zip 打开 |
| Windows 10/11 x64 | `361Zip-1.1.3.msi` | MSI 企业部署安装包，自动创建快捷方式并注册全部支持格式的打开方式（按用户安装，无需管理员权限） |
| Windows 10/11 x64 | `361Zip-1.1.3-windows-x64-portable.zip` | 免安装绿色版，解压后运行 `361Zip.exe` |
| Linux x64 | `361Zip-1.1.3-linux-x64-portable.tar.gz` | 免安装版，解压后运行 `bin/361Zip` |
| Linux x64 | `361Zip_1.1.3_amd64.deb` | Debian / Ubuntu 安装包 |

> 发行包均已内置 7-Zip 26.06 内核，开箱即用。

---

## 支持的格式

| 操作 | 格式 |
| --- | --- |
| **创建 / 追加** | `7z`、`zip`（ZIP 支持 AES-256 加密；7Z 支持加密文件名） |
| **解压 / 列表 / 测试** | `7z`、`zip`、`rar`、`rar5`、`tar`、`gz`、`bz2`、`xz`、`zst`、`iso`、`cab`、`wim`、`tgz`、`tbz2`、`txz` 等 7-Zip 支持的全部格式 |

> ⚠️ **RAR 说明**：受 unRAR 许可限制，361Zip 仅支持**解压** RAR / RAR5，不支持创建或修改 RAR 压缩包；如需创建 RAR 压缩包，请使用支持 RAR 创建的外部工具。

---

## 从源码构建

### 环境要求

- JDK 21（推荐 Eclipse Temurin 21）
- Gradle 8.13（项目未提交 wrapper，可直接用系统 Gradle 或 `gradle/actions/setup-gradle`）
- Python 3.10+ 与 Pillow（用于由 `scripts/make_icon.py` 生成应用图标 PNG / ICO）
- 首次构建前需下载内核：
  - Linux / macOS：`bash scripts/fetch-7zip.sh`
  - Windows（PowerShell）：`powershell -ExecutionPolicy Bypass -File scripts\fetch-7zip.ps1`

### 常用命令

```bash
# 1. 拉取 7-Zip 26.06 官方二进制并校验 SHA-256（写入 src/main/resources/engine/，已被 .gitignore 忽略）
bash scripts/fetch-7zip.sh            # 同时准备 Linux(7zz) 与 Windows(7z.exe/7z.dll)；只取其一可传 linux 或 windows

# 2. 运行单元测试（25 项：压缩/解压往返、加密、智能解压、安全删除、追加、多选辅助、预检与路径归一化等）
python3 scripts/check_versions.py
gradle test

# 3. 直接运行
gradle run
# 也可以带参数打开目录或压缩包：
gradle run --args="/path/to/archive.zip"

# 4. 打包
gradle createDistributable      # 当前平台：生成免安装 app 镜像（build/compose/binaries/main/app/361Zip）
gradle packageMsi               # Windows：生成 MSI 安装包（需要 WiX Toolset 3）
gradle packageDeb               # Linux：生成 .deb

# Windows 现代安装器（需要 Inno Setup 6）：
python scripts\make_installer_art.py installer\assets
ISCC.exe installer\361Zip.iss
```

Windows 示例：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\fetch-7zip.ps1
python -m pip install pillow
gradle test
gradle createDistributable
gradle packageMsi
python scripts\make_installer_art.py installer\assets
& "C:\Program Files (x86)\Inno Setup 6\ISCC.exe" installer\361Zip.iss
```

`build.gradle.kts` 会自动调用 `scripts/make_icon.py` 生成 `build/icons/{icon.png, icon-256.png, icon-1024.png, icon.ico}`
并作为资源与应用图标打入包中。

### CI / 自动发布

`.github/workflows/build.yml` 在每次推送与 PR 时分别在 Linux 和 Windows 运行单元测试，并自动构建
Windows Inno Setup 安装器、MSI、绿色版与 Linux DEB/免安装包；推送 `v*` 标签（如 `v1.1.3`）时自动创建
GitHub Release 并附上全部产物与 `SHA256SUMS.txt`。

> Windows SmartScreen 对未签名安装包仍可能显示未知发布者提示；这需要代码签名证书才能消除，安装器视觉定制不能替代代码签名。

---

## 安全与隐私

- **完全本地处理**：不联网、不上传任何文件、没有遥测与统计
- **无广告、无弹窗、无会员、无账号**
- 密码仅在内存中用于本次会话，不会写入磁盘
- 解压前执行 Zip Slip 路径穿越与压缩炸弹检查
- 7-Zip 内核按官方 SHA-256 校验后下载，源码仓库不存放二进制文件

---

## 项目结构

```
361Zip/
├── assets/
│   └── logo.png                             # README 展示品牌 Logo（由 scripts/make_icon.py 生成）
├── build.gradle.kts                         # Compose Desktop 构建与打包配置
├── scripts/
│   ├── fetch-7zip.sh / fetch-7zip.ps1       # 下载并校验官方 7-Zip 26.06 内核
│   └── make_icon.py                         # Pillow 生成 1024px 品牌图标、PNG 与 ICO
├── src/main/kotlin/com/looomix/zip361/
│   ├── Main.kt                              # 窗口入口、快捷键、拖拽、命令行参数、文件关联
│   ├── core/
│   │   ├── Models.kt / Formats.kt           # 数据模型、格式化、自然排序
│   │   ├── SevenZip.kt                      # 7-Zip 进程封装、进度解析、取消、内核定位
│   │   ├── ArchiveService.kt                # 列表 / 压缩 / 解压 / 智能解压 / 测试 / 删除 / 预览 / 安全检查
│   │   ├── SettingsStore.kt                 # 偏好设置持久化（失败时回退 Properties）
│   │   └── FilePickers.kt                   # 原生文件 / 目录选择、系统打开
│   └── ui/
│       ├── Theme.kt / Controls.kt           # 配色、Logo、按钮、徽标等基础组件
│       ├── Header.kt / Sidebar.kt           # 品牌头、菜单、工具栏、侧边栏
│       ├── FileTable.kt                     # 地址栏、文件列表、状态栏
│       ├── Dialogs.kt                       # 压缩 / 解压 / 密码 / 预览 / 设置 / 关于 / 进度 / Toast
│       ├── AppState.kt                      # 应用状态与全部业务动作
│       └── App.kt                           # 根布局
└── src/test/kotlin/com/looomix/zip361/      # ArchiveService 核心单测
```

---

## 第三方组件与许可

- 本项目代码采用 [MIT License](LICENSE)，Copyright © 2026 looomix。
- 压缩内核 **7-Zip 26.06**（Copyright © 1999-2026 Igor Pavlov）以 **GNU LGPL-2.1-or-later** 为主许可发布，
  部分代码带 **unRAR license restriction**；完整说明见 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)，
  官方许可全文随内核位于 `src/main/resources/engine/License.txt`。

---

## 贡献与联系

- 提交 Issue / PR：<https://github.com/looomix/361Zip>
- 邮箱：<wu011111@gmail.com>

如果你喜欢这个项目，欢迎点一个 ⭐ Star 支持一下！