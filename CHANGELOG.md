# Changelog

All notable changes to **NexusClone** are documented here.

## [v5.0.0] - 2027-01-02

### Complete 1:1 Axiom Full-App Rebuild (Every Single Screen!)
- **Opens Straight onto Axiom `Sessions`:** App now opens directly onto the unified **Sessions** dashboard (`All | • Online | • Offline`, `Cards | Compact`, live previews, `Start All`, `Idle Screen`, and 1-tap `Manage session`).
- **Complete 1:1 `Library` Rewrite:** Rebuilt from scratch with Axiom's exact **`Upload an APK`** dashed dropzone, **`Add an app from a link`** HTTPS downloader, **`Delta #1 Recommended`**, **`Update installed clones`**, plus clean **`Executor Files`** and **`Backups`** tabs.
- **Complete 1:1 `Settings` Rewrite:** Rebuilt every single tab (**`Appearance` · `Engine` · `Automation` · `Controls` · `Webhooks` · `Privacy` · `Logs`**) inside unified hairline-divided matte panels (`NexusUnifiedPanel`) with 34dp tinted icon badges, Axiom's 2-column wireframe theme grid (all 7 themes), white-track pill toggles, and the new **`Privacy → Hide usernames`** toggle with live censored preview.
- **Zero Old UI Left Behind:** Replaced every remaining chunky Material3 `FilterChip`, old `ToggleRow`, and separate stacked box across the entire app.

## [v4.1.0] - 2027-01-02

### Exact 1:1 Axiom Visual Polish & Full Feature Parity
- **Unified Hairline-Divided Panels (`NexusUnifiedPanel`):** Replaced separate noisy setting boxes with Axiom's exact single matte rounded container separated by crisp `1dp` hairline dividers.
- **Axiom Crisp White-Track / Outlined-Off Toggles:** Upgraded `NexusToggle` to match Axiom's signature high-contrast pill toggle switches.
- **Complete 1:1 `Manage session` (All 6 Tabs with Icons & Blue Count Badges):**
  - **`Essentials`:** `RAM trimming`, `FPS limit`, `Fast flags`, `Headless`, and **`Auto tuning`** (with confirmation dialog).
  - **`Graphics`:** `Renderer (OpenGL)`, `Resolution (100%–25%)`, **`3D resolution (FBO)`** (`100%–6%` + confirmation dialog), `Lower texture quality`, and `Reuse preview memory`.
  - **`CPU`:** `CPU use in the background`, `CPU priority`, **`CPU cores` (big.LITTLE `Faster cores` / `Slower cores` grid)**, and `Mute session audio`.
  - **`Storage`:** **`Redirect to external storage`** (isolated per-session Delta/Arceus X folder).
  - **`Security`:** **`Protect Roblox logins`** + `Auto-Rejoin` + `Safe Auto-Clicker`.
  - **`Controls`:** Live preview + Phone Keyboard + Rotate + Back.
- **Unified `Sessions` Page (`All | Online | Offline`):** View and start offline clones right alongside live running sessions in both `Cards` and `Compact` modes.

## [v4.0.0] - 2027-01-02

### Flagship v4.0.0 — Full Axiom-Grade Experience & Instant Topbar Controls
- **Instant Topbar Quick Actions (No Hunting in Settings!):**
  - **1-Tap Quick Theme Switcher (`🌙`/`☀️`):** Switch between **Obsidian / Paper / Pure Black** and all 7 palettes (**Axiom, Deep Sea, Honeycomb, Moss, Cherry Cola, Frost, Sorbet**) straight from the top-right bar.
  - **1-Tap Quick Auto-Rejoin Sheet (`⚡`):** Toggle Auto-Rejoin, Auto-Join on Launch, edit your Place ID / Private Server link, or hit **Join All Running Now** from any screen.
