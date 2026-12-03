# Spécification Technique : Calcul et Affichage de l'Attribut "Fatigue"

Cette spécification décrit l'intégration de l'attribut dérivé **Fatigue** au sein de l'application Voyageur, comprenant sa règle de calcul algorithmique et ses exigences d'affichage dans l'interface utilisateur.

---

## 1. Règle de Calcul de la Fatigue

La fatigue est un attribut secondaire entièrement déterminé à partir de la valeur d'**Endurance** actuelle du personnage. Elle est représentée sous la forme de 2 groupes de 3 chiffres (soit 6 positions au total). La somme de ces 6 chiffres est rigoureusement égale à la valeur de l'Endurance.

### Algorithme de calcul

1. **Calcul de la base ($C$)** : 
   Diviser l'Endurance par 6 et conserver la partie entière. Cette valeur constitue la valeur initiale de chacune des 6 positions.
   $$\text{Base } C = \lfloor \text{Endurance} / 6 \rfloor$$

2. **Calcul du reste ($R$)** : 
   Déterminer le reste de la division entière.
   $$\text{Reste } R = \text{Endurance} \pmod 6$$

3. **Distribution du reste** : 
   Si $R > 0$, ajouter $+1$ à certaines positions de la grille en suivant scrupuleusement l'ordre de priorité ci-dessous (jusqu'à épuisement de $R$) :
   * **Étape 1 (+1 si $R \ge 1$)** : Position 6 (Dernier chiffre du Groupe 2)
   * **Étape 2 (+1 si $R \ge 2$)** : Position 3 (Dernier chiffre du Groupe 1)
   * **Étape 3 (+1 si $R \ge 3$)** : Position 5 (Deuxième chiffre du Groupe 2)
   * **Étape 4 (+1 si $R \ge 4$)** : Position 2 (Deuxième chiffre du Groupe 1)
   * **Étape 5 (+1 si $R \ge 5$)** : Position 4 (Premier chiffre du Groupe 2)
   *(Note : La position 1, soit le premier chiffre du Groupe 1, ne reçoit jamais de bonus car $R$ est strictement inférieur à 6).*

### Exemples de validation

* **Endurance = 17** : $C = 2, R = 5 \rightarrow$ Application du reste aux positions 6, 3, 5, 2, 4 $\rightarrow$ **`2/3/3 3/3/3`**
* **Endurance = 18** : $C = 3, R = 0 \rightarrow$ Aucune application de reste $\rightarrow$ **`3/3/3 3/3/3`**
* **Endurance = 21** : $C = 3, R = 3 \rightarrow$ Application du reste aux positions 6, 3, 5 $\rightarrow$ **`3/3/4 3/4/4`**
* **Endurance = 23** : $C = 3, R = 5 \rightarrow$ Application du reste aux positions 6, 3, 5, 2, 4 $\rightarrow$ **`3/4/4 4/4/4`**
* **Endurance = 29** : $C = 4, R = 5 \rightarrow$ Application du reste aux positions 6, 3, 5, 2, 4 $\rightarrow$ **`4/5/5 5/5/5`**

---

## 2. Spécifications de l'Interface Utilisateur (UI)

### Emplacement dans l'écran
Le bloc Fatigue doit être intégré directement dans la vue des attributs du personnage, positionné verticalement **juste en dessous** de la ligne d'affichage existante :
`"+Dom ... Enc."`

### Formatage et Style Graphique
L'affichage doit respecter une charte graphique stricte basée sur l'alternance de couleurs (Bleu/Rouge) pour dissocier les éléments structurels des valeurs dynamiques. 

Le format attendu est : **`Fatigue a/b/c x/y/z`**

Les règles de coloration à appliquer sont les suivantes :
* **En BLEU** (`#0000FF` ou la couleur primaire Blue de l'application) :
  * Le libellé `"Fatigue "` (espace inclus après le mot).
  * Les caractères de séparation `"/"` (les 4 slashs présents dans la ligne).
* **En ROUGE** (`#FF0000` ou la couleur d'alerte/secondaire Red de l'application) :
  * Les valeurs numériques individuelles calculées : `a`, `b`, `c` (Groupe 1) et `x`, `y`, `z` (Groupe 2).
  * L'espace de séparation entre le Groupe 1 et le Groupe 2.

### Exemple de rendu textuel stylisé
<span style="color:blue">Fatigue </span><span style="color:red">3</span><span style="color:blue">/</span><span style="color:red">4</span><span style="color:blue">/</span><span style="color:red">4</span><span style="color:red"> </span><span style="color:red">4</span><span style="color:blue">/</span><span style="color:red">4</span><span style="color:blue">/</span><span style="color:red">4</span>

---

## 3. Contraintes d'Implémentation

* **Réactivité** : Le calcul de la Fatigue doit être réévalué de manière automatique à chaque modification de la valeur de l'Endurance du personnage.
* **Structure UI** : Utiliser un composant textuel enrichi (ex: `SpannableString` sous Android natif, ou des éléments `Text` imbriqués avec des styles de couleur différents en approche déclarative type Jetpack Compose / Flutter) afin d'éviter tout décalage visuel et de garantir un alignement parfait sous la ligne `"+Dom ... Enc."`.