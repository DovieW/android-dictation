# Dovie’s Android Mods

Use [Android Mods Development](.agents/skills/android-mods-development/SKILL.md) for native changes in this checkout. The [skill sources](.agents/skills/SOURCES.md) identify the pinned Android guidance available here.

- Ship one app. Keep the application ID, released signing identity, existing shortcut components, and saved preference keys stable for upgrades.
- Keep each mod’s policy, Android effects, and settings together. Compose them at the home, navigation, or service entry point that owns the feature. Use the existing preferences, permission screen, and backup paths.
- Keep disabled mods idle. Scope callbacks to the useful lifetime, release transient effects on disable, and avoid UI tree reads or binder calls on unrelated hot paths. Check permissions when invoking protected actions and present a recovery path in settings.
- Use the smallest meaningful packaged test for each change. Review startup, repeated use, disabled behavior, and teardown when a mod changes ongoing observation. Measure release builds when comparing APK size or runtime performance.
- Keep Tasker exports, device diagnostics, signing materials, credentials, and personal settings in private local storage. Derive product behavior and synthetic fixtures from what the user authorized.
