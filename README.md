# FrameLab

Composition guides and crop frames over the live view, for Sony cameras with PlayMemories Camera Apps (PMCA). Installs with [Sony Open PMCA](https://github.com/OpenPMCA/Sony-Open-PMCA).

Package `org.openpmca.framelab` · version 0.1.0 · Android API 10.

![Golden spiral in 4:5](docs/spiral.png)
![Triangles in 2.39:1](docs/triangles.png)

## Guides and crops

| Guides | Crops |
|---|---|
| Thirds, golden ratio, golden spiral, diagonals, golden triangles, centre, 4×4 grid, off | 3:2, 1:1, 4:5, 4:3, 16:9, 2.39:1, 65:24 (XPan), 9:16 |

Guides are drawn inside the crop. The spiral and triangles can be turned to any corner, and the spiral stands upright in tall crops. Outside the crop is darkened.

With Save set to Crop, a crop the camera can save itself (1:1, 4:3, 16:9 on most bodies) also sets the camera's image aspect ratio, so the photo comes out in that shape. Other crops are guides only: the photo stays 3:2. The camera's own setting is put back when the app closes.

![Style](docs/sheet.png)

## Keys

| Key | Does |
|---|---|
| Left, right, dials | Guide |
| Up, down | Crop |
| Centre | Colour, line strength, mask, turn, save |
| Shutter | Focus, shoot |
| MENU | Close the sheet, or exit |

## Install

```bash
python3 build.py
```

Set the camera to **USB Connection → MTP**, open **Applications** in Sony Open PMCA, choose `build/framelab-0.1.0.apk` and install. Or install FrameLab from the OpenPMCA section of the app list.

## Develop

```bash
./test.sh     # host tests
./render.sh   # screens to build/shots, and the launcher icon
```

`build.py` needs a JDK 17 and Android build-tools plus the API 10 `android.jar`. By default it uses the ones in an [Open-PMCA-Tweak-Framework](https://github.com/OpenPMCA/Open-PMCA-Tweak-Framework) checkout next to this folder; set `ANDROID_BUILD_TOOLS` and `ANDROID_PLATFORM_JAR` otherwise. Sony's classes are reached by reflection, so none are needed to build.

## Credits and licence

MIT, see `LICENSE`. The Sony camera API as documented by [OpenMemories Framework](https://github.com/ma1co/OpenMemories-Framework) by ma1co, and the live-view rectangle as used in [BetterManual](https://github.com/obs1dium/BetterManual) by obs1dium. No code of theirs is included.

FrameLab is independent and is not affiliated with or endorsed by Sony.
