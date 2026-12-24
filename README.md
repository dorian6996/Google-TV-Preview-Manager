<p align="center"><img src="manager/res/drawable-nodpi/icon.png" width="96" height="96" alt="Google TV Preview Manager"></p>
<h1 align="center">Google TV Preview Manager</h1>
<p align="center">Build your own rows of films and shows on the Google TV home screen.</p>
<p align="center"><strong>English</strong> · <a href="README.ru.md">Русский</a></p>
<p align="center"><a href="https://github.com/dorian6996/Google-TV-Preview-Manager/releases/latest">Download APK</a> · <a href="https://github.com/dorian6996/Google-TV-Preview-Manager/issues/new">Report a bug</a></p>

## Your home screen

Put **Continue watching** above **Your apps**, give new films and TV shows separate rows, or bring several services together in a single **New releases** row. Selecting a card opens the link provided by the original app. The Google TV launcher, remote shortcuts and TV settings stay in place.

The manager finds preview feeds published by apps on your TV. It can show a personal watchlist if the app shares it with Android TV. Sections available only inside an app will not appear in the list.

## Create a row

1. Install the APK on your TV. Open the manager and allow access to TV listings so it can find feeds.
2. Select **Add row**, choose an app and preview its feeds. Pick one or combine several. Combined rows alternate cards from each feed.
3. Choose a name, set a card limit and select a position in the home screen preview.
4. Allow the manager to install apps when prompted. Confirm installation of the row module and return to the home screen.

If a feed is missing, open the source app, sign in if necessary and refresh the list. Settings also lets you show empty feeds.

## How placement works

Each row is a small Android module built on your TV. It has no launcher icon. The manager picks a package name that sorts between the rows next to the position you selected. On launchers that sort by package name, this can put a row above **Your apps**.

The preview is an estimate. The launcher decides which rows appear and in what order. The manager cannot move another app’s own rows. Moving or renaming a custom row may require confirming a replacement module and removing the old one.

## Refresh and backup

- Rows refresh when you open the manager or select **Refresh**. Scheduled refresh is off by default. Choose an interval from 30 minutes to 30 days with ← and →.
- Save the row layout, feeds, names, card limits and preferences to a file in **Settings**. The backup does not include installed modules or signing keys.
- **Settings → About** shows the version and release commit. The manager checks GitHub daily and on request. Android asks before installing an update. Install updates over the existing app to keep its data and module signing key.

## Build from source

With JDK 17, Android SDK Platform 35 and Build Tools 36.0.0 installed, set `JAVA_HOME` and `ANDROID_SDK_ROOT`. Run `UNSIGNED=1 ./build.sh` and then `./check.sh`. The unsigned APK requires signing before installation.
