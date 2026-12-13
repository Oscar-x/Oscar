# 拾页

在浏览器打开 index.html（本地开发文件名为「拾页.html」）。连接 DeepSeek 后可以创建世界或继续阅读。进度保存在当前浏览器或 Android 应用本地，换设备前请导出 JSON 备份。TXT 只包含小说正文。

## 版本

- Shiye.apk 是已签名的 Android 2.5 安装包，最低 Android 8。
- 网页版与安装包同步更新，GitHub 上的网页文件名为 index.html。
- Android 目录包含 WebView 外壳、清单、图标和 PowerShell 打包脚本。原始需求见根目录 Word 文档。

## 构建与维护

构建依赖本机 .build 下的 JDK 17、Android SDK 35、Build Tools 35 和临时目录。参见 Android/build.ps1。新环境需自行配置这些依赖。覆盖安装必须使用原签名，妥善离线保存 reader.p12 和 signpass，不要上传。

代码回退不恢复浏览器存档。版本管理只追踪项目文件。历史见 CHANGELOG.md 和 Git 提交记录。
