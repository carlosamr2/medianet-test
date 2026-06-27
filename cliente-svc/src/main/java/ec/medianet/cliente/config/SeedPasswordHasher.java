package ec.medianet.cliente.config;

import ec.medianet.cliente.domain.Cliente;
import ec.medianet.cliente.repository.ClienteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Recodifica con BCrypt cualquier contraseña que el seed (data.sql) haya
 * insertado en texto plano. Idempotente: detecta el prefijo bcrypt ($2)
 * y omite los ya hasheados.
 */
@Component
public class SeedPasswordHasher implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedPasswordHasher.class);

    private final ClienteRepository repo;
    private final PasswordEncoder encoder;

    public SeedPasswordHasher(ClienteRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        List<Cliente> todos = repo.findAll();
        int rehasheados = 0;
        for (Cliente c : todos) {
            String pwd = c.getContrasena();
            if (pwd != null && !pwd.startsWith("$2")) {
                c.setContrasena(encoder.encode(pwd));
                rehasheados++;
            }
        }
        if (rehasheados > 0) {
            log.info("BCrypt: re-hasheadas {} contraseñas seed en texto plano", rehasheados);
        }
    }
}
