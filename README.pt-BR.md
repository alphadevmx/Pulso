<p align="center">
  <a href="README.md">Español</a>
  &nbsp;·&nbsp;
  <a href="README.en.md">English</a>
  &nbsp;·&nbsp;
  <b>Português</b>
  &nbsp;·&nbsp;
  <a href="README.zh-CN.md">简体中文</a>
</p>

<p align="center">
  <img src="docs/pt-BR/hero.webp" width="100%" alt="Pulso. Sua música, feita luz. Três telefones com a letra de uma música sobre um fundo que pulsa em azul, violeta e âmbar.">
</p>

<p align="center">
  Um plugin do <a href="https://github.com/Zennmn/AM-plus-plus">AM++</a> que faz o fundo do Apple Music<br>
  reagir a cada batida, com as cores da capa.
</p>

<p align="center">
  <a href="../../releases/latest"><b>Baixar</b></a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#instalação"><b>Instalar</b></a>
  &nbsp;&nbsp;·&nbsp;&nbsp;
  <a href="#compilar"><b>Compilar</b></a>
</p>

<br>
<br>

<h2 align="center">Três formas de ver uma música.</h2>

<p align="center">
  Escolha como a luz se move. As cores vêm do disco.
</p>

<table align="center">
  <tr>
    <td align="center" width="33%"><img src="docs/difuminado.webp" width="220" alt="Esquema Desfocado: uma luz suave no centro e nas extremidades"></td>
    <td align="center" width="33%"><img src="docs/pildoras.webp" width="220" alt="Esquema Pílulas: uma luz central e duas pílulas nas extremidades"></td>
    <td align="center" width="33%"><img src="docs/libre.webp" width="220" alt="Esquema Livre: círculos de luz espalhados pela tela"></td>
  </tr>
  <tr>
    <td align="center"><b>Desfocado</b><br><sub>O bumbo respira no centro.<br>A caixa ilumina as extremidades.</sub></td>
    <td align="center"><b>Pílulas</b><br><sub>O mesmo centro.<br>A caixa, em dois traços nítidos.</sub></td>
    <td align="center"><b>Livre</b><br><sub>Cada batida encontra<br>seu próprio lugar.</sub></td>
  </tr>
</table>

<br>
<br>

<h2 align="center">Ouça cada batida.</h2>

<p align="center">
  Duas redes neurais separam o bumbo, a caixa e o chimbal dentro da mixagem.<br>
  E, se a música não tem bateria, a tela inteira respira com o tempo.
</p>

<p align="center">
  <img src="docs/pt-BR/deteccion.webp" width="100%" alt="Batidas de bumbo, caixa e chimbal detectadas pelo Pulso em dois compassos de uma música">
</p>

<p align="center">
  Quatro métodos. Você decide entre precisão e economia de energia.
</p>

<div align="center">

| Método | Bumbo | Caixa | Chimbal | Uso de um núcleo |
|:--|:-:|:-:|:-:|:-:|
| **Combinada** · padrão | **95** | **91** | **94** | 9 % |
| Precisa | 96 | 92 | 95 | 10 % |
| Leve | 91 | 82 | 88 | 0.5 % |
| Sem IA | 61 | 59 | 87 | 0.3 % |

<sub>Medida F sobre 100 em seis músicas reais que as redes não viram no treinamento¹</sub>

</div>

<br>
<br>

<h2 align="center">Deixe do seu jeito.</h2>

<p align="center">
  Tamanho, desfoque, intensidade e sincronia, com a mesma linguagem de design do AM++.
</p>

<p align="center">
  <img src="docs/pt-BR/ajustes.webp" width="100%" alt="Ajustes do Pulso: visão ao vivo, esquemas com opções avançadas e métodos de detecção">
</p>

<br>

<table>
  <tr>
    <td width="50%" valign="top"><h3>Privado por natureza.</h3>Tudo é analisado no telefone. Não usa o microfone, não se conecta à internet e não modifica o áudio.</td>
    <td width="50%" valign="top"><h3>Sempre no tempo.</h3>O Pulso se adianta ao som e se ajusta ao que o seu telefone permite. Se a rede grande for demais, ele muda sozinho para a leve.</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><h3>Além dos 100%.</h3>Aumente a intensidade até 150% e cada luz ganha um coração brilhante, um degradê de dois tons e um fundo mais profundo.</td>
    <td width="50%" valign="top"><h3>Fala o seu idioma.</h3>Português, espanhol, inglês, francês, alemão, italiano, russo, turco, indonésio, chinês simplificado e tradicional, japonês e coreano.</td>
  </tr>
</table>

<br>
<br>

## Instalação

**Você precisa** do Android 13 ou posterior e do Apple Music com o [AM++](https://github.com/Zennmn/AM-plus-plus) e seu SDK de plugins v2. Testado no AM++ 1.7.5.

1. Baixe `Pulso.zip` em [Releases](../../releases/latest). Não descompacte.
2. Nos ajustes do AM++, abra **Plugins** e toque em **+** para importar.
3. Ative na lista e reinicie o Apple Music.

> [!TIP]
> A luz aparece antes ou depois do som? Ajuste em **Sincronia**, nos ajustes do Pulso.

<br>

## Compilar

Você precisa de um JDK, Python 3, `android.jar` (API 36), D8 e a interface de plugins do AM++, gerada no [repositório dele](https://github.com/Zennmn/AM-plus-plus) em `plugin-api/build/sdk/ampp-plugin-api-v2.jar`.

```bash
export ANDROID_JAR=caminho/android.jar
export D8_JAR=caminho/d8.jar
export AMPP_API_JAR=caminho/ampp-plugin-api-v2.jar

./build.sh   # build/pulso.zip
```

<details>
<summary><b>Como está organizado</b></summary>

<br>

| Pasta | Conteúdo |
|:--|:--|
| `src/…/dsp` | Análise: batidas, tempo e ritmo. `Ear` é a rede leve e `Deep`, a grande |
| `src/…/audio` | Leitura do áudio e relógio do que está tocando |
| `src/…/render` | Esquemas, luzes, shader e conexão com o player |
| `src/…/ui` | Ajustes e idiomas |
| `assets` | Modelos e avisos de terceiros |
| `entrenamiento` | Scripts que treinam a rede leve e convertem a grande |

</details>

<br>

## Licenças e créditos

Os modelos em `assets` são distribuídos sob a licença [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/deed.pt-br): **o uso comercial não é permitido**.

- A rede grande é o modelo Frame_RNN do [ADTOF](https://github.com/MZehren/ADTOF), de M. Zehren, M. Alunno e P. Bientinesi, convertido a partir do [ADTOF-pytorch](https://github.com/xavriley/ADTOF-pytorch).
- A rede leve foi treinada com o [MDB Drums](https://github.com/CarlSouthall/MDBDrums), entre outros dados.

Os avisos completos estão em [`assets/NOTICE.txt`](assets/NOTICE.txt).

<br>

<sub>1. Tolerância de 50 ms. Em outras 40 músicas urbanas geradas por computador, Combinada também teve a melhor média. O uso do processador foi medido em um computador; em um telefone será maior.</sub><br>
<sub>As imagens foram geradas com o shader e o motor do Pulso. As músicas e os artistas exibidos são fictícios.</sub><br>
<sub>O Pulso é um projeto independente, sem relação com a Apple Inc. Apple Music é uma marca da Apple Inc.</sub>

<p align="center"><br><b>ɑlphɑ</b></p>