- **Full 5-Tab `Manage session` Studio (`Essentials` · `Graphics` · `CPU` · `Automation` · `Controls`):**
  - Every setting card now features a **34dp tinted rounded-square icon container**, crisp tag badges (`Experimental`, `Next start`), `Standard | Advanced` segmented controls, right-aligned inline unit inputs (`15 FPS`), a collapsible **`Changes from default (N)`** summary accordion with per-setting reset arrows, and a floating **sticky `Unsaved changes` bottom bar** (`Discard changes` | `Save settings`).
- **New `Overview` & `Presets` Screens:**
  - **Overview:** 2-column Device & Sessions summary cards, live CPU/RAM telemetry bars, quick Start All / Stop All, and live Activity Log.
  - **Presets:** 1-tap performance profiles (**`Ultralight AFK`**, **`Light Farm`**, **`Smooth`**) that apply Headless + FastFlags + RAM Trimming + FPS caps to all clones at once, plus dashed custom slot cards.

## [v3.3.0] - 2027-01-02

### Complete Axiom UI/UX Rebuild (Settings, Library Launch Rows & Session Presets)
- **Axiom Direct-Tab Settings:** Replaced the old drill-down chevron list with Axiom's direct horizontal pill tab bar (**`Appearance` · `Engine` · `Automation` · `Controls` · `Webhooks` · `Logs`**) with live status dots.
- **Axiom Horizontal Launch Rows (Library):** Replaced the bulky 2-column square cards and giant white `Launch` bricks with sleek single-column Axiom session rows (app icon + status dot + inline RAM/FPS + compact `Start`/`Open` pill + 3-dot menu).
- **Razor-Sharp `AxiomPillChip` Everywhere:** Replaced chunky default Material3 `FilterChip`s across Settings, Library, and Manage Session with crisp hairline-bordered Axiom pill chips.
- **Apply Settings to All Sessions:** 1-tap **"Apply These Settings to All Sessions"** button inside **Manage session** to push Headless, FastFlags (`Default/Light/Ultralight`), RAM Trimming, FPS Cap, CPU Priority, and Mute to every running clone and save as global defaults.

## [v3.2.0] - 2027-01-02

### Full Axiom Dashboard Layout Redesign & Headless Performance Engine
- **True Headless Mode + FastFlags + RAM Trimming (`AxiomPerformanceEngine`):**
  - **Headless Mode:** Automatically suspends preview frame capture after 20s idle (`0%` bitmap/GPU copy overhead while scripts & menus keep running) and wakes live picture in 1 tap.
  - **Roblox FastFlags (`Default` / `Light` / `Ultralight`):** Automatically writes `ClientAppSettings.json` into each clone's sandbox to cap internal TaskScheduler FPS, disable shadows/post-FX/grass, and lower texture mipmaps.
  - **Active RAM Trimming (`Balanced / Aggressive / Maximum`):** Automatically trims unused game memory via `am send-trim-memory` when clones exceed threshold MB.
- **Complete Axiom `Sessions` & `Manage Session` Layout Overhaul:**
  - Removed duplicate page headers across Sessions, Library, and Accounts so the Axiom Topbar owns navigation cleanly.
  - Redesigned **Sessions** into **Axiom Cards** (16:10 live preview / Headless canvas, overlaid emerald `• Online` pill, mode badge, 3 color-coded `RAM / FPS / CPU` progress bars, `Uptime · Restarts`, and `Restart` + `Manage session` buttons) and **Axiom Compact List** (single-column rows with mini thumbnail & inline metrics).
  - Added full **Manage Session** page (`Performance` / `Automation` / `Controls` tabs) with Axiom's signature left emerald active-highlight bars.
- **All 7 Signature Axiom Themes:** **Axiom**, **Deep Sea**, **Honeycomb**, **Moss**, **Cherry Cola**, **Frost**, and **Sorbet** across Obsidian, Paper, and Pure Black modes.

## [v3.1.0] - 2027-01-02

