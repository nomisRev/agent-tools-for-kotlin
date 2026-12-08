# app/android

Applies when you configure or change the Android entry point, manifest or emulator networking.


```yaml
# app/android/module.yaml
product: android/app

apply:
  - ../../kotlin-2.5.module-template.yaml

dependencies:
  - ../shared
  - $libs.androidx.activity.compose

settings:
  compose: enabled
  android:
    namespace: gavel.android
    applicationId: gavel.android
```

```kotlin
class MainActivity : ComponentActivity() {
  @OptIn(ExperimentalComposeUiApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    val graph = graph(debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0, files = applicationContext.filesDir)
    setContent {
      // Test tags become resource ids, so `android layout` and tack device find nodes by tag.
      Box(Modifier.semantics { testTagsAsResourceId = true }) { App(graph) }
    }
  }

  private companion object {
    /** The development server, through `adb reverse`. A debuggable build only. */
    const val DEVELOPMENT = "http://localhost:8080"

    /** A release sets its https address here; this reserved name never resolves. */
    const val RELEASE = "https://gavel.invalid"

    private var created: Graph? = null

    /** One graph per process: an activity recreated on rotation gets the same one. Main thread only. */
    fun graph(debuggable: Boolean, files: File): Graph =
      created ?: Graph.create(baseUrl = if (debuggable) DEVELOPMENT else RELEASE, store = encryptedFileSessionStore(files)).also { created = it }
  }
}
```

```xml
<!-- app/android/src/AndroidManifest.xml -->
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
  <uses-permission android:name="android.permission.INTERNET" />
  <application
    android:allowBackup="false"
    android:label="Gavel"
    android:networkSecurityConfig="@xml/network_security_config"
    android:theme="@android:style/Theme.Material.Light.NoActionBar">
    <activity android:name=".MainActivity" android:exported="true" android:windowSoftInputMode="adjustResize">
      <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
      </intent-filter>
    </activity>
  </application>
</manifest>
```

```xml
<!-- app/android/res/xml/network_security_config.xml -->
<network-security-config>
  <base-config cleartextTrafficPermitted="false" />
  <domain-config cleartextTrafficPermitted="true">
    <domain includeSubdomains="false">localhost</domain>
    <domain includeSubdomains="false">127.0.0.1</domain>
  </domain-config>
</network-security-config>
```

- The Android plugin of the toolchain has one source set: the manifest in `app/android/src/`,
  resources in `app/android/res/` (beside `module.yaml`). There is no debug-only manifest or
  resource and no debug-only source, so everything declared here is also in a release build. What
  differs between the builds is decided at runtime, from `ApplicationInfo.FLAG_DEBUGGABLE`.
- A debuggable build reaches the development server at the device's own `localhost`, mapped to the
  host by `adb reverse tcp:8080 tcp:8080` (`tack device up`, skill `android-cli`). Loopback needs
  no permission; the manifest declares `INTERNET` only, and neither `ACCESS_LOCAL_NETWORK` nor
  `android:usesCleartextTraffic`.
- A build that is not debuggable never calls localhost: on a user's device any app may listen on
  port 8080 and would receive the sign-in credentials in plain http. Its base URL is `RELEASE`,
  `https://gavel.invalid` until a release sets its address: the reserved `.invalid` name does not
  resolve, so such a build shows "No connection" and sends nothing.
- The network security configuration permits plain http to `localhost` and `127.0.0.1` and to no
  other host; it is in the release build too, where no code uses it. Android documents that API 37
  allows cleartext to loopback without a configuration; that was not tested here, because this
  file permits it explicitly (and is what permits it from `minSdk` 24 up).
- `testTagsAsResourceId` is an Android-only semantics property, so it is set here and not in
  `app/shared`.
- The graph is created once per process and held in the companion, never per `onCreate` call or
  inside composition: a rotation would build a second `HttpClient` and lose the session.
- The session outlives the process in `filesDir/session`
  (`app/android/src/gavel/android/EncryptedFileSessionStore.kt`, a `SessionStore` of
  `compose-navigation`, session): AES-GCM with a 256-bit key generated in the `AndroidKeyStore`
  provider (`KeyGenParameterSpec`, purposes encrypt and decrypt), which never leaves the keystore.
  The file is the IV's length, the IV the cipher chose for this write, and the ciphertext; it is
  written beside the file (`session.new`), forced to the disk (`fd.sync()`) and renamed over it,
  so a loss of power leaves the previous session or the new one, never an empty file. Clearing
  removes both files. A file whose data is bad reads as nothing stored and is deleted: it is cut
  short, fails authentication (`AEADBadTagException`), or its key is gone
  (`KeyPermanentlyInvalidatedException`, or no key under the alias). Any other
  `GeneralSecurityException` or `ProviderException` of the keystore is `StoreUnavailable` and
  leaves the file: the keystore may work the next time. No library: Jetpack Security is
  deprecated. Pass `applicationContext.filesDir`, never the activity.
- `android:allowBackup="false"`: a backup would carry the file to a device that does not have the key.
- Needs the Android SDK (`ANDROID_HOME`).
