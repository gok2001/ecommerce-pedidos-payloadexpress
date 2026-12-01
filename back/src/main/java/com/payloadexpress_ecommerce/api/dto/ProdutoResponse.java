package com.payloadexpress_ecommerce.api.dto;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonProperty;
public record ProdutoResponse(String codigo, String nome, String descricao, BigDecimal preco,
    int quantidadeEmEstoque, boolean ativo, String categoria, String imagem, Long versao) {
    @JsonProperty public String id() { return codigo; }
}
