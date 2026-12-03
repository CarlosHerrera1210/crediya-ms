package co.com.crediya.model.status;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * State of a loan application (estado de la solicitud).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class Status {

    /** Initial state of every new loan application. */
    public static final String PENDING_REVIEW = "Pendiente de revisión";

    private Integer id;
    private String name;
    private String description;
}
