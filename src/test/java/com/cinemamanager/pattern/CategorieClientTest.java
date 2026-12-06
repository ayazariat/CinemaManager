package com.cinemamanager.pattern;

import com.cinemamanager.model.CategorieClient;
import com.cinemamanager.model.Client;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CategorieClientTest {
    @Test void determineAutomatiquementLaCategorieSelonAgeEtJustificatif() {
        assertEquals(CategorieClient.ENFANT, CategorieClient.determiner(12, true));
        assertEquals(CategorieClient.ADULTE, CategorieClient.determiner(13, false));
        assertEquals(CategorieClient.ETUDIANT, CategorieClient.determiner(13, true));
        assertEquals(CategorieClient.SENIOR, CategorieClient.determiner(60, true));
    }

    @Test void valideAgeEtProfilClient() {
        assertThrows(IllegalArgumentException.class, () -> CategorieClient.determiner(-1, false));
        assertThrows(IllegalArgumentException.class, () -> CategorieClient.determiner(121, false));
        assertThrows(IllegalArgumentException.class, () -> new Client("A", "invalid", 18, false));
        assertThrows(IllegalArgumentException.class, () -> new Client("A", "a@example.test", -1, false));
    }
}
