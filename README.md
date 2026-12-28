<p align="center">
  <b>Español</b>
  &nbsp;·&nbsp;
  <a href="README.en.md">English</a>
  &nbsp;·&nbsp;
  <a href="README.pt-BR.md">Português</a>
  &nbsp;·&nbsp;
  <a href="README.zh-CN.md">简体中文</a>
</p>

<p align="center">
  <img src="docs/hero.webp" width="100%" alt="Pulso. Tu música, hecha luz. Tres teléfonos con la letra de una canción sobre un fondo que late en azul, violeta y ámbar.">
</p>

<p align="center">
  Un plugin de <a href="https://github.com/Zennmn/AM-plus-plus">AM++</a> que hace que el fondo de Apple Music<br>
  reaccione a cada golpe, con los colores de la portada.
</p>

<p align="center">
  <a href="../../releases/latest"><b>Descargar</b></a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#instalación"><b>Instalar</b></a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#compilar"><b>Compilar</b></a>
</p>

<br>
<br>

<h2 align="center">Tres formas de ver una canción.</h2>

<p align="center">
  Elige cómo se mueve la luz. Los colores los pone el disco.
</p>

<table align="center">
  <tr>
    <td align="center" width="33%"><img src="docs/difuminado.webp" width="220" alt="Esquema Difuminado: una luz suave en el centro y en los extremos"></td>
    <td align="center" width="33%"><img src="docs/pildoras.webp" width="220" alt="Esquema Píldoras: una luz central y dos píldoras en los extremos"></td>
    <td align="center" width="33%"><img src="docs/libre.webp" width="220" alt="Esquema Libre: círculos de luz repartidos por la pantalla"></td>
  </tr>
  <tr>
    <td align="center"><b>Difuminado</b><br><sub>El bombo respira en el centro.<br>La caja ilumina los extremos.</sub></td>
    <td align="center"><b>Píldoras</b><br><sub>El mismo centro.<br>La caja, en dos trazos nítidos.</sub></td>
    <td align="center"><b>Libre</b><br><sub>Cada golpe encuentra<br>su propio lugar.</sub></td>
  </tr>
</table>

<br>
<br>

<h2 align="center">Escucha cada golpe.</h2>

<p align="center">
  Dos redes neuronales separan el bombo, la caja y el hi-hat dentro de la mezcla.<br>
  Y si la canción no tiene batería, toda la pantalla respira con el tempo.
</p>

<p align="center">
  <img src="docs/deteccion.webp" width="100%" alt="Golpes de bombo, caja y hi-hat detectados por Pulso en dos compases de una canción">
</p>

<p align="center">
  Cuatro métodos. Tú decides entre precisión y batería.
</p>

<div align="center">

| Método | Bombo | Caja | Hi-hat | Uso de un núcleo |
|:--|:-:|:-:|:-:|:-:|
| **Combinada** · por defecto | **95** | **91** | **94** | 9 % |
| Precisa | 96 | 92 | 95 | 10 % |
| Ligera | 91 | 82 | 88 | 0.5 % |
| Sin IA | 61 | 59 | 87 | 0.3 % |

<sub>Medida F sobre 100 en seis canciones reales que las redes no vieron al entrenarse¹</sub>

</div>

<br>
<br>

<h2 align="center">Hazlo tuyo.</h2>

<p align="center">
  Tamaño, difuminado, intensidad y sincronía, con el mismo lenguaje de diseño que AM++.
</p>

<p align="center">
  <img src="docs/ajustes.webp" width="100%" alt="Ajustes de Pulso: vista en vivo, esquemas con opciones avanzadas y métodos de detección">
</p>

<br>

<table>
  <tr>
    <td width="50%" valign="top"><h3>Privado por naturaleza.</h3>Todo se analiza en el teléfono. No usa el micrófono, no se conecta a internet y no modifica el audio.</td>
    <td width="50%" valign="top"><h3>A tiempo, siempre.</h3>Pulso se adelanta al sonido y se ajusta a lo que tu teléfono permite. Si la red grande es demasiado, cambia sola a la ligera.</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><h3>Más allá del 100 %.</h3>Sube la intensidad hasta 150 % y cada luz gana un corazón brillante, un degradado de dos tonos y un fondo más profundo.</td>
    <td width="50%" valign="top"><h3>Habla tu idioma.</h3>Español, inglés, portugués, francés, alemán, italiano, ruso, turco, indonesio, chino simplificado y tradicional, japonés y coreano.</td>
  </tr>
</table>

<br>
<br>

## Instalación

**Necesitas** Android 13 o posterior y Apple Music con [AM++](https://github.com/Zennmn/AM-plus-plus) y su SDK de plugins v2. Probado en AM++ 1.7.5.

1. Descarga `Pulso.zip` desde [Releases](../../releases/latest). No lo descomprimas.
2. En los ajustes de AM++, abre **Plugins** y toca **+** para importarlo.
3. Actívalo en la lista y reinicia Apple Music.

> [!TIP]
> ¿La luz va antes o después del sonido? Muévela en **Sincronía**, dentro de los ajustes de Pulso.

<br>

## Compilar

Necesitas un JDK, Python 3, `android.jar` (API 36), D8 y la interfaz de plugins de AM++, que se genera en [su repositorio](https://github.com/Zennmn/AM-plus-plus) en `plugin-api/build/sdk/ampp-plugin-api-v2.jar`.

```bash
export ANDROID_JAR=ruta/android.jar
export D8_JAR=ruta/d8.jar
export AMPP_API_JAR=ruta/ampp-plugin-api-v2.jar

./build.sh   # build/pulso.zip
```

<details>
<summary><b>Cómo está organizado</b></summary>

<br>

| Carpeta | Contenido |
|:--|:--|
| `src/…/dsp` | Análisis: golpes, tempo y ritmo. `Ear` es la red ligera y `Deep`, la grande |
| `src/…/audio` | Lectura del audio y reloj de lo que está sonando |
| `src/…/render` | Esquemas, luces, shader y conexión con el reproductor |
| `src/…/ui` | Ajustes e idiomas |
| `assets` | Modelos y avisos de terceros |
| `entrenamiento` | Scripts que entrenan la red ligera y convierten la grande |

</details>

<br>

## Licencias y créditos

Los modelos de `assets` se distribuyen con licencia [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/deed.es): **no se permite su uso comercial**.

- La red grande es el modelo Frame_RNN de [ADTOF](https://github.com/MZehren/ADTOF), de M. Zehren, M. Alunno y P. Bientinesi, convertido desde [ADTOF-pytorch](https://github.com/xavriley/ADTOF-pytorch).
- La red ligera se entrenó con [MDB Drums](https://github.com/CarlSouthall/MDBDrums), entre otros datos.

Los avisos completos están en [`assets/NOTICE.txt`](assets/NOTICE.txt).

<br>

<sub>1. Margen de 50 ms. En otras 40 canciones urbanas generadas por computadora, Combinada también obtuvo el mejor promedio. El uso de procesador se midió en una computadora; en un teléfono será mayor.</sub><br>
<sub>Las imágenes se generaron con el shader y el motor de Pulso. Las canciones y los artistas que aparecen son ficticios.</sub><br>
<sub>Pulso es un proyecto independiente, sin relación con Apple Inc. Apple Music es una marca de Apple Inc.</sub>

<p align="center"><br><b>ɑlphɑ</b></p>
