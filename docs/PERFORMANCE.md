# Release Performance Report

## Build Configuration

- **Minify**: Enabled (`isMinifyEnabled = true`)
- **Resource shrinking**: Enabled (`isShrinkResources = true`)
- **ProGuard rules**: `proguard-android-optimize.txt` + `proguard-rules.pro`
- **R8**: No additional rules needed (kotlinx.serialization, Room, WorkManager ship their own consumer rules)

## Cold Launch Results (emulator: tu_api35, swiftshader)

| Launch | TotalTime (ms) |
|--------|---------------|
| 1      | 665           |
| 2      | 749           |
| 3      | 1247          |
| 4      | 709           |
| 5      | 1114          |

- **Median TotalTime**: 749 ms
- **Target**: median cold start < 1500 ms
- **Result**: ✅ PASS (749 ms < 1500 ms)

> Note: These are emulator numbers and are indicative. Real device performance may vary.

## APK Size

- **Unsigned APK**: 2,150,261 bytes (~2.1 MB)
