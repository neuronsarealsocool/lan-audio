# Validation — 20 November 2026

## 0.2.2 optional boot startup — 29 November 2026

- Installed version code 4 / version 0.2.2 on the same Galaxy A12 running Android 12. ADB UI inspection confirms the enabled boot switch is off and app-open startup is still on. Opening the updated app produced `Ready · TCP / UDP 48100` without tapping Start.
- Nine Android unit tests pass, including four boot-policy checks for opt-in, Android version restrictions, duplicate boot delivery and legacy boot-count fallback. Lint and debug/test APK builds pass (zero lint errors; existing style/SDK/icon warnings and API-24-only attribute warnings remain).
- A custom on-device instrumentation check passes: default off, device-protected preferences, sender restriction, one service dispatch when enabled, no duplicate dispatch at unlock, and no dispatch when disabled. It temporarily replaces boot preferences and restores them afterwards. A recording context intercepts service dispatch so this check does not reboot the phone or start audio.
- Actual reboot / locked-boot execution and Android 6–11 / 13–14 have not been device-tested. Android 15+ boot playback startup is disabled to respect the platform restriction; policy tests cover that boundary. Samsung sleeping-app policy can still affect delivery.
- This release preserves the 0.2.1 audio engine and Windows sender. The cancelled buffering changes were kept outside the release.

## 0.2.1 automatic mobile startup — 23 November 2026

- Installed version code 3 / version 0.2.1 in place on the same Galaxy A12. A cold Activity launch, without tapping Start, produced a foreground PlaybackService and `READY port=48100`.
- Stopped the speaker in the visible app, verified the service ended, went Home and reopened the existing Activity. It started a new foreground service without tapping Start.
- Switched automatic start off, stopped the speaker and reopened the app. The service remained stopped. Automatic start was re-enabled after testing.
- The already-running Windows GUI worker connected to the automatically opened receiver and received/written counters increased. A separate CLI tone attempt while another sender held the TCP receiver timed out; that attempt is not counted as a successful audio test.
- Android receiver unit tests, lint and debug APK build passed. No Windows executable changes are required. Rotation preservation is handled by the saved Activity process identity; this release did not run an additional physical-rotation test. Android 13+ notification-denial behavior is implemented but not device-tested on the Android 12 test phone.

## 0.2.0 Windows GUI and launcher icon

- Built a self-contained Windows x64 GUI with PyInstaller 6.22.3 / Python 3.14.3. Used native Windows computer-use observations to inspect its actual layout and operate Test tone, Start, Stop, Hide and Quit. Relaunching restored the same window without a second GUI instance.
- The packaged GUI worker sent 1,000 valid tone blocks over five seconds to the A12. GUI Start opened the Realtek WASAPI loopback; playing a generated desktop WAV increased the phone's received/written counters. Stop ended the hidden worker, with no `--worker` processes left. The phone speaker was stopped afterward.
- Ten desktop tests pass, including a real localhost integration test of the windowless executable worker, malformed-settings recovery and command quoting for paths with spaces. Five Android tests and Android lint/build pass.
- Verified the desktop / Start menu shortcut targets and embedded icon, and the current-user sign-in Run command. Sign-in launch and automatic capture are separate settings. Real reboot/sign-in behavior has not been tested.
- Installed version code 2 / version 0.2.0 on the A12. Added legacy-density launcher PNGs, Android adaptive icons and a monochrome layer, plus matching Windows ICO / tray / GUI artwork. Notification glyph remains separate. Themed icons on Android 13+ have not been device-tested.

## 0.1.0 audio engine checks

This preview was built locally on Windows and installed alongside the reference app on a Samsung Galaxy A12 (SM-A125F), Android 12 / API 31. No battery exemption or Samsung sleeping-list changes were made during testing.

## Automated checks

- `gradlew testDebugUnitTest lintDebug assembleDebug`: passed. Five receiver tests cover malformed frames, pre-roll, reordering, gap concealment, uint32 wrap, bounded memory, stream isolation and recovery after a sender stall.
- `python -m unittest discover -s desktop -p 'test_*.py' -v`: six tests passed. Includes real localhost TCP reassembly/pacing and UDP delivery as well as known wire vectors, input rejection and test-tone generation.
- Android lint: zero errors, five warnings (newer SDK/Gradle availability, backup configuration and text internationalization). The APK targets API 35; newer Android devices are not yet device-tested.
- Final preview APK is debug signed. A SHA-256 file accompanies the release.

## Device and transport checks

1. Inspected the original installed app with ADB, REA and Ghidra; boundaries and evidence are in [investigation.md](investigation.md).
2. Installed LAN Audio, started its speaker through the visible UI and sent a quiet synthetic stereo tone from Windows. No real user audio was saved.
3. Pressed Home and put the screen to sleep. `dumpsys` confirmed `isForeground=true`, the partial CPU lock and the Wi-Fi lock. Android reported `mWakefulness=Dozing` during checks while decoded/written frame counters continued increasing. Some earlier runs later woke; the tests do not assume uninterrupted screen-off solely from an elapsed timer.
4. Initial UDP run: sender completed 18,000 blocks over 90 seconds. Receiver final counters before the later capture test: 17,558 accepted packets, 126 concealed blocks, 16 late packets, 20 rebuffer/resync events and 126 AudioTrack underruns. These are different counters, not a single loss percentage; rebuffering discards some accepted audio. This result motivated making TCP the default.
5. Windows WASAPI loopback capture was tested with a generated eight-second desktop tone and a five-second sender run. The capture path sent 999 blocks and the phone's counters increased. A separate silence-only capture sent zero blocks because the output device was inactive. This verifies capture/transport operation, not subjective listening quality.
6. Final TCP run: sender completed a 90-second wall-clock run with 17,939 blocks (89.70 seconds of generated audio; delayed deadlines are not flooded to catch up). Receiver counters after input settled: 17,933 accepted, 18 concealed blocks, six late packets, three buffer resync events and 16 output underruns. Through the first roughly 75 seconds, logs showed zero concealed gaps / late packets / underruns, and one initial buffer resync; an interruption near the end added the later counts. End-of-stream concealment is included in these totals. This was substantially better than the earlier UDP run in this session, but the runs are not a controlled benchmark and dropouts are still possible.
7. TCP Windows output capture with the same generated test tone also sent 999 blocks over five seconds. Both capture transports operated without saving captured system audio to disk.
8. The visible in-app Stop control stopped the earlier UDP service. For the final TCP build, an Android media Stop key reached the app's active media session; its log recorded `STOPPED ... locks released`, `dumpsys activity services` reported nothing for the package, and CPU/Wi-Fi lock searches returned no matching locks. The app was left installed with its speaker stopped. Samsung's `cmd media_session dispatch stop` command itself failed with a shell package-name error, so that command was not used as evidence of success.

## Limits of the evidence

Counters establish that traffic was received and PCM was written to AudioTrack; they are not microphone recordings or a perceptual quality assessment. Short runs do not establish overnight stability, battery drain, thermal behavior, long Wi-Fi roam behavior, reboot recovery, force-stop recovery, or newer-Android compatibility. The original app's exact background failure was not reproduced, so no comparative reliability percentage is claimed.

The Android app intentionally requires a new user start after process death. TCP can retransmit and add latency; broken CLI connections require restarting the sender, while the Windows GUI can retry while Start audio is active. The buffer caps backlog and may resynchronize rather than replay stale audio.
