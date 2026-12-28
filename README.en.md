<p align="center">
  <a href="README.md">Español</a>
  &nbsp;·&nbsp;
  <b>English</b>
  &nbsp;·&nbsp;
  <a href="README.pt-BR.md">Português</a>
  &nbsp;·&nbsp;
  <a href="README.zh-CN.md">简体中文</a>
</p>

<p align="center">
  <img src="docs/en/hero.webp" width="100%" alt="Pulso. Your music, made light. Three phones showing song lyrics over a background that pulses in blue, violet and amber.">
</p>

<p align="center">
  An <a href="https://github.com/Zennmn/AM-plus-plus">AM++</a> plugin that makes the Apple Music background<br>
  react to every beat, in the colors of the cover art.
</p>

<p align="center">
  <a href="../../releases/latest"><b>Download</b></a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#install"><b>Install</b></a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#build"><b>Build</b></a>
</p>

<br>
<br>

<h2 align="center">Three ways to see a song.</h2>

<p align="center">
  Choose how the light moves. The album brings the colors.
</p>

<table align="center">
  <tr>
    <td align="center" width="33%"><img src="docs/difuminado.webp" width="220" alt="Blurred layout: a soft light in the center and at both ends"></td>
    <td align="center" width="33%"><img src="docs/pildoras.webp" width="220" alt="Pills layout: a central light and two pills at the ends"></td>
    <td align="center" width="33%"><img src="docs/libre.webp" width="220" alt="Free layout: circles of light across the screen"></td>
  </tr>
  <tr>
    <td align="center"><b>Blurred</b><br><sub>The kick breathes in the center.<br>The snare lights up the ends.</sub></td>
    <td align="center"><b>Pills</b><br><sub>The same center.<br>The snare, in two crisp strokes.</sub></td>
    <td align="center"><b>Free</b><br><sub>Every hit finds<br>its own place.</sub></td>
  </tr>
</table>

<br>
<br>

<h2 align="center">Hear every hit.</h2>

<p align="center">
  Two neural networks pick out the kick, snare and hi-hat inside the mix.<br>
  And when a song has no drums, the whole screen breathes with the tempo.
</p>

<p align="center">
  <img src="docs/en/deteccion.webp" width="100%" alt="Kick, snare and hi-hat hits detected by Pulso across two bars of a song">
</p>

<p align="center">
  Four methods. You choose between accuracy and battery life.
</p>

<div align="center">

| Method | Kick | Snare | Hi-hat | Use of one core |
|:--|:-:|:-:|:-:|:-:|
| **Combined** · default | **95** | **91** | **94** | 9 % |
| Precise | 96 | 92 | 95 | 10 % |
| Light | 91 | 82 | 88 | 0.5 % |
| No AI | 61 | 59 | 87 | 0.3 % |

<sub>F-measure out of 100 on six real songs the networks never saw in training¹</sub>

</div>

<br>
<br>

<h2 align="center">Make it yours.</h2>

<p align="center">
  Size, blur, intensity and sync, in the same design language as AM++.
</p>

<p align="center">
  <img src="docs/en/ajustes.webp" width="100%" alt="Pulso settings: live view, layouts with advanced options, and detection methods">
</p>

<br>

<table>
  <tr>
    <td width="50%" valign="top"><h3>Private by nature.</h3>Everything is analyzed on the phone. No microphone, no internet connection, and no changes to the audio.</td>
    <td width="50%" valign="top"><h3>Always on time.</h3>Pulso runs ahead of the sound and adapts to what your phone allows. If the large network is too much, it switches to the light one by itself.</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><h3>Beyond 100%.</h3>Raise the intensity up to 150% and each light gains a bright heart, a two-tone gradient and a deeper background.</td>
    <td width="50%" valign="top"><h3>Speaks your language.</h3>English, Spanish, Portuguese, French, German, Italian, Russian, Turkish, Indonesian, Simplified and Traditional Chinese, Japanese and Korean.</td>
  </tr>
</table>

<br>
<br>

## Install

**You need** Android 13 or later and Apple Music with [AM++](https://github.com/Zennmn/AM-plus-plus) and its plugin SDK v2. Tested on AM++ 1.7.5.

1. Download `Pulso.zip` from [Releases](../../releases/latest). Do not unzip it.
2. In the AM++ settings, open **Plugins** and tap **+** to import it.
3. Enable it in the list and restart Apple Music.

> [!TIP]
> Does the light come before or after the sound? Move it with **Sync**, in the Pulso settings.

<br>

## Build

You need a JDK, Python 3, `android.jar` (API 36), D8 and the AM++ plugin interface, which is built in [its repository](https://github.com/Zennmn/AM-plus-plus) at `plugin-api/build/sdk/ampp-plugin-api-v2.jar`.

```bash
export ANDROID_JAR=path/to/android.jar
export D8_JAR=path/to/d8.jar
export AMPP_API_JAR=path/to/ampp-plugin-api-v2.jar

./build.sh   # build/pulso.zip
```

<details>
<summary><b>How it is organized</b></summary>

<br>

| Folder | Contents |
|:--|:--|
| `src/…/dsp` | Analysis: hits, tempo and rhythm. `Ear` is the light network and `Deep` the large one |
| `src/…/audio` | Audio capture and the clock of what is playing |
| `src/…/render` | Layouts, lights, shader and connection to the player |
| `src/…/ui` | Settings and languages |
| `assets` | Models and third-party notices |
| `entrenamiento` | Scripts that train the light network and convert the large one |

</details>

<br>

## Licenses and credits

The models in `assets` are distributed under [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/deed.en): **commercial use is not allowed**.

- The large network is the Frame_RNN model from [ADTOF](https://github.com/MZehren/ADTOF), by M. Zehren, M. Alunno and P. Bientinesi, converted from [ADTOF-pytorch](https://github.com/xavriley/ADTOF-pytorch).
- The light network was trained on [MDB Drums](https://github.com/CarlSouthall/MDBDrums), among other data.

The full notices are in [`assets/NOTICE.txt`](assets/NOTICE.txt).

<br>

<sub>1. 50 ms tolerance. On another 40 computer-generated urban songs, Combined also had the best average. Processor use was measured on a computer; it will be higher on a phone.</sub><br>
<sub>The images were generated with the Pulso shader and engine. The songs and artists shown are fictional.</sub><br>
<sub>Pulso is an independent project, not affiliated with Apple Inc. Apple Music is a trademark of Apple Inc.</sub>

<p align="center"><br><b>ɑlphɑ</b></p>
