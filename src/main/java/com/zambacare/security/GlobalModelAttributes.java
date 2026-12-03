package com.zambacare.security;

import com.zambacare.entity.CuentaCliente;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAttributes {
    private final ClienteActualResolver clienteActualResolver;

    public GlobalModelAttributes(ClienteActualResolver clienteActualResolver) {
        this.clienteActualResolver = clienteActualResolver;
    }

    @ModelAttribute("cuentaActual")
    public CuentaCliente cuentaActual(Authentication authentication) {
        return clienteActualResolver.cuentaActual(authentication).orElse(null);
    }
}