### Full Axiom Lite Layout & Feature Suite
- **Axiom Topbar + Slide-Out Drawer (Portrait) & Left Sidebar (Landscape):** Replaced the bottom bar with a clean Axiom-style topbar + swipeable navigation drawer (`INSTANCES` · `WORKSPACE`) with live session/clone/account counts, controls pill, and pinned RAM/CPU footer.
- **Inline Session Rename:** Rename any clone (`Roblox #2` → `"Main Farm"`) from the 3-dot menu — reflected everywhere across Sessions, Library, Accounts, Discord reports, and Browser Remote.
- **Status Filter Pills, Multi-Select Bulk Actions & 3-Dot Session Menu:** Filter clones by `All / Online / Starting / Stopped`, multi-select for bulk Start / Stop / Delete, and access Rename / Open Foreground / Files / Stop / Clear Data / Delete from a clean 3-dot menu.
- **Direct APK URL Downloader & "Get Delta" Shortcut:** Paste any direct APK link (GitHub/CDN/direct URL) with optional in-place update mode, or tap **Get Delta** straight from the APK dialog.
- **Live Creation / Update Progress Bar + Cancel:** Real-time progress bar with a **Stop creating** button when cloning, downloading, or updating multiple instances.
- **Local Browser Remote Control (LAN):** Toggle on in **Settings → Controls** to view live frames, tap previews, and Start / Restart / Stop clones right from your PC browser on the same Wi-Fi (`http://<phone-ip>:8765`).

## [v3.0.0] - 2027-01-02

### Axiom-Inspired UI/UX Overhaul & Theme Engine Rebuild
- **Replaced Fishy Slate with Axiom Neutral Design System:** Rebuilt the entire theme engine around crisp surface elevation layers (`canvas → surface → panel → raised → selected`), hairline borders, high-contrast primary CTAs (`OnPrimary` ink auto-adapts cleanly), and semantic metric colors (`Online` emerald, `CPU` sky, `Memory` amber, `Danger` crimson).
- **3 Clean Modes & 6 Curated Palettes:** Choose **Obsidian** (default dark), **Paper** (crisp light), or **Pure Black** (OLED), paired with **Axiom (Monochrome)**, **Cobalt**, **Emerald**, **Amethyst**, **Crimson**, or **Amber**.
- **100% Theme-Reactive Controls & System Bars:** Fixed search bars, text fields, chips, checkboxes, dialogs, and Android's status/navigation bars so every single control adapts cleanly the instant you switch themes.

### New Axiom-Inspired Farming Features
- **Idle Screen (OLED Battery / Burn-In Saver):** Tap the eye-off icon in the **Sessions** header to drop into a pure-black `#000000` idle monitor showing live online count, CPU/RAM, and uptime while clones keep farming (double-tap anywhere to wake).
- **Performance Mode (Lighter Sessions):** 1-tap toggle in **Settings → Engine** that caps live previews to `2 FPS` to minimize CPU and battery usage during long multi-instance farming runs.
- **Update All Clones:** 1-tap **Update All** button in **Library → Clones** to upgrade all cloned instances to your latest installed Roblox APK without wiping data, cookies, or scripts.
- **Start After Reboot:** Optional toggle in **Settings → Automation** (`NexusBootReceiver`) to automatically relaunch NexusClone and start your clones after a device/cloud-phone reboot.

## [v2.2.4] - 2026-12-29

### Auto-Landscape, Independent Custom FPS & Auto-Clean Logcat
- **Auto-Landscape When Joining a Game:** `LiveDisplayManager` now monitors both VirtualDisplay rotation and Roblox's live in-game state and automatically resizes the VirtualDisplay to full native landscape when joining a game (while respecting manual Rotate taps).
- **Separate Display Preset (Resolution Only) & Custom FPS (1–60 FPS):** Decoupled FPS from Display Resolution presets so you can pick any resolution preset (`270×480` to `720×1280` or Custom) and set any custom FPS (`1–60 FPS` + quick chips `3/5/10/15/20/30/60`) independently.
- **Auto-Delete Old Logcats:** Added **Save Logcat (Replaces Old)** in **Settings → Logs & Info** (and updated `BlackBoxCore` logcat helper) to automatically delete previous `io.nexusclone.app_logcat*.txt` files before writing a fresh one so log files never pile up.

