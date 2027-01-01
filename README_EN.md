<div align="center">

<a href="https://github.com/pokedo0/Pokomi">
  <img src="./.github/readme-images/icon-screen.png" alt="Pokomi Logo" width="128" height="128" />
</a>

<h1>Pokomi</h1>

<p>
  <strong>A free, open-source Android manga reader built for author tracking, bilingual translation, and cleaner library organization</strong><br />
  Forked from <a href="https://github.com/komikku-app/komikku">Komikku</a> (based on TachiyomiSY &amp; Mihon) and kept up to date with upstream
</p>

<p>
  <a href="https://github.com/pokedo0/Pokomi/releases/latest">
    <img src="https://img.shields.io/github/v/release/pokedo0/Pokomi?style=for-the-badge&amp;logo=github&amp;label=Release&amp;color=FF7A00" alt="Latest Release" />
  </a>
  <a href="https://github.com/pokedo0/Pokomi/releases">
    <img src="https://img.shields.io/github/downloads/pokedo0/Pokomi/total?style=for-the-badge&amp;logo=android&amp;label=Downloads&amp;color=3DDC84" alt="Total Downloads" />
  </a>
  <a href="https://github.com/pokedo0/Pokomi/stargazers">
    <img src="https://img.shields.io/github/stars/pokedo0/Pokomi?style=for-the-badge&amp;logo=github&amp;label=Stars&amp;color=F59E0B" alt="GitHub Stars" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Android 8.0+" />
  <a href="#license">
    <img src="https://img.shields.io/github/license/pokedo0/Pokomi?style=for-the-badge&amp;color=2563EB" alt="Apache 2.0 License" />
  </a>
</p>

<p>
  <a href="./README.md">简体中文</a> &nbsp;|&nbsp; <strong>English</strong>
</p>

<p>
  <a href="#key-features">Key Features</a> &nbsp;·&nbsp;
  <a href="#screenshots">Screenshots</a> &nbsp;·&nbsp;
  <a href="#installation">Installation</a> &nbsp;·&nbsp;
  <a href="#extension-repositories">Extensions</a> &nbsp;·&nbsp;
  <a href="#all-features">All Features</a> &nbsp;·&nbsp;
  <a href="#issues-and-contributing">Contributing</a>
</p>

<br />

<img src="./.github/readme-images/shotcandy-4508x3440@1x.webp" alt="Pokomi Showcase" width="100%" />

</div>

<br />

> [!IMPORTANT]
> **Background Loading Tip**: To keep Following's **Load all authors at once** running reliably in the background, allow **Pokomi** to use unrestricted / high background battery usage in Android system settings.

---

## Key Features

Built on top of **Komikku**, **TachiyomiSY**, and **Mihon**, Pokomi focuses on effortless author tracking and library curation:

