package com.zambacare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.zambacare.repository.CitaRepository;
import com.zambacare.repository.ClienteRepository;
import com.zambacare.repository.CuentaClienteRepository;
import com.zambacare.repository.SesionTratamientoRepository;
import com.zambacare.service.MembresiaService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ZambaCareApplicationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private CuentaClienteRepository cuentaRepository;

    @Autowired
    private SesionTratamientoRepository sesionRepository;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private MembresiaService membresiaService;

    @Test
    void cargaLasRutasPublicas() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/registro")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ESPECIALISTA")
    void cargaLasRutasDeGestion() throws Exception {
        String[] rutas = {
            "/dashboard",
            "/citas",
            "/citas/nueva",
            "/clientes",
            "/clientes/nuevo",
            "/clientes/perfil/1",
            "/diagnosticos/nuevo?clienteId=1",
            "/diagnosticos/resultado?clienteId=1",
            "/historial?clienteId=1",
            "/tratamientos/nuevo?clienteId=1",
            "/seguimiento/evolucion?clienteId=1",
            "/planes/nuevo?clienteId=1",
            "/seguimiento/rutina",
            "/productos"
        };

        for (String ruta : rutas) {
            mockMvc.perform(get(ruta)).andExpect(status().isOk());
        }
    }

    @Test
    @WithMockUser(username = "valeria.mendoza@zambacare.pe", roles = "CLIENTE")
    void cargaElPortalDelCliente() throws Exception {
        String[] rutas = {
            "/portal/cliente",
            "/portal/cliente/plan",
            "/portal/cliente/evolucion",
            "/portal/cliente/historial",
            "/portal/cliente/membresia",
            "/portal/cliente/rutina",
            "/portal/cliente/productos",
            "/membresia/planes?clienteId=1",
            "/pago?clienteId=1&membresiaId=1",
            "/pago/confirmado?clienteId=1&pagoId=1"
        };

        for (String ruta : rutas) {
            mockMvc.perform(get(ruta)).andExpect(status().isOk());
        }
    }

    @Test
    void protegeLasRutasDeGestionSinSesion() throws Exception {
        mockMvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/citas")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/portal/cliente")).andExpect(status().is3xxRedirection());
    }

    @Test
    void iniciaSesionComoEspecialista() throws Exception {
        mockMvc.perform(formLogin("/login")
                .user("andrea.salazar@zambacare.pe")
                .password("Zambacare2026"))
            .andExpect(authenticated().withRoles("ESPECIALISTA"))
            .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void iniciaSesionComoCliente() throws Exception {
        mockMvc.perform(formLogin("/login")
                .user("valeria.mendoza@zambacare.pe")
                .password("Valeria2026"))
            .andExpect(authenticated().withRoles("CLIENTE"))
            .andExpect(redirectedUrl("/portal/cliente"));
    }

    @Test
    @WithMockUser(username = "valeria.mendoza@zambacare.pe", roles = "CLIENTE")
    void unClienteNoPuedeEntrarAlDashboard() throws Exception {
        mockMvc.perform(get("/dashboard")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "valeria.mendoza@zambacare.pe", roles = "CLIENTE")
    void unClienteNoPuedeConsultarAOtroCliente() throws Exception {
        mockMvc.perform(get("/portal/cliente?clienteId=2")).andExpect(status().isForbidden());
    }

    @Test
    void registraUnaCuentaDeCliente() throws Exception {
        long clientesAntes = clienteRepository.count();
        long cuentasAntes = cuentaRepository.count();

        String destino = mockMvc.perform(post("/registro")
                .with(csrf())
                .param("nombres", "Rosa")
                .param("apellidos", "Campos")
                .param("correo", "rosa.campos@correo.pe")
                .param("telefono", "999111222")
                .param("clave", "Rosa2026"))
            .andExpect(status().is3xxRedirection())
            .andReturn().getResponse().getRedirectedUrl();

        assertNotNull(destino);
        assertTrue(destino.startsWith("/membresia/planes") || destino.startsWith("/?registered"),
            "Destino inesperado: " + destino);
        assertEquals(clientesAntes + 1, clienteRepository.count());
        assertEquals(cuentasAntes + 1, cuentaRepository.count());
    }

    @Test
    void muestraMensajeCuandoElUsuarioYaExiste() throws Exception {
        long clientesAntes = clienteRepository.count();
        long cuentasAntes = cuentaRepository.count();

        String respuesta = mockMvc.perform(post("/registro")
                .with(csrf())
                .param("nombres", "Valeria")
                .param("apellidos", "Mendoza")
                .param("correo", "valeria.mendoza@zambacare.pe")
                .param("telefono", "900000001")
                .param("clave", "Valeria2026"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        assertTrue(respuesta.contains("Usuario ya registrado"));
        assertEquals(clientesAntes, clienteRepository.count());
        assertEquals(cuentasAntes, cuentaRepository.count());
    }

    @Test
    @WithMockUser(roles = "ESPECIALISTA")
    void registraUnaSesionDeTratamiento() throws Exception {
        long sesionesAntes = sesionRepository.count();

        mockMvc.perform(post("/tratamientos")
                .with(csrf())
                .param("clienteId", "1")
                .param("planTratamientoId", "1")
                .param("fecha", "2026-11-11")
                .param("servicio", "Hidratación profunda")
                .param("especialista", "Andrea Salazar")
                .param("duracionMinutos", "90")
                .param("resultado", "Mayor hidratación"))
            .andExpect(status().is3xxRedirection());

        assertEquals(sesionesAntes + 1, sesionRepository.count());
    }

    @Test
    void aplicaElCuponFamiliarDuranteElPago() {
        var membresia = membresiaService.elegirPlan(2L, "ESENCIAL");
        var pago = membresiaService.confirmarPago(2L, membresia.getId(), "Yape", "FAMILIAZAMBA");

        assertEquals(new BigDecimal("31.92"), pago.getMonto());
    }

    @Test
    @WithMockUser(roles = "ESPECIALISTA")
    void registraUnaCitaEnUnHorarioDisponible() throws Exception {
        LocalDate fecha = LocalDate.now().plusDays(1);
        long citasAntes = citaRepository.count();

        mockMvc.perform(post("/citas")
                .with(csrf())
                .param("clienteId", "1")
                .param("fecha", fecha.toString())
                .param("horaInicio", "09:00")
                .param("duracionMinutos", "60")
                .param("servicio", "Control de evolución")
                .param("especialista", "Andrea Salazar")
                .param("observaciones", "Control mensual"))
            .andExpect(status().is3xxRedirection());

        assertEquals(citasAntes + 1, citaRepository.count());
    }

    @Test
    @WithMockUser(roles = "ESPECIALISTA")
    void evitaCrucesDeHorarioParaLaMismaEspecialista() throws Exception {
        String respuesta = mockMvc.perform(post("/citas")
                .with(csrf())
                .param("clienteId", "2")
                .param("fecha", LocalDate.now().toString())
                .param("horaInicio", "10:45")
                .param("duracionMinutos", "60")
                .param("servicio", "Definición")
                .param("especialista", "Andrea Salazar"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        assertTrue(respuesta.contains("La especialista ya tiene una cita en ese horario"));
    }
}