## [v2.2.3] - 2026-12-29

### Cleanup, Smart In-Game Queue, Real Phone Keyboard & VirtualDisplay Isolation
- **Removed Logcat Spam:** Permanently disabled NewBlackbox's leftover `startLogcat()` background process that was flooding `Downloads/logs/io.nexusclone.app_logcat.txt`.
- **True In-Game Sequential Start All & Restart All:** `Start All` and `Restart All` now check per-instance join targets and **only** inspect Roblox logs modified *after* the clone launched (never stale logs from earlier sessions), waiting until the previous clone actually finishes loading into the game before starting the next clone.
- **Real Phone Keyboard IME Bridge:** Tapping the **Keyboard** button now pops up your phone's real keyboard automatically and streams live typing, swipe-typing, Backspace, and Enter/Send directly into the VirtualDisplay (plus 1-tap Paste).
- **Fixed Foreground Roblox Leak:** Isolated `DisplayGatewayActivity` into its own `taskAffinity` and added `FLAG_ACTIVITY_MULTIPLE_TASK` (`0x18000000`) across gateway and BlackBox launches so Roblox stays pinned to its VirtualDisplay instead of jumping to the foreground screen.

## [v2.2.2] - 2026-12-29

### Android 14–16 Touch Injection Fix
- **Fixed Touch Not Responding on Android 14, 15, and 16:** Updated `TouchInjectorMain` to use `android.hardware.input.InputManagerGlobal.getInstance()` on Android 14–16+ (with automatic fallback to `InputManager.getInstance()` on Android 8–13) and proper `TOOL_TYPE_FINGER` `PointerProperties`/`PointerCoords`.
- **Verified Daemon Handshake + Automatic Shell Fallback:** `ControlsBridge` now verifies `TouchInjectorMain` reports `READY` on startup and cleanly falls back to `input -d <displayId>` if `app_process` is ever unavailable.

## [v2.2.1] - 2026-12-29

### Android 14–16 Crash Fixes (Fixes White-Splash → Black-Screen Crash)
- **Added `DETECT_SCREEN_CAPTURE` Permission + Safe Proxy Fallback:** Fixed the fatal `SecurityException: Permission Denial: registerScreenCaptureObserver` crash that killed Roblox immediately after its white splash screen on Android 14, 15, and 16.
- **Fixed `<activity-alias>` `ClassNotFoundException` (`LauncherAliasMain`):** `BPackageManager` and `AppInstrumentation` now automatically resolve `<activity-alias>` targets (`targetActivity`) instead of attempting to instantiate alias names as classes.
- **Android 15/16 `ClientTransaction` Compatibility:** Updated `HCallbackProxy` to inspect `mTransactionItems` when `mActivityCallbacks` is null on Android 15/16, and preserved `androidx.work.WorkManager` in ProGuard rules.

## [v2.2.0] - 2026-12-29

### Smart Sequential Start-All Queue
- **Wait Until Previous Clone Loads In-Game:** `Start All` now yields CPU priority on already-running clones while each new clone boots, waits until the current clone actually finishes loading into the game (via Roblox log + live frame/RAM settle check, with a safe timeout), and only then starts the next clone — eliminating multi-instance boot lag!

### Android 8–16 VirtualDisplay & Shizuku / Wireless ADB Preview Fix
- **Fixed White-Splash / Black-Screen Freeze on Android 12–16:** Upgraded `ImageReader` to 4-buffer `HardwareBuffer` (`USAGE_GPU_SAMPLED_IMAGE | USAGE_CPU_READ_OFTEN` on API 29+, 4-buffer fallback on Android 8–9), declared interactive touch + rotation VirtualDisplay flags on API 31+, added a 600ms awake handoff window in `DisplayGatewayActivity` (`FLAG_KEEP_SCREEN_ON`), and added `--windowingMode 1` + `KEYCODE_WAKEUP` so Roblox's 3D Vulkan/GLES `SurfaceView` renders cleanly on newer Android phones without breaking Android 10 Root or losing any saved data.

