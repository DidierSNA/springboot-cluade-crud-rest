package dev.didier.course.cloud.springboot._3springapi.app.services;

public interface CustomerExportService {

    /** Lista completa de clientes en CSV separado por punto y coma (UTF-8 con BOM). */
    byte[] exportAllToCsv();

    /** Ficha de un cliente en PDF. Lanza ResourceNotFoundException si no existe. */
    byte[] exportToPdf(Long id);
}
