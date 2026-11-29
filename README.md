# 🆘 SonicResQ — Offline Emergency Communication

<p align="center">
  <img alt="Android 8.0 and later" src="https://img.shields.io/badge/Android-8.0%2B-276738?style=for-the-badge&amp;logo=android&amp;logoColor=white"/>
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-6A42B8?style=for-the-badge&amp;logo=kotlin&amp;logoColor=white"/>
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack_Compose-175C97?style=for-the-badge&amp;logo=jetpackcompose&amp;logoColor=white"/>
  <img alt="Room database" src="https://img.shields.io/badge/Room-Local_Storage-28565C?style=for-the-badge"/>
</p>

<p align="center"><b>When calls, SMS and internet messaging fail, send a distress report to a nearby phone using sound.</b></p>

Imagine someone needs medical assistance in a building with no mobile coverage. With SonicResQ, they can enter what happened, how many people need help and their location. Their phone plays the report as audible tones. A nearby Android phone running SonicResQ in listening mode decodes the details and sends a short reply through its speaker. The exchange works offline with no pairing or backend.

---

## ✨ Features

### 📢 Send Help

- Choose from general SOS, medical emergency, fire, flood, building collapse and security threat.
- Include severity, the number of people affected, their condition and a location when available.
- Follow transmission attempts on screen, stop a broadcast or wait for a matching acknowledgement.

### 🎧 Receive Alerts

- Start listening on a second phone and open incoming reports to review incident details.
- Keep one local record per message ID. A repeated SOS triggers another acknowledgement without creating a second incident.
- Configure alert sounds and vibration, and review saved reports after the exchange.

## 🏗️ Tech Stack

| Layer | Implementation |
| --- | --- |
| Android app | Kotlin, Jetpack Compose and Material 3 |
| State and coordination | ViewModel, Kotlin coroutines and StateFlow |
| Sound transmission | Custom frequency-shift keying modem using AudioTrack and AudioRecord |
| Location | Google Play services location API |
| Incident history | Room database on each phone |

## ⚙️ How an SOS Travels

- **Report.** The sender encodes the incident type, severity (1–5), number of people affected (1–99), condition, location and message ID. An unavailable location is represented as `UNKNOWN`.
- **Sound.** A 7 kHz start tone marks the frame. Each subsequent 70 ms tone carries four bits. Successive symbols alternate between two sets of frequencies so an echo of the previous tone falls outside the next set of candidates. A CRC-8 protects the frame, and a separate checksum covers the report.
- **Receipt.** The receiving phone validates the report, saves it in Room and replies with the message ID. If it hears the same incident again, it sends another acknowledgement and keeps a single alert.
- **Retry.** The sender waits up to five seconds for a matching acknowledgement after each transmission. Automatic repeat defaults to five attempts. Repeat behaviour, vibration and alert sound can be adjusted in Settings.

## 🗄️ Local Data

Room stores sent and received reports in the `emergency_history` table.

| Fields | What they record |
| --- | --- |
| `messageId` | Primary key used to identify a report across retransmissions |
| `type`, `severity`, `victims`, `condition` | Incident details supplied by the sender |
| `location`, `locationSource` | Location text and how the app obtained it |
| `timestamp`, `status` | Time associated with the local record and its current state |

---

## 🚀 Getting Started

Clone the project and open its root directory in Android Studio.

```sh
git clone https://github.com/EC-Roshan/SonicResQ.git
cd SonicResQ
```

Install Android SDK Platform 37 using the SDK Manager, sync the Gradle project, select the **app** run configuration and run it on each connected phone. The first build needs internet access to download dependencies.

| Task | macOS / Linux | Windows PowerShell |
| --- | --- | --- |
| Build the debug APK | `sh gradlew :app:assembleDebug` | `.\gradlew.bat :app:assembleDebug` |
| Run JVM unit tests | `sh gradlew :app:testDebugUnitTest` | `.\gradlew.bat :app:testDebugUnitTest` |

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## 📱 Two-Phone Walkthrough

1. Install the app on two Android phones running Android 8.0 (API 26) or later. For a first demo, place them near each other in a quiet room, with speakers and microphones uncovered.
2. On the receiving phone, open **Receive Alerts**, grant microphone permission and tap **Start Listening**.
3. On the sending phone, open **Send Help**. For example, select a medical emergency, enter the number of people affected and choose their condition. Grant location permission to include the device location and microphone permission to hear the reply.
4. Tap **Broadcast Emergency**. The sender plays the report as tones, then listens. On the receiving phone, open the incoming alert to inspect the incident details.
5. Watch the sender for an acknowledgement. It means a listening device received the report. A human responder must still review the incident and arrange help.

If the sender shows no acknowledgement, check **both** phones. The receiver may have saved the SOS even if the return signal was missed. Check that the receiver is listening, both microphones have permission and both speakers are audible. Real-world range and delivery reliability require testing on the intended devices.

## 📂 Project Structure

| Source | Responsibility |
| --- | --- |
| [Acoustic modem](app/src/main/java/com/sonicresq/app/domain/acoustic/) | Converts packets to audio samples and decodes microphone samples back into packets. |
| [Message protocol](app/src/main/java/com/sonicresq/app/domain/protocol/) | Encodes and validates emergency reports and acknowledgements. |
| [Device audio](app/src/main/java/com/sonicresq/app/data/acoustic/) | Connects the modem to the phone speaker and microphone. |
| [EmergencyViewModel](app/src/main/java/com/sonicresq/app/ui/viewmodel/EmergencyViewModel.kt) | Coordinates sending, listening, retries and duplicate handling. |
| [Local storage](app/src/main/java/com/sonicresq/app/data/local/) | Stores incident history and delivery status on the device. |
| [Modem tests](app/src/test/java/com/sonicresq/app/AcousticModemTest.kt) | Exercises packet round trips, consecutive packets, noise, simulated echoes and clock drift. |

---

## 👨‍💻 Project Contact

**Roshanlal Maddheshiya, Arpita Thakur, Abhishek Kumar Yadav, Divesh Kumar Yadav** · MCA student at KIET Deemed to be University, Ghaziabad · [GitHub @EC-Roshan](https://github.com/EC-Roshan)
