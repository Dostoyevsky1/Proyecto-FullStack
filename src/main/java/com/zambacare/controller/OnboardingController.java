package com.zambacare.controller;

import com.zambacare.entity.Cliente;
import com.zambacare.entity.Membresia;
import com.zambacare.security.ClienteActualResolver;
import com.zambacare.service.ClienteService;
import com.zambacare.service.CuentaClienteService;
import com.zambacare.service.MembresiaService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class OnboardingController {
    private final ClienteService clienteService;
    private final CuentaClienteService cuentaService;
    private final MembresiaService membresiaService;
    private final ClienteActualResolver clienteActualResolver;

    public OnboardingController(ClienteService clienteService,
                                CuentaClienteService cuentaService,
                                MembresiaService membresiaService,
                                ClienteActualResolver clienteActualResolver) {
        this.clienteService = clienteService;
        this.cuentaService = cuentaService;
        this.membresiaService = membresiaService;
        this.clienteActualResolver = clienteActualResolver;
    }

    @GetMapping("/registro")
    public String registro() {
        return "registro-cliente";
    }

    @PostMapping("/registro")
    public String crearCuenta(@RequestParam String nombres,
                              @RequestParam String apellidos,
                              @RequestParam String correo,
                              @RequestParam String telefono,
                              @RequestParam String clave,
                              HttpServletRequest request,
                              Model model) {
        if (clienteService.existePorCorreo(correo) || cuentaService.existePorCorreo(correo)) {
            model.addAttribute("error", "Usuario ya registrado");
            model.addAttribute("nombres", nombres);
            model.addAttribute("apellidos", apellidos);
            model.addAttribute("correo", correo);
            model.addAttribute("telefono", telefono);
            return "registro-cliente";
        }
        Cliente cliente = new Cliente();
        cliente.setNombres(nombres);
        cliente.setApellidos(apellidos);
        cliente.setCorreo(correo);
        cliente.setTelefono(telefono);
        cliente.setTipoCabello("3B");
        Cliente guardado = clienteService.guardar(cliente);
        cuentaService.crear(guardado.getId(), correo, clave, "CLIENTE", guardado.getNombreCompleto());

        if (request.getUserPrincipal() == null) {
            try {
                request.login(correo, clave);
            } catch (ServletException exception) {
                return "redirect:/?registered";
            }
        }
        return "redirect:/membresia/planes?clienteId=" + guardado.getId();
    }

    @GetMapping("/membresia/planes")
    public String planes(@RequestParam(required = false) Long clienteId,
                         Authentication authentication,
                         Model model) {
        Long id = clienteActualResolver.resolver(authentication, clienteId);
        model.addAttribute("cliente", clienteService.buscar(id));
        model.addAttribute("planes", membresiaService.planes());
        agregarCampana(model);
        return "planes-membresia";
    }

    @PostMapping("/membresia/seleccionar")
    public String seleccionar(@RequestParam(required = false) Long clienteId,
                              @RequestParam String codigo,
                              Authentication authentication) {
        Long id = clienteActualResolver.resolver(authentication, clienteId);
        var membresia = membresiaService.elegirPlan(id, codigo);
        return "redirect:/pago?clienteId=" + id + "&membresiaId=" + membresia.getId();
    }

    @GetMapping("/pago")
    public String pago(@RequestParam(required = false) Long clienteId,
                       @RequestParam Long membresiaId,
                       Authentication authentication,
                       Model model) {
        Long id = clienteActualResolver.resolver(authentication, clienteId);
        Membresia membresia = membresiaService.buscar(membresiaId)
            .filter(item -> item.getClienteId().equals(id))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Membresía no encontrada"));
        model.addAttribute("cliente", clienteService.buscar(id));
        model.addAttribute("membresia", membresia);
        agregarCampana(model);
        return "pago-membresia";
    }

    @PostMapping("/pago")
    public String confirmarPago(@RequestParam(required = false) Long clienteId,
                                @RequestParam Long membresiaId,
                                @RequestParam String metodo,
                                @RequestParam(required = false, defaultValue = "") String cupon,
                                Authentication authentication,
                                Model model) {
        Long id = clienteActualResolver.resolver(authentication, clienteId);
        if (!membresiaService.cuponValido(cupon)) {
            model.addAttribute("cliente", clienteService.buscar(id));
            model.addAttribute("membresia", membresiaService.buscar(membresiaId)
                .filter(item -> item.getClienteId().equals(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Membresía no encontrada")));
            model.addAttribute("error", "Cupón no válido");
            agregarCampana(model);
            return "pago-membresia";
        }
        var pago = membresiaService.confirmarPago(id, membresiaId, metodo, cupon);
        return "redirect:/pago/confirmado?clienteId=" + id + "&pagoId=" + pago.getId();
    }

    @GetMapping("/pago/confirmado")
    public String pagoConfirmado(@RequestParam(required = false) Long clienteId,
                                 @RequestParam Long pagoId,
                                 Authentication authentication,
                                 Model model) {
        Long id = clienteActualResolver.resolver(authentication, clienteId);
        model.addAttribute("cliente", clienteService.buscar(id));
        model.addAttribute("pago", membresiaService.pagoDe(id, pagoId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pago no encontrado")));
        model.addAttribute("membresia", membresiaService.actual(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Membresía no encontrada")));
        return "pago-confirmado";
    }

    private void agregarCampana(Model model) {
        model.addAttribute("cupon", MembresiaService.CUPON_FAMILIAR);
        model.addAttribute("descuento", MembresiaService.DESCUENTO_FAMILIAR);
        model.addAttribute("meses", MembresiaService.MESES_DESCUENTO);
    }
}
