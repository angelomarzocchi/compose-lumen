# Changelog

## Unreleased

No API changes: menus compiled against 1.5.0 pick this up as they are.

- `LightMenu` lights one selector that travels, instead of lighting each item and letting the one before
  fade: a finger that ran down the menu left two or three items lit behind it. The capsule goes from item
  to item on a spring, keeps its speed when sent on, is drawn out a little while it runs, and leans
  towards the next item as the finger nears it.
- On a `LightMenuDivider` the selector stays on the nearer item, and lifting there does it: it used to go
  out for the width of the hairline.
- With a `material`, `LightMenu`'s `IslandLights.tabs` hold one plate, the selector where it is this
  frame, instead of one for each item. A material that draws every plate as lit as `tabLit` says, as
  `GlassIsland` does, needs no change.

## 1.5.0

Nothing breaks: bars look and move as they did, and code compiled against 1.4.0 keeps linking (the old
`LightTabs` signature is still there, hidden).

- New `LightTabs(marksMoveThemselves = true)`, for marks with a motion of their own when picked (an
  animated `LightTab.icon` slot: a sun whose rays light up, a disc that runs round its square). The
  plate landing then leaves them be — no knock, no pop laid over theirs — so each mark can move its own
  way instead of all of them the same. They are still pressed in under the finger and a little larger
  while lit; words alone are still nudged.

## 1.4.0

Nothing breaks: the menu feels as it did, and code compiled against 1.3.0 keeps linking (the old
`LightMenu` signature is still there, hidden).

- `LightMenu` stretches with compose-glass's stretch instead of its own copy of it: the same sums, the
  same springs, the same 6dp at an edge and 16dp at most, now kept in one place for both libraries.
- New `LightMenu(stretch = …)`, a compose-glass `GlassStretch`, `LightMenuDefaults.stretch` by default:
  `GlassStretchAxes.Both` leans the menu sideways as well, the items carried both ways as if hung from
  the far corner; `GlassStretch.Elastic` and the rest work as on any glass; `null` keeps it still. The
  wobble back is felt on the axis pulled the most.
- Depends on compose-glass 2.2.0 (`com.github.angelomarzocchi:compose-glass`, from the JitPack
  repository lumen already comes from). Nothing is drawn in glass unless a `material` asks for it.
- Building from source: with compose-glass checked out next to it, lumen builds against it
  (`-Plumen.glassFromJitPack=true` to use the published one).

## 1.3.0

- `IslandMaterial.drawMarks` and `isolatesContent`: a material draws what the island holds itself, and
  may lay something over the marks — colour them in the lights where it has no `contentEffect` to do it
  with, as compose-glass does below Android 13. Both have defaults: a material that does not need them
  is unchanged. `FloatingNavBar`, `LightTabs`, `LightActions` and `LightMenu` call them.

## 1.2.1

- `LightMenu` is held by the finger instead of kicked: it leans towards where the finger is on it (up
  above the middle, down below it, 6dp at the edge, on to 16dp past it) and stays so until the finger
  lifts, then wobbles back. The springs that sprang back on their own at each item are gone.

## 1.2.0

- `LightMenu`: a menu of actions, lit by the finger as `LightActions` is, laid out top to bottom with an
  optional header, dividers, a trailing word or a check. It is soft: each item the finger crosses pulls
  it a little that way on a spring, and pulled past an edge it stretches after the finger and wobbles
  back. In glass through `material`, the items as the material's `tabs`.
- `LightMenuHandOff` / `Modifier.lightMenuHandOff`: the finger that opened a menu with a long press goes
  on into it and chooses without lifting.

## 1.1.1

- JitPack builds the library again: use this version. 1.1.0 was tagged but never built, so it cannot be installed.

## 1.1.0

- `LightTabs`: `LightTab.caption`, a second, quieter line under a word-only tab's label, in the new `captionStyle`.

## 1.0.0

- `LightActions`: a row of actions in the bar's island, lit by the finger, with no selection: lifting on an
  action does it. Disabled actions are dimmed and do nothing. In glass through `material`, as the bar; the
  material's `selection` is empty.
- `LightTabs`: a tap on the selected tab reaches `onSelect` too, as on `FloatingNavBar` and `LightTabIcons`. An app
  that shows something else in the selected tab (a zoom the finger has moved away from, say) can take it back.

## 0.3.0

- `LightTabs(material = …)`: a row of tabs in glass, or any `IslandMaterial`, as `FloatingNavBar` already
  could. The material draws the island and the selected tab's plate, as a light inside it.
- `LightTabs(inScrollingPage = false)`: for a row that sits over something that does not scroll — a
  viewfinder — the press is felt the moment the finger lands instead of waiting to tell it from a scroll.

## 0.2.0

- `LightTabIcons`: a row of tabs as their marks alone, the folded bar's discs, for a pair of views whose
  labelled tabs have scrolled away. It draws no island of its own.
- `GlossCardSurface`: the card's body without the card, for a card that moves and tilts in ways of its
  own.

## 0.1.1

- `BounceHaptics` no longer crashes an app that does not declare `VIBRATE`: the library now declares the
  permission in its own manifest, and falls back to the view's haptic feedback if the permission is
  stripped anyway.

## 0.1.0

- First release: `FloatingNavBar`, `LightTabs`, `GlossCard`, `BounceHaptics`, `GyroTilt`, `IslandMaterial`.
