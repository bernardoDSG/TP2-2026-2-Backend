package br.unitins.resource;

import java.util.List;

import br.unitins.dto.OpcionalRequestDTO;
import br.unitins.dto.OpcionalResponseDTO;
import br.unitins.service.OpcionalService;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/opcionais")
@RolesAllowed("ADMIN")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class OpcionalResource {

    @Inject
    OpcionalService opcionalService;

    @GET
    @PermitAll
    public List<OpcionalResponseDTO> findAll() {
        return opcionalService.findAll().stream().map(OpcionalResponseDTO::valueOf).toList();
    }

    @GET
    @PermitAll
    @Path("/{id}")
    public OpcionalResponseDTO findById(@PathParam("id") Long id) {
        return OpcionalResponseDTO.valueOf(opcionalService.findById(id));
    }

    @POST
    public OpcionalResponseDTO create(@Valid OpcionalRequestDTO dto) {
        return OpcionalResponseDTO.valueOf(opcionalService.create(dto));
    }

    @PUT
    @Path("/{id}")
    public OpcionalResponseDTO update(@PathParam("id") Long id, @Valid OpcionalRequestDTO dto) {
        return OpcionalResponseDTO.valueOf(opcionalService.update(id, dto));
    }

    @DELETE
    @Path("/{id}")
    public void delete(@PathParam("id") Long id) {
        opcionalService.delete(id);
    }
}
