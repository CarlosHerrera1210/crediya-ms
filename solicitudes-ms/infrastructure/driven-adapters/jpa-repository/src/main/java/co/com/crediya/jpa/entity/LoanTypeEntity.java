package co.com.crediya.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "tipo_prestamo",
        uniqueConstraints = @UniqueConstraint(name = "uk_tipo_prestamo_nombre", columnNames = "nombre"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class LoanTypeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_prestamo")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 50)
    private String name;

    @Column(name = "monto_minimo", nullable = false, precision = 15, scale = 2)
    private BigDecimal minAmount;

    @Column(name = "monto_maximo", nullable = false, precision = 15, scale = 2)
    private BigDecimal maxAmount;

    @Column(name = "tasa_interes", nullable = false, precision = 5, scale = 2)
    private BigDecimal interestRate;

    @Column(name = "validacion_automatica", nullable = false)
    private Boolean automaticValidation;
}
