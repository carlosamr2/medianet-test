package ec.medianet.cliente.service;

import ec.medianet.cliente.domain.Cliente;
import ec.medianet.cliente.dto.ClienteRequest;
import ec.medianet.cliente.exception.ConflictException;
import ec.medianet.cliente.mapper.ClienteMapper;
import ec.medianet.cliente.repository.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClienteServiceUnitTest {

    private ClienteRepository repo;
    private ClienteService service;
    private PasswordEncoder encoder;

    @BeforeEach
    void setUp() {
        repo = Mockito.mock(ClienteRepository.class);
        encoder = new BCryptPasswordEncoder();
        service = new ClienteService(repo, new ClienteMapper(), encoder);
    }

    @Test
    void crear_genera_clienteId_automatico() {
        // Sin clientes previos -> el primero generado es CLI001.
        Mockito.when(repo.findMaxClienteId()).thenReturn(java.util.Optional.empty());
        Mockito.when(repo.existsByIdentificacion("1700000001")).thenReturn(false);
        Mockito.when(repo.save(Mockito.any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));
        ClienteRequest req = new ClienteRequest("X", "M", 30,
                "1700000001", "Dir", "099", "pwd1234", true);

        org.mockito.ArgumentCaptor<Cliente> captor = org.mockito.ArgumentCaptor.forClass(Cliente.class);
        service.create(req);
        Mockito.verify(repo).save(captor.capture());

        assertThat(captor.getValue().getClienteId()).matches("CLI\\d{3}");
        assertThat(captor.getValue().getClienteId()).isEqualTo("CLI001");
    }

    @Test
    void crear_genera_siguiente_clienteId_desde_el_maximo() {
        // Si el máximo es CLI003 -> el siguiente es CLI004.
        Mockito.when(repo.findMaxClienteId()).thenReturn(java.util.Optional.of("CLI003"));
        Mockito.when(repo.existsByIdentificacion(Mockito.anyString())).thenReturn(false);
        Mockito.when(repo.save(Mockito.any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));
        ClienteRequest req = new ClienteRequest("Y", "F", 22,
                "1700000099", "Dir", "099", "pwd1234", true);

        org.mockito.ArgumentCaptor<Cliente> captor = org.mockito.ArgumentCaptor.forClass(Cliente.class);
        service.create(req);
        Mockito.verify(repo).save(captor.capture());

        assertThat(captor.getValue().getClienteId()).isEqualTo("CLI004");
    }

    @Test
    void crear_con_identificacion_duplicada_lanza_Conflict() {
        Mockito.when(repo.existsByIdentificacion("1700000001")).thenReturn(true);
        ClienteRequest req = new ClienteRequest("X", "M", 30,
                "1700000001", "Dir", "099", "pwd1234", true);

        assertThatThrownBy(() -> service.create(req))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("1700000001");
    }

    @Test
    void crear_persiste_la_contrasena_hasheada_con_bcrypt() {
        Mockito.when(repo.findMaxClienteId()).thenReturn(java.util.Optional.empty());
        Mockito.when(repo.existsByIdentificacion("1700500500")).thenReturn(false);
        Mockito.when(repo.save(Mockito.any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));

        ClienteRequest req = new ClienteRequest("Hash Test", "M", 30,
                "1700500500", "Dir", "099", "miClaveSegura", true);

        service.create(req);

        org.mockito.ArgumentCaptor<Cliente> captor = org.mockito.ArgumentCaptor.forClass(Cliente.class);
        Mockito.verify(repo).save(captor.capture());
        String stored = captor.getValue().getContrasena();

        assertThat(stored).startsWith("$2");
        assertThat(stored).isNotEqualTo("miClaveSegura");
        assertThat(encoder.matches("miClaveSegura", stored)).isTrue();
    }
}
