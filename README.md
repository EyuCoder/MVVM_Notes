# Jotty

A Markdown notes app for Android. Write by keyboard or by voice, and switch between **Edit** and **Preview**.

<a href="https://play.google.com/store/apps/details?id=com.codexo.notes" target="_blank">
<img src="https://play.google.com/intl/en_us/badges/images/generic/en-play-badge.png" alt="Get it on Google Play" height="100"/></a>

<p float="left">
  <img src="screenshots/notes.png" width="200" />
  <img src="screenshots/edit.png" width="200" />
  <img src="screenshots/preview.png" width="200" />
</p>
<img src="screenshots/split.png" width="610" />

## Features

- Edit, Preview, and Split side by side on wide screens
- Headings, lists, checklists, quotes, code, tables, links and images
- Checkboxes you can tick in the preview
- Formatting toolbar, undo and redo, and lists that continue when you press Enter
- Saves as you type
- Import and export `.md` files, and share notes
- Search, sorting, pinned favorites, note colors, grid or list, light and dark themes

## Build

Kotlin, Jetpack Compose, Room, Hilt and commonmark-java. Needs JDK 17 and Android SDK 36.1.

```bash
./gradlew :app:assembleDebug            # build
./gradlew :app:testDebugUnitTest        # unit tests
./gradlew :app:connectedDebugAndroidTest # device tests
```

Debug builds install as `com.codexo.notes.debug`, next to the Play version.

## Contributors are Welcome!❤️
if you'd like to help contribute to this project:
- fork this repo
- clone your forked repo to your local machine
- check the application and if you find bugs or would like to add some features, head over to issues tab and check if its already listed or not. then create a new issue there. 
- comment on issues you'd like to work on or send me a DM here [Eyuel](https://linkedin.com/in/eyuel-daniel)
- work on your assigned issue and push to a new branch then create a pull request


## 📝 License
This project is released under the Apache 2.0 license.
See [LICENSE](./LICENSE) for details.

```
   Copyright © 2021 Eyuel Daniel

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
```
