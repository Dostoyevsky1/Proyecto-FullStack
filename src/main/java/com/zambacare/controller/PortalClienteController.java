package com.zambacare.controller;

import com.zambacare.security.ClienteActualResolver;
import com.zambacare.service.ClienteService;
import com.zambacare.service.MembresiaService;
import com.zambacare.service.SeguimientoService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PortalClienteController {
    private final ClienteService clienteService;
    private final SeguimientoService seguimientoService;
    private final MembresiaService membresiaService;
    private final ClienteActualResolver clienteActualResolver;

    public PortalClienteController(ClienteService clienteService,
                                   SeguimientoService seguimientoService,
                                   MembresiaService membresiaService,
                                   ClienteActualResolver clienteActualResolver) {
        this.clienteService = clienteService;
        this.seguimientoService = seguimientoService;
        this.membresiaService = membresiaService;
        this.clienteActualResolver = clienteActualResolver;
    }

    @GetMapping("/portal/cliente")
    public String inicio(@RequestParam(required = false) Long clienteId,
                         Authentication authentication,
                         Model model) {
        cargar(authentication, clienteId, model);
        return "portal-cliente";
    }

    @GetMapping("/portal/cliente/plan")
    public String plan(@RequestParam(required = false) Long clienteId,
                       Authentication authentication,
                       Model model) {
        cargar(authentication, clienteId, model);
        return "portal-plan";
    }

    @GetMapping("/portal/cliente/evolucion")
    public String evolucion(@RequestParam(required = false) Long clienteId,
                            Authentication authentication,
                            Model model) {
        cargar(authentication, clienteId, model);
        return "portal-evolucion";
    }

    @GetMapping("/portal/cliente/historial")
    public String historial(@RequestParam(required = false) Long clienteId,
                            Authentication authentication,
                            Model model) {
        cargar(authentication, clienteId, model);
        return "portal-historial";
    }

    @GetMapping("/portal/cliente/membresia")
    public String membresia(@RequestParam(required = false) Long clienteId,
                            Authentication authentication,
                            Model model) {
        cargar(authentication, clienteId, model);
        return "portal-membresia";
    }

    @GetMapping("/portal/cliente/rutina")
    public String rutina(@RequestParam(required = false) Long clienteId,
                         Authentication authentication,
                         Model model) {
        cargar(authentication, clienteId, model);
        return "portal-rutina";
    }

    @GetMapping("/portal/cliente/productos")
    public String productos(@RequestParam(required = false) Long clienteId,
                            Authentication authentication,
                            Model model) {
        cargar(authentication, clienteId, model);
        return "portal-productos";
    }

    private void cargar(Authentication authentication, Long clienteId, Model model) {
        Long id = clienteActualResolver.resolver(authentication, clienteId);
        var cliente = clienteService.buscar(id);
        model.addAttribute("cliente", cliente);
        model.addAttribute("plan", seguimientoService.planActual(cliente.getId()).orElse(null));
        model.addAttribute("sesiones", seguimientoService.sesiones(cliente.getId()));
        var evoluciones = seguimientoService.evoluciones(cliente.getId());
        model.addAttribute("evoluciones", evoluciones);
        model.addAttribute("ultimaEvolucion", evoluciones.isEmpty() ? null : evoluciones.get(evoluciones.size() - 1));
        model.addAttribute("membresia", membresiaService.actual(cliente.getId()).orElse(null));
        model.addAttribute("pagos", membresiaService.pagos(cliente.getId()));
    }
}
