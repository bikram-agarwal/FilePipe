# FilePipe

<img alt="FilePipe Banner" src="fastlane/metadata/android/en-US/images/featureGraphic.jpg" />

<br/>

**FilePipe** turns your chaotic storage into a perfectly organized library — automatically.

Ever wish your Downloads folder would just sort itself? Or that all your videos would gather in one place regardless of which app saved them?

That's exactly what <b>FilePipe</b> does. Set a rule, pick a schedule, and let the pipes do the work. Move or copy any media to its rightful place.

## 🏆 Featured & Recognized

<p align="center">
  <strong>"FilePipe is the most straightforward automation app I've used."</strong><br/>
  — <a href="https://www.androidpolice.com/i-automated-my-android-file-mess-with-filepipe-now-cleanup-takes-minutes" target="_blank">Android Police</a>
</p>

<p align="center">
  <strong>Featured in "The Best Android Apps of 2026!"</strong><br/>
  By <b>Sam Beckman</b>
</p>

<p align="center">
  <a href="https://youtu.be/9q1yhqX2DD4?t=543" target="_blank">
    <img width="75%" alt="FilePipe featured in The Best Android Apps of 2026 by Sam Beckman" src="docs/assets/feature_sb.webp" />
  </a>
</p>

## 📦 Downloads

