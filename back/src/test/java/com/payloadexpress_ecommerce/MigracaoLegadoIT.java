package com.payloadexpress_ecommerce;
import static org.junit.jupiter.api.Assertions.*;
import java.sql.*;
import org.junit.jupiter.api.Test;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.core.io.ClassPathResource;
class MigracaoLegadoIT {
    @Test void migraSchemaAntigoPreservandoChavesESemInventarPagamento() throws Exception {
        String url=System.getProperty("test.migration.url","jdbc:h2:mem:migracao;MODE=MySQL;DB_CLOSE_DELAY=-1");
        String user=System.getProperty("test.migration.user","sa"), password=System.getProperty("test.migration.password","");
        var ds=new DriverManagerDataSource(url,user,password);
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V1__schema_original.sql")).execute(ds);
        try(var c=ds.getConnection();var st=c.createStatement()) {
            st.executeUpdate("insert into clientes values('52998224725','Legado','legado@example.com','16999999999','Rua antiga',true)");
            st.executeUpdate("insert into produtos values('ANTIGO','Nome disponível','Descrição',12.50,2,true)");
            st.executeUpdate("insert into pedidos values('PED-ANTIGO','52998224725','2026-11-20','PROCESSANDO','PAGO','PIX','COMPROVANTE-ANTIGO')");
            st.executeUpdate("insert into itens_pedido(pedido_numero,produto_codigo,quantidade,preco_praticado) values('PED-ANTIGO','ANTIGO',1,10.00)");
        }
        var flyway=Flyway.configure().dataSource(ds).baselineVersion("1").load();
        flyway.baseline(); flyway.migrate();
        try(var c=ds.getConnection();var st=c.createStatement()) {
            try(var r=st.executeQuery("select nome_produto,snapshot_reconstruido,preco_praticado from itens_pedido")) { assertTrue(r.next()); assertEquals("Nome disponível",r.getString(1)); assertTrue(r.getBoolean(2)); assertEquals(0,new java.math.BigDecimal("10.00").compareTo(r.getBigDecimal(3))); }
            try(var r=st.executeQuery("select criado_em,numero,comprovante from pedidos")) { assertTrue(r.next()); assertNull(r.getTimestamp(1)); assertEquals("PED-ANTIGO",r.getString(2)); assertEquals("COMPROVANTE-ANTIGO",r.getString(3)); }
            try(var r=st.executeQuery("select subtotal,total from pedidos")) { r.next(); assertEquals(0,new java.math.BigDecimal("10.00").compareTo(r.getBigDecimal(1))); assertEquals(0,new java.math.BigDecimal("10.00").compareTo(r.getBigDecimal(2))); }
            try(var r=st.executeQuery("select versao from produtos")) { r.next(); assertEquals(0,r.getLong(1)); }
            try(var r=st.executeQuery("select count(*) from pagamentos")) { r.next();assertEquals(0,r.getInt(1)); }
        }
    }
}
