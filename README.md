# Better Status Bars

Status bars for hitpoints, prayer, run energy and special attack that you can put anywhere,
in 50 themes. The prayer bar can show how long your prayer will last, and hovering food or a
potion shows what it would do before you use it.

![Hitpoints, prayer, run energy and special attack bars in nine of the themes](docs/bars.png)

The pictures here are drawn by the plugin itself, outside the game. In game each bar also has its
icon beside the number.

## Positioning the bars

Hitpoints and prayer are on from the start; turn on **Show** in the **Run energy** and **Special attack**
sections for the other two. The bars start stacked together on the screen. To put them where you want:

1. Hold **Alt**. Every bar that is turned on shows up, even one that is hidden right now.
2. Still holding **Alt**, drag a bar with the left mouse button to its new place.
3. Let go. RuneLite remembers the position.

| To | Do this |
| --- | --- |
| Move a bar | Hold **Alt** and drag it |
| Resize a bar | Hold **Alt** and drag one of its edges |
| Put a bar back where it started | Hold **Alt** and right-click it |
| Set an exact size | Type a **Length** and **Thickness** in the bar's settings |
| Turn a bar upright, or change where it fills from | Change **Orientation** in the bar's settings |

Alt is RuneLite's own key for moving overlays. If you changed **Drag hotkey** in RuneLite's
settings, use that key instead. Very thin bars cannot be resized by dragging, so type their size in
the settings.

![Three layouts: upright bars around your character, bars under each other, thin bars without numbers](docs/layouts.png)

## Themes

Open the Better Status Bars side panel to see every theme and click one to use it, for all bars or
for a single one. Fill, frame, shape, font and colours can each be changed on top of a theme.
**Copy setup** and **Paste setup** share your settings as a line of text.

<details>
<summary>See all 50 themes</summary>

![Themes, part 1](docs/themes-1.png)
![Themes, part 2](docs/themes-2.png)
![Themes, part 3](docs/themes-3.png)

</details>

## Prayer time left

Off by default: turn on **Show time left** in the **Prayer** section.

The time counts your active prayers, the prayer bonus of your gear and how far you are into
the current prayer point. The game does not show that last part, so the time starts as an
estimate, marked with `~`, and is accurate to about a second once the next point drains. Prayer lost to
monsters or other players cannot be predicted.

## Food and potion preview

![The bars before and while hovering a shark and a prayer potion](docs/preview.png)

Hover an item in your inventory. The bars mark what you would gain or
lose, and the prayer time, if you show it, what it would become. Food that
heals a second time later shows that part separately. The bars hide while the bank is open; turn
off **Hide while banking** to use the preview there too.

## Also

- Show the bars only in combat, and pick how long they stay afterwards.
- Show a bar always, or only when it is not full, in use or low.
- A warning glow when a bar, or the prayer time, runs low (off by default).
- Colours for poison, venom, disease and stamina.
- Progress to the next hitpoint or special attack regeneration.
- Your own active prayers above your character (off by default). Only you see them.