[<img src="docs/assets/badge_playstore.png" alt="Get FilePipe on Play Store" height="80">](https://play.google.com/store/apps/details?id=dev.bikram.filepipe)
[<img src="docs/assets/badge_fdroid.png" alt="Get FilePipe on F-Droid" height="80">](https://f-droid.org/packages/dev.bikram.filepipe.gh)
[<img src="docs/assets/badge_github.png" alt="Get FilePipe on GitHub" height="80">](https://github.com/bikram-agarwal/FilePipe/releases/latest)

See [the differences between the Play Store, F-Droid, and GitHub versions](docs/FLAVOR_DIFFERENCES.md).

## ✨ Key Features

### 📂 Rule-Based Automation

- **Templates**: Get started instantly with presets for screenshots, images, video, music, downloads, documents, and more.
- **Advanced Filtering**: Go beyond extensions with include/exclude patterns, wildcards, regular expressions, file size limits, media orientation (portrait/landscape), and age-based rules. You can skip whole folders too.
- **Sidecar Files**: Automatically move, copy, or delete matching companion files (`.xmp`, `.aae`, `.srt`, `.vtt`, `.nfo`) alongside photos, videos, and RAW images, while leaving shared sidecars in place.
- **Recursive Scanning**: Deep-dive into subfolders to find every matching file. Optionally mirror folder structure at the destination.
- **Action Control**: Choose your action (move, copy, or delete) and conflict resolution method (skip, overwrite, or rename).

### ⚡ Power User Workflow

- **Scheduled Job Notifications**: Background jobs post summary notifications with a quick result preview and a one-tap Undo button.
- **Swipe Shortcuts**: Fully configurable gestures on rule cards for quick editing, duplicating, or checking history.
- **Home Screen Shortcuts**: Run your favorite rules directly from long-press Launcher shortcuts.
- **Backup & Restore/Import**: Export all your rules and settings to local or cloud storage. Auto-export ensures you never lose your setup, making importing or restoring seamless.

### 📊 Visibility & Control

- **Detailed History**: Every run is logged. Filter by success, failure, or outcome to see exactly what happened. And group by date, rule, or status.
- **Drag-and-Drop**: Organize your rules exactly how you want them with a custom sort order.
- **Rule Groups**: Sort rules into groups, then filter the list with one tap on a group chip.
- **Batch Actions**: Long-press to enter multi-select mode and preview, run, group or delete multiple rules at once.
- **Smart Updates**: Built-in smart update checker that detects hotfixes (newer assets) even when the version number stays the same.
- **FAQ & Help**: Searchable help page covering common questions, grouped by topic with deep links into Settings.

### 🛡️ Safety & Reliability (Multiple Fail-Safes)

- **Preview Mode & Direct Run**: See exactly which files will be affected before a single byte is moved — or set **Run now** as your primary button in **Settings → Interaction** for one-tap Move/Copy runs (Delete rules always preview first). Works in batch mode too.
- **Cancel Mid-Run**: Stop any operation instantly mid-batch if you change your mind.
- **Rule Trash** - Deleted rules go to Trash for 30 days, restore from History.
- **Undo After the Fact**: Made a mistake? Reverse moves or delete copies directly from the history log, for a whole run or just the files you pick.
- **Background Resiliency**: Manual runs survive app switching. FilePipe keeps working and keeps you updated via notifications.

### 🎨 Looks the way you want it to

FilePipe has a deep theme engine built on **Material 3 Expressive** — Keep it minimal, make it colorful, or match your wallpaper.

- **Theme modes:** System, Light, Dark, or OLED Black.
- **Color sources:** Material You wallpaper colors (Android 12+), 8 hand-tuned presets, or custom colors with live preview and saved values.
- **Palette styles:** 10 options, including Tonal Spot, Vibrant, Expressive, CMF, and Monochrome.
- **Visual effects:** Optional **Liquid Glass**, progressive blur, gradients, surface shading, and adaptive note colors pulled from cover images.
- **Typography & scaling:** Custom imported fonts and UI scaling (75%–125%).
- **Visual Personality**: Assign custom icons or emojis to every rule for easy identification.

## 🛠️ How to use

1. **Choose access mode**: `Selective Access` for granular control or `All Files Access` for ease of use. 
2. **Define the Source**: Pick any folder (or multiple) and decide if you want to scan subfolders.
3. **Choose which files**: Target files by extension, size, age, or advanced name patterns.
4. **Set the Destination**: Choose where the files belong and how to handle name conflicts.
5. **Run or Schedule**: Run manually on-demand, or set an Hourly, Daily, or Weekly schedule.

## 🖼️ Screenshots

<table>
<tr>
<td width="33%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_rules.jpg" alt="Home Page: Rules" width="300" /><br />
</td>
<td width="33%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_multiselect.jpg" alt="Light & Dark themes." width="300" /><br />
</td>
<td width="33%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8_settings.jpg" alt="Extensive theming options. Make it your own." width="300" /><br />
</td>
</tr>
<tr>
<td width="33%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_templates.jpg" alt="Rule creation templates" width="300" /><br />
</td>
<td width="33%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_edit.jpg" alt="Rule editing" width="300" /><br />
</td>
<td width="33%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5_icons.jpg" alt="Set icons or your choice of emojis" width="300" /><br />
</td>
</tr>
<tr>
<td width="33%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6_history.jpg" alt="All runs saved in history" width="300" /><br />
</td>
<td width="33%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7_history.jpg" alt="Per file list. Option to undo." width="300" /><br />
</td>
<td width="33%" align="center" valign="top">
<video src="https://github.com/user-attachments/assets/99e8bd81-65b2-4961-908d-1d8a5a79b981" controls alt="FilePipe Intro." width="300" /><br />
</td>
</tr>
</table>

<table>
<tr>
<td width="50%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/tablet_1_rules.jpg" alt="Home Page: Rules" width="450" /><br />
</td>
<td width="50%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/tablet_2_multiselect.jpg" alt="Home Page: Rules Multi-select" width="450" /><br />
</td>
</tr>
<tr>
<td width="50%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/tablet_3_history.jpg" alt="All runs saved in history" width="450" /><br />
</td>
<td width="50%" align="center" valign="top">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/tablet_4_settings.jpg" alt="Extensive theming options. Make it your own." width="450" /><br />
</td>
</tr>
</table>


## ⚖️ License & Trademark Notice

The source code of this project is licensed under the GNU General Public License v3.0 (see the [LICENSE](LICENSE) file). 

However, the application names "Remember", "FilePipe", and "ObtainX", along with all original branding artwork, logos, and custom launcher icons, are the exclusive intellectual property and trademarks of the author. Redistribution or modification of the source code under the GPLv3 does not grant permission to use these brand assets in derivative works. All forks must be entirely rebranded.

## ➕ More Apps

<table>
  <tr>
    <td width="33%" align="center">
      <a href="https://github.com/bikram-agarwal/Remember">
        <img src="docs/assets/feature_remember.jpg" alt="Remember feature graphic" width="100%">
      <b>Remember</b></a><br/>
      <sub>Notes, tasks, and reminders that keep coming back until they are done.</sub>
    </td>
    <td width="33%" align="center">
      <a href="https://github.com/bikram-agarwal/ObtainX">
        <img src="docs/assets/feature_obtainx.jpg" alt="ObtainX feature graphic" width="100%">
      <b>ObtainX</b></a><br/>
      <sub>Supercharged Obtainium: get Android app updates straight from the source.</sub>
    </td>
    <td width="33%" align="center">
      <a href="https://github.com/bikram-agarwal/TagShelf">
        <img src="docs/assets/feature_tagshelf.jpg" alt="TagShelf feature graphic" width="100%">
      <b>TagShelf</b></a><br/>
      <sub>Tag-first local media organizer for Windows. Batch-edit native tags and ratings.</sub>
    </td>
  </tr>
</table>

---

<p align="center">
  <!-- Stack / Technical Chips -->
  <img alt="Android API" src="docs/assets/badge_android_api_31.svg"/>
  <img alt="Kotlin" src="docs/assets/badge_kotlin.svg"/>
  <img alt="Jetpack Compose" src="docs/assets/badge_jetpack_compose.svg"/>
  <img alt="Material You" src="docs/assets/badge_material_you.svg"/>
  <br/>
  <!-- Dynamic Lines of Code Badge -->
  <img alt="Lines of Code" src="https://img.shields.io/endpoint?url=https%3A%2F%2Ftokei.kojix2.net%2Fbadge%2Fgithub%2Fbikram-agarwal%2FFilePipe%2Flines&style=for-the-badge&color=aeff4d&labelColor=4b731a&label=Lines%20of%20code"/>
  <!-- Forks -->
  <a href="https://github.com/bikram-agarwal/FilePipe/network/members"><img alt="Forks" src="https://img.shields.io/github/forks/bikram-agarwal/FilePipe?color=DAA520&style=for-the-badge&labelColor=664D0F"/></a>
  <!-- Stars -->
  <a href="https://github.com/bikram-agarwal/FilePipe/stargazers"><img alt="Stars" src="https://img.shields.io/github/stars/bikram-agarwal/FilePipe?color=ffff00&style=for-the-badge&labelColor=a1a116"/></a>
  <a href="https://github.com/bikram-agarwal/FilePipe/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/bikram-agarwal/FilePipe/total?color=00bcd4&style=for-the-badge&labelColor=006064"/></a>
  <br/>
  <!-- Distribution Badges -->
  <a href="https://github.com/bikram-agarwal/FilePipe/releases/latest"><img alt="Release" src="https://img.shields.io/github/v/release/bikram-agarwal/FilePipe?color=57606A&include_prereleases&logo=github&style=for-the-badge&labelColor=24292F"/></a>
  <a href="https://play.google.com/store/apps/details?id=dev.bikram.filepipe"><img alt="Play Store" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fplaybadges.pavi2410.com%2Fapp%2Fdetails%3Fid%3Ddev.bikram.filepipe%26country%3Dus&query=%24.version&prefix=v&label=Play%20Store&color=00BFA5&logo=google-play&style=for-the-badge&labelColor=01875F"/></a>
  <a href="https://f-droid.org/packages/dev.bikram.filepipe.gh"><img alt="F-Droid" src="https://img.shields.io/f-droid/v/dev.bikram.filepipe.gh?color=42A5F5&logo=FDROID&style=for-the-badge&labelColor=1976D2"/></a><br/>
Made with ❤️ by Bikram Agarwal
</p>
