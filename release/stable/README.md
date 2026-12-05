<h1 align="center">Absencium</h1>

<p align="center"><strong>A student companion for Android that keeps your attendance, notes and deadlines on your own phone.</strong></p>

<p align="center">
  <a href="https://github.com/skywa1ker404/Absencium/releases/latest"><img src="https://img.shields.io/github/v/release/skywa1ker404/Absencium?style=flat&logo=github&label=Latest%20release" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/Licence-GPL--3.0-blue?style=flat" alt="GPL-3.0 licence"></a>
  <img src="https://img.shields.io/badge/Android-9.0%2B-3DDC84?style=flat&logo=android&logoColor=white" alt="Android 9.0 and newer">
</p>

<p align="center"><img src="docs/images/hero.png" alt="Absencium on three phones: the home screen with the bunk buffer, the attendance calendar and the Vault with one folder per subject" width="880"></p>

---

I am a student, and I wanted one app that answers the questions I actually ask during a semester. How much can I still skip this week? Did I ever get the notes from the day I was away? What is due before the exams? Absencium is my answer to that. It is free, it has no account and no ads, and it works fully offline.

It is a young app that I build in my free time, so please keep a backup. **Settings → Storage & Data** will write one to a file you choose.

<sub>The pictures in this README are illustrations I drew for the project. They show invented subjects and notes, not real data and not screenshots.</sub>

<p align="center"><img src="docs/images/gallery.png" alt="Five screens of Absencium: Home, Attendance, Vault, Study and Appearance" width="880"></p>

## Attendance that does the maths

<img src="docs/images/feature-attendance.png" alt="The attendance screen with its calendar and subject progress bars next to the timetable editor" width="880">

Mark each lecture as present, absent, excused, extra or bunked, and Absencium shows your percentage per subject and overall against the goal you set. Practicals and labs can count for more than a normal lecture, and you can limit the count to your semester dates.

- **Home at a glance**: your percentage, a bunk buffer ("you can miss 2 more lectures and stay at 75%"), the absences you have not collected notes for, your next lecture and a countdown to each exam with its priority.
- **Calendar**: a month view with a jump to any month, a switch between this month and all months, a six-month chart and a one-tap "Present today" or "Absent today". Extra classes can be added on the day.
- **Timetable**: weekly lectures with room, teacher and type. Search it, copy one day onto other days, and import an exam timetable and holidays.
- **Coming up** lists lectures, exams and holidays day by day, and **Past attendance** fills earlier days from the timetable in one step instead of tapping day by day.
- **"What if"**: pick a subject and see what your percentage becomes if you miss the next few lectures, how many you must attend to get back above your goal, or what happens if you skip the lectures that fall on exam days.
- Saturday and Sunday can be holidays, and the first day of the week is yours to choose.
- **End of semester**: keep a snapshot of the final numbers and compare semesters side by side.

## A vault for the notes you cannot afford to lose

<img src="docs/images/feature-vault.png" alt="The Vault with one folder per subject next to the note editor with its formatting toolbar" width="880">

Notes live in one folder per subject, and each folder shows how many notes are finished and how many are guides. The editor is built from blocks: headings, lists, checklists, tables, code, links, photos, doodles, voice recordings and audio, with undo and redo and a marker that shows when your note is saved. Notes can be sorted by newest or by recently edited, and drafts have their own place.

- **Syllabus tree** per subject, so notes, past papers and guides hang off the topic they belong to.
- **Missed a lecture?** When you are absent, Absencium tracks whether you collected that day's notes.
- **Search everything** across notes, PDFs, topics, flashcards and exams, with quick filters for syllabus, exam, notes and guides.
- **Trash**: anything you delete stays for 30 days. Restore one item or everything, filter by type, or empty it for good.

## Study tools

<img src="docs/images/feature-study.png" alt="The Study screen with its timers and tools next to the exam countdown" width="880">

- **Timers**: a 25-minute Pomodoro, an open-ended stopwatch and 10 or 15-minute break countdowns.
- **Calendar and to-do**: your day, your list and your own events in one place.
- **Flashcards**: review decks and keep the difficult cards close.
- **Grades and GPA**: marks, pass marks and your average.
- **Attendance insights**: goals and how many lectures you can still skip.
- **Export and share**: your calendar, CSV files and a PDF report.

## Reminders, only if you want them

Nothing nags you until you switch it on. You can be reminded before a lecture, before an exam, or when your attendance slips under your goal. By default one battery-friendly alarm does the job, so a reminder can arrive a few minutes late. If you would rather have it on the minute, allow exact alarms.

## AI, bring your own key

<img src="docs/images/feature-ai.png" alt="The AI chat with its starter suggestions next to the note editor and its list of AI actions" width="880">

The AI features are optional and off by default. Turn on **AI Features**, add a provider and your own key, and you can chat or turn photos, text and PDFs into notes. Nothing leaves the phone until you press an AI button, and then only what you chose to send goes to the provider you picked.

- **Chat** with a character whose instructions you can edit. The starter suggestions use your own timetable, exams and notes ("make a revision plan for my exam in 3 days", "summarise my latest note"). Past chats have their own list with search and statistics.
- **In the note editor**: ask the AI to change or write something, by typing or by voice, or use a ready-made action on the whole note: summarise, shorten, polish, fix grammar, extend, continue, explain simply, key points, to-do list, quiz me and translate.

