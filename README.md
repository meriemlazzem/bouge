# BOUGE — Bouge. Joue. Défie.

Application Android (Java + XML) : organise des matchs de sport, relève des défis avec timer, grimpe au classement.

## Mise en route (5 minutes)

1. **Android Studio** > *Open* > choisir le dossier `Bouge`. Laisser Gradle se synchroniser (il génère le wrapper tout seul).
2. **Firebase** (https://console.firebase.google.com) :
   - Créer un projet.
   - Ajouter une application Android avec le package **`com.bouge.app`**.
   - Télécharger `google-services.json` et le placer dans **`app/`** (à côté de `app/build.gradle`).
   - *Authentication* > *Sign-in method* > activer **Email/Mot de passe**.
   - *Firestore Database* > créer en **mode test**.
3. **Index Firestore** : la requête de classement trie par `xp`, aucun index composite n'est nécessaire.
4. Lancer sur un émulateur ou un téléphone.

## Créer un compte Admin
Inscris-toi normalement, puis dans la console Firebase > Firestore > `users` > ton document, change `role` en `ADMIN`.

## Correspondance avec le barème

| Barème | Où dans le code |
|---|---|
| Interfaces + navigation | `MainActivity` (BottomNavigation + 3 fragments), layouts XML |
| Connexion / inscription | `LoginActivity`, `RegisterActivity` |
| Rôles | JOUEUR / ORGANISATEUR (crée des matchs) / ADMIN (supprime tout, voit tous les users) |
| SQLite | `DBHelper` (cache des matchs + historique des défis) |
| Timer | `DefiFragment` (`CountDownTimer`) |
| ProgressBar | joueurs inscrits (`item_match`), timer, objectif du jour, niveau XP |
| Firebase + synchro | `MatchesFragment` (Firestore -> SQLite en temps réel, mode hors ligne, indicateur « en attente ») |
| Profil / préférences | `ProfileFragment`, `SharedPreferences` (XP, série, rôle) |
| Données triées / filtrées | filtre par sport + tri par date, classement par XP |
| Bonus : intents implicites | Appel (`ACTION_DIAL`), partage (`ACTION_SEND`), carte (`geo:`) dans `MatchesFragment` |
| Bonus : GPS | `LocationHelper` (Fused Location), position du match à la création (`CreateMatchActivity`), bouton « Matchs près de moi » avec distance + tri (`MatchesFragment`), ouverture de la carte aux coordonnées exactes |
| Bonus : multimédia | Caméra pour la photo de profil (`ProfileFragment`) |
| Bonus : notifications | `NotificationHelper` (fin de défi) |

## Règles Firestore (mode test, à remplacer avant rendu si tu veux faire propre)
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /{document=**} {
      allow read, write: if request.auth != null;
    }
  }
}
```
