<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/brand/banner-dark.svg">
    <img src="docs/assets/brand/banner-light.svg" alt="Perlin's Edge: cada mundo empieza como ruido y termina como hogar." width="100%">
  </picture>
</p>

<p align="center">
  <a href="https://github.com/kfeuerschvenger/perlinsedge/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/kfeuerschvenger/perlinsedge/ci.yml?branch=main&style=flat-square&label=CI&logo=githubactions&logoColor=white" alt="Estado de CI"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/licence-MIT-2a4f94?style=flat-square" alt="Licencia MIT"></a>
  <img src="https://img.shields.io/badge/Java-25-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 25">
  <img src="https://img.shields.io/badge/JavaFX-27-2a4f94?style=flat-square&logo=openjdk&logoColor=white" alt="JavaFX 27">
  <img src="https://img.shields.io/badge/Maven-wrapper-C71A36?style=flat-square&logo=apachemaven&logoColor=white" alt="Maven wrapper">
</p>

<p align="center"><a href="README.md">English</a> · <strong>Español</strong></p>

<p align="center">
  <img src="docs/images/showcase/hero.gif" alt="El jugador tala un árbol, enciende una fogata, toma una espada y, al caer la noche, se enfrenta a un slime junto al fuego" width="100%">
</p>

**Perlin's Edge es un juego isométrico de supervivencia y fabricación donde cada mundo empieza como ruido y termina como hogar.**

Elige un tipo de mapa y el ruido de Perlin esculpe los lagos, bosques, desiertos y montañas donde despiertas. Cada mundo nace de su propia semilla, y la semilla es el destino.

Corta, mina, fabrica, arma un campamento y enciende una fogata antes de que oscurezca, porque la oscuridad esconde a los slimes, a los esqueletos y a algún cofre que no es lo que parece.

## El recorrido

<table>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/01-overview.png" alt="Un bosque denso por la mañana con un claro, un lago y un conejo">
      <p><strong>Un mundo de 300x300.</strong> Ocho tipos de mapa, desde bosques densos hasta islas, y una mañana que huele a ruido recién generado.</p>
    </td>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/02-combat.png" alt="El jugador disparando un arco a un esqueleto en la tundra, con una flecha en el aire">
      <p><strong>Lleva un arco.</strong> Los esqueletos responden con flechas, así que mantén la distancia, tus flechas y la calma.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/03-night.png" alt="Un campamento iluminado por una fogata y antorchas en la oscuridad">
      <p><strong>La noche es de verdad.</strong> El ciclo de día oscurece el mundo, y las fogatas y antorchas abren charcos de luz cálida.</p>
    </td>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/04-base.png" alt="Un patio cercado con un banco de trabajo, un horno encendido, un yunque, un cofre y la paleta de construcción abierta">
      <p><strong>Construye tu rincón.</strong> Cercas, portones, cofres, hornos y antorchas, colocados desde una paleta y girados a tu gusto.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/05-crafting.png" alt="El panel de fabricación del banco de trabajo abierto sobre el patio">
      <p><strong>De madera a piedra y a hierro.</strong> El inventario, el banco de trabajo y el yunque fabrican cada uno su nivel de herramientas.</p>
    </td>
    <td width="50%" valign="top">
      <img src="docs/images/showcase/06-wildlife.png" alt="Una orilla de pantano con patos, ranas, un conejo, un jabalí y un slime">
      <p><strong>Vecinos, casi todos amistosos.</strong> Patos, ranas, conejos y jabalíes viven su vida. Los slimes son los vecinos molestos.</p>
    </td>
  </tr>
</table>

### Por qué resulta acogedor

- **Los biomas son los estados de ánimo del ruido.** El mismo generador pinta un pantano, una tundra o una costa mediterránea, según el tipo de mapa que elijas.
- **Fauna con buenos modales.** Los conejos huyen, los patos se lanzan al agua y los jabalíes solo contraatacan si los hieren.
- **Herramientas que importan.** Hacha, pico, espada, martillo y arco tienen cada uno su trabajo, y el hierro supera a la piedra.
- **Cuidado con los cofres.** Algunos muerden.

Cada partida sigue el mismo arco:

```mermaid
%%{init: {"theme": "base", "themeVariables": {"fontFamily": "Segoe UI, Helvetica, Arial, sans-serif", "primaryColor": "#dce6f7", "primaryBorderColor": "#2a4f94", "primaryTextColor": "#1d1830", "lineColor": "#2a4f94", "textColor": "#1d1830", "edgeLabelBackground": "#fcf4e4"}}}%%
flowchart LR
  Seed["Semilla"] --> Noise["Ruido de Perlin"] --> Biomes["Biomas"] --> World["Mundo"]
  World --> Gather["Recolectar"] --> Craft["Fabricar"] --> Build["Construir"] --> Night["Sobrevivir a la noche"]
  Night -.->|amanecer| Gather
  classDef water fill:#dce6f7,stroke:#2a4f94,color:#1d1830
  classDef sand fill:#f6e3c4,stroke:#8a5a1c,color:#1d1830
  classDef fire fill:#ffe2bd,stroke:#b8640a,color:#1d1830
  class Seed,Noise,Biomes,World water
  class Gather,Craft,Build sand
  class Night fire
```

