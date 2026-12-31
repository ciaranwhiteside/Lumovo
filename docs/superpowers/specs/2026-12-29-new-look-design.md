# Lumovo: a fork of SmartTube with one new look

Agreed in conversation on 2026-12-29 and 2026-12-30. *(call)* marks what the builder decided.

## Intent

A bold, modern interface for December 2026 on top of SmartTube's engine. It replaces SmartTube's look
instead of sitting next to it, and keeps receiving SmartTube's fixes without manual work.

## What it looks like

- **Home:** tabs at the top, a large preview of the selected video, rows of cards below. The whole screen
  takes its colour from that video. Without an account it shows what's popular.
- **Player:** one row of the buttons people use most. "All controls" opens every other button in groups.
  Down opens a side panel with what's up next and the sections of the app, while the video keeps playing.
  Quality lists only resolutions, with SmartTube's full list behind "More options". Subtitles likewise lists
  the languages of the video and leaves the translations and the style to "More". Both close after a choice.
  Subtitles move above the controls, so that a paused line can be read. Closing an option returns to the button that opened it.
- **Chapters:** Up opens a strip with a picture of each chapter, at the current one. OK jumps there, Down goes to the
  controls. A video without chapters shows the controls (`ChapterStrip`). Down stays "Browse while this plays".
- **Skipped segments** offer Undo for a few seconds, and "ask first" is a Skip button instead of a dialog. Both wait while the
  controls are shown, never take the focus, and only OK and Back belong to them (`PlayerPrompt`, `PromptView`).
- **Up next:** in the last ten seconds a card shows the next video. OK plays it, Back cancels: the video ends and the list of
  next videos opens. It only appears if the playback mode really goes on (`UpNextController`).
- **Continue watching** is Home's second row, never the first. It comes from the positions on this device: at least a minute
  watched, not over 95%, six minutes or longer (SmartTube starts shorter ones from the beginning). Nothing from incognito or
  without a history. Hold OK to remove a video (`ContinueRow`).
- **Hidden words:** hold OK on a video and choose a word of its title, or type one in Settings, General. Only whole words count,
  and only in the feeds: search, channels, history and playlists stay complete. Members-only videos are recognised by YouTube's
  English label; those that YouTube sends without a video id were already left out by SmartTube (`FeedFilter`).
- **Moving things:** "Move this tab" when holding OK on a tab, "Arrange buttons" in All controls. Previous, Pause and Next stay
  where they are (`HomeNav`, `ButtonOrder`).
- **Live streams** show "LIVE" or how far behind the viewer is. Next returns to live, and Previous goes to
  the previous video instead of the start of the stream.
- **Opening a video:** its picture grows from where it was clicked, so Android's own fade is off. Then its title and a line
  that only moves forward (faster once YouTube has answered), until the first frame. After 8 s it says that it takes longer.
  The spinner is for pauses during a video, and when the controls are shown (`LoadingScreen`).
- **Loading a tab:** each tab has its own moving picture, a line about what is being loaded, and empty cards.
  They are exactly where the videos will be, so nothing jumps (`TabLoading`, `TabScene`). It appears as soon as
  a tab has the focus. The tab itself is only built once the user stops there, otherwise flicking through the tabs stutters. Tabs that SmartTube adds later and pinned channels get a picture with their icon.
  In Shorts the big picture is upright, while loading and afterwards. While more videos load, empty cards continue
  the list after the last video (`MoreCards`). Channel pages and the search start with them too.
- **The end of a list** says so and offers what to do next: "That's everything in Home" and "Refresh" (`EndNote`). Down goes
  from the last videos to the button, Up back to them. OK loads the list again and goes to its start; without a connection
  the videos stay and a message says why. The search offers "New search" instead, because the same one finds the same videos.
  It's in tabs, channel pages, playlists and the search, but not in the Channels tab and not at the end of a single row.
  It only appears if nothing more is coming: never while videos load, nor after an error.
- **A tab without videos** says in one sentence what belongs there or what went wrong, next to the picture of the tab,
  with "Sign in" or "Try again". The technical error is behind "Show details" (`TabError`). SmartTube still tries
  again by itself after 30 seconds.
- **Icons** are in lists that people scan and on buttons that do something (`TabLoading.getIcon`, `OptionHelp`,
  `ModernUi.styleButton`). The tabs at the top have none: fewer of them would fit.
