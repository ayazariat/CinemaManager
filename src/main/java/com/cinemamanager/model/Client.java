package com.cinemamanager.model;

import jakarta.persistence.*;
import java.util.Locale;
import java.util.Objects;

/** Profil client persistant; la catégorie est toujours déduite par le domaine. */
@Entity
@Table(name = "clients")
public class Client {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 100) private String nom;
    @Column(nullable = false, length = 180) private String email;
    @Column(nullable = false) private int age;
    @Column(name = "student_proof_valid", nullable = false) private boolean justificatifEtudiantValide;
    @Enumerated(EnumType.STRING) @Column(length = 16) private CategorieClient categorie;

    protected Client() { }

    public Client(String nom, String email, int age, boolean justificatifEtudiantValide) {
        mettreAJourProfil(nom, email, age, justificatifEtudiantValide);
    }

    public Client(Long id, String nom, String email, int age, CategorieClient categorie) {
        this(nom, email, age, categorie == CategorieClient.ETUDIANT);
        this.id = id;
    }

    public void mettreAJourProfil(String nom, String email, int age, boolean justificatifEtudiantValide) {
        if (nom == null || nom.isBlank()) throw new IllegalArgumentException("Le nom du client est obligatoire.");
        if (email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw new IllegalArgumentException("L'adresse e-mail du client est invalide.");
        if (age < 0 || age > 120) throw new IllegalArgumentException("L'âge doit être compris entre 0 et 120 ans.");
        this.nom = nom.trim();
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.age = age;
        this.justificatifEtudiantValide = justificatifEtudiantValide;
        this.categorie = CategorieClient.determiner(age, justificatifEtudiantValide);
    }

    public Long id() { return id; }
    public String nom() { return nom; }
    public String email() { return email; }
    public int age() { return age; }
    public boolean justificatifEtudiantValide() { return justificatifEtudiantValide; }
    public CategorieClient categorie() { return categorie == null ? CategorieClient.determiner(age, justificatifEtudiantValide) : categorie; }
    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getEmail() { return email; }
    public int getAge() { return age; }
    public boolean isJustificatifEtudiantValide() { return justificatifEtudiantValide; }
    public CategorieClient getCategorie() { return categorie(); }
}
