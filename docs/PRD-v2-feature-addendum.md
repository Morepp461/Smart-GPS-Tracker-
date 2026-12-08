# Smart GPS Tracker — PRD v2 Feature Addendum

Status: Approved product direction; implementation pending engineering validation
Base PRD: `Smart_GPS_Tracker_PRD.md`
Repository: `Morepp461/Smart-GPS-Tracker-`

This addendum extends the existing PRD. It does not remove or weaken existing requirements: offline-first tracking, local-only journey storage, no account, no ads, background location tracking, journey history, and existing export formats remain in force.

## 1. Audio notification: TTS must duck music, never pause it

### Product behavior
- During a TTS announcement, request transient audio focus with ducking behavior.
- Lower the volume of compatible music/media playback while TTS is speaking.
- Do not issue media pause, stop, or transport-control commands.
- When TTS completes, abandons, errors, or is cancelled, abandon audio focus and allow media volume to return according to the media player's own audio-focus handling.
- Do not change the device's persistent media-volume setting.
- Do not speak over active phone calls; retain existing call detection.
- Keep the existing one-minute announcement cadence and overlap protection.
- If audio focus is denied, do not force-stop or pause music. Follow the configured fallback (skip that announcement or retry at the next scheduled interval); default: skip.
- If the output route changes (speaker, wired headset, Bluetooth), continue using Android audio focus and the TTS engine's supported routing. Do not promise identical behavior across all media apps/devices.

### Android implementation contract
- Centralize audio-focus ownership in the speech module.
- Use `AudioManager` + `AudioFocusRequest` with `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` (API 26+) and appropriate legacy compatibility below API 26.
- Configure TTS audio attributes for speech/assistance/navigation semantics, with content type speech and a usage appropriate for spoken navigation guidance.
- Request focus immediately before speaking; abandon focus on every terminal path, including `UtteranceProgressListener.onDone`, `onError`, cancellation, service shutdown, and TTS initialization failure.
- Never call media-session pause APIs, send media key events, or change `STREAM_MUSIC` volume directly.
- Keep TTS calls serialized; cancel/replace stale utterances rather than allowing a queue backlog.
- Add instrumentation/manual test coverage against multiple media players and Bluetooth routes. Audio ducking is best-effort: a media app or OEM may not honor Android ducking requests.

### Settings
- TTS enable/disable.
- Announcement language and spoken fields (retain existing).
- Duck music while speaking: enabled by default.
- Test announcement.
- Explain that ducking depends on the media app/device and that TTS may be unavailable in mute/DND or without a working voice.

## 2. Mountain Mode

Add a dedicated activity mode, separate from generic Walking, with a hiking-specific live dashboard and journey summary.

### Live metrics
- Current altitude, maximum altitude, minimum altitude.
- Cumulative elevation gain and loss.
- Vertical speed (ascent/descent rate), only when sufficient valid samples exist.
- Distance, total duration, moving time, stopped time, current/average speed.
- GPS quality and coordinate readout.
- Compass heading when a reliable heading source is available.
- Ambient temperature and its source/freshness (see Temperature section).
- Optional GPX route progress and off-route distance when following an imported route.

### Elevation processing
- Preserve raw altitude and vertical accuracy from each location sample.
- Derive a filtered altitude series separately; never overwrite raw source samples.
- Reject or down-weight samples with poor vertical accuracy; smooth noise and use a configurable minimum elevation-change threshold before accumulating gain/loss.
- Avoid double-counting oscillation around a stationary altitude.
- Mark altitude unavailable when the device/provider does not supply usable values.
- Store the method/version and source metadata used for derived elevation statistics so results can be recalculated consistently.

### Compass
- Use available Android rotation-vector / magnetometer sensors with calibration-quality checks.
- Show unavailable state if sensors are absent or readings are unreliable.
- Compass is informational; it must not be presented as a guaranteed navigation instrument.

## 3. Hiking temperature

Temperature is a first-class Mountain Mode metric, but the app must distinguish ambient temperature from device/battery temperature.

