# ParityLens

Compose Multiplatform screens drift apart between platforms: a stray spacer on Android, a text
that wraps on phones, a banner that never shows up on desktop. ParityLens puts the same screen
from several devices side by side and lists what differs, with a likely cause for each.

```
 ┌──────────────┐  WebSocket   ┌─────────────────────────┐   WebSocket + HTTP   ┌────────────┐
 │ app + probe  │ ───────────▶ │ Studio host             │ ───────────────────▶ │ web viewer │
 │ Android,     │  layout+PNG  │ server, diff, desktop UI│   layout, images     │ (Wasm)     │
 │ desktop      │ ◀─────────── │                         │ ◀─────────────────── │            │
 └──────────────┘   capture    └─────────────────────────┘     capture all      └────────────┘
```

| Module       | Targets                             | |
|--------------|-------------------------------------|-|
| `core`       | JVM, Android, Wasm, native          | Protocol, diff engine, hints |
| `probe`      | Desktop, Android                    | `ParityProbe { }`, `Modifier.parityTag()`, capture, client |
| `server`     | JVM, Linux, macOS, Windows          | Studio host: state and Ktor server |
| `studio`     | Desktop, Wasm                       | Studio UI (EN, ES, PL) |
| `demo`       | Android, Desktop                    | Sample app with one planted bug per platform |
| `androidApp` | Android                             | Android entry point for `demo` |

About 93% of the Kotlin code is in `commonMain`.

## How the diff works

Pixel diffs fall apart as soon as screen sizes differ, so ParityLens compares how tagged nodes
relate to each other:

| Check     | Example |
|-----------|---------|
| Missing   | `promo_banner` is missing on Desktop |
| Order     | `body` is above `header` on Android |
| Offset    | `login_button` sits 12 dp lower on Android, measured from `password_field` |
| Text wrap | `title` takes 2 lines on Android, 1 on Desktop |
| Size      | 48 dp tall on Desktop, 56 dp on Android |
| Alignment | `forgot_link` is centred on Desktop, end-aligned on Android |

Gaps are measured from the node above and alignment from the content frame (the union of the
tagged nodes), so a centred max-width column on desktop lines up with a full-width phone layout.
Differences of 4 dp or less are ignored.

## Running it

You need JDK 17+, and Android Studio with the API 37 SDK for the Android demo.

```sh
./gradlew :studio:run                # Studio
./gradlew :demo:run                  # demo, desktop
./gradlew :androidApp:installDebug   # demo, Android (emulator or USB)
adb shell am start -n dev.paritylens.demo/dev.paritylens.demo.app.MainActivity
```

Studio keeps `adb reverse tcp:8737 tcp:8737` set on every connected emulator and USB device, so
the probe reaches it on `localhost`. It finds adb through `ANDROID_HOME`, `ANDROID_SDK_ROOT`,
`local.properties`, the default SDK location or `PATH`. If it can't, it says so at startup and you
can run the command yourself. `PARITY_ADB=off` turns this off.

Both apps show a small "connected" badge. On the Login screen Studio should report three
differences:

1. `title` wraps on the phone. Not planted, that's just a narrow screen.
2. `login_button` is 12 dp lower on Android (extra spacer in `androidMain`).
3. `promo_banner` is missing on desktop (hidden in `desktopMain`).

Toggle "Apply fixes (demo)" in the apps and only the first one should remain. Sign in to compare
the Home screen as well.

### Web viewer

The same UI built for Wasm. It connects to a running host and mirrors it, including Capture all.

```sh
./gradlew :studio:wasmJsBrowserDevelopmentRun
```

Use `?host=192.168.1.20:8737` to point it at another machine and `?lang=pl` to pick a language.
The viewer only gets layout updates over the socket; screenshots are fetched over HTTP when they're
on screen, cached by version.

### Native server

The host also builds as a native binary, which is handy on CI. Pair it with the web viewer.

```sh
./gradlew :server:runReleaseExecutableLinuxX64   # or MacosArm64, MacosX64, MingwX64
```

### Languages

English by default, plus Spanish and Polish. Switch in the top bar, or start with
`PARITY_LANG=pl` (desktop) or `?lang=pl` (web). Translations are plain Kotlin objects behind a
`Strings` interface, so a missing string is a compile error.

### AI explanations

Every difference has an offline hint. With `ANTHROPIC_API_KEY` set, the desktop app also shows an
"Ask AI" button that answers in the UI language. Only the measured differences are sent, no
screenshots or code. `PARITY_AI_MODEL` overrides the model.

## Using it in your own app

```kotlin
ParityProbe(screen = currentRoute, config = ParityConfig(enabled = BuildConfig.DEBUG)) {
    AppContent()
}

Button(onClick = ::signIn, modifier = Modifier.parityTag("login_button")) { Text("Sign in") }

Text(
    title,
    modifier = Modifier.parityTag("title"),
    onTextLayout = parityTextLayout("title"), // enables the text wrap check
)
```

Use the same tag on every platform. For a device on Wi-Fi, set
`studioUrls = listOf(studioUrl("192.168.1.20"))`. On desktop, `PARITY_STUDIO_HOST` does the same.

## API

```sh
./gradlew :studio:run --args="--headless"
curl localhost:8737/api/report
curl localhost:8737/api/devices
```

The first device to connect is the baseline. In the UI, click a device chip to make it B, or
click A/B to swap them.

## Tests

```sh
./gradlew :core:jvmTest :server:jvmTest :studio:desktopTest
```

These cover the diff engine, the protocol, host state, the translations and adb handling. Two of
them run end to end over real sockets, probe to host to viewer and back. CI runs them on Linux
and macOS and also builds the Android app, the Wasm viewer and the native server.

## Implementation notes

- `parityTag` is a `Modifier.Node` implementing `GlobalPositionAwareModifierNode`; it registers
  its coordinates with the nearest probe, which converts them to dp relative to its root.
- Screenshots come from recording the probe's content into a `GraphicsLayer`. PNG encoding is the
  only platform-specific part (`Bitmap.compress` on Android, Skia elsewhere).
- Transport is Ktor WebSockets (OkHttp, CIO, Js). Layout goes as JSON, the PNG as a
  binary frame right after it. Protocol 1 probes, which inline Base64, are still accepted.
- The UI only knows about `StudioSource`: `LocalStudio` on desktop, `RemoteStudio` in the browser.

## Known limitations

- Only tagged nodes are compared.
- `SurfaceView`, video and some platform views may capture blank. Layout data still works.
- Plain `ws://`, meant for debug builds on a trusted network.
- The native server doesn't list LAN addresses at startup.
- No iOS target yet. The probe only needs a PNG encoder and an HTTP engine per platform, so
  adding it is mostly a matter of testing on a Mac.

## License

MIT
