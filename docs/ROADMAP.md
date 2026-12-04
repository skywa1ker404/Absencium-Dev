# Roadmap: Android features by API level

Absencium supports Android 9 (API 28) and newer (`minSdk` in `app/build.gradle.kts`). Newer Android features are used only where they exist, and the app works without them. Nothing here needs the internet.

| Feature | Needs | Without it |
|---|---|---|
| Notification channels (one per kind of reminder) | API 26+ (always present) | n/a |
| Notification permission prompt | API 33 (`POST_NOTIFICATIONS`) | Allowed by default; no prompt |
| Exact reminders ("On the minute") | API 31 for the permission page; `SCHEDULE_EXACT_ALARM` declared up to API 32 | Battery-saving inexact alarm |
| Real blur for Liquid Glass and frosted overlays | API 31 (`RenderEffect`) | Solid surfaces with the same colours |
| Monet wallpaper colours | API 31 | Default theme and presets |
| Glass lens bending | API 33, Quality mode | Blur without the lens |
| Calm motion when the phone is hot | API 29 (thermal status) | Follows Battery Saver and the Reduce motion switch only |
| Battery Saver detection | API 21+ (always present) | n/a |
| Refresh rate capped at 90 Hz | API 30 for the display mode lookup; API 23 for the preferred mode | The system's own rate |
| Microphone recording | API 31 uses the context-aware recorder | The older recorder on API 28 to 30 |
| Automatic visual quality choice | API 29 and 7 GiB of memory for Quality | Low or Performance |

Reduced motion follows, in this order: the Reduce motion switch, Android's "Remove animations", Battery Saver and a hot phone. Blur and colours are kept.
