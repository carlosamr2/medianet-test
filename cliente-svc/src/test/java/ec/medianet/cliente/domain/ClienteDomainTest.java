package ec.medianet.cliente.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * F5: test unitario del dominio. Verifica que Cliente herede correctamente los
 * campos de Persona (@MappedSuperclass) y exponga sus campos propios.
 */
class ClienteDomainTest {

    @Test
    void clienteHereda_campos_de_Persona() {
        Cliente c = new Cliente();
        c.setNombre("Jose Lema");
        c.setGenero("M");
        c.setEdad(35);
        c.setIdentificacion("1700000001");
        c.setDireccion("Otavalo sn y principal");
        c.setTelefono("098254785");
        c.setClienteId("CLI001");
        c.setContrasena("1234");
        c.setEstado(true);

        assertThat(c.getNombre()).isEqualTo("Jose Lema");
        assertThat(c.getGenero()).isEqualTo("M");
        assertThat(c.getEdad()).isEqualTo(35);
        assertThat(c.getIdentificacion()).isEqualTo("1700000001");
        assertThat(c.getDireccion()).isEqualTo("Otavalo sn y principal");
        assertThat(c.getTelefono()).isEqualTo("098254785");
        assertThat(c.getClienteId()).isEqualTo("CLI001");
        assertThat(c.getContrasena()).isEqualTo("1234");
        assertThat(c.getEstado()).isTrue();
    }

    @Test
    void cliente_es_subclase_de_Persona() {
        assertThat(new Cliente()).isInstanceOf(Persona.class);
    }
}
