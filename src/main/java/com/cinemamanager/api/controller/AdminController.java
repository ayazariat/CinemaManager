package com.cinemamanager.api.controller;

import com.cinemamanager.api.dto.RemplissageResponse;
import com.cinemamanager.api.dto.TableauDeBordResponse;
import com.cinemamanager.api.dto.UserResponse;
import com.cinemamanager.api.dto.UserWriteRequest;
import com.cinemamanager.model.AccountRole;
import com.cinemamanager.service.ReservationService;
import com.cinemamanager.service.TableauDeBordService;
import com.cinemamanager.service.UserAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final TableauDeBordService tableau;
    private final UserAdminService comptes;
    private final ReservationService reservations;

    public AdminController(TableauDeBordService tableau, UserAdminService comptes, ReservationService reservations) {
        this.tableau = tableau;
        this.comptes = comptes;
        this.reservations = reservations;
    }

    @GetMapping("/tableau-de-bord")
    @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")
    public TableauDeBordResponse tableauDeBord() { return tableau.synthese(); }

    @GetMapping("/remplissage")
    @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")
    public List<RemplissageResponse> remplissage() { return reservations.remplissages(); }

    @GetMapping("/utilisateurs")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponse> utilisateurs(@RequestParam(name = "recherche", required = false) String recherche,
                                           @RequestParam(name = "role", required = false) AccountRole role) {
        return comptes.lister(recherche, role);
    }

    @GetMapping("/utilisateurs/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse utilisateur(@PathVariable("id") Long id) { return comptes.trouver(id); }

    @PostMapping("/utilisateurs")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse creer(@Valid @RequestBody UserWriteRequest request) { return comptes.creer(request); }

    @PutMapping("/utilisateurs/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse modifier(@PathVariable("id") Long id, @Valid @RequestBody UserWriteRequest request, Authentication authentication) {
        return comptes.modifier(id, request, authentication == null ? null : authentication.getName());
    }

    @DeleteMapping("/utilisateurs/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") Long id, Authentication authentication) {
        comptes.supprimer(id, authentication == null ? null : authentication.getName());
    }
}