### Sources and priority
1. Ambient-temperature sensor on the connected wearable, only if the vendor exposes a documented ambient reading.
2. Ambient-temperature sensor on the phone, only if hardware exists and the reading is verified as ambient.
3. Online weather provider for the current location, with attribution, observation/forecast timestamp, and approximate-location disclaimer.
4. Otherwise show “Unavailable”.

### Rules
- Never label battery/device thermal readings as outdoor ambient temperature.
- Never fabricate or extrapolate a live reading from altitude alone.
- Clearly label the source (wearable sensor / phone sensor / weather estimate), value, unit, and last-updated time.
- For weather-derived values, distinguish observed temperature from forecast/model estimate. Show stale status after a configurable freshness window; do not silently display stale data as live.
- Cache the latest weather response locally for offline viewing, with its timestamp. No internet means no new weather lookup; tracking remains fully operational.
- Use Celsius by default and respect the app's unit preference if Fahrenheit is later supported.
- Temperature is informational and not a substitute for local mountain weather reports or safety decisions.

### Data model
Add nullable temperature fields to journey samples or a dedicated environmental sample table:
- journeyId
- timestamp
- temperatureCelsius
- source enum: PHONE_AMBIENT_SENSOR, WEARABLE_AMBIENT_SENSOR, WEATHER_OBSERVATION, WEATHER_FORECAST
- sourceDevice/provider identifier (non-sensitive)
- accuracy/quality where supplied
- observedAt / fetchedAt
- stale flag or derivable freshness state

Do not force temperature to exist for every GPS point. Store samples at a sensible interval and when source/value changes materially.

## 4. GPX Manager — import and route following

Add a local GPX library alongside existing GPX export.

### Import
- Use Android Storage Access Framework / `ACTION_OPEN_DOCUMENT`; do not request broad storage access.
- Support GPX 1.0 and 1.1 XML.
- Parse waypoints (`wpt`), routes (`rte` / `rtept`), tracks (`trk` / `trkseg` / `trkpt`), elevation (`ele`), timestamps (`time`), names and descriptions when present.
- Support multiple tracks and segments; preserve segment boundaries and source metadata.
- Validate XML safely: disable external entities/DTD, enforce reasonable file-size/point-count limits, handle malformed or incomplete files with actionable errors.
- Preserve the original imported file locally and store normalized route points separately.
- Do not upload GPX files or coordinates to a server.

### Route library and preview
- List, rename, inspect, and delete imported routes.
- Preview route on the existing map provider abstraction.
- Show route distance, point count, available elevation profile, and waypoint count.
- Clearly identify missing elevation/timestamp data rather than inventing it.

### Following a route
- Allow selecting an imported route before or during a compatible journey.
- Show planned route and actual GPS track as distinct map layers.
- Calculate progress and distance to route using a robust nearest-segment approach, not nearest-point only.
- Configure off-route threshold and confirmation/hysteresis to avoid false alarms from GPS drift.
- Off-route alerts must be optional, rate-limited, and available visually and through TTS.
- Route following must not alter the GPS recording path or stop tracking when route matching fails.
- Keep route-following functional offline after GPX import; online map tiles are optional.

## 5. Wearable Connect

Introduce a modular wearable integration layer. Phone tracking remains authoritative in the first release; wearable connectivity must never be required for a journey to continue.

### Wear OS
- Provide a companion app for supported Wear OS devices.
- Use the Wear OS Data Layer APIs for phone-watch communication where supported.
- Show live journey metrics and connection/sync status.
- Allow pause/resume/stop controls with explicit confirmation for stop.
- Receive supported sensor measurements (for example heart rate) only with user permission and clear source/timestamp metadata.
- Queue/reconcile updates safely after temporary disconnection; prevent duplicate journey events.

### Health Connect
- Integrate only data types supported by the installed Health Connect version and source device.
- Request granular runtime permissions and provide a clear explanation.
- Read/write exercise sessions, heart rate, and exercise routes only where supported and explicitly authorized.
- Do not assume Health Connect is a live sensor transport or that all watch vendors publish all data types.
- Do not create duplicate sessions when both the app and another provider write activity records.

