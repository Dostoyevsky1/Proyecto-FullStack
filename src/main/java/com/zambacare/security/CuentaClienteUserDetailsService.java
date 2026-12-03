package com.zambacare.security;

import com.zambacare.entity.CuentaCliente;
import com.zambacare.repository.CuentaClienteRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CuentaClienteUserDetailsService implements UserDetailsService {
    private final CuentaClienteRepository cuentaRepository;

    public CuentaClienteUserDetailsService(CuentaClienteRepository cuentaRepository) {
        this.cuentaRepository = cuentaRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String correo = username == null ? "" : username.trim();
        CuentaCliente cuenta = cuentaRepository.findByCorreoIgnoreCase(correo)
            .orElseThrow(() -> new UsernameNotFoundException("Credenciales inválidas"));

        String password = cuenta.getClaveHash();
        if (password != null
            && !password.startsWith("$2")
            && cuenta.getClaveSalt() != null
            && !cuenta.getClaveSalt().isBlank()) {
            password = "sha256$" + cuenta.getClaveSalt() + "$" + password;
        }

        String rol = cuenta.getRol() == null || cuenta.getRol().isBlank()
            ? "CLIENTE"
            : cuenta.getRol().replaceFirst("^ROLE_", "");

        return User.withUsername(cuenta.getCorreo())
            .password(password == null ? "" : password)
            .roles(rol)
            .build();
    }
}