### Zero-Overhead Micro-Interactions (`transitions.dev`-Inspired)
- Added pure event-driven Compose spring animations (`0% CPU` when idle while farming): **Sliding Tabs** (`Compact | Detailed`, `Clones | Files | Backups`), **Spring Toggle Switches**, **Animated Checkboxes**, **Morphing Loading Buttons**, **Animated Focus Rings**, **Expandable Accordions**, and **Pop-in Notification Badges** on navigation icons.

## [v2.1.0] - 2026-12-27

### Consistent UI/UX Overhaul & Slimmer APK
- **Unified Crisp Geometry (No Weird Pills):** Replaced oversized oval pills across every screen with consistent `10dp` rounded-rectangle buttons, segmented controls, and `14dp` cards.
- **Sessions Layout Swap (Midnight-Inspired):** Moved **Restart**, **Stop**, and **Start All** cleanly into the top-right header bar, placed the **CPU / RAM / Live** usage card directly beneath, and positioned the full-width **`Compact` | `Detailed`** segmented switcher right above your live cards.
- **Settings Grouped List + Full-Width Sub-Pages:** Replaced the cramped portrait sidebar with a flagship iOS/Linear-style grouped list (**`GAMEPLAY`** · **`INTERFACE`** · **`SYSTEM`**) that drills into clean, full-width settings pages with a `← Back` bar.
- **Docked Edge-to-Edge Bottom Bar:** Replaced the floating bottom pill dock with a clean docked translucent bar so cards are never overlapped.
- **Much Smaller APK (R8 Shrinking + Removed ML Kit):** Enabled `minifyEnabled true` & `shrinkResources true` with safe BlackBox/Shizuku/TouchInjector keep rules and removed the heavy ~20 MB ML Kit OCR dependency in favor of lightweight **Roblox Log State Detection**.

## [v2.0.1] - 2026-12-27

### UI Polish & Bug Fixes
- **Fixed Cards Stuck on "Starting":** `LiveDisplayManager` now immediately transitions `instanceStatus` to `In game` (showing green `● XXX MB` / `Live`) the moment live frames arrive.
- **Classified Settings Sidebar (Portrait & Landscape):** Settings now uses a clean left sidebar grouped into **`GAMEPLAY`** (*Auto-Rejoin*, *Webhooks*), **`INTERFACE`** (*Appearance*), and **`SYSTEM`** (*Engine*, *Controls*, *Logs & Info*) even in portrait mode.
- **Minimalistic Sessions Header & Controls:** Removed heading subtitles across every screen, restored the clean 3-column **CPU / RAM / Live** usage card, and streamlined the action bar into a big **Start All** pill paired with icon-only **Restart** and **Stop** buttons.
- **Fixed Cramped Spacing & Truncated Labels:** Renamed *Executor Files* → **Files**, replaced cramped `Li` / `Op` buttons on Library clone cards with a clean full-width **Launch** pill + minimal icon row, and increased grid spacing across Sessions & Library.

## [v2.0.0] - 2026-12-27

### Major Architecture & UI Renovation
- **Clean 4-Section Architecture (`Sessions` · `Library` · `Accounts` · `Settings`):** Reorganized the entire app from the ground up with zero clutter.
- **Responsive Landscape Sidebar:** Automatically adapts into a sleek left sidebar on landscape/wide screens (with pinned live **RAM / CPU** bars at the bottom) and a floating 4-tab bottom dock on portrait phones, plus **Screen Orientation Lock** (`Auto` / `Portrait` / `Landscape`) in Appearance.

