# AOTurbo Design & Brand Guidelines

How AOTurbo looks, reads and behaves, and how to add something that fits in. Read it before you change a screen, a word or the logo.

Everything here exists in the code. The theme is in `app/src/main/java/com/aoturbo/app/ui/theme/`, the shared parts are in `ui/components/`, the words are in `app/src/main/res/values/strings.xml`. Where this page and the code disagree, that is a bug in one of them, so please open an issue.

**Contents:** [Principles](#principles) · [Logo](#logo) · [Color](#color) · [Type](#type) · [Spacing and shape](#spacing-and-shape) · [Icons](#icons) · [Buttons](#buttons) · [Components](#components) · [Words](#words) · [Layouts](#layouts) · [Motion](#motion) · [Accessibility](#accessibility) · [Setup and Android's settings](#setup-and-androids-settings) · [Notifications](#notifications) · [Add a screen](#add-a-screen) · [Settled decisions](#settled-decisions) · [Licenses](#licenses)

---

## Principles

1. **One thing to do.** Each screen has one line that says what matters now, one sentence that explains it, and one main button.
2. **Say what it is.** Someone who has never heard of ART or ADB must understand every line. Technical words are allowed under "Technical details" and nowhere else.
3. **Never promise more than Android said.** Show what Android reported. If it said nothing, say that.
4. **Nothing changes without a press.** AOTurbo may connect and check by itself. Optimizing, putting to sleep and clearing always start with a button.
5. **Same place, same look, same word.** A status has one name, one mark and one color on every screen.

---

## Logo

The letter A with an app tile in its center. The files are in [`docs/brand/`](brand/).

| File | Use it for |
| :--- | :--- |
| `aoturbo-on-light.svg`, `aoturbo-on-dark.svg` | The logo with the name: README, website, slides |
| `icon-master.svg` | The icon alone, at any size |
| `letter-one-color.svg` | One-color print, a stamp, a watermark |
| `store-icon-512.png` | An app store listing. Stores round the corners themselves |

- **Name:** write AOTurbo, with a capital A, O and T. Not "Aoturbo", "AO Turbo" or "AOT".
- **Colors:** teal `#0B4A54`, white `#FFFFFF` and the orange tile `#FF7A1F`. For one color use `letter-one-color.svg`, and don't recolor the others.
- **Space:** keep a quarter of the icon's width free on every side.
- **Size:** at least 16 px for the icon and 96 px wide for the logo with the name.
- **Don't** stretch, tilt, outline or shade it, put it on a busy picture, change the letter, or place text inside it.

In the app the launcher icon is `ic_launcher_foreground` with a one-color version for tinted icons (Android 13 and later). `ic_notification` is the small white one for the status bar. `wordmark` and `logo_tile` are used on Home.

**A fork needs its own name and icon.** The code is Apache 2.0, and section 6 of that license does not cover the name and the logo. Saying "based on AOTurbo" is fine.

---

## Color

Colors are named by what they mean (`ui/theme/Color.kt`). Read them with `AOTurboTheme.colors`. Never write a hex value in a screen, and never use a color because it looks nice there.

| Name | Light | Dark | Meaning |
| :--- | :--- | :--- | :--- |
| `sky` | `#C3EDE7` | `#0E4650` | The top of every screen, which fades into `ground` |
| `ground` | `#EDF4F3` | `#081214` | Behind the cards |
| `card` | `#FFFFFF` | `#142528` | Cards and sheets |
| `cardStrong` | `#DBE8E6` | `#21373B` | Tracks and quiet buttons on a card |
| `ink` | `#0B1F24` | `#E8F1F1` | Titles and main text |
| `inkSoft` | `#465A5F` | `#A5B9BC` | The sentence under a title |
| `line` | `#D9E5E4` | `#24393D` | Thin lines between rows |
| `control` | `#6E8286` | `#7C9397` | Edges of switches, check boxes and fields |
| `brand` | `#0B5C68` | `#7FD3DA` | Teal: the main button where nothing is waiting |
| `tint` | `#C5ECE7` | `#17505A` | Behind icons and the selected tab |
| `action` | `#FF7A1F` | `#FF8A3A` | **Orange: what to do next** |
| `actionSoft` | `#FFE6D3` | `#3E2413` | The small button in a list row |
| `optimized` | `#0B7A78` | `#5FD0C5` | The check for Optimized |
| `partial` | `#4C8B90` | `#4F9296` | The dash for Partially optimized |
| `heat` | `#C22D2A` | `#FF8E85` | Heat, and things that failed |

- **Orange always means "do this next".** There is at most one orange button on a screen. Orange is never decoration.
- **Red is only for heat and failure.** Not for "unoptimized", which is normal after an update.
- **A color never says something alone.** There is always a word or a mark beside it.
- **The phone's wallpaper colors are not used,** because teal and orange carry a meaning here.
- **Contrast:** text needs 4.5:1, marks and edges need 3:1, in light and dark. `ThemeTest` checks this. If you add a color or put two colors together in a new way, add the pair to that test.

---

## Type

The app uses one font, Google Sans Flex, with half-round letter ends. Styles are named by their job (`ui/theme/Type.kt`). Read them with `AOTurboTheme.type`.

| Style | Size | Job |
| :--- | :--- | :--- |
| `display` | 30 (27 on small phones) | The one line under the picture on Home, titles in setup |
| `title` | 30 | The title of a tab |
| `pageTitle` | 24 | The title of a page or a sheet |
| `number` | 29 | A large number on a card |
| `heading` | 18 | The title of a card |
| `rowTitle` | 17 | The name of an app |
| `body`, `bodyStrong` | 16 | Sentences, titles of rows |
| `button`, `buttonLarge` | 16, 18 | Buttons |
| `label` | 15 | Chips, tabs, small headings |
| `small` | 14 | Notes. **Nothing is smaller than this** |

- Don't set a size, weight or line height in a screen. If no style fits, the text probably has the wrong job.
- Reading text grows with the phone's text size up to 200%. Titles grow less, so that the main button stays on the screen.
- Numbers stand in the same font as words. Units come after a space: `42.3 GB`. Degrees don't: `36.5°C`.
- The font holds Latin letters. Android fills in Arabic, Urdu, Cyrillic, Chinese and all other scripts with its own fonts.
- To rebuild the font file, run `scripts/build-font.sh`.

---

## Spacing and shape

Distances come from `Space`, sizes from `Sizes`, corners from `Shapes` (`ui/theme/Dimens.kt`).

| Token | Value | Use |
| :--- | :--- | :--- |
| `Space.xxs` to `Space.xxl` | 4, 8, 12, 16, 20, 24, 32 | All gaps and paddings |
| `Sizes.touch` | 48 | The smallest thing that can be pressed |
| `Sizes.mainButton`, `Sizes.button` | 60, 56 | Main button, other buttons |
| `Sizes.appIcon` | 44 | An app icon in a list |
| `Sizes.textMaxWidth` | 560 | The longest line of text |
| `Shapes.card` | 26 | Cards |
| `Shapes.listRow(index, count)` | 26 outside, 9 inside | Rows of one list |
| `Shapes.pill` | round | Buttons and chips |

Use `AOTurboTheme.window.gutter` for the space at the sides of a screen, because it is wider on tablets. Cards have no shadow and no outline. The ground behind them is enough.

---

## Icons

Icons are vector drawables named `ic_<what it means>`, for example `ic_clean_up`. To draw a new one:

- 24 x 24 grid, 2 wide lines, round ends and round corners, no fill, about 3 free at each side.
- Black in the file. The code gives it its color.
- One idea per icon, readable at 20 dp.

Show it with `LineIcon` when words beside it say the same, with `IconAction` when it can be pressed alone (this one asks for a label), and with `IconTile` at the start of a card or a row.

App icons always go through `AppIcon`, which cuts them all to one rounded square, puts old icons on white and shows the first letter when there is none.

---

## Buttons

Choose by what the button does (`ButtonKind`), not by how it should look.

| Kind | When |
| :--- | :--- |
| `ACTION` | The next step: optimize, start setup, open the settings page. Orange, **at most one on a screen** |
| `BRAND` | The main button when nothing is waiting |
| `QUIET` | A second choice, on a card or a sheet |
| `CARD` | The same, on the pale sky |
| `TEXT` | The way out: skip, later, cancel |
| `ROW_ACTION` | The small orange button in a list row |

- The words on a button say what happens: "Optimize 12 apps", not "OK" or "Continue".
- The main button is last on the screen, within reach of a thumb. The way out stands under it.
- While it works, pass `isBusy = true` and change the words: "Clearing files". Don't hide the button.
- If many buttons say the same ("Optimize" in each row), pass `spokenText` with the name of the app.

---

## Components

Look here before you build something new.

| You need | Use |
| :--- | :--- |
| A tab | `MainScaffold` with `TabHeader`, or `HomeTopBar` on Home |
| A page with a back button | `Page`, or `LazyPage` for long lists |
| A question or a detail over the screen | `AppSheet` with `SheetHeader` |
| A setup step | `SetupPage` with `NumberedSteps` |
| A white card | `AppCard` |
| Rows on one card | `RowGroup` with `SwitchRow`, `ChoiceRow`, `LinkRow` or `FactRow` |
| The status of an app | `StatusText`, `StatusMark`, `AppIconWithStatus` |
| How full something is | `Meter` |
| How something went | `Notice` |
| An empty list | `EmptyState`: why it is empty, and what fills it |
| Facts for the curious | `TechnicalDetails`, folded away |
| A short message after a tap | `UiMessages` |

**A sheet or a page?** A sheet belongs to the screen under it: one app, one question, one short choice. Everything longer is a page.

**Ask first only when it matters.** AOTurbo asks before it turns off the protection of banking apps and before it disconnects. It doesn't ask before things that can be undone. It offers the undo instead.

---

## Words

The app speaks to someone who is not a programmer and may not have English as a first language.

**One word for each status, everywhere.** They are defined once, in `AppStatus.label`.

| Status | Means | Mark |
| :--- | :--- | :--- |
| **Unoptimized** | Installed or updated, and not compiled yet. Opens slower. | Orange dot |
| **Partially optimized** | Android compiled only the parts that are used most. | Dash |
| **Optimized** | The whole app is compiled. | Check |
| **Protected** | A banking or security app, or one the person protected. AOTurbo leaves it alone. | Lock |
| **Managed by Android** | A part of Android. | none |

| Write | Not |
| :--- | :--- |
| Optimize, Optimized | Boost, Turbo, Ready, Compile |
| Unoptimized | Needs boost, Slow, Bad |
| Connect, Disconnect | Offline, Session, Endpoint |
| Clean up, Clear temporary files | Maintenance, Trim caches |
| Put to sleep, Asleep | Standby bucket, Restrict |
| Your phone refused the change | SecurityException, Error 255 |

- **Short sentences, one idea each.** Say "you" and "your phone". Use contractions, like people do.
- **Sentence case** everywhere: "Clean up", not "Clean Up". No full stop on titles and buttons.
- **Start with what happened, then what to do.** "The connection dropped. Wireless debugging turned off, or Wi‑Fi changed."
- **No blame, no alarm.** No "failed" when something can be tried again, no exclamation marks, no "please", no "oops".
- **No promises that can't be kept.** No "2x faster", no "cleans your RAM".
- **Use Android's own names in quotes,** exactly as the phone shows them: Tap "Pair device with pairing code".
- **Say what stays the same** when someone could worry: "Logins and files are untouched."
- **Marks:** curly quotes and apostrophes (“ ” ’), the hyphen that doesn't break in Wi‑Fi (U+2011), no long dashes.

**In code:** every word goes into `strings.xml`. Use `<plurals>` for anything with a number, and `%1$s` placeholders in place of joined pieces, because other languages put words in another order. `ActivityLog` lines stay in English, because maintainers read them in bug reports.

---

## Layouts

`AOTurboTheme.window` measures the window the app really has, so split screen and folding phones work too. Ask it, not the device.

| Window | What changes |
| :--- | :--- |
| `isNarrow`: 350 wide or less | Smaller titles and picture |
| `isShort`: under 480 high | A phone held sideways: picture left, words and buttons right |
| `hasRail`: 600 wide or more, or short | The tabs stand at the side |
| `isWide`: 840 wide or more | Two columns, like the app list with the open app beside it |
| `hasLargeText`, `hasHugeText` | From 130% and 170%: rows stack and pictures shrink |

- The main button stays on the screen without scrolling, except with the largest text on a small phone.
- Lists have to work with 3 apps and with 500. Never draw one shape per app.
- Use `start` and `end`, never left and right. Right-to-left languages mirror the layout.
- Content goes under the system bars, so keep it out of them with `WindowInsets.safeDrawing`.

---

## Motion

Durations and curves are in `Motion` (`ui/theme/Motion.kt`).

- Motion shows a change: a tab opens, a ring fills, a check appears. It is never the only sign of it.
- Only two things move for longer: the slow circle of icons during a run, and the search while connecting.
- If the person turned animations off, `LocalMotionEnabled` is false. Then everything changes at once. Every animation you add has to ask it.

---

## Accessibility

- Everything that can be pressed is at least 48 x 48.
- An icon that can be pressed has a label that says what happens: "Clear search", not "X icon".
- A picture that repeats the words beside it is marked with `Modifier.decorative()`, so TalkBack skips it.
- Text that changes by itself, like progress, uses `Modifier.announceChanges()`. Use it once per screen.
- A row is read as one thing: name, status, then its button.
- Titles are headings, so people can jump between them. `TabHeader`, `Page`, `SheetHeader` and `SectionTitle` do this for you.
- Try your change with TalkBack, with text at 200%, and with animations off.

---

## Setup and Android's settings

Setup starts from zero, for someone who has never heard of Developer options. Each step says why, lists two or three things to do, and has one button that opens the right page in Android's settings.

- **Names differ between phones.** `PhoneMaker` and `PhoneGuide` hold the path for each maker. If your phone shows other words, that is a small and very welcome pull request. Please say the maker and the Android version, and nothing else about your phone.
- **Highlighting a row is a hint, not a promise.** AOTurbo asks Android to mark the row. Many makers ignore that, so the steps have to work without it.
- **Coming back is automatic where the phone allows it.** The notification is always the second way.
- **Every step can be skipped.**
- **Pictures of Android's screens are drawn plainly** (`SystemPictures.kt`, `SystemPictureColors`), so that nobody takes them for AOTurbo's own.

Setup shows codes and ports, so screenshots are blocked until AOTurbo is connected. Keep it that way. See [THREAT-MODEL.md](../THREAT-MODEL.md), I11.

---

## Notifications

AOTurbo sends three kinds: the setup steps, the pairing code, and the progress of a run.

- The title says what to do or how far it is. The text has one sentence.
- A run and the setup steps make no sound. Only the question for the code may, because Android is waiting for the answer.
- Each is gone when it has done its job.
- None of them is for news, tips or reminders.
- The pairing notification has safety rules of its own (I3 in the threat model). Don't change it without reading them.

---

## Add a screen

1. **Name its one job** in a sentence. If it needs two, it is two screens.
2. **Write the words first:** title, one sentence, main button. Put them into `strings.xml`.
3. **Make a folder** in `ui/` for it, or use the one it belongs to. The screen gets its state and a small class of actions:

   ```kotlin
   @Immutable
   class ExampleActions(val onBack: () -> Unit = {}, val onStart: () -> Unit = {})

   @Composable
   fun ExampleScreen(state: ExampleUiState, actions: ExampleActions) {
       Page(
           title = stringResource(R.string.example_title),
           onBack = actions.onBack,
           bottomBar = {
               BottomActionBar {
                   AppButton(
                       text = stringResource(R.string.example_start),
                       onClick = actions.onStart,
                       modifier = Modifier.fillMaxWidth(),
                       kind = ButtonKind.ACTION
                   )
               }
           }
       ) {
           LeadText(stringResource(R.string.example_lead))
       }
   }
   ```

4. **Put decisions elsewhere.** What may happen to an app is decided in `AppRules`. Where to go next is decided in `NavState` or `SetupFlow`. All three are plain Kotlin with tests.
5. **Connect it in `AOTurboRoot.kt`,** the only composable that knows the view models.
6. **Add previews** in `app/src/debug/java/com/aoturbo/app/ui/preview/Previews.kt` with `@ScreenPreviews`. That draws it on a phone, in dark, on a small phone with 200% text, sideways and on a tablet. Use only the made-up apps in `SampleData`.
7. **Check it** against this list:

- [ ] One main button, and at most one orange one
- [ ] Status words and marks come from `AppStatus`
- [ ] No hex colors, no sizes in `sp`, no text outside `strings.xml`
- [ ] Fine with 3 apps and with 500, with long names, and when Android reports nothing
- [ ] Fine at 320 dp wide with 200% text, sideways, in dark, and right to left
- [ ] TalkBack reads it in a sensible order
- [ ] What happens when the connection drops while it is open
- [ ] Screenshots in the pull request show made-up apps, not your own list

---

## Settled decisions

These were tried or discussed. Please don't bring them back without a new reason.

- **No box, bar or dot for each app** on Home. With 100 apps it says nothing. Home shows numbers.
- **No large ring or speed gauge** on Home. The apps around the logo take that place.
- **No scores, streaks or "your phone is slow" warnings.**
- **No wallpaper colors** (see [Color](#color)).
- **"Boost" is gone,** because it didn't say what happens. The word is "optimize".

---

## Licenses

| What | License | Where |
| :--- | :--- | :--- |
| Google Sans Flex, in the app | SIL Open Font License 1.1 | `app/src/main/assets/licenses/google-sans-flex-OFL.txt` |
| Archivo, in the logo (as outlines) | SIL Open Font License 1.1 | `docs/brand/archivo-OFL.txt` |
| Icons, pictures and code | Apache 2.0 | [LICENSE](../LICENSE) |

A new font, icon or picture needs a license that allows it to be shipped with Apache 2.0 code. Add its license file, and a line here.
