package co.com.crediya.r2dbc.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Table("usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
@ToString(exclude = "password")
public class UserData {

    @Id
    @Column("id_usuario")
    private Long id;

    @Column("nombres")
    private String names;

    @Column("apellidos")
    private String lastNames;

    @Column("fecha_nacimiento")
    private LocalDate birthDate;

    @Column("direccion")
    private String address;

    @Column("telefono")
    private String phone;

    @Column("correo_electronico")
    private String email;

    @Column("salario_base")
    private BigDecimal baseSalary;

    @Column("documento_identidad")
    private String documentNumber;

    @Column("id_rol")
    private Integer roleId;

    /** BCrypt hash. */
    @Column("clave")
    private String password;
}
