# 第三方组件与许可声明 / Third-Party Notices

361Zip 自身以 MIT 许可证开源。应用在运行时调用 **7-Zip 26.06** 作为压缩/解压内核，
7-Zip 以独立程序形式随应用一起分发（`7z.exe` / `7z.dll` 或 `7zz`），未修改其代码。

## 7-Zip 26.06

- 项目主页：<https://www.7-zip.org/>
- 源码仓库：<https://github.com/ip7z/7zip>
- 版权：Copyright (C) 1999-2026 Igor Pavlov
- 许可：GNU LGPL-2.1-or-later（大部分代码）；部分代码附带 **unRAR license restriction**；
  部分代码为 BSD 3-clause / BSD 2-clause。
- 完整许可文本随内核二进制一同分发（`src/main/resources/engine/License.txt`，
  来源于官方发行包），并可在 <https://www.7-zip.org/license.txt> 查看。

### unRAR 限制说明

7-Zip 中包含的 RAR 解压代码基于 unRAR 源码，其许可限制如下（摘自 7-Zip License.txt）：

> The "unRAR license restriction" applies to the code that is used to extract RAR archives.
> This code cannot be used to create a RAR-compatible archiver. You can use this code
> only to extract RAR archives.

对应到 361Zip 的行为：

- **361Zip 仅使用 7-Zip 解压 RAR / RAR5 压缩包，不提供创建、修改或加密 RAR 压缩包的功能。**
- 361Zip 不包含任何由 unRAR 代码派生的 RAR 写入器。
- 若需要创建 RAR 压缩包，请使用 RARLAB 的官方 WinRAR。

## 其他

- **Kotlin / Compose Multiplatform (JetBrains)**：Apache License 2.0
- **kotlinx.coroutines**：Apache License 2.0
- **Material Icons Extended**：Apache License 2.0

7-Zip 官方发行包下载地址与 SHA-256 校验值记录在 `scripts/fetch-7zip.sh` 与
`scripts/fetch-7zip.ps1` 中；仓库本身不提交 7-Zip 二进制文件。