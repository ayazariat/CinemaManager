package com.cinemamanager.service;

import com.cinemamanager.model.UserAccount;
import com.cinemamanager.repository.UserAccountRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AccountUserDetailsService implements UserDetailsService {
    private final UserAccountRepository users;
    public AccountUserDetailsService(UserAccountRepository users) { this.users = users; }
    @Override public UserAccount loadUserByUsername(String email) {
        return users.findByEmailIgnoreCase(email).orElseThrow(() -> new UsernameNotFoundException("Compte introuvable."));
    }
}
