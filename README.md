# Expense Tracker

**Application Android qui suit les revenus, les dépenses et les budgets du mois. Elle garde toutes les données sur le téléphone et fonctionne sans Internet.**

Projet du cours de développement mobile (LSI3), écrit en Java avec des layouts XML et une base SQLite.

![Langage : Java 11](https://img.shields.io/badge/Langage-Java_11-22C55E?style=flat)
![Android : minSdk 24](https://img.shields.io/badge/Android-minSdk_24-22C55E?style=flat)
![Stockage : SQLite](https://img.shields.io/badge/Stockage-SQLite-22C55E?style=flat)

[Fonctionnalités](#fonctionnalités) · [Fonctionnement](#fonctionnement) · [Base de données](#base-de-données) · [Technologies](#technologies) · [Lancer le projet](#lancer-le-projet) · [Tests](#tests) · [Auteurs et licence](#auteurs-et-licence)

## Fonctionnalités

L'application a cinq onglets dans une barre de navigation en bas : Accueil, Transactions, Stats, Budgets et Réglages. Un sixième écran sert à ajouter ou à modifier une transaction. L'interface est en français, avec un thème sombre (Material 3).

| Écran | Ce qu'il fait |
|:--|:--|
| Accueil (`DashboardActivity`) | Montre le solde (revenus moins dépenses, en rouge s'il est négatif), le total des revenus, le total des dépenses et le résumé du mois en cours. Propose les boutons **+ Revenu** et **+ Dépense**. Liste les 5 dernières transactions. |
| Transactions (`TransactionActivity`) | Liste toutes les transactions, de la plus récente à la plus ancienne. Cherche dans la description. Filtre par type (Tous, Revenus, Dépenses) et par catégorie. Un appui ouvre la modification. Un appui long supprime la transaction, avec une confirmation si l'option des réglages est active. |
| Ajout et modification (`AddEditTransactionActivity`) | Prend le type, la catégorie, le montant, la date (sélecteur, jour du jour par défaut) et la description. Le montant accepte la virgule et le point, doit être positif, ne dépasse pas 1 milliard et s'arrondit au centime. La description fait 100 caractères au maximum. Les erreurs s'affichent sous les champs. |
| Stats (`StatisticsActivity`) | Choisit un mois avec les flèches. Montre les revenus, les dépenses, l'épargne et le pourcentage des revenus gardés. Dessine un anneau des dépenses par catégorie avec sa légende (`PieChartView`), puis des barres de revenus et de dépenses pour les 6 mois qui finissent au mois choisi (`BarChartView`). |
| Budgets (`BudgetActivity`) | Crée un budget général (toutes les dépenses du mois) ou un budget par catégorie de dépense. Refuse un deuxième budget pour la même catégorie et le même mois. Montre le montant dépensé, la limite, le pourcentage utilisé et le reste ou le dépassement. La barre passe à l'ambre à partir du seuil des réglages, puis au rouge avec « Budget dépassé ! » à partir de 100 %. La modification change seulement la limite. La suppression garde les transactions. |
| Réglages (`SettingsActivity`) | Change la devise (TND par défaut, EUR, USD, MAD ou DZD), le seuil d'alerte des budgets (50, 70, 80 par défaut ou 90 %) et la confirmation avant suppression (activée par défaut). Affiche le nombre de transactions et la version. Le bouton **Effacer toutes les données** supprime les transactions et les budgets. Les catégories prédéfinies restent. |

La devise change seulement le texte : l'application ne convertit aucun montant.

L'application garde ses données dans une base SQLite sur le téléphone. Le code ne contient aucun appel réseau, et le manifeste ne déclare aucune permission. Le manifeste garde `allowBackup="true"`, la valeur par défaut d'Android : la sauvegarde automatique du système peut donc copier la base si l'utilisateur l'active.

## Fonctionnement

```mermaid
flowchart LR
    XML["Layouts XML (res/layout)"] -->|"chargés par"| ACT["Activités (6 écrans)"]
    ACT --> ADP["Adapters : TransactionAdapter, BudgetAdapter"]
    ACT --> VIEWS["Vues personnalisées : PieChartView, BarChartView"]
    ACT --> UTILS["Utils : Formatter, MonthSelector, InsetsHelper"]
    ACT --> PREFS["Prefs"]
    ACT -->|"requêtes"| DBH["DatabaseHelper (SQLiteOpenHelper)"]
    PREFS --> SP[("SharedPreferences : expense_tracker_prefs")]
    DBH --> SQLITE[("SQLite : expense_tracker.db")]
```

1. Au lancement, Android ouvre `DashboardActivity`. C'est la seule activité qui porte le filtre LAUNCHER dans le manifeste.
2. Chaque activité charge son layout XML. Les cinq écrans à onglets héritent de `BaseNavActivity`, qui gère la barre du bas : un onglet remplace l'onglet précédent, et le bouton retour ramène à l'Accueil.
3. L'activité demande ses données à `DatabaseHelper`, un singleton. Il contient toutes les requêtes. Les écrans n'écrivent aucun SQL, et les valeurs saisies passent par des paramètres `?`. Il renvoie des objets du paquet `models` : `Transaction`, `Category`, `Budget` et `CategoryTotal`.
4. L'activité donne les listes aux adapters, qui remplissent les `RecyclerView`. Elle donne les chiffres aux vues `PieChartView` et `BarChartView`, qui dessinent avec `Canvas`. L'application n'utilise aucune bibliothèque de graphiques.
5. `Prefs` lit et écrit les trois réglages (devise, seuil d'alerte, confirmation avant suppression) dans `SharedPreferences`. Ils restent hors de SQLite.
6. Chaque écran principal recharge ses données dans `onResume()`. Les chiffres suivent donc toujours la base.

## Base de données

Le fichier de la base s'appelle `expense_tracker.db`. Sa version actuelle est 1 (`DATABASE_VERSION`). `DatabaseHelper` crée les tables, ajoute les catégories de départ et active les clés étrangères dans `onConfigure()`.

### Table `categories`

| Colonne | Type | Remarque |
|:--|:--|:--|
| `id` | INTEGER | Clé primaire, AUTOINCREMENT |
| `name` | TEXT | NOT NULL |
| `type` | TEXT | NOT NULL. `EXPENSE` (dépense) ou `INCOME` (revenu) |

### Table `transactions`

| Colonne | Type | Remarque |
|:--|:--|:--|
| `id` | INTEGER | Clé primaire, AUTOINCREMENT |
| `amount` | REAL | NOT NULL, `CHECK (amount > 0)`. Le montant reste positif, le type dit s'il s'agit d'un revenu ou d'une dépense |
| `type` | TEXT | NOT NULL. `EXPENSE` ou `INCOME` |
| `category_id` | INTEGER | NOT NULL, clé étrangère vers `categories(id)` |
| `date` | TEXT | NOT NULL. Format `yyyy-MM-dd`, par exemple `2026-12-08` |
| `description` | TEXT | NOT NULL |

L'index `idx_transactions_date` accélère les recherches par date (statistiques et budgets).

### Table `budgets`

| Colonne | Type | Remarque |
|:--|:--|:--|
| `id` | INTEGER | Clé primaire, AUTOINCREMENT |
| `category_id` | INTEGER | Clé étrangère vers `categories(id)`. `NULL` veut dire budget général |
| `amount` | REAL | NOT NULL, `CHECK (amount > 0)`. Limite mensuelle |
| `month` | INTEGER | NOT NULL. Mois, de 1 à 12 |
| `year` | INTEGER | NOT NULL |

La table ne garde pas le montant dépensé : l'application le calcule avec la somme des dépenses du mois. La règle « un seul budget par catégorie et par mois » vit dans le code Java (`budgetExists`), et aucune contrainte SQL ne la vérifie.

### Catégories de départ

`DatabaseHelper` ajoute 13 catégories à la création de la base.

| Type | Catégories |
|:--|:--|
| Dépenses (`EXPENSE`), 8 | Alimentation, Transport, Shopping, Loisirs, Santé, Éducation, Factures, Autre |
| Revenus (`INCOME`), 5 | Salaire, Freelance, Bourse, Cadeaux, Autre |

La catégorie « Autre » existe deux fois : une pour les dépenses, une pour les revenus.

### Changer la structure

Pour changer les tables, on augmente `DATABASE_VERSION` et on ajoute un `case` dans `onUpgrade()` avec un `ALTER TABLE`, sans `break` : un téléphone qui a une ancienne version applique toutes les étapes dans l'ordre et garde ses données. Aujourd'hui, `onUpgrade()` ne migre rien, car la version 1 est la seule.

## Technologies

| Élément | Valeur |
|:--|:--|
| Langage | Java 11 |
| Interface | Layouts XML et Material Components |
| Base de données | SQLite, avec `SQLiteOpenHelper` |
| Réglages | `SharedPreferences` |
| Graphiques | Vues personnalisées qui dessinent avec `Canvas` |
| Identifiant de l'application | `com.example.expensetracker`, version 1.0 |
| `minSdk` | 24 (Android 7.0) |
| `compileSdk` et `targetSdk` | 37 |
| Plugin Android Gradle (AGP) | 9.4.1 |
| Gradle (wrapper) | 9.6.0 |
| `androidx.appcompat:appcompat` | 1.8.0 |
| `com.google.android.material:material` | 1.14.0 |
| `androidx.recyclerview:recyclerview` | 1.4.0 |

Les versions viennent de `gradle/libs.versions.toml`. Les bibliothèques de test sont dans la section [Tests](#tests).

## Lancer le projet

Il faut Android Studio, une connexion Internet pour la première synchronisation (Gradle 9.6.0 et les bibliothèques se téléchargent) et un émulateur ou un téléphone sous Android 7.0 ou plus récent. Le projet n'a besoin d'aucun compte, d'aucune clé et d'aucune variable d'environnement.

1. Clonez le dépôt :

   ```bash
   git clone https://github.com/mohamedyaakoubi/Mohamed_Yakoubi_Wael_Riahi_LSI3_Expense_Tracker.git
   ```

2. Dans Android Studio, choisissez **File > Open**, puis le dossier cloné (celui qui contient `settings.gradle.kts`).
3. Laissez Gradle se synchroniser. Android Studio écrit alors `local.properties`, qui contient le chemin du SDK Android. Ce fichier est propre à chaque PC, et Git l'ignore.
4. Si Android Studio le demande, installez **Android SDK Platform 37** avec **Tools > SDK Manager**.
5. Choisissez un émulateur (**Device Manager**) ou branchez un téléphone avec le débogage USB. Cliquez sur **Run**.

Depuis un terminal, placez-vous à la racine du projet. Gradle a besoin d'un JDK. Sous Windows, remplacez `./gradlew` par `gradlew.bat`.

| Commande | Ce qu'elle fait |
|:--|:--|
| `./gradlew assembleDebug` | Compile l'application et produit l'APK de debug (`app/build/outputs/apk/debug/app-debug.apk`) |
| `./gradlew testDebugUnitTest` | Lance les 17 tests automatiques sur le PC |

## Tests

État mesuré le 8 décembre 2026 :

- 17 tests sur 17 réussissent avec `gradlew testDebugUnitTest` : 10 dans `DatabaseHelperTest` et 7 dans `AppFlowTest`.
- `gradlew assembleDebug` réussit.
- Android Lint trouve 0 erreur et 11 avertissements.
- L'application n'a pas encore tourné sur un émulateur ni sur un téléphone.

Le dossier `app/src/test` contient deux classes de test, et `TestDb` remet le singleton de la base à zéro entre deux tests.

| Classe | Tests | Ce qu'elle vérifie |
|:--|:--|:--|
| `DatabaseHelperTest` | 10 | La base SQLite : catégories de départ, base vide, ajout, lecture, modification et suppression, totaux par mois, recherche et filtres, dépenses par catégorie, budgets, refus d'un montant négatif, effacement des données, données gardées après la réouverture |
| `AppFlowTest` | 7 | Les écrans : ouverture des six écrans sur une base vide, ajout d'un revenu, saisie invalide refusée, modification et suppression, recherche et filtre par type, statistiques et budgets, barre de navigation |

Les tests utilisent JUnit 4.13.2, Robolectric 4.18.1, `androidx.test:core` 1.7.0 et `androidx.test.ext:junit` 1.3.0. Robolectric exécute le code Android sur le PC, sans émulateur. Il simule Android 16 (API 36), réglage du fichier `app/src/test/resources/robolectric.properties`. À la première exécution, il télécharge les fichiers d'Android 16 : il faut donc Internet à ce moment.

Dans Android Studio, un clic droit sur le dossier `app/src/test`, puis **Run**, lance aussi les tests.

## Auteurs et licence

Mohamed Yakoubi et Wael Riahi, LSI3, cours de développement mobile, 2026-2027.

Projet universitaire. Tous droits réservés.

Dernière mise à jour du README : 2026-12-08.
