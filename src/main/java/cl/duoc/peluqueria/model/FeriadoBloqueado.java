package cl.duoc.peluqueria.model;

import java.time.LocalDate;

/** Día bloqueado para todo el salón (por ejemplo, feriado irrenunciable). */
public record FeriadoBloqueado(LocalDate fecha, String motivo) {
    public FeriadoBloqueado {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha del feriado es obligatoria.");
        }
        motivo = (motivo == null || motivo.isBlank()) ? "Feriado irrenunciable" : motivo.trim();
    }
}
