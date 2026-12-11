package br.unitins.resource;

import br.unitins.dto.CompraRequestDTO;
import br.unitins.dto.CompraResponseDTO;
import br.unitins.service.CompraService;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

@Path("/compras")
@PermitAll
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CompraResource {

    @Inject
    CompraService compraService;

    @Inject
    SecurityIdentity identity;

    @GET
    @Path("/minhas")
    @RolesAllowed("CLIENTE")
    public Response listarMinhas() {
        return Response.ok(compraService.listarDoComprador(subject()))
                .header("Cache-Control", "no-store")
                .build();
    }

    @POST
    @RolesAllowed("CLIENTE")
    public Response criar(@Valid CompraRequestDTO request) {
        CompraResponseDTO compra = compraService.criar(
                request.carroId(),
                subject(),
                email());
        return Response.ok(compra).header("Cache-Control", "no-store").build();
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({ "CLIENTE", "ADMIN" })
    public Response buscar(@PathParam("id") Long id) {
        CompraResponseDTO compra = compraService.buscar(id, subject(), identity.hasRole("ADMIN"));
        return Response.ok(compra).header("Cache-Control", "no-store").build();
    }

    @GET
    @Path("/admin")
    @RolesAllowed("ADMIN")
    public Response listarParaAdministracao() {
        return Response.ok(compraService.listarParaAdministracao())
                .header("Cache-Control", "no-store")
                .build();
    }

    @POST
    @Path("/{id}/confirmar")
    @RolesAllowed("ADMIN")
    public Response confirmar(@PathParam("id") Long id) {
        return Response.ok(compraService.confirmar(id, subject()))
                .header("Cache-Control", "no-store")
                .build();
    }

    @POST
    @Path("/{id}/cancelar")
    @RolesAllowed({ "ADMIN", "CLIENTE" })
    public Response cancelar(@PathParam("id") Long id) {
        if (identity.hasRole("ADMIN")) {
            return Response.ok(compraService.cancelar(id, subject()))
                    .header("Cache-Control", "no-store")
                    .build();
        }
        return Response.ok(compraService.cancelarPeloCliente(id, subject()))
                .header("Cache-Control", "no-store")
                .build();
    }

    private String subject() {
        String subject = claim("sub");
        if (subject == null || subject.isBlank()) {
            subject = identity.getPrincipal().getName();
        }
        return subject;
    }

    private String email() {
        String email = claim("email");
        if (email == null || email.isBlank()) {
            String username = claim("preferred_username");
            if (username != null && username.matches("[^\\s@]+@[^\\s@]+")) {
                email = username;
            }
        }
        if (email == null || email.isBlank()) {
            throw new jakarta.ws.rs.BadRequestException(
                    "A sessão não contém e-mail para iniciar um pagamento Pix.");
        }
        return email;
    }

    private String claim(String name) {
        if (identity.getPrincipal() instanceof JsonWebToken token) {
            String value = token.getClaim(name);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return identity.getAttribute(name);
    }
}
