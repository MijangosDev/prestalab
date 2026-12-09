package com.prestalab.equipo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import com.prestalab.PruebaIntegracion;
import com.prestalab.categoria.Categoria;
import com.prestalab.categoria.CategoriaRepository;
import com.prestalab.laboratorio.Laboratorio;
import com.prestalab.laboratorio.LaboratorioRepository;

class FotoEquipoTest extends PruebaIntegracion {

    /** Firma PNG seguida de bytes de relleno. */
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private LaboratorioRepository laboratorios;

    @Autowired
    private EquipoRepository equipos;

    private Equipo equipo;

    @BeforeEach
    void equipo() {
        Categoria c = new Categoria();
        c.setNombre("Cámaras");
        categorias.save(c);
        Laboratorio l = new Laboratorio();
        l.setNombre("Lab Multimedia");
        l.setEdificio("D5");
        laboratorios.save(l);
        equipo = new Equipo();
        equipo.setNumeroInventario("CAM-1");
        equipo.setNombre("Cámara Canon");
        equipo.setCategoria(c);
        equipo.setLaboratorio(l);
        equipos.save(equipo);
    }

    @Test
    void subeUnaFotoYSeVeSinToken() throws Exception {
        mvc.perform(subir(new MockMultipartFile("archivo", "foto.png", "image/png", PNG))
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotoVersion").isNotEmpty());
        assertThat(equipo.getFoto()).endsWith(".png");

        mvc.perform(get("/api/equipos/" + equipo.getId() + "/foto"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(header().string("Cache-Control", "max-age=604800, public"))
                .andExpect(content().bytes(PNG));
    }

    @Test
    void rechazaArchivosQueNoSonImagenAunqueDiganSerlo() throws Exception {
        byte[] texto = "<script>alert(1)</script>".getBytes();
        mvc.perform(subir(new MockMultipartFile("archivo", "foto.png", "image/png", texto))
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Solo se aceptan imágenes JPG, PNG o WEBP"));
    }

    @Test
    void soloElSuperAdminSubeFotos() throws Exception {
        mvc.perform(subir(new MockMultipartFile("archivo", "foto.png", "image/png", PNG))
                        .header("Authorization", bearer(alumno)))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinFotoResponde404() throws Exception {
        mvc.perform(get("/api/equipos/" + equipo.getId() + "/foto"))
                .andExpect(status().isNotFound());
    }

    private MockMultipartHttpServletRequestBuilder subir(MockMultipartFile archivo) {
        MockMultipartHttpServletRequestBuilder b = multipart("/api/equipos/" + equipo.getId() + "/foto");
        b.with(r -> {
            r.setMethod("PUT");
            return r;
        });
        return (MockMultipartHttpServletRequestBuilder) b.file(archivo);
    }
}