## Looks

<img src="docs/images/feature-looks.png" alt="The Appearance screen next to the home screen" width="880">

Material 3 Expressive, with plenty of ways to make it yours:

- **Mode**: light, dark or follow the system, with an optional pure-black dark mode for OLED screens. Display size has four steps.
- **Colour**: the default calm greens, Monet colours on Android 12 and newer, 24 presets (Nord, Dracula, Gruvbox, Catppuccin, Solarized, Rosé Pine, Tokyo Night and more), or your own hex colours.
- **Styles**: the standard look, frosted Liquid Glass, Pixelated and Dot matrix.
- **Shape**: the corner radius is a slider, the bottom bar can float or sit anchored, and your avatar can be an eight-leaf flower, a circle, a four-leaf clover, a ghost or nothing, with an optional frame.
- **Visual quality**: Performance, Low or Quality mode, so slower phones stay smooth. If animations bother you, **Reduce motion** calms them, and Battery Saver does the same automatically.

<img src="docs/images/presets.png" alt="Eight of the colour presets drawn as small previews: Nord, Dracula, Gruvbox, Catppuccin, Solarized, Rose Pine, Tokyo Night and Monochrome" width="880">

## What it does not do yet

No home-screen widgets and no sharing with classmates. There is no sync either, on purpose: your data stays on your phone and moves only when you make a backup.

## Install

1. Open the [latest release](https://github.com/skywa1ker404/Absencium/releases/latest) and download the APK for your phone. Almost every phone from the last several years needs `arm64-v8a`. Very old 32-bit phones need `armeabi-v7a`, and `x86_64` is for emulators and some Chromebooks.
2. Compare its checksum with the matching line in `SHA256SUMS.txt`. The release notes also give the signing certificate's SHA-256.
3. Open the file on your phone and allow installs from that source.

You can also add the repository to [Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fadd%2Fhttps%3A%2F%2Fgithub.com%2Fskywa1ker404%2FAbsencium) and let it handle updates.

Only download the APK from this repository; a copy from anywhere else may have been changed. An update installs over the app only when it is signed with the same key.

## Privacy

<img src="docs/images/privacy.png" alt="Notes, attendance and settings stay on the phone; only what you send to an AI provider you chose ever leaves it" width="880">

- Notes, attendance, subjects and settings live on the device. There is no analytics and no advertising.
- Permissions: `INTERNET` (only for the optional AI features), `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED` (reminders, and setting them again after a restart), `SCHEDULE_EXACT_ALARM` on Android 12 only (the optional on-the-minute reminders) and `RECORD_AUDIO` (asked only when you make a recording).
- With AI on, the text, images or transcripts you send go to your chosen provider under that provider's terms. The API key is stored encrypted on the device and is not written to the debug log.
- Plain `http://` is allowed so you can use a server on your own network, such as Ollama. The app warns you when you do.
- Android's own app backup is off. Use the in-app backup.

## Build it yourself

You need JDK 17 and the Android SDK.

```
./gradlew assembleRelease
```

The result is unsigned unless you give it your own key through the `ABSENCIUM_KEYSTORE_FILE`, `ABSENCIUM_KEYSTORE_PASSWORD`, `ABSENCIUM_KEY_ALIAS` and `ABSENCIUM_KEY_PASSWORD` environment variables. The first build downloads a pinned speech library and checks its checksum. A build you sign yourself has a different signature, so it will not install over the official one.

## Questions

**Is it really free?** Yes. It is free software under the GPL-3.0. A third-party AI provider may have its own limits or prices.

**Does it work offline?** Yes, apart from the optional AI features, which need a connection to your provider.

**Why is it not on the Play Store?** It is distributed through GitHub for now.

**Will there be an iOS version?** No. Absencium stays Android-only.

**Who makes it?** Me, skywa1ker404, a student working on it in spare time. I decide what it does and how it looks, and I use AI tools to help write the code.

## Contributing

Bug reports and ideas are welcome as [issues](https://github.com/skywa1ker404/Absencium/issues). Please leave out private academic records and API keys. Read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## Licence

Absencium is licensed under the GNU General Public License v3.0 ([LICENSE](LICENSE)).

The AI hub in `aihub/` is ported from LastChat and RikkaHub and stays under AGPL-3.0 ([aihub/LICENSE-AGPL-3.0](aihub/LICENSE-AGPL-3.0)). GPL-3.0 and AGPL-3.0 section 13 allow the two to be combined, and the AGPL network clause applies to the combined work. Details are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Fonts, icons, libraries and colour schemes keep their own licences: see [docs/THIRD_PARTY_LICENSES.md](docs/THIRD_PARTY_LICENSES.md), [docs/DEPENDENCY_LICENSES.md](docs/DEPENDENCY_LICENSES.md) and [docs/licenses](docs/licenses). The same notices are in the app under **About → Legal → Open-source licences**.

Written by skywa1ker404 with AI assistance. Absencium is an independent project and is not affiliated with any educational institution.

---

<p align="center">If it saves you a bad week, you can <a href="https://www.buymeachai.in/skywa1ker404">buy me a chai</a>. · <a href="https://skywa1ker404.github.io/apps/absencium/">Website</a></p>
