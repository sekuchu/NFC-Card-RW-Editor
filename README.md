# NFC Card RW Editor

An Android app for reading, inspecting, editing and writing NFC cards and tags.

<p align="center">
  <img width="320" alt="home" src="https://github.com/user-attachments/assets/1c6e47f2-ae3f-45fd-b4f0-8855ffbcebfc" />

</p>

The app provides access to NFC tag information and stored data, with tools for viewing and modifying contents.

## Features

- Scan NFC cards and tags.
- Read tag UID and technology information.
- Browse available applications and files where supported.
- Inspect file settings and contents.
- View data in hexadecimal or text format.
- Edit raw data.
- Write data at a specified offset.
- Enter data as hexadecimal bytes or text.
- Preview changes before writing.
- Read back written data to verify the result.

## Usage

### Reading a card

1. Open the app.
2. Hold an NFC card or tag against the phone.
3. Wait for the scan to complete.
4. View the detected tag information.
5. Browse available data and inspect its contents.

### Editing data

1. Scan a compatible NFC tag.
2. Navigate to the data you want to modify.
3. Open the Edit screen.
4. Make the necessary changes.
5. Review the resulting data.

### Writing data

1. Open the Write screen.
2. Select the data you want to write.
3. Enter the contents in hexadecimal or text format.
4. Set the write offset if applicable.
5. Review and confirm the operation.
6. Hold the tag against the phone until the operation finishes.

The app reads the written data back to verify that it matches the input.

## Requirements

- Android 8.0 (API 26) or newer.
- An Android device with NFC hardware.
- NFC enabled on the device.

Available operations depend on the NFC technology and capabilities of the scanned tag.

## Building

### Requirements

- Android Studio
- JDK 17
- Android SDK 36

### Build from source

Clone the repository:

```bash
git clone https://github.com/sekuchu/NFC-Card-RW-Editor.git
```

Open the project in Android Studio and let Gradle sync.

Build the debug APK:

```bash
gradle assembleDebug
```

The APK will be generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Run unit tests:

```bash
gradle testDebugUnitTest
```

## Tech Stack

- Kotlin
- Jetpack Compose
- Material 3
- Android NFC API
- Kotlin Coroutines

## Disclaimer

This application does not guarantee compatibility with every NFC card or tag. NFC technologies, chip manufacturers, memory structures and security mechanisms vary, and some tags may not support all available features.

- Tag detection does not necessarily mean its contents can be read or modified.
- Some cards require authentication keys or specific access permissions.
- Certain proprietary or protected tag formats may not be supported.
- Available functionality depends on the tag itself and the NFC capabilities of the Android device.
- Writing data may permanently overwrite existing contents or affect the card's functionality.

Use the application only with cards and tags you own or have permission to access. Always verify the selected data before writing.
