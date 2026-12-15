# PW3 - API HTTP avec Javalin

Application web exposant une API HTTP CRUD, écrite en Java avec [Javalin](https://javalin.io/).

**BiblioShop** est un logiciel de gestion de librairie (catalogue, prix et stock) avec deux ressources :

- `/authors` : les auteurs (prénom + nom unique) ;
- `/books` : les livres du catalogue (ISBN unique), avec prix et stock, chacun lié à son auteur (`authorId` → auteur).

## Spécification de l'API

La description complète de chaque endpoint (méthode, chemin, paramètres, codes de statut, exemples JSON) se trouve dans [docs/api.md](docs/api.md).

| Méthode  | Chemin          | Description                 |
|----------|-----------------|-----------------------------|
| `GET`    | `/authors`      | Lister les auteurs          |
| `GET`    | `/authors/{id}` | Obtenir un auteur           |
| `POST`   | `/authors`      | Créer un auteur             |
| `PUT`    | `/authors/{id}` | Modifier un auteur          |
| `DELETE` | `/authors/{id}` | Supprimer un auteur         |
| `DELETE` | `/books/all`    | Supprimer tous les auteurs  |
| `GET`    | `/books`        | Lister les livres           |
| `GET`    | `/books/{id}`   | Obtenir un livre            |
| `POST`   | `/books`        | Créer un livre              |
| `PUT`    | `/books/{id}`   | Modifier un livre           |
| `DELETE` | `/books/{id}`   | Supprimer un livre          |
| `DELETE` | `/books/all`    | Supprimer tous les livres   |
| `DELETE` | `/all`          | Supprimer tout le catalogue |


## Prérequis

- [Java 25](https://openjdk.org/projects/jdk/25/)
- [Git](https://git-scm.com/downloads)

Maven n'a pas besoin d'être installé : le projet utilise le Maven Wrapper (`./mvnw`).

## Cloner et compiler

```bash
git clone https://github.com/Hira-shi/PW3_Carrel_Egal_Eyer.git
cd PW3_Carrel_Egal_Eyer
./mvnw clean package
```

Le JAR exécutable est généré dans `target/app.jar`.

## Lancer l'application

```bash
java -jar target/app.jar
```

Le serveur écoute par défaut sur le port `8080`. Le port peut être changé avec la variable d'environnement `PORT` :

```bash
PORT=9000 java -jar target/app.jar
```

Vérifier que l'application fonctionne :

```bash
curl -i http://localhost:8080/
```

```text
HTTP/1.1 200 OK
Content-Type: text/plain
Content-Length: 18

PW3 API is running
```

## Auteurs

- Carrel
- Egal
- Eyer
