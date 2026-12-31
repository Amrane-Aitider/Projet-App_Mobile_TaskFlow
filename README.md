# \# TaskFlow — Application mobile de gestion de projets et tâches

# 

# \## Présentation

# 

# TaskFlow est une application mobile Android permettant aux utilisateurs d'organiser leurs projets, de gérer leurs tâches et de suivre leur progression.

# 

# Ce projet a été réalisé dans le cadre du module de développement mobile.

# 

# \## Fonctionnalités

# 

# \- Inscription et authentification des utilisateurs.

# \- Gestion des sessions.

# \- Création, consultation, modification et suppression des projets.

# \- Gestion complète des tâches.

# \- Gestion locale des participants aux projets.

# \- Gestion des priorités et des dates d'échéance.

# \- Suivi des statuts : TODO, DOING et DONE.

# \- Ajout et suppression des commentaires.

# \- Tableau de bord dynamique.

# \- Notifications et rappels programmés.

# \- Partage des tâches via les applications Android.

# \- Importation de tâches depuis une API REST.

# \- Stockage persistant des données avec SQLite.

# 

# \## Technologies utilisées

# 

# | Technologie | Utilisation |

# |---|---|

# | Java | Logique métier |

# | XML | Interfaces graphiques |

# | Android Studio | Environnement de développement |

# | SQLite | Base de données locale |

# | SharedPreferences | Gestion des sessions |

# | PBKDF2 | Sécurisation des mots de passe |

# | API REST / JSON | Importation des tâches |

# | AlarmManager | Programmation des rappels |

# | BroadcastReceiver | Réception des rappels |

# | ExecutorService | Traitements en arrière-plan |

# | Git et GitHub | Gestion des versions |

# 

# \## Architecture de l'application

# 

# L'application repose sur des Activities Android, des classes modèles et une couche d'accès aux données.

# 

# | Fichier | Responsabilité |

# |---|---|

# | MainActivity.java | Point d'entrée |

# | LoginActivity.java | Authentification |

# | RegisterActivity.java | Inscription |

# | DashboardActivity.java | Statistiques et navigation |

# | ProjectsActivity.java | Gestion des projets et participants |

# | TasksActivity.java | Gestion des tâches |

# | TaskDetailActivity.java | Détails, commentaires et rappels |

# | DatabaseHelper.java | Gestion de SQLite |

# | SessionManager.java | Gestion de la session |

# | PasswordUtils.java | Sécurisation des mots de passe |

# | ApiService.java | Communication avec l'API REST |

# | ReminderHelper.java | Gestion des rappels |

# | ReminderReceiver.java | Affichage des notifications |

# 

# \## Base de données

# 

# La base de données locale taskflow.db contient cinq tables :

# 

# \- users : comptes utilisateurs.

# \- projects : projets associés aux utilisateurs.

# \- tasks : tâches associées aux projets.

# \- members : participants associés aux projets.

# \- comments : commentaires associés aux tâches.

# 

# Les relations sont gérées par des clés étrangères avec suppression en cascade.

# 

# \## Installation

# 

# 1\. Cloner le dépôt GitHub.

# 2\. Ouvrir le projet dans Android Studio.

# 3\. Synchroniser les dépendances Gradle.

# 4\. Démarrer un émulateur Android ou connecter un appareil physique.

# 5\. Exécuter l'application avec le bouton Run.

# 

# \## Compilation

# 

# Sous Windows :

# 

# ```bash

# gradlew.bat assembleDebug

# ```

# 

# L'APK est généré dans :

# 

# `app/build/outputs/apk/debug/app-debug.apk`

# 

# \## Limites actuelles

# 

# Les données sont stockées localement avec SQLite. Les participants représentent des personnes associées aux projets et ne disposent pas d'un accès collaboratif à ceux-ci.

# 

# L'application ne nécessite pas de serveur pour ses fonctionnalités principales. Une connexion Internet est nécessaire pour l'importation depuis l'API REST.

# 

# \## Réalisé par

# 

# \- Imrane Aitider

# \- Zakaria El Houach

# 

# \*\*Module :\*\* Développement mobile

# 

# \*\*Encadrante :\*\* Mme OUSSAHI Salma

