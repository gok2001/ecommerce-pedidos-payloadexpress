package com.payloadexpress_ecommerce.api.dto;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;
public record ProdutoRequest(
    @NotBlank @Size(max=40) @Pattern(regexp="[^/\\\\?#\\s]+",message="Código não pode conter separadores de URL ou espaços.") String codigo,
    @NotBlank @Size(max=120) String nome,
    @NotBlank @Size(max=1000) String descricao,
    @NotNull @Positive @Digits(integer=10,fraction=2) BigDecimal preco,
    @PositiveOrZero int quantidadeEmEstoque,
    @Size(max=80) String categoria,
    @Size(max=500) @Pattern(regexp="(?i)^(https?://[^\\s]+)?$",message="Imagem deve ser URL HTTP/HTTPS.") String imagem,
    Boolean ativo, @PositiveOrZero Long versao) {
    public ProdutoRequest(String codigo,String nome,String descricao,BigDecimal preco,int estoque,String categoria,String imagem,Boolean ativo) {
        this(codigo,nome,descricao,preco,estoque,categoria,imagem,ativo,null);
    }
    public ProdutoRequest(String codigo,String nome,String descricao,BigDecimal preco,int estoque) {
        this(codigo,nome,descricao,preco,estoque,null,null,true,null);
    }
}
