<p align="center">
  <a href="README.md">Español</a>
  &nbsp;·&nbsp;
  <a href="README.en.md">English</a>
  &nbsp;·&nbsp;
  <a href="README.pt-BR.md">Português</a>
  &nbsp;·&nbsp;
  <b>简体中文</b>
</p>

<p align="center">
  <img src="docs/zh-CN/hero.webp" width="100%" alt="Pulso。让音乐，化作光。三部手机显示歌词，背景以蓝色、紫色和琥珀色律动。">
</p>

<p align="center">
  一款 <a href="https://github.com/Zennmn/AM-plus-plus">AM++</a> 插件，让 Apple Music 的背景<br>
  随每一次敲击律动，色彩取自专辑封面。
</p>

<p align="center">
  <a href="../../releases/latest"><b>下载</b></a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#安装"><b>安装</b></a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#构建"><b>构建</b></a>
</p>

<br>
<br>

<h2 align="center">看见音乐的三种方式。</h2>

<p align="center">
  光如何流动，由你选择。色彩，交给专辑。
</p>

<table align="center">
  <tr>
    <td align="center" width="33%"><img src="docs/difuminado.webp" width="220" alt="柔光布局：中央与两端各有一片柔和的光"></td>
    <td align="center" width="33%"><img src="docs/pildoras.webp" width="220" alt="胶囊布局：中央一片光，两端各一枚胶囊"></td>
    <td align="center" width="33%"><img src="docs/libre.webp" width="220" alt="自由布局：光圈散布在整个屏幕上"></td>
  </tr>
  <tr>
    <td align="center"><b>柔光</b><br><sub>底鼓在中央呼吸。<br>军鼓点亮两端。</sub></td>
    <td align="center"><b>胶囊</b><br><sub>同样的中央。<br>军鼓化作两道清晰的线条。</sub></td>
    <td align="center"><b>自由</b><br><sub>每一次敲击，<br>都有自己的位置。</sub></td>
  </tr>
</table>

<br>
<br>

<h2 align="center">听清每一次敲击。</h2>

<p align="center">
  两个神经网络从混音中分辨出底鼓、军鼓和踩镲。<br>
  如果歌曲没有鼓，整个屏幕会随速度呼吸。
</p>

<p align="center">
  <img src="docs/zh-CN/deteccion.webp" width="100%" alt="Pulso 在一首歌的两个小节中识别出的底鼓、军鼓和踩镲">
</p>

<p align="center">
  四种方式。精度与续航，由你取舍。
</p>

<div align="center">

| 方式 | 底鼓 | 军鼓 | 踩镲 | 单核占用 |
|:--|:-:|:-:|:-:|:-:|
| **组合** · 默认 | **95** | **91** | **94** | 9 % |
| 精准 | 96 | 92 | 95 | 10 % |
| 轻量 | 91 | 82 | 88 | 0.5 % |
| 无 AI | 61 | 59 | 87 | 0.3 % |

<sub>六首真实歌曲上的 F 值（满分 100），均未用于训练这两个网络¹</sub>

</div>

<br>
<br>

<h2 align="center">随你调校。</h2>

<p align="center">
  大小、模糊、强度与同步，沿用 AM++ 的设计语言。
</p>

<p align="center">
  <img src="docs/zh-CN/ajustes.webp" width="100%" alt="Pulso 设置：实时视图、带高级选项的布局，以及识别方式">
</p>

<br>

<table>
  <tr>
    <td width="50%" valign="top"><h3>天生注重隐私。</h3>所有分析都在手机上完成。不使用麦克风，不连接网络，也不修改音频。</td>
    <td width="50%" valign="top"><h3>始终合拍。</h3>Pulso 会提前于声音进行分析，并根据手机的能力自动调整。如果大型网络负担过重，会自动切换到轻量网络。</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><h3>超越 100%。</h3>将强度提升至 150%，每一束光都会拥有明亮的核心、双色渐变和更深邃的背景。</td>
    <td width="50%" valign="top"><h3>说你的语言。</h3>简体中文、繁体中文、英语、西班牙语、葡萄牙语、法语、德语、意大利语、俄语、土耳其语、印度尼西亚语、日语和韩语。</td>
  </tr>
</table>

<br>
<br>

## 安装

**你需要** Android 13 或更高版本，以及装有 [AM++](https://github.com/Zennmn/AM-plus-plus)（插件 SDK v2）的 Apple Music。已在 AM++ 1.7.5 上测试。

1. 从 [Releases](../../releases/latest) 下载 `Pulso.zip`，不要解压。
2. 在 AM++ 设置中打开**插件**，点按 **+** 导入。
3. 在列表中启用，然后重启 Apple Music。

> [!TIP]
> 光比声音早或晚？在 Pulso 设置的**同步**中调整。

<br>

## 构建

你需要 JDK、Python 3、`android.jar`（API 36）、D8，以及 AM++ 的插件接口。接口可在[其仓库](https://github.com/Zennmn/AM-plus-plus)中生成，位于 `plugin-api/build/sdk/ampp-plugin-api-v2.jar`。

```bash
export ANDROID_JAR=路径/android.jar
export D8_JAR=路径/d8.jar
export AMPP_API_JAR=路径/ampp-plugin-api-v2.jar

./build.sh   # build/pulso.zip
```

<details>
<summary><b>项目结构</b></summary>

<br>

| 目录 | 内容 |
|:--|:--|
| `src/…/dsp` | 分析：敲击、速度与节奏。`Ear` 是轻量网络，`Deep` 是大型网络 |
| `src/…/audio` | 读取音频，并跟踪当前播放位置 |
| `src/…/render` | 布局、光效、着色器，以及与播放器的连接 |
| `src/…/ui` | 设置与语言 |
| `assets` | 模型与第三方声明 |
| `entrenamiento` | 训练轻量网络、转换大型网络的脚本 |

</details>

<br>

## 许可与致谢

`assets` 中的模型以 [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/deed.zh-hans) 许可发布：**禁止商业使用**。

- 大型网络是 [ADTOF](https://github.com/MZehren/ADTOF) 的 Frame_RNN 模型，作者为 M. Zehren、M. Alunno 和 P. Bientinesi，由 [ADTOF-pytorch](https://github.com/xavriley/ADTOF-pytorch) 转换而来。
- 轻量网络的训练数据包括 [MDB Drums](https://github.com/CarlSouthall/MDBDrums) 等。

完整声明见 [`assets/NOTICE.txt`](assets/NOTICE.txt)。

<br>

<sub>1. 容差 50 毫秒。在另外 40 首由计算机生成的都市风格歌曲上，“组合”的平均分同样最高。处理器占用在电脑上测得，在手机上会更高。</sub><br>
<sub>图片由 Pulso 的着色器和引擎生成。图中的歌曲与艺人均为虚构。</sub><br>
<sub>Pulso 是独立项目，与 Apple Inc. 无关。Apple Music 是 Apple Inc. 的商标。</sub>

<p align="center"><br><b>ɑlphɑ</b></p>