### Smart Auto-Rejoin & Performance
- **Roblox Log State Detection (`RobloxLogInspector`):** Reads Roblox's internal log alongside OCR to distinguish real disconnects (`Error 267/277/279`) from teleports/matches, detect `Update Required` and `Locked/Banned` states, and pause retries while offline.
- **Small Servers (Quiet Server Hopper):** Assigns each clone to its own distinct low-player public server via Roblox's API (private servers untouched).
- **Timed Rejoin (Anti-RAM Leak):** Optional scheduled restarts (`15m` to `12h`) that wait if you're actively touching the instance.
- **Per-Instance CPU Limit & Mute Audio:** Cycle `Off / Low / Strict` CPU priority (`renice`) and mute game audio per clone directly from **Sessions → Detailed**.
- **Rejoin & Stop Confirmation:** Prevents stray taps beside the live preview from interrupting an active game.

### Multi-Point & Safe Auto-Clicker
- **Multi-Point & Shared Auto-Clicker:** Record up to 8 tap points in Full View and toggle **Share All** to sync them across every running clone.
- **Safe Auto-Tapping:** Automatically holds taps while you touch the screen, load, teleport, or when a disconnect popup appears.

### Accounts & Cookie Upgrades
- **In-App Browser Login:** Sign into Roblox right inside an embedded WebView on-device to capture `.ROBLOSECURITY` with far lower security-lock risk.
- **Smart Bulk Cookie Parser:** Paste 1 or 50+ cookies in any format (`cookie`, `user:cookie`, `user:pass:cookie`, JSON, newline/space/comma separated) with live count, batch verification, and automatic clipboard wipe.
- **Account Health Badges & Bulk Export:** Checks `Active / Warned / Locked / Banned / Signed out` status and exports cookies (`Cookie list`, `user:cookie`, `JSON`) with 60s clipboard auto-clear.

### Library & Executor Files
- **Bulk Clone Creation:** Create `1×` to `10×` clones of Roblox, any installed app, or an APK in a single step.
- **Executor Shortcuts (`Autoexecute`, `Workspace`, `Configs`):** 1-tap folder switching, built-in code editor, **Sync to All Clones**, and **Bulk Delete** across every clone containing the same script.

### Discord Problem Alerts & Live Reports
- **Problem-Only Alerts:** Optional Discord Components V2 alerts when an account is locked/banned/warned/signed out or disconnects repeatedly — with account names hidden behind `||spoilers||`.

## [v1.2.0] - 2026-12-26

### Live Sessions Redesign (Compact & Detailed Modes)
- **2-Mode Switcher (`Compact` | `Detailed`):** Replaced the 4-button grid selector with a clean segmented **Compact / Detailed** switcher.
- **Detailed Mode (Focus View):** Large interactive live preview (with inline **Keyboard**, **Rotate**, **Full View**, and **Hide/Show details** controls) paired with a live **Instance Details** panel (**Rejoin**, **Stop**, **Auto-rejoin** toggle, **Game** target shortcut, **Auto-clicker** quick toggle) and a horizontal **`OTHER INSTANCES`** live thumbnail strip at the bottom. Automatically adapts side-by-side in landscape and stacked in portrait.
- **Compact Mode:** Tight multi-column live preview grid (2-col portrait / 3-col landscape) with per-clone RAM pills and tap-to-focus.

## [v1.1.2] - 2026-12-26

### Discord Live Report Overhaul
- **Live Report Only (No Session Spam):** Removed automatic session join/launch/OCR webhook spam — Discord now only receives scheduled or manual Live Reports.
- **Fishy Studios–Style Single-Card Layout (Discord Components V2):** Unified the entire report into one clean monochrome container (`accent_color: #E5E7EB`) with the thin 3D **NEXUS CLONE** banner embedded right at the top, crisp hairline dividers (`Separator`), clean `### Live Report` header, inline pill stats, and a muted `-#` footer.
- **Automatic Webhook Name & Profile Logo:** Webhooks now automatically post as **NexusClone** with the new frosted pearl-white & obsidian monochrome **NexusClone** circular profile avatar.
- **Removed Screenshots & Cleaner Wording:** Removed composite screenshot attachments and replaced clunky labels (`System Telemetry`, `Active Clients`) with simple, readable **Performance** and **Clones** sections.

## [v1.1.1] - 2026-12-26