## Bajo el capó

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/diagrams/architecture-dark.svg">
  <img src="docs/assets/diagrams/architecture.svg" alt="El juego se divide en las capas app, domain, ui e infra: el dominio contiene el mundo, las criaturas, la fabricación y la búsqueda de caminos, mientras que infra envuelve el generador de ruido y el renderizado de JavaFX" width="100%">
</picture>

El código se divide en los paquetes `app`, `domain`, `ui`, `infra` y `config`. El mundo, las criaturas, la fabricación y la búsqueda de caminos viven en el dominio, mientras que el generador de ruido (un FastNoiseLite incluido en el repositorio, detrás de un adaptador) y el renderizado con JavaFX están en la capa de infraestructura. Funciona con Java 25 y JavaFX 27, y se compila con Maven.

<p align="center">
  <img src="https://skillicons.dev/icons?i=java" alt="Java" title="Java" width="48">&nbsp;
  <img src="https://skillicons.dev/icons?i=maven" alt="Maven" title="Maven" width="48">&nbsp;
  <img src="https://skillicons.dev/icons?i=githubactions" alt="GitHub Actions" title="GitHub Actions" width="48">
</p>

## Inicio rápido

Solo hace falta un JDK 25.

```bash
git clone https://github.com/kfeuerschvenger/perlinsedge.git
cd perlinsedge && ./mvnw -q package -DskipTests
java -jar target/perlins-edge-1.0-SNAPSHOT-win.jar
```

Cambia `win` por `linux` o `mac` según tu sistema. Elige un tipo de mapa y sal del ruido.

> [!TIP]
> Otras plataformas y la ejecución desde un IDE están en [ENVIRONMENT.md](docs/ENVIRONMENT.md), y el manual completo del jugador está en [GAMEPLAY.md](docs/GAMEPLAY.md).

## Para profundizar

El README es la postal. La documentación técnica es el mapa, en inglés.

| Documento | De qué trata |
|---|---|
| [Gameplay](docs/GAMEPLAY.md) | El manual del jugador: controles, recetas, tipos de mapa y criaturas |
| [Architecture](docs/ARCHITECTURE.md) | Las capas, el bucle de juego y cómo se genera un mundo |
| [Pathfinding](docs/PATHFINDING.md) | Cómo las criaturas encuentran su camino entre lagos, cercas y árboles |
| [Environment](docs/ENVIRONMENT.md) | Puesta en marcha, ejecución desde el código o un IDE, y qué revisar cuando algo se frena |
| [Testing](docs/TESTING.md) | La suite de pruebas y cómo se mide la cobertura |
| [CI](docs/CI.md) | La matriz de compilación y el proceso de publicación |
| [Roadmap](docs/ROADMAP.md) | Lo que viene, incluidos el guardado de partidas y una cama donde dormir |
| [Assets and licences](docs/ASSETS-LICENSES.md) | De dónde sale el arte y las licencias que lo respaldan |

Esta es la versión 1 en JavaFX. Un sucesor, Perlin's Edge II, está en camino.

---

<p align="center">
  <strong>Made in Patagonia · 50°20′S</strong><br>
  Hecho con cuidado (y unos cuantos slimes de más) por <strong>Kevin Feuerschvenger</strong> · Software Engineer
</p>

<p align="center">
  <a href="https://github.com/kfeuerschvenger"><img src="https://img.shields.io/badge/GitHub-kfeuerschvenger-181717?style=flat-square&logo=github&logoColor=white" alt="GitHub"></a>
  <a href="https://www.linkedin.com/in/kevin-feuerschvenger/"><img src="https://img.shields.io/badge/LinkedIn-kevin--feuerschvenger-0A66C2?style=flat-square&logo=data%3Aimage%2Fsvg%2Bxml%3Bbase64%2CPHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCI%2BPHBhdGggZmlsbD0id2hpdGUiIGQ9Ik0yMC40NSAyMC40NWgtMy41NnYtNS41N2MwLTEuMzMtLjAyLTMuMDQtMS44NS0zLjA0LTEuODUgMC0yLjE0IDEuNDUtMi4xNCAyLjk0djUuNjdIOS4zNVY5aDMuNDF2MS41NmguMDVjLjQ4LS45IDEuNjQtMS44NSAzLjM3LTEuODUgMy42IDAgNC4yNyAyLjM3IDQuMjcgNS40NnY2LjI4ek01LjM0IDcuNDNhMi4wNiAyLjA2IDAgMSAxIDAtNC4xMyAyLjA2IDIuMDYgMCAwIDEgMCA0LjEzek03LjEyIDIwLjQ1SDMuNTZWOWgzLjU2djExLjQ1eiIvPjwvc3ZnPg%3D%3D" alt="LinkedIn"></a>
  <a href="https://feuerschvenger.com/"><img src="https://img.shields.io/badge/Portfolio-feuerschvenger.com-2a4f94?style=flat-square&logo=googlechrome&logoColor=white" alt="Portfolio"></a>
</p>

<p align="center"><sub>Publicado bajo la <a href="LICENSE">licencia MIT</a>.</sub></p>
