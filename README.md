<div align="center">

<img src="app/src/main/res/drawable/icon.png" width="120" alt="云析 YunX" />

# 云析 · YunX

**粘贴分享链接，直接高速下载 —— 一个开源的 Android 网盘 / 视频解析下载应用**

识别夸克 / UC / 迅雷 / 百度 / 139 / 123 / 115 / 光鸭 / 蓝奏云 / 蓝奏云优享版 的分享链接并自动匹配提取码；也能解析抖音 / 小红书 / 快手 / 微博 / AcFun / 哔哩哔哩 / Pixiv 的视频与图集。Range 分片并发 + 断点续传，图片 / 视频 / 音频可在线预览。

[![Release](https://img.shields.io/github/v/release/CYQawa/YunX?style=flat-square\&label=release\&color=4C8BF5)](https://github.com/CYQawa/YunX/releases/latest)
[![Stars](https://img.shields.io/github/stars/CYQawa/YunX?style=flat-square\&logo=github\&color=4C8BF5)](https://github.com/CYQawa/YunX/stargazers)
[![License](https://img.shields.io/badge/license-AGPL--3.0-blue?style=flat-square)](./LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android-3DDC84?style=flat-square\&logo=android\&logoColor=white)](#构建)
[![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square\&logo=kotlin\&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-MD3Expressive-4285F4?style=flat-square\&logo=jetpackcompose\&logoColor=white)](https://developer.android.com/jetpack/compose)

[下载最新版](https://github.com/CYQawa/YunX/releases/latest) · [功能](#功能) · [使用](#使用) · [构建](#构建) · [常见问题](#常见问题)

</div>

***

> **云析永远免费开源。** 如果你是在任何地方"花钱买到"的，说明你被骗了，请立即退款。
> 任何收费版本均为二次打包的诈骗版本，与本项目无关。

> **云析使用AGPL-3.0开源协议** 如果你使用了云析的代码，未经授权请遵守协议，同样以AGPL-3.0开放源代码

> 本仓库为 Android 端 App；官方 PC 端见 [YunX-Desktop](https://github.com/tidain/YunX-Desktop)

## 截图

|           <br />          |            <br />           |            <br />            |
| :-----------------------: | :-------------------------: | :--------------------------: |
|  ![解析输入](images/Link.jpg) | ![文件列表](images/Parsing.jpg) | ![下载管理](images/Download.jpg) |
|            解析直链           |             分享解析            |             下载管理             |
| ![网盘登录](images/Login.jpg) |  ![设置](images/Setting.jpg)  |    ![关于](images/about.jpg)   |
|            网盘登录           |              设置             |              关于              |

## 功能

- **网盘分享链接解析** —— 识别夸克 / UC / 迅雷 / 百度 / 139 / 123 / 115 / 光鸭 / 蓝奏云 / 蓝奏云优享版 的分享链接，自动匹配提取码

- **视频链接解析** —— 粘贴抖音 / 小红书 / 快手 / 微博 / AcFun 的分享链接免登录直出直链；哔哩哔哩登录后画质更高，且**把该作品所有可用画质（含 4K / HDR / 60帧）与音质档位逐条列出**，挑哪档下哪档，音视频分轨由应用内部合轨（不依赖 ffmpeg）；Pixiv 未登录只能拿到部分公开作品、在「账号」页粘贴浏览器 Cookie 后可解析全部作品（含 R18 与受限作品）

- **高速下载** —— Range 分片并发 + 断点续传，任务保存请求头与固定分片规划，并发上限 32

- **在线预览与播放** —— 图片 / 视频 / 音频直接在线播放（逐请求带上 Referer / Cookie，直链不再 403）；网盘里的常见文本文件也能在线打开

- **图集两列网格** —— 图文笔记直接把图铺成两列，点开可翻页 / 双指放大 / 单张下载，长按进入多选批量下载

- **下载自动归组** —— 整个文件夹、或一次批量下载的图片，在下载页收纳成一个可折叠分组

- **临时转存清理** —— 百度 / 迅雷 / 光鸭取链后清理；夸克保留到下载完成或删除任务后清理

- **多平台登录** —— 夸克 / UC / 百度 / 139 / 115 使用 WebView Cookie；迅雷 / 光鸭 使用账号密码 / 短信验证码；123 使用账号密码换取 JWT；蓝奏云 / 蓝奏云优享版 使用账号密码

- **认证备份** —— 使用用户口令派生密钥，以 AES-GCM 加密 Cookie / JWT 备份文件

- **剪贴板识别** —— 复制分享链接后回到应用，提示一键粘贴解析

> ## 🔀 本 Fork（xiaoxun007/YunX）
>
> 基于上游 [CYQawa/YunX](https://github.com/CYQawa/YunX) 的二次开发，**保留上游全部原有功能**（网盘分享解析、高速下载、登录、认证备份等），在此基础上新增以下能力。安装包请到本仓库 [Releases](https://github.com/xiaoxun007/YunX/releases) 下载（每次构建自动发布）。
>
> ### 1. GitHub 解析器（核心新增）
>
> 把 GitHub 当网盘用：在「解析」页粘贴任意 GitHub 链接即可浏览并下载，支持三类链接：
>
> | 输入 | 解析结果 |
> |---|---|
> | 项目链接 `github.com/owner/repo` | 进入项目根目录，看到 **「代码」** 与 **「Releases」** 两个文件夹；fork 仓库会在根目录显示 `forked from 上游`（可点击直接进入上游仓库） |
> | 账号/组织链接 `github.com/owner` | 该账号所有可见仓库列表（名称 + 简介 + fork 标识），点击进入对应项目 |
> | 文件直链（`/releases/download/...`、`/raw/...`、`raw.githubusercontent.com/...`） | 直接解析出该文件并加入下载 |
>
> - **「代码」文件夹**：默认分支文件树，逐级浏览，首项固定提供「下载完整源码 ZIP」（codeload 直链，一键打包下载整个仓库）
> - **「Releases」文件夹**：所有发布版本，每个版本一个子文件夹，内含该版全部资产文件
> - **懒加载**：默认只解析当前层，点进哪个文件夹才请求哪一层，不一次性拉全树，省流量更流畅
> - **项目根目录展示 README**：解析后根目录下方直接展示该仓库的 README 原文
> - **下载**：所有 GitHub 文件下载复用内置下载器（Range 分片并发 + 断点续传），并自动套用你配置的镜像前缀 / HTTP 代理
>
> ### 2. 自定义 GitHub 下载镜像
>
> 解决国内直连 GitHub 慢 / 失败的问题。设置 → 通用 → **GitHub 下载镜像**：
> - 输入镜像前缀（如 `https://gh.dpik.top/`、`https://github.akams.cn/`），之后更新弹窗「使用镜像站下载」和 GitHub 文件下载都会走该镜像
> - 留空 / 点「恢复默认」→ 使用内置默认镜像（`https://cdn.gh-proxy.org/`）
> - 校验：必须以 `http://` 或 `https://` 开头，自动补全结尾 `/`
>
> ### 3. HTTP 代理加速
>
> 设置 → 通用 → **网络代理**，可配置本地 / 局域网 HTTP 代理（Clash、v2rayNG 等），加速 GitHub 及访问困难的网盘下载：
> - 打开「启用代理」→ 填代理主机（手机本地代理填 `127.0.0.1`，电脑/路由器代理填其局域网 IP）与端口（Clash 常见 `7890`）
> - 保存立即生效、重启后自动恢复；关闭开关即恢复直连，不影响已下载任务
> - ⚠️ 代理填错会导致网络请求失败，关掉开关即可恢复
>
> ### 4. GitHub Token 管理
>
> 「网盘」页新增 **GitHub** 入口（与夸克/百度等网盘平级），可填写 / 清除个人访问令牌：
> - 用途：GitHub 匿名 API 限额为 60 次/小时，解析大树或频繁浏览容易触顶；填入 Token 后限额提升至 5000 次/小时
> - 生成方式：GitHub → Settings → Developer settings → Personal access tokens → Generate new token（勾选 `repo` 或只读权限即可）
> - 安全：Token 经 **Android Keystore AES-GCM** 加密存储（密钥不可导出），输入框不回显、不写日志、不明文落盘
>
> ### 5. 版本与发布策略
>
> - **版本号与上游对齐**：上游发 `1.2.6`，本 fork 即 `1.2.6-gh<n>`；上游升版后后缀从 1 重新计数（如 `1.2.7-gh1`）
> - **构建自动发布**：GitHub Actions 每次构建成功自动创建/更新对应版本的 Release，产物为 `YunX_release_{版本}.apk`，不依赖 Actions 产物过期
> - **更新检查兼容**：内置版本比较已兼容 `-gh<n>` 后缀，不会把 fork 版误判为旧版本
>
> ### 6. 提交与 Release 说明规范
>
> - **单行标题**：前缀 + 主题，前缀用 `feat:`（新功能）/ `fix:`（修复）/ `merge:`（合并上游）/ `docs:`（文档）/ `build:`（版本/构建）/ `chore:`（杂务），如 `feat: GitHub 文件显示更新时间`
> - **多行正文**：标题后空行列要点，说明动机与关键改动；涉及上游合并时写明上游 SHA（如 `合并上游 b0d2eb2 流式落盘修复`）
> - **版本号规则**：每次发版 `versionName` 后缀 `gh<n>` 递增、`versionCode` 同步 +1（gh4=11, gh5=12, ...）
> - **Release notes**：CI 自动从上一个 tag 生成变更列表（commit 短链 + 标题 + @作者 + compare 链接），人工编辑过的 Release 不会被覆盖
>
> ### 7. 与上游的差异（fork 偏离记录）
>
> - **公告弹窗已移除**（相对上游 `1.2.9` 引入的应用内公告，Agent.md §3.35）：fork **不再在启动 / 打开应用时弹出公告**；
>   公告入口（顶栏图标）、未读角标、公告列表页与详情页**全部保留**，公告相关代码也原样保留，仅移除弹窗触发点
>   （`MainScreen.kt` 不再收集 `AnnouncementViewModel.popup`、不再渲染 `AnnouncementPopupDialog`）——
>   这样与上游同步时的冲突面最小，也便于日后恢复或彻底下线。后续同步上游公告相关改动时以此为准。
> - **下载结果通知分组 + 通知点击定位**（fork 定制，`1.3.1-gh2`）：多条完成/失败通知在通知栏折叠为一组，汇总通知展示完成/失败计数；
>   点击结果通知携带任务 id 直达下载页并定位到对应那条任务（完成/失败项均可定位，不做高亮）；同时修复刚入队、列表尚未刷新时定位请求被提前消费、导致跳过去却滚不到目标任务的竞态。
> - **哔哩哔哩多档位自选**（fork 定制，`1.3.1-gh3`）：登录后解析不再只取最高那路，而是把该作品**全部可用画质**
>   （8K / 杜比视界 / HDR / 4K / 1080P60 / …）与**全部音质档**（192K / 132K / 64K，大会员的杜比全景与无损）逐条列出，点哪条下哪条；
>   同画质号只保留兼容性最好的一路（AVC 优先），音频行直接存成 `.m4a`；「全部下载」只下默认档，不会一次把 5 个画质各下一份。

## 支持平台

**网盘**

- 夸克网盘

- UC 网盘

- 迅雷网盘

- 百度网盘

- 123 云盘

- 139 网盘（和彩云）

- 115 网盘

- 光鸭云盘

- 蓝奏云

- 蓝奏云优享版

**视频 / 图集**

- 抖音

- 小红书

- 快手

- 微博

- AcFun

- 哔哩哔哩（需登录才能解析高清）

- Pixiv（未登录只能拿到部分公开作品；不支持网页登录，可在「账号」页粘贴浏览器 Cookie 以解析全部作品）

> \[!WARNING]
> **不建议使用百度网盘，可能导致账号被风控！**

> \[!NOTE]
> 其他网盘与视频平台暂未支持，如有需要请开一个 [issue](https://github.com/CYQawa/YunX/issues)。

## 使用

1. 在「账号」页登录需要使用的网盘账号（需要登录的视频平台也在这里登录）
2. 在「解析」页粘贴链接（可带提取码）：分享链接解析网盘，视频链接会自动识别平台
3. 网盘链接浏览分享内容、点击文件获取下载直链；视频链接在结果页直接预览或下载，图片笔记长按可多选
4. 在「下载」页查看进度，支持暂停 / 继续 / 删除 / 打开

## 技术栈

| 分类    | 选型                                           |
| ----- | -------------------------------------------- |
| 语言    | Kotlin                                       |
| UI    | Jetpack Compose + Material 3                 |
| 持久化   | Room（KSP 注解处理）+ SharedPreferences            |
| 网络    | OkHttp 4.12.0（请求 + 分片下载）                     |
| 预览播放  | Media3 ExoPlayer / Coil 3                    |
| 音视频合轨 | MediaExtractor + MediaMuxer（系统原生，逐样本重封装不重编码） |
| 构建    | Gradle + KSP                                 |

## 构建

要求：minSdk 24，targetSdk 34。

```bash
git clone https://github.com/xiaoxun007/YunX.git
```

用 Android Studio 打开项目直接构建即可。项目在 AndroidIDE 上开发调试，理论上也兼容其它 Android 构建环境。

> 发布物说明：本 fork 的 Releases 产物为 **Release 构建**（R8 混淆 + 资源压缩，体积约 4MB，使用随仓库公开的固定 release keystore 签名，可直接安装、跨版本覆盖升级）；`assembleRelease` 即可复现。签名密钥见 `app/release.keystore` + `app/keystore.properties`，为 fork 分发专用，**勿用于官方发布**。

## 友情推荐

> [文析助手](https://github.com/z7786/wenxi)(提供了部分接口)

## 常见问题

<details>
<summary><b>百度网盘下载/转存不了？</b></summary>

你的账号被风控了，见[issue #9](https://github.com/CYQawa/YunX/issues/9)

</details>

<details>
<summary><b>有PC端吗？</b></summary>

有。官方 PC 端由协作者 雑魚（[tidain](https://github.com/tidain)）开发维护：[YunX-Desktop](https://github.com/tidain/YunX-Desktop)

由于作者没有电脑、无法开发 PC 端，**PC 端的开发与维护由 雑魚 独立负责，作者不参与**；PC 端相关的功能与问题请到对应仓库反馈。

</details>

## 反倒卖

> 云析完全免费开源。如果你下载到要钱的版本，那么你就是被骗了，请立马去退款。

- 倒卖狗 🐶：`qq1360735243`

## 免责声明

本项目仅供个人学习与技术交流，请勿用于商业用途。下载内容版权归原作者所有，请在下载后 24 小时内删除。使用本项目产生的任何后果由使用者自行承担。

## 开源协议

本项目基于 [GNU AGPL-3.0](https://www.gnu.org/licenses/agpl-3.0.html) 协议开源，详见根目录 [LICENSE](./LICENSE)。

## 贡献者

<sub><sup>Contributors</sup></sub>

<a href="https://github.com/CYQawa/YunX/graphs/contributors">
  <img alt="contributors" src="https://contrib.rocks/image?repo=CYQawa/YunX" />
</a>

## Star History

[![Star History Chart](https://api.star-history.com/chart?repos=CYQawa/YunX\&type=date\&legend=top-left\&sealed_token=hccCg_4ek01_Sz38X79eMbjM11mNpOZti6_hLoztWW4Zdtx-8FScydd7YTdiCBUWvgpsuGDO70RrUKP-bOfbI3Gw8BnME1zIl5EHA9JWsv--_DDwWPjvKbZiAGNDslG3ZTDZ-Ssiapu7j08W4fPT6emGWaIIuawHoIw3Nic_xQu7hUSVO6_YeJRGRoEy)](https://www.star-history.com/?repos=YunX%2FYunX%2CCYQawa%2FYunX\&type=date\&legend=top-left)
