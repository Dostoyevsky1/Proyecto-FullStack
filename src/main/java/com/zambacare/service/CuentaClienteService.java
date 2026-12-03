package com.zambacare.service;

import com.zambacare.entity.CuentaCliente;
import com.zambacare.repository.CuentaClienteRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CuentaClienteService {
    private final CuentaClienteRepository cuentaRepository;
    private final PasswordEncoder passwordEncoder;

    public CuentaClienteService(CuentaClienteRepository cuentaRepository, PasswordEncoder passwordEncoder) {
        this.cuentaRepository = cuentaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public CuentaCliente crear(Long clienteId, String correo, String clave) {
        return crear(clienteId, correo, clave, "CLIENTE", null);
    }

    @Transactional
    public CuentaCliente crear(Long clienteId, String correo, String clave, String rol, String nombre) {
        if (existePorCorreo(correo)) {
            throw new IllegalArgumentException("Usuario ya registrado");
        }
        CuentaCliente cuenta = new CuentaCliente();
        cuenta.setClienteId(clienteId);
        cuenta.setCorreo(correo.toLowerCase());
        cuenta.setClaveHash(passwordEncoder.encode(clave));
        cuenta.setClaveSalt(null);
        cuenta.setFechaCreacion(LocalDateTime.now());
        cuenta.setActiva(false);
        cuenta.setRol(rol == null || rol.isBlank() ? "CLIENTE" : rol);
        cuenta.setNombre(nombre);
        return cuentaRepository.save(cuenta);
    }

    public boolean existePorCorreo(String correo) {
        return correo != null && cuentaRepository.findByCorreoIgnoreCase(correo.trim()).isPresent();
    }

    public Optional<CuentaCliente> buscarPorCorreo(String correo) {
        return correo == null ? Optional.empty() : cuentaRepository.findByCorreoIgnoreCase(correo.trim());
    }

    public Optional<CuentaCliente> buscarPorCliente(Long clienteId) {
        return clienteId == null ? Optional.empty() : cuentaRepository.findByClienteId(clienteId);
    }

    @Transactional
    public void activar(Long clienteId) {
        cuentaRepository.findByClienteId(clienteId).ifPresent(cuenta -> {
            cuenta.setActiva(true);
            cuentaRepository.save(cuenta);
        });
    }
}
