# Spécification de l'API HTTP – BiblioShop

BiblioShop est une API de gestion d'une librairie : catalogue des auteurs, des livres, prix et stock. Elle expose deux ressources :

| Ressource | Chemin     | Description                                 |
|-----------|------------|---------------------------------------------|
| Auteurs   | `/authors` | Les auteurs des livres vendus en librairie  |
| Livres    | `/books`   | Les livres du catalogue, avec prix et stock |

**Relation :** chaque livre a un auteur (`authorId`), qui doit être un auteur existant.

## Sommaire

- [Conventions générales](#conventions-générales)
  - [Format des données](#format-des-données)
  - [Format des erreurs](#format-des-erreurs)
  - [Cache et requêtes conditionnelles](#cache-et-requêtes-conditionnelles)
  - [Récapitulatif des codes de statut](#récapitulatif-des-codes-de-statut)
- [Ressource `authors`](#ressource-authors)
  - [Lister les auteurs](#lister-les-auteurs) – `GET /authors`
  - [Obtenir un auteur](#obtenir-un-auteur) – `GET /authors/{id}`
  - [Créer un auteur](#créer-un-auteur) – `POST /authors`
  - [Modifier un auteur](#modifier-un-auteur) – `PUT /authors/{id}`
  - [Supprimer un auteur](#supprimer-un-auteur) – `DELETE /authors/{id}`
- [Ressource `books`](#ressource-books)
  - [Lister les livres](#lister-les-livres) – `GET /books`
  - [Obtenir un livre](#obtenir-un-livre) – `GET /books/{id}`
  - [Créer un livre](#créer-un-livre) – `POST /books`
  - [Modifier un livre](#modifier-un-livre) – `PUT /books/{id}`
  - [Supprimer un livre](#supprimer-un-livre) – `DELETE /books/{id}`

---

## Conventions générales

### Format des données

- URL de base : `http://localhost:8080` (port configurable avec la variable `PORT`).
- Les corps de requête et de réponse sont en JSON (`Content-Type: application/json`).
- Les identifiants (`id`) sont des entiers générés par le serveur. Ils sont ignorés s'ils sont présents dans le corps d'un `POST` ou d'un `PUT`.
- Les prix sont exprimés en francs suisses (CHF), avec au plus deux décimales.
- Les données sont stockées en mémoire : elles sont perdues à l'arrêt du serveur.

### Format des erreurs

En cas d'erreur, le serveur renvoie un objet JSON décrivant le problème :

```json
{
  "title": "Author not found",
  "status": 404,
  "type": "https://javalin.io/documentation#notfoundresponse",
  "details": {}
}
```

Le champ `title` contient le message lisible. Les autres champs sont ceux du format d'erreur par défaut de Javalin.

### Cache et requêtes conditionnelles

Chaque auteur et chaque livre a une date de dernière modification, renvoyée dans l'en-tête `Last-Modified` des réponses `GET`, `POST` et `PUT` portant sur un élément.

| En-tête de requête    | Méthodes        | Effet                                                                                    |
|-----------------------|-----------------|------------------------------------------------------------------------------------------|
| `If-Modified-Since`   | `GET`           | Si l'élément n'a pas changé depuis cette date → `304 Not Modified` (corps vide).         |
| `If-Unmodified-Since` | `PUT`, `DELETE` | Si l'élément a changé depuis cette date → `412 Precondition Failed`, rien n'est modifié. |

Les dates suivent le format HTTP, par exemple `Tue, 08 Dec 2026 13:05:00 GMT`.

Pour les listes (`GET /authors`, `GET /books`), `Last-Modified` correspond à la dernière modification de la collection (ajout, modification ou suppression d'un élément).

### Récapitulatif des codes de statut

| Code | Signification       | Quand                                                                          |
|------|---------------------|--------------------------------------------------------------------------------|
| 200  | OK                  | Lecture ou modification réussie                                                |
| 201  | Created             | Création réussie (`POST`), en-tête `Location` vers le nouvel élément           |
| 204  | No Content          | Suppression réussie                                                            |
| 304  | Not Modified        | `If-Modified-Since` et l'élément n'a pas changé                                |
| 400  | Bad Request         | JSON invalide, champ manquant/invalide, `id` ou paramètre de requête invalide  |
| 404  | Not Found           | L'élément demandé n'existe pas                                                 |
| 409  | Conflict            | Champ unique déjà utilisé, ou suppression d'un auteur qui a encore des livres  |
| 412  | Precondition Failed | `If-Unmodified-Since` et l'élément a été modifié entre-temps                   |

---

## Ressource `authors`

### Modèle

| Champ         | Type    | Obligatoire | Contraintes                                                        |
|---------------|---------|-------------|--------------------------------------------------------------------|
| `id`          | integer | –           | Généré par le serveur                                              |
| `firstName`   | string  | oui         | Non vide                                                           |
| `lastName`    | string  | oui         | Non vide                                                           |
| `nationality` | string  | oui         | Code pays ISO 3166-1 alpha-2 (ex. `CH`, `FR`, `US`)                |
| `birthYear`   | integer | non         | Entre `-3000` et l'année en cours                                  |

Le couple (`firstName`, `lastName`) est **unique** (insensible à la casse) : deux auteurs ne peuvent pas avoir le même nom complet.

```json
{
  "id": 1,
  "firstName": "Joël",
  "lastName": "Dicker",
  "nationality": "CH",
  "birthYear": 1985
}
```

---

### Lister les auteurs

```
GET /authors
```

Renvoie la liste de tous les auteurs, triée par `id`. Les filtres peuvent être combinés.

**Paramètres de requête (query)**

| Nom           | Type   | Obligatoire | Description                                                                  |
|---------------|--------|-------------|------------------------------------------------------------------------------|
| `nationality` | string | non         | Ne garde que les auteurs de ce pays                                          |
| `lastName`    | string | non         | Ne garde que les auteurs dont le nom contient ce texte (insensible à la casse) |

**En-têtes de requête optionnels :** `If-Modified-Since`

**Réponses**

| Code | Cas                                      |
|------|------------------------------------------|
| 200  | Liste des auteurs (éventuellement vide)  |
| 304  | La collection n'a pas changé             |
| 400  | Valeur de `nationality` invalide         |

**Exemple**

```http
GET /authors?nationality=CH HTTP/1.1
```

```http
HTTP/1.1 200 OK
Content-Type: application/json
Last-Modified: Tue, 08 Dec 2026 13:05:00 GMT
```

```json
[
  {
    "id": 1,
    "firstName": "Joël",
    "lastName": "Dicker",
    "nationality": "CH",
    "birthYear": 1985
  },
  {
    "id": 3,
    "firstName": "Charles-Ferdinand",
    "lastName": "Ramuz",
    "nationality": "CH",
    "birthYear": 1878
  }
]
```

```http
GET /authors?nationality=Suisse HTTP/1.1
```

```http
HTTP/1.1 400 Bad Request
Content-Type: application/json
```

```json
{
  "title": "Invalid nationality: Suisse (expected a 2-letter ISO country code)",
  "status": 400,
  "type": "https://javalin.io/documentation#badrequestresponse",
  "details": {}
}
```

---

### Obtenir un auteur

```
GET /authors/{id}
```

**Paramètres de chemin (path)**

| Nom  | Type    | Description           |
|------|---------|-----------------------|
| `id` | integer | Identifiant de l'auteur |

**En-têtes de requête optionnels :** `If-Modified-Since`

**Réponses**

| Code | Cas                          |
|------|------------------------------|
| 200  | L'auteur                     |
| 304  | L'auteur n'a pas changé      |
| 400  | `id` n'est pas un entier     |
| 404  | Aucun auteur avec cet `id`   |

**Exemple**

```http
GET /authors/1 HTTP/1.1
```

```http
HTTP/1.1 200 OK
Content-Type: application/json
Last-Modified: Tue, 08 Dec 2026 13:05:00 GMT
```

```json
{
  "id": 1,
  "firstName": "Joël",
  "lastName": "Dicker",
  "nationality": "CH",
  "birthYear": 1985
}
```

Avec le cache :

```http
GET /authors/1 HTTP/1.1
If-Modified-Since: Tue, 08 Dec 2026 13:05:00 GMT
```

```http
HTTP/1.1 304 Not Modified
Last-Modified: Tue, 08 Dec 2026 13:05:00 GMT
```

Auteur inexistant :

```http
GET /authors/42 HTTP/1.1
```

```http
HTTP/1.1 404 Not Found
Content-Type: application/json
```

```json
{
  "title": "Author not found",
  "status": 404,
  "type": "https://javalin.io/documentation#notfoundresponse",
  "details": {}
}
```

---

### Créer un auteur

```
POST /authors
```

**Corps de la requête (body)**

| Champ         | Type    | Obligatoire |
|---------------|---------|-------------|
| `firstName`   | string  | oui         |
| `lastName`    | string  | oui         |
| `nationality` | string  | oui         |
| `birthYear`   | integer | non         |

**Réponses**

| Code | Cas                                                      |
|------|----------------------------------------------------------|
| 201  | Auteur créé ; en-têtes `Location` et `Last-Modified`     |
| 400  | JSON invalide, champ manquant ou invalide                |
| 409  | Un auteur avec le même prénom et nom existe déjà         |

**Exemple**

```http
POST /authors HTTP/1.1
Content-Type: application/json
```

```json
{
  "firstName": "Annie",
  "lastName": "Ernaux",
  "nationality": "FR",
  "birthYear": 1940
}
```

```http
HTTP/1.1 201 Created
Content-Type: application/json
Location: /authors/2
Last-Modified: Tue, 08 Dec 2026 13:10:00 GMT
```

```json
{
  "id": 2,
  "firstName": "Annie",
  "lastName": "Ernaux",
  "nationality": "FR",
  "birthYear": 1940
}
```

Auteur déjà existant :

```http
POST /authors HTTP/1.1
Content-Type: application/json
```

```json
{
  "firstName": "joël",
  "lastName": "DICKER",
  "nationality": "CH"
}
```

```http
HTTP/1.1 409 Conflict
Content-Type: application/json
```

```json
{
  "title": "Author already exists: joël DICKER",
  "status": 409,
  "type": "https://javalin.io/documentation#conflictresponse",
  "details": {}
}
```

Champ manquant :

```http
POST /authors HTTP/1.1
Content-Type: application/json
```

```json
{
  "firstName": "Annie",
  "nationality": "FR"
}
```

```http
HTTP/1.1 400 Bad Request
Content-Type: application/json
```

```json
{
  "title": "Missing field: lastName",
  "status": 400,
  "type": "https://javalin.io/documentation#badrequestresponse",
  "details": {}
}
```

---

### Modifier un auteur

```
PUT /authors/{id}
```

Remplace entièrement l'auteur : tous les champs obligatoires doivent être fournis (un `birthYear` absent est remis à `null`).

**Paramètres de chemin (path)**

| Nom  | Type    | Description             |
|------|---------|-------------------------|
| `id` | integer | Identifiant de l'auteur |

**En-têtes de requête optionnels :** `If-Unmodified-Since`

**Corps de la requête (body)** : mêmes champs que pour la création.

**Réponses**

| Code | Cas                                                            |
|------|----------------------------------------------------------------|
| 200  | Auteur modifié ; en-tête `Last-Modified` mis à jour            |
| 400  | `id` invalide, JSON invalide, champ manquant ou invalide       |
| 404  | Aucun auteur avec cet `id`                                     |
| 409  | Un **autre** auteur a déjà ce prénom et ce nom                 |
| 412  | L'auteur a été modifié depuis `If-Unmodified-Since`            |

**Exemple**

```http
PUT /authors/2 HTTP/1.1
Content-Type: application/json
If-Unmodified-Since: Tue, 08 Dec 2026 13:10:00 GMT
```

```json
{
  "firstName": "Annie",
  "lastName": "Ernaux",
  "nationality": "FR",
  "birthYear": 1940
}
```

```http
HTTP/1.1 200 OK
Content-Type: application/json
Last-Modified: Tue, 08 Dec 2026 13:20:00 GMT
```

```json
{
  "id": 2,
  "firstName": "Annie",
  "lastName": "Ernaux",
  "nationality": "FR",
  "birthYear": 1940
}
```

Modification concurrente (l'auteur a changé à 13:20, le client a une version de 13:10) :

```http
PUT /authors/2 HTTP/1.1
Content-Type: application/json
If-Unmodified-Since: Tue, 08 Dec 2026 13:10:00 GMT
```

```http
HTTP/1.1 412 Precondition Failed
Content-Type: application/json
```

```json
{
  "title": "Author has been modified since Tue, 08 Dec 2026 13:10:00 GMT",
  "status": 412,
  "type": "https://javalin.io/documentation#preconditionfailedresponse",
  "details": {}
}
```

---

### Supprimer un auteur

```
DELETE /authors/{id}
```

Un auteur qui a encore au moins un livre au catalogue ne peut pas être supprimé : il faut d'abord supprimer ses livres.

**Paramètres de chemin (path)**

| Nom  | Type    | Description             |
|------|---------|-------------------------|
| `id` | integer | Identifiant de l'auteur |

**En-têtes de requête optionnels :** `If-Unmodified-Since`

**Réponses**

| Code | Cas                                                     |
|------|---------------------------------------------------------|
| 204  | Auteur supprimé (corps vide)                            |
| 400  | `id` n'est pas un entier                                |
| 404  | Aucun auteur avec cet `id`                              |
| 409  | L'auteur a encore au moins un livre au catalogue        |
| 412  | L'auteur a été modifié depuis `If-Unmodified-Since`     |

**Exemple**

```http
DELETE /authors/2 HTTP/1.1
```

```http
HTTP/1.1 204 No Content
```

Auteur qui a encore des livres :

```http
DELETE /authors/1 HTTP/1.1
```

```http
HTTP/1.1 409 Conflict
Content-Type: application/json
```

```json
{
  "title": "Author 1 still has 2 book(s) in the catalogue",
  "status": 409,
  "type": "https://javalin.io/documentation#conflictresponse",
  "details": {}
}
```

---

## Ressource `books`

### Modèle

| Champ             | Type    | Obligatoire | Contraintes                                                                                     |
|-------------------|---------|-------------|-------------------------------------------------------------------------------------------------|
| `id`              | integer | –           | Généré par le serveur                                                                           |
| `isbn`            | string  | oui         | ISBN-13 valide (13 chiffres, tirets acceptés en entrée, stocké sans tirets), **unique**          |
| `title`           | string  | oui         | Non vide                                                                                        |
| `authorId`        | integer | oui         | `id` d'un auteur existant                                                                       |
| `genre`           | string  | oui         | `NOVEL`, `CRIME`, `SCIENCE_FICTION`, `FANTASY`, `BIOGRAPHY`, `HISTORY`, `COMICS`, `CHILDREN` ou `ESSAY` |
| `publicationYear` | integer | non         | Entre `0` et l'année en cours                                                                   |
| `price`           | number  | oui         | ≥ 0, au plus deux décimales (CHF)                                                               |
| `stock`           | integer | oui         | ≥ 0 (nombre d'exemplaires en magasin)                                                           |

```json
{
  "id": 1,
  "isbn": "9782877068161",
  "title": "La Vérité sur l'affaire Harry Quebert",
  "authorId": 1,
  "genre": "CRIME",
  "publicationYear": 2012,
  "price": 29.90,
  "stock": 12
}
```

---

### Lister les livres

```
GET /books
```

Renvoie la liste de tous les livres, triée par `id`. Les filtres peuvent être combinés.

**Paramètres de requête (query)**

| Nom        | Type    | Obligatoire | Description                                                              |
|------------|---------|-------------|--------------------------------------------------------------------------|
| `authorId` | integer | non         | Ne garde que les livres de cet auteur                                    |
| `genre`    | string  | non         | Ne garde que les livres de ce genre                                      |
| `title`    | string  | non         | Ne garde que les livres dont le titre contient ce texte (insensible à la casse) |
| `inStock`  | boolean | non         | `true` : seulement les livres avec `stock > 0` ; `false` : seulement les livres épuisés |
| `maxPrice` | number  | non         | Ne garde que les livres dont le prix est inférieur ou égal à cette valeur |

**En-têtes de requête optionnels :** `If-Modified-Since`

**Réponses**

| Code | Cas                                                                   |
|------|-----------------------------------------------------------------------|
| 200  | Liste des livres (éventuellement vide)                                |
| 304  | La collection n'a pas changé                                          |
| 400  | Valeur de `authorId`, `genre`, `inStock` ou `maxPrice` invalide       |

**Exemple**

```http
GET /books?authorId=1&inStock=true HTTP/1.1
```

```http
HTTP/1.1 200 OK
Content-Type: application/json
Last-Modified: Tue, 08 Dec 2026 13:30:00 GMT
```

```json
[
  {
    "id": 1,
    "isbn": "9782877068161",
    "title": "La Vérité sur l'affaire Harry Quebert",
    "authorId": 1,
    "genre": "CRIME",
    "publicationYear": 2012,
    "price": 29.90,
    "stock": 12
  }
]
```

```http
GET /books?maxPrice=cher HTTP/1.1
```

```http
HTTP/1.1 400 Bad Request
Content-Type: application/json
```

```json
{
  "title": "Invalid maxPrice: cher",
  "status": 400,
  "type": "https://javalin.io/documentation#badrequestresponse",
  "details": {}
}
```

---

### Obtenir un livre

```
GET /books/{id}
```

**Paramètres de chemin (path)**

| Nom  | Type    | Description          |
|------|---------|----------------------|
| `id` | integer | Identifiant du livre |

**En-têtes de requête optionnels :** `If-Modified-Since`

**Réponses**

| Code | Cas                         |
|------|-----------------------------|
| 200  | Le livre                    |
| 304  | Le livre n'a pas changé     |
| 400  | `id` n'est pas un entier    |
| 404  | Aucun livre avec cet `id`   |

**Exemple**

```http
GET /books/1 HTTP/1.1
```

```http
HTTP/1.1 200 OK
Content-Type: application/json
Last-Modified: Tue, 08 Dec 2026 13:30:00 GMT
```

```json
{
  "id": 1,
  "isbn": "9782877068161",
  "title": "La Vérité sur l'affaire Harry Quebert",
  "authorId": 1,
  "genre": "CRIME",
  "publicationYear": 2012,
  "price": 29.90,
  "stock": 12
}
```

```http
GET /books/1 HTTP/1.1
If-Modified-Since: Tue, 08 Dec 2026 13:30:00 GMT
```

```http
HTTP/1.1 304 Not Modified
Last-Modified: Tue, 08 Dec 2026 13:30:00 GMT
```

```http
GET /books/99 HTTP/1.1
```

```http
HTTP/1.1 404 Not Found
Content-Type: application/json
```

```json
{
  "title": "Book not found",
  "status": 404,
  "type": "https://javalin.io/documentation#notfoundresponse",
  "details": {}
}
```

---

### Créer un livre

```
POST /books
```

**Corps de la requête (body)**

| Champ             | Type    | Obligatoire |
|-------------------|---------|-------------|
| `isbn`            | string  | oui         |
| `title`           | string  | oui         |
| `authorId`        | integer | oui         |
| `genre`           | string  | oui         |
| `publicationYear` | integer | non         |
| `price`           | number  | oui         |
| `stock`           | integer | oui         |

**Réponses**

| Code | Cas                                                                         |
|------|-----------------------------------------------------------------------------|
| 201  | Livre créé ; en-têtes `Location` et `Last-Modified`                         |
| 400  | JSON invalide, champ manquant ou invalide (ISBN, prix, stock…), `authorId` inexistant |
| 409  | `isbn` déjà utilisé par un autre livre                                      |

**Exemple**

```http
POST /books HTTP/1.1
Content-Type: application/json
```

```json
{
  "isbn": "978-2-07-041239-6",
  "title": "Les Années",
  "authorId": 2,
  "genre": "NOVEL",
  "publicationYear": 2008,
  "price": 14.50,
  "stock": 5
}
```

```http
HTTP/1.1 201 Created
Content-Type: application/json
Location: /books/2
Last-Modified: Tue, 08 Dec 2026 13:35:00 GMT
```

```json
{
  "id": 2,
  "isbn": "9782070412396",
  "title": "Les Années",
  "authorId": 2,
  "genre": "NOVEL",
  "publicationYear": 2008,
  "price": 14.50,
  "stock": 5
}
```

ISBN déjà utilisé :

```http
POST /books HTTP/1.1
Content-Type: application/json
```

```json
{
  "isbn": "9782877068161",
  "title": "Harry Quebert (poche)",
  "authorId": 1,
  "genre": "CRIME",
  "price": 12.00,
  "stock": 3
}
```

```http
HTTP/1.1 409 Conflict
Content-Type: application/json
```

```json
{
  "title": "ISBN already used: 9782877068161",
  "status": 409,
  "type": "https://javalin.io/documentation#conflictresponse",
  "details": {}
}
```

Auteur inexistant :

```http
POST /books HTTP/1.1
Content-Type: application/json
```

```json
{
  "isbn": "9780000000002",
  "title": "Livre fantôme",
  "authorId": 42,
  "genre": "NOVEL",
  "price": 20.00,
  "stock": 1
}
```

```http
HTTP/1.1 400 Bad Request
Content-Type: application/json
```

```json
{
  "title": "Unknown author: 42",
  "status": 400,
  "type": "https://javalin.io/documentation#badrequestresponse",
  "details": {}
}
```

Stock négatif :

```http
POST /books HTTP/1.1
Content-Type: application/json
```

```json
{
  "isbn": "9782070412396",
  "title": "Les Années",
  "authorId": 2,
  "genre": "NOVEL",
  "price": 14.50,
  "stock": -3
}
```

```http
HTTP/1.1 400 Bad Request
Content-Type: application/json
```

```json
{
  "title": "Invalid stock: -3 (must be >= 0)",
  "status": 400,
  "type": "https://javalin.io/documentation#badrequestresponse",
  "details": {}
}
```

---

### Modifier un livre

```
PUT /books/{id}
```

Remplace entièrement le livre : tous les champs obligatoires doivent être fournis (un `publicationYear` absent est remis à `null`). C'est aussi par cet endpoint qu'on met à jour le prix ou le stock (réassort, vente).

**Paramètres de chemin (path)**

| Nom  | Type    | Description          |
|------|---------|----------------------|
| `id` | integer | Identifiant du livre |

**En-têtes de requête optionnels :** `If-Unmodified-Since`

**Corps de la requête (body)** : mêmes champs que pour la création.

**Réponses**

| Code | Cas                                                                              |
|------|----------------------------------------------------------------------------------|
| 200  | Livre modifié ; en-tête `Last-Modified` mis à jour                               |
| 400  | `id` invalide, JSON invalide, champ manquant ou invalide, `authorId` inexistant  |
| 404  | Aucun livre avec cet `id`                                                        |
| 409  | `isbn` déjà utilisé par un **autre** livre                                       |
| 412  | Le livre a été modifié depuis `If-Unmodified-Since`                              |

**Exemple** (réassort : le stock passe de 5 à 20)

```http
PUT /books/2 HTTP/1.1
Content-Type: application/json
If-Unmodified-Since: Tue, 08 Dec 2026 13:35:00 GMT
```

```json
{
  "isbn": "9782070412396",
  "title": "Les Années",
  "authorId": 2,
  "genre": "NOVEL",
  "publicationYear": 2008,
  "price": 14.50,
  "stock": 20
}
```

```http
HTTP/1.1 200 OK
Content-Type: application/json
Last-Modified: Tue, 08 Dec 2026 13:40:00 GMT
```

```json
{
  "id": 2,
  "isbn": "9782070412396",
  "title": "Les Années",
  "authorId": 2,
  "genre": "NOVEL",
  "publicationYear": 2008,
  "price": 14.50,
  "stock": 20
}
```

Modification concurrente (deux vendeurs modifient le stock en même temps ; le second a une version périmée) :

```http
PUT /books/2 HTTP/1.1
Content-Type: application/json
If-Unmodified-Since: Tue, 08 Dec 2026 13:35:00 GMT
```

```http
HTTP/1.1 412 Precondition Failed
Content-Type: application/json
```

```json
{
  "title": "Book has been modified since Tue, 08 Dec 2026 13:35:00 GMT",
  "status": 412,
  "type": "https://javalin.io/documentation#preconditionfailedresponse",
  "details": {}
}
```

---

### Supprimer un livre

```
DELETE /books/{id}
```

**Paramètres de chemin (path)**

| Nom  | Type    | Description          |
|------|---------|----------------------|
| `id` | integer | Identifiant du livre |

**En-têtes de requête optionnels :** `If-Unmodified-Since`

**Réponses**

| Code | Cas                                                 |
|------|-----------------------------------------------------|
| 204  | Livre supprimé (corps vide)                         |
| 400  | `id` n'est pas un entier                            |
| 404  | Aucun livre avec cet `id`                           |
| 412  | Le livre a été modifié depuis `If-Unmodified-Since` |

**Exemple**

```http
DELETE /books/2 HTTP/1.1
```

```http
HTTP/1.1 204 No Content
```

```http
DELETE /books/2 HTTP/1.1
```

```http
HTTP/1.1 404 Not Found
Content-Type: application/json
```

```json
{
  "title": "Book not found",
  "status": 404,
  "type": "https://javalin.io/documentation#notfoundresponse",
  "details": {}
}
```
