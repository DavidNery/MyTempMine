# MyTempMine ⛏️

[![Java](https://img.shields.io/badge/Java-17%2B-orange.svg)](https://www.oracle.com/java/technologies/downloads/)
[![Spigot](https://img.shields.io/badge/API-Spigot%2FPaper-yellow.svg)](https://www.spigotmc.org/)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**MyTempMine** é um plugin para servidores Minecraft (Spigot/Paper) que permite a criação de minas temporárias por jogadores.

---

## 🚀 Funcionalidades Principais

- **Alta Performance:**
  - Cálculos geométricos e operações I/O executadas fora da thread principal.
  - Renderização de blocos via fila (Batching) para manter 20 TPS.
- **Geometria:**
  - Criação de minas em formato **Cubóide**.
  - **Direcional:** A mina é gerada à frente e acima do jogador, baseada na direção que ele olha (Norte, Sul, Leste, Oeste), evitando sufocamento.
- **Persistência:**
  - Sistema de arquivos próprio (`.mine`) com coordenadas relativas.
  - Restauração automática de minas ativas após reinício do servidor.
- **Customização:**
  - Tipos de minas com blocos, tamanhos e durações configuráveis.
  - Suporte a **WorldGuard** (impede que o jogador ponha minas em regiões sem permissão)

---

## 🛠️ Requisitos

- **Java:** JDK 17 ou superior.
- **Servidor:** Spigot, Paper ou forks (1.19+ recomendado).
- **Dependências:**
  - [WorldGuard](https://modrinth.com/plugin/worldguard)

---

## 📦 Instalação (Para donos de servidores)

1. Baixe o arquivo `.jar` na aba [Releases](#).
2. Coloque o arquivo na pasta `/plugins` do seu servidor.
3. Certifique-se de ter o WorldGuard instalado.
4. Reinicie o servidor.
5. Configure o arquivo `config.yml` conforme necessário.

---

## ⚙️ Configuração

O arquivo `config.yml` permite definir os tipos de minas e as probabilidades de cada bloco, assim como o nome do comando principal e o cooldown entre uma mina e outra

```yaml
commands:
  givemine:
    name: givemine
    aliases: [ gm, givem ]

settings:
  # Tempo em segundos entre o uso de minas para evitar spam
  global_cooldown: 30

mines:
  # ID da mina (usado no comando /givemine)
  carvao:
    # Lista de materiais e suas chances (Pesos)
    # Não precisa somar 100%, o plugin calcula a proporção.
    blocks:
      COAL_ORE: 70.0
      STONE: 25.0
      COBBLESTONE: 5.0
  diamante:
    blocks:
      DIAMOND_ORE: 20.0
      EMERALD_ORE: 5.0
      STONE: 75.0
```

---

## 🎮 Comandos e Permissões

### `/givemine` (configurável)

Entrega um item de mina portátil para um jogador.

**Uso:**
`/givemine <player> <tipo> <tamanho> <duracao> [quantidade]`

* `<tipo>`: ID configurado no `config.yml` (ex: `diamante`).
* `<tamanho>`: Tamanho da aresta do cubo (ex: `5` cria um cubo 5x5x5).
* `<duracao>`: Tempo em segundos que a mina ficará ativa.

**Exemplo:**
`/givemine zDery diamante 10 60 1`
*(Dá zDery 1 item de uma mina de diamante de tamanho 10 que dura 1 minuto)*

**Permissão:**
`mines.admin`

---

## 💻 Guia de Desenvolvimento (Para Devs)

Se você deseja alterar o código ou compilar por conta própria.

### 1. Clonar o Repositório

```bash
git clone [https://github.com/DavidNery/MyTempMine.git](https://github.com/DavidNery/MyTempMine.git)
cd MyTempMine

```

### 2. Compilar com Maven

Certifique-se de ter o [Maven](https://maven.apache.org/) instalado.

```bash
mvn clean package

```

O arquivo compilado estará em `target/MyTempMine-1.0.jar`.

### 3. Dependências Maven (`pom.xml`)

Certifique-se de que seu `pom.xml` contenha as referências para Spigot e WorldGuard:

```xml
<dependencies>
    <dependency>
        <groupId>org.spigotmc</groupId>
        <artifactId>spigot</artifactId>
        <version>1.19.3-R0.1-SNAPSHOT</version>
        <scope>provided</scope>
    </dependency>
    <dependency>
        <groupId>com.sk89q.worldguard</groupId>
        <artifactId>worldguard-bukkit</artifactId>
        <version>7.1.0-SNAPSHOT</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```