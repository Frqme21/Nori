# Project Plan: Nori Launcher

## 1. Vision & Design Philosophy
**App Name:** **Nori**
**Target Platform:** Android 15 – Android 17 (API 35–37)
**Goal:** Build an Android launcher that captures the obsession, fluidity, and deep customization of a `r/unixporn` desktop rice—without cosplaying as a desktop OS.
**Aesthetic:** Native Android 15/16/17 ergonomics elevated to a high-craft compositor level. Fluid 120Hz spring physics, real-time AGSL GPU shaders, edge-to-edge transparency, dynamic HCT color extraction, and tactile micro-interactions. It feels unmistakably like a modern Android phone, just infinitely cleaner, sharper, and smarter than stock.

---

## 2. Core Tech Stack (API 35–37 Native)
Targeting Android 15+ means zero legacy bloat and full access to modern graphics and predictive gesture APIs:
* **Language:** Kotlin
* **UI Framework:** Jetpack Compose (with `SharedTransitionLayout` and custom `Layout` / `graphicsLayer` pipelines)
* **Graphics & Shaders:** Native AGSL (`RuntimeShader`) & `RenderEffect` for real-time frosted glass, film grain, chromatic aberration, and GPU wallpaper transitions.
* **Gesture & System Integration:**
    * Native **Predictive Back** animations (`onBackInvokedDispatcher`) for closing drawers, folders, and the wallpaper belt.
    * Mandatory **Edge-to-Edge** rendering with dynamic status/navigation bar scrim contrast.
* **Color Engine:** Material Color Utilities (HCT Color Space) for real-time wallpaper palette extraction and dynamic UI token generation.
* **Media:** AndroidX Media3 / ExoPlayer (hardware-decoded looping video wallpapers).

---

## 3. Signature Features

### A. The "Tilted Belt" Wallpaper Switcher (Hero Feature)
*Inspired by iOS Lock Screen customization, `skwd-wall`, and vertical card decks.*
* **Trigger:** Long-press anywhere on empty home screen space.
* **The Animation:**
    * The active home screen smoothly zooms out to ~75% scale via spring physics.
    * The viewport tilts slightly to the right (`rotationZ` + 3D `cameraDistance` perspective skew `/`), revealing depth behind the home screen.
    * App icons and widgets morph into subtle frosted silhouettes or wireframe outlines so you can judge wallpaper legibility cleanly.
* **The Vertical Belt:**
    * Along the vertical axis, a physics-driven "belt" of saved presets slides in from off-screen.
    * Each card on the belt is skewed at the matching `/` angle, displaying a live wallpaper preview plus a floating pill showing its extracted HCT color dots.
* **Live Preview & Selection:**
    * Scrolling vertically flicks through presets with crisp Android 15+ `HapticFeedbackConstants.SEGMENT_FREQUENT_TICK` ticks on every snap.
    * As you scroll, Nori's accent colors, clock tint, and glass borders dynamically morph in real time to match whichever preset is centered.
    * Tapping or releasing on a card snaps it back to 0° tilt and 100% scale with a custom AGSL shader ripple.
* **Preset Profiles (Rices):** Each slot on the belt saves a complete **Wallpaper + Clock Typography + Blur Intensity + Icon Tint + Border Style** combo.

### B. Android-Native "Rice" Home Screen
* **Self-Hosted Wallpaper Layer:** Nori renders the wallpaper internally on its root canvas. This bypasses Android's system wallpaper blur limits, enabling true 120Hz real-time `RenderEffect` blurs behind widgets, folders, and the app drawer.
* **Adaptive Glass Containers:** Widgets and app groups sit inside customizable glass containers featuring:
    * Configurable corner radii (from sharp 4dp brutalist to 28dp super-ellipses).
    * Subtle 1px inner border gradients (`Brush.linearGradient`) that catch the light using colors pulled from the wallpaper.
    * Adjustable frosted glass blur + procedural AGSL noise grain.
* **Floating Status & Media Pill:** A compact, native-feeling pill showing live battery arc, network throughput, active media visualizer bars, and quick-toggle dots—designed like a refined Android 16/17 pill rather than a cramped desktop bar.

### C. Fluid App Drawer & Universal Search
* **Velocity-Linked Blur:** Swiping up progressively ramps up the AGSL background blur and dims the wallpaper, pulling up the app grid directly tied to your thumb's velocity.
* **Smart Icon Engine:**
    * Full support for standard third-party Android icon packs.
    * **Adaptive Duotone AGSL Shader:** Automatically re-skins mismatched icons into clean duotone glyphs using the active wallpaper's HCT color palette.
    * Per-app icon overrides and shape masking.
* **Instant Fuzzy Search + Quick Actions:** Typing immediately filters apps, contacts, system settings, and math/unit conversions with predictive back support.

### D. `.nori` Dotfiles Export & Sharing
* **`.nori` Bundle Export:** Package your active setup (wallpaper, blur values, border thickness, clock font, and HCT color overrides) into a single shareable `.nori` file or QR code so users can share setups like Linux dotfiles.

---

## 4. Development Roadmap

### Phase 1: Foundation & Self-Hosted Wallpaper Canvas
* Configure `CATEGORY_HOME` launcher manifest targeting SDK 35–37 with full edge-to-edge window insets.
* Build the internal root wallpaper renderer (high-res static images + Media3 looping videos).
* Implement real-time `RenderEffect` blur layers and AGSL noise grain shaders.

### Phase 2: The Tilted Vertical Belt Switcher
* Build the long-press zoom-out + `/` perspective tilt gesture state machine (`Animatable` + spring physics).
* Create the vertical skewed carousel with `graphicsLayer` skew, rotation, and depth scaling.
* Wire up segment haptic ticks on card snap and live HCT palette extraction while scrolling.

### Phase 3: Android "Rice" UI & Glass Containers
* Build customizable glass widget frames with dynamic gradient borders and adjustable blur/opacity.
* Create typography-driven clocks that auto-contrast against the wallpaper's luminance.
* Build the floating Android status/media pill.

### Phase 4: App Drawer, Icon Shaders & `.nori` Profiles
* Build the velocity-linked swipe-up app drawer with fuzzy search and Predictive Back support.
* Add third-party icon pack parsing + the automatic duotone AGSL icon shader.
* Implement JSON/Protobuf preset persistence (for the vertical belt slots) and `.nori` shareable export.
