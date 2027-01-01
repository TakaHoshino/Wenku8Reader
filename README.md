#  轻小说文库（Wenku8Reader）
![Wenku8Reader 宣传图](.github/assets/w8r.png)

> 一款面向轻小说爱好者的 Android 阅读客户端，数据来自 wenku8.net 轻小说文库。

<p align="center">
  <a href="https://qm.qq.com/q/PeFKgwevG6">
    <img src="https://img.shields.io/badge/QQ%E4%BA%A4%E6%B5%81%E7%BE%A4-1106956143-12B7F5?style=flat-square&logo=tencentqq&logoColor=white" alt="QQ交流群" />
  </a>
  <a href="https://www.ifdian.net/a/wenku8reader">
    <img src="https://img.shields.io/badge/%E7%88%B1%E5%8F%91%E7%94%B5-%E7%BB%99%E4%BD%9C%E8%80%85%E4%B9%B0%E6%9D%AF%E5%92%96%E5%95%A1-946CE6?style=flat-square&logo=buymeacoffee&logoColor=white" alt="爱发电" />
  </a>
</p>

![Visitors](https://count.moeyy.cn/@Wenku8Reader?name=Wenku8Reader&theme=moebooru&padding=7&offset=0&align=top&scale=1&pixelated=1&darkmode=auto)

## 简介

**轻小说文库**是一款原生 Android 阅读器：浏览 wenku8 全站栏目、搜索与分类找书、一键加入书架，并内置了沉浸式在线阅读器——支持侧滑翻页、自动翻页、音量键翻页、简繁转换，还可将整本书离线下载为 TXT / EPUB 随时阅读。

应用采用 **Material 3 Expressive** 设计语言：卡片化界面、动态取色（跟随系统壁纸生成主题色）、弹性形变与柔性顶栏、波浪进度与形变加载指示器、装饰形状空态、深色/纯黑（OLED 省电）模式，并适配 120Hz 高刷新率屏幕，滑动与翻页顺滑跟手。手机与平板使用同一套自适应界面：大窗口切换侧边导航，阅读器和详情页自动使用双栏布局。

另有一套 **MIUIX（HyperOS 风格）** 正式界面：页面、弹层、设置项全部换成 miuix 组件，可在「设置 → 外观 → UI 风格」切换。悬浮胶囊底栏与液态玻璃仍属于实验功能。

> 关于「实验性」：实验性总开关默认关闭，开启前需等待 5 秒确认。总开关目前约束账户登录、悬浮底栏和液态玻璃。**MIUIX 与多书架均已转为正式功能**，多书架仍保留独立开关。

## 功能特性

-  **探索发现**：首页栏目（封面轮播 + 文字榜单）、书名/作者搜索、分类标签浏览（可按标签分页加载全部）
-  **我的书架**：收藏管理、多种排序（默认/最近更新/书名/字数/倒序）、已读章节进度、一键继续阅读
-  **书架配置导入/导出**：通过系统文件选择器保存或读取版本化 JSON；导入采用安全合并，不删除现有书架和书籍
-  **多书架分组**（正式功能，独立开关）：新建/重命名/删除书架，一本书可同时属于多个书架；收藏时勾选目标书架，长按卡片改归属，书架页顶部一键切换
-  **账户登录**（实验性，默认关闭，依赖多书架）：跳转应用内 wenku8 网站登录页，登录成功后复用站点 Cookie；书架里多出与网站**双向同步**的「Wenku8书架」——在收藏弹窗里勾选即站方加入、取消勾选即站方移出；退出登录立刻回落内置账号，阅读无感续用（**应用不接触密码**）
-  **阅读统计**：GitHub 风格阅读热力图（本周/本月/本年/全部）+ 累计时长/连续天数/日均汇总，点日期查看当天明细
-  **沉浸式阅读器**：
  - 侧滑翻页 / 滚动翻页双模式，点按左右翻页
  - 自动翻页（可设间隔）、音量键翻页
  - 章节进度自动记录，重开自动续读
  - 独立目录页：分卷折叠、已读标记，重读时自动重置该章已读状态
  - 简体 ↔ 繁体一键切换
  - 阅读外观自由定制：背景色/背景图、正文字色、字体、字号、行距、四周边距
  - 插图章节直接显示图片
-  **Pad / 大窗口**：侧边导航、内容限宽、阅读器连续双页跨页，书籍详情使用“信息与操作 / 简介与离线下载”双栏布局
-  **离线下载**：整本下载为 TXT（简/繁/UTF-8）或 EPUB，保存至 `Downloads/Wenku8/`
-  **本地缓存**：已加载的详情/目录/章节自动落盘缓存，断网也能读看过的章节，二次打开不重复联网
-  **网络韧性**：多镜像与 HTTP/1.1 自动回退、Cloudflare WebView 验证与 cf_clearance 复用；拦截页、站点根页重定向和 `Welcome` 伪正文不会进入业务解析
-  **应用内更新**：正式版 / 测试版双通道检查与下载，**安装前校验 APK 签名**（与已安装应用不一致则拒绝安装）
-  **日志与导出**：记录网络访问（地址、状态码、耗时、Cloudflare 绕过层级、异常原因与底层网络错误码）与关键事件；设置 → 关于可打包为 zip，设置 → 存储可清理日志。**不记录密码、Cookie、请求体与正文**，也不参与系统备份
-  **存储管理**：按类型统计与清理（图片缓存 / 更新包 / WebView / 网页缓存）、过期阅读记录清理、缓存上限
-  **个性化外观**：动态取色 / 手动种子色、深色模式（跟随系统/浅色/深色）、OLED 纯黑模式、触觉反馈强度

## 界面一览

| 页面 | 说明 |
|---|---|
| 探索 | 顶栏 + 圆角搜索条，推荐/标签双 Tab（内置 50 个分类），封面卡片流 |
| 书架 | 卡片化书单，进度一目了然，一键续读；开启多书架后顶部出现书架切换条与「管理书架」入口 |
| 详情 | 封面信息卡、标签药丸、开始/继续阅读；Pad 双栏时简介和离线下载位于右栏；作者与标签可点击跳转 |
| 阅读器 | 沉浸式全屏，状态指示器（电量/时间/章节/进度），悬浮章节进度条；Pad 使用连续双页跨页 |
| 统计 | 阅读热力图 + 汇总卡 + 当日明细（书架顶栏日历图标进入） |
| 设置 | 分类入口二级页：账号、外观（UI 风格 / 主题 / 通用与多书架）、存储、实验性（5 秒确认总开关 / 账户登录）、网络、更新、阅读设置、关于 |

## 系统要求

- Android 8.0（API 26）及以上
- 建议 Android 12+ 以体验完整的动态取色与高刷新率效果

## 下载与构建

- **安装包**：GitHub Releases 发布。`Release` 与 `Dev Build` 工作流均为手动触发，并可选择 `version_bump` 策略；默认 `auto` 下普通功能与修复只升修订号 `Z`，`minor`（`Y`）仅在明确选择时升级，破坏性变更自动升 `X`。Dev Build 产出测试版预发布包（见 [VERSIONING.md](VERSIONING.md)）
- **本地构建**：`./gradlew :app:assembleDebug`（产物 `app/build/outputs/apk/debug/app-debug.apk`），或用 Android Studio 打开后 **Run ▶**
- 需要 **JDK 21**（CI 用 21；工具链为 AGP 9.4.1 / Gradle 9.7.1 / Kotlin 2.3.21）与 **Android SDK 37**
  （`compileSdk = 37`：material3 1.5 要求 ≥35、miuix 0.9.x 的 AAR metadata 要求 37；`targetSdk` 仍为 34，
  升到 35+ 会强制开启 edge-to-edge 与新的前台行为，属单独一轮改动）
- 单元测试：`./gradlew :app:testDebugUnitTest`（纯 JVM，无需模拟器；CI 在打包前会先跑一遍）
- **会话构建配置**：本地使用未入库的 `local.properties`，CI 使用 `WENKU8_JIEQI_USER_INFO` / `WENKU8_JIEQI_VISIT_INFO` Actions Secrets；Cookie 不进入仓库和日志，详见 [DEVELOPMENT.md](DEVELOPMENT.md)
- **开发文档**：架构、存储与实现细节见 [DEVELOPMENT.md](DEVELOPMENT.md)；版本历史见 [CHANGELOG.md](CHANGELOG.md)；提交与分支约定见 [CONTRIBUTING.md](CONTRIBUTING.md)

## 支持与交流

- [**QQ交流群**](https://qm.qq.com/q/PeFKgwevG6) —— 加入 QQ 交流群进行实时讨论。
- [**给作者买杯咖啡**](https://www.ifdian.net/a/wenku8reader) —— 你的支持是我最大的更新动力
- 如果你喜欢该项目，欢迎向他人分享！

## 鸣谢

- [**LightNovelReader**](https://github.com/dmzz-yyhyy/LightNovelReader) —— 本项目网络层与 Cloudflare 绕过方案的重要参考：cf_clearance 会话复用、浏览器请求头、WebView 会话建立、内置分类清单与多镜像兜底等实现均借鉴自该项目，特此鸣谢。

## 技术栈

原生 **Kotlin + Jetpack Compose** 构建，无 WebView 外壳，界面有 **Material 3 Expressive**（默认）与 **MIUIX / HyperOS**（正式功能）两套独立实现；应用数据请求统一走 Cronet，网站登录与 Cloudflare JS 挑战使用隐藏 WebView，图片加载使用 Coil（网络 Fetcher 同样接入 Cronet），简繁转换使用 opencc4j，书架与阅读进度用 Room、设置用 DataStore 持久化。

## 声明

- 本应用仅用于**个人学习与交流**，请遵守 wenku8.net 站点使用条款，支持正版。

## 许可证

本项目以 **GNU General Public License v3.0** 发布，全文见 [LICENSE](LICENSE)。

项目的部分界面实现改编自其他开源项目（液态玻璃底栏来自
[SukiSU-Ultra](https://github.com/ShirkNeko/SukiSU-Ultra)，其上游为
[Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) 与
compose-miuix-ui 示例），运行时依赖包含 AndroidX、miuix-kmp、OkHttp、Coil、OpenCC4J、Cronet 等。
逐项来源与许可见 [NOTICE](NOTICE)。
