package com.tourterrain.septante30

data class MeasureItem(
    val id: String,
    var number: Int,
    var category: String,
    var pillar: String,
    var title: String,
    var orangeThreshold: String,
    var redThreshold: String
)

data class DayEntry(
    var actions: Int = 0,
    var constats: Int = 0,
    var manualStatus: String = "AUTO" // AUTO, NONE, ORANGE, RED
)

data class CommentNote(
    val id: String,
    var color: String, // GREEN, YELLOW, ORANGE, RED
    var text: String,
    var time: String
)

data class SheetMeta(
    var poste: String = "",
    var nom: String = "",
    var defaultEmail: String = "",
    var parcours: String = ""
)

data class WeekData(
    val weekKey: String,
    val days: Array<MutableMap<String, DayEntry>> = Array(5) { mutableMapOf() },
    val durationsMin: IntArray = IntArray(5) { 0 },
    val comments: Array<MutableList<CommentNote>> = Array(5) { mutableListOf() }
)

object DefaultCatalog {
    val DAY_NAMES = arrayOf("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi")
    val DAY_SHORT = arrayOf("Lun", "Mar", "Mer", "Jeu", "Ven")
    val CATEGORIES = arrayOf(
        "RESULTATS - BUREAU",
        "INCONTOURNABLES",
        "SPECIFIQUES",
        "VARIABLES"
    )
    val PILLARS = arrayOf("S", "Q", "C", "D", "H", "G")

