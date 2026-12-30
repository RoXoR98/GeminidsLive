---
name: github-app-repo
description: Generate a clean, consistent GitHub repository setup for mobile/Android apps including a punchy hook-based description, structured README with an honest pending-capture Screenshots table mapped to core screens, images/ placeholder folder, GitHub Actions APK build workflow, .gitignore, and MIT LICENSE. Use whenever preparing or pushing an app project to GitHub.
---

# GitHub App Repository Standard

Use this standard when creating, documenting, or updating a GitHub repository for a mobile/Android app.

## 1. Repository Description Pattern
Write a single sentence under 140 characters using this structure:
```text
<Value-first hook> — <capability 1>, <capability 2>, and <capability 3> for <Platform>.
```
Example:
> `Know exactly where to look tonight — live Geminid meteor shower radar, AR constellation sky compass, and peak-hour forecast for Android.`

## 2. Standard Repository Files
Ensure the repository root contains:
- `README.md` (following the structure below)
- `images/.gitkeep` (placeholder directory ready for real device captures)
- `.github/workflows/android-build.yml` (automated debug APK build & artifact upload)
- `.gitignore` (excludes `.gradle/`, `build/`, `app/build/`, `local.properties`, `.idea/`, `*.jks`, `*.keystore`)
- `LICENSE` (MIT unless specified otherwise)

## 3. README Structure
Keep sections clean, scannable, and honest:

1. **Title & one-line hook** matching the repository description.
2. **Screenshots** (always use honest placeholder copy until physical-device captures exist):
   ```markdown
   ## Screenshots

   No real device screenshots have been captured yet. Once tested on a physical Android phone, real captures will be placed in `images/`.

   | <Screen 1> | <Screen 2> | <Screen 3> | <Screen 4> |
   | :---: | :---: | :---: | :---: |
   | *Pending capture* | *Pending capture* | *Pending capture* | *Pending capture* |
   ```
   When real screenshots are added to `images/`, replace `*Pending capture*` with `![<Screen>](images/<file>.png)`.
3. **Features**: Concise bullet list grouped by user value.
4. **Design System** (if using `ui-ux-pro-max`, link `skills/ui-ux-pro-max/SKILL.md`).
5. **Build From Source**: Requirements and exact build command (`gradle assembleDebug`), plus APK output path.
6. **Repository Structure**: Clean ASCII tree showing source layout, `images/`, workflows, and bundled skills.
7. **License**: Link to `LICENSE`.

## 4. Publishing Checklist
- [ ] Repo description follows `<hook> — <3 features> for <Platform>.`
- [ ] `README.md` includes the `Screenshots` table with 3–5 primary screens
- [ ] `images/.gitkeep` is committed
- [ ] No secrets, keystores, `local.properties`, or build caches are committed
- [ ] CI workflow uploads the built APK as a workflow artifact
