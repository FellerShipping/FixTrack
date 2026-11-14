package Modelo;

import java.math.BigDecimal;

/**
 * Datos de un ticket. Sirve tanto para la lista como para el detalle.
 */
public class Ticket {
    public int id;
    public String cliente;
    public String identificacion;
    public String telefono;
    public String correo;
    public String tipoEquipo;
    public String serie;
    public String equipoDescripcion;
    public String tipoServicio;
    public String equipo;               // "Marca Modelo"
    public String falla;
    public String observaciones;        // puede ser null
    public String prioridad;            // BAJA, MEDIA, ALTA
    public String estado;               // código de la BD: RECIBIDO, EN_DIAGNOSTICO, ...
    public Integer idTecnico;           // null = sin asignar
    public String tecnico;              // nombre del técnico (puede ser null)
    public String fechaIngreso;         // ya formateada dd/MM/yyyy
    public String receptor;
    public BigDecimal costoEstimado;    // puede ser null
    public BigDecimal costoTotal;       // revisión + mano de obra + repuestos
    public String diagnostico;          // puede ser null
    public BigDecimal costoRevision;    // puede ser null
    public String trabajoRealizado;     // puede ser null
    public BigDecimal manoObra;         // puede ser null
}