### Bug Fixes
- **Discord Webhook Banner Cache Fix:** Cache-busted the `NEXUS CLONE` banner URL (`?v=111`) so Discord's CDN proxy immediately fetches the new thin monochrome 3D chrome banner instead of serving the cached old banner, and matched the banner embed accent bar to chrome white (`#E5E7EB`).

## [v1.1.0] - 2026-12-26

### Information Architecture & Reorganization
- **Dashboard:** Focused purely on managing & launching your clones, with a direct **Files** shortcut icon on every clone card and a 1-tap Controls Bridge chip (removed out-of-place Logs & Diagnostics buttons).
- **Live:** Dedicated to active sessions — live CPU/Cores/RAM/Uptime telemetry, `1×/2×/3×/4×` resizable preview grid, auto-aspect previews, per-clone RAM, and Full View controls.
- **Auto (reorganized):** Cleanly split into **`Auto-Join & OCR`** and **`Discord Reports`** (moved Discord Webhooks out of Settings into Automation where scheduled reporting belongs, featuring the new thin monochrome 3D **NEXUS CLONE** chrome banner).
- **Vault:** Unified data hub with **`Files`** (Clone File Explorer with Delta Autoexec shortcut & Sync-to-All), **`Cookies`**, and **`Backups`**.
- **Settings:** Cleanly focused on **`Appearance`** (Light/Dark/Pure Black + 5 palettes), **`Engine`** (Display Presets + Custom), **`Controls`** (Root/Shizuku/Wireless ADB), and **`Logs & System`** (Activity Logs, Diagnostics, Check Updates).

## [v1.0.8] - 2026-12-26

### New Features
- **Controls Bridge Gate:** Prompts to connect Root / Shizuku / Wireless ADB on launch and before cloning so you never forget when setting up a new device.
- **Live Telemetry & Resizable Grid:** Live Sessions now displays real-time **CPU %**, **CPU Cores**, **RAM (used / total GB)**, and **Uptime**; adds **1× / 2× / 3× / 4×** grid column sizing; auto-adjusts preview card aspect ratio (no black bars); and replaces `D32` with per-clone **RAM usage (`● Live · XXX MB`)**.
- **Clone File Explorer (`Vault → Files`):** Browse, create, edit (built-in Lua/config text editor), import, sync to all clones in 1 tap, and delete files inside each clone's external (`Delta/Autoexecute`, `Android/data`) and internal directories.
- **Multi-Theme Appearance Picker (`Settings → Appearance`):** Switch between **Light**, **Dark**, and **Pure Black (OLED)** with 5 frosted palettes (**Fishy Slate**, **Midnight Indigo**, **Catppuccin**, **Emerald Frost**, **Crimson**) shown as live mini-phone previews.
- **Interval Discord Live Reports & 3D Banner:** Redesigned Discord webhook reports with a custom glossy 3D **NEXUS CLONE · live report** banner, configurable report interval (`5m / 10m / 15m / 30m / 60m`), ASCII CPU/RAM telemetry bars, per-client `🟢`/`⚫` status & RAM list, and an attached composite screenshot of active Live sessions.
- **Expanded & Custom Live Display Presets:** Added `Ultra Low 270p`, `Eco 360p`, `Balanced 480p`, `Smooth 540p`, `Crisp 720p`, and **Custom** (`Width × Height`, `DPI`, `FPS`).

## [v1.0.7] - 2026-12-26

### Bug Fixes
- **Automatic Portrait ↔ Landscape Touch & Preview Alignment:** `LiveDisplayManager` now reads the VirtualDisplay's live logical dimensions (`display.getRealSize()`) on every frame, automatically cropping internal letterbox bars when Roblox enters landscape mode and mapping touches + Auto Clicker directly into Android's exact `(logicalW × logicalH)` coordinate space.
- **No manual Rotate needed:** Both Roblox's portrait homepage and landscape in-game screens now have 1:1 pixel-accurate touch automatically without restarting or escaping to display 0.

## [v1.0.6] - 2026-12-26

