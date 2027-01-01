# Notification Feed

Shows a live feed of RuneLite notifications inside the game window. Gone are the days where you miss a notification and wonder what it was!

Any notification that RuneLite sends shows up in the feed, including ones from core plugins (Idle Notifier, Timers, etc.), and hub plugins. This includes notifications that were fired but not shown (e.g. foreground-disabled notifications).

![alt text](image.png)

This plugin is similar to another active plugin, [Notification Panel](https://runelite.net/plugin-hub/show/notification-panel), which works very well. I created this plugin to cater to my preferred "feed" style using the "{time} {message}" format to more closely match the RuneScape UX.

## Usage

- Move the feed by holding <kbd>Alt</kbd> and dragging it. While <kbd>Alt</kbd> is held, the feed stays visible even when it has no notifications.
- Resize the feed's width by holding <kbd>Alt</kbd> and dragging the edges of the box.
- Clear the feed with <kbd>Shift</kbd> + right-click → *Clear*.
- Customize or hide a notification with <kbd>Shift</kbd> + right-click on it → *Customize*. This opens the side panel with a new customization for its text, which flashes briefly and stays outlined in orange until you click it or leave the panel. If there already is a customization with exactly that text, it is highlighted instead. See [Customizations](#customizations).
- Open the Notification Feed side panel (bell icon) to see the last 50 entries, including ones that have already left the feed. It uses the same appearance and duplicate settings as the feed, but always puts the time on its own line above the message. Right-click an entry → *Customize* to change how it looks or hide it. See [Customizations](#customizations).
- When *Wrap long text* is off, hover over a notification cut off with "..." to see its full text.

## Customizations

The bottom half of the side panel lists customizations, which hide or recolor the notifications matching a filter. Click **+** to add an empty one, or right-click a recent notification (<kbd>Shift</kbd> + right-click in the feed) → *Customize* to start from its text.

| Field | Description |
| --- | --- |
| Toggle | Turns the customization on or off |
| Glob / Regex | *Glob*: `*` matches anything, `?` matches one character, and the filter must match the whole notification (e.g. `*is now idle*`). *Regex*: a Java regular expression that can match anywhere in the notification (e.g. `hitpoints\|prayer`) |
| Filter | Notification text to match, case-insensitive. A blank filter matches nothing. Long text wraps onto more lines. Press <kbd>Enter</kbd> or click elsewhere to apply it |
| Hide | Don't show matching notifications |
| Text / Background | Colors for matching notifications. Right-click to go back to the feed's normal color |

If several customizations match a notification, only the topmost one is used. New ones are added at the top. Drag a card by the dots in its top-left corner to reorder it. A card is outlined in red if one above it has the same filter, because it would never be used. Highlights and ignored notifications from earlier versions are converted to customizations automatically.

## Settings

**Feed**

| Setting | Description |
| --- | --- |
| Max notifications | How many notifications are shown at once |
| Expire time | Hide notifications older than this many minutes (0 = keep until pushed out or cleared). The side panel still shows them |
| Fade out | Fade notifications out during their last second |
| Newest on top | Put new notifications at the top instead of the bottom |
| Collapse duplicates | Merge repeats of the same notification into one entry with a count |
| Duplicate time limit | Minutes after which a repeat starts a new entry instead of collapsing (0 = no limit) |
| Show when empty | Keep a placeholder visible when there are no notifications |

**Appearance**

| Setting | Description |
| --- | --- |
| Style | Separate boxes per notification, or one panel |
| Timestamp | None, 24-hour, 12-hour (with or without seconds), relative ("2m ago"), or custom |
| Custom timestamp | Format used by the Custom timestamp option, e.g. `HH:mm:ss` or `HH:mm ({relative})`. See below |
| Time on separate line | Show the time on its own line above the message, with any duplicate count at the right end of that line. The side panel always does this |
| Align messages | Pad timestamps to the width of the longest one so messages line up. Has no effect when the time is on a separate line |
| Wrap long text | Wrap long notifications, or cut them off with "..." |
| Font | Notification font |
| Timestamp font | Timestamp font, also used for duplicate counts when the time is on a separate line. Starts out the same as the notification font |
| Text / Timestamp / Background color | Colors |

### Custom timestamp format

The custom format uses Java's [date/time pattern letters](https://docs.oracle.com/en/java/javase/11/docs/api/java.base/java/time/format/DateTimeFormatter.html#patterns). Letters are case-sensitive: `mm` is minutes, `MM` is the month.

| Pattern | Meaning | Example |
| --- | --- | --- |
| `HH` / `H` | Hour, 00-23 / 0-23 | `13` |
| `hh` / `h` | Hour, 01-12 / 1-12 | `1` |
| `mm` | Minute | `05` |
| `ss` | Second | `09` |
| `a` | AM/PM | `PM` |
| `dd` / `MM` / `yyyy` | Day / month / year | `16` / `11` / `2026` |
| `EEE` | Weekday | `Mon` |
| `{relative}` | Time since the notification | `2m ago` |
| `'text'` | Literal text | `'at'` → `at` |

For example, `h:mm a ({relative})` shows `[1:05 PM (2m ago)]`. If the pattern is invalid the feed shows `[invalid format]`; leave it blank to hide timestamps.
