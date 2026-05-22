package com.spendsmart.auth.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        //Auto-increment primary key
    private String name;                    //User's display name
    @Column(unique = true)
    private String email;                   //Unique email (only one per email)
    private String password;                //Encrypted password
    private String role;                    //USER, ADMIN
    private String provider;                //LOCAL, GOOGLE
    @Column(nullable = false)
    private Boolean isVerified = false;     //Email verified?
    @Column(nullable = false)
    private Boolean isActive = true;        //Account active?
}