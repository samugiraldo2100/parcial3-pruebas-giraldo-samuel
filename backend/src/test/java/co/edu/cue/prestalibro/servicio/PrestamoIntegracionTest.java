// Parcial individual: el uso de IA está prohibido por las reglas del curso.
package co.edu.cue.prestalibro.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import co.edu.cue.prestalibro.modelo.Estudiante;
import co.edu.cue.prestalibro.modelo.Libro;
import co.edu.cue.prestalibro.repositorio.EstudianteRepositorio;
import co.edu.cue.prestalibro.repositorio.LibroRepositorio;
import co.edu.cue.prestalibro.repositorio.PrestamoRepositorio;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({PrestamoServicio.class, CalculadoraMulta.class})
class PrestamoIntegracionTest {

    @Autowired
    private PrestamoServicio servicio;

    @Autowired
    private EstudianteRepositorio estudiantes;

    @Autowired
    private LibroRepositorio libros;

    @Autowired
    private PrestamoRepositorio prestamos;

    @Test
    void prestarGuardaElPrestamoConFechaLimiteASieteDiasYDescuentaUnEjemplar() {
        Estudiante ana = crearEstudiante("Ana María Gómez");
        Libro tunel = crearLibro("El túnel", 2);

        DetallePrestamo prestamo = servicio.prestar(ana.getId(), tunel.getId(), LocalDate.of(2026, 12, 1));

        assertThat(prestamo.fechaLimite()).isEqualTo(LocalDate.of(2026, 12, 8));
        assertThat(prestamo.estado()).isEqualTo("ACTIVO");
        assertThat(prestamos.findById(prestamo.id())).isPresent();
        assertThat(libros.findById(tunel.getId()).orElseThrow().getEjemplaresDisponibles()).isEqualTo(1);
    }
    @Test
    void rechazaElCuartoPrestamoActivo() {
        Estudiante estudiante = crearEstudiante("Laura");
        Libro primerLibro = crearLibro("Libro uno", 1);
        Libro segundoLibro = crearLibro("Libro dos", 1);
        Libro tercerLibro = crearLibro("Libro tres", 1);
        Libro cuartoLibro = crearLibro("Libro cuatro", 1);
        LocalDate fecha = LocalDate.of(2026, 12, 1);

        servicio.prestar(estudiante.getId(), primerLibro.getId(), fecha);
        servicio.prestar(estudiante.getId(), segundoLibro.getId(), fecha);
        servicio.prestar(estudiante.getId(), tercerLibro.getId(), fecha);

        assertThatThrownBy(() -> servicio.prestar(estudiante.getId(), cuartoLibro.getId(), fecha))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessage("El estudiante ya tiene 3 préstamos activos");

        assertThat(prestamos.countByEstudianteIdAndFechaDevolucionIsNull(estudiante.getId()))
                .isEqualTo(3);
    }
    @Test
    void calculaLaMultaPorRetrasoYRespetaElTope() {
        Estudiante estudiante = crearEstudiante("Daniela");
        Libro primerLibro = crearLibro("El túnel", 1);
        Libro segundoLibro = crearLibro("Clean Code", 1);
        LocalDate fechaPrestamo = LocalDate.of(2026, 12, 1);

        DetallePrestamo primerPrestamo =
                servicio.prestar(estudiante.getId(), primerLibro.getId(), fechaPrestamo);
        DetallePrestamo segundoPrestamo =
                servicio.prestar(estudiante.getId(), segundoLibro.getId(), fechaPrestamo);

        DetallePrestamo primeraDevolucion =
                servicio.devolver(primerPrestamo.id(), LocalDate.of(2026, 12, 11));
        DetallePrestamo segundaDevolucion =
                servicio.devolver(segundoPrestamo.id(), LocalDate.of(2027, 1, 15));

        assertThat(primeraDevolucion.multa()).isEqualTo(3_000);
        assertThat(primeraDevolucion.estado()).isEqualTo("DEVUELTO");
        assertThat(segundaDevolucion.multa()).isEqualTo(20_000);
    }
    @Test
    void rechazaLaSegundaDevolucionYConservaLaFechaOriginal() {
        Estudiante estudiante = crearEstudiante("Santiago");
        Libro libro = crearLibro("Clean Code", 1);
        DetallePrestamo prestamo = servicio.prestar(
                estudiante.getId(), libro.getId(), LocalDate.of(2026, 12, 1));

        LocalDate primeraDevolucion = LocalDate.of(2026, 12, 5);
        servicio.devolver(prestamo.id(), primeraDevolucion);

        assertThatThrownBy(() -> servicio.devolver(prestamo.id(), LocalDate.of(2026, 12, 20)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessage("El préstamo ya fue devuelto");

        assertThat(prestamos.findById(prestamo.id()).orElseThrow().getFechaDevolucion())
                .isEqualTo(primeraDevolucion);
    }
    // Devolver el libro el día del vencimiento deja la multa en cero.
    @Test
    void devolverEnLaFechaLimiteNoGeneraMulta() {
        Estudiante estudiante = crearEstudiante("Carlos");
        Libro libro = crearLibro("Ingeniería de software", 1);
        DetallePrestamo prestamo = servicio.prestar(
                estudiante.getId(), libro.getId(), LocalDate.of(2026, 12, 1));

        DetallePrestamo devolucion =
                servicio.devolver(prestamo.id(), LocalDate.of(2026, 12, 8));

        assertThat(devolucion.estado()).isEqualTo("DEVUELTO");
        assertThat(devolucion.multa()).isZero();
    }
    private Estudiante crearEstudiante(String nombre) {
        return estudiantes.save(new Estudiante("cod-" + nombre, nombre));
    }

    private Libro crearLibro(String titulo, int ejemplares) {
        return libros.save(new Libro("isbn-" + titulo, titulo, "Autor de prueba", ejemplares));
    }
}
