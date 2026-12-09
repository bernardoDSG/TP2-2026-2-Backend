package br.unitins.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class AuthResourceTest {

    @Test
    void removesRepeatedGivenAndFamilyNames() {
        assertEquals(
                "Administrador",
                AuthResource.normalizeDisplayName(
                        "Administrador Administrador",
                        "Administrador",
                        "Administrador"));
    }

    @Test
    void keepsDistinctGivenAndFamilyNames() {
        assertEquals(
                "Ana Maria Silva",
                AuthResource.normalizeDisplayName("Ana Maria Silva", "Ana Maria", "Silva"));
    }

    @Test
    void removesRepeatedFullNameWhenNamePartsAreUnavailable() {
        assertEquals("Cliente", AuthResource.normalizeDisplayName("Cliente Cliente", null, null));
    }

    @Test
    void returnsNullWhenNoNameIsAvailable() {
        assertNull(AuthResource.normalizeDisplayName(null, null, null));
    }
}
