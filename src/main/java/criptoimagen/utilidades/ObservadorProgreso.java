package criptoimagen.utilidades;

@FunctionalInterface
public interface ObservadorProgreso {
    ObservadorProgreso NINGUNO = p -> { };

    void progreso(int porcentaje);
}
