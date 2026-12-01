package com.payloadexpress_ecommerce.api.dto;
import com.payloadexpress_ecommerce.modelo.Usuario;
public record UsuarioResponse(String id,String nome,String email,String role,String clienteId) {
    public static UsuarioResponse de(Usuario u) { return new UsuarioResponse(u.getId(),u.getNome(),u.getEmail(),u.getPerfil(),u.getCliente()==null ? null : u.getCliente().getDocumento()); }
}
