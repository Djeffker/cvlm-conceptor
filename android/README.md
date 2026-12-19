# CVLM Conceptor Android 1.0.0

Application Android (Android 8 minimum) affichant le site CVLM Conceptor officiel. Connexion Internet requise, mises à jour du site automatiques. Sélecteur Android pour importer le CV et la lettre, impression système (Enregistrer au format PDF), sauvegarde des exports via le sélecteur de documents. Aucune permission de stockage globale.

## Compilation avec Android Studio
Décompresser l'archive, ouvrir ce dossier dans Android Studio, choisir JDK 17 et synchroniser Gradle. Installer le SDK Android 35 et les outils de compilation si Android Studio les demande. Choisir Build > Build APK(s). APK de test dans app/build/outputs/apk/debug/app-debug.apk. La signature debug est destinée à l'installation manuelle et non à la distribution Play Store. Sur le téléphone autoriser l'installation depuis l'application qui ouvre le fichier APK si Android le demande.

Avec Gradle 8.9 déjà installé : gradle assembleDebug.