- **The Channels tab** has no big picture: a list with whole names and next to it the videos of the chosen channel
  (`ChannelColumns` has the sizes, also for its loading screen). The heading names what has the focus, a channel or a video.
  The channel stays marked while its videos have the focus, and Back returns to it. A red dot means new videos.
  If one channel fails, only its videos are replaced by a message, and the list stays where it is.
- **Settings:** categories on the left, options in the middle, a picture and an explanation on the right.
  The picture shows what the category does: it moves once, for less than five seconds, and rests on the frame
  that explains the most (`SceneView`). Categories that SmartTube adds later get a picture with their icon.
  "Subtitles" previews the real subtitles on the last video. During playback the same options float over the video. Settings that need a restart do it by themselves when the user
  leaves them, unless a video is playing.
  The explanation follows the focused option. SmartTube's options have only a title, so the explanations and the icons of
  the hold-OK menu are found by it (`OptionHelp`). Technical names have plain English ones in the strings of `stlumovo`.
- **Search** never shows a blank screen: it says what can be typed or spoken, that nothing was found, or that the TV
  isn't connected (`SearchHint`).
- **Without a connection** every tab says so. SmartTube often has no error then, so the network of the TV is asked.
- **Counts in the player** are on their buttons, not in the line under the title. The speed list starts with eight common
  speeds and the current one (`SpeedOptions`); "More speeds" has the others.
- **Shorts:** Up and Down go to the previous and the next one (a setting of SmartTube, on by default here).
- **Remote:** Left from Search goes around to the account and the settings. Pausing with the Pause key shows
  the controls.
- **Cards** show the whole title of the selected video instead of a scrolling line. "Auto-scrolled title" in
  the settings brings the scrolling back.
- **The top of the home screen** always shows the whole title of the selected video. Long titles get smaller
  letters and more lines. The background takes the colours of the video together with its picture.
- **Browse while this plays** shows whole titles too: the rows grow with them. It keeps the colours of the playing
  video.
- **Channels** have a Subscribe button next to their name. It also works without an account, like SmartTube's
  own subscriptions. Their videos come from YouTube's feeds; a channel whose feed fails is read from its page.
- **Dates and views** use YouTube's short style everywhere ("1y ago", "12M views"), in English only.
- **Accounts:** the account button opens "Who's watching?", with a picture for each account. Accounts nobody
  uses can be hidden there. They stay signed in, and the start-up question and the settings skip them too.
  The account in use can't be hidden. A page id keeps an account hidden after signing in again.
- **Account needed:** the player offers to sign in instead of only saying so.
- **What is selected is larger:** cards by 10% (Leanback's own zoom), everything else with `ModernUi.zoom`: tabs, buttons, tiles, rows of lists. Cards show the whole title in up to
  four lines, five for Shorts; a longer one gets smaller text (`ComplexImageCardView`).
- **Pictures that don't fill 16:9:** square covers, upright videos and pictures with bars of one colour lie on a blurred copy of themselves (`WholePicture`), everywhere except Shorts.
  The same blur is behind a playing video that is narrower than the screen, also Shorts (`LoadingScreen`). Bars inside the video itself stay.
  Settings, Appearance has a switch for each, both on (`UI_TWEAK_NO_VIDEO_BLUR`, `UI_TWEAK_NO_THUMB_BLUR`).
- **First start:** the light ring of the logo rises over a lake. Sign in or skip. Like SmartTube, the app never advertises that it shows no ads. A video, channel or search link from another app skips this until the
  next normal launch, and leaving it with Back doesn't count as finishing.
- Every SmartTube setting and player button is kept, except the colour schemes and rounded corners, which
  don't apply to this look.

## How it stays in step with SmartTube

- SmartTube's own screens stay in the code, unused. Deleting them would clash with every change SmartTube
  makes to them. `MainUIData.isModernLook()` is always true.
- New code goes in files of its own: `ui/modern/`, `ui/setup/`, `modern_*` resources and the `stlumovo`
  flavor. Existing files only get small hooks.
- Whatever SmartTube adds has to appear by itself: unknown player buttons end up under "Tools", and
  settings are matched to their explanation by icon instead of position.
- `.github/scripts/sync.sh` merges SmartTube's newest numbered release *(call: not its unfinished work)*.
  `.github/workflows/fork.yml` runs it daily, tests, starts the app and opens a pull request. Merging that
  publishes it. If anything fails, an issue is opened instead.

## Constraints

- Android 7.1+ (API 25), Java, the vendored leanback library, no new dependencies.
- New texts are in English only.
- The landscapes were painted by a script for this app, so no picture belongs to anybody else.
