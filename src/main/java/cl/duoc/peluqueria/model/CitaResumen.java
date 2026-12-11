package cl.duoc.peluqueria.model;

import java.time.LocalDateTime;

public record CitaResumen(int idCita, LocalDateTime inicio, LocalDateTime fin,
                          String cliente, String estilista, EstadoCita estado, int total) {}
