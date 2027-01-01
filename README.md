<div align="center">

<a href="https://github.com/pokedo0/Pokomi">
  <img src="./.github/readme-images/icon-screen.png" alt="Pokomi Logo" width="128" height="128" />
</a>

<h1>Pokomi</h1>

<p>
  <strong>专注作者追踪、双语译名与画师分组的开源安卓漫画阅读器</strong><br />
  基于 <a href="https://github.com/komikku-app/komikku">Komikku</a>（TachiyomiSY &amp; Mihon）构建并持续同步上游更新
</p>

<p>
  <a href="https://github.com/pokedo0/Pokomi/releases/latest">
    <img src="https://img.shields.io/github/v/release/pokedo0/Pokomi?style=for-the-badge&amp;logo=github&amp;label=%E6%9C%80%E6%96%B0%E7%89%88%E6%9C%AC&amp;color=FF7A00" alt="最新版本" />
  </a>
  <a href="https://github.com/pokedo0/Pokomi/releases">
    <img src="https://img.shields.io/github/downloads/pokedo0/Pokomi/total?style=for-the-badge&amp;logo=android&amp;label=%E6%80%BB%E4%B8%8B%E8%BD%BD&amp;color=3DDC84" alt="总下载量" />
  </a>
  <a href="https://github.com/pokedo0/Pokomi/stargazers">
    <img src="https://img.shields.io/github/stars/pokedo0/Pokomi?style=for-the-badge&amp;logo=github&amp;label=Stars&amp;color=F59E0B" alt="GitHub Stars" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Android 8.0+" />
  <a href="#开源协议">
    <img src="https://img.shields.io/github/license/pokedo0/Pokomi?style=for-the-badge&amp;color=2563EB" alt="Apache 2.0 License" />
  </a>
</p>

<p>
  <strong>简体中文</strong> &nbsp;|&nbsp; <a href="./README_EN.md">English</a>
</p>

<p>
  <a href="#独家功能">独家功能</a> &nbsp;·&nbsp;
  <a href="#界面预览">界面预览</a> &nbsp;·&nbsp;
  <a href="#下载与安装">下载与安装</a> &nbsp;·&nbsp;
  <a href="#插件仓库">插件仓库</a> &nbsp;·&nbsp;
  <a href="#完整功能列表">完整功能</a> &nbsp;·&nbsp;
  <a href="#反馈与贡献">反馈与贡献</a>
</p>

<br />

<img src="./.github/readme-images/shotcandy-4508x3440@1x.webp" alt="Pokomi 界面总览" width="100%" />

</div>

<br />

> [!IMPORTANT]
> **后台加载提示**：如需让「关注」页面的 **一次性加载所有作者** 在后台稳定运行，请在系统设置中为 **Pokomi** 开启**允许后台高耗电 / 不限制电池优化**。

---

## 独家功能

Pokomi 在完整继承 **Komikku / TachiyomiSY / Mihon** 全部能力的基础上，针对重度追更与画师收藏场景进行了深度定制：

