package com.payloadexpress_ecommerce.repositorio;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
@Repository
public class CheckoutIdempotenciaRepository {
    private final JdbcTemplate jdbc;
    public CheckoutIdempotenciaRepository(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    public record Registro(String conteudo,String pedidoNumero) {}
    public Optional<Registro> buscar(String usuario,String chave) {
        return jdbc.query("select conteudo,pedido_numero from checkout_idempotencia where usuario_id=? and chave=?",
            (r,n) -> new Registro(r.getString(1),r.getString(2)),usuario,chave).stream().findFirst();
    }
    public void salvar(String usuario,String chave,String conteudo,String pedido) {
        jdbc.update("insert into checkout_idempotencia(usuario_id,chave,conteudo,pedido_numero) values(?,?,?,?)",usuario,chave,conteudo,pedido);
    }
}