| Feature | What it brings |
| :--- | :--- |
| **Author Following Tab** | Dedicated tab to subscribe to favorite artists & circles across sources, browse horizontal release shelves, and see your total follow count |
| **`NEW` Unread Update Filter** | One-tap `NEW` toggle to filter unread author updates, with per-author or mark-all-seen actions |
| **Bilingual Author & Tag Translation** | Powered by [EhTagTranslation](https://github.com/EhTagTranslation/Database) — search authors across English, romanized, Chinese, or Japanese names and view translated tags/authors on manga details |
| **Centralized Author Management** | Drag-to-reorder, pin/unpin, move to top/bottom, swipe-to-remove, and fast scroller support to manage hundreds of subscriptions smoothly |
| **Granular Author Grouping** | Group your library by collapsible author sections with selectable detail modes: **Artist**, **Group**, or **Artist + group** |
| **Hitomi Delegation & Page Previews** | Enhanced Hitomi metadata and thumbnail preview loading, plus customizable preview grid column counts in Appearance settings |
| **Smart Rate-Limiting, Cache & Sync** | Per-source rate-limit queuing with automatic recovery, configurable cache TTL, pause loading, and backup/Google Drive sync for followed authors |

---

## Screenshots

### Core Experience: Following Feed & Enhanced Details

<table>
  <thead>
    <tr>
      <th width="50%" align="center">Following Feed &amp; <code>NEW</code> Unread Filter</th>
      <th width="50%" align="center">One-Tap Author Follow &amp; Hitomi Gallery</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td width="50%" align="center" valign="top">
        <img src="./.github/readme-images/Edit_app_screenshot_manga_gallery_04ce17fc%20(1).jpg" alt="Following tab with NEW unread update filter" width="100%" />
      </td>
      <td width="50%" align="center" valign="top">
        <img src="./.github/readme-images/Screenshot_20270101-221924-display-0.png.jpg" alt="Hitomi manga detail with author follow buttons and preview grid" width="100%" />
      </td>
    </tr>
    <tr>
      <td width="50%" align="center">Browse followed authors in horizontal rows and filter unread updates with <strong>NEW</strong></td>
      <td width="50%" align="center">Follow artists/circles directly from manga info with translated tags and multi-column page previews</td>
    </tr>
  </tbody>
</table>

### Organization & Search

<table>
  <thead>
    <tr>
      <th width="33%" align="center">Author Grouping Modes</th>
      <th width="34%" align="center">Bilingual Author Search</th>
      <th width="33%" align="center">Author Management</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td width="33%" align="center" valign="top">
        <img src="./.github/readme-images/Snipaste_2027-01-01_23-10-36.jpg" alt="Library grouped by author with subdivision modes" width="100%" />
      </td>
      <td width="34%" align="center" valign="top">
        <img src="./.github/readme-images/Screenshot_20270101-214952-display-0.png.jpg" alt="Bilingual author search" width="100%" />
      </td>
      <td width="33%" align="center" valign="top">
        <img src="./.github/readme-images/Screenshot_20270101-215032-display-0.png.jpg" alt="Author management and pinning" width="100%" />
      </td>
    </tr>
    <tr>
      <td width="33%" align="center">Collapsible author groups with <strong>Artist / Group / Artist + group</strong> modes</td>
      <td width="34%" align="center">Match native &amp; romanized author names via EhTagTranslation</td>
      <td width="33%" align="center">Drag-to-reorder, pin, and move-to-top/bottom in one place</td>
    </tr>
  </tbody>
</table>

---

## Installation

- **Requirements**: Android 8.0 (API 26) or newer
- **Download**: Grab the latest APK from [**GitHub Releases**](https://github.com/pokedo0/Pokomi/releases/latest)

> [!TIP]
> Not sure which architecture APK to pick? Download the universal package **`Pokomi-vX.X.X.apk`**. Most modern Android devices can also install the smaller `arm64-v8a` build.

---

## Extension Repositories

Pokomi hosts zero content out of the box. You can add third-party manga extension repositories in-app:

> **More → Settings → Browse → Extension repos**

- [Keiyoushi Extensions](https://github.com/keiyoushi/extensions)
- [Yuzono Cursed Manga Extensions](https://github.com/yuzono/cursed-manga-extensions)

---

## All Features

In addition to Pokomi's own enhancements, every upstream feature is included:

<details>
  <summary><strong>Features from Komikku</strong></summary>

- `Suggestions` automatically showing source-website recommendations / related entries across sources
- `Hidden categories` to keep private shelves out of sight
- `Auto theme color` based on each entry's cover for Details & Reader
- `App custom theme` with rich color palettes
- `Bulk-favorite` multiple entries at once
- Source & language badges across Library and browsing screens
- `Feed` supporting **all** sources, with backup/restore/sync/re-order
- Fast browsing optimizations for large libraries
- Grouped entries in the Updates tab (inspired by J2K) & update notifications with covers
- Auto `2-way sync` progress with trackers
- `Saved search` chips in source browse & `Panorama cover` wide view
- `Merge multiple` entries together & `Range-selection` for Migration
- Toggle individual extension repos, `Update Error` migration screen & `to-be-updated` queue view
- `Search for sources` & quick NSFW filter across Extensions, Browse & Migration
- Long-click to add/remove entries anywhere, dockable Read/Resume FAB, in-app progress banner
- Auto-install app updates & configurable download storage refresh interval
- Kept up to date with **Mihon** and **TachiyomiSY**

</details>

<details>
  <summary><strong>Features from TachiyomiSY</strong></summary>

- Feed tab to monitor latest updates or saved searches across multiple sources at once
- Automatic webtoon detection, smart reading background, autoscroll & force-disable webtoon zoom
- Manga recommendations (MAL, AniList, MangaDex Similar Manga)
- Lewd filter, tracking filter & tracking-status search in library
- Custom source categories, manga info editing, cover viewer/share/save & dynamic categories
- Source migration, saved searches, customizable page preload & image cache size
- Tap tag for local search, long-press tag for global search
- Merge the same manga across multiple sources, drag-and-drop sorting & advanced library search syntax
- Enhanced built-in/delegated sources: E-Hentai / ExHentai, MangaDex, NHentai, 8Muses, Pururin, LANraragi

</details>

<details>
  <summary><strong>Features from Mihon / Tachiyomi</strong></summary>

- Online reading from a wide variety of sources & local reading of downloaded/archived manga
- Configurable reader with multiple viewers, reading directions & display controls
- Tracker support: [MyAnimeList](https://myanimelist.net/), [AniList](https://anilist.co/), [Kitsu](https://kitsu.app/), [MangaUpdates](https://mangaupdates.com), [Shikimori](https://shikimori.io), [Bangumi](https://bgm.tv/)
- Library categories, light & dark themes, scheduled chapter updates
- Local & cloud backups, and quick resume reading

</details>

---

## Issues and Contributing

Pull requests are welcome. For major changes, please open an issue first to discuss what you would like to change.

<details>
  <summary><strong>Before Reporting an Issue</strong></summary>

1. Check the [Pokomi changelog](https://github.com/pokedo0/Pokomi/releases), [open issues](https://github.com/pokedo0/Pokomi/issues), and upstream Komikku's [FAQ](https://komikku-app.github.io/docs/faq/general).
2. Report Pokomi-specific bugs or feature requests via [GitHub Issues](https://github.com/pokedo0/Pokomi/issues/new/choose).
3. For general upstream Komikku questions: [Website](https://komikku-app.github.io/) · [![Discord](https://img.shields.io/discord/1242381704459452488.svg?label=Komikku%20Discord&labelColor=6A7EC2&color=7389D8&logo=discord&logoColor=FFFFFF)](https://discord.gg/85jB7V5AJR)

</details>

<details>
  <summary><strong>Bug Reports</strong></summary>

- Include your app version (**More → About → Version**) and test on the latest release first
- Provide clear reproduction steps and screenshots if applicable
- If device-specific, test on another device when possible
- Keep unrelated issues or requests separate

</details>

<details>
  <summary><strong>Contributing &amp; Code of Conduct</strong></summary>

- Contributing guide: [CONTRIBUTING.md](./CONTRIBUTING.md)
- Code of Conduct: [CODE_OF_CONDUCT.md](./CODE_OF_CONDUCT.md)

</details>

---

## Credits

Thank you to all upstream projects and contributors who make Pokomi possible:

- [Mihon](https://github.com/mihonapp/mihon) · [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY) · [Komikku](https://github.com/komikku-app/komikku) · [EhTagTranslation](https://github.com/EhTagTranslation/Database)

<div align="center">

<a href="https://github.com/pokedo0/Pokomi/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=pokedo0/Pokomi" alt="Pokomi contributors" />
</a>

### Disclaimer

The developer(s) of this application have no affiliation with any content providers available, and this application hosts zero content.

</div>

---

## License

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
