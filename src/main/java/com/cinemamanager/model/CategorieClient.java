package com.cinemamanager.model;
/** Catégories de clientèle et règles de détermination du cahier des charges. */
public enum CategorieClient {
    ENFANT, ETUDIANT, ADULTE, SENIOR;

    public static CategorieClient determiner(int age, boolean justificatifEtudiantValide) {
        if (age < 0 || age > 120) throw new IllegalArgumentException("L'âge doit être compris entre 0 et 120 ans.");
        if (age <= 12) return ENFANT;
        if (age >= 60) return SENIOR;
        return justificatifEtudiantValide ? ETUDIANT : ADULTE;
    }
}