### Bug Fixes
- **Native `InputManager` Touch Daemon (`TouchInjectorMain`):** Replaced shell `input tap/swipe` with a persistent privileged `app_process` daemon that injects `MotionEvent` (`ACTION_DOWN` / `ACTION_MOVE` / `ACTION_UP`) with `InputEvent.setDisplayId(displayId)` directly into Android's `InputManager`—fixing unresponsive in-game taps and Auto Clicker on Android 10 (Redfinger) through Android 16 with <5ms latency.
- **Fixed Built-in Keyboard hidden behind bottom dock:** The floating navigation bar now hides automatically while Full View is open so the virtual keyboard bar and paste/send controls are fully visible.
- **Pixel-accurate touch & crosshair mapping:** Touch coordinates and Auto Clicker crosshair now map directly against the live frame `Bitmap`'s actual dimensions in both portrait and landscape orientations.

## [v1.0.5] - 2026-12-26

### New Features
- **Auto-Join Game on Launch:** Automatically join a **Private Server link**, **Place ID**, or **Game URL** whenever you launch any clone (`Live`, `Open`, `Start All`, or `Restart`), with configurable post-launch delay and a **Join Running Now** button (plus a 1-tap rocket icon inside Full View).

### Bug Fixes
- **Fixed in-game touch input in Live Preview:** Unified tap and swipe gesture handling, mapped touches against the exact fitted image bounds (removing letterbox offset), and added Android 10 `input -d <id> touchscreen tap/swipe` fallback for Redfinger and custom ROMs.
- **Fixed Rotate cutting the screen in half:** Rotating a live session now recreates the `ImageReader` at the swapped `(height × width)` dimensions and binds the new surface to the `VirtualDisplay`.
- **Fixed Restart jumping to foreground Roblox / black preview:** `Restart` now clears the old task, waits for the new `VirtualDisplay` surface to register, and binds the clone directly onto the new virtual display via `am start --display <id>`.

## [v1.0.4] - 2026-12-26

### Highlights
- **Persistent Release Signing Key:** All GitHub Releases are now signed with a single permanent certificate instead of ephemeral runner debug keys—future updates will install cleanly over existing installations without ever needing to uninstall or lose cloned app data.
- **Professional Release Pipeline:** Releases now ship signed Release APKs with structured changelogs, architecture selection guidance, and SHA-256 checksums.

### Bug Fixes
- Fixed **"App not installed"** errors caused by mismatched signing keys across GitHub Actions builds.
- Fixed **Check Updates** downloading `arm64-v8a` on `universal` installations—now detects the exact installed APK variant (`universal`, `arm64-v8a`, `armeabi-v7a`).
- Fixed extra Google/system apps appearing in the Cloned Apps grid by switching to strict per-user `getInstalledPackagesAsUser` listing and removing automatic GMS installation on clone.

> **One-time upgrade note:** Because `v1.0.0`–`v1.0.3` were signed with temporary runner keys, please uninstall the older build **once** before installing `v1.0.4`. Every update from `v1.0.4` onward will upgrade seamlessly in-place.

## [v1.0.3] - 2026-12-26
- Variant-aware GitHub update checker (`universal` / `arm64-v8a` / `armeabi-v7a`).
- Strict per-slot clone filtering in `CloneEngineManager`.

## [v1.0.2] - 2026-12-26
- Removed automatic GMS installation on clone.
- Polished rounded `Live` / `Open` buttons on clone cards.

## [v1.0.1] - 2026-12-26
- Fixed VirtualDisplay black screen preview (`ActivityStack` `setLaunchDisplayId` forwarding + `allowEmbedded` proxy stubs).
- Redesigned UI with Frosted Slate-Glass aesthetic.
- Added Google Play Services notification suppression & optional GMS bridge toggle.
- Added multi-account Roblox Cookie Sessions (Verify, slot picker, `CookieManager` auto-injection).
- Added built-in per-session crosshair Auto Clicker with configurable intervals.

## [v1.0.0] - 2026-12-26
- Initial open-source keyless release of NexusClone.
