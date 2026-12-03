package com.zambacare.security;

import com.zambacare.entity.CuentaCliente;
import com.zambacare.service.ClienteService;
import com.zambacare.service.CuentaClienteService;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Resuelve el cliente sobre el que puede operar la sesión actual.
 *
 * <p>El personal (ESPECIALISTA) puede consultar cualquier cliente. Una cuenta
 * CLIENTE solo puede consultar su propio registro, aunque intente cambiar el
 * parámetro {@code clienteId} de la URL.</p>
 */
@Component
public class ClienteActualResolver {
    private static final String STAFF_ROLE = "ROLE_ESPECIALISTA";

    private final CuentaClienteService cuentaService;
    private final ClienteService clienteService;

    public ClienteActualResolver(CuentaClienteService cuentaService, ClienteService clienteService) {
        this.cuentaService = cuentaService;
        this.clienteService = clienteService;
    }

    public boolean esEspecialista(Authentication authentication) {
        return authentication != null
            && authentication.isAuthenticated()
            && authentication.getAuthorities().stream()
                .anyMatch(authority -> STAFF_ROLE.equals(authority.getAuthority()));
    }

    public Optional<CuentaCliente> cuentaActual(Authentication authentication) {
        if (authentication == null
            || !authentication.isAuthenticated()
            || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return cuentaService.buscarPorCorreo(authentication.getName());
    }

    public Long resolver(Authentication authentication, Long clienteIdSolicitado) {
        if (!esEspecialista(authentication)) {
            CuentaCliente cuenta = cuentaActual(authentication)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión no válida"));
            if (cuenta.getClienteId() == null) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La cuenta no tiene un cliente asociado");
            }
            if (clienteIdSolicitado != null && !clienteIdSolicitado.equals(cuenta.getClienteId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes consultar los datos de otro cliente");
            }
            return cuenta.getClienteId();
        }
        return clienteIdSolicitado == null
            ? clienteService.principal().getId()
            : clienteIdSolicitado;
    }
}