### Other smartwatch vendors
- Add vendor adapters only where an official, supported SDK/API or documented integration exists.
- Do not assume generic Bluetooth pairing grants access to proprietary health sensors.
- Expose a compatibility matrix (brand, model/OS, integration method, supported metrics, limitations).
- If unsupported, provide a truthful unsupported-device state rather than a fake connected state.


### 5.1 All-brand compatibility strategy (approved scope)

Product requirement: target broad compatibility across smartwatch brands and models, without claiming that every model exposes every capability. Compatibility is capability-based, not brand-name-based.

#### Integration layers, in priority order
1. **Generic Bluetooth LE / GATT**
   - Discover and connect to user-selected BLE devices.
   - Inspect advertised services and characteristics; enable only recognized, documented standard profiles.
   - Support standard Heart Rate Service (0x180D) and Battery Service (0x180F) where exposed and permitted.
   - Support Health Thermometer Service (0x1809) only when a device exposes a genuine temperature measurement characteristic with documented semantics; do not assume this means outdoor ambient temperature on a watch.
   - Support additional standard profiles only after their UUIDs, characteristic formats, permissions, and semantics are verified against Bluetooth SIG specifications.
   - Pairing alone does not imply sensor access. Many watches expose proprietary GATT protocols or restrict sensor streaming to their companion app.

2. **Android Health Connect**
   - Use Health Connect as the cross-vendor historical/record exchange layer where a watch's companion app writes data into Health Connect.
   - Read supported records only with granular user permission; preserve source application/device metadata and measurement timestamps.
   - Treat Health Connect as asynchronous/history exchange, not a guaranteed low-latency live sensor stream.
   - Support the available exercise, heart-rate, distance, elevation-gain, skin-temperature and other records only when the platform version and provider actually expose them.
   - Skin temperature is not equivalent to ambient air temperature. Never relabel it as outdoor temperature.

3. **Platform-native companion**
   - Wear OS: dedicated companion app using Wear OS Data Layer APIs for supported Wear OS devices paired with Android.
   - Other watch operating systems: use their official mobile SDK/API only where publicly documented and access is granted. Maintain adapters behind a common interface.
   - Do not promise direct integration for a vendor that requires a closed partner program, commercial license, cloud account, or unavailable SDK. Record it as a constrained integration and do not silently introduce cloud upload.

4. **File-based interoperability fallback**
   - Allow users to import supported activity files such as GPX and, after a separate validated implementation, FIT/TCX where useful.
   - File import is not live smartwatch connectivity; label it clearly as activity import.
   - Preserve original files and source metadata locally.

#### Unified adapter contract
Each adapter must expose capabilities rather than a hard-coded list of marketing features:
- discovery / connection state
- device identity (non-sensitive display name, manufacturer/model if available)
- supported metric types
- live vs historical availability
- measurement timestamp, receipt timestamp, unit, source, and quality/freshness
- permissions/consent state
- disconnect, retry, and last-sync state
- limitations and integration method

Normalize data into a common internal model while retaining original source values and metadata. Do not synthesize missing readings.

#### Capability labels in UI
- **Live:** streaming from a currently connected device.
- **Synced:** imported from Health Connect or vendor API; not necessarily current.
- **File import:** loaded from a user-selected activity file.
- **Unavailable:** unsupported, permission denied, disconnected, or not exposed by the device.

The compatibility screen must show exact capabilities for the connected model, not a generic green "connected" indicator.

#### Privacy and cloud constraints
- Default behavior remains local-only.
- Do not add vendor cloud integrations that upload journey or health data unless the user separately approves a clearly documented product/privacy change.
- If an official vendor integration inherently requires a cloud service, keep it disabled by default and document the data flow, account requirement, retention, and limitations before implementation.
- No scraping, reverse engineering, undocumented proprietary BLE commands, or bypassing vendor app restrictions.

