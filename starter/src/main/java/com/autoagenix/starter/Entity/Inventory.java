package com.autoagenix.starter.Entity;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "inventory")
@Data

public class Inventory
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "book_id")
    private Book book;


    private int stockQuantity;

}