    fun createDefaultItems(): MutableList<MeasureItem> = mutableListOf(
        MeasureItem("item_1", 1, "RESULTATS - BUREAU", "S", "S : Nb de F0 + F1 + F2 (Résultat Graph 12/31)", "≤ 1", "≥ 3"),
        MeasureItem("item_2", 2, "RESULTATS - BUREAU", "S", "S : Nb d'écart de conditionnement / Boites KLT", "≤ 1", "≥ 2"),
        MeasureItem("item_3", 3, "RESULTATS - BUREAU", "Q", "Q : Nb d'Incident Client Externe, sur la journée passée (ICE)", "", "≥ 1"),
        MeasureItem("item_4", 4, "RESULTATS - BUREAU", "Q", "Q : Nb de transmission en retouche (NRFT)", "≤ 5", "≥ 10"),
        MeasureItem("item_5", 5, "RESULTATS - BUREAU", "Q", "Q : Nb de sécurisation FormelD en cours / KO", "≤ 1", "≥ 2"),
        MeasureItem("item_6", 6, "RESULTATS - BUREAU", "C", "C : Efficience : Nbr moniteur absent", "≤ 1", "≥ 2"),
        MeasureItem("item_7", 7, "RESULTATS - BUREAU", "C", "C : Nb de machine en panne / Taux de panne", "≤ 5", "≥ 10"),
        MeasureItem("item_8", 8, "RESULTATS - BUREAU", "D", "D : Nb écart sur livraison client = Ecart PDP", "", ""),
        MeasureItem("item_9", 9, "RESULTATS - BUREAU", "H", "H : Nb d'irritants, de signaux faibles identifiés (Résultat Graph 12/31)", "≤ 1", "≥ 7"),
        MeasureItem("item_10", 10, "INCONTOURNABLES", "S", "S: Nb d'écarts aux règles de sécurité, règles d'intervention sûreté, confidentialité", "≤ 2", "≥ 7"),
        MeasureItem("item_11", 12, "INCONTOURNABLES", "S", "S: Nb d'écarts 3S PRO (Propre, Rangé, ordonné) (mini 5/tdt)", "≥ 10", "≤ 3"),
        MeasureItem("item_12", 11, "INCONTOURNABLES", "S", "S: Nb d'échanges sécurité d'environ 1' (mini 1/tdt)", "≥ 4", "≤ 1"),
        MeasureItem("item_13", 13, "INCONTOURNABLES", "S", "S: Nb de presqu'accident & situation à risque identifiés lors du Tdt", "≥ 10", "≤ 3"),
        MeasureItem("item_14", 14, "INCONTOURNABLES", "Q", "Q: Nb de bons remplissage de docs (physique, digital) sur 3", "≤ 1", "≤ 1/sem"),
        MeasureItem("item_15", 15, "INCONTOURNABLES", "Q", "Q: Nb d'échanges qualité, délai, environemt d'environ 1' (mini 3/tdt)", "≥ 7", "≤ 1"),
        MeasureItem("item_16", 16, "INCONTOURNABLES", "C", "C: Nb écart au livret d'alignement de la gestion des non conformes (Bac à rebuts)", "≤ 2", "≤ 1"),
        MeasureItem("item_17", 17, "INCONTOURNABLES", "D", "D : Nb d'escalades faites, manquantes, faites en trop", "≤ 1", "≥ 7"),
        MeasureItem("item_18", 18, "INCONTOURNABLES", "D", "D: Nb de points de changement subis (planning, équipe,…)", "≤ 2", "≥ 7"),
        MeasureItem("item_19", 19, "INCONTOURNABLES", "H", "H : Nb de Renforcements positifs, d'encouragements réalisés, reçus, observés lors du tour de terrain", "≥ 10", "≤ 1"),
        MeasureItem("item_20", 20, "INCONTOURNABLES", "H", "H : Nb de conformités (U) au système de management (Agenda, Tdt, Rituels, Tdp 11à12, FMDS…) sur 3 points x 3 exigences", "≥ 10", "≤ 1"),
        MeasureItem("item_21", 22, "SPECIFIQUES", "S", "Sécurité : Nombre d écarts rencontrés par le cariste", "", ""),
        MeasureItem("item_22", 23, "SPECIFIQUES", "S", "S: Nb d'écarts Zoning", "", ""),
        MeasureItem("item_23", 21, "SPECIFIQUES", "S", "S: Conformite audit 5S sur 3", "", ""),
        MeasureItem("item_24", 24, "SPECIFIQUES", "S", "S: Conformite Safety tour sur 3", "", ""),
        MeasureItem("item_25", 26, "SPECIFIQUES", "Q", "Q: Conformité tableau Kamishibai / TPM sur 3", "", ""),
        MeasureItem("item_26", 25, "SPECIFIQUES", "Q", "Q: Conformite ATS sur 3", "", ""),
        MeasureItem("item_27", 27, "SPECIFIQUES", "S", "Sécurité : Piétons qui ne respectent pas les allées", "", ""),
        MeasureItem("item_28", 28, "SPECIFIQUES", "S", "Sécurité : Téléphone", "", ""),
        MeasureItem("item_29", 29, "SPECIFIQUES", "S", "Sécurité : Pas de port du gilet en zone log", "", ""),
        MeasureItem("item_30", 30, "SPECIFIQUES", "S", "Sécurité : Conformité des engins", "", ""),
        MeasureItem("item_31", 31, "SPECIFIQUES", "S", "Sécurité : Etat de l engin", "≥ 2", "≤ 1/mois"),
        MeasureItem("item_32", 32, "SPECIFIQUES", "C", "C: Nb d'écarts environnementaux détectés (lumière, énergie, fuites, trie selectif…)", "≤ 1", "≥ 5"),
        MeasureItem("item_33", 33, "SPECIFIQUES", "S", "Sécurité : Propreté du chariot", "", ""),
        MeasureItem("item_34", 34, "SPECIFIQUES", "H", "H : Conformite plan de formation sur 3", "", ""),
        MeasureItem("item_35", 35, "SPECIFIQUES", "S", "Sécurité : Choc chariot", "", ""),
        MeasureItem("item_36", 36, "SPECIFIQUES", "S", "Sécurité : Anomalie de rangements, stabilité du gerbage", "", ""),
        MeasureItem("item_37", 37, "VARIABLES", "S", "Sécurité : Etat des chariots de livraison", "", ""),
        MeasureItem("item_38", 38, "VARIABLES", "Q", "Qualité : Nombre d erreurs d identification d US", "", ""),
        MeasureItem("item_39", 39, "VARIABLES", "Q", "Qualité : Nombre d écart inventaire / écart de stock", "", ""),
        MeasureItem("item_40", 40, "VARIABLES", "Q", "Qualité : Nombre d erreurs de préparation interne", "", "")
    )
}
