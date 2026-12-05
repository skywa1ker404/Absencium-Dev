<h1 align="center">Absencium</h1>

<p align="center"><strong>A student companion for Android that keeps your attendance, notes and deadlines on your own phone.</strong></p>

<p align="center">
  <a href="https://github.com/skywa1ker404/Absencium/releases/latest"><img src="https://img.shields.io/github/v/release/skywa1ker404/Absencium?style=flat&logo=github&label=Latest%20release" alt="Latest release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/Licence-GPL--3.0-blue?style=flat" alt="GPL-3.0 licence"></a>
  <img src="https://img.shields.io/badge/Android-9.0%2B-3DDC84?style=flat&logo=android&logoColor=white" alt="Android 9.0 and newer">
</p>

---

I am a student, and I wanted one app that answers the questions I actually ask during a semester. How much can I still skip this week? Did I ever get the notes from the day I was away? What is due before the exams? Absencium is my answer to that. It is free, it has no account and no ads, and it works fully offline.

It is a young app that I build in my free time, so please keep a backup. **Settings → Storage & Data** will write one to a file you choose.

## Attendance that does the maths for you

Mark each lecture as present, absent, excused, extra or bunked, and Absencium shows your percentage per subject and overall against the goal you set. Practicals and labs can count for more than a normal lecture, and you can limit the count to your semester dates.

- **"What if"**: pick a subject and see what your percentage becomes if you miss the next few lectures, how many you must attend to get back above your goal, or what happens if you skip the lectures that fall on exam days.
- **Timetable, holidays and exams**: Saturday and Sunday can be holidays, and the first day of the week is yours to choose.
- **Forgot to mark a few weeks?** Fill in past attendance in one step instead of tapping day by day.
- **End of semester**: keep a snapshot of the final numbers and compare semesters side by side.

## A vault for the notes you cannot afford to lose

Notes are organised by subject, with a block editor, photos, sketches, voice recordings, drafts and PDFs. When you are absent, Absencium tracks whether you collected that day's notes. Each subject also gets a syllabus tree, so notes, past papers and guides hang off the topic they belong to.

The Vault also holds flashcards, a focus timer and a planner. Anything you delete goes to a trash you can restore from, and search covers notes, PDFs, topics, flashcards and exams.

## Reminders, only if you want them

Nothing nags you until you switch it on. You can be reminded before a lecture, before an exam, or when your attendance slips under your goal. By default one battery-friendly alarm does the job, so a reminder can arrive a few minutes late. If you would rather have it on the minute, allow exact alarms.

## AI, bring your own key

The AI features are optional and off by default. Turn on **AI Features**, add a provider and your own key, and you can chat or turn photos, text and PDFs into notes. Nothing leaves the phone until you press an AI button, and then only what you chose to send goes to the provider you picked.

## Looks

Material 3 Expressive, light and dark, Monet colours on Android 12 and newer, a pile of colour presets, or your own hex colours. There is an optional frosted Liquid Glass style, with a Performance mode for slower phones. If animations bother you, **Reduce motion** calms them, and Battery Saver does the same automatically.

## What it does not do yet

No home-screen widgets and no sharing with classmates. There is no sync either, on purpose: your data stays on your phone and moves only when you make a backup.

## Install

1. Open the [latest release](https://github.com/skywa1ker404/Absencium/releases/latest) and download the APK for your phone. Almost every phone from the last several years needs `arm64-v8a`. Very old 32-bit phones need `armeabi-v7a`, and `x86_64` is for emulators and some Chromebooks.
2. Compare its checksum with the matching line in `SHA256SUMS.txt`. The release notes also give the signing certificate's SHA-256.
3. Open the file on your phone and allow installs from that source.

You can also add the repository to [Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fadd%2Fhttps%3A%2F%2Fgithub.com%2Fskywa1ker404%2FAbsencium) and let it handle updates.

Only download the APK from this repository; a copy from anywhere else may have been changed. An update installs over the app only when it is signed with the same key.

## Privacy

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
