package br.unitins.resource;

import java.util.List;

import br.unitins.dto.EstadoIpvaResponseDTO;
import br.unitins.service.EstadoService;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/ipva")
@Produces(MediaType.APPLICATION_JSON)
public class IpvaResource {

    @Inject
    EstadoService estadoService;

    @GET
    @Path("/estados")
    @PermitAll
    public List<EstadoIpvaResponseDTO> listarEstadosIpva() {
        return estadoService.findAll().stream().map(EstadoIpvaResponseDTO::valueOf).toList();
    }
}
