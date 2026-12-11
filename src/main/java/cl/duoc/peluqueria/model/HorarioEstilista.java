package cl.duoc.peluqueria.model;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record HorarioEstilista(int idEstilista, DayOfWeek dia, LocalTime inicio, LocalTime fin) {
    /** true si la cita completa cae dentro del mismo día y de este horario. */
    public boolean cubre(LocalDateTime desde, LocalDateTime hasta) {
        return desde.toLocalDate().equals(hasta.toLocalDate())
                && !desde.toLocalTime().isBefore(inicio)
                && !hasta.toLocalTime().isAfter(fin);
    }
}
