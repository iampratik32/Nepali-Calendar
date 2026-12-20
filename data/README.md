# Patro data

Files the app's **Settings → Sync** downloads, on Android and iOS. The address is `BASE_URL` in
`shared/src/commonMain/kotlin/app/patro/data/remote/ApiService.kt`: this folder on the repo's default
branch, via `raw.githubusercontent.com`, which only works while the repo is public.

| File | What |
|---|---|
| `index.json` | Versions of everything below. Sync only downloads files whose version here is higher than the phone's copy. |
| `calendar.json` | BS month lengths, `{"2000":[30,32,...], ...}`. From [sonill/nepali-dates](https://github.com/sonill/nepali-dates) (MIT). Must start at 2000 (the anchor year). |
| `holidays/<bsYear>.json` | Holidays for one BS year. Schema below. |

## Updating holidays (yearly, or when an ad-hoc notice comes out)

1. Edit or add `holidays/<year>.json` from the MoHA notice in the Nepal Gazette.
2. Bump `"version"` in the file **and** the matching number in `index.json`.
3. Run the unit tests (`./gradlew :shared:testDebugUnitTest`) — `DataFilesTest` checks every file here
   with the same validation the app runs (each `bs` date must convert to the given `ad` date).
4. Commit to `main`, then tap **Sync** on the phone.

To also build the new data into the apps (so it works offline on a fresh install), run
`python3 scripts/gen_data.py`.

## Holiday entry

```json
{ "bs": "2083-07-25", "ad": "2026-11-11", "np": "भाइटीका", "en": "Bhai Tika",
  "kind": "public", "scope": "national", "major": true }
```

- `kind`: `public` (day off) | `festival` (big festival, not a day off)
- `scope`: `national` | `women` | `valley` | `community`
- `major`: show it even when `scope` isn't `national` (e.g. Teej)

The app shows entries where `scope == "national"` or `major == true`.

## Calendar data

If `calendar.json` changes, bump `calendar.version` in `index.json` and regenerate the copy built
into the app with `python3 scripts/gen_data.py`.
