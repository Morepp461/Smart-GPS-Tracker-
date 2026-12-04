# Smart GPS Tracker — Physical Device QA

This checklist is required before calling the first release production-ready. Automated CI cannot validate real GNSS behavior, Android OEM background limits, voice output, widget refresh, or the installed APK on a physical phone.

## Build under test

- Application ID: `id.morepp.smartgpstracker`
- Build type: Debug (not a production-signed release)
- CI run: https://github.com/Morepp461/Smart-GPS-Tracker-/actions/runs/47265904968
- APK artifact: `smart-gps-tracker-debug`

## Safety before testing

- Do not operate or look at the phone while driving, riding a motorcycle, or cycling.
- For motorized transport tests, the phone must be handled by a passenger, not the driver.
- Walking tests should use a safe route away from traffic and hazards.
- Do not rely on this app for emergency navigation or personal safety until the app has been fully validated.

## A. Install and first launch

- [ ] Install the APK and confirm it launches without crashing.
- [ ] Confirm the app name and version are correct.
- [ ] Grant precise location permission when prompted.
- [ ] Grant notification permission and verify the ongoing tracking notification can appear.
- [ ] Turn GPS/location services on.
- [ ] Open Settings and confirm Indonesian/English and Light/Dark/System options work.

## B. Basic journey and timer

- [ ] Start a Walking journey while stationary in a safe place.
- [ ] Confirm GPS changes from Acquiring to Good/Weak/Unavailable appropriately.
- [ ] Walk a short, safe, known route without interacting with the phone while moving.
- [ ] Confirm distance and current speed update plausibly.
- [ ] Pause manually, wait, and confirm the paused duration increases while distance does not.
- [ ] Resume and confirm route recording continues without a straight-line jump across the pause.
- [ ] Stop and save; confirm the journey appears in History.
- [ ] Repeat one short journey with Auto Pause/Auto Resume enabled; remain still long enough for auto-pause, then resume walking and verify it resumes only after consistent movement.

## C. Background and notification

- [ ] Start a new journey, then switch to another app.
- [ ] Lock the screen for several minutes.
- [ ] Confirm the ongoing notification remains visible and updates on its configured interval.
- [ ] Verify each approved interval: 1, 5, 10, 30, and 60 minutes. Changing the interval during an active journey must refresh the existing notification immediately, then follow the newly selected cadence.
- [ ] Confirm Pause/Resume, Stop, and Open actions work from the notification.
- [ ] Confirm timer and GPS recording continue after unlocking.
- [ ] Repeat with Battery Saver enabled and record any OEM warning or interruption.

## D. TTS

- [ ] Enable TTS and run Test Voice in Indonesian.
- [ ] Run Test Voice in English.
- [ ] During a journey, verify a minute update is spoken when voice and audio conditions permit, regardless of the selected visual-notification interval.
- [ ] Disable TTS and confirm visual notifications still update.
- [ ] Verify TTS does not overlap itself and is suppressed during an active phone call or blocked audio state.

## E. Mode changes and GPS quality

- [ ] Switch modes within one journey and confirm the journey remains a single history record with separate segments.
- [ ] Confirm Walking, Running, Bicycle, Motorcycle, Car, Bus, Train, and Other/Custom can all be selected.
- [ ] Do not operate the phone while controlling any vehicle. Vehicle-mode tests must be performed by a passenger or by selecting modes while safely stationary.
- [ ] Compare the recorded route against the map after returning to a safe place.
- [ ] Note any GPS drift, large jumps, missing segments, or implausible speed values.

## F. Recovery

- [ ] Start a journey and allow at least one valid GPS sample to be stored.
- [ ] Reboot the phone only after the journey is safely stopped or when deliberately testing interruption recovery.
- [ ] Reopen the app and confirm an interrupted session is presented with Recover, Finish, and Discard actions.
- [ ] Recover and confirm previous samples remain, while no distance is added for the period the app/device was unavailable.
- [ ] Test app process termination separately; note that Android Force Stop prevents automatic restart until the user opens the app again.

## G. History, statistics, and export

- [ ] Confirm the journey detail page shows route, time categories, speed, elevation, and estimated calories.
- [ ] Rename the journey and edit notes.
- [ ] Compare two completed journeys.
- [ ] Export GPX and open it in a compatible route viewer.
- [ ] Export CSV and open it in a spreadsheet app.
- [ ] Export PDF and confirm pages, route preview, statistics, and notes are readable.
- [ ] Share Image and verify the image is complete and legible.
- [ ] Verify unavailable values are shown as Unavailable rather than fabricated zeros.

## H. Widgets and data privacy

- [ ] Add both small and large widgets.
- [ ] Start a journey and confirm widget status, timer, distance, and speed reflect the active session.
- [ ] Pause/stop and confirm the widget state changes.
- [ ] Delete one test journey and confirm its route samples/segments are deleted with it.
- [ ] Use Delete All Data only with disposable test data and confirm history and widget snapshots clear.
- [ ] Verify the app works for GPS recording without internet; map tiles may be unavailable.
- [ ] Confirm no login is requested and no journey upload/sync feature exists.

## Results to record

For each failed check, record:
- Android version and device model.
- App version/build.
- Exact steps taken.
- Expected result.
- Actual result.
- Screenshot or screen recording where safe and relevant.
- Whether the issue reproduces after restarting the app.

Do not mark a section complete based only on the UI appearing. The corresponding action must be exercised on the physical device.