| 核心能力 | 功能说明 |
| :--- | :--- |
| **作者追踪（关注页）** | 独立「关注」标签页，支持从作品详情页画师/社团旁一键订阅，横向滑动浏览各位作者最新作品，并显示已关注总数 |
| **`NEW` 未读更新筛选** | 顶部一键开启未读筛选，快速定位新更作品；支持单个作者或全部一键「标记为已看」 |
| **双语作者与标签翻译** | 接入 [EhTagTranslation](https://github.com/EhTagTranslation/Database) 词库，支持中文、日文、罗马音与英文混合搜索作者，并在详情页自动展示中文标签与作者译名 |
| **集中式作者管理** | 支持拖拽排序、置顶/取消置顶、一键移至顶部或底部、左滑移除及快速滚动条，轻松管理上百位关注作者 |
| **书架作者分组细分** | 书架支持按作者自动折叠分组，并可按 **画师**、**社团** 或 **画师 + 社团** 三种粒度灵活归类 |
| **Hitomi 增强与预览墙** | 内置 Hitomi 图源委托增强，优化详情元数据与缩略图加载；外观设置支持自定义页面预览网格列数 |
| **智能限流、缓存与云同步** | 内置按图源速率限制排队与断点恢复、可配缓存时长、暂停加载；关注列表支持随本地备份与 Google Drive 同步 |

---

## 界面预览

### 核心体验：关注追更与详情增强

<table>
  <thead>
    <tr>
      <th width="50%" align="center">关注动态 &amp; <code>NEW</code> 未读筛选</th>
      <th width="50%" align="center">详情页一键订阅 &amp; Hitomi 预览墙</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td width="50%" align="center" valign="top">
        <img src="./.github/readme-images/Edit_app_screenshot_manga_gallery_04ce17fc%20(1).jpg" alt="关注页与 NEW 未读漫画筛选" width="100%" />
      </td>
      <td width="50%" align="center" valign="top">
        <img src="./.github/readme-images/Screenshot_20270101-221924-display-0.png.jpg" alt="Hitomi 漫画详情页、作者订阅与页面预览墙" width="100%" />
      </td>
    </tr>
    <tr>
      <td width="50%" align="center">独立「关注」页横向浏览作者作品，右上角 <strong>NEW</strong> 一键筛选未读作品</td>
      <td width="50%" align="center">画师/社团旁点爱心即可订阅，集成中文标签翻译与可调列数的页面缩略图预览</td>
    </tr>
  </tbody>
</table>

### 高效整理与检索

<table>
  <thead>
    <tr>
      <th width="33%" align="center">书架作者分组细分</th>
      <th width="34%" align="center">双语作者搜索</th>
      <th width="33%" align="center">集中式作者管理</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td width="33%" align="center" valign="top">
        <img src="./.github/readme-images/Snipaste_2027-01-01_23-10-36.jpg" alt="书架按作者分组与作者分组细分" width="100%" />
      </td>
      <td width="34%" align="center" valign="top">
        <img src="./.github/readme-images/Screenshot_20270101-214952-display-0.png.jpg" alt="双语作者搜索" width="100%" />
      </td>
      <td width="33%" align="center" valign="top">
        <img src="./.github/readme-images/Screenshot_20270101-215032-display-0.png.jpg" alt="作者管理与置顶排序" width="100%" />
      </td>
    </tr>
    <tr>
      <td width="33%" align="center">按作者折叠归类，支持细分 <strong>画师 / 社团 / 画师 + 社团</strong></td>
      <td width="34%" align="center">支持罗马音、中/日/英文双向匹配作者译名与结果筛选</td>
      <td width="33%" align="center">拖拽排序、置顶、一键置顶/置底，集中管理所有订阅</td>
    </tr>
  </tbody>
</table>

---

## 下载与安装

- **最低系统要求**：Android 8.0（API 26）及以上
- **安装包获取**：前往 [**GitHub Releases**](https://github.com/pokedo0/Pokomi/releases/latest) 下载最新版本 APK

> [!TIP]
> 不确定设备 CPU 架构时，直接下载通用版本 **`Pokomi-vX.X.X.apk`** 即可；大多数现代安卓手机也可选择 `arm64-v8a` 分包以减小安装包体积。

---

## 插件仓库

Pokomi 本身不内置盗版或第三方漫画内容，安装后可按需添加社区扩展仓库以获取图源：

> 应用内路径：**更多 → 设置 → 浏览 → 插件仓库**

- [Keiyoushi Extensions](https://github.com/keiyoushi/extensions)
- [Yuzono Cursed Manga Extensions](https://github.com/yuzono/cursed-manga-extensions)

---

## 完整功能列表

除 Pokomi 独家功能外，完整包含以下上游项目功能（点击展开）：

<details>
  <summary><strong>继承自 Komikku 的全部功能</strong></summary>

- **相关推荐（Suggestions）**：为所有图源自动展示来源站点的相关/推荐作品
- **隐藏分类（Hidden categories）**：隐藏私密书架分类
- **封面动态主题色**：详情页与阅读器自动提取作品封面配色
- **自定义应用主题与调色板**：支持更丰富的个性化配色
- **批量收藏**：一次收藏多部作品
- **书架与多处界面展示图源与语言角标**
- **全图源 Feed 聚合**：支持所有图源，并支持备份、恢复、同步与排序
- **快速浏览模式**：优化超大书架的加载流畅度
- **更新页分组展示**（灵感来自 J2K）与带封面的更新通知
- **阅读进度双向自动同步**（Tracker 2-way sync）
- **已保存搜索快捷标签（Chips）**、**全景封面展示**
- **同时合并多部同源/跨源作品**、**迁移范围多选**
- **插件仓库独立启用/停用**、**更新异常列表与一键迁移**、**待更新队列预览**
- **图源搜索与 NSFW 快速筛选**、**任意位置长按快速加入/移出书架**
- **继续阅读按钮停靠左/右侧**、**应用内同步/还原/更新进度横幅**
- **应用更新自动安装**、**已下载本地目录定时刷新间隔配置**
- 紧跟 **Mihon** 与 **TachiyomiSY** 上游更新

</details>

<details>
  <summary><strong>继承自 TachiyomiSY 的全部功能</strong></summary>

- **Feed 聚合页**：同屏查看多个图源的最新更新或已保存搜索
- **条漫自动识别**：打开条漫时自动切换条漫阅读模式
- **漫画推荐**：支持 MAL、AniList 及 MangaDex 相似推荐
- **NSFW / 追踪状态筛选与搜索**：按进度追踪状态或分级快速过滤书架
- **自定义图源分类**、**漫画元数据编辑**、**封面查看/保存/分享**
- **动态书架分类**、**智能背景色**、**条漫禁用缩放**、**标题快速清理**
- **批量图源迁移**、**保存搜索**、**自动滚屏**、**预加载与图片缓存自定义**
- **标签交互**：单击标签本地搜索，长按标签全局搜索
- **跨源合并作品**、**书架拖拽排序**、**高级书架搜索语法**（支持排除与精确引号）
- **内建/委托图源增强**：E-Hentai / ExHentai、MangaDex、NHentai、8Muses、Pururin、LANraragi 等

</details>

<details>
  <summary><strong>继承自 Mihon / Tachiyomi 的基础功能</strong></summary>

- 支持丰富在线图源阅读与本地离线阅读（CBZ/压缩包与加密归档）
- 高度可定制阅读器，支持多种翻页方向、阅读模式与画面调校
- 支持主流进度追踪平台：[MyAnimeList](https://myanimelist.net/)、[AniList](https://anilist.co/)、[Kitsu](https://kitsu.app/)、[MangaUpdates](https://mangaupdates.com)、[Shikimori](https://shikimori.io)、[Bangumi](https://bgm.tv/)
- 书架分类管理、深浅色主题、定时自动更新章节
- 本地备份与云端同步、书架一键继续阅读

</details>

---

## 反馈与贡献

欢迎提交 Pull Request 或 Issue 共同完善 Pokomi！如有较大改动，建议先开 Issue 讨论方案。

<details>
  <summary><strong>问题排查与反馈渠道</strong></summary>

1. **反馈前建议先查看**：[Pokomi 更新日志](https://github.com/pokedo0/Pokomi/releases)、[已有 Issues](https://github.com/pokedo0/Pokomi/issues)，以及上游 Komikku 的 [常见问题 FAQ](https://komikku-app.github.io/docs/faq/general)。
2. **提交 Pokomi 问题或建议**：请前往 [GitHub Issues](https://github.com/pokedo0/Pokomi/issues/new/choose)。
3. **上游通用问题交流**：[Komikku 官网](https://komikku-app.github.io/) · [![Discord](https://img.shields.io/discord/1242381704459452488.svg?label=Komikku%20Discord&labelColor=6A7EC2&color=7389D8&logo=discord&logoColor=FFFFFF)](https://discord.gg/85jB7V5AJR)

</details>

<details>
  <summary><strong>提交 Bug 时的建议信息</strong></summary>

- 应用版本号（**更多 → 关于 → 版本**），若非最新版请先尝试更新
- 清晰的复现步骤与问题截图（如需要）
- 若可能与设备相关，尽量在另一台设备上确认
- 不同问题请分开发起，避免混在同一个 Issue 中

</details>

<details>
  <summary><strong>参与贡献与行为准则</strong></summary>

- 贡献指南：[CONTRIBUTING.md](./CONTRIBUTING.md)
- 行为准则：[CODE_OF_CONDUCT.md](./CODE_OF_CONDUCT.md)

</details>

---

## 致谢

衷心感谢所有上游项目与贡献者让 Pokomi 得以诞生：

- [Mihon](https://github.com/mihonapp/mihon) · [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY) · [Komikku](https://github.com/komikku-app/komikku) · [EhTagTranslation](https://github.com/EhTagTranslation/Database)

<div align="center">

<a href="https://github.com/pokedo0/Pokomi/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=pokedo0/Pokomi" alt="Pokomi 贡献者" />
</a>

### 免责声明

本应用开发者与任何第三方内容提供商均无关联，本应用本身不托管、不存储亦不提供任何漫画内容。

</div>

---

## 开源协议

```text
Copyright 2015 Javier Tomás

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
