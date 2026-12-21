# Vinyl Music Player

This custom Android version is based on [Vinyl Music Player](https://github.com/VinylMusicPlayer/VinylMusicPlayer). It opens on Playlists and includes persistent playback controls, custom playlist art, timed lyrics, an editable queue, crossfade and local listening statistics.

## Run this version

Open the folder containing **settings.gradle** in Android Studio. Use JDK 17, Android SDK 34 and the **fdroidDebug** build variant. On Windows, run **gradlew.bat :app:assembleFdroidDebug** to build an APK. Signing keys and device-specific configuration stay outside the repository.

Open **☰ → Statistics** for song, artist and album rankings. Week means the last seven days. Month and year roll back one calendar month or year from now. The date filter uses each play’s start time. Starts count as plays, including skipped tracks. Listening time adds the time heard for each track, so overlapping tracks count separately during crossfade. Tap a song for its history.

## FLAC converter

[FLAC to MP3](tools/flac_to_mp3.py) requires Python 3.10 or later with Tk, Mutagen (`py -3 -m pip install mutagen`), and an FFmpeg build with libmp3lame on PATH. Windows users can double-click **FLAC to MP3.cmd** in the tools folder. Choose files or a folder. The default V0 preset uses high-quality variable bitrate. V2 usually makes smaller files. MP3 is lossy, so keep the original FLAC files.

## Original project information

The distribution links below refer to the upstream app.

[![License: GPL v3](https://img.shields.io/badge/License-GPL%20v3-blue.svg)](https://github.com/VinylMusicPlayer/VinylMusicPlayer/blob/master/LICENSE.txt)

[![GithubActions CI](https://github.com/VinylMusicPlayer/VinylMusicPlayer/actions/workflows/ci.yml/badge.svg)](https://github.com/VinylMusicPlayer/VinylMusicPlayer/actions/workflows/ci.yml)

[![Get it on Github](https://img.shields.io/badge/Download_from_Github-pre--release-brightgreen?logo=github&logoColor=lightgrey)](https://github.com/VinylMusicPlayer/VinylMusicPlayer/releases/tag/pre-release)
[![Get it on F-Droid](https://img.shields.io/f-droid/v/com.poupa.vinylmusicplayer?color=brightgreen&logo=f-droid&logoColor=lightgrey)](https://f-droid.org/packages/com.poupa.vinylmusicplayer/)
[![Get it on Google Play](https://img.shields.io/endpoint?color=brightgreen&logo=google-play&logoColor=lightgrey&url=https%3A%2F%2Fplay.cuzi.workers.dev%2Fplay%3Fi%3Dcom.poupa.vinylmusicplayer%26l%3DGoogle%2520Play%2520Store%26m%3D%24version)](https://play.google.com/store/apps/details?id=com.poupa.vinylmusicplayer)
<!--
Above: Dynamic badge based on https://shields.io/endpoint (the badge service) and https://play.cuzi.workers.dev/ (play 
store scraper)
See https://github.com/badges/shields/issues/358#issuecomment-806235967
-->

**A material designed local music player for Android.**

**Forked from [Phonograph](https://github.com/kabouzeid/Phonograph); makes all Pro features free, as they used to be.**

Additional features:
* Android Auto support
* ReplayGain
* SD Card write access
* [...and more!](https://github.com/VinylMusicPlayer/VinylMusicPlayer/blob/master/CHANGELOG.md)

![Screenshots](./art/art.png?raw=true)

Icon made by [Nikita Golubev](https://www.flaticon.com/authors/nikita-golubev) from www.flaticon.com

Album image by [Virginia State Parks](https://www.flickr.com/photos/vastateparksstaff/38645226714/) (CC BY 2.0)

