---
name: ui-ux-pro-max
description: Enforce a high-craft UI/UX design system across mobile and web interfaces using strict visual hierarchy, custom 24px outline icons (no emojis), 60-30-10 semantic color tokens, an 8-point spacing grid, a 4-style two-weight type scale, and Liquid Glass floating chrome with WCAG AA contrast. Use when auditing, designing, or polishing app screens and design systems.
---

# UI/UX Pro Max Design System

Apply these six steps in order whenever auditing, redesigning, or building a screen. Do not skip a step or leave ad-hoc visual values behind.

## 1. Visual Hierarchy
1. Audit every element on the screen and rank it by value to the user's primary task.
2. Give the highest-value content (e.g., live canvas, radar, primary data visualization, or main workflow) the largest area and highest contrast.
3. Keep **one clear headline** and **one primary CTA** per screen.
4. Move secondary details, settings, history, and reference tables into **progressive disclosure** (expandable bottom sheet, drawer, or secondary tab).
5. Delete any ornament, duplicate label, or status badge that does not directly support the user's main task.

## 2. Icons, Not Emojis
- Replace **all** emojis with a single outline icon family.
- Grid: `24 × 24` px/dp coordinate grid.
- Stroke: `1.5` px/dp uniform stroke width with **rounded caps** and **rounded joins**.
- Alignment: optically aligned to the adjacent text baseline; icons **inherit the text color** (`tint = LocalContentColor` / `currentColor`).
- Touch targets: minimum `44 × 44` dp/px interactive target area (prefer `48 × 48` dp on Android when space permits).

## 3. Color Usage (60-30-10 Semantic Tokens)
Define semantic tokens only—never hardcode raw hex values inside components:
- `surface` (60%): calm neutral canvas (no decorative gradients).
- `surfaceElevated` / `glassFill` (30%): neutral elevated layer, containers, and borders (`border`, `textPrimary`, `textSecondary`).
- `accent` (10%): **one** brand accent reserved strictly for:
  - The primary CTA
  - Active/selected states
  - Key live data callouts
- Mute every competing secondary label and hairline border.
- Verify contrast: minimum **WCAG AA 4.5:1** for all body/caption text and buttons (aim for 7:1+ on primary text and solid CTAs).

## 4. 8-Point Spacing Grid
- Use only spacing tokens: `8`, `16`, `24`, `32`, `48` (dp/px).
- Pick **one** consistent screen edge margin (typically `16` dp on mobile, `24`–`32` dp on tablet/web).
- Apply the **proximity principle**: tighter spacing (`8`) inside related groups, wider spacing (`16`–`24`) between groups, major spacing (`32`–`48`) between sections.
- Audit and eliminate every off-grid padding, gap, or margin (`5`, `6`, `10`, `12`, `14`, `18`, `20`, `22`).

## 5. Type Scale (4 Styles, 1 Typeface, 2 Weights)
Consolidate every text layer onto exactly four semantic styles:
- **Title**: e.g., `28` sp, line-height `34` sp (`1.21`), Weight 2 (Medium / 500)
- **Headline**: e.g., `18` sp, line-height `24` sp (`1.33`), Weight 2 (Medium / 500)
- **Body**: e.g., `14` sp, line-height `20` sp (`1.43`), Weight 1 (Regular / 400)
- **Caption**: e.g., `12` sp, line-height `16` sp (`1.33`), Weight 1 (Regular / 400)

Rules:
- One typeface family across the app (use tabular numerals `tnum` for live telemetry).
- Two weights only (e.g., Regular 400 and Medium 500).
- Line height between `1.2` and `1.5`.
- Build hierarchy with **size and color before weight**.
- Map every single text element to one of the four styles.

## 6. Liquid Glass (Floating Layer Only)
Apply Liquid Glass **strictly to floating chrome**: navigation bars, search bars, mode/filter pills, bottom sheets, and secondary floating controls. Never apply it to main content backgrounds.

Properties:
- Light translucent neutral background tint with subtle blur where platform-supported.
- **Edge refraction**: delicate hairline border gradient (brighter top/leading rim, softer bottom/trailing rim).
- **Specular highlight**: subtle top inner sheen (`0.5`–`1` dp).
- **Concentric corner radii**: `innerRadius = outerRadius - padding` (e.g., `24` outer container with `8` padding → `16` inner control).
- **No drop shadows**: `elevation = 0`, `box-shadow: none`.
- **Solid primary CTA**: keep the main call-to-action button filled with the solid `accent` token and high-contrast foreground text (≥ 4.5:1 WCAG AA).

## Final Verification Checklist
- [ ] One clear headline and one solid primary CTA
- [ ] Zero emojis in UI; all icons 24×24 outline, 1.5 stroke, rounded caps, ≥44px touch targets
- [ ] 60-30-10 semantic tokens, single accent, no decorative gradients
- [ ] All spacing strictly on 8 / 16 / 24 / 32 / 48 grid with uniform screen margin
- [ ] All text mapped to Title / Headline / Body / Caption (1 font, 2 weights, 1.2–1.5 line height)
- [ ] Liquid Glass on floating layer only, concentric radii, no drop shadows, WCAG AA ≥4.5:1