#### Compatibility acceptance criteria
- A standards-based BLE heart-rate sensor can be discovered and used where it exposes the standard service.
- A BLE device without recognized sensor services can connect only as an identified device, not be shown as a sensor source.
- Health Connect records from different supported companion apps can be read under granular permission, with source and timestamps preserved.
- Wear OS communication works through its documented Data Layer path.
- Unsupported/proprietary devices show an accurate limitation and do not fabricate live readings.
- The app's phone GPS journey continues if any wearable adapter disconnects.
- Automated tests cover adapter capability negotiation, stale readings, duplicate records, permissions, and reconnect behavior.

### Resilience and privacy
- Phone GPS session remains active if the watch disconnects, powers off, or runs out of battery.
- Show last sync time and stale sensor status.
- Keep wearable data local by default. Any Health Connect write/read is user-authorized and governed by Android's permission model.
- Provide disconnect/revoke controls and delete imported wearable samples when the associated journey is deleted, subject to platform data-source rules.

## 6. Database and migration requirements

- Add schema migrations; never destructively recreate the existing Room database.
- Add imported route, route-point, environmental sample, and wearable sample entities as needed.
- Use stable IDs and foreign keys to journeys/routes.
- Preserve original GPX bytes or a local document reference with clear handling for revoked document permissions; copy into app-private storage when durable access is required and user has selected import.
- Keep raw sensor/location data distinct from filtered/derived metrics.
- Add indexes for journey ID and timestamp.
- Include migration tests from every currently supported schema version.

## 7. Navigation and UX

- Add Mountain as a selectable journey mode.
- Add GPX Manager as a route-library entry point and import action.
- Add Wearable Connect and compatibility/status screen in Settings.
- Mountain dashboard should prioritize map, altitude, elevation gain/loss, temperature/source, distance, elapsed time, compass, and GPS status.
- All new screens must support Indonesian and English, Light/Dark/System themes, and existing design tokens.
- Accessibility: scalable text, content descriptions, sufficient contrast, and controls usable outdoors.

## 8. Acceptance criteria

### Audio ducking
- With music playing, a TTS announcement causes compatible playback to lower volume, not pause.
- Playback returns to its prior behavior after TTS; app does not modify persistent media volume.
- No media pause/stop command or media key event is sent by the app.
- Audio focus is released on success, failure, cancellation, and service shutdown.
- Call handling, notification cadence, and no-overlap behavior continue to work.

### Mountain and temperature
- Mountain Mode can record a complete journey with no internet.
- Elevation gain/loss are stable against stationary GPS noise and raw samples remain preserved.
- Temperature shows the correct source and timestamp; unsupported hardware/offline weather displays Unavailable or cached/stale state.
- Battery temperature is never displayed as ambient temperature.
- Compass gracefully degrades when sensors are absent/unreliable.

### GPX
- Valid GPX 1.0 and 1.1 files import, preview, persist, and can be followed offline.
- Multiple segments and waypoint data are preserved.
- Malformed/oversized files fail safely with a useful message.
- Off-route detection is configurable, hysteresis-protected, and does not stop tracking.

### Wearables
- A supported Wear OS watch can display live stats and send supported controls.
- Sensor data includes source and timestamp and is permission-gated.
- Disconnecting the watch does not interrupt phone tracking.
- Unsupported watches are identified accurately.
- No data is uploaded by the app without an explicit, documented user-authorized integration.

## 9. Delivery gates

Do not mark the app production-ready until:
- Existing baseline tests pass.
- New unit tests cover GPX parsing, route matching, elevation filtering, temperature source/freshness, and audio-focus lifecycle.
- Android instrumentation/manual tests cover background tracking, audio ducking with multiple media apps, Bluetooth routing, Wear OS disconnect/reconnect, and permission revocation.
- Room migration tests pass from all supported versions.
- Debug and release APKs build successfully.
- A release candidate is installed and smoke-tested on a physical Android device, including the target OEM battery-management behavior.
- Known device/API limitations are documented.

