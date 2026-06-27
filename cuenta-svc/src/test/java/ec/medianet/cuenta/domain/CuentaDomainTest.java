package ec.medianet.cuenta.domain;

import ec.medianet.cuenta.exception.SaldoNoDisponibleException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * F5: tests unitarios del dominio. La regla de saldo vive en el agregado Cuenta,
 * no en el service — así se puede probar SIN levantar Spring ni DB.
 */
class CuentaDomainTest {

    private Cuenta cuenta(BigDecimal saldoInicial) {
        Cuenta c = new Cuenta();
        c.setNumeroCuenta("ACC-001");
        c.setTipoCuenta("Ahorros");
        c.setSaldoInicial(saldoInicial);
        c.setSaldo(saldoInicial);
        c.setEstado(true);
        c.setClienteId("CLI-X");
        c.setNombreCliente("Test");
        return c;
    }

    @Test
    void deposito_suma_al_saldo() {
        Cuenta c = cuenta(new BigDecimal("100.00"));
        BigDecimal nuevo = c.aplicarMovimiento(new BigDecimal("50.00"));
        assertThat(nuevo).isEqualByComparingTo("150.00");
        assertThat(c.getSaldo()).isEqualByComparingTo("150.00");
    }

    @Test
    void retiro_resta_del_saldo() {
        Cuenta c = cuenta(new BigDecimal("100.00"));
        BigDecimal nuevo = c.aplicarMovimiento(new BigDecimal("-40.00"));
        assertThat(nuevo).isEqualByComparingTo("60.00");
    }

    @Test
    void F3_retiro_que_excede_saldo_lanza_SaldoNoDisponible_y_NO_modifica_saldo() {
        Cuenta c = cuenta(new BigDecimal("100.00"));
        assertThatThrownBy(() -> c.aplicarMovimiento(new BigDecimal("-150.00")))
                .isInstanceOf(SaldoNoDisponibleException.class)
                .hasMessage("Saldo no disponible");
        assertThat(c.getSaldo()).isEqualByComparingTo("100.00");
    }

    /**
     * Test crítico (d) — BigDecimal evita errores de redondeo de doble precisión.
     * Con double, 0.1 + 0.2 = 0.30000000000000004; con BigDecimal es exactamente 0.30.
     * El saldo monetario DEBE usar BigDecimal para que el reporte F4 cuadre.
     */
    @Test
    void BigDecimal_evita_error_de_redondeo_0_1_mas_0_2() {
        Cuenta c = cuenta(new BigDecimal("0.10"));
        BigDecimal nuevo = c.aplicarMovimiento(new BigDecimal("0.20"));
        assertThat(nuevo).isEqualByComparingTo("0.30");

        double resultadoDouble = 0.1 + 0.2;
        assertThat(resultadoDouble).isNotEqualTo(0.3);
    }
}
