# Absencium

A student companion for Android. It tracks attendance, keeps notes for the classes you missed, and shows what is coming up. Everything stays on your phone: there is no account and no server.

[Download the latest release](https://github.com/skywa1ker404/Absencium/releases/latest) · Android 9 or newer · GPL-3.0

Absencium is young. Do not make it the only record of your attendance; back up regularly from **Settings → Storage & Data**.

## What it does

- **Attendance and calendar.** Mark lectures present, absent, excused, extra or bunked, and see the percentage per subject and overall. Set up a timetable, holidays (with Saturday and Sunday switches), exams, the first day of the week and semester dates. A "what if" calculator shows how many lectures you can still miss or need to attend, including lectures that fall on exam days. Earlier attendance can be filled in at once, and a finished semester can be kept as a snapshot and compared with the others.
- **Reminders** for lectures, exams and low attendance. They are off until you pick them.
- **Vault.** Notes by subject with a block editor, photos, sketches, recordings, drafts and PDFs. It also has a syllabus tree, flashcards, a focus timer, a planner and a trash you can restore from.
- **Search** across notes, PDFs, topics, flashcards and exams.
- **AI help, optional.** Chat and turning photos, text and PDFs into notes, using your own provider and key. It is off until you turn AI Features on, and nothing is sent until you press an AI button.
- **Appearance.** Light and dark modes, Monet colours on Android 12 and newer, colour presets or your own hex colours, and an optional frosted "Liquid Glass" style with a Performance mode for slower phones. A Reduce motion switch calms animations; Battery Saver does it automatically.
- **Backup and restore** to a file you choose, with the parts you pick and an optional password.

Home-screen widgets and sharing between students are not there yet.

## Install

1. Download the APK for your phone from the [latest release](https://github.com/skywa1ker404/Absencium/releases/latest). Almost every phone made in the last several years needs `arm64-v8a`; very old 32-bit phones need `armeabi-v7a`; `x86_64` is for emulators and some Chromebooks.
2. Compare its checksum with `SHA256SUMS.txt` from the same release. The release notes also give the signing certificate's SHA-256.
3. Open the file on your phone and allow installs from that source.

You can also add the repository to [Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fadd%2Fhttps%3A%2F%2Fgithub.com%2Fskywa1ker404%2FAbsencium).

Download APKs only from this repository. An update installs over the app only if it is signed with the same key.

## Privacy

- Notes, attendance, subjects and settings are stored on the device. There is no analytics and no advertising.
- Permissions: `INTERNET` (only for the optional AI features), `POST_NOTIFICATIONS` and `RECEIVE_BOOT_COMPLETED` (reminders, and setting them again after a restart), `SCHEDULE_EXACT_ALARM` on Android 12 only (the optional "on the minute" reminders) and `RECORD_AUDIO` (asked when you make a recording).
- With AI turned on, the text, images or transcripts you choose to send go to the provider you picked, under that provider's terms. The API key is stored encrypted on the device and is not written to the debug log.
- Plain `http://` is allowed so you can use a server on your own network, such as Ollama; the app warns you when you do.
- Android's own app backup is off. Use the in-app backup.

## Build

You need JDK 17 and the Android SDK.

```
./gradlew assembleRelease
```

This produces an unsigned build unless you give it your own key through the `ABSENCIUM_KEYSTORE_FILE`, `ABSENCIUM_KEYSTORE_PASSWORD`, `ABSENCIUM_KEY_ALIAS` and `ABSENCIUM_KEY_PASSWORD` environment variables. The first build downloads a pinned speech library and checks its checksum. A build you sign yourself has a different signature and will not install over the official one.

## Contributing

Bug reports and ideas are welcome as [issues](https://github.com/skywa1ker404/Absencium/issues); leave out private academic records and API keys. Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## Licence

Absencium is licensed under the GNU General Public License v3.0 ([LICENSE](LICENSE)).

The AI hub in `aihub/` is ported from LastChat and RikkaHub and stays under AGPL-3.0 ([aihub/LICENSE-AGPL-3.0](aihub/LICENSE-AGPL-3.0)). GPL-3.0 and AGPL-3.0 section 13 allow the two to be combined, and the AGPL network clause applies to the combined work. Details are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Fonts, icons, libraries and colour schemes keep their own licences: see [docs/THIRD_PARTY_LICENSES.md](docs/THIRD_PARTY_LICENSES.md), [docs/DEPENDENCY_LICENSES.md](docs/DEPENDENCY_LICENSES.md) and [docs/licenses](docs/licenses). The same notices are in the app under **About → Legal → Open-source licences**.

Written by skywa1ker404 with AI assistance. This is an independent project and is not affiliated with any educational institution.

If it is useful to you, you can [buy me a chai](https://www.buymeachai.in/skywa1ker404).
